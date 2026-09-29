package com.example.ui.dialogs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.preferences.UserPreferences
import com.example.ui.theme.AmberGlow500
import com.example.ui.theme.PacificBlue500
import com.example.ui.theme.StormyTeal500
import com.example.util.QrCodeImage

@Composable
fun PaymentQrDialog(
  userPrefs: UserPreferences,
  onUpdatePaymentDetails: (raastId: String, bankName: String, iban: String, accountTitle: String, walletNumber: String) -> Unit,
  onDismiss: () -> Unit,
  initialPersonName: String? = null,
  amountDuePaisa: Long? = null
) {
  val context = LocalContext.current
  var isEditing by remember { mutableStateOf(false) }

  var raastId by remember { mutableStateOf(userPrefs.raastId) }
  var bankName by remember { mutableStateOf(userPrefs.bankName) }
  var bankIban by remember { mutableStateOf(userPrefs.bankIban) }
  var accountTitle by remember { mutableStateOf(userPrefs.bankAccountTitle) }
  var walletNumber by remember { mutableStateOf(userPrefs.walletNumber) }

  // Generate QR content: standard Raast / IBAN payment URI
  val qrContent = remember(raastId, bankIban, accountTitle, amountDuePaisa) {
    val amountPart = if (amountDuePaisa != null && amountDuePaisa > 0) "&am=${amountDuePaisa / 100.0}" else ""
    if (raastId.isNotBlank()) {
      "raast://pay?id=$raastId&pn=${accountTitle.replace(" ", "%20")}$amountPart"
    } else if (bankIban.isNotBlank()) {
      "iban:$bankIban?pn=${accountTitle.replace(" ", "%20")}$amountPart"
    } else {
      "tel:${userPrefs.userPhone}"
    }
  }

  fun copyToClipboard(label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "$label copied to clipboard!", Toast.LENGTH_SHORT).show()
  }

  fun sharePaymentDetails() {
    val amountStr = if (amountDuePaisa != null && amountDuePaisa > 0) {
      "Amount Due: PKR %,.2f\n".format(amountDuePaisa / 100.0)
    } else ""

    val forWhom = if (!initialPersonName.isNullOrBlank()) "Dear $initialPersonName,\n" else ""

    val text = buildString {
      append(forWhom)
      append("Please find my payment details for HisabKitab settlement:\n\n")
      if (amountStr.isNotBlank()) append(amountStr)
      append("• Account Title: $accountTitle\n")
      if (raastId.isNotBlank()) append("• Raast ID: $raastId\n")
      if (bankIban.isNotBlank()) append("• Bank: $bankName | IBAN: $bankIban\n")
      if (walletNumber.isNotBlank()) append("• JazzCash / EasyPaisa: $walletNumber\n")
      append("\nThank you!")
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "Payment Details - $accountTitle")
      putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share Payment Details"))
  }

  AlertDialog(
    modifier = Modifier.imePadding(),
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.QrCode2,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 8.dp)
          )
          Text(
            text = if (isEditing) "Edit Payment Details" else "Raast & Payment QR",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
          )
        }
        if (!isEditing) {
          IconButton(
            onClick = { isEditing = true },
            modifier = Modifier.size(36.dp).testTag("edit_payment_details_btn")
          ) {
            Icon(
              imageVector = Icons.Default.Edit,
              contentDescription = "Edit details",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        if (isEditing) {
          OutlinedTextField(
            value = accountTitle,
            onValueChange = { accountTitle = it },
            label = { Text("Account Title / Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("input_account_title")
          )
          OutlinedTextField(
            value = raastId,
            onValueChange = { raastId = it },
            label = { Text("Raast ID (Mobile or IBAN)") },
            placeholder = { Text("03001234567") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("input_raast_id")
          )
          OutlinedTextField(
            value = bankName,
            onValueChange = { bankName = it },
            label = { Text("Bank Name") },
            placeholder = { Text("Meezan Bank, HBL, etc.") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("input_bank_name")
          )
          OutlinedTextField(
            value = bankIban,
            onValueChange = { bankIban = it },
            label = { Text("Bank IBAN") },
            placeholder = { Text("PK36MEZN0001234567890123") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("input_bank_iban")
          )
          OutlinedTextField(
            value = walletNumber,
            onValueChange = { walletNumber = it },
            label = { Text("JazzCash / EasyPaisa / SadaPay Number") },
            placeholder = { Text("03001234567") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("input_wallet_number")
          )
        } else {
          // QR Display
          Box(
            modifier = Modifier
              .padding(8.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(Color.White)
              .padding(12.dp)
          ) {
            QrCodeImage(
              content = qrContent,
              size = 180.dp
            )
          }

          Text(
            text = "Scan with any Banking App or Camera",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
          )

          if (amountDuePaisa != null && amountDuePaisa > 0) {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("Requested Settlement:", fontSize = 12.sp)
                Text(
                  "PKR %,.2f".format(amountDuePaisa / 100.0),
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }
          }

          // Payment Details Card
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
              PaymentInfoRow(
                title = "Account Title",
                value = accountTitle.ifBlank { "Not set" },
                onCopy = { copyToClipboard("Account Title", accountTitle) }
              )
              HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
              PaymentInfoRow(
                title = "Raast ID",
                value = raastId.ifBlank { "Not set" },
                highlight = true,
                onCopy = { copyToClipboard("Raast ID", raastId) }
              )
              if (bankIban.isNotBlank()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                PaymentInfoRow(
                  title = "$bankName IBAN",
                  value = bankIban,
                  onCopy = { copyToClipboard("IBAN", bankIban) }
                )
              }
              if (walletNumber.isNotBlank()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                PaymentInfoRow(
                  title = "JazzCash / EasyPaisa",
                  value = walletNumber,
                  onCopy = { copyToClipboard("Wallet Number", walletNumber) }
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      if (isEditing) {
        Button(
          onClick = {
            onUpdatePaymentDetails(raastId, bankName, bankIban, accountTitle, walletNumber)
            isEditing = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier.testTag("save_payment_details_btn")
        ) {
          Text("Save Details")
        }
      } else {
        Button(
          onClick = { sharePaymentDetails() },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier.testTag("share_payment_details_btn")
        ) {
          Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Share Details")
        }
      }
    },
    dismissButton = {
      if (isEditing) {
        TextButton(onClick = { isEditing = false }) {
          Text("Cancel")
        }
      } else {
        OutlinedButton(onClick = onDismiss) {
          Text("Close")
        }
      }
    }
  )
}

@Composable
private fun PaymentInfoRow(
  title: String,
  value: String,
  highlight: Boolean = false,
  onCopy: () -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(
        text = value,
        fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
        fontSize = 13.sp,
        color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
      )
    }
    IconButton(
      onClick = onCopy,
      modifier = Modifier.size(36.dp).testTag("copy_${title.replace(" ", "_").lowercase()}")
    ) {
      Icon(
        imageVector = Icons.Default.ContentCopy,
        contentDescription = "Copy $title",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp)
      )
    }
  }
}
