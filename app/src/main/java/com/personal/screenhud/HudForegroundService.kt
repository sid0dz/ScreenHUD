package com.personal.screenhud

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat

/**
 * Owns the whole HUD lifecycle while it's active:
 *  - holds the MediaProjection token
 *  - starts ScreenCaptureManager (VirtualDisplay) once the GL surface is ready
 *  - shows the fullscreen flipped output window
 *  - posts the persistent "Stop HUD" notification (see plan §3 for why a
 *    notification is used instead of a tap on the mirrored glass)
 */
class HudForegroundService : Service() {

    companion object {
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        const val ACTION_STOP = "com.personal.screenhud.ACTION_STOP_FROM_NOTIFICATION"
        private const val NOTIFICATION_ID = 42
        private const val CHANNEL_ID = "screenhud_hud_channel"
    }

    private var mediaProjection: MediaProjection? = null
    private var captureManager: ScreenCaptureManager? = null
    private var outputWindow: HudOutputWindow? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("ScreenHUD", "onStartCommand called, action=${intent?.action}")
        // Call startForeground() as the very first thing this method does — before
        // parsing any intent extras — to close the race window against the calling
        // activity's process-importance dropping when it finishes right after
        // starting this service. See README/plan notes on ForegroundServiceDidNotStartInTimeException.
        startForeground(NOTIFICATION_ID, buildNotification())
        Log.d("ScreenHUD", "startForeground() returned")

        if (intent?.action == ACTION_STOP) {
            stopHud()
            return START_NOT_STICKY
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val resultData = intent?.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)
        Log.d("ScreenHUD", "resultCode=$resultCode resultData=${resultData != null}")

        if (resultData == null || resultCode == Int.MIN_VALUE) {
            Log.d("ScreenHUD", "Missing projection data, stopping")
            Log.d("ScreenHUD", "resultCode: $resultCode")
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            Log.d("ScreenHUD", "Getting MediaProjection")
            val projectionManager =
                getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = projectionManager.getMediaProjection(resultCode, resultData)
            mediaProjection = projection
            Log.d("ScreenHUD", "Got MediaProjection: $projection")

            // Android 14+ requires a registered callback before createVirtualDisplay() is
            // called, otherwise it throws SecurityException("Media projections require a
            // registered callback..."). Also good practice: react if the OS revokes the
            // projection mid-session (e.g. user stops it from the system status bar chip).
            projection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    Log.d("ScreenHUD", "MediaProjection.Callback.onStop() fired")
                    stopHud()
                }
            }, null)
            Log.d("ScreenHUD", "Registered MediaProjection callback")

            val window = HudOutputWindow(this)
            outputWindow = window
            window.renderer.onSurfaceReady = { surfaceTexture ->
                Log.d("ScreenHUD", "GL onSurfaceReady fired, starting capture")
                val manager = ScreenCaptureManager(this, projection)
                captureManager = manager
                manager.start(surfaceTexture)
                Log.d("ScreenHUD", "ScreenCaptureManager.start() returned")
            }
            Log.d("ScreenHUD", "Calling window.show()")
            window.show()
            Log.d("ScreenHUD", "window.show() returned")
        } catch (e: Exception) {
            Log.e("ScreenHUD", "Failed to start HUD capture", e)
            Toast.makeText(this, "ScreenHUD failed to start: ${e.message}", Toast.LENGTH_LONG).show()
            stopHud()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    private fun stopHud() {
        captureManager?.stop()
        captureManager = null
        outputWindow?.hide()
        outputWindow = null
        mediaProjection = null

        sendBroadcast(Intent(ACTION_HUD_STOPPED).setPackage(packageName))

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ScreenHUD active",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }

        val stopIntent = Intent(this, NotificationActionReceiver::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.hud_notification_title))
            .setContentText(getString(R.string.hud_notification_text))
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.action_stop), stopPendingIntent)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        captureManager?.stop()
        outputWindow?.hide()
    }
}