package com.example.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object NewsSyncScheduler {
  private const val UNIQUE_SYNC_WORK_NAME = "zendex_system_news_sync"

  fun scheduleSystemSync(context: Context) {
    val constraints =
      Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .setRequiresBatteryNotLow(true)
        .build()

    val syncRequest =
      PeriodicWorkRequestBuilder<NewsSyncWorker>(15, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
        .build()

    WorkManager.getInstance(context.applicationContext)
      .enqueueUniquePeriodicWork(
        UNIQUE_SYNC_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        syncRequest,
      )
  }
}
