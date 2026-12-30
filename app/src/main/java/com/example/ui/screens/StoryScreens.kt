package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.util.STORY_VIDEO_TRIM_MAX_MS
import com.example.util.STORY_VIDEO_TRIM_MIN_MS
import com.example.util.clampVideoTrimBounds
import com.example.util.formatVideoTrimTime
import com.example.util.getVideoDurationMs
import com.example.util.isVideoTrimmed
import com.example.util.trimStoryVideo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.TravelStory
import com.example.data.model.TravelerBadge
import com.example.data.model.parseStoryReactions
import com.example.data.model.parseStoryReplies
import com.example.ui.components.TravelerMiniProfileDialog
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.STORY_DURATION_PRESETS_MS
import com.example.ui.components.STORY_MAX_DURATION_MS
import com.example.ui.components.STORY_MUSIC_STYLE_HIDDEN
import com.example.ui.components.SpinningVinylDisc
import com.example.ui.components.StoryAudioLifecycleCoordinator
import com.example.ui.components.StoryMusicApi
import com.example.ui.components.sanitizeStoryMusicStyle
import com.example.ui.components.StoryMusicCatalog
import com.example.ui.components.StoryMusicClipSelector
import com.example.ui.components.StoryMusicPickerDialog
import com.example.ui.components.StoryMusicPlaybackEffect
import com.example.ui.components.StoryMentionCandidate
import com.example.ui.components.StoryMentionChipsRow
import com.example.ui.components.StoryMentionPickerPanel
import com.example.ui.components.StoryReshareActionButton
import com.example.ui.components.StoryResharedFromBadge
import com.example.ui.components.DraggableStoryLocationSticker
import com.example.ui.components.DraggableStoryTextSticker
import com.example.ui.components.InstagramColorFilterBar
import com.example.ui.components.InstagramTextComposerOverlay
import com.example.ui.components.InstagramTrashDropZone
import com.example.ui.components.StoryBakedLocationSticker
import com.example.ui.components.StoryColorFilter
import com.example.ui.components.StoryTextOverlay
import com.example.ui.components.STORY_CLIP_MIN_MS
import com.example.ui.components.clampInstagramMusicClipMs
import com.example.ui.components.clampStoryCanvasOffset
import com.example.ui.components.clampStoryDurationMs
import com.example.ui.components.clampStoryOverlayScale
import com.example.ui.components.clampStoryZoom
import com.example.ui.components.computeMaxClipStartMs
import com.example.ui.components.computeStoryFillScale
import com.example.ui.components.TraomAvatarBadge
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomEmptyState
import com.example.ui.components.TraomTextField
import com.example.ui.components.createTempStoryPhotoUri
import com.example.ui.components.createTempStoryVideoUri
import com.example.ui.components.decodeVideoBase64ToTempFile
import com.example.ui.components.decodeVideoChunksToTempFile
import com.example.ui.components.deleteTempCaptureUri
import com.example.ui.components.downloadRemoteVideoToTempFile
import com.example.ui.components.formatClipTimeMs
import com.example.ui.components.hasCustomStoryFraming
import com.example.ui.components.isHiddenStoryMusicStyle
import com.example.ui.components.isInStoryTrashZone
import com.example.ui.components.isVideoUri
import com.example.ui.components.prepareStoryVideo
import com.example.ui.components.rememberBase64ImageBitmap
import com.example.ui.components.rememberStoryBackdropColors
import com.example.ui.components.renderFramedStoryPhotoBase64
import com.example.ui.components.resolveAudioDurationMs
import com.example.ui.components.snapStoryRotationDeg
import com.example.ui.components.toggleHiddenStoryMusicStyle
import java.util.UUID
import com.example.ui.components.traomDialogModifier
import com.example.ui.components.uriToBase64
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.theme.TraomWarning
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val STORY_SLIDE_DURATION_MS = 15_000L

fun groupStoriesByAuthor(stories: List<TravelStory>): List<List<TravelStory>> {
  if (stories.isEmpty()) return emptyList()
  return stories
    .groupBy { it.authorId.ifBlank { it.authorName.ifBlank { it.id } } }
    .values
    .map { group -> group.sortedBy { it.createdAt?.toDate()?.time ?: 0L } }
}

fun shouldDisplayStoryCaption(caption: String, musicTitle: String): Boolean {
  val clean = caption.trim()
  if (clean.isEmpty()) return false
  if (clean.equals("Shared a story", ignoreCase = true)) return false
  if (clean.equals("Video story", ignoreCase = true)) return false
  val song = musicTitle.trim()
  if (song.isNotEmpty() && (clean.equals("♪ $song", ignoreCase = true) || clean.equals(song, ignoreCase = true))) {
    return false
  }
  return true
}

private val STORY_EMPTY_CANVAS_BRUSH =
  Brush.verticalGradient(
    colors = listOf(Color(0xFF141418), Color(0xFF0A0A0C), Color(0xFF060608))
  )

@Composable
fun AddStoryDialog(
  onDismiss: () -> Unit,
  onShareStory: (
    location: String,
    caption: String,
    moodTag: String,
    coverKey: String,
    photoBase64: String,
    musicTitle: String,
    musicArtist: String,
    mediaType: String,
    videoBase64: String,
    localVideoUri: String,
    musicUri: String,
    musicStyle: String,
    musicStartMs: Long,
    muteOriginalAudio: Boolean,
    musicLyricLine: String,
    musicClipDurationMs: Long,
    mentionedUserIds: List<String>,
    mentionedUserNames: List<String>,
  ) -> Unit,
  mentionableUsers: List<StoryMentionCandidate> = emptyList(),
  useDialogWindow: Boolean = true,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var inCanvasEditor by remember { mutableStateOf(false) }
  var showClipEditor by remember { mutableStateOf(false) }
  var showDurationCustomizer by remember { mutableStateOf(false) }
  var location by remember { mutableStateOf("") }
  var caption by remember { mutableStateOf("") }
  var moodTag by remember { mutableStateOf("") }
  var coverKey by remember { mutableStateOf("mountains") }
  var photoBase64 by remember { mutableStateOf("") }
  var mediaType by remember { mutableStateOf("photo") }
  var videoBase64 by remember { mutableStateOf("") }
  var localVideoUri by remember { mutableStateOf("") }
  var videoDurationMs by remember { mutableLongStateOf(0L) }
  var videoTrimStartMs by remember { mutableLongStateOf(0L) }
  var videoTrimEndMs by remember { mutableLongStateOf(0L) }
  var processingLabel by remember { mutableStateOf("Preparing story...") }
  var pendingPhotoCaptureUri by rememberSaveable { mutableStateOf<Uri?>(null) }
  var pendingVideoCaptureUri by rememberSaveable { mutableStateOf<Uri?>(null) }
  var photoScale by remember { mutableFloatStateOf(1f) }
  var photoOffsetX by remember { mutableFloatStateOf(0f) }
  var photoOffsetY by remember { mutableFloatStateOf(0f) }
  var photoRotationDeg by remember { mutableFloatStateOf(0f) }
  var activeColorFilter by remember { mutableStateOf(StoryColorFilter.NORMAL) }
  var textOverlays by remember { mutableStateOf<List<StoryTextOverlay>>(emptyList()) }
  var showTextComposer by remember { mutableStateOf(false) }
  var editingTextOverlayId by remember { mutableStateOf<String?>(null) }
  var locationStickerOffsetX by remember { mutableFloatStateOf(0f) }
  var locationStickerOffsetY by remember { mutableFloatStateOf(-110f) }
  var locationStickerScale by remember { mutableFloatStateOf(1f) }
  var locationStickerRotation by remember { mutableFloatStateOf(0f) }
  var musicStickerOffsetX by remember { mutableFloatStateOf(0f) }
  var musicStickerOffsetY by remember { mutableFloatStateOf(130f) }
  var musicStickerScale by remember { mutableFloatStateOf(1f) }
  var musicStickerRotation by remember { mutableFloatStateOf(0f) }
  var isDraggingAnySticker by remember { mutableStateOf(false) }
  var isHoveringTrashZone by remember { mutableStateOf(false) }
  var trashZoneHint by remember { mutableStateOf("Drag here to remove") }
  var editorCanvasSize by remember { mutableStateOf(IntSize.Zero) }
  var activeBottomPanel by remember { mutableStateOf<String?>(null) }
  var showMoreRailTools by remember { mutableStateOf(false) }
  var mentionedUsers by remember { mutableStateOf<List<StoryMentionCandidate>>(emptyList()) }

  var suggestedTrack by remember { mutableStateOf<com.example.ui.components.StoryMusicTrack?>(null) }
  var dismissedSuggestedAudio by remember { mutableStateOf(false) }
  var suggestedArtworkUrl by remember { mutableStateOf("") }
  LaunchedEffect(Unit) {
    StoryMusicApi.beginFreshStoryMusicSession()
    val liveFullTracks = StoryMusicApi.fetchTabSongs("For you", limit = 10)
    val firstSuggested = liveFullTracks.firstOrNull { it.previewUrl.startsWith("https://") }
    if (firstSuggested != null) {
      suggestedTrack = firstSuggested
      suggestedArtworkUrl = firstSuggested.artworkUrl
    }
  }
  // Start clean with NO auto-attached vinyl sticker blocking the photo (just like Instagram!)
  var musicTitle by remember { mutableStateOf("") }
  var musicArtist by remember { mutableStateOf("") }
  var musicUri by remember { mutableStateOf("") }
  var musicArtworkUrl by remember { mutableStateOf("") }
  var musicStyle by remember { mutableStateOf("vinyl") }
  var lastVisibleMusicStyle by remember { mutableStateOf("vinyl") }
  var musicStartMs by remember { mutableLongStateOf(0L) }
  var musicLyricLine by remember { mutableStateOf("") }
  var musicClipDurationMs by remember { mutableLongStateOf(STORY_SLIDE_DURATION_MS) }
  var activeTrackDurationMs by remember { mutableLongStateOf(180_000L) }
  var playableTrackDurationMs by remember { mutableLongStateOf(180_000L) }
  var muteOriginalAudio by remember { mutableStateOf(true) }
  var previewPlaying by remember { mutableStateOf(false) }
  var showMusicPicker by remember { mutableStateOf(false) }
  var cameraMessage by remember { mutableStateOf<String?>(null) }
  var isProcessingMedia by remember { mutableStateOf(false) }
  var pendingCameraMode by remember { mutableStateOf("photo") }

  // Resolve 100% original audio + artwork + full song duration & lyrics whenever music changes
  LaunchedEffect(musicTitle, musicArtist, musicUri) {
    if (musicUri.startsWith("content://")) {
      val dur = withContext(Dispatchers.IO) { resolveAudioDurationMs(context, Uri.parse(musicUri)) }
      activeTrackDurationMs = dur
      playableTrackDurationMs = dur.coerceAtLeast(30_000L)
      musicArtworkUrl = ""
    } else {
      val isKnownFull =
        StoryMusicApi.cachedIsFullAudioStream(musicTitle, musicArtist) ||
          musicUri.contains("archive.org", ignoreCase = true) ||
          musicUri.contains("audius", ignoreCase = true)
      val catalogDur = StoryMusicCatalog.findByTitle(musicTitle)?.durationMs ?: 0L
      if (musicUri.isBlank() && musicTitle.isNotBlank()) {
        val resolved = StoryMusicApi.resolvePreviewUrl(musicTitle, musicArtist)
        if (!resolved.isNullOrBlank() && resolved.length <= 400) {
          musicUri = resolved
        }
      }
      val cachedFull = StoryMusicApi.cachedFullDurationMs(musicTitle, musicArtist) ?: 0L
      playableTrackDurationMs =
        if (isKnownFull || StoryMusicApi.cachedIsFullAudioStream(musicTitle, musicArtist) || cachedFull > 35_000L) {
          maxOf(cachedFull, catalogDur, 180_000L)
        } else {
          maxOf(cachedFull, 180_000L)
        }
      activeTrackDurationMs = maxOf(cachedFull, catalogDur, 30_000L)
      val cachedArt = StoryMusicApi.cachedArtworkUrl(musicTitle, musicArtist)
      if (!cachedArt.isNullOrBlank()) {
        musicArtworkUrl = cachedArt
      }
    }
  }

  val addLifecycleOwner = LocalLifecycleOwner.current
  val isActivityForeground by StoryAudioLifecycleCoordinator.isAppForegroundFlow.collectAsStateWithLifecycle()
  var isAddStoryResumed by remember(addLifecycleOwner) {
    mutableStateOf(addLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
  }
  DisposableEffect(addLifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> isAddStoryResumed = true
        Lifecycle.Event.ON_PAUSE,
        Lifecycle.Event.ON_STOP,
        Lifecycle.Event.ON_DESTROY -> {
          isAddStoryResumed = false
          previewPlaying = false
          StoryAudioLifecycleCoordinator.pauseAll(context)
        }
        else -> Unit
      }
    }
    addLifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      addLifecycleOwner.lifecycle.removeObserver(observer)
      StoryAudioLifecycleCoordinator.pauseAll(context)
    }
  }

  if (!showMusicPicker && inCanvasEditor && (musicTitle.isNotBlank() || musicUri.isNotBlank())) {
    StoryMusicPlaybackEffect(
      musicTitle = musicTitle,
      musicArtist = musicArtist,
      isPaused = !previewPlaying || !isAddStoryResumed || !isActivityForeground,
      isMuted = !previewPlaying || !isAddStoryResumed || !isActivityForeground,
      musicUri = musicUri,
      clipStartMs = musicStartMs,
      clipDurationMs = musicClipDurationMs.coerceIn(STORY_CLIP_MIN_MS, STORY_MAX_DURATION_MS),
      timelineTotalMs = 0L,
      onDurationKnown = { detected ->
        if (detected > 3_000L) {
          playableTrackDurationMs = detected
        }
        if (detected > activeTrackDurationMs) {
          activeTrackDurationMs = detected
        }
      },
    )
  }

  val photoCaptureLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
      val captured = pendingPhotoCaptureUri
      pendingPhotoCaptureUri = null
      if (success && captured != null) {
        processingLabel = "Preparing story..."
        isProcessingMedia = true
        mediaType = "photo"
        videoBase64 = ""
        localVideoUri = ""
        videoDurationMs = 0L
        videoTrimStartMs = 0L
        videoTrimEndMs = 0L
        cameraMessage = null
        inCanvasEditor = true
        scope.launch {
          val encoded =
            withContext(Dispatchers.IO) {
              try {
                uriToBase64(
                  context = context,
                  uri = captured,
                  maxDimension = 1920,
                  quality = 94,
                  maxBase64Chars = 680_000,
                )
              } finally {
                deleteTempCaptureUri(context, captured)
              }
            }
          isProcessingMedia = false
          if (encoded != null) {
            photoBase64 = encoded
            photoScale = 1f
            photoOffsetX = 0f
            photoOffsetY = 0f
            activeBottomPanel = null
          } else {
            cameraMessage = "Could not load captured photo. Please try again."
          }
        }
      } else {
        deleteTempCaptureUri(context, captured)
      }
    }

  val videoCaptureLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { success ->
      val captured = pendingVideoCaptureUri
      pendingVideoCaptureUri = null
      if (success && captured != null) {
        processingLabel = "Preparing video..."
        isProcessingMedia = true
        cameraMessage = null
        inCanvasEditor = true
        scope.launch {
          val prepared = withContext(Dispatchers.IO) { prepareStoryVideo(context, captured) }
          val detectedDur =
            if (prepared != null && prepared.localVideoUri.isNotBlank()) {
              withContext(Dispatchers.IO) { getVideoDurationMs(context, Uri.parse(prepared.localVideoUri)) }
            } else {
              0L
            }
          isProcessingMedia = false
          if (prepared != null) {
            mediaType = "video"
            photoBase64 = prepared.thumbnailBase64
            videoBase64 = prepared.videoBase64
            localVideoUri = prepared.localVideoUri
            videoDurationMs = detectedDur
            val initialBounds = clampVideoTrimBounds(0L, detectedDur.coerceAtMost(STORY_VIDEO_TRIM_MAX_MS), detectedDur)
            videoTrimStartMs = initialBounds.startMs
            videoTrimEndMs = initialBounds.endMs
            if (initialBounds.durationMs > 0L) {
              musicClipDurationMs = initialBounds.durationMs.coerceIn(STORY_CLIP_MIN_MS, STORY_VIDEO_TRIM_MAX_MS)
            }
            activeBottomPanel = if (detectedDur > STORY_VIDEO_TRIM_MIN_MS) "trim" else null
          } else {
            cameraMessage = "Could not process recorded video clip."
          }
        }
      }
    }

  val cameraPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        if (pendingCameraMode == "video") {
          val outUri = createTempStoryVideoUri(context)
          pendingVideoCaptureUri = outUri
          videoCaptureLauncher.launch(outUri)
        } else {
          val outUri = createTempStoryPhotoUri(context)
          pendingPhotoCaptureUri = outUri
          photoCaptureLauncher.launch(outUri)
        }
      } else {
        cameraMessage = "Camera permission denied. Select a photo or video using Gallery below."
      }
    }

  val galleryPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        processingLabel = "Preparing story..."
        isProcessingMedia = true
        cameraMessage = null
        inCanvasEditor = true
        scope.launch {
          val isVid = withContext(Dispatchers.IO) { isVideoUri(context, uri) }
          if (isVid) {
            processingLabel = "Preparing video..."
            val prepared = withContext(Dispatchers.IO) { prepareStoryVideo(context, uri) }
            val detectedDur =
              if (prepared != null && prepared.localVideoUri.isNotBlank()) {
                withContext(Dispatchers.IO) { getVideoDurationMs(context, Uri.parse(prepared.localVideoUri)) }
              } else {
                0L
              }
            isProcessingMedia = false
            if (prepared != null) {
              mediaType = "video"
              photoBase64 = prepared.thumbnailBase64
              videoBase64 = prepared.videoBase64
              localVideoUri = prepared.localVideoUri
              videoDurationMs = detectedDur
              val initialBounds = clampVideoTrimBounds(0L, detectedDur.coerceAtMost(STORY_VIDEO_TRIM_MAX_MS), detectedDur)
              videoTrimStartMs = initialBounds.startMs
              videoTrimEndMs = initialBounds.endMs
              if (initialBounds.durationMs > 0L) {
                musicClipDurationMs = initialBounds.durationMs.coerceIn(STORY_CLIP_MIN_MS, STORY_VIDEO_TRIM_MAX_MS)
              }
              activeBottomPanel = if (detectedDur > STORY_VIDEO_TRIM_MIN_MS) "trim" else null
            } else {
              cameraMessage = "Unable to load selected video."
            }
          } else {
            val encoded =
              withContext(Dispatchers.IO) {
                uriToBase64(
                  context = context,
                  uri = uri,
                  maxDimension = 1920,
                  quality = 94,
                  maxBase64Chars = 680_000,
                )
              }
            isProcessingMedia = false
            if (encoded != null) {
              mediaType = "photo"
              videoBase64 = ""
              localVideoUri = ""
              videoDurationMs = 0L
              videoTrimStartMs = 0L
              videoTrimEndMs = 0L
              photoBase64 = encoded
              photoScale = 1f
              photoOffsetX = 0f
              photoOffsetY = 0f
              photoRotationDeg = 0f
              activeColorFilter = StoryColorFilter.NORMAL
              activeBottomPanel = null
            } else {
              cameraMessage = "Unable to read selected image."
            }
          }
        }
      }
    }

  fun launchCamera(mode: String) {
    cameraMessage = null
    pendingCameraMode = mode
    val granted =
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    if (granted) {
      if (mode == "video") {
        val outUri = createTempStoryVideoUri(context)
        pendingVideoCaptureUri = outUri
        videoCaptureLauncher.launch(outUri)
      } else {
        val outUri = createTempStoryPhotoUri(context)
        pendingPhotoCaptureUri = outUri
        photoCaptureLauncher.launch(outUri)
      }
    } else {
      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  val capturedBitmap = rememberBase64ImageBitmap(photoBase64, targetMaxDimPx = 1920)
  val hasVideo = mediaType == "video" && (localVideoUri.isNotBlank() || videoBase64.isNotBlank())
  val hasMedia = capturedBitmap != null || hasVideo

  fun updateStoryDurationMs(nextMs: Long) {
    val clamped = clampInstagramMusicClipMs(nextMs)
    musicClipDurationMs = clamped
    val maxStart = computeMaxClipStartMs(playableTrackDurationMs, clamped, false)
    if (musicStartMs > maxStart) {
      musicStartMs = maxStart
    }
  }

  val dialogContent: @Composable () -> Unit = {
    val blockInteractionSource = remember { MutableInteractionSource() }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color(0xFF000000))
          .clickable(interactionSource = blockInteractionSource, indication = null) {},
    ) {
      BackHandler(enabled = showTextComposer) {
        showTextComposer = false
        editingTextOverlayId = null
      }
      BackHandler(enabled = inCanvasEditor && !showMusicPicker && !showTextComposer) {
        previewPlaying = false
        inCanvasEditor = false
      }
      BackHandler(enabled = !useDialogWindow && !inCanvasEditor && !showMusicPicker && !showTextComposer) {
        previewPlaying = false
        StoryAudioLifecycleCoordinator.pauseAll(context)
        onDismiss()
      }

      if (!inCanvasEditor) {
      // STEP 1: Instagram "Add to story" Screen (Top tiles + Recents/Select + 3-column grid)
      Column(
        modifier =
          Modifier.fillMaxSize()
            .background(Color(0xFF000000))
            .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        // Top Header: X | Add to story
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              previewPlaying = false
              onDismiss()
            },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close",
              tint = Color.White,
              modifier = Modifier.size(26.dp),
            )
          }
          Text(
            text = "Add to story",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Spacer(modifier = Modifier.size(48.dp))
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 3 Top Instagram Dark Rounded Action Tiles: Gallery | Music | Video (no Templates)
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Tile 1: Gallery (Phone Photos & Videos)
          Surface(
            onClick = {
              galleryPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
              )
            },
            color = Color(0xFF1C1C1E),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).heightIn(min = 84.dp).testTag("story_gallery_button"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(8.dp),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Box(
                modifier =
                  Modifier.size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF2B2B32)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.PhotoLibrary,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Gallery",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
              )
            }
          }

          // Tile 2: Music (Vinyl Icon -> Opens Instagram Music Sheet)
          Surface(
            onClick = {
              previewPlaying = false
              showMusicPicker = true
            },
            color = Color(0xFF1C1C1E),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).heightIn(min = 84.dp).testTag("story_open_music_picker"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(8.dp),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Box(
                modifier =
                  Modifier.size(34.dp)
                    .clip(CircleShape)
                    .background(
                      Brush.sweepGradient(
                        listOf(Color(0xFF2B2B30), Color(0xFF48484F), Color(0xFF2B2B30))
                      )
                    )
                    .border(1.5.dp, Color(0xFF56565E), CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.Album,
                  contentDescription = null,
                  tint = TraomGold,
                  modifier = Modifier.size(22.dp),
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Music",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
              )
            }
          }

          // Tile 3: Video Story
          Surface(
            onClick = { launchCamera("video") },
            color = Color(0xFF1C1C1E),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).heightIn(min = 84.dp).testTag("story_video_camera_button"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(8.dp),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Box(
                modifier =
                  Modifier.size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      Brush.linearGradient(listOf(Color(0xFFF58529), Color(0xFFDD2A7B)))
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.Videocam,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Video",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
              )
            }
          }
        }

        // Recents ▾ & Select Pill Row
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier =
              Modifier.clip(RoundedCornerShape(8.dp))
                .clickable {
                  galleryPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                  )
                }
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Recents",
              fontSize = 17.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              imageVector = Icons.Filled.KeyboardArrowDown,
              contentDescription = "Choose media",
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }

          Surface(
            onClick = {
              galleryPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
              )
            },
            color = Color(0xFF1C1C1E),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF333338)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.PhotoLibrary,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Select",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
              )
            }
          }
        }

        if (cameraMessage != null) {
          Text(
            text = cameraMessage ?: "",
            style = MaterialTheme.typography.bodySmall,
            color = TraomWarning,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
          )
        }

        // 3-Column Instagram Media Area: Camera tile in slot 0, blank black space when phone has no photos
        Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Box(
              modifier =
                Modifier.weight(1f)
                  .aspectRatio(0.62f)
                  .background(Color(0xFF262629))
                  .clickable { launchCamera("photo") }
                  .testTag("story_camera_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = "Take Photo",
                tint = Color.White,
                modifier = Modifier.size(30.dp),
              )
            }
            Spacer(modifier = Modifier.weight(1f).aspectRatio(0.62f))
            Spacer(modifier = Modifier.weight(1f).aspectRatio(0.62f))
          }

          Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = "Tap Camera, Gallery, Video, or Music above",
                fontSize = 13.sp,
                color = Color(0xFF8A8A94),
              )
              Surface(
                onClick = {
                  activeBottomPanel = "details"
                  inCanvasEditor = true
                },
                color = Color(0xFF1C1C22),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("story_open_canvas_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "Create Text / Music Story",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TraomGold,
                  )
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }
      }
    } else {
      // STEP 2: Full-Screen Instagram Story Canvas Editor (Fit-by-default + Pinch Zoom In/Out & Pan)
      val hasMusic = musicTitle.isNotBlank() || musicUri.isNotBlank()
      val canShareStory =
        (hasMedia ||
          caption.trim().isNotEmpty() ||
          textOverlays.isNotEmpty() ||
          musicTitle.isNotBlank() ||
          musicUri.isNotBlank()) && !isProcessingMedia
      val isPhotoFramable = capturedBitmap != null && !hasVideo
      val (editorBgTop, editorBgBottom) = rememberStoryBackdropColors(capturedBitmap)
      val latestPhotoScale by rememberUpdatedState(photoScale)
      val latestPhotoOffsetX by rememberUpdatedState(photoOffsetX)
      val latestPhotoOffsetY by rememberUpdatedState(photoOffsetY)
      val latestPhotoRotation by rememberUpdatedState(photoRotationDeg)
      val latestMusicOffsetX by rememberUpdatedState(musicStickerOffsetX)
      val latestMusicOffsetY by rememberUpdatedState(musicStickerOffsetY)
      val latestMusicScale by rememberUpdatedState(musicStickerScale)
      val latestMusicRot by rememberUpdatedState(musicStickerRotation)

      fun applyCanvasTransform(
        nextScale: Float,
        nextOffsetX: Float,
        nextOffsetY: Float,
        nextRotationDeg: Float = photoRotationDeg,
      ) {
        val clampedScale = clampStoryZoom(nextScale)
        val imgW = capturedBitmap?.width?.toFloat() ?: editorCanvasSize.width.toFloat()
        val imgH = capturedBitmap?.height?.toFloat() ?: editorCanvasSize.height.toFloat()
        val clampedOffset =
          clampStoryCanvasOffset(
            offsetX = nextOffsetX,
            offsetY = nextOffsetY,
            scale = clampedScale,
            imageWidth = imgW,
            imageHeight = imgH,
            canvasWidth = editorCanvasSize.width.toFloat(),
            canvasHeight = editorCanvasSize.height.toFloat(),
          )
        photoScale = clampedScale
        photoOffsetX = clampedOffset.x
        photoOffsetY = clampedOffset.y
        photoRotationDeg = snapStoryRotationDeg(nextRotationDeg)
      }

      fun resetCanvasToFit() {
        photoScale = 1f
        photoOffsetX = 0f
        photoOffsetY = 0f
        photoRotationDeg = 0f
      }

      fun toggleFitOrFill() {
        if (hasCustomStoryFraming(photoScale, photoOffsetX, photoOffsetY, photoRotationDeg)) {
          resetCanvasToFit()
        } else {
          val imgW = capturedBitmap?.width?.toFloat() ?: 0f
          val imgH = capturedBitmap?.height?.toFloat() ?: 0f
          val fillScale =
            computeStoryFillScale(
              imageWidth = imgW,
              imageHeight = imgH,
              canvasWidth = editorCanvasSize.width.toFloat(),
              canvasHeight = editorCanvasSize.height.toFloat(),
            )
          applyCanvasTransform(fillScale, 0f, 0f, 0f)
        }
      }

      val submitStory: () -> Unit = {
        previewPlaying = false
        StoryAudioLifecycleCoordinator.pauseAll(context)
        val finalLocation = location.trim().ifBlank { "Story" }
        val finalCaption =
          caption.trim().ifBlank {
            when {
              textOverlays.isNotEmpty() -> textOverlays.first().text.trim().take(80)
              musicTitle.isNotBlank() -> "♪ $musicTitle"
              hasVideo -> "Video story"
              else -> "Shared a story"
            }
          }
        val effectiveClipDurationMs =
          musicClipDurationMs.coerceIn(STORY_CLIP_MIN_MS, STORY_MAX_DURATION_MS)
        val snapshotMentionIds = mentionedUsers.map { it.uid }
        val snapshotMentionNames = mentionedUsers.map { it.name }
        val hasLocationStickerOnPhoto = isPhotoFramable && location.trim().isNotBlank()
        val shouldBakeCanvas =
          isPhotoFramable &&
            hasCustomStoryFraming(
              scale = photoScale,
              offsetX = photoOffsetX,
              offsetY = photoOffsetY,
              rotationDeg = photoRotationDeg,
              colorFilter = activeColorFilter,
              hasTextOverlays = textOverlays.isNotEmpty(),
              hasLocationSticker = hasLocationStickerOnPhoto,
            )
        val shouldTrimVideo =
          hasVideo &&
            localVideoUri.isNotBlank() &&
            videoDurationMs > 0L &&
            isVideoTrimmed(videoTrimStartMs, videoTrimEndMs, videoDurationMs)
        if (shouldTrimVideo) {
          processingLabel = "Trimming video..."
          isProcessingMedia = true
          val snapshotVideoUri = localVideoUri
          val snapshotStart = videoTrimStartMs
          val snapshotEnd = videoTrimEndMs
          val trimmedDurationMs =
            (snapshotEnd - snapshotStart).coerceIn(STORY_CLIP_MIN_MS, STORY_MAX_DURATION_MS)
          scope.launch {
            val trimmed =
              withContext(Dispatchers.IO) {
                trimStoryVideo(
                  context = context,
                  sourceUri = Uri.parse(snapshotVideoUri),
                  startMs = snapshotStart,
                  endMs = snapshotEnd,
                )
              }
            isProcessingMedia = false
            onShareStory(
              finalLocation,
              finalCaption,
              moodTag,
              coverKey,
              trimmed?.thumbnailBase64?.ifBlank { photoBase64 } ?: photoBase64,
              musicTitle,
              musicArtist,
              mediaType,
              trimmed?.videoBase64 ?: videoBase64,
              trimmed?.localVideoUri ?: localVideoUri,
              musicUri,
              musicStyle,
              musicStartMs,
              muteOriginalAudio,
              musicLyricLine,
              trimmedDurationMs,
              snapshotMentionIds,
              snapshotMentionNames,
            )
          }
        } else if (shouldBakeCanvas) {
          processingLabel = "Preparing story..."
          isProcessingMedia = true
          val snapshotBase64 = photoBase64
          val snapshotScale = photoScale
          val snapshotOffsetX = photoOffsetX
          val snapshotOffsetY = photoOffsetY
          val snapshotRot = photoRotationDeg
          val snapshotFilter = activeColorFilter
          val snapshotTextOverlays = textOverlays.toList()
          val snapshotLocSticker =
            if (hasLocationStickerOnPhoto) {
              StoryBakedLocationSticker(
                text = location.trim(),
                offsetX = locationStickerOffsetX,
                offsetY = locationStickerOffsetY,
                scale = locationStickerScale,
                rotationDeg = locationStickerRotation,
              )
            } else {
              null
            }
          val snapshotW = editorCanvasSize.width.toFloat()
          val snapshotH = editorCanvasSize.height.toFloat()
          scope.launch {
            val framedBase64 =
              withContext(Dispatchers.IO) {
                renderFramedStoryPhotoBase64(
                  sourceBase64 = snapshotBase64,
                  scale = snapshotScale,
                  offsetX = snapshotOffsetX,
                  offsetY = snapshotOffsetY,
                  canvasWidthPx = snapshotW,
                  canvasHeightPx = snapshotH,
                  rotationDeg = snapshotRot,
                  colorFilter = snapshotFilter,
                  textOverlays = snapshotTextOverlays,
                  bakedLocationSticker = snapshotLocSticker,
                )
              } ?: snapshotBase64
            isProcessingMedia = false
            onShareStory(
              finalLocation,
              finalCaption,
              moodTag,
              coverKey,
              framedBase64,
              musicTitle,
              musicArtist,
              mediaType,
              videoBase64,
              localVideoUri,
              musicUri,
              musicStyle,
              musicStartMs,
              muteOriginalAudio,
              musicLyricLine,
              effectiveClipDurationMs,
              snapshotMentionIds,
              snapshotMentionNames,
            )
          }
        } else {
          val finalClipDuration =
            if (hasVideo && videoTrimEndMs > videoTrimStartMs) {
              (videoTrimEndMs - videoTrimStartMs).coerceIn(STORY_CLIP_MIN_MS, STORY_MAX_DURATION_MS)
            } else {
              effectiveClipDurationMs
            }
          onShareStory(
            finalLocation,
            finalCaption,
            moodTag,
            coverKey,
            photoBase64,
            musicTitle,
            musicArtist,
            mediaType,
            videoBase64,
            localVideoUri,
            musicUri,
            musicStyle,
            musicStartMs,
            muteOriginalAudio,
            musicLyricLine,
            finalClipDuration,
            snapshotMentionIds,
            snapshotMentionNames,
          )
        }
      }

      val isFullMusicSelected = false
      val activeDurationSeconds = (musicClipDurationMs / 1000L).toInt().coerceIn(5, 60)
      val hasTextDetails = location.isNotBlank() || caption.isNotBlank()
      val isCanvasMusicHidden = isHiddenStoryMusicStyle(musicStyle)

      Column(
        modifier =
          Modifier.fillMaxSize()
            .background(Color(0xFF000000))
            .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        // 1) FLUSH ROUNDED FULL-CANVAS INSTAGRAM STORY CARD
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .clip(RoundedCornerShape(22.dp))
              .background(
                if (capturedBitmap != null) {
                  Brush.verticalGradient(listOf(editorBgTop, editorBgBottom))
                } else {
                  STORY_EMPTY_CANVAS_BRUSH
                }
              )
              .onSizeChanged { editorCanvasSize = it },
        ) {
          // Interactive Story Canvas (Fit by default — zero auto-zoom; invisible pinch zoom 50%..400%, drag & double-tap)
          if (hasVideo && localVideoUri.isNotBlank()) {
            val parsedVideoUri = remember(localVideoUri) { Uri.parse(localVideoUri) }
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .testTag("story_editor_video_canvas")
                  .pointerInput(localVideoUri) {
                    detectTapGestures(
                      onTap = {
                        if (activeBottomPanel != null) {
                          activeBottomPanel = null
                        }
                      },
                    )
                  },
              contentAlignment = Alignment.Center,
            ) {
              if (capturedBitmap != null) {
                Image(
                  bitmap = capturedBitmap,
                  contentDescription = "Story video poster",
                  contentScale = ContentScale.Fit,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              StoryTextureVideoPlayer(
                storyId = "editor_preview_$localVideoUri",
                videoUri = parsedVideoUri,
                isPaused = !isAddStoryResumed || !isActivityForeground || showMusicPicker || showTextComposer,
                isMuted = muteOriginalAudio || (musicTitle.isNotBlank() && previewPlaying),
                trimStartMs = videoTrimStartMs,
                trimEndMs = if (videoTrimEndMs > videoTrimStartMs) videoTrimEndMs else 0L,
                modifier = Modifier.fillMaxSize(),
              )
            }
          } else if (capturedBitmap != null) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .testTag("story_editor_canvas")
                  .pointerInput(photoBase64, isPhotoFramable, editorCanvasSize) {
                    if (isPhotoFramable) {
                      detectTransformGestures { _, pan, zoom, rotation ->
                        val nextScale = clampStoryZoom(latestPhotoScale * zoom)
                        applyCanvasTransform(
                          nextScale = nextScale,
                          nextOffsetX = latestPhotoOffsetX + pan.x,
                          nextOffsetY = latestPhotoOffsetY + pan.y,
                          nextRotationDeg = latestPhotoRotation + rotation,
                        )
                      }
                    }
                  }
                  .pointerInput(photoBase64, isPhotoFramable, editorCanvasSize) {
                    detectTapGestures(
                      onTap = {
                        if (activeBottomPanel != null) {
                          activeBottomPanel = null
                        }
                      },
                      onDoubleTap = {
                        if (isPhotoFramable) {
                          toggleFitOrFill()
                        }
                      },
                    )
                  },
              contentAlignment = Alignment.Center,
            ) {
              Image(
                bitmap = capturedBitmap,
                contentDescription = "Story background preview",
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                colorFilter = activeColorFilter.toComposeColorFilter(),
                modifier =
                  Modifier.fillMaxSize()
                    .graphicsLayer {
                      scaleX = photoScale
                      scaleY = photoScale
                      translationX = photoOffsetX
                      translationY = photoOffsetY
                      rotationZ = photoRotationDeg
                    },
              )
            }
          }

          // Ultra-subtle top & bottom vignette so controls remain readable without dulling the photo
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    0.0f to Color(0x52000000),
                    0.15f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1.0f to Color(0x88000000),
                  )
                )
          )

          if (isProcessingMedia) {
            Surface(
              color = Color(0xD8141418),
              shape = RoundedCornerShape(18.dp),
              border = BorderStroke(1.dp, Color(0x28FFFFFF)),
              modifier = Modifier.align(Alignment.Center),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                CircularProgressIndicator(color = TraomGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                Text(processingLabel, color = Color.White, fontWeight = FontWeight.Medium)
              }
            }
          }

          // TOP-LEFT: Clean circular Back button
          Box(
            modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 12.dp),
          ) {
            InstagramEditorRailButton(
              onClick = {
                previewPlaying = false
                activeBottomPanel = null
                showMoreRailTools = false
                inCanvasEditor = false
              },
              contentDescription = "Back to story gallery",
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          // TOP-CENTER: Exact Instagram Audio Pill ([Cover] Song Title [X] + "Suggested audio" / "Tap to preview")
          Column(
            modifier =
              Modifier.align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 64.dp, end = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            val activeSuggested = suggestedTrack
            if (hasMusic) {
              Surface(
                onClick = {
                  previewPlaying = false
                  showMusicPicker = true
                },
                color = Color(0x9E141418),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("story_top_audio_pill"),
              ) {
                Row(
                  modifier = Modifier.padding(start = 6.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF282830)),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (musicArtworkUrl.isNotBlank()) {
                      AsyncImage(
                        model = musicArtworkUrl,
                        contentDescription = musicTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    } else {
                      Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                  Text(
                    text = musicTitle.ifBlank { "Story Song" },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  Box(
                    modifier =
                      Modifier.size(20.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                          musicTitle = ""
                          musicArtist = ""
                          musicUri = ""
                          musicArtworkUrl = ""
                          musicStartMs = 0L
                          musicLyricLine = ""
                          previewPlaying = false
                          dismissedSuggestedAudio = true
                        }
                        .testTag("story_clear_audio_pill"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Remove audio",
                      tint = Color(0xFF141418),
                      modifier = Modifier.size(12.dp),
                    )
                  }
                }
              }
              Text(
                text =
                  when {
                    isCanvasMusicHidden && previewPlaying -> "Audio only • Playing"
                    isCanvasMusicHidden -> "Audio only"
                    previewPlaying -> "Playing • Tap to pause"
                    else -> "Tap to preview"
                  },
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xD9FFFFFF),
                modifier =
                  Modifier.clip(RoundedCornerShape(10.dp))
                    .clickable { previewPlaying = !previewPlaying }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .testTag("story_music_preview_button"),
              )
            } else if (!dismissedSuggestedAudio && activeSuggested != null) {
              Surface(
                onClick = {
                  musicTitle = activeSuggested.title
                  musicArtist = activeSuggested.artist
                  musicArtworkUrl = suggestedArtworkUrl
                  musicUri =
                    activeSuggested.previewUrl.ifBlank {
                      StoryMusicApi.cachedPreviewUrl(activeSuggested.title, activeSuggested.artist).orEmpty()
                    }
                  if (activeSuggested.durationMs > 30_000L) {
                    activeTrackDurationMs = activeSuggested.durationMs
                    playableTrackDurationMs = activeSuggested.durationMs
                  }
                  musicStyle = "vinyl"
                  previewPlaying = false
                  showMusicPicker = true
                },
                color = Color(0x9E141418),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("story_add_audio_pill"),
              ) {
                Row(
                  modifier = Modifier.padding(start = 6.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF282830)),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (suggestedArtworkUrl.isNotBlank()) {
                      AsyncImage(
                        model = suggestedArtworkUrl,
                        contentDescription = activeSuggested.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    } else {
                      Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                  Text(
                    text = activeSuggested.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  Box(
                    modifier =
                      Modifier.size(20.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { dismissedSuggestedAudio = true }
                        .testTag("story_dismiss_suggested_audio"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Dismiss suggested audio",
                      tint = Color(0xFF141418),
                      modifier = Modifier.size(12.dp),
                    )
                  }
                }
              }
              Text(
                text = "Suggested audio",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xCCFFFFFF),
              )
            }
          }

          // TOP-RIGHT VERTICAL INSTAGRAM TOOL RAIL (Exact 5 clean uniform white frosted circles + chevron)
          Column(
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 12.dp, top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            // 1. Aa (Instagram Draggable Text Sticker Composer)
            InstagramEditorRailButton(
              onClick = {
                activeBottomPanel = null
                editingTextOverlayId = null
                showTextComposer = true
              },
              contentDescription = "Add styled text sticker",
              highlighted = false,
              testTag = "story_add_text_overlay_button",
            ) {
              Text(
                text = "Aa",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
              )
            }

            // 2. Location Sticker & Caption
            InstagramEditorRailButton(
              onClick = { activeBottomPanel = if (activeBottomPanel == "details") null else "details" },
              contentDescription = "Add location sticker and caption",
              highlighted = activeBottomPanel == "details",
              testTag = "story_toggle_details_panel",
            ) {
              Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = if (activeBottomPanel == "details") Color(0xFF121216) else Color.White,
                modifier = Modifier.size(21.dp),
              )
            }

            // 3. Music Picker
            InstagramEditorRailButton(
              onClick = {
                previewPlaying = false
                showMusicPicker = true
              },
              contentDescription = "Choose Music",
              highlighted = false,
              testTag = "story_open_music_picker",
            ) {
              Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(21.dp),
              )
            }

            // 4. @Mention Followers/Following (Instagram-style mention + reshare)
            InstagramEditorRailButton(
              onClick = { activeBottomPanel = if (activeBottomPanel == "mentions") null else "mentions" },
              contentDescription = "Mention followers in your story",
              highlighted = activeBottomPanel == "mentions" || mentionedUsers.isNotEmpty(),
              testTag = "story_toggle_mentions_panel",
            ) {
              if (mentionedUsers.isNotEmpty()) {
                Text(
                  text = "@${mentionedUsers.size}",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF121216),
                  maxLines = 1,
                  softWrap = false,
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.AlternateEmail,
                  contentDescription = null,
                  tint = if (activeBottomPanel == "mentions") Color(0xFF121216) else Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
            }

            // 5. Video Trim (for videos) OR Photo Filters (for photos)
            if (hasVideo && videoDurationMs > 0L) {
              InstagramEditorRailButton(
                onClick = { activeBottomPanel = if (activeBottomPanel == "trim") null else "trim" },
                contentDescription = "Trim video clip",
                highlighted = activeBottomPanel == "trim" || isVideoTrimmed(videoTrimStartMs, videoTrimEndMs, videoDurationMs),
                testTag = "story_toggle_video_trim_panel",
              ) {
                Icon(
                  imageVector = Icons.Filled.ContentCut,
                  contentDescription = null,
                  tint =
                    if (activeBottomPanel == "trim" || isVideoTrimmed(videoTrimStartMs, videoTrimEndMs, videoDurationMs)) {
                      Color(0xFF121216)
                    } else {
                      Color.White
                    },
                  modifier = Modifier.size(20.dp),
                )
              }
            } else if (isPhotoFramable) {
              InstagramEditorRailButton(
                onClick = { activeBottomPanel = if (activeBottomPanel == "filters") null else "filters" },
                contentDescription = "Photo filters",
                highlighted = activeBottomPanel == "filters",
                testTag = "story_toggle_filters_panel",
              ) {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  tint = if (activeBottomPanel == "filters") Color(0xFF121216) else Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
            }

            // 6. Story Time & Trim (5s–60s max)
            InstagramEditorRailButton(
              onClick = { activeBottomPanel = if (activeBottomPanel == "time") null else "time" },
              contentDescription = "Adjust story duration and audio trim",
              highlighted = activeBottomPanel == "time",
              testTag = "story_toggle_time_panel",
            ) {
              Text(
                text = "${activeDurationSeconds}s",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (activeBottomPanel == "time") Color(0xFF121216) else Color.White,
                maxLines = 1,
                softWrap = false,
              )
            }

            // Expandable Extra Tools (Hide/Show Music Sticker, Gallery, Camera, Video Sound)
            AnimatedVisibility(
              visible = showMoreRailTools,
              enter = fadeIn() + slideInVertically { -it / 3 },
              exit = fadeOut() + slideOutVertically { -it / 3 },
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (hasMusic) {
                  InstagramEditorRailButton(
                    onClick = {
                      if (!isCanvasMusicHidden) {
                        lastVisibleMusicStyle = musicStyle
                      }
                      musicStyle = toggleHiddenStoryMusicStyle(musicStyle, lastVisibleMusicStyle)
                    },
                    contentDescription = if (isCanvasMusicHidden) "Show music sticker" else "Hide music sticker",
                    highlighted = isCanvasMusicHidden,
                    testTag = "story_toggle_music_visibility",
                  ) {
                    Icon(
                      imageVector = if (isCanvasMusicHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                      contentDescription = null,
                      tint = if (isCanvasMusicHidden) Color(0xFF121216) else Color.White,
                      modifier = Modifier.size(19.dp),
                    )
                  }
                }

                InstagramEditorRailButton(
                  onClick = {
                    galleryPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                  },
                  contentDescription = "Change photo or video from gallery",
                ) {
                  Icon(
                    imageVector = Icons.Filled.PhotoLibrary,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                  )
                }

                InstagramEditorRailButton(
                  onClick = { launchCamera("photo") },
                  contentDescription = "Take new photo",
                ) {
                  Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                  )
                }

                if (hasVideo) {
                  InstagramEditorRailButton(
                    onClick = { muteOriginalAudio = !muteOriginalAudio },
                    contentDescription = "Toggle original video sound",
                    highlighted = muteOriginalAudio,
                  ) {
                    Icon(
                      imageVector =
                        if (muteOriginalAudio) Icons.AutoMirrored.Filled.VolumeOff
                        else Icons.AutoMirrored.Filled.VolumeUp,
                      contentDescription = null,
                      tint = if (muteOriginalAudio) Color(0xFF121216) else Color.White,
                      modifier = Modifier.size(19.dp),
                    )
                  }
                }
              }
            }

            // Compact Chevron Toggle Pill (matching Instagram's subtle downward arrow at bottom of rail)
            Surface(
              onClick = { showMoreRailTools = !showMoreRailTools },
              color = Color(0x7818181E),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.width(40.dp).height(26.dp).testTag("story_rail_more_toggle"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector =
                    if (showMoreRailTools) Icons.Filled.KeyboardArrowUp
                    else Icons.Filled.KeyboardArrowDown,
                  contentDescription = if (showMoreRailTools) "Hide extra tools" else "Show more tools",
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }

          // Camera status banner (only if an error occurs)
          if (cameraMessage != null) {
            Surface(
              color = Color(0xD8221912),
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.align(Alignment.TopCenter)
                  .padding(top = 74.dp, start = 68.dp, end = 68.dp),
            ) {
              Text(
                text = cameraMessage ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = TraomWarning,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }

          // DRAGGABLE Aa TEXT STICKERS (Drag, Pinch-Resize, 2-Finger Rotate, Tap to Edit, Drag to Trash to Delete)
          textOverlays.forEach { textItem ->
            DraggableStoryTextSticker(
              overlay = textItem,
              canvasHeightPx = editorCanvasSize.height.toFloat(),
              onTransformChange = { updated ->
                textOverlays = textOverlays.map { if (it.id == updated.id) updated else it }
              },
              onDragStateChange = { dragging, overTrash ->
                isDraggingAnySticker = dragging
                isHoveringTrashZone = overTrash
                if (dragging) trashZoneHint = "Drag here to delete text"
              },
              onDelete = {
                textOverlays = textOverlays.filterNot { it.id == textItem.id }
              },
              onTapToEdit = {
                editingTextOverlayId = textItem.id
                showTextComposer = true
              },
              modifier = Modifier.align(Alignment.Center),
            )
          }

          // DRAGGABLE LOCATION STICKER (when user sets a location)
          if (location.trim().isNotBlank() && activeBottomPanel == null) {
            DraggableStoryLocationSticker(
              location = location,
              offsetX = locationStickerOffsetX,
              offsetY = locationStickerOffsetY,
              scale = locationStickerScale,
              rotationDeg = locationStickerRotation,
              canvasHeightPx = editorCanvasSize.height.toFloat(),
              onTransformChange = { x, y, s, r ->
                locationStickerOffsetX = x
                locationStickerOffsetY = y
                locationStickerScale = s
                locationStickerRotation = r
              },
              onDragStateChange = { dragging, overTrash ->
                isDraggingAnySticker = dragging
                isHoveringTrashZone = overTrash
                if (dragging) trashZoneHint = "Drag here to remove location"
              },
              onDelete = {
                location = ""
                locationStickerOffsetX = 0f
                locationStickerOffsetY = -110f
                locationStickerScale = 1f
                locationStickerRotation = 0f
              },
              onTap = { activeBottomPanel = "details" },
              modifier = Modifier.align(Alignment.Center),
            )
          }

          // DRAGGABLE FLOATING MUSIC STICKER (Drag, Pinch-Resize, Rotate, Tap to Edit, Drag to Trash to Hide Sticker!)
          androidx.compose.animation.AnimatedVisibility(
            visible = hasMusic && !isCanvasMusicHidden && activeBottomPanel == null,
            enter = fadeIn(animationSpec = tween(200)),
            exit = fadeOut(animationSpec = tween(160)),
            modifier = Modifier.align(Alignment.Center),
          ) {
            val clipRangeText =
              if (isFullMusicSelected) {
                "Full • ${formatClipTimeMs(musicStartMs)}–${formatClipTimeMs(playableTrackDurationMs.coerceAtLeast(musicStartMs + STORY_SLIDE_DURATION_MS))}"
              } else {
                "${formatClipTimeMs(musicStartMs)}–${formatClipTimeMs((musicStartMs + musicClipDurationMs).coerceAtMost(playableTrackDurationMs.coerceAtLeast(musicClipDurationMs)))}"
              }
            Box(
              modifier =
                Modifier.graphicsLayer {
                  translationX = musicStickerOffsetX
                  translationY = musicStickerOffsetY
                  scaleX = musicStickerScale
                  scaleY = musicStickerScale
                  rotationZ = musicStickerRotation
                }
                  .clip(RoundedCornerShape(18.dp))
                  .pointerInput(musicTitle, musicStyle) {
                    detectTapGestures(
                      onTap = {
                        previewPlaying = false
                        showMusicPicker = true
                      }
                    )
                  }
                  .pointerInput(musicTitle, editorCanvasSize) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                      val nextX = latestMusicOffsetX + pan.x
                      val nextY = latestMusicOffsetY + pan.y
                      musicStickerOffsetX = nextX
                      musicStickerOffsetY = nextY
                      musicStickerScale = clampStoryOverlayScale(latestMusicScale * zoom)
                      musicStickerRotation = snapStoryRotationDeg(latestMusicRot + rotation)
                      isDraggingAnySticker = true
                      trashZoneHint = "Drag here to hide music sticker"
                      isHoveringTrashZone = isInStoryTrashZone(nextY, editorCanvasSize.height.toFloat())
                    }
                  }
                  .pointerInput(musicTitle, editorCanvasSize) {
                    awaitPointerEventScope {
                      while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.all { !it.pressed } && isDraggingAnySticker) {
                          val overTrash = isInStoryTrashZone(latestMusicOffsetY, editorCanvasSize.height.toFloat())
                          isDraggingAnySticker = false
                          isHoveringTrashZone = false
                          if (overTrash) {
                            if (!isHiddenStoryMusicStyle(musicStyle)) {
                              lastVisibleMusicStyle = musicStyle
                            }
                            musicStyle = STORY_MUSIC_STYLE_HIDDEN
                            musicStickerOffsetX = 0f
                            musicStickerOffsetY = 130f
                            musicStickerScale = 1f
                            musicStickerRotation = 0f
                          }
                        }
                      }
                    }
                  }
                  .padding(4.dp)
            ) {
              when (musicStyle) {
                "vinyl" -> {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    SpinningVinylDisc(
                      artworkUrl = musicArtworkUrl,
                      title = musicTitle.ifBlank { "Story Song" },
                      isPlaying = previewPlaying,
                      size = 76.dp,
                    )
                    Surface(
                      color = Color(0xB8141418),
                      shape = RoundedCornerShape(12.dp),
                      border = BorderStroke(0.8.dp, Color(0x2EFFFFFF)),
                    ) {
                      Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                      ) {
                        Text(
                          text = musicTitle.ifBlank { "Story Song" },
                          fontSize = 13.sp,
                          fontWeight = FontWeight.Bold,
                          color = Color.White,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = "${musicArtist.ifBlank { "Original Audio" }} • $clipRangeText",
                          fontSize = 11.sp,
                          color = Color(0xFFD2D2D8),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }
                }
                else -> {
                  Surface(
                    color = Color(0xC418181B),
                    shape = RoundedCornerShape(if (musicStyle == "pill") 24.dp else 16.dp),
                    border = BorderStroke(0.8.dp, Color(0x38FFFFFF)),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Box(
                        modifier =
                          Modifier.size(38.dp)
                            .clip(if (musicStyle == "pill") CircleShape else RoundedCornerShape(8.dp))
                            .background(Color(0xFF2B2B30)),
                        contentAlignment = Alignment.Center,
                      ) {
                        if (musicArtworkUrl.isNotBlank()) {
                          AsyncImage(
                            model = musicArtworkUrl,
                            contentDescription = musicTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                          )
                        } else {
                          Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                      }
                      Spacer(modifier = Modifier.width(10.dp))
                      Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                          text = musicTitle.ifBlank { "Story Song" },
                          fontSize = 13.sp,
                          fontWeight = FontWeight.Bold,
                          color = Color.White,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = "${musicArtist.ifBlank { "Original Audio" }} • $clipRangeText",
                          fontSize = 11.sp,
                          color = TraomGold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      Spacer(modifier = Modifier.width(10.dp))
                      AnimatedEqualizerBars(isPlaying = previewPlaying, color = Color.White)
                    }
                  }
                }
              }
            }
          }

          // INSTAGRAM TRASH DROP ZONE (appears smoothly whenever dragging Text, Location, or Music sticker)
          InstagramTrashDropZone(
            visible = isDraggingAnySticker,
            isHoveringTrash = isHoveringTrashZone,
            hintText = trashZoneHint,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp),
          )

          // BOTTOM-LEFT INSIDE CARD: Instagram-style "Add a caption..." prompt (when no panel is open and not dragging)
          androidx.compose.animation.AnimatedVisibility(
            visible = activeBottomPanel == null && !isDraggingAnySticker,
            enter = fadeIn(animationSpec = tween(200)),
            exit = fadeOut(animationSpec = tween(140)),
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
          ) {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 14.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { activeBottomPanel = "details" }
                  .padding(vertical = 4.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = caption.trim().ifBlank { "Add a caption..." },
                fontSize = 15.sp,
                fontWeight = if (caption.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                color = if (caption.isNotBlank()) Color.White else Color(0xB8FFFFFF),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          // COLLAPSIBLE FROSTED BOTTOM SHEETS INSIDE STORY CARD (Filters OR Time/Trim OR Caption/Location)
          Column(
            modifier =
              Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
          ) {
            AnimatedVisibility(
              visible = activeBottomPanel == "trim" && hasVideo && videoDurationMs > 0L,
              enter = fadeIn() + slideInVertically { it / 3 },
              exit = fadeOut() + slideOutVertically { it / 3 },
            ) {
              val safeTotalMs = videoDurationMs.coerceAtLeast(1_000L)
              val trimBounds = clampVideoTrimBounds(videoTrimStartMs, videoTrimEndMs, safeTotalMs)
              val clipSeconds = (trimBounds.durationMs / 1000L).toInt().coerceAtLeast(1)
              val isModified = isVideoTrimmed(trimBounds.startMs, trimBounds.endMs, safeTotalMs)
              Surface(
                color = Color(0xEB14141A),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().testTag("story_video_trim_panel"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.ContentCut,
                        contentDescription = null,
                        tint = TraomGold,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = "Trim Video",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                      )
                      Surface(
                        color = TraomGold.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.6f)),
                      ) {
                        Text(
                          text = "${clipSeconds}s clip",
                          fontSize = 11.sp,
                          fontWeight = FontWeight.Bold,
                          color = TraomGold,
                          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                      }
                    }
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      if (isModified) {
                        TextButton(
                          onClick = {
                            val reset = clampVideoTrimBounds(0L, safeTotalMs.coerceAtMost(STORY_VIDEO_TRIM_MAX_MS), safeTotalMs)
                            videoTrimStartMs = reset.startMs
                            videoTrimEndMs = reset.endMs
                          },
                          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                          modifier = Modifier.testTag("story_video_trim_reset"),
                        ) {
                          Text("Reset", fontSize = 12.sp, color = Color(0xFFD0D0DA))
                        }
                      }
                      Surface(
                        onClick = { activeBottomPanel = null },
                        color = TraomGold,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("story_video_trim_done"),
                      ) {
                        Text(
                          text = "Done",
                          fontSize = 12.sp,
                          fontWeight = FontWeight.Bold,
                          color = Color(0xFF121216),
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                      }
                    }
                  }

                  if (safeTotalMs > STORY_VIDEO_TRIM_MIN_MS) {
                    RangeSlider(
                      value = trimBounds.startMs.toFloat()..trimBounds.endMs.toFloat(),
                      onValueChange = { range ->
                        val next =
                          clampVideoTrimBounds(
                            startMs = range.start.toLong(),
                            endMs = range.endInclusive.toLong(),
                            totalDurationMs = safeTotalMs,
                          )
                        videoTrimStartMs = next.startMs
                        videoTrimEndMs = next.endMs
                        musicClipDurationMs = next.durationMs.coerceIn(STORY_CLIP_MIN_MS, STORY_VIDEO_TRIM_MAX_MS)
                      },
                      valueRange = 0f..safeTotalMs.toFloat(),
                      colors =
                        SliderDefaults.colors(
                          thumbColor = TraomGold,
                          activeTrackColor = TraomGold,
                          inactiveTrackColor = Color(0x45FFFFFF),
                        ),
                      modifier = Modifier.fillMaxWidth().testTag("story_video_trim_slider"),
                    )
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Start ${formatVideoTrimTime(trimBounds.startMs)}",
                      fontSize = 11.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = Color(0xFFDCDCE4),
                    )
                    Text(
                      text = "Total ${formatVideoTrimTime(safeTotalMs)}",
                      fontSize = 11.sp,
                      color = Color(0xFF9A9AA8),
                    )
                    Text(
                      text = "End ${formatVideoTrimTime(trimBounds.endMs)}",
                      fontSize = 11.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = Color(0xFFDCDCE4),
                    )
                  }

                  // Quick length presets from current start handle
                  val presets =
                    listOf(10_000L to "10s", 15_000L to "15s", 30_000L to "30s", 60_000L to "60s")
                      .filter { it.first < safeTotalMs }
                  if (presets.isNotEmpty()) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      presets.forEach { (durMs, label) ->
                        val active = kotlin.math.abs(trimBounds.durationMs - durMs) < 900L
                        Surface(
                          onClick = {
                            val clamped = clampVideoTrimBounds(trimBounds.startMs, trimBounds.startMs + durMs, safeTotalMs)
                            videoTrimStartMs = clamped.startMs
                            videoTrimEndMs = clamped.endMs
                            musicClipDurationMs = clamped.durationMs.coerceIn(STORY_CLIP_MIN_MS, STORY_VIDEO_TRIM_MAX_MS)
                          },
                          color = if (active) TraomGold else Color(0xFF25252D),
                          shape = RoundedCornerShape(10.dp),
                          border = BorderStroke(1.dp, if (active) TraomGold else Color(0x33FFFFFF)),
                        ) {
                          Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color(0xFF121216) else Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
            AnimatedVisibility(
              visible = activeBottomPanel == "filters" && isPhotoFramable,
              enter = fadeIn() + slideInVertically { it / 3 },
              exit = fadeOut() + slideOutVertically { it / 3 },
            ) {
              InstagramColorFilterBar(
                previewBitmap = capturedBitmap,
                selectedFilter = activeColorFilter,
                onSelectFilter = { activeColorFilter = it },
                onClose = { activeBottomPanel = null },
              )
            }
            AnimatedVisibility(
              visible = activeBottomPanel == "time",
              enter = fadeIn() + slideInVertically { it / 3 },
              exit = fadeOut() + slideOutVertically { it / 3 },
            ) {
              Surface(
                color = Color(0xEB14141A),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier.fillMaxWidth().testTag("story_duration_selector_card"),
              ) {
                Column(
                  modifier =
                    Modifier.fillMaxWidth()
                      .heightIn(max = 280.dp)
                      .verticalScroll(rememberScrollState())
                      .padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = TraomGold,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text =
                          if (isFullMusicSelected) {
                            "Story Time: Full (${formatClipTimeMs(activeTrackDurationMs)})"
                          } else {
                            "Story Time: ${activeDurationSeconds}s"
                          },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                      )
                    }

                    Row(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Surface(
                        onClick = { showDurationCustomizer = !showDurationCustomizer },
                        color = if (showDurationCustomizer) TraomGold else Color(0xFF25252C),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (showDurationCustomizer) TraomGold else Color(0x33FFFFFF)),
                        modifier = Modifier.testTag("story_duration_custom_toggle"),
                      ) {
                        Text(
                          text = if (showDurationCustomizer) "Hide" else "Custom",
                          fontSize = 11.sp,
                          fontWeight = FontWeight.SemiBold,
                          color = if (showDurationCustomizer) TraomOnGold else TraomGold,
                          modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                      }

                      if (hasMusic) {
                        Surface(
                          onClick = { showClipEditor = !showClipEditor },
                          color = if (showClipEditor) Color.White else Color(0xFF25252C),
                          shape = RoundedCornerShape(12.dp),
                          border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                          modifier = Modifier.testTag("story_toggle_clip_trimmer"),
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                          ) {
                            Icon(
                              imageVector = Icons.Filled.ContentCut,
                              contentDescription = null,
                              tint = if (showClipEditor) Color(0xFF121212) else TraomGold,
                              modifier = Modifier.size(12.dp),
                            )
                            Text(
                              text = if (showClipEditor) "Hide" else "Trim",
                              fontSize = 11.sp,
                              fontWeight = FontWeight.SemiBold,
                              color = if (showClipEditor) Color(0xFF121212) else Color.White,
                            )
                          }
                        }
                      }

                      Surface(
                        onClick = { activeBottomPanel = null },
                        color = Color(0xFF282830),
                        shape = CircleShape,
                        modifier = Modifier.size(26.dp),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close time panel",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                          )
                        }
                      }
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    STORY_DURATION_PRESETS_MS.forEach { presetMs ->
                      val presetSec = (presetMs / 1000L).toInt()
                      val isPicked = !isFullMusicSelected && musicClipDurationMs == presetMs
                      Surface(
                        onClick = { updateStoryDurationMs(presetMs) },
                        color = if (isPicked) TraomGold else Color(0xFF24242B),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isPicked) TraomGold else Color(0x33FFFFFF)),
                        modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("story_duration_${presetSec}s"),
                      ) {
                        Box(
                          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                          contentAlignment = Alignment.Center,
                        ) {
                          Text(
                            text = "${presetSec}s",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPicked) TraomOnGold else Color.White,
                            maxLines = 1,
                            softWrap = false,
                          )
                        }
                      }
                    }
                  }

                  AnimatedVisibility(visible = showDurationCustomizer) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Slider(
                        value = activeDurationSeconds.toFloat(),
                        onValueChange = { rawSec -> updateStoryDurationMs(rawSec.toLong() * 1000L) },
                        valueRange = 5f..60f,
                        steps = 54,
                        colors =
                          SliderDefaults.colors(
                            thumbColor = TraomGold,
                            activeTrackColor = TraomGold,
                            inactiveTrackColor = Color(0xFF3A3A42),
                          ),
                        modifier = Modifier.fillMaxWidth().testTag("story_duration_slider"),
                      )
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text("5s", fontSize = 10.sp, color = TraomTextSecondary)
                        Text("Selected: ${activeDurationSeconds}s", fontSize = 10.sp, color = TraomGold, fontWeight = FontWeight.SemiBold)
                        Text("60s max", fontSize = 10.sp, color = TraomTextSecondary)
                      }
                    }
                  }

                  AnimatedVisibility(visible = showClipEditor && hasMusic) {
                    StoryMusicClipSelector(
                      clipStartMs = musicStartMs,
                      totalDurationMs = playableTrackDurationMs,
                      clipDurationMs = musicClipDurationMs,
                      isFullMusicMode = isFullMusicSelected,
                      isPlaying = previewPlaying,
                      onClipStartChange = { nextStart ->
                        musicStartMs = nextStart
                        previewPlaying = true
                      },
                    )
                  }
                }
              }
            }

            AnimatedVisibility(
              visible = activeBottomPanel == "details",
              enter = fadeIn() + slideInVertically { it / 3 },
              exit = fadeOut() + slideOutVertically { it / 3 },
            ) {
              Surface(
                color = Color(0xEB14141A),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Caption & Location",
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold,
                      color = TraomGold,
                    )
                    Surface(
                      onClick = { activeBottomPanel = null },
                      color = TraomGoldSoft,
                      shape = RoundedCornerShape(12.dp),
                      border = BorderStroke(0.8.dp, TraomGold),
                    ) {
                      Text(
                        text = "Done",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TraomGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                      )
                    }
                  }
                  TraomTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = "Location (Optional)",
                    placeholder = "e.g., Manali, Himachal",
                    leadingIcon = Icons.Filled.LocationOn,
                    testTag = "story_location_input",
                  )
                  TraomTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = "Caption (Optional)",
                    placeholder = "Write a caption...",
                    singleLine = false,
                    maxLines = 2,
                    testTag = "story_caption_input",
                  )
                }
              }
            }

            AnimatedVisibility(
              visible = activeBottomPanel == "mentions",
              enter = fadeIn() + slideInVertically { it / 3 },
              exit = fadeOut() + slideOutVertically { it / 3 },
            ) {
              StoryMentionPickerPanel(
                candidates = mentionableUsers,
                selectedUsers = mentionedUsers,
                onToggleUser = { user ->
                  mentionedUsers =
                    if (mentionedUsers.any { it.uid == user.uid }) {
                      mentionedUsers.filterNot { it.uid == user.uid }
                    } else {
                      mentionedUsers + user
                    }
                },
                onClearAll = { mentionedUsers = emptyList() },
                onDone = { activeBottomPanel = null },
              )
            }

            if (mentionedUsers.isNotEmpty() && activeBottomPanel == null && !isDraggingAnySticker) {
              StoryMentionChipsRow(
                mentionedPairs = mentionedUsers.map { it.uid to it.name },
                currentUserId = "",
                onMentionClick = { _, _ -> activeBottomPanel = "mentions" },
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
              )
            }
          }
        }

        // 2) AUTHENTIC INSTAGRAM TRUE-BLACK BOTTOM DOCK (Single sleek "[Avatar] Your story  (>)" pill!)
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(Color(0xFF000000))
              .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            enabled = canShareStory,
            onClick = submitStory,
            color = if (canShareStory) Color(0xFF202026) else Color(0xFF17171B),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("story_submit_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                // Circular story preview avatar ring (exact Instagram "Your story" left thumbnail)
                Box(
                  modifier =
                    Modifier.size(30.dp)
                      .clip(CircleShape)
                      .background(Color(0xFF32323A))
                      .border(1.5.dp, Color.White, CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  if (capturedBitmap != null) {
                    Image(
                      bitmap = capturedBitmap,
                      contentDescription = null,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Filled.CameraAlt,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(15.dp),
                    )
                  }
                }
                Text(
                  text = "Your story",
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (canShareStory) Color.White else Color(0xFF7A7A84),
                )
              }

              // Right circular Instagram-style send chevron badge inside the single unified share bar
              Box(
                modifier =
                  Modifier.size(36.dp)
                    .clip(CircleShape)
                    .background(if (canShareStory) Color.White else Color(0xFF2E2E36)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = "Share to your story",
                  tint = if (canShareStory) Color(0xFF121216) else Color(0xFF7A7A84),
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }
    }
      if (showMusicPicker) {
        StoryMusicPickerDialog(
          selectedTitle = musicTitle,
          selectedArtist = musicArtist,
          selectedUri = musicUri,
          selectedStyle = musicStyle,
          selectedStartMs = musicStartMs,
          selectedLyricLine = musicLyricLine,
          selectedClipDurationMs = musicClipDurationMs,
          useDialogWindow = false,
          backgroundBitmap = capturedBitmap,
          backgroundColorFilter = activeColorFilter.toComposeColorFilter(),
          onSelectMusic = { title, artist, uri, style, startMs, lyricLine, clipDurMs ->
            musicTitle = title
            musicArtist = artist
            musicUri = uri
            musicArtworkUrl = StoryMusicApi.cachedArtworkUrl(title, artist).orEmpty()
            musicStyle = sanitizeStoryMusicStyle(style)
            if (!isHiddenStoryMusicStyle(musicStyle)) {
              lastVisibleMusicStyle = musicStyle
            }
            musicStartMs = startMs
            musicLyricLine = ""
            musicClipDurationMs = clipDurMs
            val resolvedDur =
              maxOf(
                StoryMusicApi.cachedFullDurationMs(title, artist) ?: 0L,
                StoryMusicCatalog.findByTitle(title)?.durationMs ?: 0L,
                clipDurMs,
                180_000L,
              )
            activeTrackDurationMs = resolvedDur
            playableTrackDurationMs = resolvedDur
            previewPlaying = true
            inCanvasEditor = true
          },
          onClearMusic = {
            musicTitle = ""
            musicArtist = ""
            musicUri = ""
            musicArtworkUrl = ""
            musicStartMs = 0L
            musicLyricLine = ""
            musicClipDurationMs =
              if (musicClipDurationMs > STORY_MAX_DURATION_MS) STORY_SLIDE_DURATION_MS
              else clampStoryDurationMs(musicClipDurationMs)
            previewPlaying = false
          },
          onDismiss = { showMusicPicker = false },
        )
      }
      if (showTextComposer) {
        val editingTarget = textOverlays.firstOrNull { it.id == editingTextOverlayId }
        InstagramTextComposerOverlay(
          initialOverlay = editingTarget,
          onConfirm = { newText, colorArgb, style ->
            if (editingTarget != null) {
              if (newText.isBlank()) {
                textOverlays = textOverlays.filterNot { it.id == editingTarget.id }
              } else {
                textOverlays =
                  textOverlays.map {
                    if (it.id == editingTarget.id) {
                      it.copy(text = newText, colorArgb = colorArgb, style = style)
                    } else {
                      it
                    }
                  }
              }
            } else if (newText.isNotBlank()) {
              textOverlays =
                textOverlays +
                  StoryTextOverlay(
                    id = UUID.randomUUID().toString(),
                    text = newText,
                    colorArgb = colorArgb,
                    style = style,
                    offsetX = 0f,
                    offsetY = -20f * (textOverlays.size % 3),
                  )
            }
            showTextComposer = false
            editingTextOverlayId = null
          },
          onCancel = {
            showTextComposer = false
            editingTextOverlayId = null
          },
        )
      }
    }
  }

  if (useDialogWindow) {
    Dialog(
      onDismissRequest = {
        previewPlaying = false
        StoryAudioLifecycleCoordinator.pauseAll(context)
        onDismiss()
      },
      properties =
        DialogProperties(
          usePlatformDefaultWidth = false,
          decorFitsSystemWindows = false,
          dismissOnBackPress = true,
          dismissOnClickOutside = false,
        ),
    ) {
      dialogContent()
    }
  } else {
    dialogContent()
  }
}

@Composable
private fun InstagramEditorRailButton(
  onClick: () -> Unit,
  contentDescription: String,
  highlighted: Boolean = false,
  subtleHighlight: Boolean = false,
  testTag: String? = null,
  content: @Composable () -> Unit,
) {
  val containerColor by
    animateColorAsState(
      targetValue =
        when {
          highlighted && !subtleHighlight -> Color.White
          else -> Color(0x7818181E)
        },
      animationSpec = tween(durationMillis = 160),
      label = "storyRailBtnBg",
    )

  Surface(
    onClick = onClick,
    color = containerColor,
    shape = CircleShape,
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .size(42.dp)
        .semantics {
          this.contentDescription = contentDescription
          this.role = Role.Button
        }
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
  ) {
    Box(contentAlignment = Alignment.Center) { content() }
  }
}

internal fun canViewStoryActivity(authorId: String, currentUserId: String): Boolean =
  authorId.isNotBlank() && currentUserId.isNotBlank() && authorId == currentUserId

@Composable
fun StoryViewerScreen(
  stories: List<TravelStory>,
  initialIndex: Int,
  currentUserId: String,
  onClose: () -> Unit,
  onAddStoryClick: () -> Unit,
  onDeleteStory: (String) -> Unit,
  onMarkViewed: (TravelStory) -> Unit = {},
  onToggleLike: (TravelStory) -> Unit = {},
  onUpdateMusicStyle: (String, String) -> Unit = { _, _ -> },
  onReportStory: (story: TravelStory, reason: String, details: String, alsoBlock: Boolean) -> Unit = { _, _, _, _ -> },
  travelers: List<TravelerBadge> = emptyList(),
  followerUids: Set<String> = emptySet(),
  followingUids: Set<String> = emptySet(),
  onFollowUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onUnfollowUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onOpenTravelerProfile: ((uid: String, fallbackName: String) -> Unit)? = null,
  onReshareStory: (story: TravelStory, onSuccess: () -> Unit) -> Unit = { _, _ -> },
  onSendReaction: (story: TravelStory, emoji: String) -> Unit = { _, _ -> },
  onSendReply: (story: TravelStory, message: String) -> Unit = { _, _ -> },
  onOpenDirectChat: ((peerUid: String, peerName: String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val authorGroups = remember(stories) { groupStoriesByAuthor(stories) }

  if (authorGroups.isEmpty()) {
    Box(
      modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TraomEmptyState(
          icon = Icons.Filled.LocationOn,
          title = "No Active Stories",
          message = "Stories automatically expire after 24 hours. Share your current moment now!",
          actionText = "Share Story",
          onAction = onAddStoryClick,
        )
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(onClick = onClose) {
          Text("Back to Home", color = TraomGold)
        }
      }
    }
    return
  }

  var currentGroupIndex by remember(authorGroups.size, initialIndex) {
    mutableIntStateOf(initialIndex.coerceIn(0, (authorGroups.size - 1).coerceAtLeast(0)))
  }
  val safeGroupIdx = currentGroupIndex.coerceIn(0, authorGroups.lastIndex)
  val activeAuthorStories = authorGroups[safeGroupIdx]

  var currentSlideIndex by remember(safeGroupIdx, activeAuthorStories.size) {
    mutableIntStateOf(0)
  }
  val safeSlideIdx = currentSlideIndex.coerceIn(0, activeAuthorStories.lastIndex)
  val activeStory = activeAuthorStories[safeSlideIdx]

  var showViewersDialog by remember { mutableStateOf(false) }
  var showReportDialog by remember { mutableStateOf(false) }
  var inspectingAuthor by remember { mutableStateOf<TravelerBadge?>(null) }
  var isHoldPaused by remember { mutableStateOf(false) }
  var isMusicMuted by remember { mutableStateOf(false) }
  var localStyleOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
  var lastVisibleStyleByStory by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
  var resharingStoryId by remember { mutableStateOf<String?>(null) }
  var resharedStoryIds by remember { mutableStateOf<Set<String>>(emptySet()) }
  var replyDraft by remember(activeStory.id) { mutableStateOf("") }
  var isReplyFocused by remember(activeStory.id) { mutableStateOf(false) }
  var activeEmojiBurst by remember { mutableStateOf<com.example.ui.components.StoryEmojiBurstEvent?>(null) }
  var slideProgress by remember(activeStory.id) { mutableFloatStateOf(0f) }

  fun goToNextSlideOrAuthor() {
    if (safeSlideIdx < activeAuthorStories.lastIndex) {
      currentSlideIndex = safeSlideIdx + 1
    } else if (safeGroupIdx < authorGroups.lastIndex) {
      currentGroupIndex = safeGroupIdx + 1
      currentSlideIndex = 0
    } else {
      onClose()
    }
  }

  fun goToPreviousSlideOrAuthor() {
    if (safeSlideIdx > 0) {
      currentSlideIndex = safeSlideIdx - 1
    } else if (safeGroupIdx > 0) {
      val prevGroupIdx = safeGroupIdx - 1
      currentGroupIndex = prevGroupIdx
      currentSlideIndex = (authorGroups[prevGroupIdx].size - 1).coerceAtLeast(0)
    } else {
      slideProgress = 0f
    }
  }

  LaunchedEffect(activeStory.id) {
    onMarkViewed(activeStory)
    slideProgress = 0f
  }

  var viewerArtworkUrl by remember(activeStory.id) {
    mutableStateOf(StoryMusicApi.cachedArtworkUrl(activeStory.musicTitle, activeStory.musicArtist).orEmpty())
  }
  LaunchedEffect(activeStory.id, activeStory.musicTitle, activeStory.musicArtist) {
    if (viewerArtworkUrl.isBlank() && activeStory.musicTitle.isNotBlank() && !activeStory.musicUri.startsWith("content://")) {
      StoryMusicApi.resolvePreviewUrl(activeStory.musicTitle, activeStory.musicArtist)
      viewerArtworkUrl = StoryMusicApi.cachedArtworkUrl(activeStory.musicTitle, activeStory.musicArtist).orEmpty()
    }
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  val isViewerActivityForeground by StoryAudioLifecycleCoordinator.isAppForegroundFlow.collectAsStateWithLifecycle()
  var isAppForegroundResumed by remember(lifecycleOwner) {
    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
  }
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> isAppForegroundResumed = true
        Lifecycle.Event.ON_PAUSE,
        Lifecycle.Event.ON_STOP,
        Lifecycle.Event.ON_DESTROY -> {
          isAppForegroundResumed = false
          StoryAudioLifecycleCoordinator.pauseAll(context)
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      StoryAudioLifecycleCoordinator.pauseAll(context)
    }
  }

  val hasMusic = activeStory.musicTitle.isNotBlank() || activeStory.musicUri.isNotBlank()
  val effectiveMusicStyle = sanitizeStoryMusicStyle(localStyleOverrides[activeStory.id] ?: activeStory.musicStyle)
  val isMusicStickerHidden = hasMusic && isHiddenStoryMusicStyle(effectiveMusicStyle)
  val slideDurationMs =
    activeStory.musicClipDurationMs.coerceIn(STORY_CLIP_MIN_MS, STORY_MAX_DURATION_MS)
  val isFullMusicStory = false
  val timerPaused = showViewersDialog || showReportDialog || inspectingAuthor != null || isHoldPaused || isReplyFocused || replyDraft.isNotEmpty() || !isAppForegroundResumed || !isViewerActivityForeground
  // Instagram-style animated countdown timeline supporting 5s–15s, 30s, 60s, and full-song durations
  LaunchedEffect(activeStory.id, slideDurationMs, timerPaused) {
    if (timerPaused) return@LaunchedEffect
    val tickMs = 50L
    while (slideProgress < 1f) {
      delay(tickMs)
      slideProgress = (slideProgress + (tickMs.toFloat() / slideDurationMs.toFloat())).coerceAtMost(1f)
      if (slideProgress >= 1f) {
        goToNextSlideOrAuthor()
        break
      }
    }
  }

  // Play real soundtrack cleanly for 5s–15s, 30s, 60s, or full song directly from the exact selected start offset
  StoryMusicPlaybackEffect(
    musicTitle = activeStory.musicTitle,
    musicArtist = activeStory.musicArtist,
    isPaused = timerPaused,
    isMuted = isMusicMuted || !hasMusic,
    musicUri = activeStory.musicUri,
    clipStartMs = activeStory.musicStartMs,
    clipDurationMs = slideDurationMs,
    timelineTotalMs = 0L,
  )

  val playableVideoUri by
    produceState<Uri?>(
      initialValue = null,
      key1 = activeStory.id,
      key2 = activeStory.videoUrl,
      key3 = "${activeStory.localVideoUri}|${activeStory.videoChunkCount}|${activeStory.videoBase64.length}",
    ) {
      value =
        withContext(Dispatchers.IO) {
          val local = activeStory.localVideoUri
          val localExists =
            if (local.startsWith("file://")) {
              runCatching { File(Uri.parse(local).path.orEmpty()).exists() }.getOrDefault(false)
            } else {
              false
            }
          when {
            localExists -> Uri.parse(local)
            activeStory.videoUrl.startsWith("https://") ->
              downloadRemoteVideoToTempFile(context, activeStory.id, activeStory.videoUrl)
                ?: if (activeStory.videoBase64.isNotBlank()) {
                  decodeVideoBase64ToTempFile(context, activeStory.id, activeStory.videoBase64)
                } else {
                  null
                }
            activeStory.videoChunkCount > 0 -> {
              val chunks =
                runCatching {
                  val dbId = context.getString(R.string.firestore_database_id)
                  val snap =
                    FirebaseFirestore.getInstance(dbId)
                      .collection("travel_stories")
                      .document(activeStory.id)
                      .collection("video_chunks")
                      .limit(20)
                      .get()
                      .await()
                  snap.documents
                    .mapNotNull { doc ->
                      val idx = doc.getLong("chunkIndex")?.toInt() ?: return@mapNotNull null
                      val data = doc.getString("data").orEmpty()
                      if (data.isBlank()) null else idx to data
                    }
                    .sortedBy { it.first }
                    .map { it.second }
                }.getOrDefault(emptyList())
              decodeVideoChunksToTempFile(context, activeStory.id, chunks)
            }
            activeStory.videoBase64.isNotBlank() ->
              decodeVideoBase64ToTempFile(context, activeStory.id, activeStory.videoBase64)
            else -> null
          }
        }
    }

  val storyPhoto = rememberBase64ImageBitmap(activeStory.photoBase64, targetMaxDimPx = 1920)
  val remainingLabel = remember(activeStory.id, activeStory.expiresAt, activeStory.createdAt) {
    val expMs =
      activeStory.expiresAt?.toDate()?.time
        ?: activeStory.createdAt?.toDate()?.time?.plus(24L * 60 * 60 * 1000)
        ?: (System.currentTimeMillis() + 24L * 60 * 60 * 1000)
    val diffMins = ((expMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L)
    if (diffMins >= 60) "${diffMins / 60}h left" else "${diffMins}m left"
  }
  val maxSlideSeconds = (slideDurationMs / 1000L).toInt().coerceAtLeast(1)
  val secondsRemaining =
    ((1f - slideProgress) * maxSlideSeconds).toInt().coerceIn(0, maxSlideSeconds)
  val isOwnStory = canViewStoryActivity(activeStory.authorId, currentUserId)
  LaunchedEffect(activeStory.id, isOwnStory) {
    if (!isOwnStory && showViewersDialog) {
      showViewersDialog = false
    }
  }
  val viewCount = activeStory.viewedByUids.size.coerceAtLeast(activeStory.viewerEntries.size)
  val isLiked = currentUserId in activeStory.likedByUids
  val likeCount = activeStory.likedByUids.size.coerceAtLeast(activeStory.likerEntries.size)
  val heartScale by animateFloatAsState(
    targetValue = if (isLiked) 1.18f else 1.0f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "storyHeartScale",
  )

  val (viewerBgTop, viewerBgBottom) = rememberStoryBackdropColors(storyPhoto)
  Box(
    modifier =
      modifier.fillMaxSize()
        .background(
          if (storyPhoto != null) {
            Brush.verticalGradient(listOf(viewerBgTop, viewerBgBottom))
          } else {
            STORY_EMPTY_CANVAS_BRUSH
          }
        )
  ) {
    if (storyPhoto != null) {
      Image(
        bitmap = storyPhoto,
        contentDescription = activeStory.location,
        contentScale = ContentScale.Fit,
        filterQuality = FilterQuality.High,
        modifier = Modifier.fillMaxSize(),
      )
    }

    val currentVideoUri = playableVideoUri
    if (activeStory.mediaType == "video" && currentVideoUri != null) {
      val hasStoryMusic = activeStory.musicTitle.isNotBlank() || activeStory.musicUri.isNotBlank()
      val muteVideoAudio =
        isMusicMuted ||
          activeStory.muteOriginalAudio ||
          hasStoryMusic
      StoryTextureVideoPlayer(
        storyId = activeStory.id,
        videoUri = currentVideoUri,
        isPaused = timerPaused,
        isMuted = muteVideoAudio,
        modifier = Modifier.fillMaxSize(),
      )
    }

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color(0xB8000000),
              0.22f to Color(0x14000000),
              0.72f to Color(0x14000000),
              1.0f to Color(0xD9000000),
            )
          )
    )

    // Instagram-style tap zones (left 32% = prev, right 68% = next), hold to pause, swipe up for activity
    Row(
      modifier =
        Modifier.fillMaxSize()
          .pointerInput(activeStory.id, showViewersDialog, isOwnStory) {
            if (!showViewersDialog && isOwnStory) {
              var cumulativeDragY = 0f
              detectVerticalDragGestures(
                onDragStart = { cumulativeDragY = 0f },
                onVerticalDrag = { _, dragAmount ->
                  cumulativeDragY += dragAmount
                  if (cumulativeDragY < -90f) {
                    cumulativeDragY = 0f
                    showViewersDialog = true
                  }
                },
                onDragEnd = { cumulativeDragY = 0f },
                onDragCancel = { cumulativeDragY = 0f },
              )
            }
          }
    ) {
      Box(
        modifier =
          Modifier.weight(0.32f)
            .fillMaxHeight()
            .pointerInput(activeStory.id, showViewersDialog) {
              if (!showViewersDialog) {
                detectTapGestures(
                  onPress = {
                    isHoldPaused = true
                    try {
                      awaitRelease()
                    } finally {
                      isHoldPaused = false
                    }
                  },
                  onTap = { goToPreviousSlideOrAuthor() },
                )
              }
            }
      )
      Box(
        modifier =
          Modifier.weight(0.68f)
            .fillMaxHeight()
            .pointerInput(activeStory.id, showViewersDialog) {
              if (!showViewersDialog) {
                detectTapGestures(
                  onPress = {
                    isHoldPaused = true
                    try {
                      awaitRelease()
                    } finally {
                      isHoldPaused = false
                    }
                  },
                  onTap = { goToNextSlideOrAuthor() },
                )
              }
            }
      )
    }

    val viewerChromeAlpha by
      animateFloatAsState(
        targetValue = if (isHoldPaused && !showViewersDialog) 0f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "storyViewerChromeAlpha",
      )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer { alpha = viewerChromeAlpha }
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        // Segmented 15-second Instagram-style progress bars for the current author's frame
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          activeAuthorStories.forEachIndexed { slideIdx, _ ->
            val fraction =
              when {
                slideIdx < safeSlideIdx -> 1f
                slideIdx == safeSlideIdx -> slideProgress
                else -> 0f
              }
            Box(
              modifier =
                Modifier.weight(1f)
                  .height(3.5.dp)
                  .clip(RoundedCornerShape(2.dp))
                  .background(TraomTextPrimary.copy(alpha = 0.25f))
            ) {
              Box(
                modifier =
                  Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(TraomGold)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          val authorUid = activeStory.authorId.trim()
          val matchedAuthorBadge =
            remember(travelers, authorUid) {
              travelers.firstOrNull { it.uid == authorUid || it.id == authorUid }
            }
          val isFollowingAuthor = authorUid in followingUids
          val authorFollowsMe = authorUid in followerUids
          val canFollowAuthor = authorUid.isNotBlank() && authorUid != currentUserId
          Row(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = authorUid.isNotBlank()) {
                  if (onOpenTravelerProfile != null) {
                    onOpenTravelerProfile(authorUid, activeStory.authorName.ifBlank { "TRAOM Explorer" })
                  } else {
                    inspectingAuthor =
                      matchedAuthorBadge
                        ?: TravelerBadge(
                          id = authorUid,
                          uid = authorUid,
                          name = activeStory.authorName.ifBlank { "TRAOM Explorer" },
                          avatarInitials = activeStory.authorInitials.ifBlank { "TR" },
                          status = activeStory.location.takeIf { it.isNotBlank() && it != "Story" }?.let { "Traveling in $it" } ?: "TRAOM Storyteller",
                        )
                  }
                }
                .testTag("story_author_profile_trigger"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TraomAvatarBadge(
              initials = activeStory.authorInitials,
              size = 42.dp,
              highlighted = true,
              photoBase64 = matchedAuthorBadge?.photoBase64,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = activeStory.authorName,
                  style = MaterialTheme.typography.titleMedium,
                  color = TraomTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                  color = TraomGoldSoft,
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Text(
                    text =
                      when {
                        isHoldPaused -> "PAUSED"
                        isFullMusicStory -> "FULL • ${formatClipTimeMs(secondsRemaining * 1000L)}"
                        else -> "${secondsRemaining}s"
                      },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
                if (activeStory.mediaType == "video") {
                  Spacer(modifier = Modifier.width(6.dp))
                  Surface(
                    color = Color(0xAA0D0D0D),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(0.8.dp, TraomGold),
                  ) {
                    Text(
                      text = "VIDEO",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = TraomGold,
                      maxLines = 1,
                      softWrap = false,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                val hasCustomLoc = activeStory.location.isNotBlank() && activeStory.location != "Story"
                if (hasCustomLoc) {
                  Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                  text = if (hasCustomLoc) "${activeStory.location} • $remainingLabel" else remainingLabel,
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomGold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (activeStory.resharedFromAuthorName.isNotBlank()) {
                StoryResharedFromBadge(
                  originalAuthorName = activeStory.resharedFromAuthorName,
                  onClick = {
                    val origUid = activeStory.resharedFromAuthorId.trim()
                    if (origUid.isNotBlank()) {
                      if (onOpenTravelerProfile != null) {
                        onOpenTravelerProfile(origUid, activeStory.resharedFromAuthorName)
                      } else {
                        inspectingAuthor =
                          travelers.firstOrNull { it.uid == origUid || it.id == origUid }
                            ?: TravelerBadge(
                              id = origUid,
                              uid = origUid,
                              name = activeStory.resharedFromAuthorName,
                              avatarInitials = activeStory.resharedFromAuthorName.take(2).uppercase(),
                              status = "TRAOM Storyteller",
                            )
                      }
                    }
                  },
                )
              }
              if (isMusicStickerHidden) {
                val headerSongTitle = activeStory.musicTitle.ifBlank { "Story Soundtrack" }
                val headerSongArtist = activeStory.musicArtist.ifBlank { "Original Audio" }
                Row(
                  modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                      .clickable { isMusicMuted = !isMusicMuted }
                      .padding(top = 2.dp, bottom = 2.dp, end = 4.dp)
                      .testTag("story_hidden_music_header_byline"),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(12.dp),
                  )
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(
                    text =
                      if (isMusicMuted) "$headerSongTitle • Muted"
                      else "$headerSongTitle • $headerSongArtist",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            if (isMusicStickerHidden) {
              IconButton(
                onClick = { isMusicMuted = !isMusicMuted },
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("story_hidden_music_mute_button"),
              ) {
                Icon(
                  imageVector =
                    if (isMusicMuted) Icons.AutoMirrored.Filled.VolumeOff
                    else Icons.AutoMirrored.Filled.VolumeUp,
                  contentDescription = if (isMusicMuted) "Unmute story music" else "Mute story music",
                  tint = if (isMusicMuted) TraomTextSecondary else TraomGold,
                )
              }
              IconButton(
                onClick = {
                  val restoredStyle =
                    lastVisibleStyleByStory[activeStory.id]
                      ?: activeStory.musicStyle.takeIf { !isHiddenStoryMusicStyle(it) }
                      ?: "vinyl"
                  localStyleOverrides = localStyleOverrides + (activeStory.id to restoredStyle)
                  if (activeStory.authorId == currentUserId) {
                    onUpdateMusicStyle(activeStory.id, restoredStyle)
                  }
                },
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("story_viewer_show_music_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Visibility,
                  contentDescription = "Show music sticker",
                  tint = TraomGold,
                )
              }
            }
            IconButton(
              onClick = onClose,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .background(Color(0x59000000))
                  .testTag("close_story_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close Story",
                tint = Color.White,
              )
            }
          }
        }

        // Instagram-style Story Music Sticker (Pill / Vinyl / Card) + Hide & Mute Toggles
        if (hasMusic && !isMusicStickerHidden) {
          val displayTitle = activeStory.musicTitle.ifBlank { "Story Soundtrack" }
          val clipSuffix =
            when {
              isFullMusicStory ->
                if (activeStory.musicStartMs > 0L) " • Full from ${formatClipTimeMs(activeStory.musicStartMs)}"
                else " • Full Music"
              activeStory.musicStartMs > 0L ->
                " • ${formatClipTimeMs(activeStory.musicStartMs)}–${formatClipTimeMs(activeStory.musicStartMs + slideDurationMs)}"
              else -> ""
            }
          val displayArtist = "${activeStory.musicArtist.ifBlank { "TRAOM Sound" }}$clipSuffix"
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(modifier = Modifier.weight(1f, fill = false)) {
          when (effectiveMusicStyle) {
            "vinyl" -> {
              Surface(
                onClick = { isMusicMuted = !isMusicMuted },
                color = TraomSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.75f)),
                modifier = Modifier.testTag("story_music_sticker_vinyl"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  SpinningVinylDisc(
                    artworkUrl = viewerArtworkUrl,
                    title = displayTitle,
                    isPlaying = !isMusicMuted && !timerPaused,
                    size = 46.dp,
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                      text = displayTitle,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = TraomTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = displayArtist,
                      style = MaterialTheme.typography.labelSmall,
                      color = TraomGold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Icon(
                    imageVector =
                      if (isMusicMuted) Icons.AutoMirrored.Filled.VolumeOff
                      else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMusicMuted) "Unmute story music" else "Mute story music",
                    tint = TraomGold,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
            "card" -> {
              Surface(
                onClick = { isMusicMuted = !isMusicMuted },
                color = TraomSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, TraomGold),
                modifier = Modifier.testTag("story_music_sticker_card"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier =
                      Modifier.size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TraomGoldSoft),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (viewerArtworkUrl.isNotBlank()) {
                      AsyncImage(
                        model = viewerArtworkUrl,
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    } else {
                      AnimatedEqualizerBars(isPlaying = !isMusicMuted && !timerPaused, color = TraomGold)
                    }
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                      text = displayTitle,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = TraomTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = displayArtist,
                      style = MaterialTheme.typography.labelSmall,
                      color = TraomGold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Icon(
                    imageVector =
                      if (isMusicMuted) Icons.AutoMirrored.Filled.VolumeOff
                      else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMusicMuted) "Unmute story music" else "Mute story music",
                    tint = TraomGold,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
            else -> {
              Surface(
                onClick = { isMusicMuted = !isMusicMuted },
                color = TraomSurface.copy(alpha = 0.82f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
                modifier = Modifier.testTag("story_music_pill"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  AnimatedEqualizerBars(isPlaying = !isMusicMuted && !timerPaused, color = TraomGold)
                  Spacer(modifier = Modifier.width(6.dp))
                  Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                      text =
                        if (displayArtist.isNotBlank()) "$displayTitle • $displayArtist"
                        else displayTitle,
                      style = MaterialTheme.typography.labelMedium,
                      color = TraomTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Icon(
                    imageVector =
                      if (isMusicMuted) Icons.AutoMirrored.Filled.VolumeOff
                      else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMusicMuted) "Unmute story music" else "Mute story music",
                    tint = TraomGold,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
            }
            Surface(
              onClick = {
                lastVisibleStyleByStory = lastVisibleStyleByStory + (activeStory.id to effectiveMusicStyle)
                localStyleOverrides = localStyleOverrides + (activeStory.id to STORY_MUSIC_STYLE_HIDDEN)
                if (activeStory.authorId == currentUserId) {
                  onUpdateMusicStyle(activeStory.id, STORY_MUSIC_STYLE_HIDDEN)
                }
              },
              color = TraomSurface.copy(alpha = 0.88f),
              shape = CircleShape,
              border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .size(42.dp)
                  .testTag("story_viewer_hide_music_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.VisibilityOff,
                  contentDescription = "Hide music sticker",
                  tint = TraomGold,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }

      // Instagram-style minimal floating caption + bottom bar (Activity only for own story)
      val viewerNamesPreview =
        remember(activeStory.viewerEntries, activeStory.viewedByUids) {
          if (activeStory.viewerEntries.isNotEmpty()) {
            activeStory.viewerEntries.map { entry ->
              val parts = entry.split("::")
              if (parts.size >= 2) parts[1].trim() else "Traveler"
            }.filter { it.isNotBlank() }.distinct()
          } else {
            activeStory.viewedByUids.map { "T" }
          }
        }
      val hasDisplayCaption = shouldDisplayStoryCaption(activeStory.caption, activeStory.musicTitle)

      fun shareStoryExternally() {
        val parts =
          buildList {
            val author = activeStory.authorName.ifBlank { "A TRAOM traveler" }
            val loc =
              activeStory.location.takeIf { it.isNotBlank() && it != "Story" }
            add(if (loc != null) "$author shared a story from $loc on TRAOM" else "$author shared a travel story on TRAOM")
            if (hasDisplayCaption) add("\"${activeStory.caption.trim()}\"")
            if (activeStory.musicTitle.isNotBlank()) {
              add("♪ ${activeStory.musicTitle}${if (activeStory.musicArtist.isNotBlank()) " — ${activeStory.musicArtist}" else ""}")
            }
          }
        runCatching {
          val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_TEXT, parts.joinToString("\n"))
            }
          context.startActivity(Intent.createChooser(shareIntent, "Share story"))
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val storyMentionPairs =
          remember(activeStory.mentionedUserIds, activeStory.mentionedUserNames) {
            activeStory.mentionedUserIds.mapIndexedNotNull { idx, uid ->
              val cleanUid = uid.trim()
              if (cleanUid.isEmpty()) null
              else cleanUid to activeStory.mentionedUserNames.getOrNull(idx).orEmpty().ifBlank { "Traveler" }
            }
          }
        if (storyMentionPairs.isNotEmpty()) {
          StoryMentionChipsRow(
            mentionedPairs = storyMentionPairs,
            currentUserId = currentUserId,
            onMentionClick = { uid, name ->
              if (onOpenTravelerProfile != null) {
                onOpenTravelerProfile(uid, name)
              } else {
                inspectingAuthor =
                  travelers.firstOrNull { it.uid == uid || it.id == uid }
                    ?: TravelerBadge(
                      id = uid,
                      uid = uid,
                      name = name,
                      avatarInitials = name.take(2).uppercase(),
                      status = "TRAOM Traveler",
                    )
              }
            },
            modifier = Modifier.fillMaxWidth(),
          )
        }

        if (hasDisplayCaption) {
          Surface(
            color = Color(0x66000000),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.align(Alignment.CenterHorizontally),
          ) {
            Text(
              text = activeStory.caption.trim(),
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, lineHeight = 20.sp),
              color = Color.White,
              textAlign = TextAlign.Center,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            )
          }
        }

        if (isOwnStory) {
          // Instagram "Your Story" Bottom Bar: [Overlapping Avatars + Activity]  ...  [Like] [Add] [Share] [Delete]
          Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            // Left: Instagram Activity / Viewers stacked circles
            Column(
              horizontalAlignment = Alignment.Start,
              modifier =
                Modifier.clip(RoundedCornerShape(14.dp))
                  .clickable { showViewersDialog = true }
                  .padding(horizontal = 6.dp, vertical = 4.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("story_views_button"),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (viewerNamesPreview.isNotEmpty()) {
                  val previewSlice = viewerNamesPreview.take(3)
                  Box(
                    modifier =
                      Modifier.width((24 + (previewSlice.size - 1) * 14).dp)
                        .height(26.dp),
                    contentAlignment = Alignment.CenterStart,
                  ) {
                    previewSlice.forEachIndexed { idx, viewerName ->
                      val initials =
                        viewerName.trim().split(" ")
                          .filter { it.isNotBlank() }
                          .take(2)
                          .joinToString("") { it.take(1).uppercase() }
                          .ifBlank { "TR" }
                      Box(
                        modifier =
                          Modifier.offset(x = (idx * 14).dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (idx == 0) TraomGold else TraomSurfaceElevated)
                            .border(1.5.dp, Color(0xFF0A0A0C), CircleShape),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = initials,
                          fontSize = 9.sp,
                          fontWeight = FontWeight.Bold,
                          color = if (idx == 0) TraomOnGold else Color.White,
                        )
                      }
                    }
                  }
                  Spacer(modifier = Modifier.width(6.dp))
                } else {
                  Box(
                    modifier =
                      Modifier.size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0x44FFFFFF))
                        .border(1.dp, Color(0x55FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Visibility,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(6.dp))
                }
                Icon(
                  imageVector = Icons.Filled.KeyboardArrowUp,
                  contentDescription = null,
                  tint = Color.White.copy(alpha = 0.85f),
                  modifier = Modifier.size(16.dp),
                )
              }
              Spacer(modifier = Modifier.height(2.dp))
              val reactionCount = activeStory.reactionEntries.size
              val replyCount = activeStory.replyEntries.size
              val extraInteraction = reactionCount + replyCount
              Text(
                text =
                  when {
                    extraInteraction > 0 -> "Activity • $viewCount · ${likeCount + extraInteraction}★"
                    likeCount > 0 -> "Activity • $viewCount · $likeCount♥"
                    viewCount > 0 -> "Activity • $viewCount"
                    else -> "Activity"
                  },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                softWrap = false,
              )
            }

            // Right: Instagram Owner Compact Action Icons with micro-labels
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              InstagramStoryBottomAction(
                icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                label = if (likeCount > 0) "$likeCount" else "Like",
                tint = if (isLiked) Color(0xFFFF3040) else Color.White,
                iconScale = heartScale,
                contentDescription = if (isLiked) "Unlike story" else "Like story",
                testTag = "story_like_button",
                onClick = { onToggleLike(activeStory) },
              )
              InstagramStoryBottomAction(
                icon = Icons.Filled.AddCircleOutline,
                label = "Add",
                tint = Color.White,
                contentDescription = "Add new story",
                testTag = "story_bottom_add_button",
                onClick = onAddStoryClick,
              )
              InstagramStoryBottomAction(
                icon = Icons.AutoMirrored.Filled.Send,
                label = "Share",
                tint = Color.White,
                contentDescription = "Share story",
                testTag = "story_share_button",
                onClick = { shareStoryExternally() },
              )
              InstagramStoryBottomAction(
                icon = Icons.Filled.DeleteOutline,
                label = "Delete",
                tint = Color(0xFFFF6B6B),
                contentDescription = "Delete Story",
                testTag = "delete_story_button",
                onClick = {
                  val targetId = activeStory.id
                  onDeleteStory(targetId)
                  if (activeAuthorStories.size <= 1 && authorGroups.size <= 1) {
                    onClose()
                  } else if (activeAuthorStories.size <= 1) {
                    currentGroupIndex = (safeGroupIdx - 1).coerceAtLeast(0)
                    currentSlideIndex = 0
                  } else if (safeSlideIdx >= activeAuthorStories.lastIndex) {
                    currentSlideIndex = (safeSlideIdx - 1).coerceAtLeast(0)
                  }
                },
              )
            }
          }
        } else {
          // Viewer Bottom Bar: Quick Emoji Reactions + Short Reply Composer + Reshare / Like / Share / Report
          val canReshareStory =
            currentUserId.isNotBlank() &&
              activeStory.authorId != currentUserId &&
              currentUserId in activeStory.mentionedUserIds
          val isMutualAuthor =
            activeStory.authorId in followerUids && activeStory.authorId in followingUids

          Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (canReshareStory) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                StoryReshareActionButton(
                  isResharing = resharingStoryId == activeStory.id,
                  alreadyReshared = activeStory.id in resharedStoryIds,
                  onClick = {
                    val storyToShare = activeStory
                    resharingStoryId = storyToShare.id
                    onReshareStory(storyToShare) {
                      resharingStoryId = null
                      resharedStoryIds = resharedStoryIds + storyToShare.id
                    }
                  },
                )
              }
            }

            com.example.ui.components.StoryQuickReactionsBar(
              onSelectEmoji = { emoji ->
                activeEmojiBurst =
                  com.example.ui.components.StoryEmojiBurstEvent(
                    id = System.currentTimeMillis(),
                    emoji = emoji,
                  )
                onSendReaction(activeStory, emoji)
              },
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              com.example.ui.components.StoryShortReplyComposer(
                authorName = activeStory.authorName.substringBefore(" ").ifBlank { "author" },
                isMutualAuthor = isMutualAuthor,
                replyDraft = replyDraft,
                onReplyDraftChange = { replyDraft = it },
                onFocusChanged = { isReplyFocused = it },
                onSendReply = {
                  val text = replyDraft.trim()
                  if (text.isNotEmpty()) {
                    replyDraft = ""
                    isReplyFocused = false
                    onSendReply(activeStory, text)
                  }
                },
                modifier = Modifier.weight(1f),
              )

              IconButton(
                onClick = { onToggleLike(activeStory) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("story_like_button"),
              ) {
                Icon(
                  imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                  contentDescription = if (isLiked) "Unlike story" else "Like story",
                  tint = if (isLiked) Color(0xFFFF3040) else Color.White,
                  modifier = Modifier.size(26.dp).scale(heartScale),
                )
              }

              IconButton(
                onClick = { shareStoryExternally() },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("story_share_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Send,
                  contentDescription = "Share story",
                  tint = Color.White,
                  modifier = Modifier.size(23.dp),
                )
              }

              IconButton(
                onClick = { showReportDialog = true },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("story_report_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Flag,
                  contentDescription = "Report story or block user",
                  tint = Color.White.copy(alpha = 0.88f),
                  modifier = Modifier.size(21.dp),
                )
              }
            }
          }
        }
      }
    }

    // Floating Animated Quick-Emoji Reaction Burst
    com.example.ui.components.StoryFloatingEmojiBurstOverlay(
      burstEvent = activeEmojiBurst,
      onBurstFinished = { activeEmojiBurst = null },
      modifier = Modifier.align(Alignment.Center),
    )

    if (showReportDialog) {
      com.example.ui.components.ReportContentDialog(
        contentLabel = "Travel Story",
        authorName = activeStory.authorName,
        previewText = activeStory.caption.ifBlank { activeStory.location },
        onSubmitReport = { reason, details, alsoBlock ->
          onReportStory(activeStory, reason, details, alsoBlock)
          showReportDialog = false
          if (alsoBlock) {
            goToNextSlideOrAuthor()
          }
        },
        onDismiss = { showReportDialog = false },
      )
    }

    inspectingAuthor?.let { target ->
      val targetUid = target.uid.ifBlank { target.id }.trim()
      val targetFollowing = targetUid in followingUids
      val targetFollowsMe = targetUid in followerUids
      TravelerMiniProfileDialog(
        traveler = target,
        isSelf = targetUid == currentUserId,
        isFollowing = targetFollowing,
        followsMe = targetFollowsMe,
        onToggleFollow = {
          if (targetFollowing) {
            onUnfollowUser(targetUid, target.name)
          } else {
            onFollowUser(targetUid, target.name)
          }
        },
        onDismiss = { inspectingAuthor = null },
      )
    }

    // Instagram-style Swipe-Up Story Activity Sheet (Strictly visible to story author ONLY)
    val canShowActivitySheet = showViewersDialog && isOwnStory
    BackHandler(enabled = canShowActivitySheet) {
      showViewersDialog = false
    }
    AnimatedVisibility(
      visible = canShowActivitySheet,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Color(0x99000000))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { showViewersDialog = false },
      )
    }
    AnimatedVisibility(
      visible = canShowActivitySheet,
      enter = slideInVertically(initialOffsetY = { it }),
      exit = slideOutVertically(targetOffsetY = { it }),
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      val viewers =
        remember(activeStory.viewerEntries, activeStory.viewedByUids) {
          if (activeStory.viewerEntries.isNotEmpty()) {
            activeStory.viewerEntries.map { entry ->
              val parts = entry.split("::")
              if (parts.size >= 2) parts[1] else "Traveler ${parts[0].take(5)}"
            }.distinct()
          } else {
            activeStory.viewedByUids.map { "Traveler ${it.take(5)}" }
          }
        }
      val likers =
        remember(activeStory.likerEntries, activeStory.likedByUids) {
          if (activeStory.likerEntries.isNotEmpty()) {
            activeStory.likerEntries.map { entry ->
              val parts = entry.split("::")
              if (parts.size >= 2) parts[1] else "Traveler ${parts[0].take(5)}"
            }.distinct()
          } else {
            activeStory.likedByUids.map { "Traveler ${it.take(5)}" }
          }
        }
      val likerSet = remember(likers) { likers.map { it.lowercase() }.toSet() }

      Surface(
        color = TraomSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        border = BorderStroke(1.dp, TraomBorder),
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(max = 460.dp)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) {}
            .testTag("story_activity_sheet"),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
          Box(
            modifier =
              Modifier.align(Alignment.CenterHorizontally)
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(TraomTextSecondary.copy(alpha = 0.5f)),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.Visibility,
                  contentDescription = null,
                  tint = TraomGold,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "${viewers.size}",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = TraomTextPrimary,
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.Favorite,
                  contentDescription = null,
                  tint = Color(0xFFFF3040),
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "${likers.size}",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = TraomTextPrimary,
                )
              }
            }
            IconButton(
              onClick = { showViewersDialog = false },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close Story Activity",
                tint = TraomTextSecondary,
              )
            }
          }
          HorizontalDivider(color = TraomBorder)
          Spacer(modifier = Modifier.height(10.dp))

          Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            val parsedReactions = remember(activeStory.reactionEntries) { parseStoryReactions(activeStory.reactionEntries) }
            val parsedReplies = remember(activeStory.replyEntries) { parseStoryReplies(activeStory.replyEntries) }
            val mutualSet = remember(followerUids, followingUids) { followerUids.intersect(followingUids) }
            com.example.ui.components.StoryOwnerReactionsAndRepliesSection(
              reactions = parsedReactions,
              replies = parsedReplies,
              mutualFollowerUids = mutualSet,
              onOpenDirectChatWithUser =
                if (onOpenDirectChat != null) {
                  { uid, name ->
                    showViewersDialog = false
                    onClose()
                    onOpenDirectChat(uid, name)
                  }
                } else {
                  null
                },
            )
            Text(
              text = "Viewers",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = TraomGold,
            )
            if (viewers.isEmpty() && likers.isEmpty()) {
              Text(
                text = "No viewers yet. Anyone who watches your story will appear here.",
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
                modifier = Modifier.padding(vertical = 8.dp),
              )
            } else {
              val combinedViewers =
                remember(viewers, likers) {
                  (viewers + likers).distinctBy { it.lowercase() }
                }
              combinedViewers.forEach { personName ->
                val personLiked = personName.lowercase() in likerSet
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                  ) {
                    TraomAvatarBadge(initials = personName.take(2), size = 38.dp, highlighted = personLiked)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                      text = personName,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                      color = TraomTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (personLiked) {
                    Icon(
                      imageVector = Icons.Filled.Favorite,
                      contentDescription = "Liked story",
                      tint = Color(0xFFFF3040),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun InstagramStoryBottomAction(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  tint: Color,
  contentDescription: String,
  testTag: String,
  onClick: () -> Unit,
  iconScale: Float = 1f,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 4.dp)
        .testTag(testTag),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = Modifier.size(24.dp).scale(iconScale),
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
      color = Color.White.copy(alpha = 0.9f),
      maxLines = 1,
      softWrap = false,
    )
  }
}

@Composable
private fun StoryTextureVideoPlayer(
  storyId: String,
  videoUri: Uri,
  isPaused: Boolean,
  isMuted: Boolean,
  modifier: Modifier = Modifier,
  trimStartMs: Long = 0L,
  trimEndMs: Long = 0L,
) {
  val context = LocalContext.current
  val isActivityForeground by StoryAudioLifecycleCoordinator.isAppForegroundFlow.collectAsStateWithLifecycle()
  val latestPaused by rememberUpdatedState(isPaused)
  val latestMuted by rememberUpdatedState(isMuted)
  val latestTrimStartMs by rememberUpdatedState(trimStartMs)
  val latestTrimEndMs by rememberUpdatedState(trimEndMs)
  val disposedFlag = remember(storyId, videoUri) { AtomicBoolean(false) }
  var playerState by remember(storyId, videoUri) { mutableStateOf<MediaPlayer?>(null) }
  var isPrepared by remember(storyId, videoUri) { mutableStateOf(false) }
  var activeSurface by remember(storyId, videoUri) { mutableStateOf<Surface?>(null) }
  var textureViewRef by remember(storyId, videoUri) { mutableStateOf<TextureView?>(null) }
  var videoWidth by remember(storyId, videoUri) { mutableIntStateOf(0) }
  var videoHeight by remember(storyId, videoUri) { mutableIntStateOf(0) }

  fun applyCenterCropTransform(view: TextureView?, vw: Int, vh: Int) {
    if (view == null || vw <= 0 || vh <= 0) return
    val viewW = view.width.toFloat()
    val viewH = view.height.toFloat()
    if (viewW <= 0f || viewH <= 0f) return
    val videoAspect = vw.toFloat() / vh.toFloat()
    val viewAspect = viewW / viewH
    // Fit-center preserves full video framing without unwanted automatic zoom/crop
    val scaleX: Float
    val scaleY: Float
    if (videoAspect > viewAspect) {
      scaleX = 1f
      scaleY = viewAspect / videoAspect
    } else {
      scaleX = videoAspect / viewAspect
      scaleY = 1f
    }
    val matrix = Matrix().apply {
      setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
    }
    view.setTransform(matrix)
  }

  DisposableEffect(storyId, videoUri) {
    disposedFlag.set(false)
    onDispose {
      disposedFlag.set(true)
      isPrepared = false
      val mp = playerState
      playerState = null
      StoryAudioLifecycleCoordinator.releasePlayerAsync(context, mp)
      runCatching { activeSurface?.release() }
      activeSurface = null
      textureViewRef = null
    }
  }

  LaunchedEffect(storyId, videoUri) {
    isPrepared = false
    val appCtx = context.applicationContext ?: context
    val mp =
      withContext(Dispatchers.IO) {
        if (disposedFlag.get()) return@withContext null
        runCatching {
          MediaPlayer().apply {
            setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                .build()
            )
            setDataSource(appCtx, videoUri)
            isLooping = true
            setOnVideoSizeChangedListener { _, w, h ->
              videoWidth = w
              videoHeight = h
              applyCenterCropTransform(textureViewRef, w, h)
            }
            setOnPreparedListener { preparedMp ->
              if (disposedFlag.get()) {
                StoryAudioLifecycleCoordinator.releasePlayerAsync(appCtx, preparedMp)
                return@setOnPreparedListener
              }
              videoWidth = preparedMp.videoWidth
              videoHeight = preparedMp.videoHeight
              applyCenterCropTransform(textureViewRef, preparedMp.videoWidth, preparedMp.videoHeight)
              isPrepared = true
              val vol = if (latestMuted) 0f else 1f
              runCatching { preparedMp.setVolume(vol, vol) }
              if (latestTrimStartMs > 0L) {
                runCatching { preparedMp.seekTo(latestTrimStartMs.toInt()) }
              }
              if (!latestPaused && StoryAudioLifecycleCoordinator.isAppInForeground) {
                runCatching { preparedMp.start() }
              }
            }
            setOnErrorListener { _, _, _ -> true }
            prepareAsync()
          }
        }.getOrNull()
      }

    if (disposedFlag.get()) {
      StoryAudioLifecycleCoordinator.releasePlayerAsync(appCtx, mp)
      return@LaunchedEffect
    }
    if (mp != null) {
      StoryAudioLifecycleCoordinator.registerPlayer(mp)
      activeSurface?.let { surface ->
        if (surface.isValid) {
          runCatching { mp.setSurface(surface) }
        }
      }
      playerState = mp
    }
  }

  LaunchedEffect(playerState, isPrepared, isPaused, isMuted, isActivityForeground) {
    val mp = playerState ?: return@LaunchedEffect
    if (!isPrepared) return@LaunchedEffect
    val vol = if (isMuted) 0f else 1f
    runCatching { mp.setVolume(vol, vol) }
    runCatching {
      if (isPaused || !isActivityForeground) {
        if (mp.isPlaying) mp.pause()
      } else {
        if (!mp.isPlaying) mp.start()
      }
    }
  }

  // Seek immediately when user adjusts trim start handle & loop strictly within [trimStartMs, trimEndMs]
  LaunchedEffect(playerState, isPrepared, trimStartMs, trimEndMs) {
    val mp = playerState ?: return@LaunchedEffect
    if (!isPrepared) return@LaunchedEffect
    if (trimStartMs > 0L || trimEndMs > 0L) {
      val currentPos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
      if (currentPos < trimStartMs || (trimEndMs > trimStartMs && currentPos >= trimEndMs)) {
        runCatching { mp.seekTo(trimStartMs.toInt()) }
      }
      if (trimEndMs > trimStartMs) {
        while (true) {
          kotlinx.coroutines.delay(150L)
          val active = playerState ?: break
          val pos = runCatching { active.currentPosition.toLong() }.getOrDefault(0L)
          if (pos >= latestTrimEndMs || pos < latestTrimStartMs - 250L) {
            runCatching { active.seekTo(latestTrimStartMs.toInt()) }
          }
        }
      }
    }
  }

  AndroidView(
    factory = { ctx ->
      TextureView(ctx).apply {
        textureViewRef = this
        surfaceTextureListener =
          object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
              if (disposedFlag.get()) return
              val surface = Surface(st)
              activeSurface = surface
              runCatching { playerState?.setSurface(surface) }
              applyCenterCropTransform(this@apply, videoWidth, videoHeight)
            }

            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
              applyCenterCropTransform(this@apply, videoWidth, videoHeight)
            }

            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
              runCatching { playerState?.setSurface(null) }
              runCatching { activeSurface?.release() }
              activeSurface = null
              return true
            }

            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
          }
      }
    },
    modifier = modifier,
  )
}

