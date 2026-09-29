package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserPreferences(
  val userName: String = "Muhammad Awais",
  val userEmail: String = "awais@hisabkitab.app",
  val userPhone: String = "+92 300 1234567",
  val currency: String = "PKR",
  val language: AppLanguage = AppLanguage.ENGLISH,
  val isDarkMode: Boolean? = null, // null = system, true = dark, false = light
  val isAppLocked: Boolean = false,
  val appMode: AppMode = AppMode.FULL, // EASY or FULL mode
  val goldPricePerGram: Double = 24500.0,
  val silverPricePerGram: Double = 295.0,
  val nisabStandard: String = "SILVER",
  val financialYearStartMonth: Int = 7, // July
  val raastId: String = "03001234567",
  val bankName: String = "Meezan Bank",
  val bankIban: String = "",
  val bankAccountTitle: String = "Muhammad Awais",
  val walletNumber: String = "03001234567"
)

class UserPreferencesRepository(context: Context) {
  private val prefs: SharedPreferences =
    context.getSharedPreferences("hisabkitab_user_prefs", Context.MODE_PRIVATE)

  private val _preferences = MutableStateFlow(loadPreferences())
  val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

  private fun loadPreferences(): UserPreferences {
    val langCode = prefs.getString("language", AppLanguage.ENGLISH.name) ?: AppLanguage.ENGLISH.name
    val lang = try { AppLanguage.valueOf(langCode) } catch (e: Exception) { AppLanguage.ENGLISH }

    val modeCode = prefs.getString("app_mode", AppMode.FULL.name) ?: AppMode.FULL.name
    val mode = try { AppMode.valueOf(modeCode) } catch (e: Exception) { AppMode.FULL }

    val darkVal = if (prefs.contains("is_dark_mode")) prefs.getBoolean("is_dark_mode", false) else null

    return UserPreferences(
      userName = prefs.getString("user_name", "Muhammad Awais") ?: "Muhammad Awais",
      userEmail = prefs.getString("user_email", "awais@hisabkitab.app") ?: "awais@hisabkitab.app",
      userPhone = prefs.getString("user_phone", "+92 300 1234567") ?: "+92 300 1234567",
      currency = prefs.getString("currency", "PKR") ?: "PKR",
      language = lang,
      isDarkMode = darkVal,
      isAppLocked = prefs.getBoolean("is_app_locked", false),
      appMode = mode,
      goldPricePerGram = prefs.getFloat("gold_price", 24500.0f).toDouble(),
      silverPricePerGram = prefs.getFloat("silver_price", 295.0f).toDouble(),
      nisabStandard = prefs.getString("nisab_standard", "SILVER") ?: "SILVER",
      raastId = prefs.getString("raast_id", "03001234567") ?: "03001234567",
      bankName = prefs.getString("bank_name", "Meezan Bank") ?: "Meezan Bank",
      bankIban = prefs.getString("bank_iban", "") ?: "",
      bankAccountTitle = prefs.getString("bank_account_title", "Muhammad Awais") ?: "Muhammad Awais",
      walletNumber = prefs.getString("wallet_number", "03001234567") ?: "03001234567"
    )
  }

  fun updatePaymentDetails(raastId: String, bankName: String, iban: String, accountTitle: String, walletNumber: String) {
    prefs.edit()
      .putString("raast_id", raastId)
      .putString("bank_name", bankName)
      .putString("bank_iban", iban)
      .putString("bank_account_title", accountTitle)
      .putString("wallet_number", walletNumber)
      .apply()
    _preferences.value = _preferences.value.copy(
      raastId = raastId,
      bankName = bankName,
      bankIban = iban,
      bankAccountTitle = accountTitle,
      walletNumber = walletNumber
    )
  }

  fun updateCurrency(newCurrency: String) {
    prefs.edit().putString("currency", newCurrency).apply()
    _preferences.value = _preferences.value.copy(currency = newCurrency)
  }

  fun updateLanguage(newLang: AppLanguage) {
    prefs.edit().putString("language", newLang.name).apply()
    _preferences.value = _preferences.value.copy(language = newLang)
  }

  fun updateTheme(isDark: Boolean?) {
    if (isDark == null) {
      prefs.edit().remove("is_dark_mode").apply()
    } else {
      prefs.edit().putBoolean("is_dark_mode", isDark).apply()
    }
    _preferences.value = _preferences.value.copy(isDarkMode = isDark)
  }

  fun updateProfile(name: String, email: String, phone: String) {
    prefs.edit()
      .putString("user_name", name)
      .putString("user_email", email)
      .putString("user_phone", phone)
      .apply()
    _preferences.value = _preferences.value.copy(
      userName = name,
      userEmail = email,
      userPhone = phone
    )
  }

  fun updateMetalPrices(goldPrice: Double, silverPrice: Double, standard: String) {
    prefs.edit()
      .putFloat("gold_price", goldPrice.toFloat())
      .putFloat("silver_price", silverPrice.toFloat())
      .putString("nisab_standard", standard)
      .apply()
    _preferences.value = _preferences.value.copy(
      goldPricePerGram = goldPrice,
      silverPricePerGram = silverPrice,
      nisabStandard = standard
    )
  }

  fun setAppLock(enabled: Boolean) {
    prefs.edit().putBoolean("is_app_locked", enabled).apply()
    _preferences.value = _preferences.value.copy(isAppLocked = enabled)
  }

  fun updateAppMode(mode: AppMode) {
    prefs.edit().putString("app_mode", mode.name).apply()
    _preferences.value = _preferences.value.copy(appMode = mode)
  }
}
