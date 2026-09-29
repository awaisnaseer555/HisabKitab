package com.example.service.sync

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.HisabKitabDatabase
import com.example.service.auth.FirebaseAuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.util.concurrent.TimeUnit

class SyncWorker(
  appContext: Context,
  workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

  private val TAG = "SyncWorker"

  override suspend fun doWork(): Result {
    Log.d(TAG, "Executing background sync...")
    val scope = CoroutineScope(Dispatchers.IO)
    val db = HisabKitabDatabase.getDatabase(applicationContext, scope)
    val authManager = FirebaseAuthManager(applicationContext)
    val syncManager = SyncManager(applicationContext, db.dao(), authManager)

    return try {
      val syncResult = syncManager.performSync()
      if (syncResult.isSuccess) {
        Log.d(TAG, "Sync finished successfully")
        Result.success()
      } else {
        Log.w(TAG, "Sync failed, retrying with backoff...")
        Result.retry()
      }
    } catch (e: Exception) {
      Log.e(TAG, "Sync worker exception: ${e.message}")
      Result.retry()
    }
  }

  companion object {
    private const val PERIODIC_WORK_NAME = "hisabkitab_periodic_sync"
    private const val ONE_TIME_WORK_NAME = "hisabkitab_immediate_sync"

    fun schedulePeriodicSync(context: Context) {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .setRequiresBatteryNotLow(true)
        .build()

      val periodicRequest = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
        .build()

      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        periodicRequest
      )
    }

    fun triggerImmediateSync(context: Context) {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      val oneTimeRequest = OneTimeWorkRequestBuilder<SyncWorker>()
        .setConstraints(constraints)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
        .build()

      WorkManager.getInstance(context).enqueueUniqueWork(
        ONE_TIME_WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        oneTimeRequest
      )
    }
  }
}
