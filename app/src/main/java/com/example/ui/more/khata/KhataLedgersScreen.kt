package com.example.ui.more.khata

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.PersonEntity
import com.example.domain.model.formatCurrency
import com.example.service.ShareService
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.HisabKitabViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhataLedgersScreen(
  viewModel: HisabKitabViewModel,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val people by viewModel.people.collectAsStateWithLifecycle()
  var showAddDialog by remember { mutableStateOf(false) }

  val currency = userPrefs.currency
  val totalReceivable = people.sumOf { it.receivablePaisa }
  val totalPayable = people.sumOf { it.payablePaisa }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("khata_screen"),
    topBar = {
      TopAppBar(
        title = { Text("Khata (Personal Ledgers)") },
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
        Icon(Icons.Default.Add, contentDescription = "Add Person", tint = Color.White)
      }
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
      contentPadding = PaddingValues(bottom = 80.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Summary Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceAround
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Total To Receive (Wasooli)", style = MaterialTheme.typography.labelSmall)
              Text(
                formatCurrency(totalReceivable, currency),
                fontWeight = FontWeight.Bold,
                color = IncomeGreen,
                style = MaterialTheme.typography.titleMedium
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Total To Pay (Dena Hai)", style = MaterialTheme.typography.labelSmall)
              Text(
                formatCurrency(totalPayable, currency),
                fontWeight = FontWeight.Bold,
                color = ExpenseRed,
                style = MaterialTheme.typography.titleMedium
              )
            }
          }
        }
      }

      item {
        Text("Parties & Contacts (${people.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
      }

      if (people.isEmpty()) {
        item {
          Text(
            "No Khata contacts added yet. Tap '+' to create a personal or business ledger.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(vertical = 16.dp)
          )
        }
      } else {
        items(people, key = { it.id }) { person ->
          PersonKhataRow(
            person = person,
            currency = currency,
            onShare = {
              val msg = "Salam ${person.name},\n" +
                  "Here is your account statement from HisabKitab:\n" +
                  "Wasooli (Receivable): ${formatCurrency(person.receivablePaisa, currency)}\n" +
                  "Wajib-ul-Ada (Payable): ${formatCurrency(person.payablePaisa, currency)}\n" +
                  "Thank you."
              ShareService.shareText(viewModel.getApplication(), msg, "Khata Statement: ${person.name}")
            },
            onDelete = { viewModel.deletePerson(person.id) }
          )
        }
      }
    }
  }

  if (showAddDialog) {
    AddPersonDialog(
      onDismiss = { showAddDialog = false },
      onSave = { name, phone, email, address, notes ->
        viewModel.addPerson(name, phone, email, address, notes)
        showAddDialog = false
      }
    )
  }
}

@Composable
fun PersonKhataRow(
  person: PersonEntity,
  currency: String,
  onShare: () -> Unit,
  onDelete: () -> Unit
) {
  Surface(
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(EmeraldPrimary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(Icons.Default.Person, contentDescription = null, tint = EmeraldPrimary)
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(person.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (person.phone.isNotBlank()) {
          Text(person.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
      }

      Column(horizontalAlignment = Alignment.End) {
        if (person.receivablePaisa > 0) {
          Text("Receive: ${formatCurrency(person.receivablePaisa, currency)}", color = IncomeGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        if (person.payablePaisa > 0) {
          Text("Pay: ${formatCurrency(person.payablePaisa, currency)}", color = ExpenseRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        if (person.receivablePaisa == 0L && person.payablePaisa == 0L) {
          Text("Settled", color = MaterialTheme.colorScheme.outline, fontSize = 13.sp)
        }
      }

      IconButton(onClick = onShare) {
        Icon(Icons.Default.Share, contentDescription = "Share", tint = IncomeGreen, modifier = Modifier.size(18.dp))
      }
      IconButton(onClick = onDelete) {
        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
      }
    }
  }
}

@Composable
fun AddPersonDialog(
  onDismiss: () -> Unit,
  onSave: (name: String, phone: String, email: String, address: String, notes: String) -> Unit
) {
  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Khata Person / Party", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it; errorMessage = null },
          label = { Text("Person / Business Name *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("WhatsApp / Phone Number") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("Email (Optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes / Relationship") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth()
        )
        if (errorMessage != null) {
          Text(errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isBlank()) {
            errorMessage = "Name is required"
            return@Button
          }
          onSave(name, phone, email, "", notes)
        }
      ) {
        Text("Save Contact")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
