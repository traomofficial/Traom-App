package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.Settings
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.BuildConfig
import com.example.data.model.AdminRole
import com.example.data.model.AppReleaseConfig
import com.example.data.model.SavedItinerary
import com.example.data.model.TravelStory
import com.example.data.model.TravelerBadge
import com.example.data.model.UserFollow
import com.example.data.model.UserProfile
import com.example.notifications.TraomNotificationHelper
import com.example.ui.components.BlockedUsersManagerDialog
import com.example.ui.components.DeleteAccountConfirmDialog
import com.example.ui.components.LiquidStaggeredReveal
import com.example.ui.components.OwnerAppUpdateControlCard
import com.example.ui.components.AboutTraomDialog
import com.example.ui.components.CirclePhotoPositionDialog
import com.example.ui.components.CoverPhotoPositionDialog
import com.example.ui.components.PrivacyPolicyTermsDialog
import com.example.ui.components.TravelCircleDialog
import com.example.ui.components.TravelCircleTab
import com.example.ui.components.TraomAvatarBadge
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomLiquidAmbientBackdrop
import com.example.ui.components.TraomLiquidGlassPanel
import com.example.ui.components.TraomTopBar
import com.example.ui.components.TripCoverImage
import com.example.ui.components.decodeBitmapFromUri
import com.example.ui.components.traomResponsiveScreen
import com.example.ui.components.uriToBase64
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomLiquidGlassBottom
import com.example.ui.theme.TraomLiquidGlassTop
import com.example.ui.theme.TraomLiquidSpecularBright
import com.example.ui.theme.TraomLiquidSpecularMuted
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.viewmodel.UiState
import com.example.util.shareTravelerCardAsPhoto

private data class ProfileGalleryTarget(
  val title: String,
  val subtitle: String,
  val highlight: String,
  val coverKey: String,
  val primaryPhotoUrl: String,
  val mainWikiTitle: String,
  val nearbySpots: List<NearbyAttraction>,
  val savedItinerarySteps: List<String> = emptyList(),
  val initialSpot: NearbyAttraction? = null,
)

private fun resolveSavedPlaceContext(
  rawLabel: String,
): Triple<ExploreDestination?, NearbyAttraction?, String> {
  val trimmed = rawLabel.trim()
  if (trimmed.contains(" • ")) {
    val parentName = trimmed.substringBefore(" • ").trim()
    val spotName = trimmed.substringAfter(" • ").trim()
    val parentDest = OnlineDestinationPriceCache.findDestinationMatch(parentName)
    val matchedSpot =
      parentDest?.nearbyHighlights?.firstOrNull {
        it.name.equals(spotName, ignoreCase = true) ||
          it.name.contains(spotName, ignoreCase = true) ||
          spotName.contains(it.name, ignoreCase = true)
      } ?: NearbyAttraction(
        name = spotName,
        wikiTitle = spotName,
        distance = "Nearby Stop",
        tag = "Saved Spot",
        description = "Pinned nearby attraction around $parentName.",
      )
    return Triple(parentDest, matchedSpot, parentDest?.wikiTitle ?: spotName)
  }
  val dest = OnlineDestinationPriceCache.findDestinationMatch(trimmed)
  return Triple(dest, null, dest?.wikiTitle ?: trimmed)
}

@Composable
fun ProfileSettingsScreen(
  profileState: UiState<UserProfile?>,
  tripsCount: Int,
  estimatesCount: Int,
  onSaveProfile: (
    name: String,
    phone: String,
    age: String,
    gender: String,
    status: String,
    photoBase64: String?,
    upiId: String,
    emergencyContact: String,
    travelStyles: List<String>,
    onSaved: () -> Unit,
  ) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
  completedTripsCount: Int = 0,
  myStories: List<TravelStory> = emptyList(),
  onOpenStory: (TravelStory) -> Unit = {},
  onShareFirstStory: () -> Unit = {},
  savedItineraries: List<SavedItinerary> = emptyList(),
  onRemoveSavedItinerary: (SavedItinerary) -> Unit = {},
  onRemoveFeaturedPlace: () -> Unit = {},
  onOpenFeedback: () -> Unit = {},
  isAppOwner: Boolean = false,
  adminRole: AdminRole = if (isAppOwner) AdminRole.OWNER else AdminRole.NONE,
  appReleaseConfig: AppReleaseConfig? = null,
  onPublishAppUpdate: (
    latestVersionCode: Int,
    latestVersionName: String,
    title: String,
    message: String,
    whatsNew: String,
    updateUrl: String,
    forceUpdate: Boolean,
    onComplete: (Boolean, String) -> Unit,
  ) -> Unit = { _, _, _, _, _, _, _, _ -> },
  onClearAppUpdate: (onComplete: (Boolean, String) -> Unit) -> Unit = {},
  blockedUids: List<String> = emptyList(),
  travelers: List<TravelerBadge> = emptyList(),
  onUnblockUser: (uid: String, name: String) -> Unit = { _, _ -> },
  onDeleteAccount: (onComplete: (Boolean, String) -> Unit) -> Unit = {},
  onUpdateCoverPhoto: (coverPhotoBase64: String) -> Unit = {},
  currentUserId: String = "",
  myFollowers: List<UserFollow> = emptyList(),
  myFollowing: List<UserFollow> = emptyList(),
  pendingFollowRequests: List<UserFollow> = emptyList(),
  sentFollowRequests: List<UserFollow> = emptyList(),
  onFollowUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onUnfollowUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onRemoveFollower: (followerUid: String, followerName: String) -> Unit = { _, _ -> },
  onAcceptFollowRequest: (followerUid: String, followerName: String) -> Unit = { _, _ -> },
  onDeclineFollowRequest: (followerUid: String, followerName: String) -> Unit = { _, _ -> },
  onCancelFollowRequest: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onSearchByTraomId: (String) -> Unit = {},
  isDiscoverableInSearch: Boolean = true,
  onToggleDiscoverableInSearch: (Boolean) -> Unit = {},
  onOpenTravelerProfile: ((uid: String, fallbackName: String) -> Unit)? = null,
  onRefreshTraomId: () -> Unit = {},
  onOpenDirectChat: ((peerUid: String, peerName: String) -> Unit)? = null,
  onSettingsOpenChange: (Boolean) -> Unit = {},
  onOpenOwnerCommandCenter: () -> Unit = {},
) {
  val context = LocalContext.current
  val profile = (profileState as? UiState.Success)?.data
  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var age by remember { mutableStateOf("") }
  var gender by remember { mutableStateOf("") }
  var status by remember { mutableStateOf("") }
  var upiId by remember { mutableStateOf("") }
  var emergencyContact by remember { mutableStateOf("") }
  var travelStyles by remember { mutableStateOf<List<String>>(emptyList()) }
  var draftPhotoBase64 by remember { mutableStateOf<String?>(null) }
  var photoEdited by remember { mutableStateOf(false) }
  var draftCoverPhotoBase64 by remember { mutableStateOf<String?>(null) }
  var coverPhotoEdited by remember { mutableStateOf(false) }
  var savedNotificationName by remember { mutableStateOf<String?>(null) }
  var pendingPreviewUpdateConfig by remember { mutableStateOf<AppReleaseConfig?>(null) }
  var openPlaceDialogTarget by remember { mutableStateOf<ProfileGalleryTarget?>(null) }
  var selectedTab by remember { mutableStateOf(ProfileTab.SAVED) }
  var showSettingsSheet by remember { mutableStateOf(false) }
  var showEditProfileDialog by remember { mutableStateOf(false) }
  var showSignOutDialog by remember { mutableStateOf(false) }
  var showBlockedUsersDialog by remember { mutableStateOf(false) }
  var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
  var showAboutTraomDialog by remember { mutableStateOf(false) }
  var travelCircleTab by remember { mutableStateOf<TravelCircleTab?>(null) }
  var showDeleteAccountDialog by remember { mutableStateOf(false) }
  var isDeletingAccount by remember { mutableStateOf(false) }
  var deleteAccountError by remember { mutableStateOf<String?>(null) }
  var notificationsEnabled by remember {
    mutableStateOf(TraomNotificationHelper.hasNotificationPermission(context))
  }

  LaunchedEffect(showSettingsSheet) {
    onSettingsOpenChange(showSettingsSheet)
    if (showSettingsSheet) {
      notificationsEnabled = TraomNotificationHelper.hasNotificationPermission(context)
    }
  }
  androidx.compose.runtime.DisposableEffect(Unit) {
    onDispose { onSettingsOpenChange(false) }
  }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      notificationsEnabled = granted || TraomNotificationHelper.hasNotificationPermission(context)
      val savedName = savedNotificationName
      val previewCfg = pendingPreviewUpdateConfig
      if (granted && previewCfg != null) {
        TraomNotificationHelper.showAppUpdateNotification(context, previewCfg)
        pendingPreviewUpdateConfig = null
      } else if (granted && savedName != null) {
        TraomNotificationHelper.showProfileSavedNotification(context, savedName)
      }
    }

  LaunchedEffect(
    profile?.uid,
    profile?.name,
    profile?.phone,
    profile?.age,
    profile?.gender,
    profile?.status,
    profile?.upiId,
    profile?.emergencyContact,
    profile?.travelStyles,
    profile?.photoBase64,
    profile?.coverPhotoBase64,
  ) {
    if (profile != null) {
      name = profile.name
      phone = profile.phone
      age = profile.age
      gender = profile.gender
      status =
        profile.status.trim()
          .takeUnless { it.equals("Ready for group adventures", ignoreCase = true) }
          .orEmpty()
      upiId = profile.upiId
      emergencyContact = profile.emergencyContact
      travelStyles = profile.travelStyles
      if (!photoEdited) {
        draftPhotoBase64 = profile.photoBase64
      }
      if (!coverPhotoEdited) {
        draftCoverPhotoBase64 = profile.coverPhotoBase64
      }
    }
  }

  val saveProfileAction: (String?) -> Unit = { explicitPhotoOverride ->
    val trimmedName = name.trim().ifBlank { profile?.name?.trim().orEmpty() }
    if (trimmedName.isNotEmpty()) {
      val photoPayload =
        explicitPhotoOverride ?: if (photoEdited) (draftPhotoBase64 ?: "") else null
      onSaveProfile(
        trimmedName,
        phone.trim(),
        age.trim(),
        gender.trim(),
        status.trim(),
        photoPayload,
        upiId.trim(),
        emergencyContact.trim(),
        travelStyles,
      ) {
        savedNotificationName = trimmedName
        if (TraomNotificationHelper.hasNotificationPermission(context)) {
          TraomNotificationHelper.showProfileSavedNotification(context, trimmedName)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
      }
      photoEdited = false
      showEditProfileDialog = false
    }
  }

  val scope = rememberCoroutineScope()
  var pendingDpPositionBitmap by remember { mutableStateOf<Bitmap?>(null) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          val decoded =
            withContext(Dispatchers.IO) {
              decodeBitmapFromUri(context, uri, targetMaxDim = 1200)
            }
          if (decoded != null) {
            pendingDpPositionBitmap = decoded
          } else {
            android.widget.Toast.makeText(
              context,
              "Couldn't load that image — please try another photo",
              android.widget.Toast.LENGTH_SHORT,
            ).show()
          }
        }
      }
    }

  val launchPhotoPicker: () -> Unit = {
    photoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
    )
  }

  pendingDpPositionBitmap?.let { dpBitmap ->
    CirclePhotoPositionDialog(
      sourceBitmap = dpBitmap,
      title = "Position Profile Photo",
      subtitle = "Drag or pinch to frame your circular DP",
      saveLabel = "Save DP",
      onDismiss = { pendingDpPositionBitmap = null },
      onChangePhoto = {
        pendingDpPositionBitmap = null
        launchPhotoPicker()
      },
      onSaveEncodedPhoto = { encoded ->
        pendingDpPositionBitmap = null
        draftPhotoBase64 = encoded
        photoEdited = true
        if (!showEditProfileDialog && name.trim().isNotEmpty()) {
          saveProfileAction(encoded)
        }
      },
    )
  }

  var pendingCoverPositionBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var lastOriginalCoverBitmap by remember { mutableStateOf<Bitmap?>(null) }

  val coverPhotoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          val decoded =
            withContext(Dispatchers.IO) {
              decodeBitmapFromUri(context, uri, targetMaxDim = 1440)
            }
          if (decoded != null) {
            lastOriginalCoverBitmap = decoded
            pendingCoverPositionBitmap = decoded
          } else {
            android.widget.Toast.makeText(
              context,
              "Couldn't load that image — please try another photo",
              android.widget.Toast.LENGTH_SHORT,
            ).show()
          }
        }
      }
    }

  val launchCoverPhotoPicker: () -> Unit = {
    coverPhotoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
    )
  }

  val activePhoto = if (photoEdited) draftPhotoBase64 else (profile?.photoBase64 ?: draftPhotoBase64)
  val activeCoverPhoto =
    if (coverPhotoEdited) draftCoverPhotoBase64 else (profile?.coverPhotoBase64 ?: draftCoverPhotoBase64)

  val openCoverRepositionEditor: () -> Unit = {
    val cachedOriginal = lastOriginalCoverBitmap
    val savedCover = activeCoverPhoto.orEmpty()
    if (cachedOriginal != null) {
      pendingCoverPositionBitmap = cachedOriginal
    } else if (savedCover.isNotBlank()) {
      scope.launch {
        val decoded =
          withContext(Dispatchers.IO) {
            runCatching {
              val raw = Base64.decode(savedCover, Base64.DEFAULT)
              BitmapFactory.decodeByteArray(raw, 0, raw.size)
            }.getOrNull()
          }
        if (decoded != null) {
          pendingCoverPositionBitmap = decoded
        } else {
          launchCoverPhotoPicker()
        }
      }
    } else {
      launchCoverPhotoPicker()
    }
  }

  pendingCoverPositionBitmap?.let { editorBitmap ->
    CoverPhotoPositionDialog(
      sourceBitmap = editorBitmap,
      onDismiss = { pendingCoverPositionBitmap = null },
      onChangePhoto = {
        pendingCoverPositionBitmap = null
        launchCoverPhotoPicker()
      },
      onSaveEncodedCover = { encoded ->
        pendingCoverPositionBitmap = null
        draftCoverPhotoBase64 = encoded
        coverPhotoEdited = true
        onUpdateCoverPhoto(encoded)
        coverPhotoEdited = false
      },
    )
  }
  val travelerRank =
    remember(tripsCount, completedTripsCount, myStories.size, savedItineraries.size, estimatesCount, profile) {
      computeTravelerRank(
        tripsCount = tripsCount,
        completedTripsCount = completedTripsCount,
        storiesCount = myStories.size,
        savedPlacesCount = savedItineraries.size,
        estimatesCount = estimatesCount,
        hasCompleteProfile = isTravelerProfileComplete(profile),
      )
    }
  val achievements =
    remember(tripsCount, completedTripsCount, myStories.size, savedItineraries.size, estimatesCount, profile) {
      computeTravelerAchievements(
        tripsCount = tripsCount,
        completedTripsCount = completedTripsCount,
        storiesCount = myStories.size,
        savedPlacesCount = savedItineraries.size,
        estimatesCount = estimatesCount,
        profile = profile,
      )
    }
  val unlockedBadgesCount = remember(achievements) { achievements.count { it.unlocked } }
  val totalStoryViews = remember(myStories) { myStories.sumOf { it.viewedByUids.size } }
  val totalStoryLikes = remember(myStories) { myStories.sumOf { it.likedByUids.size } }

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier = Modifier.fillMaxSize().statusBarsPadding().imePadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      TraomTopBar(
        title = "Profile",
        subtitle = null,
        trailing = {
          IconButton(
            onClick = { showSettingsSheet = true },
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .border(
                  1.dp,
                  Brush.linearGradient(listOf(TraomLiquidSpecularBright, TraomLiquidSpecularMuted)),
                  CircleShape,
                )
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(TraomLiquidGlassTop, TraomLiquidGlassBottom)))
                .testTag("profile_settings_gear_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Settings,
              contentDescription = "Settings",
              tint = TraomGold,
            )
          }
        },
      )

      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        val notifiedName = savedNotificationName
        if (notifiedName != null) {
          item(key = "profile_saved_banner") {
            Surface(
              color = TraomSuccess.copy(alpha = 0.14f),
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.2.dp, TraomSuccess),
              modifier = Modifier.fillMaxWidth().testTag("profile_saved_notification_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Icon(
                  imageVector = Icons.Filled.NotificationsActive,
                  contentDescription = "Profile Saved Notification",
                  tint = TraomSuccess,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Profile Saved",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomSuccess,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "Hi $notifiedName, your profile details, photo & travel essentials are synced.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextPrimary,
                  )
                }
                IconButton(
                  onClick = { savedNotificationName = null },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss notification",
                    tint = TraomTextSecondary,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }

        // 1. Cinematic Liquid Glass Traveler Passport Hero Card
        item(key = "profile_hero") {
          LiquidStaggeredReveal(delayMillis = 0) {
            ProfileHeroCard(
              profile = profile,
              activePhoto = activePhoto,
              activeCoverPhoto = activeCoverPhoto,
              rank = travelerRank,
              tripsCount = tripsCount,
              storiesCount = myStories.size,
              savedCount = savedItineraries.size,
              estimatesCount = estimatesCount,
              onPickPhoto = launchPhotoPicker,
              onPickCoverPhoto = launchCoverPhotoPicker,
              onRepositionCoverPhoto = openCoverRepositionEditor,
              onRemoveCoverPhoto = {
                lastOriginalCoverBitmap = null
                draftCoverPhotoBase64 = ""
                coverPhotoEdited = false
                onUpdateCoverPhoto("")
              },
              onOpenEditProfile = { showEditProfileDialog = true },
              onShareProfile = {
                scope.launch {
                  shareTravelerCardAsPhoto(
                    context = context,
                    profile = profile,
                    activePhotoBase64 = activePhoto,
                    rank = travelerRank,
                    tripsCount = tripsCount,
                    storiesCount = myStories.size,
                    savedCount = savedItineraries.size,
                    estimatesCount = estimatesCount,
                  )
                }
              },
              followersCount = myFollowers.size,
              followingCount = myFollowing.size,
              pendingFollowRequestsCount = pendingFollowRequests.size,
              onOpenFollowers = { travelCircleTab = TravelCircleTab.FOLLOWERS },
              onOpenFollowing = { travelCircleTab = TravelCircleTab.FOLLOWING },
              onOpenFindFriends = { travelCircleTab = TravelCircleTab.FIND },
              onRefreshTraomId = onRefreshTraomId,
            )
          }
        }

        if (pendingFollowRequests.isNotEmpty()) {
          item(key = "profile_pending_follow_requests") {
            val travelerByUid = remember(travelers) { travelers.associateBy { it.uid } }
            TraomLiquidGlassPanel(
              shape = RoundedCornerShape(22.dp),
              highlightGoldRim = true,
              contentPadding = PaddingValues(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("profile_follow_requests_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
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
                      imageVector = Icons.Filled.PersonAdd,
                      contentDescription = "Pending follow requests",
                      tint = TraomGold,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "Follow Requests (${pendingFollowRequests.size})",
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = TraomGold,
                    )
                  }
                  if (pendingFollowRequests.size > 3) {
                    TextButton(
                      onClick = { travelCircleTab = TravelCircleTab.FOLLOWERS },
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                      Text("View All", color = TraomGold, fontWeight = FontWeight.Bold)
                    }
                  }
                }
                pendingFollowRequests.take(3).forEach { req ->
                  val badge = travelerByUid[req.followerUid]
                  val reqName = badge?.name?.ifBlank { req.followerName } ?: req.followerName.ifBlank { "TRAOM Traveler" }
                  Surface(
                    color = TraomSurface.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.9.dp, TraomGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().testTag("profile_follow_req_row_${req.followerUid}"),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Box(
                        modifier =
                          Modifier.clickable(enabled = onOpenTravelerProfile != null) {
                            onOpenTravelerProfile?.invoke(req.followerUid, reqName)
                          }
                      ) {
                        TraomAvatarBadge(
                          initials = badge?.avatarInitials ?: reqName.take(2),
                          size = 38.dp,
                          highlighted = true,
                          photoBase64 = badge?.photoBase64,
                          isOnline = if (isAppOwner) badge?.isOnline == true else null,
                        )
                      }
                      Spacer(modifier = Modifier.width(10.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = reqName,
                          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                          color = TraomTextPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = "Wants to follow you",
                          style = MaterialTheme.typography.labelSmall,
                          color = TraomGold,
                          maxLines = 1,
                        )
                      }
                      Spacer(modifier = Modifier.width(6.dp))
                      Button(
                        onClick = { onAcceptFollowRequest(req.followerUid, reqName) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp).testTag("profile_accept_follow_${req.followerUid}"),
                      ) {
                        Text("Accept", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                      }
                      Spacer(modifier = Modifier.width(6.dp))
                      OutlinedButton(
                        onClick = { onDeclineFollowRequest(req.followerUid, reqName) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TraomError.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp).testTag("profile_decline_follow_${req.followerUid}"),
                      ) {
                        Text("Decline", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // 2. Liquid Glass Segmented Tabs (Saved | My Stories | Badges)
        item(key = "profile_tabs") {
          LiquidStaggeredReveal(delayMillis = 70) {
            ProfileSegmentedTabs(
              selectedTab = selectedTab,
              savedCount = savedItineraries.size,
              storiesCount = myStories.size,
              unlockedBadgesCount = unlockedBadgesCount,
              totalBadgesCount = achievements.size,
              onSelectTab = { selectedTab = it },
            )
          }
        }

        if (selectedTab == ProfileTab.SAVED) {
          item(key = "saved_header") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bookmark, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Saved Destinations & Itineraries",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = TraomGold,
                )
              }
              Surface(
                color = TraomGoldSoft,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.8.dp, TraomGold.copy(alpha = 0.65f)),
              ) {
                Text(
                  text = "${savedItineraries.size}",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = TraomGold,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
              }
            }
          }
        if (savedItineraries.isEmpty()) {
          item {
            TraomCard(modifier = Modifier.fillMaxWidth().testTag("profile_empty_saved_itineraries")) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Map,
                  contentDescription = null,
                  tint = TraomGold,
                  modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "No saved places yet",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomTextPrimary,
                  )
                  Text(
                    text = "Open Explore to save destinations or build your own custom day-by-day itinerary.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextSecondary,
                  )
                }
              }
            }
          }
        } else {
          items(savedItineraries, key = { it.id }) { item ->
            val matchedDest = remember(item.placeName) { OnlineDestinationPriceCache.findDestinationMatch(item.placeName) }
            val nearbySpots = remember(matchedDest?.id) { matchedDest?.nearbyHighlights.orEmpty() }
            val visibleItinerarySteps =
              remember(item.id, item.budgetHint, item.itinerarySteps, matchedDest?.id) {
                resolveSavedItineraryStepsForDisplay(item, matchedDest)
              }
            val buildTargetForSpot: (NearbyAttraction?) -> ProfileGalleryTarget = { spot ->
              ProfileGalleryTarget(
                title = item.placeName,
                subtitle =
                  listOfNotNull(
                    item.region.takeIf { it.isNotBlank() },
                    item.bestSeason.takeIf { it.isNotBlank() },
                    visibleItinerarySteps.takeIf { it.isNotEmpty() }?.let { "${it.size}D Plan" },
                  ).joinToString(" • "),
                highlight = item.highlight.ifBlank { matchedDest?.highlight.orEmpty() },
                coverKey = item.coverKey.ifBlank { matchedDest?.coverKey ?: "mountains" },
                primaryPhotoUrl = item.photoUrl,
                mainWikiTitle = matchedDest?.wikiTitle ?: item.placeName,
                nearbySpots = nearbySpots,
                savedItinerarySteps = visibleItinerarySteps,
                initialSpot = spot,
              )
            }
            TraomCard(
              onClick = { openPlaceDialogTarget = buildTargetForSpot(null) },
              contentPadding = PaddingValues(10.dp),
              borderColor = if (visibleItinerarySteps.isNotEmpty()) TraomGold.copy(alpha = 0.45f) else TraomBorder,
              modifier = Modifier.fillMaxWidth().testTag("saved_itinerary_card_${item.id}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                // Compact Square Editorial Thumbnail
                Box(
                  modifier =
                    Modifier.size(84.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .background(TraomSurfaceElevated),
                ) {
                  TripCoverImage(
                    coverKey = item.coverKey.ifBlank { matchedDest?.coverKey ?: "mountains" },
                    contentDescription = item.placeName,
                    modifier = Modifier.fillMaxSize(),
                  )
                  if (item.photoUrl.isNotBlank()) {
                    val imageRequest =
                      remember(item.photoUrl, context) {
                        ImageRequest.Builder(context)
                          .data(item.photoUrl)
                          .addHeader("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
                          .crossfade(true)
                          .build()
                      }
                    AsyncImage(
                      model = imageRequest,
                      contentDescription = item.placeName,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                  Box(
                    modifier =
                      Modifier.fillMaxSize()
                        .background(
                          Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1.0f to Color(0xBB0A0A0A),
                          )
                        )
                  )
                  Surface(
                    color = Color(0xCC12100B),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(0.6.dp, TraomGold.copy(alpha = 0.7f)),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.PhotoLibrary,
                      contentDescription = "Open ${item.placeName} photos",
                      tint = TraomGold,
                      modifier = Modifier.padding(3.dp).size(11.dp),
                    )
                  }
                }

                // Clean Scannable Place Details & Pills
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = item.placeName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val subline =
                    listOfNotNull(
                      item.region.takeIf { it.isNotBlank() },
                      item.bestSeason.takeIf { it.isNotBlank() },
                    ).joinToString(" • ")
                  if (subline.isNotBlank()) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = TraomGold,
                        modifier = Modifier.size(12.dp),
                      )
                      Text(
                        text = subline,
                        style = MaterialTheme.typography.labelSmall,
                        color = TraomGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

                  Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (visibleItinerarySteps.isNotEmpty()) {
                      Surface(
                        color = TraomGoldSoft,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.8.dp, TraomGold.copy(alpha = 0.8f)),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                          Icon(Icons.Filled.Map, contentDescription = null, tint = TraomGold, modifier = Modifier.size(11.dp))
                          Text(
                            text = "${visibleItinerarySteps.size}D Plan",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = TraomGold,
                            maxLines = 1,
                          )
                        }
                      }
                    } else {
                      Surface(
                        color = TraomSurfaceElevated,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.8.dp, TraomBorder),
                      ) {
                        Text(
                          text = "Saved Place",
                          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                          color = TraomTextSecondary,
                          maxLines = 1,
                          modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                      }
                    }

                    if (nearbySpots.isNotEmpty()) {
                      Surface(
                        color = TraomSurfaceElevated,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.8.dp, TraomBorder),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                          Icon(Icons.Filled.NearMe, contentDescription = null, tint = TraomGold, modifier = Modifier.size(10.dp))
                          Text(
                            text = "${nearbySpots.size} Spots",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TraomTextSecondary,
                            maxLines = 1,
                          )
                        }
                      }
                    }
                  }
                }

                // Compact Actions: Remove + Open Chevron
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                  IconButton(
                    onClick = { onRemoveSavedItinerary(item) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("remove_saved_itinerary_${item.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.DeleteOutline,
                      contentDescription = "Remove ${item.placeName} from saved profile",
                      tint = TraomError.copy(alpha = 0.85f),
                      modifier = Modifier.size(19.dp),
                    )
                  }
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "View ${item.placeName} details",
                    tint = TraomGold,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }

        val showLegacyFeatured =
          (!profile?.featuredPhotoUrl.isNullOrBlank() || !profile?.featuredDestination.isNullOrBlank()) &&
            savedItineraries.none { it.placeName.equals(profile?.featuredDestination, ignoreCase = true) }
        if (showLegacyFeatured) {
          item {
            val featuredLabel = profile?.featuredDestination.orEmpty()
            val (resolvedParent, resolvedSpot, resolvedMainWiki) =
              remember(featuredLabel) { resolveSavedPlaceContext(featuredLabel) }
            val nearbyForFeatured = remember(resolvedParent?.id) { resolvedParent?.nearbyHighlights.orEmpty() }
            val featuredCoverKey = resolvedParent?.coverKey ?: "mountains"
            val spotTitleForDisplay = resolvedSpot?.name ?: featuredLabel
            val previewWiki = resolvedSpot?.wikiTitle ?: resolvedMainWiki
            var featuredGalleryPreview by remember(previewWiki) { mutableStateOf<List<String>>(emptyList()) }
            LaunchedEffect(previewWiki, resolvedMainWiki) {
              if (previewWiki.isNotBlank()) {
                featuredGalleryPreview = DestinationPhotoCache.fetchGalleryUrls(previewWiki, listOf(resolvedMainWiki))
              }
            }
            val openFeaturedDialog: () -> Unit = {
              openPlaceDialogTarget =
                ProfileGalleryTarget(
                  title = resolvedParent?.name ?: featuredLabel,
                  subtitle =
                    if (resolvedSpot != null && resolvedParent != null) {
                      "${resolvedParent.region} • ${resolvedSpot.distance} • ${resolvedSpot.tag}"
                    } else {
                      resolvedParent?.region ?: "Saved Place"
                    },
                  highlight =
                    resolvedSpot?.description?.takeIf { it.isNotBlank() }
                      ?: resolvedParent?.highlight.orEmpty(),
                  coverKey = featuredCoverKey,
                  primaryPhotoUrl = profile?.featuredPhotoUrl.orEmpty(),
                  mainWikiTitle = resolvedMainWiki,
                  nearbySpots =
                    if (resolvedSpot != null && nearbyForFeatured.none { it.name.equals(resolvedSpot.name, ignoreCase = true) }) {
                      listOf(resolvedSpot) + nearbyForFeatured
                    } else {
                      nearbyForFeatured
                    },
                  initialSpot = resolvedSpot,
                )
            }
            TraomCard(
              modifier = Modifier.fillMaxWidth().testTag("profile_featured_destination_card"),
              onClick = openFeaturedDialog,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = spotTitleForDisplay,
                      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                      color = TraomGold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (resolvedParent != null && resolvedSpot != null) {
                      Text(
                        text = "Near ${resolvedParent.name} • ${resolvedSpot.distance}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TraomTextSecondary,
                      )
                    }
                  }
                }
                TextButton(
                  onClick = onRemoveFeaturedPlace,
                  modifier = Modifier.testTag("remove_featured_destination_button"),
                ) {
                  Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove saved place", tint = TraomError, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Remove", color = TraomError, fontWeight = FontWeight.Bold)
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              val heroUrl = profile?.featuredPhotoUrl?.takeIf { it.isNotBlank() } ?: featuredGalleryPreview.firstOrNull()
              Box(
                modifier = Modifier.fillMaxWidth().height(168.dp).clip(RoundedCornerShape(14.dp)),
              ) {
                TripCoverImage(
                  coverKey = featuredCoverKey,
                  contentDescription = spotTitleForDisplay,
                  modifier = Modifier.fillMaxSize(),
                )
                if (!heroUrl.isNullOrBlank()) {
                  val imageRequest =
                    remember(heroUrl, context) {
                      ImageRequest.Builder(context)
                        .data(heroUrl)
                        .addHeader("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
                        .crossfade(true)
                        .build()
                    }
                  AsyncImage(
                    model = imageRequest,
                    contentDescription = spotTitleForDisplay,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
                Surface(
                  color = TraomSurface.copy(alpha = 0.86f),
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(0.8.dp, TraomGold),
                  modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = TraomGold, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "Open Place & Photos ↗",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = TraomTextPrimary,
                    )
                  }
                }
              }
              if (featuredGalleryPreview.size > 1) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(featuredGalleryPreview.take(8), key = { it }) { thumbUrl ->
                    val thumbReq =
                      remember(thumbUrl, context) {
                        ImageRequest.Builder(context)
                          .data(thumbUrl)
                          .addHeader("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
                          .crossfade(true)
                          .build()
                      }
                    Surface(
                      onClick = openFeaturedDialog,
                      shape = RoundedCornerShape(10.dp),
                      border = BorderStroke(1.dp, TraomBorder),
                      modifier = Modifier.size(width = 78.dp, height = 54.dp),
                    ) {
                      AsyncImage(
                        model = thumbReq,
                        contentDescription = "$spotTitleForDisplay preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    }
                  }
                }
              }
            }
          }
        }
        }

        if (selectedTab == ProfileTab.STORIES) {
          if (myStories.isEmpty()) {
            item(key = "empty_my_stories") {
              ProfileEmptyStoriesCard(onShareFirstStory = onShareFirstStory)
            }
          } else {
            val storyRows = myStories.chunked(2)
            items(storyRows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                ProfileStoryGridCard(
                  story = pair[0],
                  onClick = { onOpenStory(pair[0]) },
                  modifier = Modifier.weight(1f),
                )
                if (pair.size > 1) {
                  ProfileStoryGridCard(
                    story = pair[1],
                    onClick = { onOpenStory(pair[1]) },
                    modifier = Modifier.weight(1f),
                  )
                } else {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }

        if (selectedTab == ProfileTab.BADGES) {
          item(key = "rank_progress") {
            ProfileRankProgressCard(
              rank = travelerRank,
              completedTripsCount = completedTripsCount,
              totalStoryViews = totalStoryViews,
              totalStoryLikes = totalStoryLikes,
            )
          }
          val badgeRows = achievements.chunked(2)
          items(badgeRows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              ProfileBadgeCard(badge = pair[0], modifier = Modifier.weight(1f))
              if (pair.size > 1) {
                ProfileBadgeCard(badge = pair[1], modifier = Modifier.weight(1f))
              } else {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }
    }
  }

  if (showSettingsSheet) {
    BackHandler(enabled = true) { showSettingsSheet = false }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(TraomBackground.copy(alpha = 0.96f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .testTag("profile_settings_sheet"),
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
          TraomTopBar(
            title = "Settings",
            subtitle = "Account • Privacy • Preferences",
            onBack = { showSettingsSheet = false },
          )

            LazyColumn(
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              // 1. Luxury Account Identity Card
              item(key = "settings_account_header") {
                LiquidStaggeredReveal(delayMillis = 0) {
                  SettingsAccountHeaderCard(
                    profile = profile,
                    activePhoto = activePhoto,
                    rank = travelerRank,
                    onOpenEditProfile = { showEditProfileDialog = true },
                  )
                }
              }

              // 2. Appearance (Sun / Moon theme toggle)
              item(key = "settings_appearance_section") {
                LiquidStaggeredReveal(delayMillis = 35) {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionHeader("Appearance")
                    SettingsAppearanceCard()
                  }
                }
              }

              // 3. Privacy & Social Controls
              item(key = "settings_privacy_social_section") {
                LiquidStaggeredReveal(delayMillis = 70) {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionHeader("Privacy & Social")
                    SettingsPrivacySocialCard(
                      followersCount = myFollowers.size,
                      followingCount = myFollowing.size,
                      onOpenTravelCircle = { travelCircleTab = TravelCircleTab.FOLLOWERS },
                      isDiscoverableInSearch = isDiscoverableInSearch,
                      onToggleDiscoverableInSearch = onToggleDiscoverableInSearch,
                      blockedCount = blockedUids.size,
                      onOpenBlockedUsers = { showBlockedUsersDialog = true },
                    )
                  }
                }
              }

              // 4. Support & About
              item(key = "settings_support_about_section") {
                LiquidStaggeredReveal(delayMillis = 140) {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionHeader("Support & About")
                    SettingsSupportAboutCard(
                      onOpenFeedback = {
                        showSettingsSheet = false
                        onOpenFeedback()
                      },
                      onOpenPrivacyPolicy = { showPrivacyPolicyDialog = true },
                      onOpenAboutTraom = { showAboutTraomDialog = true },
                    )
                  }
                }
              }

              // 5. TRAOM Command Center & Release Controls (Super Owner + Approved Admin Team Only)
              if (adminRole.hasPanelAccess) {
                item(key = "owner_command_center_card") {
                  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionHeader(
                      if (adminRole == AdminRole.OWNER) "Owner Controls" else "Admin Team Access (${adminRole.displayName})"
                    )
                    TraomLiquidGlassPanel(
                      modifier = Modifier.fillMaxWidth().testTag("open_owner_command_center_card"),
                      highlightGoldRim = true,
                      onClick = {
                        showSettingsSheet = false
                        onOpenOwnerCommandCenter()
                      },
                      contentPadding = PaddingValues(16.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                      ) {
                        Box(
                          modifier =
                            Modifier
                              .size(46.dp)
                              .clip(RoundedCornerShape(14.dp))
                              .background(TraomGoldSoft)
                              .border(1.dp, TraomGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Open TRAOM Command Center",
                            tint = TraomGold,
                            modifier = Modifier.size(24.dp),
                          )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                          ) {
                            Text(
                              text = "TRAOM Command Center",
                              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                              color = TraomGold,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                              modifier = Modifier.weight(1f, fill = false),
                            )
                            Surface(
                              shape = RoundedCornerShape(999.dp),
                              color = TraomGoldSoft,
                              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.5f)),
                            ) {
                              Text(
                                text = adminRole.shortTag,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
                                color = TraomGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                              )
                            }
                          }
                          Text(
                            text = adminRole.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = TraomTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        Icon(
                          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                          contentDescription = "Enter Command Center",
                          tint = TraomGold,
                          modifier = Modifier.size(22.dp),
                        )
                      }
                    }
                    if (adminRole.canManageControls) {
                      OwnerAppUpdateControlCard(
                        currentConfig = appReleaseConfig,
                        onPublishConfig = onPublishAppUpdate,
                        onClearNotice = onClearAppUpdate,
                        onSendPreviewNotification = { previewConfig ->
                          if (TraomNotificationHelper.hasNotificationPermission(context)) {
                            TraomNotificationHelper.showAppUpdateNotification(context, previewConfig)
                          } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pendingPreviewUpdateConfig = previewConfig
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                          }
                        },
                      )
                    }
                  }
                }
              }

              // 6. Account Actions (Sign Out & Delete Account)
              item(key = "sign_out_action") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  SettingsSectionHeader("Account")
                  SettingsAccountActionsCard(
                    onSignOutClick = { showSignOutDialog = true },
                    onDeleteAccountClick = {
                      deleteAccountError = null
                      showDeleteAccountDialog = true
                    },
                  )
                }
              }

              // 7. Minimal Luxury Brand Footer
              item(key = "settings_brand_footer") {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = "TRAOM • BEYOND BOUNDARIES",
                    style =
                      MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        fontSize = 10.sp,
                      ),
                    color = TraomGold.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                  )
                  Spacer(modifier = Modifier.height(3.dp))
                  Text(
                    text = "Version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TraomTextSecondary.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showEditProfileDialog) {
    EditProfileDialog(
      email = profile?.email.orEmpty(),
      initials = profile?.avatarInitials ?: "TR",
      activePhoto = activePhoto,
      photoEdited = photoEdited,
      name = name,
      phone = phone,
      age = age,
      gender = gender,
      status = status,
      upiId = upiId,
      emergencyContact = emergencyContact,
      travelStyles = travelStyles,
      onNameChange = { name = it },
      onPhoneChange = { phone = it },
      onAgeChange = { age = it.filter { ch -> ch.isDigit() }.take(3) },
      onGenderChange = { gender = it },
      onStatusChange = { status = it },
      onUpiIdChange = { upiId = it.take(100) },
      onEmergencyContactChange = { emergencyContact = it.take(80) },
      onToggleTravelStyle = { style ->
        val exists = travelStyles.any { it.equals(style, ignoreCase = true) }
        travelStyles =
          if (exists) {
            travelStyles.filterNot { it.equals(style, ignoreCase = true) }
          } else if (travelStyles.size < 8) {
            travelStyles + style
          } else {
            travelStyles
          }
      },
      onPickPhoto = launchPhotoPicker,
      onRemovePhoto = {
        draftPhotoBase64 = ""
        photoEdited = true
      },
      onSave = { saveProfileAction(null) },
      onDismiss = { showEditProfileDialog = false },
    )
  }

  if (showSignOutDialog) {
    SignOutConfirmDialog(
      onConfirm = {
        showSignOutDialog = false
        onSignOut()
      },
      onDismiss = { showSignOutDialog = false },
    )
  }

  if (showBlockedUsersDialog) {
    val travelerLookup = remember(travelers) { travelers.associateBy { it.uid } }
    BlockedUsersManagerDialog(
      blockedUids = blockedUids,
      travelers = travelers,
      onUnblockUser = { targetUid ->
        val targetName = travelerLookup[targetUid]?.name ?: "traveler"
        onUnblockUser(targetUid, targetName)
      },
      onDismiss = { showBlockedUsersDialog = false },
    )
  }

  if (showPrivacyPolicyDialog) {
    PrivacyPolicyTermsDialog(
      onDismiss = { showPrivacyPolicyDialog = false },
    )
  }

  if (showAboutTraomDialog) {
    AboutTraomDialog(
      onDismiss = { showAboutTraomDialog = false },
    )
  }

  travelCircleTab?.let { initialTab ->
    TravelCircleDialog(
      currentUserId = currentUserId.ifBlank { profile?.uid.orEmpty() },
      myFollowers = myFollowers,
      myFollowing = myFollowing,
      pendingFollowRequests = pendingFollowRequests,
      sentFollowRequests = sentFollowRequests,
      travelers = travelers,
      blockedUids = blockedUids.toSet(),
      initialTab = initialTab,
      onFollowUser = onFollowUser,
      onUnfollowUser = onUnfollowUser,
      onRemoveFollower = onRemoveFollower,
      onAcceptFollowRequest = onAcceptFollowRequest,
      onDeclineFollowRequest = onDeclineFollowRequest,
      onCancelFollowRequest = onCancelFollowRequest,
      onOpenTravelerProfile =
        onOpenTravelerProfile?.let { handler ->
          { uid, fallbackName ->
            showSettingsSheet = false
            handler(uid, fallbackName)
          }
        },
      onSearchByTraomId = onSearchByTraomId,
      isAppOwner = isAppOwner,
      onOpenDirectChat =
        onOpenDirectChat?.let { handler ->
          { peerUid, peerName ->
            showSettingsSheet = false
            handler(peerUid, peerName)
          }
        },
      onDismiss = { travelCircleTab = null },
    )
  }

  if (showDeleteAccountDialog) {
    DeleteAccountConfirmDialog(
      isDeleting = isDeletingAccount,
      errorMessage = deleteAccountError,
      onConfirmDelete = {
        isDeletingAccount = true
        deleteAccountError = null
        onDeleteAccount { success, message ->
          isDeletingAccount = false
          if (success) {
            showDeleteAccountDialog = false
          } else {
            deleteAccountError = message
          }
        }
      },
      onDismiss = {
        if (!isDeletingAccount) {
          showDeleteAccountDialog = false
        }
      },
    )
  }

  openPlaceDialogTarget?.let { target ->
    ProfilePlaceGalleryDialog(
      target = target,
      onDismiss = { openPlaceDialogTarget = null },
    )
  }
}

@Composable
private fun ProfileNearbyMiniCard(
  spot: NearbyAttraction,
  fallbackCoverKey: String,
  isPinned: Boolean,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  var thumbUrl by remember(spot.wikiTitle) { mutableStateOf<String?>(null) }

  LaunchedEffect(spot.wikiTitle) {
    thumbUrl = DestinationPhotoCache.fetchThumbnailUrl(spot.wikiTitle)
  }

  Surface(
    onClick = onClick,
    color = TraomSurfaceElevated,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, if (isPinned) TraomGold else TraomBorder),
    modifier = Modifier.width(142.dp),
  ) {
    Column {
      Box(modifier = Modifier.fillMaxWidth().height(84.dp)) {
        TripCoverImage(
          coverKey = fallbackCoverKey,
          contentDescription = spot.name,
          modifier = Modifier.fillMaxSize(),
        )
        if (!thumbUrl.isNullOrBlank()) {
          val req =
            remember(thumbUrl, context) {
              ImageRequest.Builder(context)
                .data(thumbUrl)
                .addHeader("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
                .crossfade(true)
                .build()
            }
          AsyncImage(
            model = req,
            contentDescription = spot.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
        if (isPinned) {
          Surface(
            color = TraomGold,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.align(Alignment.TopStart).padding(5.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.CheckCircle, contentDescription = "Pinned", tint = TraomOnGold, modifier = Modifier.size(10.dp))
              Spacer(modifier = Modifier.width(2.dp))
              Text(
                text = "Pinned",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = TraomOnGold,
              )
            }
          }
        }
        Surface(
          color = TraomSurface.copy(alpha = 0.85f),
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp),
        ) {
          Text(
            text = spot.distance,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TraomTextPrimary,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
          )
        }
      }
      Column(modifier = Modifier.padding(7.dp)) {
        Text(
          text = spot.name,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Tap for photos ↗",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
          color = TraomGold,
        )
      }
    }
  }
}

@Composable
private fun ProfilePlaceGalleryDialog(
  target: ProfileGalleryTarget,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var activeSpot by remember(target.title, target.initialSpot?.name) { mutableStateOf(target.initialSpot) }
  val displayTitle = activeSpot?.name ?: target.title
  val displaySubtitle =
    activeSpot?.let { "${it.distance} • ${it.tag} • Near ${target.title}" } ?: target.subtitle
  val displayDescription = activeSpot?.description?.ifBlank { target.highlight } ?: target.highlight
  val activeWikiTitle = activeSpot?.wikiTitle ?: target.mainWikiTitle
  var galleryUrls by remember(activeWikiTitle) { mutableStateOf<List<String>>(emptyList()) }
  var selectedIdx by remember(activeWikiTitle) { mutableIntStateOf(0) }

  LaunchedEffect(activeWikiTitle, target.mainWikiTitle, target.primaryPhotoUrl) {
    val fetched =
      DestinationPhotoCache.fetchGalleryUrls(
        wikiTitle = activeWikiTitle,
        extraWikiTitles = if (activeSpot == null) emptyList() else listOf(target.mainWikiTitle),
      )
    val merged =
      buildList {
        if (activeSpot == null && target.primaryPhotoUrl.isNotBlank()) add(target.primaryPhotoUrl)
        fetched.forEach { if (it !in this) add(it) }
      }
    galleryUrls = merged
    selectedIdx = 0
  }

  val activePhotoUrl = galleryUrls.getOrNull(selectedIdx)

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.95f),
    containerColor = TraomSurface,
    title = {
      Column {
        Text(displayTitle, color = TraomTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (displaySubtitle.isNotBlank()) {
          Text(
            text = displaySubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TraomGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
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
              .height(214.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(TraomSurfaceElevated),
        ) {
          TripCoverImage(
            coverKey = target.coverKey,
            contentDescription = displayTitle,
            modifier = Modifier.fillMaxSize(),
          )
          if (!activePhotoUrl.isNullOrBlank()) {
            val req =
              remember(activePhotoUrl, context) {
                ImageRequest.Builder(context)
                  .data(activePhotoUrl)
                  .addHeader("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
                  .crossfade(true)
                  .build()
              }
            AsyncImage(
              model = req,
              contentDescription = displayTitle,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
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
                text = if (galleryUrls.isEmpty()) "Loading Photos..." else "Photo ${selectedIdx + 1}/${galleryUrls.size}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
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
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous photo", tint = TraomTextPrimary)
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
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next photo", tint = TraomTextPrimary)
            }
          }
        }

        if (galleryUrls.size > 1) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(galleryUrls.size) { index ->
              val url = galleryUrls[index]
              val selected = selectedIdx == index
              val req =
                remember(url, context) {
                  ImageRequest.Builder(context)
                    .data(url)
                    .addHeader("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
                    .crossfade(true)
                    .build()
                }
              Surface(
                onClick = { selectedIdx = index },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) TraomGold else TraomBorder),
                modifier = Modifier.size(width = 76.dp, height = 54.dp),
              ) {
                AsyncImage(
                  model = req,
                  contentDescription = "$displayTitle photo ${index + 1}",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
          }
        }

        if (displayDescription.isNotBlank()) {
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = displayDescription,
              style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
              color = TraomTextPrimary,
              modifier = Modifier.padding(11.dp),
            )
          }
        }

        if (target.nearbySpots.isNotEmpty()) {
          HorizontalDivider(color = TraomBorder)
          Text(
            text = "Explore Nearby Places & Photos",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TraomGold,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            item(key = "main_place_switch") {
              val active = activeSpot == null
              Surface(
                onClick = { activeSpot = null },
                color = if (active) TraomGold else TraomSurfaceElevated,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, if (active) TraomGold else TraomBorder),
              ) {
                Text(
                  text = target.title,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (active) TraomOnGold else TraomTextPrimary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
            items(target.nearbySpots, key = { "dialog_spot_${it.name}" }) { spot ->
              val active = activeSpot?.name == spot.name
              Surface(
                onClick = { activeSpot = spot },
                color = if (active) TraomGold else TraomSurfaceElevated,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, if (active) TraomGold else TraomBorder),
              ) {
                Text(
                  text = "${spot.name} (${spot.distance})",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (active) TraomOnGold else TraomTextPrimary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }

        if (activeSpot == null && target.savedItinerarySteps.isNotEmpty()) {
          HorizontalDivider(color = TraomBorder)
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Map, contentDescription = null, tint = TraomGold, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Saved Itinerary (${target.savedItinerarySteps.size}D)",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            target.savedItinerarySteps.forEachIndexed { idx, rawStep ->
              val colonIdx = rawStep.indexOf(':')
              val rawHeading =
                if (colonIdx > 0) rawStep.substring(0, colonIdx).trim() else "Day ${idx + 1}"
              val cleanTitle =
                rawHeading
                  .replace(Regex("^Day\\s*\\d+\\s*[•\\-:]*\\s*", RegexOption.IGNORE_CASE), "")
                  .trim()
                  .ifBlank { "Day ${idx + 1}" }
              val stepBody =
                if (colonIdx > 0 && colonIdx + 1 < rawStep.length) {
                  rawStep.substring(colonIdx + 1).trim()
                } else {
                  rawStep
                }
              Surface(
                color = TraomSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.9.dp, if (idx == 0) TraomGold.copy(alpha = 0.45f) else TraomBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  Surface(
                    color = if (idx == 0) TraomGold else TraomGoldSoft,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, TraomGold),
                    modifier = Modifier.size(26.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = "D${idx + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (idx == 0) TraomOnGold else TraomGold,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text = cleanTitle,
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = TraomGold,
                    )
                    Text(
                      text = stepBody,
                      style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                      color = TraomTextPrimary,
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Close", color = TraomGold, fontWeight = FontWeight.Bold)
      }
    },
  )
}

internal fun resolveSavedItineraryStepsForDisplay(
  item: SavedItinerary,
  matchedDest: ExploreDestination?,
): List<String> {
  val clean = item.itinerarySteps.map { it.trim() }.filter { it.isNotEmpty() }
  if (clean.isEmpty()) return emptyList()
  if (clean.size == 1 && clean[0].startsWith("Explore highlights in ", ignoreCase = true)) {
    return emptyList()
  }
  val isLegacyAutoAttachedDefault =
    item.budgetHint.isNotBlank() &&
      matchedDest != null &&
      clean == matchedDest.visitItinerary.map { it.trim() }
  return if (isLegacyAutoAttachedDefault) emptyList() else clean
}

