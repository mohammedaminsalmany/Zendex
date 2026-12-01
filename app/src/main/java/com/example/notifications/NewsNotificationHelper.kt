package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.NewsArticle
import com.example.util.TextDirectionUtils

object NewsNotificationHelper {
  const val CHANNEL_ID = "zendex_latest_news"
  private const val CHANNEL_NAME = "Latest News"
  private const val CHANNEL_DESCRIPTION = "Notifications for the latest tech news stories."
  private const val NOTIFICATION_ID = 1001
  const val EXTRA_ARTICLE_ID = "extra_article_id"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(NotificationManager::class.java) ?: return
    if (manager.getNotificationChannel(CHANNEL_ID) != null) return
    val channel =
      NotificationChannel(
        CHANNEL_ID,
        CHANNEL_NAME,
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = CHANNEL_DESCRIPTION
        enableLights(true)
        lightColor = 0xFF007AFF.toInt()
      }
    manager.createNotificationChannel(channel)
  }

  fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
  }

  fun notifyLatestArticle(context: Context, article: NewsArticle): Boolean {
    if (!hasNotificationPermission(context)) return false
    ensureChannel(context)

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_ARTICLE_ID, article.id)
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        article.id.hashCode(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val rawBody = article.excerpt.ifBlank { article.source }
    val titleText = TextDirectionUtils.bidiIsolate(article.title)
    val bodyText = TextDirectionUtils.bidiIsolate(rawBody)
    val sourceText = TextDirectionUtils.bidiIsolate(article.source)
    val appIconBitmap = loadAppIconBitmap(context)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_star)
        .apply {
          if (appIconBitmap != null) {
            setLargeIcon(appIconBitmap)
          }
        }
        .setColor(0xFF007AFF.toInt())
        .setContentTitle(titleText)
        .setContentText(bodyText)
        .setSubText(sourceText)
        .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()

    return runCatching {
      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
      true
    }.getOrDefault(false)
  }

  private fun loadAppIconBitmap(context: Context): Bitmap? =
    runCatching {
      val drawable = context.packageManager.getApplicationIcon(context.applicationInfo)
      val sizePx = (48 * context.resources.displayMetrics.density).toInt().coerceIn(96, 192)
      val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      drawable.setBounds(0, 0, canvas.width, canvas.height)
      drawable.draw(canvas)
      bitmap
    }.getOrNull()
}
