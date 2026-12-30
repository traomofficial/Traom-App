package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BudgetEstimate
import com.example.ui.components.formatCurrency
import com.example.ui.components.rememberSampledDrawableBitmap
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldHighlight
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomGoldText
import com.example.ui.theme.TraomGoldTextBright
import com.example.ui.theme.TraomGoldTextMuted
import com.example.ui.theme.TraomGoldTintBg
import com.example.ui.theme.TraomGoldTintBgDeep
import com.example.ui.theme.TraomGreenTintBg
import com.example.ui.theme.TraomHeroGoldEnd
import com.example.ui.theme.TraomHeroGoldMid
import com.example.ui.theme.TraomHeroGoldStart
import com.example.ui.theme.TraomMutedTextAlt
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceCardAlt
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomSurfaceInset
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import kotlin.math.roundToInt

enum class FuelType(
  val label: String,
  val pricePerUnitInr: Int,
  val unitShort: String,
  val mileageUnit: String,
  val defaultCarMileage: Int,
  val defaultBikeMileage: Int,
) {
  PETROL("Petrol", 105, "L", "km/l", 18, 45),
  DIESEL("Diesel", 92, "L", "km/l", 22, 45),
  CNG("CNG", 85, "kg", "km/kg", 25, 55),
}

data class CuratedRoutePreset(
  val id: String,
  val chipLabel: String,
  val origin: String,
  val destination: String,
  val oneWayKm: Int,
  val badgeLabel: String,
)

val CURATED_ROUTE_PRESETS =
  listOf(
    CuratedRoutePreset(
      id = "delhi_haridwar",
      chipLabel = "Delhi → Haridwar (Ganga Aarti)",
      origin = "Delhi",
      destination = "Haridwar",
      oneWayKm = 212,
      badgeLabel = "Spiritual Group Favorite",
    ),
    CuratedRoutePreset(
      id = "delhi_manali",
      chipLabel = "Delhi → Manali",
      origin = "Delhi",
      destination = "Manali",
      oneWayKm = 530,
      badgeLabel = "Himalayan Roadtrip",
    ),
    CuratedRoutePreset(
      id = "delhi_rishikesh",
      chipLabel = "Delhi → Rishikesh",
      origin = "Delhi",
      destination = "Rishikesh",
      oneWayKm = 242,
      badgeLabel = "Adventure & Rafting",
    ),
    CuratedRoutePreset(
      id = "mumbai_goa",
      chipLabel = "Mumbai → Goa",
      origin = "Mumbai",
      destination = "North Goa",
      oneWayKm = 585,
      badgeLabel = "Coastal Escape",
    ),
    CuratedRoutePreset(
      id = "delhi_jaipur",
      chipLabel = "Delhi → Jaipur",
      origin = "Delhi",
      destination = "Jaipur",
      oneWayKm = 280,
      badgeLabel = "Royal Heritage",
    ),
    CuratedRoutePreset(
      id = "bengaluru_munnar",
      chipLabel = "Bengaluru → Munnar",
      origin = "Bengaluru",
      destination = "Munnar",
      oneWayKm = 475,
      badgeLabel = "Misty Tea Hills",
    ),
    CuratedRoutePreset(
      id = "delhi_leh",
      chipLabel = "Delhi → Leh Ladakh",
      origin = "Delhi",
      destination = "Leh Ladakh",
      oneWayKm = 970,
      badgeLabel = "High-Pass Expedition",
    ),
  )

data class FuelCalculationSummary(
  val roundTripKm: Int,
  val vehiclesCount: Int,
  val fuelUnits: Double,
  val totalCostInr: Double,
)

fun computeFuelTripCost(
  oneWayKm: Int,
  mileage: Int,
  fuelType: FuelType,
  transportMode: TransportPreference,
  travelers: Int,
  isRoundTrip: Boolean = true,
): FuelCalculationSummary {
  val safeOneWay = oneWayKm.coerceIn(1, 15_000)
  val effectiveTripKm = if (isRoundTrip) safeOneWay * 2 else safeOneWay
  val safeMileage = mileage.coerceIn(4, 150)
  val safeTravelers = travelers.coerceIn(1, 100)
  val vehicles =
    when (transportMode) {
      TransportPreference.CAR -> ((safeTravelers + 3) / 4).coerceAtLeast(1)
      TransportPreference.BIKE -> ((safeTravelers + 1) / 2).coerceAtLeast(1)
      else -> 1
    }
  val fuelUnits = (effectiveTripKm.toDouble() / safeMileage.toDouble()) * vehicles
  val totalInr = (fuelUnits * fuelType.pricePerUnitInr).roundToInt().toDouble()
  return FuelCalculationSummary(
    roundTripKm = effectiveTripKm,
    vehiclesCount = vehicles,
    fuelUnits = fuelUnits,
    totalCostInr = totalInr,
  )
}

@Composable
internal fun TripEstimateBrandHeader(
  currency: String,
  onCycleCurrency: () -> Unit,
) {
  val logoBitmap = rememberSampledDrawableBitmap(resId = R.drawable.ic_traom_logo_fg, targetMaxDimPx = 192)
  val currencyLabel =
    when (currency) {
      "USD" -> "USD $"
      "EUR" -> "EUR €"
      else -> "INR ₹"
    }

  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(13.dp))
              .background(TraomSurfaceElevated)
              .border(1.dp, TraomGold.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
          contentAlignment = Alignment.Center,
        ) {
          if (logoBitmap != null) {
            Image(
              bitmap = logoBitmap,
              contentDescription = "TRAOM Logo",
              contentScale = ContentScale.Fit,
              modifier = Modifier.size(34.dp),
            )
          } else {
            Text(
              text = "∞",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
          }
        }
        Column {
          Text(
            text = "TRAOM",
            style =
              MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.2.sp,
              ),
            color = TraomGoldText,
          )
          Text(
            text = "TRAVEL BEYOND BOUNDARIES",
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                letterSpacing = 1.6.sp,
                fontWeight = FontWeight.Medium,
              ),
            color = TraomTextSecondary,
          )
        }
      }

      Surface(
        onClick = onCycleCurrency,
        color = TraomSurfaceElevated,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, TraomBorder),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("estimate_currency_pill"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier = Modifier.size(7.dp).clip(CircleShape).background(TraomSuccess)
          )
          Text(
            text = currencyLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TraomTextPrimary,
          )
        }
      }
    }
    HorizontalDivider(color = TraomBorder.copy(alpha = 0.45f))
  }
}

@Composable
internal fun TripEstimateTitleBar(
  onBack: () -> Unit,
  onReset: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        onClick = onBack,
        color = TraomSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TraomBorder),
        modifier = Modifier.size(42.dp).minimumInteractiveComponentSize().testTag("estimate_back_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = TraomTextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Text(
        text = "Budget Estimator",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        color = TraomGoldText,
      )
    }

    IconButton(
      onClick = onReset,
      modifier = Modifier.size(44.dp).minimumInteractiveComponentSize().testTag("budget_reset_button"),
    ) {
      Icon(
        imageVector = Icons.Filled.Refresh,
        contentDescription = "Reset estimate",
        tint = TraomGold.copy(alpha = 0.85f),
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
internal fun CuratedRoutePresetStrip(
  activeOrigin: String,
  activeDestination: String,
  onSelectPreset: (CuratedRoutePreset) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "QUICK ROUTE IDEAS (OPTIONAL)",
        style =
          MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.SemiBold,
          ),
        color = TraomTextSecondary,
      )
      Text(
        text = "Tap to fill",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
        color = TraomGold.copy(alpha = 0.9f),
      )
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      items(CURATED_ROUTE_PRESETS, key = { it.id }) { preset ->
        val selected =
          activeOrigin.trim().equals(preset.origin, ignoreCase = true) &&
            activeDestination.trim().equals(preset.destination, ignoreCase = true)
        Surface(
          onClick = { onSelectPreset(preset) },
          color = if (selected) TraomGoldTintBgDeep else TraomSurfaceElevated,
          shape = RoundedCornerShape(999.dp),
          border =
            BorderStroke(
              width = if (selected) 1.2.dp else 1.dp,
              color = if (selected) TraomGold.copy(alpha = 0.85f) else TraomBorder,
            ),
          modifier = Modifier.testTag("estimate_preset_${preset.id}"),
        ) {
          Text(
            text = preset.chipLabel,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = if (selected) TraomGoldTextBright else TraomTextPrimary.copy(alpha = 0.88f),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          )
        }
      }
    }
  }
}

@Composable
internal fun RouteAndScaleCard(
  origin: String,
  destination: String,
  oneWayDistanceText: String,
  travelers: Int,
  days: Int,
  badgeText: String,
  isDetectingGps: Boolean,
  gpsStatusMessage: String?,
  isFetchingDistance: Boolean = false,
  distanceSourceSubtitle: String? = null,
  originSuggestions: List<RoutePlaceSuggestion> = emptyList(),
  destinationSuggestions: List<RoutePlaceSuggestion> = emptyList(),
  isSearchingSuggestions: Boolean = false,
  onSelectOriginSuggestion: (RoutePlaceSuggestion) -> Unit = {},
  onSelectDestinationSuggestion: (RoutePlaceSuggestion) -> Unit = {},
  onOriginChange: (String) -> Unit,
  onDestinationChange: (String) -> Unit,
  onSwapLocations: () -> Unit,
  onDetectGps: () -> Unit,
  onDistanceChange: (String) -> Unit,
  onDecreaseTravelers: () -> Unit,
  onIncreaseTravelers: () -> Unit,
  onDecreaseDays: () -> Unit,
  onIncreaseDays: () -> Unit,
) {
  val focusManager = LocalFocusManager.current
  var activeInputField by remember { mutableStateOf<String?>(null) }

  Surface(
    color = TraomSurface,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.85f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Section Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(17.dp),
          )
          Text(
            text = "ROUTE & SCALE",
            style =
              MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
              ),
            color = TraomGoldText,
          )
        }

        Surface(
          color = TraomGoldTintBgDeep,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(0.9.dp, TraomGold.copy(alpha = 0.55f)),
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = TraomGoldTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }

      // Origin & Destination side-by-side recessed boxes
      Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LuxuryCompactInputBox(
          label = "ORIGIN CITY",
          value = origin,
          placeholder = "Enter origin",
          isFocused = activeInputField == "origin",
          onFocusChanged = { focused ->
            if (focused) activeInputField = "origin"
            else if (activeInputField == "origin") activeInputField = null
          },
          onValueChange = {
            activeInputField = "origin"
            onOriginChange(it)
          },
          onClear = {
            activeInputField = "origin"
            onOriginChange("")
          },
          clearTestTag = "budget_origin_clear",
          clearContentDescription = "Clear origin",
          testTag = "budget_origin_input",
          trailingContent = {
            IconButton(
              onClick = {
                activeInputField = null
                onDetectGps()
              },
              modifier = Modifier.testTag("budget_gps_button"),
            ) {
              if (isDetectingGps) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 1.8.dp,
                  color = TraomGold,
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.MyLocation,
                  contentDescription = "Detect GPS origin",
                  tint = TraomGold.copy(alpha = 0.85f),
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          },
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )

        LuxuryCompactInputBox(
          label = "DESTINATION",
          value = destination,
          placeholder = "Enter destination",
          isFocused = activeInputField == "destination",
          onFocusChanged = { focused ->
            if (focused) activeInputField = "destination"
            else if (activeInputField == "destination") activeInputField = null
          },
          onValueChange = {
            activeInputField = "destination"
            onDestinationChange(it)
          },
          onClear = {
            activeInputField = "destination"
            onDestinationChange("")
          },
          clearTestTag = "budget_destination_clear",
          clearContentDescription = "Clear destination",
          testTag = "budget_destination_input",
          trailingContent = {
            IconButton(
              onClick = {
                activeInputField = null
                focusManager.clearFocus()
                onSwapLocations()
              },
              modifier = Modifier.testTag("budget_swap_locations"),
            ) {
              Icon(
                imageVector = Icons.Filled.SwapHoriz,
                contentDescription = "Swap origin and destination",
                tint = TraomTextSecondary,
                modifier = Modifier.size(18.dp),
              )
            }
          },
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
      }

      // Live 1-Letter + Online Origin / Destination Suggestions Panel
      val showingOriginSuggestions = activeInputField == "origin"
      val showingDestSuggestions = activeInputField == "destination"
      val activeSuggestions =
        when {
          showingOriginSuggestions -> originSuggestions
          showingDestSuggestions -> destinationSuggestions
          else -> emptyList()
        }
      AnimatedVisibility(visible = (showingOriginSuggestions || showingDestSuggestions) && (activeSuggestions.isNotEmpty() || isSearchingSuggestions)) {
        Surface(
          color = TraomSurfaceCardAlt,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth().testTag("budget_route_suggestions_panel"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text =
                    if (showingOriginSuggestions) {
                      if (origin.isBlank()) "POPULAR ORIGIN CITIES" else "ORIGIN SUGGESTIONS (${activeSuggestions.size})"
                    } else {
                      if (destination.isBlank()) "POPULAR DESTINATIONS" else "DESTINATION SUGGESTIONS (${activeSuggestions.size})"
                    },
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                  color = TraomGold,
                )
                if (isSearchingSuggestions) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(11.dp),
                    strokeWidth = 1.6.dp,
                    color = TraomGold,
                  )
                }
              }
              TextButton(
                onClick = {
                  activeInputField = null
                  focusManager.clearFocus()
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("close_route_suggestions_button"),
              ) {
                Text(
                  text = "Hide",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = TraomTextSecondary,
                )
              }
            }

            if (activeSuggestions.isEmpty()) {
              Text(
                text = "Searching matching cities & spots...",
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
              )
            } else {
              activeSuggestions.take(7).forEachIndexed { idx, suggestion ->
                Surface(
                  onClick = {
                    if (showingOriginSuggestions) {
                      onSelectOriginSuggestion(suggestion)
                    } else {
                      onSelectDestinationSuggestion(suggestion)
                    }
                    activeInputField = null
                    focusManager.clearFocus()
                  },
                  color = TraomSurfaceElevated.copy(alpha = 0.85f),
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(0.8.dp, TraomBorder.copy(alpha = 0.65f)),
                  modifier =
                    Modifier.fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .testTag(if (showingOriginSuggestions) "origin_suggestion_$idx" else "destination_suggestion_$idx"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.LocationOn,
                      contentDescription = null,
                      tint = TraomGold,
                      modifier = Modifier.size(16.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = suggestion.primaryTitle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TraomTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = suggestion.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TraomTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Surface(
                      color = TraomGoldSoft,
                      shape = RoundedCornerShape(999.dp),
                      border = BorderStroke(0.6.dp, TraomGold.copy(alpha = 0.55f)),
                    ) {
                      Text(
                        text = suggestion.categoryBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = TraomGold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      if (!gpsStatusMessage.isNullOrBlank()) {
        Text(
          text = gpsStatusMessage,
          style = MaterialTheme.typography.labelSmall,
          color =
            if (gpsStatusMessage.startsWith("GPS detected") || gpsStatusMessage.startsWith("Auto")) {
              TraomSuccess
            } else {
              TraomGold
            },
        )
      }

      // One-way Distance Box
      Surface(
        color = TraomSurfaceInset,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(
            modifier = Modifier.weight(1f).padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "ONE-WAY DISTANCE (KM)",
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.9.sp,
                    fontWeight = FontWeight.SemiBold,
                  ),
                color = TraomTextSecondary,
              )
              if (isFetchingDistance) {
                CircularProgressIndicator(
                  modifier = Modifier.size(11.dp),
                  strokeWidth = 1.6.dp,
                  color = TraomGold,
                )
              }
            }
            Text(
              text =
                when {
                  isFetchingDistance -> "Calculating accurate road distance..."
                  !distanceSourceSubtitle.isNullOrBlank() -> distanceSourceSubtitle
                  else -> "Round-trip calculated automatically"
                },
              style = MaterialTheme.typography.bodySmall,
              color =
                if (!distanceSourceSubtitle.isNullOrBlank() && !isFetchingDistance) {
                  TraomSuccess.copy(alpha = 0.9f)
                } else {
                  TraomTextSecondary.copy(alpha = 0.8f)
                },
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              color = TraomSurfaceElevated,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomBorder),
              modifier = Modifier.width(82.dp).height(40.dp),
            ) {
              Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier.padding(horizontal = 12.dp),
              ) {
                if (oneWayDistanceText.isBlank()) {
                  Text(
                    text = "—",
                    style =
                      TextStyle(
                        color = TraomTextSecondary.copy(alpha = 0.55f),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                      ),
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
                BasicTextField(
                  value = oneWayDistanceText,
                  onValueChange = onDistanceChange,
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  textStyle =
                    TextStyle(
                      color = TraomGoldText,
                      fontSize = 17.sp,
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.End,
                    ),
                  cursorBrush = SolidColor(TraomGold),
                  modifier = Modifier.fillMaxWidth().testTag("estimate_distance_input"),
                )
              }
            }
            Text(
              text = "km",
              style = MaterialTheme.typography.bodyMedium,
              color = TraomTextSecondary,
            )
          }
        }
      }

      // Travelers & Duration steppers (default 1 - 1)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LuxuryStepperCard(
          headerLabel = "TRAVELERS",
          value = travelers,
          unitLabel = if (travelers == 1) "Guest" else "Guests",
          onDecrease = onDecreaseTravelers,
          onIncrease = onIncreaseTravelers,
          testTag = "budget_travelers_input",
          modifier = Modifier.weight(1f),
        )
        LuxuryStepperCard(
          headerLabel = "DURATION",
          value = days,
          unitLabel = if (days == 1) "Day" else "Days",
          onDecrease = onDecreaseDays,
          onIncrease = onIncreaseDays,
          testTag = "budget_days_input",
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun LuxuryCompactInputBox(
  label: String,
  value: String,
  placeholder: String,
  onValueChange: (String) -> Unit,
  testTag: String,
  isFocused: Boolean = false,
  onFocusChanged: (Boolean) -> Unit = {},
  onClear: (() -> Unit)? = null,
  clearTestTag: String? = null,
  clearContentDescription: String = "Clear",
  trailingContent: @Composable (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = TraomSurfaceInset,
    shape = RoundedCornerShape(14.dp),
    border =
      BorderStroke(
        width = if (isFocused) 1.3.dp else 1.dp,
        color = if (isFocused) TraomGold.copy(alpha = 0.85f) else TraomBorder.copy(alpha = 0.7f),
      ),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = label,
          style =
            MaterialTheme.typography.labelSmall.copy(
              fontSize = 10.sp,
              letterSpacing = 0.8.sp,
              fontWeight = FontWeight.SemiBold,
            ),
          color = if (isFocused) TraomGold else TraomTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 4.dp),
        )
        if (trailingContent != null) {
          trailingContent()
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.weight(1f)) {
          if (value.isBlank()) {
            Text(
              text = placeholder,
              style = MaterialTheme.typography.titleMedium,
              color = TraomTextSecondary.copy(alpha = 0.55f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            textStyle =
              TextStyle(
                color = TraomTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
              ),
            cursorBrush = SolidColor(TraomGold),
            modifier =
              Modifier.fillMaxWidth()
                .onFocusChanged { onFocusChanged(it.isFocused) }
                .testTag(testTag),
          )
        }
        if (onClear != null && value.isNotBlank() && isFocused) {
          IconButton(
            onClick = onClear,
            modifier = Modifier.then(if (clearTestTag != null) Modifier.testTag(clearTestTag) else Modifier),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = clearContentDescription,
              tint = TraomTextSecondary,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LuxuryStepperCard(
  headerLabel: String,
  value: Int,
  unitLabel: String,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = TraomSurfaceInset,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
    modifier = modifier.testTag(testTag),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = headerLabel,
        style =
          MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.SemiBold,
          ),
        color = TraomTextSecondary,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          onClick = onDecrease,
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, TraomBorder),
          modifier = Modifier.size(38.dp).minimumInteractiveComponentSize(),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Remove,
              contentDescription = "Decrease $headerLabel",
              tint = TraomGold.copy(alpha = if (value > 1) 0.95f else 0.35f),
              modifier = Modifier.size(18.dp),
            )
          }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          Text(
            text = unitLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = TraomTextSecondary,
          )
        }

        Surface(
          onClick = onIncrease,
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, TraomBorder),
          modifier = Modifier.size(38.dp).minimumInteractiveComponentSize(),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = "Increase $headerLabel",
              tint = TraomGold,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

fun computeAffordableFlightOneWayInr(oneWayKm: Int): Int {
  val d = oneWayKm.coerceIn(50, 4000)
  return when {
    d <= 350 -> (2150 + d * 1.8).roundToInt()
    d <= 750 -> (2500 + (d - 350) * 2.4).roundToInt()
    d <= 1500 -> (3460 + (d - 750) * 2.1).roundToInt()
    else -> (5035 + (d - 1500) * 1.5).roundToInt().coerceAtMost(9500)
  }.let { ((it + 25) / 50) * 50 }
}

@Composable
internal fun LiveAiRouteRatesCard(
  origin: String,
  destination: String,
  aiFareState: com.example.ai.AiFareUiState,
  activeAiFare: com.example.ai.AiRouteFareResult?,
  hasRouteInputs: Boolean,
  affordableMode: Boolean,
  onToggleAffordableMode: (Boolean) -> Unit,
  busOneWayInr: Int,
  trainOneWayInr: Int,
  flightOneWayInr: Int,
  busSubtitle: String,
  trainSubtitle: String,
  flightSubtitle: String,
  selectedTransport: TransportPreference,
  currency: String,
  fxDivisor: Double,
  onSelectTransport: (TransportPreference) -> Unit,
  onRefreshLiveFares: (forceRefresh: Boolean) -> Unit,
) {
  val hasRoute = origin.trim().length >= 2 && destination.trim().length >= 2
  val isLoading = aiFareState is com.example.ai.AiFareUiState.Loading
  val errorMessage = (aiFareState as? com.example.ai.AiFareUiState.Error)?.message
  val showComparePills = hasRouteInputs && (busOneWayInr > 0 || trainOneWayInr > 0 || flightOneWayInr > 0)

  val cheapestMode =
    if (showComparePills) {
      listOf(
        TransportPreference.BUS to busOneWayInr,
        TransportPreference.TRAIN to trainOneWayInr,
        TransportPreference.FLIGHT to flightOneWayInr,
      )
        .filter { it.second > 0 }
        .minByOrNull { it.second }
        ?.first
    } else {
      null
    }

  Surface(
    color = if (activeAiFare != null) TraomGoldTintBgDeep else TraomSurface,
    shape = RoundedCornerShape(18.dp),
    border =
      BorderStroke(
        width = if (activeAiFare != null) 1.1.dp else 1.dp,
        color =
          when {
            activeAiFare != null -> TraomGold.copy(alpha = 0.7f)
            errorMessage != null -> TraomError.copy(alpha = 0.65f)
            isLoading -> TraomGold.copy(alpha = 0.55f)
            else -> TraomBorder.copy(alpha = 0.85f)
          },
      ),
    modifier = Modifier.fillMaxWidth().testTag("estimate_live_ai_rates_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = "Live Affordable Rates",
            tint = if (activeAiFare != null) TraomSuccess else TraomGold,
            modifier = Modifier.size(16.dp),
          )
          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text =
                  when {
                    activeAiFare?.isWebGrounded == true && affordableMode -> "AFFORDABLE LIVE RATES"
                    activeAiFare?.isWebGrounded == true -> "LIVE GOOGLE AI RATES"
                    activeAiFare != null && affordableMode -> "AFFORDABLE AI RATES"
                    activeAiFare != null -> "LIVE AI RATES"
                    affordableMode -> "AFFORDABLE FARE FINDER"
                    else -> "LIVE AI FARE FINDER"
                  },
                style =
                  MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                  ),
                color = if (activeAiFare != null) TraomGoldTextBright else TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (activeAiFare != null) {
                Box(
                  modifier = Modifier.size(7.dp).clip(CircleShape).background(TraomSuccess)
                )
              }
            }
            Text(
              text =
                when {
                  !hasRoute -> "Enter Origin & Destination for lowest Bus, Train & Flight prices"
                  isLoading -> "Finding most affordable live rates for ${origin.trim()} → ${destination.trim()}..."
                  activeAiFare != null -> activeAiFare.routeSummary
                  else -> "${origin.trim()} → ${destination.trim()}"
                },
              style = MaterialTheme.typography.labelSmall,
              color = TraomTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = TraomGold,
          )
        } else if (hasRoute) {
          Surface(
            onClick = { onRefreshLiveFares(activeAiFare != null) },
            color = if (activeAiFare != null) TraomSurfaceElevated else TraomGoldSoft,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.75f)),
            modifier = Modifier.testTag("estimate_live_ai_refresh_btn"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "Refresh live fares",
                tint = TraomGold,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = if (activeAiFare != null) "Refresh" else "Live Check",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
            }
          }
        }
      }

      // Affordable vs Comfort 1-tap toggle strip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          onClick = { onToggleAffordableMode(true) },
          color = if (affordableMode) TraomGreenTintBg else TraomSurfaceInset,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, if (affordableMode) TraomSuccess else TraomBorder),
          modifier = Modifier.weight(1f).testTag("estimate_affordable_mode_btn"),
        ) {
          Text(
            text = "Affordable (Lowest)",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (affordableMode) TraomSuccess else TraomTextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
        Surface(
          onClick = { onToggleAffordableMode(false) },
          color = if (!affordableMode) TraomGoldTintBg else TraomSurfaceInset,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, if (!affordableMode) TraomGold else TraomBorder),
          modifier = Modifier.weight(1f).testTag("estimate_comfort_mode_btn"),
        ) {
          Text(
            text = "Comfort (AC / 3A)",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (!affordableMode) TraomGoldTextBright else TraomTextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }

      if (showComparePills) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LiveFareComparePill(
            icon = Icons.Filled.DirectionsBus,
            title = "Bus",
            subtitle = busSubtitle,
            priceText = if (busOneWayInr > 0) "${formatCurrency(busOneWayInr / fxDivisor, currency)}/way" else "—",
            roundTripText = if (busOneWayInr > 0) "${formatCurrency((busOneWayInr * 2) / fxDivisor, currency)} RT" else "",
            selected = selectedTransport == TransportPreference.BUS,
            isCheapest = cheapestMode == TransportPreference.BUS,
            onClick = { onSelectTransport(TransportPreference.BUS) },
            testTag = "live_ai_pill_bus",
            modifier = Modifier.weight(1f),
          )
          LiveFareComparePill(
            icon = Icons.Filled.Train,
            title = "Train",
            subtitle = trainSubtitle,
            priceText = if (trainOneWayInr > 0) "${formatCurrency(trainOneWayInr / fxDivisor, currency)}/way" else "—",
            roundTripText = if (trainOneWayInr > 0) "${formatCurrency((trainOneWayInr * 2) / fxDivisor, currency)} RT" else "",
            selected = selectedTransport == TransportPreference.TRAIN,
            isCheapest = cheapestMode == TransportPreference.TRAIN,
            onClick = { onSelectTransport(TransportPreference.TRAIN) },
            testTag = "live_ai_pill_train",
            modifier = Modifier.weight(1f),
          )
          LiveFareComparePill(
            icon = Icons.Filled.Flight,
            title = "Flight",
            subtitle = flightSubtitle,
            priceText = if (flightOneWayInr > 0) "${formatCurrency(flightOneWayInr / fxDivisor, currency)}/way" else "—",
            roundTripText = if (flightOneWayInr > 0) "${formatCurrency((flightOneWayInr * 2) / fxDivisor, currency)} RT" else "",
            selected = selectedTransport == TransportPreference.FLIGHT,
            isCheapest = cheapestMode == TransportPreference.FLIGHT,
            onClick = { onSelectTransport(TransportPreference.FLIGHT) },
            testTag = "live_ai_pill_flight",
            modifier = Modifier.weight(1f),
          )
        }

        if (activeAiFare != null && activeAiFare.fareTip.isNotBlank()) {
          Text(
            text = activeAiFare.fareTip,
            style = MaterialTheme.typography.labelSmall,
            color = TraomGoldTextMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (activeAiFare != null && activeAiFare.groundingSources.isNotEmpty()) {
          Text(
            text = "Sources: ${activeAiFare.groundingSources.joinToString(" • ")}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TraomTextSecondary.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (!errorMessage.isNullOrBlank()) {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.labelSmall,
          color = TraomError,
        )
      }
    }
  }
}

@Composable
private fun LiveFareComparePill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  priceText: String,
  roundTripText: String,
  selected: Boolean,
  isCheapest: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color = if (selected) TraomGoldTintBg else TraomSurfaceInset,
    shape = RoundedCornerShape(12.dp),
    border =
      BorderStroke(
        width = if (selected) 1.2.dp else 1.dp,
        color =
          when {
            selected -> TraomGold
            isCheapest -> TraomSuccess.copy(alpha = 0.7f)
            else -> TraomBorder
          },
      ),
    modifier = modifier.testTag(testTag),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      if (isCheapest) {
        Surface(
          color = TraomGreenTintBg,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(0.7.dp, TraomSuccess.copy(alpha = 0.8f)),
        ) {
          Text(
            text = "CHEAPEST",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold),
            color = TraomSuccess,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
          )
        }
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = if (selected) TraomGold else TraomTextSecondary,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = if (selected) TraomGoldTextBright else TraomTextPrimary,
          maxLines = 1,
        )
      }
      Text(
        text = priceText,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = if (selected) TraomGold else TraomGoldText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (roundTripText.isNotBlank()) {
        Text(
          text = roundTripText,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
          color = TraomTextSecondary.copy(alpha = 0.88f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
        color = TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

enum class FlightCabinClass(
  val label: String,
  val multiplier: Double,
) {
  ECONOMY("Economy", 1.0),
  PREMIUM_ECONOMY("Prem Eco", 1.45),
  BUSINESS("Business", 2.45),
}

@Composable
internal fun TransportModeFuelCard(
  selectedTransport: TransportPreference,
  onSelectTransport: (TransportPreference) -> Unit,
  selectedFuel: FuelType,
  onSelectFuel: (FuelType) -> Unit,
  mileageText: String,
  onMileageChange: (String) -> Unit,
  fuelSummary: FuelCalculationSummary,
  oneWayKm: Int,
  hasRouteInputs: Boolean,
  hasCustomDistance: Boolean,
  currency: String,
  fxDivisor: Double,
  routeFares: RouteFareQuote?,
  selectedIrctcClass: IrctcTrainClass,
  onSelectIrctcClass: (IrctcTrainClass) -> Unit,
  selectedBusType: BusCoachType,
  onSelectBusType: (BusCoachType) -> Unit,
  effectiveSeatOneWayInr: Int,
  customSeatFareText: String,
  onCustomSeatFareChange: (String) -> Unit,
  travelers: Int,
  activeTravelCost: Double,
  activeAiFare: com.example.ai.AiRouteFareResult?,
  isFetchingAiFares: Boolean,
  onCheckLiveAiFares: () -> Unit,
  isRoundTrip: Boolean = true,
  onToggleRoundTrip: (Boolean) -> Unit = {},
  effectiveSeatDisplayedInr: Int = effectiveSeatOneWayInr * (if (isRoundTrip) 2 else 1),
  selectedFlightCabin: FlightCabinClass = FlightCabinClass.ECONOMY,
  onSelectFlightCabin: (FlightCabinClass) -> Unit = {},
) {
  val isFuelMode =
    selectedTransport == TransportPreference.CAR || selectedTransport == TransportPreference.BIKE
  val primaryModes =
    listOf(
      TransportPreference.BIKE,
      TransportPreference.CAR,
      TransportPreference.BUS,
      TransportPreference.TRAIN,
      TransportPreference.FLIGHT,
    )
  val effectiveRailKm =
    if (!hasCustomDistance && routeFares != null) {
      routeFares.railDistanceKm
    } else {
      (oneWayKm * 1.05).roundToInt().coerceIn(25, 3800)
    }
  val effectiveLastMileInr = if (!hasCustomDistance) routeFares?.lastMileTransferOneWayInr ?: 0 else 0
  val isMountain = routeFares?.isMountainTerrain ?: false
  val isIsland = routeFares?.isIslandRoute ?: false
  val tripMultiplier = if (isRoundTrip) 2 else 1

  Surface(
    color = TraomSurface,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.85f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Section Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Filled.Route,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(17.dp),
          )
          Text(
            text = "TRANSPORT MODE",
            style =
              MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
              ),
            color = TraomGoldText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (isRoundTrip) "Round Trip" else "One-Way",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = TraomGold.copy(alpha = 0.9f),
          maxLines = 1,
        )
      }

      // All 5 Mode Pills: Bike, Car, Bus, Train, Flight (always visible!)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        primaryModes.forEach { mode ->
          val selected = selectedTransport == mode
          Surface(
            onClick = { onSelectTransport(mode) },
            color = if (selected) TraomGoldTintBg else TraomSurfaceCardAlt,
            shape = RoundedCornerShape(14.dp),
            border =
              BorderStroke(
                width = if (selected) 1.25.dp else 1.dp,
                color = if (selected) TraomGold else TraomBorder,
              ),
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 52.dp)
                .testTag("budget_transport_${mode.name.lowercase()}"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = mode.icon,
                contentDescription = mode.label,
                tint = if (selected) TraomGold else TraomTextSecondary,
                modifier = Modifier.size(17.dp),
              )
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = if (selected) TraomGoldTextBright else TraomTextPrimary.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      if (!hasRouteInputs) {
        Surface(
          color = TraomSurfaceInset,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Enter Origin & Destination above — live AI will auto-fetch accurate ${selectedTransport.label} rates & distance.",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
          )
        }
      }

      // Sub-Panel: Fuel & Mileage for Car / Bike
      AnimatedVisibility(visible = hasRouteInputs && isFuelMode) {
        Surface(
          color = TraomSurfaceInset,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp),
              ) {
                Text(
                  text = "FUEL & MILEAGE",
                  style =
                    MaterialTheme.typography.labelSmall.copy(
                      fontSize = 10.sp,
                      letterSpacing = 0.8.sp,
                      fontWeight = FontWeight.SemiBold,
                    ),
                  color = TraomTextSecondary,
                )
                val fuelChoices =
                  if (selectedTransport == TransportPreference.BIKE) {
                    listOf(FuelType.PETROL, FuelType.CNG)
                  } else {
                    FuelType.entries
                  }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  fuelChoices.forEach { fuel ->
                    val active = selectedFuel == fuel
                    Surface(
                      onClick = { onSelectFuel(fuel) },
                      color = if (active) TraomGoldTintBg else TraomSurfaceElevated,
                      shape = RoundedCornerShape(10.dp),
                      border =
                        BorderStroke(
                          width = if (active) 1.2.dp else 1.dp,
                          color = if (active) TraomGold else TraomBorder,
                        ),
                      modifier =
                        Modifier.weight(1f).testTag("estimate_fuel_${fuel.name.lowercase()}"),
                    ) {
                      Column(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                      ) {
                        Text(
                          text = fuel.label,
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                          color = if (active) TraomGoldTextBright else TraomTextPrimary,
                          maxLines = 1,
                        )
                        Text(
                          text = "₹${fuel.pricePerUnitInr}/${fuel.unitShort}",
                          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                          color = if (active) TraomGold.copy(alpha = 0.9f) else TraomTextSecondary,
                          maxLines = 1,
                        )
                      }
                    }
                  }
                }
              }

              Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(7.dp),
              ) {
                Text(
                  text = "MILEAGE",
                  style =
                    MaterialTheme.typography.labelSmall.copy(
                      fontSize = 10.sp,
                      letterSpacing = 0.8.sp,
                      fontWeight = FontWeight.SemiBold,
                    ),
                  color = TraomTextSecondary,
                )
                Surface(
                  color = TraomSurfaceElevated,
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, TraomBorder),
                  modifier = Modifier.width(86.dp).height(44.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    val defaultMileageHint =
                      if (selectedTransport == TransportPreference.BIKE) {
                        selectedFuel.defaultBikeMileage.toString()
                      } else {
                        selectedFuel.defaultCarMileage.toString()
                      }
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier.width(34.dp),
                    ) {
                      if (mileageText.isBlank()) {
                        Text(
                          text = defaultMileageHint,
                          style =
                            TextStyle(
                              color = TraomTextSecondary.copy(alpha = 0.5f),
                              fontSize = 15.sp,
                              fontWeight = FontWeight.Bold,
                              textAlign = TextAlign.Center,
                            ),
                          maxLines = 1,
                        )
                      }
                      BasicTextField(
                        value = mileageText,
                        onValueChange = onMileageChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle =
                          TextStyle(
                            color = TraomGoldText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                          ),
                        cursorBrush = SolidColor(TraomGold),
                        modifier = Modifier.fillMaxWidth().testTag("estimate_mileage_input"),
                      )
                    }
                    Text(
                      text = selectedFuel.mileageUnit,
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                      color = TraomTextSecondary,
                      maxLines = 1,
                    )
                  }
                }
              }
            }

            // One-Way vs Round-Trip selector + Live Fuel & Total Fuel Summary
            HorizontalDivider(color = TraomBorder.copy(alpha = 0.45f))

            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(
                modifier = Modifier.weight(1.2f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                TripDirectionToggleChip(
                  label = "One-Way Trip",
                  kmText = "$oneWayKm km",
                  selected = !isRoundTrip,
                  onClick = { onToggleRoundTrip(false) },
                  testTag = "estimate_fuel_one_way",
                )
                TripDirectionToggleChip(
                  label = "Round Trip",
                  kmText = "${oneWayKm * 2} km",
                  selected = isRoundTrip,
                  onClick = { onToggleRoundTrip(true) },
                  testTag = "estimate_fuel_round_trip",
                )
              }

              Surface(
                color = TraomSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
                modifier = Modifier.weight(0.95f),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Text(
                    text = "FUEL NEEDED",
                    style =
                      MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        letterSpacing = 0.6.sp,
                      ),
                    color = TraomTextSecondary,
                  )
                  Text(
                    text = "${"%.1f".format(fuelSummary.fuelUnits)} ${selectedFuel.unitShort}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = TraomGoldTextBright,
                    maxLines = 1,
                  )
                  if (fuelSummary.vehiclesCount > 1) {
                    val unit = if (selectedTransport == TransportPreference.CAR) "cars" else "bikes"
                    Text(
                      text = "${fuelSummary.vehiclesCount} $unit",
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                      color = TraomGold,
                    )
                  }
                }
              }
            }

            // Bottom Golden Total Fuel Summary Strip
            val totalFuelInCurrency = fuelSummary.totalCostInr / fxDivisor
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(
                    Brush.horizontalGradient(
                      colors = listOf(TraomGoldTintBgDeep, TraomGoldTintBg, TraomGoldTintBgDeep)
                    )
                  )
                  .padding(horizontal = 12.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Total Fuel = ${formatCurrency(totalFuelInCurrency, currency)}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TraomGoldHighlight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      // Sub-Panel: IRCTC Train Classes + Editable 1-Way Ticket + Live AI Check
      AnimatedVisibility(visible = hasRouteInputs && selectedTransport == TransportPreference.TRAIN) {
        Surface(
          color = TraomSurfaceInset,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text =
                    if (!hasCustomDistance && routeFares != null && routeFares.railStationLabel.isNotBlank()) {
                      "IRCTC RAIL (${routeFares.railStationLabel})"
                    } else {
                      "IRCTC RAIL (~${effectiveRailKm} km)"
                    },
                  style =
                    MaterialTheme.typography.labelSmall.copy(
                      fontSize = 10.sp,
                      letterSpacing = 0.8.sp,
                      fontWeight = FontWeight.SemiBold,
                    ),
                  color = TraomTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                LiveAiFareMiniChip(
                  isApplied = activeAiFare != null && !hasCustomDistance,
                  isLoading = isFetchingAiFares,
                  onClick = onCheckLiveAiFares,
                )
              }

              activeAiFare?.suggestedTrains?.takeIf { it.isNotBlank() }?.let { trains ->
                Text(
                  text = "Popular trains: $trains",
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomGoldTextMuted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(IrctcTrainClass.entries) { trainClass ->
                  val active = selectedIrctcClass == trainClass
                  val classOneWay =
                    if (!hasCustomDistance && activeAiFare != null) {
                      activeAiFare.trainOneWayForClass(trainClass).takeIf { it > 0 }
                        ?: TravelRoutePricingEngine.computeIrctcTrainFare(
                          railKm = effectiveRailKm,
                          trainClass = trainClass,
                          roundTrip = false,
                          lastMileBusOneWayInr = effectiveLastMileInr,
                          isIsland = isIsland,
                        )
                    } else {
                      TravelRoutePricingEngine.computeIrctcTrainFare(
                        railKm = effectiveRailKm,
                        trainClass = trainClass,
                        roundTrip = false,
                        lastMileBusOneWayInr = effectiveLastMileInr,
                        isIsland = isIsland,
                      )
                    }
                  Surface(
                    onClick = { onSelectIrctcClass(trainClass) },
                    color = if (active) TraomGoldTintBg else TraomSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(if (active) 1.2.dp else 1.dp, if (active) TraomGold else TraomBorder),
                    modifier = Modifier.testTag("budget_irctc_class_${trainClass.code.lowercase()}"),
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                      Text(
                        text = trainClass.code,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (active) TraomGoldTextBright else TraomTextPrimary,
                      )
                      Text(
                        text = if (isRoundTrip) "₹${classOneWay * 2} RT" else "₹$classOneWay/way",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        color = if (active) TraomGold else TraomTextPrimary.copy(alpha = 0.85f),
                      )
                      Text(
                        text = if (isRoundTrip) "₹$classOneWay/way" else "₹${classOneWay * 2} RT",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = TraomTextSecondary.copy(alpha = 0.78f),
                      )
                    }
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                TripDirectionToggleChip(
                  label = "One-Way",
                  kmText = "",
                  selected = !isRoundTrip,
                  onClick = { onToggleRoundTrip(false) },
                  testTag = "estimate_train_one_way",
                  modifier = Modifier.weight(1f),
                )
                TripDirectionToggleChip(
                  label = "Round Trip",
                  kmText = "",
                  selected = isRoundTrip,
                  onClick = { onToggleRoundTrip(true) },
                  testTag = "estimate_train_round_trip",
                  modifier = Modifier.weight(1f),
                )
              }

              SeatFareQuickEditRow(
                label = if (isRoundTrip) "ROUND-TRIP TICKET / SEAT (EDITABLE)" else "1-WAY TICKET / SEAT (EDITABLE)",
                displayHint =
                  if (effectiveLastMileInr > 0) {
                    val railOnly = TravelRoutePricingEngine.computeIrctcRailOnlyFare(effectiveRailKm, selectedIrctcClass)
                    val mult = if (isRoundTrip) 2 else 1
                    "IRCTC ${selectedIrctcClass.code} ₹${railOnly * mult} + Railhead Bus ₹${effectiveLastMileInr * mult}"
                  } else {
                    val dirNote = if (isRoundTrip) "Round-Trip (2 legs)" else "One-Way"
                    "IRCTC ${selectedIrctcClass.label} • $dirNote • incl. GST"
                  },
                fareText = customSeatFareText.ifBlank { effectiveSeatDisplayedInr.toString() },
                onFareChange = onCustomSeatFareChange,
                testTag = "estimate_train_fare_input",
              )
            }

            val perSeatFare = effectiveSeatDisplayedInr / fxDivisor
            val legTag = if (isRoundTrip) "RT" else "1-Way"
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(
                    Brush.horizontalGradient(
                      colors = listOf(TraomGoldTintBgDeep, TraomGoldTintBg, TraomGoldTintBgDeep)
                    )
                  )
                  .padding(horizontal = 12.dp, vertical = 9.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text =
                  "${selectedIrctcClass.irctcBadge} • ${formatCurrency(perSeatFare, currency)} $legTag/seat × $travelers • Total: ${formatCurrency(activeTravelCost, currency)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TraomGoldTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      // Sub-Panel: Bus Coach Types + Editable 1-Way Ticket + Live AI Check
      AnimatedVisibility(visible = hasRouteInputs && selectedTransport == TransportPreference.BUS) {
        Surface(
          color = TraomSurfaceInset,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "BUS COACH (${oneWayKm} km${if (isMountain) " • Hill Route" else ""})",
                  style =
                    MaterialTheme.typography.labelSmall.copy(
                      fontSize = 10.sp,
                      letterSpacing = 0.8.sp,
                      fontWeight = FontWeight.SemiBold,
                    ),
                  color = TraomTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                LiveAiFareMiniChip(
                  isApplied = activeAiFare != null && !hasCustomDistance,
                  isLoading = isFetchingAiFares,
                  onClick = onCheckLiveAiFares,
                )
              }

              activeAiFare?.busOperatorNote?.takeIf { it.isNotBlank() }?.let { operatorNote ->
                Text(
                  text = operatorNote,
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomGoldTextMuted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
              ) {
                BusCoachType.entries.forEach { coach ->
                  val active = selectedBusType == coach
                  val busOneWay =
                    if (!hasCustomDistance && activeAiFare != null) {
                      activeAiFare.busOneWayForType(coach).takeIf { it > 0 }
                        ?: TravelRoutePricingEngine.computeBusFare(
                          roadKm = oneWayKm,
                          coachType = coach,
                          roundTrip = false,
                          isMountainTerrain = isMountain,
                          isIsland = isIsland,
                        )
                    } else {
                      TravelRoutePricingEngine.computeBusFare(
                        roadKm = oneWayKm,
                        coachType = coach,
                        roundTrip = false,
                        isMountainTerrain = isMountain,
                        isIsland = isIsland,
                      )
                    }
                  Surface(
                    onClick = { onSelectBusType(coach) },
                    color = if (active) TraomGoldTintBg else TraomSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(if (active) 1.2.dp else 1.dp, if (active) TraomGold else TraomBorder),
                    modifier = Modifier.weight(1f).testTag("budget_bus_type_${coach.name.lowercase()}"),
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                      Text(
                        text = coach.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (active) TraomGoldTextBright else TraomTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = if (isRoundTrip) "₹${busOneWay * 2} RT" else "₹$busOneWay/way",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        color = if (active) TraomGold else TraomTextPrimary.copy(alpha = 0.85f),
                        maxLines = 1,
                      )
                      Text(
                        text = if (isRoundTrip) "₹$busOneWay/way" else "₹${busOneWay * 2} RT",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = TraomTextSecondary.copy(alpha = 0.78f),
                        maxLines = 1,
                      )
                    }
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                TripDirectionToggleChip(
                  label = "One-Way",
                  kmText = "",
                  selected = !isRoundTrip,
                  onClick = { onToggleRoundTrip(false) },
                  testTag = "estimate_bus_one_way",
                  modifier = Modifier.weight(1f),
                )
                TripDirectionToggleChip(
                  label = "Round Trip",
                  kmText = "",
                  selected = isRoundTrip,
                  onClick = { onToggleRoundTrip(true) },
                  testTag = "estimate_bus_round_trip",
                  modifier = Modifier.weight(1f),
                )
              }

              SeatFareQuickEditRow(
                label = if (isRoundTrip) "ROUND-TRIP BUS FARE / SEAT (EDITABLE)" else "1-WAY BUS FARE / SEAT (EDITABLE)",
                displayHint = "${selectedBusType.description} • ${if (isRoundTrip) "${oneWayKm * 2} km RT" else "$oneWayKm km 1-Way"}",
                fareText = customSeatFareText.ifBlank { effectiveSeatDisplayedInr.toString() },
                onFareChange = onCustomSeatFareChange,
                testTag = "estimate_bus_fare_input",
              )
            }

            val perSeatFare = effectiveSeatDisplayedInr / fxDivisor
            val legTag = if (isRoundTrip) "RT" else "1-Way"
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(
                    Brush.horizontalGradient(
                      colors = listOf(TraomGoldTintBgDeep, TraomGoldTintBg, TraomGoldTintBgDeep)
                    )
                  )
                  .padding(horizontal = 12.dp, vertical = 9.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text =
                  "${selectedBusType.badge} • ${formatCurrency(perSeatFare, currency)} $legTag/seat × $travelers • Total: ${formatCurrency(activeTravelCost, currency)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TraomGoldTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      // Sub-Panel: Live Flight Breakdown + Cabin Class + Round-Trip/One-Way Toggle + Editable Ticket
      AnimatedVisibility(visible = hasRouteInputs && selectedTransport == TransportPreference.FLIGHT) {
        Surface(
          color = TraomSurfaceInset,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${selectedFlightCabin.label.uppercase()} FLIGHT (NEAREST AIRPORTS)",
                  style =
                    MaterialTheme.typography.labelSmall.copy(
                      fontSize = 10.sp,
                      letterSpacing = 0.7.sp,
                      fontWeight = FontWeight.SemiBold,
                    ),
                  color = TraomTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                LiveAiFareMiniChip(
                  isApplied = activeAiFare != null && !hasCustomDistance,
                  isLoading = isFetchingAiFares,
                  onClick = onCheckLiveAiFares,
                )
              }

              // Cabin Class Selector (Economy | Prem Eco | Business)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                FlightCabinClass.entries.forEach { cabin ->
                  val active = selectedFlightCabin == cabin
                  Surface(
                    onClick = { onSelectFlightCabin(cabin) },
                    color = if (active) TraomGoldTintBg else TraomSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(if (active) 1.2.dp else 1.dp, if (active) TraomGold else TraomBorder),
                    modifier =
                      Modifier.weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("estimate_flight_cabin_${cabin.name.lowercase()}"),
                  ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                      Text(
                        text = cabin.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (active) TraomGoldTextBright else TraomTextPrimary,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }

              // One-Way / Round-Trip Direction Toggle
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                TripDirectionToggleChip(
                  label = "One-Way",
                  kmText = formatCurrency(effectiveSeatOneWayInr / fxDivisor, currency),
                  selected = !isRoundTrip,
                  onClick = { onToggleRoundTrip(false) },
                  testTag = "estimate_flight_oneway_chip",
                  modifier = Modifier.weight(1f),
                )
                TripDirectionToggleChip(
                  label = "Round Trip",
                  kmText = formatCurrency((effectiveSeatOneWayInr * 2) / fxDivisor, currency),
                  selected = isRoundTrip,
                  onClick = { onToggleRoundTrip(true) },
                  testTag = "estimate_flight_roundtrip_chip",
                  modifier = Modifier.weight(1f),
                )
              }

              val airportNote =
                activeAiFare?.nearestAirportNote?.takeIf { it.isNotBlank() }
                  ?: routeFares?.flightNote?.takeIf { it.isNotBlank() }
                  ?: "IndiGo / Air India ${selectedFlightCabin.label} estimate"
              Text(
                text = airportNote,
                style = MaterialTheme.typography.labelSmall,
                color = TraomGoldTextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )

              val legLabel = if (isRoundTrip) "ROUND TRIP" else "1-WAY"
              SeatFareQuickEditRow(
                label = "$legLabel FLIGHT FARE / SEAT (EDITABLE)",
                displayHint = "${selectedFlightCabin.label} cabin • live fare per passenger",
                fareText = customSeatFareText.ifBlank { effectiveSeatDisplayedInr.toString() },
                onFareChange = onCustomSeatFareChange,
                testTag = "estimate_flight_fare_input",
              )
            }

            val displayedPerSeat = effectiveSeatDisplayedInr / fxDivisor
            val dirWord = if (isRoundTrip) "RT" else "1-Way"
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(
                    Brush.horizontalGradient(
                      colors = listOf(TraomGoldTintBgDeep, TraomGoldTintBg, TraomGoldTintBgDeep)
                    )
                  )
                  .padding(horizontal = 12.dp, vertical = 9.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text =
                  "${selectedFlightCabin.label} Flight • ${formatCurrency(displayedPerSeat, currency)} $dirWord/seat × $travelers • Total: ${formatCurrency(activeTravelCost, currency)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TraomGoldTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TripDirectionToggleChip(
  label: String,
  kmText: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color = if (selected) TraomGoldTintBg else TraomSurfaceElevated,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(if (selected) 1.2.dp else 1.dp, if (selected) TraomGold else TraomBorder),
    modifier = modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier =
            Modifier.size(12.dp)
              .clip(CircleShape)
              .border(1.5.dp, if (selected) TraomGold else TraomTextSecondary, CircleShape)
              .padding(2.5.dp)
              .clip(CircleShape)
              .background(if (selected) TraomGold else Color.Transparent)
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = if (selected) TraomGoldTextBright else TraomTextPrimary,
          maxLines = 1,
        )
      }
      if (kmText.isNotBlank()) {
        Text(
          text = kmText,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = if (selected) TraomGold else TraomTextSecondary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun SeatFareQuickEditRow(
  label: String,
  displayHint: String,
  fareText: String,
  onFareChange: (String) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.6.sp, fontWeight = FontWeight.SemiBold),
        color = TraomTextSecondary,
      )
      Text(
        text = displayHint,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
        color = TraomTextSecondary.copy(alpha = 0.78f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Surface(
      color = TraomSurfaceElevated,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, TraomBorder),
      modifier = Modifier.width(96.dp).height(38.dp),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "₹",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomGold,
        )
        BasicTextField(
          value = fareText,
          onValueChange = onFareChange,
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          textStyle =
            TextStyle(
              color = TraomGoldText,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.End,
            ),
          cursorBrush = SolidColor(TraomGold),
          modifier = Modifier.weight(1f).testTag(testTag),
        )
      }
    }
  }
}

@Composable
private fun LiveAiFareMiniChip(
  isApplied: Boolean,
  isLoading: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    color = if (isApplied) TraomGreenTintBg else TraomGoldSoft,
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(0.9.dp, if (isApplied) TraomSuccess else TraomGold.copy(alpha = 0.75f)),
    modifier = Modifier.testTag("estimate_inline_ai_fare_chip"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(11.dp),
          strokeWidth = 1.6.dp,
          color = TraomGold,
        )
      }
      Text(
        text =
          when {
            isLoading -> "Checking..."
            isApplied -> "Live AI ✓"
            else -> "Live AI Fare"
          },
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
        color = if (isApplied) TraomSuccess else TraomGold,
        maxLines = 1,
      )
    }
  }
}

@Composable
internal fun EstimatedTripHeroCard(
  totalCost: Double,
  travelCost: Double,
  stayCost: Double,
  foodCost: Double,
  travelers: Int,
  currency: String,
  hasRoute: Boolean = true,
) {
  val heroGradient =
    Brush.verticalGradient(
      colors = listOf(TraomHeroGoldStart, TraomHeroGoldMid, TraomHeroGoldEnd)
    )

  Surface(
    color = Color.Transparent,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.2.dp, TraomGold.copy(alpha = 0.8f)),
    modifier = Modifier.fillMaxWidth().testTag("estimate_hero_card"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(heroGradient)
          .padding(horizontal = 18.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "ESTIMATED TRIP AMOUNT",
        style =
          MaterialTheme.typography.labelMedium.copy(
            letterSpacing = 1.6.sp,
            fontWeight = FontWeight.SemiBold,
          ),
        color = TraomGoldText,
      )

      Text(
        text = formatCurrency(totalCost, currency),
        style =
          MaterialTheme.typography.displaySmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
          ),
        color = TraomGoldHighlight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag("estimate_hero_total"),
      )

      Text(
        text =
          if (!hasRoute && totalCost <= 0.0) {
            "Enter Origin & Destination above for live AI trip pricing"
          } else {
            "Travel: ${formatCurrency(travelCost, currency)} • Stay: ${formatCurrency(stayCost, currency)} • Food: ${formatCurrency(foodCost, currency)}"
          },
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = TraomMutedTextAlt,
        textAlign = TextAlign.Center,
      )

      if (travelers > 1 && totalCost > 0.0) {
        Text(
          text = "Per Person: ${formatCurrency(totalCost / travelers, currency)}",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = TraomGold,
        )
      }
    }
  }
}

@Composable
internal fun SavedEstimateItemCard(
  estimate: BudgetEstimate,
  onSelect: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    onClick = onSelect,
    color = TraomSurface,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, TraomBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = estimate.destination,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${estimate.days} ${if (estimate.days == 1) "Day" else "Days"} • ${estimate.travelersCount} ${if (estimate.travelersCount == 1) "Guest" else "Guests"}",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = formatCurrency(estimate.totalCost, estimate.currency),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomGold,
          )
          Text(
            text = "${formatCurrency(estimate.perPersonCost, estimate.currency)}/guest",
            style = MaterialTheme.typography.labelSmall,
            color = TraomTextSecondary,
          )
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Delete saved estimate",
            tint = TraomError,
          )
        }
      }
    }
  }
}

@Composable
internal fun TripEstimateBottomBar(
  selectedTab: Int,
  savedCount: Int,
  onSelectEstimator: () -> Unit,
  onSelectSaved: () -> Unit,
  onOpenExplore: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().background(TraomBackground).navigationBarsPadding()
  ) {
    HorizontalDivider(color = TraomBorder.copy(alpha = 0.55f))
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      BottomNavTabItem(
        label = "Estimator",
        icon = if (selectedTab == 0) Icons.Filled.Calculate else Icons.Outlined.Calculate,
        selected = selectedTab == 0,
        onClick = onSelectEstimator,
        testTag = "estimate_tab_estimator",
        modifier = Modifier.weight(1f),
      )
      BottomNavTabItem(
        label = if (savedCount > 0) "Saved ($savedCount)" else "Saved",
        icon = if (selectedTab == 1) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
        selected = selectedTab == 1,
        onClick = onSelectSaved,
        testTag = "estimate_tab_saved",
        modifier = Modifier.weight(1f),
      )
      BottomNavTabItem(
        label = "Explore",
        icon = if (selectedTab == 2) Icons.Filled.Public else Icons.Outlined.Public,
        selected = false,
        onClick = onOpenExplore,
        testTag = "estimate_tab_explore",
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun BottomNavTabItem(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val tint = if (selected) TraomGold else TraomTextSecondary
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .padding(vertical = 4.dp)
        .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = tint,
      modifier = Modifier.size(22.dp),
    )
    Text(
      text = label,
      style =
        MaterialTheme.typography.labelSmall.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        ),
      color = tint,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
