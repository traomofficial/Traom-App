package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.BuildConfig
import com.example.data.model.TravelStory
import com.example.data.model.UserProfile
import com.example.ui.components.TraomAvatarBadge
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomLiquidGlassPanel
import com.example.ui.components.TraomPrimaryButton
import com.example.ui.components.TraomTextField
import com.example.ui.components.TripCoverImage
import com.example.ui.components.rememberBase64ImageBitmap
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomGoldTextBright
import com.example.ui.theme.TraomThemePreferences
import com.example.ui.theme.TraomThemeState
import com.example.ui.theme.TraomLiquidActiveLensBottom
import com.example.ui.theme.TraomLiquidActiveLensTop
import com.example.ui.theme.TraomLiquidGlassBottom
import com.example.ui.theme.TraomLiquidGlassPhotoOverlayBottom
import com.example.ui.theme.TraomLiquidGlassPhotoOverlayMid
import com.example.ui.theme.TraomLiquidGlassPhotoOverlayTop
import com.example.ui.theme.TraomLiquidGlassTop
import com.example.ui.theme.TraomLiquidGoldPillFill
import com.example.ui.theme.TraomLiquidIconWellBottom
import com.example.ui.theme.TraomLiquidIconWellTop
import com.example.ui.theme.TraomLiquidNavFillBottom
import com.example.ui.theme.TraomLiquidNavFillTop
import com.example.ui.theme.TraomLiquidObsidian
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomLiquidRingAmber
import com.example.ui.theme.TraomLiquidRingChampagne
import com.example.ui.theme.TraomLiquidSpecularBright
import com.example.ui.theme.TraomLiquidSpecularGold
import com.example.ui.theme.TraomLiquidSpecularMuted
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import kotlinx.coroutines.delay

val TRAVEL_STYLE_OPTIONS: List<String> =
  listOf(
    "Mountains",
    "Beaches",
    "Roadtrips",
    "Budget",
    "Solo",
    "Luxury",
    "Foodie",
    "Adventure",
    "Spiritual",
    "Photography",
  )

enum class ProfileTab(val label: String) {
  SAVED("Saved"),
  STORIES("My Stories"),
  BADGES("Badges"),
}

data class MilestoneStageStep(
  val minCount: Int,
  val tag: String,
  val requirementLabel: String,
)

data class TravelerMilestoneStage(
  val category: String,
  val currentTag: String,
  val stageNumber: Int,
  val currentCount: Int,
  val nextMilestoneCount: Int?,
  val nextTag: String?,
  val progress: Float,
  val steps: List<MilestoneStageStep>,
)

val STORY_STAGE_STEPS: List<MilestoneStageStep> =
  listOf(
    MilestoneStageStep(minCount = 0, tag = "New Lens", requirementLabel = "Start"),
    MilestoneStageStep(minCount = 1, tag = "Story Starter", requirementLabel = "1 Story"),
    MilestoneStageStep(minCount = 3, tag = "Moment Maker", requirementLabel = "3 Stories"),
    MilestoneStageStep(minCount = 5, tag = "Storyteller", requirementLabel = "5 Stories"),
    MilestoneStageStep(minCount = 10, tag = "Visual Nomad", requirementLabel = "10 Stories"),
    MilestoneStageStep(minCount = 20, tag = "Story Legend", requirementLabel = "20 Stories"),
  )

val TRIP_STAGE_STEPS: List<MilestoneStageStep> =
  listOf(
    MilestoneStageStep(minCount = 0, tag = "First Step", requirementLabel = "Start"),
    MilestoneStageStep(minCount = 1, tag = "Trip Explorer", requirementLabel = "1 Trip"),
    MilestoneStageStep(minCount = 3, tag = "Road Captain", requirementLabel = "3 Trips"),
    MilestoneStageStep(minCount = 5, tag = "Trail Blazer", requirementLabel = "5 Trips"),
    MilestoneStageStep(minCount = 10, tag = "Globe Trotter", requirementLabel = "10 Trips"),
    MilestoneStageStep(minCount = 20, tag = "TRAOM Voyager", requirementLabel = "20 Trips"),
  )

fun computeMilestoneStage(
  category: String,
  count: Int,
  steps: List<MilestoneStageStep>,
): TravelerMilestoneStage {
  val safeCount = count.coerceAtLeast(0)
  val currentIndex = steps.indexOfLast { safeCount >= it.minCount }.coerceAtLeast(0)
  val currentStep = steps[currentIndex]
  val nextStep = steps.getOrNull(currentIndex + 1)
  val progress =
    if (nextStep == null) {
      1f
    } else {
      val span = (nextStep.minCount - currentStep.minCount).coerceAtLeast(1)
      ((safeCount - currentStep.minCount).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
  return TravelerMilestoneStage(
    category = category,
    currentTag = currentStep.tag,
    stageNumber = currentIndex + 1,
    currentCount = safeCount,
    nextMilestoneCount = nextStep?.minCount,
    nextTag = nextStep?.tag,
    progress = progress,
    steps = steps,
  )
}

data class TravelerRankInfo(
  val title: String,
  val tierLabel: String,
  val xp: Int,
  val nextRankTitle: String?,
  val nextRankXp: Int,
  val progress: Float,
  val storyStage: TravelerMilestoneStage = computeMilestoneStage("Story", 0, STORY_STAGE_STEPS),
  val tripStage: TravelerMilestoneStage = computeMilestoneStage("Trip", 0, TRIP_STAGE_STEPS),
)

data class TravelerBadgeAchievement(
  val id: String,
  val title: String,
  val subtitle: String,
  val unlocked: Boolean,
  val progressText: String,
  val iconKey: String,
)

fun computeTravelerRank(
  tripsCount: Int,
  completedTripsCount: Int,
  storiesCount: Int,
  savedPlacesCount: Int,
  estimatesCount: Int,
  hasCompleteProfile: Boolean,
): TravelerRankInfo {
  val safeTrips = tripsCount.coerceAtLeast(0)
  val safeCompleted = completedTripsCount.coerceAtLeast(0)
  val safeStories = storiesCount.coerceAtLeast(0)
  val safeSaved = savedPlacesCount.coerceAtLeast(0)
  val safeEstimates = estimatesCount.coerceAtLeast(0)
  val storyStage = computeMilestoneStage("Story", safeStories, STORY_STAGE_STEPS)
  val tripStage = computeMilestoneStage("Trip", safeTrips, TRIP_STAGE_STEPS)
  val xp =
    safeTrips * 25 +
      safeCompleted * 40 +
      safeStories * 20 +
      safeSaved * 15 +
      safeEstimates * 10 +
      if (hasCompleteProfile) 30 else 0

  return when {
    xp < 60 ->
      TravelerRankInfo(
        title = "New Explorer",
        tierLabel = "Tier 1",
        xp = xp,
        nextRankTitle = "Trail Seeker",
        nextRankXp = 60,
        progress = (xp / 60f).coerceIn(0f, 1f),
        storyStage = storyStage,
        tripStage = tripStage,
      )
    xp < 150 ->
      TravelerRankInfo(
        title = "Trail Seeker",
        tierLabel = "Tier 2",
        xp = xp,
        nextRankTitle = "Pathfinder",
        nextRankXp = 150,
        progress = ((xp - 60) / 90f).coerceIn(0f, 1f),
        storyStage = storyStage,
        tripStage = tripStage,
      )
    xp < 300 ->
      TravelerRankInfo(
        title = "Pathfinder",
        tierLabel = "Tier 3",
        xp = xp,
        nextRankTitle = "Voyager",
        nextRankXp = 300,
        progress = ((xp - 150) / 150f).coerceIn(0f, 1f),
        storyStage = storyStage,
        tripStage = tripStage,
      )
    xp < 500 ->
      TravelerRankInfo(
        title = "Voyager",
        tierLabel = "Tier 4",
        xp = xp,
        nextRankTitle = "TRAOM Legend",
        nextRankXp = 500,
        progress = ((xp - 300) / 200f).coerceIn(0f, 1f),
        storyStage = storyStage,
        tripStage = tripStage,
      )
    else ->
      TravelerRankInfo(
        title = "TRAOM Legend",
        tierLabel = "Max Tier",
        xp = xp,
        nextRankTitle = null,
        nextRankXp = 500,
        progress = 1f,
        storyStage = storyStage,
        tripStage = tripStage,
      )
  }
}

fun isTravelerProfileComplete(profile: UserProfile?): Boolean {
  if (profile == null) return false
  val signals =
    listOf(
      profile.name.isNotBlank(),
      profile.photoBase64.isNotBlank(),
      profile.status.isNotBlank(),
      profile.phone.isNotBlank() || profile.travelStyles.isNotEmpty() || profile.upiId.isNotBlank() || profile.emergencyContact.isNotBlank(),
    ).count { it }
  return signals >= 4
}

fun computeTravelerAchievements(
  tripsCount: Int,
  completedTripsCount: Int,
  storiesCount: Int,
  savedPlacesCount: Int,
  estimatesCount: Int,
  profile: UserProfile?,
): List<TravelerBadgeAchievement> {
  val safeTrips = tripsCount.coerceAtLeast(0)
  val safeCompleted = completedTripsCount.coerceAtLeast(0)
  val safeStories = storiesCount.coerceAtLeast(0)
  val safeSaved = savedPlacesCount.coerceAtLeast(0)
  val safeEstimates = estimatesCount.coerceAtLeast(0)
  val profileSignals =
    if (profile == null) {
      0
    } else {
      listOf(
        profile.name.isNotBlank(),
        profile.photoBase64.isNotBlank(),
        profile.status.isNotBlank(),
        profile.phone.isNotBlank() || profile.travelStyles.isNotEmpty(),
      ).count { it }
    }

  return listOf(
    TravelerBadgeAchievement(
      id = "first_journey",
      title = "First Journey",
      subtitle = "Create or join a trip crew",
      unlocked = safeTrips >= 1,
      progressText = if (safeTrips >= 1) "Unlocked" else "0/1 trip",
      iconKey = "trip",
    ),
    TravelerBadgeAchievement(
      id = "crew_finisher",
      title = "Crew Finisher",
      subtitle = "Complete a group trip",
      unlocked = safeCompleted >= 1,
      progressText = if (safeCompleted >= 1) "Unlocked" else "0/1 done",
      iconKey = "trophy",
    ),
    TravelerBadgeAchievement(
      id = "storyteller",
      title = "Storyteller",
      subtitle = "Share a travel story",
      unlocked = safeStories >= 1,
      progressText = if (safeStories >= 1) "Unlocked" else "0/1 story",
      iconKey = "camera",
    ),
    TravelerBadgeAchievement(
      id = "bucket_list",
      title = "Bucket List",
      subtitle = "Save 3 dream destinations",
      unlocked = safeSaved >= 3,
      progressText = if (safeSaved >= 3) "Unlocked" else "${safeSaved.coerceAtMost(3)}/3 saved",
      iconKey = "bookmark",
    ),
    TravelerBadgeAchievement(
      id = "smart_planner",
      title = "Smart Planner",
      subtitle = "Save 2 trip budgets",
      unlocked = safeEstimates >= 2,
      progressText = if (safeEstimates >= 2) "Unlocked" else "${safeEstimates.coerceAtMost(2)}/2 budgets",
      iconKey = "wallet",
    ),
    TravelerBadgeAchievement(
      id = "profile_pro",
      title = "Profile Pro",
      subtitle = "Add photo, bio & essentials",
      unlocked = profileSignals >= 3,
      progressText = if (profileSignals >= 3) "Unlocked" else "$profileSignals/3 ready",
      iconKey = "verified",
    ),
  )
}

fun extractDialablePhoneNumber(rawContact: String): String? {
  val trimmed = rawContact.trim()
  if (trimmed.isEmpty()) return null
  val match = Regex("""\+?\d[\d\s\-()]{5,18}\d""").find(trimmed) ?: return null
  val cleaned =
    buildString {
      match.value.forEachIndexed { idx, ch ->
        if (ch.isDigit() || (ch == '+' && idx == 0)) append(ch)
      }
    }
  val digitCount = cleaned.count { it.isDigit() }
  return if (digitCount >= 6) cleaned else null
}

fun buildShareableProfileSummary(
  profile: UserProfile?,
  rank: TravelerRankInfo,
  tripsCount: Int,
  storiesCount: Int,
  savedCount: Int,
): String {
  val name = profile?.name?.ifBlank { "TRAOM Traveler" } ?: "TRAOM Traveler"
  val traomId = profile?.traomId?.trim()?.takeIf { it.isNotBlank() }
  val bio = profile?.status?.takeIf { it.isNotBlank() }
  val appStoreUrl = "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
  return buildString {
    append("TRAOM Traveler Card — $name\n")
    if (traomId != null) append("TRAOM ID: $traomId\n")
    append("Rank: ${rank.title} (${rank.xp} XP)\n")
    append("Trips: $tripsCount • Stories: $storiesCount • Saved Places: $savedCount")
    if (bio != null) append("\nBio: $bio")
    append("\n\nGet TRAOM on Google Play:\n$appStoreUrl")
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileHeroCard(
  profile: UserProfile?,
  activePhoto: String?,
  activeCoverPhoto: String? = null,
  rank: TravelerRankInfo,
  tripsCount: Int,
  storiesCount: Int,
  savedCount: Int,
  estimatesCount: Int,
  onPickPhoto: () -> Unit,
  onPickCoverPhoto: () -> Unit = {},
  onRepositionCoverPhoto: () -> Unit = {},
  onRemoveCoverPhoto: () -> Unit = {},
  onOpenEditProfile: () -> Unit,
  onShareProfile: () -> Unit,
  followersCount: Int = 0,
  followingCount: Int = 0,
  pendingFollowRequestsCount: Int = 0,
  onOpenFollowers: () -> Unit = {},
  onOpenFollowing: () -> Unit = {},
  onOpenFindFriends: () -> Unit = {},
  onRefreshTraomId: () -> Unit = {},
) {
  val context = LocalContext.current
  var showStagesRoadmap by remember { mutableStateOf(false) }
  val displayName = profile?.name?.ifBlank { "TRAOM Traveler" } ?: "TRAOM Traveler"
  val bio =
    profile?.status?.trim()
      ?.takeIf { it.isNotBlank() && !it.equals("Ready for group adventures", ignoreCase = true) }
      .orEmpty()
  val customCoverBase64 = activeCoverPhoto?.takeIf { it.isNotBlank() }
  val customCoverBitmap = rememberBase64ImageBitmap(customCoverBase64, targetMaxDimPx = 900)
  val coverPhotoUrl = profile?.featuredPhotoUrl.orEmpty()
  val goldSweepRing =
    remember {
      Brush.sweepGradient(
        listOf(
          TraomLiquidRingChampagne,
          TraomGold,
          TraomLiquidRingAmber,
          TraomGold,
          TraomLiquidRingChampagne,
        ),
      )
    }
  val specularBorder =
    remember {
      Brush.linearGradient(listOf(TraomLiquidSpecularBright, TraomLiquidSpecularMuted))
    }

  if (showStagesRoadmap) {
    TravelerStagesRoadmapDialog(
      rank = rank,
      onDismiss = { showStagesRoadmap = false },
    )
  }

  TraomLiquidGlassPanel(
    shape = RoundedCornerShape(26.dp),
    highlightGoldRim = true,
    contentPadding = PaddingValues(0.dp),
    modifier = Modifier.fillMaxWidth().testTag("profile_hero_card"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Clean Cover Banner + Overlapping Instagram-Style Avatar & Stats Row
      Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(132.dp)
              .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
              .clickable(onClick = onPickCoverPhoto)
              .testTag("profile_cover_banner"),
        ) {
          TripCoverImage(
            coverKey = "mountains",
            contentDescription = "Traveler cover backdrop",
            modifier = Modifier.fillMaxSize(),
          )
          if (customCoverBitmap != null) {
            Image(
              bitmap = customCoverBitmap,
              contentDescription = "Custom profile cover photo",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else if (coverPhotoUrl.isNotBlank()) {
            val req =
              remember(coverPhotoUrl, context) {
                ImageRequest.Builder(context)
                  .data(coverPhotoUrl)
                  .addHeader("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
                  .crossfade(true)
                  .build()
              }
            AsyncImage(
              model = req,
              contentDescription = "Featured traveler cover",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
          // Deep Obsidian Liquid Fade Scrim
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    0.0f to TraomLiquidGlassPhotoOverlayTop,
                    0.52f to TraomLiquidGlassPhotoOverlayMid.copy(alpha = 0.42f),
                    1.0f to TraomLiquidGlassPhotoOverlayBottom,
                  ),
                ),
          )

          // Top-Right Minimal Frosted Cover Controls
          Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (customCoverBitmap != null) {
              Box(
                modifier =
                  Modifier.size(30.dp)
                    .clip(CircleShape)
                    .background(TraomLiquidObsidian.copy(alpha = 0.72f))
                    .border(0.9.dp, specularBorder, CircleShape)
                    .clickable(onClick = onRemoveCoverPhoto)
                    .testTag("hero_remove_cover_button"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Remove cover photo",
                  tint = TraomTextPrimary,
                  modifier = Modifier.size(14.dp),
                )
              }
              Box(
                modifier =
                  Modifier.clip(RoundedCornerShape(999.dp))
                    .background(TraomLiquidObsidian.copy(alpha = 0.72f))
                    .border(0.9.dp, TraomLiquidSpecularGold.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .clickable(onClick = onRepositionCoverPhoto)
                    .testTag("hero_reposition_cover_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Filled.OpenWith,
                    contentDescription = "Reposition cover photo",
                    tint = TraomGold,
                    modifier = Modifier.size(12.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Position",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomTextPrimary,
                  )
                }
              }
            }
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(999.dp))
                  .background(TraomLiquidObsidian.copy(alpha = 0.72f))
                  .border(1.dp, Brush.linearGradient(listOf(TraomLiquidSpecularGold, TraomLiquidSpecularMuted)), RoundedCornerShape(999.dp))
                  .clickable(onClick = onPickCoverPhoto)
                  .testTag("hero_pick_cover_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.PhotoCamera,
                  contentDescription = "Change cover photo",
                  tint = TraomGold,
                  modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = if (customCoverBitmap != null) "Cover" else "Add Cover",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = TraomTextPrimary,
                )
              }
            }
          }
        }

        // Overlapping Avatar (Left) + Instagram-Style Stats Row (Right, cleanly below cover line)
        Row(
          modifier =
            Modifier.align(Alignment.BottomStart)
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          verticalAlignment = Alignment.Bottom,
        ) {
          Box(modifier = Modifier.size(86.dp)) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .clip(CircleShape)
                  .background(TraomLiquidObsidian)
                  .border(2.4.dp, goldSweepRing, CircleShape)
                  .padding(4.dp)
                  .clickable(onClick = onPickPhoto),
              contentAlignment = Alignment.Center,
            ) {
              TraomAvatarBadge(
                initials = profile?.avatarInitials ?: "TR",
                size = 74.dp,
                photoBase64 = activePhoto,
              )
            }
            Surface(
              onClick = onPickPhoto,
              color = TraomGold,
              shape = CircleShape,
              border = BorderStroke(2.dp, TraomLiquidObsidian),
              modifier =
                Modifier.align(Alignment.BottomEnd)
                  .size(28.dp)
                  .testTag("hero_pick_photo_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.CameraAlt,
                  contentDescription = "Update profile photo",
                  tint = TraomOnGold,
                  modifier = Modifier.size(14.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.width(10.dp))

          // Instagram-Style Clean Horizontal Counters: Trips | Followers | Following
          Row(
            modifier = Modifier.weight(1f).padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            InstagramStatColumn(
              value = tripsCount.toString(),
              label = "Trips",
              onClick = { showStagesRoadmap = true },
              modifier = Modifier.weight(1f).testTag("profile_trips_stat"),
            )
            InstagramStatColumn(
              value = followersCount.toString(),
              label = if (pendingFollowRequestsCount > 0) "Requests" else "Followers",
              badgeText = if (pendingFollowRequestsCount > 0) "+$pendingFollowRequestsCount" else null,
              highlightValue = pendingFollowRequestsCount > 0,
              onClick = onOpenFollowers,
              modifier = Modifier.weight(1f).testTag("profile_followers_pill"),
            )
            InstagramStatColumn(
              value = followingCount.toString(),
              label = "Following",
              onClick = onOpenFollowing,
              modifier = Modifier.weight(1f).testTag("profile_following_pill"),
            )
          }
        }
      }

      // Identity + Side-Aligned XP Capsule + Story/Trip Stage Tags + Instagram Actions
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        val metaLine =
          listOfNotNull(
            profile?.age?.takeIf { it.isNotBlank() }?.let { "$it yrs" },
            profile?.gender?.takeIf { it.isNotBlank() },
          ).joinToString(" • ")

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = displayName,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
              color = TraomTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (metaLine.isNotBlank()) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = metaLine,
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Spacer(modifier = Modifier.width(10.dp))

          // Side-Aligned Compact XP & Tier Pill (tappable to view all Trip & Story Stages)
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(TraomLiquidGoldPillFill)
                .border(
                  1.dp,
                  Brush.linearGradient(listOf(TraomLiquidSpecularGold, TraomLiquidSpecularMuted)),
                  RoundedCornerShape(999.dp),
                )
                .clickable { showStagesRoadmap = true }
                .testTag("profile_xp_side_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = "View XP and stage tags",
                tint = TraomGold,
                modifier = Modifier.size(13.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "${rank.xp} XP",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.2.sp),
                color = TraomLiquidRingChampagne,
                maxLines = 1,
              )
            }
          }
        }

        // Earned Trip Stage Tag + Story Stage Tag + TRAOM ID Copy Chip
        val traomId = profile?.traomId?.trim().orEmpty()
        Spacer(modifier = Modifier.height(9.dp))
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          // Trip Stage Tag
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(TraomLiquidGoldPillFill)
                .border(
                  0.9.dp,
                  Brush.linearGradient(listOf(TraomLiquidSpecularGold, TraomLiquidSpecularMuted)),
                  RoundedCornerShape(999.dp),
                )
                .clickable { showStagesRoadmap = true }
                .testTag("profile_trip_stage_tag"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.FlightTakeoff,
                contentDescription = "Trip stage tag",
                tint = TraomGold,
                modifier = Modifier.size(12.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = rank.tripStage.currentTag,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomLiquidRingChampagne,
                maxLines = 1,
              )
            }
          }

          // Story Stage Tag
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(TraomLiquidPillFill)
                .border(0.9.dp, specularBorder, RoundedCornerShape(999.dp))
                .clickable { showStagesRoadmap = true }
                .testTag("profile_story_stage_tag"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Story stage tag",
                tint = TraomGold,
                modifier = Modifier.size(12.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = rank.storyStage.currentTag,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TraomTextPrimary,
                maxLines = 1,
              )
            }
          }

          // TRAOM ID Copy Chip
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(TraomLiquidPillFill)
                .border(0.8.dp, TraomLiquidSpecularMuted, RoundedCornerShape(999.dp))
                .clickable {
                  if (traomId.isNotBlank()) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("TRAOM ID", traomId))
                    Toast.makeText(context, "TRAOM ID $traomId copied", Toast.LENGTH_SHORT).show()
                  } else {
                    onRefreshTraomId()
                    Toast.makeText(context, "Syncing your TRAOM ID...", Toast.LENGTH_SHORT).show()
                  }
                }
                .testTag("profile_traom_id_copy"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (traomId.isNotBlank()) "ID • $traomId" else "ID • Syncing...",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.3.sp),
                color = TraomGold,
                maxLines = 1,
              )
              if (traomId.isNotBlank()) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.Filled.ContentCopy,
                  contentDescription = "Copy TRAOM ID $traomId",
                  tint = TraomGold,
                  modifier = Modifier.size(11.dp),
                )
              }
            }
          }
        }

        if (bio.isNotBlank()) {
          Spacer(modifier = Modifier.height(9.dp))
          Text(
            text = bio,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = TraomTextPrimary.copy(alpha = 0.88f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        val styles = profile?.travelStyles.orEmpty().filter { it.isNotBlank() }
        if (styles.isNotEmpty()) {
          Spacer(modifier = Modifier.height(9.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(styles) { style ->
              Box(
                modifier =
                  Modifier.clip(RoundedCornerShape(999.dp))
                    .background(TraomLiquidPillFill)
                    .border(0.8.dp, TraomLiquidSpecularMuted, RoundedCornerShape(999.dp)),
              ) {
                Text(
                  text = style,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                  color = TraomLiquidRingChampagne,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }
        }

        // Instagram-Style Action Bar: Edit Profile | Share Card | Square Find-Friends Button
        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                  Brush.horizontalGradient(
                    listOf(TraomLiquidRingAmber, TraomGold, TraomLiquidRingChampagne),
                  ),
                )
                .clickable(onClick = onOpenEditProfile)
                .testTag("open_edit_profile_button"),
            contentAlignment = Alignment.Center,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(Icons.Filled.Edit, contentDescription = null, tint = TraomOnGold, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Edit Profile",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TraomOnGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Box(
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(TraomLiquidPillFill)
                .border(1.dp, Brush.linearGradient(listOf(TraomLiquidSpecularGold, TraomLiquidSpecularMuted)), RoundedCornerShape(13.dp))
                .clickable(onClick = onShareProfile)
                .testTag("share_profile_card_button"),
            contentAlignment = Alignment.Center,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, tint = TraomGold, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Share Profile",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TraomGoldTextBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.verticalGradient(listOf(TraomLiquidIconWellTop, TraomLiquidIconWellBottom)))
                .border(1.dp, Brush.linearGradient(listOf(TraomLiquidSpecularGold, TraomLiquidSpecularMuted)), RoundedCornerShape(13.dp))
                .clickable(onClick = onOpenFindFriends)
                .testTag("profile_find_friends_pill"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.PersonAdd,
              contentDescription = "Find friends",
              tint = TraomGold,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
      }
    }
  }
}

@Composable
private fun InstagramStatColumn(
  value: String,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeText: String? = null,
  highlightValue: Boolean = false,
) {
  Column(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 4.dp, vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = if (highlightValue) TraomGold else TraomTextPrimary,
        maxLines = 1,
      )
      if (!badgeText.isNullOrBlank()) {
        Surface(color = TraomGold, shape = RoundedCornerShape(999.dp)) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
            color = TraomOnGold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(1.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = if (highlightValue) FontWeight.Bold else FontWeight.Normal,
        letterSpacing = 0.1.sp,
      ),
      color = if (highlightValue) TraomLiquidRingChampagne else TraomTextSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun TravelerStagesRoadmapDialog(
  rank: TravelerRankInfo,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
  ) {
    TraomLiquidGlassPanel(
      shape = RoundedCornerShape(24.dp),
      highlightGoldRim = true,
      contentPadding = PaddingValues(18.dp),
      modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp).testTag("traveler_stages_roadmap_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "XP & Stage Tags",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
            )
            Text(
              text = "${rank.title} • ${rank.xp} XP",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = TraomGold,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(40.dp).testTag("close_stages_roadmap_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close stages dialog",
              tint = TraomTextSecondary,
            )
          }
        }

        // Trip Stages Ladder
        StageRoadmapSection(
          title = "Trip Stage Tags",
          icon = Icons.Filled.FlightTakeoff,
          stage = rank.tripStage,
          unitSingular = "trip",
          unitPlural = "trips",
        )

        // Story Stages Ladder
        StageRoadmapSection(
          title = "Story Stage Tags",
          icon = Icons.Filled.AutoAwesome,
          stage = rank.storyStage,
          unitSingular = "story",
          unitPlural = "stories",
        )
      }
    }
  }
}

@Composable
private fun StageRoadmapSection(
  title: String,
  icon: ImageVector,
  stage: TravelerMilestoneStage,
  unitSingular: String,
  unitPlural: String,
) {
  val remaining = stage.nextMilestoneCount?.let { (it - stage.currentCount).coerceAtLeast(0) }
  val statusSubtitle =
    if (remaining != null && stage.nextTag != null) {
      val unit = if (remaining == 1) unitSingular else unitPlural
      "$remaining more $unit for ${stage.nextTag}"
    } else {
      "Highest stage unlocked!"
    }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(TraomLiquidPillFill)
        .border(0.9.dp, Brush.linearGradient(listOf(TraomLiquidSpecularGold.copy(alpha = 0.55f), TraomLiquidSpecularMuted)), RoundedCornerShape(16.dp))
        .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = TraomGold, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )
      }
      Text(
        text = "${stage.currentCount} ${if (stage.currentCount == 1) unitSingular else unitPlural}",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = TraomGold,
      )
    }

    Text(
      text = statusSubtitle,
      style = MaterialTheme.typography.labelSmall,
      color = TraomTextSecondary,
    )

    stage.steps.filter { it.minCount > 0 }.forEach { step ->
      val unlocked = stage.currentCount >= step.minCount
      val isCurrent = stage.currentTag == step.tag
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(if (isCurrent) TraomLiquidGoldPillFill else TraomLiquidObsidian.copy(alpha = 0.5f))
            .border(
              width = if (isCurrent) 1.dp else 0.7.dp,
              color = if (isCurrent) TraomGold else if (unlocked) TraomLiquidSpecularGold.copy(alpha = 0.45f) else TraomLiquidSpecularMuted,
              shape = RoundedCornerShape(11.dp),
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              Modifier.size(20.dp)
                .clip(CircleShape)
                .background(if (unlocked) TraomGold else TraomLiquidPillFill),
            contentAlignment = Alignment.Center,
          ) {
            if (unlocked) {
              Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Unlocked",
                tint = TraomOnGold,
                modifier = Modifier.size(13.dp),
              )
            } else {
              Text(
                text = "${step.minCount}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = TraomTextSecondary,
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = step.tag,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isCurrent || unlocked) FontWeight.Bold else FontWeight.Medium),
            color = if (isCurrent) TraomLiquidRingChampagne else if (unlocked) TraomTextPrimary else TraomTextSecondary,
          )
        }
        Text(
          text = if (isCurrent) "Active • ${step.requirementLabel}" else step.requirementLabel,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal),
          color = if (isCurrent) TraomGold else TraomTextSecondary,
        )
      }
    }
  }
}

@Composable
fun ProfileQuickEssentialsRow(
  upiId: String,
  emergencyContact: String,
  onOpenEditProfile: () -> Unit,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  var upiCopied by remember { mutableStateOf(false) }

  LaunchedEffect(upiCopied) {
    if (upiCopied) {
      delay(2000L)
      upiCopied = false
    }
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 1. Personal UPI ID Glass Tile (1-Tap Copy)
    TraomLiquidGlassPanel(
      shape = RoundedCornerShape(18.dp),
      highlightGoldRim = upiCopied || upiId.isNotBlank(),
      contentPadding = PaddingValues(14.dp),
      onClick = {
        if (upiId.isNotBlank()) {
          clipboardManager.setText(AnnotatedString(upiId))
          upiCopied = true
          Toast.makeText(context, "UPI ID copied: $upiId", Toast.LENGTH_SHORT).show()
        } else {
          onOpenEditProfile()
        }
      },
      modifier = Modifier.weight(1f).heightIn(min = 84.dp).testTag("profile_upi_card"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Box(
          modifier =
            Modifier.size(30.dp)
              .clip(RoundedCornerShape(9.dp))
              .background(Brush.verticalGradient(listOf(TraomLiquidIconWellTop, TraomLiquidIconWellBottom)))
              .border(0.8.dp, TraomLiquidSpecularGold.copy(alpha = 0.55f), RoundedCornerShape(9.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.AccountBalanceWallet,
            contentDescription = "Personal UPI ID",
            tint = TraomGold,
            modifier = Modifier.size(16.dp),
          )
        }
        Icon(
          imageVector = if (upiCopied) Icons.Filled.Check else if (upiId.isNotBlank()) Icons.Filled.ContentCopy else Icons.Filled.Edit,
          contentDescription = if (upiId.isNotBlank()) "Copy UPI ID" else "Add UPI ID",
          tint = if (upiCopied) TraomGold else TraomTextSecondary,
          modifier = Modifier.size(15.dp),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = "My UPI ID",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
        color = TraomGold,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text =
          when {
            upiCopied -> "Copied!"
            upiId.isNotBlank() -> upiId
            else -> "+ Add for splits"
          },
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = if (upiCopied) TraomLiquidRingChampagne else if (upiId.isNotBlank()) TraomTextPrimary else TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    // 2. Emergency Contact (ICE) Glass Tile (1-Tap Dial)
    val dialableNumber = remember(emergencyContact) { extractDialablePhoneNumber(emergencyContact) }
    TraomLiquidGlassPanel(
      shape = RoundedCornerShape(18.dp),
      highlightGoldRim = emergencyContact.isNotBlank(),
      accentTint = if (emergencyContact.isNotBlank()) TraomError else TraomGold,
      contentPadding = PaddingValues(14.dp),
      onClick = {
        if (dialableNumber != null) {
          runCatching {
            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialableNumber"))
            context.startActivity(dialIntent)
          }.onFailure {
            Toast.makeText(context, "Could not open phone dialer", Toast.LENGTH_SHORT).show()
          }
        } else if (emergencyContact.isNotBlank()) {
          clipboardManager.setText(AnnotatedString(emergencyContact))
          Toast.makeText(context, "Emergency contact copied", Toast.LENGTH_SHORT).show()
        } else {
          onOpenEditProfile()
        }
      },
      modifier = Modifier.weight(1f).heightIn(min = 84.dp).testTag("profile_ice_card"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Box(
          modifier =
            Modifier.size(30.dp)
              .clip(RoundedCornerShape(9.dp))
              .background(Brush.verticalGradient(listOf(TraomLiquidIconWellTop, TraomLiquidIconWellBottom)))
              .border(0.8.dp, TraomError.copy(alpha = 0.55f), RoundedCornerShape(9.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.HealthAndSafety,
            contentDescription = "Emergency contact",
            tint = TraomError,
            modifier = Modifier.size(16.dp),
          )
        }
        Icon(
          imageVector = if (dialableNumber != null) Icons.Filled.Call else Icons.Filled.Edit,
          contentDescription = if (dialableNumber != null) "Call emergency contact" else "Add emergency contact",
          tint = if (dialableNumber != null) TraomError else TraomTextSecondary,
          modifier = Modifier.size(15.dp),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = "Emergency ICE",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
        color = TraomError,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = emergencyContact.ifBlank { "+ Add contact" },
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = if (emergencyContact.isNotBlank()) TraomTextPrimary else TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ProfileSegmentedTabs(
  selectedTab: ProfileTab,
  savedCount: Int,
  storiesCount: Int,
  unlockedBadgesCount: Int,
  totalBadgesCount: Int,
  onSelectTab: (ProfileTab) -> Unit,
) {
  val dockShape = RoundedCornerShape(18.dp)
  val dockRim =
    remember {
      Brush.linearGradient(listOf(TraomLiquidSpecularBright, TraomLiquidSpecularMuted))
    }
  val activeLensBrush =
    remember {
      Brush.verticalGradient(listOf(TraomLiquidActiveLensTop, TraomLiquidActiveLensBottom))
    }
  val activeLensRim =
    remember {
      Brush.linearGradient(listOf(TraomLiquidSpecularGold, TraomLiquidSpecularMuted))
    }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(dockShape)
        .background(Brush.verticalGradient(listOf(TraomLiquidNavFillTop, TraomLiquidNavFillBottom)))
        .border(1.dp, dockRim, dockShape)
        .padding(4.dp)
        .testTag("profile_segmented_tabs"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      ProfileTab.entries.forEach { tab ->
        val isSelected = tab == selectedTab
        val tabIcon =
          when (tab) {
            ProfileTab.SAVED -> Icons.Filled.Bookmark
            ProfileTab.STORIES -> Icons.Filled.AutoAwesome
            ProfileTab.BADGES -> Icons.Filled.EmojiEvents
          }
        val countLabel =
          when (tab) {
            ProfileTab.SAVED -> "$savedCount"
            ProfileTab.STORIES -> "$storiesCount"
            ProfileTab.BADGES -> "$unlockedBadgesCount/$totalBadgesCount"
          }
        val pillShape = RoundedCornerShape(14.dp)
        Box(
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 50.dp)
              .clip(pillShape)
              .then(
                if (isSelected) {
                  Modifier.background(activeLensBrush).border(1.dp, activeLensRim, pillShape)
                } else {
                  Modifier
                },
              )
              .clickable { onSelectTab(tab) }
              .testTag("profile_tab_${tab.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = tabIcon,
                contentDescription = null,
                tint = if (isSelected) TraomGold else TraomTextSecondary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                color = if (isSelected) TraomLiquidRingChampagne else TraomTextPrimary.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(modifier = Modifier.height(1.dp))
            Text(
              text = countLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
              color = if (isSelected) TraomGold else TraomTextSecondary,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
fun ProfileEmptyStoriesCard(onShareFirstStory: () -> Unit) {
  TraomLiquidGlassPanel(
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth().testTag("profile_empty_stories_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier.size(58.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(TraomLiquidIconWellTop, TraomLiquidIconWellBottom)))
            .border(1.dp, Brush.linearGradient(listOf(TraomLiquidSpecularGold, TraomLiquidSpecularMuted)), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.PhotoCamera,
          contentDescription = null,
          tint = TraomGold,
          modifier = Modifier.size(26.dp),
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = "No active stories yet",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = TraomTextPrimary,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Share a travel photo or reel from Home and track its views & likes right here.",
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(14.dp))
      Box(
        modifier =
          Modifier.heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(TraomLiquidRingAmber, TraomGold, TraomLiquidRingChampagne)))
            .clickable(onClick = onShareFirstStory)
            .testTag("profile_share_first_story_button"),
        contentAlignment = Alignment.Center,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = TraomOnGold, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Post a Travel Story",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TraomOnGold,
          )
        }
      }
    }
  }
}

@Composable
fun ProfileStoryGridCard(
  story: TravelStory,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val photoBitmap = rememberBase64ImageBitmap(story.photoBase64.takeIf { it.isNotBlank() }, targetMaxDimPx = 420)
  val isVideo = story.mediaType.equals("video", ignoreCase = true)

  Box(
    modifier =
      modifier.height(214.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(TraomLiquidObsidian)
        .border(
          1.dp,
          Brush.linearGradient(listOf(TraomLiquidSpecularGold.copy(alpha = 0.65f), TraomLiquidSpecularMuted)),
          RoundedCornerShape(18.dp),
        )
        .clickable(onClick = onClick)
        .testTag("profile_story_card_${story.id}"),
  ) {
    if (photoBitmap != null) {
      Image(
        bitmap = photoBitmap,
        contentDescription = story.location.ifBlank { "Travel story" },
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      TripCoverImage(
        coverKey = story.coverKey.ifBlank { "mountains" },
        contentDescription = story.location.ifBlank { "Travel story" },
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Deep Obsidian Scrim
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to TraomLiquidGlassPhotoOverlayTop,
              0.42f to Color.Transparent,
              1.0f to TraomLiquidGlassPhotoOverlayBottom,
            ),
          ),
    )

    // Top-Left Video or Mood Pill
    Box(
      modifier =
        Modifier.align(Alignment.TopStart)
          .padding(9.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(TraomLiquidObsidian.copy(alpha = 0.72f))
          .border(0.8.dp, TraomLiquidSpecularGold.copy(alpha = 0.6f), RoundedCornerShape(999.dp)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (isVideo) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Video story",
            tint = TraomGold,
            modifier = Modifier.size(13.dp),
          )
          Spacer(modifier = Modifier.width(2.dp))
        }
        Text(
          text = if (isVideo) "Video" else story.moodTag.ifBlank { "Story" },
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomLiquidRingChampagne,
        )
      }
    }

    // Bottom Metadata (Location, Caption, Likes & Views)
    Column(
      modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(11.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (story.location.isNotBlank()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(13.dp),
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = story.location,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      if (story.caption.isNotBlank()) {
        Text(
          text = story.caption,
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextPrimary.copy(alpha = 0.85f),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = "Likes",
            tint = TraomGold,
            modifier = Modifier.size(13.dp),
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = story.likedByUids.size.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Visibility,
            contentDescription = "Views",
            tint = TraomLiquidRingChampagne,
            modifier = Modifier.size(13.dp),
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = story.viewedByUids.size.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
        }
      }
    }
  }
}

@Composable
fun ProfileRankProgressCard(
  rank: TravelerRankInfo,
  completedTripsCount: Int,
  totalStoryViews: Int,
  totalStoryLikes: Int,
) {
  var showRoadmap by remember { mutableStateOf(false) }

  if (showRoadmap) {
    TravelerStagesRoadmapDialog(
      rank = rank,
      onDismiss = { showRoadmap = false },
    )
  }

  TraomLiquidGlassPanel(
    shape = RoundedCornerShape(22.dp),
    highlightGoldRim = true,
    onClick = { showRoadmap = true },
    modifier = Modifier.fillMaxWidth().testTag("profile_rank_progress_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Box(
          modifier =
            Modifier.size(46.dp)
              .clip(CircleShape)
              .background(Brush.verticalGradient(listOf(TraomLiquidIconWellTop, TraomLiquidIconWellBottom)))
              .border(1.2.dp, Brush.linearGradient(listOf(TraomLiquidSpecularGold, TraomLiquidSpecularMuted)), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.WorkspacePremium,
            contentDescription = "Traveler rank icon",
            tint = TraomGold,
            modifier = Modifier.size(24.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = rank.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          Text(
            text =
              if (rank.nextRankTitle != null) {
                "${(rank.nextRankXp - rank.xp).coerceAtLeast(0)} XP to ${rank.nextRankTitle}"
              } else {
                "Highest TRAOM explorer rank achieved"
              },
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Box(
        modifier =
          Modifier.clip(RoundedCornerShape(999.dp))
            .background(Brush.horizontalGradient(listOf(TraomLiquidRingAmber, TraomGold, TraomLiquidRingChampagne))),
      ) {
        Text(
          text = "${rank.xp} XP",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
          color = TraomOnGold,
          modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))
    // Custom Luminous Gold Gradient Progress Bar
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(9.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(TraomLiquidPillFill)
          .border(0.6.dp, TraomLiquidSpecularMuted, RoundedCornerShape(999.dp)),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(rank.progress.coerceIn(0.04f, 1f))
            .fillMaxHeight()
            .clip(RoundedCornerShape(999.dp))
            .background(
              Brush.horizontalGradient(
                listOf(TraomLiquidRingAmber, TraomGold, TraomLiquidRingChampagne),
              ),
            ),
      )
    }

    // Active Trip & Story Milestone Stages
    Spacer(modifier = Modifier.height(13.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StageCompactTile(
        icon = Icons.Filled.FlightTakeoff,
        label = "Trip Tag",
        stage = rank.tripStage,
        unit = "trips",
        modifier = Modifier.weight(1f),
      )
      StageCompactTile(
        icon = Icons.Filled.AutoAwesome,
        label = "Story Tag",
        stage = rank.storyStage,
        unit = "stories",
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      MiniMetricPill(label = "Completed", value = "$completedTripsCount", modifier = Modifier.weight(1f))
      MiniMetricPill(label = "Story Views", value = "$totalStoryViews", modifier = Modifier.weight(1f))
      MiniMetricPill(label = "Story Likes", value = "$totalStoryLikes", modifier = Modifier.weight(1f))
    }
  }
}

@Composable
private fun StageCompactTile(
  icon: ImageVector,
  label: String,
  stage: TravelerMilestoneStage,
  unit: String,
  modifier: Modifier = Modifier,
) {
  val nextHint =
    if (stage.nextMilestoneCount != null && stage.nextTag != null) {
      "${stage.currentCount}/${stage.nextMilestoneCount} → ${stage.nextTag}"
    } else {
      "Max stage unlocked"
    }
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(TraomLiquidPillFill)
        .border(0.8.dp, Brush.linearGradient(listOf(TraomLiquidSpecularGold.copy(alpha = 0.5f), TraomLiquidSpecularMuted)), RoundedCornerShape(14.dp))
        .padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(imageVector = icon, contentDescription = null, tint = TraomGold, modifier = Modifier.size(13.dp))
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TraomTextSecondary,
        maxLines = 1,
      )
    }
    Text(
      text = stage.currentTag,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
      color = TraomLiquidRingChampagne,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = nextHint,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = TraomTextSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun MiniMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier.clip(RoundedCornerShape(13.dp))
        .background(TraomLiquidPillFill)
        .border(0.8.dp, Brush.linearGradient(listOf(TraomLiquidSpecularBright, TraomLiquidSpecularMuted)), RoundedCornerShape(13.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = TraomGold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TraomTextSecondary,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun ProfileBadgeCard(
  badge: TravelerBadgeAchievement,
  modifier: Modifier = Modifier,
) {
  val icon: ImageVector =
    when (badge.iconKey) {
      "trip" -> Icons.Filled.FlightTakeoff
      "trophy" -> Icons.Filled.EmojiEvents
      "camera" -> Icons.Filled.PhotoCamera
      "bookmark" -> Icons.Filled.Bookmark
      "wallet" -> Icons.Filled.AccountBalanceWallet
      else -> Icons.Filled.Verified
    }

  TraomLiquidGlassPanel(
    shape = RoundedCornerShape(18.dp),
    highlightGoldRim = badge.unlocked,
    contentPadding = PaddingValues(13.dp),
    modifier = modifier.heightIn(min = 132.dp).testTag("profile_badge_${badge.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(38.dp)
              .clip(CircleShape)
              .background(
                if (badge.unlocked) {
                  Brush.verticalGradient(listOf(TraomLiquidIconWellTop, TraomLiquidIconWellBottom))
                } else {
                  Brush.verticalGradient(listOf(TraomLiquidPillFill, TraomLiquidObsidian))
                },
              )
              .border(
                1.dp,
                if (badge.unlocked) TraomLiquidSpecularGold else TraomLiquidSpecularMuted,
                CircleShape,
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (badge.unlocked) icon else Icons.Filled.Lock,
            contentDescription = badge.title,
            tint = if (badge.unlocked) TraomGold else TraomTextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(999.dp))
              .background(if (badge.unlocked) TraomLiquidGoldPillFill else TraomLiquidPillFill)
              .border(
                0.8.dp,
                if (badge.unlocked) TraomLiquidSpecularGold else TraomLiquidSpecularMuted,
                RoundedCornerShape(999.dp),
              ),
        ) {
          Text(
            text = badge.progressText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = if (badge.unlocked) TraomLiquidRingChampagne else TraomTextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(11.dp))
      Text(
        text = badge.title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = if (badge.unlocked) TraomTextPrimary else TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = badge.subtitle,
        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
        color = TraomTextSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun SettingsSectionHeader(
  title: String,
  modifier: Modifier = Modifier,
) {
  Text(
    text = title.uppercase(),
    style =
      MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        fontSize = 11.sp,
      ),
    color = TraomGold.copy(alpha = 0.85f),
    modifier = modifier.padding(start = 6.dp, top = 4.dp, bottom = 2.dp),
  )
}

@Composable
fun SettingsAccountHeaderCard(
  profile: UserProfile?,
  activePhoto: String?,
  rank: TravelerRankInfo,
  onOpenEditProfile: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val displayName = profile?.name?.ifBlank { "TRAOM Traveler" } ?: "TRAOM Traveler"
  val email = profile?.email.orEmpty()
  val traomId = profile?.traomId?.trim().orEmpty()
  val goldRing =
    remember {
      Brush.sweepGradient(listOf(TraomLiquidRingChampagne, TraomGold, TraomLiquidRingAmber, TraomLiquidRingChampagne))
    }

  TraomLiquidGlassPanel(
    shape = RoundedCornerShape(22.dp),
    highlightGoldRim = true,
    onClick = onOpenEditProfile,
    contentPadding = PaddingValues(15.dp),
    modifier = modifier.fillMaxWidth().testTag("settings_edit_profile_row"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(58.dp)
            .clip(CircleShape)
            .background(TraomLiquidObsidian)
            .border(2.dp, goldRing, CircleShape)
            .padding(3.dp),
        contentAlignment = Alignment.Center,
      ) {
        TraomAvatarBadge(
          initials = profile?.avatarInitials ?: "TR",
          size = 48.dp,
          photoBase64 = activePhoto,
        )
      }
      Spacer(modifier = Modifier.width(13.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = displayName,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (email.isNotBlank()) {
          Text(
            text = email,
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(TraomLiquidGoldPillFill)
                .border(0.7.dp, TraomLiquidSpecularGold.copy(alpha = 0.6f), RoundedCornerShape(999.dp)),
          ) {
            Text(
              text = if (traomId.isNotBlank()) "${rank.title} • $traomId" else rank.title,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
              color = TraomLiquidRingChampagne,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Box(
        modifier =
          Modifier.clip(RoundedCornerShape(12.dp))
            .background(Brush.horizontalGradient(listOf(TraomLiquidRingAmber, TraomGold, TraomLiquidRingChampagne))),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = "Edit Profile",
            tint = TraomOnGold,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Edit",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TraomOnGold,
          )
        }
      }
    }
  }
}

@Composable
fun SettingsAppearanceCard() {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val isDarkTheme by TraomThemeState.isDarkFlow.collectAsStateWithLifecycle()

  val applyDarkTheme: (Boolean) -> Unit = { targetDark ->
    TraomThemeState.applyDark(targetDark)
    runCatching { TraomThemePreferences.saveIsDark(context, targetDark) }
    runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
  }

  val pillContainerFill by
    animateColorAsState(
      targetValue = TraomLiquidIconWellTop,
      animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
      label = "settings_theme_pill_fill",
    )
  val pillContainerBorder by
    animateColorAsState(
      targetValue = if (isDarkTheme) TraomGold.copy(alpha = 0.42f) else TraomBorder,
      animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
      label = "settings_theme_pill_border",
    )

  TraomLiquidGlassPanel(
    shape = RoundedCornerShape(22.dp),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    modifier = Modifier.fillMaxWidth().testTag("settings_appearance_card"),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 60.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable { applyDarkTheme(!isDarkTheme) }
          .padding(vertical = 8.dp)
          .testTag("settings_appearance_row"),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SettingsIconWell(
        icon = if (isDarkTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
        tint = TraomGold,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "App Theme",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = TraomTextPrimary,
        )
        Text(
          text = if (isDarkTheme) "Black & Gold (Dark Mode)" else "Cream & Gold (Light Mode)",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))

      // Dual unmistakable Sun (Cream) / Moon (Black) selector pill
      Row(
        modifier =
          Modifier.clip(CircleShape)
            .background(pillContainerFill)
            .border(1.dp, pillContainerBorder, CircleShape)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        val lightSelected = !isDarkTheme
        val lightBg by
          animateColorAsState(
            targetValue = if (lightSelected) TraomGold else Color.Transparent,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "theme_light_segment_bg",
          )
        val darkBg by
          animateColorAsState(
            targetValue = if (isDarkTheme) TraomGold else Color.Transparent,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "theme_dark_segment_bg",
          )

        Surface(
          onClick = { applyDarkTheme(false) },
          shape = CircleShape,
          color = lightBg,
          modifier = Modifier.size(48.dp).testTag("settings_theme_light_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.LightMode,
              contentDescription = "Cream & Gold Light Mode",
              tint = if (lightSelected) TraomOnGold else TraomGold,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        Surface(
          onClick = { applyDarkTheme(true) },
          shape = CircleShape,
          color = darkBg,
          modifier = Modifier.size(48.dp).testTag("settings_theme_dark_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.DarkMode,
              contentDescription = "Black & Gold Dark Mode",
              tint = if (isDarkTheme) TraomOnGold else TraomGold,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun SettingsPrivacySocialCard(
  followersCount: Int,
  followingCount: Int,
  onOpenTravelCircle: () -> Unit,
  isDiscoverableInSearch: Boolean,
  onToggleDiscoverableInSearch: (Boolean) -> Unit,
  blockedCount: Int,
  onOpenBlockedUsers: () -> Unit,
) {
  TraomLiquidGlassPanel(
    shape = RoundedCornerShape(22.dp),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    modifier = Modifier.fillMaxWidth().testTag("profile_settings_group_card"),
  ) {
    SettingsActionRow(
      icon = Icons.Filled.Group,
      title = "Travel Circle & Followers",
      subtitle = "$followersCount Followers • $followingCount Following • Find friends",
      testTag = "settings_travel_circle_row",
      onClick = onOpenTravelCircle,
    )
    SettingsGlassDivider()

    Row(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 60.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable { onToggleDiscoverableInSearch(!isDiscoverableInSearch) }
          .padding(vertical = 10.dp)
          .testTag("settings_discoverable_toggle_row"),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SettingsIconWell(icon = Icons.Filled.Visibility, tint = TraomGold)
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Discoverable in Search",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = TraomTextPrimary,
        )
        Text(
          text =
            if (isDiscoverableInSearch) "Visible in Travel Circle so friends can find you"
            else "Hidden from public search (trip crews can still follow)",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Switch(
        checked = isDiscoverableInSearch,
        onCheckedChange = onToggleDiscoverableInSearch,
        modifier = Modifier.testTag("settings_discoverable_switch"),
        colors =
          SwitchDefaults.colors(
            checkedThumbColor = TraomOnGold,
            checkedTrackColor = TraomGold,
            uncheckedThumbColor = TraomTextSecondary,
            uncheckedTrackColor = TraomLiquidPillFill,
            uncheckedBorderColor = TraomLiquidSpecularMuted,
          ),
      )
    }
    SettingsGlassDivider()

    SettingsActionRow(
      icon = Icons.Filled.GppGood,
      title = "Safety & Blocked Users",
      subtitle =
        if (blockedCount == 0) "No blocked travelers • Community protection"
        else "$blockedCount blocked traveler${if (blockedCount == 1) "" else "s"} • Tap to manage",
      badgeText = if (blockedCount > 0) "$blockedCount" else null,
      badgeHighlighted = blockedCount > 0,
      testTag = "settings_blocked_users_row",
      onClick = onOpenBlockedUsers,
    )
  }
}

@Composable
fun SettingsSupportAboutCard(
  onOpenFeedback: () -> Unit,
  onOpenPrivacyPolicy: () -> Unit,
  onOpenAboutTraom: () -> Unit,
) {
  TraomLiquidGlassPanel(
    shape = RoundedCornerShape(22.dp),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    modifier = Modifier.fillMaxWidth().testTag("settings_support_about_card"),
  ) {
    SettingsActionRow(
      icon = Icons.Filled.RateReview,
      title = "Send Feedback & Ratings",
      subtitle = "Share ideas to shape upcoming TRAOM updates",
      testTag = "profile_feedback_card",
      onClick = onOpenFeedback,
    )
    SettingsGlassDivider()

    SettingsActionRow(
      icon = Icons.Filled.Policy,
      title = "Privacy Policy & Terms",
      subtitle = "Terms & Conditions • Data safety • Deletion rights",
      testTag = "settings_privacy_policy_row",
      onClick = onOpenPrivacyPolicy,
    )
    SettingsGlassDivider()

    SettingsActionRow(
      icon = Icons.Filled.Info,
      title = "About TRAOM",
      subtitle = "Our story, mission & traveler support",
      badgeText = "V${BuildConfig.VERSION_NAME}",
      badgeHighlighted = true,
      testTag = "settings_about_traom_row",
      onClick = onOpenAboutTraom,
    )
  }
}

@Composable
fun SettingsAccountActionsCard(
  onSignOutClick: () -> Unit,
  onDeleteAccountClick: () -> Unit,
) {
  TraomLiquidGlassPanel(
    shape = RoundedCornerShape(22.dp),
    accentTint = TraomError,
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    modifier = Modifier.fillMaxWidth().testTag("settings_account_actions_card"),
  ) {
    SettingsActionRow(
      icon = Icons.AutoMirrored.Filled.Logout,
      title = "Sign Out",
      subtitle = "Log out or switch to another Google account",
      iconTint = TraomError,
      titleColor = TraomTextPrimary,
      testTag = "sign_out_button",
      onClick = onSignOutClick,
    )
    SettingsGlassDivider()

    SettingsActionRow(
      icon = Icons.Filled.DeleteForever,
      title = "Delete Account & Cloud Data",
      subtitle = "Permanently remove your profile, chats & trips",
      iconTint = TraomError,
      titleColor = TraomError,
      testTag = "delete_account_button",
      onClick = onDeleteAccountClick,
    )
  }
}

@Composable
private fun SettingsGlassDivider() {
  HorizontalDivider(
    color = TraomLiquidSpecularMuted.copy(alpha = 0.55f),
    thickness = 0.8.dp,
  )
}

@Composable
private fun SettingsIconWell(
  icon: ImageVector,
  tint: Color,
) {
  Box(
    modifier =
      Modifier.size(40.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(Brush.verticalGradient(listOf(TraomLiquidIconWellTop, TraomLiquidIconWellBottom)))
        .border(0.9.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(19.dp),
    )
  }
}

@Composable
private fun SettingsActionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  testTag: String,
  onClick: () -> Unit,
  iconTint: Color = TraomGold,
  titleColor: Color = TraomTextPrimary,
  badgeText: String? = null,
  badgeHighlighted: Boolean = false,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 60.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 10.dp)
        .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    SettingsIconWell(icon = icon, tint = iconTint)
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = titleColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (!badgeText.isNullOrBlank()) {
      Spacer(modifier = Modifier.width(8.dp))
      Box(
        modifier =
          Modifier.clip(RoundedCornerShape(999.dp))
            .background(if (badgeHighlighted) TraomLiquidGoldPillFill else TraomLiquidPillFill)
            .border(
              0.8.dp,
              if (badgeHighlighted) TraomLiquidSpecularGold.copy(alpha = 0.65f) else TraomLiquidSpecularMuted,
              RoundedCornerShape(999.dp),
            ),
      ) {
        Text(
          text = badgeText,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
          color = if (badgeHighlighted) TraomLiquidRingChampagne else TraomTextSecondary,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }
    Spacer(modifier = Modifier.width(4.dp))
    Icon(
      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = "Open $title",
      tint = iconTint.copy(alpha = 0.85f),
      modifier = Modifier.size(20.dp),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileDialog(
  email: String,
  initials: String,
  activePhoto: String?,
  photoEdited: Boolean,
  name: String,
  phone: String,
  age: String,
  gender: String,
  status: String,
  upiId: String,
  emergencyContact: String,
  travelStyles: List<String>,
  onNameChange: (String) -> Unit,
  onPhoneChange: (String) -> Unit,
  onAgeChange: (String) -> Unit,
  onGenderChange: (String) -> Unit,
  onStatusChange: (String) -> Unit,
  onUpiIdChange: (String) -> Unit,
  onEmergencyContactChange: (String) -> Unit,
  onToggleTravelStyle: (String) -> Unit,
  onPickPhoto: () -> Unit,
  onRemovePhoto: () -> Unit,
  onSave: () -> Unit,
  onDismiss: () -> Unit,
) {
  val genderOptions = listOf("Male", "Female", "Non-binary", "Other")
  var revealEmail by remember { mutableStateOf(false) }
  var revealPhone by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = true,
      ),
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
      modifier =
        Modifier.safeDrawingPadding()
          .padding(horizontal = 14.dp, vertical = 10.dp)
          .widthIn(max = 520.dp)
          .fillMaxWidth()
          .fillMaxHeight(0.84f),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Pinned Header
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Edit Traveler Profile",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
            Text(
              text = "Synced securely across all your group trips",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp).testTag("close_edit_profile_dialog"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Close edit profile", tint = TraomTextPrimary)
          }
        }

        HorizontalDivider(color = TraomBorder.copy(alpha = 0.6f))

        // Scrollable Form Body (strictly bounded by weight(1f) so footer never clips)
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 18.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Avatar + Photo Controls (Stacked vertically so neither button ever clips on narrow phones)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            TraomAvatarBadge(
              initials = initials,
              size = 68.dp,
              photoBase64 = activePhoto,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = onPickPhoto,
                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp).testTag("pick_profile_photo_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TraomGold),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = TraomGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (!activePhoto.isNullOrBlank()) "Change Photo" else "Add Photo",
                  color = TraomGold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (!activePhoto.isNullOrBlank()) {
                OutlinedButton(
                  onClick = onRemovePhoto,
                  modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp).testTag("remove_profile_photo_button"),
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, TraomError.copy(alpha = 0.65f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                  Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove photo", tint = TraomError, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Remove Photo",
                    color = TraomError,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              if (photoEdited) {
                Text(
                  text = "Photo updated — tap Save Profile below.",
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomGold,
                )
              }
            }
          }

          // Verified Google Email (Hidden by default for privacy)
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.Email, contentDescription = "Verified Google email", tint = TraomGold, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("Verified Google Email • Private", style = MaterialTheme.typography.labelSmall, color = TraomTextSecondary)
                Text(
                  text =
                    if (revealEmail) {
                      email.ifBlank { "Signed in via Google" }
                    } else {
                      maskEmailForPrivacy(email)
                    },
                  style = MaterialTheme.typography.bodyMedium,
                  color = TraomTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (email.isNotBlank()) {
                IconButton(
                  onClick = { revealEmail = !revealEmail },
                  modifier = Modifier.size(48.dp).testTag("toggle_profile_email_visibility"),
                ) {
                  Icon(
                    imageVector = if (revealEmail) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (revealEmail) "Hide email" else "Show email",
                    tint = TraomTextSecondary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }

          TraomTextField(
            value = name,
            onValueChange = onNameChange,
            label = "Full Name",
            placeholder = "Your display name",
            leadingIcon = Icons.Filled.Badge,
            testTag = "profile_name_input",
          )
          TraomTextField(
            value = phone,
            onValueChange = onPhoneChange,
            label = "Phone Number (Hidden on Profile)",
            placeholder = "Enter phone number",
            leadingIcon = Icons.Filled.Phone,
            trailingIcon = {
              IconButton(
                onClick = { revealPhone = !revealPhone },
                modifier = Modifier.size(48.dp).testTag("toggle_profile_phone_visibility"),
              ) {
                Icon(
                  imageVector = if (revealPhone) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = if (revealPhone) "Hide phone number" else "Show phone number",
                  tint = TraomTextSecondary,
                  modifier = Modifier.size(18.dp),
                )
              }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            visualTransformation = if (revealPhone) VisualTransformation.None else PasswordVisualTransformation(),
            testTag = "profile_phone_input",
          )
          TraomTextField(
            value = age,
            onValueChange = onAgeChange,
            label = "Age",
            placeholder = "24",
            leadingIcon = Icons.Filled.Cake,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            testTag = "profile_age_input",
          )

          // Gender Chips
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Gender", style = MaterialTheme.typography.labelMedium, color = TraomTextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(genderOptions) { option ->
                val selected = gender.equals(option, ignoreCase = true)
                FilterChip(
                  selected = selected,
                  onClick = { onGenderChange(if (selected) "" else option) },
                  label = { Text(option) },
                  modifier = Modifier.testTag("profile_gender_${option.lowercase()}"),
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = TraomGold,
                      selectedLabelColor = TraomOnGold,
                      containerColor = TraomSurfaceElevated,
                      labelColor = TraomTextSecondary,
                    ),
                  border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
                )
              }
            }
          }

          TraomTextField(
            value = status,
            onValueChange = onStatusChange,
            label = "Travel Bio / Status",
            placeholder = "Ready for the next adventure",
            testTag = "profile_status_input",
          )
          Spacer(modifier = Modifier.height(6.dp))
        }

        // Pinned Bottom Save Footer (always fully visible above nav bar & keyboard)
        HorizontalDivider(color = TraomBorder.copy(alpha = 0.6f))
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(TraomSurface)
              .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
          TraomPrimaryButton(
            text = "Save Profile",
            leadingIcon = Icons.Filled.Save,
            enabled = name.trim().isNotEmpty(),
            testTag = "profile_save_button",
            onClick = onSave,
          )
        }
      }
    }
  }
}

private fun maskEmailForPrivacy(email: String): String {
  val trimmed = email.trim()
  if (trimmed.isBlank()) return "Hidden for privacy"
  val atIdx = trimmed.indexOf('@')
  if (atIdx <= 1) return "••••••@••••"
  val local = trimmed.substring(0, atIdx)
  val domain = trimmed.substring(atIdx + 1)
  val visiblePrefix = local.take(2)
  return "$visiblePrefix••••••@$domain"
}

@Composable
fun SignOutConfirmDialog(
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TraomSurface,
    titleContentColor = TraomTextPrimary,
    textContentColor = TraomTextSecondary,
    title = {
      Text(
        text = "Sign out of TRAOM?",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = TraomTextPrimary,
      )
    },
    text = {
      Text(
        text = "Your trips, shared wallets, saved itineraries, and profile will stay safely synced in the cloud whenever you sign back in.",
        style = MaterialTheme.typography.bodyMedium,
        color = TraomTextSecondary,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = TraomError, contentColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("confirm_sign_out_button"),
      ) {
        Text("Sign Out", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("cancel_sign_out_button"),
      ) {
        Text("Stay Signed In", color = TraomGold, fontWeight = FontWeight.SemiBold)
      }
    },
  )
}
