package com.example.data.repository

import com.example.data.local.dao.HisabKitabDao
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.AssetLiabilityEntity
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.RecordSheetEntity
import com.example.data.local.entity.RecurringTransactionEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.ZakatCalculationEntity
import com.example.domain.model.LoanStatus
import com.example.domain.model.SyncAction
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import com.example.service.sync.SyncManager
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class HisabKitabRepository(
  private val dao: HisabKitabDao,
  var syncManager: SyncManager? = null
) {

  // Accounts
  val allAccounts: Flow<List<AccountEntity>> = dao.getAllAccounts()
  val activeAccounts: Flow<List<AccountEntity>> = dao.getActiveAccounts()

  suspend fun insertAccount(account: AccountEntity): Long {
    val syncId = if (account.syncId.isBlank()) UUID.randomUUID().toString() else account.syncId
    val accWithBal = account.copy(
      syncId = syncId,
      currentBalancePaisa = account.openingBalancePaisa,
      syncStatus = SyncStatus.PENDING_SYNC,
      lastModifiedMillis = System.currentTimeMillis()
    )
    val id = dao.insertAccount(accWithBal)
    syncManager?.enqueueItem("ACCOUNT", syncId, SyncAction.CREATE)
    return id
  }

  suspend fun updateAccount(account: AccountEntity) {
    val updated = account.copy(
      syncStatus = SyncStatus.PENDING_SYNC,
      lastModifiedMillis = System.currentTimeMillis()
    )
    dao.updateAccount(updated)
    syncManager?.enqueueItem("ACCOUNT", account.syncId, SyncAction.UPDATE)
  }

  suspend fun deleteAccount(id: Long) {
    val acc = dao.getAccountById(id) ?: return
    dao.markAccountDeleted(id)
    syncManager?.enqueueItem("ACCOUNT", acc.syncId, SyncAction.DELETE)
  }

  // Transactions & Double-Entry Ledger Logic
  val allTransactions: Flow<List<TransactionEntity>> = dao.getAllTransactions()

  fun getTransactionsByDateRange(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>> {
    return dao.getTransactionsByDateRange(startMillis, endMillis)
  }

  fun getTransactionsForAccount(accountId: Long): Flow<List<TransactionEntity>> {
    return dao.getTransactionsForAccount(accountId)
  }

  /**
   * Applies double-entry consistency for all financial activities
   */
  suspend fun recordTransaction(transaction: TransactionEntity) {
    val txId = if (transaction.id.isBlank()) UUID.randomUUID().toString() else transaction.id
    val tx = transaction.copy(
      id = txId,
      syncStatus = SyncStatus.PENDING_SYNC,
      updatedAt = System.currentTimeMillis()
    )

    when (tx.type) {
      TransactionType.INCOME -> {
        tx.destinationAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) {
            dao.updateAccountBalance(accId, acc.currentBalancePaisa + tx.amountPaisa)
          }
        }
      }

      TransactionType.EXPENSE -> {
        tx.sourceAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) {
            dao.updateAccountBalance(accId, acc.currentBalancePaisa - tx.amountPaisa)
          }
        }
      }

      TransactionType.TRANSFER -> {
        // Double-entry transfer between user's own accounts
        tx.sourceAccountId?.let { srcId ->
          val srcAcc = dao.getAccountById(srcId)
          if (srcAcc != null) {
            dao.updateAccountBalance(srcId, srcAcc.currentBalancePaisa - tx.amountPaisa)
          }
        }
        tx.destinationAccountId?.let { dstId ->
          val dstAcc = dao.getAccountById(dstId)
          if (dstAcc != null) {
            dao.updateAccountBalance(dstId, dstAcc.currentBalancePaisa + tx.amountPaisa)
          }
        }
      }

      TransactionType.LOAN_GIVEN -> {
        // Cash reduces, Person's receivable increases
        tx.sourceAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) {
            dao.updateAccountBalance(accId, acc.currentBalancePaisa - tx.amountPaisa)
          }
        }
        tx.personId?.let { pId ->
          val person = dao.getPersonById(pId)
          if (person != null) {
            dao.updatePersonBalances(
              pId,
              person.receivablePaisa + tx.amountPaisa,
              person.payablePaisa
            )
          }
        }
      }

      TransactionType.LOAN_RECEIVED -> {
        // Cash increases, Person's payable increases
        tx.destinationAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) {
            dao.updateAccountBalance(accId, acc.currentBalancePaisa + tx.amountPaisa)
          }
        }
        tx.personId?.let { pId ->
          val person = dao.getPersonById(pId)
          if (person != null) {
            dao.updatePersonBalances(
              pId,
              person.receivablePaisa,
              person.payablePaisa + tx.amountPaisa
            )
          }
        }
      }

      TransactionType.LOAN_REPAYMENT_RECEIVED -> {
        // Cash increases, Person's receivable reduces, loan balance reduces
        tx.destinationAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) {
            dao.updateAccountBalance(accId, acc.currentBalancePaisa + tx.amountPaisa)
          }
        }
        tx.personId?.let { pId ->
          val person = dao.getPersonById(pId)
          if (person != null) {
            val newReceivable = (person.receivablePaisa - tx.amountPaisa).coerceAtLeast(0L)
            dao.updatePersonBalances(pId, newReceivable, person.payablePaisa)
          }
        }
        tx.loanId?.let { lId ->
          val loan = dao.getLoanById(lId)
          if (loan != null) {
            val newRem = (loan.remainingPaisa - tx.amountPaisa).coerceAtLeast(0L)
            val newStatus = if (newRem == 0L) LoanStatus.REPAID.name else loan.status.name
            dao.updateLoanStatus(lId, newRem, newStatus)
          }
        }
      }

      TransactionType.LOAN_REPAYMENT_PAID -> {
        // Cash reduces, Person's payable reduces, loan balance reduces
        tx.sourceAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) {
            dao.updateAccountBalance(accId, acc.currentBalancePaisa - tx.amountPaisa)
          }
        }
        tx.personId?.let { pId ->
          val person = dao.getPersonById(pId)
          if (person != null) {
            val newPayable = (person.payablePaisa - tx.amountPaisa).coerceAtLeast(0L)
            dao.updatePersonBalances(pId, person.receivablePaisa, newPayable)
          }
        }
        tx.loanId?.let { lId ->
          val loan = dao.getLoanById(lId)
          if (loan != null) {
            val newRem = (loan.remainingPaisa - tx.amountPaisa).coerceAtLeast(0L)
            val newStatus = if (newRem == 0L) LoanStatus.REPAID.name else loan.status.name
            dao.updateLoanStatus(lId, newRem, newStatus)
          }
        }
      }

      TransactionType.ASSET_PURCHASE -> {
        // Cash reduces
        tx.sourceAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) {
            dao.updateAccountBalance(accId, acc.currentBalancePaisa - tx.amountPaisa)
          }
        }
      }

      TransactionType.ASSET_SALE -> {
        // Cash increases
        tx.destinationAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) {
            dao.updateAccountBalance(accId, acc.currentBalancePaisa + tx.amountPaisa)
          }
        }
      }

      TransactionType.LIABILITY_PAYMENT -> {
        // Cash reduces
        tx.sourceAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) {
            dao.updateAccountBalance(accId, acc.currentBalancePaisa - tx.amountPaisa)
          }
        }
      }

      TransactionType.ADJUSTMENT -> {
        // Balance adjustment
        tx.destinationAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) {
            dao.updateAccountBalance(accId, acc.currentBalancePaisa + tx.amountPaisa)
          }
        }
      }
    }

    dao.insertTransaction(tx)
    syncManager?.enqueueItem("TRANSACTION", tx.id, SyncAction.CREATE)
  }

  suspend fun deleteTransaction(txId: String) {
    val tx = dao.getTransactionById(txId) ?: return

    // Reverse ledger balances
    when (tx.type) {
      TransactionType.INCOME -> {
        tx.destinationAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) dao.updateAccountBalance(accId, acc.currentBalancePaisa - tx.amountPaisa)
        }
      }
      TransactionType.EXPENSE -> {
        tx.sourceAccountId?.let { accId ->
          val acc = dao.getAccountById(accId)
          if (acc != null) dao.updateAccountBalance(accId, acc.currentBalancePaisa + tx.amountPaisa)
        }
      }
      TransactionType.TRANSFER -> {
        tx.sourceAccountId?.let { srcId ->
          val srcAcc = dao.getAccountById(srcId)
          if (srcAcc != null) dao.updateAccountBalance(srcId, srcAcc.currentBalancePaisa + tx.amountPaisa)
        }
        tx.destinationAccountId?.let { dstId ->
          val dstAcc = dao.getAccountById(dstId)
          if (dstAcc != null) dao.updateAccountBalance(dstId, dstAcc.currentBalancePaisa - tx.amountPaisa)
        }
      }
      else -> { /* Other ledger reversal */ }
    }

    dao.markTransactionDeleted(txId)
    syncManager?.enqueueItem("TRANSACTION", txId, SyncAction.DELETE)
  }

  suspend fun updateTransaction(updatedTx: TransactionEntity) {
    val oldTx = dao.getTransactionById(updatedTx.id)
    if (oldTx != null) {
      // If amount, account, or type changed, reverse old and apply new to maintain ledger consistency
      val balanceImpactChanged = oldTx.amountPaisa != updatedTx.amountPaisa ||
        oldTx.sourceAccountId != updatedTx.sourceAccountId ||
        oldTx.destinationAccountId != updatedTx.destinationAccountId ||
        oldTx.type != updatedTx.type

      if (balanceImpactChanged) {
        // 1. Reverse old
        when (oldTx.type) {
          TransactionType.INCOME -> {
            oldTx.destinationAccountId?.let { accId ->
              val acc = dao.getAccountById(accId)
              if (acc != null) dao.updateAccountBalance(accId, acc.currentBalancePaisa - oldTx.amountPaisa)
            }
          }
          TransactionType.EXPENSE -> {
            oldTx.sourceAccountId?.let { accId ->
              val acc = dao.getAccountById(accId)
              if (acc != null) dao.updateAccountBalance(accId, acc.currentBalancePaisa + oldTx.amountPaisa)
            }
          }
          TransactionType.TRANSFER -> {
            oldTx.sourceAccountId?.let { srcId ->
              val srcAcc = dao.getAccountById(srcId)
              if (srcAcc != null) dao.updateAccountBalance(srcId, srcAcc.currentBalancePaisa + oldTx.amountPaisa)
            }
            oldTx.destinationAccountId?.let { dstId ->
              val dstAcc = dao.getAccountById(dstId)
              if (dstAcc != null) dao.updateAccountBalance(dstId, dstAcc.currentBalancePaisa - oldTx.amountPaisa)
            }
          }
          else -> { /* other types */ }
        }

        // 2. Apply new
        when (updatedTx.type) {
          TransactionType.INCOME -> {
            updatedTx.destinationAccountId?.let { accId ->
              val acc = dao.getAccountById(accId)
              if (acc != null) dao.updateAccountBalance(accId, acc.currentBalancePaisa + updatedTx.amountPaisa)
            }
          }
          TransactionType.EXPENSE -> {
            updatedTx.sourceAccountId?.let { accId ->
              val acc = dao.getAccountById(accId)
              if (acc != null) dao.updateAccountBalance(accId, acc.currentBalancePaisa - updatedTx.amountPaisa)
            }
          }
          TransactionType.TRANSFER -> {
            updatedTx.sourceAccountId?.let { srcId ->
              val srcAcc = dao.getAccountById(srcId)
              if (srcAcc != null) dao.updateAccountBalance(srcId, srcAcc.currentBalancePaisa - updatedTx.amountPaisa)
            }
            updatedTx.destinationAccountId?.let { dstId ->
              val dstAcc = dao.getAccountById(dstId)
              if (dstAcc != null) dao.updateAccountBalance(dstId, dstAcc.currentBalancePaisa + updatedTx.amountPaisa)
            }
          }
          else -> { /* other types */ }
        }
      }
    }

    val finalTx = updatedTx.copy(
      updatedAt = System.currentTimeMillis(),
      syncStatus = SyncStatus.PENDING_SYNC
    )
    dao.updateTransaction(finalTx)
    syncManager?.enqueueItem("TRANSACTION", finalTx.id, SyncAction.UPDATE)
  }

  // Record Sheets
  val allSheets: Flow<List<RecordSheetEntity>> = dao.getActiveSheets()
  val allSheetsWithArchived: Flow<List<RecordSheetEntity>> = dao.getAllSheets()

  suspend fun getSheetById(id: String): RecordSheetEntity? = dao.getSheetById(id)

  fun getSheetByIdFlow(id: String): Flow<RecordSheetEntity?> = dao.getSheetByIdFlow(id)

  suspend fun insertSheet(sheet: RecordSheetEntity): String {
    val id = if (sheet.id.isBlank()) UUID.randomUUID().toString() else sheet.id
    val entity = sheet.copy(id = id, updatedAt = System.currentTimeMillis(), syncStatus = SyncStatus.PENDING_SYNC)
    dao.insertSheet(entity)
    syncManager?.enqueueItem("RECORD_SHEET", id, SyncAction.CREATE)
    return id
  }

  suspend fun updateSheet(sheet: RecordSheetEntity) {
    val entity = sheet.copy(updatedAt = System.currentTimeMillis(), syncStatus = SyncStatus.PENDING_SYNC)
    dao.updateSheet(entity)
    syncManager?.enqueueItem("RECORD_SHEET", sheet.id, SyncAction.UPDATE)
  }

  suspend fun archiveSheet(id: String, isArchived: Boolean) {
    dao.updateSheetArchived(id, isArchived)
    syncManager?.enqueueItem("RECORD_SHEET", id, SyncAction.UPDATE)
  }

  suspend fun deleteSheet(sheetId: String, deleteRecords: Boolean, reassignToSheetId: String? = null) {
    if (deleteRecords) {
      dao.markTransactionsForSheetDeleted(sheetId)
    } else if (reassignToSheetId != null && reassignToSheetId.isNotBlank()) {
      dao.reassignSheetTransactions(fromSheetId = sheetId, toSheetId = reassignToSheetId)
    } else {
      dao.clearSheetFromTransactions(sheetId)
    }
    dao.markSheetDeleted(sheetId)
    syncManager?.enqueueItem("RECORD_SHEET", sheetId, SyncAction.DELETE)
  }

  fun getTransactionsForSheet(sheetId: String): Flow<List<TransactionEntity>> {
    return dao.getTransactionsForSheet(sheetId)
  }

  // Ledgers (People)
  val allPeople: Flow<List<PersonEntity>> = dao.getAllPeople()
  suspend fun insertPerson(person: PersonEntity): Long {
    val syncId = if (person.syncId.isBlank()) UUID.randomUUID().toString() else person.syncId
    val p = person.copy(syncId = syncId, syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    val id = dao.insertPerson(p)
    syncManager?.enqueueItem("PERSON", syncId, SyncAction.CREATE)
    return id
  }
  suspend fun updatePerson(person: PersonEntity) {
    val p = person.copy(syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    dao.updatePerson(p)
    syncManager?.enqueueItem("PERSON", person.syncId, SyncAction.UPDATE)
  }
  suspend fun deletePerson(id: Long) {
    val p = dao.getPersonById(id) ?: return
    dao.markPersonDeleted(id)
    syncManager?.enqueueItem("PERSON", p.syncId, SyncAction.DELETE)
  }

  // Loans
  val allLoans: Flow<List<LoanEntity>> = dao.getAllLoans()
  suspend fun insertLoan(loan: LoanEntity): Long {
    val syncId = if (loan.syncId.isBlank()) UUID.randomUUID().toString() else loan.syncId
    val l = loan.copy(syncId = syncId, syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    val id = dao.insertLoan(l)
    syncManager?.enqueueItem("LOAN", syncId, SyncAction.CREATE)
    return id
  }
  suspend fun updateLoan(loan: LoanEntity) {
    val l = loan.copy(syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    dao.updateLoan(l)
    syncManager?.enqueueItem("LOAN", loan.syncId, SyncAction.UPDATE)
  }
  suspend fun deleteLoan(id: Long) {
    val l = dao.getLoanById(id) ?: return
    dao.markLoanDeleted(id)
    syncManager?.enqueueItem("LOAN", l.syncId, SyncAction.DELETE)
  }

  // Budgets
  val allBudgets: Flow<List<BudgetEntity>> = dao.getAllBudgets()
  fun getBudgetsForMonth(monthYear: String): Flow<List<BudgetEntity>> = dao.getBudgetsForMonth(monthYear)
  suspend fun insertBudget(budget: BudgetEntity): Long {
    val syncId = if (budget.syncId.isBlank()) UUID.randomUUID().toString() else budget.syncId
    val b = budget.copy(syncId = syncId, syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    val id = dao.insertBudget(b)
    syncManager?.enqueueItem("BUDGET", syncId, SyncAction.CREATE)
    return id
  }
  suspend fun updateBudget(budget: BudgetEntity) {
    val b = budget.copy(syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    dao.updateBudget(b)
    syncManager?.enqueueItem("BUDGET", budget.syncId, SyncAction.UPDATE)
  }
  suspend fun deleteBudget(id: Long) {
    val b = dao.getBudgetById(id) ?: return
    dao.markBudgetDeleted(id)
    syncManager?.enqueueItem("BUDGET", b.syncId, SyncAction.DELETE)
  }

  // Savings
  val allSavingsGoals: Flow<List<SavingsGoalEntity>> = dao.getAllSavingsGoals()
  suspend fun insertSavingsGoal(goal: SavingsGoalEntity): Long {
    val syncId = if (goal.syncId.isBlank()) UUID.randomUUID().toString() else goal.syncId
    val g = goal.copy(syncId = syncId, syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    val id = dao.insertSavingsGoal(g)
    syncManager?.enqueueItem("SAVINGS_GOAL", syncId, SyncAction.CREATE)
    return id
  }
  suspend fun updateSavingsGoal(goal: SavingsGoalEntity) {
    val g = goal.copy(syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    dao.updateSavingsGoal(g)
    syncManager?.enqueueItem("SAVINGS_GOAL", goal.syncId, SyncAction.UPDATE)
  }
  suspend fun deleteSavingsGoal(id: Long) {
    val g = dao.getSavingsGoalById(id) ?: return
    dao.markSavingsGoalDeleted(id)
    syncManager?.enqueueItem("SAVINGS_GOAL", g.syncId, SyncAction.DELETE)
  }

  // Recurring
  val allRecurring: Flow<List<RecurringTransactionEntity>> = dao.getAllRecurring()
  suspend fun insertRecurring(rec: RecurringTransactionEntity): Long {
    val syncId = if (rec.syncId.isBlank()) UUID.randomUUID().toString() else rec.syncId
    val r = rec.copy(syncId = syncId, syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    val id = dao.insertRecurring(r)
    syncManager?.enqueueItem("RECURRING", syncId, SyncAction.CREATE)
    return id
  }
  suspend fun updateRecurring(rec: RecurringTransactionEntity) {
    val r = rec.copy(syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    dao.updateRecurring(r)
    syncManager?.enqueueItem("RECURRING", rec.syncId, SyncAction.UPDATE)
  }
  suspend fun deleteRecurring(id: Long) {
    val r = dao.getRecurringById(id) ?: return
    dao.markRecurringDeleted(id)
    syncManager?.enqueueItem("RECURRING", r.syncId, SyncAction.DELETE)
  }

  // Zakat
  val allZakatCalculations: Flow<List<ZakatCalculationEntity>> = dao.getAllZakatCalculations()
  suspend fun insertZakatCalculation(calc: ZakatCalculationEntity): Long {
    val syncId = if (calc.syncId.isBlank()) UUID.randomUUID().toString() else calc.syncId
    val z = calc.copy(syncId = syncId, syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    val id = dao.insertZakatCalculation(z)
    syncManager?.enqueueItem("ZAKAT", syncId, SyncAction.CREATE)
    return id
  }
  suspend fun deleteZakatCalculation(id: Long) {
    val z = dao.getZakatCalculationById(id) ?: return
    dao.markZakatDeleted(id)
    syncManager?.enqueueItem("ZAKAT", z.syncId, SyncAction.DELETE)
  }

  // Assets / Liabilities
  val allAssetsLiabilities: Flow<List<AssetLiabilityEntity>> = dao.getAllAssetsLiabilities()
  suspend fun insertAssetLiability(entity: AssetLiabilityEntity): Long {
    val syncId = if (entity.syncId.isBlank()) UUID.randomUUID().toString() else entity.syncId
    val a = entity.copy(syncId = syncId, syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    val id = dao.insertAssetLiability(a)
    syncManager?.enqueueItem("ASSET_LIABILITY", syncId, SyncAction.CREATE)
    return id
  }
  suspend fun updateAssetLiability(entity: AssetLiabilityEntity) {
    val a = entity.copy(syncStatus = SyncStatus.PENDING_SYNC, lastModifiedMillis = System.currentTimeMillis())
    dao.updateAssetLiability(a)
    syncManager?.enqueueItem("ASSET_LIABILITY", entity.syncId, SyncAction.UPDATE)
  }
  suspend fun deleteAssetLiability(id: Long) {
    val a = dao.getAssetLiabilityById(id) ?: return
    dao.markAssetLiabilityDeleted(id)
    syncManager?.enqueueItem("ASSET_LIABILITY", a.syncId, SyncAction.DELETE)
  }

  // Attachments
  fun getAttachmentsForRecord(recordId: String): Flow<List<AttachmentEntity>> =
    dao.getAttachmentsForRecord(recordId)

  suspend fun insertAttachment(
    recordId: String,
    recordType: String = "TRANSACTION",
    fileName: String,
    fileType: String,
    fileSize: Long,
    localPath: String
  ): Long {
    val syncId = UUID.randomUUID().toString()
    val attachment = AttachmentEntity(
      syncId = syncId,
      recordId = recordId,
      recordType = recordType,
      fileName = fileName,
      fileType = fileType,
      fileSize = fileSize,
      localPath = localPath,
      syncStatus = SyncStatus.PENDING_SYNC
    )
    val id = dao.insertAttachment(attachment)
    syncManager?.enqueueItem("ATTACHMENT", syncId, SyncAction.CREATE)
    return id
  }

  suspend fun deleteAttachment(id: Long) {
    val att = dao.getAttachmentById(id) ?: return
    dao.markAttachmentDeleted(id)
    syncManager?.enqueueItem("ATTACHMENT", att.syncId, SyncAction.DELETE)
  }
}
