package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ui.screens.BudgetDiningOption
import com.example.ui.screens.BudgetStayOption
import com.example.ui.screens.BusCoachType
import com.example.ui.screens.IrctcTrainClass
import com.example.ui.screens.RouteFareQuote
import com.example.ui.screens.TripSeasonTier
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiFareViewModel"
private const val FAST_PRIMARY_TIMEOUT_MS = 30_000L
private const val FALLBACK_AI_TIMEOUT_MS = 60_000L
private const val FAST_PRIMARY_MODEL_NAME = "gemini-3.5-flash-lite"
private const val STANDARD_FALLBACK_MODEL_NAME = "gemini-3.8-flash"

data class AiRouteFareResult(
  val originQuery: String,
  val destinationQuery: String,
  val routeSummary: String,
  val distanceKm: Int,
  val nearestRailStation: String,
  val irctcSlOneWayInr: Int,
  val irctc3eOneWayInr: Int,
  val irctc3aOneWayInr: Int,
  val irctc2aOneWayInr: Int,
  val irctcCcOneWayInr: Int,
  val suggestedTrains: String,
  val busOrdinaryOneWayInr: Int,
  val busAcOneWayInr: Int,
  val busVolvoOneWayInr: Int,
  val busOperatorNote: String,
  val flightOneWayInr: Int,
  val flightRoundTripInr: Int,
  val nearestAirportNote: String,
  val fareTip: String,
  val stayHostelPerNightInr: Int = 0,
  val stayEconomyPerNightInr: Int = 0,
  val stayComfortPerNightInr: Int = 0,
  val stayLuxuryPerNightInr: Int = 0,
  val diningSaverMealInr: Int = 0,
  val diningComfortMealInr: Int = 0,
  val diningPremiumMealInr: Int = 0,
  val stayDiningTip: String = "",
  val isWebGrounded: Boolean = false,
  val groundingSources: List<String> = emptyList(),
) {
  fun trainOneWayForClass(trainClass: IrctcTrainClass): Int =
    when (trainClass) {
      IrctcTrainClass.SL -> irctcSlOneWayInr
      IrctcTrainClass.THREE_E -> irctc3eOneWayInr
      IrctcTrainClass.THREE_A -> irctc3aOneWayInr
      IrctcTrainClass.TWO_A -> irctc2aOneWayInr
      IrctcTrainClass.CC -> irctcCcOneWayInr
    }.coerceAtLeast(0)

  fun busOneWayForType(busCoachType: BusCoachType): Int =
    when (busCoachType) {
      BusCoachType.ORDINARY -> busOrdinaryOneWayInr
      BusCoachType.AC_SEATER -> busAcOneWayInr
      BusCoachType.VOLVO_SLEEPER -> busVolvoOneWayInr
    }.coerceAtLeast(0)

  fun stayPerNightForOption(option: BudgetStayOption): Int =
    when (option) {
      BudgetStayOption.HOSTEL_DORM -> stayHostelPerNightInr
      BudgetStayOption.ECONOMY_STAY -> stayEconomyPerNightInr
      BudgetStayOption.COMFORT_HOTEL -> stayComfortPerNightInr
      BudgetStayOption.LUXURY_RESORT -> stayLuxuryPerNightInr
      BudgetStayOption.NONE -> 0
    }.coerceAtLeast(0)

  fun diningMealForOption(option: BudgetDiningOption): Int =
    when (option) {
      BudgetDiningOption.SAVER -> diningSaverMealInr
      BudgetDiningOption.COMFORT -> diningComfortMealInr
      BudgetDiningOption.PREMIUM -> diningPremiumMealInr
      BudgetDiningOption.NONE -> 0
    }.coerceAtLeast(0)

  val hasStayDiningRates: Boolean
    get() =
      stayEconomyPerNightInr > 0 &&
        stayComfortPerNightInr > 0 &&
        diningSaverMealInr > 0
}

sealed interface AiFareUiState {
  data object Idle : AiFareUiState
  data object Loading : AiFareUiState
  data class Success(val result: AiRouteFareResult) : AiFareUiState
  data class Error(val message: String) : AiFareUiState
}

internal fun extractJsonObjectPayload(rawText: String): String {
  val trimmed = rawText.trim()
  if (trimmed.startsWith("{") && trimmed.endsWith("}")) return trimmed
  val firstBrace = trimmed.indexOf('{')
  val lastBrace = trimmed.lastIndexOf('}')
  return if (firstBrace >= 0 && lastBrace > firstBrace) {
    trimmed.substring(firstBrace, lastBrace + 1)
  } else {
    trimmed
  }
}

fun parseAiRouteFareJson(
  jsonString: String,
  originQuery: String,
  destinationQuery: String,
  isWebGrounded: Boolean = false,
  groundingSources: List<String> = emptyList(),
): AiRouteFareResult {
  val json = JSONObject(extractJsonObjectPayload(jsonString))
  val dist = json.optInt("distanceKm", 0).coerceAtLeast(0)
  val sl = json.optInt("irctcSlOneWayInr", 0).coerceAtLeast(0)
  val threeE = json.optInt("irctc3eOneWayInr", 0).coerceAtLeast(0).let { if (it > 0) it else (sl * 2.2).toInt() }
  val threeA = json.optInt("irctc3aOneWayInr", 0).coerceAtLeast(0).let { if (it > 0) it else (sl * 2.5).toInt() }
  val twoA = json.optInt("irctc2aOneWayInr", 0).coerceAtLeast(0).let { if (it > 0) it else (threeA * 1.45).toInt() }
  val cc = json.optInt("irctcCcOneWayInr", 0).coerceAtLeast(0).let { if (it > 0) it else threeE }

  val busOrd = json.optInt("busOrdinaryOneWayInr", 0).coerceAtLeast(0)
  val busAc = json.optInt("busAcOneWayInr", 0).coerceAtLeast(0).let { if (it > 0) it else (busOrd * 1.4).toInt() }
  val busVolvo = json.optInt("busVolvoOneWayInr", 0).coerceAtLeast(0).let { if (it > 0) it else (busAc * 1.45).toInt() }

  val flightOneWayRaw = json.optInt("flightOneWayInr", 0).coerceAtLeast(0)
  val flightRtRaw = json.optInt("flightRoundTripInr", 0).coerceAtLeast(0)
  val flightOneWay = if (flightOneWayRaw > 0) flightOneWayRaw else (flightRtRaw / 2)
  val flightRt = if (flightRtRaw > 0) flightRtRaw else flightOneWay * 2

  val stayHostel = json.optInt("stayHostelPerNightInr", 0).coerceAtLeast(0)
  val stayEconomy =
    json.optInt("stayEconomyPerNightInr", 0).coerceAtLeast(0).let {
      if (it > 0) it else if (stayHostel > 0) (stayHostel * 2.1).toInt() else 0
    }
  val stayComfort =
    json.optInt("stayComfortPerNightInr", 0).coerceAtLeast(0).let {
      if (it > 0) it else if (stayEconomy > 0) (stayEconomy * 1.9).toInt() else 0
    }
  val stayLuxury =
    json.optInt("stayLuxuryPerNightInr", 0).coerceAtLeast(0).let {
      if (it > 0) it else if (stayComfort > 0) (stayComfort * 2.4).toInt() else 0
    }

  val diningSaver = json.optInt("diningSaverMealInr", 0).coerceAtLeast(0)
  val diningComfort =
    json.optInt("diningComfortMealInr", 0).coerceAtLeast(0).let {
      if (it > 0) it else if (diningSaver > 0) (diningSaver * 1.9).toInt() else 0
    }
  val diningPremium =
    json.optInt("diningPremiumMealInr", 0).coerceAtLeast(0).let {
      if (it > 0) it else if (diningComfort > 0) (diningComfort * 2.1).toInt() else 0
    }

  return AiRouteFareResult(
    originQuery = originQuery.trim(),
    destinationQuery = destinationQuery.trim(),
    routeSummary =
      json.optString("routeSummary", "").ifBlank {
        if (originQuery.isNotBlank()) "$originQuery → $destinationQuery" else destinationQuery.trim()
      },
    distanceKm = dist,
    nearestRailStation = json.optString("nearestRailStation", destinationQuery.trim()),
    irctcSlOneWayInr = sl,
    irctc3eOneWayInr = threeE,
    irctc3aOneWayInr = threeA,
    irctc2aOneWayInr = twoA,
    irctcCcOneWayInr = cc,
    suggestedTrains = json.optString("suggestedTrains", ""),
    busOrdinaryOneWayInr = busOrd,
    busAcOneWayInr = busAc,
    busVolvoOneWayInr = busVolvo,
    busOperatorNote = json.optString("busOperatorNote", ""),
    flightOneWayInr = flightOneWay,
    flightRoundTripInr = flightRt,
    nearestAirportNote = json.optString("nearestAirportNote", ""),
    fareTip = json.optString("fareTip", ""),
    stayHostelPerNightInr = stayHostel,
    stayEconomyPerNightInr = stayEconomy,
    stayComfortPerNightInr = stayComfort,
    stayLuxuryPerNightInr = stayLuxury,
    diningSaverMealInr = diningSaver,
    diningComfortMealInr = diningComfort,
    diningPremiumMealInr = diningPremium,
    stayDiningTip = json.optString("stayDiningTip", ""),
    isWebGrounded = isWebGrounded,
    groundingSources = groundingSources.distinct().take(4),
  )
}

fun applyAiFareOverrideToRouteQuote(
  baseQuote: RouteFareQuote?,
  aiFare: AiRouteFareResult,
  irctcClass: IrctcTrainClass,
  busCoachType: BusCoachType,
): RouteFareQuote {
  val trainOneWay =
    aiFare.trainOneWayForClass(irctcClass).takeIf { it > 0 }
      ?: baseQuote?.irctcTrainOneWayInr
      ?: 0
  val busOneWay =
    aiFare.busOneWayForType(busCoachType).takeIf { it > 0 }
      ?: baseQuote?.busOneWayInr
      ?: 0
  val flightRt =
    aiFare.flightRoundTripInr.takeIf { it > 0 }
      ?: baseQuote?.flightRoundTripInr
      ?: 0

  val resolvedDistance = aiFare.distanceKm.takeIf { it > 0 } ?: baseQuote?.roadDistanceKm ?: 300
  val resolvedRailKm = baseQuote?.railDistanceKm ?: resolvedDistance

  return RouteFareQuote(
    originLabel = aiFare.originQuery.ifBlank { baseQuote?.originLabel.orEmpty() },
    destinationLabel = aiFare.destinationQuery.ifBlank { baseQuote?.destinationLabel.orEmpty() },
    straightDistanceKm = baseQuote?.straightDistanceKm ?: (resolvedDistance * 0.8).toInt().coerceAtLeast(50),
    roadDistanceKm = resolvedDistance,
    railDistanceKm = resolvedRailKm,
    isMountainTerrain = baseQuote?.isMountainTerrain ?: false,
    isIslandRoute = baseQuote?.isIslandRoute ?: false,
    isInternationalRoute = baseQuote?.isInternationalRoute ?: false,
    railStationLabel = aiFare.nearestRailStation.ifBlank { baseQuote?.railStationLabel.orEmpty() },
    lastMileTransferOneWayInr = 0,
    irctcRailOnlyOneWayInr = trainOneWay,
    irctcTrainOneWayInr = trainOneWay,
    irctcTrainRoundTripInr = trainOneWay * 2,
    irctcTrainNote =
      aiFare.suggestedTrains.ifBlank {
        baseQuote?.irctcTrainNote ?: "Live AI IRCTC ${irctcClass.code} fare"
      },
    busOneWayInr = busOneWay,
    busRoundTripInr = busOneWay * 2,
    busNote =
      aiFare.busOperatorNote.ifBlank {
        baseQuote?.busNote ?: "Live AI ${busCoachType.label} fare"
      },
    bikeRoundTripInr = baseQuote?.bikeRoundTripInr ?: (((resolvedDistance * 2 * 3.0) + 250).toInt()),
    bikeNote = baseQuote?.bikeNote ?: "Fuel + tolls (~${resolvedDistance * 2} km RT)",
    flightRoundTripInr = flightRt,
    flightNote =
      aiFare.nearestAirportNote.ifBlank {
        baseQuote?.flightNote ?: "Live AI Economy round trip"
      },
  )
}

private data class RawFarePayload(
  val jsonText: String,
  val isWebGrounded: Boolean,
  val groundingSources: List<String>,
)

class AiFareViewModel : ViewModel() {
  private val fareSchema =
    Schema.obj(
      properties =
        mapOf(
          "routeSummary" to Schema.string(description = "Short route e.g. 'Jaipur → Udaipur (~395 km)'"),
          "distanceKm" to Schema.integer(description = "Actual one-way driving road distance in km"),
          "nearestRailStation" to Schema.string(description = "Nearest destination railway station name & code"),
          "irctcSlOneWayInr" to Schema.integer(description = "IRCTC Sleeper (SL) one-way fare per adult in INR"),
          "irctc3eOneWayInr" to Schema.integer(description = "IRCTC 3E one-way fare per adult in INR"),
          "irctc3aOneWayInr" to Schema.integer(description = "IRCTC 3A one-way fare per adult in INR"),
          "irctc2aOneWayInr" to Schema.integer(description = "IRCTC 2A one-way fare per adult in INR"),
          "irctcCcOneWayInr" to Schema.integer(description = "IRCTC Chair Car (CC) one-way fare per adult in INR"),
          "suggestedTrains" to Schema.string(description = "1-2 popular trains & duration"),
          "busOrdinaryOneWayInr" to Schema.integer(description = "State roadways Non-AC Ordinary bus one-way INR"),
          "busAcOneWayInr" to Schema.integer(description = "AC Seater bus one-way INR"),
          "busVolvoOneWayInr" to Schema.integer(description = "Volvo AC Sleeper bus one-way INR"),
          "busOperatorNote" to Schema.string(description = "Bus operators & travel time"),
          "flightOneWayInr" to Schema.integer(description = "Economy one-way flight INR between nearest airports"),
          "flightRoundTripInr" to Schema.integer(description = "Economy round-trip flight INR"),
          "nearestAirportNote" to Schema.string(description = "Nearest airport IATA codes, airlines & flight time"),
          "fareTip" to Schema.string(description = "1-line practical Train vs Bus vs Flight tip"),
          "stayHostelPerNightInr" to Schema.integer(description = "Typical destination Hostel Dorm bed price per night in INR"),
          "stayEconomyPerNightInr" to Schema.integer(description = "Typical destination Economy/Budget 2-star hotel room per night in INR"),
          "stayComfortPerNightInr" to Schema.integer(description = "Typical destination Comfort 3-star hotel room per night in INR"),
          "stayLuxuryPerNightInr" to Schema.integer(description = "Typical destination Luxury 4-5 star resort/hotel room per night in INR"),
          "diningSaverMealInr" to Schema.integer(description = "Typical destination budget/local dhaba/street meal per person in INR"),
          "diningComfortMealInr" to Schema.integer(description = "Typical destination casual cafe/mid-range restaurant meal per person in INR"),
          "diningPremiumMealInr" to Schema.integer(description = "Typical destination fine-dining/resort meal per person in INR"),
          "stayDiningTip" to Schema.string(description = "1-line destination stay & local food pricing tip (<14 words)"),
        ),
    )

  private val structuredGenConfig by lazy {
    generationConfig {
      temperature = 0.1f
      maxOutputTokens = 960
      responseMimeType = "application/json"
      responseSchema = fareSchema
    }
  }

  // Tier 1: Ultra-fast Gemini 3.5 Flash-Lite Structured JSON (~2-5s latency)
  private val fastPrimaryModel by lazy {
    Firebase.ai.generativeModel(
      modelName = FAST_PRIMARY_MODEL_NAME,
      generationConfig = structuredGenConfig,
    )
  }

  // Tier 2: Gemini 3.8 Flash Structured JSON backup (60s window)
  private val standardFallbackModel by lazy {
    Firebase.ai.generativeModel(
      modelName = STANDARD_FALLBACK_MODEL_NAME,
      generationConfig = structuredGenConfig,
    )
  }

  private val cache = ConcurrentHashMap<String, AiRouteFareResult>()
  private var activeLookupJob: Job? = null
  private var activeRouteKey: String = ""

  private val _uiState = MutableStateFlow<AiFareUiState>(AiFareUiState.Idle)
  val uiState: StateFlow<AiFareUiState> = _uiState.asStateFlow()

  fun resetIfRouteChanged(origin: String, destination: String) {
    val cleanOrigin = origin.trim()
    val cleanDest = destination.trim()
    val nextKey =
      if (cleanDest.length < 2) {
        ""
      } else {
        "${cleanOrigin.lowercase()}|${cleanDest.lowercase()}"
      }
    if (nextKey.isEmpty() || (activeRouteKey.isNotEmpty() && activeRouteKey != nextKey)) {
      activeLookupJob?.cancel()
      activeLookupJob = null
      activeRouteKey = ""
      if (_uiState.value !is AiFareUiState.Idle) {
        _uiState.value = AiFareUiState.Idle
      }
      return
    }
    val active = (_uiState.value as? AiFareUiState.Success)?.result ?: return
    if (!active.destinationQuery.equals(cleanDest, ignoreCase = true) ||
      (cleanOrigin.isNotBlank() && !active.originQuery.equals(cleanOrigin, ignoreCase = true))
    ) {
      _uiState.value = AiFareUiState.Idle
    }
  }

  private fun extractGroundingSources(response: GenerateContentResponse): Pair<Boolean, List<String>> {
    val metadata = response.candidates.firstOrNull()?.groundingMetadata ?: return false to emptyList()
    val sources =
      metadata.groundingChunks
        .mapNotNull { chunk ->
          val web = chunk.web ?: return@mapNotNull null
          val title = web.title?.trim().orEmpty()
          val uri = web.uri?.trim().orEmpty()
          when {
            title.isNotBlank() && title.length <= 36 -> title
            uri.isNotBlank() ->
              uri
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .substringBefore("/")
            else -> null
          }
        }
        .filter { it.isNotBlank() }
        .distinct()
        .take(4)
    val grounded = sources.isNotEmpty() || metadata.webSearchQueries.isNotEmpty()
    return grounded to sources
  }

  private suspend fun requestLiveFarePayload(
    structuredPrompt: String,
  ): RawFarePayload {
    // 1. Primary: Ultra-fast Gemini 3.5 Flash-Lite with strict JSON schema
    try {
      val response =
        withTimeout(FAST_PRIMARY_TIMEOUT_MS) {
          fastPrimaryModel.generateContent(structuredPrompt)
        }
      val text = response.text?.takeIf { it.isNotBlank() }
        ?: throw IllegalStateException("AI returned an empty fare response.")
      return RawFarePayload(text, isWebGrounded = false, groundingSources = emptyList())
    } catch (timeoutErr: TimeoutCancellationException) {
      // Catch TimeoutCancellationException BEFORE CancellationException so fallback runs cleanly
      Log.w(TAG, "$FAST_PRIMARY_MODEL_NAME timed out; falling back to $STANDARD_FALLBACK_MODEL_NAME", timeoutErr)
    } catch (e: CancellationException) {
      throw e
    } catch (firstErr: Exception) {
      Log.w(TAG, "$FAST_PRIMARY_MODEL_NAME failed; falling back to $STANDARD_FALLBACK_MODEL_NAME", firstErr)
    }

    // 2. Fallback: Gemini 3.8 Flash with strict JSON schema and 60s window
    val response =
      withTimeout(FALLBACK_AI_TIMEOUT_MS) {
        standardFallbackModel.generateContent(structuredPrompt)
      }
    val text = response.text?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("AI returned an empty fare response.")
    return RawFarePayload(text, isWebGrounded = false, groundingSources = emptyList())
  }

  fun fetchAccurateFares(
    origin: String,
    destination: String,
    days: Int,
    travelers: Int,
    season: TripSeasonTier,
    forceRefresh: Boolean = false,
  ) {
    val cleanOrigin = origin.trim()
    val cleanDest = destination.trim()
    if (cleanDest.length < 2) {
      _uiState.value = AiFareUiState.Error("Enter Destination city first.")
      return
    }

    val routeKey = "${cleanOrigin.lowercase()}|${cleanDest.lowercase()}"
    val cacheKey = "$routeKey|${season.name}"
    if (!forceRefresh) {
      cache[cacheKey]?.let { cached ->
        activeLookupJob?.cancel()
        activeLookupJob = null
        activeRouteKey = routeKey
        _uiState.value = AiFareUiState.Success(cached)
        return
      }
    }

    activeLookupJob?.cancel()
    activeRouteKey = routeKey
    activeLookupJob =
      viewModelScope.launch {
        _uiState.value = AiFareUiState.Loading
        try {
          val structuredPrompt =
            if (cleanOrigin.length >= 2 && !cleanOrigin.equals(cleanDest, ignoreCase = true)) {
              """
              Return realistic current travel, accommodation, and dining prices in INR (whole integers > 0) for a trip from "$cleanOrigin" to "$cleanDest" ($days days, $travelers travelers, ${season.label} season).
              Include:
              - distanceKm: one-way driving road distance in km.
              - IRCTC Train (SL, 3E, 3A, 2A, CC) one-way per adult + nearestRailStation (if hill station, add state bus transfer from railhead) + suggestedTrains.
              - Bus (State Ordinary Non-AC, AC Seater, Volvo AC Sleeper) one-way per adult + busOperatorNote.
              - Flight (Economy Saver one-way & round-trip) + nearestAirportNote.
              - Accommodation SPECIFIC to "$cleanDest" in ${season.label} season (INR per night): stayHostelPerNightInr (hostel dorm bed), stayEconomyPerNightInr (budget 2-star room), stayComfortPerNightInr (3-star hotel room), stayLuxuryPerNightInr (4-5 star resort/hotel room). Reflect real local market prices (e.g. Goa/Leh/Shimla/Mumbai/Dubai vs budget towns).
              - Dining SPECIFIC to "$cleanDest" (INR per single meal per person): diningSaverMealInr (local dhaba/street), diningComfortMealInr (casual cafe/restaurant), diningPremiumMealInr (fine dining/resort).
              - fareTip (<12 words) & stayDiningTip (1 concise local stay/food insight for "$cleanDest", <14 words). Keep all text notes concise.
              """.trimIndent()
            } else {
              """
              Return realistic current local accommodation and dining prices SPECIFIC to destination "$cleanDest" in INR (whole integers > 0, ${season.label} season, $days days, $travelers travelers).
              - Set transport fare integers (distanceKm, irctc*, bus*, flight*) to 0 and transport notes to "".
              - Accommodation SPECIFIC to "$cleanDest" (INR per night): stayHostelPerNightInr (hostel dorm bed), stayEconomyPerNightInr (budget 2-star room), stayComfortPerNightInr (3-star hotel room), stayLuxuryPerNightInr (4-5 star resort/hotel room). Reflect real local city/destination rates.
              - Dining SPECIFIC to "$cleanDest" (INR per single meal per person): diningSaverMealInr (local dhaba/budget), diningComfortMealInr (cafe/casual restaurant), diningPremiumMealInr (fine dining).
              - stayDiningTip: 1 concise local stay & food price tip for "$cleanDest" (<14 words).
              """.trimIndent()
            }

          val parsed =
            withContext(Dispatchers.IO) {
              val payload = requestLiveFarePayload(structuredPrompt)
              parseAiRouteFareJson(
                jsonString = payload.jsonText,
                originQuery = cleanOrigin,
                destinationQuery = cleanDest,
                isWebGrounded = payload.isWebGrounded,
                groundingSources = payload.groundingSources,
              )
            }
          cache[cacheKey] = parsed
          _uiState.value = AiFareUiState.Success(parsed)
        } catch (e: TimeoutCancellationException) {
          Log.e(TAG, "AI fare lookup timed out", e)
          _uiState.value = AiFareUiState.Error("Something went wrong. Please tap Retry to try again.")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e(TAG, "AI fare lookup failed", e)
          _uiState.value = AiFareUiState.Error(com.example.data.firestore.GENERIC_USER_ERROR_MESSAGE)
        }
      }
  }
}
