package com.example.ui.components.liquidglass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.flow.collectLatest

@Composable
fun LiquidToggle(
  selected: () -> Boolean,
  onSelect: (Boolean) -> Unit,
  backdrop: Backdrop,
  isLightTheme: Boolean,
  accentColor: Color,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  val trackColor =
    if (isLightTheme) Color(0xFF787878).copy(alpha = 0.20f)
    else Color(0xFF787880).copy(alpha = 0.36f)

  val density = LocalDensity.current
  val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
  val dragWidth = with(density) { 20f.dp.toPx() }
  val animationScope = rememberCoroutineScope()
  val trackBackdrop = rememberLayerBackdrop()

  val latestSelected by rememberUpdatedState(selected)
  val latestOnSelect by rememberUpdatedState(onSelect)

  val dampedDragAnimation =
    remember(animationScope, dragWidth, isLtr) {
      DampedDragAnimation(
        animationScope = animationScope,
        initialValue = if (selected()) 1f else 0f,
        valueRange = 0f..1f,
        visibilityThreshold = 0.001f,
        initialScale = 1f,
        pressedScale = 1.5f,
        onDragStarted = {},
        onDragStopped = { didDrag ->
          if (didDrag) {
            val targetChecked = targetValue.fastRoundToInt().coerceIn(0, 1) == 1
            animateToValue(if (targetChecked) 1f else 0f)
            if (targetChecked != latestSelected()) {
              latestOnSelect(targetChecked)
            }
          }
        },
        onDrag = { _, dragAmount ->
          updateValue(
            (targetValue + dragAmount.x / dragWidth * if (isLtr) 1f else -1f)
              .fastCoerceIn(0f, 1f)
          )
        },
      )
    }

  LaunchedEffect(dampedDragAnimation) {
    snapshotFlow { latestSelected() }
      .collectLatest { isSelected ->
        val target = if (isSelected) 1f else 0f
        if (dampedDragAnimation.targetValue != target) {
          dampedDragAnimation.animateToValue(target)
        }
      }
  }

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .alpha(if (enabled) 1f else 0.45f)
        .toggleable(
          value = selected(),
          enabled = enabled,
          role = Role.Switch,
          interactionSource = null,
          indication = null,
          onValueChange = { latestOnSelect(it) },
        ),
    contentAlignment = Alignment.CenterStart,
  ) {
    Box(
      Modifier
        .layerBackdrop(trackBackdrop)
        .clip(Capsule())
        .drawBehind {
          val fraction = dampedDragAnimation.value
          drawRect(lerp(trackColor, accentColor, fraction))
        }
        .size(64f.dp, 28f.dp)
    )

    Box(
      Modifier
        .padding(horizontal = 2f.dp)
        .graphicsLayer {
          translationX =
            if (isLtr) dampedDragAnimation.value * dragWidth
            else -dampedDragAnimation.value * dragWidth
        }
        .then(if (enabled) dampedDragAnimation.modifier else Modifier)
        .drawBackdrop(
          backdrop = rememberCombinedBackdrop(backdrop, trackBackdrop),
          shape = { Capsule() },
          effects = {
            val progress = dampedDragAnimation.pressProgress
            if (progress > 0.001f) {
              lens(
                8f.dp.toPx() * progress,
                10f.dp.toPx() * progress,
                chromaticAberration = true,
              )
            }
          },
          highlight = {
            val progress = dampedDragAnimation.pressProgress
            Highlight.Default.copy(alpha = progress)
          },
          shadow = {
            Shadow(
              radius = 4f.dp,
              color = Color.Black.copy(alpha = 0.14f),
            )
          },
          innerShadow = {
            val progress = dampedDragAnimation.pressProgress
            InnerShadow(
              radius = 4f.dp * progress,
              alpha = progress,
            )
          },
          layerBlock = {
            scaleX = dampedDragAnimation.scaleX
            scaleY = dampedDragAnimation.scaleY
            val velocity = dampedDragAnimation.velocity / 5f
            scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
            scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
          },
          onDrawSurface = {
            val progress = dampedDragAnimation.pressProgress
            drawRect(Color.White, alpha = 1f - progress)
          },
        )
        .size(40f.dp, 24f.dp)
    )
  }
}
