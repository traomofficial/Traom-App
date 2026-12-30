package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Refresh
import android.content.Intent
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AiFareUiState
import com.example.ai.AiFareViewModel
import com.example.ai.applyAiFareOverrideToRouteQuote
import com.example.data.model.BudgetEstimate
import com.example.data.model.Trip
import com.example.ui.components.traomResponsiveScreen
import com.example.util.autoCapitalizeFirstLetter
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class TravelStyleTier(
  val label: String,
  val subtitle: String,
  val multiplier: Double,
) {
  BACKPACKER("Backpacker", "Hostels & buses", 0.65),
  BUDGET("Budget", "Standard stays", 1.0),
  COMFORT("Comfort", "3★–4★ hotels", 1.65),
  LUXURY("Luxury", "Resorts & cabs", 2.85),
}

enum class TransportPreference(
  val label: String,
  val icon: ImageVector,
) {
  BIKE("Bike", Icons.Filled.TwoWheeler),
  CAR("Car", Icons.Filled.DirectionsCar),
  BUS("Bus", Icons.Filled.DirectionsBus),
  TRAIN("Train", Icons.Filled.Train),
  FLIGHT("Flight", Icons.Filled.Flight),
}

data class SmartBudgetBreakdown(
  val matchedLabel: String,
  val transportTotal: Double,
  val stayPerNight: Double,
  val foodPerPersonDay: Double,
  val activitiesTotal: Double,
  val bufferPercent: Int,
  val totalCost: Double,
  val perPersonCost: Double,
  val summaryNote: String,
)

private fun parseInrHint(hint: String): Double? {
  val digits = hint.filter { it.isDigit() }
  return digits.toDoubleOrNull()?.takeIf { it > 0.0 }
}

private fun roundCleanForCurrency(amount: Double, currency: String): Double =
  when (currency) {
    "USD", "EUR" -> ((amount / 5.0).roundToLong() * 5L).toDouble().coerceAtLeast(5.0)
    else -> ((amount / 50.0).roundToLong() * 50L).toDouble().coerceAtLeast(50.0)
  }

fun computeSmartBudgetEstimate(
  destination: String,
  days: Int,
  travelers: Int,
  style: TravelStyleTier = TravelStyleTier.BUDGET,
  transportMode: TransportPreference = TransportPreference.TRAIN,
  currency: String = "INR",
  vibeFallback: String = "",
  onlineQuote: OnlineHotelFoodQuote? = null,
  origin: String = "",
  routeFares: RouteFareQuote? = null,
  irctcClass: IrctcTrainClass = IrctcTrainClass.THREE_A,
  busCoachType: BusCoachType = BusCoachType.AC_SEATER,
  season: TripSeasonTier = TripSeasonTier.NORMAL,
  stayTierIdx: Int? = null,
  foodTierIdx: Int? = null,
): SmartBudgetBreakdown {
  val safeDays = days.coerceIn(1, 365)
  val safeTravelers = travelers.coerceIn(1, 100)
  val q = destination.trim().lowercase()

  val curatedMatch =
    if (q.isNotBlank()) {
      EXPLORE_DESTINATIONS.firstOrNull { it.name.equals(q, ignoreCase = true) }
        ?: EXPLORE_DESTINATIONS.firstOrNull {
          it.name.lowercase().contains(q) || q.contains(it.name.lowercase().substringBefore(" "))
        }
        ?: EXPLORE_DESTINATIONS.firstOrNull { it.region.lowercase().contains(q) }
    } else {
      null
    }

  val internationalKeywords =
    listOf(
      "bali", "thailand", "vietnam", "sri lanka", "bhutan", "nepal", "georgia", "azerbaijan",
      "kazakhstan", "oman", "turkey", "japan", "korea", "malaysia", "switzerland", "morocco",
      "egypt", "dubai", "uae", "singapore", "maldives", "europe", "paris", "london", "italy",
    )
  val isInternational =
    curatedMatch?.category.equals("International", ignoreCase = true) ||
      internationalKeywords.any { q.contains(it) }

  val isAdventureOrMountain =
    curatedMatch?.category in listOf("Mountains", "Adventure") ||
      vibeFallback.equals("mountains", ignoreCase = true) ||
      vibeFallback.equals("adventure", ignoreCase = true) ||
      q.contains("manali") || q.contains("ladakh") || q.contains("spiti") || q.contains("rishikesh")

  val effectiveRoute =
    routeFares
      ?: if (origin.isNotBlank() && destination.isNotBlank()) {
        TravelRoutePricingEngine.computeRouteQuoteForNames(
          originQuery = origin,
          destinationQuery = destination,
          matchedPlace = curatedMatch,
          irctcClass = irctcClass,
          busCoachType = busCoachType,
        )
      } else {
        null
      }

  val baseQuote =
    onlineQuote ?: OnlineDestinationPriceCache.cachedOrBaseline(destination, curatedMatch)
  val resolvedQuote = baseQuote.withRouteFares(effectiveRoute)

  val perPersonBaseTransportInr =
    if (isInternational) {
      resolvedQuote.flightRoundTripInr.toDouble()
    } else {
      when (transportMode) {
        TransportPreference.BIKE -> {
          val bikes = ((safeTravelers + 1) / 2).coerceAtLeast(1)
          val extraDaysFuel = ((safeDays - 3).coerceAtLeast(0)) * 450.0
          val perBike = resolvedQuote.bikeRoundTripInr.toDouble() + extraDaysFuel
          (perBike * bikes) / safeTravelers
        }
        TransportPreference.CAR -> {
          val oneWayKm = effectiveRoute?.roadDistanceKm?.coerceAtLeast(30) ?: 220
          val fuelCalc =
            computeFuelTripCost(
              oneWayKm = oneWayKm,
              mileage = FuelType.PETROL.defaultCarMileage,
              fuelType = FuelType.PETROL,
              transportMode = TransportPreference.CAR,
              travelers = safeTravelers,
            )
          fuelCalc.totalCostInr / safeTravelers
        }
        TransportPreference.BUS -> resolvedQuote.busRoundTripInr.toDouble()
        TransportPreference.TRAIN -> resolvedQuote.trainRoundTripInr.toDouble()
        TransportPreference.FLIGHT -> resolvedQuote.flightRoundTripInr.toDouble()
      }
    }
  val hasExplicitRouteFare = effectiveRoute != null
  val transportStyleFactor =
    if (hasExplicitRouteFare) {
      1.0
    } else {
      when (style) {
        TravelStyleTier.BACKPACKER -> 0.85
        TravelStyleTier.BUDGET -> 1.0
        TravelStyleTier.COMFORT -> 1.2
        TravelStyleTier.LUXURY -> 1.55
      }
    }
  val rawTransportInr = perPersonBaseTransportInr * safeTravelers * transportStyleFactor

  val roomsNeeded = ((safeTravelers + 1) / 2).coerceAtLeast(1)
  val rawStayPerNightInr =
    if (stayTierIdx != null) {
      val idx = stayTierIdx.coerceIn(0, 3)
      val baseRate =
        when (idx) {
          0 -> resolvedQuote.hostelPerNightInr.toDouble()
          1 -> resolvedQuote.budgetHotelPerNightInr.toDouble()
          2 -> resolvedQuote.hotelPerNightInr.toDouble()
          else -> resolvedQuote.luxuryPerNightInr.toDouble()
        }
      val units = if (idx == 0) safeTravelers else roomsNeeded
      baseRate * season.hotelFactor * units
    } else {
      val styleStay =
        when (style) {
          TravelStyleTier.BACKPACKER -> resolvedQuote.hostelPerNightInr.toDouble() * safeTravelers
          TravelStyleTier.BUDGET -> resolvedQuote.hostelPerNightInr.toDouble() * roomsNeeded * 1.45
          TravelStyleTier.COMFORT -> resolvedQuote.hotelPerNightInr.toDouble() * roomsNeeded
          TravelStyleTier.LUXURY -> resolvedQuote.luxuryPerNightInr.toDouble() * roomsNeeded
        }
      styleStay * season.hotelFactor
    }

  val rawFoodPerDayInr =
    if (foodTierIdx != null) {
      val baseFood =
        when (foodTierIdx.coerceIn(0, 2)) {
          0 -> resolvedQuote.foodBudgetDayInr.toDouble()
          1 -> resolvedQuote.foodMidDayInr.toDouble()
          else -> resolvedQuote.foodFineDayInr.toDouble()
        }
      baseFood * season.foodFactor
    } else {
      val styleFood =
        when (style) {
          TravelStyleTier.BACKPACKER -> resolvedQuote.foodBudgetDayInr.toDouble()
          TravelStyleTier.BUDGET -> (resolvedQuote.foodBudgetDayInr + resolvedQuote.foodMidDayInr) * 0.52
          TravelStyleTier.COMFORT -> resolvedQuote.foodMidDayInr.toDouble()
          TravelStyleTier.LUXURY -> resolvedQuote.foodFineDayInr.toDouble()
        }
      styleFood * season.foodFactor
    }

  val baseActivitiesPerPersonDayInr =
    when {
      isInternational -> 1_350.0
      isAdventureOrMountain -> 850.0
      resolvedQuote.hotelPerNightInr <= 1_600 -> 400.0
      resolvedQuote.hotelPerNightInr >= 3_200 -> 800.0
      else -> 550.0
    }
  val activitiesStyleMult =
    if (stayTierIdx != null) {
      when (stayTierIdx.coerceIn(0, 3)) {
        0 -> 0.72
        1 -> 1.0
        2 -> 1.45
        else -> 2.35
      }
    } else {
      style.multiplier
    }
  val rawActivitiesInr = baseActivitiesPerPersonDayInr * safeDays * safeTravelers * activitiesStyleMult

  val bufferPct = if (isInternational || isAdventureOrMountain) 10 else 5

  val fxDivisor =
    when (currency) {
      "USD" -> 84.0
      "EUR" -> 91.0
      else -> 1.0
    }

  val transportOut = roundCleanForCurrency(rawTransportInr / fxDivisor, currency)
  val stayOut = roundCleanForCurrency(rawStayPerNightInr / fxDivisor, currency)
  val foodOut = roundCleanForCurrency(rawFoodPerDayInr / fxDivisor, currency)
  val activitiesOut = roundCleanForCurrency(rawActivitiesInr / fxDivisor, currency)

  val subtotal = transportOut + (stayOut * safeDays) + (foodOut * safeDays * safeTravelers) + activitiesOut
  val total = subtotal * (1.0 + bufferPct / 100.0)
  val perPerson = total / safeTravelers

  val displayDestination =
    curatedMatch?.name ?: destination.trim().ifBlank { "Trip" }

  val routeHeader =
    if (effectiveRoute != null) {
      "${effectiveRoute.originLabel} → $displayDestination (${effectiveRoute.roadDistanceKm} km)"
    } else {
      displayDestination
    }
  val modeDetail =
    when {
      effectiveRoute != null && transportMode == TransportPreference.TRAIN -> irctcClass.irctcBadge
      effectiveRoute != null && transportMode == TransportPreference.BUS -> busCoachType.badge
      else -> transportMode.label
    }
  val stayLabel =
    if (stayTierIdx != null) {
      listOf("Dorm", "Budget Hotel", "3★ Comfort", "Resort").getOrElse(stayTierIdx.coerceIn(0, 3)) { style.label }
    } else {
      style.label
    }
  val seasonSuffix = if (season != TripSeasonTier.NORMAL) " • ${season.label}" else ""

  return SmartBudgetBreakdown(
    matchedLabel = displayDestination,
    transportTotal = transportOut,
    stayPerNight = stayOut,
    foodPerPersonDay = foodOut,
    activitiesTotal = activitiesOut,
    bufferPercent = bufferPct,
    totalCost = total,
    perPersonCost = perPerson,
    summaryNote = "$routeHeader • ${safeDays}D • $safeTravelers ${if (safeTravelers == 1) "Guest" else "Guests"} • $modeDetail • $stayLabel$seasonSuffix",
  )
}

@Composable
fun BudgetEstimatorScreen(
  savedEstimates: List<BudgetEstimate>,
  onBack: () -> Unit,
  onSaveEstimate: (
    title: String,
    destination: String,
    days: Int,
    travelersCount: Int,
    transportCost: Double,
    stayPerNight: Double,
    foodPerDay: Double,
    activitiesCost: Double,
    bufferPercent: Int,
    currency: String,
  ) -> Unit,
  onDeleteEstimate: (String) -> Unit,
  modifier: Modifier = Modifier,
  initialDestination: String = "",
  activeTrips: List<Trip> = emptyList(),
  onPlanTripWithBudget: ((destination: String, estimatedBudget: Double, currency: String, days: Int, vibe: String) -> Unit)? = null,
  onOpenExplore: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val originSession by TravelOriginSession.state.collectAsStateWithLifecycle()

  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Estimator, 1 = Saved

  val explicitDestination = remember(initialDestination) { initialDestination.trim() }

  var origin by remember { mutableStateOf("") }
  var originCoords by remember { mutableStateOf<GeoPoint?>(null) }
  var isDetectingGps by remember { mutableStateOf(false) }
  var gpsStatusMessage by remember { mutableStateOf<String?>(null) }

  var destination by remember(initialDestination) {
    mutableStateOf(autoCapitalizeFirstLetter(explicitDestination))
  }
  var destCoords by remember { mutableStateOf<GeoPoint?>(null) }
  var liveRoadDistanceKm by remember { mutableStateOf<Int?>(null) }
  var isFetchingDistance by remember { mutableStateOf(false) }
  var isManualDistanceOverride by remember { mutableStateOf(false) }
  var customSeatFareText by remember { mutableStateOf("") }
  var distanceText by remember(initialDestination) { mutableStateOf("") }
  var activeRouteBadge by remember(initialDestination) {
    mutableStateOf(
      if (explicitDestination.isBlank()) {
        "Enter Route"
      } else {
        OnlineDestinationPriceCache.findDestinationMatch(explicitDestination)?.category?.ifBlank { "Custom Route" }
          ?: "Custom Route"
      }
    )
  }

  // Strictly default Travelers = 1 and Duration = 1 as requested
  var travelers by remember { mutableIntStateOf(1) }
  var days by remember { mutableIntStateOf(1) }

  var affordableMode by remember { mutableStateOf(true) }
  var selectedTransport by remember { mutableStateOf(TransportPreference.CAR) }
  var isRoundTrip by remember { mutableStateOf(true) }
  var selectedFuel by remember { mutableStateOf(FuelType.PETROL) }
  var mileageText by remember { mutableStateOf("") }
  var selectedIrctcClass by remember { mutableStateOf(IrctcTrainClass.SL) }
  var selectedBusType by remember { mutableStateOf(BusCoachType.VOLVO_SLEEPER) }
  var selectedFlightCabin by remember { mutableStateOf(FlightCabinClass.ECONOMY) }
  var selectedSeason by remember { mutableStateOf(originSession.seasonTier) }
  var selectedStayOption by remember { mutableStateOf(BudgetStayOption.ECONOMY_STAY) }
  var selectedDiningOption by remember { mutableStateOf(BudgetDiningOption.SAVER) }
  var includeLocalTransport by remember { mutableStateOf(false) }
  var includeActivities by remember { mutableStateOf(false) }
  var bufferPercent by remember { mutableIntStateOf(0) }
  var targetPerPersonText by remember { mutableStateOf("") }
  var currency by remember { mutableStateOf("INR") }

  val aiFareViewModel: AiFareViewModel = viewModel()
  val aiFareState by aiFareViewModel.uiState.collectAsStateWithLifecycle()
  var useAiFareOverride by remember { mutableStateOf(true) }
  var liveOnlineQuote by remember { mutableStateOf<OnlineHotelFoodQuote?>(null) }

  var onlineOriginSuggestions by remember { mutableStateOf<List<RoutePlaceSuggestion>>(emptyList()) }
  var onlineDestSuggestions by remember { mutableStateOf<List<RoutePlaceSuggestion>>(emptyList()) }
  var isSearchingOriginSuggestions by remember { mutableStateOf(false) }
  var isSearchingDestSuggestions by remember { mutableStateOf(false) }

  val localOriginSuggestions =
    remember(origin) {
      TravelRoutePricingEngine.suggestRouteLocations(origin, isOrigin = true, limit = 7)
    }
  val localDestSuggestions =
    remember(destination) {
      TravelRoutePricingEngine.suggestRouteLocations(destination, isOrigin = false, limit = 7)
    }
  val mergedOriginSuggestions =
    remember(localOriginSuggestions, onlineOriginSuggestions) {
      val seen = localOriginSuggestions.map { it.primaryTitle.lowercase() }.toHashSet()
      localOriginSuggestions + onlineOriginSuggestions.filter { seen.add(it.primaryTitle.lowercase()) }
    }
  val mergedDestSuggestions =
    remember(localDestSuggestions, onlineDestSuggestions) {
      val seen = localDestSuggestions.map { it.primaryTitle.lowercase() }.toHashSet()
      localDestSuggestions + onlineDestSuggestions.filter { seen.add(it.primaryTitle.lowercase()) }
    }

  fun detectCurrentLocation() {
    scope.launch {
      isDetectingGps = true
      gpsStatusMessage = null
      val res = TravelRoutePricingEngine.fetchCurrentGpsOrigin(context)
      res.onSuccess { point ->
        origin = point.label
        originCoords = point
        isManualDistanceOverride = false
        customSeatFareText = ""
        TravelOriginSession.setOrigin(point.label, point, isGps = true)
        gpsStatusMessage = "GPS detected: ${point.label}"
      }.onFailure { err ->
        gpsStatusMessage = err.message ?: "Could not detect GPS location"
      }
      isDetectingGps = false
    }
  }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
      val granted =
        perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
          perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
      if (granted) {
        detectCurrentLocation()
      } else {
        gpsStatusMessage = "Location permission denied — enter city manually"
      }
    }

  // Origin and Destination start clean — user enters them manually or taps the GPS button on demand.

  LaunchedEffect(origin) {
    val cleanOrigin = origin.trim()
    if (cleanOrigin.length < 2) {
      onlineOriginSuggestions = emptyList()
      isSearchingOriginSuggestions = false
      originCoords = null
      return@LaunchedEffect
    }
    val localPt = TravelRoutePricingEngine.findLocalCoords(cleanOrigin)
    if (localPt != null) {
      originCoords = localPt
      TravelOriginSession.setOrigin(cleanOrigin, localPt)
    }
    delay(260L)
    if (localOriginSuggestions.size < 4) {
      isSearchingOriginSuggestions = true
      onlineOriginSuggestions = TravelRoutePricingEngine.fetchOnlinePlaceSuggestions(cleanOrigin, limit = 5)
      isSearchingOriginSuggestions = false
    } else {
      onlineOriginSuggestions = emptyList()
    }
    if (localPt == null) {
      val remotePt = TravelRoutePricingEngine.resolveCoordinatesOnline(cleanOrigin)
      originCoords = remotePt
      if (remotePt != null) {
        TravelOriginSession.setOrigin(cleanOrigin, remotePt)
      }
    }
  }

  LaunchedEffect(destination) {
    val clean = destination.trim()
    if (clean.length < 2) {
      onlineDestSuggestions = emptyList()
      isSearchingDestSuggestions = false
      liveOnlineQuote = null
      destCoords = null
      activeRouteBadge = "Enter Route"
      return@LaunchedEffect
    }
    val matched = OnlineDestinationPriceCache.findDestinationMatch(clean)
    destCoords = TravelRoutePricingEngine.findLocalCoords(clean, matched)
    liveOnlineQuote = OnlineDestinationPriceCache.cachedOrBaseline(clean, matched)
    val matchedPreset =
      CURATED_ROUTE_PRESETS.firstOrNull {
        it.origin.equals(origin.trim(), ignoreCase = true) &&
          it.destination.equals(clean, ignoreCase = true)
      }
    activeRouteBadge =
      matchedPreset?.badgeLabel
        ?: matched?.category?.takeIf { it.isNotBlank() }?.let { "$it Favorite" }
        ?: "Custom Route"
    delay(260L)
    if (localDestSuggestions.size < 4) {
      isSearchingDestSuggestions = true
      onlineDestSuggestions = TravelRoutePricingEngine.fetchOnlinePlaceSuggestions(clean, limit = 5)
      isSearchingDestSuggestions = false
    } else {
      onlineDestSuggestions = emptyList()
    }
    if (destCoords == null) {
      destCoords = TravelRoutePricingEngine.resolveCoordinatesOnline(clean, matched)
    }
    liveOnlineQuote =
      OnlineDestinationPriceCache.fetchDestinationRates(
        destinationQuery = clean,
        wikiTitle = matched?.wikiTitle.orEmpty(),
        matchedPlace = matched,
      )
  }

  LaunchedEffect(origin, destination) {
    aiFareViewModel.resetIfRouteChanged(origin, destination)
  }

  // Automatically fetch live AI Destination Stay & Dining rates (+ Train/Bus/Flight fares when origin is provided)
  LaunchedEffect(origin, destination, selectedSeason) {
    val cleanOrigin = origin.trim()
    val cleanDest = destination.trim()
    if (cleanDest.length >= 3) {
      delay(750L)
      useAiFareOverride = true
      aiFareViewModel.fetchAccurateFares(
        origin = cleanOrigin,
        destination = cleanDest,
        days = days,
        travelers = travelers,
        season = selectedSeason,
        forceRefresh = false,
      )
    }
  }

  val activeDestinationAiRates =
    (aiFareState as? AiFareUiState.Success)?.result?.takeIf {
      useAiFareOverride &&
        it.destinationQuery.equals(destination.trim(), ignoreCase = true)
    }

  val activeAiFare =
    activeDestinationAiRates?.takeIf {
      it.originQuery.isNotBlank() &&
        it.originQuery.equals(origin.trim(), ignoreCase = true)
    }

  val baseRouteFares =
    remember(origin, originCoords, destination, destCoords, selectedIrctcClass, selectedBusType) {
      val matched = OnlineDestinationPriceCache.findDestinationMatch(destination.trim())
      val oPt = originCoords ?: TravelRoutePricingEngine.findLocalCoords(origin)
      val dPt = destCoords ?: TravelRoutePricingEngine.findLocalCoords(destination, matched)
      if (origin.isNotBlank() && destination.isNotBlank() && oPt != null && dPt != null) {
        TravelRoutePricingEngine.computeRouteFareQuote(
          originPoint = oPt,
          destPoint = dPt,
          originLabel = origin.trim(),
          destinationQuery = destination.trim(),
          matchedPlace = matched,
          irctcClass = selectedIrctcClass,
          busCoachType = selectedBusType,
        )
      } else {
        null
      }
    }

  val routeFares =
    remember(baseRouteFares, activeAiFare, selectedIrctcClass, selectedBusType) {
      if (activeAiFare != null) {
        applyAiFareOverrideToRouteQuote(
          baseQuote = baseRouteFares,
          aiFare = activeAiFare,
          irctcClass = selectedIrctcClass,
          busCoachType = selectedBusType,
        )
      } else {
        baseRouteFares
      }
    }

  // Fetch accurate real-world road distance (OSRM driving route) whenever both coordinates resolve
  LaunchedEffect(originCoords, destCoords) {
    val oPt = originCoords
    val dPt = destCoords
    if (oPt == null || dPt == null) {
      liveRoadDistanceKm = null
      isFetchingDistance = false
      return@LaunchedEffect
    }
    isFetchingDistance = true
    liveRoadDistanceKm = TravelRoutePricingEngine.fetchAccurateRoadDistanceKm(oPt, dPt)
    isFetchingDistance = false
  }

  // Sync one-way distance automatically from live road route (OSRM), AI, or coordinates unless manually typed
  LaunchedEffect(origin, destination, liveRoadDistanceKm, routeFares?.roadDistanceKm, activeAiFare?.distanceKm) {
    if (!isManualDistanceOverride) {
      val cleanOrigin = origin.trim()
      val cleanDest = destination.trim()
      if (cleanOrigin.length < 2 || cleanDest.length < 2) {
        distanceText = ""
      } else {
        val matchedPreset =
          CURATED_ROUTE_PRESETS.firstOrNull {
            it.origin.equals(cleanOrigin, ignoreCase = true) &&
              it.destination.equals(cleanDest, ignoreCase = true)
          }
        val resolvedKm =
          liveRoadDistanceKm?.takeIf { it > 0 }
            ?: activeAiFare?.distanceKm?.takeIf { it > 0 }
            ?: matchedPreset?.oneWayKm
            ?: routeFares?.roadDistanceKm
        if (resolvedKm != null && resolvedKm > 0) {
          distanceText = resolvedKm.toString()
        }
      }
    }
  }

  val parsedDistanceKm =
    distanceText.toIntOrNull()?.takeIf { it > 0 }
      ?: liveRoadDistanceKm?.takeIf { it > 0 }
      ?: activeAiFare?.distanceKm?.takeIf { it > 0 }
      ?: routeFares?.roadDistanceKm?.takeIf { it > 0 }
  val hasCompleteRoute = origin.trim().length >= 2 && destination.trim().length >= 2
  val hasRouteInputs = hasCompleteRoute || (parsedDistanceKm != null && parsedDistanceKm > 0)
  val oneWayKm = (parsedDistanceKm ?: 1).coerceIn(1, 15_000)

  val mileageVal =
    mileageText.toIntOrNull()?.coerceIn(4, 150)
      ?: if (selectedTransport == TransportPreference.BIKE) {
        selectedFuel.defaultBikeMileage
      } else {
        selectedFuel.defaultCarMileage
      }

  val fuelSummary =
    remember(oneWayKm, mileageVal, selectedFuel, selectedTransport, travelers, isRoundTrip) {
      computeFuelTripCost(
        oneWayKm = oneWayKm,
        mileage = mileageVal,
        fuelType = selectedFuel,
        transportMode = selectedTransport,
        travelers = travelers,
        isRoundTrip = isRoundTrip,
      )
    }

  val fxDivisor =
    when (currency) {
      "USD" -> 84.0
      "EUR" -> 91.0
      else -> 1.0
    }

  val effectiveRailKm =
    if (!isManualDistanceOverride && routeFares != null) {
      routeFares.railDistanceKm
    } else {
      (oneWayKm * 1.05).roundToInt().coerceIn(25, 3800)
    }
  val effectiveLastMileInr =
    if (!isManualDistanceOverride) routeFares?.lastMileTransferOneWayInr ?: 0 else 0
  val isMountainRoute = routeFares?.isMountainTerrain ?: false
  val isIslandRoute = routeFares?.isIslandRoute ?: false

  val autoTrainOneWayInr =
    if (!hasRouteInputs) {
      0
    } else if (!isManualDistanceOverride && activeAiFare != null) {
      activeAiFare.trainOneWayForClass(selectedIrctcClass).takeIf { it > 0 }
        ?: TravelRoutePricingEngine.computeIrctcTrainFare(
          railKm = effectiveRailKm,
          trainClass = selectedIrctcClass,
          roundTrip = false,
          lastMileBusOneWayInr = effectiveLastMileInr,
          isIsland = isIslandRoute,
        )
    } else {
      TravelRoutePricingEngine.computeIrctcTrainFare(
        railKm = effectiveRailKm,
        trainClass = selectedIrctcClass,
        roundTrip = false,
        lastMileBusOneWayInr = effectiveLastMileInr,
        isIsland = isIslandRoute,
      )
    }

  val autoBusOneWayInr =
    if (!hasRouteInputs) {
      0
    } else if (!isManualDistanceOverride && activeAiFare != null) {
      activeAiFare.busOneWayForType(selectedBusType).takeIf { it > 0 }
        ?: TravelRoutePricingEngine.computeBusFare(
          roadKm = oneWayKm,
          coachType = selectedBusType,
          roundTrip = false,
          isMountainTerrain = isMountainRoute,
          isIsland = isIslandRoute,
        )
    } else {
      TravelRoutePricingEngine.computeBusFare(
        roadKm = oneWayKm,
        coachType = selectedBusType,
        roundTrip = false,
        isMountainTerrain = isMountainRoute,
        isIsland = isIslandRoute,
      )
    }

  val autoFlightBaseEconomyInr =
    if (!hasRouteInputs) {
      0
    } else if (!isManualDistanceOverride && activeAiFare != null) {
      activeAiFare.flightOneWayInr.takeIf { it > 0 }
        ?: (activeAiFare.flightRoundTripInr / 2).takeIf { it > 0 }
        ?: computeAffordableFlightOneWayInr(oneWayKm)
    } else if (routeFares != null && routeFares.flightRoundTripInr > 0) {
      val routeOneWay = (routeFares.flightRoundTripInr / 2).coerceAtLeast(1800)
      if (affordableMode) {
        minOf(routeOneWay, computeAffordableFlightOneWayInr(oneWayKm))
      } else {
        routeOneWay
      }
    } else {
      val baseSaver = computeAffordableFlightOneWayInr(oneWayKm)
      if (affordableMode) baseSaver else ((baseSaver * 1.18).roundToInt() / 50) * 50
    }
  val autoFlightOneWayInr =
    if (autoFlightBaseEconomyInr > 0) {
      (((autoFlightBaseEconomyInr * selectedFlightCabin.multiplier).roundToInt() + 25) / 50) * 50
    } else {
      0
    }

  val autoSeatBaseOneWayInr =
    when (selectedTransport) {
      TransportPreference.TRAIN -> autoTrainOneWayInr
      TransportPreference.BUS -> autoBusOneWayInr
      TransportPreference.FLIGHT -> autoFlightOneWayInr
      else -> 0
    }
  val tripLegInt = if (isRoundTrip) 2 else 1
  val autoSeatDisplayedInr = autoSeatBaseOneWayInr * tripLegInt
  val effectiveSeatDisplayedInr =
    customSeatFareText.toIntOrNull()?.coerceIn(10, 250_000)
      ?: autoSeatDisplayedInr
  val effectiveSeatOneWayInr =
    if (isRoundTrip) {
      (effectiveSeatDisplayedInr / 2.0).roundToInt().coerceAtLeast(0)
    } else {
      effectiveSeatDisplayedInr
    }

  val liveEstimate =
    remember(
      origin,
      destination,
      days,
      travelers,
      selectedSeason,
      selectedStayOption,
      selectedDiningOption,
      selectedTransport,
      currency,
      liveOnlineQuote,
      routeFares,
      selectedIrctcClass,
      selectedBusType,
    ) {
      if (destination.trim().length < 2) {
        null
      } else {
        computeSmartBudgetEstimate(
          destination = destination,
          days = days,
          travelers = travelers,
          style = TravelStyleTier.BUDGET,
          transportMode = selectedTransport,
          currency = currency,
          onlineQuote = liveOnlineQuote,
          origin = origin,
          routeFares = routeFares,
          irctcClass = selectedIrctcClass,
          busCoachType = selectedBusType,
          season = selectedSeason,
          stayTierIdx = if (selectedStayOption == BudgetStayOption.NONE) null else selectedStayOption.ordinal,
          foodTierIdx = if (selectedDiningOption == BudgetDiningOption.NONE) null else selectedDiningOption.ordinal,
        )
      }
    }

  val resolvedStayPricesInr =
    remember(activeDestinationAiRates, liveOnlineQuote, selectedSeason) {
      BudgetStayOption.entries.associateWith { option ->
        if (option == BudgetStayOption.NONE) {
          0
        } else {
          val aiPrice = activeDestinationAiRates?.stayPerNightForOption(option)?.takeIf { it > 0 }
          val onlineBase =
            liveOnlineQuote?.let { q ->
              when (option) {
                BudgetStayOption.HOSTEL_DORM -> q.hostelPerNightInr
                BudgetStayOption.ECONOMY_STAY -> q.budgetHotelPerNightInr
                BudgetStayOption.COMFORT_HOTEL -> q.hotelPerNightInr
                BudgetStayOption.LUXURY_RESORT -> q.luxuryPerNightInr
                BudgetStayOption.NONE -> 0
              }.let { base -> (base * selectedSeason.hotelFactor).roundToInt() }
            }?.takeIf { it > 0 }
          aiPrice ?: onlineBase ?: option.pricePerNightInr
        }
      }
    }

  val resolvedDiningMealPricesInr =
    remember(activeDestinationAiRates, liveOnlineQuote, selectedSeason) {
      BudgetDiningOption.entries.associateWith { option ->
        if (option == BudgetDiningOption.NONE) {
          0
        } else {
          val aiPrice = activeDestinationAiRates?.diningMealForOption(option)?.takeIf { it > 0 }
          val onlineMeal =
            liveOnlineQuote?.let { q ->
              val dayFood =
                when (option) {
                  BudgetDiningOption.SAVER -> q.foodBudgetDayInr
                  BudgetDiningOption.COMFORT -> q.foodMidDayInr
                  BudgetDiningOption.PREMIUM -> q.foodFineDayInr
                  BudgetDiningOption.NONE -> 0
                }
              ((dayFood / 2.0) * selectedSeason.foodFactor).roundToInt()
            }?.takeIf { it > 0 }
          aiPrice ?: onlineMeal ?: option.mealPriceInr
        }
      }
    }

  val isFuelMode =
    selectedTransport == TransportPreference.CAR || selectedTransport == TransportPreference.BIKE
  val travelCost =
    if (!hasRouteInputs) {
      0.0
    } else if (isFuelMode) {
      (fuelSummary.totalCostInr / fxDivisor).roundToInt().toDouble()
    } else {
      ((effectiveSeatDisplayedInr * travelers) / fxDivisor).roundToInt().toDouble()
    }
  val nightsCount = (days - 1).coerceAtLeast(0)
  val roomsNeeded = ((travelers + 1) / 2).coerceAtLeast(1)
  val stayUnits = if (selectedStayOption.perPersonBed) travelers else roomsNeeded
  val hasEstimatorContext = hasRouteInputs || destination.trim().length >= 2
  val selectedStayRateInr =
    if (selectedStayOption == BudgetStayOption.NONE) 0
    else (resolvedStayPricesInr[selectedStayOption] ?: selectedStayOption.pricePerNightInr)
  val selectedDiningMealInr =
    if (selectedDiningOption == BudgetDiningOption.NONE) 0
    else (resolvedDiningMealPricesInr[selectedDiningOption] ?: selectedDiningOption.mealPriceInr)
  val stayPerNight =
    if (hasEstimatorContext && selectedStayOption != BudgetStayOption.NONE && nightsCount > 0) {
      ((selectedStayRateInr * stayUnits) / fxDivisor).roundToInt().toDouble()
    } else {
      0.0
    }
  val foodPerPersonDay =
    if (hasEstimatorContext && selectedDiningOption != BudgetDiningOption.NONE) {
      ((selectedDiningMealInr * 2) / fxDivisor).roundToInt().toDouble()
    } else {
      0.0
    }
  val stayTotal = if (selectedStayOption == BudgetStayOption.NONE) 0.0 else stayPerNight * nightsCount
  val foodTotal = if (selectedDiningOption == BudgetDiningOption.NONE) 0.0 else foodPerPersonDay * days * travelers

  val localTransportTotal =
    if (hasEstimatorContext && includeLocalTransport) {
      val perDayLocalInr = if (isFuelMode) 150.0 else 350.0
      ((perDayLocalInr * days * roomsNeeded) / fxDivisor).roundToInt().toDouble()
    } else {
      0.0
    }
  val activitiesTotal =
    if (hasEstimatorContext && includeActivities) {
      val perPersonDayActInr = (liveEstimate?.activitiesTotal?.let { it / (days.coerceAtLeast(1) * travelers.coerceAtLeast(1)) } ?: 500.0)
      if (currency == "INR") {
        (perPersonDayActInr * days * travelers).roundToInt().toDouble()
      } else {
        ((500.0 * days * travelers) / fxDivisor).roundToInt().toDouble()
      }
    } else {
      0.0
    }
  val baseSubtotal = travelCost + stayTotal + foodTotal + localTransportTotal + activitiesTotal
  val bufferAmount =
    if (bufferPercent > 0) (baseSubtotal * (bufferPercent / 100.0)).roundToInt().toDouble() else 0.0
  val extrasTotal = localTransportTotal + activitiesTotal + bufferAmount
  val totalCost = baseSubtotal + bufferAmount
  val perPersonCost = if (travelers > 0) totalCost / travelers else totalCost

  val extrasBreakdownSubtitle =
    buildList {
      if (localTransportTotal > 0.0) add("Local travel")
      if (activitiesTotal > 0.0) add("Activities")
      if (bufferPercent > 0) add("$bufferPercent% safety buffer")
    }.joinToString(" • ").ifBlank { "Optional extras" }

  val travelBreakdownSubtitle =
    when {
      isFuelMode -> {
        val dirLabel = if (isRoundTrip) "RT" else "1-Way"
        val vehicleNote =
          if (fuelSummary.vehiclesCount > 1) {
            val unit = if (selectedTransport == TransportPreference.CAR) "Cars" else "Bikes"
            " • ${fuelSummary.vehiclesCount} $unit"
          } else {
            ""
          }
        "${selectedTransport.label} • ${selectedFuel.label} • ${fuelSummary.roundTripKm} km $dirLabel (${"%.1f".format(fuelSummary.fuelUnits)} ${selectedFuel.unitShort})$vehicleNote"
      }
      selectedTransport == TransportPreference.BUS -> {
        val dirLabel = if (isRoundTrip) "Round Trip" else "One-Way"
        "Bus • ${selectedBusType.label} • $dirLabel ×$travelers"
      }
      selectedTransport == TransportPreference.FLIGHT -> {
        val dirLabel = if (isRoundTrip) "Round Trip" else "One-Way"
        "Flight • ${selectedFlightCabin.label} • $dirLabel ×$travelers"
      }
      else -> {
        val dirLabel = if (isRoundTrip) "Round Trip" else "One-Way"
        "Train • IRCTC ${selectedIrctcClass.code} • $dirLabel ×$travelers"
      }
    }
  val stayUnitLabel =
    if (selectedStayOption.perPersonBed) {
      if (stayUnits == 1) "Bed" else "Beds"
    } else {
      if (stayUnits == 1) "Room" else "Rooms"
    }
  val stayBreakdownSubtitle =
    when {
      selectedStayOption == BudgetStayOption.NONE -> "Own stay / No hotel needed (₹0)"
      nightsCount == 0 -> "${days}D same-day trip • 0 Nights"
      else -> "${selectedStayOption.title} • ${nightsCount}N/${days}D × $stayUnits $stayUnitLabel"
    }
  val foodBreakdownSubtitle =
    if (selectedDiningOption == BudgetDiningOption.NONE) {
      "Own meals / Excluded (₹0)"
    } else {
      "${selectedDiningOption.breakdownLabel} • $days ${if (days == 1) "Day" else "Days"} × $travelers ${if (travelers == 1) "Person" else "People"}"
    }

  Column(
    modifier = modifier.fillMaxSize().statusBarsPadding().imePadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      // 1. Luxury TRAOM Brand Header + Currency Pill
      TripEstimateBrandHeader(
        currency = currency,
        onCycleCurrency = {
          currency =
            when (currency) {
              "INR" -> "USD"
              "USD" -> "EUR"
              else -> "INR"
            }
        },
      )

      // 2. Back + Trip Estimate Title Bar
      TripEstimateTitleBar(
        onBack = onBack,
        onReset = {
          origin = ""
          destination = ""
          originCoords = null
          destCoords = null
          isManualDistanceOverride = false
          customSeatFareText = ""
          distanceText = ""
          activeRouteBadge = "Enter Route"
          travelers = 1
          days = 1
          affordableMode = true
          selectedTransport = TransportPreference.CAR
          isRoundTrip = true
          selectedIrctcClass = IrctcTrainClass.SL
          selectedBusType = BusCoachType.VOLVO_SLEEPER
          selectedFlightCabin = FlightCabinClass.ECONOMY
          selectedFuel = FuelType.PETROL
          mileageText = ""
          selectedStayOption = BudgetStayOption.ECONOMY_STAY
          selectedDiningOption = BudgetDiningOption.SAVER
          includeLocalTransport = false
          includeActivities = false
          bufferPercent = 0
          targetPerPersonText = ""
          selectedSeason = TripSeasonTier.NORMAL
          gpsStatusMessage = null
          aiFareViewModel.resetIfRouteChanged("", "")
        },
      )

      // 3. Main Scrollable Content (Estimator Tab vs Saved Tab)
      if (selectedTab == 0) {
        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Curated Route Presets Strip
          item(key = "presets_strip") {
            CuratedRoutePresetStrip(
              activeOrigin = origin,
              activeDestination = destination,
              onSelectPreset = { preset ->
                origin = preset.origin
                destination = preset.destination
                isManualDistanceOverride = false
                customSeatFareText = ""
                distanceText = preset.oneWayKm.toString()
                activeRouteBadge = preset.badgeLabel
                gpsStatusMessage = null
              },
            )
          }

          // Route & Scale Card (Origin, Destination, One-way km, Travelers=1, Duration=1)
          item(key = "route_scale_card") {
            RouteAndScaleCard(
              origin = origin,
              destination = destination,
              oneWayDistanceText = distanceText,
              travelers = travelers,
              days = days,
              badgeText = activeRouteBadge,
              isDetectingGps = isDetectingGps,
              gpsStatusMessage = gpsStatusMessage,
              isFetchingDistance = isFetchingDistance,
              distanceSourceSubtitle =
                liveRoadDistanceKm.let { roadKm ->
                  when {
                    isManualDistanceOverride -> "Custom distance • Round-trip auto-calculated"
                    roadKm != null -> "Accurate road distance • ${roadKm * 2} km round-trip"
                    routeFares != null -> "Auto-calculated route • ${routeFares.roadDistanceKm * 2} km round-trip"
                    else -> null
                  }
                },
              originSuggestions = mergedOriginSuggestions,
              destinationSuggestions = mergedDestSuggestions,
              isSearchingSuggestions = isSearchingOriginSuggestions || isSearchingDestSuggestions,
              onSelectOriginSuggestion = { suggestion ->
                origin = suggestion.primaryTitle
                originCoords = suggestion.geoPoint ?: TravelRoutePricingEngine.findLocalCoords(suggestion.primaryTitle)
                suggestion.geoPoint?.let { TravelOriginSession.setOrigin(suggestion.primaryTitle, it) }
                isManualDistanceOverride = false
                customSeatFareText = ""
                gpsStatusMessage = null
              },
              onSelectDestinationSuggestion = { suggestion ->
                destination = suggestion.primaryTitle
                val matched = OnlineDestinationPriceCache.findDestinationMatch(suggestion.primaryTitle)
                destCoords = suggestion.geoPoint ?: TravelRoutePricingEngine.findLocalCoords(suggestion.primaryTitle, matched)
                isManualDistanceOverride = false
                customSeatFareText = ""
              },
              onOriginChange = {
                origin = autoCapitalizeFirstLetter(it)
                isManualDistanceOverride = false
                customSeatFareText = ""
                gpsStatusMessage = null
              },
              onDestinationChange = {
                destination = autoCapitalizeFirstLetter(it)
                isManualDistanceOverride = false
                customSeatFareText = ""
              },
              onSwapLocations = {
                val tmp = origin
                origin = destination
                destination = tmp
                isManualDistanceOverride = false
                customSeatFareText = ""
              },
              onDetectGps = {
                if (TravelRoutePricingEngine.hasLocationPermission(context)) {
                  detectCurrentLocation()
                } else {
                  locationPermissionLauncher.launch(
                    arrayOf(
                      Manifest.permission.ACCESS_FINE_LOCATION,
                      Manifest.permission.ACCESS_COARSE_LOCATION,
                    )
                  )
                }
              },
              onDistanceChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(5)
                distanceText = digits
                isManualDistanceOverride = digits.isNotBlank()
                customSeatFareText = ""
              },
              onDecreaseTravelers = { if (travelers > 1) travelers-- },
              onIncreaseTravelers = { if (travelers < 50) travelers++ },
              onDecreaseDays = { if (days > 1) days-- },
              onIncreaseDays = { if (days < 60) days++ },
            )
          }

          // Transport Mode (Bike, Car, Bus, Train) + Fuel & Mileage + One-Way/Round-Trip
          item(key = "transport_fuel_card") {
            TransportModeFuelCard(
              selectedTransport = selectedTransport,
              onSelectTransport = { mode ->
                selectedTransport = mode
                customSeatFareText = ""
                if (mode == TransportPreference.BIKE && selectedFuel == FuelType.DIESEL) {
                  selectedFuel = FuelType.PETROL
                }
                mileageText = ""
              },
              selectedFuel = selectedFuel,
              onSelectFuel = { fuel ->
                selectedFuel = fuel
                mileageText = ""
              },
              mileageText = mileageText,
              onMileageChange = { raw ->
                mileageText = raw.filter { it.isDigit() }.take(3)
              },
              fuelSummary = fuelSummary,
              oneWayKm = oneWayKm,
              hasRouteInputs = hasRouteInputs,
              hasCustomDistance = isManualDistanceOverride,
              currency = currency,
              fxDivisor = fxDivisor,
              routeFares = routeFares,
              selectedIrctcClass = selectedIrctcClass,
              onSelectIrctcClass = {
                selectedIrctcClass = it
                affordableMode = (it == IrctcTrainClass.SL && selectedBusType == BusCoachType.ORDINARY)
                customSeatFareText = ""
                TravelOriginSession.setIrctcClass(it)
              },
              selectedBusType = selectedBusType,
              onSelectBusType = {
                selectedBusType = it
                affordableMode = (selectedIrctcClass == IrctcTrainClass.SL && it == BusCoachType.ORDINARY)
                customSeatFareText = ""
                TravelOriginSession.setBusCoachType(it)
              },
              effectiveSeatOneWayInr = effectiveSeatOneWayInr,
              effectiveSeatDisplayedInr = effectiveSeatDisplayedInr,
              customSeatFareText = customSeatFareText,
              onCustomSeatFareChange = { raw ->
                customSeatFareText = raw.filter { it.isDigit() }.take(6)
              },
              travelers = travelers,
              activeTravelCost = travelCost,
              activeAiFare = activeAiFare,
              isFetchingAiFares = aiFareState is AiFareUiState.Loading,
              onCheckLiveAiFares = {
                if (destination.trim().length >= 2) {
                  useAiFareOverride = true
                  isManualDistanceOverride = false
                  customSeatFareText = ""
                  aiFareViewModel.fetchAccurateFares(
                    origin = origin,
                    destination = destination,
                    days = days,
                    travelers = travelers,
                    season = selectedSeason,
                    forceRefresh = activeAiFare != null || activeDestinationAiRates != null,
                  )
                }
              },
              isRoundTrip = isRoundTrip,
              onToggleRoundTrip = { nextRoundTrip ->
                isRoundTrip = nextRoundTrip
                customSeatFareText = ""
              },
              selectedFlightCabin = selectedFlightCabin,
              onSelectFlightCabin = { cabin ->
                selectedFlightCabin = cabin
                customSeatFareText = ""
              },
            )
          }

          // Accommodation Category Card (Hostel Dorm | Economy Stay | Comfort Hotel | Luxury Resort)
          item(key = "accommodation_category_card") {
            val isStayDiningAiLive = activeDestinationAiRates?.hasStayDiningRates == true
            val triggerDestinationAiLookup: (() -> Unit)? =
              if (destination.trim().length >= 2) {
                {
                  useAiFareOverride = true
                  aiFareViewModel.fetchAccurateFares(
                    origin = origin,
                    destination = destination,
                    days = days,
                    travelers = travelers,
                    season = selectedSeason,
                    forceRefresh = isStayDiningAiLive,
                  )
                }
              } else {
                null
              }
            AccommodationCategoryCard(
              selectedStay = selectedStayOption,
              currency = currency,
              fxDivisor = fxDivisor,
              stayPricesInr = resolvedStayPricesInr,
              destinationName = destination.trim(),
              isAiPricingLive = isStayDiningAiLive,
              isAiLoading = aiFareState is AiFareUiState.Loading,
              aiPricingTip = activeDestinationAiRates?.stayDiningTip.orEmpty(),
              onRefreshAiPricing = triggerDestinationAiLookup,
              onSelectStay = { stay ->
                selectedStayOption = stay
                if (stay != BudgetStayOption.NONE) {
                  TravelOriginSession.setStayTierIdx(stay.ordinal)
                }
              },
            )
          }

          // Dining Preference Card (Saver | Comfort | Premium)
          item(key = "dining_preference_card") {
            val isStayDiningAiLive = activeDestinationAiRates?.hasStayDiningRates == true
            val triggerDestinationAiLookup: (() -> Unit)? =
              if (destination.trim().length >= 2) {
                {
                  useAiFareOverride = true
                  aiFareViewModel.fetchAccurateFares(
                    origin = origin,
                    destination = destination,
                    days = days,
                    travelers = travelers,
                    season = selectedSeason,
                    forceRefresh = isStayDiningAiLive,
                  )
                }
              } else {
                null
              }
            DiningPreferenceCard(
              selectedDining = selectedDiningOption,
              currency = currency,
              fxDivisor = fxDivisor,
              diningMealPricesInr = resolvedDiningMealPricesInr,
              destinationName = destination.trim(),
              isAiPricingLive = isStayDiningAiLive,
              isAiLoading = aiFareState is AiFareUiState.Loading,
              onRefreshAiPricing = triggerDestinationAiLookup,
              onSelectDining = { selectedDiningOption = it },
            )
          }

          // Optional Extras & Safety Buffer Card
          item(key = "extras_and_buffer_card") {
            val sym = if (currency == "EUR") "€" else if (currency == "USD") "$" else "₹"
            val previewLocal =
              if (hasEstimatorContext) {
                val perDayLocalInr = if (isFuelMode) 150.0 else 350.0
                "$sym${((perDayLocalInr * days * roomsNeeded) / fxDivisor).roundToInt()}"
              } else "$sym 0"
            val previewAct =
              if (hasEstimatorContext) {
                val perPersonDayActInr = (liveEstimate?.activitiesTotal?.let { it / (days.coerceAtLeast(1) * travelers.coerceAtLeast(1)) } ?: 500.0)
                val amt = if (currency == "INR") (perPersonDayActInr * days * travelers).roundToInt() else ((500.0 * days * travelers) / fxDivisor).roundToInt()
                "$sym$amt"
              } else "$sym 0"
            ExtrasAndBufferCard(
              includeLocalTransport = includeLocalTransport,
              onToggleLocalTransport = { includeLocalTransport = !includeLocalTransport },
              localTransportAmountText = previewLocal,
              includeActivities = includeActivities,
              onToggleActivities = { includeActivities = !includeActivities },
              activitiesAmountText = previewAct,
              bufferPercent = bufferPercent,
              onCycleBufferPercent = {
                bufferPercent =
                  when (bufferPercent) {
                    0 -> 5
                    5 -> 10
                    else -> 0
                  }
              },
              bufferAmountText = "$sym${bufferAmount.roundToInt()}",
            )
          }

          // Estimated Trip Amount Card (Semi-Circular Arch Chart + Total / Per Person + Target Budget Fit)
          item(key = "hero_estimate_card") {
            EstimatedTripArcBreakdownCard(
              totalCost = totalCost,
              perPersonCost = perPersonCost,
              travelCost = travelCost,
              travelSubtitle = travelBreakdownSubtitle,
              stayCost = stayTotal,
              staySubtitle = stayBreakdownSubtitle,
              foodCost = foodTotal,
              foodSubtitle = foodBreakdownSubtitle,
              extrasCost = extrasTotal,
              extrasSubtitle = extrasBreakdownSubtitle,
              targetPerPersonText = targetPerPersonText,
              onTargetPerPersonChange = { targetPerPersonText = it },
              currency = currency,
              hasRoute = hasEstimatorContext,
            )
          }

          // Action Row: Share + Create Group + Save Estimate
          item(key = "action_buttons_row") {
            val matchedDest =
              remember(destination) {
                OnlineDestinationPriceCache.findDestinationMatch(destination.trim())
              }
            val matchedVibe =
              matchedDest?.let { exploreCategoryToVibe(it.category, it.coverKey) }.orEmpty()
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = {
                  val sym = if (currency == "EUR") "€" else if (currency == "USD") "$" else "₹"
                  val place = liveEstimate?.matchedLabel ?: destination.trim().ifBlank { "Trip" }
                  val routeText =
                    if (origin.isNotBlank()) "${origin.trim()} → $place" else place
                  val summary =
                    buildString {
                      appendLine("TRAOM Trip Budget Estimate")
                      appendLine("$routeText • ${days}D/${nightsCount}N • $travelers ${if (travelers == 1) "Traveler" else "Travelers"}")
                      appendLine("--------------------------")
                      appendLine("Travel: $sym${travelCost.roundToInt()} ($travelBreakdownSubtitle)")
                      appendLine("Stay: ${if (stayTotal <= 0.0) "Excluded ($sym 0)" else "$sym${stayTotal.roundToInt()} ($stayBreakdownSubtitle)"}")
                      appendLine("Food: ${if (foodTotal <= 0.0) "Excluded ($sym 0)" else "$sym${foodTotal.roundToInt()} ($foodBreakdownSubtitle)"}")
                      if (extrasTotal > 0.0) {
                        appendLine("Extras & Buffer: $sym${extrasTotal.roundToInt()} ($extrasBreakdownSubtitle)")
                      }
                      appendLine("--------------------------")
                      appendLine("Total: $sym${totalCost.roundToInt()}")
                      appendLine("Per Person: $sym${perPersonCost.roundToInt()}")
                    }
                  val shareIntent =
                    Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_SUBJECT, "TRAOM Budget: $routeText")
                      putExtra(Intent.EXTRA_TEXT, summary)
                    }
                  runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, "Share Trip Budget"))
                  }
                },
                enabled = destination.trim().isNotEmpty() && totalCost > 0.0,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TraomBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomGold),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("budget_share_button"),
              ) {
                Icon(Icons.Filled.Share, contentDescription = "Share Budget", modifier = Modifier.size(18.dp))
              }
              if (onPlanTripWithBudget != null) {
                OutlinedButton(
                  onClick = {
                    onPlanTripWithBudget(
                      destination.trim(),
                      totalCost,
                      currency,
                      days,
                      matchedVibe,
                    )
                  },
                  enabled = destination.trim().isNotEmpty() && totalCost > 0.0,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.8f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomGold),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("budget_plan_trip_button"),
                ) {
                  Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Create Group", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              Button(
                onClick = {
                  val placeName = liveEstimate?.matchedLabel ?: destination.trim()
                  val savedActivitiesAndLocal = localTransportTotal + activitiesTotal
                  val savedStayPerNight = if (selectedStayOption == BudgetStayOption.NONE) 0.0 else stayPerNight
                  onSaveEstimate(
                    "$placeName (${days}D/${nightsCount}N • $travelers G)",
                    destination.trim(),
                    days,
                    travelers,
                    travelCost,
                    savedStayPerNight,
                    foodPerPersonDay,
                    savedActivitiesAndLocal,
                    bufferPercent,
                    currency,
                  )
                },
                enabled = destination.trim().isNotEmpty() && totalCost > 0.0,
                shape = RoundedCornerShape(14.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = TraomGold,
                    contentColor = TraomOnGold,
                  ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("budget_save_button"),
              ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Estimate", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      } else {
        // Saved Estimates Tab
        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (savedEstimates.isEmpty()) {
            item(key = "empty_saved_estimates") {
              Surface(
                color = TraomSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, TraomBorder),
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(28.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.BookmarkBorder,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(36.dp),
                  )
                  Text(
                    text = "No Saved Estimates Yet",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TraomTextPrimary,
                  )
                  Text(
                    text = "Calculate a trip in Estimator and tap Save Estimate to access it anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextSecondary,
                  )
                }
              }
            }
          } else {
            items(savedEstimates, key = { it.id }) { est ->
              SavedEstimateItemCard(
                estimate = est,
                onSelect = {
                  destination = est.destination
                  isManualDistanceOverride = false
                  customSeatFareText = ""
                  days = est.days.coerceIn(1, 60)
                  travelers = est.travelersCount.coerceIn(1, 50)
                  currency = est.currency
                  selectedTab = 0
                },
                onDelete = { onDeleteEstimate(est.id) },
              )
            }
          }
        }
      }

      // 4. Bottom Navigation Bar (Estimator | Saved | Explore)
      TripEstimateBottomBar(
        selectedTab = selectedTab,
        savedCount = savedEstimates.size,
        onSelectEstimator = { selectedTab = 0 },
        onSelectSaved = { selectedTab = 1 },
        onOpenExplore = onOpenExplore,
      )
    }
  }
}

@Composable
private fun AiFareCompactPanel(
  origin: String,
  destination: String,
  aiFareState: AiFareUiState,
  useAiFareOverride: Boolean,
  onToggleUseAi: () -> Unit,
  onCheckFaresWithAi: (forceRefresh: Boolean) -> Unit,
) {
  val hasRoute = origin.trim().isNotBlank() && destination.trim().isNotBlank()
  val matchingResult =
    (aiFareState as? AiFareUiState.Success)?.result?.takeIf {
      it.originQuery.equals(origin.trim(), ignoreCase = true) &&
        it.destinationQuery.equals(destination.trim(), ignoreCase = true)
    }

  Surface(
    color = com.example.ui.theme.TraomSurfaceInset,
    shape = RoundedCornerShape(14.dp),
    border =
      BorderStroke(
        width = 1.dp,
        color =
          when {
            matchingResult != null && useAiFareOverride -> TraomSuccess.copy(alpha = 0.65f)
            aiFareState is AiFareUiState.Error -> TraomError.copy(alpha = 0.65f)
            else -> TraomGold.copy(alpha = 0.45f)
          },
      ),
    modifier = Modifier.fillMaxWidth().testTag("budget_ai_fare_panel"),
  ) {
    Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = "AI Fare Finder",
            tint = if (matchingResult != null && useAiFareOverride) TraomSuccess else TraomGold,
            modifier = Modifier.size(15.dp),
          )
          Column {
            Text(
              text = "Live Rail · Bus · Flight Fares",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
            )
            Text(
              text =
                matchingResult?.routeSummary
                  ?: if (hasRoute) "${origin.trim()} → ${destination.trim()}" else "Enter origin & destination",
              style = MaterialTheme.typography.labelSmall,
              color = TraomTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (aiFareState is AiFareUiState.Loading) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TraomGold)
        } else if (matchingResult != null) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(
              onClick = onToggleUseAi,
              color = if (useAiFareOverride) com.example.ui.theme.TraomGreenTintBg else TraomSurfaceElevated,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, if (useAiFareOverride) TraomSuccess else TraomBorder),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("budget_ai_apply_toggle"),
            ) {
              Text(
                text = if (useAiFareOverride) "Applied ✓" else "Use",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (useAiFareOverride) TraomSuccess else TraomTextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
            IconButton(
              onClick = { onCheckFaresWithAi(true) },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = "Refresh live fares", tint = TraomGold, modifier = Modifier.size(16.dp))
            }
          }
        } else {
          Surface(
            onClick = { if (hasRoute) onCheckFaresWithAi(false) },
            color = TraomGoldSoft,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, TraomGold),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("budget_check_ai_fares_button"),
          ) {
            Text(
              text = "Check Fares",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            )
          }
        }
      }

      if (aiFareState is AiFareUiState.Error) {
        Text(
          text = aiFareState.message,
          style = MaterialTheme.typography.labelSmall,
          color = TraomError,
        )
      }
    }
  }
}
