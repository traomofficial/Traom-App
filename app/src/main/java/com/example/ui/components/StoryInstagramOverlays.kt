package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomTextSecondary

val STORY_TEXT_COLOR_PALETTE: List<Color> =
  listOf(
    Color.White,
    Color(0xFFD4AF37), // TRAOM Gold
    Color(0xFF121216), // Obsidian Black
    Color(0xFFFF4D5A), // Coral Red
    Color(0xFFFF9F1C), // Warm Amber
    Color(0xFF34D399), // Mint Green
    Color(0xFF38BDF8), // Sky Blue
    Color(0xFFC084FC), // Lavender
    Color(0xFFF472B6), // Rose Pink
  )

private fun isLightComposeColor(color: Color): Boolean {
  val argb = color.toArgb()
  val r = (argb shr 16) and 0xFF
  val g = (argb shr 8) and 0xFF
  val b = argb and 0xFF
  return (0.299f * r + 0.587f * g + 0.114f * b) / 255f > 0.62f
}

@Composable
fun DraggableStoryTextSticker(
  overlay: StoryTextOverlay,
  canvasHeightPx: Float,
  onTransformChange: (StoryTextOverlay) -> Unit,
  onDragStateChange: (isDragging: Boolean, overTrash: Boolean) -> Unit,
  onDelete: () -> Unit,
  onTapToEdit: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val latestOverlay by rememberUpdatedState(overlay)
  val latestCanvasH by rememberUpdatedState(canvasHeightPx)
  val latestOnTransform by rememberUpdatedState(onTransformChange)
  val latestOnDragState by rememberUpdatedState(onDragStateChange)
  val latestOnDelete by rememberUpdatedState(onDelete)
  val latestOnTap by rememberUpdatedState(onTapToEdit)

  val baseColor = Color(overlay.colorArgb)
  val textColor =
    when (overlay.style) {
      StoryTextStyle.SOLID -> if (isLightComposeColor(baseColor)) Color(0xFF121216) else Color.White
      else -> baseColor
    }
  val textShadow =
    when (overlay.style) {
      StoryTextStyle.CLEAN -> Shadow(color = Color(0xCC000000), offset = Offset(0f, 3f), blurRadius = 10f)
      StoryTextStyle.NEON -> Shadow(color = baseColor, offset = Offset.Zero, blurRadius = 22f)
      else -> null
    }

  Box(
    modifier =
      modifier
        .graphicsLayer {
          translationX = overlay.offsetX
          translationY = overlay.offsetY
          scaleX = overlay.scale
          scaleY = overlay.scale
          rotationZ = overlay.rotationDeg
        }
        .pointerInput(overlay.id) {
          detectTapGestures(onTap = { latestOnTap() })
        }
        .pointerInput(overlay.id) {
          detectTransformGestures { _, pan, zoom, rotation ->
            val current = latestOverlay
            val nextX = current.offsetX + pan.x
            val nextY = current.offsetY + pan.y
            val nextScale = clampStoryOverlayScale(current.scale * zoom)
            val nextRot = snapStoryRotationDeg(current.rotationDeg + rotation)
            val overTrash = isInStoryTrashZone(nextY, latestCanvasH)
            latestOnDragState(true, overTrash)
            latestOnTransform(
              current.copy(
                offsetX = nextX,
                offsetY = nextY,
                scale = nextScale,
                rotationDeg = nextRot,
              )
            )
          }
        }
        .pointerInput(overlay.id) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              if (event.changes.all { !it.pressed }) {
                val overTrash = isInStoryTrashZone(latestOverlay.offsetY, latestCanvasH)
                latestOnDragState(false, false)
                if (overTrash) {
                  latestOnDelete()
                }
              }
            }
          }
        }
        .testTag("story_text_sticker_${overlay.id}"),
    contentAlignment = Alignment.Center,
  ) {
    val bgModifier =
      when (overlay.style) {
        StoryTextStyle.SOLID ->
          Modifier.clip(RoundedCornerShape(12.dp))
            .background(baseColor)
            .padding(horizontal = 14.dp, vertical = 7.dp)
        StoryTextStyle.FROSTED ->
          Modifier.clip(RoundedCornerShape(12.dp))
            .background(Color(0xB814141A))
            .border(1.dp, Color(0x4DFFFFFF), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp)
        StoryTextStyle.CLEAN, StoryTextStyle.NEON ->
          Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
      }

    Text(
      text = overlay.text,
      style =
        TextStyle(
          color = textColor,
          fontSize = 24.sp,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
          shadow = textShadow,
        ),
      modifier = bgModifier,
    )
  }
}

@Composable
fun DraggableStoryLocationSticker(
  location: String,
  offsetX: Float,
  offsetY: Float,
  scale: Float,
  rotationDeg: Float,
  canvasHeightPx: Float,
  onTransformChange: (x: Float, y: Float, scale: Float, rot: Float) -> Unit,
  onDragStateChange: (isDragging: Boolean, overTrash: Boolean) -> Unit,
  onDelete: () -> Unit,
  onTap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val latestX by rememberUpdatedState(offsetX)
  val latestY by rememberUpdatedState(offsetY)
  val latestScale by rememberUpdatedState(scale)
  val latestRot by rememberUpdatedState(rotationDeg)
  val latestCanvasH by rememberUpdatedState(canvasHeightPx)
  val latestOnTransform by rememberUpdatedState(onTransformChange)
  val latestOnDragState by rememberUpdatedState(onDragStateChange)
  val latestOnDelete by rememberUpdatedState(onDelete)
  val latestOnTap by rememberUpdatedState(onTap)

  Surface(
    color = Color(0xC8141418),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.85f)),
    modifier =
      modifier
        .graphicsLayer {
          translationX = offsetX
          translationY = offsetY
          scaleX = scale
          scaleY = scale
          rotationZ = rotationDeg
        }
        .pointerInput(location) {
          detectTapGestures(onTap = { latestOnTap() })
        }
        .pointerInput(location) {
          detectTransformGestures { _, pan, zoom, rotation ->
            val nextX = latestX + pan.x
            val nextY = latestY + pan.y
            val nextScale = clampStoryOverlayScale(latestScale * zoom)
            val nextRot = snapStoryRotationDeg(latestRot + rotation)
            val overTrash = isInStoryTrashZone(nextY, latestCanvasH)
            latestOnDragState(true, overTrash)
            latestOnTransform(nextX, nextY, nextScale, nextRot)
          }
        }
        .pointerInput(location) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              if (event.changes.all { !it.pressed }) {
                val overTrash = isInStoryTrashZone(latestY, latestCanvasH)
                latestOnDragState(false, false)
                if (overTrash) {
                  latestOnDelete()
                }
              }
            }
          }
        }
        .testTag("story_draggable_location_sticker"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.LocationOn,
        contentDescription = null,
        tint = TraomGold,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = location.trim().uppercase(),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun InstagramTrashDropZone(
  visible: Boolean,
  isHoveringTrash: Boolean,
  hintText: String = "Drag here to remove",
  modifier: Modifier = Modifier,
) {
  val targetScale by
    animateFloatAsState(
      targetValue = if (isHoveringTrash) 1.28f else 1.0f,
      animationSpec = tween(150),
      label = "trashScale",
    )
  val errorColor = MaterialTheme.colorScheme.error
  val targetBg by
    animateColorAsState(
      targetValue = if (isHoveringTrash) errorColor else Color(0xC416161C),
      animationSpec = tween(150),
      label = "trashBg",
    )

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.75f, animationSpec = tween(150)),
    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.75f, animationSpec = tween(150)),
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        color = targetBg,
        shape = CircleShape,
        border = BorderStroke(1.5.dp, if (isHoveringTrash) Color.White else Color(0x77FFFFFF)),
        modifier = Modifier.size(54.dp).scale(targetScale).testTag("story_trash_drop_zone"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Drop to remove sticker",
            tint = Color.White,
            modifier = Modifier.size(26.dp),
          )
        }
      }
      Text(
        text = if (isHoveringTrash) "Release to remove" else hintText,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (isHoveringTrash) Color.White else Color(0xCCFFFFFF),
      )
    }
  }
}

@Composable
fun InstagramColorFilterBar(
  previewBitmap: ImageBitmap?,
  selectedFilter: StoryColorFilter,
  onSelectFilter: (StoryColorFilter) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color(0xEB14141A),
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
    modifier = modifier.fillMaxWidth().testTag("story_filter_bar"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Filters • ${selectedFilter.label}",
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        Surface(
          onClick = onClose,
          color = Color(0xFF282830),
          shape = CircleShape,
          modifier = Modifier.size(26.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close filters",
              tint = Color.White,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
      ) {
        items(StoryColorFilter.entries) { filter ->
          val picked = filter == selectedFilter
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier =
              Modifier.clip(RoundedCornerShape(12.dp))
                .clickable { onSelectFilter(filter) }
                .padding(2.dp)
                .testTag("story_filter_${filter.name.lowercase()}"),
          ) {
            Box(
              modifier =
                Modifier.size(56.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(Color(0xFF24242C))
                  .border(
                    width = if (picked) 2.dp else 1.dp,
                    color = if (picked) TraomGold else Color(0x33FFFFFF),
                    shape = RoundedCornerShape(14.dp),
                  ),
              contentAlignment = Alignment.Center,
            ) {
              if (previewBitmap != null) {
                Image(
                  bitmap = previewBitmap,
                  contentDescription = filter.label,
                  contentScale = ContentScale.Crop,
                  colorFilter = filter.toComposeColorFilter(),
                  modifier = Modifier.fillMaxSize(),
                )
              } else {
                Text(
                  text = filter.label.take(2).uppercase(),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (picked) TraomGold else Color.White,
                )
              }
            }
            Text(
              text = filter.label,
              fontSize = 11.sp,
              fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
              color = if (picked) TraomGold else TraomTextSecondary,
            )
          }
        }
      }
    }
  }
}

@Composable
fun InstagramTextComposerOverlay(
  initialOverlay: StoryTextOverlay?,
  onConfirm: (text: String, colorArgb: Int, style: StoryTextStyle) -> Unit,
  onCancel: () -> Unit,
) {
  var textValue by remember(initialOverlay) { mutableStateOf(initialOverlay?.text.orEmpty()) }
  var selectedColor by remember(initialOverlay) {
    mutableStateOf(
      initialOverlay?.colorArgb?.let { Color(it) } ?: Color.White
    )
  }
  var selectedStyle by remember(initialOverlay) {
    mutableStateOf(initialOverlay?.style ?: StoryTextStyle.CLEAN)
  }
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }

  val textColor =
    when (selectedStyle) {
      StoryTextStyle.SOLID -> if (isLightComposeColor(selectedColor)) Color(0xFF121216) else Color.White
      else -> selectedColor
    }
  val textShadow =
    when (selectedStyle) {
      StoryTextStyle.CLEAN -> Shadow(color = Color(0xCC000000), offset = Offset(0f, 3f), blurRadius = 10f)
      StoryTextStyle.NEON -> Shadow(color = selectedColor, offset = Offset.Zero, blurRadius = 22f)
      else -> null
    }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xC808080C))
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .imePadding()
        .testTag("story_text_composer_overlay"),
  ) {
    // Top bar: Cancel | Style Cycle | Done
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TextButton(onClick = onCancel) {
        Text("Cancel", color = Color(0xCCFFFFFF), fontSize = 15.sp, fontWeight = FontWeight.Medium)
      }

      Surface(
        onClick = { selectedStyle = selectedStyle.next() },
        color = Color(0x9924242E),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0x44FFFFFF)),
        modifier = Modifier.testTag("story_text_style_cycle"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.TextFormat,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = selectedStyle.label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }
      }

      Surface(
        onClick = { onConfirm(textValue.trim(), selectedColor.toArgb(), selectedStyle) },
        color = TraomGold,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.testTag("story_text_composer_done"),
      ) {
        Text(
          text = "Done",
          color = TraomOnGold,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
      }
    }

    // Centered Live Styled Text Input
    Box(
      modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      val pillModifier =
        when (selectedStyle) {
          StoryTextStyle.SOLID ->
            Modifier.clip(RoundedCornerShape(14.dp))
              .background(selectedColor)
              .padding(horizontal = 16.dp, vertical = 9.dp)
          StoryTextStyle.FROSTED ->
            Modifier.clip(RoundedCornerShape(14.dp))
              .background(Color(0xB814141A))
              .border(1.dp, Color(0x4DFFFFFF), RoundedCornerShape(14.dp))
              .padding(horizontal = 16.dp, vertical = 9.dp)
          StoryTextStyle.CLEAN, StoryTextStyle.NEON ->
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        }

      Box(modifier = pillModifier, contentAlignment = Alignment.Center) {
        if (textValue.isEmpty()) {
          Text(
            text = "Type something...",
            color = textColor.copy(alpha = 0.45f),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
        }
        BasicTextField(
          value = textValue,
          onValueChange = { if (it.length <= 120) textValue = it },
          textStyle =
            TextStyle(
              color = textColor,
              fontSize = 26.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              shadow = textShadow,
            ),
          cursorBrush = SolidColor(TraomGold),
          modifier =
            Modifier.fillMaxWidth()
              .focusRequester(focusRequester)
              .testTag("story_text_composer_input"),
        )
      }
    }

    // Bottom Color Swatch Palette (above keyboard)
    LazyRow(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      items(STORY_TEXT_COLOR_PALETTE) { swatch ->
        val picked = swatch.toArgb() == selectedColor.toArgb()
        Box(
          modifier =
            Modifier.size(if (picked) 34.dp else 28.dp)
              .clip(CircleShape)
              .background(swatch)
              .border(
                width = if (picked) 3.dp else 1.5.dp,
                color = if (picked) TraomGold else Color(0xAAFFFFFF),
                shape = CircleShape,
              )
              .clickable { selectedColor = swatch },
        )
      }
    }
  }
}
