package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firestore.unwrapFirestoreMessage
import com.example.data.model.LiveLocation
import com.example.data.model.MemberSettlement
import com.example.data.model.PackingItem
import com.example.data.model.PendingTripInvite
import com.example.data.model.TravelerBadge
import com.example.data.model.Trip
import com.example.data.model.TripExpense
import com.example.data.model.TripMemory
import com.example.data.model.TripMessage
import com.example.data.model.WalletTransaction
import com.example.data.repository.TraomRepository
import com.example.data.repository.WriteSyncState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TripDetailViewModel(
  private val repository: TraomRepository,
  val tripId: String,
  val currentUserId: String,
  private val travelersFlow: StateFlow<List<TravelerBadge>>? = null,
) : ViewModel() {

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val events = _events.asSharedFlow()

  private var publishLocationJob: Job? = null

  val trip: StateFlow<UiState<Trip?>> =
    repository
      .observeTrip(tripId, currentUserId)
      .map<Trip?, UiState<Trip?>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing trip $tripId", firestoreError ?: error)
        emit(UiState.Error(unwrapFirestoreMessage(error, "Unable to load trip")))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val messages: StateFlow<List<TripMessage>> =
    repository
      .observeTripMessages(tripId, currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing chat", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val expenses: StateFlow<List<TripExpense>> =
    repository
      .observeTripExpenses(tripId, currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing expenses", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val locations: StateFlow<List<LiveLocation>> =
    repository
      .observeTripLocations(tripId, currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing locations", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val walletTransactions: StateFlow<List<WalletTransaction>> =
    repository
      .observeWalletTransactions(tripId, currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing wallet transactions", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val packingItems: StateFlow<List<PackingItem>> =
    repository
      .observePackingItems(tripId, currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing packing items", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val walletPoolBalance: StateFlow<Double> =
    walletTransactions
      .map { list ->
        list
          .filter { it.status == "COMPLETED" }
          .sumOf { tx ->
            when (tx.txType) {
              "TOP_UP" -> tx.amount
              "WALLET_PAY" -> -tx.amount
              else -> 0.0
            }
          }
          .coerceAtLeast(0.0)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = 0.0,
      )

  val memberUpiMap: StateFlow<Map<String, String>> =
    repository
      .observeTripMemberUpis(tripId, currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing member UPIs", firestoreError ?: error)
        emit(emptyMap())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyMap(),
      )

  val settlements: StateFlow<List<MemberSettlement>> =
    combine(
        trip,
        expenses,
        walletTransactions,
        (travelersFlow ?: repository.observeDiscoverableTravelers(currentUserId))
          .map { list -> list.map { TravelerBadge(uid = it.uid, name = it.name) } }
          .distinctUntilChanged()
          .catch { emit(emptyList()) },
        memberUpiMap,
      ) { tripState, expenseList, txList, travelers, upiMap ->
        val activeTrip = (tripState as? UiState.Success)?.data ?: return@combine emptyList()
        computeTripSettlements(activeTrip, expenseList, txList, travelers, currentUserId, upiMap)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val sentInvites: StateFlow<List<PendingTripInvite>> =
    repository
      .observeTripSentInvites(tripId, currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing sent invites", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val memories: StateFlow<List<TripMemory>> =
    repository.social
      .observeTripMemories(tripId, currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing trip memories", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  fun sendMessage(
    trip: Trip,
    senderName: String,
    content: String,
    replyToId: String = "",
    replyToSenderName: String = "",
    replyToContent: String = "",
  ) {
    viewModelScope.launch {
      repository
        .sendTripMessage(
          trip = trip,
          senderName = senderName,
          content = content,
          replyToId = replyToId,
          replyToSenderName = replyToSenderName,
          replyToContent = replyToContent,
        )
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not send message"))
        }
    }
  }

  fun editMessage(messageId: String, newContent: String) {
    viewModelScope.launch {
      repository
        .editTripMessage(tripId, messageId, newContent)
        .onSuccess { _events.tryEmit("Message edited") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not edit message"))
        }
    }
  }

  fun markMessagesSeen(messages: List<TripMessage>, viewerName: String) {
    viewModelScope.launch {
      repository.markTripMessagesSeen(tripId, messages, viewerName)
    }
  }

  fun deleteMessage(messageId: String) {
    viewModelScope.launch {
      repository
        .deleteTripMessage(tripId, messageId)
        .onSuccess { _events.tryEmit("Message deleted") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete message"))
        }
    }
  }

  fun deleteMessagesBatch(messageIds: List<String>) {
    if (messageIds.isEmpty()) return
    viewModelScope.launch {
      repository
        .deleteTripMessagesBatch(tripId, messageIds)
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

  fun addExpense(
    trip: Trip,
    title: String,
    category: String,
    amount: Double,
    paidByUid: String,
    paidByName: String,
    splitAmongUids: List<String>,
    receiptBase64: String = "",
  ) {
    viewModelScope.launch {
      repository
        .addTripExpense(
          trip = trip,
          title = title,
          category = category,
          amount = amount,
          paidByUid = paidByUid,
          paidByName = paidByName,
          splitAmongUids = splitAmongUids,
          receiptBase64 = receiptBase64,
        )
        .onSuccess { _events.tryEmit("Expense added") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not add expense"))
        }
    }
  }

  fun updateExpense(
    trip: Trip,
    expense: TripExpense,
    title: String,
    category: String,
    amount: Double,
    paidByUid: String,
    paidByName: String,
    splitAmongUids: List<String>,
    receiptBase64: String,
  ) {
    viewModelScope.launch {
      repository
        .updateTripExpense(
          trip = trip,
          expense = expense,
          title = title,
          category = category,
          amount = amount,
          paidByUid = paidByUid,
          paidByName = paidByName,
          splitAmongUids = splitAmongUids,
          receiptBase64 = receiptBase64,
        )
        .onSuccess { _events.tryEmit("Expense updated") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update expense"))
        }
    }
  }

  fun deleteExpense(expense: TripExpense) {
    viewModelScope.launch {
      repository
        .deleteTripExpense(expense)
        .onSuccess { _events.tryEmit("Expense deleted") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete expense"))
        }
    }
  }

  fun deleteWalletTransaction(tx: WalletTransaction) {
    viewModelScope.launch {
      repository
        .deleteWalletTransaction(tx)
        .onSuccess { _events.tryEmit("Payment removed from ledger") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete payment"))
        }
    }
  }

  fun syncMyUpiForTrip(trip: Trip, displayName: String, upiId: String) {
    viewModelScope.launch {
      repository.syncTripMemberUpi(trip, displayName, upiId)
    }
  }

  fun toggleSettled(expense: TripExpense) {
    viewModelScope.launch {
      repository
        .toggleExpenseSettled(expense)
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update settlement"))
        }
    }
  }

  fun topUpSharedWallet(
    trip: Trip,
    actorName: String,
    amount: Double,
    paymentChannel: String,
    payeeUpiId: String = "",
    note: String = "Pool Contribution",
  ) {
    viewModelScope.launch {
      repository
        .topUpSharedWallet(trip, actorName, amount, paymentChannel, payeeUpiId, note)
        .onSuccess { _events.tryEmit("Added funds to Shared Wallet Pool") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not add funds"))
        }
    }
  }

  fun payViaSharedWallet(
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
    onSuccess: (referenceCode: String) -> Unit = {},
    onFailure: (errorMessage: String) -> Unit = {},
  ) {
    viewModelScope.launch {
      repository
        .payViaSharedWallet(
          trip = trip,
          actorName = actorName,
          title = title,
          category = category,
          amount = amount,
          paymentChannel = paymentChannel,
          payeeName = payeeName,
          payeeUpiId = payeeUpiId,
          splitAmongUids = splitAmongUids,
          deductFromPool = deductFromPool,
          upiTxnId = upiTxnId,
          verificationSource = verificationSource,
          paidByUid = paidByUid,
          paidByName = paidByName,
          receiptBase64 = receiptBase64,
        )
        .onSuccess { ref ->
          _events.tryEmit("Payment recorded ($ref)")
          onSuccess(ref)
        }
        .onFailure { error ->
          val msg = unwrapFirestoreMessage(error, "Payment failed while saving ledger")
          _events.tryEmit(msg)
          onFailure(msg)
        }
    }
  }

  fun recordWalletSettlement(
    trip: Trip,
    actorName: String,
    counterpartyUid: String,
    counterpartyName: String,
    amount: Double,
    paymentChannel: String,
    payeeUpiId: String = "",
    upiTxnId: String = "",
    verificationSource: String = "SELF_LOGGED",
    onSuccess: (referenceCode: String) -> Unit = {},
    onFailure: (errorMessage: String) -> Unit = {},
  ) {
    viewModelScope.launch {
      repository
        .recordWalletSettlement(
          trip = trip,
          actorName = actorName,
          counterpartyUid = counterpartyUid,
          counterpartyName = counterpartyName,
          amount = amount,
          paymentChannel = paymentChannel,
          payeeUpiId = payeeUpiId,
          upiTxnId = upiTxnId,
          verificationSource = verificationSource,
        )
        .onSuccess { ref ->
          _events.tryEmit("Settlement successful ($ref)")
          onSuccess(ref)
        }
        .onFailure { error ->
          val msg = unwrapFirestoreMessage(error, "Settlement failed")
          _events.tryEmit(msg)
          onFailure(msg)
        }
    }
  }

  fun inviteMember(
    trip: Trip,
    memberUid: String,
    senderName: String = "Trip Organizer",
    recipientName: String = "Traveler",
  ) {
    viewModelScope.launch {
      repository
        .inviteMemberToTrip(trip, memberUid, senderName, recipientName)
        .onSuccess { _events.tryEmit("Safety invite sent to $recipientName (awaiting Accept/Decline)") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not send invite"))
        }
    }
  }

  fun cancelInvite(inviteId: String) {
    viewModelScope.launch {
      repository
        .cancelTripInvitation(inviteId)
        .onSuccess { _events.tryEmit("Invitation cancelled") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not cancel invitation"))
        }
    }
  }

  fun setMemberAdminRole(trip: Trip, memberUid: String, makeAdmin: Boolean) {
    viewModelScope.launch {
      repository
        .setMemberAdminRole(trip, memberUid, makeAdmin)
        .onSuccess {
          _events.tryEmit(
            if (makeAdmin) "Member promoted to Admin" else "Admin role removed"
          )
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update admin role"))
        }
    }
  }

  fun removeMember(trip: Trip, memberUid: String) {
    viewModelScope.launch {
      repository
        .removeMemberFromTrip(trip, memberUid)
        .onSuccess { _events.tryEmit("Member removed from group") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not remove member"))
        }
    }
  }

  fun leaveTrip(trip: Trip, onLeft: () -> Unit) {
    viewModelScope.launch {
      repository
        .leaveTrip(trip)
        .onSuccess {
          _events.tryEmit("You left the trip group")
          onLeft()
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not leave group"))
        }
    }
  }

  fun deleteTrip(trip: Trip, onDeleted: () -> Unit) {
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

  fun ensureInviteCode(trip: Trip, onReady: (String) -> Unit) {
    viewModelScope.launch {
      repository
        .ensureTripInviteCode(trip)
        .onSuccess { code -> onReady(code) }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not generate invite code"))
        }
    }
  }

  fun updateTripSettings(shareLiveLocation: Boolean, adminOnlyChat: Boolean) {
    viewModelScope.launch {
      repository
        .updateTripSettings(tripId, shareLiveLocation, adminOnlyChat)
        .onSuccess { _events.tryEmit("Trip settings updated") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update settings"))
        }
    }
  }

  fun updateTripPhoto(photoBase64: String) {
    viewModelScope.launch {
      repository
        .updateTripPhoto(tripId, photoBase64)
        .onSuccess {
          _events.tryEmit(
            if (photoBase64.isBlank()) "Group photo removed" else "Group profile photo updated"
          )
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update group photo"))
        }
    }
  }

  fun updateTripDetails(
    name: String,
    destination: String,
    startDate: String,
    endDate: String,
    estimatedBudget: Double,
  ) {
    viewModelScope.launch {
      repository
        .updateTripDetails(tripId, name, destination, startDate, endDate, estimatedBudget)
        .onSuccess { _events.tryEmit("Trip details updated") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update trip details"))
        }
    }
  }

  fun updateTripPinnedItinerary(steps: List<String>) {
    viewModelScope.launch {
      repository
        .updateTripPinnedItinerary(tripId, steps)
        .onSuccess {
          _events.tryEmit(
            if (steps.isEmpty()) "Pinned itinerary cleared" else "Trip itinerary updated"
          )
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update itinerary"))
        }
    }
  }

  fun addPackingItem(
    trip: Trip,
    title: String,
    category: String,
    assignedToUid: String = "",
    assignedToName: String = "",
  ) {
    viewModelScope.launch {
      repository
        .addPackingItem(trip, title, category, assignedToUid, assignedToName)
        .onSuccess { _events.tryEmit("Added \"$title\" to packing list") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not add packing item"))
        }
    }
  }

  fun addStarterPackingItems(trip: Trip) {
    viewModelScope.launch {
      repository
        .addStarterPackingItems(trip)
        .onSuccess { _events.tryEmit("Starter travel essentials added!") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not add starter checklist"))
        }
    }
  }

  fun togglePackingItem(itemId: String, packed: Boolean) {
    viewModelScope.launch {
      repository
        .togglePackingItem(tripId, itemId, packed)
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not update item"))
        }
    }
  }

  fun deletePackingItem(itemId: String) {
    viewModelScope.launch {
      repository
        .deletePackingItem(tripId, itemId)
        .onSuccess { _events.tryEmit("Item removed from checklist") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not delete item"))
        }
    }
  }

  fun sendTripPoll(
    trip: Trip,
    senderName: String,
    question: String,
    options: List<String>,
  ) {
    viewModelScope.launch {
      repository
        .sendTripPoll(trip, senderName, question, options)
        .onSuccess { _events.tryEmit("Crew poll posted!") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not create poll"))
        }
    }
  }

  fun voteOnTripPoll(messageId: String, optionIndex: Int) {
    viewModelScope.launch {
      repository
        .voteOnTripPoll(tripId, messageId, optionIndex)
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not record vote"))
        }
    }
  }

  fun markCompleted() {
    viewModelScope.launch {
      repository
        .markTripCompleted(tripId)
        .onSuccess { _events.tryEmit("Trip completed — live location automatically stopped") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not complete trip"))
        }
    }
  }

  fun publishLocation(
    trip: Trip,
    displayName: String,
    latitude: Double,
    longitude: Double,
    accuracyMeters: Double,
    isSharing: Boolean,
    isManualAction: Boolean = true,
  ) {
    if (!isManualAction && com.example.data.firestore.FirestoreQuotaGuard.isWriteCooldownActive()) {
      return
    }
    publishLocationJob?.cancel()
    publishLocationJob =
      viewModelScope.launch {
        repository
          .publishLiveLocation(
            trip = trip,
            displayName = displayName,
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracyMeters,
            isSharing = isSharing,
            diagnoseOnTimeout = isManualAction,
          )
          .onSuccess { syncState ->
            if (isSharing) {
              viewModelScope.launch {
                repository.clearLiveLocationRequest(trip.id, currentUserId)
              }
            }
            if (isManualAction) {
              val msg =
                when {
                  !isSharing && syncState == WriteSyncState.SYNCED -> "Live location sharing paused"
                  !isSharing -> "Location paused — syncing when network is ready"
                  syncState == WriteSyncState.SYNCED -> "Live location updated"
                  else -> "Live pin saved — syncing when network stabilizes"
                }
              _events.tryEmit(msg)
            }
          }
          .onFailure { error ->
            if (error !is CancellationException) {
              val isQuota = com.example.data.firestore.FirestoreQuotaGuard.recordIfQuotaExhausted(error)
              if (isManualAction || !isQuota) {
                _events.tryEmit(unwrapFirestoreMessage(error, "Could not update location"))
              }
            }
          }
      }
  }

  fun requestMemberLiveLocation(
    trip: Trip,
    requesterName: String,
    targetUid: String,
    targetName: String,
  ) {
    val cleanTarget = targetName.trim().ifBlank { "Crew Member" }
    viewModelScope.launch {
      repository
        .requestMemberLiveLocation(
          trip = trip,
          requesterName = requesterName,
          targetUid = targetUid,
          targetName = cleanTarget,
        )
        .onSuccess {
          _events.tryEmit("Live location request sent to $cleanTarget")
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not send live location request"))
        }
    }
  }

  fun uploadTripMemory(
    trip: Trip,
    uploaderName: String,
    photoBase64: String,
    caption: String,
    onDone: (Boolean) -> Unit = {},
  ) {
    viewModelScope.launch {
      repository.social
        .uploadTripMemory(
          trip = trip,
          uploaderName = uploaderName,
          photoBase64 = photoBase64,
          caption = caption,
          currentMemoryCount = memories.value.size,
        )
        .onSuccess {
          _events.tryEmit("Trip highlight added to Memory Vault!")
          onDone(true)
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not upload trip memory"))
          onDone(false)
        }
    }
  }

  fun deleteTripMemory(trip: Trip, memory: TripMemory) {
    viewModelScope.launch {
      repository.social
        .deleteTripMemory(trip, memory)
        .onSuccess { _events.tryEmit("Memory removed from vault") }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not remove memory"))
        }
    }
  }

  fun updateSharedAlbumUrl(trip: Trip, rawUrl: String, onDone: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      repository.social
        .updateTripSharedAlbumUrl(trip, rawUrl)
        .onSuccess { saved ->
          _events.tryEmit(
            if (saved.isBlank()) "Shared album link removed" else "Shared album link saved!"
          )
          onDone(true)
        }
        .onFailure { error ->
          _events.tryEmit(unwrapFirestoreMessage(error, "Could not save album link"))
          onDone(false)
        }
    }
  }

  private companion object {
    const val TAG = "TripDetailVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}

internal fun computeTripSettlements(
  trip: Trip,
  expenses: List<TripExpense>,
  walletTransactions: List<WalletTransaction>,
  travelers: List<TravelerBadge>,
  currentUserId: String,
  memberUpiMap: Map<String, String> = emptyMap(),
): List<MemberSettlement> {
  val nameMap = travelers.associate { it.uid to it.name }.toMutableMap()
  expenses.forEach { exp ->
    if (exp.paidByUid.isNotBlank() && exp.paidByUid != "SHARED_WALLET" && exp.paidByName.isNotBlank()) {
      nameMap.putIfAbsent(exp.paidByUid, exp.paidByName)
    }
  }
  walletTransactions.forEach { tx ->
    if (tx.actorUid.isNotBlank() && tx.actorName.isNotBlank()) {
      nameMap.putIfAbsent(tx.actorUid, tx.actorName)
    }
  }

  val balances = mutableMapOf<String, Double>()
  trip.memberUids.forEach { balances[it] = 0.0 }

  // 1. Pool contributions & peer settlements from Wallet Ledger
  walletTransactions
    .filter { it.status == "COMPLETED" }
    .forEach { tx ->
      when (tx.txType) {
        "TOP_UP" -> {
          balances[tx.actorUid] = (balances[tx.actorUid] ?: 0.0) + tx.amount
        }
        "SETTLEMENT" -> {
          balances[tx.actorUid] = (balances[tx.actorUid] ?: 0.0) + tx.amount
          if (tx.counterpartyUid.isNotBlank()) {
            balances[tx.counterpartyUid] = (balances[tx.counterpartyUid] ?: 0.0) - tx.amount
          }
        }
      }
    }

  // 2. Trip expenses (both legacy Shared Pool paid & out-of-pocket direct paid)
  expenses.forEach { expense ->
    val participants = expense.splitAmongUids.ifEmpty { trip.memberUids }
    if (participants.isEmpty()) return@forEach
    val share = expense.amount / participants.size.toDouble()
    val isSharedPool = expense.paidByUid == "SHARED_WALLET"
    if (!isSharedPool) {
      balances[expense.paidByUid] = (balances[expense.paidByUid] ?: 0.0) + expense.amount
    }
    participants.forEach { memberUid ->
      balances[memberUid] = (balances[memberUid] ?: 0.0) - share
      // Preserve legacy per-expense settledByUids credits for backward compatibility
      if (!isSharedPool && memberUid != expense.paidByUid && memberUid in expense.settledByUids) {
        balances[memberUid] = (balances[memberUid] ?: 0.0) + share
        balances[expense.paidByUid] = (balances[expense.paidByUid] ?: 0.0) - share
      }
    }
  }

  return balances.entries.map { (uid, net) ->
    val label =
      if (uid == currentUserId) {
        "You"
      } else {
        nameMap[uid] ?: "Member ${uid.take(4)}"
      }
    MemberSettlement(
      uid = uid,
      name = label,
      netBalance = net,
      upiId = memberUpiMap[uid].orEmpty(),
    )
  }
}
