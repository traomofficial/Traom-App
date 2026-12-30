package com.example.notifications

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppReleaseConfig
import com.example.data.model.CommunityPost
import com.example.data.model.DELETED_DIRECT_MESSAGE_TEXT
import com.example.data.model.DirectChatThread
import com.example.data.model.LiveLocationRequest
import com.example.data.model.PendingTripInvite
import com.example.data.model.TravelStory
import com.example.data.model.Trip
import com.example.data.model.TripExpense
import com.example.data.model.TripMessage
import com.example.data.model.UserFollow
import com.example.data.model.buildAppUpdateSignature
import com.example.data.model.daysPastEndDate
import com.example.data.model.isAppUpdateAvailable
import com.example.data.model.isClearedThroughLatestFor
import com.example.data.model.isExpired
import com.example.data.model.isHiddenFor
import com.example.data.model.isPendingRequest
import com.example.data.model.otherParticipantUid
import com.example.data.model.overdueDailyAlertKey
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Pure helper used by both foreground monitors and closed-app background workers to determine
 * whether an incoming item should trigger a notification without suffering from phone-vs-server
 * clock skew or duplicate alerts.
 */
internal fun shouldNotifyBackgroundItem(
  itemId: String,
  createdMs: Long,
  actorUid: String,
  currentUid: String,
  alreadySeenByUser: Boolean,
  notifiedIds: Set<String>,
  lastWatermarkMs: Long,
): Boolean {
  if (itemId.isBlank() || createdMs <= 0L) return false
  if (actorUid == currentUid || alreadySeenByUser) return false
  if (itemId in notifiedIds) return false
  if (lastWatermarkMs <= 0L) return false
  // Allow a 2-minute clock-skew cushion when comparing server timestamps against a seeded baseline
  return createdMs >= (lastWatermarkMs - 120_000L)
}

/**
 * Always-on background worker (like WhatsApp) that silently checks Firestore SERVER for new trip
 * invitations, group chat messages, shared wallet expenses, community posts, travel stories,
 * and app release announcements even when TRAOM is backgrounded or completely closed.
 */
class TraomBackgroundNotificationWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    if (!TraomNotificationHelper.hasNotificationPermission(applicationContext)) {
      return Result.success()
    }
    runCatching {
      if (FirebaseApp.getApps(applicationContext).isEmpty()) {
        FirebaseApp.initializeApp(applicationContext)
      }
    }
    TraomNotificationHelper.ensureChannels(applicationContext)

    val user = FirebaseAuth.getInstance().currentUser ?: return Result.success()
    val uid = user.uid
    val databaseId = applicationContext.getString(R.string.firestore_database_id)
    val db = FirebaseFirestore.getInstance(databaseId)
    val prefs =
      applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    return runCatching {
      var anyServerSuccess = false
      withTimeoutOrNull(25_000L) {
        if (checkPendingInvites(db, uid, prefs)) anyServerSuccess = true
        if (checkPendingFollowRequests(db, uid, prefs)) anyServerSuccess = true
        if (checkDirectMessages(db, uid, prefs)) anyServerSuccess = true
        if (checkTripActivity(db, uid, prefs)) anyServerSuccess = true
        if (checkLatestCommunityPost(db, uid, prefs)) anyServerSuccess = true
        if (checkLatestTravelStory(db, uid, prefs)) anyServerSuccess = true
        if (checkAppUpdateConfig(db, prefs)) anyServerSuccess = true
      }
      if (anyServerSuccess) Result.success() else Result.retry()
    }.getOrElse { err ->
      Log.w(TAG, "Background notification sync deferred: ${err.message}")
      Result.retry()
    }
  }

  private suspend fun checkPendingInvites(
    db: FirebaseFirestore,
    uid: String,
    prefs: SharedPreferences,
  ): Boolean {
    val snap =
      runCatching {
        db.collection("trip_invitations")
          .whereEqualTo("recipientUid", uid)
          .limit(25)
          .get(Source.SERVER)
          .await()
      }.getOrNull() ?: return false

    val pendingInvites =
      snap.toObjects(PendingTripInvite::class.java).filter { it.status == "pending" }
    val seenIds =
      prefs.getStringSet(KEY_NOTIFIED_INVITES, emptySet()).orEmpty().toMutableSet()
    var updated = false
    for (invite in pendingInvites) {
      if (invite.id.isNotBlank() && invite.id !in seenIds) {
        TraomNotificationHelper.showTripInviteNotification(applicationContext, invite)
        seenIds += invite.id
        updated = true
      }
    }
    if (updated) {
      prefs.edit().putStringSet(KEY_NOTIFIED_INVITES, seenIds.take(150).toSet()).apply()
    }
    return true
  }

  private suspend fun checkPendingFollowRequests(
    db: FirebaseFirestore,
    uid: String,
    prefs: SharedPreferences,
  ): Boolean {
    val snap =
      runCatching {
        db.collection("user_follows")
          .whereEqualTo("followingUid", uid)
          .limit(100)
          .get(Source.SERVER)
          .await()
      }.getOrNull() ?: return false

    val pending = snap.toObjects(UserFollow::class.java).filter { it.isPendingRequest() }
    val seenIds =
      prefs.getStringSet(KEY_NOTIFIED_FOLLOW_REQUESTS, emptySet()).orEmpty().toMutableSet()
    var updated = false
    for (req in pending) {
      val key = req.id.ifBlank { "${req.followerUid}_${req.followingUid}" }
      if (req.followerUid.isNotBlank() && req.followerUid != uid && key !in seenIds) {
        TraomNotificationHelper.showFollowRequestNotification(
          context = applicationContext,
          followerUid = req.followerUid,
          followerName = req.followerName,
        )
        seenIds += key
        updated = true
      }
    }
    if (updated) {
      prefs.edit().putStringSet(KEY_NOTIFIED_FOLLOW_REQUESTS, seenIds.takeLastOrKeep(150)).apply()
    }
    return true
  }

  private suspend fun checkDirectMessages(
    db: FirebaseFirestore,
    uid: String,
    prefs: SharedPreferences,
  ): Boolean {
    val snap =
      runCatching {
        db.collection("direct_chats")
          .whereArrayContains("participantUids", uid)
          .limit(30)
          .get(Source.SERVER)
          .await()
      }.getOrNull() ?: return false

    val threads = snap.toObjects(DirectChatThread::class.java)
    if (threads.isEmpty()) return true
    val defaultBaselineMs = prefs.getLong(KEY_SESSION_BASELINE_MS, 0L)
    val editor = prefs.edit()
    var hasChanges = false

    for (thread in threads) {
      if (thread.id.isBlank() || thread.isHiddenFor(uid) || thread.isClearedThroughLatestFor(uid)) {
        continue
      }
      val msgMs = (thread.lastMessageAt ?: thread.createdAt)?.toDate()?.time ?: continue
      val key = directChatWatermarkKey(thread.id)
      val lastKnownMs = prefs.getLong(key, defaultBaselineMs)
      if (lastKnownMs == 0L) {
        editor.putLong(key, msgMs)
        hasChanges = true
        continue
      }
      if (msgMs > lastKnownMs) {
        editor.putLong(key, msgMs)
        hasChanges = true
        val isUnreadIncoming =
          (uid in thread.unreadByUids) &&
            thread.lastSenderUid.isNotBlank() &&
            thread.lastSenderUid != uid
        if (isUnreadIncoming) {
          val peerUid = thread.otherParticipantUid(uid).ifBlank { thread.lastSenderUid }
          val peerName =
            thread.lastSenderName.trim().ifBlank {
              thread.participantNames[peerUid]?.trim().orEmpty().ifBlank { "Traveler" }
            }
          val preview =
            thread.lastMessage.trim().let { text ->
              if (text == DELETED_DIRECT_MESSAGE_TEXT) "This message was deleted"
              else text.ifBlank { "Sent you a message" }
            }
          TraomNotificationHelper.showDirectMessageNotification(
            context = applicationContext,
            peerUid = peerUid,
            peerName = peerName,
            messagePreview = preview,
          )
        }
      }
    }
    if (hasChanges) {
      editor.apply()
    }
    return true
  }

  private suspend fun checkTripActivity(
    db: FirebaseFirestore,
    uid: String,
    prefs: SharedPreferences,
  ): Boolean {
    val tripsSnap =
      runCatching {
        db.collection("trips")
          .whereArrayContains("memberUids", uid)
          .limit(12)
          .get(Source.SERVER)
          .await()
      }.getOrNull() ?: return false

    val trips = tripsSnap.toObjects(Trip::class.java).filter { it.status != "completed" }
    val defaultBaselineMs = prefs.getLong(KEY_SESSION_BASELINE_MS, 0L)
    val notifiedMsgIds =
      prefs.getStringSet(KEY_NOTIFIED_MSG_IDS, emptySet()).orEmpty().toMutableSet()
    val notifiedExpIds =
      prefs.getStringSet(KEY_NOTIFIED_EXP_IDS, emptySet()).orEmpty().toMutableSet()
    val notifiedOverdueKeys =
      prefs.getStringSet(KEY_NOTIFIED_OVERDUE_TRIPS, emptySet()).orEmpty().toMutableSet()
    val editor = prefs.edit()
    var hasChanges = false

    for (trip in trips) {
      // 0. Active trip whose scheduled end date has passed -> alarm/notify once per day
      val daysPast = trip.daysPastEndDate()
      if (daysPast != null && trip.id.isNotBlank()) {
        val overdueKey = trip.overdueDailyAlertKey()
        if (overdueKey !in notifiedOverdueKeys) {
          TraomNotificationHelper.showTripEndDateReminderNotification(
            context = applicationContext,
            tripId = trip.id,
            tripName = trip.name,
            endDate = trip.endDate,
            daysPast = daysPast,
          )
          notifiedOverdueKeys += overdueKey
          hasChanges = true
        }
      }
      // 1. Latest Group Chat Messages (fetch last 5 so burst messages aren't missed)
      val msgSnap =
        runCatching {
          db.collection("trips")
            .document(trip.id)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(5)
            .get(Source.SERVER)
            .await()
        }.getOrNull()

      val recentMsgs = msgSnap?.toObjects(TripMessage::class.java).orEmpty().reversed()
      if (recentMsgs.isNotEmpty()) {
        val msgKey = messageWatermarkKey(trip.id)
        val lastKnownMsgMs = prefs.getLong(msgKey, defaultBaselineMs)
        var newestMs = lastKnownMsgMs
        if (lastKnownMsgMs == 0L) {
          val maxMs = recentMsgs.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: 0L
          if (maxMs > 0L) {
            editor.putLong(msgKey, maxMs)
            recentMsgs.forEach { if (it.id.isNotBlank()) notifiedMsgIds += it.id }
            hasChanges = true
          }
        } else {
          for (msg in recentMsgs) {
            val createdMs = msg.createdAt?.toDate()?.time ?: continue
            if (createdMs > newestMs) newestMs = createdMs
            val notify =
              shouldNotifyBackgroundItem(
                itemId = msg.id,
                createdMs = createdMs,
                actorUid = msg.senderId,
                currentUid = uid,
                alreadySeenByUser = uid in msg.seenByUids,
                notifiedIds = notifiedMsgIds,
                lastWatermarkMs = lastKnownMsgMs,
              )
            if (notify) {
              TraomNotificationHelper.showGroupMessageNotification(
                context = applicationContext,
                tripId = trip.id,
                tripName = trip.name,
                senderName = msg.senderName,
                messagePreview = msg.content,
              )
              notifiedMsgIds += msg.id
              hasChanges = true
            }
          }
          if (newestMs > lastKnownMsgMs) {
            editor.putLong(msgKey, newestMs)
            hasChanges = true
          }
        }
      }

      // 2. Latest Shared Wallet Expenses / Settlements
      val expSnap =
        runCatching {
          db.collection("trips")
            .document(trip.id)
            .collection("expenses")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(5)
            .get(Source.SERVER)
            .await()
        }.getOrNull()

      val recentExps = expSnap?.toObjects(TripExpense::class.java).orEmpty().reversed()
      if (recentExps.isNotEmpty()) {
        val expKey = expenseWatermarkKey(trip.id)
        val lastKnownExpMs = prefs.getLong(expKey, defaultBaselineMs)
        var newestMs = lastKnownExpMs
        if (lastKnownExpMs == 0L) {
          val maxMs = recentExps.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: 0L
          if (maxMs > 0L) {
            editor.putLong(expKey, maxMs)
            recentExps.forEach { if (it.id.isNotBlank()) notifiedExpIds += it.id }
            hasChanges = true
          }
        } else {
          for (exp in recentExps) {
            val createdMs = exp.createdAt?.toDate()?.time ?: continue
            if (createdMs > newestMs) newestMs = createdMs
            val notify =
              shouldNotifyBackgroundItem(
                itemId = exp.id,
                createdMs = createdMs,
                actorUid = if (exp.paidByUid.isNotBlank()) exp.paidByUid else exp.createdBy,
                currentUid = uid,
                alreadySeenByUser = exp.createdBy == uid,
                notifiedIds = notifiedExpIds,
                lastWatermarkMs = lastKnownExpMs,
              )
            if (notify) {
              TraomNotificationHelper.showWalletExpenseNotification(
                context = applicationContext,
                tripId = trip.id,
                tripName = trip.name,
                paidByName = exp.paidByName,
                expenseTitle = exp.title,
                amountInr = exp.amount,
              )
              notifiedExpIds += exp.id
              hasChanges = true
            }
          }
          if (newestMs > lastKnownExpMs) {
            editor.putLong(expKey, newestMs)
            hasChanges = true
          }
        }
      }

      // 3. Live Location Ping Request addressed to current user
      val locReqSnap =
        runCatching {
          db.collection("trips")
            .document(trip.id)
            .collection("location_requests")
            .document(uid)
            .get(Source.SERVER)
            .await()
        }.getOrNull()
      if (locReqSnap != null && locReqSnap.exists()) {
        val locReq = locReqSnap.toObject(LiveLocationRequest::class.java)
        if (locReq != null && locReq.requesterUid.isNotBlank() && locReq.requesterUid != uid) {
          val updatedMs = locReq.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
          val locReqKey = locationRequestWatermarkKey(trip.id)
          val lastSeenMs = prefs.getLong(locReqKey, 0L)
          if (updatedMs > lastSeenMs) {
            TraomNotificationHelper.showLiveLocationRequestNotification(
              context = applicationContext,
              tripId = trip.id,
              tripName = locReq.tripName.ifBlank { trip.name },
              requesterName = locReq.requesterName,
            )
            editor.putLong(locReqKey, updatedMs)
            hasChanges = true
          }
        }
      }
    }

    if (hasChanges) {
      editor.putStringSet(KEY_NOTIFIED_MSG_IDS, notifiedMsgIds.takeLastOrKeep(200))
      editor.putStringSet(KEY_NOTIFIED_EXP_IDS, notifiedExpIds.takeLastOrKeep(150))
      editor.putStringSet(KEY_NOTIFIED_OVERDUE_TRIPS, notifiedOverdueKeys.takeLastOrKeep(150))
      editor.apply()
    }
    return true
  }

  private suspend fun checkLatestCommunityPost(
    db: FirebaseFirestore,
    uid: String,
    prefs: SharedPreferences,
  ): Boolean {
    val snap =
      runCatching {
        db.collection("community_posts")
          .whereEqualTo("visibility", "public")
          .limit(150)
          .get(Source.SERVER)
          .await()
      }.getOrNull() ?: return false

    val nowMs = System.currentTimeMillis()
    val posts =
      snap.toObjects(CommunityPost::class.java)
        .filter { !it.isExpired(nowMs) }
        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        .takeLast(5)
    if (posts.isEmpty()) return true

    val defaultBaselineMs = prefs.getLong(KEY_SESSION_BASELINE_MS, 0L)
    val lastKnownMs = prefs.getLong(KEY_LAST_COMMUNITY_MS, defaultBaselineMs)
    val notifiedIds =
      prefs.getStringSet(KEY_NOTIFIED_COMMUNITY_IDS, emptySet()).orEmpty().toMutableSet()

    if (lastKnownMs == 0L) {
      val maxMs = posts.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: 0L
      if (maxMs > 0L) {
        posts.forEach { if (it.id.isNotBlank()) notifiedIds += it.id }
        prefs.edit()
          .putLong(KEY_LAST_COMMUNITY_MS, maxMs)
          .putStringSet(KEY_NOTIFIED_COMMUNITY_IDS, notifiedIds.takeLastOrKeep(150))
          .apply()
      }
      return true
    }

    var newestMs = lastKnownMs
    var changed = false
    for (post in posts) {
      val createdMs = post.createdAt?.toDate()?.time ?: continue
      if (createdMs > newestMs) newestMs = createdMs
      val notify =
        shouldNotifyBackgroundItem(
          itemId = post.id,
          createdMs = createdMs,
          actorUid = post.authorId,
          currentUid = uid,
          alreadySeenByUser = uid in post.seenByUids,
          notifiedIds = notifiedIds,
          lastWatermarkMs = lastKnownMs,
        )
      if (notify) {
        TraomNotificationHelper.showCommunityMessageNotification(
          context = applicationContext,
          senderName = post.authorName,
          messagePreview = post.content,
          destinationTag = post.destinationTag,
        )
        notifiedIds += post.id
        changed = true
      }
    }
    if (changed || newestMs > lastKnownMs) {
      prefs.edit()
        .putLong(KEY_LAST_COMMUNITY_MS, newestMs)
        .putStringSet(KEY_NOTIFIED_COMMUNITY_IDS, notifiedIds.takeLastOrKeep(150))
        .apply()
    }
    return true
  }

  private suspend fun checkLatestTravelStory(
    db: FirebaseFirestore,
    uid: String,
    prefs: SharedPreferences,
  ): Boolean {
    val snap =
      runCatching {
        db.collection("travel_stories")
          .whereEqualTo("visibility", "public")
          .limit(100)
          .get(Source.SERVER)
          .await()
      }.getOrNull() ?: return false

    val nowMs = System.currentTimeMillis()
    val stories =
      snap.toObjects(TravelStory::class.java)
        .filter { story ->
          val expMs =
            story.expiresAt?.toDate()?.time
              ?: story.createdAt?.toDate()?.time?.plus(24L * 60L * 60L * 1000L)
              ?: Long.MAX_VALUE
          expMs > nowMs
        }
        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        .takeLast(5)
    if (stories.isEmpty()) return true

    val defaultBaselineMs = prefs.getLong(KEY_SESSION_BASELINE_MS, 0L)
    val lastKnownMs = prefs.getLong(KEY_LAST_STORY_MS, defaultBaselineMs)
    val notifiedIds =
      prefs.getStringSet(KEY_NOTIFIED_STORY_IDS, emptySet()).orEmpty().toMutableSet()

    if (lastKnownMs == 0L) {
      val maxMs = stories.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: 0L
      if (maxMs > 0L) {
        stories.forEach { if (it.id.isNotBlank()) notifiedIds += it.id }
        prefs.edit()
          .putLong(KEY_LAST_STORY_MS, maxMs)
          .putStringSet(KEY_NOTIFIED_STORY_IDS, notifiedIds.takeLastOrKeep(150))
          .apply()
      }
      return true
    }

    var newestMs = lastKnownMs
    var changed = false
    for (story in stories) {
      val createdMs = story.createdAt?.toDate()?.time ?: continue
      if (createdMs > newestMs) newestMs = createdMs
      val notify =
        shouldNotifyBackgroundItem(
          itemId = story.id,
          createdMs = createdMs,
          actorUid = story.authorId,
          currentUid = uid,
          alreadySeenByUser = uid in story.viewedByUids,
          notifiedIds = notifiedIds,
          lastWatermarkMs = lastKnownMs,
        )
      if (notify) {
        if (uid in story.mentionedUserIds) {
          TraomNotificationHelper.showStoryMentionNotification(
            context = applicationContext,
            authorName = story.authorName,
            locationLabel = story.location,
          )
        } else {
          TraomNotificationHelper.showNewStoryNotification(
            context = applicationContext,
            authorName = story.authorName,
            locationLabel = story.location,
          )
        }
        notifiedIds += story.id
        changed = true
      }
    }
    if (changed || newestMs > lastKnownMs) {
      prefs.edit()
        .putLong(KEY_LAST_STORY_MS, newestMs)
        .putStringSet(KEY_NOTIFIED_STORY_IDS, notifiedIds.takeLastOrKeep(150))
        .apply()
    }
    return true
  }

  private suspend fun checkAppUpdateConfig(
    db: FirebaseFirestore,
    prefs: SharedPreferences,
  ): Boolean {
    val doc =
      runCatching {
        db.collection("app_config").document("release").get(Source.SERVER).await()
      }.getOrNull() ?: return false
    if (!doc.exists()) return true
    val config = doc.toObject(AppReleaseConfig::class.java) ?: return true
    if (!isAppUpdateAvailable(BuildConfig.VERSION_CODE, config)) return true
    val sig = buildAppUpdateSignature(config)
    val lastSig = prefs.getString(KEY_LAST_UPDATE_SIG, "")
    if (sig != lastSig) {
      TraomNotificationHelper.showAppUpdateNotification(applicationContext, config)
      prefs.edit().putString(KEY_LAST_UPDATE_SIG, sig).apply()
    }
    return true
  }

  private fun MutableSet<String>.takeLastOrKeep(maxSize: Int): Set<String> =
    if (size <= maxSize) toSet() else toList().takeLast(maxSize).toSet()

  companion object {
    private const val TAG = "TraomBgNotifWorker"
    internal const val PREFS_NAME = "traom_bg_notification_state"
    private const val KEY_NOTIFIED_INVITES = "notified_invite_ids"
    internal const val KEY_NOTIFIED_FOLLOW_REQUESTS = "notified_follow_request_ids"
    private const val KEY_NOTIFIED_MSG_IDS = "notified_msg_ids"
    private const val KEY_NOTIFIED_EXP_IDS = "notified_exp_ids"
    private const val KEY_NOTIFIED_COMMUNITY_IDS = "notified_community_ids"
    private const val KEY_NOTIFIED_STORY_IDS = "notified_story_ids"
    internal const val KEY_NOTIFIED_OVERDUE_TRIPS = "notified_overdue_trip_keys"
    private const val KEY_LAST_UPDATE_SIG = "last_notified_update_sig"
    private const val KEY_SESSION_BASELINE_MS = "session_baseline_ms"
    private const val KEY_LAST_COMMUNITY_MS = "last_community_post_ms"
    private const val KEY_LAST_STORY_MS = "last_travel_story_ms"

    private val watermarkIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val watermarkLock = Any()

    private fun messageWatermarkKey(tripId: String): String = "last_msg_ms_$tripId"
    private fun directChatWatermarkKey(chatId: String): String = "last_dm_ms_$chatId"
    private fun expenseWatermarkKey(tripId: String): String = "last_exp_ms_$tripId"
    private fun locationRequestWatermarkKey(tripId: String): String = "last_loc_req_ms_$tripId"

    fun seedBaselineIfNeeded(context: Context, nowMs: Long = System.currentTimeMillis()) {
      val appCtx = context.applicationContext
      synchronized(watermarkLock) {
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getLong(KEY_SESSION_BASELINE_MS, 0L) == 0L) {
          // Subtract 2 minutes to guard against minor device-vs-server clock drift
          prefs.edit().putLong(KEY_SESSION_BASELINE_MS, (nowMs - 120_000L).coerceAtLeast(1L)).apply()
        }
      }
    }

    fun recordInviteNotified(context: Context, inviteId: String) {
      if (inviteId.isBlank()) return
      val appCtx = context.applicationContext
      watermarkIoScope.launch {
        synchronized(watermarkLock) {
          val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          val current = prefs.getStringSet(KEY_NOTIFIED_INVITES, emptySet()).orEmpty().toMutableSet()
          if (current.add(inviteId)) {
            prefs.edit().putStringSet(KEY_NOTIFIED_INVITES, current.toList().takeLast(150).toSet()).apply()
          }
        }
      }
    }

    fun recordFollowRequestNotified(context: Context, requestId: String) {
      if (requestId.isBlank()) return
      val appCtx = context.applicationContext
      watermarkIoScope.launch {
        synchronized(watermarkLock) {
          val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          val current = prefs.getStringSet(KEY_NOTIFIED_FOLLOW_REQUESTS, emptySet()).orEmpty().toMutableSet()
          if (current.add(requestId)) {
            prefs.edit().putStringSet(KEY_NOTIFIED_FOLLOW_REQUESTS, current.toList().takeLast(150).toSet()).apply()
          }
        }
      }
    }

    fun recordLocationRequestNotified(context: Context, tripId: String, updatedAtMs: Long) {
      if (tripId.isBlank() || updatedAtMs <= 0L) return
      val appCtx = context.applicationContext
      watermarkIoScope.launch {
        synchronized(watermarkLock) {
          val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          val key = locationRequestWatermarkKey(tripId)
          if (updatedAtMs > prefs.getLong(key, 0L)) {
            prefs.edit().putLong(key, updatedAtMs).apply()
          }
        }
      }
    }

    fun recordOverdueTripNotified(context: Context, overdueKey: String) {
      if (overdueKey.isBlank()) return
      val appCtx = context.applicationContext
      watermarkIoScope.launch {
        synchronized(watermarkLock) {
          val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          val current =
            prefs.getStringSet(KEY_NOTIFIED_OVERDUE_TRIPS, emptySet()).orEmpty().toMutableSet()
          if (current.add(overdueKey)) {
            prefs.edit()
              .putStringSet(KEY_NOTIFIED_OVERDUE_TRIPS, current.toList().takeLast(150).toSet())
              .apply()
          }
        }
      }
    }

    fun recordMessageWatermark(
      context: Context,
      tripId: String,
      timestampMs: Long,
      messageId: String = "",
    ) {
      if (tripId.isBlank()) return
      val appCtx = context.applicationContext
      watermarkIoScope.launch {
        synchronized(watermarkLock) {
          val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          val editor = prefs.edit()
          var changed = false
          val key = messageWatermarkKey(tripId)
          if (timestampMs > prefs.getLong(key, 0L)) {
            editor.putLong(key, timestampMs)
            changed = true
          }
          if (messageId.isNotBlank()) {
            val ids = prefs.getStringSet(KEY_NOTIFIED_MSG_IDS, emptySet()).orEmpty().toMutableSet()
            if (ids.add(messageId)) {
              editor.putStringSet(KEY_NOTIFIED_MSG_IDS, ids.toList().takeLast(200).toSet())
              changed = true
            }
          }
          if (changed) editor.apply()
        }
      }
    }

    fun recordDirectMessageWatermark(
      context: Context,
      chatId: String,
      timestampMs: Long,
    ) {
      if (chatId.isBlank() || timestampMs <= 0L) return
      val appCtx = context.applicationContext
      watermarkIoScope.launch {
        synchronized(watermarkLock) {
          val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          val key = directChatWatermarkKey(chatId)
          if (timestampMs > prefs.getLong(key, 0L)) {
            prefs.edit().putLong(key, timestampMs).apply()
          }
        }
      }
    }

    fun recordExpenseWatermark(
      context: Context,
      tripId: String,
      timestampMs: Long,
      expenseId: String = "",
    ) {
      if (tripId.isBlank()) return
      val appCtx = context.applicationContext
      watermarkIoScope.launch {
        synchronized(watermarkLock) {
          val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          val editor = prefs.edit()
          var changed = false
          val key = expenseWatermarkKey(tripId)
          if (timestampMs > prefs.getLong(key, 0L)) {
            editor.putLong(key, timestampMs)
            changed = true
          }
          if (expenseId.isNotBlank()) {
            val ids = prefs.getStringSet(KEY_NOTIFIED_EXP_IDS, emptySet()).orEmpty().toMutableSet()
            if (ids.add(expenseId)) {
              editor.putStringSet(KEY_NOTIFIED_EXP_IDS, ids.toList().takeLast(150).toSet())
              changed = true
            }
          }
          if (changed) editor.apply()
        }
      }
    }

    fun recordCommunityWatermark(
      context: Context,
      timestampMs: Long,
      postIds: Collection<String> = emptyList(),
    ) {
      val appCtx = context.applicationContext
      val idsSnapshot = postIds.filter { it.isNotBlank() }
      watermarkIoScope.launch {
        synchronized(watermarkLock) {
          val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          val editor = prefs.edit()
          var changed = false
          if (timestampMs > prefs.getLong(KEY_LAST_COMMUNITY_MS, 0L)) {
            editor.putLong(KEY_LAST_COMMUNITY_MS, timestampMs)
            changed = true
          }
          if (idsSnapshot.isNotEmpty()) {
            val ids = prefs.getStringSet(KEY_NOTIFIED_COMMUNITY_IDS, emptySet()).orEmpty().toMutableSet()
            if (ids.addAll(idsSnapshot)) {
              editor.putStringSet(KEY_NOTIFIED_COMMUNITY_IDS, ids.toList().takeLast(150).toSet())
              changed = true
            }
          }
          if (changed) editor.apply()
        }
      }
    }

    fun recordStoryWatermark(
      context: Context,
      timestampMs: Long,
      storyIds: Collection<String> = emptyList(),
    ) {
      val appCtx = context.applicationContext
      val idsSnapshot = storyIds.filter { it.isNotBlank() }
      watermarkIoScope.launch {
        synchronized(watermarkLock) {
          val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          val editor = prefs.edit()
          var changed = false
          if (timestampMs > prefs.getLong(KEY_LAST_STORY_MS, 0L)) {
            editor.putLong(KEY_LAST_STORY_MS, timestampMs)
            changed = true
          }
          if (idsSnapshot.isNotEmpty()) {
            val ids = prefs.getStringSet(KEY_NOTIFIED_STORY_IDS, emptySet()).orEmpty().toMutableSet()
            if (ids.addAll(idsSnapshot)) {
              editor.putStringSet(KEY_NOTIFIED_STORY_IDS, ids.toList().takeLast(150).toSet())
              changed = true
            }
          }
          if (changed) editor.apply()
        }
      }
    }
  }
}

object TraomBackgroundSyncScheduler {
  private const val UNIQUE_PERIODIC_WORK = "traom_background_alerts_sync"
  private const val UNIQUE_IMMEDIATE_WORK = "traom_background_alerts_now"
  private const val UNIQUE_EXIT_FOLLOWUP_30S = "traom_background_alerts_exit_30s"
  private const val UNIQUE_EXIT_FOLLOWUP_2M = "traom_background_alerts_exit_2m"
  private const val UNIQUE_EXIT_FOLLOWUP_5M = "traom_background_alerts_exit_5m"

  private val schedulerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  /**
   * Always-on like WhatsApp: closed-app & background alerts stay active silently with no manual toggle.
   */
  fun isBackgroundSyncEnabled(context: Context): Boolean = true

  private fun scheduleBlocking(appCtx: Context) {
    TraomNotificationHelper.ensureChannels(appCtx)
    TraomBackgroundNotificationWorker.seedBaselineIfNeeded(appCtx)
    runCatching {
      val constraints =
        Constraints.Builder()
          .setRequiredNetworkType(NetworkType.CONNECTED)
          .build()
      val request =
        PeriodicWorkRequestBuilder<TraomBackgroundNotificationWorker>(
          repeatInterval = 15,
          repeatIntervalTimeUnit = TimeUnit.MINUTES,
        )
          .setConstraints(constraints)
          .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
          .build()
      // KEEP preserves the existing 15-min schedule so opening/closing the app never resets the timer!
      WorkManager.getInstance(appCtx)
        .enqueueUniquePeriodicWork(
          UNIQUE_PERIODIC_WORK,
          ExistingPeriodicWorkPolicy.KEEP,
          request,
        )
    }
  }

  fun schedule(context: Context) {
    val appCtx = context.applicationContext
    schedulerScope.launch {
      scheduleBlocking(appCtx)
    }
  }

  /**
   * Armed automatically whenever the user leaves/closes TRAOM: queues quick staggered checks at
   * 30s, 2m, and 5m so messages/invites arriving shortly after closing TRAOM appear quickly,
   * while the continuous 15-min periodic worker keeps checking afterwards.
   */
  fun scheduleQuickBackgroundCheck(context: Context) {
    val appCtx = context.applicationContext
    schedulerScope.launch {
      scheduleBlocking(appCtx)
      runCatching {
        val wm = WorkManager.getInstance(appCtx)
        val constraints =
          Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val stages =
          listOf(
            UNIQUE_EXIT_FOLLOWUP_30S to 30L,
            UNIQUE_EXIT_FOLLOWUP_2M to 120L,
            UNIQUE_EXIT_FOLLOWUP_5M to 300L,
          )
        stages.forEach { (uniqueName, delaySec) ->
          val req =
            OneTimeWorkRequestBuilder<TraomBackgroundNotificationWorker>()
              .setInitialDelay(delaySec, TimeUnit.SECONDS)
              .setConstraints(constraints)
              .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 20, TimeUnit.SECONDS)
              .build()
          wm.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, req)
        }
      }
    }
  }

  fun runImmediateSync(context: Context) {
    val appCtx = context.applicationContext
    schedulerScope.launch {
      runCatching {
        val constraints =
          Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request =
          OneTimeWorkRequestBuilder<TraomBackgroundNotificationWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(appCtx)
          .enqueueUniqueWork(
            UNIQUE_IMMEDIATE_WORK,
            ExistingWorkPolicy.REPLACE,
            request,
          )
      }
    }
  }

  fun cancel(context: Context) {
    val appCtx = context.applicationContext
    schedulerScope.launch {
      runCatching {
        val wm = WorkManager.getInstance(appCtx)
        wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
        wm.cancelUniqueWork(UNIQUE_EXIT_FOLLOWUP_30S)
        wm.cancelUniqueWork(UNIQUE_EXIT_FOLLOWUP_2M)
        wm.cancelUniqueWork(UNIQUE_EXIT_FOLLOWUP_5M)
      }
    }
  }
}
