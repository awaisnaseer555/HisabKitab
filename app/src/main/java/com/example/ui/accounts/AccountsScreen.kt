package com.example.ui.accounts

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.AccountEntity
import com.example.domain.model.AccountType
import com.example.domain.model.AppStrings
import com.example.domain.model.formatCurrency
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.HisabKitabViewModel

@Composable
fun AccountsScreen(
  viewModel: HisabKitabViewModel,
  onAddAccountClick: () -> Unit,
  onTransferClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val accounts by viewModel.accounts.collectAsStateWithLifecycle()

  val currency = userPrefs.currency
  val lang = userPrefs.language

  val totalBalance = accounts.filter { !it.isArchived }.sumOf { it.currentBalancePaisa }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("accounts_screen"),
    floatingActionButton = {
      FloatingActionButton(
        onClick = onAddAccountClick,
        containerColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("fab_add_account")
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add Account", tint = Color.White)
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
      item {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = AppStrings.get("accounts", lang),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold
        )
      }

      // Total balance card
      item {
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              "Total Liquidity Across Accounts",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = formatCurrency(totalBalance, currency),
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = onTransferClick,
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Transfer Funds")
              }
              OutlinedButton(
                onClick = onAddAccountClick,
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("New Account")
              }
            }
          }
        }
      }

      item {
        Text(
          "Your Accounts (${accounts.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(top = 8.dp)
        )
      }

      items(accounts, key = { it.id }) { acc ->
        AccountItemCard(
          account = acc,
          currency = currency,
          onDelete = { viewModel.deleteAccount(acc.id) }
        )
      }
    }
  }
}

@Composable
fun AccountItemCard(
  account: AccountEntity,
  currency: String,
  onDelete: () -> Unit
) {
  val iconVector = when (account.type) {
    AccountType.CASH -> Icons.Default.Payments
    AccountType.BANK -> Icons.Default.AccountBalance
    AccountType.MOBILE_WALLET -> Icons.Default.Wallet
    AccountType.SAVINGS -> Icons.Default.Savings
    AccountType.CREDIT_CARD -> Icons.Default.CreditCard
    AccountType.INVESTMENT -> Icons.Default.AccountBalance
    AccountType.OTHER -> Icons.Default.AccountBalance
  }

  val tagColor = try {
    Color(android.graphics.Color.parseColor(account.colorHex))
  } catch (e: Exception) {
    EmeraldPrimary
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp)),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .clip(CircleShape)
          .background(tagColor.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = iconVector,
          contentDescription = null,
          tint = tagColor,
          modifier = Modifier.size(24.dp)
        )
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = account.name,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        val subInfo = if (account.bankName.isNotBlank() && account.accountNumber.isNotBlank()) {
          "${account.bankName} • ${account.accountNumber}"
        } else if (account.bankName.isNotBlank()) {
          account.bankName
        } else {
          account.type.displayName
        }
        Text(
          text = subInfo,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.outline
        )
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = formatCurrency(account.currentBalancePaisa, currency),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          color = if (account.currentBalancePaisa >= 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
        )
        Text(
          text = "Opening: ${formatCurrency(account.openingBalancePaisa, currency)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.outline,
          fontSize = 10.sp
        )
      }

      IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
        Icon(
          Icons.Default.Delete,
          contentDescription = "Delete Account",
          tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}
