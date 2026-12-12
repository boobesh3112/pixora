package com.pixora.app.core.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pixora.app.MainUiState
import com.pixora.app.PixoraAppContainer
import com.pixora.app.R
import com.pixora.app.core.components.PixoraBottomNavBar
import com.pixora.app.core.components.PixoraBottomTab
import com.pixora.app.core.components.PixoraExtendedGradientFab
import com.pixora.app.core.components.PixoraGradientFab
import com.pixora.app.core.components.PixoraToastHost
import com.pixora.app.core.components.rememberPixoraToastController
import com.pixora.app.core.design.PixoraMotion
import com.pixora.app.core.design.rememberReducedMotionEnabled
import com.pixora.app.domain.model.ThemeMode
import com.pixora.app.feature.addproduct.AddEditProductScreen
import com.pixora.app.feature.addproduct.AddEditProductViewModel
import com.pixora.app.feature.addproduct.AddProductRoute
import com.pixora.app.feature.backup.BackupRestoreRoute
import com.pixora.app.feature.backup.BackupRestoreScreen
import com.pixora.app.feature.backup.BackupRestoreViewModel
import com.pixora.app.feature.cart.CartRoute
import com.pixora.app.feature.cart.CartScreen
import com.pixora.app.feature.cart.CartViewModel
import com.pixora.app.feature.categories.CategoriesScreen
import com.pixora.app.feature.categories.CategoriesViewModel
import com.pixora.app.feature.favorites.FavoritesScreen
import com.pixora.app.feature.favorites.FavoritesViewModel
import com.pixora.app.feature.history.ShareHistoryRoute
import com.pixora.app.feature.history.ShareHistoryScreen
import com.pixora.app.feature.history.ShareHistoryViewModel
import com.pixora.app.feature.home.HomeCategoryFilter
import com.pixora.app.feature.home.HomeScreen
import com.pixora.app.feature.home.HomeViewModel
import com.pixora.app.feature.onboarding.OnboardingScreen
import com.pixora.app.feature.productdetails.ProductDetailsRoute
import com.pixora.app.feature.productdetails.ProductDetailsScreen
import com.pixora.app.feature.productdetails.ProductDetailsViewModel
import com.pixora.app.feature.profile.ProfileSetupScreen
import com.pixora.app.feature.profile.ProfileSetupViewModel
import com.pixora.app.feature.settings.SettingsScreen
import com.pixora.app.feature.sharing.ReadyToShareScreen
import com.pixora.app.feature.sharing.ReadyToShareViewModel
import com.pixora.app.feature.sharing.SharingRoute
import com.pixora.app.feature.splash.SplashScreen
import com.pixora.app.feature.storage.StorageManagerRoute
import com.pixora.app.feature.storage.StorageManagerScreen
import com.pixora.app.feature.storage.StorageManagerViewModel
import kotlin.math.roundToInt

private const val TAB_SLIDE_DURATION_MS = 260
private const val TAB_FADE_IN_DURATION_MS = 220
private const val TAB_FADE_OUT_DURATION_MS = 180
private const val DETAIL_TRANSITION_DURATION_MS = 290
private const val DETAIL_FADE_IN_DURATION_MS = 260
private const val DETAIL_FADE_OUT_DURATION_MS = 220
private const val SPLASH_EXIT_DURATION_MS = 260
private const val SPLASH_ENTER_DURATION_MS = 300
private const val SETUP_EXIT_DURATION_MS = 260

private fun bottomTabIndex(route: String?): Int = when (route) {
    PixoraRoutes.HOME -> 0
    PixoraRoutes.CATEGORIES -> 1
    PixoraRoutes.FAVORITES -> 2
    PixoraRoutes.SETTINGS -> 3
    else -> -1
}

private fun isEntryShellRoute(route: String?): Boolean =
    route == PixoraRoutes.SPLASH || route == PixoraRoutes.ONBOARDING || route == PixoraRoutes.PROFILE_SETUP

@Composable
fun PixoraNavGraph(
    uiState: MainUiState,
    appContainer: PixoraAppContainer,
    onCompleteOnboarding: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleSoundEffects: (Boolean) -> Unit,
    onRefreshStorageUsage: () -> Unit,
    onClearShareHistory: () -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val context = LocalContext.current
    val soundEffects = appContainer.soundEffectManager
    val reducedMotion = rememberReducedMotionEnabled()
    val toastController = rememberPixoraToastController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in PixoraRoutes.bottomNavRoutes

    // Pre-warm HomeViewModel during Splash so Room catalogue & categories are ready on frame 1
    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(
            productRepository = appContainer.productRepository,
            categoryRepository = appContainer.categoryRepository,
            cartRepository = appContainer.cartRepository,
            imageStorageManager = appContainer.imageStorageManager,
        ),
    )

    // Relay for tap-to-filter navigation from Categories -> Home Catalogue
    var pendingHomeFilter by remember { mutableStateOf<HomeCategoryFilter?>(null) }

    // Staggered GPU dashboard entrance trigger after completing or skipping Profile Setup
    var pendingDashboardEntrance by remember { mutableStateOf(false) }

    // Unified Hoisted FAB state (eliminates dual-FAB transition jerk & parent relayout)
    var isHomeFabVisibleOnScroll by remember { mutableStateOf(true) }
    var addCategoryTrigger by remember { mutableIntStateOf(0) }
    var lastActiveFabRoute by remember { mutableStateOf(PixoraRoutes.HOME) }

    LaunchedEffect(currentRoute) {
        isHomeFabVisibleOnScroll = true
        if (currentRoute == PixoraRoutes.HOME || currentRoute == PixoraRoutes.CATEGORIES) {
            lastActiveFabRoute = currentRoute
        }
    }

    val showHoistedFab = (currentRoute == PixoraRoutes.HOME && isHomeFabVisibleOnScroll) ||
        currentRoute == PixoraRoutes.CATEGORIES

    fun switchToTab(route: String) {
        navController.navigate(route) {
            popUpTo(PixoraRoutes.HOME) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openProductDetails(productId: Long) {
        navController.navigate(ProductDetailsRoute.create(productId)) {
            launchSingleTop = true
        }
    }

    fun openAddProduct() {
        navController.navigate(AddProductRoute.addPattern) {
            launchSingleTop = true
        }
    }

    fun openEditProduct(productId: Long) {
        navController.navigate(AddProductRoute.edit(productId)) {
            launchSingleTop = true
        }
    }

    fun openCart() {
        navController.navigate(CartRoute.route) {
            launchSingleTop = true
        }
    }

    fun openReadyToShare() {
        navController.navigate(SharingRoute.route) {
            launchSingleTop = true
        }
    }

    fun openShareHistory() {
        navController.navigate(ShareHistoryRoute.route) {
            launchSingleTop = true
        }
    }

    fun openBackupRestore() {
        navController.navigate(BackupRestoreRoute.route) {
            launchSingleTop = true
        }
    }

    fun openStorageManager() {
        navController.navigate(StorageManagerRoute.route) {
            launchSingleTop = true
        }
    }

    fun handleCartIconClick() {
        openCart()
    }

    fun showAddedToCartToast() {
        soundEffects.playCartAdd()
        toastController.showCartAction(
            message = context.getString(R.string.toast_added_to_cart),
            actionLabel = context.getString(R.string.action_view_cart),
            onViewCart = ::openCart,
        )
    }

    fun showRemovedFromCartToast(onUndo: () -> Unit) {
        soundEffects.playRemove()
        toastController.showUndoInfo(
            message = context.getString(R.string.toast_removed_from_cart),
            actionLabel = context.getString(R.string.action_undo),
            onUndo = onUndo,
        )
    }

    fun showErrorToastWithSound(message: String) {
        soundEffects.playError()
        toastController.showError(message)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            AnimatedVisibility(
                visible = showHoistedFab,
                enter = if (reducedMotion) {
                    EnterTransition.None
                } else {
                    scaleIn(
                        initialScale = 0.80f,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = 420f,
                        ),
                    ) + fadeIn(animationSpec = tween(durationMillis = 180))
                },
                exit = if (reducedMotion) {
                    ExitTransition.None
                } else {
                    scaleOut(
                        targetScale = 0.80f,
                        animationSpec = tween(durationMillis = 150),
                    ) + fadeOut(animationSpec = tween(durationMillis = 150))
                },
            ) {
                AnimatedContent(
                    targetState = lastActiveFabRoute,
                    transitionSpec = {
                        if (reducedMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.88f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                            )) togetherWith (fadeOut(tween(120)) + scaleOut(
                                targetScale = 0.88f,
                                animationSpec = tween(120),
                            ))
                        }
                    },
                    label = "hoisted_fab_morph",
                ) { fabRoute ->
                    if (fabRoute == PixoraRoutes.CATEGORIES) {
                        PixoraExtendedGradientFab(
                            text = stringResource(R.string.categories_add_cta),
                            icon = Icons.Outlined.Add,
                            onClick = { addCategoryTrigger++ },
                            testTag = "categories_add_fab",
                        )
                    } else {
                        PixoraGradientFab(
                            icon = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.cd_add_product),
                            onClick = ::openAddProduct,
                            testTag = "home_add_product_fab",
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (showBottomBar) {
                PixoraBottomNavBar(
                    currentRoute = currentRoute,
                    onSelectTab = { tab: PixoraBottomTab -> switchToTab(tab.route) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            NavHost(
                navController = navController,
                startDestination = PixoraRoutes.SPLASH,
                enterTransition = {
                    if (reducedMotion) {
                        EnterTransition.None
                    } else {
                        val initialRoute = initialState.destination.route
                        val targetRoute = targetState.destination.route
                        val initialTab = bottomTabIndex(initialRoute)
                        val targetTab = bottomTabIndex(targetRoute)

                        when {
                            initialTab >= 0 && targetTab >= 0 -> {
                                val direction = if (targetTab >= initialTab) 1 else -1
                                slideInHorizontally(
                                    animationSpec = tween(
                                        durationMillis = TAB_SLIDE_DURATION_MS,
                                        easing = PixoraMotion.EnterEasing,
                                    ),
                                    initialOffsetX = { fullWidth ->
                                        (fullWidth * 0.14f * direction).roundToInt()
                                    },
                                ) + fadeIn(
                                    animationSpec = tween(
                                        durationMillis = TAB_FADE_IN_DURATION_MS,
                                        easing = PixoraMotion.EnterEasing,
                                    ),
                                )
                            }

                            initialRoute == PixoraRoutes.SPLASH -> {
                                // Lag-free GPU cross-dissolve + gentle zoom-in from Splash
                                fadeIn(
                                    animationSpec = tween(
                                        durationMillis = SPLASH_ENTER_DURATION_MS,
                                        easing = FastOutSlowInEasing,
                                    ),
                                ) + scaleIn(
                                    initialScale = 0.97f,
                                    animationSpec = tween(
                                        durationMillis = SPLASH_ENTER_DURATION_MS,
                                        easing = FastOutSlowInEasing,
                                    ),
                                )
                            }

                            initialRoute == PixoraRoutes.PROFILE_SETUP && targetRoute == PixoraRoutes.HOME -> {
                                // Dashboard stages handle the fluid staggered GPU entrance
                                fadeIn(
                                    animationSpec = tween(
                                        durationMillis = 220,
                                        easing = PixoraMotion.EnterEasing,
                                    ),
                                )
                            }

                            isEntryShellRoute(initialRoute) -> {
                                fadeIn(
                                    animationSpec = tween(
                                        durationMillis = DETAIL_FADE_IN_DURATION_MS,
                                        easing = PixoraMotion.EnterEasing,
                                    ),
                                )
                            }

                            else -> {
                                // Forward glide into Detail / Flow screens (+28% -> 0%)
                                slideInHorizontally(
                                    animationSpec = tween(
                                        durationMillis = DETAIL_TRANSITION_DURATION_MS,
                                        easing = PixoraMotion.EnterEasing,
                                    ),
                                    initialOffsetX = { fullWidth ->
                                        (fullWidth * 0.28f).roundToInt()
                                    },
                                ) + fadeIn(
                                    animationSpec = tween(
                                        durationMillis = DETAIL_FADE_IN_DURATION_MS,
                                        easing = PixoraMotion.EnterEasing,
                                    ),
                                )
                            }
                        }
                    }
                },
                exitTransition = {
                    if (reducedMotion) {
                        ExitTransition.None
                    } else {
                        val initialRoute = initialState.destination.route
                        val targetRoute = targetState.destination.route
                        val initialTab = bottomTabIndex(initialRoute)
                        val targetTab = bottomTabIndex(targetRoute)

                        when {
                            initialTab >= 0 && targetTab >= 0 -> {
                                val direction = if (targetTab >= initialTab) -1 else 1
                                slideOutHorizontally(
                                    animationSpec = tween(
                                        durationMillis = TAB_SLIDE_DURATION_MS,
                                        easing = PixoraMotion.ExitEasing,
                                    ),
                                    targetOffsetX = { fullWidth ->
                                        (fullWidth * 0.14f * direction).roundToInt()
                                    },
                                ) + fadeOut(
                                    animationSpec = tween(
                                        durationMillis = TAB_FADE_OUT_DURATION_MS,
                                        easing = PixoraMotion.ExitEasing,
                                    ),
                                )
                            }

                            initialRoute == PixoraRoutes.SPLASH -> {
                                // Smooth GPU cross-dissolve + subtle scale-out leaving Splash
                                fadeOut(
                                    animationSpec = tween(
                                        durationMillis = SPLASH_EXIT_DURATION_MS,
                                        easing = FastOutSlowInEasing,
                                    ),
                                ) + scaleOut(
                                    targetScale = 1.03f,
                                    animationSpec = tween(
                                        durationMillis = SPLASH_EXIT_DURATION_MS,
                                        easing = FastOutSlowInEasing,
                                    ),
                                )
                            }

                            initialRoute == PixoraRoutes.PROFILE_SETUP && targetRoute == PixoraRoutes.HOME -> {
                                // Smooth slide/fade out of Profile Setup into staggered Dashboard
                                slideOutHorizontally(
                                    animationSpec = tween(
                                        durationMillis = SETUP_EXIT_DURATION_MS,
                                        easing = PixoraMotion.ExitEasing,
                                    ),
                                    targetOffsetX = { fullWidth ->
                                        -(fullWidth * 0.14f).roundToInt()
                                    },
                                ) + fadeOut(
                                    animationSpec = tween(
                                        durationMillis = SETUP_EXIT_DURATION_MS,
                                        easing = PixoraMotion.ExitEasing,
                                    ),
                                )
                            }

                            isEntryShellRoute(initialRoute) -> {
                                fadeOut(
                                    animationSpec = tween(
                                        durationMillis = DETAIL_FADE_OUT_DURATION_MS,
                                        easing = PixoraMotion.ExitEasing,
                                    ),
                                )
                            }

                            else -> {
                                // Previous screen subtly recedes with parallax depth (0% -> -10%)
                                slideOutHorizontally(
                                    animationSpec = tween(
                                        durationMillis = DETAIL_TRANSITION_DURATION_MS,
                                        easing = PixoraMotion.ExitEasing,
                                    ),
                                    targetOffsetX = { fullWidth ->
                                        -(fullWidth * 0.10f).roundToInt()
                                    },
                                ) + fadeOut(
                                    animationSpec = tween(
                                        durationMillis = DETAIL_FADE_IN_DURATION_MS,
                                        easing = PixoraMotion.ExitEasing,
                                    ),
                                    targetAlpha = 0.85f,
                                )
                            }
                        }
                    }
                },
                popEnterTransition = {
                    if (reducedMotion) {
                        EnterTransition.None
                    } else {
                        val initialTab = bottomTabIndex(initialState.destination.route)
                        val targetTab = bottomTabIndex(targetState.destination.route)

                        if (initialTab >= 0 && targetTab >= 0) {
                            val direction = if (targetTab >= initialTab) 1 else -1
                            slideInHorizontally(
                                animationSpec = tween(
                                    durationMillis = TAB_SLIDE_DURATION_MS,
                                    easing = PixoraMotion.EnterEasing,
                                ),
                                initialOffsetX = { fullWidth ->
                                    (fullWidth * 0.14f * direction).roundToInt()
                                },
                            ) + fadeIn(
                                animationSpec = tween(
                                    durationMillis = TAB_FADE_IN_DURATION_MS,
                                    easing = PixoraMotion.EnterEasing,
                                ),
                            )
                        } else {
                            // Parallax return (-10% -> 0%)
                            slideInHorizontally(
                                animationSpec = tween(
                                    durationMillis = DETAIL_TRANSITION_DURATION_MS,
                                    easing = PixoraMotion.EnterEasing,
                                ),
                                initialOffsetX = { fullWidth ->
                                    -(fullWidth * 0.10f).roundToInt()
                                },
                            ) + fadeIn(
                                animationSpec = tween(
                                    durationMillis = DETAIL_FADE_IN_DURATION_MS,
                                    easing = PixoraMotion.EnterEasing,
                                ),
                                initialAlpha = 0.85f,
                            )
                        }
                    }
                },
                popExitTransition = {
                    if (reducedMotion) {
                        ExitTransition.None
                    } else {
                        val initialTab = bottomTabIndex(initialState.destination.route)
                        val targetTab = bottomTabIndex(targetState.destination.route)

                        if (initialTab >= 0 && targetTab >= 0) {
                            val direction = if (targetTab >= initialTab) -1 else 1
                            slideOutHorizontally(
                                animationSpec = tween(
                                    durationMillis = TAB_SLIDE_DURATION_MS,
                                    easing = PixoraMotion.ExitEasing,
                                ),
                                targetOffsetX = { fullWidth ->
                                    (fullWidth * 0.14f * direction).roundToInt()
                                },
                            ) + fadeOut(
                                animationSpec = tween(
                                    durationMillis = TAB_FADE_OUT_DURATION_MS,
                                    easing = PixoraMotion.ExitEasing,
                                ),
                            )
                        } else {
                            // Reverse mirror slide out (0% -> +28%)
                            slideOutHorizontally(
                                animationSpec = tween(
                                    durationMillis = DETAIL_TRANSITION_DURATION_MS,
                                    easing = PixoraMotion.ExitEasing,
                                ),
                                targetOffsetX = { fullWidth ->
                                    (fullWidth * 0.28f).roundToInt()
                                },
                            ) + fadeOut(
                                animationSpec = tween(
                                    durationMillis = DETAIL_FADE_OUT_DURATION_MS,
                                    easing = PixoraMotion.ExitEasing,
                                ),
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                // 1. Splash Screen
                composable(PixoraRoutes.SPLASH) {
                    SplashScreen(
                        isPrefsLoaded = uiState.isLoaded,
                        onboardingCompleted = uiState.onboardingCompleted,
                        onNavigateToOnboarding = {
                            navController.navigate(PixoraRoutes.ONBOARDING) {
                                popUpTo(PixoraRoutes.SPLASH) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToHome = {
                            navController.navigate(PixoraRoutes.HOME) {
                                popUpTo(PixoraRoutes.SPLASH) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }

                // 2. Onboarding 3-Slide Carousel
                composable(PixoraRoutes.ONBOARDING) {
                    OnboardingScreen(
                        onFinishOnboarding = {
                            onCompleteOnboarding()
                            navController.navigate(PixoraRoutes.PROFILE_SETUP) {
                                popUpTo(PixoraRoutes.ONBOARDING) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }

                // 3a. Initial Profile Setup (after Onboarding)
                composable(PixoraRoutes.PROFILE_SETUP) {
                    val profileViewModel: ProfileSetupViewModel = viewModel(
                        factory = ProfileSetupViewModel.factory(appContainer.userSettingsRepository),
                    )
                    ProfileSetupScreen(
                        viewModel = profileViewModel,
                        isEditMode = false,
                        onNavigateBack = {
                            pendingDashboardEntrance = true
                            navController.navigate(PixoraRoutes.HOME) {
                                popUpTo(PixoraRoutes.PROFILE_SETUP) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onComplete = {
                            onRefreshStorageUsage()
                            pendingDashboardEntrance = true
                            navController.navigate(PixoraRoutes.HOME) {
                                popUpTo(PixoraRoutes.PROFILE_SETUP) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onShowSuccessToast = { message -> toastController.showSuccess(message) },
                        onShowErrorToast = ::showErrorToastWithSound,
                    )
                }

                // 3b. Edit Business Profile (from Home Welcome Card or Settings Profile Card)
                composable(PixoraRoutes.PROFILE_EDIT) {
                    val profileViewModel: ProfileSetupViewModel = viewModel(
                        factory = ProfileSetupViewModel.factory(appContainer.userSettingsRepository),
                    )
                    ProfileSetupScreen(
                        viewModel = profileViewModel,
                        isEditMode = true,
                        onNavigateBack = { navController.popBackStack() },
                        onComplete = {
                            onRefreshStorageUsage()
                            navController.popBackStack()
                        },
                        onShowSuccessToast = { message -> toastController.showSuccess(message) },
                        onShowErrorToast = ::showErrorToastWithSound,
                    )
                }

                // 4. Main Tab: Home / Catalogue (uses pre-warmed HomeViewModel)
                composable(PixoraRoutes.HOME) {
                    LaunchedEffect(pendingHomeFilter) {
                        val incomingFilter = pendingHomeFilter
                        if (incomingFilter != null) {
                            homeViewModel.onSelectFilter(incomingFilter)
                            pendingHomeFilter = null
                        }
                    }

                    HomeScreen(
                        viewModel = homeViewModel,
                        businessProfile = uiState.businessProfile,
                        cartCount = uiState.cartCount,
                        onHistoryClick = ::openShareHistory,
                        onCartClick = ::handleCartIconClick,
                        onEditProfileClick = {
                            navController.navigate(PixoraRoutes.PROFILE_EDIT) {
                                launchSingleTop = true
                            }
                        },
                        onAddProductClick = ::openAddProduct,
                        onProductClick = ::openProductDetails,
                        onAddedToCartToast = ::showAddedToCartToast,
                        onRemovedFromCartToast = { productId ->
                            showRemovedFromCartToast { homeViewModel.addToCart(productId) }
                        },
                        animateDashboardEntrance = pendingDashboardEntrance,
                        onDashboardEntranceFinished = { pendingDashboardEntrance = false },
                        onFabVisibleOnScrollChanged = { visible ->
                            isHomeFabVisibleOnScroll = visible
                        },
                    )
                }

                // 5. Main Tab: Categories
                composable(PixoraRoutes.CATEGORIES) {
                    val categoriesViewModel: CategoriesViewModel = viewModel(
                        factory = CategoriesViewModel.factory(
                            categoryRepository = appContainer.categoryRepository,
                        ),
                    )
                    CategoriesScreen(
                        viewModel = categoriesViewModel,
                        cartCount = uiState.cartCount,
                        onCartClick = ::handleCartIconClick,
                        onSelectCategoryForCatalogue = { filter ->
                            pendingHomeFilter = filter
                            switchToTab(PixoraRoutes.HOME)
                        },
                        onShowSuccessToast = { message -> toastController.showSuccess(message) },
                        onShowErrorToast = ::showErrorToastWithSound,
                        addCategoryTrigger = addCategoryTrigger,
                    )
                }

                // 6. Main Tab: Favorites
                composable(PixoraRoutes.FAVORITES) {
                    val favoritesViewModel: FavoritesViewModel = viewModel(
                        factory = FavoritesViewModel.factory(
                            productRepository = appContainer.productRepository,
                            cartRepository = appContainer.cartRepository,
                            imageStorageManager = appContainer.imageStorageManager,
                        ),
                    )
                    FavoritesScreen(
                        viewModel = favoritesViewModel,
                        cartCount = uiState.cartCount,
                        onCartClick = ::handleCartIconClick,
                        onProductClick = ::openProductDetails,
                        onBrowseCatalogueClick = { switchToTab(PixoraRoutes.HOME) },
                        onAddedToCartToast = ::showAddedToCartToast,
                        onRemovedFromCartToast = { productId ->
                            showRemovedFromCartToast { favoritesViewModel.addToCart(productId) }
                        },
                        onRemovedFromFavoritesToast = { productId ->
                            soundEffects.playRemove()
                            toastController.showUndoInfo(
                                message = context.getString(R.string.toast_removed_from_favorites),
                                actionLabel = context.getString(R.string.action_undo),
                                onUndo = {
                                    soundEffects.playCartAdd()
                                    favoritesViewModel.restoreFavorite(productId)
                                },
                            )
                        },
                    )
                }

                // 7. Main Tab: Settings
                composable(PixoraRoutes.SETTINGS) {
                    LaunchedEffect(Unit) {
                        onRefreshStorageUsage()
                    }
                    SettingsScreen(
                        businessProfile = uiState.businessProfile,
                        themeMode = uiState.themeMode,
                        soundEffectsEnabled = uiState.soundEffectsEnabled,
                        storageUsageLabel = uiState.storageUsageLabel,
                        onEditProfileClick = {
                            navController.navigate(PixoraRoutes.PROFILE_EDIT) {
                                launchSingleTop = true
                            }
                        },
                        onSelectThemeMode = { mode ->
                            onSelectThemeMode(mode)
                            val modeLabel = when (mode) {
                                ThemeMode.LIGHT -> context.getString(R.string.settings_theme_light)
                                ThemeMode.DARK -> context.getString(R.string.settings_theme_dark)
                                ThemeMode.SYSTEM -> context.getString(R.string.settings_theme_system)
                            }
                            toastController.showSuccess(
                                context.getString(R.string.toast_theme_updated, modeLabel),
                            )
                        },
                        onToggleSoundEffects = onToggleSoundEffects,
                        onManageCategoriesClick = {
                            switchToTab(PixoraRoutes.CATEGORIES)
                        },
                        onBackupRestoreClick = ::openBackupRestore,
                        onShareHistoryClick = ::openShareHistory,
                        onStorageUsageClick = ::openStorageManager,
                        onClearShareHistoryClick = {
                            soundEffects.playRemove()
                            onClearShareHistory()
                            toastController.showSuccess(
                                context.getString(R.string.toast_history_cleared),
                            )
                        },
                        onShowErrorToast = ::showErrorToastWithSound,
                    )
                }

                // 8. Product Details Screen
                composable(
                    route = ProductDetailsRoute.pattern,
                    arguments = listOf(
                        navArgument(ProductDetailsRoute.argProductId) {
                            type = NavType.LongType
                        },
                    ),
                ) { entry ->
                    val productId = entry.arguments?.getLong(ProductDetailsRoute.argProductId) ?: -1L
                    val detailsViewModel: ProductDetailsViewModel = viewModel(
                        factory = ProductDetailsViewModel.factory(
                            productId = productId,
                            productRepository = appContainer.productRepository,
                            cartRepository = appContainer.cartRepository,
                            imageStorageManager = appContainer.imageStorageManager,
                        ),
                    )
                    ProductDetailsScreen(
                        viewModel = detailsViewModel,
                        cartCount = uiState.cartCount,
                        onCartClick = ::handleCartIconClick,
                        onNavigateBack = { navController.popBackStack() },
                        onEditClick = ::openEditProduct,
                        onDeleted = {
                            soundEffects.playRemove()
                            onRefreshStorageUsage()
                            navController.popBackStack()
                            toastController.showSuccess(
                                context.getString(R.string.toast_product_deleted),
                            )
                        },
                        onAddedToCartToast = ::showAddedToCartToast,
                        onRemovedFromCartToast = {
                            showRemovedFromCartToast { detailsViewModel.addToCart() }
                        },
                        onErrorToast = ::showErrorToastWithSound,
                    )
                }

                // 9a. Add Product Screen (Create Mode)
                composable(AddProductRoute.addPattern) {
                    val addViewModel: AddEditProductViewModel = viewModel(
                        factory = AddEditProductViewModel.factory(
                            productId = null,
                            productRepository = appContainer.productRepository,
                            categoryRepository = appContainer.categoryRepository,
                            imageStorageManager = appContainer.imageStorageManager,
                        ),
                    )
                    AddEditProductScreen(
                        viewModel = addViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onProductSaved = {
                            soundEffects.playSuccess()
                            onRefreshStorageUsage()
                            navController.popBackStack()
                            toastController.showSuccess(
                                context.getString(R.string.toast_product_saved),
                            )
                        },
                        onShowSuccessToast = { message -> toastController.showSuccess(message) },
                        onShowErrorToast = ::showErrorToastWithSound,
                    )
                }

                // 9b. Edit Product Screen (Edit Mode)
                composable(
                    route = AddProductRoute.editPattern,
                    arguments = listOf(
                        navArgument(AddProductRoute.argProductId) {
                            type = NavType.LongType
                        },
                    ),
                ) { entry ->
                    val productId = entry.arguments?.getLong(AddProductRoute.argProductId) ?: -1L
                    val editViewModel: AddEditProductViewModel = viewModel(
                        factory = AddEditProductViewModel.factory(
                            productId = productId,
                            productRepository = appContainer.productRepository,
                            categoryRepository = appContainer.categoryRepository,
                            imageStorageManager = appContainer.imageStorageManager,
                        ),
                    )
                    AddEditProductScreen(
                        viewModel = editViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onProductSaved = {
                            soundEffects.playSuccess()
                            onRefreshStorageUsage()
                            navController.popBackStack()
                            toastController.showSuccess(
                                context.getString(R.string.toast_product_updated),
                            )
                        },
                        onShowSuccessToast = { message -> toastController.showSuccess(message) },
                        onShowErrorToast = ::showErrorToastWithSound,
                    )
                }

                // 10. Shopping Cart & Selection Review Screen
                composable(CartRoute.route) {
                    val cartViewModel: CartViewModel = viewModel(
                        factory = CartViewModel.factory(
                            cartRepository = appContainer.cartRepository,
                            imageStorageManager = appContainer.imageStorageManager,
                        ),
                    )
                    CartScreen(
                        viewModel = cartViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onContinueBrowsingClick = { switchToTab(PixoraRoutes.HOME) },
                        onShareSelectedClick = ::openReadyToShare,
                        onItemRemovedToast = {
                            showRemovedFromCartToast { cartViewModel.undoLastRemoval() }
                        },
                        onCartClearedToast = {
                            soundEffects.playRemove()
                            toastController.showSuccess(
                                context.getString(R.string.toast_cart_cleared),
                            )
                        },
                    )
                }

                // 11. Ready to Share Screen (Secure Multi-Image FileProvider Sharesheet)
                composable(SharingRoute.route) {
                    val readyToShareViewModel: ReadyToShareViewModel = viewModel(
                        factory = ReadyToShareViewModel.factory(
                            cartRepository = appContainer.cartRepository,
                            shareHistoryRepository = appContainer.shareHistoryRepository,
                            imageStorageManager = appContainer.imageStorageManager,
                            imageShareManager = appContainer.imageShareManager,
                        ),
                    )
                    ReadyToShareScreen(
                        viewModel = readyToShareViewModel,
                        imageShareManager = appContainer.imageShareManager,
                        onNavigateBack = { navController.popBackStack() },
                        onShowPrivacyToast = {
                            toastController.showSuccess(
                                context.getString(R.string.toast_offline_privacy_info),
                            )
                        },
                        onShowErrorToast = ::showErrorToastWithSound,
                    )
                }

                // 12. Local Share History Screen
                composable(ShareHistoryRoute.route) {
                    val shareHistoryViewModel: ShareHistoryViewModel = viewModel(
                        factory = ShareHistoryViewModel.factory(
                            shareHistoryRepository = appContainer.shareHistoryRepository,
                        ),
                    )
                    ShareHistoryScreen(
                        viewModel = shareHistoryViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onHistoryClearedToast = {
                            soundEffects.playRemove()
                            toastController.showSuccess(
                                context.getString(R.string.toast_history_cleared),
                            )
                        },
                    )
                }

                // 13. AES-256 Encrypted Offline Backup & Restore Screen (.pxb)
                composable(BackupRestoreRoute.route) {
                    val backupViewModel: BackupRestoreViewModel = viewModel(
                        factory = BackupRestoreViewModel.factory(
                            localBackupManager = appContainer.localBackupManager,
                            productDao = appContainer.database.productDao(),
                            categoryDao = appContainer.database.categoryDao(),
                            preferences = appContainer.preferences,
                        ),
                    )
                    BackupRestoreScreen(
                        viewModel = backupViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onGoToCatalogue = {
                            navController.navigate(PixoraRoutes.HOME) {
                                popUpTo(PixoraRoutes.HOME) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onRefreshStorageUsage = onRefreshStorageUsage,
                        onShowErrorToast = ::showErrorToastWithSound,
                    )
                }

                // 14. Storage Manager Screen (Offline Category Storage Pie Chart)
                composable(StorageManagerRoute.route) {
                    val storageViewModel: StorageManagerViewModel = viewModel(
                        factory = StorageManagerViewModel.factory(
                            productDao = appContainer.database.productDao(),
                            categoryDao = appContainer.database.categoryDao(),
                            imageStorageManager = appContainer.imageStorageManager,
                            noCategoryLabel = context.getString(R.string.categories_no_category),
                            appDataLabel = context.getString(R.string.storage_manager_app_data_label),
                        ),
                    )
                    StorageManagerScreen(
                        viewModel = storageViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onManageCategoriesClick = {
                            switchToTab(PixoraRoutes.CATEGORIES)
                        },
                        onBackupRestoreClick = ::openBackupRestore,
                    )
                }
            }

            // Floating Pill Toast Host positioned cleanly 16dp above Bottom Navigation Bar
            PixoraToastHost(
                controller = toastController,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (showBottomBar) {
                            Modifier.padding(bottom = 16.dp)
                        } else {
                            Modifier
                                .navigationBarsPadding()
                                .padding(bottom = 84.dp)
                        },
                    ),
            )
        }
    }
}
