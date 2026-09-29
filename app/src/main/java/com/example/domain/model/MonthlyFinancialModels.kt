package com.example.domain.model

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.TransactionEntity
import java.util.Calendar

data class YearMonthKey(val year: Int, val month: Int) : Comparable<YearMonthKey> {
  // month is 1-indexed (1 = January, 12 = December)

  val key: String get() = String.format("%04d-%02d", year, month)

  fun getLocalizedName(language: AppLanguage): String {
    val englishMonths = listOf(
      "January", "February", "March", "April", "May", "June",
      "July", "August", "September", "October", "November", "December"
    )
    val urduMonths = listOf(
      "جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون",
      "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر"
    )
    val arabicMonths = listOf(
      "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
      "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    val monthIndex = (month - 1).coerceIn(0, 11)
    val monthName = when (language) {
      AppLanguage.URDU -> urduMonths[monthIndex]
      AppLanguage.ARABIC -> arabicMonths[monthIndex]
      AppLanguage.ROMAN_URDU, AppLanguage.ENGLISH -> englishMonths[monthIndex]
    }
    return "$monthName $year"
  }

  fun getShortName(language: AppLanguage): String {
    val englishShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val urduMonths = listOf(
      "جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون",
      "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر"
    )
    val arabicShort = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
    val monthIndex = (month - 1).coerceIn(0, 11)
    return when (language) {
      AppLanguage.URDU -> urduMonths[monthIndex]
      AppLanguage.ARABIC -> arabicShort[monthIndex]
      AppLanguage.ROMAN_URDU, AppLanguage.ENGLISH -> englishShort[monthIndex]
    }
  }

  val startMillis: Long
    get() {
      val cal = Calendar.getInstance()
      cal.set(Calendar.YEAR, year)
      cal.set(Calendar.MONTH, month - 1)
      cal.set(Calendar.DAY_OF_MONTH, 1)
      cal.set(Calendar.HOUR_OF_DAY, 0)
      cal.set(Calendar.MINUTE, 0)
      cal.set(Calendar.SECOND, 0)
      cal.set(Calendar.MILLISECOND, 0)
      return cal.timeInMillis
    }

  val endMillis: Long
    get() {
      val cal = Calendar.getInstance()
      cal.set(Calendar.YEAR, year)
      cal.set(Calendar.MONTH, month - 1)
      cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
      cal.set(Calendar.HOUR_OF_DAY, 23)
      cal.set(Calendar.MINUTE, 59)
      cal.set(Calendar.SECOND, 59)
      cal.set(Calendar.MILLISECOND, 999)
      return cal.timeInMillis
    }

  fun previousMonth(): YearMonthKey {
    return if (month == 1) {
      YearMonthKey(year - 1, 12)
    } else {
      YearMonthKey(year, month - 1)
    }
  }

  fun nextMonth(): YearMonthKey {
    return if (month == 12) {
      YearMonthKey(year + 1, 1)
    } else {
      YearMonthKey(year, month + 1)
    }
  }

  override fun compareTo(other: YearMonthKey): Int {
    return if (year != other.year) {
      year.compareTo(other.year)
    } else {
      month.compareTo(other.month)
    }
  }

  companion object {
    fun current(): YearMonthKey {
      val cal = Calendar.getInstance()
      return YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun fromMillis(millis: Long): YearMonthKey {
      val cal = Calendar.getInstance()
      cal.timeInMillis = millis
      return YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun fromKey(key: String): YearMonthKey? {
      val parts = key.split("-")
      if (parts.size != 2) return null
      val y = parts[0].toIntOrNull() ?: return null
      val m = parts[1].toIntOrNull() ?: return null
      return YearMonthKey(y, m)
    }
  }
}

data class CategoryBreakdownItem(
  val category: String,
  val amountPaisa: Long,
  val percentage: Double,
  val transactionCount: Int
)

data class MonthlyBudgetComparison(
  val category: String,
  val budgetPaisa: Long,
  val spentPaisa: Long,
  val remainingPaisa: Long,
  val isOverBudget: Boolean,
  val overAmountPaisa: Long,
  val progressPercentage: Double
)

data class MonthlySummary(
  val yearMonth: YearMonthKey,
  val totalIncomePaisa: Long,
  val totalExpensesPaisa: Long,
  val netSavingPaisa: Long, // totalIncome - totalExpenses
  val shortfallPaisa: Long, // max(totalExpenses - totalIncome, 0)
  val savingPercentage: Double?, // null if totalIncome == 0
  val isShortfall: Boolean,
  val startingBalancePaisa: Long,
  val endingBalancePaisa: Long,
  val salaryIncomePaisa: Long,
  val businessIncomePaisa: Long,
  val freelanceIncomePaisa: Long,
  val otherIncomePaisa: Long,
  val incomeByCategory: List<CategoryBreakdownItem>,
  val expensesByCategory: List<CategoryBreakdownItem>,
  val transactions: List<TransactionEntity>,
  val budgetComparisons: List<MonthlyBudgetComparison>
)

data class MonthlyComparisonData(
  val currentMonth: YearMonthKey,
  val currentIncomePaisa: Long,
  val currentExpensePaisa: Long,
  val currentSavingPaisa: Long,
  val previousMonth: YearMonthKey,
  val previousIncomePaisa: Long,
  val previousExpensePaisa: Long,
  val previousSavingPaisa: Long,
  val incomeChangePaisa: Long,
  val expenseChangePaisa: Long,
  val savingChangePaisa: Long
)

data class AnnualMonthlyItem(
  val yearMonth: YearMonthKey,
  val incomePaisa: Long,
  val expensePaisa: Long,
  val netSavingPaisa: Long,
  val shortfallPaisa: Long,
  val isShortfall: Boolean
)

data class AnnualSummaryData(
  val year: Int,
  val months: List<AnnualMonthlyItem>,
  val totalAnnualIncomePaisa: Long,
  val totalAnnualExpensesPaisa: Long,
  val totalAnnualSavingPaisa: Long,
  val totalAnnualShortfallPaisa: Long
)
