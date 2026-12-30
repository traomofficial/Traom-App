package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val MAX_TRIP_MEMORIES = 10

val STORY_QUICK_EMOJIS: List<String> = listOf("🔥", "😍", "👏", "😂", "😮", "✈️")

@Keep
@IgnoreExtraProperties
data class TripMemory(
  @DocumentId val id: String = "",
  val tripId: String = "",
  val uploadedBy: String = "",
  val uploaderName: String = "",
  val photoBase64: String = "",
  val caption: String = "",
  val memberUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
)

fun sanitizeSharedAlbumUrl(rawUrl: String): String {
  val trimmed = rawUrl.trim()
  if (trimmed.isEmpty()) return ""
  if (trimmed.length > 500) return ""
  return if (trimmed.startsWith("https://", ignoreCase = true)) trimmed else ""
}

const val DELETED_DIRECT_MESSAGE_TEXT = "This message was deleted"

@Keep
@IgnoreExtraProperties
data class DirectChatThread(
  @DocumentId val id: String = "",
  val participantUids: List<String> = emptyList(),
  val participantNames: Map<String, String> = emptyMap(),
  val lastMessage: String = "",
  val lastSenderUid: String = "",
  val lastSenderName: String = "",
  @ServerTimestamp val lastMessageAt: Timestamp? = null,
  val unreadByUids: List<String> = emptyList(),
  val readAtByUid: Map<String, Timestamp> = emptyMap(),
  val clearedAtByUid: Map<String, Timestamp> = emptyMap(),
  val hiddenForUids: List<String> = emptyList(),
  val typingByUid: Map<String, Timestamp> = emptyMap(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

fun DirectChatThread.isHiddenFor(myUid: String): Boolean = myUid in hiddenForUids

fun DirectChatThread.clearedAtFor(myUid: String): Timestamp? = clearedAtByUid[myUid]

fun DirectChatThread.isPeerTyping(
  myUid: String,
  nowMs: Long = System.currentTimeMillis(),
): Boolean {
  val peerUid = otherParticipantUid(myUid)
  if (peerUid.isEmpty()) return false
  val typingMs = typingByUid[peerUid]?.toDate()?.time ?: return false
  val ageMs = nowMs - typingMs
  return ageMs in -5_000L..7_500L
}

fun DirectChatThread.isClearedThroughLatestFor(myUid: String): Boolean {
  val clearedMs = clearedAtByUid[myUid]?.toDate()?.time ?: return false
  val lastMsgMs = (lastMessageAt ?: createdAt)?.toDate()?.time ?: return true
  return clearedMs >= lastMsgMs
}

fun DirectChatThread.otherParticipantUid(myUid: String): String =
  participantUids.firstOrNull { it != myUid && it.isNotBlank() }.orEmpty()

fun DirectChatThread.otherParticipantName(
  myUid: String,
  travelersByUid: Map<String, TravelerBadge> = emptyMap(),
): String {
  val peerUid = otherParticipantUid(myUid)
  if (peerUid.isEmpty()) return "Traveler"
  val liveName = travelersByUid[peerUid]?.name?.trim().orEmpty()
  if (liveName.isNotEmpty()) return liveName
  return participantNames[peerUid]?.trim().orEmpty().ifBlank { "Traveler ${peerUid.take(5)}" }
}

fun DirectChatThread.peerReadTimestamp(myUid: String): Timestamp? {
  val peerUid = otherParticipantUid(myUid)
  if (peerUid.isEmpty()) return null
  return readAtByUid[peerUid]
}

fun DirectChatThread.isLastMessageSeenByPeer(myUid: String): Boolean {
  if (lastSenderUid != myUid) return false
  val peerUid = otherParticipantUid(myUid)
  if (peerUid.isEmpty()) return false
  val peerReadMs = readAtByUid[peerUid]?.toDate()?.time
  val lastMsgMs = (lastMessageAt ?: updatedAt ?: createdAt)?.toDate()?.time
  if (peerReadMs != null && lastMsgMs != null) {
    return peerReadMs >= lastMsgMs - 1_500L
  }
  return peerUid !in unreadByUids
}

fun buildDirectChatId(uidA: String, uidB: String): String {
  val cleanA = uidA.trim()
  val cleanB = uidB.trim()
  return if (cleanA < cleanB) "dm_${cleanA}_${cleanB}" else "dm_${cleanB}_${cleanA}"
}

enum class DirectMessageReceiptStatus {
  SENDING,
  SENT,
  SEEN,
}

@Keep
@IgnoreExtraProperties
data class DirectChatMessage(
  @DocumentId val id: String = "",
  val chatId: String = "",
  val senderId: String = "",
  val senderName: String = "",
  val content: String = "",
  val storyRefId: String = "",
  val storyRefCaption: String = "",
  val replyToId: String = "",
  val replyToSenderName: String = "",
  val replyToContent: String = "",
  val edited: Boolean = false,
  @ServerTimestamp val updatedAt: Timestamp? = null,
  val participantUids: List<String> = emptyList(),
  val deletedForUids: List<String> = emptyList(),
  val deletedForEveryone: Boolean = false,
  @ServerTimestamp val deletedAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @get:Exclude val isPendingSend: Boolean = false,
)

fun DirectChatMessage.isVisibleTo(myUid: String, clearedAt: Timestamp?): Boolean {
  if (myUid in deletedForUids) return false
  if (clearedAt != null && !isPendingSend) {
    val msgMs = createdAt?.toDate()?.time
    if (msgMs != null && msgMs <= clearedAt.toDate().time) {
      return false
    }
  }
  return true
}

fun resolveDirectMessageReceiptStatus(
  message: DirectChatMessage,
  thread: DirectChatThread?,
  myUid: String,
  peerUid: String,
  latestPeerMessageMs: Long? = null,
): DirectMessageReceiptStatus {
  if (message.isPendingSend || message.createdAt == null) {
    return DirectMessageReceiptStatus.SENDING
  }
  val msgMs = message.createdAt.toDate().time
  val threadPeerReadMs = thread?.readAtByUid?.get(peerUid)?.toDate()?.time
  val effectivePeerReadMs =
    listOfNotNull(threadPeerReadMs, latestPeerMessageMs).maxOrNull()
  if (effectivePeerReadMs != null && effectivePeerReadMs >= msgMs - 1_500L) {
    return DirectMessageReceiptStatus.SEEN
  }
  if (thread != null && peerUid.isNotBlank() && thread.lastSenderUid == myUid && peerUid !in thread.unreadByUids) {
    return DirectMessageReceiptStatus.SEEN
  }
  return DirectMessageReceiptStatus.SENT
}

data class StoryReactionEntry(
  val uid: String,
  val name: String,
  val emoji: String,
  val timestampMillis: Long,
)

data class StoryReplyEntry(
  val uid: String,
  val name: String,
  val message: String,
  val timestampMillis: Long,
)

fun encodeStoryReactionEntry(
  uid: String,
  name: String,
  emoji: String,
  timestampMillis: Long = System.currentTimeMillis(),
): String {
  val safeName = name.replace("::", " ").trim().ifBlank { "Traveler" }.take(60)
  val safeEmoji = emoji.replace("::", "").trim().ifBlank { "🔥" }.take(12)
  return "${uid.trim()}::$safeName::$safeEmoji::$timestampMillis"
}

fun encodeStoryReplyEntry(
  uid: String,
  name: String,
  message: String,
  timestampMillis: Long = System.currentTimeMillis(),
): String {
  val safeName = name.replace("::", " ").trim().ifBlank { "Traveler" }.take(60)
  val safeMsg = message.replace("::", " ").replace("\n", " ").trim().take(200)
  return "${uid.trim()}::$safeName::$safeMsg::$timestampMillis"
}

fun parseStoryReactions(rawEntries: List<String>): List<StoryReactionEntry> =
  rawEntries
    .mapNotNull { raw ->
      val parts = raw.split("::")
      if (parts.size < 3) return@mapNotNull null
      val uid = parts[0].trim()
      val name = parts[1].trim().ifBlank { "Traveler" }
      val emoji = parts[2].trim()
      val ts = parts.getOrNull(3)?.trim()?.toLongOrNull() ?: 0L
      if (uid.isEmpty() || emoji.isEmpty()) null
      else StoryReactionEntry(uid = uid, name = name, emoji = emoji, timestampMillis = ts)
    }
    .sortedByDescending { it.timestampMillis }

fun parseStoryReplies(rawEntries: List<String>): List<StoryReplyEntry> =
  rawEntries
    .mapNotNull { raw ->
      val parts = raw.split("::")
      if (parts.size < 3) return@mapNotNull null
      val uid = parts[0].trim()
      val name = parts[1].trim().ifBlank { "Traveler" }
      val msg = parts[2].trim()
      val ts = parts.getOrNull(3)?.trim()?.toLongOrNull() ?: 0L
      if (uid.isEmpty() || msg.isEmpty()) null
      else StoryReplyEntry(uid = uid, name = name, message = msg, timestampMillis = ts)
    }
    .sortedByDescending { it.timestampMillis }

enum class NotificationCategory {
  REQUESTS,
  ACTIVITY,
}

sealed interface NotificationTarget {
  data class FollowRequest(val followerUid: String, val followerName: String) : NotificationTarget

  data class TripInvite(val invite: PendingTripInvite) : NotificationTarget

  data class DirectChat(val peerUid: String, val peerName: String) : NotificationTarget

  data class Story(val storyId: String) : NotificationTarget

  data class TripDetail(val tripId: String) : NotificationTarget

  data object CommunityChat : NotificationTarget
}

data class InAppNotificationItem(
  val id: String,
  val category: NotificationCategory,
  val title: String,
  val subtitle: String,
  val badgeEmoji: String,
  val timestampMillis: Long,
  val isActionableRequest: Boolean = false,
  val target: NotificationTarget,
)
