package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.NewsArticle
import com.example.ui.components.ActiveSourceFilterChip
import com.example.ui.components.NewsArticleCard
import com.example.ui.components.OfflineStarPage
import com.example.ui.components.StarLoadingPage
import com.example.ui.theme.LocalZendexColors
import com.example.ui.viewmodel.FeedMode
import com.example.ui.viewmodel.ZendexUiState
import com.example.util.TextDirectionUtils
import com.example.util.TimeFormatters
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
  isSavedTab: Boolean,
  uiState: ZendexUiState,
  listState: LazyListState,
  onOpenArticle: (NewsArticle, List<String>) -> Unit,
  onToggleSave: (NewsArticle) -> Unit,
  onClearFilter: () -> Unit,
  onShowMore: () -> Unit,
  onRefresh: () -> Unit,
  onApplyPending: () -> Unit,
  onScrolledDownChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  bottomContentPadding: Dp = 16.dp,
) {
  val zColors = LocalZendexColors.current
  val scope = rememberCoroutineScope()

  val isScrolledDown by remember {
    derivedStateOf { listState.firstVisibleItemIndex > 2 }
  }
  LaunchedEffect(isScrolledDown) {
    if (!isSavedTab) {
      onScrolledDownChanged(isScrolledDown)
    }
  }

  val items =
    remember(isSavedTab, uiState.filteredSaved, uiState.filteredLatest) {
      if (isSavedTab) uiState.filteredSaved else uiState.filteredLatest
    }
  val limit = if (isSavedTab) uiState.savedLimit else uiState.latestLimit
  val shown = remember(items, limit) { items.take(limit) }
  val contextIds = remember(items) { items.map { it.id } }
  val feedEntries =
    remember(shown, isSavedTab) {
      if (shown.isEmpty()) {
        emptyList()
      } else {
        buildList(shown.size + 6) {
          var lastDayHeader = ""
          val headerCounts = HashMap<String, Int>()
          shown.forEachIndexed { index, article ->
            if (!isSavedTab) {
              val label = TimeFormatters.dayLabel(article.publishedAt)
              if (label != lastDayHeader) {
                lastDayHeader = label
                val count = (headerCounts[label] ?: 0) + 1
                headerCounts[label] = count
                val key = if (count == 1) "header_$label" else "header_${label}_$count"
                add(FeedEntry.DayHeader(label = label, isFirst = index == 0, key = key))
              }
            }
            add(FeedEntry.ArticleItem(article = article, isHero = !isSavedTab && index == 0))
          }
        }
      }
    }

  val content: @Composable () -> Unit = {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        state = listState,
        modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
        contentPadding =
          PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (isSavedTab) {
          item(key = "saved_header") {
            Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
              Text(
                text = "Saved",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text =
                  if (uiState.savedArticles.isNotEmpty()) {
                    "${TimeFormatters.plural(uiState.savedArticles.size, "story", "stories")} kept on this device"
                  } else {
                    "Stories you save show up here"
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = zColors.mutedText,
              )
            }
          }
        }

        if (!isSavedTab && uiState.mode == FeedMode.OFFLINE) {
          item(key = "feed_offline_page") {
            OfflineStarPage(
              isRetrying = uiState.isManualRefreshing,
              onRetry = onRefresh,
              modifier = Modifier.fillParentMaxSize(),
            )
          }
        } else {
          if (uiState.preferences.sourceFilter != "all") {
            item(key = "active_filter_chip") {
              ActiveSourceFilterChip(
                sourceName = uiState.sourceDisplayName(uiState.preferences.sourceFilter),
                count = items.size,
                onClear = onClearFilter,
                modifier = Modifier.padding(bottom = 4.dp),
              )
            }
          }

          if (!isSavedTab && uiState.articles.isEmpty()) {
            item(key = "feed_loading_page") {
              StarLoadingPage(
                modifier = Modifier.fillParentMaxSize(),
              )
            }
          } else if (items.isEmpty()) {
            item(key = "empty_state") {
              FeedEmptyState(
                isSavedTab = isSavedTab,
                hasSavedAny = uiState.savedArticles.isNotEmpty(),
                sourceName = uiState.sourceDisplayName(uiState.preferences.sourceFilter),
                onClearFilter = onClearFilter,
              )
            }
          } else {
          items(
            items = feedEntries,
            key = { entry ->
              when (entry) {
                is FeedEntry.DayHeader -> entry.key
                is FeedEntry.ArticleItem -> entry.article.id
              }
            },
            contentType = { entry ->
              when (entry) {
                is FeedEntry.DayHeader -> "day_header"
                is FeedEntry.ArticleItem ->
                  when {
                    entry.isHero -> "hero_article"
                    entry.article.imageUrl.isNotBlank() -> "thumb_article"
                    else -> "text_article"
                  }
              }
            },
          ) { entry ->
            when (entry) {
              is FeedEntry.DayHeader -> {
                Text(
                  text = entry.label.uppercase(Locale.US),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = zColors.mutedText,
                  modifier =
                    Modifier.padding(
                      start = 4.dp,
                      end = 4.dp,
                      top = if (entry.isFirst) 2.dp else 12.dp,
                      bottom = 6.dp,
                    ),
                )
              }
              is FeedEntry.ArticleItem -> {
                val article = entry.article
                val onOpen = remember(article.id, contextIds) { { onOpenArticle(article, contextIds) } }
                val onSave = remember(article.id) { { onToggleSave(article) } }
                NewsArticleCard(
                  article = article,
                  isRead = uiState.readIds.contains(article.id),
                  isSaved = uiState.savedIds.contains(article.id),
                  isHero = entry.isHero,
                  onOpen = onOpen,
                  onToggleSave = onSave,
                )
              }
            }
          }

          val remaining = items.size - shown.size
          item(key = "feed_footer", contentType = "feed_footer") {
              if (remaining > 0) {
                OutlinedButton(
                  onClick = onShowMore,
                  shape = RoundedCornerShape(16.dp),
                  border = null,
                  colors =
                    ButtonDefaults.outlinedButtonColors(
                      containerColor = MaterialTheme.colorScheme.surfaceVariant,
                      contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .padding(top = 6.dp)
                      .height(50.dp)
                      .testTag("show_more_button"),
                ) {
                  Text(
                    text = "Show ${minOf(20, remaining)} more of $remaining",
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              } else {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Text(
                    text = footerStatusText(isSavedTab, uiState),
                    style = MaterialTheme.typography.bodySmall,
                    color = zColors.mutedText,
                    textAlign = TextAlign.Center,
                  )
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    OutlinedButton(
                      onClick = { scope.launch { listState.animateScrollToItem(0) } },
                      shape = CircleShape,
                      border = null,
                      colors =
                        ButtonDefaults.outlinedButtonColors(
                          containerColor = MaterialTheme.colorScheme.surfaceVariant,
                          contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                      modifier = Modifier.height(42.dp).testTag("back_to_top_button"),
                    ) {
                      Icon(
                        painter = painterResource(R.drawable.ic_solar_alt_arrow_up_linear),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.size(6.dp))
                      Text("Back to top", style = MaterialTheme.typography.labelLarge)
                    }

                    if (!isSavedTab) {
                      OutlinedButton(
                        onClick = onRefresh,
                        enabled = !uiState.isManualRefreshing,
                        shape = CircleShape,
                        border = null,
                        colors =
                          ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                          ),
                        modifier = Modifier.height(42.dp).testTag("footer_refresh_button"),
                      ) {
                        if (uiState.isManualRefreshing) {
                          CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                          )
                        } else {
                          Icon(
                            painter = painterResource(R.drawable.ic_solar_refresh_linear),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                          )
                        }
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Refresh", style = MaterialTheme.typography.labelLarge)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      if (!isSavedTab) {
        AnimatedVisibility(
          visible = uiState.newStoriesCount > 0,
          enter = fadeIn() + slideInVertically { -it },
          exit = fadeOut() + slideOutVertically { -it },
          modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
        ) {
          Surface(
            onClick = {
              onApplyPending()
              scope.launch { listState.animateScrollToItem(0) }
            },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 6.dp,
            modifier = Modifier.height(40.dp).testTag("new_stories_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_solar_arrow_up_linear),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = TimeFormatters.plural(uiState.newStoriesCount, "new story", "new stories"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }

  if (isSavedTab) {
    Box(modifier = modifier.fillMaxSize()) { content() }
  } else {
    PullToRefreshBox(
      isRefreshing =
        uiState.isManualRefreshing && uiState.articles.isNotEmpty() && uiState.mode != FeedMode.OFFLINE,
      onRefresh = onRefresh,
      modifier = modifier.fillMaxSize(),
    ) {
      content()
    }
  }
}

@Composable
private fun FeedEmptyState(
  isSavedTab: Boolean,
  hasSavedAny: Boolean,
  sourceName: String,
  onClearFilter: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 56.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    val showSavedInitialEmpty = isSavedTab && !hasSavedAny
    Surface(
      modifier = Modifier.size(56.dp),
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.primaryContainer,
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          painter =
            painterResource(
              if (showSavedInitialEmpty) R.drawable.ic_solar_bookmark_bold
              else R.drawable.ic_solar_magnifier_bold
            ),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(4.dp))
    if (showSavedInitialEmpty) {
      Text(
        text = "No saved stories yet",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "Tap the bookmark on any story to keep it here, even offline.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    } else {
      Text(
        text = "Nothing from ${TextDirectionUtils.bidiIsolate(sourceName)} right now",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text =
          if (isSavedTab) {
            "You haven't saved anything from this source yet."
          } else {
            "Check back after the next refresh."
          },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      OutlinedButton(
        onClick = onClearFilter,
        shape = CircleShape,
        colors =
          ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.height(42.dp),
      ) {
        Text("Show all sources", fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

private sealed interface FeedEntry {
  data class DayHeader(val label: String, val isFirst: Boolean, val key: String) : FeedEntry

  data class ArticleItem(val article: NewsArticle, val isHero: Boolean) : FeedEntry
}

private fun footerStatusText(isSavedTab: Boolean, uiState: ZendexUiState): String {
  if (isSavedTab) return "That's everything you saved"
  if (uiState.isManualRefreshing) return "Updating…"
  if (uiState.mode == FeedMode.LIVE && uiState.updatedAt > 0L) {
    val ago = TimeFormatters.updatedAgo(uiState.updatedAt)
    return if (uiState.refreshFailed) {
      "Couldn't refresh just now · Updated $ago"
    } else {
      "You're all caught up · Updated $ago"
    }
  }
  return "You're all caught up"
}
