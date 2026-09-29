package com.example.domain.model

enum class SyncStatus {
  LOCAL_ONLY,
  PENDING_SYNC,
  SYNCED,
  SYNC_FAILED,
  CONFLICT,
  DELETED_PENDING_SYNC
}

enum class SyncAction {
  CREATE,
  UPDATE,
  DELETE
}

data class SyncSummary(
  val lastSyncMillis: Long? = null,
  val isSyncing: Boolean = false,
  val pendingCount: Int = 0,
  val syncError: String? = null
)

data class ConflictRecord(
  val id: String,
  val entityType: String,
  val description: String,
  val localDataSummary: String,
  val remoteDataSummary: String,
  val timestamp: Long = System.currentTimeMillis()
)
