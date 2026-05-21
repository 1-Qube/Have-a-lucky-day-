package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.database.AppDatabase
import com.example.data.utils.AffirmationTemplates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DailyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Log.d("DailyReceiver", "Daily morning notification alarm triggered!")
        val pendingResult = goAsync()
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getDatabase(context)
                val todayString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                var affirmationText = ""
                
                // Try to get today's existing database entry, or generate from template
                val todayEntry = db.affirmationDao().getAffirmationForDate(todayString)
                if (todayEntry != null) {
                    affirmationText = "${todayEntry.text} \nLuck today: ${todayEntry.luckPercent}%"
                } else {
                    val fallback = AffirmationTemplates.getRandomAffirmation(todayString)
                    affirmationText = "${fallback.text} \nLuck today: ${fallback.luckPercent}%"
                }
                
                showNotification(context, affirmationText)
            } catch (e: Exception) {
                Log.e("DailyReceiver", "Error sending daily notification", e)
                showNotification(context, "Believe in yourself and make today yours.")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(context: Context, text: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "LUCKY_DAY_NOTIFICATIONS"
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Daily Blessings & Luck",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Delivers morning wellness affirmations and daily lucky day wishes."
            }
            notificationManager.createNotificationChannel(channel)
        }
        
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.btn_star_big_on) // beautiful default star icon
            .setContentTitle("Your Morning Lucky Affirmation 🌅")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
            
        notificationManager.notify(101, notification)
    }
}
