package com.example.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppStrings

@Composable
fun LanguageSelectionDialog(
  currentLanguage: AppLanguage,
  onDismiss: () -> Unit,
  onSelect: (AppLanguage) -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(AppStrings.get("language", currentLanguage)) },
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
            Text(
              text = lang.displayName,
              modifier = Modifier.padding(start = 12.dp),
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(AppStrings.get("cancel", currentLanguage))
      }
    }
  )
}
