package com.example

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.notifications.NewsNotificationHelper
import com.example.sync.NewsSyncScheduler
import java.util.Locale

class ZendexApplication : Application(), ImageLoaderFactory, Configuration.Provider {
  override val workManagerConfiguration: Configuration
    get() =
      Configuration.Builder()
        .setMinimumLoggingLevel(Log.ERROR)
        .build()

  override fun onCreate() {
    super.onCreate()
    Locale.setDefault(Locale.US)
    NewsNotificationHelper.ensureChannel(this)
    NewsSyncScheduler.scheduleSystemSync(this)
  }

  override fun newImageLoader(): ImageLoader =
    ImageLoader.Builder(this)
      .memoryCache {
        MemoryCache.Builder(this)
          .maxSizePercent(0.25)
          .build()
      }
      .diskCache {
        DiskCache.Builder()
          .directory(cacheDir.resolve("image_cache"))
          .maxSizeBytes(64L * 1024L * 1024L)
          .build()
      }
      .crossfade(false)
      .allowHardware(true)
      .respectCacheHeaders(false)
      .build()
}
