package com.personal.screenhud

import android.content.Context
import android.graphics.PixelFormat
import android.opengl.GLSurfaceView
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.WindowManager

/**
 * Creates and manages the fullscreen overlay WindowManager surface that shows
 * the flipped mirror output. Kept separate from HudForegroundService so the
 * view lifecycle is easy to tear down independently of the capture pipeline.
 */
class HudOutputWindow(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var glSurfaceView: GLSurfaceView? = null
    val renderer = FlipGLRenderer()

    fun show() {
        val glView = GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
        glSurfaceView = glView

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START

        Log.d("ScreenHUD", "HudOutputWindow: calling windowManager.addView")
        windowManager.addView(glView, params)
        Log.d("ScreenHUD", "HudOutputWindow: addView succeeded")
    }

    fun hide() {
        glSurfaceView?.let {
            windowManager.removeView(it)
            glSurfaceView = null
        }
    }
}