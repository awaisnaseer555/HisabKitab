package com.example.ui.dialogs

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.service.export.CsvImportResult
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CsvImportDialog(
  accounts: List<AccountEntity>,
  onPerformImport: suspend (Uri, Long?) -> CsvImportResult,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  var selectedUri by remember { mutableStateOf<Uri?>(null) }
  var selectedAccount by remember { mutableStateOf(accounts.firstOrNull()) }
  var accountExpanded by remember { mutableStateOf(false) }

  var isImporting by remember { mutableStateOf(false) }
  var importResult by remember { mutableStateOf<CsvImportResult?>(null) }

  val filePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
  ) { uri ->
    selectedUri = uri
    importResult = null
  }

  AlertDialog(
    modifier = Modifier.imePadding(),
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.FileUpload,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(end = 8.dp)
        )
        Text("Import Transactions (CSV)", fontWeight = FontWeight.Bold, fontSize = 18.sp)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        Text(
          "Import past transactions from an exported spreadsheet or bank statement CSV.",
          fontSize = 12.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(bottom = 12.dp)
        )

        // Select File Button
        OutlinedButton(
          onClick = { filePicker.launch("text/*") },
          modifier = Modifier.fillMaxWidth().testTag("select_csv_file_btn")
        ) {
          Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            if (selectedUri != null) "File Selected: ${selectedUri!!.lastPathSegment?.takeLast(20)}" else "Choose CSV File",
            fontWeight = FontWeight.SemiBold
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Default Account Selector
        ExposedDropdownMenuBox(
          expanded = accountExpanded,
          onExpandedChange = { accountExpanded = !accountExpanded },
          modifier = Modifier.fillMaxWidth()
        ) {
          OutlinedTextField(
            value = selectedAccount?.name ?: "Select Default Account",
            onValueChange = {},
            readOnly = true,
            label = { Text("Default Account") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
          )
          ExposedDropdownMenu(
            expanded = accountExpanded,
            onDismissRequest = { accountExpanded = false }
          ) {
            accounts.forEach { acc ->
              DropdownMenuItem(
                text = { Text("${acc.name} (${acc.type.name})") },
                onClick = {
                  selectedAccount = acc
                  accountExpanded = false
                }
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // CSV Format Tip
        Card(
          shape = RoundedCornerShape(8.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text("Supported CSV Columns:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
              "Date, Type, Category, Amount, Description, Vendor, Account",
              fontSize = 10.sp,
              fontFamily = FontFamily.Monospace,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(top = 2.dp)
            )
          }
        }

        // Result Section
        if (isImporting) {
          Spacer(modifier = Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text("Importing transactions...", fontSize = 12.sp)
          }
        } else if (importResult != null) {
          val res = importResult!!
          Spacer(modifier = Modifier.height(14.dp))
          Card(
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (res.successfulRows > 0) IncomeGreen.copy(alpha = 0.12f) else ExpenseRed.copy(alpha = 0.12f)
            ),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = if (res.successfulRows > 0) Icons.Default.CheckCircle else Icons.Default.Error,
                  contentDescription = null,
                  tint = if (res.successfulRows > 0) IncomeGreen else ExpenseRed,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Import Finished",
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp,
                  color = if (res.successfulRows > 0) IncomeGreen else ExpenseRed
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text("• Successfully Imported: ${res.successfulRows} entries", fontSize = 12.sp)
              Text("• Total Amount: PKR %,.2f".format(res.totalAmountImportedPaisa / 100.0), fontSize = 12.sp)
              if (res.failedRows > 0) {
                Text("• Skipped / Failed: ${res.failedRows} rows", fontSize = 12.sp, color = ExpenseRed)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          selectedUri?.let { uri ->
            isImporting = true
            coroutineScope.launch {
              val result = onPerformImport(uri, selectedAccount?.id)
              importResult = result
              isImporting = false
            }
          }
        },
        enabled = selectedUri != null && !isImporting,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.testTag("start_csv_import_btn")
      ) {
        Text("Import Now")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text(if (importResult != null) "Done" else "Cancel")
      }
    }
  )
}
