package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.model.APP_OWNER_PUBLIC_ALIAS
import com.example.data.model.AppReleaseConfig
import com.example.data.model.DEFAULT_APP_UPDATE_MESSAGE
import com.example.data.model.DEFAULT_APP_UPDATE_TITLE
import com.example.data.model.DEFAULT_APP_UPDATE_WHATS_NEW
import com.example.data.model.isAppUpdateAvailable
import com.example.data.model.sanitizeAppUpdateUrl
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary

fun openAppUpdateLink(context: Context, rawUrl: String): Boolean {
  val cleanUrl = sanitizeAppUpdateUrl(rawUrl)
  val defaultPlayStoreUrl = "https://play.google.com/store/apps/details?id=${context.packageName}"
  val targetUrl = cleanUrl.ifBlank { defaultPlayStoreUrl }

  // Prefer opening native Google Play Store app directly when pointing to Play Store
  val playStorePackageId =
    when {
      cleanUrl.isBlank() -> context.packageName
      targetUrl.contains("play.google.com/store/apps/details", ignoreCase = true) ->
        runCatching { Uri.parse(targetUrl).getQueryParameter("id") }.getOrNull().orEmpty()
      else -> ""
    }

  if (playStorePackageId.isNotBlank()) {
    val launchedPlayApp =
      runCatching {
        val marketIntent =
          Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$playStorePackageId")).apply {
            setPackage("com.android.vending")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        context.startActivity(marketIntent)
        true
      }.getOrDefault(false)
    if (launchedPlayApp) return true
  }

  return runCatching {
    val intent =
      Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(intent)
    true
  }.getOrDefault(false)
}

@Composable
fun AppUpdateAvailableDialog(
  config: AppReleaseConfig,
  onUpdateNow: () -> Unit,
  onDismissLater: () -> Unit,
  allowOwnerDismiss: Boolean = false,
) {
  val versionLabel = config.latestVersionName.trim().ifBlank { "${config.latestVersionCode}.0" }
  val titleText = config.title.trim().ifBlank { DEFAULT_APP_UPDATE_TITLE }
  val messageText = config.message.trim().ifBlank { DEFAULT_APP_UPDATE_MESSAGE }
  val whatsNewText = config.whatsNew.trim()
  val isHardLocked = config.forceUpdate && !allowOwnerDismiss

  Dialog(
    onDismissRequest = {
      if (!isHardLocked) {
        onDismissLater()
      }
    },
    properties =
      DialogProperties(
        dismissOnBackPress = !isHardLocked,
        dismissOnClickOutside = !isHardLocked,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
      modifier =
        Modifier.safeDrawingPadding()
          .padding(horizontal = 16.dp, vertical = 16.dp)
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .heightIn(max = 560.dp)
          .testTag("app_update_available_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Pinned Header
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Surface(
            color = TraomGoldSoft,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, TraomGold),
          ) {
            Icon(
              imageVector = Icons.Filled.SystemUpdate,
              contentDescription = "New TRAOM app update available",
              tint = TraomGold,
              modifier = Modifier.padding(10.dp).size(26.dp),
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = titleText,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Surface(
            color = TraomGoldSoft,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
          ) {
            Text(
              text = "v$versionLabel • From $APP_OWNER_PUBLIC_ALIAS",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        HorizontalDivider(color = TraomBorder.copy(alpha = 0.6f))

        // Scrollable Body
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f, fill = false)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 20.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = messageText,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = TraomTextPrimary,
          )
          if (whatsNewText.isNotBlank()) {
            Surface(
              color = TraomSurfaceElevated,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "What's New",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                  )
                }
                Text(
                  text = whatsNewText,
                  style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                  color = TraomTextPrimary,
                )
              }
            }
          }
          Text(
            text =
              when {
                config.forceUpdate && allowOwnerDismiss ->
                  "Owner Preview: Mandatory update is ON for users (you can tap Close to manage settings)."
                config.forceUpdate ->
                  "This important update is required to keep your trips, chats, and stories running smoothly."
                else ->
                  "Current: V${BuildConfig.VERSION_NAME}  →  New: V$versionLabel"
              },
            style = MaterialTheme.typography.labelSmall,
            color = TraomTextSecondary,
          )
        }

        HorizontalDivider(color = TraomBorder.copy(alpha = 0.6f))

        // Pinned Action Footer
        val isPlayStoreTarget =
          config.updateUrl.isBlank() || config.updateUrl.contains("play.google.com", ignoreCase = true)
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(TraomSurface)
              .padding(horizontal = 18.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (!isHardLocked) {
            OutlinedButton(
              onClick = onDismissLater,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, TraomBorder),
              contentPadding = PaddingValues(horizontal = 12.dp),
              modifier = Modifier.weight(0.42f).height(48.dp).testTag("app_update_later_button"),
            ) {
              Text(
                text = if (config.forceUpdate && allowOwnerDismiss) "Close Preview" else "Later",
                color = TraomTextSecondary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Button(
            onClick = onUpdateNow,
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
            modifier =
              Modifier.weight(if (isHardLocked) 1f else 0.58f)
                .height(48.dp)
                .testTag("app_update_now_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.SystemUpdate,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isPlayStoreTarget) "Update on Play Store" else "Update Now",
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
fun OwnerAppUpdateControlCard(
  currentConfig: AppReleaseConfig?,
  onPublishConfig: (
    latestVersionCode: Int,
    latestVersionName: String,
    title: String,
    message: String,
    whatsNew: String,
    updateUrl: String,
    forceUpdate: Boolean,
    onComplete: (Boolean, String) -> Unit,
  ) -> Unit,
  onClearNotice: (onComplete: (Boolean, String) -> Unit) -> Unit,
  onSendPreviewNotification: (AppReleaseConfig) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showEditorDialog by remember { mutableStateOf(false) }
  var isClearingQuick by remember { mutableStateOf(false) }
  var quickStatusError by remember { mutableStateOf<String?>(null) }
  val isLive = isAppUpdateAvailable(BuildConfig.VERSION_CODE, currentConfig)

  TraomCard(modifier = modifier.fillMaxWidth().testTag("owner_app_update_card")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = TraomGoldSoft,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, TraomGold),
        ) {
          Icon(
            imageVector = Icons.Filled.Campaign,
            contentDescription = "Owner App Update Notice",
            tint = TraomGold,
            modifier = Modifier.padding(8.dp).size(22.dp),
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "App Update Notification",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          Text(
            text = "Owner Control • Publish after Play Store release",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Surface(
        color = if (isLive) TraomSuccess.copy(alpha = 0.16f) else TraomSurfaceElevated,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, if (isLive) TraomSuccess else TraomBorder),
      ) {
        Text(
          text = if (isLive) "LIVE V${currentConfig?.latestVersionName.orEmpty()}" else "OFF • V${BuildConfig.VERSION_NAME}",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = if (isLive) TraomSuccess else TraomGold,
          maxLines = 1,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Surface(
      color = TraomSurfaceElevated,
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, TraomBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = "Installed Build: V${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = TraomTextPrimary,
        )
        Text(
          text =
            if (currentConfig != null) {
              "Active Alert: V${currentConfig.latestVersionName} (Code ${currentConfig.latestVersionCode}) • \"${currentConfig.title}\""
            } else {
              "Update alert is OFF (Testing safe). Publish only when a new version is live on Google Play Store."
            },
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = {
          quickStatusError = null
          showEditorDialog = true
        },
        colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        modifier = Modifier.weight(1f).height(48.dp).testTag("owner_open_update_publisher_button"),
      ) {
        Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (currentConfig != null) "Edit Update Alert" else "Publish Play Update",
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      OutlinedButton(
        onClick = {
          val previewConfig =
            currentConfig ?: AppReleaseConfig(
              latestVersionCode = BuildConfig.VERSION_CODE + 1,
              latestVersionName = "1.${BuildConfig.VERSION_CODE}",
              title = DEFAULT_APP_UPDATE_TITLE,
              message = DEFAULT_APP_UPDATE_MESSAGE,
              whatsNew = DEFAULT_APP_UPDATE_WHATS_NEW,
              updatedBy = APP_OWNER_PUBLIC_ALIAS,
            )
          onSendPreviewNotification(previewConfig)
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TraomGold),
        contentPadding = PaddingValues(horizontal = 12.dp),
        modifier = Modifier.height(48.dp).testTag("owner_preview_update_notification_button"),
      ) {
        Icon(
          Icons.Filled.NotificationsActive,
          contentDescription = "Preview update notification",
          tint = TraomGold,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Test", color = TraomGold, fontWeight = FontWeight.Bold, maxLines = 1)
      }
    }

    if (currentConfig != null) {
      Spacer(modifier = Modifier.height(8.dp))
      OutlinedButton(
        enabled = !isClearingQuick,
        onClick = {
          isClearingQuick = true
          quickStatusError = null
          onClearNotice { ok, err ->
            isClearingQuick = false
            if (!ok && err.isNotBlank()) quickStatusError = err
          }
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TraomError.copy(alpha = 0.65f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
        modifier =
          Modifier.fillMaxWidth().height(48.dp).testTag("owner_quick_clear_update_notice_button"),
      ) {
        if (isClearingQuick) {
          CircularProgressIndicator(
            color = TraomError,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp),
          )
        } else {
          Icon(
            Icons.Filled.DeleteOutline,
            contentDescription = null,
            tint = TraomError,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Turn Off / Clear Active Alert",
            color = TraomError,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    if (!quickStatusError.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = quickStatusError.orEmpty(),
        style = MaterialTheme.typography.bodySmall,
        color = TraomError,
      )
    }
  }

  if (showEditorDialog) {
    OwnerPublishUpdateDialog(
      currentConfig = currentConfig,
      onDismiss = { showEditorDialog = false },
      onPublish = { code, name, title, msg, whatsNew, url, force, done ->
        onPublishConfig(code, name, title, msg, whatsNew, url, force) { ok, err ->
          done(ok, err)
          if (ok) showEditorDialog = false
        }
      },
      onClear = { done ->
        onClearNotice { ok, err ->
          done(ok, err)
          if (ok) showEditorDialog = false
        }
      },
    )
  }
}

@Composable
private fun OwnerPublishUpdateDialog(
  currentConfig: AppReleaseConfig?,
  onDismiss: () -> Unit,
  onPublish: (
    latestVersionCode: Int,
    latestVersionName: String,
    title: String,
    message: String,
    whatsNew: String,
    updateUrl: String,
    forceUpdate: Boolean,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit,
  onClear: (onDone: (Boolean, String) -> Unit) -> Unit,
) {
  val context = LocalContext.current
  val defaultNextCode = (currentConfig?.latestVersionCode ?: BuildConfig.VERSION_CODE + 1)
    .coerceAtLeast(BuildConfig.VERSION_CODE + 1)
  val defaultNextName =
    currentConfig?.latestVersionName?.takeIf { it.isNotBlank() } ?: "1.$defaultNextCode"

  var versionCodeText by remember { mutableStateOf(defaultNextCode.toString()) }
  var versionNameText by remember { mutableStateOf(defaultNextName) }
  var titleText by remember {
    mutableStateOf(currentConfig?.title?.ifBlank { DEFAULT_APP_UPDATE_TITLE } ?: DEFAULT_APP_UPDATE_TITLE)
  }
  var messageText by remember {
    mutableStateOf(currentConfig?.message?.ifBlank { DEFAULT_APP_UPDATE_MESSAGE } ?: DEFAULT_APP_UPDATE_MESSAGE)
  }
  var whatsNewText by remember {
    mutableStateOf(
      currentConfig?.whatsNew?.ifBlank { DEFAULT_APP_UPDATE_WHATS_NEW } ?: DEFAULT_APP_UPDATE_WHATS_NEW
    )
  }
  var updateUrlText by remember { mutableStateOf(currentConfig?.updateUrl.orEmpty()) }
  var forceUpdate by remember { mutableStateOf(currentConfig?.forceUpdate ?: false) }
  var isSubmitting by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  Dialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    properties =
      DialogProperties(
        dismissOnBackPress = !isSubmitting,
        dismissOnClickOutside = !isSubmitting,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
      modifier =
        Modifier.safeDrawingPadding()
          .padding(horizontal = 14.dp, vertical = 16.dp)
          .widthIn(max = 520.dp)
          .fillMaxWidth()
          .fillMaxHeight(0.82f)
          .testTag("owner_publish_update_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Pinned Header
        Row(
          modifier =
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Publish App Update Alert",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Sent publicly as $APP_OWNER_PUBLIC_ALIAS • Installed code is ${BuildConfig.VERSION_CODE}",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
          }
          IconButton(
            enabled = !isSubmitting,
            onClick = onDismiss,
            modifier = Modifier.size(48.dp).testTag("close_publish_update_dialog"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close publish update alert dialog",
              tint = TraomTextPrimary,
            )
          }
        }

        HorizontalDivider(color = TraomBorder.copy(alpha = 0.6f))

        // Scrollable Form Body (strictly bounded by weight(1f) so header & footer never clip)
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 18.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TraomTextField(
              value = versionCodeText,
              onValueChange = {
                versionCodeText = it.filter { ch -> ch.isDigit() }.take(6)
                validationError = null
              },
              label = "Version Code",
              placeholder = "${BuildConfig.VERSION_CODE + 1}",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              testTag = "owner_update_version_code_input",
              modifier = Modifier.weight(1f),
            )
            TraomTextField(
              value = versionNameText,
              onValueChange = {
                versionNameText = it.take(30)
                validationError = null
              },
              label = "Version Name",
              placeholder = "1.2",
              testTag = "owner_update_version_name_input",
              modifier = Modifier.weight(1f),
            )
          }

          TraomTextField(
            value = titleText,
            onValueChange = {
              titleText = it.take(100)
              validationError = null
            },
            label = "Notification Title",
            placeholder = DEFAULT_APP_UPDATE_TITLE,
            testTag = "owner_update_title_input",
          )

          TraomTextField(
            value = messageText,
            onValueChange = {
              messageText = it.take(500)
              validationError = null
            },
            label = "Update Message",
            placeholder = DEFAULT_APP_UPDATE_MESSAGE,
            singleLine = false,
            maxLines = 4,
            testTag = "owner_update_message_input",
          )

          TraomTextField(
            value = whatsNewText,
            onValueChange = { whatsNewText = it.take(600) },
            label = "What's New (Optional)",
            placeholder = "• New features & fixes",
            singleLine = false,
            maxLines = 4,
            testTag = "owner_update_whats_new_input",
          )

          TraomTextField(
            value = updateUrlText,
            onValueChange = {
              updateUrlText = it.take(500)
              validationError = null
            },
            label = "Google Play Store Link (Auto-fills if blank)",
            placeholder = "https://play.google.com/store/apps/details?id=${context.packageName}",
            leadingIcon = Icons.Filled.Link,
            testTag = "owner_update_url_input",
          )

          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                  text = "Mandatory Update",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = TraomTextPrimary,
                )
                Text(
                  text = "Hide 'Later' button until user updates",
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomTextSecondary,
                )
              }
              Switch(
                checked = forceUpdate,
                onCheckedChange = { forceUpdate = it },
                modifier = Modifier.testTag("owner_update_force_switch"),
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = TraomOnGold,
                    checkedTrackColor = TraomGold,
                  ),
              )
            }
          }

          if (!validationError.isNullOrBlank()) {
            Surface(
              color = TraomError.copy(alpha = 0.14f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomError.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = validationError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = TraomError,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
              )
            }
          }

          if (currentConfig != null) {
            OutlinedButton(
              enabled = !isSubmitting,
              onClick = {
                isSubmitting = true
                validationError = null
                onClear { _, err ->
                  isSubmitting = false
                  if (err.isNotBlank()) validationError = err
                }
              },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, TraomError.copy(alpha = 0.65f)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = TraomError),
              modifier =
                Modifier.fillMaxWidth().height(48.dp).testTag("owner_clear_update_notice_button"),
            ) {
              Icon(
                Icons.Filled.DeleteOutline,
                contentDescription = null,
                tint = TraomError,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Clear Active Update Alert",
                color = TraomError,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Spacer(modifier = Modifier.height(4.dp))
        }

        // Pinned Action Footer (always fully visible above system nav bar & keyboard)
        HorizontalDivider(color = TraomBorder.copy(alpha = 0.6f))
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(TraomSurface)
              .padding(horizontal = 18.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            enabled = !isSubmitting,
            onClick = onDismiss,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomBorder),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier =
              Modifier.weight(0.4f).height(48.dp).testTag("owner_publish_update_cancel_button"),
          ) {
            Text(
              text = "Cancel",
              color = TraomTextSecondary,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Button(
            enabled = !isSubmitting,
            onClick = {
              val parsedCode = versionCodeText.trim().toIntOrNull()
              val cleanUrl = updateUrlText.trim()
              when {
                parsedCode == null || parsedCode < 1 -> {
                  validationError =
                    "Please enter a valid version code (e.g. ${BuildConfig.VERSION_CODE + 1})."
                }
                versionNameText.trim().isEmpty() -> {
                  validationError = "Please enter a version name (e.g. 1.2)."
                }
                titleText.trim().isEmpty() -> {
                  validationError = "Please enter a notification title."
                }
                messageText.trim().isEmpty() -> {
                  validationError = "Please enter an update message."
                }
                cleanUrl.isNotEmpty() && sanitizeAppUpdateUrl(cleanUrl).isEmpty() -> {
                  validationError = "Update link must start with https:// or http://"
                }
                else -> {
                  isSubmitting = true
                  validationError = null
                  onPublish(
                    parsedCode,
                    versionNameText.trim(),
                    titleText.trim(),
                    messageText.trim(),
                    whatsNewText.trim(),
                    cleanUrl,
                    forceUpdate,
                  ) { ok, err ->
                    isSubmitting = false
                    if (!ok) validationError = err
                  }
                }
              }
            },
            colors =
              ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
            modifier =
              Modifier.weight(0.6f).height(48.dp).testTag("owner_publish_update_submit_button"),
          ) {
            if (isSubmitting) {
              CircularProgressIndicator(
                color = TraomOnGold,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Text(
                text = "Publish Alert",
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}
