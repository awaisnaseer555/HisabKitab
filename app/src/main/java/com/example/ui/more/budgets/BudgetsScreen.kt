package com.example.ui.more.budgets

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.example.data.local.entity.BudgetEntity
import com.example.domain.model.FinancialCategories
import com.example.domain.model.TransactionType
import com.example.domain.model.formatCurrency
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.HisabKitabViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
  viewModel: HisabKitabViewModel,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val budgets by viewModel.budgets.collectAsStateWithLifecycle()
  val transactions by viewModel.transactions.collectAsStateWithLifecycle()
  var showAddDialog by remember { mutableStateOf(false) }

  val currency = userPrefs.currency

  // Calculate actual spending per category in current month
  val (startMonth, endMonth) = HisabKitabViewModel.getDateRangeForFilter(com.example.domain.model.DateFilter.THIS_MONTH)
  val categorySpendingMap = transactions
    .filter { it.type == TransactionType.EXPENSE && it.dateMillis in startMonth..endMonth }
    .groupBy { it.category }
    .mapValues { (_, list) -> list.sumOf { it.amountPaisa } }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("budgets_screen"),
    topBar = {
      TopAppBar(
        title = { Text("Monthly Budgets") },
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
        Icon(Icons.Default.Add, contentDescription = "Add Budget", tint = Color.White)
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
      if (budgets.isEmpty()) {
        item {
          Text(
            "No budgets set for this month. Tap '+' to set a spending limit for categories.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(vertical = 16.dp)
          )
        }
      } else {
        items(budgets, key = { it.id }) { budget ->
          val actualSpent = categorySpendingMap[budget.category] ?: 0L
          val percent = if (budget.amountPaisa > 0) (actualSpent.toFloat() / budget.amountPaisa) else 0f
          val isExceeded = actualSpent > budget.amountPaisa
          val isNearLimit = percent >= 0.8f && !isExceeded

          Surface(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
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
                  Text(budget.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text("Category: ${budget.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
                IconButton(onClick = { viewModel.deleteBudget(budget.id) }) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  "Spent: ${formatCurrency(actualSpent, currency)}",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isExceeded) ExpenseRed else MaterialTheme.colorScheme.onSurface
                )
                Text(
                  "Budget: ${formatCurrency(budget.amountPaisa, currency)}",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold
                )
              }

              Spacer(modifier = Modifier.height(6.dp))

              LinearProgressIndicator(
                progress = { percent.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = if (isExceeded) ExpenseRed else if (isNearLimit) GoldAccent else IncomeGreen,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
              )

              if (isExceeded || isNearLimit) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (isExceeded) ExpenseRed else GoldAccent,
                    modifier = Modifier.size(16.dp)
                  )
                  Text(
                    text = if (isExceeded) " Budget exceeded by ${formatCurrency(actualSpent - budget.amountPaisa, currency)}!" else " Alert: ${ (percent * 100).toInt() }% of budget reached!",
                    color = if (isExceeded) ExpenseRed else GoldAccent,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AddBudgetDialog(
      currency = currency,
      onDismiss = { showAddDialog = false },
      onSave = { name, cat, amountPaisa ->
        viewModel.addBudget(name, cat, amountPaisa)
        showAddDialog = false
      }
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBudgetDialog(
  currency: String,
  onDismiss: () -> Unit,
  onSave: (name: String, category: String, amountPaisa: Long) -> Unit
) {
  var name by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(FinancialCategories.defaultExpenseCategories.first()) }
  var amountInput by remember { mutableStateOf("") }
  var expanded by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Category Budget", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Budget Title (e.g. Monthly Dining)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        ExposedDropdownMenuBox(
          expanded = expanded,
          onExpandedChange = { expanded = !expanded }
        ) {
          OutlinedTextField(
            value = selectedCategory,
            onValueChange = {},
            readOnly = true,
            label = { Text("Category") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
          )
          ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FinancialCategories.defaultExpenseCategories.forEach { cat ->
              DropdownMenuItem(text = { Text(cat) }, onClick = { selectedCategory = cat; expanded = false })
            }
          }
        }

        OutlinedTextField(
          value = amountInput,
          onValueChange = { amountInput = it },
          label = { Text("Monthly Limit ($currency)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = amountInput.toDoubleOrNull() ?: 0.0
          if (parsed > 0) {
            onSave(if (name.isBlank()) "$selectedCategory Budget" else name, selectedCategory, (parsed * 100).toLong())
          }
        }
      ) {
        Text("Save Budget")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
