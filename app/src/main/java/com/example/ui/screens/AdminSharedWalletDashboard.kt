package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MemberSettlement
import com.example.data.model.Trip
import com.example.data.model.WalletTransaction
import com.example.ui.components.formatCurrency
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomGoldTintBg
import com.example.ui.theme.TraomGreenAccent
import com.example.ui.theme.TraomGreenTintBg
import com.example.ui.theme.TraomHeroGoldEnd
import com.example.ui.theme.TraomHeroGoldStart
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceCardAlt
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomSurfaceInset
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.theme.TraomWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val WalletEmerald: Color
  get() = TraomGreenAccent
private val WalletEmeraldBg: Color
  get() = TraomGreenTintBg
private val WalletAmberBg: Color
  get() = TraomGoldTintBg

@Composable
internal fun AdminSharedWalletDashboardBody(
  trip: Trip,
  walletTransactions: List<WalletTransaction>,
  settlements: List<MemberSettlement>,
  currentUserId: String,
  currentUserName: String,
  isTripCompleted: Boolean,
  isTripAdmin: Boolean,
  navBottomPadding: Dp,
  onBack: () -> Unit,
  onOpenScanQr: () -> Unit,
  onOpenPayViaUpi: () -> Unit,
  onOpenSettle: ((MemberSettlement) -> Unit)? = null,
  onRequestDeleteTransaction: (WalletTransaction) -> Unit,
) {
  var selectedTxId by rememberSaveable { mutableStateOf<String?>(null) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var showFilters by rememberSaveable { mutableStateOf(false) }
  var activeCategory by rememberSaveable { mutableStateOf("All") }

  val selectedTx =
    remember(selectedTxId, walletTransactions) {
      selectedTxId?.let { id -> walletTransactions.firstOrNull { it.id == id } }
    }

  if (selectedTx != null) {
    BackHandler { selectedTxId = null }
    AdminTransferDetailsScreen(
      trip = trip,
      tx = selectedTx,
      currentUserId = currentUserId,
      canDelete = !isTripCompleted && (isTripAdmin || selectedTx.actorUid == currentUserId),
      navBottomPadding = navBottomPadding,
      onBack = { selectedTxId = null },
      onDelete = {
        val target = selectedTx
        selectedTxId = null
        onRequestDeleteTransaction(target)
      },
    )
    return
  }

  val totalTripSpend =
    remember(walletTransactions) {
      walletTransactions.filter { it.txType != "SETTLEMENT" && it.txType != "TOP_UP" }.sumOf { it.amount }
    }
  val myPaidTotal =
    remember(walletTransactions, currentUserId) {
      walletTransactions
        .filter { it.actorUid == currentUserId && it.txType != "TOP_UP" }
        .sumOf { it.amount }
    }
  val myNetBalance =
    remember(settlements, currentUserId) {
      settlements.firstOrNull { it.uid == currentUserId }?.netBalance ?: 0.0
    }
  val topCreditor =
    remember(settlements, currentUserId) {
      settlements.filter { it.uid != currentUserId && it.netBalance > 0.5 }.maxByOrNull { it.netBalance }
    }

  val filteredTransactions =
    remember(walletTransactions, searchQuery, activeCategory) {
      val q = searchQuery.trim().lowercase(Locale.US)
      walletTransactions.filter { tx ->
        val matchesCategory =
          when (activeCategory) {
            "All" -> true
            "Verified" -> tx.upiTxnId.isNotBlank() || tx.verificationSource == "UPI_APP_VERIFIED"
            "Settlements" -> tx.txType == "SETTLEMENT"
            else -> tx.category.equals(activeCategory, ignoreCase = true)
          }
        val matchesSearch =
          q.isEmpty() ||
            tx.payeeName.lowercase(Locale.US).contains(q) ||
            tx.title.lowercase(Locale.US).contains(q) ||
            tx.actorName.lowercase(Locale.US).contains(q) ||
            tx.category.lowercase(Locale.US).contains(q) ||
            tx.paymentChannel.lowercase(Locale.US).contains(q) ||
            tx.upiTxnId.lowercase(Locale.US).contains(q)
        matchesCategory && matchesSearch
      }
    }

  val monthFormatter = remember { SimpleDateFormat("MMM yyyy", Locale.US) }
  val groupedByMonth =
    remember(filteredTransactions) {
      filteredTransactions.groupBy { tx ->
        val date = tx.createdAt?.toDate()
        if (date != null) monthFormatter.format(date).uppercase(Locale.US) else "RECENT"
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("admin_shared_wallet_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navBottomPadding + 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Minimal Obsidian Top Strip (TRAOM + ADMIN ONLY • LIVE UPI badge)
    item(key = "admin_wallet_eyebrow") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "TRAOM",
          style =
            MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 1.8.sp,
            ),
          color = TraomGold,
        )
        Surface(
          color = TraomGoldSoft.copy(alpha = 0.25f),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
        ) {
          Text(
            text = "ADMIN ONLY • LIVE UPI",
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
              ),
            color = TraomGold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    // 2. Title Row with Back + Trip Monogram
    item(key = "admin_wallet_header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        IconButton(
          onClick = onBack,
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(TraomSurfaceElevated)
              .border(1.dp, TraomBorder, CircleShape)
              .testTag("admin_wallet_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            tint = TraomTextPrimary,
          )
        }
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(CircleShape)
              .background(TraomGoldSoft.copy(alpha = 0.4f))
              .border(1.dp, TraomGold.copy(alpha = 0.55f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = trip.name.trim().firstOrNull()?.uppercase() ?: "T",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = TraomGold,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Shared Wallet",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = TraomTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val statusLabel = if (isTripCompleted) "Completed trip" else "Active trip"
          Text(
            text = "${trip.name} • $statusLabel • ${trip.memberUids.size.coerceAtLeast(1)} crew",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // 3. Luxury Summary Card (Total Trip Spend + Clear Your Balance)
    item(key = "admin_wallet_summary_card") {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = TraomSurface,
        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().testTag("admin_wallet_summary_card"),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.verticalGradient(
                  colors = listOf(TraomHeroGoldStart, TraomSurfaceInset)
                )
              )
              .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(
              modifier = Modifier.weight(1f).padding(end = 12.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = "Total Trip Spend",
                style = MaterialTheme.typography.labelMedium,
                color = TraomTextSecondary,
              )
              Text(
                text = formatCurrency(totalTripSpend, trip.currency),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = TraomGold,
                maxLines = 1,
              )
              val verifiedCount =
                walletTransactions.count {
                  it.txType != "TOP_UP" && (it.upiTxnId.isNotBlank() || it.verificationSource == "UPI_APP_VERIFIED")
                }
              val billCountLabel =
                if (verifiedCount > 0) "$verifiedCount verified • ${walletTransactions.size} total"
                else "${walletTransactions.size} ${if (walletTransactions.size == 1) "payment" else "payments"} • Whole group"
              Text(
                text = billCountLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            // Right Balance Box (shows You owe / You get back / Paid by you)
            val balanceTitle =
              when {
                myNetBalance > 0.5 -> "You Get Back"
                myNetBalance < -0.5 -> "You Owe"
                else -> "Paid By You"
              }
            val balanceDisplay =
              when {
                myNetBalance > 0.5 -> "+${formatCurrency(myNetBalance, trip.currency)}"
                myNetBalance < -0.5 -> formatCurrency(abs(myNetBalance), trip.currency)
                else -> formatCurrency(myPaidTotal, trip.currency)
              }
            val balanceColor =
              when {
                myNetBalance > 0.5 -> WalletEmerald
                myNetBalance < -0.5 -> TraomWarning
                else -> TraomGold
              }
            val balanceSub =
              when {
                myNetBalance > 0.5 -> "Crew owes you"
                myNetBalance < -0.5 -> "Tap Settle below"
                else -> "All settled"
              }

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = TraomSurfaceCardAlt,
              border = BorderStroke(1.dp, balanceColor.copy(alpha = 0.35f)),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = balanceTitle,
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomTextSecondary,
                )
                Text(
                  text = balanceDisplay,
                  style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                  color = balanceColor,
                  maxLines = 1,
                )
                Text(
                  text = balanceSub,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = TraomTextSecondary,
                )
              }
            }
          }

          if (myNetBalance < -0.5 && topCreditor != null && onOpenSettle != null && !isTripCompleted) {
            Surface(
              onClick = { onOpenSettle(topCreditor) },
              shape = RoundedCornerShape(12.dp),
              color = WalletAmberBg,
              border = BorderStroke(1.dp, TraomWarning.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_wallet_settle_cta"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Settle ${formatCurrency(minOf(abs(myNetBalance), topCreditor.netBalance), trip.currency)} with ${topCreditor.name}",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = TraomGold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = "Pay UPI →",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                  color = TraomWarning,
                )
              }
            }
          }
        }
      }
    }

    // 4. Primary Segmented Action Pill: Payments | Scan QR
    item(key = "admin_wallet_action_bar") {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = TraomSurfaceCardAlt,
        border = BorderStroke(1.dp, TraomBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(5.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Button(
            onClick = { if (!isTripCompleted) onOpenPayViaUpi() },
            enabled = !isTripCompleted,
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = TraomGold,
                contentColor = TraomOnGold,
              ),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_wallet_payments_button"),
          ) {
            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Payments", fontWeight = FontWeight.ExtraBold, maxLines = 1)
          }
          Surface(
            onClick = { if (!isTripCompleted) onOpenScanQr() },
            enabled = !isTripCompleted,
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_wallet_scan_qr_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.QrCodeScanner,
                contentDescription = "Scan UPI QR",
                tint = if (isTripCompleted) TraomTextSecondary else TraomGold,
                modifier = Modifier.size(19.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Scan QR",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isTripCompleted) TraomTextSecondary else TraomGold,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // 5. Payment History Title + Search + Filters
    item(key = "admin_wallet_history_header") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Payment History",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
          color = TraomTextPrimary,
        )
        Text(
          text = "Payments started through TRAOM for this trip",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
              Text("Search payments", style = MaterialTheme.typography.bodySmall, color = TraomTextSecondary)
            },
            leadingIcon = {
              Icon(Icons.Rounded.Search, contentDescription = "Search", tint = TraomTextSecondary, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = TraomTextSecondary, modifier = Modifier.size(16.dp))
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TraomGold,
                unfocusedBorderColor = TraomBorder,
                focusedContainerColor = TraomSurfaceCardAlt,
                unfocusedContainerColor = TraomSurfaceCardAlt,
                focusedTextColor = TraomTextPrimary,
                unfocusedTextColor = TraomTextPrimary,
                cursorColor = TraomGold,
              ),
            modifier = Modifier.weight(1f).testTag("admin_wallet_search_input"),
          )
          Surface(
            onClick = { showFilters = !showFilters },
            shape = RoundedCornerShape(14.dp),
            color = if (showFilters || activeCategory != "All") TraomGoldSoft.copy(alpha = 0.25f) else TraomSurfaceCardAlt,
            border = BorderStroke(1.dp, if (showFilters || activeCategory != "All") TraomGold else TraomBorder),
            modifier = Modifier.heightIn(min = 52.dp).testTag("admin_wallet_filters_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = if (showFilters) Icons.Rounded.Tune else Icons.Rounded.FilterList,
                contentDescription = "Filters",
                tint = if (showFilters || activeCategory != "All") TraomGold else TraomTextPrimary,
                modifier = Modifier.size(17.dp),
              )
              Text(
                text = "Filters",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (showFilters || activeCategory != "All") TraomGold else TraomTextPrimary,
              )
            }
          }
        }

        AnimatedVisibility(visible = showFilters) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf("All", "Verified", "Food", "Stay", "Travel", "Activity", "Settlements", "Other").forEach { chip ->
              val sel = chip == activeCategory
              Surface(
                onClick = { activeCategory = chip },
                shape = RoundedCornerShape(999.dp),
                color = if (sel) TraomGold else TraomSurface,
                border = BorderStroke(1.dp, if (sel) TraomGold else TraomBorder),
                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_wallet_filter_${chip.lowercase()}"),
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                  Text(
                    text = chip,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (sel) TraomOnGold else TraomTextPrimary,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 6. Empty State or Month-Grouped Real Payment Rows
    if (filteredTransactions.isEmpty()) {
      item(key = "admin_wallet_empty") {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = TraomSurface,
          border = BorderStroke(1.dp, TraomBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ReceiptLong,
              contentDescription = null,
              tint = TraomGold,
              modifier = Modifier.size(34.dp),
            )
            Text(
              text =
                if (walletTransactions.isEmpty()) "No Payments Yet"
                else "No Matching Payments",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
            )
            Text(
              text =
                if (walletTransactions.isEmpty()) {
                  "Scan a merchant UPI QR or tap Payments to launch PhonePe, Google Pay, or Paytm and split the bill live."
                } else {
                  "Try clearing your search or switching category filter."
                },
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
            if (walletTransactions.isEmpty() && !isTripCompleted) {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                  onClick = onOpenScanQr,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, TraomGold),
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = TraomGold, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Scan QR", color = TraomGold, fontWeight = FontWeight.Bold)
                }
                Button(
                  onClick = onOpenPayViaUpi,
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  Text("Pay & Split", fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    } else {
      groupedByMonth.forEach { (monthLabel, monthTxs) ->
        item(key = "month_header_$monthLabel") {
          val monthTotal = monthTxs.filter { it.txType != "TOP_UP" }.sumOf { it.amount }
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = monthLabel,
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.1.sp,
                ),
              color = TraomTextSecondary,
            )
            Text(
              text = formatCurrency(monthTotal, trip.currency),
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomTextSecondary,
            )
          }
        }

        items(monthTxs, key = { it.id }) { tx ->
          AdminPaymentHistoryRowCard(
            tx = tx,
            currency = trip.currency,
            currentUserId = currentUserId,
            onClick = { selectedTxId = tx.id },
          )
        }
      }
    }
  }
}

@Composable
private fun AdminPaymentHistoryRowCard(
  tx: WalletTransaction,
  currency: String,
  currentUserId: String,
  onClick: () -> Unit,
) {
  val isIncoming = tx.txType == "TOP_UP"
  val isVerified = tx.upiTxnId.isNotBlank() || tx.verificationSource == "UPI_APP_VERIFIED"
  val recipient = tx.payeeName.ifBlank { tx.title.ifBlank { "UPI Payment" } }
  val actorLabel =
    if (tx.actorUid == currentUserId) "${tx.actorName.ifBlank { "You" }} (You)"
    else tx.actorName.ifBlank { "Crew" }
  val dateLabel = formatAdminWalletDate(tx.createdAt?.toDate())
  val channelLabel = formatReadablePaymentChannel(tx.paymentChannel)

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = TraomSurface,
    border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.72f)),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag("admin_wallet_tx_${tx.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(42.dp)
            .clip(CircleShape)
            .background(if (isIncoming) WalletEmeraldBg else TraomGoldTintBg)
            .border(
              1.dp,
              if (isIncoming) WalletEmerald.copy(alpha = 0.4f) else TraomGold.copy(alpha = 0.35f),
              CircleShape,
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isIncoming) Icons.Rounded.SouthWest else Icons.Rounded.ArrowOutward,
          contentDescription = if (isIncoming) "Received" else "Paid",
          tint = if (isIncoming) WalletEmerald else TraomGold,
          modifier = Modifier.size(19.dp),
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = if (isIncoming) "Added to pool" else "Paid to",
          style = MaterialTheme.typography.labelSmall,
          color = TraomTextSecondary,
        )
        Text(
          text = recipient,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
          color = TraomTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${tx.category.ifBlank { "Payment" }} • $actorLabel • $dateLabel",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
          color = TraomTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = formatCurrency(tx.amount, currency),
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
          color = TraomTextPrimary,
          maxLines = 1,
        )
        Text(
          text = channelLabel,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
          color = if (isVerified) WalletEmerald else TraomGold.copy(alpha = 0.9f),
          maxLines = 1,
        )
        if (isVerified) {
          Text(
            text = "Verified",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = WalletEmerald.copy(alpha = 0.85f),
          )
        }
      }
    }
  }
}

@Composable
private fun AdminTransferDetailsScreen(
  trip: Trip,
  tx: WalletTransaction,
  currentUserId: String,
  canDelete: Boolean,
  navBottomPadding: Dp,
  onBack: () -> Unit,
  onDelete: () -> Unit,
) {
  val context = LocalContext.current
  val isVerified = tx.upiTxnId.isNotBlank() || tx.verificationSource == "UPI_APP_VERIFIED"
  val recipient = tx.payeeName.ifBlank { tx.title.ifBlank { "UPI Payment" } }
  val actorLabel =
    if (tx.actorUid == currentUserId) "${tx.actorName.ifBlank { "You" }} (You)"
    else tx.actorName.ifBlank { "Crew" }
  val dateLabel = formatAdminWalletDate(tx.createdAt?.toDate())
  val channelLabel = formatReadablePaymentChannel(tx.paymentChannel)
  val refId = tx.referenceCode.ifBlank { tx.id.take(12).uppercase(Locale.US) }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .padding(horizontal = 16.dp)
        .padding(top = 8.dp, bottom = navBottomPadding + 20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Top Eye-brow
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "TRAOM",
        style =
          MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.8.sp,
          ),
        color = TraomGold,
      )
      Surface(
        color = TraomGoldSoft.copy(alpha = 0.25f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
      ) {
        Text(
          text = "ADMIN ONLY • LIVE UPI",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
          color = TraomGold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
    }

    // Back + Transfer Details Title
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      IconButton(
        onClick = onBack,
        modifier =
          Modifier.size(48.dp)
            .clip(CircleShape)
            .background(TraomSurfaceElevated)
            .border(1.dp, TraomBorder, CircleShape)
            .testTag("admin_transfer_back_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TraomTextPrimary)
      }
      Column {
        Text(
          text = "Transfer Details",
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
          color = TraomTextPrimary,
        )
        Text(
          text = "${trip.name} • TRAOM",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
      }
    }

    // Status Banner Card (Green Successful / Gold Recorded)
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = if (isVerified) WalletEmeraldBg else WalletAmberBg,
      border =
        BorderStroke(
          1.dp,
          if (isVerified) WalletEmerald.copy(alpha = 0.45f) else TraomGold.copy(alpha = 0.45f),
        ),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = if (isVerified) WalletEmerald else TraomGold,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = if (isVerified) "Transaction Successful" else "Payment Recorded",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = if (isVerified) WalletEmerald else TraomGold,
          )
        }
        Text(
          text = dateLabel,
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextPrimary.copy(alpha = 0.8f),
        )
      }
    }

    // Receipt Card
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = TraomSurface,
      border = BorderStroke(1.dp, TraomBorder),
      modifier = Modifier.fillMaxWidth().testTag("admin_transfer_receipt_card"),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
              text = "Paid to",
              style = MaterialTheme.typography.labelMedium,
              color = TraomTextSecondary,
            )
            Text(
              text = recipient,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
              color = TraomTextPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = formatCurrency(tx.amount, trip.currency),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = TraomTextPrimary,
          )
        }

        HorizontalDivider(color = TraomBorder.copy(alpha = 0.65f))

        ReceiptDetailRow("Paid by", actorLabel)
        ReceiptDetailRow("Category", tx.category.ifBlank { "Payment" })
        ReceiptDetailRow("Paid via", channelLabel)
        if (tx.payeeUpiId.isNotBlank()) {
          ReceiptDetailRow("UPI ID", tx.payeeUpiId)
        }
        ReceiptDetailRow("Transaction ID", refId)
        ReceiptDetailRow(
          "UTR / bank details",
          tx.upiTxnId.ifBlank { "Not returned by UPI app" },
        )
        ReceiptDetailRow(
          "Status",
          if (isVerified) "UPI Verified" else "Self-Logged",
          valueColor = if (isVerified) WalletEmerald else TraomGold,
        )
      }
    }

    Spacer(modifier = Modifier.weight(1f))

    // Primary Action + Quick Actions Row
    Button(
      onClick = onBack,
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
      modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("admin_transfer_back_history_button"),
    ) {
      Text("Back to Payment History", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = {
          val summary =
            buildString {
              appendLine("TRAOM Payment Receipt")
              appendLine("Trip: ${trip.name}")
              appendLine("Paid to: $recipient")
              appendLine("Amount: ${formatCurrency(tx.amount, trip.currency)}")
              appendLine("Paid by: $actorLabel")
              appendLine("Via: $channelLabel")
              appendLine("Ref ID: $refId")
              if (tx.upiTxnId.isNotBlank()) appendLine("UTR: ${tx.upiTxnId}")
              appendLine("Date: $dateLabel")
            }
          val intent =
            Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_SUBJECT, "TRAOM Receipt: $recipient")
              putExtra(Intent.EXTRA_TEXT, summary)
            }
          runCatching {
            context.startActivity(Intent.createChooser(intent, "Share Receipt"))
          }
        },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_transfer_share_button"),
      ) {
        Icon(Icons.Rounded.Share, contentDescription = null, tint = TraomGold, modifier = Modifier.size(17.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Share Receipt", color = TraomGold, fontWeight = FontWeight.Bold)
      }

      if (canDelete) {
        OutlinedButton(
          onClick = onDelete,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f)),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_transfer_delete_button"),
        ) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(17.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Delete", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun ReceiptDetailRow(
  label: String,
  value: String,
  valueColor: Color = TraomTextPrimary,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = TraomTextSecondary,
      modifier = Modifier.padding(end = 12.dp),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

private fun formatAdminWalletDate(date: Date?): String {
  if (date == null) return "Just now"
  val formatter = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.US)
  return formatter.format(date).replace("AM", "am").replace("PM", "pm")
}

private fun formatReadablePaymentChannel(channel: String): String =
  when (channel.uppercase(Locale.US)) {
    "GPAY", "GOOGLE_PAY", "GOOGLEPAY" -> "Google Pay • UPI"
    "PHONEPE" -> "PhonePe • UPI"
    "PAYTM" -> "Paytm • UPI"
    "BHIM" -> "BHIM • UPI"
    "UPI", "UPI_QR", "DIRECT_UPI" -> "UPI App"
    "SHARED_POOL", "POOL" -> "Wallet • Pool"
    "CASH" -> "Cash"
    else -> channel.replace("_", " ").ifBlank { "UPI" }
  }
