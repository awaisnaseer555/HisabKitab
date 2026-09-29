package com.example.ui.dialogs

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.domain.model.FinancialCategories
import com.example.domain.model.TransactionType
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.util.ParsedTransaction
import com.example.util.SmartSmsParser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartSmsParserDialog(
  accounts: List<AccountEntity>,
  onSaveParsedTransaction: (
    amountPaisa: Long,
    type: TransactionType,
    category: String,
    accountId: Long,
    description: String,
    vendor: String
  ) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  var smsText by remember { mutableStateOf("") }
  var parsedResult by remember { mutableStateOf<ParsedTransaction?>(null) }
  var hasAttemptedParse by remember { mutableStateOf(false) }

  var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
  var selectedCategory by remember { mutableStateOf("General") }
  var selectedAccount by remember { mutableStateOf(accounts.firstOrNull()) }
  var merchantText by remember { mutableStateOf("") }
  var amountPaisaState by remember { mutableStateOf(0L) }

  var categoryExpanded by remember { mutableStateOf(false) }
  var accountExpanded by remember { mutableStateOf(false) }

  fun parseCurrentText() {
    hasAttemptedParse = true
    val result = SmartSmsParser.parse(smsText)
    parsedResult = result
    if (result != null) {
      selectedType = result.type
      selectedCategory = result.suggestedCategory
      merchantText = result.merchantOrParty
      amountPaisaState = result.amountPaisa

      // Find matching account
      val matched = accounts.find {
        it.name.contains(result.bankOrWallet, ignoreCase = true) ||
          result.bankOrWallet.contains(it.name, ignoreCase = true)
      } ?: accounts.firstOrNull()
      selectedAccount = matched
    }
  }

  fun pasteFromClipboard() {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = clipboard.primaryClip
    if (clip != null && clip.itemCount > 0) {
      val pasted = clip.getItemAt(0).text?.toString() ?: ""
      if (pasted.isNotBlank()) {
        smsText = pasted
        parseCurrentText()
      } else {
        Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
      }
    }
  }

  AlertDialog(
    modifier = Modifier.imePadding(),
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(end = 8.dp)
        )
        Text("Smart Bank SMS Parser", fontWeight = FontWeight.Bold, fontSize = 18.sp)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        Text(
          "Paste any transaction SMS or notification from Meezan, HBL, Alfalah, JazzCash, EasyPaisa, SadaPay, etc.",
          fontSize = 12.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(bottom = 8.dp)
        )

        OutlinedTextField(
          value = smsText,
          onValueChange = {
            smsText = it
            parsedResult = null
            hasAttemptedParse = false
          },
          label = { Text("Bank / Wallet SMS Text") },
          placeholder = { Text("e.g. Your A/C has been debited with PKR 4,500.00 at SHELL...") },
          minLines = 3,
          maxLines = 5,
          modifier = Modifier.fillMaxWidth().testTag("sms_input_field")
        )

        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = { pasteFromClipboard() },
            modifier = Modifier.weight(1f).testTag("paste_sms_btn")
          ) {
            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Paste")
          }
          Button(
            onClick = { parseCurrentText() },
            enabled = smsText.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.weight(1f).testTag("parse_sms_btn")
          ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Parse SMS")
          }
        }

        if (parsedResult != null) {
          val res = parsedResult!!
          Card(
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = if (selectedType == TransactionType.INCOME) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    contentDescription = null,
                    tint = if (selectedType == TransactionType.INCOME) IncomeGreen else ExpenseRed,
                    modifier = Modifier.size(20.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (selectedType == TransactionType.INCOME) "Income Detected" else "Expense Detected",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (selectedType == TransactionType.INCOME) IncomeGreen else ExpenseRed
                  )
                }
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = MaterialTheme.colorScheme.surface
                ) {
                  Text(
                    text = res.bankOrWallet,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                  )
                }
              }

              Text(
                text = "PKR %,.2f".format(amountPaisaState / 100.0),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 8.dp)
              )

              // Merchant input
              OutlinedTextField(
                value = merchantText,
                onValueChange = { merchantText = it },
                label = { Text("Vendor / Merchant") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
              )

              // Account Selector
              ExposedDropdownMenuBox(
                expanded = accountExpanded,
                onExpandedChange = { accountExpanded = !accountExpanded },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
              ) {
                OutlinedTextField(
                  value = selectedAccount?.name ?: "Select Account",
                  onValueChange = {},
                  readOnly = true,
                  label = { Text("Debit / Credit Account") },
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

              // Category Selector
              val categories = if (selectedType == TransactionType.INCOME) {
                FinancialCategories.defaultIncomeCategories
              } else {
                FinancialCategories.defaultExpenseCategories
              }

              ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded },
                modifier = Modifier.fillMaxWidth()
              ) {
                OutlinedTextField(
                  value = selectedCategory,
                  onValueChange = {},
                  readOnly = true,
                  label = { Text("Category") },
                  trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                  modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(
                  expanded = categoryExpanded,
                  onDismissRequest = { categoryExpanded = false }
                ) {
                  for (cat in categories) {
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
            }
          }
        } else if (hasAttemptedParse) {
          Text(
            text = "Could not parse amount from text. Please verify the SMS format or enter manually.",
            color = ExpenseRed,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 12.dp)
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (parsedResult != null && selectedAccount != null) {
            onSaveParsedTransaction(
              amountPaisaState,
              selectedType,
              selectedCategory,
              selectedAccount!!.id,
              "Auto-parsed from ${parsedResult!!.bankOrWallet} SMS",
              merchantText
            )
          }
        },
        enabled = parsedResult != null && selectedAccount != null,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.testTag("save_parsed_tx_btn")
      ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Record Transaction")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text("Cancel")
      }
    }
  )
}
