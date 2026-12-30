package com.example.ui.screens

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Live All-India destination discovery engine backed by Wikipedia Geo/MediaWiki APIs
 * and OpenStreetMap Nominatim (restricted to India), enabling users to discover any of
 * India's 15,000+ tourist spots, 3,690+ ASI monuments, 106+ National Parks, and 570+
 * Wildlife Sanctuaries directly inside Explore.
 */
object AllIndiaPlaceSearchEngine {
  private val searchCache = ConcurrentHashMap<String, List<ExploreDestination>>()
  private val browseCache = ConcurrentHashMap<String, List<ExploreDestination>>()
  private val nearbyCache = ConcurrentHashMap<String, List<NearbyAttraction>>()

  private val EXCLUDED_TITLE_TOKENS =
    listOf(
      "list of ",
      "category:",
      "(disambiguation)",
      "constituency",
      "lok sabha",
      "vidhan sabha",
      "municipal corporation",
      "election",
      "railway station",
      "express (train)",
      "airport",
      "demographics of",
      "history of ",
      "economy of ",
      "climate of ",
      "politics of ",
      "geography of ",
      "transport in ",
      "cuisine of ",
    )

  private val EXCLUDED_DESC_TOKENS =
    listOf(
      "politician",
      "actor",
      "actress",
      "cricketer",
      "footballer",
      "film",
      "television series",
      "album",
      "song",
      "novel",
      "newspaper",
      "company",
      "airline",
      "political party",
      "assembly constituency",
      "parliamentary constituency",
      "wikimedia list article",
      "disambiguation page",
    )

  private val TRAVEL_SIGNAL_TOKENS =
    listOf(
      "temple",
      "mandir",
      "fort",
      "palace",
      "monument",
      "cave",
      "caves",
      "stupa",
      "tomb",
      "mosque",
      "church",
      "gurudwara",
      "monastery",
      "national park",
      "wildlife sanctuary",
      "tiger reserve",
      "biosphere",
      "bird sanctuary",
      "waterfall",
      "falls",
      "lake",
      "beach",
      "island",
      "hill station",
      "valley",
      "pass",
      "peak",
      "mountain",
      "glacier",
      "dam",
      "garden",
      "museum",
      "heritage",
      "unesco",
      "archaeological",
      "ruins",
      "ghat",
      "river",
      "canyon",
      "gorge",
      "forest",
      "town",
      "city",
      "village",
      "pilgrimage",
      "shrine",
      "ashram",
      "sanctuary",
      "reserve",
      "citadel",
      "stepwell",
      "baoli",
      "mahal",
      "dham",
      "jyotirlinga",
    )

  fun isLiveDestination(place: ExploreDestination): Boolean = place.id.startsWith("live_")

  suspend fun searchAllIndiaPlaces(
    rawQuery: String,
    stateFilter: String? = null,
    categoryFilter: String? = null,
    excludeIds: Set<String> = emptySet(),
  ): List<ExploreDestination> {
    val cleanQuery = sanitizeQuery(rawQuery)
    if (cleanQuery.length < 3) return emptyList()

    val cacheKey =
      "${cleanQuery.lowercase(Locale.ROOT)}|${stateFilter.orEmpty().lowercase(Locale.ROOT)}|${categoryFilter.orEmpty().lowercase(Locale.ROOT)}"
    searchCache[cacheKey]?.let { cached ->
      return cached.filter { it.id !in excludeIds }
    }

    val results =
      withContext(Dispatchers.IO) {
        val stateSuffix = stateFilter?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
        val catSuffix =
          when (categoryFilter) {
            "Heritage" -> " monument fort heritage"
            "Wildlife" -> " national park wildlife sanctuary"
            "Spiritual" -> " temple shrine"
            "Mountains" -> " hill station valley"
            "Coast" -> " beach island"
            "Adventure" -> " trek waterfall pass"
            else -> ""
          }
        val wikiQuery =
          buildString {
            append(cleanQuery)
            if (stateSuffix.isNotBlank() && !cleanQuery.contains(stateFilter.orEmpty(), ignoreCase = true)) {
              append(stateSuffix)
            }
            if (catSuffix.isNotBlank() && cleanQuery.length < 18) {
              append(catSuffix)
            }
            if (!cleanQuery.contains("india", ignoreCase = true)) {
              append(" India")
            }
          }

        val collected = LinkedHashMap<String, ExploreDestination>()
        fetchWikipediaIndiaPlaces(
          searchQuery = wikiQuery,
          preferredState = stateFilter,
          preferredCategory = categoryFilter,
          limit = 14,
        ).forEach { dest ->
          collected.putIfAbsent(dest.id, dest)
        }

        // If the scoped query was too strict, run a broader India search
        if (collected.size < 4 && catSuffix.isNotBlank()) {
          fetchWikipediaIndiaPlaces(
            searchQuery = "$cleanQuery$stateSuffix India",
            preferredState = stateFilter,
            preferredCategory = categoryFilter,
            limit = 10,
          ).forEach { dest ->
            collected.putIfAbsent(dest.id, dest)
          }
        }

        // Fallback to OpenStreetMap Nominatim India for smaller towns, local shrines, forts & falls
        if (collected.size < 3) {
          fetchNominatimIndiaPlaces(
            query = "$cleanQuery$stateSuffix",
            preferredState = stateFilter,
            preferredCategory = categoryFilter,
          ).forEach { dest ->
            collected.putIfAbsent(dest.id, dest)
          }
        }

        collected.values
          .filter { candidate ->
            val stateOk = stateFilter.isNullOrBlank() || matchesIndiaState(candidate.region, stateFilter)
            stateOk
          }
          .take(12)
      }

    if (results.isNotEmpty()) {
      searchCache[cacheKey] = results
    }
    return results.filter { it.id !in excludeIds }
  }

  /**
   * Loads live Wikipedia India spots for a chosen State/UT and/or Category
   * (e.g., ASI Historical Monuments, National Parks & Wildlife Sanctuaries, Hill Stations).
   */
  suspend fun discoverLiveIndiaPlaces(
    stateFilter: String?,
    categoryFilter: String?,
    excludeIds: Set<String> = emptySet(),
    excludeNames: Set<String> = emptySet(),
  ): List<ExploreDestination> {
    val normState = stateFilter?.trim().orEmpty()
    val normCat = categoryFilter?.trim().orEmpty().takeUnless { it.equals("All", ignoreCase = true) }.orEmpty()
    val cacheKey = "${normState.lowercase(Locale.ROOT)}|${normCat.lowercase(Locale.ROOT)}"
    browseCache[cacheKey]?.let { cached ->
      return cached.filter { candidate ->
        candidate.id !in excludeIds &&
          excludeNames.none { existing ->
            existing.equals(candidate.name, ignoreCase = true) ||
              existing.contains(candidate.name, ignoreCase = true) ||
              candidate.name.contains(existing, ignoreCase = true)
          }
      }
    }

    val query =
      when {
        normState.isNotBlank() && normCat == "Heritage" ->
          "historical monuments forts archaeological sites $normState India"
        normState.isNotBlank() && normCat == "Wildlife" ->
          "national park wildlife sanctuary tiger reserve $normState India"
        normState.isNotBlank() && normCat == "Spiritual" ->
          "famous temples shrines pilgrimage $normState India"
        normState.isNotBlank() && normCat == "Mountains" ->
          "hill station valley waterfall peaks $normState India"
        normState.isNotBlank() && normCat == "Coast" ->
          "beaches coastal islands lighthouse $normState India"
        normState.isNotBlank() && normCat == "Adventure" ->
          "trekking caves waterfalls adventure $normState India"
        normState.isNotBlank() && normCat == "Offbeat" ->
          "scenic waterfalls lakes villages heritage $normState India"
        normState.isNotBlank() ->
          "tourist attractions monuments national parks temples $normState India"
        normCat == "Heritage" ->
          "ASI protected monuments ancient forts stepwells caves India"
        normCat == "Wildlife" ->
          "wildlife sanctuary national park biosphere reserve India"
        normCat == "Spiritual" ->
          "ancient temples jyotirlinga shakti peetha monasteries India"
        normCat == "Mountains" ->
          "hidden hill stations valleys mountain passes India"
        normCat == "Coast" ->
          "scenic beaches islands coastal forts India"
        normCat == "Adventure" ->
          "famous Himalayan treks waterfalls canyon caves India"
        normCat == "Offbeat" ->
          "offbeat hidden travel destinations waterfalls lakes India"
        else ->
          "famous heritage monuments national parks tourist places India"
      }

    val fetched =
      withContext(Dispatchers.IO) {
        fetchWikipediaIndiaPlaces(
          searchQuery = query,
          preferredState = normState.ifBlank { null },
          preferredCategory = normCat.ifBlank { null },
          limit = 16,
        ).filter { candidate ->
          normState.isBlank() || matchesIndiaState(candidate.region, normState)
        }
      }

    if (fetched.isNotEmpty()) {
      browseCache[cacheKey] = fetched
    }

    return fetched.filter { candidate ->
      candidate.id !in excludeIds &&
        excludeNames.none { existing ->
          existing.equals(candidate.name, ignoreCase = true) ||
            existing.contains(candidate.name, ignoreCase = true) ||
            candidate.name.contains(existing, ignoreCase = true)
        }
    }
  }

  private fun sanitizeQuery(raw: String): String =
    raw.trim()
      .replace(Regex("[^\\p{L}\\p{N}\\s,&'-]"), " ")
      .replace(Regex("\\s+"), " ")
      .take(64)

  private fun fetchWikipediaIndiaPlaces(
    searchQuery: String,
    preferredState: String?,
    preferredCategory: String?,
    limit: Int,
  ): List<ExploreDestination> {
    val encoded = URLEncoder.encode(searchQuery, "UTF-8")
    val urlStr =
      "https://en.wikipedia.org/w/api.php?action=query&format=json&generator=search" +
        "&gsrsearch=$encoded&gsrnamespace=0&gsrlimit=$limit" +
        "&prop=pageimages|extracts|coordinates|description&piprop=thumbnail&pithumbsize=640" +
        "&exintro=1&explaintext=1&exsentences=2&redirects=1"

    val rawJson = httpGet(urlStr) ?: return emptyList()
    val pagesObj = runCatching { JSONObject(rawJson).optJSONObject("query")?.optJSONObject("pages") }.getOrNull()
      ?: return emptyList()

    val rankedPages = mutableListOf<Pair<Int, JSONObject>>()
    val keys = pagesObj.keys()
    while (keys.hasNext()) {
      val page = pagesObj.optJSONObject(keys.next()) ?: continue
      val idx = page.optInt("index", 999)
      rankedPages.add(idx to page)
    }
    rankedPages.sortBy { it.first }

    val out = mutableListOf<ExploreDestination>()
    for ((_, page) in rankedPages) {
      val title = page.optString("title").trim()
      if (title.length < 3) continue
      val lowerTitle = title.lowercase(Locale.ROOT)
      if (EXCLUDED_TITLE_TOKENS.any { lowerTitle.contains(it) }) continue

      val desc = page.optString("description").trim()
      val extract = page.optString("extract").replace(Regex("\\s+"), " ").trim()
      val lowerDesc = desc.lowercase(Locale.ROOT)
      if (EXCLUDED_DESC_TOKENS.any { lowerDesc.contains(it) }) continue

      val coords = page.optJSONArray("coordinates")?.optJSONObject(0)
      val lat = coords?.optDouble("lat", Double.NaN) ?: Double.NaN
      val lon = coords?.optDouble("lon", Double.NaN) ?: Double.NaN
      val hasCoords = !lat.isNaN() && !lon.isNaN()
      val inIndiaCoords = hasCoords && lat in 6.4..37.6 && lon in 67.8..97.6
      if (hasCoords && !inIndiaCoords) continue

      val combinedText = "$title $desc $extract".lowercase(Locale.ROOT)
      val detectedState = detectStateFromText(combinedText)
      val mentionsIndia =
        "india" in combinedText ||
          "indian" in combinedText ||
          detectedState != null
      if (!inIndiaCoords && !mentionsIndia) continue

      val hasTravelSignal =
        TRAVEL_SIGNAL_TOKENS.any { combinedText.contains(it) } ||
          inIndiaCoords
      if (!hasTravelSignal) continue

      val wikiSlug = title.replace(' ', '_')
      val thumbUrl = page.optJSONObject("thumbnail")?.optString("source")?.trim().orEmpty()
      if (thumbUrl.isNotBlank()) {
        DestinationPhotoCache.seedThumbnail(wikiSlug, thumbUrl)
      }

      val region = detectedState ?: preferredState?.takeIf { it.isNotBlank() } ?: "India"
      val category = classifyCategory(combinedText, preferredCategory)
      val cleanHighlight =
        extract.takeIf { it.length >= 24 }
          ?: desc.replaceFirstChar { it.uppercaseChar() }.takeIf { it.length >= 12 }
          ?: "Discover $title in $region — check live weather, nearby highlights & custom itinerary."

      val id = buildLiveId(title)
      out.add(
        ExploreDestination(
          id = id,
          name = title,
          region = region,
          category = category,
          bestSeason = inferBestSeason(region, category),
          budgetHint = inferBudgetHint(region, category),
          highlight = cleanHighlight.take(190),
          coverKey = inferCoverKey(category),
          wikiTitle = wikiSlug,
        ),
      )
    }
    return out
  }

  private fun fetchNominatimIndiaPlaces(
    query: String,
    preferredState: String?,
    preferredCategory: String?,
  ): List<ExploreDestination> {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val urlStr =
      "https://nominatim.openstreetmap.org/search?format=jsonv2&countrycodes=in&addressdetails=1&limit=6&q=$encoded"
    val rawJson = httpGet(urlStr) ?: return emptyList()
    val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()

    val out = mutableListOf<ExploreDestination>()
    val seenNames = HashSet<String>()
    for (i in 0 until arr.length()) {
      val item = arr.optJSONObject(i) ?: continue
      val displayName = item.optString("display_name").trim()
      val primaryName = item.optString("name").trim().ifBlank { displayName.substringBefore(",").trim() }
      if (primaryName.length < 3 || !seenNames.add(primaryName.lowercase(Locale.ROOT))) continue

      val address = item.optJSONObject("address")
      val stateRaw =
        address?.optString("state")?.takeIf { it.isNotBlank() }
          ?: address?.optString("state_district")?.takeIf { it.isNotBlank() }
          ?: preferredState
          ?: "India"
      val region = resolveCanonicalIndiaState(stateRaw)
      val typeLabel = item.optString("type").replace('_', ' ').trim()
      val classLabel = item.optString("class").replace('_', ' ').trim()
      val combined = "$primaryName $typeLabel $classLabel $displayName".lowercase(Locale.ROOT)
      val category = classifyCategory(combined, preferredCategory)
      val wikiGuess = primaryName.replace(' ', '_')

      out.add(
        ExploreDestination(
          id = buildLiveId("$primaryName $region"),
          name = primaryName,
          region = region,
          category = category,
          bestSeason = inferBestSeason(region, category),
          budgetHint = inferBudgetHint(region, category),
          highlight =
            "Explore $primaryName in $region${if (typeLabel.isNotBlank()) " ($typeLabel)" else ""} — view live weather, route map & AI trip plan.",
          coverKey = inferCoverKey(category),
          wikiTitle = wikiGuess,
        ),
      )
    }
    return out
  }

  private fun buildLiveId(seed: String): String {
    val slug =
      seed.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(42)
    return "live_${slug.ifBlank { "india_spot" }}"
  }

  private fun detectStateFromText(lowerText: String): String? {
    for (state in ALL_INDIA_STATES_AND_UTS) {
      val nameLower = state.name.lowercase(Locale.ROOT)
      if (lowerText.contains(nameLower)) return state.name
      if (state.matchTokens.any { token -> token.length >= 5 && lowerText.contains(token) }) {
        return state.name
      }
    }
    return null
  }

  private fun classifyCategory(lowerText: String, preferredCategory: String?): String =
    when {
      listOf("national park", "wildlife sanctuary", "tiger reserve", "bird sanctuary", "biosphere", "safari", "sanctuary")
        .any { it in lowerText } -> "Wildlife"
      listOf("temple", "mandir", "shrine", "jyotirlinga", "dham", "gurudwara", "monastery", "dargah", "pilgrimage", "ashram", "stupa", "church", "mosque")
        .any { it in lowerText } -> "Spiritual"
      listOf("fort", "palace", "monument", "unesco", "archaeological", "ruins", "tomb", "caves", "rock-cut", "stepwell", "citadel", "mahal", "heritage", "museum")
        .any { it in lowerText } -> "Heritage"
      listOf("beach", "island", "lagoon", "coast", "coastal", "sea ", "lighthouse", "backwater", "harbour")
        .any { it in lowerText } -> "Coast"
      listOf("trek", "pass", "glacier", "canyon", "rafting", "paragliding", "climb", "peak")
        .any { it in lowerText } -> "Adventure"
      listOf("hill station", "valley", "mountain", "himalaya", "ghats", "plateau", "waterfall", "falls")
        .any { it in lowerText } -> "Mountains"
      !preferredCategory.isNullOrBlank() && !preferredCategory.equals("All", ignoreCase = true) ->
        preferredCategory
      else -> "Offbeat"
    }

  private fun inferCoverKey(category: String): String =
    when (category) {
      "Coast" -> "coast"
      "Heritage", "Spiritual" -> "hero"
      else -> "mountains"
    }

  private fun inferBestSeason(region: String, category: String): String {
    val r = region.lowercase(Locale.ROOT)
    return when {
      "ladakh" in r || "himachal" in r || "sikkim" in r || "jammu" in r || "kashmir" in r -> "Apr – Oct"
      "uttarakhand" in r || "arunachal" in r || "nagaland" in r || "manipur" in r || "mizoram" in r || "meghalaya" in r ->
        "Oct – May"
      category == "Wildlife" -> "Nov – Jun"
      category == "Coast" -> "Oct – Mar"
      else -> "Oct – Mar"
    }
  }

  private fun inferBudgetHint(region: String, category: String): String {
    val r = region.lowercase(Locale.ROOT)
    return when {
      "ladakh" in r || "andaman" in r || "lakshadweep" in r -> "₹16,500"
      "arunachal" in r || "nagaland" in r || "manipur" in r || "mizoram" in r || "sikkim" in r -> "₹12,500"
      category == "Wildlife" -> "₹10,500"
      category == "Mountains" || category == "Adventure" -> "₹8,500"
      else -> "₹6,500"
    }
  }

  private fun httpGet(urlStr: String): String? =
    runCatching {
      val conn =
        (URL(urlStr).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 6000
          readTimeout = 6000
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

  /**
   * Fetches live nearby tourist spots around [place] via Wikipedia GeoSearch (10 km radius)
   * + regional Wikipedia attraction search, merged with curated spots so every destination
   * always provides at least [minCount] (5+) real nearby visit spots with live photos.
   */
  suspend fun fetchLiveNearbyAttractions(
    place: ExploreDestination,
    minCount: Int = MIN_NEARBY_VISIT_SPOTS,
    maxCount: Int = 8,
    forceRefresh: Boolean = false,
  ): List<NearbyAttraction> {
    val cacheKey = place.id.lowercase(Locale.ROOT)
    if (!forceRefresh) {
      nearbyCache[cacheKey]?.takeIf { it.size >= minCount }?.let { return it }
    } else {
      nearbyCache.remove(cacheKey)
    }

    val baseLocal =
      if (place.nearbyPlaces.isNotEmpty()) {
        place.nearbyPlaces
      } else if (place.id in curatedNearbyIds()) {
        place.nearbyHighlights.filterNot { it.distance.equals("Regional", ignoreCase = true) }
      } else {
        emptyList()
      }

    val liveDiscovered =
      withContext(Dispatchers.IO) {
        val collected = LinkedHashMap<String, NearbyAttraction>()
        val selfNorm = place.name.lowercase(Locale.ROOT)
        val selfWikiNorm = place.wikiTitle.replace('_', ' ').lowercase(Locale.ROOT)

        fun acceptSpot(spot: NearbyAttraction) {
          val norm = spot.name.lowercase(Locale.ROOT)
          if (norm == selfNorm || norm == selfWikiNorm) return
          if (selfNorm.contains(norm) && norm.length >= 4) return
          if (baseLocal.any { it.name.equals(spot.name, ignoreCase = true) }) return
          collected.putIfAbsent(norm, spot)
        }

        val coords =
          TravelRoutePricingEngine.findLocalCoords(place.name, place)
            ?: TravelRoutePricingEngine.resolveCoordinatesOnline("${place.name}, ${place.region}")
        if (coords != null) {
          fetchWikipediaGeoNearby(coords.lat, coords.lon, place.region).forEach(::acceptSpot)
        }

        if (baseLocal.size + collected.size < minCount) {
          val cleanPlace = place.name.substringBefore("&").substringBefore("(").trim()
          val cleanRegion = resolveCanonicalIndiaState(place.region)
          val query = "tourist attractions temples forts lakes waterfalls near $cleanPlace $cleanRegion India"
          fetchWikipediaIndiaPlaces(
            searchQuery = query,
            preferredState = cleanRegion,
            preferredCategory = null,
            limit = 12,
          ).forEach { dest ->
            acceptSpot(
              NearbyAttraction(
                name = dest.name,
                tag = dest.category,
                distance = "Nearby",
                description = dest.highlight.take(110),
                wikiTitle = dest.wikiTitle,
              ),
            )
          }
        }
        collected.values.toList()
      }

    val merged = LinkedHashMap<String, NearbyAttraction>()
    baseLocal.forEach { merged.putIfAbsent(it.name.lowercase(Locale.ROOT), it) }
    liveDiscovered.forEach { spot ->
      if (merged.size < maxCount) {
        merged.putIfAbsent(spot.name.lowercase(Locale.ROOT), spot)
      }
    }
    if (merged.size < minCount) {
      val selfNorm = place.name.lowercase(Locale.ROOT)
      fallbackNearbyFor(place).forEach { fallback ->
        val norm = fallback.name.lowercase(Locale.ROOT)
        if (merged.size < minCount && norm != selfNorm && !selfNorm.contains(norm)) {
          merged.putIfAbsent(norm, fallback)
        }
      }
    }

    val finalList = merged.values.toList().take(maxCount)
    if (finalList.isNotEmpty()) {
      nearbyCache[cacheKey] = finalList
    }
    return finalList
  }

  private fun fetchWikipediaGeoNearby(
    lat: Double,
    lon: Double,
    regionHint: String,
  ): List<NearbyAttraction> {
    val coordParam = String.format(Locale.US, "%.4f|%.4f", lat, lon)
    val encodedCoord = URLEncoder.encode(coordParam, "UTF-8")
    val urlStr =
      "https://en.wikipedia.org/w/api.php?action=query&format=json&generator=geosearch" +
        "&ggscoord=$encodedCoord&ggsradius=10000&ggslimit=18" +
        "&prop=pageimages|extracts|description|coordinates&piprop=thumbnail&pithumbsize=560" +
        "&exintro=1&explaintext=1&exsentences=1&redirects=1"

    val rawJson = httpGet(urlStr) ?: return emptyList()
    val pagesObj =
      runCatching { JSONObject(rawJson).optJSONObject("query")?.optJSONObject("pages") }.getOrNull()
        ?: return emptyList()

    val candidates = mutableListOf<Pair<Double, NearbyAttraction>>()
    val keys = pagesObj.keys()
    while (keys.hasNext()) {
      val page = pagesObj.optJSONObject(keys.next()) ?: continue
      val title = page.optString("title").trim()
      if (title.length < 3) continue
      val lowerTitle = title.lowercase(Locale.ROOT)
      if (EXCLUDED_TITLE_TOKENS.any { lowerTitle.contains(it) }) continue

      val desc = page.optString("description").trim()
      val extract = page.optString("extract").replace(Regex("\\s+"), " ").trim()
      val lowerDesc = desc.lowercase(Locale.ROOT)
      if (EXCLUDED_DESC_TOKENS.any { lowerDesc.contains(it) }) continue

      val combined = "$title $desc $extract".lowercase(Locale.ROOT)
      if (!TRAVEL_SIGNAL_TOKENS.any { combined.contains(it) }) continue

      val pCoord = page.optJSONArray("coordinates")?.optJSONObject(0)
      val pLat = pCoord?.optDouble("lat", Double.NaN) ?: Double.NaN
      val pLon = pCoord?.optDouble("lon", Double.NaN) ?: Double.NaN
      val distKm =
        if (!pLat.isNaN() && !pLon.isNaN()) haversineKm(lat, lon, pLat, pLon) else 5.0
      val distLabel =
        when {
          distKm < 1.0 -> "${(distKm * 1000).toInt().coerceAtLeast(200)} m"
          distKm < 10.0 -> String.format(Locale.US, "%.1f km", distKm)
          else -> "${distKm.toInt()} km"
        }

      val wikiSlug = title.replace(' ', '_')
      val thumbUrl = page.optJSONObject("thumbnail")?.optString("source")?.trim().orEmpty()
      if (thumbUrl.isNotBlank()) {
        DestinationPhotoCache.seedThumbnail(wikiSlug, thumbUrl)
      }

      val tag = classifyNearbyTag(combined)
      val cleanDesc =
        extract.takeIf { it.length >= 20 }
          ?: desc.replaceFirstChar { it.uppercaseChar() }.takeIf { it.length >= 10 }
          ?: "Popular nearby $tag in $regionHint."

      candidates.add(
        distKm to
          NearbyAttraction(
            name = title,
            tag = tag,
            distance = distLabel,
            description = cleanDesc.take(110),
            wikiTitle = wikiSlug,
          ),
      )
    }

    return candidates.sortedBy { it.first }.map { it.second }.take(8)
  }

  private fun classifyNearbyTag(lowerText: String): String =
    when {
      "temple" in lowerText || "mandir" in lowerText || "shrine" in lowerText || "monastery" in lowerText -> "Sacred Spot"
      "fort" in lowerText || "palace" in lowerText || "citadel" in lowerText || "mahal" in lowerText -> "Heritage Fort"
      "national park" in lowerText || "sanctuary" in lowerText || "reserve" in lowerText -> "Wildlife"
      "waterfall" in lowerText || "falls" in lowerText -> "Waterfall"
      "lake" in lowerText || "dam" in lowerText || "river" in lowerText || "ghat" in lowerText -> "Waterfront"
      "beach" in lowerText || "island" in lowerText -> "Coastal"
      "cave" in lowerText || "stupa" in lowerText || "monument" in lowerText || "museum" in lowerText -> "Monument"
      "hill" in lowerText || "peak" in lowerText || "valley" in lowerText || "pass" in lowerText -> "Scenic Point"
      else -> "Local Gem"
    }

  private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a =
      sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    return 2.0 * r * atan2(sqrt(a), sqrt(1.0 - a))
  }
}
