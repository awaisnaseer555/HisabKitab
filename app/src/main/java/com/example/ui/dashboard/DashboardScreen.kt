package com.example.ui.dashboard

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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppMode
import com.example.domain.model.AppStrings
import com.example.domain.model.DateFilter
import com.example.domain.model.TransactionType
import com.example.domain.model.formatCurrency
import com.example.domain.model.formatDate
import com.example.domain.model.formatDateTime
import com.example.service.auth.AuthUiState
import com.example.ui.dialogs.LanguageSelectionDialog
import com.example.ui.dialogs.PaymentQrDialog
import com.example.ui.dialogs.SmartSmsParserDialog
import com.example.ui.theme.*
import com.example.ui.viewmodel.CategorySpending
import com.example.ui.viewmodel.DashboardMetrics
import com.example.ui.viewmodel.HisabKitabViewModel

@Composable
fun DashboardScreen(
  viewModel: HisabKitabViewModel,
  onNavigateToTransactions: () -> Unit,
  onNavigateToAccounts: () -> Unit,
  onNavigateToReports: () -> Unit,
  onAddIncomeClick: () -> Unit,
  onAddExpenseClick: () -> Unit,
  onTransferClick: () -> Unit,
  onNavigateToSplitBill: () -> Unit = {},
  onNavigateToKhata: () -> Unit = {},
  onNavigateToSettings: () -> Unit = {},
  onNavigateToCloudSync: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
  val filteredTransactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
  val selectedDateFilter by viewModel.selectedDateFilter.collectAsStateWithLifecycle()
  val categoryBreakdown by viewModel.expenseCategoryBreakdown.collectAsStateWithLifecycle()
  val financialHealth by viewModel.financialHealth.collectAsStateWithLifecycle()
  val accounts by viewModel.accounts.collectAsStateWithLifecycle()
  val authState by viewModel.authUiState.collectAsStateWithLifecycle()
  val syncSummary by viewModel.syncSummary.collectAsStateWithLifecycle()

  val currency = userPrefs.currency
  val lang = userPrefs.language
  val isDark = userPrefs.isDarkMode ?: false

  var showQuickMenu by remember { mutableStateOf(false) }
  var showLanguageDialog by remember { mutableStateOf(false) }
  var showSmartSmsDialog by remember { mutableStateOf(false) }
  var showPaymentQrDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("dashboard_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Top Greeting & Action Cluster
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = AppStrings.get("app_name", lang),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = AppStrings.get("tagline", lang),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline
          )
          if (userPrefs.appMode == AppMode.EASY) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = EmeraldPrimary.copy(alpha = 0.12f),
              modifier = Modifier
                .padding(top = 4.dp)
                .clickable { onNavigateToSettings() }
                .testTag("dashboard_easy_mode_badge")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  text = AppStrings.get("easy_mode", lang),
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = EmeraldPrimary
                )
              }
            }
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          // Live Cloud Sync Status Badge
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = when {
              syncSummary.isSyncing -> EmeraldPrimary.copy(alpha = 0.15f)
              authState is AuthUiState.Authenticated && syncSummary.pendingCount > 0 -> GoldAccent.copy(alpha = 0.18f)
              authState is AuthUiState.Authenticated -> EmeraldPrimary.copy(alpha = 0.12f)
              else -> MaterialTheme.colorScheme.surfaceVariant
            },
            modifier = Modifier
              .clickable { onNavigateToCloudSync() }
              .testTag("dashboard_sync_status_badge")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (syncSummary.isSyncing) {
                CircularProgressIndicator(
                  modifier = Modifier.size(14.dp),
                  strokeWidth = 2.dp,
                  color = EmeraldPrimary
                )
                Spacer(Modifier.width(4.dp))
                Text("Syncing", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)
              } else if (authState is AuthUiState.Authenticated) {
                if (syncSummary.pendingCount > 0) {
                  Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = "Pending Sync",
                    tint = GoldAccent,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(Modifier.width(4.dp))
                  Text("${syncSummary.pendingCount}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
                } else {
                  Icon(
                    imageVector = Icons.Default.CloudDone,
                    contentDescription = "Synced",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(Modifier.width(4.dp))
                  Text("Synced", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)
                }
              } else {
                Icon(
                  imageVector = Icons.Default.CloudSync,
                  contentDescription = "Local Mode",
                  tint = MaterialTheme.colorScheme.outline,
                  modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Offline", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
              }
            }
          }

          Spacer(modifier = Modifier.width(4.dp))

          // Clean quick-access dropdown menu
          Box {
            IconButton(
              onClick = { showQuickMenu = true },
              modifier = Modifier.testTag("dashboard_quick_menu_button")
            ) {
              Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Quick Options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            DropdownMenu(
              expanded = showQuickMenu,
              onDismissRequest = { showQuickMenu = false }
            ) {
              // Quick Language change
              DropdownMenuItem(
                text = {
                  Column {
                    Text(
                      text = AppStrings.get("language", lang).ifEmpty { "Language" },
                      fontWeight = FontWeight.Medium
                    )
                    Text(
                      text = lang.displayName,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.outline
                    )
                  }
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                  )
                },
                onClick = {
                  showQuickMenu = false
                  showLanguageDialog = true
                },
                modifier = Modifier.testTag("menu_item_language")
              )

              // Quick Dark / Light mode toggle
              DropdownMenuItem(
                text = {
                  Column {
                    Text(
                      text = AppStrings.get("theme", lang).ifEmpty { "Theme" },
                      fontWeight = FontWeight.Medium
                    )
                    Text(
                      text = if (isDark) AppStrings.get("dark_mode", lang) else AppStrings.get("light_mode", lang),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.outline
                    )
                  }
                },
                leadingIcon = {
                  Icon(
                    imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = null,
                    tint = if (isDark) GoldAccent else EmeraldPrimary
                  )
                },
                onClick = {
                  showQuickMenu = false
                  val currentDark = userPrefs.isDarkMode ?: false
                  viewModel.setTheme(!currentDark)
                },
                modifier = Modifier.testTag("menu_item_theme")
              )

              // Quick Share statement via WhatsApp
              DropdownMenuItem(
                text = {
                  Text(
                    text = AppStrings.get("share_whatsapp", lang),
                    fontWeight = FontWeight.Medium
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    tint = IncomeGreen
                  )
                },
                onClick = {
                  showQuickMenu = false
                  viewModel.generateAndShareReport("Financial_Statement", preferWhatsApp = true)
                },
                modifier = Modifier.testTag("menu_item_share")
              )

              // Quick Export statement PDF
              DropdownMenuItem(
                text = {
                  Text(
                    text = AppStrings.get("export_pdf", lang),
                    fontWeight = FontWeight.Medium
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                  )
                },
                onClick = {
                  showQuickMenu = false
                  viewModel.generateAndShareReport("Financial_Statement", preferWhatsApp = false)
                },
                modifier = Modifier.testTag("menu_item_pdf")
              )

              HorizontalDivider()

              // Cloud Sync & Backup
              DropdownMenuItem(
                text = {
                  Column {
                    Text(
                      text = "Cloud Sync & Backup",
                      fontWeight = FontWeight.Medium
                    )
                    Text(
                      text = if (authState is AuthUiState.Authenticated) "Multi-device continuous sync" else "Offline-first • Tap to connect",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.outline
                    )
                  }
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = null,
                    tint = EmeraldPrimary
                  )
                },
                onClick = {
                  showQuickMenu = false
                  onNavigateToCloudSync()
                },
                modifier = Modifier.testTag("menu_item_cloud_sync")
              )

              // Quick navigation to Settings
              DropdownMenuItem(
                text = {
                  Text(
                    text = AppStrings.get("settings", lang),
                    fontWeight = FontWeight.Medium
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                },
                onClick = {
                  showQuickMenu = false
                  onNavigateToSettings()
                },
                modifier = Modifier.testTag("menu_item_settings")
              )
            }
          }
        }
      }
    }

    // Modern Unified Hero Gradient Balance Card
    item {
      HeroNetWorthCard(
        metrics = metrics,
        currency = currency,
        lang = lang,
        isDark = isDark,
        onAccountsClick = onNavigateToAccounts,
        onIncomeClick = onAddIncomeClick,
        onExpenseClick = onAddExpenseClick
      )
    }

    // Quick Action Bar (Add Income, Add Expense, Transfer)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Income Button
        Surface(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onAddIncomeClick() }
            .testTag("quick_add_income_btn"),
          color = if (isDark) StormyTeal300.copy(alpha = 0.6f) else IncomeGreenSoft,
          shape = RoundedCornerShape(16.dp)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Box(
              modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(IncomeGreen),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text("Income", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = IncomeGreen)
          }
        }

        // Expense Button
        Surface(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onAddExpenseClick() }
            .testTag("quick_add_expense_btn"),
          color = if (isDark) Color(0xFF4C0519).copy(alpha = 0.5f) else ExpenseRedSoft,
          shape = RoundedCornerShape(16.dp)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Box(
              modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(ExpenseRed),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.Remove, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text("Expense", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ExpenseRed)
          }
        }

        // Transfer Button
        Surface(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onTransferClick() }
            .testTag("quick_transfer_btn"),
          color = if (isDark) PacificBlue200.copy(alpha = 0.6f) else TransferBlueSoft,
          shape = RoundedCornerShape(16.dp)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Box(
              modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(TransferBlue),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text("Transfer", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TransferBlue)
          }
        }
      }
    }

    // Easy Mode Primary Feature Shortcuts (Record Sheets, People/Khata, Monthly Summary, Settings)
    if (userPrefs.appMode == AppMode.EASY) {
      item {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            EasyModeShortcutCard(
              title = AppStrings.get("record_sheets", lang),
              subtitle = "Ledger sheets",
              icon = Icons.Default.Description,
              iconTint = PacificBlue500,
              onClick = onNavigateToTransactions,
              modifier = Modifier.weight(1f).testTag("easy_shortcut_sheets")
            )
            EasyModeShortcutCard(
              title = AppStrings.get("people_khata", lang),
              subtitle = "Contacts & Khata",
              icon = Icons.Default.People,
              iconTint = EmeraldPrimary,
              onClick = onNavigateToKhata,
              modifier = Modifier.weight(1f).testTag("easy_shortcut_people")
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            EasyModeShortcutCard(
              title = AppStrings.get("monthly_summary", lang),
              subtitle = "Reports & stats",
              icon = Icons.Default.Assessment,
              iconTint = AmberGlow500,
              onClick = onNavigateToReports,
              modifier = Modifier.weight(1f).testTag("easy_shortcut_reports")
            )
            EasyModeShortcutCard(
              title = AppStrings.get("settings", lang),
              subtitle = "App settings",
              icon = Icons.Default.Settings,
              iconTint = StormyTeal500,
              onClick = onNavigateToSettings,
              modifier = Modifier.weight(1f).testTag("easy_shortcut_settings")
            )
          }
        }
      }

      // Easy Mode Monthly Summary Card
      item {
        EasyModeMonthlySummaryCard(
          metrics = metrics,
          currency = currency,
          lang = lang,
          onReportsClick = onNavigateToReports
        )
      }
    }

    // Period Filter Chips
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        DateFilter.values().forEach { filter ->
          FilterChip(
            selected = selectedDateFilter == filter,
            onClick = { viewModel.setDateFilter(filter) },
            label = { Text(filter.label) },
            shape = RoundedCornerShape(20.dp),
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = Color.White
            )
          )
        }
      }
    }

    // Financial Intelligence & Cash Runway (Full Mode only)
    if (userPrefs.appMode == AppMode.FULL) {
      item {
        FinancialHealthCard(
          health = financialHealth,
          currency = currency,
          onOpenSmartSms = { showSmartSmsDialog = true },
          onOpenSplitBill = onNavigateToSplitBill,
          onOpenPaymentQr = { showPaymentQrDialog = true },
          onPayBill = { bill ->
            val defaultAccount = accounts.firstOrNull()
            if (defaultAccount != null) {
              viewModel.payUpcomingRecurringBill(bill, defaultAccount.id)
            }
          }
        )
      }
    }

    // Receivables vs Payables Dual Card (Full Mode only)
    if (userPrefs.appMode == AppMode.FULL) {
      item {
        ReceivablesPayablesCard(metrics = metrics, currency = currency, lang = lang)
      }

      // Top Spending Categories
      if (categoryBreakdown.isNotEmpty()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                "Top Spending Categories",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.height(10.dp))
              categoryBreakdown.take(4).forEach { item ->
                CategoryProgressRow(item = item, currency = currency)
                Spacer(modifier = Modifier.height(8.dp))
              }
            }
          }
        }
      }
    }

    // Recent Transactions Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          AppStrings.get("recent_transactions", lang),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        Text(
          "See All",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onNavigateToTransactions() }
            .padding(4.dp)
        )
      }
    }

    // Recent Transaction List Items
    if (filteredTransactions.isEmpty()) {
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text("No transactions for selected period.", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Tap '+ Income' or '- Expense' to record your first entry.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
          }
        }
      }
    } else {
      items(filteredTransactions.take(8)) { tx ->
        TransactionItemRow(
          tx = tx,
          currency = currency,
          onDelete = { viewModel.deleteTransaction(tx.id) }
        )
      }
    }
  }

  if (showLanguageDialog) {
    LanguageSelectionDialog(
      currentLanguage = lang,
      onDismiss = { showLanguageDialog = false },
      onSelect = { selectedLang ->
        viewModel.setLanguage(selectedLang)
        showLanguageDialog = false
      }
    )
  }

  if (showSmartSmsDialog) {
    SmartSmsParserDialog(
      accounts = accounts,
      onSaveParsedTransaction = { amountPaisa, type, category, accountId, description, vendor ->
        viewModel.addTransaction(
          type = type,
          amountPaisa = amountPaisa,
          sourceAccountId = if (type == TransactionType.EXPENSE) accountId else null,
          destinationAccountId = if (type == TransactionType.INCOME) accountId else null,
          category = category,
          description = description,
          vendorOrSource = vendor,
          dateMillis = System.currentTimeMillis()
        )
        showSmartSmsDialog = false
      },
      onDismiss = { showSmartSmsDialog = false }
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
fun HeroNetWorthCard(
  metrics: DashboardMetrics,
  currency: String,
  lang: AppLanguage,
  isDark: Boolean,
  onAccountsClick: () -> Unit,
  onIncomeClick: () -> Unit,
  onExpenseClick: () -> Unit
) {
  val gradientColors = if (isDark) {
    HeroGradientDark
  } else {
    HeroGradientPrimary
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .background(Brush.linearGradient(colors = gradientColors))
      .padding(20.dp)
  ) {
    Column {
      // Top row: Title + Accounts Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = AppStrings.get("total_balance", lang),
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(18.dp)
          )
        }
        IconButton(
          onClick = onAccountsClick,
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.2f))
        ) {
          Icon(
            imageVector = Icons.Default.AccountBalance,
            contentDescription = "View Accounts",
            tint = Color.White,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Main Large Balance
      Text(
        text = formatCurrency(metrics.totalBalancePaisa, currency),
        color = Color.White,
        fontSize = 32.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp
      )

      Spacer(modifier = Modifier.height(18.dp))

      // In-Card Income & Expense Dual Metric Pills
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Income Pill
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.18f))
            .clickable { onIncomeClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.ArrowDownward,
                contentDescription = null,
                tint = SkyBlue800,
                modifier = Modifier.size(16.dp)
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = AppStrings.get("income", lang),
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
              )
              Text(
                text = formatCurrency(metrics.periodIncomePaisa, currency),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        // Expense Pill
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.18f))
            .clickable { onExpenseClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.ArrowUpward,
                contentDescription = null,
                tint = Color(0xFFFECDD3),
                modifier = Modifier.size(16.dp)
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = AppStrings.get("expense", lang),
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
              )
              Text(
                text = formatCurrency(metrics.periodExpensePaisa, currency),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Net Worth & Net Cash Flow subtle strip
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.Black.copy(alpha = 0.18f))
          .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("Net Worth: ", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
          Text(
            formatCurrency(metrics.estimatedNetWorthPaisa, currency),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("Cash Flow: ", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
          val flowSign = if (metrics.netCashFlowPaisa >= 0) "+" else ""
          Text(
            "$flowSign${formatCurrency(metrics.netCashFlowPaisa, currency)}",
            color = if (metrics.netCashFlowPaisa >= 0) SkyBlue700 else Color(0xFFFCA5A5),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
          )
        }
      }
    }
  }
}

@Composable
fun ReceivablesPayablesCard(
  metrics: DashboardMetrics,
  currency: String,
  lang: AppLanguage
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          AppStrings.get("receivables", lang),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.outline
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          formatCurrency(metrics.totalReceivablesPaisa, currency),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = IncomeGreen
        )
      }
      Box(
        modifier = Modifier
          .width(1.dp)
          .height(30.dp)
          .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
      )
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(start = 16.dp)
      ) {
        Text(
          AppStrings.get("payables", lang),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.outline
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          formatCurrency(metrics.totalPayablesPaisa, currency),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = ExpenseRed
        )
      }
    }
  }
}

@Composable
fun CategoryProgressRow(item: CategorySpending, currency: String) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(item.category, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
      Text(
        "${formatCurrency(item.amountPaisa, currency)} (${item.percentage.toInt()}%)",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = ExpenseRed
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    LinearProgressIndicator(
      progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(CircleShape),
      color = ExpenseRed,
      trackColor = MaterialTheme.colorScheme.surfaceVariant
    )
  }
}

fun getCategoryIcon(category: String, type: TransactionType): ImageVector {
  val lower = category.lowercase()
  return when {
    lower.contains("shop") || lower.contains("cloth") || lower.contains("store") || lower.contains("mart") || lower.contains("laptop") -> Icons.Default.ShoppingCart
    lower.contains("food") || lower.contains("restaurant") || lower.contains("cafe") || lower.contains("dinner") || lower.contains("lunch") || lower.contains("burger") || lower.contains("pizza") || lower.contains("tea") -> Icons.Default.Restaurant
    lower.contains("travel") || lower.contains("fuel") || lower.contains("petrol") || lower.contains("uber") || lower.contains("ride") || lower.contains("car") || lower.contains("bus") -> Icons.Default.DirectionsCar
    lower.contains("bill") || lower.contains("electric") || lower.contains("water") || lower.contains("gas") || lower.contains("rent") || lower.contains("wifi") || lower.contains("internet") -> Icons.Default.Receipt
    lower.contains("salary") || lower.contains("wage") || lower.contains("profit") || lower.contains("freelance") || lower.contains("bonus") || lower.contains("paypal") -> Icons.Default.Payments
    lower.contains("health") || lower.contains("doctor") || lower.contains("medic") || lower.contains("hospital") -> Icons.Default.LocalHospital
    lower.contains("education") || lower.contains("school") || lower.contains("college") || lower.contains("course") || lower.contains("book") -> Icons.Default.School
    type == TransactionType.TRANSFER -> Icons.Default.SwapHoriz
    type == TransactionType.INCOME -> Icons.Default.ArrowDownward
    else -> Icons.Default.Category
  }
}

@Composable
fun TransactionItemRow(
  tx: TransactionEntity,
  currency: String,
  onDelete: () -> Unit,
  onEdit: (() -> Unit)? = null
) {
  val isIncome = tx.type == TransactionType.INCOME
  val isExpense = tx.type == TransactionType.EXPENSE
  val isTransfer = tx.type == TransactionType.TRANSFER

  val iconColor = when {
    isIncome -> IncomeGreen
    isExpense -> ExpenseRed
    isTransfer -> TransferBlue
    else -> GoldAccent
  }

  val softBgColor = when {
    isIncome -> IncomeGreenSoft
    isExpense -> ExpenseRedSoft
    isTransfer -> TransferBlueSoft
    else -> AmberGlow900
  }

  val categoryIcon = getCategoryIcon(tx.category, tx.type)

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .then(if (onEdit != null) Modifier.clickable { onEdit() } else Modifier),
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(16.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    tonalElevation = 1.dp
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Squircle category icon with soft pastel background
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(softBgColor),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = categoryIcon,
          contentDescription = null,
          tint = iconColor,
          modifier = Modifier.size(22.dp)
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (tx.description.isNotBlank()) tx.description else tx.category,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          // Category Tag (Secondary: Sage Green)
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(6.dp)
          ) {
            Text(
              text = tx.category,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
          Text(
            text = formatDateTime(tx.dateMillis),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            fontSize = 11.sp
          )
        }
      }

      Column(horizontalAlignment = Alignment.End) {
        val sign = if (isIncome) "+ " else if (isExpense) "- " else ""
        Text(
          text = sign + formatCurrency(tx.amountPaisa, currency),
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.ExtraBold,
          color = iconColor
        )
        Text(
          text = tx.type.displayName,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.outline,
          fontSize = 11.sp
        )
      }

      if (onEdit != null) {
        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
          Icon(
            Icons.Default.Edit,
            contentDescription = "Edit",
            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
            modifier = Modifier.size(16.dp)
          )
        }
      }

      IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
        Icon(
          Icons.Default.Delete,
          contentDescription = "Delete",
          tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

@Composable
private fun EasyModeShortcutCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  iconTint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable { onClick() },
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(iconTint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.outline,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
private fun EasyModeMonthlySummaryCard(
  metrics: DashboardMetrics,
  currency: String,
  lang: AppLanguage,
  onReportsClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable { onReportsClick() }
      .testTag("easy_mode_monthly_summary_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = AppStrings.get("monthly_summary", lang),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        Icon(
          imageVector = Icons.Default.ArrowForward,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp)
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        // Income
        Column {
          Text(AppStrings.get("income", lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
          Text(
            text = formatCurrency(metrics.currentMonthIncomePaisa, currency),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = IncomeGreen
          )
        }

        // Expense
        Column {
          Text(AppStrings.get("expense", lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
          Text(
            text = formatCurrency(metrics.currentMonthExpensePaisa, currency),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ExpenseRed
          )
        }

        // Net Cash Flow
        Column {
          Text(AppStrings.get("net_cash_flow", lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
          val net = metrics.netCashFlowPaisa
          Text(
            text = "${if (net >= 0) "+" else ""}${formatCurrency(net, currency)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (net >= 0) IncomeGreen else ExpenseRed
          )
        }
      }
    }
  }
}

