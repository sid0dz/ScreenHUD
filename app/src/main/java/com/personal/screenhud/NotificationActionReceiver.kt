package com.personal.screenhud

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Handles the "Stop HUD" notification action tap. Forwards a stop command to
 * HudForegroundService, which tears down capture/GL resources and broadcasts
 * ACTION_HUD_STOPPED so BubbleService can restore the idle bubble.
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == HudForegroundService.ACTION_STOP) {
            val serviceIntent = Intent(context, HudForegroundService::class.java).apply {
                action = HudForegroundService.ACTION_STOP
            }
            context.startService(serviceIntent)
        }
    }
}
