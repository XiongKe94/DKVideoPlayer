package xyz.doikki.videoplayer.util

import android.net.Uri

@Suppress("UseKtx")
fun String?.toTryUri(): Uri? {
    if (this == null) return null
    return try {
        Uri.parse(this)
    } catch (e: Exception) {
        null
    }
}
