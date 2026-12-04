package com.example.mymoney.data.local

import com.example.mymoney.data.remote.LoadedUserData

data class PendingDelete(
    val collection: String,
    val docId: String
)

data class LocalUserSnapshot(
    val data: LoadedUserData,
    val hasPendingSync: Boolean,
    val pendingDeletes: List<PendingDelete>,
    val lastSyncedAt: Long
)

interface LocalFinanceStore {
    fun loadSnapshot(uid: String): LocalUserSnapshot?
    fun saveFullSnapshot(uid: String, data: LoadedUserData, markPendingSync: Boolean)
    fun recordPendingDeletes(uid: String, collection: String, docIds: List<String>)
    fun clearPendingSync(uid: String)
    fun clearUser(uid: String)
}
