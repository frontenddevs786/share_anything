package com.shareanything.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

object Downloader {
    /**
     * Starts a download of [url] into the public Downloads folder right away (see [DownloadService]).
     * On Android 8/9 (no scoped storage) the link is opened in the browser instead, exactly like
     * `window.open(downloadUrl)` on the website.
     */
    fun start(context: Context, url: String, fileName: String): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.startForegroundService(
                Intent(context, DownloadService::class.java)
                    .putExtra(DownloadService.EXTRA_URL, url)
                    .putExtra(DownloadService.EXTRA_NAME, fileName)
            )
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
