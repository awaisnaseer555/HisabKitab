package com.example.util

import com.example.domain.model.FinancialCategories
import com.example.domain.model.TransactionType
import java.util.regex.Pattern

data class ParsedTransaction(
  val originalText: String,
  val amountPaisa: Long,
  val amountDecimal: Double,
  val type: TransactionType,
  val merchantOrParty: String,
  val suggestedAccount: String,
  val suggestedCategory: String,
  val bankOrWallet: String,
  val dateMillis: Long = System.currentTimeMillis()
)

object SmartSmsParser {

  private val AMOUNT_REGEX = Pattern.compile(
    """(?:PKR|RS\.?|INR|USD|EUR|GBP|AED|SAR)?\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)\s*(?:PKR|RS\.?)?""",
    Pattern.CASE_INSENSITIVE
  )

  fun parse(text: String): ParsedTransaction? {
    val clean = text.trim()
    if (clean.length < 10) return null

    val lower = clean.lowercase()

    // 1. Determine Bank / Wallet Source
    val bankOrWallet = when {
      lower.contains("meezan") -> "Meezan Bank"
      lower.contains("hbl") -> "HBL"
      lower.contains("alfalah") -> "Bank Alfalah"
      lower.contains("jazzcash") || lower.contains("jazz cash") || lower.contains("mobilink") -> "JazzCash"
      lower.contains("easypaisa") || lower.contains("telenor") -> "EasyPaisa"
      lower.contains("sadapay") || lower.contains("sada pay") -> "SadaPay"
      lower.contains("nayapay") || lower.contains("naya pay") -> "NayaPay"
      lower.contains("mcb") -> "MCB Bank"
      lower.contains("ubl") -> "UBL"
      lower.contains("allied") || lower.contains("abl") -> "Allied Bank"
      lower.contains("faysal") -> "Faysal Bank"
      lower.contains("standard chartered") || lower.contains("scb") -> "Standard Chartered"
      lower.contains("bank al habib") || lower.contains("bahl") -> "Bank AL Habib"
      else -> "Bank / Digital Wallet"
    }

    // 2. Determine Transaction Type (Debit/Credit/Expense/Income)
    val isCredit = lower.contains("credited") ||
      lower.contains("received") ||
      lower.contains("money added") ||
      lower.contains("deposit") ||
      lower.contains("salary") ||
      lower.contains("refund") ||
      lower.contains("cashback")

    val isDebit = lower.contains("debited") ||
      lower.contains("spent") ||
      lower.contains("paid") ||
      lower.contains("transferred to") ||
      lower.contains("sent to") ||
      lower.contains("withdrawn") ||
      lower.contains("purchase") ||
      lower.contains("payment of")

    val type = if (isCredit && !isDebit) {
      TransactionType.INCOME
    } else {
      TransactionType.EXPENSE
    }

    // 3. Extract Amount
    val amountDecimal = extractAmount(clean) ?: return null
    val amountPaisa = (amountDecimal * 100).toLong()
    if (amountPaisa <= 0) return null

    // 4. Extract Merchant / Party / Vendor
    val merchant = extractMerchant(clean, lower, type)

    // 5. Suggest Category based on keywords
    val category = categorize(lower, merchant)

    return ParsedTransaction(
      originalText = clean,
      amountPaisa = amountPaisa,
      amountDecimal = amountDecimal,
      type = type,
      merchantOrParty = merchant,
      suggestedAccount = bankOrWallet,
      suggestedCategory = category,
      bankOrWallet = bankOrWallet
    )
  }

  private fun extractAmount(text: String): Double? {
    // Priority keywords to capture exact transaction amount rather than balances
    val keyPatterns = listOf(
      """(?:debited\s+(?:with|by)?|credited\s+(?:with|by)?|spent|paid|payment of|sent to [^\n\r.]+?|received|transferred to [^\n\r.]+?|withdrawn)\s*(?:PKR|Rs\.?)?\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
      """(?:PKR|Rs\.?)\s*([0-9,]+(?:\.[0-9]{1,2})?)\s*(?:transferred|spent|paid|debited|credited|sent|received)""",
      """(?:PKR|Rs\.?)\s*([0-9,]+(?:\.[0-9]{1,2})?)"""
    )

    for (pStr in keyPatterns) {
      val p = Pattern.compile(pStr, Pattern.CASE_INSENSITIVE)
      val m = p.matcher(text)
      if (m.find()) {
        val numStr = m.group(1)?.replace(",", "")
        val d = numStr?.toDoubleOrNull()
        if (d != null && d > 0.0) return d
      }
    }

    // Fallback: look for general numbers that are not account numbers
    val generalMatcher = AMOUNT_REGEX.matcher(text)
    while (generalMatcher.find()) {
      val numStr = generalMatcher.group(1)?.replace(",", "")
      val d = numStr?.toDoubleOrNull()
      if (d != null && d > 10.0 && d < 100_000_000.0) {
        return d
      }
    }

    return null
  }

  private fun extractMerchant(text: String, lower: String, type: TransactionType): String {
    // 1. Look for 'at <MERCHANT>'
    val atMatcher = Pattern.compile("""\bat\s+([A-Za-z0-9\s&'-]{3,35})(?:\s+on|\.|\s+using|\s+Avail|$)""", Pattern.CASE_INSENSITIVE).matcher(text)
    if (atMatcher.find()) {
      val m = atMatcher.group(1)?.trim()
      if (!m.isNullOrBlank() && !m.equals("home", true)) {
        return cleanMerchant(m)
      }
    }

    // 2. Look for 'to <PERSON/MERCHANT>'
    val toMatcher = Pattern.compile("""\b(?:to|sent to|transferred to)\s+([A-Za-z0-9\s&'-]{3,30})(?:\s+from|\.|\s+fee|\s+new balance|$)""", Pattern.CASE_INSENSITIVE).matcher(text)
    if (toMatcher.find()) {
      val m = toMatcher.group(1)?.trim()
      if (!m.isNullOrBlank()) {
        return cleanMerchant(m)
      }
    }

    // 3. Look for 'from <PERSON/EMPLOYER>'
    val fromMatcher = Pattern.compile("""\b(?:from|received from)\s+([A-Za-z0-9\s&'-]{3,30})(?:\.|\s+new balance|\s+tid|$)""", Pattern.CASE_INSENSITIVE).matcher(text)
    if (fromMatcher.find()) {
      val m = fromMatcher.group(1)?.trim()
      if (!m.isNullOrBlank()) {
        return cleanMerchant(m)
      }
    }

    // 4. Look for 'made to <MERCHANT>'
    val madeToMatcher = Pattern.compile("""\bmade to\s+([A-Za-z0-9\s&'-]{3,30})(?:\.|\s+at|\s+new|$)""", Pattern.CASE_INSENSITIVE).matcher(text)
    if (madeToMatcher.find()) {
      val m = madeToMatcher.group(1)?.trim()
      if (!m.isNullOrBlank()) {
        return cleanMerchant(m)
      }
    }

    return if (type == TransactionType.INCOME) "Customer / Sender" else "Vendor"
  }

  private fun cleanMerchant(raw: String): String {
    return raw
      .replace(Regex("""(?i)\b(card|account|avail|bal|balance|new|pkr|rs|tid|fee)\b.*"""), "")
      .trim()
      .take(30)
  }

  private fun categorize(lower: String, merchant: String): String {
    val mLower = merchant.lowercase()
    val combined = "$lower $mLower"

    return when {
      combined.contains("salary") || combined.contains("payroll") || combined.contains("wages") -> "Salary"
      combined.contains("shell") || combined.contains("pso") || combined.contains("total") ||
        combined.contains("petrol") || combined.contains("fuel") || combined.contains("cng") ||
        combined.contains("caltex") || combined.contains("byco") -> "Fuel & Transport"

      combined.contains("kfc") || combined.contains("mcdonald") || combined.contains("foodpanda") ||
        combined.contains("subway") || combined.contains("pizza") || combined.contains("restaurant") ||
        combined.contains("cafe") || combined.contains("coffee") || combined.contains("burger") ||
        combined.contains("dining") -> "Food & Dining"

      combined.contains("daraz") || combined.contains("amazon") || combined.contains("shopping") ||
        combined.contains("store") || combined.contains("boutique") || combined.contains("mall") ||
        combined.contains("outfitters") || combined.contains("khaadi") -> "Shopping"

      combined.contains("imtiaz") || combined.contains("al-fatah") || combined.contains("carrefour") ||
        combined.contains("mart") || combined.contains("grocery") || combined.contains("supermarket") ||
        combined.contains("metro") || combined.contains("bakery") -> "Groceries"

      combined.contains("lesco") || combined.contains("kelectric") || combined.contains("k-electric") ||
        combined.contains("sngpl") || combined.contains("ptcl") || combined.contains("stormfiber") ||
        combined.contains("nayatel") || combined.contains("bill") || combined.contains("wapda") ||
        combined.contains("electricity") || combined.contains("gas") -> "Utilities & Bills"

      combined.contains("hospital") || combined.contains("pharmacy") || combined.contains("clinic") ||
        combined.contains("doctor") || combined.contains("shifa") || combined.contains("agha khan") ||
        combined.contains("medicine") -> "Healthcare & Medical"

      combined.contains("school") || combined.contains("college") || combined.contains("university") ||
        combined.contains("tuition") || combined.contains("academy") || combined.contains("fee") -> "Education"

      combined.contains("uber") || combined.contains("indrive") || combined.contains("careem") ||
        combined.contains("yango") || combined.contains("toll") -> "Fuel & Transport"

      combined.contains("freelance") || combined.contains("upwork") || combined.contains("fiverr") -> "Business"
      combined.contains("rent") -> "Rent & Housing"
      combined.contains("zakat") || combined.contains("charity") || combined.contains("donation") || combined.contains("sadqah") -> "Charity & Zakat"

      else -> "General"
    }
  }
}
