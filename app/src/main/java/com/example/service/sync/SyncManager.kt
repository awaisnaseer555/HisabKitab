package com.example.service.sync

import android.content.Context
import android.util.Log
import com.example.data.local.dao.HisabKitabDao
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.RecurringTransactionEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.ZakatCalculationEntity
import com.example.data.remote.FirestoreDataSource
import com.example.domain.model.ConflictRecord
import com.example.domain.model.SyncAction
import com.example.domain.model.SyncStatus
import com.example.domain.model.SyncSummary
import com.example.service.auth.FirebaseAuthManager
import com.example.service.storage.FirebaseStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class SyncManager(
  private val context: Context,
  private val dao: HisabKitabDao,
  private val authManager: FirebaseAuthManager,
  private val firestoreDataSource: FirestoreDataSource = FirestoreDataSource(),
  private val storageManager: FirebaseStorageManager = FirebaseStorageManager(context)
) {
  private val TAG = "SyncManager"
  private val syncMutex = Mutex()

  private val prefs = context.getSharedPreferences("hisabkitab_sync_prefs", Context.MODE_PRIVATE)

  private val _syncSummary = MutableStateFlow(
    SyncSummary(
      lastSyncMillis = if (prefs.contains("last_sync_time")) prefs.getLong("last_sync_time", 0L) else null,
      isSyncing = false,
      pendingCount = 0,
      syncError = null
    )
  )
  val syncSummary: StateFlow<SyncSummary> = _syncSummary.asStateFlow()

  private val _conflicts = MutableStateFlow<List<ConflictRecord>>(emptyList())
  val conflicts: StateFlow<List<ConflictRecord>> = _conflicts.asStateFlow()

  suspend fun refreshPendingCount() = withContext(Dispatchers.IO) {
    val count = dao.getSyncQueueDirect().size
    _syncSummary.value = _syncSummary.value.copy(pendingCount = count)
  }

  suspend fun enqueueItem(entityType: String, entitySyncId: String, action: SyncAction) = withContext(Dispatchers.IO) {
    try {
      dao.enqueueSync(
        SyncQueueEntity(
          entityType = entityType,
          entitySyncId = entitySyncId,
          action = action.name,
          timestamp = System.currentTimeMillis()
        )
      )
      refreshPendingCount()
    } catch (e: Exception) {
      Log.e(TAG, "Error enqueueing sync: ${e.message}")
    }
  }

  /**
   * Safe migration of pre-existing local records into newly authenticated cloud account
   */
  suspend fun migrateLocalDataToCloud(): Result<Int> = withContext(Dispatchers.IO) {
    val userId = authManager.getCurrentUserId()
      ?: return@withContext Result.failure(IllegalStateException("User is not authenticated"))

    try {
      _syncSummary.value = _syncSummary.value.copy(isSyncing = true, syncError = null)

      var migratedCount = 0
      // Enqueue all accounts
      for (acc in dao.getAllAccountsDirect()) {
        dao.enqueueSync(SyncQueueEntity(entityType = "ACCOUNT", entitySyncId = acc.syncId, action = SyncAction.CREATE.name))
        migratedCount++
      }
      // Enqueue all transactions
      for (tx in dao.getAllTransactionsDirect()) {
        dao.enqueueSync(SyncQueueEntity(entityType = "TRANSACTION", entitySyncId = tx.id, action = SyncAction.CREATE.name))
        migratedCount++
      }
      // Enqueue people
      for (p in dao.getAllPeopleDirect()) {
        dao.enqueueSync(SyncQueueEntity(entityType = "PERSON", entitySyncId = p.syncId, action = SyncAction.CREATE.name))
        migratedCount++
      }
      // Enqueue loans
      for (l in dao.getAllLoansDirect()) {
        dao.enqueueSync(SyncQueueEntity(entityType = "LOAN", entitySyncId = l.syncId, action = SyncAction.CREATE.name))
        migratedCount++
      }
      // Enqueue budgets
      for (b in dao.getAllBudgetsDirect()) {
        dao.enqueueSync(SyncQueueEntity(entityType = "BUDGET", entitySyncId = b.syncId, action = SyncAction.CREATE.name))
        migratedCount++
      }
      // Enqueue savings
      for (s in dao.getAllSavingsGoalsDirect()) {
        dao.enqueueSync(SyncQueueEntity(entityType = "SAVINGS_GOAL", entitySyncId = s.syncId, action = SyncAction.CREATE.name))
        migratedCount++
      }
      // Enqueue recurring
      for (r in dao.getAllRecurringDirect()) {
        dao.enqueueSync(SyncQueueEntity(entityType = "RECURRING", entitySyncId = r.syncId, action = SyncAction.CREATE.name))
        migratedCount++
      }
      // Enqueue zakat
      for (z in dao.getAllZakatCalculationsDirect()) {
        dao.enqueueSync(SyncQueueEntity(entityType = "ZAKAT", entitySyncId = z.syncId, action = SyncAction.CREATE.name))
        migratedCount++
      }
      // Enqueue assets/liabilities
      for (al in dao.getAllAssetsLiabilitiesDirect()) {
        dao.enqueueSync(SyncQueueEntity(entityType = "ASSET_LIABILITY", entitySyncId = al.syncId, action = SyncAction.CREATE.name))
        migratedCount++
      }
      // Enqueue attachments
      for (att in dao.getAllAttachmentsDirect()) {
        dao.enqueueSync(SyncQueueEntity(entityType = "ATTACHMENT", entitySyncId = att.syncId, action = SyncAction.CREATE.name))
        migratedCount++
      }
      // Enqueue record sheets
      for (sheet in dao.getAllSheetsDirect()) {
        dao.enqueueSync(SyncQueueEntity(entityType = "RECORD_SHEET", entitySyncId = sheet.id, action = SyncAction.CREATE.name))
        migratedCount++
      }

      // Now execute the sync immediately
      performSyncInternal(userId)

      Result.success(migratedCount)
    } catch (e: Exception) {
      Log.e(TAG, "Failed migration: ${e.message}")
      _syncSummary.value = _syncSummary.value.copy(isSyncing = false, syncError = e.localizedMessage)
      Result.failure(e)
    }
  }

  suspend fun performSync(): Result<Unit> = withContext(Dispatchers.IO) {
    val userId = authManager.getCurrentUserId()
    if (userId == null) {
      val msg = "Offline / Unauthenticated - sync queued locally"
      _syncSummary.value = _syncSummary.value.copy(syncError = null)
      return@withContext Result.success(Unit)
    }

    syncMutex.withLock {
      try {
        _syncSummary.value = _syncSummary.value.copy(isSyncing = true, syncError = null)
        performSyncInternal(userId)
        val now = System.currentTimeMillis()
        prefs.edit().putLong("last_sync_time", now).apply()
        _syncSummary.value = _syncSummary.value.copy(
          isSyncing = false,
          lastSyncMillis = now,
          pendingCount = dao.getSyncQueueDirect().size,
          syncError = null
        )
        Result.success(Unit)
      } catch (e: Exception) {
        Log.e(TAG, "Sync error: ${e.message}")
        _syncSummary.value = _syncSummary.value.copy(
          isSyncing = false,
          syncError = e.localizedMessage ?: "Sync error occurred"
        )
        Result.failure(e)
      }
    }
  }

  private suspend fun performSyncInternal(userId: String) {
    // 1. PUSH local changes from SyncQueue
    val queue = dao.getSyncQueueDirect()
    for (item in queue) {
      try {
        when (item.entityType) {
          "ACCOUNT" -> {
            val entity = dao.getAccountBySyncId(item.entitySyncId)
            if (entity != null) {
              if (item.action == SyncAction.DELETE.name || entity.isDeleted) {
                firestoreDataSource.deleteAccountRemote(userId, item.entitySyncId)
              } else {
                firestoreDataSource.uploadAccount(userId, entity)
                dao.updateAccount(entity.copy(syncStatus = SyncStatus.SYNCED))
              }
            }
          }
          "TRANSACTION" -> {
            val entity = dao.getTransactionById(item.entitySyncId)
            if (entity != null) {
              if (item.action == SyncAction.DELETE.name || entity.isDeleted) {
                firestoreDataSource.deleteTransactionRemote(userId, item.entitySyncId)
              } else {
                firestoreDataSource.uploadTransaction(userId, entity)
                dao.insertTransaction(entity.copy(syncStatus = SyncStatus.SYNCED))
              }
            }
          }
          "PERSON" -> {
            val entity = dao.getPersonBySyncId(item.entitySyncId)
            if (entity != null) {
              if (item.action == SyncAction.DELETE.name || entity.isDeleted) {
                firestoreDataSource.deletePersonRemote(userId, item.entitySyncId)
              } else {
                firestoreDataSource.uploadPerson(userId, entity)
                dao.updatePerson(entity.copy(syncStatus = SyncStatus.SYNCED))
              }
            }
          }
          "LOAN" -> {
            val entity = dao.getLoanBySyncId(item.entitySyncId)
            if (entity != null) {
              if (item.action == SyncAction.DELETE.name || entity.isDeleted) {
                firestoreDataSource.deleteLoanRemote(userId, item.entitySyncId)
              } else {
                firestoreDataSource.uploadLoan(userId, entity)
                dao.updateLoan(entity.copy(syncStatus = SyncStatus.SYNCED))
              }
            }
          }
          "BUDGET" -> {
            val entity = dao.getBudgetBySyncId(item.entitySyncId)
            if (entity != null) {
              if (item.action == SyncAction.DELETE.name || entity.isDeleted) {
                firestoreDataSource.deleteBudgetRemote(userId, item.entitySyncId)
              } else {
                firestoreDataSource.uploadBudget(userId, entity)
                dao.updateBudget(entity.copy(syncStatus = SyncStatus.SYNCED))
              }
            }
          }
          "SAVINGS_GOAL" -> {
            val entity = dao.getSavingsGoalBySyncId(item.entitySyncId)
            if (entity != null) {
              if (item.action == SyncAction.DELETE.name || entity.isDeleted) {
                firestoreDataSource.deleteSavingsGoalRemote(userId, item.entitySyncId)
              } else {
                firestoreDataSource.uploadSavingsGoal(userId, entity)
                dao.updateSavingsGoal(entity.copy(syncStatus = SyncStatus.SYNCED))
              }
            }
          }
          "RECURRING" -> {
            val entity = dao.getRecurringBySyncId(item.entitySyncId)
            if (entity != null) {
              if (item.action == SyncAction.DELETE.name || entity.isDeleted) {
                firestoreDataSource.deleteRecurringRemote(userId, item.entitySyncId)
              } else {
                firestoreDataSource.uploadRecurring(userId, entity)
                dao.updateRecurring(entity.copy(syncStatus = SyncStatus.SYNCED))
              }
            }
          }
          "ZAKAT" -> {
            val entity = dao.getZakatCalculationBySyncId(item.entitySyncId)
            if (entity != null) {
              if (item.action == SyncAction.DELETE.name || entity.isDeleted) {
                firestoreDataSource.deleteZakatRemote(userId, item.entitySyncId)
              } else {
                firestoreDataSource.uploadZakat(userId, entity)
              }
            }
          }
          "ASSET_LIABILITY" -> {
            val entity = dao.getAssetLiabilityBySyncId(item.entitySyncId)
            if (entity != null) {
              if (item.action == SyncAction.DELETE.name || entity.isDeleted) {
                firestoreDataSource.deleteAssetLiabilityRemote(userId, item.entitySyncId, entity.isAsset)
              } else {
                firestoreDataSource.uploadAssetLiability(userId, entity)
                dao.updateAssetLiability(entity.copy(syncStatus = SyncStatus.SYNCED))
              }
            }
          }
          "ATTACHMENT" -> {
            val entity = dao.getAttachmentBySyncId(item.entitySyncId)
            if (entity != null) {
              if (item.action == SyncAction.DELETE.name || entity.isDeleted) {
                entity.cloudPath?.let { storageManager.deleteAttachment(it) }
                firestoreDataSource.deleteAttachmentRemote(userId, item.entitySyncId)
              } else {
                // Upload binary to Firebase Storage first
                val uploadRes = storageManager.uploadAttachment(userId, entity)
                val uploadedEntity = uploadRes.getOrNull() ?: entity
                firestoreDataSource.uploadAttachmentMetadata(userId, uploadedEntity)
                dao.updateAttachment(uploadedEntity.copy(syncStatus = SyncStatus.SYNCED))
              }
            }
          }
          "RECORD_SHEET" -> {
            val entity = dao.getSheetById(item.entitySyncId)
            if (entity != null) {
              if (item.action == SyncAction.DELETE.name || entity.isDeleted) {
                firestoreDataSource.deleteSheetRemote(userId, item.entitySyncId)
              } else {
                firestoreDataSource.uploadSheet(userId, entity)
                dao.updateSheet(entity.copy(syncStatus = SyncStatus.SYNCED))
              }
            }
          }
        }
        // Success for this item, remove from queue
        dao.deleteSyncQueueItem(item.id)
      } catch (e: Exception) {
        Log.e(TAG, "Error pushing queue item ${item.entityType}:${item.entitySyncId}: ${e.message}")
        dao.incrementSyncRetry(item.id, e.localizedMessage)
      }
    }

    // 2. PULL remote changes since last sync time
    val sinceMillis = prefs.getLong("last_sync_time", 0L)

    // Pull Accounts
    val remoteAccounts = firestoreDataSource.fetchRemoteAccounts(userId, sinceMillis)
    for (remote in remoteAccounts) {
      val local = dao.getAccountBySyncId(remote.syncId)
      if (local == null) {
        if (!remote.isDeleted) {
          dao.insertAccount(remote.copy(id = 0, syncStatus = SyncStatus.SYNCED))
        }
      } else {
        // Last write wins for account metadata
        if (remote.lastModifiedMillis > local.lastModifiedMillis) {
          dao.updateAccount(
            remote.copy(
              id = local.id,
              syncStatus = SyncStatus.SYNCED
            )
          )
        }
      }
    }

    // Pull Transactions (Careful financial conflict handling!)
    val remoteTransactions = firestoreDataSource.fetchRemoteTransactions(userId, sinceMillis)
    val conflictsList = _conflicts.value.toMutableList()
    for (remote in remoteTransactions) {
      val local = dao.getTransactionById(remote.id)
      if (local == null) {
        if (!remote.isDeleted) {
          dao.insertTransaction(remote.copy(syncStatus = SyncStatus.SYNCED))
        }
      } else {
        if (local.syncStatus == SyncStatus.PENDING_SYNC &&
          (local.amountPaisa != remote.amountPaisa || local.type != remote.type)) {
          // CONFLICT DETECTED on a financial transaction!
          // As required by Feature 8:
          // Preserve both or generate adjustment/reversal record, never silently overwrite!
          val conflictMsg = "Transaction conflict detected on '${local.description}' (Local: Rs. ${local.amountPaisa / 100.0} vs Remote: Rs. ${remote.amountPaisa / 100.0})"
          Log.w(TAG, conflictMsg)

          // Mark local transaction with conflict
          val flaggedLocal = local.copy(
            syncStatus = SyncStatus.CONFLICT,
            conflictReason = conflictMsg
          )
          dao.insertTransaction(flaggedLocal)

          // Also create a correction / adjustment record to preserve remote data safely
          val adjustmentTx = remote.copy(
            id = UUID.randomUUID().toString(),
            description = "[Synced Adjustment] ${remote.description}",
            syncStatus = SyncStatus.SYNCED
          )
          dao.insertTransaction(adjustmentTx)

          conflictsList.add(
            ConflictRecord(
              id = local.id,
              entityType = "TRANSACTION",
              description = conflictMsg,
              localDataSummary = "Type: ${local.type}, Amount: Rs. ${local.amountPaisa / 100.0}",
              remoteDataSummary = "Type: ${remote.type}, Amount: Rs. ${remote.amountPaisa / 100.0}"
            )
          )
        } else {
          // No financial conflict, remote is newer
          if (remote.updatedAt >= local.updatedAt) {
            dao.insertTransaction(remote.copy(syncStatus = SyncStatus.SYNCED))
          }
        }
      }
    }
    _conflicts.value = conflictsList

    // Pull People
    val remotePeople = firestoreDataSource.fetchRemotePeople(userId, sinceMillis)
    for (remote in remotePeople) {
      val local = dao.getPersonBySyncId(remote.syncId)
      if (local == null) {
        if (!remote.isDeleted) {
          dao.insertPerson(remote.copy(id = 0, syncStatus = SyncStatus.SYNCED))
        }
      } else {
        if (remote.lastModifiedMillis > local.lastModifiedMillis) {
          dao.updatePerson(remote.copy(id = local.id, syncStatus = SyncStatus.SYNCED))
        }
      }
    }

    // Pull Loans
    val remoteLoans = firestoreDataSource.fetchRemoteLoans(userId, sinceMillis)
    for (remote in remoteLoans) {
      val local = dao.getLoanBySyncId(remote.syncId)
      if (local == null) {
        if (!remote.isDeleted) {
          dao.insertLoan(remote.copy(id = 0, syncStatus = SyncStatus.SYNCED))
        }
      } else {
        if (remote.lastModifiedMillis > local.lastModifiedMillis) {
          dao.updateLoan(remote.copy(id = local.id, syncStatus = SyncStatus.SYNCED))
        }
      }
    }

    // Pull Budgets
    val remoteBudgets = firestoreDataSource.fetchRemoteBudgets(userId, sinceMillis)
    for (remote in remoteBudgets) {
      val local = dao.getBudgetBySyncId(remote.syncId)
      if (local == null) {
        if (!remote.isDeleted) {
          dao.insertBudget(remote.copy(id = 0, syncStatus = SyncStatus.SYNCED))
        }
      } else {
        if (remote.lastModifiedMillis > local.lastModifiedMillis) {
          dao.updateBudget(remote.copy(id = local.id, syncStatus = SyncStatus.SYNCED))
        }
      }
    }

    // Pull Savings Goals
    val remoteGoals = firestoreDataSource.fetchRemoteSavingsGoals(userId, sinceMillis)
    for (remote in remoteGoals) {
      val local = dao.getSavingsGoalBySyncId(remote.syncId)
      if (local == null) {
        if (!remote.isDeleted) {
          dao.insertSavingsGoal(remote.copy(id = 0, syncStatus = SyncStatus.SYNCED))
        }
      } else {
        if (remote.lastModifiedMillis > local.lastModifiedMillis) {
          dao.updateSavingsGoal(remote.copy(id = local.id, syncStatus = SyncStatus.SYNCED))
        }
      }
    }

    // Pull Recurring
    val remoteRecurring = firestoreDataSource.fetchRemoteRecurring(userId, sinceMillis)
    for (remote in remoteRecurring) {
      val local = dao.getRecurringBySyncId(remote.syncId)
      if (local == null) {
        if (!remote.isDeleted) {
          dao.insertRecurring(remote.copy(id = 0, syncStatus = SyncStatus.SYNCED))
        }
      } else {
        if (remote.lastModifiedMillis > local.lastModifiedMillis) {
          dao.updateRecurring(remote.copy(id = local.id, syncStatus = SyncStatus.SYNCED))
        }
      }
    }

    // Pull Zakat
    val remoteZakat = firestoreDataSource.fetchRemoteZakat(userId, sinceMillis)
    for (remote in remoteZakat) {
      val local = dao.getZakatCalculationBySyncId(remote.syncId)
      if (local == null && !remote.isDeleted) {
        dao.insertZakatCalculation(remote.copy(id = 0, syncStatus = SyncStatus.SYNCED))
      }
    }

    // Pull Assets & Liabilities
    val remoteAL = firestoreDataSource.fetchRemoteAssetsLiabilities(userId, sinceMillis)
    for (remote in remoteAL) {
      val local = dao.getAssetLiabilityBySyncId(remote.syncId)
      if (local == null) {
        if (!remote.isDeleted) {
          dao.insertAssetLiability(remote.copy(id = 0, syncStatus = SyncStatus.SYNCED))
        }
      } else {
        if (remote.lastModifiedMillis > local.lastModifiedMillis) {
          dao.updateAssetLiability(remote.copy(id = local.id, syncStatus = SyncStatus.SYNCED))
        }
      }
    }

    // Pull Attachments Metadata
    val remoteAttachments = firestoreDataSource.fetchRemoteAttachments(userId, sinceMillis)
    for (remote in remoteAttachments) {
      val local = dao.getAttachmentBySyncId(remote.syncId)
      if (local == null && !remote.isDeleted) {
        dao.insertAttachment(remote.copy(id = 0, syncStatus = SyncStatus.SYNCED))
      }
    }

    // Pull Record Sheets
    val remoteSheets = firestoreDataSource.fetchRemoteSheets(userId, sinceMillis)
    for (remote in remoteSheets) {
      val local = dao.getSheetById(remote.id)
      if (local == null) {
        if (!remote.isDeleted) {
          dao.insertSheet(remote.copy(syncStatus = SyncStatus.SYNCED))
        }
      } else {
        if (remote.updatedAt > local.updatedAt) {
          dao.updateSheet(remote.copy(syncStatus = SyncStatus.SYNCED))
        }
      }
    }
  }

  suspend fun purgeAllCloudAndLocalData(): Result<Unit> = withContext(Dispatchers.IO) {
    val userId = authManager.getCurrentUserId()
    try {
      if (userId != null) {
        // Clean storage
        storageManager.deleteAllUserAttachments(userId)
        // Clean firestore
        firestoreDataSource.deleteAllUserData(userId)
      }
      // Clean local Room
      dao.clearCompleteLocalDatabase()
      prefs.edit().clear().apply()
      _syncSummary.value = SyncSummary(lastSyncMillis = null, isSyncing = false, pendingCount = 0, syncError = null)
      Result.success(Unit)
    } catch (e: Exception) {
      Log.e(TAG, "Error purging data: ${e.message}")
      Result.failure(e)
    }
  }
}
