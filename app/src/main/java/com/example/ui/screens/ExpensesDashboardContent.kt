package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MemberSettlement
import com.example.data.model.TravelerBadge
import com.example.data.model.Trip
import com.example.data.model.TripExpense
import com.example.ui.components.formatCurrency
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomGoldTintBg
import com.example.ui.theme.TraomGoldTintBgDeep
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceCardAlt
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomSurfaceInset
import com.example.ui.theme.TraomSurfaceMutedFill
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val ExpenseColorOther = Color(0xFFF5C518)
private val ExpenseColorStay = Color(0xFFFFE082)
private val ExpenseColorFood = Color(0xFFD49B1A)
private val ExpenseColorTravel = Color(0xFF9E6E14)
private val ExpenseColorActivity = Color(0xFF6E4B0D)

private val CrewAccentPalette =
  listOf(
    Color(0xFFF5C518), // Pure Gold
    Color(0xFFFFE082), // Champagne Gold
    Color(0xFFD49B1A), // Burnished Amber
    Color(0xFF9E6E14), // Antique Bronze
    Color(0xFF6E4B0D), // Deep Gold
    Color(0xFFA8A08E), // Warm Charcoal Gold
  )

internal data class ExpenseCategoryTotal(
  val category: String,
  val amount: Double,
  val fraction: Float,
)

internal data class CrewContributionItem(
  val uid: String,
  val displayName: String,
  val shortName: String,
  val isCurrentUser: Boolean,
  val totalPaid: Double,
  val billCount: Int,
  val percentInt: Int,
  val fraction: Float,
)

internal fun computeCategoryBreakdown(expenses: List<TripExpense>): List<ExpenseCategoryTotal> {
  val total = expenses.sumOf { it.amount }.coerceAtLeast(0.0)
  val grouped = LinkedHashMap<String, Double>()
  val ordered = listOf("Other", "Stay", "Food", "Travel", "Activity")
  ordered.forEach { grouped[it] = 0.0 }
  expenses.forEach { exp ->
    val normalized =
      when (exp.category.trim().lowercase(Locale.ROOT)) {
        "stay", "hotel", "lodge", "accommodation" -> "Stay"
        "food", "dining", "meal", "meals", "snacks" -> "Food"
        "travel", "transport", "cab", "jeep", "flight", "train", "bus", "fuel" -> "Travel"
        "activity", "activities", "tickets", "entry", "adventure" -> "Activity"
        else -> "Other"
      }
    grouped[normalized] = (grouped[normalized] ?: 0.0) + exp.amount.coerceAtLeast(0.0)
  }
  return ordered.map { cat ->
    val amt = grouped[cat] ?: 0.0
    val frac = if (total > 0.0) (amt / total).toFloat().coerceIn(0f, 1f) else 0f
    ExpenseCategoryTotal(category = cat, amount = amt, fraction = frac)
  }
}

internal fun computeCrewContributions(
  crewMembers: List<CrewMemberOption>,
  expenses: List<TripExpense>,
  currentUserId: String,
  currentUserName: String,
): List<CrewContributionItem> {
  val totalSpend = expenses.sumOf { it.amount }.coerceAtLeast(0.0)
  val paidByUid = LinkedHashMap<String, Double>()
  val countByUid = LinkedHashMap<String, Int>()
  val nameByUid = LinkedHashMap<String, String>()

  crewMembers.forEach { member ->
    val resolvedName =
      if (member.uid == currentUserId) {
        currentUserName.ifBlank { member.name.ifBlank { "You" } }
      } else {
        member.name.ifBlank { "Member" }
      }
    nameByUid[member.uid] = resolvedName
    paidByUid.putIfAbsent(member.uid, 0.0)
    countByUid.putIfAbsent(member.uid, 0)
  }

  expenses.forEach { exp ->
    val uid = exp.paidByUid.ifBlank { "unknown_${exp.paidByName}" }
    paidByUid[uid] = (paidByUid[uid] ?: 0.0) + exp.amount.coerceAtLeast(0.0)
    countByUid[uid] = (countByUid[uid] ?: 0) + 1
    if (!nameByUid.containsKey(uid)) {
      nameByUid[uid] =
        if (uid == currentUserId) currentUserName.ifBlank { "You" }
        else exp.paidByName.ifBlank { "Member" }
    }
  }

  return nameByUid.keys
    .map { uid ->
      val fullName = nameByUid[uid].orEmpty().ifBlank { "Member" }
      val firstWord = fullName.trim().substringBefore(" ").ifBlank { fullName }
      val isMe = uid == currentUserId
      val paid = paidByUid[uid] ?: 0.0
      val bills = countByUid[uid] ?: 0
      val frac = if (totalSpend > 0.0) (paid / totalSpend).toFloat().coerceIn(0f, 1f) else 0f
      val pct = if (totalSpend > 0.0) (frac * 100f).roundToInt().coerceIn(0, 100) else 0
      val label =
        if (isMe) {
          if (firstWord.equals("You", ignoreCase = true)) "You" else "$firstWord • You"
        } else {
          firstWord
        }
      CrewContributionItem(
        uid = uid,
        displayName = fullName,
        shortName = label,
        isCurrentUser = isMe,
        totalPaid = paid,
        billCount = bills,
        percentInt = pct,
        fraction = frac,
      )
    }
    .sortedWith(
      compareByDescending<CrewContributionItem> { it.totalPaid }
        .thenByDescending { it.billCount }
        .thenBy { if (it.isCurrentUser) 0 else 1 }
        .thenBy { it.shortName.lowercase(Locale.ROOT) }
    )
}

internal fun filterExpensesWithPayer(
  expenses: List<TripExpense>,
  query: String,
  category: String,
  payerUid: String?,
): List<TripExpense> {
  val q = query.trim().lowercase(Locale.ROOT)
  val cat = category.trim()
  return expenses.filter { exp ->
    val catMatches =
      cat.isEmpty() ||
        cat.equals("All", ignoreCase = true) ||
        exp.category.equals(cat, ignoreCase = true)
    val payerMatches = payerUid.isNullOrBlank() || exp.paidByUid == payerUid
    val queryMatches =
      q.isEmpty() ||
        exp.title.lowercase(Locale.ROOT).contains(q) ||
        exp.category.lowercase(Locale.ROOT).contains(q) ||
        exp.paidByName.lowercase(Locale.ROOT).contains(q)
    catMatches && payerMatches && queryMatches
  }
}

private fun categoryAccentColor(category: String): Color =
  when (category.trim().lowercase(Locale.ROOT)) {
    "stay" -> ExpenseColorStay
    "food" -> ExpenseColorFood
    "travel" -> ExpenseColorTravel
    "activity" -> ExpenseColorActivity
    else -> ExpenseColorOther
  }

private fun categoryAmountColor(category: String): Color =
  when (category.trim().lowercase(Locale.ROOT)) {
    "stay" -> ExpenseColorStay
    "food" -> ExpenseColorFood
    "activity" -> ExpenseColorActivity
    else -> TraomGold
  }

private fun categoryVectorIcon(category: String): ImageVector =
  when (category.trim().lowercase(Locale.ROOT)) {
    "stay" -> Icons.Filled.Hotel
    "food" -> Icons.Filled.Restaurant
    "travel" -> Icons.Filled.DirectionsCar
    "activity" -> Icons.Filled.Explore
    else -> Icons.AutoMirrored.Filled.ReceiptLong
  }

private fun formatExpenseDayAndTime(tripStartDate: String, createdAtMs: Long?): String {
  if (createdAtMs == null || createdAtMs <= 0L) return "Just now"
  val date = Date(createdAtMs)
  val timeFmt = SimpleDateFormat("hh:mm a", Locale.US)
  val timeStr = timeFmt.format(date)

  val parsedStartMs = parseFlexibleTripDate(tripStartDate)
  if (parsedStartMs != null) {
    val diffDays = ((createdAtMs - parsedStartMs) / (24L * 60L * 60L * 1000L)).toInt() + 1
    if (diffDays in 1..90) {
      return "Day $diffDays • $timeStr"
    }
  }
  val dateFmt = SimpleDateFormat("dd MMM", Locale.US)
  return "${dateFmt.format(date)} • $timeStr"
}

private fun parseFlexibleTripDate(raw: String): Long? {
  val trimmed = raw.trim()
  if (trimmed.isEmpty()) return null
  val patterns = listOf("yyyy-MM-dd", "dd MMM yyyy", "dd/MM/yyyy", "MMM dd, yyyy", "dd-MM-yyyy")
  for (pattern in patterns) {
    try {
      val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
      val d = sdf.parse(trimmed)
      if (d != null) return d.time
    } catch (_: Exception) {
    }
  }
  return null
}

internal fun sharePaymentReminder(
  context: Context,
  tripName: String,
  fromName: String,
  toName: String,
  amountFormatted: String,
) {
  val message =
    "Hi $fromName, friendly settlement reminder for our $tripName trip on Traom: $amountFormatted to $toName."
  val intent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "$tripName Expense Reminder")
      putExtra(Intent.EXTRA_TEXT, message)
    }
  try {
    context.startActivity(Intent.createChooser(intent, "Send Payment Reminder"))
  } catch (_: Exception) {
    Toast.makeText(context, "Unable to open share options.", Toast.LENGTH_SHORT).show()
  }
}

@Composable
internal fun ExpensesDashboardBody(
  trip: Trip,
  expenses: List<TripExpense>,
  settlements: List<MemberSettlement>,
  simplifiedTransfers: List<SuggestedTransfer>,
  crewMembers: List<CrewMemberOption>,
  travelersByUid: Map<String, TravelerBadge>,
  currentUserId: String,
  currentUserName: String,
  isTripCompleted: Boolean,
  isTripAdmin: Boolean,
  isGeneratingSummaryPdf: Boolean,
  navBottomPadding: Dp,
  onBack: () -> Unit,
  onOpenCrewList: () -> Unit,
  onShareSummaryPdf: () -> Unit,
  onOpenSettle: (MemberSettlement, Double?) -> Unit,
  onOpenTravelerProfile: (uid: String, fallbackName: String) -> Unit,
  onViewReceipt: (title: String, receiptBase64: String) -> Unit,
  onEditExpense: (TripExpense) -> Unit,
  onDeleteExpense: (TripExpense) -> Unit,
) {
  val context = LocalContext.current
  val crewCount = trip.memberUids.size.coerceAtLeast(crewMembers.size).coerceAtLeast(1)
  val totalSpent = remember(expenses) { expenses.sumOf { it.amount } }
  val perPersonAvg = remember(totalSpent, crewCount) { if (crewCount > 0) totalSpent / crewCount else 0.0 }
  val myNetBalance =
    remember(settlements, currentUserId) {
      settlements.firstOrNull { it.uid == currentUserId }?.netBalance ?: 0.0
    }
  val categoryBreakdown = remember(expenses) { computeCategoryBreakdown(expenses) }
  val crewContributions =
    remember(crewMembers, expenses, currentUserId, currentUserName) {
      computeCrewContributions(
        crewMembers = crewMembers,
        expenses = expenses,
        currentUserId = currentUserId,
        currentUserName = currentUserName,
      )
    }

  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("All") }
  var selectedPayerUid by remember { mutableStateOf<String?>(null) }
  val categories = remember { listOf("All", "Food", "Stay", "Travel", "Activity", "Other") }

  val visibleExpenses =
    remember(expenses, searchQuery, selectedCategory, selectedPayerUid) {
      filterExpensesWithPayer(
        expenses = expenses,
        query = searchQuery,
        category = selectedCategory,
        payerUid = selectedPayerUid,
      )
    }
  val filteredTotalSpent = remember(visibleExpenses) { visibleExpenses.sumOf { it.amount } }
  val selectedPayerName =
    remember(selectedPayerUid, crewContributions) {
      crewContributions.firstOrNull { it.uid == selectedPayerUid }?.shortName
    }

  val balanceSubCaption =
    remember(myNetBalance, simplifiedTransfers, currentUserId, expenses.size) {
      when {
        myNetBalance > 0.5 -> {
          val topDebtor = simplifiedTransfers.firstOrNull { it.toUid == currentUserId }
          if (topDebtor != null) "${topDebtor.fromName}\nowes you" else "Crew owes you"
        }
        myNetBalance < -0.5 -> {
          val topCreditor = simplifiedTransfers.firstOrNull { it.fromUid == currentUserId }
          if (topCreditor != null) "You owe\n${topCreditor.toName}" else "You owe crew"
        }
        expenses.isEmpty() -> "No dues yet"
        else -> "All settled"
      }
    }

  Column(modifier = Modifier.fillMaxSize()) {
    // 1. Top Verified UPI-Only Ledger Strip
    WalletVerifiedTopStrip(
      tripName = trip.name,
      crewCount = crewCount,
    )

    // 2. Header Row: Back Circle + Expenses + UPI ONLY + Subtitle + Crew Avatar Stack
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 14.dp),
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
          border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.65f)),
          modifier = Modifier.size(42.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
              contentDescription = "Back",
              tint = TraomTextPrimary,
              modifier = Modifier.size(24.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(10.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "Expenses",
            style = MaterialTheme.typography.titleLarge.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 22.sp,
            ),
            color = TraomTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Surface(
            color = TraomGoldSoft,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
          ) {
            Text(
              text = "UPI ONLY",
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
          text = "${trip.name} • Split & Expense Ledger • $crewCount Crew",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 16.sp),
          color = TraomTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      CrewAvatarOverlapStack(
        crewMembers = crewMembers,
        travelersByUid = travelersByUid,
        onClick = onOpenCrewList,
      )
    }

    HorizontalDivider(color = TraomBorder.copy(alpha = 0.35f))

    // 3. Main Scrollable Expenses Ledger
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding =
        PaddingValues(
          start = 18.dp,
          end = 18.dp,
          top = 16.dp,
          bottom = 112.dp + navBottomPadding,
        ),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Semi-Circular Arc Card
      item(key = "expenses_hero_arc") {
        ExpensesHeroArcCard(
          totalSpent = totalSpent,
          perPersonAvg = perPersonAvg,
          myNetBalance = myNetBalance,
          balanceSubCaption = balanceSubCaption,
          billCount = expenses.size,
          crewCount = crewCount,
          currency = trip.currency,
          categoryBreakdown = categoryBreakdown,
        )
      }

      // Who Pays Whom • Minimum Transfers Card
      item(key = "expenses_who_pays_whom") {
        ExpensesWhoPaysWhomCard(
          tripName = trip.name,
          currency = trip.currency,
          currentUserId = currentUserId,
          isTripCompleted = isTripCompleted,
          isGeneratingSummaryPdf = isGeneratingSummaryPdf,
          transfers = simplifiedTransfers,
          settlements = settlements,
          onShareSummaryPdf = onShareSummaryPdf,
          onRemind = { transfer ->
            val fromLabel = if (transfer.fromUid == currentUserId) "Crew" else transfer.fromName
            val toLabel = if (transfer.toUid == currentUserId) currentUserName.ifBlank { "me" } else transfer.toName
            sharePaymentReminder(
              context = context,
              tripName = trip.name,
              fromName = fromLabel,
              toName = toLabel,
              amountFormatted = formatCurrency(transfer.amount, trip.currency),
            )
          },
          onSettle = onOpenSettle,
        )
      }

      // Crew Contributions • Tap to filter Card
      item(key = "expenses_crew_contributions") {
        ExpensesCrewContributionsCard(
          contributions = crewContributions,
          totalSpent = totalSpent,
          currency = trip.currency,
          selectedPayerUid = selectedPayerUid,
          onTogglePayer = { uid ->
            selectedPayerUid = if (selectedPayerUid == uid) null else uid
          },
        )
      }

      // Expense History Header + Search + Category Chips + Subtotal Bar
      item(key = "expenses_history_controls") {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = if (isTripCompleted) "Expense History (Completed)" else "Expense History",
            style = MaterialTheme.typography.titleLarge.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 20.sp,
            ),
            color = TraomTextPrimary,
            modifier = Modifier.padding(top = 4.dp),
          )

          // Rounded Dark Search Input with trailing gold search icon
          Surface(
            color = TraomSurfaceCardAlt,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("expenses_search_field"),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (searchQuery.isEmpty()) {
                  Text(
                    text = "Search expenses...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TraomTextSecondary.copy(alpha = 0.7f),
                  )
                }
                BasicTextField(
                  value = searchQuery,
                  onValueChange = { searchQuery = it },
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodyMedium.copy(color = TraomTextPrimary),
                  cursorBrush = SolidColor(TraomGold),
                  modifier = Modifier.fillMaxWidth(),
                )
              }
              if (searchQuery.isNotEmpty()) {
                Box(
                  modifier =
                    Modifier
                      .size(36.dp)
                      .clip(CircleShape)
                      .clickable { searchQuery = "" },
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Clear search",
                    tint = TraomTextSecondary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              } else {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = "Search expenses",
                  tint = TraomGold,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          // Horizontal Category Filter Pills
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            items(categories) { category ->
              val isSelected = selectedCategory == category
              Surface(
                onClick = { selectedCategory = category },
                color = if (isSelected) TraomGold else TraomSurfaceCardAlt,
                shape = RoundedCornerShape(50),
                border =
                  if (isSelected) null
                  else BorderStroke(1.dp, TraomBorder.copy(alpha = 0.65f)),
                modifier = Modifier.testTag("expense_category_chip_${category.lowercase(Locale.ROOT)}"),
              ) {
                Text(
                  text = category,
                  style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                  ),
                  color = if (isSelected) TraomOnGold else TraomTextPrimary.copy(alpha = 0.85f),
                  modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                )
              }
            }
          }

          // Active Payer Filter Dismissible Pill
          if (selectedPayerUid != null && !selectedPayerName.isNullOrBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                onClick = { selectedPayerUid = null },
                color = TraomGoldSoft,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("expenses_clear_payer_filter"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Filtered by: $selectedPayerName",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomGold,
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Clear crew filter",
                    tint = TraomGold,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          }

          // Subtotal Summary Bar
          val subtotalPrefix =
            when {
              selectedCategory != "All" -> "$selectedCategory Subtotal"
              selectedPayerName != null -> "$selectedPayerName Subtotal"
              else -> "All Expenses Subtotal"
            }
          val billWord = if (visibleExpenses.size == 1) "bill" else "bills"
          Surface(
            color = TraomSurfaceCardAlt,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("expenses_subtotal_bar"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Box(
                  modifier = Modifier.size(8.dp).clip(CircleShape).background(TraomGold),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "$subtotalPrefix • ${visibleExpenses.size} $billWord",
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                  ),
                  color = TraomTextPrimary.copy(alpha = 0.92f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = formatCurrency(filteredTotalSpent, trip.currency),
                style = MaterialTheme.typography.titleSmall.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.sp,
                ),
                color = TraomGold,
              )
            }
          }
        }
      }

      // Expense Ledger List or Clean Blank State
      if (visibleExpenses.isEmpty()) {
        item(key = "expenses_empty_state") {
          val hasActiveFilter =
            searchQuery.isNotBlank() || selectedCategory != "All" || selectedPayerUid != null
          Surface(
            color = TraomSurfaceCardAlt,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().testTag("expenses_empty_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Box(
                modifier =
                  Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(TraomGoldSoft)
                    .border(1.dp, TraomGold.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                  contentDescription = null,
                  tint = TraomGold,
                  modifier = Modifier.size(22.dp),
                )
              }
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = if (hasActiveFilter) "No matching expenses" else "No expenses added yet",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TraomTextPrimary,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  when {
                    hasActiveFilter -> "Try clearing your search or category filter."
                    isTripCompleted -> "This trip is completed with no logged expenses."
                    else -> "Tap + below to add your first trip expense."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      } else {
        items(visibleExpenses, key = { it.id }) { expense ->
          val canEditOrDelete = !isTripCompleted && (expense.createdBy == currentUserId || isTripAdmin)
          ExpenseLedgerRowCard(
            expense = expense,
            tripStartDate = trip.startDate,
            canEditOrDelete = canEditOrDelete,
            onPayerClick = {
              if (expense.paidByUid.isNotBlank()) {
                onOpenTravelerProfile(expense.paidByUid, expense.paidByName)
              }
            },
            onViewReceipt = {
              if (expense.receiptBase64.isNotBlank()) {
                onViewReceipt(expense.title, expense.receiptBase64)
              }
            },
            onEdit = { onEditExpense(expense) },
            onDelete = { onDeleteExpense(expense) },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpensesHeroArcCard(
  totalSpent: Double,
  perPersonAvg: Double,
  myNetBalance: Double,
  balanceSubCaption: String,
  billCount: Int,
  crewCount: Int,
  currency: String,
  categoryBreakdown: List<ExpenseCategoryTotal>,
) {
  Surface(
    color = TraomSurfaceCardAlt,
    shape = RoundedCornerShape(24.dp),
    border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.65f)),
    modifier = Modifier.fillMaxWidth().testTag("wallet_hero_summary_card"),
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(
            Brush.radialGradient(
              colors = listOf(Color(0x1CFACC15), Color.Transparent),
              center = Offset(180f, 40f),
              radius = 520f,
            )
          )
          .padding(horizontal = 16.dp, vertical = 18.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Left Column: 180-degree Multi-Segment Arc Gauge + Total Trip Spend
          Column(
            modifier = Modifier.weight(1.18f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier = Modifier.fillMaxWidth().height(112.dp),
              contentAlignment = Alignment.BottomCenter,
            ) {
              Canvas(
                modifier = Modifier.fillMaxWidth().height(106.dp).padding(horizontal = 6.dp),
              ) {
                val strokeWidthPx = 13.dp.toPx()
                val diameter = minOf(size.width - strokeWidthPx, (size.height - strokeWidthPx / 2f) * 2f)
                  .coerceAtLeast(40f)
                val left = (size.width - diameter) / 2f
                val top = size.height - diameter / 2f - 4.dp.toPx()
                val arcSize = Size(diameter, diameter)
                val arcTopLeft = Offset(left, top)
                val stroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)

                val nonZeroSegments = categoryBreakdown.filter { it.amount > 0.0 }
                if (totalSpent <= 0.0 || nonZeroSegments.isEmpty()) {
                  drawArc(
                    color = TraomSurfaceMutedFill,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = stroke,
                  )
                } else {
                  val gapDegrees = if (nonZeroSegments.size > 1) 2.2f else 0f
                  val availableDegrees = (180f - gapDegrees * (nonZeroSegments.size - 1)).coerceAtLeast(10f)
                  var currentStart = 180f
                  nonZeroSegments.forEachIndexed { idx, seg ->
                    val sweep = (availableDegrees * seg.fraction).coerceAtLeast(4f)
                    val clampedSweep =
                      if (idx == nonZeroSegments.lastIndex) {
                        (360f - currentStart).coerceAtLeast(2f)
                      } else {
                        sweep.coerceAtMost((360f - currentStart).coerceAtLeast(2f))
                      }
                    drawArc(
                      color = categoryAccentColor(seg.category),
                      startAngle = currentStart,
                      sweepAngle = clampedSweep,
                      useCenter = false,
                      topLeft = arcTopLeft,
                      size = arcSize,
                      style = stroke,
                    )
                    currentStart += clampedSweep + gapDegrees
                  }
                }
              }

              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 2.dp),
              ) {
                Text(
                  text = "Total Trip Spend",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                  color = TraomTextSecondary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = formatCurrency(totalSpent, currency),
                  style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                  ),
                  color = TraomGold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Spacer(modifier = Modifier.height(6.dp))
            val billLabel = if (billCount == 1) "1 bill" else "$billCount bills"
            Text(
              text = "$billLabel • Split among $crewCount crew",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
              color = TraomTextSecondary,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          // Right Column: Your Balance Card + Per Person Gold Pill
          Column(
            modifier = Modifier.weight(0.84f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Your Balance inset box
            val balanceText =
              when {
                myNetBalance > 0.5 -> "+${formatCurrency(myNetBalance, currency)}"
                myNetBalance < -0.5 -> "-${formatCurrency(-myNetBalance, currency)}"
                else -> formatCurrency(0.0, currency)
              }
            val balanceColor =
              when {
                myNetBalance > 0.5 -> ExpenseColorStay
                myNetBalance < -0.5 -> TraomError
                else -> TraomTextPrimary
              }
            Surface(
              color = TraomSurfaceInset,
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth().testTag("expenses_your_balance_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = "Your Balance",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                  color = TraomTextSecondary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = balanceText,
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                  ),
                  color = balanceColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = balanceSubCaption,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                  ),
                  color = TraomTextSecondary,
                  textAlign = TextAlign.Center,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            // Per Person gold-tinted oval pill
            Surface(
              color = TraomGoldTintBgDeep,
              shape = RoundedCornerShape(28.dp),
              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth().testTag("expenses_per_person_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = "Per Person",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                  ),
                  color = TraomGold.copy(alpha = 0.9f),
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                  text = "Share: ${formatCurrency(perPersonAvg, currency)}",
                  style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                  ),
                  color = TraomGold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = TraomBorder.copy(alpha = 0.35f))
        Spacer(modifier = Modifier.height(12.dp))

        // Color-Coded Category Breakdown Legend (Other, Stay, Food, Travel + Activity if > 0)
        val legendItems =
          remember(categoryBreakdown) {
            categoryBreakdown.filter { it.category != "Activity" || it.amount > 0.0 }
          }
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          legendItems.forEach { item ->
            Text(
              text = "${item.category}: ${formatCurrency(item.amount, currency)}",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
              ),
              color = categoryAccentColor(item.category),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ExpensesWhoPaysWhomCard(
  tripName: String,
  currency: String,
  currentUserId: String,
  isTripCompleted: Boolean,
  isGeneratingSummaryPdf: Boolean,
  transfers: List<SuggestedTransfer>,
  settlements: List<MemberSettlement>,
  onShareSummaryPdf: () -> Unit,
  onRemind: (SuggestedTransfer) -> Unit,
  onSettle: (MemberSettlement, Double?) -> Unit,
) {
  Surface(
    color = TraomSurfaceCardAlt,
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.65f)),
    modifier = Modifier.fillMaxWidth().testTag("expenses_who_pays_whom_card"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            buildAnnotatedString {
              withStyle(SpanStyle(color = TraomTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)) {
                append("Who Pays Whom")
              }
              withStyle(SpanStyle(color = TraomTextSecondary, fontWeight = FontWeight.Medium, fontSize = 13.sp)) {
                append(" • Minimum Transfers")
              }
            },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
          modifier =
            Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable(enabled = !isGeneratingSummaryPdf, onClick = onShareSummaryPdf)
              .testTag("expenses_export_pdf_button"),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            color = TraomGoldTintBgDeep,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
            modifier = Modifier.size(38.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              if (isGeneratingSummaryPdf) {
                CircularProgressIndicator(
                  color = TraomGold,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(16.dp),
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.Description,
                  contentDescription = "Share $tripName PDF Summary",
                  tint = TraomGold,
                  modifier = Modifier.size(19.dp),
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      if (transfers.isEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = ExpenseColorStay,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "All settled • No pending transfers yet.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = TraomTextSecondary,
          )
        }
      } else {
        transfers.forEachIndexed { idx, transfer ->
          val isMyPayment = transfer.fromUid == currentUserId
          val isToMe = transfer.toUid == currentUserId
          val creditorMember = settlements.firstOrNull { it.uid == transfer.toUid }
          val fromDisplay = if (isMyPayment) "You" else transfer.fromName
          val toDisplay = if (isToMe) "You" else transfer.toName

          if (idx > 0) {
            HorizontalDivider(
              color = TraomBorder.copy(alpha = 0.25f),
              modifier = Modifier.padding(vertical = 2.dp),
            )
          }

          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = !isTripCompleted && isMyPayment && creditorMember != null) {
                  if (creditorMember != null) onSettle(creditorMember, transfer.amount)
                }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = fromDisplay,
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = FontWeight.Medium,
                  fontSize = 13.5.sp,
                ),
                color = TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              Text(
                text = "  →  ",
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.5.sp,
                ),
                color = TraomGold,
              )
              Text(
                text = toDisplay,
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 13.5.sp,
                ),
                color = if (isToMe) ExpenseColorStay else TraomGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
              text = formatCurrency(transfer.amount, currency),
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
              ),
              color = TraomGold,
            )

            Spacer(modifier = Modifier.width(10.dp))

            Surface(
              onClick = { onRemind(transfer) },
              color = TraomSurfaceElevated,
              shape = RoundedCornerShape(50),
              border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.85f)),
              modifier = Modifier.testTag("remind_transfer_${transfer.fromUid}_${transfer.toUid}"),
            ) {
              Text(
                text = "Remind",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 12.sp,
                ),
                color = TraomTextPrimary,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ExpensesCrewContributionsCard(
  contributions: List<CrewContributionItem>,
  totalSpent: Double,
  currency: String,
  selectedPayerUid: String?,
  onTogglePayer: (String) -> Unit,
) {
  Surface(
    color = TraomSurfaceCardAlt,
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.65f)),
    modifier = Modifier.fillMaxWidth().testTag("expenses_crew_contributions_card"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            buildAnnotatedString {
              withStyle(SpanStyle(color = TraomTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)) {
                append("Crew Contributions")
              }
              withStyle(SpanStyle(color = TraomTextSecondary, fontWeight = FontWeight.Medium, fontSize = 12.5.sp)) {
                append(" • Tap to filter")
              }
            },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          color = TraomGoldTintBgDeep,
          shape = RoundedCornerShape(50),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.5f)),
        ) {
          Text(
            text = formatCurrency(totalSpent, currency),
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
            ),
            color = TraomGold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      if (contributions.isEmpty()) {
        Text(
          text = "No crew members found for this trip yet.",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
      } else {
        val rows = contributions.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          rows.forEachIndexed { rowIdx, pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              pair.forEachIndexed { colIdx, item ->
                val slotIndex = rowIdx * 2 + colIdx
                val accent = CrewAccentPalette[slotIndex % CrewAccentPalette.size]
                val isSelected = selectedPayerUid == item.uid
                CrewContributionTile(
                  item = item,
                  currency = currency,
                  accent = accent,
                  isSelected = isSelected,
                  onClick = { onTogglePayer(item.uid) },
                  modifier = Modifier.weight(1f),
                )
              }
              if (pair.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CrewContributionTile(
  item: CrewContributionItem,
  currency: String,
  accent: Color,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color = if (isSelected) TraomGoldTintBgDeep else TraomSurfaceInset,
    shape = RoundedCornerShape(14.dp),
    border =
      BorderStroke(
        width = if (isSelected) 1.3.dp else 1.dp,
        color = if (isSelected) TraomGold else TraomBorder.copy(alpha = 0.5f),
      ),
    modifier = modifier.testTag("crew_contrib_tile_${item.uid}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(if (item.totalPaid > 0.0) accent else Color(0xFF6B7280)),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
          text = item.shortName,
          style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
          ),
          color = TraomTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "(${item.billCount})",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
          color = TraomTextSecondary,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Text(
          text = formatCurrency(item.totalPaid, currency),
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 14.5.sp,
          ),
          color = if (item.totalPaid > 0.0) accent else TraomTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${item.percentInt}%",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
          color = TraomTextSecondary,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(50))
            .background(TraomSurfaceMutedFill),
      ) {
        if (item.fraction > 0f) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth(item.fraction.coerceIn(0.05f, 1f))
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(accent),
          )
        }
      }
    }
  }
}

@Composable
private fun ExpenseLedgerRowCard(
  expense: TripExpense,
  tripStartDate: String,
  canEditOrDelete: Boolean,
  onPayerClick: () -> Unit,
  onViewReceipt: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  var expanded by remember(expense.id) { mutableStateOf(false) }
  val accent = categoryAccentColor(expense.category)
  val amountColor = categoryAmountColor(expense.category)
  val hasReceipt = expense.receiptBase64.isNotBlank()
  val hasActions = canEditOrDelete || hasReceipt
  val timeLabel =
    remember(tripStartDate, expense.createdAt) {
      formatExpenseDayAndTime(tripStartDate, expense.createdAt?.toDate()?.time)
    }

  Surface(
    color = TraomSurfaceCardAlt,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.65f)),
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable(enabled = hasActions) { expanded = !expanded }
        .testTag("expense_ledger_card_${expense.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Circular Tinted Category Icon
        Box(
          modifier =
            Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(accent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = categoryVectorIcon(expense.category),
            contentDescription = expense.category,
            tint = accent,
            modifier = Modifier.size(20.dp),
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Middle: Title + Category -> + Paid by Name
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              buildAnnotatedString {
                withStyle(
                  SpanStyle(
                    color = TraomTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                  )
                ) {
                  append(expense.title)
                }
                withStyle(
                  SpanStyle(
                    color = TraomTextSecondary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                  )
                ) {
                  append("  •  ")
                }
                withStyle(
                  SpanStyle(
                    color = accent,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                  )
                ) {
                  append("${expense.category} →")
                }
              },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "Paid by ",
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
              color = TraomTextSecondary,
            )
            Text(
              text = expense.paidByName.ifBlank { "Member" },
              style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.5.sp,
                textDecoration = TextDecoration.Underline,
              ),
              color = TraomTextPrimary.copy(alpha = 0.9f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.clickable(onClick = onPayerClick),
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Right: Amount + Day/Time
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = formatCurrency(expense.amount, expense.currency),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.ExtraBold,
              fontSize = 15.5.sp,
            ),
            color = amountColor,
            maxLines = 1,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = timeLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = TraomTextSecondary,
            maxLines = 1,
          )
        }
      }

      // Expandable Action Strip on tap (Receipt / Edit / Delete) keeping rest state identical to screenshot
      AnimatedVisibility(visible = expanded && hasActions) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Spacer(modifier = Modifier.height(10.dp))
          HorizontalDivider(color = TraomBorder.copy(alpha = 0.35f))
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (hasReceipt) {
              Surface(
                onClick = onViewReceipt,
                color = TraomSurfaceElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.6f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = "View Receipt",
                    tint = TraomGold,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = "Receipt",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomGold,
                  )
                }
              }
            }
            if (canEditOrDelete) {
              Surface(
                onClick = onEdit,
                color = TraomSurfaceElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.6f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit Expense",
                    tint = TraomTextPrimary,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = "Edit",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomTextPrimary,
                  )
                }
              }
              Surface(
                onClick = onDelete,
                color = TraomError.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TraomError.copy(alpha = 0.45f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete Expense",
                    tint = TraomError,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = "Delete",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomError,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
