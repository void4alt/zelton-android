package com.zelton.navigation

import android.animation.ValueAnimator
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zelton.designsystem.components.BeeMascot
import com.zelton.designsystem.components.BeeState
import com.zelton.designsystem.components.ZeltonBeeLogoMark
import com.zelton.designsystem.components.ZeltonBottomBar
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryIcon
import com.zelton.designsystem.components.ZeltonNavDestination
import com.zelton.designsystem.components.ZeltonNavigationRail
import com.zelton.designsystem.components.ZeltonOutlinedButton
import com.zelton.designsystem.components.ZeltonPixelBackground
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.components.ZeltonWordmark
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.domain.model.ToolCategory
import com.zelton.feature.explore.ExploreScreen
import com.zelton.feature.home.DevCenterScreen
import com.zelton.feature.home.HomeScreen
import com.zelton.feature.home.QuickSearchCommandDialog
import com.zelton.feature.home.StudentHubScreen
import com.zelton.feature.library.LibraryScreen
import com.zelton.feature.settings.SettingsScreen
import com.zelton.feature.tool.ToolScreen

object ZeltonRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore?category={category}"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val STUDENT_HUB = "hub/student"
    const val DEV_CENTER = "hub/developer"
    const val TOOL = "tool/{toolId}?initialUri={initialUri}"

    fun explore(category: ToolCategory? = null): String =
        if (category != null) "explore?category=${category.name}" else "explore"

    fun tool(toolId: String, initialUri: String? = null): String {
        val encoded = initialUri?.let { Uri.encode(it) } ?: ""
        return "tool/$toolId?initialUri=$encoded"
    }
}

private const val TRANSITION_DURATION_MS = 240
private const val EXIT_DURATION_MS = 200

private fun routeOrder(route: String?): Int = when {
    route == null -> 0
    route.startsWith("home") -> 0
    route.startsWith("explore") -> 1
    route.startsWith("library") -> 2
    route.startsWith("settings") -> 3
    route.startsWith("tool/") || route.startsWith("hub/") -> 4
    else -> 0
}

@Composable
private fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current

    fun readReducedMotion(): Boolean {
        val animatorsDisabled = !ValueAnimator.areAnimatorsEnabled()
        val scaleZero = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
        return animatorsDisabled || scaleZero
    }

    var reduced by remember(context) { mutableStateOf(readReducedMotion()) }

    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = readReducedMotion()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer
            )
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    return reduced
}

@Composable
fun ZeltonNavHost(
    showOnboarding: Boolean,
    onCompleteOnboarding: () -> Unit,
    appVersionName: String,
    incomingFileUri: String? = null,
    onConsumeIncomingFile: () -> Unit = {},
    quickSearchToggleNonce: Int = 0
) {
    val reducedMotion = rememberReducedMotionEnabled()

    if (showOnboarding) {
        OnboardingFlow(
            reducedMotion = reducedMotion,
            onDone = onCompleteOnboarding
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route.orEmpty()

    val destinations = remember {
        listOf(
            ZeltonNavDestination(
                id = "home",
                label = "Home",
                icon = Icons.Outlined.Home,
                selectedIcon = Icons.Rounded.Home
            ),
            ZeltonNavDestination(
                id = "explore",
                label = "Explore",
                icon = Icons.Outlined.Explore,
                selectedIcon = Icons.Rounded.Explore
            ),
            ZeltonNavDestination(
                id = "library",
                label = "Library",
                icon = Icons.Rounded.StarOutline,
                selectedIcon = Icons.Rounded.Star
            ),
            ZeltonNavDestination(
                id = "settings",
                label = "Settings",
                icon = Icons.Outlined.Settings,
                selectedIcon = Icons.Rounded.Settings
            )
        )
    }

    val selectedId = remember(currentRoute, destinations) {
        destinations.firstOrNull { currentRoute.startsWith(it.id) }?.id ?: "home"
    }
    val showNavChrome = !currentRoute.startsWith("tool/") && !currentRoute.startsWith("hub/")
    var showQuickSearch by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(quickSearchToggleNonce) {
        if (quickSearchToggleNonce > 0) {
            showQuickSearch = !showQuickSearch
        }
    }

    LaunchedEffect(incomingFileUri) {
        if (!incomingFileUri.isNullOrBlank() && !currentRoute.startsWith("home")) {
            navController.navigate(ZeltonRoutes.HOME) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = false
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val navigateToTab: (String) -> Unit = { destId ->
        val targetRoute = when (destId) {
            "home" -> ZeltonRoutes.HOME
            "explore" -> ZeltonRoutes.explore()
            "library" -> ZeltonRoutes.LIBRARY
            "settings" -> ZeltonRoutes.SETTINGS
            else -> ZeltonRoutes.HOME
        }
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    event.key == Key.K &&
                    (event.isCtrlPressed || event.isMetaPressed)
                ) {
                    showQuickSearch = !showQuickSearch
                    true
                } else {
                    false
                }
            }
    ) {
        val useRail = maxWidth >= 600.dp

        ZeltonPixelBackground {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    AnimatedVisibility(
                        visible = showNavChrome && !useRail,
                        enter = if (reducedMotion) {
                            fadeIn(animationSpec = snap())
                        } else {
                            fadeIn(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) { it }
                        },
                        exit = if (reducedMotion) {
                            fadeOut(animationSpec = snap())
                        } else {
                            fadeOut(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) +
                                slideOutVertically(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) { it }
                        }
                    ) {
                        ZeltonBottomBar(
                            destinations = destinations,
                            selectedId = selectedId,
                            onSelect = { dest -> navigateToTab(dest.id) },
                            showGardenFooter = true
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                ) {
                    AnimatedVisibility(
                        visible = showNavChrome && useRail,
                        enter = if (reducedMotion) {
                            fadeIn(animationSpec = snap())
                        } else {
                            fadeIn(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) { -it }
                        },
                        exit = if (reducedMotion) {
                            fadeOut(animationSpec = snap())
                        } else {
                            fadeOut(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) { -it }
                        }
                    ) {
                        ZeltonNavigationRail(
                            destinations = destinations,
                            selectedId = selectedId,
                            onSelect = { dest -> navigateToTab(dest.id) },
                            header = {
                                Spacer(Modifier.height(ZeltonSpacing.md))
                                ZeltonBeeLogoMark(size = 38.dp, contentDescription = "Zelton")
                                Spacer(Modifier.height(ZeltonSpacing.sm))
                            }
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ZeltonRoutes.HOME,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        enterTransition = {
                            if (reducedMotion) {
                                fadeIn(animationSpec = snap())
                            } else {
                                val targetRoute = targetState.destination.route
                                val initialRoute = initialState.destination.route
                                if (targetRoute?.startsWith("tool/") == true) {
                                    fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 8 }
                                } else {
                                    val direction = if (routeOrder(targetRoute) >= routeOrder(initialRoute)) 1 else -1
                                    fadeIn(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) {
                                            direction * (it / 16)
                                        }
                                }
                            }
                        },
                        exitTransition = {
                            if (reducedMotion) {
                                fadeOut(animationSpec = snap())
                            } else {
                                val targetRoute = targetState.destination.route
                                val initialRoute = initialState.destination.route
                                if (targetRoute?.startsWith("tool/") == true) {
                                    fadeOut(tween(220, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 12 }
                                } else {
                                    val direction = if (routeOrder(targetRoute) >= routeOrder(initialRoute)) 1 else -1
                                    fadeOut(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) {
                                            -direction * (it / 16)
                                        }
                                }
                            }
                        },
                        popEnterTransition = {
                            if (reducedMotion) {
                                fadeIn(animationSpec = snap())
                            } else if (initialState.destination.route?.startsWith("tool/") == true) {
                                fadeIn(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) { -it / 12 }
                            } else {
                                fadeIn(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) { -it / 16 }
                            }
                        },
                        popExitTransition = {
                            if (reducedMotion) {
                                fadeOut(animationSpec = snap())
                            } else if (initialState.destination.route?.startsWith("tool/") == true) {
                                fadeOut(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) { it / 8 }
                            } else {
                                fadeOut(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) { it / 16 }
                            }
                        }
                    ) {
                        composable(ZeltonRoutes.HOME) {
                            HomeScreen(
                                onOpenTool = { toolId, uri ->
                                    navController.navigate(ZeltonRoutes.tool(toolId, uri))
                                },
                                onOpenCategory = { cat ->
                                    navController.navigate(ZeltonRoutes.explore(cat)) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenExplore = {
                                    navigateToTab("explore")
                                },
                                onOpenStudentHub = {
                                    navController.navigate(ZeltonRoutes.STUDENT_HUB)
                                },
                                onOpenDevCenter = {
                                    navController.navigate(ZeltonRoutes.DEV_CENTER)
                                },
                                incomingFileUri = incomingFileUri,
                                onConsumeIncomingFile = onConsumeIncomingFile
                            )
                        }
                        composable(ZeltonRoutes.STUDENT_HUB) {
                            StudentHubScreen(
                                onBack = { navController.popBackStack() },
                                onOpenTool = { toolId ->
                                    navController.navigate(ZeltonRoutes.tool(toolId))
                                }
                            )
                        }
                        composable(ZeltonRoutes.DEV_CENTER) {
                            DevCenterScreen(
                                onBack = { navController.popBackStack() },
                                onOpenTool = { toolId ->
                                    navController.navigate(ZeltonRoutes.tool(toolId))
                                }
                            )
                        }
                        composable(
                            route = ZeltonRoutes.EXPLORE,
                            arguments = listOf(navArgument("category") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            })
                        ) { entry ->
                            val catArg = entry.arguments?.getString("category")
                            val initialCategory = catArg?.let { runCatching { ToolCategory.valueOf(it) }.getOrNull() }
                            ExploreScreen(
                                initialCategory = initialCategory,
                                onOpenTool = { toolId ->
                                    navController.navigate(ZeltonRoutes.tool(toolId))
                                }
                            )
                        }
                        composable(ZeltonRoutes.LIBRARY) {
                            LibraryScreen(
                                onOpenTool = { toolId, uri ->
                                    navController.navigate(ZeltonRoutes.tool(toolId, uri))
                                }
                            )
                        }
                        composable(ZeltonRoutes.SETTINGS) {
                            SettingsScreen(appVersionName = appVersionName)
                        }
                        composable(
                            route = ZeltonRoutes.TOOL,
                            arguments = listOf(
                                navArgument("toolId") { type = NavType.StringType },
                                navArgument("initialUri") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) {
                            ToolScreen(
                                onBack = { navController.popBackStack() },
                                onOpenTool = { toolId ->
                                    navController.navigate(ZeltonRoutes.tool(toolId))
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showQuickSearch) {
            QuickSearchCommandDialog(
                onDismiss = { showQuickSearch = false },
                onOpenTool = { toolId ->
                    navController.navigate(ZeltonRoutes.tool(toolId))
                }
            )
        }
    }
}

private data class OnboardingSlide(
    val title: String,
    val description: String,
    val categoryId: String
)

@Composable
private fun OnboardingFlow(
    reducedMotion: Boolean,
    onDone: () -> Unit
) {
    val colors = ZeltonTheme.colors
    var page by rememberSaveable { mutableIntStateOf(0) }
    val slides = remember {
        listOf(
            OnboardingSlide(
                title = "Local-First Utilities",
                description = "Run image, PDF, developer, text, data, audio, and video tools directly on your phone. No accounts or hidden uploads.",
                categoryId = "utilities"
            ),
            OnboardingSlide(
                title = "Universal File Import",
                description = "Pick any file from storage or share into Zelton. It detects the type and routes straight to matching native tools.",
                categoryId = "files"
            ),
            OnboardingSlide(
                title = "Fast & Modular",
                description = "Engines load on demand to keep startup fast and memory lean on mid-range Android devices.",
                categoryId = "developer"
            )
        )
    }

    ZeltonPixelBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = ZeltonSpacing.compactWidthMax)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(ZeltonSpacing.xxl),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZeltonWordmark(subtitle = "PIXEL HONEY STUDIO", markSize = 40.dp)
                    ZeltonTextButton(
                        text = "Skip",
                        onClick = onDone,
                        contentColor = colors.textSecondary
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = ZeltonSpacing.xxl),
                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BeeMascot(
                        state = BeeState.WELCOME,
                        modifier = Modifier.size(104.dp)
                    )

                    ZeltonCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevated = true
                    ) {
                        AnimatedContent(
                            targetState = page,
                            transitionSpec = {
                                if (reducedMotion) {
                                    fadeIn(animationSpec = snap()) togetherWith fadeOut(animationSpec = snap())
                                } else {
                                    val forward = targetState >= initialState
                                    val dir = if (forward) 1 else -1
                                    (fadeIn(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)) {
                                            dir * (it / 8)
                                        }) togetherWith
                                        (fadeOut(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) +
                                            slideOutHorizontally(tween(EXIT_DURATION_MS, easing = FastOutSlowInEasing)) {
                                                -dir * (it / 8)
                                            })
                                }
                            },
                            label = "OnboardingSlide"
                        ) { activePage ->
                            val slide = slides[activePage]
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ZeltonCategoryIcon(
                                        categoryId = slide.categoryId,
                                        showContainer = true,
                                        containerSize = 44.dp,
                                        size = 22.dp
                                    )
                                    Text(
                                        text = "${activePage + 1} / ${slides.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.primaryAccent
                                    )
                                }
                                Spacer(Modifier.height(ZeltonSpacing.lg))
                                Text(
                                    text = slide.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.textPrimary
                                )
                                Spacer(Modifier.height(ZeltonSpacing.sm))
                                Text(
                                    text = slide.description,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    OnboardingStepIndicator(
                        currentStep = page,
                        totalSteps = slides.size,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (page > 0) {
                        ZeltonOutlinedButton(
                            text = "Back",
                            onClick = { page-- }
                        )
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    ZeltonPrimaryButton(
                        text = if (page < slides.lastIndex) "Next" else "Get Started",
                        onClick = {
                            if (page < slides.lastIndex) page++ else onDone()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepIndicator(
    currentStep: Int,
    totalSteps: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalSteps) { index ->
            val isActive = index == currentStep
            val width by animateDpAsState(
                targetValue = if (isActive) 28.dp else 8.dp,
                animationSpec = if (reducedMotion) snap() else tween(240, easing = FastOutSlowInEasing),
                label = "StepWidth_$index"
            )
            val color by animateColorAsState(
                targetValue = if (isActive) colors.honeyBrand else colors.border,
                animationSpec = if (reducedMotion) snap() else tween(240, easing = FastOutSlowInEasing),
                label = "StepColor_$index"
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
