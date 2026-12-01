package com.example.ui.viewmodel

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.local.ZendexDatabase
import com.example.data.model.FeedSource
import com.example.data.model.FeedStatus
import com.example.data.model.NewsArticle
import com.example.data.model.ReaderPreferences
import com.example.data.model.ThemePreference
import com.example.data.remote.FeedFetcher
import com.example.data.remote.FetchFeedResult
import com.example.data.remote.RssParser
import com.example.data.repository.NewsRepository
import com.example.notifications.NewsNotificationHelper
import com.example.sync.NewsSyncScheduler
import com.example.util.TimeFormatters
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FeedMode {
  INIT,
  CACHED,
  LIVE,
  OFFLINE,
  WAITING,
}

enum class AddFeedFeedbackType {
  INFO,
  SUCCESS,
  ERROR,
}

@Immutable
data class AddFeedFeedback(
  val message: String,
  val type: AddFeedFeedbackType,
)

@Immutable
data class SourceFilterOption(
  val id: String,
  val name: String,
  val count: Int,
)

@Immutable
data class ZendexUiState(
  val articles: List<NewsArticle> = emptyList(),
  val savedArticles: List<NewsArticle> = emptyList(),
  val readIds: Set<String> = emptySet(),
  val feeds: List<FeedSource> = emptyList(),
  val feedStatus: Map<String, FeedStatus> = emptyMap(),
  val mode: FeedMode = FeedMode.INIT,
  val isLoading: Boolean = false,
  val isManualRefreshing: Boolean = false,
  val refreshFailed: Boolean = false,
  val updatedAt: Long = 0L,
  val cachedAt: Long = 0L,
  val pendingArticles: List<NewsArticle>? = null,
  val newStoriesCount: Int = 0,
  val latestLimit: Int = 20,
  val savedLimit: Int = 20,
  val preferences: ReaderPreferences = ReaderPreferences(),
  val searchQuery: String = "",
  val searchResults: List<NewsArticle> = emptyList(),
  val totalSearchMatches: Int = 0,
  val trendingTopics: List<String> = emptyList(),
  val activeArticle: NewsArticle? = null,
  val nextArticle: NewsArticle? = null,
  val readerContextIds: List<String> = emptyList(),
  val isReaderExpanded: Boolean = false,
  val addFeedFeedback: AddFeedFeedback =
    AddFeedFeedback(
      message = "Any RSS or Atom feed works, in any language.",
      type = AddFeedFeedbackType.INFO,
    ),
) {
  val savedIds: Set<String>
    get() = savedArticles.mapTo(HashSet()) { it.id }

  val filteredLatest: List<NewsArticle>
    get() =
      if (preferences.sourceFilter == "all") {
        articles
      } else {
        articles.filter { it.sourceId == preferences.sourceFilter }
      }

  val filteredSaved: List<NewsArticle>
    get() =
      if (preferences.sourceFilter == "all") {
        savedArticles
      } else {
        savedArticles.filter { it.sourceId == preferences.sourceFilter }
      }

  val sourceFilterOptions: List<SourceFilterOption>
    get() {
      val counts = LinkedHashMap<String, Pair<String, Int>>()
      articles.forEach { a ->
        val prev = counts[a.sourceId]
        counts[a.sourceId] = (prev?.first ?: a.source) to ((prev?.second ?: 0) + 1)
      }
      savedArticles.forEach { a ->
        if (!counts.containsKey(a.sourceId)) counts[a.sourceId] = a.source to 0
      }
      feeds.filter { it.isEnabled }.forEach { f ->
        if (!counts.containsKey(f.id)) counts[f.id] = f.name to 0
      }
      val order = feeds.map { it.id }
      val sortedIds =
        counts.keys.sortedWith { a, b ->
          val ia = order.indexOf(a)
          val ib = order.indexOf(b)
          when {
            ia != -1 || ib != -1 -> (if (ia == -1) 999 else ia) - (if (ib == -1) 999 else ib)
            else -> (counts[a]?.first ?: "").compareTo(counts[b]?.first ?: "", ignoreCase = true)
          }
        }
      val seenNames = HashSet<String>()
      return sortedIds.mapNotNull { id ->
        val (name, count) = counts[id] ?: return@mapNotNull null
        val lower = name.lowercase(Locale.US)
        if (!seenNames.add(lower) && id != preferences.sourceFilter) return@mapNotNull null
        SourceFilterOption(id = id, name = name, count = count)
      }
    }

  fun sourceDisplayName(sourceId: String): String {
    articles.firstOrNull { it.sourceId == sourceId }?.let { return it.source }
    savedArticles.firstOrNull { it.sourceId == sourceId }?.let { return it.source }
    feeds.firstOrNull { it.id == sourceId }?.let { return it.name }
    return "this source"
  }
}

private data class TransientState(
  val liveArticles: List<NewsArticle> = emptyList(),
  val mode: FeedMode = FeedMode.INIT,
  val isLoading: Boolean = false,
  val isManualRefreshing: Boolean = false,
  val refreshFailed: Boolean = false,
  val updatedAt: Long = 0L,
  val pendingArticles: List<NewsArticle>? = null,
  val newStoriesCount: Int = 0,
  val latestLimit: Int = 20,
  val savedLimit: Int = 20,
  val feedStatus: Map<String, FeedStatus> = emptyMap(),
  val searchQuery: String = "",
  val activeArticleId: String? = null,
  val readerContextIds: List<String> = emptyList(),
  val isReaderExpanded: Boolean = false,
  val addFeedFeedback: AddFeedFeedback =
    AddFeedFeedback("Any RSS or Atom feed works, in any language.", AddFeedFeedbackType.INFO),
)

class ZendexViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: NewsRepository

  init {
    val db = ZendexDatabase.getInstance(application)
    repository = NewsRepository(db.zendexDao(), PreferencesRepository(application))
  }

  private val transient = MutableStateFlow(TransientState())

  private var isFeedScrolledDown = false
  private var loadJob: Job? = null
  private var retryJob: Job? = null
  private var retryAttempt = 0
  private var loadSequence = 0

  private var cachedTrendingKey: List<NewsArticle>? = null
  private var cachedTrendingValue: List<String> = emptyList()
  private var cachedSearchKey: Triple<String, List<NewsArticle>, List<NewsArticle>>? = null
  private var cachedSearchValue: Pair<List<NewsArticle>, Int> = emptyList<NewsArticle>() to 0

  val uiState: StateFlow<ZendexUiState> =
    combine(
      repository.cachedArticlesFlow,
      repository.lastCachedAtFlow,
      repository.savedArticlesFlow,
      repository.readIdsFlow,
      repository.allFeedsFlow,
      repository.preferencesFlow,
      transient,
    ) { values ->
      @Suppress("UNCHECKED_CAST")
      val cached = values[0] as List<NewsArticle>
      val cachedAt = (values[1] as Long?) ?: 0L
      @Suppress("UNCHECKED_CAST")
      val saved = values[2] as List<NewsArticle>
      @Suppress("UNCHECKED_CAST")
      val readIds = values[3] as Set<String>
      @Suppress("UNCHECKED_CAST")
      val feeds = values[4] as List<FeedSource>
      val prefs = values[5] as ReaderPreferences
      val t = values[6] as TransientState

      val displayArticles =
        when {
          t.liveArticles.isNotEmpty() -> t.liveArticles
          cached.isNotEmpty() -> cached
          else -> emptyList()
        }

      val resolvedMode =
        when {
          t.mode != FeedMode.INIT -> t.mode
          cached.isNotEmpty() -> FeedMode.CACHED
          else -> FeedMode.INIT
        }

      val resolvedUpdatedAt = if (t.updatedAt > 0L) t.updatedAt else cachedAt

      val trending =
        if (cachedTrendingKey === displayArticles) {
          cachedTrendingValue
        } else {
          computeTrendingTopics(displayArticles).also {
            cachedTrendingKey = displayArticles
            cachedTrendingValue = it
          }
        }
      val searchKey = Triple(t.searchQuery, displayArticles, saved)
      val (results, totalMatches) =
        if (cachedSearchKey == searchKey &&
          cachedSearchKey?.second === displayArticles &&
          cachedSearchKey?.third === saved
        ) {
          cachedSearchValue
        } else {
          computeSearchResults(t.searchQuery, displayArticles, saved).also {
            cachedSearchKey = searchKey
            cachedSearchValue = it
          }
        }

      val activeArticle =
        t.activeArticleId?.let { id ->
          displayArticles.firstOrNull { it.id == id }
            ?: saved.firstOrNull { it.id == id }
            ?: t.pendingArticles?.firstOrNull { it.id == id }
        }

      val nextArticle =
        if (activeArticle != null) {
          val idx = t.readerContextIds.indexOf(activeArticle.id)
          val nextId = if (idx >= 0) t.readerContextIds.getOrNull(idx + 1) else null
          nextId?.let { id ->
            displayArticles.firstOrNull { it.id == id }
              ?: saved.firstOrNull { it.id == id }
              ?: t.pendingArticles?.firstOrNull { it.id == id }
          }
        } else {
          null
        }

      ZendexUiState(
        articles = displayArticles,
        savedArticles = saved,
        readIds = readIds,
        feeds = feeds,
        feedStatus = t.feedStatus,
        mode = resolvedMode,
        isLoading = t.isLoading,
        isManualRefreshing = t.isManualRefreshing,
        refreshFailed = t.refreshFailed,
        updatedAt = resolvedUpdatedAt,
        cachedAt = cachedAt,
        pendingArticles = t.pendingArticles,
        newStoriesCount = t.newStoriesCount,
        latestLimit = t.latestLimit,
        savedLimit = t.savedLimit,
        preferences = prefs,
        searchQuery = t.searchQuery,
        searchResults = results,
        totalSearchMatches = totalMatches,
        trendingTopics = trending,
        activeArticle = activeArticle,
        nextArticle = nextArticle,
        readerContextIds = t.readerContextIds,
        isReaderExpanded = t.isReaderExpanded,
        addFeedFeedback = t.addFeedFeedback,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = ZendexUiState(),
    )

  init {
    refreshFeeds(manual = false)
    startPeriodicRefresh()
  }

  private fun startPeriodicRefresh() {
    viewModelScope.launch {
      while (true) {
        delay(10 * 60_000L)
        if (!transient.value.isLoading) {
          refreshFeeds(manual = false)
        }
      }
    }
  }

  fun updateFeedScrolledDown(scrolledDown: Boolean) {
    isFeedScrolledDown = scrolledDown
  }

  fun refreshFeeds(manual: Boolean = true) {
    if (transient.value.isLoading && !manual) return
    loadJob?.cancel()
    val seq = ++loadSequence
    loadJob =
      viewModelScope.launch {
        val feeds = repository.allFeedsFlow.first()
        val enabledFeeds = feeds.filter { it.isEnabled }
        if (enabledFeeds.isEmpty()) {
          transient.update {
            it.copy(isLoading = false, isManualRefreshing = false, mode = FeedMode.WAITING)
          }
          return@launch
        }

        if (!hasInternetConnection()) {
          if (manual) {
            transient.update {
              it.copy(isLoading = true, isManualRefreshing = true, refreshFailed = false)
            }
            delay(300L)
          }
          val offlineStatuses =
            transient.value.feedStatus.toMutableMap().apply {
              enabledFeeds.forEach { put(it.id, FeedStatus.Error("Internet is down")) }
            }
          transient.update {
            it.copy(
              isLoading = false,
              isManualRefreshing = false,
              mode = FeedMode.OFFLINE,
              refreshFailed = manual,
              feedStatus = offlineStatuses,
            )
          }
          scheduleRetry()
          return@launch
        }

        val initialStatuses =
          transient.value.feedStatus.toMutableMap().apply {
            enabledFeeds.forEach { put(it.id, FeedStatus.Loading) }
          }
        transient.update {
          it.copy(
            isLoading = true,
            isManualRefreshing = manual,
            feedStatus = initialStatuses,
            refreshFailed = false,
          )
        }

        val results =
          coroutineScope {
            enabledFeeds
              .map { feed ->
                async {
                  val res = repository.fetchFeed(feed)
                  feed to res
                }
              }
              .awaitAll()
          }

        if (seq != loadSequence) return@launch

        val latestEnabledIds =
          repository.allFeedsFlow.first().filter { it.isEnabled }.mapTo(HashSet()) { it.id }

        val collected = mutableListOf<NewsArticle>()
        val statusMap = transient.value.feedStatus.toMutableMap()
        val answeredIds = HashSet<String>()

        results.forEach { (feed, result) ->
          if (feed.id !in latestEnabledIds) {
            statusMap.remove(feed.id)
            return@forEach
          }
          when (result) {
            is FetchFeedResult.Success -> {
              var resolvedName = feed.name
              if (feed.isCustom && result.feedTitle.isNotBlank() && feed.name == RssParser.extractHost(feed.url)) {
                viewModelScope.launch { repository.renameCustomFeed(feed.id, result.feedTitle) }
                resolvedName = RssParser.cleanWhitespace(result.feedTitle).take(40).ifBlank { feed.name }
              }
              val articlesForFeed =
                if (resolvedName != feed.name) {
                  result.articles.map { it.copy(source = resolvedName) }
                } else {
                  result.articles
                }
              collected.addAll(articlesForFeed)
              statusMap[feed.id] = FeedStatus.Success(articlesForFeed.size)
              answeredIds.add(feed.id)
            }
            is FetchFeedResult.Failure -> {
              statusMap[feed.id] = FeedStatus.Error(result.reason)
            }
          }
        }

        val currentCached = repository.cachedArticlesFlow.first()
        val existing = transient.value.liveArticles.ifEmpty { currentCached }

        if (collected.isNotEmpty()) {
          resetRetry()
          val kept =
            existing.filter { it.sourceId in latestEnabledIds && it.sourceId !in answeredIds }
          val merged = FeedFetcher.mergeAndSort(collected + kept)
          val knownIds = existing.mapTo(HashSet()) { it.id }
          val freshCount =
            if (existing.isNotEmpty()) merged.count { it.id !in knownIds } else 0

          val now = System.currentTimeMillis()
          repository.cacheArticles(merged, now)
          notifyLatestIfNeeded(merged.firstOrNull())

          if (existing.isNotEmpty() && freshCount > 0 && isFeedScrolledDown && !manual) {
            transient.update {
              it.copy(
                isLoading = false,
                isManualRefreshing = false,
                mode = FeedMode.LIVE,
                updatedAt = now,
                feedStatus = statusMap,
                pendingArticles = merged,
                newStoriesCount = freshCount,
                refreshFailed = false,
              )
            }
          } else {
            transient.update {
              it.copy(
                liveArticles = merged,
                isLoading = false,
                isManualRefreshing = false,
                mode = FeedMode.LIVE,
                updatedAt = now,
                feedStatus = statusMap,
                pendingArticles = null,
                newStoriesCount = 0,
                refreshFailed = false,
              )
            }
          }
        } else {
          transient.update {
            it.copy(
              isLoading = false,
              isManualRefreshing = false,
              mode = FeedMode.OFFLINE,
              refreshFailed = manual,
              feedStatus = statusMap,
            )
          }
          scheduleRetry()
        }
      }
  }

  private fun hasInternetConnection(): Boolean {
    val cm = getApplication<Application>().getSystemService(ConnectivityManager::class.java) ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }

  private fun scheduleRetry() {
    retryJob?.cancel()
    val delaysSec = listOf(3L, 6L, 12L, 20L)
    val delaySec = delaysSec.getOrElse(retryAttempt) { 30L }
    retryAttempt++
    retryJob =
      viewModelScope.launch {
        delay(delaySec * 1_000L)
        val mode = transient.value.mode
        if (mode == FeedMode.WAITING || mode == FeedMode.OFFLINE) {
          refreshFeeds(manual = false)
        }
      }
  }

  private fun resetRetry() {
    retryJob?.cancel()
    retryAttempt = 0
  }

  fun applyPendingArticles() {
    val pending = transient.value.pendingArticles ?: return
    transient.update {
      it.copy(
        liveArticles = pending,
        pendingArticles = null,
        newStoriesCount = 0,
        latestLimit = 20,
      )
    }
  }

  fun showMoreLatest() {
    transient.update { it.copy(latestLimit = it.latestLimit + 20) }
  }

  fun showMoreSaved() {
    transient.update { it.copy(savedLimit = it.savedLimit + 20) }
  }

  fun setSourceFilter(sourceId: String) {
    viewModelScope.launch {
      repository.setSourceFilter(sourceId)
      transient.update { it.copy(latestLimit = 20, savedLimit = 20) }
    }
  }

  fun openArticle(article: NewsArticle, contextIds: List<String>) {
    viewModelScope.launch { repository.markAsRead(article.id) }
    transient.update {
      it.copy(
        activeArticleId = article.id,
        readerContextIds = contextIds.ifEmpty { listOf(article.id) },
      )
    }
  }

  fun openArticleById(articleId: String): Boolean {
    val state = uiState.value
    val match =
      state.articles.firstOrNull { it.id == articleId }
        ?: state.savedArticles.firstOrNull { it.id == articleId }
        ?: state.pendingArticles?.firstOrNull { it.id == articleId }
        ?: return false
    val contextIds =
      if (state.articles.any { it.id == articleId }) {
        state.articles.map { it.id }
      } else {
        listOf(articleId)
      }
    openArticle(match, contextIds)
    return true
  }

  suspend fun wasNotificationPermissionRequested(): Boolean =
    repository.wasNotificationPermissionRequested()

  fun markNotificationPermissionRequested() {
    viewModelScope.launch { repository.markNotificationPermissionRequested() }
  }

  fun onNotificationPermissionGranted() {
    val app = getApplication<Application>()
    NewsNotificationHelper.ensureChannel(app)
    NewsSyncScheduler.scheduleSystemSync(app)
    viewModelScope.launch {
      val latest =
        uiState.value.articles.firstOrNull()
          ?: repository.cachedArticlesFlow.first().firstOrNull()
      notifyLatestIfNeeded(latest)
    }
  }

  private suspend fun notifyLatestIfNeeded(latest: NewsArticle?) {
    if (latest == null) return
    val app = getApplication<Application>()
    if (!NewsNotificationHelper.hasNotificationPermission(app)) return
    val lastNotifiedId = repository.getLastNotifiedArticleId()
    if (latest.id != lastNotifiedId) {
      if (NewsNotificationHelper.notifyLatestArticle(app, latest)) {
        repository.setLastNotifiedArticleId(latest.id)
      }
    }
  }

  fun openNextArticle() {
    val next = uiState.value.nextArticle ?: return
    viewModelScope.launch { repository.markAsRead(next.id) }
    transient.update { it.copy(activeArticleId = next.id) }
  }

  fun closeArticle() {
    transient.update { it.copy(activeArticleId = null, isReaderExpanded = false) }
  }

  fun setReaderExpanded(expanded: Boolean) {
    transient.update { it.copy(isReaderExpanded = expanded) }
  }

  fun toggleSave(article: NewsArticle) {
    val isCurrentlySaved = uiState.value.savedIds.contains(article.id)
    viewModelScope.launch {
      if (isCurrentlySaved) {
        repository.unsaveArticle(article.id)
      } else {
        repository.saveArticle(article)
      }
    }
  }

  fun setSearchQueryForTag(tagQuery: String) {
    viewModelScope.launch { repository.addRecentSearch(tagQuery) }
    transient.update { it.copy(searchQuery = tagQuery) }
  }

  fun updateSearchQuery(query: String) {
    transient.update { it.copy(searchQuery = query) }
  }

  fun submitSearchQuery(query: String) {
    viewModelScope.launch { repository.addRecentSearch(query) }
    transient.update { it.copy(searchQuery = query) }
  }

  fun selectSearchChip(query: String) {
    viewModelScope.launch { repository.addRecentSearch(query) }
    transient.update { it.copy(searchQuery = query) }
  }

  fun clearRecentSearches() {
    viewModelScope.launch { repository.clearRecentSearches() }
  }

  fun setTheme(theme: ThemePreference) {
    viewModelScope.launch { repository.setTheme(theme) }
  }

  fun setReaderMode(enabled: Boolean) {
    viewModelScope.launch { repository.setReaderMode(enabled) }
  }

  fun stepTextSize(delta: Int) {
    val current = uiState.value.preferences.textSizeStep
    val next = (current + delta).coerceIn(0, 3)
    viewModelScope.launch { repository.setTextSizeStep(next) }
  }

  fun toggleFeedEnabled(feed: FeedSource, enabled: Boolean) {
    val allFeeds = uiState.value.feeds
    val enabledCount = allFeeds.count { it.isEnabled }
    if (!enabled && enabledCount <= 1) {
      return
    }
    viewModelScope.launch {
      repository.setFeedEnabled(feed.id, enabled)
      if (enabled) {
        loadSingleFeed(feed)
      } else {
        transient.update { state ->
          val updatedLive = state.liveArticles.filterNot { it.sourceId == feed.id }
          val updatedPending = state.pendingArticles?.filterNot { it.sourceId == feed.id }
          val updatedStatuses = state.feedStatus.toMutableMap().apply { remove(feed.id) }
          state.copy(
            liveArticles = updatedLive,
            pendingArticles = updatedPending,
            feedStatus = updatedStatuses,
          )
        }
        if (uiState.value.preferences.sourceFilter == feed.id) {
          repository.setSourceFilter("all")
        }
      }
    }
  }

  private suspend fun loadSingleFeed(feed: FeedSource): Int {
    transient.update {
      it.copy(feedStatus = it.feedStatus + (feed.id to FeedStatus.Loading))
    }
    return when (val result = repository.fetchFeed(feed)) {
      is FetchFeedResult.Success -> {
        val currentFeeds = repository.allFeedsFlow.first()
        val stillActive = currentFeeds.any { it.id == feed.id && it.isEnabled }
        if (!stillActive) {
          transient.update { it.copy(feedStatus = it.feedStatus - feed.id) }
          return 0
        }
        var resolvedName = feed.name
        if (feed.isCustom && result.feedTitle.isNotBlank() && feed.name == RssParser.extractHost(feed.url)) {
          repository.renameCustomFeed(feed.id, result.feedTitle)
          resolvedName = RssParser.cleanWhitespace(result.feedTitle).take(40).ifBlank { feed.name }
        }
        val renamedArticles = result.articles.map { it.copy(source = resolvedName) }
        val existing = transient.value.liveArticles.ifEmpty { repository.cachedArticlesFlow.first() }
        val enabledIds = currentFeeds.filter { it.isEnabled }.mapTo(HashSet()) { it.id }
        val merged =
          FeedFetcher.mergeAndSort(
            existing.filter { it.sourceId in enabledIds && it.sourceId != feed.id } + renamedArticles
          )
        val now = System.currentTimeMillis()
        repository.cacheArticles(merged, now)
        resetRetry()
        transient.update {
          it.copy(
            liveArticles = merged,
            mode = FeedMode.LIVE,
            updatedAt = now,
            feedStatus = it.feedStatus + (feed.id to FeedStatus.Success(renamedArticles.size)),
          )
        }
        renamedArticles.size
      }
      is FetchFeedResult.Failure -> {
        val stillActive = repository.allFeedsFlow.first().any { it.id == feed.id && it.isEnabled }
        transient.update {
          if (stillActive) {
            it.copy(feedStatus = it.feedStatus + (feed.id to FeedStatus.Error(result.reason)))
          } else {
            it.copy(feedStatus = it.feedStatus - feed.id)
          }
        }
        0
      }
    }
  }

  fun addCustomFeed(rawInput: String) {
    var trimmed = rawInput.trim()
    if (trimmed.isNotEmpty() && !Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(trimmed)) {
      trimmed = "https://$trimmed"
    }
    val validUrl = RssParser.safeUrl(trimmed)
    if (validUrl.isEmpty()) {
      transient.update {
        it.copy(
          addFeedFeedback =
            AddFeedFeedback(
              "Enter a full web address, like https://example.com/feed",
              AddFeedFeedbackType.ERROR,
            )
        )
      }
      return
    }
    val existing = uiState.value.feeds.firstOrNull { it.url.equals(validUrl, ignoreCase = true) }
    if (existing != null) {
      transient.update {
        it.copy(
          addFeedFeedback =
            AddFeedFeedback(
              "${existing.name} is already in your sources.",
              AddFeedFeedbackType.ERROR,
            )
        )
      }
      return
    }

    viewModelScope.launch {
      val added = repository.addCustomFeed(validUrl)
      transient.update {
        it.copy(
          addFeedFeedback =
            AddFeedFeedback(
              "Added to Sources. Loading its stories…",
              AddFeedFeedbackType.SUCCESS,
            )
        )
      }
      val count = loadSingleFeed(added)
      val currentFeed = repository.allFeedsFlow.first().firstOrNull { it.id == added.id } ?: added
      val status = transient.value.feedStatus[added.id]
      val feedback =
        if (count > 0) {
          AddFeedFeedback(
            "Added ${currentFeed.name} · ${TimeFormatters.plural(count, "story", "stories")}.",
            AddFeedFeedbackType.SUCCESS,
          )
        } else {
          val reason = (status as? FeedStatus.Error)?.reason ?: "unreachable"
          AddFeedFeedback(
            "Added ${currentFeed.name}, but its stories couldn't load yet ($reason). It stays in Sources and the app keeps trying.",
            AddFeedFeedbackType.ERROR,
          )
        }
      transient.update { it.copy(addFeedFeedback = feedback) }
    }
  }

  fun resetFeedFeedback() {
    transient.update {
      it.copy(
        addFeedFeedback =
          AddFeedFeedback("Any RSS or Atom feed works, in any language.", AddFeedFeedbackType.INFO)
      )
    }
  }

  fun removeCustomFeed(feed: FeedSource) {
    viewModelScope.launch {
      repository.removeCustomFeed(feed.id)
      transient.update { state ->
        val updatedLive = state.liveArticles.filterNot { it.sourceId == feed.id }
        val updatedStatuses = state.feedStatus.toMutableMap().apply { remove(feed.id) }
        state.copy(liveArticles = updatedLive, feedStatus = updatedStatuses)
      }
      if (uiState.value.preferences.sourceFilter == feed.id) {
        repository.setSourceFilter("all")
      }
    }
  }

  private fun computeTrendingTopics(articles: List<NewsArticle>): List<String> {
    val counts = LinkedHashMap<String, Int>()
    articles.forEach { article ->
      article.tags.forEach { tag ->
        if (!tag.contains('.')) {
          counts[tag] = (counts[tag] ?: 0) + 1
        }
      }
    }
    return counts.entries
      .filter { it.value > 1 }
      .sortedByDescending { it.value }
      .take(10)
      .map { it.key }
  }

  private fun computeSearchResults(
    rawQuery: String,
    articles: List<NewsArticle>,
    saved: List<NewsArticle>,
  ): Pair<List<NewsArticle>, Int> {
    val query = RssParser.cleanWhitespace(rawQuery)
    if (query.isEmpty()) return emptyList<NewsArticle>() to 0
    val pool = FeedFetcher.mergeAndSort(articles + saved)
    val scored =
      pool.mapNotNull { item ->
        val matchesTitle = item.title.contains(query, ignoreCase = true)
        val matchesAny =
          matchesTitle ||
            item.excerpt.contains(query, ignoreCase = true) ||
            item.source.contains(query, ignoreCase = true) ||
            item.tags.any { it.contains(query, ignoreCase = true) }
        if (!matchesAny) return@mapNotNull null
        val rank = if (matchesTitle) 0 else 1
        rank to item
      }
        .sortedWith(compareBy<Pair<Int, NewsArticle>> { it.first }.thenByDescending { it.second.publishedAt })

    return scored.take(60).map { it.second } to scored.size
  }
}
