package com.example.ui.more.savings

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.local.entity.SavingsGoalEntity
import com.example.domain.model.formatCurrency
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.HisabKitabViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalsScreen(
  viewModel: HisabKitabViewModel,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val goals by viewModel.savingsGoals.collectAsStateWithLifecycle()
  var showAddDialog by remember { mutableStateOf(false) }
  var goalToContribute by remember { mutableStateOf<SavingsGoalEntity?>(null) }

  val currency = userPrefs.currency

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("savings_goals_screen"),
    topBar = {
      TopAppBar(
        title = { Text("Savings Goals (Bachatein)") },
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
        Icon(Icons.Default.Add, contentDescription = "New Goal", tint = Color.White)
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
      if (goals.isEmpty()) {
        item {
          Text(
            "No savings goals created. Set a goal for Emergency Fund, Umrah, Car, or Education by tapping '+'.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(vertical = 16.dp)
          )
        }
      } else {
        items(goals, key = { it.id }) { goal ->
          val progress = if (goal.targetAmountPaisa > 0) (goal.currentSavedPaisa.toFloat() / goal.targetAmountPaisa) else 0f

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = if (goal.isCompleted) Icons.Default.CheckCircle else Icons.Default.Savings,
                    contentDescription = null,
                    tint = if (goal.isCompleted) IncomeGreen else EmeraldPrimary
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { viewModel.deleteSavingsGoal(goal.id) }) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  "Saved: ${formatCurrency(goal.currentSavedPaisa, currency)}",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Bold,
                  color = IncomeGreen
                )
                Text(
                  "Target: ${formatCurrency(goal.targetAmountPaisa, currency)} (${ (progress * 100).toInt() }%)",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium
                )
              }

              Spacer(modifier = Modifier.height(6.dp))

              LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = if (goal.isCompleted) IncomeGreen else EmeraldPrimary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
              )

              Spacer(modifier = Modifier.height(10.dp))

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = { goalToContribute = goal }) {
                  Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Add Funds")
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AddSavingsGoalDialog(
      currency = currency,
      onDismiss = { showAddDialog = false },
      onSave = { title, target, saved ->
        viewModel.addSavingsGoal(title, target, saved)
        showAddDialog = false
      }
    )
  }

  if (goalToContribute != null) {
    ContributeFundsDialog(
      goal = goalToContribute!!,
      currency = currency,
      onDismiss = { goalToContribute = null },
      onConfirm = { amountPaisa ->
        viewModel.updateSavingsGoalContribution(goalToContribute!!, amountPaisa)
        goalToContribute = null
      }
    )
  }
}

@Composable
fun AddSavingsGoalDialog(
  currency: String,
  onDismiss: () -> Unit,
  onSave: (title: String, targetPaisa: Long, savedPaisa: Long) -> Unit
) {
  var title by remember { mutableStateOf("") }
  var targetInput by remember { mutableStateOf("") }
  var initialInput by remember { mutableStateOf("0") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Savings Goal", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Goal Name (e.g. Umrah Trip)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = targetInput,
          onValueChange = { targetInput = it },
          label = { Text("Target Amount ($currency)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = initialInput,
          onValueChange = { initialInput = it },
          label = { Text("Already Saved ($currency)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val target = (targetInput.toDoubleOrNull() ?: 0.0) * 100
          val saved = (initialInput.toDoubleOrNull() ?: 0.0) * 100
          if (title.isNotBlank() && target > 0) {
            onSave(title, target.toLong(), saved.toLong())
          }
        }
      ) {
        Text("Create Goal")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

@Composable
fun ContributeFundsDialog(
  goal: SavingsGoalEntity,
  currency: String,
  onDismiss: () -> Unit,
  onConfirm: (amountPaisa: Long) -> Unit
) {
  var amountInput by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Funds to ${goal.title}", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Target: ${formatCurrency(goal.targetAmountPaisa, currency)}")
        Text("Current Saved: ${formatCurrency(goal.currentSavedPaisa, currency)}")
        OutlinedTextField(
          value = amountInput,
          onValueChange = { amountInput = it },
          label = { Text("Amount to Deposit ($currency)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = (amountInput.toDoubleOrNull() ?: 0.0) * 100
          if (parsed > 0) {
            onConfirm(parsed.toLong())
          }
        }
      ) {
        Text("Deposit Funds")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
