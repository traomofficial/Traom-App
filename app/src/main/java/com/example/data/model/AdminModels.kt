package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val DEFAULT_DATA_POLICY_VERSION = "2026.12.v1"

const val DEFAULT_DATA_STORE_POLICY_SUMMARY =
  "TRAOM stores traveler profiles, trip plans, and social stories in encrypted Google Cloud Firestore. " +
    "Profile documents support up to 2.0 MB per file (auto-chunked when exceeding Firestore's 1 MB document cap), " +
    "capped at 10 files per profile. Ephemeral travel stories and community lounge posts auto-expire after 24 hours, " +
    "and strict media compression is enforced to maintain fast sync and lean cloud storage."

@Keep
@IgnoreExtraProperties
data class DataStorePolicyConfig(
  @DocumentId val id: String = "data_policy",
  val policyVersion: String = DEFAULT_DATA_POLICY_VERSION,
  val maxProfileDocSizeMb: Double = 2.0,
  val maxDocsPerProfile: Int = 10,
  val storyRetentionHours: Int = 24,
  val communityPostRetentionHours: Int = 24,
  val storageWarningThresholdMb: Int = 512,
  val autoCleanExpiredMedia: Boolean = true,
  val enforceStrictCompression: Boolean = true,
  val policySummary: String = DEFAULT_DATA_STORE_POLICY_SUMMARY,
  val updatedBy: String = APP_OWNER_PUBLIC_ALIAS,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminRuntimeControls(
  @DocumentId val id: String = "admin_controls",
  val maintenanceMode: Boolean = false,
  val maintenanceMessage: String = "TRAOM is undergoing scheduled optimization. We will be right back shortly.",
  val storiesEnabled: Boolean = true,
  val communityLoungeEnabled: Boolean = true,
  val directChatEnabled: Boolean = true,
  val newTripsEnabled: Boolean = true,
  val broadcastEnabled: Boolean = false,
  val broadcastLevel: String = "info",
  val broadcastTitle: String = "",
  val broadcastMessage: String = "",
  val updatedBy: String = APP_OWNER_PUBLIC_ALIAS,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLogEntry(
  @DocumentId val id: String = "",
  val actionType: String = "DATA_POLICY",
  val title: String = "",
  val details: String = "",
  val actorAlias: String = APP_OWNER_PUBLIC_ALIAS,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class AdminRole(
  val code: String,
  val displayName: String,
  val shortTag: String,
  val description: String,
) {
  NONE(
    code = "NONE",
    displayName = "Traveler",
    shortTag = "",
    description = "Standard TRAOM traveler account",
  ),
  ANALYST(
    code = "ANALYST",
    displayName = "Analyst",
    shortTag = "ANALYST",
    description = "Read-only Live Traffic, Storage Radar, Funnel & Exports",
  ),
  MODERATOR(
    code = "MODERATOR",
    displayName = "Moderator",
    shortTag = "MODERATOR",
    description = "Live Traffic + Safety Reports, Content Removal & Review Replies",
  ),
  CO_ADMIN(
    code = "CO_ADMIN",
    displayName = "Co-Admin",
    shortTag = "CO-ADMIN",
    description = "Full Controls: Traffic, Data Policy, Safety, Feature Flags & Releases",
  ),
  OWNER(
    code = "OWNER",
    displayName = "Super Owner",
    shortTag = "SUPER OWNER",
    description = "Unrestricted Owner control + Team Access & Audit Log Management",
  );

  val hasPanelAccess: Boolean
    get() = this != NONE

  val canModerate: Boolean
    get() = this == OWNER || this == CO_ADMIN || this == MODERATOR

  val canManageControls: Boolean
    get() = this == OWNER || this == CO_ADMIN

  val canManageTeam: Boolean
    get() = this == OWNER

  val canClearAuditLogs: Boolean
    get() = this == OWNER

  companion object {
    fun fromCode(raw: String?): AdminRole =
      entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: NONE

    val assignableTeamRoles: List<AdminRole> = listOf(CO_ADMIN, MODERATOR, ANALYST)
  }
}

@Keep
@IgnoreExtraProperties
data class AdminTeamMember(
  @DocumentId val id: String = "",
  val email: String = "",
  val displayName: String = "",
  val role: String = AdminRole.MODERATOR.code,
  val active: Boolean = true,
  val note: String = "",
  val addedBy: String = APP_OWNER_PUBLIC_ALIAS,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedRole: AdminRole
    get() = AdminRole.fromCode(role)
}

@Keep
@IgnoreExtraProperties
data class ContentSafetyReport(
  @DocumentId val id: String = "",
  val reporterUid: String = "",
  val targetType: String = "community_post",
  val targetId: String = "",
  val targetAuthorUid: String = "",
  val targetAuthorName: String = "",
  val reason: String = "",
  val details: String = "",
  val targetPreview: String = "",
  val status: String = "open",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

data class CollectionFootprint(
  val key: String,
  val label: String,
  val docCount: Int,
  val estimatedBytes: Long,
)

data class DailyTrafficBucket(
  val dayLabel: String,
  val tripsCount: Int,
  val storiesCount: Int,
  val postsCount: Int,
  val reviewsCount: Int,
  val activeTravelersCount: Int,
) {
  val totalEvents: Int
    get() = tripsCount + storiesCount + postsCount + reviewsCount
}

data class DestinationTrendStat(
  val destination: String,
  val tripsCount: Int,
  val activeCount: Int,
  val totalMembers: Int,
)

data class LivePulseEvent(
  val id: String,
  val category: String,
  val title: String,
  val subtitle: String,
  val timestampMillis: Long,
)

data class AdminSweepPreview(
  val expiredStoriesCount: Int = 0,
  val expiredPostsCount: Int = 0,
  val resolvedReportsCount: Int = 0,
  val estimatedReclaimBytes: Long = 0L,
) {
  val totalCleanableItems: Int
    get() = expiredStoriesCount + expiredPostsCount + resolvedReportsCount
}

data class AdminSweepResult(
  val deletedStories: Int,
  val deletedPosts: Int,
  val deletedReports: Int,
  val reclaimedBytes: Long,
) {
  val totalDeleted: Int
    get() = deletedStories + deletedPosts + deletedReports
}

data class HeaviestItemStat(
  val id: String,
  val collection: String, // "travel_stories", "community_posts", "trips", "travelers"
  val label: String,
  val subtitle: String,
  val estimatedBytes: Long,
  val canDelete: Boolean,
)

data class PowerTravelerStat(
  val uid: String,
  val name: String,
  val initials: String,
  val traomId: String,
  val isOnline: Boolean,
  val tripsCount: Int,
  val storiesCount: Int,
  val postsCount: Int,
  val reportsAgainstCount: Int,
) {
  val activityScore: Int
    get() = (tripsCount * 3) + (storiesCount * 2) + postsCount
}

data class ActivationFunnelStats(
  val totalTravelers: Int = 0,
  val travelersWithTrips: Int = 0,
  val travelersWithStories: Int = 0,
  val travelersWithReviews: Int = 0,
)

data class AdminContentSnippet(
  val id: String,
  val collection: String,
  val title: String,
  val subtitle: String,
  val estimatedBytes: Long,
  val timestampMillis: Long,
)

data class AdminTelemetrySnapshot(
  val totalTravelers: Int = 0,
  val onlineNowCount: Int = 0,
  val active24hCount: Int = 0,
  val active7dCount: Int = 0,
  val hiddenTravelersCount: Int = 0,
  val stickinessPercent: Int = 0,
  val totalTrips: Int = 0,
  val activeTripsCount: Int = 0,
  val completedTripsCount: Int = 0,
  val totalTripSeats: Int = 0,
  val totalStories: Int = 0,
  val activeStoriesCount: Int = 0,
  val expiredStoriesCount: Int = 0,
  val videoStoriesCount: Int = 0,
  val totalStoryViews: Int = 0,
  val totalStoryLikes: Int = 0,
  val totalCommunityPosts: Int = 0,
  val activePostsCount: Int = 0,
  val expiredPostsCount: Int = 0,
  val totalFeedback: Int = 0,
  val unrepliedFeedback: Int = 0,
  val averageRating: Double = 0.0,
  val openReportsCount: Int = 0,
  val reviewedReportsCount: Int = 0,
  val resolvedReportsCount: Int = 0,
  val footprints: List<CollectionFootprint> = emptyList(),
  val totalEstimatedBytes: Long = 0L,
  val hourlyTraffic24h: List<DailyTrafficBucket> = emptyList(),
  val dailyTraffic: List<DailyTrafficBucket> = emptyList(),
  val monthlyTraffic30d: List<DailyTrafficBucket> = emptyList(),
  val growthDelta7dPercent: Int? = null,
  val trendingDestinations: List<DestinationTrendStat> = emptyList(),
  val livePulse: List<LivePulseEvent> = emptyList(),
  val sweepPreview: AdminSweepPreview = AdminSweepPreview(),
  val heaviestItems: List<HeaviestItemStat> = emptyList(),
  val powerTravelers: List<PowerTravelerStat> = emptyList(),
  val activationFunnel: ActivationFunnelStats = ActivationFunnelStats(),
  val travelerStatsByUid: Map<String, PowerTravelerStat> = emptyMap(),
  val travelerContentByUid: Map<String, List<AdminContentSnippet>> = emptyMap(),
  val travelers: List<TravelerBadge> = emptyList(),
  val lastSyncedAtMillis: Long = 0L,
)

fun buildGeneratedDataPolicySummary(policy: DataStorePolicyConfig): String {
  val maxMb = String.format(java.util.Locale.US, "%.1f", policy.maxProfileDocSizeMb)
  val chunkNote =
    if (policy.maxProfileDocSizeMb > 1.0) {
      "Files above 1.0 MB are transparently split into verified encrypted chunks."
    } else {
      "Files fit natively inside single Firestore documents."
    }
  val autoClean =
    if (policy.autoCleanExpiredMedia) {
      "Expired media is eligible for automated Owner cleanup sweeps."
    } else {
      "Expired media is retained until manual Owner purge."
    }
  val compression =
    if (policy.enforceStrictCompression) {
      "Strict media optimization is enforced on uploads."
    } else {
      "Standard quality media uploads are permitted."
    }
  return (
    "Policy ${policy.policyVersion}: TRAOM stores profile vaults up to $maxMb MB per document " +
      "(max ${policy.maxDocsPerProfile} documents per profile). $chunkNote " +
      "Travel stories expire after ${policy.storyRetentionHours}h and Community Lounge posts after " +
      "${policy.communityPostRetentionHours}h. $compression $autoClean " +
      "Admin quota alerts trigger at ${policy.storageWarningThresholdMb} MB."
    ).take(1200)
}
