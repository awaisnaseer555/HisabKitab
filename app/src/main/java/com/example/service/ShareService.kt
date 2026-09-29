package com.example.service

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

object ShareService {

  fun sharePdf(
    context: Context,
    file: File,
    title: String,
    messageText: String = "Here is my financial statement from HisabKitab.",
    preferWhatsApp: Boolean = false
  ) {
    try {
      val contentUri: Uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
      )

      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, messageText)
        putExtra(Intent.EXTRA_STREAM, contentUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }

      if (preferWhatsApp) {
        val pm = context.packageManager
        val isWhatsAppInstalled = isPackageInstalled("com.whatsapp", pm) ||
            isPackageInstalled("com.whatsapp.w4b", pm)

        if (isWhatsAppInstalled) {
          intent.setPackage(
            if (isPackageInstalled("com.whatsapp", pm)) "com.whatsapp" else "com.whatsapp.w4b"
          )
          context.startActivity(intent)
          return
        } else {
          Toast.makeText(context, "WhatsApp not installed, opening share options", Toast.LENGTH_SHORT).show()
        }
      }

      val chooser = Intent.createChooser(intent, title)
      chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(chooser)
    } catch (e: Exception) {
      e.printStackTrace()
      Toast.makeText(context, "Could not share file: ${e.message}", Toast.LENGTH_LONG).show()
    }
  }

  fun shareText(context: Context, text: String, title: String = "Share HisabKitab Report") {
    try {
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
      }
      val chooser = Intent.createChooser(intent, title)
      chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(chooser)
    } catch (e: Exception) {
      e.printStackTrace()
      Toast.makeText(context, "Could not share: ${e.message}", Toast.LENGTH_SHORT).show()
    }
  }

  private fun isPackageInstalled(packageName: String, packageManager: PackageManager): Boolean {
    return try {
      packageManager.getPackageInfo(packageName, 0)
      true
    } catch (e: PackageManager.NameNotFoundException) {
      false
    }
  }
}
