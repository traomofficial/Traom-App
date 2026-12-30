package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.example.data.model.CommunityPost
import com.example.util.autoCapitalizeFirstLetter
import com.example.data.model.TravelerBadge
import com.example.data.model.canViewTravelerPresence
import com.example.data.model.effectiveExpiresAtMillis
import com.example.data.model.isCurrentlyActive
import com.example.data.model.isExpired
import com.example.data.model.presenceLabel
import com.example.data.model.remainingTtlLabel
import com.example.ui.components.BlockUserConfirmDialog
import com.example.ui.components.CommunityMentionSuggestionsPanel
import com.example.ui.components.CommunitySelectedMentionsStrip
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.StoryMentionCandidate
import com.example.ui.components.TraomAvatarBadge
import com.example.ui.components.TraomWhatsAppChatSearchBar
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomEmptyState
import com.example.ui.components.TraomTopBar
import com.example.ui.components.buildCommunityMentionAnnotatedText
import com.example.ui.components.extractActiveCommunityMentionQuery
import com.example.ui.components.extractMatchedCommunityMentions
import com.example.ui.components.insertCommunityMention
import com.example.ui.components.rememberHighlightedChatText
import com.example.ui.components.removeCommunityMention
import com.example.ui.components.traomDialogModifier
import com.example.ui.components.traomResponsiveScreen
import com.example.ui.theme.TraomAmberText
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
import com.example.ui.viewmodel.CommunityModerationNotice
import com.example.util.CommunityModeration
import com.example.util.computePagedMessageWindow
import com.example.util.matchesChatSearchQuery
import com.example.util.resolveOtherSeenViewers
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val COMMUNITY_MESSAGE_PAGE_SIZE = 30
private val COMMUNITY_READ_BLUE = TraomGold

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CommunityChatScreen(
  posts: List<CommunityPost>,
  currentUserName: String,
  onPublishPost: (
    authorName: String,
    tag: String,
    content: String,
    replyToId: String,
    replyToAuthorName: String,
    replyToContent: String,
    mentionedUserIds: List<String>,
    mentionedUserNames: List<String>,
  ) -> Unit,
  modifier: Modifier = Modifier,
  currentUserId: String = "",
  travelers: List<TravelerBadge> = emptyList(),
  mentionableUsers: List<StoryMentionCandidate> = emptyList(),
  communityBanUntilMillis: Long = 0L,
  lastModerationNotice: CommunityModerationNotice? = null,
  onMarkPostsSeen: (List<CommunityPost>, String) -> Unit = { _, _ -> },
  onEditPost: (
    postId: String,
    tag: String,
    newContent: String,
    mentionedUserIds: List<String>,
    mentionedUserNames: List<String>,
  ) -> Unit = { _, _, _, _, _ -> },
  onDeletePost: (String) -> Unit = {},
  onDeletePostsBatch: (List<String>) -> Unit = {},
  onPurgeExpiredPosts: (List<String>) -> Unit = {},
  onReportPost: (post: CommunityPost, reason: String, details: String, alsoBlock: Boolean) -> Unit = { _, _, _, _ -> },
  onBlockUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  followerUids: Set<String> = emptySet(),
  followingUids: Set<String> = emptySet(),
  isAppOwner: Boolean = false,
  onFollowUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onUnfollowUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onOpenTravelerProfile: (uid: String, fallbackName: String) -> Unit = { _, _ -> },
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  var replyingTo by remember { mutableStateOf<CommunityPost?>(null) }
  var editingPost by remember { mutableStateOf<CommunityPost?>(null) }
  var postPendingDelete by remember { mutableStateOf<CommunityPost?>(null) }
  var postPendingReport by remember { mutableStateOf<CommunityPost?>(null) }
  var postPendingBlockAuthor by remember { mutableStateOf<CommunityPost?>(null) }
  var postSeenInspect by remember { mutableStateOf<CommunityPost?>(null) }
  var showTravelersPresenceDialog by remember { mutableStateOf(false) }
  var presenceFilter by remember { mutableStateOf("All") }
  var selectionModeActive by remember { mutableStateOf(false) }
  var selectedPostIds by remember { mutableStateOf<Set<String>>(emptySet()) }
  var showBatchDeleteConfirm by remember { mutableStateOf(false) }
  var searchModeActive by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }
  var activeSearchMatchIndex by remember { mutableIntStateOf(-1) }
  var focusedJumpPostId by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(focusedJumpPostId) {
    if (focusedJumpPostId != null) {
      delay(2_200L)
      focusedJumpPostId = null
    }
  }

  val listState = rememberLazyListState()
  val coroutineScope = rememberCoroutineScope()
  val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
  val travelerMap = remember(travelers) { travelers.associateBy { it.uid } }

  var presenceTickMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(15_000L)
      presenceTickMillis = System.currentTimeMillis()
    }
  }

  val visibleActiveStatusByUid =
    remember(travelers, currentUserId, followerUids, followingUids, isAppOwner, presenceTickMillis) {
      travelers
        .filter { badge ->
          canViewTravelerPresence(
            viewerUid = currentUserId,
            targetUid = badge.uid,
            followerUids = followerUids,
            followingUids = followingUids,
            isAdminViewer = isAppOwner,
          )
        }
        .associate { badge ->
          badge.uid to (badge.uid == currentUserId || badge.isCurrentlyActive(presenceTickMillis))
        }
    }

  val sortedTravelers =
    remember(travelers, visibleActiveStatusByUid, currentUserId) {
      travelers.sortedWith(
        compareByDescending<TravelerBadge> { it.uid == currentUserId }
          .thenByDescending { visibleActiveStatusByUid[it.uid] == true }
          .thenByDescending { visibleActiveStatusByUid.containsKey(it.uid) }
          .thenBy { it.name.lowercase() }
      )
    }
  val activeTravelerCount =
    remember(sortedTravelers, visibleActiveStatusByUid) {
      sortedTravelers.count { visibleActiveStatusByUid[it.uid] == true }
    }
  val inactiveTravelerCount =
    remember(sortedTravelers, visibleActiveStatusByUid) {
      sortedTravelers.count { visibleActiveStatusByUid[it.uid] == false }
    }
  val mutualTravelerCount =
    remember(sortedTravelers, visibleActiveStatusByUid, currentUserId) {
      sortedTravelers.count { it.uid != currentUserId && visibleActiveStatusByUid.containsKey(it.uid) }
    }

  var nowMillis by remember(communityBanUntilMillis) { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(communityBanUntilMillis) {
    nowMillis = System.currentTimeMillis()
    while (communityBanUntilMillis > nowMillis) {
      delay(500L)
      nowMillis = System.currentTimeMillis()
    }
  }
  val banRemainingSeconds =
    remember(communityBanUntilMillis, nowMillis) {
      if (communityBanUntilMillis > nowMillis) {
        ((communityBanUntilMillis - nowMillis) + 999L) / 1000L
      } else {
        0L
      }
    }
  val isCommunityBanned = banRemainingSeconds > 0L

  LaunchedEffect(isCommunityBanned) {
    if (isCommunityBanned) {
      replyingTo = null
      editingPost = null
    }
  }

  val liveActivePosts =
    remember(posts, presenceTickMillis) {
      posts.filterNot { it.isExpired(presenceTickMillis) }
    }

  val isSearchActive = searchModeActive && searchQuery.isNotBlank()

  BackHandler(enabled = selectionModeActive) {
    selectionModeActive = false
    selectedPostIds = emptySet()
  }
  BackHandler(enabled = !selectionModeActive && searchModeActive) {
    searchModeActive = false
    searchQuery = ""
    activeSearchMatchIndex = -1
  }

  LaunchedEffect(posts, presenceTickMillis) {
    val newlyExpiredIds =
      posts
        .filter { it.id.isNotBlank() && (presenceTickMillis - it.effectiveExpiresAtMillis()) >= 5_000L }
        .map { it.id }
    if (newlyExpiredIds.isNotEmpty()) {
      onPurgeExpiredPosts(newlyExpiredIds)
    }
    if (replyingTo?.isExpired(presenceTickMillis) == true) {
      replyingTo = null
    }
    if (editingPost?.isExpired(presenceTickMillis) == true) {
      editingPost = null
    }
    val existingIds = liveActivePosts.map { it.id }.toSet()
    val pruned = selectedPostIds.intersect(existingIds)
    if (pruned != selectedPostIds) {
      selectedPostIds = pruned
    }
    if (selectionModeActive && pruned.isEmpty()) {
      selectionModeActive = false
    }
  }

  // Lazy message windowing: render latest page immediately and load older batches on scroll-up
  var visiblePostLimit by remember { mutableIntStateOf(COMMUNITY_MESSAGE_PAGE_SIZE) }
  val pagedPosts =
    remember(liveActivePosts, visiblePostLimit) {
      computePagedMessageWindow(liveActivePosts, visiblePostLimit)
    }
  val visiblePosts = pagedPosts.visibleItems
  val searchMatchedPosts =
    remember(liveActivePosts, searchQuery, searchModeActive) {
      if (!searchModeActive || searchQuery.isBlank()) {
        emptyList()
      } else {
        liveActivePosts.filter { post ->
          val tagField =
            if (post.destinationTag.isNotBlank()) "#${post.destinationTag} ${post.destinationTag}"
            else ""
          matchesChatSearchQuery(
            searchQuery,
            post.content,
            post.authorName,
            tagField,
            post.replyToContent,
          )
        }
      }
    }
  val activeSearchMatchId =
    searchMatchedPosts.getOrNull(activeSearchMatchIndex)?.id

  var initialScrollDone by remember { mutableStateOf(false) }
  var pendingAnchorPostId by remember { mutableStateOf<String?>(null) }
  var pendingReplyJumpId by remember { mutableStateOf<String?>(null) }
  var lastTailPostId by remember { mutableStateOf<String?>(null) }
  val latestPostId = visiblePosts.lastOrNull()?.id

  fun scrollToPostById(targetId: String) {
    val visibleIdx = visiblePosts.indexOfFirst { it.id == targetId }
    if (visibleIdx >= 0) {
      pendingReplyJumpId = targetId
    } else {
      val globalIdx = liveActivePosts.indexOfFirst { it.id == targetId }
      if (globalIdx >= 0) {
        pendingReplyJumpId = targetId
        visiblePostLimit = maxOf(visiblePostLimit, liveActivePosts.size - globalIdx + 5)
      }
    }
  }

  LaunchedEffect(searchModeActive, searchQuery, searchMatchedPosts.size) {
    if (!searchModeActive || searchQuery.isBlank() || searchMatchedPosts.isEmpty()) {
      activeSearchMatchIndex = -1
    } else {
      val clamped =
        if (activeSearchMatchIndex in searchMatchedPosts.indices) {
          activeSearchMatchIndex
        } else {
          searchMatchedPosts.lastIndex
        }
      activeSearchMatchIndex = clamped
      val target = searchMatchedPosts[clamped]
      focusedJumpPostId = target.id
      scrollToPostById(target.id)
    }
  }

  fun requestLoadOlderPosts() {
    if (pagedPosts.hasOlder && pendingAnchorPostId == null) {
      pendingAnchorPostId = visiblePosts.firstOrNull()?.id
      visiblePostLimit += COMMUNITY_MESSAGE_PAGE_SIZE
    }
  }

  val shouldAutoLoadOlder by
    remember(pagedPosts.hasOlder, isSearchActive) {
      derivedStateOf {
        initialScrollDone &&
          pagedPosts.hasOlder &&
          !selectionModeActive &&
          !isSearchActive &&
          listState.firstVisibleItemIndex == 0 &&
          listState.firstVisibleItemScrollOffset <= 12
      }
    }
  LaunchedEffect(shouldAutoLoadOlder) {
    if (shouldAutoLoadOlder) {
      requestLoadOlderPosts()
    }
  }

  LaunchedEffect(visiblePosts) {
    if (visiblePosts.isNotEmpty()) {
      onMarkPostsSeen(visiblePosts, currentUserName)
    }
  }

  LaunchedEffect(visiblePosts.size, latestPostId, pendingReplyJumpId) {
    if (visiblePosts.isNotEmpty() && !selectionModeActive) {
      val headerOffset = if (pagedPosts.hasOlder) 1 else 0
      val replyTargetId = pendingReplyJumpId
      if (replyTargetId != null) {
        val targetIdx = visiblePosts.indexOfFirst { it.id == replyTargetId }
        if (targetIdx >= 0) {
          pendingReplyJumpId = null
          listState.animateScrollToItem(targetIdx + headerOffset)
          return@LaunchedEffect
        }
      }
      if (isSearchActive) return@LaunchedEffect
      val anchorId = pendingAnchorPostId
      if (anchorId != null) {
        val anchorIdx = visiblePosts.indexOfFirst { it.id == anchorId }
        if (anchorIdx >= 0) {
          listState.scrollToItem(anchorIdx + headerOffset)
        }
        pendingAnchorPostId = null
        lastTailPostId = latestPostId
      } else if (!initialScrollDone) {
        listState.scrollToItem(visiblePosts.lastIndex + headerOffset)
        initialScrollDone = true
        lastTailPostId = latestPostId
      } else if (latestPostId != lastTailPostId) {
        lastTailPostId = latestPostId
        listState.animateScrollToItem(visiblePosts.lastIndex + headerOffset)
      }
    }
  }

  Column(
    modifier = modifier.fillMaxSize().imePadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      Surface(color = com.example.ui.theme.TraomLiquidNavFillTop, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
          if (selectionModeActive && selectedPostIds.isNotEmpty()) {
            val selectedPosts = liveActivePosts.filter { it.id in selectedPostIds }
            val singleSelectedPost = if (selectedPosts.size == 1) selectedPosts.first() else null
            val canReplySingle = singleSelectedPost != null && !isCommunityBanned
            val canEditSingle =
              singleSelectedPost != null &&
                !isCommunityBanned &&
                currentUserId.isNotBlank() &&
                singleSelectedPost.authorId == currentUserId
            val canDeleteSelection =
              selectedPosts.isNotEmpty() &&
                currentUserId.isNotBlank() &&
                selectedPosts.all { it.authorId == currentUserId }
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .background(TraomSurfaceElevated)
                  .padding(horizontal = 4.dp, vertical = 6.dp)
                  .testTag("community_selection_toolbar"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = {
                  selectionModeActive = false
                  selectedPostIds = emptySet()
                },
                modifier = Modifier.testTag("community_selection_close"),
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Clear selection",
                  tint = TraomTextPrimary,
                )
              }
              Text(
                text = "${selectedPosts.size}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
                modifier = Modifier.weight(1f),
              )
              if (canReplySingle && singleSelectedPost != null) {
                IconButton(
                  onClick = {
                    editingPost = null
                    replyingTo = singleSelectedPost
                    selectionModeActive = false
                    selectedPostIds = emptySet()
                  },
                  modifier = Modifier.testTag("community_selection_reply"),
                ) {
                  Icon(
                    Icons.AutoMirrored.Filled.Reply,
                    contentDescription = "Reply to selected message",
                    tint = TraomTextPrimary,
                  )
                }
              }
              if (canEditSingle && singleSelectedPost != null) {
                IconButton(
                  onClick = {
                    replyingTo = null
                    editingPost = singleSelectedPost
                    selectionModeActive = false
                    selectedPostIds = emptySet()
                  },
                  modifier = Modifier.testTag("community_selection_edit"),
                ) {
                  Icon(
                    Icons.Filled.Edit,
                    contentDescription = "Edit selected message",
                    tint = TraomGold,
                  )
                }
              }
              if (singleSelectedPost != null) {
                IconButton(
                  onClick = {
                    postSeenInspect = singleSelectedPost
                    selectionModeActive = false
                    selectedPostIds = emptySet()
                  },
                  modifier = Modifier.testTag("community_selection_info"),
                ) {
                  Icon(
                    Icons.Filled.Info,
                    contentDescription = "Message info and seen by",
                    tint = TraomTextPrimary,
                  )
                }
              }
              if (selectedPosts.isNotEmpty()) {
                IconButton(
                  onClick = {
                    val copiedText =
                      if (selectedPosts.size == 1) {
                        selectedPosts.first().content
                      } else {
                        selectedPosts.joinToString("\n") { "${it.authorName}: ${it.content}" }
                      }
                    clipboardManager.setText(AnnotatedString(copiedText))
                    Toast.makeText(
                      context,
                      if (selectedPosts.size == 1) "Message copied" else "${selectedPosts.size} messages copied",
                      Toast.LENGTH_SHORT,
                    ).show()
                    selectionModeActive = false
                    selectedPostIds = emptySet()
                  },
                  modifier = Modifier.testTag("community_selection_copy"),
                ) {
                  Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = "Copy selected message",
                    tint = TraomTextPrimary,
                  )
                }
              }
              if (singleSelectedPost != null && singleSelectedPost.authorId.isNotBlank() && singleSelectedPost.authorId != currentUserId) {
                IconButton(
                  onClick = {
                    postPendingReport = singleSelectedPost
                    selectionModeActive = false
                    selectedPostIds = emptySet()
                  },
                  modifier = Modifier.testTag("community_selection_report"),
                ) {
                  Icon(
                    Icons.Filled.Flag,
                    contentDescription = "Report selected message",
                    tint = TraomGold,
                  )
                }
                IconButton(
                  onClick = {
                    postPendingBlockAuthor = singleSelectedPost
                    selectionModeActive = false
                    selectedPostIds = emptySet()
                  },
                  modifier = Modifier.testTag("community_selection_block"),
                ) {
                  Icon(
                    Icons.Filled.Block,
                    contentDescription = "Block message author",
                    tint = TraomError,
                  )
                }
              }
              if (canDeleteSelection) {
                IconButton(
                  onClick = {
                    if (singleSelectedPost != null) {
                      postPendingDelete = singleSelectedPost
                      selectionModeActive = false
                      selectedPostIds = emptySet()
                    } else {
                      showBatchDeleteConfirm = true
                    }
                  },
                  modifier = Modifier.testTag("community_batch_delete_button"),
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
              placeholder = "Search messages, travelers, #tags...",
              activeMatchPosition =
                if (searchMatchedPosts.isNotEmpty() && activeSearchMatchIndex >= 0) {
                  activeSearchMatchIndex + 1
                } else {
                  0
                },
              totalMatches = searchMatchedPosts.size,
              onPreviousMatch = {
                if (searchMatchedPosts.isNotEmpty()) {
                  val nextIdx =
                    if (activeSearchMatchIndex <= 0) searchMatchedPosts.lastIndex
                    else activeSearchMatchIndex - 1
                  activeSearchMatchIndex = nextIdx
                  val target = searchMatchedPosts[nextIdx]
                  focusedJumpPostId = target.id
                  scrollToPostById(target.id)
                }
              },
              onNextMatch = {
                if (searchMatchedPosts.isNotEmpty()) {
                  val nextIdx =
                    if (activeSearchMatchIndex >= searchMatchedPosts.lastIndex) 0
                    else activeSearchMatchIndex + 1
                  activeSearchMatchIndex = nextIdx
                  val target = searchMatchedPosts[nextIdx]
                  focusedJumpPostId = target.id
                  scrollToPostById(target.id)
                }
              },
              inputTestTag = "community_search_input",
              clearTestTag = "community_search_clear",
              closeTestTag = "community_search_close",
              prevTestTag = "community_search_prev",
              nextTestTag = "community_search_next",
            )
          } else {
            TraomTopBar(
              title = "Community",
              subtitle =
                when {
                  isAppOwner && sortedTravelers.isNotEmpty() ->
                    "$activeTravelerCount Active • $inactiveTravelerCount Offline • 24h auto-delete"
                  mutualTravelerCount > 0 ->
                    "$activeTravelerCount Active (Mutuals) • ${sortedTravelers.size} Travelers • 24h auto-delete"
                  sortedTravelers.isNotEmpty() ->
                    "${sortedTravelers.size} Travelers • 24h auto-delete"
                  else ->
                    "Community chat • Auto-deletes in 24h"
                },
              trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(
                    onClick = { searchModeActive = true },
                    modifier = Modifier.testTag("community_search_open_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Search,
                      contentDescription = "Search community discussions",
                      tint = TraomGold,
                    )
                  }
                  IconButton(
                    onClick = { showTravelersPresenceDialog = true },
                    modifier = Modifier.testTag("community_view_presence"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Group,
                      contentDescription = "View active & offline travelers",
                      tint = TraomGold,
                    )
                  }
                }
              },
            )
          }
          HorizontalDivider(color = TraomBorder)
          if (isSearchActive && searchMatchedPosts.isEmpty()) {
            Surface(
              color = TraomError.copy(alpha = 0.14f),
              modifier = Modifier.fillMaxWidth().testTag("community_search_not_found_banner"),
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
                  text = "No discussions found for \"${searchQuery.trim()}\"",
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
        if (visiblePosts.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            contentAlignment = Alignment.Center,
          ) {
            TraomEmptyState(
              icon = Icons.Filled.Explore,
              title = "Community is Quiet",
              message = "Messages auto-delete after 24 hours. Share a route update, cafe, or packing tip!",
            )
          }
        } else {
          LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            if (pagedPosts.hasOlder) {
              item(key = "community_load_older", contentType = "load_older") {
                Box(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Surface(
                    onClick = { requestLoadOlderPosts() },
                    color = TraomSurfaceElevated,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("community_load_older_button"),
                  ) {
                    Text(
                      text = "Load older messages (${pagedPosts.hiddenOlderCount} earlier)",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = TraomGold,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                  }
                }
              }
            }
            items(
              visiblePosts,
              key = { it.id },
              contentType = { "community_post" },
            ) { post ->
              val isMine = currentUserId.isNotBlank() && post.authorId == currentUserId
              val authorBadge = travelerMap[post.authorId]
              val authorActive: Boolean? =
                if (isMine) true else visibleActiveStatusByUid[post.authorId]
              val isSelected = post.id in selectedPostIds
              val isHighlighted =
                replyingTo?.id == post.id ||
                  editingPost?.id == post.id ||
                  focusedJumpPostId == post.id ||
                  (isSearchActive && activeSearchMatchId == post.id)
              val ttlLabel = post.remainingTtlLabel(presenceTickMillis)
              CommunityPostBubbleItem(
                post = post,
                isMine = isMine,
                mentionsCurrentUser = currentUserId.isNotBlank() && currentUserId in post.mentionedUserIds,
                authorBadge = authorBadge,
                authorActive = authorActive,
                isSelected = isSelected,
                selectionModeActive = selectionModeActive,
                isHighlighted = isHighlighted,
                searchQuery = if (searchModeActive) searchQuery else "",
                ttlLabel = ttlLabel,
                travelerMap = travelerMap,
                timeFormatter = timeFormatter,
                onToggleSelect = {
                  val updated =
                    if (isSelected) selectedPostIds - post.id
                    else selectedPostIds + post.id
                  selectedPostIds = updated
                  if (updated.isEmpty()) {
                    selectionModeActive = false
                  }
                },
                onEnterSelection = {
                  selectionModeActive = true
                  selectedPostIds = setOf(post.id)
                },
                onJumpFromSearch = {
                  focusedJumpPostId = post.id
                  scrollToPostById(post.id)
                },
                onJumpToReplyTarget = { targetId ->
                  val visibleIdx = visiblePosts.indexOfFirst { it.id == targetId }
                  if (visibleIdx >= 0) {
                    val headerOffset = if (pagedPosts.hasOlder) 1 else 0
                    coroutineScope.launch { listState.animateScrollToItem(visibleIdx + headerOffset) }
                  } else {
                    val globalIdx = liveActivePosts.indexOfFirst { it.id == targetId }
                    if (globalIdx >= 0) {
                      pendingReplyJumpId = targetId
                      visiblePostLimit = maxOf(visiblePostLimit, liveActivePosts.size - globalIdx + 5)
                    }
                  }
                },
                onOpenAuthorProfile = {
                  if (post.authorId.isNotBlank()) {
                    onOpenTravelerProfile(post.authorId, post.authorName)
                  }
                },
                onOpenMentionProfile = { uid, name ->
                  if (uid.isNotBlank()) {
                    onOpenTravelerProfile(uid, name)
                  }
                },
              )
            }
          }
        }
      }

      // Isolated Group-Chat-style Composer with Follow-Only @Mention Support
      CommunityChatComposer(
        isCommunityBanned = isCommunityBanned,
        banRemainingSeconds = banRemainingSeconds,
        lastModerationNotice = lastModerationNotice,
        communityBanUntilMillis = communityBanUntilMillis,
        editingPost = editingPost,
        replyingTo = replyingTo,
        currentUserName = currentUserName,
        mentionableUsers = mentionableUsers,
        onClearReplyOrEdit = {
          editingPost = null
          replyingTo = null
        },
        onEditPost = { postId, tag, newContent, mentionedIds, mentionedNames ->
          onEditPost(postId, tag, newContent, mentionedIds, mentionedNames)
          editingPost = null
        },
        onPublishPost = { authorName, tag, content, replyToId, replyToAuthorName, replyToContent, mentionedIds, mentionedNames ->
          onPublishPost(
            authorName,
            tag,
            content,
            replyToId,
            replyToAuthorName,
            replyToContent,
            mentionedIds,
            mentionedNames,
          )
          replyingTo = null
        },
      )
    }
  }

  postPendingDelete?.let { pending ->
    AlertDialog(
      onDismissRequest = { postPendingDelete = null },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      containerColor = TraomSurface,
      title = { Text("Delete Message?", color = TraomTextPrimary) },
      text = {
        Text(
          text = "\"${pending.content.take(80)}\" will be permanently deleted from Community.",
          color = TraomTextSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeletePost(pending.id)
            postPendingDelete = null
          }
        ) {
          Text("Delete", color = TraomError, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { postPendingDelete = null }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }

  postPendingReport?.let { targetPost ->
    ReportContentDialog(
      contentLabel = "Community Message",
      authorName = targetPost.authorName,
      previewText = targetPost.content,
      onSubmitReport = { reason, details, alsoBlock ->
        onReportPost(targetPost, reason, details, alsoBlock)
        postPendingReport = null
      },
      onDismiss = { postPendingReport = null },
    )
  }

  postPendingBlockAuthor?.let { targetPost ->
    BlockUserConfirmDialog(
      targetUserName = targetPost.authorName,
      onConfirmBlock = {
        onBlockUser(targetPost.authorId, targetPost.authorName)
        postPendingBlockAuthor = null
      },
      onDismiss = { postPendingBlockAuthor = null },
    )
  }

  if (showBatchDeleteConfirm && selectedPostIds.isNotEmpty()) {
    val count = selectedPostIds.size
    AlertDialog(
      onDismissRequest = { showBatchDeleteConfirm = false },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      containerColor = TraomSurface,
      title = { Text("Delete $count Message${if (count == 1) "" else "s"}?", color = TraomTextPrimary) },
      text = {
        Text(
          text = "All $count selected messages will be permanently deleted from Community.",
          color = TraomTextSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeletePostsBatch(selectedPostIds.toList())
            selectedPostIds = emptySet()
            selectionModeActive = false
            showBatchDeleteConfirm = false
          },
          modifier = Modifier.testTag("community_confirm_batch_delete"),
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

  postSeenInspect?.let { inspected ->
    val viewers =
      resolveOtherSeenViewers(
        seenByEntries = inspected.seenByEntries,
        seenByUids = inspected.seenByUids,
        authorUid = inspected.authorId,
        nameLookup = { uid ->
          if (uid == currentUserId) {
            travelerMap[uid]?.name?.ifBlank { currentUserName } ?: currentUserName
          } else {
            travelerMap[uid]?.name
          }
        },
        fallbackLabel = "Traveler",
      )
    val isOwnInspected = currentUserId.isNotBlank() && inspected.authorId == currentUserId
    AlertDialog(
      onDismissRequest = { postSeenInspect = null },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier().testTag("community_message_info_dialog"),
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
            color = if (isOwnInspected) TraomGoldSoft else TraomSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (isOwnInspected) TraomGold.copy(alpha = 0.65f) else TraomBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
              if (!isOwnInspected) {
                Text(
                  text = inspected.authorName.ifBlank { "Traveler" },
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
                if (isOwnInspected) {
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    imageVector = Icons.Filled.DoneAll,
                    contentDescription = if (viewers.isNotEmpty()) "Read" else "Delivered",
                    tint = if (viewers.isNotEmpty()) COMMUNITY_READ_BLUE else TraomTextSecondary,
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
              tint = COMMUNITY_READ_BLUE,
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
              val viewerActive: Boolean? =
                if (viewer.uid == currentUserId) true else visibleActiveStatusByUid[viewer.uid]
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TraomAvatarBadge(
                  initials = badge?.avatarInitials ?: viewer.name.take(2),
                  size = 34.dp,
                  highlighted = viewer.uid == currentUserId,
                  photoBase64 = badge?.photoBase64,
                  isOnline = viewerActive,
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
                    text = if (viewerActive == true) "Seen • Active now" else "Seen",
                    style = MaterialTheme.typography.labelSmall,
                    color = COMMUNITY_READ_BLUE,
                  )
                }
                Icon(
                  imageVector = Icons.Filled.DoneAll,
                  contentDescription = "Seen",
                  tint = COMMUNITY_READ_BLUE,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { postSeenInspect = null }) {
          Text("Close", color = TraomGold, fontWeight = FontWeight.Bold)
        }
      },
    )
  }

  if (showTravelersPresenceDialog) {
    val shownTravelers =
      sortedTravelers.filter { traveler ->
        val visibleActive = visibleActiveStatusByUid[traveler.uid]
        when (presenceFilter) {
          "Active" -> visibleActive == true
          "Offline" -> visibleActive == false
          else -> true
        }
      }
    AlertDialog(
      onDismissRequest = { showTravelersPresenceDialog = false },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      containerColor = TraomSurface,
      title = {
        Text(
          text =
            if (isAppOwner || mutualTravelerCount > 0) {
              "Community Travelers ($activeTravelerCount Active • $inactiveTravelerCount Offline)"
            } else {
              "Community Travelers (${sortedTravelers.size})"
            },
          color = TraomTextPrimary,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.8.dp, TraomBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = TraomGold,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text =
                  if (isAppOwner) {
                    "Admin view: Active & last seen visible for all travelers (mutual-only for users)."
                  } else {
                    "Active & last seen are visible only to mutual followers."
                  },
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Active", "Offline").forEach { tab ->
              FilterChip(
                selected = presenceFilter == tab,
                onClick = { presenceFilter = tab },
                label = { Text(tab) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = TraomGold,
                    selectedLabelColor = TraomOnGold,
                    containerColor = TraomSurfaceElevated,
                    labelColor = TraomTextSecondary,
                  ),
              )
            }
          }
          Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (shownTravelers.isEmpty()) {
              Text(
                text =
                  if (presenceFilter == "All") {
                    "No travelers right now."
                  } else {
                    "No $presenceFilter mutual followers right now. Follow each other to see status."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
              )
            } else {
              shownTravelers.forEach { traveler ->
                val isSelf = traveler.uid == currentUserId
                val visibleActive: Boolean? = visibleActiveStatusByUid[traveler.uid]
                val canSeeStatus = visibleActive != null
                val isFollowingTarget = traveler.uid in followingUids
                val targetFollowsMe = traveler.uid in followerUids
                val labelText =
                  when {
                    isSelf -> "Active now"
                    canSeeStatus -> traveler.presenceLabel(presenceTickMillis)
                    targetFollowsMe -> "Follows you • Follow back for status"
                    isFollowingTarget -> "Following • Status unlocks on follow-back"
                    else -> "Follow each other to see status"
                  }
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    modifier =
                      Modifier.weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                          showTravelersPresenceDialog = false
                          onOpenTravelerProfile(traveler.uid, traveler.name)
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    TraomAvatarBadge(
                      initials = traveler.avatarInitials,
                      size = 34.dp,
                      highlighted = isSelf,
                      photoBase64 = traveler.photoBase64,
                      isOnline = visibleActive,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = if (isSelf) "${traveler.name} (You)" else traveler.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TraomTextPrimary,
                      )
                      Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelSmall,
                        color =
                          when (visibleActive) {
                            true -> TraomGold
                            false -> TraomTextSecondary
                            null -> TraomTextSecondary
                          },
                      )
                    }
                  }
                  if (canSeeStatus) {
                    val isActive = visibleActive == true
                    Surface(
                      color =
                        if (isActive) TraomGoldSoft
                        else TraomSurfaceElevated,
                      shape = RoundedCornerShape(999.dp),
                      border =
                        BorderStroke(
                          0.8.dp,
                          if (isActive) TraomGold else TraomBorder,
                        ),
                    ) {
                      Text(
                        text = if (isActive) "Active" else "Offline",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isActive) TraomGold else TraomTextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      )
                    }
                  } else {
                    Surface(
                      color = TraomSurfaceElevated,
                      shape = RoundedCornerShape(999.dp),
                      border = BorderStroke(0.8.dp, TraomBorder),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Lock,
                          contentDescription = "Mutual follow required",
                          tint = TraomTextSecondary,
                          modifier = Modifier.size(11.dp),
                        )
                        Text(
                          text = "Mutual only",
                          style = MaterialTheme.typography.labelSmall,
                          color = TraomTextSecondary,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showTravelersPresenceDialog = false }) {
          Text("Done", color = TraomGold)
        }
      },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommunityPostBubbleItem(
  post: CommunityPost,
  isMine: Boolean,
  mentionsCurrentUser: Boolean,
  authorBadge: TravelerBadge?,
  authorActive: Boolean?,
  isSelected: Boolean,
  selectionModeActive: Boolean,
  isHighlighted: Boolean,
  searchQuery: String,
  ttlLabel: String,
  travelerMap: Map<String, TravelerBadge>,
  timeFormatter: SimpleDateFormat,
  onToggleSelect: () -> Unit,
  onEnterSelection: () -> Unit,
  onJumpFromSearch: () -> Unit,
  onJumpToReplyTarget: (String) -> Unit,
  onOpenAuthorProfile: () -> Unit = {},
  onOpenMentionProfile: (uid: String, name: String) -> Unit = { _, _ -> },
) {
  val isSearchActive = searchQuery.isNotBlank()
  val highlightedAuthor = rememberHighlightedChatText(post.authorName, searchQuery)
  val highlightedTag = rememberHighlightedChatText("#${post.destinationTag}", searchQuery)
  val highlightedContent =
    remember(
      post.content,
      post.mentionedUserIds,
      post.mentionedUserNames,
      searchQuery,
      selectionModeActive,
    ) {
      buildCommunityMentionAnnotatedText(
        content = post.content,
        mentionedUserIds = post.mentionedUserIds,
        mentionedUserNames = post.mentionedUserNames,
        searchQuery = searchQuery,
        onMentionClick = if (selectionModeActive) null else onOpenMentionProfile,
      )
    }
  val isExpiringSoon = ttlLabel.endsWith("m") || ttlLabel == "Expired"
  val otherViewers =
    remember(post.seenByEntries, post.seenByUids, post.authorId, travelerMap) {
      resolveOtherSeenViewers(
        seenByEntries = post.seenByEntries,
        seenByUids = post.seenByUids,
        authorUid = post.authorId,
        nameLookup = { uid -> travelerMap[uid]?.name },
        fallbackLabel = "Traveler",
      )
    }

  val showCustomTag =
    post.destinationTag.isNotBlank() &&
      post.destinationTag != "TravelTip" &&
      post.destinationTag != "General"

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
        .testTag("community_post_row_${post.id}"),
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
              .clickable(enabled = !selectionModeActive && post.authorId.isNotBlank()) {
                onOpenAuthorProfile()
              }
              .testTag("community_author_avatar_${post.id}"),
        ) {
          TraomAvatarBadge(
            initials = post.authorInitials,
            size = 30.dp,
            highlighted = false,
            photoBase64 = authorBadge?.photoBase64,
            isOnline = authorActive,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
      }

      Surface(
        color =
          when {
            isSelected -> TraomGold.copy(alpha = 0.24f)
            isMine -> TraomGoldSoft
            mentionsCurrentUser -> TraomGoldSoft.copy(alpha = 0.35f)
            else -> TraomSurfaceElevated
          },
        shape =
          RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomStart = if (isMine) 16.dp else 4.dp,
            bottomEnd = if (isMine) 4.dp else 16.dp,
          ),
        border =
          BorderStroke(
            width = if (isSelected || isHighlighted || mentionsCurrentUser) 1.5.dp else 1.dp,
            color =
              when {
                isSelected || isHighlighted -> TraomGold
                mentionsCurrentUser -> TraomGold.copy(alpha = 0.85f)
                isMine -> TraomGold.copy(alpha = 0.65f)
                else -> TraomBorder
              },
          ),
        modifier =
          Modifier.widthIn(min = 104.dp, max = 300.dp)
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
            .testTag("community_post_card_${post.id}"),
      ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
          if (!isMine || showCustomTag || mentionsCurrentUser) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (!isMine) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                      .clickable(enabled = !selectionModeActive && post.authorId.isNotBlank()) {
                        onOpenAuthorProfile()
                      },
                ) {
                  Text(
                    text = highlightedAuthor,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (authorActive != null) {
                    Box(
                      modifier =
                        Modifier.size(6.dp)
                          .clip(CircleShape)
                          .background(if (authorActive) TraomGold else TraomTextSecondary)
                    )
                  }
                }
              }
              if (mentionsCurrentUser && !isMine) {
                Surface(
                  color = TraomGold.copy(alpha = 0.2f),
                  shape = RoundedCornerShape(6.dp),
                  border = BorderStroke(0.7.dp, TraomGold),
                ) {
                  Text(
                    text = "@You",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                  )
                }
              }
              if (showCustomTag) {
                Surface(
                  color = TraomGoldSoft,
                  shape = RoundedCornerShape(6.dp),
                  border = BorderStroke(0.7.dp, TraomGold.copy(alpha = 0.65f)),
                ) {
                  Text(
                    text = highlightedTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomGold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(3.dp))
          }

          if (post.replyToId.isNotBlank() && post.replyToContent.isNotBlank()) {
            Surface(
              onClick = {
                if (selectionModeActive) onToggleSelect() else onJumpToReplyTarget(post.replyToId)
              },
              color = TraomSurface.copy(alpha = 0.85f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
            ) {
              Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                Box(
                  modifier =
                    Modifier.width(3.dp)
                      .height(26.dp)
                      .clip(RoundedCornerShape(2.dp))
                      .background(TraomGold)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = post.replyToAuthorName.ifBlank { "Traveler" },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = post.replyToContent,
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          Text(
            text = highlightedContent,
            style = MaterialTheme.typography.bodyMedium,
            color = TraomTextPrimary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            modifier = Modifier.align(Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            if (post.edited) {
              Text(
                text = "Edited",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
            Icon(
              imageVector = Icons.Filled.Timer,
              contentDescription = "Auto-delete countdown",
              tint = if (isExpiringSoon) TraomAmberText else TraomTextSecondary,
              modifier = Modifier.size(11.dp),
            )
            Text(
              text = ttlLabel,
              style = MaterialTheme.typography.labelSmall,
              color = if (isExpiringSoon) TraomAmberText else TraomTextSecondary,
              modifier = Modifier.testTag("community_post_ttl_${post.id}"),
            )
            post.createdAt?.toDate()?.let { date ->
              Text(
                text = timeFormatter.format(date),
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
            if (isMine) {
              Icon(
                imageVector = Icons.Filled.DoneAll,
                contentDescription = if (otherViewers.isNotEmpty()) "Seen" else "Delivered",
                tint = if (otherViewers.isNotEmpty()) COMMUNITY_READ_BLUE else TraomTextSecondary,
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
private fun CommunityChatComposer(
  isCommunityBanned: Boolean,
  banRemainingSeconds: Long,
  lastModerationNotice: CommunityModerationNotice?,
  communityBanUntilMillis: Long,
  editingPost: CommunityPost?,
  replyingTo: CommunityPost?,
  currentUserName: String,
  mentionableUsers: List<StoryMentionCandidate>,
  onClearReplyOrEdit: () -> Unit,
  onEditPost: (
    postId: String,
    tag: String,
    newContent: String,
    mentionedUserIds: List<String>,
    mentionedUserNames: List<String>,
  ) -> Unit,
  onPublishPost: (
    authorName: String,
    tag: String,
    content: String,
    replyToId: String,
    replyToAuthorName: String,
    replyToContent: String,
    mentionedUserIds: List<String>,
    mentionedUserNames: List<String>,
  ) -> Unit,
) {
  var tagText by remember { mutableStateOf("") }
  var postText by remember { mutableStateOf("") }
  var showTagEditor by remember { mutableStateOf(false) }
  var manualMentionPickerOpen by remember { mutableStateOf(false) }
  var dismissedMentionTokenKey by remember { mutableStateOf<String?>(null) }

  val activeMentionQuery =
    remember(postText, mentionableUsers) {
      extractActiveCommunityMentionQuery(postText, mentionableUsers)
    }
  val currentMentionTokenKey =
    remember(postText, activeMentionQuery) {
      if (activeMentionQuery != null) "${postText.lastIndexOf('@')}:$activeMentionQuery" else null
    }
  val showMentionPanel =
    !isCommunityBanned &&
      (manualMentionPickerOpen ||
        (activeMentionQuery != null && currentMentionTokenKey != dismissedMentionTokenKey))

  val activeMatchedMentions =
    remember(postText, mentionableUsers) {
      extractMatchedCommunityMentions(postText, mentionableUsers)
    }
  val activeMatchedMentionUids =
    remember(activeMatchedMentions) { activeMatchedMentions.map { it.uid }.toSet() }

  LaunchedEffect(editingPost?.id, editingPost?.content, editingPost?.destinationTag) {
    if (editingPost != null) {
      val incomingTag = editingPost.destinationTag
      tagText =
        if (incomingTag == "TravelTip" || incomingTag == "General") ""
        else incomingTag
      postText = editingPost.content
      manualMentionPickerOpen = false
    }
  }

  Surface(
    color = TraomSurface,
    border = BorderStroke(1.dp, if (isCommunityBanned) TraomError.copy(alpha = 0.65f) else TraomBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      AnimatedVisibility(visible = showMentionPanel) {
        CommunityMentionSuggestionsPanel(
          candidates = mentionableUsers,
          query = activeMentionQuery.orEmpty(),
          alreadySelectedUids = activeMatchedMentionUids,
          onSelectCandidate = { candidate ->
            postText = insertCommunityMention(postText, candidate.name, activeMentionQuery)
            manualMentionPickerOpen = false
            dismissedMentionTokenKey = null
          },
          onDismiss = {
            manualMentionPickerOpen = false
            dismissedMentionTokenKey = currentMentionTokenKey
          },
        )
      }

      AnimatedVisibility(visible = !isCommunityBanned && activeMatchedMentions.isNotEmpty()) {
        CommunitySelectedMentionsStrip(
          selectedMentions = activeMatchedMentions,
          onRemoveMention = { candidate ->
            postText = removeCommunityMention(postText, candidate.name)
          },
        )
      }

      AnimatedVisibility(visible = isCommunityBanned) {
        Surface(
          color = TraomError.copy(alpha = 0.14f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, TraomError.copy(alpha = 0.65f)),
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .testTag("community_ban_banner"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(32.dp)
                  .clip(CircleShape)
                  .background(TraomError.copy(alpha = 0.22f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Block,
                contentDescription = "Community chat banned",
                tint = TraomError,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "2-Min Community Chat Ban",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TraomError,
              )
              Text(
                text =
                  if (lastModerationNotice != null && lastModerationNotice.banUntilMillis == communityBanUntilMillis) {
                    "Abusive message deleted automatically. Wait before chatting again."
                  } else {
                    "Suspended for abusive language. Chat unlocks when timer ends."
                  },
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextPrimary.copy(alpha = 0.85f),
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
              color = TraomError.copy(alpha = 0.22f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomError.copy(alpha = 0.7f)),
              modifier = Modifier.testTag("community_ban_countdown_badge"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Timer,
                  contentDescription = null,
                  tint = TraomError,
                  modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = CommunityModeration.formatBanCountdown(banRemainingSeconds),
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                  color = TraomError,
                )
              }
            }
          }
        }
      }

      if (!isCommunityBanned && (editingPost != null || replyingTo != null)) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(TraomSurfaceElevated)
              .padding(horizontal = 14.dp, vertical = 7.dp)
              .testTag(if (editingPost != null) "community_editing_banner" else "community_replying_banner"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = if (editingPost != null) Icons.Filled.Edit else Icons.AutoMirrored.Filled.Reply,
            contentDescription = null,
            tint = TraomGold,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                if (editingPost != null) "Editing your message"
                else "Replying to ${replyingTo?.authorName.orEmpty().ifBlank { "Traveler" }}",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
            Text(
              text = editingPost?.content ?: replyingTo?.content.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = {
              if (editingPost != null) {
                postText = ""
                tagText = ""
              }
              onClearReplyOrEdit()
            },
            modifier = Modifier.size(30.dp).testTag("community_cancel_reply_edit"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = TraomTextSecondary, modifier = Modifier.size(16.dp))
          }
        }
        HorizontalDivider(color = TraomBorder)
      }

      AnimatedVisibility(visible = !isCommunityBanned && showTagEditor) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(TraomSurfaceElevated.copy(alpha = 0.55f))
              .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("Goa", "Manali", "Spiti", "Ladakh", "Haridwar", "Kerala")) { preset ->
              val selected = tagText.equals(preset, ignoreCase = true)
              Surface(
                onClick = { tagText = if (selected) "" else preset },
                color = if (selected) TraomGold else TraomSurface,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.8.dp, if (selected) TraomGold else TraomBorder),
              ) {
                Text(
                  text = "#$preset",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = if (selected) TraomOnGold else TraomTextSecondary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }
          OutlinedTextField(
            value = tagText,
            onValueChange = { tagText = autoCapitalizeFirstLetter(it.take(30)) },
            modifier = Modifier.fillMaxWidth().testTag("community_tag_input"),
            placeholder = { Text("Destination tag (optional, e.g. Spiti)", color = TraomTextSecondary) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = RoundedCornerShape(12.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TraomSurface,
                unfocusedContainerColor = TraomSurface,
                focusedBorderColor = TraomGold,
                unfocusedBorderColor = TraomBorder,
                focusedTextColor = TraomTextPrimary,
                unfocusedTextColor = TraomTextPrimary,
                cursorColor = TraomGold,
              ),
          )
        }
      }

      // Single compact message input row with #Tag and @Mention triggers
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = {
            showTagEditor = !showTagEditor
            if (showTagEditor) manualMentionPickerOpen = false
          },
          enabled = !isCommunityBanned,
          modifier = Modifier.size(44.dp).testTag("community_tag_toggle"),
        ) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(CircleShape)
                .background(if (showTagEditor || tagText.isNotBlank()) TraomGoldSoft else TraomSurfaceElevated)
                .border(
                  1.dp,
                  if (showTagEditor || tagText.isNotBlank()) TraomGold else TraomBorder,
                  CircleShape,
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Tag,
              contentDescription = "Add destination tag",
              tint = if (showTagEditor || tagText.isNotBlank()) TraomGold else TraomTextSecondary,
              modifier = Modifier.size(17.dp),
            )
          }
        }
        IconButton(
          onClick = {
            val next = !showMentionPanel
            manualMentionPickerOpen = next
            dismissedMentionTokenKey = if (next) null else currentMentionTokenKey
            if (next) showTagEditor = false
          },
          enabled = !isCommunityBanned,
          modifier = Modifier.size(44.dp).testTag("community_mention_toggle"),
        ) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(CircleShape)
                .background(if (showMentionPanel || activeMatchedMentions.isNotEmpty()) TraomGoldSoft else TraomSurfaceElevated)
                .border(
                  1.dp,
                  if (showMentionPanel || activeMatchedMentions.isNotEmpty()) TraomGold else TraomBorder,
                  CircleShape,
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.AlternateEmail,
              contentDescription = "Mention followed travelers",
              tint = if (showMentionPanel || activeMatchedMentions.isNotEmpty()) TraomGold else TraomTextSecondary,
              modifier = Modifier.size(17.dp),
            )
          }
        }
        Spacer(modifier = Modifier.width(4.dp))
        OutlinedTextField(
          value = postText,
          onValueChange = { next ->
            postText = autoCapitalizeFirstLetter(next)
            dismissedMentionTokenKey = null
          },
          enabled = !isCommunityBanned,
          modifier = Modifier.weight(1f).testTag("community_post_input"),
          placeholder = {
            Text(
              text =
                when {
                  isCommunityBanned ->
                    "Suspended for ${CommunityModeration.formatBanCountdown(banRemainingSeconds)}..."
                  editingPost != null -> "Edit your message..."
                  replyingTo != null -> "Write your reply..."
                  tagText.isNotBlank() -> "Message (#${tagText.trim()})..."
                  else -> "Message or @mention..."
                },
              color = if (isCommunityBanned) TraomError.copy(alpha = 0.85f) else TraomTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          maxLines = 3,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
          shape = RoundedCornerShape(16.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = TraomSurfaceElevated,
              unfocusedContainerColor = TraomSurfaceElevated,
              disabledContainerColor = TraomSurfaceElevated.copy(alpha = 0.55f),
              focusedBorderColor = TraomGold,
              unfocusedBorderColor = TraomBorder,
              disabledBorderColor = TraomError.copy(alpha = 0.4f),
              focusedTextColor = TraomTextPrimary,
              unfocusedTextColor = TraomTextPrimary,
              disabledTextColor = TraomTextSecondary,
              cursorColor = TraomGold,
            ),
        )
        Spacer(modifier = Modifier.width(6.dp))
        val canSend = !isCommunityBanned && postText.trim().isNotEmpty()
        IconButton(
          onClick = {
            val trimmed = postText.trim()
            if (!isCommunityBanned && trimmed.isNotEmpty()) {
              val editTarget = editingPost
              val resolvedTag = tagText.trim().ifBlank { "TravelTip" }
              val matched = extractMatchedCommunityMentions(trimmed, mentionableUsers)
              val mentionIds = matched.map { it.uid }
              val mentionNames = matched.map { it.name }
              if (editTarget != null) {
                onEditPost(editTarget.id, resolvedTag, trimmed, mentionIds, mentionNames)
                tagText = ""
                showTagEditor = false
              } else {
                val replyTarget = replyingTo
                onPublishPost(
                  currentUserName,
                  resolvedTag,
                  trimmed,
                  replyTarget?.id.orEmpty(),
                  replyTarget?.authorName.orEmpty(),
                  replyTarget?.content.orEmpty(),
                  mentionIds,
                  mentionNames,
                )
              }
              postText = ""
              manualMentionPickerOpen = false
              dismissedMentionTokenKey = null
            }
          },
          enabled = canSend,
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(
                when {
                  isCommunityBanned -> TraomError.copy(alpha = 0.2f)
                  canSend -> TraomGold
                  else -> TraomSurfaceElevated
                }
              )
              .testTag("community_post_send"),
        ) {
          Icon(
            imageVector =
              when {
                isCommunityBanned -> Icons.Filled.Block
                editingPost != null -> Icons.Filled.Check
                else -> Icons.AutoMirrored.Filled.Send
              },
            contentDescription =
              when {
                isCommunityBanned -> "Community chat suspended"
                editingPost != null -> "Save Edited Message"
                else -> "Send Message"
              },
            tint =
              when {
                isCommunityBanned -> TraomError
                canSend -> TraomOnGold
                else -> TraomTextSecondary
              },
          )
        }
      }
    }
  }
}
