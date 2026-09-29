package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.HisabKitabDatabase
import com.example.data.local.entity.AccountEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class HisabKitabWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray
  ) {
    updateAllWidgets(context, appWidgetManager, appWidgetIds)
  }

  companion object {
    fun triggerUpdate(context: Context) {
      val intent = Intent(context, HisabKitabWidgetProvider::class.java).apply {
        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
      }
      val manager = AppWidgetManager.getInstance(context)
      val ids = manager.getAppWidgetIds(ComponentName(context, HisabKitabWidgetProvider::class.java))
      intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
      context.sendBroadcast(intent)
    }

    private fun updateAllWidgets(
      context: Context,
      appWidgetManager: AppWidgetManager,
      appWidgetIds: IntArray
    ) {
      CoroutineScope(Dispatchers.IO).launch {
        var totalBalancePaisa = 0L
        try {
          val db = HisabKitabDatabase.getInstance(context)
          val accounts: List<AccountEntity> = db.dao().getAllAccountsDirect()
          totalBalancePaisa = accounts.filter { !it.isDeleted && !it.isArchived }.sumOf { it.currentBalancePaisa }
        } catch (_: Exception) {
          // Fallback if DB is initializing
        }

        val formattedAmount = formatCurrency(totalBalancePaisa)

        for (appWidgetId in appWidgetIds) {
          val views = RemoteViews(context.packageName, R.layout.widget_hisab_kitab)
          views.setTextViewText(R.id.widget_balance_amount, formattedAmount)

          // 1. Root Click -> Open App
          val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          }
          val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
          )
          views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)

          // 2. Add Expense Button
          val expenseIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("shortcut_action", "add_expense")
          }
          val expensePendingIntent = PendingIntent.getActivity(
            context,
            1,
            expenseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
          )
          views.setOnClickPendingIntent(R.id.widget_btn_expense, expensePendingIntent)

          // 3. Add Income Button
          val incomeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("shortcut_action", "add_income")
          }
          val incomePendingIntent = PendingIntent.getActivity(
            context,
            2,
            incomeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
          )
          views.setOnClickPendingIntent(R.id.widget_btn_income, incomePendingIntent)

          appWidgetManager.updateAppWidget(appWidgetId, views)
        }
      }
    }

    private fun formatCurrency(paisa: Long): String {
      val rupees = paisa / 100.0
      val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
      }
      return "Rs. " + formatter.format(rupees)
    }
  }
}
