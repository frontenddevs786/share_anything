package com.shareanything.app.util

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** A file the user picked (individually or from a folder) and that is waiting to be uploaded. */
data class PickedFile(
    val id: String,
    val uri: Uri,
    /** File name only, e.g. "photo.jpg". */
    val name: String,
    val size: Long,
    val mimeType: String,
    /** Path inside the picked folder ("Holiday/day1/photo.jpg"); equals [name] for single files. */
    val relativePath: String,
)

object FileUtils {

    private fun guessMime(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    /** Reads name, size and mime type of a document picked with the system file picker. */
    fun describe(resolver: ContentResolver, uri: Uri): PickedFile? {
        var name: String? = null
        var size = -1L
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val si = c.getColumnIndex(OpenableColumns.SIZE)
                        if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni)
                        if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
                    }
                }
        }
        val finalName = name ?: uri.lastPathSegment?.substringAfterLast('/') ?: "file"
        if (size < 0) {
            size = runCatching { resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } }
                .getOrNull() ?: 0L
        }
        val mime = resolver.getType(uri)?.takeIf { it.isNotBlank() } ?: guessMime(finalName)
        return PickedFile(
            id = Format.nanoId(21),
            uri = uri,
            name = finalName,
            size = size.coerceAtLeast(0),
            mimeType = mime,
            relativePath = finalName,
        )
    }

    /** Recursively lists every file inside a folder chosen with the system folder picker. */
    fun listFolder(context: android.content.Context, treeUri: Uri): List<PickedFile> {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return emptyList()
        val out = mutableListOf<PickedFile>()

        fun walk(dir: DocumentFile, prefix: String) {
            for (child in dir.listFiles()) {
                val childName = child.name ?: continue
                if (child.isDirectory) {
                    walk(child, "$prefix$childName/")
                } else if (child.isFile) {
                    out += PickedFile(
                        id = Format.nanoId(21),
                        uri = child.uri,
                        name = childName,
                        size = child.length(),
                        mimeType = child.type?.takeIf { it.isNotBlank() } ?: guessMime(childName),
                        relativePath = "$prefix$childName",
                    )
                }
            }
        }

        val rootName = root.name ?: "folder"
        walk(root, "$rootName/")
        return out
    }

    /**
     * Copies [file] into [target]. The size reported by a file provider is not always the number
     * of bytes it really delivers, and an upload fails if the two differ, so the copy is what
     * gets uploaded.
     */
    suspend fun copyToFile(resolver: ContentResolver, file: PickedFile, target: File) =
        withContext(Dispatchers.IO) {
            val input = resolver.openInputStream(file.uri) ?: throw IOException("Unable to read ${file.name}")
            input.use { source ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        ensureActive()
                        val n = source.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                    }
                }
            }
        }

    /**
     * Compresses [files] into [target] (DEFLATE, like JSZip on the website) while reporting
     * progress as 0..100. Runs on the IO dispatcher and is cancellable.
     */
    suspend fun createZip(
        resolver: ContentResolver,
        files: List<PickedFile>,
        target: File,
        onProgress: (Int) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val total = files.sumOf { it.size }.coerceAtLeast(1L)
        var done = 0L
        var lastPct = -1
        val usedNames = HashSet<String>()

        fun uniqueEntryName(path: String): String {
            var candidate = path
            var counter = 1
            while (!usedNames.add(candidate)) {
                val (base, ext) = Format.splitName(path)
                candidate = "$base ($counter)$ext"
                counter++
            }
            return candidate
        }

        ZipOutputStream(BufferedOutputStream(FileOutputStream(target))).use { zip ->
            zip.setLevel(Deflater.DEFAULT_COMPRESSION)
            val buffer = ByteArray(64 * 1024)
            for (file in files) {
                ensureActive()
                zip.putNextEntry(ZipEntry(uniqueEntryName(file.relativePath)))
                val input = resolver.openInputStream(file.uri)
                    ?: throw IOException("Unable to read ${file.name}")
                input.use { stream ->
                    while (true) {
                        ensureActive()
                        val n = stream.read(buffer)
                        if (n < 0) break
                        zip.write(buffer, 0, n)
                        done += n
                        val pct = (done * 100 / total).toInt().coerceIn(0, 100)
                        if (pct != lastPct) {
                            lastPct = pct
                            onProgress(pct)
                        }
                    }
                }
                zip.closeEntry()
            }
        }
        onProgress(100)
    }
}
