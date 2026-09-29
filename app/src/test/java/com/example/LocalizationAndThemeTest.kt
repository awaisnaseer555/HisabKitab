package com.example

import com.example.domain.model.AppLanguage
import com.example.domain.model.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationAndThemeTest {

  @Test
  fun `verify Urdu and Arabic translations exist for core strings`() {
    val urduDashboard = AppStrings.get("dashboard", AppLanguage.URDU)
    assertEquals("ڈیش بورڈ", urduDashboard)

    val arabicDashboard = AppStrings.get("dashboard", AppLanguage.ARABIC)
    assertEquals("لوحة التحكم", arabicDashboard)

    val urduAppName = AppStrings.get("app_name", AppLanguage.URDU)
    assertEquals("حساب کتاب", urduAppName)

    val arabicAppName = AppStrings.get("app_name", AppLanguage.ARABIC)
    assertEquals("حساب كتاب", arabicAppName)

    val urduDarkMode = AppStrings.get("dark_mode", AppLanguage.URDU)
    assertEquals("ڈارک موڈ", urduDarkMode)

    val arabicDarkMode = AppStrings.get("dark_mode", AppLanguage.ARABIC)
    assertEquals("الوضع الداكن", arabicDarkMode)

    val urduLightMode = AppStrings.get("light_mode", AppLanguage.URDU)
    assertEquals("لائٹ موڈ", urduLightMode)

    val arabicLightMode = AppStrings.get("light_mode", AppLanguage.ARABIC)
    assertEquals("الوضع الفاتح", arabicLightMode)
  }

  @Test
  fun `verify RTL properties for Arabic and Urdu`() {
    assertTrue("Urdu must be RTL", AppLanguage.URDU.isRtl)
    assertTrue("Arabic must be RTL", AppLanguage.ARABIC.isRtl)
    assertEquals(false, AppLanguage.ENGLISH.isRtl)
  }
}
