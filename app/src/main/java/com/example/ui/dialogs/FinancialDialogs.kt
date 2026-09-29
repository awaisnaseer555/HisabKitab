package com.example.ui.dialogs

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.RecordSheetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.AccountType
import com.example.domain.model.FinancialCategories
import com.example.domain.model.LoanType
import com.example.domain.model.TransactionType
import com.example.domain.model.formatCurrency
import com.example.ui.components.CalculatorAmountField
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.util.ArithmeticEvaluator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionDialog(
  initialType: TransactionType = TransactionType.EXPENSE,
  accounts: List<AccountEntity>,
  sheets: List<RecordSheetEntity> = emptyList(),
  initialSheetId: String? = null,
  currency: String,
  onDismiss: () -> Unit,
  onSave: (
    type: TransactionType,
    amountPaisa: Long,
    accountId: Long,
    category: String,
    desc: String,
    notes: String,
    dateMillis: Long,
    sheetId: String?
  ) -> Unit
) {
  val context = LocalContext.current
  var txType by remember { mutableStateOf(initialType) }
  var amountInput by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var selectedAccountId by remember {
    mutableStateOf(accounts.firstOrNull()?.id ?: 0L)
  }
  var selectedDateTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }
  var selectedSheetId by remember { mutableStateOf(initialSheetId) }

  val categoryOptions = if (txType == TransactionType.INCOME) {
    FinancialCategories.defaultIncomeCategories
  } else {
    FinancialCategories.defaultExpenseCategories
  }

  var selectedCategory by remember(txType) {
    mutableStateOf(categoryOptions.first())
  }
  var categoryExpanded by remember { mutableStateOf(false) }
  var accountExpanded by remember { mutableStateOf(false) }
  var sheetExpanded by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val calendar = remember(selectedDateTimeMillis) {
    Calendar.getInstance().apply { timeInMillis = selectedDateTimeMillis }
  }
  val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
  val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

  AlertDialog(
    modifier = Modifier.imePadding(),
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = if (txType == TransactionType.INCOME) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
          contentDescription = null,
          tint = if (txType == TransactionType.INCOME) IncomeGreen else ExpenseRed,
          modifier = Modifier.padding(end = 8.dp)
        )
        Text(
          text = if (txType == TransactionType.INCOME) "Record Income (+ In)" else "Record Expense (- Out)",
          fontWeight = FontWeight.Bold
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Type Switcher Tabs
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
          horizontalArrangement = Arrangement.SpaceEvenly
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(6.dp))
              .background(if (txType == TransactionType.EXPENSE) ExpenseRed else Color.Transparent)
              .clickable { txType = TransactionType.EXPENSE }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              "Expense (- Out)",
              color = if (txType == TransactionType.EXPENSE) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.SemiBold
            )
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(6.dp))
              .background(if (txType == TransactionType.INCOME) IncomeGreen else Color.Transparent)
              .clickable { txType = TransactionType.INCOME }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              "Income (+ In)",
              color = if (txType == TransactionType.INCOME) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        // Amount Field with Inline Arithmetic Calculator
        CalculatorAmountField(
          value = amountInput,
          onValueChange = {
            amountInput = it
            errorMessage = null
          },
          currency = currency,
          label = "Amount ($currency)",
          modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_amount_input")
        )

        // Date & Time Picker Section
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Date & Time", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val todayCal = Calendar.getInstance()
            val isToday = calendar.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                calendar.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)

            val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
            val isYesterday = calendar.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
                calendar.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR)

            FilterChip(
              selected = isToday,
              onClick = {
                val now = Calendar.getInstance()
                val newCal = Calendar.getInstance().apply {
                  timeInMillis = selectedDateTimeMillis
                  set(Calendar.YEAR, now.get(Calendar.YEAR))
                  set(Calendar.MONTH, now.get(Calendar.MONTH))
                  set(Calendar.DAY_OF_MONTH, now.get(Calendar.DAY_OF_MONTH))
                }
                selectedDateTimeMillis = newCal.timeInMillis
              },
              label = { Text("Today") }
            )

            FilterChip(
              selected = isYesterday,
              onClick = {
                val yest = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
                val newCal = Calendar.getInstance().apply {
                  timeInMillis = selectedDateTimeMillis
                  set(Calendar.YEAR, yest.get(Calendar.YEAR))
                  set(Calendar.MONTH, yest.get(Calendar.MONTH))
                  set(Calendar.DAY_OF_MONTH, yest.get(Calendar.DAY_OF_MONTH))
                }
                selectedDateTimeMillis = newCal.timeInMillis
              },
              label = { Text("Yesterday") }
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
              onClick = {
                val cur = Calendar.getInstance().apply { timeInMillis = selectedDateTimeMillis }
                DatePickerDialog(
                  context,
                  { _, year, month, dayOfMonth ->
                    val updated = Calendar.getInstance().apply {
                      timeInMillis = selectedDateTimeMillis
                      set(Calendar.YEAR, year)
                      set(Calendar.MONTH, month)
                      set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    }
                    selectedDateTimeMillis = updated.timeInMillis
                  },
                  cur.get(Calendar.YEAR),
                  cur.get(Calendar.MONTH),
                  cur.get(Calendar.DAY_OF_MONTH)
                ).show()
              },
              modifier = Modifier.weight(1f)
            ) {
              Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(dateFormat.format(Date(selectedDateTimeMillis)), style = MaterialTheme.typography.bodySmall)
            }

            OutlinedButton(
              onClick = {
                val cur = Calendar.getInstance().apply { timeInMillis = selectedDateTimeMillis }
                TimePickerDialog(
                  context,
                  { _, hourOfDay, minute ->
                    val updated = Calendar.getInstance().apply {
                      timeInMillis = selectedDateTimeMillis
                      set(Calendar.HOUR_OF_DAY, hourOfDay)
                      set(Calendar.MINUTE, minute)
                    }
                    selectedDateTimeMillis = updated.timeInMillis
                  },
                  cur.get(Calendar.HOUR_OF_DAY),
                  cur.get(Calendar.MINUTE),
                  false
                ).show()
              },
              modifier = Modifier.weight(1f)
            ) {
              Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(timeFormat.format(Date(selectedDateTimeMillis)), style = MaterialTheme.typography.bodySmall)
            }
          }
        }

        // Record Sheet Dropdown
        ExposedDropdownMenuBox(
          expanded = sheetExpanded,
          onExpandedChange = { sheetExpanded = !sheetExpanded }
        ) {
          val selectedSheet = sheets.firstOrNull { it.id == selectedSheetId }
          val selectedSheetName = selectedSheet?.name ?: "General (No Sheet)"
          OutlinedTextField(
            value = selectedSheetName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Record Sheet") },
            leadingIcon = {
              val sheetColor = selectedSheet?.colorHex?.let {
                try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { null }
              } ?: Color.Gray
              Box(
                modifier = Modifier
                  .size(14.dp)
                  .clip(CircleShape)
                  .background(sheetColor)
              )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sheetExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = sheetExpanded,
            onDismissRequest = { sheetExpanded = false }
          ) {
            DropdownMenuItem(
              text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(Color.Gray)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("General (No Sheet)", fontWeight = if (selectedSheetId == null) FontWeight.Bold else FontWeight.Normal)
                }
              },
              onClick = {
                selectedSheetId = null
                sheetExpanded = false
              }
            )
            sheets.forEach { sheet ->
              DropdownMenuItem(
                text = {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    val color = try { Color(android.graphics.Color.parseColor(sheet.colorHex)) } catch (_: Exception) { MaterialTheme.colorScheme.primary }
                    Box(
                      modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                      Text(sheet.name, fontWeight = if (selectedSheetId == sheet.id) FontWeight.Bold else FontWeight.Normal)
                      if (sheet.description.isNotBlank()) {
                        Text(sheet.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                      }
                    }
                  }
                },
                onClick = {
                  selectedSheetId = sheet.id
                  sheetExpanded = false
                }
              )
            }
          }
        }

        // Account Dropdown
        ExposedDropdownMenuBox(
          expanded = accountExpanded,
          onExpandedChange = { accountExpanded = !accountExpanded }
        ) {
          val selectedAccountName = accounts.firstOrNull { it.id == selectedAccountId }?.name ?: "Select Account"
          OutlinedTextField(
            value = selectedAccountName,
            onValueChange = {},
            readOnly = true,
            label = { Text(if (txType == TransactionType.INCOME) "Deposit into Account" else "Paid from Account") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = accountExpanded,
            onDismissRequest = { accountExpanded = false }
          ) {
            accounts.forEach { acc ->
              DropdownMenuItem(
                text = {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(acc.name, fontWeight = FontWeight.Medium)
                    Text(
                      formatCurrency(acc.currentBalancePaisa, currency),
                      color = MaterialTheme.colorScheme.outline
                    )
                  }
                },
                onClick = {
                  selectedAccountId = acc.id
                  accountExpanded = false
                }
              )
            }
          }
        }

        // Category Dropdown
        ExposedDropdownMenuBox(
          expanded = categoryExpanded,
          onExpandedChange = { categoryExpanded = !categoryExpanded }
        ) {
          OutlinedTextField(
            value = selectedCategory,
            onValueChange = {},
            readOnly = true,
            label = { Text("Category") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = categoryExpanded,
            onDismissRequest = { categoryExpanded = false }
          ) {
            categoryOptions.forEach { cat ->
              DropdownMenuItem(
                text = { Text(cat) },
                onClick = {
                  selectedCategory = cat
                  categoryExpanded = false
                }
              )
            }
          }
        }

        // Description Field
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description / Reason") },
          placeholder = { Text(if (txType == TransactionType.INCOME) "e.g. Monthly salary deposit" else "e.g. Grocery items & fruit") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_desc_input")
        )

        // Notes Field
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Additional Notes (Optional)") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth()
        )

        if (errorMessage != null) {
          Text(
            text = errorMessage!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedAmount = ArithmeticEvaluator.evaluate(amountInput) ?: amountInput.toDoubleOrNull()
          if (parsedAmount == null || parsedAmount <= 0.0) {
            errorMessage = "Please enter a valid amount greater than zero"
            return@Button
          }
          if (selectedAccountId == 0L) {
            errorMessage = "Please select an account"
            return@Button
          }
          val amountPaisa = (parsedAmount * 100).toLong()
          onSave(
            txType,
            amountPaisa,
            selectedAccountId,
            selectedCategory,
            if (description.isBlank()) selectedCategory else description,
            notes,
            selectedDateTimeMillis,
            selectedSheetId
          )
        },
        modifier = Modifier.testTag("save_transaction_button")
      ) {
        Text("Save Entry")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionDialog(
  transaction: TransactionEntity,
  accounts: List<AccountEntity>,
  sheets: List<RecordSheetEntity> = emptyList(),
  currency: String,
  onDismiss: () -> Unit,
  onSave: (updatedTx: TransactionEntity) -> Unit
) {
  val context = LocalContext.current
  var txType by remember { mutableStateOf(transaction.type) }
  var amountInput by remember { mutableStateOf((transaction.amountPaisa / 100.0).toString()) }
  var description by remember { mutableStateOf(transaction.description) }
  var notes by remember { mutableStateOf(transaction.notes) }
  var selectedAccountId by remember {
    mutableStateOf(
      if (transaction.type == TransactionType.INCOME) {
        transaction.destinationAccountId ?: accounts.firstOrNull()?.id ?: 0L
      } else {
        transaction.sourceAccountId ?: accounts.firstOrNull()?.id ?: 0L
      }
    )
  }
  var selectedDateTimeMillis by remember { mutableStateOf(transaction.dateMillis) }
  var selectedSheetId by remember { mutableStateOf(transaction.sheetId) }

  val categoryOptions = if (txType == TransactionType.INCOME) {
    FinancialCategories.defaultIncomeCategories
  } else {
    FinancialCategories.defaultExpenseCategories
  }

  var selectedCategory by remember(txType) {
    mutableStateOf(
      if (categoryOptions.contains(transaction.category)) transaction.category else categoryOptions.first()
    )
  }
  var categoryExpanded by remember { mutableStateOf(false) }
  var accountExpanded by remember { mutableStateOf(false) }
  var sheetExpanded by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val calendar = remember(selectedDateTimeMillis) {
    Calendar.getInstance().apply { timeInMillis = selectedDateTimeMillis }
  }
  val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
  val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

  AlertDialog(
    modifier = Modifier.imePadding(),
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.Edit,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(end = 8.dp)
        )
        Text(text = "Edit Entry", fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Type Switcher Tabs
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
          horizontalArrangement = Arrangement.SpaceEvenly
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(6.dp))
              .background(if (txType == TransactionType.EXPENSE) ExpenseRed else Color.Transparent)
              .clickable { txType = TransactionType.EXPENSE }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              "Expense (- Out)",
              color = if (txType == TransactionType.EXPENSE) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.SemiBold
            )
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(6.dp))
              .background(if (txType == TransactionType.INCOME) IncomeGreen else Color.Transparent)
              .clickable { txType = TransactionType.INCOME }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              "Income (+ In)",
              color = if (txType == TransactionType.INCOME) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        // Amount Field with Inline Arithmetic Calculator
        CalculatorAmountField(
          value = amountInput,
          onValueChange = {
            amountInput = it
            errorMessage = null
          },
          currency = currency,
          label = "Amount ($currency)",
          modifier = Modifier.fillMaxWidth()
        )

        // Date & Time Picker Section
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Date & Time", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
              onClick = {
                val cur = Calendar.getInstance().apply { timeInMillis = selectedDateTimeMillis }
                DatePickerDialog(
                  context,
                  { _, year, month, dayOfMonth ->
                    val updated = Calendar.getInstance().apply {
                      timeInMillis = selectedDateTimeMillis
                      set(Calendar.YEAR, year)
                      set(Calendar.MONTH, month)
                      set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    }
                    selectedDateTimeMillis = updated.timeInMillis
                  },
                  cur.get(Calendar.YEAR),
                  cur.get(Calendar.MONTH),
                  cur.get(Calendar.DAY_OF_MONTH)
                ).show()
              },
              modifier = Modifier.weight(1f)
            ) {
              Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(dateFormat.format(Date(selectedDateTimeMillis)), style = MaterialTheme.typography.bodySmall)
            }

            OutlinedButton(
              onClick = {
                val cur = Calendar.getInstance().apply { timeInMillis = selectedDateTimeMillis }
                TimePickerDialog(
                  context,
                  { _, hourOfDay, minute ->
                    val updated = Calendar.getInstance().apply {
                      timeInMillis = selectedDateTimeMillis
                      set(Calendar.HOUR_OF_DAY, hourOfDay)
                      set(Calendar.MINUTE, minute)
                    }
                    selectedDateTimeMillis = updated.timeInMillis
                  },
                  cur.get(Calendar.HOUR_OF_DAY),
                  cur.get(Calendar.MINUTE),
                  false
                ).show()
              },
              modifier = Modifier.weight(1f)
            ) {
              Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(timeFormat.format(Date(selectedDateTimeMillis)), style = MaterialTheme.typography.bodySmall)
            }
          }
        }

        // Record Sheet Dropdown
        ExposedDropdownMenuBox(
          expanded = sheetExpanded,
          onExpandedChange = { sheetExpanded = !sheetExpanded }
        ) {
          val selectedSheet = sheets.firstOrNull { it.id == selectedSheetId }
          val selectedSheetName = selectedSheet?.name ?: "General (No Sheet)"
          OutlinedTextField(
            value = selectedSheetName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Record Sheet") },
            leadingIcon = {
              val sheetColor = selectedSheet?.colorHex?.let {
                try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { null }
              } ?: Color.Gray
              Box(
                modifier = Modifier
                  .size(14.dp)
                  .clip(CircleShape)
                  .background(sheetColor)
              )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sheetExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = sheetExpanded,
            onDismissRequest = { sheetExpanded = false }
          ) {
            DropdownMenuItem(
              text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(Color.Gray)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("General (No Sheet)", fontWeight = if (selectedSheetId == null) FontWeight.Bold else FontWeight.Normal)
                }
              },
              onClick = {
                selectedSheetId = null
                sheetExpanded = false
              }
            )
            sheets.forEach { sheet ->
              DropdownMenuItem(
                text = {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    val color = try { Color(android.graphics.Color.parseColor(sheet.colorHex)) } catch (_: Exception) { MaterialTheme.colorScheme.primary }
                    Box(
                      modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                      Text(sheet.name, fontWeight = if (selectedSheetId == sheet.id) FontWeight.Bold else FontWeight.Normal)
                      if (sheet.description.isNotBlank()) {
                        Text(sheet.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                      }
                    }
                  }
                },
                onClick = {
                  selectedSheetId = sheet.id
                  sheetExpanded = false
                }
              )
            }
          }
        }

        // Account Dropdown
        ExposedDropdownMenuBox(
          expanded = accountExpanded,
          onExpandedChange = { accountExpanded = !accountExpanded }
        ) {
          val selectedAccountName = accounts.firstOrNull { it.id == selectedAccountId }?.name ?: "Select Account"
          OutlinedTextField(
            value = selectedAccountName,
            onValueChange = {},
            readOnly = true,
            label = { Text(if (txType == TransactionType.INCOME) "Deposit into Account" else "Paid from Account") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = accountExpanded,
            onDismissRequest = { accountExpanded = false }
          ) {
            accounts.forEach { acc ->
              DropdownMenuItem(
                text = {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(acc.name, fontWeight = FontWeight.Medium)
                    Text(
                      formatCurrency(acc.currentBalancePaisa, currency),
                      color = MaterialTheme.colorScheme.outline
                    )
                  }
                },
                onClick = {
                  selectedAccountId = acc.id
                  accountExpanded = false
                }
              )
            }
          }
        }

        // Category Dropdown
        ExposedDropdownMenuBox(
          expanded = categoryExpanded,
          onExpandedChange = { categoryExpanded = !categoryExpanded }
        ) {
          OutlinedTextField(
            value = selectedCategory,
            onValueChange = {},
            readOnly = true,
            label = { Text("Category") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = categoryExpanded,
            onDismissRequest = { categoryExpanded = false }
          ) {
            categoryOptions.forEach { cat ->
              DropdownMenuItem(
                text = { Text(cat) },
                onClick = {
                  selectedCategory = cat
                  categoryExpanded = false
                }
              )
            }
          }
        }

        // Description Field
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description / Reason") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        // Notes Field
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Additional Notes (Optional)") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth()
        )

        if (errorMessage != null) {
          Text(
            text = errorMessage!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedAmount = ArithmeticEvaluator.evaluate(amountInput) ?: amountInput.toDoubleOrNull()
          if (parsedAmount == null || parsedAmount <= 0.0) {
            errorMessage = "Please enter a valid amount greater than zero"
            return@Button
          }
          if (selectedAccountId == 0L) {
            errorMessage = "Please select an account"
            return@Button
          }
          val amountPaisa = (parsedAmount * 100).toLong()
          val srcAcc = if (txType == TransactionType.EXPENSE) selectedAccountId else null
          val dstAcc = if (txType == TransactionType.INCOME) selectedAccountId else null

          val updated = transaction.copy(
            type = txType,
            amountPaisa = amountPaisa,
            sourceAccountId = srcAcc,
            destinationAccountId = dstAcc,
            category = selectedCategory,
            sheetId = selectedSheetId,
            description = if (description.isBlank()) selectedCategory else description,
            dateMillis = selectedDateTimeMillis,
            notes = notes.trim()
          )
          onSave(updated)
        }
      ) {
        Text("Save Changes")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    }
  )
}

@Composable
fun CreateOrEditSheetDialog(
  sheetToEdit: RecordSheetEntity? = null,
  onDismiss: () -> Unit,
  onSave: (name: String, description: String, iconName: String, colorHex: String) -> Unit
) {
  var name by remember { mutableStateOf(sheetToEdit?.name ?: "") }
  var description by remember { mutableStateOf(sheetToEdit?.description ?: "") }
  var selectedColorHex by remember { mutableStateOf(sheetToEdit?.colorHex ?: "#0D654D") }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val colorPalette = listOf(
    "#0D654D", // Emerald Green
    "#1E88E5", // Blue
    "#E53935", // Red
    "#8E24AA", // Purple
    "#FB8C00", // Orange
    "#00897B", // Teal
    "#3949AB", // Indigo
    "#546E7A"  // Blue Grey
  )

  AlertDialog(
    modifier = Modifier.imePadding(),
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.Folder,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(end = 8.dp)
        )
        Text(
          text = if (sheetToEdit == null) "Create Record Sheet" else "Edit Record Sheet",
          fontWeight = FontWeight.Bold
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            errorMessage = null
          },
          label = { Text("Sheet Name *") },
          placeholder = { Text("e.g. Personal, Business, January 2026") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
          isError = errorMessage != null
        )

        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description (Optional)") },
          placeholder = { Text("e.g. Daily office expenditures and petty cash") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth()
        )

        Text(
          text = "Sheet Color Tag",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          colorPalette.forEach { hex ->
            val color = try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { Color.Gray }
            val isSelected = selectedColorHex.equals(hex, ignoreCase = true)
            Box(
              modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(color)
                .clickable { selectedColorHex = hex }
                .then(
                  if (isSelected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                  } else Modifier
                ),
              contentAlignment = Alignment.Center
            ) {
              if (isSelected) {
                Icon(
                  Icons.Default.Check,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }

        if (errorMessage != null) {
          Text(
            text = errorMessage!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.trim().isBlank()) {
            errorMessage = "Please enter a sheet name"
            return@Button
          }
          onSave(name.trim(), description.trim(), "folder", selectedColorHex)
        }
      ) {
        Text(if (sheetToEdit == null) "Create Sheet" else "Save Changes")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    }
  )
}

@Composable
fun DeleteSheetDialog(
  sheet: RecordSheetEntity,
  otherSheets: List<RecordSheetEntity>,
  onDismiss: () -> Unit,
  onConfirm: (deleteRecords: Boolean, reassignToSheetId: String?) -> Unit
) {
  var selectedOption by remember { mutableStateOf(0) } // 0: Keep records (unassign), 1: Move to another, 2: Delete records
  var targetSheetId by remember { mutableStateOf(otherSheets.firstOrNull()?.id) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.Delete,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.padding(end = 8.dp)
        )
        Text("Delete \"${sheet.name}\"?", fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          "What should happen to transactions recorded in this sheet?",
          style = MaterialTheme.typography.bodyMedium
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clickable { selectedOption = 0 }
            .padding(vertical = 4.dp)
        ) {
          RadioButton(selected = selectedOption == 0, onClick = { selectedOption = 0 })
          Spacer(modifier = Modifier.width(8.dp))
          Text("Keep records as General (No Sheet)")
        }

        if (otherSheets.isNotEmpty()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clickable { selectedOption = 1 }
              .padding(vertical = 4.dp)
          ) {
            RadioButton(selected = selectedOption == 1, onClick = { selectedOption = 1 })
            Spacer(modifier = Modifier.width(8.dp))
            Text("Move records to another sheet")
          }

          if (selectedOption == 1) {
            Column(modifier = Modifier.padding(start = 36.dp)) {
              otherSheets.forEach { other ->
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { targetSheetId = other.id }
                    .padding(vertical = 4.dp)
                ) {
                  RadioButton(
                    selected = targetSheetId == other.id,
                    onClick = { targetSheetId = other.id }
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(other.name, style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clickable { selectedOption = 2 }
            .padding(vertical = 4.dp)
        ) {
          RadioButton(selected = selectedOption == 2, onClick = { selectedOption = 2 })
          Spacer(modifier = Modifier.width(8.dp))
          Text("Delete sheet and all its records", color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when (selectedOption) {
            0 -> onConfirm(false, null)
            1 -> onConfirm(false, targetSheetId)
            2 -> onConfirm(true, null)
          }
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = if (selectedOption == 2) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
      ) {
        Text("Confirm Delete")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferDialog(
  accounts: List<AccountEntity>,
  currency: String,
  onDismiss: () -> Unit,
  onTransfer: (fromAccId: Long, toAccId: Long, amountPaisa: Long, notes: String) -> Unit
) {
  var fromAccId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 0L) }
  var toAccId by remember { mutableStateOf(accounts.getOrNull(1)?.id ?: accounts.firstOrNull()?.id ?: 0L) }
  var amountInput by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var fromExpanded by remember { mutableStateOf(false) }
  var toExpanded by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    modifier = Modifier.imePadding(),
    onDismissRequest = onDismiss,
    title = {
      Text("Transfer Between Accounts", fontWeight = FontWeight.Bold)
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          "Transfers between your own accounts do not affect income or expenses.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.outline
        )

        // From Account
        ExposedDropdownMenuBox(
          expanded = fromExpanded,
          onExpandedChange = { fromExpanded = !fromExpanded }
        ) {
          val fromName = accounts.firstOrNull { it.id == fromAccId }?.name ?: "Select Source"
          OutlinedTextField(
            value = fromName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Transfer From") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fromExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = fromExpanded,
            onDismissRequest = { fromExpanded = false }
          ) {
            accounts.forEach { acc ->
              DropdownMenuItem(
                text = { Text("${acc.name} (${formatCurrency(acc.currentBalancePaisa, currency)})") },
                onClick = {
                  fromAccId = acc.id
                  fromExpanded = false
                }
              )
            }
          }
        }

        // To Account
        ExposedDropdownMenuBox(
          expanded = toExpanded,
          onExpandedChange = { toExpanded = !toExpanded }
        ) {
          val toName = accounts.firstOrNull { it.id == toAccId }?.name ?: "Select Destination"
          OutlinedTextField(
            value = toName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Transfer To") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = toExpanded,
            onDismissRequest = { toExpanded = false }
          ) {
            accounts.forEach { acc ->
              DropdownMenuItem(
                text = { Text("${acc.name} (${formatCurrency(acc.currentBalancePaisa, currency)})") },
                onClick = {
                  toAccId = acc.id
                  toExpanded = false
                }
              )
            }
          }
        }

        // Amount Field
        OutlinedTextField(
          value = amountInput,
          onValueChange = {
            amountInput = it
            errorMessage = null
          },
          label = { Text("Transfer Amount ($currency)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        // Notes
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Transfer Reason / Notes") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        if (errorMessage != null) {
          Text(
            text = errorMessage!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = amountInput.toDoubleOrNull()
          if (parsed == null || parsed <= 0.0) {
            errorMessage = "Please enter a valid transfer amount"
            return@Button
          }
          if (fromAccId == toAccId) {
            errorMessage = "Source and destination accounts must be different"
            return@Button
          }
          val amountPaisa = (parsed * 100).toLong()
          onTransfer(fromAccId, toAccId, amountPaisa, notes)
        }
      ) {
        Text("Execute Transfer")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAccountDialog(
  currency: String,
  onDismiss: () -> Unit,
  onSave: (name: String, type: AccountType, openingBalancePaisa: Long, bankName: String, accNum: String, colorHex: String) -> Unit
) {
  var name by remember { mutableStateOf("") }
  var selectedType by remember { mutableStateOf(AccountType.BANK) }
  var openingBalInput by remember { mutableStateOf("0") }
  var bankName by remember { mutableStateOf("") }
  var accNum by remember { mutableStateOf("") }
  var selectedColorHex by remember { mutableStateOf("#0D654D") }
  var typeExpanded by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val colorPalette = listOf(
    "#0D654D", "#2563EB", "#7C3AED", "#D97706", "#DC2626", "#059669", "#475569"
  )

  AlertDialog(
    modifier = Modifier.imePadding(),
    onDismissRequest = onDismiss,
    title = { Text("Add New Account", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            errorMessage = null
          },
          label = { Text("Account Name *") },
          placeholder = { Text("e.g. Meezan Bank / SadaPay") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        ExposedDropdownMenuBox(
          expanded = typeExpanded,
          onExpandedChange = { typeExpanded = !typeExpanded }
        ) {
          OutlinedTextField(
            value = selectedType.displayName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Account Type") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = typeExpanded,
            onDismissRequest = { typeExpanded = false }
          ) {
            AccountType.values().forEach { type ->
              DropdownMenuItem(
                text = { Text(type.displayName) },
                onClick = {
                  selectedType = type
                  typeExpanded = false
                }
              )
            }
          }
        }

        OutlinedTextField(
          value = openingBalInput,
          onValueChange = { openingBalInput = it },
          label = { Text("Opening Balance ($currency)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        if (selectedType == AccountType.BANK || selectedType == AccountType.MOBILE_WALLET) {
          OutlinedTextField(
            value = bankName,
            onValueChange = { bankName = it },
            label = { Text("Bank / Provider Name (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          OutlinedTextField(
            value = accNum,
            onValueChange = { accNum = it },
            label = { Text("Account / Phone / IBAN Number (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
        }

        Text("Select Color Tag:", style = MaterialTheme.typography.labelMedium)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          colorPalette.forEach { hex ->
            val color = Color(android.graphics.Color.parseColor(hex))
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color)
                .clickable { selectedColorHex = hex },
              contentAlignment = Alignment.Center
            ) {
              if (selectedColorHex == hex) {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
          }
        }

        if (errorMessage != null) {
          Text(
            text = errorMessage!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isBlank()) {
            errorMessage = "Please enter an account name"
            return@Button
          }
          val parsedBal = openingBalInput.toDoubleOrNull() ?: 0.0
          val paisa = (parsedBal * 100).toLong()
          onSave(name, selectedType, paisa, bankName, accNum, selectedColorHex)
        }
      ) {
        Text("Create Account")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLoanDialog(
  accounts: List<AccountEntity>,
  currency: String,
  onDismiss: () -> Unit,
  onSave: (personName: String, type: LoanType, amountPaisa: Long, linkedAccountId: Long?, notes: String) -> Unit
) {
  var personName by remember { mutableStateOf("") }
  var loanType by remember { mutableStateOf(LoanType.GIVEN) }
  var amountInput by remember { mutableStateOf("") }
  var selectedAccountId by remember { mutableStateOf<Long?>(accounts.firstOrNull()?.id) }
  var notes by remember { mutableStateOf("") }
  var accountExpanded by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    modifier = Modifier.imePadding(),
    onDismissRequest = onDismiss,
    title = { Text("Add Loan (Qarz)", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Loan Type
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(6.dp))
              .background(if (loanType == LoanType.GIVEN) MaterialTheme.colorScheme.primary else Color.Transparent)
              .clickable { loanType = LoanType.GIVEN }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              "Given (Wasooli)",
              color = if (loanType == LoanType.GIVEN) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.SemiBold
            )
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(6.dp))
              .background(if (loanType == LoanType.RECEIVED) MaterialTheme.colorScheme.secondary else Color.Transparent)
              .clickable { loanType = LoanType.RECEIVED }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              "Received (Dena Hai)",
              color = if (loanType == LoanType.RECEIVED) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        OutlinedTextField(
          value = personName,
          onValueChange = {
            personName = it
            errorMessage = null
          },
          label = { Text("Person / Entity Name *") },
          placeholder = { Text("e.g. Aslam Khan") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = amountInput,
          onValueChange = {
            amountInput = it
            errorMessage = null
          },
          label = { Text("Principal Amount ($currency) *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        // Linked account
        ExposedDropdownMenuBox(
          expanded = accountExpanded,
          onExpandedChange = { accountExpanded = !accountExpanded }
        ) {
          val accName = accounts.firstOrNull { it.id == selectedAccountId }?.name ?: "No Linked Account"
          OutlinedTextField(
            value = accName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Deduct/Deposit From Account") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = accountExpanded,
            onDismissRequest = { accountExpanded = false }
          ) {
            accounts.forEach { acc ->
              DropdownMenuItem(
                text = { Text(acc.name) },
                onClick = {
                  selectedAccountId = acc.id
                  accountExpanded = false
                }
              )
            }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Terms / Due Date / Notes") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth()
        )

        if (errorMessage != null) {
          Text(
            text = errorMessage!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (personName.isBlank()) {
            errorMessage = "Please enter person name"
            return@Button
          }
          val parsed = amountInput.toDoubleOrNull()
          if (parsed == null || parsed <= 0.0) {
            errorMessage = "Please enter a valid loan amount"
            return@Button
          }
          val paisa = (parsed * 100).toLong()
          onSave(personName, loanType, paisa, selectedAccountId, notes)
        }
      ) {
        Text("Save Loan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentDialog(
  loan: LoanEntity,
  accounts: List<AccountEntity>,
  currency: String,
  onDismiss: () -> Unit,
  onRecord: (amountPaisa: Long, accountId: Long?, notes: String) -> Unit
) {
  var amountInput by remember {
    mutableStateOf((loan.remainingPaisa / 100.0).toString())
  }
  var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
  var notes by remember { mutableStateOf("") }
  var accountExpanded by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    modifier = Modifier.imePadding(),
    onDismissRequest = onDismiss,
    title = {
      Text(
        if (loan.type == LoanType.GIVEN) "Record Repayment Received" else "Record Repayment Paid",
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          "Person: ${loan.personName}",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold
        )
        Text(
          "Remaining Balance: ${formatCurrency(loan.remainingPaisa, currency)}",
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
          value = amountInput,
          onValueChange = {
            amountInput = it
            errorMessage = null
          },
          label = { Text("Payment Amount ($currency) *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        ExposedDropdownMenuBox(
          expanded = accountExpanded,
          onExpandedChange = { accountExpanded = !accountExpanded }
        ) {
          val accName = accounts.firstOrNull { it.id == selectedAccountId }?.name ?: "Select Account"
          OutlinedTextField(
            value = accName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Account") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
            modifier = Modifier
              .menuAnchor()
              .fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = accountExpanded,
            onDismissRequest = { accountExpanded = false }
          ) {
            accounts.forEach { acc ->
              DropdownMenuItem(
                text = { Text(acc.name) },
                onClick = {
                  selectedAccountId = acc.id
                  accountExpanded = false
                }
              )
            }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Payment Receipt / Notes") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        if (errorMessage != null) {
          Text(
            text = errorMessage!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = amountInput.toDoubleOrNull()
          if (parsed == null || parsed <= 0.0) {
            errorMessage = "Please enter a valid amount"
            return@Button
          }
          val amountPaisa = (parsed * 100).toLong()
          onRecord(amountPaisa, selectedAccountId, notes)
        }
      ) {
        Text("Confirm Payment")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
