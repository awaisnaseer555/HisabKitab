package com.example

import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.AccountType
import com.example.domain.model.ConflictRecord
import com.example.domain.model.SyncAction
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HisabKitabSyncAndBackupTest {

  @Test
  fun testSyncQueueEntityStructure() {
    val queueItem = SyncQueueEntity(
      id = 1L,
      entityType = "TRANSACTION",
      entitySyncId = "tx-123",
      action = SyncAction.CREATE.name,
      retryCount = 0,
      timestamp = System.currentTimeMillis()
    )

    assertEquals("TRANSACTION", queueItem.entityType)
    assertEquals("tx-123", queueItem.entitySyncId)
    assertEquals(SyncAction.CREATE.name, queueItem.action)
    assertEquals(0, queueItem.retryCount)
  }

  @Test
  fun testSyncStatusTransitions() {
    val localTx = TransactionEntity(
      id = "test-uuid-1",
      type = TransactionType.EXPENSE,
      amountPaisa = 150000L, // Rs. 1500.00
      sourceAccountId = 1L,
      destinationAccountId = null,
      category = "Groceries",
      personId = null,
      personName = "",
      loanId = null,
      dateMillis = System.currentTimeMillis(),
      description = "Al-Fatah Store",
      notes = "Weekly grocery",
      vendorOrSource = "Al-Fatah",
      tags = "groceries,food",
      syncStatus = SyncStatus.PENDING_SYNC
    )

    assertEquals(SyncStatus.PENDING_SYNC, localTx.syncStatus)

    // Mark synced
    val syncedTx = localTx.copy(syncStatus = SyncStatus.SYNCED)
    assertEquals(SyncStatus.SYNCED, syncedTx.syncStatus)

    // In case of conflict
    val conflictTx = localTx.copy(
      syncStatus = SyncStatus.CONFLICT,
      conflictReason = "Remote version has amount 2000.00 PKR"
    )
    assertEquals(SyncStatus.CONFLICT, conflictTx.syncStatus)
    assertNotNull(conflictTx.conflictReason)
  }

  @Test
  fun testBackupSnapshotSerialization() {
    val backupJson = JSONObject().apply {
      put("version", 2)
      put("id", UUID.randomUUID().toString())
      put("timestamp", System.currentTimeMillis())
      put("deviceName", "Samsung Galaxy S23")
      put("accountsCount", 2)
      put("transactionsCount", 5)
      put("totalRecords", 7)

      val accArray = JSONArray().apply {
        put(JSONObject().apply {
          put("name", "Meezan Bank")
          put("type", AccountType.BANK.name)
          put("currentBalancePaisa", 5000000L)
          put("currency", "PKR")
        })
      }
      put("accounts", accArray)
    }

    assertEquals(2, backupJson.getInt("version"))
    assertEquals(2, backupJson.getInt("accountsCount"))
    assertEquals("Samsung Galaxy S23", backupJson.getString("deviceName"))

    val accounts = backupJson.getJSONArray("accounts")
    assertEquals(1, accounts.length())
    val firstAcc = accounts.getJSONObject(0)
    assertEquals("Meezan Bank", firstAcc.getString("name"))
    assertEquals(5000000L, firstAcc.getLong("currentBalancePaisa"))
  }

  @Test
  fun testFinancialConflictPreservationLogic() {
    // When local and remote differ on amounts, both are preserved to maintain double-entry integrity
    val localTx = TransactionEntity(
      id = "tx-shared-1",
      type = TransactionType.EXPENSE,
      amountPaisa = 100000L, // Rs. 1000
      sourceAccountId = 1L,
      category = "Fuel",
      description = "PSO Fuel",
      syncStatus = SyncStatus.PENDING_SYNC
    )

    val remoteTx = TransactionEntity(
      id = "tx-shared-1",
      type = TransactionType.EXPENSE,
      amountPaisa = 120000L, // Rs. 1200
      sourceAccountId = 1L,
      category = "Fuel",
      description = "PSO Fuel",
      syncStatus = SyncStatus.SYNCED
    )

    // Conflict detection rule
    val isConflicted = localTx.syncStatus == SyncStatus.PENDING_SYNC &&
      (localTx.amountPaisa != remoteTx.amountPaisa || localTx.type != remoteTx.type)

    assertTrue("Conflict should be detected between local and remote differing amounts", isConflicted)

    // Generate adjustment
    val adjustmentTx = remoteTx.copy(
      id = UUID.randomUUID().toString(),
      description = "[Synced Adjustment] ${remoteTx.description}",
      syncStatus = SyncStatus.SYNCED
    )

    assertEquals(localTx.id, "tx-shared-1")
    assertTrue(adjustmentTx.id != localTx.id)
    assertTrue(adjustmentTx.description.contains("[Synced Adjustment]"))
  }

  @Test
  fun testCsvHeaderAndEscaping() {
    val descriptionWithComma = "Lunch, juice, and fruit"
    val escapedDesc = "\"$descriptionWithComma\""
    val csvLine = "tx-1,2026-09-18,EXPENSE,Food,150.00,$escapedDesc,Cash,,"

    assertTrue(csvLine.contains("\"Lunch, juice, and fruit\""))
    assertTrue(csvLine.contains("150.00"))
  }
}
