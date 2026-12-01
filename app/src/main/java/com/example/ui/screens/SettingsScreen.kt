package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FeedSource
import com.example.data.model.FeedStatus
import com.example.data.model.NewsArticle
import com.example.data.remote.RssParser
import com.example.ui.components.NewsArticleCard
import com.example.ui.components.liquidglass.LiquidToggle
import com.example.ui.theme.LocalZendexColors
import com.example.ui.viewmodel.AddFeedFeedbackType
import com.example.ui.viewmodel.ZendexUiState
import com.example.util.TextDirectionUtils
import com.example.util.TimeFormatters
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
  uiState: ZendexUiState,
  onOpenArticle: (NewsArticle, List<String>) -> Unit,
  onToggleSave: (NewsArticle) -> Unit,
  onShowMoreSaved: () -> Unit,
  onSelectFilter: (String) -> Unit,
  onToggleFeed: (FeedSource, Boolean) -> Unit,
  onAddFeed: (String) -> Unit,
  onRemoveFeed: (FeedSource) -> Unit,
  modifier: Modifier = Modifier,
  bottomContentPadding: Dp = 16.dp,
  isFilterMenuOpen: Boolean = false,
  onOpenFilterMenu: (Rect?) -> Unit = {},
) {
  val zColors = LocalZendexColors.current
  val keyboard = LocalSoftwareKeyboardController.current
  val settingsCacheWindow = remember { LazyLayoutCacheWindow(ahead = 800.dp, behind = 600.dp) }
  val listState = rememberLazyListState(cacheWindow = settingsCacheWindow)
  var feedUrlInput by remember { mutableStateOf("") }
  var armedRemoveFeedId by remember { mutableStateOf<String?>(null) }
  var showAllSavedInline by remember { mutableStateOf(false) }

  LaunchedEffect(armedRemoveFeedId) {
    if (armedRemoveFeedId != null) {
      delay(3000)
      armedRemoveFeedId = null
    }
  }

  val savedItems = uiState.filteredSaved
  val savedContextIds = remember(savedItems) { savedItems.map { it.id } }
  val visibleSavedItems =
    remember(savedItems, showAllSavedInline, uiState.savedLimit) {
      if (showAllSavedInline) {
        savedItems.take(uiState.savedLimit)
      } else {
        savedItems.take(2)
      }
    }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      state = listState,
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding =
        PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomContentPadding),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Saved stories section inside Profile
      item(key = "saved_section_header", contentType = "saved_header") {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "SAVED STORIES",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = zColors.mutedText,
          )
          Text(
            text =
              if (uiState.savedArticles.isNotEmpty()) {
                "${TimeFormatters.plural(uiState.savedArticles.size, "story", "stories")} kept on this device"
              } else {
                "Offline reading"
              },
            style = MaterialTheme.typography.bodySmall,
            color = zColors.mutedText,
          )
        }
      }

      if (savedItems.isEmpty()) {
        item(key = "saved_empty_card", contentType = "saved_empty") {
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("settings_saved_empty"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = null,
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    painter = painterResource(R.drawable.ic_solar_bookmark_bold),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
              if (uiState.savedArticles.isEmpty()) {
                Text(
                  text = "No saved stories yet",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = "Tap the bookmark on any story to keep it here, even offline.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              } else {
                val sourceName = uiState.sourceDisplayName(uiState.preferences.sourceFilter)
                Text(
                  text = "Nothing saved from $sourceName yet",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                )
                TextButton(onClick = { onSelectFilter("all") }) {
                  Text("Show all sources", fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      } else {
        items(
          items = visibleSavedItems,
          key = { item -> "saved_${item.id}" },
          contentType = { "saved_card" },
        ) { article ->
          val onOpen = remember(article.id, savedContextIds) { { onOpenArticle(article, savedContextIds) } }
          val onSave = remember(article.id) { { onToggleSave(article) } }
          NewsArticleCard(
            article = article,
            isRead = uiState.readIds.contains(article.id),
            isSaved = true,
            isHero = false,
            onOpen = onOpen,
            onToggleSave = onSave,
          )
        }

        if (savedItems.size > 2) {
          item(key = "saved_expand_controls", contentType = "saved_controls") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (!showAllSavedInline) {
                OutlinedButton(
                  onClick = { showAllSavedInline = true },
                  shape = RoundedCornerShape(16.dp),
                  border = null,
                  colors =
                    ButtonDefaults.outlinedButtonColors(
                      containerColor = MaterialTheme.colorScheme.surfaceVariant,
                      contentColor = MaterialTheme.colorScheme.primary,
                    ),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("settings_show_all_saved"),
                ) {
                  Text(
                    text = "Show all ${savedItems.size} saved stories",
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              } else {
                val remainingSaved = savedItems.size - visibleSavedItems.size
                if (remainingSaved > 0) {
                  OutlinedButton(
                    onClick = onShowMoreSaved,
                    shape = RoundedCornerShape(16.dp),
                    border = null,
                    colors =
                      ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.primary,
                      ),
                    modifier = Modifier.weight(1f).height(48.dp),
                  ) {
                    Text(
                      text = "Show ${minOf(20, remainingSaved)} more",
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
                OutlinedButton(
                  onClick = { showAllSavedInline = false },
                  shape = CircleShape,
                  border = null,
                  colors =
                    ButtonDefaults.outlinedButtonColors(
                      containerColor = MaterialTheme.colorScheme.surfaceVariant,
                      contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                  modifier = Modifier.height(48.dp).testTag("settings_collapse_saved"),
                ) {
                  Text("Show less", fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      }

      // Show stories from
      item(key = "filter_section", contentType = "filter_section") {
        Column(
          modifier = Modifier.padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SectionLabel("SHOW STORIES FROM")
          val activeFilter = uiState.preferences.sourceFilter
          val selectedLabel =
            if (activeFilter == "all") {
              val n = uiState.articles.size
              if (n > 0) "All sources ($n)" else "All sources"
            } else {
              val opt = uiState.sourceFilterOptions.firstOrNull { it.id == activeFilter }
              if (opt != null && opt.count > 0) {
                "${TextDirectionUtils.bidiIsolate(opt.name)} (${opt.count})"
              } else {
                TextDirectionUtils.bidiIsolate(uiState.sourceDisplayName(activeFilter))
              }
            }

          SimpleFilterSelectorCard(
            selectedLabel = selectedLabel,
            isActiveFilter = activeFilter != "all",
            isExpanded = isFilterMenuOpen,
            mutedTextColor = zColors.mutedText,
            onClick = { bounds -> onOpenFilterMenu(bounds) },
            modifier = Modifier.testTag("source_filter_dropdown"),
          )

          Text(
            text =
              if (activeFilter == "all") {
                "Home and Saved show every source."
              } else {
                "Home and Saved show only ${TextDirectionUtils.bidiIsolate(uiState.sourceDisplayName(activeFilter))}."
              },
            style = MaterialTheme.typography.bodySmall,
            color = zColors.mutedText,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
        }
      }

      // Sources
      item(key = "sources_section", contentType = "sources_section") {
        val enabledCount = uiState.feeds.count { it.isEnabled }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionLabel("SOURCES")
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = null,
          ) {
            val sourcesCardBackdrop = rememberLayerBackdrop()
            Box(modifier = Modifier.fillMaxWidth()) {
              Box(
                modifier =
                  Modifier
                    .matchParentSize()
                    .layerBackdrop(sourcesCardBackdrop)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
              )
              Column {
                uiState.feeds.forEachIndexed { idx, feed ->
                  if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = zColors.cardBorder)
                  FeedSourceRow(
                    feed = feed,
                    status = uiState.feedStatus[feed.id],
                    isGlobalLoading = uiState.isLoading,
                    isLastEnabled = feed.isEnabled && enabledCount <= 1,
                    isRemoveArmed = armedRemoveFeedId == feed.id,
                    backdrop = sourcesCardBackdrop,
                    onToggle = { enabled -> onToggleFeed(feed, enabled) },
                    onRemoveClick = {
                      if (armedRemoveFeedId == feed.id) {
                        armedRemoveFeedId = null
                        onRemoveFeed(feed)
                      } else {
                        armedRemoveFeedId = feed.id
                      }
                    },
                  )
                }
              }
            }
          }
        }
      }

      // Add an RSS feed
      item(key = "add_feed_section", contentType = "add_feed_section") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionLabel("ADD AN RSS FEED")
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = feedUrlInput,
              onValueChange = { feedUrlInput = it },
              placeholder = { Text("https://example.com/feed") },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = Color.Transparent,
                ),
              keyboardOptions =
                KeyboardOptions(
                  keyboardType = KeyboardType.Uri,
                  imeAction = ImeAction.Done,
                ),
              keyboardActions =
                KeyboardActions(
                  onDone = {
                    onAddFeed(feedUrlInput)
                    val normalized =
                      if (feedUrlInput.trim().startsWith("http", true)) feedUrlInput.trim()
                      else "https://${feedUrlInput.trim()}"
                    if (RssParser.safeUrl(normalized).isNotEmpty()) {
                      feedUrlInput = ""
                    }
                    keyboard?.hide()
                  }
                ),
              modifier = Modifier.weight(1f).testTag("add_feed_url_input"),
            )
            Button(
              onClick = {
                onAddFeed(feedUrlInput)
                if (
                  RssParser.safeUrl(
                    if (feedUrlInput.trim().startsWith("http", true)) feedUrlInput.trim()
                    else "https://${feedUrlInput.trim()}"
                  ).isNotEmpty()
                ) {
                  feedUrlInput = ""
                }
                keyboard?.hide()
              },
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.height(54.dp).testTag("add_feed_submit_button"),
            ) {
              Text("Add", fontWeight = FontWeight.Bold)
            }
          }

          val feedbackColor =
            when (uiState.addFeedFeedback.type) {
              AddFeedFeedbackType.INFO -> zColors.mutedText
              AddFeedFeedbackType.SUCCESS -> zColors.success
              AddFeedFeedbackType.ERROR -> MaterialTheme.colorScheme.error
            }
          Text(
            text = uiState.addFeedFeedback.message,
            style = MaterialTheme.typography.bodySmall,
            color = feedbackColor,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
        }
      }

      item(key = "settings_footer", contentType = "settings_footer") {
        Text(
          text =
            "Stories come from each publisher's public RSS feed. Tap Read full story to open the article on the publisher's site. Saved stories and settings stay on this device.",
          style = MaterialTheme.typography.bodySmall,
          color = zColors.mutedText,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
      }
    }
  }
}

@Composable
private fun SimpleFilterSelectorCard(
  selectedLabel: String,
  isActiveFilter: Boolean,
  isExpanded: Boolean,
  mutedTextColor: Color,
  onClick: (Rect?) -> Unit,
  modifier: Modifier = Modifier,
) {
  var boundsInRoot by remember { mutableStateOf<Rect?>(null) }
  val shape = RoundedCornerShape(18.dp)
  val containerColor =
    if (isActiveFilter) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceVariant
    }
  val contentColor =
    if (isActiveFilter) {
      MaterialTheme.colorScheme.primary
    } else {
      MaterialTheme.colorScheme.onSurface
    }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .onGloballyPositioned { coords -> boundsInRoot = coords.boundsInRoot() }
        .clip(shape)
        .clickable(role = Role.DropdownList) { onClick(boundsInRoot) },
    shape = shape,
    color = containerColor,
    border = null,
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .heightIn(min = 54.dp)
          .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = selectedLabel,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = if (isActiveFilter) FontWeight.SemiBold else FontWeight.Medium,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Icon(
        painter = painterResource(R.drawable.ic_solar_alt_arrow_up_linear),
        contentDescription = if (isExpanded) "Collapse source list" else "Expand source list",
        tint = if (isActiveFilter) MaterialTheme.colorScheme.primary else mutedTextColor,
        modifier =
          Modifier
            .size(18.dp)
            .graphicsLayer { rotationZ = if (isExpanded) 0f else 180f },
      )
    }
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelMedium,
    fontWeight = FontWeight.Bold,
    color = LocalZendexColors.current.mutedText,
    modifier = Modifier.padding(horizontal = 4.dp),
  )
}

@Composable
private fun FeedSourceRow(
  feed: FeedSource,
  status: FeedStatus?,
  isGlobalLoading: Boolean,
  isLastEnabled: Boolean,
  isRemoveArmed: Boolean,
  backdrop: Backdrop,
  onToggle: (Boolean) -> Unit,
  onRemoveClick: () -> Unit,
) {
  val zColors = LocalZendexColors.current
  val host = RssParser.extractHost(feed.url)

  val (subtitleText, subtitleColor) =
    when {
      !feed.isEnabled ->
        (if (feed.isCustom) "Off · added by you" else "Off") to zColors.mutedText
      status is FeedStatus.Success ->
        "${TimeFormatters.plural(status.count, "story", "stories")} · $host" to zColors.success
      status is FeedStatus.Error ->
        "Couldn't load · ${status.reason} · will keep trying" to MaterialTheme.colorScheme.error
      status is FeedStatus.Loading || isGlobalLoading ->
        "Loading…" to zColors.mutedText
      else ->
        ((if (feed.isCustom) "Added by you · " else "") + host) to zColors.mutedText
    }

  val monogram =
    TextDirectionUtils.firstDisplaySymbol(
      feed.name.replace(Regex("^the\\s+", RegexOption.IGNORE_CASE), "")
    )

  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      modifier = Modifier.size(36.dp),
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = monogram,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = feed.name,
        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitleText,
        style = MaterialTheme.typography.bodySmall,
        color = subtitleColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (feed.isCustom) {
      TextButton(onClick = onRemoveClick) {
        Text(
          text = if (isRemoveArmed) "Tap to confirm" else "Remove",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.error,
        )
      }
    }

    LiquidToggle(
      selected = { feed.isEnabled },
      onSelect = onToggle,
      backdrop = backdrop,
      isLightTheme = !zColors.isDark,
      accentColor = MaterialTheme.colorScheme.primary,
      enabled = !isLastEnabled,
      modifier = Modifier.testTag("feed_switch_${feed.id}"),
    )
  }
}
