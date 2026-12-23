package com.chatheart.assistant.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Base64
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Keeps one virtual display mirroring the screen for the whole session (Android 14 only allows
 * one per screen-capture permission) and always holds the most recent frame, so a screenshot
 * is available instantly, even when the screen has not changed.
 */
class ScreenGrabber(
    private val context: Context,
    private val projection: MediaProjection,
) {
    private val thread = HandlerThread("screen-grabber").apply { start() }
    private val handler = Handler(thread.looper)
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var latest: Image? = null
    private val lock = Any()

    fun start() {
        val (w, h, dpi) = screenSize()
        val r = newReader(w, h)
        display = projection.createVirtualDisplay(
            "assistant-screen", w, h, dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            r.surface, null, handler,
        )
    }

    /** Call when the screen rotates so screenshots keep the right shape. */
    fun onScreenChanged() {
        val vd = display ?: return
        val (w, h, dpi) = screenSize()
        val current = reader ?: return
        if (current.width == w && current.height == h) return
        val r = newReader(w, h)
        vd.resize(w, h, dpi)
        vd.surface = r.surface
        handler.post {
            synchronized(lock) {
                latest?.close()
                latest = null
            }
            current.close()
        }
    }

    private fun newReader(w: Int, h: Int): ImageReader {
        val r = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 3)
        r.setOnImageAvailableListener({ ir ->
            val img = try {
                ir.acquireLatestImage()
            } catch (e: IllegalStateException) {
                null
            } ?: return@setOnImageAvailableListener
            synchronized(lock) {
                latest?.close()
                latest = img
            }
        }, handler)
        reader = r
        return r
    }

    private fun screenSize(): Triple<Int, Int, Int> {
        val dpi = context.resources.displayMetrics.densityDpi
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            return Triple(b.width(), b.height(), dpi)
        }
        val real = DisplayMetrics()
        @Suppress("DEPRECATION")
        context.getSystemService(DisplayManager::class.java)
            .getDisplay(Display.DEFAULT_DISPLAY).getRealMetrics(real)
        return Triple(real.widthPixels, real.heightPixels, dpi)
    }

    /** Latest frame as a downscaled JPEG in base64, or null if no frame has arrived yet. */
    fun captureJpegBase64(maxEdge: Int = 1280, quality: Int = 80): String? {
        val bitmap = synchronized(lock) {
            val img = latest ?: return null
            try {
                toBitmap(img)
            } catch (e: IllegalStateException) {
                return null
            }
        }
        val scale = maxEdge.toFloat() / max(bitmap.width, bitmap.height)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
                .also { bitmap.recycle() }
        } else bitmap
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        scaled.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun toBitmap(img: Image): Bitmap {
        val plane = img.planes[0]
        val rowPadding = plane.rowStride - plane.pixelStride * img.width
        val padded = Bitmap.createBitmap(
            img.width + rowPadding / plane.pixelStride, img.height, Bitmap.Config.ARGB_8888,
        )
        plane.buffer.rewind()
        padded.copyPixelsFromBuffer(plane.buffer)
        return if (rowPadding == 0) padded else {
            Bitmap.createBitmap(padded, 0, 0, img.width, img.height).also { padded.recycle() }
        }
    }

    fun stop() {
        display?.release()
        display = null
        handler.post {
            synchronized(lock) {
                latest?.close()
                latest = null
            }
            reader?.close()
            reader = null
            thread.quitSafely()
        }
    }
}
