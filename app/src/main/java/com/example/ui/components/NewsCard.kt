package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.example.R
import com.example.data.model.NewsArticle
import com.example.ui.theme.LocalZendexColors
import com.example.util.TextDirectionUtils
import com.example.util.TimeFormatters
import java.util.Locale

private val CardShape = RoundedCornerShape(18.dp)
private val HeroImageShape = RoundedCornerShape(14.dp)
private val ThumbImageShape = RoundedCornerShape(12.dp)

@Composable
fun NewsArticleCard(
  article: NewsArticle,
  isRead: Boolean,
  isSaved: Boolean,
  isHero: Boolean,
  onOpen: () -> Unit,
  onToggleSave: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val zColors = LocalZendexColors.current
  val context = LocalContext.current
  val hasImage = article.imageUrl.isNotBlank()
  val showHeroImage = isHero && hasImage

  val isArticleRtl =
    remember(article.id, article.title, article.excerpt) {
      TextDirectionUtils.isArticleRtl(article.title, article.excerpt)
    }
  val articleLayoutDir = TextDirectionUtils.layoutDirectionFor(isArticleRtl)
  val titleDir = remember(article.id, isArticleRtl) { TextDirectionUtils.textDirectionFor(article.title, isArticleRtl) }
  val excerptDir = remember(article.id, isArticleRtl) { TextDirectionUtils.textDirectionFor(article.excerpt, isArticleRtl) }
  val titleComplex = remember(article.id) { TextDirectionUtils.hasComplexScript(article.title) }
  val excerptComplex = remember(article.id) { TextDirectionUtils.hasComplexScript(article.excerpt) }
  val sourceComplex = remember(article.source) { TextDirectionUtils.hasComplexScript(article.source) }

  val headerMeta =
    remember(article.id, article.source, article.publishedAt, sourceComplex) {
      val displaySource = if (sourceComplex) article.source else article.source.uppercase(Locale.ROOT)
      val isolatedSource = TextDirectionUtils.bidiIsolate(displaySource)
      val timeLabel = TimeFormatters.relativeTime(article.publishedAt)
      "$isolatedSource · $timeLabel"
    }
  val visibleTags = remember(article.id, article.tags) { article.tags.take(3) }
  val imageRequest =
    remember(article.imageUrl, showHeroImage) {
      if (!hasImage) {
        null
      } else {
        ImageRequest.Builder(context)
          .data(article.imageUrl)
          .size(if (showHeroImage) 960 else 240, if (showHeroImage) 540 else 240)
          .precision(Precision.INEXACT)
          .scale(Scale.FILL)
          .crossfade(false)
          .allowHardware(true)
          .build()
      }
    }

  Surface(
    onClick = onOpen,
    modifier = modifier.fillMaxWidth().testTag("article_card_${article.id}"),
    shape = CardShape,
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = null,
  ) {
    Column(modifier = Modifier.padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 10.dp)) {
      if (showHeroImage && imageRequest != null) {
        AsyncImage(
          model = imageRequest,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(end = 6.dp, bottom = 14.dp)
              .aspectRatio(16f / 9f)
              .clip(HeroImageShape)
              .background(zColors.skeleton),
        )
      }

      CompositionLocalProvider(LocalLayoutDirection provides articleLayoutDir) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (!isRead) {
                Box(
                  modifier =
                    Modifier
                      .size(6.dp)
                      .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
              }
              Text(
                text = headerMeta,
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = if (sourceComplex) 0.sp else 0.5.sp,
                    textDirection = if (isArticleRtl) TextDirection.Rtl else TextDirection.Ltr,
                  ),
                color = zColors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Spacer(modifier = Modifier.height(7.dp))

            val baseTitleStyle =
              if (showHeroImage) {
                MaterialTheme.typography.titleLarge
              } else {
                MaterialTheme.typography.titleMedium
              }
            Text(
              text = article.title,
              style =
                baseTitleStyle.copy(
                  textDirection = titleDir,
                  letterSpacing = if (titleComplex) 0.sp else baseTitleStyle.letterSpacing,
                  lineHeight = if (titleComplex) (baseTitleStyle.fontSize.value * 1.38f).sp else baseTitleStyle.lineHeight,
                ),
              fontWeight = if (isRead) FontWeight.Medium else FontWeight.Bold,
              color =
                if (isRead) {
                  MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                  MaterialTheme.colorScheme.onSurface
                },
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.fillMaxWidth(),
            )

            if (article.excerpt.isNotBlank()) {
              Spacer(modifier = Modifier.height(6.dp))
              val baseExcerptStyle = MaterialTheme.typography.bodyMedium
              Text(
                text = article.excerpt,
                style =
                  baseExcerptStyle.copy(
                    textDirection = excerptDir,
                    letterSpacing = if (excerptComplex) 0.sp else baseExcerptStyle.letterSpacing,
                    lineHeight = if (excerptComplex) (baseExcerptStyle.fontSize.value * 1.55f).sp else baseExcerptStyle.lineHeight,
                  ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }

          if (!showHeroImage && imageRequest != null) {
            AsyncImage(
              model = imageRequest,
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier =
                Modifier
                  .padding(top = 2.dp, end = 6.dp)
                  .size(76.dp)
                  .clip(ThumbImageShape)
                  .background(zColors.skeleton),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CompositionLocalProvider(LocalLayoutDirection provides articleLayoutDir) {
          SingleLineTagsRow(
            modifier = Modifier.weight(1f),
            spacingDp = 6,
          ) {
            val pillColor = MaterialTheme.colorScheme.surfaceContainerElevatedOrFallback()
            val pillTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            val pillStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
            visibleTags.forEach { tag ->
              val tagComplex = TextDirectionUtils.hasComplexScript(tag)
              Box(
                modifier = Modifier.background(pillColor, CircleShape),
              ) {
                Text(
                  text = tag,
                  style =
                    pillStyle.copy(
                      textDirection = TextDirection.Content,
                      letterSpacing = if (tagComplex) 0.sp else pillStyle.letterSpacing,
                    ),
                  color = pillTextColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
            }
          }
        }

        IconButton(
          onClick = onToggleSave,
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .testTag("bookmark_button_${article.id}"),
        ) {
          Icon(
            painter =
              painterResource(
                if (isSaved) R.drawable.ic_solar_bookmark_bold
                else R.drawable.ic_solar_bookmark_linear
              ),
            contentDescription = if (isSaved) "Remove from saved" else "Save story",
            tint = if (isSaved) MaterialTheme.colorScheme.primary else zColors.mutedText,
            modifier = Modifier.size(19.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SingleLineTagsRow(
  modifier: Modifier = Modifier,
  spacingDp: Int = 6,
  content: @Composable () -> Unit,
) {
  Layout(
    content = content,
    modifier = modifier,
  ) { measurables, constraints ->
    if (measurables.isEmpty()) {
      return@Layout layout(0, 0) {}
    }
    val spacingPx = spacingDp.dp.roundToPx()
    val maxWidth = constraints.maxWidth
    val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
    val placed = ArrayList<Placeable>(measurables.size)
    var usedWidth = 0
    var maxHeight = 0

    for (i in measurables.indices) {
      val placeable = measurables[i].measure(childConstraints)
      val needed = if (placed.isEmpty()) placeable.width else spacingPx + placeable.width
      if (usedWidth + needed <= maxWidth || placed.isEmpty()) {
        val capped =
          if (placed.isEmpty() && placeable.width > maxWidth && maxWidth > 0) {
            measurables[i].measure(childConstraints.copy(maxWidth = maxWidth))
          } else {
            placeable
          }
        placed.add(capped)
        usedWidth += if (placed.size == 1) capped.width else spacingPx + capped.width
        if (capped.height > maxHeight) maxHeight = capped.height
      } else {
        break
      }
    }

    layout(usedWidth.coerceAtMost(maxWidth), maxHeight) {
      var x = 0
      for (p in placed) {
        p.placeRelative(x, (maxHeight - p.height) / 2)
        x += p.width + spacingPx
      }
    }
  }
}

@Composable
private fun androidx.compose.material3.ColorScheme.surfaceContainerElevatedOrFallback() =
  if (LocalZendexColors.current.isDark) surfaceContainerHigh else background

@Composable
fun ActiveSourceFilterChip(
  sourceName: String,
  count: Int,
  onClear: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Row(
      modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "${TextDirectionUtils.bidiIsolate(sourceName)} · ${TimeFormatters.plural(count, "story", "stories")}",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Box(
        modifier =
          Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onClear)
            .testTag("clear_source_filter_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_solar_close_circle_linear),
          contentDescription = "Clear filter and show all sources",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(19.dp),
        )
      }
    }
  }
}

@Composable
fun OfflineNoticeBanner(
  cachedAtMs: Long,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val zColors = LocalZendexColors.current
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = zColors.warningContainer,
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_solar_info_circle_linear),
        contentDescription = null,
        tint = zColors.warning,
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "You're offline",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        val savedTime = TimeFormatters.clockTime(cachedAtMs)
        Text(
          text =
            if (savedTime.isNotBlank()) {
              "Showing stories saved at $savedTime."
            } else {
              "Showing saved stories on this device."
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      TextButton(
        onClick = onRetry,
        shape = CircleShape,
        colors =
          ButtonDefaults.textButtonColors(
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
          ),
      ) {
        Text("Try again", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
fun SkeletonNewsCard(modifier: Modifier = Modifier) {
  val zColors = LocalZendexColors.current
  val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
  val shift by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 900f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1500, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "shimmer_shift",
    )

  val brush =
    Brush.linearGradient(
      colors = listOf(zColors.skeleton, zColors.skeletonHighlight, zColors.skeleton),
      start = Offset(shift - 300f, 0f),
      end = Offset(shift, 0f),
    )

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = null,
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth(0.30f)
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(brush)
      )
      Box(
        modifier =
          Modifier
            .fillMaxWidth(0.85f)
            .height(16.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(brush)
      )
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(brush)
      )
      Box(
        modifier =
          Modifier
            .fillMaxWidth(0.55f)
            .height(14.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(brush)
      )
    }
  }
}
