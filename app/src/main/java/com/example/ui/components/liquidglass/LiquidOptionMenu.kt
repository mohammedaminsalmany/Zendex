package com.example.ui.components.liquidglass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule

data class LiquidOptionItem(
  val id: String,
  val label: String,
  val count: Int,
)

@Composable
fun LiquidOptionMenuOverlay(
  visible: Boolean,
  title: String,
  options: List<LiquidOptionItem>,
  selectedId: String,
  anchorBounds: Rect?,
  backdrop: Backdrop,
  isLightTheme: Boolean,
  accentColor: Color,
  mutedTextColor: Color,
  onSelect: (String) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(enabled = visible) { onDismiss() }

  val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(spring(stiffness = 500f)),
    exit = fadeOut(spring(stiffness = 600f)),
    modifier = modifier.fillMaxSize(),
  ) {
    val density = LocalDensity.current

    BoxWithConstraints(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = if (isLightTheme) 0.14f else 0.34f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onDismiss,
          ),
    ) {
      val menuMaxHeight = (maxHeight - statusTop - navBottom - 32.dp).coerceAtLeast(120.dp).coerceAtMost(380.dp)
      val estimatedMenuHeight = (options.size * 50 + 48).dp.coerceAtMost(menuMaxHeight)
      val minTop = statusTop + 12.dp
      val maxTop = (maxHeight - estimatedMenuHeight - navBottom - 16.dp).coerceAtLeast(minTop)
      val topPadding =
        if (anchorBounds != null) {
          val anchorBottomDp = with(density) { anchorBounds.bottom.toDp() }
          val belowTop = anchorBottomDp + 8.dp
          if (belowTop <= maxTop) {
            belowTop
          } else {
            val anchorTopDp = with(density) { anchorBounds.top.toDp() }
            (anchorTopDp - estimatedMenuHeight - 8.dp).coerceIn(minTop, maxTop)
          }
        } else {
          ((maxHeight - estimatedMenuHeight) / 2f).coerceIn(minTop, maxTop)
        }

      val menuShape = RoundedCornerShape(24.dp)
      val glassSurfaceColor =
        if (isLightTheme) Color(0xFFFAFAFA).copy(alpha = 0.68f)
        else Color(0xFF18181D).copy(alpha = 0.72f)

      Box(
        modifier =
          Modifier
            .align(Alignment.TopCenter)
            .padding(top = topPadding, start = 16.dp, end = 16.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .animateEnterExit(
              enter =
                scaleIn(
                  initialScale = 0.92f,
                  transformOrigin = TransformOrigin(0.5f, 0f),
                  animationSpec = spring(dampingRatio = 0.8f, stiffness = 460f),
                ),
              exit =
                scaleOut(
                  targetScale = 0.94f,
                  transformOrigin = TransformOrigin(0.5f, 0f),
                  animationSpec = spring(stiffness = 600f),
                ),
            )
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {},
            )
            .drawBackdrop(
              backdrop = backdrop,
              shape = { menuShape },
              effects = {
                vibrancy()
                blur(18f.dp.toPx())
                lens(22f.dp.toPx(), 24f.dp.toPx(), chromaticAberration = true)
              },
              highlight = { Highlight.Default },
              shadow = {
                Shadow(
                  radius = 24f.dp,
                  color = Color.Black.copy(alpha = if (isLightTheme) 0.14f else 0.34f),
                )
              },
              onDrawSurface = { drawRect(glassSurfaceColor) },
            )
            .clip(menuShape)
            .testTag("source_filter_menu"),
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .heightIn(max = menuMaxHeight)
              .padding(vertical = 8.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = mutedTextColor,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
          )
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            options.forEach { option ->
              val isSelected = option.id == selectedId
              LiquidOptionRow(
                option = option,
                isSelected = isSelected,
                isLightTheme = isLightTheme,
                accentColor = accentColor,
                mutedTextColor = mutedTextColor,
                onClick = { onSelect(option.id) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LiquidOptionRow(
  option: LiquidOptionItem,
  isSelected: Boolean,
  isLightTheme: Boolean,
  accentColor: Color,
  mutedTextColor: Color,
  onClick: () -> Unit,
) {
  val animationScope = rememberCoroutineScope()
  val interactiveHighlight = remember(animationScope) { InteractiveHighlight(animationScope) }
  val selectedBg =
    if (isSelected) {
      if (isLightTheme) accentColor.copy(alpha = 0.12f) else accentColor.copy(alpha = 0.22f)
    } else {
      Color.Transparent
    }

  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(Capsule())
        .background(selectedBg)
        .then(interactiveHighlight.modifier)
        .then(interactiveHighlight.gestureModifier)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          role = Role.RadioButton,
          onClick = onClick,
        )
        .padding(horizontal = 14.dp, vertical = 11.dp)
        .testTag("source_filter_option_${option.id}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = option.label,
      style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
      fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
      color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )

    if (option.count > 0) {
      Text(
        text = option.count.toString(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = if (isSelected) accentColor else mutedTextColor,
      )
    }

    if (isSelected) {
      Icon(
        painter = painterResource(R.drawable.ic_solar_check_circle_bold),
        contentDescription = "Selected",
        tint = accentColor,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}
