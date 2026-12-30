package com.example.data.repository

import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.APP_OWNER_PUBLIC_ALIAS
import com.example.data.model.ActivationFunnelStats
import com.example.data.model.AdminAuditLogEntry
import com.example.data.model.AdminContentSnippet
import com.example.data.model.AdminRole
import com.example.data.model.AdminRuntimeControls
import com.example.data.model.AdminSweepPreview
import com.example.data.model.AdminSweepResult
import com.example.data.model.AdminTeamMember
import com.example.data.model.AdminTelemetrySnapshot
import com.example.data.model.CollectionFootprint
import com.example.data.model.ContentSafetyReport
import com.example.data.model.DEFAULT_DATA_POLICY_VERSION
import com.example.data.model.DEFAULT_DATA_STORE_POLICY_SUMMARY
import com.example.data.model.DailyTrafficBucket
import com.example.data.model.DataStorePolicyConfig
import com.example.data.model.DestinationTrendStat
import com.example.data.model.HeaviestItemStat
import com.example.data.model.LivePulseEvent
import com.example.data.model.PowerTravelerStat
import com.example.data.model.TravelerBadge
import com.example.data.model.isAppOwnerEmail
import com.example.data.model.isCurrentlyActive
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val TEAM_EMAIL_REGEX = Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$")

class AdminCommandRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth,
) {
  companion object {
    fun normalizeTeamEmail(raw: String?): String = raw?.trim()?.lowercase(Locale.US).orEmpty()

    fun isValidTeamEmail(email: String): Boolean =
      email.length in 5..120 && TEAM_EMAIL_REGEX.matches(email)

    fun observeMyAdminRole(
      db: FirebaseFirestore,
      email: String?,
    ): Flow<AdminRole> {
      val normalized = normalizeTeamEmail(email)
      if (isAppOwnerEmail(normalized)) {
        return flowOf(AdminRole.OWNER)
      }
      if (!isValidTeamEmail(normalized)) {
        return flowOf(AdminRole.NONE)
      }
      return db.collection("admin_team_members")
        .document(normalized)
        .snapshots()
        .map { snap ->
          if (!snap.exists()) {
            AdminRole.NONE
          } else {
            val member =
              snap.toObject(AdminTeamMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (member != null && member.active) member.parsedRole else AdminRole.NONE
          }
        }
        .flowOn(Dispatchers.IO)
        .catch { error ->
          if (error is CancellationException) throw error
          emit(AdminRole.NONE)
        }
    }
  }

  private fun requireSuperOwnerUid(): String {
    val user = auth.currentUser ?: throw IllegalStateException("Please sign in first.")
    if (!isAppOwnerEmail(user.email)) {
      throw SecurityException("Super Owner access required for this action.")
    }
    return user.uid
  }

  private fun requireSignedInEmail(): String {
    val user = auth.currentUser ?: throw IllegalStateException("Please sign in first.")
    val email = normalizeTeamEmail(user.email)
    if (email.isBlank()) throw SecurityException("Verified Google account email is required.")
    return email
  }

  private fun currentActorAlias(role: AdminRole): String {
    val user = auth.currentUser
    if (role == AdminRole.OWNER || isAppOwnerEmail(user?.email)) {
      return APP_OWNER_PUBLIC_ALIAS
    }
    val rawName =
      user?.displayName?.trim().orEmpty()
        .ifBlank { user?.email?.substringBefore("@")?.trim().orEmpty() }
        .ifBlank { "Team" }
    return "$rawName (${role.shortTag})".take(80)
  }

  private fun requireRoleCapability(role: AdminRole, check: (AdminRole) -> Boolean, message: String) {
    requireSignedInEmail()
    if (!check(role)) {
      throw SecurityException(message)
    }
  }

  fun observeDataStorePolicy(): Flow<DataStorePolicyConfig> {
    val path = "app_config/data_policy"
    return db.collection("app_config")
      .document("data_policy")
      .snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(DataStorePolicyConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: DataStorePolicyConfig()
        } else {
          DataStorePolicyConfig()
        }
      }
      .flowOn(Dispatchers.IO)
      .catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError(error, OperationType.GET, path, auth)
        emit(DataStorePolicyConfig())
      }
  }

  suspend fun saveDataStorePolicy(
    policy: DataStorePolicyConfig,
    actorRole: AdminRole = AdminRole.OWNER,
  ): Result<Unit> = runCatching {
    requireRoleCapability(actorRole, { it.canManageControls }, "Owner or Co-Admin access required to update Data Policy.")
    val safeVersion = policy.policyVersion.trim().ifBlank { DEFAULT_DATA_POLICY_VERSION }.take(40)
    val safeMaxDocMb = (Math.round(policy.maxProfileDocSizeMb.coerceIn(0.5, 10.0) * 10.0) / 10.0)
    val safeMaxDocs = policy.maxDocsPerProfile.coerceIn(1, 50)
    val safeStoryHours = policy.storyRetentionHours.coerceIn(6, 168)
    val safePostHours = policy.communityPostRetentionHours.coerceIn(6, 720)
    val safeWarnMb = policy.storageWarningThresholdMb.coerceIn(50, 10240)
    val safeSummary = policy.policySummary.trim().ifBlank { DEFAULT_DATA_STORE_POLICY_SUMMARY }.take(1200)
    val actorAlias = currentActorAlias(actorRole)

    val docRef = db.collection("app_config").document("data_policy")
    val payload =
      mapOf(
        "policyVersion" to safeVersion,
        "maxProfileDocSizeMb" to safeMaxDocMb,
        "maxDocsPerProfile" to safeMaxDocs,
        "storyRetentionHours" to safeStoryHours,
        "communityPostRetentionHours" to safePostHours,
        "storageWarningThresholdMb" to safeWarnMb,
        "autoCleanExpiredMedia" to policy.autoCleanExpiredMedia,
        "enforceStrictCompression" to policy.enforceStrictCompression,
        "policySummary" to safeSummary,
        "updatedBy" to actorAlias,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      docRef.set(payload).await()
      recordAuditLogInternal(
        actionType = "DATA_POLICY",
        title = "Data Store Policy $safeVersion saved",
        details = "Doc cap ${safeMaxDocMb}MB × $safeMaxDocs, Stories ${safeStoryHours}h, Alert ${safeWarnMb}MB",
        actorAlias = actorAlias,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
      throw e
    }
  }

  fun observeRuntimeControls(): Flow<AdminRuntimeControls> {
    val path = "app_config/admin_controls"
    return db.collection("app_config")
      .document("admin_controls")
      .snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(AdminRuntimeControls::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: AdminRuntimeControls()
        } else {
          AdminRuntimeControls()
        }
      }
      .flowOn(Dispatchers.IO)
      .catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError(error, OperationType.GET, path, auth)
        emit(AdminRuntimeControls())
      }
  }

  suspend fun saveRuntimeControls(
    controls: AdminRuntimeControls,
    actorRole: AdminRole = AdminRole.OWNER,
  ): Result<Unit> = runCatching {
    requireRoleCapability(actorRole, { it.canManageControls }, "Owner or Co-Admin access required to update Runtime Controls.")
    val allowedLevels = setOf("info", "feature", "warning", "promo")
    val safeLevel = controls.broadcastLevel.lowercase(Locale.US).takeIf { it in allowedLevels } ?: "info"
    val safeMaintMsg = controls.maintenanceMessage.trim().take(300)
    val safeBroadcastTitle = controls.broadcastTitle.trim().take(80)
    val safeBroadcastMsg = controls.broadcastMessage.trim().take(280)
    val actorAlias = currentActorAlias(actorRole)

    val docRef = db.collection("app_config").document("admin_controls")
    val payload =
      mapOf(
        "maintenanceMode" to controls.maintenanceMode,
        "maintenanceMessage" to safeMaintMsg,
        "storiesEnabled" to controls.storiesEnabled,
        "communityLoungeEnabled" to controls.communityLoungeEnabled,
        "directChatEnabled" to controls.directChatEnabled,
        "newTripsEnabled" to controls.newTripsEnabled,
        "broadcastEnabled" to controls.broadcastEnabled,
        "broadcastLevel" to safeLevel,
        "broadcastTitle" to safeBroadcastTitle,
        "broadcastMessage" to safeBroadcastMsg,
        "updatedBy" to actorAlias,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    try {
      docRef.set(payload).await()
      val flags =
        buildList {
          if (controls.maintenanceMode) add("Maintenance ON")
          if (controls.broadcastEnabled) add("Broadcast ON ($safeLevel)")
          if (!controls.storiesEnabled) add("Stories OFF")
          if (!controls.communityLoungeEnabled) add("Lounge OFF")
          if (!controls.directChatEnabled) add("DMs OFF")
          if (!controls.newTripsEnabled) add("New Trips OFF")
        }.ifEmpty { listOf("All systems nominal & active") }.joinToString(" • ")
      recordAuditLogInternal(
        actionType = "RUNTIME_CONTROL",
        title = "Runtime controls updated",
        details = flags.take(300),
        actorAlias = actorAlias,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
      throw e
    }
  }

  fun observeContentReports(role: AdminRole = AdminRole.OWNER): Flow<List<ContentSafetyReport>> {
    if (!role.canModerate) return flowOf(emptyList())
    val path = "content_reports"
    return db.collection("content_reports")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(100)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          doc.toObject(ContentSafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      }
      .flowOn(Dispatchers.IO)
      .catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError(error, OperationType.LIST, path, auth)
        emit(emptyList())
      }
  }

  suspend fun updateReportStatus(
    reportId: String,
    newStatus: String,
    actorRole: AdminRole = AdminRole.OWNER,
  ): Result<Unit> = runCatching {
    requireRoleCapability(actorRole, { it.canModerate }, "Moderator or higher access required.")
    require(newStatus in setOf("open", "reviewed", "resolved")) { "Invalid report status" }
    val docRef = db.collection("content_reports").document(reportId)
    try {
      docRef.update("status", newStatus).await()
      recordAuditLogInternal(
        actionType = "REPORT_MODERATED",
        title = "Report marked ${newStatus.replaceFirstChar { it.uppercase() }}",
        details = "Report ID: ${reportId.take(24)}",
        actorAlias = currentActorAlias(actorRole),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun deleteReport(
    reportId: String,
    actorRole: AdminRole = AdminRole.OWNER,
  ): Result<Unit> = runCatching {
    requireRoleCapability(actorRole, { it.canModerate }, "Moderator or higher access required.")
    val docRef = db.collection("content_reports").document(reportId)
    try {
      docRef.delete().await()
      recordAuditLogInternal(
        actionType = "REPORT_MODERATED",
        title = "Safety report removed",
        details = "Deleted report ${reportId.take(24)}",
        actorAlias = currentActorAlias(actorRole),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
      throw e
    }
  }

  suspend fun removeReportedContentAndResolve(
    report: ContentSafetyReport,
    actorRole: AdminRole = AdminRole.OWNER,
  ): Result<Unit> = runCatching {
    requireRoleCapability(actorRole, { it.canModerate }, "Moderator or higher access required.")
    val targetId = report.targetId.trim()
    require(targetId.isNotEmpty()) { "Missing reported target ID" }
    try {
      when (report.targetType) {
        "community_post" -> {
          db.collection("community_posts").document(targetId).delete().await()
        }
        "travel_story", "story" -> {
          deleteStoryWithChunks(targetId)
        }
        else -> {
          // User reports cannot delete user accounts directly; resolve after review
        }
      }
      if (report.id.isNotBlank()) {
        db.collection("content_reports").document(report.id).update("status", "resolved").await()
      }
      recordAuditLogInternal(
        actionType = "CONTENT_REMOVED",
        title = "Moderated ${report.targetType.replace('_', ' ')}",
        details = "Removed target by ${report.targetAuthorName.ifBlank { "Traveler" }} (${report.reason})".take(300),
        actorAlias = currentActorAlias(actorRole),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "content_reports/${report.id}", auth)
      throw e
    }
  }

  fun observeAuditLogs(role: AdminRole = AdminRole.OWNER): Flow<List<AdminAuditLogEntry>> {
    if (!role.canManageControls) return flowOf(emptyList())
    val path = "admin_audit_logs"
    return db.collection("admin_audit_logs")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(60)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          doc.toObject(AdminAuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      }
      .flowOn(Dispatchers.IO)
      .catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError(error, OperationType.LIST, path, auth)
        emit(emptyList())
      }
  }

  // --- Super-Owner-Only Team Access Manager ---

  fun observeTeamMembers(role: AdminRole): Flow<List<AdminTeamMember>> {
    if (!role.canManageTeam) return flowOf(emptyList())
    val path = "admin_team_members"
    return db.collection("admin_team_members")
      .orderBy("updatedAt", Query.Direction.DESCENDING)
      .limit(50)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          doc.toObject(AdminTeamMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      }
      .flowOn(Dispatchers.IO)
      .catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError(error, OperationType.LIST, path, auth)
        emit(emptyList())
      }
  }

  suspend fun upsertTeamMember(
    rawEmail: String,
    displayName: String,
    role: AdminRole,
    note: String,
  ): Result<Unit> = runCatching {
    requireSuperOwnerUid()
    val email = normalizeTeamEmail(rawEmail)
    require(isValidTeamEmail(email)) { "Enter a valid Gmail / email address." }
    require(!isAppOwnerEmail(email)) { "Super Owner already has full unrestricted access." }
    require(role in AdminRole.assignableTeamRoles) { "Select Co-Admin, Moderator, or Analyst role." }
    val safeName = displayName.trim().ifBlank { email.substringBefore("@") }.take(80)
    val safeNote = note.trim().take(160)

    val docRef = db.collection("admin_team_members").document(email)
    try {
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef
          .update(
            mapOf(
              "displayName" to safeName,
              "role" to role.code,
              "active" to true,
              "note" to safeNote,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
        recordAuditLogInternal(
          actionType = "TEAM_ACCESS",
          title = "Updated $safeName to ${role.displayName}",
          details = "$email • ${safeNote.ifBlank { "Access active" }}".take(300),
          actorAlias = APP_OWNER_PUBLIC_ALIAS,
        )
      } else {
        val payload =
          mutableMapOf<String, Any>(
            "email" to email,
            "displayName" to safeName,
            "role" to role.code,
            "active" to true,
            "addedBy" to APP_OWNER_PUBLIC_ALIAS,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (safeNote.isNotEmpty()) {
          payload["note"] = safeNote
        }
        docRef.set(payload).await()
        recordAuditLogInternal(
          actionType = "TEAM_ACCESS",
          title = "Added $safeName as ${role.displayName}",
          details = "$email • ${safeNote.ifBlank { role.description }}".take(300),
          actorAlias = APP_OWNER_PUBLIC_ALIAS,
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
      throw e
    }
  }

  suspend fun updateTeamMemberRole(
    email: String,
    displayName: String,
    newRole: AdminRole,
  ): Result<Unit> = runCatching {
    requireSuperOwnerUid()
    val safeEmail = normalizeTeamEmail(email)
    require(isValidTeamEmail(safeEmail)) { "Invalid team member email." }
    require(newRole in AdminRole.assignableTeamRoles) { "Invalid team role." }
    val docRef = db.collection("admin_team_members").document(safeEmail)
    try {
      docRef
        .update(
          mapOf(
            "role" to newRole.code,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      recordAuditLogInternal(
        actionType = "TEAM_ACCESS",
        title = "Changed ${displayName.ifBlank { safeEmail }} to ${newRole.displayName}",
        details = "$safeEmail role set to ${newRole.code}".take(300),
        actorAlias = APP_OWNER_PUBLIC_ALIAS,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun toggleTeamMemberActive(
    email: String,
    displayName: String,
    active: Boolean,
  ): Result<Unit> = runCatching {
    requireSuperOwnerUid()
    val safeEmail = normalizeTeamEmail(email)
    require(isValidTeamEmail(safeEmail)) { "Invalid team member email." }
    val docRef = db.collection("admin_team_members").document(safeEmail)
    try {
      docRef
        .update(
          mapOf(
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      recordAuditLogInternal(
        actionType = "TEAM_ACCESS",
        title = if (active) "Resumed ${displayName.ifBlank { safeEmail }}" else "Paused ${displayName.ifBlank { safeEmail }}",
        details = "$safeEmail access ${if (active) "reactivated" else "paused immediately"}".take(300),
        actorAlias = APP_OWNER_PUBLIC_ALIAS,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
      throw e
    }
  }

  suspend fun removeTeamMember(
    email: String,
    displayName: String,
  ): Result<Unit> = runCatching {
    requireSuperOwnerUid()
    val safeEmail = normalizeTeamEmail(email)
    require(isValidTeamEmail(safeEmail)) { "Invalid team member email." }
    val docRef = db.collection("admin_team_members").document(safeEmail)
    try {
      docRef.delete().await()
      recordAuditLogInternal(
        actionType = "TEAM_ACCESS",
        title = "Removed ${displayName.ifBlank { safeEmail }} from Team",
        details = "Revoked Command Center access for $safeEmail".take(300),
        actorAlias = APP_OWNER_PUBLIC_ALIAS,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
      throw e
    }
  }

  suspend fun recordReleaseAudit(
    versionName: String,
    forceUpdate: Boolean,
    actorRole: AdminRole = AdminRole.OWNER,
  ): Result<Unit> = runCatching {
    requireRoleCapability(actorRole, { it.canManageControls }, "Owner or Co-Admin access required.")
    recordAuditLogInternal(
      actionType = "RELEASE_PUBLISHED",
      title = "Published TRAOM v$versionName",
      details = if (forceUpdate) "Mandatory update synced to app & website" else "Optional update synced to app & website",
      actorAlias = currentActorAlias(actorRole),
    )
  }

  suspend fun clearAuditLogs(): Result<Int> = runCatching {
    requireSuperOwnerUid()
    val snap = db.collection("admin_audit_logs").limit(200).get().await()
    if (snap.isEmpty) return@runCatching 0
    val batch = db.batch()
    snap.documents.forEach { batch.delete(it.reference) }
    batch.commit().await()
    snap.size()
  }

  suspend fun fetchLiveTelemetry(actorRole: AdminRole = AdminRole.OWNER): Result<AdminTelemetrySnapshot> = runCatching {
    requireRoleCapability(actorRole, { it.hasPanelAccess }, "Admin Team access required for Command Center.")
    val nowMs = System.currentTimeMillis()
    val onlineCutoffMs = nowMs - 5 * 60 * 1000L
    val day24hCutoffMs = nowMs - 24 * 60 * 60 * 1000L
    val day7dCutoffMs = nowMs - 7L * 24 * 60 * 60 * 1000L

    coroutineScope {
      val travelersDef = async {
        runCatching { db.collection("travelers").limit(500).get().await() }.getOrNull()
      }
      val tripsDef = async {
        runCatching { db.collection("trips").limit(500).get().await() }.getOrNull()
      }
      val storiesDef = async {
        runCatching {
          db.collection("travel_stories").whereEqualTo("visibility", "public").limit(400).get().await()
        }.getOrNull()
      }
      val postsDef = async {
        runCatching {
          db.collection("community_posts").whereEqualTo("visibility", "public").limit(400).get().await()
        }.getOrNull()
      }
      val feedbackDef = async {
        runCatching {
          db.collection("feedback").whereEqualTo("visibility", "public").limit(300).get().await()
        }.getOrNull()
      }
      val reportsDef = async {
        if (actorRole.canModerate) {
          runCatching { db.collection("content_reports").limit(200).get().await() }.getOrNull()
        } else {
          null
        }
      }

      val travelersSnap = travelersDef.await()
      val tripsSnap = tripsDef.await()
      val storiesSnap = storiesDef.await()
      val postsSnap = postsDef.await()
      val feedbackSnap = feedbackDef.await()
      val reportsSnap = reportsDef.await()

      val pulseEvents = mutableListOf<LivePulseEvent>()
      val allHeaviestCandidates = mutableListOf<HeaviestItemStat>()
      val tripCountByUid = mutableMapOf<String, Int>()
      val storyCountByUid = mutableMapOf<String, Int>()
      val postCountByUid = mutableMapOf<String, Int>()
      val reviewUids = mutableSetOf<String>()
      val reportsAgainstByUid = mutableMapOf<String, Int>()
      val contentByUid = mutableMapOf<String, MutableList<AdminContentSnippet>>()

      // 1. Travelers telemetry
      val travelerDocs = travelersSnap?.documents.orEmpty()
      var travelersBytes = 0L
      var onlineNow = 0
      var active24h = 0
      var active7d = 0
      var hiddenTravelers = 0
      val travelerBadges = mutableListOf<TravelerBadge>()
      val travelerActivityTimestamps = mutableListOf<Long>()

      travelerDocs.forEach { doc ->
        val bytes = estimateDocumentBytes(doc)
        travelersBytes += bytes
        val badge = doc.toObject(TravelerBadge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (badge != null) {
          travelerBadges += badge
          if (!badge.discoverable) hiddenTravelers++
          val lastMs = badge.lastActiveAt?.toDate()?.time ?: badge.updatedAt?.toDate()?.time ?: 0L
          if (badge.isOnline && lastMs >= onlineCutoffMs) onlineNow++
          if (lastMs >= day24hCutoffMs) active24h++
          if (lastMs >= day7dCutoffMs) active7d++
          if (lastMs > 0L) travelerActivityTimestamps += lastMs
          if (bytes >= 10_000L) {
            allHeaviestCandidates +=
              HeaviestItemStat(
                id = doc.id,
                collection = "travelers",
                label = "${badge.name.ifBlank { "Traveler" }} (Profile Media)",
                subtitle = badge.traomId.ifBlank { "Traveler badge" },
                estimatedBytes = bytes,
                canDelete = false,
              )
          }
          val createdMs = badge.createdAt?.toDate()?.time ?: 0L
          if (createdMs >= day7dCutoffMs) {
            pulseEvents +=
              LivePulseEvent(
                id = "trv_${badge.uid}",
                category = "TRAVELER",
                title = "${badge.name.ifBlank { "New Traveler" }} joined TRAOM",
                subtitle = badge.status.ifBlank { "Exploring new horizons" },
                timestampMillis = createdMs,
              )
          }
        }
      }

      val stickiness = if (active7d > 0) ((active24h * 100) / active7d).coerceIn(0, 100) else 0

      // 2. Trips telemetry + Top Destinations
      val tripDocs = tripsSnap?.documents.orEmpty()
      var tripsBytes = 0L
      var activeTrips = 0
      var completedTrips = 0
      var totalSeats = 0
      val tripCreatedTimestamps = mutableListOf<Long>()
      val destStatsMap = linkedMapOf<String, Triple<Int, Int, Int>>() // total, active, members

      tripDocs.forEach { doc ->
        val bytes = estimateDocumentBytes(doc)
        tripsBytes += bytes
        val data = doc.data.orEmpty()
        val status = (data["status"] as? String).orEmpty()
        val isActive = status != "completed"
        if (isActive) activeTrips++ else completedTrips++
        val memberList = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val members = memberList.size.coerceAtLeast(1)
        totalSeats += members
        memberList.forEach { memberUid ->
          tripCountByUid[memberUid] = (tripCountByUid[memberUid] ?: 0) + 1
        }
        val rawDest = (data["destination"] as? String)?.trim().orEmpty()
        val tripName = (data["name"] as? String)?.ifBlank { "Group Trip" } ?: "Group Trip"
        if (bytes >= 8_000L) {
          allHeaviestCandidates +=
            HeaviestItemStat(
              id = doc.id,
              collection = "trips",
              label = tripName,
              subtitle = "${rawDest.ifBlank { "Trip" }} • $members crew",
              estimatedBytes = bytes,
              canDelete = false,
            )
        }
        if (rawDest.isNotEmpty()) {
          val normalizedKey = rawDest.split(",").firstOrNull()?.trim().orEmpty().ifBlank { rawDest }
          val prev = destStatsMap[normalizedKey] ?: Triple(0, 0, 0)
          destStatsMap[normalizedKey] = Triple(prev.first + 1, prev.second + if (isActive) 1 else 0, prev.third + members)
        }
        val createdMs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
        if (createdMs > 0L) {
          tripCreatedTimestamps += createdMs
          pulseEvents +=
            LivePulseEvent(
              id = "trip_${doc.id}",
              category = "TRIP",
              title = tripName,
              subtitle = "${rawDest.ifBlank { "Custom route" }} • $members crew",
              timestampMillis = createdMs,
            )
        }
      }

      val trendingDestinations =
        destStatsMap.entries
          .map { (dest, triple) ->
            DestinationTrendStat(
              destination = dest,
              tripsCount = triple.first,
              activeCount = triple.second,
              totalMembers = triple.third,
            )
          }
          .sortedWith(compareByDescending<DestinationTrendStat> { it.tripsCount }.thenByDescending { it.totalMembers })
          .take(6)

      // 3. Travel Stories telemetry
      val storyDocs = storiesSnap?.documents.orEmpty()
      var storiesBytes = 0L
      var activeStories = 0
      var expiredStories = 0
      var expiredStoriesBytes = 0L
      var videoStories = 0
      var totalViews = 0
      var totalLikes = 0
      val storyCreatedTimestamps = mutableListOf<Long>()

      storyDocs.forEach { doc ->
        val bytes = estimateDocumentBytes(doc)
        storiesBytes += bytes
        val data = doc.data.orEmpty()
        val createdMs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
        val expiresMs = (data["expiresAt"] as? Timestamp)?.toDate()?.time ?: (createdMs + 24 * 60 * 60 * 1000L)
        val isExpired = expiresMs in 1..nowMs
        if (isExpired) {
          expiredStories++
          expiredStoriesBytes += bytes
        } else {
          activeStories++
        }
        if ((data["mediaType"] as? String) == "video") videoStories++
        totalViews += (data["viewedByUids"] as? List<*>)?.size ?: 0
        totalLikes += (data["likedByUids"] as? List<*>)?.size ?: 0

        val authorId = (data["authorId"] as? String).orEmpty()
        val author = (data["authorName"] as? String)?.ifBlank { "Traveler" } ?: "Traveler"
        val location = (data["location"] as? String)?.ifBlank { "On the road" } ?: "On the road"
        val caption = (data["caption"] as? String).orEmpty()
        if (authorId.isNotBlank()) {
          storyCountByUid[authorId] = (storyCountByUid[authorId] ?: 0) + 1
          contentByUid.getOrPut(authorId) { mutableListOf() } +=
            AdminContentSnippet(
              id = doc.id,
              collection = "travel_stories",
              title = "Story • $location",
              subtitle = caption.ifBlank { if (isExpired) "Expired story" else "Live story" }.take(80),
              estimatedBytes = bytes,
              timestampMillis = createdMs,
            )
        }
        allHeaviestCandidates +=
          HeaviestItemStat(
            id = doc.id,
            collection = "travel_stories",
            label = "$author's Story ($location)",
            subtitle = if (isExpired) "Expired • Safe to remove" else "Live travel story",
            estimatedBytes = bytes,
            canDelete = true,
          )
        if (createdMs > 0L) {
          storyCreatedTimestamps += createdMs
          pulseEvents +=
            LivePulseEvent(
              id = "story_${doc.id}",
              category = "STORY",
              title = "$author shared a travel story",
              subtitle = location,
              timestampMillis = createdMs,
            )
        }
      }

      // 4. Community Lounge Posts telemetry
      val postDocs = postsSnap?.documents.orEmpty()
      var postsBytes = 0L
      var activePosts = 0
      var expiredPosts = 0
      var expiredPostsBytes = 0L
      val postCreatedTimestamps = mutableListOf<Long>()

      postDocs.forEach { doc ->
        val bytes = estimateDocumentBytes(doc)
        postsBytes += bytes
        val data = doc.data.orEmpty()
        val createdMs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
        val expiresMs = (data["expiresAt"] as? Timestamp)?.toDate()?.time ?: (createdMs + 24 * 60 * 60 * 1000L)
        val isExpired = expiresMs in 1..nowMs
        if (isExpired) {
          expiredPosts++
          expiredPostsBytes += bytes
        } else {
          activePosts++
        }
        val authorId = (data["authorId"] as? String).orEmpty()
        val author = (data["authorName"] as? String)?.ifBlank { "Traveler" } ?: "Traveler"
        val tag = (data["destinationTag"] as? String)?.ifBlank { "Lounge" } ?: "Lounge"
        val contentText = (data["content"] as? String).orEmpty()
        if (authorId.isNotBlank()) {
          postCountByUid[authorId] = (postCountByUid[authorId] ?: 0) + 1
          contentByUid.getOrPut(authorId) { mutableListOf() } +=
            AdminContentSnippet(
              id = doc.id,
              collection = "community_posts",
              title = "Lounge • #$tag",
              subtitle = contentText.take(80),
              estimatedBytes = bytes,
              timestampMillis = createdMs,
            )
        }
        allHeaviestCandidates +=
          HeaviestItemStat(
            id = doc.id,
            collection = "community_posts",
            label = "$author in #$tag",
            subtitle = contentText.take(60).ifBlank { "Lounge post" },
            estimatedBytes = bytes,
            canDelete = true,
          )
        if (createdMs > 0L) {
          postCreatedTimestamps += createdMs
          pulseEvents +=
            LivePulseEvent(
              id = "post_${doc.id}",
              category = "LOUNGE",
              title = "$author posted in #$tag",
              subtitle = contentText.take(70),
              timestampMillis = createdMs,
            )
        }
      }

      // 5. Feedback telemetry
      val feedbackDocs = feedbackSnap?.documents.orEmpty()
      var feedbackBytes = 0L
      var unrepliedCount = 0
      var ratingSum = 0
      val feedbackCreatedTimestamps = mutableListOf<Long>()

      feedbackDocs.forEach { doc ->
        feedbackBytes += estimateDocumentBytes(doc)
        val data = doc.data.orEmpty()
        val rating = (data["rating"] as? Number)?.toInt() ?: 5
        ratingSum += rating
        val reply = (data["ownerReply"] as? String).orEmpty()
        if (reply.isBlank()) unrepliedCount++
        val userId = (data["userId"] as? String).orEmpty()
        if (userId.isNotBlank()) reviewUids += userId
        val createdMs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
        if (createdMs > 0L) {
          feedbackCreatedTimestamps += createdMs
          val user = (data["userName"] as? String)?.ifBlank { "Traveler" } ?: "Traveler"
          pulseEvents +=
            LivePulseEvent(
              id = "fb_${doc.id}",
              category = "REVIEW",
              title = "$user left a ${rating}★ review",
              subtitle = (data["message"] as? String)?.take(70).orEmpty(),
              timestampMillis = createdMs,
            )
        }
      }
      val avgRating = if (feedbackDocs.isNotEmpty()) ratingSum.toDouble() / feedbackDocs.size else 0.0

      // 6. Content Safety Reports telemetry
      val reportDocs = reportsSnap?.documents.orEmpty()
      var reportsBytes = 0L
      var openReports = 0
      var reviewedReports = 0
      var resolvedReports = 0
      var resolvedReportsBytes = 0L

      reportDocs.forEach { doc ->
        val bytes = estimateDocumentBytes(doc)
        reportsBytes += bytes
        val data = doc.data.orEmpty()
        val targetAuthorUid = (data["targetAuthorUid"] as? String).orEmpty()
        if (targetAuthorUid.isNotBlank()) {
          reportsAgainstByUid[targetAuthorUid] = (reportsAgainstByUid[targetAuthorUid] ?: 0) + 1
        }
        when ((data["status"] as? String).orEmpty()) {
          "resolved" -> {
            resolvedReports++
            resolvedReportsBytes += bytes
          }
          "reviewed" -> reviewedReports++
          else -> openReports++
        }
        val createdMs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
        if (createdMs > 0L) {
          pulseEvents +=
            LivePulseEvent(
              id = "rep_${doc.id}",
              category = "SAFETY",
              title = "Safety report: ${(data["reason"] as? String).orEmpty().ifBlank { "Flagged item" }}",
              subtitle = "Target: ${(data["targetType"] as? String).orEmpty().replace('_', ' ')}",
              timestampMillis = createdMs,
            )
        }
      }

      // 7. Build Multi-Range Timelines (24h Hourly, 7-Day Daily, 30-Day Rolling) + 7d Growth %
      val hourlyBuckets =
        buildWindowBuckets(
          nowMs = nowMs,
          bucketCount = 6,
          bucketDurationMs = 4 * 60 * 60 * 1000L,
          labelFormatter = { idx, startMs ->
            if (idx == 5) "Now" else SimpleDateFormat("ha", Locale.US).format(Date(startMs)).lowercase(Locale.US)
          },
          tripTimes = tripCreatedTimestamps,
          storyTimes = storyCreatedTimestamps,
          postTimes = postCreatedTimestamps,
          reviewTimes = feedbackCreatedTimestamps,
          activeTravelerTimes = travelerActivityTimestamps,
        )
      val dailyBuckets =
        buildSevenDayBuckets(
          nowMs = nowMs,
          tripTimes = tripCreatedTimestamps,
          storyTimes = storyCreatedTimestamps,
          postTimes = postCreatedTimestamps,
          reviewTimes = feedbackCreatedTimestamps,
          activeTravelerTimes = travelerActivityTimestamps,
        )
      val monthlyBuckets =
        buildWindowBuckets(
          nowMs = nowMs,
          bucketCount = 6,
          bucketDurationMs = 5L * 24 * 60 * 60 * 1000L,
          labelFormatter = { idx, startMs ->
            if (idx == 5) "Now" else SimpleDateFormat("dd MMM", Locale.US).format(Date(startMs))
          },
          tripTimes = tripCreatedTimestamps,
          storyTimes = storyCreatedTimestamps,
          postTimes = postCreatedTimestamps,
          reviewTimes = feedbackCreatedTimestamps,
          activeTravelerTimes = travelerActivityTimestamps,
        )

      val allEventTimes = tripCreatedTimestamps + storyCreatedTimestamps + postCreatedTimestamps + feedbackCreatedTimestamps
      val prev7dStartMs = nowMs - 14L * 24 * 60 * 60 * 1000L
      val curr7dEvents = allEventTimes.count { it >= day7dCutoffMs }
      val prev7dEvents = allEventTimes.count { it in prev7dStartMs until day7dCutoffMs }
      val growthDelta7d: Int? =
        when {
          prev7dEvents > 0 -> (((curr7dEvents - prev7dEvents) * 100.0) / prev7dEvents).toInt().coerceIn(-99, 999)
          curr7dEvents > 0 -> 100
          else -> null
        }

      // 8. Power Travelers Leaderboard, Per-User Inspect Stats & Activation Funnel
      val travelerStatsMap =
        travelerBadges.associate { badge ->
          val uid = badge.uid.ifBlank { badge.id }
          uid to
            PowerTravelerStat(
              uid = uid,
              name = badge.name.ifBlank { "Traveler" },
              initials = badge.avatarInitials.ifBlank { "TR" }.take(2),
              traomId = badge.traomId,
              isOnline = badge.isCurrentlyActive(),
              tripsCount = tripCountByUid[uid] ?: 0,
              storiesCount = storyCountByUid[uid] ?: 0,
              postsCount = postCountByUid[uid] ?: 0,
              reportsAgainstCount = reportsAgainstByUid[uid] ?: 0,
            )
        }
      val powerTravelers =
        travelerStatsMap.values
          .filter { it.activityScore > 0 }
          .sortedWith(compareByDescending<PowerTravelerStat> { it.activityScore }.thenByDescending { it.tripsCount })
          .take(5)

      val travelerUidSet = travelerStatsMap.keys
      val funnel =
        ActivationFunnelStats(
          totalTravelers = travelerDocs.size,
          travelersWithTrips = tripCountByUid.keys.count { it in travelerUidSet },
          travelersWithStories = storyCountByUid.keys.count { it in travelerUidSet },
          travelersWithReviews = reviewUids.count { it in travelerUidSet },
        )

      val footprints =
        listOf(
          CollectionFootprint("stories", "Travel Stories", storyDocs.size, storiesBytes),
          CollectionFootprint("travelers", "Traveler Badges", travelerDocs.size, travelersBytes),
          CollectionFootprint("trips", "Group Trips", tripDocs.size, tripsBytes),
          CollectionFootprint("posts", "Community Lounge", postDocs.size, postsBytes),
          CollectionFootprint("feedback", "Public Reviews", feedbackDocs.size, feedbackBytes),
          CollectionFootprint("reports", "Safety Reports", reportDocs.size, reportsBytes),
        ).sortedByDescending { it.estimatedBytes }

      val totalBytes = footprints.sumOf { it.estimatedBytes }

      AdminTelemetrySnapshot(
        totalTravelers = travelerDocs.size,
        onlineNowCount = onlineNow,
        active24hCount = active24h,
        active7dCount = active7d,
        hiddenTravelersCount = hiddenTravelers,
        stickinessPercent = stickiness,
        totalTrips = tripDocs.size,
        activeTripsCount = activeTrips,
        completedTripsCount = completedTrips,
        totalTripSeats = totalSeats,
        totalStories = storyDocs.size,
        activeStoriesCount = activeStories,
        expiredStoriesCount = expiredStories,
        videoStoriesCount = videoStories,
        totalStoryViews = totalViews,
        totalStoryLikes = totalLikes,
        totalCommunityPosts = postDocs.size,
        activePostsCount = activePosts,
        expiredPostsCount = expiredPosts,
        totalFeedback = feedbackDocs.size,
        unrepliedFeedback = unrepliedCount,
        averageRating = avgRating,
        openReportsCount = openReports,
        reviewedReportsCount = reviewedReports,
        resolvedReportsCount = resolvedReports,
        footprints = footprints,
        totalEstimatedBytes = totalBytes,
        hourlyTraffic24h = hourlyBuckets,
        dailyTraffic = dailyBuckets,
        monthlyTraffic30d = monthlyBuckets,
        growthDelta7dPercent = growthDelta7d,
        trendingDestinations = trendingDestinations,
        livePulse = pulseEvents.sortedByDescending { it.timestampMillis }.take(20),
        sweepPreview =
          AdminSweepPreview(
            expiredStoriesCount = expiredStories,
            expiredPostsCount = expiredPosts,
            resolvedReportsCount = resolvedReports,
            estimatedReclaimBytes = expiredStoriesBytes + expiredPostsBytes + resolvedReportsBytes,
          ),
        heaviestItems = allHeaviestCandidates.sortedByDescending { it.estimatedBytes }.take(5),
        powerTravelers = powerTravelers,
        activationFunnel = funnel,
        travelerStatsByUid = travelerStatsMap,
        travelerContentByUid = contentByUid.mapValues { (_, list) -> list.sortedByDescending { it.timestampMillis }.take(10) },
        travelers =
          travelerBadges.sortedWith(
            compareByDescending<TravelerBadge> { it.isCurrentlyActive() }
              .thenByDescending { it.lastActiveAt?.toDate()?.time ?: 0L }
          ),
        lastSyncedAtMillis = nowMs,
      )
    }
  }

  suspend fun deleteContentItem(
    collection: String,
    docId: String,
    label: String,
    actorRole: AdminRole = AdminRole.OWNER,
  ): Result<Unit> = runCatching {
    requireRoleCapability(actorRole, { it.canModerate }, "Moderator or higher access required to remove content.")
    val safeId = docId.trim()
    require(safeId.isNotEmpty()) { "Invalid item ID" }
    try {
      when (collection) {
        "travel_stories" -> deleteStoryWithChunks(safeId)
        "community_posts" -> db.collection("community_posts").document(safeId).delete().await()
        else -> throw IllegalArgumentException("This collection cannot be deleted directly from Storage Inspector")
      }
      recordAuditLogInternal(
        actionType = "CONTENT_REMOVED",
        title = "Removed ${collection.replace('_', ' ')} item",
        details = label.trim().ifBlank { safeId }.take(300),
        actorAlias = currentActorAlias(actorRole),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "$collection/$safeId", auth)
      throw e
    }
  }

  suspend fun runExpiredDataSweep(actorRole: AdminRole = AdminRole.OWNER): Result<AdminSweepResult> = runCatching {
    requireRoleCapability(actorRole, { it.canManageControls }, "Owner or Co-Admin access required to run Database Sweep.")
    val nowMs = System.currentTimeMillis()
    var deletedStories = 0
    var deletedPosts = 0
    var deletedReports = 0
    var reclaimedBytes = 0L

    // 1. Clean expired public stories (including any video_chunks subcollection)
    val storiesSnap =
      db.collection("travel_stories").whereEqualTo("visibility", "public").limit(200).get().await()
    for (doc in storiesSnap.documents) {
      val data = doc.data.orEmpty()
      val createdMs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
      val expiresMs = (data["expiresAt"] as? Timestamp)?.toDate()?.time ?: (createdMs + 24 * 60 * 60 * 1000L)
      if (expiresMs in 1..nowMs) {
        reclaimedBytes += estimateDocumentBytes(doc)
        deleteStoryWithChunks(doc.id)
        deletedStories++
      }
    }

    // 2. Clean expired community lounge posts
    val postsSnap =
      db.collection("community_posts").whereEqualTo("visibility", "public").limit(200).get().await()
    val expiredPostDocs =
      postsSnap.documents.filter { doc ->
        val data = doc.data.orEmpty()
        val createdMs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
        val expiresMs = (data["expiresAt"] as? Timestamp)?.toDate()?.time ?: (createdMs + 24 * 60 * 60 * 1000L)
        expiresMs in 1..nowMs
      }
    if (expiredPostDocs.isNotEmpty()) {
      val batch = db.batch()
      expiredPostDocs.forEach { doc ->
        reclaimedBytes += estimateDocumentBytes(doc)
        batch.delete(doc.reference)
      }
      batch.commit().await()
      deletedPosts = expiredPostDocs.size
    }

    // 3. Clean resolved safety reports
    val resolvedReportsSnap =
      db.collection("content_reports").whereEqualTo("status", "resolved").limit(100).get().await()
    if (!resolvedReportsSnap.isEmpty) {
      val batch = db.batch()
      resolvedReportsSnap.documents.forEach { doc ->
        reclaimedBytes += estimateDocumentBytes(doc)
        batch.delete(doc.reference)
      }
      batch.commit().await()
      deletedReports = resolvedReportsSnap.size()
    }

    val result =
      AdminSweepResult(
        deletedStories = deletedStories,
        deletedPosts = deletedPosts,
        deletedReports = deletedReports,
        reclaimedBytes = reclaimedBytes,
      )
    if (result.totalDeleted > 0) {
      recordAuditLogInternal(
        actionType = "CLEANUP_SWEEP",
        title = "Database sweep reclaimed ${formatAdminBytes(reclaimedBytes)}",
        details = "Removed $deletedStories stories, $deletedPosts posts, $deletedReports resolved reports",
        actorAlias = currentActorAlias(actorRole),
      )
    }
    result
  }

  private suspend fun deleteStoryWithChunks(storyId: String) {
    val storyRef = db.collection("travel_stories").document(storyId)
    val chunksSnap = runCatching { storyRef.collection("video_chunks").limit(50).get().await() }.getOrNull()
    if (chunksSnap != null && !chunksSnap.isEmpty) {
      val batch = db.batch()
      chunksSnap.documents.forEach { batch.delete(it.reference) }
      batch.delete(storyRef)
      batch.commit().await()
    } else {
      storyRef.delete().await()
    }
  }

  private suspend fun recordAuditLogInternal(
    actionType: String,
    title: String,
    details: String,
    actorAlias: String = APP_OWNER_PUBLIC_ALIAS,
  ) {
    val logRef = db.collection("admin_audit_logs").document()
    val payload =
      mapOf(
        "actionType" to actionType,
        "title" to title.trim().ifBlank { "Admin action" }.take(100),
        "details" to details.trim().take(300),
        "actorAlias" to actorAlias.trim().ifBlank { APP_OWNER_PUBLIC_ALIAS }.take(80),
        "createdAt" to FieldValue.serverTimestamp(),
      )
    runCatching { logRef.set(payload).await() }
  }

  private fun estimateDocumentBytes(doc: DocumentSnapshot): Long {
    val data = doc.data ?: return 64L
    return 64L + estimateValueBytes(data)
  }

  private fun estimateValueBytes(value: Any?): Long =
    when (value) {
      null -> 4L
      is String -> value.length.toLong() + 8L
      is Boolean -> 2L
      is Number -> 8L
      is Timestamp -> 12L
      is List<*> -> value.sumOf { estimateValueBytes(it) } + 16L
      is Map<*, *> ->
        value.entries.sumOf { (k, v) ->
          (k?.toString()?.length?.toLong() ?: 4L) + estimateValueBytes(v) + 8L
        } + 16L
      else -> value.toString().length.toLong() + 8L
    }

  private fun buildSevenDayBuckets(
    nowMs: Long,
    tripTimes: List<Long>,
    storyTimes: List<Long>,
    postTimes: List<Long>,
    reviewTimes: List<Long>,
    activeTravelerTimes: List<Long>,
  ): List<DailyTrafficBucket> {
    val dayFmt = SimpleDateFormat("EEE", Locale.US)
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMs
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val todayStartMs = cal.timeInMillis
    val dayMs = 24 * 60 * 60 * 1000L

    return (6 downTo 0).map { offset ->
      val start = todayStartMs - offset * dayMs
      val end = start + dayMs
      val label = if (offset == 0) "Today" else dayFmt.format(Date(start))
      DailyTrafficBucket(
        dayLabel = label,
        tripsCount = tripTimes.count { it in start until end },
        storiesCount = storyTimes.count { it in start until end },
        postsCount = postTimes.count { it in start until end },
        reviewsCount = reviewTimes.count { it in start until end },
        activeTravelersCount = activeTravelerTimes.count { it in start until end },
      )
    }
  }

  private fun buildWindowBuckets(
    nowMs: Long,
    bucketCount: Int,
    bucketDurationMs: Long,
    labelFormatter: (Int, Long) -> String,
    tripTimes: List<Long>,
    storyTimes: List<Long>,
    postTimes: List<Long>,
    reviewTimes: List<Long>,
    activeTravelerTimes: List<Long>,
  ): List<DailyTrafficBucket> {
    val windowStart = nowMs - bucketCount * bucketDurationMs
    return (0 until bucketCount).map { idx ->
      val start = windowStart + idx * bucketDurationMs
      val end = if (idx == bucketCount - 1) nowMs + 1L else start + bucketDurationMs
      DailyTrafficBucket(
        dayLabel = labelFormatter(idx, start),
        tripsCount = tripTimes.count { it in start until end },
        storiesCount = storyTimes.count { it in start until end },
        postsCount = postTimes.count { it in start until end },
        reviewsCount = reviewTimes.count { it in start until end },
        activeTravelersCount = activeTravelerTimes.count { it in start until end },
      )
    }
  }
}

fun formatAdminBytes(bytes: Long): String {
  val safe = bytes.coerceAtLeast(0L)
  return when {
    safe >= 1024L * 1024L * 1024L ->
      String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
    safe >= 1024L * 1024L ->
      String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
    safe >= 1024L ->
      String.format(Locale.US, "%.1f KB", safe / 1024.0)
    else -> "$safe B"
  }
}

fun buildExecutiveHealthReport(
  telemetry: AdminTelemetrySnapshot,
  policy: DataStorePolicyConfig,
  controls: AdminRuntimeControls,
): String {
  val stamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
  val topDest =
    telemetry.trendingDestinations.take(3).joinToString(", ") { "${it.destination} (${it.tripsCount})" }
      .ifBlank { "None yet" }
  return buildString {
    appendLine("TRAOM COMMAND CENTER • HEALTH & TRAFFIC REPORT")
    appendLine("Generated: $stamp")
    appendLine("----------------------------------------")
    appendLine("LIVE TRAFFIC")
    appendLine("• Online Now: ${telemetry.onlineNowCount} | Active 24h: ${telemetry.active24hCount} | Active 7d: ${telemetry.active7dCount}")
    appendLine("• Total Travelers: ${telemetry.totalTravelers} | DAU/WAU Stickiness: ${telemetry.stickinessPercent}%")
    appendLine("• Trips: ${telemetry.totalTrips} (${telemetry.activeTripsCount} active, ${telemetry.completedTripsCount} completed)")
    appendLine("• Stories: ${telemetry.activeStoriesCount} live / ${telemetry.expiredStoriesCount} expired (${telemetry.totalStoryViews} views)")
    appendLine("• Community Lounge: ${telemetry.activePostsCount} live / ${telemetry.expiredPostsCount} expired")
    appendLine("• Public Reviews: ${telemetry.totalFeedback} (Avg ${String.format(Locale.US, "%.1f", telemetry.averageRating)}★, ${telemetry.unrepliedFeedback} unreplied)")
    appendLine("• Top Destinations: $topDest")
    appendLine("----------------------------------------")
    appendLine("STORAGE & DATA POLICY (${policy.policyVersion})")
    appendLine("• Estimated Active Footprint: ${formatAdminBytes(telemetry.totalEstimatedBytes)} / ${policy.storageWarningThresholdMb} MB alert cap")
    appendLine("• Reclaimable Expired Data: ${telemetry.sweepPreview.totalCleanableItems} items (${formatAdminBytes(telemetry.sweepPreview.estimatedReclaimBytes)})")
    appendLine("• Profile Doc Cap: ${String.format(Locale.US, "%.1f", policy.maxProfileDocSizeMb)} MB × ${policy.maxDocsPerProfile} docs")
    appendLine("• Retention: Stories ${policy.storyRetentionHours}h | Lounge ${policy.communityPostRetentionHours}h")
    appendLine("----------------------------------------")
    appendLine("SAFETY & CONTROLS")
    appendLine("• Safety Reports: ${telemetry.openReportsCount} open | ${telemetry.reviewedReportsCount} reviewed | ${telemetry.resolvedReportsCount} resolved")
    appendLine("• Maintenance Mode: ${if (controls.maintenanceMode) "ON" else "OFF"} | Broadcast: ${if (controls.broadcastEnabled) "ON" else "OFF"}")
  }
}
