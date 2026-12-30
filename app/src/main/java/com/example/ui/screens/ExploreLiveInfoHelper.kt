package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class ExploreLiveWeather(
  val tempC: Int,
  val condition: String,
  val packingTip: String,
)

data class ExploreHowToReach(
  val nearestRail: String,
  val nearestAirport: String,
)

private val MONTH_MAP: Map<String, Int> =
  mapOf(
    "jan" to 1,
    "feb" to 2,
    "mar" to 3,
    "apr" to 4,
    "may" to 5,
    "jun" to 6,
    "jul" to 7,
    "aug" to 8,
    "sep" to 9,
    "oct" to 10,
    "nov" to 11,
    "dec" to 12,
  )

fun currentMonth1To12(): Int = Calendar.getInstance().get(Calendar.MONTH) + 1

fun currentMonthShortName(month1To12: Int = currentMonth1To12()): String =
  when (month1To12) {
    1 -> "Jan"
    2 -> "Feb"
    3 -> "Mar"
    4 -> "Apr"
    5 -> "May"
    6 -> "Jun"
    7 -> "Jul"
    8 -> "Aug"
    9 -> "Sep"
    10 -> "Oct"
    11 -> "Nov"
    12 -> "Dec"
    else -> "Now"
  }

/**
 * Checks whether a destination's `bestSeason` string (e.g. "Oct – Mar", "May – Oct", "All Year")
 * includes the given calendar month (1 = Jan .. 12 = Dec).
 */
fun isDestinationBestInMonth(bestSeason: String, month1To12: Int = currentMonth1To12()): Boolean {
  val lower = bestSeason.trim().lowercase(Locale.ROOT)
  if (lower.isBlank() || "all year" in lower || "year round" in lower) return true
  val tokens = Regex("[a-z]{3}").findAll(lower).mapNotNull { MONTH_MAP[it.value] }.toList()
  if (tokens.isEmpty()) return true
  if (tokens.size == 1) return tokens[0] == month1To12
  val start = tokens[0]
  val end = tokens[1]
  return if (start <= end) {
    month1To12 in start..end
  } else {
    // Wrap-around winter range such as Oct (10) – Mar (3)
    month1To12 >= start || month1To12 <= end
  }
}

internal fun mapWmoWeatherCode(code: Int, tempC: Int): Pair<String, String> {
  val condition =
    when (code) {
      0 -> if (tempC <= 10) "Clear & Cold" else if (tempC >= 32) "Sunny & Warm" else "Clear Sky"
      1, 2 -> if (tempC <= 10) "Partly Cloudy" else "Pleasant"
      3 -> "Overcast"
      45, 48 -> "Misty / Foggy"
      51, 53, 55, 56, 57 -> "Light Drizzle"
      61, 63, 65, 66, 67, 80, 81, 82 -> "Rain Showers"
      71, 73, 75, 77, 85, 86 -> "Snowfall"
      95, 96, 99 -> "Thunderstorm"
      else -> if (tempC <= 12) "Cool" else "Pleasant"
    }
  val packingTip =
    when {
      code in listOf(71, 73, 75, 77, 85, 86) || tempC <= 8 -> "Carry heavy jacket, thermals & warm cap"
      code in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99) ->
        "Carry umbrella, rain poncho & grip footwear"
      tempC in 9..17 -> "Light jacket or hoodie for mornings & nights"
      tempC >= 32 -> "Pack light cottons, cap & sunscreen"
      else -> "Pleasant weather — comfy wear & light layer"
    }
  return condition to packingTip
}

object ExploreWeatherCache {
  private val cache = ConcurrentHashMap<String, ExploreLiveWeather>()

  suspend fun fetchLiveWeather(place: ExploreDestination): ExploreLiveWeather? {
    cache[place.id]?.let { return it }
    return withContext(Dispatchers.IO) {
      val localPt =
        TravelRoutePricingEngine.findLocalCoords(place.name, place)
          ?: TravelRoutePricingEngine.resolveCoordinatesOnline("${place.name}, ${place.region}")
          ?: return@withContext null
      val urlStr =
        String.format(
          Locale.US,
          "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code",
          localPt.lat,
          localPt.lon,
        )
      val body =
        runCatching {
          val conn =
            (URL(urlStr).openConnection() as HttpURLConnection).apply {
              requestMethod = "GET"
              connectTimeout = 5000
              readTimeout = 5000
              setRequestProperty("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
            }
          if (conn.responseCode in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
          } else {
            null
          }
        }.getOrNull() ?: return@withContext null

      runCatching {
        val current = JSONObject(body).optJSONObject("current") ?: return@runCatching null
        val tempC = current.optDouble("temperature_2m", Double.NaN)
        if (tempC.isNaN()) return@runCatching null
        val roundedTemp = tempC.roundToInt()
        val wmoCode = current.optInt("weather_code", 0)
        val (condition, tip) = mapWmoWeatherCode(wmoCode, roundedTemp)
        ExploreLiveWeather(tempC = roundedTemp, condition = condition, packingTip = tip).also {
          cache[place.id] = it
        }
      }.getOrNull()
    }
  }
}

fun resolveHowToReach(place: ExploreDestination): ExploreHowToReach {
  val id = place.id.lowercase(Locale.ROOT)
  val reg = place.region.lowercase(Locale.ROOT)
  return when (id) {
    "kedarnath" -> ExploreHowToReach("Rishikesh / Haridwar Jn", "Dehradun Airport (DED)")
    "badrinath" -> ExploreHowToReach("Rishikesh / Haridwar Jn", "Dehradun Airport (DED)")
    "gangotri" -> ExploreHowToReach("Rishikesh / Dehradun Stn", "Dehradun Airport (DED)")
    "vaishnodevi" -> ExploreHowToReach("Shri Mata Vaishno Devi Katra", "Jammu Airport (IXJ)")
    "amarnath" -> ExploreHowToReach("Jammu Tawi / Udhampur", "Srinagar Airport (SXR)")
    "amritsar" -> ExploreHowToReach("Amritsar Jn (ASR)", "Sri Guru Ram Dass Jee (ATQ)")
    "khatushyam" -> ExploreHowToReach("Ringas Jn (17 km)", "Jaipur Airport (JAI)")
    "kainchidham" -> ExploreHowToReach("Kathgodam Stn (38 km)", "Pantnagar Airport (PGH)")
    "tirupati" -> ExploreHowToReach("Tirupati Main (TPTY)", "Tirupati Airport (TIR)")
    "shirdi" -> ExploreHowToReach("Sainagar Shirdi (SNSI)", "Shirdi Airport (SAG)")
    "nashik" -> ExploreHowToReach("Nashik Road (NK)", "Nashik Ozar Airport (ISK)")
    "omkareshwar" -> ExploreHowToReach("Omkareshwar Road / Indore", "Indore Airport (IDR)")
    "prayagraj" -> ExploreHowToReach("Prayagraj Jn (PRYJ)", "Prayagraj Airport (IXD)")
    "chitrakoot" -> ExploreHowToReach("Chitrakootdham Karwi", "Prayagraj / Khajuraho")
    "deoghar" -> ExploreHowToReach("Jasidih Jn (7 km)", "Deoghar Airport (DGH)")
    "kamakhya" -> ExploreHowToReach("Kamakhya / Guwahati Jn", "Guwahati Airport (GAU)")
    "ajmer" -> ExploreHowToReach("Ajmer Jn (AII)", "Kishangarh / Jaipur Airport")
    "mehandipur" -> ExploreHowToReach("Bandikui / Dausa Jn", "Jaipur Airport (JAI)")
    "jwalaji" -> ExploreHowToReach("Amb Andaura / Pathankot", "Kangra Gaggal (DHM)")
    "srisailam" -> ExploreHowToReach("Markapur Road / Kurnool", "Hyderabad Airport (HYD)")
    "bhimashankar" -> ExploreHowToReach("Pune Jn / Karjat Stn", "Pune Airport (PNQ)")
    "vindhyachal" -> ExploreHowToReach("Vindhyachal / Mirzapur", "Varanasi Airport (VNS)")
    "haridwar" -> ExploreHowToReach("Haridwar Jn (HW)", "Dehradun Airport (DED)")
    "rishikesh" -> ExploreHowToReach("Yog Nagari Rishikesh", "Dehradun Airport (DED)")
    "varanasi" -> ExploreHowToReach("Varanasi Jn / Banaras", "Lal Bahadur Shastri (VNS)")
    "ayodhya" -> ExploreHowToReach("Ayodhya Dham Jn (AY)", "Maharishi Valmiki (AYJ)")
    "mathura" -> ExploreHowToReach("Mathura Jn (MTJ)", "Agra / Delhi IGI Airport")
    "ujjain" -> ExploreHowToReach("Ujjain Jn (UJN)", "Indore Airport (IDR)")
    "somnath" -> ExploreHowToReach("Veraval / Somnath Stn", "Diu / Rajkot Airport")
    "manali" -> ExploreHowToReach("Chandigarh / Joginder Nagar", "Kullu Bhuntar (KUU)")
    "shimla" -> ExploreHowToReach("Kalka + Toy Train / Shimla", "Shimla / Chandigarh")
    "nainital" -> ExploreHowToReach("Kathgodam Stn (34 km)", "Pantnagar Airport (PGH)")
    "mussoorie" -> ExploreHowToReach("Dehradun Stn (34 km)", "Dehradun Airport (DED)")
    "leh", "pangong", "tsomoriri", "zanskar" -> ExploreHowToReach("Jammu Tawi / Chandigarh", "Leh Kushok Bakula (IXL)")
    "srinagar", "gulmarg", "pahalgam", "sonamarg" -> ExploreHowToReach("Jammu Tawi / Katra", "Srinagar Airport (SXR)")
    "northgoa", "southgoa" -> ExploreHowToReach("Madgaon / Thivim Stn", "Goa Mopa / Dabolim")
    "mumbai" -> ExploreHowToReach("Mumbai CSMT / LTT / MMCT", "Mumbai Airport (BOM)")
    "bengaluru" -> ExploreHowToReach("KSR Bengaluru / SMVB", "Kempegowda Intl (BLR)")
    "kolkata", "dakshineswar" -> ExploreHowToReach("Howrah / Sealdah Jn", "Kolkata Airport (CCU)")
    "delhi" -> ExploreHowToReach("New Delhi / NZM / ANVT", "Delhi IGI Airport (DEL)")
    "jaipur" -> ExploreHowToReach("Jaipur Jn (JP)", "Jaipur Airport (JAI)")
    "udaipur" -> ExploreHowToReach("Udaipur City (UDZ)", "Maharana Pratap (UDR)")
    "puri" -> ExploreHowToReach("Puri Railway Stn (PURI)", "Bhubaneswar Airport (BBI)")
    "dhanushkodi" -> ExploreHowToReach("Rameswaram Stn (RMM)", "Madurai Airport (IXM)")
    else ->
      when {
        "uttarakhand" in reg || "kumaon" in reg -> ExploreHowToReach("Haridwar / Kathgodam Jn", "Dehradun / Pantnagar")
        "himachal" in reg || "hp" in reg -> ExploreHowToReach("Chandigarh / Pathankot", "Chandigarh / Kangra")
        "kerala" in reg -> ExploreHowToReach("Ernakulam / Trivandrum", "Kochi / Trivandrum")
        "rajasthan" in reg -> ExploreHowToReach("Nearest District Jn", "Jaipur / Udaipur / Jodhpur")
        "maharashtra" in reg -> ExploreHowToReach("Pune / Mumbai / Konkan Rail", "Mumbai / Pune Airport")
        "karnataka" in reg -> ExploreHowToReach("Bengaluru / Mysuru / Mangalore", "Bengaluru / Mangalore")
        "tamil nadu" in reg -> ExploreHowToReach("Chennai / Madurai / Coimbatore", "Chennai / Madurai")
        "andaman" in reg -> ExploreHowToReach("Port Blair Ferry Port", "Port Blair Airport (IXZ)")
        "lakshadweep" in reg -> ExploreHowToReach("Kochi Ship Terminal", "Agatti Airport (AGX)")
        "sikkim" in reg || "darjeeling" in reg || "kalimpong" in reg -> ExploreHowToReach("New Jalpaiguri (NJP)", "Bagdogra Airport (IXB)")
        "meghalaya" in reg || "assam" in reg || "arunachal" in reg -> ExploreHowToReach("Guwahati Jn (GHY)", "Guwahati Airport (GAU)")
        "nagaland" in reg -> ExploreHowToReach("Dimapur Stn (DMV)", "Dimapur Airport (DMU)")
        "manipur" in reg -> ExploreHowToReach("Dimapur / Jiribam Stn", "Imphal Airport (IMF)")
        "mizoram" in reg -> ExploreHowToReach("Bairabi / Silchar Stn", "Lengpui Aizawl (AJL)")
        "tripura" in reg -> ExploreHowToReach("Agartala / Kumarghat Stn", "Agartala Airport (IXA)")
        "chhattisgarh" in reg -> ExploreHowToReach("Jagdalpur / Raipur Jn", "Raipur / Jagdalpur Airport")
        "jharkhand" in reg -> ExploreHowToReach("Ranchi / Daltonganj Stn", "Ranchi Airport (IXR)")
        "bihar" in reg -> ExploreHowToReach("Patna / Gaya / Rajgir Stn", "Patna / Gaya Airport")
        "odisha" in reg -> ExploreHowToReach("Bhubaneswar / Puri / Cuttack", "Bhubaneswar Airport (BBI)")
        "madhya pradesh" in reg -> ExploreHowToReach("Bhopal / Jabalpur / Katni Jn", "Bhopal / Indore / Jabalpur")
        "gujarat" in reg || "kutch" in reg -> ExploreHowToReach("Ahmedabad / Bhuj / Rajkot", "Ahmedabad / Bhuj Airport")
        "uttar pradesh" in reg -> ExploreHowToReach("Lucknow / Varanasi / Agra Jn", "Lucknow / Varanasi Airport")
        "haryana" in reg || "chandigarh" in reg -> ExploreHowToReach("Chandigarh / Ambala / Kurukshetra", "Chandigarh / Delhi IGI")
        "punjab" in reg -> ExploreHowToReach("Amritsar / Jalandhar Jn", "Amritsar / Chandigarh")
        "telangana" in reg -> ExploreHowToReach("Secunderabad / Warangal Jn", "Hyderabad Airport (HYD)")
        "andhra" in reg -> ExploreHowToReach("Visakhapatnam / Vijayawada", "Visakhapatnam / Tirupati")
        "goa" in reg -> ExploreHowToReach("Madgaon / Thivim Stn", "Goa Mopa / Dabolim")
        "daman" in reg || "diu" in reg || "silvassa" in reg || "dadra" in reg -> ExploreHowToReach("Vapi / Veraval Stn", "Surat / Diu / Mumbai")
        "puducherry" in reg || "pondicherry" in reg -> ExploreHowToReach("Puducherry / Villupuram Jn", "Puducherry / Chennai (MAA)")
        "west bengal" in reg -> ExploreHowToReach("Howrah / Sealdah / NJP", "Kolkata (CCU) / Bagdogra")
        "jammu" in reg || "kashmir" in reg -> ExploreHowToReach("Jammu Tawi / Katra Stn", "Srinagar (SXR) / Jammu (IXJ)")
        "ladakh" in reg -> ExploreHowToReach("Jammu Tawi / Chandigarh", "Leh Kushok Bakula (IXL)")
        "delhi" in reg -> ExploreHowToReach("New Delhi / NZM / ANVT", "Delhi IGI Airport (DEL)")
        else -> ExploreHowToReach("${place.name.substringBefore("&").trim()} Rail Stn", "Nearest Regional Airport")
      }
  }
}

fun openPlaceInGoogleMaps(context: Context, placeName: String, region: String): Boolean {
  val query = URLEncoder.encode("$placeName, $region, India", "UTF-8")
  val geoOpened =
    runCatching {
      val geoIntent =
        Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query")).apply {
          setPackage("com.google.android.apps.maps")
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(geoIntent)
      true
    }.getOrDefault(false)
  if (geoOpened) return true

  return runCatching {
    val webIntent =
      Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$query")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(webIntent)
    true
  }.getOrDefault(false)
}

fun shareCustomItinerary(
  context: Context,
  place: ExploreDestination,
  days: Int?,
  steps: List<String>,
): Boolean {
  val headerLine =
    if (days != null && steps.isNotEmpty()) {
      "✨ TRAOM ${days}-Day Trip Plan: ${place.name} (${place.region})"
    } else {
      "✨ TRAOM Travel Pick: ${place.name} (${place.region})"
    }
  val body =
    buildString {
      appendLine(headerLine)
      appendLine("Best Season: ${place.bestSeason}")
      appendLine()
      if (days != null && steps.isNotEmpty()) {
        steps.forEach { step ->
          appendLine("• $step")
        }
      } else {
        appendLine(place.highlight)
        val spots = place.nearbyHighlights.take(4).joinToString(", ") { it.name }
        if (spots.isNotBlank()) {
          appendLine()
          appendLine("Top Nearby Spots: $spots")
        }
      }
      appendLine()
      append("Planned on TRAOM")
    }
  return runCatching {
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${place.name} Trip Itinerary")
        putExtra(Intent.EXTRA_TEXT, body)
      }
    val chooser =
      Intent.createChooser(sendIntent, "Share ${place.name} Itinerary").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(chooser)
    true
  }.getOrDefault(false)
}
