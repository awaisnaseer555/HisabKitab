package com.example.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.RecordSheetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.AppStrings
import com.example.domain.model.SheetFinancialSummary
import com.example.domain.model.TransactionType
import com.example.domain.model.formatCurrency
import com.example.ui.dashboard.TransactionItemRow
import com.example.ui.dialogs.CreateOrEditSheetDialog
import com.example.ui.dialogs.DeleteSheetDialog
import com.example.ui.dialogs.EditTransactionDialog
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.HisabKitabViewModel
import com.example.ui.viewmodel.TransactionSortOrder

@Composable
fun TransactionsScreen(
  viewModel: HisabKitabViewModel,
  onAddTransactionClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val filteredTransactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val selectedType by viewModel.selectedTypeFilter.collectAsStateWithLifecycle()
  val sheets by viewModel.sheets.collectAsStateWithLifecycle()
  val sheetSummaries by viewModel.sheetSummaries.collectAsStateWithLifecycle()
  val selectedSheetFilter by viewModel.selectedSheetFilter.collectAsStateWithLifecycle()
  val sortOrder by viewModel.transactionSortOrder.collectAsStateWithLifecycle()
  val accounts by viewModel.accounts.collectAsStateWithLifecycle()

  val currency = userPrefs.currency
  val lang = userPrefs.language

  var showCreateSheetDialog by remember { mutableStateOf(false) }
  var sheetToEdit by remember { mutableStateOf<RecordSheetEntity?>(null) }
  var sheetToDelete by remember { mutableStateOf<RecordSheetEntity?>(null) }
  var transactionToEdit by remember { mutableStateOf<TransactionEntity?>(null) }

  val totalIncome = filteredTransactions
    .filter { it.type == TransactionType.INCOME }
    .sumOf { it.amountPaisa }

  val totalExpense = filteredTransactions
    .filter { it.type == TransactionType.EXPENSE }
    .sumOf { it.amountPaisa }

  val currentActiveSheet = sheets.firstOrNull { it.id == selectedSheetFilter }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("transactions_screen"),
    floatingActionButton = {
      FloatingActionButton(
        onClick = onAddTransactionClick,
        containerColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("fab_add_transaction")
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add Transaction", tint = Color.White)
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp)
    ) {
      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = AppStrings.get("transactions", lang),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold
        )

        TextButton(onClick = { showCreateSheetDialog = true }) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("New Sheet", fontWeight = FontWeight.SemiBold)
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Record Sheets Horizontal Bar with balance indicators
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // All Sheets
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
          },
          leadingIcon = {
            Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
          }
        )

        // General (No Sheet)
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

        // Custom Sheets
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

      // Financial Summary & Management Card for the Active Sheet
      val activeSheetSummary = sheetSummaries[selectedSheetFilter]
      if (activeSheetSummary != null) {
        Spacer(modifier = Modifier.height(8.dp))
        ElevatedCard(
          modifier = Modifier.fillMaxWidth().testTag("sheet_financial_summary_card"),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
          )
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            // Sheet Header Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (currentActiveSheet != null) {
                  val color = try {
                    Color(android.graphics.Color.parseColor(currentActiveSheet.colorHex))
                  } catch (_: Exception) {
                    MaterialTheme.colorScheme.primary
                  }
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(color)
                  )
                } else {
                  Icon(
                    if (selectedSheetFilter == null) Icons.Default.Folder else Icons.Default.Description,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text(
                    text = "${activeSheetSummary.name} Summary",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                  )
                  if (currentActiveSheet?.description?.isNotBlank() == true) {
                    Text(
                      currentActiveSheet.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.outline
                    )
                  }
                }
              }

              // Management actions for custom sheet
              if (currentActiveSheet != null) {
                Row {
                  IconButton(
                    onClick = { sheetToEdit = currentActiveSheet },
                    modifier = Modifier.size(32.dp)
                  ) {
                    Icon(
                      Icons.Default.Edit,
                      contentDescription = "Edit Sheet",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                  IconButton(
                    onClick = { sheetToDelete = currentActiveSheet },
                    modifier = Modifier.size(32.dp)
                  ) {
                    Icon(
                      Icons.Default.Delete,
                      contentDescription = "Delete Sheet",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Entries Count, Income, Expenses, and Net Total (Green if positive, Red if negative)
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surface
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                // Entries count
                Column(horizontalAlignment = Alignment.Start) {
                  Text("Entries", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                  Text(
                    "${activeSheetSummary.entriesCount}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                  )
                }

                // Total Income
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                  Text(
                    formatCurrency(activeSheetSummary.totalIncomePaisa, currency),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = IncomeGreen
                  )
                }

                // Total Expenses
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Expenses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                  Text(
                    formatCurrency(activeSheetSummary.totalExpensePaisa, currency),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = ExpenseRed
                  )
                }

                // Net Total (positive: green, negative: red)
                val netBalance = activeSheetSummary.netBalancePaisa
                val isPositive = netBalance >= 0
                val netColor = if (isPositive) IncomeGreen else ExpenseRed
                val sign = if (netBalance > 0) "+" else ""

                Column(horizontalAlignment = Alignment.End) {
                  Text("Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                  Text(
                    text = sign + formatCurrency(netBalance, currency),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = netColor
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Search Bar
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { viewModel.setSearchQuery(it) },
        placeholder = { Text(AppStrings.get("search", lang)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { viewModel.setSearchQuery("") }) {
              Icon(Icons.Default.Clear, contentDescription = "Clear")
            }
          }
        },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("transactions_search_input")
      )

      Spacer(modifier = Modifier.height(8.dp))

      // Type Filter Chips & Sort Options
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        FilterChip(
          selected = selectedType == null,
          onClick = { viewModel.setTypeFilter(null) },
          label = { Text("All Types") }
        )
        FilterChip(
          selected = selectedType == TransactionType.EXPENSE,
          onClick = { viewModel.setTypeFilter(TransactionType.EXPENSE) },
          label = { Text("Expense") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = ExpenseRed,
            selectedLabelColor = Color.White
          )
        )
        FilterChip(
          selected = selectedType == TransactionType.INCOME,
          onClick = { viewModel.setTypeFilter(TransactionType.INCOME) },
          label = { Text("Income") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = IncomeGreen,
            selectedLabelColor = Color.White
          )
        )
        FilterChip(
          selected = selectedType == TransactionType.TRANSFER,
          onClick = { viewModel.setTypeFilter(TransactionType.TRANSFER) },
          label = { Text("Transfers") }
        )

        // Sorting Chips
        FilterChip(
          selected = sortOrder == TransactionSortOrder.NEWEST_FIRST,
          onClick = { viewModel.setSortOrder(TransactionSortOrder.NEWEST_FIRST) },
          label = { Text("Newest") }
        )
        FilterChip(
          selected = sortOrder == TransactionSortOrder.OLDEST_FIRST,
          onClick = { viewModel.setSortOrder(TransactionSortOrder.OLDEST_FIRST) },
          label = { Text("Oldest") }
        )
        FilterChip(
          selected = sortOrder == TransactionSortOrder.HIGHEST_AMOUNT,
          onClick = { viewModel.setSortOrder(TransactionSortOrder.HIGHEST_AMOUNT) },
          label = { Text("Highest $") }
        )
        FilterChip(
          selected = sortOrder == TransactionSortOrder.LOWEST_AMOUNT,
          onClick = { viewModel.setSortOrder(TransactionSortOrder.LOWEST_AMOUNT) },
          label = { Text("Lowest $") }
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Transactions List
      if (filteredTransactions.isEmpty()) {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text("No transactions found.", fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              "Try changing the sheet filter, search, or type.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.outline
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(bottom = 80.dp)
        ) {
          items(filteredTransactions, key = { it.id }) { tx ->
            TransactionItemRow(
              tx = tx,
              currency = currency,
              onDelete = { viewModel.deleteTransaction(tx.id) },
              onEdit = { transactionToEdit = tx }
            )
          }
        }
      }
    }
  }

  // Create Sheet Dialog
  if (showCreateSheetDialog) {
    CreateOrEditSheetDialog(
      sheetToEdit = null,
      onDismiss = { showCreateSheetDialog = false },
      onSave = { name, desc, icon, colorHex ->
        viewModel.createSheet(name, desc, icon, colorHex)
        showCreateSheetDialog = false
      }
    )
  }

  // Edit Sheet Dialog
  if (sheetToEdit != null) {
    CreateOrEditSheetDialog(
      sheetToEdit = sheetToEdit,
      onDismiss = { sheetToEdit = null },
      onSave = { name, desc, icon, colorHex ->
        viewModel.updateSheet(
          sheetToEdit!!.copy(
            name = name,
            description = desc,
            iconName = icon,
            colorHex = colorHex
          )
        )
        sheetToEdit = null
      }
    )
  }

  // Delete Sheet Dialog
  if (sheetToDelete != null) {
    DeleteSheetDialog(
      sheet = sheetToDelete!!,
      otherSheets = sheets.filter { it.id != sheetToDelete!!.id },
      onDismiss = { sheetToDelete = null },
      onConfirm = { deleteRecords, reassignToId ->
        viewModel.deleteSheet(sheetToDelete!!.id, deleteRecords, reassignToId)
        sheetToDelete = null
      }
    )
  }

  // Edit Transaction Dialog
  if (transactionToEdit != null) {
    EditTransactionDialog(
      transaction = transactionToEdit!!,
      accounts = accounts,
      sheets = sheets,
      currency = currency,
      onDismiss = { transactionToEdit = null },
      onSave = { updated ->
        viewModel.updateTransaction(updated)
        transactionToEdit = null
      }
    )
  }
}

