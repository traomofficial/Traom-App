package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlin.random.Random
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ai.AiItineraryGenerator
import com.example.ai.ItineraryBudgetTier
import com.example.ai.ItineraryLanguage
import com.example.ai.ItineraryPace
import com.example.ai.ItineraryTransportMode
import com.example.ai.MAX_CUSTOM_ITINERARY_DAYS
import com.example.ai.MIN_CUSTOM_ITINERARY_DAYS
import com.example.ai.buildSmartDayItinerary
import com.example.ai.defaultPaceForCategory
import com.example.ai.formatDayItineraryStep
import com.example.ai.renumberItinerarySteps
import com.example.data.model.Trip
import com.example.data.repository.normalizeSavedItineraryId
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomEmptyState
import com.example.ui.components.TraomTextField
import com.example.ui.components.TraomTopBar
import com.example.ui.components.TripCoverImage
import com.example.ui.components.traomResponsiveScreen
import com.example.util.generateExplorePhotoItineraryPdf
import com.example.util.openItineraryPdfFile
import com.example.util.shareItineraryPdfFile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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

private val exploreVisitSeedCounter = AtomicInteger(1)

internal fun nextExploreRefreshSeed(): Int =
  exploreVisitSeedCounter.getAndIncrement() * 31 + (System.currentTimeMillis() % 997).toInt()

internal fun shuffleExploreDestinations(
  destinations: List<ExploreDestination>,
  seed: Int,
): List<ExploreDestination> {
  if (destinations.size <= 1) return destinations
  return destinations.shuffled(Random(seed))
}

internal fun exploreCategoryToVibe(category: String, coverKey: String): String =
  when (category) {
    "Coast" -> "coast"
    "Mountains" -> "mountains"
    "Adventure", "Wildlife", "Offbeat" -> "adventure"
    "Heritage", "Spiritual" -> "city"
    else -> when (coverKey) {
      "coast" -> "coast"
      "hero" -> "city"
      else -> "mountains"
    }
  }

@Composable
fun ExploreScreen(
  onBack: () -> Unit,
  onCreateGroup: (
    destination: String,
    estimatedBudgetInr: Double,
    tripDays: Int,
    vibe: String,
    itinerarySteps: List<String>,
  ) -> Unit = { _, _, _, _, _ -> },
  onOpenBudgetEstimator: (String) -> Unit,
  modifier: Modifier = Modifier,
  savedItineraryIds: Set<String> = emptySet(),
  featuredDestination: String = "",
  onSaveToProfile: (placeName: String, photoUrl: String) -> Unit = { _, _ -> },
  onSaveItineraryToProfile: (
    place: ExploreDestination,
    photoUrl: String,
    onComplete: (Boolean, String) -> Unit,
  ) -> Unit = { _, _, cb -> cb(true, "") },
  onRemoveItineraryFromProfile: (
    placeId: String,
    placeName: String,
    onComplete: (Boolean, String) -> Unit,
  ) -> Unit = { _, _, cb -> cb(true, "") },
  activeTrips: List<Trip> = emptyList(),
  onPinItineraryToTrip: (tripId: String, tripName: String, steps: List<String>) -> Unit = { _, _, _ -> },
  onOpenTripChat: (tripId: String) -> Unit = {},
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("All") }
  var selectedState by remember { mutableStateOf<String?>(null) }
  var showStatePicker by remember { mutableStateOf(false) }
  var showCustomItineraryLauncher by remember { mutableStateOf(false) }
  var bestNowOnly by remember { mutableStateOf(false) }
  var savedOnly by remember { mutableStateOf(false) }
  var suggestedPlace by remember { mutableStateOf<ExploreDestination?>(null) }
  var suggestTrigger by remember { mutableIntStateOf(0) }
  var detailPlace by remember { mutableStateOf<ExploreDestination?>(null) }
  var detailPlaceInitialDays by remember { mutableStateOf<Int?>(null) }
  var detailPlaceInitialTransport by remember { mutableStateOf(ItineraryTransportMode.TRAIN) }
  var detailPlaceInitialLanguage by remember { mutableStateOf(ItineraryLanguage.ENGLISH) }

  var liveSearchResults by remember { mutableStateOf<List<ExploreDestination>>(emptyList()) }
  var isSearchingLive by remember { mutableStateOf(false) }
  var liveBrowseResults by remember { mutableStateOf<List<ExploreDestination>>(emptyList()) }
  var isLoadingMoreLive by remember { mutableStateOf(false) }
  var liveBrowseAttempted by remember { mutableStateOf(false) }

  val exploreScope = rememberCoroutineScope()
  val listState = rememberLazyListState()
  val currentMonth = remember { currentMonth1To12() }
  val currentMonthLabel = remember(currentMonth) { currentMonthShortName(currentMonth) }
  val savedCount =
    remember(savedItineraryIds) {
      val curatedSaved =
        EXPLORE_DESTINATIONS.count { place ->
          place.id in savedItineraryIds || normalizeSavedItineraryId(place.id) in savedItineraryIds
        }
      maxOf(curatedSaved, savedItineraryIds.size)
    }

  var refreshSeed by remember { mutableIntStateOf(nextExploreRefreshSeed()) }
  var photoRefreshVersion by remember { mutableIntStateOf(0) }
  var isRefreshingExplore by remember { mutableStateOf(false) }
  var hasLeftExplore by remember { mutableStateOf(false) }
  val exploreContext = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE,
        Lifecycle.Event.ON_STOP -> {
          hasLeftExplore = true
        }
        Lifecycle.Event.ON_RESUME -> {
          if (hasLeftExplore) {
            hasLeftExplore = false
            refreshSeed = nextExploreRefreshSeed()
            photoRefreshVersion++
            suggestedPlace = null
          }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val shuffledCatalog =
    remember(refreshSeed) {
      shuffleExploreDestinations(EXPLORE_DESTINATIONS, refreshSeed)
    }

  val filtered =
    remember(
      searchQuery,
      selectedCategory,
      selectedState,
      bestNowOnly,
      savedOnly,
      savedItineraryIds,
      currentMonth,
      shuffledCatalog,
    ) {
      val q = searchQuery.trim().lowercase()
      val matchesSpiritualKeyword =
        q in listOf("dharmik", "mandir", "temple", "temples", "tirth", "dham", "jyotirlinga", "shakti", "yatra", "bhakti", "darshan")
      val matchesHillKeyword = q in listOf("hill", "hills", "pahad", "snow", "mountain", "mountains")
      val matchesCoastKeyword = q in listOf("beach", "beaches", "island", "sea", "samundar")
      val matchesWildlifeKeyword = q in listOf("safari", "jungle", "tiger", "wildlife", "park", "parks", "national park", "sanctuary", "bird")
      val matchesHeritageKeyword = q in listOf("asi", "monument", "monuments", "fort", "forts", "palace", "unesco", "heritage", "caves", "ruins")
      shuffledCatalog.filter { place ->
        val categoryMatch =
          selectedCategory == "All" || place.category.equals(selectedCategory, ignoreCase = true)
        val stateMatch =
          selectedState.isNullOrBlank() || matchesIndiaState(place.region, selectedState.orEmpty())
        val seasonMatch = !bestNowOnly || isDestinationBestInMonth(place.bestSeason, currentMonth)
        val savedMatch =
          !savedOnly ||
            place.id in savedItineraryIds ||
            normalizeSavedItineraryId(place.id) in savedItineraryIds
        val queryMatch =
          q.isEmpty() ||
            place.name.lowercase().contains(q) ||
            place.region.lowercase().contains(q) ||
            resolveCanonicalIndiaState(place.region).lowercase().contains(q) ||
            place.highlight.lowercase().contains(q) ||
            place.category.lowercase().contains(q) ||
            place.id.lowercase().contains(q) ||
            place.nearbyHighlights.any { it.name.lowercase().contains(q) } ||
            (matchesSpiritualKeyword && place.category == "Spiritual") ||
            (matchesHillKeyword && place.category == "Mountains") ||
            (matchesCoastKeyword && place.category == "Coast") ||
            (matchesWildlifeKeyword && place.category == "Wildlife") ||
            (matchesHeritageKeyword && place.category == "Heritage")
        categoryMatch && stateMatch && seasonMatch && savedMatch && queryMatch
      }
    }

  val curatedMatchNames =
    remember(filtered) {
      filtered.map { it.name.lowercase() }.toSet()
    }
  val curatedMatchIds =
    remember(filtered) {
      filtered.map { it.id }.toSet()
    }

  // Live All-India search for any of 15,000+ India spots, ASI monuments, National Parks & Sanctuaries
  LaunchedEffect(searchQuery, selectedState, selectedCategory, savedOnly) {
    val cleanQ = searchQuery.trim()
    if (cleanQ.length < 3 || savedOnly) {
      liveSearchResults = emptyList()
      isSearchingLive = false
      return@LaunchedEffect
    }
    isSearchingLive = true
    delay(420)
    val fetched =
      AllIndiaPlaceSearchEngine.searchAllIndiaPlaces(
        rawQuery = cleanQ,
        stateFilter = selectedState,
        categoryFilter = selectedCategory.takeUnless { it == "All" },
        excludeIds = curatedMatchIds,
      )
    liveSearchResults =
      fetched.filter { item ->
        val normName = item.name.lowercase()
        curatedMatchNames.none { existing ->
          existing == normName || existing.contains(normName) || normName.contains(existing)
        }
      }
    isSearchingLive = false
  }

  // Reset live browse results when scope changes; auto-enrich smaller states/UTs
  LaunchedEffect(selectedState, selectedCategory, savedOnly) {
    liveBrowseResults = emptyList()
    liveBrowseAttempted = false
    isLoadingMoreLive = false
    val activeState = selectedState
    if (!activeState.isNullOrBlank() && !savedOnly && searchQuery.isBlank() && filtered.size <= 4) {
      isLoadingMoreLive = true
      val fetched =
        AllIndiaPlaceSearchEngine.discoverLiveIndiaPlaces(
          stateFilter = activeState,
          categoryFilter = selectedCategory.takeUnless { it == "All" },
          excludeIds = curatedMatchIds,
          excludeNames = curatedMatchNames,
        )
      liveBrowseResults = fetched
      liveBrowseAttempted = true
      isLoadingMoreLive = false
    }
  }

  fun triggerLiveBrowseLoad() {
    if (isLoadingMoreLive) return
    exploreScope.launch {
      isLoadingMoreLive = true
      val fetched =
        AllIndiaPlaceSearchEngine.discoverLiveIndiaPlaces(
          stateFilter = selectedState,
          categoryFilter = selectedCategory.takeUnless { it == "All" },
          excludeIds = curatedMatchIds,
          excludeNames = curatedMatchNames,
        )
      liveBrowseResults = fetched
      liveBrowseAttempted = true
      isLoadingMoreLive = false
    }
  }

  fun refreshExplorePage() {
    if (isRefreshingExplore) return
    exploreScope.launch {
      isRefreshingExplore = true
      refreshSeed = nextExploreRefreshSeed()
      photoRefreshVersion++
      suggestedPlace = null
      liveBrowseResults = emptyList()
      liveBrowseAttempted = false

      val cleanQ = searchQuery.trim()
      if (cleanQ.length >= 3 && !savedOnly) {
        isSearchingLive = true
        val fetchedSearch =
          AllIndiaPlaceSearchEngine.searchAllIndiaPlaces(
            rawQuery = cleanQ,
            stateFilter = selectedState,
            categoryFilter = selectedCategory.takeUnless { it == "All" },
            excludeIds = curatedMatchIds,
          )
        liveSearchResults =
          fetchedSearch.filter { item ->
            val normName = item.name.lowercase()
            curatedMatchNames.none { existing ->
              existing == normName || existing.contains(normName) || normName.contains(existing)
            }
          }
        isSearchingLive = false
      } else if (!savedOnly) {
        isLoadingMoreLive = true
        val fetchedBrowse =
          AllIndiaPlaceSearchEngine.discoverLiveIndiaPlaces(
            stateFilter = selectedState,
            categoryFilter = selectedCategory.takeUnless { it == "All" },
            excludeIds = curatedMatchIds,
            excludeNames = curatedMatchNames,
          )
        liveBrowseResults = fetchedBrowse
        liveBrowseAttempted = true
        isLoadingMoreLive = false
      }

      listState.animateScrollToItem(0)
      delay(300)
      isRefreshingExplore = false
      android.widget.Toast.makeText(
        exploreContext,
        "Explore refreshed with new picks & live photos",
        android.widget.Toast.LENGTH_SHORT,
      ).show()
    }
  }

  fun pickNextSuggestion() {
    val pool = filtered.ifEmpty { shuffledCatalog }
    val candidates = pool.filter { it.id != suggestedPlace?.id }.ifEmpty { pool }
    suggestedPlace = candidates.random()
    suggestTrigger++
  }

  LaunchedEffect(searchQuery, selectedCategory, selectedState, bestNowOnly, savedOnly, refreshSeed) {
    suggestedPlace?.let { current ->
      if (filtered.none { it.id == current.id }) {
        suggestedPlace = null
      }
    }
    listState.scrollToItem(0)
  }

  LaunchedEffect(suggestTrigger) {
    if (suggestTrigger > 0 && suggestedPlace != null) {
      listState.animateScrollToItem(0)
    }
  }

  Column(
    modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      TraomTopBar(
        title = "Explore India",
        subtitle = "28 States & 8 UTs • Live Photos & 5+ Nearby",
        onBack = onBack,
        trailing = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              onClick = { refreshExplorePage() },
              enabled = !isRefreshingExplore,
              color = TraomSurfaceElevated,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("explore_refresh_live_photos_button"),
            ) {
              Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center,
              ) {
                if (isRefreshingExplore) {
                  CircularProgressIndicator(
                    color = TraomGold,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                  )
                } else {
                  Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh explore page and live photos",
                    tint = TraomGold,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
            Button(
              onClick = { pickNextSuggestion() },
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, TraomGold),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              colors = ButtonDefaults.buttonColors(containerColor = TraomGoldSoft, contentColor = TraomGold),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("suggest_trip_button"),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(5.dp))
              Text("Suggest", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
          }
        },
      )

      LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "explore_search_and_filters") {
          Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              TraomTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "",
                placeholder = "Search any India place, ASI monument, park, temple...",
                leadingIcon = Icons.Filled.Search,
                modifier = Modifier.weight(1f),
                testTag = "explore_search_input",
              )
              if (searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { searchQuery = "" },
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Clear search",
                    tint = TraomTextSecondary,
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                onClick = { bestNowOnly = !bestNowOnly },
                color = if (bestNowOnly) TraomGoldSoft else TraomSurface,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, if (bestNowOnly) TraomGold else TraomBorder),
                modifier = Modifier.heightIn(min = 36.dp).testTag("explore_filter_best_now"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.WbSunny,
                    contentDescription = null,
                    tint = if (bestNowOnly) TraomGold else TraomTextSecondary,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "Best in $currentMonthLabel",
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = if (bestNowOnly) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (bestNowOnly) TraomGold else TraomTextPrimary,
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }

              Surface(
                onClick = { savedOnly = !savedOnly },
                color = if (savedOnly) TraomSuccess.copy(alpha = 0.16f) else TraomSurface,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, if (savedOnly) TraomSuccess else TraomBorder),
                modifier = Modifier.heightIn(min = 36.dp).testTag("explore_filter_saved_only"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = if (savedOnly) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = null,
                    tint = if (savedOnly) TraomSuccess else TraomGold,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "Saved ($savedCount)",
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = if (savedOnly) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (savedOnly) TraomSuccess else TraomTextPrimary,
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }

              if (selectedState != null || selectedCategory != "All" || bestNowOnly || savedOnly) {
                Surface(
                  onClick = {
                    selectedState = null
                    selectedCategory = "All"
                    bestNowOnly = false
                    savedOnly = false
                  },
                  color = TraomSurface,
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(1.dp, TraomBorder),
                  modifier = Modifier.heightIn(min = 36.dp).testTag("explore_clear_all_filters"),
                ) {
                  Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomTextSecondary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }
        }

        suggestedPlace?.let { spotlight ->
          item(key = "spotlight_card") {
            Surface(
              shape = RoundedCornerShape(20.dp),
              border = BorderStroke(1.5.dp, TraomGold),
              color = TraomGoldSoft.copy(alpha = 0.25f),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "SUGGESTED NEXT TRIP",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = TraomGold,
                    )
                  }
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                      onClick = { pickNextSuggestion() },
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                      Icon(Icons.Filled.Refresh, contentDescription = null, tint = TraomGold, modifier = Modifier.size(15.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Next", style = MaterialTheme.typography.labelMedium, color = TraomGold)
                    }
                    IconButton(
                      onClick = { suggestedPlace = null },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Filled.Close, contentDescription = "Close suggestion", tint = TraomTextSecondary, modifier = Modifier.size(18.dp))
                    }
                  }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val isSpotlightSaved =
                  spotlight.id in savedItineraryIds ||
                    normalizeSavedItineraryId(spotlight.id) in savedItineraryIds
                DestinationCardContent(
                  place = spotlight,
                  isSavedToProfile = isSpotlightSaved,
                  photoRefreshVersion = photoRefreshVersion,
                  onToggleSaveItinerary = { resolvedUrl ->
                    if (isSpotlightSaved) {
                      onRemoveItineraryFromProfile(spotlight.id, spotlight.name) { _, _ -> }
                    } else {
                      onSaveItineraryToProfile(spotlight.copy(itinerary = emptyList()), resolvedUrl) { _, _ -> }
                    }
                  },
                  onOpenDetails = {
                    detailPlaceInitialDays = null
                    detailPlaceInitialTransport = ItineraryTransportMode.TRAIN
                    detailPlaceInitialLanguage = ItineraryLanguage.ENGLISH
                    detailPlace = spotlight
                  },
                  onPlanTrip = { onOpenBudgetEstimator(spotlight.name) },
                )
              }
            }
          }
        }

        if (filtered.isEmpty() && liveSearchResults.isEmpty() && !isSearchingLive && liveBrowseResults.isEmpty() && !isLoadingMoreLive) {
          item {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              TraomEmptyState(
                icon = Icons.Filled.Search,
                title = "No Place Match Yet",
                message = "Try searching with 3+ letters for All-India live results, or plan any custom destination in Budget Estimator.",
                actionText = "Reset Filters",
                onAction = {
                  searchQuery = ""
                  selectedCategory = "All"
                  selectedState = null
                  bestNowOnly = false
                  savedOnly = false
                  suggestedPlace = null
                },
              )
              val cleanDest = searchQuery.trim()
              if (cleanDest.length >= 2) {
                OutlinedButton(
                  onClick = { onOpenBudgetEstimator(cleanDest) },
                  modifier = Modifier.fillMaxWidth().height(48.dp),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, TraomGold),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomGold),
                ) {
                  Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Plan $cleanDest in Budget Estimator", fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        } else {
          items(
            filtered,
            key = { it.id },
            contentType = { "explore_destination_card" },
          ) { place ->
            val isPlaceSaved =
              place.id in savedItineraryIds ||
                normalizeSavedItineraryId(place.id) in savedItineraryIds
            DestinationCardContent(
              place = place,
              isSavedToProfile = isPlaceSaved,
              photoRefreshVersion = photoRefreshVersion,
              onToggleSaveItinerary = { resolvedUrl ->
                if (isPlaceSaved) {
                  onRemoveItineraryFromProfile(place.id, place.name) { _, _ -> }
                } else {
                  onSaveItineraryToProfile(place.copy(itinerary = emptyList()), resolvedUrl) { _, _ -> }
                }
              },
              onOpenDetails = {
                detailPlaceInitialDays = null
                detailPlaceInitialTransport = ItineraryTransportMode.TRAIN
                detailPlaceInitialLanguage = ItineraryLanguage.ENGLISH
                detailPlace = place
              },
              onPlanTrip = { onOpenBudgetEstimator(place.name) },
            )
          }

          if (isSearchingLive && searchQuery.trim().length >= 3) {
            item(key = "live_search_loading") {
              Surface(
                color = TraomSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CircularProgressIndicator(color = TraomGold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                  Text(
                    text = "Searching 15,000+ India places for \"${searchQuery.trim()}\"...",
                    style = MaterialTheme.typography.labelMedium,
                    color = TraomTextPrimary,
                  )
                }
              }
            }
          }

          if (liveSearchResults.isNotEmpty()) {
            item(key = "live_search_header") {
              Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = TraomGold, modifier = Modifier.size(16.dp))
                Text(
                  text = "LIVE ALL-INDIA MATCHES (${liveSearchResults.size})",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
                  color = TraomGold,
                )
              }
            }
            items(
              liveSearchResults,
              key = { "live_q_${it.id}" },
              contentType = { "explore_destination_card" },
            ) { livePlace ->
              val isPlaceSaved =
                livePlace.id in savedItineraryIds ||
                  normalizeSavedItineraryId(livePlace.id) in savedItineraryIds
              DestinationCardContent(
                place = livePlace,
                isSavedToProfile = isPlaceSaved,
                photoRefreshVersion = photoRefreshVersion,
                onToggleSaveItinerary = { resolvedUrl ->
                  if (isPlaceSaved) {
                    onRemoveItineraryFromProfile(livePlace.id, livePlace.name) { _, _ -> }
                  } else {
                    onSaveItineraryToProfile(livePlace.copy(itinerary = emptyList()), resolvedUrl) { _, _ -> }
                  }
                },
                onOpenDetails = {
                  detailPlaceInitialDays = null
                  detailPlaceInitialTransport = ItineraryTransportMode.TRAIN
                  detailPlaceInitialLanguage = ItineraryLanguage.ENGLISH
                  detailPlace = livePlace
                },
                onPlanTrip = { onOpenBudgetEstimator(livePlace.name) },
              )
            }
          }

          if (searchQuery.isBlank() && !savedOnly) {
            if (liveBrowseResults.isNotEmpty()) {
              item(key = "live_browse_header") {
                val label =
                  listOfNotNull(
                    selectedState,
                    selectedCategory.takeUnless { it == "All" },
                  ).joinToString(" • ").ifBlank { "All India" }
                Row(
                  modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = TraomGold, modifier = Modifier.size(16.dp))
                  Text(
                    text = "MORE LIVE SPOTS • ${label.uppercase()} (${liveBrowseResults.size})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
                    color = TraomGold,
                  )
                }
              }
              items(
                liveBrowseResults,
                key = { "live_b_${it.id}" },
                contentType = { "explore_destination_card" },
              ) { livePlace ->
                val isPlaceSaved =
                  livePlace.id in savedItineraryIds ||
                    normalizeSavedItineraryId(livePlace.id) in savedItineraryIds
                DestinationCardContent(
                  place = livePlace,
                  isSavedToProfile = isPlaceSaved,
                  photoRefreshVersion = photoRefreshVersion,
                  onToggleSaveItinerary = { resolvedUrl ->
                    if (isPlaceSaved) {
                      onRemoveItineraryFromProfile(livePlace.id, livePlace.name) { _, _ -> }
                    } else {
                      onSaveItineraryToProfile(livePlace.copy(itinerary = emptyList()), resolvedUrl) { _, _ -> }
                    }
                  },
                  onOpenDetails = {
                    detailPlaceInitialDays = null
                    detailPlaceInitialTransport = ItineraryTransportMode.TRAIN
                    detailPlaceInitialLanguage = ItineraryLanguage.ENGLISH
                    detailPlace = livePlace
                  },
                  onPlanTrip = { onOpenBudgetEstimator(livePlace.name) },
                )
              }
            }

            item(key = "explore_live_footer") {
              val scopeLabel =
                when {
                  !selectedState.isNullOrBlank() && selectedCategory != "All" -> "$selectedState $selectedCategory"
                  !selectedState.isNullOrBlank() -> selectedState.orEmpty()
                  selectedCategory == "Heritage" -> "ASI & Heritage"
                  selectedCategory == "Wildlife" -> "Parks & Sanctuaries"
                  selectedCategory != "All" -> selectedCategory
                  else -> "All India"
                }
              ExploreLiveDiscoveryFooterCard(
                scopeLabel = scopeLabel,
                isLoading = isLoadingMoreLive,
                hasLoadedLive = liveBrowseAttempted,
                liveCount = liveBrowseResults.size,
                onDiscoverMore = { triggerLiveBrowseLoad() },
              )
            }
          }
        }
      }
    }
  }

  if (showStatePicker) {
    IndiaStatePickerDialog(
      selectedState = selectedState,
      curatedDestinations = EXPLORE_DESTINATIONS,
      onSelectState = { picked ->
        selectedState = picked
        showStatePicker = false
      },
      onDismiss = { showStatePicker = false },
    )
  }

  if (showCustomItineraryLauncher) {
    CustomPlaceItineraryLauncherDialog(
      defaultState = selectedState,
      onDismiss = { showCustomItineraryLauncher = false },
      onLaunch = { customPlace, chosenDays, chosenTransport, chosenLanguage ->
        showCustomItineraryLauncher = false
        detailPlaceInitialDays = chosenDays
        detailPlaceInitialTransport = chosenTransport
        detailPlaceInitialLanguage = chosenLanguage
        detailPlace = customPlace
      },
    )
  }

  detailPlace?.let { selected ->
    val isSelectedSaved =
      selected.id in savedItineraryIds ||
        normalizeSavedItineraryId(selected.id) in savedItineraryIds
    DestinationItineraryGalleryDialog(
      place = selected,
      isSavedToProfile = isSelectedSaved,
      featuredDestination = featuredDestination,
      initialPhotoRefreshVersion = photoRefreshVersion,
      initialSelectedDays = detailPlaceInitialDays,
      initialTransportMode = detailPlaceInitialTransport,
      initialLanguage = detailPlaceInitialLanguage,
      onDismiss = {
        detailPlace = null
        detailPlaceInitialDays = null
      },
      onSaveToProfile = { label, photoUrl ->
        onSaveToProfile(label, photoUrl)
        onSaveItineraryToProfile(selected.copy(itinerary = emptyList()), photoUrl) { _, _ -> }
      },
      onSaveItinerary = { customizedPlace, photoUrl, onComplete ->
        onSaveItineraryToProfile(customizedPlace, photoUrl, onComplete)
      },
      onRemoveFromProfile = { onComplete ->
        onRemoveItineraryFromProfile(selected.id, selected.name, onComplete)
      },
      onCreateGroupWithDays = { customDays, estimatedBudgetInr, steps ->
        detailPlace = null
        detailPlaceInitialDays = null
        onCreateGroup(
          selected.name,
          estimatedBudgetInr.toDouble(),
          customDays,
          exploreCategoryToVibe(selected.category, selected.coverKey),
          steps,
        )
      },
      onPlanTrip = {
        detailPlace = null
        detailPlaceInitialDays = null
        onOpenBudgetEstimator(selected.name)
      },
      activeTrips = activeTrips,
      onPinItineraryToTrip = onPinItineraryToTrip,
      onOpenTripChat = { tripId ->
        detailPlace = null
        detailPlaceInitialDays = null
        onOpenTripChat(tripId)
      },
    )
  }
}

@Composable
private fun TraomOriginalRemotePhoto(
  photoUrl: String?,
  fallbackCoverKey: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  showLoadingSpinner: Boolean = false,
  onPhotoLoaded: (Boolean) -> Unit = {},
) {
  val context = LocalContext.current
  var isLoaded by remember(photoUrl) { mutableStateOf(false) }
  var isLoading by remember(photoUrl) { mutableStateOf(!photoUrl.isNullOrBlank()) }

  Box(modifier = modifier) {
    TripCoverImage(
      coverKey = fallbackCoverKey,
      contentDescription = contentDescription,
      modifier = Modifier.fillMaxSize(),
    )
    if (!photoUrl.isNullOrBlank()) {
      val imageRequest =
        remember(photoUrl, context) {
          ImageRequest.Builder(context)
            .data(photoUrl)
            .addHeader("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
            .crossfade(true)
            .build()
        }
      AsyncImage(
        model = imageRequest,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        onLoading = {
          isLoading = true
          isLoaded = false
          onPhotoLoaded(false)
        },
        onSuccess = {
          isLoading = false
          isLoaded = true
          onPhotoLoaded(true)
        },
        onError = {
          isLoading = false
          isLoaded = false
          onPhotoLoaded(false)
        },
        modifier = Modifier.fillMaxSize(),
      )
      if (isLoaded) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color(0x550D0D0D), Color(0x180D0D0D), Color(0xD80D0D0D))
                )
              )
        )
      }
    }
    if (showLoadingSpinner && isLoading) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          color = TraomSurface.copy(alpha = 0.78f),
          shape = CircleShape,
        ) {
          CircularProgressIndicator(
            color = TraomGold,
            strokeWidth = 2.dp,
            modifier = Modifier.padding(8.dp).size(22.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun DestinationCardContent(
  place: ExploreDestination,
  isSavedToProfile: Boolean,
  photoRefreshVersion: Int = 0,
  onToggleSaveItinerary: (photoUrl: String) -> Unit = {},
  onOpenDetails: () -> Unit,
  onPlanTrip: () -> Unit,
) {
  var photoUrl by remember(place.wikiTitle) { mutableStateOf<String?>(null) }
  var originalPhotoReady by remember(place.wikiTitle) { mutableStateOf(false) }
  var isRefreshingPhoto by remember(place.wikiTitle) { mutableStateOf(false) }

  LaunchedEffect(place.wikiTitle, photoRefreshVersion) {
    if (photoRefreshVersion > 0) isRefreshingPhoto = true
    photoUrl =
      DestinationPhotoCache.fetchLiveThumbnailUrl(
        wikiTitle = place.wikiTitle,
        fallbackQuery = "${place.name} ${place.region}",
        refreshVersion = photoRefreshVersion,
      )
    isRefreshingPhoto = false
  }

  val nearbyList = remember(place.id) { place.nearbyHighlights }

  TraomCard(
    modifier = Modifier.fillMaxWidth().testTag("explore_card_${place.id}"),
    onClick = onOpenDetails,
    borderColor = if (isSavedToProfile) TraomGold.copy(alpha = 0.65f) else TraomBorder,
    contentPadding = PaddingValues(0.dp),
  ) {
    Box(modifier = Modifier.fillMaxWidth().height(220.dp)) {
      TraomOriginalRemotePhoto(
        photoUrl = photoUrl,
        fallbackCoverKey = place.coverKey,
        contentDescription = place.name,
        showLoadingSpinner = isRefreshingPhoto,
        onPhotoLoaded = { originalPhotoReady = it },
        modifier = Modifier.fillMaxSize(),
      )

      // Smooth editorial gradient vignette for crisp text readability on any photo
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                0.0f to Color(0x70090909),
                0.38f to Color(0x16090909),
                1.0f to Color(0xEE0B0B0B),
              )
            )
      )

      // Top overlay chips: Season + Quick Save Bookmark
      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            color = Color(0xB8111111),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.2f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Filled.WbTwilight, contentDescription = null, tint = TraomGold, modifier = Modifier.size(12.dp))
              Text(
                text = place.bestSeason,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
          if (AllIndiaPlaceSearchEngine.isLiveDestination(place)) {
            Surface(
              color = Color(0xCC0D2418),
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(0.8.dp, TraomSuccess.copy(alpha = 0.75f)),
            ) {
              Text(
                text = "LIVE INDIA",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                color = TraomSuccess,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
        Surface(
          onClick = { onToggleSaveItinerary(photoUrl.orEmpty()) },
          color = if (isSavedToProfile) TraomGoldSoft else Color(0xCC12100B),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, if (isSavedToProfile) TraomGold else TraomGold.copy(alpha = 0.7f)),
          modifier = Modifier.testTag("explore_quick_save_${place.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = if (isSavedToProfile) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
              contentDescription = if (isSavedToProfile) "Remove ${place.name} itinerary from Profile" else "Save ${place.name} itinerary to Profile",
              tint = if (isSavedToProfile) TraomSuccess else TraomGold,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = if (isSavedToProfile) "Saved" else "Save",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = if (isSavedToProfile) TraomSuccess else TraomGold,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      // Bottom-inside-photo: Destination Headline + Nearby Spots Pill
      Row(
        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = place.name,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TraomGold, modifier = Modifier.size(13.dp))
            Text(
              text = "${place.region} • ${nearbyList.size.coerceAtLeast(MIN_NEARBY_VISIT_SPOTS)}+ nearby spots",
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFE5E5EA),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (originalPhotoReady) {
              Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = "Original Photo",
                tint = TraomGold,
                modifier = Modifier.size(12.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Surface(
          onClick = onOpenDetails,
          color = Color(0xE012100B),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.85f)),
          modifier = Modifier.testTag("explore_badge_itinerary_${place.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = TraomGold, modifier = Modifier.size(13.dp))
            Text(
              text = "Itinerary",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
          }
        }
      }
    }

    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = place.highlight,
        style = MaterialTheme.typography.bodyMedium,
        color = TraomTextSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onOpenDetails,
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("explore_itinerary_${place.id}"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = TraomGoldSoft.copy(alpha = 0.45f), contentColor = TraomGold),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        ) {
          Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Itinerary & Info",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Button(
          onClick = onPlanTrip,
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("explore_plan_trip_${place.id}"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = TraomGold,
              contentColor = TraomOnGold,
            ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.GroupAdd,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Plan Trip",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun DestinationItineraryGalleryDialog(
  place: ExploreDestination,
  isSavedToProfile: Boolean,
  featuredDestination: String = "",
  initialPhotoRefreshVersion: Int = 0,
  initialSelectedDays: Int? = null,
  initialTransportMode: ItineraryTransportMode = ItineraryTransportMode.TRAIN,
  initialLanguage: ItineraryLanguage = ItineraryLanguage.ENGLISH,
  onDismiss: () -> Unit,
  onSaveToProfile: (placeName: String, photoUrl: String) -> Unit,
  onSaveItinerary: (customizedPlace: ExploreDestination, photoUrl: String, onComplete: (Boolean, String) -> Unit) -> Unit,
  onRemoveFromProfile: (onComplete: (Boolean, String) -> Unit) -> Unit,
  onCreateGroupWithDays: (days: Int, estimatedBudgetInr: Int, steps: List<String>) -> Unit,
  onPlanTrip: () -> Unit,
  activeTrips: List<Trip> = emptyList(),
  onPinItineraryToTrip: (tripId: String, tripName: String, steps: List<String>) -> Unit = { _, _, _ -> },
  onOpenTripChat: (tripId: String) -> Unit = {},
) {
  val coroutineScope = rememberCoroutineScope()
  val context = LocalContext.current
  val defaultPace = remember(place.id) { defaultPaceForCategory(place.category) }
  val howToReach = remember(place.id) { resolveHowToReach(place) }
  val originState by TravelOriginSession.state.collectAsStateWithLifecycle()

  var liveNearbySpots by remember(place.id) { mutableStateOf(place.nearbyHighlights) }
  var isNearbyLoading by remember(place.id) { mutableStateOf(true) }
  var galleryRefreshTick by remember(place.id) { mutableIntStateOf(initialPhotoRefreshVersion) }
  var nearbyRefreshTick by remember(place.id) { mutableIntStateOf(initialPhotoRefreshVersion) }

  var selectedDays by remember(place.id, initialSelectedDays) {
    mutableStateOf(initialSelectedDays?.coerceIn(MIN_CUSTOM_ITINERARY_DAYS, MAX_CUSTOM_ITINERARY_DAYS))
  }
  var selectedPace by remember(place.id) { mutableStateOf(defaultPace) }
  var selectedBudgetTier by remember(place.id) { mutableStateOf(ItineraryBudgetTier.COMFORT) }
  var selectedTransportMode by remember(place.id, initialTransportMode) { mutableStateOf(initialTransportMode) }
  var selectedLanguage by remember(place.id, initialLanguage) { mutableStateOf(initialLanguage) }
  var originCity by remember(place.id) { mutableStateOf(originState.originName) }
  var activeSteps by remember(place.id, initialSelectedDays, initialTransportMode, initialLanguage) {
    mutableStateOf(
      initialSelectedDays?.let { preset ->
        buildSmartDayItinerary(
          place = place,
          days = preset,
          pace = defaultPace,
          nearbySpotsOverride = place.nearbyHighlights,
          originCity = originState.originName,
          budgetTier = ItineraryBudgetTier.COMFORT,
          transportMode = initialTransportMode,
          language = initialLanguage,
        )
      } ?: emptyList()
    )
  }
  var isAiGeneratedPlan by remember(place.id) { mutableStateOf(false) }
  var isCustomEdited by remember(place.id) { mutableStateOf(initialSelectedDays != null) }
  var hasManualDayEdits by remember(place.id) { mutableStateOf(false) }
  var isGeneratingAi by remember(place.id) { mutableStateOf(false) }
  var aiStatusNotice by remember(place.id) { mutableStateOf<String?>(null) }
  var editingDayIndex by remember(place.id) { mutableStateOf<Int?>(null) }

  var liveWeather by remember(place.id) { mutableStateOf<ExploreLiveWeather?>(null) }
  var isWeatherLoading by remember(place.id) { mutableStateOf(true) }

  var galleryUrls by remember(place.wikiTitle) { mutableStateOf<List<String>>(emptyList()) }
  var fallbackThumbUrl by remember(place.wikiTitle) { mutableStateOf("") }
  var selectedPhotoIndex by remember(place.wikiTitle) { mutableIntStateOf(0) }
  var isGalleryLoading by remember(place.wikiTitle) { mutableStateOf(true) }
  var selectedNearbySpot by remember(place.id) { mutableStateOf<NearbyAttraction?>(null) }
  var pinnedSpotsLocal by remember(place.id) { mutableStateOf<Set<String>>(emptySet()) }
  var isSavingItinerary by remember(place.id) { mutableStateOf(false) }
  var saveStatusBanner by remember(place.id) { mutableStateOf<Pair<Boolean, String>?>(null) }
  var isGeneratingPdf by remember(place.id) { mutableStateOf(false) }
  var generatedPdfFile by remember(place.id, selectedDays, activeSteps, selectedLanguage, selectedTransportMode, selectedPace, selectedBudgetTier, originCity, liveNearbySpots) { mutableStateOf<File?>(null) }
  var pdfStatusNotice by remember(place.id, selectedDays, activeSteps, selectedLanguage, selectedTransportMode, selectedPace, selectedBudgetTier, originCity, liveNearbySpots) { mutableStateOf<String?>(null) }
  var showPinTripPickerDialog by remember(place.id) { mutableStateOf(false) }
  var pinnedTripBanner by remember(place.id) { mutableStateOf<Pair<String, String>?>(null) }

  val scaledBudgetInr =
    remember(place.id, selectedDays, selectedBudgetTier) {
      val baseQuote = OnlineDestinationPriceCache.cachedOrBaseline(place.name, place)
      val baseTotal = place.budgetGuide(baseQuote).computeCustomPlanTotal(days = selectedDays ?: 1, people = 1)
      ((baseTotal * selectedBudgetTier.costMultiplier) / 50.0).roundToInt().coerceAtLeast(10) * 50
    }

  fun applyDurationAndPace(
    newDays: Int,
    newPace: ItineraryPace,
    newBudgetTier: ItineraryBudgetTier = selectedBudgetTier,
    newOriginCity: String = originCity,
    newTransportMode: ItineraryTransportMode = selectedTransportMode,
    newLanguage: ItineraryLanguage = selectedLanguage,
  ) {
    val clamped = newDays.coerceIn(MIN_CUSTOM_ITINERARY_DAYS, MAX_CUSTOM_ITINERARY_DAYS)
    selectedDays = clamped
    selectedPace = newPace
    selectedBudgetTier = newBudgetTier
    selectedTransportMode = newTransportMode
    selectedLanguage = newLanguage
    originCity = newOriginCity
    hasManualDayEdits = false
    val cachedAi =
      AiItineraryGenerator.cachedPlan(
        placeId = place.id,
        days = clamped,
        pace = newPace,
        budgetTier = newBudgetTier,
        originCity = newOriginCity,
        transportMode = newTransportMode,
        language = newLanguage,
      )
    if (cachedAi != null) {
      activeSteps = cachedAi
      isAiGeneratedPlan = true
      isCustomEdited = true
      aiStatusNotice =
        "Loaded AI $clamped-day ${newTransportMode.shortLabel} (${newLanguage.shortLabel}) plan"
    } else {
      activeSteps =
        buildSmartDayItinerary(
          place = place,
          days = clamped,
          pace = newPace,
          nearbySpotsOverride = liveNearbySpots,
          originCity = newOriginCity,
          budgetTier = newBudgetTier,
          transportMode = newTransportMode,
          language = newLanguage,
        )
      isAiGeneratedPlan = false
      isCustomEdited = true
      aiStatusNotice = null
    }
  }

  LaunchedEffect(place.id) {
    isWeatherLoading = true
    liveWeather = ExploreWeatherCache.fetchLiveWeather(place)
    isWeatherLoading = false
  }

  LaunchedEffect(place.id, nearbyRefreshTick) {
    isNearbyLoading = true
    val fetchedNearby =
      AllIndiaPlaceSearchEngine.fetchLiveNearbyAttractions(
        place = place,
        minCount = MIN_NEARBY_VISIT_SPOTS,
        maxCount = 8,
        forceRefresh = nearbyRefreshTick > initialPhotoRefreshVersion,
      )
    if (fetchedNearby.size >= MIN_NEARBY_VISIT_SPOTS) {
      liveNearbySpots = fetchedNearby
      val activeDays = selectedDays
      if (activeDays != null && !isAiGeneratedPlan && !hasManualDayEdits) {
        activeSteps =
          buildSmartDayItinerary(
            place = place,
            days = activeDays,
            pace = selectedPace,
            nearbySpotsOverride = fetchedNearby,
            originCity = originCity,
            budgetTier = selectedBudgetTier,
            transportMode = selectedTransportMode,
            language = selectedLanguage,
          )
      }
    }
    isNearbyLoading = false
  }

  LaunchedEffect(place.wikiTitle, galleryRefreshTick) {
    isGalleryLoading = true
    val forceFresh = galleryRefreshTick > initialPhotoRefreshVersion
    fallbackThumbUrl =
      DestinationPhotoCache.fetchLiveThumbnailUrl(
        wikiTitle = place.wikiTitle,
        fallbackQuery = "${place.name} ${place.region}",
        refreshVersion = galleryRefreshTick,
      ).orEmpty()
    val extraTitles =
      liveNearbySpots.take(6).map { it.wikiTitle }.filter { it.isNotBlank() }
    galleryUrls =
      DestinationPhotoCache.fetchGalleryUrls(
        wikiTitle = place.wikiTitle,
        extraWikiTitles = extraTitles,
        forceRefresh = forceFresh,
        fallbackQuery = "${place.name} ${place.region}",
      )
    if (forceFresh) selectedPhotoIndex = 0
    isGalleryLoading = false
  }

  val activePhotoUrl = galleryUrls.getOrNull(selectedPhotoIndex).orEmpty().ifBlank { fallbackThumbUrl }
  val customizedPlaceSnapshot =
    remember(place, activeSteps, selectedDays) {
      place.copy(
        itinerary = if (selectedDays != null && activeSteps.isNotEmpty()) activeSteps else emptyList()
      )
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.95f),
    containerColor = TraomSurface,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(place.name, color = TraomTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(
            text =
              "${place.region} • Best: ${place.bestSeason}" +
                (selectedDays?.let { " • ${it}D Plan" } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = TraomGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = { shareCustomItinerary(context, place, selectedDays, activeSteps) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("share_itinerary_header_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = "Share ${place.name} plan",
            tint = TraomGold,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Large Hero Original Photo Preview with Next/Prev Gallery Controls
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(206.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(TraomSurfaceElevated),
        ) {
          TraomOriginalRemotePhoto(
            photoUrl = activePhotoUrl.ifBlank { null },
            fallbackCoverKey = place.coverKey,
            contentDescription = "${place.name} featured view",
            showLoadingSpinner = isGalleryLoading || activePhotoUrl.isNotBlank(),
            modifier = Modifier.fillMaxSize(),
          )
          Surface(
            color = TraomSurface.copy(alpha = 0.85f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.8.dp, TraomGold),
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = TraomGold, modifier = Modifier.size(12.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text =
                  if (isGalleryLoading && galleryUrls.isEmpty()) "Loading Live Photos..."
                  else if (galleryUrls.isEmpty()) "Live Preview"
                  else "Live ${selectedPhotoIndex + 1}/${galleryUrls.size}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
            }
          }
          Surface(
            onClick = {
              if (!isGalleryLoading) {
                galleryRefreshTick++
                nearbyRefreshTick++
              }
            },
            color = TraomSurface.copy(alpha = 0.86f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.8.dp, TraomGold.copy(alpha = 0.8f)),
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).testTag("refresh_destination_live_photos"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (isGalleryLoading) {
                CircularProgressIndicator(color = TraomGold, strokeWidth = 1.6.dp, modifier = Modifier.size(11.dp))
              } else {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh live photos", tint = TraomGold, modifier = Modifier.size(12.dp))
              }
              Text(
                text = if (isGalleryLoading) "Updating" else "Live Update",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = TraomGold,
              )
            }
          }
          if (galleryUrls.size > 1) {
            IconButton(
              onClick = {
                selectedPhotoIndex = if (selectedPhotoIndex <= 0) galleryUrls.lastIndex else selectedPhotoIndex - 1
              },
              modifier =
                Modifier.align(Alignment.CenterStart)
                  .padding(6.dp)
                  .clip(CircleShape)
                  .background(TraomSurface.copy(alpha = 0.72f)),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous photo",
                tint = TraomTextPrimary,
              )
            }
            IconButton(
              onClick = {
                selectedPhotoIndex = if (selectedPhotoIndex >= galleryUrls.lastIndex) 0 else selectedPhotoIndex + 1
              },
              modifier =
                Modifier.align(Alignment.CenterEnd)
                  .padding(6.dp)
                  .clip(CircleShape)
                  .background(TraomSurface.copy(alpha = 0.72f)),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next photo",
                tint = TraomTextPrimary,
              )
            }
          }
        }

        if (galleryUrls.size > 1) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(galleryUrls.size) { index ->
              val url = galleryUrls[index]
              val isSelected = selectedPhotoIndex == index
              Surface(
                onClick = { selectedPhotoIndex = index },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) TraomGold else TraomBorder),
                modifier = Modifier.size(width = 76.dp, height = 54.dp),
              ) {
                TraomOriginalRemotePhoto(
                  photoUrl = url,
                  fallbackCoverKey = place.coverKey,
                  contentDescription = "${place.name} thumbnail ${index + 1}",
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
          }
        }

        Surface(
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, TraomBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = place.highlight,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            color = TraomTextPrimary,
            modifier = Modifier.padding(12.dp),
          )
        }

        // Live Weather + Packing Tip & How to Reach + Maps Strip
        Row(
          modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomBorder),
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_live_weather_card"),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                val weatherIcon =
                  if (liveWeather?.condition?.contains("Rain", ignoreCase = true) == true ||
                    liveWeather?.condition?.contains("Cloud", ignoreCase = true) == true ||
                    liveWeather?.condition?.contains("Overcast", ignoreCase = true) == true
                  ) {
                    Icons.Filled.Cloud
                  } else {
                    Icons.Filled.WbSunny
                  }
                Icon(weatherIcon, contentDescription = null, tint = TraomGold, modifier = Modifier.size(14.dp))
                Text(
                  text = "LIVE WEATHER",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
                  color = TraomGold,
                  maxLines = 1,
                )
              }
              val currentWeather = liveWeather
              when {
                isWeatherLoading -> {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    CircularProgressIndicator(color = TraomGold, strokeWidth = 1.8.dp, modifier = Modifier.size(13.dp))
                    Text(
                      text = "Checking live weather...",
                      style = MaterialTheme.typography.labelSmall,
                      color = TraomTextSecondary,
                    )
                  }
                }
                currentWeather != null -> {
                  Text(
                    text = "${currentWeather.tempC}°C • ${currentWeather.condition}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = currentWeather.packingTip,
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                    color = TraomTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                else -> {
                  Text(
                    text = "Best: ${place.bestSeason}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "Check local forecast before travel",
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomTextSecondary,
                    maxLines = 2,
                  )
                }
              }
            }
          }

          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomBorder),
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_how_to_reach_card"),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(Icons.Filled.DirectionsTransit, contentDescription = null, tint = TraomGold, modifier = Modifier.size(14.dp))
                Text(
                  text = "HOW TO REACH",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
                  color = TraomGold,
                  maxLines = 1,
                )
              }
              Text(
                text = "Rail: ${howToReach.nearestRail}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Air: ${howToReach.nearestAirport}",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Surface(
                onClick = { openPlaceInGoogleMaps(context, place.name, place.region) },
                color = TraomGoldSoft,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.8.dp, TraomGold),
                modifier = Modifier.fillMaxWidth().testTag("open_place_in_maps_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Filled.Map, contentDescription = null, tint = TraomGold, modifier = Modifier.size(12.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Open in Maps",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }

        if (isSavedToProfile && !isCustomEdited) {
          OutlinedButton(
            enabled = !isSavingItinerary,
            onClick = {
              isSavingItinerary = true
              saveStatusBanner = null
              onRemoveFromProfile { ok, msg ->
                isSavingItinerary = false
                saveStatusBanner = ok to msg
              }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("remove_itinerary_profile_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomError),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
          ) {
            if (isSavingItinerary) {
              CircularProgressIndicator(color = TraomError, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Removing...", color = TraomError, fontWeight = FontWeight.Bold)
            } else {
              Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove from Saved Profile", tint = TraomError, modifier = Modifier.size(17.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Saved in Profile • Remove", color = TraomError, fontWeight = FontWeight.Bold)
            }
          }
        } else {
          OutlinedButton(
            enabled = !isSavingItinerary,
            onClick = {
              isSavingItinerary = true
              saveStatusBanner = null
              onSaveItinerary(customizedPlaceSnapshot, activePhotoUrl) { ok, msg ->
                isSavingItinerary = false
                if (ok) isCustomEdited = false
                saveStatusBanner = ok to msg
              }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_place_photo_profile"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomGold),
          ) {
            if (isSavingItinerary) {
              CircularProgressIndicator(color = TraomGold, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = selectedDays?.let { "Saving ${it}D Plan..." } ?: "Saving Place...",
                color = TraomGold,
                fontWeight = FontWeight.Bold,
              )
            } else {
              Icon(Icons.Filled.BookmarkBorder, contentDescription = "Save Itinerary & Photo to Profile", tint = TraomGold, modifier = Modifier.size(17.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  when {
                    selectedDays != null && isSavedToProfile -> "Update Saved ${selectedDays}-Day Plan"
                    selectedDays != null -> "Save ${selectedDays}-Day Itinerary to Profile"
                    else -> "Save Place & Photo to Profile"
                  },
                color = TraomGold,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        saveStatusBanner?.let { (isSuccess, statusMsg) ->
          if (statusMsg.isNotBlank()) {
            Surface(
              color = if (isSuccess) TraomSuccess.copy(alpha = 0.14f) else TraomError.copy(alpha = 0.14f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, if (isSuccess) TraomSuccess.copy(alpha = 0.6f) else TraomError.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth().testTag("explore_itinerary_save_status"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Close,
                  contentDescription = null,
                  tint = if (isSuccess) TraomSuccess else TraomError,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = statusMsg,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = if (isSuccess) TraomSuccess else TraomError,
                )
              }
            }
          }
        }

        HorizontalDivider(color = TraomBorder)

        // Nearby Best Places to Visit (Minimum 5 Live Spots + Live Photo Updates)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Filled.NearMe, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Column {
              Text(
                text = "Nearby Visit Places (${liveNearbySpots.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TraomTextPrimary,
              )
              Text(
                text =
                  if (isNearbyLoading) "Updating live nearby spots & photos..."
                  else "Live photos • Tap any spot for gallery & Profile save",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
          }
          Surface(
            onClick = { if (!isNearbyLoading) nearbyRefreshTick++ },
            color = TraomGoldSoft,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.8.dp, TraomGold),
            modifier = Modifier.testTag("refresh_nearby_live_photos"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (isNearbyLoading) {
                CircularProgressIndicator(color = TraomGold, strokeWidth = 1.6.dp, modifier = Modifier.size(11.dp))
              } else {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh nearby live photos", tint = TraomGold, modifier = Modifier.size(12.dp))
              }
              Text(
                text = "Live",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = TraomGold,
              )
            }
          }
        }

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(liveNearbySpots, key = { "${place.id}_${it.name}" }) { spot ->
            val fullPinLabel = "${place.name} • ${spot.name}"
            val isPinned =
              spot.name in pinnedSpotsLocal ||
                featuredDestination.equals(fullPinLabel, ignoreCase = true) ||
                featuredDestination.equals(spot.name, ignoreCase = true)
            NearbyAttractionCard(
              spot = spot,
              parentRegion = place.region,
              fallbackCoverKey = place.coverKey,
              photoRefreshTick = nearbyRefreshTick,
              isPinned = isPinned,
              onOpenSpotGallery = { selectedNearbySpot = spot },
              onPinToProfile = { resolvedUrl ->
                pinnedSpotsLocal = pinnedSpotsLocal + spot.name
                onSaveToProfile(fullPinLabel, resolvedUrl)
              },
            )
          }
        }

        HorizontalDivider(color = TraomBorder)

        // Custom Duration (1–14 Days) + Pace + AI Itinerary Builder Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Surface(
              color = TraomGoldSoft,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
            ) {
              Icon(
                imageVector = Icons.Filled.Route,
                contentDescription = null,
                tint = TraomGold,
                modifier = Modifier.padding(7.dp).size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "Custom Trip Itinerary",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = "Set 1–14 days, generate AI plan, or edit any day",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
          }
          Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(
              color = if (isAiGeneratedPlan && selectedDays != null) TraomSuccess.copy(alpha = 0.16f) else TraomGoldSoft,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, if (isAiGeneratedPlan && selectedDays != null) TraomSuccess else TraomGold),
            ) {
              Text(
                text =
                  selectedDays?.let {
                    if (isAiGeneratedPlan) "AI • ${it}D" else "$it ${if (it == 1) "DAY" else "DAYS"}"
                  } ?: "PICK DAYS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isAiGeneratedPlan && selectedDays != null) TraomSuccess else TraomGold,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              )
            }
            if (selectedDays != null) {
              Text(
                text = "~₹$scaledBudgetInr/person",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
                modifier = Modifier.testTag("itinerary_estimated_budget_pill"),
              )
            }
          }
        }

        // Interactive Duration, Pace, Budget Tier & Origin Controls Card
        Surface(
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth().testTag("custom_itinerary_controls_card"),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Language Toggle (English / Hinglish)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Text(
                text = "Language / Bhasha",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextSecondary,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                ItineraryLanguage.entries.forEach { lang ->
                  val active = selectedLanguage == lang
                  Surface(
                    onClick = {
                      if (!isGeneratingAi) {
                        selectedLanguage = lang
                        val daysNow = selectedDays
                        if (daysNow != null) {
                          applyDurationAndPace(
                            newDays = daysNow,
                            newPace = selectedPace,
                            newBudgetTier = selectedBudgetTier,
                            newOriginCity = originCity,
                            newTransportMode = selectedTransportMode,
                            newLanguage = lang,
                          )
                        }
                      }
                    },
                    color = if (active) TraomGold else TraomSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) TraomGold else TraomBorder),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("itinerary_lang_${lang.name.lowercase()}"),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 9.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Translate,
                        contentDescription = null,
                        tint = if (active) TraomOnGold else TraomGold,
                        modifier = Modifier.size(14.dp),
                      )
                      Spacer(modifier = Modifier.width(5.dp))
                      Text(
                        text = lang.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (active) TraomOnGold else TraomTextPrimary,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }

            // Travel Mode Selector (Train / Bus / Car / Bike)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Text(
                text = if (selectedLanguage == ItineraryLanguage.HINGLISH) "Safar ka Mode (Train / Bus / Car / Bike)" else "Travel Mode (Train / Bus / Car / Bike)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextSecondary,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                ItineraryTransportMode.entries.forEach { mode ->
                  val active = selectedTransportMode == mode
                  val modeIcon =
                    when (mode) {
                      ItineraryTransportMode.TRAIN -> Icons.Filled.DirectionsTransit
                      ItineraryTransportMode.BUS -> Icons.Filled.DirectionsBus
                      ItineraryTransportMode.CAR -> Icons.Filled.DirectionsCar
                      ItineraryTransportMode.BIKE -> Icons.Filled.TwoWheeler
                    }
                  Surface(
                    onClick = {
                      if (!isGeneratingAi) {
                        selectedTransportMode = mode
                        val daysNow = selectedDays
                        if (daysNow != null) {
                          applyDurationAndPace(
                            newDays = daysNow,
                            newPace = selectedPace,
                            newBudgetTier = selectedBudgetTier,
                            newOriginCity = originCity,
                            newTransportMode = mode,
                            newLanguage = selectedLanguage,
                          )
                        }
                      }
                    },
                    color = if (active) TraomGoldSoft else TraomSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) TraomGold else TraomBorder),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("itinerary_transport_${mode.name.lowercase()}"),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 9.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.Center,
                    ) {
                      Icon(
                        imageVector = modeIcon,
                        contentDescription = null,
                        tint = if (active) TraomGold else TraomTextSecondary,
                        modifier = Modifier.size(14.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = mode.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (active) TraomGold else TraomTextPrimary,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (selectedLanguage == ItineraryLanguage.HINGLISH) "Trip Duration (Kitne Din)" else "Trip Duration",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = TraomTextPrimary,
                )
                Text(
                  text =
                    if (selectedDays == null) {
                      if (selectedLanguage == ItineraryLanguage.HINGLISH) "1–14 din choose karein 6-step plan ke liye" else "Select 1–14 days for your 6-step journey"
                    } else {
                      if (selectedLanguage == ItineraryLanguage.HINGLISH) "Hotel • Near Food • Waterfall • Adventure included" else "Hotel • Food • New Places • Waterfall • Adventure"
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomTextSecondary,
                )
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                val canDecrease = (selectedDays ?: 0) > MIN_CUSTOM_ITINERARY_DAYS && !isGeneratingAi
                val canIncrease = (selectedDays ?: 0) < MAX_CUSTOM_ITINERARY_DAYS && !isGeneratingAi
                Surface(
                  onClick = {
                    val cur = selectedDays ?: return@Surface
                    if (cur > MIN_CUSTOM_ITINERARY_DAYS) {
                      applyDurationAndPace(cur - 1, selectedPace)
                    }
                  },
                  enabled = canDecrease,
                  color = TraomSurface,
                  shape = CircleShape,
                  border = BorderStroke(1.dp, TraomBorder),
                  modifier = Modifier.minimumInteractiveComponentSize().size(38.dp).testTag("itinerary_days_minus"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.Remove,
                      contentDescription = "Decrease trip days",
                      tint = if (canDecrease) TraomGold else TraomTextSecondary.copy(alpha = 0.4f),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Text(
                  text = selectedDays?.let { "$it ${if (it == 1) "Day" else "Days"}" } ?: "Select",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                  color = if (selectedDays != null) TraomTextPrimary else TraomGold,
                  modifier = Modifier.padding(horizontal = 4.dp).testTag("itinerary_days_label"),
                )
                Surface(
                  onClick = {
                    val next = (selectedDays ?: 0) + 1
                    if (next <= MAX_CUSTOM_ITINERARY_DAYS) {
                      applyDurationAndPace(next, selectedPace)
                    }
                  },
                  enabled = canIncrease,
                  color = TraomSurface,
                  shape = CircleShape,
                  border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
                  modifier = Modifier.minimumInteractiveComponentSize().size(38.dp).testTag("itinerary_days_plus"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.Add,
                      contentDescription = "Increase trip days",
                      tint = if (canIncrease) TraomGold else TraomTextSecondary.copy(alpha = 0.4f),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }

            // Quick Day Presets (1D, 2D, 3D, 5D, 7D, 10D, 14D)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(listOf(1, 2, 3, 5, 7, 10, 14)) { preset ->
                val isSelected = selectedDays == preset
                Surface(
                  onClick = { if (!isGeneratingAi) applyDurationAndPace(preset, selectedPace) },
                  color = if (isSelected) TraomGold else TraomSurface,
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(1.dp, if (isSelected) TraomGold else TraomBorder),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("itinerary_preset_${preset}d"),
                ) {
                  Text(
                    text = "${preset}D",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isSelected) TraomOnGold else TraomTextPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  )
                }
              }
            }

            // Trip Style / Pace Selector
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Text(
                text = "Trip Style",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextSecondary,
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ItineraryPace.entries) { paceOption ->
                  val active = selectedPace == paceOption
                  Surface(
                    onClick = {
                      if (!isGeneratingAi) {
                        val daysNow = selectedDays ?: 3
                        applyDurationAndPace(
                          newDays = daysNow,
                          newPace = paceOption,
                          newBudgetTier = selectedBudgetTier,
                          newOriginCity = originCity,
                          newTransportMode = selectedTransportMode,
                          newLanguage = selectedLanguage,
                        )
                      }
                    },
                    color = if (active) TraomGoldSoft else TraomSurface,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, if (active) TraomGold else TraomBorder),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("itinerary_pace_${paceOption.name.lowercase()}"),
                  ) {
                    Text(
                      text = paceOption.shortLabel,
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                      ),
                      color = if (active) TraomGold else TraomTextPrimary,
                      modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    )
                  }
                }
              }
            }

            // Budget Tier Selector
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Text(
                text = "Budget Tier",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextSecondary,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                ItineraryBudgetTier.entries.forEach { tier ->
                  val active = selectedBudgetTier == tier
                  Surface(
                    onClick = {
                      if (!isGeneratingAi) {
                        selectedBudgetTier = tier
                        val daysNow = selectedDays
                        if (daysNow != null) {
                          applyDurationAndPace(
                            newDays = daysNow,
                            newPace = selectedPace,
                            newBudgetTier = tier,
                            newOriginCity = originCity,
                            newTransportMode = selectedTransportMode,
                            newLanguage = selectedLanguage,
                          )
                        }
                      }
                    },
                    color = if (active) TraomGoldSoft else TraomSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) TraomGold else TraomBorder),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("itinerary_budget_${tier.name.lowercase()}"),
                  ) {
                    Box(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 9.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = tier.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (active) TraomGold else TraomTextPrimary,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }

            // Optional Starting City for Day 1 Arrival & Return Planning
            TraomTextField(
              value = originCity,
              onValueChange = { updated ->
                val clipped = updated.take(45)
                originCity = clipped
                val daysNow = selectedDays
                if (daysNow != null && !isAiGeneratedPlan && !hasManualDayEdits && !isGeneratingAi) {
                  activeSteps =
                    buildSmartDayItinerary(
                      place = place,
                      days = daysNow,
                      pace = selectedPace,
                      nearbySpotsOverride = liveNearbySpots,
                      originCity = clipped,
                      budgetTier = selectedBudgetTier,
                      transportMode = selectedTransportMode,
                      language = selectedLanguage,
                    )
                }
              },
              label = if (selectedLanguage == ItineraryLanguage.HINGLISH) "Kahan se Jaoge (Optional)" else "From City (Optional)",
              placeholder = "e.g. Delhi, Mumbai, Bengaluru...",
              leadingIcon = Icons.Filled.FlightTakeoff,
              testTag = "itinerary_origin_city_input",
            )

            val activeDayCount = selectedDays
            if (activeDayCount != null) {

              // AI Custom Itinerary Button (Firebase AI Logic)
              Button(
                enabled = !isGeneratingAi,
                onClick = {
                  isGeneratingAi = true
                  aiStatusNotice = null
                  coroutineScope.launch {
                    val res =
                      AiItineraryGenerator.generateAiItinerary(
                        place = place,
                        days = activeDayCount,
                        pace = selectedPace,
                        forceRefresh = isAiGeneratedPlan,
                        nearbySpotsOverride = liveNearbySpots,
                        originCity = originCity,
                        budgetTier = selectedBudgetTier,
                        transportMode = selectedTransportMode,
                        language = selectedLanguage,
                      )
                    isGeneratingAi = false
                    res.onSuccess { generated ->
                      activeSteps = generated
                      isAiGeneratedPlan = true
                      isCustomEdited = true
                      hasManualDayEdits = false
                      aiStatusNotice =
                        if (selectedLanguage == ItineraryLanguage.HINGLISH) {
                          "AI ne ${activeDayCount}-din ka ${selectedTransportMode.shortLabel} + Hotel + Waterfall + Adventure Hinglish plan bana diya!"
                        } else {
                          "AI built a ${activeDayCount}-day ${selectedTransportMode.shortLabel} (${selectedPace.shortLabel}) plan for ${place.name}."
                        }
                    }.onFailure {
                      activeSteps =
                        buildSmartDayItinerary(
                          place = place,
                          days = activeDayCount,
                          pace = selectedPace,
                          nearbySpotsOverride = liveNearbySpots,
                          originCity = originCity,
                          budgetTier = selectedBudgetTier,
                          transportMode = selectedTransportMode,
                          language = selectedLanguage,
                        )
                      isAiGeneratedPlan = false
                      aiStatusNotice =
                        if (selectedLanguage == ItineraryLanguage.HINGLISH) {
                          "AI abhi busy hai — ${activeDayCount}-din ka smart 6-step plan niche ready hai."
                        } else {
                          "AI is temporarily busy — smart ${activeDayCount}-day 6-step plan using live nearby spots is ready below."
                        }
                    }
                  }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TraomGoldSoft, contentColor = TraomGold),
                border = BorderStroke(1.dp, TraomGold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("generate_ai_itinerary_button"),
              ) {
                if (isGeneratingAi) {
                  CircularProgressIndicator(color = TraomGold, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text =
                      if (selectedLanguage == ItineraryLanguage.HINGLISH) "AI $activeDayCount-Din Plan Ban Raha Hai..."
                      else "Building AI $activeDayCount-Day Plan...",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                } else {
                  Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text =
                      if (selectedLanguage == ItineraryLanguage.HINGLISH) {
                        if (isAiGeneratedPlan) "Naya AI Plan Banayein (${selectedLanguage.shortLabel})"
                        else "AI $activeDayCount-Din Plan Banayein (${selectedTransportMode.shortLabel})"
                      } else {
                        if (isAiGeneratedPlan) "Regenerate AI $activeDayCount-Day Plan"
                        else "Generate AI $activeDayCount-Day (${selectedTransportMode.shortLabel}) Plan"
                      },
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              if (!aiStatusNotice.isNullOrBlank()) {
                Text(
                  text = aiStatusNotice.orEmpty(),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isAiGeneratedPlan) TraomSuccess else TraomTextSecondary,
                )
              }
            } else {
              Surface(
                color = TraomSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TraomBorder),
                modifier = Modifier.fillMaxWidth().testTag("itinerary_select_days_prompt"),
              ) {
                Row(
                  modifier = Modifier.padding(11.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                  Icon(Icons.Filled.Route, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
                  Text(
                    text =
                      if (selectedLanguage == ItineraryLanguage.HINGLISH) {
                        "Upar 1–14 din choose karein: Train/Bus/Car/Bike, Hotel, Best Food, Naye Places, Waterfall & Adventure plan turant ban jayega."
                      } else {
                        "Choose days (1–14D) above to unlock your 6-step ${selectedTransportMode.shortLabel} → Hotel → Food → New Places → Waterfall → Adventure plan."
                      },
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = TraomTextSecondary,
                  )
                }
              }
            }
          }
        }

        if (selectedDays != null && activeSteps.isNotEmpty()) {
          Column(modifier = Modifier.fillMaxWidth()) {
            activeSteps.forEachIndexed { idx, rawStep ->
              val isLast = idx == activeSteps.lastIndex
              val colonIdx = rawStep.indexOf(':')
              val rawHeading =
                if (colonIdx > 0) rawStep.substring(0, colonIdx).trim() else "Day ${idx + 1}"
              val cleanTitle =
                rawHeading
                  .replace(Regex("^Day\\s*\\d+\\s*[•\\-:]*\\s*", RegexOption.IGNORE_CASE), "")
                  .trim()
                  .ifBlank { "Explore ${place.name}" }
              val stepBody =
                if (colonIdx > 0 && colonIdx + 1 < rawStep.length) {
                  rawStep.substring(colonIdx + 1).trim()
                } else {
                  rawStep
                }
              val dayIcon =
                when {
                  idx == 0 -> Icons.Filled.WbTwilight
                  idx == activeSteps.lastIndex && activeSteps.size > 1 -> Icons.Filled.FlightTakeoff
                  idx % 2 == 1 -> Icons.Filled.Landscape
                  else -> Icons.Filled.Explore
                }

              Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                verticalAlignment = Alignment.Top,
              ) {
                // Left Vertical Timeline Rail
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.fillMaxHeight().width(34.dp),
                ) {
                  Surface(
                    color = if (idx == 0) TraomGold else TraomGoldSoft,
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, TraomGold),
                    modifier = Modifier.size(30.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = "D${idx + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (idx == 0) TraomOnGold else TraomGold,
                      )
                    }
                  }
                  if (!isLast) {
                    Box(
                      modifier =
                        Modifier.width(2.dp)
                          .weight(1f)
                          .padding(vertical = 3.dp)
                          .background(
                            Brush.verticalGradient(
                              colors = listOf(TraomGold.copy(alpha = 0.7f), TraomBorder)
                            ),
                            shape = RoundedCornerShape(999.dp),
                          )
                    )
                  }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Right Attractive Itinerary Card with Edit Button
                Surface(
                  color = TraomSurfaceElevated,
                  shape = RoundedCornerShape(14.dp),
                  border =
                    BorderStroke(
                      width = 1.dp,
                      color = if (idx == 0) TraomGold.copy(alpha = 0.5f) else TraomBorder,
                    ),
                  modifier =
                    Modifier.weight(1f)
                      .padding(bottom = if (isLast) 2.dp else 10.dp),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                      ) {
                        Icon(
                          imageVector = dayIcon,
                          contentDescription = null,
                          tint = TraomGold.copy(alpha = 0.85f),
                          modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = cleanTitle,
                          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                          color = TraomGold,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      Surface(
                        onClick = { editingDayIndex = idx },
                        color = TraomSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.8.dp, TraomBorder),
                        modifier = Modifier.testTag("edit_itinerary_day_${idx + 1}"),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Edit,
                          contentDescription = "Edit Day ${idx + 1}",
                          tint = TraomTextSecondary,
                          modifier = Modifier.padding(6.dp).size(14.dp),
                        )
                      }
                    }
                    val stageParts =
                      remember(stepBody) {
                        stepBody
                          .split("|")
                          .map { it.trim() }
                          .filter { it.isNotBlank() }
                      }
                    if (stageParts.size >= 2) {
                      Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        stageParts.forEach { part ->
                          val stageColon = part.indexOf(':')
                          val stageTag =
                            if (stageColon > 0) part.substring(0, stageColon).trim() else ""
                          val stageDesc =
                            if (stageColon > 0 && stageColon + 1 < part.length) {
                              part.substring(stageColon + 1).trim()
                            } else {
                              part
                            }
                          val lowerTag = stageTag.lowercase()
                          val stageIcon =
                            when {
                              lowerTag.contains("bus") -> Icons.Filled.DirectionsBus
                              lowerTag.contains("car") || lowerTag.contains("cab") -> Icons.Filled.DirectionsCar
                              lowerTag.contains("bike") || lowerTag.contains("ride") -> Icons.Filled.TwoWheeler
                              lowerTag.contains("train") || lowerTag.startsWith("1.") -> Icons.Filled.DirectionsTransit
                              lowerTag.contains("hotel") || lowerTag.contains("check") || lowerTag.startsWith("2.") ->
                                Icons.Filled.Hotel
                              lowerTag.contains("food") || lowerTag.contains("near") || lowerTag.startsWith("3.") ->
                                Icons.Filled.Restaurant
                              lowerTag.contains("new") || lowerTag.startsWith("4.") -> Icons.Filled.Explore
                              lowerTag.contains("waterfall") || lowerTag.contains("fall") || lowerTag.contains("jharna") || lowerTag.startsWith("5.") ->
                                Icons.Filled.WaterDrop
                              lowerTag.contains("adventure") || lowerTag.startsWith("6.") -> Icons.Filled.Terrain
                              else -> Icons.Filled.Route
                            }
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                          ) {
                            Icon(
                              imageVector = stageIcon,
                              contentDescription = null,
                              tint = TraomGold,
                              modifier = Modifier.padding(top = 2.dp).size(13.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                              if (stageTag.isNotBlank()) {
                                Text(
                                  text = stageTag,
                                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                  color = TraomGold,
                                )
                              }
                              Text(
                                text = stageDesc,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                color = TraomTextPrimary,
                              )
                            }
                          }
                        }
                      }
                    } else {
                      Text(
                        text = stepBody,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = TraomTextPrimary,
                      )
                    }
                  }
                }
              }
            }
          }

          if (activeSteps.size < MAX_CUSTOM_ITINERARY_DAYS) {
            OutlinedButton(
              onClick = {
                val nextDay = activeSteps.size + 1
                val expanded =
                  activeSteps +
                    formatDayItineraryStep(
                      dayNumber = nextDay,
                      rawTitle = "Custom Day $nextDay in ${place.name.substringBefore("&").trim()}",
                      rawBody = "Add your own spots, darshan timing, cafe stop, or day trip here.",
                    )
                activeSteps = expanded
                selectedDays = expanded.size
                isCustomEdited = true
                hasManualDayEdits = true
                editingDayIndex = expanded.lastIndex
              },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, TraomBorder),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag("add_custom_itinerary_day_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, tint = TraomGold, modifier = Modifier.size(17.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Add Custom Day (${activeSteps.size + 1})",
                color = TraomGold,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          // 1-Tap Share Text OR Generate & Share Illustrated Photo PDF right inside Explore
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { shareCustomItinerary(context, place, selectedDays, activeSteps) },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, TraomBorder),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
              modifier = Modifier.weight(0.88f).heightIn(min = 48.dp).testTag("share_itinerary_button"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, tint = TraomGold, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = if (selectedLanguage == ItineraryLanguage.HINGLISH) "Text Share" else "Share Text",
                color = TraomTextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Button(
              onClick = {
                if (isGeneratingPdf) return@Button
                val daysForPdf = (selectedDays ?: activeSteps.size).coerceAtLeast(1)
                val existing = generatedPdfFile?.takeIf { it.exists() && it.length() > 0L }
                if (existing != null) {
                  val shared = shareItineraryPdfFile(context, existing, place.name, daysForPdf, selectedLanguage)
                  pdfStatusNotice =
                    if (shared) "${daysForPdf}D Photo PDF ready to share!"
                    else "Photo PDF ready — tap Open PDF to view."
                  return@Button
                }
                isGeneratingPdf = true
                pdfStatusNotice = null
                val preferredUrls =
                  (listOf(activePhotoUrl) + galleryUrls + listOf(fallbackThumbUrl))
                    .filter { it.isNotBlank() }
                    .distinct()
                val weatherSummary =
                  liveWeather?.let { "${it.tempC}°C • ${it.condition}" }.orEmpty()
                coroutineScope.launch {
                  val createdFile =
                    generateExplorePhotoItineraryPdf(
                      context = context,
                      place = place,
                      days = daysForPdf,
                      steps = activeSteps,
                      transportMode = selectedTransportMode,
                      language = selectedLanguage,
                      pace = selectedPace,
                      budgetTier = selectedBudgetTier,
                      estimatedBudgetInr = scaledBudgetInr,
                      originCity = originCity,
                      weatherSummary = weatherSummary,
                      nearbySpots = liveNearbySpots,
                      preferredPhotoUrls = preferredUrls,
                    )
                  isGeneratingPdf = false
                  if (createdFile != null) {
                    generatedPdfFile = createdFile
                    val shared =
                      shareItineraryPdfFile(
                        context = context,
                        pdfFile = createdFile,
                        placeName = place.name,
                        days = daysForPdf,
                        language = selectedLanguage,
                      )
                    pdfStatusNotice =
                      if (shared) {
                        if (selectedLanguage == ItineraryLanguage.HINGLISH) {
                          "${daysForPdf}D Photo PDF ban gaya — ab aap direct share kar sakte hain!"
                        } else {
                          "${daysForPdf}D Photo PDF created & ready to share!"
                        }
                      } else {
                        "${daysForPdf}D Photo PDF saved — tap Open PDF or Share PDF."
                      }
                  } else {
                    pdfStatusNotice = "Could not create Photo PDF. Please try again."
                  }
                }
              },
              enabled = !isGeneratingPdf && activeSteps.isNotEmpty(),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
              modifier = Modifier.weight(1.22f).heightIn(min = 48.dp).testTag("generate_itinerary_pdf_button"),
            ) {
              if (isGeneratingPdf) {
                CircularProgressIndicator(
                  color = TraomOnGold,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (selectedLanguage == ItineraryLanguage.HINGLISH) "PDF Ban Raha..." else "Creating PDF...",
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              } else {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text =
                    if (selectedLanguage == ItineraryLanguage.HINGLISH) {
                      "Photo PDF Share (${activeSteps.size}D)"
                    } else {
                      "Share Photo PDF (${activeSteps.size}D)"
                    },
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          if (generatedPdfFile != null || !pdfStatusNotice.isNullOrBlank()) {
            val activePdf = generatedPdfFile
            val isErrorNotice = activePdf == null && !pdfStatusNotice.isNullOrBlank()
            Surface(
              color =
                if (isErrorNotice) TraomError.copy(alpha = 0.14f)
                else TraomSuccess.copy(alpha = 0.12f),
              shape = RoundedCornerShape(12.dp),
              border =
                BorderStroke(
                  1.dp,
                  if (isErrorNotice) TraomError.copy(alpha = 0.6f)
                  else TraomSuccess.copy(alpha = 0.55f),
                ),
              modifier = Modifier.fillMaxWidth().testTag("itinerary_pdf_ready_banner"),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.PictureAsPdf,
                    contentDescription = null,
                    tint = if (isErrorNotice) TraomError else TraomSuccess,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = pdfStatusNotice ?: "${activeSteps.size}D Photo Itinerary PDF ready",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isErrorNotice) TraomError else TraomSuccess,
                    modifier = Modifier.weight(1f),
                  )
                }
                if (activePdf != null) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    OutlinedButton(
                      onClick = {
                        val opened = openItineraryPdfFile(context, activePdf)
                        if (!opened) {
                          pdfStatusNotice = "No PDF viewer app found — tap Share PDF to open or send."
                        }
                      },
                      shape = RoundedCornerShape(10.dp),
                      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.8f)),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                      modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_itinerary_pdf_button"),
                    ) {
                      Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = TraomGold, modifier = Modifier.size(15.dp))
                      Spacer(modifier = Modifier.width(5.dp))
                      Text("Open PDF", color = TraomGold, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Button(
                      onClick = {
                        shareItineraryPdfFile(
                          context = context,
                          pdfFile = activePdf,
                          placeName = place.name,
                          days = (selectedDays ?: activeSteps.size).coerceAtLeast(1),
                          language = selectedLanguage,
                        )
                      },
                      shape = RoundedCornerShape(10.dp),
                      colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                      modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reshare_itinerary_pdf_button"),
                    ) {
                      Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                      Spacer(modifier = Modifier.width(5.dp))
                      Text("Share PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                  }
                }
              }
            }
          }

          // 1-Tap Pin Itinerary Directly to Active Group Trip
          if (activeTrips.isNotEmpty() && activeSteps.isNotEmpty()) {
            Button(
              onClick = {
                if (activeTrips.size == 1) {
                  val target = activeTrips.first()
                  onPinItineraryToTrip(target.id, target.name, activeSteps)
                  pinnedTripBanner = target.id to "Pinned ${activeSteps.size}-day plan to ${target.name}!"
                } else {
                  showPinTripPickerDialog = true
                }
              },
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = TraomGoldSoft, contentColor = TraomGold),
              border = BorderStroke(1.dp, TraomGold),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pin_itinerary_to_trip_button"),
            ) {
              Icon(Icons.Filled.Route, contentDescription = null, tint = TraomGold, modifier = Modifier.size(17.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (activeTrips.size == 1) "Pin Plan to ${activeTrips.first().name}"
                  else "Pin Plan to an Active Trip (${activeTrips.size})",
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          pinnedTripBanner?.let { (pinnedTripId, bannerMsg) ->
            Surface(
              color = TraomSuccess.copy(alpha = 0.14f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomSuccess.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = TraomSuccess, modifier = Modifier.size(15.dp))
                Text(
                  text = bannerMsg,
                  style = MaterialTheme.typography.labelMedium,
                  color = TraomSuccess,
                  modifier = Modifier.weight(1f),
                )
                TextButton(
                  onClick = { onOpenTripChat(pinnedTripId) },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("open_pinned_trip_chat_button"),
                ) {
                  Text(
                    text = "Open Chat →",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                  )
                }
              }
            }
          }
        }

        // Quick Start Group with chosen X days + attached itinerary
        OutlinedButton(
          onClick = {
            onCreateGroupWithDays(
              selectedDays ?: 1,
              scaledBudgetInr,
              if (selectedDays != null) activeSteps else emptyList(),
            )
          },
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.75f)),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dialog_create_group_${place.id}"),
        ) {
          Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = TraomGold, modifier = Modifier.size(17.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = selectedDays?.let { "Start $it-Day Trip Group" } ?: "Start Trip Group",
            color = TraomGold,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onPlanTrip,
        modifier = Modifier.testTag("dialog_plan_trip_${place.id}"),
        colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
      ) {
        Text("Estimate →", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Close", color = TraomTextSecondary)
      }
    },
  )

  editingDayIndex?.let { editIdx ->
    if (editIdx in activeSteps.indices) {
      val currentRaw = activeSteps[editIdx]
      val colonIdx = currentRaw.indexOf(':')
      val initialHeading =
        (if (colonIdx > 0) currentRaw.substring(0, colonIdx) else "")
          .replace(Regex("^Day\\s*\\d+\\s*[•\\-:]*\\s*", RegexOption.IGNORE_CASE), "")
          .trim()
          .ifBlank { "Day ${editIdx + 1} Plan" }
      val initialBody =
        if (colonIdx > 0 && colonIdx + 1 < currentRaw.length) {
          currentRaw.substring(colonIdx + 1).trim()
        } else {
          currentRaw
        }
      var titleInput by remember(editIdx, currentRaw) { mutableStateOf(initialHeading) }
      var bodyInput by remember(editIdx, currentRaw) { mutableStateOf(initialBody) }

      AlertDialog(
        onDismissRequest = { editingDayIndex = null },
        properties = TraomDialogProperties,
        containerColor = TraomSurface,
        title = {
          Text(
            text = "Edit Day ${editIdx + 1}",
            color = TraomGold,
            fontWeight = FontWeight.Bold,
          )
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TraomTextField(
              value = titleInput,
              onValueChange = { titleInput = it.take(48) },
              label = "Day Heading",
              placeholder = "e.g. Train Arrival, Waterfall & Adventure",
              testTag = "edit_day_heading_input",
            )
            TraomTextField(
              value = bodyInput,
              onValueChange = { bodyInput = it.take(216) },
              label = "Day Plan & Stages (use | between steps)",
              placeholder = "1. Train: ... | 2. Hotel Check-in: ... | 3. Near Visit & Food: ... | 5. Waterfall: ... | 6. Adventure: ...",
              singleLine = false,
              maxLines = 4,
              testTag = "edit_day_body_input",
            )
            if (activeSteps.size > 1) {
              OutlinedButton(
                onClick = {
                  val remaining = activeSteps.toMutableList().apply { removeAt(editIdx) }
                  val renumbered = renumberItinerarySteps(remaining, place.name)
                  activeSteps = renumbered
                  selectedDays = renumbered.size
                  isCustomEdited = true
                  hasManualDayEdits = true
                  editingDayIndex = null
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TraomError.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag("delete_itinerary_day_button"),
              ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = TraomError, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Remove Day ${editIdx + 1}", color = TraomError, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              val updated =
                activeSteps.toMutableList().apply {
                  set(editIdx, formatDayItineraryStep(editIdx + 1, titleInput, bodyInput))
                }
              activeSteps = updated
              isCustomEdited = true
              hasManualDayEdits = true
              editingDayIndex = null
            },
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
            modifier = Modifier.testTag("save_edited_day_button"),
          ) {
            Text("Save Day", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { editingDayIndex = null }) {
            Text("Cancel", color = TraomTextSecondary)
          }
        },
      )
    }
  }

  selectedNearbySpot?.let { activeSpot ->
    val fullPinLabel = "${place.name} • ${activeSpot.name}"
    val spotPinned =
      activeSpot.name in pinnedSpotsLocal ||
        featuredDestination.equals(fullPinLabel, ignoreCase = true) ||
        featuredDestination.equals(activeSpot.name, ignoreCase = true)
    NearbySpotGalleryDialog(
      parentPlace = place,
      spot = activeSpot,
      initialRefreshTick = nearbyRefreshTick,
      isPinnedToProfile = spotPinned,
      onPinToProfile = { resolvedUrl ->
        pinnedSpotsLocal = pinnedSpotsLocal + activeSpot.name
        onSaveToProfile(fullPinLabel, resolvedUrl)
      },
      onDismiss = { selectedNearbySpot = null },
    )
  }

  if (showPinTripPickerDialog && activeTrips.isNotEmpty() && activeSteps.isNotEmpty()) {
    AlertDialog(
      onDismissRequest = { showPinTripPickerDialog = false },
      properties = TraomDialogProperties,
      containerColor = TraomSurface,
      title = {
        Text(
          text = "Pin Itinerary to Trip",
          color = TraomTextPrimary,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Choose an active group trip to share this ${activeSteps.size}-day plan with your crew:",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
          activeTrips.forEach { trip ->
            Surface(
              onClick = {
                onPinItineraryToTrip(trip.id, trip.name, activeSteps)
                pinnedTripBanner = trip.id to "Pinned ${activeSteps.size}-day plan to ${trip.name}!"
                showPinTripPickerDialog = false
              },
              color = TraomSurfaceElevated,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, TraomBorder),
              modifier = Modifier.fillMaxWidth().testTag("pin_itinerary_trip_option_${trip.id}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = trip.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${trip.destination} • ${trip.memberUids.size} crew",
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(Icons.Filled.Route, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showPinTripPickerDialog = false }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }
}

@Composable
private fun NearbyAttractionCard(
  spot: NearbyAttraction,
  parentRegion: String,
  fallbackCoverKey: String,
  photoRefreshTick: Int = 0,
  isPinned: Boolean = false,
  onOpenSpotGallery: () -> Unit,
  onPinToProfile: (photoUrl: String) -> Unit,
) {
  var spotPhotoUrl by remember(spot.wikiTitle) { mutableStateOf<String?>(null) }
  var isPhotoLoaded by remember(spot.wikiTitle) { mutableStateOf(false) }
  var isRefreshingSpot by remember(spot.wikiTitle) { mutableStateOf(false) }

  LaunchedEffect(spot.wikiTitle, spot.name, photoRefreshTick) {
    if (photoRefreshTick > 0) isRefreshingSpot = true
    spotPhotoUrl =
      DestinationPhotoCache.fetchLiveThumbnailUrl(
        wikiTitle = spot.wikiTitle,
        fallbackQuery = "${spot.name} $parentRegion",
        refreshVersion = photoRefreshTick,
      )
    isRefreshingSpot = false
  }

  Surface(
    onClick = onOpenSpotGallery,
    color = TraomSurfaceElevated,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, if (isPinned) TraomGold else TraomBorder),
    modifier = Modifier.width(204.dp).testTag("nearby_spot_card_${spot.name.lowercase().replace(" ", "_")}"),
  ) {
    Column {
      Box(modifier = Modifier.fillMaxWidth().height(122.dp)) {
        TraomOriginalRemotePhoto(
          photoUrl = spotPhotoUrl,
          fallbackCoverKey = fallbackCoverKey,
          contentDescription = spot.name,
          showLoadingSpinner = !isPhotoLoaded || isRefreshingSpot,
          onPhotoLoaded = { isPhotoLoaded = it },
          modifier = Modifier.fillMaxSize(),
        )
        Surface(
          color = TraomGoldSoft,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(0.8.dp, TraomGold),
          modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        ) {
          Text(
            text = spot.tag,
            style = MaterialTheme.typography.labelSmall,
            color = TraomGold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }
        Surface(
          color = TraomSurface.copy(alpha = 0.85f),
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(0.6.dp, if (isPhotoLoaded) TraomSuccess.copy(alpha = 0.7f) else TraomGold.copy(alpha = 0.6f)),
          modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Filled.PhotoLibrary,
              contentDescription = "Open photos",
              tint = if (isPhotoLoaded) TraomSuccess else TraomGold,
              modifier = Modifier.size(11.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = if (isPhotoLoaded) "Live" else "Photos",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
              color = if (isPhotoLoaded) TraomSuccess else TraomTextPrimary,
            )
          }
        }
        Surface(
          color = TraomSurface.copy(alpha = 0.88f),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TraomGold, modifier = Modifier.size(11.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = spot.distance,
              style = MaterialTheme.typography.labelSmall,
              color = TraomTextPrimary,
            )
          }
        }
      }
      Column(modifier = Modifier.padding(10.dp)) {
        Text(
          text = spot.name,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = spot.description,
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (isPhotoLoaded && !spotPhotoUrl.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            onClick = { onPinToProfile(spotPhotoUrl.orEmpty()) },
            color = if (isPinned) TraomGold.copy(alpha = 0.24f) else TraomGoldSoft,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(0.8.dp, TraomGold),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(vertical = 5.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (isPinned) Icons.Filled.CheckCircle else Icons.Filled.AccountCircle,
                contentDescription = null,
                tint = TraomGold,
                modifier = Modifier.size(13.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (isPinned) "Saved on Profile ✓" else "Show on Profile",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NearbySpotGalleryDialog(
  parentPlace: ExploreDestination,
  spot: NearbyAttraction,
  initialRefreshTick: Int = 0,
  isPinnedToProfile: Boolean,
  onPinToProfile: (photoUrl: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var galleryUrls by remember(spot.wikiTitle) { mutableStateOf<List<String>>(emptyList()) }
  var selectedIdx by remember(spot.wikiTitle) { mutableIntStateOf(0) }
  var isLoading by remember(spot.wikiTitle) { mutableStateOf(true) }
  var spotRefreshTick by remember(spot.wikiTitle) { mutableIntStateOf(initialRefreshTick) }

  LaunchedEffect(spot.wikiTitle, parentPlace.wikiTitle, spotRefreshTick) {
    isLoading = true
    galleryUrls =
      DestinationPhotoCache.fetchGalleryUrls(
        wikiTitle = spot.wikiTitle,
        extraWikiTitles = listOf(parentPlace.wikiTitle),
        forceRefresh = spotRefreshTick > initialRefreshTick,
        fallbackQuery = "${spot.name} ${parentPlace.region}",
      )
    selectedIdx = 0
    isLoading = false
  }

  val activePhotoUrl = galleryUrls.getOrNull(selectedIdx).orEmpty()

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
    modifier = Modifier.widthIn(max = 500.dp).fillMaxWidth(0.94f),
    containerColor = TraomSurface,
    title = {
      Column {
        Text(spot.name, color = TraomTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
          text = "Near ${parentPlace.name} • ${spot.distance} • ${spot.tag}",
          style = MaterialTheme.typography.bodySmall,
          color = TraomGold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(216.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(TraomSurfaceElevated),
        ) {
          TraomOriginalRemotePhoto(
            photoUrl = activePhotoUrl.ifBlank { null },
            fallbackCoverKey = parentPlace.coverKey,
            contentDescription = spot.name,
            showLoadingSpinner = isLoading || activePhotoUrl.isNotBlank(),
            modifier = Modifier.fillMaxSize(),
          )
          Surface(
            color = TraomSurface.copy(alpha = 0.85f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.8.dp, TraomGold),
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = TraomGold, modifier = Modifier.size(12.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text =
                  if (isLoading && galleryUrls.isEmpty()) "Loading Live..."
                  else if (galleryUrls.isEmpty()) "Live Preview"
                  else "Live ${selectedIdx + 1}/${galleryUrls.size}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
            }
          }
          Surface(
            onClick = { if (!isLoading) spotRefreshTick++ },
            color = TraomSurface.copy(alpha = 0.86f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.8.dp, TraomGold.copy(alpha = 0.8f)),
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).testTag("refresh_nearby_spot_gallery_photos"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (isLoading) {
                CircularProgressIndicator(color = TraomGold, strokeWidth = 1.6.dp, modifier = Modifier.size(11.dp))
              } else {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh live nearby photos", tint = TraomGold, modifier = Modifier.size(12.dp))
              }
              Text(
                text = if (isLoading) "Updating" else "Live Update",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = TraomGold,
              )
            }
          }
          if (galleryUrls.size > 1) {
            IconButton(
              onClick = {
                selectedIdx = if (selectedIdx <= 0) galleryUrls.lastIndex else selectedIdx - 1
              },
              modifier =
                Modifier.align(Alignment.CenterStart)
                  .padding(6.dp)
                  .clip(CircleShape)
                  .background(TraomSurface.copy(alpha = 0.72f)),
            ) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous spot photo", tint = TraomTextPrimary)
            }
            IconButton(
              onClick = {
                selectedIdx = if (selectedIdx >= galleryUrls.lastIndex) 0 else selectedIdx + 1
              },
              modifier =
                Modifier.align(Alignment.CenterEnd)
                  .padding(6.dp)
                  .clip(CircleShape)
                  .background(TraomSurface.copy(alpha = 0.72f)),
            ) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next spot photo", tint = TraomTextPrimary)
            }
          }
        }

        if (galleryUrls.size > 1) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(galleryUrls.size) { index ->
              val url = galleryUrls[index]
              val selected = selectedIdx == index
              Surface(
                onClick = { selectedIdx = index },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) TraomGold else TraomBorder),
                modifier = Modifier.size(width = 76.dp, height = 54.dp),
              ) {
                TraomOriginalRemotePhoto(
                  photoUrl = url,
                  fallbackCoverKey = parentPlace.coverKey,
                  contentDescription = "${spot.name} thumbnail ${index + 1}",
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
          }
        }

        Surface(
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, TraomBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = spot.description,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            color = TraomTextPrimary,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onPinToProfile(activePhotoUrl) },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = if (isPinnedToProfile) TraomGoldSoft else TraomGold,
            contentColor = if (isPinnedToProfile) TraomGold else TraomOnGold,
          ),
      ) {
        Icon(
          imageVector = if (isPinnedToProfile) Icons.Filled.CheckCircle else Icons.Filled.AccountCircle,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (isPinnedToProfile) "Saved on Profile ✓" else "Show on Profile",
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Back", color = TraomTextSecondary)
      }
    },
  )
}
