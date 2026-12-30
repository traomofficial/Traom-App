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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DataStorePolicyConfig
import com.example.data.model.buildGeneratedDataPolicySummary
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
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AdminDataPolicyTab(
  currentPolicy: DataStorePolicyConfig,
  isSaving: Boolean,
  onSavePolicy: (DataStorePolicyConfig) -> Unit,
) {
  var policyVersion by remember { mutableStateOf(currentPolicy.policyVersion) }
  var maxDocSizeMb by remember { mutableDoubleStateOf(currentPolicy.maxProfileDocSizeMb) }
  var maxDocsPerProfile by remember { mutableIntStateOf(currentPolicy.maxDocsPerProfile) }
  var storyRetentionHours by remember { mutableIntStateOf(currentPolicy.storyRetentionHours) }
  var postRetentionHours by remember { mutableIntStateOf(currentPolicy.communityPostRetentionHours) }
  var warningThresholdMb by remember { mutableIntStateOf(currentPolicy.storageWarningThresholdMb) }
  var autoCleanExpired by remember { mutableStateOf(currentPolicy.autoCleanExpiredMedia) }
  var strictCompression by remember { mutableStateOf(currentPolicy.enforceStrictCompression) }
  var policySummary by remember { mutableStateOf(currentPolicy.policySummary) }

  LaunchedEffect(currentPolicy) {
    policyVersion = currentPolicy.policyVersion
    maxDocSizeMb = currentPolicy.maxProfileDocSizeMb
    maxDocsPerProfile = currentPolicy.maxDocsPerProfile
    storyRetentionHours = currentPolicy.storyRetentionHours
    postRetentionHours = currentPolicy.communityPostRetentionHours
    warningThresholdMb = currentPolicy.storageWarningThresholdMb
    autoCleanExpired = currentPolicy.autoCleanExpiredMedia
    strictCompression = currentPolicy.enforceStrictCompression
    policySummary = currentPolicy.policySummary
  }

  val draftPolicy =
    DataStorePolicyConfig(
      policyVersion = policyVersion,
      maxProfileDocSizeMb = maxDocSizeMb,
      maxDocsPerProfile = maxDocsPerProfile,
      storyRetentionHours = storyRetentionHours,
      communityPostRetentionHours = postRetentionHours,
      storageWarningThresholdMb = warningThresholdMb,
      autoCleanExpiredMedia = autoCleanExpired,
      enforceStrictCompression = strictCompression,
      policySummary = policySummary,
    )

  val lastUpdatedLabel =
    remember(currentPolicy.updatedAt) {
      currentPolicy.updatedAt?.toDate()?.let { date ->
        "Live since ${SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(date)}"
      } ?: "Default policy active — save to sync to Firestore"
    }

  LazyColumn(
    modifier = Modifier.fillMaxWidth().testTag("admin_data_policy_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Policy Header & Quick Architecture Presets
    item(key = "policy_presets") {
      TraomLiquidGlassPanel(
        modifier = Modifier.fillMaxWidth(),
        highlightGoldRim = true,
        contentPadding = PaddingValues(18.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Policy,
            contentDescription = "Data Store Policy",
            tint = TraomGold,
            modifier = Modifier.size(22.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Live Data Store Policy",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
            )
            Text(
              text = lastUpdatedLabel,
              style = MaterialTheme.typography.labelSmall,
              color = TraomTextSecondary,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = "QUICK TIER PRESETS",
          style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold),
          color = TraomGold,
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PolicyPresetChip(
            modifier = Modifier.weight(1f),
            title = "Lean",
            subtitle = "1 MB × 5",
            selected = maxDocSizeMb <= 1.0 && maxDocsPerProfile == 5,
            onClick = {
              maxDocSizeMb = 1.0
              maxDocsPerProfile = 5
              storyRetentionHours = 24
              postRetentionHours = 24
              warningThresholdMb = 256
              autoCleanExpired = true
              strictCompression = true
            },
          )
          PolicyPresetChip(
            modifier = Modifier.weight(1f),
            title = "Balanced Pro",
            subtitle = "2 MB × 10",
            selected = maxDocSizeMb == 2.0 && maxDocsPerProfile == 10,
            onClick = {
              maxDocSizeMb = 2.0
              maxDocsPerProfile = 10
              storyRetentionHours = 24
              postRetentionHours = 24
              warningThresholdMb = 512
              autoCleanExpired = true
              strictCompression = true
            },
          )
          PolicyPresetChip(
            modifier = Modifier.weight(1f),
            title = "Scale",
            subtitle = "4 MB × 20",
            selected = maxDocSizeMb >= 4.0 && maxDocsPerProfile == 20,
            onClick = {
              maxDocSizeMb = 4.0
              maxDocsPerProfile = 20
              storyRetentionHours = 48
              postRetentionHours = 168
              warningThresholdMb = 1024
              autoCleanExpired = true
              strictCompression = false
            },
          )
        }
      }
    }

    // 2. Profile Document Vault Quotas (Ready for 2 MB Profile Vault architecture)
    item(key = "doc_quotas") {
      TraomLiquidGlassPanel(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Description,
            contentDescription = "Document Quotas",
            tint = TraomGold,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Profile Document Vault Limits",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Max per-doc MB slider
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Max Size per Document",
            style = MaterialTheme.typography.bodyMedium,
            color = TraomTextPrimary,
          )
          Text(
            text = "${String.format(Locale.US, "%.1f", maxDocSizeMb)} MB",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = TraomGold,
          )
        }
        Slider(
          value = maxDocSizeMb.toFloat(),
          onValueChange = { raw ->
            maxDocSizeMb = ((raw * 2f).roundToInt() / 2.0).coerceIn(0.5, 5.0)
          },
          valueRange = 0.5f..5.0f,
          steps = 8,
          colors =
            SliderDefaults.colors(
              thumbColor = TraomGold,
              activeTrackColor = TraomGold,
              inactiveTrackColor = TraomSurfaceElevated,
            ),
          modifier = Modifier.testTag("policy_max_doc_size_slider"),
        )
        Text(
          text =
            if (maxDocSizeMb > 1.0) {
              "Smart Chunking Required: Firestore caps single docs at 1.0 MB, so files up to ${String.format(Locale.US, "%.1f", maxDocSizeMb)} MB will auto-split into encrypted sub-chunks."
            } else {
              "Fits natively inside a single Firestore document without chunking."
            },
          style = MaterialTheme.typography.labelSmall,
          color = TraomInfo,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Max docs per profile slider
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Max Documents per Profile",
            style = MaterialTheme.typography.bodyMedium,
            color = TraomTextPrimary,
          )
          Text(
            text = "$maxDocsPerProfile docs (${String.format(Locale.US, "%.1f", maxDocSizeMb * maxDocsPerProfile)} MB/user)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomGold,
          )
        }
        Slider(
          value = maxDocsPerProfile.toFloat(),
          onValueChange = { maxDocsPerProfile = it.roundToInt().coerceIn(1, 30) },
          valueRange = 1f..30f,
          colors =
            SliderDefaults.colors(
              thumbColor = TraomGold,
              activeTrackColor = TraomGold,
              inactiveTrackColor = TraomSurfaceElevated,
            ),
          modifier = Modifier.testTag("policy_max_docs_slider"),
        )
      }
    }

    // 3. Retention Windows & Storage Alert Threshold
    item(key = "retention_and_alerts") {
      TraomLiquidGlassPanel(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Storage,
            contentDescription = "Retention & Quota Alerts",
            tint = TraomGold,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Retention & Storage Guardrails",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = "Travel Stories Auto-Expiry",
          style = MaterialTheme.typography.labelMedium,
          color = TraomTextSecondary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        OptionChipRow(
          options = listOf(12 to "12h", 24 to "24h", 48 to "48h", 72 to "72h"),
          selectedValue = storyRetentionHours,
          onSelect = { storyRetentionHours = it },
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = "Community Lounge Post Retention",
          style = MaterialTheme.typography.labelMedium,
          color = TraomTextSecondary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        OptionChipRow(
          options = listOf(24 to "24h", 48 to "48h", 168 to "7 Days", 720 to "30 Days"),
          selectedValue = postRetentionHours,
          onSelect = { postRetentionHours = it },
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = "Quota Radar Warning Cap (drives Live Traffic gauge)",
          style = MaterialTheme.typography.labelMedium,
          color = TraomTextSecondary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        OptionChipRow(
          options = listOf(128 to "128 MB", 256 to "256 MB", 512 to "512 MB", 1024 to "1 GB", 2048 to "2 GB"),
          selectedValue = warningThresholdMb,
          onSelect = { warningThresholdMb = it },
        )

        Spacer(modifier = Modifier.height(14.dp))

        PolicyToggleRow(
          title = "Auto-Clean Expired Media Policy",
          subtitle = "Marks expired stories & lounge posts eligible for sweep",
          checked = autoCleanExpired,
          onCheckedChange = { autoCleanExpired = it },
        )
        Spacer(modifier = Modifier.height(8.dp))
        PolicyToggleRow(
          title = "Enforce Strict Media Compression",
          subtitle = "Keeps avatars, receipts & story frames lean for faster sync",
          checked = strictCompression,
          onCheckedChange = { strictCompression = it },
        )
      }
    }

    // 4. Policy Statement & Save Action
    item(key = "policy_statement") {
      TraomLiquidGlassPanel(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Policy Document & Version",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          OutlinedButton(
            onClick = { policySummary = buildGeneratedDataPolicySummary(draftPolicy) },
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("policy_auto_generate_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoFixHigh,
              contentDescription = "Auto-Generate",
              tint = TraomGold,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Auto-Draft",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
          value = policyVersion,
          onValueChange = { policyVersion = it.take(40) },
          label = { Text("Policy Version Tag") },
          singleLine = true,
          colors = adminTextFieldColors(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("policy_version_input"),
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
          value = policySummary,
          onValueChange = { policySummary = it.take(1200) },
          label = { Text("Official Data Store Policy Statement") },
          minLines = 4,
          maxLines = 7,
          colors = adminTextFieldColors(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("policy_summary_input"),
        )

        Spacer(modifier = Modifier.height(14.dp))

        Button(
          onClick = { onSavePolicy(draftPolicy) },
          enabled = !isSaving,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("policy_save_button"),
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = TraomGold,
              contentColor = TraomOnGold,
            ),
        ) {
          if (isSaving) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              color = TraomOnGold,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Publishing Policy...", fontWeight = FontWeight.Bold)
          } else {
            Icon(
              imageVector = Icons.Rounded.Save,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save & Publish Data Store Policy", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun PolicyPresetChip(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(if (selected) TraomGoldSoft else TraomSurfaceElevated.copy(alpha = 0.7f))
        .border(
          width = 1.dp,
          color = if (selected) TraomGold else TraomBorder,
          shape = RoundedCornerShape(14.dp),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = TraomGold,
          modifier = Modifier.size(13.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = if (selected) TraomGold else TraomTextPrimary,
        maxLines = 1,
      )
    }
    Text(
      text = subtitle,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = TraomTextSecondary,
      maxLines = 1,
    )
  }
}

@Composable
private fun OptionChipRow(
  options: List<Pair<Int, String>>,
  selectedValue: Int,
  onSelect: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    options.forEach { (value, label) ->
      val selected = value == selectedValue
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) TraomGold else TraomLiquidPillFill,
        border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
        modifier =
          Modifier
            .weight(1f)
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelect(value) },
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
}

@Composable
internal fun PolicyToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(TraomSurfaceElevated.copy(alpha = 0.65f))
        .border(1.dp, TraomBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
        .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = TraomTextPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = TraomTextSecondary,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = TraomOnGold,
          checkedTrackColor = TraomGold,
          uncheckedThumbColor = TraomTextSecondary,
          uncheckedTrackColor = TraomSurfaceElevated,
        ),
    )
  }
}

@Composable
internal fun adminTextFieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedBorderColor = TraomGold,
    unfocusedBorderColor = TraomBorder,
    focusedLabelColor = TraomGold,
    unfocusedLabelColor = TraomTextSecondary,
    focusedTextColor = TraomTextPrimary,
    unfocusedTextColor = TraomTextPrimary,
    cursorColor = TraomGold,
    focusedContainerColor = TraomSurfaceElevated.copy(alpha = 0.55f),
    unfocusedContainerColor = TraomSurfaceElevated.copy(alpha = 0.35f),
  )
