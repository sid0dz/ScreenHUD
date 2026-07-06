package com.personal.screenhud

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout

/** Broadcast action sent by HudForegroundService when the HUD is stopped, telling the
 *  bubble to reappear in its idle state. Kept as a plain broadcast (not a direct service
 *  reference) since the two services don't share an instance. */
const val ACTION_HUD_STOPPED = "com.personal.screenhud.ACTION_HUD_STOPPED"

/**
 * Owns the floating "chat head" style bubble.
 *
 * States:
 *  - IDLE   : 10% opacity, just sitting there, draggable
 *  - ARMED  : 100% opacity after first tap, reverts to IDLE after [armTimeoutMs] with no follow-up tap
 *  - (tap while ARMED) -> requests MediaProjection permission via MainActivity-less flow and
 *    starts HudForegroundService, then hides the bubble entirely.
 */
class BubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var bubbleView: View
    private lateinit var params: WindowManager.LayoutParams

    private var isArmed = false
    private val armTimeoutMs = 7000L
    private val armHandler = Handler(Looper.getMainLooper())
    private val revertToIdleRunnable = Runnable { setIdle() }

    // drag tracking
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var isDragging = false

    private val hudStoppedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            restoreBubble()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val filter = IntentFilter(ACTION_HUD_STOPPED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(hudStoppedReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(hudStoppedReceiver, filter)
        }

        bubbleView = LayoutInflater.from(this).inflate(R.layout.layout_bubble, null)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 0
        params.y = 300

        windowManager.addView(bubbleView, params)
        setIdle()

        bubbleView.setOnTouchListener { _, event -> handleTouch(event) }
    }

    private fun handleTouch(event: MotionEvent): Boolean {
        val circle = bubbleView.findViewById<View>(R.id.bubble_circle)
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                initialX = params.x
                initialY = params.y
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                isDragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - initialTouchX).toInt()
                val dy = (event.rawY - initialTouchY).toInt()
                if (kotlin.math.abs(dx) > 12 || kotlin.math.abs(dy) > 12) {
                    isDragging = true
                }
                params.x = initialX + dx
                params.y = initialY + dy
                windowManager.updateViewLayout(bubbleView, params)
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!isDragging) {
                    onBubbleTapped()
                } else {
                    snapToNearestEdge()
                }
                return true
            }
        }
        return false
    }

    private fun onBubbleTapped() {
        if (!isArmed) {
            setArmed()
        } else {
            armHandler.removeCallbacks(revertToIdleRunnable)
            startHud()
        }
    }

    private fun setIdle() {
        isArmed = false
        bubbleView.findViewById<View>(R.id.bubble_circle).alpha = 0.10f
    }

    private fun setArmed() {
        isArmed = true
        bubbleView.findViewById<View>(R.id.bubble_circle).alpha = 1.0f
        armHandler.removeCallbacks(revertToIdleRunnable)
        armHandler.postDelayed(revertToIdleRunnable, armTimeoutMs)
    }

    private fun snapToNearestEdge() {
        val displayWidth = resources.displayMetrics.widthPixels
        val bubbleWidthPx = bubbleView.width.takeIf { it > 0 } ?: 64
        params.x = if (params.x + bubbleWidthPx / 2 < displayWidth / 2) 0 else displayWidth - bubbleWidthPx
        windowManager.updateViewLayout(bubbleView, params)
    }

    private fun startHud() {
        // Hide the bubble while the HUD is active (see plan §4: avoid it appearing in the mirror).
        bubbleView.visibility = View.GONE

        val intent = Intent(this, ProjectionPermissionActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    /** Triggered via ACTION_HUD_STOPPED broadcast when the HUD is stopped, to restore the bubble. */
    private fun restoreBubble() {
        bubbleView.visibility = View.VISIBLE
        setIdle()
    }

    override fun onDestroy() {
        super.onDestroy()
        armHandler.removeCallbacks(revertToIdleRunnable)
        unregisterReceiver(hudStoppedReceiver)
        if (::windowManager.isInitialized && ::bubbleView.isInitialized) {
            windowManager.removeView(bubbleView)
        }
    }
}
