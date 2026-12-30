package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.DELETED_DIRECT_MESSAGE_TEXT
import com.example.data.model.DirectChatMessage
import com.example.data.model.DirectChatThread
import com.example.data.model.DirectMessageReceiptStatus
import com.example.data.model.TravelerBadge
import com.example.data.model.clearedAtFor
import com.example.data.model.isClearedThroughLatestFor
import com.example.data.model.isCurrentlyActive
import com.example.data.model.isLastMessageSeenByPeer
import com.example.data.model.isPeerTyping
import com.example.data.model.isVisibleTo
import com.example.data.model.otherParticipantName
import com.example.data.model.otherParticipantUid
import com.example.data.model.peerReadTimestamp
import com.example.data.model.presenceLabel
import com.example.data.model.resolveDirectMessageReceiptStatus
import com.example.ui.components.TraomAvatarBadge
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomEmptyState
import com.example.ui.components.TraomTopBar
import com.example.ui.components.traomDialogModifier
import com.example.ui.components.traomResponsiveScreen
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomLiquidGlassTop
import com.example.ui.theme.TraomLiquidNavFillTop
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomLiquidSpecularMuted
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DirectMessagesInboxScreen(
  currentUserId: String,
  threads: List<DirectChatThread>,
  mutualFriends: List<TravelerBadge>,
  travelersByUid: Map<String, TravelerBadge>,
  onBack: (() -> Unit)? = null,
  onOpenChat: (peerUid: String, peerName: String) -> Unit,
  onDeleteChats: (peerUids: List<String>) -> Unit = {},
  onOpenTravelCircle: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
  val dateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedPeerUids by remember { mutableStateOf<Set<String>>(emptySet()) }
  var showDeleteChatsConfirm by remember { mutableStateOf(false) }
  var inboxTypingClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
  val normalizedQuery = remember(searchQuery) { searchQuery.trim().lowercase() }
  val isSelectingChats = selectedPeerUids.isNotEmpty()
  val hasAnyPeerTypingEntry =
    remember(threads, currentUserId) {
      threads.any { thread ->
        val peerUid = thread.otherParticipantUid(currentUserId)
        peerUid.isNotBlank() && thread.typingByUid.containsKey(peerUid)
      }
    }
  LaunchedEffect(hasAnyPeerTypingEntry, threads) {
    inboxTypingClockMs = System.currentTimeMillis()
    if (!hasAnyPeerTypingEntry) return@LaunchedEffect
    while (true) {
      delay(1_800L)
      inboxTypingClockMs = System.currentTimeMillis()
    }
  }

  BackHandler(enabled = isSelectingChats) {
    selectedPeerUids = emptySet()
  }

  val filteredMutualFriends =
    remember(mutualFriends, normalizedQuery) {
      if (normalizedQuery.isEmpty()) {
        mutualFriends
      } else {
        mutualFriends.filter { friend ->
          friend.name.lowercase().contains(normalizedQuery) ||
            friend.traomId.lowercase().contains(normalizedQuery) ||
            friend.featuredDestination.lowercase().contains(normalizedQuery)
        }
      }
    }

  val filteredThreads =
    remember(threads, normalizedQuery, currentUserId, travelersByUid) {
      if (normalizedQuery.isEmpty()) {
        threads
      } else {
        threads.filter { thread ->
          val peerUid = thread.otherParticipantUid(currentUserId)
          val peerName = thread.otherParticipantName(currentUserId, travelersByUid)
          val peerBadge = travelersByUid[peerUid]
          val preview =
            if (thread.isClearedThroughLatestFor(currentUserId)) "" else thread.lastMessage
          peerName.lowercase().contains(normalizedQuery) ||
            peerBadge?.traomId?.lowercase()?.contains(normalizedQuery) == true ||
            preview.lowercase().contains(normalizedQuery)
        }
      }
    }

  LaunchedEffect(threads) {
    val activePeers = threads.map { it.otherParticipantUid(currentUserId) }.toSet()
    val pruned = selectedPeerUids.intersect(activePeers)
    if (pruned != selectedPeerUids) {
      selectedPeerUids = pruned
    }
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .statusBarsPadding()
        .let { if (onBack != null) it.navigationBarsPadding() else it },
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      if (isSelectingChats) {
        Surface(
          color = TraomLiquidNavFillTop,
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = { selectedPeerUids = emptySet() },
              modifier = Modifier.size(48.dp).testTag("dm_inbox_selection_cancel"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Cancel chat selection",
                tint = TraomTextPrimary,
              )
            }
            Text(
              text = "${selectedPeerUids.size} selected",
              style = MaterialTheme.typography.titleMedium,
              color = TraomGold,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { showDeleteChatsConfirm = true },
              modifier = Modifier.size(48.dp).testTag("dm_inbox_delete_selected"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Delete selected chats",
                tint = TraomGold,
              )
            }
          }
        }
      } else {
        TraomTopBar(
          title = "Chats",
          onBack = onBack,
        )
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("dm_search_input"),
        placeholder = {
          Text(
            text = "Search friends or messages...",
            style = MaterialTheme.typography.bodyMedium,
            color = TraomTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = "Search chats",
            tint = if (searchQuery.isNotBlank()) TraomGold else TraomTextSecondary,
            modifier = Modifier.size(20.dp),
          )
        },
        trailingIcon =
          if (searchQuery.isNotEmpty()) {
            {
              IconButton(
                onClick = { searchQuery = "" },
                modifier = Modifier.testTag("dm_search_clear"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Clear search",
                  tint = TraomTextSecondary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          } else {
            null
          },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = TraomGold,
            unfocusedBorderColor = TraomLiquidSpecularMuted,
            focusedContainerColor = TraomLiquidPillFill,
            unfocusedContainerColor = TraomLiquidPillFill,
            focusedTextColor = TraomTextPrimary,
            unfocusedTextColor = TraomTextPrimary,
            cursorColor = TraomGold,
          ),
      )

      LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("dm_inbox_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Quick-start strip of Mutual Friends
        if (filteredMutualFriends.isNotEmpty()) {
          item(key = "dm_mutual_strip") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "Mutual Friends (${filteredMutualFriends.size})",
                style = MaterialTheme.typography.labelLarge,
                color = TraomGold,
                fontWeight = FontWeight.Bold,
              )
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
              ) {
                items(items = filteredMutualFriends, key = { "mutual_${it.uid}" }) { friend ->
                  val isActive = friend.isCurrentlyActive()
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                      Modifier.width(70.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                          selectedPeerUids = emptySet()
                          onOpenChat(friend.uid, friend.name)
                        }
                        .padding(vertical = 4.dp)
                        .testTag("dm_start_mutual_${friend.uid}"),
                  ) {
                    Box {
                      TraomAvatarBadge(
                        initials = friend.avatarInitials,
                        photoBase64 = friend.photoBase64,
                        size = 50.dp,
                      )
                      if (isActive) {
                        Box(
                          modifier =
                            Modifier.size(13.dp)
                              .align(Alignment.BottomEnd)
                              .clip(CircleShape)
                              .background(TraomBackground)
                              .padding(2.dp)
                              .clip(CircleShape)
                              .background(TraomSuccess),
                        )
                      }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                      text = friend.name.substringBefore(" ").ifBlank { friend.name },
                      style = MaterialTheme.typography.labelSmall,
                      color = TraomTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      textAlign = TextAlign.Center,
                    )
                  }
                }
              }
            }
          }
        }

        // Conversations List or Empty State
        if (normalizedQuery.isNotEmpty() && filteredThreads.isEmpty() && filteredMutualFriends.isEmpty()) {
          item(key = "dm_search_empty") {
            TraomEmptyState(
              icon = Icons.Filled.Search,
              title = "No Matches Found",
              message = "No mutual friends or messages matched \"$searchQuery\".",
              actionText = "Clear Search",
              onAction = { searchQuery = "" },
            )
          }
        } else if (threads.isEmpty() && normalizedQuery.isEmpty()) {
          item(key = "dm_empty") {
            TraomEmptyState(
              icon = Icons.Filled.ChatBubbleOutline,
              title =
                if (mutualFriends.isEmpty()) "No Mutual Friends Yet"
                else "No Messages Yet",
              message =
                if (mutualFriends.isEmpty()) {
                  "1-on-1 chats are private and unlock once you and another traveler follow each other."
                } else {
                  "Tap any mutual friend above to start a private 1-on-1 travel chat."
                },
              actionText = if (mutualFriends.isEmpty()) "Open Travel Circle" else null,
              onAction = if (mutualFriends.isEmpty()) onOpenTravelCircle else null,
            )
          }
        } else if (filteredThreads.isNotEmpty()) {
          item(key = "dm_threads_header") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Recent Conversations",
                style = MaterialTheme.typography.labelLarge,
                color = TraomTextSecondary,
                fontWeight = FontWeight.SemiBold,
              )
              if (!isSelectingChats) {
                Text(
                  text = "Hold chat to delete",
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomTextSecondary.copy(alpha = 0.72f),
                )
              }
            }
          }
          items(items = filteredThreads, key = { it.id }) { thread ->
            val peerUid = thread.otherParticipantUid(currentUserId)
            val peerName = thread.otherParticipantName(currentUserId, travelersByUid)
            val peerBadge = travelersByUid[peerUid]
            val isUnread = currentUserId in thread.unreadByUids
            val isActive = peerBadge.isCurrentlyActive()
            val isSelected = peerUid in selectedPeerUids
            val isCleared = thread.isClearedThroughLatestFor(currentUserId)
            val isDeletedLast = !isCleared && thread.lastMessage == DELETED_DIRECT_MESSAGE_TEXT
            val timestamp =
              thread.lastMessageAt?.toDate()
                ?: thread.updatedAt?.toDate()
                ?: thread.createdAt?.toDate()
            val timeLabel =
              remember(timestamp) {
                if (timestamp == null) ""
                else {
                  val now = System.currentTimeMillis()
                  if (now - timestamp.time < 24L * 3_600_000L) timeFormat.format(timestamp)
                  else dateFormat.format(timestamp)
                }
              }
            val initials =
              peerBadge?.avatarInitials?.ifBlank { peerName.take(2) } ?: peerName.take(2)

            TraomCard(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(22.dp))
                  .let { base ->
                    if (isSelected) {
                      base
                        .background(TraomGoldSoft)
                        .border(1.5.dp, TraomGold, RoundedCornerShape(22.dp))
                    } else {
                      base
                    }
                  }
                  .combinedClickable(
                    onClick = {
                      if (isSelectingChats) {
                        selectedPeerUids =
                          if (isSelected) selectedPeerUids - peerUid
                          else selectedPeerUids + peerUid
                      } else {
                        onOpenChat(peerUid, peerName)
                      }
                    },
                    onLongClick = {
                      selectedPeerUids =
                        if (isSelected) selectedPeerUids - peerUid
                        else selectedPeerUids + peerUid
                    },
                  )
                  .testTag("dm_thread_row_$peerUid"),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box {
                  TraomAvatarBadge(
                    initials = initials,
                    photoBase64 = peerBadge?.photoBase64.orEmpty(),
                    size = 46.dp,
                  )
                  if (isSelected) {
                    Box(
                      modifier =
                        Modifier.size(20.dp)
                          .align(Alignment.BottomEnd)
                          .clip(CircleShape)
                          .background(TraomGold)
                          .border(1.5.dp, TraomBackground, CircleShape),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = TraomOnGold,
                        modifier = Modifier.size(13.dp),
                      )
                    }
                  } else if (isActive) {
                    Box(
                      modifier =
                        Modifier.size(12.dp)
                          .align(Alignment.BottomEnd)
                          .clip(CircleShape)
                          .background(TraomSurface)
                          .padding(2.dp)
                          .clip(CircleShape)
                          .background(TraomSuccess),
                    )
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
                      text = peerName,
                      style = MaterialTheme.typography.titleSmall,
                      color = TraomTextPrimary,
                      fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    if (timeLabel.isNotBlank() && !isCleared) {
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUnread) TraomGold else TraomTextSecondary,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(3.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    val sentByMe = thread.lastSenderUid == currentUserId
                    val peerTypingNow = thread.isPeerTyping(currentUserId, inboxTypingClockMs)
                    if (peerTypingNow) {
                      Text(
                        text = "typing...",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = TraomGold,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                    } else if (isCleared) {
                      Text(
                        text = "Chat cleared",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = TraomTextSecondary.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                    } else if (isDeletedLast) {
                      Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = TraomTextSecondary.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp),
                      )
                      Spacer(modifier = Modifier.width(5.dp))
                      Text(
                        text = if (sentByMe) "You deleted this message" else "This message was deleted",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = TraomTextSecondary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                    } else {
                      if (sentByMe && thread.lastMessage.isNotBlank()) {
                        val isSeenByPeer = thread.isLastMessageSeenByPeer(currentUserId)
                        Icon(
                          imageVector = if (isSeenByPeer) Icons.Rounded.DoneAll else Icons.Rounded.Check,
                          contentDescription = if (isSeenByPeer) "Seen" else "Sent",
                          tint = if (isSeenByPeer) TraomGold else TraomTextSecondary,
                          modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                      }
                      val prefix = if (sentByMe) "You: " else ""
                      Text(
                        text = (prefix + thread.lastMessage).ifBlank { "Tap to chat" },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isUnread) TraomTextPrimary else TraomTextSecondary,
                        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                    }
                    if (isUnread && !isCleared) {
                      Spacer(modifier = Modifier.width(8.dp))
                      Box(
                        modifier = Modifier.size(10.dp).clip(CircleShape).background(TraomGold),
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

  if (showDeleteChatsConfirm && selectedPeerUids.isNotEmpty()) {
    val count = selectedPeerUids.size
    val singlePeerName =
      if (count == 1) {
        val peerId = selectedPeerUids.first()
        threads.firstOrNull { it.otherParticipantUid(currentUserId) == peerId }
          ?.otherParticipantName(currentUserId, travelersByUid)
          ?: travelersByUid[peerId]?.name
          ?: "this traveler"
      } else {
        null
      }
    AlertDialog(
      onDismissRequest = { showDeleteChatsConfirm = false },
      containerColor = TraomSurface,
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      title = {
        Text(
          text = if (count == 1) "Delete chat with $singlePeerName?" else "Delete $count chats?",
          color = TraomTextPrimary,
        )
      },
      text = {
        Text(
          text = "Messages will be cleared from your chat list. The other person's copy won't be affected, and new messages will reopen the chat.",
          color = TraomTextSecondary,
          style = MaterialTheme.typography.bodySmall,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val targets = selectedPeerUids.toList()
            showDeleteChatsConfirm = false
            selectedPeerUids = emptySet()
            onDeleteChats(targets)
          },
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          modifier = Modifier.testTag("dm_inbox_confirm_delete_chats"),
        ) {
          Text(if (count == 1) "Delete chat" else "Delete chats", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteChatsConfirm = false }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DirectChatConversationScreen(
  currentUserId: String,
  peerUid: String,
  peerName: String,
  peerBadge: TravelerBadge?,
  isMutualFriend: Boolean,
  messages: List<DirectChatMessage>,
  onBack: () -> Unit,
  onSendMessage: (content: String, replyTo: DirectChatMessage?) -> Unit,
  onEditMessage: (messageId: String, newContent: String, affectsLatestMessage: Boolean) -> Unit = { _, _, _ -> },
  onSetTyping: (Boolean) -> Unit = {},
  onDeleteMessagesForMe: (List<String>) -> Unit,
  onDeleteMessagesForEveryone: (messageIds: List<String>, affectsLatestMessage: Boolean) -> Unit,
  onClearChat: () -> Unit = {},
  onDeleteChat: () -> Unit = {},
  onMarkRead: () -> Unit,
  chatThread: DirectChatThread? = null,
  onOpenPeerProfile: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  var draftText by remember { mutableStateOf("") }
  var replyingTo by remember { mutableStateOf<DirectChatMessage?>(null) }
  var editingMessage by remember { mutableStateOf<DirectChatMessage?>(null) }
  var highlightedMessageId by remember { mutableStateOf<String?>(null) }
  var selectedMessageIds by remember { mutableStateOf<Set<String>>(emptySet()) }
  var showDeleteMessagesDialog by remember { mutableStateOf(false) }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var showClearChatDialog by remember { mutableStateOf(false) }
  var showDeleteChatDialog by remember { mutableStateOf(false) }
  var typingClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var wasTypingSent by remember { mutableStateOf(false) }
  val listState = rememberLazyListState()
  val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

  val clearedAt = chatThread?.clearedAtFor(currentUserId)
  val visibleMessages =
    remember(messages, currentUserId, clearedAt) {
      messages.filter { it.isVisibleTo(currentUserId, clearedAt) }
    }
  val isSelectingMessages = selectedMessageIds.isNotEmpty()

  BackHandler(enabled = isSelectingMessages || editingMessage != null || replyingTo != null) {
    when {
      isSelectingMessages -> selectedMessageIds = emptySet()
      editingMessage != null -> {
        editingMessage = null
        draftText = ""
      }
      replyingTo != null -> replyingTo = null
    }
  }

  LaunchedEffect(visibleMessages) {
    val validIds = visibleMessages.map { it.id }.toSet()
    val pruned = selectedMessageIds.intersect(validIds)
    if (pruned != selectedMessageIds) {
      selectedMessageIds = pruned
    }
    if (replyingTo != null && replyingTo?.id !in validIds) {
      replyingTo = null
    }
    if (editingMessage != null && editingMessage?.id !in validIds) {
      editingMessage = null
      draftText = ""
    }
  }

  // Live typing indicator: sender-side throttled heartbeat + idle auto-clear
  LaunchedEffect(draftText, editingMessage, peerUid) {
    val shouldType = editingMessage == null && draftText.isNotBlank()
    if (shouldType) {
      onSetTyping(true)
      wasTypingSent = true
      delay(3_200L)
      onSetTyping(false)
      wasTypingSent = false
    } else if (wasTypingSent) {
      onSetTyping(false)
      wasTypingSent = false
    }
  }

  DisposableEffect(peerUid) {
    onDispose {
      if (wasTypingSent) {
        onSetTyping(false)
      }
    }
  }

  // Live typing indicator: receiver-side expiry clock (ticks only while peer has an active typing entry)
  val hasPeerTypingEntry = chatThread?.typingByUid?.containsKey(peerUid) == true
  LaunchedEffect(hasPeerTypingEntry, chatThread?.typingByUid?.get(peerUid)) {
    typingClockMs = System.currentTimeMillis()
    if (!hasPeerTypingEntry) return@LaunchedEffect
    while (true) {
      delay(1_500L)
      typingClockMs = System.currentTimeMillis()
    }
  }
  val isPeerTypingNow = chatThread?.isPeerTyping(currentUserId, typingClockMs) == true

  val resolvedName = peerBadge?.name?.takeIf { it.isNotBlank() } ?: peerName.ifBlank { "Traveler" }
  val resolvedInitials = peerBadge?.avatarInitials?.ifBlank { resolvedName.take(2) } ?: resolvedName.take(2)
  val isActive = isMutualFriend && peerBadge.isCurrentlyActive()
  val presenceText =
    when {
      isPeerTypingNow -> "typing..."
      isMutualFriend -> peerBadge.presenceLabel()
      else -> "Private chat history"
    }
  val latestPeerMessageMs =
    remember(messages, peerUid) {
      messages
        .asSequence()
        .filter { it.senderId == peerUid && it.createdAt != null }
        .mapNotNull { it.createdAt?.toDate()?.time }
        .maxOrNull()
    }
  val latestVisibleMessageId = visibleMessages.lastOrNull()?.id
  val peerReadTimeLabel =
    remember(chatThread, currentUserId, latestPeerMessageMs) {
      val threadReadMs = chatThread?.peerReadTimestamp(currentUserId)?.toDate()?.time
      val bestReadMs = listOfNotNull(threadReadMs, latestPeerMessageMs).maxOrNull()
      bestReadMs?.let { timeFormat.format(Date(it)) }.orEmpty()
    }
  val selectedMessages =
    remember(visibleMessages, selectedMessageIds) {
      visibleMessages.filter { it.id in selectedMessageIds }
    }
  val singleSelectedMessage =
    if (selectedMessages.size == 1) selectedMessages.first() else null
  val canReplySelected =
    singleSelectedMessage != null && !singleSelectedMessage.deletedForEveryone
  val canEditSelected =
    singleSelectedMessage != null &&
      singleSelectedMessage.senderId == currentUserId &&
      !singleSelectedMessage.deletedForEveryone
  val canCopySelected =
    remember(selectedMessages) {
      selectedMessages.any { !it.deletedForEveryone && it.content.isNotBlank() }
    }
  val canDeleteSelectedForEveryone =
    remember(selectedMessages, currentUserId) {
      selectedMessages.isNotEmpty() &&
        selectedMessages.all { it.senderId == currentUserId && !it.deletedForEveryone }
    }

  val hasUnreadForMe = currentUserId in (chatThread?.unreadByUids ?: emptyList())
  val hasMyReadTimestamp = chatThread?.readAtByUid?.get(currentUserId) != null
  LaunchedEffect(
    peerUid,
    visibleMessages.lastOrNull()?.id,
    chatThread?.lastMessageAt,
    hasUnreadForMe,
    hasMyReadTimestamp,
  ) {
    onMarkRead()
  }

  LaunchedEffect(peerUid, visibleMessages.size, latestVisibleMessageId, isPeerTypingNow) {
    val totalItems = visibleMessages.size + if (isPeerTypingNow) 1 else 0
    if (totalItems > 0) {
      listState.animateScrollToItem(totalItems - 1)
    }
  }

  Column(
    modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      // Liquid Glass Chat Header (switches to WhatsApp Selection Bar when messages are selected)
      Surface(color = TraomLiquidNavFillTop) {
        if (isSelectingMessages) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = { selectedMessageIds = emptySet() },
              modifier = Modifier.size(48.dp).testTag("dm_selection_close_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Exit message selection",
                tint = TraomTextPrimary,
              )
            }
            Text(
              text = "${selectedMessageIds.size}",
              style = MaterialTheme.typography.titleLarge,
              color = TraomGold,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            if (canReplySelected) {
              IconButton(
                onClick = {
                  val target = singleSelectedMessage
                  selectedMessageIds = emptySet()
                  if (target != null) {
                    editingMessage = null
                    replyingTo = target
                  }
                },
                modifier = Modifier.size(48.dp).testTag("dm_selection_reply_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Reply,
                  contentDescription = "Reply to message",
                  tint = TraomTextPrimary,
                )
              }
            }
            if (canEditSelected) {
              IconButton(
                onClick = {
                  val target = singleSelectedMessage
                  selectedMessageIds = emptySet()
                  if (target != null) {
                    replyingTo = null
                    editingMessage = target
                    draftText = target.content
                  }
                },
                modifier = Modifier.size(48.dp).testTag("dm_selection_edit_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Edit,
                  contentDescription = "Edit message",
                  tint = TraomTextPrimary,
                )
              }
            }
            if (canCopySelected) {
              IconButton(
                onClick = {
                  val combinedText =
                    selectedMessages
                      .filter { !it.deletedForEveryone && it.content.isNotBlank() }
                      .joinToString("\n") { it.content }
                  if (combinedText.isNotBlank()) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("TRAOM Message", combinedText))
                    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                  }
                  selectedMessageIds = emptySet()
                },
                modifier = Modifier.size(48.dp).testTag("dm_selection_copy_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.ContentCopy,
                  contentDescription = "Copy selected messages",
                  tint = TraomTextPrimary,
                )
              }
            }
            IconButton(
              onClick = { showDeleteMessagesDialog = true },
              modifier = Modifier.size(48.dp).testTag("dm_selection_delete_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Delete selected messages",
                tint = TraomGold,
              )
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.size(48.dp).testTag("dm_chat_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = TraomTextPrimary,
              )
            }
            Row(
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable(onClick = onOpenPeerProfile)
                  .padding(horizontal = 6.dp, vertical = 4.dp)
                  .testTag("dm_chat_header_profile"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box {
                TraomAvatarBadge(
                  initials = resolvedInitials,
                  photoBase64 = peerBadge?.photoBase64.orEmpty(),
                  size = 40.dp,
                )
                if (isActive) {
                  Box(
                    modifier =
                      Modifier.size(11.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(TraomSurface)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(TraomSuccess),
                  )
                }
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = resolvedName,
                  style = MaterialTheme.typography.titleMedium,
                  color = TraomTextPrimary,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = presenceText,
                  style =
                    if (isPeerTypingNow) {
                      MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic)
                    } else {
                      MaterialTheme.typography.labelSmall
                    },
                  color =
                    when {
                      isPeerTypingNow -> TraomGold
                      isActive -> TraomSuccess
                      else -> TraomTextSecondary
                    },
                  fontWeight = if (isPeerTypingNow) FontWeight.SemiBold else FontWeight.Normal,
                )
              }
            }
            Box {
              IconButton(
                onClick = { showOverflowMenu = true },
                modifier = Modifier.size(48.dp).testTag("dm_chat_more_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.MoreVert,
                  contentDescription = "Chat options",
                  tint = TraomTextPrimary,
                )
              }
              DropdownMenu(
                expanded = showOverflowMenu,
                onDismissRequest = { showOverflowMenu = false },
                containerColor = TraomSurfaceElevated,
              ) {
                DropdownMenuItem(
                  text = { Text("View profile", color = TraomTextPrimary) },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Filled.Person,
                      contentDescription = null,
                      tint = TraomGold,
                    )
                  },
                  onClick = {
                    showOverflowMenu = false
                    onOpenPeerProfile()
                  },
                )
                DropdownMenuItem(
                  text = { Text("Clear chat", color = TraomTextPrimary) },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Filled.DeleteSweep,
                      contentDescription = null,
                      tint = TraomGold,
                    )
                  },
                  modifier = Modifier.testTag("dm_menu_clear_chat"),
                  onClick = {
                    showOverflowMenu = false
                    showClearChatDialog = true
                  },
                )
                DropdownMenuItem(
                  text = { Text("Delete chat", color = TraomGold, fontWeight = FontWeight.SemiBold) },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Filled.DeleteOutline,
                      contentDescription = null,
                      tint = TraomGold,
                    )
                  },
                  modifier = Modifier.testTag("dm_menu_delete_chat"),
                  onClick = {
                    showOverflowMenu = false
                    showDeleteChatDialog = true
                  },
                )
              }
            }
          }
        }
      }
      HorizontalDivider(color = TraomLiquidSpecularMuted)

      // Messages List
      LazyColumn(
        state = listState,
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("dm_messages_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (visibleMessages.isEmpty()) {
          item(key = "dm_chat_empty") {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              TraomAvatarBadge(
                initials = resolvedInitials,
                photoBase64 = peerBadge?.photoBase64.orEmpty(),
                size = 64.dp,
              )
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = "Say hello to $resolvedName",
                style = MaterialTheme.typography.titleMedium,
                color = TraomTextPrimary,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "You follow each other on TRAOM. Plan your next adventure privately here.",
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
                textAlign = TextAlign.Center,
              )
            }
          }
        } else {
          items(items = visibleMessages, key = { it.id }) { msg ->
            val isMine = msg.senderId == currentUserId
            val isSelected = msg.id in selectedMessageIds
            val isDeletedTombstone = msg.deletedForEveryone
            val timeText =
              remember(msg.createdAt) {
                msg.createdAt?.toDate()?.let { timeFormat.format(it) }.orEmpty()
              }
            val receiptStatus =
              if (isMine && !isDeletedTombstone) {
                resolveDirectMessageReceiptStatus(
                  message = msg,
                  thread = chatThread,
                  myUid = currentUserId,
                  peerUid = peerUid,
                  latestPeerMessageMs = latestPeerMessageMs,
                )
              } else {
                null
              }
            val isVeryLastAndSeen =
              isMine &&
                !isDeletedTombstone &&
                msg.id == latestVisibleMessageId &&
                receiptStatus == DirectMessageReceiptStatus.SEEN
            val toggleSelection = {
              selectedMessageIds =
                if (isSelected) selectedMessageIds - msg.id
                else selectedMessageIds + msg.id
            }

            val isHighlighted = highlightedMessageId == msg.id
            var dragOffsetPx by remember(msg.id) { mutableFloatStateOf(0f) }

            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(
                    when {
                      isSelected -> TraomGoldSoft
                      isHighlighted -> TraomGold.copy(alpha = 0.22f)
                      else -> Color.Transparent
                    }
                  )
                  .combinedClickable(
                    onClick = {
                      if (isSelectingMessages) toggleSelection()
                    },
                    onLongClick = { toggleSelection() },
                  )
                  .then(
                    if (!isDeletedTombstone && !isSelectingMessages) {
                      Modifier.pointerInput(msg.id) {
                        detectHorizontalDragGestures(
                          onDragEnd = {
                            if (dragOffsetPx >= 72f) {
                              editingMessage = null
                              replyingTo = msg
                            }
                            dragOffsetPx = 0f
                          },
                          onDragCancel = { dragOffsetPx = 0f },
                          onHorizontalDrag = { _, dragAmount ->
                            val next = (dragOffsetPx + dragAmount).coerceIn(0f, 120f)
                            dragOffsetPx = next
                          },
                        )
                      }
                    } else {
                      Modifier
                    }
                  )
                  .padding(horizontal = 4.dp, vertical = 2.dp),
              horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            ) {
              Surface(
                color =
                  when {
                    isDeletedTombstone -> TraomLiquidPillFill
                    isMine -> TraomGold
                    else -> TraomLiquidGlassTop
                  },
                shape =
                  RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isMine) 18.dp else 4.dp,
                    bottomEnd = if (isMine) 4.dp else 18.dp,
                  ),
                border =
                  when {
                    isSelected -> BorderStroke(1.5.dp, TraomGold)
                    isHighlighted -> BorderStroke(1.5.dp, TraomGold)
                    isDeletedTombstone -> BorderStroke(1.dp, TraomLiquidSpecularMuted)
                    isMine -> null
                    else -> BorderStroke(1.dp, TraomLiquidSpecularMuted)
                  },
                modifier =
                  Modifier.offset { IntOffset(dragOffsetPx.roundToInt(), 0) }
                    .widthIn(max = 290.dp)
                    .combinedClickable(
                      onClick = {
                        if (isSelectingMessages) toggleSelection()
                      },
                      onLongClick = { toggleSelection() },
                    )
                    .testTag("dm_msg_${msg.id}"),
              ) {
                Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                  if (isDeletedTombstone) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = TraomTextSecondary.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp),
                      )
                      Text(
                        text = if (isMine) "You deleted this message" else "This message was deleted",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = TraomTextSecondary,
                      )
                    }
                  } else {
                    if (msg.storyRefCaption.isNotBlank()) {
                      Surface(
                        color = if (isMine) Color.Black.copy(alpha = 0.14f) else TraomGoldSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Icon(
                            imageVector = Icons.Filled.AutoStories,
                            contentDescription = null,
                            tint = if (isMine) TraomOnGold else TraomGold,
                            modifier = Modifier.size(13.dp),
                          )
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(
                            text = "Story: ${msg.storyRefCaption}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMine) TraomOnGold.copy(alpha = 0.9f) else TraomTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                    if (msg.replyToContent.isNotBlank()) {
                      val quotedSender =
                        msg.replyToSenderName.trim().ifBlank { "Message" }
                      Surface(
                        color =
                          if (isMine) Color.Black.copy(alpha = 0.14f)
                          else TraomGoldSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier =
                          Modifier.fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = msg.replyToId.isNotBlank()) {
                              val targetIndex =
                                visibleMessages.indexOfFirst { it.id == msg.replyToId }
                              if (targetIndex >= 0) {
                                coroutineScope.launch {
                                  listState.animateScrollToItem(targetIndex)
                                  highlightedMessageId = msg.replyToId
                                  delay(1_400L)
                                  if (highlightedMessageId == msg.replyToId) {
                                    highlightedMessageId = null
                                  }
                                }
                              }
                            },
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Box(
                            modifier =
                              Modifier.width(3.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isMine) TraomOnGold else TraomGold),
                          )
                          Spacer(modifier = Modifier.width(8.dp))
                          Column(modifier = Modifier.weight(1f)) {
                            Text(
                              text = quotedSender,
                              style = MaterialTheme.typography.labelSmall,
                              color = if (isMine) TraomOnGold else TraomGold,
                              fontWeight = FontWeight.Bold,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                              text = msg.replyToContent,
                              style = MaterialTheme.typography.bodySmall,
                              color =
                                if (isMine) TraomOnGold.copy(alpha = 0.82f)
                                else TraomTextSecondary,
                              maxLines = 2,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                        }
                      }
                    }
                    Text(
                      text = msg.content,
                      style = MaterialTheme.typography.bodyMedium,
                      color = if (isMine) TraomOnGold else TraomTextPrimary,
                    )
                  }
                  if (timeText.isNotBlank() || receiptStatus != null || (!isDeletedTombstone && msg.edited)) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                      modifier = Modifier.align(Alignment.End),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      if (!isDeletedTombstone && msg.edited) {
                        Text(
                          text = "edited",
                          style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                          color =
                            if (isMine) TraomOnGold.copy(alpha = 0.68f)
                            else TraomTextSecondary.copy(alpha = 0.85f),
                        )
                      }
                      if (timeText.isNotBlank()) {
                        Text(
                          text = timeText,
                          style = MaterialTheme.typography.labelSmall,
                          color =
                            if (isMine && !isDeletedTombstone) TraomOnGold.copy(alpha = 0.72f)
                            else TraomTextSecondary,
                        )
                      }
                      if (receiptStatus != null) {
                        val (tickIcon, tickDesc, tickTint, tickSize) =
                          when (receiptStatus) {
                            DirectMessageReceiptStatus.SENDING ->
                              QuadReceiptVisual(
                                icon = Icons.Rounded.Schedule,
                                desc = "Sending",
                                tint = TraomOnGold.copy(alpha = 0.50f),
                                sizeDp = 12.dp,
                              )
                            DirectMessageReceiptStatus.SENT ->
                              QuadReceiptVisual(
                                icon = Icons.Rounded.Check,
                                desc = "Sent",
                                tint = TraomOnGold.copy(alpha = 0.62f),
                                sizeDp = 14.dp,
                              )
                            DirectMessageReceiptStatus.SEEN ->
                              QuadReceiptVisual(
                                icon = Icons.Rounded.DoneAll,
                                desc = "Seen",
                                tint = TraomOnGold,
                                sizeDp = 16.dp,
                              )
                          }
                        Icon(
                          imageVector = tickIcon,
                          contentDescription = tickDesc,
                          tint = tickTint,
                          modifier = Modifier.size(tickSize),
                        )
                      }
                    }
                  }
                }
              }
              if (isVeryLastAndSeen) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                  text = if (peerReadTimeLabel.isNotBlank()) "Seen • $peerReadTimeLabel" else "Seen",
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomGold,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(end = 6.dp).testTag("dm_last_receipt_status"),
                )
              }
            }
          }
          if (isPeerTypingNow) {
            item(key = "dm_peer_typing_bubble") {
              DirectChatTypingIndicatorBubble(
                peerName = resolvedName,
                modifier = Modifier.padding(top = 2.dp),
              )
            }
          }
        }
      }

      // Composer Bar (Text-only with Reply & Edit banners — no photo button)
      HorizontalDivider(color = TraomLiquidSpecularMuted)
      if (!isMutualFriend && visibleMessages.isEmpty() && messages.isEmpty()) {
        Surface(color = TraomLiquidNavFillTop, modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Both of you must follow each other to start a new 1-on-1 private chat.",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          )
        }
      } else {
        Surface(color = TraomLiquidNavFillTop, modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.fillMaxWidth()) {
            val activeEdit = editingMessage
            val activeReply = replyingTo
            if (activeEdit != null) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .background(TraomGoldSoft)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("dm_editing_banner"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.width(3.dp)
                      .height(30.dp)
                      .clip(RoundedCornerShape(2.dp))
                      .background(TraomGold),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                  imageVector = Icons.Filled.Edit,
                  contentDescription = null,
                  tint = TraomGold,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Editing message",
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomGold,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = activeEdit.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(
                  onClick = {
                    editingMessage = null
                    draftText = ""
                  },
                  modifier = Modifier.size(36.dp).testTag("dm_cancel_edit_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cancel editing",
                    tint = TraomTextSecondary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            } else if (activeReply != null) {
              val replyAuthor =
                if (activeReply.senderId == currentUserId) "You"
                else activeReply.senderName.ifBlank { resolvedName }
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .background(TraomGoldSoft)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("dm_reply_banner"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.width(3.dp)
                      .height(30.dp)
                      .clip(RoundedCornerShape(2.dp))
                      .background(TraomGold),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Reply,
                  contentDescription = null,
                  tint = TraomGold,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Replying to $replyAuthor",
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomGold,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = activeReply.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(
                  onClick = { replyingTo = null },
                  modifier = Modifier.size(36.dp).testTag("dm_cancel_reply_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cancel reply",
                    tint = TraomTextSecondary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = draftText,
                onValueChange = { if (it.length <= 1000) draftText = it },
                placeholder = {
                  Text(
                    text = if (activeEdit != null) "Edit message..." else "Message $resolvedName...",
                    color = TraomTextSecondary,
                  )
                },
                maxLines = 4,
                shape = RoundedCornerShape(22.dp),
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TraomGold,
                    unfocusedBorderColor = TraomLiquidSpecularMuted,
                    focusedContainerColor = TraomLiquidPillFill,
                    unfocusedContainerColor = TraomLiquidPillFill,
                    focusedTextColor = TraomTextPrimary,
                    unfocusedTextColor = TraomTextPrimary,
                  ),
                modifier = Modifier.weight(1f).testTag("dm_composer_input"),
              )
              Spacer(modifier = Modifier.width(8.dp))
              val trimmedDraft = draftText.trim()
              val canSubmit =
                if (activeEdit != null) trimmedDraft.isNotEmpty() && trimmedDraft != activeEdit.content.trim()
                else trimmedDraft.isNotEmpty()
              IconButton(
                onClick = {
                  val msg = draftText.trim()
                  if (msg.isNotEmpty()) {
                    if (activeEdit != null) {
                      val affectsLatest = messages.lastOrNull()?.id == activeEdit.id
                      editingMessage = null
                      draftText = ""
                      if (msg != activeEdit.content.trim()) {
                        onEditMessage(activeEdit.id, msg, affectsLatest)
                      }
                    } else {
                      val replySnapshot = replyingTo
                      draftText = ""
                      replyingTo = null
                      wasTypingSent = false
                      onSendMessage(msg, replySnapshot)
                    }
                  }
                },
                enabled = canSubmit,
                modifier =
                  Modifier.size(48.dp)
                    .clip(CircleShape)
                    .background(if (canSubmit) TraomGold else TraomLiquidPillFill)
                    .testTag("dm_send_button"),
              ) {
                Icon(
                  imageVector =
                    if (activeEdit != null) Icons.Rounded.Check else Icons.AutoMirrored.Filled.Send,
                  contentDescription =
                    if (activeEdit != null) "Save edited message" else "Send private message",
                  tint = if (canSubmit) TraomOnGold else TraomTextSecondary,
                )
              }
            }
          }
        }
      }
    }
  }

  // WhatsApp-style Delete Message Dialog ("Delete for everyone" / "Delete for me" / "Cancel")
  if (showDeleteMessagesDialog && selectedMessages.isNotEmpty()) {
    val count = selectedMessages.size
    val latestOverallMsgId = messages.lastOrNull()?.id
    AlertDialog(
      onDismissRequest = { showDeleteMessagesDialog = false },
      containerColor = TraomSurface,
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      title = {
        Text(
          text = if (count == 1) "Delete message?" else "Delete $count messages?",
          color = TraomTextPrimary,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text =
              if (canDeleteSelectedForEveryone) {
                "Choose whether to remove this for everyone in the chat or only for yourself."
              } else {
                "Selected messages will be removed only from your view."
              },
            color = TraomTextSecondary,
            style = MaterialTheme.typography.bodySmall,
          )
          Spacer(modifier = Modifier.height(2.dp))
          if (canDeleteSelectedForEveryone) {
            Button(
              onClick = {
                val ids = selectedMessages.map { it.id }
                val affectsLatest = latestOverallMsgId != null && latestOverallMsgId in ids
                showDeleteMessagesDialog = false
                selectedMessageIds = emptySet()
                onDeleteMessagesForEveryone(ids, affectsLatest)
              },
              colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("dm_delete_for_everyone_button"),
            ) {
              Text("Delete for everyone", fontWeight = FontWeight.Bold)
            }
          }
          OutlinedButton(
            onClick = {
              val ids = selectedMessages.map { it.id }
              showDeleteMessagesDialog = false
              selectedMessageIds = emptySet()
              onDeleteMessagesForMe(ids)
            },
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("dm_delete_for_me_button"),
          ) {
            Text("Delete for me", color = TraomGold, fontWeight = FontWeight.SemiBold)
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(
          onClick = { showDeleteMessagesDialog = false },
          modifier = Modifier.testTag("dm_delete_cancel_button"),
        ) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }

  // Clear Chat Confirmation Dialog
  if (showClearChatDialog) {
    AlertDialog(
      onDismissRequest = { showClearChatDialog = false },
      containerColor = TraomSurface,
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      title = { Text("Clear this chat?", color = TraomTextPrimary) },
      text = {
        Text(
          text = "All messages up to now will be cleared for you. $resolvedName's copy won't be affected.",
          color = TraomTextSecondary,
          style = MaterialTheme.typography.bodySmall,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showClearChatDialog = false
            selectedMessageIds = emptySet()
            onClearChat()
          },
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          modifier = Modifier.testTag("dm_confirm_clear_chat_button"),
        ) {
          Text("Clear chat", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearChatDialog = false }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }

  // Delete Chat Confirmation Dialog
  if (showDeleteChatDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteChatDialog = false },
      containerColor = TraomSurface,
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      title = { Text("Delete chat with $resolvedName?", color = TraomTextPrimary) },
      text = {
        Text(
          text = "Messages will be cleared and this conversation removed from your Chats list. $resolvedName's copy won't be affected.",
          color = TraomTextSecondary,
          style = MaterialTheme.typography.bodySmall,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteChatDialog = false
            selectedMessageIds = emptySet()
            onDeleteChat()
          },
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          modifier = Modifier.testTag("dm_confirm_delete_chat_button"),
        ) {
          Text("Delete chat", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteChatDialog = false }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }
}

private data class QuadReceiptVisual(
  val icon: ImageVector,
  val desc: String,
  val tint: Color,
  val sizeDp: Dp,
)

@Composable
private fun DirectChatTypingIndicatorBubble(
  peerName: String,
  modifier: Modifier = Modifier,
) {
  val transition = rememberInfiniteTransition(label = "dm_typing_dots")
  val dotAlphas =
    listOf(0, 180, 360).map { delayMs ->
      transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 1f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 540, delayMillis = delayMs, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "dot_$delayMs",
      )
    }

  Row(
    modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.Start,
  ) {
    Surface(
      color = TraomLiquidGlassTop,
      shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
      border = BorderStroke(1.dp, TraomLiquidSpecularMuted),
      modifier = Modifier.testTag("dm_peer_typing_bubble"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        dotAlphas.forEach { alphaState ->
          Box(
            modifier =
              Modifier.size(7.dp)
                .graphicsLayer { alpha = alphaState.value }
                .clip(CircleShape)
                .background(TraomGold),
          )
        }
      }
    }
  }
}
