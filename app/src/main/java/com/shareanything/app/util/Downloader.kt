package com.shareanything.app.util

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment

object Downloader {
    /**
     * Starts a download of [url] into the public Downloads folder (with a system notification).
     * The website's download link answers with a 302 redirect to a signed R2 URL, which
     * DownloadManager follows. On Android 8/9 (no scoped storage) the link is opened in the
     * browser instead, exactly like `window.open(downloadUrl)` on the website.
     */
    fun start(context: Context, url: String, fileName: String): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(fileName)
                .setDescription("Share Anything")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    Format.sanitizeFileName(fileName),
                )
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
        } else {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        true
    } catch (e: Exception) {
        false
    }
}
