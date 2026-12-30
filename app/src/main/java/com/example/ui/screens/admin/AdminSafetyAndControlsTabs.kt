package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdminAuditLogEntry
import com.example.data.model.AdminRole
import com.example.data.model.AdminRuntimeControls
import com.example.data.model.AdminTeamMember
import com.example.data.model.AdminTelemetrySnapshot
import com.example.data.model.AppReleaseConfig
import com.example.data.model.ContentSafetyReport
import com.example.data.model.isCurrentlyActive
import com.example.ui.components.OwnerAppUpdateControlCard
import com.example.ui.components.TraomLiquidGlassPanel
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomInfo
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.theme.TraomWarning
import java.util.Locale

private val SafetyEmerald = Color(0xFF22C55E)
private val SafetyCrimson = Color(0xFFEF4444)
private val SafetySky = Color(0xFF38BDF8)

@Composable
fun AdminSafetyAndUsersTab(
  telemetry: AdminTelemetrySnapshot,
  reports: List<ContentSafetyReport>,
  onUpdateReportStatus: (String, String) -> Unit,
  onDeleteReport: (String) -> Unit,
  onRemoveReportedContent: (ContentSafetyReport) -> Unit,
  onInspectTraveler: (String) -> Unit,
  onOpenFeedback: () -> Unit,
) {
  var reportFilterIdx by rememberSaveable { mutableIntStateOf(0) } // 0=Open, 1=Reviewed, 2=Resolved, 3=All
  var travelerSearch by rememberSaveable { mutableStateOf("") }
  var travelerFilterIdx by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Online, 2=Hidden

  val filteredReports =
    remember(reports, reportFilterIdx) {
      when (reportFilterIdx) {
        0 -> reports.filter { it.status == "open" }
        1 -> reports.filter { it.status == "reviewed" }
        2 -> reports.filter { it.status == "resolved" }
        else -> reports
      }
    }

  val filteredTravelers =
    remember(telemetry.travelers, travelerSearch, travelerFilterIdx) {
      val q = travelerSearch.trim().lowercase(Locale.US)
      telemetry.travelers.filter { badge ->
        val matchesStatus =
          when (travelerFilterIdx) {
            1 -> badge.isCurrentlyActive()
            2 -> !badge.discoverable
            else -> true
          }
        val matchesQuery =
          q.isEmpty() ||
            badge.name.lowercase(Locale.US).contains(q) ||
            badge.traomId.lowercase(Locale.US).contains(q) ||
            badge.status.lowercase(Locale.US).contains(q)
        matchesStatus && matchesQuery
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxWidth().testTag("admin_safety_users_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. UGC Safety Reports Queue
    item(key = "safety_reports_panel") {
      TraomLiquidGlassPanel(
        modifier = Modifier.fillMaxWidth().testTag("admin_reports_queue_card"),
        highlightGoldRim = telemetry.openReportsCount > 0,
        contentPadding = PaddingValues(18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = "Safety Moderation Queue",
              tint = if (telemetry.openReportsCount > 0) SafetyCrimson else TraomGold,
              modifier = Modifier.size(21.dp),
            )
            Column {
              Text(
                text = "UGC Safety & Reports Queue",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = "${reports.count { it.status == "open" }} open • ${reports.size} total reports",
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("Open", "Reviewed", "Resolved", "All").forEachIndexed { idx, label ->
            val selected = idx == reportFilterIdx
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (selected) TraomGold else TraomLiquidPillFill,
              border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
              modifier =
                Modifier
                  .weight(1f)
                  .height(34.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { reportFilterIdx = idx },
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (selected) TraomOnGold else TraomTextSecondary,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredReports.isEmpty()) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TraomSurfaceElevated.copy(alpha = 0.55f))
                .padding(16.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "No safety reports in this filter. Community is clean!",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            filteredReports.take(20).forEach { report ->
              SafetyReportRowCard(
                report = report,
                onMarkReviewed = { onUpdateReportStatus(report.id, "reviewed") },
                onMarkResolved = { onUpdateReportStatus(report.id, "resolved") },
                onRemoveContent = { onRemoveReportedContent(report) },
                onDismissDelete = { onDeleteReport(report.id) },
              )
            }
          }
        }
      }
    }

    // 2. Public Reviews & Ratings Snapshot
    item(key = "reviews_summary") {
      TraomLiquidGlassPanel(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Rounded.RateReview,
              contentDescription = "Reviews Hub",
              tint = TraomGold,
              modifier = Modifier.size(22.dp),
            )
            Column {
              Text(
                text = "Community Reviews Hub",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text =
                  if (telemetry.totalFeedback > 0) {
                    "${String.format(Locale.US, "%.1f", telemetry.averageRating)}★ avg • ${telemetry.unrepliedFeedback} unreplied of ${telemetry.totalFeedback}"
                  } else {
                    "No public reviews submitted yet"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
              )
            }
          }
          OutlinedButton(
            onClick = onOpenFeedback,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.6f)),
            modifier = Modifier.height(42.dp).testTag("admin_open_reviews_button"),
          ) {
            Text(
              text = "Reply",
              color = TraomGold,
              fontWeight = FontWeight.Bold,
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }
      }
    }

    // 3. Travelers Directory Radar (Non-PII Public Badges)
    item(key = "travelers_directory") {
      TraomLiquidGlassPanel(
        modifier = Modifier.fillMaxWidth().testTag("admin_travelers_directory_card"),
        contentPadding = PaddingValues(18.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Groups,
            contentDescription = "Travelers Directory",
            tint = TraomGold,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = "Travelers Radar (${telemetry.totalTravelers})",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
            )
            Text(
              text = "${telemetry.onlineNowCount} online now • ${telemetry.hiddenTravelersCount} non-discoverable",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
          value = travelerSearch,
          onValueChange = { travelerSearch = it.take(60) },
          placeholder = { Text("Search name, TRAOM ID or status...", color = TraomTextSecondary) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = "Search Travelers",
              tint = TraomGold,
            )
          },
          singleLine = true,
          colors = adminTextFieldColors(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("admin_traveler_search_input"),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf("All (${telemetry.totalTravelers})", "Online (${telemetry.onlineNowCount})", "Hidden (${telemetry.hiddenTravelersCount})")
            .forEachIndexed { idx, label ->
              val selected = idx == travelerFilterIdx
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) TraomGold else TraomLiquidPillFill,
                border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
                modifier =
                  Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { travelerFilterIdx = idx },
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                    color = if (selected) TraomOnGold else TraomTextSecondary,
                    maxLines = 1,
                  )
                }
              }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredTravelers.isEmpty()) {
          Text(
            text = "No matching travelers found.",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            filteredTravelers.take(30).forEach { badge ->
              val online = badge.isCurrentlyActive()
              val lastSeenMs = badge.lastActiveAt?.toDate()?.time ?: badge.updatedAt?.toDate()?.time ?: 0L
              val targetUid = badge.uid.ifBlank { badge.id }
              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TraomSurfaceElevated.copy(alpha = 0.62f))
                    .border(1.dp, TraomBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .clickable { onInspectTraveler(targetUid) }
                    .padding(11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(36.dp)
                      .clip(CircleShape)
                      .background(TraomGoldSoft)
                      .border(1.dp, if (online) SafetyEmerald else TraomGold.copy(alpha = 0.4f), CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = badge.avatarInitials.ifBlank { "TR" }.take(2),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = TraomGold,
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = badge.name.ifBlank { "Traveler" },
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                      color = TraomTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (badge.traomId.isNotBlank()) {
                      Text(
                        text = badge.traomId,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TraomGold,
                      )
                    }
                  }
                  Text(
                    text = badge.status.ifBlank { "No bio set" },
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier
                          .size(7.dp)
                          .clip(CircleShape)
                          .background(if (online) SafetyEmerald else TraomTextSecondary.copy(alpha = 0.45f)),
                    )
                    Text(
                      text = if (online) "Online" else formatRelativeAdminTime(lastSeenMs).ifBlank { "Idle" },
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                      color = if (online) SafetyEmerald else TraomTextSecondary,
                    )
                  }
                  if (!badge.discoverable) {
                    Text(
                      text = "Hidden",
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                      color = TraomWarning,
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
}

@Composable
private fun SafetyReportRowCard(
  report: ContentSafetyReport,
  onMarkReviewed: () -> Unit,
  onMarkResolved: () -> Unit,
  onRemoveContent: () -> Unit,
  onDismissDelete: () -> Unit,
) {
  val statusColor =
    when (report.status) {
      "resolved" -> SafetyEmerald
      "reviewed" -> SafetySky
      else -> SafetyCrimson
    }
  val canDeleteTarget = report.targetType in setOf("community_post", "story", "travel_story")

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(TraomSurfaceElevated.copy(alpha = 0.78f))
        .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
        .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "${report.targetType.replace('_', ' ').uppercase(Locale.US)} • ${report.reason}",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = statusColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = report.status.uppercase(Locale.US),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
        color = statusColor,
      )
    }

    Text(
      text = "Author: ${report.targetAuthorName.ifBlank { "Unknown" }} • ${formatRelativeAdminTime(report.createdAt?.toDate()?.time ?: 0L)}",
      style = MaterialTheme.typography.labelSmall,
      color = TraomTextSecondary,
    )

    if (report.targetPreview.isNotBlank()) {
      Text(
        text = "\"${report.targetPreview}\"",
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (report.details.isNotBlank()) {
      Text(
        text = "Note: ${report.details}",
        style = MaterialTheme.typography.labelSmall,
        color = TraomInfo,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (canDeleteTarget && report.status != "resolved") {
        Button(
          onClick = onRemoveContent,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          colors = ButtonDefaults.buttonColors(containerColor = SafetyCrimson, contentColor = Color.White),
          modifier = Modifier.height(36.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteForever,
            contentDescription = "Remove Content",
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Delete Item", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
      }
      if (report.status == "open") {
        OutlinedButton(
          onClick = onMarkReviewed,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, SafetySky.copy(alpha = 0.6f)),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier.height(36.dp),
        ) {
          Text("Review", color = SafetySky, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
      }
      if (report.status != "resolved") {
        OutlinedButton(
          onClick = onMarkResolved,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.6f)),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier.height(36.dp),
        ) {
          Text("Resolve", color = SafetyEmerald, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
      }
      Spacer(modifier = Modifier.weight(1f))
      TextButton(
        onClick = onDismissDelete,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        modifier = Modifier.height(36.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = "Dismiss Report",
          tint = TraomTextSecondary,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
fun AdminControlsAndAuditTab(
  actorRole: AdminRole,
  currentControls: AdminRuntimeControls,
  isSavingControls: Boolean,
  onSaveControls: (AdminRuntimeControls) -> Unit,
  appReleaseConfig: AppReleaseConfig?,
  onPublishAppUpdate: (
    latestVersionCode: Int,
    latestVersionName: String,
    title: String,
    message: String,
    whatsNew: String,
    updateUrl: String,
    forceUpdate: Boolean,
    onComplete: (Boolean, String) -> Unit,
  ) -> Unit,
  onClearAppUpdate: (onComplete: (Boolean, String) -> Unit) -> Unit,
  onSendPreviewNotification: (AppReleaseConfig) -> Unit,
  teamMembers: List<AdminTeamMember>,
  isSavingTeam: Boolean,
  onAddOrUpdateTeamMember: (
    email: String,
    displayName: String,
    role: AdminRole,
    note: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onChangeTeamMemberRole: (AdminTeamMember, AdminRole) -> Unit,
  onToggleTeamMemberActive: (AdminTeamMember) -> Unit,
  onRemoveTeamMember: (AdminTeamMember) -> Unit,
  auditLogs: List<AdminAuditLogEntry>,
  onClearAuditLogs: () -> Unit,
) {
  var maintenanceMode by remember { mutableStateOf(currentControls.maintenanceMode) }
  var maintenanceMsg by remember { mutableStateOf(currentControls.maintenanceMessage) }
  var storiesEnabled by remember { mutableStateOf(currentControls.storiesEnabled) }
  var loungeEnabled by remember { mutableStateOf(currentControls.communityLoungeEnabled) }
  var directChatEnabled by remember { mutableStateOf(currentControls.directChatEnabled) }
  var newTripsEnabled by remember { mutableStateOf(currentControls.newTripsEnabled) }
  var broadcastEnabled by remember { mutableStateOf(currentControls.broadcastEnabled) }
  var broadcastLevel by remember { mutableStateOf(currentControls.broadcastLevel) }
  var broadcastTitle by remember { mutableStateOf(currentControls.broadcastTitle) }
  var broadcastMsg by remember { mutableStateOf(currentControls.broadcastMessage) }

  LaunchedEffect(currentControls) {
    maintenanceMode = currentControls.maintenanceMode
    maintenanceMsg = currentControls.maintenanceMessage
    storiesEnabled = currentControls.storiesEnabled
    loungeEnabled = currentControls.communityLoungeEnabled
    directChatEnabled = currentControls.directChatEnabled
    newTripsEnabled = currentControls.newTripsEnabled
    broadcastEnabled = currentControls.broadcastEnabled
    broadcastLevel = currentControls.broadcastLevel
    broadcastTitle = currentControls.broadcastTitle
    broadcastMsg = currentControls.broadcastMessage
  }

  LazyColumn(
    modifier = Modifier.fillMaxWidth().testTag("admin_controls_audit_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 0. Super-Owner-Only Team & Co-Admin Access Manager
    if (actorRole.canManageTeam) {
      item(key = "team_access_manager") {
        AdminTeamAccessCard(
          teamMembers = teamMembers,
          isSavingTeam = isSavingTeam,
          onAddOrUpdateMember = onAddOrUpdateTeamMember,
          onChangeMemberRole = onChangeTeamMemberRole,
          onToggleMemberActive = onToggleTeamMemberActive,
          onRemoveMember = onRemoveTeamMember,
        )
      }
    }

    // 1. Runtime Switches & Maintenance
    item(key = "runtime_switches") {
      TraomLiquidGlassPanel(
        modifier = Modifier.fillMaxWidth().testTag("admin_runtime_controls_card"),
        highlightGoldRim = true,
        contentPadding = PaddingValues(18.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = "Runtime Feature Controls",
            tint = TraomGold,
            modifier = Modifier.size(21.dp),
          )
          Column {
            Text(
              text = "Runtime Flags & Maintenance",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
            )
            Text(
              text = "Stored in app_config/admin_controls (Owner-managed)",
              style = MaterialTheme.typography.labelSmall,
              color = TraomTextSecondary,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        PolicyToggleRow(
          title = "Maintenance Mode",
          subtitle = "Flag scheduled downtime notice for upcoming release window",
          checked = maintenanceMode,
          onCheckedChange = { maintenanceMode = it },
        )

        if (maintenanceMode) {
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = maintenanceMsg,
            onValueChange = { maintenanceMsg = it.take(300) },
            label = { Text("Maintenance Notice Message") },
            minLines = 2,
            maxLines = 3,
            colors = adminTextFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        PolicyToggleRow(
          title = "Travel Stories Module",
          subtitle = "Photo & short video stories feed",
          checked = storiesEnabled,
          onCheckedChange = { storiesEnabled = it },
        )
        Spacer(modifier = Modifier.height(8.dp))
        PolicyToggleRow(
          title = "Community Lounge",
          subtitle = "Public traveler Q&A and lounge messaging",
          checked = loungeEnabled,
          onCheckedChange = { loungeEnabled = it },
        )
        Spacer(modifier = Modifier.height(8.dp))
        PolicyToggleRow(
          title = "Direct Messaging (DMs)",
          subtitle = "1-on-1 mutual follower private chats",
          checked = directChatEnabled,
          onCheckedChange = { directChatEnabled = it },
        )
        Spacer(modifier = Modifier.height(8.dp))
        PolicyToggleRow(
          title = "New Group Trip Creation",
          subtitle = "Allow travelers to launch new group trips",
          checked = newTripsEnabled,
          onCheckedChange = { newTripsEnabled = it },
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Global Broadcast Composer
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Campaign,
            contentDescription = "Broadcast Banner",
            tint = TraomGold,
            modifier = Modifier.size(19.dp),
          )
          Text(
            text = "Announcement Broadcast Draft",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        PolicyToggleRow(
          title = "Broadcast Banner Active",
          subtitle = "Configure live announcement payload in Admin Controls",
          checked = broadcastEnabled,
          onCheckedChange = { broadcastEnabled = it },
        )

        if (broadcastEnabled) {
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf("info" to "Info", "feature" to "Feature", "promo" to "Promo", "warning" to "Alert")
              .forEach { (key, label) ->
                val selected = broadcastLevel == key
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (selected) TraomGold else TraomLiquidPillFill,
                  border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
                  modifier =
                    Modifier
                      .weight(1f)
                      .height(34.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { broadcastLevel = key },
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = if (selected) TraomOnGold else TraomTextSecondary,
                    )
                  }
                }
              }
          }
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = broadcastTitle,
            onValueChange = { broadcastTitle = it.take(80) },
            label = { Text("Announcement Title") },
            singleLine = true,
            colors = adminTextFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = broadcastMsg,
            onValueChange = { broadcastMsg = it.take(280) },
            label = { Text("Announcement Message") },
            minLines = 2,
            maxLines = 4,
            colors = adminTextFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
          onClick = {
            onSaveControls(
              AdminRuntimeControls(
                maintenanceMode = maintenanceMode,
                maintenanceMessage = maintenanceMsg,
                storiesEnabled = storiesEnabled,
                communityLoungeEnabled = loungeEnabled,
                directChatEnabled = directChatEnabled,
                newTripsEnabled = newTripsEnabled,
                broadcastEnabled = broadcastEnabled,
                broadcastLevel = broadcastLevel,
                broadcastTitle = broadcastTitle,
                broadcastMessage = broadcastMsg,
              )
            )
          },
          enabled = !isSavingControls,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_controls_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
        ) {
          if (isSavingControls) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              color = TraomOnGold,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Saving Controls...", fontWeight = FontWeight.Bold)
          } else {
            Icon(imageVector = Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Runtime Controls", fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    // 2. Embedded Release & Website Live Sync Controls
    item(key = "release_sync_card") {
      OwnerAppUpdateControlCard(
        currentConfig = appReleaseConfig,
        onPublishConfig = onPublishAppUpdate,
        onClearNotice = onClearAppUpdate,
        onSendPreviewNotification = onSendPreviewNotification,
      )
    }

    // 3. Immutable Admin Audit Trail
    item(key = "audit_trail") {
      TraomLiquidGlassPanel(
        modifier = Modifier.fillMaxWidth().testTag("admin_audit_log_card"),
        contentPadding = PaddingValues(18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = "Audit Trail",
              tint = TraomGold,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = "Command Center Audit Log",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = "Immutable action trail across Owner & Team",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
          }
          if (auditLogs.isNotEmpty() && actorRole.canClearAuditLogs) {
            TextButton(
              onClick = onClearAuditLogs,
              modifier = Modifier.testTag("admin_clear_audit_button"),
            ) {
              Text("Clear", color = TraomWarning, fontWeight = FontWeight.Bold)
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (auditLogs.isEmpty()) {
          Text(
            text = "Actions like Team Access, Policy saves, Sweeps, Moderation, and Releases will appear here.",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            auditLogs.take(20).forEach { entry ->
              val badgeColor =
                when (entry.actionType) {
                  "TEAM_ACCESS" -> TraomGold
                  "DATA_POLICY" -> TraomGold
                  "RUNTIME_CONTROL" -> SafetySky
                  "CONTENT_REMOVED" -> SafetyCrimson
                  "CLEANUP_SWEEP" -> SafetyEmerald
                  "RELEASE_PUBLISHED" -> TraomInfo
                  else -> TraomWarning
                }
              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TraomSurfaceElevated.copy(alpha = 0.6f))
                    .border(1.dp, TraomBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector =
                    if (entry.actionType == "CONTENT_REMOVED") Icons.Rounded.WarningAmber
                    else Icons.Rounded.CheckCircle,
                  contentDescription = entry.actionType,
                  tint = badgeColor,
                  modifier = Modifier.padding(top = 2.dp).size(16.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = entry.title,
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                      color = TraomTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    Text(
                      text = formatRelativeAdminTime(entry.createdAt?.toDate()?.time ?: 0L),
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                      color = TraomTextSecondary,
                    )
                  }
                  if (entry.details.isNotBlank()) {
                    Text(
                      text = entry.details,
                      style = MaterialTheme.typography.labelSmall,
                      color = TraomTextSecondary,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (entry.actorAlias.isNotBlank()) {
                    Text(
                      text = "By ${entry.actorAlias}",
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                      color = badgeColor.copy(alpha = 0.9f),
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
}
