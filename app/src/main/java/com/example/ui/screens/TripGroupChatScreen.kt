package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PendingTripInvite
import com.example.util.autoCapitalizeFirstLetter
import com.example.data.model.TravelerBadge
import com.example.data.model.Trip
import com.example.data.model.TripMessage
import com.example.data.model.UserFollow
import com.example.data.model.filterInvitableFollowers
import com.example.data.model.isAdmin
import com.example.data.model.isCurrentlyActive
import com.example.data.model.parsePollVotesMap
import com.example.data.model.presenceLabel
import com.example.ui.components.TraomAvatarBadge
import com.example.ui.components.TraomWhatsAppChatSearchBar
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomEmptyState
import com.example.ui.components.TraomGroupAvatar
import com.example.ui.components.TraomTopBar
import com.example.ui.components.TravelerMiniProfileDialog
import com.example.ui.components.rememberHighlightedChatText
import com.example.ui.components.shareTripInvite
import com.example.ui.components.traomDialogModifier
import com.example.ui.components.traomResponsiveScreen
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.viewmodel.UiState
import com.example.util.computePagedMessageWindow
import com.example.util.isSeenByAllGroupMembers
import com.example.util.matchesChatSearchQuery
import com.example.util.resolveOtherSeenViewers
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TRIP_MESSAGE_PAGE_SIZE = 35
private val WHATSAPP_READ_BLUE = TraomGold

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TripGroupChatScreen(
  tripState: UiState<Trip?>,
  messages: List<TripMessage>,
  currentUserId: String,
  currentUserName: String,
  onBack: () -> Unit,
  onSendMessage: (Trip, String, String, String, String, String) -> Unit,
  modifier: Modifier = Modifier,
  travelers: List<TravelerBadge> = emptyList(),
  sentInvites: List<PendingTripInvite> = emptyList(),
  onMarkMessagesSeen: (List<TripMessage>, String) -> Unit = { _, _ -> },
  onEditMessage: (String, String) -> Unit = { _, _ -> },
  onDeleteMessage: (String) -> Unit = {},
  onDeleteMessagesBatch: (List<String>) -> Unit = {},
  onInviteMember: (Trip, String, String, String) -> Unit = { _, _, _, _ -> },
  onCancelInvite: (String) -> Unit = {},
  onRemoveMember: (Trip, String) -> Unit = { _, _ -> },
  onToggleMemberAdmin: (Trip, String, Boolean) -> Unit = { _, _, _ -> },
  onLeaveTrip: (Trip) -> Unit = {},
  onEnsureInviteCode: (Trip, (String) -> Unit) -> Unit = { _, _ -> },
  myFollowers: List<UserFollow> = emptyList(),
  followerUids: Set<String> = emptySet(),
  followingUids: Set<String> = emptySet(),
  blockedUids: Set<String> = emptySet(),
  onFollowUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onUnfollowUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onOpenTravelCircle: () -> Unit = {},
  onSendPoll: (trip: Trip, senderName: String, question: String, options: List<String>) -> Unit = { _, _, _, _ -> },
  onVotePoll: (messageId: String, optionIndex: Int) -> Unit = { _, _ -> },
  onOpenTravelerProfile: ((uid: String, fallbackName: String) -> Unit)? = null,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val trip = (tripState as? UiState.Success)?.data
  var replyingTo by remember { mutableStateOf<TripMessage?>(null) }
  var editingMessage by remember { mutableStateOf<TripMessage?>(null) }
  var messagePendingDelete by remember { mutableStateOf<TripMessage?>(null) }
  var messageSeenInspect by remember { mutableStateOf<TripMessage?>(null) }
  var showCrewModal by remember { mutableStateOf(false) }
  var showCreatePollDialog by remember { mutableStateOf(false) }
  var inspectingCrewTraveler by remember { mutableStateOf<TravelerBadge?>(null) }
  var selectionModeActive by remember { mutableStateOf(false) }
  var selectedMessageIds by remember { mutableStateOf<Set<String>>(emptySet()) }
  var showBatchDeleteConfirm by remember { mutableStateOf(false) }
  var searchModeActive by remember(trip?.id) { mutableStateOf(false) }
  var searchQuery by remember(trip?.id) { mutableStateOf("") }
  var activeSearchMatchIndex by remember(trip?.id) { mutableIntStateOf(-1) }
  var focusedJumpMessageId by remember(trip?.id) { mutableStateOf<String?>(null) }
  var presenceTickMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(focusedJumpMessageId) {
    if (focusedJumpMessageId != null) {
      delay(2_200L)
      focusedJumpMessageId = null
    }
  }

  LaunchedEffect(Unit) {
    while (true) {
      delay(15_000L)
      presenceTickMillis = System.currentTimeMillis()
    }
  }

  val listState = rememberLazyListState()
  val coroutineScope = rememberCoroutineScope()
  val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
  val travelerMap = remember(travelers) { travelers.associateBy { it.uid } }
  val isAdmin = trip != null && trip.isAdmin(currentUserId)
  val isCreator = trip != null && trip.createdBy == currentUserId
  val isTripCompleted = trip != null && trip.status.equals("completed", ignoreCase = true)
  val canSend = trip != null && !isTripCompleted && (!trip.adminOnlyChat || isAdmin)

  LaunchedEffect(isTripCompleted) {
    if (isTripCompleted) {
      replyingTo = null
      editingMessage = null
      showCreatePollDialog = false
    }
  }

  val activeStatusByUid =
    remember(travelers, currentUserId, presenceTickMillis) {
      travelers.associate { badge ->
        badge.uid to (badge.uid == currentUserId || badge.isCurrentlyActive(presenceTickMillis))
      }
    }

  fun canDeleteMessage(msg: TripMessage): Boolean =
    trip != null && (msg.senderId == currentUserId || isAdmin)

  val isSearchActive = searchModeActive && searchQuery.isNotBlank()

  BackHandler(enabled = selectionModeActive) {
    selectionModeActive = false
    selectedMessageIds = emptySet()
  }
  BackHandler(enabled = !selectionModeActive && searchModeActive) {
    searchModeActive = false
    searchQuery = ""
    activeSearchMatchIndex = -1
  }

  val memberPresenceList =
    remember(trip?.memberUids, travelerMap, activeStatusByUid, currentUserId) {
      val uids = trip?.memberUids.orEmpty()
      uids
        .map { uid ->
          val badge = travelerMap[uid]
          val isActive = uid == currentUserId || (activeStatusByUid[uid] ?: false)
          val displayName =
            when {
              uid == currentUserId -> badge?.name?.ifBlank { currentUserName } ?: currentUserName
              badge != null && badge.name.isNotBlank() -> badge.name
              else -> "Traveler ${uid.take(5)}"
            }
          Triple(uid, displayName, isActive)
        }
        .sortedWith(compareByDescending<Triple<String, String, Boolean>> { it.third }.thenBy { it.second.lowercase() })
    }
  val activeCount = remember(memberPresenceList) { memberPresenceList.count { it.third } }
  val offlineCount = remember(memberPresenceList) { memberPresenceList.count { !it.third } }

  // Lazy message windowing: render the latest page immediately and load older batches on scroll-up
  var visibleMessageLimit by remember(trip?.id) { mutableIntStateOf(TRIP_MESSAGE_PAGE_SIZE) }
  val pagedMessages =
    remember(messages, visibleMessageLimit) {
      computePagedMessageWindow(messages, visibleMessageLimit)
    }
  val visibleMessages = pagedMessages.visibleItems
  val searchMatchedMessages =
    remember(messages, searchQuery, searchModeActive) {
      if (!searchModeActive || searchQuery.isBlank()) {
        emptyList()
      } else {
        messages.filter { msg ->
          matchesChatSearchQuery(searchQuery, msg.content, msg.senderName, msg.replyToContent)
        }
      }
    }
  val activeSearchMatchId =
    searchMatchedMessages.getOrNull(activeSearchMatchIndex)?.id

  var initialScrollDone by remember(trip?.id) { mutableStateOf(false) }
  var pendingAnchorMessageId by remember(trip?.id) { mutableStateOf<String?>(null) }
  var pendingReplyJumpId by remember(trip?.id) { mutableStateOf<String?>(null) }
  var lastTailMessageId by remember(trip?.id) { mutableStateOf<String?>(null) }
  val latestMessageId = visibleMessages.lastOrNull()?.id

  fun scrollToMessageById(targetId: String) {
    val visibleIdx = visibleMessages.indexOfFirst { it.id == targetId }
    if (visibleIdx >= 0) {
      pendingReplyJumpId = targetId
    } else {
      val globalIdx = messages.indexOfFirst { it.id == targetId }
      if (globalIdx >= 0) {
        pendingReplyJumpId = targetId
        visibleMessageLimit = maxOf(visibleMessageLimit, messages.size - globalIdx + 5)
      }
    }
  }

  LaunchedEffect(searchModeActive, searchQuery, searchMatchedMessages.size) {
    if (!searchModeActive || searchQuery.isBlank() || searchMatchedMessages.isEmpty()) {
      activeSearchMatchIndex = -1
    } else {
      val clamped =
        if (activeSearchMatchIndex in searchMatchedMessages.indices) {
          activeSearchMatchIndex
        } else {
          searchMatchedMessages.lastIndex
        }
      activeSearchMatchIndex = clamped
      val target = searchMatchedMessages[clamped]
      focusedJumpMessageId = target.id
      scrollToMessageById(target.id)
    }
  }

  fun requestLoadOlderMessages() {
    if (pagedMessages.hasOlder && pendingAnchorMessageId == null) {
      pendingAnchorMessageId = visibleMessages.firstOrNull()?.id
      visibleMessageLimit += TRIP_MESSAGE_PAGE_SIZE
    }
  }

  val shouldAutoLoadOlder by
    remember(pagedMessages.hasOlder, isSearchActive) {
      derivedStateOf {
        initialScrollDone &&
          pagedMessages.hasOlder &&
          !selectionModeActive &&
          !isSearchActive &&
          listState.firstVisibleItemIndex == 0 &&
          listState.firstVisibleItemScrollOffset <= 12
      }
    }
  LaunchedEffect(shouldAutoLoadOlder) {
    if (shouldAutoLoadOlder) {
      requestLoadOlderMessages()
    }
  }

  LaunchedEffect(visibleMessages, trip?.id) {
    if (visibleMessages.isNotEmpty()) {
      onMarkMessagesSeen(visibleMessages, currentUserName)
    }
  }

  LaunchedEffect(messages, trip?.id) {
    val existingIds = messages.map { it.id }.toSet()
    val pruned = selectedMessageIds.intersect(existingIds)
    if (pruned != selectedMessageIds) {
      selectedMessageIds = pruned
    }
    if (selectionModeActive && pruned.isEmpty()) {
      selectionModeActive = false
    }
  }

  LaunchedEffect(visibleMessages.size, latestMessageId, pendingReplyJumpId) {
    if (visibleMessages.isNotEmpty() && !selectionModeActive) {
      val headerOffset = if (pagedMessages.hasOlder) 1 else 0
      val replyTargetId = pendingReplyJumpId
      if (replyTargetId != null) {
        val targetIdx = visibleMessages.indexOfFirst { it.id == replyTargetId }
        if (targetIdx >= 0) {
          pendingReplyJumpId = null
          listState.animateScrollToItem(targetIdx + headerOffset)
          return@LaunchedEffect
        }
      }
      if (isSearchActive) return@LaunchedEffect
      val anchorId = pendingAnchorMessageId
      if (anchorId != null) {
        val anchorIdx = visibleMessages.indexOfFirst { it.id == anchorId }
        if (anchorIdx >= 0) {
          listState.scrollToItem(anchorIdx + headerOffset)
        }
        pendingAnchorMessageId = null
        lastTailMessageId = latestMessageId
      } else if (!initialScrollDone) {
        listState.scrollToItem(visibleMessages.lastIndex + headerOffset)
        initialScrollDone = true
        lastTailMessageId = latestMessageId
      } else if (latestMessageId != lastTailMessageId) {
        lastTailMessageId = latestMessageId
        listState.animateScrollToItem(visibleMessages.lastIndex + headerOffset)
      }
    }
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      Surface(color = com.example.ui.theme.TraomLiquidNavFillTop, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
          if (selectionModeActive && selectedMessageIds.isNotEmpty()) {
            val selectedMessages = messages.filter { it.id in selectedMessageIds }
            val singleSelectedMsg = if (selectedMessages.size == 1) selectedMessages.first() else null
            val canReplySingle = singleSelectedMsg != null && canSend
            val canEditSingle =
              !isTripCompleted &&
                singleSelectedMsg != null &&
                singleSelectedMsg.senderId == currentUserId &&
                singleSelectedMsg.messageType == "text"
            val canDeleteSelection =
              selectedMessages.isNotEmpty() && selectedMessages.all { canDeleteMessage(it) }
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .background(TraomSurfaceElevated)
                  .padding(horizontal = 4.dp, vertical = 6.dp)
                  .testTag("chat_selection_toolbar"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = {
                  selectionModeActive = false
                  selectedMessageIds = emptySet()
                },
                modifier = Modifier.testTag("chat_selection_close"),
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Clear selection",
                  tint = TraomTextPrimary,
                )
              }
              Text(
                text = "${selectedMessages.size}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
                modifier = Modifier.weight(1f),
              )
              if (canReplySingle && singleSelectedMsg != null) {
                IconButton(
                  onClick = {
                    editingMessage = null
                    replyingTo = singleSelectedMsg
                    selectionModeActive = false
                    selectedMessageIds = emptySet()
                  },
                  modifier = Modifier.testTag("chat_selection_reply"),
                ) {
                  Icon(
                    Icons.AutoMirrored.Filled.Reply,
                    contentDescription = "Reply to selected message",
                    tint = TraomTextPrimary,
                  )
                }
              }
              if (canEditSingle && singleSelectedMsg != null) {
                IconButton(
                  onClick = {
                    replyingTo = null
                    editingMessage = singleSelectedMsg
                    selectionModeActive = false
                    selectedMessageIds = emptySet()
                  },
                  modifier = Modifier.testTag("chat_selection_edit"),
                ) {
                  Icon(
                    Icons.Filled.Edit,
                    contentDescription = "Edit selected message",
                    tint = TraomGold,
                  )
                }
              }
              if (singleSelectedMsg != null) {
                IconButton(
                  onClick = {
                    messageSeenInspect = singleSelectedMsg
                    selectionModeActive = false
                    selectedMessageIds = emptySet()
                  },
                  modifier = Modifier.testTag("chat_selection_info"),
                ) {
                  Icon(
                    Icons.Filled.Info,
                    contentDescription = "Message info and seen by",
                    tint = TraomTextPrimary,
                  )
                }
              }
              if (selectedMessages.isNotEmpty()) {
                IconButton(
                  onClick = {
                    val copiedText =
                      if (selectedMessages.size == 1) {
                        selectedMessages.first().content
                      } else {
                        selectedMessages.joinToString("\n") { "${it.senderName}: ${it.content}" }
                      }
                    clipboardManager.setText(AnnotatedString(copiedText))
                    Toast.makeText(
                      context,
                      if (selectedMessages.size == 1) "Message copied" else "${selectedMessages.size} messages copied",
                      Toast.LENGTH_SHORT,
                    ).show()
                    selectionModeActive = false
                    selectedMessageIds = emptySet()
                  },
                  modifier = Modifier.testTag("chat_selection_copy"),
                ) {
                  Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = "Copy selected message",
                    tint = TraomTextPrimary,
                  )
                }
              }
              if (canDeleteSelection) {
                IconButton(
                  onClick = {
                    if (singleSelectedMsg != null) {
                      messagePendingDelete = singleSelectedMsg
                      selectionModeActive = false
                      selectedMessageIds = emptySet()
                    } else {
                      showBatchDeleteConfirm = true
                    }
                  },
                  modifier = Modifier.testTag("chat_batch_delete_button"),
                ) {
                  Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "Delete selected messages",
                    tint = TraomError,
                  )
                }
              }
            }
          } else if (searchModeActive) {
            TraomWhatsAppChatSearchBar(
              query = searchQuery,
              onQueryChange = { next ->
                searchQuery = next
                activeSearchMatchIndex = -1
              },
              onCloseSearch = {
                searchModeActive = false
                searchQuery = ""
                activeSearchMatchIndex = -1
              },
              placeholder = "Search...",
              activeMatchPosition =
                if (searchMatchedMessages.isNotEmpty() && activeSearchMatchIndex >= 0) {
                  activeSearchMatchIndex + 1
                } else {
                  0
                },
              totalMatches = searchMatchedMessages.size,
              onPreviousMatch = {
                if (searchMatchedMessages.isNotEmpty()) {
                  val nextIdx =
                    if (activeSearchMatchIndex <= 0) searchMatchedMessages.lastIndex
                    else activeSearchMatchIndex - 1
                  activeSearchMatchIndex = nextIdx
                  val target = searchMatchedMessages[nextIdx]
                  focusedJumpMessageId = target.id
                  scrollToMessageById(target.id)
                }
              },
              onNextMatch = {
                if (searchMatchedMessages.isNotEmpty()) {
                  val nextIdx =
                    if (activeSearchMatchIndex >= searchMatchedMessages.lastIndex) 0
                    else activeSearchMatchIndex + 1
                  activeSearchMatchIndex = nextIdx
                  val target = searchMatchedMessages[nextIdx]
                  focusedJumpMessageId = target.id
                  scrollToMessageById(target.id)
                }
              },
              inputTestTag = "chat_search_input",
              clearTestTag = "chat_search_clear",
              closeTestTag = "chat_search_close",
              prevTestTag = "chat_search_prev",
              nextTestTag = "chat_search_next",
            )
          } else {
            TraomTopBar(
              title = trip?.name ?: "Trip Group Chat",
              subtitle =
                trip?.let {
                  if (isTripCompleted) "Completed • Read-only • ${it.destination}"
                  else "$activeCount Active • $offlineCount Offline • ${it.destination}"
                },
              onBack = onBack,
              onHeaderClick = if (trip != null) ({ showCrewModal = true }) else null,
              headerTestTag = "chat_manage_crew_button",
              leading = {
                if (trip != null) {
                  TraomGroupAvatar(
                    name = trip.name,
                    photoBase64 = trip.photoBase64,
                    size = 38.dp,
                  )
                }
              },
              trailing = {
                IconButton(
                  onClick = { searchModeActive = true },
                  modifier = Modifier.testTag("chat_search_open_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search group messages",
                    tint = TraomGold,
                  )
                }
              },
            )
          }
          HorizontalDivider(color = TraomBorder)
          if (trip != null && memberPresenceList.isNotEmpty()) {
            Surface(
              onClick = { showCrewModal = true },
              color = TraomSurfaceElevated.copy(alpha = 0.65f),
              modifier = Modifier.fillMaxWidth().testTag("chat_presence_strip"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(8.dp).clip(CircleShape).background(TraomGold)
                  )
                  Text(
                    text = "$activeCount Active",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                  )
                  Text("•", style = MaterialTheme.typography.labelSmall, color = TraomTextSecondary)
                  Box(
                    modifier =
                      Modifier.size(8.dp).clip(CircleShape).background(TraomTextSecondary)
                  )
                  Text(
                    text = "$offlineCount Offline",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomTextSecondary,
                  )
                }
                LazyRow(
                  modifier = Modifier.weight(1f),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  items(
                    memberPresenceList,
                    key = { it.first },
                    contentType = { "member_presence_chip" },
                  ) { (uid, memberName, isActive) ->
                    Surface(
                      color = TraomSurface,
                      shape = RoundedCornerShape(999.dp),
                      border =
                        BorderStroke(
                          0.8.dp,
                          if (isActive) TraomGold.copy(alpha = 0.65f)
                          else TraomBorder,
                        ),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Box(
                          modifier =
                            Modifier.size(7.dp)
                              .clip(CircleShape)
                              .background(if (isActive) TraomGold else TraomTextSecondary)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                          text = if (uid == currentUserId) "You" else memberName.substringBefore(" "),
                          style = MaterialTheme.typography.labelSmall,
                          color = if (isActive) TraomTextPrimary else TraomTextSecondary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }
                }
              }
            }
            HorizontalDivider(color = TraomBorder)
          }
          if (isSearchActive && searchMatchedMessages.isEmpty()) {
            Surface(
              color = TraomError.copy(alpha = 0.14f),
              modifier = Modifier.fillMaxWidth().testTag("chat_search_not_found_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.SearchOff,
                  contentDescription = null,
                  tint = TraomError,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "No messages found for \"${searchQuery.trim()}\"",
                  style = MaterialTheme.typography.labelMedium,
                  color = TraomError,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            HorizontalDivider(color = TraomBorder)
          }
        }
      }

      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (visibleMessages.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            TraomEmptyState(
              icon = Icons.Filled.ChatBubbleOutline,
              title = "Start the Crew Chat",
              message = "Coordinate meetup times, packing checklists, and route updates in one place.",
            )
          }
        } else {
          LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            if (pagedMessages.hasOlder) {
              item(key = "trip_chat_load_older", contentType = "load_older") {
                Box(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Surface(
                    onClick = { requestLoadOlderMessages() },
                    color = TraomSurfaceElevated,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("trip_chat_load_older_button"),
                  ) {
                    Text(
                      text = "Load older messages (${pagedMessages.hiddenOlderCount} earlier)",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = TraomGold,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                  }
                }
              }
            }
            items(
              visibleMessages,
              key = { it.id },
              contentType = { "trip_message" },
            ) { msg ->
              val isMine = msg.senderId == currentUserId
              val senderBadge = travelerMap[msg.senderId]
              val senderActive = isMine || (activeStatusByUid[msg.senderId] ?: false)
              val isSelected = msg.id in selectedMessageIds
              val isHighlightedTarget =
                replyingTo?.id == msg.id ||
                  editingMessage?.id == msg.id ||
                  focusedJumpMessageId == msg.id ||
                  (isSearchActive && activeSearchMatchId == msg.id)
              TripChatMessageItem(
                msg = msg,
                isMine = isMine,
                currentUserId = currentUserId,
                groupMemberUids = trip?.memberUids.orEmpty(),
                senderPhoto = senderBadge?.photoBase64,
                senderActive = senderActive,
                selectionModeActive = selectionModeActive,
                isSelected = isSelected,
                isHighlightedTarget = isHighlightedTarget,
                searchQuery = if (searchModeActive) searchQuery else "",
                travelerMap = travelerMap,
                timeFormatter = timeFormatter,
                isPollVotingEnabled = !isTripCompleted,
                onVotePollOption = { optionIdx ->
                  if (!isTripCompleted) {
                    onVotePoll(msg.id, optionIdx)
                  }
                },
                onToggleSelect = {
                  val updated =
                    if (isSelected) selectedMessageIds - msg.id
                    else selectedMessageIds + msg.id
                  selectedMessageIds = updated
                  if (updated.isEmpty()) {
                    selectionModeActive = false
                  }
                },
                onEnterSelection = {
                  selectionModeActive = true
                  selectedMessageIds = setOf(msg.id)
                },
                onJumpFromSearch = {
                  focusedJumpMessageId = msg.id
                  scrollToMessageById(msg.id)
                },
                onJumpToReply = { targetId ->
                  val visibleIdx = visibleMessages.indexOfFirst { it.id == targetId }
                  if (visibleIdx >= 0) {
                    val headerOffset = if (pagedMessages.hasOlder) 1 else 0
                    coroutineScope.launch { listState.animateScrollToItem(visibleIdx + headerOffset) }
                  } else {
                    val globalIdx = messages.indexOfFirst { it.id == targetId }
                    if (globalIdx >= 0) {
                      pendingReplyJumpId = targetId
                      visibleMessageLimit = maxOf(visibleMessageLimit, messages.size - globalIdx + 5)
                    }
                  }
                },
                onOpenSenderProfile = {
                  if (msg.senderId.isNotBlank()) {
                    if (onOpenTravelerProfile != null) {
                      onOpenTravelerProfile(msg.senderId, msg.senderName)
                    } else {
                      inspectingCrewTraveler =
                        senderBadge
                          ?: TravelerBadge(
                            id = msg.senderId,
                            uid = msg.senderId,
                            name = msg.senderName.ifBlank { "Traveler" },
                            avatarInitials = msg.senderInitials.ifBlank { "TR" },
                          )
                    }
                  }
                },
              )
            }
          }
        }
      }

      // Isolated Composer so typing keystrokes never recompose the LazyColumn message list
      TripChatComposerBar(
        trip = trip,
        canSend = canSend,
        isTripCompleted = isTripCompleted,
        editingMessage = editingMessage,
        replyingTo = replyingTo,
        currentUserName = currentUserName,
        onClearReplyOrEdit = {
          editingMessage = null
          replyingTo = null
        },
        onOpenCreatePoll = {
          if (!isTripCompleted) {
            showCreatePollDialog = true
          }
        },
        onEditMessage = { messageId, newText ->
          if (!isTripCompleted) {
            onEditMessage(messageId, newText)
          }
          editingMessage = null
        },
        onSendMessage = { targetTrip, senderName, text, replyToId, replyToSenderName, replyToContent ->
          if (!isTripCompleted) {
            onSendMessage(targetTrip, senderName, text, replyToId, replyToSenderName, replyToContent)
          }
          replyingTo = null
        },
      )
    }
  }

  if (showCreatePollDialog && trip != null && !isTripCompleted) {
    CreateTripPollDialog(
      onDismiss = { showCreatePollDialog = false },
      onCreatePoll = { question, options ->
        onSendPoll(trip, currentUserName, question, options)
        showCreatePollDialog = false
      },
    )
  }

  messagePendingDelete?.let { pending ->
    AlertDialog(
      onDismissRequest = { messagePendingDelete = null },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      containerColor = TraomSurface,
      title = { Text("Delete Message?", color = TraomTextPrimary) },
      text = {
        Text(
          text = "\"${pending.content.take(80)}\" will be removed for everyone in the chat.",
          color = TraomTextSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteMessage(pending.id)
            messagePendingDelete = null
          }
        ) {
          Text("Delete", color = TraomError, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { messagePendingDelete = null }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }

  if (showBatchDeleteConfirm && selectedMessageIds.isNotEmpty()) {
    val count = selectedMessageIds.size
    AlertDialog(
      onDismissRequest = { showBatchDeleteConfirm = false },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      containerColor = TraomSurface,
      title = { Text("Delete $count Message${if (count == 1) "" else "s"}?", color = TraomTextPrimary) },
      text = {
        Text(
          text = "All $count selected messages will be permanently deleted at once for everyone in the chat.",
          color = TraomTextSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteMessagesBatch(selectedMessageIds.toList())
            selectedMessageIds = emptySet()
            selectionModeActive = false
            showBatchDeleteConfirm = false
          },
          modifier = Modifier.testTag("chat_confirm_batch_delete"),
        ) {
          Text("Delete All ($count)", color = TraomError, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showBatchDeleteConfirm = false }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }

  messageSeenInspect?.let { inspected ->
    val viewers =
      resolveOtherSeenViewers(
        seenByEntries = inspected.seenByEntries,
        seenByUids = inspected.seenByUids,
        authorUid = inspected.senderId,
        nameLookup = { uid ->
          if (uid == currentUserId) {
            travelerMap[uid]?.name?.ifBlank { currentUserName } ?: currentUserName
          } else {
            travelerMap[uid]?.name
          }
        },
        fallbackLabel = "Member",
      )
    val seenUidSet = viewers.map { it.uid }.toSet()
    val remainingMembers =
      trip?.memberUids.orEmpty()
        .filter { uid -> uid.isNotBlank() && uid != inspected.senderId && uid !in seenUidSet }
        .map { uid ->
          val badge = travelerMap[uid]
          val name =
            when {
              uid == currentUserId -> badge?.name?.ifBlank { currentUserName } ?: currentUserName
              badge != null && badge.name.isNotBlank() -> badge.name
              else -> "Member"
            }
          uid to name
        }
    AlertDialog(
      onDismissRequest = { messageSeenInspect = null },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier().testTag("chat_message_info_dialog"),
      containerColor = TraomSurface,
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(20.dp),
          )
          Text("Message Info", color = TraomTextPrimary, fontWeight = FontWeight.Bold)
        }
      },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            color = if (inspected.senderId == currentUserId) TraomGoldSoft else TraomSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (inspected.senderId == currentUserId) TraomGold.copy(alpha = 0.65f) else TraomBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
              if (inspected.senderId != currentUserId) {
                Text(
                  text = inspected.senderName.ifBlank { "Member" },
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = TraomGold,
                )
                Spacer(modifier = Modifier.height(2.dp))
              }
              Text(
                text = inspected.content,
                style = MaterialTheme.typography.bodyMedium,
                color = TraomTextPrimary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (inspected.edited) {
                  Text(
                    text = "Edited",
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomTextSecondary,
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                }
                inspected.createdAt?.toDate()?.let { date ->
                  Text(
                    text = timeFormatter.format(date),
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomTextSecondary,
                  )
                }
                if (inspected.senderId == currentUserId) {
                  val seenByEveryone =
                    isSeenByAllGroupMembers(
                      groupMemberUids = trip?.memberUids.orEmpty(),
                      seenByUids = inspected.seenByUids,
                      seenByEntries = inspected.seenByEntries,
                      authorUid = inspected.senderId,
                    )
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    imageVector = Icons.Filled.DoneAll,
                    contentDescription = if (seenByEveryone) "Read by everyone" else "Delivered",
                    tint = if (seenByEveryone) WHATSAPP_READ_BLUE else TraomTextSecondary,
                    modifier = Modifier.size(15.dp),
                  )
                }
              }
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.DoneAll,
              contentDescription = null,
              tint = WHATSAPP_READ_BLUE,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Read by (${viewers.size})",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
            )
          }

          if (viewers.isEmpty()) {
            Text(
              text = "Not seen by anyone yet.",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
          } else {
            viewers.forEach { viewer ->
              val badge = travelerMap[viewer.uid]
              val isActive = viewer.uid == currentUserId || (activeStatusByUid[viewer.uid] ?: false)
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TraomAvatarBadge(
                  initials = badge?.avatarInitials ?: viewer.name.take(2),
                  size = 34.dp,
                  highlighted = viewer.uid == currentUserId,
                  photoBase64 = badge?.photoBase64,
                  isOnline = isActive,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (viewer.uid == currentUserId) "${viewer.name} (You)" else viewer.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = if (isActive) "Seen • Active now" else "Seen",
                    style = MaterialTheme.typography.labelSmall,
                    color = WHATSAPP_READ_BLUE,
                  )
                }
                Icon(
                  imageVector = Icons.Filled.DoneAll,
                  contentDescription = "Seen",
                  tint = WHATSAPP_READ_BLUE,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }

          if (remainingMembers.isNotEmpty()) {
            HorizontalDivider(color = TraomBorder)
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.DoneAll,
                contentDescription = null,
                tint = TraomTextSecondary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Delivered to (${remainingMembers.size})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TraomTextSecondary,
              )
            }
            remainingMembers.forEach { (uid, name) ->
              val badge = travelerMap[uid]
              val isActive = uid == currentUserId || (activeStatusByUid[uid] ?: false)
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TraomAvatarBadge(
                  initials = badge?.avatarInitials ?: name.take(2),
                  size = 34.dp,
                  photoBase64 = badge?.photoBase64,
                  isOnline = isActive,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (uid == currentUserId) "$name (You)" else name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "Not seen yet",
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomTextSecondary,
                  )
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { messageSeenInspect = null }) {
          Text("Close", color = TraomGold, fontWeight = FontWeight.Bold)
        }
      },
    )
  }

  if (showCrewModal && trip != null) {
    val pendingUids = sentInvites.map { it.recipientUid }.toSet()
    val availableToAdd =
      remember(currentUserId, myFollowers, travelers, trip.memberUids, blockedUids) {
        filterInvitableFollowers(
          currentUserId = currentUserId,
          myFollowers = myFollowers,
          travelers = travelers,
          excludeMemberUids = trip.memberUids.toSet(),
          blockedUids = blockedUids,
        )
      }
    AlertDialog(
      onDismissRequest = { showCrewModal = false },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      containerColor = TraomSurface,
      title = { Text("Manage Group Crew", color = TraomTextPrimary) },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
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
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (trip.inviteCode.isNotBlank()) "Share Invite Link (${trip.inviteCode})"
                else "Share Trip Invite Link",
              fontWeight = FontWeight.Bold,
            )
          }

          Text(
            text = "Share a one-tap invite link or code — friends preview the trip before joining.",
            style = MaterialTheme.typography.labelSmall,
            color = TraomTextSecondary,
          )

          Text(
            text = "Crew Status ($activeCount Active • $offlineCount Offline)",
            style = MaterialTheme.typography.labelLarge,
            color = TraomGold,
          )
          memberPresenceList.forEach { (memberUid, displayName, isActive) ->
            val badge = travelerMap[memberUid]
            val name = if (memberUid == currentUserId) "$displayName (You)" else displayName
            val statusDetail =
              if (memberUid == currentUserId) "Active now"
              else badge.presenceLabel(presenceTickMillis)
            val isTripCreator = memberUid == trip.createdBy
            val memberIsAdmin = trip.isAdmin(memberUid)
            val roleLabel =
              when {
                isTripCreator -> "Creator • Admin • "
                memberIsAdmin -> "Group Admin • "
                else -> "Member • "
              }
            val memberIsFollowing = memberUid in followingUids
            val memberFollowsMe = memberUid in followerUids
            val resolvedBadge =
              badge ?: TravelerBadge(
                id = memberUid,
                uid = memberUid,
                name = displayName,
                avatarInitials = displayName.take(2).uppercase(),
                status = "Crew Member",
                isOnline = isActive,
              )
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier =
                  Modifier.weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                      if (onOpenTravelerProfile != null) {
                        onOpenTravelerProfile(resolvedBadge.uid, resolvedBadge.name)
                      } else {
                        inspectingCrewTraveler = resolvedBadge
                      }
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TraomAvatarBadge(
                  initials = badge?.avatarInitials ?: name.take(2),
                  size = 36.dp,
                  highlighted = memberIsAdmin,
                  photoBase64 = badge?.photoBase64,
                  isOnline = isActive,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(name, style = MaterialTheme.typography.bodyMedium, color = TraomTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(
                    text = roleLabel + statusDetail,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) TraomGold else TraomTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              if (isAdmin && !isTripCreator) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                  onClick = { onToggleMemberAdmin(trip, memberUid, !memberIsAdmin) },
                  modifier = Modifier.size(34.dp).testTag("chat_toggle_admin_$memberUid"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription =
                      if (memberIsAdmin) "Remove Admin from $name" else "Make $name Admin",
                    tint = if (memberIsAdmin) TraomGold else TraomTextSecondary,
                    modifier = Modifier.size(18.dp),
                  )
                }
                if (memberUid != currentUserId) {
                  IconButton(
                    onClick = { onRemoveMember(trip, memberUid) },
                    modifier = Modifier.size(34.dp).testTag("chat_remove_member_$memberUid"),
                  ) {
                    Icon(
                      Icons.Filled.DeleteOutline,
                      contentDescription = "Remove $name",
                      tint = TraomError,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }

          if (sentInvites.isNotEmpty()) {
            HorizontalDivider(color = TraomBorder)
            Text("Pending Invites (${sentInvites.size})", style = MaterialTheme.typography.labelLarge, color = TraomGold)
            sentInvites.forEach { invite ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(invite.recipientName.ifBlank { "Traveler" }, style = MaterialTheme.typography.bodyMedium, color = TraomTextPrimary)
                  Text("Awaiting Accept / Decline", style = MaterialTheme.typography.labelSmall, color = TraomTextSecondary)
                }
                if (isAdmin || invite.senderUid == currentUserId) {
                  IconButton(
                    onClick = {
                      onInviteMember(
                        trip,
                        invite.recipientUid,
                        currentUserName,
                        invite.recipientName.ifBlank { "Traveler" },
                      )
                    },
                    modifier = Modifier.testTag("chat_resend_invite_${invite.recipientUid}"),
                  ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Resend invite", tint = TraomGold, modifier = Modifier.size(18.dp))
                  }
                  IconButton(onClick = { onCancelInvite(invite.id) }) {
                    Icon(Icons.Filled.Close, contentDescription = "Cancel invite", tint = TraomTextSecondary, modifier = Modifier.size(18.dp))
                  }
                }
              }
            }
          }

          if (isAdmin) {
            HorizontalDivider(color = TraomBorder)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Invite Followers (${availableToAdd.size})", style = MaterialTheme.typography.labelLarge, color = TraomGold)
              TextButton(
                onClick = {
                  showCrewModal = false
                  onOpenTravelCircle()
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.testTag("chat_crew_find_friends"),
              ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = TraomGold, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Find Friends", style = MaterialTheme.typography.labelMedium, color = TraomGold)
              }
            }
            if (availableToAdd.isEmpty()) {
              Surface(
                color = TraomSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.8.dp, TraomBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "Only your TRAOM followers can be invited directly here. Ask friends to follow you or share the invite link above.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomTextSecondary,
                  modifier = Modifier.padding(12.dp),
                )
              }
            } else {
              availableToAdd.forEach { candidate ->
                val candidateUid = candidate.uid.ifBlank { candidate.id }.trim()
                val alreadyPending = candidateUid in pendingUids
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    modifier =
                      Modifier.weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                          if (onOpenTravelerProfile != null) {
                            onOpenTravelerProfile(candidate.uid, candidate.name)
                          } else {
                            inspectingCrewTraveler = candidate
                          }
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    TraomAvatarBadge(
                      initials = candidate.avatarInitials,
                      size = 34.dp,
                      photoBase64 = candidate.photoBase64,
                      isOnline = null,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(candidate.name, color = TraomTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      Text(
                        text = if (alreadyPending) "Pending • Tap to resend" else "Follows you",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (alreadyPending) TraomGold else TraomTextSecondary,
                      )
                    }
                  }
                  IconButton(
                    onClick = { onInviteMember(trip, candidateUid, currentUserName, candidate.name) },
                    modifier = Modifier.testTag("chat_add_member_$candidateUid"),
                  ) {
                    Icon(
                      imageVector = if (alreadyPending) Icons.Filled.Refresh else Icons.Filled.PersonAdd,
                      contentDescription = "Invite ${candidate.name}",
                      tint = TraomGold,
                    )
                  }
                }
              }
            }
          }

          if (!isCreator || trip.memberUids.size > 1) {
            HorizontalDivider(color = TraomBorder)
            OutlinedButton(
              onClick = {
                showCrewModal = false
                onLeaveTrip(trip)
              },
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, TraomError),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
            ) {
              Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (isCreator) "Leave Group (Transfer Admin)" else "Leave Group")
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showCrewModal = false }) {
          Text("Done", color = TraomGold)
        }
      },
    )
  }

  inspectingCrewTraveler?.let { target ->
    val targetUid = target.uid.ifBlank { target.id }.trim()
    val targetFollowing = targetUid in followingUids
    val targetFollowsMe = targetUid in followerUids
    TravelerMiniProfileDialog(
      traveler = target,
      isSelf = targetUid == currentUserId,
      isFollowing = targetFollowing,
      followsMe = targetFollowsMe,
      onToggleFollow = {
        if (targetFollowing) {
          onUnfollowUser(targetUid, target.name)
        } else {
          onFollowUser(targetUid, target.name)
        }
      },
      onDismiss = { inspectingCrewTraveler = null },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TripChatMessageItem(
  msg: TripMessage,
  isMine: Boolean,
  currentUserId: String,
  groupMemberUids: List<String>,
  senderPhoto: String?,
  senderActive: Boolean,
  selectionModeActive: Boolean,
  isSelected: Boolean,
  isHighlightedTarget: Boolean,
  searchQuery: String,
  travelerMap: Map<String, TravelerBadge>,
  timeFormatter: SimpleDateFormat,
  isPollVotingEnabled: Boolean = true,
  onVotePollOption: (Int) -> Unit,
  onToggleSelect: () -> Unit,
  onEnterSelection: () -> Unit,
  onJumpFromSearch: () -> Unit,
  onJumpToReply: (String) -> Unit,
  onOpenSenderProfile: () -> Unit = {},
) {
  val isSearchActive = searchQuery.isNotBlank()
  val highlightedSender = rememberHighlightedChatText(msg.senderName, searchQuery)
  val highlightedContent = rememberHighlightedChatText(msg.content, searchQuery)
  val seenByEveryone =
    remember(groupMemberUids, msg.seenByUids, msg.seenByEntries, msg.senderId) {
      isSeenByAllGroupMembers(
        groupMemberUids = groupMemberUids,
        seenByUids = msg.seenByUids,
        seenByEntries = msg.seenByEntries,
        authorUid = msg.senderId,
      )
    }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .background(if (isSelected) TraomGold.copy(alpha = 0.16f) else Color.Transparent)
        .combinedClickable(
          onClick = {
            when {
              selectionModeActive -> onToggleSelect()
              isSearchActive -> onJumpFromSearch()
            }
          },
          onLongClick = {
            if (selectionModeActive) {
              onToggleSelect()
            } else {
              onEnterSelection()
            }
          },
        )
        .padding(horizontal = 14.dp, vertical = 4.dp)
        .testTag("trip_msg_row_${msg.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
      verticalAlignment = Alignment.Bottom,
    ) {
      if (!isMine) {
        Box(
          modifier =
            Modifier.clip(CircleShape)
              .clickable(enabled = !selectionModeActive && msg.senderId.isNotBlank()) {
                onOpenSenderProfile()
              }
              .testTag("trip_msg_sender_avatar_${msg.id}"),
        ) {
          TraomAvatarBadge(
            initials = msg.senderInitials,
            size = 32.dp,
            highlighted = false,
            photoBase64 = senderPhoto,
            isOnline = senderActive,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
      }
      Surface(
        color =
          when {
            isSelected -> TraomGold.copy(alpha = 0.24f)
            isMine -> TraomGoldSoft
            else -> TraomSurfaceElevated
          },
        shape =
          RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = if (isMine) 18.dp else 4.dp,
            bottomEnd = if (isMine) 4.dp else 18.dp,
          ),
        border =
          BorderStroke(
            width = if (isSelected || isHighlightedTarget) 1.6.dp else 1.dp,
            color =
              when {
                isSelected || isHighlightedTarget -> TraomGold
                isMine -> TraomGold.copy(alpha = 0.65f)
                else -> TraomBorder
              },
          ),
        modifier =
          Modifier.widthIn(min = 96.dp, max = 300.dp)
            .combinedClickable(
              onClick = {
                when {
                  selectionModeActive -> onToggleSelect()
                  isSearchActive -> onJumpFromSearch()
                }
              },
              onLongClick = {
                if (selectionModeActive) {
                  onToggleSelect()
                } else {
                  onEnterSelection()
                }
              },
            )
            .testTag("trip_msg_bubble_${msg.id}"),
      ) {
        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)) {
          if (!isMine) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier =
                Modifier.clip(RoundedCornerShape(6.dp))
                  .clickable(enabled = !selectionModeActive && msg.senderId.isNotBlank()) {
                    onOpenSenderProfile()
                  },
            ) {
              Text(
                text = highlightedSender,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TraomGold,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier =
                  Modifier.size(6.dp)
                    .clip(CircleShape)
                    .background(if (senderActive) TraomGold else TraomTextSecondary)
              )
            }
            Spacer(modifier = Modifier.height(3.dp))
          }

          if (msg.replyToId.isNotBlank() && msg.replyToContent.isNotBlank()) {
            Surface(
              onClick = {
                if (selectionModeActive) onToggleSelect() else onJumpToReply(msg.replyToId)
              },
              color = TraomSurface.copy(alpha = 0.85f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            ) {
              Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Box(
                  modifier =
                    Modifier.width(3.dp)
                      .height(30.dp)
                      .clip(RoundedCornerShape(2.dp))
                      .background(TraomGold)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = msg.replyToSenderName.ifBlank { "Traveler" },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = msg.replyToContent,
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          if (msg.messageType == "poll" && msg.pollOptions.size >= 2) {
            val votesMap = remember(msg.pollVotes, msg.pollOptions.size) {
              parsePollVotesMap(msg.pollVotes, msg.pollOptions.size)
            }
            val totalVotes = votesMap.size
            val myVote = votesMap[currentUserId]
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(Icons.Filled.Poll, contentDescription = null, tint = TraomGold, modifier = Modifier.size(15.dp))
              Text(
                text = "CREW POLL",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = highlightedContent,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              msg.pollOptions.forEachIndexed { idx, optionLabel ->
                val count = votesMap.values.count { it == idx }
                val pct = if (totalVotes == 0) 0 else ((count * 100f) / totalVotes).toInt()
                val isMyChoice = myVote == idx
                Surface(
                  onClick = {
                    if (selectionModeActive) onToggleSelect() else if (isPollVotingEnabled) onVotePollOption(idx)
                  },
                  enabled = selectionModeActive || isPollVotingEnabled,
                  color = if (isMyChoice) TraomGold.copy(alpha = 0.22f) else TraomSurface.copy(alpha = 0.78f),
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, if (isMyChoice) TraomGold else TraomBorder),
                  modifier = Modifier.fillMaxWidth().testTag("poll_option_${msg.id}_$idx"),
                ) {
                  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        if (isMyChoice) {
                          Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Your vote",
                            tint = TraomGold,
                            modifier = Modifier.size(14.dp),
                          )
                        }
                        Text(
                          text = optionLabel,
                          style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isMyChoice) FontWeight.Bold else FontWeight.Medium,
                          ),
                          color = TraomTextPrimary,
                        )
                      }
                      Text(
                        text = if (totalVotes == 0) "0" else "$count ($pct%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isMyChoice) TraomGold else TraomTextSecondary,
                      )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                      modifier =
                        Modifier.fillMaxWidth()
                          .height(5.dp)
                          .clip(RoundedCornerShape(999.dp))
                          .background(TraomBorder.copy(alpha = 0.5f)),
                    ) {
                      if (totalVotes > 0 && count > 0) {
                        Box(
                          modifier =
                            Modifier.fillMaxWidth((count.toFloat() / totalVotes.toFloat()).coerceIn(0.05f, 1f))
                              .height(5.dp)
                              .clip(RoundedCornerShape(999.dp))
                              .background(if (isMyChoice) TraomGold else TraomGold.copy(alpha = 0.55f)),
                        )
                      }
                    }
                  }
                }
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text =
                if (totalVotes == 0) "Tap an option to vote"
                else "$totalVotes ${if (totalVotes == 1) "vote" else "votes"} • Tap to switch",
              style = MaterialTheme.typography.labelSmall,
              color = TraomTextSecondary,
            )
          } else {
            Text(
              text = highlightedContent,
              style = MaterialTheme.typography.bodyMedium,
              color = TraomTextPrimary,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            modifier = Modifier.align(Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            if (msg.edited) {
              Text(
                text = "Edited",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
            msg.createdAt?.toDate()?.let { date ->
              Text(
                text = timeFormatter.format(date),
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
            if (isMine) {
              Icon(
                imageVector = Icons.Filled.DoneAll,
                contentDescription = if (seenByEveryone) "Read by everyone" else "Delivered",
                tint = if (seenByEveryone) WHATSAPP_READ_BLUE else TraomTextSecondary,
                modifier = Modifier.size(15.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TripChatComposerBar(
  trip: Trip?,
  canSend: Boolean,
  isTripCompleted: Boolean = false,
  editingMessage: TripMessage?,
  replyingTo: TripMessage?,
  currentUserName: String,
  onClearReplyOrEdit: () -> Unit,
  onOpenCreatePoll: () -> Unit,
  onEditMessage: (String, String) -> Unit,
  onSendMessage: (Trip, String, String, String, String, String) -> Unit,
) {
  var messageText by remember(trip?.id) { mutableStateOf("") }

  LaunchedEffect(editingMessage?.id, editingMessage?.content) {
    if (editingMessage != null) {
      messageText = editingMessage.content
    }
  }

  Surface(
    color = TraomSurface,
    border = BorderStroke(1.dp, TraomBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    if (trip != null && (isTripCompleted || (!canSend && editingMessage == null))) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(16.dp)
            .testTag(if (isTripCompleted) "trip_chat_completed_banner" else "trip_chat_admin_only_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(Icons.Filled.Lock, contentDescription = null, tint = TraomGold, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text =
            if (isTripCompleted) "This trip is completed — chat is closed."
            else "Only group admins can send messages in this group.",
          style = MaterialTheme.typography.bodyMedium,
          color = TraomTextSecondary,
        )
      }
    } else {
      Column(modifier = Modifier.fillMaxWidth()) {
        if (editingMessage != null || replyingTo != null) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(TraomSurfaceElevated)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag(if (editingMessage != null) "trip_chat_editing_banner" else "trip_chat_replying_banner"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (editingMessage != null) Icons.Filled.Edit else Icons.AutoMirrored.Filled.Reply,
              contentDescription = null,
              tint = TraomGold,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (editingMessage != null) "Editing your message"
                  else "Replying to ${replyingTo?.senderName.orEmpty().ifBlank { "Traveler" }}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
              Text(
                text = editingMessage?.content ?: replyingTo?.content.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = {
                if (editingMessage != null) {
                  messageText = ""
                }
                onClearReplyOrEdit()
              },
              modifier = Modifier.size(32.dp).testTag("trip_chat_cancel_reply_edit"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = TraomTextSecondary, modifier = Modifier.size(18.dp))
            }
          }
          HorizontalDivider(color = TraomBorder)
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (editingMessage == null && trip != null && canSend) {
            IconButton(
              onClick = onOpenCreatePoll,
              modifier =
                Modifier.size(44.dp)
                  .clip(CircleShape)
                  .background(TraomSurfaceElevated)
                  .testTag("chat_open_poll_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Poll,
                contentDescription = "Create crew poll",
                tint = TraomGold,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
          }
          OutlinedTextField(
            value = messageText,
            onValueChange = { messageText = autoCapitalizeFirstLetter(it) },
            modifier = Modifier.weight(1f).testTag("chat_message_input"),
            placeholder = {
              Text(
                text =
                  when {
                    editingMessage != null -> "Edit your message..."
                    replyingTo != null -> "Write your reply..."
                    else -> "Message your crew..."
                  },
                color = TraomTextSecondary,
              )
            },
            maxLines = 3,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = RoundedCornerShape(16.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TraomSurfaceElevated,
                unfocusedContainerColor = TraomSurfaceElevated,
                focusedBorderColor = TraomGold,
                unfocusedBorderColor = TraomBorder,
                focusedTextColor = TraomTextPrimary,
                unfocusedTextColor = TraomTextPrimary,
                cursorColor = TraomGold,
              ),
          )
          Spacer(modifier = Modifier.width(8.dp))
          IconButton(
            onClick = {
              val targetTrip = trip ?: return@IconButton
              val trimmed = messageText.trim()
              if (trimmed.isNotEmpty()) {
                val editTarget = editingMessage
                if (editTarget != null) {
                  onEditMessage(editTarget.id, trimmed)
                } else {
                  val replyTarget = replyingTo
                  onSendMessage(
                    targetTrip,
                    currentUserName,
                    trimmed,
                    replyTarget?.id.orEmpty(),
                    replyTarget?.senderName.orEmpty(),
                    replyTarget?.content.orEmpty(),
                  )
                }
                messageText = ""
              }
            },
            enabled = trip != null && messageText.trim().isNotEmpty(),
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .background(if (messageText.trim().isNotEmpty()) TraomGold else TraomSurfaceElevated)
                .testTag("chat_send_button"),
          ) {
            Icon(
              imageVector =
                if (editingMessage != null) Icons.Filled.Check else Icons.AutoMirrored.Filled.Send,
              contentDescription = if (editingMessage != null) "Save Edited Message" else "Send Message",
              tint = if (messageText.trim().isNotEmpty()) TraomOnGold else TraomTextSecondary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CreateTripPollDialog(
  onDismiss: () -> Unit,
  onCreatePoll: (question: String, options: List<String>) -> Unit,
) {
  var question by remember { mutableStateOf("") }
  var options by remember { mutableStateOf(listOf("", "")) }

  val validOptions = options.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
  val canSubmit = question.trim().isNotEmpty() && validOptions.size >= 2

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
    modifier = Modifier.traomDialogModifier().testTag("create_trip_poll_dialog"),
    containerColor = TraomSurface,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.Poll, contentDescription = null, tint = TraomGold, modifier = Modifier.size(20.dp))
        Text("Create Crew Poll", color = TraomTextPrimary, fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = question,
          onValueChange = { question = autoCapitalizeFirstLetter(it).take(160) },
          label = { Text("Poll Question") },
          placeholder = { Text("e.g. Sunset beach or fort cafe tonight?") },
          singleLine = false,
          maxLines = 2,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = TraomSurfaceElevated,
              unfocusedContainerColor = TraomSurfaceElevated,
              focusedBorderColor = TraomGold,
              unfocusedBorderColor = TraomBorder,
              focusedTextColor = TraomTextPrimary,
              unfocusedTextColor = TraomTextPrimary,
              cursorColor = TraomGold,
            ),
          modifier = Modifier.fillMaxWidth().testTag("poll_question_input"),
        )

        options.forEachIndexed { idx, optText ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OutlinedTextField(
              value = optText,
              onValueChange = { updated ->
                options = options.toMutableList().apply { set(idx, autoCapitalizeFirstLetter(updated).take(80)) }
              },
              label = { Text("Option ${idx + 1}") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = TraomSurfaceElevated,
                  unfocusedContainerColor = TraomSurfaceElevated,
                  focusedBorderColor = TraomGold,
                  unfocusedBorderColor = TraomBorder,
                  focusedTextColor = TraomTextPrimary,
                  unfocusedTextColor = TraomTextPrimary,
                  cursorColor = TraomGold,
                ),
              modifier = Modifier.weight(1f).testTag("poll_option_input_$idx"),
            )
            if (options.size > 2) {
              IconButton(
                onClick = { options = options.toMutableList().apply { removeAt(idx) } },
                modifier = Modifier.size(36.dp),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Remove option", tint = TraomTextSecondary, modifier = Modifier.size(16.dp))
              }
            }
          }
        }

        if (options.size < 5) {
          OutlinedButton(
            onClick = { options = options + "" },
            border = BorderStroke(1.dp, TraomBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(40.dp).testTag("poll_add_option_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = TraomGold, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Option (${options.size}/5)", color = TraomGold, style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (canSubmit) {
            onCreatePoll(question.trim(), validOptions)
          }
        },
        enabled = canSubmit,
        colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
        modifier = Modifier.testTag("poll_submit_button"),
      ) {
        Text("Post Poll", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = TraomTextSecondary)
      }
    },
  )
}
