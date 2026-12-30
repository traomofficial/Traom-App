package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.LegalDocumentTab
import com.example.ui.components.PrivacyPolicyTermsDialog
import com.example.ui.components.TraomCard
import com.example.ui.components.rememberSampledDrawableBitmap
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomLiquidSpecularBright
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope

@Composable
fun SignInScreen(
  onAuthSuccess: () -> Unit,
  modifier: Modifier = Modifier,
  authScope: CoroutineScope = rememberCoroutineScope(),
) {
  val context = LocalContext.current
  val credentialManager =
    remember(context) { lazy(LazyThreadSafetyMode.NONE) { CredentialManager.create(context) } }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var activeLegalTab by remember { mutableStateOf<LegalDocumentTab?>(null) }

  activeLegalTab?.let { tab ->
    PrivacyPolicyTermsDialog(
      onDismiss = { activeLegalTab = null },
      initialTab = tab,
    )
  }

  Box(modifier = modifier.fillMaxSize()) {
    ObsidianTravelBackdrop(isSigningIn = isLoading)

    Column(
      modifier =
        Modifier.widthIn(max = 560.dp)
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .imePadding()
          .align(Alignment.Center)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Spacer(modifier = Modifier.height(6.dp))
        AnimatedTraomLoginLogo(isSigningIn = isLoading, logoSize = 168.dp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Travel Together.\nSplit Smarter.",
          style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
          color = TraomTextPrimary,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text =
            "Plan group expeditions, chat in real time, split expenses effortlessly, and share live locations on the road.",
          style = MaterialTheme.typography.bodyMedium,
          color = TraomTextSecondary,
          textAlign = TextAlign.Center,
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      TraomCard(modifier = Modifier.fillMaxWidth()) {
        FeatureHighlightRow(
          icon = Icons.Filled.ChatBubble,
          title = "Group Trips & Live Chat",
          subtitle = "Coordinate routes and itineraries in one shared space",
        )
        Spacer(modifier = Modifier.height(12.dp))
        FeatureHighlightRow(
          icon = Icons.Filled.AccountBalanceWallet,
          title = "Shared Wallet & Estimator",
          subtitle = "Track expenses, split fairly, and forecast trip budgets",
        )
        Spacer(modifier = Modifier.height(12.dp))
        FeatureHighlightRow(
          icon = Icons.Filled.LocationOn,
          title = "Live Crew Map & Alerts",
          subtitle = "Stay continuously updated with your crew across active trips",
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Column(modifier = Modifier.fillMaxWidth()) {
        if (errorMessage != null) {
          Surface(
            color = TraomSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomError),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
          ) {
            Text(
              text = errorMessage ?: "",
              style = MaterialTheme.typography.bodyMedium,
              color = TraomError,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Button(
          onClick = {
            errorMessage = null
            isLoading = true
            onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager.value,
              onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
              },
              onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
              },
              scope = authScope,
              onAuthCancelled = { isLoading = false },
            )
          },
          enabled = !isLoading,
          modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("google_sign_in_button"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = TraomGold,
              contentColor = TraomOnGold,
            ),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = TraomOnGold,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "Signing in...",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          } else {
            Icon(
              imageVector = Icons.Filled.Explore,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "Continue with Google",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Privacy Policy",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = TraomGold,
              modifier =
                Modifier.clip(RoundedCornerShape(8.dp))
                  .clickable { activeLegalTab = LegalDocumentTab.PRIVACY }
                  .padding(horizontal = 8.dp, vertical = 6.dp)
                  .testTag("signin_privacy_policy_link"),
            )
            Text(
              text = "•",
              style = MaterialTheme.typography.labelMedium,
              color = TraomTextSecondary,
            )
            Text(
              text = "Terms & Conditions",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = TraomGold,
              modifier =
                Modifier.clip(RoundedCornerShape(8.dp))
                  .clickable { activeLegalTab = LegalDocumentTab.TERMS }
                  .padding(horizontal = 8.dp, vertical = 6.dp)
                  .testTag("signin_terms_link"),
            )
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
      }
    }
  }
}

@Composable
private fun ObsidianTravelBackdrop(
  isSigningIn: Boolean,
) {
  var animateStars by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    withFrameNanos { }
    withFrameNanos { }
    kotlinx.coroutines.delay(1400L)
    animateStars = true
  }
  val starPhaseState =
    if (animateStars) {
      val infiniteTransition = rememberInfiniteTransition(label = "obsidian_atmosphere")
      infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
          ),
        label = "star_phase",
      )
    } else {
      remember { mutableStateOf(0f) }
    }

  val particleSpecs =
    remember {
      listOf(
        Triple(0.14f, 0.09f, 2.0f),
        Triple(0.82f, 0.08f, 1.8f),
        Triple(0.28f, 0.14f, 1.4f),
        Triple(0.71f, 0.17f, 2.2f),
        Triple(0.10f, 0.25f, 1.5f),
        Triple(0.89f, 0.26f, 1.7f),
        Triple(0.22f, 0.34f, 1.9f),
        Triple(0.78f, 0.35f, 1.4f),
        Triple(0.50f, 0.06f, 1.6f),
        Triple(0.92f, 0.14f, 1.3f),
      )
    }

  Canvas(modifier = Modifier.fillMaxSize()) {
    val starPhase = starPhaseState.value
    // Subtle colorless liquid-glass shimmer accents over the obsidian glass backdrop
    particleSpecs.forEachIndexed { idx, (xFrac, yFrac, radiusDp) ->
      val wave = sin(((starPhase + idx * 0.17f) % 1f) * 2f * PI.toFloat())
      val alpha = (0.06f + 0.14f * ((wave + 1f) * 0.5f)) * if (isSigningIn) 1.35f else 1f
      drawCircle(
        color = Color.White.copy(alpha = alpha.coerceIn(0f, 0.30f)),
        radius = radiusDp.dp.toPx(),
        center = Offset(size.width * xFrac, size.height * yFrac),
      )
    }
  }
}

@Composable
private fun AnimatedTraomLoginLogo(
  isSigningIn: Boolean,
  logoSize: Dp = 200.dp,
) {
  var motionReady by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    withFrameNanos { }
    withFrameNanos { }
    kotlinx.coroutines.delay(1500L)
    motionReady = true
  }

  val floatOffsetYState =
    if (motionReady) {
      val infiniteTransition = rememberInfiniteTransition(label = "traom_logo_motion")
      infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "float_y",
      )
    } else {
      remember { mutableStateOf(0f) }
    }

  val breathingScaleState =
    if (motionReady) {
      val infiniteTransition = rememberInfiniteTransition(label = "traom_logo_breath")
      infiniteTransition.animateFloat(
        initialValue = 0.99f,
        targetValue = 1.022f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "breathing_scale",
      )
    } else {
      remember { mutableStateOf(1f) }
    }

  val shimmerProgressState =
    if (motionReady) {
      val infiniteTransition = rememberInfiniteTransition(label = "traom_logo_shimmer")
      infiniteTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.7f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
          ),
        label = "shimmer_sweep",
      )
    } else {
      remember { mutableStateOf(-0.5f) }
    }

  val glowIntensityState =
    animateFloatAsState(
      targetValue = if (isSigningIn) 1f else 0.45f,
      animationSpec = tween(durationMillis = 380),
      label = "glow_intensity",
    )

  val activeScaleMultiplierState =
    animateFloatAsState(
      targetValue = if (isSigningIn) 1.04f else 1f,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
      label = "active_scale",
    )

  val horizonBrushIdle =
    remember {
      Brush.horizontalGradient(
        colors = listOf(Color.Transparent, TraomGold.copy(alpha = 0.32f), Color.Transparent)
      )
    }
  val horizonBrushActive =
    remember {
      Brush.horizontalGradient(
        colors = listOf(Color.Transparent, TraomGold.copy(alpha = 0.45f), Color.Transparent)
      )
    }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.fillMaxWidth().testTag("animated_login_logo"),
  ) {
    val heroLogoBitmap = rememberSampledDrawableBitmap(resId = R.drawable.traom_brand_logo, targetMaxDimPx = 640)
    // Liquid Glass framed TRAOM emblem floating over the bokeh backdrop
    val logoShape = RoundedCornerShape(30.dp)
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.size(logoSize)
          .graphicsLayer {
            val combinedScale = breathingScaleState.value * activeScaleMultiplierState.value
            scaleX = combinedScale
            scaleY = combinedScale
            translationY = floatOffsetYState.value.dp.toPx()
          }
          .clip(logoShape)
          .border(1.dp, TraomLiquidSpecularBright, logoShape)
          .drawWithCache {
            val bandWidth = size.width * 0.36f
            val shimmerBrush =
              Brush.linearGradient(
                colors =
                  listOf(
                    Color.Transparent,
                    TraomGold.copy(alpha = 0.08f),
                    Color(0xFFFFF3C4).copy(alpha = 0.16f),
                    TraomGold.copy(alpha = 0.08f),
                    Color.Transparent,
                  ),
                start = Offset(-bandWidth, 0f),
                end = Offset(0f, size.height),
              )
            val vignetteBrush =
              Brush.radialGradient(
                colorStops =
                  arrayOf(
                    0.76f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.32f),
                  ),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = (size.maxDimension * 0.56f).coerceAtLeast(1f),
              )
            onDrawWithContent {
              drawContent()
              if (motionReady) {
                val startX = size.width * shimmerProgressState.value
                withTransform({ translate(left = startX) }) {
                  drawRect(
                    brush = shimmerBrush,
                    topLeft = Offset(-bandWidth, 0f),
                    size = androidx.compose.ui.geometry.Size(bandWidth + size.height, size.height),
                    alpha = glowIntensityState.value,
                  )
                }
              }
              drawRect(brush = vignetteBrush)
            }
          },
    ) {
      if (heroLogoBitmap != null) {
        Image(
          bitmap = heroLogoBitmap,
          contentDescription = "TRAOM Travel Beyond Boundaries logo",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    val loginSweepState =
      if (isSigningIn) {
        val loginBeamTransition = rememberInfiniteTransition(label = "traom_login_beam")
        loginBeamTransition.animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "login_beam",
        )
      } else {
        null
      }

    // Sleek golden horizon line / animated login beam directly beneath the logo
    Canvas(modifier = Modifier.width(190.dp).height(6.dp)) {
      val cy = size.height / 2f
      drawLine(
        brush = if (isSigningIn) horizonBrushActive else horizonBrushIdle,
        start = Offset(0f, cy),
        end = Offset(size.width, cy),
        strokeWidth = 1.2.dp.toPx(),
        cap = StrokeCap.Round,
      )

      if (isSigningIn && loginSweepState != null) {
        val beamWidth = size.width * 0.38f
        val beamStart = -beamWidth + (size.width + beamWidth) * loginSweepState.value
        drawLine(
          brush =
            Brush.horizontalGradient(
              colors = listOf(Color.Transparent, Color(0xFFFFF2BD), TraomGold, Color.Transparent),
              startX = beamStart,
              endX = beamStart + beamWidth,
            ),
          start = Offset(beamStart.coerceAtLeast(0f), cy),
          end = Offset((beamStart + beamWidth).coerceAtMost(size.width), cy),
          strokeWidth = 2.6.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
    }

    AnimatedVisibility(
      visible = isSigningIn,
      enter = fadeIn(tween(220)),
      exit = fadeOut(tween(180)),
    ) {
      Surface(
        color = TraomGoldSoft,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
        modifier = Modifier.padding(top = 10.dp),
      ) {
        Text(
          text = "Verifying traveler account...",
          style = MaterialTheme.typography.labelMedium,
          color = TraomGold,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun FeatureHighlightRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier =
        Modifier.size(40.dp)
          .clip(CircleShape)
          .background(TraomGoldSoft)
          .border(1.dp, TraomBorder, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = TraomGold, modifier = Modifier.size(20.dp))
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column {
      Text(text = title, style = MaterialTheme.typography.titleMedium, color = TraomTextPrimary)
      Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TraomTextSecondary)
    }
  }
}
