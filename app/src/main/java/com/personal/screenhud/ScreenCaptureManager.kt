package com.personal.screenhud

import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.projection.MediaProjection
import android.util.DisplayMetrics
import android.view.Surface
import android.view.WindowManager

/**
 * Sets up the MediaProjection -> VirtualDisplay pipeline. The VirtualDisplay's
 * output Surface is backed by the GL SurfaceTexture from FlipGLRenderer, so
 * captured frames land directly on the GPU path (no CPU bitmap round-trip).
 */
class ScreenCaptureManager(
    private val context: Context,
    private val mediaProjection: MediaProjection
) {

    private var virtualDisplay: VirtualDisplay? = null

    fun start(surfaceTexture: SurfaceTexture) {
        val metrics = DisplayMetrics()
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)

        // Mirroring doesn't need full native res; cap for lower latency + less GPU load.
        val targetWidth = minOf(metrics.widthPixels, 1280)
        val scale = targetWidth.toFloat() / metrics.widthPixels
        val targetHeight = (metrics.heightPixels * scale).toInt()

        surfaceTexture.setDefaultBufferSize(targetWidth, targetHeight)
        val surface = Surface(surfaceTexture)

        virtualDisplay = mediaProjection.createVirtualDisplay(
            "ScreenHUD-Capture",
            targetWidth,
            targetHeight,
            metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            surface,
            null,
            null
        )
    }

    fun stop() {
        virtualDisplay?.release()
        virtualDisplay = null
        mediaProjection.stop()
    }
}
