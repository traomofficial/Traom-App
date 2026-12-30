package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.RadialGradient as AndroidRadialGradient
import android.graphics.Shader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTraomIsDark
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomLiquidGlassBottom
import com.example.ui.theme.TraomLiquidGlassMid
import com.example.ui.theme.TraomLiquidGlassTop
import com.example.ui.theme.TraomLiquidObsidian
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomLiquidSheenHighlight
import com.example.ui.theme.TraomLiquidSpecularBright
import com.example.ui.theme.TraomLiquidSpecularGold
import com.example.ui.theme.TraomLiquidSpecularMuted
import com.example.ui.theme.TraomTextPrimary
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Hardware-accelerated sleek rounded shape for Liquid Glass trip cards.
 */
fun traomLiquidBoardingPassShape(cornerRadius: Dp = 24.dp): Shape = RoundedCornerShape(cornerRadius)

private object AmbientSheenBitmapHolder {
  @Volatile var cachedBitmap: ImageBitmap? = null

  fun getOrBuild(): ImageBitmap {
    cachedBitmap?.let { return it }
    val bw = 96
    val bh = 168
    val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
    val wf = bw.toFloat()
    val hf = bh.toFloat()

    fun drawPool(alpha: Float, radius: Float, cx: Float, cy: Float) {
      val r = radius.coerceAtLeast(1f)
      val peak = Color.White.copy(alpha = alpha)
      paint.shader =
        AndroidRadialGradient(
          cx,
          cy,
          r,
          intArrayOf(
            peak.toArgb(),
            peak.copy(alpha = alpha * 0.55f).toArgb(),
            peak.copy(alpha = alpha * 0.14f).toArgb(),
            android.graphics.Color.TRANSPARENT,
          ),
          floatArrayOf(0.0f, 0.45f, 0.80f, 1.0f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawCircle(cx, cy, r, paint)
    }

    drawPool(alpha = 0.075f, radius = wf * 0.58f, cx = wf * 0.86f, cy = hf * 0.08f)
    drawPool(alpha = 0.055f, radius = wf * 0.52f, cx = wf * 0.06f, cy = hf * 0.46f)
    drawPool(alpha = 0.065f, radius = wf * 0.60f, cx = wf * 0.90f, cy = hf * 0.84f)
    drawPool(alpha = 0.042f, radius = wf * 0.36f, cx = wf * 0.30f, cy = hf * 0.96f)

    return bmp.asImageBitmap().also { cachedBitmap = it }
  }
}

/**
 * Full-screen deep obsidian canvas with pure colorless liquid-glass specular sheen and subtle
 * monochrome refraction pools. Renders solid obsidian immediately on Frame 0 so startup
 * SurfaceSyncGroup transactions finish in <1ms, then fades in the off-thread ambient sheen.
 */
@Composable
fun TraomLiquidAmbientBackdrop(
  modifier: Modifier = Modifier,
  contentAlignment: Alignment = Alignment.TopCenter,
  bokehIntensity: Float = 1f,
  content: @Composable BoxScope.() -> Unit,
) {
  val isDark = LocalTraomIsDark.current
  val animatedBackdropColor by
    animateColorAsState(
      targetValue = TraomLiquidObsidian,
      animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
      label = "traom_backdrop_color",
    )
  var ambientReady by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    withFrameNanos { }
    withFrameNanos { }
    delay(1100L)
    ambientReady = true
  }
  val sheenBitmap by
    produceState<ImageBitmap?>(
      initialValue = if (ambientReady) AmbientSheenBitmapHolder.cachedBitmap else null,
      key1 = ambientReady,
    ) {
      if (ambientReady) {
        value = withContext(Dispatchers.Default) { AmbientSheenBitmapHolder.getOrBuild() }
      }
    }
  val targetIntensity = if (ambientReady && sheenBitmap != null) bokehIntensity.coerceIn(0f, 1f) else 0f
  val animatedIntensity by
    animateFloatAsState(
      targetValue = targetIntensity,
      animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
      label = "liquid_glass_intensity",
    )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(animatedBackdropColor)
        .let { base ->
          val readyBmp = sheenBitmap
          if (readyBmp == null || !isDark) {
            base
          } else {
            base.drawWithCache {
              val w = size.width.roundToInt().coerceAtLeast(1)
              val h = size.height.roundToInt().coerceAtLeast(1)
              val dstSize = IntSize(w, h)
              val diagonalGlassSheen =
                Brush.linearGradient(
                  0.0f to Color.White.copy(alpha = 0.048f),
                  0.28f to Color.Transparent,
                  0.62f to Color.White.copy(alpha = 0.022f),
                  1.0f to Color.Transparent,
                  start = Offset.Zero,
                  end = Offset(size.width, size.height),
                )
              onDrawBehind {
                val intensity = animatedIntensity
                if (intensity <= 0.005f) return@onDrawBehind
                drawRect(brush = diagonalGlassSheen, alpha = intensity)
                drawImage(
                  image = readyBmp,
                  dstOffset = IntOffset.Zero,
                  dstSize = dstSize,
                  alpha = intensity,
                  filterQuality = FilterQuality.Low,
                )
              }
            }
          }
        },
    contentAlignment = contentAlignment,
    content = content,
  )
}

/**
 * Zero-jank container wrapper for Liquid Glass sections & Bento cards.
 * Renders immediately on frame 0 without allocating offscreen alpha hardware layers so
 * WindowManager SurfaceSyncGroup transactions complete within a single frame.
 */
@Composable
fun LiquidStaggeredReveal(
  delayMillis: Int,
  modifier: Modifier = Modifier,
  initialOffsetYDp: Dp = 14.dp,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(modifier = modifier, content = content)
}

/**
 * High-translucency frosted Liquid Glass panel with luminous specular hairline rim, diagonal
 * glass sheen, and subtle top light flare so ambient bokeh orbs refract cleanly through it.
 */
@Composable
fun TraomLiquidGlassPanel(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(24.dp),
  accentTint: Color = TraomGold,
  highlightGoldRim: Boolean = false,
  showTicketPerforations: Boolean = false,
  notchYFraction: Float = 0.52f,
  onClick: (() -> Unit)? = null,
  contentPadding: PaddingValues = PaddingValues(18.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  val isDark = LocalTraomIsDark.current
  val glassFillBrush =
    remember(isDark) {
      Brush.verticalGradient(
        0.0f to TraomLiquidGlassTop,
        0.45f to TraomLiquidGlassMid,
        1.0f to TraomLiquidGlassBottom,
      )
    }
  val rimBrush =
    remember(accentTint, highlightGoldRim, isDark) {
      if (highlightGoldRim) {
        Brush.linearGradient(
          colors =
            listOf(
              TraomLiquidSpecularBright,
              accentTint.copy(alpha = if (isDark) 0.58f else 0.45f),
              TraomLiquidSpecularMuted,
              accentTint.copy(alpha = if (isDark) 0.34f else 0.25f),
            ),
        )
      } else {
        Brush.linearGradient(
          colors =
            listOf(
              TraomLiquidSpecularBright,
              TraomLiquidSpecularMuted,
              TraomLiquidSpecularMuted.copy(alpha = if (isDark) 0.14f else 0.42f),
              TraomLiquidSpecularBright.copy(alpha = if (isDark) 0.24f else 0.58f),
            ),
        )
      }
    }
  val sheenHighlightColor = TraomLiquidSheenHighlight

  val containerModifier =
    modifier
      .let { base ->
        if (!isDark) {
          base.shadow(
            elevation = 6.dp,
            shape = shape,
            ambientColor = Color(0x249E7B2E),
            spotColor = Color(0x1E7D6020),
          )
        } else {
          base
        }
      }
      .clip(shape)
      .background(glassFillBrush)
      .drawWithCache {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        val sheenBrush =
          Brush.linearGradient(
            0.0f to sheenHighlightColor,
            0.34f to Color.Transparent,
            0.76f to Color.Transparent,
            1.0f to accentTint.copy(alpha = if (highlightGoldRim) (if (isDark) 0.10f else 0.06f) else (if (isDark) 0.05f else 0.02f)),
            start = Offset.Zero,
            end = Offset(w, h),
          )
        onDrawBehind {
          drawRect(brush = sheenBrush)
        }
      }
      .border(BorderStroke(1.dp, rimBrush), shape)
      .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }

  Box(modifier = containerModifier) {
    Column(
      modifier = Modifier.padding(contentPadding),
      content = content,
    )
  }
}

/**
 * Cached liquid glass specular sheen and crisp top light highlight for hero & trip list cards.
 */
fun Modifier.liquidBoardingPassOverlay(
  accentColor: Color,
  notchRadius: Dp = 8.5.dp,
  notchYFraction: Float = 0.52f,
  glintColor: Color = TraomLiquidSpecularBright,
  cornerRadius: Dp = 24.dp,
): Modifier =
  this.drawWithCache {
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)
    val sheenBrush =
      Brush.linearGradient(
        0.0f to TraomLiquidSheenHighlight,
        0.36f to Color.Transparent,
        0.74f to Color.Transparent,
        1.0f to accentColor.copy(alpha = 0.12f),
        start = Offset.Zero,
        end = Offset(w, h),
      )
    val glintBrush =
      Brush.horizontalGradient(
        0.0f to Color.Transparent,
        0.20f to glintColor.copy(alpha = 0.24f),
        0.50f to glintColor.copy(alpha = 0.50f),
        0.80f to glintColor.copy(alpha = 0.24f),
        1.0f to Color.Transparent,
      )
    val r = cornerRadius.toPx()
    val glintTopLeft = Offset(r * 0.45f, 0.5f)
    val glintSize = Size((w - r * 0.9f).coerceAtLeast(1f), 1.1.dp.toPx())
    val glintCorner = CornerRadius(2f, 2f)

    onDrawBehind {
      drawRect(brush = sheenBrush)
      drawRoundRect(
        brush = glintBrush,
        topLeft = glintTopLeft,
        size = glintSize,
        cornerRadius = glintCorner,
      )
    }
  }

/**
 * Compact frosted Liquid Glass pill button or badge with crisp specular border.
 */
@Composable
fun TraomLiquidGlassChip(
  label: String,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  tint: Color = TraomTextPrimary,
  borderAccent: Color = TraomLiquidSpecularBright,
  fillColor: Color = TraomLiquidPillFill,
  onClick: (() -> Unit)? = null,
) {
  val isDark = LocalTraomIsDark.current
  val chipShape = RoundedCornerShape(999.dp)
  val borderBrush =
    remember(borderAccent, isDark) {
      Brush.linearGradient(
        colors = listOf(borderAccent.copy(alpha = 0.62f), TraomLiquidSpecularMuted),
      )
    }
  Surface(
    color = fillColor,
    shape = chipShape,
    border = BorderStroke(1.dp, borderBrush),
    modifier =
      modifier
        .clip(chipShape)
        .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = tint,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
        color = tint,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Modifier adding a cached crisp top-edge liquid light highlight line to any rounded container.
 */
fun Modifier.liquidTopGlint(
  cornerRadius: Dp = 24.dp,
  glintColor: Color = TraomLiquidSpecularBright,
): Modifier =
  this.drawWithCache {
    val r = cornerRadius.toPx()
    val glintBrush =
      Brush.horizontalGradient(
        0.0f to Color.Transparent,
        0.22f to glintColor.copy(alpha = 0.25f),
        0.5f to glintColor.copy(alpha = 0.50f),
        0.78f to glintColor.copy(alpha = 0.25f),
        1.0f to Color.Transparent,
      )
    val topLeft = Offset(r * 0.45f, 0.5f)
    val rectSize = Size((size.width - r * 0.9f).coerceAtLeast(1f), 1.1.dp.toPx())
    val corner = CornerRadius(2f, 2f)

    onDrawWithContent {
      drawContent()
      drawRoundRect(
        brush = glintBrush,
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = corner,
      )
    }
  }
