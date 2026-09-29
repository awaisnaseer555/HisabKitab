package com.example.service.export

import android.content.Context
import android.net.Uri
import com.example.data.local.dao.HisabKitabDao
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

data class CsvImportResult(
  val totalRows: Int,
  val successfulRows: Int,
  val failedRows: Int,
  val totalAmountImportedPaisa: Long,
  val errorMessages: List<String>
)

class CsvImportManager(
  private val context: Context,
  private val dao: HisabKitabDao
) {

  private val dateFormats = listOf(
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()),
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()),
    SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()),
    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
    SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())
  )

  suspend fun importCsvFromUri(uri: Uri, defaultAccountId: Long? = null): CsvImportResult = withContext(Dispatchers.IO) {
    val errors = mutableListOf<String>()
    var totalRows = 0
    var successCount = 0
    var failedCount = 0
    var totalAmountPaisa = 0L

    try {
      context.contentResolver.openInputStream(uri)?.use { inputStream ->
        val reader = BufferedReader(InputStreamReader(inputStream))
        val headerLine = reader.readLine() ?: return@withContext CsvImportResult(0, 0, 0, 0L, listOf("CSV file is empty"))

        val headers = parseCsvRow(headerLine).map { it.trim().lowercase() }
        val dateIdx = headers.indexOfFirst { it.contains("date") }
        val typeIdx = headers.indexOfFirst { it.contains("type") }
        val catIdx = headers.indexOfFirst { it.contains("cat") }
        val amountIdx = headers.indexOfFirst { it.contains("amount") }
        val descIdx = headers.indexOfFirst { it.contains("desc") }
        val vendorIdx = headers.indexOfFirst { it.contains("vendor") || it.contains("party") }
        val accountIdx = headers.indexOfFirst { it.contains("account") }

        if (amountIdx == -1) {
          return@withContext CsvImportResult(0, 0, 0, 0L, listOf("Missing required 'Amount' column in CSV"))
        }

        val accounts = dao.getAllAccountsDirect()
        val accountMap = accounts.associateBy { it.name.lowercase() }
        val fallbackAccount = if (defaultAccountId != null) {
          accounts.find { it.id == defaultAccountId } ?: accounts.firstOrNull()
        } else {
          accounts.firstOrNull()
        }

        var line = reader.readLine()
        while (line != null) {
          if (line.isBlank()) {
            line = reader.readLine()
            continue
          }
          totalRows++
          try {
            val columns = parseCsvRow(line)
            if (columns.size <= amountIdx) {
              failedCount++
              errors.add("Row $totalRows: Not enough columns")
              line = reader.readLine()
              continue
            }

            val amountStr = columns[amountIdx].replace(",", "").replace("PKR", "").replace("Rs", "").trim()
            val amountNum = amountStr.toDoubleOrNull()
            if (amountNum == null || amountNum <= 0) {
              failedCount++
              errors.add("Row $totalRows: Invalid amount '$amountStr'")
              line = reader.readLine()
              continue
            }
            val amountPaisa = (amountNum * 100).toLong()

            // Date
            val dateStr = if (dateIdx >= 0 && dateIdx < columns.size) columns[dateIdx].trim() else ""
            var dateMillis = System.currentTimeMillis()
            if (dateStr.isNotBlank()) {
              for (df in dateFormats) {
                try {
                  dateMillis = df.parse(dateStr)?.time ?: dateMillis
                  break
                } catch (e: Exception) {
                  // try next
                }
              }
            }

            // Type
            val rawType = if (typeIdx >= 0 && typeIdx < columns.size) columns[typeIdx].trim().uppercase() else "EXPENSE"
            val type = when {
              rawType.contains("INCOME") || rawType.contains("CREDIT") -> TransactionType.INCOME
              rawType.contains("TRANSFER") -> TransactionType.TRANSFER
              else -> TransactionType.EXPENSE
            }

            // Category
            val category = if (catIdx >= 0 && catIdx < columns.size && columns[catIdx].isNotBlank()) {
              columns[catIdx].trim()
            } else "General"

            // Description
            val desc = if (descIdx >= 0 && descIdx < columns.size) columns[descIdx].trim() else "CSV Import"
            val vendor = if (vendorIdx >= 0 && vendorIdx < columns.size) columns[vendorIdx].trim() else ""

            // Target Account
            val targetAccount = if (accountIdx >= 0 && accountIdx < columns.size) {
              val accName = columns[accountIdx].trim().lowercase()
              accountMap[accName] ?: fallbackAccount
            } else fallbackAccount

            val targetAccountId = targetAccount?.id

            val txEntity = TransactionEntity(
              id = UUID.randomUUID().toString(),
              type = type,
              amountPaisa = amountPaisa,
              sourceAccountId = if (type == TransactionType.EXPENSE) targetAccountId else null,
              destinationAccountId = if (type == TransactionType.INCOME) targetAccountId else null,
              category = category,
              dateMillis = dateMillis,
              description = desc,
              vendorOrSource = vendor,
              syncStatus = SyncStatus.LOCAL_ONLY
            )

            dao.insertTransaction(txEntity)

            // Update balance
            if (targetAccount != null) {
              val delta = if (type == TransactionType.INCOME) amountPaisa else -amountPaisa
              dao.updateAccountBalance(targetAccount.id, targetAccount.currentBalancePaisa + delta)
            }

            successCount++
            totalAmountPaisa += amountPaisa
          } catch (e: Exception) {
            failedCount++
            errors.add("Row $totalRows: ${e.localizedMessage}")
          }
          line = reader.readLine()
        }
      }
    } catch (e: Exception) {
      errors.add("Failed to read CSV: ${e.localizedMessage}")
    }

    CsvImportResult(
      totalRows = totalRows,
      successfulRows = successCount,
      failedRows = failedCount,
      totalAmountImportedPaisa = totalAmountPaisa,
      errorMessages = errors
    )
  }

  private fun parseCsvRow(row: String): List<String> {
    val result = mutableListOf<String>()
    var inQuotes = false
    val current = java.lang.StringBuilder()

    for (c in row) {
      if (c == '\"') {
        inQuotes = !inQuotes
      } else if (c == ',' && !inQuotes) {
        result.add(current.toString())
        current.clear()
      } else {
        current.append(c)
      }
    }
    result.add(current.toString())
    return result
  }
}
