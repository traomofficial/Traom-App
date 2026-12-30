package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Matches ProfileHeroCard banner proportion (full card width x 138.dp height). */
internal const val COVER_BANNER_ASPECT_RATIO = 2.55f
internal const val COVER_MIN_ZOOM = 1.0f
internal const val COVER_MAX_ZOOM = 3.2f

internal data class CoverCropBounds(
  val left: Int,
  val top: Int,
  val right: Int,
  val bottom: Int,
) {
  val width: Int get() = (right - left).coerceAtLeast(1)
  val height: Int get() = (bottom - top).coerceAtLeast(1)
}

/**
 * Computes maximum pan translation (in frame pixels) for each axis so the positioned cover photo
 * always fills 100% of the banner frame with zero empty borders.
 */
internal fun computeCoverMaxPanOffsets(
  imageWidth: Float,
  imageHeight: Float,
  frameWidth: Float,
  frameHeight: Float,
  zoom: Float,
): Pair<Float, Float> {
  if (imageWidth <= 0f || imageHeight <= 0f || frameWidth <= 0f || frameHeight <= 0f) {
    return 0f to 0f
  }
  val safeZoom = zoom.coerceIn(COVER_MIN_ZOOM, COVER_MAX_ZOOM)
  val baseScale = max(frameWidth / imageWidth, frameHeight / imageHeight)
  val totalScale = baseScale * safeZoom
  val displayedW = imageWidth * totalScale
  val displayedH = imageHeight * totalScale
  val maxX = ((displayedW - frameWidth) / 2f).coerceAtLeast(0f)
  val maxY = ((displayedH - frameHeight) / 2f).coerceAtLeast(0f)
  return maxX to maxY
}

internal fun clampCoverPanOffset(
  offsetX: Float,
  offsetY: Float,
  imageWidth: Float,
  imageHeight: Float,
  frameWidth: Float,
  frameHeight: Float,
  zoom: Float,
): Pair<Float, Float> {
  val (maxX, maxY) = computeCoverMaxPanOffsets(imageWidth, imageHeight, frameWidth, frameHeight, zoom)
  return offsetX.coerceIn(-maxX, maxX) to offsetY.coerceIn(-maxY, maxY)
}

/**
 * Maps the visible cover preview window (zoom + pan in frame px) back to exact source bitmap
 * pixel coordinates so the saved cover matches the preview frame pixel-for-pixel.
 */
internal fun computeCoverCropBounds(
  imageWidth: Int,
  imageHeight: Int,
  frameWidth: Float,
  frameHeight: Float,
  zoom: Float,
  offsetX: Float,
  offsetY: Float,
): CoverCropBounds {
  if (imageWidth <= 0 || imageHeight <= 0) return CoverCropBounds(0, 0, 1, 1)
  val safeFrameW = frameWidth.coerceAtLeast(1f)
  val safeFrameH = frameHeight.coerceAtLeast(1f)
  val safeZoom = zoom.coerceIn(COVER_MIN_ZOOM, COVER_MAX_ZOOM)
  val imgW = imageWidth.toFloat()
  val imgH = imageHeight.toFloat()
  val baseScale = max(safeFrameW / imgW, safeFrameH / imgH)
  val totalScale = baseScale * safeZoom
  val (clampedX, clampedY) =
    clampCoverPanOffset(offsetX, offsetY, imgW, imgH, safeFrameW, safeFrameH, safeZoom)

  val cropW = (safeFrameW / totalScale).coerceAtMost(imgW)
  val cropH = (safeFrameH / totalScale).coerceAtMost(imgH)
  val leftF = ((imgW - cropW) / 2f - (clampedX / totalScale)).coerceIn(0f, (imgW - cropW).coerceAtLeast(0f))
  val topF = ((imgH - cropH) / 2f - (clampedY / totalScale)).coerceIn(0f, (imgH - cropH).coerceAtLeast(0f))

  val left = leftF.roundToInt().coerceIn(0, imageWidth - 1)
  val top = topF.roundToInt().coerceIn(0, imageHeight - 1)
  val right = (leftF + cropW).roundToInt().coerceIn(left + 1, imageWidth)
  val bottom = (topF + cropH).roundToInt().coerceIn(top + 1, imageHeight)
  return CoverCropBounds(left = left, top = top, right = right, bottom = bottom)
}

internal fun bakePositionedCoverBitmap(
  source: Bitmap,
  frameWidth: Float,
  frameHeight: Float,
  zoom: Float,
  offsetX: Float,
  offsetY: Float,
  outputWidth: Int = 900,
): Bitmap {
  val bounds =
    computeCoverCropBounds(
      imageWidth = source.width,
      imageHeight = source.height,
      frameWidth = frameWidth,
      frameHeight = frameHeight,
      zoom = zoom,
      offsetX = offsetX,
      offsetY = offsetY,
    )
  val targetW = outputWidth.coerceIn(320, 1080)
  val aspect = (frameWidth / frameHeight.coerceAtLeast(1f)).coerceIn(1.5f, 3.5f)
  val targetH = (targetW / aspect).roundToInt().coerceAtLeast(120)
  val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(output)
  val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
  val srcRect = Rect(bounds.left, bounds.top, bounds.right, bounds.bottom)
  val dstRect = Rect(0, 0, targetW, targetH)
  canvas.drawBitmap(source, srcRect, dstRect, paint)
  return output
}

@Composable
fun CoverPhotoPositionDialog(
  sourceBitmap: Bitmap,
  onDismiss: () -> Unit,
  onChangePhoto: () -> Unit,
  onSaveEncodedCover: (String) -> Unit,
) {
  val scope = rememberCoroutineScope()
  val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }
  val imgW = sourceBitmap.width.toFloat().coerceAtLeast(1f)
  val imgH = sourceBitmap.height.toFloat().coerceAtLeast(1f)

  var zoom by remember(sourceBitmap) { mutableFloatStateOf(1.0f) }
  var offsetX by remember(sourceBitmap) { mutableFloatStateOf(0f) }
  var offsetY by remember(sourceBitmap) { mutableFloatStateOf(0f) }
  var isSaving by remember { mutableStateOf(false) }
  var lastFrameW by remember { mutableFloatStateOf(900f) }
  var lastFrameH by remember { mutableFloatStateOf(900f / COVER_BANNER_ASPECT_RATIO) }

  Dialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
      modifier = Modifier.traomDialogModifier().testTag("cover_photo_position_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(TraomGoldSoft)
                  .border(1.dp, TraomGold.copy(alpha = 0.55f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.OpenWith,
                contentDescription = null,
                tint = TraomGold,
                modifier = Modifier.size(19.dp),
              )
            }
            Column {
              Text(
                text = "Position Cover Photo",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = "Drag or pinch to frame your banner",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
          }
          IconButton(
            onClick = { if (!isSaving) onDismiss() },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("cover_editor_close_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close cover editor",
              tint = TraomTextSecondary,
            )
          }
        }

        // Interactive Banner Frame Preview (exact aspect ratio of ProfileHeroCard)
        BoxWithConstraints(
          modifier =
            Modifier.fillMaxWidth()
              .aspectRatio(COVER_BANNER_ASPECT_RATIO)
              .clip(RoundedCornerShape(18.dp))
              .background(Color.Black)
              .border(1.5.dp, TraomGold, RoundedCornerShape(18.dp))
              .clipToBounds()
              .testTag("cover_editor_preview_frame"),
          contentAlignment = Alignment.Center,
        ) {
          val density = LocalDensity.current
          val frameW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
          val frameH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
          lastFrameW = frameW
          lastFrameH = frameH

          val baseScale = max(frameW / imgW, frameH / imgH)
          val baseWidthDp = with(density) { (imgW * baseScale).toDp() }
          val baseHeightDp = with(density) { (imgH * baseScale).toDp() }
          val (clampedX, clampedY) =
            clampCoverPanOffset(offsetX, offsetY, imgW, imgH, frameW, frameH, zoom)

          Box(
            modifier =
              Modifier.fillMaxSize()
                .pointerInput(sourceBitmap, frameW, frameH) {
                  detectTransformGestures { _, pan, gestureZoom, _ ->
                    val nextZoom = (zoom * gestureZoom).coerceIn(COVER_MIN_ZOOM, COVER_MAX_ZOOM)
                    val (nx, ny) =
                      clampCoverPanOffset(
                        offsetX = offsetX + pan.x,
                        offsetY = offsetY + pan.y,
                        imageWidth = imgW,
                        imageHeight = imgH,
                        frameWidth = frameW,
                        frameHeight = frameH,
                        zoom = nextZoom,
                      )
                    zoom = nextZoom
                    offsetX = nx
                    offsetY = ny
                  }
                },
            contentAlignment = Alignment.Center,
          ) {
            Image(
              bitmap = imageBitmap,
              contentDescription = "Drag to position cover photo",
              contentScale = ContentScale.FillBounds,
              modifier =
                Modifier.requiredSize(baseWidthDp, baseHeightDp)
                  .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = clampedX
                    translationY = clampedY
                  },
            )

            // Subtle luxury bottom gradient preview matching profile card
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors =
                        listOf(
                          Color.Black.copy(alpha = 0.22f),
                          Color.Transparent,
                          Color.Black.copy(alpha = 0.42f),
                        ),
                    ),
                  ),
            )

            // Subtle Rule-of-Thirds Framing Guide
            Canvas(modifier = Modifier.fillMaxSize()) {
              val gridColor = Color.White.copy(alpha = 0.22f)
              val stroke = 1.dp.toPx()
              drawLine(gridColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), stroke)
              drawLine(gridColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), stroke)
              drawLine(gridColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), stroke)
              drawLine(gridColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), stroke)
            }

            // Ghost Profile Avatar Indicator (shows where DP overlaps bottom-left)
            Box(
              modifier =
                Modifier.align(Alignment.BottomStart)
                  .padding(start = 12.dp, bottom = 6.dp)
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(TraomBackground.copy(alpha = 0.50f))
                  .border(1.2.dp, TraomGold.copy(alpha = 0.75f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "DP",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
            }

            // Center drag hint pill
            Surface(
              color = Color.Black.copy(alpha = 0.55f),
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.22f)),
              modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            ) {
              Text(
                text = "${(zoom * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }

        // Quick Position Presets (Top / Center / Bottom / Reset)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val (_, maxY) = computeCoverMaxPanOffsets(imgW, imgH, lastFrameW, lastFrameH, zoom)
          CoverPresetChip(
            label = "Top",
            selected = maxY > 1f && offsetY >= maxY - 2f,
            modifier = Modifier.weight(1f).testTag("cover_preset_top"),
            onClick = { offsetY = maxY },
          )
          CoverPresetChip(
            label = "Center",
            selected = offsetX in -2f..2f && offsetY in -2f..2f,
            modifier = Modifier.weight(1f).testTag("cover_preset_center"),
            onClick = {
              offsetX = 0f
              offsetY = 0f
            },
          )
          CoverPresetChip(
            label = "Bottom",
            selected = maxY > 1f && offsetY <= -maxY + 2f,
            modifier = Modifier.weight(1f).testTag("cover_preset_bottom"),
            onClick = { offsetY = -maxY },
          )
          Surface(
            onClick = {
              zoom = 1.0f
              offsetX = 0f
              offsetY = 0f
            },
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, TraomBorder),
            modifier = Modifier.height(34.dp).testTag("cover_preset_reset"),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "Reset cover position",
                tint = TraomGold,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }

        // Smooth Zoom Control Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          IconButton(
            onClick = {
              val nextZoom = (zoom - 0.2f).coerceIn(COVER_MIN_ZOOM, COVER_MAX_ZOOM)
              val (nx, ny) = clampCoverPanOffset(offsetX, offsetY, imgW, imgH, lastFrameW, lastFrameH, nextZoom)
              zoom = nextZoom
              offsetX = nx
              offsetY = ny
            },
            modifier = Modifier.size(36.dp).testTag("cover_zoom_out_button"),
          ) {
            Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = TraomTextSecondary, modifier = Modifier.size(18.dp))
          }
          Slider(
            value = zoom,
            onValueChange = { nextZoom ->
              val safeZ = nextZoom.coerceIn(COVER_MIN_ZOOM, COVER_MAX_ZOOM)
              val (nx, ny) = clampCoverPanOffset(offsetX, offsetY, imgW, imgH, lastFrameW, lastFrameH, safeZ)
              zoom = safeZ
              offsetX = nx
              offsetY = ny
            },
            valueRange = COVER_MIN_ZOOM..COVER_MAX_ZOOM,
            colors =
              SliderDefaults.colors(
                thumbColor = TraomGold,
                activeTrackColor = TraomGold,
                inactiveTrackColor = TraomBorder,
              ),
            modifier = Modifier.weight(1f).testTag("cover_zoom_slider"),
          )
          IconButton(
            onClick = {
              val nextZoom = (zoom + 0.2f).coerceIn(COVER_MIN_ZOOM, COVER_MAX_ZOOM)
              val (nx, ny) = clampCoverPanOffset(offsetX, offsetY, imgW, imgH, lastFrameW, lastFrameH, nextZoom)
              zoom = nextZoom
              offsetX = nx
              offsetY = ny
            },
            modifier = Modifier.size(36.dp).testTag("cover_zoom_in_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = TraomGold, modifier = Modifier.size(18.dp))
          }
        }

        // Actions: Change Photo + Save Cover
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onChangePhoto,
            enabled = !isSaving,
            border = BorderStroke(1.dp, TraomBorder),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("cover_editor_change_photo_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.PhotoLibrary,
              contentDescription = null,
              tint = TraomGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Change",
              color = TraomTextPrimary,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            )
          }
          Button(
            onClick = {
              if (isSaving) return@Button
              isSaving = true
              scope.launch {
                val encoded =
                  withContext(Dispatchers.Default) {
                    val baked =
                      bakePositionedCoverBitmap(
                        source = sourceBitmap,
                        frameWidth = lastFrameW,
                        frameHeight = lastFrameH,
                        zoom = zoom,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        outputWidth = 840,
                      )
                    bitmapToBase64(
                      bitmap = baked,
                      maxDimension = 840,
                      quality = 76,
                      maxBase64Chars = 75_000,
                    )
                  }
                isSaving = false
                if (encoded.isNotBlank() && encoded.length <= 175_000) {
                  onSaveEncodedCover(encoded)
                }
              }
            },
            enabled = !isSaving,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.weight(1.3f).height(48.dp).testTag("cover_editor_save_button"),
          ) {
            if (isSaving) {
              CircularProgressIndicator(
                color = TraomOnGold,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Save Cover",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CoverPresetChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color = if (selected) TraomGoldSoft else TraomSurfaceElevated,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
    modifier = modifier.height(34.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        ),
        color = if (selected) TraomGold else TraomTextSecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}

internal fun bakePositionedCircleBitmap(
  source: Bitmap,
  frameWidth: Float,
  frameHeight: Float,
  zoom: Float,
  offsetX: Float,
  offsetY: Float,
  outputSize: Int = 512,
): Bitmap {
  val bounds =
    computeCoverCropBounds(
      imageWidth = source.width,
      imageHeight = source.height,
      frameWidth = frameWidth,
      frameHeight = frameHeight,
      zoom = zoom,
      offsetX = offsetX,
      offsetY = offsetY,
    )
  val targetSize = outputSize.coerceIn(256, 720)
  val output = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(output)
  val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
  val srcRect = Rect(bounds.left, bounds.top, bounds.right, bounds.bottom)
  val dstRect = Rect(0, 0, targetSize, targetSize)
  canvas.drawBitmap(source, srcRect, dstRect, paint)
  return output
}

@Composable
fun CirclePhotoPositionDialog(
  sourceBitmap: Bitmap,
  title: String = "Position Profile Photo",
  subtitle: String = "Drag or pinch to frame your circular DP",
  saveLabel: String = "Save Photo",
  onDismiss: () -> Unit,
  onChangePhoto: () -> Unit,
  onSaveEncodedPhoto: (String) -> Unit,
) {
  val scope = rememberCoroutineScope()
  val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }
  val imgW = sourceBitmap.width.toFloat().coerceAtLeast(1f)
  val imgH = sourceBitmap.height.toFloat().coerceAtLeast(1f)

  var zoom by remember(sourceBitmap) { mutableFloatStateOf(1.0f) }
  var offsetX by remember(sourceBitmap) { mutableFloatStateOf(0f) }
  var offsetY by remember(sourceBitmap) { mutableFloatStateOf(0f) }
  var isSaving by remember { mutableStateOf(false) }
  var lastFrameSize by remember { mutableFloatStateOf(512f) }

  Dialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
      modifier = Modifier.traomDialogModifier().testTag("circle_photo_position_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(TraomGoldSoft)
                  .border(1.dp, TraomGold.copy(alpha = 0.55f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.OpenWith,
                contentDescription = null,
                tint = TraomGold,
                modifier = Modifier.size(19.dp),
              )
            }
            Column {
              Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
          }
          IconButton(
            onClick = { if (!isSaving) onDismiss() },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("circle_editor_close_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close photo editor",
              tint = TraomTextSecondary,
            )
          }
        }

        // Interactive 1:1 Circular DP Frame Preview
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          BoxWithConstraints(
            modifier =
              Modifier.fillMaxWidth(0.78f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.Black)
                .border(1.2.dp, TraomBorder, RoundedCornerShape(22.dp))
                .clipToBounds()
                .testTag("circle_editor_preview_frame"),
            contentAlignment = Alignment.Center,
          ) {
            val density = LocalDensity.current
            val frameSize = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            lastFrameSize = frameSize

            val baseScale = max(frameSize / imgW, frameSize / imgH)
            val baseWidthDp = with(density) { (imgW * baseScale).toDp() }
            val baseHeightDp = with(density) { (imgH * baseScale).toDp() }
            val (clampedX, clampedY) =
              clampCoverPanOffset(offsetX, offsetY, imgW, imgH, frameSize, frameSize, zoom)

            Box(
              modifier =
                Modifier.fillMaxSize()
                  .pointerInput(sourceBitmap, frameSize) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                      val nextZoom = (zoom * gestureZoom).coerceIn(COVER_MIN_ZOOM, COVER_MAX_ZOOM)
                      val (nx, ny) =
                        clampCoverPanOffset(
                          offsetX = offsetX + pan.x,
                          offsetY = offsetY + pan.y,
                          imageWidth = imgW,
                          imageHeight = imgH,
                          frameWidth = frameSize,
                          frameHeight = frameSize,
                          zoom = nextZoom,
                        )
                      zoom = nextZoom
                      offsetX = nx
                      offsetY = ny
                    }
                  },
              contentAlignment = Alignment.Center,
            ) {
              Image(
                bitmap = imageBitmap,
                contentDescription = "Drag to position circular photo",
                contentScale = ContentScale.FillBounds,
                modifier =
                  Modifier.requiredSize(baseWidthDp, baseHeightDp)
                    .graphicsLayer {
                      scaleX = zoom
                      scaleY = zoom
                      translationX = clampedX
                      translationY = clampedY
                    },
              )

              // Circular mask scrim & gold avatar ring preview
              Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val maskPath =
                  androidx.compose.ui.graphics.Path().apply {
                    addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                    addOval(
                      androidx.compose.ui.geometry.Rect(
                        center.x - radius,
                        center.y - radius,
                        center.x + radius,
                        center.y + radius,
                      )
                    )
                    fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                  }
                drawPath(path = maskPath, color = Color.Black.copy(alpha = 0.62f))

                // Subtle crosshair guide inside circle
                val guide = Color.White.copy(alpha = 0.22f)
                drawLine(guide, Offset(center.x, 12.dp.toPx()), Offset(center.x, size.height - 12.dp.toPx()), 0.8.dp.toPx())
                drawLine(guide, Offset(12.dp.toPx(), center.y), Offset(size.width - 12.dp.toPx(), center.y), 0.8.dp.toPx())

                // Gold circular frame border
                drawCircle(
                  color = TraomGold,
                  radius = radius - 1.dp.toPx(),
                  center = center,
                  style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                )
              }

              Surface(
                color = Color.Black.copy(alpha = 0.58f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
              ) {
                Text(
                  text = "${(zoom * 100).roundToInt()}%",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }
        }

        // Quick Presets (Center + Reset)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CoverPresetChip(
            label = "Center Face",
            selected = offsetX in -2f..2f && offsetY in -2f..2f,
            modifier = Modifier.weight(1f).testTag("circle_preset_center"),
            onClick = {
              offsetX = 0f
              offsetY = 0f
            },
          )
          CoverPresetChip(
            label = "Reset Zoom",
            selected = zoom <= 1.01f && offsetX in -2f..2f && offsetY in -2f..2f,
            modifier = Modifier.weight(1f).testTag("circle_preset_reset"),
            onClick = {
              zoom = 1.0f
              offsetX = 0f
              offsetY = 0f
            },
          )
        }

        // Smooth Zoom Control Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          IconButton(
            onClick = {
              val nextZoom = (zoom - 0.2f).coerceIn(COVER_MIN_ZOOM, COVER_MAX_ZOOM)
              val (nx, ny) = clampCoverPanOffset(offsetX, offsetY, imgW, imgH, lastFrameSize, lastFrameSize, nextZoom)
              zoom = nextZoom
              offsetX = nx
              offsetY = ny
            },
            modifier = Modifier.size(36.dp).testTag("circle_zoom_out_button"),
          ) {
            Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = TraomTextSecondary, modifier = Modifier.size(18.dp))
          }
          Slider(
            value = zoom,
            onValueChange = { nextZoom ->
              val safeZ = nextZoom.coerceIn(COVER_MIN_ZOOM, COVER_MAX_ZOOM)
              val (nx, ny) = clampCoverPanOffset(offsetX, offsetY, imgW, imgH, lastFrameSize, lastFrameSize, safeZ)
              zoom = safeZ
              offsetX = nx
              offsetY = ny
            },
            valueRange = COVER_MIN_ZOOM..COVER_MAX_ZOOM,
            colors =
              SliderDefaults.colors(
                thumbColor = TraomGold,
                activeTrackColor = TraomGold,
                inactiveTrackColor = TraomBorder,
              ),
            modifier = Modifier.weight(1f).testTag("circle_zoom_slider"),
          )
          IconButton(
            onClick = {
              val nextZoom = (zoom + 0.2f).coerceIn(COVER_MIN_ZOOM, COVER_MAX_ZOOM)
              val (nx, ny) = clampCoverPanOffset(offsetX, offsetY, imgW, imgH, lastFrameSize, lastFrameSize, nextZoom)
              zoom = nextZoom
              offsetX = nx
              offsetY = ny
            },
            modifier = Modifier.size(36.dp).testTag("circle_zoom_in_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = TraomGold, modifier = Modifier.size(18.dp))
          }
        }

        // Actions: Change + Save Photo
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onChangePhoto,
            enabled = !isSaving,
            border = BorderStroke(1.dp, TraomBorder),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("circle_editor_change_photo_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.PhotoLibrary,
              contentDescription = null,
              tint = TraomGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Change",
              color = TraomTextPrimary,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            )
          }
          Button(
            onClick = {
              if (isSaving) return@Button
              isSaving = true
              scope.launch {
                val encoded =
                  withContext(Dispatchers.Default) {
                    val baked =
                      bakePositionedCircleBitmap(
                        source = sourceBitmap,
                        frameWidth = lastFrameSize,
                        frameHeight = lastFrameSize,
                        zoom = zoom,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        outputSize = 384,
                      )
                    bitmapToBase64(
                      bitmap = baked,
                      maxDimension = 384,
                      quality = 76,
                      maxBase64Chars = 42_000,
                    )
                  }
                isSaving = false
                if (encoded.isNotBlank() && encoded.length <= 145_000) {
                  onSaveEncodedPhoto(encoded)
                }
              }
            },
            enabled = !isSaving,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.weight(1.3f).height(48.dp).testTag("circle_editor_save_button"),
          ) {
            if (isSaving) {
              CircularProgressIndicator(
                color = TraomOnGold,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = saveLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              )
            }
          }
        }
      }
    }
  }
}
