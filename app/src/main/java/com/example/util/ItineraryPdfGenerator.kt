package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.ai.ItineraryBudgetTier
import com.example.ai.ItineraryLanguage
import com.example.ai.ItineraryPace
import com.example.ai.ItineraryTransportMode
import com.example.ui.screens.ALL_INDIA_EXTRA_DESTINATIONS
import com.example.ui.screens.DestinationPhotoCache
import com.example.ui.screens.EXPLORE_DESTINATIONS
import com.example.ui.screens.ExploreDestination
import com.example.ui.screens.NearbyAttraction
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private data class ParsedPdfDayPlan(
  val dayNumber: Int,
  val heading: String,
  val stages: List<Pair<String, String>>,
  val fallbackBody: String,
)

private data class PdfPhotoItem(
  val bitmap: Bitmap,
  val caption: String,
)

private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
  var sample = 1
  var w = width
  var h = height
  while (w / 2 >= maxDim || h / 2 >= maxDim) {
    w /= 2
    h /= 2
    sample *= 2
  }
  return sample.coerceAtLeast(1)
}

private fun decodeSampledByteArray(bytes: ByteArray, maxDim: Int = 1024): Bitmap? =
  runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    val opts =
      BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
  }.getOrNull()

private fun decodeSampledDrawable(context: Context, resId: Int, maxDim: Int = 1024): Bitmap? =
  runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(context.resources, resId, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    val opts =
      BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
    BitmapFactory.decodeResource(context.resources, resId, opts)
  }.getOrNull()

private fun downloadRemotePhotoBitmap(urlStr: String, maxDim: Int = 1000): Bitmap? =
  runCatching {
    val conn =
      (URL(urlStr).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 3500
        readTimeout = 3500
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
      }
    try {
      if (conn.responseCode !in 200..299) return@runCatching null
      val bytes = conn.inputStream.use { it.readBytes() }
      if (bytes.isEmpty() || bytes.size > 8_000_000) return@runCatching null
      decodeSampledByteArray(bytes, maxDim)
    } finally {
      conn.disconnect()
    }
  }.getOrNull()

private data class ActivityVisualTarget(
  val categoryKey: String,
  val wikiTitle: String,
  val searchQueries: List<String>,
  val captionLabel: String,
)

private val GENERIC_ITINERARY_PHRASES =
  setOf(
    "hidden viewpoint",
    "local bazaar",
    "local lanes",
    "evening local lanes walk",
    "budget stay",
    "cozy hotel",
    "scenic resort",
    "budget hotel",
    "3-star hotel",
    "boutique resort",
    "offbeat village",
    "scenic cascade",
    "nature cascade halt",
    "forest stream",
    "forest stream stop",
    "mountain stream",
    "mountain stream halt",
    "pahadi stream halt",
    "valley stream",
    "twin-falls loop",
    "canyon stream",
    "cascade hike",
    "riverside breeze",
    "riverside promenade",
    "riverside view",
    "lakeside breeze",
    "natural spring",
    "valley spring",
    "sunset trail",
    "evening ridge trail",
    "dawn ridge trek",
    "sunset ridge walk",
    "sunset ridge trek",
    "sunrise viewpoint hike",
    "hidden cafe",
    "hidden rooftop cafe",
    "hidden art cafe",
    "quiet art cafe",
    "hidden photo ridge",
    "secret valley road",
    "guided outdoor circuit",
    "outdoor activity",
    "iconic street food",
    "famous street food tour",
    "morning bazaar snacks",
    "old market sweets",
    "high-energy breakfast",
    "hearty brunch",
    "slow breakfast",
    "long brunch",
    "local breakfast",
    "regional lunch",
    "regional cuisine",
    "smooth check-out",
    "morning check-out",
    "farewell",
  )

private fun extractConcreteSpotCandidates(
  dayPlan: ParsedPdfDayPlan,
  destinationName: String,
): List<String> {
  val candidates = mutableListOf<String>()
  val placeShort = destinationName.substringBefore("&").trim()

  val stageByPriority =
    dayPlan.stages.sortedBy { (label, _) ->
      val l = label.lowercase()
      when {
        l.contains("waterfall") || l.contains("falls") || l.contains("jharna") -> 0
        l.contains("near") || l.contains("visit") || l.contains("darshan") -> 1
        l.contains("new") || l.contains("naya") || l.contains("naye") -> 2
        l.contains("adventure") -> 3
        else -> 4
      }
    }

  stageByPriority.forEach { (_, desc) ->
    // Split on separators so "High-energy breakfast & Solang Valley" inspects BOTH sides!
    val segments =
      desc
        .split("&", ",", " ya ", " or ", "/")
        .map { it.substringBefore("(").trim().trim('.', '-', ':', ' ') }
        .filter { it.length >= 4 }

    segments.forEach { seg ->
      val lower = seg.lowercase()
      val isGeneric =
        GENERIC_ITINERARY_PHRASES.any { lower.contains(it) } ||
          listOf(
            "check-in", "check-out", "arrival", "freshen", "rest", "sleep-in",
            "dhaba", "snacks", "nashta", "thali", "breakfast", "brunch", "lunch",
            "dinner", "chai", "tea", "sweets", "meal", "wapsi", "return", "journey",
            "comfortable", "home",
          ).any { lower.contains(it) }
      if (!isGeneric && !lower.equals(placeShort.lowercase())) {
        candidates.add(seg)
      }
    }
  }
  return candidates.distinct()
}

private fun detectDayActivityTargets(
  dayPlan: ParsedPdfDayPlan,
  destinationName: String,
  placeCategory: String,
  isFirstDay: Boolean,
  isLastDay: Boolean,
): List<ActivityVisualTarget> {
  val placeShort = destinationName.substringBefore("&").trim().ifBlank { destinationName }
  val stageTextByOrder =
    buildList {
      // Highest priority: Adventure (Stage 6) & Waterfall (Stage 5) & New Places (Stage 4) & Near Visit (Stage 3)
      dayPlan.stages
        .sortedBy { (label, _) ->
          val l = label.lowercase()
          when {
            l.contains("adventure") || l.startsWith("6.") -> 0
            l.contains("waterfall") || l.contains("falls") || l.contains("jharna") || l.startsWith("5.") -> 1
            l.contains("new") || l.startsWith("4.") -> 2
            l.contains("near") || l.contains("visit") || l.contains("food") || l.startsWith("3.") -> 3
            l.contains("bus") || l.contains("train") || l.contains("car") || l.contains("bike") || l.startsWith("1.") -> 4
            else -> 5
          }
        }
        .forEach { (label, desc) -> add("$label $desc".lowercase()) }
      add(dayPlan.heading.lowercase())
      add(dayPlan.fallbackBody.lowercase())
    }
  val fullBlob = stageTextByOrder.joinToString(" ")

  val targets = mutableListOf<ActivityVisualTarget>()
  fun addUnique(target: ActivityVisualTarget) {
    if (targets.none { it.categoryKey == target.categoryKey }) {
      targets.add(target)
    }
  }

  // Evaluate activity patterns in order of stage prominence
  for (chunk in stageTextByOrder) {
    if (chunk.contains("rafting") || chunk.contains("whitewater")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "rafting",
          wikiTitle = "Rafting",
          searchQueries = listOf("whitewater rafting $placeShort", "river rafting India", "white water rafting"),
          captionLabel = "River Rafting Activity",
        )
      )
    }
    if (chunk.contains("paragliding") || chunk.contains("gliding")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "paragliding",
          wikiTitle = "Paragliding",
          searchQueries = listOf("paragliding $placeShort", "paragliding India", "paragliding mountains"),
          captionLabel = "Paragliding Adventure",
        )
      )
    }
    if (chunk.contains("zipline") || chunk.contains("zip-line") || Regex("\\bzip\\b").containsMatchIn(chunk)) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "zipline",
          wikiTitle = "Zip_line",
          searchQueries = listOf("zip line adventure", "zipline outdoor"),
          captionLabel = "Zipline Adventure",
        )
      )
    }
    if (chunk.contains("bungee") || chunk.contains("bungy")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "bungee",
          wikiTitle = "Bungee_jumping",
          searchQueries = listOf("bungee jumping adventure", "bungee jumping"),
          captionLabel = "Bungee Jumping",
        )
      )
    }
    if (chunk.contains("scuba") || chunk.contains("snorkel")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "scuba",
          wikiTitle = "Scuba_diving",
          searchQueries = listOf("scuba diving coral reef", "snorkeling underwater"),
          captionLabel = "Scuba & Snorkeling",
        )
      )
    }
    if (chunk.contains("kayak") || chunk.contains("parasail") || chunk.contains("surf") || chunk.contains("jet ski")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "watersports",
          wikiTitle = "Kayaking",
          searchQueries = listOf("kayaking water sport", "parasailing beach India", "water sports beach"),
          captionLabel = "Water Sports Activity",
        )
      )
    }
    if (chunk.contains("camel") || chunk.contains("dune") || chunk.contains("desert")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "desert",
          wikiTitle = "Camel",
          searchQueries = listOf("camel safari jaisalmer thar desert", "sand dunes desert rajasthan"),
          captionLabel = "Desert & Camel Safari",
        )
      )
    }
    if (chunk.contains("balloon")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "balloon",
          wikiTitle = "Hot_air_ballooning",
          searchQueries = listOf("hot air balloon jaipur India", "hot air balloon adventure"),
          captionLabel = "Hot Air Ballooning",
        )
      )
    }
    if (chunk.contains("cycling") || chunk.contains("bicycle")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "cycling",
          wikiTitle = "Mountain_biking",
          searchQueries = listOf("mountain biking trail", "cycling tour India"),
          captionLabel = "Cycling & Trail Ride",
        )
      )
    }
    if (chunk.contains("safari") || chunk.contains("jeep") || chunk.contains("wildlife")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "safari",
          wikiTitle = "Safari",
          searchQueries = listOf("jeep safari wildlife India", "safari national park India", "wildlife safari"),
          captionLabel = "Jungle & Jeep Safari",
        )
      )
    }
    if (chunk.contains("ski") || chunk.contains("snow") || chunk.contains("ropeway") || chunk.contains("cable car") || chunk.contains("gondola")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "snow",
          wikiTitle = "Skiing",
          searchQueries = listOf("snow skiing $placeShort", "mountain cable car India", "snow mountain adventure"),
          captionLabel = "Snow & Mountain Ride",
        )
      )
    }
    if (chunk.contains("camp") || chunk.contains("bonfire") || chunk.contains("stargazing") || chunk.contains("tent")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "camping",
          wikiTitle = "Camping",
          searchQueries = listOf("mountain tent camping India", "camping bonfire mountains", "night camping stars"),
          captionLabel = "Camping & Bonfire",
        )
      )
    }
    if (chunk.contains("shikara") || chunk.contains("houseboat") || chunk.contains("boating") || chunk.contains("boat") || chunk.contains("cruise")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "boating",
          wikiTitle = if (chunk.contains("shikara")) "Shikara" else if (chunk.contains("houseboat")) "Kettuvallam" else "Boating",
          searchQueries = listOf("lake boating India", "boating $placeShort", "wooden boat lake"),
          captionLabel = "Boating & Lake Ride",
        )
      )
    }
    if (chunk.contains("waterfall") || chunk.contains("falls") || chunk.contains("jharna") || chunk.contains("cascade") || chunk.contains("stream") || chunk.contains("spring")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "waterfall",
          wikiTitle = "Waterfall",
          searchQueries = listOf("$placeShort waterfall", "waterfall forest India", "scenic mountain waterfall"),
          captionLabel = "Waterfall Excursion",
        )
      )
    }
    if (chunk.contains("trek") || chunk.contains("hike") || chunk.contains("climbing") || chunk.contains("ridge") || chunk.contains("summit") || chunk.contains("cliff")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "trekking",
          wikiTitle = "Hiking",
          searchQueries = listOf("himalayan trekking India", "mountain hiking trail India", "trekking mountains"),
          captionLabel = "Mountain Trek & Hike",
        )
      )
    }
    if (chunk.contains("aarti") || chunk.contains("parikrama") || chunk.contains("ghat")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "aarti",
          wikiTitle = "Ganga_Aarti",
          searchQueries = listOf("Ganga aarti India", "river ghat evening lamps India"),
          captionLabel = "Sacred Aarti & Ghats",
        )
      )
    }
    if (chunk.contains("monastery") || chunk.contains("gompa") || chunk.contains("stupa")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "monastery",
          wikiTitle = "Tibetan_monastery",
          searchQueries = listOf("buddhist monastery ladakh", "himalayan monastery India"),
          captionLabel = "Monastery Visit",
        )
      )
    }
    if (chunk.contains("temple") || chunk.contains("mandir") || chunk.contains("darshan") || chunk.contains("shrine") || chunk.contains("ashram")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "temple",
          wikiTitle = "Hindu_temple",
          searchQueries = listOf("$placeShort temple India", "indian temple architecture"),
          captionLabel = "Temple & Darshan",
        )
      )
    }
    if (chunk.contains("fort") || chunk.contains("palace") || chunk.contains("mahal") || chunk.contains("haveli")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "heritage",
          wikiTitle = "Hill_Forts_of_Rajasthan",
          searchQueries = listOf("$placeShort fort palace India", "indian palace heritage"),
          captionLabel = "Heritage Fort & Palace",
        )
      )
    }
    if (chunk.contains("beach") || chunk.contains("coast") || chunk.contains("lagoon") || chunk.contains("sunset point")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "beach",
          wikiTitle = if (placeCategory.equals("Beach", ignoreCase = true) || chunk.contains("beach")) "Beach" else "Sunset",
          searchQueries = if (chunk.contains("beach")) listOf("$placeShort beach", "tropical beach sunset India") else listOf("mountain sunset view India", "sunset ridge"),
          captionLabel = if (chunk.contains("beach")) "Beach & Coastal Walk" else "Sunset Viewpoint",
        )
      )
    }
    if (chunk.contains("bazaar") || chunk.contains("market") || chunk.contains("souvenir") || chunk.contains("handloom") || chunk.contains("shopping") || chunk.contains("craft")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "bazaar",
          wikiTitle = "Bazaar",
          searchQueries = listOf("indian street market bazaar", "handicraft market India", "colorful bazaar"),
          captionLabel = "Local Bazaar & Shopping",
        )
      )
    }
    if (chunk.contains("street food") || chunk.contains("food tour") || chunk.contains("dhaba") || chunk.contains("thali") || chunk.contains("cafe") || chunk.contains("coffee") || chunk.contains("brunch") || chunk.contains("sweets") || chunk.contains("nashta")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "food",
          wikiTitle = if (chunk.contains("cafe") || chunk.contains("coffee")) "Coffeehouse" else "Thali",
          searchQueries =
            if (chunk.contains("cafe") || chunk.contains("coffee")) listOf("cozy cafe coffee mountain", "artisan cafe")
            else listOf("indian street food", "indian thali meal", "masala chai street food"),
          captionLabel = if (chunk.contains("cafe") || chunk.contains("coffee")) "Local Cafe Stop" else "Local Food & Street Flavors",
        )
      )
    }
    if (chunk.contains("bike") || chunk.contains("motorcycle") || chunk.contains("ride")) {
      addUnique(
        ActivityVisualTarget(
          categoryKey = "biking",
          wikiTitle = "Motorcycle_touring",
          searchQueries = listOf("motorcycle trip himalayas India", "road trip mountains bike"),
          captionLabel = "Scenic Ride",
        )
      )
    }
  }

  // Arrival / Departure transport fallback activity if no higher activity matched or for final return day
  if (isFirstDay || isLastDay) {
    when {
      fullBlob.contains("train") ->
        addUnique(
          ActivityVisualTarget(
            categoryKey = "train",
            wikiTitle = "Indian_Railways",
            searchQueries = listOf("Indian Railways scenic train", "mountain railway India"),
            captionLabel = if (isLastDay) "Scenic Train Return" else "Train Arrival Journey",
          )
        )
      fullBlob.contains("bus") || fullBlob.contains("car") || fullBlob.contains("cab") ->
        addUnique(
          ActivityVisualTarget(
            categoryKey = "roadtrip",
            wikiTitle = "Road_trip",
            searchQueries = listOf("mountain highway road trip India", "scenic highway India"),
            captionLabel = if (isLastDay) "Scenic Road Return" else "Road Arrival Journey",
          )
        )
    }
  }

  return targets
}

private suspend fun loadPhotosForItineraryPdf(
  context: Context,
  place: ExploreDestination,
  parsedDays: List<ParsedPdfDayPlan>,
  nearbySpots: List<NearbyAttraction>,
  preferredPhotoUrls: List<String> = emptyList(),
): Map<Int, PdfPhotoItem> =
  withContext(Dispatchers.IO) {
    val destinationName = place.name
    val resolvedWikiTitle =
      place.wikiTitle.ifBlank { DestinationPhotoCache.resolveDestinationPhotoTitle(destinationName) }
    val allCatalogPlaces = EXPLORE_DESTINATIONS + ALL_INDIA_EXTRA_DESTINATIONS
    val assignedSpotNames = mutableSetOf<String>()
    val usedActivityCategories = mutableSetOf<String>()

    data class DayVisualPlan(
      val dayIdx: Int,
      val primaryActivity: ActivityVisualTarget?,
      val secondaryActivities: List<ActivityVisualTarget>,
      val matchedNearby: NearbyAttraction?,
      val matchedCatalog: ExploreDestination?,
      val concreteSpotQueries: List<String>,
    )

    // Plan distinct, itinerary-activity-accurate visual targets per day
    val dayVisualPlans =
      parsedDays.mapIndexed { dayIdx, dayPlan ->
        val isFirstDay = dayIdx == 0
        val isLastDay = parsedDays.size > 1 && dayIdx == parsedDays.lastIndex
        val dayBlob =
          buildString {
            append(dayPlan.heading).append(' ')
            dayPlan.stages.forEach { (k, v) -> append(k).append(' ').append(v).append(' ') }
            append(dayPlan.fallbackBody)
          }.lowercase()

        // 1. Concrete NearbyAttraction mentioned in this day's plan
        val matchedNearby =
          nearbySpots
            .sortedByDescending { it.name.length }
            .filter { spot ->
              val fullName = spot.name.lowercase()
              val shortName = spot.name.substringBefore("(").substringBefore(",").trim().lowercase()
              (fullName.length >= 4 && dayBlob.contains(fullName)) ||
                (shortName.length >= 4 && dayBlob.contains(shortName))
            }
            .firstOrNull { it.name !in assignedSpotNames }
            ?.also { assignedSpotNames.add(it.name) }

        // 2. Matching catalog spot if mentioned
        val matchedCatalog =
          if (matchedNearby == null) {
            allCatalogPlaces
              .filter { !it.name.equals(destinationName, ignoreCase = true) }
              .firstOrNull { cat ->
                val shortCat = cat.name.substringBefore("&").trim().lowercase()
                shortCat.length >= 4 && dayBlob.contains(shortCat)
              }
          } else {
            null
          }

        // 3. Concrete activity targets (Rafting, Paragliding, Waterfall, Trekking, Camping, Safari, Food, Bazaar, Temple, etc.)
        val activityTargets =
          detectDayActivityTargets(
            dayPlan = dayPlan,
            destinationName = destinationName,
            placeCategory = place.category,
            isFirstDay = isFirstDay,
            isLastDay = isLastDay,
          )
        // Prefer an unused activity category first so every page showcases a distinct activity photo!
        val chosenActivity =
          activityTargets.firstOrNull { it.categoryKey !in usedActivityCategories }
            ?: activityTargets.firstOrNull()
        chosenActivity?.let { usedActivityCategories.add(it.categoryKey) }

        val concreteSpots = extractConcreteSpotCandidates(dayPlan, destinationName)

        DayVisualPlan(
          dayIdx = dayIdx,
          primaryActivity = chosenActivity,
          secondaryActivities = activityTargets.filter { it.categoryKey != chosenActivity?.categoryKey },
          matchedNearby = matchedNearby,
          matchedCatalog = matchedCatalog,
          concreteSpotQueries = concreteSpots,
        )
      }

    val usedUrls = mutableSetOf<String>()
    val resultByDay = mutableMapOf<Int, PdfPhotoItem>()

    // Fetch each day's Activity Photo Pool + Nearby Spot Photo Pool concurrently
    val dayUrlPools =
      withTimeoutOrNull(11000L) {
        coroutineScope {
          dayVisualPlans.map { plan ->
            async {
              val candidates = mutableListOf<String>()
              val activity = plan.primaryActivity
              val isSpotAnActivity =
                plan.matchedNearby?.let { spot ->
                  val tagAndName = "${spot.name} ${spot.tag}".lowercase()
                  listOf("fall", "waterfall", "trek", "safari", "rafting", "beach", "lake", "temple", "fort", "ghat", "valley")
                    .any { tagAndName.contains(it) }
                } == true

              // Decide whether to lead with Activity Pool vs Named Spot Pool:
              // - Day 1 leads with Day 1 Nearby Spot or Food/Bazaar/Arrival activity
              // - Activity-rich days (Waterfall, Rafting, Paragliding, Safari, Camping, Trek, Food, Shopping) lead with Activity Pool + Named Spot
              val spotPool =
                if (plan.matchedNearby != null) {
                  DestinationPhotoCache.fetchActivityPhotoPool(
                    wikiTitle = plan.matchedNearby.wikiTitle,
                    searchQueries = listOf("${plan.matchedNearby.name} $destinationName"),
                    limit = 5,
                  )
                } else if (plan.matchedCatalog != null) {
                  DestinationPhotoCache.fetchActivityPhotoPool(
                    wikiTitle = plan.matchedCatalog.wikiTitle,
                    searchQueries = listOf("${plan.matchedCatalog.name} India"),
                    limit = 5,
                  )
                } else if (plan.concreteSpotQueries.isNotEmpty()) {
                  DestinationPhotoCache.fetchActivityPhotoPool(
                    wikiTitle = "",
                    searchQueries = plan.concreteSpotQueries.take(2).map { "$it $destinationName" },
                    limit = 4,
                  )
                } else {
                  emptyList()
                }

              val primaryActivityPool =
                if (activity != null) {
                  DestinationPhotoCache.fetchActivityPhotoPool(
                    wikiTitle = activity.wikiTitle,
                    searchQueries = activity.searchQueries,
                    limit = 7,
                  )
                } else {
                  emptyList()
                }

              val secondaryActivityPool =
                plan.secondaryActivities.firstOrNull()?.let { sec ->
                  DestinationPhotoCache.fetchActivityPhotoPool(
                    wikiTitle = sec.wikiTitle,
                    searchQueries = sec.searchQueries,
                    limit = 4,
                  )
                }.orEmpty()

              if (plan.dayIdx == 0 && plan.matchedNearby != null && spotPool.isNotEmpty()) {
                candidates.addAll(spotPool)
                candidates.addAll(primaryActivityPool)
                candidates.addAll(secondaryActivityPool)
              } else if (activity != null && (plan.dayIdx > 0 || !isSpotAnActivity)) {
                candidates.addAll(primaryActivityPool)
                candidates.addAll(spotPool)
                candidates.addAll(secondaryActivityPool)
              } else {
                candidates.addAll(spotPool)
                candidates.addAll(primaryActivityPool)
                candidates.addAll(secondaryActivityPool)
              }

              val dayPlan = parsedDays[plan.dayIdx]
              val caption =
                when {
                  activity != null && plan.matchedNearby != null && plan.dayIdx == 0 ->
                    "${plan.matchedNearby.name} • ${activity.captionLabel}"
                  activity != null && isSpotAnActivity ->
                    "${plan.matchedNearby?.name} • ${activity.captionLabel}"
                  activity != null ->
                    "Day ${dayPlan.dayNumber} • ${activity.captionLabel}"
                  plan.matchedNearby != null -> plan.matchedNearby.name
                  plan.matchedCatalog != null -> plan.matchedCatalog.name
                  else -> dayPlan.heading.ifBlank { destinationName }
                }

              Triple(plan.dayIdx, candidates.filter { it.startsWith("http") }.distinct(), caption)
            }
          }.awaitAll()
        }
      }.orEmpty()

    // Last-resort destination reserve pool (only used if every activity & spot URL fails)
    val reserveUrls =
      withTimeoutOrNull(3500L) {
        val extraTitles = nearbySpots.take(10).map { it.wikiTitle }.filter { it.isNotBlank() }
        val gallery =
          DestinationPhotoCache.fetchGalleryUrls(
            wikiTitle = resolvedWikiTitle,
            extraWikiTitles = extraTitles,
            forceRefresh = false,
            fallbackQuery = "$destinationName India",
          )
        (gallery + preferredPhotoUrls)
          .map { it.trim() }
          .filter { it.startsWith("http") }
          .distinct()
      } ?: preferredPhotoUrls.map { it.trim() }.filter { it.startsWith("http") }.distinct()

    // Download unique, activity-matched bitmaps sequentially/cleanly across pools
    val downloadJobs =
      withTimeoutOrNull(12000L) {
        coroutineScope {
          parsedDays.indices.map { dayIdx ->
            async {
              val entry = dayUrlPools.firstOrNull { it.first == dayIdx }
              val dayPlan = parsedDays[dayIdx]
              val dayUrls = entry?.second.orEmpty()

              // Pick distinct candidate URLs cleanly inside synchronized(usedUrls)
              val orderedUrlsToTry =
                synchronized(usedUrls) {
                  val primaryPick = dayUrls.firstOrNull { usedUrls.add(it) }
                  val backupFromDay = dayUrls.filter { it !in usedUrls }.take(3)
                  val reservePick = reserveUrls.firstOrNull { usedUrls.add(it) }
                  listOfNotNull(primaryPick) + backupFromDay + listOfNotNull(reservePick)
                }.ifEmpty { dayUrls.take(2) }.distinct()

              var bmp: Bitmap? = null
              for (u in orderedUrlsToTry) {
                bmp = downloadRemotePhotoBitmap(u, maxDim = 860)
                if (bmp != null) {
                  synchronized(usedUrls) { usedUrls.add(u) }
                  break
                }
              }

              val caption =
                entry?.third?.takeIf { it.isNotBlank() }
                  ?: nearbySpots.getOrNull(dayIdx)?.name
                  ?: dayPlan.heading.ifBlank { destinationName }
              if (bmp != null) dayIdx to PdfPhotoItem(bitmap = bmp, caption = caption) else null
            }
          }.awaitAll().filterNotNull()
        }
      }.orEmpty()

    downloadJobs.forEach { (dayIdx, photoItem) ->
      resultByDay[dayIdx] = photoItem
    }

    // Offline safety net so no page is ever photo-less
    if (resultByDay.size < parsedDays.size) {
      val primaryRes =
        when (place.coverKey.lowercase()) {
          "coast" -> R.drawable.img_trip_coast
          "hero" -> R.drawable.img_traom_hero
          else -> R.drawable.img_trip_mountains
        }
      val fallbackResPool =
        listOf(
          primaryRes,
          if (primaryRes == R.drawable.img_traom_hero) R.drawable.img_trip_mountains else R.drawable.img_traom_hero,
          if (primaryRes == R.drawable.img_trip_coast) R.drawable.img_trip_mountains else R.drawable.img_trip_coast,
        )
      val decodedDrawables = fallbackResPool.mapNotNull { decodeSampledDrawable(context, it, 900) }
      parsedDays.forEachIndexed { dayIdx, dayPlan ->
        if (!resultByDay.containsKey(dayIdx)) {
          val fallbackBmp =
            resultByDay.values.elementAtOrNull(dayIdx % resultByDay.size.coerceAtLeast(1))?.bitmap
              ?: decodedDrawables.getOrNull(dayIdx % decodedDrawables.size.coerceAtLeast(1))
          if (fallbackBmp != null) {
            val actCaption = dayVisualPlans.getOrNull(dayIdx)?.primaryActivity?.captionLabel
            val caption =
              actCaption?.let { "Day ${dayPlan.dayNumber} • $it" }
                ?: dayPlan.heading.ifBlank { destinationName }
            resultByDay[dayIdx] = PdfPhotoItem(bitmap = fallbackBmp, caption = caption)
          }
        }
      }
    }

    resultByDay
  }

private fun parseStepForItineraryPdf(
  dayNumber: Int,
  rawStep: String,
  fallbackTitle: String,
): ParsedPdfDayPlan {
  val colonIdx = rawStep.indexOf(':')
  val rawHeading =
    if (colonIdx > 0) rawStep.substring(0, colonIdx).trim() else "Day $dayNumber"
  val cleanHeading =
    rawHeading
      .replace(Regex("^Day\\s*\\d+\\s*[•\\-:]*\\s*", RegexOption.IGNORE_CASE), "")
      .trim()
      .ifBlank { fallbackTitle }
  val body =
    if (colonIdx > 0 && colonIdx + 1 < rawStep.length) {
      rawStep.substring(colonIdx + 1).trim()
    } else {
      rawStep.trim()
    }

  val parts =
    body
      .split("|")
      .map { it.trim() }
      .filter { it.isNotBlank() }

  val stages =
    if (parts.size >= 2) {
      parts.map { part ->
        val stageColon = part.indexOf(':')
        if (stageColon > 0 && stageColon + 1 < part.length) {
          part.substring(0, stageColon).trim() to part.substring(stageColon + 1).trim()
        } else {
          "" to part
        }
      }
    } else {
      emptyList()
    }

  return ParsedPdfDayPlan(
    dayNumber = dayNumber,
    heading = cleanHeading,
    stages = stages,
    fallbackBody = body,
  )
}

/**
 * Generates an illustrated A4 Photo Itinerary PDF directly from Explore.
 * Includes live destination/nearby spot photos, overview KPIs, 6-step guide (English/Hinglish),
 * and full Day 1..N cards so users can preview or share straight from Explore.
 */
suspend fun generateExplorePhotoItineraryPdf(
  context: Context,
  place: ExploreDestination,
  days: Int,
  steps: List<String>,
  transportMode: ItineraryTransportMode,
  language: ItineraryLanguage,
  pace: ItineraryPace,
  budgetTier: ItineraryBudgetTier,
  estimatedBudgetInr: Int,
  originCity: String = "",
  weatherSummary: String = "",
  nearbySpots: List<NearbyAttraction> = emptyList(),
  preferredPhotoUrls: List<String> = emptyList(),
): File? {
  val cleanSteps = steps.filter { it.isNotBlank() }
  if (days <= 0 || cleanSteps.isEmpty()) return null

  val resolvedNearby = nearbySpots.ifEmpty { place.nearbyHighlights }
  val parsedDays =
    cleanSteps.mapIndexed { idx, rawStep ->
      parseStepForItineraryPdf(
        dayNumber = idx + 1,
        rawStep = rawStep,
        fallbackTitle = "Explore ${place.name}",
      )
    }
  val photosByDay =
    loadPhotosForItineraryPdf(
      context = context,
      place = place,
      parsedDays = parsedDays,
      nearbySpots = resolvedNearby,
      preferredPhotoUrls = preferredPhotoUrls,
    )

  return withContext(Dispatchers.IO) {
    try {
      val cleanOrigin = originCity.trim()
      val destLabel =
        if (cleanOrigin.isNotBlank()) "${place.region} • From $cleanOrigin"
        else place.region
      renderPhotoItineraryPdfDocument(
        context = context,
        title = place.name,
        destinationLabel = destLabel,
        weatherLabel = weatherSummary.trim(),
        days = days,
        parsedDays = parsedDays,
        transportMode = transportMode,
        language = language,
        pace = pace,
        budgetTier = budgetTier,
        estimatedBudgetInr = estimatedBudgetInr,
        bestSeason = place.bestSeason,
        nearbySpots = resolvedNearby,
        photosByDay = photosByDay,
      )
    } finally {
      photosByDay.values
        .map { it.bitmap }
        .distinct()
        .forEach { bmp ->
          if (!bmp.isRecycled) {
            bmp.recycle()
          }
        }
    }
  }
}

private fun renderPhotoItineraryPdfDocument(
  context: Context,
  title: String,
  destinationLabel: String,
  weatherLabel: String,
  days: Int,
  parsedDays: List<ParsedPdfDayPlan>,
  transportMode: ItineraryTransportMode,
  language: ItineraryLanguage,
  pace: ItineraryPace,
  budgetTier: ItineraryBudgetTier,
  estimatedBudgetInr: Int,
  bestSeason: String,
  nearbySpots: List<NearbyAttraction>,
  photosByDay: Map<Int, PdfPhotoItem>,
): File? =
  runCatching {
    if (days <= 0 || parsedDays.isEmpty()) return@runCatching null

    val pageWidth = 595 // A4 width in PostScript points
    val pageHeight = 842 // A4 height in PostScript points
    val marginX = 32f
    val contentWidth = pageWidth - marginX * 2f
    val footerReservedY = pageHeight - 42f

    val bgDark = Color.rgb(18, 19, 24)
    val bgCardDark = Color.rgb(29, 32, 41)
    val goldAccent = Color.rgb(212, 169, 55)
    val goldBg = Color.rgb(252, 247, 232)
    val cardBorder = Color.rgb(223, 227, 235)
    val rowAltBg = Color.rgb(248, 249, 252)
    val inkPrimary = Color.rgb(24, 27, 34)
    val inkSecondary = Color.rgb(92, 100, 114)
    val stageTitleColor = Color.rgb(154, 112, 16)

    val paintFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val paintStroke =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = cardBorder
      }
    val paintBitmap =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = true
        isDither = true
      }
    val paintBrand =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = goldAccent
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        letterSpacing = 0.13f
      }
    val paintHeroTitle =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 18.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val paintDayHeaderTitle =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 16.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val paintHeroSub =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(214, 219, 228)
        textSize = 9.6f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val paintPhotoCaption =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 10.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val paintMuted =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }

    val textPaintTitle =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 11.8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val textPaintStageLabel =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = stageTitleColor
        textSize = 9.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val textPaintBody =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 9.3f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val textPaintGuide =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 8.8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }

    fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
      if (paint.measureText(text) <= maxWidth) return text
      val ellipsis = "…"
      var end = text.length
      while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
        end--
      }
      return text.substring(0, end.coerceAtLeast(1)) + ellipsis
    }

    fun buildStaticLayout(text: String, paint: TextPaint, widthPx: Int): StaticLayout {
      val safeWidth = widthPx.coerceAtLeast(40)
      return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(1.7f, 1.0f)
        .setIncludePad(false)
        .build()
    }

    fun drawCenterCroppedDayPhoto(
      c: Canvas,
      item: PdfPhotoItem,
      destRect: RectF,
      dayNumber: Int,
      totalDays: Int,
    ) {
      val bmp = item.bitmap
      if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return

      val cornerRadius = 13f
      val clipPath =
        Path().apply {
          addRoundRect(destRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
      c.save()
      c.clipPath(clipPath)

      val scale =
        maxOf(
          destRect.width() / bmp.width.toFloat(),
          destRect.height() / bmp.height.toFloat(),
        )
      val dx = destRect.left + (destRect.width() - bmp.width * scale) / 2f
      val dy = destRect.top + (destRect.height() - bmp.height * scale) / 2f
      val matrix =
        Matrix().apply {
          setScale(scale, scale)
          postTranslate(dx, dy)
        }
      c.drawBitmap(bmp, matrix, paintBitmap)

      // Bottom readability gradient + caption
      val scrimHeight = 48f
      val scrimTop = (destRect.bottom - scrimHeight).coerceAtLeast(destRect.top)
      val scrimPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          shader =
            LinearGradient(
              0f,
              scrimTop,
              0f,
              destRect.bottom,
              Color.TRANSPARENT,
              Color.argb(215, 14, 16, 22),
              Shader.TileMode.CLAMP,
            )
        }
      c.drawRect(destRect.left, scrimTop, destRect.right, destRect.bottom, scrimPaint)

      if (item.caption.isNotBlank()) {
        c.drawText(
          truncateText(item.caption, paintPhotoCaption, destRect.width() - 120f),
          destRect.left + 12f,
          destRect.bottom - 12f,
          paintPhotoCaption,
        )
      }

      // Top-left Day Photo badge
      val badgeLabel = "DAY $dayNumber OF $totalDays"
      val badgePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = goldAccent
          textSize = 8f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
          letterSpacing = 0.09f
        }
      val pillW = (badgePaint.measureText(badgeLabel) + 18f).coerceAtLeast(78f)
      val pillRect = RectF(destRect.left + 10f, destRect.top + 10f, destRect.left + 10f + pillW, destRect.top + 28f)
      paintFill.color = Color.argb(220, 18, 19, 24)
      c.drawRoundRect(pillRect, 8f, 8f, paintFill)
      c.drawText(badgeLabel, pillRect.left + 9f, pillRect.top + 12.2f, badgePaint)

      // Subtle bottom-right scenic badge
      val tagPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(228, 200, 120)
          textSize = 8f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
          textAlign = Paint.Align.RIGHT
        }
      c.drawText("TRAOM VISUAL PLAN", destRect.right - 12f, destRect.bottom - 12f, tagPaint)

      c.restore()

      paintStroke.color = goldAccent
      paintStroke.strokeWidth = 1.25f
      c.drawRoundRect(destRect, cornerRadius, cornerRadius, paintStroke)
      paintStroke.strokeWidth = 1f
    }

    fun drawFooter(c: Canvas, pageNum: Int, dayNumber: Int, totalDays: Int) {
      paintStroke.color = cardBorder
      c.drawLine(marginX, pageHeight - 32f, pageWidth - marginX, pageHeight - 32f, paintStroke)
      paintMuted.textAlign = Paint.Align.LEFT
      c.drawText(
        "TRAOM • $title — Day $dayNumber of $totalDays ($days-Day Photo Itinerary)",
        marginX,
        pageHeight - 17f,
        paintMuted,
      )
      paintMuted.textAlign = Paint.Align.RIGHT
      c.drawText("Page $pageNum", pageWidth - marginX, pageHeight - 17f, paintMuted)
      paintMuted.textAlign = Paint.Align.LEFT
    }

    val isHinglish = language == ItineraryLanguage.HINGLISH
    val generatedDate = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
    val totalDaysCount = parsedDays.size

    val document = PdfDocument()
    var pageNumber = 0
    var currentPage: PdfDocument.Page? = null

    fun beginPage(): Canvas {
      pageNumber += 1
      val newPage =
        document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
      currentPage = newPage
      return newPage.canvas
    }

    val paintKpiLabel =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 7.6f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        letterSpacing = 0.05f
      }
    val paintKpiValue =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 10.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val badgePaintText =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 9.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val numCircleTextPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(20, 20, 24)
        textSize = 8.4f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
    val dayPillRightPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(20, 20, 24)
        textSize = 9.4f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }

    // Render 1 Day Plan per Page (Day 1 -> Page 1, Day 2 -> Page 2, ..., Day N -> Page N)
    parsedDays.forEachIndexed { dayIdx, dayPlan ->
      var canvas = beginPage()
      var cursorY = 24f

      // 1. Header Banner (Full trip header on Day 1, Day-focused header on Days 2..N)
      val isFirstDay = dayPlan.dayNumber == 1
      val headerH = if (isFirstDay) 70f else 60f
      val headerRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + headerH)
      paintFill.color = bgDark
      canvas.drawRoundRect(headerRect, 14f, 14f, paintFill)
      paintFill.color = goldAccent
      canvas.drawRoundRect(RectF(marginX, cursorY, marginX + 6f, cursorY + headerH), 3f, 3f, paintFill)

      // Top-right Day badge pill inside dark header
      val dayTagRect = RectF(marginX + contentWidth - 94f, cursorY + 13f, marginX + contentWidth - 14f, cursorY + 33f)
      paintFill.color = goldAccent
      canvas.drawRoundRect(dayTagRect, 9f, 9f, paintFill)
      canvas.drawText(
        "DAY ${dayPlan.dayNumber} / $totalDaysCount",
        dayTagRect.centerX(),
        dayTagRect.centerY() + 3.2f,
        dayPillRightPaint,
      )

      val headerTextMaxW = contentWidth - 120f
      if (isFirstDay) {
        val brandLabel =
          if (isHinglish) "TRAOM  •  PHOTO ITINERARY (HINGLISH)"
          else "TRAOM  •  PHOTO ITINERARY"
        canvas.drawText(brandLabel, marginX + 16f, cursorY + 19f, paintBrand)
        canvas.drawText(
          truncateText(title, paintHeroTitle, headerTextMaxW),
          marginX + 16f,
          cursorY + 41f,
          paintHeroTitle,
        )
        val subLine =
          buildString {
            append(destinationLabel)
            append(" • $days ${if (days == 1) "Day" else "Days"}")
            if (weatherLabel.isNotBlank()) append(" • $weatherLabel")
            append(" • $generatedDate")
          }
        canvas.drawText(
          truncateText(subLine, paintHeroSub, contentWidth - 32f),
          marginX + 16f,
          cursorY + 58f,
          paintHeroSub,
        )
      } else {
        val brandLabel =
          if (isHinglish) "TRAOM  •  ${title.uppercase()} (${days}-DIN PLAN)"
          else "TRAOM  •  ${title.uppercase()} ($days-DAY PLAN)"
        canvas.drawText(
          truncateText(brandLabel, paintBrand, headerTextMaxW),
          marginX + 16f,
          cursorY + 18f,
          paintBrand,
        )
        canvas.drawText(
          truncateText("Day ${dayPlan.dayNumber}: ${dayPlan.heading}", paintDayHeaderTitle, headerTextMaxW),
          marginX + 16f,
          cursorY + 38f,
          paintDayHeaderTitle,
        )
        val subLine =
          buildString {
            append(destinationLabel)
            append(" • ${transportMode.shortLabel}")
            append(" • ~₹$estimatedBudgetInr / person")
            if (weatherLabel.isNotBlank()) append(" • $weatherLabel")
          }
        canvas.drawText(
          truncateText(subLine, paintHeroSub, contentWidth - 32f),
          marginX + 16f,
          cursorY + 52f,
          paintHeroSub,
        )
      }
      cursorY += headerH + 8f

      // 2. Dedicated Day Hero Photo Banner (matched directly to this Day's itinerary!)
      val dayPhoto = photosByDay[dayIdx] ?: photosByDay.values.firstOrNull()
      if (dayPhoto != null) {
        val photoH = if (isFirstDay) 166f else 198f
        val photoRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + photoH)
        drawCenterCroppedDayPhoto(
          c = canvas,
          item = dayPhoto,
          destRect = photoRect,
          dayNumber = dayPlan.dayNumber,
          totalDays = totalDaysCount,
        )
        cursorY += photoH + 8f
      }

      // 3. Overview KPIs + 6-Step Strip (on Day 1) OR Compact Day Summary Bar (on Days 2..N)
      if (isFirstDay) {
        val kpis =
          listOf(
            "DURATION" to "$days ${if (days == 1) "Day" else "Days"}",
            (if (isHinglish) "SAFAR MODE" else "TRAVEL MODE") to transportMode.shortLabel,
            (if (isHinglish) "EST. KHARCHA" else "EST. BUDGET") to "~₹$estimatedBudgetInr",
            (if (isHinglish) "MAUSAM & PACE" else "SEASON & PACE") to "$bestSeason • ${pace.label}",
          )
        val kpiGap = 8f
        val kpiW = (contentWidth - kpiGap * 3f) / 4f
        val kpiH = 38f
        kpis.forEachIndexed { idx, (label, value) ->
          val left = marginX + idx * (kpiW + kpiGap)
          val rect = RectF(left, cursorY, left + kpiW, cursorY + kpiH)
          paintFill.color = if (idx == 0) goldBg else rowAltBg
          canvas.drawRoundRect(rect, 9f, 9f, paintFill)
          paintStroke.color = if (idx == 0) goldAccent else cardBorder
          canvas.drawRoundRect(rect, 9f, 9f, paintStroke)
          canvas.drawText(label, left + 8f, cursorY + 14f, paintKpiLabel)
          canvas.drawText(truncateText(value, paintKpiValue, kpiW - 16f), left + 8f, cursorY + 29f, paintKpiValue)
        }
        cursorY += kpiH + 7f

        val guideText =
          if (isHinglish) {
            "6-Step Plan Guide: 1. Safar (${transportMode.shortLabel})  ->  2. Hotel Check-in  ->  3. Aas-paas Places & Food  ->  4. New Spots  ->  5. Waterfall  ->  6. Adventure"
          } else {
            "6-Step Crew Guide: 1. Travel (${transportMode.shortLabel})  ->  2. Hotel Check-in  ->  3. Nearby Places & Food  ->  4. New Spots  ->  5. Waterfall  ->  6. Adventure (${budgetTier.label})"
          }
        val guideLayout = buildStaticLayout(guideText, textPaintGuide, (contentWidth - 20f).toInt())
        val guideBoxH = guideLayout.height + 10f
        val guideRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + guideBoxH)
        paintFill.color = goldBg
        canvas.drawRoundRect(guideRect, 9f, 9f, paintFill)
        paintStroke.color = goldAccent
        canvas.drawRoundRect(guideRect, 9f, 9f, paintStroke)
        canvas.save()
        canvas.translate(marginX + 10f, cursorY + 5f)
        guideLayout.draw(canvas)
        canvas.restore()
        cursorY += guideBoxH + 8f
      } else {
        // Compact 3-chip context strip for Days 2..N
        val miniBarRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + 28f)
        paintFill.color = bgCardDark
        canvas.drawRoundRect(miniBarRect, 8f, 8f, paintFill)
        val miniTextPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(235, 238, 245)
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
          }
        val miniLine =
          if (isHinglish) {
            "Din ${dayPlan.dayNumber}/$totalDaysCount  •  Safar: ${transportMode.shortLabel}  •  6-Step Highlight Plan  •  Pace: ${pace.label}"
          } else {
            "Day ${dayPlan.dayNumber} of $totalDaysCount  •  Mode: ${transportMode.shortLabel}  •  6-Stage Highlight Plan  •  Pace: ${pace.label}"
          }
        canvas.drawText(
          truncateText(miniLine, miniTextPaint, contentWidth - 20f),
          marginX + 10f,
          cursorY + 17.5f,
          miniTextPaint,
        )
        cursorY += 36f
      }

      // 4. Day Plan Card (fits cleanly on this Day's page)
      val cardTextWidth = (contentWidth - 28f).toInt()
      val stageBodyWidth = (contentWidth - 52f).toInt()
      val titleLayout = buildStaticLayout(dayPlan.heading, textPaintTitle, cardTextWidth - 62)

      val stageLayouts: List<Triple<StaticLayout?, StaticLayout, Float>> =
        if (dayPlan.stages.isNotEmpty()) {
          dayPlan.stages.map { (stageLabel, stageDesc) ->
            val labelLayout =
              if (stageLabel.isNotBlank()) {
                buildStaticLayout(stageLabel, textPaintStageLabel, stageBodyWidth)
              } else {
                null
              }
            val descLayout = buildStaticLayout(stageDesc, textPaintBody, stageBodyWidth)
            val blockH = (labelLayout?.height?.plus(2f) ?: 0f) + descLayout.height + 9f
            Triple(labelLayout, descLayout, blockH)
          }
        } else {
          val bodyLayout = buildStaticLayout(dayPlan.fallbackBody, textPaintBody, cardTextWidth)
          listOf(Triple(null, bodyLayout, bodyLayout.height + 8f))
        }

      val headerBlockH = maxOf(22f, titleLayout.height.toFloat())
      val totalStagesH = stageLayouts.sumOf { it.third.toDouble() }.toFloat()
      val fullCardHeight = 14f + headerBlockH + 10f + totalStagesH + 8f

      if (cursorY + fullCardHeight <= footerReservedY) {
        // Ideal single-page fit: draw the whole Day X card cleanly on this page
        val cardRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + fullCardHeight)
        paintFill.color = if (isFirstDay) Color.rgb(255, 253, 248) else rowAltBg
        canvas.drawRoundRect(cardRect, 12f, 12f, paintFill)
        paintStroke.color = if (isFirstDay) goldAccent else cardBorder
        canvas.drawRoundRect(cardRect, 12f, 12f, paintStroke)

        val badgeRect = RectF(marginX + 12f, cursorY + 11f, marginX + 60f, cursorY + 31f)
        paintFill.color = goldAccent
        canvas.drawRoundRect(badgeRect, 6f, 6f, paintFill)
        badgePaintText.color = Color.rgb(20, 20, 24)
        badgePaintText.textAlign = Paint.Align.CENTER
        canvas.drawText("DAY ${dayPlan.dayNumber}", badgeRect.centerX(), cursorY + 24.5f, badgePaintText)

        canvas.save()
        canvas.translate(marginX + 68f, cursorY + 13f)
        titleLayout.draw(canvas)
        canvas.restore()

        val divY = cursorY + 14f + headerBlockH + 3f
        paintStroke.color = cardBorder
        canvas.drawLine(marginX + 12f, divY, marginX + contentWidth - 12f, divY, paintStroke)

        var innerY = divY + 9f
        stageLayouts.forEachIndexed { stageIdx, (labelLayout, descLayout, blockH) ->
          if (labelLayout != null) {
            val circleCenterX = marginX + 21f
            val circleCenterY = innerY + 7f
            paintFill.color = goldAccent
            canvas.drawCircle(circleCenterX, circleCenterY, 7.5f, paintFill)
            canvas.drawText("${stageIdx + 1}", circleCenterX, circleCenterY + 3f, numCircleTextPaint)

            canvas.save()
            canvas.translate(marginX + 35f, innerY)
            labelLayout.draw(canvas)
            canvas.restore()

            val descY = innerY + labelLayout.height + 2f
            canvas.save()
            canvas.translate(marginX + 35f, descY)
            descLayout.draw(canvas)
            canvas.restore()
          } else {
            canvas.save()
            canvas.translate(marginX + 14f, innerY)
            descLayout.draw(canvas)
            canvas.restore()
          }
          innerY += blockH
        }
        cursorY += fullCardHeight + 10f
      } else {
        // Fallback pagination only if a user entered unusually long custom text for a single day
        val cardHeaderH = 14f + headerBlockH + 12f
        val hdrRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + cardHeaderH)
        paintFill.color = if (isFirstDay) Color.rgb(255, 253, 248) else rowAltBg
        canvas.drawRoundRect(hdrRect, 10f, 10f, paintFill)
        paintStroke.color = goldAccent
        canvas.drawRoundRect(hdrRect, 10f, 10f, paintStroke)

        val badgeRect = RectF(marginX + 12f, cursorY + 11f, marginX + 60f, cursorY + 31f)
        paintFill.color = goldAccent
        canvas.drawRoundRect(badgeRect, 6f, 6f, paintFill)
        badgePaintText.color = Color.rgb(20, 20, 24)
        badgePaintText.textAlign = Paint.Align.CENTER
        canvas.drawText("DAY ${dayPlan.dayNumber}", badgeRect.centerX(), cursorY + 24.5f, badgePaintText)

        canvas.save()
        canvas.translate(marginX + 68f, cursorY + 13f)
        titleLayout.draw(canvas)
        canvas.restore()
        cursorY += cardHeaderH + 8f

        stageLayouts.forEachIndexed { stageIdx, (labelLayout, descLayout, blockH) ->
          if (cursorY + blockH + 8f > footerReservedY) {
            drawFooter(canvas, pageNumber, dayPlan.dayNumber, totalDaysCount)
            currentPage?.let { document.finishPage(it) }
            canvas = beginPage()
            cursorY = 30f
          }
          val rowRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + blockH + 4f)
          paintFill.color = rowAltBg
          canvas.drawRoundRect(rowRect, 8f, 8f, paintFill)
          paintStroke.color = cardBorder
          canvas.drawRoundRect(rowRect, 8f, 8f, paintStroke)

          if (labelLayout != null) {
            val circleCenterX = marginX + 21f
            val circleCenterY = cursorY + 11f
            paintFill.color = goldAccent
            canvas.drawCircle(circleCenterX, circleCenterY, 7.5f, paintFill)
            canvas.drawText("${stageIdx + 1}", circleCenterX, circleCenterY + 3f, numCircleTextPaint)

            canvas.save()
            canvas.translate(marginX + 35f, cursorY + 4f)
            labelLayout.draw(canvas)
            canvas.restore()

            canvas.save()
            canvas.translate(marginX + 35f, cursorY + labelLayout.height + 6f)
            descLayout.draw(canvas)
            canvas.restore()
          } else {
            canvas.save()
            canvas.translate(marginX + 14f, cursorY + 4f)
            descLayout.draw(canvas)
            canvas.restore()
          }
          cursorY += blockH + 8f
        }
      }

      // 5. Per-Day Nearby Spot Spotlight Box (uses remaining bottom space elegantly)
      if (nearbySpots.isNotEmpty() && cursorY + 58f <= footerReservedY) {
        val spot = nearbySpots[dayIdx % nearbySpots.size]
        val spotLine =
          buildString {
            append(spot.name)
            if (spot.tag.isNotBlank()) append(" (${spot.tag})")
            if (spot.distance.isNotBlank()) append(" • ${spot.distance}")
            if (spot.description.isNotBlank()) append(" — ${spot.description}")
          }
        val spotLayout = buildStaticLayout(spotLine, textPaintBody, (contentWidth - 24f).toInt())
        val spotBoxH = spotLayout.height + 32f
        if (cursorY + spotBoxH <= footerReservedY) {
          val spotRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + spotBoxH)
          paintFill.color = Color.WHITE
          canvas.drawRoundRect(spotRect, 10f, 10f, paintFill)
          paintStroke.color = cardBorder
          canvas.drawRoundRect(spotRect, 10f, 10f, paintStroke)

          val spotlightHeading =
            if (isHinglish) "Day ${dayPlan.dayNumber} Aas-paas Special Visit"
            else "Day ${dayPlan.dayNumber} Nearby Spotlight"
          canvas.drawText(spotlightHeading, marginX + 12f, cursorY + 17f, textPaintStageLabel)
          canvas.save()
          canvas.translate(marginX + 12f, cursorY + 24f)
          spotLayout.draw(canvas)
          canvas.restore()
          cursorY += spotBoxH
        }
      }

      drawFooter(canvas, pageNumber, dayPlan.dayNumber, totalDaysCount)
      currentPage?.let { document.finishPage(it) }
      currentPage = null
    }

    val pdfDir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
    val safePlace =
      title
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .ifBlank { "trip_crew" }
        .take(28)
    val outFile = File(pdfDir, "traom_${safePlace}_${days}d_photo_itinerary.pdf")
    FileOutputStream(outFile).use { stream ->
      document.writeTo(stream)
    }
    document.close()
    outFile.takeIf { it.exists() && it.length() > 0L }
  }.getOrNull()

fun shareItineraryPdfFile(
  context: Context,
  pdfFile: File,
  placeName: String,
  days: Int,
  language: ItineraryLanguage,
): Boolean =
  runCatching {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
    val caption =
      if (language == ItineraryLanguage.HINGLISH) {
        "TRAOM ${days}-Day Photo Itinerary PDF — $placeName\nPhoto ke sath pura 6-step plan (Safar, Hotel Check-in, Food, Naye Places, Waterfall & Adventure) is PDF mein hai!"
      } else {
        "TRAOM ${days}-Day Photo Itinerary PDF — $placeName\nIllustrated 6-stage crew plan (Travel, Hotel Check-in, Food, New Places, Waterfall & Adventure) attached."
      }
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "TRAOM ${days}-Day Photo Itinerary — $placeName")
        putExtra(Intent.EXTRA_TEXT, caption)
        clipData = ClipData.newRawUri("TRAOM Photo Itinerary PDF", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    val chooser =
      Intent.createChooser(sendIntent, "Share ${days}D Photo Itinerary PDF").apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is android.app.Activity) {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      }
    context.startActivity(chooser)
    true
  }.getOrDefault(false)

fun openItineraryPdfFile(
  context: Context,
  pdfFile: File,
): Boolean =
  runCatching {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
    val viewIntent =
      Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        clipData = ClipData.newRawUri("TRAOM Photo Itinerary PDF", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is android.app.Activity) {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      }
    context.startActivity(viewIntent)
    true
  }.getOrDefault(false)
