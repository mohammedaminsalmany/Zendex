package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.NewsArticle
import com.example.data.remote.RssParser
import com.example.ui.components.liquidglass.LiquidToggle
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalZendexColors
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.ReaderPaperAccent
import com.example.ui.theme.ReaderPaperAccentSoft
import com.example.ui.theme.ReaderPaperBg
import com.example.ui.theme.ReaderPaperBorder
import com.example.ui.theme.ReaderPaperDarkAccent
import com.example.ui.theme.ReaderPaperDarkAccentSoft
import com.example.ui.theme.ReaderPaperDarkBg
import com.example.ui.theme.ReaderPaperDarkBorder
import com.example.ui.theme.ReaderPaperDarkInk
import com.example.ui.theme.ReaderPaperDarkMuted
import com.example.ui.theme.ReaderPaperDarkPanel
import com.example.ui.theme.ReaderPaperDarkSecondary
import com.example.ui.theme.ReaderPaperInk
import com.example.ui.theme.ReaderPaperMuted
import com.example.ui.theme.ReaderPaperPanel
import com.example.ui.theme.ReaderPaperSecondary
import com.example.util.ArticleActions
import com.example.util.TextDirectionUtils
import com.example.util.TimeFormatters
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArticleReaderSheet(
  article: NewsArticle,
  nextArticle: NewsArticle?,
  isSaved: Boolean,
  readerMode: Boolean,
  textSizeStep: Int,
  onClose: () -> Unit,
  onToggleSave: () -> Unit,
  onStepTextSize: (Int) -> Unit,
  onToggleReaderMode: (Boolean) -> Unit,
  onTagClick: (String) -> Unit,
  onOpenNext: () -> Unit,
) {
  var showReaderPop by remember { mutableStateOf(false) }
  var copiedFlash by remember { mutableStateOf(false) }
  val scrollState = rememberScrollState()
  val context = LocalContext.current
  val zColors = LocalZendexColors.current

  LaunchedEffect(article.id) {
    scrollState.scrollTo(0)
  }

  LaunchedEffect(copiedFlash) {
    if (copiedFlash) {
      delay(1600)
      copiedFlash = false
    }
  }

  val sheetBg by animateColorAsState(
    targetValue =
      when {
        readerMode && zColors.isDark -> ReaderPaperDarkBg
        readerMode -> ReaderPaperBg
        else -> MaterialTheme.colorScheme.background
      },
    label = "reader_bg",
  )
  val primaryInk by animateColorAsState(
    targetValue =
      when {
        readerMode && zColors.isDark -> ReaderPaperDarkInk
        readerMode -> ReaderPaperInk
        else -> MaterialTheme.colorScheme.onBackground
      },
    label = "reader_ink",
  )
  val secondaryInk by animateColorAsState(
    targetValue =
      when {
        readerMode && zColors.isDark -> ReaderPaperDarkSecondary
        readerMode -> ReaderPaperSecondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
      },
    label = "reader_secondary",
  )
  val mutedInk by animateColorAsState(
    targetValue =
      when {
        readerMode && zColors.isDark -> ReaderPaperDarkMuted
        readerMode -> ReaderPaperMuted
        else -> zColors.mutedText
      },
    label = "reader_muted",
  )
  val accentColor by animateColorAsState(
    targetValue =
      when {
        readerMode && zColors.isDark -> ReaderPaperDarkAccent
        readerMode -> ReaderPaperAccent
        else -> MaterialTheme.colorScheme.primary
      },
    label = "reader_accent",
  )
  val accentSoft by animateColorAsState(
    targetValue =
      when {
        readerMode && zColors.isDark -> ReaderPaperDarkAccentSoft
        readerMode -> ReaderPaperAccentSoft
        else -> MaterialTheme.colorScheme.primaryContainer
      },
    label = "reader_accent_soft",
  )
  val borderColor by animateColorAsState(
    targetValue =
      when {
        readerMode && zColors.isDark -> ReaderPaperDarkBorder
        readerMode -> ReaderPaperBorder
        else -> zColors.cardBorder
      },
    label = "reader_border",
  )

  val baseBodySp =
    when (textSizeStep.coerceIn(0, 3)) {
      0 -> 15f
      1 -> 17f
      2 -> 19f
      else -> 21f
    }
  val titleSp = baseBodySp * 1.38f
  val contentFontFamily = if (readerMode) NewsreaderFontFamily else InterFontFamily
  val bodyLineHeight = if (readerMode) (baseBodySp * 1.82f).sp else (baseBodySp * 1.65f).sp
  val linkHost = remember(article.link) { RssParser.extractHost(article.link) }
  val isArticleRtl =
    remember(article.id, article.title, article.excerpt, article.paragraphs) {
      TextDirectionUtils.isArticleRtl(article.title, article.excerpt, article.paragraphs.take(3))
    }
  val articleLayoutDir = TextDirectionUtils.layoutDirectionFor(isArticleRtl)
  val titleComplex = remember(article.id) { TextDirectionUtils.hasComplexScript(article.title) }
  val titleDirection =
    remember(article.id, isArticleRtl) {
      TextDirectionUtils.textDirectionFor(article.title, isArticleRtl)
    }

  BackHandler(onBack = onClose)

  Surface(
    modifier = Modifier.fillMaxSize().pointerInput(Unit) {},
    color = sheetBg,
    contentColor = primaryInk,
  ) {
      Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
      ) {
        // Top Controls Bar (Back on left; View Source, Share, Save, Reading Settings on right)
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ReaderIconButton(
            onClick = onClose,
            containerColor = Color.Transparent,
            contentColor = primaryInk,
            modifier = Modifier.testTag("reader_close_button"),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_solar_arrow_left_linear),
              contentDescription = "Back",
              modifier = Modifier.size(21.dp),
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (article.link.isNotBlank()) {
              ReaderIconButton(
                onClick = { ArticleActions.openSource(context, article.link) },
                containerColor = Color.Transparent,
                contentColor = primaryInk,
                modifier = Modifier.testTag("reader_view_source_button"),
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_solar_square_top_down_linear),
                  contentDescription = "View source at ${article.source}",
                  modifier = Modifier.size(20.dp),
                )
              }
            }

            ReaderIconButton(
              onClick = { ArticleActions.shareArticle(context, article) },
              containerColor = Color.Transparent,
              contentColor = primaryInk,
              modifier = Modifier.testTag("reader_share_button"),
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_solar_share_linear),
                contentDescription = "Share story",
                modifier = Modifier.size(20.dp),
              )
            }

            ReaderIconButton(
              onClick = onToggleSave,
              containerColor = Color.Transparent,
              contentColor = if (isSaved) accentColor else primaryInk,
              modifier = Modifier.testTag("reader_save_button"),
            ) {
              Icon(
                painter =
                  painterResource(
                    if (isSaved) R.drawable.ic_solar_bookmark_bold
                    else R.drawable.ic_solar_bookmark_linear
                  ),
                contentDescription = if (isSaved) "Remove from saved" else "Save story",
                modifier = Modifier.size(21.dp),
              )
            }

            ReaderIconButton(
              onClick = { showReaderPop = !showReaderPop },
              containerColor = if (showReaderPop) accentSoft else Color.Transparent,
              contentColor = if (showReaderPop) accentColor else primaryInk,
              modifier = Modifier.testTag("reader_settings_button"),
            ) {
              Text(
                text = buildAnnotatedString {
                  withStyle(SpanStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold)) { append("A") }
                  withStyle(SpanStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold)) { append("A") }
                },
              )
            }
          }
        }

        // Reading Settings Panel
        AnimatedVisibility(visible = showReaderPop) {
          val panelColor =
            when {
              readerMode && zColors.isDark -> ReaderPaperDarkPanel
              readerMode -> ReaderPaperPanel
              else -> MaterialTheme.colorScheme.surfaceVariant
            }
          val panelBackdrop = rememberLayerBackdrop()
          Surface(
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderColor),
          ) {
            Box(modifier = Modifier.fillMaxWidth()) {
              Box(
                modifier =
                  Modifier
                    .matchParentSize()
                    .layerBackdrop(panelBackdrop)
                    .background(panelColor)
              )
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Text size",
                  style = MaterialTheme.typography.titleSmall,
                  color = primaryInk,
                )
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    modifier =
                      Modifier
                        .minimumInteractiveComponentSize()
                        .size(width = 48.dp, height = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = textSizeStep > 0) { onStepTextSize(-1) }
                        .testTag("text_size_down"),
                    color = accentSoft,
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = "A",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (textSizeStep > 0) primaryInk else mutedInk.copy(alpha = 0.4f),
                      )
                    }
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(4) { idx ->
                      Box(
                        modifier =
                          Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                              if (idx == textSizeStep) accentColor else mutedInk.copy(alpha = 0.35f)
                            )
                      )
                    }
                  }
                  Surface(
                    modifier =
                      Modifier
                        .minimumInteractiveComponentSize()
                        .size(width = 48.dp, height = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = textSizeStep < 3) { onStepTextSize(1) }
                        .testTag("text_size_up"),
                    color = accentSoft,
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = "A",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (textSizeStep < 3) primaryInk else mutedInk.copy(alpha = 0.4f),
                      )
                    }
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Reading mode",
                    style = MaterialTheme.typography.titleSmall,
                    color = primaryInk,
                  )
                  Text(
                    text = "Warm paper and a serif font",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedInk,
                  )
                }
                LiquidToggle(
                  selected = { readerMode },
                  onSelect = onToggleReaderMode,
                  backdrop = panelBackdrop,
                  isLightTheme = !zColors.isDark,
                  accentColor = accentColor,
                  modifier = Modifier.testTag("reading_mode_switch"),
                )
              }

              OutlinedButton(
                onClick = {
                  ArticleActions.copyStoryToClipboard(context, article)
                  copiedFlash = true
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth().height(42.dp).testTag("copy_story_button"),
              ) {
                Icon(
                  painter =
                    painterResource(
                      if (copiedFlash) R.drawable.ic_solar_check_circle_bold
                      else R.drawable.ic_solar_copy_linear
                    ),
                  contentDescription = null,
                  tint = if (copiedFlash) accentColor else primaryInk,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                  text = if (copiedFlash) "Story copied" else "Copy story text",
                  color = if (copiedFlash) accentColor else primaryInk,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
            }
          }
        }

        // Scrollable Article Body
        Box(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          contentAlignment = Alignment.TopCenter,
        ) {
          Column(
            modifier =
              Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 12.dp)
          ) {
            CompositionLocalProvider(LocalLayoutDirection provides articleLayoutDir) {
              Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = article.source,
                    style =
                      MaterialTheme.typography.titleSmall.copy(
                        textDirection = TextDirectionUtils.textDirectionFor(article.source, isArticleRtl),
                        letterSpacing =
                          if (TextDirectionUtils.hasComplexScript(article.source)) 0.sp
                          else MaterialTheme.typography.titleSmall.letterSpacing,
                      ),
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                  )
                  if (article.publishedAt > 0L) {
                    Text(
                      text =
                        "${TimeFormatters.absoluteDate(article.publishedAt)} · ${TimeFormatters.relativeTime(article.publishedAt)}",
                      style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                      color = mutedInk,
                    )
                  }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (article.imageUrl.isNotBlank()) {
                  val readerImageRequest =
                    remember(context, article.imageUrl) {
                      ImageRequest.Builder(context)
                        .data(article.imageUrl)
                        .crossfade(true)
                        .build()
                    }
                  AsyncImage(
                    model = readerImageRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(zColors.skeleton),
                  )
                }

                SelectionContainer {
                  Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                      text = article.title,
                      style =
                        TextStyle(
                          fontFamily = contentFontFamily,
                          fontWeight = FontWeight.ExtraBold,
                          fontSize = titleSp.sp,
                          lineHeight = if (titleComplex) (titleSp * 1.38f).sp else (titleSp * 1.25f).sp,
                          letterSpacing = if (titleComplex) 0.sp else (-0.3).sp,
                          textDirection = titleDirection,
                          textAlign = TextDirectionUtils.textAlignFor(article.title, isArticleRtl),
                          color = primaryInk,
                        ),
                      modifier = Modifier.fillMaxWidth(),
                    )

                    if (article.author.isNotBlank()) {
                      Spacer(modifier = Modifier.height(10.dp))
                      val isolatedAuthor = TextDirectionUtils.bidiIsolate(article.author)
                      Text(
                        text = "By $isolatedAuthor",
                        style =
                          MaterialTheme.typography.bodyMedium.copy(
                            textDirection = TextDirection.Ltr,
                            textAlign = if (isArticleRtl) TextAlign.Right else TextAlign.Left,
                          ),
                        color = secondaryInk,
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    when {
                      article.discussionUrl != null -> {
                        CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                          ArticleNoteCard(
                            iconRes = R.drawable.ic_solar_chat_round_dots_linear,
                            accentColor = accentColor,
                            accentSoft = accentSoft,
                            secondaryInk = secondaryInk,
                          ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                              Text(
                                text =
                                  "This Hacker News story links to ${linkHost.ifBlank { "an outside site" }}. Tap the source icon above to open it, or join the discussion.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryInk,
                              )
                              if (article.discussionUrl.isNotBlank()) {
                                Text(
                                  text = "Read the comments on Hacker News",
                                  style = MaterialTheme.typography.labelLarge,
                                  color = accentColor,
                                  textDecoration = TextDecoration.Underline,
                                  modifier =
                                    Modifier.clickable {
                                      ArticleActions.openSource(context, article.discussionUrl)
                                    },
                                )
                              }
                            }
                          }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                      }
                      article.paragraphs.isEmpty() -> {
                        CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                          ArticleNoteCard(
                            iconRes = R.drawable.ic_solar_info_circle_linear,
                            accentColor = accentColor,
                            accentSoft = accentSoft,
                            secondaryInk = secondaryInk,
                          ) {
                            Text(
                              text = "${TextDirectionUtils.bidiIsolate(article.source)} only shares the headline in its feed. Tap the source icon at the top to read the full story.",
                              style = MaterialTheme.typography.bodyMedium,
                              color = secondaryInk,
                            )
                          }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                      }
                    }

                    article.paragraphs.forEach { para ->
                      val paraComplex = TextDirectionUtils.hasComplexScript(para)
                      val paraDir = TextDirectionUtils.textDirectionFor(para, isArticleRtl)
                      val paraAlign = TextDirectionUtils.textAlignFor(para, isArticleRtl)
                      Text(
                        text = para,
                        style =
                          TextStyle(
                            fontFamily = contentFontFamily,
                            fontSize = baseBodySp.sp,
                            lineHeight = if (paraComplex) (baseBodySp * 1.88f).sp else bodyLineHeight,
                            textDirection = paraDir,
                            textAlign = paraAlign,
                            color = primaryInk,
                          ),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                      )
                    }

                    val totalChars = article.paragraphs.sumOf { it.length }
                    if (article.paragraphs.isNotEmpty() && article.link.isNotBlank() && totalChars < 700) {
                      CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                        ArticleNoteCard(
                          iconRes = R.drawable.ic_solar_info_circle_linear,
                          accentColor = accentColor,
                          accentSoft = accentSoft,
                          secondaryInk = secondaryInk,
                        ) {
                          Text(
                            text = "${TextDirectionUtils.bidiIsolate(article.source)} shares a short summary in its feed. Tap the source icon at the top for the rest.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryInk,
                          )
                        }
                      }
                      Spacer(modifier = Modifier.height(14.dp))
                    }
                  }
                }

                if (article.tags.isNotEmpty()) {
                  HorizontalDivider(
                    color = borderColor,
                    modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
                  )
                  FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    article.tags.forEach { tag ->
                      val tagComplex = TextDirectionUtils.hasComplexScript(tag)
                      Surface(
                        modifier =
                          Modifier
                            .clip(CircleShape)
                            .clickable { onTagClick(tag) },
                        shape = CircleShape,
                        color = accentSoft,
                      ) {
                        Text(
                          text = tag,
                          style =
                            MaterialTheme.typography.labelMedium.copy(
                              textDirection = TextDirection.Content,
                              letterSpacing =
                                if (tagComplex) 0.sp
                                else MaterialTheme.typography.labelMedium.letterSpacing,
                            ),
                          color = accentColor,
                          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                      }
                    }
                  }
                }
              }
            }

            if (nextArticle != null) {
              val nextIsRtl = TextDirectionUtils.isArticleRtl(nextArticle.title, nextArticle.excerpt)
              val nextTitleComplex = TextDirectionUtils.hasComplexScript(nextArticle.title)
              val nextSourceComplex = TextDirectionUtils.hasComplexScript(nextArticle.source)
              Spacer(modifier = Modifier.height(22.dp))
              Surface(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenNext)
                    .testTag("next_story_card"),
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, borderColor),
              ) {
                Column(modifier = Modifier.padding(16.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "NEXT STORY",
                      style = MaterialTheme.typography.labelSmall,
                      color = mutedInk,
                    )
                    Icon(
                      painter = painterResource(R.drawable.ic_solar_arrow_right_linear),
                      contentDescription = null,
                      tint = mutedInk,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = nextArticle.title,
                    style =
                      TextStyle(
                        fontFamily = contentFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        lineHeight = if (nextTitleComplex) 24.sp else 21.sp,
                        textDirection = TextDirectionUtils.textDirectionFor(nextArticle.title, nextIsRtl),
                        textAlign = TextDirectionUtils.textAlignFor(nextArticle.title, nextIsRtl),
                        color = primaryInk,
                      ),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "${TextDirectionUtils.bidiIsolate(nextArticle.source)} · ${TimeFormatters.relativeTime(nextArticle.publishedAt)}",
                    style =
                      MaterialTheme.typography.bodySmall.copy(
                        textDirection = if (nextIsRtl) TextDirection.Rtl else TextDirection.Ltr,
                        textAlign = if (nextIsRtl) TextAlign.Right else TextAlign.Left,
                        letterSpacing =
                          if (nextSourceComplex) 0.sp
                          else MaterialTheme.typography.bodySmall.letterSpacing,
                      ),
                    color = mutedInk,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(24.dp))
          }
        }
      }
    }
}

@Composable
private fun ReaderIconButton(
  onClick: () -> Unit,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(48.dp)
        .clip(CircleShape)
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier.size(40.dp),
      shape = CircleShape,
      color = containerColor,
      contentColor = contentColor,
    ) {
      Box(contentAlignment = Alignment.Center) { content() }
    }
  }
}

@Composable
private fun ArticleNoteCard(
  @DrawableRes iconRes: Int,
  accentColor: Color,
  accentSoft: Color,
  secondaryInk: Color,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = accentSoft,
    contentColor = secondaryInk,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = accentColor,
        modifier = Modifier.padding(top = 2.dp).size(18.dp),
      )
      Box(modifier = Modifier.weight(1f)) { content() }
    }
  }
}
