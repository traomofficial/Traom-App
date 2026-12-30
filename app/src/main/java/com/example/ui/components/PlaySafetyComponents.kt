package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CONTENT_REPORT_REASONS
import com.example.data.model.TravelerBadge
import com.example.data.model.isAccountDeleteConfirmationValid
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

@Composable
fun ReportContentDialog(
  contentLabel: String,
  authorName: String,
  previewText: String,
  onSubmitReport: (reason: String, details: String, alsoBlockUser: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedReason by remember { mutableStateOf(CONTENT_REPORT_REASONS.first()) }
  var extraDetails by remember { mutableStateOf("") }
  var alsoBlockUser by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomBorder),
      modifier = Modifier.traomDialogModifier(),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(TraomError.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Flag,
                contentDescription = null,
                tint = TraomError,
                modifier = Modifier.size(20.dp),
              )
            }
            Column {
              Text(
                text = "Report $contentLabel",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = "By $authorName",
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
              )
            }
          }
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("report_dialog_close")) {
            Icon(Icons.Filled.Close, contentDescription = "Close report dialog", tint = TraomTextSecondary)
          }
        }

        if (previewText.isNotBlank()) {
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(0.8.dp, TraomBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "\"${previewText.take(140)}\"",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        Text(
          text = "Select a reason",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = TraomGold,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          CONTENT_REPORT_REASONS.forEach { reason ->
            val selected = reason == selectedReason
            Surface(
              onClick = { selectedReason = reason },
              color = if (selected) TraomGoldSoft else TraomSurfaceElevated,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
              modifier = Modifier.fillMaxWidth().testTag("report_reason_${reason.take(12).lowercase().replace(" ", "_")}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = reason,
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                  ),
                  color = if (selected) TraomGold else TraomTextPrimary,
                  modifier = Modifier.weight(1f),
                )
                if (selected) {
                  Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Selected",
                    tint = TraomGold,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }

        OutlinedTextField(
          value = extraDetails,
          onValueChange = { extraDetails = it.take(350) },
          label = { Text("Additional details (optional)") },
          placeholder = { Text("Tell TRAOM safety team what happened...") },
          maxLines = 3,
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = TraomGold,
              unfocusedBorderColor = TraomBorder,
              focusedLabelColor = TraomGold,
              cursorColor = TraomGold,
              focusedTextColor = TraomTextPrimary,
              unfocusedTextColor = TraomTextPrimary,
            ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("report_details_input"),
        )

        Surface(
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(0.8.dp, TraomBorder),
          modifier =
            Modifier.fillMaxWidth()
              .clickable { alsoBlockUser = !alsoBlockUser }
              .testTag("report_also_block_row"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = alsoBlockUser,
              onCheckedChange = { alsoBlockUser = it },
              colors =
                CheckboxDefaults.colors(
                  checkedColor = TraomError,
                  uncheckedColor = TraomTextSecondary,
                ),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Also block $authorName",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TraomTextPrimary,
              )
              Text(
                text = "Hides their community posts and stories for you immediately.",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            border = BorderStroke(1.dp, TraomBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("Cancel", color = TraomTextSecondary)
          }
          Button(
            onClick = { onSubmitReport(selectedReason, extraDetails.trim(), alsoBlockUser) },
            colors = ButtonDefaults.buttonColors(containerColor = TraomError, contentColor = TraomTextPrimary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("submit_report_button"),
          ) {
            Text("Submit Report", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun BlockUserConfirmDialog(
  targetUserName: String,
  onConfirmBlock: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TraomSurface,
    icon = {
      Icon(
        imageVector = Icons.Filled.Block,
        contentDescription = null,
        tint = TraomError,
        modifier = Modifier.size(28.dp),
      )
    },
    title = {
      Text(
        text = "Block $targetUserName?",
        color = TraomTextPrimary,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text = "You will no longer see community messages or travel stories from $targetUserName. You can unblock them anytime from Profile → Safety & Blocked Users.",
        color = TraomTextSecondary,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirmBlock,
        colors = ButtonDefaults.buttonColors(containerColor = TraomError, contentColor = TraomTextPrimary),
        modifier = Modifier.testTag("confirm_block_user_button"),
      ) {
        Text("Block User", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = TraomTextSecondary)
      }
    },
  )
}

@Composable
fun BlockedUsersManagerDialog(
  blockedUids: List<String>,
  travelers: List<TravelerBadge>,
  onUnblockUser: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val travelerMap = remember(travelers) { travelers.associateBy { it.uid } }

  Dialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomBorder),
      modifier = Modifier.traomDialogModifier(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.GppGood, contentDescription = null, tint = TraomGold)
            Column {
              Text(
                text = "Blocked Users (${blockedUids.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = "Blocked travelers' public posts & stories stay hidden",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }
          }
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("blocked_users_close")) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = TraomTextSecondary)
          }
        }

        if (blockedUids.isEmpty()) {
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.8.dp, TraomBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = TraomSuccess,
                modifier = Modifier.size(30.dp),
              )
              Text(
                text = "No Blocked Travelers",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TraomTextPrimary,
              )
              Text(
                text = "You can report or block anyone anytime from Community Chat or Stories.",
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(blockedUids, key = { it }) { uid ->
              val badge = travelerMap[uid]
              val displayName = badge?.name?.ifBlank { null } ?: "Traveler ${uid.take(6)}"
              val initials = badge?.avatarInitials ?: displayName.take(2).uppercase()
              Surface(
                color = TraomSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.8.dp, TraomBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  TraomAvatarBadge(
                    initials = initials,
                    size = 36.dp,
                    photoBase64 = badge?.photoBase64,
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = displayName,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = TraomTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "Posts & stories hidden",
                      style = MaterialTheme.typography.labelSmall,
                      color = TraomTextSecondary,
                    )
                  }
                  OutlinedButton(
                    onClick = { onUnblockUser(uid) },
                    border = BorderStroke(1.dp, TraomGold),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("unblock_user_$uid"),
                  ) {
                    Text("Unblock", color = TraomGold, style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
          }
        }

        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Done", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun DeleteAccountConfirmDialog(
  isDeleting: Boolean,
  errorMessage: String?,
  onConfirmDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  var confirmationText by remember { mutableStateOf("") }
  val canConfirm = isAccountDeleteConfirmationValid(confirmationText) && !isDeleting

  Dialog(
    onDismissRequest = { if (!isDeleting) onDismiss() },
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.2.dp, TraomError.copy(alpha = 0.7f)),
      modifier = Modifier.traomDialogModifier(),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(42.dp)
                .clip(CircleShape)
                .background(TraomError.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteForever,
              contentDescription = null,
              tint = TraomError,
              modifier = Modifier.size(24.dp),
            )
          }
          Column {
            Text(
              text = "Delete Account Permanently?",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomError,
            )
            Text(
              text = "This action cannot be undone",
              style = MaterialTheme.typography.labelSmall,
              color = TraomTextSecondary,
            )
          }
        }

        Surface(
          color = TraomError.copy(alpha = 0.1f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(0.8.dp, TraomError.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Filled.WarningAmber,
              contentDescription = null,
              tint = TraomError,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "Deleting your account will permanently erase your traveler profile, public badge, saved destinations, budget estimates, active stories, and sign you out of TRAOM.",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextPrimary,
            )
          }
        }

        OutlinedTextField(
          value = confirmationText,
          onValueChange = { confirmationText = it.take(12) },
          enabled = !isDeleting,
          singleLine = true,
          label = { Text("Type DELETE to confirm") },
          placeholder = { Text("DELETE") },
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = TraomError,
              unfocusedBorderColor = TraomBorder,
              focusedLabelColor = TraomError,
              cursorColor = TraomError,
              focusedTextColor = TraomTextPrimary,
              unfocusedTextColor = TraomTextPrimary,
            ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("delete_account_confirm_input"),
        )

        if (!errorMessage.isNullOrBlank()) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = TraomError,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            enabled = !isDeleting,
            border = BorderStroke(1.dp, TraomBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("Cancel", color = TraomTextSecondary)
          }
          Button(
            onClick = onConfirmDelete,
            enabled = canConfirm,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = TraomError,
                contentColor = TraomTextPrimary,
                disabledContainerColor = TraomError.copy(alpha = 0.25f),
                disabledContentColor = TraomTextSecondary,
              ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("delete_account_confirm_button"),
          ) {
            if (isDeleting) {
              CircularProgressIndicator(
                color = TraomTextPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Text("Delete Forever", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}
