package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val uid: String = "",
  val name: String = "",
  val traomId: String = "",
  val email: String = "",
  val phone: String = "",
  val age: String = "",
  val gender: String = "",
  val featuredDestination: String = "",
  val featuredPhotoUrl: String = "",
  val avatarInitials: String = "TR",
  val status: String = "Ready for the next adventure",
  val photoBase64: String = "",
  val coverPhotoBase64: String = "",
  val upiId: String = "",
  val emergencyContact: String = "",
  val travelStyles: List<String> = emptyList(),
  val fcmToken: String = "",
  val communityBanUntilMillis: Long = 0L,
  val blockedUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class TravelerBadge(
  @DocumentId val id: String = "",
  val uid: String = "",
  val name: String = "",
  val traomId: String = "",
  val avatarInitials: String = "TR",
  val status: String = "Ready for trips",
  val photoBase64: String = "",
  val coverPhotoBase64: String = "",
  val featuredDestination: String = "",
  val discoverable: Boolean = true,
  @get:com.google.firebase.firestore.PropertyName("isOnline")
  @set:com.google.firebase.firestore.PropertyName("isOnline")
  var isOnline: Boolean = false,
  @ServerTimestamp val lastActiveAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

private val TRAOM_ID_REGEX = Regex("^TBB-[0-9]{2,7}$")
private val TRAOM_ID_LOOSE_QUERY_REGEX = Regex("^TBB[-\\s]?([0-9]{1,7})$")

fun formatTraomId(sequenceNumber: Long): String {
  val safe = sequenceNumber.coerceIn(1L, 9_999_999L)
  return String.format(Locale.US, "TBB-%02d", safe)
}

fun isValidTraomId(value: String?): Boolean =
  !value.isNullOrBlank() && TRAOM_ID_REGEX.matches(value.trim())

fun normalizeTraomIdQuery(raw: String): String? {
  val cleaned = raw.trim().uppercase(Locale.US)
  val match = TRAOM_ID_LOOSE_QUERY_REGEX.matchEntire(cleaned) ?: return null
  val num = match.groupValues[1].toLongOrNull() ?: return null
  if (num <= 0L) return null
  return formatTraomId(num)
}

fun TravelerBadge.isExactTraomIdMatch(rawQuery: String): Boolean {
  val id = traomId.trim().uppercase(Locale.US)
  if (id.isEmpty()) return false
  val q = rawQuery.trim().uppercase(Locale.US)
  if (q.isEmpty()) return false
  if (id == q) return true
  val normalized = normalizeTraomIdQuery(q)
  return normalized != null && id == normalized
}

fun TravelerBadge.matchesTravelerQuery(rawQuery: String): Boolean {
  val q = rawQuery.trim()
  if (q.isEmpty()) return true
  if (name.contains(q, ignoreCase = true) || status.contains(q, ignoreCase = true)) return true
  val id = traomId.trim()
  if (id.isEmpty()) return false
  if (id.contains(q, ignoreCase = true)) return true
  val compactId = id.replace("-", "")
  val compactQuery = q.replace("-", "").replace(" ", "")
  if (compactQuery.isNotEmpty() && compactId.contains(compactQuery, ignoreCase = true)) return true
  val normalized = normalizeTraomIdQuery(q)
  return normalized != null && id.equals(normalized, ignoreCase = true)
}

internal const val ACTIVE_PRESENCE_WINDOW_MS = 900 * 1000L

fun TravelerBadge?.isCurrentlyActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
  if (this == null || !isOnline) return false
  val lastMs = lastActiveAt?.toDate()?.time ?: return true
  return (nowMillis - lastMs) <= ACTIVE_PRESENCE_WINDOW_MS
}

fun canViewTravelerPresence(
  viewerUid: String,
  targetUid: String,
  followerUids: Set<String>,
  followingUids: Set<String>,
  isAdminViewer: Boolean = false,
): Boolean {
  val cleanTarget = targetUid.trim()
  if (cleanTarget.isEmpty()) return false
  if (isAdminViewer) return true
  if (viewerUid.isNotBlank() && cleanTarget == viewerUid.trim()) return true
  return cleanTarget in followerUids && cleanTarget in followingUids
}

fun TravelerBadge?.presenceLabel(nowMillis: Long = System.currentTimeMillis()): String {
  if (this == null) return "Offline"
  if (isCurrentlyActive(nowMillis)) return "Active now"
  val lastMs = lastActiveAt?.toDate()?.time ?: return "Offline"
  val elapsedMin = ((nowMillis - lastMs).coerceAtLeast(0L)) / 60_000L
  return when {
    elapsedMin < 1L -> "Last seen just now"
    elapsedMin < 60L -> "Last seen ${elapsedMin}m ago"
    elapsedMin < 1440L -> "Last seen ${elapsedMin / 60L}h ago"
    else -> "Last seen ${elapsedMin / 1440L}d ago"
  }
}

@IgnoreExtraProperties
data class Trip(
  @DocumentId val id: String = "",
  val name: String = "",
  val destination: String = "",
  val startDate: String = "",
  val endDate: String = "",
  val tripType: String = "mountains",
  val currency: String = "INR",
  val coverKey: String = "mountains",
  val photoBase64: String = "",
  val createdBy: String = "",
  val inviteCode: String = "",
  val memberUids: List<String> = emptyList(),
  val adminUids: List<String> = emptyList(),
  val shareLiveLocation: Boolean = true,
  val adminOnlyChat: Boolean = false,
  val status: String = "active",
  val estimatedBudget: Double = 0.0,
  val pinnedItinerarySteps: List<String> = emptyList(),
  val sharedAlbumUrl: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

fun Trip.effectiveAdminUids(): List<String> =
  (listOf(createdBy) + adminUids).filter { it.isNotBlank() }.distinct()

fun Trip.isAdmin(uid: String): Boolean =
  uid.isNotBlank() && (uid == createdBy || uid in adminUids)

/**
 * Result of removing [departingUid] from a [Trip] (either when leaving a group or deleting an account).
 * If other members remain and the departing user is the group owner (`createdBy`), ownership and Admin
 * privileges automatically transfer to an existing co-admin first, or otherwise to the next active member.
 */
data class TripDeparturePlan(
  val shouldDeleteTrip: Boolean,
  val nextOwnerUid: String?,
  val updatedMemberUids: List<String>,
  val updatedAdminUids: List<String>,
)

fun Trip.computeDeparturePlan(departingUid: String): TripDeparturePlan {
  val remainingMembers = memberUids.filter { it.isNotBlank() && it != departingUid }.distinct()
  if (remainingMembers.isEmpty()) {
    return TripDeparturePlan(
      shouldDeleteTrip = true,
      nextOwnerUid = null,
      updatedMemberUids = emptyList(),
      updatedAdminUids = emptyList(),
    )
  }
  val remainingAdmins =
    effectiveAdminUids().filter { it != departingUid && it in remainingMembers }.distinct()
  val isCreatorDeparting = createdBy == departingUid
  val nextOwner =
    if (isCreatorDeparting) {
      remainingAdmins.firstOrNull() ?: remainingMembers.first()
    } else {
      createdBy
    }
  val finalAdmins =
    (listOf(nextOwner) + remainingAdmins)
      .filter { it.isNotBlank() && it in remainingMembers }
      .distinct()
  return TripDeparturePlan(
    shouldDeleteTrip = false,
    nextOwnerUid = nextOwner,
    updatedMemberUids = remainingMembers,
    updatedAdminUids = finalAdmins,
  )
}

enum class TripSchedulePhase {
  ACTIVE,
  UPCOMING,
  COMPLETED,
}

private const val MILLIS_PER_DAY = 86_400_000L

private fun startOfLocalCalendarDay(
  epochMillis: Long,
  timeZone: TimeZone = TimeZone.getDefault(),
): Long {
  val cal = Calendar.getInstance(timeZone)
  cal.timeInMillis = epochMillis
  cal.set(Calendar.HOUR_OF_DAY, 0)
  cal.set(Calendar.MINUTE, 0)
  cal.set(Calendar.SECOND, 0)
  cal.set(Calendar.MILLISECOND, 0)
  return cal.timeInMillis
}

/**
 * Parses trip calendar date strings such as `"Nov 24"`, `"24 Nov"`, `"Nov 24, 2026"`, or `"2026-11-24"`
 * into start-of-day epoch milliseconds in [timeZone]. Handles yearless dates cleanly across year rollovers.
 */
fun parseTripCalendarDayEpoch(
  rawDate: String,
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): Long? {
  val cleaned = rawDate.trim()
  if (cleaned.isEmpty() || cleaned.equals("TBD", ignoreCase = true)) return null

  val fullYearPatterns =
    listOf("yyyy-MM-dd", "dd MMM yyyy", "MMM dd, yyyy", "MMM dd yyyy", "dd/MM/yyyy", "dd-MM-yyyy")
  for (pattern in fullYearPatterns) {
    try {
      val sdf =
        SimpleDateFormat(pattern, Locale.US).apply {
          isLenient = false
          this.timeZone = timeZone
        }
      val parsed = sdf.parse(cleaned)
      if (parsed != null) {
        return startOfLocalCalendarDay(parsed.time, timeZone)
      }
    } catch (_: Exception) {
    }
  }

  val yearlessPatterns = listOf("MMM dd", "dd MMM", "MMMM dd", "dd MMMM")
  val todayStart = startOfLocalCalendarDay(nowMillis, timeZone)
  val todayCal = Calendar.getInstance(timeZone).apply { timeInMillis = todayStart }
  val currentYear = todayCal.get(Calendar.YEAR)

  for (pattern in yearlessPatterns) {
    try {
      val sdf =
        SimpleDateFormat(pattern, Locale.US).apply {
          isLenient = false
          this.timeZone = timeZone
        }
      val parsed = sdf.parse(cleaned) ?: continue
      val parsedCal = Calendar.getInstance(timeZone).apply { time = parsed }
      val month = parsedCal.get(Calendar.MONTH)
      val dayOfMonth = parsedCal.get(Calendar.DAY_OF_MONTH)

      val candidateCal =
        Calendar.getInstance(timeZone).apply {
          clear()
          set(currentYear, month, dayOfMonth, 0, 0, 0)
        }
      val diffDays = ((candidateCal.timeInMillis - todayStart).toDouble() / MILLIS_PER_DAY).roundToInt()
      val resolvedYear =
        when {
          diffDays < -90 -> currentYear + 1
          diffDays > 275 -> currentYear - 1
          else -> currentYear
        }
      candidateCal.clear()
      candidateCal.set(resolvedYear, month, dayOfMonth, 0, 0, 0)
      return candidateCal.timeInMillis
    } catch (_: Exception) {
    }
  }
  return null
}

/**
 * Classifies a trip into [TripSchedulePhase.COMPLETED], [TripSchedulePhase.UPCOMING] (startDate strictly
 * after today), or [TripSchedulePhase.ACTIVE] (ongoing today or date not set).
 */
fun Trip.schedulePhase(
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): TripSchedulePhase {
  if (!status.equals("active", ignoreCase = true)) return TripSchedulePhase.COMPLETED
  val startDay = parseTripCalendarDayEpoch(startDate, nowMillis, timeZone) ?: return TripSchedulePhase.ACTIVE
  val todayStart = startOfLocalCalendarDay(nowMillis, timeZone)
  return if (startDay > todayStart) TripSchedulePhase.UPCOMING else TripSchedulePhase.ACTIVE
}

fun Trip.daysUntilStart(
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): Int? {
  if (schedulePhase(nowMillis, timeZone) != TripSchedulePhase.UPCOMING) return null
  val startDay = parseTripCalendarDayEpoch(startDate, nowMillis, timeZone) ?: return null
  val todayStart = startOfLocalCalendarDay(nowMillis, timeZone)
  return ((startDay - todayStart).toDouble() / MILLIS_PER_DAY).roundToInt().coerceAtLeast(1)
}

fun localTodayAsUtcMidnightMillis(
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): Long {
  val localCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
  val utcCal =
    Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      clear()
      set(
        localCal.get(Calendar.YEAR),
        localCal.get(Calendar.MONTH),
        localCal.get(Calendar.DAY_OF_MONTH),
        0,
        0,
        0,
      )
    }
  return utcCal.timeInMillis
}

fun localDayEpochToUtcMidnightMillis(
  localDayEpoch: Long,
  timeZone: TimeZone = TimeZone.getDefault(),
): Long = localTodayAsUtcMidnightMillis(localDayEpoch, timeZone)

fun formatTripCalendarDateLabel(
  utcMidnightMillis: Long,
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): String {
  val utcTz = TimeZone.getTimeZone("UTC")
  val pickedCal = Calendar.getInstance(utcTz).apply { timeInMillis = utcMidnightMillis }
  val currentLocalYear = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }.get(Calendar.YEAR)
  val pattern = if (pickedCal.get(Calendar.YEAR) == currentLocalYear) "MMM dd" else "MMM dd, yyyy"
  return SimpleDateFormat(pattern, Locale.US).apply { this.timeZone = utcTz }.format(Date(utcMidnightMillis))
}

/**
 * Validates start and end dates for a newly created trip.
 * Returns a user-facing error message if either date is in the past or endDate precedes startDate,
 * or null when valid.
 */
fun validateNewTripDates(
  startDate: String,
  endDate: String,
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): String? {
  val todayStart = startOfLocalCalendarDay(nowMillis, timeZone)
  val startDay = parseTripCalendarDayEpoch(startDate, nowMillis, timeZone)
  val endDay = parseTripCalendarDayEpoch(endDate, nowMillis, timeZone)
  if (startDay != null && startDay < todayStart) {
    return "Start date cannot be in the past. Please choose today or a future date."
  }
  if (endDay != null && endDay < todayStart) {
    return "End date cannot be in the past. Please choose today or a future date."
  }
  if (startDay != null && endDay != null && endDay < startDay) {
    return "End date must be on or after the start date."
  }
  return null
}

/**
 * Validates edited dates for an existing trip. Allows keeping an already-started trip's original
 * start date while extending its end date, but blocks moving dates into the past or reversing order.
 */
fun validateEditedTripDates(
  originalStartDate: String,
  originalEndDate: String,
  newStartDate: String,
  newEndDate: String,
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): String? {
  val todayStart = startOfLocalCalendarDay(nowMillis, timeZone)
  val startDay = parseTripCalendarDayEpoch(newStartDate, nowMillis, timeZone)
  val endDay = parseTripCalendarDayEpoch(newEndDate, nowMillis, timeZone)
  val origStartDay = parseTripCalendarDayEpoch(originalStartDate, nowMillis, timeZone)
  val startChanged = !newStartDate.trim().equals(originalStartDate.trim(), ignoreCase = true)
  val endChanged = !newEndDate.trim().equals(originalEndDate.trim(), ignoreCase = true)

  if (startChanged && startDay != null && startDay < todayStart && (origStartDay == null || startDay < origStartDay)) {
    return "Start date cannot be set to a past date."
  }
  if (endChanged && endDay != null && endDay < todayStart) {
    return "End date must be today or a future date."
  }
  if (startDay != null && endDay != null && endDay < startDay) {
    return "End date must be on or after the start date."
  }
  return null
}

fun Trip.daysPastEndDate(
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): Int? {
  if (!status.equals("active", ignoreCase = true)) return null
  val endDay = parseTripCalendarDayEpoch(endDate, nowMillis, timeZone) ?: return null
  val todayStart = startOfLocalCalendarDay(nowMillis, timeZone)
  if (todayStart <= endDay) return null
  return ((todayStart - endDay).toDouble() / MILLIS_PER_DAY).roundToInt().coerceAtLeast(1)
}

fun Trip.isPastEndDate(
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): Boolean = daysPastEndDate(nowMillis, timeZone) != null

fun Trip.overdueBadgeLabel(
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): String {
  val days = daysPastEndDate(nowMillis, timeZone) ?: return "Trip Ended"
  return when (days) {
    1 -> "Ended Yesterday"
    else -> "Ended ${days}d ago"
  }
}

fun Trip.overdueDailyAlertKey(
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): String {
  val dayStamp =
    SimpleDateFormat("yyyy-MM-dd", Locale.US)
      .apply { this.timeZone = timeZone }
      .format(Date(nowMillis))
  return "${id}|${endDate.trim()}|$dayStamp"
}

fun Trip.upcomingBadgeLabel(
  nowMillis: Long = System.currentTimeMillis(),
  timeZone: TimeZone = TimeZone.getDefault(),
): String {
  val days = daysUntilStart(nowMillis, timeZone) ?: return "Upcoming"
  return when (days) {
    1 -> "Upcoming • Tomorrow"
    else -> "Upcoming • In $days days"
  }
}

@IgnoreExtraProperties
data class TripInvite(
  @DocumentId val id: String = "",
  val inviteCode: String = "",
  val tripId: String = "",
  val tripName: String = "",
  val destination: String = "",
  val createdBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class PendingTripInvite(
  @DocumentId val id: String = "",
  val tripId: String = "",
  val tripName: String = "",
  val destination: String = "",
  val startDate: String = "",
  val endDate: String = "",
  val tripType: String = "mountains",
  val senderUid: String = "",
  val senderName: String = "",
  val recipientUid: String = "",
  val recipientName: String = "",
  val status: String = "pending",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class TripMessage(
  @DocumentId val id: String = "",
  val tripId: String = "",
  val senderId: String = "",
  val senderName: String = "",
  val senderInitials: String = "TR",
  val content: String = "",
  val messageType: String = "text",
  val memberUids: List<String> = emptyList(),
  val seenByUids: List<String> = emptyList(),
  val seenByEntries: List<String> = emptyList(),
  val edited: Boolean = false,
  val replyToId: String = "",
  val replyToSenderName: String = "",
  val replyToContent: String = "",
  val pollOptions: List<String> = emptyList(),
  val pollVotes: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

/** Parses `"uid::optionIndex"` vote entries into `uid -> optionIndex` map. */
fun parsePollVotesMap(pollVotes: List<String>, optionCount: Int): Map<String, Int> {
  if (optionCount <= 0) return emptyMap()
  val result = LinkedHashMap<String, Int>()
  pollVotes.forEach { raw ->
    val idx = raw.lastIndexOf("::")
    if (idx > 0 && idx + 2 < raw.length) {
      val uid = raw.substring(0, idx).trim()
      val optIdx = raw.substring(idx + 2).trim().toIntOrNull()
      if (uid.isNotEmpty() && optIdx != null && optIdx in 0 until optionCount) {
        result[uid] = optIdx
      }
    }
  }
  return result
}

/** Toggles or switches a user's vote cleanly without losing other members' votes. */
fun buildUpdatedPollVotes(
  existingVotes: List<String>,
  voterUid: String,
  optionIndex: Int,
  optionCount: Int,
): List<String> {
  val cleanUid = voterUid.trim()
  if (cleanUid.isEmpty() || optionIndex !in 0 until optionCount) return existingVotes
  val map = parsePollVotesMap(existingVotes, optionCount).toMutableMap()
  if (map[cleanUid] == optionIndex) {
    map.remove(cleanUid) // tapping same option unvotes cleanly
  } else {
    map[cleanUid] = optionIndex
  }
  return map.entries.map { (u, opt) -> "$u::$opt" }.take(500)
}

@IgnoreExtraProperties
data class PackingItem(
  @DocumentId val id: String = "",
  val tripId: String = "",
  val title: String = "",
  val category: String = "Essentials",
  val packed: Boolean = false,
  val assignedToUid: String = "",
  val assignedToName: String = "",
  val createdBy: String = "",
  val memberUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

val PACKING_CATEGORIES = listOf("Essentials", "Gear", "Clothing", "Documents", "Health", "Other")

val STARTER_PACKING_ITEMS =
  listOf(
    "Government ID & Tickets" to "Documents",
    "Powerbank & Charging Cables" to "Gear",
    "First-Aid Kit & Basic Meds" to "Health",
    "Reusable Water Bottles" to "Essentials",
    "Weather Jacket / Rainwear" to "Clothing",
    "Torch & Cash Backup" to "Essentials",
  )

@IgnoreExtraProperties
data class TripExpense(
  @DocumentId val id: String = "",
  val tripId: String = "",
  val title: String = "",
  val category: String = "Food",
  val amount: Double = 0.0,
  val currency: String = "INR",
  val paidByUid: String = "",
  val paidByName: String = "",
  val splitAmongUids: List<String> = emptyList(),
  val settledByUids: List<String> = emptyList(),
  val memberUids: List<String> = emptyList(),
  val createdBy: String = "",
  val receiptBase64: String = "",
  val linkedTxId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class LiveLocation(
  @DocumentId val id: String = "",
  val tripId: String = "",
  val uid: String = "",
  val displayName: String = "",
  val latitude: Double = 0.0,
  val longitude: Double = 0.0,
  val accuracyMeters: Double = 0.0,
  @get:com.google.firebase.firestore.PropertyName("isSharing")
  @set:com.google.firebase.firestore.PropertyName("isSharing")
  var isSharing: Boolean = true,
  val memberUids: List<String> = emptyList(),
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

const val LIVE_LOCATION_STALE_WINDOW_MS = 10L * 60L * 1000L

fun LiveLocation?.isActivelyLive(nowMillis: Long = System.currentTimeMillis()): Boolean {
  if (this == null || !isSharing) return false
  if (latitude == 0.0 && longitude == 0.0) return false
  val updatedMs = updatedAt?.toDate()?.time ?: return true
  return (nowMillis - updatedMs) <= LIVE_LOCATION_STALE_WINDOW_MS
}

@Keep
@IgnoreExtraProperties
data class LiveLocationRequest(
  @DocumentId val id: String = "",
  val tripId: String = "",
  val tripName: String = "",
  val requesterUid: String = "",
  val requesterName: String = "",
  val targetUid: String = "",
  val targetName: String = "",
  val memberUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class BudgetEstimate(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val destination: String = "",
  val days: Int = 3,
  val travelersCount: Int = 2,
  val transportCost: Double = 0.0,
  val stayPerNight: Double = 0.0,
  val foodPerDay: Double = 0.0,
  val activitiesCost: Double = 0.0,
  val bufferPercent: Int = 10,
  val currency: String = "INR",
  val totalCost: Double = 0.0,
  val perPersonCost: Double = 0.0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class SavedItinerary(
  @DocumentId val id: String = "",
  val userId: String = "",
  val placeName: String = "",
  val region: String = "",
  val bestSeason: String = "",
  val budgetHint: String = "",
  val highlight: String = "",
  val coverKey: String = "mountains",
  val photoUrl: String = "",
  val itinerarySteps: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
)

const val COMMUNITY_POST_TTL_MILLIS = 24L * 60L * 60L * 1000L

@IgnoreExtraProperties
data class CommunityPost(
  @DocumentId val id: String = "",
  val authorId: String = "",
  val authorName: String = "",
  val authorInitials: String = "TR",
  val destinationTag: String = "General",
  val content: String = "",
  val seenByUids: List<String> = emptyList(),
  val seenByEntries: List<String> = emptyList(),
  val edited: Boolean = false,
  val replyToId: String = "",
  val replyToAuthorName: String = "",
  val replyToContent: String = "",
  val mentionedUserIds: List<String> = emptyList(),
  val mentionedUserNames: List<String> = emptyList(),
  val visibility: String = "public",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
  val expiresAt: Timestamp? = null,
)

fun CommunityPost.effectiveExpiresAtMillis(): Long =
  expiresAt?.toDate()?.time
    ?: createdAt?.toDate()?.time?.plus(COMMUNITY_POST_TTL_MILLIS)
    ?: Long.MAX_VALUE

fun CommunityPost.isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
  effectiveExpiresAtMillis() <= nowMillis

fun CommunityPost.remainingTtlLabel(nowMillis: Long = System.currentTimeMillis()): String {
  val expMillis = effectiveExpiresAtMillis()
  if (expMillis == Long.MAX_VALUE) return "24h"
  val remaining = expMillis - nowMillis
  if (remaining <= 0L) return "Expired"
  if (remaining < 60_000L) return "<1m"
  if (remaining < 3_600_000L) return "${remaining / 60_000L}m"
  if (remaining >= 23L * 3_600_000L + 58L * 60_000L) return "24h"
  return "${remaining / 3_600_000L}h"
}

@IgnoreExtraProperties
data class TravelStory(
  @DocumentId val id: String = "",
  val authorId: String = "",
  val authorName: String = "",
  val authorInitials: String = "TR",
  val location: String = "",
  val caption: String = "",
  val moodTag: String = "",
  val coverKey: String = "mountains",
  val photoBase64: String = "",
  val mediaType: String = "photo",
  val videoBase64: String = "",
  val videoUrl: String = "",
  val videoChunkCount: Int = 0,
  val localVideoUri: String = "",
  val musicTitle: String = "",
  val musicArtist: String = "",
  val musicUri: String = "",
  val musicStyle: String = "pill",
  val musicStartMs: Long = 0L,
  val musicLyricLine: String = "",
  val musicClipDurationMs: Long = 15_000L,
  val muteOriginalAudio: Boolean = true,
  val viewedByUids: List<String> = emptyList(),
  val viewerEntries: List<String> = emptyList(),
  val likedByUids: List<String> = emptyList(),
  val likerEntries: List<String> = emptyList(),
  val mentionedUserIds: List<String> = emptyList(),
  val mentionedUserNames: List<String> = emptyList(),
  val resharedFromStoryId: String = "",
  val resharedFromAuthorId: String = "",
  val resharedFromAuthorName: String = "",
  val reactionEntries: List<String> = emptyList(),
  val replyEntries: List<String> = emptyList(),
  val visibility: String = "public",
  @ServerTimestamp val createdAt: Timestamp? = null,
  val expiresAt: Timestamp? = null,
)

const val APP_OWNER_PUBLIC_ALIAS = "TRAOM Team"

private const val APP_OWNER_EMAIL_SHA256 =
  "9bd6053ef17601d4bedc708d8f74b8c72a9bc5b19b87c211f6eff4ba9143f025"

fun isAppOwnerEmail(email: String?): Boolean {
  val normalized = email?.trim()?.lowercase().orEmpty()
  if (normalized.isEmpty()) return false
  val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
  val hex = digest.joinToString("") { byte -> "%02x".format(byte) }
  return hex == APP_OWNER_EMAIL_SHA256
}

fun resolvePublicActorName(
  email: String?,
  rawName: String,
  fallback: String = "Traveler",
  maxLength: Int = 80,
): String {
  if (isAppOwnerEmail(email)) return APP_OWNER_PUBLIC_ALIAS.take(maxLength)
  return rawName.trim().ifBlank { fallback }.take(maxLength)
}

@IgnoreExtraProperties
data class UserFeedback(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userName: String = "",
  val rating: Int = 5,
  val category: String = "Feature Request",
  val message: String = "",
  val visibility: String = "public",
  val ownerReply: String = "",
  val ownerReplyAuthor: String = "",
  val ownerReplyStatus: String = "",
  @ServerTimestamp val ownerRepliedAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class WalletTransaction(
  @DocumentId val id: String = "",
  val tripId: String = "",
  val txType: String = "WALLET_PAY",
  val paymentChannel: String = "SHARED_POOL",
  val title: String = "",
  val category: String = "Food",
  val amount: Double = 0.0,
  val currency: String = "INR",
  val actorUid: String = "",
  val actorName: String = "",
  val payeeName: String = "",
  val payeeUpiId: String = "",
  val counterpartyUid: String = "",
  val referenceCode: String = "",
  val upiTxnId: String = "",
  val verificationSource: String = "SELF_LOGGED",
  val linkedExpenseId: String = "",
  val status: String = "COMPLETED",
  val memberUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@IgnoreExtraProperties
data class MemberUpiRecord(
  @DocumentId val id: String = "",
  val tripId: String = "",
  val uid: String = "",
  val displayName: String = "",
  val upiId: String = "",
  val memberUids: List<String> = emptyList(),
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class MemberSettlement(
  val uid: String,
  val name: String,
  val netBalance: Double,
  val upiId: String = "",
)

const val DEFAULT_APP_UPDATE_TITLE = "New TRAOM Update Available!"
const val DEFAULT_APP_UPDATE_MESSAGE =
  "A fresher, faster version of TRAOM is ready! Kindly update your app to enjoy the latest trip tools, smoother chat & stories, and important fixes."
const val DEFAULT_APP_UPDATE_WHATS_NEW =
  "• Faster group & community chat with quick search\n• Upgraded travel stories, music picker & countdown\n• Smoother performance & reliability fixes"

@IgnoreExtraProperties
data class AppReleaseConfig(
  @DocumentId val id: String = "release",
  val latestVersionCode: Int = 1,
  val latestVersionName: String = "1.0",
  val title: String = DEFAULT_APP_UPDATE_TITLE,
  val message: String = DEFAULT_APP_UPDATE_MESSAGE,
  val whatsNew: String = "",
  val updateUrl: String = "",
  val forceUpdate: Boolean = false,
  val updatedBy: String = APP_OWNER_PUBLIC_ALIAS,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

fun isAppUpdateAvailable(installedVersionCode: Int, config: AppReleaseConfig?): Boolean {
  if (config == null) return false
  return config.latestVersionCode > installedVersionCode
}

fun sanitizeAppUpdateUrl(rawUrl: String): String {
  val clean = rawUrl.trim()
  if (clean.isEmpty() || clean.length > 500) return ""
  val lower = clean.lowercase()
  return if (lower.startsWith("https://") || lower.startsWith("http://")) {
    clean
  } else {
    ""
  }
}

fun formatAppUpdateNotificationTitle(config: AppReleaseConfig): String {
  val baseTitle = config.title.trim().ifBlank { DEFAULT_APP_UPDATE_TITLE }
  val versionName = config.latestVersionName.trim()
  return if (versionName.isNotEmpty() && !baseTitle.contains(versionName, ignoreCase = true)) {
    "$baseTitle (v$versionName)"
  } else {
    baseTitle
  }
}

fun formatAppUpdateNotificationBody(config: AppReleaseConfig): String {
  val baseMessage = config.message.trim().ifBlank { DEFAULT_APP_UPDATE_MESSAGE }
  val highlights = config.whatsNew.trim()
  return if (highlights.isNotEmpty()) {
    "$baseMessage\n\nWhat's New:\n$highlights"
  } else {
    baseMessage
  }
}

fun buildAppUpdateSignature(config: AppReleaseConfig): String =
  "${config.latestVersionCode}_${config.updatedAt?.seconds ?: 0L}_${config.title.trim().hashCode()}_${config.message.trim().hashCode()}"

val CONTENT_REPORT_REASONS: List<String> =
  listOf(
    "Harassment or Abusive Language",
    "Spam or Scam Link",
    "Inappropriate or Explicit Content",
    "Hate Speech or Threat",
    "Misleading / Fake Information",
    "Other Safety Concern",
  )

fun sanitizeContentReportReason(rawReason: String): String {
  val trimmed = rawReason.trim().take(80)
  return if (trimmed.isNotEmpty()) trimmed else CONTENT_REPORT_REASONS.last()
}

fun filterUnblockedCommunityPosts(
  posts: List<CommunityPost>,
  blockedUids: Set<String>,
  currentUserId: String,
): List<CommunityPost> {
  if (blockedUids.isEmpty()) return posts
  return posts.filter { post -> post.authorId == currentUserId || post.authorId !in blockedUids }
}

fun filterUnblockedTravelStories(
  stories: List<TravelStory>,
  blockedUids: Set<String>,
  currentUserId: String,
): List<TravelStory> {
  if (blockedUids.isEmpty()) return stories
  return stories.filter { story -> story.authorId == currentUserId || story.authorId !in blockedUids }
}

fun isAccountDeleteConfirmationValid(typedInput: String): Boolean =
  typedInput.trim().equals("DELETE", ignoreCase = true)

@Keep
@IgnoreExtraProperties
data class UserFollow(
  @DocumentId val id: String = "",
  val followerUid: String = "",
  val followingUid: String = "",
  val followerName: String = "",
  val followingName: String = "",
  val status: String = "accepted",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

fun UserFollow.isPendingRequest(): Boolean = status.equals("pending", ignoreCase = true)

fun buildFollowDocId(followerUid: String, followingUid: String): String =
  "${followerUid.trim()}_${followingUid.trim()}"

/**
 * Resolves the strict list of followers eligible to be directly invited into a trip group.
 * Only travelers present in [myFollowers] are included (excluding self, blocked users,
 * and members already in [excludeMemberUids]). If a follower does not have a discoverable
 * badge in [travelers], a safe fallback [TravelerBadge] is synthesized from the [UserFollow]
 * record so every real follower remains invitable.
 */
fun filterInvitableFollowers(
  currentUserId: String,
  myFollowers: List<UserFollow>,
  travelers: List<TravelerBadge>,
  blockedUids: Set<String> = emptySet(),
  excludeMemberUids: Set<String> = emptySet(),
  query: String = "",
  nowMillis: Long = System.currentTimeMillis(),
): List<TravelerBadge> {
  val travelerByUid =
    travelers
      .mapNotNull { badge ->
        val uid = badge.uid.ifBlank { badge.id }.trim()
        if (uid.isEmpty()) null else uid to badge
      }
      .toMap()
  val cleanQuery = query.trim()

  val distinctFollowerBadges =
    myFollowers
      .mapNotNull { edge ->
        val followerUid = edge.followerUid.trim()
        if (followerUid.isEmpty() ||
          followerUid == currentUserId ||
          followerUid in blockedUids ||
          followerUid in excludeMemberUids
        ) {
          null
        } else {
          val badge = travelerByUid[followerUid]
          if (badge != null) {
            badge.copy(uid = followerUid)
          } else {
            val safeName = edge.followerName.trim().ifBlank { "Traveler ${followerUid.take(5)}" }
            val initials =
              safeName
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "TR" }
            TravelerBadge(
              id = followerUid,
              uid = followerUid,
              name = safeName,
              avatarInitials = initials,
              status = "Follows you on TRAOM",
              discoverable = true,
            )
          }
        }
      }
      .distinctBy { it.uid }

  val matched =
    if (cleanQuery.isEmpty()) {
      distinctFollowerBadges
    } else {
      distinctFollowerBadges.filter { badge -> badge.matchesTravelerQuery(cleanQuery) }
    }

  return matched.sortedWith(
    compareByDescending<TravelerBadge> { cleanQuery.isNotEmpty() && it.isExactTraomIdMatch(cleanQuery) }
      .thenBy { it.name.lowercase() }
  )
}

/**
 * Filters discoverable travelers for the "Find People" directory inside Travel Circle.
 */
fun filterDiscoverableForFollow(
  currentUserId: String,
  travelers: List<TravelerBadge>,
  blockedUids: Set<String> = emptySet(),
  query: String = "",
  nowMillis: Long = System.currentTimeMillis(),
): List<TravelerBadge> {
  val cleanQuery = query.trim()
  return travelers
    .mapNotNull { badge ->
      val uid = badge.uid.ifBlank { badge.id }.trim()
      if (uid.isEmpty() || uid == currentUserId || uid in blockedUids) null
      else badge.copy(uid = uid)
    }
    .distinctBy { it.uid }
    .filter { badge -> badge.matchesTravelerQuery(cleanQuery) }
    .sortedWith(
      compareByDescending<TravelerBadge> { cleanQuery.isNotEmpty() && it.isExactTraomIdMatch(cleanQuery) }
        .thenBy { it.name.lowercase() }
    )
}



