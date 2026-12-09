package app.zelton.feature

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.zelton.designsystem.Caramel
import app.zelton.designsystem.DeepEspresso
import app.zelton.designsystem.GardenFooter
import app.zelton.designsystem.HoneyYellow
import app.zelton.designsystem.LocalSnackbarHost
import app.zelton.designsystem.ZeltonBackground
import app.zelton.designsystem.ZeltonTheme
import app.zelton.feature.explore.ExploreScreen
import app.zelton.feature.home.HomeScreen
import app.zelton.feature.library.LibraryScreen
import app.zelton.feature.onboarding.OnboardingScreen
import app.zelton.feature.settings.SettingsScreen
import app.zelton.feature.tool.ToolHost
import app.zelton.navigation.Routes
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun ZeltonRoot(viewModel: RootViewModel = hiltViewModel()) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()

    ZeltonTheme(themeMode) {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        CompositionLocalProvider(LocalSnackbarHost provides snackbarHostState) {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route
            val showBar = currentRoute == Routes.HOME || currentRoute == Routes.LIBRARY ||
                currentRoute == Routes.SETTINGS || currentRoute?.startsWith("explore") == true

            val onboarding = onboardingDone
            if (onboarding == null) {
                ZeltonBackground {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize())
                }
                return@CompositionLocalProvider
            }

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showBar) {
                        Column {
                            GardenFooter(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            )
                            ZeltonBottomBar(navController, currentRoute)
                        }
                    }
                }
            ) { padding ->
                ZeltonBackground {
                    NavHost(
                        navController = navController,
                        startDestination = if (onboarding) Routes.HOME else Routes.ONBOARDING,
                        modifier = Modifier.padding(padding)
                    ) {
                        composable(Routes.ONBOARDING) {
                            OnboardingScreen(onFinish = {
                                viewModel.completeOnboarding()
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                                }
                            })
                        }
                        composable(Routes.HOME) {
                            HomeScreen(
                                onOpenTool = { navController.navigate(Routes.tool(it)) },
                                onExplore = { q, category -> navController.navigate(Routes.explore(q, category)) },
                                onOpenLibrary = {
                                    navController.navigate(Routes.LIBRARY) { launchSingleTop = true }
                                }
                            )
                        }
                        composable(
                            route = Routes.EXPLORE,
                            arguments = listOf(
                                navArgument("q") { type = NavType.StringType; defaultValue = "" },
                                navArgument("category") { type = NavType.StringType; defaultValue = "" }
                            )
                        ) { entry ->
                            ExploreScreen(
                                initialQuery = entry.arguments?.getString("q") ?: "",
                                initialCategory = entry.arguments?.getString("category") ?: "",
                                onOpenTool = { navController.navigate(Routes.tool(it)) }
                            )
                        }
                        composable(Routes.LIBRARY) { LibraryScreen(onOpenTool = { navController.navigate(Routes.tool(it)) }) }
                        composable(Routes.SETTINGS) { SettingsScreen() }
                        composable(
                            route = Routes.TOOL,
                            arguments = listOf(navArgument("toolId") { type = NavType.StringType })
                        ) { entry ->
                            ToolHost(
                                toolId = entry.arguments?.getString("toolId") ?: "",
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

data class BottomTab(val route: String, val label: String, val icon: ImageVector)

val tabs = listOf(
    BottomTab(Routes.HOME, "Home", Icons.Rounded.Home),
    BottomTab("explore?q=&category=", "Explore", Icons.Rounded.Explore),
    BottomTab(Routes.LIBRARY, "Library", Icons.Rounded.Star),
    BottomTab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings)
)

@Composable
private fun ZeltonBottomBar(navController: NavHostController, currentRoute: String?) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
        tabs.forEach { tab ->
            val selected = when {
                tab.route.startsWith("explore") -> currentRoute?.startsWith("explore") == true
                else -> currentRoute == tab.route
            }
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DeepEspresso,
                    selectedTextColor = Caramel,
                    indicatorColor = HoneyYellow.copy(alpha = 0.30f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
