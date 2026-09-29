package com.example.domain.model

data class FinancialHealthMetrics(
  val liquidBalancePaisa: Long = 0L,
  val thirtyDayTotalExpensePaisa: Long = 0L,
  val averageDailyBurnPaisa: Long = 0L,
  val cashRunwayDays: Int = 0,
  val dailySafeToSpendPaisa: Long = 0L,
  val overspentBudgets: List<OverspentBudgetItem> = emptyList(),
  val upcomingBills: List<UpcomingBillItem> = emptyList()
) {
  val runwayHealthStatus: RunwayStatus
    get() = when {
      cashRunwayDays >= 60 -> RunwayStatus.EXCELLENT
      cashRunwayDays >= 30 -> RunwayStatus.HEALTHY
      cashRunwayDays >= 14 -> RunwayStatus.WARNING
      else -> RunwayStatus.CRITICAL
    }
}

enum class RunwayStatus {
  EXCELLENT,
  HEALTHY,
  WARNING,
  CRITICAL
}

data class OverspentBudgetItem(
  val category: String,
  val spentPaisa: Long,
  val budgetPaisa: Long,
  val percentUsed: Int
)

data class UpcomingBillItem(
  val id: Long,
  val title: String,
  val amountPaisa: Long,
  val daysRemaining: Int,
  val dueDateMillis: Long,
  val category: String
)
