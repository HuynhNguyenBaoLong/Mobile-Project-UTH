package com.example.mymoney.data.remote

import com.example.mymoney.data.local.PendingDelete
import com.example.mymoney.data.model.AppNotification
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.data.model.CategoryItem
import com.example.mymoney.data.model.QuickTemplate
import com.example.mymoney.data.model.TransactionItem
import com.example.mymoney.data.model.WalletAccount
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch

data class LoadedUserData(
    val seeded: Boolean,
    val transactions: List<TransactionItem>,
    val wallets: List<WalletAccount>,
    val categories: List<CategoryItem>,
    val templates: List<QuickTemplate>,
    val budgets: List<BudgetGoal>,
    val notifications: List<AppNotification>,
    val dailyReminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val alertAt80Percent: Boolean,
    val autoApplyNextMonth: Boolean,
    val currencyCode: String,
    val darkModeEnabled: Boolean = false,
    val dailyLimit: Double = 500_000.0,
    val userAvatarData: String? = null
)

open class FirestoreDataSource {

    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    open fun loadAll(uid: String, onComplete: (LoadedUserData?) -> Unit) {
        val root = userDoc(uid)
        val txTask = root.collection("transactions").get()
        val walletTask = root.collection("wallets").get()
        val catTask = root.collection("categories").get()
        val tplTask = root.collection("templates").get()
        val budgetTask = root.collection("budgets").get()
        val notifTask = root.collection("notifications").get()
        val settingsTask = root.collection("settings").document("preferences").get()

        Tasks.whenAllComplete(txTask, walletTask, catTask, tplTask, budgetTask, notifTask, settingsTask)
            .addOnSuccessListener {
                try {
                    val allSucceeded = listOf(
                        txTask, walletTask, catTask, tplTask, budgetTask, notifTask, settingsTask
                    ).all { it.isSuccessful }
                    if (!allSucceeded) {
                        onComplete(null)
                        return@addOnSuccessListener
                    }

                    val transactions = parseTransactions(txTask.result)
                    val wallets = parseWallets(walletTask.result)
                    val categories = parseCategories(catTask.result)
                    val templates = parseTemplates(tplTask.result)
                    val budgets = parseBudgets(budgetTask.result)
                    val notifications = parseNotifications(notifTask.result)

                    val settingsDoc: DocumentSnapshot? = settingsTask.result
                    val seeded = settingsDoc?.getBoolean("seeded") == true ||
                        transactions.isNotEmpty() || wallets.isNotEmpty() || budgets.isNotEmpty()

                    onComplete(
                        LoadedUserData(
                            seeded = seeded,
                            transactions = transactions.sortedByDescending { it.timestamp ?: 0L },
                            wallets = wallets,
                            categories = categories,
                            templates = templates,
                            budgets = budgets,
                            notifications = notifications.sortedByDescending { it.timestamp ?: 0L },
                            dailyReminderEnabled = settingsDoc?.getBoolean("dailyReminderEnabled") ?: false,
                            reminderHour = (settingsDoc?.getLong("reminderHour") ?: 20L).toInt(),
                            reminderMinute = (settingsDoc?.getLong("reminderMinute") ?: 30L).toInt(),
                            alertAt80Percent = settingsDoc?.getBoolean("alertAt80Percent") ?: true,
                            autoApplyNextMonth = settingsDoc?.getBoolean("autoApplyNextMonth") ?: true,
                            currencyCode = settingsDoc?.getString("currencyCode") ?: "VND",
                            darkModeEnabled = settingsDoc?.getBoolean("darkModeEnabled") ?: false,
                            dailyLimit = settingsDoc?.getDouble("dailyLimit") ?: 500_000.0,
                            userAvatarData = settingsDoc?.getString("avatarData")?.takeIf { it.isNotBlank() }
                        )
                    )
                } catch (_: Exception) {
                    onComplete(null)
                }
            }
            .addOnFailureListener {
                onComplete(null)
            }
    }

    private fun commitInChunks(
        operations: List<(WriteBatch) -> Unit>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        if (operations.isEmpty()) {
            onComplete?.invoke(true)
            return
        }
        var chain: Task<Void?> = Tasks.forResult(null)
        operations.chunked(400).forEach { chunk ->
            chain = chain.continueWithTask { prev ->
                if (!prev.isSuccessful && prev.exception != null) {
                    throw prev.exception!!
                }
                val batch = db.batch()
                chunk.forEach { op -> op(batch) }
                batch.commit().continueWith { task ->
                    if (!task.isSuccessful) {
                        throw (task.exception ?: IllegalStateException("Firestore batch failed"))
                    }
                    null
                }
            }
        }
        chain
            .addOnSuccessListener { onComplete?.invoke(true) }
            .addOnFailureListener { onComplete?.invoke(false) }
    }

    open fun seedInitialData(
        uid: String,
        transactions: List<TransactionItem>,
        wallets: List<WalletAccount>,
        categories: List<CategoryItem>,
        templates: List<QuickTemplate>,
        budgets: List<BudgetGoal>,
        notifications: List<AppNotification>,
        settingsMap: Map<String, Any>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val root = userDoc(uid)
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        transactions.forEach { t ->
            val id = t.id ?: return@forEach
            ops += { it.set(root.collection("transactions").document(id), t.toMap()) }
        }
        wallets.forEach { w ->
            val id = w.id ?: return@forEach
            ops += { it.set(root.collection("wallets").document(id), w.toMap()) }
        }
        categories.forEach { c ->
            val id = c.id ?: return@forEach
            ops += { it.set(root.collection("categories").document(id), c.toMap()) }
        }
        templates.forEach { qt ->
            val id = qt.id ?: return@forEach
            ops += { it.set(root.collection("templates").document(id), qt.toMap()) }
        }
        budgets.forEach { b ->
            val id = b.id ?: return@forEach
            ops += { it.set(root.collection("budgets").document(id), b.toMap()) }
        }
        notifications.forEach { n ->
            val id = n.id ?: return@forEach
            ops += { it.set(root.collection("notifications").document(id), n.toMap()) }
        }
        ops += {
            it.set(
                root.collection("settings").document("preferences"),
                settingsMap + ("seeded" to true),
                SetOptions.merge()
            )
        }
        commitInChunks(ops, onComplete)
    }

    open fun saveTransaction(uid: String, item: TransactionItem, onComplete: ((Boolean) -> Unit)? = null) {
        val id = item.id ?: return
        userDoc(uid).collection("transactions").document(id).set(item.toMap())
            .addOnSuccessListener { onComplete?.invoke(true) }
            .addOnFailureListener { onComplete?.invoke(false) }
    }

    open fun saveTransactionWithWallets(
        uid: String,
        item: TransactionItem,
        walletsToSave: List<WalletAccount>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val root = userDoc(uid)
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        item.id?.let { id ->
            ops += { it.set(root.collection("transactions").document(id), item.toMap()) }
        }
        walletsToSave.distinctBy { it.id }.forEach { w ->
            val id = w.id ?: return@forEach
            ops += { it.set(root.collection("wallets").document(id), w.toMap()) }
        }
        commitInChunks(ops, onComplete)
    }

    open fun deleteTransactionWithWallets(
        uid: String,
        txId: String,
        walletsToSave: List<WalletAccount>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val root = userDoc(uid)
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        ops += { it.delete(root.collection("transactions").document(txId)) }
        walletsToSave.distinctBy { it.id }.forEach { w ->
            val id = w.id ?: return@forEach
            ops += { it.set(root.collection("wallets").document(id), w.toMap()) }
        }
        commitInChunks(ops, onComplete)
    }

    open fun saveWallet(uid: String, wallet: WalletAccount, onComplete: ((Boolean) -> Unit)? = null) {
        val id = wallet.id ?: return
        userDoc(uid).collection("wallets").document(id).set(wallet.toMap())
            .addOnSuccessListener { onComplete?.invoke(true) }
            .addOnFailureListener { onComplete?.invoke(false) }
    }

    open fun saveWalletsBatch(
        uid: String,
        wallets: List<WalletAccount>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val root = userDoc(uid)
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        wallets.distinctBy { it.id }.forEach { w ->
            val id = w.id ?: return@forEach
            ops += { batch -> batch.set(root.collection("wallets").document(id), w.toMap()) }
        }
        commitInChunks(ops, onComplete)
    }

    open fun renameWalletBatch(
        uid: String,
        wallet: WalletAccount,
        updatedTransactions: List<TransactionItem>,
        updatedTemplates: List<QuickTemplate>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val root = userDoc(uid)
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        wallet.id?.let { id ->
            ops += { it.set(root.collection("wallets").document(id), wallet.toMap()) }
        }
        updatedTransactions.forEach { tx ->
            val id = tx.id ?: return@forEach
            ops += { it.set(root.collection("transactions").document(id), tx.toMap()) }
        }
        updatedTemplates.forEach { qt ->
            val id = qt.id ?: return@forEach
            ops += { it.set(root.collection("templates").document(id), qt.toMap()) }
        }
        commitInChunks(ops, onComplete)
    }

    open fun deleteWalletBatch(
        uid: String,
        walletId: String,
        updatedTemplates: List<QuickTemplate>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val root = userDoc(uid)
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        ops += { it.delete(root.collection("wallets").document(walletId)) }
        updatedTemplates.forEach { qt ->
            val id = qt.id ?: return@forEach
            ops += { it.set(root.collection("templates").document(id), qt.toMap()) }
        }
        commitInChunks(ops, onComplete)
    }

    open fun saveCategory(uid: String, category: CategoryItem, onComplete: ((Boolean) -> Unit)? = null) {
        val id = category.id ?: return
        userDoc(uid).collection("categories").document(id).set(category.toMap())
            .addOnSuccessListener { onComplete?.invoke(true) }
            .addOnFailureListener { onComplete?.invoke(false) }
    }

    open fun renameCategoryBatch(
        uid: String,
        category: CategoryItem,
        updatedTransactions: List<TransactionItem>,
        updatedTemplates: List<QuickTemplate>,
        updatedBudgets: List<BudgetGoal>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val root = userDoc(uid)
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        category.id?.let { id ->
            ops += { it.set(root.collection("categories").document(id), category.toMap()) }
        }
        updatedTransactions.forEach { tx ->
            val id = tx.id ?: return@forEach
            ops += { it.set(root.collection("transactions").document(id), tx.toMap()) }
        }
        updatedTemplates.forEach { qt ->
            val id = qt.id ?: return@forEach
            ops += { it.set(root.collection("templates").document(id), qt.toMap()) }
        }
        updatedBudgets.forEach { bg ->
            val id = bg.id ?: return@forEach
            ops += { it.set(root.collection("budgets").document(id), bg.toMap()) }
        }
        commitInChunks(ops, onComplete)
    }

    open fun deleteCategoryBatch(
        uid: String,
        categoryId: String,
        updatedTemplates: List<QuickTemplate>,
        deletedBudgetIds: List<String>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val root = userDoc(uid)
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        ops += { it.delete(root.collection("categories").document(categoryId)) }
        updatedTemplates.forEach { qt ->
            val id = qt.id ?: return@forEach
            ops += { it.set(root.collection("templates").document(id), qt.toMap()) }
        }
        deletedBudgetIds.forEach { id ->
            ops += { it.delete(root.collection("budgets").document(id)) }
        }
        commitInChunks(ops, onComplete)
    }

    open fun saveQuickTemplate(uid: String, template: QuickTemplate, onComplete: ((Boolean) -> Unit)? = null) {
        val id = template.id ?: return
        userDoc(uid).collection("templates").document(id).set(template.toMap())
            .addOnSuccessListener { onComplete?.invoke(true) }
            .addOnFailureListener { onComplete?.invoke(false) }
    }

    open fun deleteQuickTemplate(uid: String, id: String, onComplete: ((Boolean) -> Unit)? = null) {
        userDoc(uid).collection("templates").document(id).delete()
            .addOnSuccessListener { onComplete?.invoke(true) }
            .addOnFailureListener { onComplete?.invoke(false) }
    }

    open fun saveBudgetGoal(uid: String, goal: BudgetGoal, onComplete: ((Boolean) -> Unit)? = null) {
        val id = goal.id ?: return
        userDoc(uid).collection("budgets").document(id).set(goal.toMap())
            .addOnSuccessListener { onComplete?.invoke(true) }
            .addOnFailureListener { onComplete?.invoke(false) }
    }

    open fun deleteBudgetGoal(uid: String, id: String, onComplete: ((Boolean) -> Unit)? = null) {
        userDoc(uid).collection("budgets").document(id).delete()
            .addOnSuccessListener { onComplete?.invoke(true) }
            .addOnFailureListener { onComplete?.invoke(false) }
    }

    open fun saveNotification(uid: String, notification: AppNotification, onComplete: ((Boolean) -> Unit)? = null) {
        val id = notification.id ?: return
        userDoc(uid).collection("notifications").document(id).set(notification.toMap())
            .addOnSuccessListener { onComplete?.invoke(true) }
            .addOnFailureListener { onComplete?.invoke(false) }
    }

    open fun clearNotifications(uid: String, ids: List<String>, onComplete: ((Boolean) -> Unit)? = null) {
        if (ids.isEmpty()) {
            onComplete?.invoke(true)
            return
        }
        val root = userDoc(uid)
        commitInChunks(
            operations = ids.map { id ->
                { batch: WriteBatch -> batch.delete(root.collection("notifications").document(id)) }
            },
            onComplete = onComplete
        )
    }

    open fun resetUserDataToClean(
        uid: String,
        txIds: List<String>,
        notifIds: List<String>,
        wallets: List<WalletAccount>,
        welcomeNotif: AppNotification,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val root = userDoc(uid)
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        txIds.forEach { id ->
            ops += { it.delete(root.collection("transactions").document(id)) }
        }
        notifIds.forEach { id ->
            ops += { it.delete(root.collection("notifications").document(id)) }
        }
        wallets.forEach { w ->
            val id = w.id ?: return@forEach
            ops += { it.set(root.collection("wallets").document(id), w.toMap()) }
        }
        welcomeNotif.id?.let { id ->
            ops += { it.set(root.collection("notifications").document(id), welcomeNotif.toMap()) }
        }
        ops += {
            it.set(
                root.collection("settings").document("preferences"),
                mapOf("seeded" to true),
                SetOptions.merge()
            )
        }
        commitInChunks(ops, onComplete)
    }

    open fun replaceWithSampleData(
        uid: String,
        oldTxIds: List<String>,
        oldNotifIds: List<String>,
        oldWalletIds: List<String>,
        oldCategoryIds: List<String>,
        oldTemplateIds: List<String>,
        oldBudgetIds: List<String>,
        transactions: List<TransactionItem>,
        wallets: List<WalletAccount>,
        categories: List<CategoryItem>,
        templates: List<QuickTemplate>,
        budgets: List<BudgetGoal>,
        notifications: List<AppNotification>,
        settingsMap: Map<String, Any>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val root = userDoc(uid)
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        val newTxIds = transactions.mapNotNull { it.id }.toSet()
        val newNotifIds = notifications.mapNotNull { it.id }.toSet()
        val newWalletIds = wallets.mapNotNull { it.id }.toSet()
        val newCategoryIds = categories.mapNotNull { it.id }.toSet()
        val newTemplateIds = templates.mapNotNull { it.id }.toSet()
        val newBudgetIds = budgets.mapNotNull { it.id }.toSet()

        oldTxIds.filter { it !in newTxIds }.forEach { id -> ops += { it.delete(root.collection("transactions").document(id)) } }
        oldNotifIds.filter { it !in newNotifIds }.forEach { id -> ops += { it.delete(root.collection("notifications").document(id)) } }
        oldWalletIds.filter { it !in newWalletIds }.forEach { id -> ops += { it.delete(root.collection("wallets").document(id)) } }
        oldCategoryIds.filter { it !in newCategoryIds }.forEach { id -> ops += { it.delete(root.collection("categories").document(id)) } }
        oldTemplateIds.filter { it !in newTemplateIds }.forEach { id -> ops += { it.delete(root.collection("templates").document(id)) } }
        oldBudgetIds.filter { it !in newBudgetIds }.forEach { id -> ops += { it.delete(root.collection("budgets").document(id)) } }
        transactions.forEach { t ->
            val id = t.id ?: return@forEach
            ops += { it.set(root.collection("transactions").document(id), t.toMap()) }
        }
        wallets.forEach { w ->
            val id = w.id ?: return@forEach
            ops += { it.set(root.collection("wallets").document(id), w.toMap()) }
        }
        categories.forEach { c ->
            val id = c.id ?: return@forEach
            ops += { it.set(root.collection("categories").document(id), c.toMap()) }
        }
        templates.forEach { qt ->
            val id = qt.id ?: return@forEach
            ops += { it.set(root.collection("templates").document(id), qt.toMap()) }
        }
        budgets.forEach { b ->
            val id = b.id ?: return@forEach
            ops += { it.set(root.collection("budgets").document(id), b.toMap()) }
        }
        notifications.forEach { n ->
            val id = n.id ?: return@forEach
            ops += { it.set(root.collection("notifications").document(id), n.toMap()) }
        }
        ops += {
            it.set(
                root.collection("settings").document("preferences"),
                settingsMap + ("seeded" to true),
                SetOptions.merge()
            )
        }
        commitInChunks(ops, onComplete)
    }

    open fun saveSettings(uid: String, settingsMap: Map<String, Any>, onComplete: ((Boolean) -> Unit)? = null) {
        userDoc(uid).collection("settings").document("preferences")
            .set(settingsMap + ("seeded" to true), SetOptions.merge())
            .addOnSuccessListener { onComplete?.invoke(true) }
            .addOnFailureListener { onComplete?.invoke(false) }
    }

    open fun syncLocalSnapshotToCloud(
        uid: String,
        data: LoadedUserData,
        settingsMap: Map<String, Any>,
        pendingDeletes: List<PendingDelete>,
        onComplete: (Boolean) -> Unit
    ) {
        val root = userDoc(uid)
        val ops = mutableListOf<(WriteBatch) -> Unit>()

        val liveIdsByCollection = mapOf(
            "transactions" to data.transactions.mapNotNull { it.id }.toSet(),
            "wallets" to data.wallets.mapNotNull { it.id }.toSet(),
            "categories" to data.categories.mapNotNull { it.id }.toSet(),
            "templates" to data.templates.mapNotNull { it.id }.toSet(),
            "budgets" to data.budgets.mapNotNull { it.id }.toSet(),
            "notifications" to data.notifications.mapNotNull { it.id }.toSet()
        )

        pendingDeletes.distinct().forEach { pd ->
            val liveIds = liveIdsByCollection[pd.collection]
            if (liveIds == null || pd.docId !in liveIds) {
                ops += { it.delete(root.collection(pd.collection).document(pd.docId)) }
            }
        }

        data.transactions.forEach { t ->
            val id = t.id ?: return@forEach
            ops += { it.set(root.collection("transactions").document(id), t.toMap()) }
        }
        data.wallets.forEach { w ->
            val id = w.id ?: return@forEach
            ops += { it.set(root.collection("wallets").document(id), w.toMap()) }
        }
        data.categories.forEach { c ->
            val id = c.id ?: return@forEach
            ops += { it.set(root.collection("categories").document(id), c.toMap()) }
        }
        data.templates.forEach { qt ->
            val id = qt.id ?: return@forEach
            ops += { it.set(root.collection("templates").document(id), qt.toMap()) }
        }
        data.budgets.forEach { b ->
            val id = b.id ?: return@forEach
            ops += { it.set(root.collection("budgets").document(id), b.toMap()) }
        }
        data.notifications.forEach { n ->
            val id = n.id ?: return@forEach
            ops += { it.set(root.collection("notifications").document(id), n.toMap()) }
        }
        ops += {
            it.set(
                root.collection("settings").document("preferences"),
                settingsMap + ("seeded" to true),
                SetOptions.merge()
            )
        }
        commitInChunks(ops, onComplete)
    }

    private fun parseTransactions(snapshot: QuerySnapshot?): List<TransactionItem> {
        if (snapshot == null) return emptyList()
        return snapshot.documents.map { doc ->
            TransactionItem(
                id = doc.getString("id") ?: doc.id,
                title = doc.getString("title"),
                amount = doc.getDouble("amount"),
                isExpense = doc.getBoolean("isExpense") ?: true,
                categoryName = doc.getString("categoryName"),
                walletName = doc.getString("walletName"),
                dateGroup = doc.getString("dateGroup"),
                time = doc.getString("time"),
                date = doc.getString("date"),
                note = doc.getString("note"),
                timestamp = doc.getLong("timestamp")
            )
        }
    }

    private fun parseWallets(snapshot: QuerySnapshot?): List<WalletAccount> {
        if (snapshot == null) return emptyList()
        return snapshot.documents.map { doc ->
            WalletAccount(
                id = doc.getString("id") ?: doc.id,
                name = doc.getString("name"),
                subtitle = doc.getString("subtitle"),
                balance = doc.getDouble("balance"),
                iconName = doc.getString("iconName")
            )
        }
    }

    private fun parseCategories(snapshot: QuerySnapshot?): List<CategoryItem> {
        if (snapshot == null) return emptyList()
        return snapshot.documents.map { doc ->
            CategoryItem(
                id = doc.getString("id") ?: doc.id,
                name = doc.getString("name"),
                isExpense = doc.getBoolean("isExpense") ?: true,
                iconName = doc.getString("iconName")
            )
        }
    }

    private fun parseTemplates(snapshot: QuerySnapshot?): List<QuickTemplate> {
        if (snapshot == null) return emptyList()
        return snapshot.documents.map { doc ->
            QuickTemplate(
                id = doc.getString("id") ?: doc.id,
                title = doc.getString("title"),
                amount = doc.getDouble("amount"),
                categoryName = doc.getString("categoryName"),
                walletName = doc.getString("walletName"),
                note = doc.getString("note"),
                iconName = doc.getString("iconName")
            )
        }
    }

    private fun parseBudgets(snapshot: QuerySnapshot?): List<BudgetGoal> {
        if (snapshot == null) return emptyList()
        return snapshot.documents.map { doc ->
            BudgetGoal(
                id = doc.getString("id") ?: doc.id,
                categoryName = doc.getString("categoryName"),
                targetAmount = doc.getDouble("targetAmount"),
                usedAmount = doc.getDouble("usedAmount"),
                monthYear = doc.getString("monthYear"),
                monthKey = doc.getString("monthKey"),
                prevMonthAmount = doc.getDouble("prevMonthAmount"),
                nextMonthTarget = doc.getDouble("nextMonthTarget"),
                recommendationNote = doc.getString("recommendationNote")
            )
        }
    }

    private fun parseNotifications(snapshot: QuerySnapshot?): List<AppNotification> {
        if (snapshot == null) return emptyList()
        return snapshot.documents.map { doc ->
            AppNotification(
                id = doc.getString("id") ?: doc.id,
                title = doc.getString("title"),
                message = doc.getString("message"),
                timestamp = doc.getLong("timestamp"),
                isRead = doc.getBoolean("isRead") ?: false,
                type = doc.getString("type")
            )
        }
    }

    private fun TransactionItem.toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "title" to title,
        "amount" to amount,
        "isExpense" to isExpense,
        "categoryName" to categoryName,
        "walletName" to walletName,
        "dateGroup" to dateGroup,
        "time" to time,
        "date" to date,
        "note" to note,
        "timestamp" to timestamp
    )

    private fun WalletAccount.toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "subtitle" to subtitle,
        "balance" to balance,
        "iconName" to iconName
    )

    private fun CategoryItem.toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "isExpense" to isExpense,
        "iconName" to iconName
    )

    private fun QuickTemplate.toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "title" to title,
        "amount" to amount,
        "categoryName" to categoryName,
        "walletName" to walletName,
        "note" to note,
        "iconName" to iconName
    )

    private fun BudgetGoal.toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "categoryName" to categoryName,
        "targetAmount" to targetAmount,
        "usedAmount" to usedAmount,
        "monthYear" to monthYear,
        "monthKey" to monthKey,
        "prevMonthAmount" to prevMonthAmount,
        "nextMonthTarget" to nextMonthTarget,
        "recommendationNote" to recommendationNote
    )

    private fun AppNotification.toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "title" to title,
        "message" to message,
        "timestamp" to timestamp,
        "isRead" to isRead,
        "type" to type
    )
}
