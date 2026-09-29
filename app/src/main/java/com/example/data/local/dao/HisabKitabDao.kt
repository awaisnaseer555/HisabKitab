package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.AssetLiabilityEntity
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.RecordSheetEntity
import com.example.data.local.entity.RecurringTransactionEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.ZakatCalculationEntity
import com.example.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface HisabKitabDao {

  // Accounts
  @Query("SELECT * FROM accounts WHERE isDeleted = 0 ORDER BY isArchived ASC, name ASC")
  fun getAllAccounts(): Flow<List<AccountEntity>>

  @Query("SELECT * FROM accounts WHERE isArchived = 0 AND isDeleted = 0 ORDER BY name ASC")
  fun getActiveAccounts(): Flow<List<AccountEntity>>

  @Query("SELECT * FROM accounts WHERE id = :id")
  suspend fun getAccountById(id: Long): AccountEntity?

  @Query("SELECT * FROM accounts WHERE syncId = :syncId LIMIT 1")
  suspend fun getAccountBySyncId(syncId: String): AccountEntity?

  @Query("SELECT * FROM accounts")
  suspend fun getAllAccountsDirect(): List<AccountEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAccount(account: AccountEntity): Long

  @Update
  suspend fun updateAccount(account: AccountEntity)

  @Query("UPDATE accounts SET currentBalancePaisa = :balancePaisa, lastModifiedMillis = :now, syncStatus = :syncStatus WHERE id = :accountId")
  suspend fun updateAccountBalance(accountId: Long, balancePaisa: Long, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.PENDING_SYNC)

  @Query("UPDATE accounts SET isDeleted = 1, lastModifiedMillis = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun markAccountDeleted(id: Long, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  @Query("DELETE FROM accounts WHERE id = :id")
  suspend fun deleteAccountById(id: Long)

  // Transactions
  @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY dateMillis DESC, createdAt DESC")
  fun getAllTransactions(): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions WHERE isDeleted = 0 AND dateMillis BETWEEN :startMillis AND :endMillis ORDER BY dateMillis DESC")
  fun getTransactionsByDateRange(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions WHERE isDeleted = 0 AND (sourceAccountId = :accountId OR destinationAccountId = :accountId) ORDER BY dateMillis DESC")
  fun getTransactionsForAccount(accountId: Long): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions WHERE id = :id")
  suspend fun getTransactionById(id: String): TransactionEntity?

  @Query("SELECT * FROM transactions")
  suspend fun getAllTransactionsDirect(): List<TransactionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransaction(transaction: TransactionEntity)

  @Update
  suspend fun updateTransaction(transaction: TransactionEntity)

  @Query("UPDATE transactions SET isDeleted = 1, updatedAt = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun markTransactionDeleted(id: String, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  @Query("DELETE FROM transactions WHERE id = :id")
  suspend fun deleteTransactionById(id: String)

  @Query("SELECT * FROM transactions WHERE isDeleted = 0 AND sheetId = :sheetId ORDER BY dateMillis DESC, createdAt DESC")
  fun getTransactionsForSheet(sheetId: String): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions WHERE isDeleted = 0 AND sheetId = :sheetId ORDER BY dateMillis DESC, createdAt DESC")
  suspend fun getTransactionsForSheetDirect(sheetId: String): List<TransactionEntity>

  @Query("UPDATE transactions SET sheetId = :toSheetId, updatedAt = :now, syncStatus = :syncStatus WHERE sheetId = :fromSheetId")
  suspend fun reassignSheetTransactions(fromSheetId: String, toSheetId: String?, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.PENDING_SYNC)

  @Query("UPDATE transactions SET sheetId = NULL, updatedAt = :now, syncStatus = :syncStatus WHERE sheetId = :sheetId")
  suspend fun clearSheetFromTransactions(sheetId: String, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.PENDING_SYNC)

  @Query("UPDATE transactions SET isDeleted = 1, updatedAt = :now, syncStatus = :syncStatus WHERE sheetId = :sheetId")
  suspend fun markTransactionsForSheetDeleted(sheetId: String, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  // People / Ledgers
  @Query("SELECT * FROM people WHERE isDeleted = 0 ORDER BY name ASC")
  fun getAllPeople(): Flow<List<PersonEntity>>

  @Query("SELECT * FROM people WHERE id = :id")
  suspend fun getPersonById(id: Long): PersonEntity?

  @Query("SELECT * FROM people WHERE syncId = :syncId LIMIT 1")
  suspend fun getPersonBySyncId(syncId: String): PersonEntity?

  @Query("SELECT * FROM people")
  suspend fun getAllPeopleDirect(): List<PersonEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPerson(person: PersonEntity): Long

  @Update
  suspend fun updatePerson(person: PersonEntity)

  @Query("UPDATE people SET receivablePaisa = :receivable, payablePaisa = :payable, lastModifiedMillis = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun updatePersonBalances(id: Long, receivable: Long, payable: Long, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.PENDING_SYNC)

  @Query("UPDATE people SET isDeleted = 1, lastModifiedMillis = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun markPersonDeleted(id: Long, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  @Query("DELETE FROM people WHERE id = :id")
  suspend fun deletePersonById(id: Long)

  // Loans
  @Query("SELECT * FROM loans WHERE isDeleted = 0 ORDER BY status ASC, dueDateMillis ASC")
  fun getAllLoans(): Flow<List<LoanEntity>>

  @Query("SELECT * FROM loans WHERE id = :id")
  suspend fun getLoanById(id: Long): LoanEntity?

  @Query("SELECT * FROM loans WHERE syncId = :syncId LIMIT 1")
  suspend fun getLoanBySyncId(syncId: String): LoanEntity?

  @Query("SELECT * FROM loans")
  suspend fun getAllLoansDirect(): List<LoanEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLoan(loan: LoanEntity): Long

  @Update
  suspend fun updateLoan(loan: LoanEntity)

  @Query("UPDATE loans SET remainingPaisa = :remainingPaisa, status = :status, lastModifiedMillis = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun updateLoanStatus(id: Long, remainingPaisa: Long, status: String, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.PENDING_SYNC)

  @Query("UPDATE loans SET isDeleted = 1, lastModifiedMillis = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun markLoanDeleted(id: Long, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  @Query("DELETE FROM loans WHERE id = :id")
  suspend fun deleteLoanById(id: Long)

  // Budgets
  @Query("SELECT * FROM budgets WHERE isDeleted = 0 AND monthYear = :monthYear")
  fun getBudgetsForMonth(monthYear: String): Flow<List<BudgetEntity>>

  @Query("SELECT * FROM budgets WHERE isDeleted = 0")
  fun getAllBudgets(): Flow<List<BudgetEntity>>

  @Query("SELECT * FROM budgets WHERE id = :id")
  suspend fun getBudgetById(id: Long): BudgetEntity?

  @Query("SELECT * FROM budgets WHERE syncId = :syncId LIMIT 1")
  suspend fun getBudgetBySyncId(syncId: String): BudgetEntity?

  @Query("SELECT * FROM budgets")
  suspend fun getAllBudgetsDirect(): List<BudgetEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBudget(budget: BudgetEntity): Long

  @Update
  suspend fun updateBudget(budget: BudgetEntity)

  @Query("UPDATE budgets SET isDeleted = 1, lastModifiedMillis = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun markBudgetDeleted(id: Long, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  @Query("DELETE FROM budgets WHERE id = :id")
  suspend fun deleteBudgetById(id: Long)

  // Savings Goals
  @Query("SELECT * FROM savings_goals WHERE isDeleted = 0 ORDER BY isCompleted ASC, targetDateMillis ASC")
  fun getAllSavingsGoals(): Flow<List<SavingsGoalEntity>>

  @Query("SELECT * FROM savings_goals WHERE id = :id")
  suspend fun getSavingsGoalById(id: Long): SavingsGoalEntity?

  @Query("SELECT * FROM savings_goals WHERE syncId = :syncId LIMIT 1")
  suspend fun getSavingsGoalBySyncId(syncId: String): SavingsGoalEntity?

  @Query("SELECT * FROM savings_goals")
  suspend fun getAllSavingsGoalsDirect(): List<SavingsGoalEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSavingsGoal(goal: SavingsGoalEntity): Long

  @Update
  suspend fun updateSavingsGoal(goal: SavingsGoalEntity)

  @Query("UPDATE savings_goals SET isDeleted = 1, lastModifiedMillis = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun markSavingsGoalDeleted(id: Long, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  @Query("DELETE FROM savings_goals WHERE id = :id")
  suspend fun deleteSavingsGoalById(id: Long)

  // Recurring
  @Query("SELECT * FROM recurring_transactions WHERE isDeleted = 0 AND isActive = 1 ORDER BY nextExecutionDateMillis ASC")
  fun getActiveRecurring(): Flow<List<RecurringTransactionEntity>>

  @Query("SELECT * FROM recurring_transactions WHERE isDeleted = 0 ORDER BY isActive DESC, title ASC")
  fun getAllRecurring(): Flow<List<RecurringTransactionEntity>>

  @Query("SELECT * FROM recurring_transactions WHERE id = :id")
  suspend fun getRecurringById(id: Long): RecurringTransactionEntity?

  @Query("SELECT * FROM recurring_transactions WHERE syncId = :syncId LIMIT 1")
  suspend fun getRecurringBySyncId(syncId: String): RecurringTransactionEntity?

  @Query("SELECT * FROM recurring_transactions")
  suspend fun getAllRecurringDirect(): List<RecurringTransactionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecurring(recurring: RecurringTransactionEntity): Long

  @Update
  suspend fun updateRecurring(recurring: RecurringTransactionEntity)

  @Query("UPDATE recurring_transactions SET isDeleted = 1, lastModifiedMillis = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun markRecurringDeleted(id: Long, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  @Query("DELETE FROM recurring_transactions WHERE id = :id")
  suspend fun deleteRecurringById(id: Long)

  // Zakat
  @Query("SELECT * FROM zakat_calculations WHERE isDeleted = 0 ORDER BY dateMillis DESC")
  fun getAllZakatCalculations(): Flow<List<ZakatCalculationEntity>>

  @Query("SELECT * FROM zakat_calculations WHERE id = :id")
  suspend fun getZakatCalculationById(id: Long): ZakatCalculationEntity?

  @Query("SELECT * FROM zakat_calculations WHERE syncId = :syncId LIMIT 1")
  suspend fun getZakatCalculationBySyncId(syncId: String): ZakatCalculationEntity?

  @Query("SELECT * FROM zakat_calculations")
  suspend fun getAllZakatCalculationsDirect(): List<ZakatCalculationEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertZakatCalculation(calc: ZakatCalculationEntity): Long

  @Query("UPDATE zakat_calculations SET isDeleted = 1, lastModifiedMillis = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun markZakatDeleted(id: Long, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  @Query("DELETE FROM zakat_calculations WHERE id = :id")
  suspend fun deleteZakatCalculationById(id: Long)

  // Assets & Liabilities
  @Query("SELECT * FROM assets_liabilities WHERE isDeleted = 0 ORDER BY isAsset DESC, title ASC")
  fun getAllAssetsLiabilities(): Flow<List<AssetLiabilityEntity>>

  @Query("SELECT * FROM assets_liabilities WHERE id = :id")
  suspend fun getAssetLiabilityById(id: Long): AssetLiabilityEntity?

  @Query("SELECT * FROM assets_liabilities WHERE syncId = :syncId LIMIT 1")
  suspend fun getAssetLiabilityBySyncId(syncId: String): AssetLiabilityEntity?

  @Query("SELECT * FROM assets_liabilities")
  suspend fun getAllAssetsLiabilitiesDirect(): List<AssetLiabilityEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAssetLiability(entity: AssetLiabilityEntity): Long

  @Update
  suspend fun updateAssetLiability(entity: AssetLiabilityEntity)

  @Query("UPDATE assets_liabilities SET isDeleted = 1, lastModifiedMillis = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun markAssetLiabilityDeleted(id: Long, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  @Query("DELETE FROM assets_liabilities WHERE id = :id")
  suspend fun deleteAssetLiabilityById(id: Long)

  // Attachments
  @Query("SELECT * FROM attachments WHERE isDeleted = 0 AND recordId = :recordId ORDER BY createdAt ASC")
  fun getAttachmentsForRecord(recordId: String): Flow<List<AttachmentEntity>>

  @Query("SELECT * FROM attachments WHERE isDeleted = 0")
  fun getAllAttachments(): Flow<List<AttachmentEntity>>

  @Query("SELECT * FROM attachments WHERE id = :id")
  suspend fun getAttachmentById(id: Long): AttachmentEntity?

  @Query("SELECT * FROM attachments WHERE syncId = :syncId LIMIT 1")
  suspend fun getAttachmentBySyncId(syncId: String): AttachmentEntity?

  @Query("SELECT * FROM attachments")
  suspend fun getAllAttachmentsDirect(): List<AttachmentEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAttachment(attachment: AttachmentEntity): Long

  @Update
  suspend fun updateAttachment(attachment: AttachmentEntity)

  @Query("UPDATE attachments SET isDeleted = 1, updatedAt = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun markAttachmentDeleted(id: Long, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  @Query("DELETE FROM attachments WHERE id = :id")
  suspend fun deleteAttachmentById(id: Long)

  // Sync Queue
  @Query("SELECT * FROM sync_queue ORDER BY timestamp ASC")
  fun getSyncQueue(): Flow<List<SyncQueueEntity>>

  @Query("SELECT * FROM sync_queue ORDER BY timestamp ASC")
  suspend fun getSyncQueueDirect(): List<SyncQueueEntity>

  @Query("SELECT COUNT(*) FROM sync_queue")
  fun getPendingSyncCountFlow(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun enqueueSync(item: SyncQueueEntity): Long

  @Query("DELETE FROM sync_queue WHERE entityType = :entityType AND entitySyncId = :entitySyncId")
  suspend fun removeFromSyncQueue(entityType: String, entitySyncId: String)

  @Query("DELETE FROM sync_queue WHERE id = :id")
  suspend fun deleteSyncQueueItem(id: Long)

  @Query("UPDATE sync_queue SET retryCount = retryCount + 1, lastError = :error WHERE id = :id")
  suspend fun incrementSyncRetry(id: Long, error: String?)

  @Query("DELETE FROM sync_queue")
  suspend fun clearSyncQueue()

  // Record Sheets
  @Query("SELECT * FROM record_sheets WHERE isDeleted = 0 ORDER BY isArchived ASC, createdAt DESC")
  fun getAllSheets(): Flow<List<RecordSheetEntity>>

  @Query("SELECT * FROM record_sheets WHERE isDeleted = 0 AND isArchived = 0 ORDER BY createdAt DESC")
  fun getActiveSheets(): Flow<List<RecordSheetEntity>>

  @Query("SELECT * FROM record_sheets WHERE id = :id")
  suspend fun getSheetById(id: String): RecordSheetEntity?

  @Query("SELECT * FROM record_sheets WHERE id = :id")
  fun getSheetByIdFlow(id: String): Flow<RecordSheetEntity?>

  @Query("SELECT * FROM record_sheets")
  suspend fun getAllSheetsDirect(): List<RecordSheetEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSheet(sheet: RecordSheetEntity)

  @Update
  suspend fun updateSheet(sheet: RecordSheetEntity)

  @Query("UPDATE record_sheets SET isArchived = :isArchived, updatedAt = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun updateSheetArchived(id: String, isArchived: Boolean, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.PENDING_SYNC)

  @Query("UPDATE record_sheets SET isDeleted = 1, updatedAt = :now, syncStatus = :syncStatus WHERE id = :id")
  suspend fun markSheetDeleted(id: String, now: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.DELETED_PENDING_SYNC)

  @Query("DELETE FROM record_sheets WHERE id = :id")
  suspend fun deleteSheetById(id: String)

  // Full Purge (For Account Deletion / Data Reset)
  @Transaction
  @Query("DELETE FROM record_sheets")
  suspend fun clearAllSheets()

  @Transaction
  @Query("DELETE FROM accounts")
  suspend fun clearAllAccounts()

  @Transaction
  @Query("DELETE FROM transactions")
  suspend fun clearAllTransactions()

  @Transaction
  @Query("DELETE FROM people")
  suspend fun clearAllPeople()

  @Transaction
  @Query("DELETE FROM loans")
  suspend fun clearAllLoans()

  @Transaction
  @Query("DELETE FROM budgets")
  suspend fun clearAllBudgets()

  @Transaction
  @Query("DELETE FROM savings_goals")
  suspend fun clearAllSavingsGoals()

  @Transaction
  @Query("DELETE FROM recurring_transactions")
  suspend fun clearAllRecurring()

  @Transaction
  @Query("DELETE FROM zakat_calculations")
  suspend fun clearAllZakatCalculations()

  @Transaction
  @Query("DELETE FROM assets_liabilities")
  suspend fun clearAllAssetsLiabilities()

  @Transaction
  @Query("DELETE FROM attachments")
  suspend fun clearAllAttachments()

  @Transaction
  suspend fun clearCompleteLocalDatabase() {
    clearAllSheets()
    clearAllTransactions()
    clearAllAccounts()
    clearAllPeople()
    clearAllLoans()
    clearAllBudgets()
    clearAllSavingsGoals()
    clearAllRecurring()
    clearAllZakatCalculations()
    clearAllAssetsLiabilities()
    clearAllAttachments()
    clearSyncQueue()
  }
}
