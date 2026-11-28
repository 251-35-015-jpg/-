package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.auth.attemptAutoSignIn
import com.example.data.firebase.UiState
import com.example.data.model.PostCategory
import com.example.data.model.PostItem
import com.example.data.preferences.PreferencesManager
import com.example.data.repository.AdminRepository
import com.example.data.repository.FeedRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.SocialRepository
import com.example.ui.screens.AboutAndHelpScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityGuidelinesScreen
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.MonetizationGuideScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PostDetailScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.BondhumelaTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.BondhumelaViewModel
import com.example.ui.viewmodel.PostDetailViewModel
import com.example.util.toBanglaDigits
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object Routes {
    const val ROUTE_HOME = "home"
    const val ROUTE_SEARCH = "search"
    const val ROUTE_CREATE_POST = "create_post"
    const val ROUTE_NOTIFICATIONS = "notifications"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_USER_PROFILE = "user_profile/{userId}"
    const val ROUTE_POST_DETAIL = "post_detail/{postId}"
    const val ROUTE_EDIT_PROFILE = "edit_profile"
    const val ROUTE_EDIT_POST = "edit_post"
    const val ROUTE_REELS = "reels?startPostId={startPostId}"
    const val ROUTE_VIDEO_PLAYER = "video_player/{postId}"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_ADMIN = "admin_dashboard"
    const val ROUTE_PRIVACY = "privacy_policy"
    const val ROUTE_GUIDELINES = "community_guidelines"
    const val ROUTE_ABOUT = "about_help"
    const val ROUTE_MONETIZATION = "monetization_guide"

    fun userProfile(userId: String) = "user_profile/$userId"
    fun postDetail(postId: String) = "post_detail/$postId"
    fun reels(startPostId: String? = null) =
        if (startPostId.isNullOrBlank()) "reels" else "reels?startPostId=$startPostId"
    fun videoPlayer(postId: String) = "video_player/$postId"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    BottomTab(Routes.ROUTE_HOME, "হোম", Icons.Filled.Home, Icons.Outlined.Home, "tab_home"),
    BottomTab(Routes.ROUTE_SEARCH, "সার্চ", Icons.Filled.Search, Icons.Outlined.Search, "tab_search"),
    BottomTab(Routes.ROUTE_CREATE_POST, "পোস্ট করুন", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "tab_create_post"),
    BottomTab(Routes.ROUTE_NOTIFICATIONS, "নোটিফিকেশন", Icons.Filled.Notifications, Icons.Outlined.Notifications, "tab_notifications"),
    BottomTab(Routes.ROUTE_PROFILE, "প্রোফাইল", Icons.Filled.Person, Icons.Outlined.Person, "tab_profile")
)

@Composable
fun BondhumelaRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { PreferencesManager(context.applicationContext) }
    val onboardingDone by prefs.onboardingDone.collectAsStateWithLifecycle(initialValue = null)
    val darkModeEnabled by prefs.darkModeEnabled.collectAsStateWithLifecycle(initialValue = false)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var startupCheckFinished by remember { mutableStateOf(false) }
    var preAuthSubScreen by remember { mutableStateOf<String?>(null) }
    var openProfileSetupOnEntry by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        val credentialManager = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                startupCheckFinished = true
            },
            onUnauthenticated = {
                startupCheckFinished = true
            },
            scope = this
        )
        delay(650)
        startupCheckFinished = true
    }

    BondhumelaTheme(darkTheme = darkModeEnabled) {
        when {
            !startupCheckFinished || onboardingDone == null -> {
                SplashScreen()
            }
            onboardingDone == false -> {
                OnboardingScreen(
                    onFinishOnboarding = {
                        scope.launch { prefs.setOnboardingDone(true) }
                    }
                )
            }
            currentUser == null -> {
                when (preAuthSubScreen) {
                    Routes.ROUTE_PRIVACY -> PrivacyPolicyScreen(
                        onBack = { preAuthSubScreen = null },
                        onOpenCommunityGuidelines = { preAuthSubScreen = Routes.ROUTE_GUIDELINES }
                    )
                    Routes.ROUTE_GUIDELINES -> CommunityGuidelinesScreen(
                        onBack = { preAuthSubScreen = null },
                        onOpenPrivacyPolicy = { preAuthSubScreen = Routes.ROUTE_PRIVACY }
                    )
                    else -> AuthScreen(
                        onAuthSuccess = {
                            openProfileSetupOnEntry = false
                            currentUser = Firebase.auth.currentUser
                        },
                        onRegistrationSuccess = {
                            openProfileSetupOnEntry = true
                            currentUser = Firebase.auth.currentUser
                        },
                        onOpenPrivacyPolicy = { preAuthSubScreen = Routes.ROUTE_PRIVACY },
                        onOpenCommunityGuidelines = { preAuthSubScreen = Routes.ROUTE_GUIDELINES }
                    )
                }
            }
            else -> {
                val uid = currentUser!!.uid
                key(uid) {
                    AuthenticatedBondhumelaShell(
                        currentUserId = uid,
                        prefs = prefs,
                        darkModeEnabled = darkModeEnabled,
                        openProfileSetupOnEntry = openProfileSetupOnEntry,
                        onConsumedProfileSetup = { openProfileSetupOnEntry = false },
                        onToggleDarkMode = { enabled ->
                            scope.launch { prefs.setDarkMode(enabled) }
                        },
                        onSignedOut = {
                            openProfileSetupOnEntry = false
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedBondhumelaShell(
    currentUserId: String,
    prefs: PreferencesManager,
    darkModeEnabled: Boolean,
    openProfileSetupOnEntry: Boolean,
    onConsumedProfileSetup: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSignedOut: () -> Unit
) {
    val viewModel: BondhumelaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                BondhumelaViewModel(
                    currentUserId = currentUserId,
                    profileRepository = ProfileRepository(db),
                    feedRepository = FeedRepository(db),
                    socialRepository = SocialRepository(db),
                    adminRepository = AdminRepository(db),
                    preferencesManager = prefs
                )
            }
        }
    )

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val unreadCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.privateInfoState.collectAsStateWithLifecycle()
    var editingPost by remember { mutableStateOf<PostItem?>(null) }
    var createInitialCategory by remember { mutableStateOf<PostCategory?>(null) }

    LaunchedEffect(privateInfoState) {
        val info = (privateInfoState as? UiState.Success)?.data
        if (info != null && info.darkMode != darkModeEnabled) {
            onToggleDarkMode(info.darkMode)
        }
    }

    LaunchedEffect(openProfileSetupOnEntry) {
        if (openProfileSetupOnEntry) {
            onConsumedProfileSetup()
            viewModel.emitToast("বন্ধুমেলায় স্বাগতম! আপনার প্রোফাইল তথ্য সাজিয়ে নিন।")
            navController.navigate(Routes.ROUTE_EDIT_PROFILE)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in mainTabs.map { it.route }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !isWideScreen) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    if (tab.route == Routes.ROUTE_NOTIFICATIONS && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadCount.toBanglaDigits()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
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
                if (showTopLevelNav && isWideScreen) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    if (tab.route == Routes.ROUTE_NOTIFICATIONS && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadCount.toBanglaDigits()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.ROUTE_HOME
                    ) {
                        composable(Routes.ROUTE_HOME) {
                            HomeFeedScreen(
                                viewModel = viewModel,
                                currentUserId = currentUserId,
                                onOpenCreatePost = {
                                    createInitialCategory = null
                                    navigateTopTab(Routes.ROUTE_CREATE_POST)
                                },
                                onOpenReels = { startPostId ->
                                    navController.navigate(Routes.reels(startPostId))
                                },
                                onOpenVideoPlayer = { postId ->
                                    navController.navigate(Routes.videoPlayer(postId))
                                },
                                onEditPost = { post ->
                                    editingPost = post
                                    navController.navigate(Routes.ROUTE_EDIT_POST)
                                },
                                onOpenPostDetail = { postId -> navController.navigate(Routes.postDetail(postId)) },
                                onOpenUserProfile = { uid ->
                                    if (uid == currentUserId) navigateTopTab(Routes.ROUTE_PROFILE)
                                    else navController.navigate(Routes.userProfile(uid))
                                },
                                onOpenAdminDashboard = { navController.navigate(Routes.ROUTE_ADMIN) }
                            )
                        }

                        composable(Routes.ROUTE_SEARCH) {
                            SearchScreen(
                                viewModel = viewModel,
                                onOpenUserProfile = { uid ->
                                    if (uid == currentUserId) navigateTopTab(Routes.ROUTE_PROFILE)
                                    else navController.navigate(Routes.userProfile(uid))
                                }
                            )
                        }

                        composable(Routes.ROUTE_CREATE_POST) {
                            CreatePostScreen(
                                viewModel = viewModel,
                                initialCategory = createInitialCategory,
                                onPostSaved = {
                                    createInitialCategory = null
                                    navigateTopTab(Routes.ROUTE_HOME)
                                }
                            )
                        }

                        composable(Routes.ROUTE_EDIT_POST) {
                            CreatePostScreen(
                                viewModel = viewModel,
                                editingPost = editingPost,
                                onBack = { navController.popBackStack() },
                                onPostSaved = {
                                    editingPost = null
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(Routes.ROUTE_NOTIFICATIONS) {
                            NotificationsScreen(
                                viewModel = viewModel,
                                onOpenPostDetail = { postId -> navController.navigate(Routes.postDetail(postId)) },
                                onOpenUserProfile = { uid ->
                                    if (uid == currentUserId) navigateTopTab(Routes.ROUTE_PROFILE)
                                    else navController.navigate(Routes.userProfile(uid))
                                }
                            )
                        }

                        composable(Routes.ROUTE_PROFILE) {
                            ProfileScreen(
                                viewModel = viewModel,
                                currentUserId = currentUserId,
                                targetUserId = currentUserId,
                                showBackButton = false,
                                onBack = {},
                                onEditProfile = { navController.navigate(Routes.ROUTE_EDIT_PROFILE) },
                                onOpenSettings = { navController.navigate(Routes.ROUTE_SETTINGS) },
                                onOpenAdminDashboard = { navController.navigate(Routes.ROUTE_ADMIN) },
                                onOpenPostDetail = { postId -> navController.navigate(Routes.postDetail(postId)) },
                                onOpenVideo = { post ->
                                    if (post.isReel) navController.navigate(Routes.reels(post.id))
                                    else navController.navigate(Routes.videoPlayer(post.id))
                                },
                                onEditPost = { post ->
                                    editingPost = post
                                    navController.navigate(Routes.ROUTE_EDIT_POST)
                                },
                                onOpenUserProfile = { uid ->
                                    if (uid != currentUserId) navController.navigate(Routes.userProfile(uid))
                                }
                            )
                        }

                        composable(
                            route = Routes.ROUTE_USER_PROFILE,
                            arguments = listOf(navArgument("userId") { type = NavType.StringType })
                        ) { entry ->
                            val targetUid = entry.arguments?.getString("userId").orEmpty()
                            ProfileScreen(
                                viewModel = viewModel,
                                currentUserId = currentUserId,
                                targetUserId = targetUid,
                                showBackButton = true,
                                onBack = { navController.popBackStack() },
                                onEditProfile = { navController.navigate(Routes.ROUTE_EDIT_PROFILE) },
                                onOpenSettings = { navController.navigate(Routes.ROUTE_SETTINGS) },
                                onOpenAdminDashboard = { navController.navigate(Routes.ROUTE_ADMIN) },
                                onOpenPostDetail = { postId -> navController.navigate(Routes.postDetail(postId)) },
                                onOpenVideo = { post ->
                                    if (post.isReel) navController.navigate(Routes.reels(post.id))
                                    else navController.navigate(Routes.videoPlayer(post.id))
                                },
                                onEditPost = { post ->
                                    editingPost = post
                                    navController.navigate(Routes.ROUTE_EDIT_POST)
                                },
                                onOpenUserProfile = { uid ->
                                    if (uid == currentUserId) navigateTopTab(Routes.ROUTE_PROFILE)
                                    else if (uid != targetUid) navController.navigate(Routes.userProfile(uid))
                                }
                            )
                        }

                        composable(
                            route = Routes.ROUTE_POST_DETAIL,
                            arguments = listOf(navArgument("postId") { type = NavType.StringType })
                        ) { entry ->
                            val postId = entry.arguments?.getString("postId").orEmpty()
                            val detailVm: PostDetailViewModel = viewModel(
                                key = "${currentUserId}_$postId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                        PostDetailViewModel(postId, FeedRepository(db))
                                    }
                                }
                            )
                            PostDetailScreen(
                                postId = postId,
                                mainViewModel = viewModel,
                                detailViewModel = detailVm,
                                currentUserId = currentUserId,
                                onBack = { navController.popBackStack() },
                                onOpenUserProfile = { uid ->
                                    if (uid == currentUserId) navigateTopTab(Routes.ROUTE_PROFILE)
                                    else navController.navigate(Routes.userProfile(uid))
                                },
                                onOpenVideo = { post ->
                                    if (post.isReel) navController.navigate(Routes.reels(post.id))
                                    else navController.navigate(Routes.videoPlayer(post.id))
                                }
                            )
                        }

                        composable(
                            route = Routes.ROUTE_REELS,
                            arguments = listOf(
                                navArgument("startPostId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val startPostId = entry.arguments?.getString("startPostId")
                            ReelsScreen(
                                viewModel = viewModel,
                                currentUserId = currentUserId,
                                startPostId = startPostId,
                                onBack = { navController.popBackStack() },
                                onCreateReel = {
                                    createInitialCategory = PostCategory.REEL
                                    navController.popBackStack()
                                    navigateTopTab(Routes.ROUTE_CREATE_POST)
                                },
                                onEditPost = { post ->
                                    editingPost = post
                                    navController.navigate(Routes.ROUTE_EDIT_POST)
                                },
                                onOpenUserProfile = { uid ->
                                    if (uid == currentUserId) navigateTopTab(Routes.ROUTE_PROFILE)
                                    else navController.navigate(Routes.userProfile(uid))
                                },
                                onOpenPostDetail = { postId -> navController.navigate(Routes.postDetail(postId)) }
                            )
                        }

                        composable(
                            route = Routes.ROUTE_VIDEO_PLAYER,
                            arguments = listOf(navArgument("postId") { type = NavType.StringType })
                        ) { entry ->
                            val postId = entry.arguments?.getString("postId").orEmpty()
                            val detailVm: PostDetailViewModel = viewModel(
                                key = "vid_${currentUserId}_$postId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                        PostDetailViewModel(postId, FeedRepository(db))
                                    }
                                }
                            )
                            VideoPlayerScreen(
                                postId = postId,
                                mainViewModel = viewModel,
                                detailViewModel = detailVm,
                                currentUserId = currentUserId,
                                onBack = { navController.popBackStack() },
                                onOpenPostDetail = { id -> navController.navigate(Routes.postDetail(id)) },
                                onOpenUserProfile = { uid ->
                                    if (uid == currentUserId) navigateTopTab(Routes.ROUTE_PROFILE)
                                    else navController.navigate(Routes.userProfile(uid))
                                }
                            )
                        }

                        composable(Routes.ROUTE_EDIT_PROFILE) {
                            EditProfileScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.ROUTE_SETTINGS) {
                            SettingsScreen(
                                viewModel = viewModel,
                                darkModeEnabled = darkModeEnabled,
                                onToggleDarkMode = onToggleDarkMode,
                                onBack = { navController.popBackStack() },
                                onOpenEditProfile = { navController.navigate(Routes.ROUTE_EDIT_PROFILE) },
                                onOpenPrivacyPolicy = { navController.navigate(Routes.ROUTE_PRIVACY) },
                                onOpenCommunityGuidelines = { navController.navigate(Routes.ROUTE_GUIDELINES) },
                                onOpenAboutAndHelp = { navController.navigate(Routes.ROUTE_ABOUT) },
                                onOpenMonetizationGuide = { navController.navigate(Routes.ROUTE_MONETIZATION) },
                                onSignedOut = onSignedOut
                            )
                        }

                        composable(Routes.ROUTE_ADMIN) {
                            val adminVm: AdminViewModel = viewModel(
                                key = "admin_$currentUserId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                        AdminViewModel(AdminRepository(db))
                                    }
                                }
                            )
                            AdminDashboardScreen(
                                adminViewModel = adminVm,
                                mainViewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.ROUTE_PRIVACY) {
                            PrivacyPolicyScreen(
                                onBack = { navController.popBackStack() },
                                onOpenCommunityGuidelines = {
                                    navController.navigate(Routes.ROUTE_GUIDELINES) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(Routes.ROUTE_GUIDELINES) {
                            CommunityGuidelinesScreen(
                                onBack = { navController.popBackStack() },
                                onOpenPrivacyPolicy = {
                                    navController.navigate(Routes.ROUTE_PRIVACY) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(Routes.ROUTE_ABOUT) {
                            AboutAndHelpScreen(onBack = { navController.popBackStack() })
                        }

                        composable(Routes.ROUTE_MONETIZATION) {
                            MonetizationGuideScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
