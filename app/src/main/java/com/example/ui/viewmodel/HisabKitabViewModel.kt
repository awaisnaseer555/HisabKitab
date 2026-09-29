package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.HisabKitabDatabase
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.AssetLiabilityEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.RecordSheetEntity
import com.example.data.local.entity.RecurringTransactionEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.ZakatCalculationEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.HisabKitabRepository
import com.example.domain.model.AccountType
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppMode
import com.example.domain.model.DateFilter
import com.example.domain.model.LoanStatus
import com.example.domain.model.LoanType
import com.example.domain.model.TransactionType
import com.example.data.local.entity.AttachmentEntity
import com.example.domain.model.ConflictRecord
import com.example.domain.model.SyncSummary
import com.example.domain.calculator.MonthlyFinancialCalculator
import com.example.domain.model.MonthlyComparisonData
import com.example.domain.model.MonthlySummary
import com.example.domain.model.SheetFinancialSummary
import com.example.domain.model.YearMonthKey
import com.example.service.PdfReportService
import com.example.service.ShareService
import com.example.service.auth.AuthUiState
import com.example.service.auth.FirebaseAuthManager
import com.example.service.backup.BackupManager
import com.example.service.backup.BackupSnapshot
import com.example.service.export.DataExportManager
import com.example.service.sync.SyncManager
import com.example.service.sync.SyncWorker
import android.app.Activity
import android.net.Uri
import com.example.domain.model.FinancialHealthMetrics
import com.example.widget.HisabKitabWidgetProvider
import com.example.domain.model.OverspentBudgetItem
import com.example.domain.model.UpcomingBillItem
import com.example.service.export.CsvImportManager
import com.example.service.export.CsvImportResult
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

data class DashboardMetrics(
  val totalBalancePaisa: Long = 0L,
  val periodIncomePaisa: Long = 0L,
  val periodExpensePaisa: Long = 0L,
  val currentMonthIncomePaisa: Long = 0L,
  val currentMonthExpensePaisa: Long = 0L,
  val netCashFlowPaisa: Long = 0L,
  val totalReceivablesPaisa: Long = 0L,
  val totalPayablesPaisa: Long = 0L,
  val totalAssetsPaisa: Long = 0L,
  val totalLiabilitiesPaisa: Long = 0L,
  val estimatedNetWorthPaisa: Long = 0L
)

data class CategorySpending(
  val category: String,
  val amountPaisa: Long,
  val percentage: Float
)

enum class TransactionSortOrder(val stringKey: String) {
  NEWEST_FIRST("newest_first"),
  OLDEST_FIRST("oldest_first"),
  HIGHEST_AMOUNT("highest_amount"),
  LOWEST_AMOUNT("lowest_amount")
}

class HisabKitabViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: HisabKitabRepository
  private val userPrefsRepo: UserPreferencesRepository
  val authManager: FirebaseAuthManager
  val syncManager: SyncManager
  val backupManager: BackupManager
  val exportManager: DataExportManager
  val csvImportManager: CsvImportManager

  init {
    val db = HisabKitabDatabase.getDatabase(application, viewModelScope)
    authManager = FirebaseAuthManager(application)
    syncManager = SyncManager(application, db.dao(), authManager)
    repository = HisabKitabRepository(db.dao(), syncManager)
    userPrefsRepo = UserPreferencesRepository(application)
    backupManager = BackupManager(application, db.dao())
    exportManager = DataExportManager(application, db.dao())
    csvImportManager = CsvImportManager(application, db.dao())

    // Schedule background WorkManager sync
    SyncWorker.schedulePeriodicSync(application)

    // Keep home screen widget in sync with account balances
    viewModelScope.launch {
      repository.allAccounts.collect {
        HisabKitabWidgetProvider.triggerUpdate(application)
      }
    }
  }

  val authUiState: StateFlow<AuthUiState> = authManager.uiState
  val syncSummary: StateFlow<SyncSummary> = syncManager.syncSummary
  val conflicts: StateFlow<List<ConflictRecord>> = syncManager.conflicts

  private val _availableBackups = MutableStateFlow<List<BackupSnapshot>>(emptyList())
  val availableBackups: StateFlow<List<BackupSnapshot>> = _availableBackups.asStateFlow()

  private val _backupStatus = MutableStateFlow<String?>(null)
  val backupStatus: StateFlow<String?> = _backupStatus.asStateFlow()

  private val _isBackingUp = MutableStateFlow(false)
  val isBackingUp: StateFlow<Boolean> = _isBackingUp.asStateFlow()

  private val _isRestoring = MutableStateFlow(false)
  val isRestoring: StateFlow<Boolean> = _isRestoring.asStateFlow()

  val userPreferences: StateFlow<UserPreferences> = userPrefsRepo.preferences

  val accounts: StateFlow<List<AccountEntity>> = repository.allAccounts
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val transactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val people: StateFlow<List<PersonEntity>> = repository.allPeople
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val loans: StateFlow<List<LoanEntity>> = repository.allLoans
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val budgets: StateFlow<List<BudgetEntity>> = repository.allBudgets
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val savingsGoals: StateFlow<List<SavingsGoalEntity>> = repository.allSavingsGoals
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val recurringTransactions: StateFlow<List<RecurringTransactionEntity>> = repository.allRecurring
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val zakatCalculations: StateFlow<List<ZakatCalculationEntity>> = repository.allZakatCalculations
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val assetsLiabilities: StateFlow<List<AssetLiabilityEntity>> = repository.allAssetsLiabilities
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val sheets: StateFlow<List<RecordSheetEntity>> = repository.allSheets
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val sheetsWithArchived: StateFlow<List<RecordSheetEntity>> = repository.allSheetsWithArchived
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val financialHealth: StateFlow<FinancialHealthMetrics> = combine(
    accounts,
    transactions,
    budgets,
    recurringTransactions
  ) { accList, txList, budgetList, recurList ->
    computeFinancialHealth(accList, txList, budgetList, recurList)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FinancialHealthMetrics())

  // Financial Summary for Each Sheet (Total entries, total income, total expenses, net balance)
  val sheetSummaries: StateFlow<Map<String?, SheetFinancialSummary>> = combine(
    transactions,
    sheets
  ) { txList, sheetList ->
    val map = mutableMapOf<String?, SheetFinancialSummary>()

    // All Sheets (null key)
    val allIncome = txList.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaisa }
    val allExpense = txList.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaisa }
    map[null] = SheetFinancialSummary(
      sheetId = null,
      name = "All Sheets",
      entriesCount = txList.size,
      totalIncomePaisa = allIncome,
      totalExpensePaisa = allExpense,
      netBalancePaisa = allIncome - allExpense
    )

    // General Sheet ("__GENERAL__" key -> tx.sheetId == null)
    val genTxs = txList.filter { it.sheetId == null }
    val genIncome = genTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaisa }
    val genExpense = genTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaisa }
    map["__GENERAL__"] = SheetFinancialSummary(
      sheetId = "__GENERAL__",
      name = "General",
      entriesCount = genTxs.size,
      totalIncomePaisa = genIncome,
      totalExpensePaisa = genExpense,
      netBalancePaisa = genIncome - genExpense
    )

    // Custom Sheets
    for (s in sheetList) {
      val sTxs = txList.filter { it.sheetId == s.id }
      val sIncome = sTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaisa }
      val sExpense = sTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaisa }
      map[s.id] = SheetFinancialSummary(
        sheetId = s.id,
        name = s.name,
        entriesCount = sTxs.size,
        totalIncomePaisa = sIncome,
        totalExpensePaisa = sExpense,
        netBalancePaisa = sIncome - sExpense
      )
    }

    map
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

  private val _selectedSheetFilter = MutableStateFlow<String?>(null)
  val selectedSheetFilter: StateFlow<String?> = _selectedSheetFilter.asStateFlow()

  fun setSelectedSheetFilter(sheetId: String?) {
    _selectedSheetFilter.value = sheetId
  }

  fun setSheetFilter(sheetId: String?) {
    _selectedSheetFilter.value = sheetId
  }

  private val _transactionSortOrder = MutableStateFlow(TransactionSortOrder.NEWEST_FIRST)
  val transactionSortOrder: StateFlow<TransactionSortOrder> = _transactionSortOrder.asStateFlow()

  fun setTransactionSortOrder(order: TransactionSortOrder) {
    _transactionSortOrder.value = order
  }

  fun setSortOrder(order: TransactionSortOrder) {
    _transactionSortOrder.value = order
  }

  // Dashboard Filters
  private val _selectedDateFilter = MutableStateFlow(DateFilter.THIS_MONTH)
  val selectedDateFilter: StateFlow<DateFilter> = _selectedDateFilter.asStateFlow()

  fun setDateFilter(filter: DateFilter) {
    _selectedDateFilter.value = filter
  }

  // Search & Filters in Transactions
  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  private val _selectedTypeFilter = MutableStateFlow<TransactionType?>(null)
  val selectedTypeFilter: StateFlow<TransactionType?> = _selectedTypeFilter.asStateFlow()

  fun setTypeFilter(type: TransactionType?) {
    _selectedTypeFilter.value = type
  }

  // Filtered Transactions for Dashboard / List
  val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
    combine(transactions, _selectedDateFilter, _searchQuery) { txs, dateFilter, query ->
      Triple(txs, dateFilter, query)
    },
    combine(_selectedTypeFilter, _selectedSheetFilter, _transactionSortOrder) { typeFilter, sheetFilter, sortOrder ->
      Triple(typeFilter, sheetFilter, sortOrder)
    }
  ) { (list, dateFilter, query), (typeFilter, sheetFilter, sortOrder) ->
    val (startMillis, endMillis) = getDateRangeForFilter(dateFilter)

    val filtered = list.filter { tx ->
      val matchesDate = tx.dateMillis in startMillis..endMillis
      val matchesType = typeFilter == null || tx.type == typeFilter
      val matchesSheet = when (sheetFilter) {
        null -> true
        "__GENERAL__" -> tx.sheetId == null
        else -> tx.sheetId == sheetFilter
      }
      val matchesQuery = query.isBlank() ||
          tx.description.contains(query, ignoreCase = true) ||
          tx.category.contains(query, ignoreCase = true) ||
          tx.vendorOrSource.contains(query, ignoreCase = true) ||
          tx.personName.contains(query, ignoreCase = true)

      matchesDate && matchesType && matchesSheet && matchesQuery
    }

    when (sortOrder) {
      TransactionSortOrder.NEWEST_FIRST -> filtered.sortedByDescending { it.dateMillis }
      TransactionSortOrder.OLDEST_FIRST -> filtered.sortedBy { it.dateMillis }
      TransactionSortOrder.HIGHEST_AMOUNT -> filtered.sortedByDescending { it.amountPaisa }
      TransactionSortOrder.LOWEST_AMOUNT -> filtered.sortedBy { it.amountPaisa }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private data class StaticBalances(
    val totalAccountBalance: Long,
    val totalReceivables: Long,
    val totalPayables: Long,
    val totalAssets: Long,
    val totalLiabilities: Long,
    val estimatedNetWorth: Long
  )

  private val staticBalancesFlow = combine(
    accounts,
    people,
    loans,
    assetsLiabilities
  ) { accList, pList, loanList, assetList ->
    val totalAccountBalance = accList.filter { !it.isArchived }.sumOf { it.currentBalancePaisa }

    val peopleReceivables = pList.sumOf { it.receivablePaisa }
    val loansGivenRemaining = loanList.filter { it.type == LoanType.GIVEN && it.status == LoanStatus.ACTIVE }
      .sumOf { it.remainingPaisa }
    val totalReceivables = peopleReceivables + loansGivenRemaining

    val peoplePayables = pList.sumOf { it.payablePaisa }
    val loansReceivedRemaining = loanList.filter { it.type == LoanType.RECEIVED && it.status == LoanStatus.ACTIVE }
      .sumOf { it.remainingPaisa }
    val totalPayables = peoplePayables + loansReceivedRemaining

    val otherAssets = assetList.filter { it.isAsset }.sumOf { it.valuationPaisa }
    val otherLiabilities = assetList.filter { !it.isAsset }.sumOf { it.valuationPaisa }

    val totalAssets = totalAccountBalance + totalReceivables + otherAssets
    val totalLiabilities = totalPayables + otherLiabilities
    val netWorth = totalAssets - totalLiabilities

    StaticBalances(
      totalAccountBalance = totalAccountBalance,
      totalReceivables = totalReceivables,
      totalPayables = totalPayables,
      totalAssets = totalAssets,
      totalLiabilities = totalLiabilities,
      estimatedNetWorth = netWorth
    )
  }

  // Dashboard Metrics
  val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
    staticBalancesFlow,
    transactions,
    _selectedDateFilter
  ) { balances, txList, dateFilter ->
    val (startFilter, endFilter) = getDateRangeForFilter(dateFilter)
    val (startMonth, endMonth) = getDateRangeForFilter(DateFilter.THIS_MONTH)

    var periodIncome = 0L
    var periodExpense = 0L
    var currentMonthIncome = 0L
    var currentMonthExpense = 0L

    for (tx in txList) {
      if (tx.dateMillis in startFilter..endFilter) {
        if (tx.type == TransactionType.INCOME) periodIncome += tx.amountPaisa
        if (tx.type == TransactionType.EXPENSE) periodExpense += tx.amountPaisa
      }
      if (tx.dateMillis in startMonth..endMonth) {
        if (tx.type == TransactionType.INCOME) currentMonthIncome += tx.amountPaisa
        if (tx.type == TransactionType.EXPENSE) currentMonthExpense += tx.amountPaisa
      }
    }

    DashboardMetrics(
      totalBalancePaisa = balances.totalAccountBalance,
      periodIncomePaisa = periodIncome,
      periodExpensePaisa = periodExpense,
      currentMonthIncomePaisa = currentMonthIncome,
      currentMonthExpensePaisa = currentMonthExpense,
      netCashFlowPaisa = periodIncome - periodExpense,
      totalReceivablesPaisa = balances.totalReceivables,
      totalPayablesPaisa = balances.totalPayables,
      totalAssetsPaisa = balances.totalAssets,
      totalLiabilitiesPaisa = balances.totalLiabilities,
      estimatedNetWorthPaisa = balances.estimatedNetWorth
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

  // Expense Category Breakdown for Charts
  val expenseCategoryBreakdown: StateFlow<List<CategorySpending>> = combine(
    transactions,
    _selectedDateFilter
  ) { txList, filter ->
    val (start, end) = getDateRangeForFilter(filter)
    val periodExpenses = txList.filter { it.type == TransactionType.EXPENSE && it.dateMillis in start..end }
    val total = periodExpenses.sumOf { it.amountPaisa }

    if (total == 0L) {
      emptyList()
    } else {
      periodExpenses.groupBy { it.category }
        .map { (category, list) ->
          val catAmount = list.sumOf { it.amountPaisa }
          CategorySpending(
            category = category,
            amountPaisa = catAmount,
            percentage = (catAmount.toFloat() / total) * 100f
          )
        }
        .sortedByDescending { it.amountPaisa }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // Monthly Summary & Month-Wise Financial Record
  private val _selectedReportYearMonth = MutableStateFlow(YearMonthKey.current())
  val selectedReportYearMonth: StateFlow<YearMonthKey> = _selectedReportYearMonth.asStateFlow()

  fun setReportYearMonth(yearMonth: YearMonthKey) {
    _selectedReportYearMonth.value = yearMonth
  }

  fun previousReportMonth() {
    _selectedReportYearMonth.value = _selectedReportYearMonth.value.previousMonth()
  }

  fun nextReportMonth() {
    _selectedReportYearMonth.value = _selectedReportYearMonth.value.nextMonth()
  }

  val monthlySummary: StateFlow<MonthlySummary> = combine(
    transactions,
    accounts,
    budgets,
    _selectedReportYearMonth,
    _selectedSheetFilter
  ) { txs, accs, bds, ym, sheetId ->
    MonthlyFinancialCalculator.calculateMonthlySummary(
      yearMonth = ym,
      allTransactions = txs,
      allAccounts = accs,
      allBudgets = bds,
      sheetId = if (sheetId == "__GENERAL__") null else sheetId
    )
  }.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    MonthlyFinancialCalculator.calculateMonthlySummary(
      yearMonth = YearMonthKey.current(),
      allTransactions = emptyList(),
      allAccounts = emptyList(),
      allBudgets = emptyList()
    )
  )

  val monthlyComparison: StateFlow<MonthlyComparisonData> = combine(
    transactions,
    accounts,
    budgets,
    _selectedReportYearMonth,
    _selectedSheetFilter
  ) { txs, accs, bds, ym, sheetId ->
    MonthlyFinancialCalculator.calculateMonthlyComparison(
      currentMonth = ym,
      allTransactions = txs,
      allAccounts = accs,
      allBudgets = bds,
      sheetId = if (sheetId == "__GENERAL__") null else sheetId
    )
  }.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    MonthlyFinancialCalculator.calculateMonthlyComparison(
      currentMonth = YearMonthKey.current(),
      allTransactions = emptyList(),
      allAccounts = emptyList(),
      allBudgets = emptyList()
    )
  )

  // -------------------------------------------------------------
  // CRUD Actions
  // -------------------------------------------------------------

  fun addAccount(
    name: String,
    type: AccountType,
    openingBalancePaisa: Long,
    bankName: String = "",
    accountNumber: String = "",
    colorHex: String = "#0D654D",
    notes: String = ""
  ) {
    viewModelScope.launch {
      repository.insertAccount(
        AccountEntity(
          name = name.trim(),
          type = type,
          openingBalancePaisa = openingBalancePaisa,
          bankName = bankName.trim(),
          accountNumber = accountNumber.trim(),
          colorHex = colorHex,
          notes = notes.trim()
        )
      )
    }
  }

  fun updateAccount(account: AccountEntity) {
    viewModelScope.launch { repository.updateAccount(account) }
  }

  fun deleteAccount(accountId: Long) {
    viewModelScope.launch { repository.deleteAccount(accountId) }
  }

  fun addTransaction(
    type: TransactionType,
    amountPaisa: Long,
    sourceAccountId: Long?,
    destinationAccountId: Long?,
    category: String,
    description: String,
    dateMillis: Long = System.currentTimeMillis(),
    sheetId: String? = null,
    personId: Long? = null,
    personName: String = "",
    loanId: Long? = null,
    vendorOrSource: String = "",
    notes: String = ""
  ) {
    viewModelScope.launch {
      val tx = TransactionEntity(
        id = UUID.randomUUID().toString(),
        type = type,
        amountPaisa = amountPaisa,
        sourceAccountId = sourceAccountId,
        destinationAccountId = destinationAccountId,
        category = category,
        sheetId = sheetId,
        description = description.trim(),
        dateMillis = dateMillis,
        personId = personId,
        personName = personName,
        loanId = loanId,
        vendorOrSource = vendorOrSource.trim(),
        notes = notes.trim()
      )
      repository.recordTransaction(tx)
    }
  }

  fun updateTransaction(tx: TransactionEntity) {
    viewModelScope.launch { repository.updateTransaction(tx) }
  }

  fun deleteTransaction(txId: String) {
    viewModelScope.launch { repository.deleteTransaction(txId) }
  }

  // Record Sheets Management
  fun createSheet(name: String, description: String = "", iconName: String = "folder", colorHex: String = "#0D654D"): String {
    val id = UUID.randomUUID().toString()
    viewModelScope.launch {
      repository.insertSheet(
        RecordSheetEntity(
          id = id,
          name = name.trim(),
          description = description.trim(),
          iconName = iconName,
          colorHex = colorHex
        )
      )
    }
    return id
  }

  fun updateSheet(sheet: RecordSheetEntity) {
    viewModelScope.launch {
      repository.updateSheet(sheet)
    }
  }

  fun archiveSheet(id: String, isArchived: Boolean) {
    viewModelScope.launch {
      repository.archiveSheet(id, isArchived)
    }
  }

  fun deleteSheet(id: String, deleteRecords: Boolean, reassignToSheetId: String? = null) {
    viewModelScope.launch {
      repository.deleteSheet(id, deleteRecords, reassignToSheetId)
      if (_selectedSheetFilter.value == id) {
        _selectedSheetFilter.value = null
      }
    }
  }

  fun transferFunds(
    fromAccountId: Long,
    toAccountId: Long,
    amountPaisa: Long,
    notes: String = ""
  ) {
    viewModelScope.launch {
      val tx = TransactionEntity(
        id = UUID.randomUUID().toString(),
        type = TransactionType.TRANSFER,
        amountPaisa = amountPaisa,
        sourceAccountId = fromAccountId,
        destinationAccountId = toAccountId,
        category = "Transfer",
        description = "Account Transfer",
        notes = notes.trim()
      )
      repository.recordTransaction(tx)
    }
  }

  fun addPerson(
    name: String,
    phone: String = "",
    email: String = "",
    address: String = "",
    notes: String = "",
    receivablePaisa: Long = 0L,
    payablePaisa: Long = 0L
  ) {
    viewModelScope.launch {
      repository.insertPerson(
        PersonEntity(
          name = name.trim(),
          phone = phone.trim(),
          email = email.trim(),
          address = address.trim(),
          notes = notes.trim(),
          receivablePaisa = receivablePaisa,
          payablePaisa = payablePaisa
        )
      )
    }
  }

  fun updatePerson(person: PersonEntity) {
    viewModelScope.launch {
      repository.updatePerson(person)
    }
  }

  fun deletePerson(id: Long) {
    viewModelScope.launch { repository.deletePerson(id) }
  }

  fun addLoan(
    personId: Long?,
    personName: String,
    type: LoanType,
    principalPaisa: Long,
    linkedAccountId: Long?,
    installmentAmountPaisa: Long = 0L,
    installmentFrequency: String = "Monthly",
    dueDateMillis: Long = System.currentTimeMillis() + (30L * 24 * 3600 * 1000),
    notes: String = ""
  ) {
    viewModelScope.launch {
      val loanId = repository.insertLoan(
        LoanEntity(
          personId = personId,
          personName = personName.trim(),
          type = type,
          principalPaisa = principalPaisa,
          remainingPaisa = principalPaisa,
          linkedAccountId = linkedAccountId,
          installmentAmountPaisa = installmentAmountPaisa,
          installmentFrequency = installmentFrequency,
          dueDateMillis = dueDateMillis,
          notes = notes.trim()
        )
      )

      // Create ledger transaction if linked to an account
      if (linkedAccountId != null) {
        val txType = if (type == LoanType.GIVEN) TransactionType.LOAN_GIVEN else TransactionType.LOAN_RECEIVED
        val srcAcc = if (type == LoanType.GIVEN) linkedAccountId else null
        val dstAcc = if (type == LoanType.RECEIVED) linkedAccountId else null

        repository.recordTransaction(
          TransactionEntity(
            id = UUID.randomUUID().toString(),
            type = txType,
            amountPaisa = principalPaisa,
            sourceAccountId = srcAcc,
            destinationAccountId = dstAcc,
            category = "Loan",
            personId = personId,
            personName = personName,
            loanId = loanId,
            description = "Loan: $personName (${type.displayName})"
          )
        )
      }
    }
  }

  fun recordLoanRepayment(
    loan: LoanEntity,
    amountPaisa: Long,
    accountId: Long?,
    notes: String = ""
  ) {
    viewModelScope.launch {
      val txType = if (loan.type == LoanType.GIVEN) {
        TransactionType.LOAN_REPAYMENT_RECEIVED
      } else {
        TransactionType.LOAN_REPAYMENT_PAID
      }

      val srcAcc = if (loan.type == LoanType.RECEIVED) accountId else null
      val dstAcc = if (loan.type == LoanType.GIVEN) accountId else null

      repository.recordTransaction(
        TransactionEntity(
          id = UUID.randomUUID().toString(),
          type = txType,
          amountPaisa = amountPaisa,
          sourceAccountId = srcAcc,
          destinationAccountId = dstAcc,
          category = "Loan Repayment",
          personId = loan.personId,
          personName = loan.personName,
          loanId = loan.id,
          description = "Repayment for loan: ${loan.personName}",
          notes = notes.trim()
        )
      )
    }
  }

  fun deleteLoan(loanId: Long) {
    viewModelScope.launch { repository.deleteLoan(loanId) }
  }

  fun addBudget(name: String, category: String, amountPaisa: Long, monthYear: String = "2026-09") {
    viewModelScope.launch {
      repository.insertBudget(
        BudgetEntity(
          name = name.trim(),
          category = category,
          amountPaisa = amountPaisa,
          monthYear = monthYear
        )
      )
    }
  }

  fun deleteBudget(id: Long) {
    viewModelScope.launch { repository.deleteBudget(id) }
  }

  fun addSavingsGoal(title: String, targetAmountPaisa: Long, initialSavedPaisa: Long = 0L) {
    viewModelScope.launch {
      repository.insertSavingsGoal(
        SavingsGoalEntity(
          title = title.trim(),
          targetAmountPaisa = targetAmountPaisa,
          currentSavedPaisa = initialSavedPaisa
        )
      )
    }
  }

  fun updateSavingsGoalContribution(goal: SavingsGoalEntity, deltaPaisa: Long) {
    viewModelScope.launch {
      val newSaved = (goal.currentSavedPaisa + deltaPaisa).coerceAtLeast(0L)
      val completed = newSaved >= goal.targetAmountPaisa
      repository.updateSavingsGoal(goal.copy(currentSavedPaisa = newSaved, isCompleted = completed))
    }
  }

  fun deleteSavingsGoal(id: Long) {
    viewModelScope.launch { repository.deleteSavingsGoal(id) }
  }

  fun addRecurring(
    title: String,
    amountPaisa: Long,
    type: TransactionType,
    frequency: String,
    category: String,
    sourceAccountId: Long?
  ) {
    viewModelScope.launch {
      repository.insertRecurring(
        RecurringTransactionEntity(
          title = title.trim(),
          amountPaisa = amountPaisa,
          type = type,
          frequency = frequency,
          category = category,
          sourceAccountId = sourceAccountId,
          nextExecutionDateMillis = System.currentTimeMillis() + (30L * 24 * 3600 * 1000)
        )
      )
    }
  }

  fun toggleRecurring(rec: RecurringTransactionEntity) {
    viewModelScope.launch {
      repository.updateRecurring(rec.copy(isActive = !rec.isActive))
    }
  }

  fun deleteRecurring(id: Long) {
    viewModelScope.launch { repository.deleteRecurring(id) }
  }

  fun addAssetLiability(title: String, isAsset: Boolean, category: String, valuationPaisa: Long, notes: String = "") {
    viewModelScope.launch {
      repository.insertAssetLiability(
        AssetLiabilityEntity(
          title = title.trim(),
          isAsset = isAsset,
          category = category,
          valuationPaisa = valuationPaisa,
          notes = notes.trim()
        )
      )
    }
  }

  fun deleteAssetLiability(id: Long) {
    viewModelScope.launch { repository.deleteAssetLiability(id) }
  }

  fun saveZakatCalculation(
    goldPrice: Double,
    silverPrice: Double,
    standard: String,
    cashInHand: Long,
    bankBalances: Long,
    goldValue: Long,
    silverValue: Long,
    investments: Long,
    inventory: Long,
    receivables: Long,
    liabilities: Long,
    netZakatable: Long,
    threshold: Long,
    isAbove: Boolean,
    payable: Long
  ) {
    viewModelScope.launch {
      repository.insertZakatCalculation(
        ZakatCalculationEntity(
          goldPricePerGram = goldPrice,
          silverPricePerGram = silverPrice,
          nisabStandard = standard,
          cashInHandPaisa = cashInHand,
          bankBalancesPaisa = bankBalances,
          goldValuePaisa = goldValue,
          silverValuePaisa = silverValue,
          investmentsPaisa = investments,
          inventoryPaisa = inventory,
          receivablesPaisa = receivables,
          deductibleLiabilitiesPaisa = liabilities,
          netZakatablePaisa = netZakatable,
          nisabThresholdPaisa = threshold,
          isAboveNisab = isAbove,
          zakatPayablePaisa = payable
        )
      )
      userPrefsRepo.updateMetalPrices(goldPrice, silverPrice, standard)
    }
  }

  fun deleteZakatCalculation(id: Long) {
    viewModelScope.launch { repository.deleteZakatCalculation(id) }
  }

  // Preferences
  fun setCurrency(currency: String) = userPrefsRepo.updateCurrency(currency)
  fun setLanguage(language: AppLanguage) = userPrefsRepo.updateLanguage(language)
  fun setAppMode(mode: AppMode) = userPrefsRepo.updateAppMode(mode)
  fun setTheme(isDark: Boolean?) = userPrefsRepo.updateTheme(isDark)
  fun updateProfile(name: String, email: String, phone: String) = userPrefsRepo.updateProfile(name, email, phone)
  fun setAppLock(enabled: Boolean) = userPrefsRepo.setAppLock(enabled)

  // PDF & WhatsApp Sharing
  fun generateAndShareReport(
    reportTitle: String,
    preferWhatsApp: Boolean = false
  ) {
    viewModelScope.launch {
      val currentPrefs = userPreferences.value
      val txList = filteredTransactions.value
      val metrics = dashboardMetrics.value

      val dateRangeText = when (selectedDateFilter.value) {
        DateFilter.TODAY -> "Today"
        DateFilter.THIS_WEEK -> "This Week"
        DateFilter.THIS_MONTH -> "This Month"
        DateFilter.LAST_MONTH -> "Last Month"
        DateFilter.THIS_YEAR -> "This Year"
        DateFilter.ALL_TIME -> "All Time"
      }

      val pdfFile = PdfReportService.generateFinancialReportPdf(
        context = getApplication(),
        reportTitle = reportTitle,
        userName = currentPrefs.userName,
        currency = currentPrefs.currency,
        dateRangeText = dateRangeText,
        totalIncomePaisa = metrics.periodIncomePaisa,
        totalExpensePaisa = metrics.periodExpensePaisa,
        netBalancePaisa = metrics.netCashFlowPaisa,
        transactions = txList
      )

      val message = "📊 *HisabKitab Financial Statement*\n" +
          "👤 Name: ${currentPrefs.userName}\n" +
          "📅 Period: $dateRangeText\n" +
          "💰 Total Income: ${com.example.domain.model.formatCurrency(metrics.periodIncomePaisa, currentPrefs.currency)}\n" +
          "💸 Total Expense: ${com.example.domain.model.formatCurrency(metrics.periodExpensePaisa, currentPrefs.currency)}\n" +
          "✨ Net Flow: ${com.example.domain.model.formatCurrency(metrics.netCashFlowPaisa, currentPrefs.currency)}\n\n" +
          "Created with HisabKitab — Apne Paisay Ka Mukammal Hisab"

      ShareService.sharePdf(
        context = getApplication(),
        file = pdfFile,
        title = "$reportTitle - HisabKitab",
        messageText = message,
        preferWhatsApp = preferWhatsApp
      )
    }
  }

  // Backup Export to JSON
  fun exportDataAsJson(): String {
    val root = JSONObject()
    val prefs = userPreferences.value

    root.put("version", 1)
    root.put("appName", "HisabKitab")
    root.put("exportedAt", System.currentTimeMillis())
    root.put("userName", prefs.userName)
    root.put("currency", prefs.currency)

    val accArray = JSONArray()
    accounts.value.forEach { acc ->
      val obj = JSONObject()
      obj.put("name", acc.name)
      obj.put("type", acc.type.name)
      obj.put("balancePaisa", acc.currentBalancePaisa)
      obj.put("openingPaisa", acc.openingBalancePaisa)
      accArray.put(obj)
    }
    root.put("accounts", accArray)

    val txArray = JSONArray()
    transactions.value.forEach { tx ->
      val obj = JSONObject()
      obj.put("id", tx.id)
      obj.put("type", tx.type.name)
      obj.put("amountPaisa", tx.amountPaisa)
      obj.put("category", tx.category)
      obj.put("description", tx.description)
      obj.put("dateMillis", tx.dateMillis)
      txArray.put(obj)
    }
    root.put("transactions", txArray)

    return root.toString(2)
  }

  companion object {
    fun getDateRangeForFilter(filter: DateFilter): Pair<Long, Long> {
      val cal = Calendar.getInstance()
      val endMillis = cal.timeInMillis

      return when (filter) {
        DateFilter.TODAY -> {
          cal.set(Calendar.HOUR_OF_DAY, 0)
          cal.set(Calendar.MINUTE, 0)
          cal.set(Calendar.SECOND, 0)
          cal.set(Calendar.MILLISECOND, 0)
          cal.timeInMillis to endMillis
        }
        DateFilter.THIS_WEEK -> {
          cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
          cal.set(Calendar.HOUR_OF_DAY, 0)
          cal.set(Calendar.MINUTE, 0)
          cal.timeInMillis to endMillis
        }
        DateFilter.THIS_MONTH -> {
          cal.set(Calendar.DAY_OF_MONTH, 1)
          cal.set(Calendar.HOUR_OF_DAY, 0)
          cal.set(Calendar.MINUTE, 0)
          cal.timeInMillis to endMillis
        }
        DateFilter.LAST_MONTH -> {
          cal.add(Calendar.MONTH, -1)
          cal.set(Calendar.DAY_OF_MONTH, 1)
          cal.set(Calendar.HOUR_OF_DAY, 0)
          val start = cal.timeInMillis
          cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
          cal.set(Calendar.HOUR_OF_DAY, 23)
          cal.set(Calendar.MINUTE, 59)
          val end = cal.timeInMillis
          start to end
        }
        DateFilter.THIS_YEAR -> {
          cal.set(Calendar.DAY_OF_YEAR, 1)
          cal.set(Calendar.HOUR_OF_DAY, 0)
          cal.timeInMillis to endMillis
        }
        DateFilter.ALL_TIME -> {
          0L to Long.MAX_VALUE
        }
      }
    }
  }

  // Auth Operations
  fun signInWithGoogle(activity: Activity) {
    viewModelScope.launch {
      val res = authManager.signInWithGoogle(activity)
      val user = res.getOrNull()
      if (user != null) {
        userPrefsRepo.updateProfile(
          name = user.displayName ?: userPrefsRepo.preferences.value.userName,
          email = user.email ?: userPrefsRepo.preferences.value.userEmail,
          phone = user.phoneNumber ?: userPrefsRepo.preferences.value.userPhone
        )
      }
    }
  }

  fun sendPhoneOtp(
    phone: String,
    activity: Activity,
    onCodeSent: (String) -> Unit,
    onError: (String) -> Unit
  ) {
    authManager.sendPhoneOtp(phone, activity, onCodeSent, onError)
  }

  fun verifyOtpCode(verificationId: String, code: String) {
    viewModelScope.launch {
      val res = authManager.verifyOtpCode(verificationId, code)
      val user = res.getOrNull()
      if (user != null) {
        userPrefsRepo.updateProfile(
          name = user.displayName ?: userPrefsRepo.preferences.value.userName,
          email = user.email ?: userPrefsRepo.preferences.value.userEmail,
          phone = user.phoneNumber ?: userPrefsRepo.preferences.value.userPhone
        )
      }
    }
  }

  fun linkWithGoogle(activity: Activity, onComplete: (Result<Unit>) -> Unit = {}) {
    viewModelScope.launch {
      val res = authManager.linkWithGoogle(activity)
      val user = res.getOrNull()
      if (user != null) {
        userPrefsRepo.updateProfile(
          name = user.displayName ?: userPrefsRepo.preferences.value.userName,
          email = user.email ?: userPrefsRepo.preferences.value.userEmail,
          phone = user.phoneNumber ?: userPrefsRepo.preferences.value.userPhone
        )
        onComplete(Result.success(Unit))
      } else {
        onComplete(Result.failure(res.exceptionOrNull() ?: Exception("Failed to link Google account")))
      }
    }
  }

  fun linkPhoneCredential(verificationId: String, code: String, onComplete: (Result<Unit>) -> Unit = {}) {
    viewModelScope.launch {
      val res = authManager.linkPhoneCredential(verificationId, code)
      val user = res.getOrNull()
      if (user != null) {
        userPrefsRepo.updateProfile(
          name = user.displayName ?: userPrefsRepo.preferences.value.userName,
          email = user.email ?: userPrefsRepo.preferences.value.userEmail,
          phone = user.phoneNumber ?: userPrefsRepo.preferences.value.userPhone
        )
        onComplete(Result.success(Unit))
      } else {
        onComplete(Result.failure(res.exceptionOrNull() ?: Exception("Failed to link Phone number")))
      }
    }
  }

  fun signOut() {
    authManager.signOut()
  }

  fun deleteAccount(onComplete: (Boolean) -> Unit) {
    viewModelScope.launch {
      val res = syncManager.purgeAllCloudAndLocalData()
      if (res.isSuccess) {
        val authDel = authManager.deleteAccount()
        onComplete(authDel.isSuccess)
      } else {
        onComplete(false)
      }
    }
  }

  // Sync Operations
  fun triggerManualSync() {
    viewModelScope.launch {
      syncManager.performSync()
    }
  }

  fun migrateLocalDataToCloud(onComplete: (Int) -> Unit) {
    viewModelScope.launch {
      val res = syncManager.migrateLocalDataToCloud()
      onComplete(res.getOrDefault(0))
    }
  }

  // Backup & Restore Operations
  fun loadAvailableBackups() {
    val uid = authManager.getCurrentUserId() ?: return
    viewModelScope.launch {
      _availableBackups.value = backupManager.getAvailableBackups(uid)
    }
  }

  fun createCloudBackup() {
    val uid = authManager.getCurrentUserId()
    if (uid == null) {
      _backupStatus.value = "Please sign in to create cloud backup"
      return
    }
    viewModelScope.launch {
      _isBackingUp.value = true
      _backupStatus.value = "Creating cloud backup snapshot..."
      val res = backupManager.createCloudBackup(uid)
      _isBackingUp.value = false
      if (res.isSuccess) {
        _backupStatus.value = "Backup created successfully (${res.getOrNull()?.totalRecords} records)"
        loadAvailableBackups()
      } else {
        _backupStatus.value = "Backup failed: ${res.exceptionOrNull()?.localizedMessage}"
      }
    }
  }

  fun restoreCloudBackup(backupId: String, merge: Boolean) {
    val uid = authManager.getCurrentUserId()
    if (uid == null) {
      _backupStatus.value = "Please sign in to restore backup"
      return
    }
    viewModelScope.launch {
      _isRestoring.value = true
      _backupStatus.value = "Restoring data from cloud backup..."
      val res = backupManager.restoreBackup(uid, backupId, merge)
      _isRestoring.value = false
      if (res.isSuccess) {
        _backupStatus.value = "Data restored successfully"
        triggerManualSync()
      } else {
        _backupStatus.value = "Restore failed: ${res.exceptionOrNull()?.localizedMessage}"
      }
    }
  }

  fun clearBackupStatus() {
    _backupStatus.value = null
  }

  // Export Operations
  fun exportJson() {
    viewModelScope.launch {
      val file = exportManager.exportJson()
      exportManager.shareFile(file, "application/json")
    }
  }

  fun exportTransactionsCsv() {
    viewModelScope.launch {
      val file = exportManager.exportTransactionsCsv()
      exportManager.shareFile(file, "text/csv")
    }
  }

  fun exportAccountsCsv() {
    viewModelScope.launch {
      val file = exportManager.exportAccountsCsv()
      exportManager.shareFile(file, "text/csv")
    }
  }

  fun exportKhataCsv() {
    viewModelScope.launch {
      val file = exportManager.exportKhataCsv()
      exportManager.shareFile(file, "text/csv")
    }
  }

  // Attachments
  fun getAttachmentsForRecord(recordId: String) = repository.getAttachmentsForRecord(recordId)

  fun addAttachment(
    recordId: String,
    recordType: String = "TRANSACTION",
    fileName: String,
    fileType: String,
    fileSize: Long,
    localPath: String
  ) {
    viewModelScope.launch {
      repository.insertAttachment(
        recordId = recordId,
        recordType = recordType,
        fileName = fileName,
        fileType = fileType,
        fileSize = fileSize,
        localPath = localPath
      )
    }
  }

  fun deleteAttachment(id: Long) {
    viewModelScope.launch {
      repository.deleteAttachment(id)
    }
  }

  // Payment Details (Raast, IBAN, Wallets)
  fun updatePaymentDetails(
    raastId: String,
    bankName: String,
    iban: String,
    accountTitle: String,
    walletNumber: String
  ) {
    userPrefsRepo.updatePaymentDetails(raastId, bankName, iban, accountTitle, walletNumber)
  }

  // CSV Import
  suspend fun importCsvFromUri(uri: Uri, defaultAccountId: Long?): CsvImportResult {
    return csvImportManager.importCsvFromUri(uri, defaultAccountId)
  }

  // Pay Upcoming Recurring Bill
  fun payUpcomingRecurringBill(bill: UpcomingBillItem, accountId: Long) {
    viewModelScope.launch {
      addTransaction(
        type = TransactionType.EXPENSE,
        amountPaisa = bill.amountPaisa,
        sourceAccountId = accountId,
        destinationAccountId = null,
        category = bill.category,
        description = "Recurring bill paid: ${bill.title}",
        vendorOrSource = bill.title,
        dateMillis = System.currentTimeMillis()
      )
    }
  }

  private fun computeFinancialHealth(
    accList: List<AccountEntity>,
    txList: List<TransactionEntity>,
    budgetList: List<BudgetEntity>,
    recurList: List<RecurringTransactionEntity>
  ): FinancialHealthMetrics {
    val liquidPaisa = accList
      .filter { it.type == AccountType.CASH || it.type == AccountType.BANK || it.type == AccountType.MOBILE_WALLET }
      .sumOf { it.currentBalancePaisa }

    val now = System.currentTimeMillis()
    val thirtyDaysAgo = now - (30L * 24 * 3600 * 1000)

    val expense30Days = txList
      .filter { it.type == TransactionType.EXPENSE && it.dateMillis >= thirtyDaysAgo }
      .sumOf { it.amountPaisa }

    val avgDailyBurn = (expense30Days / 30L).coerceAtLeast(1L)
    val runwayDays = if (avgDailyBurn > 0 && liquidPaisa > 0) {
      (liquidPaisa / avgDailyBurn).toInt().coerceIn(0, 999)
    } else if (liquidPaisa <= 0) {
      0
    } else {
      180
    }

    val cal = Calendar.getInstance()
    val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val currentDay = cal.get(Calendar.DAY_OF_MONTH)
    val daysRemaining = (maxDays - currentDay + 1).coerceAtLeast(1)

    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    val monthStartMillis = cal.timeInMillis

    val currentMonthExpenses = txList
      .filter { it.type == TransactionType.EXPENSE && it.dateMillis >= monthStartMillis }

    val dailySafeToSpend = if (liquidPaisa > 0) {
      (liquidPaisa / (daysRemaining * 2)).coerceAtLeast(50000L) // 500 PKR minimum reasonable cushion
    } else 0L

    val overspentList = mutableListOf<OverspentBudgetItem>()
    budgetList.forEach { b ->
      val spentForCat = currentMonthExpenses
        .filter { it.category.equals(b.category, ignoreCase = true) }
        .sumOf { it.amountPaisa }

      if (b.amountPaisa > 0) {
        val pct = ((spentForCat.toDouble() / b.amountPaisa) * 100).toInt()
        if (pct >= 80) {
          overspentList.add(
            OverspentBudgetItem(
              category = b.category,
              spentPaisa = spentForCat,
              budgetPaisa = b.amountPaisa,
              percentUsed = pct
            )
          )
        }
      }
    }

    val sevenDaysAhead = now + (7L * 24 * 3600 * 1000)
    val upcomingBills = recurList
      .filter { it.isActive && it.type == TransactionType.EXPENSE && it.nextExecutionDateMillis in now..sevenDaysAhead }
      .map { bill ->
        val daysRem = (((bill.nextExecutionDateMillis - now) / (24 * 3600 * 1000)).toInt()).coerceAtLeast(0)
        UpcomingBillItem(
          id = bill.id,
          title = bill.title,
          amountPaisa = bill.amountPaisa,
          daysRemaining = daysRem,
          dueDateMillis = bill.nextExecutionDateMillis,
          category = bill.category
        )
      }

    return FinancialHealthMetrics(
      liquidBalancePaisa = liquidPaisa,
      thirtyDayTotalExpensePaisa = expense30Days,
      averageDailyBurnPaisa = avgDailyBurn,
      cashRunwayDays = runwayDays,
      dailySafeToSpendPaisa = dailySafeToSpend,
      overspentBudgets = overspentList,
      upcomingBills = upcomingBills
    )
  }
}
