package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firestore.FirestoreQuotaGuard
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.BudgetEstimate
import com.example.data.model.COMMUNITY_POST_TTL_MILLIS
import com.example.data.model.CommunityPost
import com.example.data.model.LiveLocation
import com.example.data.model.MemberUpiRecord
import com.example.data.model.PACKING_CATEGORIES
import com.example.data.model.PackingItem
import com.example.data.model.PendingTripInvite
import com.example.data.model.STARTER_PACKING_ITEMS
import com.example.data.model.SavedItinerary
import com.example.data.model.TravelStory
import com.example.data.model.TravelerBadge
import com.example.data.model.Trip
import com.example.data.model.TripExpense
import com.example.data.model.TripInvite
import com.example.data.model.TripMessage
import com.example.data.model.UserFeedback
import com.example.data.model.UserFollow
import com.example.data.model.UserProfile
import com.example.data.model.buildFollowDocId
import com.example.data.model.buildUpdatedPollVotes
import com.example.data.model.WalletTransaction
import com.example.data.model.APP_OWNER_PUBLIC_ALIAS
import com.example.data.model.AppReleaseConfig
import com.example.data.model.DEFAULT_APP_UPDATE_MESSAGE
import com.example.data.model.DEFAULT_APP_UPDATE_TITLE
import com.example.data.model.isAppOwnerEmail
import com.example.data.model.resolvePublicActorName
import com.example.data.model.sanitizeAppUpdateUrl
import com.example.data.model.sanitizeContentReportReason
import com.example.data.model.computeDeparturePlan
import com.example.data.model.effectiveAdminUids
import com.example.data.model.effectiveExpiresAtMillis
import com.example.data.model.formatTraomId
import com.example.data.model.isAdmin
import com.example.data.model.isCurrentlyActive
import com.example.data.model.isExpired
import com.example.data.model.isValidTraomId
import com.example.data.model.normalizeTraomIdQuery
import com.example.util.CommunityModeration
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.TransactionOptions
import com.google.firebase.firestore.snapshots
import android.net.Uri
import com.example.ui.components.STORY_VIDEO_MAX_CHUNK_FALLBACK_BYTES
import com.example.ui.components.STORY_VIDEO_MAX_STORAGE_BYTES
import com.example.ui.components.encodeVideoFileToChunks
import com.google.firebase.storage.FirebaseStorage
import java.io.File
import java.util.Collections
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

private val VALID_INVITE_UID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,100}$")

data class CreateTripResult(
  val tripId: String,
  val sentInviteCount: Int = 0,
  val failedInviteCount: Int = 0,
)

data class CommunityFeedSnapshot(
  val activePosts: List<CommunityPost> = emptyList(),
  val expiredPostIds: List<String> = emptyList(),
)

data class TravelStoryFeedSnapshot(
  val activeStories: List<TravelStory> = emptyList(),
  val expiredOwnStoryIds: List<String> = emptyList(),
)

enum class WriteSyncState {
  SYNCED,
  QUEUED_OFFLINE,
}

class TraomRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  val social: TraomSocialRepository = TraomSocialRepository(db, auth)

  private suspend fun <T> withNetworkTimeout(
    actionLabel: String,
    timeoutMs: Long = 25_000L,
    block: suspend () -> T,
  ): T {
    return try {
      withTimeout(timeoutMs) { block() }
    } catch (_: TimeoutCancellationException) {
      throw IllegalStateException("Network timed out while $actionLabel. Please check your connection and try again.")
    }
  }

  private val networkResetMutex = Mutex()
  private val profileInitMutex = Mutex()
  private val traomIdAssignMutex = Mutex()
  private val cachedClaimedTraomIds: MutableMap<String, String> =
    Collections.synchronizedMap(HashMap<String, String>())
  private var lastNetworkResetMillis: Long = 0L
  private val attemptedSeenMessageIds: MutableSet<String> =
    Collections.synchronizedSet(HashSet<String>())
  private val attemptedSeenPostIds: MutableSet<String> =
    Collections.synchronizedSet(HashSet<String>())

  suspend fun ensureNetworkEnabled() {
    runCatching {
      withTimeoutOrNull(3_000L) { db.enableNetwork().await() }
    }
  }

  /**
   * Forces Firestore to tear down a stalled gRPC WriteStream (common on mobile 5G/NAT/emulator
   * idle drops) and reconnect with a freshly minted Firebase Auth ID token. Calling only
   * [FirebaseFirestore.enableNetwork] is a no-op when network is already enabled.
   */
  suspend fun resetFirestoreWriteStream(force: Boolean = false) {
    networkResetMutex.withLock {
      val now = System.currentTimeMillis()
      if (!force && (now - lastNetworkResetMillis) < 8_000L) {
        ensureNetworkEnabled()
        return
      }
      lastNetworkResetMillis = now
      runCatching {
        withTimeoutOrNull(3_000L) { auth.currentUser?.getIdToken(true)?.await() }
      }
      try {
        runCatching {
          withTimeoutOrNull(2_000L) { db.disableNetwork().await() }
        }
        delay(180L)
      } finally {
        withContext(NonCancellable) {
          runCatching {
            withTimeoutOrNull(3_000L) { db.enableNetwork().await() }
          }
        }
      }
    }
  }

  private fun formatFirestoreProbeError(
    actionLabel: String,
    probeErr: Exception,
  ): String {
    val ffe =
      generateSequence(probeErr as Throwable) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val rawMessage = ffe?.localizedMessage ?: probeErr.localizedMessage.orEmpty()
    val isAppCheckRelated =
      rawMessage.contains("App Check", ignoreCase = true) ||
        rawMessage.contains("appcheck", ignoreCase = true) ||
        rawMessage.contains("attestation", ignoreCase = true)
    if (com.example.BuildConfig.DEBUG) {
      android.util.Log.w(
        "TraomRepository",
        "Probe error while $actionLabel (${ffe?.code?.name ?: probeErr.javaClass.simpleName}): $rawMessage",
      )
    }
    return when (ffe?.code) {
      FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> {
        FirestoreQuotaGuard.recordIfQuotaExhausted(probeErr)
        FirestoreQuotaGuard.FRIENDLY_QUOTA_EXHAUSTED_MESSAGE
      }
      FirebaseFirestoreException.Code.UNAUTHENTICATED ->
        if (isAppCheckRelated) {
          com.example.data.firestore.GENERIC_USER_ERROR_MESSAGE
        } else {
          "Your session expired. Please sign in again."
        }
      else -> com.example.data.firestore.GENERIC_USER_ERROR_MESSAGE
    }
  }

  /**
   * Resilient realtime write for chat messages and live location updates:
   * 1) Immediately writes to Firestore local cache and awaits normal server ACK (5s).
   * 2) If stalled (e.g. mobile 5G/Doze/emulator gRPC drop or stale auth token), recycles the
   *    Firestore WriteStream via [resetFirestoreWriteStream] and awaits ACK for another 6s.
   * 3) If still unacknowledged and [diagnoseOnTimeout] is true, runs a direct 1-attempt online
   *    [FirebaseFirestore.runTransaction] commit probe (which bypasses the offline write queue)
   *    to surface the exact server error (RESOURCE_EXHAUSTED, PERMISSION_DENIED, UNAUTHENTICATED,
   *    UNAVAILABLE) or confirm writes are flowing without false quota alerts.
   */
  private suspend fun awaitOptimisticWrite(
    actionLabel: String,
    docPath: String,
    operationType: OperationType,
    diagnoseOnTimeout: Boolean = true,
    taskProvider: () -> Task<Void>,
  ): WriteSyncState {
    val task = taskProvider()
    task.addOnFailureListener { error ->
      handleFirestoreError(error, operationType, docPath, auth)
    }
    try {
      val firstAck =
        withTimeoutOrNull(5_000L) {
          task.await()
          true
        }
      if (firstAck == true) {
        FirestoreQuotaGuard.markWriteSucceeded()
        return WriteSyncState.SYNCED
      }

      if (FirestoreQuotaGuard.isWriteCooldownActive()) {
        if (!diagnoseOnTimeout) return WriteSyncState.QUEUED_OFFLINE
        throw IllegalStateException(FirestoreQuotaGuard.FRIENDLY_QUOTA_EXHAUSTED_MESSAGE)
      }

      // Properly recycle stalled gRPC WriteStream + refresh Auth ID token
      resetFirestoreWriteStream()

      val recoveredAck =
        withTimeoutOrNull(6_000L) {
          task.await()
          true
        }
      if (recoveredAck == true) {
        FirestoreQuotaGuard.markWriteSucceeded()
        return WriteSyncState.SYNCED
      }

      if (!diagnoseOnTimeout) return WriteSyncState.QUEUED_OFFLINE

      // Diagnose the exact backend reason why Cloud Firestore did not ACK the write
      val uid = auth.currentUser?.uid
      val probeDiagnosis =
        if (uid.isNullOrBlank()) {
          "Session expired. Please Sign Out and Sign In with Google again."
        } else {
          try {
            val userRef = db.collection("users").document(uid)
            val txOptions = TransactionOptions.Builder().setMaxAttempts(1).build()
            val txProbeSucceeded =
              withTimeoutOrNull(6_000L) {
                db.runTransaction(txOptions) { tx ->
                  val snap = tx.get(userRef)
                  if (snap.exists()) {
                    tx.update(userRef, "updatedAt", FieldValue.serverTimestamp())
                  }
                  true
                }.await()
              }
            if (txProbeSucceeded == true) {
              // Direct online server write succeeded — give queued message a brief chance to flush
              val lateAck =
                withTimeoutOrNull(3_500L) {
                  task.await()
                  true
                }
              if (lateAck == true) return WriteSyncState.SYNCED
              "Saved locally & syncing to cloud — server write queue is catching up."
            } else {
              val serverRead =
                withTimeoutOrNull(4_000L) {
                  userRef.get(Source.SERVER).await()
                }
              if (serverRead == null) {
                "Cannot reach Firebase Cloud while $actionLabel (server timeout). Check mobile data/Wi-Fi or switch network."
              } else {
                "Cloud read succeeded but direct server write timed out while $actionLabel (possible Firebase daily 20K write quota limit or App Check write enforcement)."
              }
            }
          } catch (probeErr: CancellationException) {
            throw probeErr
          } catch (probeErr: Exception) {
            formatFirestoreProbeError(actionLabel, probeErr)
          }
        }
      throw IllegalStateException(probeDiagnosis)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, operationType, docPath, auth)
      throw e
    }
  }
  constructor(
    context: Context,
  ) : this(
    db =
      FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
      ),
    auth = Firebase.auth,
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun initialsFor(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
      parts.isEmpty() -> "TR"
      parts.size == 1 -> parts[0].take(2).uppercase()
      else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
  }

  private fun resolveActorName(
    rawName: String,
    fallback: String = "Traveler",
    maxLength: Int = 80,
  ): String = resolvePublicActorName(auth.currentUser?.email, rawName, fallback, maxLength)

  private fun <T> Flow<T>.logFirestoreErrors(
    operation: OperationType,
    path: String,
    expectedUid: String,
  ): Flow<T> = catch { error ->
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val toLog = firestoreError ?: (error as? Exception)
    if (toLog != null && auth.currentUser?.uid == expectedUid) {
      handleFirestoreError(toLog, operation, path, auth)
    }
    throw error
  }

  // --- User Profile & Public Traveler Badge ---

  suspend fun ensureUserProfile(
    uid: String,
    displayName: String,
    email: String,
  ): UserProfile =
    profileInitMutex.withLock {
      val safeName = displayName.trim().ifBlank { "TRAOM Explorer" }.take(80)
      val initials = initialsFor(safeName)
      val fallbackProfile =
        UserProfile(
          id = uid,
          uid = uid,
          name = safeName,
          email = email.take(120),
          avatarInitials = initials,
        )
      // Never write to users/{uid} if auth session has already switched or signed out
      if (auth.currentUser?.uid != uid) {
        return@withLock fallbackProfile
      }

      val userRef = db.collection("users").document(uid)
      val travelerRef = db.collection("travelers").document(uid)
      val txOptions = TransactionOptions.Builder().setMaxAttempts(2).build()

      // 1. Ensure private users/{uid} profile exists atomically against live server state
      var existingUserSnap =
        try {
          val cachedOrServer =
            runCatching { userRef.get(Source.SERVER).await() }.getOrElse { userRef.get().await() }
          if (!cachedOrServer.exists() && !FirestoreQuotaGuard.isWriteCooldownActive()) {
            val profileMap =
              mapOf(
                "uid" to uid,
                "name" to safeName,
                "email" to email.take(120),
                "phone" to "",
                "age" to "",
                "gender" to "",
                "featuredDestination" to "",
                "featuredPhotoUrl" to "",
                "avatarInitials" to initials,
                "status" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            db.runTransaction(txOptions) { tx ->
              val liveSnap = tx.get(userRef)
              if (!liveSnap.exists()) {
                tx.set(userRef, profileMap)
              }
              null
            }.await()
            FirestoreQuotaGuard.markWriteSucceeded()
            runCatching { userRef.get().await() }.getOrElse { cachedOrServer }
          } else {
            cachedOrServer
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          // If a concurrent create won the race, a server read will confirm the profile exists
          val recoveredSnap = runCatching { userRef.get(Source.SERVER).await() }.getOrNull()
          if (recoveredSnap != null && recoveredSnap.exists()) {
            recoveredSnap
          } else {
            val ffe =
              generateSequence(e as Throwable) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (ffe?.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
              runCatching { userRef.get().await() }.getOrNull()
            } else {
              handleFirestoreError(e, OperationType.WRITE, userRef.path, auth)
              throw e
            }
          }
        }

      // 2. Ensure public travelers/{uid} badge exists atomically (isolated from users/{uid} errors)
      val isOwner = isAppOwnerEmail(email)
      val publicTravelerName = if (isOwner) APP_OWNER_PUBLIC_ALIAS else safeName
      val publicTravelerInitials = initialsFor(publicTravelerName)
      val existingCover = existingUserSnap?.getString("coverPhotoBase64").orEmpty().take(175_000)
      val existingFeaturedDest = existingUserSnap?.getString("featuredDestination").orEmpty().take(100)
      val existingPhoto = existingUserSnap?.getString("photoBase64").orEmpty().take(175_000)

      if (!FirestoreQuotaGuard.isWriteCooldownActive()) {
        runCatching {
          val existingTraveler =
            runCatching { travelerRef.get(Source.SERVER).await() }.getOrElse { travelerRef.get().await() }
          if (!existingTraveler.exists()) {
            val travelerMap =
              mutableMapOf<String, Any>(
                "uid" to uid,
                "name" to publicTravelerName,
                "avatarInitials" to publicTravelerInitials,
                "status" to "",
                "discoverable" to !isOwner,
                "isOnline" to true,
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            if (existingPhoto.isNotBlank()) travelerMap["photoBase64"] = existingPhoto
            if (existingCover.isNotBlank()) travelerMap["coverPhotoBase64"] = existingCover
            if (existingFeaturedDest.isNotBlank()) travelerMap["featuredDestination"] = existingFeaturedDest
            db.runTransaction(txOptions) { tx ->
              val liveTraveler = tx.get(travelerRef)
              if (!liveTraveler.exists()) {
                tx.set(travelerRef, travelerMap)
              }
              null
            }.await()
            FirestoreQuotaGuard.markWriteSucceeded()
          } else {
            val missingFieldUpdates = mutableMapOf<String, Any>()
            if (isOwner && existingTraveler.getString("name") != APP_OWNER_PUBLIC_ALIAS) {
              missingFieldUpdates["name"] = APP_OWNER_PUBLIC_ALIAS
              missingFieldUpdates["avatarInitials"] = publicTravelerInitials
            }
            if (existingCover.isNotBlank() && existingTraveler.getString("coverPhotoBase64").isNullOrBlank()) {
              missingFieldUpdates["coverPhotoBase64"] = existingCover
            }
            if (existingFeaturedDest.isNotBlank() && existingTraveler.getString("featuredDestination").isNullOrBlank()) {
              missingFieldUpdates["featuredDestination"] = existingFeaturedDest
            }
            if (missingFieldUpdates.isNotEmpty()) {
              missingFieldUpdates["updatedAt"] = FieldValue.serverTimestamp()
              travelerRef.update(missingFieldUpdates).await()
              FirestoreQuotaGuard.markWriteSucceeded()
            }
          }
        }.onFailure { err ->
          if (err is CancellationException) throw err
          val ffe =
            generateSequence(err) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (ffe?.code != FirebaseFirestoreException.Code.UNAVAILABLE) {
            handleFirestoreError(err, OperationType.WRITE, travelerRef.path, auth)
          }
        }
      }

      // 3. Ensure every new and existing traveler has a unique sequential TRAOM ID (TBB-01, TBB-02, ...)
      if (!FirestoreQuotaGuard.isWriteCooldownActive()) {
        runCatching { ensureTraomIdAssigned(uid) }
          .onFailure { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.WRITE, "traom_ids", auth)
          }
      }

      val finalSnap = runCatching { userRef.get().await() }.getOrElse { existingUserSnap }
      finalSnap?.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
        ?: fallbackProfile
    }

  suspend fun ensureTraomIdAssigned(uid: String): String =
    traomIdAssignMutex.withLock {
      val cleanUid = uid.trim()
      if (cleanUid.isEmpty()) return@withLock ""
      ensureNetworkEnabled()
      val userRef = db.collection("users").document(cleanUid)
      val travelerRef = db.collection("travelers").document(cleanUid)

      val userSnap =
        runCatching { userRef.get(Source.SERVER).await() }.getOrElse { userRef.get().await() }
      val travelerSnap =
        runCatching { travelerRef.get(Source.SERVER).await() }.getOrElse { travelerRef.get().await() }
      val existingUserId = userSnap.getString("traomId").orEmpty().trim()
      val existingTravelerId = travelerSnap.getString("traomId").orEmpty().trim()

      val alreadyKnownId =
        when {
          isValidTraomId(existingUserId) -> existingUserId
          isValidTraomId(existingTravelerId) -> existingTravelerId
          else -> cachedClaimedTraomIds[cleanUid]?.takeIf { isValidTraomId(it) }.orEmpty()
        }

      val targetId =
        if (alreadyKnownId.isNotEmpty()) {
          alreadyKnownId
        } else {
          val claimed = claimNextSequentialTraomId(cleanUid)
          if (claimed.isNotBlank()) {
            cachedClaimedTraomIds[cleanUid] = claimed
          }
          claimed
        }

      if (targetId.isBlank()) return@withLock ""

      if (userSnap.exists() && existingUserId != targetId) {
        withNetworkTimeout("saving TRAOM ID to profile") {
          userRef.update(
            mapOf(
              "traomId" to targetId,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          ).await()
        }
      }
      if (travelerSnap.exists() && existingTravelerId != targetId) {
        runCatching {
          withNetworkTimeout("saving TRAOM ID to traveler badge") {
            travelerRef.update(
              mapOf(
                "traomId" to targetId,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            ).await()
          }
        }.onFailure { err ->
          if (err is CancellationException) throw err
          handleFirestoreError(err, OperationType.UPDATE, travelerRef.path, auth)
        }
      }
      targetId
    }

  private suspend fun claimNextSequentialTraomId(targetUid: String): String {
    val counterRef = db.collection("app_meta").document("tbb_id_counter")
    repeat(8) {
      val claimed =
        try {
          withNetworkTimeout("claiming TRAOM ID") {
            db.runTransaction { tx ->
              val counterSnap = tx.get(counterRef)
              val currentNext =
                if (counterSnap.exists()) {
                  (counterSnap.getLong("nextNumber") ?: 1L).coerceAtLeast(1L)
                } else {
                  1L
                }
              val candidateId = formatTraomId(currentNext)
              val claimRef = db.collection("traom_ids").document(candidateId)
              val claimSnap = tx.get(claimRef)

              if (counterSnap.exists()) {
                tx.update(
                  counterRef,
                  mapOf(
                    "nextNumber" to (currentNext + 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                  ),
                )
              } else {
                tx.set(
                  counterRef,
                  mapOf(
                    "nextNumber" to (currentNext + 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                  ),
                )
              }

              if (claimSnap.exists()) {
                return@runTransaction ""
              }

              tx.set(
                claimRef,
                mapOf(
                  "traomId" to candidateId,
                  "uid" to targetUid,
                  "createdAt" to FieldValue.serverTimestamp(),
                ),
              )
              candidateId
            }.await()
          }.also { FirestoreQuotaGuard.markWriteSucceeded() }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          FirestoreQuotaGuard.recordIfQuotaExhausted(e)
          throw e
        }
      if (claimed.isNotBlank()) return claimed
    }
    return ""
  }

  /**
   * App-Owner-only sequential backfill for existing travelers who registered before TRAOM IDs
   * launched and haven't re-opened the updated app yet. Never touches PII or overwrites an
   * already-assigned ID.
   */
  suspend fun backfillTraomIdForExistingTraveler(targetUid: String): String =
    traomIdAssignMutex.withLock {
      val cleanTarget = targetUid.trim()
      if (cleanTarget.isEmpty() || !isAppOwnerEmail(auth.currentUser?.email)) return@withLock ""
      ensureNetworkEnabled()
      val travelerRef = db.collection("travelers").document(cleanTarget)
      val userRef = db.collection("users").document(cleanTarget)

      val travelerSnap =
        runCatching { travelerRef.get(Source.SERVER).await() }.getOrElse { travelerRef.get().await() }
      if (!travelerSnap.exists()) return@withLock ""
      val existingId = travelerSnap.getString("traomId").orEmpty().trim()
      if (isValidTraomId(existingId)) return@withLock existingId

      val assigned =
        cachedClaimedTraomIds[cleanTarget]?.takeIf { isValidTraomId(it) }
          ?: claimNextSequentialTraomId(cleanTarget).also { id ->
            if (id.isNotBlank()) cachedClaimedTraomIds[cleanTarget] = id
          }
      if (assigned.isBlank()) return@withLock ""

      withNetworkTimeout("backfilling traveler TRAOM ID") {
        travelerRef.update(
          mapOf("traomId" to assigned, "updatedAt" to FieldValue.serverTimestamp()),
        ).await()
      }
      runCatching {
        userRef.update(
          mapOf("traomId" to assigned, "updatedAt" to FieldValue.serverTimestamp()),
        ).await()
      }
      assigned
    }

  fun observeUserProfile(uid: String): Flow<UserProfile?> {
    val path = "users/$uid"
    return db.collection("users")
      .document(uid)
      .snapshots()
      .map { snap -> snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
      .flowOn(Dispatchers.IO)
      .logFirestoreErrors(OperationType.GET, path, uid)
  }

  suspend fun updateProfile(
    uid: String,
    name: String,
    phone: String,
    age: String = "",
    gender: String = "",
    status: String,
    photoBase64: String? = null,
    upiId: String = "",
    emergencyContact: String = "",
    travelStyles: List<String> = emptyList(),
  ): Result<Unit> = runCatching {
    val cleanName = name.trim().take(80)
    require(cleanName.isNotEmpty()) { "Name cannot be empty" }
    val cleanPhone = phone.trim().take(30)
    val cleanAge = age.trim().filter { it.isDigit() }.take(3)
    val cleanGender = gender.trim().take(30)
    val cleanStatus = status.trim().take(160)
    val cleanUpiId = upiId.trim().take(100)
    val cleanEmergencyContact = emergencyContact.trim().take(80)
    val cleanTravelStyles =
      travelStyles
        .map { it.trim().take(30) }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(8)
    val initials = initialsFor(cleanName)

    val userRef = db.collection("users").document(uid)
    val travelerRef = db.collection("travelers").document(uid)
    val userUpdates =
      mutableMapOf<String, Any>(
        "name" to cleanName,
        "phone" to cleanPhone,
        "age" to cleanAge,
        "gender" to cleanGender,
        "avatarInitials" to initials,
        "status" to cleanStatus,
        "upiId" to cleanUpiId,
        "emergencyContact" to cleanEmergencyContact,
        "travelStyles" to cleanTravelStyles,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    val isOwner = isAppOwnerEmail(auth.currentUser?.email)
    val publicTravelerName = if (isOwner) APP_OWNER_PUBLIC_ALIAS else cleanName
    val travelerUpdates =
      mutableMapOf<String, Any>(
        "name" to publicTravelerName,
        "avatarInitials" to initialsFor(publicTravelerName),
        "status" to cleanStatus,
        "isOnline" to true,
        "lastActiveAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    if (photoBase64 != null) {
      val cleanPhoto = photoBase64.take(175_000)
      userUpdates["photoBase64"] = cleanPhoto
      travelerUpdates["photoBase64"] = cleanPhoto
    }
    val batch = db.batch()
    batch.update(userRef, userUpdates)
    batch.update(travelerRef, travelerUpdates)
    try {
      withNetworkTimeout("saving profile") {
        batch.commit().await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, userRef.path, auth)
      throw e
    }
  }

  suspend fun updateCoverPhoto(
    uid: String,
    coverPhotoBase64: String,
  ): Result<Unit> = runCatching {
    val currentUid = requireUserId()
    require(currentUid == uid) { "Cannot update another user's cover photo" }
    ensureNetworkEnabled()
    val cleanCover = coverPhotoBase64.take(175_000)
    val userRef = db.collection("users").document(uid)
    val travelerRef = db.collection("travelers").document(uid)
    val updates =
      mapOf(
        "coverPhotoBase64" to cleanCover,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      withNetworkTimeout("saving cover photo") {
        userRef.update(updates).await()
      }
      // Best-effort mirror to public traveler badge so other users see the cover photo on Public Profile
      runCatching {
        withTimeoutOrNull(6_000L) {
          travelerRef.update(updates).await()
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, userRef.path, auth)
      throw e
    }
  }

  suspend fun updateTravelerPresence(
    uid: String,
    isOnline: Boolean,
  ): Result<Unit> = runCatching {
    if (FirestoreQuotaGuard.isWriteCooldownActive()) return@runCatching
    val currentUid = requireUserId()
    require(currentUid == uid) { "Cannot update another user's presence" }
    ensureNetworkEnabled()
    val travelerRef = db.collection("travelers").document(uid)
    val updates =
      mapOf(
        "isOnline" to isOnline,
        "lastActiveAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      val acked =
        withTimeoutOrNull(8_000L) {
          travelerRef.update(updates).await()
          true
        }
      if (acked == true) {
        FirestoreQuotaGuard.markWriteSucceeded()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      val ffe =
        generateSequence(e as Throwable) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
      if (ffe?.code == FirebaseFirestoreException.Code.NOT_FOUND) {
        // Atomically self-heal missing traveler badge without racing ensureUserProfile
        profileInitMutex.withLock {
          val firebaseUser = auth.currentUser
          if (firebaseUser?.uid != uid) return@withLock
          val email = firebaseUser.email.orEmpty()
          val isOwner = isAppOwnerEmail(email)
          val rawName = firebaseUser.displayName?.trim().orEmpty().ifBlank { "TRAOM Explorer" }.take(80)
          val publicTravelerName = if (isOwner) APP_OWNER_PUBLIC_ALIAS else rawName
          val travelerMap =
            mapOf(
              "uid" to uid,
              "name" to publicTravelerName,
              "avatarInitials" to initialsFor(publicTravelerName),
              "status" to "",
              "discoverable" to !isOwner,
              "isOnline" to isOnline,
              "lastActiveAt" to FieldValue.serverTimestamp(),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          val txOptions = TransactionOptions.Builder().setMaxAttempts(2).build()
          withTimeoutOrNull(8_000L) {
            db.runTransaction(txOptions) { tx ->
              val liveSnap = tx.get(travelerRef)
              if (!liveSnap.exists()) {
                tx.set(travelerRef, travelerMap)
              } else {
                tx.update(travelerRef, updates)
              }
              null
            }.await()
            FirestoreQuotaGuard.markWriteSucceeded()
          }
        }
      } else {
        handleFirestoreError(e, OperationType.UPDATE, travelerRef.path, auth)
        throw e
      }
    }
  }

  suspend fun setFeaturedDestinationPhoto(
    uid: String,
    destinationName: String,
    photoUrl: String,
  ): Result<Unit> = runCatching {
    val userRef = db.collection("users").document(uid)
    val travelerRef = db.collection("travelers").document(uid)
    val cleanDest = destinationName.trim().take(100)
    val safePhoto = sanitizeItineraryPhotoUrl(photoUrl)
    val updates =
      mapOf(
        "featuredDestination" to cleanDest,
        "featuredPhotoUrl" to safePhoto,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      val snap = userRef.get().await()
      if (snap.exists()) {
        userRef.update(updates).await()
      }
      runCatching {
        withTimeoutOrNull(6_000L) {
          travelerRef
            .update(
              mapOf(
                "featuredDestination" to cleanDest,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, userRef.path, auth)
      throw e
    }
  }

  suspend fun clearFeaturedDestination(uid: String): Result<Unit> = runCatching {
    val userRef = db.collection("users").document(uid)
    val travelerRef = db.collection("travelers").document(uid)
    val updates =
      mapOf(
        "featuredDestination" to "",
        "featuredPhotoUrl" to "",
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      userRef.update(updates).await()
      runCatching {
        withTimeoutOrNull(6_000L) {
          travelerRef
            .update(
              mapOf(
                "featuredDestination" to "",
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, userRef.path, auth)
      throw e
    }
  }

  suspend fun setCommunityChatBan(uid: String, banUntilMillis: Long): Result<Unit> = runCatching {
    val currentUid = requireUserId()
    require(currentUid == uid) { "Cannot update another user's chat moderation state" }
    require(banUntilMillis >= 0L) { "Invalid ban timestamp" }
    val userRef = db.collection("users").document(uid)
    try {
      val snap = userRef.get().await()
      if (snap.exists()) {
        userRef
          .update(
            mapOf(
              "communityBanUntilMillis" to banUntilMillis,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, userRef.path, auth)
      throw e
    }
  }

  fun observeMyTravelerBadge(uid: String): Flow<TravelerBadge?> {
    val path = "travelers/$uid"
    return db.collection("travelers")
      .document(uid)
      .snapshots()
      .map { snap -> snap.toObject(TravelerBadge::class.java, ServerTimestampBehavior.ESTIMATE) }
      .flowOn(Dispatchers.IO)
      .logFirestoreErrors(OperationType.GET, path, uid)
  }

  suspend fun updateDiscoverable(
    uid: String,
    discoverable: Boolean,
  ): Result<Unit> = runCatching {
    val currentUid = requireUserId()
    require(currentUid == uid) { "Cannot update another user's search visibility" }
    ensureNetworkEnabled()
    val travelerRef = db.collection("travelers").document(uid)
    val updates =
      mapOf(
        "discoverable" to discoverable,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      withNetworkTimeout("updating search visibility") {
        travelerRef.update(updates).await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, travelerRef.path, auth)
      throw e
    }
  }

  fun observeDiscoverableTravelers(uid: String): Flow<List<TravelerBadge>> {
    val path = "travelers"
    return db.collection(path)
      .whereEqualTo("discoverable", true)
      .limit(60)
      .snapshots()
      .map { snap ->
        snap.toObjects(TravelerBadge::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedBy { it.name.lowercase() }
      }
      .flowOn(Dispatchers.Default)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  /**
   * One-shot bounded fetch of discoverable travelers for 1,000+ user scalability.
   * Replaces a continuous realtime listener so presence heartbeats never fan out reads
   * to every connected client.
   */
  suspend fun fetchDiscoverableTravelers(limit: Long = 60L): List<TravelerBadge> {
    val safeLimit = limit.coerceIn(10L, 100L)
    return try {
      val snap =
        db.collection("travelers")
          .whereEqualTo("discoverable", true)
          .limit(safeLimit)
          .get()
          .await()
      snap.toObjects(TravelerBadge::class.java, ServerTimestampBehavior.ESTIMATE)
        .sortedBy { it.name.lowercase() }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, "travelers", auth)
      emptyList()
    }
  }

  /**
   * O(1) server lookup by unique TRAOM ID (e.g. TBB-01 .. TBB-999999).
   * Uses 2 direct document gets (zero composite indexes) so any friend across 1,000+ users
   * can be found instantly even if they are outside the cached discovery slice.
   */
  suspend fun findTravelerByTraomId(rawQuery: String): TravelerBadge? {
    val normalizedId = normalizeTraomIdQuery(rawQuery) ?: return null
    return try {
      val claimSnap = db.collection("traom_ids").document(normalizedId).get().await()
      val targetUid = claimSnap.getString("uid").orEmpty().trim()
      if (targetUid.isEmpty()) return null
      val travelerSnap = db.collection("travelers").document(targetUid).get().await()
      if (!travelerSnap.exists()) return null
      val badge = travelerSnap.toObject(TravelerBadge::class.java, ServerTimestampBehavior.ESTIMATE) ?: return null
      val resolvedUid = badge.uid.ifBlank { travelerSnap.id }.trim()
      val resolvedTraomId = badge.traomId.ifBlank { normalizedId }
      badge.copy(id = resolvedUid, uid = resolvedUid, traomId = resolvedTraomId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, "traom_ids/$normalizedId", auth)
      null
    }
  }

  /**
   * Hydrates specific traveler badges (trip crew members, followers, following) via direct
   * document gets so avatars, names, and TRAOM IDs always resolve cleanly at 1,000+ users
   * without scanning the entire collection or requiring composite indexes.
   */
  suspend fun fetchTravelersByUids(uids: Collection<String>): List<TravelerBadge> {
    val cleanUids = uids.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(60)
    if (cleanUids.isEmpty()) return emptyList()
    val results = ArrayList<TravelerBadge>(cleanUids.size)
    for (chunk in cleanUids.chunked(12)) {
      val fetched =
        coroutineScope {
          chunk.map { targetUid ->
            async(Dispatchers.IO) {
              runCatching {
                val snap = db.collection("travelers").document(targetUid).get().await()
                if (!snap.exists()) {
                  null
                } else {
                  val badge = snap.toObject(TravelerBadge::class.java, ServerTimestampBehavior.ESTIMATE)
                  badge?.copy(id = snap.id, uid = badge.uid.ifBlank { snap.id })
                }
              }.getOrNull()
            }
          }.awaitAll()
        }
      fetched.filterNotNull().forEach { results.add(it) }
    }
    return results
  }

  // --- Trips ---

  fun observeUserTrips(uid: String): Flow<List<Trip>> {
    val path = "trips"
    return db.collection(path)
      .whereArrayContains("memberUids", uid)
      .limit(100)
      .snapshots()
      .map { snap ->
        snap.toObjects(Trip::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
      }
      .flowOn(Dispatchers.Default)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  fun observeTrip(tripId: String, uid: String): Flow<Trip?> {
    val path = "trips/$tripId"
    return db.collection("trips")
      .document(tripId)
      .snapshots()
      .map { snap -> snap.toObject(Trip::class.java, ServerTimestampBehavior.ESTIMATE) }
      .flowOn(Dispatchers.IO)
      .logFirestoreErrors(OperationType.GET, path, uid)
  }

  private fun generateInviteCode(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return "TRM" + (1..5).map { chars.random() }.joinToString("")
  }

  suspend fun createTrip(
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
    creatorName: String = auth.currentUser?.displayName ?: "Trip Organizer",
    recipientNames: Map<String, String> = emptyMap(),
    pinnedItinerarySteps: List<String> = emptyList(),
  ): Result<String> =
    createTripWithDetails(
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
      creatorName = creatorName,
      recipientNames = recipientNames,
      pinnedItinerarySteps = pinnedItinerarySteps,
    ).map { it.tripId }

  suspend fun createTripWithDetails(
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
    creatorName: String = auth.currentUser?.displayName ?: "Trip Organizer",
    recipientNames: Map<String, String> = emptyMap(),
    pinnedItinerarySteps: List<String> = emptyList(),
  ): Result<CreateTripResult> = runCatching {
    val uid = requireUserId()
    val tripId = "trip_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val inviteCode = generateInviteCode()
    val cleanName = name.trim().take(80)
    val cleanDest = destination.trim().take(100)
    require(cleanName.isNotEmpty()) { "Group name is required" }
    require(cleanDest.isNotEmpty()) { "Destination is required" }
    val cleanStart = startDate.trim().ifBlank { "TBD" }.take(30)
    val cleanEnd = endDate.trim().ifBlank { "TBD" }.take(30)
    val safeTripType =
      if (tripType in listOf("mountains", "coast", "city", "adventure")) tripType else "mountains"
    val safeCurrency = if (currency in listOf("INR", "USD", "EUR")) currency else "INR"
    val safeCoverKey = if (coverKey in listOf("mountains", "coast", "hero")) coverKey else "mountains"
    val safeBudget =
      estimatedBudget.takeIf { it.isFinite() }?.coerceIn(0.0, 100_000_000.0) ?: 0.0
    val cleanPhoto = photoBase64.trim().take(175_000)
    val cleanPinnedItinerary =
      pinnedItinerarySteps
        .map { it.trim().take(280) }
        .filter { it.isNotEmpty() }
        .take(20)
    val safeSenderName = resolveActorName(creatorName, fallback = "Trip Organizer")
    val docRef = db.collection("trips").document(tripId)
    val inviteRef = db.collection("trip_invites").document(inviteCode)
    val payload =
      buildMap<String, Any> {
        put("name", cleanName)
        put("destination", cleanDest)
        put("startDate", cleanStart)
        put("endDate", cleanEnd)
        put("tripType", safeTripType)
        put("currency", safeCurrency)
        put("coverKey", safeCoverKey)
        if (cleanPhoto.isNotEmpty()) {
          put("photoBase64", cleanPhoto)
        }
        if (cleanPinnedItinerary.isNotEmpty()) {
          put("pinnedItinerarySteps", cleanPinnedItinerary)
        }
        put("createdBy", uid)
        put("inviteCode", inviteCode)
        // Safety: only the creator joins immediately; invited third parties must explicitly Accept or Decline.
        put("memberUids", listOf(uid))
        put("adminUids", listOf(uid))
        put("shareLiveLocation", shareLiveLocation)
        put("adminOnlyChat", adminOnlyChat)
        put("status", "active")
        put("estimatedBudget", safeBudget)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
    val invitePayload =
      mapOf(
        "inviteCode" to inviteCode,
        "tripId" to tripId,
        "tripName" to cleanName,
        "destination" to cleanDest,
        "createdBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    val recipients =
      selectedMemberUids
        .map { it.trim() }
        .filter { it.isNotEmpty() && it != uid && VALID_INVITE_UID_REGEX.matches(it) }
        .distinct()
        .take(450)

    fun buildPendingPayload(recipientUid: String): Map<String, Any> {
      val recipientName =
        recipientNames[recipientUid]?.trim()?.ifBlank { "Traveler" }?.take(80) ?: "Traveler"
      return mapOf(
        "tripId" to tripId,
        "tripName" to cleanName,
        "destination" to cleanDest,
        "startDate" to cleanStart,
        "endDate" to cleanEnd,
        "tripType" to safeTripType,
        "senderUid" to uid,
        "senderName" to safeSenderName,
        "recipientUid" to recipientUid,
        "recipientName" to recipientName,
        "status" to "pending",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    }

    // Fast path: commit trip + invite code + all selected invitations in 1 single atomic round-trip.
    try {
      withTimeout(15_000L) {
        val atomicBatch = db.batch()
        atomicBatch.set(docRef, payload)
        atomicBatch.set(inviteRef, invitePayload)
        recipients.forEach { recipientUid ->
          val pendingRef = db.collection("trip_invitations").document("${tripId}_$recipientUid")
          atomicBatch.set(pendingRef, buildPendingPayload(recipientUid))
        }
        atomicBatch.commit().await()
      }
      return@runCatching CreateTripResult(
        tripId = tripId,
        sentInviteCount = recipients.size,
        failedInviteCount = 0,
      )
    } catch (e: TimeoutCancellationException) {
      val timeoutErr =
        IllegalStateException("Network timed out while creating group. Please check your connection and try again.")
      handleFirestoreError(timeoutErr, OperationType.CREATE, docRef.path, auth)
      throw timeoutErr
    } catch (e: CancellationException) {
      throw e
    } catch (batchErr: Exception) {
      // Fallback: isolate trip creation from invite-code/individual invite failures so one bad recipient never blocks group creation.
      handleFirestoreError(batchErr, OperationType.CREATE, docRef.path, auth)
    }

    try {
      withTimeout(12_000L) {
        docRef.set(payload).await()
      }
    } catch (e: TimeoutCancellationException) {
      val timeoutErr =
        IllegalStateException("Network timed out while creating group. Please check your connection and try again.")
      handleFirestoreError(timeoutErr, OperationType.CREATE, docRef.path, auth)
      throw timeoutErr
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
      throw e
    }

    // Write invite-code index and all pending invites in parallel so creation completes promptly and reports exact counts.
    var sentCount = 0
    var failedCount = 0
    coroutineScope {
      val codeJob =
        async {
          try {
            withTimeout(10_000L) { inviteRef.set(invitePayload).await() }
          } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
              handleFirestoreError(e, OperationType.CREATE, inviteRef.path, auth)
            } else {
              throw e
            }
          } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, inviteRef.path, auth)
          }
        }
      val inviteJobs =
        recipients.map { recipientUid ->
          async {
            val pendingRef = db.collection("trip_invitations").document("${tripId}_$recipientUid")
            try {
              withTimeout(10_000L) {
                pendingRef.set(buildPendingPayload(recipientUid)).await()
              }
              true
            } catch (e: CancellationException) {
              if (e is TimeoutCancellationException) {
                handleFirestoreError(e, OperationType.CREATE, pendingRef.path, auth)
                false
              } else {
                throw e
              }
            } catch (e: Exception) {
              handleFirestoreError(e, OperationType.CREATE, pendingRef.path, auth)
              false
            }
          }
        }
      codeJob.await()
      val results = inviteJobs.awaitAll()
      sentCount = results.count { it }
      failedCount = results.count { !it }
    }
    CreateTripResult(
      tripId = tripId,
      sentInviteCount = sentCount,
      failedInviteCount = failedCount,
    )
  }

  suspend fun ensureTripInviteCode(trip: Trip): Result<String> = runCatching {
    val uid = requireUserId()
    if (trip.inviteCode.isNotBlank()) {
      val existingInvite = db.collection("trip_invites").document(trip.inviteCode).get().await()
      if (existingInvite.exists()) return@runCatching trip.inviteCode
    }
    val code = trip.inviteCode.ifBlank { generateInviteCode() }
    val tripRef = db.collection("trips").document(trip.id)
    val inviteRef = db.collection("trip_invites").document(code)
    try {
      val batch = db.batch()
      if (trip.inviteCode.isBlank()) {
        batch.update(
          tripRef,
          mapOf("inviteCode" to code, "updatedAt" to FieldValue.serverTimestamp()),
        )
      }
      batch.set(
        inviteRef,
        mapOf(
          "inviteCode" to code,
          "tripId" to trip.id,
          "tripName" to trip.name.ifBlank { "TRAOM Trip" }.take(80),
          "destination" to trip.destination.ifBlank { "Adventure" }.take(100),
          "createdBy" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      code
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, tripRef.path, auth)
      throw e
    }
  }

  suspend fun fetchTripInvitePreview(rawCode: String): Result<TripInvite> = runCatching {
    requireUserId()
    val code = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
    require(code.length >= 4) { "Enter a valid invite code" }
    val inviteRef = db.collection("trip_invites").document(code)
    try {
      val snap = inviteRef.get().await()
      require(snap.exists()) { "Invite code '$code' not found" }
      snap.toObject(TripInvite::class.java, ServerTimestampBehavior.ESTIMATE)
        ?: throw IllegalStateException("Invalid invite record")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, inviteRef.path, auth)
      throw e
    }
  }

  suspend fun joinTripByInviteCode(rawCode: String): Result<String> = runCatching {
    val uid = requireUserId()
    val code = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
    require(code.length >= 4) { "Enter a valid invite code" }
    val inviteRef = db.collection("trip_invites").document(code)
    try {
      val inviteSnap = inviteRef.get().await()
      require(inviteSnap.exists()) { "Invite code '$code' not found" }
      val tripId = inviteSnap.getString("tripId").orEmpty()
      require(tripId.isNotBlank()) { "Invalid invite record" }
      val tripRef = db.collection("trips").document(tripId)
      tripRef
        .update(
          mapOf(
            "memberUids" to FieldValue.arrayUnion(uid),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      tripId
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, inviteRef.path, auth)
      throw e
    }
  }

  fun observePendingTripInvites(uid: String): Flow<List<PendingTripInvite>> {
    val path = "trip_invitations"
    return db.collection(path)
      .whereEqualTo("recipientUid", uid)
      .limit(50)
      .snapshots()
      .map { snap ->
        snap.toObjects(PendingTripInvite::class.java, ServerTimestampBehavior.ESTIMATE)
          .filter { it.status == "pending" }
          .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
      }
      .flowOn(Dispatchers.IO)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  fun observeTripSentInvites(tripId: String, uid: String): Flow<List<PendingTripInvite>> {
    val path = "trip_invitations"
    return db.collection(path)
      .whereEqualTo("tripId", tripId)
      .limit(100)
      .snapshots()
      .map { snap ->
        snap.toObjects(PendingTripInvite::class.java, ServerTimestampBehavior.ESTIMATE)
          .filter { it.status == "pending" }
          .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
      }
      .flowOn(Dispatchers.IO)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  suspend fun inviteMemberToTrip(
    trip: Trip,
    memberUid: String,
    senderName: String = auth.currentUser?.displayName ?: "Trip Organizer",
    recipientName: String = "Traveler",
  ): Result<Unit> = runCatching {
    val uid = requireUserId()
    val cleanMemberUid = memberUid.trim()
    require(cleanMemberUid.isNotEmpty() && VALID_INVITE_UID_REGEX.matches(cleanMemberUid)) {
      "Invalid traveler selected"
    }
    require(cleanMemberUid != uid) { "You are already in this trip" }
    require(cleanMemberUid !in trip.memberUids) { "Traveler is already a member" }
    val cleanName = trip.name.ifBlank { "TRAOM Trip" }.take(80)
    val cleanDest = trip.destination.ifBlank { "Adventure" }.take(100)
    val cleanStart = trip.startDate.ifBlank { "TBD" }.take(30)
    val cleanEnd = trip.endDate.ifBlank { "TBD" }.take(30)
    val cleanType =
      if (trip.tripType in listOf("mountains", "coast", "city", "adventure")) trip.tripType else "mountains"
    val cleanSender = resolveActorName(senderName, fallback = "Trip Organizer")
    val cleanRecipient = recipientName.trim().ifBlank { "Traveler" }.take(80)
    val pendingId = "${trip.id}_$cleanMemberUid"
    val pendingRef = db.collection("trip_invitations").document(pendingId)
    try {
      withTimeout(12_000L) {
        val existing = pendingRef.get().await()
        if (existing.exists()) {
          pendingRef
            .update(
              mapOf(
                "tripName" to cleanName,
                "destination" to cleanDest,
                "startDate" to cleanStart,
                "endDate" to cleanEnd,
                "tripType" to cleanType,
                "senderUid" to uid,
                "senderName" to cleanSender,
                "recipientName" to cleanRecipient,
                "status" to "pending",
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        } else {
          pendingRef
            .set(
              mapOf(
                "tripId" to trip.id,
                "tripName" to cleanName,
                "destination" to cleanDest,
                "startDate" to cleanStart,
                "endDate" to cleanEnd,
                "tripType" to cleanType,
                "senderUid" to uid,
                "senderName" to cleanSender,
                "recipientUid" to cleanMemberUid,
                "recipientName" to cleanRecipient,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        }
      }
    } catch (e: TimeoutCancellationException) {
      val timeoutErr =
        IllegalStateException("Network timed out while sending invite. Please try again.")
      handleFirestoreError(timeoutErr, OperationType.WRITE, pendingRef.path, auth)
      throw timeoutErr
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, pendingRef.path, auth)
      throw e
    }
  }

  suspend fun acceptTripInvitation(invite: PendingTripInvite): Result<String> = runCatching {
    val uid = requireUserId()
    require(invite.recipientUid == uid) { "Only the invited traveler can accept this invitation" }
    val tripRef = db.collection("trips").document(invite.tripId)
    val inviteRef = db.collection("trip_invitations").document(invite.id.ifBlank { "${invite.tripId}_$uid" })
    val batch = db.batch()
    batch.update(
      tripRef,
      mapOf(
        "memberUids" to FieldValue.arrayUnion(uid),
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    )
    batch.update(
      inviteRef,
      mapOf(
        "status" to "accepted",
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    )
    try {
      withNetworkTimeout("accepting trip invitation") {
        batch.commit().await()
      }
      invite.tripId
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, tripRef.path, auth)
      throw e
    }
  }

  suspend fun declineTripInvitation(invite: PendingTripInvite): Result<Unit> = runCatching {
    val uid = requireUserId()
    require(invite.recipientUid == uid) { "Only the invited traveler can decline this invitation" }
    val inviteRef = db.collection("trip_invitations").document(invite.id.ifBlank { "${invite.tripId}_$uid" })
    try {
      withNetworkTimeout("declining trip invitation") {
        inviteRef
          .update(
            mapOf(
              "status" to "declined",
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, inviteRef.path, auth)
      throw e
    }
  }

  suspend fun cancelTripInvitation(inviteId: String): Result<Unit> = runCatching {
    requireUserId()
    val inviteRef = db.collection("trip_invitations").document(inviteId)
    try {
      withNetworkTimeout("cancelling trip invitation") {
        inviteRef.delete().await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, inviteRef.path, auth)
      throw e
    }
  }

  suspend fun setMemberAdminRole(
    trip: Trip,
    memberUid: String,
    makeAdmin: Boolean,
  ): Result<Unit> = runCatching {
    val uid = requireUserId()
    require(trip.isAdmin(uid)) { "Only a trip admin can manage admin roles" }
    require(memberUid in trip.memberUids) { "Traveler must be a member of this group" }
    require(memberUid != trip.createdBy) { "Trip creator always remains an admin" }
    val updatedAdmins =
      if (makeAdmin) {
        (trip.effectiveAdminUids() + memberUid).distinct().take(500)
      } else {
        trip.effectiveAdminUids().filterNot { it == memberUid }.distinct().take(500)
      }
    val docRef = db.collection("trips").document(trip.id)
    try {
      docRef
        .update(
          mapOf(
            "adminUids" to updatedAdmins,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun removeMemberFromTrip(trip: Trip, memberUid: String): Result<Unit> = runCatching {
    val uid = requireUserId()
    require(trip.isAdmin(uid)) { "Only a trip admin can remove crew members" }
    require(memberUid != trip.createdBy) { "Trip creator cannot be removed" }
    val updatedMembers = trip.memberUids.filterNot { it == memberUid }.distinct()
    val updatedAdmins = trip.effectiveAdminUids().filterNot { it == memberUid }.distinct()
    val docRef = db.collection("trips").document(trip.id)
    try {
      docRef
        .update(
          mapOf(
            "memberUids" to updatedMembers,
            "adminUids" to updatedAdmins,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun leaveTrip(trip: Trip): Result<Unit> = runCatching {
    val uid = requireUserId()
    val docRef = db.collection("trips").document(trip.id)
    val freshTrip =
      runCatching {
        withNetworkTimeout("loading latest trip members", timeoutMs = 8_000L) {
          docRef.get().await().toObject(Trip::class.java, ServerTimestampBehavior.ESTIMATE)
        }
      }.getOrNull() ?: trip
    val plan = freshTrip.computeDeparturePlan(uid)

    // Best-effort clear departing user's live location pin before leaving the crew
    runCatching {
      withNetworkTimeout("clearing live location pin", timeoutMs = 6_000L) {
        docRef.collection("locations").document(uid).delete().await()
      }
    }

    if (plan.shouldDeleteTrip) {
      if (freshTrip.createdBy == uid) {
        deleteTrip(freshTrip).getOrThrow()
        return@runCatching
      }
      throw IllegalStateException("Cannot leave trip when no other members remain")
    }

    val payload =
      if (freshTrip.createdBy == uid) {
        val nextOwner =
          plan.nextOwnerUid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("No active member available to transfer admin ownership")
        mapOf(
          "createdBy" to nextOwner,
          "memberUids" to plan.updatedMemberUids,
          "adminUids" to plan.updatedAdminUids,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      } else {
        mapOf(
          "memberUids" to plan.updatedMemberUids,
          "adminUids" to plan.updatedAdminUids,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      }

    try {
      withNetworkTimeout("leaving group trip") {
        docRef.update(payload).await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun deleteTrip(trip: Trip): Result<Unit> = runCatching {
    val uid = requireUserId()
    require(trip.id.isNotBlank()) { "Invalid group ID" }
    require(trip.createdBy == uid) { "Only the group creator can delete this trip" }
    val tripRef = db.collection("trips").document(trip.id)
    try {
      // Best-effort cleanup of all subcollection docs while parent trip still exists for isTripAdmin()
      for (subcollection in listOf("messages", "expenses", "locations", "wallet_transactions")) {
        try {
          val snap =
            withNetworkTimeout("cleaning group $subcollection", timeoutMs = 12_000L) {
              tripRef.collection(subcollection).get().await()
            }
          snap.documents.chunked(450).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { doc -> batch.delete(doc.reference) }
            withNetworkTimeout("deleting group $subcollection", timeoutMs = 12_000L) {
              batch.commit().await()
            }
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          handleFirestoreError(e, OperationType.DELETE, "${tripRef.path}/$subcollection", auth)
        }
      }

      // Best-effort cleanup of ALL trip invitations (creator + co-admin invites) & invite code
      try {
        val tripInvites =
          withNetworkTimeout("cleaning group invitations", timeoutMs = 12_000L) {
            db.collection("trip_invitations").whereEqualTo("tripId", trip.id).get().await()
          }
        tripInvites.documents.chunked(450).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { doc -> batch.delete(doc.reference) }
          withNetworkTimeout("deleting group invitations", timeoutMs = 12_000L) {
            batch.commit().await()
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "trip_invitations", auth)
      }

      val cleanInviteCode = trip.inviteCode.trim().uppercase()
      if (cleanInviteCode.matches(Regex("^[A-Z0-9]{4,16}$"))) {
        try {
          val inviteRef = db.collection("trip_invites").document(cleanInviteCode)
          val inviteSnap = runCatching { withNetworkTimeout("checking invite code", 8_000L) { inviteRef.get().await() } }.getOrNull()
          if (inviteSnap == null || inviteSnap.exists()) {
            withNetworkTimeout("deleting invite code", 10_000L) {
              inviteRef.delete().await()
            }
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          handleFirestoreError(e, OperationType.DELETE, "trip_invites/$cleanInviteCode", auth)
        }
      }

      // Delete parent trip document last
      withNetworkTimeout("deleting group") {
        tripRef.delete().await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, tripRef.path, auth)
      throw e
    }
  }

  suspend fun markTripCompleted(tripId: String): Result<Unit> = runCatching {
    requireUserId()
    val docRef = db.collection("trips").document(tripId)
    try {
      withNetworkTimeout("completing trip") {
        val locationsSnap = docRef.collection("locations").get().await()
        val batch = db.batch()
        batch.update(
          docRef,
          mapOf(
            "status" to "completed",
            "shareLiveLocation" to false,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        locationsSnap.documents.forEach { locDoc ->
          if (locDoc.getBoolean("isSharing") == true) {
            batch.update(
              locDoc.reference,
              mapOf(
                "isSharing" to false,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
        batch.commit().await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun updateTripSettings(
    tripId: String,
    shareLiveLocation: Boolean,
    adminOnlyChat: Boolean,
  ): Result<Unit> = runCatching {
    requireUserId()
    val docRef = db.collection("trips").document(tripId)
    try {
      docRef
        .update(
          mapOf(
            "shareLiveLocation" to shareLiveLocation,
            "adminOnlyChat" to adminOnlyChat,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun updateTripPhoto(
    tripId: String,
    photoBase64: String,
  ): Result<Unit> = runCatching {
    requireUserId()
    val docRef = db.collection("trips").document(tripId)
    val cleanPhoto = photoBase64.trim().take(175_000)
    try {
      docRef
        .update(
          mapOf(
            "photoBase64" to cleanPhoto,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun updateTripDetails(
    tripId: String,
    name: String,
    destination: String,
    startDate: String,
    endDate: String,
    estimatedBudget: Double,
  ): Result<Unit> = runCatching {
    requireUserId()
    val cleanName = name.trim().take(80)
    val cleanDest = destination.trim().take(100)
    require(cleanName.isNotEmpty()) { "Trip name is required" }
    require(cleanDest.isNotEmpty()) { "Destination is required" }
    val cleanStart = startDate.trim().ifBlank { "TBD" }.take(30)
    val cleanEnd = endDate.trim().ifBlank { "TBD" }.take(30)
    val safeBudget = estimatedBudget.takeIf { it.isFinite() }?.coerceIn(0.0, 100_000_000.0) ?: 0.0
    val docRef = db.collection("trips").document(tripId)
    try {
      docRef
        .update(
          mapOf(
            "name" to cleanName,
            "destination" to cleanDest,
            "startDate" to cleanStart,
            "endDate" to cleanEnd,
            "estimatedBudget" to safeBudget,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun updateTripPinnedItinerary(
    tripId: String,
    steps: List<String>,
  ): Result<Unit> = runCatching {
    requireUserId()
    val cleanSteps =
      steps
        .map { it.trim().take(290) }
        .filter { it.isNotEmpty() }
        .take(20)
    val docRef = db.collection("trips").document(tripId)
    try {
      docRef
        .update(
          mapOf(
            "pinnedItinerarySteps" to cleanSteps,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  // --- Trip Collaborative Packing Checklist ---

  fun observePackingItems(tripId: String, uid: String): Flow<List<PackingItem>> {
    val path = "trips/$tripId/packing_items"
    return db.collection("trips")
      .document(tripId)
      .collection("packing_items")
      .orderBy("createdAt", Query.Direction.ASCENDING)
      .limit(200)
      .snapshots()
      .map { snap ->
        snap.toObjects(PackingItem::class.java, ServerTimestampBehavior.ESTIMATE)
      }
      .flowOn(Dispatchers.Default)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  suspend fun addPackingItem(
    trip: Trip,
    title: String,
    category: String,
    assignedToUid: String = "",
    assignedToName: String = "",
  ): Result<String> = runCatching {
    val uid = requireUserId()
    val cleanTitle = title.trim().take(100)
    require(cleanTitle.isNotEmpty()) { "Item name cannot be empty" }
    val safeCategory = if (category in PACKING_CATEGORIES) category else "Essentials"
    val itemId = "pack_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val docRef = db.collection("trips").document(trip.id).collection("packing_items").document(itemId)
    val payload =
      mutableMapOf<String, Any>(
        "tripId" to trip.id,
        "title" to cleanTitle,
        "category" to safeCategory,
        "packed" to false,
        "createdBy" to uid,
        "memberUids" to trip.memberUids,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    if (assignedToUid.isNotBlank()) {
      payload["assignedToUid"] = assignedToUid.trim().take(128)
      payload["assignedToName"] = assignedToName.trim().take(80)
    }
    try {
      docRef.set(payload).await()
      itemId
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun addStarterPackingItems(trip: Trip): Result<Unit> = runCatching {
    val uid = requireUserId()
    val batch = db.batch()
    val colRef = db.collection("trips").document(trip.id).collection("packing_items")
    STARTER_PACKING_ITEMS.forEach { (title, category) ->
      val itemId = "pack_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val docRef = colRef.document(itemId)
      batch.set(
        docRef,
        mapOf(
          "tripId" to trip.id,
          "title" to title,
          "category" to category,
          "packed" to false,
          "createdBy" to uid,
          "memberUids" to trip.memberUids,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
    }
    try {
      batch.commit().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, colRef.path, auth)
      throw e
    }
  }

  suspend fun togglePackingItem(
    tripId: String,
    itemId: String,
    packed: Boolean,
  ): Result<Unit> = runCatching {
    requireUserId()
    val docRef = db.collection("trips").document(tripId).collection("packing_items").document(itemId)
    try {
      docRef
        .update(
          mapOf(
            "packed" to packed,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun deletePackingItem(
    tripId: String,
    itemId: String,
  ): Result<Unit> = runCatching {
    requireUserId()
    val docRef = db.collection("trips").document(tripId).collection("packing_items").document(itemId)
    try {
      docRef.delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
      throw e
    }
  }

  // --- Realtime Group Chat ---

  fun observeTripMessages(tripId: String, uid: String): Flow<List<TripMessage>> {
    val path = "trips/$tripId/messages"
    return db.collection("trips")
      .document(tripId)
      .collection("messages")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(120)
      .snapshots()
      .map { snap ->
        val fallbackNow = Timestamp(System.currentTimeMillis() / 1000L + 2L, 0)
        snap.toObjects(TripMessage::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedBy { it.createdAt ?: fallbackNow }
      }
      .flowOn(Dispatchers.Default)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  suspend fun sendTripMessage(
    trip: Trip,
    senderName: String,
    content: String,
    replyToId: String = "",
    replyToSenderName: String = "",
    replyToContent: String = "",
  ): Result<String> = runCatching {
    val uid = requireUserId()
    require(!trip.status.equals("completed", ignoreCase = true)) {
      "This trip is completed — chat is closed."
    }
    val cleanContent = content.trim().take(1000)
    require(cleanContent.isNotEmpty()) { "Message cannot be empty" }
    val safeSender = resolveActorName(senderName, fallback = "Traveler")
    val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val docRef = db.collection("trips").document(trip.id).collection("messages").document(msgId)
    val payload =
      mutableMapOf<String, Any>(
        "tripId" to trip.id,
        "senderId" to uid,
        "senderName" to safeSender,
        "senderInitials" to initialsFor(safeSender),
        "content" to cleanContent,
        "messageType" to "text",
        "edited" to false,
        "memberUids" to trip.memberUids,
        "seenByUids" to listOf(uid),
        "seenByEntries" to listOf("$uid::${safeSender.take(40)}"),
        "createdAt" to FieldValue.serverTimestamp(),
      )
    if (replyToId.isNotBlank()) {
      payload["replyToId"] = replyToId.trim().take(80)
      payload["replyToSenderName"] = replyToSenderName.trim().take(80)
      payload["replyToContent"] = replyToContent.trim().take(240)
    }
    awaitOptimisticWrite(
      actionLabel = "sending message",
      docPath = docRef.path,
      operationType = OperationType.CREATE,
      diagnoseOnTimeout = true,
    ) {
      docRef.set(payload)
    }
    msgId
  }

  suspend fun editTripMessage(
    tripId: String,
    messageId: String,
    newContent: String,
  ): Result<Unit> = runCatching {
    requireUserId()
    val cleanContent = newContent.trim().take(1000)
    require(cleanContent.isNotEmpty()) { "Message cannot be empty" }
    val tripRef = db.collection("trips").document(tripId)
    val docRef = tripRef.collection("messages").document(messageId)
    try {
      val tripSnap = tripRef.get().await()
      if (tripSnap.getString("status").equals("completed", ignoreCase = true)) {
        throw IllegalStateException("This trip is completed — chat is closed.")
      }
      docRef
        .update(
          mapOf(
            "content" to cleanContent,
            "edited" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: IllegalStateException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun sendTripPoll(
    trip: Trip,
    senderName: String,
    question: String,
    options: List<String>,
  ): Result<String> = runCatching {
    val uid = requireUserId()
    require(!trip.status.equals("completed", ignoreCase = true)) {
      "This trip is completed — polls are closed."
    }
    val cleanQuestion = question.trim().take(300)
    val cleanOptions =
      options
        .map { it.trim().take(120) }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(6)
    require(cleanQuestion.isNotEmpty()) { "Poll question cannot be empty" }
    require(cleanOptions.size >= 2) { "Add at least 2 poll options" }
    val safeSender = resolveActorName(senderName, fallback = "Traveler")
    val msgId = "poll_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val docRef = db.collection("trips").document(trip.id).collection("messages").document(msgId)
    val payload =
      mapOf<String, Any>(
        "tripId" to trip.id,
        "senderId" to uid,
        "senderName" to safeSender,
        "senderInitials" to initialsFor(safeSender),
        "content" to cleanQuestion,
        "messageType" to "poll",
        "edited" to false,
        "memberUids" to trip.memberUids,
        "seenByUids" to listOf(uid),
        "seenByEntries" to listOf("$uid::${safeSender.take(40)}"),
        "pollOptions" to cleanOptions,
        "pollVotes" to emptyList<String>(),
        "createdAt" to FieldValue.serverTimestamp(),
      )
    awaitOptimisticWrite(
      actionLabel = "creating poll",
      docPath = docRef.path,
      operationType = OperationType.CREATE,
      diagnoseOnTimeout = true,
    ) {
      docRef.set(payload)
    }
    msgId
  }

  suspend fun voteOnTripPoll(
    tripId: String,
    messageId: String,
    optionIndex: Int,
  ): Result<Unit> = runCatching {
    val uid = requireUserId()
    val tripRef = db.collection("trips").document(tripId)
    val docRef = tripRef.collection("messages").document(messageId)
    try {
      db.runTransaction { tx ->
        val tripSnap = tx.get(tripRef)
        if (tripSnap.getString("status").equals("completed", ignoreCase = true)) {
          throw IllegalStateException("This trip is completed — polls are closed.")
        }
        val snap = tx.get(docRef)
        val rawOptions = (snap.get("pollOptions") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        if (optionIndex !in rawOptions.indices) return@runTransaction null
        val rawVotes = (snap.get("pollVotes") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val updatedVotes = buildUpdatedPollVotes(rawVotes, uid, optionIndex, rawOptions.size)
        tx.update(
          docRef,
          mapOf(
            "pollVotes" to updatedVotes,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        null
      }.await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: IllegalStateException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun markTripMessagesSeen(
    tripId: String,
    messages: List<TripMessage>,
    viewerName: String,
  ): Result<Unit> = runCatching {
    if (FirestoreQuotaGuard.isWriteCooldownActive()) return@runCatching
    val uid = requireUserId()
    val safeName = resolveActorName(viewerName, fallback = "Traveler", maxLength = 40)
    if (attemptedSeenMessageIds.size > 2_000) {
      attemptedSeenMessageIds.clear()
    }
    val unseen =
      messages.filter { msg ->
        msg.id.isNotBlank() &&
          uid !in msg.seenByUids &&
          msg.seenByUids.size < 500 &&
          "${tripId}_${msg.id}" !in attemptedSeenMessageIds
      }
    if (unseen.isEmpty()) return@runCatching
    val targets = unseen.take(25)
    targets.forEach { msg -> attemptedSeenMessageIds.add("${tripId}_${msg.id}") }
    val batch = db.batch()
    targets.forEach { msg ->
      val msgRef = db.collection("trips").document(tripId).collection("messages").document(msg.id)
      batch.update(
        msgRef,
        mapOf(
          "seenByUids" to FieldValue.arrayUnion(uid),
          "seenByEntries" to FieldValue.arrayUnion("$uid::$safeName"),
        ),
      )
    }
    try {
      batch.commit().await()
      FirestoreQuotaGuard.markWriteSucceeded()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "trips/$tripId/messages", auth)
      throw e
    }
  }

  suspend fun deleteTripMessage(tripId: String, messageId: String): Result<Unit> = runCatching {
    requireUserId()
    val docRef = db.collection("trips").document(tripId).collection("messages").document(messageId)
    try {
      docRef.delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
      throw e
    }
  }

  suspend fun deleteTripMessagesBatch(
    tripId: String,
    messageIds: List<String>,
  ): Result<Int> = runCatching {
    requireUserId()
    val uniqueIds = messageIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    if (uniqueIds.isEmpty()) return@runCatching 0
    val messagesCollection = db.collection("trips").document(tripId).collection("messages")
    try {
      uniqueIds.chunked(450).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { msgId -> batch.delete(messagesCollection.document(msgId)) }
        batch.commit().await()
      }
      uniqueIds.size
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "trips/$tripId/messages", auth)
      throw e
    }
  }

  // --- Shared Wallet & Expenses ---

  fun observeTripExpenses(tripId: String, uid: String): Flow<List<TripExpense>> {
    val path = "trips/$tripId/expenses"
    return db.collection("trips")
      .document(tripId)
      .collection("expenses")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(200)
      .snapshots()
      .map { snap ->
        snap.toObjects(TripExpense::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
      }
      .flowOn(Dispatchers.Default)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  suspend fun addTripExpense(
    trip: Trip,
    title: String,
    category: String,
    amount: Double,
    paidByUid: String,
    paidByName: String,
    splitAmongUids: List<String>,
    receiptBase64: String = "",
  ): Result<String> = runCatching {
    val uid = requireUserId()
    val cleanTitle = title.trim().take(100)
    require(cleanTitle.isNotEmpty()) { "Expense title is required" }
    require(amount > 0.0) { "Amount must be greater than zero" }
    val safeCategory =
      if (category in listOf("Stay", "Food", "Travel", "Activity", "Other")) category else "Other"
    val splitList = splitAmongUids.ifEmpty { trip.memberUids }.distinct().take(500)
    val effectivePayerUid = uid
    val effectivePayerName = resolveActorName(paidByName, fallback = "Member")
    val cleanReceipt = receiptBase64.trim().take(175_000)
    val expId = "exp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val docRef = db.collection("trips").document(trip.id).collection("expenses").document(expId)
    val payload =
      buildMap<String, Any> {
        put("tripId", trip.id)
        put("title", cleanTitle)
        put("category", safeCategory)
        put("amount", amount)
        put("currency", trip.currency)
        put("paidByUid", effectivePayerUid)
        put("paidByName", effectivePayerName)
        put("splitAmongUids", splitList)
        put("settledByUids", listOf(effectivePayerUid))
        put("memberUids", trip.memberUids)
        put("createdBy", uid)
        if (cleanReceipt.isNotEmpty()) {
          put("receiptBase64", cleanReceipt)
        }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
    try {
      withNetworkTimeout("saving expense") {
        docRef.set(payload).await()
      }
      expId
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun updateTripExpense(
    trip: Trip,
    expense: TripExpense,
    title: String,
    category: String,
    amount: Double,
    paidByUid: String,
    paidByName: String,
    splitAmongUids: List<String>,
    receiptBase64: String,
  ): Result<Unit> = runCatching {
    val uid = requireUserId()
    val cleanTitle = title.trim().take(100)
    require(cleanTitle.isNotEmpty()) { "Expense title is required" }
    require(amount > 0.0) { "Amount must be greater than zero" }
    val safeCategory =
      if (category in listOf("Stay", "Food", "Travel", "Activity", "Other")) category else "Other"
    val splitList = splitAmongUids.ifEmpty { trip.memberUids }.distinct().take(500)
    val effectivePayerUid = expense.paidByUid.trim().ifBlank { uid }
    val effectivePayerName =
      when {
        effectivePayerUid == "SHARED_WALLET" -> expense.paidByName.ifBlank { "Shared Wallet" }
        effectivePayerUid == uid ->
          resolveActorName(expense.paidByName.ifBlank { paidByName }, fallback = "Member")
        else -> expense.paidByName.trim().ifBlank { paidByName.trim().ifBlank { "Member" } }.take(80)
      }
    val cleanReceipt = receiptBase64.trim().take(175_000)
    val expRef =
      db.collection("trips").document(trip.id).collection("expenses").document(expense.id)
    val updates =
      mapOf(
        "title" to cleanTitle,
        "category" to safeCategory,
        "amount" to amount,
        "paidByUid" to effectivePayerUid,
        "paidByName" to effectivePayerName,
        "splitAmongUids" to splitList,
        "receiptBase64" to cleanReceipt,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      withNetworkTimeout("updating expense") {
        expRef.update(updates).await()
      }
      if (expense.linkedTxId.isNotBlank()) {
        val txRef =
          db.collection("trips")
            .document(trip.id)
            .collection("wallet_transactions")
            .document(expense.linkedTxId)
        runCatching {
          withNetworkTimeout("syncing payment history") {
            txRef
              .update(
                mapOf(
                  "title" to cleanTitle,
                  "category" to safeCategory,
                  "amount" to amount,
                )
              )
              .await()
          }
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, expRef.path, auth)
      throw e
    }
  }

  suspend fun deleteTripExpense(expense: TripExpense): Result<Unit> = runCatching {
    requireUserId()
    val tripRef = db.collection("trips").document(expense.tripId)
    val expRef = tripRef.collection("expenses").document(expense.id)
    val batch = db.batch()
    batch.delete(expRef)
    if (expense.linkedTxId.isNotBlank()) {
      batch.delete(tripRef.collection("wallet_transactions").document(expense.linkedTxId))
    }
    try {
      withNetworkTimeout("deleting expense") {
        batch.commit().await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, expRef.path, auth)
      throw e
    }
  }

  suspend fun deleteWalletTransaction(tx: WalletTransaction): Result<Unit> = runCatching {
    requireUserId()
    val tripRef = db.collection("trips").document(tx.tripId)
    val txRef = tripRef.collection("wallet_transactions").document(tx.id)
    val batch = db.batch()
    batch.delete(txRef)
    if (tx.linkedExpenseId.isNotBlank()) {
      batch.delete(tripRef.collection("expenses").document(tx.linkedExpenseId))
    }
    try {
      withNetworkTimeout("deleting payment") {
        batch.commit().await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, txRef.path, auth)
      throw e
    }
  }

  fun observeTripMemberUpis(tripId: String, uid: String): Flow<Map<String, String>> {
    val path = "trips/$tripId/member_upi"
    return db.collection("trips")
      .document(tripId)
      .collection("member_upi")
      .limit(500)
      .snapshots()
      .map { snap ->
        snap.toObjects(MemberUpiRecord::class.java, ServerTimestampBehavior.ESTIMATE)
          .filter { it.uid.isNotBlank() && it.upiId.trim().contains("@") }
          .associate { it.uid to it.upiId.trim() }
      }
      .flowOn(Dispatchers.Default)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  suspend fun syncTripMemberUpi(
    trip: Trip,
    displayName: String,
    upiId: String,
  ): Result<Unit> = runCatching {
    val uid = requireUserId()
    if (uid !in trip.memberUids) return@runCatching
    val cleanUpi = upiId.trim().take(100)
    val docRef = db.collection("trips").document(trip.id).collection("member_upi").document(uid)
    if (!cleanUpi.contains("@") || cleanUpi.length < 3) {
      runCatching {
        withNetworkTimeout("clearing trip UPI") {
          docRef.delete().await()
        }
      }
      return@runCatching
    }
    val payload =
      mapOf(
        "tripId" to trip.id,
        "uid" to uid,
        "displayName" to resolveActorName(displayName, fallback = "Traveler"),
        "upiId" to cleanUpi,
        "memberUids" to trip.memberUids,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      withNetworkTimeout("syncing crew UPI") {
        docRef.set(payload).await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
      throw e
    }
  }

  suspend fun toggleExpenseSettled(expense: TripExpense): Result<Unit> = runCatching {
    val uid = requireUserId()
    val settledOp =
      if (uid in expense.settledByUids) {
        FieldValue.arrayRemove(uid)
      } else {
        FieldValue.arrayUnion(uid)
      }
    val docRef =
      db.collection("trips").document(expense.tripId).collection("expenses").document(expense.id)
    try {
      withNetworkTimeout("updating expense settlement") {
        docRef
          .update(
            mapOf(
              "settledByUids" to settledOp,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  // --- Shared Wallet Pool & Gateway Audit Ledger ---

  fun observeWalletTransactions(tripId: String, uid: String): Flow<List<WalletTransaction>> {
    val path = "trips/$tripId/wallet_transactions"
    return db.collection("trips")
      .document(tripId)
      .collection("wallet_transactions")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(250)
      .snapshots()
      .map { snap ->
        snap.toObjects(WalletTransaction::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
      }
      .flowOn(Dispatchers.Default)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  suspend fun topUpSharedWallet(
    trip: Trip,
    actorName: String,
    amount: Double,
    paymentChannel: String,
    payeeUpiId: String = "",
    note: String = "Pool Contribution",
  ): Result<String> = runCatching {
    val uid = requireUserId()
    require(amount > 0.0) { "Amount must be greater than zero" }
    val cleanTitle = note.trim().ifBlank { "Pool Contribution" }.take(100)
    val safeActor = resolveActorName(actorName, fallback = "Traveler")
    val safeChannel =
      if (paymentChannel in listOf("SHARED_POOL", "UPI_GATEWAY", "CASH_LOG")) {
        paymentChannel
      } else {
        "SHARED_POOL"
      }
    val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val refCode = "TRM-${UUID.randomUUID().toString().replace("-", "").take(8).uppercase()}"
    val docRef =
      db.collection("trips").document(trip.id).collection("wallet_transactions").document(txId)
    val payload =
      mapOf(
        "tripId" to trip.id,
        "txType" to "TOP_UP",
        "paymentChannel" to safeChannel,
        "title" to cleanTitle,
        "category" to "Pool",
        "amount" to amount,
        "currency" to trip.currency,
        "actorUid" to uid,
        "actorName" to safeActor,
        "payeeName" to "Shared Trip Pool",
        "payeeUpiId" to payeeUpiId.trim().take(100),
        "counterpartyUid" to "",
        "referenceCode" to refCode,
        "status" to "COMPLETED",
        "memberUids" to trip.memberUids,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    try {
      withNetworkTimeout("adding funds to wallet") {
        docRef.set(payload).await()
      }
      txId
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun payViaSharedWallet(
    trip: Trip,
    actorName: String,
    title: String,
    category: String,
    amount: Double,
    paymentChannel: String,
    payeeName: String,
    payeeUpiId: String,
    splitAmongUids: List<String>,
    deductFromPool: Boolean,
    upiTxnId: String = "",
    verificationSource: String = "SELF_LOGGED",
    paidByUid: String = "",
    paidByName: String = "",
    receiptBase64: String = "",
  ): Result<String> = runCatching {
    val uid = requireUserId()
    val cleanTitle = title.trim().take(100)
    require(cleanTitle.isNotEmpty()) { "Payment title is required" }
    require(amount > 0.0) { "Amount must be greater than zero" }

    val safeActor = resolveActorName(actorName, fallback = "Traveler")
    val effectivePayerUid = uid
    val effectivePayerName = safeActor
    val safePayee = payeeName.trim().ifBlank { cleanTitle }.take(80)
    val safeCategory =
      if (category in listOf("Stay", "Food", "Travel", "Activity", "Other")) category else "Other"
    val safeChannel =
      if (paymentChannel in listOf("SHARED_POOL", "UPI_GATEWAY", "CASH_LOG")) {
        paymentChannel
      } else {
        "CASH_LOG"
      }
    val cleanUpiTxnId = upiTxnId.trim().take(80)
    val safeVerificationSource =
      when {
        verificationSource in listOf("UPI_APP_VERIFIED", "UTR_RECORDED", "SELF_LOGGED", "SHARED_POOL") ->
          verificationSource
        deductFromPool || safeChannel == "SHARED_POOL" -> "SHARED_POOL"
        cleanUpiTxnId.isNotBlank() -> "UTR_RECORDED"
        else -> "SELF_LOGGED"
      }
    val splitList = splitAmongUids.ifEmpty { trip.memberUids }.distinct().take(500)
    val cleanReceipt = receiptBase64.trim().take(175_000)

    val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val expId = "exp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val refCode = "TRM-${UUID.randomUUID().toString().replace("-", "").take(8).uppercase()}"

    val tripRef = db.collection("trips").document(trip.id)
    val txRef = tripRef.collection("wallet_transactions").document(txId)
    val expRef = tripRef.collection("expenses").document(expId)

    val txPayload =
      mapOf(
        "tripId" to trip.id,
        "txType" to if (deductFromPool) "WALLET_PAY" else "DIRECT_PAY",
        "paymentChannel" to safeChannel,
        "title" to cleanTitle,
        "category" to safeCategory,
        "amount" to amount,
        "currency" to trip.currency,
        "actorUid" to uid,
        "actorName" to safeActor,
        "payeeName" to safePayee,
        "payeeUpiId" to payeeUpiId.trim().take(100),
        "counterpartyUid" to "",
        "referenceCode" to refCode,
        "upiTxnId" to cleanUpiTxnId,
        "verificationSource" to safeVerificationSource,
        "linkedExpenseId" to expId,
        "status" to "COMPLETED",
        "memberUids" to trip.memberUids,
        "createdAt" to FieldValue.serverTimestamp(),
      )

    val expPayload =
      buildMap<String, Any> {
        put("tripId", trip.id)
        put("title", cleanTitle)
        put("category", safeCategory)
        put("amount", amount)
        put("currency", trip.currency)
        put("paidByUid", if (deductFromPool) "SHARED_WALLET" else effectivePayerUid)
        put("paidByName", if (deductFromPool) "Shared Wallet ($safeActor)" else effectivePayerName)
        put("splitAmongUids", splitList)
        put("settledByUids", if (deductFromPool) trip.memberUids.take(500) else listOf(effectivePayerUid))
        put("memberUids", trip.memberUids)
        put("createdBy", uid)
        put("linkedTxId", txId)
        if (cleanReceipt.isNotEmpty()) {
          put("receiptBase64", cleanReceipt)
        }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }

    val batch = db.batch()
    batch.set(txRef, txPayload)
    batch.set(expRef, expPayload)
    try {
      withNetworkTimeout("recording wallet payment") {
        batch.commit().await()
      }
      refCode
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, txRef.path, auth)
      throw e
    }
  }

  suspend fun recordWalletSettlement(
    trip: Trip,
    actorName: String,
    counterpartyUid: String,
    counterpartyName: String,
    amount: Double,
    paymentChannel: String,
    payeeUpiId: String = "",
    upiTxnId: String = "",
    verificationSource: String = "SELF_LOGGED",
  ): Result<String> = runCatching {
    val uid = requireUserId()
    require(amount > 0.0) { "Settlement amount must be greater than zero" }
    val safeActor = resolveActorName(actorName, fallback = "Traveler")
    val safePayee = counterpartyName.trim().ifBlank { "Crew Member" }.take(80)
    val safeChannel =
      if (paymentChannel in listOf("SHARED_POOL", "UPI_GATEWAY", "CASH_LOG")) {
        paymentChannel
      } else {
        "UPI_GATEWAY"
      }
    val cleanUpiTxnId = upiTxnId.trim().take(80)
    val safeVerificationSource =
      when {
        verificationSource in listOf("UPI_APP_VERIFIED", "UTR_RECORDED", "SELF_LOGGED", "SHARED_POOL") ->
          verificationSource
        safeChannel == "SHARED_POOL" -> "SHARED_POOL"
        cleanUpiTxnId.isNotBlank() -> "UTR_RECORDED"
        else -> "SELF_LOGGED"
      }
    val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val refCode = "TRM-${UUID.randomUUID().toString().replace("-", "").take(8).uppercase()}"
    val docRef =
      db.collection("trips").document(trip.id).collection("wallet_transactions").document(txId)
    val payload =
      mapOf(
        "tripId" to trip.id,
        "txType" to "SETTLEMENT",
        "paymentChannel" to safeChannel,
        "title" to "Dues Settled with $safePayee",
        "category" to "Settlement",
        "amount" to amount,
        "currency" to trip.currency,
        "actorUid" to uid,
        "actorName" to safeActor,
        "payeeName" to safePayee,
        "payeeUpiId" to payeeUpiId.trim().take(100),
        "counterpartyUid" to counterpartyUid.trim().take(128),
        "referenceCode" to refCode,
        "upiTxnId" to cleanUpiTxnId,
        "verificationSource" to safeVerificationSource,
        "status" to "COMPLETED",
        "memberUids" to trip.memberUids,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    try {
      withNetworkTimeout("recording settlement") {
        docRef.set(payload).await()
      }
      refCode
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
      throw e
    }
  }

  // --- Live Location Sharing ---

  fun observeTripLocations(tripId: String, uid: String): Flow<List<LiveLocation>> {
    val path = "trips/$tripId/locations"
    return db.collection("trips")
      .document(tripId)
      .collection("locations")
      .limit(100)
      .snapshots()
      .map { snap ->
        snap.toObjects(LiveLocation::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
      }
      .flowOn(Dispatchers.Default)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  suspend fun publishLiveLocation(
    trip: Trip,
    displayName: String,
    latitude: Double,
    longitude: Double,
    accuracyMeters: Double,
    isSharing: Boolean,
    diagnoseOnTimeout: Boolean = true,
  ): Result<WriteSyncState> = runCatching {
    val uid = requireUserId()
    if (isSharing) {
      require(!trip.status.equals("completed", ignoreCase = true)) {
        "This trip is completed — live location sharing has ended."
      }
    }
    val docRef = db.collection("trips").document(trip.id).collection("locations").document(uid)
    val payload =
      mapOf(
        "tripId" to trip.id,
        "uid" to uid,
        "displayName" to resolveActorName(displayName, fallback = "Traveler"),
        "latitude" to latitude.coerceIn(-90.0, 90.0),
        "longitude" to longitude.coerceIn(-180.0, 180.0),
        "accuracyMeters" to accuracyMeters.coerceIn(0.0, 50000.0),
        "isSharing" to isSharing,
        "memberUids" to trip.memberUids,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    awaitOptimisticWrite(
      actionLabel = "updating live location",
      docPath = docRef.path,
      operationType = OperationType.WRITE,
      diagnoseOnTimeout = diagnoseOnTimeout,
    ) {
      docRef.set(payload)
    }
  }

  // --- Budget Estimator ---

  fun observeBudgetEstimates(uid: String): Flow<List<BudgetEstimate>> {
    val path = "users/$uid/budget_estimates"
    return db.collection("users")
      .document(uid)
      .collection("budget_estimates")
      .limit(100)
      .snapshots()
      .map { snap ->
        snap.toObjects(BudgetEstimate::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
      }
      .flowOn(Dispatchers.IO)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  suspend fun saveBudgetEstimate(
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
  ): Result<String> = runCatching {
    val uid = requireUserId()
    val safeDays = days.coerceIn(1, 365)
    val safeTravelers = travelersCount.coerceIn(1, 100)
    val safeBuffer = bufferPercent.coerceIn(0, 100)
    val baseCost =
      transportCost +
        (stayPerNight * safeDays) +
        (foodPerDay * safeDays * safeTravelers) +
        activitiesCost
    val totalCost = baseCost * (1.0 + safeBuffer / 100.0)
    val perPerson = totalCost / safeTravelers
    val estId = "est_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val docRef =
      db.collection("users").document(uid).collection("budget_estimates").document(estId)
    val payload =
      mapOf(
        "userId" to uid,
        "title" to title.trim().ifBlank { "Trip Budget" }.take(80),
        "destination" to destination.trim().ifBlank { "Anywhere" }.take(100),
        "days" to safeDays,
        "travelersCount" to safeTravelers,
        "transportCost" to transportCost.coerceAtLeast(0.0),
        "stayPerNight" to stayPerNight.coerceAtLeast(0.0),
        "foodPerDay" to foodPerDay.coerceAtLeast(0.0),
        "activitiesCost" to activitiesCost.coerceAtLeast(0.0),
        "bufferPercent" to safeBuffer,
        "currency" to currency,
        "totalCost" to totalCost,
        "perPersonCost" to perPerson,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      docRef.set(payload).await()
      estId
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun deleteBudgetEstimate(estimateId: String): Result<Unit> = runCatching {
    val uid = requireUserId()
    val docRef =
      db.collection("users").document(uid).collection("budget_estimates").document(estimateId)
    try {
      docRef.delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
      throw e
    }
  }

  // --- Saved Explore Itineraries in Profile ---

  fun observeSavedItineraries(uid: String): Flow<List<SavedItinerary>> {
    val path = "users/$uid/saved_itineraries"
    return db.collection("users")
      .document(uid)
      .collection("saved_itineraries")
      .limit(100)
      .snapshots()
      .map { snap ->
        snap.toObjects(SavedItinerary::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
      }
      .flowOn(Dispatchers.IO)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  suspend fun saveDestinationItinerary(
    placeId: String,
    placeName: String,
    region: String,
    bestSeason: String,
    budgetHint: String,
    highlight: String,
    coverKey: String,
    photoUrl: String,
    itinerarySteps: List<String>,
  ): Result<String> = runCatching {
    val uid = requireUserId()
    val safeDocId =
      normalizeSavedItineraryId(placeId)
        .ifBlank { "itin_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
    val safeName = placeName.trim().take(120)
    require(safeName.isNotEmpty()) { "Destination name is required" }
    val safeCover = if (coverKey in listOf("mountains", "coast", "hero")) coverKey else "mountains"
    val safePhotoUrl = sanitizeItineraryPhotoUrl(photoUrl)
    val cleanSteps =
      itinerarySteps
        .map { it.trim().take(280) }
        .filter { it.isNotEmpty() }
        .take(20)

    val docRef =
      db.collection("users").document(uid).collection("saved_itineraries").document(safeDocId)
    val payload =
      mapOf(
        "userId" to uid,
        "placeName" to safeName,
        "region" to region.trim().take(120),
        "bestSeason" to bestSeason.trim().take(60),
        "budgetHint" to budgetHint.trim().take(60),
        "highlight" to highlight.trim().take(300),
        "coverKey" to safeCover,
        "photoUrl" to safePhotoUrl,
        "itinerarySteps" to cleanSteps,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    try {
      val existing = runCatching { docRef.get().await() }.getOrNull()
      val canUpdateExisting =
        existing != null &&
          existing.exists() &&
          existing.getString("userId") == uid &&
          existing.getTimestamp("createdAt") != null
      if (canUpdateExisting) {
        docRef
          .update(
            mapOf(
              "placeName" to safeName,
              "region" to region.trim().take(120),
              "bestSeason" to bestSeason.trim().take(60),
              "budgetHint" to budgetHint.trim().take(60),
              "highlight" to highlight.trim().take(300),
              "coverKey" to safeCover,
              "photoUrl" to safePhotoUrl,
              "itinerarySteps" to cleanSteps,
            )
          )
          .await()
      } else {
        docRef.set(payload).await()
      }
      safeDocId
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun removeSavedItinerary(itineraryId: String): Result<Unit> = runCatching {
    val uid = requireUserId()
    val safeDocId = normalizeSavedItineraryId(itineraryId)
    require(safeDocId.isNotEmpty()) { "Invalid itinerary ID" }
    val docRef =
      db.collection("users").document(uid).collection("saved_itineraries").document(safeDocId)
    try {
      docRef.delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
      throw e
    }
  }

  // --- Community Travel Lounge (24-Hour Disappearing Messages) ---

  fun observeCommunityFeed(uid: String): Flow<CommunityFeedSnapshot> {
    val path = "community_posts"
    return db.collection(path)
      .whereEqualTo("visibility", "public")
      .limit(120)
      .snapshots()
      .map { snap ->
        val nowMillis = System.currentTimeMillis()
        val fallbackNow = Timestamp(nowMillis / 1000L + 2L, 0)
        val allPosts = snap.toObjects(CommunityPost::class.java, ServerTimestampBehavior.ESTIMATE)
        val active = ArrayList<CommunityPost>(allPosts.size)
        val expiredIds = ArrayList<String>()
        for (post in allPosts) {
          if (post.isExpired(nowMillis)) {
            if (post.id.isNotBlank() && (nowMillis - post.effectiveExpiresAtMillis()) >= 5_000L) {
              expiredIds.add(post.id)
            }
          } else {
            active.add(post)
          }
        }
        active.sortBy { it.createdAt ?: fallbackNow }
        CommunityFeedSnapshot(activePosts = active, expiredPostIds = expiredIds)
      }
      .flowOn(Dispatchers.Default)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  fun observeCommunityPosts(uid: String): Flow<List<CommunityPost>> =
    observeCommunityFeed(uid).map { it.activePosts }

  suspend fun publishCommunityPost(
    authorName: String,
    destinationTag: String,
    content: String,
    replyToId: String = "",
    replyToAuthorName: String = "",
    replyToContent: String = "",
    mentionedUserIds: List<String> = emptyList(),
    mentionedUserNames: List<String> = emptyList(),
  ): Result<String> = runCatching {
    val uid = requireUserId()
    val cleanContent = content.trim().take(500)
    val cleanTag = destinationTag.trim().ifBlank { "Travel Tip" }.take(40)
    require(cleanContent.isNotEmpty()) { "Post cannot be empty" }
    require(!CommunityModeration.inspect(cleanTag, cleanContent).isAbusive) {
      "Abusive language is not allowed in Community Chat."
    }
    val safeAuthor = resolveActorName(authorName, fallback = "Traveler")
    val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val docRef = db.collection("community_posts").document(postId)
    val pairedMentions =
      mentionedUserIds
        .mapIndexedNotNull { idx, rawUid ->
          val cleanMentionUid = rawUid.trim()
          if (cleanMentionUid.isBlank() || cleanMentionUid == uid) return@mapIndexedNotNull null
          val cleanMentionName =
            mentionedUserNames.getOrNull(idx)?.trim()?.take(40).orEmpty().ifBlank { "Traveler" }
          cleanMentionUid to cleanMentionName
        }
        .distinctBy { it.first }
        .take(10)
    // Omit client-clock expiresAt so 24h TTL is derived strictly from server-authoritative createdAt
    // (immune to device clock skew >2h triggering PERMISSION_DENIED).
    val payload =
      mutableMapOf<String, Any>(
        "authorId" to uid,
        "authorName" to safeAuthor,
        "authorInitials" to initialsFor(safeAuthor),
        "destinationTag" to cleanTag,
        "content" to cleanContent,
        "edited" to false,
        "seenByUids" to listOf(uid),
        "seenByEntries" to listOf("$uid::${safeAuthor.take(40)}"),
        "visibility" to "public",
        "createdAt" to FieldValue.serverTimestamp(),
      )
    if (replyToId.isNotBlank()) {
      payload["replyToId"] = replyToId.trim().take(80)
      payload["replyToAuthorName"] = replyToAuthorName.trim().take(80)
      payload["replyToContent"] = replyToContent.trim().take(240)
    }
    if (pairedMentions.isNotEmpty()) {
      payload["mentionedUserIds"] = pairedMentions.map { it.first }
      payload["mentionedUserNames"] = pairedMentions.map { it.second }
    }
    awaitOptimisticWrite(
      actionLabel = "posting community message",
      docPath = docRef.path,
      operationType = OperationType.CREATE,
      diagnoseOnTimeout = true,
    ) {
      docRef.set(payload)
    }
    postId
  }

  suspend fun editCommunityPost(
    postId: String,
    destinationTag: String,
    newContent: String,
    mentionedUserIds: List<String> = emptyList(),
    mentionedUserNames: List<String> = emptyList(),
  ): Result<Unit> = runCatching {
    val uid = requireUserId()
    val cleanContent = newContent.trim().take(500)
    val cleanTag = destinationTag.trim().ifBlank { "Travel Tip" }.take(40)
    require(cleanContent.isNotEmpty()) { "Post cannot be empty" }
    require(!CommunityModeration.inspect(cleanTag, cleanContent).isAbusive) {
      "Abusive language is not allowed in Community Chat."
    }
    val pairedMentions =
      mentionedUserIds
        .mapIndexedNotNull { idx, rawUid ->
          val cleanMentionUid = rawUid.trim()
          if (cleanMentionUid.isBlank() || cleanMentionUid == uid) return@mapIndexedNotNull null
          val cleanMentionName =
            mentionedUserNames.getOrNull(idx)?.trim()?.take(40).orEmpty().ifBlank { "Traveler" }
          cleanMentionUid to cleanMentionName
        }
        .distinctBy { it.first }
        .take(10)
    val docRef = db.collection("community_posts").document(postId)
    try {
      docRef
        .update(
          mapOf(
            "destinationTag" to cleanTag,
            "content" to cleanContent,
            "mentionedUserIds" to pairedMentions.map { it.first },
            "mentionedUserNames" to pairedMentions.map { it.second },
            "edited" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun markCommunityPostsSeen(
    posts: List<CommunityPost>,
    viewerName: String,
  ): Result<Unit> = runCatching {
    if (FirestoreQuotaGuard.isWriteCooldownActive()) return@runCatching
    val uid = requireUserId()
    val safeName = resolveActorName(viewerName, fallback = "Traveler", maxLength = 40)
    if (attemptedSeenPostIds.size > 2_000) {
      attemptedSeenPostIds.clear()
    }
    val unseen =
      posts.filter { post ->
        post.id.isNotBlank() &&
          uid !in post.seenByUids &&
          post.seenByUids.size < 50 &&
          post.id !in attemptedSeenPostIds
      }
    if (unseen.isEmpty()) return@runCatching
    val targets = unseen.take(8)
    targets.forEach { post -> attemptedSeenPostIds.add(post.id) }
    val batch = db.batch()
    targets.forEach { post ->
      val postRef = db.collection("community_posts").document(post.id)
      batch.update(
        postRef,
        mapOf(
          "seenByUids" to FieldValue.arrayUnion(uid),
          "seenByEntries" to FieldValue.arrayUnion("$uid::$safeName"),
        ),
      )
    }
    try {
      batch.commit().await()
      FirestoreQuotaGuard.markWriteSucceeded()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "community_posts", auth)
      throw e
    }
  }

  suspend fun deleteCommunityPost(postId: String): Result<Unit> = runCatching {
    requireUserId()
    val docRef = db.collection("community_posts").document(postId)
    try {
      docRef.delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
      throw e
    }
  }

  suspend fun deleteCommunityPostsBatch(postIds: List<String>): Result<Int> = runCatching {
    requireUserId()
    val uniqueIds = postIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    if (uniqueIds.isEmpty()) return@runCatching 0
    val postsCollection = db.collection("community_posts")
    try {
      uniqueIds.chunked(450).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { postId -> batch.delete(postsCollection.document(postId)) }
        batch.commit().await()
      }
      uniqueIds.size
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "community_posts", auth)
      throw e
    }
  }

  suspend fun purgeExpiredCommunityPosts(postIds: List<String>): Result<Int> = runCatching {
    requireUserId()
    val uniqueIds = postIds.filter { it.isNotBlank() }.distinct().take(50)
    if (uniqueIds.isEmpty()) return@runCatching 0
    val batch = db.batch()
    uniqueIds.forEach { postId ->
      batch.delete(db.collection("community_posts").document(postId))
    }
    batch.commit().await()
    uniqueIds.size
  }

  // --- Public Travel Stories (24-Hour TTL + Viewer Tracking) ---

  fun observeTravelStoriesFeed(uid: String): Flow<TravelStoryFeedSnapshot> {
    val path = "travel_stories"
    return db.collection(path)
      .whereEqualTo("visibility", "public")
      .limit(45)
      .snapshots()
      .map { snap ->
        val nowMillis = System.currentTimeMillis()
        val allStories = snap.toObjects(TravelStory::class.java, ServerTimestampBehavior.ESTIMATE)
        val active = ArrayList<TravelStory>(allStories.size)
        val expiredOwn = ArrayList<String>()
        for (story in allStories) {
          val expMillis =
            story.expiresAt?.toDate()?.time
              ?: story.createdAt?.toDate()?.time?.plus(24L * 60 * 60 * 1000)
              ?: (nowMillis + 24L * 60 * 60 * 1000)
          if (expMillis > nowMillis) {
            active.add(story)
          } else if (story.authorId == uid && story.id.isNotBlank()) {
            expiredOwn.add(story.id)
          }
        }
        active.sortByDescending { it.createdAt ?: Timestamp(0, 0) }
        TravelStoryFeedSnapshot(activeStories = active, expiredOwnStoryIds = expiredOwn)
      }
      .flowOn(Dispatchers.Default)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  fun observeTravelStories(uid: String): Flow<List<TravelStory>> =
    observeTravelStoriesFeed(uid).map { it.activeStories }

  suspend fun publishTravelStory(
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
    resharedFromStoryId: String = "",
    resharedFromAuthorId: String = "",
    resharedFromAuthorName: String = "",
    videoUrl: String = "",
    preEncodedVideoChunks: List<String> = emptyList(),
  ): Result<String> = runCatching {
    val uid = requireUserId()
    val hasMedia =
      photoBase64.isNotBlank() ||
        videoBase64.isNotBlank() ||
        localVideoUri.isNotBlank() ||
        videoUrl.isNotBlank() ||
        preEncodedVideoChunks.isNotEmpty()
    val hasMusic = musicTitle.isNotBlank() || musicUri.isNotBlank()
    val cleanLocation = location.trim().ifBlank { "Story" }.take(80)
    val cleanCaption =
      caption
        .trim()
        .ifBlank {
          when {
            musicTitle.isNotBlank() -> "♪ ${musicTitle.trim()}"
            hasMedia -> "Shared a story"
            else -> ""
          }
        }
        .take(300)
    require(cleanCaption.isNotEmpty() || hasMedia || hasMusic) { "Story content cannot be empty" }
    val safeName = resolveActorName(authorName, fallback = "Traveler")
    val safeMood =
      if (moodTag in listOf("Adventure", "Scenic", "Food", "Roadtrip", "Culture")) {
        moodTag
      } else {
        "Adventure"
      }
    val safeCover = if (coverKey in listOf("mountains", "coast", "hero")) coverKey else "mountains"
    val safeMediaType = if (mediaType == "video") "video" else "photo"
    val safeMusicStyle = com.example.ui.components.sanitizeStoryMusicStyle(musicStyle)
    val safeMusicStartMs = musicStartMs.coerceIn(0L, 3_600_000L)
    val safeMusicClipDurationMs =
      musicClipDurationMs.coerceIn(
        com.example.ui.components.STORY_CLIP_MIN_MS,
        com.example.ui.components.STORY_MAX_DURATION_MS,
      )
    val cleanLyricLine = musicLyricLine.trim().take(180)
    val pairedMentions =
      mentionedUserIds
        .mapIndexedNotNull { idx, rawUid ->
          val cleanUid = rawUid.trim()
          if (cleanUid.isEmpty() || cleanUid == uid) null
          else {
            val cleanMentionName =
              mentionedUserNames.getOrNull(idx)?.trim().orEmpty().ifBlank { "Traveler" }.take(60)
            cleanUid to cleanMentionName
          }
        }
        .distinctBy { it.first }
        .take(15)
    val cleanMentionIds = pairedMentions.map { it.first }
    val cleanMentionNames = pairedMentions.map { it.second }

    val storyId = "story_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val docRef = db.collection("travel_stories").document(storyId)
    val expiresDate = java.util.Date(System.currentTimeMillis() + 24L * 60 * 60 * 1000)
    val payload =
      mutableMapOf<String, Any>(
        "authorId" to uid,
        "authorName" to safeName,
        "authorInitials" to initialsFor(safeName),
        "location" to cleanLocation,
        "caption" to cleanCaption,
        "moodTag" to safeMood,
        "coverKey" to safeCover,
        "mediaType" to safeMediaType,
        "musicStyle" to safeMusicStyle,
        "musicStartMs" to safeMusicStartMs,
        "musicClipDurationMs" to safeMusicClipDurationMs,
        "muteOriginalAudio" to muteOriginalAudio,
        "viewedByUids" to emptyList<String>(),
        "viewerEntries" to emptyList<String>(),
        "likedByUids" to emptyList<String>(),
        "likerEntries" to emptyList<String>(),
        "visibility" to "public",
        "createdAt" to FieldValue.serverTimestamp(),
        "expiresAt" to Timestamp(expiresDate),
      )
    if (cleanMentionIds.isNotEmpty()) {
      payload["mentionedUserIds"] = cleanMentionIds
      payload["mentionedUserNames"] = cleanMentionNames
    }
    val cleanReshareStoryId = resharedFromStoryId.trim().take(128)
    val cleanReshareAuthorId = resharedFromAuthorId.trim().take(128)
    val cleanReshareAuthorName = resharedFromAuthorName.trim().take(80)
    if (cleanReshareStoryId.isNotBlank() && cleanReshareAuthorId.isNotBlank()) {
      payload["resharedFromStoryId"] = cleanReshareStoryId
      payload["resharedFromAuthorId"] = cleanReshareAuthorId
      if (cleanReshareAuthorName.isNotBlank()) {
        payload["resharedFromAuthorName"] = cleanReshareAuthorName
      }
    }
    if (cleanLyricLine.isNotBlank()) {
      payload["musicLyricLine"] = cleanLyricLine
    }
    if (photoBase64.isNotBlank()) {
      payload["photoBase64"] = photoBase64.take(720_000)
    }
    if (videoBase64.isNotBlank()) {
      payload["videoBase64"] = videoBase64.take(595_000)
    }
    val cleanVideoUrl = videoUrl.trim()
    if (cleanVideoUrl.startsWith("https://") && cleanVideoUrl.length <= 2000) {
      payload["videoUrl"] = cleanVideoUrl
    }
    if (localVideoUri.isNotBlank()) {
      payload["localVideoUri"] = localVideoUri.trim().take(380)
    }

    // Cloud video upload directly via chunked Firestore video_chunks subcollection
    // (avoids 18s stall against unprovisioned Firebase Storage and works cross-device immediately).
    var videoChunksToUpload: List<String> = preEncodedVideoChunks.take(20)
    if (videoChunksToUpload.isNotEmpty()) {
      payload["videoChunkCount"] = videoChunksToUpload.size
    } else if (safeMediaType == "video" && localVideoUri.startsWith("file://") && videoBase64.isBlank()) {
      val localFile = runCatching { File(Uri.parse(localVideoUri).path.orEmpty()) }.getOrNull()
      if (localFile != null && localFile.exists() && localFile.length() in 1L..STORY_VIDEO_MAX_CHUNK_FALLBACK_BYTES) {
        videoChunksToUpload = withContext(Dispatchers.IO) { encodeVideoFileToChunks(localFile) }
        if (videoChunksToUpload.isNotEmpty()) {
          payload["videoChunkCount"] = videoChunksToUpload.size
        }
      }
    }

    if (musicTitle.isNotBlank()) {
      payload["musicTitle"] = musicTitle.trim().take(80)
    }
    if (musicArtist.isNotBlank()) {
      payload["musicArtist"] = musicArtist.trim().take(80)
    }
    val cleanMusicUri = musicUri.trim()
    if (cleanMusicUri.isNotBlank() && cleanMusicUri.length <= 2000) {
      payload["musicUri"] = cleanMusicUri
    }
    try {
      try {
        withNetworkTimeout("uploading story", timeoutMs = 20_000L) {
          docRef.set(payload).await()
        }
      } catch (permErr: FirebaseFirestoreException) {
        if (permErr.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw permErr
        // Recover cleanly if phone clock is >2h ahead of server time (causing expiresAt > request.time + 26h)
        val userRef = db.collection("users").document(uid)
        runCatching {
          withTimeoutOrNull(4_000L) {
            userRef.update("updatedAt", FieldValue.serverTimestamp()).await()
          }
        }
        val serverNowMs =
          runCatching {
            withTimeoutOrNull(4_000L) {
              userRef.get(Source.SERVER).await().getTimestamp("updatedAt")?.toDate()?.time
            }
          }.getOrNull()
        if (serverNowMs != null) {
          payload["expiresAt"] = Timestamp(java.util.Date(serverNowMs + 24L * 60L * 60L * 1000L))
          withNetworkTimeout("uploading story", timeoutMs = 20_000L) {
            docRef.set(payload).await()
          }
        } else {
          throw permErr
        }
      }
      if (videoChunksToUpload.isNotEmpty()) {
        val chunksCollection = docRef.collection("video_chunks")
        videoChunksToUpload.chunked(4).forEachIndexed { batchIdx, slice ->
          val batch = db.batch()
          slice.forEachIndexed { offset, chunkData ->
            val chunkIndex = batchIdx * 4 + offset
            batch.set(
              chunksCollection.document("chunk_$chunkIndex"),
              mapOf("chunkIndex" to chunkIndex, "data" to chunkData),
            )
          }
          withNetworkTimeout("uploading story video clip", timeoutMs = 20_000L) {
            batch.commit().await()
          }
        }
      }
      storyId
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun reshareTravelStory(
    originalStory: TravelStory,
    authorName: String,
  ): Result<String> = runCatching {
    val uid = requireUserId()
    require(originalStory.id.isNotBlank() && originalStory.authorId.isNotBlank()) {
      "Original story is unavailable"
    }
    require(originalStory.authorId != uid && uid in originalStory.mentionedUserIds) {
      "Only users mentioned in this story can add it to their story"
    }
    val copiedVideoChunks =
      if (originalStory.mediaType == "video" && originalStory.videoChunkCount > 0 && originalStory.videoBase64.isBlank()) {
        runCatching {
          withNetworkTimeout("loading story video", timeoutMs = 15_000L) {
            db.collection("travel_stories")
              .document(originalStory.id)
              .collection("video_chunks")
              .limit(20)
              .get()
              .await()
              .documents
              .mapNotNull { doc ->
                val idx = doc.getLong("chunkIndex")?.toInt() ?: return@mapNotNull null
                val data = doc.getString("data").orEmpty()
                if (data.isBlank()) null else idx to data
              }
              .sortedBy { it.first }
              .map { it.second }
          }
        }.getOrDefault(emptyList())
      } else {
        emptyList()
      }
    publishTravelStory(
      authorName = authorName,
      location = originalStory.location,
      caption = originalStory.caption,
      moodTag = originalStory.moodTag,
      coverKey = originalStory.coverKey,
      photoBase64 = originalStory.photoBase64,
      musicTitle = originalStory.musicTitle,
      musicArtist = originalStory.musicArtist,
      mediaType = originalStory.mediaType,
      videoBase64 = originalStory.videoBase64,
      localVideoUri = "",
      musicUri = originalStory.musicUri,
      musicStyle = originalStory.musicStyle,
      musicStartMs = originalStory.musicStartMs,
      muteOriginalAudio = originalStory.muteOriginalAudio,
      musicLyricLine = originalStory.musicLyricLine,
      musicClipDurationMs = originalStory.musicClipDurationMs,
      resharedFromStoryId = originalStory.id,
      resharedFromAuthorId = originalStory.authorId,
      resharedFromAuthorName = originalStory.authorName,
      videoUrl = originalStory.videoUrl,
      preEncodedVideoChunks = copiedVideoChunks,
    ).getOrThrow()
  }

  suspend fun loadStoryVideoChunks(storyId: String): Result<List<String>> = runCatching {
    requireUserId()
    val snap =
      withNetworkTimeout("loading story video") {
        db.collection("travel_stories")
          .document(storyId)
          .collection("video_chunks")
          .limit(20)
          .get()
          .await()
      }
    snap.documents
      .mapNotNull { doc ->
        val idx = doc.getLong("chunkIndex")?.toInt() ?: return@mapNotNull null
        val data = doc.getString("data").orEmpty()
        if (data.isBlank()) null else idx to data
      }
      .sortedBy { it.first }
      .map { it.second }
  }

  suspend fun markStoryViewed(story: TravelStory, viewerName: String): Result<Unit> = runCatching {
    val uid = requireUserId()
    if (uid in story.viewedByUids) return@runCatching
    val safeName = resolveActorName(viewerName, fallback = "Traveler", maxLength = 60)
    val entry = "$uid::$safeName"
    val docRef = db.collection("travel_stories").document(story.id)
    try {
      docRef
        .update(
          mapOf(
            "viewedByUids" to FieldValue.arrayUnion(uid),
            "viewerEntries" to FieldValue.arrayUnion(entry),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun toggleStoryLike(story: TravelStory, likerName: String): Result<Unit> = runCatching {
    val uid = requireUserId()
    val safeName = resolveActorName(likerName, fallback = "Traveler", maxLength = 60)
    val alreadyLiked = uid in story.likedByUids
    val docRef = db.collection("travel_stories").document(story.id)
    val updates: Map<String, Any> =
      if (alreadyLiked) {
        val existingEntries =
          story.likerEntries.filter { it.startsWith("$uid::") }.ifEmpty { listOf("$uid::$safeName") }
        mapOf(
          "likedByUids" to FieldValue.arrayRemove(uid),
          "likerEntries" to FieldValue.arrayRemove(*existingEntries.toTypedArray()),
        )
      } else {
        mapOf(
          "likedByUids" to FieldValue.arrayUnion(uid),
          "likerEntries" to FieldValue.arrayUnion("$uid::$safeName"),
        )
      }
    try {
      docRef.update(updates).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun updateStoryMusicStyle(storyId: String, musicStyle: String): Result<Unit> = runCatching {
    requireUserId()
    val safeStyle = com.example.ui.components.sanitizeStoryMusicStyle(musicStyle)
    val docRef = db.collection("travel_stories").document(storyId)
    try {
      docRef.update("musicStyle", safeStyle).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun deleteTravelStory(storyId: String): Result<Unit> = runCatching {
    requireUserId()
    val docRef = db.collection("travel_stories").document(storyId)
    try {
      val chunksSnap =
        runCatching {
          withNetworkTimeout("cleaning up story video chunks") {
            docRef.collection("video_chunks").limit(25).get().await()
          }
        }.getOrNull()
      if (chunksSnap != null && !chunksSnap.isEmpty) {
        val batch = db.batch()
        chunksSnap.documents.forEach { batch.delete(it.reference) }
        runCatching {
          withNetworkTimeout("deleting story video chunks") { batch.commit().await() }
        }
      }
      docRef.delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
      throw e
    }
  }

  // --- User Feedback & Ratings ---

  fun observePublicFeedback(uid: String): Flow<List<UserFeedback>> {
    val path = "feedback"
    return db.collection(path)
      .whereEqualTo("visibility", "public")
      .limit(80)
      .snapshots()
      .map { snap ->
        snap.toObjects(UserFeedback::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
      }
      .flowOn(Dispatchers.IO)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  suspend fun submitFeedback(
    userName: String,
    rating: Int,
    category: String,
    message: String,
    isPublic: Boolean = true,
  ): Result<String> = runCatching {
    val uid = requireUserId()
    val cleanMessage = message.trim().take(500)
    require(cleanMessage.isNotEmpty()) { "Feedback message cannot be empty" }
    val safeRating = rating.coerceIn(1, 5)
    val safeCategory =
      if (category in listOf("UI & Design", "Trip Tools", "Chat & Sync", "Feature Request", "Bug Report")) {
        category
      } else {
        "Feature Request"
      }
    val safeUserName = resolveActorName(userName, fallback = "Traveler")

    val feedbackId = "fb_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val docRef = db.collection("feedback").document(feedbackId)
    val payload =
      mapOf(
        "userId" to uid,
        "userName" to safeUserName,
        "rating" to safeRating,
        "category" to safeCategory,
        "message" to cleanMessage,
        "visibility" to "public",
        "createdAt" to FieldValue.serverTimestamp(),
      )
    try {
      withNetworkTimeout("submitting feedback") {
        docRef.set(payload).await()
      }
      feedbackId
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun replyToFeedback(
    feedbackId: String,
    replyMessage: String,
    status: String = "",
    ownerName: String = "TRAOM Team",
  ): Result<Unit> = runCatching {
    requireUserId()
    val cleanReply = replyMessage.trim().take(500)
    require(cleanReply.isNotEmpty()) { "Owner reply cannot be empty" }
    val safeStatus: String? =
      when (status.trim()) {
        "In Progress", "Resolved" -> status.trim()
        else -> null
      }
    val safeOwner = APP_OWNER_PUBLIC_ALIAS

    val docRef = db.collection("feedback").document(feedbackId)
    val updates =
      mutableMapOf<String, Any>(
        "ownerReply" to cleanReply,
        "ownerReplyAuthor" to safeOwner,
        "ownerRepliedAt" to FieldValue.serverTimestamp(),
      )
    if (safeStatus != null) {
      updates["ownerReplyStatus"] = safeStatus
    } else {
      updates["ownerReplyStatus"] = FieldValue.delete()
    }
    try {
      docRef
        .update(updates)
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun deleteFeedback(feedbackId: String): Result<Unit> = runCatching {
    requireUserId()
    val docRef = db.collection("feedback").document(feedbackId)
    try {
      docRef.delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
      throw e
    }
  }

  // --- App Update Release Notice (Owner-Managed, Realtime to All Users) ---

  fun observeAppReleaseConfig(uid: String): Flow<AppReleaseConfig?> {
    val path = "app_config/release"
    return db.collection("app_config")
      .document("release")
      .snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(AppReleaseConfig::class.java, ServerTimestampBehavior.ESTIMATE)
        } else {
          null
        }
      }
      .flowOn(Dispatchers.IO)
      .logFirestoreErrors(OperationType.GET, path, uid)
  }

  suspend fun publishAppReleaseConfig(
    latestVersionCode: Int,
    latestVersionName: String,
    title: String,
    message: String,
    whatsNew: String,
    updateUrl: String,
    forceUpdate: Boolean,
  ): Result<Unit> = runCatching {
    requireUserId()
    val safeVersionCode = latestVersionCode.coerceIn(1, 1_000_000)
    val safeVersionName = latestVersionName.trim().ifBlank { "$safeVersionCode.0" }.take(40)
    val safeTitle = title.trim().ifBlank { DEFAULT_APP_UPDATE_TITLE }.take(100)
    val safeMessage = message.trim().ifBlank { DEFAULT_APP_UPDATE_MESSAGE }.take(500)
    val safeWhatsNew = whatsNew.trim().take(600)
    val rawUrlTrimmed = updateUrl.trim()
    val safeUpdateUrl = sanitizeAppUpdateUrl(rawUrlTrimmed)
    require(rawUrlTrimmed.isEmpty() || safeUpdateUrl.isNotEmpty()) {
      "Update link must start with https:// or http://"
    }

    val docRef = db.collection("app_config").document("release")
    val historyRef = db.collection("app_releases").document("v_$safeVersionCode")
    val payload =
      mapOf(
        "latestVersionCode" to safeVersionCode,
        "latestVersionName" to safeVersionName,
        "title" to safeTitle,
        "message" to safeMessage,
        "whatsNew" to safeWhatsNew,
        "updateUrl" to safeUpdateUrl,
        "forceUpdate" to forceUpdate,
        "updatedBy" to APP_OWNER_PUBLIC_ALIAS,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    awaitOptimisticWrite(
      actionLabel = "publishing app update alert",
      docPath = docRef.path,
      operationType = OperationType.WRITE,
      diagnoseOnTimeout = true,
    ) {
      db.batch().apply {
        set(docRef, payload)
        set(historyRef, payload)
      }.commit()
    }
  }

  suspend fun clearAppReleaseNotice(): Result<Unit> = runCatching {
    requireUserId()
    val docRef = db.collection("app_config").document("release")
    awaitOptimisticWrite(
      actionLabel = "clearing app update alert",
      docPath = docRef.path,
      operationType = OperationType.DELETE,
      diagnoseOnTimeout = true,
    ) {
      docRef.delete()
    }
  }

  // --- UGC Safety: Block Users, Report Content & Account Deletion (Google Play Policy) ---

  suspend fun blockUser(targetUid: String): Result<Unit> = runCatching {
    val uid = requireUserId()
    val cleanTarget = targetUid.trim().take(128)
    require(cleanTarget.isNotEmpty() && cleanTarget != uid) { "Invalid traveler to block" }
    val userRef = db.collection("users").document(uid)
    try {
      withNetworkTimeout("blocking user") {
        userRef
          .update(
            mapOf(
              "blockedUids" to FieldValue.arrayUnion(cleanTarget),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, userRef.path, auth)
      throw e
    }
  }

  suspend fun unblockUser(targetUid: String): Result<Unit> = runCatching {
    val uid = requireUserId()
    val cleanTarget = targetUid.trim().take(128)
    require(cleanTarget.isNotEmpty()) { "Invalid traveler to unblock" }
    val userRef = db.collection("users").document(uid)
    try {
      withNetworkTimeout("unblocking user") {
        userRef
          .update(
            mapOf(
              "blockedUids" to FieldValue.arrayRemove(cleanTarget),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, userRef.path, auth)
      throw e
    }
  }

  suspend fun submitContentReport(
    targetType: String,
    targetId: String,
    targetAuthorUid: String,
    targetAuthorName: String,
    reason: String,
    details: String = "",
    targetPreview: String = "",
  ): Result<Unit> = runCatching {
    val uid = requireUserId()
    val safeType =
      if (targetType in listOf("community_post", "story", "user")) targetType else "community_post"
    val safeTargetId = targetId.trim().ifBlank { "unknown" }.take(128)
    val safeAuthorUid = targetAuthorUid.trim().ifBlank { "unknown" }.take(128)
    val safeAuthorName = resolveActorName(targetAuthorName, fallback = "Traveler")
    val safeReason = sanitizeContentReportReason(reason)
    val safeDetails = details.trim().take(400)
    val safePreview = targetPreview.trim().take(240)
    val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val docRef = db.collection("content_reports").document(reportId)
    val payload =
      mutableMapOf<String, Any>(
        "reporterUid" to uid,
        "targetType" to safeType,
        "targetId" to safeTargetId,
        "targetAuthorUid" to safeAuthorUid,
        "targetAuthorName" to safeAuthorName,
        "reason" to safeReason,
        "status" to "open",
        "createdAt" to FieldValue.serverTimestamp(),
      )
    if (safeDetails.isNotEmpty()) {
      payload["details"] = safeDetails
    }
    if (safePreview.isNotEmpty()) {
      payload["targetPreview"] = safePreview
    }
    awaitOptimisticWrite(
      actionLabel = "submitting safety report",
      docPath = docRef.path,
      operationType = OperationType.CREATE,
      diagnoseOnTimeout = true,
    ) {
      docRef.set(payload)
    }
  }

  suspend fun deleteCurrentUserAccount(): Result<Boolean> = runCatching {
    val uid = requireUserId()
    val firebaseUser = auth.currentUser
      ?: throw IllegalStateException("No signed-in user to delete.")
    val userRef = db.collection("users").document(uid)
    val travelerRef = db.collection("travelers").document(uid)

    // 1. Delete user's owner-scoped subcollections (saved_itineraries, budget_estimates)
    runCatching {
      val savedSnap = withNetworkTimeout("loading saved places") {
        userRef.collection("saved_itineraries").limit(200).get().await()
      }
      savedSnap.documents.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { batch.delete(it.reference) }
        withNetworkTimeout("removing saved places") { batch.commit().await() }
      }
    }
    runCatching {
      val estSnap = withNetworkTimeout("loading budget estimates") {
        userRef.collection("budget_estimates").limit(200).get().await()
      }
      estSnap.documents.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { batch.delete(it.reference) }
        withNetworkTimeout("removing budget estimates") { batch.commit().await() }
      }
    }

    // 2. Delete user's own active stories & community posts
    runCatching {
      val storiesSnap = withNetworkTimeout("loading active stories") {
        db.collection("travel_stories").whereEqualTo("authorId", uid).limit(100).get().await()
      }
      storiesSnap.documents.forEach { doc ->
        runCatching { deleteTravelStory(doc.id) }
      }
    }
    runCatching {
      val postsSnap = withNetworkTimeout("loading community posts") {
        db.collection("community_posts").whereEqualTo("authorId", uid).limit(200).get().await()
      }
      postsSnap.documents.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { batch.delete(it.reference) }
        withNetworkTimeout("removing community posts") { batch.commit().await() }
      }
    }

    // 2b. Delete user's social follow edges (both following and followers)
    runCatching {
      val followingSnap = withNetworkTimeout("loading following list") {
        db.collection("user_follows").whereEqualTo("followerUid", uid).limit(200).get().await()
      }
      followingSnap.documents.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { batch.delete(it.reference) }
        withNetworkTimeout("removing following edges") { batch.commit().await() }
      }
    }
    runCatching {
      val followersSnap = withNetworkTimeout("loading followers list") {
        db.collection("user_follows").whereEqualTo("followingUid", uid).limit(200).get().await()
      }
      followersSnap.documents.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { batch.delete(it.reference) }
        withNetworkTimeout("removing follower edges") { batch.commit().await() }
      }
    }

    // 2c. Depart all group trips: automatically transfer Admin + Owner rights to the next
    // active member if crew members remain, or permanently delete solo trips owned by this user.
    runCatching {
      val tripsSnap = withNetworkTimeout("loading user trips for account cleanup") {
        db.collection("trips").whereArrayContains("memberUids", uid).limit(200).get().await()
      }
      for (doc in tripsSnap.documents) {
        val trip = doc.toObject(Trip::class.java, ServerTimestampBehavior.ESTIMATE) ?: continue
        runCatching {
          leaveTrip(trip).getOrThrow()
        }.onFailure { err ->
          if (err is CancellationException) throw err
          handleFirestoreError(err, OperationType.UPDATE, "trips/${trip.id}", auth)
        }
      }
    }

    // 2d. Clean up pending trip invitations sent or received by this user
    runCatching {
      val sentInvites = withNetworkTimeout("loading sent trip invitations") {
        db.collection("trip_invitations").whereEqualTo("senderUid", uid).limit(200).get().await()
      }
      sentInvites.documents.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { batch.delete(it.reference) }
        withNetworkTimeout("removing sent invitations") { batch.commit().await() }
      }
    }
    runCatching {
      val receivedInvites = withNetworkTimeout("loading received trip invitations") {
        db.collection("trip_invitations").whereEqualTo("recipientUid", uid).limit(200).get().await()
      }
      receivedInvites.documents.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { batch.delete(it.reference) }
        withNetworkTimeout("removing received invitations") { batch.commit().await() }
      }
    }

    // 3. Delete TRAOM ID claim (if assigned), public traveler badge, and private user profile
    runCatching {
      val currentTraomId =
        withNetworkTimeout("reading TRAOM ID for cleanup") {
          userRef.get().await().getString("traomId").orEmpty().trim()
        }
      if (isValidTraomId(currentTraomId)) {
        withNetworkTimeout("removing TRAOM ID claim") {
          db.collection("traom_ids").document(currentTraomId).delete().await()
        }
      }
    }
    runCatching {
      withNetworkTimeout("removing traveler badge") { travelerRef.delete().await() }
    }
    withNetworkTimeout("removing user profile") { userRef.delete().await() }

    // 4. Delete Firebase Auth account (return true if Auth deleted, false if recent login required)
    try {
      withNetworkTimeout("deleting Google auth account") {
        firebaseUser.delete().await()
      }
      true
    } catch (_: FirebaseAuthRecentLoginRequiredException) {
      false
    }
  }

  fun observeMyFollowers(uid: String): Flow<List<UserFollow>> {
    if (uid.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
    val path = "user_follows"
    return db.collection(path)
      .whereEqualTo("followingUid", uid)
      .limit(500)
      .snapshots()
      .map { snapshot ->
        snapshot.documents
          .mapNotNull { doc ->
            doc.toObject(UserFollow::class.java, ServerTimestampBehavior.ESTIMATE)
          }
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .flowOn(Dispatchers.IO)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  fun observeMyFollowing(uid: String): Flow<List<UserFollow>> {
    if (uid.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
    val path = "user_follows"
    return db.collection(path)
      .whereEqualTo("followerUid", uid)
      .limit(500)
      .snapshots()
      .map { snapshot ->
        snapshot.documents
          .mapNotNull { doc ->
            doc.toObject(UserFollow::class.java, ServerTimestampBehavior.ESTIMATE)
          }
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .flowOn(Dispatchers.IO)
      .logFirestoreErrors(OperationType.LIST, path, uid)
  }

  suspend fun followUser(
    targetUid: String,
    followerName: String,
    targetName: String,
  ): Result<Unit> {
    val uid =
      try {
        requireUserId()
      } catch (e: Exception) {
        return Result.failure(e)
      }
    val safeTargetUid = targetUid.trim()
    if (safeTargetUid.isEmpty() || safeTargetUid == uid) {
      return Result.failure(IllegalArgumentException("Cannot follow this traveler."))
    }
    val docId = buildFollowDocId(followerUid = uid, followingUid = safeTargetUid)
    val docRef = db.collection("user_follows").document(docId)
    val safeFollowerName =
      resolvePublicActorName(
        rawName = followerName,
        email = auth.currentUser?.email,
      ).trim().ifBlank { "TRAOM Explorer" }.take(80)
    val safeTargetName = targetName.trim().ifBlank { "TRAOM Explorer" }.take(80)
    val payload =
      mapOf(
        "followerUid" to uid,
        "followingUid" to safeTargetUid,
        "followerName" to safeFollowerName,
        "followingName" to safeTargetName,
        "status" to "pending",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return try {
      awaitOptimisticWrite(
        actionLabel = "sending follow request to $safeTargetName",
        docPath = docRef.path,
        operationType = OperationType.CREATE,
        diagnoseOnTimeout = true,
      ) {
        docRef.set(payload)
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
      Result.failure(e)
    }
  }

  suspend fun acceptFollowRequest(followerUid: String): Result<Unit> {
    val uid =
      try {
        requireUserId()
      } catch (e: Exception) {
        return Result.failure(e)
      }
    val safeFollowerUid = followerUid.trim()
    if (safeFollowerUid.isEmpty() || safeFollowerUid == uid) {
      return Result.failure(IllegalArgumentException("Invalid follow request."))
    }
    val docId = buildFollowDocId(followerUid = safeFollowerUid, followingUid = uid)
    val docRef = db.collection("user_follows").document(docId)
    return try {
      awaitOptimisticWrite(
        actionLabel = "accepting follow request",
        docPath = docRef.path,
        operationType = OperationType.UPDATE,
        diagnoseOnTimeout = true,
      ) {
        docRef.update(
          mapOf(
            "status" to "accepted",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      Result.failure(e)
    }
  }

  suspend fun declineFollowRequest(followerUid: String): Result<Unit> =
    removeFollower(followerUid)

  suspend fun unfollowUser(targetUid: String): Result<Unit> {
    val uid =
      try {
        requireUserId()
      } catch (e: Exception) {
        return Result.failure(e)
      }
    val safeTargetUid = targetUid.trim()
    if (safeTargetUid.isEmpty() || safeTargetUid == uid) {
      return Result.failure(IllegalArgumentException("Invalid traveler to unfollow."))
    }
    val docId = buildFollowDocId(followerUid = uid, followingUid = safeTargetUid)
    val docRef = db.collection("user_follows").document(docId)
    return try {
      awaitOptimisticWrite(
        actionLabel = "unfollowing traveler",
        docPath = docRef.path,
        operationType = OperationType.DELETE,
        diagnoseOnTimeout = true,
      ) {
        docRef.delete()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
      Result.failure(e)
    }
  }

  suspend fun removeFollower(followerUid: String): Result<Unit> {
    val uid =
      try {
        requireUserId()
      } catch (e: Exception) {
        return Result.failure(e)
      }
    val safeFollowerUid = followerUid.trim()
    if (safeFollowerUid.isEmpty() || safeFollowerUid == uid) {
      return Result.failure(IllegalArgumentException("Invalid follower to remove."))
    }
    val docId = buildFollowDocId(followerUid = safeFollowerUid, followingUid = uid)
    val docRef = db.collection("user_follows").document(docId)
    return try {
      awaitOptimisticWrite(
        actionLabel = "removing follower",
        docPath = docRef.path,
        operationType = OperationType.DELETE,
        diagnoseOnTimeout = true,
      ) {
        docRef.delete()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
      Result.failure(e)
    }
  }

  suspend fun requestMemberLiveLocation(
    trip: Trip,
    requesterName: String,
    targetUid: String,
    targetName: String,
  ): Result<Unit> {
    val uid =
      try {
        requireUserId()
      } catch (e: Exception) {
        return Result.failure(e)
      }
    val safeTargetUid = targetUid.trim()
    if (trip.id.isBlank() || safeTargetUid.isEmpty() || safeTargetUid == uid) {
      return Result.failure(IllegalArgumentException("Invalid member for live location request."))
    }
    if (trip.status.equals("completed", ignoreCase = true)) {
      return Result.failure(IllegalStateException("Trip is already completed."))
    }
    if (safeTargetUid !in trip.memberUids) {
      return Result.failure(IllegalArgumentException("Traveler is not a member of this trip."))
    }
    val safeRequesterName =
      resolvePublicActorName(
        rawName = requesterName,
        email = auth.currentUser?.email,
      ).trim().ifBlank { "Crew Member" }.take(80)
    val safeTargetName = targetName.trim().ifBlank { "Crew Member" }.take(80)
    val safeTripName = trip.name.trim().ifBlank { "Trip Crew" }.take(80)
    val members = (trip.memberUids + uid).distinct().take(500)
    val docRef =
      db.collection("trips")
        .document(trip.id)
        .collection("location_requests")
        .document(safeTargetUid)
    val payload =
      mapOf(
        "tripId" to trip.id,
        "tripName" to safeTripName,
        "requesterUid" to uid,
        "requesterName" to safeRequesterName,
        "targetUid" to safeTargetUid,
        "targetName" to safeTargetName,
        "memberUids" to members,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return try {
      awaitOptimisticWrite(
        actionLabel = "requesting live location from $safeTargetName",
        docPath = docRef.path,
        operationType = OperationType.WRITE,
        diagnoseOnTimeout = true,
      ) {
        docRef.set(payload)
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
      Result.failure(e)
    }
  }

  suspend fun clearLiveLocationRequest(tripId: String, targetUid: String): Result<Unit> {
    val cleanTripId = tripId.trim()
    val cleanTargetUid = targetUid.trim()
    if (cleanTripId.isEmpty() || cleanTargetUid.isEmpty()) return Result.success(Unit)
    val docRef =
      db.collection("trips")
        .document(cleanTripId)
        .collection("location_requests")
        .document(cleanTargetUid)
    return try {
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      android.util.Log.w("TraomRepository", "Non-fatal error clearing live location request: ${e.message}")
      Result.failure(e)
    }
  }
}

internal fun normalizeSavedItineraryId(placeId: String): String =
  placeId
    .trim()
    .replace(Regex("[^a-zA-Z0-9_-]"), "_")
    .take(100)

internal fun sanitizeItineraryPhotoUrl(photoUrl: String): String {
  val clean = photoUrl.trim()
  if (clean.isEmpty()) return ""
  return if (clean.length <= 1000 && (clean.startsWith("https://") || clean.startsWith("http://"))) {
    clean
  } else {
    ""
  }
}

