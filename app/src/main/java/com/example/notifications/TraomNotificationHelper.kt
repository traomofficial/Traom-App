package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.APP_OWNER_PUBLIC_ALIAS
import com.example.data.model.AppReleaseConfig
import com.example.data.model.PendingTripInvite
import com.example.data.model.formatAppUpdateNotificationBody
import com.example.data.model.formatAppUpdateNotificationTitle
import com.example.data.model.sanitizeAppUpdateUrl
import kotlin.math.roundToInt

object TraomNotificationHelper {
  const val CHANNEL_ALERTS = "traom_alerts"
  const val CHANNEL_INVITES = "traom_invites"
  const val CHANNEL_CHAT = "traom_group_chat"
  const val CHANNEL_DIRECT_CHAT = "traom_direct_chat"
  const val CHANNEL_WALLET = "traom_shared_wallet"
  const val CHANNEL_COMMUNITY = "traom_community_stories"
  const val CHANNEL_APP_UPDATES = "traom_app_updates"
  const val EXTRA_NAV_ROUTE = "traom_nav_route"

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  @Volatile
  private var channelsInitialized: Boolean = false

  fun ensureChannels(context: Context) {
    if (channelsInitialized) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return

      fun buildHighImportanceChannel(id: String, name: String, desc: String): NotificationChannel =
        NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
          description = desc
          enableVibration(true)
          enableLights(true)
          lockscreenVisibility = Notification.VISIBILITY_PUBLIC
          setShowBadge(true)
        }

      manager.createNotificationChannel(
        buildHighImportanceChannel(
          CHANNEL_ALERTS,
          "TRAOM Updates & Confirmations",
          "Notifications for profile updates, feedback solutions, and confirmations.",
        )
      )
      manager.createNotificationChannel(
        buildHighImportanceChannel(
          CHANNEL_INVITES,
          "TRAOM Trip Invitations",
          "Instant alerts when friends invite you to a group trip.",
        )
      )
      manager.createNotificationChannel(
        buildHighImportanceChannel(
          CHANNEL_CHAT,
          "TRAOM Group Chat",
          "WhatsApp-style alerts for new messages in your trip group chats.",
        )
      )
      manager.createNotificationChannel(
        buildHighImportanceChannel(
          CHANNEL_DIRECT_CHAT,
          "TRAOM Direct Messages",
          "Instant alerts for private 1-on-1 messages from mutual friends.",
        )
      )
      manager.createNotificationChannel(
        buildHighImportanceChannel(
          CHANNEL_WALLET,
          "TRAOM Shared Wallet",
          "Instant alerts when crew members log expenses, top-ups, or settlements.",
        )
      )
      manager.createNotificationChannel(
        buildHighImportanceChannel(
          CHANNEL_COMMUNITY,
          "TRAOM Community & Stories",
          "Alerts for new traveler community posts and fresh travel stories.",
        )
      )
      manager.createNotificationChannel(
        buildHighImportanceChannel(
          CHANNEL_APP_UPDATES,
          "TRAOM App Updates",
          "Alerts whenever a newer version of TRAOM is available to install.",
        )
      )
    }
    channelsInitialized = true
  }

  @SuppressLint("MissingPermission")
  private fun postNotification(
    context: Context,
    channelId: String,
    notificationId: Int,
    title: String,
    body: String,
    category: String = NotificationCompat.CATEGORY_MESSAGE,
    targetRoute: String? = null,
  ) {
    if (!hasNotificationPermission(context)) return
    runCatching {
      ensureChannels(context)
      val openIntent =
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
          if (!targetRoute.isNullOrBlank()) {
            putExtra(EXTRA_NAV_ROUTE, targetRoute)
          }
        }
      val pendingIntent =
        PendingIntent.getActivity(
          context,
          notificationId,
          openIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      val notification =
        NotificationCompat.Builder(context, channelId)
          .setSmallIcon(R.drawable.ic_traom_logo_fg)
          .setContentTitle(title)
          .setContentText(body)
          .setStyle(NotificationCompat.BigTextStyle().bigText(body))
          .setPriority(NotificationCompat.PRIORITY_HIGH)
          .setCategory(category)
          .setDefaults(NotificationCompat.DEFAULT_ALL)
          .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
          .setAutoCancel(true)
          .setContentIntent(pendingIntent)
          .build()
      NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
  }

  fun showFeedbackNotification(
    context: Context,
    userName: String,
    category: String,
    rating: Int,
  ) {
    val cleanName = userName.trim().ifBlank { "Traveler" }
    postNotification(
      context = context,
      channelId = CHANNEL_ALERTS,
      notificationId = 3101,
      title = "Feedback Alert • Solution Improvement",
      body =
        "Thanks $cleanName! Your $rating★ $category feedback is prioritized to build better TRAOM solutions.",
      category = NotificationCompat.CATEGORY_STATUS,
    )
  }

  fun showProfileSavedNotification(
    context: Context,
    userName: String,
  ) {
    val cleanName = userName.trim().ifBlank { "Traveler" }
    postNotification(
      context = context,
      channelId = CHANNEL_ALERTS,
      notificationId = 3102,
      title = "Profile Saved Successfully",
      body = "Hi $cleanName, your TRAOM traveler profile, photo, and preferences are now updated.",
      category = NotificationCompat.CATEGORY_STATUS,
    )
  }

  fun showTripInviteNotification(
    context: Context,
    invite: PendingTripInvite,
  ) {
    val sender = invite.senderName.ifBlank { "A friend" }
    postNotification(
      context = context,
      channelId = CHANNEL_INVITES,
      notificationId = 4000 + ((invite.id.hashCode() and 0x7FFFFFFF) % 1000),
      title = "New Trip Invite: ${invite.tripName}",
      body = "$sender invited you to ${invite.destination}. Tap to Accept or Decline safely.",
      category = NotificationCompat.CATEGORY_SOCIAL,
      targetRoute = "trips",
    )
  }

  fun showGroupMessageNotification(
    context: Context,
    tripId: String,
    tripName: String,
    senderName: String,
    messagePreview: String,
  ) {
    val cleanTrip = tripName.trim().ifBlank { "Trip Group" }
    val cleanSender = senderName.trim().ifBlank { "Crew Member" }
    val cleanMsg = messagePreview.trim().ifBlank { "Sent a new message" }
    postNotification(
      context = context,
      channelId = CHANNEL_CHAT,
      notificationId = 5000 + ((tripId.hashCode() and 0x7FFFFFFF) % 2000),
      title = cleanTrip,
      body = "$cleanSender: $cleanMsg",
      category = NotificationCompat.CATEGORY_MESSAGE,
      targetRoute = if (tripId.isNotBlank()) "trip_chat/$tripId" else null,
    )
  }

  fun showDirectMessageNotification(
    context: Context,
    peerUid: String,
    peerName: String,
    messagePreview: String,
  ) {
    val cleanPeerUid = peerUid.trim()
    val cleanPeerName = peerName.trim().ifBlank { "Traveler" }
    val cleanMsg = messagePreview.trim().ifBlank { "Sent you a message" }
    val encodedUid = Uri.encode(cleanPeerUid)
    val encodedName = Uri.encode(cleanPeerName)
    val route =
      if (cleanPeerUid.isNotBlank()) "direct_chat/$encodedUid?peerName=$encodedName"
      else "direct_messages"
    postNotification(
      context = context,
      channelId = CHANNEL_DIRECT_CHAT,
      notificationId = 6000 + ((cleanPeerUid.ifBlank { cleanPeerName }.hashCode() and 0x7FFFFFFF) % 900),
      title = cleanPeerName,
      body = cleanMsg,
      category = NotificationCompat.CATEGORY_MESSAGE,
      targetRoute = route,
    )
  }

  fun showWalletExpenseNotification(
    context: Context,
    tripId: String,
    tripName: String,
    paidByName: String,
    expenseTitle: String,
    amountInr: Double,
  ) {
    val cleanTrip = tripName.trim().ifBlank { "Shared Wallet" }
    val cleanPayer = paidByName.trim().ifBlank { "Crew Member" }
    val cleanTitle = expenseTitle.trim().ifBlank { "Trip Expense" }
    val rounded = amountInr.roundToInt().coerceAtLeast(0)
    postNotification(
      context = context,
      channelId = CHANNEL_WALLET,
      notificationId = 7000 + (((tripId + cleanTitle + rounded).hashCode() and 0x7FFFFFFF) % 1000),
      title = "$cleanTrip • Shared Wallet",
      body = "$cleanPayer logged ₹$rounded for $cleanTitle",
      category = NotificationCompat.CATEGORY_SOCIAL,
      targetRoute = if (tripId.isNotBlank()) "shared_wallet/$tripId?expensesMode=false" else null,
    )
  }

  fun showCommunityMessageNotification(
    context: Context,
    senderName: String,
    messagePreview: String,
    destinationTag: String = "",
  ) {
    val cleanSender = senderName.trim().ifBlank { "Traveler" }
    val cleanMsg = messagePreview.trim().ifBlank { "Posted a new update" }
    val title =
      if (destinationTag.isNotBlank() && !destinationTag.equals("General", ignoreCase = true)) {
        "TRAOM Community • #$destinationTag"
      } else {
        "TRAOM Community"
      }
    postNotification(
      context = context,
      channelId = CHANNEL_COMMUNITY,
      notificationId = 8100,
      title = title,
      body = "$cleanSender: $cleanMsg",
      category = NotificationCompat.CATEGORY_MESSAGE,
      targetRoute = "community",
    )
  }

  fun showNewStoryNotification(
    context: Context,
    authorName: String,
    locationLabel: String = "",
  ) {
    val cleanAuthor = authorName.trim().ifBlank { "A traveler" }
    val detail =
      if (locationLabel.isNotBlank()) "$cleanAuthor shared a new story from $locationLabel"
      else "$cleanAuthor shared a new travel story"
    postNotification(
      context = context,
      channelId = CHANNEL_COMMUNITY,
      notificationId = 8200 + ((cleanAuthor.hashCode() and 0x7FFFFFFF) % 300),
      title = "New Travel Story",
      body = detail,
      category = NotificationCompat.CATEGORY_SOCIAL,
      targetRoute = "home",
    )
  }

  fun showStoryMentionNotification(
    context: Context,
    authorName: String,
    locationLabel: String = "",
  ) {
    val cleanAuthor = authorName.trim().ifBlank { "A traveler" }
    val cleanLoc = locationLabel.trim().takeIf { it.isNotBlank() && it != "Story" }
    val detail =
      if (cleanLoc != null) "$cleanAuthor mentioned you in their story from $cleanLoc. Tap to view or add to your story!"
      else "$cleanAuthor mentioned you in their story. Tap to view or add to your story!"
    postNotification(
      context = context,
      channelId = CHANNEL_COMMUNITY,
      notificationId = 8300 + ((cleanAuthor.hashCode() and 0x7FFFFFFF) % 300),
      title = "Mentioned in a Story",
      body = detail,
      category = NotificationCompat.CATEGORY_SOCIAL,
      targetRoute = "home",
    )
  }

  fun showNewFollowerNotification(
    context: Context,
    followerUid: String,
    followerName: String,
  ) {
    val cleanName = followerName.trim().ifBlank { "A traveler" }
    val key = followerUid.ifBlank { cleanName }
    postNotification(
      context = context,
      channelId = CHANNEL_COMMUNITY,
      notificationId = 8600 + ((key.hashCode() and 0x7FFFFFFF) % 300),
      title = "New Follower on TRAOM",
      body = "$cleanName started following you! You can now add them directly to your group trips.",
      category = NotificationCompat.CATEGORY_SOCIAL,
      targetRoute = "profile",
    )
  }

  fun showFollowRequestNotification(
    context: Context,
    followerUid: String,
    followerName: String,
  ) {
    val cleanName = followerName.trim().ifBlank { "A traveler" }
    val key = followerUid.ifBlank { cleanName }
    postNotification(
      context = context,
      channelId = CHANNEL_INVITES,
      notificationId = 8400 + ((key.hashCode() and 0x7FFFFFFF) % 190),
      title = "New Follow Request",
      body = "$cleanName wants to follow you on TRAOM. Tap to Accept or Decline.",
      category = NotificationCompat.CATEGORY_SOCIAL,
      targetRoute = "profile",
    )
  }

  fun showLiveLocationRequestNotification(
    context: Context,
    tripId: String,
    tripName: String,
    requesterName: String,
  ) {
    val cleanTrip = tripName.trim().ifBlank { "Trip Crew" }
    val cleanRequester = requesterName.trim().ifBlank { "A crew member" }
    val key = "${tripId}_${cleanRequester}"
    postNotification(
      context = context,
      channelId = CHANNEL_ALERTS,
      notificationId = 8900 + ((key.hashCode() and 0x7FFFFFFF) % 190),
      title = "Live Location Requested • $cleanTrip",
      body = "$cleanRequester asked you to turn on Live Location so your crew can track you safely.",
      category = NotificationCompat.CATEGORY_ALARM,
      targetRoute = if (tripId.isNotBlank()) "live_location/$tripId" else "trips",
    )
  }

  fun showTripEndDateReminderNotification(
    context: Context,
    tripId: String,
    tripName: String,
    endDate: String,
    daysPast: Int,
  ) {
    val cleanTrip = tripName.trim().ifBlank { "Your Active Trip" }
    val cleanEnd = endDate.trim().ifBlank { "scheduled date" }
    val whenLabel = if (daysPast <= 1) "yesterday" else "$daysPast days ago"
    postNotification(
      context = context,
      channelId = CHANNEL_ALERTS,
      notificationId = 8700 + ((tripId.hashCode() and 0x7FFFFFFF) % 190),
      title = "Trip Dates Ended • $cleanTrip",
      body = "Your trip ended $whenLabel ($cleanEnd). Tap to mark it Completed or extend the dates.",
      category = NotificationCompat.CATEGORY_ALARM,
      targetRoute = if (tripId.isNotBlank()) "trip_details/$tripId" else "trips",
    )
  }

  fun showRemotePushNotification(
    context: Context,
    title: String,
    body: String,
    channelType: String = "alerts",
    targetRoute: String? = null,
  ) {
    val channelId =
      when (channelType.lowercase()) {
        "invite", "invites" -> CHANNEL_INVITES
        "direct_chat", "dm" -> CHANNEL_DIRECT_CHAT
        "chat", "message" -> CHANNEL_CHAT
        "wallet", "expense", "payment" -> CHANNEL_WALLET
        "community", "story", "stories" -> CHANNEL_COMMUNITY
        "update", "app_update" -> CHANNEL_APP_UPDATES
        else -> CHANNEL_ALERTS
      }
    val cleanTitle = title.trim().ifBlank { "TRAOM Alert" }
    val cleanBody = body.trim().ifBlank { "You have a new update in TRAOM." }
    postNotification(
      context = context,
      channelId = channelId,
      notificationId = 9000 + (((cleanTitle + cleanBody).hashCode() and 0x7FFFFFFF) % 4000),
      title = cleanTitle,
      body = cleanBody,
      targetRoute = targetRoute,
    )
  }

  @SuppressLint("MissingPermission")
  fun showAppUpdateNotification(
    context: Context,
    config: AppReleaseConfig,
  ) {
    if (!hasNotificationPermission(context)) return
    runCatching {
      ensureChannels(context)
      val title = formatAppUpdateNotificationTitle(config)
      val body = formatAppUpdateNotificationBody(config)
      val shortSummary = config.message.trim().ifBlank { body }
      val versionLabel = config.latestVersionName.trim().ifBlank { "Latest" }
      val notificationId = 3200 + (config.latestVersionCode.coerceAtLeast(1) % 500)

      val openAppIntent =
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
      val openAppPendingIntent =
        PendingIntent.getActivity(
          context,
          notificationId,
          openAppIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

      val builder =
        NotificationCompat.Builder(context, CHANNEL_APP_UPDATES)
          .setSmallIcon(R.drawable.ic_traom_logo_fg)
          .setContentTitle(title)
          .setContentText(shortSummary)
          .setSubText("v$versionLabel • $APP_OWNER_PUBLIC_ALIAS")
          .setStyle(
            NotificationCompat.BigTextStyle()
              .setBigContentTitle(title)
              .bigText(body)
              .setSummaryText("Kindly update TRAOM to v$versionLabel")
          )
          .setPriority(NotificationCompat.PRIORITY_HIGH)
          .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
          .setDefaults(NotificationCompat.DEFAULT_ALL)
          .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
          .setAutoCancel(true)
          .setContentIntent(openAppPendingIntent)

      val cleanUrl = sanitizeAppUpdateUrl(config.updateUrl)
      val targetUrl =
        cleanUrl.ifBlank {
          "https://play.google.com/store/apps/details?id=${context.packageName}"
        }
      val updateLinkIntent =
        Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
      val updateActionPendingIntent =
        PendingIntent.getActivity(
          context,
          notificationId + 1000,
          updateLinkIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      builder.addAction(
        R.drawable.ic_traom_logo_fg,
        "Update Now",
        updateActionPendingIntent,
      )

      NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }
  }
}
