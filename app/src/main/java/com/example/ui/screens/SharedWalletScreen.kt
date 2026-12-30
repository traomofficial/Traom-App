package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.widget.Toast
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.util.generateTripSummaryPdf
import com.example.util.shareTripSummaryPdfFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.data.model.MemberSettlement
import com.example.data.model.TravelerBadge
import com.example.data.model.Trip
import com.example.data.model.TripExpense
import com.example.data.model.WalletTransaction
import com.example.data.model.isAdmin
import com.example.ui.components.ParsedUpiQr
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomEmptyState
import com.example.ui.components.TraomTextField
import com.example.ui.components.TraomTopBar
import com.example.ui.components.formatCurrency
import com.example.ui.components.rememberBase64ImageBitmap
import com.example.ui.components.traomDialogModifier
import com.example.ui.components.traomResponsiveScreen
import com.example.ui.screens.WalletPaymentOutcome
import com.example.ui.screens.WalletPaymentOutcomeDialog
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.viewmodel.UiState
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

internal const val SHARED_WALLET_COMING_SOON = true

internal data class CrewPaymentStat(
  val uid: String,
  val name: String,
  val totalPaid: Double,
  val fractionOfTotal: Float,
  val txCount: Int,
)

internal fun isTripCompletedStatus(status: String?): Boolean =
  status != null && !status.equals("active", ignoreCase = true)

internal fun filterWalletExpenses(
  expenses: List<TripExpense>,
  query: String,
  category: String,
): List<TripExpense> {
  val trimmedQuery = query.trim().lowercase()
  return expenses.filter { expense ->
    val categoryMatch =
      category.equals("All", ignoreCase = true) ||
        expense.category.equals(category, ignoreCase = true)
    val queryMatch =
      trimmedQuery.isEmpty() ||
        expense.title.lowercase().contains(trimmedQuery) ||
        expense.paidByName.lowercase().contains(trimmedQuery) ||
        expense.category.lowercase().contains(trimmedQuery)
    categoryMatch && queryMatch
  }
}

internal fun computeCrewPaymentStats(
  trip: Trip,
  expenses: List<TripExpense>,
): List<CrewPaymentStat> {
  if (expenses.isEmpty()) return emptyList()
  val totalAmount = expenses.sumOf { it.amount }.coerceAtLeast(1.0)
  val grouped = mutableMapOf<String, Pair<Double, Int>>()
  val resolvedNames = mutableMapOf<String, String>()
  expenses.forEach { exp ->
    val key = exp.paidByUid.ifBlank { exp.paidByName.ifBlank { "crew" } }
    val prev = grouped[key] ?: (0.0 to 0)
    grouped[key] = (prev.first + exp.amount) to (prev.second + 1)
    if (exp.paidByName.isNotBlank()) {
      resolvedNames[key] = exp.paidByName
    }
  }
  return grouped.entries
    .map { (uid, pair) ->
      CrewPaymentStat(
        uid = uid,
        name = resolvedNames[uid].orEmpty().ifBlank { "Traveler" },
        totalPaid = pair.first,
        fractionOfTotal = (pair.first / totalAmount).toFloat().coerceIn(0f, 1f),
        txCount = pair.second,
      )
    }
    .sortedByDescending { it.totalPaid }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedWalletScreen(
  tripState: UiState<Trip?>,
  expenses: List<TripExpense>,
  walletTransactions: List<WalletTransaction>,
  walletPoolBalance: Double,
  settlements: List<MemberSettlement>,
  currentUserId: String,
  currentUserName: String,
  currentUserUpiId: String = "",
  onBack: () -> Unit,
  onSyncMyUpi: (trip: Trip, displayName: String, upiId: String) -> Unit = { _, _, _ -> },
  onAddExpense: (
    trip: Trip,
    title: String,
    category: String,
    amount: Double,
    paidByUid: String,
    paidByName: String,
    splitAmongUids: List<String>,
    receiptBase64: String,
  ) -> Unit,
  onUpdateExpense: (
    trip: Trip,
    expense: TripExpense,
    title: String,
    category: String,
    amount: Double,
    paidByUid: String,
    paidByName: String,
    splitAmongUids: List<String>,
    receiptBase64: String,
  ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
  onDeleteExpense: (TripExpense) -> Unit = {},
  onDeleteWalletTransaction: (WalletTransaction) -> Unit = {},
  onToggleSettled: (TripExpense) -> Unit = {},
  onPayViaWallet: (
    trip: Trip,
    actorName: String,
    title: String,
    category: String,
    amount: Double,
    channel: String,
    payeeName: String,
    payeeUpiId: String,
    splitAmongUids: List<String>,
    deductFromPool: Boolean,
    upiTxnId: String,
    verificationSource: String,
    paidByUid: String,
    paidByName: String,
    receiptBase64: String,
    onSuccess: (referenceCode: String) -> Unit,
    onFailure: (errorMessage: String) -> Unit,
  ) -> Unit,
  onRecordSettlement: (
    trip: Trip,
    actorName: String,
    counterpartyUid: String,
    counterpartyName: String,
    amount: Double,
    channel: String,
    payeeUpiId: String,
    upiTxnId: String,
    verificationSource: String,
    onSuccess: (referenceCode: String) -> Unit,
    onFailure: (errorMessage: String) -> Unit,
  ) -> Unit,
  onTopUpPool: (
    trip: Trip,
    actorName: String,
    amount: Double,
    channel: String,
    note: String,
  ) -> Unit = { _, _, _, _, _ -> },
  travelers: List<TravelerBadge> = emptyList(),
  onOpenTravelerProfile: (uid: String, fallbackName: String) -> Unit = { _, _ -> },
  expensesMode: Boolean = false,
  isAppAdmin: Boolean = false,
  onSwitchToExpenses: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val trip = (tripState as? UiState.Success)?.data
  if (!expensesMode && SHARED_WALLET_COMING_SOON && !isAppAdmin) {
    SharedWalletComingSoonView(
      tripName = trip?.name,
      onBack = onBack,
      onOpenExpenses = onSwitchToExpenses,
      modifier = modifier,
    )
    return
  }
  val isTripCompleted = remember(trip?.status) { isTripCompletedStatus(trip?.status) }
  val isTripAdmin = remember(trip, currentUserId) { trip?.isAdmin(currentUserId) == true }
  var showAddExpenseDialog by remember { mutableStateOf(false) }
  var showGatewayPayDialog by rememberSaveable { mutableStateOf(false) }
  var gatewaySessionKey by rememberSaveable { mutableLongStateOf(0L) }
  var showQrScannerDialog by remember { mutableStateOf(false) }
  var showCrewListDialog by remember { mutableStateOf(false) }

  // Persist scanned QR across Activity recreation when switching to PhonePe/GPay/Paytm/BHIM
  var scannedQrUpiId by rememberSaveable { mutableStateOf("") }
  var scannedQrMerchant by rememberSaveable { mutableStateOf("") }
  var scannedQrAmount by rememberSaveable { mutableStateOf("") }
  var scannedQrNote by rememberSaveable { mutableStateOf("") }
  var scannedQrRawUri by rememberSaveable { mutableStateOf("") }
  val scannedQrPayload =
    remember(scannedQrUpiId, scannedQrMerchant, scannedQrAmount, scannedQrNote, scannedQrRawUri) {
      if (scannedQrUpiId.isNotBlank() || scannedQrRawUri.isNotBlank()) {
        ParsedUpiQr(
          upiId = scannedQrUpiId,
          merchantName = scannedQrMerchant,
          amountText = scannedQrAmount,
          note = scannedQrNote,
          rawQrUri = scannedQrRawUri,
        )
      } else {
        null
      }
    }
  fun clearScannedQr() {
    scannedQrUpiId = ""
    scannedQrMerchant = ""
    scannedQrAmount = ""
    scannedQrNote = ""
    scannedQrRawUri = ""
  }
  fun setScannedQr(parsed: ParsedUpiQr) {
    scannedQrUpiId = parsed.upiId
    scannedQrMerchant = parsed.merchantName
    scannedQrAmount = parsed.amountText
    scannedQrNote = parsed.note
    scannedQrRawUri = parsed.rawQrUri
  }

  var isSavingGatewayPayment by remember { mutableStateOf(false) }
  var gatewaySaveError by remember { mutableStateOf<String?>(null) }
  var settleTarget by remember { mutableStateOf<MemberSettlement?>(null) }
  var settleTargetAmount by remember { mutableStateOf<Double?>(null) }
  var isSavingSettlement by remember { mutableStateOf(false) }
  var settlementSaveError by remember { mutableStateOf<String?>(null) }
  var editingExpense by remember { mutableStateOf<TripExpense?>(null) }
  var deletingExpense by remember { mutableStateOf<TripExpense?>(null) }
  var deletingTransaction by remember { mutableStateOf<WalletTransaction?>(null) }
  var previewReceipt by remember { mutableStateOf<Pair<String, String>?>(null) }
  var paymentOutcome by remember { mutableStateOf<WalletPaymentOutcome?>(null) }

  // Automatically sync current user's profile UPI ID to trip-scoped member_upi so crew can settle with 1 tap
  LaunchedEffect(trip?.id, currentUserId, currentUserName, currentUserUpiId, isTripCompleted) {
    if (trip != null && !isTripCompleted && currentUserId.isNotBlank()) {
      onSyncMyUpi(trip, currentUserName, currentUserUpiId)
    }
  }

  // 0 = Payments, 1 = Splits & Bills
  var selectedTab by rememberSaveable(expensesMode, isTripCompleted) {
    mutableIntStateOf(if (expensesMode || isTripCompleted) 1 else 0)
  }
  val effectiveTab = if (expensesMode) 1 else selectedTab
  var selectedCategory by remember { mutableStateOf("All") }
  var expenseSearchQuery by remember { mutableStateOf("") }
  val categories = listOf("All", "Food", "Stay", "Travel", "Activity", "Other")
  val visibleExpenses =
    remember(expenses, selectedCategory, expenseSearchQuery) {
      filterWalletExpenses(expenses, expenseSearchQuery, selectedCategory)
    }
  val filteredTotalSpent = remember(visibleExpenses) { visibleExpenses.sumOf { it.amount } }
  val totalSpent = remember(expenses) { expenses.sumOf { it.amount } }
  val crewStats =
    remember(trip, visibleExpenses) {
      if (trip == null) emptyList() else computeCrewPaymentStats(trip, visibleExpenses)
    }
  val myNetBalance =
    remember(settlements, currentUserId) {
      settlements.firstOrNull { it.uid == currentUserId }?.netBalance ?: 0.0
    }
  val crewMembers =
    remember(trip, settlements, currentUserId, currentUserName, currentUserUpiId) {
      val fromSettlements =
        settlements.map { s ->
          CrewMemberOption(
            uid = s.uid,
            name = if (s.uid == currentUserId) "You" else s.name,
            upiId = if (s.uid == currentUserId) currentUserUpiId.ifBlank { s.upiId } else s.upiId,
          )
        }
      val base =
        if (fromSettlements.isNotEmpty()) {
          fromSettlements
        } else {
          trip?.memberUids.orEmpty().map { uid ->
            CrewMemberOption(
              uid = uid,
              name = if (uid == currentUserId) "You" else "Member ${uid.take(4)}",
              upiId = if (uid == currentUserId) currentUserUpiId else "",
            )
          }
        }
      base.sortedBy { if (it.uid == currentUserId) 0 else 1 }
    }
  val simplifiedTransfers = remember(settlements) { computeSimplifiedTransfers(settlements) }
  val pdfScope = rememberCoroutineScope()
  var isGeneratingSummaryPdf by remember { mutableStateOf(false) }
  val shareFinalSummaryPdf: () -> Unit = {
    if (trip != null && !isGeneratingSummaryPdf) {
      isGeneratingSummaryPdf = true
      val snapshotTrip = trip
      val snapshotExpenses = expenses.toList()
      val shareSettlements =
        settlements.map { s ->
          if (s.uid == currentUserId) s.copy(name = currentUserName.ifBlank { "Me" }) else s
        }
      val shareTransfers = computeSimplifiedTransfers(shareSettlements)
      pdfScope.launch {
        val pdfFile =
          withContext(Dispatchers.IO) {
            generateTripSummaryPdf(
              context = context,
              trip = snapshotTrip,
              expenses = snapshotExpenses,
              settlements = shareSettlements,
              transfers = shareTransfers,
            )
          }
        isGeneratingSummaryPdf = false
        if (pdfFile != null) {
          val totalFormatted = formatCurrency(snapshotExpenses.sumOf { it.amount }, snapshotTrip.currency)
          val launched =
            shareTripSummaryPdfFile(
              context = context,
              pdfFile = pdfFile,
              tripName = snapshotTrip.name,
              destination = snapshotTrip.destination,
              totalFormatted = totalFormatted,
            )
          if (!launched) {
            Toast.makeText(context, "Unable to open share sheet for PDF.", Toast.LENGTH_SHORT).show()
          }
        } else {
          val fallbackText = buildTripSummaryText(snapshotTrip, snapshotExpenses, shareSettlements, shareTransfers)
          shareTripSummaryText(context, fallbackText, snapshotTrip.name)
        }
      }
    }
  }

  val travelersByUid = remember(travelers) { travelers.associateBy { it.uid } }
  val expensesById = remember(expenses) { expenses.associateBy { it.id } }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      if (trip != null && !isTripCompleted && (expensesMode || !isAppAdmin)) {
        FloatingActionButton(
          onClick = {
            if (effectiveTab == 0) {
              clearScannedQr()
              gatewaySaveError = null
              gatewaySessionKey += 1L
              showGatewayPayDialog = true
            } else {
              showAddExpenseDialog = true
            }
          },
          shape = RoundedCornerShape(18.dp),
          containerColor = TraomGold,
          contentColor = TraomOnGold,
          modifier = Modifier.navigationBarsPadding().size(58.dp).testTag("wallet_add_expense_fab"),
        ) {
          Icon(
            imageVector = if (effectiveTab == 0) Icons.Filled.Payment else Icons.Filled.Add,
            contentDescription = if (effectiveTab == 0) "Pay & Split via UPI" else "Add Expense",
            modifier = Modifier.size(26.dp),
          )
        }
      }
    },
  ) { innerPadding ->
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .padding(innerPadding),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      if (trip == null) {
        TraomTopBar(
          title = if (expensesMode) "Trip Expenses" else "Shared Wallet",
          subtitle = if (expensesMode) "Track, split & export trip bills" else "UPI payments & expense ledger",
          onBack = onBack,
        )
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
          TraomEmptyState(
            icon = if (expensesMode) Icons.AutoMirrored.Filled.ReceiptLong else Icons.Filled.AccountBalanceWallet,
            title = "Select or Create a Trip",
            message =
              if (expensesMode) {
                "Create or open a group trip first to log expenses, view crew balances, and share PDF summaries."
              } else {
                "Create a group trip first to pay via UPI, log expenses, and split bills with your crew."
              },
          )
        }
      } else {
        if (expensesMode) {
          ExpensesDashboardBody(
            trip = trip,
            expenses = expenses,
            settlements = settlements,
            simplifiedTransfers = simplifiedTransfers,
            crewMembers = crewMembers,
            travelersByUid = travelersByUid,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            isTripCompleted = isTripCompleted,
            isTripAdmin = isTripAdmin,
            isGeneratingSummaryPdf = isGeneratingSummaryPdf,
            navBottomPadding = navBottomPadding,
            onBack = onBack,
            onOpenCrewList = { showCrewListDialog = true },
            onShareSummaryPdf = shareFinalSummaryPdf,
            onOpenSettle = { member, suggestedAmt ->
              settleTarget = member
              settleTargetAmount = suggestedAmt
            },
            onOpenTravelerProfile = onOpenTravelerProfile,
            onViewReceipt = { title, receiptBase64 ->
              previewReceipt = title to receiptBase64
            },
            onEditExpense = { editingExpense = it },
            onDeleteExpense = { deletingExpense = it },
          )
        } else if (isAppAdmin) {
          AdminSharedWalletDashboardBody(
            trip = trip,
            walletTransactions = walletTransactions,
            settlements = settlements,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            isTripCompleted = isTripCompleted,
            isTripAdmin = isTripAdmin,
            navBottomPadding = navBottomPadding,
            onBack = onBack,
            onOpenScanQr = { if (!isTripCompleted) showQrScannerDialog = true },
            onOpenPayViaUpi = {
              if (!isTripCompleted) {
                clearScannedQr()
                gatewaySaveError = null
                gatewaySessionKey += 1L
                showGatewayPayDialog = true
              }
            },
            onOpenSettle = { member ->
              settleTarget = member
              settleTargetAmount = minOf(kotlin.math.abs(myNetBalance), member.netBalance)
            },
            onRequestDeleteTransaction = { deletingTransaction = it },
          )
        } else {
        val crewCount = trip.memberUids.size.coerceAtLeast(crewMembers.size).coerceAtLeast(1)

        if (!expensesMode) {
          // Top verified UPI-Only Ledger strip
          WalletVerifiedTopStrip(
            tripName = trip.name,
            crewCount = crewCount,
          )
        }

        // Custom Header Row: Back circle + Title + optional UPI ONLY badge + overlapping crew avatar stack
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack)
                .testTag("wallet_back_button"),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              color = TraomSurfaceElevated,
              shape = CircleShape,
              border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
              modifier = Modifier.size(42.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Back",
                  tint = TraomTextPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = if (expensesMode) "Trip Expenses" else "Shared Wallet",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 21.sp,
                ),
                color = TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              if (!expensesMode) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                  color = TraomGoldSoft,
                  shape = RoundedCornerShape(50),
                  border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.5f)),
                ) {
                  Text(
                    text = "UPI ONLY",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 10.sp,
                      letterSpacing = 0.5.sp,
                    ),
                    color = TraomGold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text =
                if (expensesMode) "${trip.name} • $crewCount crew • Split Ledger"
                else "${trip.name} • Split & Expense Ledger",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          CrewAvatarOverlapStack(
            crewMembers = crewMembers,
            travelersByUid = travelersByUid,
            onClick = { showCrewListDialog = true },
          )
        }

        LazyColumn(
          contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 112.dp + navBottomPadding),
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          // Luxury Hero Summary Card with subtle warm gold top-right glow
          item {
            Surface(
              color = TraomSurface,
              shape = RoundedCornerShape(24.dp),
              border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.65f)),
              modifier = Modifier.fillMaxWidth().testTag("wallet_hero_summary_card"),
            ) {
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .background(
                      brush =
                        Brush.radialGradient(
                          colors = listOf(TraomGold.copy(alpha = 0.14f), Color.Transparent),
                          center = Offset(720f, 80f),
                          radius = 520f,
                        )
                    )
                    .padding(20.dp)
              ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "Total Trip Spend",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TraomTextSecondary,
                      )
                      Spacer(modifier = Modifier.height(6.dp))
                      Text(
                        text = formatCurrency(totalSpent, trip.currency),
                        style = MaterialTheme.typography.headlineLarge.copy(
                          fontWeight = FontWeight.ExtraBold,
                          fontSize = 34.sp,
                        ),
                        color = TraomGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("wallet_total_spend"),
                      )
                      Spacer(modifier = Modifier.height(6.dp))
                      val expLabel = if (expenses.size == 1) "1 bill" else "${expenses.size} bills"
                      val perPersonAvg = if (crewCount > 0) totalSpent / crewCount else totalSpent
                      Text(
                        text =
                          if (expensesMode) "$expLabel • ${formatCurrency(perPersonAvg, trip.currency)}/person"
                          else "$expLabel • Split among $crewCount crew",
                        style = MaterialTheme.typography.bodySmall,
                        color = TraomTextSecondary,
                      )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Inset Your Balance box matching reference screenshot
                    Surface(
                      color = TraomBackground.copy(alpha = 0.58f),
                      shape = RoundedCornerShape(18.dp),
                      border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.55f)),
                      modifier = Modifier.testTag("wallet_your_balance_box"),
                    ) {
                      Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.End,
                      ) {
                        Text(
                          text = "Your Balance",
                          style = MaterialTheme.typography.labelMedium,
                          color = TraomTextSecondary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val balanceText =
                          when {
                            myNetBalance > 0.5 -> "+${formatCurrency(myNetBalance, trip.currency)}"
                            myNetBalance < -0.5 -> "-${formatCurrency(-myNetBalance, trip.currency)}"
                            else -> formatCurrency(0.0, trip.currency)
                          }
                        val balanceColor =
                          when {
                            myNetBalance > 0.5 -> TraomSuccess
                            myNetBalance < -0.5 -> TraomError
                            else -> TraomGold
                          }
                        Text(
                          text = balanceText,
                          style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                          ),
                          color = balanceColor,
                          maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                          text =
                            when {
                              myNetBalance > 0.5 -> "Crew owes you"
                              myNetBalance < -0.5 -> "You owe crew"
                              else -> "All settled"
                            },
                          style = MaterialTheme.typography.labelSmall,
                          color = TraomTextSecondary,
                        )
                      }
                    }
                  }

                  if (expensesMode && trip.estimatedBudget > 0.0) {
                    val budgetRatio = (totalSpent / trip.estimatedBudget).toFloat()
                    val isOverBudget = budgetRatio > 1f
                    val budgetPercent = (budgetRatio * 100f).toInt()
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "Trip Budget Progress",
                        style = MaterialTheme.typography.labelMedium,
                        color = TraomTextSecondary,
                      )
                      Text(
                        text = "$budgetPercent% of ${formatCurrency(trip.estimatedBudget, trip.currency)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isOverBudget) TraomError else TraomGold,
                      )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                      progress = { budgetRatio.coerceIn(0f, 1f) },
                      modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                      color = if (isOverBudget) TraomError else TraomGold,
                      trackColor = TraomSurfaceElevated,
                    )
                  }

                  Spacer(modifier = Modifier.height(18.dp))

                  if (expensesMode) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      Button(
                        onClick = { if (!isTripCompleted) showAddExpenseDialog = true },
                        enabled = !isTripCompleted,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("expenses_add_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        colors =
                          ButtonDefaults.buttonColors(
                            containerColor = TraomGold,
                            contentColor = TraomOnGold,
                            disabledContainerColor = TraomSurfaceElevated,
                            disabledContentColor = TraomTextSecondary,
                          ),
                      ) {
                        Icon(
                          imageVector = if (isTripCompleted) Icons.Filled.Lock else Icons.Filled.Add,
                          contentDescription = null,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = if (isTripCompleted) "Expenses Locked" else "Add Expense",
                          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }

                      OutlinedButton(
                        onClick = shareFinalSummaryPdf,
                        enabled = expenses.isNotEmpty() && !isGeneratingSummaryPdf,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("expenses_share_pdf_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        colors =
                          ButtonDefaults.outlinedButtonColors(
                            containerColor = if (expenses.isEmpty()) TraomSurfaceElevated else com.example.ui.theme.TraomGoldTintBgDeep,
                          ),
                        border =
                          BorderStroke(
                            1.2.dp,
                            if (expenses.isEmpty()) TraomBorder else TraomGold.copy(alpha = 0.65f),
                          ),
                      ) {
                        if (isGeneratingSummaryPdf) {
                          CircularProgressIndicator(
                            color = TraomGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                          )
                        } else {
                          Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = if (expenses.isEmpty()) TraomTextSecondary else TraomGold,
                            modifier = Modifier.size(18.dp),
                          )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = if (isGeneratingSummaryPdf) "Creating PDF..." else "Share PDF",
                          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                          color = if (expenses.isEmpty()) TraomTextSecondary else TraomGold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  } else {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      OutlinedButton(
                        onClick = { if (!isTripCompleted) showQrScannerDialog = true },
                        enabled = !isTripCompleted,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("wallet_scan_qr_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        colors =
                          ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isTripCompleted) TraomSurfaceElevated else com.example.ui.theme.TraomGoldTintBgDeep,
                          ),
                        border =
                          BorderStroke(
                            1.2.dp,
                            if (isTripCompleted) TraomBorder else TraomGold.copy(alpha = 0.65f),
                          ),
                      ) {
                        Icon(
                          imageVector = if (isTripCompleted) Icons.Filled.Lock else Icons.Filled.QrCodeScanner,
                          contentDescription = null,
                          tint = if (isTripCompleted) TraomTextSecondary else TraomGold,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = if (isTripCompleted) "Scan Locked" else "Scan QR",
                          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                          color = if (isTripCompleted) TraomTextSecondary else TraomGold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }

                      Button(
                        onClick = {
                          if (!isTripCompleted) {
                            clearScannedQr()
                            gatewaySaveError = null
                            gatewaySessionKey += 1L
                            showGatewayPayDialog = true
                          }
                        },
                        enabled = !isTripCompleted,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("wallet_pay_gateway_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        colors =
                          ButtonDefaults.buttonColors(
                            containerColor = TraomGold,
                            contentColor = TraomOnGold,
                            disabledContainerColor = TraomSurfaceElevated,
                            disabledContentColor = TraomTextSecondary,
                          ),
                      ) {
                        Icon(
                          imageVector = if (isTripCompleted) Icons.Filled.Lock else Icons.Filled.Payment,
                          contentDescription = null,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = if (isTripCompleted) "Pay Locked" else "Pay & Split",
                          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }

                  if (isTripCompleted) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                      color = TraomSurfaceElevated,
                      shape = RoundedCornerShape(12.dp),
                      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
                      modifier = Modifier.fillMaxWidth().testTag("wallet_completed_lock_banner"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Lock,
                          contentDescription = "Trip completed lock",
                          tint = TraomGold,
                          modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                          text =
                            if (expensesMode) {
                              "Trip Completed • Adding or editing expenses is locked. Crew graph, balances & PDF export remain open."
                            } else {
                              "Trip Completed • Scan QR, Pay & new expenses are locked. Crew payment graph & history remain open."
                            },
                          style = MaterialTheme.typography.bodySmall,
                          color = TraomTextSecondary,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Full-width Capsule Segmented Tab Switcher (Payments | Splits & Bills) — hidden in dedicated Expenses mode
          if (!expensesMode) {
            item {
              Surface(
                color = TraomSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(5.dp),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  listOf(0 to "Payments", 1 to "Splits & Bills").forEach { (tabIdx, label) ->
                    val selected = selectedTab == tabIdx
                    Surface(
                      onClick = { selectedTab = tabIdx },
                      modifier =
                        Modifier
                          .weight(1f)
                          .heightIn(min = 46.dp)
                          .testTag("wallet_tab_$tabIdx"),
                      color = if (selected) TraomGold else Color.Transparent,
                      shape = RoundedCornerShape(14.dp),
                    ) {
                      Box(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = label,
                          style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                          ),
                          color = if (selected) TraomOnGold else TraomTextSecondary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          if (effectiveTab == 0) {
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Payment History",
                    style = MaterialTheme.typography.titleLarge.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 21.sp,
                    ),
                    color = TraomTextPrimary,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "All verified UPI payments by crew members",
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextSecondary,
                  )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                  color = TraomSurface,
                  shape = RoundedCornerShape(50),
                  border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
                ) {
                  val txnCount = walletTransactions.size
                  Text(
                    text = "$txnCount ${if (txnCount == 1) "txn" else "txns"}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = TraomTextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                  )
                }
              }
            }

            if (walletTransactions.isEmpty()) {
              item {
                TraomEmptyState(
                  icon = Icons.Filled.AccountBalanceWallet,
                  title = "No Payments Yet",
                  message =
                    if (isTripCompleted) {
                      "This trip is completed. No payments were recorded."
                    } else {
                      "Scan a QR or tap Pay & Split to pay via UPI and automatically split with your crew."
                    },
                  actionText = if (isTripCompleted) null else "Pay & Split Bill",
                  onAction = if (isTripCompleted) null else ({
                    clearScannedQr()
                    gatewaySaveError = null
                    gatewaySessionKey += 1L
                    showGatewayPayDialog = true
                  }),
                )
              }
            } else {
              items(walletTransactions, key = { it.id }) { tx ->
                val canDeleteTx = !isTripCompleted && (tx.actorUid == currentUserId || isTripAdmin)
                val linkedExpense = expensesById[tx.linkedExpenseId]
                val actorPhoto = travelersByUid[tx.actorUid]?.photoBase64
                WalletLedgerCard(
                  tx = tx,
                  actorPhotoBase64 = actorPhoto,
                  splitWays = (linkedExpense?.splitAmongUids?.size ?: crewCount).coerceAtLeast(1),
                  canDelete = canDeleteTx,
                  onActorClick = {
                    if (tx.actorUid.isNotBlank()) {
                      onOpenTravelerProfile(tx.actorUid, tx.actorName.ifBlank { "Traveler" })
                    }
                  },
                  onDeleteClick = { deletingTransaction = tx },
                )
              }
            }
          } else {
            // Splits & Bills Tab — Share Final Summary PDF + Search + Category Filter Chips
            item(key = "wallet_expense_filters") {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!expensesMode && expenses.isNotEmpty()) {
                  OutlinedButton(
                    onClick = shareFinalSummaryPdf,
                    enabled = !isGeneratingSummaryPdf,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("wallet_share_summary_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                  ) {
                    if (isGeneratingSummaryPdf) {
                      CircularProgressIndicator(
                        color = TraomGold,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                      )
                    } else {
                      Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = "Share final trip summary PDF",
                        tint = TraomGold,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text =
                        if (isGeneratingSummaryPdf) "Generating PDF Summary..."
                        else "Share Final Summary PDF (WhatsApp)",
                      color = TraomTextPrimary,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                TraomTextField(
                  value = expenseSearchQuery,
                  onValueChange = { expenseSearchQuery = it },
                  label = "",
                  placeholder = "Search expenses by title, payer, or category...",
                  leadingIcon = Icons.Filled.Search,
                  testTag = "wallet_expense_search_input",
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  categories.forEach { cat ->
                    FilterChip(
                      selected = selectedCategory == cat,
                      onClick = { selectedCategory = cat },
                      label = { Text(if (cat == "Other") "Other (Crew)" else cat) },
                      colors =
                        FilterChipDefaults.filterChipColors(
                          selectedContainerColor = TraomGold,
                          selectedLabelColor = TraomOnGold,
                          containerColor = TraomSurfaceElevated,
                          labelColor = TraomTextSecondary,
                        ),
                      modifier = Modifier.testTag("wallet_category_chip_${cat.lowercase()}"),
                    )
                  }
                }
                if (selectedCategory != "All" || expenseSearchQuery.isNotBlank()) {
                  Surface(
                    color = TraomGoldSoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("wallet_filtered_subtotal_banner"),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "${visibleExpenses.size} matching ${if (visibleExpenses.size == 1) "expense" else "expenses"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TraomTextPrimary,
                      )
                      Text(
                        text = "Subtotal: ${formatCurrency(filteredTotalSpent, trip.currency)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TraomGold,
                      )
                    }
                  }
                }
              }
            }

            if (crewStats.isNotEmpty()) {
              item {
                CrewPaymentHistoryGraphCard(
                  stats = crewStats,
                  expenses = visibleExpenses,
                  currency = trip.currency,
                  isTripCompleted = isTripCompleted,
                )
              }
            }

            if (simplifiedTransfers.isNotEmpty()) {
              item {
                TraomCard(modifier = Modifier.fillMaxWidth().testTag("who_pays_whom_card")) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "Who Pays Whom",
                        style = MaterialTheme.typography.titleMedium,
                        color = TraomTextPrimary,
                      )
                      Text(
                        text = "Simplified minimum transfers to settle all dues",
                        style = MaterialTheme.typography.bodySmall,
                        color = TraomTextSecondary,
                      )
                    }
                    IconButton(
                      onClick = shareFinalSummaryPdf,
                      enabled = !isGeneratingSummaryPdf,
                      modifier = Modifier.size(48.dp).testTag("wallet_transfers_share_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = "Share final summary PDF",
                        tint = TraomGold,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  simplifiedTransfers.forEach { transfer ->
                    val isMyPayment = transfer.fromUid == currentUserId
                    val creditorMember = settlements.firstOrNull { it.uid == transfer.toUid }
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                          Text(
                            text = transfer.fromName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isMyPayment) TraomError else TraomTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "pays",
                            tint = TraomGold,
                            modifier = Modifier.padding(horizontal = 6.dp).size(14.dp),
                          )
                          Text(
                            text = transfer.toName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TraomSuccess,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        if (transfer.toUpiId.isNotBlank()) {
                          Text(
                            text = "UPI ready: ${transfer.toUpiId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TraomTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                      Spacer(modifier = Modifier.width(8.dp))
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                          text = formatCurrency(transfer.amount, trip.currency),
                          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                          color = TraomGold,
                        )
                        if (!isTripCompleted && isMyPayment && creditorMember != null) {
                          Spacer(modifier = Modifier.width(8.dp))
                          Surface(
                            onClick = {
                              settleTarget = creditorMember
                              settleTargetAmount = transfer.amount
                            },
                            color = TraomGoldSoft,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, TraomGold),
                            modifier = Modifier.testTag("simplified_settle_${transfer.toUid}"),
                          ) {
                            Text(
                              text = "Pay",
                              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                              color = TraomGold,
                              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            if (settlements.isNotEmpty()) {
              item {
                TraomCard(modifier = Modifier.fillMaxWidth()) {
                  Text(
                    text = "Crew Split Balances",
                    style = MaterialTheme.typography.titleMedium,
                    color = TraomTextPrimary,
                  )
                  Spacer(modifier = Modifier.height(10.dp))
                  settlements.forEach { member ->
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = member.name,
                          style = MaterialTheme.typography.bodyMedium,
                          color = TraomTextPrimary,
                        )
                        if (member.uid != currentUserId && member.upiId.isNotBlank()) {
                          Text(
                            text = "UPI: ${member.upiId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TraomTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                      val label =
                        when {
                          member.netBalance < -0.5 ->
                            "Owes ${formatCurrency(-member.netBalance, trip.currency)}"
                          member.netBalance > 0.5 ->
                            "Gets ${formatCurrency(member.netBalance, trip.currency)}"
                          else -> "Settled"
                        }
                      val color =
                        when {
                          member.netBalance < -0.5 -> TraomError
                          member.netBalance > 0.5 -> TraomSuccess
                          else -> TraomTextSecondary
                        }
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = color)
                        if (!isTripCompleted && member.uid != currentUserId && member.netBalance > 0.5 && myNetBalance < -0.5) {
                          Spacer(modifier = Modifier.width(8.dp))
                          Surface(
                            onClick = {
                              settleTarget = member
                              settleTargetAmount = null
                            },
                            color = TraomGoldSoft,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, TraomGold),
                            modifier = Modifier.testTag("settle_member_${member.uid}"),
                          ) {
                            Text(
                              text = "Settle",
                              style = MaterialTheme.typography.labelMedium,
                              color = TraomGold,
                              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            item {
              Text(
                text = if (isTripCompleted) "Crew Payment History (Completed)" else "Expense History",
                style = MaterialTheme.typography.titleLarge,
                color = TraomTextPrimary,
              )
            }

            if (visibleExpenses.isEmpty()) {
              item {
                TraomEmptyState(
                  icon = Icons.AutoMirrored.Filled.ReceiptLong,
                  title = "No Expenses Recorded",
                  message =
                    if (isTripCompleted) {
                      "This trip is completed. No expenses were logged."
                    } else {
                      "Tap + to log an expense (use Other for extra open crew expenses) or pay via Shared Wallet / UPI."
                    },
                  actionText = if (isTripCompleted) null else "Add First Expense",
                  onAction = if (isTripCompleted) null else ({ showAddExpenseDialog = true }),
                )
              }
            } else {
              items(visibleExpenses, key = { it.id }) { expense ->
                val payerMember = settlements.firstOrNull { it.uid == expense.paidByUid }
                val canEditOrDelete = !isTripCompleted && (expense.createdBy == currentUserId || isTripAdmin)
                val canQuickSettle =
                  !isTripCompleted &&
                    payerMember != null &&
                    payerMember.uid != currentUserId &&
                    payerMember.netBalance > 0.5 &&
                    myNetBalance < -0.5
                ExpenseHistoryCard(
                  expense = expense,
                  currentUserId = currentUserId,
                  isPaidByMe = expense.paidByUid == currentUserId,
                  isSettledByMe = currentUserId in expense.settledByUids,
                  isReadOnly = isTripCompleted,
                  canEditOrDelete = canEditOrDelete,
                  canQuickSettleWithPayer = canQuickSettle,
                  onQuickSettle = {
                    if (payerMember != null) {
                      settleTarget = payerMember
                      settleTargetAmount = null
                    }
                  },
                  onViewReceipt = {
                    if (expense.receiptBase64.isNotBlank()) {
                      previewReceipt = expense.title to expense.receiptBase64
                    }
                  },
                  onEdit = { editingExpense = expense },
                  onDelete = { deletingExpense = expense },
                )
              }
            }
          }
        }
        }

        if (showAddExpenseDialog && !isTripCompleted) {
          AddExpenseDialog(
            currency = trip.currency,
            crewMembers = crewMembers,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            onDismiss = { showAddExpenseDialog = false },
            onSave = { title, category, amount, _, _, splitUids, receiptBase64 ->
              val resolvedName = currentUserName.ifBlank { "Traveler" }
              onAddExpense(
                trip,
                title,
                category,
                amount,
                currentUserId,
                resolvedName,
                splitUids.ifEmpty { trip.memberUids },
                receiptBase64,
              )
              showAddExpenseDialog = false
            },
          )
        }

        val expToEdit = editingExpense
        if (expToEdit != null && !isTripCompleted) {
          EditExpenseDialog(
            expense = expToEdit,
            currency = trip.currency,
            crewMembers = crewMembers,
            currentUserId = currentUserId,
            onDismiss = { editingExpense = null },
            onSave = { title, category, amount, _, _, splitUids, receiptBase64 ->
              val lockedPayerUid = expToEdit.paidByUid.ifBlank { currentUserId }
              val lockedPayerName =
                if (lockedPayerUid == currentUserId) currentUserName.ifBlank { expToEdit.paidByName.ifBlank { "Traveler" } }
                else expToEdit.paidByName.ifBlank { "Member" }
              onUpdateExpense(
                trip,
                expToEdit,
                title,
                category,
                amount,
                lockedPayerUid,
                lockedPayerName,
                splitUids.ifEmpty { trip.memberUids },
                receiptBase64,
              )
              editingExpense = null
            },
          )
        }

        val expToDelete = deletingExpense
        if (expToDelete != null) {
          AlertDialog(
            onDismissRequest = { deletingExpense = null },
            properties = TraomDialogProperties,
            modifier = Modifier.traomDialogModifier().testTag("delete_expense_confirm_dialog"),
            containerColor = TraomSurface,
            title = { Text("Delete Expense?", color = TraomTextPrimary) },
            text = {
              val linkedNote =
                if (expToDelete.linkedTxId.isNotBlank()) {
                  " This will also remove its linked payment entry from Payment History and recalculate crew balances."
                } else {
                  " Crew balances will automatically recalculate."
                }
              Text(
                text = "Remove \"${expToDelete.title}\" (${formatCurrency(expToDelete.amount, expToDelete.currency)})?$linkedNote",
                style = MaterialTheme.typography.bodyMedium,
                color = TraomTextSecondary,
              )
            },
            confirmButton = {
              TextButton(
                onClick = {
                  onDeleteExpense(expToDelete)
                  deletingExpense = null
                },
                modifier = Modifier.testTag("confirm_delete_expense_button"),
              ) {
                Text("Delete", color = TraomError, fontWeight = FontWeight.Bold)
              }
            },
            dismissButton = {
              TextButton(onClick = { deletingExpense = null }) {
                Text("Cancel", color = TraomTextSecondary)
              }
            },
          )
        }

        val txToDelete = deletingTransaction
        if (txToDelete != null) {
          AlertDialog(
            onDismissRequest = { deletingTransaction = null },
            properties = TraomDialogProperties,
            modifier = Modifier.traomDialogModifier().testTag("delete_wallet_tx_confirm_dialog"),
            containerColor = TraomSurface,
            title = { Text("Delete Payment Entry?", color = TraomTextPrimary) },
            text = {
              val linkedNote =
                if (txToDelete.linkedExpenseId.isNotBlank()) {
                  " Its linked split bill will also be removed and crew balances will recalculate."
                } else {
                  " Crew settlement balances will automatically recalculate."
                }
              Text(
                text = "Remove \"${txToDelete.title}\" (${formatCurrency(txToDelete.amount, txToDelete.currency)})?$linkedNote",
                style = MaterialTheme.typography.bodyMedium,
                color = TraomTextSecondary,
              )
            },
            confirmButton = {
              TextButton(
                onClick = {
                  onDeleteWalletTransaction(txToDelete)
                  deletingTransaction = null
                },
                modifier = Modifier.testTag("confirm_delete_wallet_tx_button"),
              ) {
                Text("Delete", color = TraomError, fontWeight = FontWeight.Bold)
              }
            },
            dismissButton = {
              TextButton(onClick = { deletingTransaction = null }) {
                Text("Cancel", color = TraomTextSecondary)
              }
            },
          )
        }

        val receiptPreview = previewReceipt
        if (receiptPreview != null) {
          ReceiptPhotoPreviewDialog(
            title = receiptPreview.first,
            receiptBase64 = receiptPreview.second,
            onDismiss = { previewReceipt = null },
          )
        }

        if (showGatewayPayDialog && !isTripCompleted) {
          PayViaSharedWalletDialog(
            currency = trip.currency,
            tripName = trip.name,
            crewMembers = crewMembers,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            initialQr = scannedQrPayload,
            sessionKey = gatewaySessionKey,
            isSaving = isSavingGatewayPayment,
            saveError = gatewaySaveError,
            onClearSaveError = { gatewaySaveError = null },
            onOpenQrScanner = {
              if (!isSavingGatewayPayment) {
                gatewaySaveError = null
                showGatewayPayDialog = false
                showQrScannerDialog = true
              }
            },
            onDismiss = {
              if (!isSavingGatewayPayment) {
                gatewaySaveError = null
                showGatewayPayDialog = false
                clearScannedQr()
              }
            },
            onPaymentFailed = { amt, payTitle, reason ->
              isSavingGatewayPayment = false
              gatewaySaveError = null
              showGatewayPayDialog = false
              clearScannedQr()
              paymentOutcome =
                WalletPaymentOutcome.Failed(
                  amount = amt,
                  currency = trip.currency,
                  title = payTitle,
                  reason = reason,
                )
            },
            onCompletePayment = {
              title,
              category,
              amount,
              channel,
              payeeName,
              payeeUpiId,
              deductFromPool,
              upiTxnId,
              verificationSource,
              paidByUid,
              paidByName,
              splitUids,
              receiptBase64 ->
              if (isSavingGatewayPayment) return@PayViaSharedWalletDialog
              isSavingGatewayPayment = true
              gatewaySaveError = null
              val resolvedPaidName =
                if (paidByUid == currentUserId) currentUserName.ifBlank { "Traveler" }
                else paidByName
              onPayViaWallet(
                trip,
                currentUserName,
                title,
                category,
                amount,
                channel,
                payeeName,
                payeeUpiId,
                splitUids.ifEmpty { trip.memberUids },
                deductFromPool,
                upiTxnId,
                verificationSource,
                paidByUid,
                resolvedPaidName,
                receiptBase64,
                { ref ->
                  isSavingGatewayPayment = false
                  gatewaySaveError = null
                  showGatewayPayDialog = false
                  clearScannedQr()
                  paymentOutcome =
                    WalletPaymentOutcome.Success(
                      amount = amount,
                      currency = trip.currency,
                      title = title,
                      channel = channel,
                      referenceCode = if (upiTxnId.isNotBlank()) "$ref • UTR $upiTxnId" else ref,
                    )
                },
                { err ->
                  isSavingGatewayPayment = false
                  gatewaySaveError = err
                },
              )
            },
          )
        }

        if (showQrScannerDialog && !isTripCompleted) {
          UpiQrScannerDialog(
            onDismiss = { showQrScannerDialog = false },
            onQrDecoded = { parsed ->
              setScannedQr(parsed)
              gatewaySaveError = null
              gatewaySessionKey += 1L
              showQrScannerDialog = false
              showGatewayPayDialog = true
            },
          )
        }

        if (showCrewListDialog) {
          CrewMembersQuickDialog(
            tripName = trip.name,
            currency = trip.currency,
            crewMembers = crewMembers,
            settlements = settlements,
            travelersByUid = travelersByUid,
            currentUserId = currentUserId,
            onOpenProfile = { uid, name ->
              showCrewListDialog = false
              onOpenTravelerProfile(uid, name)
            },
            onDismiss = { showCrewListDialog = false },
          )
        }

        val target = settleTarget
        if (target != null) {
          val suggested =
            settleTargetAmount ?: minOf(kotlin.math.abs(myNetBalance), target.netBalance)
          SettleDuesDialog(
            currency = trip.currency,
            targetMember = target,
            suggestedAmount = suggested,
            isSaving = isSavingSettlement,
            saveError = settlementSaveError,
            onClearSaveError = { settlementSaveError = null },
            onDismiss = {
              if (!isSavingSettlement) {
                settlementSaveError = null
                settleTarget = null
                settleTargetAmount = null
              }
            },
            onPaymentFailed = { amt, settleTitle, reason ->
              isSavingSettlement = false
              settlementSaveError = null
              settleTarget = null
              settleTargetAmount = null
              paymentOutcome =
                WalletPaymentOutcome.Failed(
                  amount = amt,
                  currency = trip.currency,
                  title = settleTitle,
                  reason = reason,
                )
            },
            onConfirmSettlement = { amount, channel, upiId, upiTxnId, verificationSource ->
              if (isSavingSettlement) return@SettleDuesDialog
              val targetName = target.name
              isSavingSettlement = true
              settlementSaveError = null
              onRecordSettlement(
                trip,
                currentUserName,
                target.uid,
                targetName,
                amount,
                channel,
                upiId,
                upiTxnId,
                verificationSource,
                { ref ->
                  isSavingSettlement = false
                  settlementSaveError = null
                  settleTarget = null
                  settleTargetAmount = null
                  paymentOutcome =
                    WalletPaymentOutcome.Success(
                      amount = amount,
                      currency = trip.currency,
                      title = "Settlement to $targetName",
                      channel = channel,
                      referenceCode = if (upiTxnId.isNotBlank()) "$ref • UTR $upiTxnId" else ref,
                    )
                },
                { err ->
                  isSavingSettlement = false
                  settlementSaveError = err
                },
              )
            },
          )
        }

        val outcome = paymentOutcome
        if (outcome != null) {
          WalletPaymentOutcomeDialog(
            outcome = outcome,
            onDismiss = { paymentOutcome = null },
            onRetry = {
              paymentOutcome = null
              gatewaySaveError = null
              showGatewayPayDialog = true
            },
          )
        }
      }
      }
    }
  }
}

private val WalletAvatarPalette =
  listOf(
    TraomGold to TraomOnGold,
    Color(0xFFFFE082) to Color(0xFF14110B),
    Color(0xFFD49B1A) to Color(0xFF14110B),
    Color(0xFF9E6E14) to Color.White,
    Color(0xFF2B2314) to Color(0xFFF2C14E),
  )

private fun avatarColorsForKey(key: String, fallbackIndex: Int = 0): Pair<Color, Color> {
  val idx =
    if (key.isBlank()) fallbackIndex
    else (key.hashCode() and 0x7FFFFFFF) % WalletAvatarPalette.size
  return WalletAvatarPalette[idx % WalletAvatarPalette.size]
}

@Composable
private fun WalletInitialOrPhotoCircle(
  name: String,
  colorKey: String,
  photoBase64: String? = null,
  sizeDp: Int = 40,
  fallbackPaletteIndex: Int = 0,
  ringColor: Color? = null,
) {
  val (bgColor, fgColor) = remember(colorKey, fallbackPaletteIndex) {
    avatarColorsForKey(colorKey, fallbackPaletteIndex)
  }
  val bitmap = rememberBase64ImageBitmap(photoBase64, targetMaxDimPx = 128)
  val initial = remember(name) {
    name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "T"
  }
  Box(
    modifier =
      Modifier
        .size(sizeDp.dp)
        .then(
          if (ringColor != null) Modifier.border(2.dp, ringColor, CircleShape).padding(2.dp)
          else Modifier
        )
        .clip(CircleShape)
        .background(bgColor),
    contentAlignment = Alignment.Center,
  ) {
    if (bitmap != null) {
      Image(
        bitmap = bitmap,
        contentDescription = name,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(CircleShape),
      )
    } else {
      Text(
        text = initial,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = fgColor,
      )
    }
  }
}

@Composable
internal fun CrewAvatarOverlapStack(
  crewMembers: List<CrewMemberOption>,
  travelersByUid: Map<String, TravelerBadge>,
  onClick: () -> Unit = {},
) {
  val visible = crewMembers.take(3)
  val overflow = (crewMembers.size - visible.size).coerceAtLeast(0)
  if (visible.isEmpty()) return

  val avatarSize = 34
  val overlap = 10
  val totalCircles = visible.size + if (overflow > 0) 1 else 0
  val stackWidth = avatarSize + (totalCircles - 1) * (avatarSize - overlap)

  Box(
    modifier =
      Modifier
        .clip(RoundedCornerShape(50))
        .clickable(onClick = onClick)
        .padding(vertical = 6.dp, horizontal = 2.dp)
        .width(stackWidth.dp)
        .height(avatarSize.dp)
        .testTag("wallet_crew_avatar_stack"),
  ) {
    visible.forEachIndexed { idx, member ->
      val (bg, fg) = WalletAvatarPalette[idx % WalletAvatarPalette.size]
      val photo = travelersByUid[member.uid]?.photoBase64
      val bitmap = rememberBase64ImageBitmap(photo, targetMaxDimPx = 112)
      val initial = member.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "T"
      Box(
        modifier =
          Modifier
            .offset(x = (idx * (avatarSize - overlap)).dp)
            .size(avatarSize.dp)
            .border(2.dp, TraomBackground, CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
      ) {
        if (bitmap != null) {
          Image(
            bitmap = bitmap,
            contentDescription = member.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        } else {
          Text(
            text = initial,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = fg,
          )
        }
      }
    }
    if (overflow > 0) {
      Box(
        modifier =
          Modifier
            .offset(x = (visible.size * (avatarSize - overlap)).dp)
            .size(avatarSize.dp)
            .border(2.dp, TraomBackground, CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .background(TraomSurfaceElevated),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "+$overflow",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomGold,
        )
      }
    }
  }
}

private fun formatWalletTimestamp(timestamp: Timestamp?): String {
  val date = timestamp?.toDate() ?: return "Just now"
  val txCal = Calendar.getInstance().apply { time = date }
  val nowCal = Calendar.getInstance()
  val timeStr = SimpleDateFormat("hh:mm a", Locale.US).format(date)
  val sameYear = txCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
  val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - txCal.get(Calendar.DAY_OF_YEAR)
  return when {
    sameYear && dayDiff == 0 -> "Today, $timeStr"
    sameYear && dayDiff == 1 -> "Yesterday, $timeStr"
    else -> SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(date)
  }
}

private fun resolvePaidViaLabel(tx: WalletTransaction): String {
  val payee = tx.payeeName.trim()
  val detectedApp =
    listOf("Google Pay", "PhonePe", "Paytm", "BHIM UPI").firstOrNull { appName ->
      payee.contains(appName, ignoreCase = true)
    }
  return when {
    detectedApp != null -> "Paid via $detectedApp"
    tx.paymentChannel == "UPI_GATEWAY" -> "Paid via UPI"
    tx.paymentChannel == "SHARED_POOL" -> "Paid via Shared Pool"
    else -> "Logged Expense"
  }
}

@Composable
private fun CrewMembersQuickDialog(
  tripName: String,
  currency: String,
  crewMembers: List<CrewMemberOption>,
  settlements: List<MemberSettlement>,
  travelersByUid: Map<String, TravelerBadge>,
  currentUserId: String,
  onOpenProfile: (uid: String, fallbackName: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val settlementsByUid = remember(settlements) { settlements.associateBy { it.uid } }
  AlertDialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
    modifier = Modifier.traomDialogModifier().testTag("wallet_crew_members_dialog"),
    containerColor = TraomSurface,
    title = {
      Column {
        Text(
          text = "Trip Crew (${crewMembers.size})",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )
        Text(
          text = "$tripName • Tap any member to view profile",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        crewMembers.forEachIndexed { idx, member ->
          val settlement = settlementsByUid[member.uid]
          val net = settlement?.netBalance ?: 0.0
          val photo = travelersByUid[member.uid]?.photoBase64
          val realName =
            travelersByUid[member.uid]?.name?.takeIf { it.isNotBlank() }
              ?: settlement?.name?.takeIf { it.isNotBlank() }
              ?: member.name
          Surface(
            onClick = { onOpenProfile(member.uid, realName) },
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("wallet_crew_member_${member.uid}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              WalletInitialOrPhotoCircle(
                name = realName,
                colorKey = member.uid.ifBlank { realName },
                photoBase64 = photo,
                sizeDp = 40,
                fallbackPaletteIndex = idx,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (member.uid == currentUserId) "$realName (You)" else realName,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = TraomTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    when {
                      net > 0.5 -> "Gets back ${formatCurrency(net, currency)}"
                      net < -0.5 -> "Owes ${formatCurrency(-net, currency)}"
                      else -> "Settled up"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    when {
                      net > 0.5 -> TraomSuccess
                      net < -0.5 -> TraomError
                      else -> TraomTextSecondary
                    },
                )
              }
              Text(
                text = "View",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Close", color = TraomGold, fontWeight = FontWeight.Bold)
      }
    },
  )
}

@Composable
private fun WalletLedgerCard(
  tx: WalletTransaction,
  actorPhotoBase64: String? = null,
  splitWays: Int = 1,
  canDelete: Boolean = false,
  onActorClick: () -> Unit = {},
  onDeleteClick: () -> Unit = {},
) {
  val isCredit = tx.txType == "TOP_UP"
  val isSettlement = tx.txType == "SETTLEMENT"
  val perHead = if (splitWays > 0) tx.amount / splitWays else tx.amount
  val actorLabel =
    when (tx.txType) {
      "TOP_UP" -> "Top-up by ${tx.actorName.ifBlank { "Crew" }}"
      "SETTLEMENT" -> "Settled by ${tx.actorName.ifBlank { "Crew" }}"
      else -> "Paid by ${tx.actorName.ifBlank { "Crew" }}"
    }
  val timestampLabel = remember(tx.createdAt) { formatWalletTimestamp(tx.createdAt) }
  val paidViaLabel = remember(tx.payeeName, tx.paymentChannel) { resolvePaidViaLabel(tx) }
  val refSuffix =
    remember(tx.upiTxnId, tx.referenceCode) {
      when {
        tx.upiTxnId.isNotBlank() -> "#${tx.upiTxnId.trim().takeLast(6)}"
        tx.referenceCode.isNotBlank() -> "#${tx.referenceCode.trim().takeLast(4)}"
        else -> ""
      }
    }
  val isVerifiedTint =
    tx.paymentChannel == "UPI_GATEWAY" ||
      tx.verificationSource == "UPI_APP_VERIFIED" ||
      tx.verificationSource == "UTR_RECORDED"

  Surface(
    color = TraomSurface,
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.65f)),
    modifier = Modifier.fillMaxWidth().testTag("wallet_tx_${tx.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Top row: Avatar + Paid by Name + Timestamp | Bold Gold Amount + ₹X / head
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(12.dp))
              .clickable(enabled = tx.actorUid.isNotBlank(), onClick = onActorClick)
              .padding(vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          WalletInitialOrPhotoCircle(
            name = tx.actorName.ifBlank { "Member" },
            colorKey = tx.actorUid.ifBlank { tx.actorName },
            photoBase64 = actorPhotoBase64,
            sizeDp = 42,
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = actorLabel,
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
              ),
              color = TraomTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = timestampLabel,
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
              maxLines = 1,
            )
          }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "${if (isCredit) "+" else ""}${formatCurrency(tx.amount, tx.currency)}",
            style = MaterialTheme.typography.titleLarge.copy(
              fontWeight = FontWeight.ExtraBold,
              fontSize = 20.sp,
            ),
            color = if (isCredit) TraomSuccess else TraomGold,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              when {
                isSettlement -> "to ${tx.payeeName.ifBlank { "Crew" }}"
                isCredit -> "Pool Credit"
                else -> "${formatCurrency(perHead, tx.currency)} / head"
              },
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
            maxLines = 1,
          )
        }
      }

      HorizontalDivider(color = TraomBorder.copy(alpha = 0.4f), thickness = 1.dp)

      // Bill Title + optional subtle Delete button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = tx.title.ifBlank { tx.payeeName.ifBlank { "Trip Payment" } },
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 17.sp,
            ),
            color = TraomTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (tx.payeeUpiId.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "UPI: ${tx.payeeUpiId}",
              style = MaterialTheme.typography.labelSmall,
              color = TraomTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        if (canDelete) {
          IconButton(
            onClick = onDeleteClick,
            modifier = Modifier.size(48.dp).testTag("delete_wallet_tx_${tx.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = "Delete payment entry",
              tint = TraomTextSecondary,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }

      // Bottom verification pill strip matching Screenshot 1
      Surface(
        color = TraomBackground.copy(alpha = 0.62f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = "Verified payment",
              tint = if (isVerifiedTint) TraomSuccess else TraomGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (refSuffix.isNotBlank()) "$paidViaLabel  $refSuffix"
                else paidViaLabel,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = if (isVerifiedTint) TraomSuccess else TraomGold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text =
              when {
                isSettlement -> "Direct Settle"
                isCredit -> "Shared Pool"
                else -> "Split $splitWays ${if (splitWays == 1) "way" else "ways"}"
              },
            style = MaterialTheme.typography.labelMedium,
            color = TraomTextSecondary,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrewPaymentHistoryGraphCard(
  stats: List<CrewPaymentStat>,
  expenses: List<TripExpense>,
  currency: String,
  isTripCompleted: Boolean,
) {
  val palette =
    listOf(
      TraomGold,
      Color(0xFFFFE082),
      Color(0xFFD49B1A),
      Color(0xFF9E6E14),
      Color(0xFF6E4B0D),
    )
  val total = stats.sumOf { it.totalPaid }.coerceAtLeast(1.0)
  val categoryTotals =
    remember(expenses) {
      expenses.groupBy { it.category.ifBlank { "Other" } }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
        .entries
        .sortedByDescending { it.value }
    }

  TraomCard(modifier = Modifier.fillMaxWidth().testTag("crew_payment_graph_card")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.BarChart, contentDescription = null, tint = TraomGold, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Column {
          Text(
            text = "Crew Payment History Graph",
            style = MaterialTheme.typography.titleMedium,
            color = TraomTextPrimary,
          )
          Text(
            text =
              if (isTripCompleted) "Final verified payments by crew members"
              else "Live total paid by each crew member",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
        }
      }
      Surface(color = TraomGoldSoft, shape = RoundedCornerShape(8.dp)) {
        Text(
          text = formatCurrency(total, currency),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomGold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    stats.forEachIndexed { idx, stat ->
      val barColor = palette[idx % palette.size]
      val pct = (stat.fractionOfTotal * 100f).toInt().coerceIn(0, 100)
      Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(barColor))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "${stat.name} (${stat.txCount} ${if (stat.txCount == 1) "tx" else "txs"})",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
              color = TraomTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = "${formatCurrency(stat.totalPaid, currency)} • $pct%",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = barColor,
          )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
          val radius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
          drawRoundRect(
            color = Color(0xFF23252C),
            size = size,
            cornerRadius = radius,
          )
          val fillWidth = (size.width * stat.fractionOfTotal).coerceIn(if (stat.totalPaid > 0.0) 6.dp.toPx() else 0f, size.width)
          drawRoundRect(
            color = barColor,
            size = Size(fillWidth, size.height),
            cornerRadius = radius,
          )
        }
      }
    }

    if (categoryTotals.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        categoryTotals.forEach { (cat, catTotal) ->
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, TraomBorder),
          ) {
            Text(
              text = "$cat: ${formatCurrency(catTotal, currency)}",
              style = MaterialTheme.typography.labelSmall,
              color = TraomTextSecondary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ExpenseHistoryCard(
  expense: TripExpense,
  currentUserId: String,
  isPaidByMe: Boolean,
  isSettledByMe: Boolean,
  isReadOnly: Boolean,
  canEditOrDelete: Boolean,
  canQuickSettleWithPayer: Boolean,
  onQuickSettle: () -> Unit,
  onViewReceipt: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val splitCount = expense.splitAmongUids.size.coerceAtLeast(1)
  val inSplit = expense.splitAmongUids.isEmpty() || currentUserId in expense.splitAmongUids
  val myShare = if (inSplit) expense.amount / splitCount.toDouble() else 0.0
  val hasReceipt = expense.receiptBase64.isNotBlank()

  TraomCard(modifier = Modifier.fillMaxWidth().testTag("expense_card_${expense.id}")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Surface(color = TraomGoldSoft, shape = RoundedCornerShape(8.dp)) {
          Text(
            text = expense.category.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TraomGold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = expense.title,
          style = MaterialTheme.typography.titleMedium,
          color = TraomTextPrimary,
        )
        Text(
          text = "Paid by ${expense.paidByName} • Split $splitCount ${if (splitCount == 1) "way" else "ways"}",
          style = MaterialTheme.typography.bodyMedium,
          color = TraomTextSecondary,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = formatCurrency(expense.amount, expense.currency),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomGold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        when {
          isPaidByMe -> {
            Surface(
              color = TraomGoldSoft,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
            ) {
              Text(
                text = "Paid by You",
                style = MaterialTheme.typography.labelMedium,
                color = TraomGold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
          !inSplit -> {
            Surface(
              color = TraomSurfaceElevated,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomBorder),
            ) {
              Text(
                text = "Not in split",
                style = MaterialTheme.typography.labelMedium,
                color = TraomTextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
          isSettledByMe -> {
            Surface(
              color = TraomSuccess.copy(alpha = 0.16f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomSuccess),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  Icons.Filled.CheckCircle,
                  contentDescription = "Settled",
                  tint = TraomSuccess,
                  modifier = Modifier.size(14.dp).padding(end = 4.dp),
                )
                Text(
                  text = "Settled",
                  style = MaterialTheme.typography.labelMedium,
                  color = TraomSuccess,
                )
              }
            }
          }
          canQuickSettleWithPayer && !isReadOnly -> {
            Surface(
              onClick = onQuickSettle,
              color = TraomGoldSoft,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomGold),
              modifier = Modifier.testTag("settle_expense_${expense.id}"),
            ) {
              Text(
                text = "Share ${formatCurrency(myShare, expense.currency)} • Settle",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TraomGold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
          else -> {
            Surface(
              color = TraomSurfaceElevated,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomBorder),
            ) {
              Text(
                text = "Your share: ${formatCurrency(myShare, expense.currency)}",
                style = MaterialTheme.typography.labelMedium,
                color = TraomTextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }
      }
    }

    if (hasReceipt || canEditOrDelete) {
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (hasReceipt) {
          Surface(
            onClick = onViewReceipt,
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
            modifier = Modifier.testTag("view_receipt_${expense.id}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                contentDescription = "View attached bill photo",
                tint = TraomGold,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "View Bill",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TraomGold,
              )
            }
          }
        } else {
          Spacer(modifier = Modifier.width(1.dp))
        }

        if (canEditOrDelete) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onEdit,
              modifier = Modifier.size(48.dp).testTag("edit_expense_${expense.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = "Edit expense",
                tint = TraomGold,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(
              onClick = onDelete,
              modifier = Modifier.size(48.dp).testTag("delete_expense_${expense.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Delete expense",
                tint = TraomError,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddExpenseDialog(
  currency: String,
  crewMembers: List<CrewMemberOption>,
  currentUserId: String,
  currentUserName: String = "",
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    category: String,
    amount: Double,
    paidByUid: String,
    paidByName: String,
    splitAmongUids: List<String>,
    receiptBase64: String,
  ) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var amountText by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("Food") }
  val paidByUid = currentUserId.ifBlank { crewMembers.firstOrNull()?.uid.orEmpty() }
  val paidByName =
    currentUserName.ifBlank {
      crewMembers.firstOrNull { it.uid == paidByUid }?.name.orEmpty().ifBlank { "Traveler" }
    }
  var selectedSplitUids by remember(crewMembers) {
    mutableStateOf(crewMembers.map { it.uid }.toSet())
  }
  var receiptBase64 by remember { mutableStateOf("") }

  val categories = listOf("Food", "Stay", "Travel", "Activity", "Other")
  val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
  val isValid = title.trim().isNotEmpty() && parsedAmount > 0.0 && (selectedSplitUids.isNotEmpty() || crewMembers.isEmpty())

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
    modifier = Modifier.traomDialogModifier(),
    containerColor = TraomSurface,
    title = { Text("Add Group Expense", color = TraomTextPrimary) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TraomTextField(
          value = title,
          onValueChange = { title = it },
          label = "Expense Title",
          placeholder = "e.g., Dinner at Cafe",
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
          testTag = "expense_title_input",
        )
        TraomTextField(
          value = amountText,
          onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
          label = "Amount ($currency)",
          placeholder = "1500",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          testTag = "expense_amount_input",
        )
        Text("Category", style = MaterialTheme.typography.labelMedium, color = TraomTextSecondary)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          categories.forEach { item ->
            val selected = category == item
            FilterChip(
              selected = selected,
              onClick = { category = item },
              label = { Text(item) },
              modifier = Modifier.testTag("expense_category_$item"),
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
        CrewPaidByAndSplitSelector(
          crewMembers = crewMembers,
          paidByUid = paidByUid,
          paidByName = paidByName,
          isLockedToYou = true,
          selectedSplitUids = selectedSplitUids,
          onSplitUidsChanged = { selectedSplitUids = it },
          amount = parsedAmount,
          currency = currency,
        )
        ReceiptPhotoPickerRow(
          receiptBase64 = receiptBase64,
          onReceiptChanged = { receiptBase64 = it },
        )
      }
    },
    confirmButton = {
      TextButton(
        enabled = isValid,
        onClick = {
          onSave(
            title.trim(),
            category,
            parsedAmount,
            paidByUid,
            paidByName,
            selectedSplitUids.toList(),
            receiptBase64,
          )
        },
        modifier = Modifier.testTag("expense_save_button"),
      ) {
        Text("Save", color = if (isValid) TraomGold else TraomTextSecondary, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = TraomTextSecondary)
      }
    },
  )
}

@Composable
private fun SharedWalletComingSoonView(
  tripName: String?,
  onBack: () -> Unit,
  onOpenExpenses: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
  ) { innerPadding ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(innerPadding),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
        // Header Row
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack)
                .testTag("wallet_coming_soon_back_button"),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              color = TraomSurfaceElevated,
              shape = CircleShape,
              border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
              modifier = Modifier.size(42.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Back",
                  tint = TraomTextPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "Shared Wallet",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 21.sp,
                ),
                color = TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Surface(
                color = TraomGoldSoft,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
              ) {
                Text(
                  text = "COMING SOON",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                  ),
                  color = TraomGold,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Crew UPI Pool",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Column(
          modifier =
            Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 20.dp, vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          // Luxury Dark-Gold Coming Soon Hero Card
          Surface(
            color = TraomSurface,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("wallet_coming_soon_card"),
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .background(
                    brush =
                      Brush.radialGradient(
                        colors = listOf(TraomGold.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(480f, 120f),
                        radius = 520f,
                      )
                  )
                  .padding(horizontal = 22.dp, vertical = 28.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Surface(
                  color = TraomGoldSoft,
                  shape = CircleShape,
                  border = BorderStroke(1.5.dp, TraomGold.copy(alpha = 0.7f)),
                  modifier = Modifier.size(76.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.AccountBalanceWallet,
                      contentDescription = "Shared Wallet Coming Soon",
                      tint = TraomGold,
                      modifier = Modifier.size(36.dp),
                    )
                  }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Surface(
                  color = TraomBackground.copy(alpha = 0.65f),
                  shape = RoundedCornerShape(50),
                  border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Schedule,
                      contentDescription = null,
                      tint = TraomGold,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "LAUNCHING SOON",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                      ),
                      color = TraomGold,
                    )
                  }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                  text = "This Feature is Coming Soon",
                  style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                  color = TraomTextPrimary,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text =
                    "A smarter way to pay together on every trip is almost here — stay tuned for something built exclusively for your travel crew.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = TraomTextSecondary,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }

          // Sneak Peek Hint Card to keep travelers excited
          Surface(
            color = TraomSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  tint = TraomGold,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Sneak Peek • What's Brewing",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = TraomTextPrimary,
                )
              }
              WalletComingSoonFeatureRow(
                icon = Icons.Filled.QrCodeScanner,
                title = "Instant Scan & Split",
                subtitle = "Scan any trip QR and split the bill across your crew automatically.",
              )
              HorizontalDivider(color = TraomBorder.copy(alpha = 0.45f))
              WalletComingSoonFeatureRow(
                icon = Icons.Filled.Groups,
                title = "Live Crew Money Pool",
                subtitle = "One shared travel pool with complete transparency for everyone.",
              )
              HorizontalDivider(color = TraomBorder.copy(alpha = 0.45f))
              WalletComingSoonFeatureRow(
                icon = Icons.Filled.Security,
                title = "Zero-Awkward Settlements",
                subtitle = "Clear group dues in a single tap with verified payment receipts.",
              )
            }
          }

          Surface(
            color = TraomGoldSoft.copy(alpha = 0.7f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.5f)),
            modifier = Modifier.testTag("wallet_coming_soon_hint_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = TraomGold,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(7.dp))
              Text(
                text = "Arriving soon in an upcoming TRAOM update",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TraomGold,
              )
            }
          }
          Spacer(modifier = Modifier.height(12.dp))
        }
      }
    }
  }
}

@Composable
private fun WalletComingSoonFeatureRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
  ) {
    Surface(
      color = TraomGoldSoft,
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.4f)),
      modifier = Modifier.size(40.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = TraomGold,
          modifier = Modifier.size(20.dp),
        )
      }
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = TraomTextPrimary,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
      )
    }
  }
}
