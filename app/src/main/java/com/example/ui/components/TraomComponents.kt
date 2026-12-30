package com.example.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.screens.DestinationPhotoCache
import com.example.ui.theme.LocalTraomIsDark
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomDisabledFill
import com.example.ui.theme.TraomDisabledText
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomLiquidActiveLensBottom
import com.example.ui.theme.TraomLiquidActiveLensTop
import com.example.ui.theme.TraomLiquidGlassBottom
import com.example.ui.theme.TraomLiquidGlassPhotoOverlayBottom
import com.example.ui.theme.TraomLiquidGlassPhotoOverlayMid
import com.example.ui.theme.TraomLiquidGlassPhotoOverlayTop
import com.example.ui.theme.TraomLiquidGlassTop
import com.example.ui.theme.TraomLiquidNavFillBottom
import com.example.ui.theme.TraomLiquidNavFillTop
import com.example.ui.theme.TraomLiquidObsidian
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomLiquidSpecularBright
import com.example.ui.theme.TraomLiquidSpecularGold
import com.example.ui.theme.TraomLiquidSpecularMuted
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext

private val TraomCardShape = RoundedCornerShape(22.dp)

@Composable
fun TraomCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  borderColor: Color = TraomBorder,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  val customAccent = borderColor != TraomBorder
  TraomLiquidGlassPanel(
    modifier = modifier,
    shape = TraomCardShape,
    accentTint = if (customAccent) borderColor else TraomGold,
    highlightGoldRim = customAccent,
    onClick = onClick,
    contentPadding = contentPadding,
    content = content,
  )
}

@Composable
fun TraomTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  placeholder: String,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  singleLine: Boolean = true,
  maxLines: Int = if (singleLine) 1 else 4,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  testTag: String = "traom_input",
) {
  Column(modifier = modifier.fillMaxWidth()) {
    if (label.isNotBlank()) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = TraomTextSecondary,
        modifier = Modifier.padding(bottom = 6.dp),
      )
    }
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      modifier = Modifier.fillMaxWidth().testTag(testTag),
      placeholder = {
        Text(
          text = placeholder,
          color = TraomTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      leadingIcon =
        leadingIcon?.let {
          { Icon(imageVector = it, contentDescription = null, tint = TraomGold) }
        },
      trailingIcon = trailingIcon,
      singleLine = singleLine,
      maxLines = maxLines,
      keyboardOptions = keyboardOptions,
      visualTransformation = visualTransformation,
      shape = RoundedCornerShape(16.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedContainerColor = TraomLiquidPillFill,
          unfocusedContainerColor = TraomLiquidPillFill,
          focusedBorderColor = TraomGold,
          unfocusedBorderColor = TraomLiquidSpecularMuted,
          focusedTextColor = TraomTextPrimary,
          unfocusedTextColor = TraomTextPrimary,
          cursorColor = TraomGold,
        ),
    )
  }
}

@Composable
fun TraomPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: ImageVector? = null,
  testTag: String = "traom_primary_button",
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
        .clip(RoundedCornerShape(16.dp))
        .liquidTopGlint(cornerRadius = 16.dp, glintColor = Color.White.copy(alpha = 0.55f))
        .testTag(testTag),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    shape = RoundedCornerShape(16.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = TraomGold,
        contentColor = TraomOnGold,
        disabledContainerColor = TraomDisabledFill,
        disabledContentColor = TraomDisabledText,
      ),
  ) {
    if (leadingIcon != null) {
      Icon(imageVector = leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
      Spacer(modifier = Modifier.width(8.dp))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

val TraomDialogProperties = DialogProperties(usePlatformDefaultWidth = false)

fun Modifier.traomResponsiveScreen(): Modifier = this.widthIn(max = 600.dp)

fun Modifier.traomDialogModifier(): Modifier =
  this.safeDrawingPadding()
    .padding(vertical = 12.dp)
    .widthIn(max = 420.dp)
    .fillMaxWidth(0.92f)

@Composable
fun TraomAvatarBadge(
  initials: String,
  size: Dp = 44.dp,
  highlighted: Boolean = true,
  photoBase64: String? = null,
  isOnline: Boolean? = null,
) {
  val photoBitmap = rememberBase64ImageBitmap(photoBase64, targetMaxDimPx = 160)
  Box(modifier = Modifier.size(size)) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .border(1.5.dp, if (highlighted) TraomGold else TraomBorder, CircleShape)
          .padding(1.5.dp)
          .clip(CircleShape)
          .background(if (highlighted) TraomGoldSoft else TraomSurfaceElevated),
      contentAlignment = Alignment.Center,
    ) {
      if (photoBitmap != null) {
        Image(
          bitmap = photoBitmap,
          contentDescription = "Profile photo",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().clip(CircleShape),
        )
      } else {
        Text(
          text = initials.take(2).uppercase(),
          style = MaterialTheme.typography.labelLarge,
          color = if (highlighted) TraomGold else TraomTextPrimary,
        )
      }
    }
    if (isOnline != null) {
      val dotSize = if (size >= 40.dp) 12.dp else 10.dp
      Box(
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .size(dotSize)
            .border(1.5.dp, TraomBackground, CircleShape)
            .clip(CircleShape)
            .background(if (isOnline) TraomGold else TraomDisabledText)
      )
    }
  }
}

@Composable
fun TraomTopBar(
  title: String,
  subtitle: String? = null,
  onBack: (() -> Unit)? = null,
  trailing: @Composable (() -> Unit)? = null,
  leading: @Composable (() -> Unit)? = null,
  onHeaderClick: (() -> Unit)? = null,
  headerTestTag: String? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (onBack != null) {
      val isDark = LocalTraomIsDark.current
      val backBorderBrush =
        remember(isDark) {
          Brush.linearGradient(listOf(TraomLiquidSpecularBright, TraomLiquidSpecularMuted))
        }
      val backFillBrush =
        remember(isDark) {
          Brush.verticalGradient(listOf(TraomLiquidGlassTop, TraomLiquidGlassBottom))
        }
      IconButton(
        onClick = onBack,
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .border(1.dp, backBorderBrush, CircleShape)
            .clip(CircleShape)
            .background(backFillBrush)
            .testTag("back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = TraomTextPrimary,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
    }
    val headerModifier =
      Modifier.weight(1f)
        .let { base ->
          if (onHeaderClick != null) {
            base
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onHeaderClick)
              .padding(vertical = 2.dp, horizontal = 2.dp)
          } else {
            base
          }
        }
        .let { base ->
          if (!headerTestTag.isNullOrBlank()) base.testTag(headerTestTag) else base
        }
    Row(
      modifier = headerModifier,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (leading != null) {
        leading()
        Spacer(modifier = Modifier.width(10.dp))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.headlineSmall,
          color = TraomTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TraomTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
    if (trailing != null) {
      Spacer(modifier = Modifier.width(8.dp))
      trailing()
    }
  }
}

@Composable
fun TraomGroupAvatar(
  name: String,
  photoBase64: String = "",
  size: Dp = 40.dp,
  modifier: Modifier = Modifier,
) {
  val customBitmap = rememberBase64ImageBitmap(photoBase64.takeIf { it.isNotBlank() }, targetMaxDimPx = 192)
  Box(
    modifier =
      modifier
        .size(size)
        .border(1.5.dp, TraomGold, CircleShape)
        .padding(1.5.dp)
        .clip(CircleShape)
        .background(TraomGoldSoft),
    contentAlignment = Alignment.Center,
  ) {
    if (customBitmap != null) {
      Image(
        bitmap = customBitmap,
        contentDescription = "$name group photo",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(CircleShape),
      )
    } else {
      Icon(
        imageVector = Icons.Filled.Group,
        contentDescription = "$name group",
        tint = TraomGold,
        modifier = Modifier.size(size * 0.54f),
      )
    }
  }
}

@Composable
fun TripCoverImage(
  coverKey: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  destination: String = "",
  photoBase64: String = "",
  allowAutoFallbackPhoto: Boolean = true,
) {
  val context = LocalContext.current
  val customBitmap = rememberBase64ImageBitmap(photoBase64.takeIf { it.isNotBlank() }, targetMaxDimPx = 640)
  val resId =
    when (coverKey) {
      "coast" -> R.drawable.img_trip_coast
      "hero" -> R.drawable.img_traom_hero
      else -> R.drawable.img_trip_mountains
    }
  val bitmap =
    if (customBitmap == null && allowAutoFallbackPhoto) {
      rememberSampledDrawableBitmap(resId = resId, targetMaxDimPx = 640)
    } else {
      null
    }
  var remotePhotoUrl by remember(destination, photoBase64, allowAutoFallbackPhoto) {
    mutableStateOf<String?>(null)
  }

  LaunchedEffect(destination, photoBase64, allowAutoFallbackPhoto) {
    remotePhotoUrl =
      if (allowAutoFallbackPhoto && photoBase64.isBlank() && destination.isNotBlank()) {
        val resolvedTitle =
          withContext(Dispatchers.Default) {
            DestinationPhotoCache.resolveDestinationPhotoTitle(destination)
          }
        if (resolvedTitle.isNotBlank()) {
          DestinationPhotoCache.fetchThumbnailUrl(resolvedTitle)
        } else {
          null
        }
      } else {
        null
      }
  }

  Box(modifier = modifier) {
    if (customBitmap != null) {
      Image(
        bitmap = customBitmap,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    TraomLiquidGlassPhotoOverlayTop,
                    TraomLiquidGlassPhotoOverlayMid,
                    TraomLiquidGlassPhotoOverlayBottom,
                  )
              )
            )
      )
    } else if (allowAutoFallbackPhoto) {
      if (bitmap != null) {
        Image(
          bitmap = bitmap,
          contentDescription = contentDescription,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      if (!remotePhotoUrl.isNullOrBlank()) {
        val imageRequest =
          remember(remotePhotoUrl, context) {
            ImageRequest.Builder(context)
              .data(remotePhotoUrl)
              .addHeader("User-Agent", DestinationPhotoCache.WIKI_USER_AGENT)
              .crossfade(true)
              .build()
          }
        AsyncImage(
          model = imageRequest,
          contentDescription = contentDescription,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    TraomLiquidGlassPhotoOverlayTop,
                    TraomLiquidGlassPhotoOverlayMid,
                    TraomLiquidGlassPhotoOverlayBottom,
                  )
              )
            )
      )
    } else {
      // High-translucency frosted Liquid Glass layer letting glowing bokeh orbs refract cleanly
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    TraomLiquidGlassTop,
                    TraomLiquidGlassBottom,
                  )
              )
            )
      )
    }
  }
}

enum class BottomNavTab {
  HOME,
  TRIPS,
  CHATS,
  COMMUNITY,
  PROFILE,
}

private val PaperPlaneFilledIcon: ImageVector by lazy {
  ImageVector.Builder(
      name = "PaperPlaneFilled",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    )
    .apply {
      path(
        fill = SolidColor(Color.Black),
        pathFillType = PathFillType.EvenOdd,
      ) {
        // Outer angled paper-plane silhouette
        moveTo(21.5f, 3.2f)
        lineTo(2.3f, 9.6f)
        lineTo(7.3f, 13.3f)
        lineTo(9.1f, 20.1f)
        lineTo(13.2f, 18.3f)
        lineTo(16.8f, 20.8f)
        close()

        // Inner diagonal fold channel from nose down to the tucked pocket
        moveTo(17.4f, 6.8f)
        lineTo(8.5f, 12.9f)
        lineTo(9.7f, 17.7f)
        lineTo(11.8f, 14.7f)
        close()

        // Small triangular underside fold near tail
        moveTo(11.1f, 17.9f)
        lineTo(12.2f, 16.4f)
        lineTo(12.8f, 17.1f)
        close()
      }
    }
    .build()
}

private val PaperPlaneOutlinedIcon: ImageVector by lazy {
  ImageVector.Builder(
      name = "PaperPlaneOutlined",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    )
    .apply {
      path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.85f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        // Outer paper-plane contour
        moveTo(21.4f, 3.3f)
        lineTo(2.6f, 9.7f)
        lineTo(8.0f, 13.2f)
        lineTo(9.3f, 19.8f)
        lineTo(13.1f, 17.8f)
        lineTo(16.7f, 20.6f)
        close()

        // Inner fold creases from nose
        moveTo(21.4f, 3.3f)
        lineTo(8.0f, 13.2f)
        moveTo(21.4f, 3.3f)
        lineTo(11.4f, 15.6f)
        lineTo(9.3f, 19.8f)
      }
    }
    .build()
}

@Composable
fun TraomFloatingBottomBar(
  selectedTab: BottomNavTab,
  onSelectTab: (BottomNavTab) -> Unit,
  unreadPrivateChatCount: Int = 0,
) {
  val isDark = LocalTraomIsDark.current
  val barShape = RoundedCornerShape(32.dp)
  val pillShape = RoundedCornerShape(24.dp)
  val barFillBrush =
    remember(isDark) {
      Brush.verticalGradient(
        colors = listOf(TraomLiquidNavFillTop, TraomLiquidNavFillBottom),
      )
    }
  val barRimBrush =
    remember(isDark) {
      Brush.linearGradient(
        colors =
          listOf(
            TraomLiquidSpecularBright,
            TraomLiquidSpecularMuted,
            TraomLiquidSpecularGold.copy(alpha = 0.36f),
            TraomLiquidSpecularBright.copy(alpha = 0.32f),
          ),
      )
    }
  val activeLensBrush =
    remember(isDark) {
      Brush.verticalGradient(
        colors = listOf(TraomLiquidActiveLensTop, TraomLiquidActiveLensBottom),
      )
    }
  val activeBorderBrush =
    remember(isDark) {
      Brush.linearGradient(
        colors = listOf(TraomLiquidSpecularGold, TraomLiquidSpecularBright.copy(alpha = 0.45f), TraomLiquidSpecularMuted),
      )
    }

  val selectedIndex =
    when (selectedTab) {
      BottomNavTab.HOME -> 0
      BottomNavTab.TRIPS -> 1
      BottomNavTab.CHATS -> 2
      BottomNavTab.COMMUNITY -> 3
      BottomNavTab.PROFILE -> 4
    }
  val animatedIndex by
    animateFloatAsState(
      targetValue = selectedIndex.toFloat(),
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioLowBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      label = "liquid_dock_lens_index",
    )

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.widthIn(max = 560.dp)
          .fillMaxWidth()
          .height(66.dp)
          .clip(barShape)
          .background(barFillBrush)
          .border(BorderStroke(1.dp, barRimBrush), barShape)
          .liquidTopGlint(cornerRadius = 32.dp, glintColor = TraomLiquidSpecularBright)
          .padding(horizontal = 6.dp, vertical = 5.dp),
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        // Smoothly sliding Liquid Glass droplet lens behind the selected tab (single-pass layout)
        Box(
          modifier =
            Modifier.fillMaxWidth(0.2f)
              .fillMaxHeight()
              .graphicsLayer {
                translationX = animatedIndex * size.width
              }
              .padding(horizontal = 2.dp)
              .clip(pillShape)
              .background(activeLensBrush)
              .border(BorderStroke(1.dp, activeBorderBrush), pillShape)
              .liquidTopGlint(cornerRadius = 24.dp, glintColor = TraomLiquidSpecularGold),
        )

        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          BottomNavItem(
            label = "Home",
            selected = selectedTab == BottomNavTab.HOME,
            selectedIcon = Icons.Outlined.Home,
            unselectedIcon = Icons.Outlined.Home,
            testTag = "nav_home",
            onClick = { onSelectTab(BottomNavTab.HOME) },
          )
          BottomNavItem(
            label = "Trips",
            selected = selectedTab == BottomNavTab.TRIPS,
            selectedIcon = Icons.Outlined.Luggage,
            unselectedIcon = Icons.Outlined.Luggage,
            testTag = "nav_trips",
            onClick = { onSelectTab(BottomNavTab.TRIPS) },
          )
          BottomNavItem(
            label = "Chats",
            selected = selectedTab == BottomNavTab.CHATS,
            selectedIcon = PaperPlaneOutlinedIcon,
            unselectedIcon = PaperPlaneOutlinedIcon,
            badgeCount = unreadPrivateChatCount,
            testTag = "nav_private_chats",
            onClick = { onSelectTab(BottomNavTab.CHATS) },
          )
          BottomNavItem(
            label = "Community",
            selected = selectedTab == BottomNavTab.COMMUNITY,
            selectedIcon = Icons.Outlined.Forum,
            unselectedIcon = Icons.Outlined.Forum,
            testTag = "nav_community",
            onClick = { onSelectTab(BottomNavTab.COMMUNITY) },
          )
          BottomNavItem(
            label = "Profile",
            selected = selectedTab == BottomNavTab.PROFILE,
            selectedIcon = Icons.Outlined.Person,
            unselectedIcon = Icons.Outlined.Person,
            testTag = "nav_profile",
            onClick = { onSelectTab(BottomNavTab.PROFILE) },
          )
        }
      }
    }
  }
}

@Composable
private fun RowScope.BottomNavItem(
  label: String,
  selected: Boolean,
  selectedIcon: ImageVector,
  unselectedIcon: ImageVector,
  testTag: String,
  onClick: () -> Unit,
  badgeCount: Int = 0,
) {
  val itemShape = RoundedCornerShape(24.dp)
  val itemColor = if (selected) TraomGold else TraomTextSecondary
  Column(
    modifier =
      Modifier.weight(1f)
        .fillMaxHeight()
        .minimumInteractiveComponentSize()
        .clip(itemShape)
        .clickable(onClick = onClick)
        .padding(horizontal = 2.dp, vertical = 4.dp)
        .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = if (selected) selectedIcon else unselectedIcon,
        contentDescription = label,
        tint = itemColor,
        modifier = Modifier.size(21.dp),
      )
      if (badgeCount > 0) {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .offset(x = 7.dp, y = (-5).dp)
              .size(16.dp)
              .clip(CircleShape)
              .background(TraomError)
              .border(1.5.dp, TraomLiquidObsidian, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (badgeCount > 9) "9+" else "$badgeCount",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = itemColor,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

private val EN_IN_LOCALE: Locale = Locale.Builder().setLanguage("en").setRegion("IN").build()

private val EN_IN_NUMBER_FORMAT: ThreadLocal<NumberFormat> =
  object : ThreadLocal<NumberFormat>() {
    override fun initialValue(): NumberFormat = NumberFormat.getNumberInstance(EN_IN_LOCALE)
  }

fun formatCurrency(amount: Double, currencyCode: String): String {
  val symbol =
    when (currencyCode.uppercase()) {
      "USD" -> "$"
      "EUR" -> "€"
      else -> "₹"
    }
  val formatter = (EN_IN_NUMBER_FORMAT.get() ?: NumberFormat.getNumberInstance(EN_IN_LOCALE)).apply {
    maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
  }
  return "$symbol${formatter.format(amount)}"
}

@Composable
fun TraomEmptyState(
  icon: ImageVector,
  title: String,
  message: String,
  actionText: String? = null,
  onAction: (() -> Unit)? = null,
) {
  TraomCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier.size(56.dp)
            .border(1.dp, TraomBorder, CircleShape)
            .clip(CircleShape)
            .background(TraomGoldSoft),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = TraomGold,
          modifier = Modifier.size(28.dp),
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = TraomTextPrimary,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = TraomTextSecondary,
      )
      if (actionText != null && onAction != null) {
        Spacer(modifier = Modifier.height(16.dp))
        TraomPrimaryButton(text = actionText, onClick = onAction)
      }
    }
  }
}

@Composable
fun rememberIsOnline(): Boolean {
  val context = LocalContext.current.applicationContext
  var isOnline by remember(context) { mutableStateOf(true) }

  LaunchedEffect(context) {
    // Wait until after the initial window SurfaceSyncGroup frame completes before calling
    // ConnectivityManager Binder IPC on launch.
    withFrameNanos { }
    withFrameNanos { }
    kotlinx.coroutines.delay(900L)
    fun queryOnline(cm: ConnectivityManager?): Boolean {
      if (cm == null) return true
      return runCatching {
        val active = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(active) ?: return@runCatching false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
          (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN))
      }.getOrDefault(true)
    }

    val cm =
      withContext(Dispatchers.IO) {
        runCatching { context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager }
          .getOrNull()
      } ?: return@LaunchedEffect

    isOnline = withContext(Dispatchers.IO) { queryOnline(cm) }

    val callback =
      object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
          isOnline = true
        }

        override fun onLost(network: Network) {
          isOnline = queryOnline(cm)
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
          isOnline =
            networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
              queryOnline(cm)
        }
      }
    val registered =
      withContext(Dispatchers.IO) {
        runCatching {
          val request =
            NetworkRequest.Builder()
              .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
              .build()
          cm.registerNetworkCallback(request, callback)
          true
        }.getOrDefault(false)
      }

    try {
      awaitCancellation()
    } finally {
      if (registered) {
        runCatching { cm.unregisterNetworkCallback(callback) }
      }
    }
  }

  return isOnline
}

@Composable
fun TraomOfflineBanner(
  visible: Boolean,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn() + expandVertically(),
    exit = fadeOut() + shrinkVertically(),
    modifier = modifier.fillMaxWidth(),
  ) {
    Surface(
      color = Color(0xFF2B1B0A),
      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.65f)),
      shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
      shadowElevation = 6.dp,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).testTag("traom_offline_banner"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.WifiOff,
          contentDescription = "No internet connection",
          tint = TraomGold,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "No Internet • Live sync paused, changes will sync once back online",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = TraomTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
