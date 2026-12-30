package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.TravelerBadge
import com.example.data.model.UserFollow
import com.example.data.model.filterDiscoverableForFollow
import com.example.data.model.filterInvitableFollowers
import com.example.data.model.isCurrentlyActive
import com.example.data.model.isExactTraomIdMatch
import com.example.data.model.matchesTravelerQuery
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

enum class TravelCircleTab {
  FOLLOWERS,
  FOLLOWING,
  FIND,
}

@Composable
fun TravelCircleDialog(
  currentUserId: String,
  myFollowers: List<UserFollow>,
  myFollowing: List<UserFollow>,
  travelers: List<TravelerBadge>,
  blockedUids: Set<String> = emptySet(),
  initialTab: TravelCircleTab = TravelCircleTab.FOLLOWERS,
  onFollowUser: (targetUid: String, targetName: String) -> Unit,
  onUnfollowUser: (targetUid: String, targetName: String) -> Unit,
  onRemoveFollower: (followerUid: String, followerName: String) -> Unit,
  onOpenTravelerProfile: ((uid: String, fallbackName: String) -> Unit)? = null,
  onSearchByTraomId: (String) -> Unit = {},
  pendingFollowRequests: List<UserFollow> = emptyList(),
  sentFollowRequests: List<UserFollow> = emptyList(),
  onAcceptFollowRequest: (followerUid: String, followerName: String) -> Unit = { _, _ -> },
  onDeclineFollowRequest: (followerUid: String, followerName: String) -> Unit = { _, _ -> },
  onCancelFollowRequest: (targetUid: String, targetName: String) -> Unit = onUnfollowUser,
  isAppOwner: Boolean = false,
  onOpenDirectChat: ((peerUid: String, peerName: String) -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
  var searchQuery by remember { mutableStateOf("") }
  var inspectingTraveler by remember { mutableStateOf<TravelerBadge?>(null) }

  LaunchedEffect(searchQuery) {
    val clean = searchQuery.trim()
    if (clean.isEmpty()) return@LaunchedEffect
    if (com.example.data.model.normalizeTraomIdQuery(clean) != null) {
      delay(300L)
      onSearchByTraomId(clean)
    }
  }

  val followerUidSet = remember(myFollowers) {
    myFollowers.mapNotNull { it.followerUid.trim().takeIf { id -> id.isNotEmpty() } }.toSet()
  }
  val followingUidSet = remember(myFollowing) {
    myFollowing.mapNotNull { it.followingUid.trim().takeIf { id -> id.isNotEmpty() } }.toSet()
  }
  val sentRequestUidSet = remember(sentFollowRequests) {
    sentFollowRequests.mapNotNull { it.followingUid.trim().takeIf { id -> id.isNotEmpty() } }.toSet()
  }
  val pendingRequesterUidSet = remember(pendingFollowRequests) {
    pendingFollowRequests.mapNotNull { it.followerUid.trim().takeIf { id -> id.isNotEmpty() } }.toSet()
  }
  val travelerByUid = remember(travelers) {
    travelers
      .mapNotNull { badge ->
        val uid = badge.uid.ifBlank { badge.id }.trim()
        if (uid.isEmpty()) null else uid to badge
      }
      .toMap()
  }

  val filteredPendingRequests = remember(currentUserId, pendingFollowRequests, travelerByUid, blockedUids, searchQuery) {
    val cleanQuery = searchQuery.trim()
    pendingFollowRequests
      .filter { req ->
        val uid = req.followerUid.trim()
        uid.isNotEmpty() && uid != currentUserId && uid !in blockedUids
      }
      .filter { req ->
        if (cleanQuery.isEmpty()) true
        else {
          val badge = travelerByUid[req.followerUid.trim()]
          req.followerName.contains(cleanQuery, ignoreCase = true) ||
            (badge != null && badge.matchesTravelerQuery(cleanQuery))
        }
      }
  }

  val filteredSentRequests = remember(currentUserId, sentFollowRequests, travelerByUid, blockedUids, searchQuery) {
    val cleanQuery = searchQuery.trim()
    sentFollowRequests
      .filter { req ->
        val uid = req.followingUid.trim()
        uid.isNotEmpty() && uid != currentUserId && uid !in blockedUids
      }
      .filter { req ->
        if (cleanQuery.isEmpty()) true
        else {
          val badge = travelerByUid[req.followingUid.trim()]
          req.followingName.contains(cleanQuery, ignoreCase = true) ||
            (badge != null && badge.matchesTravelerQuery(cleanQuery))
        }
      }
  }

  val filteredFollowers = remember(currentUserId, myFollowers, travelers, blockedUids, searchQuery) {
    filterInvitableFollowers(
      currentUserId = currentUserId,
      myFollowers = myFollowers,
      travelers = travelers,
      blockedUids = blockedUids,
      query = searchQuery,
    )
  }

  val filteredFollowing = remember(currentUserId, myFollowing, followerUidSet, isAppOwner, travelerByUid, blockedUids, searchQuery) {
    val cleanQuery = searchQuery.trim()
    myFollowing
      .mapNotNull { edge ->
        val targetUid = edge.followingUid.trim()
        if (targetUid.isEmpty() || targetUid == currentUserId || targetUid in blockedUids) {
          null
        } else {
          val badge = travelerByUid[targetUid]
          if (badge != null) {
            badge.copy(uid = targetUid)
          } else {
            val safeName = edge.followingName.trim().ifBlank { "Traveler ${targetUid.take(5)}" }
            val initials =
              safeName
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "TR" }
            TravelerBadge(
              id = targetUid,
              uid = targetUid,
              name = safeName,
              avatarInitials = initials,
              status = "TRAOM Explorer",
              discoverable = true,
            )
          }
        }
      }
      .distinctBy { it.uid }
      .filter { badge -> badge.matchesTravelerQuery(cleanQuery) }
      .sortedWith(
        compareByDescending<TravelerBadge> { cleanQuery.isNotEmpty() && it.isExactTraomIdMatch(cleanQuery) }
          .thenByDescending { (isAppOwner || it.uid in followerUidSet) && it.isCurrentlyActive() }
          .thenBy { it.name.lowercase() }
      )
  }

  val discoverList = remember(currentUserId, travelers, blockedUids, searchQuery) {
    filterDiscoverableForFollow(
      currentUserId = currentUserId,
      travelers = travelers,
      blockedUids = blockedUids,
      query = searchQuery,
    )
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomBorder),
      modifier = Modifier.traomDialogModifier().fillMaxHeight(0.86f),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(CircleShape)
                  .background(TraomGoldSoft),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Group,
                contentDescription = null,
                tint = TraomGold,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text = "Travel Circle",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = "Your followers appear directly in New Group invites",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("travel_circle_close"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close Travel Circle",
              tint = TraomTextSecondary,
            )
          }
        }

        // 3-Tab Segmented Bar: Followers | Following | Find
        Surface(
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            CircleTabChip(
              label =
                if (pendingFollowRequests.isNotEmpty()) {
                  "Followers (${myFollowers.size}) • ${pendingFollowRequests.size}"
                } else {
                  "Followers (${myFollowers.size})"
                },
              selected = selectedTab == TravelCircleTab.FOLLOWERS,
              testTag = "travel_circle_tab_followers",
              onClick = { selectedTab = TravelCircleTab.FOLLOWERS },
              modifier = Modifier.weight(1f),
            )
            CircleTabChip(
              label = "Following (${myFollowing.size})",
              selected = selectedTab == TravelCircleTab.FOLLOWING,
              testTag = "travel_circle_tab_following",
              onClick = { selectedTab = TravelCircleTab.FOLLOWING },
              modifier = Modifier.weight(1f),
            )
            CircleTabChip(
              label = "Find",
              selected = selectedTab == TravelCircleTab.FIND,
              testTag = "travel_circle_tab_find",
              onClick = { selectedTab = TravelCircleTab.FIND },
              modifier = Modifier.weight(0.72f),
            )
          }
        }

        // Search Bar
        TraomTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          label = "",
          placeholder =
            when (selectedTab) {
              TravelCircleTab.FOLLOWERS -> "Search followers by name or ID (TBB-01)..."
              TravelCircleTab.FOLLOWING -> "Search following by name or ID (TBB-01)..."
              TravelCircleTab.FIND -> "Search by name or TRAOM ID (e.g. TBB-01)..."
            },
          leadingIcon = Icons.Filled.Search,
          testTag = "travel_circle_search_input",
        )

        // List Body
        val activeList =
          when (selectedTab) {
            TravelCircleTab.FOLLOWERS -> filteredFollowers
            TravelCircleTab.FOLLOWING -> filteredFollowing
            TravelCircleTab.FIND -> discoverList
          }
        val hasExtraRequestsInTab =
          (selectedTab == TravelCircleTab.FOLLOWERS && filteredPendingRequests.isNotEmpty()) ||
            (selectedTab == TravelCircleTab.FOLLOWING && filteredSentRequests.isNotEmpty())

        if (activeList.isEmpty() && !hasExtraRequestsInTab) {
          Box(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Group,
                contentDescription = null,
                tint = TraomGold.copy(alpha = 0.7f),
                modifier = Modifier.size(34.dp),
              )
              Text(
                text =
                  when {
                    searchQuery.isNotBlank() -> "No matching travelers found"
                    selectedTab == TravelCircleTab.FOLLOWERS -> "No followers yet"
                    selectedTab == TravelCircleTab.FOLLOWING -> "Not following anyone yet"
                    else -> "No other travelers to discover yet"
                  },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text =
                  when {
                    searchQuery.isNotBlank() -> "Try another spelling or switch to the Find tab."
                    selectedTab == TravelCircleTab.FOLLOWERS ->
                      "When friends send a follow request and you accept it, they'll appear here and in your New Group invite list."
                    selectedTab == TravelCircleTab.FOLLOWING ->
                      "Open the Find tab to send follow requests to travel buddies."
                    else ->
                      "Invite friends to sign in to TRAOM and they'll appear right here."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
              )
              if (selectedTab != TravelCircleTab.FIND && searchQuery.isBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                  onClick = { selectedTab = TravelCircleTab.FIND },
                  border = BorderStroke(1.dp, TraomGold),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                  modifier = Modifier.heightIn(min = 44.dp).testTag("travel_circle_empty_find_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.PersonAdd,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Find Travelers", color = TraomGold, fontWeight = FontWeight.Bold, maxLines = 1)
                }
              }
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
          ) {
            if (selectedTab == TravelCircleTab.FOLLOWERS && filteredPendingRequests.isNotEmpty()) {
              item(key = "pending_follow_requests_header") {
                Text(
                  text = "Pending Follow Requests (${filteredPendingRequests.size})",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = TraomGold,
                  modifier = Modifier.padding(vertical = 2.dp),
                )
              }
              items(
                items = filteredPendingRequests,
                key = { "pending_req_${it.followerUid}" },
              ) { req ->
                val reqUid = req.followerUid.trim()
                val reqBadge = travelerByUid[reqUid]
                val reqName = reqBadge?.name?.ifBlank { req.followerName } ?: req.followerName.ifBlank { "Traveler" }
                FollowRequestActionRow(
                  requesterUid = reqUid,
                  requesterName = reqName,
                  badge = reqBadge,
                  onOpenProfile = {
                    if (onOpenTravelerProfile != null) {
                      onOpenTravelerProfile(reqUid, reqName)
                    } else if (reqBadge != null) {
                      inspectingTraveler = reqBadge
                    }
                  },
                  onAccept = { onAcceptFollowRequest(reqUid, reqName) },
                  onDecline = { onDeclineFollowRequest(reqUid, reqName) },
                )
              }
              if (activeList.isNotEmpty()) {
                item(key = "accepted_followers_divider") {
                  HorizontalDivider(color = TraomBorder, modifier = Modifier.padding(vertical = 4.dp))
                }
              }
            }

            if (selectedTab == TravelCircleTab.FOLLOWING && filteredSentRequests.isNotEmpty()) {
              item(key = "sent_follow_requests_header") {
                Text(
                  text = "Sent Requests (${filteredSentRequests.size})",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = TraomGold,
                  modifier = Modifier.padding(vertical = 2.dp),
                )
              }
              items(
                items = filteredSentRequests,
                key = { "sent_req_${it.followingUid}" },
              ) { req ->
                val targetUid = req.followingUid.trim()
                val badge =
                  travelerByUid[targetUid]?.copy(uid = targetUid)
                    ?: TravelerBadge(
                      id = targetUid,
                      uid = targetUid,
                      name = req.followingName.ifBlank { "Traveler" },
                      avatarInitials = req.followingName.trim().take(2).uppercase().ifBlank { "TR" },
                      discoverable = true,
                    )
                TravelCirclePersonRow(
                  traveler = badge,
                  visibleActive = if (isAppOwner) badge.isCurrentlyActive() else null,
                  isFollowing = false,
                  isRequested = true,
                  followsMe = targetUid in followerUidSet,
                  showRemoveFollower = false,
                  onOpenProfile = {
                    if (onOpenTravelerProfile != null) {
                      onOpenTravelerProfile(badge.uid, badge.name)
                    } else {
                      inspectingTraveler = badge
                    }
                  },
                  onToggleFollow = { onCancelFollowRequest(badge.uid, badge.name) },
                  onRemoveFollower = {},
                )
              }
              if (activeList.isNotEmpty()) {
                item(key = "accepted_following_divider") {
                  HorizontalDivider(color = TraomBorder, modifier = Modifier.padding(vertical = 4.dp))
                }
              }
            }

            items(
              items = activeList,
              key = { "${selectedTab.name}_${it.uid}" },
            ) { traveler ->
              val isFollowing = traveler.uid in followingUidSet
              val isRequested = traveler.uid in sentRequestUidSet
              val followsMe = traveler.uid in followerUidSet
              val visibleActive: Boolean? =
                if (isAppOwner || (isFollowing && followsMe)) traveler.isCurrentlyActive() else null
              TravelCirclePersonRow(
                traveler = traveler,
                visibleActive = visibleActive,
                isFollowing = isFollowing,
                isRequested = isRequested,
                followsMe = followsMe,
                showRemoveFollower = selectedTab == TravelCircleTab.FOLLOWERS,
                onOpenProfile = {
                  if (onOpenTravelerProfile != null) {
                    onOpenTravelerProfile(traveler.uid, traveler.name)
                  } else {
                    inspectingTraveler = traveler
                  }
                },
                onToggleFollow = {
                  when {
                    isFollowing -> onUnfollowUser(traveler.uid, traveler.name)
                    isRequested -> onCancelFollowRequest(traveler.uid, traveler.name)
                    else -> onFollowUser(traveler.uid, traveler.name)
                  }
                },
                onRemoveFollower = {
                  onRemoveFollower(traveler.uid, traveler.name)
                },
                onOpenDirectChat =
                  if (isFollowing && followsMe && onOpenDirectChat != null) {
                    {
                      onDismiss()
                      onOpenDirectChat(traveler.uid, traveler.name)
                    }
                  } else {
                    null
                  },
              )
            }
          }
        }

        HorizontalDivider(color = TraomBorder)

        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          shape = RoundedCornerShape(14.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("travel_circle_done_button"),
        ) {
          Text("Done", fontWeight = FontWeight.Bold, maxLines = 1)
        }
      }
    }
  }

  inspectingTraveler?.let { target ->
    val targetUid = target.uid.ifBlank { target.id }.trim()
    val targetFollowing = targetUid in followingUidSet
    val targetRequested = targetUid in sentRequestUidSet
    val targetFollowsMe = targetUid in followerUidSet
    val targetIncomingReq = targetUid in pendingRequesterUidSet
    TravelerMiniProfileDialog(
      traveler = target,
      isSelf = targetUid == currentUserId,
      isFollowing = targetFollowing,
      isFollowRequested = targetRequested,
      hasIncomingFollowRequest = targetIncomingReq,
      followsMe = targetFollowsMe,
      onAcceptFollowRequest =
        if (targetIncomingReq) {
          { onAcceptFollowRequest(targetUid, target.name) }
        } else {
          null
        },
      onDeclineFollowRequest =
        if (targetIncomingReq) {
          { onDeclineFollowRequest(targetUid, target.name) }
        } else {
          null
        },
      onToggleFollow = {
        when {
          targetFollowing -> onUnfollowUser(targetUid, target.name)
          targetRequested -> onCancelFollowRequest(targetUid, target.name)
          else -> onFollowUser(targetUid, target.name)
        }
      },
      onRemoveFollower =
        if (targetFollowsMe) {
          { onRemoveFollower(targetUid, target.name) }
        } else {
          null
        },
      isAppOwner = isAppOwner,
      onSendDirectMessage =
        if (targetFollowing && targetFollowsMe && onOpenDirectChat != null) {
          {
            inspectingTraveler = null
            onDismiss()
            onOpenDirectChat(targetUid, target.name)
          }
        } else {
          null
        },
      onDismiss = { inspectingTraveler = null },
    )
  }
}

@Composable
private fun CircleTabChip(
  label: String,
  selected: Boolean,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color = if (selected) TraomGold else Color.Transparent,
    shape = RoundedCornerShape(10.dp),
    modifier = modifier.heightIn(min = 40.dp).testTag(testTag),
  ) {
    Box(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        ),
        color = if (selected) TraomOnGold else TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun FollowRequestActionRow(
  requesterUid: String,
  requesterName: String,
  badge: TravelerBadge?,
  onOpenProfile: () -> Unit,
  onAccept: () -> Unit,
  onDecline: () -> Unit,
) {
  val initials =
    badge?.avatarInitials?.ifBlank { null }
      ?: requesterName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "TR" }
  Surface(
    color = TraomGoldSoft.copy(alpha = 0.55f),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth().testTag("follow_request_row_$requesterUid"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpenProfile),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TraomAvatarBadge(
          initials = initials,
          size = 40.dp,
          highlighted = true,
          photoBase64 = badge?.photoBase64.orEmpty(),
          isOnline = null,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = requesterName,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Wants to follow you • Accept to allow group invites",
            style = MaterialTheme.typography.labelSmall,
            color = TraomGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onDecline,
          border = BorderStroke(1.dp, TraomError.copy(alpha = 0.65f)),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.weight(1f).heightIn(min = 40.dp).testTag("decline_follow_req_$requesterUid"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = null,
            tint = TraomError,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Decline",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TraomError,
            maxLines = 1,
          )
        }
        Button(
          onClick = onAccept,
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.weight(1f).heightIn(min = 40.dp).testTag("accept_follow_req_$requesterUid"),
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Accept",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun TravelCirclePersonRow(
  traveler: TravelerBadge,
  visibleActive: Boolean?,
  isFollowing: Boolean,
  isRequested: Boolean = false,
  followsMe: Boolean,
  showRemoveFollower: Boolean,
  onOpenProfile: () -> Unit,
  onToggleFollow: () -> Unit,
  onRemoveFollower: () -> Unit,
  onOpenDirectChat: (() -> Unit)? = null,
) {
  Surface(
    color = TraomSurfaceElevated,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(0.8.dp, if (followsMe) TraomGold.copy(alpha = 0.35f) else TraomBorder),
    modifier = Modifier.fillMaxWidth().testTag("travel_circle_row_${traveler.uid}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier =
          Modifier.weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpenProfile)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TraomAvatarBadge(
          initials = traveler.avatarInitials,
          size = 40.dp,
          highlighted = followsMe,
          photoBase64 = traveler.photoBase64,
          isOnline = visibleActive,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = traveler.name,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
            text =
              when {
                isRequested -> "Request sent • Awaiting approval"
                followsMe && isFollowing -> "Mutual • ${traveler.presenceLabel()}"
                visibleActive != null && followsMe -> "Follows you • ${traveler.presenceLabel()}"
                visibleActive != null && isFollowing -> "Following • ${traveler.presenceLabel()}"
                visibleActive != null -> traveler.presenceLabel()
                followsMe -> "Follows you • Follow back for status"
                isFollowing -> "Following • Status unlocks on follow-back"
                else -> "Follow each other to see status"
              },
            style = MaterialTheme.typography.labelSmall,
            color =
              when {
                isRequested -> TraomGold
                visibleActive == true -> TraomSuccess
                followsMe -> TraomSuccess
                else -> TraomTextSecondary
              },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      if (onOpenDirectChat != null) {
        IconButton(
          onClick = onOpenDirectChat,
          modifier = Modifier.size(40.dp).testTag("circle_dm_btn_${traveler.uid}"),
        ) {
          Icon(
            imageVector = Icons.Filled.ChatBubble,
            contentDescription = "Private chat with ${traveler.name}",
            tint = TraomGold,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      when {
        isFollowing -> {
          OutlinedButton(
            onClick = onToggleFollow,
            border = BorderStroke(1.dp, TraomBorder),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.heightIn(min = 38.dp).testTag("unfollow_btn_${traveler.uid}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = null,
              tint = TraomGold,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Following",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = TraomTextPrimary,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
        isRequested -> {
          OutlinedButton(
            onClick = onToggleFollow,
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.heightIn(min = 38.dp).testTag("cancel_req_btn_${traveler.uid}"),
          ) {
            Text(
              text = "Requested",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = TraomGold,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
        else -> {
          Button(
            onClick = onToggleFollow,
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
            modifier = Modifier.heightIn(min = 38.dp).testTag("follow_btn_${traveler.uid}"),
          ) {
            Icon(
              imageVector = Icons.Filled.PersonAdd,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (followsMe) "Follow Back" else "Follow",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
      if (showRemoveFollower) {
        IconButton(
          onClick = onRemoveFollower,
          modifier = Modifier.size(38.dp).testTag("remove_follower_btn_${traveler.uid}"),
        ) {
          Icon(
            imageVector = Icons.Filled.PersonRemove,
            contentDescription = "Remove follower ${traveler.name}",
            tint = TraomError.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}
