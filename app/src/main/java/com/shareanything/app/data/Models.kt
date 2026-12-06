package com.shareanything.app.data

/** A file record as returned by the metadata server (`/all-files`). */
data class SharedFile(
    val id: String,
    val name: String,
    val type: String,
    /** Human readable size such as "12.50MB" (same format the website stores). */
    val size: String,
    /** ISO-8601 timestamp. */
    val createdAt: String,
    val downloadUrl: String,
    val storageKey: String?,
    /** Empty string = public file. */
    val password: String,
) {
    val isProtected: Boolean get() = password.isNotEmpty()
}

/** Body sent to `/upload-file` after the bytes are in Cloudflare R2. */
data class FileMetadata(
    val name: String,
    val size: String,
    val type: String,
    val downloadUrl: String,
    val storageKey: String,
    val password: String,
    val storageProvider: String = "cloudflare-r2",
)

/** Response of POST /api/storage (presigned upload URL). */
data class UploadConfig(
    val key: String,
    val uploadUrl: String,
    val downloadUrl: String,
)

data class UnlockResult(
    val downloadUrl: String,
    val message: String,
)

class ApiException(message: String) : Exception(message)
