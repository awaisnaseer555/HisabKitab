package com.example.ui.more.sync

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.auth.AuthUiState
import com.example.service.backup.BackupSnapshot
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.HisabKitabViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudSyncScreen(
  viewModel: HisabKitabViewModel,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val activity = context as? Activity

  val authState by viewModel.authUiState.collectAsStateWithLifecycle()
  val syncSummary by viewModel.syncSummary.collectAsStateWithLifecycle()
  val conflicts by viewModel.conflicts.collectAsStateWithLifecycle()
  val availableBackups by viewModel.availableBackups.collectAsStateWithLifecycle()
  val isBackingUp by viewModel.isBackingUp.collectAsStateWithLifecycle()
  val isRestoring by viewModel.isRestoring.collectAsStateWithLifecycle()
  val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()

  var showPhoneAuthDialog by remember { mutableStateOf(false) }
  var isLinkingPhone by remember { mutableStateOf(false) }
  var showMigrateDialog by remember { mutableStateOf(false) }
  var showDeleteAccountDialog by remember { mutableStateOf(false) }
  var restoreTargetBackup by remember { mutableStateOf<BackupSnapshot?>(null) }
  var restoreMergeOption by remember { mutableStateOf(true) }

  LaunchedEffect(authState) {
    if (authState is AuthUiState.Authenticated) {
      viewModel.loadAvailableBackups()
    }
  }

  val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("cloud_sync_screen"),
    topBar = {
      TopAppBar(
        title = { Text("Cloud Sync & Backup") },
        navigationIcon = {
          IconButton(onClick = onBackClick) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(
            onClick = { viewModel.triggerManualSync() },
            enabled = !syncSummary.isSyncing
          ) {
            if (syncSummary.isSyncing) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Default.Refresh, contentDescription = "Sync Now")
            }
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
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

      // 1. Authentication Status Section
      item {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("auth_status_card"),
          colors = CardDefaults.cardColors(
            containerColor = when (authState) {
              is AuthUiState.Authenticated -> EmeraldPrimary.copy(alpha = 0.1f)
              else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            }
          )
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            when (val state = authState) {
              is AuthUiState.Authenticated -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(44.dp)
                      .clip(CircleShape)
                      .background(EmeraldPrimary),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      state.displayName ?: "Connected Account",
                      fontWeight = FontWeight.Bold,
                      style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                      "Cloud UID: users/${state.uid.take(8)}...",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.outline
                    )
                  }
                  OutlinedButton(
                    onClick = { viewModel.signOut() },
                    modifier = Modifier.testTag("sign_out_button")
                  ) {
                    Text("Sign Out", style = MaterialTheme.typography.labelMedium)
                  }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Linked Login Methods", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))

                // Google Provider Row
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                      imageVector = if (state.isGoogleLinked) Icons.Default.CheckCircle else Icons.Default.Email,
                      contentDescription = null,
                      tint = if (state.isGoogleLinked) EmeraldPrimary else MaterialTheme.colorScheme.outline,
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                      Text("Google Account", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                      Text(
                        state.email ?: "Not connected",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.isGoogleLinked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline
                      )
                    }
                  }
                  if (!state.isGoogleLinked) {
                    TextButton(
                      onClick = {
                        activity?.let { act ->
                          viewModel.linkWithGoogle(act) { res ->
                            if (res.isSuccess) {
                              Toast.makeText(context, "Google account linked successfully", Toast.LENGTH_SHORT).show()
                            } else {
                              Toast.makeText(context, res.exceptionOrNull()?.localizedMessage ?: "Linking failed", Toast.LENGTH_SHORT).show()
                            }
                          }
                        }
                      }
                    ) {
                      Text("Link Google", fontSize = 12.sp)
                    }
                  }
                }

                // Phone Provider Row
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                      imageVector = if (state.isPhoneLinked) Icons.Default.CheckCircle else Icons.Default.Phone,
                      contentDescription = null,
                      tint = if (state.isPhoneLinked) EmeraldPrimary else MaterialTheme.colorScheme.outline,
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                      Text("Phone Number", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                      Text(
                        state.phoneNumber ?: "Not connected",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.isPhoneLinked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline
                      )
                    }
                  }
                  if (!state.isPhoneLinked) {
                    TextButton(
                      onClick = {
                        isLinkingPhone = true
                        showPhoneAuthDialog = true
                      }
                    ) {
                      Text("Link Phone", fontSize = 12.sp)
                    }
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text("Cloud Status: Connected & Isolated", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                  TextButton(onClick = { showMigrateDialog = true }) {
                    Text("Upload Local Data", style = MaterialTheme.typography.labelSmall)
                  }
                }
              }

              is AuthUiState.Loading -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  CircularProgressIndicator(modifier = Modifier.size(24.dp))
                  Spacer(modifier = Modifier.width(12.dp))
                  Text("Authenticating with Firebase...")
                }
              }

              else -> {
                Text("Local-Only Mode", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(
                  "Sign in to enable continuous multi-device sync, receipt attachments cloud backup, and snapshot restores.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.outline
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = { activity?.let { viewModel.signInWithGoogle(it) } },
                    modifier = Modifier.weight(1f).testTag("google_sign_in_button")
                  ) {
                    Text("Google Sign-In")
                  }
                  OutlinedButton(
                    onClick = { showPhoneAuthDialog = true },
                    modifier = Modifier.weight(1f).testTag("phone_sign_in_button")
                  ) {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Phone / OTP")
                  }
                }
              }
            }
          }
        }
      }

      // 2. Real-Time Cloud Synchronization Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("sync_status_card"),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                if (syncSummary.isSyncing) Icons.Default.CloudSync else Icons.Default.CloudDone,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(28.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("Continuous Sync Engine", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                val statusText = if (syncSummary.isSyncing) {
                  "Syncing changes with Firestore..."
                } else if (syncSummary.lastSyncMillis != null) {
                  "Last synced: ${dateFormat.format(Date(syncSummary.lastSyncMillis!!))}"
                } else {
                  "Not yet synced"
                }
                Text(statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
              }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Divider()
            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  "${syncSummary.pendingCount} Pending Change(s)",
                  fontWeight = FontWeight.SemiBold,
                  style = MaterialTheme.typography.bodyMedium
                )
                Text(
                  if (syncSummary.pendingCount > 0) "Queued for upload when online" else "All local records in sync",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.outline
                )
              }

              Button(
                onClick = { viewModel.triggerManualSync() },
                enabled = !syncSummary.isSyncing,
                modifier = Modifier.testTag("sync_now_button")
              ) {
                if (syncSummary.isSyncing) {
                  CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Syncing...")
                } else {
                  Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Sync Now")
                }
              }
            }

            syncSummary.syncError?.let { err ->
              Spacer(modifier = Modifier.height(8.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }

      // 3. Conflicts Review Section (if any detected)
      if (conflicts.isNotEmpty()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f))
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sync Conflict Records (${conflicts.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                "Financial records were preserved safely without overwriting. Synced adjustment entries have been automatically created in your ledger for auditability.",
                style = MaterialTheme.typography.bodySmall
              )
              Spacer(modifier = Modifier.height(8.dp))
              conflicts.forEach { c ->
                Text("• ${c.description}", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
      }

      // 4. Cloud Backup Snapshots Section
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Cloud Backup Snapshots", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
          Button(
            onClick = { viewModel.createCloudBackup() },
            enabled = !isBackingUp,
            modifier = Modifier.testTag("create_backup_button")
          ) {
            if (isBackingUp) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
              Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Backup Now")
            }
          }
        }
      }

      backupStatus?.let { status ->
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp)
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(status, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
              TextButton(onClick = { viewModel.clearBackupStatus() }) {
                Text("Dismiss", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
      }

      if (availableBackups.isEmpty()) {
        item {
          Card(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Icon(Icons.Default.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(36.dp))
              Spacer(modifier = Modifier.height(8.dp))
              Text("No cloud snapshots available yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
              Text("Tap 'Backup Now' to create your first cloud snapshot.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
          }
        }
      } else {
        items(availableBackups, key = { it.id }) { snapshot ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.CloudDownload, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(32.dp))
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(dateFormat.format(Date(snapshot.timestamp)), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text("Device: ${snapshot.deviceName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                Text(
                  "${snapshot.accountsCount} Accounts • ${snapshot.transactionsCount} Txns (${snapshot.totalRecords} total items)",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.outline
                )
              }
              OutlinedButton(
                onClick = { restoreTargetBackup = snapshot },
                modifier = Modifier.testTag("restore_button_${snapshot.id}")
              ) {
                Text("Restore", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
      }

      // 5. Data Export Section
      item {
        Text("Data Export (Offline / Local)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
      }

      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          ExportCard(
            title = "JSON Full",
            desc = "Full structured dump",
            icon = Icons.Default.Description,
            modifier = Modifier.weight(1f),
            onClick = { viewModel.exportJson() }
          )
          ExportCard(
            title = "Txns CSV",
            desc = "Excel-ready sheet",
            icon = Icons.Default.FileDownload,
            modifier = Modifier.weight(1f),
            onClick = { viewModel.exportTransactionsCsv() }
          )
        }
      }

      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          ExportCard(
            title = "Accounts CSV",
            desc = "Balances & details",
            icon = Icons.Default.FileDownload,
            modifier = Modifier.weight(1f),
            onClick = { viewModel.exportAccountsCsv() }
          )
          ExportCard(
            title = "Khata CSV",
            desc = "Receivables/Payables",
            icon = Icons.Default.FileDownload,
            modifier = Modifier.weight(1f),
            onClick = { viewModel.exportKhataCsv() }
          )
        }
      }

      // 6. Account Deletion & Purge (Feature 11)
      if (authState is AuthUiState.Authenticated) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f))
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text("Delete Account & Data", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
              Text(
                "Permanently wipes your Firestore cloud data, cloud storage attachments/backups, Firebase credentials, and resets local database.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
              )
              Spacer(modifier = Modifier.height(10.dp))
              Button(
                onClick = { showDeleteAccountDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("delete_account_button")
              ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Account & Purge All")
              }
            }
          }
        }
      }
    }
  }

  // Dialog: Phone Sign-In / Account Linking
  if (showPhoneAuthDialog) {
    PhoneSignInDialog(
      isLinking = isLinkingPhone,
      onDismiss = {
        showPhoneAuthDialog = false
        isLinkingPhone = false
      },
      onSendOtp = { phone, onCodeSent, onError ->
        activity?.let {
          viewModel.sendPhoneOtp(phone, it, onCodeSent, onError)
        }
      },
      onVerifyOtp = { verificationId, code ->
        if (isLinkingPhone) {
          viewModel.linkPhoneCredential(verificationId, code) { res ->
            if (res.isSuccess) {
              Toast.makeText(context, "Phone number linked successfully", Toast.LENGTH_SHORT).show()
            } else {
              Toast.makeText(context, res.exceptionOrNull()?.localizedMessage ?: "Failed to link phone", Toast.LENGTH_SHORT).show()
            }
          }
        } else {
          viewModel.verifyOtpCode(verificationId, code)
        }
        showPhoneAuthDialog = false
        isLinkingPhone = false
      }
    )
  }

  // Dialog: Migrate Local Data
  if (showMigrateDialog) {
    AlertDialog(
      onDismissRequest = { showMigrateDialog = false },
      title = { Text("Upload Local Data to Cloud?") },
      text = {
        Text("Your existing local accounts, transactions, and ledgers will be synchronized into your authenticated cloud account. No records will be deleted.")
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.migrateLocalDataToCloud { count ->
              Toast.makeText(context, "Migrated $count records to cloud", Toast.LENGTH_SHORT).show()
            }
            showMigrateDialog = false
          }
        ) {
          Text("Upload & Sync")
        }
      },
      dismissButton = {
        TextButton(onClick = { showMigrateDialog = false }) { Text("Cancel") }
      }
    )
  }

  // Dialog: Restore Confirmation
  restoreTargetBackup?.let { snapshot ->
    AlertDialog(
      onDismissRequest = { restoreTargetBackup = null },
      title = { Text("Restore From Cloud Backup?") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Backup date: ${dateFormat.format(Date(snapshot.timestamp))}")
          Text("Device: ${snapshot.deviceName}")
          Text("Records: ${snapshot.totalRecords} total items")

          Spacer(modifier = Modifier.height(8.dp))
          Text("Restore Mode:", fontWeight = FontWeight.SemiBold)

          Row(
            modifier = Modifier.fillMaxWidth().clickable { restoreMergeOption = true },
            verticalAlignment = Alignment.CenterVertically
          ) {
            RadioButton(selected = restoreMergeOption, onClick = { restoreMergeOption = true })
            Column(modifier = Modifier.padding(start = 8.dp)) {
              Text("Merge with current data", fontWeight = FontWeight.Medium)
              Text("Keep existing records and append missing ones", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().clickable { restoreMergeOption = false },
            verticalAlignment = Alignment.CenterVertically
          ) {
            RadioButton(selected = !restoreMergeOption, onClick = { restoreMergeOption = false })
            Column(modifier = Modifier.padding(start = 8.dp)) {
              Text("Replace current data", fontWeight = FontWeight.Medium)
              Text("Wipe local data and restore exact snapshot state", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.restoreCloudBackup(snapshot.id, restoreMergeOption)
            restoreTargetBackup = null
          }
        ) {
          Text("Start Restore")
        }
      },
      dismissButton = {
        TextButton(onClick = { restoreTargetBackup = null }) { Text("Cancel") }
      }
    )
  }

  // Dialog: Delete Account Confirmation
  if (showDeleteAccountDialog) {
    var confirmText by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showDeleteAccountDialog = false },
      title = { Text("Permanently Delete Account?", color = MaterialTheme.colorScheme.error) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("This action cannot be undone. Type 'DELETE' to confirm:")
          OutlinedTextField(
            value = confirmText,
            onValueChange = { confirmText = it },
            placeholder = { Text("DELETE") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          enabled = confirmText == "DELETE",
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          onClick = {
            viewModel.deleteAccount { success ->
              if (success) {
                Toast.makeText(context, "Account and data purged successfully", Toast.LENGTH_SHORT).show()
                onBackClick()
              } else {
                Toast.makeText(context, "Failed to completely delete account", Toast.LENGTH_SHORT).show()
              }
            }
            showDeleteAccountDialog = false
          }
        ) {
          Text("Delete Everything")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
fun ExportCard(
  title: String,
  desc: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.clickable { onClick() },
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Icon(icon, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(24.dp))
      Spacer(modifier = Modifier.height(6.dp))
      Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
      Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
    }
  }
}

@Composable
fun PhoneSignInDialog(
  isLinking: Boolean = false,
  onDismiss: () -> Unit,
  onSendOtp: (phone: String, onCodeSent: (String) -> Unit, onError: (String) -> Unit) -> Unit,
  onVerifyOtp: (verificationId: String, code: String) -> Unit
) {
  var phoneNumber by remember { mutableStateOf("+92") }
  var otpCode by remember { mutableStateOf("") }
  var verificationId by remember { mutableStateOf<String?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var isSending by remember { mutableStateOf(false) }

  val popularCountries = listOf(
    "+92" to "🇵🇰 Pakistan",
    "+966" to "🇸🇦 Saudi",
    "+971" to "🇦🇪 UAE",
    "+44" to "🇬🇧 UK",
    "+1" to "🇺🇸 USA"
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        if (verificationId == null) {
          if (isLinking) "Link Phone Number" else "Phone Sign-In"
        } else "Enter OTP Code"
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (verificationId == null) {
          Text(
            if (isLinking) "Link your phone number to your active account for seamless login:"
            else "Enter your phone number with country code (e.g. +92 300 1234567):",
            style = MaterialTheme.typography.bodySmall
          )

          // Quick country code chips
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            popularCountries.forEach { (code, label) ->
              FilterChip(
                selected = phoneNumber.startsWith(code),
                onClick = {
                  val rawDigits = phoneNumber.filter { it.isDigit() }
                  val existingCodeDigits = popularCountries.firstOrNull { phoneNumber.startsWith(it.first) }?.first?.filter { it.isDigit() } ?: ""
                  val remainder = if (existingCodeDigits.isNotEmpty() && rawDigits.startsWith(existingCodeDigits)) {
                    rawDigits.removePrefix(existingCodeDigits)
                  } else {
                    rawDigits
                  }
                  phoneNumber = "$code$remainder"
                },
                label = { Text(label, fontSize = 10.sp) }
              )
            }
          }

          OutlinedTextField(
            value = phoneNumber,
            onValueChange = { phoneNumber = it },
            label = { Text("Phone Number") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("phone_input")
          )
        } else {
          Text("Enter the 6-digit verification code sent to $phoneNumber:", style = MaterialTheme.typography.bodySmall)
          OutlinedTextField(
            value = otpCode,
            onValueChange = { otpCode = it },
            label = { Text("6-Digit OTP") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("otp_input")
          )
        }

        errorMessage?.let {
          Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      if (verificationId == null) {
        Button(
          enabled = phoneNumber.length >= 8 && !isSending,
          onClick = {
            isSending = true
            errorMessage = null
            onSendOtp(
              phoneNumber,
              { vid ->
                isSending = false
                verificationId = vid
              },
              { err ->
                isSending = false
                errorMessage = err
              }
            )
          }
        ) {
          if (isSending) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          } else {
            Text("Send OTP")
          }
        }
      } else {
        Button(
          enabled = otpCode.length >= 4,
          onClick = {
            verificationId?.let { vid ->
              onVerifyOtp(vid, otpCode)
            }
          }
        ) {
          Text(if (isLinking) "Verify & Link Phone" else "Verify & Sign In")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
