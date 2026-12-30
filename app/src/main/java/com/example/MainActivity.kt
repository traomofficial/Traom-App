package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.res.ResourcesCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.model.APP_OWNER_PUBLIC_ALIAS
import com.example.data.model.AdminRole
import com.example.data.model.buildAppUpdateSignature
import com.example.data.model.buildDirectChatId
import com.example.data.model.daysPastEndDate
import com.example.data.model.isAdmin
import com.example.data.model.isAppOwnerEmail
import com.example.data.model.isAppUpdateAvailable
import com.example.data.model.isExpired
import com.example.data.model.isPastEndDate
import com.example.data.model.LiveLocationRequest
import com.example.data.model.overdueDailyAlertKey
import com.example.data.model.PendingTripInvite
import com.example.data.model.TravelerBadge
import com.example.data.model.Trip
import com.example.data.model.TripExpense
import com.example.data.model.TripMessage
import com.example.data.model.UserFollow
import com.example.data.repository.TraomRepository
import com.example.notifications.TraomBackgroundNotificationWorker
import com.example.notifications.TraomBackgroundSyncScheduler
import com.example.notifications.TraomFirebaseMessagingService
import com.example.notifications.TraomNotificationHelper
import com.example.ui.components.AppUpdateAvailableDialog
import com.example.ui.components.BottomNavTab
import com.example.ui.components.ExtendTripDatesDialog
import com.example.ui.components.FirstInstallLegalConsentScreen
import com.example.ui.components.LegalConsentStore
import com.example.ui.components.OverdueTripAlarmDialog
import com.example.ui.components.StoryAudioLifecycleCoordinator
import com.example.ui.components.TraomDialogProperties
import com.example.ui.components.TraomFloatingBottomBar
import com.example.ui.components.TraomLaunchSplashOverlay
import com.example.ui.components.TraomLiquidAmbientBackdrop
import com.example.ui.components.TraomOfflineBanner
import com.example.ui.components.TravelCircleDialog
import com.example.ui.components.TravelCircleTab
import com.example.ui.components.TravelerMiniProfileDialog
import com.example.ui.components.formatCurrency
import com.example.ui.components.openAppUpdateLink
import com.example.ui.components.parseInviteCodeFromDeepLinkString
import com.example.ui.components.prewarmCoreDrawables
import com.example.ui.components.rememberIsOnline
import com.example.ui.components.traomDialogModifier
import com.example.ui.screens.AddStoryDialog
import com.example.ui.screens.BudgetEstimatorScreen
import com.example.ui.screens.CommunityChatScreen
import com.example.ui.screens.CreateGroupScreen
import com.example.ui.screens.DirectChatConversationScreen
import com.example.ui.screens.DirectMessagesInboxScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.OnlineDestinationPriceCache
import com.example.ui.screens.TravelOriginSession
import com.example.ui.screens.TravelRoutePricingEngine
import com.example.ui.screens.withRouteFares
import com.example.ui.screens.FeedbackScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LiveLocationScreen
import com.example.ui.screens.NotificationReadStore
import com.example.ui.screens.NotificationsCenterScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SharedWalletScreen
import com.example.ui.screens.SignInScreen
import com.example.ui.screens.StoryViewerScreen
import com.example.ui.screens.TripDetailsScreen
import com.example.ui.screens.TripGroupChatScreen
import com.example.ui.screens.TripsScreen
import com.example.ui.screens.buildInAppNotifications
import com.example.ui.screens.countUnreadNotifications
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.theme.TraomTheme
import com.example.ui.theme.TraomThemePreferences
import com.example.ui.theme.TraomThemeState
import com.example.data.repository.AdminCommandRepository
import com.example.ui.screens.admin.OwnerAdminCommandCenterScreen
import com.example.ui.viewmodel.AdminCommandViewModel
import com.example.ui.viewmodel.CommunityBanStore
import com.example.ui.viewmodel.TraomViewModel
import com.example.ui.viewmodel.TripDetailViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

object TraomRoutes {
  const val HOME = "home"
  const val TRIPS = "trips"
  const val CREATE_GROUP =
    "create_group?destination={destination}&budget={budget}&currency={currency}&days={days}&vibe={vibe}"
  const val BUDGET_ESTIMATOR = "budget_estimator?destination={destination}"
  const val EXPLORE = "explore"
  const val COMMUNITY = "community"
  const val FEEDBACK = "feedback"
  const val PROFILE = "profile"
  const val STORY_VIEWER = "story_viewer/{initialIndex}"
  const val TRIP_DETAILS = "trip_details/{tripId}"
  const val TRIP_CHAT = "trip_chat/{tripId}"
  const val SHARED_WALLET = "shared_wallet/{tripId}?expensesMode={expensesMode}"
  const val LIVE_LOCATION = "live_location/{tripId}"
  const val DIRECT_MESSAGES = "direct_messages"
  const val DIRECT_CHAT = "direct_chat/{peerUid}?peerName={peerName}"
  const val NOTIFICATIONS = "notifications"
  const val OWNER_COMMAND_CENTER = "owner_command_center"

  fun createGroup(
    destination: String = "",
    budget: Double = 0.0,
    currency: String = "INR",
    days: Int = 0,
    vibe: String = "",
  ): String {
    val encodedDest = android.net.Uri.encode(destination)
    val encodedVibe = android.net.Uri.encode(vibe)
    return "create_group?destination=$encodedDest&budget=${budget.toLong().coerceAtLeast(0L)}&currency=$currency&days=${days.coerceAtLeast(0)}&vibe=$encodedVibe"
  }

  fun budgetEstimator(destination: String = ""): String =
    "budget_estimator?destination=${android.net.Uri.encode(destination)}"

  fun storyViewer(initialIndex: Int) = "story_viewer/$initialIndex"

  fun tripDetails(tripId: String) = "trip_details/$tripId"

  fun tripChat(tripId: String) = "trip_chat/$tripId"

  fun sharedWallet(tripId: String?, expensesMode: Boolean = false) =
    "shared_wallet/${tripId ?: "none"}?expensesMode=$expensesMode"

  fun liveLocation(tripId: String?) = "live_location/${tripId ?: "none"}"

  fun directChat(peerUid: String, peerName: String = ""): String =
    "direct_chat/${android.net.Uri.encode(peerUid)}?peerName=${android.net.Uri.encode(peerName)}"
}

class MainActivity : ComponentActivity() {
  private val pendingDeepLinkRoute = MutableStateFlow<String?>(null)
  private val pendingJoinInviteCode = MutableStateFlow<String?>(null)

  private fun captureDeepLinkRoute(sourceIntent: Intent?) {
    val route = sourceIntent?.getStringExtra(TraomNotificationHelper.EXTRA_NAV_ROUTE)?.trim()
    if (!route.isNullOrBlank()) {
      pendingDeepLinkRoute.value = route
      sourceIntent.removeExtra(TraomNotificationHelper.EXTRA_NAV_ROUTE)
    }
    val inviteCode = parseInviteCodeFromDeepLinkString(sourceIntent?.dataString)
    if (!inviteCode.isNullOrBlank()) {
      pendingJoinInviteCode.value = inviteCode
      pendingDeepLinkRoute.value = TraomRoutes.TRIPS
      sourceIntent?.data = null
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    captureDeepLinkRoute(intent)
    TraomThemeState.applyDark(TraomThemePreferences.loadIsDark(this))
    enableEdgeToEdge(
      statusBarStyle =
        if (TraomThemeState.isDark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
      navigationBarStyle =
        if (TraomThemeState.isDark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
    )
    setContent {
      val isDarkTheme by TraomThemeState.isDarkFlow.collectAsStateWithLifecycle()
      val view = LocalView.current
      val appliedSystemBarDark = remember { mutableStateOf(isDarkTheme) }
      LaunchedEffect(isDarkTheme) {
        if (appliedSystemBarDark.value != isDarkTheme) {
          appliedSystemBarDark.value = isDarkTheme
          val controller = WindowCompat.getInsetsController(window, view)
          controller.isAppearanceLightStatusBars = !isDarkTheme
          controller.isAppearanceLightNavigationBars = !isDarkTheme
        }
      }
      TraomTheme(darkTheme = isDarkTheme) {
        var showLaunchSplash by remember { mutableStateOf(true) }
        Box(modifier = Modifier.fillMaxSize()) {
          TraomAppNavigation(
            pendingDeepLinkRoute = pendingDeepLinkRoute,
            onConsumeDeepLinkRoute = { pendingDeepLinkRoute.value = null },
            pendingJoinInviteCode = pendingJoinInviteCode,
            onConsumeJoinInviteCode = { pendingJoinInviteCode.value = null },
          )
          if (showLaunchSplash) {
            TraomLaunchSplashOverlay(onFinished = { showLaunchSplash = false })
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    captureDeepLinkRoute(intent)
  }

  override fun onResume() {
    super.onResume()
    StoryAudioLifecycleCoordinator.onAppForegrounded()
  }

  override fun onPause() {
    StoryAudioLifecycleCoordinator.onAppBackgrounded(this)
    super.onPause()
  }

  override fun onStop() {
    StoryAudioLifecycleCoordinator.onAppBackgrounded(this)
    super.onStop()
  }

  override fun onDestroy() {
    StoryAudioLifecycleCoordinator.onAppBackgrounded(this)
    super.onDestroy()
  }
}

private data class StartupBootstrapState(
  val legalAccepted: Boolean,
  val auth: FirebaseAuth,
  val prewarmedDb: FirebaseFirestore?,
)

@Composable
fun TraomAppNavigation(
  auth: FirebaseAuth? = null,
  pendingDeepLinkRoute: StateFlow<String?> = remember { MutableStateFlow(null) },
  onConsumeDeepLinkRoute: () -> Unit = {},
  pendingJoinInviteCode: StateFlow<String?> = remember { MutableStateFlow(null) },
  onConsumeJoinInviteCode: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager =
    remember(context) { lazy(LazyThreadSafetyMode.NONE) { CredentialManager.create(context) } }
  var resolvedAuth by remember(auth) { mutableStateOf(auth) }
  var hasAcceptedLegal by remember(context) { mutableStateOf<Boolean?>(null) }
  var prewarmedDb by remember(context) { mutableStateOf<FirebaseFirestore?>(null) }

  LaunchedEffect(context, auth) {
    // Allow Frame 0 & 1 (wmsSync-VRI[MainActivity]#2 & VRI[MainActivity]#3) to commit and mark
    // SurfaceSyncGroup ready before running Firebase/AppCheck/Firestore/Font bootstrap.
    withFrameNanos { }
    withFrameNanos { }
    delay(420L)
    val bootstrap =
      withContext(Dispatchers.IO) {
        val accepted = LegalConsentStore.hasAcceptedCurrentVersion(context)
        if (accepted) {
          configureAppCheck(context.applicationContext, (context as? Activity)?.intent)
          runCatching {
            ResourcesCompat.getFont(context, R.font.inter)
            ResourcesCompat.getFont(context, R.font.playfair_display)
          }
        } else {
          prewarmCoreDrawables(
            context = context,
            drawableResDims = listOf(R.drawable.traom_brand_logo to 640),
          )
        }
        val activeAuth = auth ?: Firebase.auth
        val db =
          if (accepted && activeAuth.currentUser != null) {
            FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
          } else {
            null
          }
        StartupBootstrapState(
          legalAccepted = accepted,
          auth = activeAuth,
          prewarmedDb = db,
        )
      }
    resolvedAuth = bootstrap.auth
    if (bootstrap.prewarmedDb != null) {
      prewarmedDb = bootstrap.prewarmedDb
    }
    hasAcceptedLegal = bootstrap.legalAccepted
    if (!bootstrap.legalAccepted) {
      delay(1200L)
      withContext(Dispatchers.IO) {
        configureAppCheck(context.applicationContext, (context as? Activity)?.intent)
        runCatching {
          ResourcesCompat.getFont(context, R.font.inter)
          ResourcesCompat.getFont(context, R.font.playfair_display)
        }
      }
    }
  }

  val activeAuth = resolvedAuth
  val currentUser: FirebaseUser? by
    remember(activeAuth) {
      activeAuth?.authStateFlow() ?: flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = activeAuth?.currentUser)

  LaunchedEffect(hasAcceptedLegal, activeAuth) {
    val authInstance = activeAuth
    if (hasAcceptedLegal == true && authInstance != null && authInstance.currentUser == null) {
      withFrameNanos { }
      withFrameNanos { }
      delay(1500L)
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager.value,
        onAuthSuccess = {},
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  val legalAccepted = hasAcceptedLegal
  LaunchedEffect(user?.uid, legalAccepted) {
    if (legalAccepted == true && user != null && prewarmedDb == null) {
      prewarmedDb =
        withContext(Dispatchers.IO) {
          FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        }
    }
  }

  var backdropBokehIntensity by remember { mutableStateOf(1f) }
  TraomLiquidAmbientBackdrop(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopStart,
    bokehIntensity = backdropBokehIntensity,
  ) {
    if (legalAccepted == null) {
      Box(modifier = Modifier.fillMaxSize())
    } else if (!legalAccepted) {
      FirstInstallLegalConsentScreen(
        onAccepted = {
          hasAcceptedLegal = true
          scope.launch(Dispatchers.IO) { LegalConsentStore.markAccepted(context) }
        },
      )
    } else if (user == null) {
      SignInScreen(onAuthSuccess = {}, authScope = scope)
    } else {
      val readyDb = prewarmedDb
      if (readyDb == null) {
        Box(modifier = Modifier.fillMaxSize())
      } else {
        key(user.uid) {
          AuthenticatedTraomApp(
            firestoreDb = readyDb,
            currentUserId = user.uid,
            initialName = user.displayName ?: "TRAOM Explorer",
            initialEmail = user.email ?: "",
            pendingDeepLinkRoute = pendingDeepLinkRoute,
            onConsumeDeepLinkRoute = onConsumeDeepLinkRoute,
            pendingJoinInviteCode = pendingJoinInviteCode,
            onConsumeJoinInviteCode = onConsumeJoinInviteCode,
            onBackdropIntensityChange = { backdropBokehIntensity = it },
            onSignOut = {
              backdropBokehIntensity = 1f
              TraomBackgroundSyncScheduler.cancel(context)
              signOut(credentialManager.value, scope)
            },
          )
        }
      }
    }
  }
}

@Composable
private fun AuthenticatedTraomApp(
  firestoreDb: FirebaseFirestore,
  currentUserId: String,
  initialName: String,
  initialEmail: String,
  pendingDeepLinkRoute: StateFlow<String?>,
  onConsumeDeepLinkRoute: () -> Unit,
  pendingJoinInviteCode: StateFlow<String?>,
  onConsumeJoinInviteCode: () -> Unit,
  onBackdropIntensityChange: (Float) -> Unit,
  onSignOut: () -> Unit,
) {
  val viewModel: TraomViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            val banStore =
              object : CommunityBanStore {
                private val prefs by lazy {
                  app.getSharedPreferences("traom_community_moderation", Context.MODE_PRIVATE)
                }

                override fun getBanUntilMillis(uid: String): Long =
                  prefs.getLong("ban_until_$uid", 0L)

                override fun setBanUntilMillis(uid: String, untilMillis: Long) {
                  prefs.edit().putLong("ban_until_$uid", untilMillis).apply()
                }
              }
            TraomViewModel(
              repository = TraomRepository(firestoreDb),
              currentUserId = currentUserId,
              initialName = initialName,
              initialEmail = initialEmail,
              banStore = banStore,
            )
          }
        },
    )

  var secondaryStreamsReady by remember(currentUserId) { mutableStateOf(false) }
  LaunchedEffect(currentUserId) {
    withFrameNanos { }
    withFrameNanos { }
    delay(250L)
    secondaryStreamsReady = true
  }

  val pendingTripInvites by
    remember(viewModel, secondaryStreamsReady) {
      if (secondaryStreamsReady) viewModel.pendingTripInvites else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
  val appReleaseConfig by
    remember(viewModel, secondaryStreamsReady) {
      if (secondaryStreamsReady) viewModel.appReleaseConfig else flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = null)
  val isAppOwner = isAppOwnerEmail(initialEmail)
  val activeDisplayName by
    remember(viewModel, initialName, isAppOwner, secondaryStreamsReady) {
      if (!secondaryStreamsReady) {
        flowOf(if (isAppOwner) APP_OWNER_PUBLIC_ALIAS else initialName)
      } else {
        viewModel.userProfile
          .map { state ->
            if (isAppOwner) {
              APP_OWNER_PUBLIC_ALIAS
            } else {
              (state as? UiState.Success)?.data?.name?.ifBlank { initialName } ?: initialName
            }
          }
          .distinctUntilChanged()
      }
    }.collectAsStateWithLifecycle(initialValue = if (isAppOwner) APP_OWNER_PUBLIC_ALIAS else initialName)

  val context = LocalContext.current
  val myAdminRole by
    remember(firestoreDb, initialEmail, secondaryStreamsReady, isAppOwner) {
      if (isAppOwner) {
        flowOf(AdminRole.OWNER)
      } else if (!secondaryStreamsReady) {
        flowOf(AdminRole.NONE)
      } else {
        AdminCommandRepository.observeMyAdminRole(firestoreDb, initialEmail)
      }
    }.collectAsStateWithLifecycle(
      initialValue = if (isAppOwner) AdminRole.OWNER else AdminRole.NONE,
    )
  val detailStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  var isProfileSettingsOpen by remember { mutableStateOf(false) }
  LaunchedEffect(currentRoute) {
    if (currentRoute != TraomRoutes.PROFILE) {
      isProfileSettingsOpen = false
    }
  }
  val isSoftBackdropRoute =
    isProfileSettingsOpen ||
      currentRoute == TraomRoutes.DIRECT_CHAT ||
      currentRoute == TraomRoutes.DIRECT_MESSAGES ||
      currentRoute == TraomRoutes.TRIP_CHAT ||
      currentRoute == TraomRoutes.COMMUNITY ||
      currentRoute == TraomRoutes.SHARED_WALLET ||
      currentRoute == TraomRoutes.NOTIFICATIONS
  LaunchedEffect(isSoftBackdropRoute) {
    onBackdropIntensityChange(if (isSoftBackdropRoute) 0.24f else 1f)
  }
  DisposableEffect(Unit) {
    onDispose { onBackdropIntensityChange(1f) }
  }
  val snackbarHostState = remember { SnackbarHostState() }
  var showStoryDialogFromViewer by remember { mutableStateOf(false) }
  var globalTravelCircleTab by remember { mutableStateOf<TravelCircleTab?>(null) }
  var inspectingPublicProfile by remember { mutableStateOf<Pair<String, String>?>(null) }
  val openPublicProfile: (String, String) -> Unit = { uid, fallbackName ->
    val cleanUid = uid.trim()
    if (cleanUid.isNotEmpty()) {
      inspectingPublicProfile = cleanUid to fallbackName.trim()
    }
  }
  val pendingFollowRequests by
    remember(viewModel, secondaryStreamsReady) {
      if (secondaryStreamsReady) viewModel.pendingFollowRequests else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
  var notifiedInviteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
  var notifiedFollowRequestIds by remember { mutableStateOf<Set<String>>(emptySet()) }
  var activePopupLocationRequest by remember { mutableStateOf<LiveLocationRequest?>(null) }
  var notifiedOverdueTripKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
  var dismissedUpdateSignature by remember { mutableStateOf<String?>(null) }
  val allTripsState by
    remember(viewModel, secondaryStreamsReady) {
      if (secondaryStreamsReady) viewModel.trips else flowOf(UiState.Loading)
    }.collectAsStateWithLifecycle(initialValue = UiState.Loading)
  var hasRequestedNotificationPermission by remember { mutableStateOf(false) }
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        TraomBackgroundSyncScheduler.schedule(context)
        TraomFirebaseMessagingService.syncCurrentFcmToken(context)
      }
    }

  val isUserProfileReady by
    remember(viewModel, secondaryStreamsReady) {
      if (secondaryStreamsReady) {
        viewModel.userProfile.map { it is UiState.Success }.distinctUntilChanged()
      } else {
        flowOf(false)
      }
    }.collectAsStateWithLifecycle(initialValue = false)

  LaunchedEffect(currentUserId, isUserProfileReady) {
    withFrameNanos { }
    withFrameNanos { }
    delay(1500L)
    TraomBackgroundSyncScheduler.schedule(context)
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      TraomFirebaseMessagingService.syncCurrentFcmToken(context)
    }
  }

  LaunchedEffect(Unit) {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !hasRequestedNotificationPermission &&
        !TraomNotificationHelper.hasNotificationPermission(context)
    ) {
      withFrameNanos { }
      withFrameNanos { }
      delay(1600L)
      hasRequestedNotificationPermission = true
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  LaunchedEffect(appReleaseConfig) {
    val config = appReleaseConfig ?: return@LaunchedEffect
    if (!isAppUpdateAvailable(BuildConfig.VERSION_CODE, config)) return@LaunchedEffect
    val signature = buildAppUpdateSignature(config)
    val shouldNotify =
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val updatePrefs = context.getSharedPreferences("traom_app_updates", Context.MODE_PRIVATE)
        updatePrefs.getString("last_notified_signature", "") != signature
      }
    if (shouldNotify) {
      withFrameNanos { }
      withFrameNanos { }
      delay(900L)
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        context
          .getSharedPreferences("traom_app_updates", Context.MODE_PRIVATE)
          .edit()
          .putString("last_notified_signature", signature)
          .apply()
      }
      TraomNotificationHelper.showAppUpdateNotification(context, config)
    }
  }

  LaunchedEffect(pendingTripInvites) {
    val nextInvite = pendingTripInvites.firstOrNull { it.id !in notifiedInviteIds }
    if (nextInvite != null) {
      notifiedInviteIds = notifiedInviteIds + nextInvite.id
      val alreadyNotified =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
          val prefs =
            context.getSharedPreferences(
              TraomBackgroundNotificationWorker.PREFS_NAME,
              Context.MODE_PRIVATE,
            )
          val seen = prefs.getStringSet("notified_invite_ids", emptySet()).orEmpty()
          if (nextInvite.id in seen) {
            true
          } else {
            TraomBackgroundNotificationWorker.recordInviteNotified(context, nextInvite.id)
            false
          }
        }
      if (!alreadyNotified) {
        withFrameNanos { }
        withFrameNanos { }
        delay(650L)
        TraomNotificationHelper.showTripInviteNotification(context, nextInvite)
      }
    }
  }

  LaunchedEffect(pendingFollowRequests, currentUserId) {
    val nextReq =
      pendingFollowRequests.firstOrNull { req ->
        req.id.isNotBlank() &&
          req.followerUid.isNotBlank() &&
          req.followerUid != currentUserId &&
          req.id !in notifiedFollowRequestIds
      }
    if (nextReq != null) {
      notifiedFollowRequestIds = notifiedFollowRequestIds + nextReq.id
      val alreadyNotified =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
          val prefs =
            context.getSharedPreferences(
              TraomBackgroundNotificationWorker.PREFS_NAME,
              Context.MODE_PRIVATE,
            )
          val seen =
            prefs.getStringSet(
              TraomBackgroundNotificationWorker.KEY_NOTIFIED_FOLLOW_REQUESTS,
              emptySet(),
            ).orEmpty()
          if (nextReq.id in seen) {
            true
          } else {
            TraomBackgroundNotificationWorker.recordFollowRequestNotified(context, nextReq.id)
            false
          }
        }
      if (!alreadyNotified) {
        withFrameNanos { }
        withFrameNanos { }
        delay(650L)
        TraomNotificationHelper.showFollowRequestNotification(
          context = context,
          followerUid = nextReq.followerUid,
          followerName = nextReq.followerName,
        )
      }
    }
  }

  LaunchedEffect(allTripsState, currentUserId) {
    val loadedTrips = (allTripsState as? UiState.Success)?.data ?: return@LaunchedEffect
    val nextOverdue =
      loadedTrips.firstOrNull { trip ->
        trip.id.isNotBlank() &&
          trip.isPastEndDate() &&
          trip.overdueDailyAlertKey() !in notifiedOverdueTripKeys
      } ?: return@LaunchedEffect

    val overdueKey = nextOverdue.overdueDailyAlertKey()
    val daysPast = nextOverdue.daysPastEndDate() ?: 1
    notifiedOverdueTripKeys = notifiedOverdueTripKeys + overdueKey

    val alreadyNotifiedToday =
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val prefs =
          context.getSharedPreferences(
            TraomBackgroundNotificationWorker.PREFS_NAME,
            Context.MODE_PRIVATE,
          )
        val seen =
          prefs.getStringSet(
            TraomBackgroundNotificationWorker.KEY_NOTIFIED_OVERDUE_TRIPS,
            emptySet(),
          ).orEmpty()
        if (overdueKey in seen) {
          true
        } else {
          TraomBackgroundNotificationWorker.recordOverdueTripNotified(context, overdueKey)
          false
        }
      }

    if (!alreadyNotifiedToday) {
      withFrameNanos { }
      withFrameNanos { }
      delay(850L)
      TraomNotificationHelper.showTripEndDateReminderNotification(
        context = context,
        tripId = nextOverdue.id,
        tripName = nextOverdue.name,
        endDate = nextOverdue.endDate,
        daysPast = daysPast,
      )
    }
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { message -> snackbarHostState.showSnackbar(message) }
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  var isAppResumed by remember {
    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
  }
  val deepLinkRoute by pendingDeepLinkRoute.collectAsStateWithLifecycle()
  LaunchedEffect(deepLinkRoute, currentUserId) {
    val target = deepLinkRoute?.trim().orEmpty()
    if (target.isNotBlank()) {
      onConsumeDeepLinkRoute()
      runCatching {
        navController.navigate(target) { launchSingleTop = true }
      }
    }
  }
  DisposableEffect(lifecycleOwner, currentUserId) {
    val observer = LifecycleEventObserver { _, event ->
      val isRotating = (context as? Activity)?.isChangingConfigurations == true
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          isAppResumed = true
        }
        Lifecycle.Event.ON_STOP -> {
          isAppResumed = false
          if (!isRotating) {
            viewModel.setPresence(isOnline = false)
            TraomBackgroundSyncScheduler.scheduleQuickBackgroundCheck(context)
          }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      if ((context as? Activity)?.isChangingConfigurations != true) {
        viewModel.setPresence(isOnline = false, force = false)
      }
    }
  }

  // Isolated zero-UI observer so incoming Firestore community/story/trip streams never
  // force root Scaffold/NavHost recompositions during initial window SurfaceSyncGroup draw.
  TraomLiveNotificationWatchers(
    viewModel = viewModel,
    currentUserId = currentUserId,
    currentRoute = currentRoute,
    activeTripIdArg = backStackEntry?.arguments?.getString("tripId"),
    activePeerUidArg = backStackEntry?.arguments?.getString("peerUid"),
    isAppResumed = isAppResumed,
    onLiveLocationRequestReceived = { req ->
      activePopupLocationRequest = req
    },
  )
  LaunchedEffect(isAppResumed, currentUserId) {
    if (!isAppResumed) return@LaunchedEffect
    withFrameNanos { }
    withFrameNanos { }
    delay(1400L)
    viewModel.setPresence(isOnline = true, force = false)
    viewModel.refreshTravelerDirectory(force = false)
    while (isAppResumed) {
      delay(600_000L)
      viewModel.setPresence(isOnline = true, force = false)
    }
  }

  val density = LocalDensity.current
  val imeInsets = WindowInsets.ime
  val imeOpen by remember(imeInsets, density) { derivedStateOf { imeInsets.getBottom(density) > 0 } }
  val showBottomBar =
    !imeOpen &&
      !showStoryDialogFromViewer &&
      !isProfileSettingsOpen &&
      currentRoute in
      setOf(
        TraomRoutes.HOME,
        TraomRoutes.TRIPS,
        TraomRoutes.DIRECT_MESSAGES,
        TraomRoutes.COMMUNITY,
        TraomRoutes.PROFILE,
      )

  val selectedTab =
    when (currentRoute) {
      TraomRoutes.TRIPS -> BottomNavTab.TRIPS
      TraomRoutes.DIRECT_MESSAGES -> BottomNavTab.CHATS
      TraomRoutes.COMMUNITY -> BottomNavTab.COMMUNITY
      TraomRoutes.PROFILE -> BottomNavTab.PROFILE
      else -> BottomNavTab.HOME
    }

  fun navigateSafe(route: String) {
    navController.navigate(route) { launchSingleTop = true }
  }

  val ioScope = rememberCoroutineScope()
  val notificationReadStore = remember(context) { NotificationReadStore(context) }
  var seenNotificationIds by remember(currentUserId) { mutableStateOf<Set<String>>(emptySet()) }
  LaunchedEffect(currentUserId, notificationReadStore) {
    withFrameNanos { }
    seenNotificationIds =
      withContext(Dispatchers.IO) {
        notificationReadStore.getSeenIds(currentUserId)
      }
  }
  val openDirectChat: (String, String) -> Unit = { peerUid, peerName ->
    inspectingPublicProfile = null
    globalTravelCircleTab = null
    navigateSafe(TraomRoutes.directChat(peerUid, peerName))
  }

  fun navigateToTab(tab: BottomNavTab) {
    val target =
      when (tab) {
        BottomNavTab.HOME -> TraomRoutes.HOME
        BottomNavTab.TRIPS -> TraomRoutes.TRIPS
        BottomNavTab.CHATS -> TraomRoutes.DIRECT_MESSAGES
        BottomNavTab.COMMUNITY -> TraomRoutes.COMMUNITY
        BottomNavTab.PROFILE -> TraomRoutes.PROFILE
      }
    if (currentRoute == target) return
    if (tab == BottomNavTab.HOME) {
      if (!navController.popBackStack(TraomRoutes.HOME, inclusive = false)) {
        navController.navigate(TraomRoutes.HOME) { launchSingleTop = true }
      }
    } else {
      navController.navigate(target) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }
  }

  val tabBottomModifier =
    if (imeOpen) Modifier else Modifier.navigationBarsPadding().padding(bottom = 90.dp)

  val isOnline = rememberIsOnline()

  var pendingExploreItinerary by remember(currentUserId) { mutableStateOf<Pair<String, List<String>>?>(null) }

  Scaffold(
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier =
          Modifier.then(
              if (showBottomBar) {
                tabBottomModifier
              } else {
                Modifier.navigationBarsPadding().imePadding()
              }
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
      ) { data ->
        Snackbar(
          snackbarData = data,
          shape = RoundedCornerShape(14.dp),
          containerColor = TraomSurfaceElevated,
          contentColor = TraomTextPrimary,
          actionColor = TraomGold,
        )
      }
    },
  ) { _ ->
    Box(modifier = Modifier.fillMaxSize()) {
      val topLevelTabRoutes =
        remember {
          setOf(
            TraomRoutes.HOME,
            TraomRoutes.TRIPS,
            TraomRoutes.DIRECT_MESSAGES,
            TraomRoutes.COMMUNITY,
            TraomRoutes.PROFILE,
          )
        }
      NavHost(
        navController = navController,
        startDestination = TraomRoutes.HOME,
        enterTransition = {
          val targetRoute = targetState.destination.route
          if (targetRoute in topLevelTabRoutes && initialState.destination.route in topLevelTabRoutes) {
            fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
              scaleIn(initialScale = 0.975f, animationSpec = tween(240, easing = FastOutSlowInEasing))
          } else {
            slideInHorizontally(
              initialOffsetX = { (it * 0.16f).toInt() },
              animationSpec = tween(300, easing = FastOutSlowInEasing),
            ) +
              scaleIn(initialScale = 0.955f, animationSpec = tween(300, easing = FastOutSlowInEasing)) +
              fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing))
          }
        },
        exitTransition = {
          val targetRoute = targetState.destination.route
          if (targetRoute in topLevelTabRoutes && initialState.destination.route in topLevelTabRoutes) {
            fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing))
          } else {
            slideOutHorizontally(
              targetOffsetX = { -(it * 0.08f).toInt() },
              animationSpec = tween(260, easing = FastOutSlowInEasing),
            ) +
              scaleOut(targetScale = 0.97f, animationSpec = tween(260, easing = FastOutSlowInEasing)) +
              fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
          }
        },
        popEnterTransition = {
          slideInHorizontally(
            initialOffsetX = { -(it * 0.08f).toInt() },
            animationSpec = tween(260, easing = FastOutSlowInEasing),
          ) +
            scaleIn(initialScale = 0.97f, animationSpec = tween(260, easing = FastOutSlowInEasing)) +
            fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing))
        },
        popExitTransition = {
          slideOutHorizontally(
            targetOffsetX = { (it * 0.16f).toInt() },
            animationSpec = tween(260, easing = FastOutSlowInEasing),
          ) +
            scaleOut(targetScale = 0.955f, animationSpec = tween(260, easing = FastOutSlowInEasing)) +
            fadeOut(animationSpec = tween(190, easing = FastOutSlowInEasing))
        },
        modifier = Modifier.fillMaxSize(),
      ) {
        composable(TraomRoutes.HOME) {
          val profileState by
            remember(viewModel, secondaryStreamsReady) {
              if (secondaryStreamsReady) viewModel.userProfile else flowOf(UiState.Loading)
            }.collectAsStateWithLifecycle(initialValue = UiState.Loading)
          val tripsState by
            remember(viewModel, secondaryStreamsReady) {
              if (secondaryStreamsReady) viewModel.trips else flowOf(UiState.Loading)
            }.collectAsStateWithLifecycle(initialValue = UiState.Loading)
          val travelStories by
            remember(viewModel, secondaryStreamsReady) {
              if (secondaryStreamsReady) viewModel.travelStories else flowOf(emptyList())
            }.collectAsStateWithLifecycle(initialValue = emptyList())
          var homeUnreadNotifications by remember(currentUserId) { mutableIntStateOf(0) }
          val latestSeenIds by rememberUpdatedState(seenNotificationIds)
          LaunchedEffect(viewModel, currentUserId, seenNotificationIds) {
            // Defer attaching extra notification badge streams until after initial SurfaceSyncGroup draw.
            withFrameNanos { }
            withFrameNanos { }
            delay(1200L)
            combine(
              combine(
                viewModel.pendingFollowRequests,
                viewModel.pendingTripInvites,
                viewModel.directChats,
              ) { follows, invites, chats -> Triple(follows, invites, chats) },
              combine(
                viewModel.travelStories,
                viewModel.trips,
                viewModel.discoverableTravelers,
              ) { stories, tripsSt, travelers -> Triple(stories, tripsSt, travelers) },
              viewModel.communityPosts,
            ) { left, right, posts -> Triple(left, right, posts) }
              .collect { (left, right, posts) ->
                val (follows, invites, chats) = left
                val (stories, tripsSt, travelers) = right
                val count =
                  withContext(Dispatchers.Default) {
                    val allTrips = (tripsSt as? UiState.Success)?.data.orEmpty()
                    val byUid = travelers.associateBy { it.uid.ifBlank { it.id } }
                    val items =
                      buildInAppNotifications(
                        currentUserId = currentUserId,
                        pendingFollowRequests = follows,
                        pendingTripInvites = invites,
                        directChats = chats,
                        stories = stories,
                        trips = allTrips,
                        travelersByUid = byUid,
                        communityPosts = posts,
                      )
                    countUnreadNotifications(items, latestSeenIds)
                  }
                homeUnreadNotifications = count
              }
          }
          HomeDashboardScreen(
            modifier = tabBottomModifier,
            profileState = profileState,
            tripsState = tripsState,
            travelStories = travelStories,
            onOpenProfile = { navigateToTab(BottomNavTab.PROFILE) },
            onOpenTrips = { navigateToTab(BottomNavTab.TRIPS) },
            onOpenTripDetails = { tripId -> navigateSafe(TraomRoutes.tripDetails(tripId)) },
            onCreateGroup = { navigateSafe(TraomRoutes.createGroup()) },
            onOpenSharedWallet = { tripId ->
              navigateSafe(TraomRoutes.sharedWallet(tripId, expensesMode = false))
            },
            onOpenExpenses = { tripId ->
              navigateSafe(TraomRoutes.sharedWallet(tripId, expensesMode = true))
            },
            onOpenBudgetEstimator = { navigateSafe(TraomRoutes.budgetEstimator()) },
            onOpenLiveLocation = { tripId -> navigateSafe(TraomRoutes.liveLocation(tripId)) },
            onOpenExplore = { navigateSafe(TraomRoutes.EXPLORE) },
            onOpenTripChat = { tripId -> navigateSafe(TraomRoutes.tripChat(tripId)) },
            onOpenCommunity = { navigateToTab(BottomNavTab.COMMUNITY) },
            onOpenFeedback = { navigateSafe(TraomRoutes.FEEDBACK) },
            onWatchStory = { index -> navigateSafe(TraomRoutes.storyViewer(index)) },
            onPublishStory = {
              authorName,
              location,
              caption,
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
              musicClipDurationMs ->
              viewModel.publishTravelStory(
                authorName = authorName,
                location = location,
                caption = caption,
                moodTag = moodTag,
                coverKey = coverKey,
                photoBase64 = photoBase64,
                musicTitle = musicTitle,
                musicArtist = musicArtist,
                mediaType = mediaType,
                videoBase64 = videoBase64,
                localVideoUri = localVideoUri,
                musicUri = musicUri,
                musicStyle = musicStyle,
                musicStartMs = musicStartMs,
                muteOriginalAudio = muteOriginalAudio,
                musicLyricLine = musicLyricLine,
                musicClipDurationMs = musicClipDurationMs,
              )
            },
            currentUserId = currentUserId,
            pendingInvites = pendingTripInvites,
            onOpenAddStory = { showStoryDialogFromViewer = true },
            displayNameOverride = if (isAppOwner) APP_OWNER_PUBLIC_ALIAS else "",
            onAcceptInvite = { invite ->
              viewModel.acceptTripInvitation(invite) { tripId ->
                navigateSafe(TraomRoutes.tripChat(tripId))
              }
            },
            onDeclineInvite = { invite -> viewModel.declineTripInvitation(invite) },
            onMarkTripCompleted = { trip -> viewModel.markTripCompleted(trip) },
            onExtendTripEndDate = { trip, newEndDate -> viewModel.extendTripEndDate(trip, newEndDate) },
            unreadNotificationCount = homeUnreadNotifications,
            onOpenNotifications = { navigateSafe(TraomRoutes.NOTIFICATIONS) },
          )
        }

        composable(TraomRoutes.TRIPS) {
          val tripsState by viewModel.trips.collectAsStateWithLifecycle()
          val incomingJoinCode by pendingJoinInviteCode.collectAsStateWithLifecycle()
          TripsScreen(
            modifier = tabBottomModifier,
            tripsState = tripsState,
            onOpenTripDetails = { tripId -> navigateSafe(TraomRoutes.tripDetails(tripId)) },
            onCreateGroup = { navigateSafe(TraomRoutes.createGroup()) },
            pendingInvites = pendingTripInvites,
            onAcceptInvite = { invite ->
              viewModel.acceptTripInvitation(invite) { tripId ->
                navigateSafe(TraomRoutes.tripChat(tripId))
              }
            },
            onDeclineInvite = { invite -> viewModel.declineTripInvitation(invite) },
            onPreviewInviteCode = { code, cb -> viewModel.previewInviteCode(code, cb) },
            onJoinTripByCode = { code ->
              viewModel.joinTripByCode(code) { tripId ->
                navigateSafe(TraomRoutes.tripChat(tripId))
              }
            },
            currentUserId = currentUserId,
            onDeleteTrip = { trip -> viewModel.deleteTrip(trip) },
            initialJoinCode = incomingJoinCode.orEmpty(),
            onConsumeInitialJoinCode = onConsumeJoinInviteCode,
            onMarkTripCompleted = { trip -> viewModel.markTripCompleted(trip) },
            onExtendTripEndDate = { trip, newEndDate -> viewModel.extendTripEndDate(trip, newEndDate) },
          )
        }

        composable(
          route = TraomRoutes.CREATE_GROUP,
          arguments =
            listOf(
              navArgument("destination") {
                type = NavType.StringType
                defaultValue = ""
              },
              navArgument("budget") {
                type = NavType.StringType
                defaultValue = "0"
              },
              navArgument("currency") {
                type = NavType.StringType
                defaultValue = "INR"
              },
              navArgument("days") {
                type = NavType.StringType
                defaultValue = "0"
              },
              navArgument("vibe") {
                type = NavType.StringType
                defaultValue = ""
              },
            ),
        ) { backStackEntry ->
          val travelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
          val myFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()
          val blockedUids by viewModel.blockedUids.collectAsStateWithLifecycle()
          val isCreatingTrip by viewModel.isCreatingTrip.collectAsStateWithLifecycle()
          var createTripError by remember { mutableStateOf<String?>(null) }
          val initialDest = backStackEntry.arguments?.getString("destination").orEmpty()
          val initialBudget = backStackEntry.arguments?.getString("budget")?.toDoubleOrNull() ?: 0.0
          val initialCurr = backStackEntry.arguments?.getString("currency").orEmpty().ifBlank { "INR" }
          val initialDays = backStackEntry.arguments?.getString("days")?.toIntOrNull() ?: 0
          val initialVibe = backStackEntry.arguments?.getString("vibe").orEmpty()
          val matchedItinerarySteps =
            remember(pendingExploreItinerary, initialDest) {
              val draft = pendingExploreItinerary
              val cleanInit = initialDest.trim()
              val cleanDraft = draft?.first?.trim().orEmpty()
              if (
                draft != null &&
                draft.second.isNotEmpty() &&
                (cleanDraft.equals(cleanInit, ignoreCase = true) ||
                  (cleanInit.isNotBlank() && cleanDraft.contains(cleanInit.substringBefore(",").trim(), ignoreCase = true)))
              ) {
                draft.second
              } else {
                emptyList()
              }
            }
          CreateGroupScreen(
            currentUserId = currentUserId,
            travelers = travelers,
            initialDestination = initialDest,
            initialBudget = initialBudget,
            initialCurrency = initialCurr,
            initialDays = initialDays,
            initialVibe = initialVibe,
            attachedItinerarySteps = matchedItinerarySteps,
            onOpenBudgetEstimator = { destText ->
              navigateSafe(TraomRoutes.budgetEstimator(destText))
            },
            isCreating = isCreatingTrip,
            createErrorMessage = createTripError,
            onClearCreateError = { createTripError = null },
            myFollowers = myFollowers,
            blockedUids = blockedUids.toSet(),
            onOpenTravelCircle = { globalTravelCircleTab = TravelCircleTab.FIND },
            onBack = {
              pendingExploreItinerary = null
              navController.popBackStack()
            },
            onCreateTrip = {
              name,
              destination,
              startDate,
              endDate,
              tripType,
              currency,
              coverKey,
              selectedMemberUids,
              shareLiveLocation,
              adminOnlyChat,
              estimatedBudget,
              photoBase64,
              pinnedItinerarySteps ->
              createTripError = null
              viewModel.createTrip(
                name = name,
                destination = destination,
                startDate = startDate,
                endDate = endDate,
                tripType = tripType,
                currency = currency,
                coverKey = coverKey,
                selectedMemberUids = selectedMemberUids,
                shareLiveLocation = shareLiveLocation,
                adminOnlyChat = adminOnlyChat,
                estimatedBudget = estimatedBudget,
                photoBase64 = photoBase64,
                creatorName = activeDisplayName,
                pinnedItinerarySteps = pinnedItinerarySteps,
                onCreated = { tripId ->
                  pendingExploreItinerary = null
                  createTripError = null
                  navController.popBackStack()
                  navigateSafe(TraomRoutes.tripChat(tripId))
                },
                onError = { msg -> createTripError = msg },
              )
            },
          )
        }

        composable(
          route = TraomRoutes.BUDGET_ESTIMATOR,
          arguments =
            listOf(
              navArgument("destination") {
                type = NavType.StringType
                defaultValue = ""
              }
            ),
        ) { backStackEntry ->
          val budgetEstimates by viewModel.budgetEstimates.collectAsStateWithLifecycle()
          val tripsState by viewModel.trips.collectAsStateWithLifecycle()
          val activeTrips = (tripsState as? UiState.Success)?.data.orEmpty()
          val initialDest = backStackEntry.arguments?.getString("destination").orEmpty()
          BudgetEstimatorScreen(
            savedEstimates = budgetEstimates,
            initialDestination = initialDest,
            activeTrips = activeTrips,
            onBack = { navController.popBackStack() },
            onPlanTripWithBudget = { destName, totalAmount, curr, tripDays, vibe ->
              navigateSafe(
                TraomRoutes.createGroup(
                  destination = destName,
                  budget = totalAmount,
                  currency = curr,
                  days = tripDays,
                  vibe = vibe,
                )
              )
            },
            onSaveEstimate = {
              title,
              destination,
              days,
              travelersCount,
              transport,
              stay,
              food,
              activities,
              buffer,
              currency ->
              viewModel.saveBudgetEstimate(
                title,
                destination,
                days,
                travelersCount,
                transport,
                stay,
                food,
                activities,
                buffer,
                currency,
              )
            },
            onDeleteEstimate = { viewModel.deleteBudgetEstimate(it) },
            onOpenExplore = { navigateSafe(TraomRoutes.EXPLORE) },
          )
        }

        composable(TraomRoutes.EXPLORE) {
          val savedItineraries by viewModel.savedItineraries.collectAsStateWithLifecycle()
          val exploreProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
          val exploreTripsState by viewModel.trips.collectAsStateWithLifecycle()
          val activeExploreTrips =
            remember(exploreTripsState) {
              (exploreTripsState as? UiState.Success)?.data.orEmpty().filter { it.status == "active" }
            }
          val currentFeaturedDest = (exploreProfileState as? UiState.Success)?.data?.featuredDestination.orEmpty()
          ExploreScreen(
            onBack = { navController.popBackStack() },
            onCreateGroup = { destName, budgetInr, tripDays, vibe, itinerarySteps ->
              pendingExploreItinerary =
                if (itinerarySteps.isNotEmpty()) destName to itinerarySteps else null
              navigateSafe(
                TraomRoutes.createGroup(
                  destination = destName,
                  budget = budgetInr,
                  currency = "INR",
                  days = tripDays,
                  vibe = vibe,
                )
              )
            },
            onOpenBudgetEstimator = { placeName ->
              navigateSafe(TraomRoutes.budgetEstimator(placeName))
            },
            savedItineraryIds = remember(savedItineraries) { savedItineraries.map { it.id }.toSet() },
            featuredDestination = currentFeaturedDest,
            onSaveToProfile = { placeName, photoUrl ->
              viewModel.setFeaturedDestinationPhoto(placeName, photoUrl)
            },
            onSaveItineraryToProfile = { place, photoUrl, onComplete ->
              viewModel.saveDestinationItinerary(
                placeId = place.id,
                placeName = place.name,
                region = place.region,
                bestSeason = place.bestSeason,
                budgetHint = "",
                highlight = place.highlight,
                coverKey = place.coverKey,
                photoUrl = photoUrl,
                itinerarySteps = place.itinerary,
                onComplete = onComplete,
              )
            },
            onRemoveItineraryFromProfile = { placeId, placeName, onComplete ->
              viewModel.removeSavedItinerary(placeId, placeName, onComplete)
            },
            activeTrips = activeExploreTrips,
            onPinItineraryToTrip = { tripId, tripName, steps ->
              viewModel.pinItineraryToTrip(tripId, tripName, steps)
            },
            onOpenTripChat = { tripId ->
              navigateSafe(TraomRoutes.tripChat(tripId))
            },
          )
        }

        composable(TraomRoutes.COMMUNITY) {
          val communityPosts by viewModel.communityPosts.collectAsStateWithLifecycle()
          val travelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
          val myFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()
          val myFollowing by viewModel.myFollowing.collectAsStateWithLifecycle()
          val blockedUids by viewModel.blockedUids.collectAsStateWithLifecycle()
          val followerUids by viewModel.followerUids.collectAsStateWithLifecycle()
          val followingUids by viewModel.followingUids.collectAsStateWithLifecycle()
          val communityBanUntilMillis by viewModel.communityBanUntilMillis.collectAsStateWithLifecycle()
          val lastModerationNotice by viewModel.lastModerationNotice.collectAsStateWithLifecycle()
          val mentionableUsers =
            remember(currentUserId, myFollowers, myFollowing, travelers, blockedUids) {
              com.example.ui.components.buildStoryMentionCandidates(
                currentUserId = currentUserId,
                followers = myFollowers,
                following = myFollowing,
                travelers = travelers,
                blockedUids = blockedUids.toSet(),
              )
            }
          CommunityChatScreen(
            modifier = tabBottomModifier,
            posts = communityPosts,
            currentUserName = activeDisplayName,
            currentUserId = currentUserId,
            travelers = travelers,
            mentionableUsers = mentionableUsers,
            communityBanUntilMillis = communityBanUntilMillis,
            lastModerationNotice = lastModerationNotice,
            onPublishPost = { authorName, tag, content, replyToId, replyToAuthorName, replyToContent, mentionedUserIds, mentionedUserNames ->
              viewModel.publishCommunityPost(
                authorName = authorName,
                tag = tag,
                content = content,
                replyToId = replyToId,
                replyToAuthorName = replyToAuthorName,
                replyToContent = replyToContent,
                mentionedUserIds = mentionedUserIds,
                mentionedUserNames = mentionedUserNames,
              )
            },
            onEditPost = { postId, tag, newContent, mentionedUserIds, mentionedUserNames ->
              viewModel.editCommunityPost(
                postId = postId,
                tag = tag,
                newContent = newContent,
                mentionedUserIds = mentionedUserIds,
                mentionedUserNames = mentionedUserNames,
              )
            },
            onMarkPostsSeen = { posts, viewerName ->
              viewModel.markCommunityPostsSeen(posts, viewerName)
            },
            onDeletePost = { viewModel.deleteCommunityPost(it) },
            onDeletePostsBatch = { viewModel.deleteCommunityPostsBatch(it) },
            onPurgeExpiredPosts = { viewModel.purgeExpiredCommunityPosts(it) },
            onReportPost = { post, reason, details, alsoBlock ->
              viewModel.submitContentReport(
                targetType = "community_post",
                targetId = post.id,
                targetAuthorUid = post.authorId,
                targetAuthorName = post.authorName,
                reason = reason,
                details = details,
                targetPreview = post.content,
                alsoBlockUser = alsoBlock,
              )
            },
            onBlockUser = { targetUid, targetName ->
              viewModel.blockUser(targetUid, targetName)
            },
            followerUids = followerUids,
            followingUids = followingUids,
            isAppOwner = isAppOwner,
            onFollowUser = { targetUid, targetName ->
              viewModel.followTraveler(targetUid, targetName, activeDisplayName)
            },
            onUnfollowUser = { targetUid, targetName ->
              viewModel.unfollowTraveler(targetUid, targetName)
            },
            onOpenTravelerProfile = openPublicProfile,
          )
        }

        composable(TraomRoutes.FEEDBACK) {
          val publicFeedback by viewModel.publicFeedback.collectAsStateWithLifecycle()
          FeedbackScreen(
            userName = activeDisplayName,
            currentUserId = currentUserId,
            isAppOwner = isAppOwner || myAdminRole.canModerate,
            publicFeedback = publicFeedback,
            onBack = { navController.popBackStack() },
            onSubmitFeedback = { userName, rating, category, message, onSubmitted ->
              viewModel.submitFeedback(userName, rating, category, message, onSubmitted)
            },
            onReplyToFeedback = { feedbackId, replyMsg, status, ownerName, onSuccess ->
              viewModel.replyToFeedback(feedbackId, replyMsg, status, ownerName, onSuccess)
            },
            onDeleteFeedback = { viewModel.deleteFeedback(it) },
          )
        }

        composable(TraomRoutes.PROFILE) {
          val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
          val tripsMetrics by
            remember(viewModel) {
              viewModel.trips
                .map { state ->
                  val list = (state as? UiState.Success)?.data.orEmpty()
                  list.size to list.count { it.status.equals("completed", ignoreCase = true) }
                }
                .distinctUntilChanged()
            }.collectAsStateWithLifecycle(initialValue = 0 to 0)
          val travelStories by viewModel.travelStories.collectAsStateWithLifecycle()
          val myStories =
            remember(travelStories, currentUserId) {
              travelStories.filter { it.authorId == currentUserId }
            }
          val budgetEstimates by viewModel.budgetEstimates.collectAsStateWithLifecycle()
          val savedItineraries by viewModel.savedItineraries.collectAsStateWithLifecycle()
          val blockedUids by viewModel.blockedUids.collectAsStateWithLifecycle()
          val travelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
          val myFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()
          val myFollowing by viewModel.myFollowing.collectAsStateWithLifecycle()
          val profilePendingFollowRequests by viewModel.pendingFollowRequests.collectAsStateWithLifecycle()
          val profileSentFollowRequests by viewModel.sentFollowRequests.collectAsStateWithLifecycle()
          val isDiscoverableInSearch by viewModel.isDiscoverableInSearch.collectAsStateWithLifecycle()
          ProfileSettingsScreen(
            modifier = if (isProfileSettingsOpen) Modifier else tabBottomModifier,
            onSettingsOpenChange = { isProfileSettingsOpen = it },
            profileState = profileState,
            tripsCount = tripsMetrics.first,
            completedTripsCount = tripsMetrics.second,
            estimatesCount = budgetEstimates.size,
            myStories = myStories,
            onOpenStory = { story ->
              val globalIdx = travelStories.indexOfFirst { it.id == story.id }.coerceAtLeast(0)
              navigateSafe(TraomRoutes.storyViewer(globalIdx))
            },
            onShareFirstStory = { showStoryDialogFromViewer = true },
            onSaveProfile = { name, phone, age, gender, status, photoBase64, upiId, emergencyContact, travelStyles, onSaved ->
              viewModel.updateProfile(
                name = name,
                phone = phone,
                age = age,
                gender = gender,
                status = status,
                photoBase64 = photoBase64,
                upiId = upiId,
                emergencyContact = emergencyContact,
                travelStyles = travelStyles,
                onSaved = onSaved,
              )
            },
            onSignOut = onSignOut,
            savedItineraries = savedItineraries,
            onRemoveSavedItinerary = { item ->
              viewModel.removeSavedItinerary(item.id, item.placeName)
            },
            onRemoveFeaturedPlace = { viewModel.clearFeaturedDestination() },
            onOpenFeedback = { navigateSafe(TraomRoutes.FEEDBACK) },
            isAppOwner = isAppOwner,
            adminRole = myAdminRole,
            appReleaseConfig = appReleaseConfig,
            onPublishAppUpdate = { code, verName, title, msg, whatsNew, url, force, onDone ->
              viewModel.publishAppReleaseConfig(
                latestVersionCode = code,
                latestVersionName = verName,
                title = title,
                message = msg,
                whatsNew = whatsNew,
                updateUrl = url,
                forceUpdate = force,
                onComplete = onDone,
              )
            },
            onClearAppUpdate = { onDone ->
              viewModel.clearAppReleaseNotice(onComplete = onDone)
            },
            blockedUids = blockedUids,
            travelers = travelers,
            onUnblockUser = { targetUid, targetName ->
              viewModel.unblockUser(targetUid, targetName)
            },
            onDeleteAccount = { onDone ->
              viewModel.deleteAccount { success, msg ->
                onDone(success, msg)
                if (success) {
                  android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                  onSignOut()
                }
              }
            },
            onUpdateCoverPhoto = { coverBase64 ->
              viewModel.updateCoverPhoto(coverBase64)
            },
            currentUserId = currentUserId,
            myFollowers = myFollowers,
            myFollowing = myFollowing,
            pendingFollowRequests = profilePendingFollowRequests,
            sentFollowRequests = profileSentFollowRequests,
            onFollowUser = { targetUid, targetName ->
              viewModel.followTraveler(targetUid, targetName, activeDisplayName)
            },
            onUnfollowUser = { targetUid, targetName ->
              viewModel.unfollowTraveler(targetUid, targetName)
            },
            onRemoveFollower = { followerUid, followerName ->
              viewModel.removeFollower(followerUid, followerName)
            },
            onAcceptFollowRequest = { followerUid, followerName ->
              viewModel.acceptFollowRequest(followerUid, followerName)
            },
            onDeclineFollowRequest = { followerUid, followerName ->
              viewModel.declineFollowRequest(followerUid, followerName)
            },
            onCancelFollowRequest = { targetUid, targetName ->
              viewModel.cancelFollowRequest(targetUid, targetName)
            },
            onSearchByTraomId = { query -> viewModel.searchTravelerByIdOnServer(query) },
            isDiscoverableInSearch = isDiscoverableInSearch,
            onToggleDiscoverableInSearch = { enabled ->
              viewModel.setDiscoverableInSearch(enabled)
            },
            onOpenTravelerProfile = openPublicProfile,
            onRefreshTraomId = { viewModel.refreshMyTraomId(userInitiated = true) },
            onOpenDirectChat = openDirectChat,
            onOpenOwnerCommandCenter = {
              if (myAdminRole.hasPanelAccess) {
                navigateSafe(TraomRoutes.OWNER_COMMAND_CENTER)
              }
            },
          )
        }

        composable(
          route = TraomRoutes.STORY_VIEWER,
          arguments = listOf(navArgument("initialIndex") { type = NavType.IntType }),
        ) { entry ->
          val travelStories by viewModel.travelStories.collectAsStateWithLifecycle()
          val travelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
          val followerUids by viewModel.followerUids.collectAsStateWithLifecycle()
          val followingUids by viewModel.followingUids.collectAsStateWithLifecycle()
          val initialIndex = entry.arguments?.getInt("initialIndex") ?: 0
          StoryViewerScreen(
            stories = travelStories,
            initialIndex = initialIndex,
            currentUserId = currentUserId,
            onClose = { navController.popBackStack() },
            onAddStoryClick = { showStoryDialogFromViewer = true },
            onDeleteStory = { storyId -> viewModel.deleteTravelStory(storyId) },
            onMarkViewed = { story -> viewModel.markStoryViewed(story, activeDisplayName) },
            onToggleLike = { story -> viewModel.toggleStoryLike(story, activeDisplayName) },
            onUpdateMusicStyle = { storyId, nextStyle -> viewModel.updateStoryMusicStyle(storyId, nextStyle) },
            onReportStory = { story, reason, details, alsoBlock ->
              viewModel.submitContentReport(
                targetType = "story",
                targetId = story.id,
                targetAuthorUid = story.authorId,
                targetAuthorName = story.authorName,
                reason = reason,
                details = details,
                targetPreview = story.caption.ifBlank { story.location },
                alsoBlockUser = alsoBlock,
              )
            },
            travelers = travelers,
            followerUids = followerUids,
            followingUids = followingUids,
            onFollowUser = { targetUid, targetName ->
              viewModel.followTraveler(targetUid, targetName, activeDisplayName)
            },
            onUnfollowUser = { targetUid, targetName ->
              viewModel.unfollowTraveler(targetUid, targetName)
            },
            onOpenTravelerProfile = openPublicProfile,
            onReshareStory = { originalStory, onDone ->
              viewModel.reshareTravelStory(
                originalStory = originalStory,
                authorName = activeDisplayName,
                onSuccess = onDone,
              )
            },
            onSendReaction = { story, emoji ->
              viewModel.sendStoryReaction(story = story, reactorName = activeDisplayName, emoji = emoji)
            },
            onSendReply = { story, message ->
              viewModel.sendStoryReply(story = story, replierName = activeDisplayName, message = message)
            },
            onOpenDirectChat = openDirectChat,
          )
        }

        composable(
          route = TraomRoutes.TRIP_DETAILS,
          arguments = listOf(navArgument("tripId") { type = NavType.StringType }),
        ) { entry ->
          val tripId = entry.arguments?.getString("tripId") ?: ""
          val detailVm =
            rememberTripDetailViewModel(
              tripId = tripId,
              currentUserId = currentUserId,
              viewModelStoreOwner = detailStoreOwner,
              snackbarHostState = snackbarHostState,
              travelersFlow = viewModel.discoverableTravelers,
            )
          val tripState by detailVm.trip.collectAsStateWithLifecycle()
          val sentInvites by detailVm.sentInvites.collectAsStateWithLifecycle()
          val packingItems by detailVm.packingItems.collectAsStateWithLifecycle()
          val tripMemories by detailVm.memories.collectAsStateWithLifecycle()
          val travelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
          val myFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()
          val followerUids by viewModel.followerUids.collectAsStateWithLifecycle()
          val followingUids by viewModel.followingUids.collectAsStateWithLifecycle()
          val blockedUids by viewModel.blockedUids.collectAsStateWithLifecycle()
          TripDetailsScreen(
            tripState = tripState,
            currentUserId = currentUserId,
            travelers = travelers,
            onBack = { navController.popBackStack() },
            onOpenChat = { navigateSafe(TraomRoutes.tripChat(tripId)) },
            onOpenWallet = {
              navigateSafe(TraomRoutes.sharedWallet(tripId, expensesMode = false))
            },
            onOpenExpenses = {
              navigateSafe(TraomRoutes.sharedWallet(tripId, expensesMode = true))
            },
            onOpenLiveLocation = { navigateSafe(TraomRoutes.liveLocation(tripId)) },
            onInviteMember = { trip, memberUid, senderName, recipientName ->
              detailVm.inviteMember(trip, memberUid, senderName, recipientName)
            },
            onUpdateSettings = { liveLoc, adminOnly -> detailVm.updateTripSettings(liveLoc, adminOnly) },
            onMarkCompleted = { detailVm.markCompleted() },
            currentUserName = activeDisplayName,
            sentInvites = sentInvites,
            onCancelInvite = { inviteId -> detailVm.cancelInvite(inviteId) },
            onRemoveMember = { trip, memberUid -> detailVm.removeMember(trip, memberUid) },
            onToggleMemberAdmin = { trip, memberUid, makeAdmin ->
              detailVm.setMemberAdminRole(trip, memberUid, makeAdmin)
            },
            onLeaveTrip = { trip ->
              detailVm.leaveTrip(trip) { navController.popBackStack(TraomRoutes.HOME, inclusive = false) }
            },
            onEnsureInviteCode = { trip, onReady -> detailVm.ensureInviteCode(trip, onReady) },
            onUpdateTripPhoto = { photoBase64 -> detailVm.updateTripPhoto(photoBase64) },
            onDeleteTrip = { trip ->
              detailVm.deleteTrip(trip) { navController.popBackStack(TraomRoutes.HOME, inclusive = false) }
            },
            myFollowers = myFollowers,
            followerUids = followerUids,
            followingUids = followingUids,
            blockedUids = blockedUids.toSet(),
            onFollowUser = { targetUid, targetName ->
              viewModel.followTraveler(targetUid, targetName, activeDisplayName)
            },
            onUnfollowUser = { targetUid, targetName ->
              viewModel.unfollowTraveler(targetUid, targetName)
            },
            onOpenTravelCircle = { globalTravelCircleTab = TravelCircleTab.FIND },
            packingItems = packingItems,
            onUpdateTripDetails = { name, destination, startDate, endDate, estimatedBudget ->
              detailVm.updateTripDetails(name, destination, startDate, endDate, estimatedBudget)
            },
            onUpdatePinnedItinerary = { steps -> detailVm.updateTripPinnedItinerary(steps) },
            onAddPackingItem = { title, category, assignedUid, assignedName ->
              val activeTrip = (tripState as? UiState.Success)?.data
              if (activeTrip != null) {
                detailVm.addPackingItem(activeTrip, title, category, assignedUid, assignedName)
              }
            },
            onAddStarterPackingItems = {
              val activeTrip = (tripState as? UiState.Success)?.data
              if (activeTrip != null) {
                detailVm.addStarterPackingItems(activeTrip)
              }
            },
            onTogglePackingItem = { item -> detailVm.togglePackingItem(item.id, !item.packed) },
            onDeletePackingItem = { itemId -> detailVm.deletePackingItem(itemId) },
            onOpenTravelerProfile = openPublicProfile,
            memories = tripMemories,
            onUploadMemory = { trip, encoded, caption, done ->
              detailVm.uploadTripMemory(
                trip = trip,
                uploaderName = activeDisplayName,
                photoBase64 = encoded,
                caption = caption,
                onDone = done,
              )
            },
            onDeleteMemory = { trip, memory -> detailVm.deleteTripMemory(trip, memory) },
            onUpdateSharedAlbumUrl = { trip, rawUrl, done ->
              detailVm.updateSharedAlbumUrl(trip, rawUrl, done)
            },
          )
        }

        composable(
          route = TraomRoutes.TRIP_CHAT,
          arguments = listOf(navArgument("tripId") { type = NavType.StringType }),
        ) { entry ->
          val tripId = entry.arguments?.getString("tripId") ?: ""
          val detailVm =
            rememberTripDetailViewModel(
              tripId = tripId,
              currentUserId = currentUserId,
              viewModelStoreOwner = detailStoreOwner,
              snackbarHostState = snackbarHostState,
              travelersFlow = viewModel.discoverableTravelers,
            )
          val tripState by detailVm.trip.collectAsStateWithLifecycle()
          val messages by detailVm.messages.collectAsStateWithLifecycle()
          val sentInvites by detailVm.sentInvites.collectAsStateWithLifecycle()
          val travelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
          val myFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()
          val followerUids by viewModel.followerUids.collectAsStateWithLifecycle()
          val followingUids by viewModel.followingUids.collectAsStateWithLifecycle()
          val blockedUids by viewModel.blockedUids.collectAsStateWithLifecycle()
          TripGroupChatScreen(
            tripState = tripState,
            messages = messages,
            currentUserId = currentUserId,
            currentUserName = activeDisplayName,
            travelers = travelers,
            sentInvites = sentInvites,
            onBack = { navController.popBackStack() },
            onSendMessage = { trip, sender, content, replyToId, replyToSenderName, replyToContent ->
              detailVm.sendMessage(
                trip = trip,
                senderName = sender,
                content = content,
                replyToId = replyToId,
                replyToSenderName = replyToSenderName,
                replyToContent = replyToContent,
              )
            },
            onEditMessage = { msgId, newContent -> detailVm.editMessage(msgId, newContent) },
            onMarkMessagesSeen = { msgs, viewerName -> detailVm.markMessagesSeen(msgs, viewerName) },
            onDeleteMessage = { msgId -> detailVm.deleteMessage(msgId) },
            onDeleteMessagesBatch = { msgIds -> detailVm.deleteMessagesBatch(msgIds) },
            onInviteMember = { trip, memberUid, senderName, recipientName ->
              detailVm.inviteMember(trip, memberUid, senderName, recipientName)
            },
            onCancelInvite = { inviteId -> detailVm.cancelInvite(inviteId) },
            onRemoveMember = { trip, memberUid -> detailVm.removeMember(trip, memberUid) },
            onToggleMemberAdmin = { trip, memberUid, makeAdmin ->
              detailVm.setMemberAdminRole(trip, memberUid, makeAdmin)
            },
            onLeaveTrip = { trip ->
              detailVm.leaveTrip(trip) { navController.popBackStack(TraomRoutes.HOME, inclusive = false) }
            },
            onEnsureInviteCode = { trip, onReady -> detailVm.ensureInviteCode(trip, onReady) },
            myFollowers = myFollowers,
            followerUids = followerUids,
            followingUids = followingUids,
            blockedUids = blockedUids.toSet(),
            onFollowUser = { targetUid, targetName ->
              viewModel.followTraveler(targetUid, targetName, activeDisplayName)
            },
            onUnfollowUser = { targetUid, targetName ->
              viewModel.unfollowTraveler(targetUid, targetName)
            },
            onOpenTravelCircle = { globalTravelCircleTab = TravelCircleTab.FIND },
            onSendPoll = { trip, senderName, question, options ->
              detailVm.sendTripPoll(trip, senderName, question, options)
            },
            onVotePoll = { messageId, optionIndex ->
              detailVm.voteOnTripPoll(messageId, optionIndex)
            },
            onOpenTravelerProfile = openPublicProfile,
          )
        }

        composable(
          route = TraomRoutes.SHARED_WALLET,
          arguments =
            listOf(
              navArgument("tripId") { type = NavType.StringType },
              navArgument("expensesMode") {
                type = NavType.BoolType
                defaultValue = false
              },
            ),
        ) { entry ->
          val tripId = entry.arguments?.getString("tripId") ?: "none"
          val expensesMode = entry.arguments?.getBoolean("expensesMode") ?: false
          val currentUserUpiId by
            remember(viewModel) {
              viewModel.userProfile
                .map { (it as? UiState.Success)?.data?.upiId.orEmpty() }
                .distinctUntilChanged()
            }.collectAsStateWithLifecycle(initialValue = "")
          if (tripId == "none") {
            SharedWalletScreen(
              tripState = UiState.Success(null),
              expenses = emptyList(),
              walletTransactions = emptyList(),
              walletPoolBalance = 0.0,
              settlements = emptyList(),
              currentUserId = currentUserId,
              currentUserName = activeDisplayName,
              currentUserUpiId = currentUserUpiId,
              onBack = { navController.popBackStack() },
              onAddExpense = { _, _, _, _, _, _, _, _ -> },
              onPayViaWallet = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
              onRecordSettlement = { _, _, _, _, _, _, _, _, _, _, _ -> },
              onSwitchToExpenses = { navigateToTab(BottomNavTab.TRIPS) },
              expensesMode = expensesMode,
              isAppAdmin = isAppOwner || myAdminRole != AdminRole.NONE,
            )
          } else {
            val detailVm =
              rememberTripDetailViewModel(
                tripId = tripId,
                currentUserId = currentUserId,
                viewModelStoreOwner = detailStoreOwner,
                snackbarHostState = snackbarHostState,
                travelersFlow = viewModel.discoverableTravelers,
              )
            val tripState by detailVm.trip.collectAsStateWithLifecycle()
            val expenses by detailVm.expenses.collectAsStateWithLifecycle()
            val walletTransactions by detailVm.walletTransactions.collectAsStateWithLifecycle()
            val walletPoolBalance by detailVm.walletPoolBalance.collectAsStateWithLifecycle()
            val settlements by detailVm.settlements.collectAsStateWithLifecycle()
            val travelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
            SharedWalletScreen(
              tripState = tripState,
              expenses = expenses,
              walletTransactions = walletTransactions,
              walletPoolBalance = walletPoolBalance,
              settlements = settlements,
              travelers = travelers,
              onOpenTravelerProfile = openPublicProfile,
              currentUserId = currentUserId,
              currentUserName = activeDisplayName,
              currentUserUpiId = currentUserUpiId,
              isAppAdmin = isAppOwner || myAdminRole != AdminRole.NONE,
              onBack = { navController.popBackStack() },
              onSyncMyUpi = { trip, displayName, upiId ->
                detailVm.syncMyUpiForTrip(trip, displayName, upiId)
              },
              onAddExpense = { trip, title, cat, amt, paidUid, paidName, splitUids, receiptBase64 ->
                detailVm.addExpense(
                  trip = trip,
                  title = title,
                  category = cat,
                  amount = amt,
                  paidByUid = paidUid,
                  paidByName = paidName,
                  splitAmongUids = splitUids,
                  receiptBase64 = receiptBase64,
                )
              },
              onUpdateExpense = { trip, expense, title, cat, amt, paidUid, paidName, splitUids, receiptBase64 ->
                detailVm.updateExpense(
                  trip = trip,
                  expense = expense,
                  title = title,
                  category = cat,
                  amount = amt,
                  paidByUid = paidUid,
                  paidByName = paidName,
                  splitAmongUids = splitUids,
                  receiptBase64 = receiptBase64,
                )
              },
              onDeleteExpense = { detailVm.deleteExpense(it) },
              onDeleteWalletTransaction = { detailVm.deleteWalletTransaction(it) },
              onToggleSettled = { detailVm.toggleSettled(it) },
              onPayViaWallet = {
                trip,
                actorName,
                title,
                cat,
                amount,
                channel,
                payeeName,
                payeeUpiId,
                splitUids,
                deductFromPool,
                upiTxnId,
                verificationSource,
                paidByUid,
                paidByName,
                receiptBase64,
                onSuccess,
                onFailure ->
                detailVm.payViaSharedWallet(
                  trip = trip,
                  actorName = actorName,
                  title = title,
                  category = cat,
                  amount = amount,
                  paymentChannel = channel,
                  payeeName = payeeName,
                  payeeUpiId = payeeUpiId,
                  splitAmongUids = splitUids,
                  deductFromPool = deductFromPool,
                  upiTxnId = upiTxnId,
                  verificationSource = verificationSource,
                  paidByUid = paidByUid,
                  paidByName = paidByName,
                  receiptBase64 = receiptBase64,
                  onSuccess = onSuccess,
                  onFailure = onFailure,
                )
              },
              onRecordSettlement = {
                trip,
                actorName,
                counterpartyUid,
                counterpartyName,
                amount,
                channel,
                payeeUpiId,
                upiTxnId,
                verificationSource,
                onSuccess,
                onFailure ->
                detailVm.recordWalletSettlement(
                  trip = trip,
                  actorName = actorName,
                  counterpartyUid = counterpartyUid,
                  counterpartyName = counterpartyName,
                  amount = amount,
                  paymentChannel = channel,
                  payeeUpiId = payeeUpiId,
                  upiTxnId = upiTxnId,
                  verificationSource = verificationSource,
                  onSuccess = onSuccess,
                  onFailure = onFailure,
                )
              },
              onTopUpPool = { trip, actorName, amount, channel, note ->
                detailVm.topUpSharedWallet(
                  trip = trip,
                  actorName = actorName,
                  amount = amount,
                  paymentChannel = channel,
                  note = note,
                )
              },
              onSwitchToExpenses = {
                navigateSafe(TraomRoutes.sharedWallet(tripId, expensesMode = true))
              },
              expensesMode = expensesMode,
            )
          }
        }

        composable(
          route = TraomRoutes.LIVE_LOCATION,
          arguments = listOf(navArgument("tripId") { type = NavType.StringType }),
        ) { entry ->
          val tripId = entry.arguments?.getString("tripId") ?: "none"
          val travelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
          if (tripId == "none") {
            LiveLocationScreen(
              tripState = UiState.Success(null),
              locations = emptyList(),
              travelers = travelers,
              currentUserName = activeDisplayName,
              currentUserId = currentUserId,
              onBack = { navController.popBackStack() },
              onPublishLocation = { _, _, _, _, _, _, _ -> },
            )
          } else {
            val detailVm =
              rememberTripDetailViewModel(
                tripId = tripId,
                currentUserId = currentUserId,
                viewModelStoreOwner = detailStoreOwner,
                snackbarHostState = snackbarHostState,
                travelersFlow = viewModel.discoverableTravelers,
              )
            val tripState by detailVm.trip.collectAsStateWithLifecycle()
            val locations by detailVm.locations.collectAsStateWithLifecycle()
            LiveLocationScreen(
              tripState = tripState,
              locations = locations,
              travelers = travelers,
              currentUserName = activeDisplayName,
              currentUserId = currentUserId,
              onBack = { navController.popBackStack() },
              onPublishLocation = { trip, name, lat, lng, acc, sharing, isManual ->
                detailVm.publishLocation(
                  trip = trip,
                  displayName = name,
                  latitude = lat,
                  longitude = lng,
                  accuracyMeters = acc,
                  isSharing = sharing,
                  isManualAction = isManual,
                )
              },
              onRequestMemberLocation = { trip, targetUid, targetName ->
                detailVm.requestMemberLiveLocation(
                  trip = trip,
                  requesterName = activeDisplayName,
                  targetUid = targetUid,
                  targetName = targetName,
                )
              },
            )
          }
        }

        composable(TraomRoutes.DIRECT_MESSAGES) {
          val threads by viewModel.directChats.collectAsStateWithLifecycle()
          val travelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
          val mutualUids by viewModel.mutualFollowerUids.collectAsStateWithLifecycle()
          val myFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()
          val travelersByUid = remember(travelers) { travelers.associateBy { it.uid.ifBlank { it.id } } }
          val mutualFriends =
            remember(mutualUids, travelersByUid, myFollowers) {
              mutualUids.map { uid ->
                travelersByUid[uid]
                  ?: myFollowers.firstOrNull { it.followerUid == uid }?.let { edge ->
                    val safeName = edge.followerName.ifBlank { "Traveler ${uid.take(5)}" }
                    TravelerBadge(
                      id = uid,
                      uid = uid,
                      name = safeName,
                      avatarInitials = safeName.take(2).uppercase(),
                    )
                  }
                  ?: TravelerBadge(id = uid, uid = uid, name = "Traveler ${uid.take(5)}", avatarInitials = "TR")
              }.sortedBy { it.name.lowercase() }
            }
          DirectMessagesInboxScreen(
            currentUserId = currentUserId,
            threads = threads,
            mutualFriends = mutualFriends,
            travelersByUid = travelersByUid,
            onBack = null,
            onOpenChat = { peerUid, peerName -> openDirectChat(peerUid, peerName) },
            onDeleteChats = { peerUids -> viewModel.deleteDirectChatsForMe(peerUids) },
            onOpenTravelCircle = { globalTravelCircleTab = TravelCircleTab.FIND },
            modifier = tabBottomModifier,
          )
        }

        composable(
          route = TraomRoutes.DIRECT_CHAT,
          arguments =
            listOf(
              navArgument("peerUid") { type = NavType.StringType },
              navArgument("peerName") {
                type = NavType.StringType
                defaultValue = ""
              },
            ),
        ) { entry ->
          val peerUid = entry.arguments?.getString("peerUid").orEmpty()
          val peerNameArg = entry.arguments?.getString("peerName").orEmpty()
          val travelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
          val mutualUids by viewModel.mutualFollowerUids.collectAsStateWithLifecycle()
          val directChats by viewModel.allDirectChats.collectAsStateWithLifecycle()
          val messagesFlow = remember(peerUid, viewModel) { viewModel.observeDirectMessagesForPeer(peerUid) }
          val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
          val activeThread =
            remember(directChats, currentUserId, peerUid) {
              val id = buildDirectChatId(currentUserId, peerUid)
              directChats.firstOrNull { it.id == id }
            }
          val peerBadge = remember(travelers, peerUid) { travelers.firstOrNull { it.uid == peerUid || it.id == peerUid } }
          val resolvedName = peerBadge?.name?.takeIf { it.isNotBlank() } ?: peerNameArg.ifBlank { "Traveler" }
          DirectChatConversationScreen(
            currentUserId = currentUserId,
            peerUid = peerUid,
            peerName = resolvedName,
            peerBadge = peerBadge,
            isMutualFriend = peerUid in mutualUids,
            messages = messages,
            onBack = { navController.popBackStack() },
            onSendMessage = { text, replyTarget ->
              val replySender =
                when {
                  replyTarget == null -> ""
                  replyTarget.senderId == currentUserId -> activeDisplayName.ifBlank { "You" }
                  else -> replyTarget.senderName.ifBlank { resolvedName }
                }
              viewModel.sendDirectMessage(
                peerUid = peerUid,
                peerName = resolvedName,
                myDisplayName = activeDisplayName,
                content = text,
                replyToId = replyTarget?.id.orEmpty(),
                replyToSenderName = replySender,
                replyToContent = replyTarget?.content.orEmpty(),
              )
            },
            onEditMessage = { msgId, newText, affectsLatest ->
              viewModel.editDirectMessage(
                peerUid = peerUid,
                messageId = msgId,
                newContent = newText,
                affectsLatestMessage = affectsLatest,
              )
            },
            onSetTyping = { isTyping -> viewModel.setDirectChatTyping(peerUid, isTyping) },
            onDeleteMessagesForMe = { ids -> viewModel.deleteDirectMessagesForMe(peerUid, ids) },
            onDeleteMessagesForEveryone = { ids, affectsLatest ->
              viewModel.deleteDirectMessagesForEveryone(peerUid, ids, affectsLatest)
            },
            onClearChat = { viewModel.clearDirectChatForMe(peerUid) },
            onDeleteChat = {
              viewModel.deleteDirectChatsForMe(listOf(peerUid)) {
                navController.popBackStack()
              }
            },
            onMarkRead = { viewModel.markDirectChatRead(peerUid) },
            chatThread = activeThread,
            onOpenPeerProfile = { openPublicProfile(peerUid, resolvedName) },
          )
        }

        composable(TraomRoutes.NOTIFICATIONS) {
          val pendingFollows by viewModel.pendingFollowRequests.collectAsStateWithLifecycle()
          val directChats by viewModel.directChats.collectAsStateWithLifecycle()
          val travelStories by viewModel.travelStories.collectAsStateWithLifecycle()
          val communityPosts by viewModel.communityPosts.collectAsStateWithLifecycle()
          val tripsState by viewModel.trips.collectAsStateWithLifecycle()
          val travelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
          val allTrips = (tripsState as? UiState.Success)?.data.orEmpty()
          val travelersByUid = remember(travelers) { travelers.associateBy { it.uid.ifBlank { it.id } } }
          val notifications =
            remember(
              currentUserId,
              pendingFollows,
              pendingTripInvites,
              directChats,
              travelStories,
              communityPosts,
              allTrips,
              travelersByUid,
            ) {
              buildInAppNotifications(
                currentUserId = currentUserId,
                pendingFollowRequests = pendingFollows,
                pendingTripInvites = pendingTripInvites,
                directChats = directChats,
                stories = travelStories,
                trips = allTrips,
                travelersByUid = travelersByUid,
                communityPosts = communityPosts,
              )
            }
          NotificationsCenterScreen(
            notifications = notifications,
            seenIds = seenNotificationIds,
            onBack = { navController.popBackStack() },
            onMarkAllRead = {
              val nonActionIds = notifications.filterNot { it.isActionableRequest }.map { it.id }
              if (nonActionIds.isNotEmpty()) {
                seenNotificationIds = (seenNotificationIds + nonActionIds).toList().takeLast(400).toSet()
                ioScope.launch(Dispatchers.IO) {
                  notificationReadStore.markSeen(currentUserId, nonActionIds)
                }
              }
            },
            onMarkSingleRead = { id ->
              seenNotificationIds = (seenNotificationIds + id).toList().takeLast(400).toSet()
              ioScope.launch(Dispatchers.IO) {
                notificationReadStore.markSeen(currentUserId, listOf(id))
              }
            },
            onAcceptFollowRequest = { uid, name -> viewModel.acceptFollowRequest(uid, name) },
            onDeclineFollowRequest = { uid, name -> viewModel.declineFollowRequest(uid, name) },
            onAcceptTripInvite = { invite ->
              viewModel.acceptTripInvitation(invite) { tripId ->
                navigateSafe(TraomRoutes.tripChat(tripId))
              }
            },
            onDeclineTripInvite = { invite -> viewModel.declineTripInvitation(invite) },
            onOpenDirectChat = { peerUid, peerName -> openDirectChat(peerUid, peerName) },
            onOpenStory = { storyId ->
              val grouped = com.example.ui.screens.groupStoriesByAuthor(travelStories)
              val groupIdx = grouped.indexOfFirst { group -> group.any { it.id == storyId } }.coerceAtLeast(0)
              navigateSafe(TraomRoutes.storyViewer(groupIdx))
            },
            onOpenTripDetail = { tripId -> navigateSafe(TraomRoutes.tripDetails(tripId)) },
            onOpenCommunity = { navigateToTab(BottomNavTab.COMMUNITY) },
          )
        }

        composable(TraomRoutes.OWNER_COMMAND_CENTER) {
          if (myAdminRole.hasPanelAccess) {
            val adminVm: AdminCommandViewModel =
              viewModel(
                viewModelStoreOwner = detailStoreOwner,
                key = "owner_command_center_${currentUserId}_${myAdminRole.code}",
                factory =
                  viewModelFactory {
                    initializer {
                      val app = checkNotNull(this[APPLICATION_KEY])
                      val adminDb =
                        FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                      AdminCommandViewModel(
                        repository = AdminCommandRepository(db = adminDb, auth = Firebase.auth),
                        actorRole = myAdminRole,
                      )
                    }
                  },
              )
            OwnerAdminCommandCenterScreen(
              viewModel = adminVm,
              appReleaseConfig = appReleaseConfig,
              onPublishAppUpdate = { code, verName, title, msg, whatsNew, url, force, onDone ->
                viewModel.publishAppReleaseConfig(
                  latestVersionCode = code,
                  latestVersionName = verName,
                  title = title,
                  message = msg,
                  whatsNew = whatsNew,
                  updateUrl = url,
                  forceUpdate = force,
                  onComplete = onDone,
                )
              },
              onClearAppUpdate = { onDone ->
                viewModel.clearAppReleaseNotice(onComplete = onDone)
              },
              onSendPreviewNotification = { previewConfig ->
                if (TraomNotificationHelper.hasNotificationPermission(context)) {
                  TraomNotificationHelper.showAppUpdateNotification(context, previewConfig)
                }
              },
              onOpenFeedback = { navigateSafe(TraomRoutes.FEEDBACK) },
              onBack = { navController.popBackStack() },
            )
          } else {
            LaunchedEffect(Unit) {
              navController.popBackStack()
            }
          }
        }
      }

      if (showBottomBar) {
        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
          TraomBottomBarWithUnreadBadge(
            viewModel = viewModel,
            selectedTab = selectedTab,
            onSelectTab = { tab -> navigateToTab(tab) },
          )
        }
      }

      TraomOfflineBanner(
        visible = !isOnline,
        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().zIndex(60f),
      )

      if (showStoryDialogFromViewer) {
        val storyFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()
        val storyFollowing by viewModel.myFollowing.collectAsStateWithLifecycle()
        val storyTravelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
        val storyBlockedUids by viewModel.blockedUids.collectAsStateWithLifecycle()
        val mentionCandidates =
          remember(currentUserId, storyFollowers, storyFollowing, storyTravelers, storyBlockedUids) {
            com.example.ui.components.buildStoryMentionCandidates(
              currentUserId = currentUserId,
              followers = storyFollowers,
              following = storyFollowing,
              travelers = storyTravelers,
              blockedUids = storyBlockedUids.toSet(),
            )
          }
        Box(modifier = Modifier.fillMaxSize().zIndex(50f)) {
          AddStoryDialog(
            useDialogWindow = false,
            mentionableUsers = mentionCandidates,
            onDismiss = { showStoryDialogFromViewer = false },
            onShareStory = {
              location,
              caption,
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
              musicClipDurationMs,
              mentionedUserIds,
              mentionedUserNames ->
              viewModel.publishTravelStory(
                authorName = activeDisplayName,
                location = location,
                caption = caption,
                moodTag = moodTag,
                coverKey = coverKey,
                photoBase64 = photoBase64,
                musicTitle = musicTitle,
                musicArtist = musicArtist,
                mediaType = mediaType,
                videoBase64 = videoBase64,
                localVideoUri = localVideoUri,
                musicUri = musicUri,
                musicStyle = musicStyle,
                musicStartMs = musicStartMs,
                muteOriginalAudio = muteOriginalAudio,
                musicLyricLine = musicLyricLine,
                musicClipDurationMs = musicClipDurationMs,
                mentionedUserIds = mentionedUserIds,
                mentionedUserNames = mentionedUserNames,
              )
              showStoryDialogFromViewer = false
            },
          )
        }
      }

      globalTravelCircleTab?.let { initialTab ->
        val circleFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()
        val circleFollowing by viewModel.myFollowing.collectAsStateWithLifecycle()
        val circlePendingRequests by viewModel.pendingFollowRequests.collectAsStateWithLifecycle()
        val circleSentRequests by viewModel.sentFollowRequests.collectAsStateWithLifecycle()
        val circleTravelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
        val circleBlockedUids by viewModel.blockedUids.collectAsStateWithLifecycle()
        LaunchedEffect(initialTab) {
          viewModel.refreshTravelerDirectory(force = false)
        }
        TravelCircleDialog(
          currentUserId = currentUserId,
          myFollowers = circleFollowers,
          myFollowing = circleFollowing,
          pendingFollowRequests = circlePendingRequests,
          sentFollowRequests = circleSentRequests,
          travelers = circleTravelers,
          blockedUids = circleBlockedUids.toSet(),
          initialTab = initialTab,
          onFollowUser = { targetUid, targetName ->
            viewModel.followTraveler(targetUid, targetName, activeDisplayName)
          },
          onUnfollowUser = { targetUid, targetName ->
            viewModel.unfollowTraveler(targetUid, targetName)
          },
          onRemoveFollower = { followerUid, followerName ->
            viewModel.removeFollower(followerUid, followerName)
          },
          onAcceptFollowRequest = { followerUid, followerName ->
            viewModel.acceptFollowRequest(followerUid, followerName)
          },
          onDeclineFollowRequest = { followerUid, followerName ->
            viewModel.declineFollowRequest(followerUid, followerName)
          },
          onCancelFollowRequest = { targetUid, targetName ->
            viewModel.cancelFollowRequest(targetUid, targetName)
          },
          onOpenTravelerProfile = openPublicProfile,
          onSearchByTraomId = { query -> viewModel.searchTravelerByIdOnServer(query) },
          isAppOwner = isAppOwner,
          onOpenDirectChat = openDirectChat,
          onDismiss = { globalTravelCircleTab = null },
        )
      }

      inspectingPublicProfile?.let { (targetUid, fallbackName) ->
        val allTravelers by viewModel.discoverableTravelers.collectAsStateWithLifecycle()
        val allStories by viewModel.travelStories.collectAsStateWithLifecycle()
        val allCommunityPosts by viewModel.communityPosts.collectAsStateWithLifecycle()
        val tripsState by viewModel.trips.collectAsStateWithLifecycle()
        val followerUids by viewModel.followerUids.collectAsStateWithLifecycle()
        val followingUids by viewModel.followingUids.collectAsStateWithLifecycle()
        val requestedFollowingUids by viewModel.requestedFollowingUids.collectAsStateWithLifecycle()
        val pendingFollowerUids by viewModel.pendingFollowerUids.collectAsStateWithLifecycle()
        val selfProfileState by viewModel.userProfile.collectAsStateWithLifecycle()

        val isSelfProfile = targetUid == currentUserId
        val matchedBadge =
          remember(allTravelers, targetUid) {
            allTravelers.firstOrNull { it.uid == targetUid || it.id == targetUid }
          }
        val selfProfile = (selfProfileState as? UiState.Success)?.data
        val resolvedTraveler =
          remember(matchedBadge, selfProfile, isSelfProfile, targetUid, fallbackName) {
            if (isSelfProfile && selfProfile != null) {
              val displayName = selfProfile.name.ifBlank { matchedBadge?.name.orEmpty().ifBlank { fallbackName.ifBlank { "TRAOM Explorer" } } }
              TravelerBadge(
                id = targetUid,
                uid = targetUid,
                name = displayName,
                traomId = selfProfile.traomId.ifBlank { matchedBadge?.traomId.orEmpty() },
                avatarInitials = selfProfile.avatarInitials.ifBlank { displayName.take(2).uppercase() },
                status = selfProfile.status.ifBlank { matchedBadge?.status.orEmpty() },
                photoBase64 = selfProfile.photoBase64.ifBlank { matchedBadge?.photoBase64.orEmpty() },
                coverPhotoBase64 = selfProfile.coverPhotoBase64.ifBlank { matchedBadge?.coverPhotoBase64.orEmpty() },
                featuredDestination = selfProfile.featuredDestination.ifBlank { matchedBadge?.featuredDestination.orEmpty() },
                discoverable = matchedBadge?.discoverable ?: true,
                isOnline = true,
                lastActiveAt = matchedBadge?.lastActiveAt,
              )
            } else {
              matchedBadge
                ?: TravelerBadge(
                  id = targetUid,
                  uid = targetUid,
                  name = fallbackName.ifBlank { "TRAOM Explorer" },
                  avatarInitials = fallbackName.trim().take(2).uppercase().ifBlank { "TR" },
                )
            }
          }
        val targetStories =
          remember(allStories, targetUid) {
            allStories.filter { it.authorId == targetUid }
          }
        val targetPosts =
          remember(allCommunityPosts, targetUid) {
            allCommunityPosts.filter { it.authorId == targetUid && !it.isExpired() }
          }
        val mutualTripsCount =
          remember(tripsState, targetUid, currentUserId) {
            val allTrips = (tripsState as? UiState.Success)?.data.orEmpty()
            allTrips.count { trip -> targetUid in trip.memberUids && currentUserId in trip.memberUids }
          }
        val targetFollowing = targetUid in followingUids
        val targetFollowsMe = targetUid in followerUids
        val targetFollowRequested = targetUid in requestedFollowingUids
        val targetHasIncomingRequest = targetUid in pendingFollowerUids
        val resolvedName = resolvedTraveler.name.ifBlank { fallbackName.ifBlank { "TRAOM Explorer" } }

        TravelerMiniProfileDialog(
          traveler = resolvedTraveler,
          isSelf = isSelfProfile,
          isFollowing = targetFollowing,
          isFollowRequested = targetFollowRequested,
          followsMe = targetFollowsMe,
          hasIncomingFollowRequest = targetHasIncomingRequest,
          isAppOwner = isAppOwner,
          onSendDirectMessage =
            if (!isSelfProfile && targetFollowing && targetFollowsMe) {
              { openDirectChat(targetUid, resolvedName) }
            } else {
              null
            },
          onToggleFollow = {
            when {
              targetFollowing -> viewModel.unfollowTraveler(targetUid, resolvedName)
              targetFollowRequested -> viewModel.cancelFollowRequest(targetUid, resolvedName)
              else -> viewModel.followTraveler(targetUid, resolvedName, activeDisplayName)
            }
          },
          onAcceptFollowRequest =
            if (targetHasIncomingRequest) {
              { viewModel.acceptFollowRequest(targetUid, resolvedName) }
            } else {
              null
            },
          onDeclineFollowRequest =
            if (targetHasIncomingRequest) {
              { viewModel.declineFollowRequest(targetUid, resolvedName) }
            } else {
              null
            },
          onRemoveFollower =
            if (targetFollowsMe) {
              { viewModel.removeFollower(targetUid, resolvedName) }
            } else {
              null
            },
          activeStories = targetStories,
          recentCommunityPosts = targetPosts,
          mutualTripsCount = mutualTripsCount,
          onOpenStory = { story ->
            val storyIdx = allStories.indexOfFirst { it.id == story.id }.coerceAtLeast(0)
            inspectingPublicProfile = null
            globalTravelCircleTab = null
            navigateSafe(TraomRoutes.storyViewer(storyIdx))
          },
          onReportUser = { reason, details, alsoBlock ->
            viewModel.submitContentReport(
              targetType = "user",
              targetId = targetUid,
              targetAuthorUid = targetUid,
              targetAuthorName = resolvedName,
              reason = reason,
              details = details,
              targetPreview = resolvedTraveler.status,
              alsoBlockUser = alsoBlock,
            )
          },
          onBlockUser = {
            viewModel.blockUser(targetUid, resolvedName)
          },
          onDismiss = { inspectingPublicProfile = null },
        )
      }

      val popupLocReq = activePopupLocationRequest
      if (popupLocReq != null) {
        val requesterLabel = popupLocReq.requesterName.ifBlank { "A crew member" }
        val tripLabel = popupLocReq.tripName.ifBlank { "your active trip" }
        AlertDialog(
          onDismissRequest = { activePopupLocationRequest = null },
          properties = TraomDialogProperties,
          modifier = Modifier.traomDialogModifier().testTag("live_location_request_popup_dialog"),
          containerColor = TraomSurface,
          icon = {
            Icon(
              imageVector = Icons.Filled.LocationOn,
              contentDescription = "Live Location Request",
              tint = TraomGold,
            )
          },
          title = {
            Text(
              text = "Live Location Requested",
              color = TraomTextPrimary,
              fontWeight = FontWeight.Bold,
            )
          },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "$requesterLabel requested you to turn on your Live Location for \"$tripLabel\".",
                style = MaterialTheme.typography.bodyMedium,
                color = TraomTextPrimary,
              )
              Text(
                text = "Tap below to open the crew map and share your live GPS pin.",
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
              )
            }
          },
          confirmButton = {
            Button(
              onClick = {
                val targetTripId = popupLocReq.tripId
                activePopupLocationRequest = null
                viewModel.clearMyLiveLocationRequest(targetTripId)
                if (targetTripId.isNotBlank()) {
                  navigateSafe(TraomRoutes.liveLocation(targetTripId))
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
              modifier = Modifier.testTag("popup_loc_req_turn_on_button"),
            ) {
              Text("Turn On & Share Live", fontWeight = FontWeight.Bold)
            }
          },
          dismissButton = {
            TextButton(
              onClick = {
                val targetTripId = popupLocReq.tripId
                activePopupLocationRequest = null
                viewModel.clearMyLiveLocationRequest(targetTripId)
              },
              modifier = Modifier.testTag("popup_loc_req_dismiss_button"),
            ) {
              Text("Not Now", color = TraomTextSecondary)
            }
          },
        )
      }

      val updateConfig = appReleaseConfig
      val updateSignature = updateConfig?.let(::buildAppUpdateSignature)
      val shouldShowUpdateDialog =
        popupLocReq == null &&
          updateConfig != null &&
          isAppUpdateAvailable(BuildConfig.VERSION_CODE, updateConfig) &&
          ((updateConfig.forceUpdate && !isAppOwner) || dismissedUpdateSignature != updateSignature)

      if (shouldShowUpdateDialog && updateConfig != null) {
        AppUpdateAvailableDialog(
          config = updateConfig,
          allowOwnerDismiss = isAppOwner,
          onUpdateNow = {
            openAppUpdateLink(context, updateConfig.updateUrl)
            if (!updateConfig.forceUpdate || isAppOwner) {
              dismissedUpdateSignature = updateSignature
            }
          },
          onDismissLater = {
            dismissedUpdateSignature = updateSignature
          },
        )
      }
    }
  }
}

@Composable
private fun rememberTripDetailViewModel(
  tripId: String,
  currentUserId: String,
  viewModelStoreOwner: ViewModelStoreOwner,
  snackbarHostState: SnackbarHostState,
  travelersFlow: StateFlow<List<TravelerBadge>>,
): TripDetailViewModel {
  val vm: TripDetailViewModel =
    viewModel(
      viewModelStoreOwner = viewModelStoreOwner,
      key = "${currentUserId}_$tripId",
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            TripDetailViewModel(
              repository = TraomRepository(db),
              tripId = tripId,
              currentUserId = currentUserId,
              travelersFlow = travelersFlow,
            )
          }
        },
    )
  LaunchedEffect(vm) { vm.events.collect { msg -> snackbarHostState.showSnackbar(msg) } }
  return vm
}

@Composable
private fun TraomBottomBarWithUnreadBadge(
  viewModel: TraomViewModel,
  selectedTab: BottomNavTab,
  onSelectTab: (BottomNavTab) -> Unit,
) {
  var unreadPrivateChats by remember(viewModel) { mutableIntStateOf(0) }
  LaunchedEffect(viewModel) {
    // Defer attaching DM unread counter stream until after initial SurfaceSyncGroup draw.
    withFrameNanos { }
    withFrameNanos { }
    delay(1200L)
    viewModel.unreadDirectMessageCount.collect { count ->
      unreadPrivateChats = count
    }
  }
  TraomFloatingBottomBar(
    selectedTab = selectedTab,
    onSelectTab = onSelectTab,
    unreadPrivateChatCount = unreadPrivateChats,
  )
}

@Composable
private fun TraomLiveNotificationWatchers(
  viewModel: TraomViewModel,
  currentUserId: String,
  currentRoute: String?,
  activeTripIdArg: String?,
  activePeerUidArg: String?,
  isAppResumed: Boolean,
  onLiveLocationRequestReceived: (LiveLocationRequest) -> Unit = {},
) {
  // Defer attaching ALL heavy background Firestore watchers (community, stories, followers,
  // per-trip listeners) until after the initial window SurfaceSyncGroup frame transaction
  // completes so MainActivity never stalls on launch or auth transition.
  var readyForWatchers by remember(currentUserId) { mutableStateOf(false) }
  LaunchedEffect(currentUserId) {
    withFrameNanos { }
    withFrameNanos { }
    delay(1500L)
    readyForWatchers = true
  }
  if (!readyForWatchers) return

  TraomLiveNotificationWatchersActive(
    viewModel = viewModel,
    currentUserId = currentUserId,
    currentRoute = currentRoute,
    activeTripIdArg = activeTripIdArg,
    activePeerUidArg = activePeerUidArg,
    isAppResumed = isAppResumed,
    onLiveLocationRequestReceived = onLiveLocationRequestReceived,
  )
}

@Composable
private fun TraomLiveNotificationWatchersActive(
  viewModel: TraomViewModel,
  currentUserId: String,
  currentRoute: String?,
  activeTripIdArg: String?,
  activePeerUidArg: String?,
  isAppResumed: Boolean,
  onLiveLocationRequestReceived: (LiveLocationRequest) -> Unit = {},
) {
  val context = LocalContext.current
  val latestRoute by rememberUpdatedState(currentRoute)
  val latestActiveTripId by rememberUpdatedState(activeTripIdArg)
  val latestActivePeerUid by rememberUpdatedState(activePeerUidArg)
  val latestAppResumed by rememberUpdatedState(isAppResumed)
  val latestOnLocationRequest by rememberUpdatedState(onLiveLocationRequestReceived)

  val tripsState by viewModel.trips.collectAsStateWithLifecycle()
  val directChats by viewModel.directChats.collectAsStateWithLifecycle()
  val communityPosts by viewModel.communityPosts.collectAsStateWithLifecycle()
  val travelStories by viewModel.travelStories.collectAsStateWithLifecycle()
  val readyForTripListeners = true

  var seededDirectChats by remember(currentUserId) { mutableStateOf(false) }
  var seenDirectChatMsgMs by remember(currentUserId) { mutableStateOf<Map<String, Long>>(emptyMap()) }
  LaunchedEffect(directChats, currentUserId) {
    val updatedMap = seenDirectChatMsgMs.toMutableMap()
    val freshIncoming = mutableListOf<Triple<String, String, String>>()
    for (thread in directChats) {
      if (thread.id.isBlank()) continue
      val msgMs = (thread.lastMessageAt ?: thread.createdAt)?.toDate()?.time ?: 0L
      if (msgMs <= 0L) continue
      TraomBackgroundNotificationWorker.recordDirectMessageWatermark(
        context = context,
        chatId = thread.id,
        timestampMs = msgMs,
      )
      val prevMs = updatedMap[thread.id] ?: 0L
      if (seededDirectChats && msgMs > prevMs) {
        val isUnreadIncoming =
          (currentUserId in thread.unreadByUids) &&
            thread.lastSenderUid.isNotBlank() &&
            thread.lastSenderUid != currentUserId
        if (isUnreadIncoming) {
          val peerUid =
            thread.participantUids.firstOrNull { it != currentUserId && it.isNotBlank() }
              ?: thread.lastSenderUid
          val peerName =
            thread.lastSenderName.trim().ifBlank {
              thread.participantNames[peerUid]?.trim().orEmpty().ifBlank { "Traveler" }
            }
          val preview =
            thread.lastMessage.trim().ifBlank { "Sent you a message" }
          val inThisDirectChat =
            latestAppResumed &&
              latestRoute == TraomRoutes.DIRECT_CHAT &&
              latestActivePeerUid == peerUid
          if (!inThisDirectChat) {
            freshIncoming += Triple(peerUid, peerName, preview)
          }
        }
      }
      if (msgMs > prevMs) {
        updatedMap[thread.id] = msgMs
      }
    }
    seenDirectChatMsgMs = updatedMap
    if (!seededDirectChats) {
      seededDirectChats = true
      return@LaunchedEffect
    }
    freshIncoming.forEach { (peerUid, peerName, preview) ->
      TraomNotificationHelper.showDirectMessageNotification(
        context = context,
        peerUid = peerUid,
        peerName = peerName,
        messagePreview = preview,
      )
    }
  }

  var seededCommunity by remember(currentUserId) { mutableStateOf(false) }
  var seenCommunityPostIds by remember(currentUserId) { mutableStateOf<Set<String>>(emptySet()) }
  LaunchedEffect(communityPosts, currentUserId) {
    val latestMs = communityPosts.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: 0L
    if (latestMs > 0L || communityPosts.isNotEmpty()) {
      val postIds = communityPosts.map { it.id }
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        TraomBackgroundNotificationWorker.recordCommunityWatermark(
          context = context,
          timestampMs = latestMs,
          postIds = postIds,
        )
      }
    }
    if (!seededCommunity) {
      if (communityPosts.isNotEmpty()) {
        seenCommunityPostIds = communityPosts.map { it.id }.toSet()
        seededCommunity = true
      }
      return@LaunchedEffect
    }
    val freshPost =
      communityPosts.firstOrNull { post ->
        post.id !in seenCommunityPostIds &&
          post.authorId.isNotBlank() &&
          post.authorId != currentUserId
      }
    seenCommunityPostIds = seenCommunityPostIds + communityPosts.map { it.id }
    if (freshPost != null) {
      val onCommunityScreen = latestAppResumed && latestRoute == TraomRoutes.COMMUNITY
      if (!onCommunityScreen) {
        TraomNotificationHelper.showCommunityMessageNotification(
          context = context,
          senderName = freshPost.authorName,
          messagePreview = freshPost.content,
          destinationTag = freshPost.destinationTag,
        )
      }
    }
  }

  var seededStories by remember(currentUserId) { mutableStateOf(false) }
  var seenStoryIds by remember(currentUserId) { mutableStateOf<Set<String>>(emptySet()) }
  LaunchedEffect(travelStories, currentUserId) {
    val latestMs = travelStories.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: 0L
    if (latestMs > 0L || travelStories.isNotEmpty()) {
      val storyIds = travelStories.map { it.id }
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        TraomBackgroundNotificationWorker.recordStoryWatermark(
          context = context,
          timestampMs = latestMs,
          storyIds = storyIds,
        )
      }
    }
    if (!seededStories) {
      if (travelStories.isNotEmpty()) {
        seenStoryIds = travelStories.map { it.id }.toSet()
        seededStories = true
      }
      return@LaunchedEffect
    }
    val freshMentionedStory =
      travelStories.firstOrNull { story ->
        story.id !in seenStoryIds &&
          story.authorId.isNotBlank() &&
          story.authorId != currentUserId &&
          currentUserId in story.mentionedUserIds
      }
    val freshStory =
      freshMentionedStory
        ?: travelStories.firstOrNull { story ->
          story.id !in seenStoryIds &&
            story.authorId.isNotBlank() &&
            story.authorId != currentUserId
        }
    seenStoryIds = seenStoryIds + travelStories.map { it.id }
    if (freshStory != null) {
      val isMentioned = currentUserId in freshStory.mentionedUserIds
      val watchingStories =
        latestAppResumed &&
          (latestRoute == TraomRoutes.STORY_VIEWER || (!isMentioned && latestRoute == TraomRoutes.HOME))
      if (!watchingStories) {
        if (isMentioned) {
          TraomNotificationHelper.showStoryMentionNotification(
            context = context,
            authorName = freshStory.authorName,
            locationLabel = freshStory.location,
          )
        } else {
          TraomNotificationHelper.showNewStoryNotification(
            context = context,
            authorName = freshStory.authorName,
            locationLabel = freshStory.location,
          )
        }
      }
    }
  }

  val myFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()
  var seededFollowers by remember(currentUserId) { mutableStateOf(false) }
  var seenFollowerUids by remember(currentUserId) { mutableStateOf<Set<String>>(emptySet()) }
  LaunchedEffect(myFollowers, currentUserId) {
    val currentIds =
      myFollowers.mapNotNull { it.followerUid.trim().takeIf { id -> id.isNotEmpty() } }.toSet()
    val prefsKey = "seen_followers_$currentUserId"
    val storedIds =
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        context
          .getSharedPreferences("traom_follower_notifs", Context.MODE_PRIVATE)
          .getStringSet(prefsKey, emptySet())
          .orEmpty()
      }
    if (!seededFollowers) {
      if (currentIds.isNotEmpty() || storedIds.isNotEmpty()) {
        val merged = storedIds + currentIds
        seenFollowerUids = merged
        seededFollowers = true
        if (merged.size != storedIds.size) {
          kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            context
              .getSharedPreferences("traom_follower_notifs", Context.MODE_PRIVATE)
              .edit()
              .putStringSet(prefsKey, merged)
              .apply()
          }
        }
      } else {
        delay(1200L)
        seededFollowers = true
      }
      return@LaunchedEffect
    }
    val known = seenFollowerUids + storedIds
    val freshFollower =
      myFollowers.firstOrNull { edge ->
        val uid = edge.followerUid.trim()
        uid.isNotEmpty() && uid != currentUserId && uid !in known
      }
    val updatedKnown = known + currentIds
    seenFollowerUids = updatedKnown
    if (updatedKnown.size != storedIds.size) {
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        context
          .getSharedPreferences("traom_follower_notifs", Context.MODE_PRIVATE)
          .edit()
          .putStringSet(prefsKey, updatedKnown)
          .apply()
      }
    }
    if (freshFollower != null) {
      TraomNotificationHelper.showNewFollowerNotification(
        context = context,
        followerUid = freshFollower.followerUid,
        followerName = freshFollower.followerName,
      )
    }
  }

  val activeMonitorTrips =
    remember(tripsState) {
      ((tripsState as? UiState.Success)?.data ?: emptyList())
        .filter { it.status.equals("active", ignoreCase = true) }
        .take(4)
    }
  val activeTripIdsKey = remember(activeMonitorTrips) { activeMonitorTrips.joinToString(",") { it.id } }
  var preloadedLocReqMs by remember(currentUserId, activeTripIdsKey) { mutableStateOf<Map<String, Long>?>(null) }
  LaunchedEffect(currentUserId, activeTripIdsKey) {
    if (activeMonitorTrips.isEmpty()) {
      preloadedLocReqMs = emptyMap()
    } else {
      preloadedLocReqMs =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
          val locReqPrefs =
            context.getSharedPreferences("traom_bg_notifications", Context.MODE_PRIVATE)
          activeMonitorTrips.associate { trip ->
            trip.id to locReqPrefs.getLong("loc_req_${trip.id}", 0L)
          }
        }
    }
  }

  DisposableEffect(currentUserId, activeTripIdsKey, readyForTripListeners, preloadedLocReqMs) {
    val initialLocReqMs = preloadedLocReqMs
    val registrations = mutableListOf<ListenerRegistration>()
    if (readyForTripListeners && activeMonitorTrips.isNotEmpty() && initialLocReqMs != null) {
      val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
      activeMonitorTrips.forEach { trip ->
        var msgSeeded = false
        var lastSeenMsgId = ""
        val msgReg =
          db.collection("trips")
            .document(trip.id)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(1)
            .addSnapshotListener { snap, _ ->
              if (snap == null) return@addSnapshotListener
              val doc = snap.documents.firstOrNull()
              if (doc == null) {
                msgSeeded = true
                return@addSnapshotListener
              }
              val msg = doc.toObject(TripMessage::class.java)?.copy(id = doc.id) ?: return@addSnapshotListener
              val msgMs = msg.createdAt?.toDate()?.time ?: System.currentTimeMillis()
              TraomBackgroundNotificationWorker.recordMessageWatermark(
                context = context,
                tripId = trip.id,
                timestampMs = msgMs,
                messageId = msg.id,
              )
              if (!msgSeeded) {
                lastSeenMsgId = msg.id
                msgSeeded = true
                return@addSnapshotListener
              }
              if (msg.id == lastSeenMsgId) return@addSnapshotListener
              lastSeenMsgId = msg.id
              if (msg.senderId.isBlank() || msg.senderId == currentUserId) return@addSnapshotListener
              val inThisChat =
                latestAppResumed &&
                  latestRoute == TraomRoutes.TRIP_CHAT &&
                  latestActiveTripId == trip.id
              if (!inThisChat) {
                val preview = msg.content.trim().ifBlank { "Sent a new message" }
                TraomNotificationHelper.showGroupMessageNotification(
                  context = context,
                  tripId = trip.id,
                  tripName = trip.name,
                  senderName = msg.senderName,
                  messagePreview = preview,
                )
              }
            }
        registrations += msgReg

        var expenseSeeded = false
        var lastSeenExpenseId = ""
        val expenseReg =
          db.collection("trips")
            .document(trip.id)
            .collection("expenses")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(1)
            .addSnapshotListener { snap, _ ->
              if (snap == null) return@addSnapshotListener
              val doc = snap.documents.firstOrNull()
              if (doc == null) {
                expenseSeeded = true
                return@addSnapshotListener
              }
              val expense = doc.toObject(TripExpense::class.java)?.copy(id = doc.id) ?: return@addSnapshotListener
              val expMs = expense.createdAt?.toDate()?.time ?: System.currentTimeMillis()
              TraomBackgroundNotificationWorker.recordExpenseWatermark(
                context = context,
                tripId = trip.id,
                timestampMs = expMs,
                expenseId = expense.id,
              )
              if (!expenseSeeded) {
                lastSeenExpenseId = expense.id
                expenseSeeded = true
                return@addSnapshotListener
              }
              if (expense.id == lastSeenExpenseId) return@addSnapshotListener
              lastSeenExpenseId = expense.id
              if (expense.paidByUid.isBlank() || expense.paidByUid == currentUserId) return@addSnapshotListener
              val inThisWallet =
                latestAppResumed &&
                  latestRoute == TraomRoutes.SHARED_WALLET &&
                  latestActiveTripId == trip.id
              if (!inThisWallet) {
                TraomNotificationHelper.showWalletExpenseNotification(
                  context = context,
                  tripId = trip.id,
                  tripName = trip.name,
                  paidByName = expense.paidByName,
                  expenseTitle = expense.title,
                  amountInr = expense.amount,
                )
              }
            }
        registrations += expenseReg

        var lastHandledLocReqMs = initialLocReqMs[trip.id] ?: 0L
        val locReqReg =
          db.collection("trips")
            .document(trip.id)
            .collection("location_requests")
            .document(currentUserId)
            .addSnapshotListener { doc, _ ->
              if (doc == null || !doc.exists()) return@addSnapshotListener
              val req =
                doc.toObject(LiveLocationRequest::class.java)?.copy(
                  id = doc.id,
                  tripId = doc.getString("tripId")?.ifBlank { trip.id } ?: trip.id,
                  tripName = doc.getString("tripName")?.ifBlank { trip.name } ?: trip.name,
                ) ?: return@addSnapshotListener
              if (req.requesterUid.isBlank() || req.requesterUid == currentUserId) return@addSnapshotListener
              val reqMs = req.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
              val isRecent = (System.currentTimeMillis() - reqMs) <= 20L * 60L * 1000L
              if (reqMs <= lastHandledLocReqMs || !isRecent) return@addSnapshotListener
              lastHandledLocReqMs = reqMs
              TraomBackgroundNotificationWorker.recordLocationRequestNotified(
                context = context,
                tripId = trip.id,
                updatedAtMs = reqMs,
              )
              val onThisLiveMap =
                latestAppResumed &&
                  latestRoute == TraomRoutes.LIVE_LOCATION &&
                  latestActiveTripId == trip.id
              if (!onThisLiveMap) {
                TraomNotificationHelper.showLiveLocationRequestNotification(
                  context = context,
                  tripId = trip.id,
                  tripName = req.tripName.ifBlank { trip.name },
                  requesterName = req.requesterName,
                )
              }
              latestOnLocationRequest(req)
            }
        registrations += locReqReg
      }
    }
    onDispose {
      registrations.forEach { reg -> runCatching { reg.remove() } }
    }
  }
}
