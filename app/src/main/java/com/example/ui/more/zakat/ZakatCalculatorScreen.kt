package com.example.ui.more.zakat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.formatCurrency
import com.example.service.ShareService
import com.example.ui.theme.AmberGlow200
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldAccentLight
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldenrodAccent
import com.example.ui.theme.GoldenrodAccentDark
import com.example.ui.theme.GoldenrodContainer
import com.example.ui.theme.CharcoalText
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenSoft
import com.example.ui.theme.TransferBlue
import com.example.ui.theme.TransferBlueSoft
import com.example.ui.viewmodel.HisabKitabViewModel
import java.text.NumberFormat
import java.util.Locale

// Conversion constant: 1 Tola = 11.6638 Grams (Sarafa Standard)
private const val GRAMS_PER_TOLA = 11.6638

private fun getKaratPurity(karat: String): Double {
  return when (karat.uppercase()) {
    "24K" -> 24.0 / 24.0 // 1.0 (100% pure)
    "22K" -> 22.0 / 24.0 // 0.91667 (91.67%)
    "21K" -> 21.0 / 24.0 // 0.875 (87.5%)
    "18K" -> 18.0 / 24.0 // 0.750 (75.0%)
    "14K" -> 14.0 / 24.0 // 0.5833 (58.33%)
    else -> 1.0
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZakatCalculatorScreen(
  viewModel: HisabKitabViewModel,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
  val currency = userPrefs.currency
  val isDark = userPrefs.isDarkMode ?: false

  // Main Suite Navigation Tabs
  var activeTab by remember { mutableStateOf("Zakat") } // "Quick Price", "Jewelry Bill", "Zakat", "Purity / Scrap"

  // Rates in PKR / Grams (defaults synchronized with Pakistan Sarafa market to match Nisab Rs. 363,668)
  var silverRatePerGram by remember {
    mutableDoubleStateOf(
      if (userPrefs.silverPricePerGram < 500.0) 593.88 else userPrefs.silverPricePerGram
    )
  }
  var goldRatePerGram by remember {
    mutableDoubleStateOf(
      if (userPrefs.goldPricePerGram < 20000.0) 25291.5 else userPrefs.goldPricePerGram
    )
  }

  var showRateDialog by remember { mutableStateOf(false) }
  var nisabStandard by remember { mutableStateOf("SILVER") } // "SILVER" or "GOLD"

  // 1. Gold Holdings & Karat
  var goldWeightInput by remember { mutableStateOf("") }
  var goldUnit by remember { mutableStateOf("Tola") } // "Tola" or "Gram"
  var goldKarat by remember { mutableStateOf("24K") } // "24K", "22K", "21K", "18K"

  // 2. Silver Holdings & Karat
  var silverWeightInput by remember { mutableStateOf("") }
  var silverUnit by remember { mutableStateOf("Tola") } // "Tola" or "Gram"
  var silverKarat by remember { mutableStateOf("24K") } // "24K", "22K", "21K", "18K"

  // 3. Financial Assets & Deductibles
  var cashInput by remember { mutableStateOf((metrics.totalBalancePaisa / 100.0).toString()) }
  var debtsInput by remember { mutableStateOf((metrics.totalPayablesPaisa / 100.0).toString()) }
  var showAdditionalAssets by remember { mutableStateOf(false) }
  var merchandiseInput by remember { mutableStateOf("0") }
  var receivablesInput by remember { mutableStateOf((metrics.totalReceivablesPaisa / 100.0).toString()) }

  var savedSuccess by remember { mutableStateOf(false) }

  // Computations
  val goldWeight = goldWeightInput.toDoubleOrNull() ?: 0.0
  val goldGrams = if (goldUnit == "Tola") goldWeight * GRAMS_PER_TOLA else goldWeight
  val goldPureGrams = goldGrams * getKaratPurity(goldKarat)
  val goldPureTola = goldPureGrams / GRAMS_PER_TOLA
  val goldTotalVal = goldPureGrams * goldRatePerGram
  val goldValPaisa = (goldTotalVal * 100).toLong()

  val silverWeight = silverWeightInput.toDoubleOrNull() ?: 0.0
  val silverGrams = if (silverUnit == "Tola") silverWeight * GRAMS_PER_TOLA else silverWeight
  val silverPureGrams = silverGrams * getKaratPurity(silverKarat)
  val silverPureTola = silverPureGrams / GRAMS_PER_TOLA
  val silverTotalVal = silverPureGrams * silverRatePerGram
  val silverValPaisa = (silverTotalVal * 100).toLong()

  val cashPaisa = ((cashInput.toDoubleOrNull() ?: 0.0) * 100).toLong()
  val debtsPaisa = ((debtsInput.toDoubleOrNull() ?: 0.0) * 100).toLong()
  val merchandisePaisa = ((merchandiseInput.toDoubleOrNull() ?: 0.0) * 100).toLong()
  val receivablesPaisa = ((receivablesInput.toDoubleOrNull() ?: 0.0) * 100).toLong()

  // Nisab Threshold:
  // Silver Nisab = 52.5 Tolas (612.36g) * silverRatePerGram
  // Gold Nisab = 7.5 Tolas (87.48g) * goldRatePerGram
  val silverNisabValue = 52.5 * GRAMS_PER_TOLA * silverRatePerGram
  val goldNisabValue = 7.5 * GRAMS_PER_TOLA * goldRatePerGram
  val activeNisabValue = if (nisabStandard == "SILVER") silverNisabValue else goldNisabValue
  val activeNisabPaisa = (activeNisabValue * 100).toLong()

  // Net Zakatable Wealth: Total Assets - Debts
  val totalAssetsPaisa = cashPaisa + goldValPaisa + silverValPaisa + merchandisePaisa + receivablesPaisa
  val netZakatablePaisa = (totalAssetsPaisa - debtsPaisa).coerceAtLeast(0L)
  val isAboveNisab = netZakatablePaisa >= activeNisabPaisa
  val zakatPayablePaisa = if (isAboveNisab) (netZakatablePaisa * 0.025).toLong() else 0L

  val numberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
    maximumFractionDigits = 0
  }

  // Consistent Field Colors across the whole module
  val standardFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedPlaceholderColor = MaterialTheme.colorScheme.outline,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
  )

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("zakat_screen"),
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Gold & Jewelry Suite",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
          )
        },
        navigationIcon = {
          IconButton(onClick = onBackClick) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(
            onClick = { showRateDialog = true },
            modifier = Modifier.testTag("action_rate_settings")
          ) {
            Icon(Icons.Default.Tune, contentDescription = "Market Rates")
          }
          IconButton(
            onClick = {
              val shareMsg = buildString {
                appendLine("🕌 *HisabKitab Zakat & Gold Assessment*")
                appendLine("• Standard: $nisabStandard Nisab (${if (nisabStandard == "SILVER") "52.5 Tola / 612.36g" else "7.5 Tola / 87.48g"})")
                appendLine("• Nisab Threshold: ${formatCurrency(activeNisabPaisa, currency)}")
                appendLine("• Gold ($goldKarat): ${String.format("%.2f", goldPureTola)} Tola (${formatCurrency(goldValPaisa, currency)})")
                appendLine("• Silver ($silverKarat): ${String.format("%.2f", silverPureTola)} Tola (${formatCurrency(silverValPaisa, currency)})")
                appendLine("• Cash & Bank: ${formatCurrency(cashPaisa, currency)}")
                appendLine("• Deductible Debts: -${formatCurrency(debtsPaisa, currency)}")
                appendLine("• Net Zakatable Wealth: ${formatCurrency(netZakatablePaisa, currency)}")
                appendLine("• Status: ${if (isAboveNisab) "Obligatory (Above Nisab)" else "Below Nisab"}")
                appendLine("• 🌟 *Total Zakat Payable (2.5%)*: ${formatCurrency(zakatPayablePaisa, currency)}")
                appendLine("\nCalculated using HisabKitab — Smart Finance & Ledger")
              }
              ShareService.shareText(viewModel.getApplication(), shareMsg, "HisabKitab Zakat Summary")
            }
          ) {
            Icon(Icons.Default.Share, contentDescription = "Share")
          }
        }
      )
    },
    bottomBar = {
      if (activeTab == "Zakat") {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("zakat_footer_summary"),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 6.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = "Total Zakat Payable",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = if (isAboveNisab) "Net Wealth > Nisab Threshold" else "Below Nisab (No Zakat Due)",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isAboveNisab) IncomeGreen else MaterialTheme.colorScheme.outline
                )
              }
              // Accent: Zakat calculator results
              Surface(
                color = if (isAboveNisab) GoldenrodContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isAboveNisab) GoldenrodAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
              ) {
                Text(
                  text = "Rs. ${numberFormat.format(zakatPayablePaisa / 100)}",
                  style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                  ),
                  color = if (isAboveNisab) GoldenrodAccentDark else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Button(
                onClick = {
                  viewModel.saveZakatCalculation(
                    goldPrice = goldRatePerGram,
                    silverPrice = silverRatePerGram,
                    standard = nisabStandard,
                    cashInHand = cashPaisa,
                    bankBalances = 0L,
                    goldValue = goldValPaisa,
                    silverValue = silverValPaisa,
                    investments = 0L,
                    inventory = merchandisePaisa,
                    receivables = receivablesPaisa,
                    liabilities = debtsPaisa,
                    netZakatable = netZakatablePaisa,
                    threshold = activeNisabPaisa,
                    isAbove = isAboveNisab,
                    payable = zakatPayablePaisa
                  )
                  savedSuccess = true
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_save_zakat"),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp)
              ) {
                Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Assessment", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
      contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Header Section Title
      item {
        Text(
          text = "GOLD & JEWELRY CALCULATOR SUITE",
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
          ),
          color = MaterialTheme.colorScheme.outline,
          modifier = Modifier.padding(top = 4.dp)
        )
      }

      // Suite Navigation Tabs (Aligned with App Color Scheme)
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          val tabs = listOf("Quick Price", "Jewelry Bill", "Zakat", "Purity / Scrap")
          tabs.forEach { tab ->
            val isSelected = activeTab == tab
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  if (isSelected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
                .border(
                  width = 1.dp,
                  color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                  shape = RoundedCornerShape(12.dp)
                )
                .clickable { activeTab = tab }
                .padding(vertical = 10.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = tab,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
              )
            }
          }
        }
      }

      // -------------------------------------------------------------
      // TAB: ZAKAT
      // -------------------------------------------------------------
      if (activeTab == "Zakat") {
        // 1. Live Nisab Threshold Card
        item {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("nisab_threshold_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
          ) {
            Column(
              modifier = Modifier.padding(16.dp)
            ) {
              Text(
                text = if (nisabStandard == "SILVER") {
                  "Live Nisab Threshold (Silver Nisab • 52.5 Tola / 612.36g)"
                } else {
                  "Live Nisab Threshold (Gold Nisab • 7.5 Tola / 87.48g)"
                },
                style = MaterialTheme.typography.bodySmall.copy(
                  fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.primary
              )

              Spacer(modifier = Modifier.height(6.dp))

              Text(
                text = "Rs. ${numberFormat.format(activeNisabPaisa / 100)}",
                style = MaterialTheme.typography.headlineMedium.copy(
                  fontSize = 30.sp,
                  fontWeight = FontWeight.ExtraBold
                ),
                color = MaterialTheme.colorScheme.onSurface
              )

              Spacer(modifier = Modifier.height(14.dp))

              // Nisab Standard Selector Buttons
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                // Silver Nisab Button
                val isSilver = nisabStandard == "SILVER"
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                      if (isSilver) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                    .border(
                      width = 1.dp,
                      color = if (isSilver) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                      shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { nisabStandard = "SILVER" }
                    .padding(vertical = 10.dp, horizontal = 8.dp)
                    .testTag("btn_silver_nisab"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "Silver Nisab (52.5 Tola)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSilver) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                  )
                }

                // Gold Nisab Button
                val isGold = nisabStandard == "GOLD"
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                      if (isGold) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                    .border(
                      width = 1.dp,
                      color = if (isGold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                      shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { nisabStandard = "GOLD" }
                    .padding(vertical = 10.dp, horizontal = 8.dp)
                    .testTag("btn_gold_nisab"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "Gold Nisab (7.5 Tola)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isGold) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              // Rate footnote & edit button
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Rates: Gold Rs. ${numberFormat.format(goldRatePerGram * GRAMS_PER_TOLA)}/tola • Silver Rs. ${numberFormat.format(silverRatePerGram * GRAMS_PER_TOLA)}/tola",
                  fontSize = 11.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = "Edit Rates",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.clickable { showRateDialog = true }
                )
              }
            }
          }
        }

        // 2. Gold Holdings & Karat
        item {
          Column(
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "1. Gold Holdings & Karat",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Weight Field + Tola / Gram Toggle
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedTextField(
                value = goldWeightInput,
                onValueChange = { goldWeightInput = it },
                placeholder = { Text("Gold Weight", color = MaterialTheme.colorScheme.outline) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = standardFieldColors,
                modifier = Modifier
                  .weight(1f)
                  .testTag("input_gold_weight")
              )

              // Unit Selector: Tola / Gram
              Row(
                modifier = Modifier
                  .height(56.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                  .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                  .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                val isTola = goldUnit == "Tola"
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isTola) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .border(
                      width = if (isTola) 1.dp else 0.dp,
                      color = if (isTola) MaterialTheme.colorScheme.primary else Color.Transparent,
                      shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { goldUnit = "Tola" }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("toggle_gold_tola"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "Tola",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isTola) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }

                val isGram = goldUnit == "Gram"
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isGram) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .border(
                      width = if (isGram) 1.dp else 0.dp,
                      color = if (isGram) MaterialTheme.colorScheme.primary else Color.Transparent,
                      shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { goldUnit = "Gram" }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("toggle_gold_gram"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "Gram",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isGram) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Karat Selector Pills: 24K, 22K, 21K, 18K (using Gold theme accents)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              val karats = listOf("24K", "22K", "21K", "18K")
              karats.forEach { k ->
                val isSelected = goldKarat == k
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      if (isSelected) GoldContainer
                      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                    .border(
                      width = 1.dp,
                      color = if (isSelected) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                      shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { goldKarat = k }
                    .padding(vertical = 10.dp)
                    .testTag("chip_gold_$k"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = k,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) AmberGlow200 else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }

            if (goldWeight > 0) {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Pure 24K: ${String.format("%.3f", goldPureTola)} Tola (${String.format("%.2f", goldPureGrams)}g) • Value: Rs. ${numberFormat.format(goldTotalVal)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) GoldAccentLight else GoldAccent,
                modifier = Modifier.padding(start = 2.dp)
              )
            }
          }
        }

        // 3. Silver Holdings & Karat
        item {
          Column(
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "2. Silver Holdings",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Weight Field + Tola / Gram Toggle
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedTextField(
                value = silverWeightInput,
                onValueChange = { silverWeightInput = it },
                placeholder = { Text("Silver Weight", color = MaterialTheme.colorScheme.outline) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = standardFieldColors,
                modifier = Modifier
                  .weight(1f)
                  .testTag("input_silver_weight")
              )

              // Unit Selector: Tola / Gram
              Row(
                modifier = Modifier
                  .height(56.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                  .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                  .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                val isTola = silverUnit == "Tola"
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isTola) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .border(
                      width = if (isTola) 1.dp else 0.dp,
                      color = if (isTola) MaterialTheme.colorScheme.primary else Color.Transparent,
                      shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { silverUnit = "Tola" }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("toggle_silver_tola"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "Tola",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isTola) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }

                val isGram = silverUnit == "Gram"
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isGram) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .border(
                      width = if (isGram) 1.dp else 0.dp,
                      color = if (isGram) MaterialTheme.colorScheme.primary else Color.Transparent,
                      shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { silverUnit = "Gram" }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("toggle_silver_gram"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "Gram",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isGram) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Karat Selector Pills for Silver (using TransferBlue cool tones)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              val silverKarats = listOf("24K", "22K", "21K", "18K")
              silverKarats.forEach { k ->
                val isSelected = silverKarat == k
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      if (isSelected) TransferBlueSoft
                      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                    .border(
                      width = 1.dp,
                      color = if (isSelected) TransferBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                      shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { silverKarat = k }
                    .padding(vertical = 10.dp)
                    .testTag("chip_silver_$k"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = k,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) TransferBlue else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }

            if (silverWeight > 0) {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Pure Silver: ${String.format("%.3f", silverPureTola)} Tola (${String.format("%.2f", silverPureGrams)}g) • Value: Rs. ${numberFormat.format(silverTotalVal)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TransferBlue,
                modifier = Modifier.padding(start = 2.dp)
              )
            }
          }
        }

        // 4. Cash / Bank and Debts to Deduct
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            // Cash / Bank Input
            OutlinedTextField(
              value = cashInput,
              onValueChange = { cashInput = it },
              label = { Text("Cash / Bank (Rs.)", fontSize = 12.sp) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = standardFieldColors,
              modifier = Modifier
                .weight(1f)
                .testTag("input_cash_bank")
            )

            // Debts to Deduct (Stylized with app's ExpenseRed liability theme instead of green)
            OutlinedTextField(
              value = debtsInput,
              onValueChange = { debtsInput = it },
              label = { Text("Debts to Deduct (Rs.)", fontSize = 12.sp, color = ExpenseRed) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                focusedBorderColor = ExpenseRed,
                unfocusedBorderColor = ExpenseRed.copy(alpha = 0.6f),
                focusedLabelColor = ExpenseRed,
                unfocusedLabelColor = ExpenseRed,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("input_debts")
            )
          }
        }

        // Additional Assets Expansion Tile
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { showAdditionalAssets = !showAdditionalAssets },
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "More Assets (Inventory, Loans Lent)",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                  imageVector = if (showAdditionalAssets) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              AnimatedVisibility(visible = showAdditionalAssets) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  OutlinedTextField(
                    value = merchandiseInput,
                    onValueChange = { merchandiseInput = it },
                    label = { Text("Business Stock / Merchandise Goods (Rs.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = standardFieldColors,
                    modifier = Modifier.fillMaxWidth()
                  )
                  OutlinedTextField(
                    value = receivablesInput,
                    onValueChange = { receivablesInput = it },
                    label = { Text("Loans Given to Others (Recoverable Rs.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = standardFieldColors,
                    modifier = Modifier.fillMaxWidth()
                  )
                }
              }
            }
          }
        }

        if (savedSuccess) {
          item {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IncomeGreen)
              Spacer(Modifier.width(6.dp))
              Text("Zakat calculation saved successfully!", color = IncomeGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
          }
        }
      }

      // -------------------------------------------------------------
      // TAB: QUICK PRICE (Suite Feature)
      // -------------------------------------------------------------
      if (activeTab == "Quick Price") {
        item {
          QuickPriceCalculator(
            goldRatePerGram = goldRatePerGram,
            silverRatePerGram = silverRatePerGram
          )
        }
      }

      // -------------------------------------------------------------
      // TAB: JEWELRY BILL (Suite Feature)
      // -------------------------------------------------------------
      if (activeTab == "Jewelry Bill") {
        item {
          JewelryBillCalculator(
            goldRatePerGram = goldRatePerGram
          )
        }
      }

      // -------------------------------------------------------------
      // TAB: PURITY / SCRAP (Suite Feature)
      // -------------------------------------------------------------
      if (activeTab == "Purity / Scrap") {
        item {
          PurityScrapCalculator(
            goldRatePerGram = goldRatePerGram
          )
        }
      }
    }
  }

  // Market Rates Editor Dialog
  if (showRateDialog) {
    SarafaRateDialog(
      initialGoldGram = goldRatePerGram,
      initialSilverGram = silverRatePerGram,
      onDismiss = { showRateDialog = false },
      onSave = { newGoldGram, newSilverGram ->
        goldRatePerGram = newGoldGram
        silverRatePerGram = newSilverGram
        viewModel.saveZakatCalculation(
          goldPrice = newGoldGram,
          silverPrice = newSilverGram,
          standard = nisabStandard,
          cashInHand = cashPaisa,
          bankBalances = 0L,
          goldValue = goldValPaisa,
          silverValue = silverValPaisa,
          investments = 0L,
          inventory = merchandisePaisa,
          receivables = receivablesPaisa,
          liabilities = debtsPaisa,
          netZakatable = netZakatablePaisa,
          threshold = activeNisabPaisa,
          isAbove = isAboveNisab,
          payable = zakatPayablePaisa
        )
        showRateDialog = false
      }
    )
  }
}

// ---------------------------------------------------------------------------
// SUITE SUB-COMPONENTS (THEME-ALIGNED)
// ---------------------------------------------------------------------------

@Composable
fun QuickPriceCalculator(
  goldRatePerGram: Double,
  silverRatePerGram: Double
) {
  var metalType by remember { mutableStateOf("Gold") } // "Gold" or "Silver"
  var weightInput by remember { mutableStateOf("1") }
  var unit by remember { mutableStateOf("Tola") }
  var karat by remember { mutableStateOf("24K") }

  val weight = weightInput.toDoubleOrNull() ?: 0.0
  val ratePerGram = if (metalType == "Gold") goldRatePerGram else silverRatePerGram
  val grams = if (unit == "Tola") weight * GRAMS_PER_TOLA else weight
  val pureGrams = grams * getKaratPurity(karat)
  val totalPrice = pureGrams * ratePerGram

  val format = NumberFormat.getNumberInstance(Locale.US)

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Text(
        text = "Instant Metal Price Estimator",
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
      )

      // Metal Type
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("Gold", "Silver").forEach { m ->
          val selected = metalType == m
          val isGoldItem = m == "Gold"
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(
                if (selected) {
                  if (isGoldItem) GoldContainer else TransferBlueSoft
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
              )
              .border(
                1.dp,
                if (selected) {
                  if (isGoldItem) GoldAccent else TransferBlue
                } else {
                  MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                },
                RoundedCornerShape(10.dp)
              )
              .clickable { metalType = m }
              .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = m,
              fontWeight = FontWeight.Bold,
              color = if (selected) {
                if (isGoldItem) AmberGlow200 else TransferBlue
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              }
            )
          }
        }
      }

      // Weight & Unit
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = weightInput,
          onValueChange = { weightInput = it },
          label = { Text("Weight") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
          )
        )

        Row(
          modifier = Modifier
            .height(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          listOf("Tola", "Gram").forEach { u ->
            val sel = unit == u
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                .border(
                  if (sel) 1.dp else 0.dp,
                  if (sel) MaterialTheme.colorScheme.primary else Color.Transparent,
                  RoundedCornerShape(8.dp)
                )
                .clickable { unit = u }
                .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
              Text(
                text = u,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (sel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      // Karats
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("24K", "22K", "21K", "18K").forEach { k ->
          val sel = karat == k
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(
                if (sel) GoldContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
              )
              .border(
                1.dp,
                if (sel) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                RoundedCornerShape(8.dp)
              )
              .clickable { karat = k }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = k,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = if (sel) AmberGlow200 else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      // Result Summary
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = "Calculated Valuation",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Rs. ${format.format(totalPrice.toLong())}",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Gross: ${String.format("%.2f", grams)}g • Pure 24K: ${String.format("%.2f", pureGrams)}g (${String.format("%.3f", pureGrams / GRAMS_PER_TOLA)} Tola)",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

@Composable
fun JewelryBillCalculator(goldRatePerGram: Double) {
  var weightInput by remember { mutableStateOf("1") }
  var unit by remember { mutableStateOf("Tola") }
  var karat by remember { mutableStateOf("22K") }
  var makingChargesInput by remember { mutableStateOf("1500") } // Rs. per gram or per tola
  var makingType by remember { mutableStateOf("Per Gram") }
  var wastagePercentInput by remember { mutableStateOf("2") }

  val weight = weightInput.toDoubleOrNull() ?: 0.0
  val grams = if (unit == "Tola") weight * GRAMS_PER_TOLA else weight
  val pureGrams = grams * getKaratPurity(karat)
  val goldCost = pureGrams * goldRatePerGram

  val makingRate = makingChargesInput.toDoubleOrNull() ?: 0.0
  val makingTotal = if (makingType == "Per Gram") makingRate * grams else makingRate * (grams / GRAMS_PER_TOLA)
  val wastagePercent = (wastagePercentInput.toDoubleOrNull() ?: 0.0) / 100.0
  val wastageCost = goldCost * wastagePercent
  val grandTotal = goldCost + makingTotal + wastageCost

  val format = NumberFormat.getNumberInstance(Locale.US)

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = "Jewelry Quotation & Invoice Bill",
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = weightInput,
          onValueChange = { weightInput = it },
          label = { Text("Weight ($unit)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
          )
        )
        Row(
          modifier = Modifier
            .height(56.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
            .padding(4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          listOf("Tola", "Gram").forEach { u ->
            val sel = unit == u
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                .clickable { unit = u }
                .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
              Text(
                text = u,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (sel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("24K", "22K", "21K", "18K").forEach { k ->
          val sel = karat == k
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(
                if (sel) GoldContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
              )
              .border(
                1.dp,
                if (sel) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                RoundedCornerShape(8.dp)
              )
              .clickable { karat = k }
              .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = k,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = if (sel) AmberGlow200 else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = makingChargesInput,
          onValueChange = { makingChargesInput = it },
          label = { Text("Making Charges (Rs.)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
          )
        )
        OutlinedTextField(
          value = wastagePercentInput,
          onValueChange = { wastagePercentInput = it },
          label = { Text("Kaat / Wastage %") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
          )
        )
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Invoice Breakdown",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Gold Value ($karat)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Text("Rs. ${format.format(goldCost.toLong())}", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Making Charges", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Text("Rs. ${format.format(makingTotal.toLong())}", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Kaat / Wastage", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Text("Rs. ${format.format(wastageCost.toLong())}", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
          }
          Spacer(modifier = Modifier.height(6.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total Bill", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
              text = "Rs. ${format.format(grandTotal.toLong())}",
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 16.sp
            )
          }
        }
      }
    }
  }
}

@Composable
fun PurityScrapCalculator(goldRatePerGram: Double) {
  var scrapWeightInput by remember { mutableStateOf("1") }
  var scrapUnit by remember { mutableStateOf("Tola") }
  var scrapKarat by remember { mutableStateOf("21K") }

  val weight = scrapWeightInput.toDoubleOrNull() ?: 0.0
  val grams = if (scrapUnit == "Tola") weight * GRAMS_PER_TOLA else weight
  val purity = getKaratPurity(scrapKarat)
  val pure24KGrams = grams * purity
  val pure24KTola = pure24KGrams / GRAMS_PER_TOLA
  val cashValue = pure24KGrams * goldRatePerGram

  val format = NumberFormat.getNumberInstance(Locale.US)

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = "Scrap Gold & Purity Exchange",
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = scrapWeightInput,
          onValueChange = { scrapWeightInput = it },
          label = { Text("Scrap Weight") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
          )
        )
        Row(
          modifier = Modifier
            .height(56.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
            .padding(4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          listOf("Tola", "Gram").forEach { u ->
            val sel = scrapUnit == u
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                .clickable { scrapUnit = u }
                .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
              Text(
                text = u,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (sel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      Text("Select Scrap Karat:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("22K", "21K", "18K", "14K").forEach { k ->
          val sel = scrapKarat == k
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(
                if (sel) GoldContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
              )
              .border(
                1.dp,
                if (sel) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                RoundedCornerShape(8.dp)
              )
              .clickable { scrapKarat = k }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = k,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = if (sel) AmberGlow200 else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = "Fine 24K Pure Recovery",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "${String.format("%.3f", pure24KTola)} Tola (${String.format("%.2f", pure24KGrams)}g)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Estimated Cash Value: Rs. ${format.format(cashValue.toLong())}",
            fontSize = 12.sp,
            color = GoldAccent,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    }
  }
}

// ---------------------------------------------------------------------------
// SARAFA RATE EDITOR DIALOG
// ---------------------------------------------------------------------------

@Composable
fun SarafaRateDialog(
  initialGoldGram: Double,
  initialSilverGram: Double,
  onDismiss: () -> Unit,
  onSave: (goldGram: Double, silverGram: Double) -> Unit
) {
  var goldTolaInput by remember {
    mutableStateOf(NumberFormat.getNumberInstance(Locale.US).apply { isGroupingUsed = false }.format((initialGoldGram * GRAMS_PER_TOLA).toLong()))
  }
  var silverTolaInput by remember {
    mutableStateOf(NumberFormat.getNumberInstance(Locale.US).apply { isGroupingUsed = false }.format((initialSilverGram * GRAMS_PER_TOLA).toLong()))
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text("Live Sarafa Market Rates", fontWeight = FontWeight.Bold)
    },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          "Enter local bullion market rates per Tola (1 Tola = 11.664g). Rates per gram and Nisab will recalculate automatically.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
          value = goldTolaInput,
          onValueChange = { goldTolaInput = it },
          label = { Text("Gold 24K Rate / Tola (Rs.)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = silverTolaInput,
          onValueChange = { silverTolaInput = it },
          label = { Text("Silver Rate / Tola (Rs.)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth()
        )

        val gTola = goldTolaInput.toDoubleOrNull() ?: (initialGoldGram * GRAMS_PER_TOLA)
        val sTola = silverTolaInput.toDoubleOrNull() ?: (initialSilverGram * GRAMS_PER_TOLA)
        val sNisab = 52.5 * sTola

        Text(
          text = "Resulting Silver Nisab (52.5 Tola): Rs. ${NumberFormat.getNumberInstance(Locale.US).format(sNisab.toLong())}",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val gTola = goldTolaInput.toDoubleOrNull() ?: (initialGoldGram * GRAMS_PER_TOLA)
          val sTola = silverTolaInput.toDoubleOrNull() ?: (initialSilverGram * GRAMS_PER_TOLA)
          val gGram = gTola / GRAMS_PER_TOLA
          val sGram = sTola / GRAMS_PER_TOLA
          onSave(gGram, sGram)
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary
        )
      ) {
        Text("Save Rates")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    }
  )
}
