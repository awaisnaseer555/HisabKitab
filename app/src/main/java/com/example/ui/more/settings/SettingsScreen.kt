package com.example.ui.more.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppMode
import com.example.domain.model.AppStrings
import com.example.service.ShareService
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.HisabKitabViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  viewModel: HisabKitabViewModel,
  onBackClick: () -> Unit,
  onNavigateToCloudSync: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val lang = userPrefs.language

  var showCurrencyDialog by remember { mutableStateOf(false) }
  var showLanguageDialog by remember { mutableStateOf(false) }
  var showProfileDialog by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("settings_screen"),
    topBar = {
      TopAppBar(
        title = { Text(AppStrings.get("settings", lang)) },
        navigationIcon = {
          IconButton(onClick = onBackClick) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        }
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
      contentPadding = PaddingValues(top = 16.dp, bottom = 60.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Profile Card
      item {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { showProfileDialog = true },
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.Person, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(userPrefs.userName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("${userPrefs.userEmail} • ${userPrefs.userPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            Text("Edit", color = EmeraldPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
        }
      }

      item {
        Text("Preferences", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
      }

      // App Mode Selector (Easy Mode vs Full Mode)
      item {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .testTag("setting_app_mode_card"),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Tune, contentDescription = null, tint = EmeraldPrimary)
              Spacer(modifier = Modifier.size(16.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = AppStrings.get("app_mode", lang),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold
                )
                Text(
                  text = when (userPrefs.appMode) {
                    AppMode.EASY -> AppStrings.get("easy_mode", lang)
                    AppMode.FULL -> AppStrings.get("full_mode", lang)
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.outline
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              FilterChip(
                selected = userPrefs.appMode == AppMode.EASY,
                onClick = {
                  if (userPrefs.appMode != AppMode.EASY) {
                    viewModel.setAppMode(AppMode.EASY)
                    Toast.makeText(viewModel.getApplication(), "Easy Mode enabled", Toast.LENGTH_SHORT).show()
                  }
                },
                label = { Text(AppStrings.get("easy_mode", lang)) },
                leadingIcon = {
                  Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("chip_mode_easy")
              )
              FilterChip(
                selected = userPrefs.appMode == AppMode.FULL,
                onClick = {
                  if (userPrefs.appMode != AppMode.FULL) {
                    viewModel.setAppMode(AppMode.FULL)
                    Toast.makeText(viewModel.getApplication(), "Full Mode enabled", Toast.LENGTH_SHORT).show()
                  }
                },
                label = { Text(AppStrings.get("full_mode", lang)) },
                leadingIcon = {
                  Icon(Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("chip_mode_full")
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
              text = when (userPrefs.appMode) {
                AppMode.EASY -> AppStrings.get("easy_mode_desc", lang)
                AppMode.FULL -> AppStrings.get("full_mode_desc", lang)
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      // Currency
      item {
        SettingTile(
          icon = Icons.Default.MonetizationOn,
          title = "Active Currency",
          subtitle = "${userPrefs.currency} (Default)",
          onClick = { showCurrencyDialog = true }
        )
      }

      // Language
      item {
        SettingTile(
          icon = Icons.Default.Language,
          title = "App Language",
          subtitle = userPrefs.language.displayName,
          onClick = { showLanguageDialog = true }
        )
      }

      // Appearance Theme Selector (Light, Dark, System)
      item {
        Surface(
          modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              val themeIcon = when (userPrefs.isDarkMode) {
                true -> Icons.Default.DarkMode
                false -> Icons.Default.LightMode
                null -> Icons.Default.SettingsBrightness
              }
              Icon(themeIcon, contentDescription = null, tint = EmeraldPrimary)
              Spacer(modifier = Modifier.size(16.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(AppStrings.get("theme", lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                  text = when (userPrefs.isDarkMode) {
                    true -> AppStrings.get("dark_mode", lang)
                    false -> AppStrings.get("light_mode", lang)
                    null -> "System Default"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.outline
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              FilterChip(
                selected = userPrefs.isDarkMode == false,
                onClick = { viewModel.setTheme(false) },
                label = { Text(AppStrings.get("light_mode", lang)) },
                leadingIcon = { Icon(Icons.Default.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f)
              )
              FilterChip(
                selected = userPrefs.isDarkMode == true,
                onClick = { viewModel.setTheme(true) },
                label = { Text(AppStrings.get("dark_mode", lang)) },
                leadingIcon = { Icon(Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f)
              )
              FilterChip(
                selected = userPrefs.isDarkMode == null,
                onClick = { viewModel.setTheme(null) },
                label = { Text("Auto") },
                leadingIcon = { Icon(Icons.Default.SettingsBrightness, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(0.9f)
              )
            }
          }
        }
      }

      // Security PIN / Lock
      item {
        Surface(
          modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = EmeraldPrimary)
            Spacer(modifier = Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("App Security Lock", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text("Require biometric/PIN verification", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            Switch(
              checked = userPrefs.isAppLocked,
              onCheckedChange = { enabled ->
                viewModel.setAppLock(enabled)
                Toast.makeText(viewModel.getApplication(), if (enabled) "App lock enabled" else "App lock disabled", Toast.LENGTH_SHORT).show()
              }
            )
          }
        }
      }

      item {
        Text("Data Management & Sharing", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
      }

      // Share Financial Statement
      item {
        SettingTile(
          icon = Icons.Default.Share,
          title = AppStrings.get("share_whatsapp", lang),
          subtitle = "Share statement summary via WhatsApp or other apps",
          onClick = {
            viewModel.generateAndShareReport("Financial_Statement", preferWhatsApp = true)
          }
        )
      }

      // Export PDF Report
      item {
        SettingTile(
          icon = Icons.Default.PictureAsPdf,
          title = AppStrings.get("export_pdf", lang),
          subtitle = "Generate and export full PDF financial statement",
          onClick = {
            viewModel.generateAndShareReport("Financial_Statement", preferWhatsApp = false)
          }
        )
      }

      // Cloud Sync & Cloud Backup
      item {
        SettingTile(
          icon = Icons.Default.CloudSync,
          title = "Cloud Sync & Cloud Backup",
          subtitle = "Continuous Firebase sync, snapshots, receipts & CSV/JSON export",
          onClick = onNavigateToCloudSync
        )
      }

      // Backup JSON
      item {
        SettingTile(
          icon = Icons.Default.FileDownload,
          title = "Export JSON Backup",
          subtitle = "Create local offline backup of accounts and transactions",
          onClick = {
            viewModel.exportJson()
          }
        )
      }

      // About
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
          Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("HisabKitab v1.0.0", fontWeight = FontWeight.Bold)
            Text("Apne Paisay Ka Mukammal Hisab", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Offline-first • Shariah-compliant • Safe local persistence", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
          }
        }
      }
    }
  }

  if (showCurrencyDialog) {
    CurrencySelectionDialog(
      currentCurrency = userPrefs.currency,
      onDismiss = { showCurrencyDialog = false },
      onSelect = { curr ->
        viewModel.setCurrency(curr)
        showCurrencyDialog = false
      }
    )
  }

  if (showLanguageDialog) {
    LanguageSelectionDialog(
      currentLanguage = userPrefs.language,
      onDismiss = { showLanguageDialog = false },
      onSelect = { langChoice ->
        viewModel.setLanguage(langChoice)
        showLanguageDialog = false
      }
    )
  }

  if (showProfileDialog) {
    EditProfileDialog(
      currentName = userPrefs.userName,
      currentEmail = userPrefs.userEmail,
      currentPhone = userPrefs.userPhone,
      onDismiss = { showProfileDialog = false },
      onSave = { name, email, phone ->
        viewModel.updateProfile(name, email, phone)
        showProfileDialog = false
      }
    )
  }
}

@Composable
fun SettingTile(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable { onClick() },
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(icon, contentDescription = null, tint = EmeraldPrimary)
      Spacer(modifier = Modifier.size(16.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
      }
    }
  }
}

@Composable
fun CurrencySelectionDialog(
  currentCurrency: String,
  onDismiss: () -> Unit,
  onSelect: (String) -> Unit
) {
  val currencies = listOf("PKR", "USD", "EUR", "GBP", "SAR", "AED", "INR", "CAD")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Select Primary Currency") },
    text = {
      Column {
        currencies.forEach { curr ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelect(curr) }
              .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            RadioButton(selected = currentCurrency == curr, onClick = { onSelect(curr) })
            Text(curr, modifier = Modifier.padding(start = 12.dp), fontWeight = FontWeight.Medium)
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

@Composable
fun LanguageSelectionDialog(
  currentLanguage: AppLanguage,
  onDismiss: () -> Unit,
  onSelect: (AppLanguage) -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Select Language") },
    text = {
      Column {
        AppLanguage.values().forEach { lang ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelect(lang) }
              .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            RadioButton(selected = currentLanguage == lang, onClick = { onSelect(lang) })
            Text(lang.displayName, modifier = Modifier.padding(start = 12.dp), fontWeight = FontWeight.Medium)
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

@Composable
fun EditProfileDialog(
  currentName: String,
  currentEmail: String,
  currentPhone: String,
  onDismiss: () -> Unit,
  onSave: (name: String, email: String, phone: String) -> Unit
) {
  var name by remember { mutableStateOf(currentName) }
  var email by remember { mutableStateOf(currentEmail) }
  var phone by remember { mutableStateOf(currentPhone) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit User Profile", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(onClick = { onSave(name, email, phone) }) { Text("Save") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
