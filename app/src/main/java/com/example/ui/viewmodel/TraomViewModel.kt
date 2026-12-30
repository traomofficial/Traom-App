package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firestore.unwrapFirestoreMessage
import com.example.data.model.AppReleaseConfig
import com.example.data.model.BudgetEstimate
import com.example.data.model.CommunityPost
import com.example.data.model.DirectChatMessage
import com.example.data.model.DirectChatThread
import com.example.data.model.PendingTripInvite
import com.example.data.model.SavedItinerary
import com.example.data.model.TravelStory
import com.example.data.model.TravelerBadge
import com.example.data.model.Trip
import com.example.data.model.TripInvite
import com.example.data.model.UserFeedback
import com.example.data.model.UserFollow
import com.example.data.model.UserProfile
import com.example.data.model.buildDirectChatId
import com.example.data.model.filterUnblockedCommunityPosts
import com.example.data.model.filterUnblockedTravelStories
import com.example.data.model.isCurrentlyActive
import com.example.data.model.isPendingRequest
import com.example.data.model.resolvePublicActorName
import com.example.data.repository.CommunityFeedSnapshot
import com.example.data.repository.TraomRepository
import com.example.util.CommunityModeration
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

interface CommunityBanStore {
  fun getBanUntilMillis(uid: String): Long

  fun setBanUntilMillis(uid: String, untilMillis: Long)

  object NoOp : CommunityBanStore {
    override fun getBanUntilMillis(uid: String): Long = 0L

    override fun setBanUntilMillis(uid: String, untilMillis: Long) = Unit
  }
}

data class CommunityModerationNotice(
  val deletedAtMillis: Long,
  val banUntilMillis: Long,
  val messagePreview: String,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

class TraomViewModel(
  private val repository: TraomRepository,
  val currentUserId: String,
  initialName: String,
  initialEmail: String,
  private val banStore: CommunityBanStore = CommunityBanStore.NoOp,
) : ViewModel() {

  private val userEmail: String = initialEmail

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val events = _events.asSharedFlow()

  private val _isCreatingTrip = MutableStateFlow(false)
  val isCreatingTrip: StateFlow<Boolean> = _isCreatingTrip.asStateFlow()

  private val _localBanUntilMillis = MutableStateFlow(0L)
  private val _lastModerationNotice = MutableStateFlow<CommunityModerationNotice?>(null)
  val lastModerationNotice: StateFlow<CommunityModerationNotice?> = _lastModerationNotice.asStateFlow()
  private val autoDeletedPostIds: MutableSet<String> = ConcurrentHashMap.newKeySet()
  private val autoDeletedStoryIds: MutableSet<String> = ConcurrentHashMap.newKeySet()
  private val attemptedBackfillUids: MutableSet<String> = ConcurrentHashMap.newKeySet()
  private val attemptedHydrateUids: MutableSet<String> = ConcurrentHashMap.newKeySet()
  @Volatile private var isSyncingMyTraomId: Boolean = false
  @Volatile private var lastDirectoryRefreshMillis: Long = 0L
  private val _localAssignedTraomId = MutableStateFlow("")
  private val _travelerDirectoryCache = MutableStateFlow<Map<String, TravelerBadge>>(emptyMap())

  val userProfile: StateFlow<UiState<UserProfile?>> =
    combine(
      repository.observeUserProfile(currentUserId),
      _localAssignedTraomId,
    ) { profile, localTraomId ->
      val merged =
        if (profile != null && profile.traomId.isBlank() && localTraomId.isNotBlank()) {
          profile.copy(traomId = localTraomId)
        } else {
          profile
        }
      UiState.Success(merged) as UiState<UserProfile?>
    }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing profile", firestoreError ?: error)
        emit(UiState.Error(unwrapFirestoreMessage(error, "Failed to load profile")))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val blockedUids: StateFlow<List<String>> =
    userProfile
      .map { state -> (state as? UiState.Success)?.data?.blockedUids.orEmpty().distinct() }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val communityBanUntilMillis: StateFlow<Long> =
    combine(userProfile, _localBanUntilMillis) { profileState, localBan ->
        val remoteBan = (profileState as? UiState.Success)?.data?.communityBanUntilMillis ?: 0L
        val now = System.currentTimeMillis()
        val effective = maxOf(localBan, remoteBan)
        if (effective > now) {
          if (remoteBan > localBan) {
            banStore.setBanUntilMillis(currentUserId, remoteBan)
          }
          effective
        } else {
          0L
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = _localBanUntilMillis.value.takeIf { it > System.currentTimeMillis() } ?: 0L,
      )

  val trips: StateFlow<UiState<List<Trip>>> =
    repository
      .observeUserTrips(currentUserId)
      .map<List<Trip>, UiState<List<Trip>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing trips", firestoreError ?: error)
        emit(UiState.Error(unwrapFirestoreMessage(error, "Failed to load trips")))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val myTravelerBadge: StateFlow<TravelerBadge?> =
    repository
      .observeMyTravelerBadge(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing own traveler badge", firestoreError ?: error)
        emit(null)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null,
      )

  val isDiscoverableInSearch: StateFlow<Boolean> =
    myTravelerBadge
      .map { badge -> badge?.discoverable ?: !com.example.data.model.isAppOwnerEmail(userEmail) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = !com.example.data.model.isAppOwnerEmail(userEmail),
      )

  val discoverableTravelers: StateFlow<List<TravelerBadge>> =
    combine(
      _travelerDirectoryCache,
      myTravelerBadge,
    ) { cachedMap, selfBadge ->
      val merged = LinkedHashMap<String, TravelerBadge>(cachedMap.size + 1)
      merged.putAll(cachedMap)
      if (selfBadge != null) {
        val selfUid = selfBadge.uid.ifBlank { selfBadge.id }.ifBlank { currentUserId }.trim()
        if (selfUid.isNotEmpty() && selfBadge.discoverable) {
          merged[selfUid] = selfBadge.copy(id = selfUid, uid = selfUid)
        } else if (selfUid.isNotEmpty() && !selfBadge.discoverable) {
          merged.remove(selfUid)
        }
      }
      merged.values.sortedBy { it.name.lowercase() }
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  private val rawIncomingFollows: StateFlow<List<UserFollow>> =
    repository
      .observeMyFollowers(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing followers", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  private val rawOutgoingFollows: StateFlow<List<UserFollow>> =
    repository
      .observeMyFollowing(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing following", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val myFollowers: StateFlow<List<UserFollow>> =
    rawIncomingFollows
      .map { list -> list.filter { !it.isPendingRequest() } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val pendingFollowRequests: StateFlow<List<UserFollow>> =
    rawIncomingFollows
      .map { list -> list.filter { it.isPendingRequest() } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val myFollowing: StateFlow<List<UserFollow>> =
    rawOutgoingFollows
      .map { list -> list.filter { !it.isPendingRequest() } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val sentFollowRequests: StateFlow<List<UserFollow>> =
    rawOutgoingFollows
      .map { list -> list.filter { it.isPendingRequest() } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val followerUids: StateFlow<Set<String>> =
    myFollowers
      .map { edges -> edges.mapNotNull { it.followerUid.trim().takeIf { id -> id.isNotEmpty() } }.toSet() }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptySet(),
      )

  val followingUids: StateFlow<Set<String>> =
    myFollowing
      .map { edges -> edges.mapNotNull { it.followingUid.trim().takeIf { id -> id.isNotEmpty() } }.toSet() }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptySet(),
      )

  val requestedFollowingUids: StateFlow<Set<String>> =
    sentFollowRequests
      .map { edges -> edges.mapNotNull { it.followingUid.trim().takeIf { id -> id.isNotEmpty() } }.toSet() }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptySet(),
      )

  val pendingFollowerUids: StateFlow<Set<String>> =
    pendingFollowRequests
      .map { edges -> edges.mapNotNull { it.followerUid.trim().takeIf { id -> id.isNotEmpty() } }.toSet() }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptySet(),
      )

  val mutualFollowerUids: StateFlow<Set<String>> =
    combine(followerUids, followingUids) { followers, following ->
      followers.intersect(following)
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptySet(),
      )

  val allDirectChats: StateFlow<List<DirectChatThread>> =
    combine(
      repository.social.observeDirectChats(currentUserId).catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing direct chats", firestoreError ?: error)
        emit(emptyList())
      },
      blockedUids,
    ) { threads, blocked ->
      val blockedSet = blocked.toSet()
      threads.filter { thread ->
        val peer = thread.participantUids.firstOrNull { it != currentUserId }.orEmpty()
        peer.isNotEmpty() && peer !in blockedSet
      }
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val directChats: StateFlow<List<DirectChatThread>> =
    allDirectChats
      .map { threads -> threads.filterNot { currentUserId in it.hiddenForUids } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val unreadDirectMessageCount: StateFlow<Int> =
    directChats
      .map { threads -> threads.count { currentUserId in it.unreadByUids } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = 0,
      )

  val appReleaseConfig: StateFlow<AppReleaseConfig?> =
    repository
      .observeAppReleaseConfig(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing app release config", firestoreError ?: error)
        emit(null)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null,
      )

  val budgetEstimates: StateFlow<List<BudgetEstimate>> =
    repository
      .observeBudgetEstimates(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing budget estimates", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  private val communityFeedState: StateFlow<CommunityFeedSnapshot> =
    repository
      .observeCommunityFeed(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing community posts", firestoreError ?: error)
        emit(CommunityFeedSnapshot())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CommunityFeedSnapshot(),
      )

  val communityPosts: StateFlow<List<CommunityPost>> =
    combine(communityFeedState, blockedUids) { feed, blocked ->
        filterUnblockedCommunityPosts(feed.activePosts, blocked.toSet(), currentUserId)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  private val travelStoryFeedState =
    repository
      .observeTravelStoriesFeed(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing travel stories", firestoreError ?: error)
        emit(com.example.data.repository.TravelStoryFeedSnapshot())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = com.example.data.repository.TravelStoryFeedSnapshot(),
      )

  val travelStories: StateFlow<List<TravelStory>> =
    combine(travelStoryFeedState, blockedUids) { feed, blocked ->
        filterUnblockedTravelStories(feed.activeStories, blocked.toSet(), currentUserId)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val pendingTripInvites: StateFlow<List<PendingTripInvite>> =
    repository
      .observePendingTripInvites(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing pending invites", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val publicFeedback: StateFlow<List<UserFeedback>> =
    repository
      .observePublicFeedback(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing public feedback", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val savedItineraries: StateFlow<List<SavedItinerary>> =
    repository
      .observeSavedItineraries(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing saved itineraries", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  init {
    viewModelScope.launch(Dispatchers.IO) {
      val cachedBanUntil = runCatching { banStore.getBanUntilMillis(currentUserId) }.getOrDefault(0L)
      if (cachedBanUntil > System.currentTimeMillis()) {
        _localBanUntilMillis.value = cachedBanUntil
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      // Allow MainActivity's initial window SurfaceSyncGroup transaction (1000ms budget) to finish first.
      delay(1300L)
      try {
        repository.ensureUserProfile(currentUserId, initialName, initialEmail)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Failed to sync initial profile", e)
      }
      refreshMyTraomId()
      refreshTravelerDirectory(force = true)
    }
    // Automatically hydrate traveler badges for trip crew, followers, and following at 1,000+ user scale
    viewModelScope.launch(Dispatchers.IO) {
      delay(1500L)
      combine(trips, myFollowers, myFollowing) { tripsState, followers, following ->
        val needed = LinkedHashSet<String>()
        (tripsState as? UiState.Success)?.data?.forEach { trip ->
          trip.memberUids.forEach { uid -> if (uid.isNotBlank() && uid != currentUserId) needed.add(uid) }
        }
        followers.forEach { edge -> if (edge.followerUid.isNotBlank()) needed.add(edge.followerUid) }
        following.forEach { edge -> if (edge.followingUid.isNotBlank()) needed.add(edge.followingUid) }
        needed
      }.collect { neededUids ->
        val cached = _travelerDirectoryCache.value
        val missing =
          neededUids.filter { uid ->
            uid !in cached && attemptedHydrateUids.add(uid)
          }
        if (missing.isEmpty()) return@collect
        val fetched = repository.fetchTravelersByUids(missing)
        if (fetched.isNotEmpty()) {
          mergeTravelersIntoCache(fetched)
        }
      }
    }
    // Auto-retry assigning/syncing current user's TRAOM ID if profile loads without one
    viewModelScope.launch(Dispatchers.IO) {
      delay(1650L)
      var retryCount = 0
      combine(userProfile, myTravelerBadge) { pState, badge ->
        val p = (pState as? UiState.Success)?.data
        p to badge
      }.collect { (profile, badge) ->
        if (profile == null) return@collect
        if (com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) return@collect
        val userHasId = com.example.data.model.isValidTraomId(profile.traomId)
        val badgeHasId = badge == null || com.example.data.model.isValidTraomId(badge.traomId)
        if ((!userHasId || !badgeHasId) && retryCount < 3) {
          retryCount++
          if (retryCount > 1) kotlinx.coroutines.delay(2_000L * retryCount)
          if (com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) return@collect
          runCatching { repository.ensureTraomIdAssigned(currentUserId) }
            .onSuccess { assigned ->
              if (assigned.isNotBlank()) _localAssignedTraomId.value = assigned
            }
            .onFailure { err ->
              if (err is CancellationException) throw err
              com.example.data.firestore.FirestoreQuotaGuard.recordIfQuotaExhausted(err)
              Log.w(TAG, "Retry #$retryCount assigning TRAOM ID failed", err)
            }
        }
      }
    }
    // App Owner automatically backfills sequential TRAOM IDs (capped at 10 per session for 1,000-user safety)
    if (com.example.data.model.isAppOwnerEmail(userEmail)) {
      viewModelScope.launch(Dispatchers.IO) {
        delay(1800L)
        var sessionBackfilled = 0
        discoverableTravelers.collect { travelersList ->
          if (sessionBackfilled >= 10) return@collect
          if (com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) return@collect
          val missing =
            travelersList
              .filter { badge ->
                val targetUid = badge.uid.ifBlank { badge.id }.trim()
                targetUid.isNotEmpty() &&
                  targetUid != currentUserId &&
                  !com.example.data.model.isValidTraomId(badge.traomId) &&
                  targetUid !in attemptedBackfillUids
              }
              .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
              .take(10 - sessionBackfilled)
          if (missing.isEmpty()) return@collect
          runCatching { repository.ensureTraomIdAssigned(currentUserId) }
            .onSuccess { assigned ->
              if (assigned.isNotBlank()) _localAssignedTraomId.value = assigned
            }
            .onFailure { err ->
              if (err is CancellationException) throw err
              if (com.example.data.firestore.FirestoreQuotaGuard.recordIfQuotaExhausted(err)) {
                return@collect
              }
            }
          for (badge in missing) {
            if (com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) break
            val targetUid = badge.uid.ifBlank { badge.id }.trim()
            if (!attemptedBackfillUids.add(targetUid)) continue
            runCatching { repository.backfillTraomIdForExistingTraveler(targetUid) }
              .onSuccess { sessionBackfilled++ }
              .onFailure { err ->
                if (err is CancellationException) throw err
                if (com.example.data.firestore.FirestoreQuotaGuard.recordIfQuotaExhausted(err)) {
                  attemptedBackfillUids.remove(targetUid)
                  return@collect
                }
                Log.w(TAG, "Failed backfilling TRAOM ID for $targetUid", err)
              }
          }
        }
      }
    }
    viewModelScope.launch(Dispatchers.Default) {
      delay(1850L)
      communityFeedState.collect { feed ->
        if (com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) return@collect
        val abusiveOwnPosts =
          feed.activePosts.filter { post ->
            post.authorId == currentUserId &&
              post.id !in autoDeletedPostIds &&
              CommunityModeration.inspect(post.destinationTag, post.content).isAbusive
          }
        for (post in abusiveOwnPosts) {
          if (com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) break
          autoDeletedPostIds.add(post.id)
          repository.deleteCommunityPost(post.id)
          applyCommunityBan(post.content, emitEvent = false)
        }

        val expiredToPurge =
          feed.expiredPostIds.filter { id -> id !in autoDeletedPostIds }
        if (expiredToPurge.isNotEmpty() && !com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) {
          autoDeletedPostIds.addAll(expiredToPurge)
          repository.purgeExpiredCommunityPosts(expiredToPurge).onFailure {
            autoDeletedPostIds.removeAll(expiredToPurge.toSet())
          }
        }
      }
    }
    viewModelScope.launch(Dispatchers.Default) {
      delay(2000L)
      travelStoryFeedState.collect { storyFeed ->
        if (com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) return@collect
        val expiredOwn =
          storyFeed.expiredOwnStoryIds.filter { id -> id !in autoDeletedStoryIds }
        for (storyId in expiredOwn) {
          if (com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) break
          autoDeletedStoryIds.add(storyId)
          repository.deleteTravelStory(storyId).onFailure {
            autoDeletedStoryIds.remove(storyId)
          }
        }
      }
    }
  }

  fun refreshMyTraomId(userInitiated: Boolean = false) {
    if (isSyncingMyTraomId) return
    isSyncingMyTraomId = true
    viewModelScope.launch(Dispatchers.IO) {
      try {
        val assigned = repository.ensureTraomIdAssigned(currentUserId)
        if (assigned.isNotBlank()) {
          _localAssignedTraomId.value = assigned
          if (userInitiated) {
            _events.emit("Your TRAOM ID is $assigned")
          }
        } else if (userInitiated) {
          _events.emit("Could not assign TRAOM ID yet — please check connection and tap again.")
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Failed to assign TRAOM ID", e)
        if (userInitiated) {
          _events.emit(unwrapFirestoreMessage(e, "TRAOM ID sync failed"))
        }
      } finally {
        isSyncingMyTraomId = false
      }
    }
  }

  private fun mergeTravelersIntoCache(badges: List<TravelerBadge>) {
    if (badges.isEmpty()) return
    val updated = LinkedHashMap<String, TravelerBadge>(_travelerDirectoryCache.value)
    badges.forEach { badge ->
      val uid = badge.uid.ifBlank { badge.id }.trim()
      if (uid.isNotEmpty()) {
        updated[uid] = badge.copy(id = uid, uid = uid)
      }
    }
    _travelerDirectoryCache.value = updated
  }

  fun refreshTravelerDirectory(force: Boolean = false) {
    val now = System.currentTimeMillis()
    if (!force && lastDirectoryRefreshMillis > 0L && (now - lastDirectoryRefreshMillis) < 300_000L) {
      return
    }
    lastDirectoryRefreshMillis = now
    viewModelScope.launch(Dispatchers.IO) {
      val fetched = repository.fetchDiscoverableTravelers(limit = 60L)
      if (fetched.isNotEmpty()) {
        mergeTravelersIntoCache(fetched)
      }
    }
  }

  fun searchTravelerByIdOnServer(rawQuery: String) {
    val normalized = com.example.data.model.normalizeTraomIdQuery(rawQuery) ?: return
    val alreadyLoaded =
      _travelerDirectoryCache.value.values.any {
        it.traomId.equals(normalized, ignoreCase = true)
      }
    if (alreadyLoaded) return
    viewModelScope.launch(Dispatchers.IO) {
      val found = repository.findTravelerByTraomId(normalized)
      if (found != null) {
        mergeTravelersIntoCache(listOf(found))
      }
    }
  }

  fun createTrip(
    name: String,
    destination: String,
    startDate: String,
    endDate: String,
    tripType: String,
    currency: String,
    coverKey: String,
    selectedMemberUids: List<String>,
    shareLiveLocation: Boolean,
    adminOnlyChat: Boolean,
    estimatedBudget: Double,
    photoBase64: String = "",
    creatorName: String = "",
    pinnedItinerarySteps: List<String> = emptyList(),
    onCreated: (String) -> Unit,
    onError: (String) -> Unit = {},
  ) {
    if (_isCreatingTrip.value) return
    val dateError = com.example.data.model.validateNewTripDates(startDate, endDate)
    if (dateError != null) {
      _events.tryEmit(dateError)
      onError(dateError)
      return
    }
    _isCreatingTrip.value = true
    viewModelScope.launch {
      try {
        val nameLookup =
          discoverableTravelers.value
            .mapNotNull { traveler ->
              val resolvedUid = traveler.uid.ifBlank { traveler.id }.trim()
              if (resolvedUid.isEmpty()) null else resolvedUid to traveler.name
            }
            .toMap()
        val resolvedCreatorName =
          resolvePublicActorName(
            email = userEmail,
            rawName = creatorName.ifBlank { (userProfile.value as? UiState.Success)?.data?.name ?: "Trip Organizer" },
            fallback = "Trip Organizer",
          )
        repository
          .createTripWithDetails(
            name = name,
            destination = destination,
            startDate = startDate,
            endDate = endDate,
            tripType = tripType,
            currency = currency,
            coverKey = coverKey,
            selectedMemberUids = selectedMemberUids,
            shareLiveLocation = shareLiveLocation,
            adminOnlyChat = adminOnlyChat,
            estimatedBudget = estimatedBudget,
            photoBase64 = photoBase64,
            creatorName = resolvedCreatorName,
            recipientNames = nameLookup,
            pinnedItinerarySteps = pinnedItinerarySteps,
          )
          .onSuccess { result ->
            val msg =
              when {
                result.sentInviteCount > 0 && result.failedInviteCount == 0 ->
                  "Group created! ${result.sentInviteCount} invite${if (result.sentInviteCount == 1) "" else "s"} sent (awaiting Accept/Decline)"
                result.sentInviteCount > 0 && result.failedInviteCount > 0 ->
                  "Group created! ${result.sentInviteCount} invite(s) sent, ${result.failedInviteCount} failed — retry from Crew"
                result.failedInviteCount > 0 ->
                  "Group created, but invites couldn't be sent — tap Crew to retry"
                else -> "Group trip created"
              }
            _events.tryEmit(msg)
            onCreated(result.tripId)
          }
          .onFailure { error ->
            val msg = unwrapFirestoreMessage(error, "Could not create trip")
            _events.tryEmit(msg)
            onError(msg)
          }
      } finally {
        _isCreatingTrip.value = false
      }
    }
  }

  fun markTripCompleted(trip: Trip, onCompleted: () -> Unit = {}) {
    viewModelScope.launch {
      repository
        .markTripCompleted(trip.id)
        .onSuccess {
          _events.tryEmit("\"${trip.name}\" marked as completed")
          onCompleted()
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not complete trip"))
        }
    }
  }

  fun extendTripEndDate(trip: Trip, newEndDate: String, onUpdated: () -> Unit = {}) {
    val validationError =
      com.example.data.model.validateEditedTripDates(
        originalStartDate = trip.startDate,
        originalEndDate = trip.endDate,
        newStartDate = trip.startDate,
        newEndDate = newEndDate,
      )
    if (validationError != null) {
      _events.tryEmit(validationError)
      return
    }
    viewModelScope.launch {
      repository
        .updateTripDetails(
          tripId = trip.id,
          name = trip.name,
          destination = trip.destination,
          startDate = trip.startDate,
          endDate = newEndDate,
          estimatedBudget = trip.estimatedBudget,
        )
        .onSuccess {
          _events.tryEmit("Trip dates extended to $newEndDate")
          onUpdated()
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not extend trip dates"))
        }
    }
  }

  fun deleteTrip(trip: Trip, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      repository
        .deleteTrip(trip)
        .onSuccess {
          _events.tryEmit("Group \"${trip.name}\" deleted")
          onDeleted()
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete group"))
        }
    }
  }

  fun updateProfile(
    name: String,
    phone: String,
    age: String,
    gender: String,
    status: String,
    photoBase64: String? = null,
    upiId: String = "",
    emergencyContact: String = "",
    travelStyles: List<String> = emptyList(),
    onSaved: () -> Unit = {},
  ) {
    viewModelScope.launch {
      repository
        .updateProfile(
          uid = currentUserId,
          name = name,
          phone = phone,
          age = age,
          gender = gender,
          status = status,
          photoBase64 = photoBase64,
          upiId = upiId,
          emergencyContact = emergencyContact,
          travelStyles = travelStyles,
        )
        .onSuccess {
          _events.tryEmit("Profile saved successfully!")
          onSaved()
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update profile"))
        }
    }
  }

  fun updateCoverPhoto(
    coverPhotoBase64: String,
    onSaved: () -> Unit = {},
  ) {
    viewModelScope.launch {
      repository
        .updateCoverPhoto(
          uid = currentUserId,
          coverPhotoBase64 = coverPhotoBase64,
        )
        .onSuccess {
          val msg = if (coverPhotoBase64.isBlank()) "Cover photo removed" else "Profile cover photo updated!"
          _events.tryEmit(msg)
          onSaved()
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update cover photo"))
        }
    }
  }

  fun setFeaturedDestinationPhoto(placeName: String, photoUrl: String) {
    viewModelScope.launch {
      repository
        .setFeaturedDestinationPhoto(currentUserId, placeName, photoUrl)
        .onSuccess { _events.tryEmit("$placeName photo added to your Profile!") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not save featured photo"))
        }
    }
  }

  fun clearFeaturedDestination() {
    viewModelScope.launch {
      repository
        .clearFeaturedDestination(currentUserId)
        .onSuccess { _events.tryEmit("Removed saved place from your Profile") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not remove saved place"))
        }
    }
  }

  fun saveDestinationItinerary(
    placeId: String,
    placeName: String,
    region: String,
    bestSeason: String,
    budgetHint: String,
    highlight: String,
    coverKey: String,
    photoUrl: String,
    itinerarySteps: List<String>,
    onComplete: (success: Boolean, message: String) -> Unit = { _, _ -> },
  ) {
    viewModelScope.launch {
      repository
        .saveDestinationItinerary(
          placeId = placeId,
          placeName = placeName,
          region = region,
          bestSeason = bestSeason,
          budgetHint = budgetHint,
          highlight = highlight,
          coverKey = coverKey,
          photoUrl = photoUrl,
          itinerarySteps = itinerarySteps,
        )
        .onSuccess {
          val okMsg =
            if (itinerarySteps.isEmpty()) "$placeName saved to Profile!"
            else "$placeName (${itinerarySteps.size}D itinerary) saved to Profile!"
          _events.tryEmit(okMsg)
          onComplete(true, okMsg)
        }
        .onFailure { error ->
          val errMsg = unwrapFirestoreMessage(error, "Could not save itinerary to Profile")
          _events.tryEmit(errMsg)
          onComplete(false, errMsg)
        }
    }
  }

  fun removeSavedItinerary(
    itineraryId: String,
    placeName: String = "Itinerary",
    onComplete: (success: Boolean, message: String) -> Unit = { _, _ -> },
  ) {
    viewModelScope.launch {
      repository
        .removeSavedItinerary(itineraryId)
        .onSuccess {
          val currentFeatured = (userProfile.value as? UiState.Success)?.data?.featuredDestination.orEmpty()
          if (
            placeName.isNotBlank() &&
              (currentFeatured.equals(placeName, ignoreCase = true) ||
                currentFeatured.startsWith("$placeName •", ignoreCase = true))
          ) {
            repository.clearFeaturedDestination(currentUserId)
          }
          val okMsg = "Removed $placeName from your Profile"
          _events.tryEmit(okMsg)
          onComplete(true, okMsg)
        }
        .onFailure { error ->
          val errMsg = unwrapFirestoreMessage(error, "Could not remove itinerary from Profile")
          _events.tryEmit(errMsg)
          onComplete(false, errMsg)
        }
    }
  }

  fun pinItineraryToTrip(
    tripId: String,
    tripName: String,
    steps: List<String>,
    onComplete: (Boolean) -> Unit = {},
  ) {
    val cleaned = steps.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
    if (tripId.isBlank() || cleaned.isEmpty()) {
      onComplete(false)
      return
    }
    viewModelScope.launch {
      repository
        .updateTripPinnedItinerary(tripId, cleaned)
        .onSuccess {
          val label = tripName.trim().ifBlank { "your trip" }
          _events.tryEmit("Itinerary pinned to $label!")
          onComplete(true)
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not pin itinerary to trip"))
          onComplete(false)
        }
    }
  }

  private var presenceJob: Job? = null
  private var lastOnlinePingMillis: Long = 0L
  private var lastWrittenPresenceOnline: Boolean? = null

  fun ensureCloudConnection() {
    viewModelScope.launch {
      repository.ensureNetworkEnabled()
    }
  }

  fun setPresence(isOnline: Boolean, force: Boolean = false) {
    if (com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) return
    val now = System.currentTimeMillis()
    if (isOnline && !force && lastWrittenPresenceOnline == true && (now - lastOnlinePingMillis) < 480_000L) {
      return
    }
    if (!isOnline && !force && lastWrittenPresenceOnline == false) {
      return
    }
    presenceJob?.cancel()
    presenceJob =
      viewModelScope.launch {
        if (!isOnline && !force) {
          // Avoid flipping offline on brief system dialogs, photo pickers, or quick app switches
          delay(4_000L)
        }
        if (com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) return@launch
        val result = repository.updateTravelerPresence(currentUserId, isOnline)
        if (result.isSuccess) {
          lastWrittenPresenceOnline = isOnline
          if (isOnline) {
            lastOnlinePingMillis = System.currentTimeMillis()
          } else {
            lastOnlinePingMillis = 0L
          }
        }
      }
  }

  fun previewInviteCode(
    code: String,
    onResult: (Result<TripInvite>) -> Unit,
  ) {
    viewModelScope.launch {
      onResult(repository.fetchTripInvitePreview(code))
    }
  }

  fun acceptTripInvitation(invite: PendingTripInvite, onAccepted: (String) -> Unit = {}) {
    viewModelScope.launch {
      repository
        .acceptTripInvitation(invite)
        .onSuccess { tripId ->
          _events.tryEmit("Accepted & joined ${invite.tripName}!")
          onAccepted(tripId)
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not accept invitation"))
        }
    }
  }

  fun declineTripInvitation(invite: PendingTripInvite) {
    viewModelScope.launch {
      repository
        .declineTripInvitation(invite)
        .onSuccess { _events.tryEmit("Invitation declined safely") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not decline invitation"))
        }
    }
  }

  fun joinTripByCode(code: String, onJoined: (String) -> Unit) {
    viewModelScope.launch {
      repository
        .joinTripByInviteCode(code)
        .onSuccess { tripId ->
          _events.tryEmit("Joined trip crew!")
          onJoined(tripId)
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Invalid or expired invite code"))
        }
    }
  }

  fun saveBudgetEstimate(
    title: String,
    destination: String,
    days: Int,
    travelersCount: Int,
    transportCost: Double,
    stayPerNight: Double,
    foodPerDay: Double,
    activitiesCost: Double,
    bufferPercent: Int,
    currency: String,
  ) {
    viewModelScope.launch {
      repository
        .saveBudgetEstimate(
          title = title,
          destination = destination,
          days = days,
          travelersCount = travelersCount,
          transportCost = transportCost,
          stayPerNight = stayPerNight,
          foodPerDay = foodPerDay,
          activitiesCost = activitiesCost,
          bufferPercent = bufferPercent,
          currency = currency,
        )
        .onSuccess { _events.tryEmit("Budget estimate saved") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not save estimate"))
        }
    }
  }

  fun deleteBudgetEstimate(estimateId: String) {
    viewModelScope.launch {
      repository
        .deleteBudgetEstimate(estimateId)
        .onSuccess { _events.tryEmit("Estimate removed") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not remove estimate"))
        }
    }
  }

  private fun currentEffectiveBanUntil(): Long {
    val remoteBan = (userProfile.value as? UiState.Success)?.data?.communityBanUntilMillis ?: 0L
    return maxOf(_localBanUntilMillis.value, remoteBan)
  }

  private suspend fun applyCommunityBan(offendingText: String, emitEvent: Boolean = true) {
    val now = System.currentTimeMillis()
    val banUntil = maxOf(currentEffectiveBanUntil(), now + CommunityModeration.COMMUNITY_BAN_DURATION_MS)
    _localBanUntilMillis.value = banUntil
    banStore.setBanUntilMillis(currentUserId, banUntil)
    _lastModerationNotice.value =
      CommunityModerationNotice(
        deletedAtMillis = now,
        banUntilMillis = banUntil,
        messagePreview = offendingText.trim().take(48),
      )
    repository.setCommunityChatBan(currentUserId, banUntil)
    if (emitEvent) {
      _events.tryEmit("Abusive language detected. Message deleted automatically & 2-min chat ban applied.")
    }
  }

  private fun filterAllowedCommunityMentions(
    mentionedUserIds: List<String>,
    mentionedUserNames: List<String>,
  ): Pair<List<String>, List<String>> {
    val allowedUids = followerUids.value + followingUids.value
    val paired =
      mentionedUserIds
        .mapIndexedNotNull { idx, rawUid ->
          val cleanUid = rawUid.trim()
          if (cleanUid.isBlank() || cleanUid == currentUserId || cleanUid !in allowedUids) {
            return@mapIndexedNotNull null
          }
          val cleanName =
            mentionedUserNames.getOrNull(idx)?.trim()?.take(40).orEmpty().ifBlank { "Traveler" }
          cleanUid to cleanName
        }
        .distinctBy { it.first }
        .take(10)
    return paired.map { it.first } to paired.map { it.second }
  }

  fun publishCommunityPost(
    authorName: String,
    tag: String,
    content: String,
    replyToId: String = "",
    replyToAuthorName: String = "",
    replyToContent: String = "",
    mentionedUserIds: List<String> = emptyList(),
    mentionedUserNames: List<String> = emptyList(),
  ) {
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      val activeBanUntil = currentEffectiveBanUntil()
      if (activeBanUntil > now) {
        val remSec = ((activeBanUntil - now) + 999L) / 1000L
        _events.tryEmit(
          "Community Chat suspended for ${CommunityModeration.formatBanCountdown(remSec)}."
        )
        return@launch
      }

      val moderation = CommunityModeration.inspect(tag, content)
      if (moderation.isAbusive) {
        // Delete any abusive posts authored by this user immediately and enforce 2-minute ban
        communityPosts.value
          .filter {
            it.authorId == currentUserId &&
              CommunityModeration.inspect(it.destinationTag, it.content).isAbusive
          }
          .forEach { offending ->
            autoDeletedPostIds.add(offending.id)
            repository.deleteCommunityPost(offending.id)
          }
        applyCommunityBan(content)
        return@launch
      }

      val (safeMentionIds, safeMentionNames) =
        filterAllowedCommunityMentions(mentionedUserIds, mentionedUserNames)

      repository
        .publishCommunityPost(
          authorName = authorName,
          destinationTag = tag,
          content = content,
          replyToId = replyToId,
          replyToAuthorName = replyToAuthorName,
          replyToContent = replyToContent,
          mentionedUserIds = safeMentionIds,
          mentionedUserNames = safeMentionNames,
        )
        .onSuccess {
          _events.tryEmit(
            if (replyToId.isNotBlank()) "Reply posted (auto-deletes in 24h)"
            else "Tip posted (auto-deletes in 24h)"
          )
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not post tip"))
        }
    }
  }

  fun editCommunityPost(
    postId: String,
    tag: String,
    newContent: String,
    mentionedUserIds: List<String> = emptyList(),
    mentionedUserNames: List<String> = emptyList(),
  ) {
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      val activeBanUntil = currentEffectiveBanUntil()
      if (activeBanUntil > now) {
        val remSec = ((activeBanUntil - now) + 999L) / 1000L
        _events.tryEmit(
          "Community Chat suspended for ${CommunityModeration.formatBanCountdown(remSec)}."
        )
        return@launch
      }

      val moderation = CommunityModeration.inspect(tag, newContent)
      if (moderation.isAbusive) {
        autoDeletedPostIds.add(postId)
        repository.deleteCommunityPost(postId)
        applyCommunityBan(newContent)
        return@launch
      }

      val (safeMentionIds, safeMentionNames) =
        filterAllowedCommunityMentions(mentionedUserIds, mentionedUserNames)

      repository
        .editCommunityPost(
          postId = postId,
          destinationTag = tag,
          newContent = newContent,
          mentionedUserIds = safeMentionIds,
          mentionedUserNames = safeMentionNames,
        )
        .onSuccess { _events.tryEmit("Community message updated") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not edit message"))
        }
    }
  }

  fun markCommunityPostsSeen(posts: List<CommunityPost>, viewerName: String) {
    viewModelScope.launch {
      repository.markCommunityPostsSeen(posts, viewerName)
    }
  }

  fun deleteCommunityPost(postId: String) {
    viewModelScope.launch {
      repository
        .deleteCommunityPost(postId)
        .onSuccess { _events.tryEmit("Message deleted") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete message"))
        }
    }
  }

  fun deleteCommunityPostsBatch(postIds: List<String>) {
    if (postIds.isEmpty()) return
    viewModelScope.launch {
      repository
        .deleteCommunityPostsBatch(postIds)
        .onSuccess { count ->
          _events.tryEmit(
            if (count == 1) "1 message deleted" else "$count messages deleted"
          )
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete selected messages"))
        }
    }
  }

  fun purgeExpiredCommunityPosts(postIds: List<String>) {
    val unqueued = postIds.filter { it.isNotBlank() && it !in autoDeletedPostIds }
    if (unqueued.isEmpty()) return
    autoDeletedPostIds.addAll(unqueued)
    viewModelScope.launch(Dispatchers.IO) {
      repository.purgeExpiredCommunityPosts(unqueued).onFailure {
        autoDeletedPostIds.removeAll(unqueued.toSet())
      }
    }
  }

  fun publishTravelStory(
    authorName: String,
    location: String,
    caption: String,
    moodTag: String,
    coverKey: String,
    photoBase64: String = "",
    musicTitle: String = "",
    musicArtist: String = "",
    mediaType: String = "photo",
    videoBase64: String = "",
    localVideoUri: String = "",
    musicUri: String = "",
    musicStyle: String = "pill",
    musicStartMs: Long = 0L,
    muteOriginalAudio: Boolean = true,
    musicLyricLine: String = "",
    musicClipDurationMs: Long = 15_000L,
    mentionedUserIds: List<String> = emptyList(),
    mentionedUserNames: List<String> = emptyList(),
  ) {
    viewModelScope.launch {
      repository
        .publishTravelStory(
          authorName = authorName,
          location = location,
          caption = caption,
          moodTag = moodTag,
          coverKey = coverKey,
          photoBase64 = photoBase64,
          musicTitle = musicTitle,
          musicArtist = musicArtist,
          mediaType = mediaType,
          videoBase64 = videoBase64,
          localVideoUri = localVideoUri,
          musicUri = musicUri,
          musicStyle = musicStyle,
          musicStartMs = musicStartMs,
          muteOriginalAudio = muteOriginalAudio,
          musicLyricLine = musicLyricLine,
          musicClipDurationMs = musicClipDurationMs,
          mentionedUserIds = mentionedUserIds,
          mentionedUserNames = mentionedUserNames,
        )
        .onSuccess {
          val label = if (mediaType == "video") "Video story" else "Story"
          val secLabel = "${(musicClipDurationMs / 1000L).coerceIn(5L, 60L)}s"
          val mentionSuffix =
            if (mentionedUserIds.isNotEmpty()) " • ${mentionedUserIds.size} mentioned" else ""
          _events.tryEmit("$label shared ($secLabel$mentionSuffix • valid 24 hours)")
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not share story"))
        }
    }
  }

  fun reshareTravelStory(
    originalStory: TravelStory,
    authorName: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      repository
        .reshareTravelStory(originalStory = originalStory, authorName = authorName)
        .onSuccess {
          _events.tryEmit("Added to your story (valid 24 hours)")
          onSuccess()
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not add story to your story"))
        }
    }
  }

  fun markStoryViewed(story: TravelStory, viewerName: String) {
    viewModelScope.launch {
      repository.markStoryViewed(story, viewerName)
    }
  }

  fun toggleStoryLike(story: TravelStory, likerName: String) {
    viewModelScope.launch {
      repository
        .toggleStoryLike(story, likerName)
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update story like"))
        }
    }
  }

  fun updateStoryMusicStyle(storyId: String, musicStyle: String) {
    viewModelScope.launch {
      repository
        .updateStoryMusicStyle(storyId, musicStyle)
        .onSuccess {
          val msg =
            if (com.example.ui.components.isHiddenStoryMusicStyle(musicStyle)) "Music sticker hidden"
            else "Music sticker visible"
          _events.tryEmit(msg)
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update story music style"))
        }
    }
  }

  fun deleteTravelStory(storyId: String) {
    viewModelScope.launch {
      repository
        .deleteTravelStory(storyId)
        .onSuccess { _events.tryEmit("Story deleted") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete story"))
        }
    }
  }

  fun submitFeedback(
    userName: String,
    rating: Int,
    category: String,
    message: String,
    onSubmitted: () -> Unit = {},
  ) {
    viewModelScope.launch {
      repository
        .submitFeedback(userName, rating, category, message, isPublic = true)
        .onSuccess {
          _events.tryEmit("Public feedback published. Thank you!")
          onSubmitted()
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not submit feedback"))
        }
    }
  }

  fun replyToFeedback(
    feedbackId: String,
    replyMessage: String,
    status: String,
    ownerName: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      repository
        .replyToFeedback(feedbackId, replyMessage, status, ownerName)
        .onSuccess {
          _events.tryEmit("Owner reply published!")
          onSuccess()
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not publish owner reply"))
        }
    }
  }

  fun deleteFeedback(feedbackId: String) {
    viewModelScope.launch {
      repository
        .deleteFeedback(feedbackId)
        .onSuccess { _events.tryEmit("Feedback removed") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete feedback"))
        }
    }
  }

  fun publishAppReleaseConfig(
    latestVersionCode: Int,
    latestVersionName: String,
    title: String,
    message: String,
    whatsNew: String,
    updateUrl: String,
    forceUpdate: Boolean,
    onComplete: (Boolean, String) -> Unit = { _, _ -> },
  ) {
    viewModelScope.launch {
      repository
        .publishAppReleaseConfig(
          latestVersionCode = latestVersionCode,
          latestVersionName = latestVersionName,
          title = title,
          message = message,
          whatsNew = whatsNew,
          updateUrl = updateUrl,
          forceUpdate = forceUpdate,
        )
        .onSuccess {
          val okMsg = "Update alert published for v${latestVersionName.trim().ifBlank { "$latestVersionCode" }}!"
          _events.tryEmit(okMsg)
          onComplete(true, okMsg)
        }
        .onFailure { error ->
          val errMsg = unwrapFirestoreMessage(error, "Could not publish app update alert")
          _events.tryEmit(errMsg)
          onComplete(false, errMsg)
        }
    }
  }

  fun clearAppReleaseNotice(onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
    viewModelScope.launch {
      repository
        .clearAppReleaseNotice()
        .onSuccess {
          val okMsg = "App update alert cleared"
          _events.tryEmit(okMsg)
          onComplete(true, okMsg)
        }
        .onFailure { error ->
          val errMsg = unwrapFirestoreMessage(error, "Could not clear app update alert")
          _events.tryEmit(errMsg)
          onComplete(false, errMsg)
        }
    }
  }

  fun blockUser(targetUid: String, targetName: String) {
    viewModelScope.launch {
      repository
        .blockUser(targetUid)
        .onSuccess {
          _events.tryEmit("Blocked $targetName. Their public posts & stories are now hidden.")
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not block user"))
        }
    }
  }

  fun unblockUser(targetUid: String, targetName: String = "traveler") {
    viewModelScope.launch {
      repository
        .unblockUser(targetUid)
        .onSuccess {
          _events.tryEmit("Unblocked $targetName")
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not unblock user"))
        }
    }
  }

  fun submitContentReport(
    targetType: String,
    targetId: String,
    targetAuthorUid: String,
    targetAuthorName: String,
    reason: String,
    details: String = "",
    targetPreview: String = "",
    alsoBlockUser: Boolean = false,
  ) {
    viewModelScope.launch {
      repository
        .submitContentReport(
          targetType = targetType,
          targetId = targetId,
          targetAuthorUid = targetAuthorUid,
          targetAuthorName = targetAuthorName,
          reason = reason,
          details = details,
          targetPreview = targetPreview,
        )
        .onSuccess {
          if (alsoBlockUser && targetAuthorUid.isNotBlank() && targetAuthorUid != currentUserId) {
            repository.blockUser(targetAuthorUid)
            _events.tryEmit("Report submitted & $targetAuthorName blocked. Thank you for keeping TRAOM safe.")
          } else {
            _events.tryEmit("Report submitted to TRAOM Safety Team. Thank you.")
          }
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not submit safety report"))
        }
    }
  }

  fun followTraveler(targetUid: String, targetName: String, myDisplayName: String) {
    val cleanTargetUid = targetUid.trim()
    if (cleanTargetUid.isEmpty() || cleanTargetUid == currentUserId) return
    val cleanName = targetName.trim().ifBlank { "Traveler" }
    viewModelScope.launch {
      repository
        .followUser(
          targetUid = cleanTargetUid,
          followerName = myDisplayName.ifBlank { "TRAOM Explorer" },
          targetName = cleanName,
        )
        .onSuccess {
          _events.tryEmit("Follow request sent to $cleanName")
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not send follow request to $cleanName"))
        }
    }
  }

  fun acceptFollowRequest(followerUid: String, followerName: String) {
    val cleanFollowerUid = followerUid.trim()
    if (cleanFollowerUid.isEmpty() || cleanFollowerUid == currentUserId) return
    val cleanName = followerName.trim().ifBlank { "Traveler" }
    viewModelScope.launch {
      repository
        .acceptFollowRequest(cleanFollowerUid)
        .onSuccess {
          _events.tryEmit("Accepted $cleanName's follow request")
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not accept follow request"))
        }
    }
  }

  fun declineFollowRequest(followerUid: String, followerName: String) {
    val cleanFollowerUid = followerUid.trim()
    if (cleanFollowerUid.isEmpty() || cleanFollowerUid == currentUserId) return
    val cleanName = followerName.trim().ifBlank { "Traveler" }
    viewModelScope.launch {
      repository
        .declineFollowRequest(cleanFollowerUid)
        .onSuccess {
          _events.tryEmit("Declined $cleanName's follow request")
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not decline follow request"))
        }
    }
  }

  fun cancelFollowRequest(targetUid: String, targetName: String) {
    val cleanTargetUid = targetUid.trim()
    if (cleanTargetUid.isEmpty() || cleanTargetUid == currentUserId) return
    val cleanName = targetName.trim().ifBlank { "Traveler" }
    viewModelScope.launch {
      repository
        .unfollowUser(cleanTargetUid)
        .onSuccess {
          _events.tryEmit("Cancelled follow request to $cleanName")
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not cancel request"))
        }
    }
  }

  fun clearMyLiveLocationRequest(tripId: String) {
    if (tripId.isBlank() || currentUserId.isBlank()) return
    viewModelScope.launch {
      repository.clearLiveLocationRequest(tripId, currentUserId)
    }
  }

  fun unfollowTraveler(targetUid: String, targetName: String) {
    val cleanTargetUid = targetUid.trim()
    if (cleanTargetUid.isEmpty() || cleanTargetUid == currentUserId) return
    val cleanName = targetName.trim().ifBlank { "Traveler" }
    viewModelScope.launch {
      repository
        .unfollowUser(cleanTargetUid)
        .onSuccess {
          _events.tryEmit("Unfollowed $cleanName")
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not unfollow $cleanName"))
        }
    }
  }

  fun removeFollower(followerUid: String, followerName: String) {
    val cleanFollowerUid = followerUid.trim()
    if (cleanFollowerUid.isEmpty() || cleanFollowerUid == currentUserId) return
    val cleanName = followerName.trim().ifBlank { "Traveler" }
    viewModelScope.launch {
      repository
        .removeFollower(cleanFollowerUid)
        .onSuccess {
          _events.tryEmit("Removed $cleanName from your followers")
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not remove follower"))
        }
    }
  }

  fun setDiscoverableInSearch(enabled: Boolean) {
    viewModelScope.launch {
      repository
        .updateDiscoverable(currentUserId, enabled)
        .onSuccess {
          val msg =
            if (enabled) "You are now discoverable in Travel Circle search"
            else "Hidden from public search — friends in your groups can still follow you"
          _events.tryEmit(msg)
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update search visibility"))
        }
    }
  }

  fun observeDirectMessagesForPeer(peerUid: String): Flow<List<DirectChatMessage>> {
    val chatId = buildDirectChatId(currentUserId, peerUid)
    return repository.social
      .observeDirectMessages(chatId, currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing direct messages for $chatId", firestoreError ?: error)
        emit(emptyList())
      }
  }

  fun sendDirectMessage(
    peerUid: String,
    peerName: String,
    myDisplayName: String,
    content: String,
    storyRefId: String = "",
    storyRefCaption: String = "",
    replyToId: String = "",
    replyToSenderName: String = "",
    replyToContent: String = "",
    onSent: () -> Unit = {},
  ) {
    val cleanPeer = peerUid.trim()
    if (cleanPeer.isEmpty() || cleanPeer == currentUserId) return
    val isMutual = cleanPeer in mutualFollowerUids.value
    val existingThread = allDirectChats.value.any { cleanPeer in it.participantUids }
    if (!isMutual && !existingThread) {
      _events.tryEmit("1-on-1 chat is only available with mutual followers")
      return
    }
    viewModelScope.launch {
      repository.social
        .sendDirectMessage(
          peerUid = cleanPeer,
          peerName = peerName,
          myName = myDisplayName.ifBlank { "Traveler" },
          content = content,
          storyRefId = storyRefId,
          storyRefCaption = storyRefCaption,
          replyToId = replyToId,
          replyToSenderName = replyToSenderName,
          replyToContent = replyToContent,
        )
        .onSuccess { onSent() }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not send private message"))
        }
    }
  }

  fun editDirectMessage(
    peerUid: String,
    messageId: String,
    newContent: String,
    affectsLatestMessage: Boolean,
  ) {
    val cleanPeer = peerUid.trim()
    val cleanMsgId = messageId.trim()
    val cleanText = newContent.trim()
    if (cleanPeer.isEmpty() || cleanMsgId.isEmpty() || cleanText.isEmpty()) return
    val chatId = buildDirectChatId(currentUserId, cleanPeer)
    viewModelScope.launch {
      repository.social
        .editDirectMessage(chatId, cleanMsgId, cleanText, affectsLatestMessage)
        .onSuccess { _events.tryEmit("Message edited") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not edit message"))
        }
    }
  }

  fun setDirectChatTyping(peerUid: String, isTyping: Boolean) {
    val cleanPeer = peerUid.trim()
    if (cleanPeer.isEmpty() || cleanPeer == currentUserId) return
    val existingThread = allDirectChats.value.any { cleanPeer in it.participantUids }
    if (!existingThread) return
    val chatId = buildDirectChatId(currentUserId, cleanPeer)
    viewModelScope.launch {
      repository.social.setDirectChatTyping(chatId, isTyping)
    }
  }

  fun markDirectChatRead(peerUid: String) {
    val cleanPeer = peerUid.trim()
    if (cleanPeer.isEmpty() || cleanPeer == currentUserId) return
    val chatId = buildDirectChatId(currentUserId, cleanPeer)
    viewModelScope.launch {
      repository.social.markDirectChatRead(chatId)
    }
  }

  fun deleteDirectMessagesForMe(peerUid: String, messageIds: List<String>) {
    val cleanPeer = peerUid.trim()
    val cleanIds = messageIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (cleanPeer.isEmpty() || cleanIds.isEmpty()) return
    val chatId = buildDirectChatId(currentUserId, cleanPeer)
    viewModelScope.launch {
      repository.social
        .deleteDirectMessagesForMe(chatId, cleanIds)
        .onSuccess {
          _events.tryEmit(
            if (cleanIds.size == 1) "Deleted message for you"
            else "Deleted ${cleanIds.size} messages for you"
          )
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete messages"))
        }
    }
  }

  fun deleteDirectMessagesForEveryone(
    peerUid: String,
    messageIds: List<String>,
    affectsLatestMessage: Boolean,
  ) {
    val cleanPeer = peerUid.trim()
    val cleanIds = messageIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (cleanPeer.isEmpty() || cleanIds.isEmpty()) return
    val chatId = buildDirectChatId(currentUserId, cleanPeer)
    viewModelScope.launch {
      repository.social
        .deleteDirectMessagesForEveryone(chatId, cleanIds, affectsLatestMessage)
        .onSuccess {
          _events.tryEmit(
            if (cleanIds.size == 1) "Deleted message for everyone"
            else "Deleted ${cleanIds.size} messages for everyone"
          )
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete for everyone"))
        }
    }
  }

  fun clearDirectChatForMe(peerUid: String) {
    val cleanPeer = peerUid.trim()
    if (cleanPeer.isEmpty() || cleanPeer == currentUserId) return
    val chatId = buildDirectChatId(currentUserId, cleanPeer)
    viewModelScope.launch {
      repository.social
        .clearDirectChatForMe(chatId)
        .onSuccess { _events.tryEmit("Chat cleared") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not clear chat"))
        }
    }
  }

  fun deleteDirectChatsForMe(
    peerUids: List<String>,
    onDeleted: () -> Unit = {},
  ) {
    val cleanPeers = peerUids.map { it.trim() }.filter { it.isNotEmpty() && it != currentUserId }.distinct()
    if (cleanPeers.isEmpty()) return
    val chatIds = cleanPeers.map { buildDirectChatId(currentUserId, it) }
    viewModelScope.launch {
      repository.social
        .deleteDirectChatsForMe(chatIds)
        .onSuccess {
          _events.tryEmit(if (chatIds.size == 1) "Chat deleted" else "${chatIds.size} chats deleted")
          onDeleted()
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete chat"))
        }
    }
  }

  fun sendStoryReaction(
    story: TravelStory,
    reactorName: String,
    emoji: String,
  ) {
    if (story.id.isBlank()) return
    viewModelScope.launch {
      repository.social
        .addStoryReaction(
          storyId = story.id,
          reactorName = reactorName.ifBlank { "Traveler" },
          emoji = emoji,
        )
        .onSuccess {
          _events.tryEmit("Reacted $emoji to ${story.authorName}'s story")
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not send reaction"))
        }
    }
  }

  fun sendStoryReply(
    story: TravelStory,
    replierName: String,
    message: String,
    onDone: (deliveredToDm: Boolean) -> Unit = {},
  ) {
    val clean = message.trim()
    if (story.id.isBlank() || clean.isEmpty()) return
    viewModelScope.launch {
      val replyRes =
        repository.social.addStoryReply(
          storyId = story.id,
          replierName = replierName.ifBlank { "Traveler" },
          message = clean,
        )
      if (replyRes.isFailure) {
        _events.tryEmit(unwrapFirestoreMessage(replyRes.exceptionOrNull()!!, "Could not send reply"))
        onDone(false)
        return@launch
      }
      val isMutualAuthor =
        story.authorId != currentUserId && story.authorId in mutualFollowerUids.value
      var dmSent = false
      if (isMutualAuthor) {
        val storyPreview = story.caption.ifBlank { story.location }.take(120)
        dmSent =
          repository.social
            .sendDirectMessage(
              peerUid = story.authorId,
              peerName = story.authorName,
              myName = replierName.ifBlank { "Traveler" },
              content = clean,
              storyRefId = story.id,
              storyRefCaption = storyPreview,
            )
            .isSuccess
      }
      _events.tryEmit(
        if (dmSent) "Reply sent to ${story.authorName}'s story & private chat"
        else "Reply sent to ${story.authorName}'s story"
      )
      onDone(dmSent)
    }
  }

  fun deleteAccount(onComplete: (Boolean, String) -> Unit) {
    viewModelScope.launch {
      presenceJob?.cancel()
      repository
        .deleteCurrentUserAccount()
        .onSuccess { authDeleted ->
          val msg =
            if (authDeleted) {
              "Your TRAOM account & cloud data have been permanently deleted."
            } else {
              "Your TRAOM profile & cloud data were erased. Signing out for security."
            }
          onComplete(true, msg)
        }
        .onFailure { error ->
          val errMsg = unwrapFirestoreMessage(error, "Could not delete account right now")
          _events.tryEmit(errMsg)
          onComplete(false, errMsg)
        }
    }
  }

  private companion object {
    const val TAG = "TraomVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
