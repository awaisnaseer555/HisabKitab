package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.AttachmentEntity
import com.example.domain.model.SyncStatus
import com.example.service.storage.ImageCompressionHelper
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.HisabKitabViewModel
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@Composable
fun AttachmentManagerSection(
  recordId: String,
  recordType: String = "TRANSACTION",
  viewModel: HisabKitabViewModel,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val attachmentsFlow = remember(recordId) { viewModel.getAttachmentsForRecord(recordId) }
  val attachments by attachmentsFlow.collectAsStateWithLifecycle(emptyList())

  val pickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
  ) { uri: Uri? ->
    uri?.let {
      saveLocalAttachment(context, it, recordId, recordType, viewModel)
    }
  }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.AttachFile, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Receipts & Documents (${attachments.size})", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
      }

      OutlinedButton(
        onClick = { pickerLauncher.launch("*/*") },
        modifier = Modifier.testTag("add_attachment_button")
      ) {
        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Attach", style = MaterialTheme.typography.labelSmall)
      }
    }

    if (attachments.isNotEmpty()) {
      Spacer(modifier = Modifier.height(8.dp))
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        items(attachments, key = { it.id }) { att ->
          AttachmentItemChip(
            attachment = att,
            onOpen = { openAttachment(context, att) },
            onDelete = { viewModel.deleteAttachment(att.id) }
          )
        }
      }
    }
  }
}

@Composable
fun AttachmentItemChip(
  attachment: AttachmentEntity,
  onOpen: () -> Unit,
  onDelete: () -> Unit
) {
  Card(
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .clickable { onOpen() },
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      val isPdf = attachment.fileType.contains("pdf", ignoreCase = true) || attachment.fileName.endsWith(".pdf", ignoreCase = true)
      Icon(
        if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Image,
        contentDescription = null,
        tint = if (isPdf) Color(0xFFD32F2F) else EmeraldPrimary,
        modifier = Modifier.size(18.dp)
      )

      Spacer(modifier = Modifier.width(6.dp))
      Column {
        Text(
          attachment.fileName,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.width(100.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            if (attachment.syncStatus == SyncStatus.SYNCED) Icons.Default.CloudDone else Icons.Default.CloudUpload,
            contentDescription = null,
            tint = if (attachment.syncStatus == SyncStatus.SYNCED) EmeraldPrimary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(10.dp)
          )
          Spacer(modifier = Modifier.width(2.dp))
          Text(
            if (attachment.syncStatus == SyncStatus.SYNCED) "Cloud" else "Local",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.outline
          )
        }
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier.size(24.dp)
      ) {
        Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
      }
    }
  }
}

private fun saveLocalAttachment(
  context: Context,
  sourceUri: Uri,
  recordId: String,
  recordType: String,
  viewModel: HisabKitabViewModel
) {
  try {
    val contentResolver = context.contentResolver
    val mimeType = contentResolver.getType(sourceUri) ?: "application/octet-stream"
    val extension = when {
      mimeType.contains("pdf") -> ".pdf"
      mimeType.contains("png") -> ".png"
      mimeType.contains("webp") -> ".webp"
      else -> ".jpg"
    }

    val dir = File(context.filesDir, "attachments/$recordType/$recordId").apply { mkdirs() }
    val localFileName = "receipt_${System.currentTimeMillis()}$extension"
    val destFile = File(dir, localFileName)

    val isImage = mimeType.startsWith("image") || extension in listOf(".jpg", ".png", ".webp")
    var savedSuccessfully = false
    if (isImage) {
      savedSuccessfully = ImageCompressionHelper.compressImage(context, sourceUri, destFile)
    }
    if (!savedSuccessfully) {
      contentResolver.openInputStream(sourceUri)?.use { input ->
        FileOutputStream(destFile).use { output ->
          input.copyTo(output)
        }
      }
    }

    val fileSize = destFile.length()

    viewModel.addAttachment(
      recordId = recordId,
      recordType = recordType,
      fileName = localFileName,
      fileType = mimeType,
      fileSize = fileSize,
      localPath = destFile.absolutePath
    )
  } catch (e: Exception) {
    e.printStackTrace()
  }
}

private fun openAttachment(context: Context, attachment: AttachmentEntity) {
  try {
    val file = File(attachment.localPath)
    if (file.exists()) {
      val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
      )
      val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, attachment.fileType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    }
  } catch (e: Exception) {
    e.printStackTrace()
  }
}
