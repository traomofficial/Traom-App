package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.LiveLocation
import com.example.data.model.TravelerBadge
import com.example.data.model.Trip
import com.example.data.model.isActivelyLive
import com.example.ui.components.InBuiltCrewMapViewport
import com.example.ui.components.MAP_MAX_ZOOM
import com.example.ui.components.MAP_MIN_ZOOM
import com.example.ui.components.TraomAvatarBadge
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomEmptyState
import com.example.ui.components.TraomTopBar
import com.example.ui.components.formatDistanceLabel
import com.example.ui.components.haversineDistanceKm
import com.example.ui.components.openInGoogleMaps
import com.example.ui.components.traomResponsiveScreen
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomLiquidGlassTop
import com.example.ui.theme.TraomLiquidSpecularMuted
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.viewmodel.UiState
import com.example.util.takeLazyBatch
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ln
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val CREW_STATUS_PAGE_SIZE = 15
private val RadarLiveGreen = TraomGold
private val RadarOfflineRed = Color(0xFF635B4A)
private val RadarOfflineText = Color(0xFFA8A08E)

private val reverseGeocodeCache = ConcurrentHashMap<String, String>()

private data class CrewLocationStatus(
  val uid: String,
  val displayName: String,
  val pin: LiveLocation?,
  val badge: TravelerBadge?,
  val hasValidCoords: Boolean,
  val isLocationLive: Boolean,
  val distanceKm: Double?,
)

internal fun shouldPromptEnableDeviceLocation(
  isTripActive: Boolean,
  isDeviceLocationEnabled: Boolean,
): Boolean = isTripActive && !isDeviceLocationEnabled

@Suppress("DEPRECATION")
internal fun isDeviceLocationEnabled(context: Context): Boolean {
  val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
  return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
    runCatching { lm.isLocationEnabled }.getOrDefault(false)
  } else {
    runCatching {
      lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }.getOrDefault(false)
  }
}

private fun isRunningOnEmulator(): Boolean {
  val fp = Build.FINGERPRINT.lowercase()
  val model = Build.MODEL.lowercase()
  val product = Build.PRODUCT.lowercase()
  val hw = Build.HARDWARE.lowercase()
  val brand = Build.BRAND.lowercase()
  return fp.contains("generic") ||
    fp.contains("emulator") ||
    model.contains("emulator") ||
    model.contains("sdk_gphone") ||
    model.contains("android sdk built for") ||
    product.contains("sdk_gphone") ||
    product.contains("emulator") ||
    hw.contains("goldfish") ||
    hw.contains("ranchu") ||
    (brand.startsWith("generic") && Build.DEVICE.lowercase().startsWith("generic"))
}

@Suppress("DEPRECATION")
private suspend fun fetchReverseGeocodeArea(
  context: Context,
  lat: Double,
  lng: Double,
): String? {
  if (lat == 0.0 && lng == 0.0) return null
  val cacheKey = String.format(Locale.US, "%.2f,%.2f", lat, lng)
  reverseGeocodeCache[cacheKey]?.let { return it.ifBlank { null } }
  val label =
    withContext(Dispatchers.IO) {
      runCatching {
        if (!Geocoder.isPresent()) return@runCatching ""
        val geocoder = Geocoder(context, Locale.getDefault())
        val addr = geocoder.getFromLocation(lat, lng, 1)?.firstOrNull() ?: return@runCatching ""
        listOfNotNull(
          addr.subLocality ?: addr.locality ?: addr.subAdminArea,
          addr.adminArea,
          addr.countryCode,
        ).distinct().joinToString(", ")
      }.getOrDefault("")
    }
  if (label.isNotBlank()) {
    reverseGeocodeCache[cacheKey] = label
  }
  return label.ifBlank { null }
}

private fun computeBoundsCenterAndZoom(pins: List<LiveLocation>): Triple<Double, Double, Int>? {
  if (pins.isEmpty()) return null
  if (pins.size == 1) return Triple(pins[0].latitude, pins[0].longitude, 15)
  var minLat = Double.MAX_VALUE
  var maxLat = -Double.MAX_VALUE
  var minLng = Double.MAX_VALUE
  var maxLng = -Double.MAX_VALUE
  pins.forEach { p ->
    if (p.latitude < minLat) minLat = p.latitude
    if (p.latitude > maxLat) maxLat = p.latitude
    if (p.longitude < minLng) minLng = p.longitude
    if (p.longitude > maxLng) maxLng = p.longitude
  }
  val centerLat = (minLat + maxLat) / 2.0
  val centerLng = (minLng + maxLng) / 2.0
  val span = max(maxLat - minLat, maxLng - minLng).coerceAtLeast(0.002)
  val computedZoom = (ln(360.0 / (span * 1.9)) / ln(2.0)).toInt().coerceIn(MAP_MIN_ZOOM, 17)
  return Triple(centerLat, centerLng, computedZoom)
}

@Composable
fun LiveLocationScreen(
  tripState: UiState<Trip?>,
  locations: List<LiveLocation>,
  currentUserName: String,
  onBack: () -> Unit,
  onPublishLocation: (
    trip: Trip,
    displayName: String,
    lat: Double,
    lng: Double,
    accuracy: Double,
    isSharing: Boolean,
    isManual: Boolean,
  ) -> Unit,
  modifier: Modifier = Modifier,
  currentUserId: String = "",
  travelers: List<TravelerBadge> = emptyList(),
  onRequestMemberLocation: (trip: Trip, targetUid: String, targetName: String) -> Unit = { _, _, _ -> },
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val trip = (tripState as? UiState.Success)?.data
  val fusedLocationClient = remember(context) { LocationServices.getFusedLocationProviderClient(context) }
  val settingsClient = remember(context) { LocationServices.getSettingsClient(context) }
  val isEmulator = remember { isRunningOnEmulator() }

  var statusBanner by remember { mutableStateOf<String?>(null) }
  var isLiveTracking by remember { mutableStateOf(false) }
  var isDeviceGpsOn by remember { mutableStateOf(isDeviceLocationEnabled(context)) }
  var showEnableLocationDialog by remember { mutableStateOf(false) }
  var hasAutoPromptedPermission by remember(trip?.id) { mutableStateOf(false) }
  var hasAutoPromptedGpsOn by remember(trip?.id) { mutableStateOf(false) }
  var mapZoom by remember { mutableIntStateOf(14) }
  var selectedUid by remember { mutableStateOf<String?>(null) }
  var myDeviceCoord by remember { mutableStateOf<Pair<Double, Double>?>(null) }
  var liveTickMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var requestedMemberUids by remember(trip?.id) { mutableStateOf<Set<String>>(emptySet()) }

  // Live Location is permanent for all active trips and automatically stops once completed
  val isTripCompleted = trip != null && trip.status.equals("completed", ignoreCase = true)
  val isTripActive = trip != null && trip.status.equals("active", ignoreCase = true)

  LaunchedEffect(Unit) {
    while (true) {
      delay(15_000L)
      liveTickMillis = System.currentTimeMillis()
      isDeviceGpsOn = isDeviceLocationEnabled(context)
    }
  }

  val plottablePins =
    remember(locations) {
      locations.filter { it.latitude != 0.0 || it.longitude != 0.0 }
    }
  val myPin = locations.firstOrNull { it.uid == currentUserId }
  val myPlottablePin = plottablePins.firstOrNull { it.uid == currentUserId }
  val activeSelectedPin =
    plottablePins.firstOrNull { it.uid == selectedUid } ?: myPlottablePin ?: plottablePins.firstOrNull()

  val myReferenceCoord =
    myPlottablePin?.let { it.latitude to it.longitude } ?: myDeviceCoord

  var mapCenterLat by remember {
    mutableDoubleStateOf(activeSelectedPin?.latitude ?: myDeviceCoord?.first ?: 28.6139)
  }
  var mapCenterLng by remember {
    mutableDoubleStateOf(activeSelectedPin?.longitude ?: myDeviceCoord?.second ?: 77.2090)
  }
  var hasAutoCentered by remember { mutableStateOf(false) }

  LaunchedEffect(activeSelectedPin?.uid, activeSelectedPin?.latitude, activeSelectedPin?.longitude, myDeviceCoord) {
    val currentDeviceCoord = myDeviceCoord
    if (activeSelectedPin != null && (!hasAutoCentered || selectedUid == activeSelectedPin.uid)) {
      mapCenterLat = activeSelectedPin.latitude
      mapCenterLng = activeSelectedPin.longitude
      hasAutoCentered = true
    } else if (activeSelectedPin == null && !hasAutoCentered && currentDeviceCoord != null) {
      mapCenterLat = currentDeviceCoord.first
      mapCenterLng = currentDeviceCoord.second
      hasAutoCentered = true
    }
  }

  fun hasLocationPermission(): Boolean {
    val hasFine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val hasCoarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return hasFine || hasCoarse
  }

  @SuppressLint("MissingPermission")
  fun fetchImmediateFix(activeTrip: Trip) {
    if (!activeTrip.status.equals("active", ignoreCase = true)) return
    if (!hasLocationPermission()) return
    val gpsOn = isDeviceLocationEnabled(context)
    isDeviceGpsOn = gpsOn
    if (!gpsOn) {
      statusBanner = "Phone Location (GPS) is OFF. Turn on Location to share live GPS."
      return
    }
    val tokenSource = CancellationTokenSource()
    fusedLocationClient
      .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
      .addOnSuccessListener { loc ->
        if (loc != null) {
          myDeviceCoord = loc.latitude to loc.longitude
          statusBanner = "Live GPS active (±${loc.accuracy.toInt()}m)"
          onPublishLocation(
            activeTrip,
            currentUserName,
            loc.latitude,
            loc.longitude,
            loc.accuracy.toDouble(),
            true,
            true,
          )
        } else {
          fusedLocationClient.lastLocation.addOnSuccessListener { last ->
            if (last != null) {
              myDeviceCoord = last.latitude to last.longitude
              statusBanner = "Live GPS synced (±${last.accuracy.toInt()}m)"
              onPublishLocation(
                activeTrip,
                currentUserName,
                last.latitude,
                last.longitude,
                last.accuracy.toDouble(),
                true,
                true,
              )
            } else {
              statusBanner = "Acquiring GPS lock… make sure phone Location is turned on."
            }
          }
        }
      }
      .addOnFailureListener {
        statusBanner = "Something went wrong reading GPS. Please check that Location is ON and try again."
      }
  }

  val locationSettingsLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
      val enabledNow = result.resultCode == Activity.RESULT_OK || isDeviceLocationEnabled(context)
      isDeviceGpsOn = enabledNow
      if (enabledNow && trip != null && trip.status.equals("active", ignoreCase = true) && hasLocationPermission()) {
        showEnableLocationDialog = false
        isLiveTracking = true
        fetchImmediateFix(trip)
      } else if (!enabledNow) {
        statusBanner = "Phone Location is OFF. Please turn on Location for live updates."
        showEnableLocationDialog = true
      }
    }

  fun promptTurnOnDeviceLocation(activeTrip: Trip?) {
    val currentlyOn = isDeviceLocationEnabled(context)
    isDeviceGpsOn = currentlyOn
    if (currentlyOn) {
      showEnableLocationDialog = false
      if (activeTrip != null && activeTrip.status.equals("active", ignoreCase = true) && hasLocationPermission()) {
        isLiveTracking = true
        fetchImmediateFix(activeTrip)
      }
      return
    }
    if (activeTrip != null && !activeTrip.status.equals("active", ignoreCase = true)) {
      isLiveTracking = false
      showEnableLocationDialog = false
      return
    }
    statusBanner = "Your phone's Location is OFF. Please turn it on to share live GPS."
    val highAccuracyReq =
      LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 8000L)
        .setMinUpdateIntervalMillis(5000L)
        .build()
    val settingsReq =
      LocationSettingsRequest.Builder()
        .addLocationRequest(highAccuracyReq)
        .setAlwaysShow(true)
        .build()
    settingsClient
      .checkLocationSettings(settingsReq)
      .addOnSuccessListener {
        isDeviceGpsOn = isDeviceLocationEnabled(context)
        if (isDeviceGpsOn && activeTrip != null && activeTrip.status.equals("active", ignoreCase = true) && hasLocationPermission()) {
          showEnableLocationDialog = false
          isLiveTracking = true
          fetchImmediateFix(activeTrip)
        } else if (!isDeviceGpsOn) {
          showEnableLocationDialog = true
        }
      }
      .addOnFailureListener { exception ->
        if (exception is ResolvableApiException) {
          runCatching {
            val intentSenderRequest = IntentSenderRequest.Builder(exception.resolution).build()
            locationSettingsLauncher.launch(intentSenderRequest)
          }.onFailure {
            showEnableLocationDialog = true
          }
        } else {
          showEnableLocationDialog = true
        }
      }
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
      val granted =
        grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
          grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
      if (granted && trip != null && trip.status.equals("active", ignoreCase = true)) {
        val gpsOn = isDeviceLocationEnabled(context)
        isDeviceGpsOn = gpsOn
        if (gpsOn) {
          isLiveTracking = true
          fetchImmediateFix(trip)
        } else {
          promptTurnOnDeviceLocation(trip)
        }
      } else if (trip != null && trip.status.equals("completed", ignoreCase = true)) {
        isLiveTracking = false
        showEnableLocationDialog = false
        statusBanner = "Trip completed — live location sharing ended."
      } else {
        statusBanner = "Location permission is required for uninterrupted crew live updates."
      }
    }

  // Re-check device Location state whenever user returns from Android Settings / Quick Settings
  DisposableEffect(lifecycleOwner, trip?.id, trip?.status) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val gpsOn = isDeviceLocationEnabled(context)
        isDeviceGpsOn = gpsOn
        if (gpsOn) {
          showEnableLocationDialog = false
          if (trip != null && trip.status.equals("active", ignoreCase = true) && hasLocationPermission()) {
            isLiveTracking = true
            fetchImmediateFix(trip)
          }
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Automatically start continuous Live GPS or prompt user to turn on Location when opening Live Location
  LaunchedEffect(trip?.id, trip?.status) {
    val activeTrip = trip ?: return@LaunchedEffect
    if (activeTrip.status.equals("active", ignoreCase = true)) {
      val gpsOn = isDeviceLocationEnabled(context)
      isDeviceGpsOn = gpsOn
      if (hasLocationPermission()) {
        if (gpsOn) {
          isLiveTracking = true
          fetchImmediateFix(activeTrip)
        } else if (!hasAutoPromptedGpsOn) {
          hasAutoPromptedGpsOn = true
          promptTurnOnDeviceLocation(activeTrip)
        }
      } else if (!hasAutoPromptedPermission) {
        hasAutoPromptedPermission = true
        permissionLauncher.launch(
          arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
          )
        )
      }
    }
  }

  LaunchedEffect(trip?.id, trip?.status, myPin?.isSharing) {
    val activeTrip = trip ?: return@LaunchedEffect
    if (activeTrip.status.equals("completed", ignoreCase = true)) {
      showEnableLocationDialog = false
      if (isLiveTracking) {
        isLiveTracking = false
      }
      statusBanner = "Trip completed — live location sharing ended."
      if (myPin?.isSharing == true) {
        onPublishLocation(
          activeTrip,
          currentUserName,
          myPin.latitude,
          myPin.longitude,
          myPin.accuracyMeters,
          false,
          false,
        )
      }
    }
  }

  DisposableEffect(isLiveTracking, isDeviceGpsOn, trip?.id, trip?.status) {
    val activeTrip = trip
    if (
      !isLiveTracking ||
        !isDeviceGpsOn ||
        activeTrip == null ||
        !activeTrip.status.equals("active", ignoreCase = true) ||
        !hasLocationPermission()
    ) {
      onDispose {}
    } else {
      val request =
        LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 30_000L)
          .setMinUpdateIntervalMillis(20_000L)
          .setMinUpdateDistanceMeters(35f)
          .build()
      var lastCloudPublishAtMs = 0L
      var lastPublishedLat = Double.NaN
      var lastPublishedLng = Double.NaN
      val callback =
        object : LocationCallback() {
          override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            myDeviceCoord = loc.latitude to loc.longitude
            statusBanner = "Live GPS streaming (±${loc.accuracy.toInt()}m)"
            val nowMs = System.currentTimeMillis()
            val elapsedMs = nowMs - lastCloudPublishAtMs
            val movedMeters =
              if (lastPublishedLat.isNaN() || lastPublishedLng.isNaN()) {
                Float.MAX_VALUE
              } else {
                val dist = FloatArray(1)
                android.location.Location.distanceBetween(
                  lastPublishedLat,
                  lastPublishedLng,
                  loc.latitude,
                  loc.longitude,
                  dist,
                )
                dist[0]
              }
            val shouldSyncCloud =
              lastCloudPublishAtMs == 0L ||
                (elapsedMs >= 30_000L && movedMeters >= 35f) ||
                elapsedMs >= 120_000L
            if (!shouldSyncCloud) return
            lastCloudPublishAtMs = nowMs
            lastPublishedLat = loc.latitude
            lastPublishedLng = loc.longitude
            onPublishLocation(
              activeTrip,
              currentUserName,
              loc.latitude,
              loc.longitude,
              loc.accuracy.toDouble(),
              true,
              false,
            )
          }
        }
      @SuppressLint("MissingPermission")
      val started = runCatching {
        fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
      }
      if (started.isFailure) {
        statusBanner = "Could not start continuous GPS updates."
      }
      onDispose { fusedLocationClient.removeLocationUpdates(callback) }
    }
  }

  val travelerMap = remember(travelers) { travelers.associateBy { it.uid } }
  val travelerPhotos = remember(travelers) {
    travelers.mapNotNull { badge ->
      badge.photoBase64.takeIf { it.isNotBlank() }?.let { badge.uid to it }
    }.toMap()
  }
  val travelerInitials = remember(travelers) {
    travelers.mapNotNull { badge ->
      badge.avatarInitials.takeIf { it.isNotBlank() }?.let { badge.uid to it }
    }.toMap()
  }
  val locationMap = remember(locations) { locations.associateBy { it.uid } }

  val crewStatuses =
    remember(trip?.memberUids, isTripActive, locationMap, travelerMap, currentUserId, currentUserName, myReferenceCoord, liveTickMillis) {
      val allUids = (trip?.memberUids.orEmpty() + locationMap.keys).distinct()
      allUids
        .map { uid ->
          val pin = locationMap[uid]
          val badge = travelerMap[uid]
          val name =
            when {
              uid == currentUserId -> pin?.displayName?.ifBlank { currentUserName } ?: currentUserName
              pin != null && pin.displayName.isNotBlank() -> pin.displayName
              badge != null && badge.name.isNotBlank() -> badge.name
              else -> "Traveler ${uid.take(5)}"
            }
          val hasValidCoords = pin != null && (pin.latitude != 0.0 || pin.longitude != 0.0)
          val isLocationLive = isTripActive && pin.isActivelyLive(liveTickMillis)
          val distanceKm =
            if (hasValidCoords && myReferenceCoord != null && uid != currentUserId && pin != null) {
              haversineDistanceKm(
                myReferenceCoord.first,
                myReferenceCoord.second,
                pin.latitude,
                pin.longitude,
              )
            } else {
              null
            }
          CrewLocationStatus(
            uid = uid,
            displayName = name,
            pin = pin,
            badge = badge,
            hasValidCoords = hasValidCoords,
            isLocationLive = isLocationLive,
            distanceKm = distanceKm,
          )
        }
        .sortedWith(
          compareByDescending<CrewLocationStatus> { it.isLocationLive }
            .thenByDescending { it.uid == currentUserId }
            .thenBy { it.displayName.lowercase() }
        )
    }
  val liveMemberCount = remember(crewStatuses) { crewStatuses.count { it.isLocationLive } }
  val offlineMemberCount = remember(crewStatuses) { crewStatuses.count { !it.isLocationLive } }

  val listState = rememberLazyListState()
  var visibleCrewLimit by remember(trip?.id) { mutableIntStateOf(CREW_STATUS_PAGE_SIZE) }
  val visibleCrewStatuses =
    remember(crewStatuses, visibleCrewLimit) {
      takeLazyBatch(crewStatuses, visibleCrewLimit)
    }
  val hasMoreCrew = crewStatuses.size > visibleCrewStatuses.size
  val shouldLoadMoreCrew by
    remember(hasMoreCrew) {
      derivedStateOf {
        if (!hasMoreCrew) return@derivedStateOf false
        val layoutInfo = listState.layoutInfo
        val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        layoutInfo.totalItemsCount > 0 && lastVisibleIndex >= layoutInfo.totalItemsCount - 3
      }
    }
  LaunchedEffect(shouldLoadMoreCrew) {
    if (shouldLoadMoreCrew) {
      visibleCrewLimit += CREW_STATUS_PAGE_SIZE
    }
  }

  fun triggerShareLiveGps(activeTrip: Trip) {
    if (!activeTrip.status.equals("active", ignoreCase = true)) {
      isLiveTracking = false
      showEnableLocationDialog = false
      statusBanner = "Trip completed — live location sharing ended."
      return
    }
    if (!hasLocationPermission()) {
      permissionLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_FINE_LOCATION,
          Manifest.permission.ACCESS_COARSE_LOCATION,
        )
      )
      return
    }
    if (shouldPromptEnableDeviceLocation(isTripActive = true, isDeviceLocationEnabled = isDeviceLocationEnabled(context))) {
      promptTurnOnDeviceLocation(activeTrip)
      return
    }
    isDeviceGpsOn = true
    isLiveTracking = true
    fetchImmediateFix(activeTrip)
  }

  // Phone Location (GPS) OFF Dialog Prompt
  if (showEnableLocationDialog && isTripActive) {
    AlertDialog(
      onDismissRequest = { showEnableLocationDialog = false },
      containerColor = TraomSurface,
      titleContentColor = TraomTextPrimary,
      textContentColor = TraomTextSecondary,
      shape = RoundedCornerShape(22.dp),
      icon = {
        Surface(
          color = RadarOfflineRed.copy(alpha = 0.16f),
          shape = CircleShape,
          modifier = Modifier.size(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.LocationOff,
              contentDescription = "Location is turned off",
              tint = RadarOfflineText,
              modifier = Modifier.size(26.dp),
            )
          }
        }
      },
      title = {
        Text(
          text = "Turn On Phone Location",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        )
      },
      text = {
        Text(
          text =
            "Your phone's Location (GPS) is currently OFF. Turn on Location so your crew can see your live position on the map without interruption.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showEnableLocationDialog = false
            runCatching {
              context.startActivity(
                Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              )
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.testTag("enable_location_settings_button"),
        ) {
          Text("Turn On Location", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showEnableLocationDialog = false },
          modifier = Modifier.testTag("dismiss_location_dialog_button"),
        ) {
          Text("Not Now", color = TraomTextSecondary)
        }
      },
    )
  }

  if (trip == null) {
    Column(
      modifier =
        modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
        TraomTopBar(title = "Live Location & Map", subtitle = "Crew radar", onBack = onBack)
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
          TraomEmptyState(
            icon = Icons.Filled.LocationOn,
            title = "No Active Trip Selected",
            message = "Create or open a group trip to share and view live crew locations on Maps.",
          )
        }
      }
    }
    return
  }

  val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
  val selectedArea by produceState<String?>(
    initialValue = null,
    activeSelectedPin?.latitude ?: 0.0,
    activeSelectedPin?.longitude ?: 0.0,
  ) {
    value =
      if (activeSelectedPin != null) {
        fetchReverseGeocodeArea(context, activeSelectedPin.latitude, activeSelectedPin.longitude)
      } else {
        null
      }
  }
  val selectedMemberStatus =
    crewStatuses.firstOrNull { it.uid == activeSelectedPin?.uid }
      ?: crewStatuses.firstOrNull { it.uid == currentUserId }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .statusBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      // Classic Header matching reference screenshot
      TraomTopBar(
        title = "Live Location & Map",
        subtitle = "${trip.name} • $liveMemberCount Live • $offlineMemberCount Offline",
        onBack = onBack,
      )

      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp + navBottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. Main Carded Interactive Map + Selected Member Strip + Crew Chips + Share Live GPS Button
        item(key = "live_location_map_card") {
          Surface(
            color = TraomLiquidGlassTop,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, TraomLiquidSpecularMuted),
            modifier = Modifier.fillMaxWidth().testTag("live_map_main_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              // Interactive Satellite / Radar / Street Map inside rounded card frame
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(338.dp)
                    .clip(RoundedCornerShape(16.dp)),
              ) {
                InBuiltCrewMapViewport(
                  locations = plottablePins,
                  currentUserId = currentUserId,
                  selectedUid = activeSelectedPin?.uid,
                  centerLat = mapCenterLat,
                  centerLng = mapCenterLng,
                  zoom = mapZoom,
                  referenceLatLng = myReferenceCoord,
                  liveMemberCount = liveMemberCount,
                  offlineMemberCount = offlineMemberCount,
                  travelerPhotos = travelerPhotos,
                  travelerInitials = travelerInitials,
                  topOverlayPadding = 10.dp,
                  bottomOverlayPadding = 10.dp,
                  compactCardMode = true,
                  onPanDelta = { newLat, newLng ->
                    mapCenterLat = newLat
                    mapCenterLng = newLng
                  },
                  onZoomChange = { nextZoom -> mapZoom = nextZoom.coerceIn(MAP_MIN_ZOOM, MAP_MAX_ZOOM) },
                  onRecenter = {
                    val currentDeviceCoord = myDeviceCoord
                    val target = myPlottablePin ?: activeSelectedPin ?: plottablePins.firstOrNull()
                    if (isTripActive) {
                      triggerShareLiveGps(trip)
                    }
                    if (target != null) {
                      selectedUid = target.uid
                      mapCenterLat = target.latitude
                      mapCenterLng = target.longitude
                      mapZoom = mapZoom.coerceAtLeast(16)
                    } else if (currentDeviceCoord != null) {
                      mapCenterLat = currentDeviceCoord.first
                      mapCenterLng = currentDeviceCoord.second
                      mapZoom = mapZoom.coerceAtLeast(16)
                    }
                  },
                  onFitAllCrew = {
                    val bounds = computeBoundsCenterAndZoom(plottablePins)
                    if (bounds != null) {
                      mapCenterLat = bounds.first
                      mapCenterLng = bounds.second
                      mapZoom = bounds.third
                    }
                  },
                  onOpenDirections = null,
                  onSelectPin = { pin ->
                    selectedUid = pin.uid
                    mapCenterLat = pin.latitude
                    mapCenterLng = pin.longitude
                  },
                  modifier = Modifier.fillMaxSize(),
                )
              }

              // Persistent read-only notice once the trip is completed
              if (isTripCompleted) {
                Surface(
                  color = TraomSurfaceElevated,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, TraomBorder),
                  modifier = Modifier.fillMaxWidth().testTag("trip_location_completed_banner"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Lock,
                      contentDescription = "Live location ended",
                      tint = TraomGold,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "Trip completed — live location sharing ended",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TraomTextPrimary,
                      )
                      Text(
                        text = "Last saved locations remain visible in read-only mode.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TraomTextSecondary,
                      )
                    }
                  }
                }
              }

              // Phone Location (GPS) OFF Warning Banner with 1-tap Turn On
              if (isTripActive && !isDeviceGpsOn) {
                Surface(
                  color = Color(0xFF2B1215),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, RadarOfflineRed.copy(alpha = 0.7f)),
                  modifier = Modifier.fillMaxWidth().testTag("device_location_off_banner"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.LocationOff,
                      contentDescription = "Location off",
                      tint = RadarOfflineText,
                      modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "Phone Location is OFF",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TraomTextPrimary,
                      )
                      Text(
                        text = "Turn on device GPS so your crew receives live updates.",
                        style = MaterialTheme.typography.labelSmall,
                        color = RadarOfflineText,
                      )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                      onClick = { promptTurnOnDeviceLocation(trip) },
                      color = TraomGold,
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.testTag("banner_turn_on_location_button"),
                    ) {
                      Text(
                        text = "Turn On",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TraomOnGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                      )
                    }
                  }
                }
              }

              // Selected Member Location Info Card (matching reference screenshot red/gold bordered banner)
              if (activeSelectedPin != null) {
                val isSelectedLive = isTripActive && (selectedMemberStatus?.isLocationLive ?: activeSelectedPin.isActivelyLive(liveTickMillis))
                val selectedTitle =
                  buildString {
                    append(
                      if (activeSelectedPin.uid == currentUserId) "${activeSelectedPin.displayName} (You)"
                      else activeSelectedPin.displayName
                    )
                    if (!selectedArea.isNullOrBlank()) {
                      append(" • ")
                      append(selectedArea)
                    }
                  }
                val coordStr = String.format(Locale.US, "%.5f, %.5f", activeSelectedPin.latitude, activeSelectedPin.longitude)
                val selectedSub =
                  if (isSelectedLive) {
                    "Live GPS • ±${activeSelectedPin.accuracyMeters.toInt()}m • $coordStr • Tap for Maps"
                  } else {
                    "Location off • OFFLINE • $coordStr • Tap for Maps"
                  }
                Surface(
                  onClick = {
                    openInGoogleMaps(
                      context,
                      activeSelectedPin.latitude,
                      activeSelectedPin.longitude,
                      activeSelectedPin.displayName,
                    )
                  },
                  color = if (isSelectedLive) com.example.ui.theme.TraomGreenTintBg else com.example.ui.theme.TraomRedTintBg,
                  shape = RoundedCornerShape(14.dp),
                  border =
                    BorderStroke(
                      1.dp,
                      if (isSelectedLive) RadarLiveGreen.copy(alpha = 0.55f) else RadarOfflineRed.copy(alpha = 0.6f),
                    ),
                  modifier = Modifier.fillMaxWidth().testTag("live_map_selected_banner"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Map,
                      contentDescription = "Open in Google Maps",
                      tint = if (isSelectedLive) RadarLiveGreen else RadarOfflineText,
                      modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                          text = selectedTitle,
                          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                          color = TraomTextPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                          color =
                            if (isSelectedLive) RadarLiveGreen.copy(alpha = 0.18f)
                            else RadarOfflineRed.copy(alpha = 0.22f),
                          shape = RoundedCornerShape(6.dp),
                        ) {
                          Text(
                            text = if (isSelectedLive) "LIVE" else "OFFLINE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = if (isSelectedLive) RadarLiveGreen else RadarOfflineText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                          )
                        }
                      }
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = selectedSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelectedLive) TraomGold else RadarOfflineText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (!isSelectedLive && isTripActive && activeSelectedPin.uid != currentUserId && trip != null) {
                      val alreadyPinged = activeSelectedPin.uid in requestedMemberUids
                      Spacer(modifier = Modifier.width(8.dp))
                      Surface(
                        onClick = {
                          requestedMemberUids = requestedMemberUids + activeSelectedPin.uid
                          onRequestMemberLocation(trip, activeSelectedPin.uid, activeSelectedPin.displayName)
                        },
                        color = if (alreadyPinged) TraomSuccess.copy(alpha = 0.18f) else TraomGold,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (alreadyPinged) TraomSuccess else TraomGold),
                        modifier = Modifier.heightIn(min = 38.dp).testTag("banner_request_live_${activeSelectedPin.uid}"),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Icon(
                            imageVector = if (alreadyPinged) Icons.Filled.Check else Icons.Filled.NotificationsActive,
                            contentDescription = "Request live location",
                            tint = if (alreadyPinged) TraomSuccess else TraomOnGold,
                            modifier = Modifier.size(14.dp),
                          )
                          Spacer(modifier = Modifier.width(4.dp))
                          Text(
                            text = if (alreadyPinged) "Sent" else "Request",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (alreadyPinged) TraomSuccess else TraomOnGold,
                            maxLines = 1,
                          )
                        }
                      }
                    }
                  }
                }
              } else if (!statusBanner.isNullOrBlank()) {
                Surface(
                  color = TraomSurfaceElevated,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, TraomBorder),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = statusBanner.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  )
                }
              }

              // Live / Offline Dot Legend Row
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 2.dp),
              ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(RadarLiveGreen))
                Text(
                  text = "$liveMemberCount Live",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = RadarLiveGreen,
                )
                Text("•", style = MaterialTheme.typography.labelMedium, color = TraomTextSecondary)
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(RadarOfflineRed))
                Text(
                  text = "$offlineMemberCount Offline",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = RadarOfflineText,
                )
              }

              // Horizontal Crew Quick-Select Chips (Gold selected pill + Red/Green outlined pills)
              if (crewStatuses.isNotEmpty()) {
                LazyRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  items(crewStatuses, key = { it.uid }, contentType = { "crew_chip" }) { member ->
                    val selected =
                      (member.hasValidCoords && member.uid == activeSelectedPin?.uid) ||
                        (activeSelectedPin == null && member.uid == currentUserId)
                    val chipName =
                      if (member.uid == currentUserId) "You"
                      else member.displayName.substringBefore(" ")
                    val chipText =
                      when {
                        member.isLocationLive && member.uid != currentUserId && member.distanceKm != null ->
                          "$chipName • ${formatDistanceLabel(member.distanceKm).removeSuffix(" away")}"
                        member.isLocationLive -> "$chipName • LIVE"
                        else -> "$chipName • OFFLINE"
                      }
                    Surface(
                      onClick = {
                        val pin = member.pin
                        if (pin != null && member.hasValidCoords) {
                          selectedUid = member.uid
                          mapCenterLat = pin.latitude
                          mapCenterLng = pin.longitude
                          if (mapZoom < 14) mapZoom = 15
                        } else {
                          statusBanner = "${member.displayName} has not shared a GPS fix yet"
                        }
                      },
                      color = if (selected) TraomGold else com.example.ui.theme.TraomRedTintBg,
                      shape = RoundedCornerShape(14.dp),
                      border =
                        BorderStroke(
                          1.dp,
                          when {
                            selected -> TraomGold
                            member.isLocationLive -> RadarLiveGreen.copy(alpha = 0.65f)
                            else -> RadarOfflineRed.copy(alpha = 0.55f)
                          },
                        ),
                      modifier = Modifier.testTag("map_crew_chip_${member.uid}"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                      ) {
                        Box(
                          modifier =
                            Modifier.size(8.dp)
                              .clip(CircleShape)
                              .background(
                                when {
                                  member.isLocationLive -> RadarLiveGreen
                                  else -> RadarOfflineRed
                                }
                              )
                        )
                        Text(
                          text = chipText,
                          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                          color =
                            when {
                              selected -> TraomOnGold
                              member.isLocationLive -> TraomTextPrimary
                              else -> RadarOfflineText
                            },
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }
                }
              }

              // Primary Full-Width Gold CTA Button: Share Live GPS
              Button(
                onClick = {
                  if (isTripActive) {
                    triggerShareLiveGps(trip)
                  }
                },
                enabled = isTripActive,
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("share_live_location_button"),
                shape = RoundedCornerShape(16.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = TraomGold,
                    contentColor = TraomOnGold,
                    disabledContainerColor = TraomSurfaceElevated,
                    disabledContentColor = TraomTextSecondary,
                  ),
              ) {
                Icon(
                  imageVector =
                    when {
                      isTripCompleted -> Icons.Filled.Lock
                      !isDeviceGpsOn && isTripActive -> Icons.Filled.LocationOff
                      else -> Icons.Filled.MyLocation
                    },
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text =
                    when {
                      !isTripActive -> "Trip Completed • Location Ended"
                      !isDeviceGpsOn -> "Turn On Location & Share GPS"
                      else -> "Share Live GPS"
                    },
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              if (isEmulator && myPin != null && myPin.longitude < -100.0) {
                Surface(
                  color = TraomGoldSoft,
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = "Emulator virtual GPS active. Install APK on a physical phone to stream real local GPS.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }
        }

        // 2. Crew Location Status Section Header
        item(key = "crew_location_status_header") {
          Text(
            text = "Crew Location Status (${crewStatuses.size})",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
            modifier = Modifier.padding(top = 4.dp),
          )
        }

        // 3. Crew Status Cards
        if (crewStatuses.isEmpty()) {
          item(key = "crew_location_empty") {
            TraomCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "Waiting for crew members to share their live GPS position.",
                style = MaterialTheme.typography.bodyMedium,
                color = TraomTextSecondary,
              )
            }
          }
        } else {
          items(
            visibleCrewStatuses,
            key = { it.uid },
            contentType = { "crew_status_card" },
          ) { member ->
            CrewStatusLocationCard(
              member = member,
              currentUserId = currentUserId,
              isDeviceGpsOn = isDeviceGpsOn,
              context = context,
              canRequestLive = isTripActive && trip != null && member.uid != currentUserId && !member.isLocationLive,
              alreadyRequested = member.uid in requestedMemberUids,
              onRequestLive = {
                if (trip != null) {
                  requestedMemberUids = requestedMemberUids + member.uid
                  onRequestMemberLocation(trip, member.uid, member.displayName)
                }
              },
              onSelectMember = { selected ->
                val pin = selected.pin
                if (selected.hasValidCoords && pin != null) {
                  selectedUid = selected.uid
                  mapCenterLat = pin.latitude
                  mapCenterLng = pin.longitude
                  mapZoom = mapZoom.coerceAtLeast(16)
                } else {
                  statusBanner = "${selected.displayName} has not shared a GPS fix yet"
                }
              },
            )
          }
          if (hasMoreCrew) {
            item(key = "crew_status_load_more", contentType = "load_more") {
              val remaining = crewStatuses.size - visibleCrewStatuses.size
              Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = { visibleCrewLimit += CREW_STATUS_PAGE_SIZE }) {
                  Text(
                    text = "Load $remaining more crew member${if (remaining == 1) "" else "s"}",
                    color = TraomGold,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CrewStatusLocationCard(
  member: CrewLocationStatus,
  currentUserId: String,
  isDeviceGpsOn: Boolean,
  context: Context,
  canRequestLive: Boolean,
  alreadyRequested: Boolean,
  onRequestLive: () -> Unit,
  onSelectMember: (CrewLocationStatus) -> Unit,
) {
  val pin = member.pin
  val firstName = member.displayName.substringBefore(" ").ifBlank { member.displayName }
  val statusSubtitle =
    when {
      member.uid == currentUserId && member.isLocationLive ->
        "Your live pin • ±${pin?.accuracyMeters?.toInt() ?: 0}m"
      member.uid == currentUserId && !isDeviceGpsOn ->
        "Your phone location is OFF • Tap Turn On Location"
      member.uid == currentUserId ->
        "Your live location is OFF • Tap Share Live GPS"
      member.isLocationLive && member.distanceKm != null ->
        "${formatDistanceLabel(member.distanceKm)} • ±${pin?.accuracyMeters?.toInt() ?: 0}m"
      member.isLocationLive ->
        "Live GPS active"
      member.hasValidCoords ->
        "Location turned off • OFFLINE" +
          (member.distanceKm?.let { " • ${formatDistanceLabel(it)}" } ?: "")
      else ->
        "Location not turned on • OFFLINE"
    }

  val pinArea by produceState<String?>(
    initialValue = null,
    pin?.latitude ?: 0.0,
    pin?.longitude ?: 0.0,
    member.hasValidCoords,
  ) {
    value =
      if (pin != null && member.hasValidCoords) {
        fetchReverseGeocodeArea(context, pin.latitude, pin.longitude)
      } else {
        null
      }
  }

  TraomCard(
    modifier = Modifier.fillMaxWidth().testTag("crew_location_card_${member.uid}"),
    contentPadding = PaddingValues(14.dp),
    onClick = { onSelectMember(member) },
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      TraomAvatarBadge(
        initials = member.badge?.avatarInitials ?: member.displayName.take(2),
        size = 44.dp,
        highlighted = member.isLocationLive,
        photoBase64 = member.badge?.photoBase64,
        isOnline = member.isLocationLive,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text =
              if (member.uid == currentUserId) "${member.displayName} (You)"
              else member.displayName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Surface(
            color =
              if (member.isLocationLive) TraomSuccess.copy(alpha = 0.16f)
              else RadarOfflineRed.copy(alpha = 0.16f),
            shape = RoundedCornerShape(999.dp),
            border =
              BorderStroke(
                1.dp,
                if (member.isLocationLive) TraomSuccess.copy(alpha = 0.55f)
                else RadarOfflineRed.copy(alpha = 0.55f),
              ),
          ) {
            Text(
              text = if (member.isLocationLive) "LIVE" else "OFFLINE",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
              color = if (member.isLocationLive) TraomSuccess else RadarOfflineText,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = statusSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = if (member.isLocationLive) TraomGold else RadarOfflineText,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        if (pin != null && member.hasValidCoords) {
          Text(
            text =
              buildString {
                if (!pinArea.isNullOrBlank()) {
                  append(pinArea)
                  append(" • ")
                }
                append(String.format(Locale.US, "%.5f, %.5f", pin.latitude, pin.longitude))
              },
            style = MaterialTheme.typography.labelSmall,
            color = TraomTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        } else {
          Text(
            text = "Waiting for $firstName to open Live Location",
            style = MaterialTheme.typography.labelSmall,
            color = TraomTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      if (pin != null && member.hasValidCoords && !canRequestLive) {
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          onClick = { openInGoogleMaps(context, pin.latitude, pin.longitude, member.displayName) },
          color = TraomGoldSoft,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.5f)),
          modifier = Modifier.heightIn(min = 40.dp).testTag("crew_maps_button_${member.uid}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.Map,
              contentDescription = "Open in Google Maps",
              tint = TraomGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "Maps",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    }
    if (canRequestLive) {
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          onClick = onRequestLive,
          color = if (alreadyRequested) TraomSuccess.copy(alpha = 0.16f) else TraomGold,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, if (alreadyRequested) TraomSuccess else TraomGold),
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 44.dp)
              .testTag("crew_request_live_button_${member.uid}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = if (alreadyRequested) Icons.Filled.Check else Icons.Filled.NotificationsActive,
              contentDescription = "Request ${member.displayName} to turn on live location",
              tint = if (alreadyRequested) TraomSuccess else TraomOnGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (alreadyRequested) "Request Sent • Ping Again" else "Request Live Location",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = if (alreadyRequested) TraomSuccess else TraomOnGold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        if (pin != null && member.hasValidCoords) {
          Surface(
            onClick = { openInGoogleMaps(context, pin.latitude, pin.longitude, member.displayName) },
            color = TraomGoldSoft,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.5f)),
            modifier = Modifier.heightIn(min = 44.dp).testTag("crew_maps_button_${member.uid}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.Map,
                contentDescription = "Open last pin in Google Maps",
                tint = TraomGold,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = "Last Pin",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }
    }
  }
}
