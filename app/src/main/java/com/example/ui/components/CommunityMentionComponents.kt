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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary

/**
 * Extracts the active `@query` being typed at the end of [text], returning null if the user
 * is not currently typing a mention token (or already completed a full candidate mention).
 */
fun extractActiveCommunityMentionQuery(
  text: String,
  candidates: List<StoryMentionCandidate>,
): String? {
  val atIdx = text.lastIndexOf('@')
  if (atIdx < 0) return null
  if (atIdx > 0 && !text[atIdx - 1].isWhitespace()) return null
  val afterAt = text.substring(atIdx + 1)
  if (afterAt.contains('\n') || afterAt.length > 32) return null
  // If user already finished a mention with trailing space matching a known candidate name, close popup
  if (afterAt.endsWith(" ")) {
    val trimmedBeforeSpace = afterAt.trimEnd()
    if (trimmedBeforeSpace.isEmpty() || candidates.any { it.name.equals(trimmedBeforeSpace, ignoreCase = true) }) {
      return null
    }
  }
  return afterAt
}

/**
 * Inserts `@candidateName ` into [text], replacing any trailing `@activeQuery`.
 */
fun insertCommunityMention(
  text: String,
  candidateName: String,
  activeQuery: String?,
): String {
  val cleanName = candidateName.trim()
  if (cleanName.isEmpty()) return text
  val token = "@$cleanName "
  if (activeQuery != null) {
    val suffix = "@$activeQuery"
    if (text.endsWith(suffix)) {
      val prefix = text.dropLast(suffix.length)
      return prefix + token
    }
  }
  val separator =
    when {
      text.isEmpty() || text.last().isWhitespace() -> ""
      else -> " "
    }
  return text + separator + token
}

/**
 * Removes `@candidateName` (and an optional adjacent space) from [text].
 */
fun removeCommunityMention(
  text: String,
  candidateName: String,
): String {
  val cleanName = candidateName.trim()
  if (cleanName.isEmpty()) return text
  val escaped = Regex.escape("@$cleanName")
  return text
    .replace(Regex("(?i)$escaped\\s?"), "")
    .replace(Regex("\\s{2,}"), " ")
    .trimStart()
}

/**
 * Strictly matches only followed/following candidates whose `@Name` appears in [text].
 * Unfollowed users can never be tagged even if typed manually.
 */
fun extractMatchedCommunityMentions(
  text: String,
  mentionableUsers: List<StoryMentionCandidate>,
  maxMentions: Int = 10,
): List<StoryMentionCandidate> {
  if (text.isBlank() || mentionableUsers.isEmpty()) return emptyList()
  val matched = ArrayList<StoryMentionCandidate>()
  val seenUids = HashSet<String>()
  // Sort longest names first so multi-word names match cleanly before shorter prefixes
  val sortedCandidates = mentionableUsers.sortedByDescending { it.name.length }
  for (candidate in sortedCandidates) {
    val cleanName = candidate.name.trim()
    if (cleanName.isEmpty() || candidate.uid.isBlank() || candidate.uid in seenUids) continue
    val regex = Regex("(?i)(?:^|\\s)@${Regex.escape(cleanName)}(?:\\s|[.,!?;:]|\$)")
    if (regex.containsMatchIn(text)) {
      seenUids.add(candidate.uid)
      matched.add(candidate)
      if (matched.size >= maxMentions) break
    }
  }
  return matched
}

/**
 * Builds an [AnnotatedString] highlighting verified `@Mention` tokens in bold gold (and clickable
 * to open the mentioned traveler's profile) alongside optional chat search highlighting.
 */
fun buildCommunityMentionAnnotatedText(
  content: String,
  mentionedUserIds: List<String>,
  mentionedUserNames: List<String>,
  searchQuery: String = "",
  onMentionClick: ((uid: String, name: String) -> Unit)? = null,
): AnnotatedString {
  val mentionPairs =
    mentionedUserIds
      .mapIndexedNotNull { idx, uid ->
        val cleanUid = uid.trim()
        val cleanName = mentionedUserNames.getOrNull(idx)?.trim().orEmpty()
        if (cleanUid.isBlank() || cleanName.isBlank()) null else cleanUid to cleanName
      }
      .sortedByDescending { it.second.length }

  val cleanSearch = searchQuery.trim()
  if (mentionPairs.isEmpty() && cleanSearch.isEmpty()) {
    return AnnotatedString(content)
  }

  return buildAnnotatedString {
    append(content)

    // 1. Highlight & link verified @mentions
    val occupiedRanges = mutableListOf<IntRange>()
    for ((uid, name) in mentionPairs) {
      val token = "@$name"
      var searchFrom = 0
      while (searchFrom < content.length) {
        val start = content.indexOf(token, startIndex = searchFrom, ignoreCase = true)
        if (start < 0) break
        val end = start + token.length
        val validStart = start == 0 || content[start - 1].isWhitespace()
        val validEnd = end == content.length || !content[end].isLetterOrDigit()
        val overlaps = occupiedRanges.any { r -> start <= r.last && (end - 1) >= r.first }
        if (validStart && validEnd && !overlaps) {
          occupiedRanges.add(start until end)
          val mentionStyle =
            SpanStyle(
              color = TraomGold,
              fontWeight = FontWeight.Bold,
            )
          if (onMentionClick != null) {
            addLink(
              clickable =
                LinkAnnotation.Clickable(
                  tag = "mention_$uid",
                  styles = TextLinkStyles(style = mentionStyle),
                  linkInteractionListener = { onMentionClick(uid, name) },
                ),
              start = start,
              end = end,
            )
          } else {
            addStyle(mentionStyle, start, end)
          }
        }
        searchFrom = end
      }
    }

    // 2. Preserve search highlight overlay if chat search is active
    if (cleanSearch.isNotEmpty()) {
      var from = 0
      while (from < content.length) {
        val idx = content.indexOf(cleanSearch, startIndex = from, ignoreCase = true)
        if (idx < 0) break
        addStyle(
          style =
            SpanStyle(
              background = TraomGold,
              color = TraomOnGold,
              fontWeight = FontWeight.Bold,
            ),
          start = idx,
          end = idx + cleanSearch.length,
        )
        from = idx + cleanSearch.length
      }
    }
  }
}

@Composable
fun CommunityMentionSuggestionsPanel(
  candidates: List<StoryMentionCandidate>,
  query: String,
  alreadySelectedUids: Set<String>,
  onSelectCandidate: (StoryMentionCandidate) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val trimmedQuery = query.trim()
  val filtered =
    if (trimmedQuery.isEmpty()) {
      candidates
    } else {
      candidates.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
    }

  Surface(
    color = TraomSurfaceElevated,
    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
    border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
    modifier = modifier.fillMaxWidth().testTag("community_mention_panel"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.AlternateEmail,
          contentDescription = null,
          tint = TraomGold,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text =
            if (trimmedQuery.isEmpty()) "Mention Followed Travelers"
            else "Matching \"@$trimmedQuery\"",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = TraomGold,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(32.dp).testTag("community_mention_panel_close"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close mentions",
            tint = TraomTextSecondary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      HorizontalDivider(color = TraomBorder)

      when {
        candidates.isEmpty() -> {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = null,
              tint = TraomGold,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = "Only travelers you follow (or who follow you) can be @mentioned in Community Chat.",
              style = MaterialTheme.typography.bodySmall,
              color = TraomTextSecondary,
            )
          }
        }
        filtered.isEmpty() -> {
          Text(
            text = "No followed traveler matches \"@$trimmedQuery\". Only followers & following can be mentioned.",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          )
        }
        else -> {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 196.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
          ) {
            items(filtered, key = { "community_mention_${it.uid}" }) { candidate ->
              val isPicked = candidate.uid in alreadySelectedUids
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onSelectCandidate(candidate) }
                    .background(if (isPicked) TraomGoldSoft.copy(alpha = 0.45f) else TraomSurfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("community_mention_option_${candidate.uid}"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TraomAvatarBadge(
                  initials = candidate.initials,
                  photoBase64 = candidate.photoBase64,
                  size = 34.dp,
                  highlighted = isPicked,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = candidate.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "@${candidate.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TraomGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                  color =
                    if (candidate.relationshipLabel == "Mutual") TraomGoldSoft
                    else TraomSurface,
                  shape = RoundedCornerShape(999.dp),
                  border =
                    BorderStroke(
                      0.8.dp,
                      if (candidate.relationshipLabel == "Mutual") TraomGold.copy(alpha = 0.65f)
                      else TraomBorder,
                    ),
                ) {
                  Text(
                    text = candidate.relationshipLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color =
                      if (candidate.relationshipLabel == "Mutual") TraomGold
                      else TraomTextSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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

@Composable
fun CommunitySelectedMentionsStrip(
  selectedMentions: List<StoryMentionCandidate>,
  onRemoveMention: (StoryMentionCandidate) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (selectedMentions.isEmpty()) return
  LazyRow(
    modifier =
      modifier
        .fillMaxWidth()
        .background(TraomSurfaceElevated.copy(alpha = 0.5f))
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .testTag("community_selected_mentions_strip"),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    items(selectedMentions, key = { "selected_mention_${it.uid}" }) { candidate ->
      Surface(
        color = TraomGoldSoft,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.8.dp, TraomGold.copy(alpha = 0.7f)),
      ) {
        Row(
          modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "@${candidate.name}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TraomGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Box(
            modifier =
              Modifier.size(18.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { onRemoveMention(candidate) }
                .testTag("community_remove_mention_${candidate.uid}"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Remove @${candidate.name}",
              tint = TraomGold,
              modifier = Modifier.size(12.dp),
            )
          }
        }
      }
    }
  }
}
