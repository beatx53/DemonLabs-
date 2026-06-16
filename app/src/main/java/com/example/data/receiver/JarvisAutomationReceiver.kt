package com.example.data.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.database.JarvisDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class JarvisAutomationReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_MORNING_ALARM = "com.example.ACTION_MORNING_ALARM"
        const val ACTION_TASK_AUTOMATION = "com.example.ACTION_TASK_AUTOMATION"
        
        const val EXTRA_TASK_ID = "extra_task_id"
        
        private const val CHANNEL_ID = "jarvis_notifications"
        private const val CHANNEL_NAME = "J.A.R.V.I.S. Personal Assistant"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        Log.d("JarvisReceiver", "Received broadcast: ${intent?.action}")
        val action = intent?.action ?: return
        
        createNotificationChannel(context)

        when (action) {
            ACTION_MORNING_ALARM -> {
                Log.d("JarvisReceiver", "Morning alarm triggered!")
                // Launch MainActivity to play the morning voice greeting briefing
                val startAppIntent = Intent(context, MainActivity::class.java).apply {
                    this.action = ACTION_MORNING_ALARM
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                
                val pendingIntent = PendingIntent.getActivity(context, 0, startAppIntent, flags)
                
                val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("J.A.R.V.I.S. Wake Up Call")
                    .setContentText("Good Morning! TAP here to play your smart morning routine briefing.")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build()

                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.notify(101, notification)
                
                // Immediately open MainActivity so it speaks even if asleep
                context.startActivity(startAppIntent)
            }
            ACTION_TASK_AUTOMATION -> {
                val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1)
                Log.d("JarvisReceiver", "Automation task triggered! Task id: $taskId")
                if (taskId != -1) {
                    executeTaskAutomation(context, taskId)
                }
            }
        }
    }

    private fun executeTaskAutomation(context: Context, taskId: Int) {
        val database = JarvisDatabase.getDatabase(context)
        CoroutineScope(Dispatchers.IO).launch {
            val list = database.dao.getPendingTasks(0) // Read all
            val task = list.find { it.id == taskId }
            if (task != null) {
                // Update Completed in DB
                database.dao.setTaskCompleted(taskId, true)
                
                // Create native intent depending on task type
                val intent = when (task.taskType) {
                    "WHATSAPP" -> {
                        Intent(Intent.ACTION_VIEW).apply {
                            val url = "https://api.whatsapp.com/send?phone=${task.contactPhone}&text=" + Uri.encode(task.message)
                            data = Uri.parse(url)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                    }
                    "SMS" -> {
                        Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("smsto:${task.contactPhone}")
                            putExtra("sms_body", task.message)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                    }
                    "CALL" -> {
                        Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:${task.contactPhone}")
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                    }
                    else -> null
                }

                if (intent != null) {
                    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    } else {
                        PendingIntent.FLAG_UPDATE_CURRENT
                    }
                    
                    // Create pending intent to trigger the action
                    val pendingIntent = PendingIntent.getActivity(
                        context,
                        taskId,
                        intent,
                        flags
                    )

                    val notificationTitle = "J.A.R.V.I.S. Task Automation"
                    val notificationBody = "Time to send ${task.taskType} to ${task.contactName}. Tap to launch."
                    
                    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle(notificationTitle)
                        .setContentText(notificationBody)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setContentIntent(pendingIntent)
                        .setAutoCancel(true)
                        .build()

                    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.notify(taskId, notification)
                    
                    // Launch activity immediately to make it fully autonomous!
                    try {
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        Log.e("JarvisReceiver", "Failed to auto-start automation activity: ", e)
                    }
                }
            }
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val descriptionText = "Notifications from your Personal Assistant J.A.R.V.I.S."
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = descriptionText
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}
