package com.example.ui.more.split

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.PersonEntity
import com.example.ui.components.CalculatorAmountField
import com.example.ui.theme.AmberGlow500
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.HisabKitabViewModel
import com.example.util.ArithmeticEvaluator
import java.util.Locale

data class Participant(
  val id: String,
  val name: String,
  val isMe: Boolean = false,
  val personEntityId: Long? = null,
  var customShareRs: Double = 0.0
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SplitBillScreen(
  viewModel: HisabKitabViewModel,
  onNavigateBack: () -> Unit
) {
  val context = LocalContext.current
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val khataPeople by viewModel.people.collectAsStateWithLifecycle()

  var billTitle by remember { mutableStateOf("Dinner") }
  var totalAmountStr by remember { mutableStateOf("") }
  var includeMeInSplit by remember { mutableStateOf(true) }
  var isSplitEqually by remember { mutableStateOf(true) }
  var newParticipantName by remember { mutableStateOf("") }

  // Default participants list
  val participants = remember {
    mutableStateListOf(
      Participant(id = "me", name = "You (${userPrefs.userName})", isMe = true)
    )
  }

  var selectedPayerId by remember { mutableStateOf("me") }

  val totalAmount by remember(totalAmountStr) {
    derivedStateOf {
      ArithmeticEvaluator.evaluate(totalAmountStr) ?: 0.0
    }
  }

  val activeParticipants by remember(participants.size, includeMeInSplit) {
    derivedStateOf {
      participants.filter { if (it.isMe) includeMeInSplit else true }
    }
  }

  val splitSharePerPerson by remember(totalAmount, activeParticipants.size, isSplitEqually) {
    derivedStateOf {
      if (isSplitEqually && activeParticipants.isNotEmpty() && totalAmount > 0) {
        totalAmount / activeParticipants.size
      } else 0.0
    }
  }

  fun addParticipantFromName(name: String, personId: Long? = null) {
    val clean = name.trim()
    if (clean.isBlank()) return
    if (participants.any { it.name.equals(clean, ignoreCase = true) }) return
    participants.add(
      Participant(
        id = "p_${System.currentTimeMillis()}_${participants.size}",
        name = clean,
        isMe = false,
        personEntityId = personId
      )
    )
    newParticipantName = ""
  }

  fun recordToKhata() {
    if (totalAmount <= 0) {
      Toast.makeText(context, "Please enter bill amount", Toast.LENGTH_SHORT).show()
      return
    }

    val payerIsMe = selectedPayerId == "me"

    var recordedCount = 0
    activeParticipants.filter { !it.isMe }.forEach { p ->
      val sharePaisa = if (isSplitEqually) {
        (splitSharePerPerson * 100).toLong()
      } else {
        (p.customShareRs * 100).toLong()
      }

      if (sharePaisa > 0) {
        if (payerIsMe) {
          // They owe me (receivable)
          val existing = khataPeople.find { it.id == p.personEntityId || it.name.equals(p.name, true) }
          if (existing != null) {
            viewModel.updatePerson(
              existing.copy(receivablePaisa = existing.receivablePaisa + sharePaisa)
            )
          } else {
            viewModel.addPerson(
              name = p.name,
              receivablePaisa = sharePaisa,
              notes = "Split bill: $billTitle"
            )
          }
          recordedCount++
        }
      }
    }

    Toast.makeText(context, "Recorded $recordedCount split entries to Khata!", Toast.LENGTH_SHORT).show()
  }

  fun shareSplitSummary() {
    val payerName = if (selectedPayerId == "me") "Paid by You" else "Paid by ${participants.find { it.id == selectedPayerId }?.name}"
    val shareText = buildString {
      append("🍽️ *Hisaab Baantna (Bill Split) - $billTitle*\n")
      append("Total Bill: PKR %,.2f\n".format(totalAmount))
      append("$payerName\n\n")
      append("📌 *Breakdown:*\n")

      activeParticipants.forEach { p ->
        val share = if (isSplitEqually) splitSharePerPerson else p.customShareRs
        append("• ${p.name}: PKR %,.2f\n".format(share))
      }

      if (selectedPayerId == "me" && userPrefs.raastId.isNotBlank()) {
        append("\n💳 *Pay via Raast:*\n")
        append("Raast ID: ${userPrefs.raastId}\n")
        append("Title: ${userPrefs.bankAccountTitle}\n")
        if (userPrefs.walletNumber.isNotBlank()) {
          append("JazzCash/EasyPaisa: ${userPrefs.walletNumber}\n")
        }
      }
      append("\nShared via HisabKitab App")
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "Bill Split: $billTitle")
      putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(intent, "Share Hisaab"))
  }

  Scaffold(
    modifier = Modifier.fillMaxSize().imePadding().testTag("split_bill_scaffold"),
    topBar = {
      TopAppBar(
        title = { Text("Split Bill (Hisaab Baantna)", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("split_bill_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = { shareSplitSummary() }, modifier = Modifier.testTag("split_share_top_btn")) {
            Icon(Icons.Default.Share, contentDescription = "Share Hisaab")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.primary,
          titleContentColor = Color.White,
          navigationIconContentColor = Color.White,
          actionIconContentColor = Color.White
        )
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // 1. Bill Details Card
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text("1. Bill Information", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
              value = billTitle,
              onValueChange = { billTitle = it },
              label = { Text("Event / Title") },
              placeholder = { Text("Dinner, Fuel, Groceries, Trip...") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("split_title_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            CalculatorAmountField(
              value = totalAmountStr,
              onValueChange = { totalAmountStr = it },
              currency = userPrefs.currency,
              label = "Total Bill Amount",
              testTag = "split_amount_input"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Paid By Row
            Text("Paid By:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              participants.forEach { p ->
                FilterChip(
                  selected = selectedPayerId == p.id,
                  onClick = { selectedPayerId = p.id },
                  label = { Text(if (p.isMe) "You" else p.name) },
                  leadingIcon = if (selectedPayerId == p.id) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                  } else null,
                  modifier = Modifier.testTag("payer_chip_${p.id}")
                )
              }
            }
          }
        }
      }

      // 2. Participants Section
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text("2. Who is Splitting?", fontWeight = FontWeight.Bold, fontSize = 15.sp)
              Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                  checked = includeMeInSplit,
                  onCheckedChange = { includeMeInSplit = it },
                  modifier = Modifier.testTag("include_me_checkbox")
                )
                Text("Include Me", fontSize = 12.sp)
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Add new participant input
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedTextField(
                value = newParticipantName,
                onValueChange = { newParticipantName = it },
                placeholder = { Text("Friend's Name") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("new_participant_input")
              )
              Spacer(modifier = Modifier.width(8.dp))
              IconButton(
                onClick = { addParticipantFromName(newParticipantName) },
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
                  .testTag("add_participant_btn")
              ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Add Friend", tint = Color.White)
              }
            }

            // Quick add from Khata People
            val availableKhata = khataPeople.filter { k ->
              participants.none { it.personEntityId == k.id || it.name.equals(k.name, true) }
            }

            if (availableKhata.isNotEmpty()) {
              Spacer(modifier = Modifier.height(10.dp))
              Text("Quick Add from Khata:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Spacer(modifier = Modifier.height(4.dp))
              FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                availableKhata.take(6).forEach { person ->
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.clickable {
                      addParticipantFromName(person.name, person.id)
                    }
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(person.name, fontSize = 11.sp)
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 3. Split Breakdown
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text("3. Split Breakdown", fontWeight = FontWeight.Bold, fontSize = 15.sp)
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary
              ) {
                Text(
                  "${activeParticipants.size} People",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }

            if (totalAmount > 0 && activeParticipants.isNotEmpty()) {
              Text(
                text = "PKR %,.2f per person".format(splitSharePerPerson),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 8.dp)
              )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            activeParticipants.forEach { p ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(p.name, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    "PKR %,.2f".format(splitSharePerPerson),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                  )
                  if (!p.isMe) {
                    IconButton(
                      onClick = { participants.remove(p) },
                      modifier = Modifier.size(32.dp).testTag("remove_${p.id}")
                    ) {
                      Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 4. Action Buttons
      item {
        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Button(
            onClick = { recordToKhata() },
            enabled = totalAmount > 0 && activeParticipants.size > 1,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("record_to_khata_btn")
          ) {
            Icon(Icons.Default.MenuBook, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Record Debts to Khata Ledger", fontWeight = FontWeight.Bold)
          }

          OutlinedButton(
            onClick = { shareSplitSummary() },
            enabled = totalAmount > 0,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_hisaab_btn")
          ) {
            Icon(Icons.Default.Share, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Share Summary via WhatsApp / SMS")
          }
        }
      }
    }
  }
}
