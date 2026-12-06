package com.shareanything.app

/**
 * Endpoints used by the website (see src/redux/reduxSlicer.js and src/lib/cloudflareUploadClient.js).
 * The app talks to exactly the same backends, so files uploaded here show up on the website and vice versa.
 */
object AppConfig {
    /** Metadata server (list / upload record / unlock / delete). */
    const val METADATA_BASE_URL = "https://share-anything-server.vercel.app/api/v1"

    /** Deployed Next.js site. Hosts /api/storage (Cloudflare R2 presigned URLs) and the public /file page. */
    const val WEB_BASE_URL = "https://share-anything.netlify.app"

    /** Returns every file (public and password protected) for the ADMIN tab. */
    const val ADMIN_ALL_FILES_URL = "https://share-anything-server.vercel.app/api/v1/admin/all-files"

    const val STORAGE_API_URL = "$WEB_BASE_URL/api/storage"

    /** Files are removed automatically after this many days (RemainingDaysTimer.js / files/page.js). */
    const val EXPIRY_DAYS = 7

    /**
     * Passcode that unlocks the ADMIN tab. CHANGE THIS before you publish the app.
     * Note: this is a client-side gate only - anyone who decompiles the APK can read it.
     */
    const val ADMIN_PASSCODE = "admin@123"
}
