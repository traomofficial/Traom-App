package com.example.notifications

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Handles remote Firebase Cloud Messaging (FCM) push notifications when TRAOM is backgrounded
 * or completely closed, and keeps the device's FCM token & broadcast topic synced automatically.
 */
class TraomFirebaseMessagingService : FirebaseMessagingService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onNewToken(token: String) {
    super.onNewToken(token)
    serviceScope.launch {
      persistFcmToken(applicationContext, token)
    }
  }

  override fun onDestroy() {
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onMessageReceived(message: RemoteMessage) {
    super.onMessageReceived(message)
    val data = message.data
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    val actorUid =
      data["authorId"]
        ?: data["senderId"]
        ?: data["senderUid"]
        ?: data["requesterUid"]
        ?: ""
    if (currentUid.isNotBlank() && actorUid.isNotBlank() && actorUid == currentUid) {
      return
    }

    val title =
      message.notification?.title
        ?: data["title"]
        ?: data["tripName"]
        ?: "TRAOM Alert"
    val body =
      message.notification?.body
        ?: data["body"]
        ?: data["message"]
        ?: ""
    val channelType = (data["type"] ?: data["channel"] ?: "alerts").lowercase()
    val nowMs = System.currentTimeMillis()

    when (channelType) {
      "direct_chat", "dm" -> {
        val chatId = data["chatId"].orEmpty()
        val peerUid = data["peerUid"] ?: data["senderId"] ?: ""
        val peerName = data["peerName"] ?: data["senderName"] ?: title
        if (chatId.isNotBlank()) {
          TraomBackgroundNotificationWorker.recordDirectMessageWatermark(
            context = applicationContext,
            chatId = chatId,
            timestampMs = nowMs,
          )
        }
        TraomNotificationHelper.showDirectMessageNotification(
          context = applicationContext,
          peerUid = peerUid,
          peerName = peerName,
          messagePreview = body.ifBlank { "Sent you a message" },
        )
      }
      "chat" -> {
        val tripId = data["tripId"].orEmpty()
        val msgId = data["messageId"].orEmpty()
        if (tripId.isNotBlank()) {
          TraomBackgroundNotificationWorker.recordMessageWatermark(
            context = applicationContext,
            tripId = tripId,
            timestampMs = nowMs,
            messageId = msgId,
          )
          TraomNotificationHelper.showGroupMessageNotification(
            context = applicationContext,
            tripId = tripId,
            tripName = data["tripName"] ?: title,
            senderName = data["senderName"] ?: "Crew Member",
            messagePreview = body.ifBlank { "Sent a new message" },
          )
        }
      }
      "wallet" -> {
        val tripId = data["tripId"].orEmpty()
        val expId = data["expenseId"].orEmpty()
        if (tripId.isNotBlank()) {
          TraomBackgroundNotificationWorker.recordExpenseWatermark(
            context = applicationContext,
            tripId = tripId,
            timestampMs = nowMs,
            expenseId = expId,
          )
          TraomNotificationHelper.showWalletExpenseNotification(
            context = applicationContext,
            tripId = tripId,
            tripName = data["tripName"] ?: title,
            paidByName = data["paidByName"] ?: "Crew Member",
            expenseTitle = data["expenseTitle"] ?: body.ifBlank { "Trip Expense" },
            amountInr = data["amount"]?.toDoubleOrNull() ?: 0.0,
          )
        }
      }
      "invite" -> {
        val inviteId = data["inviteId"].orEmpty()
        if (inviteId.isNotBlank()) {
          TraomBackgroundNotificationWorker.recordInviteNotified(applicationContext, inviteId)
        }
        val invite =
          com.example.data.model.PendingTripInvite(
            id = inviteId.ifBlank { "fcm_invite_$nowMs" },
            tripId = data["tripId"].orEmpty(),
            tripName = data["tripName"] ?: title,
            destination = data["destination"] ?: "a new trip",
            senderUid = data["senderUid"].orEmpty(),
            senderName = data["senderName"] ?: "A friend",
            status = "pending",
          )
        TraomNotificationHelper.showTripInviteNotification(applicationContext, invite)
      }
      "follow_request" -> {
        val followId = data["followId"].orEmpty()
        if (followId.isNotBlank()) {
          TraomBackgroundNotificationWorker.recordFollowRequestNotified(applicationContext, followId)
        }
        TraomNotificationHelper.showFollowRequestNotification(
          context = applicationContext,
          followerUid = data["followerUid"].orEmpty(),
          followerName = data["followerName"] ?: "A traveler",
        )
      }
      "new_follower" -> {
        TraomNotificationHelper.showNewFollowerNotification(
          context = applicationContext,
          followerUid = data["followerUid"].orEmpty(),
          followerName = data["followerName"] ?: "A traveler",
        )
      }
      "location_request" -> {
        val tripId = data["tripId"].orEmpty()
        if (tripId.isNotBlank()) {
          TraomBackgroundNotificationWorker.recordLocationRequestNotified(
            context = applicationContext,
            tripId = tripId,
            updatedAtMs = nowMs,
          )
        }
        TraomNotificationHelper.showLiveLocationRequestNotification(
          context = applicationContext,
          tripId = tripId,
          tripName = data["tripName"] ?: title,
          requesterName = data["requesterName"] ?: "A crew member",
        )
      }
      "community" -> {
        val postId = data["postId"].orEmpty()
        TraomBackgroundNotificationWorker.recordCommunityWatermark(
          context = applicationContext,
          timestampMs = nowMs,
          postIds = if (postId.isNotBlank()) listOf(postId) else emptyList(),
        )
        TraomNotificationHelper.showCommunityMessageNotification(
          context = applicationContext,
          senderName = data["senderName"] ?: title,
          messagePreview = body.ifBlank { "Posted a new update" },
          destinationTag = data["destinationTag"].orEmpty(),
        )
      }
      "story" -> {
        val storyId = data["storyId"].orEmpty()
        TraomBackgroundNotificationWorker.recordStoryWatermark(
          context = applicationContext,
          timestampMs = nowMs,
          storyIds = if (storyId.isNotBlank()) listOf(storyId) else emptyList(),
        )
        TraomNotificationHelper.showNewStoryNotification(
          context = applicationContext,
          authorName = data["authorName"] ?: title,
          locationLabel = data["locationLabel"].orEmpty(),
        )
      }
      else -> {
        if (body.isNotBlank()) {
          TraomNotificationHelper.showRemotePushNotification(
            context = applicationContext,
            title = title,
            body = body,
            channelType = channelType,
            targetRoute = data["traom_nav_route"],
          )
        }
      }
    }
  }

  companion object {
    private const val TAG = "TraomFcmService"
    private const val TOPIC_TRAOM_UPDATES = "traom_updates"

    private val tokenSyncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun syncCurrentFcmToken(context: Context) {
      val appCtx = context.applicationContext
      tokenSyncScope.launch {
        runCatching {
          val messaging = FirebaseMessaging.getInstance()
          messaging.isAutoInitEnabled = true
          messaging.subscribeToTopic(TOPIC_TRAOM_UPDATES)
          messaging.token
            .addOnSuccessListener { token ->
              if (!token.isNullOrBlank()) {
                tokenSyncScope.launch {
                  persistFcmToken(appCtx, token)
                }
              }
            }
            .addOnFailureListener { err ->
              Log.d(TAG, "FCM token unavailable on this device: ${err.message}")
            }
        }
      }
    }

    suspend fun persistFcmToken(context: Context, rawToken: String) {
      val cleanToken = rawToken.trim().take(300)
      if (cleanToken.isBlank()) return
      val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
      if (com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) return
      val prefs =
        context.applicationContext.getSharedPreferences(
          "traom_fcm_token_cache",
          Context.MODE_PRIVATE,
        )
      val cachedKey = "$uid::$cleanToken"
      if (prefs.getString("last_synced_uid_token", null) == cachedKey) {
        return
      }
      runCatching {
        val databaseId = context.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        db.collection("users")
          .document(uid)
          .update(
            mapOf(
              "fcmToken" to cleanToken,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
        prefs.edit().putString("last_synced_uid_token", cachedKey).apply()
        com.example.data.firestore.FirestoreQuotaGuard.markWriteSucceeded()
      }.onFailure { err ->
        com.example.data.firestore.FirestoreQuotaGuard.recordIfQuotaExhausted(err)
        Log.d(TAG, "Deferred FCM token save (profile may still be initializing): ${err.message}")
      }
    }
  }
}
