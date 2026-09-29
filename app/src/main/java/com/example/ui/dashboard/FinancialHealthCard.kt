package com.example.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.FinancialHealthMetrics
import com.example.domain.model.RunwayStatus
import com.example.domain.model.UpcomingBillItem
import com.example.ui.theme.AmberGlow200
import com.example.ui.theme.AmberGlow500
import com.example.ui.theme.AmberGlow900
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.PacificBlue500
import com.example.ui.theme.SkyBlue500
import com.example.ui.theme.StormyTeal500

@Composable
fun FinancialHealthCard(
  health: FinancialHealthMetrics,
  currency: String = "PKR",
  onOpenSmartSms: () -> Unit,
  onOpenSplitBill: () -> Unit,
  onOpenPaymentQr: () -> Unit,
  onPayBill: (UpcomingBillItem) -> Unit,
  modifier: Modifier = Modifier
) {
  var isExpanded by remember { mutableStateOf(false) }

  val runwayStatusColor = when (health.runwayHealthStatus) {
    RunwayStatus.EXCELLENT -> IncomeGreen
    RunwayStatus.HEALTHY -> PacificBlue500
    RunwayStatus.WARNING -> AmberGlow500
    RunwayStatus.CRITICAL -> ExpenseRed
  }

  val runwayStatusLabel = when (health.runwayHealthStatus) {
    RunwayStatus.EXCELLENT -> "Strong Runway"
    RunwayStatus.HEALTHY -> "Healthy"
    RunwayStatus.WARNING -> "Moderate Runway"
    RunwayStatus.CRITICAL -> "Low Buffer"
  }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("financial_health_card")
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      // Header: Health Title & Status Badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Speed,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp)
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "Cash Runway & Safe-to-Spend",
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp
            )
            Text(
              text = "Daily burn rate & intelligence",
              fontSize = 11.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = runwayStatusColor.copy(alpha = 0.15f)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(runwayStatusColor)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = runwayStatusLabel,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = runwayStatusColor
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // 2 Main Metric Blocks: Cash Runway & Daily Safe-to-Spend
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Cash Runway Block
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text("Cash Runway", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = "${health.cashRunwayDays} Days",
              fontSize = 18.sp,
              fontWeight = FontWeight.ExtraBold,
              color = runwayStatusColor
            )
            Text(
              text = "at $currency %,d/day".format(health.averageDailyBurnPaisa / 100),
              fontSize = 10.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        // Daily Safe-to-Spend Block
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text("Safe to Spend Today", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = "$currency %,d".format(health.dailySafeToSpendPaisa / 100),
              fontSize = 18.sp,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = "to maintain balance",
              fontSize = 10.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      // Overspend Alert (if any budget > 80%)
      if (health.overspentBudgets.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        health.overspentBudgets.take(2).forEach { budget ->
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (budget.percentUsed >= 100) ExpenseRed.copy(alpha = 0.12f) else AmberGlow900.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = if (budget.percentUsed >= 100) ExpenseRed else AmberGlow500,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${budget.category} budget at ${budget.percentUsed}% ($currency %,.0f / %,.0f)".format(
                  budget.spentPaisa / 100.0,
                  budget.budgetPaisa / 100.0
                ),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (budget.percentUsed >= 100) ExpenseRed else AmberGlow500
              )
            }
          }
        }
      }

      // Upcoming Bill Alert
      if (health.upcomingBills.isNotEmpty()) {
        Spacer(modifier = Modifier.height(6.dp))
        val nextBill = health.upcomingBills.first()
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Payment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${nextBill.title} due in ${nextBill.daysRemaining}d ($currency %,.0f)".format(nextBill.amountPaisa / 100.0),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
              )
            }
            TextButton(
              onClick = { onPayBill(nextBill) },
              modifier = Modifier.height(28.dp).testTag("pay_bill_btn_${nextBill.id}")
            ) {
              Text("Pay Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)

      // Quick Action Tools: Smart SMS, Split Bill, Raast QR
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Smart SMS Paste
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          modifier = Modifier
            .weight(1f)
            .clickable { onOpenSmartSms() }
            .testTag("quick_smart_sms_btn")
        ) {
          Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AmberGlow500, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Smart SMS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }

        // Split Bill
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          modifier = Modifier
            .weight(1f)
            .clickable { onOpenSplitBill() }
            .testTag("quick_split_bill_btn")
        ) {
          Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(Icons.Default.CallSplit, contentDescription = null, tint = PacificBlue500, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Split Bill", fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }

        // Raast QR
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          modifier = Modifier
            .weight(1f)
            .clickable { onOpenPaymentQr() }
            .testTag("quick_raast_qr_btn")
        ) {
          Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(Icons.Default.QrCode2, contentDescription = null, tint = StormyTeal500, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Raast QR", fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
