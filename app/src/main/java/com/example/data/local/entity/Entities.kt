package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AccountType
import com.example.domain.model.LoanStatus
import com.example.domain.model.LoanType
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import java.util.UUID

@Entity(
  tableName = "accounts",
  indices = [
    Index(value = ["name"], unique = true),
    Index(value = ["syncId"], unique = true)
  ]
)
data class AccountEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val name: String,
  val type: AccountType,
  val openingBalancePaisa: Long = 0L,
  val currentBalancePaisa: Long = 0L,
  val currency: String = "PKR",
  val accountNumber: String = "",
  val bankName: String = "",
  val colorHex: String = "#0D654D",
  val iconName: String = "account_balance",
  val notes: String = "",
  val isArchived: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val lastModifiedMillis: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  val isDeleted: Boolean = false
)

@Entity(
  tableName = "record_sheets",
  indices = [
    Index(value = ["userId"]),
    Index(value = ["isArchived"]),
    Index(value = ["isDeleted"])
  ]
)
data class RecordSheetEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val userId: String = "local_user",
  val name: String,
  val description: String = "",
  val iconName: String = "folder",
  val colorHex: String = "#0D654D",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val isArchived: Boolean = false,
  val isDeleted: Boolean = false,
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

@Entity(
  tableName = "transactions",
  indices = [
    Index(value = ["dateMillis"]),
    Index(value = ["type"]),
    Index(value = ["sourceAccountId"]),
    Index(value = ["destinationAccountId"]),
    Index(value = ["category"]),
    Index(value = ["sheetId"])
  ]
)
data class TransactionEntity(
  @PrimaryKey val id: String, // UUID for auditability and cloud-sync safety
  val type: TransactionType,
  val amountPaisa: Long,
  val sourceAccountId: Long? = null,
  val destinationAccountId: Long? = null,
  val category: String = "General",
  val sheetId: String? = null,
  val personId: Long? = null,
  val personName: String = "",
  val loanId: Long? = null,
  val dateMillis: Long = System.currentTimeMillis(),
  val description: String = "",
  val notes: String = "",
  val vendorOrSource: String = "",
  val tags: String = "",
  val isRecurring: Boolean = false,
  val receiptPath: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  val isDeleted: Boolean = false,
  val conflictReason: String? = null
)

@Entity(
  tableName = "people",
  indices = [Index(value = ["syncId"], unique = true)]
)
data class PersonEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val name: String,
  val phone: String = "",
  val email: String = "",
  val address: String = "",
  val notes: String = "",
  val receivablePaisa: Long = 0L, // They owe me
  val payablePaisa: Long = 0L,    // I owe them
  val createdAt: Long = System.currentTimeMillis(),
  val lastModifiedMillis: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  val isDeleted: Boolean = false
)

@Entity(
  tableName = "loans",
  indices = [
    Index(value = ["personId"]),
    Index(value = ["status"]),
    Index(value = ["syncId"], unique = true)
  ]
)
data class LoanEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val personId: Long? = null,
  val personName: String,
  val type: LoanType, // GIVEN (we gave loan) or RECEIVED (we took loan)
  val principalPaisa: Long,
  val remainingPaisa: Long,
  val interestRatePercent: Double = 0.0,
  val startDateMillis: Long = System.currentTimeMillis(),
  val dueDateMillis: Long = System.currentTimeMillis() + (30L * 24 * 3600 * 1000),
  val installmentAmountPaisa: Long = 0L,
  val installmentFrequency: String = "Monthly",
  val status: LoanStatus = LoanStatus.ACTIVE,
  val linkedAccountId: Long? = null,
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val lastModifiedMillis: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  val isDeleted: Boolean = false
)

@Entity(
  tableName = "budgets",
  indices = [
    Index(value = ["category", "monthYear"], unique = true),
    Index(value = ["syncId"], unique = true)
  ]
)
data class BudgetEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val name: String,
  val category: String,
  val amountPaisa: Long,
  val monthYear: String, // e.g. "2026-09"
  val alertThresholdPercent: Int = 80,
  val notes: String = "",
  val lastModifiedMillis: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  val isDeleted: Boolean = false
)

@Entity(
  tableName = "savings_goals",
  indices = [Index(value = ["syncId"], unique = true)]
)
data class SavingsGoalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val title: String,
  val targetAmountPaisa: Long,
  val currentSavedPaisa: Long = 0L,
  val targetDateMillis: Long = System.currentTimeMillis() + (90L * 24 * 3600 * 1000),
  val linkedAccountId: Long? = null,
  val category: String = "General",
  val isCompleted: Boolean = false,
  val lastModifiedMillis: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  val isDeleted: Boolean = false
)

@Entity(
  tableName = "recurring_transactions",
  indices = [Index(value = ["syncId"], unique = true)]
)
data class RecurringTransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val title: String,
  val amountPaisa: Long,
  val type: TransactionType,
  val frequency: String = "MONTHLY", // DAILY, WEEKLY, MONTHLY, YEARLY
  val category: String,
  val sourceAccountId: Long?,
  val destinationAccountId: Long? = null,
  val nextExecutionDateMillis: Long,
  val lastExecutionDateMillis: Long? = null,
  val isActive: Boolean = true,
  val lastModifiedMillis: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  val isDeleted: Boolean = false
)

@Entity(
  tableName = "zakat_calculations",
  indices = [Index(value = ["syncId"], unique = true)]
)
data class ZakatCalculationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val dateMillis: Long = System.currentTimeMillis(),
  val goldPricePerGram: Double,
  val silverPricePerGram: Double,
  val nisabStandard: String = "SILVER", // SILVER or GOLD
  val cashInHandPaisa: Long = 0L,
  val bankBalancesPaisa: Long = 0L,
  val goldValuePaisa: Long = 0L,
  val silverValuePaisa: Long = 0L,
  val investmentsPaisa: Long = 0L,
  val inventoryPaisa: Long = 0L,
  val receivablesPaisa: Long = 0L,
  val deductibleLiabilitiesPaisa: Long = 0L,
  val netZakatablePaisa: Long,
  val nisabThresholdPaisa: Long,
  val isAboveNisab: Boolean,
  val zakatPayablePaisa: Long,
  val notes: String = "",
  val lastModifiedMillis: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  val isDeleted: Boolean = false
)

@Entity(
  tableName = "assets_liabilities",
  indices = [Index(value = ["syncId"], unique = true)]
)
data class AssetLiabilityEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val title: String,
  val isAsset: Boolean, // true = Asset, false = Liability
  val category: String,
  val valuationPaisa: Long,
  val purchaseDateMillis: Long = System.currentTimeMillis(),
  val notes: String = "",
  val lastModifiedMillis: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  val isDeleted: Boolean = false
)

@Entity(
  tableName = "attachments",
  indices = [
    Index(value = ["recordId"]),
    Index(value = ["syncId"], unique = true)
  ]
)
data class AttachmentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val syncId: String = UUID.randomUUID().toString(),
  val recordId: String, // e.g. transactionId
  val recordType: String = "TRANSACTION",
  val fileName: String,
  val fileType: String, // "image/jpeg", "image/png", "application/pdf"
  val fileSize: Long,
  val localPath: String,
  val cloudPath: String? = null,
  val downloadUrl: String? = null,
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false
)

@Entity(
  tableName = "sync_queue",
  indices = [
    Index(value = ["entityType", "entitySyncId"], unique = true),
    Index(value = ["timestamp"])
  ]
)
data class SyncQueueEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val entityType: String, // "ACCOUNT", "TRANSACTION", "PERSON", "LOAN", "BUDGET", "SAVINGS_GOAL", "RECURRING", "ZAKAT", "ASSET_LIABILITY", "ATTACHMENT"
  val entitySyncId: String,
  val action: String, // "CREATE", "UPDATE", "DELETE"
  val timestamp: Long = System.currentTimeMillis(),
  val retryCount: Int = 0,
  val lastError: String? = null
)
