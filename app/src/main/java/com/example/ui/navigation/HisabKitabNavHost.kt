package com.example.ui.navigation

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.AppStrings
import com.example.domain.model.TransactionType
import com.example.ui.accounts.AccountsScreen
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dialogs.AddAccountDialog
import com.example.ui.dialogs.AddTransactionDialog
import com.example.ui.dialogs.TransferDialog
import com.example.ui.more.MoreScreen
import com.example.ui.more.budgets.BudgetsScreen
import com.example.ui.more.khata.KhataLedgersScreen
import com.example.ui.more.loans.LoansScreen
import com.example.ui.more.recurring.RecurringScreen
import com.example.ui.more.savings.SavingsGoalsScreen
import com.example.ui.more.settings.SettingsScreen
import com.example.ui.more.split.SplitBillScreen
import com.example.ui.more.sync.CloudSyncScreen
import com.example.ui.more.zakat.ZakatCalculatorScreen
import com.example.ui.reports.ReportsScreen
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedSoft
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenSoft
import com.example.ui.theme.PacificBlue500
import com.example.ui.theme.TransferBlue
import com.example.ui.theme.TransferBlueSoft
import com.example.ui.transactions.TransactionsScreen
import com.example.ui.viewmodel.HisabKitabViewModel

sealed class Screen(val route: String, val stringKey: String, val icon: ImageVector) {
  object Dashboard : Screen("dashboard", "dashboard", Icons.Default.Dashboard)
  object Transactions : Screen("transactions", "transactions", Icons.Default.ReceiptLong)
  object Accounts : Screen("accounts", "accounts", Icons.Default.AccountBalance)
  object Reports : Screen("reports", "reports", Icons.Default.Assessment)
  object More : Screen("more", "more", Icons.Default.GridView)

  // Sub destinations
  object Khata : Screen("more_khata", "khata_ledgers", Icons.Default.Dashboard)
  object Loans : Screen("more_loans", "loans", Icons.Default.Dashboard)
  object Zakat : Screen("more_zakat", "zakat_calc", Icons.Default.Dashboard)
  object Budgets : Screen("more_budgets", "budgets", Icons.Default.Dashboard)
  object Savings : Screen("more_savings", "savings_goals", Icons.Default.Dashboard)
  object Recurring : Screen("more_recurring", "recurring", Icons.Default.Dashboard)
  object Settings : Screen("more_settings", "settings", Icons.Default.Dashboard)
  object CloudSync : Screen("more_cloud_sync", "cloud_sync", Icons.Default.CloudSync)
  object SplitBill : Screen("more_split_bill", "split_bill", Icons.Default.CallSplit)
}

val bottomNavItems = listOf(
  Screen.Dashboard,
  Screen.Transactions,
  Screen.Accounts,
  Screen.Reports,
  Screen.More
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HisabKitabApp(
  viewModel: HisabKitabViewModel,
  navController: NavHostController = rememberNavController()
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val accounts by viewModel.accounts.collectAsStateWithLifecycle()
  val sheets by viewModel.sheets.collectAsStateWithLifecycle()
  val currentSheetFilter by viewModel.selectedSheetFilter.collectAsStateWithLifecycle()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route

  var showAddTxDialog by remember { mutableStateOf(false) }
  var txDialogInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
  var showTransferDialog by remember { mutableStateOf(false) }
  var showAddAccountDialog by remember { mutableStateOf(false) }
  var showQuickActionSheet by remember { mutableStateOf(false) }

  val context = LocalContext.current
  val activity = context as? Activity
  LaunchedEffect(activity?.intent) {
    val shortcutAction = activity?.intent?.getStringExtra("shortcut_action")
    when (shortcutAction) {
      "add_expense" -> {
        txDialogInitialType = TransactionType.EXPENSE
        showAddTxDialog = true
      }
      "add_income" -> {
        txDialogInitialType = TransactionType.INCOME
        showAddTxDialog = true
      }
      "split_bill" -> {
        navController.navigate(Screen.SplitBill.route)
      }
    }
    activity?.intent?.removeExtra("shortcut_action")
  }

  val isImeVisible = WindowInsets.isImeVisible
  val showBottomBar = bottomNavItems.any { it.route == currentRoute } && !isImeVisible
  val layoutDirection = if (userPrefs.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

  CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    Scaffold(
      modifier = Modifier
        .fillMaxSize()
        .imePadding()
        .testTag("hisabkitab_app_scaffold"),
      bottomBar = {
        if (showBottomBar) {
          Box(modifier = Modifier.fillMaxWidth()) {
            val navItemColors = androidx.compose.material3.NavigationBarItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              indicatorColor = MaterialTheme.colorScheme.primaryContainer,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )

            NavigationBar(
              modifier = Modifier.testTag("bottom_nav_bar"),
              containerColor = MaterialTheme.colorScheme.surface,
              tonalElevation = 6.dp
            ) {
              // 1. Dashboard Tab
              val dashboardSelected = currentRoute == Screen.Dashboard.route
              NavigationBarItem(
                icon = { Icon(Screen.Dashboard.icon, contentDescription = "Dashboard") },
                label = { Text(AppStrings.get("dashboard", userPrefs.language), fontSize = 10.sp) },
                selected = dashboardSelected,
                colors = navItemColors,
                onClick = {
                  navController.navigate(Screen.Dashboard.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                modifier = Modifier.testTag("nav_item_${Screen.Dashboard.route}")
              )

              // 2. Transactions Tab
              val txSelected = currentRoute == Screen.Transactions.route
              NavigationBarItem(
                icon = { Icon(Screen.Transactions.icon, contentDescription = "Transactions") },
                label = { Text(AppStrings.get("transactions", userPrefs.language), fontSize = 10.sp) },
                selected = txSelected,
                colors = navItemColors,
                onClick = {
                  navController.navigate(Screen.Transactions.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                modifier = Modifier.testTag("nav_item_${Screen.Transactions.route}")
              )

              // 3. Center Spacer for Elevated FAB
              NavigationBarItem(
                icon = { Spacer(modifier = Modifier.size(24.dp)) },
                label = { Text("", fontSize = 10.sp) },
                selected = false,
                onClick = { showQuickActionSheet = true },
                enabled = false
              )

              // 4. Reports Tab
              val reportsSelected = currentRoute == Screen.Reports.route
              NavigationBarItem(
                icon = { Icon(Screen.Reports.icon, contentDescription = "Reports") },
                label = { Text(AppStrings.get("reports", userPrefs.language), fontSize = 10.sp) },
                selected = reportsSelected,
                colors = navItemColors,
                onClick = {
                  navController.navigate(Screen.Reports.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                modifier = Modifier.testTag("nav_item_${Screen.Reports.route}")
              )

              // 5. More Tab
              val moreSelected = currentRoute == Screen.More.route || currentRoute == Screen.Accounts.route
              NavigationBarItem(
                icon = { Icon(Screen.More.icon, contentDescription = "More") },
                label = { Text(AppStrings.get("more", userPrefs.language), fontSize = 10.sp) },
                selected = moreSelected,
                colors = navItemColors,
                onClick = {
                  navController.navigate(Screen.More.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                modifier = Modifier.testTag("nav_item_${Screen.More.route}")
              )
            }

            // Elevated Center Floating Action Button
            Box(
              modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-18).dp)
                .size(52.dp)
                .clip(CircleShape)
                .background(
                  Brush.linearGradient(
                    colors = com.example.ui.theme.FabGradient
                  )
                )
                .clickable { showQuickActionSheet = true }
                .testTag("center_quick_add_fab"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Quick Add",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
              )
            }
          }
        }
      }
    ) { innerPadding ->
    NavHost(
      navController = navController,
      startDestination = Screen.Dashboard.route,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .consumeWindowInsets(innerPadding)
    ) {
      composable(Screen.Dashboard.route) {
        DashboardScreen(
          viewModel = viewModel,
          onNavigateToTransactions = { navController.navigate(Screen.Transactions.route) },
          onNavigateToAccounts = { navController.navigate(Screen.Accounts.route) },
          onNavigateToReports = { navController.navigate(Screen.Reports.route) },
          onAddIncomeClick = {
            txDialogInitialType = TransactionType.INCOME
            showAddTxDialog = true
          },
          onAddExpenseClick = {
            txDialogInitialType = TransactionType.EXPENSE
            showAddTxDialog = true
          },
          onTransferClick = { showTransferDialog = true },
          onNavigateToSplitBill = { navController.navigate(Screen.SplitBill.route) },
          onNavigateToKhata = { navController.navigate(Screen.Khata.route) },
          onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
          onNavigateToCloudSync = { navController.navigate(Screen.CloudSync.route) }
        )
      }

      composable(Screen.Transactions.route) {
        TransactionsScreen(
          viewModel = viewModel,
          onAddTransactionClick = {
            txDialogInitialType = TransactionType.EXPENSE
            showAddTxDialog = true
          }
        )
      }

      composable(Screen.Accounts.route) {
        AccountsScreen(
          viewModel = viewModel,
          onAddAccountClick = { showAddAccountDialog = true },
          onTransferClick = { showTransferDialog = true }
        )
      }

      composable(Screen.Reports.route) {
        ReportsScreen(viewModel = viewModel)
      }

      composable(Screen.More.route) {
        MoreScreen(
          viewModel = viewModel,
          onNavigateToKhata = { navController.navigate(Screen.Khata.route) },
          onNavigateToLoans = { navController.navigate(Screen.Loans.route) },
          onNavigateToZakat = { navController.navigate(Screen.Zakat.route) },
          onNavigateToBudgets = { navController.navigate(Screen.Budgets.route) },
          onNavigateToSavings = { navController.navigate(Screen.Savings.route) },
          onNavigateToRecurring = { navController.navigate(Screen.Recurring.route) },
          onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
          onNavigateToCloudSync = { navController.navigate(Screen.CloudSync.route) },
          onNavigateToSplitBill = { navController.navigate(Screen.SplitBill.route) },
          onNavigateToTransactions = { navController.navigate(Screen.Transactions.route) },
          onNavigateToReports = { navController.navigate(Screen.Reports.route) },
          onNavigateToAccounts = { navController.navigate(Screen.Accounts.route) }
        )
      }

      // Sub Destinations
      composable(Screen.SplitBill.route) {
        SplitBillScreen(viewModel = viewModel, onNavigateBack = { navController.popBackStack() })
      }
      composable(Screen.Khata.route) {
        KhataLedgersScreen(viewModel = viewModel, onBackClick = { navController.popBackStack() })
      }

      composable(Screen.Loans.route) {
        LoansScreen(viewModel = viewModel, onBackClick = { navController.popBackStack() })
      }

      composable(Screen.Zakat.route) {
        ZakatCalculatorScreen(viewModel = viewModel, onBackClick = { navController.popBackStack() })
      }

      composable(Screen.Budgets.route) {
        BudgetsScreen(viewModel = viewModel, onBackClick = { navController.popBackStack() })
      }

      composable(Screen.Savings.route) {
        SavingsGoalsScreen(viewModel = viewModel, onBackClick = { navController.popBackStack() })
      }

      composable(Screen.Recurring.route) {
        RecurringScreen(viewModel = viewModel, onBackClick = { navController.popBackStack() })
      }

      composable(Screen.Settings.route) {
        SettingsScreen(
          viewModel = viewModel,
          onBackClick = { navController.popBackStack() },
          onNavigateToCloudSync = { navController.navigate(Screen.CloudSync.route) }
        )
      }

      composable(Screen.CloudSync.route) {
        CloudSyncScreen(viewModel = viewModel, onBackClick = { navController.popBackStack() })
      }
    }
  }

  // Modal Quick Action Bottom Sheet triggered by the Center FAB
  if (showQuickActionSheet) {
    ModalBottomSheet(
      onDismissRequest = { showQuickActionSheet = false },
      containerColor = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 8.dp)
          .padding(bottom = 28.dp)
      ) {
        Text(
          text = "Quick Entry",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Income Option
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
              showQuickActionSheet = false
              txDialogInitialType = TransactionType.INCOME
              showAddTxDialog = true
            },
          color = IncomeGreenSoft,
          shape = RoundedCornerShape(16.dp)
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(IncomeGreen),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text("Add Income", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge, color = IncomeGreen)
              Text("Salary, business deposit, customer receipt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Expense Option
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
              showQuickActionSheet = false
              txDialogInitialType = TransactionType.EXPENSE
              showAddTxDialog = true
            },
          color = ExpenseRedSoft,
          shape = RoundedCornerShape(16.dp)
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(ExpenseRed),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text("Add Expense", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge, color = ExpenseRed)
              Text("Shopping, food, bills, transport, fuel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Transfer Option
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
              showQuickActionSheet = false
              showTransferDialog = true
            },
          color = TransferBlueSoft,
          shape = RoundedCornerShape(16.dp)
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(TransferBlue),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text("Transfer Money", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge, color = TransferBlue)
              Text("Move funds between Bank, Cash, or Wallets", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Split Bill Option
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
              showQuickActionSheet = false
              navController.navigate(Screen.SplitBill.route)
            }
            .testTag("quick_action_split_bill"),
          color = PacificBlue500.copy(alpha = 0.12f),
          shape = RoundedCornerShape(16.dp)
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(PacificBlue500),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.CallSplit, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text("Split Bill (Hisaab Baantna)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge, color = PacificBlue500)
              Text("Divide dinner, fuel, or trip costs among friends", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
          }
        }
      }
    }
  }

  // Common Dialogs
  if (showAddTxDialog) {
    AddTransactionDialog(
      initialType = txDialogInitialType,
      accounts = accounts,
      sheets = sheets,
      initialSheetId = currentSheetFilter,
      currency = userPrefs.currency,
      onDismiss = { showAddTxDialog = false },
      onSave = { type, amountPaisa, accountId, category, desc, notes, dateMillis, sheetId ->
        val srcAcc = if (type == TransactionType.EXPENSE) accountId else null
        val dstAcc = if (type == TransactionType.INCOME) accountId else null
        viewModel.addTransaction(
          type = type,
          amountPaisa = amountPaisa,
          sourceAccountId = srcAcc,
          destinationAccountId = dstAcc,
          category = category,
          description = desc,
          dateMillis = dateMillis,
          sheetId = sheetId,
          notes = notes
        )
        showAddTxDialog = false
      }
    )
  }

  if (showTransferDialog) {
    TransferDialog(
      accounts = accounts,
      currency = userPrefs.currency,
      onDismiss = { showTransferDialog = false },
      onTransfer = { fromId, toId, amountPaisa, notes ->
        viewModel.transferFunds(fromId, toId, amountPaisa, notes)
        showTransferDialog = false
      }
    )
  }

  if (showAddAccountDialog) {
    AddAccountDialog(
      currency = userPrefs.currency,
      onDismiss = { showAddAccountDialog = false },
      onSave = { name, type, openingBal, bankName, accNum, colorHex ->
        viewModel.addAccount(name, type, openingBal, bankName, accNum, colorHex)
        showAddAccountDialog = false
      }
    )
  }
  }
}
