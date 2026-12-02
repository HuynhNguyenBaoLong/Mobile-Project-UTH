package com.example.mymoney.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import java.util.Calendar

object ReminderScheduler {

    const val ACTION_DAILY_REMINDER = "com.example.mymoney.ACTION_DAILY_REMINDER"
    const val CHANNEL_ID = "vcn_daily_reminder"
    const val BUDGET_CHANNEL_ID = "vcn_budget_alert"
    const val BROADCAST_CHANNEL_ID = "vcn_broadcast_updates"
    const val NOTIFICATION_ID = 2030
    const val TEST_NOTIFICATION_ID = 2031
    const val BUDGET_NOTIFICATION_ID = 2032

    private const val PREFS_NAME = "vcn_reminder_prefs"
    private const val KEY_ENABLED = "reminder_enabled"
    private const val KEY_HOUR = "reminder_hour"
    private const val KEY_MINUTE = "reminder_minute"
    private const val REQUEST_CODE_REMINDER = 1001

    /**
     * Kiểm tra quyền POST_NOTIFICATIONS (Android 13+) VÀ trạng thái bật thông báo hệ thống của app.
     */
    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", context.packageName, null)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // Bỏ qua an toàn nếu thiết bị không có Activity cài đặt tương ứng
        }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Nhắc nhở ghi chi tiêu",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Thông báo hằng ngày nhắc ghi chép thu chi trên VCN"
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(BUDGET_CHANNEL_ID) == null) {
                val budgetChannel = NotificationChannel(
                    BUDGET_CHANNEL_ID,
                    "Cảnh báo ngân sách 80%",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Cảnh báo khi danh mục chi tiêu sắp chạm hoặc vượt ngân sách tháng"
                }
                manager.createNotificationChannel(budgetChannel)
            }
            if (manager.getNotificationChannel(BROADCAST_CHANNEL_ID) == null) {
                val broadcastChannel = NotificationChannel(
                    BROADCAST_CHANNEL_ID,
                    "Thông báo từ VCN",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Thông báo cập nhật, mẹo tài chính và tin nhắn từ đội ngũ VCN"
                }
                manager.createNotificationChannel(broadcastChannel)
            }
        }
    }

    fun sendTestNotification(context: Context): Boolean {
        return ReminderReceiver.showNotification(
            context = context,
            title = "Thông báo VCN hoạt động bình thường!",
            body = "Bạn đã cấp quyền thành công. VCN sẽ nhắc ghi chi tiêu đúng lịch bạn đã chọn.",
            channelId = CHANNEL_ID,
            notificationId = TEST_NOTIFICATION_ID
        )
    }

    fun sendBudgetAlertNotification(context: Context, title: String, body: String): Boolean {
        return ReminderReceiver.showNotification(
            context = context,
            title = title,
            body = body,
            channelId = BUDGET_CHANNEL_ID,
            notificationId = BUDGET_NOTIFICATION_ID
        )
    }

    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
        if (!hasNotificationPermission(context)) return
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)

        saveEnabledPrefs(context, hour = safeHour, minute = safeMinute)
        ensureNotificationChannel(context)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context)
        val triggerAtMillis = computeNextTriggerMillis(safeHour, safeMinute)

        scheduleAlarm(alarmManager, triggerAtMillis, pendingIntent)
    }

    fun cancelReminder(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_ENABLED, false)
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun rescheduleIfEnabled(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        if (!enabled || !hasNotificationPermission(context)) return
        val hour = prefs.getInt(KEY_HOUR, 20)
        val minute = prefs.getInt(KEY_MINUTE, 30)
        scheduleDailyReminder(context, hour, minute)
    }

    fun syncFromSettings(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        if (enabled && hasNotificationPermission(context)) {
            scheduleDailyReminder(context, hour, minute)
        } else {
            cancelReminder(context)
        }
    }

    private fun saveEnabledPrefs(context: Context, hour: Int, minute: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_ENABLED, true)
            putInt(KEY_HOUR, hour)
            putInt(KEY_MINUTE, minute)
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun computeNextTriggerMillis(hour: Int, minute: Int): Long {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Nếu thời điểm trong ngày đã qua (hoặc chỉ còn dưới 5 giây), chuyển sang ngày mai
        if (cal.timeInMillis <= now + 5_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun scheduleAlarm(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }
}
