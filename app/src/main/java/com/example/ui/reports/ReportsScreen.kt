package com.example.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppStrings
import com.example.domain.model.formatCurrency
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldenrodAccentDark
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.SageGreenSecondary
import com.example.ui.viewmodel.HisabKitabViewModel

@Composable
fun ReportsScreen(
  viewModel: HisabKitabViewModel,
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
  val selectedMonth by viewModel.selectedReportYearMonth.collectAsStateWithLifecycle()
  val monthlySummary by viewModel.monthlySummary.collectAsStateWithLifecycle()
  val comparison by viewModel.monthlyComparison.collectAsStateWithLifecycle()
  val selectedSheetFilter by viewModel.selectedSheetFilter.collectAsStateWithLifecycle()
  val sheets by viewModel.sheets.collectAsStateWithLifecycle()
  val sheetSummaries by viewModel.sheetSummaries.collectAsStateWithLifecycle()

  val currency = userPrefs.currency
  val lang = userPrefs.language

  val activeSheetName = when (selectedSheetFilter) {
    null -> "All Sheets"
    "__GENERAL__" -> "General"
    else -> sheets.firstOrNull { it.id == selectedSheetFilter }?.name ?: "Sheet"
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("reports_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      Text(
        text = AppStrings.get("reports", lang),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = "Monthly Financial Summary & Balance Sheet ($activeSheetName)",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline
      )
    }

    // Sheets Horizontal Bar
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        val allSummary = sheetSummaries[null]
        FilterChip(
          selected = selectedSheetFilter == null,
          onClick = { viewModel.setSheetFilter(null) },
          label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("All Sheets")
              if (allSummary != null && allSummary.entriesCount > 0) {
                Spacer(modifier = Modifier.width(4.dp))
                val net = allSummary.netBalancePaisa
                val netColor = if (net >= 0) IncomeGreen else ExpenseRed
                val sign = if (net > 0) "+" else ""
                Text(
                  text = "($sign${formatCurrency(net, currency)})",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = netColor
                )
              }
            }
          }
        )

        val genSummary = sheetSummaries["__GENERAL__"]
        FilterChip(
          selected = selectedSheetFilter == "__GENERAL__",
          onClick = { viewModel.setSheetFilter("__GENERAL__") },
          label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("General")
              if (genSummary != null && genSummary.entriesCount > 0) {
                Spacer(modifier = Modifier.width(4.dp))
                val net = genSummary.netBalancePaisa
                val netColor = if (net >= 0) IncomeGreen else ExpenseRed
                val sign = if (net > 0) "+" else ""
                Text(
                  text = "($sign${formatCurrency(net, currency)})",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = netColor
                )
              }
            }
          }
        )

        sheets.forEach { sheet ->
          val sheetColor = try {
            Color(android.graphics.Color.parseColor(sheet.colorHex))
          } catch (_: Exception) {
            MaterialTheme.colorScheme.primary
          }
          val sSummary = sheetSummaries[sheet.id]
          FilterChip(
            selected = selectedSheetFilter == sheet.id,
            onClick = { viewModel.setSheetFilter(sheet.id) },
            label = {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(sheet.name)
                if (sSummary != null && sSummary.entriesCount > 0) {
                  Spacer(modifier = Modifier.width(4.dp))
                  val net = sSummary.netBalancePaisa
                  val netColor = if (net >= 0) IncomeGreen else ExpenseRed
                  val sign = if (net > 0) "+" else ""
                  Text(
                    text = "($sign${formatCurrency(net, currency)})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = netColor
                  )
                }
              }
            },
            leadingIcon = {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(sheetColor)
              )
            }
          )
        }
      }
    }

    // Month Selector Bar
    item {
      ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = { viewModel.previousReportMonth() },
            modifier = Modifier.testTag("btn_prev_month")
          ) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month")
          }

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = selectedMonth.getLocalizedName(lang),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Month-Wise Record",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.outline
            )
          }

          IconButton(
            onClick = { viewModel.nextReportMonth() },
            modifier = Modifier.testTag("btn_next_month")
          ) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Next Month")
          }
        }
      }
    }

    // Export Action Buttons
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Button(
          onClick = { viewModel.generateAndShareReport("Monthly_Financial_Statement_${selectedMonth.key}", preferWhatsApp = false) },
          modifier = Modifier.weight(1f).testTag("btn_export_pdf_reports")
        ) {
          Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Export PDF", fontSize = 13.sp)
        }
        OutlinedButton(
          onClick = { viewModel.generateAndShareReport("Monthly_Financial_Statement_${selectedMonth.key}", preferWhatsApp = true) },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = SageGreenSecondary),
          border = androidx.compose.foundation.BorderStroke(1.dp, SageGreenSecondary),
          modifier = Modifier.weight(1f).testTag("btn_share_whatsapp_reports")
        ) {
          Icon(Icons.Default.Share, contentDescription = null, tint = SageGreenSecondary, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Share WhatsApp", fontSize = 13.sp)
        }
      }
    }

    // PRIMARY GOAL: Monthly Financial Summary Card
    item {
      ElevatedCard(
        modifier = Modifier.fillMaxWidth().testTag("monthly_financial_summary_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Monthly Financial Position",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )

            // Surplus / Deficit Badge
            val isSaving = monthlySummary.netSavingPaisa >= 0
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (isSaving) IncomeGreen.copy(alpha = 0.15f) else ExpenseRed.copy(alpha = 0.15f)
            ) {
              Text(
                text = if (isSaving) "Surplus" else "Shortfall",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isSaving) IncomeGreen else ExpenseRed
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Income vs Expense Summary
          ReportLineItem(
            label = "Total Income",
            amountPaisa = monthlySummary.totalIncomePaisa,
            currency = currency,
            color = IncomeGreen
          )
          Spacer(modifier = Modifier.height(6.dp))
          ReportLineItem(
            label = "Total Expenses",
            amountPaisa = monthlySummary.totalExpensesPaisa,
            currency = currency,
            color = ExpenseRed
          )

          Spacer(modifier = Modifier.height(10.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(1.dp)
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
          )
          Spacer(modifier = Modifier.height(10.dp))

          // Total Money Saved or Shortfall
          if (monthlySummary.netSavingPaisa >= 0) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text("Total Money Saved", fontWeight = FontWeight.Bold)
              Text(
                formatCurrency(monthlySummary.netSavingPaisa, currency),
                fontWeight = FontWeight.ExtraBold,
                color = IncomeGreen
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text("Total Money Short / Deficit", fontWeight = FontWeight.Bold)
              Text(
                "- " + formatCurrency(monthlySummary.shortfallPaisa, currency),
                fontWeight = FontWeight.ExtraBold,
                color = ExpenseRed
              )
            }
          }

          // Savings Percentage
          monthlySummary.savingPercentage?.let { pct ->
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                "Savings Rate",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                String.format("%.1f%%", pct),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = if (pct >= 0) IncomeGreen else ExpenseRed
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(1.dp)
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
          )
          Spacer(modifier = Modifier.height(12.dp))

          // Starting Balance -> Ending Balance
          ReportLineItem(
            label = "Opening Cash Position",
            amountPaisa = monthlySummary.startingBalancePaisa,
            currency = currency
          )
          ReportLineItem(
            label = "Closing Cash Position",
            amountPaisa = monthlySummary.endingBalancePaisa,
            currency = currency,
            color = EmeraldPrimary
          )
        }
      }
    }

    // Income Sources Breakdown
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text(
            "Income Sources Breakdown",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(12.dp))

          ReportLineItem("Salary Income", monthlySummary.salaryIncomePaisa, currency, IncomeGreen)
          ReportLineItem("Business Income", monthlySummary.businessIncomePaisa, currency, IncomeGreen)
          ReportLineItem("Freelance / Earnings", monthlySummary.freelanceIncomePaisa, currency, IncomeGreen)
          ReportLineItem("Other Income", monthlySummary.otherIncomePaisa, currency, IncomeGreen)

          Spacer(modifier = Modifier.height(8.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(1.dp)
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
          )
          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("Total Monthly Income", fontWeight = FontWeight.Bold)
            Text(
              formatCurrency(monthlySummary.totalIncomePaisa, currency),
              fontWeight = FontWeight.Bold,
              color = IncomeGreen
            )
          }
        }
      }
    }

    // Month-over-Month Comparison Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text(
            "Month-over-Month Comparison (vs ${comparison.previousMonth.getShortName(lang)})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(12.dp))

          ComparisonRow(
            label = "Income Change",
            changePaisa = comparison.incomeChangePaisa,
            currency = currency,
            higherIsBetter = true
          )
          Spacer(modifier = Modifier.height(6.dp))
          ComparisonRow(
            label = "Expense Change",
            changePaisa = comparison.expenseChangePaisa,
            currency = currency,
            higherIsBetter = false
          )
          Spacer(modifier = Modifier.height(6.dp))
          ComparisonRow(
            label = "Net Saving Change",
            changePaisa = comparison.savingChangePaisa,
            currency = currency,
            higherIsBetter = true
          )
        }
      }
    }

    // Expense Categorization for Selected Month
    if (monthlySummary.expensesByCategory.isNotEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              "Top Expense Categories (${selectedMonth.getShortName(lang)})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            monthlySummary.expensesByCategory.forEach { cat ->
              Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(cat.category, style = MaterialTheme.typography.bodyMedium)
                  Text(
                    "${formatCurrency(cat.amountPaisa, currency)} (${cat.percentage.toInt()}%)",
                    fontWeight = FontWeight.Bold,
                    color = ExpenseRed
                  )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                  progress = { (cat.percentage / 100f).toFloat().coerceIn(0f, 1f) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                  color = ExpenseRed,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
              }
            }
          }
        }
      }
    }

    // Balance Sheet & Net Worth (Lifetime)
    item {
      ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text(
            "Balance Sheet & Net Worth",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(14.dp))

          Text("ASSETS", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(6.dp))
          ReportLineItem(label = "Cash & Bank Liquidity", amountPaisa = metrics.totalBalancePaisa, currency = currency)
          ReportLineItem(label = "Receivables (Owed to You)", amountPaisa = metrics.totalReceivablesPaisa, currency = currency)
          ReportLineItem(label = "Other Physical Assets", amountPaisa = (metrics.totalAssetsPaisa - metrics.totalBalancePaisa - metrics.totalReceivablesPaisa), currency = currency)

          Spacer(modifier = Modifier.height(6.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total Assets", fontWeight = FontWeight.SemiBold)
            Text(formatCurrency(metrics.totalAssetsPaisa, currency), fontWeight = FontWeight.Bold, color = EmeraldPrimary)
          }

          Spacer(modifier = Modifier.height(14.dp))
          Text("LIABILITIES", style = MaterialTheme.typography.labelMedium, color = GoldenrodAccentDark, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(6.dp))
          ReportLineItem(label = "Payables & Borrowings (You Owe)", amountPaisa = metrics.totalPayablesPaisa, currency = currency)
          ReportLineItem(label = "Other Liabilities", amountPaisa = (metrics.totalLiabilitiesPaisa - metrics.totalPayablesPaisa), currency = currency)

          Spacer(modifier = Modifier.height(6.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total Liabilities", fontWeight = FontWeight.SemiBold)
            Text(formatCurrency(metrics.totalLiabilitiesPaisa, currency), fontWeight = FontWeight.Bold, color = GoldenrodAccentDark)
          }

          Spacer(modifier = Modifier.height(12.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(1.dp)
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
          )
          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("Estimated Net Worth", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
            Text(
              formatCurrency(metrics.estimatedNetWorthPaisa, currency),
              fontWeight = FontWeight.ExtraBold,
              style = MaterialTheme.typography.titleMedium,
              color = EmeraldPrimary
            )
          }
        }
      }
    }
  }
}

@Composable
fun ComparisonRow(
  label: String,
  changePaisa: Long,
  currency: String,
  higherIsBetter: Boolean
) {
  val isPositive = changePaisa >= 0
  val isGood = if (higherIsBetter) isPositive else !isPositive
  val color = if (isGood) IncomeGreen else ExpenseRed

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = if (isPositive) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
        contentDescription = null,
        tint = color,
        modifier = Modifier.size(16.dp)
      )
      Spacer(modifier = Modifier.width(4.dp))
      val sign = if (isPositive) "+" else ""
      Text(
        text = sign + formatCurrency(changePaisa, currency),
        fontWeight = FontWeight.Bold,
        color = color,
        style = MaterialTheme.typography.bodyMedium
      )
    }
  }
}

@Composable
fun ReportLineItem(
  label: String,
  amountPaisa: Long,
  currency: String,
  color: Color = MaterialTheme.colorScheme.onSurface
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
      formatCurrency(amountPaisa, currency),
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Medium,
      color = color
    )
  }
}

