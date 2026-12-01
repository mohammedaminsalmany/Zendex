package com.example.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.PreferencesRepository
import com.example.data.local.ZendexDatabase
import com.example.data.model.NewsArticle
import com.example.data.remote.FeedFetcher
import com.example.data.remote.FetchFeedResult
import com.example.data.remote.RssParser
import com.example.data.repository.NewsRepository
import com.example.notifications.NewsNotificationHelper
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

class NewsSyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    if (!hasInternetConnection()) {
      return Result.retry()
    }

    val db = ZendexDatabase.getInstance(applicationContext)
    val dao = db.zendexDao()
    val repository = NewsRepository(dao, PreferencesRepository(applicationContext))

    val enabledFeeds = repository.allFeedsFlow.first().filter { it.isEnabled }
    if (enabledFeeds.isEmpty()) {
      return Result.success()
    }

    val results =
      coroutineScope {
        enabledFeeds
          .map { feed ->
            async {
              feed to repository.fetchFeed(feed)
            }
          }
          .awaitAll()
      }

    val collected = mutableListOf<NewsArticle>()
    val answeredIds = HashSet<String>()

    results.forEach { (feed, result) ->
      if (result is FetchFeedResult.Success) {
        var resolvedName = feed.name
        if (feed.isCustom && result.feedTitle.isNotBlank() && feed.name == RssParser.extractHost(feed.url)) {
          repository.renameCustomFeed(feed.id, result.feedTitle)
          resolvedName = RssParser.cleanWhitespace(result.feedTitle).take(40).ifBlank { feed.name }
        }
        val articlesForFeed =
          if (resolvedName != feed.name) {
            result.articles.map { it.copy(source = resolvedName) }
          } else {
            result.articles
          }
        collected.addAll(articlesForFeed)
        answeredIds.add(feed.id)
      }
    }

    if (collected.isEmpty()) {
      return if (runAttemptCount < 2) Result.retry() else Result.success()
    }

    val enabledIds = enabledFeeds.mapTo(HashSet()) { it.id }
    val existing = repository.cachedArticlesFlow.first()
    val kept = existing.filter { it.sourceId in enabledIds && it.sourceId !in answeredIds }
    val merged = FeedFetcher.mergeAndSort(collected + kept)
    val now = System.currentTimeMillis()
    repository.cacheArticles(merged, now)
    dao.pruneReadArticles()

    val latest = merged.firstOrNull()
    if (latest != null && NewsNotificationHelper.hasNotificationPermission(applicationContext)) {
      val lastNotifiedId = repository.getLastNotifiedArticleId()
      if (latest.id != lastNotifiedId) {
        if (NewsNotificationHelper.notifyLatestArticle(applicationContext, latest)) {
          repository.setLastNotifiedArticleId(latest.id)
        }
      }
    }

    return Result.success()
  }

  private fun hasInternetConnection(): Boolean {
    val cm = applicationContext.getSystemService(ConnectivityManager::class.java) ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }
}
