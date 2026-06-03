package com.shieldvision.pro.ui.user.cameraview

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.shieldvision.pro.ui.theme.Background
import com.shieldvision.pro.ui.theme.SurfaceCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.InputStream

@Composable
fun MjpegView(
    url: String,
    okHttpClient: OkHttpClient,
    modifier: Modifier = Modifier
) {
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(url) {
        if (url.isBlank()) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            var call: okhttp3.Call? = null
            try {
                val request = Request.Builder().url(url).build()
                call = okHttpClient.newCall(request)
                val response = call.execute()
                if (!response.isSuccessful) {
                    Timber.w("MJPEG feed returned ${response.code}")
                    return@withContext
                }
                val stream = response.body?.byteStream() ?: return@withContext
                while (isActive) {
                    val jpegBytes = readNextJpegFrame(stream) ?: break
                    val bmp = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                    if (bmp != null) withContext(Dispatchers.Main) { bitmap = bmp }
                }
            } catch (e: Exception) {
                Timber.w(e, "MJPEG stream error")
            }
        }
    }

    Box(modifier = modifier.background(Background), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap             = bitmap!!.asImageBitmap(),
                contentDescription = "Live Feed",
                modifier           = Modifier.fillMaxSize(),
                contentScale       = ContentScale.Fit
            )
        } else {
            Box(Modifier.fillMaxSize().background(SurfaceCard))
        }
    }
}

/**
 * Reads bytes from the MJPEG stream until a complete JPEG frame (FF D8 ... FF D9) is found.
 * Uses a plain ByteArray buffer — no boxing, no unbounded list growth.
 */
private fun readNextJpegFrame(stream: InputStream): ByteArray? {
    val buf = ByteArrayOutputStream2()
    var prev = -1
    var inJpeg = false

    while (true) {
        val b = stream.read()
        if (b == -1) return null

        if (!inJpeg) {
            if (prev == 0xFF && b == 0xD8) {
                inJpeg = true
                buf.reset()
                buf.write(0xFF)
                buf.write(0xD8)
            }
        } else {
            buf.write(b)
            if (prev == 0xFF && b == 0xD9) {
                return buf.toByteArray()
            }
            // Safety: discard if frame grows unreasonably large
            if (buf.size() > 2_000_000) {
                buf.reset()
                inJpeg = false
            }
        }
        prev = b
    }
}

/** Minimal resettable output stream backed by a growing byte array. */
private class ByteArrayOutputStream2(initialCapacity: Int = 16384) : java.io.ByteArrayOutputStream(initialCapacity)
