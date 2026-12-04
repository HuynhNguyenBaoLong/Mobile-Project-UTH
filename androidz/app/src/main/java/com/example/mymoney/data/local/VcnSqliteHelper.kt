package com.example.mymoney.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.mymoney.data.model.AppNotification
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.data.model.CategoryItem
import com.example.mymoney.data.model.QuickTemplate
import com.example.mymoney.data.model.TransactionItem
import com.example.mymoney.data.model.WalletAccount
import com.example.mymoney.data.remote.LoadedUserData

data class SqliteUserTables(
    val transactions: List<TransactionItem>,
    val wallets: List<WalletAccount>,
    val categories: List<CategoryItem>,
    val templates: List<QuickTemplate>,
    val budgets: List<BudgetGoal>,
    val notifications: List<AppNotification>,
    val pendingDeletes: List<PendingDelete>
) {
    fun isEmpty(): Boolean =
        transactions.isEmpty() &&
            wallets.isEmpty() &&
            categories.isEmpty() &&
            templates.isEmpty() &&
            budgets.isEmpty() &&
            notifications.isEmpty()
}

/**
 * Cơ sở dữ liệu SQLite có cấu trúc dạng bảng để lưu trữ ngoại tuyến toàn bộ dữ liệu giao dịch,
 * ví, danh mục, mẫu nhanh, ngân sách, thông báo và hàng đợi xóa chờ đồng bộ Firebase.
 */
class VcnSqliteHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    companion object {
        private const val DATABASE_NAME = "vcn_money.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_TRANSACTIONS = "transactions"
        private const val TABLE_WALLETS = "wallets"
        private const val TABLE_CATEGORIES = "categories"
        private const val TABLE_TEMPLATES = "quick_templates"
        private const val TABLE_BUDGETS = "budget_goals"
        private const val TABLE_NOTIFICATIONS = "notifications"
        private const val TABLE_PENDING_DELETES = "pending_deletes"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_TRANSACTIONS (
                id TEXT NOT NULL,
                user_uid TEXT NOT NULL,
                title TEXT,
                amount REAL,
                is_expense INTEGER,
                category_name TEXT,
                wallet_name TEXT,
                date_group TEXT,
                time TEXT,
                date TEXT,
                note TEXT,
                timestamp INTEGER,
                PRIMARY KEY (user_uid, id)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_tx_user_ts ON $TABLE_TRANSACTIONS(user_uid, timestamp DESC)"
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_WALLETS (
                id TEXT NOT NULL,
                user_uid TEXT NOT NULL,
                name TEXT,
                subtitle TEXT,
                balance REAL,
                icon_name TEXT,
                PRIMARY KEY (user_uid, id)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_CATEGORIES (
                id TEXT NOT NULL,
                user_uid TEXT NOT NULL,
                name TEXT,
                is_expense INTEGER,
                icon_name TEXT,
                PRIMARY KEY (user_uid, id)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_TEMPLATES (
                id TEXT NOT NULL,
                user_uid TEXT NOT NULL,
                title TEXT,
                amount REAL,
                category_name TEXT,
                wallet_name TEXT,
                note TEXT,
                icon_name TEXT,
                PRIMARY KEY (user_uid, id)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_BUDGETS (
                id TEXT NOT NULL,
                user_uid TEXT NOT NULL,
                category_name TEXT,
                target_amount REAL,
                used_amount REAL,
                month_year TEXT,
                month_key TEXT,
                prev_month_amount REAL,
                next_month_target REAL,
                recommendation_note TEXT,
                PRIMARY KEY (user_uid, id)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_NOTIFICATIONS (
                id TEXT NOT NULL,
                user_uid TEXT NOT NULL,
                title TEXT,
                message TEXT,
                timestamp INTEGER,
                is_read INTEGER,
                type TEXT,
                PRIMARY KEY (user_uid, id)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_PENDING_DELETES (
                user_uid TEXT NOT NULL,
                collection_name TEXT NOT NULL,
                doc_id TEXT NOT NULL,
                PRIMARY KEY (user_uid, collection_name, doc_id)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TRANSACTIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_WALLETS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CATEGORIES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TEMPLATES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_BUDGETS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NOTIFICATIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PENDING_DELETES")
        onCreate(db)
    }

    fun replaceAllForUser(uid: String, data: LoadedUserData) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val args = arrayOf(uid)
            db.delete(TABLE_TRANSACTIONS, "user_uid = ?", args)
            db.delete(TABLE_WALLETS, "user_uid = ?", args)
            db.delete(TABLE_CATEGORIES, "user_uid = ?", args)
            db.delete(TABLE_TEMPLATES, "user_uid = ?", args)
            db.delete(TABLE_BUDGETS, "user_uid = ?", args)
            db.delete(TABLE_NOTIFICATIONS, "user_uid = ?", args)

            data.transactions.forEach { t ->
                val id = t.id?.takeIf { it.isNotBlank() } ?: return@forEach
                val cv = ContentValues().apply {
                    put("id", id)
                    put("user_uid", uid)
                    put("title", t.title)
                    putNullableDouble(this, "amount", t.amount)
                    put("is_expense", if (t.isExpense != false) 1 else 0)
                    put("category_name", t.categoryName)
                    put("wallet_name", t.walletName)
                    put("date_group", t.dateGroup)
                    put("time", t.time)
                    put("date", t.date)
                    put("note", t.note)
                    putNullableLong(this, "timestamp", t.timestamp)
                }
                db.insertWithOnConflict(TABLE_TRANSACTIONS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                db.delete(TABLE_PENDING_DELETES, "user_uid = ? AND collection_name = ? AND doc_id = ?", arrayOf(uid, "transactions", id))
            }

            data.wallets.forEach { w ->
                val id = w.id?.takeIf { it.isNotBlank() } ?: return@forEach
                val cv = ContentValues().apply {
                    put("id", id)
                    put("user_uid", uid)
                    put("name", w.name)
                    put("subtitle", w.subtitle)
                    putNullableDouble(this, "balance", w.balance)
                    put("icon_name", w.iconName)
                }
                db.insertWithOnConflict(TABLE_WALLETS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                db.delete(TABLE_PENDING_DELETES, "user_uid = ? AND collection_name = ? AND doc_id = ?", arrayOf(uid, "wallets", id))
            }

            data.categories.forEach { c ->
                val id = c.id?.takeIf { it.isNotBlank() } ?: return@forEach
                val cv = ContentValues().apply {
                    put("id", id)
                    put("user_uid", uid)
                    put("name", c.name)
                    put("is_expense", if (c.isExpense != false) 1 else 0)
                    put("icon_name", c.iconName)
                }
                db.insertWithOnConflict(TABLE_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                db.delete(TABLE_PENDING_DELETES, "user_uid = ? AND collection_name = ? AND doc_id = ?", arrayOf(uid, "categories", id))
            }

            data.templates.forEach { qt ->
                val id = qt.id?.takeIf { it.isNotBlank() } ?: return@forEach
                val cv = ContentValues().apply {
                    put("id", id)
                    put("user_uid", uid)
                    put("title", qt.title)
                    putNullableDouble(this, "amount", qt.amount)
                    put("category_name", qt.categoryName)
                    put("wallet_name", qt.walletName)
                    put("note", qt.note)
                    put("icon_name", qt.iconName)
                }
                db.insertWithOnConflict(TABLE_TEMPLATES, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                db.delete(TABLE_PENDING_DELETES, "user_uid = ? AND collection_name = ? AND doc_id = ?", arrayOf(uid, "templates", id))
            }

            data.budgets.forEach { b ->
                val id = b.id?.takeIf { it.isNotBlank() } ?: return@forEach
                val cv = ContentValues().apply {
                    put("id", id)
                    put("user_uid", uid)
                    put("category_name", b.categoryName)
                    putNullableDouble(this, "target_amount", b.targetAmount)
                    putNullableDouble(this, "used_amount", b.usedAmount)
                    put("month_year", b.monthYear)
                    put("month_key", b.monthKey)
                    putNullableDouble(this, "prev_month_amount", b.prevMonthAmount)
                    putNullableDouble(this, "next_month_target", b.nextMonthTarget)
                    put("recommendation_note", b.recommendationNote)
                }
                db.insertWithOnConflict(TABLE_BUDGETS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                db.delete(TABLE_PENDING_DELETES, "user_uid = ? AND collection_name = ? AND doc_id = ?", arrayOf(uid, "budgets", id))
            }

            data.notifications.forEach { n ->
                val id = n.id?.takeIf { it.isNotBlank() } ?: return@forEach
                val cv = ContentValues().apply {
                    put("id", id)
                    put("user_uid", uid)
                    put("title", n.title)
                    put("message", n.message)
                    putNullableLong(this, "timestamp", n.timestamp)
                    put("is_read", if (n.isRead == true) 1 else 0)
                    put("type", n.type)
                }
                db.insertWithOnConflict(TABLE_NOTIFICATIONS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                db.delete(TABLE_PENDING_DELETES, "user_uid = ? AND collection_name = ? AND doc_id = ?", arrayOf(uid, "notifications", id))
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun readTablesForUser(uid: String): SqliteUserTables {
        val db = readableDatabase
        val args = arrayOf(uid)

        val txs = mutableListOf<TransactionItem>()
        db.rawQuery(
            "SELECT id, title, amount, is_expense, category_name, wallet_name, date_group, time, date, note, timestamp " +
                "FROM $TABLE_TRANSACTIONS WHERE user_uid = ? ORDER BY timestamp DESC",
            args
        ).use { c ->
            while (c.moveToNext()) {
                txs += TransactionItem(
                    id = c.getString(0),
                    title = c.getNullableString(1),
                    amount = c.getNullableDouble(2),
                    isExpense = c.getInt(3) != 0,
                    categoryName = c.getNullableString(4),
                    walletName = c.getNullableString(5),
                    dateGroup = c.getNullableString(6),
                    time = c.getNullableString(7),
                    date = c.getNullableString(8),
                    note = c.getNullableString(9),
                    timestamp = c.getNullableLong(10)
                )
            }
        }

        val wallets = mutableListOf<WalletAccount>()
        db.rawQuery(
            "SELECT id, name, subtitle, balance, icon_name FROM $TABLE_WALLETS WHERE user_uid = ?",
            args
        ).use { c ->
            while (c.moveToNext()) {
                wallets += WalletAccount(
                    id = c.getString(0),
                    name = c.getNullableString(1),
                    subtitle = c.getNullableString(2),
                    balance = c.getNullableDouble(3),
                    iconName = c.getNullableString(4)
                )
            }
        }

        val categories = mutableListOf<CategoryItem>()
        db.rawQuery(
            "SELECT id, name, is_expense, icon_name FROM $TABLE_CATEGORIES WHERE user_uid = ?",
            args
        ).use { c ->
            while (c.moveToNext()) {
                categories += CategoryItem(
                    id = c.getString(0),
                    name = c.getNullableString(1),
                    isExpense = c.getInt(2) != 0,
                    iconName = c.getNullableString(3)
                )
            }
        }

        val templates = mutableListOf<QuickTemplate>()
        db.rawQuery(
            "SELECT id, title, amount, category_name, wallet_name, note, icon_name FROM $TABLE_TEMPLATES WHERE user_uid = ?",
            args
        ).use { c ->
            while (c.moveToNext()) {
                templates += QuickTemplate(
                    id = c.getString(0),
                    title = c.getNullableString(1),
                    amount = c.getNullableDouble(2),
                    categoryName = c.getNullableString(3),
                    walletName = c.getNullableString(4),
                    note = c.getNullableString(5),
                    iconName = c.getNullableString(6)
                )
            }
        }

        val budgets = mutableListOf<BudgetGoal>()
        db.rawQuery(
            "SELECT id, category_name, target_amount, used_amount, month_year, month_key, prev_month_amount, next_month_target, recommendation_note " +
                "FROM $TABLE_BUDGETS WHERE user_uid = ?",
            args
        ).use { c ->
            while (c.moveToNext()) {
                budgets += BudgetGoal(
                    id = c.getString(0),
                    categoryName = c.getNullableString(1),
                    targetAmount = c.getNullableDouble(2),
                    usedAmount = c.getNullableDouble(3),
                    monthYear = c.getNullableString(4),
                    monthKey = c.getNullableString(5),
                    prevMonthAmount = c.getNullableDouble(6),
                    nextMonthTarget = c.getNullableDouble(7),
                    recommendationNote = c.getNullableString(8)
                )
            }
        }

        val notifications = mutableListOf<AppNotification>()
        db.rawQuery(
            "SELECT id, title, message, timestamp, is_read, type " +
                "FROM $TABLE_NOTIFICATIONS WHERE user_uid = ? ORDER BY timestamp DESC",
            args
        ).use { c ->
            while (c.moveToNext()) {
                notifications += AppNotification(
                    id = c.getString(0),
                    title = c.getNullableString(1),
                    message = c.getNullableString(2),
                    timestamp = c.getNullableLong(3),
                    isRead = c.getInt(4) != 0,
                    type = c.getNullableString(5)
                )
            }
        }

        val pendingDeletes = mutableListOf<PendingDelete>()
        db.rawQuery(
            "SELECT collection_name, doc_id FROM $TABLE_PENDING_DELETES WHERE user_uid = ?",
            args
        ).use { c ->
            while (c.moveToNext()) {
                pendingDeletes += PendingDelete(
                    collection = c.getString(0),
                    docId = c.getString(1)
                )
            }
        }

        return SqliteUserTables(
            transactions = txs,
            wallets = wallets,
            categories = categories,
            templates = templates,
            budgets = budgets,
            notifications = notifications,
            pendingDeletes = pendingDeletes
        )
    }

    fun addPendingDeletes(uid: String, collection: String, docIds: List<String>) {
        if (docIds.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            docIds.filter { it.isNotBlank() }.forEach { docId ->
                val cv = ContentValues().apply {
                    put("user_uid", uid)
                    put("collection_name", collection)
                    put("doc_id", docId)
                }
                db.insertWithOnConflict(TABLE_PENDING_DELETES, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun clearPendingDeletes(uid: String) {
        writableDatabase.delete(TABLE_PENDING_DELETES, "user_uid = ?", arrayOf(uid))
    }

    fun deleteAllForUser(uid: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val args = arrayOf(uid)
            db.delete(TABLE_TRANSACTIONS, "user_uid = ?", args)
            db.delete(TABLE_WALLETS, "user_uid = ?", args)
            db.delete(TABLE_CATEGORIES, "user_uid = ?", args)
            db.delete(TABLE_TEMPLATES, "user_uid = ?", args)
            db.delete(TABLE_BUDGETS, "user_uid = ?", args)
            db.delete(TABLE_NOTIFICATIONS, "user_uid = ?", args)
            db.delete(TABLE_PENDING_DELETES, "user_uid = ?", args)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun putNullableDouble(cv: ContentValues, col: String, value: Double?) {
        if (value == null) cv.putNull(col) else cv.put(col, value)
    }

    private fun putNullableLong(cv: ContentValues, col: String, value: Long?) {
        if (value == null) cv.putNull(col) else cv.put(col, value)
    }

    private fun Cursor.getNullableString(idx: Int): String? =
        if (isNull(idx)) null else getString(idx)

    private fun Cursor.getNullableDouble(idx: Int): Double? =
        if (isNull(idx)) null else getDouble(idx)

    private fun Cursor.getNullableLong(idx: Int): Long? =
        if (isNull(idx)) null else getLong(idx)
}
