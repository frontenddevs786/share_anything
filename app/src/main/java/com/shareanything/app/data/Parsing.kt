package com.shareanything.app.data

import com.shareanything.app.util.Format
import org.json.JSONArray
import org.json.JSONObject

private fun JSONObject.str(name: String): String =
    if (isNull(name)) "" else optString(name, "")

/**
 * The /all-files response may be `{ success, files: [...] }`, `{ data: [...] }` or a bare array
 * (the website's storageLimit.cjs accepts all three), so parse defensively.
 */
fun parseFilesPayload(text: String): List<SharedFile> {
    val trimmed = text.trim()
    val array: JSONArray = if (trimmed.startsWith("[")) {
        JSONArray(trimmed)
    } else {
        val obj = JSONObject(trimmed)
        if (obj.has("success") && !obj.optBoolean("success", true)) {
            throw ApiException(obj.str("message").ifEmpty { "Unable to fetch the files." })
        }
        obj.optJSONArray("files") ?: obj.optJSONArray("data") ?: JSONArray()
    }
    return (0 until array.length()).mapNotNull { i -> array.optJSONObject(i)?.let(::parseFile) }
}

fun parseFile(o: JSONObject): SharedFile? {
    val id = o.str("_id").ifEmpty { o.str("id") }
    if (id.isEmpty()) return null
    val name = o.str("name")
    val downloadUrl = o.str("downloadUrl")
    val storageKey = o.str("storageKey").ifEmpty { null }
    return SharedFile(
        id = id,
        name = name,
        type = o.str("type"),
        size = o.str("size"),
        createdAt = o.str("createdAt"),
        downloadUrl = downloadUrl,
        storageKey = storageKey,
        password = o.str("password"),
    )
}

/** Best-effort error text from `{ "message": "..." }` bodies. */
fun parseErrorMessage(body: String?, fallback: String): String {
    if (body.isNullOrBlank()) return fallback
    return runCatching { JSONObject(body).str("message") }.getOrNull()
        ?.takeIf { it.isNotEmpty() } ?: fallback
}
