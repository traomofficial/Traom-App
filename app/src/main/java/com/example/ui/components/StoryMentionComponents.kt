package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TravelerBadge
import com.example.data.model.UserFollow
import com.example.data.model.isPendingRequest
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary

data class StoryMentionCandidate(
  val uid: String,
  val name: String,
  val initials: String,
  val photoBase64: String = "",
  val relationshipLabel: String = "Follower",
)

fun buildStoryMentionCandidates(
  currentUserId: String,
  followers: List<UserFollow>,
  following: List<UserFollow>,
  travelers: List<TravelerBadge>,
  blockedUids: Set<String> = emptySet(),
): List<StoryMentionCandidate> {
  val travelerByUid =
    travelers.associateBy { it.uid.ifBlank { it.id }.trim() }
  val followerNames = LinkedHashMap<String, String>()
  followers.forEach { edge ->
    if (edge.isPendingRequest()) return@forEach
    val uid = edge.followerUid.trim()
    if (uid.isNotBlank() && uid != currentUserId && uid !in blockedUids) {
      followerNames[uid] = edge.followerName.trim()
    }
  }
  val followingNames = LinkedHashMap<String, String>()
  following.forEach { edge ->
    if (edge.isPendingRequest()) return@forEach
    val uid = edge.followingUid.trim()
    if (uid.isNotBlank() && uid != currentUserId && uid !in blockedUids) {
      followingNames[uid] = edge.followingName.trim()
    }
  }
  val allUids = LinkedHashSet<String>()
  allUids.addAll(followingNames.keys)
  allUids.addAll(followerNames.keys)
  return allUids.map { uid ->
    val badge = travelerByUid[uid]
    val displayName =
      badge?.name?.trim()?.takeIf { it.isNotBlank() }
        ?: followingNames[uid]?.takeIf { it.isNotBlank() }
        ?: followerNames[uid]?.takeIf { it.isNotBlank() }
        ?: "Traveler"
    val initials =
      badge?.avatarInitials?.trim()?.takeIf { it.isNotBlank() }
        ?: displayName
          .split(" ")
          .filter { it.isNotBlank() }
          .take(2)
          .joinToString("") { it.take(1).uppercase() }
          .ifBlank { "TR" }
    val isFollower = uid in followerNames
    val isFollowing = uid in followingNames
    val relation =
      when {
        isFollower && isFollowing -> "Mutual"
        isFollowing -> "Following"
        else -> "Follower"
      }
    StoryMentionCandidate(
      uid = uid,
      name = displayName,
      initials = initials,
      photoBase64 = badge?.photoBase64.orEmpty(),
      relationshipLabel = relation,
    )
  }.sortedBy { it.name.lowercase() }
}

@Composable
fun StoryMentionPickerPanel(
  candidates: List<StoryMentionCandidate>,
  selectedUsers: List<StoryMentionCandidate>,
  onToggleUser: (StoryMentionCandidate) -> Unit,
  onClearAll: () -> Unit,
  onDone: () -> Unit,
  modifier: Modifier = Modifier,
  maxMentions: Int = 10,
) {
  var searchQuery by remember { mutableStateOf("") }
  val selectedIds = remember(selectedUsers) { selectedUsers.map { it.uid }.toSet() }
  val filtered =
    remember(candidates, searchQuery) {
      val q = searchQuery.trim()
      if (q.isEmpty()) candidates
      else candidates.filter { it.name.contains(q, ignoreCase = true) }
    }

  Surface(
    color = Color(0xEB14141A),
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
    modifier = modifier.fillMaxWidth().testTag("story_mention_picker_panel"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.AlternateEmail,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text =
              if (selectedUsers.isEmpty()) "Mention Followers"
              else "Mentioned (${selectedUsers.size}/$maxMentions)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = TraomGold,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (selectedUsers.isNotEmpty()) {
            Text(
              text = "Clear",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = TraomTextSecondary,
              modifier =
                Modifier.clip(RoundedCornerShape(8.dp))
                  .clickable(onClick = onClearAll)
                  .padding(horizontal = 8.dp, vertical = 4.dp)
                  .testTag("story_mention_clear_all"),
            )
          }
          Surface(
            onClick = onDone,
            color = TraomGoldSoft,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(0.8.dp, TraomGold),
            modifier = Modifier.testTag("story_mention_done_button"),
          ) {
            Text(
              text = "Done",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = TraomGold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
        }
      }

      Text(
        text = "Mentioned travelers get notified and can add this story to their own story.",
        fontSize = 11.sp,
        color = TraomTextSecondary,
      )

      if (candidates.isNotEmpty()) {
        Surface(
          color = Color(0xFF22222A),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color(0x28FFFFFF)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = TraomTextSecondary,
              modifier = Modifier.size(16.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
              if (searchQuery.isEmpty()) {
                Text(
                  text = "Search followers or following...",
                  fontSize = 13.sp,
                  color = TraomTextSecondary,
                )
              }
              BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(40) },
                singleLine = true,
                textStyle = TextStyle(color = TraomTextPrimary, fontSize = 13.sp),
                cursorBrush = SolidColor(TraomGold),
                modifier = Modifier.fillMaxWidth().testTag("story_mention_search_input"),
              )
            }
            if (searchQuery.isNotEmpty()) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Clear search",
                tint = TraomTextSecondary,
                modifier =
                  Modifier.size(16.dp)
                    .clickable { searchQuery = "" },
              )
            }
          }
        }
      }

      if (candidates.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Follow travelers or gain followers in your Travel Circle to @mention them here.",
            fontSize = 12.sp,
            color = TraomTextSecondary,
          )
        }
      } else if (filtered.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "No matching followers found.",
            fontSize = 12.sp,
            color = TraomTextSecondary,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 210.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(filtered, key = { it.uid }) { user ->
            val isSelected = user.uid in selectedIds
            val canToggle = isSelected || selectedUsers.size < maxMentions
            Surface(
              onClick = { if (canToggle) onToggleUser(user) },
              color = if (isSelected) TraomGoldSoft else Color(0xFF1F1F26),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, if (isSelected) TraomGold else Color(0x22FFFFFF)),
              modifier = Modifier.fillMaxWidth().testTag("story_mention_row_${user.uid}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  TraomAvatarBadge(
                    initials = user.initials,
                    size = 34.dp,
                    highlighted = isSelected,
                    photoBase64 = user.photoBase64.ifBlank { null },
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "@${user.name}",
                      fontSize = 13.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = if (isSelected) TraomGold else Color.White,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = user.relationshipLabel,
                      fontSize = 11.sp,
                      color = TraomTextSecondary,
                    )
                  }
                }
                Box(
                  modifier =
                    Modifier.size(24.dp)
                      .clip(CircleShape)
                      .background(if (isSelected) TraomGold else Color.Transparent)
                      .border(
                        width = 1.5.dp,
                        color = if (isSelected) TraomGold else Color(0x66FFFFFF),
                        shape = CircleShape,
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Filled.Check,
                      contentDescription = "Mentioned",
                      tint = TraomOnGold,
                      modifier = Modifier.size(14.dp),
                    )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryMentionChipsRow(
  mentionedPairs: List<Pair<String, String>>,
  currentUserId: String,
  onMentionClick: (uid: String, name: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (mentionedPairs.isEmpty()) return
  FlowRow(
    modifier = modifier.testTag("story_mentions_chips_row"),
    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    mentionedPairs.forEach { (uid, rawName) ->
      val displayName = rawName.trim().ifBlank { "Traveler" }
      val isMe = currentUserId.isNotBlank() && uid == currentUserId
      Surface(
        onClick = { onMentionClick(uid, displayName) },
        color = if (isMe) Color(0xCC2A2210) else Color(0x9914141A),
        shape = RoundedCornerShape(16.dp),
        border =
          BorderStroke(
            width = 1.dp,
            color = if (isMe) TraomGold else Color(0x55FFFFFF),
          ),
        modifier = Modifier.testTag("story_mention_chip_$uid"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Text(
            text = "@$displayName",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isMe) TraomGold else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun StoryReshareActionButton(
  isResharing: Boolean,
  alreadyReshared: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = { if (!isResharing && !alreadyReshared) onClick() },
    color =
      when {
        alreadyReshared -> TraomSuccess.copy(alpha = 0.22f)
        else -> Color(0xE6FFFFFF)
      },
    shape = RoundedCornerShape(22.dp),
    border =
      BorderStroke(
        width = 1.dp,
        color = if (alreadyReshared) TraomSuccess else Color.White,
      ),
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .height(40.dp)
        .testTag("story_reshare_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      when {
        isResharing -> {
          CircularProgressIndicator(
            strokeWidth = 2.dp,
            color = Color(0xFF121216),
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = "Adding...",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF121216),
          )
        }
        alreadyReshared -> {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = TraomSuccess,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Added to story",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TraomSuccess,
          )
        }
        else -> {
          Icon(
            imageVector = Icons.Filled.AddCircleOutline,
            contentDescription = null,
            tint = Color(0xFF121216),
            modifier = Modifier.size(17.dp),
          )
          Text(
            text = "Add to your story",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF121216),
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}

@Composable
fun StoryResharedFromBadge(
  originalAuthorName: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cleanName = originalAuthorName.trim()
  if (cleanName.isBlank()) return
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(6.dp))
        .clickable(onClick = onClick)
        .padding(top = 2.dp, bottom = 1.dp, end = 4.dp)
        .testTag("story_reshared_from_badge"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = Icons.Filled.Repeat,
      contentDescription = null,
      tint = Color.White.copy(alpha = 0.85f),
      modifier = Modifier.size(12.dp),
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = "Shared from @$cleanName",
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = Color.White.copy(alpha = 0.88f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
