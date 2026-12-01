package com.example.data.repository

import com.example.data.local.CustomFeedEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.ReadArticleEntity
import com.example.data.local.ZendexDao
import com.example.data.local.toCachedEntity
import com.example.data.local.toDomain
import com.example.data.local.toSavedEntity
import com.example.data.model.BuiltinFeeds
import com.example.data.model.FeedSource
import com.example.data.model.NewsArticle
import com.example.data.model.ReaderPreferences
import com.example.data.model.ThemePreference
import com.example.data.remote.FeedFetcher
import com.example.data.remote.FetchFeedResult
import com.example.data.remote.RssParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class NewsRepository(
  private val dao: ZendexDao,
  private val prefsRepo: PreferencesRepository,
  private val fetcher: FeedFetcher = FeedFetcher(),
) {
  val preferencesFlow: Flow<ReaderPreferences> = prefsRepo.preferencesFlow

  val cachedArticlesFlow: Flow<List<NewsArticle>> =
    dao.observeCachedArticles().map { list -> list.map { it.toDomain() } }

  val lastCachedAtFlow: Flow<Long?> = dao.observeLastCachedAt()

  val savedArticlesFlow: Flow<List<NewsArticle>> =
    dao.observeSavedArticles().map { list -> list.map { it.toDomain() } }

  val readIdsFlow: Flow<Set<String>> =
    dao.observeReadIds().map { it.toSet() }

  val allFeedsFlow: Flow<List<FeedSource>> =
    combine(dao.observeCustomFeeds(), prefsRepo.preferencesFlow) { customEntities, prefs ->
      val builtins =
        BuiltinFeeds.defaults.map { feed ->
          val enabled = prefs.feedEnabledOverrides[feed.id] ?: feed.isEnabled
          feed.copy(isEnabled = enabled)
        }
      val customs =
        customEntities.map { entity ->
          val enabled = prefs.feedEnabledOverrides[entity.id] ?: true
          FeedSource(
            id = entity.id,
            name = entity.name,
            url = entity.url,
            isEnabled = enabled,
            isCustom = true,
          )
        }
      builtins + customs
    }

  suspend fun fetchFeed(feed: FeedSource): FetchFeedResult = fetcher.fetchFeed(feed)

  suspend fun cacheArticles(articles: List<NewsArticle>, timestamp: Long) {
    val limited = articles.take(100).map { it.toCachedEntity(timestamp) }
    dao.replaceCachedArticles(limited)
  }

  suspend fun markAsRead(articleId: String) {
    dao.markRead(ReadArticleEntity(id = articleId, readAt = System.currentTimeMillis()))
    dao.pruneReadArticles()
  }

  suspend fun saveArticle(article: NewsArticle) {
    dao.insertSavedArticle(article.toSavedEntity(System.currentTimeMillis()))
  }

  suspend fun unsaveArticle(articleId: String) {
    dao.deleteSavedArticle(articleId)
  }

  suspend fun addCustomFeed(url: String): FeedSource {
    val hostName = RssParser.extractHost(url).ifBlank { "My feed" }
    val id = "c-${RssParser.djb2Hash(url)}"
    val entity =
      CustomFeedEntity(
        id = id,
        name = hostName,
        url = url,
        createdAt = System.currentTimeMillis(),
      )
    dao.insertCustomFeed(entity)
    prefsRepo.setFeedEnabled(id, true)
    return FeedSource(
      id = id,
      name = hostName,
      url = url,
      isEnabled = true,
      isCustom = true,
    )
  }

  suspend fun renameCustomFeed(feedId: String, title: String) {
    val cleaned = RssParser.cleanWhitespace(title).take(40)
    if (cleaned.isNotBlank()) {
      dao.renameCustomFeed(feedId, cleaned)
    }
  }

  suspend fun removeCustomFeed(feedId: String) {
    dao.deleteCustomFeed(feedId)
    dao.deleteCachedBySource(feedId)
    prefsRepo.removeFeedOverride(feedId)
  }

  suspend fun setFeedEnabled(feedId: String, enabled: Boolean) {
    prefsRepo.setFeedEnabled(feedId, enabled)
    if (!enabled) {
      dao.deleteCachedBySource(feedId)
    }
  }

  suspend fun setTheme(theme: ThemePreference) = prefsRepo.setTheme(theme)

  suspend fun setReaderMode(enabled: Boolean) = prefsRepo.setReaderMode(enabled)

  suspend fun setTextSizeStep(step: Int) = prefsRepo.setTextSizeStep(step)

  suspend fun setSourceFilter(sourceId: String) = prefsRepo.setSourceFilter(sourceId)

  suspend fun addRecentSearch(query: String) = prefsRepo.addRecentSearch(query)

  suspend fun clearRecentSearches() = prefsRepo.clearRecentSearches()

  suspend fun getLastNotifiedArticleId(): String? = prefsRepo.getLastNotifiedArticleId()

  suspend fun setLastNotifiedArticleId(articleId: String) =
    prefsRepo.setLastNotifiedArticleId(articleId)

  suspend fun wasNotificationPermissionRequested(): Boolean =
    prefsRepo.wasNotificationPermissionRequested()

  suspend fun markNotificationPermissionRequested() =
    prefsRepo.markNotificationPermissionRequested()
}
