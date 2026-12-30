package com.example.ai

import android.util.Log
import com.example.ui.screens.ExploreDestination
import com.example.ui.screens.NearbyAttraction
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val ITINERARY_TAG = "AiItineraryGenerator"
private const val ITINERARY_PRIMARY_MODEL = "gemini-4-hydrogen"
private const val ITINERARY_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val ITINERARY_PRIMARY_TIMEOUT_MS = 25_000L
private const val ITINERARY_FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES =
  listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

const val MIN_CUSTOM_ITINERARY_DAYS = 1
const val MAX_CUSTOM_ITINERARY_DAYS = 14

enum class ItineraryTransportMode(
  val shortLabel: String,
  val englishArrive: String,
  val hinglishArrive: String,
) {
  TRAIN(
    shortLabel = "Train",
    englishArrive = "Arrive by train",
    hinglishArrive = "Train se arrival",
  ),
  BUS(
    shortLabel = "Bus",
    englishArrive = "Arrive by Volvo/bus",
    hinglishArrive = "Bus / Volvo se arrival",
  ),
  CAR(
    shortLabel = "Car",
    englishArrive = "Roadtrip by car/cab",
    hinglishArrive = "Car / cab se roadtrip",
  ),
  BIKE(
    shortLabel = "Bike",
    englishArrive = "Ride in by bike",
    hinglishArrive = "Bike ride se entry",
  ),
}

enum class ItineraryLanguage(
  val shortLabel: String,
  val aiDirective: String,
) {
  ENGLISH(
    shortLabel = "English",
    aiDirective = "Write crisp, natural English.",
  ),
  HINGLISH(
    shortLabel = "Hinglish",
    aiDirective =
      "Write natural conversational Hinglish using ONLY Roman script (Hindi + English mix, e.g. 'Train se arrival karein, hotel check-in ke baad aas-paas ghoomein aur local food try karein'). NEVER use Devanagari script.",
  ),
}

enum class ItineraryPace(
  val label: String,
  val shortLabel: String,
  val aiDirective: String,
) {
  BALANCED(
    label = "Balanced",
    shortLabel = "Balanced",
    aiDirective = "well-paced mix of iconic landmarks, local food, waterfalls, new offbeat places, and light adventure",
  ),
  SPIRITUAL(
    label = "Dharmik & Darshan",
    shortLabel = "Dharmik",
    aiDirective = "temple darshans, dawn/evening aarti, holy ghats or sacred falls, sattvik food, and serene heritage walks",
  ),
  RELAXED(
    label = "Relaxed & Leisure",
    shortLabel = "Relaxed",
    aiDirective = "unhurried hotel check-in, scenic cafes, local food trails, lakeside/waterfall views, and gentle sunset walks",
  ),
  ADVENTURE(
    label = "Adventure & Offbeat",
    shortLabel = "Adventure",
    aiDirective = "scenic rides, hidden trails, waterfalls, thrilling outdoor sports, and sunrise/sunset ridge treks",
  ),
}

enum class ItineraryBudgetTier(
  val shortLabel: String,
  val label: String,
  val costMultiplier: Double,
  val stayFoodGuidance: String,
) {
  BUDGET(
    shortLabel = "Budget",
    label = "Budget Backpacker",
    costMultiplier = 0.72,
    stayFoodGuidance = "budget hostels/dharamshalas, local buses or shared autos, and authentic street food / dhabas",
  ),
  COMFORT(
    shortLabel = "Comfort",
    label = "Mid-Range Comfort",
    costMultiplier = 1.0,
    stayFoodGuidance = "clean 3-star hotels or homestays, private cab/scooter rentals, and popular regional cafes/restaurants",
  ),
  LUXURY(
    shortLabel = "Luxury",
    label = "Boutique & Luxury",
    costMultiplier = 1.55,
    stayFoodGuidance = "heritage resorts or scenic boutique stays, private chauffeur transfers, and curated fine-dining",
  ),
}

fun defaultPaceForCategory(category: String): ItineraryPace =
  when (category.trim().lowercase()) {
    "spiritual" -> ItineraryPace.SPIRITUAL
    "adventure", "wildlife" -> ItineraryPace.ADVENTURE
    "coast" -> ItineraryPace.RELAXED
    else -> ItineraryPace.BALANCED
  }

internal fun formatDayItineraryStep(dayNumber: Int, rawTitle: String, rawBody: String): String {
  val cleanTitle =
    rawTitle
      .replace(Regex("^Day\\s*\\d+\\s*[•\\-:]*\\s*", RegexOption.IGNORE_CASE), "")
      .trim()
      .ifBlank { "Explore Day $dayNumber" }
      .take(48)
  val cleanBody = rawBody.trim().replace(Regex("\\s+"), " ").take(216)
  return "Day $dayNumber • $cleanTitle: $cleanBody".take(275)
}

internal fun renumberItinerarySteps(steps: List<String>, fallbackPlaceName: String): List<String> =
  steps.mapIndexed { idx, raw ->
    val dayNum = idx + 1
    val trimmed = raw.trim()
    val colonIdx = trimmed.indexOf(':')
    if (colonIdx > 0) {
      val heading = trimmed.substring(0, colonIdx)
      val body = trimmed.substring(colonIdx + 1).trim().ifBlank { "Explore $fallbackPlaceName at your own pace." }
      formatDayItineraryStep(dayNum, heading, body)
    } else {
      formatDayItineraryStep(
        dayNum,
        "Explore $fallbackPlaceName",
        trimmed.ifBlank { "Discover local highlights and regional flavors in $fallbackPlaceName." },
      )
    }
  }

private fun shortenSpotName(raw: String, maxLen: Int = 24): String =
  raw.trim().replace(Regex("\\s+"), " ").take(maxLen).trimEnd(',', ' ', '-')

/**
 * Builds an instant, non-repetitive Day 1..N 6-stage itinerary tailored to destination,
 * live nearby attractions, transport mode (Train/Bus/Car/Bike), English/Hinglish language,
 * trip pace, budget tier, and optional starting city.
 */
fun buildSmartDayItinerary(
  place: ExploreDestination,
  days: Int,
  pace: ItineraryPace = defaultPaceForCategory(place.category),
  nearbySpotsOverride: List<NearbyAttraction> = emptyList(),
  originCity: String = "",
  budgetTier: ItineraryBudgetTier = ItineraryBudgetTier.COMFORT,
  transportMode: ItineraryTransportMode = ItineraryTransportMode.TRAIN,
  language: ItineraryLanguage = ItineraryLanguage.ENGLISH,
): List<String> {
  val targetDays = days.coerceIn(MIN_CUSTOM_ITINERARY_DAYS, MAX_CUSTOM_ITINERARY_DAYS)
  val nearbySpots = nearbySpotsOverride.ifEmpty { place.nearbyHighlights }
  val placeShort = place.name.substringBefore("&").trim().ifBlank { place.name }.take(24)
  val regionShort = place.region.substringBefore(",").trim().ifBlank { place.region }.take(20)
  val cleanOrigin = originCity.trim().take(20)
  val isHinglish = language == ItineraryLanguage.HINGLISH

  val hotelStay =
    when (budgetTier) {
      ItineraryBudgetTier.BUDGET -> if (isHinglish) "Budget hotel/hostel" else "Budget stay"
      ItineraryBudgetTier.COMFORT -> if (isHinglish) "3-star hotel" else "Cozy hotel"
      ItineraryBudgetTier.LUXURY -> if (isHinglish) "Boutique resort" else "Scenic resort"
    }
  val foodStyle =
    when (budgetTier) {
      ItineraryBudgetTier.BUDGET -> if (isHinglish) "dhaba & street food" else "local dhaba & snacks"
      ItineraryBudgetTier.COMFORT -> if (isHinglish) "famous cafe & thali" else "regional thali & cafe"
      ItineraryBudgetTier.LUXURY -> if (isHinglish) "heritage dining" else "curated dining"
    }

  val spot1 = shortenSpotName(nearbySpots.getOrNull(0)?.name ?: placeShort)
  val spot2 = shortenSpotName(nearbySpots.getOrNull(1)?.name ?: "$placeShort Market")
  val spot3 = shortenSpotName(nearbySpots.getOrNull(2)?.name ?: "$regionShort Falls")
  val spot4 = shortenSpotName(nearbySpots.getOrNull(3)?.name ?: "$placeShort Point")

  val waterfallHint =
    nearbySpots.firstOrNull { spot ->
      val combined = "${spot.name} ${spot.description}".lowercase()
      listOf("fall", "waterfall", "jharna", "cascade", "lake", "river", "stream", "ghat", "spring", "tal")
        .any { combined.contains(it) }
    }?.name?.let { shortenSpotName(it) }
      ?: if (isHinglish) "$regionShort waterfall/nature" else "$regionShort falls & stream"

  val adventureHint =
    when (pace) {
      ItineraryPace.SPIRITUAL ->
        if (isHinglish) "Sunrise parikrama & hill walk" else "Sunrise ridge walk & aarti"
      ItineraryPace.ADVENTURE ->
        if (isHinglish) "Trek, zip/rafting ya sunset ridge" else "Trail trek, outdoor thrill & ridge"
      ItineraryPace.RELAXED ->
        if (isHinglish) "Sunset point boating/walk" else "Golden-hour boat & trail walk"
      ItineraryPace.BALANCED ->
        if (isHinglish) "Jeep safari/trek & sunset" else "Scenic trek & sunset ridge"
    }

  if (targetDays == 1) {
    val originBit =
      if (cleanOrigin.isNotBlank()) {
        if (isHinglish) "$cleanOrigin se ${transportMode.hinglishArrive}" else "${transportMode.englishArrive} from $cleanOrigin"
      } else {
        if (isHinglish) transportMode.hinglishArrive else transportMode.englishArrive
      }
    val oneDayBody =
      if (isHinglish) {
        "1. ${transportMode.shortLabel}: $originBit | 2. Hotel Check-in: $hotelStay | 3. Near Visit & Food: $spot1 & $foodStyle | 4. New Places: $spot2 | 5. Waterfall: $waterfallHint | 6. Adventure: $adventureHint"
      } else {
        "1. ${transportMode.shortLabel}: $originBit | 2. Hotel Check-in: $hotelStay | 3. Near Visit & Food: $spot1 & $foodStyle | 4. New Places: $spot2 | 5. Waterfall: $waterfallHint | 6. Adventure: $adventureHint"
      }
    val title = if (isHinglish) "$placeShort 6-Step Express" else "$placeShort 6-Step Express"
    return listOf(formatDayItineraryStep(1, title, oneDayBody))
  }

  val originArrivalText =
    if (cleanOrigin.isNotBlank()) {
      if (isHinglish) "$cleanOrigin se ${transportMode.hinglishArrive}" else "${transportMode.englishArrive} from $cleanOrigin"
    } else {
      if (isHinglish) "$placeShort mein ${transportMode.hinglishArrive}" else "${transportMode.englishArrive} in $placeShort"
    }

  val day1Title =
    if (isHinglish) "${transportMode.shortLabel} Arrival & Check-in" else "${transportMode.shortLabel} Arrival & Check-in"
  val day1Body =
    if (isHinglish) {
      "1. ${transportMode.shortLabel}: $originArrivalText | 2. Hotel Check-in: $hotelStay mein rest | 3. Near Visit & Food: $spot1 & $foodStyle | 4. New Places: Shaam ko naye local bazaar walk"
    } else {
      "1. ${transportMode.shortLabel}: $originArrivalText | 2. Hotel Check-in: $hotelStay freshen up | 3. Near Visit & Food: $spot1 & $foodStyle | 4. New Places: Evening local lanes walk"
    }

  val middleSteps = mutableListOf(formatDayItineraryStep(1, day1Title, day1Body))

  // Day 2 highlights waterfalls + adventure + nearby visit right away on 2–3 day trips too
  val usableNearby = if (nearbySpots.size > 1) nearbySpots.drop(1) else nearbySpots
  usableNearby.forEachIndexed { idx, spot ->
    if (middleSteps.size < targetDays - 1) {
      val sName = shortenSpotName(spot.name)
      val distTag = spot.distance.trim().take(12)
      val stepTitle =
        when (idx) {
          0 -> if (isHinglish) "Near Visit, Waterfall & Adventure" else "Near Visit, Falls & Adventure"
          1 -> if (isHinglish) "$sName & Nayi Jagah" else "$sName & New Places"
          else -> if (isHinglish) "$sName Explorer" else "$sName Excursion"
        }
      val stepBody =
        when (idx % 3) {
          0 ->
            if (isHinglish) {
              "3. Near Visit & Food: $sName ($distTag) & $foodStyle | 4. New Places: Hidden viewpoint | 5. Waterfall: $waterfallHint | 6. Adventure: $adventureHint"
            } else {
              "3. Near Visit & Food: $sName ($distTag) & $foodStyle | 4. New Places: Hidden viewpoint | 5. Waterfall: $waterfallHint | 6. Adventure: $adventureHint"
            }
          1 ->
            if (isHinglish) {
              "3. Near Visit & Food: $sName ($distTag) & local nashta | 4. New Places: Offbeat village/cafe | 5. Waterfall: Scenic stream stop | 6. Adventure: Evening ridge trail"
            } else {
              "3. Near Visit & Food: $sName ($distTag) & street snacks | 4. New Places: Offbeat village & art lanes | 5. Waterfall: Nature cascade halt | 6. Adventure: Sunset trail"
            }
          else ->
            if (isHinglish) {
              "3. Near Visit & Food: $sName ($distTag) & $foodStyle | 4. New Places: Naye photo spots in $regionShort | 5. Waterfall: Valley/river stop | 6. Adventure: Outdoor activity"
            } else {
              "3. Near Visit & Food: $sName ($distTag) & $foodStyle | 4. New Places: Unexplored corners of $regionShort | 5. Waterfall: Valley stream | 6. Adventure: Guided outdoor circuit"
            }
        }
      middleSteps.add(formatDayItineraryStep(middleSteps.size + 1, stepTitle, stepBody))
    }
  }

  // Extra 6–14 day pools in English or Hinglish with the exact stage structure
  val extraDayPool: List<Pair<String, String>> =
    if (isHinglish) {
      when (pace) {
        ItineraryPace.SPIRITUAL ->
          listOf(
            "Darshan, Waterfall & Parikrama" to
              "3. Near Visit & Food: Subah mandir darshan & prasad/thali | 4. New Places: Shant ashram gali | 5. Waterfall: Pavitra ghat/jharna snan | 6. Adventure: Sunrise parikrama walk",
            "Hidden Shrines & Scenic Valley" to
              "3. Near Visit & Food: Prachin temple & $foodStyle | 4. New Places: Naye heritage corners | 5. Waterfall: Pahadi stream halt | 6. Adventure: Hilltop aarti trek",
            "Ashram Peace & Local Crafts" to
              "3. Near Visit & Food: $spot3 & sattvik bhojan | 4. New Places: Local craft bazaar | 5. Waterfall: $waterfallHint | 6. Adventure: Morning ridge trail",
            "Extended Tirth & Nature Loop" to
              "3. Near Visit & Food: $spot4 & kulhad chai | 4. New Places: Offbeat village temple | 5. Waterfall: Valley spring | 6. Adventure: Nature walk & twilight chants",
          )
        ItineraryPace.ADVENTURE ->
          listOf(
            "Waterfall Trek & Thrill Day" to
              "3. Near Visit & Food: High-energy breakfast & $spot3 | 4. New Places: Secret valley road | 5. Waterfall: $waterfallHint dip | 6. Adventure: Rafting, zip ya ridge trek",
            "Offbeat ${transportMode.shortLabel} & Camp Trail" to
              "3. Near Visit & Food: Local dhaba & $spot4 | 4. New Places: Unexplored pass/hamlet | 5. Waterfall: Forest cascade | 6. Adventure: Rock/valley sport & stargazing",
            "Sunrise Peak & River Gorge" to
              "3. Near Visit & Food: Cafe brunch near $placeShort | 4. New Places: Hidden photo ridge | 5. Waterfall: Twin-falls loop | 6. Adventure: Guided trail & sunset camp",
            "Backroad Valley Explorer" to
              "3. Near Visit & Food: Roadside Maggi/thali | 4. New Places: Naya scenic loop in $regionShort | 5. Waterfall: Mountain stream | 6. Adventure: Cliff/forest hike",
          )
        ItineraryPace.RELAXED ->
          listOf(
            "Waterfall Picnic & Cafe Hop" to
              "2. Hotel Check-in: Slow morning rest | 3. Near Visit & Food: Brunch & $foodStyle | 4. New Places: Quiet art cafe | 5. Waterfall: $waterfallHint picnic | 6. Adventure: Sunset boat/walk",
            "Heritage Lanes & Hidden Spots" to
              "3. Near Visit & Food: Old market sweets & chai | 4. New Places: Hidden garden & viewpoints | 5. Waterfall: Riverside breeze | 6. Adventure: Gentle evening ridge stroll",
            "Scenic Drive & Rooftop Dusk" to
              "3. Near Visit & Food: $spot3 & regional thali | 4. New Places: Artisan studio walk | 5. Waterfall: Quiet lake/falls view | 6. Adventure: Easy panoramic walk",
            "Wellness, Nature & Local Vibe" to
              "3. Near Visit & Food: Slow breakfast & $spot4 | 4. New Places: Naye peaceful corners | 5. Waterfall: Scenic spring | 6. Adventure: Golden-hour nature loop",
          )
        ItineraryPace.BALANCED ->
          listOf(
            "Waterfall & Local Food Trail" to
              "3. Near Visit & Food: $spot3 & iconic $foodStyle | 4. New Places: Nayi heritage lanes | 5. Waterfall: $waterfallHint | 6. Adventure: Sunset ridge trek",
            "New Places & Adventure Loop" to
              "3. Near Visit & Food: Morning bazaar snacks & $spot4 | 4. New Places: Offbeat village near $regionShort | 5. Waterfall: Forest stream | 6. Adventure: Outdoor activity & bonfire",
            "Culture, Falls & Sunset Thrill" to
              "3. Near Visit & Food: $placeShort museum/temple & lunch | 4. New Places: Hidden viewpoint cafe | 5. Waterfall: Scenic falls | 6. Adventure: Jeep/trail circuit",
            "Valley Views & Bazaar Night" to
              "3. Near Visit & Food: Famous street food tour | 4. New Places: Artisan & handloom street | 5. Waterfall: Lake/riverfront | 6. Adventure: Sunrise viewpoint hike",
          )
      }
    } else {
      when (pace) {
        ItineraryPace.SPIRITUAL ->
          listOf(
            "Darshan, Holy Falls & Parikrama" to
              "3. Near Visit & Food: Dawn darshan & $foodStyle | 4. New Places: Quiet ashram lanes | 5. Waterfall: Sacred ghat/falls dip | 6. Adventure: Sunrise parikrama trail",
            "Hidden Shrines & Valley Peace" to
              "3. Near Visit & Food: Ancient temples & prasad lunch | 4. New Places: Heritage craft lanes | 5. Waterfall: Mountain stream halt | 6. Adventure: Sunset hilltop trek",
            "Sacred Views & Cultural Walk" to
              "3. Near Visit & Food: $spot3 & traditional sweets | 4. New Places: Lesser-known courtyard | 5. Waterfall: $waterfallHint | 6. Adventure: Guided ridge walk",
            "Extended Regional Darshan Loop" to
              "3. Near Visit & Food: $spot4 & kulhad chai | 4. New Places: Offbeat village shrine | 5. Waterfall: Valley spring | 6. Adventure: Twilight nature trail",
          )
        ItineraryPace.ADVENTURE ->
          listOf(
            "Waterfall Trek & Thrill Circuit" to
              "3. Near Visit & Food: Hearty brunch & $spot3 | 4. New Places: Offbeat forest road | 5. Waterfall: $waterfallHint swim/stop | 6. Adventure: Rafting, zip or summit trek",
            "Backroad Ride & Valley Gorge" to
              "3. Near Visit & Food: Local dhaba & $spot4 | 4. New Places: Secret pass in $regionShort | 5. Waterfall: Cascade hike | 6. Adventure: Outdoor sport & camp",
            "Sunrise Ridge & Hidden Trails" to
              "3. Near Visit & Food: Trail snacks & local dinner | 4. New Places: Unexplored overlook | 5. Waterfall: Twin-falls loop | 6. Adventure: Climbing, safari or ridge trek",
            "Explorer Circuit & Sunset Point" to
              "3. Near Visit & Food: Famous cafe & thali | 4. New Places: Remote hamlet & trails | 5. Waterfall: Canyon stream | 6. Adventure: Guided sunset excursion",
          )
        ItineraryPace.RELAXED ->
          listOf(
            "Waterfall Picnic & Cafe Hop" to
              "2. Hotel Check-in: Sleep-in & spa | 3. Near Visit & Food: Long brunch & $foodStyle | 4. New Places: Hidden art cafe | 5. Waterfall: $waterfallHint picnic | 6. Adventure: Sunset boat/walk",
            "Heritage Bazaars & Scenic Rest" to
              "3. Near Visit & Food: Street snacks & tea | 4. New Places: Photogenic old quarters | 5. Waterfall: Riverside promenade | 6. Adventure: Easy twilight trail",
            "Panoramic Drive & Sunset View" to
              "3. Near Visit & Food: $spot3 & regional cuisine | 4. New Places: Artisan studio visit | 5. Waterfall: Lakeside breeze | 6. Adventure: Leisure ridge stroll",
            "Wellness, Craft & Calm Dusk" to
              "3. Near Visit & Food: Slow breakfast & $spot4 | 4. New Places: Peaceful garden corners | 5. Waterfall: Natural spring | 6. Adventure: Golden-hour walk",
          )
        ItineraryPace.BALANCED ->
          listOf(
            "Waterfall & Local Food Trail" to
              "3. Near Visit & Food: $spot3 & $foodStyle | 4. New Places: Heritage bazaar lanes | 5. Waterfall: $waterfallHint | 6. Adventure: Sunset ridge walk",
            "New Places & Adventure Day" to
              "3. Near Visit & Food: Local breakfast & $spot4 | 4. New Places: Offbeat village in $regionShort | 5. Waterfall: Forest stream stop | 6. Adventure: Trail hike & views",
            "Culture, Falls & Sunset Thrill" to
              "3. Near Visit & Food: Landmark tour & regional lunch | 4. New Places: Hidden rooftop cafe | 5. Waterfall: Scenic cascade | 6. Adventure: Safari or jeep circuit",
            "Valley Horizons & Night Market" to
              "3. Near Visit & Food: Iconic street food trail | 4. New Places: Handloom & craft hub | 5. Waterfall: Riverside view | 6. Adventure: Dawn ridge trek",
          )
      }
    }

  var poolIdx = 0
  while (middleSteps.size < targetDays - 1) {
    val (title, body) = extraDayPool[poolIdx % extraDayPool.size]
    middleSteps.add(formatDayItineraryStep(middleSteps.size + 1, title, body))
    poolIdx++
  }

  val finalTitle =
    if (isHinglish) "Check-out, Shopping & ${transportMode.shortLabel} Wapsi"
    else "Check-out, Food & ${transportMode.shortLabel} Return"
  val finalBody =
    if (isHinglish) {
      val returnDest = if (cleanOrigin.isNotBlank()) "$cleanOrigin wapsi" else "ghar wapsi"
      "2. Hotel Check-in: Morning check-out | 3. Near Visit & Food: Last favorite nashta & $foodStyle | 4. New Places: Souvenir market | 1. ${transportMode.shortLabel}: Comfortable $returnDest"
    } else {
      val returnDest = if (cleanOrigin.isNotBlank()) "back to $cleanOrigin" else "home"
      "2. Hotel Check-in: Smooth check-out | 3. Near Visit & Food: Farewell $foodStyle | 4. New Places: Souvenir & local crafts | 1. ${transportMode.shortLabel}: Journey $returnDest"
    }

  val combined = middleSteps.take(targetDays - 1) + formatDayItineraryStep(targetDays, finalTitle, finalBody)
  return renumberItinerarySteps(combined, place.name)
}

internal fun normalizeAiItinerarySteps(
  rawSteps: List<String>,
  place: ExploreDestination,
  days: Int,
  pace: ItineraryPace,
  nearbySpotsOverride: List<NearbyAttraction> = emptyList(),
  originCity: String = "",
  budgetTier: ItineraryBudgetTier = ItineraryBudgetTier.COMFORT,
  transportMode: ItineraryTransportMode = ItineraryTransportMode.TRAIN,
  language: ItineraryLanguage = ItineraryLanguage.ENGLISH,
): List<String> {
  val targetDays = days.coerceIn(MIN_CUSTOM_ITINERARY_DAYS, MAX_CUSTOM_ITINERARY_DAYS)
  val cleaned =
    rawSteps
      .map { it.trim().replace(Regex("\\s+"), " ") }
      .filter { it.length >= 12 }
      .take(targetDays)

  if (cleaned.size == targetDays) {
    return renumberItinerarySteps(cleaned, place.name)
  }

  val fallback =
    buildSmartDayItinerary(
      place = place,
      days = targetDays,
      pace = pace,
      nearbySpotsOverride = nearbySpotsOverride,
      originCity = originCity,
      budgetTier = budgetTier,
      transportMode = transportMode,
      language = language,
    )
  if (cleaned.isEmpty()) return fallback
  val padded = cleaned + fallback.drop(cleaned.size)
  return renumberItinerarySteps(padded.take(targetDays), place.name)
}

object AiItineraryGenerator {
  private val cache = ConcurrentHashMap<String, List<String>>()

  private val responseSchema: Schema =
    Schema.obj(
      properties =
        mapOf(
          "days" to
            Schema.array(
              items =
                Schema.string(
                  description =
                    "One day plan formatted as 'Day N • Short Title: stage1 | stage2 | stage3 | stage4' under 265 chars",
                ),
              description = "Exact list of day-by-day plans from Day 1 to the requested total days",
            ),
        ),
      optionalProperties = emptyList(),
    )

  private fun itineraryConfig(level: ThinkingLevel) =
    generationConfig {
      temperature = 0.4f
      maxOutputTokens = 6144
      responseMimeType = "application/json"
      responseSchema = this@AiItineraryGenerator.responseSchema
      thinkingConfig = thinkingConfig {
        thinkingLevel = level
      }
    }

  private val primaryModel by lazy {
    Firebase.ai.generativeModel(
      modelName = ITINERARY_PRIMARY_MODEL,
      generationConfig = itineraryConfig(ThinkingLevel.LOW),
    )
  }

  private val fallbackModel by lazy {
    Firebase.ai.generativeModel(
      modelName = ITINERARY_FALLBACK_MODEL,
      generationConfig = itineraryConfig(ThinkingLevel.MINIMAL),
    )
  }

  fun cachedPlan(
    placeId: String,
    days: Int,
    pace: ItineraryPace,
    originCity: String = "",
    budgetTier: ItineraryBudgetTier = ItineraryBudgetTier.COMFORT,
    transportMode: ItineraryTransportMode = ItineraryTransportMode.TRAIN,
    language: ItineraryLanguage = ItineraryLanguage.ENGLISH,
  ): List<String>? =
    cache[buildCacheKey(placeId, days, pace, originCity, budgetTier, transportMode, language)]

  private fun buildCacheKey(
    placeId: String,
    days: Int,
    pace: ItineraryPace,
    originCity: String,
    budgetTier: ItineraryBudgetTier,
    transportMode: ItineraryTransportMode,
    language: ItineraryLanguage,
  ): String =
    "${placeId}|$days|${pace.name}|${originCity.trim().lowercase()}|${budgetTier.name}|${transportMode.name}|${language.name}"

  private fun parseDaysFromJson(rawJson: String): List<String> {
    val json = JSONObject(extractJsonObjectPayload(rawJson))
    val arr = json.optJSONArray("days") ?: return emptyList()
    val result = mutableListOf<String>()
    for (i in 0 until arr.length()) {
      val item = arr.optString(i).trim()
      if (item.isNotBlank()) result.add(item)
    }
    return result
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val msg = e.message.orEmpty().lowercase()
      if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
      return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
    }
    return false
  }

  private suspend fun streamModelForItinerary(
    model: GenerativeModel,
    modelLabel: String,
    prompt: String,
    timeoutMs: Long,
  ): List<String> {
    val rawText =
      withTimeout(timeoutMs) {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
          }
        }
        buffer.toString().trim()
      }
    if (rawText.isBlank()) error("Empty response from $modelLabel")
    val parsed = parseDaysFromJson(rawText)
    if (parsed.isEmpty()) error("No itinerary days parsed from $modelLabel")
    return parsed
  }

  suspend fun generateAiItinerary(
    place: ExploreDestination,
    days: Int,
    pace: ItineraryPace,
    forceRefresh: Boolean = false,
    nearbySpotsOverride: List<NearbyAttraction> = emptyList(),
    originCity: String = "",
    budgetTier: ItineraryBudgetTier = ItineraryBudgetTier.COMFORT,
    transportMode: ItineraryTransportMode = ItineraryTransportMode.TRAIN,
    language: ItineraryLanguage = ItineraryLanguage.ENGLISH,
  ): Result<List<String>> {
    val targetDays = days.coerceIn(MIN_CUSTOM_ITINERARY_DAYS, MAX_CUSTOM_ITINERARY_DAYS)
    val cleanOrigin = originCity.trim()
    val cacheKey =
      buildCacheKey(place.id, targetDays, pace, cleanOrigin, budgetTier, transportMode, language)
    if (!forceRefresh) {
      cache[cacheKey]?.let { return Result.success(it) }
    }

    val effectiveNearby = nearbySpotsOverride.ifEmpty { place.nearbyHighlights }
    val nearbyNames = effectiveNearby.joinToString(", ") { "${it.name} (${it.distance})" }
    val originLine =
      if (cleanOrigin.isNotBlank()) "Starting City: $cleanOrigin (arrive by ${transportMode.shortLabel} on Day 1 and return on Day $targetDays)"
      else "Starting City: Flexible (arrive in ${place.name} by ${transportMode.shortLabel} on Day 1)"

    val prompt =
      """
      You are an expert Indian travel planner for TRAOM app.
      Create a practical, realistic, non-repetitive $targetDays-day itinerary for:
      Destination: ${place.name} (${place.region})
      Category: ${place.category}
      Best Season: ${place.bestSeason}
      Transport Mode: ${transportMode.shortLabel}
      $originLine
      Output Language: ${language.shortLabel} (${language.aiDirective})
      Trip Style: ${pace.label} (${pace.aiDirective})
      Budget Preference: ${budgetTier.label} (${budgetTier.stayFoodGuidance})
      Verified & live nearby attractions to weave into the trip: $nearbyNames

      Strict rules:
      1. Return JSON with a "days" array containing EXACTLY $targetDays strings (Day 1 to Day $targetDays).
      2. Structure each day cleanly using numbered stages separated by " | " using these exact tags:
         - "1. ${transportMode.shortLabel}: ..." (on arrival/departure or transit days)
         - "2. Hotel Check-in: ..." (stay check-in/check-out according to budget)
         - "3. Near Visit & Food: ..." (best nearby spots + real local food/dishes)
         - "4. New Places: ..." (hidden gems, local lanes, markets, new experiences)
         - "5. Waterfall: ..." (real local waterfall, stream, lake, or nature cascade near ${place.name})
         - "6. Adventure: ..." (trek, rafting, jeep safari, paragliding, zipline, boating, or ridge walk)
      3. Day 1 MUST start with "1. ${transportMode.shortLabel}: ... | 2. Hotel Check-in: ... | 3. Near Visit & Food: ... | 4. New Places: ...". Days 2..${(targetDays - 1).coerceAtLeast(1)} MUST include stages 3, 4, 5, and 6 (all 6 stages across the trip, or all 6 inside Day 1 if $targetDays == 1).
      4. Format strictly as: "Day N • Short Title: <stage> | <stage> | ...". Keep EVERY single string between 120 and 260 characters total so it stays crisp and concise.
      5. Language rule: ${language.aiDirective} Keep stage tags exact ("1. ${transportMode.shortLabel}:", "2. Hotel Check-in:", "3. Near Visit & Food:", "4. New Places:", "5. Waterfall:", "6. Adventure:"), and write descriptions in ${language.shortLabel}.
      6. NEVER repeat the same attraction on two different days.
      """.trimIndent()

    return withContext(Dispatchers.IO) {
      try {
        val rawDays =
          try {
            streamModelForItinerary(
              model = primaryModel,
              modelLabel = ITINERARY_PRIMARY_MODEL,
              prompt = prompt,
              timeoutMs = ITINERARY_PRIMARY_TIMEOUT_MS,
            )
          } catch (timeoutErr: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(ITINERARY_TAG, "Primary model timed out, failing over: ${timeoutErr.message}")
            streamModelForItinerary(
              model = fallbackModel,
              modelLabel = ITINERARY_FALLBACK_MODEL,
              prompt = prompt,
              timeoutMs = ITINERARY_FALLBACK_TIMEOUT_MS,
            )
          } catch (e: CancellationException) {
            throw e
          } catch (primaryErr: Exception) {
            if (!isTransientAiFailure(primaryErr)) throw primaryErr
            currentCoroutineContext().ensureActive()
            Log.w(ITINERARY_TAG, "Primary model transient failure, failing over: ${primaryErr.message}")
            streamModelForItinerary(
              model = fallbackModel,
              modelLabel = ITINERARY_FALLBACK_MODEL,
              prompt = prompt,
              timeoutMs = ITINERARY_FALLBACK_TIMEOUT_MS,
            )
          }
        val normalized =
          normalizeAiItinerarySteps(
            rawSteps = rawDays,
            place = place,
            days = targetDays,
            pace = pace,
            nearbySpotsOverride = effectiveNearby,
            originCity = cleanOrigin,
            budgetTier = budgetTier,
            transportMode = transportMode,
            language = language,
          )
        cache[cacheKey] = normalized
        Result.success(normalized)
      } catch (e: TimeoutCancellationException) {
        Log.e(ITINERARY_TAG, "AI itinerary generation timed out: ${e.message}", e)
        Result.failure(e)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(ITINERARY_TAG, "AI itinerary generation failed: ${e.message}", e)
        Result.failure(e)
      }
    }
  }
}

