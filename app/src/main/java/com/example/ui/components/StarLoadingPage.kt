package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun StarLoadingPage(modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .testTag("feed_loading_page")
        .semantics(mergeDescendants = true) { contentDescription = "Loading" },
    contentAlignment = Alignment.Center,
  ) {
    GlowingBlueStarLoader(modifier = Modifier.size(96.dp))
  }
}

@Composable
fun OfflineStarPage(
  isRetrying: Boolean,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 24.dp)
        .testTag("feed_offline_page"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    OfflineUpsetStarLoader(
      modifier =
        Modifier
          .size(188.dp)
          .semantics { contentDescription = "No Internet Connection" },
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = "Internet is down",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onBackground,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Button(
      onClick = onRetry,
      enabled = !isRetrying,
      shape = CircleShape,
      modifier = Modifier.height(48.dp).testTag("offline_retry_button"),
    ) {
      if (isRetrying) {
        CircularProgressIndicator(
          modifier = Modifier.size(18.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      } else {
        Icon(
          painter = painterResource(R.drawable.ic_solar_refresh_linear),
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.size(8.dp))
      Text(
        text = if (isRetrying) "Retrying" else "Retry",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun GlowingBlueStarLoader(modifier: Modifier = Modifier) {
  val transition = rememberInfiniteTransition(label = "star_loader")
  val orbitalEasing = remember { CubicBezierEasing(0.45f, 0.05f, 0.55f, 0.95f) }
  val blinkEasing = remember { CubicBezierEasing(0.4f, 0f, 0.2f, 1f) }

  val floatY by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 0f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 4600
              0f at 0 using orbitalEasing
              -13f at 2300 using orbitalEasing
              0f at 4600
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "star_float_y",
    )

  val rigRotation by
    transition.animateFloat(
      initialValue = -8f,
      targetValue = -8f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 4600
              -8f at 0 using orbitalEasing
              -4.5f at 2300 using orbitalEasing
              -8f at 4600
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "star_rig_rotation",
    )

  val rigScale by
    transition.animateFloat(
      initialValue = 1f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 4600
              1f at 0 using orbitalEasing
              1.018f at 2300 using orbitalEasing
              1f at 4600
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "star_rig_scale",
    )

  val eyeScaleY by
    transition.animateFloat(
      initialValue = 1f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 5200
              1f at 0
              1f at 2288 using blinkEasing
              0.08f at 2392 using blinkEasing
              1f at 2496
              1f at 4784 using blinkEasing
              0.08f at 4878 using blinkEasing
              1f at 4966
              1f at 5200
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "star_eye_scale_y",
    )

  val eyeScaleX by
    transition.animateFloat(
      initialValue = 1f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 5200
              1f at 0
              1f at 2288 using blinkEasing
              1.12f at 2392 using blinkEasing
              1f at 2496
              1f at 4784 using blinkEasing
              1.12f at 4878 using blinkEasing
              1f at 4966
              1f at 5200
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "star_eye_scale_x",
    )

  val gazeX by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 0f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 7500
              0f at 0 using FastOutSlowInEasing
              3.5f at 2250 using FastOutSlowInEasing
              -3f at 5100 using FastOutSlowInEasing
              0f at 7500
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "star_gaze_x",
    )

  val gazeY by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 0f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 7500
              0f at 0 using FastOutSlowInEasing
              -2f at 2250 using FastOutSlowInEasing
              1.5f at 5100 using FastOutSlowInEasing
              0f at 7500
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "star_gaze_y",
    )

  val starPath = rememberStarCharacterPath()
  val starResources = rememberStarRenderResources()

  Canvas(modifier = modifier) {
    if (size.minDimension <= 0f) return@Canvas
    val unitScale = size.minDimension / 400f
    val offsetX = (size.width - 400f * unitScale) / 2f
    val offsetY = (size.height - 400f * unitScale) / 2f

    withTransform({
      translate(left = offsetX, top = offsetY)
      scale(scaleX = unitScale, scaleY = unitScale, pivot = Offset.Zero)
      translate(left = 0f, top = floatY)
      rotate(degrees = rigRotation, pivot = Offset(200f, 200f))
      scale(scaleX = rigScale, scaleY = rigScale, pivot = Offset(200f, 200f))
    }) {
      drawStarBody(starPath, starResources)

      withTransform({
        translate(left = gazeX, top = gazeY)
      }) {
        withTransform({
          scale(scaleX = eyeScaleX, scaleY = eyeScaleY, pivot = Offset(178.25f, 196.0f))
        }) {
          drawRoundRect(
            color = Color.White,
            topLeft = Offset(167.5f, 168.5f),
            size = Size(21.5f, 55.0f),
            cornerRadius = CornerRadius(10.75f, 10.75f),
          )
        }
        withTransform({
          scale(scaleX = eyeScaleX, scaleY = eyeScaleY, pivot = Offset(221.75f, 196.0f))
        }) {
          drawRoundRect(
            color = Color.White,
            topLeft = Offset(211.0f, 168.5f),
            size = Size(21.5f, 55.0f),
            cornerRadius = CornerRadius(10.75f, 10.75f),
          )
        }
      }
    }
  }
}

@Composable
fun OfflineUpsetStarLoader(modifier: Modifier = Modifier) {
  val transition = rememberInfiniteTransition(label = "offline_star_loader")
  val sighEasing = remember { CubicBezierEasing(0.45f, 0.05f, 0.55f, 0.95f) }

  val rigTranslateY by
    transition.animateFloat(
      initialValue = 4f,
      targetValue = 4f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 5400
              4f at 0 using sighEasing
              2f at 756 using sighEasing
              3f at 972 using sighEasing
              2f at 1188 using sighEasing
              -2f at 2970 using sighEasing
              11f at 3888 using sighEasing
              4f at 5400
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "grump_translate_y",
    )

  val rigRotation by
    transition.animateFloat(
      initialValue = -11f,
      targetValue = -11f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 5400
              -11f at 0 using sighEasing
              -13.5f at 756 using sighEasing
              -8.5f at 972 using sighEasing
              -12.5f at 1188 using sighEasing
              -9.5f at 2970 using sighEasing
              -14f at 3888 using sighEasing
              -11f at 5400
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "grump_rotation",
    )

  val rigScaleX by
    transition.animateFloat(
      initialValue = 1f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 5400
              1f at 0 using sighEasing
              1.015f at 756 using sighEasing
              0.99f at 972 using sighEasing
              1.01f at 1188 using sighEasing
              0.98f at 2970 using sighEasing
              1.045f at 3888 using sighEasing
              1f at 5400
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "grump_scale_x",
    )

  val rigScaleY by
    transition.animateFloat(
      initialValue = 0.985f,
      targetValue = 0.985f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 5400
              0.985f at 0 using sighEasing
              0.98f at 756 using sighEasing
              1.01f at 972 using sighEasing
              0.99f at 1188 using sighEasing
              1.025f at 2970 using sighEasing
              0.94f at 3888 using sighEasing
              0.985f at 5400
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "grump_scale_y",
    )

  val eyeScaleY by
    transition.animateFloat(
      initialValue = 0.92f,
      targetValue = 0.92f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 5400
              0.92f at 0
              0.92f at 648 using FastOutSlowInEasing
              0.08f at 756 using FastOutSlowInEasing
              0.92f at 864
              0.92f at 3672 using FastOutSlowInEasing
              0.12f at 3888 using FastOutSlowInEasing
              0.12f at 4050 using FastOutSlowInEasing
              0.92f at 4212
              0.92f at 5400
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "grump_eye_scale_y",
    )

  val eyeScaleX by
    transition.animateFloat(
      initialValue = 1.03f,
      targetValue = 1.03f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 5400
              1.03f at 0
              1.03f at 648 using FastOutSlowInEasing
              1.12f at 756 using FastOutSlowInEasing
              1.03f at 864
              1.03f at 3672 using FastOutSlowInEasing
              1.10f at 3888 using FastOutSlowInEasing
              1.10f at 4050 using FastOutSlowInEasing
              1.03f at 4212
              1.03f at 5400
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "grump_eye_scale_x",
    )

  val glanceX by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 0f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 5400
              0f at 0
              0f at 540 using FastOutSlowInEasing
              7f at 864
              7f at 2376 using FastOutSlowInEasing
              -2f at 2916
              -2f at 4536 using FastOutSlowInEasing
              0f at 5400
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "grump_glance_x",
    )

  val glanceY by
    transition.animateFloat(
      initialValue = 1f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 5400
              1f at 0
              1f at 540 using FastOutSlowInEasing
              -5f at 864
              -5f at 2376 using FastOutSlowInEasing
              5f at 2916
              5f at 4536 using FastOutSlowInEasing
              1f at 5400
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "grump_glance_y",
    )

  val starPath = rememberStarCharacterPath()
  val starResources = rememberStarRenderResources()
  val angerMarkPaths = remember {
    listOf(
      Path().apply {
        moveTo(244f, 132f)
        quadraticTo(250f, 140f, 242f, 146f)
      },
      Path().apply {
        moveTo(259f, 134f)
        quadraticTo(252f, 141f, 259f, 148f)
      },
      Path().apply {
        moveTo(241f, 152f)
        quadraticTo(250f, 147f, 258f, 153f)
      },
    )
  }
  val mouthPath = remember {
    Path().apply {
      moveTo(184f, 239f)
      quadraticTo(192f, 231f, 200f, 237f)
      quadraticTo(208f, 243f, 216f, 236f)
    }
  }

  Canvas(modifier = modifier) {
    if (size.minDimension <= 0f) return@Canvas
    val unitScale = size.minDimension / 400f
    val offsetX = (size.width - 400f * unitScale) / 2f
    val offsetY = (size.height - 400f * unitScale) / 2f

    withTransform({
      translate(left = offsetX, top = offsetY)
      scale(scaleX = unitScale, scaleY = unitScale, pivot = Offset.Zero)
      translate(left = 0f, top = rigTranslateY)
      rotate(degrees = rigRotation, pivot = Offset(200f, 215f))
      scale(scaleX = rigScaleX, scaleY = rigScaleY, pivot = Offset(200f, 215f))
    }) {
      drawStarBody(starPath, starResources)

      // Forehead frustration marks
      angerMarkPaths.forEach { markPath ->
        drawPath(
          path = markPath,
          color = Color.White,
          style = Stroke(width = 3.2f, cap = StrokeCap.Round),
        )
      }

      // Eyes + furrowed brows group
      withTransform({
        translate(left = glanceX, top = glanceY)
      }) {
        withTransform({
          scale(scaleX = eyeScaleX, scaleY = eyeScaleY, pivot = Offset(178.25f, 222.0f))
        }) {
          drawRoundRect(
            color = Color.White,
            topLeft = Offset(167.5f, 171.0f),
            size = Size(21.5f, 51.0f),
            cornerRadius = CornerRadius(10.75f, 10.75f),
          )
        }
        withTransform({
          scale(scaleX = eyeScaleX, scaleY = eyeScaleY, pivot = Offset(221.75f, 222.0f))
        }) {
          drawRoundRect(
            color = Color.White,
            topLeft = Offset(211.0f, 171.0f),
            size = Size(21.5f, 51.0f),
            cornerRadius = CornerRadius(10.75f, 10.75f),
          )
        }

        // Left brow: rotate 17deg around right center (192.0, 160.25) + translateY(2)
        withTransform({
          translate(left = 0f, top = 2f)
          rotate(degrees = 17f, pivot = Offset(192.0f, 160.25f))
        }) {
          drawRoundRect(
            color = Color.White,
            topLeft = Offset(161.0f, 156.5f),
            size = Size(31.0f, 7.5f),
            cornerRadius = CornerRadius(3.75f, 3.75f),
          )
        }

        // Right brow: rotate -17deg around left center (208.0, 160.25) + translateY(2)
        withTransform({
          translate(left = 0f, top = 2f)
          rotate(degrees = -17f, pivot = Offset(208.0f, 160.25f))
        }) {
          drawRoundRect(
            color = Color.White,
            topLeft = Offset(208.0f, 156.5f),
            size = Size(31.0f, 7.5f),
            cornerRadius = CornerRadius(3.75f, 3.75f),
          )
        }
      }

      // Wavy grumpy mouth
      drawPath(
        path = mouthPath,
        color = Color.White,
        style = Stroke(width = 6.2f, cap = StrokeCap.Round),
      )
    }
  }
}

private class StarRenderResources(
  val bodyBrush: Brush,
  val deepGlowPaint: AndroidPaint,
  val softHaloPaint: AndroidPaint,
  val innerRimPaint: AndroidPaint,
)

@Composable
private fun rememberStarCharacterPath(): Path = remember {
  Path().apply {
    moveTo(200.0f, 44.0f)
    cubicTo(223.5f, 44.0f, 237.5f, 95.5f, 247.6f, 117.5f)
    cubicTo(271.8f, 109.8f, 323.5f, 87.5f, 335.1f, 107.6f)
    cubicTo(346.8f, 127.8f, 302.5f, 169.5f, 289.5f, 191.5f)
    cubicTo(311.5f, 208.5f, 352.0f, 247.5f, 340.3f, 267.7f)
    cubicTo(328.6f, 287.9f, 275.5f, 274.2f, 251.5f, 269.5f)
    cubicTo(244.8f, 294.5f, 227.5f, 351.0f, 200.0f, 351.0f)
    cubicTo(172.5f, 351.0f, 155.2f, 294.5f, 148.5f, 269.5f)
    cubicTo(124.5f, 274.2f, 71.4f, 287.9f, 59.7f, 267.7f)
    cubicTo(48.0f, 247.5f, 88.5f, 208.5f, 110.5f, 191.5f)
    cubicTo(97.5f, 169.5f, 53.2f, 127.8f, 64.9f, 107.6f)
    cubicTo(76.5f, 87.5f, 128.2f, 109.8f, 152.4f, 117.5f)
    cubicTo(162.5f, 95.5f, 176.5f, 44.0f, 200.0f, 44.0f)
    close()
  }
}

@Composable
private fun rememberStarRenderResources(): StarRenderResources = remember {
  StarRenderResources(
    bodyBrush =
      Brush.radialGradient(
        colorStops =
          arrayOf(
            0.00f to Color(0xFFBCE4FF),
            0.48f to Color(0xFF3B82F6),
            0.86f to Color(0xFF1D4ED8),
            1.00f to Color(0xFF38BDF8),
          ),
        center = Offset(184f, 168f),
        radius = 232f,
      ),
    deepGlowPaint =
      AndroidPaint().apply {
        isAntiAlias = true
        style = AndroidPaint.Style.FILL
        color = Color(0xFF2563EB).copy(alpha = 0.45f).toArgb()
        maskFilter = BlurMaskFilter(26f, BlurMaskFilter.Blur.NORMAL)
      },
    softHaloPaint =
      AndroidPaint().apply {
        isAntiAlias = true
        style = AndroidPaint.Style.FILL
        color = Color(0xFFBCE4FF).copy(alpha = 0.48f).toArgb()
        maskFilter = BlurMaskFilter(12f, BlurMaskFilter.Blur.NORMAL)
      },
    innerRimPaint =
      AndroidPaint().apply {
        isAntiAlias = true
        style = AndroidPaint.Style.STROKE
        strokeWidth = 14f
        color = Color.White.copy(alpha = 0.85f).toArgb()
        maskFilter = BlurMaskFilter(7.5f, BlurMaskFilter.Blur.NORMAL)
      },
  )
}

private fun DrawScope.drawStarBody(
  starPath: Path,
  resources: StarRenderResources,
) {
  drawIntoCanvas { canvas ->
    canvas.nativeCanvas.drawPath(starPath.asAndroidPath(), resources.deepGlowPaint)
    canvas.nativeCanvas.drawPath(starPath.asAndroidPath(), resources.softHaloPaint)
  }
  drawPath(path = starPath, brush = resources.bodyBrush)
  clipPath(starPath) {
    drawIntoCanvas { canvas ->
      canvas.nativeCanvas.drawPath(starPath.asAndroidPath(), resources.innerRimPaint)
    }
  }
  drawPath(
    path = starPath,
    color = Color.White.copy(alpha = 0.88f),
    style = Stroke(width = 2.2f),
  )
}
