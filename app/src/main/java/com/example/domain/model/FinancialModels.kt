package com.example.domain.model

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TransactionType(val displayName: String, val isDoubleEntryTransfer: Boolean = false) {
  INCOME("Income"),
  EXPENSE("Expense"),
  TRANSFER("Account Transfer", true),
  LOAN_GIVEN("Loan Given (Receivable)"),
  LOAN_RECEIVED("Loan Received (Payable)"),
  LOAN_REPAYMENT_RECEIVED("Loan Repayment Received"),
  LOAN_REPAYMENT_PAID("Loan Repayment Paid"),
  ASSET_PURCHASE("Asset Purchase"),
  ASSET_SALE("Asset Sale"),
  LIABILITY_PAYMENT("Liability Payment"),
  ADJUSTMENT("Balance Adjustment")
}

enum class AccountType(val displayName: String) {
  CASH("Cash in Hand"),
  BANK("Bank Account"),
  MOBILE_WALLET("Mobile Wallet (JazzCash/Easypaisa/SadaPay)"),
  SAVINGS("Savings Account"),
  CREDIT_CARD("Credit Card"),
  INVESTMENT("Investment Account"),
  OTHER("Other Account")
}

enum class LoanType(val displayName: String) {
  GIVEN("Money Lent (Receivable)"),
  RECEIVED("Money Borrowed (Payable)")
}

enum class LoanStatus {
  ACTIVE,
  REPAID,
  OVERDUE,
  CANCELLED
}

enum class DateFilter(val label: String) {
  TODAY("Today"),
  THIS_WEEK("This Week"),
  THIS_MONTH("This Month"),
  LAST_MONTH("Last Month"),
  THIS_YEAR("This Year"),
  ALL_TIME("All Time")
}

object FinancialCategories {
  val defaultIncomeCategories = listOf(
    "Salary",
    "Freelancing",
    "Business Profit",
    "Rental Income",
    "Investment Returns",
    "Bonus",
    "Gifts",
    "Other Income"
  )

  val defaultExpenseCategories = listOf(
    "Food & Dining",
    "Groceries",
    "Rent",
    "Utilities",
    "Electricity Bill",
    "Gas Bill",
    "Internet & WiFi",
    "Mobile Load/Bills",
    "Transportation & Fuel",
    "Shopping & Clothing",
    "Healthcare & Medicines",
    "Education & School",
    "Family & Kids",
    "Entertainment",
    "Charity & Sadqah",
    "Business Expense",
    "Miscellaneous"
  )
}

fun formatCurrency(amountPaisa: Long, currency: String = "PKR"): String {
  val absPaisa = Math.abs(amountPaisa)
  val rupees = absPaisa / 100
  val paisas = absPaisa % 100
  val formattedNumber = NumberFormat.getNumberInstance(Locale.US).format(rupees)
  val sign = if (amountPaisa < 0) "-" else ""
  val symbol = when (currency.uppercase()) {
    "PKR" -> "Rs."
    "USD" -> "$"
    "EUR" -> "€"
    "GBP" -> "£"
    "SAR" -> "SAR"
    "AED" -> "AED"
    "INR" -> "₹"
    "CAD" -> "CA$"
    else -> currency
  }
  return "$sign$symbol $formattedNumber.${paisas.toString().padStart(2, '0')}"
}

fun formatDate(millis: Long, pattern: String = "dd MMM yyyy"): String {
  val sdf = SimpleDateFormat(pattern, Locale.getDefault())
  return sdf.format(Date(millis))
}

fun formatDateTime(millis: Long): String {
  val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
  return sdf.format(Date(millis))
}

data class SheetFinancialSummary(
  val sheetId: String? = null,
  val name: String = "",
  val entriesCount: Int = 0,
  val totalIncomePaisa: Long = 0L,
  val totalExpensePaisa: Long = 0L,
  val netBalancePaisa: Long = 0L
)

