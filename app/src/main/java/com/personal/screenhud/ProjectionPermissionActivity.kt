package com.personal.screenhud

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper

/**
 * Invisible activity whose only job is to show the one-time system
 * "Start recording or casting?" dialog and forward the result Intent
 * (which contains the MediaProjection token) to HudForegroundService.
 */
class ProjectionPermissionActivity : Activity() {

    private lateinit var projectionManager: MediaProjectionManager
    private val requestCode = 2001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(projectionManager.createScreenCaptureIntent(), requestCode)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == this.requestCode && resultCode == RESULT_OK && data != null) {
            val serviceIntent = Intent(this, HudForegroundService::class.java).apply {
                putExtra(HudForegroundService.EXTRA_RESULT_CODE, resultCode)
                putExtra(HudForegroundService.EXTRA_RESULT_DATA, data)
            }
            startForegroundService(serviceIntent)
        }
        // IMPORTANT: don't finish() immediately here. Doing so drops this process's
        // importance to background before Android has scheduled HudForegroundService's
        // onStartCommand on the main thread, which races the service's startForeground()
        // call and causes ForegroundServiceDidNotStartInTimeException. A short delay
        // gives the service enough time to win that race reliably.
        Handler(Looper.getMainLooper()).postDelayed({
            finish()
            overridePendingTransition(0, 0)
        }, 600)
    }
}
