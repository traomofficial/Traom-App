package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TravelerBadge
import com.example.data.model.UserFollow
import com.example.data.model.filterInvitableFollowers
import com.example.data.model.formatTripCalendarDateLabel
import com.example.data.model.localTodayAsUtcMidnightMillis
import com.example.data.model.validateNewTripDates
import com.example.util.autoCapitalizeFirstLetter
import com.example.ui.components.CirclePhotoPositionDialog
import com.example.ui.components.TraomAvatarBadge
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomPrimaryButton
import com.example.ui.components.TraomTextField
import com.example.ui.components.TraomTopBar
import com.example.ui.components.decodeBitmapFromUri
import com.example.ui.components.rememberBase64ImageBitmap
import com.example.ui.components.traomResponsiveScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
import java.util.Calendar

private fun formatUtcDateLabel(millis: Long): String = formatTripCalendarDateLabel(millis)

private fun shortPlaceLabel(rawDestination: String): String {
  val trimmed = rawDestination.trim()
  if (trimmed.isBlank()) return ""
  val firstPart =
    trimmed
      .substringBefore(",")
      .substringBefore(" &")
      .substringBefore(" -")
      .trim()
  val words = firstPart.split(Regex("\\s+")).filter { it.isNotBlank() }
  val suffixStripWords =
    setOf(
      "beaches", "ghats", "aarti", "gondola", "glaciers", "valley", "ridge",
      "lake", "island", "islands", "coast", "mahakaleshwar", "tea", "falls",
      "forts", "palaces", "caves", "temple", "safari", "national", "park",
      "nightlife",
    )
  return when {
    words.size >= 2 && words[1].lowercase() in suffixStripWords -> words[0]
    words.size > 2 -> words.take(2).joinToString(" ")
    else -> firstPart
  }.ifBlank { trimmed }
}

internal data class AutoEstimateValidationResult(
  val isValid: Boolean,
  val missingFields: List<String> = emptyList(),
  val errorMessage: String? = null,
)

internal fun validateAutoEstimateInputs(
  groupName: String,
  destination: String,
  calendarDatesSelected: Boolean,
): AutoEstimateValidationResult {
  val missing = buildList {
    if (groupName.trim().isEmpty()) add("Group Name")
    if (destination.trim().isEmpty()) add("Destination")
    if (!calendarDatesSelected) add("Calendar Dates")
  }
  return if (missing.isEmpty()) {
    AutoEstimateValidationResult(isValid = true)
  } else {
    AutoEstimateValidationResult(
      isValid = false,
      missingFields = missing,
      errorMessage = "Please select/enter ${missing.joinToString(", ")} before Auto-Estimate.",
    )
  }
}

internal fun inferVibeForDestination(destination: String, explicitVibe: String): String {
  if (explicitVibe in listOf("mountains", "coast", "city", "adventure")) return explicitVibe
  val q = destination.trim().lowercase()
  if (q.isNotBlank()) {
    val cityKeywords = listOf(
      "delhi", "new delhi", "mumbai", "bangalore", "bengaluru", "hyderabad", "chennai",
      "kolkata", "pune", "ahmedabad", "lucknow", "ayodhya", "mathura", "vrindavan",
      "varanasi", "banaras", "kashi", "agra", "jaipur", "udaipur", "jodhpur", "jaisalmer",
      "amritsar", "mysore", "mysuru", "ujjain", "bodh gaya", "pushkar", "chandigarh",
    )
    val coastKeywords = listOf(
      "goa", "gokarna", "varkala", "kovalam", "alleppey", "alappuzha", "kochi",
      "pondicherry", "puducherry", "andaman", "havelock", "lakshadweep", "agatti",
      "diu", "alibaug", "puri", "karwar", "kanyakumari", "rameswaram", "dhanushkodi",
    )
    val mountainKeywords = listOf(
      "leh", "ladakh", "ladhak", "manali", "shimla", "spiti", "kasol", "srinagar",
      "gulmarg", "pahalgam", "mussoorie", "nainital", "munnar", "ooty", "darjeeling",
      "gangtok", "tawang", "shillong", "coorg", "kodaikanal", "bir", "auli", "chopta",
    )
    when {
      cityKeywords.any { q.contains(it) } -> return "city"
      coastKeywords.any { q.contains(it) } -> return "coast"
      mountainKeywords.any { q.contains(it) } -> return "mountains"
    }
  }
  val matched = OnlineDestinationPriceCache.findDestinationMatch(destination)
  return when (matched?.category) {
    "Coast" -> "coast"
    "Mountains" -> "mountains"
    "Adventure", "Wildlife", "Offbeat" -> "adventure"
    "Heritage", "Spiritual" -> "city"
    else -> when (matched?.coverKey) {
      "coast" -> "coast"
      "hero" -> "city"
      else -> "mountains"
    }
  }
}

private fun buildSuggestedTripNames(destination: String, vibe: String): List<String> {
  val place = shortPlaceLabel(destination)
  if (place.isBlank()) return emptyList()
  return when (vibe.lowercase()) {
    "coast" ->
      listOf(
        "$place Coastal Escape",
        "$place Beach Crew",
        "$place Sunset Squad",
        "$place Weekend Trip",
      )
    "mountains" ->
      listOf(
        "$place Mountain Crew",
        "$place Peaks & Chill",
        "$place Road Trip",
        "$place Explorers",
      )
    "adventure" ->
      listOf(
        "$place Adventure Squad",
        "$place Trail Riders",
        "$place Expedition",
        "$place Crew Trip",
      )
    else ->
      listOf(
        "$place Trip Crew",
        "$place Weekend Escape",
        "$place City Explorers",
        "$place Squad Trip",
      )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateGroupScreen(
  currentUserId: String,
  travelers: List<TravelerBadge>,
  onBack: () -> Unit,
  onCreateTrip: (
    name: String,
    destination: String,
    startDate: String,
    endDate: String,
    tripType: String,
    currency: String,
    coverKey: String,
    selectedMemberUids: List<String>,
    shareLiveLocation: Boolean,
    adminOnlyChat: Boolean,
    estimatedBudget: Double,
    photoBase64: String,
    pinnedItinerarySteps: List<String>,
  ) -> Unit,
  modifier: Modifier = Modifier,
  initialDestination: String = "",
  initialBudget: Double = 0.0,
  initialCurrency: String = "INR",
  initialDays: Int = 0,
  initialVibe: String = "",
  attachedItinerarySteps: List<String> = emptyList(),
  onOpenBudgetEstimator: (String) -> Unit = {},
  isCreating: Boolean = false,
  createErrorMessage: String? = null,
  onClearCreateError: () -> Unit = {},
  myFollowers: List<UserFollow> = emptyList(),
  blockedUids: Set<String> = emptySet(),
  onOpenTravelCircle: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val resolvedInitialVibe = remember(initialDestination, initialVibe) {
    inferVibeForDestination(initialDestination, initialVibe)
  }
  val resolvedInitialDays = if (initialDays in 1..30) initialDays else 5

  var includeAttachedItinerary by remember(initialDestination, attachedItinerarySteps) {
    mutableStateOf(attachedItinerarySteps.isNotEmpty())
  }
  var groupPhotoBase64 by remember { mutableStateOf("") }
  var pendingGroupDpBitmap by remember { mutableStateOf<Bitmap?>(null) }
  val groupPhotoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          val decoded =
            withContext(Dispatchers.IO) {
              decodeBitmapFromUri(context, uri, targetMaxDim = 1200)
            }
          if (decoded != null) {
            pendingGroupDpBitmap = decoded
          } else {
            Toast.makeText(
              context,
              "Couldn't load that image — try another photo",
              Toast.LENGTH_SHORT,
            ).show()
          }
        }
      }
    }

  pendingGroupDpBitmap?.let { dpBitmap ->
    CirclePhotoPositionDialog(
      sourceBitmap = dpBitmap,
      title = "Position Group Photo",
      subtitle = "Drag or pinch to frame your group DP",
      saveLabel = "Set Group DP",
      onDismiss = { pendingGroupDpBitmap = null },
      onChangePhoto = {
        pendingGroupDpBitmap = null
        groupPhotoPickerLauncher.launch(
          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
      },
      onSaveEncodedPhoto = { encoded ->
        pendingGroupDpBitmap = null
        groupPhotoBase64 = encoded
      },
    )
  }

  var groupName by remember(initialDestination) { mutableStateOf("") }
  var destination by remember(initialDestination) {
    mutableStateOf(autoCapitalizeFirstLetter(initialDestination))
  }
  val todayUtcMillis = remember { localTodayAsUtcMidnightMillis() }
  val currentLocalYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
  var selectedStartMillis by remember(initialDestination) { mutableStateOf(todayUtcMillis) }
  var selectedEndMillis by remember(initialDestination, resolvedInitialDays) {
    mutableStateOf(todayUtcMillis + (resolvedInitialDays - 1).coerceAtLeast(1) * 86_400_000L)
  }
  var startDate by remember(initialDestination) { mutableStateOf(formatUtcDateLabel(todayUtcMillis)) }
  var endDate by remember(initialDestination, resolvedInitialDays) {
    mutableStateOf(formatUtcDateLabel(todayUtcMillis + (resolvedInitialDays - 1).coerceAtLeast(1) * 86_400_000L))
  }
  var dateValidationError by remember { mutableStateOf<String?>(null) }
  var tripDaysCount by remember(resolvedInitialDays) { mutableStateOf(resolvedInitialDays) }
  var calendarDatesSelected by remember(initialDestination, initialDays) {
    mutableStateOf(initialDestination.isNotBlank() && initialDays > 0)
  }
  var showCalendarDialog by remember { mutableStateOf(false) }
  var selectedType by remember(resolvedInitialVibe) { mutableStateOf(resolvedInitialVibe) }
  val selectedCurrency = remember(initialCurrency) {
    if (initialCurrency in listOf("INR", "USD", "EUR")) initialCurrency else "INR"
  }
  var searchQuery by remember { mutableStateOf("") }
  var selectedMembers by remember { mutableStateOf(setOf<String>()) }
  var shareLiveLocation by remember { mutableStateOf(true) }
  var adminOnlyChat by remember { mutableStateOf(false) }
  val totalFollowersCount =
    remember(currentUserId, myFollowers, travelers, blockedUids) {
      filterInvitableFollowers(
        currentUserId = currentUserId,
        myFollowers = myFollowers,
        travelers = travelers,
        blockedUids = blockedUids,
      ).size
    }
  val otherTravelers =
    remember(currentUserId, myFollowers, travelers, blockedUids, searchQuery) {
      filterInvitableFollowers(
        currentUserId = currentUserId,
        myFollowers = myFollowers,
        travelers = travelers,
        blockedUids = blockedUids,
        query = searchQuery,
      )
    }

  val totalMembersCount = 1 + selectedMembers.size
  val isFormValid = groupName.trim().isNotEmpty() && destination.trim().isNotEmpty()

  Column(
    modifier = modifier.fillMaxSize().statusBarsPadding().imePadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      TraomTopBar(
      title = "New Group",
      subtitle = "Create trip crew & settings",
      onBack = onBack,
      trailing = {
        Surface(
          color = TraomGoldSoft,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, TraomGold),
        ) {
          Text(
            text = "$totalMembersCount Crew",
            style = MaterialTheme.typography.labelMedium,
            color = TraomGold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      },
    )

    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Group Identity Card
      item(key = "create_group_identity", contentType = "form_card") {
        val groupPhotoBitmap = rememberBase64ImageBitmap(groupPhotoBase64.takeIf { it.isNotBlank() }, targetMaxDimPx = 256)
        TraomCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(72.dp)
                .clickable {
                  groupPhotoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                }
                .testTag("create_group_photo_picker"),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .border(2.dp, if (groupPhotoBitmap != null) TraomGold else TraomBorder, CircleShape)
                  .padding(2.dp)
                  .clip(CircleShape)
                  .background(if (groupPhotoBitmap != null) TraomGoldSoft else TraomSurfaceElevated),
              contentAlignment = Alignment.Center,
            ) {
              if (groupPhotoBitmap != null) {
                Image(
                  bitmap = groupPhotoBitmap,
                  contentDescription = "Selected group profile photo",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.AddAPhoto,
                  contentDescription = "Add group profile photo",
                  tint = TraomGold,
                  modifier = Modifier.size(28.dp),
                )
              }
            }
            Box(
              modifier =
                Modifier.align(Alignment.BottomEnd)
                  .size(24.dp)
                  .border(1.5.dp, TraomBackground, CircleShape)
                  .clip(CircleShape)
                  .background(TraomGold),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = null,
                tint = TraomOnGold,
                modifier = Modifier.size(13.dp),
              )
            }
          }

          TraomTextField(
            value = groupName,
            onValueChange = {
              groupName = autoCapitalizeFirstLetter(it)
            },
            label = "Group / Trip Name",
            placeholder = "e.g., Goa Coastal Escape",
            leadingIcon = Icons.Filled.Group,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.weight(1f),
            testTag = "create_group_name_input",
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = if (groupPhotoBitmap != null) "Group profile photo selected" else "No photo set • Tap camera icon to add (optional)",
            style = MaterialTheme.typography.labelSmall,
            color = if (groupPhotoBitmap != null) TraomGold else TraomTextSecondary,
          )
          if (groupPhotoBitmap != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Surface(
                onClick = {
                  groupPhotoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                color = TraomGoldSoft,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.8.dp, TraomGold),
              ) {
                Text(
                  text = "Change",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = TraomGold,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
              }
              Surface(
                onClick = { groupPhotoBase64 = "" },
                color = TraomSurfaceElevated,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.8.dp, TraomBorder),
                modifier = Modifier.testTag("create_group_photo_remove"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(Icons.Filled.Close, contentDescription = "Remove photo", tint = TraomTextSecondary, modifier = Modifier.size(12.dp))
                  Text("Remove", style = MaterialTheme.typography.labelSmall, color = TraomTextSecondary)
                }
              }
            }
          }
        }
        }
      }

      // Destination & Dates Card
      item(key = "create_group_destination", contentType = "form_card") {
        TraomCard(modifier = Modifier.fillMaxWidth()) {
        TraomTextField(
          value = destination,
          onValueChange = { newDest ->
            val formatted = autoCapitalizeFirstLetter(newDest)
            destination = formatted
            if (formatted.isNotBlank()) {
              selectedType = inferVibeForDestination(formatted, "")
            }
          },
          label = "Destination",
          placeholder = "e.g., Leh, Ladakh",
          leadingIcon = Icons.Filled.LocationOn,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          testTag = "create_group_destination_input",
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Trip Dates (Tap to open Calendar)",
          style = MaterialTheme.typography.labelMedium,
          color = TraomTextSecondary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          onClick = { showCalendarDialog = true },
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth().testTag("create_group_date_picker_button"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                imageVector = Icons.Filled.DateRange,
                contentDescription = "Open calendar chart",
                tint = TraomGold,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = if (calendarDatesSelected) "$startDate  –  $endDate" else "Select dates on Calendar",
                  style = MaterialTheme.typography.titleMedium,
                  color = if (calendarDatesSelected) TraomTextPrimary else TraomGold,
                )
                Text(
                  text =
                    if (calendarDatesSelected) "$tripDaysCount days selected • Tap to change"
                    else "Tap to pick start & end dates",
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomTextSecondary,
                )
              }
            }
            Surface(
              color = TraomGoldSoft,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, TraomGold),
            ) {
              Text(
                text = "Calendar",
                style = MaterialTheme.typography.labelSmall,
                color = TraomGold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
        if (!dateValidationError.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = dateValidationError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = TraomError,
            modifier = Modifier.testTag("create_group_date_error"),
          )
        }
        }
      }

      // Members Picker (Safety Invites — Followers Only)
      item(key = "create_group_members_card", contentType = "members_card") {
        TraomCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Send Safety Invites",
                style = MaterialTheme.typography.titleMedium,
                color = TraomTextPrimary,
              )
              Text(
                text = "Your Followers ($totalFollowersCount)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
            }
            OutlinedButton(
              onClick = onOpenTravelCircle,
              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier.height(36.dp).testTag("create_group_find_friends_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.PersonAdd,
                contentDescription = null,
                tint = TraomGold,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Find Friends",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Only travelers who follow you can be invited directly here — so finding your friends is fast and private. You can also share the trip code anytime.",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
          if (totalFollowersCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            TraomTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              label = "",
              placeholder = "Search followers by name or ID (TBB-01)...",
              leadingIcon = Icons.Filled.Search,
              testTag = "create_group_search_members",
            )
          }
          if (otherTravelers.isEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text =
                if (totalFollowersCount == 0) {
                  "No followers yet. Ask friends to follow you on TRAOM, or create this group now and share the Trip Invite Code!"
                } else {
                  "No follower matched \"$searchQuery\"."
                },
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
          }
        }
      }

      if (otherTravelers.isNotEmpty()) {
        items(
          items = otherTravelers,
          key = { "picker_${it.uid.ifBlank { it.id }}" },
          contentType = { "traveler_picker_row" },
        ) { traveler ->
          val candidateUid = traveler.uid.ifBlank { traveler.id }.trim()
          val checked = candidateUid in selectedMembers
          Surface(
            onClick = {
              selectedMembers =
                if (checked) selectedMembers - candidateUid else selectedMembers + candidateUid
            },
            color = if (checked) TraomGoldSoft.copy(alpha = 0.25f) else TraomSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (checked) TraomGold else TraomBorder),
            modifier = Modifier.fillMaxWidth().testTag("member_pick_$candidateUid"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TraomAvatarBadge(
                initials = traveler.avatarInitials,
                size = 40.dp,
                highlighted = checked,
                photoBase64 = traveler.photoBase64,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = traveler.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  val badgeId = traveler.traomId.trim()
                  if (badgeId.isNotBlank()) {
                    Surface(
                      color = TraomGoldSoft,
                      shape = RoundedCornerShape(999.dp),
                      border = BorderStroke(0.7.dp, TraomGold.copy(alpha = 0.6f)),
                    ) {
                      Text(
                        text = badgeId,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TraomGold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
                Text(
                  text = traveler.status,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TraomTextSecondary,
                )
              }
              Box(
                modifier =
                  Modifier.size(26.dp)
                    .background(if (checked) TraomGold else TraomSurfaceElevated, CircleShape)
                    .border(1.5.dp, if (checked) TraomGold else TraomBorder, CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                if (checked) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = TraomOnGold,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Group Settings Card
      item(key = "create_group_settings", contentType = "settings_card") {
        TraomCard(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "Group Settings",
          style = MaterialTheme.typography.titleMedium,
          color = TraomTextPrimary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Live Location & Alerts", style = MaterialTheme.typography.bodyLarge, color = TraomTextPrimary)
            Text(
              "Permanently enabled for active trips so crew stays updated without interruption",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Surface(
            color = TraomSuccess.copy(alpha = 0.16f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, TraomSuccess.copy(alpha = 0.65f)),
            modifier = Modifier.testTag("create_group_live_location_permanent_badge"),
          ) {
            Text(
              text = "ALWAYS ON",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = TraomSuccess,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Only Admins Can Message", style = MaterialTheme.typography.bodyLarge, color = TraomTextPrimary)
            Text(
              "Restrict chat posting to trip creator",
              style = MaterialTheme.typography.bodyMedium,
              color = TraomTextSecondary,
            )
          }
          Switch(
            checked = adminOnlyChat,
            onCheckedChange = { adminOnlyChat = it },
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = TraomOnGold,
                checkedTrackColor = TraomGold,
                uncheckedThumbColor = TraomTextSecondary,
                uncheckedTrackColor = TraomSurfaceElevated,
              ),
          )
        }
        }
      }

      if (attachedItinerarySteps.isNotEmpty()) {
        item(key = "create_group_attached_itinerary", contentType = "attached_itinerary_card") {
          Surface(
            color = if (includeAttachedItinerary) TraomGoldSoft.copy(alpha = 0.45f) else TraomSurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, if (includeAttachedItinerary) TraomGold else TraomBorder),
            modifier = Modifier.fillMaxWidth().testTag("create_group_attached_itinerary_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Route,
                contentDescription = null,
                tint = if (includeAttachedItinerary) TraomGold else TraomTextSecondary,
                modifier = Modifier.size(20.dp),
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text =
                    if (includeAttachedItinerary) {
                      "${attachedItinerarySteps.size}-Day Itinerary Attached"
                    } else {
                      "Itinerary Detached (${attachedItinerarySteps.size} days)"
                    },
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (includeAttachedItinerary) TraomGold else TraomTextPrimary,
                )
                Text(
                  text =
                    if (includeAttachedItinerary) {
                      attachedItinerarySteps.firstOrNull().orEmpty()
                    } else {
                      "Tap Re-attach to automatically pin this plan in your new trip chat."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomTextSecondary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              TextButton(
                onClick = { includeAttachedItinerary = !includeAttachedItinerary },
                modifier = Modifier.testTag("toggle_attached_itinerary_button"),
              ) {
                Text(
                  text = if (includeAttachedItinerary) "Remove" else "Attach",
                  color = TraomGold,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      item(key = "create_group_bottom_spacer") {
        Spacer(modifier = Modifier.height(12.dp))
      }
    }

    // FIXED Bottom CTA Bar outside scroll area
    Surface(
      color = TraomSurface,
      border = BorderStroke(1.dp, TraomBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (!createErrorMessage.isNullOrBlank()) {
          Surface(
            color = TraomError.copy(alpha = 0.14f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomError.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth().testTag("create_group_error_banner"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = TraomError,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = createErrorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextPrimary,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
        Button(
          onClick = {
            if (isCreating) return@Button
            onClearCreateError()
            val resolvedStart = startDate.trim().ifBlank { "TBD" }
            val resolvedEnd = endDate.trim().ifBlank { "TBD" }
            val dateError = validateNewTripDates(resolvedStart, resolvedEnd)
            if (dateError != null) {
              dateValidationError = dateError
              Toast.makeText(context, dateError, Toast.LENGTH_SHORT).show()
              return@Button
            }
            dateValidationError = null
            val coverKey =
              when (selectedType) {
                "coast" -> "coast"
                "city" -> "hero"
                else -> "mountains"
              }
            onCreateTrip(
              groupName.trim(),
              destination.trim(),
              resolvedStart,
              resolvedEnd,
              selectedType,
              selectedCurrency,
              coverKey,
              selectedMembers.toList(),
              shareLiveLocation,
              adminOnlyChat,
              initialBudget.coerceAtLeast(0.0),
              groupPhotoBase64,
              if (includeAttachedItinerary) attachedItinerarySteps else emptyList(),
            )
          },
          enabled = isFormValid && !isCreating,
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("create_group_submit_button"),
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = TraomGold,
              contentColor = TraomOnGold,
              disabledContainerColor = TraomGold.copy(alpha = 0.32f),
              disabledContentColor = TraomTextSecondary,
            ),
        ) {
          if (isCreating) {
            CircularProgressIndicator(
              color = TraomOnGold,
              strokeWidth = 2.2.dp,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text =
                if (selectedMembers.isNotEmpty()) {
                  "Creating & Sending Invites..."
                } else {
                  "Creating Group..."
                },
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
          } else {
            Text(
              text =
                if (selectedMembers.isNotEmpty()) {
                  "Create Group & Invite (${selectedMembers.size})"
                } else {
                  "Create Group"
                },
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }
    }
  }

  if (showCalendarDialog) {
    val safeStartInit = selectedStartMillis.coerceAtLeast(todayUtcMillis)
    val safeEndInit = selectedEndMillis.coerceAtLeast(safeStartInit)
    val dateRangeState = rememberDateRangePickerState(
      initialSelectedStartDateMillis = safeStartInit,
      initialSelectedEndDateMillis = safeEndInit,
      yearRange = currentLocalYear..(currentLocalYear + 5),
      selectableDates =
        object : SelectableDates {
          override fun isSelectableDate(utcTimeMillis: Long): Boolean {
            return utcTimeMillis >= todayUtcMillis
          }

          override fun isSelectableYear(year: Int): Boolean {
            return year >= currentLocalYear
          }
        },
    )
    val pickedStart = dateRangeState.selectedStartDateMillis
    val pickedEnd = dateRangeState.selectedEndDateMillis ?: pickedStart
    val isPickedRangeValid =
      pickedStart != null &&
        pickedStart >= todayUtcMillis &&
        pickedEnd != null &&
        pickedEnd >= pickedStart
    DatePickerDialog(
      onDismissRequest = { showCalendarDialog = false },
      colors = DatePickerDefaults.colors(containerColor = TraomSurface),
      confirmButton = {
        TextButton(
          enabled = isPickedRangeValid,
          onClick = {
            if (pickedStart != null && pickedEnd != null && isPickedRangeValid) {
              selectedStartMillis = pickedStart
              selectedEndMillis = pickedEnd
              startDate = formatUtcDateLabel(pickedStart)
              endDate = formatUtcDateLabel(pickedEnd)
              tripDaysCount = (((pickedEnd - pickedStart) / 86_400_000L).toInt() + 1).coerceIn(1, 365)
              calendarDatesSelected = true
              dateValidationError = null
              showCalendarDialog = false
            }
          },
          colors = ButtonDefaults.textButtonColors(contentColor = TraomGold),
        ) {
          Text("Apply Dates", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showCalendarDialog = false }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    ) {
      DateRangePicker(
        state = dateRangeState,
        title = {
          Column(modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)) {
            Text(
              text = "Select Trip Calendar Dates",
              style = MaterialTheme.typography.titleMedium,
              color = TraomTextPrimary,
            )
            Text(
              text = "Past dates are disabled • Pick today or upcoming dates",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
          }
        },
        colors =
          DatePickerDefaults.colors(
            containerColor = TraomSurface,
            titleContentColor = TraomTextPrimary,
            headlineContentColor = TraomGold,
            weekdayContentColor = TraomTextSecondary,
            subheadContentColor = TraomGold,
            yearContentColor = TraomTextPrimary,
            currentYearContentColor = TraomGold,
            selectedYearContentColor = TraomOnGold,
            selectedYearContainerColor = TraomGold,
            dayContentColor = TraomTextPrimary,
            disabledDayContentColor = TraomTextSecondary.copy(alpha = 0.4f),
            selectedDayContentColor = TraomOnGold,
            selectedDayContainerColor = TraomGold,
            todayContentColor = TraomGold,
            todayDateBorderColor = TraomGold,
            dayInSelectionRangeContentColor = TraomTextPrimary,
            dayInSelectionRangeContainerColor = TraomGoldSoft,
          ),
      )
    }
  }
}
