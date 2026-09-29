package com.example.data.remote

import android.util.Log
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
import com.example.domain.model.AccountType
import com.example.domain.model.LoanStatus
import com.example.domain.model.LoanType
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class FirestoreDataSource(private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()) {

  private val TAG = "FirestoreDataSource"

  private fun userDoc(userId: String) = firestore.collection("users").document(userId)

  // Accounts
  suspend fun uploadAccount(userId: String, account: AccountEntity) {
    val data = hashMapOf(
      "syncId" to account.syncId,
      "name" to account.name,
      "type" to account.type.name,
      "openingBalancePaisa" to account.openingBalancePaisa,
      "currentBalancePaisa" to account.currentBalancePaisa,
      "currency" to account.currency,
      "accountNumber" to account.accountNumber,
      "bankName" to account.bankName,
      "colorHex" to account.colorHex,
      "iconName" to account.iconName,
      "notes" to account.notes,
      "isArchived" to account.isArchived,
      "isDeleted" to account.isDeleted,
      "createdAt" to account.createdAt,
      "lastModifiedMillis" to account.lastModifiedMillis
    )
    userDoc(userId).collection("accounts").document(account.syncId)
      .set(data, SetOptions.merge()).await()
  }

  suspend fun deleteAccountRemote(userId: String, syncId: String) {
    userDoc(userId).collection("accounts").document(syncId).delete().await()
  }

  suspend fun fetchRemoteAccounts(userId: String, sinceMillis: Long): List<AccountEntity> {
    val snapshot = userDoc(userId).collection("accounts")
      .whereGreaterThanOrEqualTo("lastModifiedMillis", sinceMillis)
      .get().await()

    return snapshot.documents.mapNotNull { doc ->
      try {
        AccountEntity(
          id = 0,
          syncId = doc.getString("syncId") ?: doc.id,
          name = doc.getString("name") ?: "",
          type = try { AccountType.valueOf(doc.getString("type") ?: "CASH") } catch (e: Exception) { AccountType.CASH },
          openingBalancePaisa = doc.getLong("openingBalancePaisa") ?: 0L,
          currentBalancePaisa = doc.getLong("currentBalancePaisa") ?: 0L,
          currency = doc.getString("currency") ?: "PKR",
          accountNumber = doc.getString("accountNumber") ?: "",
          bankName = doc.getString("bankName") ?: "",
          colorHex = doc.getString("colorHex") ?: "#0D654D",
          iconName = doc.getString("iconName") ?: "account_balance",
          notes = doc.getString("notes") ?: "",
          isArchived = doc.getBoolean("isArchived") ?: false,
          createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
          lastModifiedMillis = doc.getLong("lastModifiedMillis") ?: System.currentTimeMillis(),
          syncStatus = SyncStatus.SYNCED,
          isDeleted = doc.getBoolean("isDeleted") ?: false
        )
      } catch (e: Exception) {
        Log.e(TAG, "Error mapping account doc: ${e.message}")
        null
      }
    }
  }

  // Transactions
  suspend fun uploadTransaction(userId: String, tx: TransactionEntity) {
    val data = hashMapOf(
      "id" to tx.id,
      "type" to tx.type.name,
      "amountPaisa" to tx.amountPaisa,
      "sourceAccountId" to tx.sourceAccountId,
      "destinationAccountId" to tx.destinationAccountId,
      "category" to tx.category,
      "personId" to tx.personId,
      "personName" to tx.personName,
      "loanId" to tx.loanId,
      "dateMillis" to tx.dateMillis,
      "description" to tx.description,
      "notes" to tx.notes,
      "vendorOrSource" to tx.vendorOrSource,
      "tags" to tx.tags,
      "isRecurring" to tx.isRecurring,
      "receiptPath" to tx.receiptPath,
      "createdAt" to tx.createdAt,
      "updatedAt" to tx.updatedAt,
      "isDeleted" to tx.isDeleted,
      "conflictReason" to tx.conflictReason
    )
    userDoc(userId).collection("transactions").document(tx.id)
      .set(data, SetOptions.merge()).await()
  }

  suspend fun deleteTransactionRemote(userId: String, txId: String) {
    userDoc(userId).collection("transactions").document(txId).delete().await()
  }

  suspend fun fetchRemoteTransactions(userId: String, sinceMillis: Long): List<TransactionEntity> {
    val snapshot = userDoc(userId).collection("transactions")
      .whereGreaterThanOrEqualTo("updatedAt", sinceMillis)
      .get().await()

    return snapshot.documents.mapNotNull { doc ->
      try {
        TransactionEntity(
          id = doc.getString("id") ?: doc.id,
          type = try { TransactionType.valueOf(doc.getString("type") ?: "EXPENSE") } catch (e: Exception) { TransactionType.EXPENSE },
          amountPaisa = doc.getLong("amountPaisa") ?: 0L,
          sourceAccountId = doc.getLong("sourceAccountId"),
          destinationAccountId = doc.getLong("destinationAccountId"),
          category = doc.getString("category") ?: "General",
          personId = doc.getLong("personId"),
          personName = doc.getString("personName") ?: "",
          loanId = doc.getLong("loanId"),
          dateMillis = doc.getLong("dateMillis") ?: System.currentTimeMillis(),
          description = doc.getString("description") ?: "",
          notes = doc.getString("notes") ?: "",
          vendorOrSource = doc.getString("vendorOrSource") ?: "",
          tags = doc.getString("tags") ?: "",
          isRecurring = doc.getBoolean("isRecurring") ?: false,
          receiptPath = doc.getString("receiptPath"),
          createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
          updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis(),
          syncStatus = SyncStatus.SYNCED,
          isDeleted = doc.getBoolean("isDeleted") ?: false,
          conflictReason = doc.getString("conflictReason")
        )
      } catch (e: Exception) {
        Log.e(TAG, "Error mapping transaction doc: ${e.message}")
        null
      }
    }
  }

  // People
  suspend fun uploadPerson(userId: String, person: PersonEntity) {
    val data = hashMapOf(
      "syncId" to person.syncId,
      "name" to person.name,
      "phone" to person.phone,
      "email" to person.email,
      "address" to person.address,
      "notes" to person.notes,
      "receivablePaisa" to person.receivablePaisa,
      "payablePaisa" to person.payablePaisa,
      "createdAt" to person.createdAt,
      "lastModifiedMillis" to person.lastModifiedMillis,
      "isDeleted" to person.isDeleted
    )
    userDoc(userId).collection("people").document(person.syncId)
      .set(data, SetOptions.merge()).await()
  }

  suspend fun deletePersonRemote(userId: String, syncId: String) {
    userDoc(userId).collection("people").document(syncId).delete().await()
  }

  suspend fun fetchRemotePeople(userId: String, sinceMillis: Long): List<PersonEntity> {
    val snapshot = userDoc(userId).collection("people")
      .whereGreaterThanOrEqualTo("lastModifiedMillis", sinceMillis)
      .get().await()

    return snapshot.documents.mapNotNull { doc ->
      try {
        PersonEntity(
          id = 0,
          syncId = doc.getString("syncId") ?: doc.id,
          name = doc.getString("name") ?: "",
          phone = doc.getString("phone") ?: "",
          email = doc.getString("email") ?: "",
          address = doc.getString("address") ?: "",
          notes = doc.getString("notes") ?: "",
          receivablePaisa = doc.getLong("receivablePaisa") ?: 0L,
          payablePaisa = doc.getLong("payablePaisa") ?: 0L,
          createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
          lastModifiedMillis = doc.getLong("lastModifiedMillis") ?: System.currentTimeMillis(),
          syncStatus = SyncStatus.SYNCED,
          isDeleted = doc.getBoolean("isDeleted") ?: false
        )
      } catch (e: Exception) {
        null
      }
    }
  }

  // Loans
  suspend fun uploadLoan(userId: String, loan: LoanEntity) {
    val data = hashMapOf(
      "syncId" to loan.syncId,
      "personId" to loan.personId,
      "personName" to loan.personName,
      "type" to loan.type.name,
      "principalPaisa" to loan.principalPaisa,
      "remainingPaisa" to loan.remainingPaisa,
      "interestRatePercent" to loan.interestRatePercent,
      "startDateMillis" to loan.startDateMillis,
      "dueDateMillis" to loan.dueDateMillis,
      "installmentAmountPaisa" to loan.installmentAmountPaisa,
      "installmentFrequency" to loan.installmentFrequency,
      "status" to loan.status.name,
      "linkedAccountId" to loan.linkedAccountId,
      "notes" to loan.notes,
      "createdAt" to loan.createdAt,
      "lastModifiedMillis" to loan.lastModifiedMillis,
      "isDeleted" to loan.isDeleted
    )
    userDoc(userId).collection("loans").document(loan.syncId)
      .set(data, SetOptions.merge()).await()
  }

  suspend fun deleteLoanRemote(userId: String, syncId: String) {
    userDoc(userId).collection("loans").document(syncId).delete().await()
  }

  suspend fun fetchRemoteLoans(userId: String, sinceMillis: Long): List<LoanEntity> {
    val snapshot = userDoc(userId).collection("loans")
      .whereGreaterThanOrEqualTo("lastModifiedMillis", sinceMillis)
      .get().await()

    return snapshot.documents.mapNotNull { doc ->
      try {
        LoanEntity(
          id = 0,
          syncId = doc.getString("syncId") ?: doc.id,
          personId = doc.getLong("personId"),
          personName = doc.getString("personName") ?: "",
          type = try { LoanType.valueOf(doc.getString("type") ?: "GIVEN") } catch (e: Exception) { LoanType.GIVEN },
          principalPaisa = doc.getLong("principalPaisa") ?: 0L,
          remainingPaisa = doc.getLong("remainingPaisa") ?: 0L,
          interestRatePercent = doc.getDouble("interestRatePercent") ?: 0.0,
          startDateMillis = doc.getLong("startDateMillis") ?: System.currentTimeMillis(),
          dueDateMillis = doc.getLong("dueDateMillis") ?: System.currentTimeMillis(),
          installmentAmountPaisa = doc.getLong("installmentAmountPaisa") ?: 0L,
          installmentFrequency = doc.getString("installmentFrequency") ?: "Monthly",
          status = try { LoanStatus.valueOf(doc.getString("status") ?: "ACTIVE") } catch (e: Exception) { LoanStatus.ACTIVE },
          linkedAccountId = doc.getLong("linkedAccountId"),
          notes = doc.getString("notes") ?: "",
          createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
          lastModifiedMillis = doc.getLong("lastModifiedMillis") ?: System.currentTimeMillis(),
          syncStatus = SyncStatus.SYNCED,
          isDeleted = doc.getBoolean("isDeleted") ?: false
        )
      } catch (e: Exception) {
        null
      }
    }
  }

  // Budgets
  suspend fun uploadBudget(userId: String, budget: BudgetEntity) {
    val data = hashMapOf(
      "syncId" to budget.syncId,
      "name" to budget.name,
      "category" to budget.category,
      "amountPaisa" to budget.amountPaisa,
      "monthYear" to budget.monthYear,
      "alertThresholdPercent" to budget.alertThresholdPercent,
      "notes" to budget.notes,
      "lastModifiedMillis" to budget.lastModifiedMillis,
      "isDeleted" to budget.isDeleted
    )
    userDoc(userId).collection("budgets").document(budget.syncId)
      .set(data, SetOptions.merge()).await()
  }

  suspend fun deleteBudgetRemote(userId: String, syncId: String) {
    userDoc(userId).collection("budgets").document(syncId).delete().await()
  }

  suspend fun fetchRemoteBudgets(userId: String, sinceMillis: Long): List<BudgetEntity> {
    val snapshot = userDoc(userId).collection("budgets")
      .whereGreaterThanOrEqualTo("lastModifiedMillis", sinceMillis)
      .get().await()

    return snapshot.documents.mapNotNull { doc ->
      try {
        BudgetEntity(
          id = 0,
          syncId = doc.getString("syncId") ?: doc.id,
          name = doc.getString("name") ?: "",
          category = doc.getString("category") ?: "",
          amountPaisa = doc.getLong("amountPaisa") ?: 0L,
          monthYear = doc.getString("monthYear") ?: "",
          alertThresholdPercent = (doc.getLong("alertThresholdPercent") ?: 80L).toInt(),
          notes = doc.getString("notes") ?: "",
          lastModifiedMillis = doc.getLong("lastModifiedMillis") ?: System.currentTimeMillis(),
          syncStatus = SyncStatus.SYNCED,
          isDeleted = doc.getBoolean("isDeleted") ?: false
        )
      } catch (e: Exception) {
        null
      }
    }
  }

  // Savings Goals
  suspend fun uploadSavingsGoal(userId: String, goal: SavingsGoalEntity) {
    val data = hashMapOf(
      "syncId" to goal.syncId,
      "title" to goal.title,
      "targetAmountPaisa" to goal.targetAmountPaisa,
      "currentSavedPaisa" to goal.currentSavedPaisa,
      "targetDateMillis" to goal.targetDateMillis,
      "linkedAccountId" to goal.linkedAccountId,
      "category" to goal.category,
      "isCompleted" to goal.isCompleted,
      "lastModifiedMillis" to goal.lastModifiedMillis,
      "isDeleted" to goal.isDeleted
    )
    userDoc(userId).collection("savingsGoals").document(goal.syncId)
      .set(data, SetOptions.merge()).await()
  }

  suspend fun deleteSavingsGoalRemote(userId: String, syncId: String) {
    userDoc(userId).collection("savingsGoals").document(syncId).delete().await()
  }

  suspend fun fetchRemoteSavingsGoals(userId: String, sinceMillis: Long): List<SavingsGoalEntity> {
    val snapshot = userDoc(userId).collection("savingsGoals")
      .whereGreaterThanOrEqualTo("lastModifiedMillis", sinceMillis)
      .get().await()

    return snapshot.documents.mapNotNull { doc ->
      try {
        SavingsGoalEntity(
          id = 0,
          syncId = doc.getString("syncId") ?: doc.id,
          title = doc.getString("title") ?: "",
          targetAmountPaisa = doc.getLong("targetAmountPaisa") ?: 0L,
          currentSavedPaisa = doc.getLong("currentSavedPaisa") ?: 0L,
          targetDateMillis = doc.getLong("targetDateMillis") ?: System.currentTimeMillis(),
          linkedAccountId = doc.getLong("linkedAccountId"),
          category = doc.getString("category") ?: "General",
          isCompleted = doc.getBoolean("isCompleted") ?: false,
          lastModifiedMillis = doc.getLong("lastModifiedMillis") ?: System.currentTimeMillis(),
          syncStatus = SyncStatus.SYNCED,
          isDeleted = doc.getBoolean("isDeleted") ?: false
        )
      } catch (e: Exception) {
        null
      }
    }
  }

  // Recurring
  suspend fun uploadRecurring(userId: String, rec: RecurringTransactionEntity) {
    val data = hashMapOf(
      "syncId" to rec.syncId,
      "title" to rec.title,
      "amountPaisa" to rec.amountPaisa,
      "type" to rec.type.name,
      "frequency" to rec.frequency,
      "category" to rec.category,
      "sourceAccountId" to rec.sourceAccountId,
      "destinationAccountId" to rec.destinationAccountId,
      "nextExecutionDateMillis" to rec.nextExecutionDateMillis,
      "lastExecutionDateMillis" to rec.lastExecutionDateMillis,
      "isActive" to rec.isActive,
      "lastModifiedMillis" to rec.lastModifiedMillis,
      "isDeleted" to rec.isDeleted
    )
    userDoc(userId).collection("recurringTransactions").document(rec.syncId)
      .set(data, SetOptions.merge()).await()
  }

  suspend fun deleteRecurringRemote(userId: String, syncId: String) {
    userDoc(userId).collection("recurringTransactions").document(syncId).delete().await()
  }

  suspend fun fetchRemoteRecurring(userId: String, sinceMillis: Long): List<RecurringTransactionEntity> {
    val snapshot = userDoc(userId).collection("recurringTransactions")
      .whereGreaterThanOrEqualTo("lastModifiedMillis", sinceMillis)
      .get().await()

    return snapshot.documents.mapNotNull { doc ->
      try {
        RecurringTransactionEntity(
          id = 0,
          syncId = doc.getString("syncId") ?: doc.id,
          title = doc.getString("title") ?: "",
          amountPaisa = doc.getLong("amountPaisa") ?: 0L,
          type = try { TransactionType.valueOf(doc.getString("type") ?: "EXPENSE") } catch (e: Exception) { TransactionType.EXPENSE },
          frequency = doc.getString("frequency") ?: "MONTHLY",
          category = doc.getString("category") ?: "",
          sourceAccountId = doc.getLong("sourceAccountId"),
          destinationAccountId = doc.getLong("destinationAccountId"),
          nextExecutionDateMillis = doc.getLong("nextExecutionDateMillis") ?: System.currentTimeMillis(),
          lastExecutionDateMillis = doc.getLong("lastExecutionDateMillis"),
          isActive = doc.getBoolean("isActive") ?: true,
          lastModifiedMillis = doc.getLong("lastModifiedMillis") ?: System.currentTimeMillis(),
          syncStatus = SyncStatus.SYNCED,
          isDeleted = doc.getBoolean("isDeleted") ?: false
        )
      } catch (e: Exception) {
        null
      }
    }
  }

  // Zakat
  suspend fun uploadZakat(userId: String, zakat: ZakatCalculationEntity) {
    val data = hashMapOf(
      "syncId" to zakat.syncId,
      "dateMillis" to zakat.dateMillis,
      "goldPricePerGram" to zakat.goldPricePerGram,
      "silverPricePerGram" to zakat.silverPricePerGram,
      "nisabStandard" to zakat.nisabStandard,
      "cashInHandPaisa" to zakat.cashInHandPaisa,
      "bankBalancesPaisa" to zakat.bankBalancesPaisa,
      "goldValuePaisa" to zakat.goldValuePaisa,
      "silverValuePaisa" to zakat.silverValuePaisa,
      "investmentsPaisa" to zakat.investmentsPaisa,
      "inventoryPaisa" to zakat.inventoryPaisa,
      "receivablesPaisa" to zakat.receivablesPaisa,
      "deductibleLiabilitiesPaisa" to zakat.deductibleLiabilitiesPaisa,
      "netZakatablePaisa" to zakat.netZakatablePaisa,
      "nisabThresholdPaisa" to zakat.nisabThresholdPaisa,
      "isAboveNisab" to zakat.isAboveNisab,
      "zakatPayablePaisa" to zakat.zakatPayablePaisa,
      "notes" to zakat.notes,
      "lastModifiedMillis" to zakat.lastModifiedMillis,
      "isDeleted" to zakat.isDeleted
    )
    userDoc(userId).collection("zakatCalculations").document(zakat.syncId)
      .set(data, SetOptions.merge()).await()
  }

  suspend fun deleteZakatRemote(userId: String, syncId: String) {
    userDoc(userId).collection("zakatCalculations").document(syncId).delete().await()
  }

  suspend fun fetchRemoteZakat(userId: String, sinceMillis: Long): List<ZakatCalculationEntity> {
    val snapshot = userDoc(userId).collection("zakatCalculations")
      .whereGreaterThanOrEqualTo("lastModifiedMillis", sinceMillis)
      .get().await()

    return snapshot.documents.mapNotNull { doc ->
      try {
        ZakatCalculationEntity(
          id = 0,
          syncId = doc.getString("syncId") ?: doc.id,
          dateMillis = doc.getLong("dateMillis") ?: System.currentTimeMillis(),
          goldPricePerGram = doc.getDouble("goldPricePerGram") ?: 0.0,
          silverPricePerGram = doc.getDouble("silverPricePerGram") ?: 0.0,
          nisabStandard = doc.getString("nisabStandard") ?: "SILVER",
          cashInHandPaisa = doc.getLong("cashInHandPaisa") ?: 0L,
          bankBalancesPaisa = doc.getLong("bankBalancesPaisa") ?: 0L,
          goldValuePaisa = doc.getLong("goldValuePaisa") ?: 0L,
          silverValuePaisa = doc.getLong("silverValuePaisa") ?: 0L,
          investmentsPaisa = doc.getLong("investmentsPaisa") ?: 0L,
          inventoryPaisa = doc.getLong("inventoryPaisa") ?: 0L,
          receivablesPaisa = doc.getLong("receivablesPaisa") ?: 0L,
          deductibleLiabilitiesPaisa = doc.getLong("deductibleLiabilitiesPaisa") ?: 0L,
          netZakatablePaisa = doc.getLong("netZakatablePaisa") ?: 0L,
          nisabThresholdPaisa = doc.getLong("nisabThresholdPaisa") ?: 0L,
          isAboveNisab = doc.getBoolean("isAboveNisab") ?: false,
          zakatPayablePaisa = doc.getLong("zakatPayablePaisa") ?: 0L,
          notes = doc.getString("notes") ?: "",
          lastModifiedMillis = doc.getLong("lastModifiedMillis") ?: System.currentTimeMillis(),
          syncStatus = SyncStatus.SYNCED,
          isDeleted = doc.getBoolean("isDeleted") ?: false
        )
      } catch (e: Exception) {
        null
      }
    }
  }

  // Assets & Liabilities
  suspend fun uploadAssetLiability(userId: String, item: AssetLiabilityEntity) {
    val data = hashMapOf(
      "syncId" to item.syncId,
      "title" to item.title,
      "isAsset" to item.isAsset,
      "category" to item.category,
      "valuationPaisa" to item.valuationPaisa,
      "purchaseDateMillis" to item.purchaseDateMillis,
      "notes" to item.notes,
      "lastModifiedMillis" to item.lastModifiedMillis,
      "isDeleted" to item.isDeleted
    )
    val collection = if (item.isAsset) "assets" else "liabilities"
    userDoc(userId).collection(collection).document(item.syncId)
      .set(data, SetOptions.merge()).await()
  }

  suspend fun deleteAssetLiabilityRemote(userId: String, syncId: String, isAsset: Boolean) {
    val collection = if (isAsset) "assets" else "liabilities"
    userDoc(userId).collection(collection).document(syncId).delete().await()
  }

  suspend fun fetchRemoteAssetsLiabilities(userId: String, sinceMillis: Long): List<AssetLiabilityEntity> {
    val assets = userDoc(userId).collection("assets")
      .whereGreaterThanOrEqualTo("lastModifiedMillis", sinceMillis).get().await()
    val liabilities = userDoc(userId).collection("liabilities")
      .whereGreaterThanOrEqualTo("lastModifiedMillis", sinceMillis).get().await()

    val list = mutableListOf<AssetLiabilityEntity>()

    for (doc in assets.documents) {
      list.add(
        AssetLiabilityEntity(
          id = 0,
          syncId = doc.getString("syncId") ?: doc.id,
          title = doc.getString("title") ?: "",
          isAsset = true,
          category = doc.getString("category") ?: "",
          valuationPaisa = doc.getLong("valuationPaisa") ?: 0L,
          purchaseDateMillis = doc.getLong("purchaseDateMillis") ?: System.currentTimeMillis(),
          notes = doc.getString("notes") ?: "",
          lastModifiedMillis = doc.getLong("lastModifiedMillis") ?: System.currentTimeMillis(),
          syncStatus = SyncStatus.SYNCED,
          isDeleted = doc.getBoolean("isDeleted") ?: false
        )
      )
    }

    for (doc in liabilities.documents) {
      list.add(
        AssetLiabilityEntity(
          id = 0,
          syncId = doc.getString("syncId") ?: doc.id,
          title = doc.getString("title") ?: "",
          isAsset = false,
          category = doc.getString("category") ?: "",
          valuationPaisa = doc.getLong("valuationPaisa") ?: 0L,
          purchaseDateMillis = doc.getLong("purchaseDateMillis") ?: System.currentTimeMillis(),
          notes = doc.getString("notes") ?: "",
          lastModifiedMillis = doc.getLong("lastModifiedMillis") ?: System.currentTimeMillis(),
          syncStatus = SyncStatus.SYNCED,
          isDeleted = doc.getBoolean("isDeleted") ?: false
        )
      )
    }

    return list
  }

  // Attachments Metadata
  suspend fun uploadAttachmentMetadata(userId: String, att: AttachmentEntity) {
    val data = hashMapOf(
      "syncId" to att.syncId,
      "recordId" to att.recordId,
      "recordType" to att.recordType,
      "fileName" to att.fileName,
      "fileType" to att.fileType,
      "fileSize" to att.fileSize,
      "cloudPath" to att.cloudPath,
      "downloadUrl" to att.downloadUrl,
      "createdAt" to att.createdAt,
      "updatedAt" to att.updatedAt,
      "isDeleted" to att.isDeleted
    )
    userDoc(userId).collection("attachments").document(att.syncId)
      .set(data, SetOptions.merge()).await()
  }

  suspend fun deleteAttachmentRemote(userId: String, syncId: String) {
    userDoc(userId).collection("attachments").document(syncId).delete().await()
  }

  suspend fun fetchRemoteAttachments(userId: String, sinceMillis: Long): List<AttachmentEntity> {
    val snapshot = userDoc(userId).collection("attachments")
      .whereGreaterThanOrEqualTo("updatedAt", sinceMillis)
      .get().await()

    return snapshot.documents.mapNotNull { doc ->
      try {
        AttachmentEntity(
          id = 0,
          syncId = doc.getString("syncId") ?: doc.id,
          recordId = doc.getString("recordId") ?: "",
          recordType = doc.getString("recordType") ?: "TRANSACTION",
          fileName = doc.getString("fileName") ?: "",
          fileType = doc.getString("fileType") ?: "image/jpeg",
          fileSize = doc.getLong("fileSize") ?: 0L,
          localPath = "", // will be downloaded on demand
          cloudPath = doc.getString("cloudPath"),
          downloadUrl = doc.getString("downloadUrl"),
          syncStatus = SyncStatus.SYNCED,
          createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
          updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis(),
          isDeleted = doc.getBoolean("isDeleted") ?: false
        )
      } catch (e: Exception) {
        null
      }
    }
  }

  // Record Sheets (Feature: Multi-Ledger / Sheet Sync)
  suspend fun uploadSheet(userId: String, sheet: RecordSheetEntity) {
    val data = hashMapOf(
      "id" to sheet.id,
      "userId" to userId,
      "name" to sheet.name,
      "description" to sheet.description,
      "iconName" to sheet.iconName,
      "colorHex" to sheet.colorHex,
      "createdAt" to sheet.createdAt,
      "updatedAt" to sheet.updatedAt,
      "isArchived" to sheet.isArchived,
      "isDeleted" to sheet.isDeleted
    )
    userDoc(userId).collection("sheets").document(sheet.id)
      .set(data, SetOptions.merge()).await()
  }

  suspend fun deleteSheetRemote(userId: String, id: String) {
    userDoc(userId).collection("sheets").document(id).delete().await()
  }

  suspend fun fetchRemoteSheets(userId: String, sinceMillis: Long): List<RecordSheetEntity> {
    val snapshot = userDoc(userId).collection("sheets")
      .whereGreaterThanOrEqualTo("updatedAt", sinceMillis)
      .get().await()

    return snapshot.documents.mapNotNull { doc ->
      try {
        RecordSheetEntity(
          id = doc.getString("id") ?: doc.id,
          userId = userId,
          name = doc.getString("name") ?: "",
          description = doc.getString("description") ?: "",
          iconName = doc.getString("iconName") ?: "folder",
          colorHex = doc.getString("colorHex") ?: "#0D654D",
          createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
          updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis(),
          isArchived = doc.getBoolean("isArchived") ?: false,
          isDeleted = doc.getBoolean("isDeleted") ?: false,
          syncStatus = SyncStatus.SYNCED
        )
      } catch (e: Exception) {
        Log.e(TAG, "Error mapping sheet doc: ${e.message}")
        null
      }
    }
  }

  // Complete User Cloud Data Deletion (Feature 11)
  suspend fun deleteAllUserData(userId: String) {
    val collections = listOf(
      "accounts", "transactions", "people", "loans", "budgets",
      "savingsGoals", "recurringTransactions", "zakatCalculations",
      "assets", "liabilities", "attachments", "sheets"
    )
    for (col in collections) {
      try {
        val docs = userDoc(userId).collection(col).get().await()
        for (d in docs.documents) {
          d.reference.delete().await()
        }
      } catch (e: Exception) {
        Log.e(TAG, "Error deleting subcollection $col: ${e.message}")
      }
    }
    try {
      userDoc(userId).delete().await()
    } catch (e: Exception) {
      Log.e(TAG, "Error deleting user doc: ${e.message}")
    }
  }
}
