package com.shareanything.app.util

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Running downloads, published by [DownloadService] and shown in the app header. */
object DownloadStatus {
    var count by mutableStateOf(0)
    /** 0..1, or null while the size is unknown. */
    var progress by mutableStateOf<Float?>(null)
}
