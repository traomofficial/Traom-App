package com.example.ui.screens

import android.content.Context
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CommunityPost
import com.example.data.model.DirectChatThread
import com.example.data.model.InAppNotificationItem
import com.example.data.model.NotificationCategory
import com.example.data.model.NotificationTarget
import com.example.data.model.PendingTripInvite
import com.example.data.model.TravelStory
import com.example.data.model.TravelerBadge
import com.example.data.model.Trip
import com.example.data.model.UserFollow
import com.example.data.model.isPastEndDate
import com.example.data.model.otherParticipantName
import com.example.data.model.otherParticipantUid
import com.example.data.model.overdueBadgeLabel
import com.example.data.model.parseStoryReactions
import com.example.data.model.parseStoryReplies
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomEmptyState
import com.example.ui.components.TraomTopBar
import com.example.ui.components.traomResponsiveScreen
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationReadStore(context: Context) {
  private val appContext = context.applicationContext
  private val prefs by lazy {
    appContext.getSharedPreferences("traom_notifications_prefs", Context.MODE_PRIVATE)
  }

  fun getSeenIds(uid: String): Set<String> {
    if (uid.isBlank()) return emptySet()
    return prefs.getStringSet("seen_ids_$uid", emptySet()).orEmpty().toSet()
  }

  fun markSeen(uid: String, ids: Collection<String>): Set<String> {
    if (uid.isBlank() || ids.isEmpty()) return getSeenIds(uid)
    val merged = (getSeenIds(uid) + ids).toList().takeLast(400).toSet()
    prefs.edit().putStringSet("seen_ids_$uid", merged).apply()
    return merged
  }
}

fun buildInAppNotifications(
  currentUserId: String,
  pendingFollowRequests: List<UserFollow>,
  pendingTripInvites: List<PendingTripInvite>,
  directChats: List<DirectChatThread>,
  stories: List<TravelStory>,
  trips: List<Trip>,
  travelersByUid: Map<String, TravelerBadge>,
  communityPosts: List<CommunityPost> = emptyList(),
): List<InAppNotificationItem> {
  if (currentUserId.isBlank()) return emptyList()
  val list = mutableListOf<InAppNotificationItem>()

  // 1. Follow Requests (Actionable)
  pendingFollowRequests.forEach { req ->
    val uid = req.followerUid.trim()
    if (uid.isNotEmpty() && uid != currentUserId) {
      val name = travelersByUid[uid]?.name?.ifBlank { req.followerName } ?: req.followerName.ifBlank { "Traveler" }
      list +=
        InAppNotificationItem(
          id = "follow_req_$uid",
          category = NotificationCategory.REQUESTS,
          title = "$name wants to follow you",
          subtitle = "Accept to let them see your updates and invite each other to trips.",
          badgeEmoji = "👋",
          timestampMillis = req.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
          isActionableRequest = true,
          target = NotificationTarget.FollowRequest(followerUid = uid, followerName = name),
        )
    }
  }

  // 2. Trip Invitations (Actionable)
  pendingTripInvites.forEach { invite ->
    list +=
      InAppNotificationItem(
        id = "trip_invite_${invite.id}",
        category = NotificationCategory.REQUESTS,
        title = "Trip Invite: ${invite.tripName.ifBlank { "Group Adventure" }}",
        subtitle = "${invite.senderName.ifBlank { "A friend" }} invited you to ${invite.destination.ifBlank { "a trip" }}.",
        badgeEmoji = "✈️",
        timestampMillis = invite.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        isActionableRequest = true,
        target = NotificationTarget.TripInvite(invite),
      )
  }

  // 3. Unread 1-on-1 Direct Messages
  directChats
    .filter { currentUserId in it.unreadByUids }
    .forEach { thread ->
      val peerUid = thread.otherParticipantUid(currentUserId)
      val peerName = thread.otherParticipantName(currentUserId, travelersByUid)
      val ts = thread.lastMessageAt?.toDate()?.time ?: thread.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
      list +=
        InAppNotificationItem(
          id = "dm_unread_${thread.id}_$ts",
          category = NotificationCategory.ACTIVITY,
          title = "New private message from $peerName",
          subtitle = thread.lastMessage.ifBlank { "Tap to read" },
          badgeEmoji = "💬",
          timestampMillis = ts,
          isActionableRequest = false,
          target = NotificationTarget.DirectChat(peerUid = peerUid, peerName = peerName),
        )
    }

  // 4. Story Mentions & Own Story Reactions/Replies
  stories.forEach { story ->
    if (story.authorId != currentUserId && currentUserId in story.mentionedUserIds) {
      val ts = story.createdAt?.toDate()?.time ?: System.currentTimeMillis()
      list +=
        InAppNotificationItem(
          id = "story_mention_${story.id}",
          category = NotificationCategory.ACTIVITY,
          title = "${story.authorName.ifBlank { "A traveler" }} mentioned you in a story",
          subtitle = "Tap to view or add to your own story.",
          badgeEmoji = "✨",
          timestampMillis = ts,
          target = NotificationTarget.Story(story.id),
        )
    }
    if (story.authorId == currentUserId) {
      parseStoryReactions(story.reactionEntries)
        .filter { it.uid != currentUserId }
        .take(10)
        .forEach { reaction ->
          list +=
            InAppNotificationItem(
              id = "story_react_${story.id}_${reaction.uid}_${reaction.timestampMillis}",
              category = NotificationCategory.ACTIVITY,
              title = "${reaction.name} reacted ${reaction.emoji} to your story",
              subtitle = story.caption.ifBlank { story.location }.ifBlank { "Tap to view story activity" },
              badgeEmoji = reaction.emoji,
              timestampMillis = reaction.timestampMillis.takeIf { it > 0L } ?: (story.createdAt?.toDate()?.time ?: 0L),
              target = NotificationTarget.Story(story.id),
            )
        }
      parseStoryReplies(story.replyEntries)
        .filter { it.uid != currentUserId }
        .take(10)
        .forEach { reply ->
          list +=
            InAppNotificationItem(
              id = "story_reply_${story.id}_${reply.uid}_${reply.timestampMillis}",
              category = NotificationCategory.ACTIVITY,
              title = "${reply.name} replied to your story",
              subtitle = "\"${reply.message}\"",
              badgeEmoji = "💭",
              timestampMillis = reply.timestampMillis.takeIf { it > 0L } ?: (story.createdAt?.toDate()?.time ?: 0L),
              target = NotificationTarget.Story(story.id),
            )
        }
    }
  }

  // 5. Community Chat @Mentions
  communityPosts.forEach { post ->
    if (post.authorId != currentUserId && currentUserId in post.mentionedUserIds) {
      val ts = post.createdAt?.toDate()?.time ?: System.currentTimeMillis()
      list +=
        InAppNotificationItem(
          id = "community_mention_${post.id}",
          category = NotificationCategory.ACTIVITY,
          title = "${post.authorName.ifBlank { "A traveler" }} mentioned you in Community",
          subtitle = "\"${post.content.take(90)}\"",
          badgeEmoji = "📢",
          timestampMillis = ts,
          target = NotificationTarget.CommunityChat,
        )
    }
  }

  // 6. Overdue Active Trips
  trips
    .filter { it.isPastEndDate() }
    .forEach { trip ->
      list +=
        InAppNotificationItem(
          id = "trip_overdue_${trip.id}_${trip.endDate}",
          category = NotificationCategory.ACTIVITY,
          title = "${trip.name} (${trip.overdueBadgeLabel()})",
          subtitle = "Extend trip dates or mark it completed to save memories & wrap up.",
          badgeEmoji = "⏰",
          timestampMillis = trip.updatedAt?.toDate()?.time ?: System.currentTimeMillis() - 60_000L,
          target = NotificationTarget.TripDetail(trip.id),
        )
    }

  return list.sortedWith(
    compareByDescending<InAppNotificationItem> { it.isActionableRequest }
      .thenByDescending { it.timestampMillis }
  )
}

fun countUnreadNotifications(
  items: List<InAppNotificationItem>,
  seenIds: Set<String>,
): Int = items.count { item -> item.isActionableRequest || item.id !in seenIds }

private enum class NotificationFilterTab(val label: String) {
  ALL("All"),
  REQUESTS("Requests"),
  ACTIVITY("Activity"),
}

@Composable
fun NotificationsCenterScreen(
  notifications: List<InAppNotificationItem>,
  seenIds: Set<String>,
  onBack: () -> Unit,
  onMarkAllRead: () -> Unit,
  onMarkSingleRead: (String) -> Unit,
  onAcceptFollowRequest: (followerUid: String, followerName: String) -> Unit,
  onDeclineFollowRequest: (followerUid: String, followerName: String) -> Unit,
  onAcceptTripInvite: (PendingTripInvite) -> Unit,
  onDeclineTripInvite: (PendingTripInvite) -> Unit,
  onOpenDirectChat: (peerUid: String, peerName: String) -> Unit,
  onOpenStory: (storyId: String) -> Unit,
  onOpenTripDetail: (tripId: String) -> Unit,
  onOpenCommunity: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember { mutableStateOf(NotificationFilterTab.ALL) }
  val timeFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

  val filtered =
    remember(notifications, selectedTab) {
      when (selectedTab) {
        NotificationFilterTab.ALL -> notifications
        NotificationFilterTab.REQUESTS -> notifications.filter { it.category == NotificationCategory.REQUESTS }
        NotificationFilterTab.ACTIVITY -> notifications.filter { it.category == NotificationCategory.ACTIVITY }
      }
    }
  val hasUnreadActivity = remember(notifications, seenIds) {
    notifications.any { !it.isActionableRequest && it.id !in seenIds }
  }

  Column(
    modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      TraomTopBar(
        title = "Notifications",
        onBack = onBack,
        trailing = {
          if (hasUnreadActivity) {
            TextButton(
              onClick = onMarkAllRead,
              modifier = Modifier.testTag("notifications_mark_all_read"),
            ) {
              Icon(
                imageVector = Icons.Filled.DoneAll,
                contentDescription = "Mark all read",
                tint = TraomGold,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Mark read", color = TraomGold, style = MaterialTheme.typography.labelMedium)
            }
          }
        },
      )

      // Filter Tabs Row
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        NotificationFilterTab.entries.forEach { tab ->
          val count =
            when (tab) {
              NotificationFilterTab.ALL -> notifications.size
              NotificationFilterTab.REQUESTS -> notifications.count { it.category == NotificationCategory.REQUESTS }
              NotificationFilterTab.ACTIVITY -> notifications.count { it.category == NotificationCategory.ACTIVITY }
            }
          val isSelected = selectedTab == tab
          Surface(
            onClick = { selectedTab = tab },
            color = if (isSelected) TraomGold else TraomSurfaceElevated,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, if (isSelected) TraomGold else TraomBorder),
            modifier = Modifier.weight(1f).heightIn(min = 40.dp).testTag("notif_tab_${tab.name.lowercase()}"),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
              Text(
                text = if (count > 0) "${tab.label} ($count)" else tab.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) TraomOnGold else TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      if (filtered.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
          TraomEmptyState(
            icon = Icons.Filled.NotificationsNone,
            title = "All Caught Up!",
            message =
              when (selectedTab) {
                NotificationFilterTab.REQUESTS -> "No pending follow requests or trip invitations right now."
                NotificationFilterTab.ACTIVITY -> "No recent story mentions, reactions, replies, or unread messages."
                NotificationFilterTab.ALL -> "Follow requests, trip invites, story reactions, and private messages will appear here."
              },
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().testTag("notifications_list"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(items = filtered, key = { it.id }) { item ->
            val isUnread = item.isActionableRequest || item.id !in seenIds
            val timeLabel =
              remember(item.timestampMillis) {
                if (item.timestampMillis > 0L) timeFormat.format(Date(item.timestampMillis)) else ""
              }

            TraomCard(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(18.dp))
                  .clickable(enabled = !item.isActionableRequest) {
                    onMarkSingleRead(item.id)
                    when (val target = item.target) {
                      is NotificationTarget.DirectChat -> onOpenDirectChat(target.peerUid, target.peerName)
                      is NotificationTarget.Story -> onOpenStory(target.storyId)
                      is NotificationTarget.TripDetail -> onOpenTripDetail(target.tripId)
                      is NotificationTarget.CommunityChat -> onOpenCommunity()
                      else -> Unit
                    }
                  }
                  .testTag("notif_item_${item.id}"),
              contentPadding = PaddingValues(14.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
              ) {
                Surface(
                  color = if (isUnread) TraomGoldSoft else TraomSurfaceElevated,
                  shape = CircleShape,
                  border = BorderStroke(1.dp, if (isUnread) TraomGold.copy(alpha = 0.6f) else TraomBorder),
                  modifier = Modifier.size(42.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(text = item.badgeEmoji, fontSize = 19.sp)
                  }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.titleSmall,
                      color = TraomTextPrimary,
                      fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    if (isUnread) {
                      Spacer(modifier = Modifier.width(8.dp))
                      Box(
                        modifier = Modifier.size(9.dp).clip(CircleShape).background(TraomGold),
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(3.dp))
                  Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (timeLabel.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = timeLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = TraomTextSecondary.copy(alpha = 0.78f),
                    )
                  }

                  // Inline Accept / Decline for Follow Requests & Trip Invites
                  when (val target = item.target) {
                    is NotificationTarget.FollowRequest -> {
                      Spacer(modifier = Modifier.height(10.dp))
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        OutlinedButton(
                          onClick = { onDeclineFollowRequest(target.followerUid, target.followerName) },
                          border = BorderStroke(1.dp, TraomError.copy(alpha = 0.7f)),
                          shape = RoundedCornerShape(10.dp),
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                          modifier = Modifier.weight(1f).heightIn(min = 40.dp).testTag("notif_decline_follow_${target.followerUid}"),
                        ) {
                          Icon(Icons.Filled.Close, contentDescription = null, tint = TraomError, modifier = Modifier.size(15.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("Decline", color = TraomError, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Button(
                          onClick = { onAcceptFollowRequest(target.followerUid, target.followerName) },
                          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
                          shape = RoundedCornerShape(10.dp),
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                          modifier = Modifier.weight(1f).heightIn(min = 40.dp).testTag("notif_accept_follow_${target.followerUid}"),
                        ) {
                          Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("Accept", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                    is NotificationTarget.TripInvite -> {
                      Spacer(modifier = Modifier.height(10.dp))
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        OutlinedButton(
                          onClick = { onDeclineTripInvite(target.invite) },
                          border = BorderStroke(1.dp, TraomError.copy(alpha = 0.7f)),
                          shape = RoundedCornerShape(10.dp),
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                          modifier = Modifier.weight(1f).heightIn(min = 40.dp).testTag("notif_decline_trip_${target.invite.id}"),
                        ) {
                          Icon(Icons.Filled.Close, contentDescription = null, tint = TraomError, modifier = Modifier.size(15.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("Decline", color = TraomError, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Button(
                          onClick = { onAcceptTripInvite(target.invite) },
                          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
                          shape = RoundedCornerShape(10.dp),
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                          modifier = Modifier.weight(1f).heightIn(min = 40.dp).testTag("notif_accept_trip_${target.invite.id}"),
                        ) {
                          Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("Join Trip", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                    else -> Unit
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
