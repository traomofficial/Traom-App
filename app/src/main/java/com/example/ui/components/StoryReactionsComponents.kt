package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.STORY_QUICK_EMOJIS
import com.example.data.model.StoryReactionEntry
import com.example.data.model.StoryReplyEntry
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

data class StoryEmojiBurstEvent(
  val id: Long,
  val emoji: String,
)

@Composable
fun StoryFloatingEmojiBurstOverlay(
  burstEvent: StoryEmojiBurstEvent?,
  onBurstFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (burstEvent == null) return
  val progress = remember(burstEvent.id) { Animatable(0f) }
  LaunchedEffect(burstEvent.id) {
    progress.snapTo(0f)
    progress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
    )
    onBurstFinished()
  }
  val t = progress.value
  val risePx = -(t * 280f).roundToInt()
  val alpha = if (t < 0.7f) 1f else ((1f - t) / 0.3f).coerceIn(0f, 1f)
  val scale = if (t < 0.25f) 0.6f + (t / 0.25f) * 0.75f else 1.35f - ((t - 0.25f) * 0.35f)

  Box(
    modifier = modifier.offset { IntOffset(0, risePx) }.alpha(alpha).scale(scale),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = burstEvent.emoji,
      fontSize = 54.sp,
    )
  }
}

@Composable
fun StoryQuickReactionsBar(
  onSelectEmoji: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color(0x880D0E12),
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    modifier = modifier.fillMaxWidth().testTag("story_quick_reactions_bar"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      STORY_QUICK_EMOJIS.forEach { emoji ->
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(CircleShape)
              .clickable { onSelectEmoji(emoji) }
              .testTag("story_quick_emoji_$emoji"),
          contentAlignment = Alignment.Center,
        ) {
          Text(text = emoji, fontSize = 21.sp)
        }
      }
    }
  }
}

@Composable
fun StoryShortReplyComposer(
  authorName: String,
  isMutualAuthor: Boolean,
  replyDraft: String,
  onReplyDraftChange: (String) -> Unit,
  onFocusChanged: (Boolean) -> Unit,
  onSendReply: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val canSend = replyDraft.trim().isNotEmpty()
  Surface(
    color = Color(0x9912131A),
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, if (canSend) TraomGold else Color.White.copy(alpha = 0.26f)),
    modifier = modifier.heightIn(min = 44.dp).testTag("story_reply_bar"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
        if (replyDraft.isEmpty()) {
          Text(
            text =
              if (isMutualAuthor) "Reply to $authorName (sends to DM)..."
              else "Send quick reply to $authorName...",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        BasicTextField(
          value = replyDraft,
          onValueChange = { if (it.length <= 200) onReplyDraftChange(it) },
          singleLine = true,
          textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
          cursorBrush = SolidColor(TraomGold),
          modifier =
            Modifier.fillMaxWidth()
              .onFocusChanged { state -> onFocusChanged(state.isFocused) }
              .testTag("story_reply_input"),
        )
      }
      if (canSend) {
        IconButton(
          onClick = onSendReply,
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(TraomGold)
              .testTag("story_reply_send_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = "Send story reply",
            tint = TraomOnGold,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
fun StoryOwnerReactionsAndRepliesSection(
  reactions: List<StoryReactionEntry>,
  replies: List<StoryReplyEntry>,
  onOpenDirectChatWithUser: ((uid: String, name: String) -> Unit)? = null,
  mutualFollowerUids: Set<String> = emptySet(),
  modifier: Modifier = Modifier,
) {
  if (reactions.isEmpty() && replies.isEmpty()) return

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (reactions.isNotEmpty()) {
      Text(
        text = "Quick Reactions (${reactions.size})",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = TraomGold,
      )
      // Grouped summary chips
      val countsByEmoji = remember(reactions) { reactions.groupingBy { it.emoji }.eachCount() }
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        countsByEmoji.entries.sortedByDescending { it.value }.take(6).forEach { (emoji, count) ->
          Surface(
            color = TraomGoldSoft,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.4f)),
          ) {
            Text(
              text = "$emoji $count",
              style = MaterialTheme.typography.labelMedium,
              color = TraomTextPrimary,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }
      reactions.take(15).forEach { entry ->
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            TraomAvatarBadge(initials = entry.name.take(2), size = 32.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = entry.name,
              style = MaterialTheme.typography.bodyMedium,
              color = TraomTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(text = entry.emoji, fontSize = 20.sp)
        }
      }
    }

    if (replies.isNotEmpty()) {
      if (reactions.isNotEmpty()) HorizontalDivider(color = TraomBorder)
      Text(
        text = "Story Replies (${replies.size})",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = TraomGold,
      )
      replies.take(25).forEach { reply ->
        Surface(
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(0.8.dp, TraomBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = reply.name,
                style = MaterialTheme.typography.labelMedium,
                color = TraomGold,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = reply.message,
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextPrimary,
              )
            }
            if (onOpenDirectChatWithUser != null && reply.uid in mutualFollowerUids) {
              IconButton(
                onClick = { onOpenDirectChatWithUser(reply.uid, reply.name) },
                modifier = Modifier.size(38.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.ChatBubbleOutline,
                  contentDescription = "Reply in private chat",
                  tint = TraomGold,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
    }
    HorizontalDivider(color = TraomBorder)
  }
}
