package com.example.ui.screens.admin

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdminRuntimeControls
import com.example.data.model.AppReleaseConfig
import com.example.ui.components.OwnerAppUpdateControlCard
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

private val FeatureEmerald = Color(0xFF22C55E)
private val FeatureCrimson = Color(0xFFEF4444)

@Composable
fun AdminFeatureControlsTab(
  currentControls: AdminRuntimeControls,
  isSavingControls: Boolean,
  onQuickToggle: (AdminRuntimeControls, String) -> Unit,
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
  isWideLayout: Boolean = false,
) {
  var maintenanceMsg by remember { mutableStateOf(currentControls.maintenanceMessage) }
  var broadcastLevel by remember { mutableStateOf(currentControls.broadcastLevel) }
  var broadcastTitle by remember { mutableStateOf(currentControls.broadcastTitle) }
  var broadcastMsg by remember { mutableStateOf(currentControls.broadcastMessage) }

  LaunchedEffect(currentControls) {
    maintenanceMsg = currentControls.maintenanceMessage
    broadcastLevel = currentControls.broadcastLevel
    broadcastTitle = currentControls.broadcastTitle
    broadcastMsg = currentControls.broadcastMessage
  }

  val activeCoreModules =
    listOf(
      currentControls.storiesEnabled,
      currentControls.communityLoungeEnabled,
      currentControls.directChatEnabled,
      currentControls.newTripsEnabled,
    ).count { it }

  LazyColumn(
    modifier = Modifier.fillMaxWidth().testTag("admin_feature_controls_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Live Feature Switchboard Hero
    item(key = "feature_hero") {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = TraomSurface,
        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth().testTag("admin_feature_hero_card"),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors =
                    listOf(
                      TraomGold.copy(alpha = 0.14f),
                      Color.Transparent,
                      TraomSurfaceElevated.copy(alpha = 0.35f),
                    )
                )
              )
              .padding(18.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f),
            ) {
              Box(
                modifier =
                  Modifier.size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TraomGoldSoft)
                    .border(1.dp, TraomGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.ToggleOn,
                  contentDescription = "Feature Controls",
                  tint = TraomGold,
                  modifier = Modifier.size(26.dp),
                )
              }
              Column {
                Text(
                  text = "Live Feature Controls",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = TraomTextPrimary,
                )
                Text(
                  text =
                    if (currentControls.maintenanceMode) {
                      "Maintenance Mode is ON • $activeCoreModules/4 modules enabled"
                    } else {
                      "$activeCoreModules of 4 core features LIVE • Instant cloud sync"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = if (currentControls.maintenanceMode) FeatureCrimson else TraomTextSecondary,
                )
              }
            }
            if (isSavingControls) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = TraomGold,
                strokeWidth = 2.2.dp,
              )
            } else {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color =
                  if (currentControls.maintenanceMode) FeatureCrimson.copy(alpha = 0.16f)
                  else FeatureEmerald.copy(alpha = 0.16f),
                border =
                  BorderStroke(
                    1.dp,
                    if (currentControls.maintenanceMode) FeatureCrimson.copy(alpha = 0.6f)
                    else FeatureEmerald.copy(alpha = 0.6f),
                  ),
              ) {
                Text(
                  text = if (currentControls.maintenanceMode) "MAINT ON" else "$activeCoreModules/4 LIVE",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                  color = if (currentControls.maintenanceMode) FeatureCrimson else FeatureEmerald,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
            }
          }
        }
      }
    }

    // 2. Instant Core Feature ON/OFF Switches
    item(key = "core_feature_switches") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "APP MODULES (INSTANT ON / OFF)",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
          color = TraomGold,
          modifier = Modifier.padding(horizontal = 4.dp),
        )

        val switches =
          listOf(
            FeatureSwitchMeta(
              key = "stories",
              icon = Icons.Rounded.AutoStories,
              title = "Travel Stories",
              subtitle = "24-hour photo & short video stories feed",
              checked = currentControls.storiesEnabled,
              accent = TraomGold,
              testTag = "admin_feature_toggle_stories",
              onToggle = { next ->
                onQuickToggle(
                  currentControls.copy(storiesEnabled = next),
                  if (next) "Travel Stories turned ON" else "Travel Stories turned OFF",
                )
              },
            ),
            FeatureSwitchMeta(
              key = "lounge",
              icon = Icons.Rounded.Forum,
              title = "Community Lounge",
              subtitle = "Public traveler Q&A and live lounge chat",
              checked = currentControls.communityLoungeEnabled,
              accent = TraomGold,
              testTag = "admin_feature_toggle_lounge",
              onToggle = { next ->
                onQuickToggle(
                  currentControls.copy(communityLoungeEnabled = next),
                  if (next) "Community Lounge turned ON" else "Community Lounge turned OFF",
                )
              },
            ),
            FeatureSwitchMeta(
              key = "dm",
              icon = Icons.Rounded.MarkChatUnread,
              title = "Direct Messaging (DMs)",
              subtitle = "1-on-1 mutual follower private chats",
              checked = currentControls.directChatEnabled,
              accent = TraomGold,
              testTag = "admin_feature_toggle_dm",
              onToggle = { next ->
                onQuickToggle(
                  currentControls.copy(directChatEnabled = next),
                  if (next) "Direct Messaging turned ON" else "Direct Messaging turned OFF",
                )
              },
            ),
            FeatureSwitchMeta(
              key = "trips",
              icon = Icons.Rounded.Luggage,
              title = "New Group Trips",
              subtitle = "Allow travelers to create new group trips",
              checked = currentControls.newTripsEnabled,
              accent = TraomGold,
              testTag = "admin_feature_toggle_trips",
              onToggle = { next ->
                onQuickToggle(
                  currentControls.copy(newTripsEnabled = next),
                  if (next) "New Group Trips turned ON" else "New Group Trips turned OFF",
                )
              },
            ),
          )

        if (isWideLayout) {
          switches.chunked(2).forEach { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              pair.forEach { item ->
                FeatureToggleLuxuryCard(
                  meta = item,
                  enabled = !isSavingControls,
                  modifier = Modifier.weight(1f),
                )
              }
              if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
          }
        } else {
          switches.forEach { item ->
            FeatureToggleLuxuryCard(
              meta = item,
              enabled = !isSavingControls,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }

    // 3. System Switches: Maintenance Mode + Broadcast Banner
    item(key = "system_feature_switches") {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = TraomSurface,
        border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.85f)),
        modifier = Modifier.fillMaxWidth().testTag("admin_system_switches_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "SYSTEM & ANNOUNCEMENT CONTROLS",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
            color = TraomGold,
          )

          // Maintenance Mode Switch Row
          FeatureToggleInlineRow(
            icon = Icons.Rounded.Construction,
            title = "Maintenance Mode",
            subtitle = "Flag scheduled downtime window for travelers",
            checked = currentControls.maintenanceMode,
            activeColor = FeatureCrimson,
            enabled = !isSavingControls,
            testTag = "admin_feature_toggle_maintenance",
            onToggle = { next ->
              onQuickToggle(
                currentControls.copy(
                  maintenanceMode = next,
                  maintenanceMessage = maintenanceMsg.trim().ifBlank { currentControls.maintenanceMessage },
                ),
                if (next) "Maintenance Mode turned ON" else "Maintenance Mode turned OFF",
              )
            },
          )

          AnimatedVisibility(visible = currentControls.maintenanceMode) {
            OutlinedTextField(
              value = maintenanceMsg,
              onValueChange = { maintenanceMsg = it.take(300) },
              label = { Text("Maintenance Notice Message") },
              minLines = 2,
              maxLines = 3,
              colors = adminTextFieldColors(),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("admin_maintenance_msg_input"),
            )
          }

          Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TraomBorder.copy(alpha = 0.5f)))

          // Broadcast Banner Switch Row
          FeatureToggleInlineRow(
            icon = Icons.Rounded.Campaign,
            title = "Broadcast Banner",
            subtitle = "Show an announcement banner configuration in cloud controls",
            checked = currentControls.broadcastEnabled,
            activeColor = TraomGold,
            enabled = !isSavingControls,
            testTag = "admin_feature_toggle_broadcast",
            onToggle = { next ->
              onQuickToggle(
                currentControls.copy(
                  broadcastEnabled = next,
                  broadcastLevel = broadcastLevel,
                  broadcastTitle = broadcastTitle,
                  broadcastMessage = broadcastMsg,
                ),
                if (next) "Broadcast Banner turned ON" else "Broadcast Banner turned OFF",
              )
            },
          )

          AnimatedVisibility(visible = currentControls.broadcastEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        Modifier.weight(1f)
                          .heightIn(min = 48.dp)
                          .clip(RoundedCornerShape(10.dp))
                          .clickable { broadcastLevel = key }
                          .testTag("admin_broadcast_level_$key"),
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
              OutlinedTextField(
                value = broadcastTitle,
                onValueChange = { broadcastTitle = it.take(80) },
                label = { Text("Announcement Title") },
                singleLine = true,
                colors = adminTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_broadcast_title_input"),
              )
              OutlinedTextField(
                value = broadcastMsg,
                onValueChange = { broadcastMsg = it.take(280) },
                label = { Text("Announcement Message") },
                minLines = 2,
                maxLines = 4,
                colors = adminTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_broadcast_message_input"),
              )
            }
          }

          AnimatedVisibility(visible = currentControls.maintenanceMode || currentControls.broadcastEnabled) {
            Button(
              onClick = {
                onSaveControls(
                  currentControls.copy(
                    maintenanceMessage = maintenanceMsg.trim().ifBlank { currentControls.maintenanceMessage },
                    broadcastLevel = broadcastLevel,
                    broadcastTitle = broadcastTitle.trim(),
                    broadcastMessage = broadcastMsg.trim(),
                  )
                )
              },
              enabled = !isSavingControls,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_save_controls_button"),
            ) {
              Icon(imageVector = Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isSavingControls) "Saving..." else "Save Notice Messages",
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }

    // 4. App Release & Live Update Config
    item(key = "feature_release_sync") {
      OwnerAppUpdateControlCard(
        currentConfig = appReleaseConfig,
        onPublishConfig = onPublishAppUpdate,
        onClearNotice = onClearAppUpdate,
        onSendPreviewNotification = onSendPreviewNotification,
      )
    }
  }
}

private data class FeatureSwitchMeta(
  val key: String,
  val icon: ImageVector,
  val title: String,
  val subtitle: String,
  val checked: Boolean,
  val accent: Color,
  val testTag: String,
  val onToggle: (Boolean) -> Unit,
)

@Composable
private fun FeatureToggleLuxuryCard(
  meta: FeatureSwitchMeta,
  enabled: Boolean,
  modifier: Modifier = Modifier,
) {
  val statusColor = if (meta.checked) meta.accent else TraomWarning
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = TraomSurface,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (meta.checked) meta.accent.copy(alpha = 0.55f) else TraomBorder.copy(alpha = 0.7f),
      ),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(CircleShape)
            .background(statusColor.copy(alpha = 0.14f))
            .border(1.dp, statusColor.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = meta.icon,
          contentDescription = meta.title,
          tint = statusColor,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = meta.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (meta.checked) FeatureEmerald.copy(alpha = 0.16f) else TraomWarning.copy(alpha = 0.16f),
          ) {
            Text(
              text = if (meta.checked) "ON" else "OFF",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
              color = if (meta.checked) FeatureEmerald else TraomWarning,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = meta.subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = TraomTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Switch(
        checked = meta.checked,
        onCheckedChange = meta.onToggle,
        enabled = enabled,
        colors =
          SwitchDefaults.colors(
            checkedThumbColor = TraomOnGold,
            checkedTrackColor = TraomGold,
            uncheckedThumbColor = TraomTextSecondary,
            uncheckedTrackColor = TraomSurfaceElevated,
            uncheckedBorderColor = TraomBorder,
          ),
        modifier = Modifier.testTag(meta.testTag),
      )
    }
  }
}

@Composable
private fun FeatureToggleInlineRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  activeColor: Color,
  enabled: Boolean,
  testTag: String,
  onToggle: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier =
        Modifier.size(38.dp)
          .clip(CircleShape)
          .background(if (checked) activeColor.copy(alpha = 0.16f) else TraomSurfaceElevated)
          .border(1.dp, if (checked) activeColor.copy(alpha = 0.55f) else TraomBorder, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = if (checked) activeColor else TraomTextSecondary,
        modifier = Modifier.size(19.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
        color = TraomTextPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = TraomTextSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onToggle,
      enabled = enabled,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = if (activeColor == FeatureCrimson) Color.White else TraomOnGold,
          checkedTrackColor = activeColor,
          uncheckedThumbColor = TraomTextSecondary,
          uncheckedTrackColor = TraomSurfaceElevated,
          uncheckedBorderColor = TraomBorder,
        ),
      modifier = Modifier.testTag(testTag),
    )
  }
}
