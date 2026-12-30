package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Purely silent (zero audio) cold-launch brand animation matching the signature Traom intro.
 *
 * Frame 0 renders a zero-cost solid black screen so WindowManager's SurfaceSyncGroup commits
 * immediately (<5ms), then decodes the logo asynchronously and drives all motion in the
 * graphicsLayer draw phase without per-frame recompositions or subcomposition overhead.
 */
@Composable
fun TraomLaunchSplashOverlay(
  onFinished: () -> Unit = {},
) {
  var visible by remember { mutableStateOf(true) }
  var startLogoDecode by remember { mutableStateOf(false) }

  val luxuryEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

  val logoAlpha = remember { Animatable(0f) }
  val logoScale = remember { Animatable(0.90f) }
  val shimmerOffset = remember { Animatable(-0.6f) }
  val splitProgress = remember { Animatable(0f) }
  val dividerScaleY = remember { Animatable(0f) }
  val titleAlpha = remember { Animatable(0f) }
  val titleShiftX = remember { Animatable(28f) }
  val subtitleProgress = remember { Animatable(0f) }

  val subtitleText = "Travel Beyond Boundaries"

  LaunchedEffect(Unit) {
    // Let Frame 0 & Frame 1 commit immediately before decoding or animating anything
    withFrameNanos { }
    withFrameNanos { }
    startLogoDecode = true

    // Beat 1: Logo gently materializes in the center on pure black
    launch {
      logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
    }
    launch {
      logoScale.animateTo(1f, animationSpec = tween(durationMillis = 560, easing = luxuryEase))
    }
    delay(280L)
    launch {
      shimmerOffset.animateTo(1.75f, animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing))
    }

    // Beat 2: Logo smoothly glides left while vertical divider grows
    delay(460L)
    launch {
      splitProgress.animateTo(1f, animationSpec = tween(durationMillis = 720, easing = luxuryEase))
    }
    delay(160L)
    launch {
      dividerScaleY.animateTo(1f, animationSpec = tween(durationMillis = 460, easing = luxuryEase))
    }

    // Beat 3: "TRAOM" title slides in from behind the divider
    delay(180L)
    launch {
      titleAlpha.animateTo(1f, animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing))
    }
    launch {
      titleShiftX.animateTo(0f, animationSpec = tween(durationMillis = 520, easing = luxuryEase))
    }

    // Beat 4: "Travel Beyond Boundaries" letter-by-letter reveal (driven purely in graphicsLayer)
    delay(260L)
    subtitleProgress.animateTo(1f, animationSpec = tween(durationMillis = 1050, easing = LinearEasing))

    // Beat 5: Clean hold on complete lockup, then smooth silent fade-out into active theme
    delay(720L)
    visible = false
    delay(420L)
    onFinished()
  }

  // Defer bitmap decode until after Frame 0/1 so SurfaceSyncGroup never waits on texture upload
  val logoBitmap =
    if (startLogoDecode) {
      rememberSampledDrawableBitmap(resId = R.drawable.ic_traom_logo_hero, targetMaxDimPx = 512)
    } else {
      null
    }
  val logoAspect =
    remember(logoBitmap) {
      if (logoBitmap != null && logoBitmap.height > 0) {
        logoBitmap.width.toFloat() / logoBitmap.height.toFloat()
      } else {
        1.32f
      }
    }

  AnimatedVisibility(
    visible = visible,
    exit =
      fadeOut(animationSpec = tween(durationMillis = 390, easing = FastOutSlowInEasing)) +
        scaleOut(targetScale = 1.04f, animationSpec = tween(durationMillis = 390, easing = FastOutSlowInEasing)),
    modifier = Modifier.fillMaxSize().zIndex(99f),
  ) {
    val density = LocalDensity.current
    var containerWidthPx by remember { mutableIntStateOf(0) }
    var rightSectionWidthPx by remember { mutableIntStateOf(0) }

    val availableWidthDp = with(density) { containerWidthPx.toDp() }
    val isWide = availableWidthDp >= 600.dp

    val logoWidth =
      if (containerWidthPx == 0) {
        136.dp
      } else if (isWide) {
        (availableWidthDp * 0.25f).coerceIn(170.dp, 240.dp)
      } else {
        (availableWidthDp * 0.36f).coerceIn(116.dp, 160.dp)
      }
    val dividerHeight = if (isWide) 82.dp else 56.dp
    val dividerWidth = if (isWide) 2.5.dp else 1.8.dp
    val sideGap = if (isWide) 24.dp else 14.dp
    val titleFontSize = if (isWide) 28.sp else 18.sp
    val titleLetterSpacing = if (isWide) 7.sp else 4.sp
    val subtitleFontSize = if (isWide) 15.sp else 11.sp
    val subtitleLetterSpacing = if (isWide) 1.6.sp else 0.7.sp

    val titleStyle =
      remember(titleFontSize, titleLetterSpacing) {
        TextStyle(
          color = Color.White,
          fontFamily = FontFamily.SansSerif,
          fontWeight = FontWeight.ExtraBold,
          fontSize = titleFontSize,
          letterSpacing = titleLetterSpacing,
        )
      }
    val subtitleStyle =
      remember(subtitleFontSize, subtitleLetterSpacing) {
        TextStyle(
          color = Color.White.copy(alpha = 0.90f),
          fontFamily = FontFamily.SansSerif,
          fontWeight = FontWeight.Bold,
          fontSize = subtitleFontSize,
          letterSpacing = subtitleLetterSpacing,
        )
      }

    val dividerAndGapsPx = with(density) { (sideGap * 2 + dividerWidth).toPx() }
    val logoCenterOffsetPx = (rightSectionWidthPx + dividerAndGapsPx) / 2f

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black)
          .onSizeChanged { containerWidthPx = it.width },
      contentAlignment = Alignment.Center,
    ) {
      if (startLogoDecode) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = if (isWide) 32.dp else 16.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Left: Pure black seamless logo tile (no box/border, no offscreen BlendMode layer)
          Box(
            modifier =
              Modifier.width(logoWidth)
                .aspectRatio(logoAspect)
                .graphicsLayer {
                  alpha = logoAlpha.value
                  scaleX = logoScale.value
                  scaleY = logoScale.value
                  translationX = logoCenterOffsetPx * (1f - splitProgress.value)
                }
                .drawWithContent {
                  drawContent()
                  val sx = shimmerOffset.value
                  if (sx in -0.5f..1.65f) {
                    val bandW = size.width * 0.32f
                    val startX = size.width * sx - bandW
                    drawRect(
                      brush =
                        Brush.linearGradient(
                          colors =
                            listOf(
                              Color.Transparent,
                              Color(0xFFFFEAB0).copy(alpha = 0.20f),
                              Color.Transparent,
                            ),
                          start = Offset(startX, 0f),
                          end = Offset(startX + bandW, size.height),
                        ),
                    )
                  }
                },
            contentAlignment = Alignment.Center,
          ) {
            if (logoBitmap != null) {
              Image(
                bitmap = logoBitmap,
                contentDescription = "Traom",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }

          Spacer(modifier = Modifier.width(sideGap))

          // Center: Crisp vertical white divider line growing from center outward
          Box(
            modifier =
              Modifier.width(dividerWidth)
                .height(dividerHeight)
                .graphicsLayer {
                  scaleY = dividerScaleY.value
                  alpha = (dividerScaleY.value * 1.25f).coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.92f)),
          )

          Spacer(modifier = Modifier.width(sideGap))

          // Right: Bold "TRAOM" title + zero-recomposition letter-by-letter "Travel Beyond Boundaries"
          Column(
            modifier = Modifier.onSizeChanged { rightSectionWidthPx = it.width },
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start,
          ) {
            Text(
              text = "TRAOM",
              style = titleStyle,
              maxLines = 1,
              softWrap = false,
              modifier =
                Modifier.graphicsLayer {
                  alpha = titleAlpha.value
                  translationX = titleShiftX.value
                },
            )

            Spacer(modifier = Modifier.height(if (isWide) 8.dp else 5.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
              val totalChars = subtitleText.length
              val sweepWindow = 0.24f
              subtitleText.forEachIndexed { index, ch ->
                val charStart = remember(index, totalChars) {
                  (index.toFloat() / totalChars.toFloat()) * (1f - sweepWindow)
                }
                Text(
                  text = remember(ch) { ch.toString() },
                  style = subtitleStyle,
                  maxLines = 1,
                  softWrap = false,
                  modifier =
                    Modifier.graphicsLayer {
                      val local = ((subtitleProgress.value - charStart) / sweepWindow).coerceIn(0f, 1f)
                      val eased = luxuryEase.transform(local)
                      alpha = eased
                      translationY = (1f - eased) * 5f
                    },
                )
              }
            }
          }
        }
      }
    }
  }
}
