package com.shareanything.app.util

import com.shareanything.app.AppConfig
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.SecureRandom
import java.time.Instant
import java.time.OffsetDateTime
import java.util.Locale
import kotlin.math.ceil

/**
 * Pure helpers ported 1:1 from the website:
 *  - fileSizeConverter            -> src/app/page.js
 *  - storage limit helpers        -> src/lib/storageLimit.cjs
 *  - object key / download key    -> src/lib/cloudflareStorage.cjs
 *  - expiry text                  -> src/components/RemainingDaysTimer.js
 *  - nanoid / random password     -> src/components/generateRandomID.js
 *  - password strength            -> check-password-strength (default options)
 */
object Format {

    // ---------------------------------------------------------------- sizes

    /** "12.50MB", "1.20GB", "800.00KB" - identical output to the website. */
    fun fileSizeConverter(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = bytes / (1024.0 * 1024.0)
        val gb = mb / 1024.0
        return when {
            kb > 1024 && kb < 1_024_000 -> String.format(Locale.US, "%.2fMB", mb)
            kb >= 1_024_000 -> String.format(Locale.US, "%.2fGB", gb)
            else -> String.format(Locale.US, "%.2fKB", kb)
        }
    }

    private val UNIT_MULTIPLIERS = mapOf(
        "B" to 1.0,
        "KB" to 1024.0,
        "MB" to 1024.0 * 1024.0,
        "GB" to 1024.0 * 1024.0 * 1024.0,
        "TB" to 1024.0 * 1024.0 * 1024.0 * 1024.0,
    )

    private val SIZE_REGEX = Regex("([\\d.]+)\\s*(B|KB|MB|GB|TB)?", RegexOption.IGNORE_CASE)

    fun parseSizeToBytes(size: String?): Double {
        val match = SIZE_REGEX.matchEntire(size.orEmpty().trim()) ?: return 0.0
        val value = match.groupValues[1].toDoubleOrNull() ?: return 0.0
        val unit = match.groupValues[2].ifEmpty { "B" }.uppercase(Locale.US)
        return value * (UNIT_MULTIPLIERS[unit] ?: 1.0)
    }

    // ------------------------------------------------------- storage limit

    /** R2 free tier is 10 GB; the website keeps a 0.5 GB buffer. */
    const val STORAGE_LIMIT_BYTES: Double = 9.5 * 1024.0 * 1024.0 * 1024.0

    const val STORAGE_FULL_MESSAGE =
        "Storage is almost full. Please delete some files to add new files."

    fun isStorageFull(sizes: List<String>, limitBytes: Double = STORAGE_LIMIT_BYTES): Boolean =
        sizes.sumOf { parseSizeToBytes(it) } >= limitBytes

    // -------------------------------------------------------------- expiry

    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun parseDateMillis(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        return runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(value).toInstant().toEpochMilli() }.getOrNull()
    }

    fun isExpired(createdAt: String?, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val created = parseDateMillis(createdAt) ?: return false
        return created + AppConfig.EXPIRY_DAYS * DAY_MS < nowMillis
    }

    /** "7 days", "5 hours", "Expired" ... shown under the "Expire In" ribbon. */
    fun expiresIn(createdAt: String?, nowMillis: Long = System.currentTimeMillis()): String? {
        val created = parseDateMillis(createdAt) ?: return null
        val target = created + AppConfig.EXPIRY_DAYS * DAY_MS
        val diffSeconds = (target - nowMillis) / 1000
        if (diffSeconds <= 0) return "Expired"

        val units = listOf(
            "day" to 86_400L,
            "hour" to 3_600L,
            "minute" to 60L,
            "second" to 1L,
        )
        for ((unit, secondsInUnit) in units) {
            val inUnits = diffSeconds.toDouble() / secondsInUnit
            if (inUnits >= 1) {
                val n = ceil(inUnits).toLong()
                return "$n $unit${if (n == 1L) "" else "s"}"
            }
        }
        return "Less than a second"
    }

    // ------------------------------------------------------------ names/ids

    private const val ID_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    /** All printable ASCII, same set the website uses for generated passwords. */
    private val PASSWORD_ALPHABET: String =
        (33..126).map { it.toChar() }.joinToString("")

    private val random = SecureRandom()

    fun nanoId(size: Int): String =
        buildString { repeat(size) { append(ID_ALPHABET[random.nextInt(ID_ALPHABET.length)]) } }

    fun randomPassword(size: Int = 20): String =
        buildString { repeat(size) { append(PASSWORD_ALPHABET[random.nextInt(PASSWORD_ALPHABET.length)]) } }

    /** "photo.jpg" -> ("photo", ".jpg"); names without an extension -> (name, ""). */
    fun splitName(name: String): Pair<String, String> {
        val i = name.lastIndexOf('.')
        return if (i <= 0) name to "" else name.substring(0, i) to name.substring(i)
    }

    /** photo.jpg -> photo-AbC12.jpg (single file upload name). */
    fun uniqueUploadName(name: String, suffix: String = nanoId(5)): String {
        val (base, ext) = splitName(name)
        return "$base-$suffix$ext"
    }

    /** Name for the zip created when several files are uploaded together. */
    fun zipUploadName(firstFileName: String, suffix: String = nanoId(5)): String {
        val (base, _) = splitName(firstFileName)
        return "$base-$suffix.zip"
    }

    // ------------------------------------------------------ password rules

    private const val SYMBOLS = "!\"#\$%&'()*+,-./:;<=>?@[\\]^_`{|}~"

    /** 0 = Too weak, 1 = Weak, 2 = Medium, 3 = Strong (check-password-strength defaults). */
    fun passwordStrengthId(password: String): Int {
        val diversity = listOf(
            password.any { it in 'a'..'z' },
            password.any { it in 'A'..'Z' },
            password.any { it in '0'..'9' },
            password.any { SYMBOLS.indexOf(it) >= 0 },
        ).count { it }
        val length = password.length
        return when {
            diversity >= 4 && length >= 10 -> 3
            diversity >= 4 && length >= 8 -> 2
            diversity >= 2 && length >= 6 -> 1
            else -> 0
        }
    }

    /** Value of the strength bar under the password box: 0, 25, 50, 75 or 100. */
    fun passwordBarPercent(password: String): Int =
        if (password.isEmpty()) 0 else (passwordStrengthId(password) + 1) * 25

    // --------------------------------------------------- R2 keys and links

    private fun trimSlashes(value: String?): String = value.orEmpty().trim('/')

    /** Port of getR2ObjectKey: strips "..", always prefixes "files/". */
    fun objectKey(fileName: String?): String {
        val safe = trimSlashes(fileName)
            .split("/")
            .filter { it.isNotEmpty() && it != "." && it != ".." }
            .joinToString("/")
        require(safe.isNotEmpty()) { "A valid file name is required." }
        return if (safe.startsWith("files/")) safe else "files/$safe"
    }

    private fun queryParam(url: String, name: String): String? {
        val query = url.substringAfter('?', "").substringBefore('#')
        if (query.isEmpty()) return null
        for (pair in query.split("&")) {
            val k = pair.substringBefore('=')
            if (k == name) {
                val v = pair.substringAfter('=', "")
                return runCatching { URLDecoder.decode(v, "UTF-8") }.getOrDefault(v)
            }
        }
        return null
    }

    /** Port of getKeyFromDownloadUrl (used for files that have no storageKey). */
    fun keyFromDownloadUrl(downloadUrl: String?, fallbackFileName: String): String {
        if (!downloadUrl.isNullOrEmpty()) {
            val key = queryParam(downloadUrl, "key")
            if (!key.isNullOrEmpty()) return objectKey(key)
        }
        return objectKey(fallbackFileName)
    }

    /** JavaScript's encodeURIComponent. */
    fun encodeUriComponent(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    /** The link the website copies to the clipboard (`/file?name=..&id=..`). */
    fun shareLink(name: String, id: String): String =
        "${AppConfig.WEB_BASE_URL}/file?name=${encodeUriComponent(name)}&id=$id"

    /** Makes a name safe to use as a file name in the Downloads folder. */
    fun sanitizeFileName(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "download" }
}
