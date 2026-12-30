package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TwoWheeler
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.ItineraryLanguage
import com.example.ai.ItineraryTransportMode
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomTextField
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary

internal data class ExploreCategoryChip(
  val key: String,
  val label: String,
)

internal val EXPLORE_CATEGORY_CHIPS: List<ExploreCategoryChip> =
  listOf(
    ExploreCategoryChip("All", "All India"),
    ExploreCategoryChip("Heritage", "ASI & Heritage"),
    ExploreCategoryChip("Wildlife", "Parks & Wildlife"),
    ExploreCategoryChip("Spiritual", "Spiritual"),
    ExploreCategoryChip("Mountains", "Mountains"),
    ExploreCategoryChip("Coast", "Coast & Islands"),
    ExploreCategoryChip("Adventure", "Adventure"),
    ExploreCategoryChip("Offbeat", "Offbeat"),
  )

@Composable
internal fun ExploreAllIndiaAtlasBanner(
  selectedState: String?,
  selectedCategory: String,
  curatedTotalCount: Int,
  onOpenStatePicker: () -> Unit,
  onQuickSelectHeritage: () -> Unit,
  onQuickSelectWildlife: () -> Unit,
  onOpenCustomItineraryBuilder: () -> Unit = {},
) {
  Surface(
    color = TraomSurfaceElevated,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth().testTag("explore_all_india_atlas_card"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Filled.Public,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "ALL-INDIA ATLAS • 28 STATES & 8 UTs",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
            color = TraomGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          color = TraomSuccess.copy(alpha = 0.14f),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(0.8.dp, TraomSuccess.copy(alpha = 0.55f)),
        ) {
          Text(
            text = "LIVE",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
            color = TraomSuccess,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }
      }

      Text(
        text = "15,000+ India spots • 3,690+ ASI monuments • 106 Parks & 570+ Sanctuaries ($curatedTotalCount featured + live search)",
        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
        color = TraomTextSecondary,
      )

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        item(key = "atlas_state_picker") {
          val hasState = !selectedState.isNullOrBlank()
          Surface(
            onClick = onOpenStatePicker,
            color = if (hasState) TraomGold else TraomGoldSoft,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, TraomGold),
            modifier = Modifier.heightIn(min = 36.dp).testTag("explore_state_picker_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = if (hasState) TraomOnGold else TraomGold,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = selectedState ?: "State / UT (36)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (hasState) TraomOnGold else TraomGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = if (hasState) TraomOnGold else TraomGold,
                modifier = Modifier.size(15.dp),
              )
            }
          }
        }

        item(key = "atlas_asi_monuments") {
          val active = selectedCategory == "Heritage"
          Surface(
            onClick = onQuickSelectHeritage,
            color = if (active) TraomGoldSoft else TraomSurface,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, if (active) TraomGold else TraomBorder),
            modifier = Modifier.heightIn(min = 36.dp).testTag("explore_quick_asi_monuments"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.AccountBalance,
                contentDescription = null,
                tint = if (active) TraomGold else TraomTextSecondary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "ASI Monuments",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (active) TraomGold else TraomTextPrimary,
                maxLines = 1,
              )
            }
          }
        }

        item(key = "atlas_national_parks") {
          val active = selectedCategory == "Wildlife"
          Surface(
            onClick = onQuickSelectWildlife,
            color = if (active) TraomGoldSoft else TraomSurface,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, if (active) TraomGold else TraomBorder),
            modifier = Modifier.heightIn(min = 36.dp).testTag("explore_quick_national_parks"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Forest,
                contentDescription = null,
                tint = if (active) TraomGold else TraomTextSecondary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Parks & Sanctuaries",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (active) TraomGold else TraomTextPrimary,
                maxLines = 1,
              )
            }
          }
        }

        item(key = "atlas_custom_itinerary") {
          Surface(
            onClick = onOpenCustomItineraryBuilder,
            color = TraomGoldSoft,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, TraomGold),
            modifier = Modifier.heightIn(min = 36.dp).testTag("explore_quick_custom_itinerary"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Route,
                contentDescription = null,
                tint = TraomGold,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Custom Itinerary",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun ExploreCategoryFilterRow(
  selectedCategory: String,
  onSelectCategory: (String) -> Unit,
) {
  LazyRow(
    horizontalArrangement = Arrangement.spacedBy(7.dp),
    contentPadding = PaddingValues(vertical = 1.dp),
  ) {
    items(EXPLORE_CATEGORY_CHIPS, key = { it.key }) { chip ->
      val isSelected = selectedCategory.equals(chip.key, ignoreCase = true)
      Surface(
        onClick = { onSelectCategory(chip.key) },
        color = if (isSelected) TraomGold else TraomSurface,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, if (isSelected) TraomGold else TraomBorder),
        modifier = Modifier.heightIn(min = 36.dp).testTag("explore_category_${chip.key.lowercase()}"),
      ) {
        Text(
          text = chip.label,
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
          ),
          color = if (isSelected) TraomOnGold else TraomTextPrimary,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    }
  }
}

@Composable
internal fun ExploreLiveDiscoveryFooterCard(
  scopeLabel: String,
  isLoading: Boolean,
  hasLoadedLive: Boolean,
  liveCount: Int,
  onDiscoverMore: () -> Unit,
) {
  Surface(
    color = TraomSurfaceElevated,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth().testTag("explore_discover_live_more_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.AutoAwesome,
          contentDescription = null,
          tint = TraomGold,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text =
            if (hasLoadedLive && liveCount > 0) "Loaded $liveCount Live $scopeLabel Spots"
            else "Explore More Across $scopeLabel",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )
      }
      Text(
        text = "Search any city, ASI monument, fort, waterfall, National Park or Wildlife Sanctuary across India — live weather, photos & AI itinerary work on every spot.",
        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
        color = TraomTextSecondary,
      )
      if (!hasLoadedLive || liveCount == 0) {
        Button(
          enabled = !isLoading,
          onClick = onDiscoverMore,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("explore_load_live_spots_button"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              color = TraomOnGold,
              strokeWidth = 2.dp,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Fetching Live India Spots...", fontWeight = FontWeight.Bold)
          } else {
            Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(7.dp))
            Text(
              text = "Load Live $scopeLabel Spots",
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun IndiaStatePickerDialog(
  selectedState: String?,
  curatedDestinations: List<ExploreDestination>,
  onSelectState: (String?) -> Unit,
  onDismiss: () -> Unit,
) {
  var stateQuery by remember { mutableStateOf("") }
  val countsByState =
    remember(curatedDestinations) {
      ALL_INDIA_STATES_AND_UTS.associate { state ->
        state.name to curatedDestinations.count { matchesIndiaState(it.region, state.name) }
      }
    }

  val filteredStates =
    remember(stateQuery) {
      val q = stateQuery.trim().lowercase()
      if (q.isEmpty()) {
        ALL_INDIA_STATES_AND_UTS
      } else {
        ALL_INDIA_STATES_AND_UTS.filter { st ->
          st.name.lowercase().contains(q) || st.matchTokens.any { it.contains(q) }
        }
      }
    }

  val statesOnly = remember(filteredStates) { filteredStates.filter { !it.isUnionTerritory } }
  val utsOnly = remember(filteredStates) { filteredStates.filter { it.isUnionTerritory } }

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
    containerColor = TraomSurface,
    titleContentColor = TraomTextPrimary,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "All India States & UTs",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          Text(
            text = "28 States + 8 Union Territories • Curated + Live",
            style = MaterialTheme.typography.labelSmall,
            color = TraomTextSecondary,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Filled.Close, contentDescription = "Close state picker", tint = TraomTextSecondary)
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TraomTextField(
          value = stateQuery,
          onValueChange = { stateQuery = it },
          label = "",
          placeholder = "Filter state or Union Territory...",
          leadingIcon = Icons.Filled.Search,
          testTag = "state_picker_search_input",
        )

        LazyColumn(
          modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (stateQuery.isBlank()) {
            item(key = "state_all_india") {
              StatePickerRowItem(
                title = "All India (All 28 States & 8 UTs)",
                subtitle = "${curatedDestinations.size} curated + 15,000+ live",
                isSelected = selectedState == null,
                onClick = { onSelectState(null) },
                testTag = "state_option_all_india",
              )
            }
          }

          if (statesOnly.isNotEmpty()) {
            item(key = "header_states") {
              Text(
                text = "STATES (${statesOnly.size})",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
                color = TraomGold,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp),
              )
            }
            items(statesOnly, key = { "st_${it.name}" }) { st ->
              val count = countsByState[st.name] ?: 0
              StatePickerRowItem(
                title = st.name,
                subtitle = "$count featured • + Live spots",
                isSelected = selectedState.equals(st.name, ignoreCase = true),
                onClick = { onSelectState(st.name) },
                testTag = "state_option_${st.name.lowercase().replace(' ', '_')}",
              )
            }
          }

          if (utsOnly.isNotEmpty()) {
            item(key = "header_uts") {
              HorizontalDivider(color = TraomBorder, modifier = Modifier.padding(vertical = 4.dp))
              Text(
                text = "UNION TERRITORIES (${utsOnly.size})",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
                color = TraomGold,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp, start = 4.dp),
              )
            }
            items(utsOnly, key = { "ut_${it.name}" }) { ut ->
              val count = countsByState[ut.name] ?: 0
              StatePickerRowItem(
                title = ut.name,
                subtitle = "$count featured • + Live spots",
                isSelected = selectedState.equals(ut.name, ignoreCase = true),
                onClick = { onSelectState(ut.name) },
                testTag = "state_option_${ut.name.lowercase().replace(' ', '_')}",
              )
            }
          }
        }
      }
    },
    confirmButton = {
      if (selectedState != null) {
        OutlinedButton(
          onClick = { onSelectState(null) },
          border = BorderStroke(1.dp, TraomGold),
          shape = RoundedCornerShape(10.dp),
        ) {
          Text("Reset to All India", color = TraomGold, fontWeight = FontWeight.Bold)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Close", color = TraomTextSecondary)
      }
    },
  )
}

@Composable
private fun StatePickerRowItem(
  title: String,
  subtitle: String,
  isSelected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    color = if (isSelected) TraomGoldSoft else TraomSurfaceElevated,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, if (isSelected) TraomGold else TraomBorder.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clickable(onClick = onClick)
          .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyMedium.copy(
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
          ),
          color = if (isSelected) TraomGold else TraomTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = TraomTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (isSelected) {
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.Filled.Check,
          contentDescription = "Selected",
          tint = TraomGold,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
internal fun CustomPlaceItineraryLauncherDialog(
  defaultState: String?,
  onDismiss: () -> Unit,
  onLaunch: (
    destination: ExploreDestination,
    days: Int,
    transportMode: ItineraryTransportMode,
    language: ItineraryLanguage,
  ) -> Unit,
) {
  var placeInput by remember { mutableStateOf("") }
  var stateInput by remember(defaultState) { mutableStateOf(defaultState.orEmpty()) }
  var chosenDays by remember { mutableStateOf(3) }
  var chosenTransport by remember { mutableStateOf(ItineraryTransportMode.TRAIN) }
  var chosenLanguage by remember { mutableStateOf(ItineraryLanguage.ENGLISH) }

  val quickIdeas =
    remember {
      listOf("Ayodhya", "Hampi", "Spiti Valley", "Kodaikanal", "Ujjain", "Shillong", "Kaziranga", "Gokarna")
    }

  val cleanPlace = placeInput.trim()

  fun buildDestinationForInput(rawPlace: String, rawState: String): ExploreDestination {
    val exactCurated =
      EXPLORE_DESTINATIONS.firstOrNull { dest ->
        dest.name.equals(rawPlace, ignoreCase = true) ||
          dest.name.substringBefore("&").trim().equals(rawPlace, ignoreCase = true)
      }
    if (exactCurated != null) return exactCurated

    val partialCurated =
      EXPLORE_DESTINATIONS.firstOrNull { dest ->
        rawPlace.length >= 4 &&
          (dest.name.contains(rawPlace, ignoreCase = true) || dest.id.equals(rawPlace, ignoreCase = true))
      }
    if (partialCurated != null && rawState.isBlank()) return partialCurated

    val lower = rawPlace.lowercase()
    val category =
      when {
        listOf("mandir", "temple", "dham", "jyotirlinga", "ghat", "ayodhya", "tirupati", "shirdi", "puri")
          .any { lower.contains(it) } -> "Spiritual"
        listOf("park", "sanctuary", "tiger", "wildlife", "forest", "safari", "reserve")
          .any { lower.contains(it) } -> "Wildlife"
        listOf("fort", "palace", "mahal", "caves", "monument", "stupa", "tomb", "ruins", "museum")
          .any { lower.contains(it) } -> "Heritage"
        listOf("beach", "island", "coast", "bay", "sea", "kovalam", "varkala")
          .any { lower.contains(it) } -> "Coast"
        listOf("hill", "valley", "pass", "peak", "glacier", "manali", "spiti", "ladakh", "kodaikanal", "ooty", "munnar")
          .any { lower.contains(it) } -> "Mountains"
        else -> "Offbeat"
      }
    val coverKey =
      when (category) {
        "Coast" -> "coast"
        "Heritage", "Spiritual" -> "hero"
        else -> "mountains"
      }
    val slug =
      lower
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .ifBlank { "custom_india" }
        .take(36)
    val resolvedRegion = rawState.trim().ifBlank { "India" }
    return ExploreDestination(
      id = "custom_$slug",
      name = rawPlace,
      region = resolvedRegion,
      category = category,
      bestSeason = "Oct – Apr",
      budgetHint = "₹1,800–₹4,200 / day",
      highlight = "Custom All-India trip plan with live photos, weather & 5+ nearby attractions around $rawPlace.",
      coverKey = coverKey,
      wikiTitle = rawPlace,
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
    containerColor = TraomSurface,
    titleContentColor = TraomTextPrimary,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Filled.Route, contentDescription = null, tint = TraomGold, modifier = Modifier.size(20.dp))
          Column {
            Text(
              text = "Custom India Itinerary",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
            )
            Text(
              text = "Enter any city, town, temple, fort or park in India",
              style = MaterialTheme.typography.labelSmall,
              color = TraomTextSecondary,
            )
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Filled.Close, contentDescription = "Close custom itinerary dialog", tint = TraomTextSecondary)
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TraomTextField(
          value = placeInput,
          onValueChange = { placeInput = it.take(70) },
          label = "Destination Name",
          placeholder = "e.g. Ayodhya, Kodaikanal, Hampi, Tawang...",
          leadingIcon = Icons.Filled.LocationOn,
          testTag = "custom_itinerary_place_input",
        )
        TraomTextField(
          value = stateInput,
          onValueChange = { stateInput = it.take(40) },
          label = "State / UT (Optional)",
          placeholder = "e.g. Uttar Pradesh, Karnataka, Himachal...",
          leadingIcon = Icons.Filled.Public,
          testTag = "custom_itinerary_state_input",
        )

        Text(
          text = "Popular quick picks",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomTextSecondary,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(quickIdeas, key = { it }) { idea ->
            val selected = placeInput.trim().equals(idea, ignoreCase = true)
            Surface(
              onClick = { placeInput = idea },
              color = if (selected) TraomGoldSoft else TraomSurfaceElevated,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
            ) {
              Text(
                text = idea,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) TraomGold else TraomTextPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }

        Text(
          text = "Trip Duration",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomTextSecondary,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf(1, 2, 3, 5, 7, 14)) { d ->
            val selected = chosenDays == d
            Surface(
              onClick = { chosenDays = d },
              color = if (selected) TraomGold else TraomSurfaceElevated,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("custom_launcher_days_${d}d"),
            ) {
              Text(
                text = "${d}D",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) TraomOnGold else TraomTextPrimary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              )
            }
          }
        }

        Text(
          text = "Travel Mode (Arrival & Return)",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomTextSecondary,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(ItineraryTransportMode.entries) { mode ->
            val selected = chosenTransport == mode
            val modeIcon =
              when (mode) {
                ItineraryTransportMode.TRAIN -> Icons.Filled.DirectionsTransit
                ItineraryTransportMode.BUS -> Icons.Filled.DirectionsBus
                ItineraryTransportMode.CAR -> Icons.Filled.DirectionsCar
                ItineraryTransportMode.BIKE -> Icons.Filled.TwoWheeler
              }
            Surface(
              onClick = { chosenTransport = mode },
              color = if (selected) TraomGoldSoft else TraomSurfaceElevated,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("custom_launcher_transport_${mode.name.lowercase()}"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Icon(
                  imageVector = modeIcon,
                  contentDescription = null,
                  tint = if (selected) TraomGold else TraomTextSecondary,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = mode.shortLabel,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (selected) TraomGold else TraomTextPrimary,
                )
              }
            }
          }
        }

        Text(
          text = "Itinerary Language",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomTextSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          ItineraryLanguage.entries.forEach { lang ->
            val selected = chosenLanguage == lang
            Surface(
              onClick = { chosenLanguage = lang },
              color = if (selected) TraomGoldSoft else TraomSurfaceElevated,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("custom_launcher_lang_${lang.name.lowercase()}"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Translate,
                  contentDescription = null,
                  tint = if (selected) TraomGold else TraomTextSecondary,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = lang.shortLabel,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (selected) TraomGold else TraomTextPrimary,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        enabled = cleanPlace.length >= 2,
        onClick = {
          val dest = buildDestinationForInput(cleanPlace, stateInput)
          onLaunch(dest, chosenDays, chosenTransport, chosenLanguage)
        },
        colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
        modifier = Modifier.testTag("launch_custom_itinerary_button"),
      ) {
        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Build ${chosenDays}D Plan", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = TraomTextSecondary)
      }
    },
  )
}

