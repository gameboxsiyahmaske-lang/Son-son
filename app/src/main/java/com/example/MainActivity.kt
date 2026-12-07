package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.RaksDatabase
import com.example.data.model.BarberCatalog
import com.example.data.remote.AppointmentModel
import com.example.data.remote.RaksFirestoreRepository
import com.example.reminder.ReminderBroadcastReceiver
import com.example.reminder.ReminderScheduler
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.reauthenticateWithGoogle
import com.example.ui.auth.signOutUser
import com.example.ui.components.ManualBookingDialog
import com.example.ui.components.RaksLuxuryBackground
import com.example.ui.components.ShopInfoBottomSheet
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AppointmentsScreen
import com.example.ui.screens.BookingScreen
import com.example.ui.screens.DateTimeScreen
import com.example.ui.screens.DownloadScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReviewPromptDialog
import com.example.ui.screens.ReviewsScreen
import com.example.ui.screens.StaffScreen
import com.example.ui.screens.SuccessScreen
import com.example.ui.screens.SummaryScreen
import com.example.ui.theme.RaksDesign
import com.example.ui.theme.RaksDesignStyle
import com.example.ui.theme.RaksTheme
import com.example.ui.viewmodel.RaksViewModel
import com.example.util.DateTimeUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object RaksRoutes {
    const val HOME = "home"
    const val BOOKING = "booking"
    const val DATE_TIME = "date_time"
    const val SUMMARY = "summary"
    const val SUCCESS = "success"
    const val APPOINTMENTS = "appointments"
    const val ABOUT = "about"
    const val PROFILE = "profile"
    const val STAFF = "staff"
    const val REVIEWS = "reviews"
    const val DOWNLOAD = "download"
}

private data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private data class ReviewNotificationLaunch(
    val triggerId: Int = 0,
    val staffName: String? = null,
    val serviceName: String? = null
)

class MainActivity : ComponentActivity() {
    private var reviewLaunchSignal by mutableStateOf(ReviewNotificationLaunch())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleReviewIntent(intent)

        setContent {
            RaksTheme {
                AppContent(
                    reviewLaunchSignal = reviewLaunchSignal
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleReviewIntent(intent)
    }

    private fun handleReviewIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(ReminderBroadcastReceiver.EXTRA_OPEN_REVIEW_FLOW, false) == true) {
            val staff = intent.getStringExtra(ReminderBroadcastReceiver.EXTRA_REVIEW_STAFF_NAME)
                ?.ifBlank { null }
            val service = intent.getStringExtra(ReminderBroadcastReceiver.EXTRA_REVIEW_SERVICE_NAME)
                ?.ifBlank { null }
            reviewLaunchSignal = ReviewNotificationLaunch(
                triggerId = reviewLaunchSignal.triggerId + 1,
                staffName = staff,
                serviceName = service
            )
            intent.removeExtra(ReminderBroadcastReceiver.EXTRA_OPEN_REVIEW_FLOW)
        }
    }
}

private data class AppBootstrap(
    val appOpenCount: Int,
    val initialUser: FirebaseUser?,
    val firestore: FirebaseFirestore,
    val localDb: RaksDatabase
)

@Composable
private fun AppContent(
    reviewLaunchSignal: ReviewNotificationLaunch
) {
    val context = LocalContext.current
    val palette = RaksDesign.palette
    var bootstrap by remember { mutableStateOf<AppBootstrap?>(null) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            ReminderScheduler.ensureNotificationChannel(appCtx)
            val prefs = appCtx.getSharedPreferences("raks_prefs", Context.MODE_PRIVATE)
            val openCount = prefs.getInt("app_open_count", 0) + 1
            prefs.edit().putInt("app_open_count", openCount).apply()

            val dbId = appCtx.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(dbId)
            val localDb = RaksDatabase.getInstance(appCtx)
            val user = Firebase.auth.currentUser
            AppBootstrap(
                appOpenCount = openCount,
                initialUser = user,
                firestore = firestore,
                localDb = localDb
            )
        }
        currentUser = loaded.initialUser
        bootstrap = loaded
    }

    val ready = bootstrap
    if (ready == null) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxSize(),
            color = palette.background
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                com.example.ui.components.RaksCrownWordmark(compact = true)
            }
        }
        return
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: RaksViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val repo = RaksFirestoreRepository(
                            db = ready.firestore,
                            reminderDao = ready.localDb.reminderConfigDao(),
                            appContext = app.applicationContext
                        )
                        RaksViewModel(
                            repository = repo,
                            currentUserId = uid,
                            userDisplayName = user.displayName.orEmpty(),
                            currentUserEmail = user.email.orEmpty(),
                            appContext = app.applicationContext
                        )
                    }
                }
            )
            RaksApp(
                viewModel = viewModel,
                userEmail = user.email,
                reviewLaunchSignal = reviewLaunchSignal,
                appOpenCount = ready.appOpenCount,
                onSignedOut = {
                    currentUser = null
                }
            )
        }
    }
}

@Composable
private fun RaksApp(
    viewModel: RaksViewModel,
    userEmail: String?,
    reviewLaunchSignal: ReviewNotificationLaunch,
    appOpenCount: Int,
    onSignedOut: () -> Unit
) {
    val palette = RaksDesign.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManagerDelegate = remember(context) { lazy { CredentialManager.create(context) } }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val prefsDelegate = remember(context) {
        lazy { context.getSharedPreferences("raks_prefs", Context.MODE_PRIVATE) }
    }

    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val staffUiState by viewModel.staffState.collectAsStateWithLifecycle()
    val staffList by viewModel.staffList.collectAsStateWithLifecycle()
    val activeStaff by viewModel.activeStaff.collectAsStateWithLifecycle()
    val appointmentsUiState by viewModel.appointmentsState.collectAsStateWithLifecycle()
    val allAppointments by viewModel.allAppointments.collectAsStateWithLifecycle()
    val bookedSlotsMap by viewModel.bookedSlotsForSelection.collectAsStateWithLifecycle()
    val blockedSlotsMap by viewModel.blockedSlotsForSelection.collectAsStateWithLifecycle()
    val dayOccupied by viewModel.dayOccupiedAppointments.collectAsStateWithLifecycle()
    val filteredAppointments by viewModel.filteredAppointments.collectAsStateWithLifecycle()
    val appointmentsFilter by viewModel.appointmentsFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val lastBooked by viewModel.lastBookedAppointment.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val shopSettings by viewModel.shopSettings.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val remindersMap by viewModel.remindersMap.collectAsStateWithLifecycle()
    val allServices by viewModel.allServices.collectAsStateWithLifecycle()
    val activeServices by viewModel.activeServices.collectAsStateWithLifecycle()
    val userRole by viewModel.userRole.collectAsStateWithLifecycle()
    val currentStaffProfile by viewModel.currentStaffProfile.collectAsStateWithLifecycle()
    val barberBlocks by viewModel.blocksState.collectAsStateWithLifecycle()
    val reviewsUiState by viewModel.reviewsState.collectAsStateWithLifecycle()
    val reviewsList by viewModel.reviewsList.collectAsStateWithLifecycle()
    val isSubmittingReview by viewModel.isSubmittingReview.collectAsStateWithLifecycle()
    val isDeletingAccount by viewModel.isDeletingAccount.collectAsStateWithLifecycle()

    var showShopInfo by remember { mutableStateOf(false) }
    var showManualBookingDialog by remember { mutableStateOf(false) }
    var showReviewPromptDialog by remember { mutableStateOf(false) }
    var promptStaffName by remember { mutableStateOf<String?>(null) }
    var promptServiceName by remember { mutableStateOf<String?>(null) }
    var autoPromptCheckedThisSession by remember { mutableStateOf(false) }
    var lastHandledNotificationTriggerId by remember { mutableIntStateOf(0) }

    val todayIso = remember { DateTimeUtils.todayIso() }
    val todayBookingCount = remember(allAppointments, todayIso) {
        allAppointments.count {
            it.dateIso == todayIso && it.status == AppointmentModel.STATUS_CONFIRMED
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    // Open review prompt immediately when launched from +30 min post-appointment notification
    LaunchedEffect(reviewLaunchSignal.triggerId) {
        if (reviewLaunchSignal.triggerId > 0 && reviewLaunchSignal.triggerId != lastHandledNotificationTriggerId) {
            lastHandledNotificationTriggerId = reviewLaunchSignal.triggerId
            promptStaffName = reviewLaunchSignal.staffName
            promptServiceName = reviewLaunchSignal.serviceName
            showReviewPromptDialog = true
        }
    }

    // Periodic in-app prompt ("arada ekrana çıksın yap diye")
    LaunchedEffect(reviewsList.size, userProfile?.visitCount, allAppointments.size) {
        if (autoPromptCheckedThisSession || showReviewPromptDialog) return@LaunchedEffect
        val (optedOut, lastPromptMillis) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val p = prefsDelegate.value
            p.getBoolean("review_prompt_opted_out", false) to p.getLong("last_review_prompt_millis", 0L)
        }
        if (optedOut) {
            autoPromptCheckedThisSession = true
            return@LaunchedEffect
        }
        val alreadyReviewed = viewModel.hasCurrentUserReviewed(reviewsList)
        val now = System.currentTimeMillis()
        val intervalElapsed = (now - lastPromptMillis) >= 12 * 60 * 60_000L
        val hasExperienceOrReturns =
            (userProfile?.visitCount ?: 0L) >= 1L || allAppointments.isNotEmpty() || appOpenCount >= 2

        if (!alreadyReviewed && hasExperienceOrReturns && intervalElapsed) {
            delay(2800L)
            if (!showReviewPromptDialog) {
                autoPromptCheckedThisSession = true
                prefsDelegate.value.edit().putLong("last_review_prompt_millis", System.currentTimeMillis()).apply()
                val recentAppt = allAppointments.lastOrNull { it.status == AppointmentModel.STATUS_CONFIRMED }
                promptStaffName = recentAppt?.staffName
                promptServiceName = recentAppt?.serviceName
                showReviewPromptDialog = true
            }
        }
    }

    val appointmentsTabLabel = when (userRole) {
        com.example.data.remote.UserRole.ADMIN -> "Randevular"
        com.example.data.remote.UserRole.STAFF -> "Ajandam"
        com.example.data.remote.UserRole.CUSTOMER -> "Randevularım"
    }
    val topTabs = remember(appointmentsTabLabel) {
        listOf(
            TopLevelTab(
                route = RaksRoutes.HOME,
                label = "Ana Sayfa",
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_home"
            ),
            TopLevelTab(
                route = RaksRoutes.APPOINTMENTS,
                label = appointmentsTabLabel,
                selectedIcon = Icons.AutoMirrored.Filled.EventNote,
                unselectedIcon = Icons.AutoMirrored.Outlined.EventNote,
                testTag = "nav_appointments"
            ),
            TopLevelTab(
                route = RaksRoutes.ABOUT,
                label = "Hakkımızda",
                selectedIcon = Icons.Filled.Verified,
                unselectedIcon = Icons.Outlined.Verified,
                testTag = "nav_about"
            ),
            TopLevelTab(
                route = RaksRoutes.PROFILE,
                label = "Profilim",
                selectedIcon = Icons.Filled.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_profile"
            )
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val homeRoutes = setOf(
        RaksRoutes.HOME,
        RaksRoutes.BOOKING,
        RaksRoutes.DATE_TIME,
        RaksRoutes.SUMMARY,
        RaksRoutes.SUCCESS,
        RaksRoutes.REVIEWS
    )
    val profileRoutes = setOf(
        RaksRoutes.PROFILE,
        RaksRoutes.STAFF,
        RaksRoutes.DOWNLOAD
    )

    fun isTabSelected(tabRoute: String): Boolean {
        val currentRoute = currentDestination?.route ?: return false
        return when (tabRoute) {
            RaksRoutes.HOME -> currentRoute in homeRoutes
            RaksRoutes.PROFILE -> currentRoute in profileRoutes
            else -> currentDestination.hierarchy.any { it.route == tabRoute }
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openDialer() {
        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:${BarberCatalog.SHOP_PHONE_RAW}")
        }
        runCatching { context.startActivity(dialIntent) }.onFailure {
            scope.launch {
                snackbarHostState.showSnackbar("Arama ekranı açılamadı: ${BarberCatalog.SHOP_PHONE}")
            }
        }
    }

    fun openWhatsApp(prefilledMessage: String, targetPhone: String? = null) {
        val rawDigits = targetPhone?.filter { it.isDigit() }.orEmpty()
        val waDigits = when {
            rawDigits.startsWith("90") && rawDigits.length >= 12 -> rawDigits
            rawDigits.startsWith("0") && rawDigits.length == 11 -> "9$rawDigits"
            rawDigits.startsWith("5") && rawDigits.length == 10 -> "90$rawDigits"
            rawDigits.length >= 10 -> rawDigits
            else -> BarberCatalog.SHOP_WHATSAPP_DIGITS
        }
        val waUri = Uri.Builder()
            .scheme("https")
            .authority("wa.me")
            .appendPath(waDigits)
            .appendQueryParameter("text", prefilledMessage)
            .build()
        val waIntent = Intent(Intent.ACTION_VIEW, waUri)
        runCatching { context.startActivity(waIntent) }.onFailure {
            scope.launch {
                snackbarHostState.showSnackbar("WhatsApp veya tarayıcı açılamadı.")
            }
        }
    }

    fun openGoogleReviews(commentToCopy: String? = null) {
        if (!commentToCopy.isNullOrBlank()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Raks Berber Yorumu", commentToCopy))
        }
        val googleIntent = Intent(Intent.ACTION_VIEW, Uri.parse(BarberCatalog.GOOGLE_REVIEW_URL))
        runCatching { context.startActivity(googleIntent) }.onFailure {
            scope.launch {
                snackbarHostState.showSnackbar("Google sayfası açılamadı.")
            }
        }
    }

    fun openPrivacyPolicy() {
        val privacyIntent = Intent(Intent.ACTION_VIEW, Uri.parse(BarberCatalog.PRIVACY_POLICY_URL))
        runCatching { context.startActivity(privacyIntent) }.onFailure {
            scope.launch {
                snackbarHostState.showSnackbar("Gizlilik politikası sayfası açılamadı.")
            }
        }
    }

    fun submitAndMaybeOpenGoogle(
        authorName: String,
        rating: Int,
        comment: String,
        staffName: String?,
        serviceName: String?,
        redirectToGoogle: Boolean
    ) {
        viewModel.submitReview(
            authorName = authorName,
            rating = rating,
            comment = comment,
            staffName = staffName,
            serviceName = serviceName,
            redirectedToGoogle = redirectToGoogle,
            onSuccess = {
                prefsDelegate.value.edit().putLong("last_review_prompt_millis", System.currentTimeMillis()).apply()
                showReviewPromptDialog = false
                if (redirectToGoogle) {
                    openGoogleReviews(commentToCopy = comment)
                }
            }
        )
    }

    if (showShopInfo) {
        ShopInfoBottomSheet(
            userEmail = userEmail,
            visitCount = userProfile?.visitCount ?: 0L,
            isAdmin = viewModel.isAdmin,
            shopSettings = shopSettings,
            onDismiss = { showShopInfo = false },
            onCallClick = {
                showShopInfo = false
                openDialer()
            },
            onWhatsAppClick = {
                showShopInfo = false
                openWhatsApp("Merhaba Raks Berber, bilgi almak istiyorum.")
            },
            onOpenReviews = {
                showShopInfo = false
                navController.navigate(RaksRoutes.REVIEWS)
            },
            onSignOutClick = {
                showShopInfo = false
                signOutUser(
                    credentialManager = credentialManagerDelegate.value,
                    scope = scope,
                    onSignOutComplete = onSignedOut
                )
            }
        )
    }

    if (showReviewPromptDialog) {
        ReviewPromptDialog(
            defaultAuthorName = draft.customerName,
            prefilledStaffName = promptStaffName,
            prefilledServiceName = promptServiceName,
            onDismissLater = {
                prefsDelegate.value.edit().putLong("last_review_prompt_millis", System.currentTimeMillis()).apply()
                showReviewPromptDialog = false
            },
            onDismissForever = {
                prefsDelegate.value.edit()
                    .putBoolean("review_prompt_opted_out", true)
                    .putLong("last_review_prompt_millis", System.currentTimeMillis())
                    .apply()
                showReviewPromptDialog = false
            }
        )
    }

    if (showManualBookingDialog) {
        ManualBookingDialog(
            userRole = userRole,
            staffList = staffList,
            currentStaffProfile = currentStaffProfile,
            services = activeServices,
            allAppointments = allAppointments,
            barberBlocks = barberBlocks,
            shopSettings = shopSettings,
            onDismiss = { showManualBookingDialog = false },
            onConfirm = { name, phone, service, staff, dateIso, timeSlot, note, completedNow ->
                viewModel.createManualAppointment(
                    customerName = name,
                    customerPhone = phone,
                    service = service,
                    staff = staff,
                    dateIso = dateIso,
                    timeSlot = timeSlot,
                    note = note,
                    markAsCompletedNow = completedNow
                ) {
                    showManualBookingDialog = false
                }
            }
        )
    }

    RaksLuxuryBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Column {
                            HorizontalDivider(color = palette.border)
                            NavigationBar(
                                containerColor = palette.navBarBg,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                topTabs.forEach { tab ->
                                    val selected = isTabSelected(tab.route)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = palette.accentBright,
                                            selectedTextColor = palette.accentBright,
                                            indicatorColor = palette.navIndicator,
                                            unselectedIconColor = palette.textSecondary,
                                            unselectedTextColor = palette.textSecondary
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = palette.navBarBg,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            topTabs.forEach { tab ->
                                val selected = isTabSelected(tab.route)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = palette.accentBright,
                                        selectedTextColor = palette.accentBright,
                                        indicatorColor = palette.navIndicator,
                                        unselectedIconColor = palette.textSecondary,
                                        unselectedTextColor = palette.textSecondary
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                        VerticalDivider(color = palette.border)
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = RaksRoutes.HOME,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 640.dp)
                        ) {
                            composable(RaksRoutes.HOME) {
                                HomeScreen(
                                    userRole = userRole,
                                    activeStaff = activeStaff,
                                    currentStaffProfile = currentStaffProfile,
                                    allAppointments = allAppointments,
                                    userProfile = userProfile,
                                    shopSettings = shopSettings,
                                    reviews = reviewsList,
                                    todayBookingCount = todayBookingCount,
                                    onStartBooking = {
                                        navController.navigate(RaksRoutes.BOOKING)
                                    },
                                    onSelectFavoriteStaffAndBook = { staffId ->
                                        viewModel.selectStaff(staffId)
                                        navController.navigate(RaksRoutes.BOOKING)
                                    },
                                    onGoToAppointments = {
                                        navigateToTab(RaksRoutes.APPOINTMENTS)
                                    },
                                    onGoToAbout = {
                                        navigateToTab(RaksRoutes.ABOUT)
                                    },
                                    onGoToProfile = {
                                        navigateToTab(RaksRoutes.PROFILE)
                                    },
                                    onGoToStaff = {
                                        navController.navigate(RaksRoutes.STAFF)
                                    },
                                    onGoToReviews = {
                                        navController.navigate(RaksRoutes.REVIEWS)
                                    },
                                    onGoToDownload = {
                                        navController.navigate(RaksRoutes.DOWNLOAD)
                                    },
                                    onOpenGoogleReviews = {
                                        openGoogleReviews()
                                    },
                                    onOpenShopInfo = { showShopInfo = true },
                                    onCallShop = { openDialer() },
                                    onWhatsAppShop = {
                                        val namePart = draft.customerName.trim()
                                        val msg = if (namePart.isNotEmpty()) {
                                            "Merhaba Raks Berber, ben $namePart. Randevu hakkında yazıyorum."
                                        } else {
                                            "Merhaba Raks Berber, randevu hakkında bilgi almak istiyorum."
                                        }
                                        openWhatsApp(msg)
                                    },
                                    onOpenManualBooking = { showManualBookingDialog = true }
                                )
                            }

                            composable(RaksRoutes.BOOKING) {
                                BookingScreen(
                                    draft = draft,
                                    activeStaff = activeStaff,
                                    services = activeServices,
                                    shopSettings = shopSettings,
                                    userProfile = userProfile,
                                    visitCount = userProfile?.visitCount ?: 0L,
                                    onNameChange = viewModel::updateCustomerName,
                                    onPhoneChange = viewModel::updateCustomerPhone,
                                    onSelectService = viewModel::selectService,
                                    onSelectStaff = viewModel::selectStaff,
                                    onToggleFavoriteStaff = viewModel::toggleFavoriteStaff,
                                    onContinueClick = {
                                        if (viewModel.validateBookingStep()) {
                                            navController.navigate(RaksRoutes.DATE_TIME)
                                        }
                                    },
                                    onBack = { navController.popBackStack() },
                                    onOpenShopInfo = { showShopInfo = true }
                                )
                            }

                            composable(RaksRoutes.DATE_TIME) {
                                DateTimeScreen(
                                    draft = draft,
                                    days = viewModel.days,
                                    activeStaff = activeStaff,
                                    bookedSlotsMap = bookedSlotsMap,
                                    blockedSlotsMap = blockedSlotsMap,
                                    dayOccupiedAppointments = dayOccupied,
                                    userRole = userRole,
                                    shopSettings = shopSettings,
                                    onSelectDate = viewModel::selectDate,
                                    onSelectStaff = viewModel::selectStaff,
                                    onSelectTimeSlot = viewModel::selectTimeSlot,
                                    onToggleBarberBreak = viewModel::toggleBarberBreak,
                                    onContinueToSummary = {
                                        navController.navigate(RaksRoutes.SUMMARY)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(RaksRoutes.SUMMARY) {
                                val selectedStaff = staffList.firstOrNull { it.id == draft.selectedStaffId }
                                SummaryScreen(
                                    draft = draft,
                                    staff = selectedStaff,
                                    shopSettings = shopSettings,
                                    userProfile = userProfile,
                                    onSelectReminder = viewModel::selectReminderOption,
                                    onToggleRedeemLoyaltyReward = viewModel::setRedeemLoyaltyReward,
                                    onNoteChange = viewModel::updateCustomerNote,
                                    onConfirmBooking = {
                                        viewModel.confirmBooking {
                                            navController.navigate(RaksRoutes.SUCCESS) {
                                                popUpTo(RaksRoutes.BOOKING)
                                            }
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(RaksRoutes.SUCCESS) {
                                SuccessScreen(
                                    bookedPair = lastBooked,
                                    showPrices = shopSettings?.showPrices ?: true,
                                    loyaltyEnabled = shopSettings?.loyaltyEnabled ?: true,
                                    onGoToAppointments = {
                                        navigateToTab(RaksRoutes.APPOINTMENTS)
                                    },
                                    onNewBooking = {
                                        viewModel.resetDraftForNewBooking()
                                        navController.navigate(RaksRoutes.BOOKING) {
                                            popUpTo(RaksRoutes.HOME)
                                        }
                                    },
                                    onCallShop = { openDialer() },
                                    onWhatsAppShop = { appt ->
                                        val msg = if (appt != null) {
                                            "Merhaba Raks Berber, ben ${appt.customerName}. ${DateTimeUtils.formatDisplayDay(appt.dateIso)} ${appt.timeSlot} (${appt.staffName} - ${appt.serviceName}) randevum hakkında yazıyorum."
                                        } else {
                                            "Merhaba Raks Berber, randevum hakkında bilgi almak istiyorum."
                                        }
                                        openWhatsApp(msg)
                                    }
                                )
                            }

                            composable(RaksRoutes.APPOINTMENTS) {
                                AppointmentsScreen(
                                    userRole = userRole,
                                    currentUserId = viewModel.currentUserId,
                                    currentStaffId = currentStaffProfile?.id,
                                    showPrices = shopSettings?.showPrices ?: true,
                                    loyaltyEnabled = shopSettings?.loyaltyEnabled ?: true,
                                    appointmentsUiState = appointmentsUiState,
                                    filteredAppointments = filteredAppointments,
                                    staffList = staffList,
                                    remindersMap = remindersMap,
                                    selectedFilter = appointmentsFilter,
                                    searchQuery = searchQuery,
                                    canCancelAppointment = viewModel::canCancelAppointment,
                                    onFilterChange = viewModel::setAppointmentsFilter,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onCancelAppointment = viewModel::cancelAppointment,
                                    onUpdateStatus = viewModel::updateAppointmentStatus,
                                    onUpdateReminder = viewModel::updateAppointmentReminder,
                                    onRebook = { appt ->
                                        viewModel.rebookFrom(appt) {
                                            navController.navigate(RaksRoutes.DATE_TIME)
                                        }
                                    },
                                    onReviewAppointment = { appt ->
                                        promptStaffName = appt.staffName
                                        promptServiceName = appt.serviceName
                                        showReviewPromptDialog = true
                                    },
                                    onWhatsAppReminder = { appt ->
                                        val msg = "Merhaba ${appt.customerName}, Raks Berber'deki ${DateTimeUtils.formatDisplayDay(appt.dateIso)} saat ${appt.timeSlot} (${appt.serviceName} - ${appt.staffName}) randevunuzu hatırlatmak istedik."
                                        openWhatsApp(msg, targetPhone = appt.customerPhone)
                                    },
                                    onOpenManualBooking = { showManualBookingDialog = true },
                                    onOpenShopInfo = { showShopInfo = true }
                                )
                            }

                            composable(RaksRoutes.ABOUT) {
                                AboutScreen(
                                    reviews = reviewsList,
                                    shopSettings = shopSettings,
                                    onGoToReviews = {
                                        navController.navigate(RaksRoutes.REVIEWS)
                                    },
                                    onOpenGoogleReviews = {
                                        openGoogleReviews()
                                    },
                                    onOpenShopInfo = { showShopInfo = true },
                                    onCallShop = { openDialer() },
                                    onWhatsAppShop = {
                                        openWhatsApp("Merhaba Raks Berber, bilgi almak istiyorum.")
                                    },
                                    onGoToDownload = {
                                        navController.navigate(RaksRoutes.DOWNLOAD)
                                    },
                                    onOpenPrivacyPolicy = {
                                        openPrivacyPolicy()
                                    }
                                )
                            }

                            composable(RaksRoutes.PROFILE) {
                                ProfileScreen(
                                    displayName = draft.customerName,
                                    phone = draft.customerPhone,
                                    userEmail = userEmail,
                                    visitCount = userProfile?.visitCount ?: 0L,
                                    loyaltyEnabled = shopSettings?.loyaltyEnabled ?: true,
                                    loyaltyPoints = userProfile?.loyaltyPoints ?: 0L,
                                    loyaltyTargetPoints = shopSettings?.loyaltyTargetPoints ?: 50L,
                                    favoriteStaffName = activeStaff.firstOrNull { it.id == userProfile?.favoriteStaffId }?.name,
                                    staffCount = staffList.size,
                                    reviewCount = reviewsList.size,
                                    isAdmin = viewModel.isAdmin,
                                    userRole = userRole,
                                    isDeletingAccount = isDeletingAccount,
                                    onNameChange = viewModel::updateCustomerName,
                                    onPhoneChange = viewModel::updateCustomerPhone,
                                    onSaveProfileInfo = viewModel::saveUserProfileInfo,
                                    onGoToAppointments = {
                                        navigateToTab(RaksRoutes.APPOINTMENTS)
                                    },
                                    onGoToStaff = {
                                        navController.navigate(RaksRoutes.STAFF)
                                    },
                                    onGoToReviews = {
                                        navController.navigate(RaksRoutes.REVIEWS)
                                    },
                                    onOpenGoogleReviews = {
                                        openGoogleReviews()
                                    },
                                    onGoToAbout = {
                                        navigateToTab(RaksRoutes.ABOUT)
                                    },
                                    onOpenShopInfo = { showShopInfo = true },
                                    onCallShop = { openDialer() },
                                    onWhatsAppShop = {
                                        val namePart = draft.customerName.trim()
                                        val msg = if (namePart.isNotEmpty()) {
                                            "Merhaba Raks Berber, ben $namePart. Bilgi almak istiyorum."
                                        } else {
                                            "Merhaba Raks Berber, bilgi almak istiyorum."
                                        }
                                        openWhatsApp(msg)
                                    },
                                    onGoToDownload = {
                                        navController.navigate(RaksRoutes.DOWNLOAD)
                                    },
                                    onOpenPrivacyPolicy = {
                                        openPrivacyPolicy()
                                    },
                                    onDeleteAccountClick = {
                                        fun finalizeAccountDeletion() {
                                            signOutUser(
                                                credentialManager = credentialManagerDelegate.value,
                                                scope = scope,
                                                onSignOutComplete = onSignedOut
                                            )
                                        }
                                        viewModel.deleteCurrentAccount(
                                            forceAfterReauth = false,
                                            onDeleted = ::finalizeAccountDeletion,
                                            onRequiresRecentLogin = {
                                                reauthenticateWithGoogle(
                                                    context = context,
                                                    credentialManager = credentialManagerDelegate.value,
                                                    onReauthSuccess = {
                                                        viewModel.deleteCurrentAccount(
                                                            forceAfterReauth = true,
                                                            onDeleted = ::finalizeAccountDeletion,
                                                            onRequiresRecentLogin = {
                                                                viewModel.showMessage("Hesap silmek için lütfen çıkış yapıp tekrar giriş yapın.")
                                                            }
                                                        )
                                                    },
                                                    onReauthError = { msg ->
                                                        viewModel.showMessage(msg)
                                                    },
                                                    scope = scope,
                                                    onReauthCancelled = {
                                                        viewModel.showMessage("Hesap silme işlemi güvenlik doğrulaması yapılmadığı için iptal edildi.")
                                                    }
                                                )
                                            }
                                        )
                                    },
                                    onSignOutClick = {
                                        signOutUser(
                                            credentialManager = credentialManagerDelegate.value,
                                            scope = scope,
                                            onSignOutComplete = onSignedOut
                                        )
                                    }
                                )
                            }

                            composable(RaksRoutes.REVIEWS) {
                                ReviewsScreen(
                                    activeStaff = activeStaff,
                                    reviews = reviewsList,
                                    defaultAuthorName = draft.customerName,
                                    isSubmitting = isSubmittingReview,
                                    canDeleteReview = viewModel::canManageReview,
                                    onSubmitReview = { author, rating, comment, staffName, serviceName, redirect ->
                                        submitAndMaybeOpenGoogle(author, rating, comment, staffName, serviceName, redirect)
                                    },
                                    onDeleteReview = viewModel::deleteReview,
                                    onBack = { navController.popBackStack() },
                                    onOpenShopInfo = { showShopInfo = true }
                                )
                            }

                            composable(RaksRoutes.DOWNLOAD) {
                                DownloadScreen(
                                    shopSettings = shopSettings,
                                    onShowMessage = viewModel::showMessage,
                                    onBack = { navController.popBackStack() },
                                    onOpenShopInfo = { showShopInfo = true }
                                )
                            }

                            composable(RaksRoutes.STAFF) {
                                StaffScreen(
                                    userRole = userRole,
                                    staffUiState = staffUiState,
                                    staffList = staffList,
                                    services = allServices,
                                    currentStaffProfile = currentStaffProfile,
                                    favoriteStaffId = userProfile?.favoriteStaffId,
                                    allAppointments = allAppointments,
                                    barberBlocks = barberBlocks,
                                    shopSettings = shopSettings,
                                    currentUserEmail = viewModel.currentUserEmail,
                                    onAddStaff = viewModel::addStaff,
                                    onUpdateStaffPhoto = viewModel::updateStaffPhoto,
                                    onUpdateStaffHours = viewModel::updateStaffWorkingHours,
                                    onUpdateStaffDetails = viewModel::updateStaffDetails,
                                    onToggleStaffActive = viewModel::toggleStaffActive,
                                    onRemoveStaff = { staff, alsoRemoveAdmin ->
                                        viewModel.removeStaff(staff, alsoRemoveAdmin)
                                    },
                                    onPromoteStaffToAdmin = viewModel::promoteStaffToAdmin,
                                    onDemoteAdminToStaff = { email ->
                                        viewModel.demoteAdminToStaff(email)
                                    },
                                    onAddCurrentAdminAsStaff = viewModel::addCurrentAdminAsStaff,
                                    onToggleBarberBreak = viewModel::toggleBarberBreak,
                                    onBlockStaffFullDay = viewModel::blockStaffFullDay,
                                    onUnblockStaffFullDay = viewModel::unblockStaffFullDay,
                                    onAddAdminEmail = viewModel::addAdminEmail,
                                    onRemoveAdminEmail = { email, alsoRemoveFromStaff ->
                                        viewModel.removeAdminEmail(email, alsoRemoveFromStaff)
                                    },
                                    onUpdateShopHoursAndSettings = { openTime, closeTime, days, address, announcement, shopOpen ->
                                        viewModel.updateShopHoursAndAnnouncement(
                                            openTime = openTime,
                                            closeTime = closeTime,
                                            workingDays = days,
                                            shopAddress = address,
                                            announcement = announcement,
                                            shopOpen = shopOpen
                                        )
                                    },
                                    onTogglePriceVisibility = viewModel::updatePriceVisibility,
                                    onAddService = viewModel::addService,
                                    onUpdateService = viewModel::updateService,
                                    onDeleteService = viewModel::deleteService,
                                    onUpdateLoyaltySettings = viewModel::updateLoyaltySettings,
                                    onCreateManualBooking = viewModel::createManualAppointment,
                                    onMarkAppointmentCompleted = { appt ->
                                        viewModel.updateAppointmentStatus(appt, AppointmentModel.STATUS_COMPLETED)
                                    },
                                    onToggleFavoriteStaff = viewModel::toggleFavoriteStaff,
                                    onSelectStaffAndBook = { staff ->
                                        viewModel.selectStaff(staff.id)
                                        navController.navigate(RaksRoutes.BOOKING)
                                    },
                                    onOpenShopInfo = { showShopInfo = true },
                                    showBack = true,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
