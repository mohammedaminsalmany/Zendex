package com.example

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.notifications.NewsNotificationHelper
import com.example.ui.ZendexApp
import java.util.Locale

class MainActivity : ComponentActivity() {
  private var notificationArticleId by mutableStateOf<String?>(null)

  override fun attachBaseContext(newBase: Context) {
    val config = Configuration(newBase.resources.configuration).apply {
      setLocale(Locale.US)
      setLayoutDirection(Locale.US)
    }
    super.attachBaseContext(newBase.createConfigurationContext(config))
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    notificationArticleId = intent?.getStringExtra(NewsNotificationHelper.EXTRA_ARTICLE_ID)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      window.isStatusBarContrastEnforced = false
      window.isNavigationBarContrastEnforced = false
    }
    setContent {
      ZendexApp(
        notificationArticleId = notificationArticleId,
        onNotificationArticleHandled = { notificationArticleId = null },
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val articleId = intent.getStringExtra(NewsNotificationHelper.EXTRA_ARTICLE_ID)
    if (!articleId.isNullOrBlank()) {
      notificationArticleId = articleId
    }
  }
}
