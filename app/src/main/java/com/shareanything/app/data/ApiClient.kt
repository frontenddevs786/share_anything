package com.shareanything.app.data

import com.shareanything.app.AppConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.BufferedSink
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Mirrors src/redux/reduxSlicer.js (metadata server) and src/lib/cloudflareUploadClient.js
 * (presigned Cloudflare R2 upload) from the website.
 */
class ApiClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build(),
) {
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private class Raw(val code: Int, val body: String) {
        val ok get() = code in 200..299
    }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { runCatching { cancel() } }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                cont.resume(response)
            }
        })
    }

    private suspend fun execute(request: Request): Raw =
        http.newCall(request).await().use { r -> Raw(r.code, r.body?.string().orEmpty()) }

    private fun metaUrl(path: String) = (AppConfig.METADATA_BASE_URL + path).toHttpUrl()

    // ------------------------------------------------------------- metadata

    /** GET /all-files */
    suspend fun fetchAllFiles(): List<SharedFile> {
        val raw = execute(Request.Builder().url(metaUrl("/all-files")).get().build())
        if (!raw.ok) throw ApiException(parseErrorMessage(raw.body, "Unable to fetch the files (HTTP ${raw.code})."))
        return parseFilesPayload(raw.body)
    }

    /** GET /api/v1/admin/all-files - every file, with or without a password (ADMIN tab). */
    suspend fun fetchAdminFiles(): List<SharedFile> {
        val raw = execute(Request.Builder().url(AppConfig.ADMIN_ALL_FILES_URL.toHttpUrl()).get().build())
        if (!raw.ok) throw ApiException(parseErrorMessage(raw.body, "Unable to fetch the admin files (HTTP ${raw.code})."))
        return parseFilesPayload(raw.body)
    }

    /** POST /upload-file - returns true when the server answers `success: true`. */
    suspend fun saveMetadata(meta: FileMetadata): Boolean {
        val json = JSONObject()
            .put("name", meta.name)
            .put("size", meta.size)
            .put("type", meta.type)
            .put("downloadUrl", meta.downloadUrl)
            .put("storageKey", meta.storageKey)
            .put("storageProvider", meta.storageProvider)
            .put("password", meta.password)
        val raw = execute(
            Request.Builder()
                .url(metaUrl("/upload-file"))
                .post(json.toString().toRequestBody(jsonType))
                .build()
        )
        if (!raw.ok) return false
        return runCatching { JSONObject(raw.body).optBoolean("success", false) }.getOrDefault(false)
    }

    /** GET /file?id=&password= - returns the download URL of a password protected file. */
    suspend fun unlock(id: String, password: String): UnlockResult {
        val url = metaUrl("/file").newBuilder()
            .addQueryParameter("id", id)
            .addQueryParameter("password", password)
            .build()
        val raw = execute(Request.Builder().url(url).get().build())
        if (!raw.ok) throw ApiException(parseErrorMessage(raw.body, "Unable to unlock the file."))
        val obj = JSONObject(raw.body)
        val downloadUrl = if (obj.isNull("downloadUrl")) "" else obj.optString("downloadUrl")
        if (downloadUrl.isEmpty()) {
            throw ApiException(parseErrorMessage(raw.body, "Unable to unlock the file."))
        }
        val message = if (obj.isNull("message")) "File unlocked." else obj.optString("message")
        return UnlockResult(downloadUrl, message)
    }

    /** DELETE /delete/file?id=&filename=&password= - returns the server message. */
    suspend fun deleteFile(id: String, filename: String, password: String): String {
        val url = metaUrl("/delete/file").newBuilder()
            .addQueryParameter("id", id)
            .addQueryParameter("filename", filename)
            .addQueryParameter("password", password)
            .build()
        val raw = execute(Request.Builder().url(url).delete().build())
        if (!raw.ok) throw ApiException(parseErrorMessage(raw.body, "Unable to delete the file."))
        val obj = JSONObject(raw.body)
        if (!obj.optBoolean("success", false)) {
            throw ApiException(parseErrorMessage(raw.body, "Unable to delete the file."))
        }
        return if (obj.isNull("message")) "File deleted." else obj.optString("message")
    }

    /** GET /delete/file/{id}/{filename} - used for the 7 day auto delete. */
    suspend fun autoDelete(id: String, filename: String): Boolean {
        val url = metaUrl("/delete/file").newBuilder()
            .addPathSegment(id)
            .addPathSegment(filename)
            .build()
        val raw = execute(Request.Builder().url(url).get().build())
        if (!raw.ok) return false
        return runCatching { JSONObject(raw.body).optBoolean("success", false) }.getOrDefault(false)
    }

    // -------------------------------------------------------- Cloudflare R2

    /** POST {site}/api/storage -> presigned PUT url + the download link stored with the record. */
    suspend fun createUpload(fileName: String, contentType: String): UploadConfig {
        val body = JSONObject().put("fileName", fileName).put("contentType", contentType)
        val raw = execute(
            Request.Builder()
                .url(AppConfig.STORAGE_API_URL)
                .post(body.toString().toRequestBody(jsonType))
                .build()
        )
        val obj = runCatching { JSONObject(raw.body) }.getOrNull()
        if (!raw.ok || obj == null || !obj.optBoolean("success", true)) {
            var message = parseErrorMessage(raw.body, "Unable to create the Cloudflare upload URL.")
            obj?.optJSONArray("missing")?.let { arr ->
                val keys = (0 until arr.length()).joinToString(", ") { arr.optString(it) }
                if (keys.isNotEmpty()) message += " Missing: $keys"
            }
            throw ApiException(message)
        }
        return UploadConfig(
            key = obj.getString("key"),
            uploadUrl = obj.getString("uploadUrl"),
            downloadUrl = obj.getString("downloadUrl"),
        )
    }

    /**
     * PUT the bytes to the presigned URL. Only Content-Type is sent as header (that is what the
     * URL was signed with, same as the website). Progress is reported in percent (0..100).
     */
    suspend fun putFile(
        uploadUrl: String,
        contentType: String,
        length: Long,
        opener: () -> InputStream,
        onProgress: (Float) -> Unit,
    ) {
        val body = ProgressRequestBody(contentType.toMediaTypeOrNull(), length, opener, onProgress)
        val request = Request.Builder().url(uploadUrl).put(body).build()
        http.newCall(request).await().use { r ->
            if (r.code !in 200..299) {
                throw ApiException("Cloudflare upload failed with status ${r.code}.")
            }
        }
        onProgress(100f)
    }

    /** DELETE {site}/api/storage - removes the object from R2. */
    suspend fun deleteStorageObject(key: String, fileName: String) {
        val body = JSONObject().put("key", key).put("fileName", fileName)
        val raw = execute(
            Request.Builder()
                .url(AppConfig.STORAGE_API_URL)
                .delete(body.toString().toRequestBody(jsonType))
                .build()
        )
        if (!raw.ok) throw ApiException(parseErrorMessage(raw.body, "Unable to delete the Cloudflare R2 object."))
    }
}

/** Streams a file and reports upload progress with two decimals, like the website. */
private class ProgressRequestBody(
    private val mediaType: MediaType?,
    private val length: Long,
    private val opener: () -> InputStream,
    private val onProgress: (Float) -> Unit,
) : RequestBody() {
    override fun contentType(): MediaType? = mediaType
    override fun contentLength(): Long = length

    override fun writeTo(sink: BufferedSink) {
        var sent = 0L
        var lastReported = -1f
        opener().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                sink.write(buffer, 0, n)
                sent += n
                if (length > 0) {
                    val pct = Math.round(sent * 10000.0 / length) / 100f
                    if (pct != lastReported) {
                        lastReported = pct
                        onProgress(pct.coerceAtMost(100f))
                    }
                }
            }
        }
    }
}
