package com.example.mymoney.data.local

import android.content.Context
import androidx.core.content.edit
import com.example.mymoney.data.remote.LoadedUserData

data class UserPrefsData(
    val dailyReminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val alertAt80Percent: Boolean,
    val autoApplyNextMonth: Boolean,
    val currencyCode: String,
    val darkModeEnabled: Boolean,
    val dailyLimit: Double,
    val userAvatarData: String?
)

/**
 * Lưu trữ dữ liệu đơn giản dạng Key-Value bằng SharedPreferences cho từng tài khoản:
 * giao diện Sáng/Tối, đơn vị tiền tệ, nhắc nhở hằng ngày, hạn mức ngày, ảnh đại diện và trạng thái đồng bộ.
 */
class VcnPreferencesManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val uiPrefs = appContext.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "vcn_user_prefs"
        private const val UI_PREFS_NAME = "vcn_ui_prefs"
        private const val KEY_DARK_MODE_CACHE = "dark_mode_cache"
    }

    private fun key(uid: String, field: String): String = "u_${uid}_$field"

    fun isSeeded(uid: String): Boolean = prefs.getBoolean(key(uid, "seeded"), false)

    fun hasPendingSync(uid: String): Boolean = prefs.getBoolean(key(uid, "pending_sync"), false)

    fun getLastSyncedAt(uid: String): Long = prefs.getLong(key(uid, "last_synced_at"), 0L)

    fun saveUserPreferences(uid: String, data: LoadedUserData, markPendingSync: Boolean) {
        prefs.edit {
            putBoolean(key(uid, "seeded"), true)
            putBoolean(key(uid, "daily_reminder"), data.dailyReminderEnabled)
            putInt(key(uid, "reminder_hour"), data.reminderHour)
            putInt(key(uid, "reminder_minute"), data.reminderMinute)
            putBoolean(key(uid, "alert_80"), data.alertAt80Percent)
            putBoolean(key(uid, "auto_next_month"), data.autoApplyNextMonth)
            putString(key(uid, "currency_code"), data.currencyCode)
            putBoolean(key(uid, "dark_mode"), data.darkModeEnabled)
            putLong(key(uid, "daily_limit_bits"), java.lang.Double.doubleToRawLongBits(data.dailyLimit))
            putString(key(uid, "avatar_data"), data.userAvatarData ?: "")
            if (markPendingSync) {
                putBoolean(key(uid, "pending_sync"), true)
            } else {
                putBoolean(key(uid, "pending_sync"), false)
                putLong(key(uid, "last_synced_at"), System.currentTimeMillis())
            }
        }
        uiPrefs.edit {
            putBoolean(KEY_DARK_MODE_CACHE, data.darkModeEnabled)
        }
    }

    fun readUserPreferences(uid: String): UserPrefsData? {
        if (!isSeeded(uid)) return null
        val limitBitsKey = key(uid, "daily_limit_bits")
        val dailyLimit = if (prefs.contains(limitBitsKey)) {
            java.lang.Double.longBitsToDouble(prefs.getLong(limitBitsKey, 0L))
        } else {
            500_000.0
        }
        val avatar = prefs.getString(key(uid, "avatar_data"), "")?.takeIf { it.isNotBlank() }
        return UserPrefsData(
            dailyReminderEnabled = prefs.getBoolean(key(uid, "daily_reminder"), false),
            reminderHour = prefs.getInt(key(uid, "reminder_hour"), 20),
            reminderMinute = prefs.getInt(key(uid, "reminder_minute"), 30),
            alertAt80Percent = prefs.getBoolean(key(uid, "alert_80"), true),
            autoApplyNextMonth = prefs.getBoolean(key(uid, "auto_next_month"), true),
            currencyCode = prefs.getString(key(uid, "currency_code"), "VND") ?: "VND",
            darkModeEnabled = prefs.getBoolean(key(uid, "dark_mode"), false),
            dailyLimit = dailyLimit,
            userAvatarData = avatar
        )
    }

    fun clearPendingSync(uid: String) {
        prefs.edit {
            putBoolean(key(uid, "pending_sync"), false)
            putLong(key(uid, "last_synced_at"), System.currentTimeMillis())
        }
    }

    fun clearUserPreferences(uid: String) {
        val prefix = "u_${uid}_"
        val keysToRemove = prefs.all.keys.filter { it.startsWith(prefix) }
        if (keysToRemove.isEmpty()) return
        prefs.edit {
            keysToRemove.forEach { remove(it) }
        }
    }
}
