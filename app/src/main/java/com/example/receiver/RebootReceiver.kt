package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class RebootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d("RebootReceiver", "Boot completed! Rescheduling lucky morning alarms...")
            val prefs = context.getSharedPreferences("lucky_presets", Context.MODE_PRIVATE)
            val enabled = prefs.getBoolean("notifications_enabled", false)
            if (enabled) {
                val hour = prefs.getInt("notif_hour", 8)
                val minute = prefs.getInt("notif_minute", 0)
                AlarmScheduler.scheduleDailyNotification(context, hour, minute)
            }
        }
    }
}
