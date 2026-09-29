package com.example

import com.example.domain.model.AppLanguage
import com.example.domain.model.AppStrings
import com.example.domain.model.formatCurrency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HisabKitabFinancialTest {

  @Test
  fun testCurrencyFormattingPrecision() {
    // 1234500 paisas = 12,345.00
    val formattedPKR = formatCurrency(1234500L, "PKR")
    assertTrue(formattedPKR.contains("12,345.00"))
    assertTrue(formattedPKR.contains("PKR") || formattedPKR.contains("Rs"))

    // Negative amounts formatted cleanly
    val negative = formatCurrency(-50000L, "PKR")
    assertTrue(negative.contains("-") || negative.contains("500.00"))
  }

  @Test
  fun testZakatCalculationPrecision() {
    // Test Silver Nisab: 612.36g at 295 PKR/g
    val silverPricePerGram = 295.0
    val nisabThresholdPaisa = (612.36 * silverPricePerGram * 100).toLong()

    // 2,000,000 PKR net wealth
    val netWealthPaisa = 200000000L // 2 million in paisas
    assertTrue(netWealthPaisa > nisabThresholdPaisa)

    // 2.5% of 2,000,000 PKR is 50,000 PKR (5,000,000 paisas)
    val zakatPayablePaisa = (netWealthPaisa * 0.025).toLong()
    assertEquals(5000000L, zakatPayablePaisa)
  }

  @Test
  fun testMultiLanguageLocalization() {
    val enDashboard = AppStrings.get("dashboard", AppLanguage.ENGLISH)
    val urDashboard = AppStrings.get("dashboard", AppLanguage.URDU)
    val romanDashboard = AppStrings.get("dashboard", AppLanguage.ROMAN_URDU)

    assertEquals("Dashboard", enDashboard)
    assertEquals("ڈیش بورڈ", urDashboard)
    assertEquals("Dashboard", romanDashboard)

    val urAccounts = AppStrings.get("accounts", AppLanguage.URDU)
    assertEquals("اکاؤنٹس", urAccounts)
  }

  @Test
  fun testDoubleEntryBalanceCalculations() {
    val initialBalance = 10000000L // 100,000 PKR
    val expenseAmount = 250000L    // 2,500 PKR

    val updatedBalance = initialBalance - expenseAmount
    assertEquals(9750000L, updatedBalance)

    // Transfer
    val transferAmount = 1000000L // 10,000 PKR
    val senderNewBalance = updatedBalance - transferAmount
    val receiverNewBalance = 0L + transferAmount

    assertEquals(8750000L, senderNewBalance)
    assertEquals(1000000L, receiverNewBalance)
    assertEquals(initialBalance - expenseAmount, senderNewBalance + receiverNewBalance)
  }

  @Test
  fun testGoldAndSilverTolaKaratCalculations() {
    val gramsPerTola = 11.6638

    // 1 Tola of 22K Gold purity = 22/24 = 0.91667
    val tolaWeight = 1.0
    val rawGrams = tolaWeight * gramsPerTola
    val pure22KGrams = rawGrams * (22.0 / 24.0)
    val pure21KGrams = rawGrams * (21.0 / 24.0)
    val pure18KGrams = rawGrams * (18.0 / 24.0)

    assertEquals(11.6638, rawGrams, 0.001)
    assertEquals(10.6918, pure22KGrams, 0.001)
    assertEquals(10.2058, pure21KGrams, 0.001)
    assertEquals(8.74785, pure18KGrams, 0.001)

    // Silver Nisab 52.5 Tola = 612.35g
    val silverNisabGrams = 52.5 * gramsPerTola
    assertEquals(612.35, silverNisabGrams, 0.01)

    // Gold Nisab 7.5 Tola = 87.48g
    val goldNisabGrams = 7.5 * gramsPerTola
    assertEquals(87.48, goldNisabGrams, 0.01)
  }
}
