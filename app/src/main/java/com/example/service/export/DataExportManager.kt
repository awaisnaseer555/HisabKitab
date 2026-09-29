package com.example.service.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.dao.HisabKitabDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DataExportManager(
  private val context: Context,
  private val dao: HisabKitabDao
) {

  private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

  suspend fun exportJson(): File = withContext(Dispatchers.IO) {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val file = File(exportDir, "HisabKitab_Backup_$timeStamp.json")

    val accounts = dao.getAllAccountsDirect()
    val transactions = dao.getAllTransactionsDirect()
    val people = dao.getAllPeopleDirect()
    val loans = dao.getAllLoansDirect()
    val budgets = dao.getAllBudgetsDirect()
    val goals = dao.getAllSavingsGoalsDirect()

    val root = JSONObject().apply {
      put("export_date", dateFormat.format(Date()))
      put("app", "HisabKitab")
      put("version", 2)

      val accArr = JSONArray()
      accounts.forEach {
        accArr.put(JSONObject().apply {
          put("name", it.name)
          put("type", it.type.name)
          put("balance_rs", it.currentBalancePaisa / 100.0)
          put("currency", it.currency)
          put("bankName", it.bankName)
          put("accountNumber", it.accountNumber)
        })
      }
      put("accounts", accArr)

      val txArr = JSONArray()
      transactions.forEach {
        txArr.put(JSONObject().apply {
          put("id", it.id)
          put("date", dateFormat.format(Date(it.dateMillis)))
          put("type", it.type.name)
          put("category", it.category)
          put("amount_rs", it.amountPaisa / 100.0)
          put("description", it.description)
          put("vendor", it.vendorOrSource)
          put("tags", it.tags)
        })
      }
      put("transactions", txArr)

      val peopleArr = JSONArray()
      people.forEach {
        peopleArr.put(JSONObject().apply {
          put("name", it.name)
          put("phone", it.phone)
          put("receivable_rs", it.receivablePaisa / 100.0)
          put("payable_rs", it.payablePaisa / 100.0)
        })
      }
      put("people_khata", peopleArr)
    }

    FileWriter(file).use { writer ->
      writer.write(root.toString(2))
    }
    file
  }

  suspend fun exportTransactionsCsv(): File = withContext(Dispatchers.IO) {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val file = File(exportDir, "HisabKitab_Transactions_$timeStamp.csv")

    val transactions = dao.getAllTransactionsDirect()
    val accounts = dao.getAllAccountsDirect().associateBy { it.id }

    FileWriter(file).use { writer ->
      writer.append("ID,Date,Type,Category,Amount (PKR),Description,Source Account,Destination Account,Person,Vendor,Tags\n")
      for (t in transactions) {
        val dateStr = dateFormat.format(Date(t.dateMillis))
        val amount = String.format(Locale.US, "%.2f", t.amountPaisa / 100.0)
        val sourceAcc = accounts[t.sourceAccountId]?.name ?: ""
        val destAcc = accounts[t.destinationAccountId]?.name ?: ""
        val desc = t.description.replace(",", " ")
        val vendor = t.vendorOrSource.replace(",", " ")
        val person = t.personName.replace(",", " ")

        writer.append("${t.id},$dateStr,${t.type.name},${t.category},$amount,\"$desc\",$sourceAcc,$destAcc,$person,$vendor,${t.tags}\n")
      }
    }
    file
  }

  suspend fun exportAccountsCsv(): File = withContext(Dispatchers.IO) {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val file = File(exportDir, "HisabKitab_Accounts_$timeStamp.csv")

    val accounts = dao.getAllAccountsDirect()
    FileWriter(file).use { writer ->
      writer.append("Account Name,Type,Current Balance (PKR),Opening Balance (PKR),Bank Name,Account Number,Currency\n")
      for (a in accounts) {
        val bal = String.format(Locale.US, "%.2f", a.currentBalancePaisa / 100.0)
        val opening = String.format(Locale.US, "%.2f", a.openingBalancePaisa / 100.0)
        writer.append("\"${a.name}\",${a.type.name},$bal,$opening,\"${a.bankName}\",\"${a.accountNumber}\",${a.currency}\n")
      }
    }
    file
  }

  suspend fun exportKhataCsv(): File = withContext(Dispatchers.IO) {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val file = File(exportDir, "HisabKitab_Khata_$timeStamp.csv")

    val people = dao.getAllPeopleDirect()
    FileWriter(file).use { writer ->
      writer.append("Contact Name,Phone,Receivable Wasooli (PKR),Payable Wajib-ul-Ada (PKR),Net Balance (PKR),Notes\n")
      for (p in people) {
        val rec = String.format(Locale.US, "%.2f", p.receivablePaisa / 100.0)
        val pay = String.format(Locale.US, "%.2f", p.payablePaisa / 100.0)
        val net = String.format(Locale.US, "%.2f", (p.receivablePaisa - p.payablePaisa) / 100.0)
        val notes = p.notes.replace(",", " ")
        writer.append("\"${p.name}\",\"${p.phone}\",$rec,$pay,$net,\"$notes\"\n")
      }
    }
    file
  }

  fun shareFile(file: File, mimeType: String = "text/csv") {
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, "Share Export File")
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
  }
}
