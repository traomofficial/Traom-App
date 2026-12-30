package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CommunityPost
import com.example.data.model.TravelStory
import com.example.data.model.TravelerBadge
import com.example.data.model.isCurrentlyActive
import com.example.data.model.presenceLabel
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
import java.text.SimpleDateFormat
import java.util.Locale

private data class ZoomPhotoRequest(
  val title: String,
  val photoBase64: String,
)

@Composable
fun TravelerMiniProfileDialog(
  traveler: TravelerBadge,
  isSelf: Boolean,
  isFollowing: Boolean,
  followsMe: Boolean,
  onToggleFollow: () -> Unit,
  onRemoveFollower: (() -> Unit)? = null,
  activeStories: List<TravelStory> = emptyList(),
  recentCommunityPosts: List<CommunityPost> = emptyList(),
  mutualTripsCount: Int = 0,
  onOpenStory: ((TravelStory) -> Unit)? = null,
  onReportUser: ((reason: String, details: String, alsoBlock: Boolean) -> Unit)? = null,
  onBlockUser: (() -> Unit)? = null,
  isFollowRequested: Boolean = false,
  hasIncomingFollowRequest: Boolean = false,
  onAcceptFollowRequest: (() -> Unit)? = null,
  onDeclineFollowRequest: (() -> Unit)? = null,
  isAppOwner: Boolean = false,
  onSendDirectMessage: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val canSeePresence = isSelf || isAppOwner || (isFollowing && followsMe)
  val isActive = isSelf || (canSeePresence && traveler.isCurrentlyActive())
  val displayName = traveler.name.trim().ifBlank { "TRAOM Explorer" }
  val bioText =
    traveler.status.trim()
      .takeIf { it.isNotBlank() && !it.equals("Ready for group adventures", ignoreCase = true) }
      .orEmpty()
  val featuredDestination = traveler.featuredDestination.trim()
  val coverBitmap = rememberBase64ImageBitmap(traveler.coverPhotoBase64, targetMaxDimPx = 960)
  val hasCustomCover = coverBitmap != null && traveler.coverPhotoBase64.isNotBlank()
  val hasCustomDp = traveler.photoBase64.isNotBlank()

  var zoomPhotoRequest by remember { mutableStateOf<ZoomPhotoRequest?>(null) }
  var showSafetyMenu by remember { mutableStateOf(false) }
  var showReportDialog by remember { mutableStateOf(false) }
  var showBlockDialog by remember { mutableStateOf(false) }

  val relationshipLabel =
    when {
      isSelf -> "Your Public Traveler Profile"
      hasIncomingFollowRequest -> "Sent you a follow request • Accept or Decline"
      followsMe && isFollowing -> "Mutual Friends • Can invite to group trips"
      followsMe -> "Follows You • Can invite to group trips"
      isFollowing -> "Following • Wait for follow-back to invite"
      isFollowRequested -> "Follow Request Sent • Awaiting approval"
      else -> "TRAOM Explorer"
    }

  val visiblePosts = remember(recentCommunityPosts) { recentCommunityPosts.take(3) }
  val timeFormat = remember { SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault()) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
      modifier =
        Modifier.traomDialogModifier()
          .fillMaxHeight(0.86f)
          .testTag("traveler_mini_profile_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
      ) {
        // Cover Photo Banner + Overlapping Circular DP
        Box(modifier = Modifier.fillMaxWidth().height(172.dp)) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .then(
                  if (hasCustomCover) {
                    Modifier.clickable {
                      zoomPhotoRequest =
                        ZoomPhotoRequest(
                          title = "$displayName • Cover Photo",
                          photoBase64 = traveler.coverPhotoBase64,
                        )
                    }
                  } else {
                    Modifier
                  }
                )
                .testTag("public_profile_cover_banner"),
          ) {
            if (coverBitmap != null) {
              Image(
                bitmap = coverBitmap,
                contentDescription = "$displayName cover photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              TripCoverImage(
                coverKey = "mountains",
                contentDescription = "Traveler cover banner",
                modifier = Modifier.fillMaxSize(),
              )
            }
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(Color(0x66000000), Color(0x33000000), Color(0xDD121216)),
                    )
                  ),
            )
            if (hasCustomCover) {
              Surface(
                color = Color(0x88000000),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ZoomIn,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    text = "View Cover",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                  )
                }
              }
            }
          }

          // Top-Right Controls: Safety Menu (for others) + Close
          Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!isSelf && (onReportUser != null || onBlockUser != null)) {
              Box {
                IconButton(
                  onClick = { showSafetyMenu = true },
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .background(Color(0x88000000))
                      .testTag("public_profile_safety_menu_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Profile safety options",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                }
                DropdownMenu(
                  expanded = showSafetyMenu,
                  onDismissRequest = { showSafetyMenu = false },
                  containerColor = TraomSurfaceElevated,
                ) {
                  if (onReportUser != null) {
                    DropdownMenuItem(
                      text = { Text("Report Traveler", color = TraomTextPrimary) },
                      leadingIcon = {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = TraomError)
                      },
                      onClick = {
                        showSafetyMenu = false
                        showReportDialog = true
                      },
                      modifier = Modifier.testTag("public_profile_menu_report"),
                    )
                  }
                  if (onBlockUser != null) {
                    DropdownMenuItem(
                      text = { Text("Block Traveler", color = TraomError) },
                      leadingIcon = {
                        Icon(Icons.Filled.Block, contentDescription = null, tint = TraomError)
                      },
                      onClick = {
                        showSafetyMenu = false
                        showBlockDialog = true
                      },
                      modifier = Modifier.testTag("public_profile_menu_block"),
                    )
                  }
                }
              }
            }

            IconButton(
              onClick = onDismiss,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .background(Color(0x88000000))
                  .testTag("mini_profile_close_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close traveler profile",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          // Overlapping Circular DP (tappable for full-screen zoom)
          Box(
            modifier =
              Modifier.align(Alignment.BottomCenter)
                .offset(y = 2.dp)
                .clip(CircleShape)
                .background(TraomSurface)
                .padding(3.dp)
                .then(
                  if (hasCustomDp) {
                    Modifier.clickable {
                      zoomPhotoRequest =
                        ZoomPhotoRequest(
                          title = "$displayName • Profile Photo",
                          photoBase64 = traveler.photoBase64,
                        )
                    }
                  } else {
                    Modifier
                  }
                )
                .testTag("public_profile_avatar_zoom_target"),
          ) {
            TraomAvatarBadge(
              initials = traveler.avatarInitials.ifBlank { displayName.take(2).uppercase() },
              size = 82.dp,
              highlighted = followsMe || isSelf,
              photoBase64 = traveler.photoBase64,
              isOnline = if (canSeePresence) isActive else null,
            )
          }
        }

        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = if (isSelf) "$displayName (You)" else displayName,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              textAlign = TextAlign.Center,
            )

            val publicTraomId = traveler.traomId.trim()
            if (publicTraomId.isNotBlank()) {
              Surface(
                onClick = {
                  val clipboard =
                    context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                  clipboard?.setPrimaryClip(ClipData.newPlainText("TRAOM ID", publicTraomId))
                  Toast.makeText(context, "TRAOM ID $publicTraomId copied", Toast.LENGTH_SHORT).show()
                },
                color = TraomGoldSoft,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.9.dp, TraomGold.copy(alpha = 0.72f)),
                modifier = Modifier.testTag("public_profile_traom_id_copy"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "TRAOM ID • $publicTraomId",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                    maxLines = 1,
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy TRAOM ID $publicTraomId",
                    tint = TraomGold,
                    modifier = Modifier.size(13.dp),
                  )
                }
              }
            }

            // Active / Last-seen Presence Pill (strictly for self or mutual followers)
            if (canSeePresence) {
              Surface(
                color =
                  if (isActive) TraomGoldSoft
                  else TraomSurfaceElevated,
                shape = RoundedCornerShape(999.dp),
                border =
                  BorderStroke(
                    0.8.dp,
                    if (isActive) TraomGold.copy(alpha = 0.72f) else TraomBorder,
                  ),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier =
                      Modifier.size(7.dp)
                        .clip(CircleShape)
                        .background(if (isActive) TraomGold else TraomTextSecondary),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (isSelf) "Active now" else traveler.presenceLabel(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isActive) TraomGold else TraomTextSecondary,
                  )
                }
              }
            } else {
              Surface(
                color = TraomSurfaceElevated,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.8.dp, TraomBorder),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Status private to mutual followers",
                    tint = TraomTextSecondary,
                    modifier = Modifier.size(12.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text =
                      when {
                        followsMe -> "Follow back to see active & last seen"
                        isFollowing -> "Active & last seen unlock on follow-back"
                        else -> "Status visible to mutual followers"
                      },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = TraomTextSecondary,
                  )
                }
              }
            }
          }

          // Relationship Badge
          Surface(
            color = if (followsMe) TraomSuccess.copy(alpha = 0.12f) else TraomGoldSoft,
            shape = RoundedCornerShape(10.dp),
            border =
              BorderStroke(
                0.8.dp,
                if (followsMe) TraomSuccess.copy(alpha = 0.45f) else TraomGold.copy(alpha = 0.35f),
              ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = if (followsMe) Icons.Filled.VerifiedUser else Icons.Filled.Explore,
                contentDescription = null,
                tint = if (followsMe) TraomSuccess else TraomGold,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = relationshipLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (followsMe) TraomSuccess else TraomGold,
                textAlign = TextAlign.Center,
              )
            }
          }

          // Quick Public Stats Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (!isSelf) {
              PublicProfileStatTile(
                icon = Icons.Filled.Groups,
                value = "$mutualTripsCount",
                label = if (mutualTripsCount == 1) "Mutual Trip" else "Mutual Trips",
                modifier = Modifier.weight(1f),
              )
            }
            PublicProfileStatTile(
              icon = Icons.Filled.AutoStories,
              value = "${activeStories.size}",
              label = if (activeStories.size == 1) "Story" else "Stories",
              modifier = Modifier.weight(1f),
            )
            PublicProfileStatTile(
              icon = Icons.Filled.Forum,
              value = "${recentCommunityPosts.size}",
              label = if (recentCommunityPosts.size == 1) "Post" else "Posts",
              modifier = Modifier.weight(1f),
            )
          }

          // Bio / Status Card (shown only when traveler has added a bio)
          if (bioText.isNotBlank()) {
            Surface(
              color = TraomSurfaceElevated,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(0.8.dp, TraomBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Text(
                  text = "Bio & Travel Status",
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomTextSecondary,
                )
                Text(
                  text = bioText,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TraomTextPrimary,
                )
              }
            }
          }

          // Featured Destination Card (no Travel Styles shown)
          if (featuredDestination.isNotBlank()) {
            Surface(
              color = TraomSurfaceElevated,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(0.9.dp, TraomGold.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth().testTag("public_profile_featured_destination"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(34.dp)
                      .clip(CircleShape)
                      .background(TraomGoldSoft)
                      .border(0.8.dp, TraomGold.copy(alpha = 0.55f), CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Featured Destination",
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomTextSecondary,
                  )
                  Text(
                    text = featuredDestination,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          // Incoming Follow Request Accept / Decline Banner + Primary Follow Action
          if (!isSelf) {
            if (hasIncomingFollowRequest && onAcceptFollowRequest != null && onDeclineFollowRequest != null) {
              Surface(
                color = TraomGoldSoft.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TraomGold),
                modifier = Modifier.fillMaxWidth().testTag("mini_profile_follow_request_banner"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "$displayName wants to follow you",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = TraomTextPrimary,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    OutlinedButton(
                      onClick = onDeclineFollowRequest,
                      border = BorderStroke(1.dp, TraomError),
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("mini_profile_decline_request_btn"),
                    ) {
                      Text("Decline", color = TraomError, fontWeight = FontWeight.Bold)
                    }
                    Button(
                      onClick = onAcceptFollowRequest,
                      colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("mini_profile_accept_request_btn"),
                    ) {
                      Text("Accept", fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }

            when {
              isFollowing -> {
                OutlinedButton(
                  onClick = onToggleFollow,
                  border = BorderStroke(1.dp, TraomGold),
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                  modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mini_profile_unfollow_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Following",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomTextPrimary,
                    maxLines = 1,
                  )
                }
                if (followsMe && onSendDirectMessage != null) {
                  Spacer(modifier = Modifier.height(8.dp))
                  Button(
                    onClick = {
                      onDismiss()
                      onSendDirectMessage()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mini_profile_message_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.ChatBubble,
                      contentDescription = null,
                      modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Message Privately",
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      maxLines = 1,
                    )
                  }
                }
              }
              isFollowRequested -> {
                OutlinedButton(
                  onClick = onToggleFollow,
                  border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.75f)),
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                  modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mini_profile_cancel_request_button"),
                ) {
                  Text(
                    text = "Requested (Tap to Cancel)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                    maxLines = 1,
                  )
                }
              }
              else -> {
                Button(
                  onClick = onToggleFollow,
                  colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                  modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mini_profile_follow_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = if (followsMe) "Follow Back" else "Follow",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                  )
                }
              }
            }

            if (followsMe && onRemoveFollower != null) {
              TextButton(
                onClick = {
                  onRemoveFollower()
                  onDismiss()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("mini_profile_remove_follower_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.PersonRemove,
                  contentDescription = null,
                  tint = TraomError.copy(alpha = 0.85f),
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Remove Follower",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = TraomError.copy(alpha = 0.85f),
                )
              }
            }
          }

          // Active 24h Travel Stories Section
          if (activeStories.isNotEmpty()) {
            Column(
              modifier = Modifier.fillMaxWidth().testTag("public_profile_stories_section"),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Active Travel Stories (${activeStories.size})",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = TraomGold,
                )
                if (onOpenStory != null) {
                  Text(
                    text = "Tap to watch",
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomTextSecondary,
                  )
                }
              }
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                items(activeStories, key = { it.id.ifBlank { "${it.location}_${it.caption}" } }) { story ->
                  PublicProfileStoryThumb(
                    story = story,
                    onClick = {
                      if (onOpenStory != null) {
                        onDismiss()
                        onOpenStory(story)
                      }
                    },
                  )
                }
              }
            }
          }

          // Recent Community Posts Section
          if (visiblePosts.isNotEmpty()) {
            Column(
              modifier = Modifier.fillMaxWidth().testTag("public_profile_posts_section"),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Recent Community Posts",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
                modifier = Modifier.fillMaxWidth(),
              )
              visiblePosts.forEach { post ->
                val timeText = post.createdAt?.toDate()?.let { timeFormat.format(it) }.orEmpty()
                Surface(
                  color = TraomSurfaceElevated,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(0.8.dp, TraomBorder),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      val tag = post.destinationTag.trim()
                      if (tag.isNotBlank() && !tag.equals("General", ignoreCase = true)) {
                        Surface(
                          color = TraomGoldSoft,
                          shape = RoundedCornerShape(6.dp),
                          border = BorderStroke(0.6.dp, TraomGold.copy(alpha = 0.55f)),
                        ) {
                          Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = TraomGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                          )
                        }
                      } else {
                        Text(
                          text = "Travel Lounge",
                          style = MaterialTheme.typography.labelSmall,
                          color = TraomGold,
                        )
                      }
                      if (timeText.isNotBlank()) {
                        Text(
                          text = timeText,
                          style = MaterialTheme.typography.labelSmall,
                          color = TraomTextSecondary,
                        )
                      }
                    }
                    Text(
                      text = post.content,
                      style = MaterialTheme.typography.bodySmall,
                      color = TraomTextPrimary,
                      maxLines = 3,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }

          // Safety Actions Footer for other users (Report / Block)
          if (!isSelf && (onReportUser != null || onBlockUser != null)) {
            HorizontalDivider(color = TraomBorder.copy(alpha = 0.7f))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (onReportUser != null) {
                OutlinedButton(
                  onClick = { showReportDialog = true },
                  border = BorderStroke(0.9.dp, TraomBorder),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                  modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("public_profile_report_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Flag,
                    contentDescription = null,
                    tint = TraomTextSecondary,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Report",
                    style = MaterialTheme.typography.labelMedium,
                    color = TraomTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              if (onBlockUser != null) {
                OutlinedButton(
                  onClick = { showBlockDialog = true },
                  border = BorderStroke(0.9.dp, TraomError.copy(alpha = 0.45f)),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                  modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("public_profile_block_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = null,
                    tint = TraomError,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Block",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomError,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          } else if (isSelf) {
            Button(
              onClick = onDismiss,
              colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
              shape = RoundedCornerShape(14.dp),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
              Text("Done", fontWeight = FontWeight.Bold, maxLines = 1)
            }
          }

          Spacer(modifier = Modifier.height(4.dp))
        }
      }
    }
  }

  zoomPhotoRequest?.let { req ->
    FullScreenPhotoZoomDialog(
      title = req.title,
      photoBase64 = req.photoBase64,
      onDismiss = { zoomPhotoRequest = null },
    )
  }

  if (showReportDialog && onReportUser != null) {
    ReportContentDialog(
      contentLabel = "Traveler Profile",
      authorName = displayName,
      previewText = bioText,
      onSubmitReport = { reason, details, alsoBlock ->
        onReportUser(reason, details, alsoBlock)
        showReportDialog = false
        if (alsoBlock) {
          onDismiss()
        }
      },
      onDismiss = { showReportDialog = false },
    )
  }

  if (showBlockDialog && onBlockUser != null) {
    BlockUserConfirmDialog(
      targetUserName = displayName,
      onConfirmBlock = {
        showBlockDialog = false
        onBlockUser()
        onDismiss()
      },
      onDismiss = { showBlockDialog = false },
    )
  }
}

@Composable
private fun PublicProfileStatTile(
  icon: ImageVector,
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = TraomSurfaceElevated,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(0.8.dp, TraomBorder),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = TraomGold,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = TraomTextPrimary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun PublicProfileStoryThumb(
  story: TravelStory,
  onClick: () -> Unit,
) {
  val thumbBitmap = rememberBase64ImageBitmap(story.photoBase64, targetMaxDimPx = 320)
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.2.dp, TraomGold.copy(alpha = 0.7f)),
    color = TraomSurfaceElevated,
    modifier = Modifier.width(104.dp).height(134.dp).testTag("public_profile_story_${story.id}"),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (thumbBitmap != null) {
        Image(
          bitmap = thumbBitmap,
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
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color(0x44000000), Color.Transparent, Color(0xCC000000)),
              )
            ),
      )
      if (story.mediaType == "video") {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(6.dp)
              .size(22.dp)
              .clip(CircleShape)
              .background(Color(0x99000000)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Video story",
            tint = TraomGold,
            modifier = Modifier.size(14.dp),
          )
        }
      }
      Column(
        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        if (story.moodTag.isNotBlank()) {
          Text(
            text = story.moodTag,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TraomGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = story.location.ifBlank { "Travel Story" },
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun FullScreenPhotoZoomDialog(
  title: String,
  photoBase64: String,
  onDismiss: () -> Unit,
) {
  val bitmap = rememberBase64ImageBitmap(photoBase64, targetMaxDimPx = 1440)
  var scale by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black)
          .testTag("full_screen_photo_zoom_dialog"),
    ) {
      if (bitmap != null) {
        Image(
          bitmap = bitmap,
          contentDescription = title,
          contentScale = ContentScale.Fit,
          modifier =
            Modifier.fillMaxSize()
              .pointerInput(Unit) {
                detectTapGestures(
                  onDoubleTap = {
                    if (scale > 1.05f) {
                      scale = 1f
                      offset = Offset.Zero
                    } else {
                      scale = 2.25f
                    }
                  },
                )
              }
              .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                  val newScale = (scale * zoom).coerceIn(1f, 4f)
                  scale = newScale
                  if (newScale <= 1.01f) {
                    offset = Offset.Zero
                  } else {
                    val maxPan = 600f * (newScale - 1f)
                    offset =
                      Offset(
                        x = (offset.x + pan.x).coerceIn(-maxPan, maxPan),
                        y = (offset.y + pan.y).coerceIn(-maxPan, maxPan),
                      )
                  }
                }
              }
              .graphicsLayer(
                scaleX = scale,
                scaleY = scale,
                translationX = offset.x,
                translationY = offset.y,
              ),
        )
      }

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .align(Alignment.TopCenter)
            .background(
              Brush.verticalGradient(colors = listOf(Color(0xCC000000), Color.Transparent))
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Pinch or double-tap to zoom",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
          )
        }
        if (scale > 1.05f) {
          TextButton(
            onClick = {
              scale = 1f
              offset = Offset.Zero
            },
          ) {
            Text("Reset", color = TraomGold, fontWeight = FontWeight.Bold)
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(Color(0x88000000))
              .testTag("full_screen_zoom_close_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close photo viewer",
            tint = Color.White,
          )
        }
      }
    }
  }
}
