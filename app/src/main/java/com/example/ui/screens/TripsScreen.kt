package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.PendingTripInvite
import com.example.data.model.Trip
import com.example.data.model.TripInvite
import com.example.data.model.TripSchedulePhase
import com.example.data.model.daysUntilStart
import com.example.data.model.isAdmin
import com.example.data.model.isPastEndDate
import com.example.data.model.overdueBadgeLabel
import com.example.data.model.schedulePhase
import com.example.data.model.upcomingBadgeLabel
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import com.example.ui.components.ExtendTripDatesDialog
import com.example.ui.components.OverdueTripAlertBanner
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomEmptyState
import com.example.ui.components.TraomGroupAvatar
import com.example.ui.components.TraomLiquidAmbientBackdrop
import com.example.ui.components.TraomLiquidGlassChip
import com.example.ui.components.TraomLiquidGlassPanel
import com.example.ui.components.TraomTextField
import com.example.ui.components.TraomTopBar
import com.example.ui.components.TripCoverImage
import com.example.ui.components.formatCurrency
import com.example.ui.components.liquidBoardingPassOverlay
import com.example.ui.components.traomDialogModifier
import com.example.ui.components.traomLiquidBoardingPassShape
import com.example.ui.components.traomResponsiveScreen
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomLiquidGlassBottom
import com.example.ui.theme.TraomLiquidGlassTop
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomLiquidSheenHighlight
import com.example.ui.theme.TraomLiquidSpecularBright
import com.example.ui.theme.TraomLiquidSpecularGold
import com.example.ui.theme.TraomLiquidSpecularMuted
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.theme.TraomWarning
import com.example.ui.viewmodel.UiState

@Composable
fun TripsScreen(
  tripsState: UiState<List<Trip>>,
  onOpenTripDetails: (String) -> Unit,
  onCreateGroup: () -> Unit,
  modifier: Modifier = Modifier,
  pendingInvites: List<PendingTripInvite> = emptyList(),
  onAcceptInvite: (PendingTripInvite) -> Unit = {},
  onDeclineInvite: (PendingTripInvite) -> Unit = {},
  onPreviewInviteCode: (String, (Result<TripInvite>) -> Unit) -> Unit = { _, cb ->
    cb(Result.failure(IllegalStateException("Lookup unavailable")))
  },
  onJoinTripByCode: (String) -> Unit = {},
  currentUserId: String = "",
  onDeleteTrip: (Trip) -> Unit = {},
  initialJoinCode: String = "",
  onConsumeInitialJoinCode: () -> Unit = {},
  onMarkTripCompleted: (Trip) -> Unit = {},
  onExtendTripEndDate: (Trip, String) -> Unit = { _, _ -> },
) {
  var selectedFilter by remember { mutableStateOf("All") }
  var showJoinDialog by remember { mutableStateOf(false) }
  var joinCodeInput by remember { mutableStateOf("") }
  var isLookingUpInvite by remember { mutableStateOf(false) }
  var lookupError by remember { mutableStateOf<String?>(null) }
  var previewedInvite by remember { mutableStateOf<TripInvite?>(null) }
  var tripPendingDelete by remember { mutableStateOf<Trip?>(null) }
  var tripPendingExtend by remember { mutableStateOf<Trip?>(null) }
  val filters = listOf("All", "Active", "Upcoming", "Completed")

  LaunchedEffect(initialJoinCode) {
    val cleanCode = initialJoinCode.trim().uppercase()
    if (cleanCode.length >= 4) {
      onConsumeInitialJoinCode()
      joinCodeInput = cleanCode
      previewedInvite = null
      lookupError = null
      showJoinDialog = true
      isLookingUpInvite = true
      onPreviewInviteCode(cleanCode) { result ->
        isLookingUpInvite = false
        result
          .onSuccess { previewedInvite = it }
          .onFailure { lookupError = it.message ?: "Invalid or expired invite link" }
      }
    }
  }

  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(modifier = modifier.traomResponsiveScreen().fillMaxSize().statusBarsPadding()) {
      TraomTopBar(
        title = "My Trips",
        subtitle = "Your group expeditions",
        trailing = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            TraomLiquidGlassChip(
              label = "Join Code",
              icon = Icons.Filled.Key,
              tint = TraomGold,
              borderAccent = TraomGold,
              fillColor = TraomLiquidPillFill,
              onClick = { showJoinDialog = true },
              modifier = Modifier.heightIn(min = 38.dp).testTag("trips_join_code_button"),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(CircleShape)
                  .background(Brush.verticalGradient(listOf(TraomLiquidGlassTop, TraomLiquidGlassBottom)))
                  .border(1.dp, Brush.linearGradient(listOf(TraomLiquidSpecularGold, TraomLiquidSpecularMuted)), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              IconButton(
                onClick = onCreateGroup,
                modifier = Modifier.fillMaxSize().testTag("trips_add_button"),
              ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "Create Group", tint = TraomGold)
              }
            }
          }
        },
      )

      val allLoadedTrips = (tripsState as? UiState.Success)?.data.orEmpty()
      val activeCount = remember(allLoadedTrips) { allLoadedTrips.count { it.schedulePhase() == TripSchedulePhase.ACTIVE } }
      val upcomingCount = remember(allLoadedTrips) { allLoadedTrips.count { it.schedulePhase() == TripSchedulePhase.UPCOMING } }
      val completedCount = remember(allLoadedTrips) { allLoadedTrips.count { it.schedulePhase() == TripSchedulePhase.COMPLETED } }

      LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filters) { label ->
          val selected = selectedFilter == label
          val chipText =
            when (label) {
              "Active" -> if (activeCount > 0) "Active ($activeCount)" else "Active"
              "Upcoming" -> if (upcomingCount > 0) "Upcoming ($upcomingCount)" else "Upcoming"
              "Completed" -> if (completedCount > 0) "Completed ($completedCount)" else "Completed"
              else -> label
            }
          FilterChip(
            selected = selected,
            onClick = { selectedFilter = label },
            label = { Text(chipText, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
            shape = RoundedCornerShape(999.dp),
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = TraomGold,
                selectedLabelColor = TraomOnGold,
                containerColor = TraomLiquidPillFill,
                labelColor = TraomTextPrimary,
              ),
            border =
              BorderStroke(
                1.dp,
                if (selected) TraomGold else TraomLiquidSpecularBright.copy(alpha = 0.4f),
              ),
            modifier = Modifier.testTag("trips_filter_${label.lowercase()}"),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      when (tripsState) {
        is UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = TraomGold)
          }
        }
        is UiState.Error -> {
          Box(modifier = Modifier.padding(16.dp)) {
            TraomEmptyState(
              icon = Icons.Filled.Luggage,
              title = "Failed to load trips",
              message = tripsState.message,
              actionText = "Create Group",
              onAction = onCreateGroup,
            )
          }
        }
        is UiState.Success -> {
          val activeTrips =
            remember(tripsState.data) {
              tripsState.data.filter { it.schedulePhase() == TripSchedulePhase.ACTIVE }
            }
          val upcomingTrips =
            remember(tripsState.data) {
              tripsState.data
                .filter { it.schedulePhase() == TripSchedulePhase.UPCOMING }
                .sortedBy { it.daysUntilStart() ?: Int.MAX_VALUE }
            }
          val completedTrips =
            remember(tripsState.data) {
              tripsState.data.filter { it.schedulePhase() == TripSchedulePhase.COMPLETED }
            }
          val filtered =
            remember(activeTrips, upcomingTrips, completedTrips, selectedFilter) {
              when (selectedFilter) {
                "Active" -> activeTrips
                "Upcoming" -> upcomingTrips
                "Completed" -> completedTrips
                else -> activeTrips + upcomingTrips + completedTrips
              }
            }
          if (filtered.isEmpty() && pendingInvites.isEmpty()) {
            val (emptyTitle, emptyMessage) =
              when (selectedFilter) {
                "Active" ->
                  "No Active Trips" to
                    "No trip is running today. Check Upcoming trips or create a new group trip."
                "Upcoming" ->
                  "No Upcoming Trips" to
                    "Plan a future trip with start and end dates and it will appear right here."
                "Completed" ->
                  "No Completed Trips" to
                    "Trips you mark as completed will be archived here for your memories."
                else ->
                  "No Trips Found" to
                    "Create a group trip or tap 'Join Code' to enter a friend's TRM invite code."
              }
            Box(modifier = Modifier.padding(16.dp)) {
              TraomEmptyState(
                icon = Icons.Filled.Luggage,
                title = emptyTitle,
                message = emptyMessage,
                actionText = "Create New Trip",
                onAction = onCreateGroup,
              )
            }
          } else {
            LazyColumn(
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              if (pendingInvites.isNotEmpty()) {
                item(key = "trips_pending_invites_header") {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Filled.Security,
                      contentDescription = null,
                      tint = TraomGold,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Pending Invitations (${pendingInvites.size})",
                      style = MaterialTheme.typography.titleMedium,
                      color = TraomGold,
                    )
                  }
                }
                items(pendingInvites, key = { "inv_${it.id}" }) { invite ->
                  TraomLiquidGlassPanel(
                    modifier = Modifier.fillMaxWidth().testTag("trips_pending_invite_${invite.id}"),
                    highlightGoldRim = true,
                  ) {
                    Text(invite.tripName, style = MaterialTheme.typography.titleMedium, color = TraomTextPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = "${invite.destination} • Invited by ${invite.senderName.ifBlank { "Friend" }}",
                      style = MaterialTheme.typography.bodySmall,
                      color = TraomTextSecondary,
                    )
                    if (invite.startDate.isNotBlank()) {
                      Text(
                        text = "${invite.startDate} – ${invite.endDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TraomGold,
                      )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      OutlinedButton(
                        onClick = { onDeclineInvite(invite) },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("trips_decline_invite_${invite.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TraomError),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                      ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Decline", maxLines = 1, overflow = TextOverflow.Ellipsis)
                      }
                      Button(
                        onClick = { onAcceptInvite(invite) },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("trips_accept_invite_${invite.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                      ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Accept", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      }
                    }
                  }
                }
              }

              val overdueActiveTrips = activeTrips.filter { it.isPastEndDate() }
              if ((selectedFilter == "All" || selectedFilter == "Active") && overdueActiveTrips.isNotEmpty()) {
                items(overdueActiveTrips, key = { "trips_overdue_${it.id}" }) { overdueTrip ->
                  OverdueTripAlertBanner(
                    trip = overdueTrip,
                    isAdmin = overdueTrip.isAdmin(currentUserId),
                    onMarkCompleted = { onMarkTripCompleted(overdueTrip) },
                    onExtendDates = { tripPendingExtend = overdueTrip },
                    onOpenTrip = { onOpenTripDetails(overdueTrip.id) },
                  )
                }
              }

              if (selectedFilter == "All") {
                if (activeTrips.isNotEmpty()) {
                  item(key = "section_active_trips") {
                    TripsSectionHeader(
                      title = "Active Trips",
                      count = activeTrips.size,
                      accentColor = TraomSuccess,
                      testTag = "trips_section_active",
                    )
                  }
                  items(activeTrips, key = { it.id }) { trip ->
                    MyTripListCard(
                      trip = trip,
                      currentUserId = currentUserId,
                      onOpenTripDetails = onOpenTripDetails,
                      onRequestDelete = { tripPendingDelete = trip },
                    )
                  }
                }

                if (upcomingTrips.isNotEmpty()) {
                  item(key = "section_upcoming_trips") {
                    TripsSectionHeader(
                      title = "Upcoming Trips",
                      count = upcomingTrips.size,
                      accentColor = TraomGold,
                      testTag = "trips_section_upcoming",
                    )
                  }
                  items(upcomingTrips, key = { it.id }) { trip ->
                    MyTripListCard(
                      trip = trip,
                      currentUserId = currentUserId,
                      onOpenTripDetails = onOpenTripDetails,
                      onRequestDelete = { tripPendingDelete = trip },
                    )
                  }
                }

                if (completedTrips.isNotEmpty()) {
                  item(key = "section_completed_trips") {
                    TripsSectionHeader(
                      title = "Completed Trips",
                      count = completedTrips.size,
                      accentColor = TraomTextSecondary,
                      testTag = "trips_section_completed",
                    )
                  }
                  items(completedTrips, key = { it.id }) { trip ->
                    MyTripListCard(
                      trip = trip,
                      currentUserId = currentUserId,
                      onOpenTripDetails = onOpenTripDetails,
                      onRequestDelete = { tripPendingDelete = trip },
                    )
                  }
                }
              } else {
                items(filtered, key = { it.id }) { trip ->
                  MyTripListCard(
                    trip = trip,
                    currentUserId = currentUserId,
                    onOpenTripDetails = onOpenTripDetails,
                    onRequestDelete = { tripPendingDelete = trip },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  tripPendingDelete?.let { targetTrip ->
    AlertDialog(
      onDismissRequest = { tripPendingDelete = null },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier().testTag("trips_delete_confirm_dialog"),
      containerColor = TraomSurface,
      title = { Text("Delete Group?", color = TraomTextPrimary, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          text = "Permanently delete \"${targetTrip.name}\"? Group chat messages, expenses, wallet history, and invites for this trip will be removed.",
          color = TraomTextSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            val toDelete = targetTrip
            tripPendingDelete = null
            onDeleteTrip(toDelete)
          },
          modifier = Modifier.testTag("trips_delete_confirm_button"),
        ) {
          Text("Delete", color = TraomError, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { tripPendingDelete = null }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }

  if (showJoinDialog) {
    val activePreview = previewedInvite
    AlertDialog(
      onDismissRequest = {
        showJoinDialog = false
        previewedInvite = null
        lookupError = null
      },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      containerColor = TraomSurface,
      title = {
        Text(
          text = if (activePreview == null) "Join Trip via Code" else "Safety Confirmation",
          color = TraomTextPrimary,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (activePreview == null) {
            Text(
              text = "Enter your friend's trip invite code (e.g., TRM8A4C2). You'll preview the trip details safely before joining.",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
            TraomTextField(
              value = joinCodeInput,
              onValueChange = {
                joinCodeInput = it.uppercase().take(12)
                lookupError = null
              },
              label = "Invite Code",
              placeholder = "TRM...",
              leadingIcon = Icons.Filled.Key,
              testTag = "join_trip_code_input",
            )
            if (isLookingUpInvite) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = TraomGold, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Checking invite details...", style = MaterialTheme.typography.bodySmall, color = TraomTextSecondary)
              }
            }
            lookupError?.let { err ->
              Text(err, style = MaterialTheme.typography.bodySmall, color = TraomError)
            }
          } else {
            Surface(
              color = TraomSurfaceElevated,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text(activePreview.tripName, style = MaterialTheme.typography.titleMedium, color = TraomTextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(activePreview.destination, style = MaterialTheme.typography.bodySmall, color = TraomGold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "For safety, confirm you recognize this trip before accepting.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomTextSecondary,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        if (activePreview == null) {
          Button(
            onClick = {
              val clean = joinCodeInput.trim().uppercase()
              if (clean.length >= 4 && !isLookingUpInvite) {
                isLookingUpInvite = true
                lookupError = null
                onPreviewInviteCode(clean) { result ->
                  isLookingUpInvite = false
                  result
                    .onSuccess { previewedInvite = it }
                    .onFailure { lookupError = it.message ?: "Invalid invite code" }
                }
              }
            },
            enabled = joinCodeInput.trim().length >= 4 && !isLookingUpInvite,
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          ) {
            Text("Preview Trip", fontWeight = FontWeight.Bold)
          }
        } else {
          Button(
            onClick = {
              onJoinTripByCode(activePreview.inviteCode)
              joinCodeInput = ""
              previewedInvite = null
              showJoinDialog = false
            },
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          ) {
            Text("Accept & Join", fontWeight = FontWeight.Bold)
          }
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            if (activePreview != null) {
              previewedInvite = null
            } else {
              showJoinDialog = false
              lookupError = null
            }
          }
        ) {
          Text(if (activePreview != null) "Decline" else "Cancel", color = TraomTextSecondary)
        }
      },
    )
  }

  tripPendingExtend?.let { extendingTrip ->
    ExtendTripDatesDialog(
      trip = extendingTrip,
      onDismiss = { tripPendingExtend = null },
      onConfirmExtend = { newEndDate ->
        tripPendingExtend = null
        onExtendTripEndDate(extendingTrip, newEndDate)
      },
    )
  }
}

@Composable
private fun TripsSectionHeader(
  title: String,
  count: Int,
  accentColor: androidx.compose.ui.graphics.Color,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      color = TraomTextPrimary,
    )
    Surface(
      color = accentColor.copy(alpha = 0.14f),
      shape = RoundedCornerShape(999.dp),
      border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
    ) {
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = accentColor,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
      )
    }
  }
}

@Composable
private fun MyTripListCard(
  trip: Trip,
  currentUserId: String,
  onOpenTripDetails: (String) -> Unit,
  onRequestDelete: () -> Unit,
) {
  val phase = trip.schedulePhase()
  val isOverdue = phase == TripSchedulePhase.ACTIVE && trip.isPastEndDate()
  val statusLabel =
    when {
      isOverdue -> trip.overdueBadgeLabel()
      phase == TripSchedulePhase.ACTIVE -> "ACTIVE"
      phase == TripSchedulePhase.UPCOMING -> trip.upcomingBadgeLabel().uppercase()
      else -> "COMPLETED"
    }
  val statusColor =
    when {
      isOverdue -> TraomWarning
      phase == TripSchedulePhase.ACTIVE -> TraomSuccess
      phase == TripSchedulePhase.UPCOMING -> TraomGold
      else -> TraomTextSecondary
    }
  val cardShape = remember { traomLiquidBoardingPassShape(cornerRadius = 24.dp) }
  val rimBrush =
    remember(statusColor, phase) {
      Brush.linearGradient(
        colors =
          listOf(
            TraomLiquidSpecularBright,
            if (phase == TripSchedulePhase.COMPLETED) TraomLiquidSpecularMuted else statusColor.copy(alpha = 0.56f),
            TraomLiquidSpecularMuted,
            statusColor.copy(alpha = 0.30f),
          ),
      )
    }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 186.dp)
        .clip(cardShape)
        .border(BorderStroke(1.dp, rimBrush), cardShape)
        .clickable { onOpenTripDetails(trip.id) }
        .testTag("my_trip_card_${trip.id}"),
  ) {
    TripCoverImage(
      coverKey = trip.coverKey,
      contentDescription = trip.name,
      destination = trip.destination,
      photoBase64 = trip.photoBase64,
      allowAutoFallbackPhoto = false,
      modifier = Modifier.matchParentSize(),
    )
    // Cached liquid glass sheen and top specular glint
    Box(
      modifier =
        Modifier.matchParentSize()
          .liquidBoardingPassOverlay(
            accentColor = statusColor,
            glintColor =
              if (phase == TripSchedulePhase.UPCOMING) TraomLiquidSpecularGold else TraomLiquidSpecularBright,
            cornerRadius = 24.dp,
          ),
    )

    Column(
      modifier = Modifier.fillMaxWidth().heightIn(min = 186.dp).padding(horizontal = 24.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TraomLiquidGlassChip(
          label = statusLabel,
          tint = statusColor,
          borderAccent = statusColor,
          fillColor = statusColor.copy(alpha = 0.16f),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (trip.estimatedBudget > 0.0) {
            TraomLiquidGlassChip(
              label = formatCurrency(trip.estimatedBudget, trip.currency),
              tint = TraomGold,
              borderAccent = TraomGold,
              fillColor = TraomLiquidPillFill,
            )
          }
          if (currentUserId.isNotBlank() && trip.createdBy == currentUserId) {
            Surface(
              onClick = onRequestDelete,
              color = TraomLiquidPillFill,
              shape = CircleShape,
              border = BorderStroke(1.dp, TraomError.copy(alpha = 0.65f)),
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .size(34.dp)
                  .testTag("delete_trip_button_${trip.id}"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.DeleteOutline,
                  contentDescription = "Delete ${trip.name}",
                  tint = TraomError,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Column {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TraomGroupAvatar(
            name = trip.name,
            photoBase64 = trip.photoBase64,
            size = 38.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = trip.name,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${trip.destination} • ${trip.startDate} – ${trip.endDate}",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(TraomLiquidPillFill)
              .border(1.dp, TraomLiquidSpecularMuted, RoundedCornerShape(12.dp))
              .padding(horizontal = 12.dp, vertical = 7.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${trip.memberUids.size} travelers",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TraomTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (trip.inviteCode.isNotBlank()) {
            Text(
              text = "Code ${trip.inviteCode}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = TraomGold,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    }
  }
}
