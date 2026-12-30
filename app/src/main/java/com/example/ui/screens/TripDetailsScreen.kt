package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PackingItem
import com.example.data.model.PendingTripInvite
import com.example.data.model.TravelerBadge
import com.example.data.model.Trip
import com.example.data.model.TripMemory
import com.example.data.model.UserFollow
import com.example.data.model.filterInvitableFollowers
import com.example.data.model.isExactTraomIdMatch
import com.example.data.model.matchesTravelerQuery
import com.example.data.model.isAdmin
import com.example.data.model.isCurrentlyActive
import com.example.data.model.isPastEndDate
import com.example.data.model.overdueBadgeLabel
import com.example.data.model.presenceLabel
import com.example.ui.components.CirclePhotoPositionDialog
import com.example.ui.components.ExtendTripDatesDialog
import com.example.ui.components.OverdueTripAlertBanner
import com.example.ui.components.TraomAvatarBadge
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomGroupAvatar
import com.example.ui.components.TraomPrimaryButton
import com.example.ui.components.TraomTextField
import com.example.ui.components.TraomTopBar
import com.example.ui.components.TripCoverImage
import com.example.ui.components.TripMemoriesSection
import com.example.ui.components.decodeBitmapFromUri
import com.example.ui.components.formatCurrency
import com.example.ui.components.shareTripInvite
import com.example.ui.components.traomDialogModifier
import com.example.ui.components.traomResponsiveScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
import com.example.ui.theme.TraomWarning
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripDetailsScreen(
  tripState: UiState<Trip?>,
  currentUserId: String,
  travelers: List<TravelerBadge>,
  onBack: () -> Unit,
  onOpenChat: () -> Unit,
  onOpenWallet: () -> Unit,
  onOpenExpenses: () -> Unit = onOpenWallet,
  onOpenLiveLocation: () -> Unit,
  onInviteMember: (Trip, String, String, String) -> Unit,
  onUpdateSettings: (Boolean, Boolean) -> Unit,
  onMarkCompleted: () -> Unit,
  modifier: Modifier = Modifier,
  currentUserName: String = "Trip Organizer",
  sentInvites: List<PendingTripInvite> = emptyList(),
  onCancelInvite: (String) -> Unit = {},
  onRemoveMember: (Trip, String) -> Unit = { _, _ -> },
  onToggleMemberAdmin: (Trip, String, Boolean) -> Unit = { _, _, _ -> },
  onLeaveTrip: (Trip) -> Unit = {},
  onEnsureInviteCode: (Trip, (String) -> Unit) -> Unit = { _, _ -> },
  onUpdateTripPhoto: (String) -> Unit = {},
  onDeleteTrip: (Trip) -> Unit = {},
  myFollowers: List<UserFollow> = emptyList(),
  followerUids: Set<String> = emptySet(),
  followingUids: Set<String> = emptySet(),
  blockedUids: Set<String> = emptySet(),
  onFollowUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onUnfollowUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onOpenTravelCircle: () -> Unit = {},
  packingItems: List<PackingItem> = emptyList(),
  onUpdateTripDetails: (
    name: String,
    destination: String,
    startDate: String,
    endDate: String,
    estimatedBudget: Double,
  ) -> Unit = { _, _, _, _, _ -> },
  onUpdatePinnedItinerary: (List<String>) -> Unit = {},
  onAddPackingItem: (title: String, category: String, assignedToUid: String, assignedToName: String) -> Unit = { _, _, _, _ -> },
  onAddStarterPackingItems: () -> Unit = {},
  onTogglePackingItem: (PackingItem) -> Unit = {},
  onDeletePackingItem: (String) -> Unit = {},
  onOpenTravelerProfile: (uid: String, fallbackName: String) -> Unit = { _, _ -> },
  memories: List<TripMemory> = emptyList(),
  onUploadMemory: (Trip, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, done -> done(false) },
  onDeleteMemory: (Trip, TripMemory) -> Unit = { _, _ -> },
  onUpdateSharedAlbumUrl: (Trip, String, (Boolean) -> Unit) -> Unit = { _, _, done -> done(false) },
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val clipboardManager = LocalClipboardManager.current
  var showInviteDialog by remember { mutableStateOf(false) }
  var showEditTripDialog by remember { mutableStateOf(false) }
  var showExtendDatesDialog by remember { mutableStateOf(false) }
  var pendingGroupDpBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var memberToRemove by remember { mutableStateOf<Pair<String, String>?>(null) }
  var showLeaveConfirm by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var copiedInvite by remember { mutableStateOf(false) }
  var presenceTickMillis by remember { mutableStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(30_000L)
      presenceTickMillis = System.currentTimeMillis()
    }
  }
  val tripPhotoPickerLauncher =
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
      saveLabel = "Save Group DP",
      onDismiss = { pendingGroupDpBitmap = null },
      onChangePhoto = {
        pendingGroupDpBitmap = null
        tripPhotoPickerLauncher.launch(
          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
      },
      onSaveEncodedPhoto = { encoded ->
        pendingGroupDpBitmap = null
        onUpdateTripPhoto(encoded)
      },
    )
  }

  Column(
    modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      TraomTopBar(title = "Trip Details", onBack = onBack)

      when (tripState) {
        is UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = TraomGold)
          }
        }
        is UiState.Error -> {
          Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            TraomCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "Could not open group",
                style = MaterialTheme.typography.titleMedium,
                color = TraomTextPrimary,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = tripState.message,
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
              )
              Spacer(modifier = Modifier.height(14.dp))
              OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TraomGold),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              ) {
                Text("Go Back", color = TraomGold, fontWeight = FontWeight.SemiBold, maxLines = 1)
              }
            }
          }
        }
        is UiState.Success -> {
          val trip = tripState.data
          if (trip == null) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
              TraomCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = "Group no longer exists",
                  style = MaterialTheme.typography.titleMedium,
                  color = TraomTextPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "This travel group may have been deleted or not synced yet.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomTextSecondary,
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                  onClick = onBack,
                  modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, TraomGold),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                  Text("Go Back", color = TraomGold, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
              }
            }
            return
          }

          LaunchedEffect(trip.id, trip.inviteCode) {
            if (trip.inviteCode.isBlank()) {
              onEnsureInviteCode(trip) {}
            }
          }

          val isCreator = trip.createdBy == currentUserId
          val isAdmin = trip.isAdmin(currentUserId)
          val travelerMap = remember(travelers) { travelers.associateBy { it.uid } }

          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            // Hero Cover Card
            item(key = "trip_hero_cover", contentType = "hero_cover") {
              Surface(
                modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, TraomBorder),
              ) {
              Box(modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp)) {
                TripCoverImage(
                  coverKey = trip.coverKey,
                  contentDescription = trip.name,
                  destination = trip.destination,
                  photoBase64 = trip.photoBase64,
                  allowAutoFallbackPhoto = false,
                  modifier = Modifier.matchParentSize(),
                )
                Column(
                  modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp).padding(18.dp),
                  verticalArrangement = Arrangement.SpaceBetween,
                ) {
                  FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    val isOverdueTrip = trip.isPastEndDate()
                    Surface(
                      color = TraomSurface.copy(alpha = 0.85f),
                      shape = RoundedCornerShape(10.dp),
                      border =
                        if (isOverdueTrip) BorderStroke(1.dp, TraomWarning.copy(alpha = 0.75f))
                        else null,
                    ) {
                      Text(
                        text =
                          if (isOverdueTrip) trip.overdueBadgeLabel()
                          else trip.status.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color =
                          when {
                            isOverdueTrip -> TraomWarning
                            trip.status == "active" -> TraomSuccess
                            else -> TraomTextSecondary
                          },
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      )
                    }
                    if (isAdmin && trip.status != "completed") {
                      Surface(
                        onClick = { showEditTripDialog = true },
                        color = TraomSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("trip_details_edit_button"),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit trip info",
                            tint = TraomGold,
                            modifier = Modifier.size(13.dp),
                          )
                          Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelSmall,
                            color = TraomGold,
                            maxLines = 1,
                            softWrap = false,
                          )
                        }
                      }
                      Surface(
                        onClick = {
                          tripPhotoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                          )
                        },
                        color = TraomSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("trip_details_photo_button"),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Change group photo",
                            tint = TraomGold,
                            modifier = Modifier.size(13.dp),
                          )
                          Text(
                            text = if (trip.photoBase64.isNotBlank()) "Edit DP" else "Set DP",
                            style = MaterialTheme.typography.labelSmall,
                            color = TraomGold,
                            maxLines = 1,
                            softWrap = false,
                          )
                        }
                      }
                      if (trip.photoBase64.isNotBlank()) {
                        Surface(
                          onClick = { onUpdateTripPhoto("") },
                          color = TraomSurface.copy(alpha = 0.88f),
                          shape = RoundedCornerShape(10.dp),
                          border = BorderStroke(1.dp, TraomError.copy(alpha = 0.65f)),
                          modifier = Modifier.testTag("trip_details_remove_dp_button"),
                        ) {
                          Box(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                          ) {
                            Icon(
                              imageVector = Icons.Filled.DeleteOutline,
                              contentDescription = "Remove group DP",
                              tint = TraomError,
                              modifier = Modifier.size(14.dp),
                            )
                          }
                        }
                      }
                    }
                  }
                  Spacer(modifier = Modifier.height(14.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    TraomGroupAvatar(
                      name = trip.name,
                      photoBase64 = trip.photoBase64,
                      size = 48.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = trip.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TraomTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "${trip.destination} • ${trip.startDate} – ${trip.endDate}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TraomTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                      if (trip.estimatedBudget > 0.0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                          text = "Target Budget: ${formatCurrency(trip.estimatedBudget, trip.currency)}",
                          style = MaterialTheme.typography.labelMedium,
                          color = TraomGold,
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

            if (trip.isPastEndDate()) {
              item(key = "trip_overdue_alert", contentType = "overdue_alert") {
                OverdueTripAlertBanner(
                  trip = trip,
                  isAdmin = isAdmin,
                  onMarkCompleted = onMarkCompleted,
                  onExtendDates = { showExtendDatesDialog = true },
                )
              }
            }

            // Quick Actions Row (Group Chat & Live Location)
            item(key = "trip_quick_actions", contentType = "quick_actions") {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                TripQuickAction(
                  icon = Icons.Filled.ChatBubble,
                  label = "Group Chat",
                  testTag = "trip_open_chat",
                  onClick = onOpenChat,
                  modifier = Modifier.weight(1f),
                )
                TripQuickAction(
                  icon = Icons.Filled.LocationOn,
                  label = "Live Location",
                  testTag = "trip_open_location",
                  onClick = onOpenLiveLocation,
                  modifier = Modifier.weight(1f),
                )
              }
            }

            // Shared Trip Memories (Option 1 Hybrid Vault: Top 10 HD Highlights + Shared Album Link)
            item(key = "trip_memories_vault", contentType = "memories_vault") {
              TripMemoriesSection(
                trip = trip,
                memories = memories,
                currentUserId = currentUserId,
                onUploadMemory = { encoded, caption, done ->
                  onUploadMemory(trip, encoded, caption, done)
                },
                onDeleteMemory = { memory -> onDeleteMemory(trip, memory) },
                onUpdateSharedAlbumUrl = { rawUrl, done ->
                  onUpdateSharedAlbumUrl(trip, rawUrl, done)
                },
              )
            }

            // Invite Code & Share Sheet Card
            if (trip.status == "active") {
              item(key = "trip_invite_card", contentType = "invite_card") {
                TraomCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Invite Crew via Link or Code", style = MaterialTheme.typography.titleMedium, color = TraomTextPrimary)
                    Text(
                      text = "Share a one-tap join link or code • Friends preview before joining",
                      style = MaterialTheme.typography.bodySmall,
                      color = TraomTextSecondary,
                    )
                  }
                  Surface(
                    color = TraomGoldSoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TraomGold),
                  ) {
                    Text(
                      text = trip.inviteCode.ifBlank { "..." },
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                      ),
                      color = TraomGold,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                  }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  OutlinedButton(
                    onClick = {
                      val code = trip.inviteCode
                      if (code.isNotBlank()) {
                        clipboardManager.setText(AnnotatedString(code))
                        copiedInvite = true
                      } else {
                        onEnsureInviteCode(trip) { newCode ->
                          clipboardManager.setText(AnnotatedString(newCode))
                          copiedInvite = true
                        }
                      }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("copy_invite_code_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TraomBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                  ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = TraomGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (copiedInvite) "Copied!" else "Copy Code",
                      color = TraomTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Button(
                    onClick = {
                      val code = trip.inviteCode
                      if (code.isNotBlank()) {
                        shareTripInvite(context, trip.name, trip.destination, code)
                      } else {
                        onEnsureInviteCode(trip) { newCode ->
                          shareTripInvite(context, trip.name, trip.destination, newCode)
                        }
                      }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("share_invite_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                  ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "Share Link",
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
            }

            // Members Section Header
            item(key = "trip_members_header", contentType = "members_header") {
              TraomCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                Text(
                  text = "Crew Members (${trip.memberUids.size})",
                  style = MaterialTheme.typography.titleMedium,
                  color = TraomTextPrimary,
                )
                if (isAdmin && trip.status == "active") {
                  OutlinedButton(
                    onClick = { showInviteDialog = true },
                    border = BorderStroke(1.dp, TraomGold),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("trip_invite_button"),
                  ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = TraomGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send Invite", color = TraomGold)
                  }
                }
                }
              }
            }

            items(
              items = trip.memberUids,
              key = { "member_$it" },
              contentType = { "trip_member_row" },
            ) { memberUid ->
              val badge = travelerMap[memberUid]
              val memberIsAdmin = trip.isAdmin(memberUid)
              val memberIsCreator = memberUid == trip.createdBy
              val memberIsActive = memberUid == currentUserId || badge.isCurrentlyActive(presenceTickMillis)
              val name =
                when {
                  memberUid == currentUserId -> badge?.name?.let { "$it (You)" } ?: "You"
                  badge != null -> badge.name
                  else -> "Traveler ${memberUid.take(5)}"
                }
              val initials = badge?.avatarInitials ?: name.take(2)
              TraomCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      modifier =
                        Modifier.weight(1f)
                          .clip(RoundedCornerShape(10.dp))
                          .clickable {
                            onOpenTravelerProfile(memberUid, badge?.name?.ifBlank { name } ?: name)
                          }
                          .padding(vertical = 2.dp)
                          .testTag("trip_member_profile_$memberUid"),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      TraomAvatarBadge(
                        initials = initials,
                        size = 38.dp,
                        highlighted = memberIsAdmin,
                        photoBase64 = badge?.photoBase64,
                        isOnline = memberIsActive,
                      )
                      Spacer(modifier = Modifier.width(12.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = name,
                          style = MaterialTheme.typography.bodyLarge,
                          color = TraomTextPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text =
                            buildString {
                              append(
                                when {
                                  memberIsCreator -> "Creator • Admin"
                                  memberIsAdmin -> "Group Admin"
                                  else -> "Member"
                                }
                              )
                              append(" • ")
                              append(
                                if (memberUid == currentUserId) "Active now"
                                else badge.presenceLabel(presenceTickMillis)
                              )
                            },
                          style = MaterialTheme.typography.labelMedium,
                          color =
                            if (memberIsAdmin || memberIsActive) TraomGold
                            else TraomTextSecondary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }
                  if (isAdmin && !memberIsCreator && trip.status == "active") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      OutlinedButton(
                        onClick = { onToggleMemberAdmin(trip, memberUid, !memberIsAdmin) },
                        border =
                          BorderStroke(
                            1.dp,
                            if (memberIsAdmin) TraomBorder else TraomGold,
                          ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("toggle_admin_$memberUid"),
                      ) {
                        Text(
                          text = if (memberIsAdmin) "Remove Admin" else "Make Admin",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                          color = if (memberIsAdmin) TraomTextSecondary else TraomGold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      OutlinedButton(
                        onClick = { memberToRemove = memberUid to name },
                        border = BorderStroke(1.dp, TraomError.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 38.dp).testTag("remove_member_$memberUid"),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.DeleteOutline,
                          contentDescription = "Remove $name",
                          tint = TraomError,
                          modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                          text = "Remove",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                          maxLines = 1,
                          softWrap = false,
                        )
                      }
                    }
                  }
              }
            }

            if (sentInvites.isNotEmpty() && trip.status == "active") {
              item(key = "trip_sent_invites_header") {
                Text(
                  text = "Pending Invites (${sentInvites.size})",
                  style = MaterialTheme.typography.labelLarge,
                  color = TraomGold,
                )
              }
              items(
                items = sentInvites,
                key = { "sent_invite_${it.id}" },
                contentType = { "sent_invite_row" },
              ) { invite ->
                val badge = travelerMap[invite.recipientUid]
                val recName = badge?.name ?: invite.recipientName.ifBlank { "Traveler" }
                TraomCard(
                  modifier = Modifier.fillMaxWidth(),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(recName, style = MaterialTheme.typography.bodyMedium, color = TraomTextPrimary)
                      Text(
                        text = "Awaiting Accept / Decline",
                        style = MaterialTheme.typography.bodySmall,
                        color = TraomTextSecondary,
                      )
                    }
                    if (isAdmin || invite.senderUid == currentUserId) {
                      IconButton(
                        onClick = {
                          onInviteMember(trip, invite.recipientUid, currentUserName, recName)
                        },
                        modifier = Modifier.testTag("resend_invite_${invite.recipientUid}"),
                      ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Resend invite", tint = TraomGold, modifier = Modifier.size(18.dp))
                      }
                      IconButton(
                        onClick = { onCancelInvite(invite.id) },
                        modifier = Modifier.testTag("cancel_invite_${invite.id}"),
                      ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel invite", tint = TraomTextSecondary, modifier = Modifier.size(18.dp))
                      }
                    }
                  }
                }
              }
            }

            if ((!isCreator || trip.memberUids.size > 1) && trip.status == "active") {
              item(key = "trip_leave_button") {
                OutlinedButton(
                  onClick = { showLeaveConfirm = true },
                  modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("leave_trip_button"),
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, TraomError),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                  Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Leave Group Trip", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }

            // Admin Settings
            if (isAdmin && trip.status == "active") {
              item(key = "trip_admin_controls") {
                TraomCard(modifier = Modifier.fillMaxWidth()) {
                Text("Admin Controls", style = MaterialTheme.typography.titleMedium, color = TraomTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Live Location & Alerts", style = MaterialTheme.typography.bodyLarge, color = TraomTextPrimary)
                    Text(
                      text = "Always active during trip • auto-stops on completion",
                      style = MaterialTheme.typography.bodySmall,
                      color = TraomTextSecondary,
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Surface(
                    color = TraomSuccess.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, TraomSuccess.copy(alpha = 0.65f)),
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
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("Admin-Only Chat", style = MaterialTheme.typography.bodyLarge, color = TraomTextPrimary)
                  Switch(
                    checked = trip.adminOnlyChat,
                    onCheckedChange = { onUpdateSettings(trip.shareLiveLocation, it) },
                    colors =
                      SwitchDefaults.colors(
                        checkedThumbColor = TraomOnGold,
                        checkedTrackColor = TraomGold,
                        uncheckedTrackColor = TraomSurfaceElevated,
                      ),
                  )
                }
                Spacer(modifier = Modifier.height(14.dp))
                TraomPrimaryButton(
                  text = "Mark Trip Completed",
                  leadingIcon = Icons.Filled.CheckCircle,
                  onClick = onMarkCompleted,
                  testTag = "trip_mark_completed_button",
                )
              }
              }
            }

            if (isCreator) {
              item(key = "trip_danger_zone", contentType = "danger_zone") {
                TraomCard(
                  modifier = Modifier.fillMaxWidth(),
                  borderColor = TraomError.copy(alpha = 0.55f),
                ) {
                  Text(
                    text = "Manage Group",
                    style = MaterialTheme.typography.titleMedium,
                    color = TraomTextPrimary,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "As the group creator, you can permanently delete this group and its trip data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextSecondary,
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("trip_delete_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TraomError),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.DeleteOutline,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete Group", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }

            item(key = "trip_bottom_spacer") {
              Spacer(modifier = Modifier.height(16.dp))
            }
          }

          if (showInviteDialog) {
            var inviteSearch by remember { mutableStateOf("") }
            val pendingUids = sentInvites.map { it.recipientUid }.toSet()
            val allEligibleFollowers =
              remember(currentUserId, myFollowers, travelers, blockedUids, trip.memberUids) {
                filterInvitableFollowers(
                  currentUserId = currentUserId,
                  myFollowers = myFollowers,
                  travelers = travelers,
                  blockedUids = blockedUids,
                  excludeMemberUids = trip.memberUids.toSet(),
                )
              }
            val available =
              remember(allEligibleFollowers, inviteSearch) {
                val q = inviteSearch.trim()
                if (q.isEmpty()) allEligibleFollowers
                else
                  allEligibleFollowers
                    .filter { it.matchesTravelerQuery(q) }
                    .sortedByDescending { it.isExactTraomIdMatch(q) }
              }
            AlertDialog(
              onDismissRequest = { showInviteDialog = false },
              properties = TraomDialogProperties,
              modifier = Modifier.traomDialogModifier(),
              containerColor = TraomSurface,
              title = { Text("Send Safety Invite", color = TraomTextPrimary, fontWeight = FontWeight.Bold) },
              text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text(
                    text = "Only your followers appear here for quick, private invites. Friends must Accept or Decline before joining.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextSecondary,
                  )
                  if (allEligibleFollowers.isNotEmpty()) {
                    TraomTextField(
                      value = inviteSearch,
                      onValueChange = { inviteSearch = it },
                      label = "",
                      placeholder = "Search followers by name or ID (TBB-01)...",
                      leadingIcon = Icons.Filled.Search,
                      testTag = "trip_invite_follower_search",
                    )
                  }
                  if (available.isEmpty()) {
                    Text(
                      text =
                        if (allEligibleFollowers.isEmpty()) {
                          "No other followers left to invite. Ask friends to follow you on TRAOM, or share invite code ${trip.inviteCode} anytime."
                        } else {
                          "No follower matched \"$inviteSearch\"."
                        },
                      style = MaterialTheme.typography.bodySmall,
                      color = TraomTextSecondary,
                    )
                  } else {
                    available.take(25).forEach { candidate ->
                      val candidateUid = candidate.uid.ifBlank { candidate.id }.trim()
                      val alreadyPending = candidateUid in pendingUids
                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                              onInviteMember(trip, candidateUid, currentUserName, candidate.name)
                              showInviteDialog = false
                            }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        TraomAvatarBadge(
                          initials = candidate.avatarInitials,
                          size = 36.dp,
                          photoBase64 = candidate.photoBase64,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                          Text(candidate.name, color = TraomTextPrimary)
                          Text(
                            text = if (alreadyPending) "Already pending" else "Follows you",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (alreadyPending) TraomTextSecondary else TraomSuccess,
                          )
                        }
                        Text(
                          text = if (alreadyPending) "Resend" else "Invite",
                          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                          color = TraomGold,
                        )
                      }
                    }
                  }
                }
              },
              dismissButton = {
                TextButton(
                  onClick = {
                    showInviteDialog = false
                    onOpenTravelCircle()
                  },
                ) {
                  Text("Find Friends", color = TraomTextSecondary)
                }
              },
              confirmButton = {
                TextButton(onClick = { showInviteDialog = false }) {
                  Text("Close", color = TraomGold)
                }
              },
            )
          }

          memberToRemove?.let { (uid, name) ->
            AlertDialog(
              onDismissRequest = { memberToRemove = null },
              properties = TraomDialogProperties,
              modifier = Modifier.traomDialogModifier(),
              containerColor = TraomSurface,
              title = { Text("Remove Member?", color = TraomTextPrimary) },
              text = { Text("Remove $name from ${trip.name}?", color = TraomTextSecondary) },
              confirmButton = {
                TextButton(
                  onClick = {
                    onRemoveMember(trip, uid)
                    memberToRemove = null
                  }
                ) {
                  Text("Remove", color = TraomError, fontWeight = FontWeight.Bold)
                }
              },
              dismissButton = {
                TextButton(onClick = { memberToRemove = null }) {
                  Text("Cancel", color = TraomTextSecondary)
                }
              },
            )
          }

          if (showLeaveConfirm) {
            AlertDialog(
              onDismissRequest = { showLeaveConfirm = false },
              properties = TraomDialogProperties,
              modifier = Modifier.traomDialogModifier(),
              containerColor = TraomSurface,
              title = { Text("Leave Group Trip?", color = TraomTextPrimary) },
              text = {
                Text(
                  text =
                    if (isCreator && trip.memberUids.size > 1) {
                      "You're the group admin. Leaving will automatically transfer Admin & Owner rights to the next active member so they can manage or delete ${trip.name}."
                    } else {
                      "You will stop receiving messages and location updates for ${trip.name}."
                    },
                  color = TraomTextSecondary,
                )
              },
              confirmButton = {
                TextButton(
                  onClick = {
                    showLeaveConfirm = false
                    onLeaveTrip(trip)
                  }
                ) {
                  Text("Leave", color = TraomError, fontWeight = FontWeight.Bold)
                }
              },
              dismissButton = {
                TextButton(onClick = { showLeaveConfirm = false }) {
                  Text("Stay", color = TraomGold)
                }
              },
            )
          }

          if (showDeleteConfirm) {
            AlertDialog(
              onDismissRequest = { showDeleteConfirm = false },
              properties = TraomDialogProperties,
              modifier = Modifier.traomDialogModifier().testTag("trip_delete_confirm_dialog"),
              containerColor = TraomSurface,
              title = { Text("Delete Group?", color = TraomTextPrimary, fontWeight = FontWeight.Bold) },
              text = {
                Text(
                  text = "Permanently delete \"${trip.name}\"? All group chat messages, expenses, wallet records, and invites for this trip will be removed.",
                  color = TraomTextSecondary,
                )
              },
              confirmButton = {
                TextButton(
                  onClick = {
                    showDeleteConfirm = false
                    onDeleteTrip(trip)
                  },
                  modifier = Modifier.testTag("trip_delete_confirm_button"),
                ) {
                  Text("Delete", color = TraomError, fontWeight = FontWeight.Bold)
                }
              },
              dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                  Text("Cancel", color = TraomTextSecondary)
                }
              },
            )
          }

          if (showEditTripDialog) {
            EditTripDetailsDialog(
              trip = trip,
              onDismiss = { showEditTripDialog = false },
              onSave = { newName, newDest, newStart, newEnd, newBudget ->
                showEditTripDialog = false
                onUpdateTripDetails(newName, newDest, newStart, newEnd, newBudget)
              },
            )
          }

          if (showExtendDatesDialog) {
            ExtendTripDatesDialog(
              trip = trip,
              onDismiss = { showExtendDatesDialog = false },
              onConfirmExtend = { newEndDate ->
                showExtendDatesDialog = false
                onUpdateTripDetails(
                  trip.name,
                  trip.destination,
                  trip.startDate,
                  newEndDate,
                  trip.estimatedBudget,
                )
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TripQuickAction(
  icon: ImageVector,
  label: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeText: String? = null,
) {
  TraomCard(
    modifier = modifier.testTag(testTag),
    onClick = onClick,
    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(imageVector = icon, contentDescription = label, tint = TraomGold, modifier = Modifier.size(20.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = TraomTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!badgeText.isNullOrBlank()) {
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
          color = TraomGoldSoft,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.6f)),
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TraomGold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }
  }
}
