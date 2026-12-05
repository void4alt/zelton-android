package com.zelton.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zelton.designsystem.components.ZeltonLogoMark
import com.zelton.designsystem.components.ZeltonSurfaceCard
import com.zelton.domain.model.ToolCategory
import com.zelton.feature.explore.ExploreScreen
import com.zelton.feature.home.HomeScreen
import com.zelton.feature.library.LibraryScreen
import com.zelton.feature.settings.SettingsScreen
import com.zelton.feature.tool.ToolScreen

object ZeltonRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore?category={category}"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val TOOL = "tool/{toolId}?initialUri={initialUri}"

    fun explore(category: ToolCategory? = null): String =
        if (category != null) "explore?category=${category.name}" else "explore"

    fun tool(toolId: String, initialUri: String? = null): String {
        val encoded = initialUri?.let { Uri.encode(it) } ?: ""
        return "tool/$toolId?initialUri=$encoded"
    }
}

private data class NavTab(
    val route: String,
    val basePrefix: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun ZeltonNavHost(
    showOnboarding: Boolean,
    onCompleteOnboarding: () -> Unit,
    appVersionName: String,
    incomingFileUri: String? = null,
    onConsumeIncomingFile: () -> Unit = {}
) {
    if (showOnboarding) {
        OnboardingFlow(onDone = onCompleteOnboarding)
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route.orEmpty()

    val tabs = remember {
        listOf(
            NavTab(ZeltonRoutes.HOME, "home", "Home", Icons.Rounded.Home),
            NavTab(ZeltonRoutes.explore(), "explore", "Explore", Icons.Rounded.Explore),
            NavTab(ZeltonRoutes.LIBRARY, "library", "Library", Icons.Rounded.CollectionsBookmark),
            NavTab(ZeltonRoutes.SETTINGS, "settings", "Settings", Icons.Rounded.Settings)
        )
    }

    val showBottomBar = !currentRoute.startsWith("tool/")

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = currentRoute.startsWith(tab.basePrefix)
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(ZeltonRoutes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ZeltonRoutes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(ZeltonRoutes.HOME) {
                HomeScreen(
                    onOpenTool = { toolId, uri ->
                        navController.navigate(ZeltonRoutes.tool(toolId, uri))
                    },
                    onOpenCategory = { cat ->
                        navController.navigate(ZeltonRoutes.explore(cat))
                    },
                    onOpenExplore = {
                        navController.navigate(ZeltonRoutes.explore())
                    },
                    incomingFileUri = incomingFileUri,
                    onConsumeIncomingFile = onConsumeIncomingFile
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
                ToolScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun OnboardingFlow(onDone: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val slides = listOf(
        "Local-First Utilities" to "Run image, PDF, developer, text, data, audio, and video tools directly on your phone. No accounts or hidden uploads.",
        "Universal File Import" to "Pick any file from storage or share into Zelton. It detects the type and routes straight to matching native tools.",
        "Fast & Modular" to "Engines load on demand to keep startup fast and memory lean on mid-range Android devices."
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ZeltonLogoMark(size = 34.dp)
                Text("  ZELTON", style = MaterialTheme.typography.titleLarge)
            }
            TextButton(onClick = onDone) { Text("Skip") }
        }

        ZeltonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${page + 1} / ${slides.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))
            Text(slides[page].first, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                slides[page].second,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (page > 0) {
                OutlinedButton(onClick = { page-- }) { Text("Back") }
            } else {
                Spacer(Modifier.height(1.dp))
            }
            Button(onClick = {
                if (page < slides.lastIndex) page++ else onDone()
            }) {
                Text(if (page < slides.lastIndex) "Next" else "Start Using Zelton")
            }
        }
    }
}
