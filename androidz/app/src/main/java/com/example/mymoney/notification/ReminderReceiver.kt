package com.example.mymoney.notification

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.mymoney.MainActivity
import com.example.mymoney.R

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                ReminderScheduler.rescheduleIfEnabled(context)
            }

            ReminderScheduler.ACTION_DAILY_REMINDER -> {
                showNotification(
                    context = context,
                    title = "Nhắc nhở ghi chi tiêu VCN",
                    body = "Đừng quên ghi lại các khoản thu chi hôm nay để theo dõi ngân sách chính xác nhé!",
                    channelId = ReminderScheduler.CHANNEL_ID,
                    notificationId = ReminderScheduler.NOTIFICATION_ID
                )
                // Tự động đặt lại lịch cho ngày hôm sau
                ReminderScheduler.rescheduleIfEnabled(context)
            }
        }
    }

    companion object {
        fun showNotification(
            context: Context,
            title: String,
            body: String,
            channelId: String = ReminderScheduler.CHANNEL_ID,
            notificationId: Int = ReminderScheduler.NOTIFICATION_ID
        ): Boolean {
            if (!ReminderScheduler.hasNotificationPermission(context)) return false

            ReminderScheduler.ensureNotificationChannel(context)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_vcn)
                .setColor(0xFFFF6E1A.toInt())
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            return try {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
                true
            } catch (_: SecurityException) {
                false
            }
        }
    }
}
