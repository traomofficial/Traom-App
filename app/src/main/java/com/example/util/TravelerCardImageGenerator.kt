package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.UserProfile
import com.example.ui.screens.TravelerRankInfo
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders a high-resolution luxury Dark & Gold TRAOM Traveler Card PNG Bitmap (1080 x 1350)
 * suitable for sharing directly as a photo on WhatsApp, Instagram, Telegram, etc.
 */
fun renderTravelerCardBitmap(
  profile: UserProfile?,
  activePhotoBase64: String?,
  rank: TravelerRankInfo,
  tripsCount: Int,
  storiesCount: Int,
  savedCount: Int,
  estimatesCount: Int,
): Bitmap {
  val width = 1080
  val height = 1350
  val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bitmap)

  val gold = Color.parseColor("#E5C158")
  val goldBright = Color.parseColor("#F5D87A")
  val goldSoft = Color.parseColor("#2A2416")
  val bgTop = Color.parseColor("#131317")
  val bgBottom = Color.parseColor("#0A0A0C")
  val cardFill = Color.parseColor("#16161B")
  val elevatedFill = Color.parseColor("#1F1F26")
  val borderSubtle = Color.parseColor("#2E2C36")
  val textPrimary = Color.parseColor("#F7F5F0")
  val textSecondary = Color.parseColor("#A8A6B2")
  val verifiedGreen = Color.parseColor("#34D399")

  // 1. Full background dark gradient
  val bgPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(0f, 0f, 0f, height.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP)
    }
  canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

  // Subtle ambient gold radial glow behind avatar
  val glowPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader =
        RadialGradient(
          width / 2f,
          360f,
          440f,
          intArrayOf(Color.argb(58, 229, 193, 88), Color.argb(14, 229, 193, 88), Color.TRANSPARENT),
          floatArrayOf(0f, 0.55f, 1f),
          Shader.TileMode.CLAMP,
        )
    }
  canvas.drawRect(0f, 0f, width.toFloat(), 860f, glowPaint)

  // 2. Main Outer Luxury Card Frame
  val cardRect = RectF(54f, 54f, width - 54f, height - 54f)
  val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardFill }
  canvas.drawRoundRect(cardRect, 54f, 54f, cardFillPaint)

  val cardBorderPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 3.5f
      shader =
        LinearGradient(
          cardRect.left,
          cardRect.top,
          cardRect.right,
          cardRect.bottom,
          goldBright,
          Color.argb(95, 229, 193, 88),
          Shader.TileMode.CLAMP,
        )
    }
  canvas.drawRoundRect(cardRect, 54f, 54f, cardBorderPaint)

  // Decorative inner hairline border
  val innerFrameRect = RectF(74f, 74f, width - 74f, height - 74f)
  val innerBorderPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.5f
      color = Color.argb(42, 229, 193, 88)
    }
  canvas.drawRoundRect(innerFrameRect, 42f, 42f, innerBorderPaint)

  // 3. Top Branding Header ("TRAOM" left, "TRAVELER CARD" pill right)
  val brandPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = gold
      textSize = 44f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
      letterSpacing = 0.16f
    }
  canvas.drawText("TRAOM", 118f, 152f, brandPaint)

  val pillText = "VERIFIED TRAVELER"
  val badgeTextPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = verifiedGreen
      textSize = 24f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      letterSpacing = 0.06f
    }
  val badgeTextWidth = badgeTextPaint.measureText(pillText)
  val badgeRect = RectF(width - 118f - badgeTextWidth - 48f, 108f, width - 118f, 162f)
  val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(34, 52, 211, 153) }
  val badgeStrokePaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2f
      color = Color.argb(140, 52, 211, 153)
    }
  canvas.drawRoundRect(badgeRect, 27f, 27f, badgeBgPaint)
  canvas.drawRoundRect(badgeRect, 27f, 27f, badgeStrokePaint)
  canvas.drawText(pillText, badgeRect.left + 24f, badgeRect.centerY() + 9f, badgeTextPaint)

  // Subtle divider under header
  val dividerPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = borderSubtle
      strokeWidth = 2f
    }
  canvas.drawLine(118f, 194f, width - 118f, 194f, dividerPaint)

  // 4. Centered Circular Avatar with Gold Ring
  val avatarCx = width / 2f
  val avatarCy = 392f
  val avatarRadius = 132f

  // Outer gold ring
  val ringPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 8f
      shader =
        LinearGradient(
          avatarCx - avatarRadius,
          avatarCy - avatarRadius,
          avatarCx + avatarRadius,
          avatarCy + avatarRadius,
          goldBright,
          gold,
          Shader.TileMode.CLAMP,
        )
    }
  canvas.drawCircle(avatarCx, avatarCy, avatarRadius + 12f, ringPaint)

  val decodedAvatar = decodeAvatarBitmapOrNull(activePhotoBase64)
  if (decodedAvatar != null) {
    drawCircularBitmap(canvas, decodedAvatar, avatarCx, avatarCy, avatarRadius)
    decodedAvatar.recycle()
  } else {
    val avatarBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldSoft }
    canvas.drawCircle(avatarCx, avatarCy, avatarRadius, avatarBgPaint)
    val initials = (profile?.avatarInitials?.ifBlank { "TR" } ?: "TR").take(2).uppercase()
    val initialsPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = gold
        textSize = 96f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
    val fm = initialsPaint.fontMetrics
    val textY = avatarCy - (fm.ascent + fm.descent) / 2f
    canvas.drawText(initials, avatarCx, textY, initialsPaint)
  }

  // 5. Traveler Rank & XP Pill
  val rankLabel = "★  ${rank.title.uppercase()}  •  ${rank.xp} XP"
  val rankTextPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldBright
      textSize = 28f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      letterSpacing = 0.05f
      textAlign = Paint.Align.CENTER
    }
  val rankWidth = rankTextPaint.measureText(rankLabel) + 64f
  val rankTop = 568f
  val rankRect = RectF(avatarCx - rankWidth / 2f, rankTop, avatarCx + rankWidth / 2f, rankTop + 62f)
  val rankFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldSoft }
  val rankStrokePaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2.5f
      color = gold
    }
  canvas.drawRoundRect(rankRect, 31f, 31f, rankFillPaint)
  canvas.drawRoundRect(rankRect, 31f, 31f, rankStrokePaint)
  canvas.drawText(rankLabel, avatarCx, rankRect.centerY() + 10f, rankTextPaint)

  // 6. Display Name (auto-sized to fit cleanly)
  val displayName = profile?.name?.ifBlank { "TRAOM Traveler" } ?: "TRAOM Traveler"
  val namePaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = textPrimary
      textSize = 62f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
  val maxNameWidth = width - 220f
  while (namePaint.measureText(displayName) > maxNameWidth && namePaint.textSize > 34f) {
    namePaint.textSize -= 2f
  }
  canvas.drawText(displayName, avatarCx, 712f, namePaint)

  // 7. Age • Gender line (if present)
  val metaLine =
    listOfNotNull(
      profile?.age?.takeIf { it.isNotBlank() }?.let { "Age $it" },
      profile?.gender?.takeIf { it.isNotBlank() },
    ).joinToString("  •  ")
  var cursorY = 758f
  if (metaLine.isNotBlank()) {
    val metaPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = gold
        textSize = 30f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
      }
    canvas.drawText(metaLine, avatarCx, cursorY, metaPaint)
    cursorY += 48f
  } else {
    cursorY += 10f
  }

  // 8. Bio / Status (centered multi-line up to 2 lines, shown only if user set one)
  val bioText =
    profile?.status?.trim()
      ?.takeIf { it.isNotBlank() && !it.equals("Ready for group adventures", ignoreCase = true) }
      .orEmpty()
  if (bioText.isNotBlank()) {
    val bioPaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textSecondary
        textSize = 34f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val bioWidth = (width - 240).coerceAtLeast(400)
    val bioLayout =
      StaticLayout.Builder.obtain(bioText, 0, bioText.length, bioPaint, bioWidth)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setMaxLines(2)
        .setEllipsize(android.text.TextUtils.TruncateAt.END)
        .build()
    canvas.save()
    canvas.translate((width - bioWidth) / 2f, cursorY)
    bioLayout.draw(canvas)
    canvas.restore()
  }

  // 9. 4-Column Stats Container
  val statsTop = 918f
  val statsRect = RectF(114f, statsTop, width - 114f, statsTop + 178f)
  val statsBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = elevatedFill }
  val statsBorderPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2f
      color = borderSubtle
    }
  canvas.drawRoundRect(statsRect, 34f, 34f, statsBgPaint)
  canvas.drawRoundRect(statsRect, 34f, 34f, statsBorderPaint)

  val statsItems =
    listOf(
      tripsCount.toString() to "Trips",
      storiesCount.toString() to "Stories",
      savedCount.toString() to "Saved",
      estimatesCount.toString() to "Budgets",
    )
  val colWidth = statsRect.width() / statsItems.size.toFloat()
  val statValPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = gold
      textSize = 54f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
  val statLabelPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = textSecondary
      textSize = 26f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      textAlign = Paint.Align.CENTER
    }
  statsItems.forEachIndexed { idx, (value, label) ->
    val colCx = statsRect.left + colWidth * idx + colWidth / 2f
    canvas.drawText(value, colCx, statsRect.top + 86f, statValPaint)
    canvas.drawText(label, colCx, statsRect.top + 136f, statLabelPaint)
    if (idx < statsItems.lastIndex) {
      val sepX = statsRect.left + colWidth * (idx + 1)
      canvas.drawLine(sepX, statsRect.top + 38f, sepX, statsRect.bottom - 38f, dividerPaint)
    }
  }

  // 10. Footer Branding
  val footerPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(175, 229, 193, 88)
      textSize = 25f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      letterSpacing = 0.08f
      textAlign = Paint.Align.CENTER
    }
  canvas.drawText("TRAOM  •  GROUP TRAVEL COMPANION", avatarCx, height - 92f, footerPaint)

  return bitmap
}

private fun decodeAvatarBitmapOrNull(base64: String?): Bitmap? {
  val raw = base64?.trim().orEmpty()
  if (raw.isEmpty()) return null
  return runCatching {
    val clean = raw.substringAfter("base64,", raw)
    val bytes = Base64.decode(clean, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
  }.getOrNull()
}

private fun drawCircularBitmap(
  canvas: Canvas,
  source: Bitmap,
  cx: Float,
  cy: Float,
  radius: Float,
) {
  val diameter = radius * 2f
  val scale = maxOf(diameter / source.width.toFloat(), diameter / source.height.toFloat())
  val dx = cx - (source.width * scale) / 2f
  val dy = cy - (source.height * scale) / 2f
  val matrix =
    Matrix().apply {
      setScale(scale, scale)
      postTranslate(dx, dy)
    }
  val shader =
    BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
      setLocalMatrix(matrix)
    }
  val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
  canvas.drawCircle(cx, cy, radius, paint)
}

/**
 * Generates the Traveler Card PNG photo in cache and opens Android's native Share Sheet
 * so the user can send it directly as an image on WhatsApp, Instagram, Telegram, etc.
 */
suspend fun shareTravelerCardAsPhoto(
  context: Context,
  profile: UserProfile?,
  activePhotoBase64: String?,
  rank: TravelerRankInfo,
  tripsCount: Int,
  storiesCount: Int,
  savedCount: Int,
  estimatesCount: Int,
) {
  val cardFile =
    withContext(Dispatchers.IO) {
      runCatching {
        val bitmap =
          renderTravelerCardBitmap(
            profile = profile,
            activePhotoBase64 = activePhotoBase64,
            rank = rank,
            tripsCount = tripsCount,
            storiesCount = storiesCount,
            savedCount = savedCount,
            estimatesCount = estimatesCount,
          )
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "traom_traveler_card.png")
        FileOutputStream(file).use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()
        file
      }.getOrNull()
    }

  if (cardFile == null || !cardFile.exists()) {
    Toast.makeText(context, "Could not prepare Traveler Card image", Toast.LENGTH_SHORT).show()
    return
  }

  runCatching {
    val contentUri =
      FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        cardFile,
      )
    val displayName = profile?.name?.ifBlank { "TRAOM Traveler" } ?: "TRAOM Traveler"
    val traomId = profile?.traomId?.trim()?.takeIf { it.isNotBlank() }
    val appStoreUrl = "https://play.google.com/store/apps/details?id=${context.packageName}"
    val shareText =
      buildString {
        append("$displayName • ${rank.title} on TRAOM")
        if (traomId != null) append("\nTRAOM ID: $traomId")
        append("\n\nGet TRAOM on Google Play:\n$appStoreUrl")
      }
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, contentUri)
        putExtra(Intent.EXTRA_SUBJECT, "TRAOM Traveler Card — $displayName")
        putExtra(Intent.EXTRA_TEXT, shareText)
        clipData = ClipData.newRawUri("TRAOM Traveler Card", contentUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    val chooser =
      Intent.createChooser(sendIntent, "Share TRAOM Traveler Card").apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(chooser)
  }.onFailure {
    Toast.makeText(context, "No app available to share photo", Toast.LENGTH_SHORT).show()
  }
}
