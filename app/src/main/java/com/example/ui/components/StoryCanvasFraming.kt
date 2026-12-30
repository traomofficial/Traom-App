package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val STORY_MIN_ZOOM = 0.5f
const val STORY_MAX_ZOOM = 4.0f
const val STORY_ZOOM_STEP = 0.2f
const val STORY_OVERLAY_MIN_SCALE = 0.55f
const val STORY_OVERLAY_MAX_SCALE = 2.6f

enum class StoryColorFilter(val label: String) {
  NORMAL("Normal"),
  WARM("Warm"),
  VIVID("Vivid"),
  MOODY("Moody"),
  VINTAGE("Vintage"),
  BW("B&W");

  fun matrixValues(): FloatArray? =
    when (this) {
      NORMAL -> null
      WARM ->
        floatArrayOf(
          1.12f, 0f, 0f, 0f, 10f,
          0f, 1.04f, 0f, 0f, 4f,
          0f, 0f, 0.88f, 0f, -6f,
          0f, 0f, 0f, 1f, 0f,
        )
      VIVID ->
        floatArrayOf(
          1.22f, -0.08f, -0.04f, 0f, 4f,
          -0.06f, 1.20f, -0.04f, 0f, 4f,
          -0.04f, -0.08f, 1.24f, 0f, 6f,
          0f, 0f, 0f, 1f, 0f,
        )
      MOODY ->
        floatArrayOf(
          0.90f, 0.04f, 0.04f, 0f, -10f,
          0.02f, 0.92f, 0.06f, 0f, -8f,
          0.04f, 0.06f, 1.04f, 0f, 4f,
          0f, 0f, 0f, 1f, 0f,
        )
      VINTAGE ->
        floatArrayOf(
          1.06f, 0.16f, 0.06f, 0f, 8f,
          0.08f, 0.96f, 0.06f, 0f, 4f,
          0.04f, 0.10f, 0.78f, 0f, 6f,
          0f, 0f, 0f, 1f, 0f,
        )
      BW ->
        floatArrayOf(
          0.33f, 0.59f, 0.11f, 0f, -4f,
          0.33f, 0.59f, 0.11f, 0f, -4f,
          0.33f, 0.59f, 0.11f, 0f, -4f,
          0f, 0f, 0f, 1f, 0f,
        )
    }

  fun toComposeColorFilter(): ColorFilter? =
    matrixValues()?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
}

enum class StoryTextStyle(val label: String) {
  CLEAN("Classic"),
  SOLID("Fill"),
  FROSTED("Glass"),
  NEON("Glow");

  fun next(): StoryTextStyle {
    val all = entries
    return all[(ordinal + 1) % all.size]
  }
}

data class StoryTextOverlay(
  val id: String,
  val text: String,
  val colorArgb: Int = 0xFFFFFFFF.toInt(),
  val style: StoryTextStyle = StoryTextStyle.CLEAN,
  val offsetX: Float = 0f,
  val offsetY: Float = 0f,
  val scale: Float = 1f,
  val rotationDeg: Float = 0f,
)

data class StoryBakedLocationSticker(
  val text: String,
  val offsetX: Float = 0f,
  val offsetY: Float = 0f,
  val scale: Float = 1f,
  val rotationDeg: Float = 0f,
)

data class StoryCanvasOffset(
  val x: Float,
  val y: Float,
)

fun clampStoryZoom(scale: Float): Float = scale.coerceIn(STORY_MIN_ZOOM, STORY_MAX_ZOOM)

fun clampStoryOverlayScale(scale: Float): Float =
  scale.coerceIn(STORY_OVERLAY_MIN_SCALE, STORY_OVERLAY_MAX_SCALE)

fun snapStoryRotationDeg(rawDeg: Float): Float {
  var normalized = rawDeg % 360f
  if (normalized > 180f) normalized -= 360f
  if (normalized < -180f) normalized += 360f
  return if (abs(normalized) <= 2.5f) 0f else normalized
}

fun isInStoryTrashZone(
  offsetY: Float,
  canvasHeightPx: Float,
): Boolean {
  if (canvasHeightPx <= 0f) return false
  // Overlay center starts at canvas center (offsetY == 0f); bottom trash target sits near +0.34..+0.5 of height
  return offsetY >= canvasHeightPx * 0.31f
}

fun stepStoryZoomIn(currentScale: Float): Float = clampStoryZoom(currentScale + STORY_ZOOM_STEP)

fun stepStoryZoomOut(currentScale: Float): Float = clampStoryZoom(currentScale - STORY_ZOOM_STEP)

fun computeStoryFillScale(
  imageWidth: Float,
  imageHeight: Float,
  canvasWidth: Float,
  canvasHeight: Float,
): Float {
  if (imageWidth <= 0f || imageHeight <= 0f || canvasWidth <= 0f || canvasHeight <= 0f) {
    return 1.5f
  }
  val fitScale = min(canvasWidth / imageWidth, canvasHeight / imageHeight)
  val cropScale = max(canvasWidth / imageWidth, canvasHeight / imageHeight)
  if (fitScale <= 0f) return 1.5f
  val fillMultiplier = cropScale / fitScale
  return if (fillMultiplier < 1.06f) 1.5f else clampStoryZoom(fillMultiplier)
}

fun clampStoryCanvasOffset(
  offsetX: Float,
  offsetY: Float,
  scale: Float,
  imageWidth: Float,
  imageHeight: Float,
  canvasWidth: Float,
  canvasHeight: Float,
): StoryCanvasOffset {
  if (canvasWidth <= 0f || canvasHeight <= 0f) return StoryCanvasOffset(0f, 0f)
  val safeW = if (imageWidth > 0f) imageWidth else canvasWidth
  val safeH = if (imageHeight > 0f) imageHeight else canvasHeight
  val fitScale = min(canvasWidth / safeW, canvasHeight / safeH)
  val scaledW = safeW * fitScale * scale
  val scaledH = safeH * fitScale * scale
  val maxOffsetX = max(abs(scaledW - canvasWidth) / 2f, canvasWidth * 0.30f)
  val maxOffsetY = max(abs(scaledH - canvasHeight) / 2f, canvasHeight * 0.30f)
  return StoryCanvasOffset(
    x = offsetX.coerceIn(-maxOffsetX, maxOffsetX),
    y = offsetY.coerceIn(-maxOffsetY, maxOffsetY),
  )
}

fun hasCustomStoryFraming(
  scale: Float,
  offsetX: Float,
  offsetY: Float,
  rotationDeg: Float = 0f,
  colorFilter: StoryColorFilter = StoryColorFilter.NORMAL,
  hasTextOverlays: Boolean = false,
  hasLocationSticker: Boolean = false,
): Boolean =
  abs(scale - 1f) > 0.01f ||
    abs(offsetX) > 1.5f ||
    abs(offsetY) > 1.5f ||
    abs(rotationDeg) > 0.5f ||
    colorFilter != StoryColorFilter.NORMAL ||
    hasTextOverlays ||
    hasLocationSticker

fun formatStoryZoomPercent(scale: Float): String = "${(clampStoryZoom(scale) * 100f).roundToInt()}%"

fun extractStoryBackdropColors(bitmap: Bitmap): Pair<Int, Int> {
  val w = bitmap.width
  val h = bitmap.height
  if (w <= 0 || h <= 0) return 0xFF141418.toInt() to 0xFF070709.toInt()
  val topColor = sampleRegionAverageDarkened(bitmap, 0, (h * 0.25f).toInt().coerceAtLeast(1))
  val bottomStart = (h * 0.75f).toInt().coerceIn(0, (h - 1).coerceAtLeast(0))
  val bottomColor = sampleRegionAverageDarkened(bitmap, bottomStart, h)
  return topColor to bottomColor
}

private fun sampleRegionAverageDarkened(
  bitmap: Bitmap,
  yStart: Int,
  yEnd: Int,
): Int {
  val w = bitmap.width
  val safeEnd = yEnd.coerceIn(yStart + 1, bitmap.height)
  val xStep = (w / 10).coerceAtLeast(1)
  val yStep = ((safeEnd - yStart) / 6).coerceAtLeast(1)
  var rSum = 0L
  var gSum = 0L
  var bSum = 0L
  var count = 0L
  var y = yStart
  while (y < safeEnd) {
    var x = 0
    while (x < w) {
      val pixel = bitmap.getPixel(x, y)
      rSum += (pixel shr 16) and 0xFF
      gSum += (pixel shr 8) and 0xFF
      bSum += pixel and 0xFF
      count++
      x += xStep
    }
    y += yStep
  }
  if (count == 0L) return 0xFF121216.toInt()
  // Blend toward deep obsidian (38% photo color + 62% dark studio tone) like Instagram Stories
  val r = ((rSum / count) * 0.38f + 12f * 0.62f).roundToInt().coerceIn(8, 120)
  val g = ((gSum / count) * 0.38f + 12f * 0.62f).roundToInt().coerceIn(8, 120)
  val b = ((bSum / count) * 0.38f + 16f * 0.62f).roundToInt().coerceIn(10, 130)
  return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

@Composable
fun rememberStoryBackdropColors(imageBitmap: ImageBitmap?): Pair<Color, Color> {
  val defaultColors = Color(0xFF141418) to Color(0xFF070709)
  val colors by
    produceState(initialValue = defaultColors, key1 = imageBitmap) {
      if (imageBitmap == null) {
        value = defaultColors
      } else {
        value =
          withContext(Dispatchers.Default) {
            runCatching {
              val (topArgb, bottomArgb) = extractStoryBackdropColors(imageBitmap.asAndroidBitmap())
              Color(topArgb) to Color(bottomArgb)
            }.getOrDefault(defaultColors)
          }
      }
    }
  return colors
}

private fun isLightArgb(argb: Int): Boolean {
  val r = (argb shr 16) and 0xFF
  val g = (argb shr 8) and 0xFF
  val b = argb and 0xFF
  val luminance = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
  return luminance > 0.62f
}

/**
 * Renders the user's exact Instagram-style story canvas framing (zoom, pan, 2-finger rotation,
 * photo color filter, draggable Aa text overlays, location sticker, and ambient backdrop)
 * into a crisp portrait JPEG encoded as Base64.
 */
fun renderFramedStoryPhotoBase64(
  sourceBase64: String,
  scale: Float,
  offsetX: Float,
  offsetY: Float,
  canvasWidthPx: Float,
  canvasHeightPx: Float,
  rotationDeg: Float = 0f,
  colorFilter: StoryColorFilter = StoryColorFilter.NORMAL,
  textOverlays: List<StoryTextOverlay> = emptyList(),
  bakedLocationSticker: StoryBakedLocationSticker? = null,
  maxOutputHeight: Int = 1920,
): String? =
  runCatching {
    if (sourceBase64.isBlank()) return@runCatching null
    val rawBytes = Base64.decode(sourceBase64, Base64.DEFAULT)
    val srcBitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
      ?: return@runCatching null

    try {
      val aspect =
        if (canvasWidthPx > 0f && canvasHeightPx > 0f) {
          (canvasWidthPx / canvasHeightPx).coerceIn(0.42f, 0.75f)
        } else {
          9f / 16f
        }
      val outH = maxOutputHeight.coerceIn(1080, 2160)
      val outW = (outH * aspect).roundToInt().coerceIn(540, 1440)

      val outputBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
      try {
        val canvas = Canvas(outputBitmap)
        val (topColor, bottomColor) = extractStoryBackdropColors(srcBitmap)
        val bgPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader =
              LinearGradient(
                0f,
                0f,
                0f,
                outH.toFloat(),
                topColor,
                bottomColor,
                Shader.TileMode.CLAMP,
              )
          }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), bgPaint)

        val clampedScale = clampStoryZoom(scale)
        val fitScale = min(outW.toFloat() / srcBitmap.width.toFloat(), outH.toFloat() / srcBitmap.height.toFloat())
        val drawW = srcBitmap.width.toFloat() * fitScale * clampedScale
        val drawH = srcBitmap.height.toFloat() * fitScale * clampedScale
        val normOffsetX = if (canvasWidthPx > 0f) (offsetX / canvasWidthPx) * outW.toFloat() else 0f
        val normOffsetY = if (canvasHeightPx > 0f) (offsetY / canvasHeightPx) * outH.toFloat() else 0f
        val cx = outW.toFloat() / 2f + normOffsetX
        val cy = outH.toFloat() / 2f + normOffsetY
        val destRect = RectF(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f)

        val imgPaint =
          Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter.matrixValues()?.let { values ->
              this.colorFilter = ColorMatrixColorFilter(AndroidColorMatrix(values))
            }
          }
        canvas.save()
        if (abs(rotationDeg) > 0.25f) {
          canvas.rotate(rotationDeg, cx, cy)
        }
        canvas.drawBitmap(srcBitmap, null, destRect, imgPaint)
        canvas.restore()

        val canvasToOutX = if (canvasWidthPx > 0f) outW.toFloat() / canvasWidthPx else 1f
        val canvasToOutY = if (canvasHeightPx > 0f) outH.toFloat() / canvasHeightPx else 1f
        val baseTextSize = outW * 0.068f

        // Bake draggable Aa text overlays at their exact position, scale, and rotation
        textOverlays.forEach { overlay ->
          val cleanText = overlay.text.trim()
          if (cleanText.isEmpty()) return@forEach
          val ox = outW / 2f + overlay.offsetX * canvasToOutX
          val oy = outH / 2f + overlay.offsetY * canvasToOutY
          val overlayScale = clampStoryOverlayScale(overlay.scale)
          val textLines = cleanText.split("\n").filter { it.isNotBlank() }.ifEmpty { listOf(cleanText) }

          val textPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
              textAlign = Paint.Align.CENTER
              textSize = baseTextSize * overlayScale
              typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
              color =
                when (overlay.style) {
                  StoryTextStyle.SOLID ->
                    if (isLightArgb(overlay.colorArgb)) 0xFF121216.toInt() else 0xFFFFFFFF.toInt()
                  else -> overlay.colorArgb
                }
              if (overlay.style == StoryTextStyle.CLEAN) {
                setShadowLayer(12f * overlayScale, 0f, 3f * overlayScale, 0xCC000000.toInt())
              } else if (overlay.style == StoryTextStyle.NEON) {
                setShadowLayer(22f * overlayScale, 0f, 0f, overlay.colorArgb)
              }
            }

          val fm = textPaint.fontMetrics
          val lineHeight = (fm.descent - fm.ascent) * 1.18f
          val maxLineWidth = textLines.maxOfOrNull { textPaint.measureText(it) } ?: 0f
          val blockHeight = lineHeight * textLines.size
          val padX = outW * 0.045f * overlayScale
          val padY = outW * 0.022f * overlayScale

          canvas.save()
          canvas.translate(ox, oy)
          if (abs(overlay.rotationDeg) > 0.25f) {
            canvas.rotate(overlay.rotationDeg)
          }
          if (overlay.style == StoryTextStyle.SOLID || overlay.style == StoryTextStyle.FROSTED) {
            val pillRect =
              RectF(
                -maxLineWidth / 2f - padX,
                -blockHeight / 2f - padY,
                maxLineWidth / 2f + padX,
                blockHeight / 2f + padY,
              )
            val corner = outW * 0.032f * overlayScale
            val pillPaint =
              Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color =
                  if (overlay.style == StoryTextStyle.SOLID) overlay.colorArgb
                  else 0xB814141A.toInt()
              }
            canvas.drawRoundRect(pillRect, corner, corner, pillPaint)
            if (overlay.style == StoryTextStyle.FROSTED) {
              val borderPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                  style = Paint.Style.STROKE
                  strokeWidth = 2.5f * overlayScale
                  color = 0x55FFFFFF
                }
              canvas.drawRoundRect(pillRect, corner, corner, borderPaint)
            }
          }
          val firstBaseline = -blockHeight / 2f - fm.ascent + (lineHeight - (fm.descent - fm.ascent)) / 2f
          textLines.forEachIndexed { idx, line ->
            canvas.drawText(line, 0f, firstBaseline + idx * lineHeight, textPaint)
          }
          canvas.restore()
        }

        // Bake draggable Location sticker if placed on the canvas
        bakedLocationSticker?.takeIf { it.text.isNotBlank() }?.let { loc ->
          val lx = outW / 2f + loc.offsetX * canvasToOutX
          val ly = outH / 2f + loc.offsetY * canvasToOutY
          val locScale = clampStoryOverlayScale(loc.scale)
          val label = "📍 ${loc.text.trim().uppercase()}"
          val locPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
              textAlign = Paint.Align.CENTER
              textSize = outW * 0.038f * locScale
              typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
              color = 0xFFFFFFFF.toInt()
            }
          val fm = locPaint.fontMetrics
          val textW = locPaint.measureText(label)
          val textH = fm.descent - fm.ascent
          val padX = outW * 0.036f * locScale
          val padY = outW * 0.020f * locScale
          val pillRect = RectF(-textW / 2f - padX, -textH / 2f - padY, textW / 2f + padX, textH / 2f + padY)
          val corner = (textH + padY * 2f) * 0.45f

          canvas.save()
          canvas.translate(lx, ly)
          if (abs(loc.rotationDeg) > 0.25f) {
            canvas.rotate(loc.rotationDeg)
          }
          val bgLocPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xC8141418.toInt() }
          val borderLocPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
              style = Paint.Style.STROKE
              strokeWidth = 2.6f * locScale
              color = 0xFFD4AF37.toInt()
            }
          canvas.drawRoundRect(pillRect, corner, corner, bgLocPaint)
          canvas.drawRoundRect(pillRect, corner, corner, borderLocPaint)
          canvas.drawText(label, 0f, -(fm.ascent + fm.descent) / 2f, locPaint)
          canvas.restore()
        }

        bitmapToBase64(
          bitmap = outputBitmap,
          maxDimension = 1920,
          quality = 94,
          maxBase64Chars = 680_000,
        )
      } finally {
        outputBitmap.recycle()
      }
    } finally {
      srcBitmap.recycle()
    }
  }.getOrNull()
