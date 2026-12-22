package com.example.blockify.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Parcel
import android.webkit.WebView
import java.io.File
import java.io.FileOutputStream

/**
 * Persists WebView navigation/scroll state and a lightweight last-frame snapshot
 * so reopening SpotiAman resumes seamlessly without staring at a blank reload screen.
 */
object WebViewSessionStore {

    private const val STATE_FILE = "webview_state.bin"
    private const val SNAPSHOT_FILE = "webview_last_frame.jpg"
    private const val MAX_STATE_BYTES = 512 * 1024

    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            true
        }
    }

    fun saveState(context: Context, webView: WebView) {
        try {
            val bundle = Bundle()
            val list = webView.saveState(bundle) ?: return
            if (list.size == 0 || bundle.isEmpty) return

            val parcel = Parcel.obtain()
            try {
                parcel.writeBundle(bundle)
                val bytes = parcel.marshall()
                if (bytes.isNotEmpty() && bytes.size <= MAX_STATE_BYTES) {
                    File(context.filesDir, STATE_FILE).writeBytes(bytes)
                }
            } finally {
                parcel.recycle()
            }
        } catch (_: Throwable) {
            // Safe ignore if WebView state serialization fails
        }
    }

    fun restoreState(context: Context, webView: WebView): Boolean {
        val file = File(context.filesDir, STATE_FILE)
        if (!file.exists() || file.length() <= 0L || file.length() > MAX_STATE_BYTES) return false
        return try {
            val bytes = file.readBytes()
            val parcel = Parcel.obtain()
            val bundle = try {
                parcel.unmarshall(bytes, 0, bytes.size)
                parcel.setDataPosition(0)
                parcel.readBundle(WebViewSessionStore::class.java.classLoader)
            } finally {
                parcel.recycle()
            }
            if (bundle == null || bundle.isEmpty) return false
            val restored = webView.restoreState(bundle)
            restored != null && restored.size > 0 && !webView.url.isNullOrBlank()
        } catch (_: Throwable) {
            runCatching { file.delete() }
            false
        }
    }

    fun captureLastFrame(context: Context, webView: WebView) {
        try {
            val w = webView.width
            val h = webView.height
            if (w <= 0 || h <= 0) return
            val scale = 0.5f
            val targetW = (w * scale).toInt().coerceIn(1, 720)
            val targetH = (h * scale).toInt().coerceIn(1, 1280)
            val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.RGB_565)
            val canvas = Canvas(bitmap)
            canvas.scale(targetW.toFloat() / w, targetH.toFloat() / h)
            webView.draw(canvas)
            val file = File(context.filesDir, SNAPSHOT_FILE)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
            }
            bitmap.recycle()
        } catch (_: Throwable) {
            // Non-critical visual cache
        }
    }

    fun loadLastFrame(context: Context): Bitmap? {
        return try {
            val file = File(context.filesDir, SNAPSHOT_FILE)
            if (!file.exists() || file.length() <= 0L) return null
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Throwable) {
            null
        }
    }
}
