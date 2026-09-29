package com.example.ui.more.recurring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.FinancialCategories
import com.example.domain.model.TransactionType
import com.example.domain.model.formatCurrency
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.HisabKitabViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(
  viewModel: HisabKitabViewModel,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val recurringList by viewModel.recurringTransactions.collectAsStateWithLifecycle()
  val accounts by viewModel.accounts.collectAsStateWithLifecycle()
  var showAddDialog by remember { mutableStateOf(false) }

  val currency = userPrefs.currency

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("recurring_screen"),
    topBar = {
      TopAppBar(
        title = { Text("Recurring Transactions") },
        navigationIcon = {
          IconButton(onClick = onBackClick) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        }
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddDialog = true },
        containerColor = MaterialTheme.colorScheme.primary
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add Recurring", tint = Color.White)
      }
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
      contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (recurringList.isEmpty()) {
        item {
          Text(
            "No recurring transactions. Set up repeating electricity bills, house rent, subscriptions, or salary deposits by tapping '+'.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(vertical = 16.dp)
          )
        }
      } else {
        items(recurringList, key = { it.id }) { item ->
          Surface(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  "${item.category} • ${item.frequency.lowercase().replaceFirstChar { it.uppercase() }}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.outline
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  formatCurrency(item.amountPaisa, currency),
                  fontWeight = FontWeight.Bold,
                  color = if (item.type == TransactionType.INCOME) IncomeGreen else ExpenseRed
                )
              }

              Switch(
                checked = item.isActive,
                onCheckedChange = { viewModel.toggleRecurring(item) }
              )

              IconButton(onClick = { viewModel.deleteRecurring(item.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AddRecurringDialog(
      currency = currency,
      onDismiss = { showAddDialog = false },
      onSave = { title, amount, type, freq, cat, srcAcc ->
        viewModel.addRecurring(title, amount, type, freq, cat, srcAcc)
        showAddDialog = false
      }
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecurringDialog(
  currency: String,
  onDismiss: () -> Unit,
  onSave: (title: String, amount: Long, type: TransactionType, freq: String, category: String, srcAcc: Long?) -> Unit
) {
  var title by remember { mutableStateOf("") }
  var amountInput by remember { mutableStateOf("") }
  var isExpense by remember { mutableStateOf(true) }
  var frequency by remember { mutableStateOf("MONTHLY") }
  var category by remember { mutableStateOf(FinancialCategories.defaultExpenseCategories.first()) }
  var freqExpanded by remember { mutableStateOf(false) }

  val frequencies = listOf("DAILY", "WEEKLY", "MONTHLY", "YEARLY")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Recurring Entry", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Title (e.g. Internet Bill)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = amountInput,
          onValueChange = { amountInput = it },
          label = { Text("Amount ($currency)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        ExposedDropdownMenuBox(
          expanded = freqExpanded,
          onExpandedChange = { freqExpanded = !freqExpanded }
        ) {
          OutlinedTextField(
            value = frequency,
            onValueChange = {},
            readOnly = true,
            label = { Text("Frequency") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = freqExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
          )
          ExposedDropdownMenu(expanded = freqExpanded, onDismissRequest = { freqExpanded = false }) {
            frequencies.forEach { freq ->
              DropdownMenuItem(text = { Text(freq) }, onClick = { frequency = freq; freqExpanded = false })
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = (amountInput.toDoubleOrNull() ?: 0.0) * 100
          if (title.isNotBlank() && parsed > 0) {
            onSave(title, parsed.toLong(), if (isExpense) TransactionType.EXPENSE else TransactionType.INCOME, frequency, category, null)
          }
        }
      ) {
        Text("Save Recurring")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
