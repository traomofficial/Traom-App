package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.util.findSearchHighlightRanges

/**
 * WhatsApp-style top-bar search header for Group Chat and Community Chat.
 * Replaces the standard top bar when the user taps the Search icon, offering
 * live query input, current match counter ("1/5"), and Up/Down arrows to jump
 * between matches directly inside the conversation.
 */
@Composable
fun TraomWhatsAppChatSearchBar(
  query: String,
  onQueryChange: (String) -> Unit,
  onCloseSearch: () -> Unit,
  placeholder: String,
  activeMatchPosition: Int,
  totalMatches: Int,
  onPreviousMatch: () -> Unit,
  onNextMatch: () -> Unit,
  inputTestTag: String,
  clearTestTag: String,
  closeTestTag: String,
  prevTestTag: String,
  nextTestTag: String,
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current
  val focusRequester = remember { FocusRequester() }
  val hasQuery = query.isNotBlank()
  val hasMatches = totalMatches > 0

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .background(TraomSurfaceElevated)
        .heightIn(min = 56.dp)
        .padding(horizontal = 4.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = {
        focusManager.clearFocus()
        onCloseSearch()
      },
      modifier = Modifier.testTag(closeTestTag),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = "Exit search",
        tint = TraomTextPrimary,
      )
    }

    Box(
      modifier = Modifier.weight(1f).padding(vertical = 8.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      if (query.isEmpty()) {
        Text(
          text = placeholder,
          style = MaterialTheme.typography.bodyLarge,
          color = TraomTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      BasicTextField(
        value = query,
        onValueChange = { onQueryChange(it.take(80)) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TraomTextPrimary),
        cursorBrush = SolidColor(TraomGold),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions =
          KeyboardActions(
            onSearch = {
              focusManager.clearFocus()
              if (hasMatches) onPreviousMatch()
            }
          ),
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).testTag(inputTestTag),
      )
    }

    if (hasQuery) {
      Spacer(modifier = Modifier.width(4.dp))
      Surface(
        color = if (hasMatches) TraomGoldSoft else TraomError.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        border =
          BorderStroke(
            0.8.dp,
            if (hasMatches) TraomGold.copy(alpha = 0.7f) else TraomError.copy(alpha = 0.65f),
          ),
      ) {
        Text(
          text = if (hasMatches) "$activeMatchPosition/$totalMatches" else "0/0",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = if (hasMatches) TraomGold else TraomError,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }

      IconButton(
        onClick = onPreviousMatch,
        enabled = hasMatches,
        modifier = Modifier.testTag(prevTestTag),
      ) {
        Icon(
          imageVector = Icons.Filled.KeyboardArrowUp,
          contentDescription = "Previous matching message",
          tint = if (hasMatches) TraomGold else TraomTextSecondary.copy(alpha = 0.4f),
        )
      }

      IconButton(
        onClick = onNextMatch,
        enabled = hasMatches,
        modifier = Modifier.testTag(nextTestTag),
      ) {
        Icon(
          imageVector = Icons.Filled.KeyboardArrowDown,
          contentDescription = "Next matching message",
          tint = if (hasMatches) TraomGold else TraomTextSecondary.copy(alpha = 0.4f),
        )
      }

      IconButton(
        onClick = { onQueryChange("") },
        modifier = Modifier.testTag(clearTestTag),
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = "Clear search query",
          tint = TraomTextSecondary,
          modifier = Modifier.size(19.dp),
        )
      }
    }
  }
}

/**
 * Highlights all substrings in [text] that match tokens in [query] with TRAOM gold accents.
 */
@Composable
fun rememberHighlightedChatText(
  text: String,
  query: String,
): AnnotatedString =
  remember(text, query) {
    val ranges = findSearchHighlightRanges(text, query)
    if (ranges.isEmpty()) {
      AnnotatedString(text)
    } else {
      buildAnnotatedString {
        append(text)
        ranges.forEach { range ->
          addStyle(
            style =
              SpanStyle(
                background = TraomGold.copy(alpha = 0.34f),
                color = TraomTextPrimary,
                fontWeight = FontWeight.Bold,
              ),
            start = range.first,
            end = range.last + 1,
          )
        }
      }
    }
  }
