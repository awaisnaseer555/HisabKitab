package com.example.ui.more.loans

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.LoanEntity
import com.example.domain.model.LoanStatus
import com.example.domain.model.LoanType
import com.example.domain.model.formatCurrency
import com.example.domain.model.formatDate
import com.example.ui.dialogs.AddLoanDialog
import com.example.ui.dialogs.RecordPaymentDialog
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.HisabKitabViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoansScreen(
  viewModel: HisabKitabViewModel,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val loans by viewModel.loans.collectAsStateWithLifecycle()
  val accounts by viewModel.accounts.collectAsStateWithLifecycle()

  var selectedTabIndex by remember { mutableIntStateOf(0) } // 0: Given, 1: Received
  var showAddLoanDialog by remember { mutableStateOf(false) }
  var loanToRepay by remember { mutableStateOf<LoanEntity?>(null) }

  val currency = userPrefs.currency

  val displayedLoans = loans.filter {
    if (selectedTabIndex == 0) it.type == LoanType.GIVEN else it.type == LoanType.RECEIVED
  }

  val totalGivenRemaining = loans.filter { it.type == LoanType.GIVEN && it.status == LoanStatus.ACTIVE }
    .sumOf { it.remainingPaisa }
  val totalReceivedRemaining = loans.filter { it.type == LoanType.RECEIVED && it.status == LoanStatus.ACTIVE }
    .sumOf { it.remainingPaisa }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("loans_screen"),
    topBar = {
      TopAppBar(
        title = { Text("Loans (Qarz Management)") },
        navigationIcon = {
          IconButton(onClick = onBackClick) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        }
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddLoanDialog = true },
        containerColor = MaterialTheme.colorScheme.primary
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add Loan", tint = Color.White)
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      TabRow(selectedTabIndex = selectedTabIndex) {
        Tab(
          selected = selectedTabIndex == 0,
          onClick = { selectedTabIndex = 0 },
          text = { Text("Given (Receivable)") }
        )
        Tab(
          selected = selectedTabIndex == 1,
          onClick = { selectedTabIndex = 1 },
          text = { Text("Received (Payable)") }
        )
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                if (selectedTabIndex == 0) "Total Active Money Lent" else "Total Active Money Borrowed",
                style = MaterialTheme.typography.labelSmall
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                formatCurrency(if (selectedTabIndex == 0) totalGivenRemaining else totalReceivedRemaining, currency),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (selectedTabIndex == 0) IncomeGreen else ExpenseRed
              )
            }
          }
        }

        if (displayedLoans.isEmpty()) {
          item {
            Text(
              "No loans recorded in this category. Tap '+' to create a loan contract.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.outline,
              modifier = Modifier.padding(vertical = 16.dp)
            )
          }
        } else {
          items(displayedLoans, key = { it.id }) { loan ->
            LoanItemCard(
              loan = loan,
              currency = currency,
              onRecordPayment = { loanToRepay = loan },
              onDelete = { viewModel.deleteLoan(loan.id) }
            )
          }
        }
      }
    }
  }

  if (showAddLoanDialog) {
    AddLoanDialog(
      accounts = accounts,
      currency = currency,
      onDismiss = { showAddLoanDialog = false },
      onSave = { personName, type, amountPaisa, linkedAccountId, notes ->
        viewModel.addLoan(null, personName, type, amountPaisa, linkedAccountId, notes = notes)
        showAddLoanDialog = false
      }
    )
  }

  if (loanToRepay != null) {
    RecordPaymentDialog(
      loan = loanToRepay!!,
      accounts = accounts,
      currency = currency,
      onDismiss = { loanToRepay = null },
      onRecord = { amountPaisa, accountId, notes ->
        viewModel.recordLoanRepayment(loanToRepay!!, amountPaisa, accountId, notes)
        loanToRepay = null
      }
    )
  }
}

@Composable
fun LoanItemCard(
  loan: LoanEntity,
  currency: String,
  onRecordPayment: () -> Unit,
  onDelete: () -> Unit
) {
  val isRepaid = loan.status == LoanStatus.REPAID
  val badgeColor = if (isRepaid) IncomeGreen else GoldAccent

  Surface(
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(loan.personName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text("Due: ${formatDate(loan.dueDateMillis)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(badgeColor.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(loan.status.name, color = badgeColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text("Principal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
          Text(formatCurrency(loan.principalPaisa, currency), fontWeight = FontWeight.SemiBold)
        }
        Column(horizontalAlignment = Alignment.End) {
          Text("Remaining Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
          Text(
            formatCurrency(loan.remainingPaisa, currency),
            fontWeight = FontWeight.Bold,
            color = if (loan.type == LoanType.GIVEN) IncomeGreen else ExpenseRed
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(onClick = onDelete) {
          Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.outline)
        }
        if (!isRepaid) {
          Spacer(modifier = Modifier.width(8.dp))
          Button(onClick = onRecordPayment) {
            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Record Payment", fontSize = 12.sp)
          }
        }
      }
    }
  }
}
