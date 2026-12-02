package com.example.mymoney.notification

import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Dịch vụ nhận thông báo đẩy từ Firebase Cloud Messaging (FCM).
 * Tự đăng ký topic "all_users" để admin có thể gửi thông báo tới toàn bộ người dùng từ Firebase Console.
 */
class VcnMessagingService : FirebaseMessagingService() {

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        subscribeToAllUsersTopic()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Thông báo từ VCN"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: message.data["message"]
        if (body.isNullOrBlank()) return

        ReminderScheduler.ensureNotificationChannel(applicationContext)
        ReminderReceiver.showNotification(
            context = applicationContext,
            title = title,
            body = body,
            channelId = ReminderScheduler.BROADCAST_CHANNEL_ID,
            notificationId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
        )
    }

    companion object {
        const val TOPIC_ALL_USERS = "all_users"

        fun subscribeToAllUsersTopic() {
            try {
                FirebaseMessaging.getInstance().subscribeToTopic(TOPIC_ALL_USERS)
            } catch (_: Throwable) {
                // Bỏ qua an toàn nếu thiết bị không hỗ trợ Google Play Services
            }
        }
    }
}
