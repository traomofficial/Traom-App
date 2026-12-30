package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LiveLocation
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.util.takeLazyBatch
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TraomMapStyle(
  val label: String,
  val tileGroupKey: String,
  val isDarkCanvas: Boolean,
  val applyDarkInvertFilter: Boolean,
  val nativeMaxZoom: Int,
  val previewColors: List<Color>,
) {
  DARK_RADAR(
    label = "Dark",
    tileGroupKey = "street_v3",
    isDarkCanvas = true,
    applyDarkInvertFilter = true,
    nativeMaxZoom = 18,
    previewColors = listOf(Color(0xFF141923), Color(0xFF1E293B), Color(0xFF0E131B)),
  ),
  STREET(
    label = "Street",
    tileGroupKey = "street_v3",
    isDarkCanvas = false,
    applyDarkInvertFilter = false,
    nativeMaxZoom = 18,
    previewColors = listOf(Color(0xFFE8EFE5), Color(0xFFF6F2E7), Color(0xFFAAD3DF)),
  ),
  SATELLITE(
    label = "Satellite",
    tileGroupKey = "sat_v3",
    isDarkCanvas = true,
    applyDarkInvertFilter = false,
    nativeMaxZoom = 18,
    previewColors = listOf(Color(0xFF1E3A2F), Color(0xFF2B4C3F), Color(0xFF183148)),
  ),
  TERRAIN(
    label = "Terrain",
    tileGroupKey = "topo_v3",
    isDarkCanvas = false,
    applyDarkInvertFilter = false,
    nativeMaxZoom = 18,
    previewColors = listOf(Color(0xFFDDE7CF), Color(0xFFE8DFC8), Color(0xFFB5D2A7)),
  ),
}

// TRAOM signature Radar & Pin palette
private val RadarLiveEmerald = Color(0xFF22C55E)
private val RadarOfflineRed = Color(0xFFEF4444)
private val RadarOfflineGray = Color(0xFF64748B)

// Hue-preserving luminance inversion matrix: transforms bright ArcGIS/OSM street tiles
// into a crisp TRAOM obsidian-slate dark map while keeping water blue, parks green,
// highways warm bronze/gold, and street/city labels razor-sharp light silver.
private val DarkRadarTileColorFilter: ColorFilter =
  ColorFilter.colorMatrix(
    ColorMatrix(
      floatArrayOf(
        0.488f, -1.216f, -0.122f, 0f, 224f,
        -0.362f, -0.366f, -0.122f, 0f, 226f,
        -0.362f, -1.216f, 0.728f, 0f, 232f,
        0f, 0f, 0f, 1f, 0f,
      )
    )
  )

private object MapTileCache {
  val cache = LruCache<String, ImageBitmap>(220)
  val labelOverlayCache = LruCache<String, ImageBitmap>(140)
}

private const val MAP_TILE_SIZE_PX = 256.0
private const val INITIAL_MAP_MARKER_BATCH = 16
private const val MAP_MARKER_BATCH_STEP = 16
internal const val MAP_MIN_ZOOM = 3
internal const val MAP_MAX_ZOOM = 20
internal const val NATIVE_MAX_TILE_ZOOM = 18

@Immutable
internal data class OverZoomTileSpec(
  val fetchZoom: Int,
  val fetchX: Int,
  val fetchY: Int,
  val subDivisions: Int,
  val subX: Int,
  val subY: Int,
)

/**
 * Maps a requested slippy tile `(zoom, tileX, tileY)` to an available native tile coordinate
 * plus exact sub-rectangle quadrant when zoomed past [nativeMaxZoom] (e.g. Z19-Z20 deep street zoom).
 */
internal fun resolveOverZoomTile(
  zoom: Int,
  tileX: Int,
  tileY: Int,
  nativeMaxZoom: Int = NATIVE_MAX_TILE_ZOOM,
): OverZoomTileSpec {
  if (zoom <= nativeMaxZoom) {
    return OverZoomTileSpec(
      fetchZoom = zoom,
      fetchX = tileX,
      fetchY = tileY,
      subDivisions = 1,
      subX = 0,
      subY = 0,
    )
  }
  val delta = (zoom - nativeMaxZoom).coerceAtMost(4)
  val scale = 1 shl delta
  return OverZoomTileSpec(
    fetchZoom = nativeMaxZoom,
    fetchX = tileX / scale,
    fetchY = tileY / scale,
    subDivisions = scale,
    subX = tileX % scale,
    subY = tileY % scale,
  )
}

/**
 * Returns reliable, zero-API-key tile provider URLs for the given [TraomMapStyle].
 * Never uses providers that serve "API KEY REQUIRED" placeholder tiles.
 */
internal fun buildTileUrlsForStyle(
  style: TraomMapStyle,
  zoom: Int,
  tileX: Int,
  tileY: Int,
): List<String> {
  val hotSub = arrayOf("a", "b", "c")[abs(tileX + tileY) % 3]
  return when (style) {
    TraomMapStyle.DARK_RADAR, TraomMapStyle.STREET ->
      listOf(
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$zoom/$tileY/$tileX",
        "https://tile.openstreetmap.org/$zoom/$tileX/$tileY.png",
        "https://$hotSub.tile.openstreetmap.fr/hot/$zoom/$tileX/$tileY.png",
      )
    TraomMapStyle.SATELLITE ->
      listOf(
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$zoom/$tileY/$tileX",
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$zoom/$tileY/$tileX",
      )
    TraomMapStyle.TERRAIN ->
      listOf(
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/$zoom/$tileY/$tileX",
        "https://tile.openstreetmap.org/$zoom/$tileX/$tileY.png",
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$zoom/$tileY/$tileX",
      )
  }
}

/**
 * Resolves discrete tile zoom transitions during a two-finger pinch gesture.
 * Returns `(nextZoom, remainingPreviewScale)` so the map zooms smoothly in and out
 * as the user spreads or pinches their fingers, all the way up to [MAP_MAX_ZOOM].
 */
internal fun computePinchZoomStep(
  accumulatedScale: Float,
  currentZoom: Int,
  minZoom: Int = MAP_MIN_ZOOM,
  maxZoom: Int = MAP_MAX_ZOOM,
): Pair<Int, Float> {
  var nextZoom = currentZoom.coerceIn(minZoom, maxZoom)
  var remaining = accumulatedScale
  while (remaining >= 1.38f && nextZoom < maxZoom) {
    nextZoom += 1
    remaining /= 1.38f
  }
  while (remaining <= 0.72f && nextZoom > minZoom) {
    nextZoom -= 1
    remaining /= 0.72f
  }
  val clampedPreview =
    when {
      nextZoom >= maxZoom && remaining > 1.12f -> 1.12f
      nextZoom <= minZoom && remaining < 0.90f -> 0.90f
      else -> remaining.coerceIn(0.75f, 1.35f)
    }
  return nextZoom to clampedPreview
}

/**
 * Computes a nice human-readable scale bar label and width in pixels
 * for the given center latitude and zoom level (supports deep street zoom down to 5 m).
 */
internal fun computeScaleBar(lat: Double, zoom: Int, maxBarPx: Float): Pair<String, Float> {
  val metersPerPx = (156543.03392 * cos(Math.toRadians(lat.coerceIn(-80.0, 80.0)))) / 2.0.pow(zoom)
  val maxMeters = metersPerPx * maxBarPx
  val niceSteps =
    doubleArrayOf(
      5.0, 10.0, 20.0, 50.0, 100.0, 200.0, 500.0,
      1_000.0, 2_000.0, 5_000.0, 10_000.0, 20_000.0, 50_000.0,
      100_000.0, 200_000.0, 500_000.0, 1_000_000.0, 2_000_000.0,
    )
  val chosen = niceSteps.lastOrNull { it <= maxMeters } ?: niceSteps.first()
  val barPx = (chosen / metersPerPx).toFloat().coerceIn(36f, maxBarPx)
  val label =
    if (chosen >= 1000.0) {
      "${(chosen / 1000.0).roundToInt()} km"
    } else {
      "${chosen.roundToInt()} m"
    }
  return label to barPx
}

internal fun formatRadarRangeLabel(meters: Double): String {
  val safe = meters.coerceAtLeast(5.0)
  return when {
    safe >= 10_000.0 -> "${(safe / 1000.0).roundToInt()} km"
    safe >= 1_000.0 -> String.format(Locale.US, "%.1f km", safe / 1000.0)
    safe >= 100.0 -> "${((safe / 10.0).roundToInt() * 10)} m"
    else -> "${((safe / 5.0).roundToInt() * 5).coerceAtLeast(5)} m"
  }
}

@Immutable
private data class PreparedMapMarker(
  val pin: LiveLocation,
  val isMe: Boolean,
  val isSelected: Boolean,
  val worldX: Double,
  val worldY: Double,
  val labelText: String,
  val distanceKm: Double?,
  val initials: String,
  val photoBase64: String?,
  val pinAccentColor: Color,
)

private fun lonToWorldX(lon: Double, zoom: Int): Double {
  val n = 2.0.pow(zoom)
  return ((lon + 180.0) / 360.0) * n * MAP_TILE_SIZE_PX
}

private fun latToWorldY(lat: Double, zoom: Int): Double {
  val clamped = lat.coerceIn(-85.0511, 85.0511)
  val latRad = Math.toRadians(clamped)
  val n = 2.0.pow(zoom)
  return (1.0 - asinh(tan(latRad)) / PI) / 2.0 * n * MAP_TILE_SIZE_PX
}

private fun worldToLatLon(worldX: Double, worldY: Double, zoom: Int): Pair<Double, Double> {
  val n = 2.0.pow(zoom)
  val lon = (worldX / (n * MAP_TILE_SIZE_PX)) * 360.0 - 180.0
  val yNorm = worldY / (n * MAP_TILE_SIZE_PX)
  val latRad = atan(sinh(PI * (1.0 - 2.0 * yNorm)))
  return Math.toDegrees(latRad).coerceIn(-85.0, 85.0) to (((lon + 540.0) % 360.0) - 180.0)
}

private fun downloadImageBitmap(tileUrl: String): ImageBitmap? =
  runCatching {
    val conn =
      (URL(tileUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 5000
        readTimeout = 5000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "TRAOMTravelAndroid/1.2 (+https://traom.app)")
        setRequestProperty("Accept", "image/png,image/jpeg,image/*")
      }
    try {
      val contentType = conn.contentType.orEmpty().lowercase()
      if (conn.responseCode in 200..299 && (contentType.isBlank() || contentType.startsWith("image/"))) {
        conn.inputStream.use { stream ->
          BitmapFactory.decodeStream(stream)?.asImageBitmap()
        }
      } else {
        null
      }
    } finally {
      conn.disconnect()
    }
  }.getOrNull()

private suspend fun fetchMapTileBitmap(
  zoom: Int,
  tileX: Int,
  tileY: Int,
  style: TraomMapStyle,
): ImageBitmap? = withContext(Dispatchers.IO) {
  val key = "${style.tileGroupKey}_${zoom}_${tileX}_${tileY}"
  MapTileCache.cache.get(key)?.let { return@withContext it }

  val urls = buildTileUrlsForStyle(style, zoom, tileX, tileY)
  for (tileUrl in urls) {
    val img = downloadImageBitmap(tileUrl)
    if (img != null) {
      MapTileCache.cache.put(key, img)
      return@withContext img
    }
  }
  null
}

private suspend fun fetchSatelliteLabelTile(
  zoom: Int,
  tileX: Int,
  tileY: Int,
): ImageBitmap? = withContext(Dispatchers.IO) {
  val key = "sat_labels_v3_${zoom}_${tileX}_${tileY}"
  MapTileCache.labelOverlayCache.get(key)?.let { return@withContext it }
  val url =
    "https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/$zoom/$tileY/$tileX"
  val img = downloadImageBitmap(url)
  if (img != null) {
    MapTileCache.labelOverlayCache.put(key, img)
  }
  img
}

@Composable
fun InBuiltCrewMapViewport(
  locations: List<LiveLocation>,
  currentUserId: String,
  selectedUid: String?,
  centerLat: Double,
  centerLng: Double,
  zoom: Int,
  onPanDelta: (newCenterLat: Double, newCenterLng: Double) -> Unit,
  onZoomChange: (Int) -> Unit,
  onRecenter: () -> Unit,
  onSelectPin: (LiveLocation) -> Unit,
  modifier: Modifier = Modifier,
  referenceLatLng: Pair<Double, Double>? = null,
  liveMemberCount: Int = 0,
  offlineMemberCount: Int = 0,
  travelerPhotos: Map<String, String> = emptyMap(),
  travelerInitials: Map<String, String> = emptyMap(),
  onFitAllCrew: (() -> Unit)? = null,
  onOpenDirections: (() -> Unit)? = null,
  topOverlayPadding: Dp = 12.dp,
  bottomOverlayPadding: Dp = 12.dp,
  compactCardMode: Boolean = false,
) {
  var mapStyle by remember(compactCardMode) {
    mutableStateOf(if (compactCardMode) TraomMapStyle.SATELLITE else TraomMapStyle.DARK_RADAR)
  }
  var showRadarOverlay by remember { mutableStateOf(true) }
  var showMapTypePicker by remember { mutableStateOf(false) }
  var tileVersion by remember { mutableIntStateOf(0) }
  val loadedTiles = remember { mutableStateMapOf<String, ImageBitmap>() }
  val loadedLabelTiles = remember { mutableStateMapOf<String, ImageBitmap>() }
  val inFlightKeys = remember { mutableSetOf<String>() }
  var rawPinchScale by remember { mutableFloatStateOf(1f) }
  var isPinching by remember { mutableStateOf(false) }
  val displayPinchScale by
    animateFloatAsState(
      targetValue = if (isPinching) rawPinchScale else 1f,
      animationSpec = tween(durationMillis = if (isPinching) 24 else 140),
      label = "mapPinchScale",
    )

  val latestCenterLat by rememberUpdatedState(centerLat)
  val latestCenterLng by rememberUpdatedState(centerLng)
  val latestZoom by rememberUpdatedState(zoom)
  val latestOnPanDelta by rememberUpdatedState(onPanDelta)
  val latestOnZoomChange by rememberUpdatedState(onZoomChange)

  val styleKey = mapStyle.tileGroupKey
  val isDarkMap = mapStyle.isDarkCanvas
  val tileColorFilter = if (mapStyle.applyDarkInvertFilter) DarkRadarTileColorFilter else null
  val controlSurfaceColor = TraomSurface.copy(alpha = 0.94f)
  val controlIconColor = TraomTextPrimary
  val controlBorderColor = TraomBorder

  val centerWorldX = lonToWorldX(centerLng, zoom)
  val centerWorldY = latToWorldY(centerLat, zoom)
  val maxTileIndex = (1 shl zoom) - 1
  val density = LocalDensity.current

  val preparedMarkers =
    remember(locations, currentUserId, selectedUid, zoom, referenceLatLng, travelerPhotos, travelerInitials) {
      locations
        .map { pin ->
          val isMe = pin.uid == currentUserId
          val isSelected = pin.uid == selectedUid
          val distKm =
            if (!isMe && referenceLatLng != null) {
              haversineDistanceKm(
                referenceLatLng.first,
                referenceLatLng.second,
                pin.latitude,
                pin.longitude,
              )
            } else {
              null
            }
          val liveDistanceText = distKm?.let { formatDistanceLabel(it).removeSuffix(" away") }
          val label =
            buildString {
              append(if (isMe) "You" else pin.displayName.substringBefore(" "))
              if (liveDistanceText != null && pin.isSharing) {
                append(" • ")
                append(liveDistanceText)
              } else if (!pin.isSharing) {
                append(" • Offline")
              }
            }
          val pinAccent =
            when {
              isMe -> TraomGold
              isSelected && pin.isSharing -> TraomGold
              pin.isSharing -> RadarLiveEmerald
              else -> RadarOfflineGray
            }
          val initials =
            travelerInitials[pin.uid]?.takeIf { it.isNotBlank() }
              ?: pin.displayName
                .trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifBlank { "TR" }
          PreparedMapMarker(
            pin = pin,
            isMe = isMe,
            isSelected = isSelected,
            worldX = lonToWorldX(pin.longitude, zoom),
            worldY = latToWorldY(pin.latitude, zoom),
            labelText = label,
            distanceKm = distKm,
            initials = initials,
            photoBase64 = travelerPhotos[pin.uid],
            pinAccentColor = pinAccent,
          )
        }
        .sortedWith(
          compareBy<PreparedMapMarker> { it.isSelected }
            .thenBy { it.isMe }
            .thenBy { it.pin.isSharing }
        )
    }

  val anchorMarker =
    remember(preparedMarkers) {
      preparedMarkers.firstOrNull { it.isMe }
    }
  val selectedCrewMarker =
    remember(preparedMarkers) {
      preparedMarkers.firstOrNull { it.isSelected && !it.isMe }
    }

  val canvasBackdropColor =
    when (mapStyle) {
      TraomMapStyle.DARK_RADAR -> Color(0xFF10151E)
      TraomMapStyle.STREET -> Color(0xFFEAE6DC)
      TraomMapStyle.TERRAIN -> Color(0xFFE3E7D8)
      TraomMapStyle.SATELLITE -> Color(0xFF13222E)
    }

  BoxWithConstraints(
    modifier =
      modifier
        .background(canvasBackdropColor)
        .pointerInput(Unit) {
          var lastTapTimeMs = 0L
          var lastTapPos = Offset.Zero
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val downTime = System.currentTimeMillis()
            val downPos = down.position
            var pinchAccumulator = 1f
            var activeZoom = latestZoom
            var gestureWasPinch = false
            var totalDragPx = 0f
            try {
              do {
                val event = awaitPointerEvent()
                val pressedCount = event.changes.count { it.pressed }
                if (pressedCount >= 2) {
                  val zoomFactor = event.calculateZoom()
                  val panDelta = event.calculatePan()
                  if (zoomFactor != 1f || panDelta != Offset.Zero) {
                    gestureWasPinch = true
                    isPinching = true
                    pinchAccumulator *= zoomFactor
                    val (steppedZoom, remainingScale) =
                      computePinchZoomStep(pinchAccumulator, activeZoom, MAP_MIN_ZOOM, MAP_MAX_ZOOM)
                    pinchAccumulator = remainingScale
                    rawPinchScale = remainingScale
                    if (steppedZoom != activeZoom) {
                      activeZoom = steppedZoom
                      latestOnZoomChange(steppedZoom)
                    }
                    if (panDelta != Offset.Zero) {
                      val curWX = lonToWorldX(latestCenterLng, activeZoom)
                      val curWY = latToWorldY(latestCenterLat, activeZoom)
                      val nextLatLon =
                        worldToLatLon(curWX - panDelta.x, curWY - panDelta.y, activeZoom)
                      latestOnPanDelta(nextLatLon.first, nextLatLon.second)
                    }
                    event.changes.forEach { change ->
                      if (change.positionChanged()) {
                        change.consume()
                      }
                    }
                  }
                } else if (pressedCount == 1 && !gestureWasPinch) {
                  val panDelta = event.calculatePan()
                  if (panDelta != Offset.Zero) {
                    totalDragPx += panDelta.getDistance()
                    if (totalDragPx > 6f) {
                      val curZoom = latestZoom
                      activeZoom = curZoom
                      val curWX = lonToWorldX(latestCenterLng, curZoom)
                      val curWY = latToWorldY(latestCenterLat, curZoom)
                      val nextLatLon =
                        worldToLatLon(curWX - panDelta.x, curWY - panDelta.y, curZoom)
                      latestOnPanDelta(nextLatLon.first, nextLatLon.second)
                      event.changes.forEach { change ->
                        if (change.positionChanged()) {
                          change.consume()
                        }
                      }
                    }
                  }
                }
              } while (event.changes.any { it.pressed })

              // Double-tap to zoom in smoothly all the way to MAP_MAX_ZOOM (Z20)
              if (!gestureWasPinch && totalDragPx < 12f) {
                val elapsed = downTime - lastTapTimeMs
                if (elapsed in 40L..320L && (downPos - lastTapPos).getDistance() < 80f) {
                  val nextZoom = (latestZoom + 1).coerceAtMost(MAP_MAX_ZOOM)
                  if (nextZoom != latestZoom) {
                    latestOnZoomChange(nextZoom)
                  }
                  lastTapTimeMs = 0L
                } else {
                  lastTapTimeMs = downTime
                  lastTapPos = downPos
                }
              }
            } finally {
              isPinching = false
              rawPinchScale = 1f
            }
          }
        }
        .testTag("in_built_map_viewport"),
  ) {
    val widthPx = with(density) { maxWidth.toPx() }
    val heightPx = with(density) { maxHeight.toPx() }
    val topLeftWorldX = centerWorldX - widthPx / 2.0
    val topLeftWorldY = centerWorldY - heightPx / 2.0
    val latestTopLeftWorldX by rememberUpdatedState(topLeftWorldX)
    val latestTopLeftWorldY by rememberUpdatedState(topLeftWorldY)

    val minTileX = floor(topLeftWorldX / MAP_TILE_SIZE_PX).toInt()
    val maxTileX = floor((topLeftWorldX + widthPx) / MAP_TILE_SIZE_PX).toInt()
    val minTileY = floor(topLeftWorldY / MAP_TILE_SIZE_PX).toInt()
    val maxTileY = floor((topLeftWorldY + heightPx) / MAP_TILE_SIZE_PX).toInt()

    val marginPx = 64.0
    val visibleMarkers =
      remember(preparedMarkers, topLeftWorldX, topLeftWorldY, widthPx, heightPx) {
        preparedMarkers.filter { marker ->
          val px = marker.worldX - topLeftWorldX
          val py = marker.worldY - topLeftWorldY
          px in -marginPx..(widthPx + marginPx) && py in -marginPx..(heightPx + marginPx)
        }
      }

    var loadedMarkerLimit by remember { mutableIntStateOf(INITIAL_MAP_MARKER_BATCH) }
    LaunchedEffect(visibleMarkers.size) {
      if (visibleMarkers.size <= INITIAL_MAP_MARKER_BATCH) {
        loadedMarkerLimit = INITIAL_MAP_MARKER_BATCH
      } else {
        var current = loadedMarkerLimit.coerceAtLeast(INITIAL_MAP_MARKER_BATCH)
        while (current < visibleMarkers.size) {
          withFrameNanos { }
          current = (current + MAP_MARKER_BATCH_STEP).coerceAtMost(visibleMarkers.size)
          loadedMarkerLimit = current
        }
      }
    }
    val renderedMarkers =
      remember(visibleMarkers, loadedMarkerLimit) {
        takeLazyBatch(visibleMarkers, loadedMarkerLimit)
      }

    // Fetch visible base tiles (with automatic over-zoom parent resolution past Z18)
    LaunchedEffect(minTileX, maxTileX, minTileY, maxTileY, zoom, mapStyle) {
      val visibleTileKeys = HashSet<String>()
      val visibleLabelKeys = HashSet<String>()
      for (txRaw in minTileX..maxTileX) {
        val tx = ((txRaw % (maxTileIndex + 1)) + (maxTileIndex + 1)) % (maxTileIndex + 1)
        for (ty in minTileY..maxTileY) {
          if (ty !in 0..maxTileIndex) continue
          val spec = resolveOverZoomTile(zoom, tx, ty, mapStyle.nativeMaxZoom)
          val cacheKey = "${styleKey}_${spec.fetchZoom}_${spec.fetchX}_${spec.fetchY}"
          if (visibleTileKeys.add(cacheKey)) {
            val cached = MapTileCache.cache.get(cacheKey)
            if (cached != null) {
              if (loadedTiles[cacheKey] != cached) {
                loadedTiles[cacheKey] = cached
              }
            } else if (cacheKey !in inFlightKeys) {
              inFlightKeys.add(cacheKey)
              launch {
                try {
                  val bmp = fetchMapTileBitmap(spec.fetchZoom, spec.fetchX, spec.fetchY, mapStyle)
                  if (bmp != null) {
                    loadedTiles[cacheKey] = bmp
                    tileVersion++
                  }
                } finally {
                  inFlightKeys.remove(cacheKey)
                }
              }
            }
          }

          if (mapStyle == TraomMapStyle.SATELLITE) {
            val labelKey = "sat_labels_v3_${spec.fetchZoom}_${spec.fetchX}_${spec.fetchY}"
            if (visibleLabelKeys.add(labelKey)) {
              val cachedLabel = MapTileCache.labelOverlayCache.get(labelKey)
              if (cachedLabel != null) {
                if (loadedLabelTiles[labelKey] != cachedLabel) {
                  loadedLabelTiles[labelKey] = cachedLabel
                }
              } else if (labelKey !in inFlightKeys) {
                inFlightKeys.add(labelKey)
                launch {
                  try {
                    val lbl = fetchSatelliteLabelTile(spec.fetchZoom, spec.fetchX, spec.fetchY)
                    if (lbl != null) {
                      loadedLabelTiles[labelKey] = lbl
                      tileVersion++
                    }
                  } finally {
                    inFlightKeys.remove(labelKey)
                  }
                }
              }
            }
          }
        }
      }
      if (loadedTiles.size > 72) {
        val staleKeys = loadedTiles.keys.filter { it !in visibleTileKeys }
        staleKeys.forEach { loadedTiles.remove(it) }
      }
      if (loadedLabelTiles.size > 56) {
        val staleLabelKeys = loadedLabelTiles.keys.filter { it !in visibleLabelKeys }
        staleLabelKeys.forEach { loadedLabelTiles.remove(it) }
      }
    }

    // Pinch-scaled map surface (tiles + radar sweep + route line + TRAOM crew pins)
    Box(
      modifier =
        Modifier.fillMaxSize().graphicsLayer {
          scaleX = displayPinchScale
          scaleY = displayPinchScale
        }
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        // Subtle technical radar grid while tiles stream in
        val gridColor = if (isDarkMap) Color(0xFF1D2636) else Color(0xFFDAD5C9)
        val gridStep = 64f
        var gx = -(topLeftWorldX % gridStep).toFloat()
        while (gx < size.width) {
          drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
          gx += gridStep
        }
        var gy = -(topLeftWorldY % gridStep).toFloat()
        while (gy < size.height) {
          drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
          gy += gridStep
        }

        @Suppress("UNUSED_EXPRESSION")
        tileVersion
        for (txRaw in minTileX..maxTileX) {
          val tx = ((txRaw % (maxTileIndex + 1)) + (maxTileIndex + 1)) % (maxTileIndex + 1)
          for (ty in minTileY..maxTileY) {
            if (ty !in 0..maxTileIndex) continue
            val spec = resolveOverZoomTile(zoom, tx, ty, mapStyle.nativeMaxZoom)
            val key = "${styleKey}_${spec.fetchZoom}_${spec.fetchX}_${spec.fetchY}"
            var tileBitmap = loadedTiles[key] ?: MapTileCache.cache.get(key)
            var activeSpec = spec

            // Instant fallback to cached parent tile while new zoom level streams in
            if (tileBitmap == null && zoom > MAP_MIN_ZOOM && spec.subDivisions == 1) {
              val parentSpec = resolveOverZoomTile(zoom, tx, ty, zoom - 1)
              val parentKey = "${styleKey}_${parentSpec.fetchZoom}_${parentSpec.fetchX}_${parentSpec.fetchY}"
              val parentBmp = loadedTiles[parentKey] ?: MapTileCache.cache.get(parentKey)
              if (parentBmp != null) {
                tileBitmap = parentBmp
                activeSpec = parentSpec
              }
            }

            if (tileBitmap != null) {
              val drawX = (txRaw * MAP_TILE_SIZE_PX - topLeftWorldX).roundToInt()
              val drawY = (ty * MAP_TILE_SIZE_PX - topLeftWorldY).roundToInt()
              val dstSize = IntSize(MAP_TILE_SIZE_PX.toInt() + 1, MAP_TILE_SIZE_PX.toInt() + 1)

              if (activeSpec.subDivisions == 1) {
                drawImage(
                  image = tileBitmap,
                  dstOffset = IntOffset(drawX, drawY),
                  dstSize = dstSize,
                  colorFilter = tileColorFilter,
                )
              } else {
                val srcW = (tileBitmap.width / activeSpec.subDivisions).coerceAtLeast(1)
                val srcH = (tileBitmap.height / activeSpec.subDivisions).coerceAtLeast(1)
                drawImage(
                  image = tileBitmap,
                  srcOffset = IntOffset(activeSpec.subX * srcW, activeSpec.subY * srcH),
                  srcSize = IntSize(srcW, srcH),
                  dstOffset = IntOffset(drawX, drawY),
                  dstSize = dstSize,
                  colorFilter = tileColorFilter,
                )
              }

              if (mapStyle == TraomMapStyle.SATELLITE) {
                val labelKey = "sat_labels_v3_${activeSpec.fetchZoom}_${activeSpec.fetchX}_${activeSpec.fetchY}"
                val labelBmp = loadedLabelTiles[labelKey] ?: MapTileCache.labelOverlayCache.get(labelKey)
                if (labelBmp != null) {
                  if (activeSpec.subDivisions == 1) {
                    drawImage(
                      image = labelBmp,
                      dstOffset = IntOffset(drawX, drawY),
                      dstSize = dstSize,
                    )
                  } else {
                    val srcW = (labelBmp.width / activeSpec.subDivisions).coerceAtLeast(1)
                    val srcH = (labelBmp.height / activeSpec.subDivisions).coerceAtLeast(1)
                    drawImage(
                      image = labelBmp,
                      srcOffset = IntOffset(activeSpec.subX * srcW, activeSpec.subY * srcH),
                      srcSize = IntSize(srcW, srcH),
                      dstOffset = IntOffset(drawX, drawY),
                      dstSize = dstSize,
                    )
                  }
                }
              }
            }
          }
        }

        // TRAOM Gold route connector from your live position to selected crew member
        if (anchorMarker != null && selectedCrewMarker != null) {
          val ax = (anchorMarker.worldX - topLeftWorldX).toFloat()
          val ay = (anchorMarker.worldY - topLeftWorldY).toFloat()
          val bx = (selectedCrewMarker.worldX - topLeftWorldX).toFloat()
          val by = (selectedCrewMarker.worldY - topLeftWorldY).toFloat()
          val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
          drawLine(
            color = Color.Black.copy(alpha = 0.72f),
            start = Offset(ax, ay),
            end = Offset(bx, by),
            strokeWidth = 9f,
            cap = StrokeCap.Round,
            pathEffect = dash,
          )
          drawLine(
            color = TraomGold,
            start = Offset(ax, ay),
            end = Offset(bx, by),
            strokeWidth = 5f,
            cap = StrokeCap.Round,
            pathEffect = dash,
          )
        }
      }

      // 60fps Live Crew Radar Sweep + Concentric Range Rings + Sonar Pin Pulses
      val radarCenterOffset =
        when {
          anchorMarker != null ->
            Offset(
              (anchorMarker.worldX - topLeftWorldX).toFloat(),
              (anchorMarker.worldY - topLeftWorldY).toFloat(),
            )
          selectedCrewMarker != null ->
            Offset(
              (selectedCrewMarker.worldX - topLeftWorldX).toFloat(),
              (selectedCrewMarker.worldY - topLeftWorldY).toFloat(),
            )
          else -> Offset(widthPx / 2f, heightPx / 2f)
        }
      val radarOuterRadiusPx = (minOf(widthPx, heightPx) * 0.38f).coerceIn(140f, 360f)

      TraomCrewRadarOverlay(
        showRadar = showRadarOverlay,
        isDarkMap = isDarkMap,
        radarCenter = radarCenterOffset,
        radarRadiusPx = radarOuterRadiusPx,
        renderedMarkers = renderedMarkers,
        topLeftWorldX = topLeftWorldX,
        topLeftWorldY = topLeftWorldY,
      )

      // Floating TRAOM Gold Distance + Drive ETA pill at midpoint between You and selected crew member
      if (anchorMarker != null && selectedCrewMarker != null && selectedCrewMarker.distanceKm != null) {
        val midPx = (((anchorMarker.worldX + selectedCrewMarker.worldX) / 2.0) - topLeftWorldX).toFloat()
        val midPy = (((anchorMarker.worldY + selectedCrewMarker.worldY) / 2.0) - topLeftWorldY).toFloat()
        if (midPx in 24f..(widthPx - 24f) && midPy in 64f..(heightPx - 64f)) {
          val distLabel = formatDistanceLabel(selectedCrewMarker.distanceKm).removeSuffix(" away")
          val etaMin = ((selectedCrewMarker.distanceKm / 35.0) * 60.0).roundToInt().coerceAtLeast(1)
          val etaLabel = if (etaMin >= 60) "${etaMin / 60}h ${etaMin % 60}m" else "$etaMin min"
          val pillHalfW = with(density) { 54.dp.toPx() }
          val pillHalfH = with(density) { 14.dp.toPx() }
          Surface(
            color = TraomSurface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(999.dp),
            shadowElevation = 5.dp,
            border = BorderStroke(1.2.dp, TraomGold),
            modifier =
              Modifier.offset {
                IntOffset((midPx - pillHalfW).roundToInt(), (midPy - pillHalfH).roundToInt())
              },
          ) {
            Text(
              text = "$distLabel • $etaLabel",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
              color = TraomGold,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
          }
        }
      }

      // Clickable TRAOM Markers (Glowing Gold Radar Beacon for You, Avatar Pins for Crew)
      val meHalfPx = remember(density) { with(density) { 20.dp.toPx() } }
      val crewHalfWidthPx = remember(density) { with(density) { 46.dp.toPx() } }
      val crewAnchorHeightPx = remember(density) { with(density) { 68.dp.toPx() } }

      renderedMarkers.forEach { marker ->
        androidx.compose.runtime.key(marker.pin.uid) {
          if (marker.isMe) {
            TraomSelfBeaconMarker(
              isSharing = marker.pin.isSharing,
              offsetProvider = {
                val px = (marker.worldX - latestTopLeftWorldX).toFloat()
                val py = (marker.worldY - latestTopLeftWorldY).toFloat()
                IntOffset((px - meHalfPx).roundToInt(), (py - meHalfPx).roundToInt())
              },
              onClick = { onSelectPin(marker.pin) },
              testTag = "map_pin_${marker.pin.uid}",
            )
          } else {
            TraomCrewAvatarPin(
              marker = marker,
              offsetProvider = {
                val px = (marker.worldX - latestTopLeftWorldX).toFloat()
                val py = (marker.worldY - latestTopLeftWorldY).toFloat()
                IntOffset((px - crewHalfWidthPx).roundToInt(), (py - crewAnchorHeightPx).roundToInt())
              },
              onClick = { onSelectPin(marker.pin) },
            )
          }
        }
      }
    }

    // Subtle top edge vignette so floating top bar stays legible over daylight or dark tiles
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(76.dp)
          .align(Alignment.TopCenter)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Black.copy(alpha = if (isDarkMap) 0.55f else 0.24f), Color.Transparent)
            )
          )
    )

    // Compact card top-left TRAOM Map status pills (matching carded screenshot layout)
    if (compactCardMode) {
      Column(
        modifier =
          Modifier.align(Alignment.TopStart)
            .padding(start = 10.dp, top = topOverlayPadding),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          color = Color(0xFF141518).copy(alpha = 0.88f),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
          shadowElevation = 4.dp,
          modifier = Modifier.testTag("map_card_header_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier.size(8.dp)
                  .clip(CircleShape)
                  .background(if (liveMemberCount > 0) RadarLiveEmerald else RadarOfflineRed)
            )
            Text(
              text = "TRAOM Map • ${mapStyle.label} • z$zoom",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
              color = TraomTextPrimary,
              maxLines = 1,
            )
          }
        }
        if (offlineMemberCount > 0) {
          Surface(
            color = Color(0xFF2B1215).copy(alpha = 0.90f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, RadarOfflineRed.copy(alpha = 0.7f)),
            shadowElevation = 3.dp,
            modifier = Modifier.testTag("map_offline_count_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(RadarOfflineRed))
              Text(
                text =
                  if (liveMemberCount == 0) "$offlineMemberCount Offline (Location Off)"
                  else "$offlineMemberCount Offline",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                color = Color(0xFFFCA5A5),
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // Bottom-left Live Radar Range HUD + Scale Bar + Zoom Readout
    val radarOuterRadiusPxForHud = (minOf(widthPx, heightPx) * 0.38f).coerceIn(140f, 360f)
    val metersPerPxHud = (156543.03392 * cos(Math.toRadians(centerLat.coerceIn(-80.0, 80.0)))) / 2.0.pow(zoom)
    val radarRangeLabel = remember(centerLat, zoom, radarOuterRadiusPxForHud) {
      formatRadarRangeLabel(metersPerPxHud * radarOuterRadiusPxForHud)
    }

    Column(
      modifier =
        Modifier.align(Alignment.BottomStart)
          .padding(start = 10.dp, bottom = bottomOverlayPadding),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (showRadarOverlay) {
        Surface(
          color = TraomSurface.copy(alpha = 0.90f),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
          shadowElevation = 4.dp,
          modifier = Modifier.testTag("map_radar_range_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(RadarLiveEmerald))
            Text(
              text = "RADAR • $radarRangeLabel",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
              color = TraomGold,
            )
          }
        }
      }

      if (!compactCardMode && offlineMemberCount > 0) {
        Surface(
          color = Color(0xFF2B1215).copy(alpha = 0.92f),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, RadarOfflineRed.copy(alpha = 0.7f)),
          shadowElevation = 3.dp,
          modifier = Modifier.testTag("map_offline_count_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(RadarOfflineRed))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "$offlineMemberCount Offline",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = Color(0xFFFCA5A5),
            )
          }
        }
      }

      val maxScalePx = with(density) { 88.dp.toPx() }
      val (scaleLabel, scaleWidthPx) = remember(centerLat, zoom, maxScalePx) {
        computeScaleBar(centerLat, zoom, maxScalePx)
      }
      val scaleWidthDp = with(density) { scaleWidthPx.toDp() }
      Surface(
        color = controlSurfaceColor.copy(alpha = 0.92f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, controlBorderColor),
        shadowElevation = 3.dp,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = scaleLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
            Box(
              modifier =
                Modifier.width(scaleWidthDp)
                  .height(4.dp)
                  .border(1.dp, TraomGold)
                  .background(TraomGold.copy(alpha = 0.25f))
            )
          }
          Text(
            text = "Z$zoom • ${mapStyle.label}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
            color = TraomTextSecondary,
          )
        }
      }
    }

    // Right-Side TRAOM Floating Controls (Layers, Radar Toggle, Zoom +/- up to Z20, Fit All)
    val controlBtnSize = if (compactCardMode) 40.dp else 48.dp
    val controlIconSize = if (compactCardMode) 20.dp else 22.dp
    Column(
      modifier =
        Modifier.align(Alignment.TopEnd)
          .padding(top = topOverlayPadding, end = 10.dp),
      verticalArrangement = Arrangement.spacedBy(if (compactCardMode) 7.dp else 9.dp),
      horizontalAlignment = Alignment.End,
    ) {
      // 1. Layers (Map Type) Circular FAB
      Surface(
        color = if (showMapTypePicker) TraomGold else controlSurfaceColor,
        shape = CircleShape,
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, if (showMapTypePicker) TraomGold else controlBorderColor),
      ) {
        IconButton(
          onClick = { showMapTypePicker = !showMapTypePicker },
          modifier = Modifier.size(controlBtnSize).testTag("map_toggle_style_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Layers,
            contentDescription = "Map type layers",
            tint = if (showMapTypePicker) TraomOnGold else TraomGold,
            modifier = Modifier.size(controlIconSize),
          )
        }
      }

      // 2. Live Radar Toggle FAB
      Surface(
        color = if (showRadarOverlay) TraomGold else controlSurfaceColor,
        shape = CircleShape,
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, if (showRadarOverlay) TraomGold else controlBorderColor),
      ) {
        IconButton(
          onClick = { showRadarOverlay = !showRadarOverlay },
          modifier = Modifier.size(controlBtnSize).testTag("map_toggle_radar_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Radar,
            contentDescription = if (showRadarOverlay) "Hide live crew radar" else "Show live crew radar",
            tint = if (showRadarOverlay) TraomOnGold else controlIconColor,
            modifier = Modifier.size(controlIconSize),
          )
        }
      }

      // 3. Deep Zoom + / - Vertical Capsule (Z3..Z20 down to 10m street level)
      Surface(
        color = controlSurfaceColor,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, controlBorderColor),
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          val canZoomIn = zoom < MAP_MAX_ZOOM
          val canZoomOut = zoom > MAP_MIN_ZOOM
          IconButton(
            onClick = { if (canZoomIn) onZoomChange((zoom + 1).coerceAtMost(MAP_MAX_ZOOM)) },
            enabled = canZoomIn,
            modifier = Modifier.size(controlBtnSize).testTag("map_zoom_in"),
          ) {
            Icon(
              Icons.Filled.Add,
              contentDescription = "Zoom in",
              tint = if (canZoomIn) TraomGold else TraomTextSecondary.copy(alpha = 0.4f),
              modifier = Modifier.size(controlIconSize),
            )
          }
          HorizontalDivider(color = controlBorderColor, modifier = Modifier.width(24.dp))
          IconButton(
            onClick = { if (canZoomOut) onZoomChange((zoom - 1).coerceAtLeast(MAP_MIN_ZOOM)) },
            enabled = canZoomOut,
            modifier = Modifier.size(controlBtnSize).testTag("map_zoom_out"),
          ) {
            Icon(
              Icons.Filled.Remove,
              contentDescription = "Zoom out",
              tint = if (canZoomOut) controlIconColor else TraomTextSecondary.copy(alpha = 0.4f),
              modifier = Modifier.size(controlIconSize),
            )
          }
        }
      }

      // 4. Fit All Crew FAB (when 2+ pins exist & not in compact card mode)
      if (!compactCardMode && onFitAllCrew != null && locations.size >= 2) {
        Surface(
          color = controlSurfaceColor,
          shape = CircleShape,
          shadowElevation = 5.dp,
          border = BorderStroke(1.dp, controlBorderColor),
        ) {
          IconButton(
            onClick = onFitAllCrew,
            modifier = Modifier.size(controlBtnSize).testTag("map_fit_all_crew_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Groups,
              contentDescription = "Show all crew on map",
              tint = TraomGold,
              modifier = Modifier.size(controlIconSize),
            )
          }
        }
      }
    }

    // Bottom-Right TRAOM FAB Pair: Recenter (My Location) + optional Gold Directions FAB
    Column(
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .padding(end = 10.dp, bottom = bottomOverlayPadding),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      horizontalAlignment = Alignment.End,
    ) {
      Surface(
        color = controlSurfaceColor,
        shape = CircleShape,
        shadowElevation = 6.dp,
        border = BorderStroke(1.2.dp, TraomGold.copy(alpha = 0.75f)),
      ) {
        IconButton(
          onClick = onRecenter,
          modifier = Modifier.size(if (compactCardMode) 44.dp else 50.dp).testTag("map_recenter_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.MyLocation,
            contentDescription = "Center on my location",
            tint = TraomGold,
            modifier = Modifier.size(if (compactCardMode) 21.dp else 23.dp),
          )
        }
      }

      if (!compactCardMode && onOpenDirections != null) {
        Surface(
          color = TraomGold,
          shape = RoundedCornerShape(16.dp),
          shadowElevation = 7.dp,
        ) {
          IconButton(
            onClick = onOpenDirections,
            modifier = Modifier.size(52.dp).testTag("map_directions_fab"),
          ) {
            Icon(
              imageVector = Icons.Filled.Directions,
              contentDescription = "Open turn-by-turn directions in Google Maps",
              tint = TraomOnGold,
              modifier = Modifier.size(26.dp),
            )
          }
        }
      }
    }

    // Floating TRAOM Map Style Selector Card (Dark | Street | Satellite | Terrain)
    AnimatedVisibility(
      visible = showMapTypePicker,
      enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.92f, animationSpec = tween(150)),
      exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.92f, animationSpec = tween(120)),
      modifier =
        Modifier.align(Alignment.TopEnd)
          .padding(top = topOverlayPadding + 56.dp, end = 68.dp),
    ) {
      Surface(
        color = TraomSurface.copy(alpha = 0.97f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
        shadowElevation = 10.dp,
        modifier = Modifier.width(248.dp).testTag("map_type_picker_card"),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Map Style",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
            )
            IconButton(
              onClick = { showMapTypePicker = false },
              modifier = Modifier.size(28.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close map style",
                tint = TraomTextSecondary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TraomMapStyle.entries.forEach { style ->
              val selected = style == mapStyle
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier =
                  Modifier.weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      mapStyle = style
                      showMapTypePicker = false
                    }
                    .padding(vertical = 2.dp)
                    .testTag("map_style_${style.name.lowercase()}"),
              ) {
                Box(
                  modifier =
                    Modifier.size(46.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(Brush.linearGradient(style.previewColors))
                      .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) TraomGold else TraomBorder,
                        shape = RoundedCornerShape(12.dp),
                      )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = style.label,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 10.sp,
                  ),
                  color = if (selected) TraomGold else TraomTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TraomCrewRadarOverlay(
  showRadar: Boolean,
  isDarkMap: Boolean,
  radarCenter: Offset,
  radarRadiusPx: Float,
  renderedMarkers: List<PreparedMapMarker>,
  topLeftWorldX: Double,
  topLeftWorldY: Double,
) {
  val hasLivePin = remember(renderedMarkers) { renderedMarkers.any { it.pin.isSharing } }
  val infiniteTransition = rememberInfiniteTransition(label = "traomCrewRadar")

  val sweepAngle by
    if (showRadar) {
      infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 4200, easing = LinearEasing), RepeatMode.Restart),
        label = "radarSweepAngle",
      )
    } else {
      remember { mutableFloatStateOf(0f) }
    }

  val pulseProgress by
    if (hasLivePin || showRadar) {
      infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Restart),
        label = "radarPulseRadius",
      )
    } else {
      remember { mutableFloatStateOf(0f) }
    }

  val ringColor = if (isDarkMap) TraomGold else Color(0xFFB4860B)
  val sweepGlowColor = if (isDarkMap) RadarLiveEmerald else Color(0xFF15803D)

  Canvas(modifier = Modifier.fillMaxSize()) {
    // 1. Live Crew Radar Scope (concentric range rings + crosshair + rotating sweep cone)
    if (showRadar && radarCenter.x in -radarRadiusPx..(size.width + radarRadiusPx) &&
      radarCenter.y in -radarRadiusPx..(size.height + radarRadiusPx)
    ) {
      val ringAlphaBoost = if (isDarkMap) 1.0f else 1.25f

      // Subtle radar dish ambient glow
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                ringColor.copy(alpha = (0.14f * ringAlphaBoost).coerceAtMost(0.24f)),
                sweepGlowColor.copy(alpha = (0.06f * ringAlphaBoost).coerceAtMost(0.14f)),
                Color.Transparent,
              ),
            center = radarCenter,
            radius = radarRadiusPx,
          ),
        radius = radarRadiusPx,
        center = radarCenter,
      )

      // 3 concentric range rings
      val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
      drawCircle(
        color = ringColor.copy(alpha = (0.42f * ringAlphaBoost).coerceAtMost(0.65f)),
        radius = radarRadiusPx * 0.33f,
        center = radarCenter,
        style = Stroke(width = 1.6f),
      )
      drawCircle(
        color = ringColor.copy(alpha = (0.34f * ringAlphaBoost).coerceAtMost(0.55f)),
        radius = radarRadiusPx * 0.66f,
        center = radarCenter,
        style = Stroke(width = 1.5f, pathEffect = dashEffect),
      )
      drawCircle(
        color = sweepGlowColor.copy(alpha = (0.46f * ringAlphaBoost).coerceAtMost(0.68f)),
        radius = radarRadiusPx,
        center = radarCenter,
        style = Stroke(width = 2.0f),
      )

      // Subtle N/S and E/W crosshair guides
      drawLine(
        color = ringColor.copy(alpha = 0.22f),
        start = Offset(radarCenter.x - radarRadiusPx, radarCenter.y),
        end = Offset(radarCenter.x + radarRadiusPx, radarCenter.y),
        strokeWidth = 1.2f,
      )
      drawLine(
        color = ringColor.copy(alpha = 0.22f),
        start = Offset(radarCenter.x, radarCenter.y - radarRadiusPx),
        end = Offset(radarCenter.x, radarCenter.y + radarRadiusPx),
        strokeWidth = 1.2f,
      )

      // Rotating 360-degree radar sweep beam + bright scanner needle
      rotate(degrees = sweepAngle, pivot = radarCenter) {
        drawArc(
          brush =
            Brush.sweepGradient(
              0.0f to Color.Transparent,
              0.74f to Color.Transparent,
              0.92f to sweepGlowColor.copy(alpha = if (isDarkMap) 0.16f else 0.20f),
              1.0f to TraomGold.copy(alpha = if (isDarkMap) 0.42f else 0.48f),
              center = radarCenter,
            ),
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = true,
          topLeft = Offset(radarCenter.x - radarRadiusPx, radarCenter.y - radarRadiusPx),
          size = Size(radarRadiusPx * 2f, radarRadiusPx * 2f),
        )
        drawLine(
          brush =
            Brush.linearGradient(
              colors = listOf(TraomGold.copy(alpha = 0.95f), sweepGlowColor.copy(alpha = 0.55f)),
              start = radarCenter,
              end = Offset(radarCenter.x + radarRadiusPx, radarCenter.y),
            ),
          start = radarCenter,
          end = Offset(radarCenter.x + radarRadiusPx, radarCenter.y),
          strokeWidth = 2.6f,
          cap = StrokeCap.Round,
        )
      }
    }

    // 2. Per-pin accuracy halo & live sonar pulse rings
    renderedMarkers.forEach { marker ->
      val px = (marker.worldX - topLeftWorldX).toFloat()
      val py = (marker.worldY - topLeftWorldY).toFloat()
      if (marker.isMe) {
        drawCircle(
          color = TraomGold.copy(alpha = 0.18f),
          radius = 32f,
          center = Offset(px, py),
        )
        drawCircle(
          color = TraomGold.copy(alpha = 0.42f),
          radius = 32f,
          center = Offset(px, py),
          style = Stroke(width = 1.5f),
        )
        if (marker.pin.isSharing) {
          drawCircle(
            color = RadarLiveEmerald.copy(alpha = (1f - pulseProgress) * 0.58f),
            radius = 18f + pulseProgress * 44f,
            center = Offset(px, py),
            style = Stroke(width = 2.6f),
          )
        }
      } else if (marker.pin.isSharing) {
        val pulseColor = if (marker.isSelected) TraomGold else RadarLiveEmerald
        drawCircle(
          color = pulseColor.copy(alpha = (1f - pulseProgress) * 0.48f),
          radius = 14f + pulseProgress * 32f,
          center = Offset(px, py),
          style = Stroke(width = 2.3f),
        )
      }
    }
  }
}

@Composable
private fun TraomSelfBeaconMarker(
  isSharing: Boolean,
  offsetProvider: () -> IntOffset,
  onClick: () -> Unit,
  testTag: String,
) {
  Box(
    modifier =
      Modifier.offset { offsetProvider() }
        .size(40.dp)
        .clip(CircleShape)
        .clickable(onClick = onClick)
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    // Dark obsidian outer ring + glowing TRAOM Gold live beacon core
    Box(
      modifier =
        Modifier.size(24.dp)
          .shadow(elevation = 6.dp, shape = CircleShape)
          .clip(CircleShape)
          .background(TraomSurface)
          .border(2.5.dp, if (isSharing) TraomGold else RadarOfflineGray, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier.size(12.dp)
            .clip(CircleShape)
            .background(if (isSharing) RadarLiveEmerald else RadarOfflineRed)
      )
    }
  }
}

@Composable
private fun TraomCrewAvatarPin(
  marker: PreparedMapMarker,
  offsetProvider: () -> IntOffset,
  onClick: () -> Unit,
) {
  val isSelected = marker.isSelected
  val isSharing = marker.pin.isSharing
  val photoBitmap = rememberBase64ImageBitmap(marker.photoBase64, targetMaxDimPx = 128)
  val pinColor = marker.pinAccentColor

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      Modifier.offset { offsetProvider() }
        .width(92.dp)
        .clickable(onClick = onClick)
        .testTag("map_pin_${marker.pin.uid}"),
  ) {
    // Crisp TRAOM floating name & distance label pill
    Surface(
      color =
        when {
          isSelected -> TraomGold
          else -> TraomSurface.copy(alpha = 0.94f)
        },
      shape = RoundedCornerShape(999.dp),
      shadowElevation = if (isSelected) 6.dp else 4.dp,
      border =
        BorderStroke(
          width = 1.dp,
          color =
            when {
              isSelected -> Color.White.copy(alpha = 0.85f)
              !isSharing -> RadarOfflineRed.copy(alpha = 0.75f)
              else -> TraomGold.copy(alpha = 0.65f)
            },
        ),
    ) {
      Text(
        text = marker.labelText,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp),
        color =
          when {
            isSelected -> TraomOnGold
            !isSharing -> Color(0xFFFCA5A5)
            else -> TraomTextPrimary
          },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
      )
    }

    Spacer(modifier = Modifier.height(2.dp))

    // Teardrop Crew Radar Pin with traveler photo / initials inside
    Box(
      modifier = Modifier.size(width = 40.dp, height = 46.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val headRadius = size.width * 0.44f
        val headCy = headRadius + 2f
        val tipY = size.height - 2f

        drawOval(
          color = Color.Black.copy(alpha = 0.34f),
          topLeft = Offset(cx - 8f, tipY - 3f),
          size = Size(16f, 6f),
        )

        val path =
          Path().apply {
            moveTo(cx, tipY)
            cubicTo(
              cx - headRadius * 0.35f,
              tipY - headRadius * 0.65f,
              cx - headRadius,
              headCy + headRadius * 0.55f,
              cx - headRadius,
              headCy,
            )
            arcTo(
              rect =
                Rect(
                  left = cx - headRadius,
                  top = headCy - headRadius,
                  right = cx + headRadius,
                  bottom = headCy + headRadius,
                ),
              startAngleDegrees = 180f,
              sweepAngleDegrees = 180f,
              forceMoveTo = false,
            )
            cubicTo(
              cx + headRadius,
              headCy + headRadius * 0.55f,
              cx + headRadius * 0.35f,
              tipY - headRadius * 0.65f,
              cx,
              tipY,
            )
            close()
          }
        drawPath(path = path, color = pinColor)
        drawPath(path = path, color = TraomSurface, style = Stroke(width = 2.5f))
      }

      // Circular avatar inside teardrop head
      Box(
        modifier =
          Modifier.padding(top = 5.dp)
            .size(28.dp)
            .clip(CircleShape)
            .background(if (isSharing) TraomSurfaceElevated else Color(0xFF2D2F34))
            .border(1.5.dp, if (isSelected) TraomGold else Color.White, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        if (photoBitmap != null) {
          Image(
            bitmap = photoBitmap,
            contentDescription = marker.pin.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        } else {
          Text(
            text = marker.initials.take(2),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
            color = if (isSharing) TraomGold else Color(0xFFE5E7EB),
          )
        }
      }

      // Live emerald / offline red status dot on pin shoulder
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(top = 3.dp, end = 2.dp)
            .size(10.dp)
            .clip(CircleShape)
            .background(if (isSharing) RadarLiveEmerald else TraomError)
            .border(1.5.dp, TraomSurface, CircleShape)
      )
    }
  }
}
