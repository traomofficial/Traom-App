package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminAuditLogEntry
import com.example.data.model.AdminRole
import com.example.data.model.AdminRuntimeControls
import com.example.data.model.AdminTeamMember
import com.example.data.model.AdminTelemetrySnapshot
import com.example.data.model.ContentSafetyReport
import com.example.data.model.DataStorePolicyConfig
import com.example.data.repository.AdminCommandRepository
import com.example.data.repository.formatAdminBytes
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminCommandViewModel(
  private val repository: AdminCommandRepository,
  val actorRole: AdminRole,
) : ViewModel() {

  val dataStorePolicy: StateFlow<DataStorePolicyConfig> =
    repository
      .observeDataStorePolicy()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DataStorePolicyConfig())

  val runtimeControls: StateFlow<AdminRuntimeControls> =
    repository
      .observeRuntimeControls()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminRuntimeControls())

  val contentReports: StateFlow<List<ContentSafetyReport>> =
    repository
      .observeContentReports(actorRole)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val auditLogs: StateFlow<List<AdminAuditLogEntry>> =
    repository
      .observeAuditLogs(actorRole)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val teamMembers: StateFlow<List<AdminTeamMember>> =
    repository
      .observeTeamMembers(actorRole)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  private val _telemetry = MutableStateFlow(AdminTelemetrySnapshot())
  val telemetry: StateFlow<AdminTelemetrySnapshot> = _telemetry.asStateFlow()

  private val _isRefreshing = MutableStateFlow(true)
  val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

  private val _isSweeping = MutableStateFlow(false)
  val isSweeping: StateFlow<Boolean> = _isSweeping.asStateFlow()

  private val _isSavingPolicy = MutableStateFlow(false)
  val isSavingPolicy: StateFlow<Boolean> = _isSavingPolicy.asStateFlow()

  private val _isSavingControls = MutableStateFlow(false)
  val isSavingControls: StateFlow<Boolean> = _isSavingControls.asStateFlow()

  private val _isSavingTeam = MutableStateFlow(false)
  val isSavingTeam: StateFlow<Boolean> = _isSavingTeam.asStateFlow()

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
  val events: SharedFlow<String> = _events.asSharedFlow()

  init {
    refreshTelemetry(silent = false)
  }

  fun refreshTelemetry(silent: Boolean = false) {
    viewModelScope.launch {
      _isRefreshing.value = true
      repository
        .fetchLiveTelemetry(actorRole)
        .onSuccess { snapshot ->
          _telemetry.value = snapshot
          if (!silent) {
            _events.tryEmit("Live telemetry synced")
          }
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not sync live telemetry")
        }
      _isRefreshing.value = false
    }
  }

  fun saveDataStorePolicy(policy: DataStorePolicyConfig) {
    viewModelScope.launch {
      _isSavingPolicy.value = true
      repository
        .saveDataStorePolicy(policy, actorRole)
        .onSuccess {
          _events.tryEmit("Data Store Policy ${policy.policyVersion} saved & synced")
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not save Data Store Policy")
        }
      _isSavingPolicy.value = false
    }
  }

  fun saveRuntimeControls(controls: AdminRuntimeControls) {
    viewModelScope.launch {
      _isSavingControls.value = true
      repository
        .saveRuntimeControls(controls, actorRole)
        .onSuccess {
          _events.tryEmit("Runtime controls saved live")
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not save runtime controls")
        }
      _isSavingControls.value = false
    }
  }

  fun quickToggleFeature(
    controls: AdminRuntimeControls,
    statusMessage: String,
  ) {
    if (_isSavingControls.value) return
    viewModelScope.launch {
      _isSavingControls.value = true
      repository
        .saveRuntimeControls(controls, actorRole)
        .onSuccess {
          _events.tryEmit(statusMessage)
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not update feature switch")
        }
      _isSavingControls.value = false
    }
  }

  fun runExpiredDataSweep() {
    if (_isSweeping.value) return
    viewModelScope.launch {
      _isSweeping.value = true
      repository
        .runExpiredDataSweep(actorRole)
        .onSuccess { res ->
          if (res.totalDeleted == 0) {
            _events.tryEmit("Database already spotless — no expired data found")
          } else {
            _events.tryEmit(
              "Swept ${res.totalDeleted} stale items • Reclaimed ${formatAdminBytes(res.reclaimedBytes)}"
            )
            refreshTelemetry(silent = true)
          }
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not complete database sweep")
        }
      _isSweeping.value = false
    }
  }

  fun updateReportStatus(reportId: String, status: String) {
    viewModelScope.launch {
      repository
        .updateReportStatus(reportId, status, actorRole)
        .onSuccess {
          _events.tryEmit("Report marked as ${status.replaceFirstChar { it.uppercase() }}")
          refreshTelemetry(silent = true)
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not update report")
        }
    }
  }

  fun deleteReport(reportId: String) {
    viewModelScope.launch {
      repository
        .deleteReport(reportId, actorRole)
        .onSuccess {
          _events.tryEmit("Safety report removed")
          refreshTelemetry(silent = true)
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not remove report")
        }
    }
  }

  fun removeReportedContentAndResolve(report: ContentSafetyReport) {
    viewModelScope.launch {
      repository
        .removeReportedContentAndResolve(report, actorRole)
        .onSuccess {
          _events.tryEmit("Reported content removed & ticket resolved")
          refreshTelemetry(silent = true)
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not remove reported content")
        }
    }
  }

  fun deleteContentItem(collection: String, docId: String, label: String) {
    viewModelScope.launch {
      repository
        .deleteContentItem(collection, docId, label, actorRole)
        .onSuccess {
          _events.tryEmit("Removed \"$label\" & updated storage telemetry")
          refreshTelemetry(silent = true)
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not remove item")
        }
    }
  }

  fun recordReleaseAudit(versionName: String, forceUpdate: Boolean) {
    viewModelScope.launch {
      repository.recordReleaseAudit(versionName, forceUpdate, actorRole)
    }
  }

  fun clearAuditLogs() {
    viewModelScope.launch {
      repository
        .clearAuditLogs()
        .onSuccess { count ->
          _events.tryEmit(if (count > 0) "Cleared $count audit log entries" else "Audit log is already empty")
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not clear audit logs")
        }
    }
  }

  // --- Super Owner Team Access Manager Actions ---

  fun addOrUpdateTeamMember(
    email: String,
    displayName: String,
    role: AdminRole,
    note: String,
    onSuccess: () -> Unit = {},
  ) {
    if (_isSavingTeam.value) return
    viewModelScope.launch {
      _isSavingTeam.value = true
      repository
        .upsertTeamMember(email, displayName, role, note)
        .onSuccess {
          _events.tryEmit("${displayName.ifBlank { email.trim() }} granted ${role.displayName} access")
          onSuccess()
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not save team member")
        }
      _isSavingTeam.value = false
    }
  }

  fun updateTeamMemberRole(member: AdminTeamMember, newRole: AdminRole) {
    viewModelScope.launch {
      repository
        .updateTeamMemberRole(member.email, member.displayName, newRole)
        .onSuccess {
          _events.tryEmit("${member.displayName.ifBlank { member.email }} updated to ${newRole.displayName}")
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not update role")
        }
    }
  }

  fun toggleTeamMemberActive(member: AdminTeamMember) {
    val nextActive = !member.active
    viewModelScope.launch {
      repository
        .toggleTeamMemberActive(member.email, member.displayName, nextActive)
        .onSuccess {
          _events.tryEmit(
            if (nextActive) {
              "${member.displayName.ifBlank { member.email }} access resumed"
            } else {
              "${member.displayName.ifBlank { member.email }} access paused immediately"
            }
          )
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not update member status")
        }
    }
  }

  fun removeTeamMember(member: AdminTeamMember) {
    viewModelScope.launch {
      repository
        .removeTeamMember(member.email, member.displayName)
        .onSuccess {
          _events.tryEmit("Removed ${member.displayName.ifBlank { member.email }} from Admin Team")
        }
        .onFailure { error ->
          _events.tryEmit(error.message ?: "Could not remove team member")
        }
    }
  }
}
