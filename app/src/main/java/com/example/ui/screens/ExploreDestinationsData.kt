package com.example.ui.screens

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class NearbyAttraction(
  val name: String,
  val tag: String,
  val distance: String,
  val description: String,
  val wikiTitle: String,
)

data class TravelModeCost(
  val mode: String,
  val amountInr: Int,
  val note: String,
)

data class StayFoodOptionCost(
  val tier: String,
  val amountInr: Int,
  val unit: String,
)

data class DestinationBudgetGuide(
  val travelOptions: List<TravelModeCost>,
  val hotelOptions: List<StayFoodOptionCost>,
  val foodOptions: List<StayFoodOptionCost>,
  val sightseeingInr: Int,
  val tierLabel: String = "Standard City",
  val sourceLabel: String = "City Price Index",
  val isLiveOnline: Boolean = false,
  val routeDistanceKm: Int = 0,
  val originLabel: String = "",
  val seasonTier: TripSeasonTier = TripSeasonTier.NORMAL,
) {
  fun planTotalInr(
    travelIdx: Int = DEFAULT_TRAVEL_IDX,
    hotelIdx: Int = DEFAULT_HOTEL_IDX,
    foodIdx: Int = DEFAULT_FOOD_IDX,
  ): Int =
    computeCustomPlanTotal(
      days = 3,
      people = 1,
      travelIdx = travelIdx,
      hotelIdx = hotelIdx,
      foodIdx = foodIdx,
    )

  fun computeCustomPlanTotal(
    days: Int,
    people: Int,
    travelIdx: Int = DEFAULT_TRAVEL_IDX,
    hotelIdx: Int = DEFAULT_HOTEL_IDX,
    foodIdx: Int = DEFAULT_FOOD_IDX,
    hotelRateOverrideInr: Int? = null,
    foodRateOverrideInr: Int? = null,
  ): Int {
    val cleanDays = days.coerceIn(1, 30)
    val cleanPeople = people.coerceIn(1, 30)
    val nights = if (cleanDays <= 1) 0 else cleanDays - 1
    val isDormPerBed = hotelIdx == 0 && hotelOptions.size >= 4
    val unitsNeeded = if (isDormPerBed) cleanPeople else ((cleanPeople + 1) / 2).coerceAtLeast(1)
    val chosenTravel = travelOptions.getOrElse(travelIdx) { travelOptions.first() }
    val chosenHotel = hotelOptions.getOrElse(hotelIdx) { hotelOptions.first() }
    val chosenFood = foodOptions.getOrElse(foodIdx) { foodOptions.first() }
    val effectiveHotelRate = (hotelRateOverrideInr ?: chosenHotel.amountInr).coerceAtLeast(0)
    val effectiveFoodRate = (foodRateOverrideInr ?: chosenFood.amountInr).coerceAtLeast(0)
    val travelTotal = chosenTravel.amountInr * cleanPeople
    val stayTotal = effectiveHotelRate * nights * unitsNeeded
    val foodTotal = effectiveFoodRate * cleanDays * cleanPeople
    val sightseeingFactor =
      if (cleanDays == 3) 1.0 else (cleanDays.toDouble() / 3.0).coerceAtLeast(0.5)
    val localTotal =
      if (cleanDays == 3 && cleanPeople == 1) sightseeingInr
      else round50((sightseeingInr * sightseeingFactor * cleanPeople).toInt())
    return travelTotal + stayTotal + foodTotal + localTotal
  }

  fun withSeason(newSeason: TripSeasonTier): DestinationBudgetGuide {
    if (newSeason == seasonTier) return this
    val hotelScale = newSeason.hotelFactor / seasonTier.hotelFactor
    val foodScale = newSeason.foodFactor / seasonTier.foodFactor
    return copy(
      hotelOptions = hotelOptions.map { it.copy(amountInr = round50((it.amountInr * hotelScale).toInt())) },
      foodOptions = foodOptions.map { it.copy(amountInr = round50((it.amountInr * foodScale).toInt())) },
      seasonTier = newSeason,
    )
  }

  companion object {
    const val DEFAULT_TRAVEL_IDX = 2 // Train
    const val DEFAULT_HOTEL_IDX = 1  // Budget Hotel
    const val DEFAULT_FOOD_IDX = 1   // Cafes & Meals
  }
}

data class OnlineHotelFoodQuote(
  val destinationKey: String,
  val tierLabel: String,
  val isLiveOnline: Boolean,
  val sourceLabel: String,
  val hostelPerNightInr: Int,
  val hotelPerNightInr: Int,
  val luxuryPerNightInr: Int,
  val foodBudgetDayInr: Int,
  val foodMidDayInr: Int,
  val foodFineDayInr: Int,
  val bikeRoundTripInr: Int = 2_400,
  val busRoundTripInr: Int = 2_000,
  val trainRoundTripInr: Int = 1_800,
  val flightRoundTripInr: Int = 6_800,
  val sightseeingInr: Int = 1_400,
  val isTransportLiveOnline: Boolean = false,
  val routeDistanceKm: Int = 0,
  val originLabel: String = "",
  val bikeRouteNote: String = "",
  val busRouteNote: String = "",
  val trainRouteNote: String = "",
  val flightRouteNote: String = "",
) {
  val budgetHotelPerNightInr: Int
    get() = round50((hostelPerNightInr * 0.50 + hotelPerNightInr * 0.50).toInt())
      .coerceAtLeast(hostelPerNightInr + 300)
}

data class ExploreDestination(
  val id: String,
  val name: String,
  val region: String,
  val category: String,
  val bestSeason: String,
  val budgetHint: String,
  val highlight: String,
  val coverKey: String,
  val wikiTitle: String,
  val itinerary: List<String> = emptyList(),
  val nearbyPlaces: List<NearbyAttraction> = emptyList(),
) {
  val nearbyHighlights: List<NearbyAttraction>
    get() {
      val primary =
        if (nearbyPlaces.isNotEmpty()) {
          nearbyPlaces
        } else {
          CURATED_NEARBY_BY_ID[id].orEmpty()
        }
      if (primary.size >= MIN_NEARBY_VISIT_SPOTS) return primary
      val seenNames = primary.mapTo(HashSet()) { it.name.lowercase() }
      val selfNameLower = name.lowercase()
      val extras =
        fallbackNearbyFor(this).filter { spot ->
          val norm = spot.name.lowercase()
          norm != selfNameLower && !selfNameLower.contains(norm) && seenNames.add(norm)
        }
      return (primary + extras).take(maxOf(MIN_NEARBY_VISIT_SPOTS, primary.size))
    }

  val visitItinerary: List<String>
    get() =
      if (itinerary.isNotEmpty()) {
        itinerary
      } else {
        val spots = nearbyHighlights
        val spot1 = spots.getOrNull(0)?.name ?: "Main Scenic Viewpoint"
        val spot2 = spots.getOrNull(1)?.name ?: "Heritage Bazaar & Promenade"
        val spot3 = spots.getOrNull(2)?.name ?: "Sunset Overlook Point"
        listOf(
          "Day 1 • Golden Hour Arrival & Local Vibes: Check in smoothly, unwind over regional chai or coffee, and soak in sunset views along $name's lively promenade and street-food lanes.",
          "Day 2 • Signature Sightseeing & Scenic Trails: Begin fresh with morning light at $spot1, break for an authentic local lunch nearby, then catch dramatic views around $spot2.",
          "Day 3 • Hidden Gems, Cafes & Culture: Explore $spot3 before peak crowds, browse artisan markets for keepsakes, and wrap up the evening with a memorable dinner.",
          "Day 4 • Morning Views & Smooth Departure: Enjoy a peaceful sunrise breakfast, one final viewpoint stop, and head back refreshed.",
        )
      }

  fun budgetGuide(
    liveQuote: OnlineHotelFoodQuote? = null,
    season: TripSeasonTier = TripSeasonTier.NORMAL,
  ): DestinationBudgetGuide {
    val reg = region.lowercase()
    val isIsland = "andaman" in reg || "lakshadweep" in reg

    val quote = liveQuote ?: OnlineDestinationPriceCache.cachedOrBaseline(name, this)
    val useExactRouteFare = quote.isTransportLiveOnline || quote.routeDistanceKm > 0

    return DestinationBudgetGuide(
      travelOptions =
        listOf(
          TravelModeCost(
            "Bike",
            if (useExactRouteFare) quote.bikeRoundTripInr else round50(quote.bikeRoundTripInr),
            quote.bikeRouteNote.ifBlank { if (isIsland) "Local scooter + ferry" else "Fuel / bike rental" },
          ),
          TravelModeCost(
            "Bus",
            if (useExactRouteFare) quote.busRoundTripInr else round50(quote.busRoundTripInr),
            quote.busRouteNote.ifBlank { if (isIsland) "AC bus + jetty" else "Volvo / overnight bus" },
          ),
          TravelModeCost(
            "Train",
            if (useExactRouteFare) quote.trainRoundTripInr else round50(quote.trainRoundTripInr),
            quote.trainRouteNote.ifBlank { if (isIsland) "To port + ferry" else "IRCTC 3AC / SL return" },
          ),
          TravelModeCost(
            "Flight",
            round50(quote.flightRoundTripInr),
            quote.flightRouteNote.ifBlank { "Nearest airport return" },
          ),
        ),
      hotelOptions =
        listOf(
          StayFoodOptionCost("Hostel / Dorm", round50((quote.hostelPerNightInr * season.hotelFactor).toInt()), "/bed"),
          StayFoodOptionCost("Budget Hotel", round50((quote.budgetHotelPerNightInr * season.hotelFactor).toInt()), "/night"),
          StayFoodOptionCost("3★ Comfort", round50((quote.hotelPerNightInr * season.hotelFactor).toInt()), "/night"),
          StayFoodOptionCost("Luxury Resort", round50((quote.luxuryPerNightInr * season.hotelFactor).toInt()), "/night"),
        ),
      foodOptions =
        listOf(
          StayFoodOptionCost("Dhaba & Street", round50((quote.foodBudgetDayInr * season.foodFactor).toInt()), "/day"),
          StayFoodOptionCost("Cafes & Meals", round50((quote.foodMidDayInr * season.foodFactor).toInt()), "/day"),
          StayFoodOptionCost("Fine Dining", round50((quote.foodFineDayInr * season.foodFactor).toInt()), "/day"),
        ),
      sightseeingInr = round50(quote.sightseeingInr),
      tierLabel = quote.tierLabel,
      sourceLabel = quote.sourceLabel,
      isLiveOnline = quote.isLiveOnline,
      routeDistanceKm = quote.routeDistanceKm,
      originLabel = quote.originLabel,
      seasonTier = season,
    )
  }
}

private fun round50(value: Int): Int = ((value + 25) / 50) * 50

object OnlineDestinationPriceCache {
  private val liveQuoteCache = ConcurrentHashMap<String, OnlineHotelFoodQuote>()
  private val inFlightKeys = ConcurrentHashMap.newKeySet<String>()
  private val _quotesFlow = MutableStateFlow<Map<String, OnlineHotelFoodQuote>>(emptyMap())
  val quotesFlow: StateFlow<Map<String, OnlineHotelFoodQuote>> = _quotesFlow.asStateFlow()
  private val fetchSemaphore = Semaphore(2)

  fun quoteFlowFor(cacheKey: String): Flow<OnlineHotelFoodQuote?> =
    quotesFlow.map { it[cacheKey] }.distinctUntilChanged()

  private val budgetHubKeywords =
    listOf(
      "haridwar", "rishikesh", "varanasi", "vrindavan", "mathura", "pushkar", "ayodhya",
      "prayagraj", "bodh gaya", "tirupati", "ujjain", "amritsar", "hampi", "orchha",
      "sanchi", "kasol", "mcleod", "gokarna", "araku", "puri", "madurai", "kolad",
      "dandeli", "matheran", "velas", "gandikota", "sambhar", "agra", "kanyakumari",
    )

  private val highDemandKeywords =
    listOf(
      "goa", "udaipur", "mumbai", "delhi", "hyderabad", "alleppey", "alappuzha", "srinagar",
      "pahalgam", "sonamarg", "varkala", "pondicherry", "ziro", "gangtok", "kaziranga",
      "kutch", "bangalore", "bengaluru", "kochi", "mahabaleshwar", "lonavala", "ranthambore",
    )

  private val premiumIslandRemoteKeywords =
    listOf(
      "havelock", "neil", "andaman", "agatti", "lakshadweep", "gulmarg", "leh", "ladakh",
      "zanskar", "pangong", "tso moriri", "spiti", "tawang", "menchukha", "mechuka", "kabini",
    )

  private val internationalKeywords =
    listOf(
      "bali", "thailand", "vietnam", "sri lanka", "bhutan", "nepal", "georgia", "azerbaijan",
      "kazakhstan", "oman", "turkey", "japan", "korea", "malaysia", "switzerland", "morocco",
      "egypt", "dubai", "uae", "singapore", "maldives", "europe", "paris", "london", "italy",
    )

  private val destinationIdAliases: Map<String, String> =
    mapOf(
      "ladhak" to "leh",
      "ladakh" to "leh",
      "leh" to "leh",
      "delhi" to "delhi",
      "new delhi" to "delhi",
      "banaras" to "varanasi",
      "kashi" to "varanasi",
      "kashi vishwanath" to "varanasi",
      "goa" to "northgoa",
      "north goa" to "northgoa",
      "south goa" to "southgoa",
      "mathura" to "mathura",
      "vrindavan" to "mathura",
      "barsana" to "mathura",
      "govardhan" to "mathura",
      "ayodhya" to "ayodhya",
      "ram mandir" to "ayodhya",
      "somnath" to "somnath",
      "dwarka" to "somnath",
      "kedarnath" to "kedarnath",
      "kedar" to "kedarnath",
      "badrinath" to "badrinath",
      "badri" to "badrinath",
      "gangotri" to "gangotri",
      "yamunotri" to "gangotri",
      "char dham" to "kedarnath",
      "vaishno devi" to "vaishnodevi",
      "mata vaishno devi" to "vaishnodevi",
      "katra" to "vaishnodevi",
      "amarnath" to "amarnath",
      "golden temple" to "amritsar",
      "harmandir sahib" to "amritsar",
      "amritsar" to "amritsar",
      "khatu" to "khatushyam",
      "khatu shyam" to "khatushyam",
      "khatushyam" to "khatushyam",
      "salasar" to "khatushyam",
      "kainchi dham" to "kainchidham",
      "neem karoli" to "kainchidham",
      "tirupati" to "tirupati",
      "tirumala" to "tirupati",
      "balaji" to "tirupati",
      "shirdi" to "shirdi",
      "sai baba" to "shirdi",
      "trimbakeshwar" to "nashik",
      "nashik" to "nashik",
      "omkareshwar" to "omkareshwar",
      "prayagraj" to "prayagraj",
      "allahabad" to "prayagraj",
      "sangam" to "prayagraj",
      "chitrakoot" to "chitrakoot",
      "deoghar" to "deoghar",
      "baidyanath" to "deoghar",
      "baba dham" to "deoghar",
      "kamakhya" to "kamakhya",
      "ajmer" to "ajmer",
      "ajmer sharif" to "ajmer",
      "mehandipur" to "mehandipur",
      "mehandipur balaji" to "mehandipur",
      "jwala ji" to "jwalaji",
      "naina devi" to "jwalaji",
      "chintpurni" to "jwalaji",
      "srisailam" to "srisailam",
      "mallikarjuna" to "srisailam",
      "bhimashankar" to "bhimashankar",
      "vindhyachal" to "vindhyachal",
      "guruvayur" to "guruvayur",
      "sabarimala" to "sabarimala",
      "dakshineswar" to "dakshineswar",
      "kalighat" to "dakshineswar",
      "jagannath" to "puri",
      "jagannath puri" to "puri",
      "rameshwaram" to "dhanushkodi",
      "rameswaram" to "dhanushkodi",
      "meenakshi" to "madurai",
      "mahakal" to "ujjain",
      "mahakaleshwar" to "ujjain",
      "tungnath" to "chopta",
      "mumbai" to "mumbai",
      "bombay" to "mumbai",
      "bangalore" to "bengaluru",
      "bengaluru" to "bengaluru",
      "nandi hills" to "bengaluru",
      "kolkata" to "kolkata",
      "calcutta" to "kolkata",
      "chandigarh" to "chandigarh",
      "lucknow" to "lucknow",
      "indore" to "indore",
      "ahmedabad" to "ahmedabad",
      "pune" to "pune",
      "dehradun" to "dehradun",
      "lansdowne" to "lansdowne",
      "ranikhet" to "ranikhet",
      "almora" to "ranikhet",
      "chakrata" to "chakrata",
      "kullu" to "kullu",
      "prashar" to "prasharlake",
      "panchgani" to "panchgani",
      "saputara" to "saputara",
      "yercaud" to "yercaud",
      "digha" to "digha",
      "mandarmani" to "digha",
      "vizag" to "visakhapatnam",
      "visakhapatnam" to "visakhapatnam",
      "kanha" to "kanha",
      "bandhavgarh" to "kanha",
      "periyar" to "periyar",
      "thekkady" to "periyar",
      "mysore" to "mysore",
      "mysuru" to "mysore",
      "coorg" to "coorg",
      "kodagu" to "coorg",
      "kutch" to "kutch",
    )

  fun findDestinationMatch(query: String): ExploreDestination? {
    val q = query.trim().lowercase()
    if (q.isBlank()) return null
    val exactName = EXPLORE_DESTINATIONS.firstOrNull { it.name.equals(q, ignoreCase = true) }
    if (exactName != null) return exactName
    destinationIdAliases.entries
      .firstOrNull { (alias, _) -> q == alias || Regex("\\b${Regex.escape(alias)}\\b").containsMatchIn(q) }
      ?.let { (_, targetId) ->
        EXPLORE_DESTINATIONS.firstOrNull { it.id == targetId }?.let { return it }
      }
    return EXPLORE_DESTINATIONS.firstOrNull {
      it.id.equals(q, ignoreCase = true) ||
        it.name.lowercase().contains(q) ||
        q.contains(it.name.lowercase().substringBefore(" "))
    } ?: EXPLORE_DESTINATIONS.firstOrNull { it.region.lowercase().contains(q) }
  }

  fun baselineQuoteFor(destinationQuery: String, matchedPlace: ExploreDestination? = null): OnlineHotelFoodQuote {
    val place = matchedPlace ?: findDestinationMatch(destinationQuery)
    val q = "${place?.name.orEmpty()} ${place?.region.orEmpty()} $destinationQuery".lowercase()
    val hintBase = place?.budgetHint?.filter { it.isDigit() }?.toIntOrNull() ?: 9_000
    val isInternational =
      place?.category.equals("International", ignoreCase = true) ||
        internationalKeywords.any { q.contains(it) }

    val isIsland = "andaman" in q || "lakshadweep" in q
    val isHighAltitude = "ladakh" in q || "leh" in q || "spiti" in q || "zanskar" in q || "arunachal" in q || "tawang" in q || "pangong" in q
    val baseBike =
      when {
        isIsland -> round50((hintBase * 0.16).toInt().coerceIn(1_400, 3_200))
        isHighAltitude -> round50((hintBase * 0.36).toInt().coerceIn(4_500, 9_000))
        else -> round50((hintBase * 0.25).toInt().coerceIn(1_500, 4_200))
      }
    val baseBus =
      when {
        isIsland -> round50((hintBase * 0.14).toInt().coerceIn(1_100, 2_800))
        isInternational -> round50((hintBase * 0.10).toInt().coerceIn(2_500, 6_000))
        else -> round50((hintBase * 0.22).toInt().coerceIn(1_100, 4_200))
      }
    val baseTrain =
      when {
        isIsland -> round50((hintBase * 0.22).toInt().coerceIn(2_200, 5_000))
        isInternational -> round50((hintBase * 0.14).toInt().coerceIn(3_000, 8_000))
        else -> round50((hintBase * 0.20).toInt().coerceIn(900, 3_900))
      }
    val baseFlight =
      when {
        isInternational -> round50((hintBase * 0.46).toInt().coerceIn(14_000, 75_000))
        isIsland -> round50((hintBase * 0.56).toInt().coerceIn(10_500, 17_500))
        isHighAltitude -> round50((hintBase * 0.52).toInt().coerceIn(7_500, 14_000))
        else -> round50((hintBase * 0.58).toInt().coerceIn(5_000, 9_800))
      }
    val baseSightseeing = round50((hintBase * 0.16).toInt().coerceIn(900, 4_200))

    if (isInternational) {
      val factor = (hintBase / 48_000.0).coerceIn(0.65, 2.1)
      return OnlineHotelFoodQuote(
        destinationKey = q.trim(),
        tierLabel = "International",
        isLiveOnline = false,
        sourceLabel = "Global City Index",
        hostelPerNightInr = round50((1_650 * factor).toInt().coerceIn(1_100, 3_600)),
        hotelPerNightInr = round50((5_400 * factor).toInt().coerceIn(3_200, 12_500)),
        luxuryPerNightInr = round50((13_500 * factor).toInt().coerceIn(8_500, 28_000)),
        foodBudgetDayInr = round50((1_150 * factor).toInt().coerceIn(800, 2_200)),
        foodMidDayInr = round50((2_100 * factor).toInt().coerceIn(1_450, 4_200)),
        foodFineDayInr = round50((4_400 * factor).toInt().coerceIn(3_000, 8_500)),
        bikeRoundTripInr = baseBike,
        busRoundTripInr = baseBus,
        trainRoundTripInr = baseTrain,
        flightRoundTripInr = baseFlight,
        sightseeingInr = baseSightseeing,
      )
    }

    val isPremiumRemote = premiumIslandRemoteKeywords.any { q.contains(it) } || hintBase >= 17_000
    val isHighDemand = highDemandKeywords.any { q.contains(it) } || hintBase in 10_500..16_999
    val isBudgetHub = budgetHubKeywords.any { q.contains(it) } || hintBase <= 7_200

    return when {
      isPremiumRemote -> {
        val factor = (hintBase / 19_000.0).coerceIn(0.92, 1.45)
        OnlineHotelFoodQuote(
          destinationKey = q.trim(),
          tierLabel = "High / Island & Mountain",
          isLiveOnline = false,
          sourceLabel = "City Price Index",
          hostelPerNightInr = round50((1_200 * factor).toInt().coerceIn(1_050, 1_850)),
          hotelPerNightInr = round50((3_700 * factor).toInt().coerceIn(3_200, 5_600)),
          luxuryPerNightInr = round50((9_200 * factor).toInt().coerceIn(7_800, 14_000)),
          foodBudgetDayInr = round50((700 * factor).toInt().coerceIn(600, 950)),
          foodMidDayInr = round50((1_350 * factor).toInt().coerceIn(1_150, 1_850)),
          foodFineDayInr = round50((2_700 * factor).toInt().coerceIn(2_300, 3_600)),
          bikeRoundTripInr = baseBike,
          busRoundTripInr = baseBus,
          trainRoundTripInr = baseTrain,
          flightRoundTripInr = baseFlight,
          sightseeingInr = baseSightseeing,
        )
      }
      isHighDemand -> {
        val factor = (hintBase / 11_000.0).coerceIn(0.90, 1.30)
        OnlineHotelFoodQuote(
          destinationKey = q.trim(),
          tierLabel = "High Demand City",
          isLiveOnline = false,
          sourceLabel = "City Price Index",
          hostelPerNightInr = round50((950 * factor).toInt().coerceIn(850, 1_400)),
          hotelPerNightInr = round50((2_950 * factor).toInt().coerceIn(2_500, 4_200)),
          luxuryPerNightInr = round50((7_400 * factor).toInt().coerceIn(6_200, 11_000)),
          foodBudgetDayInr = round50((550 * factor).toInt().coerceIn(500, 750)),
          foodMidDayInr = round50((1_100 * factor).toInt().coerceIn(950, 1_450)),
          foodFineDayInr = round50((2_250 * factor).toInt().coerceIn(1_900, 3_000)),
          bikeRoundTripInr = baseBike,
          busRoundTripInr = baseBus,
          trainRoundTripInr = baseTrain,
          flightRoundTripInr = baseFlight,
          sightseeingInr = baseSightseeing,
        )
      }
      isBudgetHub -> {
        val factor = (hintBase / 6_200.0).coerceIn(0.82, 1.12)
        OnlineHotelFoodQuote(
          destinationKey = q.trim(),
          tierLabel = "Budget-Friendly",
          isLiveOnline = false,
          sourceLabel = "City Price Index",
          hostelPerNightInr = round50((450 * factor).toInt().coerceIn(350, 650)),
          hotelPerNightInr = round50((1_400 * factor).toInt().coerceIn(1_100, 1_850)),
          luxuryPerNightInr = round50((3_400 * factor).toInt().coerceIn(2_800, 4_600)),
          foodBudgetDayInr = round50((300 * factor).toInt().coerceIn(250, 400)),
          foodMidDayInr = round50((600 * factor).toInt().coerceIn(500, 800)),
          foodFineDayInr = round50((1_250 * factor).toInt().coerceIn(1_050, 1_650)),
          bikeRoundTripInr = baseBike,
          busRoundTripInr = baseBus,
          trainRoundTripInr = baseTrain,
          flightRoundTripInr = baseFlight,
          sightseeingInr = baseSightseeing,
        )
      }
      else -> {
        val factor = (hintBase / 8_500.0).coerceIn(0.88, 1.18)
        OnlineHotelFoodQuote(
          destinationKey = q.trim(),
          tierLabel = "Mid-Range City",
          isLiveOnline = false,
          sourceLabel = "City Price Index",
          hostelPerNightInr = round50((700 * factor).toInt().coerceIn(600, 950)),
          hotelPerNightInr = round50((2_150 * factor).toInt().coerceIn(1_800, 2_750)),
          luxuryPerNightInr = round50((5_200 * factor).toInt().coerceIn(4_200, 6_800)),
          foodBudgetDayInr = round50((450 * factor).toInt().coerceIn(400, 550)),
          foodMidDayInr = round50((850 * factor).toInt().coerceIn(750, 1_050)),
          foodFineDayInr = round50((1_700 * factor).toInt().coerceIn(1_450, 2_150)),
          bikeRoundTripInr = baseBike,
          busRoundTripInr = baseBus,
          trainRoundTripInr = baseTrain,
          flightRoundTripInr = baseFlight,
          sightseeingInr = baseSightseeing,
        )
      }
    }
  }

  fun cachedOrBaseline(destinationQuery: String, matchedPlace: ExploreDestination? = null): OnlineHotelFoodQuote {
    val key = normalizeKey(destinationQuery, matchedPlace)
    return liveQuoteCache[key] ?: baselineQuoteFor(destinationQuery, matchedPlace)
  }

  private fun normalizeKey(destinationQuery: String, matchedPlace: ExploreDestination?): String =
    (matchedPlace?.id ?: destinationQuery.trim().lowercase().replace(Regex("\\s+"), "_"))

  private fun openVoyageGet(urlStr: String): String? =
    runCatching {
      val conn =
        (URL(urlStr).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 5000
          readTimeout = 5000
          instanceFollowRedirects = true
          setRequestProperty("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
          setRequestProperty("Accept", "application/json")
        }
      try {
        if (conn.responseCode in 200..299) {
          conn.inputStream.bufferedReader().use { it.readText() }
        } else {
          null
        }
      } finally {
        conn.disconnect()
      }
    }.getOrNull()

  private fun resolveVoyageTitle(destinationQuery: String, wikiTitle: String, matchedPlace: ExploreDestination?): String? {
    val rawCandidate =
      when {
        wikiTitle.isNotBlank() ->
          wikiTitle
            .replace("_", " ")
            .substringBefore(",")
            .substringBefore("(")
            .trim()
        else ->
          (matchedPlace?.name ?: destinationQuery)
            .substringBefore("&")
            .substringBefore(" Beaches")
            .substringBefore(" City")
            .substringBefore(" Pink City")
            .trim()
      }
    if (rawCandidate.isBlank()) return null
    val encodedSearch = URLEncoder.encode(rawCandidate, "UTF-8")
    val searchBody =
      openVoyageGet(
        "https://en.wikivoyage.org/w/api.php?action=opensearch&search=$encodedSearch&limit=2&namespace=0&format=json"
      ) ?: return rawCandidate
    return runCatching {
      val arr = org.json.JSONArray(searchBody)
      val titles = arr.optJSONArray(1)
      titles?.optString(0)?.takeIf { it.isNotBlank() } ?: rawCandidate
    }.getOrDefault(rawCandidate)
  }

  private fun extractInrNumbers(wikitext: String, minVal: Int, maxVal: Int): List<Int> {
    val regex = Regex("(?:₹|Rs\\.?|INR)\\s*([0-9][0-9,]{1,6})(?:\\s*[-–]\\s*([0-9][0-9,]{1,6}))?")
    val found = mutableListOf<Int>()
    regex.findAll(wikitext).forEach { match ->
      val first = match.groupValues[1].replace(",", "").toIntOrNull()
      if (first != null && first in minVal..maxVal) found.add(first)
      val second = match.groupValues.getOrNull(2)?.replace(",", "")?.toIntOrNull()
      if (second != null && second in minVal..maxVal) found.add(second)
    }
    return found.sorted()
  }

  private fun fetchSectionWikitext(pageTitle: String, sectionIndex: String): String {
    val encodedPage = URLEncoder.encode(pageTitle, "UTF-8")
    val encodedIdx = URLEncoder.encode(sectionIndex, "UTF-8")
    val body =
      openVoyageGet(
        "https://en.wikivoyage.org/w/api.php?action=parse&page=$encodedPage&section=$encodedIdx&prop=wikitext&format=json&redirects=1"
      ) ?: return ""
    return runCatching {
      JSONObject(body).optJSONObject("parse")?.optJSONObject("wikitext")?.optString("*").orEmpty()
    }.getOrDefault("")
  }

  private fun extractKeywordPrices(
    text: String,
    keywords: List<String>,
    minVal: Int,
    maxVal: Int,
  ): List<Int> {
    val lines = text.split('\n', '.')
    val matchingText =
      lines.filter { line ->
        val low = line.lowercase()
        keywords.any { k -> low.contains(k) }
      }.joinToString("\n")
    return extractInrNumbers(matchingText, minVal, maxVal)
  }

  suspend fun fetchDestinationRates(
    destinationQuery: String,
    wikiTitle: String = "",
    matchedPlace: ExploreDestination? = findDestinationMatch(destinationQuery),
    forceRefresh: Boolean = false,
  ): OnlineHotelFoodQuote {
    val cacheKey = normalizeKey(destinationQuery, matchedPlace)
    if (!forceRefresh) {
      liveQuoteCache[cacheKey]?.let { return it }
      if (!inFlightKeys.add(cacheKey)) {
        return cachedOrBaseline(destinationQuery, matchedPlace)
      }
    }
    val base = baselineQuoteFor(destinationQuery, matchedPlace)

    val fetched =
      try {
        withContext(Dispatchers.IO) {
          fetchSemaphore.withPermit {
          runCatching {
            val pageTitle = resolveVoyageTitle(destinationQuery, wikiTitle, matchedPlace) ?: return@runCatching base
            val encodedPage = URLEncoder.encode(pageTitle, "UTF-8")
            val secBody =
              openVoyageGet(
                "https://en.wikivoyage.org/w/api.php?action=parse&page=$encodedPage&prop=sections&format=json&redirects=1"
              ) ?: return@runCatching base

            val sections =
              JSONObject(secBody).optJSONObject("parse")?.optJSONArray("sections") ?: return@runCatching base
            var eatIdx: String? = null
            var sleepIdx: String? = null
            var getInIdx: String? = null
            var getAroundIdx: String? = null
            var byPlaneIdx: String? = null
            var byTrainIdx: String? = null
            var byBusIdx: String? = null
            for (i in 0 until sections.length()) {
              val sec = sections.optJSONObject(i) ?: continue
              val heading = sec.optString("line").trim().lowercase()
              val idx = sec.optString("index").trim()
              if (idx.isBlank()) continue
              if (eatIdx == null && heading == "eat") eatIdx = idx
              if (sleepIdx == null && heading == "sleep") sleepIdx = idx
              if (getInIdx == null && heading == "get in") getInIdx = idx
              if (getAroundIdx == null && heading == "get around") getAroundIdx = idx
              if (byPlaneIdx == null && (heading == "by plane" || heading == "by air")) byPlaneIdx = idx
              if (byTrainIdx == null && heading == "by train") byTrainIdx = idx
              if (byBusIdx == null && heading == "by bus") byBusIdx = idx
            }

            val fetchedSections =
              coroutineScope {
                val eatDef = async { if (eatIdx != null) fetchSectionWikitext(pageTitle, eatIdx) else "" }
                val sleepDef = async { if (sleepIdx != null) fetchSectionWikitext(pageTitle, sleepIdx) else "" }
                val getInDef = async { if (getInIdx != null) fetchSectionWikitext(pageTitle, getInIdx) else "" }
                val getAroundDef = async { if (getAroundIdx != null) fetchSectionWikitext(pageTitle, getAroundIdx) else "" }
                val planeDef = async { if (getInIdx == null && byPlaneIdx != null) fetchSectionWikitext(pageTitle, byPlaneIdx) else "" }
                val trainDef = async { if (getInIdx == null && byTrainIdx != null) fetchSectionWikitext(pageTitle, byTrainIdx) else "" }
                val busDef = async { if (getInIdx == null && byBusIdx != null) fetchSectionWikitext(pageTitle, byBusIdx) else "" }
                listOf(
                  eatDef.await(),
                  sleepDef.await(),
                  getInDef.await(),
                  getAroundDef.await(),
                  planeDef.await(),
                  trainDef.await(),
                  busDef.await(),
                )
              }

            val eatText = fetchedSections[0]
            val sleepText = fetchedSections[1]
            val getInCombined = listOf(fetchedSections[2], fetchedSections[4], fetchedSections[5], fetchedSections[6]).joinToString("\n")
            val getAroundText = fetchedSections[3]

            val sleepPrices = extractInrNumbers(sleepText, minVal = 350, maxVal = 32_000)
            val eatPrices = extractInrNumbers(eatText, minVal = 60, maxVal = 3_500)

            val flightCandidates =
              extractKeywordPrices(
                getInCombined,
                keywords = listOf("plane", "flight", "airfare", "airport", "indigo", "air india", "spicejet"),
                minVal = 1_800,
                maxVal = 24_000,
              )
            val trainCandidates =
              extractKeywordPrices(
                getInCombined,
                keywords = listOf("train", "railway", "shatabdi", "rajdhani", "express", "sleeper", "vande bharat", "3ac"),
                minVal = 180,
                maxVal = 5_500,
              )
            val busCandidates =
              extractKeywordPrices(
                getInCombined,
                keywords = listOf("bus", "volvo", "hrtc", "ksrtc", "rsrtc", "msrtc", "sleeper coach", "isbt"),
                minVal = 180,
                maxVal = 4_800,
              )
            val bikeCandidates =
              extractKeywordPrices(
                "$getInCombined\n$getAroundText",
                keywords = listOf("scooter", "motorcycle", "bike", "activa", "enfield", "two-wheeler", "rental"),
                minVal = 250,
                maxVal = 4_500,
              )

            val hasSleepOrEat = sleepPrices.isNotEmpty() || eatPrices.isNotEmpty()
            val hasTransport =
              flightCandidates.isNotEmpty() || trainCandidates.isNotEmpty() || busCandidates.isNotEmpty() || bikeCandidates.isNotEmpty()

            if (!hasSleepOrEat && !hasTransport) {
              return@runCatching base
            }

            val hostelLive =
              if (sleepPrices.isNotEmpty()) {
                val q20 = sleepPrices[(sleepPrices.size * 0.20).toInt().coerceIn(0, sleepPrices.lastIndex)]
                q20.coerceIn((base.hostelPerNightInr * 0.65).toInt(), (base.hostelPerNightInr * 1.75).toInt())
              } else {
                base.hostelPerNightInr
              }
            val hotelLive =
              if (sleepPrices.isNotEmpty()) {
                val median = sleepPrices[(sleepPrices.size * 0.50).toInt().coerceIn(0, sleepPrices.lastIndex)]
                median.coerceIn(hostelLive + 500, (base.hotelPerNightInr * 1.85).toInt())
              } else {
                base.hotelPerNightInr
              }
            val luxuryLive =
              if (sleepPrices.size >= 3) {
                val q82 = sleepPrices[(sleepPrices.size * 0.82).toInt().coerceIn(0, sleepPrices.lastIndex)]
                q82.coerceIn(hotelLive + 1_200, (base.luxuryPerNightInr * 1.9).toInt())
              } else {
                (hotelLive * 2.45).toInt().coerceAtLeast(base.luxuryPerNightInr)
              }

            val foodBudgetLive =
              if (eatPrices.isNotEmpty()) {
                val mealLow = eatPrices[(eatPrices.size * 0.25).toInt().coerceIn(0, eatPrices.lastIndex)]
                (mealLow * 2.5).toInt().coerceIn((base.foodBudgetDayInr * 0.70).toInt(), (base.foodBudgetDayInr * 1.65).toInt())
              } else {
                base.foodBudgetDayInr
              }
            val foodMidLive =
              if (eatPrices.isNotEmpty()) {
                val mealMid = eatPrices[(eatPrices.size * 0.55).toInt().coerceIn(0, eatPrices.lastIndex)]
                (mealMid * 2.6).toInt().coerceIn(foodBudgetLive + 200, (base.foodMidDayInr * 1.70).toInt())
              } else {
                base.foodMidDayInr
              }
            val foodFineLive =
              if (eatPrices.size >= 3) {
                val mealHigh = eatPrices[(eatPrices.size * 0.85).toInt().coerceIn(0, eatPrices.lastIndex)]
                (mealHigh * 2.6).toInt().coerceIn(foodMidLive + 500, (base.foodFineDayInr * 1.80).toInt())
              } else {
                (foodMidLive * 2).coerceAtLeast(base.foodFineDayInr)
              }

            val flightLive =
              if (flightCandidates.isNotEmpty()) {
                val med = flightCandidates[flightCandidates.size / 2]
                val roundTrip = if (med < 6_500) med * 2 else med
                roundTrip.coerceIn((base.flightRoundTripInr * 0.70).toInt(), (base.flightRoundTripInr * 1.75).toInt())
              } else {
                base.flightRoundTripInr
              }
            val trainLive =
              if (trainCandidates.isNotEmpty()) {
                val med = trainCandidates[trainCandidates.size / 2]
                val roundTrip = if (med < 2_200) med * 2 else med
                roundTrip.coerceIn((base.trainRoundTripInr * 0.65).toInt(), (base.trainRoundTripInr * 1.85).toInt())
              } else {
                base.trainRoundTripInr
              }
            val busLive =
              if (busCandidates.isNotEmpty()) {
                val med = busCandidates[busCandidates.size / 2]
                val roundTrip = if (med < 2_200) med * 2 else med
                roundTrip.coerceIn((base.busRoundTripInr * 0.65).toInt(), (base.busRoundTripInr * 1.85).toInt())
              } else {
                base.busRoundTripInr
              }
            val bikeLive =
              if (bikeCandidates.isNotEmpty()) {
                val med = bikeCandidates[bikeCandidates.size / 2]
                val tripEstimate = if (med <= 1_600) (med * 3) + 600 else med
                tripEstimate.coerceIn((base.bikeRoundTripInr * 0.65).toInt(), (base.bikeRoundTripInr * 1.80).toInt())
              } else {
                base.bikeRoundTripInr
              }

            val dynamicTier =
              when {
                hotelLive >= 3_400 || foodMidLive >= 1_250 -> "High / Premium Online"
                hotelLive <= 1_650 && foodMidLive <= 700 -> "Budget-Friendly Online"
                else -> "Mid-Range Online"
              }

            OnlineHotelFoodQuote(
              destinationKey = cacheKey,
              tierLabel = dynamicTier,
              isLiveOnline = true,
              sourceLabel = "Live Online ($pageTitle)",
              hostelPerNightInr = round50(hostelLive),
              hotelPerNightInr = round50(hotelLive),
              luxuryPerNightInr = round50(luxuryLive),
              foodBudgetDayInr = round50(foodBudgetLive),
              foodMidDayInr = round50(foodMidLive),
              foodFineDayInr = round50(foodFineLive),
              bikeRoundTripInr = round50(bikeLive),
              busRoundTripInr = round50(busLive),
              trainRoundTripInr = round50(trainLive),
              flightRoundTripInr = round50(flightLive),
              sightseeingInr = base.sightseeingInr,
              isTransportLiveOnline = hasTransport,
            )
          }.getOrDefault(base)
        }
      }
      } finally {
        inFlightKeys.remove(cacheKey)
      }

    val previous = liveQuoteCache.put(cacheKey, fetched)
    if (fetched.isLiveOnline && previous != fetched) {
      _quotesFlow.update { current -> current + (cacheKey to fetched) }
    }
    return fetched
  }
}

object DestinationPhotoCache {
  const val WIKI_USER_AGENT = "TRAOMTravelAndroid/1.1 (https://traom.in; support@traom.in)"
  private val urlCache = ConcurrentHashMap<String, String>()
  private val galleryCache = ConcurrentHashMap<String, List<String>>()
  private val livePoolCache = ConcurrentHashMap<String, List<String>>()

  private fun openWikiGet(urlStr: String): String? =
    runCatching {
      val conn =
        (URL(urlStr).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 6000
          readTimeout = 6000
          instanceFollowRedirects = true
          setRequestProperty("User-Agent", WIKI_USER_AGENT)
          setRequestProperty("Accept", "application/json")
        }
      if (conn.responseCode in 200..299) {
        conn.inputStream.bufferedReader().use { it.readText() }
      } else {
        null
      }
    }.getOrNull()

  internal fun isCleanPhotoUrl(src: String, titleHint: String = ""): Boolean {
    if (!src.startsWith("https://")) return false
    val decodedSrc = runCatching { java.net.URLDecoder.decode(src, "UTF-8") }.getOrDefault(src)
    val lower = decodedSrc.lowercase()
    val hintLower = titleHint.lowercase()
    val combined = "$lower $hintLower"

    // Real travel photos on Wikimedia are raster photographs (JPG/JPEG/WEBP), never SVG vectors or .svg.png renders
    if (
      lower.contains(".svg") ||
      lower.endsWith(".ogg") ||
      lower.endsWith(".ogv") ||
      lower.endsWith(".webm") ||
      lower.endsWith(".pdf") ||
      lower.endsWith(".gif") ||
      lower.endsWith(".tif") ||
      lower.endsWith(".tiff")
    ) {
      return false
    }

    val alwaysBlockedTokens =
      listOf(
        "flag_of",
        "flag of",
        "locator",
        "location_map",
        "location map",
        "location_of",
        "location of",
        "india_map",
        "map_of",
        "map of",
        "_map",
        "-map",
        "map_",
        "map.",
        " maps",
        "district_map",
        "district map",
        "relief_location",
        "relief_map",
        "topographic",
        "tehsil",
        "taluk",
        "subdivision",
        "constituency",
        "administrative",
        "political_map",
        "outline_of",
        "blank_map",
        "route_map",
        "railway_map",
        "road_map",
        "metro_map",
        "schematic",
        "floor_plan",
        "plan_of",
        "site_plan",
        "commons-logo",
        "ambox",
        "oojs_ui",
        "emblem",
        "seal_of",
        "coat_of_arms",
        "insignia",
        "logo",
        "signature",
        "diagram",
        "chart",
        "graph",
        "climate",
        "weather",
        "census",
        "stamp",
        "postage",
        "wikibooks",
        "wikivoyage",
        "wikinews",
        "wikimedia-button",
        "poweredby",
        "red_pog",
        "blue_pog",
        "green_pog",
        "pin_",
        "compass",
        "north_arrow",
      )
    if (alwaysBlockedTokens.any { combined.contains(it) }) return false

    // Non-JPEG PNG/WebP files with "<Place>_in_<State>" or "(India)" are almost always Wikipedia locator/district maps
    if (!isLikelyJpegPhoto(lower)) {
      val nonJpegMapTokens =
        listOf(
          "district_in_",
          "district in ",
          "_in_india",
          " in india",
          "_in_uttarakhand",
          "_in_uttar_pradesh",
          "_in_himachal",
          "_in_kerala",
          "_in_karnataka",
          "_in_rajasthan",
          "_in_maharashtra",
          "_in_gujarat",
          "_in_madhya_pradesh",
          "_in_tamil_nadu",
          "_in_andhra",
          "_in_telangana",
          "_in_west_bengal",
          "_in_assam",
          "_in_bihar",
          "_in_jharkhand",
          "_in_odisha",
          "_in_punjab",
          "_in_haryana",
          "_in_jammu",
          "_in_kashmir",
          "_in_ladakh",
          "_in_goa",
          "_in_sikkim",
          "_in_meghalaya",
          "_in_arunachal",
          "_in_tripura",
          "(india)",
        )
      if (nonJpegMapTokens.any { combined.contains(it) }) return false
    }

    // Also reject word-bounded "map" in file name or caption (e.g. "Goa map.png", "Location in Kerala")
    val fileSegment = lower.substringAfterLast('/')
    if (Regex("(^|[^a-z])map([^a-z]|$)").containsMatchIn(fileSegment)) return false
    if (hintLower.isNotBlank() && Regex("(^|[^a-z])(map|locator|location in)([^a-z]|$)").containsMatchIn(hintLower)) {
      return false
    }

    return true
  }

  private fun isLikelyJpegPhoto(url: String): Boolean {
    val lower = url.lowercase()
    return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.contains(".jpg/") || lower.contains(".jpeg/")
  }

  fun resolveDestinationPhotoTitle(destination: String): String {
    val trimmed = destination.trim()
    if (trimmed.isBlank()) return ""
    val matched = OnlineDestinationPriceCache.findDestinationMatch(trimmed)
    if (matched != null) return matched.wikiTitle
    val primary = trimmed.substringBefore(",").trim()
    val lower = primary.lowercase()
    return when {
      "delhi" in lower -> "New_Delhi"
      "ladhak" in lower || "ladakh" in lower -> "Ladakh"
      "manali" in lower -> "Manali,_Himachal_Pradesh"
      "mumbai" in lower -> "Mumbai"
      "bangalore" in lower || "bengaluru" in lower -> "Bengaluru"
      "kolkata" in lower -> "Kolkata"
      "chennai" in lower -> "Chennai"
      else -> primary.replace(' ', '_')
    }
  }

  private fun fetchOpenSearchTitle(query: String): String? {
    val encoded = URLEncoder.encode(query.replace('_', ' '), "UTF-8")
    val body =
      openWikiGet(
        "https://en.wikipedia.org/w/api.php?action=opensearch&search=$encoded&limit=3&namespace=0&format=json"
      ) ?: return null
    return runCatching {
      val arr = org.json.JSONArray(body)
      val titles = arr.optJSONArray(1) ?: return@runCatching null
      if (titles.length() > 0) titles.optString(0).takeIf { it.isNotBlank() } else null
    }.getOrNull()
  }

  private fun fetchPageImagesUrl(wikiTitle: String): String? {
    val encoded = URLEncoder.encode(wikiTitle.replace(' ', '_'), "UTF-8")
    val body =
      openWikiGet(
        "https://en.wikipedia.org/w/api.php?action=query&titles=$encoded&prop=pageimages&pithumbsize=900&format=json&redirects=1"
      ) ?: return null
    val pages = runCatching { JSONObject(body).optJSONObject("query")?.optJSONObject("pages") }.getOrNull()
      ?: return null
    val keys = pages.keys()
    while (keys.hasNext()) {
      val page = pages.optJSONObject(keys.next()) ?: continue
      val source = page.optJSONObject("thumbnail")?.optString("source")?.takeIf { it.isNotBlank() }
      val pageImageName = page.optString("pageimage").orEmpty()
      if (!source.isNullOrBlank() && isCleanPhotoUrl(source, pageImageName)) return source
    }
    return null
  }

  private fun fetchRestSummaryUrl(wikiTitle: String): String? {
    val encoded = URLEncoder.encode(wikiTitle.replace(' ', '_'), "UTF-8")
    val body = openWikiGet("https://en.wikipedia.org/api/rest_v1/page/summary/$encoded") ?: return null
    return runCatching {
      val json = JSONObject(body)
      val candidate =
        json.optJSONObject("thumbnail")?.optString("source")?.takeIf { it.isNotBlank() }
          ?: json.optJSONObject("originalimage")?.optString("source")?.takeIf { it.isNotBlank() }
      candidate?.takeIf { isCleanPhotoUrl(it) }
    }.getOrNull()
  }

  private fun fetchMediaListImages(wikiTitle: String, limit: Int = 12): List<String> {
    val encoded = URLEncoder.encode(wikiTitle.replace(' ', '_'), "UTF-8")
    val mediaBody = openWikiGet("https://en.wikipedia.org/api/rest_v1/page/media-list/$encoded") ?: return emptyList()
    val jpegResults = mutableListOf<String>()
    val otherResults = mutableListOf<String>()
    runCatching {
      val json = JSONObject(mediaBody)
      val items = json.optJSONArray("items") ?: return@runCatching
      for (i in 0 until items.length()) {
        val item = items.optJSONObject(i) ?: continue
        if (item.optString("type") != "image") continue
        val titleText = item.optString("title").orEmpty()
        val captionText = item.optJSONObject("caption")?.optString("text").orEmpty()
        val srcSet = item.optJSONArray("srcset")
        val raw =
          (srcSet?.optJSONObject(0)?.optString("src")
            ?: item.optJSONObject("original")?.optString("source")
            ?: "").let { r -> if (r.startsWith("//")) "https:$r" else r }
        if (isCleanPhotoUrl(raw, "$titleText $captionText")) {
          if (isLikelyJpegPhoto(raw)) {
            if (!jpegResults.contains(raw)) jpegResults.add(raw)
          } else {
            if (!otherResults.contains(raw)) otherResults.add(raw)
          }
          if (jpegResults.size >= limit) break
        }
      }
    }
    return (jpegResults + otherResults).take(limit)
  }

  private fun fetchCommonsJpegPhotos(
    queryTitle: String,
    limit: Int = 6,
    appendIndiaIfMissing: Boolean = true,
  ): List<String> {
    val cleanQuery =
      queryTitle
        .replace('_', ' ')
        .replace("%27", "'")
        .replace("district", "", ignoreCase = true)
        .trim()
    if (cleanQuery.isBlank()) return emptyList()
    val finalQuery =
      if (appendIndiaIfMissing && !cleanQuery.contains("india", ignoreCase = true)) {
        "$cleanQuery India"
      } else {
        cleanQuery
      }
    val encoded = URLEncoder.encode(finalQuery, "UTF-8")
    val body =
      openWikiGet(
        "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$encoded&gsrlimit=14&prop=imageinfo&iiprop=url|mime|size&iiurlwidth=900&format=json"
      ) ?: return emptyList()
    val results = mutableListOf<String>()
    runCatching {
      val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching
      val keys = pages.keys()
      while (keys.hasNext()) {
        val page = pages.optJSONObject(keys.next()) ?: continue
        val fileTitle = page.optString("title").orEmpty()
        val infoArr = page.optJSONArray("imageinfo") ?: continue
        val info = infoArr.optJSONObject(0) ?: continue
        val mime = info.optString("mime").lowercase()
        if (mime != "image/jpeg") continue
        val width = info.optInt("width", 0)
        val height = info.optInt("height", 0)
        if (width < 450 || height < 280) continue
        val thumb = info.optString("thumburl").takeIf { it.isNotBlank() } ?: info.optString("url")
        if (!thumb.isNullOrBlank() && isCleanPhotoUrl(thumb, fileTitle) && !results.contains(thumb)) {
          results.add(thumb)
          if (results.size >= limit) break
        }
      }
    }
    return results
  }

  fun seedThumbnail(wikiTitle: String, url: String) {
    if (wikiTitle.isNotBlank() && url.isNotBlank() && isCleanPhotoUrl(url, wikiTitle)) {
      urlCache.putIfAbsent(wikiTitle, url)
    }
  }

  /**
   * Fetches a live thumbnail URL for a destination or nearby spot.
   * When [refreshVersion] > 0, fetches a fresh live multi-photo pool from Wikimedia Commons / Wikipedia
   * and rotates to a fresh live image so Explore & Nearby photos genuinely live-update.
   */
  suspend fun fetchLiveThumbnailUrl(
    wikiTitle: String,
    fallbackQuery: String = "",
    refreshVersion: Int = 0,
  ): String? {
    val primaryKey = wikiTitle.trim()
    val queryKey = fallbackQuery.trim()
    if (primaryKey.isBlank() && queryKey.isBlank()) return null

    if (refreshVersion <= 0) {
      val initial =
        if (primaryKey.isNotBlank()) fetchThumbnailUrl(primaryKey) else null
      if (!initial.isNullOrBlank()) return initial
      if (queryKey.isNotBlank() && !queryKey.equals(primaryKey, ignoreCase = true)) {
        return fetchThumbnailUrl(queryKey)
          ?: withContext(Dispatchers.IO) { fetchCommonsJpegPhotos(queryKey, limit = 3).firstOrNull() }
            ?.also { found ->
              if (primaryKey.isNotBlank()) urlCache[primaryKey] = found
            }
      }
      return null
    }

    val poolKey = "${primaryKey.ifBlank { queryKey }}|${queryKey}"
    val existingPool = livePoolCache[poolKey]
    val pool =
      if (existingPool != null && existingPool.size >= 2 && refreshVersion % 4 != 0) {
        existingPool
      } else {
        withContext(Dispatchers.IO) {
          val collected = LinkedHashSet<String>()
          if (primaryKey.isNotBlank()) {
            fetchPageImagesUrl(primaryKey)?.let { collected.add(it) }
            fetchMediaListImages(primaryKey, limit = 10).forEach { collected.add(it) }
            fetchCommonsJpegPhotos(primaryKey, limit = 6).forEach { collected.add(it) }
          }
          if (collected.size < 3 && queryKey.isNotBlank()) {
            fetchCommonsJpegPhotos(queryKey, limit = 6).forEach { collected.add(it) }
            fetchOpenSearchTitle(queryKey)?.let { foundTitle ->
              fetchPageImagesUrl(foundTitle)?.let { collected.add(it) }
              fetchMediaListImages(foundTitle, limit = 6).forEach { collected.add(it) }
            }
          }
          collected.toList()
        }.also { fresh ->
          if (fresh.isNotEmpty()) {
            livePoolCache[poolKey] = fresh
          }
        }
      }

    if (pool.isNotEmpty()) {
      val picked = pool[refreshVersion % pool.size]
      if (primaryKey.isNotBlank()) urlCache[primaryKey] = picked
      return picked
    }
    return fetchThumbnailUrl(primaryKey.ifBlank { queryKey })
  }

  suspend fun fetchThumbnailUrl(wikiTitle: String): String? {
    if (wikiTitle.isBlank()) return null
    urlCache[wikiTitle]?.let { cached -> return cached.ifBlank { null } }
    val resolved =
      withContext(Dispatchers.IO) {
        val primary =
          fetchPageImagesUrl(wikiTitle)?.takeIf { isLikelyJpegPhoto(it) }
            ?: fetchRestSummaryUrl(wikiTitle)?.takeIf { isLikelyJpegPhoto(it) }
        primary
          ?: fetchMediaListImages(wikiTitle, limit = 8).firstOrNull()
          ?: fetchCommonsJpegPhotos(wikiTitle, limit = 3).firstOrNull()
          ?: fetchPageImagesUrl(wikiTitle)
          ?: fetchRestSummaryUrl(wikiTitle)
          ?: fetchOpenSearchTitle(wikiTitle)?.let { foundTitle ->
            fetchPageImagesUrl(foundTitle)
              ?: fetchMediaListImages(foundTitle, limit = 6).firstOrNull()
              ?: fetchRestSummaryUrl(foundTitle)
          }
      }
    urlCache[wikiTitle] = resolved.orEmpty()
    return resolved
  }

  /**
   * Fetches curated & live Wikimedia visit photos for an Explore destination or nearby spot.
   * Pass [forceRefresh] = true to bypass cache and pull fresh live photos.
   */
  suspend fun fetchGalleryUrls(
    wikiTitle: String,
    extraWikiTitles: List<String> = emptyList(),
    forceRefresh: Boolean = false,
    fallbackQuery: String = "",
  ): List<String> {
    val cleanExtras = extraWikiTitles.filter { it.isNotBlank() && !it.equals(wikiTitle, ignoreCase = true) }.distinct()
    val cacheKey = "$wikiTitle|${cleanExtras.joinToString(",")}"
    if (!forceRefresh) {
      galleryCache[cacheKey]?.takeIf { it.size >= 8 }?.let { return it }
    } else {
      galleryCache.remove(cacheKey)
      urlCache.remove(wikiTitle)
    }

    val urls = mutableListOf<String>()

    withContext(Dispatchers.IO) {
      coroutineScope {
        val primaryDef = async { fetchThumbnailUrl(wikiTitle) }
        val mainMediaDef = async { fetchMediaListImages(wikiTitle, limit = 15) }
        val commonsDef =
          async {
            if (forceRefresh) {
              fetchCommonsJpegPhotos(fallbackQuery.ifBlank { wikiTitle }, limit = 8)
            } else {
              emptyList()
            }
          }
        val extraThumbDefs = cleanExtras.take(5).map { title -> async { fetchThumbnailUrl(title) } }
        val extraMediaDefs = cleanExtras.take(3).map { title -> async { fetchMediaListImages(title, limit = 4) } }

        val freshCommons = commonsDef.await()
        if (forceRefresh) {
          freshCommons.forEach { if (!urls.contains(it)) urls.add(it) }
        }
        primaryDef.await()?.let { if (!urls.contains(it)) urls.add(it) }
        mainMediaDef.await().forEach { if (!urls.contains(it)) urls.add(it) }
        extraThumbDefs.awaitAll().forEach { u ->
          if (!u.isNullOrBlank() && !urls.contains(u)) urls.add(u)
        }
        if (urls.size < 6) {
          fetchCommonsJpegPhotos(fallbackQuery.ifBlank { wikiTitle }, limit = 6).forEach { u ->
            if (!urls.contains(u)) urls.add(u)
          }
        }
        if (urls.size < 10) {
          extraMediaDefs.awaitAll().flatten().forEach { u ->
            if (!urls.contains(u)) urls.add(u)
          }
        }
      }
    }

    val finalUrls = urls.distinct().take(15)
    if (finalUrls.isNotEmpty()) {
      galleryCache[cacheKey] = finalUrls
    }
    return finalUrls
  }

  /**
   * Resolves a diverse pool of clean JPEG/photo URLs specifically for an itinerary activity
   * (e.g., river rafting, waterfall trek, paragliding, camping, jeep safari, bazaar, food).
   */
  suspend fun fetchActivityPhotoPool(
    wikiTitle: String,
    searchQueries: List<String> = emptyList(),
    limit: Int = 8,
  ): List<String> {
    val cleanWiki = wikiTitle.trim()
    val cleanQueries = searchQueries.map { it.trim() }.filter { it.length >= 3 }.distinct()
    if (cleanWiki.isBlank() && cleanQueries.isEmpty()) return emptyList()

    val cacheKey = "activity|$cleanWiki|${cleanQueries.joinToString("|")}"
    galleryCache[cacheKey]?.takeIf { it.isNotEmpty() }?.let { return it }

    val urls = mutableListOf<String>()
    withContext(Dispatchers.IO) {
      coroutineScope {
        val primaryThumbDef =
          if (cleanWiki.isNotBlank()) async { fetchThumbnailUrl(cleanWiki) } else null
        val wikiMediaDef =
          if (cleanWiki.isNotBlank()) async { fetchMediaListImages(cleanWiki, limit = limit) } else null
        val commonsDefs =
          cleanQueries.take(2).map { q ->
            async { fetchCommonsJpegPhotos(q, limit = 5, appendIndiaIfMissing = false) }
          }

        val commonsResults = commonsDefs.awaitAll()
        commonsResults.forEach { batch ->
          batch.forEach { u ->
            if (!urls.contains(u)) urls.add(u)
          }
        }
        primaryThumbDef?.await()?.let { u ->
          if (!urls.contains(u)) urls.add(u)
        }
        wikiMediaDef?.await()?.forEach { u ->
          if (!urls.contains(u)) urls.add(u)
        }
      }
    }

    val finalUrls = urls.distinct().take(limit)
    if (finalUrls.isNotEmpty()) {
      galleryCache[cacheKey] = finalUrls
    }
    return finalUrls
  }
}

private val CURATED_NEARBY_BY_ID: Map<String, List<NearbyAttraction>> =
  mapOf(
    "ayodhya" to
      listOf(
        NearbyAttraction("Shri Ram Janmabhoomi Mandir", "Sacred Temple", "0.5 km", "Grand Nagara-style stone temple & illuminated evening darshan courtyard.", "Ram_Mandir,_Ayodhya"),
        NearbyAttraction("Hanumangarhi Mandir", "Hilltop Shrine", "1 km", "76-step 10th-century fortress temple offering panoramic Ayodhya spire views.", "Hanuman_Garhi"),
        NearbyAttraction("Kanak Bhawan Palace", "Heritage Shrine", "1.2 km", "Gilded courtyard shrine built by Orchha royalty in Bundela architecture.", "Kanak_Bhawan"),
        NearbyAttraction("Saryu Ram Ki Paidi", "Sacred Riverfront", "2.5 km", "Stepped Saryu ghats famous for serene twilight lamps and evening Saryu Aarti.", "Saryu"),
      ),
    "mathura" to
      listOf(
        NearbyAttraction("Prem Mandir Vrindavan", "Marble Temple", "3 km", "Carved white Italian marble temple complex with glowing musical fountain lawns.", "Prem_Mandir,_Vrindavan"),
        NearbyAttraction("Shri Krishna Janmabhoomi", "Sacred Heritage", "1 km", "Historic central temple precinct at the revered birthplace in Mathura.", "Krishna_Janmasthan_Temple_Complex"),
        NearbyAttraction("Banke Bihari Temple", "Old Town Shrine", "4 km", "Vibrant heritage Vrindavan lanes & historic devotional courtyard.", "Banke_Bihari_Temple"),
        NearbyAttraction("Vishram Ghat & Kusum Sarovar", "Yamuna Ghats", "3.5 km", "Ancient Yamuna sandbank aarti steps and sandstone Govardhan water pavilion.", "Vishram_Ghat"),
      ),
    "somnath" to
      listOf(
        NearbyAttraction("Somnath Mahadev Temple", "Shore Jyotirlinga", "0.2 km", "Magnificent Chalukya-style seaside shrine overlooking crashing Arabian Sea waves.", "Somnath_temple"),
        NearbyAttraction("Triveni Sangam Ghat", "Coastal Confluence", "1.5 km", "Peaceful confluence of Hiran, Kapila & Saraswati rivers meeting the Arabian Sea.", "Veraval"),
        NearbyAttraction("Gir National Park", "Asiatic Lion Safari", "42 km", "Only natural sanctuary of wild Asiatic lions amidst dry teak valleys.", "Gir_National_Park"),
        NearbyAttraction("Diu Fort & Nagoa Beach", "Sea Bastion", "85 km", "Portuguese ocean ramparts, stone sea caves, and palm-lined lagoon coves.", "Diu_Fort"),
      ),
    "bodhgaya" to
      listOf(
        NearbyAttraction("Mahabodhi Temple Complex", "UNESCO Heritage", "0.2 km", "Sacred Bodhi Tree sanctuary and sculpted golden lotus shrine.", "Mahabodhi_Temple"),
        NearbyAttraction("Great Buddha Statue", "80-ft Monument", "1 km", "Serene granite & red sandstone meditating Buddha ringed by gardens.", "Great_Buddha_Statue,_Bodh_Gaya"),
        NearbyAttraction("Dungeshwari Cave Temples", "Meditation Caves", "12 km", "Quiet hilltop stone caves above Falgu river valley.", "Dungeshwari_Cave_Temples"),
        NearbyAttraction("Rajgir Vishwa Shanti Stupa", "Hill Ropeway", "65 km", "White hilltop peace pagoda reached via scenic Ratnagiri ropeway.", "Rajgir"),
      ),
    "ujjain" to
      listOf(
        NearbyAttraction("Mahakaleshwar Corridor", "Sacred Jyotirlinga", "0.5 km", "Grand sculpted Mahakal Lok colonnade overlooking Rudra Sagar lake.", "Mahakaleshwar_Jyotirlinga"),
        NearbyAttraction("Ram Ghat Shipra River", "Evening Aarti", "1.2 km", "Historic stepped riverfront glowing with evening diyas and bell chants.", "Shipra_River"),
        NearbyAttraction("Kal Bhairav Temple", "Heritage Shrine", "5 km", "Ancient stone shrine situated gracefully along the Shipra river bend.", "Kal_Bhairav_Temple,_Ujjain"),
        NearbyAttraction("Harsiddhi Shaktipeeth", "Temple Lamps", "1 km", "Iconic twin Maratha deepstambh oil-lamp towers lit at dusk.", "Harsiddhi_Temple"),
      ),
    "pushkar" to
      listOf(
        NearbyAttraction("Pushkar Lake & Varaha Ghat", "52 Marble Ghats", "0.3 km", "Tranquil crescent lotus lake surrounded by whitewashed havelis.", "Pushkar_Lake"),
        NearbyAttraction("Savitri Mata Ropeway", "Hilltop Panorama", "2.5 km", "Aravalli cliff temple overlooking Pushkar town and golden desert dunes.", "Savitri_Mata_Temple"),
        NearbyAttraction("Brahma Temple", "Ancient Shrine", "0.6 km", "Historic red-spired marble courtyard sanctuary steps from the lake.", "Brahma_Temple,_Pushkar"),
      ),
    "delhi" to
      listOf(
        NearbyAttraction("Humayun's Tomb", "UNESCO Garden Tomb", "1 km", "Charbagh Mughal red-sandstone & marble symmetry amidst serene gardens.", "Humayun%27s_Tomb"),
        NearbyAttraction("Qutub Minar Complex", "73m Victory Tower", "11 km", "Fluted sandstone minaret, carved Alai Darwaza & ancient Iron Pillar.", "Qutb_Minar"),
        NearbyAttraction("Red Fort & Chandni Chowk", "Old Delhi Citadel", "8 km", "Lahori Gate sandstone ramparts steps from classic paranthe & jalebi lanes.", "Red_Fort"),
        NearbyAttraction("India Gate & Lodhi Gardens", "Boulevard & Parks", "4 km", "Illuminated war memorial lawns paired with 15th-century stone tombs.", "India_Gate"),
      ),
    "haridwar" to
      listOf(
        NearbyAttraction("Har Ki Pauri Ghat", "Sacred Ghat", "0.5 km", "Iconic Brahma Kund steps & evening Maha Ganga Aarti lamps.", "Har_Ki_Pauri"),
        NearbyAttraction("Mansa Devi Temple", "Ropeway Peak", "3 km", "Bilwa Parvat hilltop temple reached via Udankhatola cable car.", "Mansa_Devi_Temple,_Haridwar"),
        NearbyAttraction("Chandi Devi Temple", "Hill Shrine", "4 km", "Siddh Peeth atop Neel Parvat overlooking the Shivalik river bend.", "Chandi_Devi_Temple,_Haridwar"),
        NearbyAttraction("Rishikesh Laxman Jhula", "Yoga & River", "24 km", "Suspended Ganga bridges, riverfront cafes & Triveni Aarti nearby.", "Laxman_Jhula"),
        NearbyAttraction("Rajaji National Park", "Wildlife Safari", "12 km", "Chilla range jeep safari spotting wild elephants and leopards.", "Rajaji_National_Park"),
      ),
    "rishikesh" to
      listOf(
        NearbyAttraction("Laxman Jhula & Tapovan", "Suspension Bridge", "2 km", "Historic river crossing lined with riverside German bakeries.", "Laxman_Jhula"),
        NearbyAttraction("Har Ki Pauri, Haridwar", "Sacred Ghats", "24 km", "Golden evening Ganga Aarti & temple bazaars under 45 mins away.", "Har_Ki_Pauri"),
        NearbyAttraction("Neelkanth Mahadev Temple", "Forest Shrine", "32 km", "Sacred emerald valley temple nestled at 1,330 m in Nar-Narayan peaks.", "Neelkanth_Mahadev_Temple"),
        NearbyAttraction("Devprayag Sangam", "Confluence", "70 km", "Dramatic turquoise-jade confluence of Bhagirathi & Alaknanda forming Ganga.", "Devprayag"),
      ),
    "spiti" to
      listOf(
        NearbyAttraction("Key Gompa Monastery", "1,000-Yr Monastery", "14 km", "Hilltop terraced Buddhist monastery perched above the Spiti river.", "Key_Monastery"),
        NearbyAttraction("Chandratal Moon Lake", "Alpine Lake", "95 km", "Crescent glacial lake reflecting Kunzum snow peaks.", "Chandra_Taal"),
        NearbyAttraction("Kibber High Village", "4,270 m Hamlet", "19 km", "Snow leopard habitat cliffs and ancient Chicham suspension bridge.", "Kibber"),
        NearbyAttraction("Tabo Monastery", "UNESCO Heritage", "48 km", "Mud-brick Ajanta of the Himalayas with thousand-year-old murals.", "Tabo_Monastery"),
      ),
    "leh" to
      listOf(
        NearbyAttraction("Pangong Tso Lake", "High-Altitude Lake", "150 km", "Color-shifting turquoise Himalayan saltwater lake at 4,350 m.", "Pangong_Tso"),
        NearbyAttraction("Nubra Sand Dunes", "Cold Desert", "120 km", "Hunder white silver dunes with double-humped Bactrian camels.", "Nubra_Valley"),
        NearbyAttraction("Shanti Stupa", "Sunset Dome", "4 km", "White-domed hilltop stupa overlooking Leh palace and Stok Kangri.", "Shanti_Stupa,_Ladakh"),
        NearbyAttraction("Thiksey Monastery", "12-Storey Gompa", "19 km", "Photogenic hillside monastery famous for dawn prayer horns.", "Thikse_Monastery"),
      ),
    "srinagar" to
      listOf(
        NearbyAttraction("Dal Lake Shikara Ride", "Floating Lake", "1 km", "Golden hour shikara rides past floating flower & lotus gardens.", "Dal_Lake"),
        NearbyAttraction("Mughal Gardens Nishat", "Terraced Gardens", "11 km", "Chinar-shaded fountains overlooking Zabarwan ridges & Dal Lake.", "Nishat_Bagh"),
        NearbyAttraction("Pari Mahal", "Hilltop Observatory", "12 km", "Seven-terraced illuminated garden framing twilight lake panoramas.", "Pari_Mahal"),
        NearbyAttraction("Shankaracharya Temple", "Hill Summit", "6 km", "Ancient stone shrine atop Takht-e-Sulaiman overlooking the whole valley.", "Shankaracharya_Temple"),
      ),
    "manali" to
      listOf(
        NearbyAttraction("Solang Valley", "Snow & Paragliding", "14 km", "Powder slopes, ropeway cable cars, and winter snow sports.", "Solang_Valley"),
        NearbyAttraction("Atal Tunnel & Sissu", "Lahaul Waterfall", "38 km", "Scenic 9 km highway tunnel opening into frozen Sissu falls.", "Atal_Tunnel"),
        NearbyAttraction("Hidimba Devi Temple", "Cedar Pagoda", "2 km", "Four-tiered 1553 wood-carved shrine in ancient Dhungri pine grove.", "Hidimba_Devi_Temple"),
        NearbyAttraction("Kasol & Manikaran", "Parvati Valley", "75 km", "Pine river trails and geothermal hot springs by Parvati river.", "Manikaran"),
      ),
    "shimla" to
      listOf(
        NearbyAttraction("The Ridge & Mall Road", "Heritage Promenade", "0.5 km", "Car-free colonial boulevard, Christ Church spire & valley sunsets.", "The_Ridge,_Shimla"),
        NearbyAttraction("Jakhoo Hanuman Temple", "Highest Peak", "2.5 km", "Cedar forest trail or ropeway to 2,455 m panoramic ridge.", "Jakhoo_Temple"),
        NearbyAttraction("Kufri Himalayan Ridge", "Snow Point", "16 km", "Apple valleys, yak pastures & cedar horse trails above Shimla.", "Kufri,_India"),
        NearbyAttraction("Kalka–Shimla Toy Train", "UNESCO Heritage", "1 km", "Iconic 102-tunnel mountain railway winding across deodar slopes.", "Kalka–Shimla_Railway"),
      ),
    "nainital" to
      listOf(
        NearbyAttraction("Naini Lake Boating", "Emerald Lake", "0.2 km", "Pedal & row boats framed by Mall Road cafes & willow shores.", "Nainital_Lake"),
        NearbyAttraction("Naina Devi & Snow View", "Cable Car Peak", "3 km", "Aerial ropeway views of Nanda Devi & Trishul snow ridges.", "Naina_Devi_Temple"),
        NearbyAttraction("Bhimtal & Naukuchiatal", "Twin Lakes", "22 km", "Peaceful island-aquarium lake & forest kayaking hollows.", "Bhimtal"),
        NearbyAttraction("Kainchi Dham", "Mountain Ashram", "17 km", "Serene riverside temple tucked inside lush Kumaon valley.", "Kainchi_Dham"),
      ),
    "southgoa" to
      listOf(
        NearbyAttraction("Dudhsagar Waterfalls", "4-Tier Waterfall", "60 km", "310 m milk-white cascade tucked inside Bhagwan Mahaveer reserve.", "Dudhsagar_Falls"),
        NearbyAttraction("Cabo de Rama Fort", "Cliff Sea Fort", "24 km", "Ancient coastal ramparts framing dramatic Arabian Sea coves.", "Cabo_de_Rama"),
        NearbyAttraction("Agonda Beach", "Turtle Cove", "10 km", "Calm palm-fringed golden stretch ideal for kayaking and sunsets.", "Agonda"),
        NearbyAttraction("Old Goa Basilica", "UNESCO Heritage", "65 km", "16th-century baroque stone cathedral of Bom Jesus.", "Basilica_of_Bom_Jesus"),
      ),
    "northgoa" to
      listOf(
        NearbyAttraction("Chapora Fort", "Sunset Cliff", "6 km", "Red laterite ridge overlooking Vagator crescent beach.", "Chapora_Fort"),
        NearbyAttraction("Fort Aguada Lighthouse", "Sea Bastion", "18 km", "1612 Portuguese fort guarding Mandovi Bay horizon.", "Fort_Aguada"),
        NearbyAttraction("Dudhsagar Falls", "Jungle Cascade", "75 km", "Jeep trail through Mollem forest to India's tallest falls.", "Dudhsagar_Falls"),
        NearbyAttraction("Reis Magos Fort", "Heritage Viewpoint", "20 km", "Restored terracotta riverside fort across Panjim promenade.", "Reis_Magos"),
      ),
    "udaipur" to
      listOf(
        NearbyAttraction("City Palace Udaipur", "Royal Complex", "1 km", "Lakefront Mewar marble balconies, courtyards & museum.", "City_Palace,_Udaipur"),
        NearbyAttraction("Lake Pichola & Jag Mandir", "Island Boat Ride", "1.5 km", "Sunset marble island boat cruises framed by Aravalli hills.", "Lake_Pichola"),
        NearbyAttraction("Sajjangarh Monsoon Palace", "Hilltop Observatory", "8 km", "360-degree dusk views above Fateh Sagar & Pichola lakes.", "Monsoon_Palace"),
        NearbyAttraction("Kumbhalgarh Fort", "Great Wall of India", "84 km", "UNESCO 36 km sandstone fortress perimeter in forested Aravallis.", "Kumbhalgarh"),
      ),
    "jaipur" to
      listOf(
        NearbyAttraction("Amer Fort & Maota Lake", "Hilltop Citadel", "11 km", "Mirror Palace Sheesh Mahal & sweeping Rajput ramparts.", "Amber_Fort"),
        NearbyAttraction("Hawa Mahal", "Palace of Winds", "0.5 km", "Iconic 953-window honeycomb pink sandstone facade.", "Hawa_Mahal"),
        NearbyAttraction("Nahargarh Fort", "City Skyline", "15 km", "Cliffside night lookout glittering over Pink City.", "Nahargarh_Fort"),
        NearbyAttraction("Chand Baori Stepwell", "9th-Century Vav", "95 km", "Symmetrical 3,500-step geometric stone well in Abhaneri.", "Chand_Baori"),
      ),
    "varanasi" to
      listOf(
        NearbyAttraction("Dashashwamedh Ghat", "Evening Aarti", "0.5 km", "Grand Ganga Aarti brass lamps & dawn wooden boat launches.", "Dashashwamedh_Ghat"),
        NearbyAttraction("Kashi Vishwanath Corridor", "Golden Spire", "0.8 km", "Sacred riverfront temple complex linked directly to the ghats.", "Kashi_Vishwanath_Temple"),
        NearbyAttraction("Sarnath Stupa", "Buddhist Heritage", "10 km", "Dhamek Stupa park where Buddha delivered his first sermon.", "Sarnath"),
        NearbyAttraction("Ramnagar Fort", "Riverside Museum", "14 km", "18th-century sandstone fort on the eastern Ganga bank.", "Ramnagar_Fort"),
      ),
    "munnar" to
      listOf(
        NearbyAttraction("Eravikulam National Park", "Nilgiri Tahr Peak", "15 km", "Rolling mist grasslands below South India's highest peak Anamudi.", "Eravikulam_National_Park"),
        NearbyAttraction("Kundala & Top Station", "Cloud Valley", "32 km", "Dramatic Western Ghats cliff drops above Tamil Nadu plains.", "Top_Station"),
        NearbyAttraction("Thekkady Periyar Lake", "Spice & Wildlife", "90 km", "Boat safaris along spice-scented cardamom reservoir shores.", "Periyar_National_Park"),
        NearbyAttraction("Athirappilly Falls", "Niagara of South", "130 km", "Roaring 80-ft rainforest waterfall along Chalakudy river.", "Athirappilly_Falls"),
      ),
    "alleppey" to
      listOf(
        NearbyAttraction("Vembanad Backwaters", "Houseboat Lagoons", "6 km", "Palm-lined emerald canals & traditional kettuvallam cruises.", "Vembanad"),
        NearbyAttraction("Marari Beach", "Quiet Sunset Shore", "11 km", "Golden coconut-grove fishing beach outside town.", "Marari_Beach"),
        NearbyAttraction("Kumarakom Bird Sanctuary", "Wetland Reserve", "32 km", "Migratory egret, heron & kingfisher lagoon boardwalks.", "Kumarakom_Bird_Sanctuary"),
        NearbyAttraction("Fort Kochi", "Chinese Fishing Nets", "53 km", "Colonial art cafes, spice warehouses & seafront promenades.", "Fort_Kochi"),
      ),
    "agra" to
      listOf(
        NearbyAttraction("Taj Mahal & Mehtab Bagh", "Marble Wonder", "2 km", "Yamuna river sunrise gardens & iconic white marble mausoleum.", "Taj_Mahal"),
        NearbyAttraction("Agra Red Fort", "Mughal Citadel", "2.5 km", "Red sandstone Diwan-i-Khas overlooking distant Taj domes.", "Agra_Fort"),
        NearbyAttraction("Fatehpur Sikri", "Imperial Stone City", "37 km", "Towering 54-meter Buland Darwaza & carved sandstone courtyards.", "Fatehpur_Sikri"),
        NearbyAttraction("Keoladeo Bharatpur", "UNESCO Bird Park", "55 km", "Bicycle wetland reserve filled with winter painted storks.", "Keoladeo_National_Park"),
      ),
    "hampi" to
      listOf(
        NearbyAttraction("Vittala Stone Chariot", "Musical Pillars", "3 km", "16th-century granite chariot icon along Tungabhadra.", "Vittala_Temple"),
        NearbyAttraction("Virupaksha & Hemakuta", "Sunset Boulders", "1 km", "Ancient temple gopuram framing golden boulder horizons.", "Virupaksha_Temple,_Hampi"),
        NearbyAttraction("Badami Cave Temples", "Red Cliff Caves", "140 km", "6th-century Chalukya rock shrines above Agastya emerald lake.", "Badami_cave_temples"),
      ),
    "coorg" to
      listOf(
        NearbyAttraction("Abbey Falls", "Coffee Mist Cascade", "8 km", "Hanging bridge overlooking roaring Western Ghats waterfall.", "Abbey_Falls"),
        NearbyAttraction("Golden Temple Bylakuppe", "Tibetan Monastery", "35 km", "Soaring gilded Buddha statues & serene prayer flags.", "Namdroling_Monastery"),
        NearbyAttraction("Talakaveri Brahmagiri", "River Origin Peak", "44 km", "Cloud-wrapped ridge marking the sacred source of river Kaveri.", "Talakaveri"),
      ),
    "darjeeling" to
      listOf(
        NearbyAttraction("Tiger Hill Sunrise", "Kanchenjunga Dawn", "11 km", "First golden rays striking Kanchenjunga & Everest horizon.", "Tiger_Hill,_Darjeeling"),
        NearbyAttraction("Batasia Loop & Toy Train", "UNESCO Steam Loop", "5 km", "Spiral Himalayan railway garden with mountain vistas.", "Batasia_Loop"),
        NearbyAttraction("Mirik Sumendu Lake", "Pine Lakeside", "49 km", "Peaceful cardamom valley lake & floating footbridge.", "Mirik"),
        NearbyAttraction("Kalimpong Deolo Ridge", "Orchid Hills", "50 km", "Teesta river canyon viewpoints & quiet Buddhist monasteries.", "Kalimpong"),
      ),
    "ooty" to
      listOf(
        NearbyAttraction("Nilgiri Mountain Railway", "UNESCO Toy Train", "0.5 km", "Vintage blue steam loops climbing misty eucalyptus slopes.", "Nilgiri_Mountain_Railway"),
        NearbyAttraction("Doddabetta Peak", "2,637 m Summit", "9 km", "Highest Nilgiri viewpoint floating above tea & shola valleys.", "Doddabetta"),
        NearbyAttraction("Pykara Lake & Falls", "Pine Boating", "21 km", "Quiet pine-framed boat jetty and cascade grasslands.", "Pykara"),
      ),
    "kedarnath" to
      listOf(
        NearbyAttraction("Gaurikund Hot Springs", "Trek Base", "16 km", "Sacred thermal spring and traditional starting point of the Kedarnath yatra.", "Gaurikund"),
        NearbyAttraction("Triyuginarayan Temple", "Sacred Shrine", "25 km", "Ancient stone shrine with an eternal sacred fire (Akhand Dhuni).", "Triyuginarayan_Temple"),
        NearbyAttraction("Bhairavnath Temple", "Ridge Guardian", "0.8 km", "Short uphill walk above Kedarnath offering sweeping glacier views.", "Bhairavnath_Temple"),
        NearbyAttraction("Chopta & Tungnath", "Mini Switzerland", "75 km", "Lush Himalayan meadows and the world's highest Shiva temple.", "Tungnath"),
      ),
    "badrinath" to
      listOf(
        NearbyAttraction("Mana Village", "First Indian Village", "3 km", "Historic Indo-Tibetan border hamlet with Vyas Gufa & Bhim Pul.", "Mana,_India"),
        NearbyAttraction("Vasudhara Falls", "400 ft Cascade", "9 km", "Scenic alpine trail from Mana to a towering Himalayan waterfall.", "Vasudhara_Falls"),
        NearbyAttraction("Tapt Kund", "Natural Hot Spring", "0.2 km", "Sulfurous geothermal spring right beside the Alaknanda river steps.", "Tapt_Kund"),
        NearbyAttraction("Joshimath & Auli", "Ropeway Hub", "45 km", "Ancient Shankaracharya math and panoramic Nanda Devi snow slopes.", "Joshimath"),
      ),
    "gangotri" to
      listOf(
        NearbyAttraction("Harsil Valley", "Apple & Deodar", "25 km", "Peaceful Bhagirathi river orchards, wooden houses & snow backdrops.", "Harsil"),
        NearbyAttraction("Gomukh Glacier Trail", "Ganga Origin", "18 km", "High-altitude trek toward the glacial snout of the holy Bhagirathi.", "Gomukh"),
        NearbyAttraction("Gartang Gali Skywalk", "Heritage Bridge", "12 km", "Restored wooden cliffside staircase carved along deep Himalayan gorge.", "Uttarkashi"),
        NearbyAttraction("Surya Kund Waterfall", "Sacred Cascade", "0.5 km", "Thundering river gorge waterfall just behind Gangotri temple.", "Gangotri"),
      ),
    "vaishnodevi" to
      listOf(
        NearbyAttraction("Bhairon Nath Temple", "Ropeway Summit", "2.5 km", "Scenic cable-car ride from Bhawan completing the traditional yatra.", "Vaishno_Devi"),
        NearbyAttraction("Ardhkuwari Cave", "Midway Shrine", "6 km", "Revered Garbhjoon cave temple along the Trikuta Hills trail.", "Vaishno_Devi"),
        NearbyAttraction("Shiv Khori Cave", "Natural Shivling", "75 km", "Dramatic 200-meter limestone cave shrine in Reasi hills.", "Shiv_Khori"),
        NearbyAttraction("Patnitop Pine Ridge", "Hill Meadow", "82 km", "Cool cedar plateau with Nathatop viewpoints and gentle walks.", "Patnitop"),
      ),
    "amarnath" to
      listOf(
        NearbyAttraction("Sheshnag Alpine Lake", "Glacial Lake", "23 km", "Turquoise high-altitude mountain lake on the Pahalgam yatra route.", "Sheshnag_Lake"),
        NearbyAttraction("Pahalgam Betaab Valley", "Pine Meadows", "46 km", "Lush Lidder river meadows and traditional base for the southern route.", "Betaab_Valley"),
        NearbyAttraction("Sonamarg & Baltal", "Glacier Base", "14 km", "Shorter scenic base camp valley ringed by Thajiwas snow peaks.", "Sonamarg"),
      ),
    "amritsar" to
      listOf(
        NearbyAttraction("Attari–Wagah Border", "Retreat Ceremony", "30 km", "Electric sunset Beating Retreat parade with patriotic cheering.", "Attari–Wagah_border_ceremony"),
        NearbyAttraction("Jallianwala Bagh", "National Memorial", "0.5 km", "Poignant historic garden memorial steps from the Golden Temple.", "Jallianwala_Bagh"),
        NearbyAttraction("Partition Museum", "Heritage Town Hall", "1 km", "Moving stories & artifacts inside Amritsar's red-brick Town Hall.", "Partition_Museum"),
        NearbyAttraction("Durgiana Temple", "Silver Lake Shrine", "2 km", "Graceful gilded temple rising in the center of a sacred sarovar.", "Durgiana_Temple"),
      ),
    "khatushyam" to
      listOf(
        NearbyAttraction("Salasar Balaji Dham", "Hanuman Shrine", "105 km", "Iconic bearded Hanuman Ji temple in Churu visited alongside Khatu.", "Salasar_Balaji"),
        NearbyAttraction("Jeen Mata Temple", "Aravalli Shakti", "26 km", "Ancient marble hill shrine surrounded by scenic Sikar ridges.", "Jeenmata"),
        NearbyAttraction("Shyam Kund & Bagichi", "Sacred Pond", "0.3 km", "Holy bathing tank and fragrant rose gardens next to Shyam Mandir.", "Khatu_Shyam_Temple"),
        NearbyAttraction("Harshnath Hill Temple", "10th-C Ruins", "48 km", "Panoramic Aravalli ridge housing carved 10th-century Shiva ruins.", "Harshnath_Temple"),
      ),
    "kainchidham" to
      listOf(
        NearbyAttraction("Bhimtal Island Lake", "Quiet Lake", "19 km", "Serene Kumaon lake boating just 35 mins from Kainchi ashram.", "Bhimtal"),
        NearbyAttraction("Nainital Naini Lake", "Hill Town", "17 km", "Mall Road walks, Naina Devi temple & Snow View cable car.", "Nainital_Lake"),
        NearbyAttraction("Ghorakhal Golu Devta", "Bell Temple", "12 km", "Hilltop shrine adorned with thousands of brass wish bells.", "Golu_Devata"),
        NearbyAttraction("Mukteshwar Chauli Ki Jali", "Himalayan Cliff", "42 km", "Orchard hill town with sweeping Panchachuli snow-peak panoramas.", "Mukteshwar"),
      ),
    "tirupati" to
      listOf(
        NearbyAttraction("Sri Padmavathi Ammavari", "Tiruchanur Shrine", "5 km", "Sacred Alamelu Mangapuram temple visited before or after Tirumala.", "Padmavathi_Temple,_Tiruchanur"),
        NearbyAttraction("Silathoranam Rock Arch", "Natural Wonder", "1 km", "Rare pre-Cambrian natural stone arch atop Tirumala hills.", "Silathoranam_(Tirumala)"),
        NearbyAttraction("Kapila Theertham Falls", "Hilltop Cascade", "3 km", "Sacred Shiva shrine nestled right at the foot of a rock waterfall.", "Kapila_Theertham"),
        NearbyAttraction("Chandragiri Fort", "Vijayanagara Citadel", "14 km", "11th-century stone fort palaces illuminated with evening history show.", "Chandragiri_Fort,_Andhra_Pradesh"),
      ),
    "shirdi" to
      listOf(
        NearbyAttraction("Shani Shingnapur", "Sacred Village", "72 km", "Famous open-air Lord Shani shrine in the doorless village of Ahmednagar.", "Shani_Shingnapur"),
        NearbyAttraction("Dwarkamai & Chavadi", "Sai Heritage", "0.2 km", "Historic mosque courtyard with eternal Dhuni flame right beside Samadhi Mandir.", "Shirdi"),
        NearbyAttraction("Trimbakeshwar Nashik", "Jyotirlinga", "115 km", "Ancient Brahmagiri hills Jyotirlinga easily combined in a 2–3 day yatra.", "Trimbakeshwar_Shiva_Temple"),
      ),
    "nashik" to
      listOf(
        NearbyAttraction("Trimbakeshwar Temple", "Jyotirlinga", "28 km", "Carved black-stone Jyotirlinga at the origin of the holy Godavari.", "Trimbakeshwar_Shiva_Temple"),
        NearbyAttraction("Panchavati & Ramkund", "Godavari Ghats", "2 km", "Sacred riverfront bathing ghat, Kalaram Temple & Sita Gufa.", "Panchavati"),
        NearbyAttraction("Pandavleni Caves", "Buddhist Caves", "9 km", "24 ancient rock-cut hillside caves with crisp sunrise views over Nashik.", "Trirashmi_Leni"),
        NearbyAttraction("Sula Vineyards", "Lake & Hills", "14 km", "Rolling vineyard terraces overlooking Gangapur backwaters.", "Sula_Vineyards"),
      ),
    "omkareshwar" to
      listOf(
        NearbyAttraction("Mamleshwar Jyotirlinga", "South Bank Shrine", "0.6 km", "Historic protected stone temple across the Narmada pedestrian bridge.", "Omkareshwar"),
        NearbyAttraction("Maheshwar Ahilya Fort", "Narmada Ghats", "65 km", "Graceful riverside Maratha fort, woven sarees & boat sunsets.", "Maheshwar"),
        NearbyAttraction("Ujjain Mahakaleshwar", "Twin Jyotirlinga", "140 km", "Combine both MP Jyotirlingas in one seamless spiritual circuit.", "Mahakaleshwar_Jyotirlinga"),
      ),
    "prayagraj" to
      listOf(
        NearbyAttraction("Triveni Sangam Boat", "Holy Confluence", "5 km", "Wooden boat ride to the meeting point of Ganga, Yamuna & Saraswati.", "Triveni_Sangam"),
        NearbyAttraction("Bade Hanuman Temple", "Reclining Shrine", "4.5 km", "Unique reclining Hanuman Ji shrine right next to Sangam Fort.", "Allahabad_Fort"),
        NearbyAttraction("Anand Bhavan", "Heritage Museum", "3 km", "Preserved colonial estate gardens and Indian freedom movement museum.", "Anand_Bhavan"),
        NearbyAttraction("Khusro Bagh", "Mughal Gardens", "2 km", "Intricate carved sandstone tombs set inside tranquil guava orchards.", "Khusro_Bagh"),
      ),
    "chitrakoot" to
      listOf(
        NearbyAttraction("Ramghat Mandakini", "Evening Aarti", "0.5 km", "Peaceful stepped river ghats glowing with dusk lamps and boat rides.", "Chitrakoot,_Madhya_Pradesh"),
        NearbyAttraction("Kamadgiri Parikrama", "Sacred Hill", "2 km", "Forested 5 km devotional walk circling the revered Kamadgiri hill.", "Chitrakoot,_Madhya_Pradesh"),
        NearbyAttraction("Gupt Godavari Caves", "Stream Caves", "18 km", "Twin limestone hill caves where a clear stream flows across stone.", "Chitrakoot,_Madhya_Pradesh"),
      ),
    "deoghar" to
      listOf(
        NearbyAttraction("Trikut Parvat Ropeway", "3-Peak Hill", "16 km", "Scenic hills & rock-cut caves famous for sunrise panoramas.", "Trikut_Hill"),
        NearbyAttraction("Naulakha Mandir", "Marble Temple", "2 km", "146-foot Radha-Krishna temple modeled after Belur Math.", "Naulakha_Mandir"),
        NearbyAttraction("Tapovan Caves & Hills", "Meditation Caves", "10 km", "Quiet forest hill shrines and ancient sage meditation caverns.", "Deoghar"),
      ),
    "kamakhya" to
      listOf(
        NearbyAttraction("Umananda Peacock Island", "River Island", "6 km", "World's smallest inhabited river island reached by Brahmaputra ferry.", "Umananda_Island"),
        NearbyAttraction("Brahmaputra Riverfront", "Sunset Cruise", "5 km", "Golden river breezes and evening ferry views along Guwahati ghats.", "Brahmaputra_River"),
        NearbyAttraction("Pobitora Wildlife Sanctuary", "Rhino Grasslands", "48 km", "Closest one-horned rhino jeep safari just 1.5 hours from Guwahati.", "Pobitora_Wildlife_Sanctuary"),
      ),
    "ajmer" to
      listOf(
        NearbyAttraction("Ana Sagar Lake", "Sunset Promenade", "2 km", "Marble Baradari pavilions reflecting glowing twilight skies.", "Ana_Sagar_Lake"),
        NearbyAttraction("Adhai Din Ka Jhonpra", "Indo-Islamic Arches", "0.6 km", "Intricately carved 12th-century yellow sandstone colonnade.", "Adhai_Din_Ka_Jhonpra"),
        NearbyAttraction("Pushkar Lake & Temples", "15 km Away", "15 km", "Cross Nag Pahar hill to reach Pushkar's 52 serene marble ghats.", "Pushkar_Lake"),
      ),
    "mumbai" to
      listOf(
        NearbyAttraction("Gateway of India & Colaba", "Seafront Icon", "1 km", "Basalt arch overlooking Arabian Sea ferries and heritage cafes.", "Gateway_of_India"),
        NearbyAttraction("Elephanta Caves", "UNESCO Island", "11 km", "1-hour ferry ride to monumental 5th-century rock-cut Shiva sculptures.", "Elephanta_Caves"),
        NearbyAttraction("Bandra Bandstand & Sea Link", "Sunset Coast", "14 km", "Breezy oceanfront promenade framing the illuminated cable-stayed bridge.", "Bandra–Worli_Sea_Link"),
        NearbyAttraction("Siddhivinayak Temple", "Prabhadevi Shrine", "10 km", "Revered Lord Ganesha temple in the heart of Mumbai.", "Siddhivinayak_Temple,_Mumbai"),
      ),
    "bengaluru" to
      listOf(
        NearbyAttraction("Nandi Hills Sunrise", "Cloud Ridge", "60 km", "Iconic dawn drive above rolling clouds and Tipu's Drop cliffs.", "Nandi_Hills,_India"),
        NearbyAttraction("Lalbagh & Cubbon Park", "Glasshouse Gardens", "3 km", "Century-old rain trees, lotus ponds and Victorian glass conservatory.", "Lal_Bagh"),
        NearbyAttraction("Bengaluru Palace", "Tudor Heritage", "4 km", "Wood-carved royal courtyard inspired by Windsor Castle.", "Bangalore_Palace"),
        NearbyAttraction("ISKCON Sri Radha Krishna", "Hilltop Temple", "8 km", "Peaceful Rajajinagar granite temple with golden kalashas.", "ISKCON_Temple_Bangalore"),
      ),
    "kolkata" to
      listOf(
        NearbyAttraction("Victoria Memorial", "White Marble", "1 km", "Grand Makrana marble domes set inside lush central Maidan gardens.", "Victoria_Memorial,_Kolkata"),
        NearbyAttraction("Howrah Bridge & Prinsep Ghat", "Hooghly Twilight", "4 km", "Palladian riverside pavilion and classic wooden boat sunset views.", "Howrah_Bridge"),
        NearbyAttraction("Dakshineswar & Belur Math", "Sacred Ferry", "14 km", "Iconic riverside Kali shrine linked by boat to tranquil Belur Math.", "Dakshineswar_Kali_Temple"),
      ),
    "chandigarh" to
      listOf(
        NearbyAttraction("Rock Garden of Chandigarh", "Sculpture Maze", "2 km", "Nek Chand's whimsical courtyards, waterfalls & mosaic art.", "Rock_Garden_of_Chandigarh"),
        NearbyAttraction("Sukhna Lake", "Shivalik Dawn", "3 km", "Calm reservoir promenade for sunrise walks and paddle boating.", "Sukhna_Lake"),
        NearbyAttraction("Morni Hills & Pinjore", "Mughal Gardens", "22 km", "Terraced 17th-century Yadavindra Gardens & nearby pine ridges.", "Yadavindra_Gardens"),
      ),
    "lucknow" to
      listOf(
        NearbyAttraction("Bara Imambara & Rumi Gate", "Nawabi Marvel", "1 km", "Unsupported vaulted hall, Bhool Bhulaiya labyrinth & ornate gateway.", "Bara_Imambara"),
        NearbyAttraction("Chota Imambara", "Chandelier Hall", "2 km", "Illuminated Husainabad courtyard with Belgian crystal chandeliers.", "Chota_Imambara"),
        NearbyAttraction("British Residency & Hazratganj", "Heritage Walk", "3 km", "Historic manicured ruins paired with classic evening Ganjing strolls.", "The_Residency,_Lucknow"),
      ),
    "indore" to
      listOf(
        NearbyAttraction("Sarafa Night Bazaar", "Midnight Food", "0.4 km", "Jewellery lanes turning into India's wildest late-night street food hub.", "Sarafa_Bazaar"),
        NearbyAttraction("Rajwada & Lal Bagh Palace", "Holkar Heritage", "1 km", "Seven-storey Maratha-Mughal facade and European marble interiors.", "Rajwada"),
        NearbyAttraction("Patalpani & Tincha Falls", "Monsoon Gorge", "35 km", "Dramatic 300-ft valley waterfall and scenic Malwa plateau cliffs.", "Patalpani_waterfall"),
      ),
    "ahmedabad" to
      listOf(
        NearbyAttraction("Sabarmati Ashram", "Gandhi Heritage", "5 km", "Tranquil riverfront cottages preserving India's freedom history.", "Sabarmati_Ashram"),
        NearbyAttraction("Adalaj Stepwell", "Carved Vav", "18 km", "Five-storey sandstone underground stepwell with intricate motifs.", "Adalaj_Stepwell"),
        NearbyAttraction("Sidi Saiyyed Mosque", "Stone Jaali", "2 km", "World-famous carved stone tree-of-life lattice windows.", "Sidi_Saiyyed_Mosque"),
      ),
    "pune" to
      listOf(
        NearbyAttraction("Sinhagad Hill Fort", "Sahyadri Trek", "30 km", "Misty cliff fortress famous for hot pithla-bhakri and sunrise winds.", "Sinhagad"),
        NearbyAttraction("Pawna Lake Camps", "Lakeside Stars", "55 km", "Calm Sahyadri reservoir framed by Lohagad & Tikona forts.", "Pawna_Lake"),
        NearbyAttraction("Shaniwar Wada & Dagdusheth", "Old Pune", "1 km", "Peshwa citadel gates steps from Pune's beloved Ganesha shrine.", "Shaniwar_Wada"),
      ),
    "dehradun" to
      listOf(
        NearbyAttraction("Forest Research Institute", "Greco-Roman Hall", "6 km", "Grand red-brick colonial forestry campus ringed by pine lawns.", "Forest_Research_Institute_(India)"),
        NearbyAttraction("Robber's Cave (Guchhupani)", "Stream Gorge", "8 km", "Cool narrow limestone river canyon you wade through barefoot.", "Robber%27s_Cave,_Dehradun"),
        NearbyAttraction("Mussoorie & Landour", "Queen of Hills", "34 km", "Scenic 1-hour hairpin climb to cedar ridges and old bakeries.", "Mussoorie"),
      ),
    "lansdowne" to
      listOf(
        NearbyAttraction("Tip-in-Top Viewpoint", "Himalayan Dawn", "1.5 km", "Pine ridge overlook facing Chaukhamba snow peaks.", "Lansdowne,_India"),
        NearbyAttraction("Bhulla Tal Lake", "Army-Maintained", "1 km", "Quiet tree-lined boating lake with wooden bamboo bridge.", "Lansdowne,_India"),
        NearbyAttraction("Tarkeshwar Mahadev", "Deodar Temple", "36 km", "Ancient Shiva temple surrounded by towering silent cedar woods.", "Tarkeshwar_Mahadev"),
      ),
    "ranikhet" to
      listOf(
        NearbyAttraction("Chaubatia Orchards & Golf", "Kumaon Greens", "6 km", "Asia's highest pine-ringed golf meadow and apple-peach gardens.", "Ranikhet"),
        NearbyAttraction("Kasar Devi Almora", "Crank's Ridge", "48 km", "Magnetic sunset hilltop temple famous for calm meditative views.", "Kasar_Devi"),
        NearbyAttraction("Jhula Devi Temple", "Bell Courtyard", "7 km", "Historic Durga shrine draped in thousands of brass bells.", "Ranikhet"),
      ),
    "chakrata" to
      listOf(
        NearbyAttraction("Tiger Falls", "312 ft Plunge", "20 km", "One of Uttarakhand's tallest direct plunge waterfalls with a cool pool.", "Tiger_Falls"),
        NearbyAttraction("Moila Top Bugyal", "Alpine Meadow", "16 km", "Easy 3 km deodar forest walk opening into a 360° snow-view meadow.", "Chakrata"),
        NearbyAttraction("Deoban Cedar Forest", "Birding Ridge", "14 km", "Dense high-altitude deodar canopy facing Himalayan glaciers.", "Chakrata"),
      ),
    "kullu" to
      listOf(
        NearbyAttraction("Naggar Castle", "Timber Heritage", "22 km", "15th-century kath-kuni stone-wood palace & Nicholas Roerich gallery.", "Naggar_Castle"),
        NearbyAttraction("Bijli Mahadev Temple", "Lightning Peak", "24 km", "Panoramic ridge temple overlooking both Beas and Parvati valleys.", "Bijli_Mahadev"),
        NearbyAttraction("Kasol & Manikaran", "Parvati Valley", "40 km", "Pine river cafes and natural boiling geothermal springs.", "Manikaran"),
      ),
    "visakhapatnam" to
      listOf(
        NearbyAttraction("Kailasagiri Hilltop", "Seafront Ropeway", "6 km", "Cable car overlook framing sweeping Bay of Bengal crescent bays.", "Kailasagiri"),
        NearbyAttraction("INS Kursura Submarine", "RK Beach Museum", "3 km", "Real decommissioned Indian Navy submarine preserved right on the sand.", "INS_Kursura_(S20)"),
        NearbyAttraction("Rushikonda & Bheemili", "Golden Coast", "15 km", "Blue-flag surf sands and scenic coastal drive past red sand dunes.", "Rushikonda_Beach"),
      ),
  )

internal const val MIN_NEARBY_VISIT_SPOTS = 5

internal fun curatedNearbyIds(): Set<String> = CURATED_NEARBY_BY_ID.keys

internal fun fallbackNearbyFor(dest: ExploreDestination): List<NearbyAttraction> {
  val reg = dest.region.lowercase()
  return when {
    "uttarakhand" in reg || "kumaon" in reg || "mussoorie" in reg ->
      listOf(
        NearbyAttraction("Rishikesh Ganga Bridges", "Adventure Hub", "Nearby", "Whitewater rafting & iconic Laxman Jhula riverfront.", "Rishikesh"),
        NearbyAttraction("Har Ki Pauri Haridwar", "Sacred Ghats", "Nearby", "Evening Maha Ganga Aarti lamps on the river steps.", "Har_Ki_Pauri"),
        NearbyAttraction("Nainital Emerald Lake", "Hill Lake", "Regional", "Crescent mountain lake & Snow View cable car.", "Nainital_Lake"),
        NearbyAttraction("Auli Himalayan Slopes", "Alpine Meadow", "Regional", "Cable car snow ridges facing Nanda Devi peak.", "Auli,_India"),
        NearbyAttraction("Jim Corbett Reserve", "Tiger Forest", "Regional", "Ramganga river grasslands & Bengal tiger safari zones.", "Jim_Corbett_National_Park"),
        NearbyAttraction("Tungnath Chopta Ridge", "Highest Shiva Shrine", "Regional", "Deodar meadow trek to Chandrashila sunrise summit.", "Tungnath"),
      )
    "himachal" in reg || "hp" in reg ->
      listOf(
        NearbyAttraction("Rohtang & Atal Tunnel", "High Mountain Pass", "Nearby", "Snow walls & glacial valley vistas above Manali.", "Atal_Tunnel"),
        NearbyAttraction("Key Monastery Spiti", "Himalayan Gompa", "Regional", "Whitewashed high-altitude monastery above Spiti river.", "Key_Monastery"),
        NearbyAttraction("Tirthan Valley", "Pine River", "Regional", "Crystal trout streams & Great Himalayan National Park.", "Tirthan_River"),
        NearbyAttraction("Solang Valley", "Snow Playground", "Regional", "Alpine gondola views, paragliding & cedar slopes.", "Solang_Valley"),
        NearbyAttraction("Bir Billing Ridge", "Paragliding Hub", "Regional", "World-famous Himalayan thermal ridge & Tibetan cafes.", "Bir,_Himachal_Pradesh"),
        NearbyAttraction("Chandra Taal Lake", "Crescent Lake", "Regional", "High-altitude turquoise glacial mirror in Lahaul.", "Chandra_Taal"),
      )
    "ladakh" in reg || "kashmir" in reg || "jammu" in reg ->
      listOf(
        NearbyAttraction("Pangong Tso", "Alpine Lake", "Nearby", "4,350m colour-shifting Himalayan turquoise lake.", "Pangong_Tso"),
        NearbyAttraction("Nubra Sand Dunes", "Cold Desert", "Nearby", "Bactrian camel dunes framed by snow ridges.", "Nubra_Valley"),
        NearbyAttraction("Dal Lake Houseboats", "Kashmir Lake", "Regional", "Iconic wooden shikaras & lotus gardens.", "Dal_Lake"),
        NearbyAttraction("Thiksey Monastery", "Hilltop Gompa", "Regional", "12-storey Indus Valley Tibetan monastery complex.", "Thiksey_Monastery"),
        NearbyAttraction("Gulmarg Gondola", "Snow Peaks", "Regional", "Apharwat alpine ski ridge & pine meadows.", "Gulmarg"),
        NearbyAttraction("Shanti Stupa Leh", "Sunset Dome", "Regional", "White hilltop peace pagoda overlooking Leh valley.", "Shanti_Stupa,_Ladakh"),
      )
    "rajasthan" in reg ->
      listOf(
        NearbyAttraction("Amer Fort Jaipur", "Rajput Citadel", "Regional", "Mirror Palace & hillside sandstone ramparts.", "Amber_Fort"),
        NearbyAttraction("Lake Pichola Udaipur", "Lake Palace", "Regional", "Sunset island boat rides under Aravalli ridges.", "Lake_Pichola"),
        NearbyAttraction("Mehrangarh Fort Jodhpur", "Cliff Fortress", "Regional", "Towering citadel above indigo old-town lanes.", "Mehrangarh"),
        NearbyAttraction("Hawa Mahal Jaipur", "Palace of Winds", "Regional", "953 pink sandstone lattice jharokhas in Pink City.", "Hawa_Mahal"),
        NearbyAttraction("Chittorgarh Fort", "UNESCO Citadel", "Regional", "Victory Tower, Padmini Palace & massive hilltop gates.", "Chittor_Fort"),
        NearbyAttraction("Ranthambore Fort & Park", "Tiger Reserve", "Regional", "Lake-ringed ancient ruins & Bengal tiger safaris.", "Ranthambore_National_Park"),
      )
    "kerala" in reg ->
      listOf(
        NearbyAttraction("Munnar Tea Estates", "Mist Hills", "Regional", "Rolling green slopes & Anamudi shola clouds.", "Munnar"),
        NearbyAttraction("Alleppey Backwaters", "Houseboats", "Regional", "Calm coconut-lined lagoons & Kettuvallam boats.", "Vembanad"),
        NearbyAttraction("Varkala Laterite Cliffs", "Red Sea Cliffs", "Regional", "Cliffside ocean cafes above Arabian surf.", "Varkala"),
        NearbyAttraction("Athirappilly Waterfalls", "Rainforest Cascade", "Regional", "Roaring 80-foot Sholayar river waterfall in Western Ghats.", "Athirappilly_Falls"),
        NearbyAttraction("Fort Kochi Heritage", "Harbour Quarter", "Regional", "Chinese fishing nets, spice warehouses & art lanes.", "Fort_Kochi"),
        NearbyAttraction("Periyar Wildlife Lake", "Elephant Reserve", "Regional", "Cardamom hill sanctuary & forested lake boat rides.", "Periyar_National_Park"),
      )
    "goa" in reg || "maharashtra" in reg || "karnataka" in reg ->
      listOf(
        NearbyAttraction("Dudhsagar Falls", "4-Tier Cascade", "Regional", "Soaring jungle waterfall on Goa-Karnataka border.", "Dudhsagar_Falls"),
        NearbyAttraction("Gokarna Om Beach", "Cliff Coves", "Regional", "Scenic headland trek connecting crescent beaches.", "Gokarna,_Karnataka"),
        NearbyAttraction("Hampi Stone Chariot", "UNESCO Ruins", "Regional", "Ancient boulders & Vijayanagara stone temples.", "Vittala_Temple"),
        NearbyAttraction("Ajanta & Ellora Caves", "UNESCO Rock-Cut", "Regional", "Monolithic Kailasa temple & Buddhist fresco caves.", "Ellora_Caves"),
        NearbyAttraction("Jog Falls", "Plunge Waterfall", "Regional", "Four dramatic Sharavathi forest cascades in Malnad.", "Jog_Falls"),
        NearbyAttraction("Mysore Palace", "Royal Heritage", "Regional", "Illuminated Indo-Saracenic domes & carved courtyards.", "Mysore_Palace"),
      )
    "meghalaya" in reg || "arunachal" in reg || "assam" in reg || "sikkim" in reg || "tripura" in reg || "nagaland" in reg || "manipur" in reg || "mizoram" in reg ->
      listOf(
        NearbyAttraction("Dawki Umngot River", "Glass Water", "Regional", "Crystal-clear turquoise border river boats.", "Dawki"),
        NearbyAttraction("Nohkalikai Falls", "340m Plunge", "Regional", "India's tallest plunge waterfall in Cherrapunji.", "Nohkalikai_Falls"),
        NearbyAttraction("Tsomgo Glacial Lake", "Alpine Lake", "Regional", "Sacred snow-rimmed Sikkim border lake.", "Lake_Tsomgo"),
        NearbyAttraction("Kaziranga Grasslands", "UNESCO Rhino Park", "Regional", "One-horned rhino wetlands along the Brahmaputra.", "Kaziranga_National_Park"),
        NearbyAttraction("Loktak Floating Lake", "Phumdi Sanctuary", "Regional", "World's only floating national park in Manipur.", "Loktak_Lake"),
        NearbyAttraction("Tawang Monastery", "Himalayan Gompa", "Regional", "India's largest monastery framed by snow peaks.", "Tawang_Monastery"),
      )
    "tamil nadu" in reg || "puducherry" in reg || "andhra" in reg || "telangana" in reg ->
      listOf(
        NearbyAttraction("Mahabalipuram Shore", "UNESCO Shrines", "Regional", "Wave-kissed coastal Pallava granite monuments.", "Mamallapuram"),
        NearbyAttraction("Ooty Nilgiri Peaks", "Hill Station", "Regional", "Toy train curves & cool Nilgiri tea estates.", "Ooty"),
        NearbyAttraction("Pondicherry Promenade", "Heritage Coast", "Regional", "Quiet seaside boulevard & pastel French quarters.", "Pondicherry"),
        NearbyAttraction("Brihadeeswarar Temple", "UNESCO Chola Marvel", "Regional", "1,000-year granite vimana tower in Thanjavur.", "Brihadisvara_Temple"),
        NearbyAttraction("Charminar & Golconda", "Deccan Citadel", "Regional", "Acoustic hilltop fortress & historic Hyderabad arches.", "Golconda"),
        NearbyAttraction("Gandikota Red Canyon", "Grand Gorge", "Regional", "Dramatic Pennar river red sandstone cliffs.", "Gandikota"),
      )
    "gujarat" in reg || "daman" in reg || "diu" in reg || "silvassa" in reg || "dadra" in reg ->
      listOf(
        NearbyAttraction("Rann of Kutch Salt Desert", "White Salt Horizon", "Regional", "Moonlit desert flats and artisan handicraft villages.", "Rann_of_Kutch"),
        NearbyAttraction("Gir National Park", "Asiatic Lion Sanctuary", "Regional", "Only natural sanctuary for wild Asiatic lions.", "Gir_National_Park"),
        NearbyAttraction("Rani ki Vav Patan", "UNESCO Stepwell", "Regional", "Seven-storey carved sandstone underground water monument.", "Rani_ki_vav"),
        NearbyAttraction("Modhera Sun Temple", "Solar Architecture", "Regional", "11th-century stepped Surya Kund & sculpted pillars.", "Sun_Temple,_Modhera"),
        NearbyAttraction("Statue of Unity Kevadia", "Riverfront Landmark", "Regional", "World's tallest statue overlooking Narmada dam.", "Statue_of_Unity"),
        NearbyAttraction("Somnath Sea Shrine", "Shore Jyotirlinga", "Regional", "Majestic sandstone shrine overlooking Arabian Sea.", "Somnath_temple"),
      )
    "madhya pradesh" in reg || "chhattisgarh" in reg ->
      listOf(
        NearbyAttraction("Sanchi Great Stupa", "UNESCO Heritage", "Regional", "3rd-century BCE hilltop Buddhist stone stupas.", "Sanchi"),
        NearbyAttraction("Bhimbetka Rock Shelters", "Prehistoric Art", "Regional", "Ancient Vindhya sandstone caves with painted galleries.", "Bhimbetka_rock_shelters"),
        NearbyAttraction("Pachmarhi Satpura Hills", "Forest Waterfalls", "Regional", "Cooling cliff plateaus and sandstone canyon falls.", "Pachmarhi"),
        NearbyAttraction("Khajuraho Temples", "UNESCO Sculptures", "Regional", "10th-century Chandela sandstone temple spires.", "Khajuraho_Group_of_Monuments"),
        NearbyAttraction("Bhedaghat Marble Rocks", "Narmada Gorge", "Regional", "Towering white marble cliffs & Dhuandhar waterfall.", "Bhedaghat"),
        NearbyAttraction("Chitrakote Waterfalls", "Horseshoe Falls", "Regional", "India's widest waterfall on Indravati River.", "Chitrakote_Falls"),
      )
    "bihar" in reg || "jharkhand" in reg || "odisha" in reg || "west bengal" in reg ->
      listOf(
        NearbyAttraction("Nalanda University Ruins", "UNESCO Heritage", "Regional", "Red-brick 5th-century ancient monastic university gardens.", "Nalanda"),
        NearbyAttraction("Konark Sun Temple", "UNESCO Chariot", "Regional", "13th-century stone sun chariot & carved wheels.", "Konark_Sun_Temple"),
        NearbyAttraction("Mahabodhi Temple Bodh Gaya", "Sacred Shrine", "Regional", "UNESCO enlightenment sanctuary & sacred Bodhi Tree.", "Mahabodhi_Temple"),
        NearbyAttraction("Chilika Lagoon", "Dolphin Sanctuary", "Regional", "Asia's largest brackish lagoon & migratory birds.", "Chilika_Lake"),
        NearbyAttraction("Darjeeling Batasia Loop", "Himalayan Views", "Regional", "Toy train curves facing Kanchenjunga snow wall.", "Darjeeling"),
        NearbyAttraction("Victoria Memorial Kolkata", "Marble Heritage", "Regional", "White Makrana marble dome & manicured gardens.", "Victoria_Memorial,_Kolkata"),
      )
    "uttar pradesh" in reg || "delhi" in reg || "haryana" in reg || "punjab" in reg || "chandigarh" in reg ->
      listOf(
        NearbyAttraction("Taj Mahal Agra", "UNESCO Wonder", "Regional", "Ivory-white marble mausoleum on the Yamuna bank.", "Taj_Mahal"),
        NearbyAttraction("Fatehpur Sikri Citadel", "UNESCO Mughal City", "Regional", "Red sandstone Buland Darwaza & Panch Mahal courts.", "Fatehpur_Sikri"),
        NearbyAttraction("Sarnath Dhamek Stupa", "Buddhist Heritage", "Regional", "Ancient brick stupa & tranquil monastery gardens.", "Sarnath"),
        NearbyAttraction("Qutub Minar Delhi", "UNESCO Minaret", "Regional", "73m carved sandstone tower & historic Iron Pillar.", "Qutb_Minar"),
        NearbyAttraction("Golden Temple Amritsar", "Sacred Sarovar", "Regional", "Shimmering gilded Harmandir Sahib & peaceful parikrama.", "Golden_Temple"),
        NearbyAttraction("Bara Imambara Lucknow", "Nawabi Marvel", "Regional", "Vaulted Bhool Bhulaiya labyrinth & Rumi Darwaza.", "Bara_Imambara"),
      )
    dest.category == "Coast" ->
      listOf(
        NearbyAttraction("Radhanagar Beach", "Turquoise Bay", "Top Coastal Spot", "Powder-white sand & turquoise coral horizon.", "Radhanagar_Beach"),
        NearbyAttraction("Pondicherry Promenade", "Heritage Coast", "Top Coastal Spot", "Golden mustard French villas by the sea.", "Pondicherry"),
        NearbyAttraction("Varkala Cliff", "Ocean Viewpoint", "Top Coastal Spot", "Sweeping laterite cliffs overlooking sunset waves.", "Varkala"),
        NearbyAttraction("Dhanushkodi Sandbar", "Ocean Tip", "Top Coastal Spot", "Dramatic sea-flanked highway where two oceans meet.", "Dhanushkodi"),
        NearbyAttraction("Palolem Crescent Bay", "Calm Lagoon", "Top Coastal Spot", "Palm-fringed South Goa cove & kayak waters.", "Palolem_Beach"),
      )
    else ->
      listOf(
        NearbyAttraction("Taj Mahal Agra", "UNESCO Icon", "India Highlight", "World-famous ivory marble mausoleum on Yamuna river.", "Taj_Mahal"),
        NearbyAttraction("Hampi Heritage Ruins", "UNESCO Kingdom", "India Highlight", "Granite boulder landscapes & Vijayanagara temples.", "Hampi"),
        NearbyAttraction("Amer Fort Jaipur", "Hilltop Citadel", "India Highlight", "Aravalli Rajput palace courtyards & Sheesh Mahal.", "Amber_Fort"),
        NearbyAttraction("Pangong Tso Ladakh", "Himalayan Lake", "India Highlight", "High-altitude turquoise glacial mirror lake.", "Pangong_Tso"),
        NearbyAttraction("Munnar Tea Hills", "Western Ghats", "India Highlight", "Emerald misty tea plantations & mountain viewpoints.", "Munnar"),
      )
  }
}

val EXPLORE_CATEGORIES =
  listOf("All", "Spiritual", "Mountains", "Coast", "Heritage", "Adventure", "Offbeat", "Wildlife")

private fun dest(
  id: String,
  name: String,
  region: String,
  category: String,
  season: String,
  budget: String,
  highlight: String,
  cover: String,
  wiki: String,
  itinerary: List<String> = emptyList(),
  nearby: List<NearbyAttraction> = emptyList(),
) =
  ExploreDestination(
    id = id,
    name = name,
    region = region,
    category = category,
    bestSeason = season,
    budgetHint = budget,
    highlight = highlight,
    coverKey = cover,
    wikiTitle = wiki,
    itinerary = itinerary,
    nearbyPlaces = nearby,
  )

val EXPLORE_DESTINATIONS: List<ExploreDestination> =
  listOf(
    // Featured Spiritual & Heritage Icons
    dest(
      "haridwar",
      "Haridwar Ganga Aarti",
      "Uttarakhand",
      "Spiritual",
      "Oct – Apr",
      "₹5,500",
      "Sacred Har Ki Pauri ghats, evening Maha Ganga Aarti, Mansa Devi & Chandi Devi ropeways.",
      "hero",
      "Haridwar",
      listOf(
        "Day 1 • Relaxed Arrival & Ganga Aarti: Check into a ghat-side hotel, nap after travel, enjoy hot jalebi & kachori in Bara Bazar, and sit at Har Ki Pauri by 5:30 PM for the serene Maha Ganga Aarti.",
        "Day 2 • Easy Ropeway Views: Unhurried breakfast, take the Mansa Devi Udankhatola ropeway in cool morning air, rest at your hotel afternoon, and visit quiet Shantikunj gardens before sunset.",
        "Day 3 • Hill Shrine & Sacred Dip: Peaceful dawn dip at Brahma Kund, ropeway to Chandi Devi Temple atop Neel Parvat, traditional lunch thali at Chotiwala, and relaxed evening river walk.",
      ),
    ),
    dest(
      "varanasi",
      "Varanasi Ghats",
      "Uttar Pradesh",
      "Spiritual",
      "Nov – Mar",
      "₹7,000",
      "Dawn Ganges wooden boat rides, Dashashwamedh aarti, Kashi corridor & ancient kachori lanes.",
      "hero",
      "Varanasi",
      listOf(
        "Day 1 • Evening Boat & Aarti: Arrive comfortably, sip malaiyyo or kulhad chai, then watch Dashashwamedh Ghat Maha Aarti calmly from a wooden rowboat on the river.",
        "Day 2 • Sunrise Walk & Sarnath Peace: Drift along 84 ghats at sunrise, rest post-brunch, and take a slow afternoon ride to peaceful Sarnath Buddhist Stupa gardens.",
        "Day 3 • Slow Banaras Markets: Visit Kashi Vishwanath Corridor at relaxed mid-morning pace, taste famous Banarasi lassi, shop handloom silk, and enjoy sunset at Assi Ghat.",
      ),
    ),
    dest(
      "ayodhya",
      "Ayodhya Ram Janmabhoomi",
      "Uttar Pradesh",
      "Spiritual",
      "Oct – Mar",
      "₹6,000",
      "Grand Ram Mandir complex, Saryu river ghats evening lamps, and Hanumangarhi spires.",
      "hero",
      "Ayodhya",
      listOf(
        "Day 1 • Saryu Aarti Evening: Arrive and relax, take a peaceful twilight stroll along Ram Ki Paidi ghats, watch illuminated temple reflections, and enjoy evening Saryu Aarti.",
        "Day 2 • Calm Temple Darshan: Early unhurried darshan at Ram Mandir & Hanumangarhi, afternoon rest & Kanak Bhawan courtyards, followed by serene riverside tea.",
        "Day 3 • Heritage Walk & Departure: Morning stroll across Guptar Ghat gardens and local sweet stalls before a comfortable journey home.",
      ),
    ),
    dest(
      "mathura",
      "Mathura & Vrindavan",
      "Uttar Pradesh",
      "Spiritual",
      "Oct – Mar",
      "₹5,500",
      "Prem Mandir illuminated marble courtyards, Banke Bihari lanes, and Yamuna Vishram Ghat.",
      "hero",
      "Vrindavan",
    ),
    dest(
      "bodhgaya",
      "Bodh Gaya Mahabodhi",
      "Bihar",
      "Spiritual",
      "Oct – Mar",
      "₹6,500",
      "UNESCO Bodhi tree courtyard, 80-ft Great Buddha statue, and serene global monasteries.",
      "hero",
      "Bodh_Gaya",
    ),
    dest(
      "ujjain",
      "Ujjain Mahakaleshwar",
      "Madhya Pradesh",
      "Spiritual",
      "Oct – Mar",
      "₹6,500",
      "Sacred Jyotirlinga corridor, Shipra river Ram Ghat lamps, and Kal Bhairav heritage.",
      "hero",
      "Ujjain",
    ),
    dest(
      "somnath",
      "Somnath & Dwarka Coast",
      "Gujarat",
      "Spiritual",
      "Oct – Mar",
      "₹8,500",
      "Arabian Sea shore Jyotirlinga temple waves, Bhalka Tirth, and Dwarkadhish spires.",
      "coast",
      "Somnath_temple",
    ),
    dest(
      "pushkar",
      "Pushkar Lake & Aravallis",
      "Rajasthan",
      "Spiritual",
      "Oct – Mar",
      "₹6,500",
      "52 marble bathing ghats, Brahma Temple, camel dunes, and Savitri hill ropeway.",
      "hero",
      "Pushkar",
    ),
    dest(
      "kedarnath",
      "Kedarnath Dham",
      "Uttarakhand",
      "Spiritual",
      "May – Oct",
      "₹11,500",
      "High-altitude Himalayan Jyotirlinga, Gaurikund trek, and Mandakini valley snow peaks.",
      "mountains",
      "Kedarnath_Temple",
      listOf(
        "Day 1 • Haridwar/Rishikesh to Sonprayag: Scenic Alaknanda–Mandakini valley drive via Devprayag & Rudraprayag, overnight rest at Sitapur/Sonprayag.",
        "Day 2 • Gaurikund Trek & Evening Aarti: Start early for the 16 km Kedarnath trail (walk, pony, or heli), soak in Himalayan evening aarti and divine mountain silence.",
        "Day 3 • Morning Darshan & Bhairavnath: Early temple darshan, short walk to Bhairavnath shrine & Adi Shankaracharya Samadhi, then descend comfortably.",
      ),
    ),
    dest(
      "badrinath",
      "Badrinath Dham & Mana",
      "Uttarakhand",
      "Spiritual",
      "May – Nov",
      "₹10,500",
      "Sacred Char Dham Vishal Badri shrine, Tapt Kund hot spring, and India's first village Mana.",
      "mountains",
      "Badrinath_Temple",
    ),
    dest(
      "gangotri",
      "Gangotri & Yamunotri Dham",
      "Uttarakhand",
      "Spiritual",
      "May – Oct",
      "₹11,000",
      "Origin of the holy Ganga & Yamuna rivers, Harsil apple valleys, and cedar Himalayan temples.",
      "mountains",
      "Gangotri_Temple",
    ),
    dest(
      "vaishnodevi",
      "Vaishno Devi Katra",
      "Jammu & Kashmir",
      "Spiritual",
      "All Year",
      "₹7,500",
      "Sacred Trikuta Hills Bhawan yatra, Ardhkuwari cave, Bhairon ropeway, and devotional chanting.",
      "mountains",
      "Vaishno_Devi",
      listOf(
        "Day 1 • Katra Arrival & Yatra Start: Collect RFID yatra slip in Katra, freshen up, and begin the well-lit 13 km Tarakote Marg walk toward Bhawan.",
        "Day 2 • Bhawan Darshan & Bhairon Temple: Morning darshan inside the holy cave shrine, quick ropeway ride to Bhairon Nath temple, and relaxed descent back to Katra.",
        "Day 3 • Local Prasad & Rest: Shop dry-fruit prasad & Kashmiri walnuts in Katra bazaar before a smooth return journey.",
      ),
    ),
    dest(
      "amarnath",
      "Amarnath Cave Yatra",
      "Jammu & Kashmir",
      "Spiritual",
      "Jul – Aug",
      "₹14,000",
      "Sacred ice Shivlinga shrine nestled in high Kashmir Himalayas via Pahalgam or Baltal.",
      "mountains",
      "Amarnath_Temple",
    ),
    dest(
      "amritsar",
      "Amritsar Golden Temple",
      "Punjab",
      "Spiritual",
      "Oct – Mar",
      "₹6,500",
      "Glowing Sri Harmandir Sahib sarovar, world's largest langar, Jallianwala Bagh & Wagah parade.",
      "hero",
      "Golden_Temple",
      listOf(
        "Day 1 • Golden Temple Dusk & Langar: Walk around the illuminated Amrit Sarovar, experience peaceful kirtan & Guru Ka Langar, and taste kulchas in Heritage Street.",
        "Day 2 • Morning Palki & Wagah Border: Visit Jallianwala Bagh & Partition Museum, enjoy Amritsari lassi, and cheer at the Attari–Wagah sunset flag ceremony.",
        "Day 3 • Durgiana Temple & Bazaars: Calm morning visit to Durgiana Temple and phulkari shopping at Hall Bazaar.",
      ),
    ),
    dest(
      "khatushyam",
      "Khatu Shyam Ji & Salasar",
      "Rajasthan",
      "Spiritual",
      "Oct – Mar",
      "₹5,000",
      "Revered Shyam Baba marble shrine in Sikar, Shyam Kund, and nearby Salasar Balaji Dham.",
      "hero",
      "Khatu_Shyam_Temple",
    ),
    dest(
      "kainchidham",
      "Kainchi Dham Ashram",
      "Uttarakhand",
      "Spiritual",
      "Mar – Nov",
      "₹6,000",
      "Peaceful Neem Karoli Baba Himalayan ashram beside Kshipra river, paired with Bhimtal lakes.",
      "mountains",
      "Kainchi_Dham",
    ),
    dest(
      "tirupati",
      "Tirupati Balaji Tirumala",
      "Andhra Pradesh",
      "Spiritual",
      "Sep – Mar",
      "₹8,500",
      "Sacred Sri Venkateswara hilltop temple across Seshachalam seven hills and famed Tirupati laddu.",
      "hero",
      "Venkateswara_Temple,_Tirumala",
    ),
    dest(
      "shirdi",
      "Shirdi Sai Baba & Shani Shingnapur",
      "Maharashtra",
      "Spiritual",
      "Oct – Mar",
      "₹6,500",
      "Samadhi Mandir aartis, Dwarkamai sacred flame, Chavadi, and nearby Shani Shingnapur temple.",
      "hero",
      "Shirdi",
    ),
    dest(
      "nashik",
      "Nashik & Trimbakeshwar",
      "Maharashtra",
      "Spiritual",
      "Oct – Mar",
      "₹7,000",
      "Sacred Trimbakeshwar Jyotirlinga at Brahmagiri hills, Godavari Ramkund ghats, and Panchavati.",
      "hero",
      "Trimbakeshwar_Shiva_Temple",
    ),
    dest(
      "omkareshwar",
      "Omkareshwar Jyotirlinga",
      "Madhya Pradesh",
      "Spiritual",
      "Oct – Mar",
      "₹5,500",
      "Om-shaped Mandhata river island on the Narmada, Mamleshwar shrine, and peaceful ghat boats.",
      "hero",
      "Omkareshwar",
    ),
    dest(
      "prayagraj",
      "Prayagraj Triveni Sangam",
      "Uttar Pradesh",
      "Spiritual",
      "Oct – Mar",
      "₹5,500",
      "Sacred Ganga–Yamuna–Saraswati confluence boat rides, Bade Hanuman Temple, and Akbar Fort.",
      "hero",
      "Triveni_Sangam",
    ),
    dest(
      "chitrakoot",
      "Chitrakoot Ramghat",
      "Madhya Pradesh & UP",
      "Spiritual",
      "Oct – Mar",
      "₹5,000",
      "Mandakini river Ramghat evening aarti, Kamadgiri parikrama, and Gupt Godavari caves.",
      "hero",
      "Chitrakoot,_Madhya_Pradesh",
    ),
    dest(
      "deoghar",
      "Deoghar Baidyanath Dham",
      "Jharkhand",
      "Spiritual",
      "Oct – Mar",
      "₹6,000",
      "Sacred Baba Baidyanath Jyotirlinga & Shakti Peeth courtyard, Trikut hill ropeway, and Tapovan.",
      "hero",
      "Baidyanath_Temple",
    ),
    dest(
      "kamakhya",
      "Kamakhya Devi Guwahati",
      "Assam",
      "Spiritual",
      "Oct – Apr",
      "₹9,000",
      "Revered Nilachal Hill Shakti Peeth overlooking the Brahmaputra and Umananda river island.",
      "hero",
      "Kamakhya_Temple",
    ),
    dest(
      "ajmer",
      "Ajmer Sharif & Ana Sagar",
      "Rajasthan",
      "Spiritual",
      "Oct – Mar",
      "₹5,500",
      "Historic Sufi Dargah of Khwaja Moinuddin Chishti, soulful qawwali evenings, and Adhai Din Ka Jhonpra.",
      "hero",
      "Ajmer_Sharif_Dargah",
    ),
    dest(
      "mehandipur",
      "Mehandipur Balaji Dham",
      "Rajasthan",
      "Spiritual",
      "Oct – Mar",
      "₹4,500",
      "Famous Hanuman Ji shrine between Jaipur and Agra, paired with nearby Abhaneri Chand Baori stepwell.",
      "hero",
      "Mehandipur_Balaji_Temple",
    ),
    dest(
      "jwalaji",
      "Jwala Ji & Naina Devi Shakti Peeths",
      "Himachal Pradesh",
      "Spiritual",
      "Mar – Nov",
      "₹7,000",
      "Eternal natural blue flames of Jwala Devi, hilltop Naina Devi cable car, and Chintpurni yatra.",
      "mountains",
      "Jwalamukhi",
    ),
    dest(
      "srisailam",
      "Srisailam Mallikarjuna",
      "Andhra Pradesh",
      "Spiritual",
      "Oct – Mar",
      "₹6,500",
      "Rare Jyotirlinga & Shakti Peeth together inside lush Nallamala forest hills beside Krishna river.",
      "mountains",
      "Srisailam",
    ),
    dest(
      "bhimashankar",
      "Bhimashankar Jyotirlinga",
      "Maharashtra",
      "Spiritual",
      "Jul – Feb",
      "₹5,500",
      "Ancient Nagara-style Jyotirlinga nestled inside misty Sahyadri wildlife forest trails.",
      "mountains",
      "Bhimashankar_Temple",
    ),
    dest(
      "vindhyachal",
      "Vindhyachal Maa Vindhyavasini",
      "Uttar Pradesh",
      "Spiritual",
      "Oct – Mar",
      "₹4,500",
      "Sacred Trikona Parikrama linking Vindhyavasini, Kali Khoh, and Ashtabhuja temples by the Ganga.",
      "hero",
      "Vindhyachal",
    ),
    dest(
      "guruvayur",
      "Guruvayur Sri Krishna Temple",
      "Kerala",
      "Spiritual",
      "Oct – Mar",
      "₹7,500",
      "Dvarka of the South famous for traditional lamp lighting, Punnathur Kotta, and coastal breezes.",
      "hero",
      "Guruvayur_Temple",
    ),
    dest(
      "sabarimala",
      "Sabarimala Ayyappa Shrine",
      "Kerala",
      "Spiritual",
      "Nov – Jan",
      "₹8,500",
      "Sacred Western Ghats forest pilgrimage from Pamba river across lush Periyar hills.",
      "mountains",
      "Sabarimala",
    ),
    dest(
      "dakshineswar",
      "Dakshineswar & Belur Math",
      "West Bengal",
      "Spiritual",
      "Oct – Mar",
      "₹6,500",
      "Iconic Hooghly riverside Kali temple, serene Belur Math ferry ride, and historic Kalighat shrine.",
      "hero",
      "Dakshineswar_Kali_Temple",
    ),

    // Mountains & Hill Stations (North, South, East, West)
    dest(
      "manali",
      "Manali & Solang",
      "Himachal Pradesh",
      "Mountains",
      "Dec – Jun",
      "₹9,000",
      "Snowy Atal Tunnel gateway, Old Manali riverside pine cafes, and Solang valley meadows.",
      "mountains",
      "Manali,_Himachal_Pradesh",
      listOf(
        "Day 1 • Chill Old Manali Evening: Drop bags at a pine-view stay, stroll along Manalsu river, walk cedar trails to Hidimba Devi Temple, and unwind over live acoustic music & trout at an Old Manali cafe.",
        "Day 2 • Solang & Atal Tunnel Pace: Leave post-breakfast for scenic Solang Valley meadows and drive smoothly through Atal Tunnel to Sissu waterfall with relaxed photography stops.",
        "Day 3 • Slow Café & Hot Springs: Unhurried morning by Beas river, soak in Vashisht natural hot springs, browse Mall Road woollens, and enjoy a cozy mountain dinner.",
      ),
    ),
    dest("srinagar", "Srinagar & Dal Lake", "Kashmir", "Mountains", "Apr – Nov", "₹14,500", "Wooden shikara cruises, Chinar Mughal gardens, and sunset houseboat stays.", "mountains", "Srinagar"),
    dest("pahalgam", "Pahalgam Lidder Valley", "Kashmir", "Mountains", "Apr – Oct", "₹15,000", "Betaab pine meadows, emerald Lidder riverside walks, and Aru pony trails.", "mountains", "Pahalgam"),
    dest("gulmarg", "Gulmarg Gondola", "Kashmir", "Mountains", "Dec – Apr", "₹19,000", "Powder ski slopes, Apharwat ridge cable car, and pine meadows.", "mountains", "Gulmarg"),
    dest("sonamarg", "Sonamarg Glaciers", "Kashmir", "Mountains", "May – Oct", "₹15,000", "Thajiwas glacier trails and emerald Sindh river meadows.", "mountains", "Sonamarg"),
    dest(
      "leh",
      "Leh & Nubra Valley",
      "Ladakh",
      "Mountains",
      "Jun – Sep",
      "₹18,500",
      "Khardung La pass, Hunder silver sand dunes, and turquoise Pangong waters.",
      "mountains",
      "Leh",
      listOf(
        "Day 1 • Calm Acclimatization: Complete rest with warm butter tea & ginger soup, short sunset drive to Shanti Stupa, and quiet Leh market dinner.",
        "Day 2 • Monastery & Confluence Loop: Leisurely morning visiting 12-storey Thiksey Monastery, Hall of Fame, and Indus–Zanskar Sangam viewpoint.",
        "Day 3 • Nubra Valley Silver Dunes: Smooth drive over Khardung La to Diskit Monastery & relaxed sunset walk across Hunder white desert dunes.",
        "Day 4 • Turquoise Pangong Waters: Scenic Shayok river drive to Pangong Tso, peaceful lakeside stargazing overnight, and unhurried return.",
      ),
    ),
    dest("spiti", "Spiti Valley", "Himachal Pradesh", "Mountains", "May – Oct", "₹14,000", "High-altitude Key Gompa sunrise, Chicham sky bridge, and Chandratal camps.", "mountains", "Spiti_Valley"),
    dest("zanskar", "Zanskar Padum", "Ladakh", "Mountains", "Jul – Sep", "₹22,000", "Shingo La pass expedition and Drang-Drung glacier overlooks.", "mountains", "Zanskar"),
    dest("shimla", "Shimla & Kufri Ridge", "Himachal Pradesh", "Mountains", "Mar – Jun", "₹8,000", "UNESCO Kalka–Shimla Toy Train curves, Mall Road promenade, and cedar Jakhoo trails.", "mountains", "Shimla"),
    dest("dalhousie", "Dalhousie & Khajjiar", "Himachal Pradesh", "Mountains", "Mar – Nov", "₹8,500", "Mini-Switzerland green saucer meadow, Dainkund pine ridge, and colonial cottages.", "mountains", "Dalhousie,_India"),
    dest("mcleod", "McLeod Ganj & Dharamshala", "Himachal Pradesh", "Mountains", "Mar – Jun", "₹7,500", "Tibetan monastery courtyards, Bhagsu falls cafe terraces, and Dhauladhar sunsets.", "mountains", "McLeod_Ganj"),
    dest("kasol", "Kasol & Tosh", "Parvati Valley, HP", "Mountains", "Mar – Nov", "₹6,500", "Chalal pine river trails, Manikaran hot springs, and wooden village balconies.", "mountains", "Kasol"),
    dest("tirthan", "Tirthan Valley & Jibhi", "Himachal Pradesh", "Mountains", "Mar – Jun", "₹8,000", "Crystal trout streams, Chehni Kothi stone towers, and cozy treehouses.", "mountains", "Tirthan_River"),
    dest("kasauli", "Kasauli Pine Walk", "Himachal Pradesh", "Mountains", "Mar – Nov", "₹7,000", "Gilbert sunset trail, quiet Gilbert pines, and heritage bakery verandas.", "mountains", "Kasauli"),
    dest("kalpa", "Kalpa & Kinnaur", "Himachal Pradesh", "Mountains", "Apr – Oct", "₹10,500", "Apple orchards facing dramatic Kinner Kailash massif cliff walls.", "mountains", "Kalpa,_Himachal_Pradesh"),
    dest("nainital", "Nainital & Bhimtal", "Uttarakhand", "Mountains", "Mar – Jun", "₹7,500", "Emerald lake boating, Snow View cable car, and peaceful Pangot bird forests.", "mountains", "Nainital"),
    dest("mussoorie", "Mussoorie & Landour", "Uttarakhand", "Mountains", "Feb – Jun", "₹7,500", "Quiet cedar Lal Tibba walks, heritage bakeries, and Camel's Back sunsets.", "mountains", "Mussoorie"),
    dest("chopta", "Chopta & Tungnath", "Uttarakhand", "Mountains", "Mar – Jun", "₹7,500", "Bugyal alpine meadows and sunrise ridge views from Chandrashila peak.", "mountains", "Chopta"),
    dest("auli", "Auli Ski Bowl", "Uttarakhand", "Mountains", "Dec – Mar", "₹11,500", "Nanda Devi panoramic amphitheatre and Joshimath ropeway rides.", "mountains", "Auli"),
    dest("binsar", "Binsar Oak Sanctuary", "Kumaon, UK", "Mountains", "Oct – Apr", "₹8,500", "Forest Zero Point lookout facing 300 km of Himalayan peaks.", "mountains", "Binsar_Wildlife_Sanctuary"),
    dest("mukteshwar", "Mukteshwar Fruit Orchards", "Uttarakhand", "Mountains", "Mar – Nov", "₹7,500", "Chauli Ki Jali cliff views, peach farms, and starry silent homestays.", "mountains", "Mukteshwar"),
    dest("munnar", "Munnar Tea Hills", "Kerala", "Mountains", "Sep – Mar", "₹9,500", "Rolling emerald tea plantations, Eravikulam sholas, and misty valleys.", "mountains", "Munnar"),
    dest("coorg", "Coorg Coffee Estates", "Karnataka", "Mountains", "Oct – Mar", "₹8,500", "Spice trails, Abbey Falls mist, and warm Kodava courtyard villas.", "mountains", "Kodagu_district"),
    dest("ooty", "Ooty & Coonoor", "Tamil Nadu", "Mountains", "Oct – May", "₹8,500", "Nilgiri blue Toy Train curves, Doddabetta mists, and botanical lakes.", "mountains", "Ooty"),
    dest("kodaikanal", "Kodaikanal Pine Mist", "Tamil Nadu", "Mountains", "Sep – May", "₹8,500", "Star-shaped lake cycling, Coaker's cliff walk, and shola forest fog.", "mountains", "Kodaikanal"),
    dest("chikmagalur", "Chikmagalur Mullayanagiri", "Karnataka", "Mountains", "Sep – Feb", "₹7,500", "Mist-drenched Western Ghats peaks and coffee estate bungalows.", "mountains", "Chikmagalur"),
    dest("gangtok", "Gangtok & Tsomgo", "Sikkim", "Mountains", "Mar – Jun", "₹13,000", "Cable car views over Kanchenjunga, glacial lakes, and Rumtek monastery.", "mountains", "Gangtok"),
    dest("darjeeling", "Darjeeling Ridge", "West Bengal", "Mountains", "Mar – May", "₹9,500", "Himalayan Toy Train heritage rides, Tiger Hill dawn, and single-estate tea.", "mountains", "Darjeeling"),
    dest("shillong", "Shillong & Laitlum", "Meghalaya", "Mountains", "Sep – May", "₹11,000", "Laitlum canyon clouds, live music cafes, and Umiam lakefront.", "mountains", "Shillong"),
    dest("tawang", "Tawang Pass", "Arunachal Pradesh", "Mountains", "Mar – Oct", "₹17,500", "Sela Pass snow walls, Madhuri Lake, and India's largest monastery.", "mountains", "Tawang"),
    dest("mahabaleshwar", "Mahabaleshwar Strawberry Hills", "Maharashtra", "Mountains", "Oct – Jun", "₹7,000", "Arthur's Seat valley cliffs, strawberry farms, and quiet Venna boating.", "mountains", "Mahabaleshwar"),
    dest("lonavala", "Lonavala & Karla Hills", "Maharashtra", "Mountains", "Jul – Feb", "₹5,500", "Monsoon Bhushi cascades, Tiger Point clouds, and Rajmachi ridges.", "mountains", "Lonavala"),
    dest("pachmarhi", "Pachmarhi Satpura Queen", "Madhya Pradesh", "Mountains", "Oct – Jun", "₹7,500", "Bee Falls swimming pools, Pandav caves, and Dhoopgarh plateau sunsets.", "mountains", "Pachmarhi"),
    dest("mountabu", "Mount Abu Nakki Lake", "Rajasthan", "Mountains", "Oct – Mar", "₹7,000", "Intricate marble Dilwara temples, Guru Shikhar peak, and sunset rock.", "mountains", "Mount_Abu"),
    dest("araku", "Araku Coffee Valley", "Andhra Pradesh", "Mountains", "Oct – Mar", "₹6,500", "Glass-roofed train tunnels, Borra limestone caves, and tribal coffee.", "mountains", "Araku_Valley"),
    dest("dehradun", "Dehradun & Robber's Cave", "Uttarakhand", "Mountains", "All Year", "₹6,500", "FRI colonial gardens, Sahastradhara springs, Mindrolling monastery & hillside cafes.", "mountains", "Dehradun"),
    dest("lansdowne", "Lansdowne Quiet Pines", "Uttarakhand", "Mountains", "Mar – Nov", "₹6,000", "Peaceful Garhwal cantonment town, Bhulla Tal lake boating, and Tip-in-Top sunsets.", "mountains", "Lansdowne,_India"),
    dest("ranikhet", "Ranikhet & Almora Ridge", "Uttarakhand", "Mountains", "Mar – Nov", "₹7,000", "Kumaon golf meadows, Kasar Devi sunset energy ridge, and Jhula Devi bells.", "mountains", "Ranikhet"),
    dest("chakrata", "Chakrata Tiger Falls", "Uttarakhand", "Mountains", "Mar – Nov", "₹6,500", "Quiet deodar forests, Tiger Falls pool, Moila Top bugyal meadow, and Chilmiri sunsets.", "mountains", "Chakrata"),
    dest("kullu", "Kullu Valley & Naggar Castle", "Himachal Pradesh", "Mountains", "Mar – Nov", "₹7,500", "Beas river rafting, wooden Naggar Castle views, Bijli Mahadev ridge, and apple trails.", "mountains", "Kullu"),
    dest("prasharlake", "Prashar Lake Alpine Bowl", "Mandi, HP", "Mountains", "Apr – Nov", "₹6,500", "Floating-island Himalayan lake, 14th-century wooden pagoda temple, and 180° snow views.", "mountains", "Prashar_Lake"),
    dest("panchgani", "Panchgani Table Land", "Maharashtra", "Mountains", "Oct – May", "₹6,500", "Asia's second-longest volcanic mountain plateau, Sydney Point cliffs & Mapro berry gardens.", "mountains", "Panchgani"),
    dest("saputara", "Saputara Dang Hills", "Gujarat", "Mountains", "Jul – Feb", "₹6,000", "Gujarat's misty Sahyadri hill lake, sunset cable car, and Gira monsoon waterfalls.", "mountains", "Saputara"),
    dest("yercaud", "Yercaud Emerald Coffee Hills", "Tamil Nadu", "Mountains", "Oct – Jun", "₹6,500", "20-hairpin Shevaroy drive, Pagoda Point mists, Emerald Lake, and pepper estates.", "mountains", "Yercaud"),

    // Coast & Islands (West, East, Andamans, Lakshadweep)
    dest(
      "northgoa",
      "North Goa Beaches",
      "Goa",
      "Coast",
      "Nov – Mar",
      "₹10,500",
      "Chapora red sunset cliff, Vagator cafes, Arambol sweet lake & Fontainhas lanes.",
      "coast",
      "Arambol",
      listOf(
        "Day 1 • Fontainhas & Sunset Cliff: Check in calmly, wander Panjim's pastel Latin Quarter lanes, then watch sunset from Chapora Fort cliffs above Vagator beach.",
        "Day 2 • Beach Hopping at Leisure: Late brunch at an Assagao garden cafe, rent a scooter for Morjim & Ashwem unhurried swims, and evening live music in Arambol.",
        "Day 3 • Fort Aguada & Quiet Bay: Morning coffee overlooking Sinquerim sea, soak in Fort Aguada sea breeze, seafood thali lunch, and relaxed night market walk.",
      ),
    ),
    dest("southgoa", "South Goa Palolem & Cola", "Goa", "Coast", "Nov – Mar", "₹11,000", "Calm palm bays at Agonda & Palolem, emerald Cola lagoon, and Cabo de Rama.", "coast", "Palolem_Beach"),
    dest("gokarna", "Gokarna Secret Coves", "Karnataka Coast", "Coast", "Oct – Mar", "₹8,500", "Cliffside beach trail linking Kudle, Om, Half Moon, and Paradise coves.", "coast", "Gokarna,_Karnataka"),
    dest("varkala", "Varkala Red Cliffs", "Kerala Coast", "Coast", "Nov – Feb", "₹10,500", "Laterite cliffside cafes, calm morning surf, and Munroe mangrove backwaters.", "coast", "Varkala"),
    dest("alleppey", "Alleppey Backwaters", "Kerala", "Coast", "Sep – Mar", "₹11,000", "Private kettuvallam houseboats and Marari sunset fishing shores.", "coast", "Alappuzha"),
    dest("kochi", "Fort Kochi Heritage", "Kerala Coast", "Coast", "Oct – Mar", "₹8,500", "Iconic Chinese fishing nets, Jew Town spice alleys, and seaside art cafes.", "coast", "Fort_Kochi"),
    dest("kovalam", "Kovalam Lighthouse", "Kerala", "Coast", "Nov – Mar", "₹9,500", "Candy-striped lighthouse cliff cove and calm coastal Ayurvedic stays.", "coast", "Kovalam"),
    dest("bekal", "Bekal Sea Fort", "North Kerala", "Coast", "Oct – Mar", "₹8,500", "Dramatic laterite coastal fort facing sweeping Arabian Sea surf.", "coast", "Bekal_Fort"),
    dest("pondicherry", "Pondicherry White Town", "Puducherry", "Coast", "Oct – Mar", "₹9,000", "Mustard French villas, seafront Promenade walks, and Auroville peace.", "coast", "Pondicherry"),
    dest("mahabalipuram", "Mahabalipuram Shore", "Tamil Nadu", "Coast", "Nov – Feb", "₹7,500", "Wave-kissed Pallava stone shrines and dawn beach bakeries.", "coast", "Mamallapuram"),
    dest("dhanushkodi", "Rameswaram & Dhanushkodi", "Tamil Nadu", "Coast", "Oct – Mar", "₹9,000", "Dramatic ocean spit road where Bay of Bengal meets Indian Ocean.", "coast", "Dhanushkodi"),
    dest("kanyakumari", "Kanyakumari Triveni", "Tamil Nadu", "Coast", "Oct – Mar", "₹7,000", "Vivekananda Rock memorial ferries and three-sea horizon moonrise.", "coast", "Kanyakumari"),
    dest("havelock", "Havelock Swaraj Dweep", "Andamans", "Coast", "Nov – Apr", "₹24,000", "Radhanagar turquoise crescent beach and Elephant Beach coral reefs.", "coast", "Havelock_Island"),
    dest("neil", "Neil Shaheed Dweep", "Andamans", "Coast", "Nov – Apr", "₹21,000", "Natural rock bridge arch, glass-bottom reefs, and calm sunset piers.", "coast", "Neil_Island"),
    dest("agatti", "Agatti Coral Lagoon", "Lakshadweep", "Coast", "Oct – May", "₹28,000", "Electric-blue shallow coral lagoons, sea turtles, and kayak strips.", "coast", "Agatti_Island"),
    dest("alibaug", "Alibaug & Mandwa Coast", "Maharashtra Coast", "Coast", "Oct – Mar", "₹6,000", "Ro-Ro ferry escapes from Mumbai, Kolaba sea fort, and Kashid sands.", "coast", "Alibag"),
    dest("tarkarli", "Tarkarli Backwaters", "Maharashtra Coast", "Coast", "Oct – Mar", "₹7,500", "Clear Konkan snorkelling waters and Sindhudurg sea fort ferries.", "coast", "Tarkarli"),
    dest("ganpatipule", "Ganpatipule Konkan Drive", "Maharashtra Coast", "Coast", "Oct – Feb", "₹6,500", "Scenic coastal Aare-Ware point and clean white crescent bays.", "coast", "Ganpatipule"),
    dest("diu", "Diu Coast & Fort", "Daman & Diu", "Coast", "Oct – Feb", "₹8,000", "Portuguese sea ramparts, Nagoa palm crescent, and Naida stone caves.", "coast", "Diu,_India"),
    dest("mandvi", "Mandvi Royal Coast", "Kutch, Gujarat", "Coast", "Nov – Feb", "₹8,000", "Vijay Vilas palace seafront, calm sands, and wooden dhow shipyards.", "coast", "Mandvi"),
    dest("puri", "Puri & Konark Marine", "Odisha Coast", "Coast", "Nov – Feb", "₹7,500", "Golden blue-flag shoreline, Konark Sun Wheel, and Chilika dolphins.", "coast", "Puri"),
    dest("karwar", "Karwar Devbagh", "Karnataka Coast", "Coast", "Oct – Mar", "₹7,500", "Kali river estuary meets calm island mangroves and dolphin bays.", "coast", "Karwar"),
    dest("digha", "Digha & Mandarmani Sands", "West Bengal Coast", "Coast", "Oct – Mar", "₹5,500", "Long golden Bay of Bengal shoreline, sunrise beach walks, and fresh coastal seafood.", "coast", "Mandarmani"),
    dest("visakhapatnam", "Visakhapatnam & Rushikonda", "Andhra Coast", "Coast", "Oct – Mar", "₹7,500", "Kailasagiri seafront ropeway, RK Beach submarine museum, and golden Rushikonda surf.", "coast", "Visakhapatnam"),

    // Heritage & Royal Cities
    dest(
      "udaipur",
      "Udaipur City of Lakes",
      "Rajasthan",
      "Heritage",
      "Oct – Mar",
      "₹11,000",
      "Pichola sunset boat cruises, haveli rooftops, and Sajjangarh hill sunsets.",
      "hero",
      "Udaipur",
      listOf(
        "Day 1 • Lakeside Rooftops & Pichola: Settle into a heritage haveli, relax with chai overlooking Pichola, and take a slow 5 PM sunset boat ride around Jag Mandir.",
        "Day 2 • Palace & Old City Leisure: Unhurried morning tour of City Palace & crystal gallery, afternoon nap, then drive up to Sajjangarh Monsoon Palace for golden skyline views.",
        "Day 3 • Quiet Fateh Sagar & Craft Walk: Easy stroll along Fateh Sagar promenade, Bagore Ki Haveli cultural folk evening, and relaxed dal-baati-churma farewell dinner.",
      ),
    ),
    dest(
      "jaipur",
      "Jaipur Pink City",
      "Rajasthan",
      "Heritage",
      "Oct – Mar",
      "₹9,500",
      "Amer Mirror Palace, Hawa Mahal sunrise facades, and twinkling Nahargarh dusk.",
      "hero",
      "Jaipur",
      listOf(
        "Day 1 • Pink Facades & Bazaars: Morning tea facing Hawa Mahal's 953 windows, unhurried Jantar Mantar & City Palace visit, and evening kulfi/lassi stroll at Johari Bazar.",
        "Day 2 • Amer Fort & Nahargarh Sunset: Relaxed visit to Sheesh Mahal & Panna Meena Kund stepwell, calm Jal Mahal photo stop, and golden sunset dinner atop Nahargarh Fort.",
        "Day 3 • Craft Gardens & Leisure: Morning coffee at Patrika Gate arches, block-printing studio visit, and unhurried evening departure.",
      ),
    ),
    dest("jaisalmer", "Jaisalmer Sonar Qila", "Rajasthan", "Heritage", "Nov – Feb", "₹10,500", "Living golden sandstone fort, starlit Sam desert dunes, and Patwon Haveli.", "hero", "Jaisalmer"),
    dest("jodhpur", "Jodhpur Blue City", "Rajasthan", "Heritage", "Oct – Mar", "₹9,500", "Mehrangarh cliff fort overlooking indigo alleys, Toorji stepwell & Mirchi bada.", "hero", "Jodhpur"),
    dest("bikaner", "Bikaner Junagarh & Dunes", "Rajasthan", "Heritage", "Oct – Mar", "₹8,000", "Unconquered red sandstone Junagarh fort, ornate Rampuria havelis & namkeen.", "hero", "Bikaner"),
    dest("chittorgarh", "Chittorgarh Hill Fortress", "Rajasthan", "Heritage", "Oct – Mar", "₹7,000", "Massive 700-acre Rajput hill citadel, Vijay Stambh & Padmini lotus pool.", "hero", "Chittorgarh_Fort"),
    dest("agra", "Agra Taj & Fatehpur Sikri", "Uttar Pradesh", "Heritage", "Oct – Mar", "₹6,500", "Sunrise Taj Mahal marble aura, Mehtab Bagh sunset, and Agra Red Fort.", "hero", "Agra"),
    dest("delhi", "Delhi Heritage & Food", "Delhi NCR", "Heritage", "Oct – Mar", "₹8,000", "Humayun's Tomb gardens, Qutub Minar, Lodhi art lanes & Chandni Chowk eats.", "hero", "Humayun%27s_Tomb"),
    dest("hampi", "Hampi Boulders", "Karnataka", "Heritage", "Oct – Feb", "₹6,500", "Vijayanagara stone chariots, Tungabhadra coracles, and Matanga sunsets.", "hero", "Hampi"),
    dest("mysore", "Mysuru Palace", "Karnataka", "Heritage", "Oct – Feb", "₹7,500", "Sunday illuminated Amba Vilas courtyard, Chamundi hill & Devaraja market.", "hero", "Mysore"),
    dest("badami", "Badami Red Caves", "Karnataka", "Heritage", "Oct – Feb", "₹7,000", "Chalukya sandstone cliff caves framing emerald Agastya lake.", "hero", "Badami"),
    dest("hyderabad", "Hyderabad Charminar & Golconda", "Telangana", "Heritage", "Oct – Mar", "₹8,500", "Acoustic Golconda citadel, glowing Charminar twilight & Irani chai bazaars.", "hero", "Charminar"),
    dest("khajuraho", "Khajuraho Temples", "Madhya Pradesh", "Heritage", "Oct – Feb", "₹8,000", "UNESCO Chandela sandstone carvings and Raneh canyon basalt falls.", "hero", "Khajuraho_Group_of_Monuments"),
    dest("orchha", "Orchha River Cenotaphs", "Madhya Pradesh", "Heritage", "Oct – Mar", "₹6,500", "Betwa river chhatris, Jahangir Mahal spires, and calm evening aarti.", "hero", "Orchha"),
    dest("sanchi", "Sanchi Great Stupa", "Madhya Pradesh", "Heritage", "Oct – Mar", "₹6,000", "3rd-century BCE carved stone toranas overlooking serene Malwa hills.", "hero", "Sanchi"),
    dest("mandu", "Mandu Jahaz Mahal", "Madhya Pradesh", "Heritage", "Jul – Mar", "₹6,500", "Ship Palace floating between twin monsoon lakes atop Malwa plateau.", "hero", "Mandu,_Madhya_Pradesh"),
    dest("ajanta", "Ajanta & Ellora Caves", "Maharashtra", "Heritage", "Oct – Mar", "₹8,500", "Monolithic Kailasa rock-cut temple and millennia-old Buddhist frescoes.", "hero", "Ellora_Caves"),
    dest("kutch", "Rann of Kutch Salt Desert", "Gujarat", "Heritage", "Nov – Feb", "₹12,500", "Endless white salt crust under full-moon skies and Dhordo artisan tents.", "hero", "Rann_of_Kutch"),
    dest("patan", "Patan Rani ki Vav", "Gujarat", "Heritage", "Nov – Feb", "₹6,500", "Seven-storey inverted temple stepwell sculpted with intricate panels.", "hero", "Rani_ki_vav"),
    dest("statueofunity", "Kevadia & Statue of Unity", "Gujarat", "Heritage", "Oct – Mar", "₹8,500", "World's tallest statue by Narmada dam, glow garden & cactus conservatory.", "hero", "Statue_of_Unity"),
    dest("madurai", "Madurai Meenakshi", "Tamil Nadu", "Heritage", "Oct – Mar", "₹7,500", "Towering sculpted gopurams, Thirumalai arches, and midnight jigarthanda.", "hero", "Madurai"),
    dest("thanjavur", "Thanjavur Brihadisvara", "Tamil Nadu", "Heritage", "Oct – Feb", "₹7,000", "UNESCO Chola granite tower and Maratha Saraswathi Mahal library.", "hero", "Thanjavur"),
    dest("chettinad", "Chettinad Heritage Mansions", "Tamil Nadu", "Heritage", "Oct – Mar", "₹8,500", "Palatial Athangudi tile courtyards, antique alleys, and aromatic cuisine.", "hero", "Chettinad"),
    dest(
      "mumbai",
      "Mumbai Marine Drive & Bandra",
      "Maharashtra",
      "Heritage",
      "Nov – Feb",
      "₹10,500",
      "Gateway of India ferries, Marine Drive sea breeze, Colaba cafes, Bandra seafront & Siddhivinayak.",
      "coast",
      "Marine_Drive,_Mumbai",
    ),
    dest(
      "bengaluru",
      "Bengaluru & Nandi Hills",
      "Karnataka",
      "Heritage",
      "All Year",
      "₹9,000",
      "Nandi Hills sunrise clouds, Cubbon Park walks, Indiranagar cafes, and filter-coffee heritage.",
      "hero",
      "Bangalore",
    ),
    dest(
      "kolkata",
      "Kolkata Victoria & Park Street",
      "West Bengal",
      "Heritage",
      "Nov – Feb",
      "₹7,500",
      "Victoria Memorial marble lawns, Howrah Bridge ferry twilight, yellow trams, and iconic street rolls.",
      "hero",
      "Victoria_Memorial,_Kolkata",
    ),
    dest(
      "chandigarh",
      "Chandigarh Sukhna & Rock Garden",
      "Chandigarh",
      "Heritage",
      "Oct – Mar",
      "₹7,000",
      "Sukhna Lake sunrise boating, Nek Chand's sculpted Rock Garden, Rose Garden, and Sector 17 plazas.",
      "hero",
      "Sukhna_Lake",
    ),
    dest(
      "lucknow",
      "Lucknow Imambara & Kebabs",
      "Uttar Pradesh",
      "Heritage",
      "Oct – Mar",
      "₹6,500",
      "Bara Imambara Bhool Bhulaiya maze, Rumi Darwaza arches, Hazratganj strolls, and legendary street food.",
      "hero",
      "Bara_Imambara",
    ),
    dest(
      "indore",
      "Indore Sarafa & Rajwada",
      "Madhya Pradesh",
      "Heritage",
      "Oct – Mar",
      "₹6,500",
      "India's cleanest food capital, midnight Sarafa Bazaar street eats, Chappan Dukan, and Rajwada Palace.",
      "hero",
      "Rajwada",
    ),
    dest(
      "ahmedabad",
      "Ahmedabad Sabarmati & Old Pols",
      "Gujarat",
      "Heritage",
      "Nov – Feb",
      "₹7,000",
      "Sabarmati Riverfront twilight walks, Gandhi Ashram peace, Adalaj stepwell, and Manek Chowk night food.",
      "hero",
      "Sabarmati_Riverfront",
    ),
    dest(
      "pune",
      "Pune Shaniwar Wada & Sinhagad",
      "Maharashtra",
      "Heritage",
      "Oct – Feb",
      "₹7,000",
      "Sinhagad hill fort mornings, Koregaon Park cafes, Aga Khan Palace, and nearby Pawna Lake camps.",
      "hero",
      "Shaniwar_Wada",
    ),

    // Adventure
    dest("rishikesh", "Rishikesh Ganga Adventure", "Uttarakhand", "Adventure", "Sep – Jun", "₹6,000", "Grade-III Ganga river rafting, Tapovan riverside cafes & Triveni evenings.", "mountains", "Rishikesh"),
    dest("bir", "Bir Billing Paragliding", "Himachal Pradesh", "Adventure", "Oct – May", "₹8,500", "World-famous thermal tandem paragliding takeoff & Tibetan sunset cafes.", "mountains", "Bir,_Himachal_Pradesh"),
    dest("cherrapunji", "Cherrapunji & Living Bridges", "Meghalaya", "Adventure", "Oct – Apr", "₹11,500", "Double-decker living root bridges, Nohkalikai plunge falls & misty caves.", "mountains", "Cherrapunji"),
    dest("sandakphu", "Sandakphu Phalut Ridge", "West Bengal", "Adventure", "Oct – Apr", "₹12,000", "Classic ridge trek facing Everest, Kanchenjunga, Lhotse & Makalu.", "mountains", "Sandakphu"),
    dest("kedarkantha", "Kedarkantha Winter Peak", "Uttarakhand", "Adventure", "Dec – Apr", "₹9,000", "Pine forest snow trek with Juda Ka Talab frozen lake camp.", "mountains", "Kedarkantha"),
    dest("hampta", "Hampta Pass Crossover", "Himachal Pradesh", "Adventure", "Jun – Sep", "₹9,500", "Lush Kullu meadows crossing dramatically into arid Lahaul valley.", "mountains", "Hampta_Pass"),
    dest("vof", "Valley of Flowers", "Uttarakhand", "Adventure", "Jul – Sep", "₹11,500", "UNESCO alpine wildflower valley trail paired with Hemkund Sahib.", "mountains", "Valley_of_Flowers_National_Park"),
    dest("kuari", "Kuari Pass Curzon Trail", "Uttarakhand", "Adventure", "Nov – Apr", "₹9,500", "Oak ridge walk facing Kamet, Dronagiri, and Nanda Devi summits.", "mountains", "Kuari_Pass"),
    dest("pangong", "Pangong Overland Convoy", "Ladakh", "Adventure", "Jun – Sep", "₹19,500", "Chang La mountain drive to colour-shifting 4,350 m Himalayan lake.", "mountains", "Pangong_Tso"),
    dest("wayanad", "Wayanad Mist Peaks", "Kerala", "Adventure", "Sep – Mar", "₹8,500", "Chembra heart-lake trail, Edakkal prehistoric caves & bamboo rafts.", "mountains", "Wayanad_district"),
    dest("dandeli", "Dandeli Kali Whitewater", "Karnataka", "Adventure", "Oct – May", "₹6,500", "Jungle Hornbill spotting, river kayaking & forest canopy stays.", "mountains", "Dandeli"),
    dest("netrani", "Netrani Scuba Island", "Murdeshwar, KA", "Adventure", "Oct – May", "₹8,500", "Offshore reef dives surrounded by parrotfish, rays & clear lagoons.", "coast", "Netrani_Island"),
    dest("kolad", "Kolad Kundalika Rapids", "Maharashtra", "Adventure", "Jun – Feb", "₹4,500", "Dam-controlled year-round river rafting close to Mumbai & Pune.", "coast", "Kolad"),
    dest("kudremukh", "Kudremukh Shola Ridge", "Karnataka", "Adventure", "Oct – Feb", "₹6,000", "Emerald rolling grass peaks winding past jungle streams.", "mountains", "Kudremukh"),
    dest("lonar", "Lonar Meteor Crater", "Maharashtra", "Adventure", "Oct – Mar", "₹5,500", "Ancient hyper-velocity meteor impact lake surrounded by forest temples.", "hero", "Lonar_Lake"),
    dest("harishchandragad", "Konkankada Cliff Camp", "Sahyadri, MH", "Adventure", "Oct – Feb", "₹3,500", "Dramatic concave cliff face overlooking cloud inversion valleys.", "mountains", "Harishchandragad"),

    // Offbeat India
    dest("mawlynnong", "Mawlynnong & Dawki River", "Meghalaya", "Offbeat", "Oct – Apr", "₹10,500", "Crystal-clear Umngot river floating boats & bamboo canopy skywalks.", "coast", "Dawki"),
    dest("ziro", "Ziro Pine Valley", "Arunachal Pradesh", "Offbeat", "Sep – Nov", "₹16,000", "Misty bamboo villages, terraced paddy farms & Apatani heritage.", "hero", "Ziro,_India"),
    dest("majuli", "Majuli River Island", "Assam", "Offbeat", "Nov – Mar", "₹11,000", "World's largest river island ferry, satra monasteries & mask crafts.", "hero", "Majuli"),
    dest("mechuka", "Menchukha Valley", "Arunachal Pradesh", "Offbeat", "Oct – Apr", "₹22,000", "Wooden suspension bridges, grazing horses & 400-yr Buddhist gompa.", "mountains", "Mechuka"),
    dest("pelling", "Pelling Skywalk", "West Sikkim", "Offbeat", "Mar – May", "₹12,000", "Glass skywalk facing Kanchenjunga, Pemayangtse art & Singshore bridge.", "mountains", "Pelling"),
    dest("kalimpong", "Kalimpong Orchid Hills", "West Bengal", "Offbeat", "Oct – May", "₹8,500", "Quiet Teesta overlooks, orchid nurseries & heritage Swiss bakeries.", "mountains", "Kalimpong"),
    dest("unakoti", "Unakoti Rock Reliefs", "Tripura", "Offbeat", "Nov – Feb", "₹12,000", "Jungle waterfall hillside carved with colossal ancient Shiva reliefs.", "hero", "Unakoti"),
    dest("gandikota", "Gandikota Red Canyon", "Andhra Pradesh", "Offbeat", "Oct – Feb", "₹5,500", "Pennar river red sandstone gorge & Belum stalactite caves.", "hero", "Gandikota"),
    dest("dholavira", "Dholavira Road to Heaven", "Kutch, Gujarat", "Offbeat", "Nov – Feb", "₹9,500", "4,500-year-old Harappan city along surreal salt-flat causeway.", "hero", "Dholavira"),
    dest("tsomoriri", "Tso Moriri Korzok", "Ladakh", "Offbeat", "Jun – Sep", "₹18,000", "Remote high-altitude nomad lake reflecting pristine snow ranges.", "mountains", "Tso_Moriri"),
    dest("shoja", "Shoja & Jalori Pass", "Seraj Valley, HP", "Offbeat", "Mar – Jun", "₹7,500", "Serolsar forest lake walk & 360° Raghupur ridge meadow camps.", "mountains", "Jalori_Pass"),
    dest("barot", "Barot Uhl River", "Mandi, HP", "Offbeat", "Mar – Oct", "₹6,000", "Cedar hillside trout villages and quiet mountain river walks.", "mountains", "Barot,_Himachal_Pradesh"),
    dest("kausani", "Kausani Tea Terraces", "Uttarakhand", "Offbeat", "Mar – Jun", "₹7,000", "Slow village homestays facing 300 km of Panchachuli snow peaks.", "mountains", "Kausani"),
    dest("matheran", "Matheran Toy Forest", "Maharashtra", "Offbeat", "Oct – May", "₹5,000", "Asia's car-free red-earth hill station with 30 valley lookouts.", "mountains", "Matheran"),
    dest("velas", "Velas Turtle Coast", "Ratnagiri, MH", "Offbeat", "Feb – Mar", "₹5,000", "Olive Ridley sea turtle conservation shores & coastal Konkan meals.", "coast", "Velas,_Maharashtra"),
    dest("sambhar", "Sambhar Salt Mirror", "Rajasthan", "Offbeat", "Nov – Feb", "₹5,000", "Shimmering salt flat horizon, pink winter flamingos & stargazing.", "hero", "Sambhar_Salt_Lake"),

    // Wildlife & National Parks of India
    dest("corbett", "Jim Corbett Safari", "Uttarakhand", "Wildlife", "Nov – Jun", "₹9,500", "Dhikala grasslands, Ramganga riverside jungle lodges & Bengal tiger trails.", "mountains", "Jim_Corbett_National_Park"),
    dest("ranthambore", "Ranthambore Tiger Fort", "Rajasthan", "Wildlife", "Oct – Jun", "₹12,000", "Ancient lake-ringed fort ruins framing royal Bengal tiger safaris.", "hero", "Ranthambore_National_Park"),
    dest("kaziranga", "Kaziranga Rhino Grasslands", "Assam", "Wildlife", "Nov – Apr", "₹13,500", "UNESCO one-horned rhino grasslands, wild elephants & Brahmaputra mist.", "mountains", "Kaziranga_National_Park"),
    dest("gir", "Gir Asiatic Lion Forest", "Gujarat", "Wildlife", "Dec – Jun", "₹10,500", "Only wild home of Asiatic lions amidst dry teak forest & reservoirs.", "hero", "Gir_National_Park"),
    dest("sundarbans", "Sundarbans Mangrove Delta", "West Bengal", "Wildlife", "Nov – Mar", "₹9,000", "Boat safaris gliding through silent tidal creeks & emerald mangroves.", "coast", "Sundarbans_National_Park"),
    dest("kabini", "Kabini & Nagarhole", "Karnataka", "Wildlife", "Oct – May", "₹14,000", "Backwater elephant herds, forest lodges & famed black leopard trails.", "mountains", "Nagarhole_National_Park"),
    dest("kanha", "Kanha & Bandhavgarh Tiger Reserve", "Madhya Pradesh", "Wildlife", "Oct – Jun", "₹13,500", "Sal forest meadows, Jungle Book inspiration trails, and high-sighting Royal Bengal tiger zones.", "mountains", "Kanha_Tiger_Reserve"),
    dest("periyar", "Periyar Thekkady Spice Reserve", "Kerala", "Wildlife", "Sep – Apr", "₹9,500", "Periyar lake elephant boat safaris, cardamom plantations, and misty Western Ghats trails.", "mountains", "Periyar_National_Park"),
  ).let { core ->
    val seenIds = core.mapTo(HashSet()) { it.id }
    core + ALL_INDIA_EXTRA_DESTINATIONS.filter { seenIds.add(it.id) }
  }
