package com.example.data.repository

import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.DirectChatMessage
import com.example.data.model.DirectChatThread
import com.example.data.model.MAX_TRIP_MEMORIES
import com.example.data.model.Trip
import com.example.data.model.TripMemory
import com.example.data.model.buildDirectChatId
import com.example.data.model.encodeStoryReactionEntry
import com.example.data.model.encodeStoryReplyEntry
import com.example.data.model.isAdmin
import com.example.data.model.resolvePublicActorName
import com.example.data.model.sanitizeSharedAlbumUrl
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class TraomSocialRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth,
) {
  private fun requireUid(): String =
    auth.currentUser?.uid ?: throw IllegalStateException("Please sign in to continue.")

  private fun publicActorName(rawName: String, fallback: String = "Traveler", maxLength: Int = 80): String =
    resolvePublicActorName(auth.currentUser?.email, rawName, fallback, maxLength)

  // =========================================================================
  // 1. SHARED TRIP MEMORIES (Option 1 Hybrid Vault: Top 10 HD + Album Link)
  // =========================================================================

  fun observeTripMemories(tripId: String, currentUserId: String): Flow<List<TripMemory>> {
    val path = "trips/$tripId/memories"
    return db
      .collection("trips")
      .document(tripId)
      .collection("memories")
      .whereArrayContains("memberUids", currentUserId)
      .snapshots()
      .map { snap ->
        snap.documents
          .mapNotNull { doc ->
            doc.toObject(TripMemory::class.java, ServerTimestampBehavior.ESTIMATE)
          }
          .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        throw IllegalStateException(handleFirestoreError(e, OperationType.LIST, path), e)
      }
      .flowOn(Dispatchers.IO)
  }

  suspend fun uploadTripMemory(
    trip: Trip,
    uploaderName: String,
    photoBase64: String,
    caption: String,
    currentMemoryCount: Int,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      val path = "trips/${trip.id}/memories"
      runCatching {
        val uid = requireUid()
        if (uid !in trip.memberUids) {
          throw IllegalStateException("Only trip members can upload memories.")
        }
        if (currentMemoryCount >= MAX_TRIP_MEMORIES) {
          throw IllegalStateException(
            "Highlight vault is full ($MAX_TRIP_MEMORIES/$MAX_TRIP_MEMORIES). Link a Shared Album for unlimited originals or remove an older highlight."
          )
        }
        val cleanPhoto = photoBase64.trim()
        if (cleanPhoto.length < 32 || cleanPhoto.length > 360_000) {
          throw IllegalArgumentException("Photo size is outside allowed limit. Please pick another image.")
        }
        val memId = "mem_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val safeName = publicActorName(uploaderName, fallback = "Traveler", maxLength = 80)
        val safeCaption = caption.trim().take(180)
        val payload =
          hashMapOf<String, Any>(
            "tripId" to trip.id,
            "uploadedBy" to uid,
            "uploaderName" to safeName,
            "photoBase64" to cleanPhoto,
            "caption" to safeCaption,
            "memberUids" to trip.memberUids.distinct(),
            "createdAt" to FieldValue.serverTimestamp(),
          )
        db
          .collection("trips")
          .document(trip.id)
          .collection("memories")
          .document(memId)
          .set(payload)
          .await()
        memId
      }.fold(
        onSuccess = { Result.success(it) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.CREATE, path), e))
        },
      )
    }

  suspend fun deleteTripMemory(trip: Trip, memory: TripMemory): Result<Unit> =
    withContext(Dispatchers.IO) {
      val path = "trips/${trip.id}/memories/${memory.id}"
      runCatching {
        val uid = requireUid()
        if (memory.uploadedBy != uid && !trip.isAdmin(uid)) {
          throw IllegalStateException("Only the uploader or a trip admin can remove this memory.")
        }
        db
          .collection("trips")
          .document(trip.id)
          .collection("memories")
          .document(memory.id)
          .delete()
          .await()
        Unit
      }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.DELETE, path), e))
        },
      )
    }

  suspend fun updateTripSharedAlbumUrl(trip: Trip, rawUrl: String): Result<String> =
    withContext(Dispatchers.IO) {
      val path = "trips/${trip.id}"
      runCatching {
        val uid = requireUid()
        if (!trip.isAdmin(uid)) {
          throw IllegalStateException("Only a trip admin can update the Shared Album link.")
        }
        val trimmed = rawUrl.trim()
        val sanitized =
          if (trimmed.isEmpty()) {
            ""
          } else {
            val withScheme =
              if (trimmed.startsWith("https://", ignoreCase = true)) trimmed
              else if (trimmed.startsWith("http://", ignoreCase = true)) {
                throw IllegalArgumentException("Please use a secure https:// album link (Google Photos / Drive).")
              } else {
                "https://$trimmed"
              }
            sanitizeSharedAlbumUrl(withScheme).also {
              if (it.isEmpty()) {
                throw IllegalArgumentException("Please enter a valid https:// album URL.")
              }
            }
          }
        db
          .collection("trips")
          .document(trip.id)
          .update(
            mapOf(
              "sharedAlbumUrl" to sanitized,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
        sanitized
      }.fold(
        onSuccess = { Result.success(it) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        },
      )
    }

  // =========================================================================
  // 2. 1-ON-1 PRIVATE CHAT (STRICTLY MUTUAL FOLLOWERS)
  // =========================================================================

  fun observeDirectChats(currentUserId: String): Flow<List<DirectChatThread>> {
    val path = "direct_chats"
    return db
      .collection("direct_chats")
      .whereArrayContains("participantUids", currentUserId)
      .snapshots()
      .map { snap ->
        snap.documents
          .mapNotNull { doc ->
            doc.toObject(DirectChatThread::class.java, ServerTimestampBehavior.ESTIMATE)
          }
          .sortedByDescending {
            it.lastMessageAt?.toDate()?.time
              ?: it.updatedAt?.toDate()?.time
              ?: it.createdAt?.toDate()?.time
              ?: 0L
          }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        throw IllegalStateException(handleFirestoreError(e, OperationType.LIST, path), e)
      }
      .flowOn(Dispatchers.IO)
  }

  fun observeDirectMessages(chatId: String, currentUserId: String): Flow<List<DirectChatMessage>> {
    val path = "direct_chats/$chatId/messages"
    return db
      .collection("direct_chats")
      .document(chatId)
      .collection("messages")
      .whereArrayContains("participantUids", currentUserId)
      .snapshots()
      .map { snap ->
        snap.documents
          .mapNotNull { doc ->
            doc
              .toObject(DirectChatMessage::class.java, ServerTimestampBehavior.ESTIMATE)
              ?.copy(isPendingSend = doc.metadata.hasPendingWrites())
          }
          .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        throw IllegalStateException(handleFirestoreError(e, OperationType.LIST, path), e)
      }
      .flowOn(Dispatchers.IO)
  }

  suspend fun sendDirectMessage(
    peerUid: String,
    peerName: String,
    myName: String,
    content: String,
    storyRefId: String = "",
    storyRefCaption: String = "",
    replyToId: String = "",
    replyToSenderName: String = "",
    replyToContent: String = "",
  ): Result<String> =
    withContext(Dispatchers.IO) {
      val cleanPeerUid = peerUid.trim()
      val uid = auth.currentUser?.uid.orEmpty()
      val chatId = buildDirectChatId(uid, cleanPeerUid)
      val path = "direct_chats/$chatId"
      runCatching {
        val myUid = requireUid()
        if (cleanPeerUid.isEmpty() || cleanPeerUid == myUid) {
          throw IllegalArgumentException("Invalid recipient.")
        }
        val cleanContent = content.trim().take(1000)
        if (cleanContent.isEmpty()) {
          throw IllegalArgumentException("Message cannot be empty.")
        }
        val sortedParticipants = listOf(myUid, cleanPeerUid).sorted()
        val safeMyName = publicActorName(myName, fallback = "Traveler", maxLength = 80)
        val safePeerName = peerName.trim().ifBlank { "Traveler" }.take(80)
        val threadRef = db.collection("direct_chats").document(chatId)
        val existingSnap =
          runCatching { threadRef.get().await() }.getOrNull()
        val exists = existingSnap != null && existingSnap.exists()

        if (!exists) {
          val threadPayload =
            hashMapOf<String, Any>(
              "participantUids" to sortedParticipants,
              "participantNames" to
                mapOf(
                  myUid to safeMyName,
                  cleanPeerUid to safePeerName,
                ),
              "lastMessage" to cleanContent,
              "lastSenderUid" to myUid,
              "lastSenderName" to safeMyName,
              "lastMessageAt" to FieldValue.serverTimestamp(),
              "unreadByUids" to listOf(cleanPeerUid),
              "readAtByUid" to mapOf(myUid to FieldValue.serverTimestamp()),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          threadRef.set(threadPayload).await()
        }

        val msgId = "dmmsg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val msgRef = threadRef.collection("messages").document(msgId)
        val msgPayload =
          hashMapOf<String, Any>(
            "chatId" to chatId,
            "senderId" to myUid,
            "senderName" to safeMyName,
            "content" to cleanContent,
            "storyRefId" to storyRefId.trim().take(128),
            "storyRefCaption" to storyRefCaption.trim().take(160),
            "replyToId" to replyToId.trim().take(128),
            "replyToSenderName" to replyToSenderName.trim().take(80),
            "replyToContent" to replyToContent.trim().take(300),
            "participantUids" to sortedParticipants,
            "createdAt" to FieldValue.serverTimestamp(),
          )

        if (exists) {
          val batch = db.batch()
          batch.set(msgRef, msgPayload)
          batch.update(
            threadRef,
            mapOf(
              "participantNames" to
                mapOf(
                  myUid to safeMyName,
                  cleanPeerUid to safePeerName,
                ),
              "lastMessage" to cleanContent,
              "lastSenderUid" to myUid,
              "lastSenderName" to safeMyName,
              "lastMessageAt" to FieldValue.serverTimestamp(),
              "unreadByUids" to listOf(cleanPeerUid),
              "readAtByUid.$myUid" to FieldValue.serverTimestamp(),
              "hiddenForUids" to emptyList<String>(),
              "typingByUid.$myUid" to FieldValue.delete(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          batch.commit().await()
        } else {
          msgRef.set(msgPayload).await()
        }
        msgId
      }.fold(
        onSuccess = { Result.success(it) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.WRITE, path), e))
        },
      )
    }

  suspend fun markDirectChatRead(chatId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      val path = "direct_chats/$chatId"
      runCatching {
        val myUid = requireUid()
        if (chatId.isBlank()) return@runCatching Unit
        val ref = db.collection("direct_chats").document(chatId)
        val snap = runCatching { ref.get().await() }.getOrNull() ?: return@runCatching Unit
        if (!snap.exists()) return@runCatching Unit
        val currentUnread =
          (snap.get("unreadByUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val readMap = snap.get("readAtByUid") as? Map<*, *>
        val myLastReadMs =
          (readMap?.get(myUid) as? com.google.firebase.Timestamp)?.toDate()?.time ?: 0L
        val lastMsgMs =
          (snap.getTimestamp("lastMessageAt") ?: snap.getTimestamp("createdAt"))
            ?.toDate()
            ?.time ?: 0L
        val needsReadReceiptUpdate =
          (myUid in currentUnread) ||
            (myLastReadMs == 0L) ||
            (lastMsgMs > 0L && myLastReadMs < lastMsgMs)
        if (!needsReadReceiptUpdate) return@runCatching Unit
        ref
          .update(
            mapOf(
              "unreadByUids" to FieldValue.arrayRemove(myUid),
              "readAtByUid.$myUid" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
        Unit
      }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        },
      )
    }

  suspend fun deleteDirectMessage(chatId: String, messageId: String): Result<Unit> =
    deleteDirectMessagesForEveryone(
      chatId = chatId,
      messageIds = listOf(messageId),
      affectsLatestMessage = false,
    )

  suspend fun deleteDirectMessagesForMe(
    chatId: String,
    messageIds: List<String>,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      val cleanIds = messageIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
      val path = "direct_chats/$chatId/messages"
      runCatching {
        val myUid = requireUid()
        if (chatId.isBlank() || cleanIds.isEmpty()) return@runCatching Unit
        val messagesCol = db.collection("direct_chats").document(chatId).collection("messages")
        cleanIds.chunked(200).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { msgId ->
            batch.update(
              messagesCol.document(msgId),
              "deletedForUids",
              FieldValue.arrayUnion(myUid),
            )
          }
          batch.commit().await()
        }
        Unit
      }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        },
      )
    }

  suspend fun deleteDirectMessagesForEveryone(
    chatId: String,
    messageIds: List<String>,
    affectsLatestMessage: Boolean,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      val cleanIds = messageIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
      val path = "direct_chats/$chatId/messages"
      runCatching {
        requireUid()
        if (chatId.isBlank() || cleanIds.isEmpty()) return@runCatching Unit
        val threadRef = db.collection("direct_chats").document(chatId)
        val messagesCol = threadRef.collection("messages")
        val tombstonePayload =
          mapOf(
            "content" to com.example.data.model.DELETED_DIRECT_MESSAGE_TEXT,
            "storyRefId" to "",
            "storyRefCaption" to "",
            "replyToId" to "",
            "replyToSenderName" to "",
            "replyToContent" to "",
            "deletedForEveryone" to true,
            "deletedAt" to FieldValue.serverTimestamp(),
          )
        cleanIds.chunked(180).forEachIndexed { chunkIdx, chunk ->
          val batch = db.batch()
          chunk.forEach { msgId ->
            batch.update(messagesCol.document(msgId), tombstonePayload)
          }
          if (affectsLatestMessage && chunkIdx == 0) {
            batch.update(
              threadRef,
              mapOf(
                "lastMessage" to com.example.data.model.DELETED_DIRECT_MESSAGE_TEXT,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          batch.commit().await()
        }
        Unit
      }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        },
      )
    }

  suspend fun editDirectMessage(
    chatId: String,
    messageId: String,
    newContent: String,
    affectsLatestMessage: Boolean,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      val cleanMsgId = messageId.trim()
      val cleanContent = newContent.trim().take(1000)
      val path = "direct_chats/$chatId/messages/$cleanMsgId"
      runCatching {
        requireUid()
        if (chatId.isBlank() || cleanMsgId.isEmpty()) {
          throw IllegalArgumentException("Invalid message.")
        }
        if (cleanContent.isEmpty()) {
          throw IllegalArgumentException("Message cannot be empty.")
        }
        val threadRef = db.collection("direct_chats").document(chatId)
        val msgRef = threadRef.collection("messages").document(cleanMsgId)
        val batch = db.batch()
        batch.update(
          msgRef,
          mapOf(
            "content" to cleanContent,
            "edited" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        if (affectsLatestMessage) {
          batch.update(
            threadRef,
            mapOf(
              "lastMessage" to cleanContent,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        batch.commit().await()
        Unit
      }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        },
      )
    }

  suspend fun setDirectChatTyping(
    chatId: String,
    isTyping: Boolean,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      val path = "direct_chats/$chatId"
      runCatching {
        val myUid = requireUid()
        if (chatId.isBlank()) return@runCatching Unit
        val threadRef = db.collection("direct_chats").document(chatId)
        val value: Any =
          if (isTyping) FieldValue.serverTimestamp() else FieldValue.delete()
        threadRef
          .update(
            mapOf(
              "typingByUid.$myUid" to value,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          .await()
        Unit
      }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(e)
        },
      )
    }

  suspend fun clearDirectChatForMe(chatId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      val path = "direct_chats/$chatId"
      runCatching {
        val myUid = requireUid()
        if (chatId.isBlank()) return@runCatching Unit
        val threadRef = db.collection("direct_chats").document(chatId)
        val snap = runCatching { threadRef.get().await() }.getOrNull() ?: return@runCatching Unit
        if (!snap.exists()) return@runCatching Unit
        threadRef
          .update(
            mapOf(
              "clearedAtByUid.$myUid" to FieldValue.serverTimestamp(),
              "unreadByUids" to FieldValue.arrayRemove(myUid),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
        Unit
      }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        },
      )
    }

  suspend fun deleteDirectChatsForMe(chatIds: List<String>): Result<Unit> =
    withContext(Dispatchers.IO) {
      val cleanChatIds = chatIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
      val path = "direct_chats"
      runCatching {
        val myUid = requireUid()
        if (cleanChatIds.isEmpty()) return@runCatching Unit
        val existingRefs =
          cleanChatIds.mapNotNull { id ->
            val ref = db.collection("direct_chats").document(id)
            val snap = runCatching { ref.get().await() }.getOrNull()
            if (snap != null && snap.exists()) ref else null
          }
        existingRefs.chunked(180).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { ref ->
            batch.update(
              ref,
              mapOf(
                "clearedAtByUid.$myUid" to FieldValue.serverTimestamp(),
                "hiddenForUids" to FieldValue.arrayUnion(myUid),
                "unreadByUids" to FieldValue.arrayRemove(myUid),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          batch.commit().await()
        }
        Unit
      }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        },
      )
    }

  // =========================================================================
  // 3. STORY QUICK EMOJI REACTIONS & SHORT REPLIES
  // =========================================================================

  suspend fun addStoryReaction(
    storyId: String,
    reactorName: String,
    emoji: String,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      val path = "travel_stories/$storyId"
      runCatching {
        val uid = requireUid()
        val safeName = publicActorName(reactorName, fallback = "Traveler", maxLength = 60)
        val entry = encodeStoryReactionEntry(uid = uid, name = safeName, emoji = emoji)
        db
          .collection("travel_stories")
          .document(storyId)
          .update("reactionEntries", FieldValue.arrayUnion(entry))
          .await()
        Unit
      }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        },
      )
    }

  suspend fun addStoryReply(
    storyId: String,
    replierName: String,
    message: String,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      val path = "travel_stories/$storyId"
      runCatching {
        val uid = requireUid()
        val clean = message.trim().take(200)
        if (clean.isEmpty()) {
          throw IllegalArgumentException("Reply cannot be empty.")
        }
        val safeName = publicActorName(replierName, fallback = "Traveler", maxLength = 60)
        val entry = encodeStoryReplyEntry(uid = uid, name = safeName, message = clean)
        db
          .collection("travel_stories")
          .document(storyId)
          .update("replyEntries", FieldValue.arrayUnion(entry))
          .await()
        Unit
      }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = { e ->
          if (e is CancellationException) throw e
          Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        },
      )
    }
}
