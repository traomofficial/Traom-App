package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class GeoPoint(
  val lat: Double,
  val lon: Double,
  val label: String = "",
)

data class RailheadHub(
  val stationName: String,
  val stationCode: String,
  val lat: Double,
  val lon: Double,
  val lastMileBusOneWayInr: Int,
  val lastMileNote: String = "",
)

enum class IrctcTrainClass(
  val code: String,
  val label: String,
  val irctcBadge: String,
) {
  SL("SL", "Sleeper (SL)", "IRCTC SL"),
  THREE_E("3E", "3AC Eco (3E)", "IRCTC 3E"),
  THREE_A("3A", "AC 3-Tier (3A)", "IRCTC 3A"),
  TWO_A("2A", "AC 2-Tier (2A)", "IRCTC 2A"),
  CC("CC", "Chair Car (CC)", "IRCTC CC"),
}

enum class BusCoachType(
  val label: String,
  val badge: String,
  val description: String,
) {
  ORDINARY("State / Ord", "State Bus", "State roadways Non-AC"),
  AC_SEATER("AC Seater", "AC Bus", "Express AC seater coach"),
  VOLVO_SLEEPER("Volvo AC", "Volvo Sleeper", "Volvo / AC Sleeper + toll"),
}

data class RouteFareQuote(
  val originLabel: String,
  val destinationLabel: String,
  val straightDistanceKm: Int,
  val roadDistanceKm: Int,
  val railDistanceKm: Int,
  val isMountainTerrain: Boolean,
  val isIslandRoute: Boolean,
  val isInternationalRoute: Boolean,
  val railStationLabel: String = "",
  val lastMileTransferOneWayInr: Int = 0,
  val irctcRailOnlyOneWayInr: Int = 0,
  val irctcTrainOneWayInr: Int,
  val irctcTrainRoundTripInr: Int,
  val irctcTrainNote: String,
  val busOneWayInr: Int,
  val busRoundTripInr: Int,
  val busNote: String,
  val bikeRoundTripInr: Int,
  val bikeNote: String,
  val flightRoundTripInr: Int,
  val flightNote: String,
)

data class RoutePlaceSuggestion(
  val primaryTitle: String,
  val subtitle: String,
  val categoryBadge: String,
  val geoPoint: GeoPoint? = null,
)

enum class TripSeasonTier(
  val label: String,
  val shortBadge: String,
  val hotelFactor: Double,
  val foodFactor: Double,
) {
  OFF_SEASON("Off-Season", "Off (-20%)", 0.80, 0.92),
  NORMAL("Normal", "Normal", 1.00, 1.00),
  PEAK("Peak", "Peak (+35%)", 1.35, 1.12),
}

data class OriginSessionState(
  val originName: String = "",
  val originPoint: GeoPoint? = null,
  val irctcClass: IrctcTrainClass = IrctcTrainClass.THREE_A,
  val busCoachType: BusCoachType = BusCoachType.AC_SEATER,
  val seasonTier: TripSeasonTier = TripSeasonTier.NORMAL,
  val stayTierIdx: Int = 1,
  val foodTierIdx: Int = 1,
  val isGpsActive: Boolean = false,
)

object TravelOriginSession {
  private val _state = MutableStateFlow(OriginSessionState())
  val state: StateFlow<OriginSessionState> = _state.asStateFlow()

  fun setOrigin(name: String, point: GeoPoint? = null, isGps: Boolean = false) {
    val cleanName = name.trim()
    val resolved = point ?: TravelRoutePricingEngine.findLocalCoords(cleanName)
    _state.value =
      _state.value.copy(
        originName = cleanName,
        originPoint = resolved,
        isGpsActive = isGps,
      )
  }

  fun setIrctcClass(trainClass: IrctcTrainClass) {
    _state.value = _state.value.copy(irctcClass = trainClass)
  }

  fun setBusCoachType(coachType: BusCoachType) {
    _state.value = _state.value.copy(busCoachType = coachType)
  }

  fun setSeasonTier(season: TripSeasonTier) {
    _state.value = _state.value.copy(seasonTier = season)
  }

  fun setStayTierIdx(stayIdx: Int) {
    _state.value = _state.value.copy(stayTierIdx = stayIdx.coerceIn(0, 3))
  }

  fun setFoodTierIdx(foodIdx: Int) {
    _state.value = _state.value.copy(foodTierIdx = foodIdx.coerceIn(0, 2))
  }

  fun clearOrigin() {
    _state.value = _state.value.copy(originName = "", originPoint = null, isGpsActive = false)
  }
}

fun openLiveHotelRatesSearch(context: Context, destination: String) {
  val clean = destination.trim().ifBlank { "India" }
  val encoded = URLEncoder.encode("$clean hotels", "UTF-8")
  val uri = Uri.parse("https://www.google.com/travel/hotels?q=$encoded")
  runCatching {
    context.startActivity(
      Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  }
}

val POPULAR_ORIGIN_CITIES: List<String> =
  listOf("Delhi", "Baraut", "Mumbai", "Bengaluru", "Jaipur", "Lucknow", "Kolkata", "Pune")

object TravelRoutePricingEngine {
  private val geocodeCache = ConcurrentHashMap<String, GeoPoint>()
  private val roadDistanceCache = ConcurrentHashMap<String, Int>()
  @Volatile private var cachedIpOrigin: GeoPoint? = null

  val CURATED_CITY_COORDS: Map<String, GeoPoint> =
    mapOf(
      // Major Indian Origin Cities & Towns
      "delhi" to GeoPoint(28.6139, 77.2090, "Delhi"),
      "new delhi" to GeoPoint(28.6139, 77.2090, "New Delhi"),
      "ncr" to GeoPoint(28.6139, 77.2090, "Delhi NCR"),
      "noida" to GeoPoint(28.5355, 77.3910, "Noida"),
      "gurgaon" to GeoPoint(28.4595, 77.0266, "Gurugram"),
      "gurugram" to GeoPoint(28.4595, 77.0266, "Gurugram"),
      "ghaziabad" to GeoPoint(28.6692, 77.4538, "Ghaziabad"),
      "faridabad" to GeoPoint(28.4089, 77.3178, "Faridabad"),
      "baraut" to GeoPoint(29.0997, 77.2606, "Baraut"),
      "baghpat" to GeoPoint(28.9430, 77.2186, "Baghpat"),
      "meerut" to GeoPoint(28.9845, 77.7064, "Meerut"),
      "muzaffarnagar" to GeoPoint(29.4727, 77.7085, "Muzaffarnagar"),
      "shamli" to GeoPoint(29.4493, 77.3125, "Shamli"),
      "saharanpur" to GeoPoint(29.9680, 77.5552, "Saharanpur"),
      "roorkee" to GeoPoint(29.8543, 77.8880, "Roorkee"),
      "dehradun" to GeoPoint(30.3165, 78.0322, "Dehradun"),
      "mumbai" to GeoPoint(19.0760, 72.8777, "Mumbai"),
      "thane" to GeoPoint(19.2183, 72.9781, "Thane"),
      "navi mumbai" to GeoPoint(19.0330, 73.0297, "Navi Mumbai"),
      "pune" to GeoPoint(18.5204, 73.8567, "Pune"),
      "nagpur" to GeoPoint(21.1458, 79.0882, "Nagpur"),
      "nashik" to GeoPoint(19.9975, 73.7898, "Nashik"),
      "aurangabad" to GeoPoint(19.8762, 75.3433, "Aurangabad"),
      "bengaluru" to GeoPoint(12.9716, 77.5946, "Bengaluru"),
      "bangalore" to GeoPoint(12.9716, 77.5946, "Bengaluru"),
      "chennai" to GeoPoint(13.0827, 80.2707, "Chennai"),
      "kolkata" to GeoPoint(22.5726, 88.3639, "Kolkata"),
      "howrah" to GeoPoint(22.5958, 88.2636, "Howrah"),
      "ahmedabad" to GeoPoint(23.0225, 72.5714, "Ahmedabad"),
      "surat" to GeoPoint(21.1702, 72.8311, "Surat"),
      "vadodara" to GeoPoint(22.3072, 73.1812, "Vadodara"),
      "rajkot" to GeoPoint(22.3039, 70.8022, "Rajkot"),
      "chandigarh" to GeoPoint(30.7333, 76.7794, "Chandigarh"),
      "ludhiana" to GeoPoint(30.9010, 75.8573, "Ludhiana"),
      "amritsar" to GeoPoint(31.6340, 74.8723, "Amritsar"),
      "jalandhar" to GeoPoint(31.3260, 75.5762, "Jalandhar"),
      "ambala" to GeoPoint(30.3782, 76.7767, "Ambala"),
      "lucknow" to GeoPoint(26.8467, 80.9462, "Lucknow"),
      "kanpur" to GeoPoint(26.4499, 80.3319, "Kanpur"),
      "prayagraj" to GeoPoint(25.4358, 81.8463, "Prayagraj"),
      "allahabad" to GeoPoint(25.4358, 81.8463, "Prayagraj"),
      "bareilly" to GeoPoint(28.3670, 79.4304, "Bareilly"),
      "gorakhpur" to GeoPoint(26.7606, 83.3732, "Gorakhpur"),
      "jhansi" to GeoPoint(25.4484, 78.5685, "Jhansi"),
      "patna" to GeoPoint(25.5941, 85.1376, "Patna"),
      "ranchi" to GeoPoint(23.3441, 85.3096, "Ranchi"),
      "jamshedpur" to GeoPoint(22.8046, 86.2029, "Jamshedpur"),
      "bhopal" to GeoPoint(23.2599, 77.4126, "Bhopal"),
      "indore" to GeoPoint(22.7196, 75.8577, "Indore"),
      "gwalior" to GeoPoint(26.2183, 78.1828, "Gwalior"),
      "jabalpur" to GeoPoint(23.1815, 79.9864, "Jabalpur"),
      "raipur" to GeoPoint(21.2514, 81.6296, "Raipur"),
      "bhubaneswar" to GeoPoint(20.2961, 85.8245, "Bhubaneswar"),
      "visakhapatnam" to GeoPoint(17.6868, 83.2185, "Visakhapatnam"),
      "vizag" to GeoPoint(17.6868, 83.2185, "Visakhapatnam"),
      "vijayawada" to GeoPoint(16.5062, 80.6480, "Vijayawada"),
      "tirupati" to GeoPoint(13.6288, 79.4192, "Tirupati"),
      "coimbatore" to GeoPoint(11.0168, 76.9558, "Coimbatore"),
      "trivandrum" to GeoPoint(8.5241, 76.9366, "Thiruvananthapuram"),
      "thiruvananthapuram" to GeoPoint(8.5241, 76.9366, "Thiruvananthapuram"),
      "mangalore" to GeoPoint(12.9141, 74.8560, "Mangaluru"),
      "guwahati" to GeoPoint(26.1445, 91.7362, "Guwahati"),
      "jammu" to GeoPoint(32.7266, 74.8570, "Jammu"),
      "sonipat" to GeoPoint(28.9931, 77.0151, "Sonipat"),
      "panipat" to GeoPoint(29.3909, 76.9635, "Panipat"),
      "karnal" to GeoPoint(29.6857, 76.9905, "Karnal"),

      // Explore Destination IDs & Names
      "haridwar" to GeoPoint(29.9457, 78.1642, "Haridwar"),
      "varanasi" to GeoPoint(25.3176, 82.9739, "Varanasi"),
      "banaras" to GeoPoint(25.3176, 82.9739, "Varanasi"),
      "kashi" to GeoPoint(25.3176, 82.9739, "Varanasi"),
      "ayodhya" to GeoPoint(26.7922, 82.1998, "Ayodhya"),
      "mathura" to GeoPoint(27.4924, 77.6737, "Mathura"),
      "vrindavan" to GeoPoint(27.5650, 77.6593, "Vrindavan"),
      "bodhgaya" to GeoPoint(24.6961, 84.9870, "Bodh Gaya"),
      "bodh gaya" to GeoPoint(24.6961, 84.9870, "Bodh Gaya"),
      "ujjain" to GeoPoint(23.1765, 75.7885, "Ujjain"),
      "somnath" to GeoPoint(20.8880, 70.4012, "Somnath"),
      "dwarka" to GeoPoint(22.2442, 68.9685, "Dwarka"),
      "pushkar" to GeoPoint(26.4899, 74.5511, "Pushkar"),
      "manali" to GeoPoint(32.2432, 77.1892, "Manali"),
      "srinagar" to GeoPoint(34.0837, 74.7973, "Srinagar"),
      "pahalgam" to GeoPoint(34.0161, 75.3150, "Pahalgam"),
      "gulmarg" to GeoPoint(34.0484, 74.3805, "Gulmarg"),
      "sonamarg" to GeoPoint(34.3033, 75.2932, "Sonamarg"),
      "leh" to GeoPoint(34.1526, 77.5771, "Leh"),
      "ladakh" to GeoPoint(34.1526, 77.5771, "Leh, Ladakh"),
      "ladhak" to GeoPoint(34.1526, 77.5771, "Leh, Ladakh"),
      "spiti" to GeoPoint(32.2461, 78.0349, "Spiti Valley"),
      "zanskar" to GeoPoint(33.4898, 76.8748, "Zanskar"),
      "shimla" to GeoPoint(31.1048, 77.1734, "Shimla"),
      "dalhousie" to GeoPoint(32.5387, 75.9710, "Dalhousie"),
      "mcleod" to GeoPoint(32.2426, 76.3213, "McLeod Ganj"),
      "dharamshala" to GeoPoint(32.2190, 76.3234, "Dharamshala"),
      "kasol" to GeoPoint(32.0100, 77.3150, "Kasol"),
      "tirthan" to GeoPoint(31.6377, 77.3504, "Tirthan Valley"),
      "kasauli" to GeoPoint(30.9013, 76.9649, "Kasauli"),
      "kalpa" to GeoPoint(31.5356, 78.2535, "Kalpa"),
      "nainital" to GeoPoint(29.3919, 79.4542, "Nainital"),
      "mussoorie" to GeoPoint(30.4598, 78.0644, "Mussoorie"),
      "chopta" to GeoPoint(30.4833, 79.2167, "Chopta"),
      "auli" to GeoPoint(30.5285, 79.5668, "Auli"),
      "binsar" to GeoPoint(29.7016, 79.7540, "Binsar"),
      "mukteshwar" to GeoPoint(29.4722, 79.6479, "Mukteshwar"),
      "munnar" to GeoPoint(10.0889, 77.0595, "Munnar"),
      "coorg" to GeoPoint(12.4244, 75.7382, "Coorg"),
      "ooty" to GeoPoint(11.4102, 76.6950, "Ooty"),
      "kodaikanal" to GeoPoint(10.2381, 77.4892, "Kodaikanal"),
      "chikmagalur" to GeoPoint(13.3161, 75.7720, "Chikmagalur"),
      "gangtok" to GeoPoint(27.3314, 88.6138, "Gangtok"),
      "darjeeling" to GeoPoint(27.0410, 88.2663, "Darjeeling"),
      "shillong" to GeoPoint(25.5788, 91.8933, "Shillong"),
      "tawang" to GeoPoint(27.5861, 91.8594, "Tawang"),
      "mahabaleshwar" to GeoPoint(17.9307, 73.6477, "Mahabaleshwar"),
      "lonavala" to GeoPoint(18.7557, 73.4091, "Lonavala"),
      "pachmarhi" to GeoPoint(22.4674, 78.4346, "Pachmarhi"),
      "mountabu" to GeoPoint(24.5926, 72.7156, "Mount Abu"),
      "mount abu" to GeoPoint(24.5926, 72.7156, "Mount Abu"),
      "araku" to GeoPoint(18.3273, 82.8775, "Araku Valley"),
      "northgoa" to GeoPoint(15.5880, 73.7440, "North Goa"),
      "southgoa" to GeoPoint(15.0100, 74.0230, "South Goa"),
      "goa" to GeoPoint(15.2993, 74.1240, "Goa"),
      "gokarna" to GeoPoint(14.5479, 74.3188, "Gokarna"),
      "varkala" to GeoPoint(8.7379, 76.7163, "Varkala"),
      "alleppey" to GeoPoint(9.4981, 76.3388, "Alleppey"),
      "kochi" to GeoPoint(9.9312, 76.2673, "Kochi"),
      "kovalam" to GeoPoint(8.3988, 76.9820, "Kovalam"),
      "bekal" to GeoPoint(12.3932, 75.0332, "Bekal"),
      "pondicherry" to GeoPoint(11.9416, 79.8083, "Pondicherry"),
      "mahabalipuram" to GeoPoint(12.6208, 80.1945, "Mahabalipuram"),
      "dhanushkodi" to GeoPoint(9.1778, 79.4184, "Rameswaram"),
      "kanyakumari" to GeoPoint(8.0883, 77.5385, "Kanyakumari"),
      "havelock" to GeoPoint(11.9761, 92.9876, "Havelock Island"),
      "neil" to GeoPoint(11.8327, 93.0522, "Neil Island"),
      "agatti" to GeoPoint(10.8588, 72.1944, "Agatti"),
      "alibaug" to GeoPoint(18.6414, 72.8722, "Alibaug"),
      "tarkarli" to GeoPoint(16.0176, 73.4896, "Tarkarli"),
      "ganpatipule" to GeoPoint(17.1449, 73.2666, "Ganpatipule"),
      "diu" to GeoPoint(20.7144, 70.9874, "Diu"),
      "mandvi" to GeoPoint(22.8328, 69.3524, "Mandvi"),
      "puri" to GeoPoint(19.8135, 85.8312, "Puri"),
      "karwar" to GeoPoint(14.8136, 74.1297, "Karwar"),
      "udaipur" to GeoPoint(24.5854, 73.7125, "Udaipur"),
      "jaipur" to GeoPoint(26.9124, 75.7873, "Jaipur"),
      "jaisalmer" to GeoPoint(26.9157, 70.9083, "Jaisalmer"),
      "jodhpur" to GeoPoint(26.2389, 73.0243, "Jodhpur"),
      "bikaner" to GeoPoint(28.0229, 73.3119, "Bikaner"),
      "chittorgarh" to GeoPoint(24.8887, 74.6269, "Chittorgarh"),
      "agra" to GeoPoint(27.1767, 78.0081, "Agra"),
      "hampi" to GeoPoint(15.3350, 76.4600, "Hampi"),
      "mysore" to GeoPoint(12.2958, 76.6394, "Mysuru"),
      "mysuru" to GeoPoint(12.2958, 76.6394, "Mysuru"),
      "badami" to GeoPoint(15.9149, 75.6768, "Badami"),
      "hyderabad" to GeoPoint(17.3850, 78.4867, "Hyderabad"),
      "khajuraho" to GeoPoint(24.8318, 79.9199, "Khajuraho"),
      "orchha" to GeoPoint(25.3519, 78.6419, "Orchha"),
      "sanchi" to GeoPoint(23.4873, 77.7418, "Sanchi"),
      "mandu" to GeoPoint(22.3627, 75.3941, "Mandu"),
      "ajanta" to GeoPoint(20.0268, 75.1771, "Ellora & Ajanta"),
      "kutch" to GeoPoint(23.7337, 69.8597, "Rann of Kutch"),
      "patan" to GeoPoint(23.8493, 72.1266, "Patan"),
      "statueofunity" to GeoPoint(21.8380, 73.7191, "Kevadia"),
      "madurai" to GeoPoint(9.9252, 78.1198, "Madurai"),
      "thanjavur" to GeoPoint(10.7870, 79.1378, "Thanjavur"),
      "chettinad" to GeoPoint(10.1720, 78.7810, "Chettinad"),
      "rishikesh" to GeoPoint(30.0869, 78.2676, "Rishikesh"),
      "bir" to GeoPoint(32.0445, 76.7235, "Bir Billing"),
      "cherrapunji" to GeoPoint(25.2702, 91.7323, "Cherrapunji"),
      "sandakphu" to GeoPoint(27.1053, 88.0014, "Sandakphu"),
      "kedarkantha" to GeoPoint(31.0226, 78.1722, "Kedarkantha"),
      "hampta" to GeoPoint(32.2440, 77.3190, "Hampta Pass"),
      "vof" to GeoPoint(30.7280, 79.6053, "Valley of Flowers"),
      "kuari" to GeoPoint(30.4436, 79.5892, "Kuari Pass"),
      "pangong" to GeoPoint(33.7595, 78.6674, "Pangong Lake"),
      "wayanad" to GeoPoint(11.6854, 76.1320, "Wayanad"),
      "dandeli" to GeoPoint(15.2667, 74.6167, "Dandeli"),
      "netrani" to GeoPoint(14.0175, 74.3270, "Netrani Island"),
      "kolad" to GeoPoint(18.4310, 73.2430, "Kolad"),
      "kudremukh" to GeoPoint(13.2194, 75.2500, "Kudremukh"),
      "lonar" to GeoPoint(19.9756, 76.5078, "Lonar"),
      "harishchandragad" to GeoPoint(19.3863, 73.7764, "Harishchandragad"),
      "mawlynnong" to GeoPoint(25.1976, 91.9301, "Mawlynnong"),
      "ziro" to GeoPoint(27.5449, 93.8197, "Ziro Valley"),
      "majuli" to GeoPoint(26.9500, 94.1667, "Majuli"),
      "mechuka" to GeoPoint(28.6012, 94.1326, "Menchukha"),
      "pelling" to GeoPoint(27.3198, 88.2400, "Pelling"),
      "kalimpong" to GeoPoint(27.0594, 88.4695, "Kalimpong"),
      "unakoti" to GeoPoint(24.3168, 92.0672, "Unakoti"),
      "gandikota" to GeoPoint(14.8152, 78.2856, "Gandikota"),
      "dholavira" to GeoPoint(23.8866, 70.2122, "Dholavira"),
      "tsomoriri" to GeoPoint(32.9277, 78.2855, "Tso Moriri"),
      "shoja" to GeoPoint(31.5646, 77.3676, "Shoja"),
      "barot" to GeoPoint(32.0372, 76.8442, "Barot"),
      "kausani" to GeoPoint(29.8445, 79.6039, "Kausani"),
      "matheran" to GeoPoint(18.9866, 73.2712, "Matheran"),
      "velas" to GeoPoint(17.9598, 73.0352, "Velas"),
      "sambhar" to GeoPoint(26.9261, 75.0956, "Sambhar"),
      "corbett" to GeoPoint(29.5300, 78.7747, "Jim Corbett"),
      "ranthambore" to GeoPoint(26.0173, 76.5026, "Ranthambore"),
      "kaziranga" to GeoPoint(26.5775, 93.1711, "Kaziranga"),
      "gir" to GeoPoint(21.1243, 70.8242, "Gir National Park"),
      "sundarbans" to GeoPoint(21.9497, 89.1833, "Sundarbans"),
      "kabini" to GeoPoint(11.9473, 76.3490, "Kabini"),

      // Popular International Destinations
      "dubai" to GeoPoint(25.2048, 55.2708, "Dubai"),
      "singapore" to GeoPoint(1.3521, 103.8198, "Singapore"),
      "bangkok" to GeoPoint(13.7563, 100.5018, "Bangkok"),
      "thailand" to GeoPoint(13.7563, 100.5018, "Bangkok"),
      "bali" to GeoPoint(-8.4095, 115.1889, "Bali"),
      "maldives" to GeoPoint(4.1755, 73.5093, "Maldives"),
      "nepal" to GeoPoint(27.7172, 85.3240, "Kathmandu"),
      "kathmandu" to GeoPoint(27.7172, 85.3240, "Kathmandu"),
      "bhutan" to GeoPoint(27.4728, 89.6393, "Thimphu"),
      "sri lanka" to GeoPoint(6.9271, 79.8612, "Colombo"),
      "vietnam" to GeoPoint(21.0278, 105.8342, "Hanoi"),
      "london" to GeoPoint(51.5072, -0.1276, "London"),
      "paris" to GeoPoint(48.8566, 2.3522, "Paris"),
    )

  /**
   * Direct broad-gauge Indian Railways station codes for major Explore destinations
   * so users see the exact IRCTC station name & zero phantom transfer surcharge.
   */
  private val DIRECT_STATION_CODES: Map<String, String> =
    mapOf(
      "haridwar" to "Haridwar Jn (HW)",
      "rishikesh" to "Yog Nagari Rishikesh (YNRK)",
      "varanasi" to "Varanasi Jn (BSB)",
      "ayodhya" to "Ayodhya Dham (AY)",
      "mathura" to "Mathura Jn (MTJ)",
      "vrindavan" to "Mathura Jn (MTJ)",
      "bodhgaya" to "Gaya Jn (GAYA)",
      "ujjain" to "Ujjain Jn (UJN)",
      "somnath" to "Veraval / Somnath (SMNH)",
      "pushkar" to "Ajmer Jn (AII)",
      "northgoa" to "Thivim / Madgaon (THVM)",
      "southgoa" to "Madgaon Jn (MAO)",
      "goa" to "Madgaon Jn (MAO)",
      "udaipur" to "Udaipur City (UDZ)",
      "jaipur" to "Jaipur Jn (JP)",
      "jaisalmer" to "Jaisalmer (JSM)",
      "jodhpur" to "Jodhpur Jn (JU)",
      "bikaner" to "Bikaner Jn (BKN)",
      "chittorgarh" to "Chittorgarh (COR)",
      "agra" to "Agra Cantt (AGC)",
      "delhi" to "New Delhi (NDLS)",
      "hampi" to "Hosapete Jn (HPT)",
      "mysore" to "Mysuru Jn (MYS)",
      "badami" to "Badami (BDM)",
      "hyderabad" to "Hyderabad / SC (SC)",
      "khajuraho" to "Khajuraho (KURJ)",
      "orchha" to "VGL Jhansi (VGLJ)",
      "sanchi" to "Sanchi / BPL (BPL)",
      "ajanta" to "Aurangabad (AWB)",
      "kutch" to "Bhuj (BHUJ)",
      "madurai" to "Madurai Jn (MDU)",
      "alleppey" to "Alappuzha (ALLP)",
      "kochi" to "Ernakulam Jn (ERS)",
      "varkala" to "Varkala (VAK)",
      "kovalam" to "Thiruvananthapuram (TVC)",
      "puri" to "Puri (PURI)",
      "kanyakumari" to "Kanyakumari (CAPE)",
      "corbett" to "Ramnagar (RMR)",
      "ranthambore" to "Sawai Madhopur (SWM)",
      "pondicherry" to "Puducherry (PDY)",
      "kasauli" to "Kalka (KLK)",
      "statueofunity" to "Ekta Nagar (EKNR)",
    )

  /**
   * Non-rail hill/mountain destinations mapped to their REAL nearest IRCTC railhead
   * and realistic last-mile state bus/shared cab fare.
   */
  private val RAILHEAD_HUB_BY_ID: Map<String, RailheadHub> =
    mapOf(
      "manali" to RailheadHub("Chandigarh Jn", "CDG", 30.7016, 76.8213, 520, "CDG→Manali HRTC bus"),
      "kasol" to RailheadHub("Chandigarh Jn", "CDG", 30.7016, 76.8213, 460, "CDG→Bhuntar/Kasol bus"),
      "tirthan" to RailheadHub("Chandigarh Jn", "CDG", 30.7016, 76.8213, 420, "CDG→Aut/Tirthan bus"),
      "shoja" to RailheadHub("Chandigarh Jn", "CDG", 30.7016, 76.8213, 430, "CDG→Aut/Shoja bus"),
      "hampta" to RailheadHub("Chandigarh Jn", "CDG", 30.7016, 76.8213, 520, "CDG→Manali HRTC bus"),
      "barot" to RailheadHub("Pathankot", "PTK", 32.2683, 75.6500, 320, "PTK→Mandi/Barot bus"),
      "shimla" to RailheadHub("Kalka", "KLK", 30.8380, 76.9380, 180, "Kalka→Shimla bus/toy train"),
      "spiti" to RailheadHub("Chandigarh Jn", "CDG", 30.7016, 76.8213, 950, "CDG→Kaza HRTC mountain bus"),
      "kalpa" to RailheadHub("Kalka", "KLK", 30.8380, 76.9380, 620, "KLK→Reckong Peo bus"),
      "dalhousie" to RailheadHub("Pathankot", "PTK", 32.2683, 75.6500, 190, "PTK→Dalhousie HRTC bus"),
      "mcleod" to RailheadHub("Pathankot", "PTK", 32.2683, 75.6500, 210, "PTK→Dharamshala bus"),
      "bir" to RailheadHub("Pathankot", "PTK", 32.2683, 75.6500, 240, "PTK→Bir Billing bus"),
      "nainital" to RailheadHub("Kathgodam", "KGM", 29.2610, 79.5480, 110, "KGM→Nainital bus/cab"),
      "binsar" to RailheadHub("Kathgodam", "KGM", 29.2610, 79.5480, 260, "KGM→Almora/Binsar cab"),
      "mukteshwar" to RailheadHub("Kathgodam", "KGM", 29.2610, 79.5480, 150, "KGM→Mukteshwar shared cab"),
      "kausani" to RailheadHub("Kathgodam", "KGM", 29.2610, 79.5480, 310, "KGM→Kausani shared cab"),
      "mussoorie" to RailheadHub("Dehradun", "DDN", 30.3144, 78.0333, 85, "DDN→Mussoorie UKTC bus"),
      "kedarkantha" to RailheadHub("Dehradun", "DDN", 30.3144, 78.0333, 450, "DDN→Sankri shared jeep"),
      "chopta" to RailheadHub("Haridwar Jn", "HW", 29.9479, 78.1558, 420, "HW→Chopta mountain bus"),
      "auli" to RailheadHub("Haridwar Jn", "HW", 29.9479, 78.1558, 550, "HW→Joshimath bus"),
      "vof" to RailheadHub("Haridwar Jn", "HW", 29.9479, 78.1558, 560, "HW→Govindghat bus"),
      "kuari" to RailheadHub("Haridwar Jn", "HW", 29.9479, 78.1558, 550, "HW→Joshimath bus"),
      "srinagar" to RailheadHub("Jammu Tawi", "JAT", 32.7070, 74.8806, 650, "JAT→Srinagar JKSRTC/cab"),
      "pahalgam" to RailheadHub("Jammu Tawi", "JAT", 32.7070, 74.8806, 700, "JAT→Pahalgam cab"),
      "gulmarg" to RailheadHub("Jammu Tawi", "JAT", 32.7070, 74.8806, 750, "JAT→Gulmarg cab"),
      "sonamarg" to RailheadHub("Jammu Tawi", "JAT", 32.7070, 74.8806, 800, "JAT→Sonamarg cab"),
      "leh" to RailheadHub("Jammu Tawi", "JAT", 32.7070, 74.8806, 1450, "JAT→Leh highway bus/cab"),
      "pangong" to RailheadHub("Jammu Tawi", "JAT", 32.7070, 74.8806, 1850, "JAT→Leh/Pangong overland"),
      "tsomoriri" to RailheadHub("Chandigarh Jn", "CDG", 30.7016, 76.8213, 1950, "CDG→Leh/Korzok overland"),
      "zanskar" to RailheadHub("Jammu Tawi", "JAT", 32.7070, 74.8806, 1750, "JAT→Padum overland"),
      "darjeeling" to RailheadHub("New Jalpaiguri", "NJP", 26.6836, 88.4437, 250, "NJP→Darjeeling shared cab"),
      "kalimpong" to RailheadHub("New Jalpaiguri", "NJP", 26.6836, 88.4437, 240, "NJP→Kalimpong shared cab"),
      "gangtok" to RailheadHub("New Jalpaiguri", "NJP", 26.6836, 88.4437, 360, "NJP→Gangtok shared cab"),
      "pelling" to RailheadHub("New Jalpaiguri", "NJP", 26.6836, 88.4437, 450, "NJP→Pelling shared cab"),
      "sandakphu" to RailheadHub("New Jalpaiguri", "NJP", 26.6836, 88.4437, 350, "NJP→Manebhanjan cab"),
      "shillong" to RailheadHub("Guwahati", "GHY", 26.1820, 91.7510, 260, "GHY→Shillong shared cab"),
      "cherrapunji" to RailheadHub("Guwahati", "GHY", 26.1820, 91.7510, 380, "GHY→Sohra shared cab"),
      "mawlynnong" to RailheadHub("Guwahati", "GHY", 26.1820, 91.7510, 420, "GHY→Dawki shared cab"),
      "tawang" to RailheadHub("Guwahati", "GHY", 26.1820, 91.7510, 950, "GHY→Tawang sumo"),
      "ziro" to RailheadHub("Naharlagun", "NHLN", 27.1010, 93.6940, 320, "NHLN→Ziro shared cab"),
      "munnar" to RailheadHub("Aluva / ERS", "AWY", 10.1076, 76.3516, 180, "AWY→Munnar KSRTC bus"),
      "ooty" to RailheadHub("Coimbatore Jn", "CBE", 10.9974, 76.9665, 140, "CBE→Ooty bus/toy train"),
      "kodaikanal" to RailheadHub("Kodai Road", "KQN", 10.1810, 77.9340, 120, "KQN→Kodaikanal bus"),
      "coorg" to RailheadHub("Mysuru Jn", "MYS", 12.3150, 76.6450, 210, "MYS→Madikeri KSRTC bus"),
      "chikmagalur" to RailheadHub("Kadur Jn", "DRU", 13.5530, 76.0120, 90, "DRU→Chikmagalur bus"),
      "wayanad" to RailheadHub("Kozhikode", "CLT", 11.2470, 75.7810, 160, "CLT→Kalpetta KSRTC bus"),
      "mahabaleshwar" to RailheadHub("Pune Jn", "PUNE", 18.5289, 73.8745, 220, "PUNE→Mahabaleshwar bus"),
    )

  fun findLocalCoords(query: String, matchedPlace: ExploreDestination? = null): GeoPoint? {
    if (matchedPlace != null) {
      CURATED_CITY_COORDS[matchedPlace.id]?.let { return it }
    }
    val raw = query.trim().lowercase()
    if (raw.isBlank()) return null
    val primary = raw.substringBefore(",").substringBefore("(").trim()
    CURATED_CITY_COORDS[raw]?.let { return it }
    CURATED_CITY_COORDS[primary]?.let { return it }
    geocodeCache[raw]?.let { return it }
    geocodeCache[primary]?.let { return it }

    TransitStationDirectory.findStationCoords(query)?.let { return it }

    val destMatch = matchedPlace ?: OnlineDestinationPriceCache.findDestinationMatch(raw)
    if (destMatch != null) {
      CURATED_CITY_COORDS[destMatch.id]?.let { return it }
    }

    CURATED_CITY_COORDS.entries
      .firstOrNull { (key, _) ->
        key.length >= 3 &&
          (key == primary.substringBefore(" ") ||
            Regex("\\b${Regex.escape(key)}\\b").containsMatchIn(primary))
      }
      ?.let { return it.value }

    return null
  }

  suspend fun resolveCoordinatesOnline(
    query: String,
    matchedPlace: ExploreDestination? = null,
  ): GeoPoint? {
    findLocalCoords(query, matchedPlace)?.let { return it }
    val clean = query.trim().substringBefore(",").trim()
    if (clean.length < 2) return null
    val key = clean.lowercase()
    geocodeCache[key]?.let { return it }

    val resolved =
      withContext(Dispatchers.IO) {
        runCatching {
          val encoded = URLEncoder.encode(clean, "UTF-8")
          val url =
            URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=3&language=en&format=json")
          val conn =
            (url.openConnection() as HttpURLConnection).apply {
              requestMethod = "GET"
              connectTimeout = 4500
              readTimeout = 4500
              setRequestProperty("Accept", "application/json")
            }
          try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val results = JSONObject(body).optJSONArray("results") ?: return@runCatching null
            if (results.length() == 0) return@runCatching null
            var chosen = results.optJSONObject(0)
            for (i in 0 until results.length()) {
              val item = results.optJSONObject(i) ?: continue
              if (item.optString("country_code").equals("IN", ignoreCase = true)) {
                chosen = item
                break
              }
            }
            val lat = chosen?.optDouble("latitude") ?: return@runCatching null
            val lon = chosen.optDouble("longitude")
            val label = chosen.optString("name").ifBlank { clean }
            GeoPoint(lat, lon, label)
          } finally {
            conn.disconnect()
          }
        }.getOrNull() ?: runCatching {
          // Fallback to OpenStreetMap Nominatim for smaller Indian towns, shrines & tehsils
          val encoded = URLEncoder.encode(clean, "UTF-8")
          val url =
            URL("https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=3&countrycodes=in")
          val conn =
            (url.openConnection() as HttpURLConnection).apply {
              requestMethod = "GET"
              connectTimeout = 4500
              readTimeout = 4500
              setRequestProperty("Accept", "application/json")
              setRequestProperty("User-Agent", "TRAOMTravelAndroid/1.1 (+https://traom.app)")
            }
          try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val results = JSONArray(body)
            if (results.length() == 0) return@runCatching null
            val chosen = results.optJSONObject(0) ?: return@runCatching null
            val lat = chosen.optString("lat").toDoubleOrNull() ?: return@runCatching null
            val lon = chosen.optString("lon").toDoubleOrNull() ?: return@runCatching null
            val label = chosen.optString("name").ifBlank { clean }
            GeoPoint(lat, lon, label)
          } finally {
            conn.disconnect()
          }
        }.getOrNull()
      }
    if (resolved != null) {
      geocodeCache[key] = resolved
    }
    return resolved
  }

  /**
   * Instant 1+ character local suggestion index across Indian cities, curated destinations,
   * and railway/bus transit hubs so typing even a single letter like "D" immediately
   * suggests matching Origin & Destination places.
   */
  fun suggestRouteLocations(
    query: String,
    isOrigin: Boolean,
    limit: Int = 8,
  ): List<RoutePlaceSuggestion> {
    val clean = query.trim().lowercase()
    val allExplore = EXPLORE_DESTINATIONS + ALL_INDIA_EXTRA_DESTINATIONS
    val popularOriginLower = POPULAR_ORIGIN_CITIES.map { it.lowercase() }.toSet()

    if (clean.isBlank()) {
      return if (isOrigin) {
        val quickOrigins =
          listOf("Delhi", "Mumbai", "Bengaluru", "Jaipur", "Lucknow", "Kolkata", "Pune", "Dehradun")
        quickOrigins.mapNotNull { city ->
          val pt = findLocalCoords(city)
          RoutePlaceSuggestion(
            primaryTitle = pt?.label ?: city,
            subtitle = "Popular Origin City",
            categoryBadge = "City",
            geoPoint = pt,
          )
        }.take(limit)
      } else {
        val quickDests =
          listOf("Manali", "Rishikesh", "North Goa", "Haridwar", "Jaipur", "Udaipur", "Darjeeling", "Dehradun")
        quickDests.mapNotNull { destName ->
          val place = allExplore.firstOrNull { it.name.equals(destName, ignoreCase = true) }
          val pt = findLocalCoords(destName, place)
          RoutePlaceSuggestion(
            primaryTitle = place?.name ?: destName,
            subtitle = place?.region ?: "Popular Destination",
            categoryBadge = place?.category ?: "Spot",
            geoPoint = pt,
          )
        }.take(limit)
      }
    }

    val scored = LinkedHashMap<String, Pair<RoutePlaceSuggestion, Int>>()

    fun addCandidate(
      title: String,
      subtitle: String,
      badge: String,
      geoPoint: GeoPoint?,
      score: Int,
    ) {
      val normKey = title.trim().lowercase()
      if (normKey.isBlank()) return
      val existing = scored[normKey]
      if (existing == null || score > existing.second) {
        val mergedGeo = geoPoint ?: existing?.first?.geoPoint
        scored[normKey] = RoutePlaceSuggestion(title.trim(), subtitle, badge, mergedGeo) to score
      }
    }

    // 1. Curated destinations (rich region + category metadata)
    allExplore.forEach { dest ->
      val nameLower = dest.name.lowercase()
      val regionLower = dest.region.lowercase()
      val words = nameLower.split(Regex("[\\s,&/\\-]+")).filter { it.isNotBlank() }
      val baseScore =
        when {
          nameLower == clean -> 140
          nameLower.startsWith(clean) -> if (isOrigin) 92 else 112
          words.any { it.startsWith(clean) } -> if (isOrigin) 78 else 95
          nameLower.contains(clean) -> 60
          regionLower.startsWith(clean) -> 48
          clean.length >= 2 && regionLower.contains(clean) -> 36
          else -> 0
        }
      if (baseScore > 0) {
        addCandidate(
          title = dest.name,
          subtitle = "${dest.region} • ${dest.bestSeason}",
          badge = dest.category.ifBlank { "Explore" },
          geoPoint = findLocalCoords(dest.name, dest),
          score = baseScore,
        )
      }
    }

    // 2. Curated Indian & International City Coordinates
    CURATED_CITY_COORDS.forEach { (key, pt) ->
      val labelLower = pt.label.lowercase()
      val words = (labelLower.split(Regex("[\\s,&/\\-]+")) + key.split(" ")).filter { it.isNotBlank() }
      val popBoost = if (isOrigin && labelLower in popularOriginLower) 12 else 0
      val baseScore =
        when {
          labelLower == clean || key == clean -> 135 + popBoost
          labelLower.startsWith(clean) -> (if (isOrigin) 108 else 98) + popBoost
          key.startsWith(clean) -> (if (isOrigin) 100 else 90) + popBoost
          words.any { it.startsWith(clean) } -> 82 + popBoost
          labelLower.contains(clean) || key.contains(clean) -> 52 + popBoost
          else -> 0
        }
      if (baseScore > 0) {
        addCandidate(
          title = pt.label,
          subtitle = if (isOrigin) "Indian & Travel Hub" else "City / Route Hub",
          badge = if (labelLower in popularOriginLower) "Major Hub" else "City",
          geoPoint = pt,
          score = baseScore,
        )
      }
    }

    // 3. Transit Stations (smaller cities, junction towns & station codes)
    TransitStationDirectory.ALL_STATIONS.forEach { st ->
      val cityLower = st.city.lowercase()
      val nameLower = st.name.lowercase()
      val codeLower = st.code.lowercase()
      val stateLower = st.state.lowercase()
      val cityScore =
        when {
          cityLower == clean -> 115
          cityLower.startsWith(clean) -> 88
          codeLower == clean -> 86
          codeLower.startsWith(clean) && clean.length >= 2 -> 72
          nameLower.startsWith(clean) -> 66
          clean.length >= 2 && (nameLower.contains(clean) || stateLower.startsWith(clean)) -> 42
          else -> 0
        }
      if (cityScore > 0) {
        val cleanCity = st.city.substringBefore("/").trim()
        addCandidate(
          title = cleanCity,
          subtitle = "${st.name} (${st.code}) • ${st.state}",
          badge = if (st.type == StationType.RAILWAY) "Rail Hub" else "Bus Hub",
          geoPoint = GeoPoint(st.lat, st.lon, cleanCity),
          score = cityScore,
        )
      }
    }

    return scored.values
      .sortedWith(compareByDescending<Pair<RoutePlaceSuggestion, Int>> { it.second }.thenBy { it.first.primaryTitle })
      .map { it.first }
      .take(limit)
  }

  /**
   * Fetches live online place suggestions when user types 2+ characters (for towns/villages not in the local directory).
   */
  suspend fun fetchOnlinePlaceSuggestions(
    query: String,
    limit: Int = 5,
  ): List<RoutePlaceSuggestion> {
    val clean = query.trim().substringBefore(",").trim()
    if (clean.length < 2) return emptyList()

    return withContext(Dispatchers.IO) {
      val collected = LinkedHashMap<String, RoutePlaceSuggestion>()
      runCatching {
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val url =
          URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=en&format=json")
        val conn =
          (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 3500
            readTimeout = 3500
            setRequestProperty("Accept", "application/json")
          }
        try {
          if (conn.responseCode in 200..299) {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val results = JSONObject(body).optJSONArray("results") ?: JSONArray()
            val sortedItems =
              (0 until results.length())
                .mapNotNull { results.optJSONObject(it) }
                .sortedByDescending { if (it.optString("country_code").equals("IN", ignoreCase = true)) 1 else 0 }
            sortedItems.forEach { item ->
              val name = item.optString("name").trim()
              val admin1 = item.optString("admin1").trim()
              val country = item.optString("country").trim()
              val lat = item.optDouble("latitude", Double.NaN)
              val lon = item.optDouble("longitude", Double.NaN)
              if (name.isNotBlank() && !lat.isNaN() && !lon.isNaN()) {
                val subtitle = listOf(admin1, country).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Live Location" }
                val badge = if (item.optString("country_code").equals("IN", ignoreCase = true)) "India" else "Global"
                collected.putIfAbsent(
                  name.lowercase(),
                  RoutePlaceSuggestion(
                    primaryTitle = name,
                    subtitle = subtitle,
                    categoryBadge = badge,
                    geoPoint = GeoPoint(lat, lon, name),
                  ),
                )
              }
            }
          }
        } finally {
          conn.disconnect()
        }
      }
      collected.values.take(limit)
    }
  }

  /**
   * Fetches actual road driving distance (in km) between two coordinates via keyless OSRM.
   * Returns null if offline/unreachable so callers seamlessly fall back to terrain-adjusted Haversine.
   */
  suspend fun fetchAccurateRoadDistanceKm(
    origin: GeoPoint,
    destination: GeoPoint,
  ): Int? {
    val cacheKey =
      String.format(
        Locale.US,
        "%.3f,%.3f->%.3f,%.3f",
        origin.lat,
        origin.lon,
        destination.lat,
        destination.lon,
      )
    roadDistanceCache[cacheKey]?.let { return it }

    val km =
      withContext(Dispatchers.IO) {
        runCatching {
          val url =
            URL(
              String.format(
                Locale.US,
                "https://router.project-osrm.org/route/v1/driving/%.5f,%.5f;%.5f,%.5f?overview=false",
                origin.lon,
                origin.lat,
                destination.lon,
                destination.lat,
              )
            )
          val conn =
            (url.openConnection() as HttpURLConnection).apply {
              requestMethod = "GET"
              connectTimeout = 4500
              readTimeout = 4500
              setRequestProperty("Accept", "application/json")
              setRequestProperty("User-Agent", "TRAOMTravelAndroid/1.1 (+https://traom.app)")
            }
          try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val routes = JSONObject(body).optJSONArray("routes") ?: return@runCatching null
            if (routes.length() == 0) return@runCatching null
            val distanceMeters = routes.optJSONObject(0)?.optDouble("distance") ?: return@runCatching null
            if (distanceMeters.isNaN() || distanceMeters <= 0.0) return@runCatching null
            (distanceMeters / 1000.0).roundToInt().coerceIn(1, 15_000)
          } finally {
            conn.disconnect()
          }
        }.getOrNull()
      }
    if (km != null) {
      roadDistanceCache[cacheKey] = km
    }
    return km
  }

  /**
   * Keyless approximate IP-city fallback used only when GPS permission is not yet granted,
   * so Route & Scale still auto-fills a real origin city seamlessly.
   */
  suspend fun fetchApproximateIpOrigin(): GeoPoint? {
    cachedIpOrigin?.let { return it }
    val point =
      withContext(Dispatchers.IO) {
        runCatching {
          val conn =
            (URL("https://ipwho.is/").openConnection() as HttpURLConnection).apply {
              requestMethod = "GET"
              connectTimeout = 3800
              readTimeout = 3800
              setRequestProperty("Accept", "application/json")
              setRequestProperty("User-Agent", "TRAOMTravelAndroid/1.1 (+https://traom.app)")
            }
          try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            if (!json.optBoolean("success", true)) return@runCatching null
            val city = json.optString("city").trim()
            val lat = json.optDouble("latitude", Double.NaN)
            val lon = json.optDouble("longitude", Double.NaN)
            if (city.isBlank() || lat.isNaN() || lon.isNaN()) return@runCatching null
            GeoPoint(lat, lon, city)
          } finally {
            conn.disconnect()
          }
        }.getOrNull() ?: runCatching {
          val conn =
            (URL("https://get.geojs.io/v1/ip/geo.json").openConnection() as HttpURLConnection).apply {
              requestMethod = "GET"
              connectTimeout = 3800
              readTimeout = 3800
              setRequestProperty("Accept", "application/json")
              setRequestProperty("User-Agent", "TRAOMTravelAndroid/1.1 (+https://traom.app)")
            }
          try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val city = json.optString("city").trim()
            val lat = json.optString("latitude").toDoubleOrNull() ?: return@runCatching null
            val lon = json.optString("longitude").toDoubleOrNull() ?: return@runCatching null
            if (city.isBlank()) return@runCatching null
            GeoPoint(lat, lon, city)
          } finally {
            conn.disconnect()
          }
        }.getOrNull()
      }
    if (point != null) {
      cachedIpOrigin = point
    }
    return point
  }

  fun computeHaversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a =
      sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
    return (r * c).roundToInt().coerceAtLeast(10)
  }

  private fun roundTo5(value: Double): Int = (((value.roundToInt() + 2) / 5) * 5).coerceAtLeast(10)

  private fun interpolateFare(distKm: Int, curve: List<Pair<Int, Int>>): Double {
    if (distKm <= curve.first().first) return curve.first().second.toDouble()
    if (distKm >= curve.last().first) {
      val (d1, f1) = curve[curve.size - 2]
      val (d2, f2) = curve.last()
      val slope = (f2 - f1).toDouble() / (d2 - d1).coerceAtLeast(1)
      return f2 + (distKm - d2) * slope
    }
    for (i in 0 until curve.size - 1) {
      val (d1, f1) = curve[i]
      val (d2, f2) = curve[i + 1]
      if (distKm in d1..d2) {
        val t = (distKm - d1).toDouble() / (d2 - d1).coerceAtLeast(1)
        return f1 + t * (f2 - f1)
      }
    }
    return curve.last().second.toDouble()
  }

  // Official Indian Railways Mail/Express/Superfast distance-tapered one-way fares (incl. Res + SF + 5% AC GST + IRCTC conv fee)
  private val IRCTC_SL_CURVE =
    listOf(
      50 to 145, 100 to 150, 150 to 165, 200 to 180, 250 to 200, 300 to 225,
      400 to 270, 500 to 315, 600 to 355, 750 to 415, 1000 to 495,
      1250 to 575, 1500 to 655, 1800 to 745, 2000 to 800, 2500 to 925, 3000 to 1040,
    )
  private val IRCTC_3E_CURVE =
    listOf(
      50 to 440, 100 to 455, 150 to 475, 200 to 495, 250 to 520, 300 to 555,
      400 to 680, 500 to 795, 600 to 895, 750 to 1035, 1000 to 1235,
      1250 to 1425, 1500 to 1605, 1800 to 1810, 2000 to 1945, 2500 to 2235, 3000 to 2505,
    )
  private val IRCTC_3A_CURVE =
    listOf(
      50 to 505, 100 to 510, 150 to 525, 200 to 540, 250 to 565, 300 to 605,
      400 to 740, 500 to 865, 600 to 970, 750 to 1120, 1000 to 1340,
      1250 to 1545, 1500 to 1735, 1800 to 1955, 2000 to 2095, 2500 to 2410, 3000 to 2695,
    )
  private val IRCTC_2A_CURVE =
    listOf(
      50 to 710, 100 to 715, 150 to 725, 200 to 740, 250 to 765, 300 to 825,
      400 to 1020, 500 to 1210, 600 to 1365, 750 to 1590, 1000 to 1910,
      1250 to 2215, 1500 to 2495, 1800 to 2825, 2000 to 3035, 2500 to 3495, 3000 to 3910,
    )
  private val IRCTC_CC_CURVE =
    listOf(
      50 to 250, 100 to 290, 150 to 335, 200 to 395, 250 to 445, 300 to 505,
      400 to 615, 500 to 725, 600 to 830, 750 to 985, 1000 to 1190,
      1250 to 1375, 1500 to 1550, 1800 to 1740, 2000 to 1870, 2500 to 2150, 3000 to 2420,
    )

  // Realistic distance-tapered Indian Bus one-way per-seat fare curves (UPSRTC/HRTC/RSRTC/MSRTC/RedBus)
  private val BUS_ORDINARY_CURVE =
    listOf(
      50 to 75, 100 to 135, 150 to 195, 200 to 255, 250 to 315, 300 to 370,
      400 to 475, 500 to 580, 750 to 830, 1000 to 1065, 1500 to 1520, 2000 to 1960,
    )
  private val BUS_AC_SEATER_CURVE =
    listOf(
      50 to 145, 100 to 220, 150 to 300, 200 to 385, 250 to 465, 300 to 540,
      400 to 685, 500 to 830, 750 to 1160, 1000 to 1470, 1500 to 2050, 2000 to 2600,
    )
  private val BUS_VOLVO_CURVE =
    listOf(
      50 to 240, 100 to 350, 150 to 455, 200 to 555, 250 to 660, 300 to 760,
      400 to 945, 500 to 1130, 750 to 1540, 1000 to 1930, 1500 to 2680, 2000 to 3380,
    )

  fun computeIrctcRailOnlyFare(
    railKm: Int,
    trainClass: IrctcTrainClass,
  ): Int {
    val d = railKm.coerceIn(25, 3800)
    val curve =
      when (trainClass) {
        IrctcTrainClass.SL -> IRCTC_SL_CURVE
        IrctcTrainClass.THREE_E -> IRCTC_3E_CURVE
        IrctcTrainClass.THREE_A -> IRCTC_3A_CURVE
        IrctcTrainClass.TWO_A -> IRCTC_2A_CURVE
        IrctcTrainClass.CC -> IRCTC_CC_CURVE
      }
    return roundTo5(interpolateFare(d, curve))
  }

  fun computeIrctcTrainFare(
    railKm: Int,
    trainClass: IrctcTrainClass,
    roundTrip: Boolean = true,
    lastMileBusOneWayInr: Int = 0,
    isIsland: Boolean = false,
  ): Int {
    val railOneWay = computeIrctcRailOnlyFare(railKm, trainClass)
    val islandFerryOneWay = if (isIsland) 1_400 else 0
    val oneWayTotal = railOneWay + lastMileBusOneWayInr.coerceAtLeast(0) + islandFerryOneWay
    return if (roundTrip) oneWayTotal * 2 else oneWayTotal
  }

  fun computeBusFare(
    roadKm: Int,
    coachType: BusCoachType,
    roundTrip: Boolean = true,
    isMountainTerrain: Boolean = false,
    isIsland: Boolean = false,
  ): Int {
    val d = roadKm.coerceIn(15, 3500)
    val curve =
      when (coachType) {
        BusCoachType.ORDINARY -> BUS_ORDINARY_CURVE
        BusCoachType.AC_SEATER -> BUS_AC_SEATER_CURVE
        BusCoachType.VOLVO_SLEEPER -> BUS_VOLVO_CURVE
      }
    val baseOneWay =
      if (d < 50) {
        val ratio = d.toDouble() / 50.0
        val minFloor =
          when (coachType) {
            BusCoachType.ORDINARY -> 40.0
            BusCoachType.AC_SEATER -> 95.0
            BusCoachType.VOLVO_SLEEPER -> 160.0
          }
        (curve.first().second * ratio).coerceAtLeast(minFloor)
      } else {
        interpolateFare(d, curve)
      }
    val hillFactor = if (isMountainTerrain) 1.15 else 1.0
    val islandFerryAdd = if (isIsland) 1_100.0 else 0.0
    val oneWay = roundTo5(baseOneWay * hillFactor + islandFerryAdd)
    return if (roundTrip) oneWay * 2 else oneWay
  }

  fun computeRouteFareQuote(
    originPoint: GeoPoint,
    destPoint: GeoPoint,
    originLabel: String,
    destinationQuery: String,
    matchedPlace: ExploreDestination? = OnlineDestinationPriceCache.findDestinationMatch(destinationQuery),
    irctcClass: IrctcTrainClass = IrctcTrainClass.THREE_A,
    busCoachType: BusCoachType = BusCoachType.AC_SEATER,
  ): RouteFareQuote {
    val straightKm = computeHaversineKm(originPoint.lat, originPoint.lon, destPoint.lat, destPoint.lon)
    val destStation = TransitStationDirectory.findStationByQuery(destinationQuery)
    val effectiveMatchedPlace =
      matchedPlace ?: destStation?.let { OnlineDestinationPriceCache.findDestinationMatch(it.city) }
    val placeLower = "${effectiveMatchedPlace?.id.orEmpty()} ${effectiveMatchedPlace?.name.orEmpty()} ${effectiveMatchedPlace?.region.orEmpty()} $destinationQuery".lowercase()

    val matchedRailHub =
      if (destStation?.type == StationType.RAILWAY) null
      else effectiveMatchedPlace?.id?.let { RAILHEAD_HUB_BY_ID[it] }
    val directStationName =
      when {
        destStation?.type == StationType.RAILWAY -> destStation.searchDisplayLabel
        effectiveMatchedPlace?.id != null -> DIRECT_STATION_CODES[effectiveMatchedPlace.id]
        else -> null
      } ?: CURATED_CITY_COORDS.entries
        .firstOrNull { (k, _) -> k == destinationQuery.trim().lowercase() }
        ?.let { DIRECT_STATION_CODES[it.key] }

    val isMountain =
      effectiveMatchedPlace?.category == "Mountains" ||
        matchedRailHub != null ||
        listOf("himachal", "kashmir", "ladakh", "sikkim", "arunachal", "munnar", "ooty", "coorg").any { it in placeLower }
    val isIsland = "andaman" in placeLower || "lakshadweep" in placeLower || "havelock" in placeLower || "agatti" in placeLower || "neil" in placeLower
    val isInternational =
      matchedPlace?.category.equals("International", ignoreCase = true) ||
        straightKm > 3_100 ||
        listOf("dubai", "uae", "singapore", "bangkok", "thailand", "bali", "maldives", "vietnam", "london", "paris", "nepal", "bhutan", "sri lanka").any { it in placeLower }

    val roadMultiplier = if (isMountain) 1.35 else 1.21
    val roadKm = (straightKm * roadMultiplier).roundToInt().coerceAtLeast(15)

    // Compute exact rail track distance either directly to destination or to the mapped nearest IRCTC railhead
    val railStraightKm =
      if (matchedRailHub != null) {
        computeHaversineKm(originPoint.lat, originPoint.lon, matchedRailHub.lat, matchedRailHub.lon)
      } else {
        straightKm
      }
    val railKm = (railStraightKm * 1.24).roundToInt().coerceAtLeast(25)
    val lastMileBusOneWay = matchedRailHub?.lastMileBusOneWayInr ?: 0

    val irctcRailOnlyOneWay = computeIrctcRailOnlyFare(railKm, irctcClass)
    val irctcOneWay =
      computeIrctcTrainFare(
        railKm = railKm,
        trainClass = irctcClass,
        roundTrip = false,
        lastMileBusOneWayInr = lastMileBusOneWay,
        isIsland = isIsland,
      )
    val irctcRoundTrip = irctcOneWay * 2

    val busOneWay =
      computeBusFare(
        roadKm = roadKm,
        coachType = busCoachType,
        roundTrip = false,
        isMountainTerrain = isMountain,
        isIsland = isIsland,
      )
    val busRoundTrip = busOneWay * 2

    val bikeFuelMultiplier = if (isMountain) 3.05 else 2.60
    val bikeRoundTripRaw =
      when {
        isIsland -> 1_800 + (straightKm * 2.1).roundToInt().coerceAtMost(2_500)
        else -> (roadKm * 2 * bikeFuelMultiplier).roundToInt().coerceIn(250, 14_500)
      }
    val bikeRoundTrip = ((bikeRoundTripRaw + 25) / 50) * 50

    val flightRoundTripRaw =
      when {
        isInternational -> (12_000 + straightKm * 7.2).roundToInt().coerceIn(14_000, 82_000)
        isIsland -> (8_500 + straightKm * 4.8).roundToInt().coerceIn(10_500, 22_000)
        straightKm < 160 -> 4_800
        else -> {
          val hillAirportExtra = if (isMountain && ("leh" in placeLower || "srinagar" in placeLower || "tawang" in placeLower)) 2_400 else 0
          (3_800 + straightKm * 4.4 + hillAirportExtra).roundToInt().coerceIn(4_500, 19_500)
        }
      }
    val flightRoundTrip = ((flightRoundTripRaw + 25) / 50) * 50

    val cleanOrigin = originLabel.trim().ifBlank { originPoint.label.ifBlank { "Origin" } }
    val cleanDest =
      destStation?.searchDisplayLabel
        ?: matchedPlace?.name
        ?: destinationQuery.trim().ifBlank { destPoint.label }

    val stationSummary =
      when {
        isIsland -> "Port + Ferry"
        matchedRailHub != null -> "${matchedRailHub.stationCode} + ₹${matchedRailHub.lastMileBusOneWayInr} bus"
        directStationName != null -> directStationName
        else -> "${railKm} km rail"
      }

    val irctcNote =
      when {
        isIsland -> "${irctcClass.irctcBadge} ₹$irctcRailOnlyOneWay + ferry"
        matchedRailHub != null ->
          "${irctcClass.irctcBadge} to ${matchedRailHub.stationCode} ₹$irctcRailOnlyOneWay + Bus ₹${matchedRailHub.lastMileBusOneWayInr}/way"
        else -> "${irctcClass.irctcBadge} ₹$irctcOneWay/way • $stationSummary"
      }
    val busNote =
      when {
        isIsland -> "${busCoachType.badge} + ferry"
        else -> "${busCoachType.badge} ₹$busOneWay/way • ${roadKm} km road"
      }
    val bikeNote =
      if (isIsland) "Local scooter + jetty"
      else "Fuel ~${roadKm * 2} km round trip"
    val flightNote =
      when {
        isInternational -> "Int'l return (~${straightKm} km air)"
        straightKm < 160 -> "Nearby road/train faster"
        else -> "Return ~${straightKm} km air"
      }

    return RouteFareQuote(
      originLabel = cleanOrigin,
      destinationLabel = cleanDest,
      straightDistanceKm = straightKm,
      roadDistanceKm = roadKm,
      railDistanceKm = railKm,
      isMountainTerrain = isMountain,
      isIslandRoute = isIsland,
      isInternationalRoute = isInternational,
      railStationLabel = stationSummary,
      lastMileTransferOneWayInr = lastMileBusOneWay,
      irctcRailOnlyOneWayInr = irctcRailOnlyOneWay,
      irctcTrainOneWayInr = irctcOneWay,
      irctcTrainRoundTripInr = irctcRoundTrip,
      irctcTrainNote = irctcNote,
      busOneWayInr = busOneWay,
      busRoundTripInr = busRoundTrip,
      busNote = busNote,
      bikeRoundTripInr = bikeRoundTrip,
      bikeNote = bikeNote,
      flightRoundTripInr = flightRoundTrip,
      flightNote = flightNote,
    )
  }

  fun computeRouteQuoteForNames(
    originQuery: String,
    destinationQuery: String,
    originPointOverride: GeoPoint? = null,
    destPointOverride: GeoPoint? = null,
    matchedPlace: ExploreDestination? = OnlineDestinationPriceCache.findDestinationMatch(destinationQuery),
    irctcClass: IrctcTrainClass = IrctcTrainClass.THREE_A,
    busCoachType: BusCoachType = BusCoachType.AC_SEATER,
  ): RouteFareQuote? {
    val cleanOrigin = originQuery.trim()
    val cleanDest = destinationQuery.trim()
    if (cleanOrigin.isBlank() || cleanDest.isBlank()) return null
    val oPt = originPointOverride ?: findLocalCoords(cleanOrigin) ?: return null
    val dPt = destPointOverride ?: findLocalCoords(cleanDest, matchedPlace) ?: return null
    return computeRouteFareQuote(
      originPoint = oPt,
      destPoint = dPt,
      originLabel = cleanOrigin.ifBlank { oPt.label },
      destinationQuery = cleanDest,
      matchedPlace = matchedPlace,
      irctcClass = irctcClass,
      busCoachType = busCoachType,
    )
  }

  fun hasLocationPermission(context: Context): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  @SuppressLint("MissingPermission")
  suspend fun fetchCurrentGpsOrigin(context: Context): Result<GeoPoint> {
    if (!hasLocationPermission(context)) {
      return Result.failure(IllegalStateException("Location permission not granted"))
    }
    val client = LocationServices.getFusedLocationProviderClient(context)
    val coords =
      suspendCancellableCoroutine<Pair<Double, Double>?> { cont ->
        val tokenSource = CancellationTokenSource()
        cont.invokeOnCancellation { tokenSource.cancel() }
        client
          .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
          .addOnSuccessListener { curr ->
            if (curr != null) {
              if (cont.isActive) cont.resume(curr.latitude to curr.longitude)
            } else {
              client.lastLocation
                .addOnSuccessListener { last ->
                  if (cont.isActive) {
                    cont.resume(last?.let { it.latitude to it.longitude })
                  }
                }
                .addOnFailureListener {
                  if (cont.isActive) cont.resume(null)
                }
            }
          }
          .addOnFailureListener {
            client.lastLocation
              .addOnSuccessListener { last ->
                if (cont.isActive) cont.resume(last?.let { it.latitude to it.longitude })
              }
              .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
              }
          }
      } ?: return Result.failure(IllegalStateException("Unable to detect current GPS location. Try typing your city."))

    val (lat, lon) = coords
    val resolvedCityName =
      withContext(Dispatchers.IO) {
        runCatching {
          if (!Geocoder.isPresent()) return@runCatching ""
          val geocoder = Geocoder(context, Locale.getDefault())
          @Suppress("DEPRECATION")
          val address = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
          val city = address?.locality ?: address?.subAdminArea ?: address?.adminArea
          city?.trim().orEmpty()
        }.getOrDefault("")
      }.ifBlank {
        "GPS (${String.format(Locale.US, "%.2f, %.2f", lat, lon)})"
      }

    return Result.success(GeoPoint(lat, lon, resolvedCityName))
  }
}

fun OnlineHotelFoodQuote.withRouteFares(route: RouteFareQuote?): OnlineHotelFoodQuote {
  if (route == null) return this
  return copy(
    bikeRoundTripInr = route.bikeRoundTripInr,
    busRoundTripInr = route.busRoundTripInr,
    trainRoundTripInr = route.irctcTrainRoundTripInr,
    flightRoundTripInr = route.flightRoundTripInr,
    routeDistanceKm = route.roadDistanceKm,
    originLabel = route.originLabel,
    bikeRouteNote = route.bikeNote,
    busRouteNote = route.busNote,
    trainRouteNote = route.irctcTrainNote,
    flightRouteNote = route.flightNote,
    isTransportLiveOnline = true,
  )
}
