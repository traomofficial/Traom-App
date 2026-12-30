package com.example.util

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.util.Base64
import com.example.ui.components.PreparedStoryVideo
import com.example.ui.components.extractVideoThumbnailBase64
import java.io.File
import java.nio.ByteBuffer
import java.util.Locale
import java.util.UUID

const val STORY_VIDEO_TRIM_MIN_MS = 2_000L
const val STORY_VIDEO_TRIM_MAX_MS = 60_000L

data class VideoTrimBounds(
  val startMs: Long,
  val endMs: Long,
) {
  val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

/**
 * Clamps start and end trim timestamps safely inside [0, totalDurationMs] while enforcing
 * minimum and maximum story clip lengths.
 */
fun clampVideoTrimBounds(
  startMs: Long,
  endMs: Long,
  totalDurationMs: Long,
  minClipMs: Long = STORY_VIDEO_TRIM_MIN_MS,
  maxClipMs: Long = STORY_VIDEO_TRIM_MAX_MS,
): VideoTrimBounds {
  if (totalDurationMs <= 0L) return VideoTrimBounds(0L, 0L)
  val effectiveMin = minClipMs.coerceAtMost(totalDurationMs)
  val effectiveMax = maxClipMs.coerceAtLeast(effectiveMin).coerceAtMost(totalDurationMs)

  var safeStart = startMs.coerceIn(0L, (totalDurationMs - effectiveMin).coerceAtLeast(0L))
  var safeEnd = endMs.coerceIn(safeStart + effectiveMin, totalDurationMs)

  if (safeEnd - safeStart > effectiveMax) {
    safeEnd = (safeStart + effectiveMax).coerceAtMost(totalDurationMs)
  }
  if (safeEnd - safeStart < effectiveMin) {
    safeStart = (safeEnd - effectiveMin).coerceAtLeast(0L)
  }
  return VideoTrimBounds(startMs = safeStart, endMs = safeEnd)
}

fun isVideoTrimmed(
  startMs: Long,
  endMs: Long,
  totalDurationMs: Long,
): Boolean {
  if (totalDurationMs <= 0L) return false
  val bounds = clampVideoTrimBounds(startMs, endMs, totalDurationMs)
  return bounds.startMs > 300L || (totalDurationMs - bounds.endMs) > 300L
}

fun formatVideoTrimTime(ms: Long): String {
  val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
  val minutes = totalSeconds / 60L
  val seconds = totalSeconds % 60L
  return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

fun getVideoDurationMs(context: Context, uri: Uri): Long =
  runCatching {
    val retriever = MediaMetadataRetriever()
    try {
      retriever.setDataSource(context, uri)
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } finally {
      runCatching { retriever.release() }
    }
  }.getOrDefault(0L)

private fun getVideoRotationDegrees(context: Context, uri: Uri): Int =
  runCatching {
    val retriever = MediaMetadataRetriever()
    try {
      retriever.setDataSource(context, uri)
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
    } finally {
      runCatching { retriever.release() }
    }
  }.getOrDefault(0)

/**
 * Losslessly trims a story MP4 video to [startMs, endMs] using MediaExtractor + MediaMuxer
 * while preserving orientation metadata, video, and audio tracks.
 */
fun trimStoryVideo(
  context: Context,
  sourceUri: Uri,
  startMs: Long,
  endMs: Long,
): PreparedStoryVideo? =
  runCatching {
    val totalMs = getVideoDurationMs(context, sourceUri)
    val bounds =
      if (totalMs > 0L) {
        clampVideoTrimBounds(startMs, endMs, totalMs)
      } else {
        VideoTrimBounds(startMs.coerceAtLeast(0L), endMs.coerceAtLeast(startMs + 1_000L))
      }
    val startUs = bounds.startMs * 1_000L
    val endUs = bounds.endMs * 1_000L

    val videosDir = File(context.filesDir, "story_videos").apply { mkdirs() }
    val destFile = File(videosDir, "story_trim_${UUID.randomUUID().toString().take(12)}.mp4")

    val extractor = MediaExtractor()
    var muxer: MediaMuxer? = null
    var muxerStarted = false
    try {
      extractor.setDataSource(context, sourceUri, null)
      val trackCount = extractor.trackCount
      if (trackCount <= 0) return null

      muxer = MediaMuxer(destFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
      val rotation = getVideoRotationDegrees(context, sourceUri)
      if (rotation == 90 || rotation == 180 || rotation == 270) {
        muxer.setOrientationHint(rotation)
      }

      val indexMap = HashMap<Int, Int>()
      var maxBufferSize = 256 * 1024
      for (i in 0 until trackCount) {
        val format = extractor.getTrackFormat(i)
        val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
        if (mime.startsWith("video/") || mime.startsWith("audio/")) {
          extractor.selectTrack(i)
          val dstIndex = muxer.addTrack(format)
          indexMap[i] = dstIndex
          if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
            val size = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
            if (size > maxBufferSize) maxBufferSize = size
          }
        }
      }
      if (indexMap.isEmpty()) return null

      muxer.start()
      muxerStarted = true

      extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
      val buffer = ByteBuffer.allocate(maxBufferSize.coerceAtMost(4 * 1024 * 1024))
      val bufferInfo = MediaCodec.BufferInfo()
      val trackFirstPtsUs = HashMap<Int, Long>()
      var samplesWritten = 0

      while (true) {
        bufferInfo.offset = 0
        bufferInfo.size = extractor.readSampleData(buffer, 0)
        if (bufferInfo.size < 0) break

        val sampleTimeUs = extractor.sampleTime
        if (endUs > startUs && sampleTimeUs > endUs) break

        val srcTrackIndex = extractor.sampleTrackIndex
        val dstTrackIndex = indexMap[srcTrackIndex]
        if (dstTrackIndex != null && sampleTimeUs >= 0L) {
          val basePts = trackFirstPtsUs.getOrPut(srcTrackIndex) { sampleTimeUs }
          bufferInfo.presentationTimeUs = (sampleTimeUs - basePts).coerceAtLeast(0L)
          @Suppress("DEPRECATION")
          val sampleFlags = extractor.sampleFlags
          var codecFlags = 0
          if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
            codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
          }
          if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0) {
            codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
          }
          bufferInfo.flags = codecFlags
          muxer.writeSampleData(dstTrackIndex, buffer, bufferInfo)
          samplesWritten++
        }
        extractor.advance()
      }

      if (samplesWritten == 0) return null
    } finally {
      runCatching {
        if (muxerStarted) muxer?.stop()
      }
      runCatching { muxer?.release() }
      runCatching { extractor.release() }
    }

    if (!destFile.exists() || destFile.length() == 0L) return null

    val trimmedUri = Uri.fromFile(destFile)
    val thumbnail = extractVideoThumbnailBase64(context, trimmedUri).orEmpty()
    val encodedVideo =
      if (destFile.length() in 1L..420_000L) {
        Base64.encodeToString(destFile.readBytes(), Base64.NO_WRAP).take(595_000)
      } else {
        ""
      }
    PreparedStoryVideo(
      thumbnailBase64 = thumbnail,
      videoBase64 = encodedVideo,
      localVideoUri = trimmedUri.toString(),
    )
  }.getOrNull()
