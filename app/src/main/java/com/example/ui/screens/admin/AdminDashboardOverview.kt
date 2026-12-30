package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdminRole
import com.example.data.model.AdminRuntimeControls
import com.example.data.model.AdminTeamMember
import com.example.data.model.AdminTelemetrySnapshot
import com.example.data.model.ContentSafetyReport
import com.example.data.model.DailyTrafficBucket
import com.example.data.model.DestinationTrendStat
import com.example.data.model.isCurrentlyActive
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.theme.TraomWarning
import java.util.Locale

private val DashEmerald = Color(0xFF22C55E)
private val DashCrimson = Color(0xFFEF4444)

@Composable
fun AdminExecutiveDashboardOverview(
  actorRole: AdminRole,
  telemetry: AdminTelemetrySnapshot,
  runtimeControls: AdminRuntimeControls,
  isSavingControls: Boolean,
  teamMembers: List<AdminTeamMember>,
  reports: List<ContentSafetyReport>,
  searchQuery: String,
  isWideLayout: Boolean,
  onQuickToggleFeature: (AdminRuntimeControls, String) -> Unit,
  onToggleTeamActive: (AdminTeamMember) -> Unit,
  onInspectTraveler: (String) -> Unit,
  onUpdateReportStatus: (String, String) -> Unit,
  onRemoveReportedContent: (ContentSafetyReport) -> Unit,
  onOpenFeedback: () -> Unit,
  onJumpToFeatures: () -> Unit,
  onJumpToTeam: () -> Unit,
  onJumpToUsers: () -> Unit,
  onJumpToAnalytics: () -> Unit,
  onJumpToModeration: () -> Unit,
) {
  val activeTeamCount = remember(teamMembers) { teamMembers.count { it.active } }
  val openReports = remember(reports) { reports.filter { it.status == "open" } }
  val pendingCount = openReports.size + telemetry.unrepliedFeedback

  LazyColumn(
    modifier = Modifier.fillMaxWidth().testTag("admin_dashboard_overview_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Top 4 Gold-Rimmed Executive KPI Cards (4-up on wide/tablet, 2x2 on phone)
    item(key = "exec_kpis") {
      ExecutiveKpiGrid(
        telemetry = telemetry,
        activeTeamCount = activeTeamCount,
        totalTeamCount = teamMembers.size,
        pendingReviewCount = pendingCount,
        isWideLayout = isWideLayout,
      )
    }

    // 2. Instant Feature ON/OFF Strip (Visible to Owner / Co-Admin)
    if (actorRole.canManageControls) {
      item(key = "quick_feature_switches") {
        ExecutiveQuickFeatureSwitchesCard(
          controls = runtimeControls,
          isSaving = isSavingControls,
          onQuickToggle = onQuickToggleFeature,
          onManageAll = onJumpToFeatures,
        )
      }
    }

    // 3. Row 1: Role-Based Team Management + Centralized User Management
    item(key = "team_and_users_grid") {
      if (isWideLayout) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.Top,
        ) {
          if (actorRole.canManageTeam) {
            ExecutiveTeamCard(
              teamMembers = teamMembers,
              onToggleActive = onToggleTeamActive,
              onManageAll = onJumpToTeam,
              modifier = Modifier.weight(1f),
            )
          }
          ExecutiveUsersCard(
            telemetry = telemetry,
            searchQuery = searchQuery,
            onInspectTraveler = onInspectTraveler,
            onViewAll = onJumpToUsers,
            modifier = Modifier.weight(1f),
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          if (actorRole.canManageTeam) {
            ExecutiveTeamCard(
              teamMembers = teamMembers,
              onToggleActive = onToggleTeamActive,
              onManageAll = onJumpToTeam,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          ExecutiveUsersCard(
            telemetry = telemetry,
            searchQuery = searchQuery,
            onInspectTraveler = onInspectTraveler,
            onViewAll = onJumpToUsers,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    // 4. Row 2: Search & Activity Analytics + Feedback & Safety Moderation Queue
    item(key = "analytics_and_moderation_grid") {
      if (isWideLayout) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.Top,
        ) {
          ExecutiveAnalyticsCard(
            telemetry = telemetry,
            onOpenFullAnalytics = onJumpToAnalytics,
            modifier = Modifier.weight(1.1f),
          )
          ExecutiveModerationCard(
            telemetry = telemetry,
            openReports = openReports,
            canModerate = actorRole.canModerate,
            onUpdateReportStatus = onUpdateReportStatus,
            onRemoveReportedContent = onRemoveReportedContent,
            onOpenFeedback = onOpenFeedback,
            onViewAll = onJumpToModeration,
            modifier = Modifier.weight(0.9f),
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          ExecutiveAnalyticsCard(
            telemetry = telemetry,
            onOpenFullAnalytics = onJumpToAnalytics,
            modifier = Modifier.fillMaxWidth(),
          )
          ExecutiveModerationCard(
            telemetry = telemetry,
            openReports = openReports,
            canModerate = actorRole.canModerate,
            onUpdateReportStatus = onUpdateReportStatus,
            onRemoveReportedContent = onRemoveReportedContent,
            onOpenFeedback = onOpenFeedback,
            onViewAll = onJumpToModeration,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  }
}

@Composable
private fun ExecutiveKpiGrid(
  telemetry: AdminTelemetrySnapshot,
  activeTeamCount: Int,
  totalTeamCount: Int,
  pendingReviewCount: Int,
  isWideLayout: Boolean,
) {
  val deltaText =
    telemetry.growthDelta7dPercent?.let { d ->
      if (d >= 0) "+$d% vs last wk" else "$d% vs last wk"
    } ?: "${telemetry.onlineNowCount} online now"
  val deltaPositive = (telemetry.growthDelta7dPercent ?: 1) >= 0

  val kpis =
    listOf(
      Triple("Total Users", telemetry.totalTravelers.toString(), deltaText) to deltaPositive,
      Triple("Active Team Roles", activeTeamCount.toString(), "of $totalTeamCount team members") to true,
      Triple("Active Trips", telemetry.activeTripsCount.toString(), "${telemetry.active24hCount} active 24hr") to true,
      Triple(
        "Pending Review",
        pendingReviewCount.toString(),
        if (pendingReviewCount > 0) "Requires Review" else "All clear",
      ) to (pendingReviewCount == 0),
    )

  if (isWideLayout) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      kpis.forEach { (data, good) ->
        ExecutiveKpiCard(
          label = data.first,
          value = data.second,
          subtitle = data.third,
          accentColor = if (good) DashEmerald else TraomWarning,
          modifier = Modifier.weight(1f),
        )
      }
    }
  } else {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      kpis.chunked(2).forEach { pair ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          pair.forEach { (data, good) ->
            ExecutiveKpiCard(
              label = data.first,
              value = data.second,
              subtitle = data.third,
              accentColor = if (good) DashEmerald else TraomWarning,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ExecutiveKpiCard(
  label: String,
  value: String,
  subtitle: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = TraomSurface,
    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.42f)),
    modifier = modifier,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.verticalGradient(
              colors = listOf(TraomGold.copy(alpha = 0.06f), Color.Transparent)
            )
          )
          .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
        color = TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = value,
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
          color = TraomGold,
          maxLines = 1,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
          color = accentColor.copy(alpha = 0.9f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(bottom = 3.dp),
        )
      }
    }
  }
}

@Composable
private fun ExecutiveQuickFeatureSwitchesCard(
  controls: AdminRuntimeControls,
  isSaving: Boolean,
  onQuickToggle: (AdminRuntimeControls, String) -> Unit,
  onManageAll: () -> Unit,
) {
  val items =
    listOf(
      QuickTogglePillData("Stories", Icons.Rounded.AutoStories, controls.storiesEnabled, TraomGold, "dash_toggle_stories") {
        val next = !controls.storiesEnabled
        onQuickToggle(controls.copy(storiesEnabled = next), if (next) "Travel Stories ON" else "Travel Stories OFF")
      },
      QuickTogglePillData("Lounge", Icons.Rounded.Forum, controls.communityLoungeEnabled, TraomGold, "dash_toggle_lounge") {
        val next = !controls.communityLoungeEnabled
        onQuickToggle(controls.copy(communityLoungeEnabled = next), if (next) "Community Lounge ON" else "Community Lounge OFF")
      },
      QuickTogglePillData("DMs", Icons.Rounded.MarkChatUnread, controls.directChatEnabled, TraomGold, "dash_toggle_dm") {
        val next = !controls.directChatEnabled
        onQuickToggle(controls.copy(directChatEnabled = next), if (next) "Direct Messaging ON" else "Direct Messaging OFF")
      },
      QuickTogglePillData("New Trips", Icons.Rounded.Luggage, controls.newTripsEnabled, TraomGold, "dash_toggle_trips") {
        val next = !controls.newTripsEnabled
        onQuickToggle(controls.copy(newTripsEnabled = next), if (next) "New Group Trips ON" else "New Group Trips OFF")
      },
      QuickTogglePillData("Maint.", Icons.Rounded.Construction, controls.maintenanceMode, DashCrimson, "dash_toggle_maint") {
        val next = !controls.maintenanceMode
        onQuickToggle(controls.copy(maintenanceMode = next), if (next) "Maintenance Mode ON" else "Maintenance Mode OFF")
      },
    )

  ExecutiveSectionFrame(
    title = "Feature Controls (Instant ON / OFF)",
    actionLabel = "All Controls →",
    onActionClick = onManageAll,
    modifier = Modifier.fillMaxWidth().testTag("admin_dashboard_feature_switches_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items.forEach { data ->
        val activeColor = if (data.checked) data.accent else TraomTextSecondary
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (data.checked) data.accent.copy(alpha = 0.12f) else TraomSurfaceElevated.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, if (data.checked) data.accent.copy(alpha = 0.55f) else TraomBorder.copy(alpha = 0.6f)),
          modifier = Modifier.testTag(data.testTag),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = data.icon,
              contentDescription = data.label,
              tint = activeColor,
              modifier = Modifier.size(16.dp),
            )
            Column {
              Text(
                text = data.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
                maxLines = 1,
              )
              Text(
                text = if (data.checked) "ON" else "OFF",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                color = if (data.checked) (if (data.accent == DashCrimson) DashCrimson else DashEmerald) else TraomWarning,
              )
            }
            Switch(
              checked = data.checked,
              onCheckedChange = { data.onToggle() },
              enabled = !isSaving,
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = if (data.accent == DashCrimson) Color.White else TraomOnGold,
                  checkedTrackColor = data.accent,
                  uncheckedThumbColor = TraomTextSecondary,
                  uncheckedTrackColor = TraomSurface,
                  uncheckedBorderColor = TraomBorder,
                ),
            )
          }
        }
      }
    }
  }
}

private data class QuickTogglePillData(
  val label: String,
  val icon: ImageVector,
  val checked: Boolean,
  val accent: Color,
  val testTag: String,
  val onToggle: () -> Unit,
)

@Composable
private fun ExecutiveTeamCard(
  teamMembers: List<AdminTeamMember>,
  onToggleActive: (AdminTeamMember) -> Unit,
  onManageAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  ExecutiveSectionFrame(
    title = "Role-Based Team Management",
    actionLabel = "Manage →",
    onActionClick = onManageAll,
    modifier = modifier.testTag("admin_dashboard_team_card"),
  ) {
    if (teamMembers.isEmpty()) {
      Text(
        text = "No team members added yet. Tap Manage to assign Co-Admin, Moderator or Analyst roles.",
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        teamMembers.take(4).forEach { member ->
          val role = member.parsedRole
          val accent = if (member.active) roleAccentColor(role) else TraomWarning
          val initials =
            member.displayName.trim().split(" ").filter { it.isNotBlank() }.take(2)
              .joinToString("") { it.first().uppercase() }
              .ifBlank { member.email.take(2).uppercase(Locale.US) }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TraomSurfaceElevated.copy(alpha = 0.55f))
                .border(1.dp, TraomBorder.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(accent.copy(alpha = 0.16f))
                  .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = initials,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = member.displayName.ifBlank { member.email.substringBefore("@") },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = member.email,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = accent.copy(alpha = 0.15f),
              border = BorderStroke(0.8.dp, accent.copy(alpha = 0.5f)),
            ) {
              Text(
                text = role.displayName,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Switch(
              checked = member.active,
              onCheckedChange = { onToggleActive(member) },
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = TraomOnGold,
                  checkedTrackColor = TraomGold,
                  uncheckedThumbColor = TraomTextSecondary,
                  uncheckedTrackColor = TraomSurface,
                  uncheckedBorderColor = TraomBorder,
                ),
              modifier = Modifier.testTag("dash_team_toggle_${member.email}"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ExecutiveUsersCard(
  telemetry: AdminTelemetrySnapshot,
  searchQuery: String,
  onInspectTraveler: (String) -> Unit,
  onViewAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val filtered =
    remember(telemetry.travelers, searchQuery) {
      val q = searchQuery.trim().lowercase(Locale.US)
      telemetry.travelers.filter { badge ->
        q.isEmpty() ||
          badge.name.lowercase(Locale.US).contains(q) ||
          badge.traomId.lowercase(Locale.US).contains(q) ||
          badge.status.lowercase(Locale.US).contains(q)
      }.take(4)
    }

  ExecutiveSectionFrame(
    title = "Centralized User Management",
    actionLabel = "All Users →",
    onActionClick = onViewAll,
    modifier = modifier.testTag("admin_dashboard_users_card"),
  ) {
    if (filtered.isEmpty()) {
      Text(
        text = if (searchQuery.isBlank()) "No travelers synced yet." else "No users matching \"$searchQuery\".",
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        filtered.forEach { badge ->
          val online = badge.isCurrentlyActive()
          val lastSeenMs = badge.lastActiveAt?.toDate()?.time ?: badge.updatedAt?.toDate()?.time ?: 0L
          val statusLabel =
            when {
              online -> "Active"
              badge.discoverable -> "Verified"
              else -> "Hidden"
            }
          val statusColor =
            when {
              online -> DashEmerald
              badge.discoverable -> TraomGold
              else -> TraomWarning
            }
          val targetUid = badge.uid.ifBlank { badge.id }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TraomSurfaceElevated.copy(alpha = 0.55f))
                .border(1.dp, TraomBorder.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .clickable { onInspectTraveler(targetUid) }
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(TraomGoldSoft)
                  .border(1.dp, statusColor.copy(alpha = 0.55f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = badge.avatarInitials.ifBlank { "TR" }.take(2),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = TraomGold,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = badge.name.ifBlank { "TRAOM Traveler" },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (lastSeenMs > 0L) formatRelativeAdminTime(lastSeenMs) else badge.traomId,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TraomTextSecondary,
                maxLines = 1,
              )
            }
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = statusColor.copy(alpha = 0.14f),
              border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.5f)),
            ) {
              Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = statusColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            IconButton(
              onClick = { onInspectTraveler(targetUid) },
              modifier = Modifier.testTag("dash_inspect_user_$targetUid"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Visibility,
                contentDescription = "Inspect ${badge.name}",
                tint = TraomGold,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ExecutiveAnalyticsCard(
  telemetry: AdminTelemetrySnapshot,
  onOpenFullAnalytics: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var rangeIdx by rememberSaveable { mutableIntStateOf(1) } // 0=24h, 1=7d, 2=30d
  val buckets =
    when (rangeIdx) {
      0 -> telemetry.hourlyTraffic24h
      2 -> telemetry.monthlyTraffic30d
      else -> telemetry.dailyTraffic
    }

  ExecutiveSectionFrame(
    title = "Activity & Destination Analytics",
    actionLabel = "Full Radar →",
    onActionClick = onOpenFullAnalytics,
    modifier = modifier.testTag("admin_dashboard_analytics_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "User Activity Trend",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = TraomTextPrimary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("24H", "7D", "30D").forEachIndexed { idx, label ->
          val sel = idx == rangeIdx
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (sel) TraomGold else TraomLiquidPillFill,
            border = BorderStroke(0.8.dp, if (sel) TraomGold else TraomBorder),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .heightIn(min = 32.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { rangeIdx = idx }
                .testTag("dash_chart_range_$label"),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = if (sel) TraomOnGold else TraomTextSecondary,
              )
            }
          }
        }
      }
    }

    GoldSmoothActivityChart(
      buckets = buckets,
      modifier = Modifier.fillMaxWidth().height(130.dp),
    )

    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text = "Top Trending Destinations",
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
      color = TraomTextPrimary,
    )
    GoldDestinationBars(
      destinations = telemetry.trendingDestinations.take(4),
    )
  }
}

@Composable
private fun GoldSmoothActivityChart(
  buckets: List<DailyTrafficBucket>,
  modifier: Modifier = Modifier,
) {
  val points = remember(buckets) { buckets.map { (it.totalEvents + it.activeTravelersCount).toFloat() } }
  val maxVal = remember(points) { (points.maxOrNull() ?: 1f).coerceAtLeast(1f) }
  val goldColor = TraomGold
  val gridColor = TraomBorder.copy(alpha = 0.45f)

  if (points.isEmpty()) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
      Text(
        text = "No activity trend data synced yet",
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
      )
    }
    return
  }

  Canvas(modifier = modifier.padding(top = 8.dp, bottom = 4.dp)) {
    val w = size.width
    val h = size.height
    val padY = 12f
    val chartH = (h - padY * 2f).coerceAtLeast(20f)

    // Subtle horizontal grid lines
    repeat(4) { i ->
      val y = padY + (chartH / 3f) * i
      drawLine(color = gridColor, start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1f)
    }

    val stepX = if (points.size > 1) w / (points.size - 1) else w
    val coords =
      points.mapIndexed { idx, v ->
        val x = if (points.size > 1) idx * stepX else w / 2f
        val y = padY + chartH - (v / maxVal) * chartH
        Offset(x, y)
      }

    val linePath = Path().apply {
      moveTo(coords.first().x, coords.first().y)
      for (i in 1 until coords.size) {
        val prev = coords[i - 1]
        val curr = coords[i]
        val ctrlX = (prev.x + curr.x) / 2f
        cubicTo(ctrlX, prev.y, ctrlX, curr.y, curr.x, curr.y)
      }
    }

    val fillPath =
      Path().apply {
        addPath(linePath)
        lineTo(coords.last().x, h)
        lineTo(coords.first().x, h)
        close()
      }

    drawPath(
      path = fillPath,
      brush =
        Brush.verticalGradient(
          colors = listOf(goldColor.copy(alpha = 0.34f), Color.Transparent),
          startY = padY,
          endY = h,
        ),
    )
    drawPath(
      path = linePath,
      color = goldColor,
      style = Stroke(width = 3.2f, cap = StrokeCap.Round),
    )
  }
}

@Composable
private fun GoldDestinationBars(
  destinations: List<DestinationTrendStat>,
) {
  if (destinations.isEmpty()) {
    Text(
      text = "Trending destinations appear as trips are planned.",
      style = MaterialTheme.typography.bodySmall,
      color = TraomTextSecondary,
    )
    return
  }
  val maxTrips = remember(destinations) { destinations.maxOfOrNull { it.tripsCount }?.coerceAtLeast(1) ?: 1 }
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    destinations.forEach { trend ->
      val ratio = (trend.tripsCount.toFloat() / maxTrips.toFloat()).coerceIn(0.12f, 1f)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = trend.destination,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
          color = TraomTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.width(86.dp),
        )
        Box(
          modifier =
            Modifier.weight(1f)
              .height(10.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(TraomSurfaceElevated),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth(ratio)
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(TraomGold.copy(alpha = 0.55f), TraomGold)
                  )
                ),
          )
        }
        Text(
          text = "${trend.tripsCount}",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomGold,
        )
      }
    }
  }
}

@Composable
private fun ExecutiveModerationCard(
  telemetry: AdminTelemetrySnapshot,
  openReports: List<ContentSafetyReport>,
  canModerate: Boolean,
  onUpdateReportStatus: (String, String) -> Unit,
  onRemoveReportedContent: (ContentSafetyReport) -> Unit,
  onOpenFeedback: () -> Unit,
  onViewAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  ExecutiveSectionFrame(
    title = "Feedback & Moderation Queue",
    actionLabel = "Open Queue →",
    onActionClick = onViewAll,
    modifier = modifier.testTag("admin_dashboard_moderation_card"),
  ) {
    // Reviews Summary Row
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TraomGoldSoft.copy(alpha = 0.4f))
          .border(1.dp, TraomGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          imageVector = Icons.Rounded.Star,
          contentDescription = "Average rating",
          tint = TraomGold,
          modifier = Modifier.size(18.dp),
        )
        Column {
          Text(
            text =
              if (telemetry.totalFeedback > 0) {
                "${String.format(Locale.US, "%.1f", telemetry.averageRating)}★ Avg Rating"
              } else {
                "No reviews yet"
              },
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          Text(
            text = "${telemetry.unrepliedFeedback} unreplied • ${telemetry.totalFeedback} total",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TraomTextSecondary,
          )
        }
      }
      TextButton(
        onClick = onOpenFeedback,
        modifier = Modifier.heightIn(min = 48.dp).testTag("dash_reply_feedback_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.RateReview,
          contentDescription = null,
          tint = TraomGold,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Reply", color = TraomGold, fontWeight = FontWeight.Bold)
      }
    }

    if (openReports.isEmpty()) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TraomSurfaceElevated.copy(alpha = 0.55f))
            .padding(14.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "No open safety reports. Community is clean!",
          style = MaterialTheme.typography.bodySmall,
          color = DashEmerald,
        )
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        openReports.take(3).forEach { report ->
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TraomSurfaceElevated.copy(alpha = 0.6f))
                .border(1.dp, TraomBorder.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = report.reason.ifBlank { "Safety Report" },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = TraomGoldSoft,
                border = BorderStroke(0.6.dp, TraomGold.copy(alpha = 0.5f)),
              ) {
                Text(
                  text = report.targetType.replace("_", " ").replaceFirstChar { it.uppercase() },
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                  color = TraomGold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
            if (report.targetPreview.isNotBlank()) {
              Text(
                text = report.targetPreview,
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (canModerate) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                ModerationMiniAction(
                  icon = Icons.Rounded.CheckCircle,
                  label = "Approve",
                  accent = DashEmerald,
                  onClick = { onUpdateReportStatus(report.id, "resolved") },
                  modifier = Modifier.weight(1f).testTag("dash_approve_report_${report.id}"),
                )
                ModerationMiniAction(
                  icon = Icons.Rounded.Flag,
                  label = "Review",
                  accent = TraomGold,
                  onClick = { onUpdateReportStatus(report.id, "reviewed") },
                  modifier = Modifier.weight(1f).testTag("dash_flag_report_${report.id}"),
                )
                ModerationMiniAction(
                  icon = Icons.Rounded.DeleteOutline,
                  label = "Remove",
                  accent = DashCrimson,
                  onClick = { onRemoveReportedContent(report) },
                  modifier = Modifier.weight(1f).testTag("dash_remove_report_${report.id}"),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ModerationMiniAction(
  icon: ImageVector,
  label: String,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = accent.copy(alpha = 0.14f),
    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
    modifier = modifier.heightIn(min = 48.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
      Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(14.dp))
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
        color = accent,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun ExecutiveSectionFrame(
  title: String,
  actionLabel: String? = null,
  onActionClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = TraomSurface,
    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.42f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onActionClick != null) {
          TextButton(
            onClick = onActionClick,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text(
              text = actionLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
          }
        }
      }
      content()
    }
  }
}
