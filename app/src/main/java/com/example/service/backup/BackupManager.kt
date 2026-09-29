package com.example.service.backup

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.data.local.dao.HisabKitabDao
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.SyncStatus
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.UUID

data class BackupSnapshot(
  val id: String,
  val timestamp: Long,
  val deviceName: String,
  val accountsCount: Int,
  val transactionsCount: Int,
  val totalRecords: Int,
  val downloadUrl: String? = null
)

class BackupManager(
  private val context: Context,
  private val dao: HisabKitabDao,
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
  private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
  private val TAG = "BackupManager"

  private fun userDoc(userId: String) = firestore.collection("users").document(userId)

  suspend fun getAvailableBackups(userId: String): List<BackupSnapshot> = withContext(Dispatchers.IO) {
    try {
      val docs = userDoc(userId).collection("backups").orderBy("timestamp").get().await()
      docs.documents.reversed().mapNotNull { doc ->
        try {
          BackupSnapshot(
            id = doc.getString("id") ?: doc.id,
            timestamp = doc.getLong("timestamp") ?: 0L,
            deviceName = doc.getString("deviceName") ?: "Android Device",
            accountsCount = (doc.getLong("accountsCount") ?: 0L).toInt(),
            transactionsCount = (doc.getLong("transactionsCount") ?: 0L).toInt(),
            totalRecords = (doc.getLong("totalRecords") ?: 0L).toInt(),
            downloadUrl = doc.getString("downloadUrl")
          )
        } catch (e: Exception) {
          null
        }
      }
    } catch (e: Exception) {
      Log.e(TAG, "Error fetching backups: ${e.message}")
      emptyList()
    }
  }

  suspend fun createCloudBackup(userId: String): Result<BackupSnapshot> = withContext(Dispatchers.IO) {
    try {
      val accounts = dao.getAllAccountsDirect()
      val transactions = dao.getAllTransactionsDirect()
      val people = dao.getAllPeopleDirect()
      val loans = dao.getAllLoansDirect()
      val budgets = dao.getAllBudgetsDirect()
      val goals = dao.getAllSavingsGoalsDirect()
      val recurring = dao.getAllRecurringDirect()
      val zakat = dao.getAllZakatCalculationsDirect()
      val assetsLiabilities = dao.getAllAssetsLiabilitiesDirect()

      val totalRecords = accounts.size + transactions.size + people.size + loans.size +
        budgets.size + goals.size + recurring.size + zakat.size + assetsLiabilities.size

      val backupId = UUID.randomUUID().toString()
      val now = System.currentTimeMillis()
      val deviceName = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"

      // Construct JSON Snapshot
      val root = JSONObject().apply {
        put("version", 2)
        put("id", backupId)
        put("timestamp", now)
        put("deviceName", deviceName)
        put("accountsCount", accounts.size)
        put("transactionsCount", transactions.size)
        put("totalRecords", totalRecords)

        val accArray = JSONArray()
        accounts.forEach { acc ->
          accArray.put(JSONObject().apply {
            put("syncId", acc.syncId)
            put("name", acc.name)
            put("type", acc.type.name)
            put("openingBalancePaisa", acc.openingBalancePaisa)
            put("currentBalancePaisa", acc.currentBalancePaisa)
            put("currency", acc.currency)
            put("accountNumber", acc.accountNumber)
            put("bankName", acc.bankName)
            put("colorHex", acc.colorHex)
            put("iconName", acc.iconName)
            put("notes", acc.notes)
            put("isArchived", acc.isArchived)
            put("createdAt", acc.createdAt)
          })
        }
        put("accounts", accArray)

        val txArray = JSONArray()
        transactions.forEach { tx ->
          txArray.put(JSONObject().apply {
            put("id", tx.id)
            put("type", tx.type.name)
            put("amountPaisa", tx.amountPaisa)
            put("sourceAccountId", tx.sourceAccountId)
            put("destinationAccountId", tx.destinationAccountId)
            put("category", tx.category)
            put("personId", tx.personId)
            put("personName", tx.personName)
            put("loanId", tx.loanId)
            put("dateMillis", tx.dateMillis)
            put("description", tx.description)
            put("notes", tx.notes)
            put("vendorOrSource", tx.vendorOrSource)
            put("tags", tx.tags)
            put("isRecurring", tx.isRecurring)
            put("createdAt", tx.createdAt)
          })
        }
        put("transactions", txArray)
      }

      val jsonBytes = root.toString(2).toByteArray(StandardCharsets.UTF_8)

      // Upload snapshot to Storage
      val storageRef = storage.reference.child("users/$userId/backups/$backupId.json")
      storageRef.putBytes(jsonBytes).await()
      val downloadUrl = try { storageRef.downloadUrl.await().toString() } catch (e: Exception) { null }

      // Save metadata to Firestore
      val meta = hashMapOf(
        "id" to backupId,
        "timestamp" to now,
        "deviceName" to deviceName,
        "accountsCount" to accounts.size,
        "transactionsCount" to transactions.size,
        "totalRecords" to totalRecords,
        "downloadUrl" to downloadUrl
      )
      userDoc(userId).collection("backups").document(backupId).set(meta, SetOptions.merge()).await()

      val snapshot = BackupSnapshot(
        id = backupId,
        timestamp = now,
        deviceName = deviceName,
        accountsCount = accounts.size,
        transactionsCount = transactions.size,
        totalRecords = totalRecords,
        downloadUrl = downloadUrl
      )
      Result.success(snapshot)
    } catch (e: Exception) {
      Log.e(TAG, "Failed creating backup: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun restoreBackup(
    userId: String,
    backupId: String,
    mergeWithCurrent: Boolean
  ): Result<Unit> = withContext(Dispatchers.IO) {
    try {
      val storageRef = storage.reference.child("users/$userId/backups/$backupId.json")
      val bytes = storageRef.getBytes(25L * 1024 * 1024).await()
      val jsonStr = String(bytes, StandardCharsets.UTF_8)
      val root = JSONObject(jsonStr)

      if (!mergeWithCurrent) {
        // Clear existing local data
        dao.clearCompleteLocalDatabase()
      }

      // Restore accounts
      val accArray = root.optJSONArray("accounts") ?: JSONArray()
      for (i in 0 until accArray.length()) {
        val obj = accArray.getJSONObject(i)
        val syncId = obj.optString("syncId", UUID.randomUUID().toString())
        val existing = dao.getAccountBySyncId(syncId)

        if (existing == null) {
          dao.insertAccount(
            AccountEntity(
              id = 0,
              syncId = syncId,
              name = obj.getString("name"),
              type = com.example.domain.model.AccountType.valueOf(obj.optString("type", "CASH")),
              openingBalancePaisa = obj.optLong("openingBalancePaisa", 0L),
              currentBalancePaisa = obj.optLong("currentBalancePaisa", 0L),
              currency = obj.optString("currency", "PKR"),
              accountNumber = obj.optString("accountNumber", ""),
              bankName = obj.optString("bankName", ""),
              colorHex = obj.optString("colorHex", "#0D654D"),
              iconName = obj.optString("iconName", "account_balance"),
              notes = obj.optString("notes", ""),
              isArchived = obj.optBoolean("isArchived", false),
              createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              syncStatus = SyncStatus.SYNCED
            )
          )
        }
      }

      // Restore transactions
      val txArray = root.optJSONArray("transactions") ?: JSONArray()
      for (i in 0 until txArray.length()) {
        val obj = txArray.getJSONObject(i)
        val txId = obj.getString("id")
        val existing = dao.getTransactionById(txId)
        if (existing == null) {
          dao.insertTransaction(
            TransactionEntity(
              id = txId,
              type = com.example.domain.model.TransactionType.valueOf(obj.optString("type", "EXPENSE")),
              amountPaisa = obj.getLong("amountPaisa"),
              sourceAccountId = if (obj.has("sourceAccountId") && !obj.isNull("sourceAccountId")) obj.getLong("sourceAccountId") else null,
              destinationAccountId = if (obj.has("destinationAccountId") && !obj.isNull("destinationAccountId")) obj.getLong("destinationAccountId") else null,
              category = obj.optString("category", "General"),
              personId = if (obj.has("personId") && !obj.isNull("personId")) obj.getLong("personId") else null,
              personName = obj.optString("personName", ""),
              loanId = if (obj.has("loanId") && !obj.isNull("loanId")) obj.getLong("loanId") else null,
              dateMillis = obj.optLong("dateMillis", System.currentTimeMillis()),
              description = obj.optString("description", ""),
              notes = obj.optString("notes", ""),
              vendorOrSource = obj.optString("vendorOrSource", ""),
              tags = obj.optString("tags", ""),
              isRecurring = obj.optBoolean("isRecurring", false),
              createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              syncStatus = SyncStatus.SYNCED
            )
          )
        }
      }

      Result.success(Unit)
    } catch (e: Exception) {
      Log.e(TAG, "Restore error: ${e.message}")
      Result.failure(e)
    }
  }
}
