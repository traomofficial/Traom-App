package com.example.ui.screens.admin

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AdminRole
import com.example.data.model.AppReleaseConfig
import com.example.data.repository.buildExecutiveHealthReport
import com.example.ui.components.TraomLiquidAmbientBackdrop
import com.example.ui.components.rememberSampledDrawableBitmap
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.viewmodel.AdminCommandViewModel
import kotlinx.coroutines.delay

private val ShellEmerald = Color(0xFF22C55E)
private val ShellCrimson = Color(0xFFEF4444)

private enum class AdminSectionKey {
  DASHBOARD,
  FEATURES,
  TEAM,
  ANALYTICS,
  MODERATION,
  SETTINGS,
}

private data class AdminTabItem(
  val key: AdminSectionKey,
  val title: String,
  val shortTitle: String,
  val icon: ImageVector,
  val badgeText: String? = null,
)

@Composable
fun OwnerAdminCommandCenterScreen(
  viewModel: AdminCommandViewModel,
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
  onOpenFeedback: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val actorRole = viewModel.actorRole
  val roleAccent = roleAccentColor(actorRole)

  val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
  val dataPolicy by viewModel.dataStorePolicy.collectAsStateWithLifecycle()
  val runtimeControls by viewModel.runtimeControls.collectAsStateWithLifecycle()
  val reports by viewModel.contentReports.collectAsStateWithLifecycle()
  val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
  val teamMembers by viewModel.teamMembers.collectAsStateWithLifecycle()
  val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
  val isSweeping by viewModel.isSweeping.collectAsStateWithLifecycle()
  val isSavingPolicy by viewModel.isSavingPolicy.collectAsStateWithLifecycle()
  val isSavingControls by viewModel.isSavingControls.collectAsStateWithLifecycle()
  val isSavingTeam by viewModel.isSavingTeam.collectAsStateWithLifecycle()

  val visibleTabs =
    remember(actorRole) {
      buildList {
        add(AdminTabItem(AdminSectionKey.DASHBOARD, "Dashboard", "Home", Icons.Rounded.Dashboard))
        if (actorRole.canManageControls) {
          add(AdminTabItem(AdminSectionKey.FEATURES, "Features ON/OFF", "Features", Icons.Rounded.ToggleOn))
        }
        if (actorRole.canManageTeam) {
          add(
            AdminTabItem(
              AdminSectionKey.TEAM,
              "Team & Roles",
              "Team",
              Icons.Rounded.AdminPanelSettings,
              badgeText = "NEW",
            )
          )
        }
        add(AdminTabItem(AdminSectionKey.ANALYTICS, "Analytics", "Analytics", Icons.Rounded.Insights))
        if (actorRole.canModerate) {
          add(AdminTabItem(AdminSectionKey.MODERATION, "Users & Safety", "Safety", Icons.Rounded.Shield))
        }
        if (actorRole.canManageControls) {
          add(AdminTabItem(AdminSectionKey.SETTINGS, "Settings", "Settings", Icons.Rounded.Settings))
        }
      }
    }

  var selectedSectionName by rememberSaveable { mutableStateOf(AdminSectionKey.DASHBOARD.name) }
  val selectedSection =
    remember(selectedSectionName, visibleTabs) {
      val parsed =
        runCatching { AdminSectionKey.valueOf(selectedSectionName) }
          .getOrDefault(AdminSectionKey.DASHBOARD)
      if (visibleTabs.any { it.key == parsed }) parsed else AdminSectionKey.DASHBOARD
    }
  var autoLiveEnabled by rememberSaveable { mutableStateOf(true) }
  var inspectedTravelerUid by rememberSaveable { mutableStateOf<String?>(null) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var showMobileSearch by rememberSaveable { mutableStateOf(false) }
  var settingsSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Data Policy, 1 = Audit & Release

  LaunchedEffect(autoLiveEnabled, viewModel) {
    while (autoLiveEnabled) {
      delay(30_000L)
      viewModel.refreshTelemetry(silent = true)
    }
  }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  val openReportBadge = if (actorRole.canModerate) reports.count { it.status == "open" } else 0
  val maintenanceActive = runtimeControls.maintenanceMode

  val shareHealthReport = {
    val reportText = buildExecutiveHealthReport(telemetry, dataPolicy, runtimeControls)
    val shareIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "TRAOM Live Health & Traffic Report")
        putExtra(Intent.EXTRA_TEXT, reportText)
      }
    runCatching {
      context.startActivity(Intent.createChooser(shareIntent, "Share TRAOM Health Report"))
    }
    Unit
  }

  val publishUpdateWithAudit: (
    Int,
    String,
    String,
    String,
    String,
    String,
    Boolean,
    (Boolean, String) -> Unit,
  ) -> Unit = { code, verName, title, msg, whatsNew, url, force, onDone ->
    onPublishAppUpdate(code, verName, title, msg, whatsNew, url, force) { ok, resMsg ->
      if (ok) {
        viewModel.recordReleaseAudit(verName.ifBlank { "$code" }, force)
      }
      onDone(ok, resMsg)
    }
  }

  TraomLiquidAmbientBackdrop {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWideLayout = maxWidth >= 700.dp

      Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
          SnackbarHost(hostState = snackbarHostState) { data ->
            Snackbar(
              snackbarData = data,
              containerColor = TraomSurfaceElevated,
              contentColor = TraomTextPrimary,
              actionColor = TraomGold,
              shape = RoundedCornerShape(14.dp),
            )
          }
        },
      ) { innerPadding ->
        Row(
          modifier =
            Modifier.fillMaxSize()
              .padding(top = innerPadding.calculateTopPadding())
              .statusBarsPadding()
              .navigationBarsPadding(),
        ) {
          // Adaptive Left Obsidian Sidebar on Wide / Tablet / Landscape Screens
          if (isWideLayout) {
            AdminObsidianSidebar(
              visibleTabs = visibleTabs,
              selectedSection = selectedSection,
              actorRole = actorRole,
              openReportBadge = openReportBadge,
              maintenanceActive = maintenanceActive,
              onSelectTab = { selectedSectionName = it.name },
              onBack = onBack,
            )
            VerticalDivider(thickness = 1.dp, color = TraomBorder.copy(alpha = 0.65f))
          }

          // Main Content Column
          Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Executive Top Bar (Obsidian & Champagne Gold)
            AdminExecutiveHeader(
              actorRole = actorRole,
              roleAccent = roleAccent,
              isWideLayout = isWideLayout,
              isRefreshing = isRefreshing,
              openReportBadge = openReportBadge,
              searchQuery = searchQuery,
              showMobileSearch = showMobileSearch,
              onSearchChange = { searchQuery = it },
              onToggleMobileSearch = { showMobileSearch = !showMobileSearch },
              onBack = onBack,
              onRefresh = { viewModel.refreshTelemetry(silent = false) },
              onExportReport = shareHealthReport,
              onBellClick = {
                if (actorRole.canModerate) {
                  selectedSectionName = AdminSectionKey.MODERATION.name
                } else {
                  selectedSectionName = AdminSectionKey.DASHBOARD.name
                }
              },
            )

            // Mobile Compact Scrollable Pill Navigation
            if (!isWideLayout && visibleTabs.size > 1) {
              AdminMobilePillNav(
                visibleTabs = visibleTabs,
                selectedSection = selectedSection,
                openReportBadge = openReportBadge,
                maintenanceActive = maintenanceActive,
                onSelectTab = { selectedSectionName = it.name },
              )
            }

            // Active Section Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
              when (selectedSection) {
                AdminSectionKey.DASHBOARD ->
                  AdminExecutiveDashboardOverview(
                    actorRole = actorRole,
                    telemetry = telemetry,
                    runtimeControls = runtimeControls,
                    isSavingControls = isSavingControls,
                    teamMembers = teamMembers,
                    reports = reports,
                    searchQuery = searchQuery,
                    isWideLayout = isWideLayout,
                    onQuickToggleFeature = { updated, msg ->
                      viewModel.quickToggleFeature(updated, msg)
                    },
                    onToggleTeamActive = { member ->
                      viewModel.toggleTeamMemberActive(member)
                    },
                    onInspectTraveler = { uid -> inspectedTravelerUid = uid },
                    onUpdateReportStatus = { id, status ->
                      viewModel.updateReportStatus(id, status)
                    },
                    onRemoveReportedContent = { report ->
                      viewModel.removeReportedContentAndResolve(report)
                    },
                    onOpenFeedback = onOpenFeedback,
                    onJumpToFeatures = {
                      if (actorRole.canManageControls) selectedSectionName = AdminSectionKey.FEATURES.name
                    },
                    onJumpToTeam = {
                      if (actorRole.canManageTeam) selectedSectionName = AdminSectionKey.TEAM.name
                    },
                    onJumpToUsers = {
                      if (actorRole.canModerate) selectedSectionName = AdminSectionKey.MODERATION.name
                    },
                    onJumpToAnalytics = {
                      selectedSectionName = AdminSectionKey.ANALYTICS.name
                    },
                    onJumpToModeration = {
                      if (actorRole.canModerate) selectedSectionName = AdminSectionKey.MODERATION.name
                    },
                  )

                AdminSectionKey.FEATURES ->
                  AdminFeatureControlsTab(
                    currentControls = runtimeControls,
                    isSavingControls = isSavingControls,
                    onQuickToggle = { updated, msg ->
                      viewModel.quickToggleFeature(updated, msg)
                    },
                    onSaveControls = { viewModel.saveRuntimeControls(it) },
                    appReleaseConfig = appReleaseConfig,
                    onPublishAppUpdate = publishUpdateWithAudit,
                    onClearAppUpdate = onClearAppUpdate,
                    onSendPreviewNotification = onSendPreviewNotification,
                    isWideLayout = isWideLayout,
                  )

                AdminSectionKey.TEAM ->
                  LazyColumn(
                    modifier = Modifier.fillMaxWidth().testTag("admin_team_tab_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                  ) {
                    item(key = "team_access_full") {
                      AdminTeamAccessCard(
                        teamMembers = teamMembers,
                        isSavingTeam = isSavingTeam,
                        onAddOrUpdateMember = { email, name, role, note, onDone ->
                          viewModel.addOrUpdateTeamMember(email, name, role, note, onDone)
                        },
                        onChangeMemberRole = { member, newRole ->
                          viewModel.updateTeamMemberRole(member, newRole)
                        },
                        onToggleMemberActive = { member ->
                          viewModel.toggleTeamMemberActive(member)
                        },
                        onRemoveMember = { member ->
                          viewModel.removeTeamMember(member)
                        },
                      )
                    }
                  }

                AdminSectionKey.ANALYTICS ->
                  AdminLiveTrafficTab(
                    telemetry = telemetry,
                    policy = dataPolicy,
                    isRefreshing = isRefreshing,
                    isSweeping = isSweeping,
                    autoLiveEnabled = autoLiveEnabled,
                    canModerate = actorRole.canModerate,
                    canManageControls = actorRole.canManageControls,
                    onToggleAutoLive = { autoLiveEnabled = !autoLiveEnabled },
                    onRunSweep = { viewModel.runExpiredDataSweep() },
                    onDeleteHeavyItem = { item ->
                      viewModel.deleteContentItem(item.collection, item.id, item.label)
                    },
                    onInspectTraveler = { uid -> inspectedTravelerUid = uid },
                    onJumpToSafety = {
                      if (actorRole.canModerate) selectedSectionName = AdminSectionKey.MODERATION.name
                    },
                    onJumpToPolicy = {
                      if (actorRole.canManageControls) {
                        settingsSubTab = 0
                        selectedSectionName = AdminSectionKey.SETTINGS.name
                      }
                    },
                    onOpenFeedback = onOpenFeedback,
                  )

                AdminSectionKey.MODERATION ->
                  AdminSafetyAndUsersTab(
                    telemetry = telemetry,
                    reports = reports,
                    onUpdateReportStatus = { id, status -> viewModel.updateReportStatus(id, status) },
                    onDeleteReport = { id -> viewModel.deleteReport(id) },
                    onRemoveReportedContent = { report -> viewModel.removeReportedContentAndResolve(report) },
                    onInspectTraveler = { uid -> inspectedTravelerUid = uid },
                    onOpenFeedback = onOpenFeedback,
                  )

                AdminSectionKey.SETTINGS ->
                  Column(modifier = Modifier.fillMaxSize()) {
                    // Clean Sub-Switcher between Data Policy and Audit Log / Controls
                    Row(
                      modifier =
                        Modifier.fillMaxWidth()
                          .padding(horizontal = 16.dp, vertical = 6.dp)
                          .clip(RoundedCornerShape(14.dp))
                          .background(TraomLiquidPillFill)
                          .border(1.dp, TraomBorder, RoundedCornerShape(14.dp))
                          .padding(4.dp),
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      listOf(
                        Pair("Data Policy", Icons.Rounded.Policy),
                        Pair("Audit & Controls", Icons.Rounded.History),
                      ).forEachIndexed { idx, (label, icon) ->
                        val active = idx == settingsSubTab
                        Surface(
                          shape = RoundedCornerShape(10.dp),
                          color = if (active) TraomGold else Color.Transparent,
                          modifier =
                            Modifier.weight(1f)
                              .heightIn(min = 48.dp)
                              .clip(RoundedCornerShape(10.dp))
                              .clickable { settingsSubTab = idx }
                              .testTag("admin_settings_subtab_$idx"),
                        ) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp),
                          ) {
                            Icon(
                              imageVector = icon,
                              contentDescription = label,
                              tint = if (active) TraomOnGold else TraomTextSecondary,
                              modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                              text = label,
                              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                              color = if (active) TraomOnGold else TraomTextSecondary,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                        }
                      }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                      if (settingsSubTab == 0) {
                        AdminDataPolicyTab(
                          currentPolicy = dataPolicy,
                          isSaving = isSavingPolicy,
                          onSavePolicy = { viewModel.saveDataStorePolicy(it) },
                        )
                      } else {
                        AdminControlsAndAuditTab(
                          actorRole = actorRole,
                          currentControls = runtimeControls,
                          isSavingControls = isSavingControls,
                          onSaveControls = { viewModel.saveRuntimeControls(it) },
                          appReleaseConfig = appReleaseConfig,
                          onPublishAppUpdate = publishUpdateWithAudit,
                          onClearAppUpdate = onClearAppUpdate,
                          onSendPreviewNotification = onSendPreviewNotification,
                          teamMembers = teamMembers,
                          isSavingTeam = isSavingTeam,
                          onAddOrUpdateTeamMember = { email, name, role, note, onDone ->
                            viewModel.addOrUpdateTeamMember(email, name, role, note, onDone)
                          },
                          onChangeTeamMemberRole = { member, newRole ->
                            viewModel.updateTeamMemberRole(member, newRole)
                          },
                          onToggleTeamMemberActive = { member ->
                            viewModel.toggleTeamMemberActive(member)
                          },
                          onRemoveTeamMember = { member ->
                            viewModel.removeTeamMember(member)
                          },
                          auditLogs = auditLogs,
                          onClearAuditLogs = { viewModel.clearAuditLogs() },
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

    val inspectedUid = inspectedTravelerUid
    if (inspectedUid != null) {
      val badge =
        remember(telemetry.travelers, inspectedUid) {
          telemetry.travelers.firstOrNull { it.uid == inspectedUid || it.id == inspectedUid }
        }
      if (badge != null) {
        AdminTravelerInspectDialog(
          badge = badge,
          stats = telemetry.travelerStatsByUid[inspectedUid],
          recentContent = telemetry.travelerContentByUid[inspectedUid].orEmpty(),
          canModerate = actorRole.canModerate,
          onDeleteContent = { collection, docId, label ->
            viewModel.deleteContentItem(collection, docId, label)
          },
          onDismiss = { inspectedTravelerUid = null },
        )
      }
    }
  }
}

@Composable
private fun AdminObsidianSidebar(
  visibleTabs: List<AdminTabItem>,
  selectedSection: AdminSectionKey,
  actorRole: AdminRole,
  openReportBadge: Int,
  maintenanceActive: Boolean,
  onSelectTab: (AdminSectionKey) -> Unit,
  onBack: () -> Unit,
) {
  val logoBitmap = rememberSampledDrawableBitmap(resId = R.drawable.traom_brand_logo, targetMaxDimPx = 192)
  val roleAccent = roleAccentColor(actorRole)

  Column(
    modifier =
      Modifier.width(220.dp)
        .fillMaxHeight()
        .background(
          Brush.verticalGradient(
            colors = listOf(com.example.ui.theme.TraomSurfaceCardAlt, com.example.ui.theme.TraomSurfaceInset)
          )
        )
        .padding(horizontal = 12.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Brand Header
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (logoBitmap != null) {
        Image(
          bitmap = logoBitmap,
          contentDescription = "TRAOM Logo",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .border(1.dp, TraomGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.AdminPanelSettings,
          contentDescription = "TRAOM Logo",
          tint = TraomGold,
          modifier = Modifier.size(30.dp),
        )
      }
      Column {
        Text(
          text = "TRAOM",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp),
          color = TraomGold,
        )
        Text(
          text = actorRole.shortTag.ifBlank { "COMMAND" },
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.1.sp),
          color = roleAccent.copy(alpha = 0.9f),
          maxLines = 1,
        )
      }
    }

    HorizontalDivider(color = TraomBorder.copy(alpha = 0.55f), modifier = Modifier.padding(vertical = 4.dp))

    Column(
      modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      visibleTabs.forEachIndexed { idx, tab ->
        val selected = tab.key == selectedSection
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (selected) TraomGold.copy(alpha = 0.16f) else Color.Transparent,
          border = if (selected) BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)) else null,
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { onSelectTab(tab.key) }
              .testTag("admin_tab_$idx"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = tab.icon,
              contentDescription = tab.title,
              tint = if (selected) TraomGold else TraomTextSecondary,
              modifier = Modifier.size(19.dp),
            )
            Text(
              text = tab.title,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
              color = if (selected) TraomGold else TraomTextPrimary.copy(alpha = 0.85f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            if (tab.badgeText != null) {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = TraomGold,
              ) {
                Text(
                  text = tab.badgeText,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
                  color = TraomOnGold,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            if (tab.key == AdminSectionKey.MODERATION && openReportBadge > 0) {
              Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ShellCrimson))
            }
            if (tab.key == AdminSectionKey.FEATURES) {
              Box(
                modifier =
                  Modifier.size(8.dp)
                    .clip(CircleShape)
                    .background(if (maintenanceActive) ShellCrimson else ShellEmerald)
              )
            }
          }
        }
      }
    }

    HorizontalDivider(color = TraomBorder.copy(alpha = 0.45f))

    Surface(
      onClick = onBack,
      shape = RoundedCornerShape(12.dp),
      color = TraomSurfaceElevated.copy(alpha = 0.55f),
      border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.65f)),
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_back_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Exit Command Center",
          tint = TraomTextPrimary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Exit Admin",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = TraomTextPrimary,
        )
      }
    }
  }
}

@Composable
private fun AdminExecutiveHeader(
  actorRole: AdminRole,
  roleAccent: Color,
  isWideLayout: Boolean,
  isRefreshing: Boolean,
  openReportBadge: Int,
  searchQuery: String,
  showMobileSearch: Boolean,
  onSearchChange: (String) -> Unit,
  onToggleMobileSearch: () -> Unit,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onExportReport: () -> Unit,
  onBellClick: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f),
      ) {
        if (!isWideLayout) {
          IconButton(
            onClick = onBack,
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .background(TraomLiquidPillFill)
                .border(1.dp, TraomBorder, CircleShape)
                .testTag("admin_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back",
              tint = TraomTextPrimary,
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Welcome back, ${actorRole.displayName}!",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = TraomGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${actorRole.shortTag.ifBlank { "ADMIN" }} • Live TRAOM Command Center",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
            color = roleAccent.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (isWideLayout) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search travelers...", fontSize = 12.sp, color = TraomTextSecondary) },
            leadingIcon = {
              Icon(Icons.Rounded.Search, contentDescription = "Search", tint = TraomGold, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TraomTextSecondary, modifier = Modifier.size(16.dp))
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = adminTextFieldColors(),
            modifier = Modifier.width(230.dp).testTag("admin_header_search_input"),
          )
        } else {
          IconButton(
            onClick = onToggleMobileSearch,
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .background(if (showMobileSearch) TraomGoldSoft else TraomLiquidPillFill)
                .border(1.dp, if (showMobileSearch) TraomGold else TraomBorder, CircleShape)
                .testTag("admin_mobile_search_toggle"),
          ) {
            Icon(
              imageVector = if (showMobileSearch) Icons.Rounded.Close else Icons.Rounded.Search,
              contentDescription = "Search users",
              tint = TraomGold,
            )
          }
        }

        // Notification Bell with Red Unread Dot
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
          IconButton(
            onClick = onBellClick,
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .background(TraomLiquidPillFill)
                .border(1.dp, TraomBorder, CircleShape)
                .testTag("admin_notifications_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Notifications,
              contentDescription = "Safety alerts",
              tint = if (openReportBadge > 0) TraomGold else TraomTextSecondary,
            )
          }
          if (openReportBadge > 0) {
            Box(
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .padding(top = 10.dp, end = 10.dp)
                  .size(9.dp)
                  .clip(CircleShape)
                  .background(ShellCrimson)
            )
          }
        }

        IconButton(
          onClick = onRefresh,
          enabled = !isRefreshing,
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(TraomLiquidPillFill)
              .border(1.dp, TraomBorder, CircleShape)
              .testTag("admin_refresh_button"),
        ) {
          if (isRefreshing) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = TraomGold, strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh Live Telemetry",
              tint = TraomGold,
            )
          }
        }

        IconButton(
          onClick = onExportReport,
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(TraomGoldSoft)
              .border(1.dp, TraomGold.copy(alpha = 0.55f), CircleShape)
              .testTag("admin_export_report_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = "Export Health Report",
            tint = TraomGold,
          )
        }
      }
    }

    if (!isWideLayout && showMobileSearch) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search travelers by name, ID or status...", fontSize = 12.sp, color = TraomTextSecondary) },
        leadingIcon = {
          Icon(Icons.Rounded.Search, contentDescription = "Search", tint = TraomGold, modifier = Modifier.size(18.dp))
        },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchChange("") }) {
              Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TraomTextSecondary, modifier = Modifier.size(16.dp))
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = adminTextFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("admin_header_search_input"),
      )
    }
  }
}

@Composable
private fun AdminMobilePillNav(
  visibleTabs: List<AdminTabItem>,
  selectedSection: AdminSectionKey,
  openReportBadge: Int,
  maintenanceActive: Boolean,
  onSelectTab: (AdminSectionKey) -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 14.dp, vertical = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    visibleTabs.forEachIndexed { idx, tab ->
      val selected = tab.key == selectedSection
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) TraomGold else TraomSurface,
        border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder.copy(alpha = 0.85f)),
        modifier =
          Modifier.heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable { onSelectTab(tab.key) }
            .testTag("admin_tab_$idx"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
          Icon(
            imageVector = tab.icon,
            contentDescription = tab.title,
            tint = if (selected) TraomOnGold else TraomGold,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = tab.shortTitle,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) TraomOnGold else TraomTextPrimary,
            maxLines = 1,
          )
          if (tab.badgeText != null && !selected) {
            Surface(shape = RoundedCornerShape(999.dp), color = TraomGoldSoft) {
              Text(
                text = tab.badgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
                color = TraomGold,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
              )
            }
          }
          if (tab.key == AdminSectionKey.MODERATION && openReportBadge > 0) {
            Box(
              modifier =
                Modifier.size(7.dp)
                  .clip(CircleShape)
                  .background(if (selected) TraomOnGold else ShellCrimson)
            )
          }
          if (tab.key == AdminSectionKey.FEATURES) {
            Box(
              modifier =
                Modifier.size(7.dp)
                  .clip(CircleShape)
                  .background(if (selected) TraomOnGold else if (maintenanceActive) ShellCrimson else ShellEmerald)
            )
          }
        }
      }
    }
  }
}
