package com.example.domain.calculator

import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.AnnualMonthlyItem
import com.example.domain.model.AnnualSummaryData
import com.example.domain.model.CategoryBreakdownItem
import com.example.domain.model.MonthlyBudgetComparison
import com.example.domain.model.MonthlyComparisonData
import com.example.domain.model.MonthlySummary
import com.example.domain.model.TransactionType
import com.example.domain.model.YearMonthKey

object MonthlyFinancialCalculator {

  fun calculateMonthlySummary(
    yearMonth: YearMonthKey,
    allTransactions: List<TransactionEntity>,
    allAccounts: List<AccountEntity>,
    allBudgets: List<BudgetEntity>,
    sheetId: String? = null
  ): MonthlySummary {
    val startMillis = yearMonth.startMillis
    val endMillis = yearMonth.endMillis

    // Only active, non-deleted transactions for this month based on transaction dateMillis and optional sheetId
    val monthTxs = allTransactions.filter { tx ->
      !tx.isDeleted && tx.dateMillis in startMillis..endMillis && (sheetId == null || tx.sheetId == sheetId)
    }

    // 1. Total Income: SUM(all valid income transactions for selected month)
    val incomeTxs = monthTxs.filter { it.type == TransactionType.INCOME }
    val totalIncomePaisa = incomeTxs.sumOf { it.amountPaisa }

    // 2. Total Expenses: SUM(all valid expense transactions for selected month)
    val expenseTxs = monthTxs.filter { it.type == TransactionType.EXPENSE }
    val totalExpensesPaisa = expenseTxs.sumOf { it.amountPaisa }

    // Internal transfers are NEVER counted in income or expenses
    // Loan originations / repayments are handled through balance sheets, not distorted into income/expenses

    // 3. Monthly Saving: Total Income - Total Expenses
    val netSavingPaisa = totalIncomePaisa - totalExpensesPaisa

    // 4. Shortfall: max(Total Expenses - Total Income, 0)
    val shortfallPaisa = (totalExpensesPaisa - totalIncomePaisa).coerceAtLeast(0L)
    val isShortfall = totalExpensesPaisa > totalIncomePaisa

    // 5. Saving Percentage: ((Total Income - Total Expenses) / Total Income) * 100
    val savingPercentage: Double? = if (totalIncomePaisa > 0L) {
      (netSavingPaisa.toDouble() / totalIncomePaisa.toDouble()) * 100.0
    } else {
      null // No divide by zero
    }

    // 6. Starting Balance & Ending Balance
    // Starting Balance = Net Cash at the beginning of the month
    val activeAccounts = allAccounts.filter { !it.isArchived && !it.isDeleted }
    val openingAccountsPaisa = activeAccounts.sumOf { it.openingBalancePaisa }

    // Add all cash movements prior to this month's start
    val priorTxs = allTransactions.filter { !it.isDeleted && it.dateMillis < startMillis }
    var priorCashMovement = 0L
    for (tx in priorTxs) {
      when (tx.type) {
        TransactionType.INCOME -> priorCashMovement += tx.amountPaisa
        TransactionType.EXPENSE -> priorCashMovement -= tx.amountPaisa
        TransactionType.ASSET_SALE -> priorCashMovement += tx.amountPaisa
        TransactionType.ASSET_PURCHASE -> priorCashMovement -= tx.amountPaisa
        TransactionType.LOAN_RECEIVED -> priorCashMovement += tx.amountPaisa
        TransactionType.LOAN_GIVEN -> priorCashMovement -= tx.amountPaisa
        TransactionType.LOAN_REPAYMENT_RECEIVED -> priorCashMovement += tx.amountPaisa
        TransactionType.LOAN_REPAYMENT_PAID -> priorCashMovement -= tx.amountPaisa
        TransactionType.LIABILITY_PAYMENT -> priorCashMovement -= tx.amountPaisa
        TransactionType.ADJUSTMENT -> priorCashMovement += tx.amountPaisa
        TransactionType.TRANSFER -> { /* Internal transfers net out to 0 across accounts */ }
      }
    }
    val startingBalancePaisa = openingAccountsPaisa + priorCashMovement
    val endingBalancePaisa = startingBalancePaisa + totalIncomePaisa - totalExpensesPaisa

    // 7. Income Breakdown by Category & Source
    val salaryIncomePaisa = incomeTxs
      .filter { it.category.contains("salary", ignoreCase = true) }
      .sumOf { it.amountPaisa }

    val businessIncomePaisa = incomeTxs
      .filter { it.category.contains("business", ignoreCase = true) }
      .sumOf { it.amountPaisa }

    val freelanceIncomePaisa = incomeTxs
      .filter {
        it.category.contains("freelanc", ignoreCase = true) ||
            it.category.contains("earning", ignoreCase = true)
      }
      .sumOf { it.amountPaisa }

    val otherIncomePaisa = (totalIncomePaisa - salaryIncomePaisa - businessIncomePaisa - freelanceIncomePaisa).coerceAtLeast(0L)

    val incomeByCategory = incomeTxs
      .groupBy { it.category }
      .map { (cat, txList) ->
        val sum = txList.sumOf { it.amountPaisa }
        val pct = if (totalIncomePaisa > 0L) (sum.toDouble() / totalIncomePaisa.toDouble()) * 100.0 else 0.0
        CategoryBreakdownItem(
          category = cat,
          amountPaisa = sum,
          percentage = pct,
          transactionCount = txList.size
        )
      }
      .sortedByDescending { it.amountPaisa }

    val expensesByCategory = expenseTxs
      .groupBy { it.category }
      .map { (cat, txList) ->
        val sum = txList.sumOf { it.amountPaisa }
        val pct = if (totalExpensesPaisa > 0L) (sum.toDouble() / totalExpensesPaisa.toDouble()) * 100.0 else 0.0
        CategoryBreakdownItem(
          category = cat,
          amountPaisa = sum,
          percentage = pct,
          transactionCount = txList.size
        )
      }
      .sortedByDescending { it.amountPaisa }

    // 8. Monthly Budget Comparison
    val monthBudgets = allBudgets.filter { !it.isDeleted && it.monthYear == yearMonth.key }
    val budgetComparisons = monthBudgets.map { budget ->
      val spentPaisa = expenseTxs
        .filter { it.category.equals(budget.category, ignoreCase = true) }
        .sumOf { it.amountPaisa }
      val isOver = spentPaisa > budget.amountPaisa
      val overPaisa = if (isOver) spentPaisa - budget.amountPaisa else 0L
      val remaining = (budget.amountPaisa - spentPaisa).coerceAtLeast(0L)
      val progress = if (budget.amountPaisa > 0L) {
        (spentPaisa.toDouble() / budget.amountPaisa.toDouble()) * 100.0
      } else 0.0

      MonthlyBudgetComparison(
        category = budget.category,
        budgetPaisa = budget.amountPaisa,
        spentPaisa = spentPaisa,
        remainingPaisa = remaining,
        isOverBudget = isOver,
        overAmountPaisa = overPaisa,
        progressPercentage = progress
      )
    }

    return MonthlySummary(
      yearMonth = yearMonth,
      totalIncomePaisa = totalIncomePaisa,
      totalExpensesPaisa = totalExpensesPaisa,
      netSavingPaisa = netSavingPaisa,
      shortfallPaisa = shortfallPaisa,
      savingPercentage = savingPercentage,
      isShortfall = isShortfall,
      startingBalancePaisa = startingBalancePaisa,
      endingBalancePaisa = endingBalancePaisa,
      salaryIncomePaisa = salaryIncomePaisa,
      businessIncomePaisa = businessIncomePaisa,
      freelanceIncomePaisa = freelanceIncomePaisa,
      otherIncomePaisa = otherIncomePaisa,
      incomeByCategory = incomeByCategory,
      expensesByCategory = expensesByCategory,
      transactions = monthTxs.sortedByDescending { it.dateMillis },
      budgetComparisons = budgetComparisons
    )
  }

  fun calculateMonthlyComparison(
    currentMonth: YearMonthKey,
    allTransactions: List<TransactionEntity>,
    allAccounts: List<AccountEntity>,
    allBudgets: List<BudgetEntity>,
    sheetId: String? = null
  ): MonthlyComparisonData {
    val currentSummary = calculateMonthlySummary(currentMonth, allTransactions, allAccounts, allBudgets, sheetId)
    val prevMonthKey = currentMonth.previousMonth()
    val prevSummary = calculateMonthlySummary(prevMonthKey, allTransactions, allAccounts, allBudgets, sheetId)

    val incomeChange = currentSummary.totalIncomePaisa - prevSummary.totalIncomePaisa
    val expenseChange = currentSummary.totalExpensesPaisa - prevSummary.totalExpensesPaisa
    val savingChange = currentSummary.netSavingPaisa - prevSummary.netSavingPaisa

    return MonthlyComparisonData(
      currentMonth = currentMonth,
      currentIncomePaisa = currentSummary.totalIncomePaisa,
      currentExpensePaisa = currentSummary.totalExpensesPaisa,
      currentSavingPaisa = currentSummary.netSavingPaisa,
      previousMonth = prevMonthKey,
      previousIncomePaisa = prevSummary.totalIncomePaisa,
      previousExpensePaisa = prevSummary.totalExpensesPaisa,
      previousSavingPaisa = prevSummary.netSavingPaisa,
      incomeChangePaisa = incomeChange,
      expenseChangePaisa = expenseChange,
      savingChangePaisa = savingChange
    )
  }

  fun calculateAnnualSummary(
    year: Int,
    allTransactions: List<TransactionEntity>
  ): AnnualSummaryData {
    val months = (1..12).map { m ->
      val key = YearMonthKey(year, m)
      val monthTxs = allTransactions.filter { !it.isDeleted && it.dateMillis in key.startMillis..key.endMillis }
      val inc = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaisa }
      val exp = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaisa }
      val net = inc - exp
      val shortfall = (exp - inc).coerceAtLeast(0L)
      AnnualMonthlyItem(
        yearMonth = key,
        incomePaisa = inc,
        expensePaisa = exp,
        netSavingPaisa = net,
        shortfallPaisa = shortfall,
        isShortfall = exp > inc
      )
    }

    val totalAnnualInc = months.sumOf { it.incomePaisa }
    val totalAnnualExp = months.sumOf { it.expensePaisa }
    val totalAnnualSav = totalAnnualInc - totalAnnualExp
    val totalAnnualShortfall = (totalAnnualExp - totalAnnualInc).coerceAtLeast(0L)

    return AnnualSummaryData(
      year = year,
      months = months,
      totalAnnualIncomePaisa = totalAnnualInc,
      totalAnnualExpensesPaisa = totalAnnualExp,
      totalAnnualSavingPaisa = totalAnnualSav,
      totalAnnualShortfallPaisa = totalAnnualShortfall
    )
  }
}
