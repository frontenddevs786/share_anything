package com.shareanything.app.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.shareanything.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Downloads files into the public Downloads folder as soon as they are requested, with a
 * pop-up progress notification. (DownloadManager schedules downloads itself and only posts
 * a quiet notification, which is why it is not used.)
 */
@RequiresApi(Build.VERSION_CODES.Q)
class DownloadService : Service() {

    private class Task(val id: Int, val name: String) {
        @Volatile var done = 0L
        @Volatile var total = -1L
    }

    // Everything that touches [active] runs on the main thread.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val active = LinkedHashMap<Int, Task>()
    private val slots = Semaphore(3)
    private var nextId = 100
    private var ticking = false

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val notifications by lazy { getSystemService(NotificationManager::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // HIGH importance is what makes the notification pop up on screen.
        notifications.deleteNotificationChannel("downloads_active")
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL_PROGRESS, "Active downloads", NotificationManager.IMPORTANCE_HIGH)
        )
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL_DONE, "Finished downloads", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            stopAll()
            return START_NOT_STICKY
        }
        val url = intent?.getStringExtra(EXTRA_URL)
        val name = intent?.getStringExtra(EXTRA_NAME)
        if (url == null || name == null) {
            if (active.isEmpty()) stopSelf()
            return START_NOT_STICKY
        }

        val alert = active.isEmpty() // pop up once per batch, not once per file
        val task = Task(nextId++, name)
        active[task.id] = task
        ServiceCompat.startForeground(
            this, FOREGROUND_ID, progressNotification(alert), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        startTicker()

        scope.launch {
            try {
                val uri = slots.withPermit { withContext(Dispatchers.IO) { download(url, task) } }
                showFinished(task, uri)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showFinished(task, null)
            } finally {
                active.remove(task.id)
                if (active.isEmpty()) stopAll()
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun download(url: String, task: Task): Uri = kotlinx.coroutines.coroutineScope {
        val call = http.newCall(Request.Builder().url(url).build())
        // Cancel the request if the user cancels while we are blocked on the network.
        val watcher = launch(Dispatchers.Default) {
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                call.cancel()
            }
        }
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val body = response.body ?: throw IOException("Empty response")
                task.total = body.contentLength()

                val fileName = Format.sanitizeFileName(task.name)
                val mime = MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(fileName.substringAfterLast('.', "").lowercase())
                    ?: "application/octet-stream"
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IOException("Unable to create the file")
                var complete = false
                try {
                    (contentResolver.openOutputStream(uri) ?: throw IOException("Unable to write the file"))
                        .use { output ->
                            val input = body.byteStream()
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                ensureActive()
                                val n = input.read(buffer)
                                if (n < 0) break
                                output.write(buffer, 0, n)
                                task.done += n
                            }
                        }
                    val published = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                    contentResolver.update(uri, published, null, null)
                    complete = true
                    uri
                } finally {
                    if (!complete) contentResolver.delete(uri, null, null) // no half files
                }
            }
        } finally {
            watcher.cancel()
        }
    }

    private fun startTicker() {
        if (ticking) return
        ticking = true
        scope.launch {
            while (isActive && active.isNotEmpty()) {
                delay(700)
                if (active.isNotEmpty()) notifications.notify(FOREGROUND_ID, progressNotification(false))
            }
            ticking = false
        }
    }

    private fun progressNotification(alert: Boolean): Notification {
        val tasks = active.values.toList()
        val known = tasks.isNotEmpty() && tasks.all { it.total > 0 }
        val percent = if (known) (tasks.sumOf { it.done } * 100 / tasks.sumOf { it.total }).toInt() else 0
        val cancel = PendingIntent.getService(
            this, 0, Intent(this, DownloadService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE,
        )
        DownloadStatus.count = tasks.size
        DownloadStatus.progress = if (known) percent / 100f else null
        return NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(tasks.singleOrNull()?.name ?: "Downloading ${tasks.size} files")
            .setContentText(if (known) "Downloading… $percent%" else "Downloading…")
            .setProgress(100, percent, !known)
            .setOngoing(true)
            .setOnlyAlertOnce(!alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, "Cancel", cancel)
            .build()
    }

    /** [uri] is null when the download failed. Tapping a finished download opens the file. */
    private fun showFinished(task: Task, uri: Uri?) {
        val builder = NotificationCompat.Builder(this, CHANNEL_DONE)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(task.name)
            .setContentText(if (uri != null) "Download complete" else "Download failed")
            .setAutoCancel(true)
        if (uri != null) {
            val open = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, contentResolver.getType(uri))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            builder.setContentIntent(
                PendingIntent.getActivity(
                    this, task.id, open,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            )
        }
        // A time based id so a later download does not overwrite this notification.
        notifications.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), builder.build())
    }

    private fun stopAll() {
        scope.coroutineContext[kotlinx.coroutines.Job]?.let { job ->
            job.children.forEach { it.cancel() }
        }
        active.clear()
        DownloadStatus.count = 0
        ticking = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** Android 15 limits how long a data sync service may run. */
    override fun onTimeout(startId: Int, fgsType: Int) = stopAll()

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_NAME = "name"
        private const val ACTION_CANCEL = "com.shareanything.app.CANCEL_DOWNLOADS"
        private const val CHANNEL_PROGRESS = "downloads_progress_v2"
        private const val CHANNEL_DONE = "downloads_done"
        private const val FOREGROUND_ID = 1
    }
}
