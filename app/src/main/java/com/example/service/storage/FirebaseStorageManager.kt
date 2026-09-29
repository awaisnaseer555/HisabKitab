package com.example.service.storage

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.local.entity.AttachmentEntity
import com.example.domain.model.SyncStatus
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class FirebaseStorageManager(
  private val context: Context,
  private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
  private val TAG = "FirebaseStorageManager"

  private fun getAttachmentRef(userId: String, recordId: String, syncId: String, extension: String) =
    storage.reference.child("users/$userId/attachments/$recordId/$syncId.$extension")

  suspend fun uploadAttachment(
    userId: String,
    attachment: AttachmentEntity
  ): Result<AttachmentEntity> = withContext(Dispatchers.IO) {
    try {
      val localFile = File(attachment.localPath)
      if (!localFile.exists()) {
        return@withContext Result.failure(IllegalStateException("Local file not found: ${attachment.localPath}"))
      }

      val ext = localFile.extension.ifEmpty {
        when (attachment.fileType) {
          "application/pdf" -> "pdf"
          "image/png" -> "png"
          else -> "jpg"
        }
      }

      val ref = getAttachmentRef(userId, attachment.recordId, attachment.syncId, ext)
      val metadata = StorageMetadata.Builder()
        .setContentType(attachment.fileType)
        .setCustomMetadata("recordId", attachment.recordId)
        .setCustomMetadata("recordType", attachment.recordType)
        .build()

      ref.putFile(Uri.fromFile(localFile), metadata).await()
      val downloadUrl = try {
        ref.downloadUrl.await().toString()
      } catch (e: Exception) {
        null
      }

      val updated = attachment.copy(
        cloudPath = ref.path,
        downloadUrl = downloadUrl,
        syncStatus = SyncStatus.SYNCED,
        updatedAt = System.currentTimeMillis()
      )
      Result.success(updated)
    } catch (e: Exception) {
      Log.e(TAG, "Failed to upload attachment: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun downloadAttachment(
    attachment: AttachmentEntity
  ): Result<File> = withContext(Dispatchers.IO) {
    try {
      // If local file already exists, return it
      if (attachment.localPath.isNotEmpty()) {
        val existing = File(attachment.localPath)
        if (existing.exists() && existing.length() > 0) {
          return@withContext Result.success(existing)
        }
      }

      val cloudPath = attachment.cloudPath ?: return@withContext Result.failure(IllegalStateException("No cloud path"))
      val ref = storage.reference.child(cloudPath)

      val targetDir = File(context.filesDir, "attachments").apply { mkdirs() }
      val ext = attachment.fileName.substringAfterLast('.', "dat")
      val targetFile = File(targetDir, "${attachment.syncId}.$ext")

      val bytes = ref.getBytes(15L * 1024 * 1024).await() // up to 15MB
      FileOutputStream(targetFile).use { fos ->
        fos.write(bytes)
      }

      Result.success(targetFile)
    } catch (e: Exception) {
      Log.e(TAG, "Failed to download attachment: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun deleteAttachment(cloudPath: String): Result<Unit> = withContext(Dispatchers.IO) {
    try {
      storage.reference.child(cloudPath).delete().await()
      Result.success(Unit)
    } catch (e: Exception) {
      Log.e(TAG, "Failed to delete storage file: ${e.message}")
      Result.failure(e)
    }
  }

  suspend fun deleteAllUserAttachments(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
    try {
      val userFolder = storage.reference.child("users/$userId")
      val listResult = userFolder.listAll().await()
      for (item in listResult.items) {
        try { item.delete().await() } catch (_: Exception) {}
      }
      for (prefix in listResult.prefixes) {
        try {
          val subItems = prefix.listAll().await()
          for (sub in subItems.items) {
            try { sub.delete().await() } catch (_: Exception) {}
          }
        } catch (_: Exception) {}
      }
      Result.success(Unit)
    } catch (e: Exception) {
      Log.e(TAG, "Error cleaning user storage: ${e.message}")
      Result.failure(e)
    }
  }
}
