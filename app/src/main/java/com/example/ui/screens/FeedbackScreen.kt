package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.APP_OWNER_PUBLIC_ALIAS
import com.example.data.model.UserFeedback
import com.example.notifications.TraomNotificationHelper
import com.example.ui.components.TraomCard
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomEmptyState
import com.example.ui.components.TraomPrimaryButton
import com.example.ui.components.TraomTextField
import com.example.ui.components.TraomTopBar
import com.example.ui.components.traomDialogModifier
import com.example.ui.components.traomResponsiveScreen
import com.example.ui.theme.TraomBackground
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
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackScreen(
  userName: String,
  onBack: () -> Unit,
  onSubmitFeedback: (
    userName: String,
    rating: Int,
    category: String,
    message: String,
    onSubmitted: () -> Unit,
  ) -> Unit,
  modifier: Modifier = Modifier,
  currentUserId: String = "",
  isAppOwner: Boolean = false,
  publicFeedback: List<UserFeedback> = emptyList(),
  onReplyToFeedback: (
    feedbackId: String,
    replyMessage: String,
    status: String,
    ownerName: String,
    onSuccess: () -> Unit,
  ) -> Unit = { _, _, _, _, _ -> },
  onDeleteFeedback: (String) -> Unit = {},
) {
  val context = LocalContext.current
  var rating by remember { mutableIntStateOf(5) }
  var category by remember { mutableStateOf("") }
  var message by remember { mutableStateOf("") }
  var ownerFilterIndex by remember { mutableIntStateOf(0) } // 0 = All Public, 1 = Needs Reply
  var replyingTarget by remember { mutableStateOf<UserFeedback?>(null) }
  var replyDraft by remember { mutableStateOf("") }
  var replyStatus by remember { mutableStateOf("No Tag") }
  var lastSubmittedCategory by remember { mutableStateOf<String?>(null) }
  var lastSubmittedRating by remember { mutableIntStateOf(5) }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      val submittedCat = lastSubmittedCategory
      if (granted && submittedCat != null) {
        TraomNotificationHelper.showFeedbackNotification(
          context = context,
          userName = userName,
          category = submittedCat,
          rating = lastSubmittedRating,
        )
      }
    }

  val categories =
    listOf("UI & Design", "Trip Tools", "Chat & Sync", "Feature Request", "Bug Report")
  val ratingLabel =
    when (rating) {
      1 -> "Needs Work"
      2 -> "Fair"
      3 -> "Good"
      4 -> "Great Experience"
      else -> "Love TRAOM!"
    }
  val averagePublicRating =
    remember(publicFeedback) {
      if (publicFeedback.isEmpty()) 0.0 else publicFeedback.map { it.rating }.average()
    }
  val unrepliedFeedback =
    remember(publicFeedback) { publicFeedback.filter { it.ownerReply.isBlank() } }
  val displayedFeedback =
    if (isAppOwner && ownerFilterIndex == 1) unrepliedFeedback else publicFeedback

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.traomResponsiveScreen().fillMaxSize()) {
      TraomTopBar(
        title = "Public Feedback",
        subtitle = "Community reviews & official owner replies",
        onBack = onBack,
      )

      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (isAppOwner) {
          item {
            Surface(
              color = TraomGoldSoft,
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.2.dp, TraomGold),
              modifier = Modifier.fillMaxWidth().testTag("owner_feedback_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.VerifiedUser,
                  contentDescription = "Owner Mode",
                  tint = TraomGold,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "App Owner Console Active",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                  )
                  Text(
                    text = "Tap 'Reply as Owner' on any public review below to send an official response.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextPrimary,
                  )
                }
              }
            }
          }
        }

        val submittedCat = lastSubmittedCategory
        if (submittedCat != null) {
          item {
            Surface(
              color = TraomGoldSoft,
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.2.dp, TraomGold),
              modifier = Modifier.fillMaxWidth().testTag("feedback_notification_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Icon(
                  imageVector = Icons.Filled.NotificationsActive,
                  contentDescription = "Feedback Notification",
                  tint = TraomGold,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Public Feedback Published!",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text =
                      "Thank you, $userName! Your $lastSubmittedRating★ $submittedCat review is now public for everyone and the app owner to reply.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TraomTextPrimary,
                  )
                }
                IconButton(
                  onClick = { lastSubmittedCategory = null },
                  modifier = Modifier.size(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss notification",
                    tint = TraomTextSecondary,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }

        item {
          TraomCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Share Public Review",
                style = MaterialTheme.typography.titleMedium,
                color = TraomTextPrimary,
              )
              Text(
                text = ratingLabel,
                style = MaterialTheme.typography.labelMedium,
                color = TraomGold,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              (1..5).forEach { star ->
                IconButton(
                  onClick = { rating = star },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("rating_star_$star"),
                ) {
                  Icon(
                    imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "$star stars",
                    tint = if (star <= rating) TraomGold else TraomTextSecondary,
                    modifier = Modifier.size(32.dp),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Category",
                style = MaterialTheme.typography.labelMedium,
                color = TraomTextSecondary,
              )
              if (category.isBlank()) {
                Text(
                  text = "Select one",
                  style = MaterialTheme.typography.labelSmall,
                  color = TraomGold,
                )
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(categories) { item ->
                val isSelected = category == item
                FilterChip(
                  selected = isSelected,
                  onClick = { category = if (isSelected) "" else item },
                  label = { Text(item) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = TraomGold,
                      selectedLabelColor = TraomOnGold,
                      containerColor = TraomSurfaceElevated,
                      labelColor = TraomTextSecondary,
                    ),
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))
            TraomTextField(
              value = message,
              onValueChange = { message = it },
              label = "Your Public Feedback",
              placeholder = "Share suggestions, bugs, or improvements — visible to everyone...",
              singleLine = false,
              maxLines = 4,
              testTag = "feedback_message_input",
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.Public, contentDescription = null, tint = TraomGold, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "All feedback is public so everyone & the owner can see replies.",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
              )
            }

            Spacer(modifier = Modifier.height(14.dp))
            TraomPrimaryButton(
              text = "Publish Public Feedback",
              enabled = category.isNotBlank() && message.trim().isNotEmpty(),
              testTag = "submit_feedback_button",
              onClick = {
                val submittedCategory = category
                val submittedRating = rating
                val submittedMsg = message.trim()
                category = ""
                message = ""
                onSubmitFeedback(userName, submittedRating, submittedCategory, submittedMsg) {
                  lastSubmittedCategory = submittedCategory
                  lastSubmittedRating = submittedRating
                  if (TraomNotificationHelper.hasNotificationPermission(context)) {
                    TraomNotificationHelper.showFeedbackNotification(
                      context = context,
                      userName = userName,
                      category = submittedCategory,
                      rating = submittedRating,
                    )
                  } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                }
              },
            )
          }
        }

        // Public Reviews Average Summary
        if (publicFeedback.isNotEmpty()) {
          item {
            TraomCard(modifier = Modifier.fillMaxWidth().testTag("public_feedback_summary_card")) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.Star, contentDescription = null, tint = TraomGold, modifier = Modifier.size(28.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Column {
                    Text(
                      text = "${String.format(Locale.US, "%.1f", averagePublicRating)} / 5.0 Community Rating",
                      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                      color = TraomGold,
                    )
                    Text(
                      text = "Based on ${publicFeedback.size} public traveler review(s)",
                      style = MaterialTheme.typography.bodySmall,
                      color = TraomTextSecondary,
                    )
                  }
                }
              }
            }
          }
        }

        if (isAppOwner) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              listOf(
                0 to "All Public (${publicFeedback.size})",
                1 to "Needs Reply (${unrepliedFeedback.size})",
              ).forEach { (tabIdx, label) ->
                val selected = ownerFilterIndex == tabIdx
                Surface(
                  onClick = { ownerFilterIndex = tabIdx },
                  modifier = Modifier.weight(1f).heightIn(min = 42.dp).testTag("feedback_owner_filter_$tabIdx"),
                  color = if (selected) TraomGold else TraomSurfaceElevated,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, if (selected) TraomGold else TraomBorder),
                ) {
                  Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                      color = if (selected) TraomOnGold else TraomTextSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }

        if (displayedFeedback.isEmpty()) {
          item {
            TraomEmptyState(
              icon = Icons.Filled.RateReview,
              title = if (isAppOwner && ownerFilterIndex == 1) "All Reviews Replied!" else "No Public Reviews Yet",
              message =
                if (isAppOwner && ownerFilterIndex == 1) {
                  "You have replied to every public traveler review."
                } else {
                  "Be the first to share public feedback and see official replies from the TRAOM owner."
                },
            )
          }
        } else {
          items(displayedFeedback, key = { it.id }) { entry ->
            val hasOwnerReply = entry.ownerReply.isNotBlank()
            TraomCard(modifier = Modifier.fillMaxWidth().testTag("feedback_entry_${entry.id}")) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f, fill = false),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    color = TraomGoldSoft,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f, fill = false),
                  ) {
                    Text(
                      text = entry.category.uppercase(),
                      style = MaterialTheme.typography.labelSmall,
                      color = TraomGold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                  Surface(
                    color = TraomSurfaceElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, TraomGold.copy(alpha = 0.5f)),
                  ) {
                    Text(
                      text = "PUBLIC",
                      style = MaterialTheme.typography.labelSmall,
                      color = TraomGold,
                      maxLines = 1,
                      softWrap = false,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                  }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                  repeat(entry.rating.coerceIn(1, 5)) {
                    Icon(
                      imageVector = Icons.Filled.Star,
                      contentDescription = null,
                      tint = TraomGold,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  if ((currentUserId.isNotBlank() && entry.userId == currentUserId) || isAppOwner) {
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                      onClick = { onDeleteFeedback(entry.id) },
                      modifier = Modifier.size(28.dp).testTag("delete_feedback_${entry.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete feedback",
                        tint = TraomError,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "By ${entry.userName.ifBlank { "TRAOM Explorer" }}",
                style = MaterialTheme.typography.labelMedium,
                color = TraomGold,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = entry.message,
                style = MaterialTheme.typography.bodyMedium,
                color = TraomTextPrimary,
              )

              if (hasOwnerReply) {
                Spacer(modifier = Modifier.height(10.dp))
                val visibleReplyStatus =
                  when {
                    entry.ownerReplyStatus.equals("Resolved", ignoreCase = true) -> "Resolved"
                    entry.ownerReplyStatus.equals("In Progress", ignoreCase = true) -> "In Progress"
                    else -> null
                  }
                val isResolved = visibleReplyStatus == "Resolved"
                Surface(
                  color = TraomSurfaceElevated,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, if (isResolved) TraomSuccess.copy(alpha = 0.6f) else TraomGold),
                  modifier = Modifier.fillMaxWidth().testTag("owner_reply_box_${entry.id}"),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector = Icons.Filled.VerifiedUser,
                          contentDescription = null,
                          tint = TraomGold,
                          modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = "Official Reply • $APP_OWNER_PUBLIC_ALIAS",
                          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                          color = TraomGold,
                        )
                      }
                      if (visibleReplyStatus != null) {
                        Surface(
                          color = if (isResolved) TraomSuccess.copy(alpha = 0.16f) else TraomGoldSoft,
                          shape = RoundedCornerShape(6.dp),
                        ) {
                          Text(
                            text = visibleReplyStatus.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isResolved) TraomSuccess else TraomGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                          )
                        }
                      }
                    }
                    Text(
                      text = entry.ownerReply,
                      style = MaterialTheme.typography.bodySmall,
                      color = TraomTextPrimary,
                    )
                  }
                }
              }

              if (isAppOwner) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                  onClick = {
                    replyingTarget = entry
                    replyDraft = entry.ownerReply
                    replyStatus =
                      when {
                        entry.ownerReplyStatus.equals("Resolved", ignoreCase = true) -> "Resolved"
                        entry.ownerReplyStatus.equals("In Progress", ignoreCase = true) -> "In Progress"
                        else -> "No Tag"
                      }
                  },
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, TraomGold),
                  modifier = Modifier.fillMaxWidth().height(40.dp).testTag("owner_reply_button_${entry.id}"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Reply,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (hasOwnerReply) "Edit $APP_OWNER_PUBLIC_ALIAS Reply" else "Reply as $APP_OWNER_PUBLIC_ALIAS",
                    color = TraomGold,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  val target = replyingTarget
  if (target != null && isAppOwner) {
    AlertDialog(
      onDismissRequest = { replyingTarget = null },
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier().testTag("owner_reply_dialog"),
      containerColor = TraomSurface,
      title = {
        Text(
          text = "Reply to ${target.userName.ifBlank { "Traveler" }}",
          color = TraomTextPrimary,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, TraomBorder),
          ) {
            Text(
              text = "\"${target.message}\"",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
              modifier = Modifier.padding(10.dp),
            )
          }
          Text(
            text = "Reply Tag (Optional)",
            style = MaterialTheme.typography.labelMedium,
            color = TraomGold,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf("No Tag", "In Progress", "Resolved").forEach { st ->
              FilterChip(
                selected = replyStatus == st,
                onClick = { replyStatus = st },
                label = { Text(st) },
                modifier = Modifier.testTag("owner_reply_status_${st.lowercase().replace(" ", "_")}"),
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = TraomGold,
                    selectedLabelColor = TraomOnGold,
                    containerColor = TraomSurfaceElevated,
                    labelColor = TraomTextSecondary,
                  ),
              )
            }
          }
          TraomTextField(
            value = replyDraft,
            onValueChange = { replyDraft = it },
            label = "Official $APP_OWNER_PUBLIC_ALIAS Reply",
            placeholder = "Write your reply (published publicly as $APP_OWNER_PUBLIC_ALIAS)...",
            singleLine = false,
            maxLines = 4,
            testTag = "owner_reply_input",
          )
        }
      },
      confirmButton = {
        TextButton(
          enabled = replyDraft.trim().isNotEmpty(),
          onClick = {
            val cleanReply = replyDraft.trim()
            val selectedStatus = if (replyStatus == "No Tag") "" else replyStatus
            val feedbackId = target.id
            onReplyToFeedback(feedbackId, cleanReply, selectedStatus, APP_OWNER_PUBLIC_ALIAS) {
              replyingTarget = null
            }
          },
          modifier = Modifier.testTag("owner_reply_submit"),
        ) {
          Text(
            text = "Send Reply",
            color = if (replyDraft.trim().isNotEmpty()) TraomGold else TraomTextSecondary,
            fontWeight = FontWeight.Bold,
          )
        }
      },
      dismissButton = {
        TextButton(onClick = { replyingTarget = null }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }
}
