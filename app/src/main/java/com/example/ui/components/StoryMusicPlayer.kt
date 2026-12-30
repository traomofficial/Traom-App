package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

const val STORY_CLIP_MIN_MS = 5_000L
const val STORY_CLIP_DURATION_MS = 15_000L
const val STORY_CLIP_DURATION_30S_MS = 30_000L
const val STORY_CLIP_DURATION_45S_MS = 45_000L
const val STORY_CLIP_DURATION_60S_MS = 60_000L
const val STORY_CLIP_DURATION_90S_MS = 60_000L
const val STORY_MAX_DURATION_MS = 60_000L
const val STORY_CLIP_FULL_SENTINEL_MS = 3_600_000L
const val STORY_MUSIC_STYLE_HIDDEN = "hidden"

val INSTAGRAM_CLIP_DURATION_SECONDS: List<Int> =
  listOf(5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 30, 45, 60)

val STORY_DURATION_PRESETS_MS: List<Long> =
  listOf(
    STORY_CLIP_DURATION_MS,
    STORY_CLIP_DURATION_30S_MS,
    STORY_CLIP_DURATION_45S_MS,
    STORY_CLIP_DURATION_60S_MS,
  )

fun clampStoryDurationMs(durationMs: Long): Long =
  durationMs.coerceIn(STORY_CLIP_DURATION_MS, STORY_MAX_DURATION_MS)

fun clampInstagramMusicClipMs(durationMs: Long): Long =
  durationMs.coerceIn(STORY_CLIP_MIN_MS, STORY_MAX_DURATION_MS)

fun nextStoryClipDurationChoice(
  isFullMusicMode: Boolean,
  currentWindowMs: Long,
): Pair<Boolean, Long> {
  if (isFullMusicMode) return false to STORY_CLIP_DURATION_MS
  val nextPreset = STORY_DURATION_PRESETS_MS.firstOrNull { it > currentWindowMs }
  return if (nextPreset != null) {
    false to nextPreset
  } else {
    true to currentWindowMs
  }
}

fun sanitizeStoryMusicStyle(style: String): String =
  when (style) {
    "vinyl", "pill", "card", STORY_MUSIC_STYLE_HIDDEN -> style
    else -> "vinyl"
  }

fun isHiddenStoryMusicStyle(style: String): Boolean =
  style == STORY_MUSIC_STYLE_HIDDEN

fun toggleHiddenStoryMusicStyle(
  currentStyle: String,
  lastVisibleStyle: String = "vinyl",
): String =
  if (currentStyle == STORY_MUSIC_STYLE_HIDDEN) {
    lastVisibleStyle.takeIf { it in listOf("vinyl", "pill", "card") } ?: "vinyl"
  } else {
    STORY_MUSIC_STYLE_HIDDEN
  }

private val IgSheetBg = Color(0xFF18181A)
private val IgSearchBg = Color(0xFF262629)
private val IgMutedText = Color(0xFF9E9EA4)

data class StoryMusicTrack(
  val id: String,
  val title: String,
  val artist: String,
  val vibe: String,
  val category: String,
  val durationLabel: String,
  val durationMs: Long = parseDurationLabelMs(durationLabel),
  val previewUrl: String = "",
  val artworkUrl: String = "",
  val isTrending: Boolean = false,
  val isFullAudioStream: Boolean = false,
)

data class StoryLyricLine(
  val index: Int,
  val startMs: Long,
  val text: String,
  val isEstimatedTimestamp: Boolean = false,
)

data class StoryLyricsResult(
  val lines: List<StoryLyricLine>,
  val durationMs: Long,
  val hasExactTimestamps: Boolean,
)

fun parseDurationLabelMs(label: String): Long {
  val parts = label.trim().split(":")
  if (parts.size == 2) {
    val mins = parts[0].toLongOrNull()
    val secs = parts[1].toLongOrNull()
    if (mins != null && secs != null) {
      val total = (mins * 60L + secs) * 1000L
      if (total > 0L) return total
    }
  }
  return 180_000L
}

fun formatClipTimeMs(ms: Long): String {
  val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
  val mins = totalSec / 60
  val secs = totalSec % 60
  return "$mins:${secs.toString().padStart(2, '0')}"
}

object StoryMusicCatalog {
  val categories: List<String> =
    listOf(
      "For you",
      "Trending",
      "Saved",
      "Bollywood",
      "Punjabi",
      "Haryanvi",
      "Romantic",
      "Lofi",
      "English",
      "Travel",
    )

  fun searchTermForTab(tab: String): String =
    when (tab) {
      "For you" -> "bollywood"
      "Trending" -> "hindi"
      "Bollywood" -> "bollywood"
      "Punjabi" -> "punjabi"
      "Haryanvi" -> "haryanvi"
      "Romantic" -> "romantic hindi"
      "Lofi" -> "lofi"
      "English" -> "pop"
      "Travel" -> "acoustic"
      else -> "bollywood"
    }

  private fun queryPagesForTab(tab: String): List<List<String>> =
    when (tab) {
      "For you" ->
        listOf(
          listOf("Karan Aujla", "Arijit Singh", "Masoom Sharma"),
          listOf("Diljit Dosanjh", "Dhanda Nyoliwala", "Vishal Mishra"),
          listOf("Shubh", "Pritam", "Khasa Aala Chahar"),
          listOf("AP Dhillon", "Shreya Ghoshal", "Bintu Pabra"),
          listOf("Anuv Jain", "Badshah", "Jubin Nautiyal"),
        )
      "Trending" ->
        listOf(
          listOf("bollywood 2026", "Karan Aujla", "Dhanda Nyoliwala"),
          listOf("punjabi hits 2026", "hindi hits", "Masoom Sharma"),
          listOf("Diljit Dosanjh", "Badshah", "Yo Yo Honey Singh"),
          listOf("Shubh", "Anirudh Ravichander", "Guru Randhawa"),
          listOf("indian trending songs", "Vishal Mishra", "AP Dhillon"),
        )
      "Bollywood" ->
        listOf(
          listOf("Arijit Singh", "Vishal Mishra", "Pritam"),
          listOf("Shreya Ghoshal", "Atif Aslam", "Jubin Nautiyal"),
          listOf("Sachet Parampara", "Amit Trivedi", "AR Rahman"),
          listOf("Darshan Raval", "Armaan Malik", "B Praak"),
        )
      "Punjabi" ->
        listOf(
          listOf("Karan Aujla", "Diljit Dosanjh", "Shubh"),
          listOf("AP Dhillon", "Sidhu Moose Wala", "Parmish Verma"),
          listOf("Guru Randhawa", "Harrdy Sandhu", "Amrinder Gill"),
          listOf("Jass Manak", "B Praak", "Harnoor"),
        )
      "Haryanvi" ->
        listOf(
          listOf("Masoom Sharma", "Dhanda Nyoliwala", "Khasa Aala Chahar"),
          listOf("Bintu Pabra", "Renuka Panwar", "KP Kundu"),
          listOf("Sumit Goswami", "Gulzaar Chhaniwala", "Raju Punjabi"),
          listOf("KD Desi Rock", "Pranjal Dahiya", "Haryanvi hits"),
        )
      "Romantic" ->
        listOf(
          listOf("Arijit Singh romantic", "Anuv Jain", "Jubin Nautiyal"),
          listOf("Darshan Raval", "Atif Aslam", "Shreya Ghoshal"),
          listOf("Vishal Mishra", "Mohit Chauhan", "Armaan Malik"),
          listOf("Prateek Kuhad", "Sachet Tandon", "Papon"),
        )
      "Lofi" ->
        listOf(
          listOf("Bollywood lofi", "Hindi lofi", "Arijit Singh lofi"),
          listOf("Punjabi lofi", "Slowed reverb hindi", "Indian lofi"),
          listOf("Lofi hip hop", "Chill beats", "Study lofi"),
          listOf("Acoustic hindi", "Unplugged bollywood", "Late night lofi"),
        )
      "English" ->
        listOf(
          listOf("The Weeknd", "Billie Eilish", "Sabrina Carpenter"),
          listOf("Dua Lipa", "Taylor Swift", "Bruno Mars"),
          listOf("Coldplay", "Ed Sheeran", "Post Malone"),
          listOf("Drake", "SZA", "Travis Scott"),
        )
      "Travel" ->
        listOf(
          listOf("Ilahi Arijit Singh", "Lucky Ali", "Prateek Kuhad"),
          listOf("Safarnama", "Mohit Chauhan", "Ritviz"),
          listOf("The Local Train", "When Chai Met Toast", "Amit Trivedi"),
          listOf("Zindagi Na Milegi Dobara", "Yeh Jawaani Hai Deewani", "Road trip hindi"),
        )
      else ->
        listOf(
          listOf("Karan Aujla", "Arijit Singh", "Masoom Sharma"),
          listOf("Diljit Dosanjh", "Dhanda Nyoliwala", "Vishal Mishra"),
        )
    }

  fun totalPagesForTab(tab: String): Int = queryPagesForTab(tab).size

  fun pagedQueriesForTab(tab: String, page: Int, rotationOffset: Int = 0): List<String> {
    val pages = queryPagesForTab(tab)
    if (pages.isEmpty() || page < 0 || page >= pages.size) return emptyList()
    val rotatedIndex = ((page + rotationOffset) % pages.size + pages.size) % pages.size
    val baseQueries = pages[rotatedIndex]
    if (baseQueries.size <= 1) return baseQueries
    val innerShift = (rotationOffset % baseQueries.size + baseQueries.size) % baseQueries.size
    return List(baseQueries.size) { idx -> baseQueries[(idx + innerShift) % baseQueries.size] }
  }

  fun latestQueriesForTab(tab: String): List<String> = pagedQueriesForTab(tab, 0)

  val tracks: List<StoryMusicTrack> =
    listOf(
      // For you & Instagram Trending 2025/2026 Indian tracks (official studio titles)
      StoryMusicTrack(
        id = "ig_ashke_aujla",
        title = "Ashke",
        artist = "Karan Aujla, MXRCI",
        vibe = "AUJLA SZN 1 • 2026",
        category = "Punjabi",
        durationLabel = "3:04",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "ig_do_numbari",
        title = "Do Numbari",
        artist = "Dhanda Nyoliwala",
        vibe = "Haryanvi Trending • 2026",
        category = "Haryanvi",
        durationLabel = "3:14",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "ig_yaari_masoom",
        title = "Yaari",
        artist = "Masoom Sharma",
        vibe = "Haryanvi Trending • 2025",
        category = "Haryanvi",
        durationLabel = "2:50",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "ig_for_a_reason",
        title = "For A Reason",
        artist = "Karan Aujla, Ikky",
        vibe = "Punjabi Trending • 2025",
        category = "Punjabi",
        durationLabel = "3:18",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "ig_gun_gulaab",
        title = "Gun & Gulaab",
        artist = "Mitta Ror, Swara Verma",
        vibe = "Haryanvi Trending",
        category = "For you",
        durationLabel = "3:12",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "ig_old_money",
        title = "Old Money",
        artist = "Khasa Aala Chahar",
        vibe = "Haryanvi Hits",
        category = "Haryanvi",
        durationLabel = "3:28",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "ig_behja",
        title = "Behja",
        artist = "Parmish Verma",
        vibe = "Punjabi Trending",
        category = "Punjabi",
        durationLabel = "3:18",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "ig_burst_mode",
        title = "Burst Mode",
        artist = "Bintu Pabra",
        vibe = "Haryanvi Trending",
        category = "Haryanvi",
        durationLabel = "2:54",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "ig_wake_up",
        title = "Wake Up",
        artist = "Krish Rao",
        vibe = "Haryanvi Hits",
        category = "Haryanvi",
        durationLabel = "2:46",
      ),
      StoryMusicTrack(
        id = "ig_hold_on",
        title = "Hold On",
        artist = "The VIJU",
        vibe = "Punjabi Chill",
        category = "Punjabi",
        durationLabel = "2:28",
      ),
      StoryMusicTrack(
        id = "ig_no_favours",
        title = "No Favours",
        artist = "Dhanda Nyoliwala",
        vibe = "Haryanvi Drill",
        category = "Haryanvi",
        durationLabel = "3:00",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "ig_lambarghini",
        title = "Lambarghini",
        artist = "Harsimran",
        vibe = "Punjabi Hits",
        category = "Punjabi",
        durationLabel = "3:59",
      ),
      StoryMusicTrack(
        id = "ig_kaala_ghoda",
        title = "Kaala Ghoda",
        artist = "Amrit Maan",
        vibe = "Punjabi Vibe",
        category = "Punjabi",
        durationLabel = "3:52",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "bollywood_ilahi",
        title = "Ilahi",
        artist = "Arijit Singh",
        vibe = "Yeh Jawaani Hai Deewani",
        category = "Bollywood",
        durationLabel = "3:48",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "bollywood_safarnama",
        title = "Safarnama",
        artist = "Lucky Ali",
        vibe = "Tamasha",
        category = "Bollywood",
        durationLabel = "4:11",
      ),
      StoryMusicTrack(
        id = "bollywood_sooraj_dooba",
        title = "Sooraj Dooba Hain",
        artist = "Arijit Singh",
        vibe = "Roy",
        category = "Bollywood",
        durationLabel = "4:24",
      ),
      StoryMusicTrack(
        id = "bollywood_kabira",
        title = "Kabira",
        artist = "Tochi Raina & Rekha Bhardwaj",
        vibe = "Bollywood Travel",
        category = "Bollywood",
        durationLabel = "3:43",
      ),
      StoryMusicTrack(
        id = "romantic_kesariya",
        title = "Kesariya",
        artist = "Arijit Singh",
        vibe = "Brahmastra",
        category = "Romantic",
        durationLabel = "4:28",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "romantic_raataan_lambiyan",
        title = "Raataan Lambiyan",
        artist = "Jubin Nautiyal & Asees Kaur",
        vibe = "Shershaah",
        category = "Romantic",
        durationLabel = "3:50",
      ),
      StoryMusicTrack(
        id = "romantic_tum_hi_ho",
        title = "Tum Hi Ho",
        artist = "Arijit Singh",
        vibe = "Aashiqui 2",
        category = "Romantic",
        durationLabel = "4:22",
      ),
      StoryMusicTrack(
        id = "romantic_apna_bana_le",
        title = "Apna Bana Le",
        artist = "Arijit Singh",
        vibe = "Bhediya",
        category = "Romantic",
        durationLabel = "4:21",
      ),
      StoryMusicTrack(
        id = "punjabi_lover",
        title = "Lover",
        artist = "Diljit Dosanjh",
        vibe = "MoonChild Era",
        category = "Punjabi",
        durationLabel = "3:10",
        isTrending = true,
      ),
      StoryMusicTrack(
        id = "punjabi_excuses",
        title = "Excuses",
        artist = "AP Dhillon",
        vibe = "Punjabi Drive",
        category = "Punjabi",
        durationLabel = "2:56",
      ),
      StoryMusicTrack(
        id = "punjabi_softly",
        title = "Softly",
        artist = "Karan Aujla",
        vibe = "Making Memories",
        category = "Punjabi",
        durationLabel = "2:35",
      ),
      StoryMusicTrack(
        id = "haryanvi_52_gaj",
        title = "52 Gaj Ka Daman",
        artist = "Renuka Panwar",
        vibe = "Haryanvi Hit",
        category = "Haryanvi",
        durationLabel = "3:12",
      ),
      StoryMusicTrack(
        id = "haryanvi_gypsy",
        title = "Gypsy",
        artist = "GD Kaur",
        vibe = "Balam Thanedar",
        category = "Haryanvi",
        durationLabel = "3:05",
      ),
      StoryMusicTrack(
        id = "english_blinding_lights",
        title = "Blinding Lights",
        artist = "The Weeknd",
        vibe = "After Hours",
        category = "English",
        durationLabel = "3:20",
      ),
      StoryMusicTrack(
        id = "english_night_changes",
        title = "Night Changes",
        artist = "One Direction",
        vibe = "Four",
        category = "English",
        durationLabel = "3:46",
      ),
      StoryMusicTrack(
        id = "english_levitating",
        title = "Levitating",
        artist = "Dua Lipa",
        vibe = "Future Nostalgia",
        category = "English",
        durationLabel = "3:23",
      ),
      StoryMusicTrack(
        id = "nineties_pehla_nasha",
        title = "Pehla Nasha",
        artist = "Udit Narayan",
        vibe = "90s Evergreen",
        category = "90s",
        durationLabel = "4:52",
      ),
      StoryMusicTrack(
        id = "nineties_tujhe_dekha",
        title = "Tujhe Dekha To",
        artist = "Kumar Sanu & Lata Mangeshkar",
        vibe = "DDLJ 90s",
        category = "90s",
        durationLabel = "5:02",
      ),
      StoryMusicTrack(
        id = "nineties_chaiyya",
        title = "Chaiyya Chaiyya",
        artist = "Sukhwinder Singh",
        vibe = "Dil Se 90s",
        category = "90s",
        durationLabel = "6:54",
      ),
      StoryMusicTrack(
        id = "theme_dil_chahta_hai",
        title = "Dil Chahta Hai",
        artist = "Shankar-Ehsaan-Loy",
        vibe = "Friendship Theme",
        category = "Theme Songs",
        durationLabel = "5:11",
      ),
      StoryMusicTrack(
        id = "theme_senorita",
        title = "Senorita",
        artist = "Shankar-Ehsaan-Loy",
        vibe = "ZNMD Roadtrip Theme",
        category = "Theme Songs",
        durationLabel = "3:51",
      ),
      StoryMusicTrack(
        id = "theme_interstellar",
        title = "Cornfield Chase",
        artist = "Hans Zimmer",
        vibe = "Mountain Travel Theme",
        category = "Theme Songs",
        durationLabel = "2:06",
      ),
    )

  fun findByTitle(title: String): StoryMusicTrack? {
    val clean = title.trim()
    if (clean.isEmpty()) return null
    return tracks.firstOrNull { it.title.equals(clean, ignoreCase = true) }
      ?: tracks.firstOrNull { it.title.contains(clean, ignoreCase = true) }
  }
}

object StoryLyricsApi {
  private val lyricsCache = ConcurrentHashMap<String, StoryLyricsResult>()
  private val lrcLineRegex = Regex("""^\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]\s*(.*)$""")

  private fun cacheKey(title: String, artist: String): String =
    "${title.trim().lowercase()}|${artist.trim().lowercase()}"

  fun cachedLyrics(title: String, artist: String): StoryLyricsResult? =
    lyricsCache[cacheKey(title, artist)]

  suspend fun fetchLyrics(
    title: String,
    artist: String = "",
    fallbackDurationMs: Long = 180_000L,
  ): StoryLyricsResult? =
    withContext(Dispatchers.IO) {
      val cleanTitle = title.trim()
      if (cleanTitle.isBlank()) return@withContext null
      val key = cacheKey(cleanTitle, artist)
      lyricsCache[key]?.let { return@withContext it }

      val primaryArtist =
        artist
          .split(",", "&", "feat.", "Feat.")
          .firstOrNull()
          ?.trim()
          .orEmpty()
      val query = listOf(cleanTitle, primaryArtist).filter { it.isNotBlank() }.joinToString(" ")
      val rawList =
        fetchLrcLib("https://lrclib.net/api/search?q=${URLEncoder.encode(query, "UTF-8")}")
          .ifEmpty {
            fetchLrcLib("https://lrclib.net/api/search?track_name=${URLEncoder.encode(cleanTitle, "UTF-8")}")
          }
      if (rawList.isEmpty()) return@withContext null

      val best =
        rawList.firstOrNull { !it.optString("syncedLyrics").isNullOrBlank() }
          ?: rawList.firstOrNull { !it.optString("plainLyrics").isNullOrBlank() }
          ?: return@withContext null

      val rawDurationSec = best.optDouble("duration", 0.0)
      val detectedDurationMs =
        if (rawDurationSec > 10.0) (rawDurationSec * 1000.0).toLong()
        else fallbackDurationMs.coerceAtLeast(30_000L)

      val synced = best.optString("syncedLyrics").trim()
      val plain = best.optString("plainLyrics").trim()

      val result =
        if (synced.isNotBlank()) {
          val parsed = parseSyncedLrc(synced)
          if (parsed.isNotEmpty()) {
            StoryLyricsResult(
              lines = parsed,
              durationMs = maxOf(detectedDurationMs, parsed.last().startMs + 8_000L),
              hasExactTimestamps = true,
            )
          } else {
            buildPlainLyricsResult(plain, detectedDurationMs)
          }
        } else {
          buildPlainLyricsResult(plain, detectedDurationMs)
        }

      if (result.lines.isNotEmpty()) {
        lyricsCache[key] = result
        result
      } else {
        null
      }
    }

  internal fun parseSyncedLrc(synced: String): List<StoryLyricLine> {
    val result = mutableListOf<StoryLyricLine>()
    var idx = 0
    synced.lineSequence().forEach { rawLine ->
      val match = lrcLineRegex.matchEntire(rawLine.trim()) ?: return@forEach
      val mins = match.groupValues[1].toLongOrNull() ?: 0L
      val secs = match.groupValues[2].toLongOrNull() ?: 0L
      val fracRaw = match.groupValues[3]
      val millis =
        when (fracRaw.length) {
          0 -> 0L
          1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
          2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
          else -> fracRaw.take(3).toLongOrNull() ?: 0L
        }
      val text = match.groupValues[4].trim()
      if (text.isNotBlank()) {
        val timeMs = (mins * 60_000L) + (secs * 1_000L) + millis
        result += StoryLyricLine(index = idx++, startMs = timeMs, text = text, isEstimatedTimestamp = false)
      }
    }
    return result
  }

  internal fun buildPlainLyricsResult(plain: String, durationMs: Long): StoryLyricsResult {
    val lines =
      plain
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .toList()
    if (lines.isEmpty()) {
      return StoryLyricsResult(emptyList(), durationMs, hasExactTimestamps = false)
    }
    val usableStartMs = 4_000L.coerceAtMost(durationMs / 10L)
    val usableSpanMs = (durationMs - usableStartMs - 6_000L).coerceAtLeast(15_000L)
    val mapped =
      lines.mapIndexed { idx, lineText ->
        val fraction = if (lines.size <= 1) 0f else idx.toFloat() / (lines.size - 1).toFloat()
        val timeMs = usableStartMs + (fraction * usableSpanMs).toLong()
        StoryLyricLine(
          index = idx,
          startMs = (timeMs / 1000L) * 1000L,
          text = lineText,
          isEstimatedTimestamp = true,
        )
      }
    return StoryLyricsResult(
      lines = mapped,
      durationMs = durationMs,
      hasExactTimestamps = false,
    )
  }

  private fun fetchLrcLib(endpoint: String): List<JSONObject> {
    var conn: HttpURLConnection? = null
    return runCatching {
      conn =
        (URL(endpoint).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 5000
          readTimeout = 5000
          setRequestProperty("Accept", "application/json")
          setRequestProperty("User-Agent", "TRAOM-Android/1.0")
        }
      if (conn?.responseCode != HttpURLConnection.HTTP_OK) return emptyList()
      val body = conn?.inputStream?.bufferedReader()?.use { it.readText() } ?: return emptyList()
      val arr = JSONArray(body)
      buildList {
        for (i in 0 until arr.length()) {
          arr.optJSONObject(i)?.let { add(it) }
        }
      }
    }.getOrElse { emptyList() }.also { conn?.disconnect() }
  }
}

object StoryMusicApi {
  private val previewCache = ConcurrentHashMap<String, String>()
  private val artworkCache = ConcurrentHashMap<String, String>()
  private val fullDurationCache = ConcurrentHashMap<String, Long>()
  private val fullStreamFlagCache = ConcurrentHashMap<String, Boolean>()
  private val tabResultsCache = ConcurrentHashMap<String, List<StoryMusicTrack>>()
  private val itunesQueryCache = ConcurrentHashMap<String, List<StoryMusicTrack>>()

  @Volatile
  private var indiaChartCache: List<StoryMusicTrack> = emptyList()

  private val sessionRotationCounter = java.util.concurrent.atomic.AtomicInteger(0)

  @Volatile
  private var lastRefreshDayKey: String = ""

  @Volatile
  private var lastSessionRefreshMs: Long = 0L

  @Volatile
  private var currentSessionSeed: Int = 0

  private fun currentLocalDayKey(): Pair<String, Int> {
    val cal = java.util.Calendar.getInstance()
    val year = cal.get(java.util.Calendar.YEAR)
    val dayOfYear = cal.get(java.util.Calendar.DAY_OF_YEAR)
    return "$year-$dayOfYear" to (year * 366 + dayOfYear)
  }

  fun shouldAutoRefreshSession(minIntervalMs: Long = 20_000L): Boolean {
    val (dayKey, _) = currentLocalDayKey()
    val now = System.currentTimeMillis()
    return lastRefreshDayKey != dayKey || (now - lastSessionRefreshMs) >= minIntervalMs
  }

  /**
   * Automatically refreshes story music playlists with a fresh daily + per-story rotation
   * (no manual Refresh button required).
   */
  fun beginFreshStoryMusicSession() {
    val (dayKey, dayNumber) = currentLocalDayKey()
    val rotation = sessionRotationCounter.incrementAndGet()
    lastRefreshDayKey = dayKey
    lastSessionRefreshMs = System.currentTimeMillis()
    currentSessionSeed = abs(dayNumber * 31 + rotation * 17)
    tabResultsCache.clear()
    itunesQueryCache.clear()
    indiaChartCache = emptyList()
  }

  fun clearTabCache(tab: String) {
    val prefix = "${tab.trim()}#"
    tabResultsCache.keys.filter { it == tab.trim() || it.startsWith(prefix) }.forEach {
      tabResultsCache.remove(it)
    }
    itunesQueryCache.clear()
    indiaChartCache = emptyList()
  }

  private fun cacheKey(title: String, artist: String): String =
    "${title.trim().lowercase()}|${artist.trim().lowercase()}"

  fun cachedPreviewUrl(title: String, artist: String): String? =
    previewCache[cacheKey(title, artist)]?.takeIf { it.isNotBlank() }

  fun cachedArtworkUrl(title: String, artist: String): String? =
    artworkCache[cacheKey(title, artist)]?.takeIf { it.isNotBlank() }

  fun cachedFullDurationMs(title: String, artist: String): Long? =
    fullDurationCache[cacheKey(title, artist)]?.takeIf { it > 0L }

  fun cachedIsFullAudioStream(title: String, artist: String): Boolean =
    fullStreamFlagCache[cacheKey(title, artist)] == true

  fun invalidateCachedPreview(title: String, artist: String) {
    previewCache.remove(cacheKey(title, artist))
  }

  private val fallbackDiscoveryHosts =
    listOf(
      "https://api.audius.co",
      "https://discoveryprovider.audius.co",
      "https://discoveryprovider2.audius.co",
      "https://discoveryprovider3.audius.co",
    )

  @Volatile
  private var cachedDiscoveryHosts: List<String> = emptyList()

  @Volatile
  private var discoveryFetchedAtMs: Long = 0L

  @Volatile
  private var preferredWorkingHost: String? = null

  private fun resolveHealthyAudiusHosts(): List<String> {
    val now = System.currentTimeMillis()
    if (cachedDiscoveryHosts.isEmpty() || now - discoveryFetchedAtMs > 30L * 60L * 1000L) {
      var conn: HttpURLConnection? = null
      val fetched =
        runCatching {
          conn =
            (URL("https://api.audius.co").openConnection() as HttpURLConnection).apply {
              instanceFollowRedirects = true
              requestMethod = "GET"
              connectTimeout = 5000
              readTimeout = 5000
              setRequestProperty("Accept", "application/json")
              setRequestProperty("User-Agent", "TRAOM-Android/1.0")
            }
          if (conn?.responseCode != HttpURLConnection.HTTP_OK) return@runCatching emptyList()
          val body = conn?.inputStream?.bufferedReader()?.use { it.readText() } ?: return@runCatching emptyList()
          val arr = JSONObject(body).optJSONArray("data") ?: return@runCatching emptyList()
          buildList {
            for (i in 0 until arr.length()) {
              val raw = arr.optString(i).trim().trimEnd('/')
              if (raw.startsWith("https://")) add(raw)
            }
          }
        }.getOrElse { emptyList() }.also { conn?.disconnect() }
      if (fetched.isNotEmpty()) {
        cachedDiscoveryHosts = fetched
        discoveryFetchedAtMs = now
      }
    }
    val preferred = preferredWorkingHost
    return buildList {
      if (!preferred.isNullOrBlank()) add(preferred)
      cachedDiscoveryHosts.forEach { if (it !in this) add(it) }
      fallbackDiscoveryHosts.forEach { if (it !in this) add(it) }
    }.take(5)
  }

  /**
   * Resolves real full-length multi-minute audio from Audius and Internet Archive (archive.org)
   * in parallel first, keeping iTunes only as an ultra-last-resort for legacy already-posted stories.
   */
  suspend fun resolvePreviewUrl(title: String, artist: String = ""): String? {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return null
    val key = cacheKey(cleanTitle, artist)
    previewCache[key]?.let { if (it.isNotBlank()) return it }

    val primaryArtist =
      artist
        .split(",", "&", "feat.", "Feat.", "ft.", "Ft.", "x ", "X ")
        .firstOrNull()
        ?.trim()
        .orEmpty()
    val candidateQueries =
      listOfNotNull(
        listOf(cleanTitle, primaryArtist).filter { it.isNotBlank() }.joinToString(" ").takeIf { it.isNotBlank() },
        cleanTitle,
      ).distinct()

    var results: List<StoryMusicTrack> = emptyList()
    for (q in candidateQueries) {
      val fullHits =
        coroutineScope {
          val audiusDef = async { withTimeoutOrNull(7_000L) { fetchAudiusFullTracks(q, limit = 6) }.orEmpty() }
          val archiveDef = async { withTimeoutOrNull(8_000L) { fetchArchiveOrgFullTracks(q, limit = 6) }.orEmpty() }
          mergeUniqueFullTracks(audiusDef.await() + archiveDef.await(), limit = 10)
        }
      val exactFull =
        fullHits.filter {
          it.title.contains(cleanTitle, ignoreCase = true) || cleanTitle.contains(it.title, ignoreCase = true)
        }
      if (exactFull.isNotEmpty()) {
        results = exactFull
        break
      }
      if (results.isEmpty() && fullHits.isNotEmpty()) {
        results = fullHits
      }
    }
    if (results.none { it.previewUrl.startsWith("http") }) {
      for (q in candidateQueries) {
        results =
          withContext(Dispatchers.IO) {
            fetchItunes(q, country = "IN", limit = 6).ifEmpty {
              fetchItunes(q, country = null, limit = 6)
            }
          }
        if (results.any { it.previewUrl.startsWith("http") }) break
      }
    }

    val best =
      results.firstOrNull {
        it.previewUrl.startsWith("http") && it.title.equals(cleanTitle, ignoreCase = true)
      } ?: results.firstOrNull {
        it.previewUrl.startsWith("http") && it.title.contains(cleanTitle, ignoreCase = true)
      } ?: results.firstOrNull { it.previewUrl.startsWith("http") }

    val url = best?.previewUrl
    if (!url.isNullOrBlank()) {
      previewCache[key] = url
    }
    val art = best?.artworkUrl ?: results.firstOrNull { it.artworkUrl.isNotBlank() }?.artworkUrl
    if (!art.isNullOrBlank()) {
      artworkCache[key] = art
    }
    if (best != null && best.durationMs > 30_000L) {
      fullDurationCache[key] = best.durationMs
    }
    if (best?.isFullAudioStream == true) {
      fullStreamFlagCache[key] = true
    }
    return url
  }

  /**
   * Preloads artwork URLs in parallel only for tracks missing artwork.
   */
  suspend fun preloadMetadata(tracks: List<StoryMusicTrack>): Int =
    withContext(Dispatchers.IO) {
      val missing =
        tracks
          .filter {
            it.artworkUrl.isBlank() && cachedArtworkUrl(it.title, it.artist).isNullOrBlank()
          }
          .take(6)
      if (missing.isEmpty()) return@withContext 0
      var resolvedCount = 0
      coroutineScope {
        missing
          .map { track ->
            async {
              val url = resolvePreviewUrl(track.title, track.artist)
              if (!url.isNullOrBlank() || !cachedArtworkUrl(track.title, track.artist).isNullOrBlank()) {
                resolvedCount++
              }
            }
          }
          .awaitAll()
      }
      resolvedCount
    }

  internal fun mergeStoryMusicTracks(
    tracks: List<StoryMusicTrack>,
    limit: Int = 55,
  ): List<StoryMusicTrack> {
    val byKey = LinkedHashMap<String, StoryMusicTrack>()
    val seenUrls = HashSet<String>()
    for (track in tracks) {
      if (track.title.isBlank() || !track.previewUrl.startsWith("https://")) continue
      val normKey = "${track.title.trim().lowercase()}|${track.artist.trim().lowercase()}"
      val existing = byKey[normKey]
      if (existing == null) {
        if (seenUrls.add(track.previewUrl)) {
          byKey[normKey] = track
        }
      } else if (!existing.isFullAudioStream && track.isFullAudioStream && seenUrls.add(track.previewUrl)) {
        // Upgrade 30s official clip to full-length audio if exact same song has a full stream
        byKey[normKey] = track
      }
      if (byKey.size >= limit * 2) break
    }
    val seenIds = HashSet<String>()
    return byKey.values.take(limit).mapIndexed { idx, track ->
      val safeId =
        if (seenIds.add(track.id)) track.id
        else "${track.id}_${idx}"
      if (safeId == track.id) track else track.copy(id = safeId)
    }
  }

  private fun mergeUniqueFullTracks(
    tracks: List<StoryMusicTrack>,
    limit: Int = 20,
  ): List<StoryMusicTrack> {
    val seenKeys = HashSet<String>()
    val seenUrls = HashSet<String>()
    val result = mutableListOf<StoryMusicTrack>()
    for (track in tracks) {
      if (!track.isFullAudioStream || track.durationMs < 50_000L || !track.previewUrl.startsWith("https://")) {
        continue
      }
      val normKey = "${track.title.trim().lowercase()}|${track.artist.trim().lowercase()}"
      if (seenKeys.add(normKey) && seenUrls.add(track.previewUrl)) {
        result += track
        if (result.size >= limit) break
      }
    }
    return result
  }

  suspend fun fetchTabSongs(tab: String, limit: Int = 55, page: Int = 0): List<StoryMusicTrack> =
    withContext(Dispatchers.IO) {
      val (todayKey, dayNumber) = currentLocalDayKey()
      if (lastRefreshDayKey != todayKey) {
        lastRefreshDayKey = todayKey
        lastSessionRefreshMs = System.currentTimeMillis()
        currentSessionSeed = abs(dayNumber * 31 + sessionRotationCounter.incrementAndGet() * 17)
        tabResultsCache.clear()
        itunesQueryCache.clear()
        indiaChartCache = emptyList()
      }
      val seed = currentSessionSeed.takeIf { it > 0 } ?: abs(dayNumber * 31)
      val cleanTab = tab.trim()
      val cacheKey = "$cleanTab#$page#$seed"
      tabResultsCache[cacheKey]?.let { if (it.size >= 15) return@withContext it }
      val query = StoryMusicCatalog.searchTermForTab(cleanTab)
      val pageQueries = StoryMusicCatalog.pagedQueriesForTab(cleanTab, page, rotationOffset = seed)
      if (pageQueries.isEmpty()) return@withContext emptyList()

      val fetched =
        coroutineScope {
          val indiaChartDeferred =
            if (page == 0 && (cleanTab == "For you" || cleanTab == "Trending")) {
              async { withTimeoutOrNull(8_000L) { fetchAppleIndiaTopSongs(limit = 50) }.orEmpty() }
            } else {
              null
            }

          // Fetch 3 high-yield artist/genre queries (limit=25 each) with a gentle stagger to stay well under iTunes rate limits
          val itunesDeferredList =
            pageQueries.mapIndexed { idx, q ->
              async {
                if (idx > 0) delay(idx * 120L)
                withTimeoutOrNull(8_500L) {
                  fetchItunes(query = q, country = "IN", limit = 25)
                }.orEmpty()
              }
            }

          // Fetch full-length multi-minute tracks from Audius on page 0 (or Archive.org on deeper pages)
          val extraFullDeferred =
            async {
              withTimeoutOrNull(8_000L) {
                if (page == 0) {
                  when (cleanTab) {
                    "For you" -> fetchAudiusFullTracks("bollywood", limit = 20)
                    "Trending" -> fetchAudiusTrendingTracks(limit = 20)
                    else -> fetchAudiusFullTracks(query, limit = 20)
                  }
                } else if (page == 1) {
                  fetchArchiveOrgFullTracks(query, limit = 12, categoryLabel = cleanTab)
                } else {
                  emptyList()
                }
              }.orEmpty()
            }

          val rawChartTracks = indiaChartDeferred?.await().orEmpty()
          val rng = java.util.Random(seed.toLong() * 31L + cleanTab.hashCode().toLong() + page * 101L)
          val chartTracks =
            if (rawChartTracks.size > 6) {
              val topPool = rawChartTracks.take(18).toMutableList().apply { shuffle(rng) }
              val restPool = rawChartTracks.drop(18).toMutableList().apply { shuffle(rng) }
              topPool + restPool
            } else {
              rawChartTracks
            }
          val itunesBatches =
            itunesDeferredList.awaitAll().map { batch ->
              if (batch.size > 4) {
                val head = batch.take(10).toMutableList().apply { shuffle(rng) }
                val tail = batch.drop(10).toMutableList().apply { shuffle(rng) }
                head + tail
              } else {
                batch
              }
            }
          val extraFullTracks = extraFullDeferred.await().toMutableList().apply { shuffle(rng) }

          // Interleave artist batches round-robin so every artist/sub-genre appears right from the top
          val interleavedLatest = mutableListOf<StoryMusicTrack>()
          val maxBatchLen = itunesBatches.maxOfOrNull { it.size } ?: 0
          for (idx in 0 until maxBatchLen) {
            for (batch in itunesBatches) {
              if (idx < batch.size) interleavedLatest += batch[idx]
            }
          }

          val combined =
            when (cleanTab) {
              "Trending" -> chartTracks + interleavedLatest + extraFullTracks
              "Lofi" -> extraFullTracks.take(10) + interleavedLatest + extraFullTracks.drop(10)
              else -> interleavedLatest + chartTracks + extraFullTracks
            }
          val merged = mergeStoryMusicTracks(combined, limit = limit)
          if (merged.size >= 15) {
            merged
          } else {
            // Resilience fallback when iTunes temporarily rate-limits or times out: blend global store, India RSS, and Archive.org
            val globalFallbackDef =
              async {
                withTimeoutOrNull(8_000L) {
                  fetchItunes(query = pageQueries.firstOrNull() ?: query, country = null, limit = 30)
                }.orEmpty()
              }
            val chartFallbackDef =
              async {
                if (chartTracks.isEmpty() && page == 0 && cleanTab in listOf("For you", "Trending", "Bollywood", "Punjabi")) {
                  withTimeoutOrNull(7_000L) { fetchAppleIndiaTopSongs(limit = 40) }.orEmpty()
                } else {
                  emptyList()
                }
              }
            val archiveFallbackDef =
              async {
                withTimeoutOrNull(8_000L) {
                  fetchArchiveOrgFullTracks(query, limit = 20, categoryLabel = cleanTab)
                }.orEmpty()
              }
            mergeStoryMusicTracks(
              merged + globalFallbackDef.await() + chartFallbackDef.await() + archiveFallbackDef.await(),
              limit = limit,
            )
          }
        }

      if (fetched.size >= 15) tabResultsCache[cacheKey] = fetched
      fetched
    }

  suspend fun searchSongs(query: String, limit: Int = 45): List<StoryMusicTrack> =
    withContext(Dispatchers.IO) {
      val clean = query.trim()
      if (clean.isBlank()) return@withContext emptyList()
      // Search latest official Apple iTunes India catalog + Audius & Internet Archive full-length audio in parallel
      val primary =
        coroutineScope {
          val itunesInDef =
            async { withTimeoutOrNull(8_500L) { fetchItunes(clean, country = "IN", limit = 35) }.orEmpty() }
          val audiusDef =
            async { withTimeoutOrNull(8_000L) { fetchAudiusFullTracks(clean, limit = 18) }.orEmpty() }
          val archiveDef =
            async {
              withTimeoutOrNull(8_500L) {
                fetchArchiveOrgFullTracks(clean, limit = 10, categoryLabel = "Search")
              }.orEmpty()
            }
          val itunesHits = itunesInDef.await()
          val fullHits = audiusDef.await() + archiveDef.await()
          val exactFull =
            fullHits.filter {
              it.title.contains(clean, ignoreCase = true) || it.artist.contains(clean, ignoreCase = true)
            }
          val otherFull = fullHits.filterNot { it in exactFull }
          mergeStoryMusicTracks(itunesHits + exactFull + otherFull, limit = limit)
        }
      if (primary.size >= 15) {
        primary
      } else {
        // Blend global iTunes hits when India store returns sparse results (international or niche queries)
        val globalHits = withTimeoutOrNull(8_000L) { fetchItunes(clean, country = null, limit = 30) }.orEmpty()
        mergeStoryMusicTracks(primary + globalHits, limit = limit)
      }
    }

  suspend fun fetchAudiusTrendingTracks(limit: Int = 20): List<StoryMusicTrack> =
    withContext(Dispatchers.IO) {
      fetchAudiusPath("/v1/tracks/trending?app_name=TRAOM&limit=$limit")
    }

  suspend fun fetchAudiusFullTracks(query: String, limit: Int = 18): List<StoryMusicTrack> =
    withContext(Dispatchers.IO) {
      val encoded = URLEncoder.encode(query.ifBlank { "bollywood" }, "UTF-8")
      fetchAudiusPath("/v1/tracks/search?query=$encoded&app_name=TRAOM&limit=$limit")
    }

  private data class ArchiveSearchDoc(
    val identifier: String,
    val title: String,
    val creator: String,
  )

  private fun JSONObject.optFirstText(key: String): String {
    val arr = optJSONArray(key)
    if (arr != null && arr.length() > 0) {
      return arr.optString(0).trim()
    }
    return optString(key).trim()
  }

  private fun queryArchiveSearchDocs(luceneQuery: String, rows: Int = 10): List<ArchiveSearchDoc> {
    var conn: HttpURLConnection? = null
    return runCatching {
      val encodedQ = URLEncoder.encode(luceneQuery, "UTF-8")
      val endpoint =
        "https://archive.org/advancedsearch.php?q=$encodedQ&fl[]=identifier&fl[]=title&fl[]=creator&sort[]=downloads+desc&rows=$rows&output=json"
      conn =
        (URL(endpoint).openConnection() as HttpURLConnection).apply {
          instanceFollowRedirects = true
          requestMethod = "GET"
          connectTimeout = 7_000
          readTimeout = 8_000
          setRequestProperty("Accept", "application/json")
          setRequestProperty("User-Agent", "TRAOM-Android/1.0")
        }
      if (conn?.responseCode != HttpURLConnection.HTTP_OK) return@runCatching emptyList()
      val body = conn?.inputStream?.bufferedReader()?.use { it.readText() } ?: return@runCatching emptyList()
      val docs = JSONObject(body).optJSONObject("response")?.optJSONArray("docs") ?: return@runCatching emptyList()
      buildList {
        for (i in 0 until docs.length()) {
          val obj = docs.optJSONObject(i) ?: continue
          val id = obj.optString("identifier").trim()
          if (id.isBlank()) continue
          add(
            ArchiveSearchDoc(
              identifier = id,
              title = obj.optFirstText("title").ifBlank { id },
              creator = obj.optFirstText("creator").ifBlank { "Artist" },
            )
          )
        }
      }
    }.getOrElse { emptyList() }.also { conn?.disconnect() }
  }

  private fun fetchArchiveItemMp3Tracks(
    doc: ArchiveSearchDoc,
    categoryLabel: String,
    maxPerItem: Int = 3,
  ): List<StoryMusicTrack> {
    var conn: HttpURLConnection? = null
    return runCatching {
      val endpoint = "https://archive.org/metadata/${URLEncoder.encode(doc.identifier, "UTF-8")}/files"
      conn =
        (URL(endpoint).openConnection() as HttpURLConnection).apply {
          instanceFollowRedirects = true
          requestMethod = "GET"
          connectTimeout = 7_000
          readTimeout = 8_000
          setRequestProperty("Accept", "application/json")
          setRequestProperty("User-Agent", "TRAOM-Android/1.0")
        }
      if (conn?.responseCode != HttpURLConnection.HTTP_OK) return@runCatching emptyList()
      val body = conn?.inputStream?.bufferedReader()?.use { it.readText() } ?: return@runCatching emptyList()
      val root = JSONObject(body)
      val files = root.optJSONArray("result") ?: root.optJSONArray("files") ?: return@runCatching emptyList()

      val rawMp3Files = mutableListOf<JSONObject>()
      for (i in 0 until files.length()) {
        val f = files.optJSONObject(i) ?: continue
        val name = f.optString("name").trim()
        if (!name.endsWith(".mp3", ignoreCase = true)) continue
        rawMp3Files += f
      }
      if (rawMp3Files.isEmpty()) return@runCatching emptyList()

      val hasStandardMp3 = rawMp3Files.any { !it.optString("name").endsWith("_64kb.mp3", ignoreCase = true) }
      val spokenWordHints = listOf("interview", "lecture", "podcast", "speech", "audiobook", "chapter", "sermon", "news")
      val artworkUrl = "https://archive.org/services/img/${doc.identifier}"
      val results = mutableListOf<StoryMusicTrack>()

      for (f in rawMp3Files) {
        if (results.size >= maxPerItem) break
        val fileName = f.optString("name").trim()
        if (hasStandardMp3 && fileName.endsWith("_64kb.mp3", ignoreCase = true)) continue
        val lowerName = fileName.lowercase()
        if (spokenWordHints.any { lowerName.contains(it) }) continue

        val lengthSec = parseArchiveLengthSeconds(f.optString("length"))
        if (lengthSec !in 60L..480L) continue
        val sizeBytes = f.optString("size").toLongOrNull() ?: f.optLong("size", 0L)
        if (sizeBytes > 14_500_000L || (sizeBytes in 1L..199_999L)) continue

        val encodedPath = encodeArchivePath(fileName)
        val streamUrl = "https://archive.org/download/${doc.identifier}/$encodedPath"
        if (streamUrl.length > 2000) continue

        val trackTitle =
          cleanArchiveTrackTitle(
            rawTitle = f.optFirstText("title"),
            fileName = fileName,
            albumFallback = doc.title,
          )
        if (trackTitle.isBlank()) continue
        val trackArtist =
          f.optFirstText("artist")
            .ifBlank { f.optFirstText("creator") }
            .ifBlank { doc.creator }
            .ifBlank { "Artist" }
        val albumLabel = f.optFirstText("album").ifBlank { doc.title }.take(60)
        val fullMs = lengthSec * 1000L
        val key = cacheKey(trackTitle, trackArtist)
        previewCache[key] = streamUrl
        fullDurationCache[key] = fullMs
        fullStreamFlagCache[key] = true
        artworkCache[key] = artworkUrl

        results +=
          StoryMusicTrack(
            id = "ia_${doc.identifier}_${results.size}",
            title = trackTitle.take(80),
            artist = trackArtist.take(80),
            vibe = albumLabel.ifBlank { categoryLabel },
            category = categoryLabel.take(30),
            durationLabel = formatClipTimeMs(fullMs),
            durationMs = fullMs,
            previewUrl = streamUrl,
            artworkUrl = artworkUrl,
            isTrending = results.isEmpty(),
            isFullAudioStream = true,
          )
      }
      results
    }.getOrElse { emptyList() }.also { conn?.disconnect() }
  }

  suspend fun fetchArchiveOrgFullTracks(
    query: String,
    limit: Int = 18,
    categoryLabel: String = "Music",
  ): List<StoryMusicTrack> =
    withContext(Dispatchers.IO) {
      val cleanTokens =
        query
          .replace(Regex("""["():\[\]{}+!^~*?\\/]"""), " ")
          .trim()
          .split(Regex("\\s+"))
          .filter { it.length >= 2 }
          .take(4)
      if (cleanTokens.isEmpty()) return@withContext emptyList()
      val andClause = cleanTokens.joinToString(" AND ")
      val strictQuery = """mediatype:audio AND format:("VBR MP3" OR "MP3") AND ($andClause)"""
      val strictDocs = queryArchiveSearchDocs(strictQuery, rows = 10)
      val docs =
        if (strictDocs.size >= 3 || cleanTokens.size == 1) {
          strictDocs
        } else {
          val orClause = cleanTokens.joinToString(" OR ")
          val broadQuery = """mediatype:audio AND format:("VBR MP3" OR "MP3") AND ($orClause)"""
          (strictDocs + queryArchiveSearchDocs(broadQuery, rows = 10)).distinctBy { it.identifier }
        }
      if (docs.isEmpty()) return@withContext emptyList()
      val extracted =
        coroutineScope {
          docs
            .take(8)
            .map { doc -> async { fetchArchiveItemMp3Tracks(doc, categoryLabel = categoryLabel, maxPerItem = 3) } }
            .awaitAll()
            .flatten()
        }
      mergeUniqueFullTracks(extracted, limit = limit)
    }

  private suspend fun fetchArchiveOrgMusicCollection(
    limit: Int = 18,
    categoryLabel: String = "Music",
  ): List<StoryMusicTrack> =
    withContext(Dispatchers.IO) {
      val docs =
        queryArchiveSearchDocs(
          luceneQuery = """mediatype:audio AND collection:audio_music AND format:("VBR MP3" OR "MP3")""",
          rows = 10,
        )
      if (docs.isEmpty()) return@withContext emptyList()
      val extracted =
        coroutineScope {
          docs
            .take(8)
            .map { doc -> async { fetchArchiveItemMp3Tracks(doc, categoryLabel = categoryLabel, maxPerItem = 3) } }
            .awaitAll()
            .flatten()
        }
      mergeUniqueFullTracks(extracted, limit = limit)
    }

  private fun fetchAudiusPath(pathWithQuery: String): List<StoryMusicTrack> {
    val hosts = resolveHealthyAudiusHosts()
    for (host in hosts) {
      val endpoint = "$host$pathWithQuery"
      val tracks = fetchAudiusFromHost(host = host, endpoint = endpoint)
      if (tracks.isNotEmpty()) {
        preferredWorkingHost = host
        return tracks
      }
    }
    return emptyList()
  }

  private fun fetchAudiusFromHost(host: String, endpoint: String): List<StoryMusicTrack> {
    var conn: HttpURLConnection? = null
    return runCatching {
      conn =
        (URL(endpoint).openConnection() as HttpURLConnection).apply {
          instanceFollowRedirects = true
          requestMethod = "GET"
          connectTimeout = 6000
          readTimeout = 7000
          setRequestProperty("Accept", "application/json")
          setRequestProperty("User-Agent", "TRAOM-Android/1.0")
        }
      if (conn?.responseCode != HttpURLConnection.HTTP_OK) return@runCatching emptyList()
      val body = conn?.inputStream?.bufferedReader()?.use { it.readText() } ?: return@runCatching emptyList()
      val arr = JSONObject(body).optJSONArray("data") ?: return@runCatching emptyList()
      val list = mutableListOf<StoryMusicTrack>()
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        if (!obj.optBoolean("is_streamable", true)) continue
        val trackId = obj.optString("id").trim()
        val title = obj.optString("title").trim()
        val artistName = obj.optJSONObject("user")?.optString("name")?.trim().orEmpty().ifBlank { "Artist" }
        val durationSec = obj.optLong("duration", 0L)
        val rawStream = obj.optJSONObject("stream")?.optString("url")?.trim().orEmpty()
        val streamUrl = resolveAudiusPlayableStreamUrl(host = host, trackId = trackId, rawStreamUrl = rawStream)
        val artwork =
          obj.optJSONObject("artwork")?.optString("480x480").orEmpty()
            .ifBlank { obj.optJSONObject("artwork")?.optString("150x150").orEmpty() }
        val genre = obj.optString("genre").ifBlank { "Music" }
        // Require real full-length songs (50s..15m) so users ALWAYS get playable multi-minute tracks (not 2h DJ sets)
        if (title.isNotBlank() && streamUrl.startsWith("https://") && streamUrl.length <= 2000 && durationSec in 50L..900L) {
          val fullMs = durationSec * 1000L
          val key = cacheKey(title, artistName)
          previewCache[key] = streamUrl
          fullDurationCache[key] = fullMs
          fullStreamFlagCache[key] = true
          if (artwork.isNotBlank()) artworkCache[key] = artwork
          list +=
            StoryMusicTrack(
              id = "audius_$trackId",
              title = title.take(80),
              artist = artistName.take(80),
              vibe = genre.take(40),
              category = genre.take(30),
              durationLabel = formatClipTimeMs(fullMs),
              durationMs = fullMs,
              previewUrl = streamUrl,
              artworkUrl = artwork,
              isTrending = i < 4,
              isFullAudioStream = true,
            )
        }
      }
      list
    }.getOrElse { emptyList() }.also { conn?.disconnect() }
  }

  private fun fetchAppleIndiaTopSongs(limit: Int = 50): List<StoryMusicTrack> {
    val safeLimit = limit.coerceIn(5, 60)
    if (indiaChartCache.size >= safeLimit) {
      return indiaChartCache.take(safeLimit)
    }
    var conn: HttpURLConnection? = null
    return runCatching {
      val endpoint = "https://itunes.apple.com/in/rss/topsongs/limit=$safeLimit/json"
      conn =
        (URL(endpoint).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 7_500
          readTimeout = 8_000
          setRequestProperty("Accept", "application/json")
          setRequestProperty("User-Agent", "TRAOM-Android/1.0")
        }
      if (conn?.responseCode != HttpURLConnection.HTTP_OK) return@runCatching emptyList()
      val body = conn?.inputStream?.bufferedReader()?.use { it.readText() } ?: return@runCatching emptyList()
      val entries = JSONObject(body).optJSONObject("feed")?.optJSONArray("entry") ?: return@runCatching emptyList()
      val list = mutableListOf<StoryMusicTrack>()
      for (i in 0 until entries.length()) {
        val entry = entries.optJSONObject(i) ?: continue
        val trackName = entry.optJSONObject("im:name")?.optString("label")?.trim().orEmpty()
        val artistName = entry.optJSONObject("im:artist")?.optString("label")?.trim().orEmpty()
        if (trackName.isBlank()) continue
        // Skip ringtone / non-music noise entries in RSS
        val lowerTitle = trackName.lowercase()
        if (lowerTitle.contains("ringtone")) continue

        val links = entry.optJSONArray("link")
        var rawPreview = ""
        var durationMs = 180_000L
        if (links != null) {
          for (j in 0 until links.length()) {
            val attrs = links.optJSONObject(j)?.optJSONObject("attributes") ?: continue
            if (attrs.optString("rel") == "enclosure") {
              rawPreview = attrs.optString("href").trim()
              val dur = links.optJSONObject(j)?.optJSONObject("im:duration")?.optString("label")?.toLongOrNull()
              if (dur != null && dur > 30_000L) durationMs = dur
              break
            }
          }
        }
        val preview =
          if (rawPreview.startsWith("http://")) rawPreview.replaceFirst("http://", "https://")
          else rawPreview
        if (!preview.startsWith("https://") || preview.length > 2000) continue

        val images = entry.optJSONArray("im:image")
        val rawArtwork =
          if (images != null && images.length() > 0) {
            images.optJSONObject(images.length() - 1)?.optString("label")?.trim().orEmpty()
          } else {
            ""
          }
        val artwork = rawArtwork.replace("170x170bb", "240x240bb")
        val releaseYear = entry.optJSONObject("im:releaseDate")?.optString("label")?.take(4).orEmpty()
        val genre = entry.optJSONObject("category")?.optJSONObject("attributes")?.optString("label").orEmpty().ifBlank { "India Top" }
        val trackId = entry.optJSONObject("id")?.optJSONObject("attributes")?.optString("im:id").orEmpty().ifBlank { "$i" }

        val key = cacheKey(trackName, artistName)
        previewCache[key] = preview
        if (artwork.isNotBlank()) artworkCache[key] = artwork
        fullDurationCache[key] = durationMs
        val vibeLabel = if (releaseYear.length == 4) "India Top Chart • $releaseYear" else "India Top Chart"
        list +=
          StoryMusicTrack(
            id = "in_chart_$trackId",
            title = trackName.take(80),
            artist = artistName.ifBlank { "Artist" }.take(80),
            vibe = vibeLabel.take(60),
            category = genre.take(30),
            durationLabel = formatClipTimeMs(durationMs),
            durationMs = durationMs,
            previewUrl = preview,
            artworkUrl = artwork,
            isTrending = true,
            isFullAudioStream = false,
          )
      }
      if (list.size > indiaChartCache.size) {
        indiaChartCache = list
      }
      list
    }.getOrElse { emptyList() }.also { conn?.disconnect() }
  }

  private fun fetchItunes(query: String, country: String?, limit: Int): List<StoryMusicTrack> {
    val qKey = "${query.trim().lowercase()}|${country.orEmpty()}|$limit"
    itunesQueryCache[qKey]?.let { if (it.isNotEmpty()) return it }
    var conn: HttpURLConnection? = null
    return runCatching {
      val encoded = URLEncoder.encode(query, "UTF-8")
      val countryParam = if (country != null) "&country=$country" else ""
      val endpoint =
        "https://itunes.apple.com/search?term=$encoded&media=music&entity=song$countryParam&limit=$limit"
      conn =
        (URL(endpoint).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 8_000
          readTimeout = 8_500
          setRequestProperty("Accept", "application/json")
          setRequestProperty("User-Agent", "TRAOM-Android/1.0")
        }
      if (conn?.responseCode != HttpURLConnection.HTTP_OK) return emptyList()
      val body = conn?.inputStream?.bufferedReader()?.use { it.readText() } ?: return emptyList()
      val root = JSONObject(body)
      val arr = root.optJSONArray("results") ?: return emptyList()
      val scored = mutableListOf<Pair<Int, StoryMusicTrack>>()
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val trackName = obj.optString("trackName").trim()
        val artistName = obj.optString("artistName").trim()
        val rawPreview = obj.optString("previewUrl").trim()
        val preview = if (rawPreview.startsWith("http://")) rawPreview.replaceFirst("http://", "https://") else rawPreview
        val rawArtwork = obj.optString("artworkUrl100").trim()
        val artwork = rawArtwork.replace("100x100bb", "240x240bb")
        val trackTimeMs = obj.optLong("trackTimeMillis", 0L)
        val genre = obj.optString("primaryGenreName").ifBlank { "Music" }
        val album = obj.optString("collectionName").ifBlank { genre }
        val releaseYearStr = obj.optString("releaseDate").trim().take(4)
        val releaseYearInt = releaseYearStr.toIntOrNull() ?: 0
        val trackId = obj.optLong("trackId", i.toLong())
        if (trackName.isNotBlank() && preview.startsWith("https://") && preview.length <= 2000) {
          val key = cacheKey(trackName, artistName)
          previewCache[key] = preview
          if (artwork.isNotBlank()) artworkCache[key] = artwork
          val fullDurationMs =
            if (trackTimeMs > 30_000L) trackTimeMs else 30_000L
          fullDurationCache[key] = fullDurationMs
          val label = formatClipTimeMs(fullDurationMs)
          val vibeWithYear =
            if (releaseYearInt >= 2020) "${album.take(44)} • $releaseYearStr" else album.take(60)
          val track =
            StoryMusicTrack(
              id = "itunes_$trackId",
              title = trackName.take(80),
              artist = artistName.ifBlank { "Artist" }.take(80),
              vibe = vibeWithYear.take(60),
              category = genre.take(30),
              durationLabel = label,
              durationMs = fullDurationMs,
              previewUrl = preview,
              artworkUrl = artwork,
              isTrending = releaseYearInt >= 2024 || i < 4,
              isFullAudioStream = false,
            )
          // Prioritize latest 2024-2026 releases at the top while keeping iTunes relevance tie-breaker
          val recencyBoost = if (releaseYearInt >= 2024) releaseYearInt * 100 - i else releaseYearInt * 10 - i
          scored += recencyBoost to track
        }
      }
      val results = scored.sortedByDescending { it.first }.map { it.second }
      if (results.isNotEmpty()) {
        itunesQueryCache[qKey] = results
      }
      results
    }.getOrElse { emptyList() }.also { conn?.disconnect() }
  }
}

object SavedStoryMusicStore {
  private const val PREFS_NAME = "traom_saved_story_music"
  private const val KEY_TRACKS = "saved_tracks_json"

  fun loadSaved(context: Context): List<StoryMusicTrack> =
    runCatching {
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val raw = prefs.getString(KEY_TRACKS, null) ?: return emptyList()
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.optJSONObject(i) ?: continue
          add(
            StoryMusicTrack(
              id = o.optString("id"),
              title = o.optString("title"),
              artist = o.optString("artist"),
              vibe = o.optString("vibe"),
              category = o.optString("category"),
              durationLabel = o.optString("durationLabel", "0:30"),
              durationMs = o.optLong("durationMs", 30_000L),
              previewUrl = o.optString("previewUrl"),
              artworkUrl = o.optString("artworkUrl"),
              isTrending = o.optBoolean("isTrending", false),
              isFullAudioStream = o.optBoolean("isFullAudioStream", false),
            )
          )
        }
      }
    }.getOrDefault(emptyList())

  fun toggleSaved(context: Context, track: StoryMusicTrack): List<StoryMusicTrack> {
    val existing = loadSaved(context).toMutableList()
    val idx =
      existing.indexOfFirst {
        it.title.equals(track.title, ignoreCase = true) && it.artist.equals(track.artist, ignoreCase = true)
      }
    if (idx >= 0) {
      existing.removeAt(idx)
    } else {
      existing.add(0, track)
    }
    runCatching {
      val arr = JSONArray()
      existing.take(40).forEach { t ->
        arr.put(
          JSONObject().apply {
            put("id", t.id)
            put("title", t.title)
            put("artist", t.artist)
            put("vibe", t.vibe)
            put("category", t.category)
            put("durationLabel", t.durationLabel)
            put("durationMs", t.durationMs)
            put("previewUrl", t.previewUrl)
            put("artworkUrl", t.artworkUrl)
            put("isTrending", t.isTrending)
            put("isFullAudioStream", t.isFullAudioStream)
          }
        )
      }
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_TRACKS, arr.toString()).apply()
    }
    return existing
  }
}

internal fun resolveAudiusPlayableStreamUrl(
  host: String,
  trackId: String,
  rawStreamUrl: String,
): String {
  val cleanHost = host.trim().trimEnd('/')
  val cleanId = trackId.trim()
  // Always prefer the permanent compact `/v1/tracks/{id}/stream` endpoint (~63 chars, never expires,
  // redirects cleanly via HTTP 302 to audio/mpeg) over Audius's ~490-char signed cidstream URL.
  val chosen =
    if (cleanHost.isNotBlank() && cleanId.isNotBlank()) {
      "$cleanHost/v1/tracks/$cleanId/stream?app_name=TRAOM"
    } else {
      rawStreamUrl.trim()
    }
  return if (chosen.startsWith("http://")) chosen.replaceFirst("http://", "https://") else chosen
}

internal fun parseArchiveLengthSeconds(raw: String): Long {
  val clean = raw.trim()
  if (clean.isBlank()) return 0L
  if (clean.contains(":")) {
    val parts = clean.split(":")
    return when (parts.size) {
      2 -> {
        val mins = parts[0].trim().toLongOrNull() ?: return 0L
        val secs = parts[1].trim().toDoubleOrNull()?.roundToLong() ?: return 0L
        (mins * 60L + secs).coerceAtLeast(0L)
      }
      3 -> {
        val hrs = parts[0].trim().toLongOrNull() ?: return 0L
        val mins = parts[1].trim().toLongOrNull() ?: return 0L
        val secs = parts[2].trim().toDoubleOrNull()?.roundToLong() ?: return 0L
        (hrs * 3600L + mins * 60L + secs).coerceAtLeast(0L)
      }
      else -> 0L
    }
  }
  return clean.toDoubleOrNull()?.roundToLong()?.coerceAtLeast(0L) ?: 0L
}

internal fun encodeArchivePath(fileName: String): String =
  fileName
    .trimStart('/')
    .split("/")
    .joinToString("/") { segment ->
      URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
    }

internal fun cleanArchiveTrackTitle(
  rawTitle: String,
  fileName: String,
  albumFallback: String = "",
): String {
  val cleanedMeta = rawTitle.trim()
  if (cleanedMeta.isNotBlank() && !cleanedMeta.all { it.isDigit() || it == '.' || it == '-' || it == ' ' }) {
    return cleanedMeta.replace(Regex("\\s+"), " ")
  }
  val baseName =
    fileName
      .substringAfterLast('/')
      .replace(Regex("\\.mp3$", RegexOption.IGNORE_CASE), "")
      .replace(Regex("^\\d{1,3}[\\s._-]+"), "")
      .replace('_', ' ')
      .replace(Regex("\\s+"), " ")
      .trim()
  val isNumericOnly = baseName.all { it.isDigit() || it == '.' || it == '-' || it == ' ' }
  return if (baseName.isBlank() || isNumericOnly) albumFallback.trim() else baseName
}

internal fun computeEffectiveAudioSeekMs(requestedStartMs: Long, audioTotalMs: Long): Long {
  if (audioTotalMs <= 1_000L) return 0L
  val cleanRequested = requestedStartMs.coerceAtLeast(0L)
  val maxSafeSeekMs = (audioTotalMs - 2_000L).coerceAtLeast(0L)
  return cleanRequested.coerceIn(0L, maxSafeSeekMs)
}

/**
 * Maps a full-song timeline timestamp (e.g., 1:18 inside a 3:18 song) cleanly onto the underlying
 * audio source. Full-length streams & phone MP3s seek to the exact millisecond; 30s studio previews
 * map proportionally across the playable audio window so scrubbing anywhere always plays cleanly.
 */
internal fun computeMappedAudioSeekMs(
  requestedStartMs: Long,
  timelineTotalMs: Long,
  audioTotalMs: Long,
  clipWindowMs: Long = STORY_CLIP_DURATION_MS,
): Long {
  if (audioTotalMs <= 1_000L) return 0L
  val cleanRequested = requestedStartMs.coerceAtLeast(0L)
  if (timelineTotalMs <= 0L || audioTotalMs >= timelineTotalMs - 5_000L) {
    return computeEffectiveAudioSeekMs(cleanRequested, audioTotalMs)
  }
  val maxTimelineStart = (timelineTotalMs - clipWindowMs.coerceAtMost(timelineTotalMs / 2L)).coerceAtLeast(1_000L)
  val frac = (cleanRequested.toDouble() / maxTimelineStart.toDouble()).coerceIn(0.0, 1.0)
  val maxAudioSeek =
    if (audioTotalMs > clipWindowMs + 2_000L) {
      (audioTotalMs - clipWindowMs).coerceAtLeast(0L)
    } else {
      (audioTotalMs - 5_000L).coerceAtLeast(0L)
    }
  return (frac * maxAudioSeek.toDouble()).roundToLong().coerceIn(0L, maxAudioSeek)
}

internal fun computeMaxClipStartMs(
  playableDurationMs: Long,
  clipDurationMs: Long,
  isFullMusicMode: Boolean,
): Long {
  val safeTotal = playableDurationMs.coerceAtLeast(0L)
  if (safeTotal <= 5_000L) return 0L
  if (isFullMusicMode) return (safeTotal - 5_000L).coerceAtLeast(0L)
  return if (clipDurationMs < safeTotal - 4_000L) {
    (safeTotal - clipDurationMs).coerceAtLeast(0L)
  } else {
    (safeTotal - 5_000L).coerceAtLeast(0L)
  }
}

internal fun mapLyricTimestampToPlayableMs(
  lyricStartMs: Long,
  songDurationMs: Long,
  maxStartMs: Long,
): Long {
  if (maxStartMs <= 0L) return 0L
  val cleanLyricMs = lyricStartMs.coerceAtLeast(0L)
  if (cleanLyricMs <= maxStartMs) return cleanLyricMs
  val safeSongDuration = maxOf(songDurationMs, cleanLyricMs + 5_000L, 30_000L)
  val mapped = ((cleanLyricMs.toDouble() / safeSongDuration.toDouble()) * maxStartMs.toDouble()).roundToLong()
  return mapped.coerceIn(0L, maxStartMs)
}

private object StoryAudioFileCache {
  private const val CACHE_DIR_NAME = "story_audio_cache"
  private const val MAX_CACHE_FILE_BYTES = 15L * 1024L * 1024L // 15 MB cap (covers full 3–7 min MP3 tracks)
  private const val MAX_CACHED_FILES = 20
  private val inFlightLocks = ConcurrentHashMap<String, Any>()

  private fun cacheKeyHash(url: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }.take(32)
  }

  private fun cacheDir(context: Context): File =
    File(context.cacheDir, CACHE_DIR_NAME).apply { if (!exists()) mkdirs() }

  fun getCachedFileIfPresent(context: Context, url: String): File? {
    if (!url.startsWith("http://") && !url.startsWith("https://")) return null
    val file = File(cacheDir(context), "${cacheKeyHash(url)}.audio")
    return if (file.exists() && file.length() > 4_096L) {
      runCatching { file.setLastModified(System.currentTimeMillis()) }
      file
    } else {
      null
    }
  }

  fun resolveFinalStreamUrl(startUrl: String, maxHops: Int = 5): String {
    var currentUrl =
      if (startUrl.startsWith("http://")) startUrl.replaceFirst("http://", "https://")
      else startUrl
    runCatching {
      for (hop in 0..maxHops) {
        val conn =
          (URL(currentUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "HEAD"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
          }
        val status = conn.responseCode
        val loc = conn.getHeaderField("Location")?.trim().orEmpty()
        conn.disconnect()
        if (status in listOf(301, 302, 303, 307, 308) && loc.isNotBlank()) {
          val resolved =
            if (loc.startsWith("http://") || loc.startsWith("https://")) loc
            else URL(URL(currentUrl), loc).toString()
          currentUrl =
            if (resolved.startsWith("http://")) resolved.replaceFirst("http://", "https://")
            else resolved
        } else {
          break
        }
      }
    }
    return currentUrl
  }

  private fun openFollowingRedirects(startUrl: String, maxHops: Int = 5): HttpURLConnection? {
    var currentUrl =
      if (startUrl.startsWith("http://")) startUrl.replaceFirst("http://", "https://")
      else startUrl
    for (hop in 0..maxHops) {
      val conn =
        (URL(currentUrl).openConnection() as HttpURLConnection).apply {
          instanceFollowRedirects = false
          requestMethod = "GET"
          connectTimeout = 12_000
          readTimeout = 20_000
          setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
        }
      val status = conn.responseCode
      if (status in listOf(301, 302, 303, 307, 308)) {
        val loc = conn.getHeaderField("Location")?.trim().orEmpty()
        conn.disconnect()
        if (loc.isBlank()) return null
        val resolved =
          if (loc.startsWith("http://") || loc.startsWith("https://")) loc
          else URL(URL(currentUrl), loc).toString()
        currentUrl =
          if (resolved.startsWith("http://")) resolved.replaceFirst("http://", "https://")
          else resolved
      } else {
        return conn
      }
    }
    return null
  }

  /**
   * Downloads remote audio previews & full-length tracks (<= 10 MB) to an atomic local cache file
   * (following HTTP 302 redirects cleanly for Audius streams) so Android MediaPlayer can seek with
   * SEEK_CLOSEST in ~5ms with exact millisecond precision and zero HTTP stalls.
   */
  fun getOrDownload(context: Context, url: String): File? {
    if (!url.startsWith("http://") && !url.startsWith("https://")) return null
    getCachedFileIfPresent(context, url)?.let { return it }

    val hash = cacheKeyHash(url)
    val lock = inFlightLocks.computeIfAbsent(hash) { Any() }
    return synchronized(lock) {
      try {
        getCachedFileIfPresent(context, url)?.let { return@synchronized it }
        val dir = cacheDir(context)
        val targetFile = File(dir, "$hash.audio")
        val tmpFile = File(dir, "$hash.tmp")
        var conn: HttpURLConnection? = null
        try {
          conn = openFollowingRedirects(url) ?: return@synchronized null
          val status = conn.responseCode
          if (status !in 200..299) return@synchronized null
          val contentLen = conn.contentLengthLong
          if (contentLen > MAX_CACHE_FILE_BYTES) return@synchronized null

          var totalRead = 0L
          val buf = ByteArray(16 * 1024)
          conn.inputStream.use { input ->
            FileOutputStream(tmpFile).use { output ->
              while (true) {
                val read = input.read(buf)
                if (read < 0) break
                totalRead += read
                if (totalRead > MAX_CACHE_FILE_BYTES) {
                  tmpFile.delete()
                  return@synchronized null
                }
                output.write(buf, 0, read)
              }
              output.flush()
            }
          }
          if (totalRead <= 4_096L) {
            tmpFile.delete()
            return@synchronized null
          }
          if (targetFile.exists()) targetFile.delete()
          if (!tmpFile.renameTo(targetFile)) {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
          }
          pruneOldFiles(dir)
          targetFile
        } catch (_: Throwable) {
          runCatching { tmpFile.delete() }
          null
        } finally {
          runCatching { conn?.disconnect() }
        }
      } finally {
        inFlightLocks.remove(hash)
      }
    }
  }

  private fun pruneOldFiles(dir: File) {
    runCatching {
      val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".audio") } ?: return
      if (files.size <= MAX_CACHED_FILES) return
      files.sortBy { it.lastModified() }
      val toDelete = files.size - MAX_CACHED_FILES
      for (i in 0 until toDelete) {
        files[i].delete()
      }
    }
  }
}

private fun seekMediaPlayerExact(mp: MediaPlayer, targetMs: Int, isRemoteStream: Boolean = true) {
  val clamped = targetMs.coerceAtLeast(0)
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    // Local cached files & Phone MP3s support instant, frame-accurate SEEK_CLOSEST.
    // Uncached remote HTTPS streams use SEEK_PREVIOUS_SYNC to avoid HTTP range stalls.
    val mode = if (isRemoteStream) MediaPlayer.SEEK_PREVIOUS_SYNC else MediaPlayer.SEEK_CLOSEST
    mp.seekTo(clamped.toLong(), mode)
  } else {
    mp.seekTo(clamped)
  }
}

object StoryAudioLifecycleCoordinator {
  private val activePlayers = CopyOnWriteArrayList<MediaPlayer>()
  private val activeVideoViews = CopyOnWriteArrayList<VideoView>()
  private val audioIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val _isAppForegroundFlow = MutableStateFlow(true)
  val isAppForegroundFlow: StateFlow<Boolean> = _isAppForegroundFlow.asStateFlow()

  @Volatile
  var isAppInForeground: Boolean = true
    private set

  @Volatile
  private var pausedByTransientFocusLoss: Boolean = false

  @Volatile
  private var activeFocusRequest: AudioFocusRequest? = null

  private val focusChangeListener =
    AudioManager.OnAudioFocusChangeListener { focusChange ->
      when (focusChange) {
        AudioManager.AUDIOFOCUS_LOSS -> {
          pausedByTransientFocusLoss = false
          pauseAllPlayersOnly()
        }
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
          if (activePlayers.any { runCatching { it.isPlaying }.getOrDefault(false) }) {
            pausedByTransientFocusLoss = true
          }
          pauseAllPlayersOnly()
        }
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
          setAllPlayersVolume(0.25f)
        }
        AudioManager.AUDIOFOCUS_GAIN -> {
          setAllPlayersVolume(1f)
          if (pausedByTransientFocusLoss && isAppInForeground) {
            pausedByTransientFocusLoss = false
            val snapshot = activePlayers.toList()
            audioIoScope.launch {
              snapshot.forEach { mp ->
                runCatching {
                  if (!mp.isPlaying) mp.start()
                }
              }
            }
          }
        }
      }
    }

  private fun setAllPlayersVolume(volume: Float) {
    val snapshot = activePlayers.toList()
    if (snapshot.isEmpty()) return
    audioIoScope.launch {
      snapshot.forEach { mp ->
        runCatching { mp.setVolume(volume, volume) }
      }
    }
  }

  fun onAppForegrounded() {
    isAppInForeground = true
    _isAppForegroundFlow.value = true
  }

  fun onAppBackgrounded(context: Context? = null) {
    val wasForeground = isAppInForeground
    isAppInForeground = false
    pausedByTransientFocusLoss = false
    _isAppForegroundFlow.value = false
    if (wasForeground || activePlayers.isNotEmpty() || activeVideoViews.isNotEmpty()) {
      pauseAll(context)
    }
  }

  fun registerPlayer(player: MediaPlayer) {
    if (!activePlayers.contains(player)) {
      activePlayers.add(player)
    }
  }

  fun unregisterPlayer(context: Context?, player: MediaPlayer) {
    activePlayers.remove(player)
    if (activePlayers.isEmpty()) {
      pausedByTransientFocusLoss = false
      abandonAudioFocus(context)
    }
  }

  fun releasePlayerAsync(context: Context?, player: MediaPlayer?) {
    if (player == null) return
    unregisterPlayer(context, player)
    audioIoScope.launch {
      runCatching { player.setOnPreparedListener(null) }
      runCatching { player.setOnSeekCompleteListener(null) }
      runCatching { player.setOnCompletionListener(null) }
      runCatching { player.setOnErrorListener(null) }
      runCatching { player.setOnInfoListener(null) }
      runCatching { player.setVolume(0f, 0f) }
      runCatching { if (player.isPlaying) player.stop() }
      runCatching { player.reset() }
      runCatching { player.release() }
    }
  }

  fun registerVideoView(view: VideoView) {
    if (!activeVideoViews.contains(view)) {
      activeVideoViews.add(view)
    }
  }

  fun unregisterVideoView(view: VideoView) {
    activeVideoViews.remove(view)
  }

  fun requestAudioFocus(context: Context): Boolean {
    if (!isAppInForeground) return false
    runCatching {
      val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val request =
          activeFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            )
            .setAcceptsDelayedFocusGain(true)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
            .also { activeFocusRequest = it }
        audioManager.requestAudioFocus(request)
      } else {
        @Suppress("DEPRECATION")
        audioManager.requestAudioFocus(
          focusChangeListener,
          AudioManager.STREAM_MUSIC,
          AudioManager.AUDIOFOCUS_GAIN,
        )
      }
    }
    return isAppInForeground
  }

  fun abandonAudioFocus(context: Context?) {
    if (context == null) return
    val appCtx = context.applicationContext ?: context
    val req = activeFocusRequest
    audioIoScope.launch {
      // Re-check inside IO thread so releasing a closing picker player NEVER abandons focus of a newly active player
      if (activePlayers.isNotEmpty()) return@launch
      runCatching {
        val audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@launch
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          req?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
          @Suppress("DEPRECATION")
          audioManager.abandonAudioFocus(focusChangeListener)
        }
      }
    }
  }

  private fun pauseAllPlayersOnly() {
    val playersSnapshot = activePlayers.toList()
    if (playersSnapshot.isNotEmpty()) {
      audioIoScope.launch {
        playersSnapshot.forEach { mp ->
          runCatching {
            if (mp.isPlaying) mp.pause()
          }
        }
      }
    }
    activeVideoViews.forEach { vv ->
      runCatching {
        if (vv.isPlaying) vv.pause()
      }
    }
  }

  fun pauseAll(context: Context? = null) {
    pausedByTransientFocusLoss = false
    pauseAllPlayersOnly()
    abandonAudioFocus(context)
  }
}

/**
 * Plays 100% original real song audio via [MediaPlayer] (official studio stream, full Audius stream, or user's phone MP3)
 * starting at [clipStartMs] and playing for [clipDurationMs] (or the full track when full music is chosen).
 */
@Composable
fun StoryMusicPlaybackEffect(
  musicTitle: String,
  isPaused: Boolean,
  isMuted: Boolean,
  musicUri: String = "",
  musicArtist: String = "",
  clipStartMs: Long = 0L,
  clipDurationMs: Long = STORY_CLIP_DURATION_MS,
  timelineTotalMs: Long = 0L,
  onDurationKnown: (Long) -> Unit = {},
  onPlaybackStatusChange: (isBuffering: Boolean, isPlaying: Boolean, hasError: Boolean) -> Unit = { _, _, _ -> },
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val isActivityInForeground by StoryAudioLifecycleCoordinator.isAppForegroundFlow.collectAsStateWithLifecycle()
  var isOwnerResumed by remember(lifecycleOwner) {
    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
  }
  val effectivePaused = isPaused || !isOwnerResumed || !isActivityInForeground
  val activePaused by rememberUpdatedState(effectivePaused)
  val activeMuted by rememberUpdatedState(isMuted)
  val activeClipStartMs by rememberUpdatedState(clipStartMs.coerceAtLeast(0L))
  val activeClipDurationMs by rememberUpdatedState(clipDurationMs.coerceAtLeast(3_000L))
  val activeTimelineTotalMs by rememberUpdatedState(timelineTotalMs.coerceAtLeast(0L))
  val latestOnDurationKnown by rememberUpdatedState(onDurationKnown)
  val latestOnStatus by rememberUpdatedState(onPlaybackStatusChange)

  if (musicTitle.isBlank() && musicUri.isBlank()) return

  // Key ONLY by (musicTitle, musicArtist) so updating musicUri to the already-resolved URL NEVER tears down MediaPlayer!
  var resolvedRemoteUrl by remember(musicTitle, musicArtist) {
    mutableStateOf(
      StoryMusicApi.cachedPreviewUrl(musicTitle, musicArtist).orEmpty()
    )
  }
  var uriPlaybackFailed by remember(musicTitle, musicArtist, musicUri) { mutableStateOf(false) }
  var retryAttempt by remember(musicTitle, musicArtist) { mutableIntStateOf(0) }
  var isResolvingSource by remember(musicTitle, musicArtist) { mutableStateOf(false) }

  LaunchedEffect(musicTitle, musicArtist, musicUri, uriPlaybackFailed, retryAttempt) {
    val needsResolve =
      musicTitle.isNotBlank() &&
        ((musicUri.isBlank() && resolvedRemoteUrl.isBlank()) || uriPlaybackFailed || retryAttempt > 0)
    if (needsResolve) {
      isResolvingSource = true
      if (uriPlaybackFailed || retryAttempt > 0) {
        StoryMusicApi.invalidateCachedPreview(musicTitle, musicArtist)
      }
      val fetched = StoryMusicApi.resolvePreviewUrl(musicTitle, musicArtist)
      isResolvingSource = false
      if (!fetched.isNullOrBlank()) {
        resolvedRemoteUrl = fetched
        uriPlaybackFailed = false
      }
    }
  }

  val playableSource =
    when {
      !uriPlaybackFailed && musicUri.isNotBlank() -> musicUri
      resolvedRemoteUrl.isNotBlank() -> resolvedRemoteUrl
      else -> ""
    }
  val isRemoteStream = playableSource.startsWith("http://") || playableSource.startsWith("https://")

  var activeMediaFailed by remember(playableSource) { mutableStateOf(false) }
  if (playableSource.isBlank()) {
    LaunchedEffect(isResolvingSource) {
      latestOnStatus(isResolvingSource, false, !isResolvingSource)
    }
    return
  }
  if (activeMediaFailed) {
    LaunchedEffect(activeMediaFailed) {
      latestOnStatus(false, false, true)
    }
    return
  }

  val mediaPlayerState = remember(playableSource) { mutableStateOf<MediaPlayer?>(null) }
  var isPrepared by remember(playableSource) { mutableStateOf(false) }
  var isBuffering by remember(playableSource) { mutableStateOf(true) }
  var isSeekInFlight by remember(playableSource) { mutableStateOf(false) }
  var seekStartedAtMs by remember(playableSource) { mutableLongStateOf(0L) }
  var pendingStartAfterSeek by remember(playableSource) { mutableStateOf(false) }
  var trackTotalMs by remember(playableSource) {
    mutableLongStateOf(
      (StoryMusicApi.cachedFullDurationMs(musicTitle, musicArtist) ?: 180_000L).coerceAtLeast(30_000L)
    )
  }
  var lastSeekTimestampMs by remember(playableSource) { mutableLongStateOf(0L) }
  var lastRequestedSeekMs by remember(playableSource) { mutableIntStateOf(-1) }
  var useLocalExactSeek by remember(playableSource) { mutableStateOf(!isRemoteStream) }

  LaunchedEffect(isPrepared, isBuffering, effectivePaused, isMuted, activeMediaFailed) {
    latestOnStatus(
      (!isPrepared || isBuffering) && !effectivePaused && !activeMediaFailed,
      isPrepared && !effectivePaused && !isMuted && !isBuffering,
      activeMediaFailed,
    )
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> isOwnerResumed = true
        Lifecycle.Event.ON_PAUSE,
        Lifecycle.Event.ON_STOP,
        Lifecycle.Event.ON_DESTROY -> {
          isOwnerResumed = false
          runCatching {
            mediaPlayerState.value?.let { mp ->
              if (mp.isPlaying) mp.pause()
            }
          }
          StoryAudioLifecycleCoordinator.abandonAudioFocus(context)
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val disposedFlag = remember(playableSource) { AtomicBoolean(false) }

  DisposableEffect(playableSource) {
    disposedFlag.set(false)
    onDispose {
      disposedFlag.set(true)
      isPrepared = false
      isBuffering = false
      isSeekInFlight = false
      pendingStartAfterSeek = false
      val existing = mediaPlayerState.value
      mediaPlayerState.value = null
      StoryAudioLifecycleCoordinator.releasePlayerAsync(context, existing)
    }
  }

  LaunchedEffect(playableSource) {
    isPrepared = false
    isBuffering = true
    isSeekInFlight = false
    pendingStartAfterSeek = false
    lastRequestedSeekMs = -1
    val appCtx = context.applicationContext ?: context
    val prepResult =
      withContext(Dispatchers.IO) {
        if (disposedFlag.get()) return@withContext null
        val cachedLocalFile =
          if (isRemoteStream) StoryAudioFileCache.getOrDownload(appCtx, playableSource) else null
        val fallbackDirectUrl =
          if (cachedLocalFile == null && isRemoteStream) {
            StoryAudioFileCache.resolveFinalStreamUrl(playableSource)
          } else {
            playableSource
          }
        if (disposedFlag.get()) return@withContext null
        val localExact = cachedLocalFile != null || !isRemoteStream
        val created =
          runCatching {
            MediaPlayer().apply {
              setAudioAttributes(
                AudioAttributes.Builder()
                  .setUsage(AudioAttributes.USAGE_MEDIA)
                  .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                  .build()
              )
              if (cachedLocalFile != null) {
                FileInputStream(cachedLocalFile).use { fis ->
                  setDataSource(fis.fd)
                }
              } else if (isRemoteStream) {
                val headers = mapOf("User-Agent" to "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
                setDataSource(appCtx, Uri.parse(fallbackDirectUrl), headers)
              } else {
                setDataSource(appCtx, Uri.parse(playableSource))
              }
              isLooping = false
              setOnInfoListener { _, what, _ ->
                when (what) {
                  MediaPlayer.MEDIA_INFO_BUFFERING_START -> isBuffering = true
                  MediaPlayer.MEDIA_INFO_BUFFERING_END -> isBuffering = false
                }
                false
              }
              setOnSeekCompleteListener { mp ->
                if (disposedFlag.get()) return@setOnSeekCompleteListener
                isSeekInFlight = false
                isBuffering = false
                val shouldStart = pendingStartAfterSeek
                pendingStartAfterSeek = false
                if (
                  shouldStart &&
                    !activePaused &&
                    !activeMuted &&
                    StoryAudioLifecycleCoordinator.isAppInForeground &&
                    StoryAudioLifecycleCoordinator.requestAudioFocus(appCtx)
                ) {
                  runCatching {
                    mp.setVolume(1f, 1f)
                    if (!mp.isPlaying) {
                      mp.start()
                    }
                  }
                }
              }
              setOnCompletionListener { mp ->
                if (disposedFlag.get()) return@setOnCompletionListener
                isBuffering = false
                val safeStart = computeEffectiveAudioSeekMs(activeClipStartMs, trackTotalMs).toInt()
                if (
                  !activePaused &&
                    !activeMuted &&
                    StoryAudioLifecycleCoordinator.isAppInForeground &&
                    StoryAudioLifecycleCoordinator.requestAudioFocus(appCtx)
                ) {
                  runCatching {
                    val nowMs = System.currentTimeMillis()
                    lastSeekTimestampMs = nowMs
                    seekStartedAtMs = nowMs
                    lastRequestedSeekMs = safeStart
                    isSeekInFlight = true
                    pendingStartAfterSeek = true
                    mp.setVolume(1f, 1f)
                    seekMediaPlayerExact(mp, safeStart, isRemoteStream = !localExact)
                  }
                }
              }
              setOnPreparedListener { mp ->
                if (disposedFlag.get()) {
                  StoryAudioLifecycleCoordinator.releasePlayerAsync(appCtx, mp)
                  return@setOnPreparedListener
                }
                val detectedTotal = runCatching { mp.duration.toLong() }.getOrDefault(0L)
                val effectiveTotal = if (detectedTotal > 0L) detectedTotal else 30_000L
                trackTotalMs = effectiveTotal
                latestOnDurationKnown(effectiveTotal)
                isPrepared = true
                isBuffering = false
                val safeStart = computeEffectiveAudioSeekMs(activeClipStartMs, effectiveTotal).toInt()
                lastRequestedSeekMs = safeStart
                runCatching {
                  val vol = if (activeMuted) 0f else 1f
                  mp.setVolume(vol, vol)
                  val canPlayNow =
                    !activePaused &&
                      !activeMuted &&
                      StoryAudioLifecycleCoordinator.isAppInForeground &&
                      StoryAudioLifecycleCoordinator.requestAudioFocus(appCtx)
                  if (localExact && safeStart > 0) {
                    // On local cached files & phone MP3s, seek BEFORE start() so playback begins
                    // cleanly at the user's exact selected timestamp with ZERO 0:00 blip!
                    val nowMs = System.currentTimeMillis()
                    lastSeekTimestampMs = nowMs
                    seekStartedAtMs = nowMs
                    isSeekInFlight = true
                    pendingStartAfterSeek = canPlayNow
                    seekMediaPlayerExact(mp, safeStart, isRemoteStream = false)
                  } else {
                    if (canPlayNow) {
                      mp.start()
                    }
                    if (safeStart > 200) {
                      val nowMs = System.currentTimeMillis()
                      lastSeekTimestampMs = nowMs
                      seekStartedAtMs = nowMs
                      isSeekInFlight = true
                      pendingStartAfterSeek = canPlayNow
                      seekMediaPlayerExact(mp, safeStart, isRemoteStream = !localExact)
                    }
                  }
                }
              }
              setOnErrorListener { _, _, _ ->
                if (disposedFlag.get()) return@setOnErrorListener true
                isBuffering = false
                isSeekInFlight = false
                pendingStartAfterSeek = false
                if (retryAttempt == 0 && musicTitle.isNotBlank()) {
                  uriPlaybackFailed = true
                  retryAttempt = 1
                } else if (playableSource == musicUri) {
                  uriPlaybackFailed = true
                } else {
                  activeMediaFailed = true
                }
                true
              }
              prepareAsync()
            }
          }.getOrNull()
        created?.let { it to localExact }
      }

    val player = prepResult?.first
    if (disposedFlag.get()) {
      StoryAudioLifecycleCoordinator.releasePlayerAsync(appCtx, player)
      return@LaunchedEffect
    }

    if (player == null) {
      if (retryAttempt == 0 && musicTitle.isNotBlank()) {
        uriPlaybackFailed = true
        retryAttempt = 1
      } else if (playableSource == musicUri) {
        uriPlaybackFailed = true
      } else {
        activeMediaFailed = true
      }
    } else {
      useLocalExactSeek = prepResult.second
      StoryAudioLifecycleCoordinator.registerPlayer(player)
      mediaPlayerState.value = player
    }
  }

  LaunchedEffect(mediaPlayerState.value, isPrepared, clipStartMs) {
    val mp = mediaPlayerState.value ?: return@LaunchedEffect
    if (!isPrepared) return@LaunchedEffect
    val safeStart = computeEffectiveAudioSeekMs(clipStartMs, trackTotalMs).toInt()
    if (abs(safeStart - lastRequestedSeekMs) < 120) return@LaunchedEffect
    // Fast 75ms debounce so dragging the waveform feels instant yet seeks cleanly once per move
    delay(75L)
    runCatching {
      val nowMs = System.currentTimeMillis()
      lastSeekTimestampMs = nowMs
      seekStartedAtMs = nowMs
      lastRequestedSeekMs = safeStart
      val vol = if (activeMuted) 0f else 1f
      mp.setVolume(vol, vol)
      val canPlayNow =
        !activePaused &&
          !activeMuted &&
          StoryAudioLifecycleCoordinator.isAppInForeground &&
          StoryAudioLifecycleCoordinator.requestAudioFocus(context)
      isSeekInFlight = true
      pendingStartAfterSeek = canPlayNow
      seekMediaPlayerExact(mp, safeStart, isRemoteStream = !useLocalExactSeek)
      if (!useLocalExactSeek && canPlayNow && !mp.isPlaying) {
        mp.start()
      }
    }
  }

  LaunchedEffect(mediaPlayerState.value, isPrepared, effectivePaused, isMuted, isActivityInForeground) {
    val mp = mediaPlayerState.value ?: return@LaunchedEffect
    if (!isPrepared) return@LaunchedEffect
    runCatching {
      val vol = if (isMuted) 0f else 1f
      mp.setVolume(vol, vol)
      if (isMuted || effectivePaused || !isActivityInForeground) {
        pendingStartAfterSeek = false
        if (mp.isPlaying) mp.pause()
      } else if (StoryAudioLifecycleCoordinator.requestAudioFocus(context)) {
        val safeStart = computeEffectiveAudioSeekMs(activeClipStartMs, trackTotalMs).toInt()
        if (abs(safeStart - lastRequestedSeekMs) >= 120) {
          val nowMs = System.currentTimeMillis()
          lastSeekTimestampMs = nowMs
          seekStartedAtMs = nowMs
          lastRequestedSeekMs = safeStart
          isSeekInFlight = true
          pendingStartAfterSeek = true
          seekMediaPlayerExact(mp, safeStart, isRemoteStream = !useLocalExactSeek)
        } else if (!isSeekInFlight && !mp.isPlaying) {
          mp.start()
        } else if (isSeekInFlight) {
          pendingStartAfterSeek = true
        }
      }
    }
  }

  // Watchdog loop keyed ONLY on player/play state (reads clipStartMs/clipDurationMs via rememberUpdatedState so scrubbing never cancels it!)
  LaunchedEffect(mediaPlayerState.value, isPrepared, effectivePaused, isMuted, isActivityInForeground) {
    val mp = mediaPlayerState.value ?: return@LaunchedEffect
    if (!isPrepared || effectivePaused || isMuted || !isActivityInForeground) return@LaunchedEffect
    while (isActive) {
      delay(200L)
      if (activePaused || activeMuted || !StoryAudioLifecycleCoordinator.isAppInForeground) continue
      val now = System.currentTimeMillis()
      val seekTimeoutMs = if (useLocalExactSeek) 350L else 900L
      if (isSeekInFlight && now - seekStartedAtMs > seekTimeoutMs) {
        isSeekInFlight = false
        isBuffering = false
        if (pendingStartAfterSeek) {
          pendingStartAfterSeek = false
          runCatching {
            if (!mp.isPlaying && StoryAudioLifecycleCoordinator.requestAudioFocus(context)) {
              mp.setVolume(1f, 1f)
              mp.start()
            }
          }
        }
      }
      if (isSeekInFlight || isBuffering) continue
      val postSeekGuardMs = if (useLocalExactSeek) 400L else 1_100L
      if (now - lastSeekTimestampMs < postSeekGuardMs) continue
      val safeStart = computeEffectiveAudioSeekMs(activeClipStartMs, trackTotalMs)
      val isFullAudioWindow = activeClipDurationMs >= trackTotalMs - safeStart - 500L
      val clipEnd =
        if (isFullAudioWindow) trackTotalMs
        else (safeStart + activeClipDurationMs).coerceAtMost(trackTotalMs.coerceAtLeast(safeStart + 1_000L))
      val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(safeStart)
      val isPlayingNow = runCatching { mp.isPlaying }.getOrDefault(false)
      val reachedWindowEnd =
        (!isFullAudioWindow && pos >= clipEnd) ||
          (isFullAudioWindow && trackTotalMs > 2_000L && pos >= trackTotalMs - 300L)
      if (reachedWindowEnd) {
        runCatching {
          lastSeekTimestampMs = now
          seekStartedAtMs = now
          lastRequestedSeekMs = safeStart.toInt()
          isSeekInFlight = true
          pendingStartAfterSeek = true
          mp.setVolume(1f, 1f)
          seekMediaPlayerExact(mp, safeStart.toInt(), isRemoteStream = !useLocalExactSeek)
        }
      } else if (!isPlayingNow && !isBuffering && !isSeekInFlight) {
        runCatching {
          if (StoryAudioLifecycleCoordinator.requestAudioFocus(context)) {
            mp.setVolume(1f, 1f)
            mp.start()
          }
        }
      }
    }
  }
}

private val WAVEFORM_PATTERN =
  floatArrayOf(
    0.28f, 0.44f, 0.72f, 0.36f, 0.88f, 0.54f, 0.32f, 0.76f,
    0.92f, 0.48f, 0.64f, 1.00f, 0.70f, 0.42f, 0.86f, 0.58f,
    0.38f, 0.90f, 0.68f, 0.46f, 0.94f, 0.62f, 0.40f, 0.78f,
    0.52f, 0.84f, 0.44f, 0.30f, 0.66f, 0.82f, 0.48f, 0.34f,
  )

private val IG_RAINBOW_BRUSH =
  Brush.horizontalGradient(
    listOf(
      Color(0xFFFEDA75),
      Color(0xFFFA7E1E),
      Color(0xFFD62976),
      Color(0xFF962FBF),
      Color(0xFF4F5BD5),
    )
  )

@Composable
fun SpinningVinylDisc(
  artworkUrl: String,
  title: String,
  isPlaying: Boolean,
  size: Dp = 224.dp,
  modifier: Modifier = Modifier,
) {
  val rotationTransition = rememberInfiniteTransition(label = "vinylSpin")
  val rotationAngle by rotationTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(durationMillis = 7000, easing = LinearEasing)),
    label = "vinylRotation",
  )
  val activeRotation = if (isPlaying) rotationAngle else 0f

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val radius = this.size.minDimension / 2f
      drawCircle(
        brush =
          Brush.sweepGradient(
            listOf(
              Color(0xFF151518),
              Color(0xFF2E2E35),
              Color(0xFF101012),
              Color(0xFF28282E),
              Color(0xFF151518),
            )
          ),
        radius = radius,
      )
      // Concentric vinyl record grooves
      val grooveRadii = listOf(0.95f, 0.89f, 0.83f, 0.77f, 0.71f, 0.65f, 0.59f)
      grooveRadii.forEachIndexed { idx, frac ->
        drawCircle(
          color = if (idx % 2 == 0) Color(0x33FFFFFF) else Color(0x66000000),
          radius = radius * frac,
          style = Stroke(width = 1.6f),
        )
      }
      drawCircle(
        color = Color(0x28FFFFFF),
        radius = radius - 1f,
        style = Stroke(width = 2f),
      )
    }

    Box(
      modifier =
        Modifier.size(size * 0.50f)
          .graphicsLayer { rotationZ = activeRotation }
          .clip(CircleShape)
          .background(Color(0xFF222228))
          .border(2.dp, Color(0xFF101012), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      if (artworkUrl.isNotBlank()) {
        AsyncImage(
          model = artworkUrl,
          contentDescription = title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Icon(
          imageVector = Icons.Filled.MusicNote,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(size * 0.20f),
        )
      }
    }
  }
}

@Composable
fun StoryMusicClipSelector(
  clipStartMs: Long,
  totalDurationMs: Long,
  onClipStartChange: (Long) -> Unit,
  clipDurationMs: Long = STORY_CLIP_DURATION_MS,
  isFullMusicMode: Boolean = false,
  isPlaying: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val safeTotalMs = totalDurationMs.coerceAtLeast(15_000L)
  val maxStartMs = computeMaxClipStartMs(safeTotalMs, clipDurationMs, isFullMusicMode)
  val clampedStartMs = clipStartMs.coerceIn(0L, maxStartMs)
  val effectiveSpanMs =
    if (isFullMusicMode || clipDurationMs >= safeTotalMs) {
      (safeTotalMs - clampedStartMs).coerceAtLeast(5_000L)
    } else {
      clipDurationMs.coerceAtMost(safeTotalMs)
    }
  val latestStartMs by rememberUpdatedState(clampedStartMs)
  val latestOnChange by rememberUpdatedState(onClipStartChange)

  // Live left-to-right playback sweep inside Instagram's centered rainbow window
  val sweepTransition = rememberInfiniteTransition(label = "igWaveformPlaySweep")
  val sweepDurationMs = effectiveSpanMs.coerceIn(5_000L, 15_000L).toInt()
  val playheadSweep by sweepTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(durationMillis = sweepDurationMs, easing = LinearEasing)),
    label = "igWaveformSweepFrac",
  )
  val activeSweep = if (isPlaying) playheadSweep else 0f

  // Instagram centered selection box visual fraction (scales smoothly with 5s..60s clip length)
  val selectionWindowWidthFraction =
    when {
      isFullMusicMode -> 0.68f
      clipDurationMs <= 6_000L -> 0.28f
      clipDurationMs <= 10_000L -> 0.36f
      clipDurationMs <= 15_000L -> 0.44f
      clipDurationMs <= 30_000L -> 0.56f
      else -> 0.64f
    }

  Column(
    modifier = modifier.fillMaxWidth().testTag("story_music_clip_selector"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // AUTHENTIC INSTAGRAM SCROLLING WAVEFORM: Centered Rainbow Selection Frame + Dense Full-Song Sliding Vertical Bars
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxWidth()
          .height(64.dp)
          .clip(RoundedCornerShape(12.dp))
          .pointerInput(safeTotalMs, maxStartMs, effectiveSpanMs) {
            var dragAccumulatorMs = 0.0
            detectHorizontalDragGestures(
              onDragStart = {
                dragAccumulatorMs = latestStartMs.toDouble()
              },
              onHorizontalDrag = { change, dragAmount ->
                change.consume()
                if (maxStartMs > 0L && size.width > 0) {
                  val msPerFullWidth =
                    if (safeTotalMs <= 45_000L) {
                      (safeTotalMs.toDouble() * 0.85).coerceAtLeast(effectiveSpanMs.toDouble())
                    } else {
                      minOf(safeTotalMs.toDouble() * 0.45, 70_000.0).coerceAtLeast(effectiveSpanMs.toDouble())
                    }
                  val deltaMs = (-dragAmount.toDouble() / size.width.toDouble()) * msPerFullWidth
                  dragAccumulatorMs = (dragAccumulatorMs + deltaMs).coerceIn(0.0, maxStartMs.toDouble())
                  val snappedMs = ((dragAccumulatorMs / 250.0).roundToLong() * 250L).coerceIn(0L, maxStartMs)
                  latestOnChange(snappedMs)
                }
              },
            )
          },
      contentAlignment = Alignment.Center,
    ) {
      val boxWidthDp = maxWidth * selectionWindowWidthFraction

      // 1. Subtle gradient glow behind the centered Instagram selection window
      Box(
        modifier =
          Modifier.width(boxWidthDp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(
              Brush.horizontalGradient(
                listOf(
                  Color(0x52FEDA75),
                  Color(0x52FA7E1E),
                  Color(0x58D62976),
                  Color(0x52962FBF),
                )
              )
            )
      )

      // 2. Dense Continuous Full-Song Waveform (always tight ~5.5dp pitch like real Instagram, O(visible) 120fps!)
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val windowW = w * selectionWindowWidthFraction
        val windowLeft = (w - windowW) / 2f
        val windowRight = windowLeft + windowW
        val barWidthPx = 2.6.dp.toPx()
        val barPitchPx = 5.5.dp.toPx()
        val barsInWindow = (windowW / barPitchPx).coerceAtLeast(10f)
        val msPerBar = (effectiveSpanMs.toFloat() / barsInWindow).coerceIn(180f, 3_500f)
        val pxPerMs = barPitchPx / msPerBar
        val totalSongBars = (safeTotalMs / msPerBar).toInt().coerceAtLeast(24)

        val barCorner = CornerRadius(barWidthPx / 2f, barWidthPx / 2f)
        val maxBarH = h * 0.72f
        val minBarH = h * 0.14f
        val sweepX = windowLeft + windowW * activeSweep

        val minVisibleTimeMs = clampedStartMs - ((windowLeft + barPitchPx) / pxPerMs)
        val maxVisibleTimeMs = clampedStartMs + ((w - windowLeft + barPitchPx) / pxPerMs)
        val firstIdx = (minVisibleTimeMs / msPerBar).toInt().coerceAtLeast(0)
        val lastIdx = (maxVisibleTimeMs / msPerBar).toInt().coerceAtMost(totalSongBars)

        for (idx in firstIdx..lastIdx) {
          val barTimeMs = idx * msPerBar
          val x = windowLeft + (barTimeMs - clampedStartMs) * pxPerMs
          if (x < -barWidthPx || x > w + barWidthPx) continue

          val base = WAVEFORM_PATTERN[idx % WAVEFORM_PATTERN.size]
          val sectionWave = 0.72f + 0.28f * kotlin.math.sin(idx * 0.23f)
          val amp = (base * sectionWave).coerceIn(0.18f, 1.0f)
          val barH = (maxBarH * amp).coerceAtLeast(minBarH)
          val top = (h - barH) / 2f
          val insideWindow = x >= windowLeft + 2f && x <= windowRight - 2f
          val edgeFade =
            minOf((x / (w * 0.14f)).coerceIn(0f, 1f), ((w - x) / (w * 0.14f)).coerceIn(0f, 1f))
          val barColor =
            when {
              insideWindow && x <= sweepX -> Color.White
              insideWindow -> Color(0xCCFFFFFF)
              else -> Color.White.copy(alpha = 0.36f * edgeFade)
            }
          drawRoundRect(
            color = barColor,
            topLeft = Offset(x - barWidthPx / 2f, top),
            size = Size(barWidthPx, barH),
            cornerRadius = barCorner,
          )
        }
      }

      // 3. Crisp Centered Instagram Rainbow Gradient Border Frame (always frames the active clip!)
      Box(
        modifier =
          Modifier.width(boxWidthDp)
            .fillMaxHeight()
            .border(2.2.dp, IG_RAINBOW_BRUSH, RoundedCornerShape(12.dp))
      )
    }

    // Minimal Instagram Clip Time Indicator Row (shows exact clip range out of FULL song length!)
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val endMs =
        if (isFullMusicMode) safeTotalMs
        else (clampedStartMs + clipDurationMs).coerceAtMost(safeTotalMs)
      Text(
        text = "${formatClipTimeMs(clampedStartMs)} – ${formatClipTimeMs(endMs)}",
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xCCFFFFFF),
      )
      Text(
        text =
          if (isFullMusicMode) "Full song"
          else "${(effectiveSpanMs / 1000L).coerceAtLeast(5L)}s clip",
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0x99FFFFFF),
      )
      Text(
        text = formatClipTimeMs(safeTotalMs),
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xAAFFFFFF),
      )
    }
  }
}

@Composable
fun AnimatedEqualizerBars(
  isPlaying: Boolean,
  color: Color = TraomGold,
  modifier: Modifier = Modifier,
) {
  val transition = rememberInfiniteTransition(label = "eqBars")
  val b1 by transition.animateFloat(
    initialValue = 0.3f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
    label = "bar1",
  )
  val b2 by transition.animateFloat(
    initialValue = 0.9f,
    targetValue = 0.25f,
    animationSpec = infiniteRepeatable(tween(540, easing = LinearEasing), RepeatMode.Reverse),
    label = "bar2",
  )
  val b3 by transition.animateFloat(
    initialValue = 0.4f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
    label = "bar3",
  )
  val heights = if (isPlaying) listOf(b1, b2, b3) else listOf(0.35f, 0.55f, 0.35f)
  Row(
    modifier = modifier.height(14.dp),
    horizontalArrangement = Arrangement.spacedBy(2.dp),
    verticalAlignment = Alignment.Bottom,
  ) {
    heights.forEach { frac ->
      Box(
        modifier =
          Modifier.width(2.5.dp)
            .height((14f * frac).dp)
            .clip(RoundedCornerShape(2.dp))
            .background(color)
      )
    }
  }
}

@Composable
fun StoryMusicPickerDialog(
  selectedTitle: String,
  selectedArtist: String,
  selectedUri: String,
  selectedStyle: String,
  selectedStartMs: Long = 0L,
  selectedLyricLine: String = "",
  selectedClipDurationMs: Long = STORY_CLIP_DURATION_MS,
  onSelectMusic: (
    title: String,
    artist: String,
    uri: String,
    style: String,
    startMs: Long,
    lyricLine: String,
    clipDurationMs: Long,
  ) -> Unit,
  onClearMusic: () -> Unit,
  onDismiss: () -> Unit,
  useDialogWindow: Boolean = true,
  backgroundBitmap: ImageBitmap? = null,
  backgroundColorFilter: ColorFilter? = null,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("For you") }
  var savedTracks by remember { mutableStateOf<List<StoryMusicTrack>>(emptyList()) }
  LaunchedEffect(Unit) {
    savedTracks = withContext(Dispatchers.IO) { SavedStoryMusicStore.loadSaved(context) }
  }
  var localTitle by remember { mutableStateOf(selectedTitle) }
  var localArtist by remember { mutableStateOf(selectedArtist) }
  var localUri by remember { mutableStateOf(selectedUri) }
  var localArtwork by remember { mutableStateOf(StoryMusicApi.cachedArtworkUrl(selectedTitle, selectedArtist).orEmpty()) }
  var localStyle by remember { mutableStateOf(sanitizeStoryMusicStyle(selectedStyle)) }
  var lastVisibleStyle by remember {
    mutableStateOf(
      selectedStyle.takeIf { it in listOf("vinyl", "pill", "card") } ?: "vinyl"
    )
  }
  val isStickerHidden = isHiddenStoryMusicStyle(localStyle)
  var localStartMs by remember { mutableLongStateOf(selectedStartMs.coerceAtLeast(0L)) }
  var isFullMusicMode by remember { mutableStateOf(false) }
  var clipWindowMs by remember {
    mutableLongStateOf(
      if (selectedClipDurationMs in STORY_CLIP_MIN_MS..STORY_MAX_DURATION_MS) {
        clampInstagramMusicClipMs(selectedClipDurationMs)
      } else if (selectedClipDurationMs > STORY_MAX_DURATION_MS) {
        STORY_MAX_DURATION_MS
      } else {
        STORY_CLIP_DURATION_MS
      }
    )
  }
  var showDurationPicker by remember { mutableStateOf(false) }
  val initialTrackDur =
    remember(selectedTitle, selectedArtist) {
      maxOf(
        StoryMusicApi.cachedFullDurationMs(selectedTitle, selectedArtist) ?: 0L,
        if (selectedTitle.isNotBlank()) StoryMusicCatalog.findByTitle(selectedTitle)?.durationMs ?: 0L else 0L,
        30_000L,
      )
    }
  var activeDurationMs by remember { mutableLongStateOf(initialTrackDur) }
  var actualAudioDurationMs by remember { mutableLongStateOf(30_000L) }
  var hasDetectedAudioDuration by remember { mutableStateOf(false) }
  var hasFullAudioSource by remember {
    mutableStateOf(
      selectedUri.startsWith("content://") ||
        StoryMusicApi.cachedIsFullAudioStream(selectedTitle, selectedArtist)
    )
  }
  var isPreviewPlaying by remember { mutableStateOf(selectedTitle.isNotBlank()) }
  var inClipEditorStep by remember { mutableStateOf(selectedTitle.isNotBlank()) }

  val toggleStickerVisibility: () -> Unit = {
    if (!isHiddenStoryMusicStyle(localStyle)) {
      lastVisibleStyle = localStyle
      localStyle = STORY_MUSIC_STYLE_HIDDEN
    } else {
      localStyle = toggleHiddenStoryMusicStyle(localStyle, lastVisibleStyle)
    }
  }
  var remoteResults by remember { mutableStateOf<List<StoryMusicTrack>>(emptyList()) }
  var tabTracks by remember { mutableStateOf<List<StoryMusicTrack>>(emptyList()) }
  var tabPage by remember { mutableIntStateOf(0) }
  var isLoadingMore by remember { mutableStateOf(false) }
  var hasMorePages by remember { mutableStateOf(true) }
  var isSearchingRemote by remember { mutableStateOf(false) }
  var isLoadingTab by remember { mutableStateOf(false) }
  var reloadTick by remember { mutableIntStateOf(0) }
  var metadataTick by remember { mutableIntStateOf(0) }

  LaunchedEffect(localUri) {
    if (localUri.startsWith("content://")) {
      val dur = withContext(Dispatchers.IO) { resolveAudioDurationMs(context, Uri.parse(localUri)) }
      activeDurationMs = dur.coerceAtLeast(30_000L)
      actualAudioDurationMs = activeDurationMs
      hasFullAudioSource = true
    }
  }

  LaunchedEffect(localTitle, localArtist) {
    if (localTitle.isNotBlank()) {
      if (localArtwork.isBlank() && !localUri.startsWith("content://")) {
        StoryMusicApi.resolvePreviewUrl(localTitle, localArtist)
        localArtwork = StoryMusicApi.cachedArtworkUrl(localTitle, localArtist).orEmpty()
        if (localUri.isBlank()) {
          localUri = StoryMusicApi.cachedPreviewUrl(localTitle, localArtist).orEmpty()
        }
        val cachedDur = StoryMusicApi.cachedFullDurationMs(localTitle, localArtist)
        if (cachedDur != null && cachedDur > activeDurationMs) {
          activeDurationMs = cachedDur
        }
        if (StoryMusicApi.cachedIsFullAudioStream(localTitle, localArtist)) {
          hasFullAudioSource = true
        }
        metadataTick++
      }
    }
  }

  LaunchedEffect(Unit) {
    if (StoryMusicApi.shouldAutoRefreshSession()) {
      StoryMusicApi.beginFreshStoryMusicSession()
    }
  }

  LaunchedEffect(selectedCategory, reloadTick) {
    if (selectedCategory != "Saved") {
      isLoadingTab = true
      isLoadingMore = false
      tabPage = 0
      hasMorePages = StoryMusicCatalog.totalPagesForTab(selectedCategory) > 1
      tabTracks = StoryMusicApi.fetchTabSongs(selectedCategory, limit = 55, page = 0)
      isLoadingTab = false
    }
  }

  LaunchedEffect(searchQuery, reloadTick) {
    val clean = searchQuery.trim()
    if (clean.length < 2) {
      remoteResults = emptyList()
      isSearchingRemote = false
    } else {
      isSearchingRemote = true
      delay(350L)
      remoteResults = StoryMusicApi.searchSongs(clean, limit = 45)
      isSearchingRemote = false
    }
  }

  // 1:1 full-song timeline: shows the exact multi-minute song duration immediately and locks
  // onto the MediaPlayer-verified duration once prepared (never capped to 30s).
  val scrubberDurationMs =
    when {
      hasDetectedAudioDuration && actualAudioDurationMs > 3_000L -> actualAudioDurationMs
      activeDurationMs > 30_000L -> activeDurationMs
      else -> 180_000L
    }

  val activePlaybackClipMs =
    if (isFullMusicMode) {
      (scrubberDurationMs - localStartMs).coerceAtLeast(STORY_CLIP_MIN_MS)
    } else {
      clipWindowMs.coerceAtMost(scrubberDurationMs)
    }

  var isAudioBuffering by remember { mutableStateOf(false) }
  var hasAudioPlaybackError by remember { mutableStateOf(false) }

  // Keep player mounted whenever a song is selected so Pause/Play is INSTANT (<10ms) with zero re-buffering!
  if (localTitle.isNotBlank() || localUri.isNotBlank()) {
    StoryMusicPlaybackEffect(
      musicTitle = localTitle,
      musicArtist = localArtist,
      isPaused = !isPreviewPlaying,
      isMuted = false,
      musicUri = localUri,
      clipStartMs = localStartMs,
      clipDurationMs = activePlaybackClipMs,
      timelineTotalMs = 0L,
      onDurationKnown = { detected ->
        actualAudioDurationMs = detected
        hasDetectedAudioDuration = true
        if (detected > 35_000L) {
          hasFullAudioSource = true
          if (detected > activeDurationMs) {
            activeDurationMs = detected
          }
        }
        val realPlayable = if (detected > 3_000L) detected else activeDurationMs.coerceAtLeast(30_000L)
        val maxAllowed = computeMaxClipStartMs(realPlayable, clipWindowMs, isFullMusicMode)
        if (localStartMs > maxAllowed) {
          localStartMs = maxAllowed
        }
      },
      onPlaybackStatusChange = { buffering, _, failed ->
        isAudioBuffering = buffering
        hasAudioPlaybackError = failed
      },
    )
  }

  val displayTracks =
    remember(remoteResults, tabTracks, searchQuery, selectedCategory, savedTracks, metadataTick) {
      when {
        searchQuery.trim().length >= 2 -> remoteResults
        selectedCategory == "Saved" -> savedTracks
        else -> tabTracks
      }
    }

  // Preload album cover art in parallel so every row renders authentic album art like Instagram
  LaunchedEffect(selectedCategory, searchQuery, displayTracks.size) {
    if (displayTracks.isNotEmpty()) {
      val updated = StoryMusicApi.preloadMetadata(displayTracks)
      if (updated > 0) {
        metadataTick++
      }
    }
  }

  val styleOptions =
    listOf(
      "card" to Pair(Icons.Filled.ViewAgenda, "Card"),
      "pill" to Pair(Icons.Filled.GraphicEq, "Pill"),
      "vinyl" to Pair(Icons.Filled.Album, "Vinyl"),
      STORY_MUSIC_STYLE_HIDDEN to Pair(Icons.Filled.VisibilityOff, "Hide"),
    )

  val pickerContent: @Composable () -> Unit = {
    BackHandler(enabled = !useDialogWindow || inClipEditorStep) {
      if (inClipEditorStep) {
        inClipEditorStep = false
      } else {
        isPreviewPlaying = false
        onDismiss()
      }
    }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(if (inClipEditorStep) Color(0xFF0A0A0C) else Color(0x99000000))
          .clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
          ) {
            if (!inClipEditorStep) {
              isPreviewPlaying = false
              onDismiss()
            }
          },
      contentAlignment = Alignment.BottomCenter,
    ) {
      Surface(
        color = if (inClipEditorStep) Color(0xFF0E0E10) else IgSheetBg,
        shape = if (inClipEditorStep) RoundedCornerShape(0.dp) else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier =
          Modifier.fillMaxWidth()
            .then(if (inClipEditorStep) Modifier.fillMaxSize() else Modifier.fillMaxHeight(0.92f))
            .clickable(
              indication = null,
              interactionSource = remember { MutableInteractionSource() },
            ) {}
            .testTag("story_music_picker_dialog"),
      ) {
        if (!inClipEditorStep) {
          // STEP 1: Authentic Instagram Music Browser (Clean Search + Pill Tabs + Device MP3 + Full Song List)
          Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
          ) {
            // Drag Handle
            Box(
              modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Box(
                modifier =
                  Modifier.width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF5A5A60))
              )
            }

            // Pure Instagram Full-Width Rounded "Search music..." Bar
            Surface(
              color = IgSearchBg,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(42.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = IgMutedText, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                  if (searchQuery.isEmpty()) {
                    Text("Search music...", color = IgMutedText, fontSize = 15.sp)
                  }
                  BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth().testTag("story_music_search_input"),
                  )
                }
                if (searchQuery.isNotEmpty()) {
                  IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = IgMutedText, modifier = Modifier.size(16.dp))
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Horizontal Pill Tabs ("For you", "Trending", "Full Audio", "Saved", ...)
            LazyRow(
              contentPadding = PaddingValues(horizontal = 16.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(StoryMusicCatalog.categories) { cat ->
                val selected = selectedCategory == cat && searchQuery.isBlank()
                Surface(
                  onClick = {
                    searchQuery = ""
                    selectedCategory = cat
                  },
                  color = if (selected) Color.White else IgSearchBg,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("music_tab_${cat.lowercase().replace(" ", "_")}"),
                ) {
                  Text(
                    text = cat,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (selected) Color(0xFF121212) else Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isSearchingRemote || (isLoadingTab && tabTracks.isEmpty())) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                Text("Loading songs...", style = MaterialTheme.typography.labelSmall, color = IgMutedText)
              }
            } else if (displayTracks.isNotEmpty() && searchQuery.trim().length >= 2) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${displayTracks.size} results",
                  style = MaterialTheme.typography.labelSmall,
                  color = IgMutedText,
                )
              }
            }

            // Full-height Clean Instagram Song List
            LazyColumn(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (selectedCategory == "Saved" && displayTracks.isEmpty()) {
                item(key = "empty_saved") {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = IgMutedText, modifier = Modifier.size(36.dp))
                    Text("No saved songs yet", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Tap the bookmark icon on any song to save it here.", style = MaterialTheme.typography.bodySmall, color = IgMutedText)
                  }
                }
              } else if (!isLoadingTab && !isSearchingRemote && displayTracks.isEmpty()) {
                item(key = "empty_full_audio_retry") {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = IgMutedText, modifier = Modifier.size(36.dp))
                    Text(
                      text = if (searchQuery.trim().length >= 2) "No songs found" else "Couldn't load songs",
                      color = Color.White,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text =
                        if (searchQuery.trim().length >= 2) "Try another song or artist keyword."
                        else "Check your internet connection and try again.",
                      style = MaterialTheme.typography.bodySmall,
                      color = IgMutedText,
                      textAlign = TextAlign.Center,
                    )
                    Surface(
                      onClick = {
                        StoryMusicApi.clearTabCache(selectedCategory)
                        reloadTick++
                      },
                      color = Color.White,
                      shape = RoundedCornerShape(20.dp),
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("story_music_retry_button"),
                    ) {
                      Text(
                        text = "Try again",
                        color = Color(0xFF121212),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                      )
                    }
                  }
                }
              }

              items(displayTracks, key = { "${it.id}_${it.previewUrl.hashCode()}" }) { track ->
                val isSelected = localTitle.equals(track.title, ignoreCase = true)
                val isPreviewing = isPreviewPlaying && isSelected
                val isBookmarked =
                  savedTracks.any {
                    it.title.equals(track.title, ignoreCase = true) && it.artist.equals(track.artist, ignoreCase = true)
                  }
                val coverUrl =
                  track.artworkUrl.ifBlank { StoryMusicApi.cachedArtworkUrl(track.title, track.artist).orEmpty() }

                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .clickable {
                        val isSameTrack =
                          localTitle.equals(track.title, ignoreCase = true) &&
                            localArtist.equals(track.artist, ignoreCase = true)
                        localTitle = track.title
                        localArtist = track.artist
                        localUri =
                          track.previewUrl.ifBlank { StoryMusicApi.cachedPreviewUrl(track.title, track.artist).orEmpty() }
                        localArtwork = coverUrl
                        if (!isSameTrack) {
                          localStartMs = 0L
                          hasDetectedAudioDuration = false
                        }
                        activeDurationMs =
                          maxOf(
                            track.durationMs,
                            StoryMusicApi.cachedFullDurationMs(track.title, track.artist) ?: 0L,
                            30_000L,
                          )
                        hasFullAudioSource =
                          track.isFullAudioStream ||
                            localUri.startsWith("content://") ||
                            StoryMusicApi.cachedIsFullAudioStream(track.title, track.artist)
                        if (!isSameTrack) {
                          isFullMusicMode = false
                        }
                        isPreviewPlaying = true
                        inClipEditorStep = true
                      }
                      .padding(vertical = 3.dp)
                      .testTag("picker_music_${track.id}"),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  // Tap Album Art to Play/Pause preview right inside the browser
                  Box(
                    modifier =
                      Modifier.size(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF2A2A2E))
                        .clickable {
                          if (isPreviewing) {
                            isPreviewPlaying = false
                          } else {
                            val isSameTrack =
                              localTitle.equals(track.title, ignoreCase = true) &&
                                localArtist.equals(track.artist, ignoreCase = true)
                            localTitle = track.title
                            localArtist = track.artist
                            localUri =
                              track.previewUrl.ifBlank { StoryMusicApi.cachedPreviewUrl(track.title, track.artist).orEmpty() }
                            localArtwork = coverUrl
                            if (!isSameTrack) {
                              localStartMs = 0L
                              hasDetectedAudioDuration = false
                            }
                            activeDurationMs =
                              maxOf(
                                track.durationMs,
                                StoryMusicApi.cachedFullDurationMs(track.title, track.artist) ?: 0L,
                                30_000L,
                              )
                            hasFullAudioSource =
                              track.isFullAudioStream ||
                                localUri.startsWith("content://") ||
                                StoryMusicApi.cachedIsFullAudioStream(track.title, track.artist)
                            isPreviewPlaying = true
                          }
                        },
                    contentAlignment = Alignment.Center,
                  ) {
                    if (coverUrl.isNotBlank()) {
                      AsyncImage(
                        model = coverUrl,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    } else {
                      Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    if (isPreviewing) {
                      Box(
                        modifier = Modifier.fillMaxSize().background(Color(0x88000000)),
                        contentAlignment = Alignment.Center,
                      ) {
                        AnimatedEqualizerBars(isPlaying = true, color = Color.White)
                      }
                    }
                  }

                  Spacer(modifier = Modifier.width(12.dp))

                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = track.title,
                      fontSize = 15.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = Color.White,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      if (track.isTrending) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                          contentDescription = null,
                          tint = IgMutedText,
                          modifier = Modifier.size(14.dp),
                        )
                      }
                      Text(
                        text = "${track.artist} • ${track.durationLabel}",
                        fontSize = 13.sp,
                        color = IgMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

                  IconButton(
                    onClick = {
                      scope.launch {
                        savedTracks = withContext(Dispatchers.IO) { SavedStoryMusicStore.toggleSaved(context, track) }
                      }
                    },
                    modifier = Modifier.size(42.dp).testTag("bookmark_${track.id}"),
                  ) {
                    Icon(
                      imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                      contentDescription = if (isBookmarked) "Remove bookmark" else "Save song",
                      tint = if (isBookmarked) Color.White else IgMutedText,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                }
              }

              if (
                selectedCategory != "Saved" &&
                  searchQuery.trim().length < 2 &&
                  displayTracks.isNotEmpty() &&
                  hasMorePages
              ) {
                item(key = "load_more_songs_footer") {
                  Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Surface(
                      onClick = {
                        if (!isLoadingMore) {
                          val activeCat = selectedCategory
                          val nextPage = tabPage + 1
                          isLoadingMore = true
                          scope.launch {
                            val more = StoryMusicApi.fetchTabSongs(activeCat, limit = 50, page = nextPage)
                            if (selectedCategory == activeCat) {
                              if (more.isNotEmpty()) {
                                tabTracks = StoryMusicApi.mergeStoryMusicTracks(tabTracks + more, limit = 220)
                              }
                              tabPage = nextPage
                              hasMorePages = nextPage + 1 < StoryMusicCatalog.totalPagesForTab(activeCat)
                            }
                            isLoadingMore = false
                          }
                        }
                      },
                      color = IgSearchBg,
                      shape = RoundedCornerShape(24.dp),
                      border = BorderStroke(1.dp, Color(0xFF3A3A42)),
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("story_music_load_more_button"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        if (isLoadingMore) {
                          CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                          )
                          Text(
                            text = "Loading more songs...",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                          )
                        } else {
                          Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Load more songs",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                          )
                          Text(
                            text = "Load more songs",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            // Compact bottom bar ONLY if a song is already picked, keeping the browser list clean
            if (localTitle.isNotBlank()) {
              HorizontalDivider(color = Color(0xFF2A2A30))
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .background(Color(0xFF141416))
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.size(36.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(Color(0xFF2A2A2E))
                      .clickable { isPreviewPlaying = !isPreviewPlaying },
                  contentAlignment = Alignment.Center,
                ) {
                  if (localArtwork.isNotBlank()) {
                    AsyncImage(
                      model = localArtwork,
                      contentDescription = null,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                  } else {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                  }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = localTitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val summaryRange =
                    buildString {
                      if (isFullMusicMode) {
                        append("${formatClipTimeMs(localStartMs)} – Full (${formatClipTimeMs(scrubberDurationMs)})")
                      } else {
                        append(
                          "${formatClipTimeMs(localStartMs)} – ${formatClipTimeMs((localStartMs + clipWindowMs).coerceAtMost(scrubberDurationMs))}"
                        )
                      }
                      if (isHiddenStoryMusicStyle(localStyle)) {
                        append(" • Sticker Hidden")
                      }
                    }
                  Text(
                    text = summaryRange,
                    fontSize = 11.sp,
                    color = if (isHiddenStoryMusicStyle(localStyle)) TraomGold else IgMutedText,
                  )
                }
                TextButton(
                  onClick = { inClipEditorStep = true },
                ) {
                  Text("Trim", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Button(
                  onClick = {
                    isPreviewPlaying = false
                    val activeUri =
                      if (localUri.isNotBlank()) localUri
                      else StoryMusicApi.cachedPreviewUrl(localTitle, localArtist).orEmpty()
                    val finalClipMs =
                      if (isFullMusicMode) {
                        (scrubberDurationMs - localStartMs).coerceAtLeast(STORY_CLIP_MIN_MS)
                      } else {
                        clipWindowMs.coerceAtMost(scrubberDurationMs)
                      }
                    onSelectMusic(
                      localTitle,
                      localArtist.ifBlank { "Original Audio" },
                      activeUri,
                      sanitizeStoryMusicStyle(localStyle),
                      localStartMs.coerceAtLeast(0L),
                      "",
                      finalClipMs,
                    )
                    onDismiss()
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF121212)),
                  shape = RoundedCornerShape(18.dp),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                  modifier = Modifier.height(34.dp).testTag("story_music_picker_done_button"),
                ) {
                  Text("Done", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
              }
            }
          }
        } else {
          // STEP 2: Full-Screen Instagram Music Clip & Full Song Editor
          var accentMode by remember { mutableIntStateOf(0) }
          val stickerAccent =
            when (accentMode % 3) {
              1 -> TraomGold
              2 -> Color(0xFFFD5949)
              else -> Color.White
            }

          val (photoBgTop, photoBgBottom) = rememberStoryBackdropColors(backgroundBitmap)

          Box(modifier = Modifier.fillMaxSize()) {
            // LIVE STORY PHOTO BACKGROUND (just like Instagram: see your actual photo behind the music sticker!)
            if (backgroundBitmap != null) {
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(listOf(photoBgTop, photoBgBottom))),
                contentAlignment = Alignment.Center,
              ) {
                Image(
                  bitmap = backgroundBitmap,
                  contentDescription = null,
                  contentScale = ContentScale.Fit,
                  colorFilter = backgroundColorFilter,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .background(
                      Brush.verticalGradient(
                        0.0f to Color(0x9E000000),
                        0.22f to Color(0x36000000),
                        0.68f to Color(0x55000000),
                        1.0f to Color(0xE8000000),
                      )
                    )
              )
            } else {
              if (localArtwork.isNotBlank()) {
                AsyncImage(
                  model = localArtwork,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize().alpha(0.22f),
                )
              }
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .background(
                      Brush.verticalGradient(
                        listOf(Color(0xCC0D0D10), Color(0xAA121216), Color(0xEE08080A))
                      )
                    )
              )
            }

            Column(
              modifier =
                Modifier.fillMaxSize()
                  .windowInsetsPadding(WindowInsets.safeDrawing)
                  .padding(bottom = 14.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              // Authentic Instagram Top Bar: Back | [Cover Art + Color Wheel] | Done
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                IconButton(onClick = { inClipEditorStep = false }) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to songs",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                  )
                }

                Row(
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  // Album cover thumbnail pill (tap to switch song)
                  Box(
                    modifier =
                      Modifier.size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.5.dp, Color.White, RoundedCornerShape(8.dp))
                        .background(Color(0xFF28282E))
                        .clickable { inClipEditorStep = false },
                    contentAlignment = Alignment.Center,
                  ) {
                    if (localArtwork.isNotBlank()) {
                      AsyncImage(
                        model = localArtwork,
                        contentDescription = localTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    } else {
                      Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                  }

                  // Instagram Rainbow Color Wheel (only when sticker is visible)
                  if (!isStickerHidden) {
                    Box(
                      modifier =
                        Modifier.size(30.dp)
                          .clip(CircleShape)
                          .background(
                            Brush.sweepGradient(
                              listOf(
                                Color(0xFFFF3B30),
                                Color(0xFFFFCC00),
                                Color(0xFF34C759),
                                Color(0xFF007AFF),
                                Color(0xFFAF52DE),
                                Color(0xFFFF3B30),
                              )
                            )
                          )
                          .border(2.dp, Color.White, CircleShape)
                          .clickable { accentMode++ }
                    )
                  }
                }

                TextButton(
                  onClick = {
                    isPreviewPlaying = false
                    val activeUri =
                      if (localUri.isNotBlank()) localUri
                      else StoryMusicApi.cachedPreviewUrl(localTitle, localArtist).orEmpty()
                    val finalClipMs =
                      if (isFullMusicMode) {
                        (scrubberDurationMs - localStartMs).coerceAtLeast(STORY_CLIP_MIN_MS)
                      } else {
                        clipWindowMs.coerceAtMost(scrubberDurationMs)
                      }
                    onSelectMusic(
                      localTitle.ifBlank { "Story Song" },
                      localArtist.ifBlank { "Original Audio" },
                      activeUri,
                      sanitizeStoryMusicStyle(localStyle),
                      localStartMs.coerceAtLeast(0L),
                      "",
                      finalClipMs,
                    )
                    onDismiss()
                  },
                  modifier = Modifier.testTag("story_music_picker_done_button"),
                ) {
                  Text(
                    text = "Done",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }

              // Center Stage: Music Sticker Preview
              Column(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                AnimatedContent(
                  targetState = localStyle,
                  transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.94f, animationSpec = tween(200))) togetherWith
                      fadeOut(tween(150))
                  },
                  label = "storyMusicStageStyleTransition",
                ) { animatedStyle ->
                  when (animatedStyle) {
                    "card" -> {
                      Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        Box(
                          modifier =
                            Modifier.size(132.dp)
                              .clip(RoundedCornerShape(18.dp))
                              .background(Color(0xFF26262C))
                              .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(18.dp)),
                          contentAlignment = Alignment.Center,
                        ) {
                          if (localArtwork.isNotBlank()) {
                            AsyncImage(
                              model = localArtwork,
                              contentDescription = localTitle,
                              contentScale = ContentScale.Crop,
                              modifier = Modifier.fillMaxSize(),
                            )
                          } else {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
                          }
                        }
                        Text(
                          text = localTitle,
                          fontSize = 18.sp,
                          fontWeight = FontWeight.Bold,
                          color = stickerAccent,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = localArtist,
                          fontSize = 14.sp,
                          color = Color(0xFFD0D0D6),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                    "pill" -> {
                      Surface(
                        color = Color(0xCC1E1E24),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.dp, stickerAccent.copy(alpha = 0.45f)),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF2E2E34)),
                            contentAlignment = Alignment.Center,
                          ) {
                            if (localArtwork.isNotBlank()) {
                              AsyncImage(
                                model = localArtwork,
                                contentDescription = localTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                              )
                            } else {
                              Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                          }
                          Spacer(modifier = Modifier.width(12.dp))
                          Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                              text = localTitle,
                              fontSize = 15.sp,
                              fontWeight = FontWeight.Bold,
                              color = stickerAccent,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                              text = localArtist,
                              fontSize = 12.sp,
                              color = Color(0xFFD0D0D6),
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                          Spacer(modifier = Modifier.width(12.dp))
                          AnimatedEqualizerBars(isPlaying = isPreviewPlaying, color = stickerAccent)
                        }
                      }
                    }
                    STORY_MUSIC_STYLE_HIDDEN -> {
                      // True Instagram Audio-Only preview: no bulky card blocking the photo, just a clean minimal status pill
                      Surface(
                        color = Color(0xA6141418),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(0.8.dp, Color(0x2EFFFFFF)),
                        modifier = Modifier.testTag("story_music_hidden_stage_card"),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                          AnimatedEqualizerBars(isPlaying = isPreviewPlaying, color = Color.White)
                          Text(
                            text = "${localTitle.ifBlank { "Story Song" }} • Audio only",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                    else -> {
                      // Default Instagram Spinning Vinyl Record Sticker
                      Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                      ) {
                        SpinningVinylDisc(
                          artworkUrl = localArtwork,
                          title = localTitle,
                          isPlaying = isPreviewPlaying,
                          size = 156.dp,
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                          Text(
                            text = localTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = stickerAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Spacer(modifier = Modifier.height(2.dp))
                          Text(
                            text = localArtist,
                            fontSize = 14.sp,
                            color = Color(0xFFD0D0D6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                }
              }

              // Bottom Instagram Dock: Clean Circular Style Switcher + Sleek Thin Scrubber + Rainbow Waveform
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                // 4 Circular Style Switcher Buttons (Card, Pill, Vinyl, Hide)
                Row(
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  styleOptions.forEach { (styleKey, iconAndLabel) ->
                    val (iconVec, rawLabel) = iconAndLabel
                    val isHideOption = styleKey == STORY_MUSIC_STYLE_HIDDEN
                    val picked = localStyle == styleKey
                    val btnBg by
                      animateColorAsState(
                        targetValue = if (picked) Color.White else Color(0x881E1E24),
                        animationSpec = tween(160),
                        label = "styleBtnBg_$styleKey",
                      )
                    Column(
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Surface(
                        onClick = {
                          if (isHideOption) {
                            toggleStickerVisibility()
                          } else {
                            lastVisibleStyle = styleKey
                            localStyle = styleKey
                          }
                        },
                        color = btnBg,
                        shape = CircleShape,
                        border =
                          if (picked) BorderStroke(1.5.dp, Color.White)
                          else BorderStroke(0.8.dp, Color(0x33FFFFFF)),
                        modifier = Modifier.size(44.dp).testTag("story_music_style_$styleKey"),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = iconVec,
                            contentDescription = if (isHideOption && picked) "Show music sticker" else rawLabel,
                            tint = if (picked) Color(0xFF121212) else Color.White,
                            modifier = Modifier.size(20.dp),
                          )
                        }
                      }
                      Text(
                        text = if (isHideOption && picked) "Hidden" else rawLabel,
                        fontSize = 10.sp,
                        fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                        color = if (picked) Color.White else Color(0xB3FFFFFF),
                      )
                    }
                  }
                }

                // Collapsible Instagram Clip Duration Picker (5s..15s standard Instagram + 30s / 60s extended)
                AnimatedVisibility(visible = showDurationPicker) {
                  Surface(
                    color = Color(0xD916161C),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.8.dp, Color(0x33FFFFFF)),
                    modifier = Modifier.fillMaxWidth().testTag("story_music_duration_picker_sheet"),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                      Text(
                        text = "Choose clip length (max 1 min)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xCCFFFFFF),
                      )
                      LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        items(INSTAGRAM_CLIP_DURATION_SECONDS) { sec ->
                          val targetMs = sec * 1000L
                          val isPicked = clipWindowMs == targetMs
                          Surface(
                            onClick = {
                              isFullMusicMode = false
                              clipWindowMs = targetMs
                              val nextMax = computeMaxClipStartMs(scrubberDurationMs, targetMs, false)
                              if (localStartMs > nextMax) localStartMs = nextMax
                              showDurationPicker = false
                              isPreviewPlaying = true
                            },
                            color = if (isPicked) Color.White else Color(0x33FFFFFF),
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp).testTag("story_clip_sec_$sec"),
                          ) {
                            Box(contentAlignment = Alignment.Center) {
                              Text(
                                text = "${sec}s",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPicked) Color(0xFF121216) else Color.White,
                              )
                            }
                          }
                        }
                      }
                    }
                  }
                }

                val maxStartMs = computeMaxClipStartMs(scrubberDurationMs, clipWindowMs, false)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  // Authentic Instagram Circular Duration Selector (default 15s, tap to pick 5s–60s max 1 min)
                  Surface(
                    onClick = { showDurationPicker = !showDurationPicker },
                    color = if (showDurationPicker) Color(0x33FFFFFF) else Color.Transparent,
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, Color.White),
                    modifier = Modifier.size(36.dp).testTag("story_music_duration_cycle"),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = "${(clipWindowMs / 1000L).toInt().coerceIn(5, 60)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                      )
                    }
                  }

                  // Clean Full-Song Thin Progress Bar
                  BoxWithConstraints(
                    modifier =
                      Modifier.weight(1f)
                        .height(36.dp)
                        .pointerInput(scrubberDurationMs, maxStartMs) {
                          detectTapGestures { offset ->
                            if (maxStartMs > 0L && size.width > 0) {
                              val rawFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                              val next = (((rawFrac * maxStartMs) / 1000f).roundToInt() * 1000L).coerceIn(0L, maxStartMs)
                              localStartMs = next
                              isPreviewPlaying = true
                            }
                          }
                        }
                        .pointerInput(scrubberDurationMs, maxStartMs) {
                          detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            if (maxStartMs > 0L && size.width > 0) {
                              val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                              val next = (((frac * maxStartMs) / 500f).roundToInt() * 500L).coerceIn(0L, maxStartMs)
                              localStartMs = next
                              isPreviewPlaying = true
                            }
                          }
                        }
                        .testTag("story_music_clip_slider"),
                    contentAlignment = Alignment.CenterStart,
                  ) {
                    val clipFrac =
                      if (isFullMusicMode) 0.28f
                      else (clipWindowMs.toFloat() / scrubberDurationMs.toFloat().coerceAtLeast(15_000f)).coerceIn(0.08f, 0.45f)
                    val startFrac =
                      if (maxStartMs > 0L) (localStartMs.coerceIn(0L, maxStartMs).toFloat() / maxStartMs.toFloat())
                      else 0f
                    val indicatorWidth = (maxWidth * clipFrac).coerceAtLeast(16.dp)
                    val indicatorOffset = ((maxWidth - indicatorWidth) * startFrac).coerceIn(0.dp, (maxWidth - indicatorWidth).coerceAtLeast(0.dp))

                    // Full-song base track
                    Box(
                      modifier =
                        Modifier.fillMaxWidth()
                          .height(3.dp)
                          .clip(CircleShape)
                          .background(Color(0x4DFFFFFF))
                    )

                    // Active white clip-window bar on the full-song track
                    Box(
                      modifier =
                        Modifier.offset(x = indicatorOffset)
                          .width(indicatorWidth)
                          .height(5.dp)
                          .clip(CircleShape)
                          .background(Color.White)
                    )
                  }

                  // White Circular Pause / Play Button with live subtle buffering indicator
                  IconButton(
                    onClick = {
                      if (hasAudioPlaybackError && localTitle.isNotBlank()) {
                        StoryMusicApi.invalidateCachedPreview(localTitle, localArtist)
                        localUri = ""
                        isPreviewPlaying = true
                      } else {
                        isPreviewPlaying = !isPreviewPlaying
                      }
                    },
                    modifier =
                      Modifier.size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                  ) {
                    if (isPreviewPlaying && isAudioBuffering) {
                      CircularProgressIndicator(
                        color = Color(0xFF121212),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                      )
                    } else {
                      Icon(
                        imageVector = if (isPreviewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPreviewPlaying) "Pause preview" else "Play preview",
                        tint = Color(0xFF121212),
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                }

                StoryMusicClipSelector(
                  clipStartMs = localStartMs,
                  totalDurationMs = scrubberDurationMs,
                  clipDurationMs = activePlaybackClipMs,
                  isFullMusicMode = isFullMusicMode,
                  isPlaying = isPreviewPlaying,
                  onClipStartChange = { nextStart ->
                    localStartMs = nextStart
                    isPreviewPlaying = true
                  },
                )
              }
            }
          }
        }
      }
    }
  }

  if (useDialogWindow) {
    Dialog(
      onDismissRequest = {
        isPreviewPlaying = false
        onDismiss()
      },
      properties =
        DialogProperties(
          usePlatformDefaultWidth = false,
          decorFitsSystemWindows = false,
          dismissOnBackPress = true,
          dismissOnClickOutside = true,
        ),
    ) {
      pickerContent()
    }
  } else {
    pickerContent()
  }
}
