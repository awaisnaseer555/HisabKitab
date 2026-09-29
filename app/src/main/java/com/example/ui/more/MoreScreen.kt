package com.example.ui.more

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppMode
import com.example.domain.model.AppStrings
import com.example.ui.dialogs.CsvImportDialog
import com.example.ui.dialogs.PaymentQrDialog
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabKitabViewModel

data class MoreGridFeature(
  val id: String,
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val iconTint: Color,
  val isEasyModeAllowed: Boolean,
  val onClick: () -> Unit
)

@Composable
fun MoreScreen(
  viewModel: HisabKitabViewModel,
  onNavigateToKhata: () -> Unit,
  onNavigateToLoans: () -> Unit,
  onNavigateToZakat: () -> Unit,
  onNavigateToBudgets: () -> Unit,
  onNavigateToSavings: () -> Unit,
  onNavigateToRecurring: () -> Unit,
  onNavigateToSettings: () -> Unit,
  onNavigateToCloudSync: () -> Unit,
  onNavigateToSplitBill: () -> Unit = {},
  onNavigateToTransactions: () -> Unit = {},
  onNavigateToReports: () -> Unit = {},
  onNavigateToAccounts: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val accounts by viewModel.accounts.collectAsStateWithLifecycle()
  val lang = userPrefs.language
  val isEasyMode = userPrefs.appMode == AppMode.EASY

  var showCsvImportDialog by remember { mutableStateOf(false) }
  var showPaymentQrDialog by remember { mutableStateOf(false) }

  val allFeatures = listOf(
    MoreGridFeature(
      id = "record_sheets",
      title = AppStrings.get("record_sheets", lang),
      subtitle = AppStrings.get("more_desc_sheets", lang),
      icon = Icons.Default.Description,
      iconTint = PacificBlue500,
      isEasyModeAllowed = true,
      onClick = onNavigateToTransactions
    ),
    MoreGridFeature(
      id = "people_khata",
      title = AppStrings.get("khata_ledgers", lang),
      subtitle = AppStrings.get("more_desc_people", lang),
      icon = Icons.Default.People,
      iconTint = EmeraldPrimary,
      isEasyModeAllowed = true,
      onClick = onNavigateToKhata
    ),
    MoreGridFeature(
      id = "loans",
      title = AppStrings.get("loans", lang),
      subtitle = AppStrings.get("more_desc_loans", lang),
      icon = Icons.Default.Handshake,
      iconTint = TransferBlue,
      isEasyModeAllowed = true,
      onClick = onNavigateToLoans
    ),
    MoreGridFeature(
      id = "reports",
      title = AppStrings.get("reports", lang),
      subtitle = AppStrings.get("more_desc_reports", lang),
      icon = Icons.Default.Assessment,
      iconTint = AmberGlow500,
      isEasyModeAllowed = true,
      onClick = onNavigateToReports
    ),
    MoreGridFeature(
      id = "zakat",
      title = AppStrings.get("zakat_calc", lang),
      subtitle = AppStrings.get("more_desc_zakat", lang),
      icon = Icons.Default.Calculate,
      iconTint = GoldenrodAccent,
      isEasyModeAllowed = true,
      onClick = onNavigateToZakat
    ),
    MoreGridFeature(
      id = "settings",
      title = AppStrings.get("settings", lang),
      subtitle = AppStrings.get("more_desc_settings", lang),
      icon = Icons.Default.Settings,
      iconTint = CharcoalTextSecondary,
      isEasyModeAllowed = true,
      onClick = onNavigateToSettings
    ),
    MoreGridFeature(
      id = "accounts",
      title = AppStrings.get("accounts", lang),
      subtitle = AppStrings.get("more_desc_accounts", lang),
      icon = Icons.Default.AccountBalance,
      iconTint = StormyTeal500,
      isEasyModeAllowed = false,
      onClick = onNavigateToAccounts
    ),
    MoreGridFeature(
      id = "budgets",
      title = AppStrings.get("budgets", lang),
      subtitle = AppStrings.get("more_desc_budgets", lang),
      icon = Icons.Default.PieChart,
      iconTint = SageGreenSecondary,
      isEasyModeAllowed = false,
      onClick = onNavigateToBudgets
    ),
    MoreGridFeature(
      id = "savings",
      title = AppStrings.get("savings_goals", lang),
      subtitle = AppStrings.get("more_desc_savings", lang),
      icon = Icons.Default.Savings,
      iconTint = DeepEmeraldPrimary,
      isEasyModeAllowed = false,
      onClick = onNavigateToSavings
    ),
    MoreGridFeature(
      id = "recurring",
      title = AppStrings.get("recurring", lang),
      subtitle = AppStrings.get("more_desc_recurring", lang),
      icon = Icons.Default.Repeat,
      iconTint = LiabilityOrange,
      isEasyModeAllowed = false,
      onClick = onNavigateToRecurring
    ),
    MoreGridFeature(
      id = "split_bill",
      title = "Split Bill",
      subtitle = AppStrings.get("more_desc_split", lang),
      icon = Icons.Default.CallSplit,
      iconTint = PacificBlue500,
      isEasyModeAllowed = false,
      onClick = onNavigateToSplitBill
    ),
    MoreGridFeature(
      id = "payment_qr",
      title = "Raast & QR",
      subtitle = AppStrings.get("more_desc_qr", lang),
      icon = Icons.Default.QrCode2,
      iconTint = StormyTeal500,
      isEasyModeAllowed = false,
      onClick = { showPaymentQrDialog = true }
    ),
    MoreGridFeature(
      id = "csv_import",
      title = "Import CSV",
      subtitle = AppStrings.get("more_desc_import", lang),
      icon = Icons.Default.FileUpload,
      iconTint = AmberGlow500,
      isEasyModeAllowed = false,
      onClick = { showCsvImportDialog = true }
    ),
    MoreGridFeature(
      id = "cloud_sync",
      title = AppStrings.get("cloud_sync", lang),
      subtitle = AppStrings.get("more_desc_sync", lang),
      icon = Icons.Default.CloudSync,
      iconTint = EmeraldPrimary,
      isEasyModeAllowed = false,
      onClick = onNavigateToCloudSync
    )
  )

  val displayedFeatures = remember(isEasyMode, allFeatures) {
    if (isEasyMode) {
      allFeatures.filter { it.isEasyModeAllowed }
    } else {
      allFeatures
    }
  }

  LazyVerticalGrid(
    columns = GridCells.Fixed(2),
    modifier = modifier
      .fillMaxSize()
      .testTag("more_screen"),
    contentPadding = PaddingValues(16.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Header Section (Full Width)
    item(span = { GridItemSpan(maxLineSpan) }) {
      Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = AppStrings.get("more", lang),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = if (isEasyMode) {
                AppStrings.get("easy_mode_active_banner", lang)
              } else {
                "Specialized Financial Tools & Islamic Calculators"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.outline
            )
          }

          // Small mode indicator badge
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isEasyMode) EmeraldPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.clickable { onNavigateToSettings() }
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = if (isEasyMode) EmeraldPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = if (isEasyMode) AppStrings.get("easy_mode", lang) else AppStrings.get("full_mode", lang),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isEasyMode) EmeraldPrimary else MaterialTheme.colorScheme.primary
              )
            }
          }
        }
      }
    }

    // Grid Feature Cards
    items(displayedFeatures, key = { it.id }) { feature ->
      MoreGridCard(feature = feature)
    }

    // In Easy Mode: Prompt banner at the bottom to access Full Mode tools
    if (isEasyMode) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .testTag("easy_mode_switch_banner"),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "Want advanced tools? (Budgets, Recurring, Cloud Sync)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
              onClick = { viewModel.setAppMode(AppMode.FULL) },
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
              modifier = Modifier.testTag("more_btn_switch_full_mode")
            ) {
              Text(AppStrings.get("switch_to_full_mode", lang), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }

  if (showCsvImportDialog) {
    CsvImportDialog(
      accounts = accounts,
      onPerformImport = { uri, accountId ->
        viewModel.importCsvFromUri(uri, accountId)
      },
      onDismiss = { showCsvImportDialog = false }
    )
  }

  if (showPaymentQrDialog) {
    PaymentQrDialog(
      userPrefs = userPrefs,
      onUpdatePaymentDetails = { raastId, bankName, iban, accountTitle, walletNumber ->
        viewModel.updatePaymentDetails(raastId, bankName, iban, accountTitle, walletNumber)
      },
      onDismiss = { showPaymentQrDialog = false }
    )
  }
}

@Composable
fun MoreGridCard(
  feature: MoreGridFeature,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 124.dp)
      .clip(RoundedCornerShape(16.dp))
      .clickable { feature.onClick() }
      .testTag("more_grid_item_${feature.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(feature.iconTint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = feature.icon,
          contentDescription = feature.title,
          tint = feature.iconTint,
          modifier = Modifier.size(22.dp)
        )
      }

      Text(
        text = feature.title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      Text(
        text = feature.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        lineHeight = 16.sp
      )
    }
  }
}
