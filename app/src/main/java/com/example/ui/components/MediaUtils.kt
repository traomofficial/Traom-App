package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.util.Locale
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.tasks.await

data class ParsedUpiQr(
  val upiId: String,
  val merchantName: String,
  val amountText: String,
  val note: String,
  val rawQrUri: String = "",
)

private object Base64BitmapCache {
  // Bound cache by decoded KiB (48 MiB) so Full-HD 1920px story images don't exhaust heap.
  val cache =
    object : LruCache<String, ImageBitmap>(48 * 1024) {
      override fun sizeOf(key: String, value: ImageBitmap): Int =
        ((value.width.toLong() * value.height.toLong() * 4L) / 1024L)
          .toInt()
          .coerceAtLeast(1)
    }
}

private object DrawableBitmapCache {
  val cache = LruCache<String, ImageBitmap>(32)
}

private fun decodeSampledResourceBitmap(
  context: Context,
  @DrawableRes resId: Int,
  targetMaxDimPx: Int,
): ImageBitmap? =
  runCatching {
    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(context.resources, resId, boundsOpts)
    val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
    var sampleSize = 1
    while (maxDim / (sampleSize * 2) >= targetMaxDimPx) {
      sampleSize *= 2
    }
    val decodeOpts =
      BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
    val bmp = BitmapFactory.decodeResource(context.resources, resId, decodeOpts) ?: return@runCatching null
    bmp.asImageBitmap()
  }.getOrNull()

suspend fun prewarmCoreDrawables(
  context: Context,
  drawableResDims: List<Pair<Int, Int>>,
) {
  withContext(Dispatchers.IO) {
    drawableResDims.forEach { (resId, maxDim) ->
      val key = "${resId}_$maxDim"
      if (DrawableBitmapCache.cache.get(key) == null) {
        decodeSampledResourceBitmap(context, resId, maxDim)?.let { img ->
          DrawableBitmapCache.cache.put(key, img)
        }
      }
    }
  }
}

@Composable
fun rememberSampledDrawableBitmap(
  @DrawableRes resId: Int,
  targetMaxDimPx: Int = 640,
): ImageBitmap? {
  val context = LocalContext.current
  val key = remember(resId, targetMaxDimPx) { "${resId}_$targetMaxDimPx" }
  val cached = remember(key) { DrawableBitmapCache.cache.get(key) }
  if (cached != null) return cached
  val decoded by
    produceState<ImageBitmap?>(initialValue = null, key1 = key) {
      value =
        withContext(Dispatchers.IO) {
          DrawableBitmapCache.cache.get(key)
            ?: decodeSampledResourceBitmap(context, resId, targetMaxDimPx)?.also { img ->
              DrawableBitmapCache.cache.put(key, img)
            }
        }
    }
  return decoded
}

private fun base64FingerprintKey(base64: String, targetMaxDimPx: Int): String {
  val len = base64.length
  val head = base64.take(16)
  val mid = if (len > 32) base64.substring(len / 2 - 4, len / 2 + 4) else ""
  val tail = if (len > 16) base64.takeLast(16) else ""
  return "${len}_${head}_${mid}_${tail}_$targetMaxDimPx"
}

@Composable
fun rememberBase64ImageBitmap(
  base64: String?,
  targetMaxDimPx: Int = 512,
): ImageBitmap? {
  if (base64.isNullOrBlank()) return null
  val key = remember(base64, targetMaxDimPx) { base64FingerprintKey(base64, targetMaxDimPx) }
  val cached = remember(key) { Base64BitmapCache.cache.get(key) }
  if (cached != null) return cached
  val decoded by
    produceState<ImageBitmap?>(initialValue = null, key1 = key) {
      value =
        withContext(Dispatchers.Default) {
          Base64BitmapCache.cache.get(key)
            ?: runCatching {
              val bytes = Base64.decode(base64, Base64.DEFAULT)
              val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
              BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
              val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
              var sampleSize = 1
              while (maxDim / (sampleSize * 2) >= targetMaxDimPx) {
                sampleSize *= 2
              }
              val decodeOpts =
                BitmapFactory.Options().apply {
                  inSampleSize = sampleSize
                  inPreferredConfig = Bitmap.Config.ARGB_8888
                }
              val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return@runCatching null
              val img = bmp.asImageBitmap()
              Base64BitmapCache.cache.put(key, img)
              img
            }.getOrNull()
        }
    }
  return decoded
}

fun bitmapToBase64(
  bitmap: Bitmap,
  maxDimension: Int = 720,
  quality: Int = 76,
  maxBase64Chars: Int = 65_000,
): String {
  val maxRawBytes = (((maxBase64Chars / 4) * 3) - 3).coerceAtLeast(16_000)
  var targetMaxDim = maxDimension
  var scaled = scaleBitmapDown(bitmap, targetMaxDim)
  var currentQuality = quality.coerceIn(48, 100)
  var bytes = ByteArray(0)
  val minFallbackDim = if (maxDimension >= 1600) 1080 else 320
  while (true) {
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, currentQuality, out)
    bytes = out.toByteArray()
    if (bytes.size <= maxRawBytes) {
      break
    }
    if (currentQuality >= 74) {
      currentQuality -= 4
    } else if (currentQuality >= 56) {
      currentQuality -= 6
    } else if (targetMaxDim > minFallbackDim) {
      targetMaxDim = ((targetMaxDim * 85) / 100).coerceAtLeast(minFallbackDim)
      scaled = scaleBitmapDown(bitmap, targetMaxDim)
      currentQuality = quality.coerceAtMost(88)
    } else if (targetMaxDim > 320) {
      targetMaxDim = ((targetMaxDim * 3) / 4).coerceAtLeast(320)
      scaled = scaleBitmapDown(bitmap, targetMaxDim)
      currentQuality = quality.coerceAtMost(80)
    } else {
      break
    }
  }
  return Base64.encodeToString(bytes, Base64.NO_WRAP)
}

fun uriToBase64(
  context: Context,
  uri: Uri,
  maxDimension: Int = 720,
  quality: Int = 76,
  maxBase64Chars: Int = 65_000,
): String? =
  runCatching {
    val bmp = decodeBitmapFromUri(context, uri, targetMaxDim = max(maxDimension, 720)) ?: return null
    bitmapToBase64(bmp, maxDimension, quality, maxBase64Chars)
  }.getOrNull()

fun decodeBitmapFromUri(context: Context, uri: Uri, targetMaxDim: Int = 1920): Bitmap? =
  runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val source = ImageDecoder.createSource(context.contentResolver, uri)
      ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val maxSide = max(info.size.width, info.size.height)
        if (maxSide > targetMaxDim) {
          val scale = targetMaxDim.toFloat() / maxSide.toFloat()
          decoder.setTargetSize(
            (info.size.width * scale).toInt().coerceAtLeast(1),
            (info.size.height * scale).toInt().coerceAtLeast(1),
          )
        }
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
      }
    } else {
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOpts)
      }
      val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
      var sampleSize = 1
      if (maxDim > 0) {
        while (maxDim / (sampleSize * 2) >= targetMaxDim) {
          sampleSize *= 2
        }
      }
      val decodeOpts =
        BitmapFactory.Options().apply {
          inSampleSize = sampleSize
          inPreferredConfig = Bitmap.Config.ARGB_8888
        }
      val rawBmp =
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@runCatching null

      val orientation =
        context.contentResolver.openInputStream(uri)?.use { exifStream ->
          ExifInterface(exifStream).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
          )
        } ?: ExifInterface.ORIENTATION_NORMAL

      val matrix = Matrix()
      when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
          matrix.postRotate(90f)
          matrix.preScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
          matrix.postRotate(270f)
          matrix.preScale(-1f, 1f)
        }
      }
      val oriented =
        if (!matrix.isIdentity) {
          Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, true)
        } else {
          rawBmp
        }
      scaleBitmapDown(oriented, targetMaxDim)
    }
  }.getOrNull()

private fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
  val width = bitmap.width
  val height = bitmap.height
  val maxSide = max(width, height)
  if (maxSide <= maxDimension || width <= 0 || height <= 0) return bitmap
  val ratio = maxDimension.toFloat() / maxSide.toFloat()
  val targetW = (width * ratio).toInt().coerceAtLeast(1)
  val targetH = (height * ratio).toInt().coerceAtLeast(1)
  return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
}

private val UPI_VPA_REGEX = Regex("^[a-zA-Z0-9._\\-]{2,80}@[a-zA-Z0-9._\\-]{2,40}$")
private val EMBEDDED_UPI_LINK_REGEX =
  Regex("(?:upi|phonepe|tez|gpay|paytmmp|paytm|bhim|credpay)://[^\\s\"'<>]+", RegexOption.IGNORE_CASE)

private fun decodeQueryComponent(raw: String): String =
  runCatching { URLDecoder.decode(raw, "UTF-8") }
    .getOrElse { raw.replace("%20", " ").replace("+", " ") }
    .trim()

private fun parseCaseInsensitiveQueryParams(uriText: String): Map<String, String> {
  val queryIdx = uriText.indexOf('?')
  if (queryIdx < 0 || queryIdx >= uriText.length - 1) return emptyMap()
  val queryPart = uriText.substring(queryIdx + 1).substringBefore('#')
  val out = LinkedHashMap<String, String>()
  queryPart.split('&').forEach { pair ->
    if (pair.isBlank()) return@forEach
    val eqIdx = pair.indexOf('=')
    if (eqIdx <= 0) return@forEach
    val key = pair.substring(0, eqIdx).trim().lowercase(Locale.US)
    val value = decodeQueryComponent(pair.substring(eqIdx + 1))
    if (key.isNotBlank() && value.isNotBlank() && !out.containsKey(key)) {
      out[key] = value
    }
  }
  return out
}

private fun parseEmvTlvMap(payload: String): Map<String, String> {
  val map = LinkedHashMap<String, String>()
  var i = 0
  while (i + 4 <= payload.length) {
    val tag = payload.substring(i, i + 2)
    val len = payload.substring(i + 2, i + 4).toIntOrNull() ?: break
    if (len < 0 || i + 4 + len > payload.length) break
    val value = payload.substring(i + 4, i + 4 + len)
    map[tag] = value
    i += 4 + len
  }
  return map
}

private fun parseBharatQrEmv(rawText: String): ParsedUpiQr? {
  if (!rawText.startsWith("000201")) return null
  val topTlv = parseEmvTlvMap(rawText)
  var upiVpa = ""
  // UPI Merchant Account Information typically sits in tags 26, 27, or 28 (sub-tag 01 or 02)
  for (tag in listOf("26", "27", "28", "29", "30", "31")) {
    val nested = topTlv[tag] ?: continue
    val subTlv = parseEmvTlvMap(nested)
    val candidate =
      subTlv.values.firstOrNull { value -> UPI_VPA_REGEX.matches(value.trim()) }?.trim().orEmpty()
    if (candidate.isNotBlank()) {
      upiVpa = candidate
      break
    }
  }
  if (upiVpa.isBlank()) return null
  val merchantName =
    topTlv["59"]?.trim().orEmpty().ifBlank {
      upiVpa.substringBefore("@").replaceFirstChar { it.uppercase() }
    }
  val amount = topTlv["54"]?.trim()?.filter { it.isDigit() || it == '.' }.orEmpty()
  val additionalData = topTlv["62"]?.let { parseEmvTlvMap(it) }.orEmpty()
  val note = additionalData["08"]?.trim().orEmpty().ifBlank { additionalData["05"]?.trim().orEmpty() }
  return ParsedUpiQr(
    upiId = upiVpa,
    merchantName = merchantName,
    amountText = amount,
    note = note,
    rawQrUri = rawText,
  )
}

fun parseUpiQrUri(rawText: String): ParsedUpiQr? {
  val trimmed = rawText.trim()
  if (trimmed.isBlank()) return null

  // 1. Direct or embedded UPI / PhonePe / GPay / Paytm / BHIM payment URI (case-insensitive)
  val candidateLink =
    when {
      trimmed.contains("://") && trimmed.contains("pa=", ignoreCase = true) -> trimmed
      else -> EMBEDDED_UPI_LINK_REGEX.find(trimmed)?.value
    }
  if (!candidateLink.isNullOrBlank()) {
    val params = parseCaseInsensitiveQueryParams(candidateLink)
    val pa = params["pa"].orEmpty().trim()
    if (pa.isNotBlank() && pa.contains("@")) {
      val pn = params["pn"].orEmpty().trim()
      val am = params["am"].orEmpty().filter { it.isDigit() || it == '.' }
      val tn = params["tn"].orEmpty().trim()
      return ParsedUpiQr(
        upiId = pa,
        merchantName = pn.ifBlank { pa.substringBefore("@").replaceFirstChar { it.uppercase() } },
        amountText = am,
        note = tn,
        rawQrUri = candidateLink,
      )
    }
  }

  // 2. BharatQR / EMVCo Merchant QR (000201...) used on many PhonePe/Paytm/Bank standees
  parseBharatQrEmv(trimmed)?.let { return it }

  // 3. Plain UPI ID (e.g., 9876543210@ybl, merchant@okicici)
  if (UPI_VPA_REGEX.matches(trimmed)) {
    return ParsedUpiQr(
      upiId = trimmed,
      merchantName = trimmed.substringBefore("@").replaceFirstChar { it.uppercase() },
      amountText = "",
      note = "",
      rawQrUri = "",
    )
  }

  // 4. Plain text containing a UPI VPA token (e.g., "UPI ID: shop@ybl")
  val embeddedVpa =
    Regex("\\b[a-zA-Z0-9._\\-]{2,80}@[a-zA-Z]{2,20}[a-zA-Z0-9._\\-]{0,20}\\b")
      .find(trimmed)
      ?.value
      ?.trim()
  if (!embeddedVpa.isNullOrBlank() && !embeddedVpa.contains(".com", ignoreCase = true) && !embeddedVpa.contains(".in", ignoreCase = true)) {
    return ParsedUpiQr(
      upiId = embeddedVpa,
      merchantName = embeddedVpa.substringBefore("@").replaceFirstChar { it.uppercase() },
      amountText = "",
      note = "",
      rawQrUri = "",
    )
  }

  return null
}

private val QR_ZXING_HINTS: Map<DecodeHintType, Any> =
  mapOf(
    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
    DecodeHintType.TRY_HARDER to true,
    DecodeHintType.CHARACTER_SET to "UTF-8",
  )

internal fun decodeQrFromLuminanceSource(source: LuminanceSource): String? {
  val reader = MultiFormatReader().apply { setHints(QR_ZXING_HINTS) }
  val candidates =
    listOf(
      { BinaryBitmap(HybridBinarizer(source)) },
      { BinaryBitmap(GlobalHistogramBinarizer(source)) },
      { BinaryBitmap(HybridBinarizer(source.invert())) },
      { BinaryBitmap(GlobalHistogramBinarizer(source.invert())) },
    )
  for (bitmapFactory in candidates) {
    val decoded =
      runCatching { reader.decodeWithState(bitmapFactory()).text }
        .getOrNull()
        ?.trim()
    reader.reset()
    if (!decoded.isNullOrBlank()) return decoded
  }
  return null
}

private fun decodeQrFromBitmapMultiPass(bitmap: Bitmap): String? {
  val attemptBitmaps = buildList {
    add(scaleBitmapDown(bitmap, 1400))
    // PhonePe / GPay screenshots place the QR square centrally inside tall portrait layouts
    if (bitmap.height > bitmap.width * 1.15f) {
      val cropSide = min(bitmap.width, (bitmap.height * 0.65f).toInt()).coerceAtLeast(1)
      val left = ((bitmap.width - cropSide) / 2).coerceAtLeast(0)
      val top = ((bitmap.height - cropSide) / 2).coerceAtLeast(0)
      runCatching { Bitmap.createBitmap(bitmap, left, top, cropSide, cropSide) }
        .getOrNull()
        ?.let { add(scaleBitmapDown(it, 1000)) }
    }
    add(scaleBitmapDown(bitmap, 720))
  }
  for (candidate in attemptBitmaps) {
    val w = candidate.width
    val h = candidate.height
    if (w <= 0 || h <= 0) continue
    val pixels = IntArray(w * h)
    candidate.getPixels(pixels, 0, w, 0, 0, w, h)
    val text = decodeQrFromLuminanceSource(RGBLuminanceSource(w, h, pixels))
    if (!text.isNullOrBlank()) return text
  }
  return null
}

suspend fun decodeQrFromUriSuspend(context: Context, uri: Uri): String? =
  withContext(Dispatchers.IO) {
    val options =
      BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()
    val scanner = BarcodeScanning.getClient(options)
    try {
      // 1. Primary: Google ML Kit Barcode Scanning (handles PhonePe/GPay logos, dark mode, tall screenshots)
      val fromFile =
        runCatching {
          val image = InputImage.fromFilePath(context, uri)
          scanner.process(image).await().firstNotNullOfOrNull { it.rawValue?.trim()?.takeIf(String::isNotBlank) }
        }.getOrNull()
      if (!fromFile.isNullOrBlank()) return@withContext fromFile

      val bmp = decodeBitmapFromUri(context, uri, targetMaxDim = 1800) ?: return@withContext null
      val fromBmp =
        runCatching {
          val image = InputImage.fromBitmap(bmp, 0)
          scanner.process(image).await().firstNotNullOfOrNull { it.rawValue?.trim()?.takeIf(String::isNotBlank) }
        }.getOrNull()
      if (!fromBmp.isNullOrBlank()) return@withContext fromBmp

      // 2. Fallback: Multi-pass ZXing (full + center-cropped + inverted + TRY_HARDER)
      decodeQrFromBitmapMultiPass(bmp)
    } finally {
      runCatching { scanner.close() }
    }
  }

fun decodeQrFromUri(context: Context, uri: Uri): String? =
  runCatching {
    val bmp = decodeBitmapFromUri(context, uri, targetMaxDim = 1600) ?: return null
    decodeQrFromBitmapMultiPass(bmp)
  }.getOrNull()

const val TRAOM_WEBSITE_URL = "https://traom.in"
const val TRAOM_DEEP_LINK_BASE = "https://traom.in/join"

fun buildTripInviteDeepLink(inviteCode: String): String {
  val clean = inviteCode.trim().uppercase()
  return "$TRAOM_DEEP_LINK_BASE?code=$clean"
}

fun parseInviteCodeFromDeepLinkString(rawUri: String?): String? {
  val trimmed = rawUri?.trim().orEmpty()
  if (trimmed.isEmpty()) return null
  val lower = trimmed.lowercase()
  val isSupportedScheme =
    lower.startsWith("traom://join") ||
      lower.startsWith("https://traom.in/join") ||
      lower.startsWith("http://traom.in/join") ||
      lower.startsWith("https://www.traom.in/join") ||
      lower.startsWith("http://www.traom.in/join") ||
      lower.startsWith("https://traom.app/join") ||
      lower.startsWith("http://traom.app/join")
  if (!isSupportedScheme) return null

  val queryCode =
    Regex("""(?:[?&])code=([A-Za-z0-9]{4,16})""", RegexOption.IGNORE_CASE)
      .find(trimmed)
      ?.groupValues
      ?.getOrNull(1)
  if (!queryCode.isNullOrBlank()) return queryCode.uppercase()

  val pathCode =
    Regex("""/join/([A-Za-z0-9]{4,16})(?:[/?#]|$)""", RegexOption.IGNORE_CASE)
      .find(trimmed)
      ?.groupValues
      ?.getOrNull(1)
  if (!pathCode.isNullOrBlank()) return pathCode.uppercase()

  val customHostPathCode =
    Regex("""^traom://join/([A-Za-z0-9]{4,16})(?:[/?#]|$)""", RegexOption.IGNORE_CASE)
      .find(trimmed)
      ?.groupValues
      ?.getOrNull(1)
  return customHostPathCode?.uppercase()
}

fun shareTripInvite(
  context: Context,
  tripName: String,
  destination: String,
  inviteCode: String,
) {
  val cleanCode = inviteCode.trim().uppercase()
  val directLink = buildTripInviteDeepLink(cleanCode)
  val message =
    buildString {
      append("Join my group trip on TRAOM!\n\n")
      append("Trip: $tripName\n")
      append("Destination: $destination\n")
      append("Tap to Join: $directLink\n")
      append("Invite Code: $cleanCode\n\n")
      append("Or open TRAOM -> Trips -> Join Code and enter $cleanCode.")
    }
  val intent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "Join $tripName on TRAOM")
      putExtra(Intent.EXTRA_TEXT, message)
    }
  runCatching {
    context.startActivity(Intent.createChooser(intent, "Invite Crew via"))
  }
}

fun openInGoogleMaps(
  context: Context,
  latitude: Double,
  longitude: Double,
  label: String,
) {
  val encodedLabel = Uri.encode(label.ifBlank { "Traveler Location" })
  val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
  val mapsIntent =
    Intent(Intent.ACTION_VIEW, geoUri).apply {
      setPackage("com.google.android.apps.maps")
    }
  if (mapsIntent.resolveActivity(context.packageManager) != null) {
    runCatching { context.startActivity(mapsIntent) }
    return
  }
  val genericGeo = Intent(Intent.ACTION_VIEW, geoUri)
  if (genericGeo.resolveActivity(context.packageManager) != null) {
    runCatching { context.startActivity(genericGeo) }
    return
  }
  val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
  runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
}

fun haversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
  val r = 6371.0
  val dLat = Math.toRadians(lat2 - lat1)
  val dLon = Math.toRadians(lon2 - lon1)
  val a =
    sin(dLat / 2).pow(2) +
      cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
  val c = 2 * atan2(sqrt(a), sqrt(1 - a))
  return r * c
}

fun formatDistanceLabel(km: Double): String {
  return if (km < 1.0) {
    "${(km * 1000).toInt().coerceAtLeast(1)} m away"
  } else {
    String.format(Locale.US, "%.1f km away", km)
  }
}

data class PreparedStoryVideo(
  val thumbnailBase64: String,
  val videoBase64: String,
  val localVideoUri: String,
)

fun createTempStoryPhotoUri(context: Context): Uri {
  val captureDir = File(context.cacheDir, "story_captures").apply { mkdirs() }
  val photoFile = File(captureDir, "story_photo_${UUID.randomUUID().toString().take(12)}.jpg")
  return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
}

fun deleteTempCaptureUri(context: Context, uri: Uri?) {
  if (uri == null) return
  runCatching { context.contentResolver.delete(uri, null, null) }
}

fun createTempStoryVideoUri(context: Context): Uri {
  val captureDir = File(context.cacheDir, "story_captures").apply { mkdirs() }
  val videoFile = File(captureDir, "story_vid_${UUID.randomUUID().toString().take(12)}.mp4")
  return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", videoFile)
}

fun isVideoUri(context: Context, uri: Uri): Boolean {
  val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.US)
  if (mime.startsWith("video/")) return true
  val path = uri.toString().lowercase(Locale.US)
  return path.endsWith(".mp4") || path.endsWith(".mov") || path.endsWith(".mkv") || path.endsWith(".webm")
}

fun extractVideoThumbnailBase64(context: Context, uri: Uri): String? =
  runCatching {
    val retriever = MediaMetadataRetriever()
    try {
      retriever.setDataSource(context, uri)
      val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        ?: retriever.getFrameAtTime(0L)
      frame?.let { bitmapToBase64(it, maxDimension = 720, quality = 74, maxBase64Chars = 90_000) }
    } finally {
      runCatching { retriever.release() }
    }
  }.getOrNull()

fun prepareStoryVideo(context: Context, uri: Uri): PreparedStoryVideo? =
  runCatching {
    val videosDir = File(context.filesDir, "story_videos").apply { mkdirs() }
    val destFile = File(videosDir, "story_${UUID.randomUUID().toString().take(12)}.mp4")
    context.contentResolver.openInputStream(uri)?.use { input ->
      FileOutputStream(destFile).use { output ->
        input.copyTo(output)
      }
    } ?: return null

    val localUri = Uri.fromFile(destFile).toString()
    val thumbnail = extractVideoThumbnailBase64(context, Uri.fromFile(destFile)).orEmpty()
    // Share compact video clips cross-device via Firestore base64 when safely under 600KB encoded limit
    val encodedVideo =
      if (destFile.length() in 1L..420_000L) {
        Base64.encodeToString(destFile.readBytes(), Base64.NO_WRAP).take(595_000)
      } else {
        ""
      }
    PreparedStoryVideo(
      thumbnailBase64 = thumbnail,
      videoBase64 = encodedVideo,
      localVideoUri = localUri,
    )
  }.getOrNull()

const val STORY_VIDEO_MAX_STORAGE_BYTES = 25L * 1024L * 1024L
const val STORY_VIDEO_MAX_CHUNK_FALLBACK_BYTES = 4_500_000L
private const val STORY_VIDEO_RAW_CHUNK_BYTES = 330_000 // ~440 KB Base64 (< 550 KB rule cap)

fun encodeVideoFileToChunks(file: File): List<String> {
  if (!file.exists() || file.length() !in 1L..STORY_VIDEO_MAX_CHUNK_FALLBACK_BYTES) return emptyList()
  return runCatching {
    val allBytes = file.readBytes()
    val chunks = mutableListOf<String>()
    var offset = 0
    while (offset < allBytes.size && chunks.size < 18) {
      val end = minOf(offset + STORY_VIDEO_RAW_CHUNK_BYTES, allBytes.size)
      val slice = allBytes.copyOfRange(offset, end)
      chunks += Base64.encodeToString(slice, Base64.NO_WRAP)
      offset = end
    }
    chunks
  }.getOrDefault(emptyList())
}

fun decodeVideoChunksToTempFile(context: Context, storyId: String, chunks: List<String>): Uri? {
  if (chunks.isEmpty()) return null
  return runCatching {
    val playDir = File(context.cacheDir, "story_play").apply { mkdirs() }
    val safeId = storyId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "clip" }
    val file = File(playDir, "${safeId}_cloud.mp4")
    if (!file.exists() || file.length() == 0L) {
      FileOutputStream(file).use { out ->
        chunks.forEach { chunkB64 ->
          if (chunkB64.isNotBlank()) {
            out.write(Base64.decode(chunkB64, Base64.DEFAULT))
          }
        }
      }
    }
    if (file.exists() && file.length() > 0L) Uri.fromFile(file) else null
  }.getOrNull()
}

fun downloadRemoteVideoToTempFile(context: Context, storyId: String, videoUrl: String): Uri? {
  val cleanUrl = videoUrl.trim()
  if (!cleanUrl.startsWith("https://")) return null
  return runCatching {
    val playDir = File(context.cacheDir, "story_play").apply { mkdirs() }
    val safeId = storyId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "clip" }
    val file = File(playDir, "${safeId}_hd.mp4")
    if (file.exists() && file.length() > 1024L) return@runCatching Uri.fromFile(file)
    val tempFile = File(playDir, "${safeId}_hd.tmp")
    val conn =
      (java.net.URL(cleanUrl).openConnection() as java.net.HttpURLConnection).apply {
        instanceFollowRedirects = true
        connectTimeout = 8_000
        readTimeout = 15_000
      }
    try {
      if (conn.responseCode !in 200..299) return@runCatching null
      conn.inputStream.use { input ->
        FileOutputStream(tempFile).use { output ->
          input.copyTo(output)
        }
      }
      if (tempFile.exists() && tempFile.length() > 0L) {
        tempFile.renameTo(file)
        Uri.fromFile(file)
      } else {
        null
      }
    } finally {
      conn.disconnect()
      if (tempFile.exists()) runCatching { tempFile.delete() }
    }
  }.getOrNull()
}

fun decodeVideoBase64ToTempFile(context: Context, storyId: String, videoBase64: String): Uri? {
  if (videoBase64.isBlank()) return null
  return runCatching {
    val playDir = File(context.cacheDir, "story_play").apply { mkdirs() }
    val safeId = storyId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "clip" }
    val file = File(playDir, "$safeId.mp4")
    if (!file.exists() || file.length() == 0L) {
      val bytes = Base64.decode(videoBase64, Base64.DEFAULT)
      FileOutputStream(file).use { it.write(bytes) }
    }
    Uri.fromFile(file)
  }.getOrNull()
}

fun persistAudioReadPermission(context: Context, uri: Uri) {
  runCatching {
    context.contentResolver.takePersistableUriPermission(
      uri,
      Intent.FLAG_GRANT_READ_URI_PERMISSION,
    )
  }
}

fun resolveAudioDisplayName(context: Context, uri: Uri): String =
  runCatching {
    var name: String? = null
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0) name = cursor.getString(idx)
      }
    }
    name?.substringBeforeLast('.')?.trim()?.take(60)?.ifBlank { null } ?: "My Story Audio"
  }.getOrDefault("My Story Audio")

fun resolveAudioDurationMs(context: Context, uri: Uri): Long =
  runCatching {
    val retriever = MediaMetadataRetriever()
    try {
      retriever.setDataSource(context, uri)
      val raw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
      raw?.toLongOrNull()?.takeIf { it > 0L } ?: 30_000L
    } finally {
      runCatching { retriever.release() }
    }
  }.getOrDefault(30_000L)

