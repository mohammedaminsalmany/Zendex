package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.NewsArticle
import com.example.ui.theme.LocalZendexColors
import com.example.util.TextDirectionUtils
import com.example.util.TimeFormatters
import java.util.Locale

private val SearchCardShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
  query: String,
  recentSearches: List<String>,
  trendingTopics: List<String>,
  results: List<NewsArticle>,
  totalMatches: Int,
  onQueryChange: (String) -> Unit,
  onSubmitSearch: (String) -> Unit,
  onSelectChip: (String) -> Unit,
  onClearRecent: () -> Unit,
  onOpenArticle: (NewsArticle, List<String>) -> Unit,
  modifier: Modifier = Modifier,
  bottomContentPadding: Dp = 16.dp,
) {
  val keyboard = LocalSoftwareKeyboardController.current
  val zColors = LocalZendexColors.current
  val searchCacheWindow = remember { LazyLayoutCacheWindow(ahead = 800.dp, behind = 600.dp) }
  val listState = rememberLazyListState(cacheWindow = searchCacheWindow)

  Column(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Search Input Field
    Column(
      modifier =
        Modifier
          .widthIn(max = 680.dp)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {

      Surface(
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Row(
          modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_solar_magnifier_linear),
            contentDescription = null,
            tint = zColors.mutedText,
            modifier = Modifier.size(20.dp),
          )
          Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
          ) {
            if (query.isEmpty()) {
              Text(
                text = "Search news, sources, topics",
                style = MaterialTheme.typography.bodyLarge,
                color = zColors.mutedText,
              )
            }
            BasicTextField(
              value = query,
              onValueChange = onQueryChange,
              singleLine = true,
              textStyle =
                MaterialTheme.typography.bodyLarge.copy(
                  color = MaterialTheme.colorScheme.onBackground,
                  textDirection = TextDirection.Content,
                ),
              cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions =
                KeyboardActions(
                  onSearch = {
                    onSubmitSearch(query)
                    keyboard?.hide()
                  }
                ),
              modifier = Modifier.fillMaxWidth().testTag("search_input_field"),
            )
          }
          if (query.isNotEmpty()) {
            IconButton(
              onClick = { onQueryChange("") },
              modifier = Modifier.size(40.dp).testTag("search_clear_button"),
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_solar_close_circle_linear),
                contentDescription = "Clear search",
                tint = zColors.mutedText,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }

    val trimmed = query.trim()
    val resultIds = remember(results) { results.map { it.id } }
    LazyColumn(
      state = listState,
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding =
        PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (trimmed.isEmpty()) {
        if (recentSearches.isNotEmpty()) {
          item(key = "recent_header", contentType = "recent_header") {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "RECENT",
                style = MaterialTheme.typography.labelSmall,
                color = zColors.mutedText,
              )
              TextButton(onClick = onClearRecent) {
                Text("Clear", color = MaterialTheme.colorScheme.primary)
              }
            }
          }
          item(key = "recent_chips", contentType = "recent_chips") {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              recentSearches.forEach { recent ->
                SearchSuggestionChip(
                  label = recent,
                  iconRes = R.drawable.ic_solar_clock_circle_linear,
                  onClick = { onSelectChip(recent) },
                )
              }
            }
            Spacer(modifier = Modifier.height(14.dp))
          }
        }

        if (trendingTopics.isNotEmpty()) {
          item(key = "trending_header", contentType = "trending_header") {
            Text(
              text = "TRENDING TOPICS",
              style = MaterialTheme.typography.labelSmall,
              color = zColors.mutedText,
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
          }
          item(key = "trending_chips", contentType = "trending_chips") {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              trendingTopics.forEach { topic ->
                SearchSuggestionChip(
                  label = topic,
                  iconRes = R.drawable.ic_solar_hashtag_linear,
                  onClick = { onSelectChip(topic) },
                )
              }
            }
          }
        }

        if (recentSearches.isEmpty() && trendingTopics.isEmpty()) {
          item(key = "search_empty_prompt", contentType = "search_empty") {
            SearchEmptyPrompt(
              title = "Search every story",
              subtitle = "Look up a company, product, topic or source.",
            )
          }
        }
      } else if (results.isEmpty()) {
        item(key = "search_no_matches", contentType = "search_empty") {
          SearchEmptyPrompt(
            title = "No stories match “$trimmed”",
            subtitle = "Try a shorter word, a company name, or another spelling.",
          )
        }
      } else {
        item(key = "results_count", contentType = "results_count") {
          Text(
            text = TimeFormatters.plural(totalMatches, "STORY", "STORIES"),
            style = MaterialTheme.typography.labelSmall,
            color = zColors.mutedText,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
          )
        }
        items(
          items = results,
          key = { it.id },
          contentType = { "search_result" },
        ) { article ->
          val accentColor = MaterialTheme.colorScheme.primary
          val isTitleRtl = remember(article.id) { TextDirectionUtils.isRtlText(article.title) }
          val titleComplex = remember(article.id) { TextDirectionUtils.hasComplexScript(article.title) }
          val sourceComplex = remember(article.source) { TextDirectionUtils.hasComplexScript(article.source) }
          val metaText =
            remember(article.id, article.source, article.publishedAt, sourceComplex) {
              val displaySource =
                if (sourceComplex) article.source else article.source.uppercase(Locale.ROOT)
              "${TextDirectionUtils.bidiIsolate(displaySource)} · ${TimeFormatters.relativeTime(article.publishedAt)}"
            }
          val highlightedTitle =
            remember(article.id, article.title, trimmed, accentColor) {
              highlightQuery(article.title, trimmed, accentColor)
            }
          val onResultClick =
            remember(article.id, trimmed, resultIds) {
              {
                onSubmitSearch(trimmed)
                onOpenArticle(article, resultIds)
              }
            }
          Surface(
            onClick = onResultClick,
            modifier = Modifier.fillMaxWidth().testTag("search_result_${article.id}"),
            shape = SearchCardShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = null,
          ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
              Text(
                text = metaText,
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    letterSpacing =
                      if (sourceComplex) 0.sp else MaterialTheme.typography.labelSmall.letterSpacing,
                    textDirection = if (isTitleRtl) TextDirection.Rtl else TextDirection.Ltr,
                    textAlign = if (isTitleRtl) TextAlign.Right else TextAlign.Left,
                  ),
                color = zColors.mutedText,
                modifier = Modifier.fillMaxWidth(),
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = highlightedTitle,
                style =
                  MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.5.sp,
                    lineHeight = if (titleComplex) 24.sp else 21.sp,
                    letterSpacing =
                      if (titleComplex) 0.sp else MaterialTheme.typography.titleSmall.letterSpacing,
                    textDirection = TextDirectionUtils.textDirectionFor(article.title, isTitleRtl),
                    textAlign = TextDirectionUtils.textAlignFor(article.title, isTitleRtl),
                  ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SearchSuggestionChip(
  label: String,
  @DrawableRes iconRes: Int,
  onClick: () -> Unit,
) {
  val complex = remember(label) { TextDirectionUtils.hasComplexScript(label) }
  Surface(
    modifier = Modifier.height(36.dp).clip(CircleShape).clickable(onClick = onClick),
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = null,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        style =
          MaterialTheme.typography.labelLarge.copy(
            textDirection = TextDirection.Content,
            letterSpacing = if (complex) 0.sp else MaterialTheme.typography.labelLarge.letterSpacing,
          ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun SearchEmptyPrompt(
  title: String,
  subtitle: String,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 56.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      modifier = Modifier.size(56.dp),
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.primaryContainer,
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          painter = painterResource(R.drawable.ic_solar_magnifier_bold),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

private fun highlightQuery(
  text: String,
  query: String,
  accentColor: Color,
): AnnotatedString {
  if (query.isBlank()) return AnnotatedString(text)
  return buildAnnotatedString {
    var start = 0
    while (start < text.length) {
      val idx = text.indexOf(query, startIndex = start, ignoreCase = true)
      if (idx < 0) {
        append(text.substring(start))
        break
      }
      if (idx > start) append(text.substring(start, idx))
      val end = (idx + query.length).coerceAtMost(text.length)
      withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.ExtraBold)) {
        append(text.substring(idx, end))
      }
      start = end
    }
  }
}
