package com.example.mymoney.data.local

import android.content.Context
import com.example.mymoney.data.remote.LoadedUserData
import java.util.concurrent.Executors

/**
 * Kho lưu trữ ngoại tuyến cục bộ kết hợp:
 * - SQLite (VcnSqliteHelper): lưu trữ dữ liệu có cấu trúc dạng bảng (giao dịch, ví, danh mục, mẫu nhanh, ngân sách, thông báo, hàng đợi xóa).
 * - SharedPreferences (VcnPreferencesManager): lưu trữ cài đặt đơn giản (giao diện Sáng/Tối, tiền tệ, nhắc nhở, hạn mức ngày, avatar, trạng thái đồng bộ).
 */
class SqliteLocalFinanceStore(context: Context) : LocalFinanceStore {

    private val sqliteHelper = VcnSqliteHelper(context)
    private val prefsManager = VcnPreferencesManager(context)
    private val ioExecutor = Executors.newSingleThreadExecutor()

    override fun loadSnapshot(uid: String): LocalUserSnapshot? {
        return try {
            ioExecutor.submit<LocalUserSnapshot?> {
                val userPrefs = prefsManager.readUserPreferences(uid)
                val tables = sqliteHelper.readTablesForUser(uid)
                if (userPrefs == null && tables.isEmpty()) {
                    return@submit null
                }
                val data = LoadedUserData(
                    seeded = true,
                    transactions = tables.transactions,
                    wallets = tables.wallets,
                    categories = tables.categories,
                    templates = tables.templates,
                    budgets = tables.budgets,
                    notifications = tables.notifications,
                    dailyReminderEnabled = userPrefs?.dailyReminderEnabled ?: false,
                    reminderHour = userPrefs?.reminderHour ?: 20,
                    reminderMinute = userPrefs?.reminderMinute ?: 30,
                    alertAt80Percent = userPrefs?.alertAt80Percent ?: true,
                    autoApplyNextMonth = userPrefs?.autoApplyNextMonth ?: true,
                    currencyCode = userPrefs?.currencyCode ?: "VND",
                    darkModeEnabled = userPrefs?.darkModeEnabled ?: false,
                    dailyLimit = userPrefs?.dailyLimit ?: 500_000.0,
                    userAvatarData = userPrefs?.userAvatarData
                )
                LocalUserSnapshot(
                    data = data,
                    hasPendingSync = prefsManager.hasPendingSync(uid),
                    pendingDeletes = tables.pendingDeletes,
                    lastSyncedAt = prefsManager.getLastSyncedAt(uid)
                )
            }.get()
        } catch (_: Throwable) {
            null
        }
    }

    override fun saveFullSnapshot(uid: String, data: LoadedUserData, markPendingSync: Boolean) {
        ioExecutor.execute {
            try {
                sqliteHelper.replaceAllForUser(uid, data)
                prefsManager.saveUserPreferences(uid, data, markPendingSync = markPendingSync)
                if (!markPendingSync) {
                    sqliteHelper.clearPendingDeletes(uid)
                }
            } catch (_: Throwable) {
                // Không làm sập giao diện nếu ghi bộ nhớ đệm cục bộ gặp lỗi
            }
        }
    }

    override fun recordPendingDeletes(uid: String, collection: String, docIds: List<String>) {
        if (docIds.isEmpty()) return
        ioExecutor.execute {
            try {
                sqliteHelper.addPendingDeletes(uid, collection, docIds)
            } catch (_: Throwable) {
            }
        }
    }

    override fun clearPendingSync(uid: String) {
        ioExecutor.execute {
            try {
                sqliteHelper.clearPendingDeletes(uid)
                prefsManager.clearPendingSync(uid)
            } catch (_: Throwable) {
            }
        }
    }

    override fun clearUser(uid: String) {
        ioExecutor.execute {
            try {
                sqliteHelper.deleteAllForUser(uid)
                prefsManager.clearUserPreferences(uid)
            } catch (_: Throwable) {
            }
        }
    }
}
