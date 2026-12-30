package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AdminContentSnippet
import com.example.data.model.PowerTravelerStat
import com.example.data.model.TravelerBadge
import com.example.data.model.isCurrentlyActive
import com.example.data.repository.formatAdminBytes
import com.example.ui.components.TraomLiquidGlassPanel
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.theme.TraomWarning

private val InspectEmerald = Color(0xFF22C55E)
private val InspectCrimson = Color(0xFFEF4444)

@Composable
fun AdminTravelerInspectDialog(
  badge: TravelerBadge,
  stats: PowerTravelerStat?,
  recentContent: List<AdminContentSnippet>,
  canModerate: Boolean = true,
  onDeleteContent: (collection: String, docId: String, label: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val online = badge.isCurrentlyActive()
  val lastSeenMs = badge.lastActiveAt?.toDate()?.time ?: badge.updatedAt?.toDate()?.time ?: 0L

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    TraomLiquidGlassPanel(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp)
          .heightIn(max = 620.dp)
          .testTag("admin_traveler_inspect_dialog"),
      highlightGoldRim = true,
      contentPadding = PaddingValues(18.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Header Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PersonSearch,
              contentDescription = "Traveler Inspect",
              tint = TraomGold,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "TRAVELER DEEP-INSPECT",
              style =
                MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.ExtraBold,
                  letterSpacing = 1.4.sp,
                ),
              color = TraomGold,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(40.dp).testTag("admin_inspect_close_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Close Inspect",
              tint = TraomTextSecondary,
            )
          }
        }

        // Identity Summary Card
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(TraomSurfaceElevated.copy(alpha = 0.72f))
              .border(1.dp, TraomBorder, RoundedCornerShape(16.dp))
              .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(TraomGoldSoft)
                .border(1.5.dp, if (online) InspectEmerald else TraomGold.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = badge.avatarInitials.ifBlank { "TR" }.take(2),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
              color = TraomGold,
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = badge.name.ifBlank { "Traveler" },
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TraomTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (badge.traomId.isNotBlank()) {
                Text(
                  text = badge.traomId,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = TraomGold,
                )
              }
              Text(
                text = if (online) "• Online Now" else "• Seen ${formatRelativeAdminTime(lastSeenMs).ifBlank { "recently" }}",
                style = MaterialTheme.typography.labelSmall,
                color = if (online) InspectEmerald else TraomTextSecondary,
              )
            }
            Text(
              text = badge.status.ifBlank { "No bio set" },
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // 4-Stat Activity Breakdown
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          InspectMetricPill(
            modifier = Modifier.weight(1f),
            value = "${stats?.tripsCount ?: 0}",
            label = "Trips",
            accent = TraomGold,
          )
          InspectMetricPill(
            modifier = Modifier.weight(1f),
            value = "${stats?.storiesCount ?: 0}",
            label = "Stories",
            accent = Color(0xFF38BDF8),
          )
          InspectMetricPill(
            modifier = Modifier.weight(1f),
            value = "${stats?.postsCount ?: 0}",
            label = "Lounge",
            accent = InspectEmerald,
          )
          InspectMetricPill(
            modifier = Modifier.weight(1f),
            value = "${stats?.reportsAgainstCount ?: 0}",
            label = "Reports",
            accent = if ((stats?.reportsAgainstCount ?: 0) > 0) InspectCrimson else TraomTextSecondary,
          )
        }

        // Visibility & Privacy Notice
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = TraomSurfaceElevated.copy(alpha = 0.5f),
          border = BorderStroke(1.dp, TraomBorder.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Directory Visibility: ${if (badge.discoverable) "Public" else "Hidden"}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = if (badge.discoverable) InspectEmerald else TraomWarning,
            )
            Text(
              text = "Private PII Protected",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = TraomTextSecondary,
            )
          }
        }

        // Recent Public Content (Stories & Lounge Posts) with 1-Tap Moderation Remove
        Text(
          text = "PUBLIC STORIES & LOUNGE (${recentContent.size})",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
          color = TraomGold,
        )

        if (recentContent.isEmpty()) {
          Text(
            text = "No active or recent public stories/posts by this traveler.",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            recentContent.forEach { item ->
              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TraomSurfaceElevated.copy(alpha = 0.65f))
                    .border(1.dp, TraomBorder.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (item.subtitle.isNotBlank()) {
                    Text(
                      text = item.subtitle,
                      style = MaterialTheme.typography.labelSmall,
                      color = TraomTextSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Text(
                    text = "${formatAdminBytes(item.estimatedBytes)} • ${formatRelativeAdminTime(item.timestampMillis)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TraomGold.copy(alpha = 0.85f),
                  )
                }
                if (canModerate) {
                  IconButton(
                    onClick = { onDeleteContent(item.collection, item.id, "${badge.name}: ${item.title}") },
                    modifier =
                      Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(InspectCrimson.copy(alpha = 0.14f)),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = "Remove Content",
                      tint = InspectCrimson,
                      modifier = Modifier.size(18.dp),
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
private fun InspectMetricPill(
  value: String,
  label: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .background(TraomSurfaceElevated.copy(alpha = 0.72f))
        .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
        .padding(vertical = 8.dp, horizontal = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
      color = accent,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = TraomTextSecondary,
    )
  }
}
