package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.APP_OWNER_PUBLIC_ALIAS
import com.example.data.model.PendingTripInvite
import com.example.data.model.TravelStory
import com.example.data.model.Trip
import com.example.data.model.TripSchedulePhase
import com.example.data.model.UserProfile
import com.example.data.model.daysUntilStart
import com.example.data.model.isAdmin
import com.example.data.model.isPastEndDate
import com.example.data.model.overdueBadgeLabel
import com.example.data.model.schedulePhase
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import com.example.data.model.upcomingBadgeLabel
import com.example.ui.components.ExtendTripDatesDialog
import com.example.ui.components.LiquidStaggeredReveal
import com.example.ui.theme.LocalTraomIsDark
import com.example.ui.components.OverdueTripAlertBanner
import com.example.ui.components.TraomAvatarBadge
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomEmptyState
import com.example.ui.components.TraomGroupAvatar
import com.example.ui.components.TraomLiquidAmbientBackdrop
import com.example.ui.components.TraomLiquidGlassChip
import com.example.ui.components.TraomLiquidGlassPanel
import com.example.ui.components.TripCoverImage
import com.example.ui.components.formatCurrency
import com.example.ui.components.liquidBoardingPassOverlay
import com.example.ui.components.liquidTopGlint
import com.example.ui.components.rememberBase64ImageBitmap
import com.example.ui.components.rememberSampledDrawableBitmap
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
import com.example.ui.theme.TraomLiquidGoldPillFill
import com.example.ui.theme.TraomLiquidIconWellBottom
import com.example.ui.theme.TraomLiquidIconWellTop
import com.example.ui.theme.TraomLiquidObsidian
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomLiquidRingAmber
import com.example.ui.theme.TraomLiquidRingChampagne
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

private data class TravelToolItem(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val testTag: String,
  val badge: String? = null,
  val onClick: () -> Unit,
)

private enum class PendingTripTool(val label: String) {
  WALLET("Shared Wallet"),
  EXPENSES("Expenses"),
  LOCATION("Live Location"),
  CHAT("Trip Chat"),
}

internal fun filterActiveTripsForHomeTools(trips: List<Trip>): List<Trip> =
  trips.filter { it.status.equals("active", ignoreCase = true) }

@Composable
fun HomeDashboardScreen(
  profileState: UiState<UserProfile?>,
  tripsState: UiState<List<Trip>>,
  travelStories: List<TravelStory>,
  onOpenProfile: () -> Unit,
  onOpenTrips: () -> Unit,
  onOpenTripDetails: (String) -> Unit,
  onCreateGroup: () -> Unit,
  onOpenSharedWallet: (String) -> Unit,
  onOpenExpenses: (String) -> Unit = onOpenSharedWallet,
  onOpenBudgetEstimator: () -> Unit,
  onOpenLiveLocation: (String) -> Unit,
  onOpenExplore: () -> Unit,
  onOpenTripChat: (String) -> Unit,
  onOpenCommunity: () -> Unit,
  onOpenFeedback: () -> Unit,
  onWatchStory: (Int) -> Unit,
  onPublishStory: (
    authorName: String,
    location: String,
    caption: String,
    moodTag: String,
    coverKey: String,
    photoBase64: String,
    musicTitle: String,
    musicArtist: String,
    mediaType: String,
    videoBase64: String,
    localVideoUri: String,
    musicUri: String,
    musicStyle: String,
    musicStartMs: Long,
    muteOriginalAudio: Boolean,
    musicLyricLine: String,
    musicClipDurationMs: Long,
  ) -> Unit,
  modifier: Modifier = Modifier,
  currentUserId: String = "",
  pendingInvites: List<PendingTripInvite> = emptyList(),
  onAcceptInvite: (PendingTripInvite) -> Unit = {},
  onDeclineInvite: (PendingTripInvite) -> Unit = {},
  onOpenAddStory: (() -> Unit)? = null,
  displayNameOverride: String = "",
  onMarkTripCompleted: (Trip) -> Unit = {},
  onExtendTripEndDate: (Trip, String) -> Unit = { _, _ -> },
  unreadNotificationCount: Int = 0,
  onOpenNotifications: () -> Unit = {},
) {
  val profile = (profileState as? UiState.Success)?.data
  val displayName =
    displayNameOverride.ifBlank { profile?.name?.ifBlank { "Traveler" } ?: "Traveler" }
  val initials =
    if (displayNameOverride == APP_OWNER_PUBLIC_ALIAS) {
      "TT"
    } else {
      profile?.avatarInitials ?: "TR"
    }
  val allTrips = (tripsState as? UiState.Success)?.data ?: emptyList()
  val activeTrips = remember(allTrips) { filterActiveTripsForHomeTools(allTrips) }
  val ongoingTrips =
    remember(activeTrips) {
      activeTrips.filter { it.schedulePhase() == TripSchedulePhase.ACTIVE }
    }
  val overdueTrips =
    remember(ongoingTrips) {
      ongoingTrips.filter { it.isPastEndDate() }
    }
  val upcomingTrips =
    remember(activeTrips) {
      activeTrips
        .filter { it.schedulePhase() == TripSchedulePhase.UPCOMING }
        .sortedBy { it.daysUntilStart() ?: Int.MAX_VALUE }
    }
  val orderedToolTrips = remember(ongoingTrips, upcomingTrips) { ongoingTrips + upcomingTrips }
  val hasCompletedTrips = remember(allTrips) { allTrips.any { !it.status.equals("active", ignoreCase = true) } }
  val groupedStories = remember(travelStories) { groupStoriesByAuthor(travelStories) }

  var showAddStoryDialog by remember { mutableStateOf(false) }
  var pendingTripTool by remember { mutableStateOf<PendingTripTool?>(null) }
  var tripPendingExtend by remember { mutableStateOf<Trip?>(null) }
  val openAddStory: () -> Unit = {
    if (onOpenAddStory != null) onOpenAddStory() else showAddStoryDialog = true
  }

  val latestActiveTrips by rememberUpdatedState(orderedToolTrips)
  val latestCreateGroup by rememberUpdatedState(onCreateGroup)
  val latestOpenTrips by rememberUpdatedState(onOpenTrips)
  val latestOpenWallet by rememberUpdatedState(onOpenSharedWallet)
  val latestOpenExpenses by rememberUpdatedState(onOpenExpenses)
  val latestOpenEstimator by rememberUpdatedState(onOpenBudgetEstimator)
  val latestOpenLocation by rememberUpdatedState(onOpenLiveLocation)
  val latestOpenExplore by rememberUpdatedState(onOpenExplore)
  val latestOpenChat by rememberUpdatedState(onOpenTripChat)
  val latestOpenCommunity by rememberUpdatedState(onOpenCommunity)
  val latestOpenFeedback by rememberUpdatedState(onOpenFeedback)

  fun launchTripTool(tool: PendingTripTool) {
    val candidates = latestActiveTrips
    when {
      candidates.size == 1 -> {
        val tripId = candidates.first().id
        when (tool) {
          PendingTripTool.WALLET -> latestOpenWallet(tripId)
          PendingTripTool.EXPENSES -> latestOpenExpenses(tripId)
          PendingTripTool.LOCATION -> latestOpenLocation(tripId)
          PendingTripTool.CHAT -> latestOpenChat(tripId)
        }
      }
      else -> pendingTripTool = tool
    }
  }

  val toolRows =
    remember {
      val tools =
        listOf(
          TravelToolItem(
            title = "Create group",
            subtitle = "Create a new travel group.",
            icon = Icons.Outlined.GroupAdd,
            testTag = "tool_create_group",
            onClick = { latestCreateGroup() },
          ),
          TravelToolItem(
            title = "My trips",
            subtitle = "Manage active and upcoming trips.",
            icon = Icons.Outlined.Luggage,
            testTag = "tool_my_trips",
            onClick = { latestOpenTrips() },
          ),
          TravelToolItem(
            title = "Expenses",
            subtitle = "Track bills, splits and PDF summary.",
            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
            testTag = "tool_expenses",
            onClick = { launchTripTool(PendingTripTool.EXPENSES) },
          ),
          TravelToolItem(
            title = "Shared wallet",
            subtitle = "In-app crew pool and instant pay.",
            icon = Icons.Outlined.AccountBalanceWallet,
            testTag = "tool_shared_wallet",
            badge = "SOON",
            onClick = {
              val targetTripId = latestActiveTrips.firstOrNull()?.id ?: "none"
              latestOpenWallet(targetTripId)
            },
          ),
          TravelToolItem(
            title = "Budget estimator",
            subtitle = "Estimate trip budget and split.",
            icon = Icons.Outlined.Calculate,
            testTag = "tool_budget_estimator",
            onClick = { latestOpenEstimator() },
          ),
          TravelToolItem(
            title = "Live location",
            subtitle = "Share live location with crew.",
            icon = Icons.Outlined.LocationOn,
            testTag = "tool_live_location",
            onClick = { launchTripTool(PendingTripTool.LOCATION) },
          ),
          TravelToolItem(
            title = "Explore",
            subtitle = "Discover hidden destinations.",
            icon = Icons.Outlined.Explore,
            testTag = "tool_explore",
            onClick = { latestOpenExplore() },
          ),
          TravelToolItem(
            title = "Trip chat",
            subtitle = "Private chat for crew members.",
            icon = Icons.AutoMirrored.Outlined.Chat,
            testTag = "tool_trip_chat",
            onClick = { launchTripTool(PendingTripTool.CHAT) },
          ),
          TravelToolItem(
            title = "Community",
            subtitle = "Public travel community and tips.",
            icon = Icons.Outlined.Forum,
            testTag = "tool_community",
            onClick = { latestOpenCommunity() },
          ),
          TravelToolItem(
            title = "Feedback",
            subtitle = "Send suggestions and ratings.",
            icon = Icons.Outlined.StarOutline,
            testTag = "tool_feedback",
            onClick = { latestOpenFeedback() },
          ),
        )
      tools.chunked(2)
    }

  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = modifier.traomResponsiveScreen().fillMaxSize().statusBarsPadding(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
    // Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val logoBitmap = rememberSampledDrawableBitmap(resId = R.drawable.traom_brand_logo, targetMaxDimPx = 192)
          val logoIsDark = LocalTraomIsDark.current
          val logoRim =
            remember(logoIsDark) {
              Brush.linearGradient(
                listOf(TraomLiquidSpecularBright, TraomLiquidSpecularGold, TraomLiquidSpecularMuted)
              )
            }
          val logoBg =
            remember(logoIsDark) {
              Brush.verticalGradient(listOf(TraomLiquidGlassTop, TraomLiquidObsidian))
            }
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(logoBg)
                .border(1.dp, logoRim, RoundedCornerShape(14.dp))
                .padding(2.dp),
            contentAlignment = Alignment.Center,
          ) {
            if (logoBitmap != null) {
              Image(
                bitmap = logoBitmap,
                contentDescription = "TRAOM logo",
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp)),
                contentScale = ContentScale.Fit,
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "TRAOM",
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
            AnimatedRightToLeftTickerText(
              text = "Travel Beyond Boundaries • Welcome • $displayName",
              modifier = Modifier.fillMaxWidth().testTag("home_animated_welcome_ticker"),
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val bellIsDark = LocalTraomIsDark.current
          val bellRim =
            remember(unreadNotificationCount > 0, bellIsDark) {
              Brush.linearGradient(
                if (unreadNotificationCount > 0) {
                  listOf(TraomLiquidSpecularGold, TraomLiquidSpecularBright, TraomLiquidSpecularMuted)
                } else {
                  listOf(TraomLiquidSpecularBright, TraomLiquidSpecularMuted)
                }
              )
            }
          val bellBg =
            remember(bellIsDark) {
              Brush.verticalGradient(listOf(TraomLiquidGlassTop, TraomLiquidGlassBottom))
            }
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(CircleShape)
                .background(bellBg)
                .border(1.dp, bellRim, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            IconButton(
              onClick = onOpenNotifications,
              modifier = Modifier.fillMaxSize().testTag("home_notifications_bell_button"),
            ) {
              Box {
                Icon(
                  imageVector = Icons.Outlined.Notifications,
                  contentDescription = "Open notifications center",
                  tint = TraomGold,
                  modifier = Modifier.size(21.dp),
                )
                if (unreadNotificationCount > 0) {
                  Box(
                    modifier =
                      Modifier.align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(TraomError),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = if (unreadNotificationCount > 9) "9+" else "$unreadNotificationCount",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }
          Box(
            modifier =
              Modifier.clip(CircleShape)
                .clickable(onClick = onOpenProfile)
                .testTag("home_profile_avatar")
          ) {
            TraomAvatarBadge(
              initials = initials,
              size = 44.dp,
              highlighted = true,
              photoBase64 = profile?.photoBase64,
            )
          }
        }
      }
    }

    // Stories section (Public live travel moments shared by travelers)
    item {
      LiquidStaggeredReveal(delayMillis = 40, initialOffsetYDp = 10.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Stories",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TraomTextPrimary,
          )
          Spacer(modifier = Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          item {
            AddStoryCircleItem(
              initials = initials,
              photoBase64 = profile?.photoBase64,
              onClick = openAddStory,
            )
          }
          if (groupedStories.isEmpty()) {
            item {
              TraomLiquidGlassPanel(
                modifier = Modifier.width(236.dp).heightIn(min = 88.dp).testTag("empty_stories_prompt"),
                highlightGoldRim = true,
                onClick = openAddStory,
                contentPadding = PaddingValues(14.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Share Your Story",
                    style = MaterialTheme.typography.labelLarge,
                    color = TraomGold,
                  )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Show every traveler where you're exploring right now.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomTextSecondary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          } else {
            itemsIndexed(
              groupedStories,
              key = { _, group -> group.first().authorId.ifBlank { group.first().id } },
            ) { groupIndex, authorGroup ->
              val latest = authorGroup.last()
              val allSeen =
                currentUserId.isNotBlank() &&
                  authorGroup.all { story -> currentUserId in story.viewedByUids }
              StoryAvatarItem(
                story = latest,
                slideCount = authorGroup.size,
                hasMusic = authorGroup.any { it.musicTitle.isNotBlank() },
                isSeen = allSeen,
                onClick = { onWatchStory(groupIndex) },
              )
            }
          }
        }
        }
      }
    }

    if (pendingInvites.isNotEmpty()) {
      item(key = "home_invites_header", contentType = "section_header") {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Security,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Pending Trip Invites (${pendingInvites.size})",
            style = MaterialTheme.typography.titleMedium,
            color = TraomGold,
          )
        }
      }
      items(
        items = pendingInvites,
        key = { "home_invite_${it.id}" },
        contentType = { "home_pending_invite" },
      ) { invite ->
        TraomLiquidGlassPanel(
          modifier = Modifier.fillMaxWidth().testTag("home_pending_invite_${invite.id}"),
          highlightGoldRim = true,
        ) {
          Text(
            text = invite.tripName,
            style = MaterialTheme.typography.titleMedium,
            color = TraomTextPrimary,
          )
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
              modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("home_decline_invite_${invite.id}"),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, TraomError.copy(alpha = 0.8f)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
              Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Decline", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
              onClick = { onAcceptInvite(invite) },
              modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("home_accept_invite_${invite.id}"),
              shape = RoundedCornerShape(14.dp),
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

    if (overdueTrips.isNotEmpty()) {
      items(
        items = overdueTrips,
        key = { "home_overdue_${it.id}" },
        contentType = { "home_overdue_alert" },
      ) { overdueTrip ->
        OverdueTripAlertBanner(
          trip = overdueTrip,
          isAdmin = overdueTrip.isAdmin(currentUserId),
          onMarkCompleted = { onMarkTripCompleted(overdueTrip) },
          onExtendDates = { tripPendingExtend = overdueTrip },
          onOpenTrip = { onOpenTripDetails(overdueTrip.id) },
        )
      }
    }

    // Active Trips section
    item(key = "home_active_trips", contentType = "active_trips_section") {
      LiquidStaggeredReveal(delayMillis = 100, initialOffsetYDp = 12.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Active trips",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = TraomTextPrimary,
            )
            Text(
              text = "See all",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
              color = TraomGold,
              modifier =
                Modifier.clip(RoundedCornerShape(8.dp))
                  .clickable(onClick = onOpenTrips)
                  .padding(horizontal = 8.dp, vertical = 4.dp)
                  .testTag("see_all_trips"),
            )
          }
          Spacer(modifier = Modifier.height(12.dp))

          when (tripsState) {
            is UiState.Loading -> {
              TraomLiquidGlassPanel(modifier = Modifier.fillMaxWidth()) {
                Box(
                  modifier = Modifier.fillMaxWidth().height(124.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  CircularProgressIndicator(color = TraomGold)
                }
              }
            }
            is UiState.Error -> {
              TraomEmptyState(
                icon = Icons.Filled.Luggage,
                title = "Could not load trips",
                message = tripsState.message,
                actionText = "Create Group Trip",
                onAction = onCreateGroup,
              )
            }
            is UiState.Success -> {
              if (ongoingTrips.isEmpty() && upcomingTrips.isEmpty()) {
                TraomEmptyState(
                  icon = Icons.Filled.Luggage,
                  title = "No Active Trips Yet",
                  message = "Create your first group trip to unlock realtime chat, expense splitting, and live location.",
                  actionText = "Create Group",
                  onAction = onCreateGroup,
                )
              } else if (ongoingTrips.isEmpty()) {
                val nextUpcoming = upcomingTrips.firstOrNull()
                TraomLiquidGlassPanel(
                  modifier = Modifier.fillMaxWidth().testTag("home_no_ongoing_trip_card"),
                  shape = traomLiquidBoardingPassShape(cornerRadius = 24.dp),
                  highlightGoldRim = true,
                  onClick = {
                    if (nextUpcoming != null) onOpenTripDetails(nextUpcoming.id) else onOpenTrips()
                  },
                  contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    TraomLiquidGlassChip(
                      label = nextUpcoming?.upcomingBadgeLabel()?.uppercase() ?: "UPCOMING",
                      tint = TraomGold,
                      borderAccent = TraomGold,
                      fillColor = TraomLiquidGoldPillFill,
                    )
                    TraomLiquidGlassChip(
                      label = if (upcomingTrips.size == 1) "1 upcoming" else "${upcomingTrips.size} upcoming",
                      tint = TraomTextPrimary,
                      onClick = onOpenTrips,
                    )
                  }
                  Spacer(modifier = Modifier.height(14.dp))
                  Text(
                    text = nextUpcoming?.name ?: "No Active Trip Today",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text =
                      if (nextUpcoming != null) {
                        "${nextUpcoming.destination} • ${nextUpcoming.startDate} – ${nextUpcoming.endDate}"
                      } else {
                        "Plan your next crew trip in My Trips."
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (nextUpcoming != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      TraomLiquidGlassChip(
                        label = "Chat",
                        tint = TraomTextPrimary,
                        onClick = { onOpenTripChat(nextUpcoming.id) },
                      )
                      TraomLiquidGlassChip(
                        label = "Expenses",
                        tint = TraomTextPrimary,
                        onClick = { onOpenExpenses(nextUpcoming.id) },
                      )
                      TraomLiquidGlassChip(
                        label = "My trips",
                        tint = TraomGold,
                        borderAccent = TraomGold,
                        fillColor = TraomLiquidGoldPillFill,
                        onClick = onOpenTrips,
                      )
                    }
                  }
                }
              } else if (ongoingTrips.size == 1) {
                val trip = ongoingTrips.first()
                val isOverdue = trip.isPastEndDate()
                ActiveTripHeroCard(
                  trip = trip,
                  statusBadgeText = if (isOverdue) trip.overdueBadgeLabel() else "ACTIVE NOW",
                  isUpcoming = false,
                  isOverdue = isOverdue,
                  fillWidth = true,
                  onClick = { onOpenTripDetails(trip.id) },
                  onQuickChat = { onOpenTripChat(trip.id) },
                  onQuickExpenses = { onOpenExpenses(trip.id) },
                  onQuickMap = { onOpenLiveLocation(trip.id) },
                )
              } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                  items(ongoingTrips, key = { it.id }) { trip ->
                    val isOverdue = trip.isPastEndDate()
                    ActiveTripHeroCard(
                      trip = trip,
                      statusBadgeText = if (isOverdue) trip.overdueBadgeLabel() else "ACTIVE NOW",
                      isUpcoming = false,
                      isOverdue = isOverdue,
                      fillWidth = false,
                      onClick = { onOpenTripDetails(trip.id) },
                      onQuickChat = { onOpenTripChat(trip.id) },
                      onQuickExpenses = { onOpenExpenses(trip.id) },
                      onQuickMap = { onOpenLiveLocation(trip.id) },
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // Travel Tools header
    item(key = "home_tools_header", contentType = "section_header") {
      LiquidStaggeredReveal(delayMillis = 150, initialOffsetYDp = 10.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Travel tools",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Plan, split & track together",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
        }
      }
    }

    // All 10 Travel Tools rendered lazily in staggered Liquid Glass Bento pairs
    itemsIndexed(
      items = toolRows,
      key = { rowIndex, _ -> "tool_row_$rowIndex" },
      contentType = { _, _ -> "tool_row" },
    ) { rowIndex, rowItems ->
      LiquidStaggeredReveal(
        delayMillis = (170 + rowIndex * 55).coerceAtMost(360),
        initialOffsetYDp = 14.dp,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          rowItems.forEach { tool ->
            ToolGridCard(
              tool = tool,
              modifier = Modifier.weight(1f).height(158.dp),
            )
          }
        }
      }
    }
    }
  }

  if (showAddStoryDialog) {
    AddStoryDialog(
      onDismiss = { showAddStoryDialog = false },
      onShareStory = {
        location,
        caption,
        moodTag,
        coverKey,
        photoBase64,
        musicTitle,
        musicArtist,
        mediaType,
        videoBase64,
        localVideoUri,
        musicUri,
        musicStyle,
        musicStartMs,
        muteOriginalAudio,
        musicLyricLine,
        musicClipDurationMs,
        _,
        _ ->
        onPublishStory(
          displayName,
          location,
          caption,
          moodTag,
          coverKey,
          photoBase64,
          musicTitle,
          musicArtist,
          mediaType,
          videoBase64,
          localVideoUri,
          musicUri,
          musicStyle,
          musicStartMs,
          muteOriginalAudio,
          musicLyricLine,
          musicClipDurationMs,
        )
        showAddStoryDialog = false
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

  val activeTool = pendingTripTool
  if (activeTool != null) {
    val candidates = orderedToolTrips
    AlertDialog(
      onDismissRequest = { pendingTripTool = null },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      containerColor = TraomSurface,
      title = {
        Text(
          text = if (candidates.isEmpty()) "No Active Trips" else "Select Trip for ${activeTool.label}",
          color = TraomTextPrimary,
        )
      },
      text = {
        if (candidates.isEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text =
                if (hasCompletedTrips) {
                  "You don't have any active or upcoming trips right now. Create a new group trip to use ${activeTool.label}, or open My Trips to check your completed trips."
                } else {
                  "Create or join a trip crew first to open ${activeTool.label}."
                },
              color = TraomTextSecondary,
            )
            if (hasCompletedTrips) {
              OutlinedButton(
                onClick = {
                  pendingTripTool = null
                  onOpenTrips()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("tool_dialog_view_completed_trips"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomGold),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Luggage,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("View Completed Trips", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        } else {
          Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            candidates.forEach { trip ->
              val isUpcoming = trip.schedulePhase() == TripSchedulePhase.UPCOMING
              TraomCard(
                modifier = Modifier.fillMaxWidth().testTag("tool_dialog_trip_${trip.id}"),
                contentPadding = PaddingValues(12.dp),
                onClick = {
                  pendingTripTool = null
                  when (activeTool) {
                    PendingTripTool.WALLET -> onOpenSharedWallet(trip.id)
                    PendingTripTool.EXPENSES -> onOpenExpenses(trip.id)
                    PendingTripTool.LOCATION -> onOpenLiveLocation(trip.id)
                    PendingTripTool.CHAT -> onOpenTripChat(trip.id)
                  }
                },
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = trip.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Surface(
                    color = if (isUpcoming) TraomGoldSoft else TraomSuccess.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                  ) {
                    Text(
                      text = if (isUpcoming) "Upcoming" else "Active",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = if (isUpcoming) TraomGold else TraomSuccess,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
                Text(
                  text = "${trip.destination} • ${trip.startDate} – ${trip.endDate}",
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomTextSecondary,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        if (candidates.isEmpty()) {
          TextButton(
            onClick = {
              pendingTripTool = null
              onCreateGroup()
            },
            modifier = Modifier.testTag("tool_dialog_create_group"),
          ) {
            Text("Create Group", color = TraomGold, fontWeight = FontWeight.Bold)
          }
        }
      },
      dismissButton = {
        TextButton(
          onClick = { pendingTripTool = null },
          modifier = Modifier.testTag("tool_dialog_cancel"),
        ) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }
}

@Composable
private fun AddStoryCircleItem(
  initials: String,
  photoBase64: String?,
  onClick: () -> Unit,
) {
  val photoBitmap = rememberBase64ImageBitmap(photoBase64, targetMaxDimPx = 160)
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.width(74.dp).clickable(onClick = onClick).testTag("story_add_button"),
  ) {
    Box(modifier = Modifier.size(64.dp)) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .clip(CircleShape)
            .background(TraomLiquidPillFill)
            .border(1.2.dp, TraomLiquidSpecularBright.copy(alpha = 0.45f), CircleShape)
            .padding(3.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (photoBitmap != null) {
          Image(
            bitmap = photoBitmap,
            contentDescription = "Your story photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        } else {
          Text(
            text = initials.take(2).uppercase(),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            color = TraomTextSecondary,
          )
        }
      }
      Box(
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .size(21.dp)
            .clip(CircleShape)
            .background(TraomGold, CircleShape)
            .border(2.dp, TraomLiquidObsidian, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = "Add Story",
          tint = TraomOnGold,
          modifier = Modifier.size(13.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "Your story",
      style = MaterialTheme.typography.labelMedium,
      color = TraomTextSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun StoryAvatarItem(
  story: TravelStory,
  slideCount: Int,
  hasMusic: Boolean,
  isSeen: Boolean,
  onClick: () -> Unit,
) {
  val storyPhoto = rememberBase64ImageBitmap(story.photoBase64, targetMaxDimPx = 192)
  val ringBrush =
    remember(isSeen) {
      if (isSeen) {
        Brush.sweepGradient(listOf(TraomLiquidSpecularMuted, TraomBorder, TraomLiquidSpecularMuted))
      } else {
        Brush.sweepGradient(
          listOf(
            TraomGold,
            TraomLiquidRingChampagne,
            TraomLiquidRingAmber,
            TraomGold,
          )
        )
      }
    }
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      Modifier.width(74.dp)
        .clickable(onClick = onClick)
        .testTag("story_avatar_${story.id}"),
  ) {
    Box(
      modifier =
        Modifier.size(66.dp)
          .let { base ->
            if (!isSeen) {
              base.drawWithCache {
                val glowCenter = Offset(size.width / 2f, size.height / 2f)
                val glowRadius = (size.minDimension * 0.66f).coerceAtLeast(1f)
                val glowBrush =
                  Brush.radialGradient(
                    colors = listOf(TraomGold.copy(alpha = 0.28f), Color.Transparent),
                    center = glowCenter,
                    radius = glowRadius,
                  )
                onDrawBehind {
                  drawCircle(brush = glowBrush, radius = glowRadius, center = glowCenter)
                }
              }
            } else {
              base
            }
          },
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .clip(CircleShape)
            .background(if (isSeen) TraomLiquidPillFill else TraomGold.copy(alpha = 0.20f))
            .border(if (isSeen) 1.5.dp else 1.8.dp, ringBrush, CircleShape)
            .padding(3.5.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (storyPhoto != null) {
          Image(
            bitmap = storyPhoto,
            contentDescription = "${story.authorName} at ${story.location}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        } else {
          Text(
            text = story.authorInitials.take(2).uppercase(),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isSeen) TraomTextSecondary else TraomTextPrimary,
          )
        }
      }
      if (slideCount > 1) {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .size(20.dp)
              .background(TraomGold, CircleShape)
              .border(1.5.dp, TraomBackground, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = slideCount.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TraomOnGold,
          )
        }
      }
      Box(
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .size(18.dp)
            .background(if (hasMusic) TraomGold else if (isSeen) TraomTextSecondary else TraomSuccess, CircleShape)
            .border(2.dp, TraomBackground, CircleShape)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        if (hasMusic) {
          Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = "Story with music",
            tint = TraomOnGold,
            modifier = Modifier.size(11.dp),
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text =
        if (story.authorName == APP_OWNER_PUBLIC_ALIAS) {
          APP_OWNER_PUBLIC_ALIAS
        } else {
          story.authorName.substringBefore(" ").ifBlank { story.location }
        },
      style = MaterialTheme.typography.labelMedium,
      color = if (isSeen) TraomTextSecondary else TraomTextPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun ActiveTripHeroCard(
  trip: Trip,
  statusBadgeText: String = "ACTIVE NOW",
  isUpcoming: Boolean = false,
  isOverdue: Boolean = false,
  fillWidth: Boolean = false,
  onClick: () -> Unit,
  onQuickChat: () -> Unit = onClick,
  onQuickExpenses: () -> Unit = onClick,
  onQuickMap: () -> Unit = onClick,
) {
  val accentColor =
    when {
      isOverdue -> TraomWarning
      isUpcoming -> TraomGold
      else -> TraomGold
    }
  val statusPillTextColor =
    when {
      isOverdue -> TraomWarning
      isUpcoming -> TraomGold
      else -> TraomSuccess
    }
  val cardShape = remember { traomLiquidBoardingPassShape(cornerRadius = 24.dp) }
  val rimBrush =
    remember(accentColor, isOverdue) {
      Brush.linearGradient(
        colors =
          listOf(
            TraomLiquidSpecularBright,
            accentColor.copy(alpha = if (isOverdue) 0.8f else 0.65f),
            TraomLiquidSpecularMuted,
            accentColor.copy(alpha = 0.45f),
          ),
      )
    }
  val cardModifier =
    (if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(304.dp))
      .heightIn(min = 204.dp)
      .clip(cardShape)
      .border(BorderStroke(1.dp, rimBrush), cardShape)
      .clickable(onClick = onClick)
      .testTag("trip_card_${trip.id}")

  Box(modifier = cardModifier) {
    TripCoverImage(
      coverKey = trip.coverKey,
      contentDescription = trip.name,
      destination = trip.destination,
      photoBase64 = trip.photoBase64,
      allowAutoFallbackPhoto = false,
      modifier = Modifier.matchParentSize(),
    )
    // Cached liquid glass specular sheen, boarding-pass cutouts, perforations, and top glint
    Box(
      modifier =
        Modifier.matchParentSize()
          .liquidBoardingPassOverlay(
            accentColor = accentColor,
            notchRadius = 9.dp,
            notchYFraction = 0.54f,
            glintColor = TraomLiquidSpecularGold,
            cornerRadius = 24.dp,
          ),
    )

    Column(
      modifier = Modifier.fillMaxWidth().heightIn(min = 204.dp).padding(horizontal = 24.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TraomLiquidGlassChip(
          label = statusBadgeText,
          tint = statusPillTextColor,
          borderAccent = statusPillTextColor,
          fillColor = statusPillTextColor.copy(alpha = 0.16f),
        )
        TraomLiquidGlassChip(
          label = "${trip.memberUids.size} crew",
          tint = TraomTextPrimary,
          borderAccent = TraomLiquidSpecularBright,
          fillColor = TraomLiquidPillFill,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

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
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "${trip.destination} • ${trip.startDate} – ${trip.endDate}",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        if (trip.estimatedBudget > 0.0) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Est. ${formatCurrency(trip.estimatedBudget, trip.currency)}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TraomGold,
          )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TraomLiquidGlassChip(
            label = "Chat",
            tint = TraomTextPrimary,
            onClick = onQuickChat,
          )
          TraomLiquidGlassChip(
            label = "Expenses",
            tint = TraomTextPrimary,
            onClick = onQuickExpenses,
          )
          TraomLiquidGlassChip(
            label = "Live map",
            tint = TraomGold,
            borderAccent = TraomGold,
            fillColor = TraomLiquidGoldPillFill,
            onClick = onQuickMap,
          )
        }
      }
    }
  }
}

@Composable
private fun ToolGridCard(
  tool: TravelToolItem,
  modifier: Modifier = Modifier,
) {
  val isDark = LocalTraomIsDark.current
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.945f else 1f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      label = "tool_card_press_scale",
    )
  val iconScale by
    animateFloatAsState(
      targetValue = if (isPressed) 1.1f else 1f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      label = "tool_card_icon_scale",
    )
  val iconBoxRim =
    remember(isDark) {
      Brush.linearGradient(listOf(TraomLiquidSpecularBright, TraomLiquidSpecularMuted))
    }
  val iconBoxFill =
    remember(isDark) {
      Brush.verticalGradient(listOf(TraomLiquidIconWellTop, TraomLiquidIconWellBottom))
    }
  TraomLiquidGlassPanel(
    modifier =
      modifier
        .heightIn(min = 154.dp)
        .graphicsLayer {
          scaleX = pressScale
          scaleY = pressScale
        }
        .liquidTopGlint(cornerRadius = 24.dp, glintColor = TraomLiquidSpecularBright)
        .clickable(
          interactionSource = interactionSource,
          indication = androidx.compose.material3.ripple(color = TraomGold.copy(alpha = 0.20f)),
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            tool.onClick()
          },
        )
        .testTag(tool.testTag),
    shape = RoundedCornerShape(24.dp),
    highlightGoldRim = isPressed || !tool.badge.isNullOrBlank(),
    contentPadding = PaddingValues(18.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier =
          Modifier.size(46.dp)
            .graphicsLayer {
              scaleX = iconScale
              scaleY = iconScale
            }
            .clip(CircleShape)
            .background(iconBoxFill)
            .border(1.dp, iconBoxRim, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = tool.icon,
          contentDescription = tool.title,
          tint = TraomGold,
          modifier = Modifier.size(21.dp),
        )
      }
      if (!tool.badge.isNullOrBlank()) {
        TraomLiquidGlassChip(
          label = tool.badge,
          tint = TraomGold,
          borderAccent = TraomGold,
          fillColor = TraomLiquidGoldPillFill,
        )
      }
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = tool.title,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
      color = TraomTextPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = tool.subtitle,
      style = MaterialTheme.typography.bodySmall,
      color = TraomTextSecondary,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Continuously glides the welcome subtitle smoothly from right to left with seamless looping.
 */
@Composable
private fun AnimatedRightToLeftTickerText(
  text: String,
  modifier: Modifier = Modifier,
) {
  var animateTicker by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    withFrameNanos { }
    withFrameNanos { }
    kotlinx.coroutines.delay(1400L)
    animateTicker = true
  }
  if (!animateTicker) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = TraomTextSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = modifier,
    )
    return
  }

  val loopText = remember(text) { "$text     •     " }
  val infiniteTransition = rememberInfiniteTransition(label = "home_welcome_rtl_ticker")
  val progressState =
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 8500, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "home_welcome_rtl_progress",
    )
  val tickerIsDark = LocalTraomIsDark.current
  val edgeFadeBrush =
    remember(tickerIsDark) {
      Brush.horizontalGradient(
        0.0f to TraomLiquidObsidian.copy(alpha = 0.85f),
        0.06f to Color.Transparent,
        0.94f to Color.Transparent,
        1.0f to TraomLiquidObsidian.copy(alpha = 0.85f),
      )
    }

  Box(modifier = modifier.clipToBounds()) {
    Layout(
      modifier = Modifier.fillMaxWidth(),
      content = {
        Text(
          text = loopText,
          style = MaterialTheme.typography.bodyMedium,
          color = TraomTextSecondary,
          maxLines = 1,
          softWrap = false,
        )
        Text(
          text = loopText,
          style = MaterialTheme.typography.bodyMedium,
          color = TraomTextSecondary,
          maxLines = 1,
          softWrap = false,
        )
      },
    ) { measurables, constraints ->
      val unconstrained = Constraints(maxWidth = Constraints.Infinity, maxHeight = constraints.maxHeight)
      val primary = measurables[0].measure(unconstrained)
      val secondary = measurables[1].measure(unconstrained)
      val viewportWidth = constraints.maxWidth.coerceAtLeast(1)
      val cycleWidth = maxOf(primary.width, viewportWidth).toFloat()
      val height = maxOf(primary.height, secondary.height)

      layout(viewportWidth, height) {
        primary.placeRelativeWithLayer(x = 0, y = 0) {
          translationX = -progressState.value * cycleWidth
        }
        secondary.placeRelativeWithLayer(x = 0, y = 0) {
          translationX = cycleWidth - (progressState.value * cycleWidth)
        }
      }
    }
    // Subtle left & right edge fade matching TRAOM dark background
    Box(
      modifier = Modifier.matchParentSize().background(edgeFadeBrush),
    )
  }
}

