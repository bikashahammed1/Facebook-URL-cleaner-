package com.example.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.CosmicBackground
import com.example.ui.components.CosmicBottomBar
import com.example.ui.components.NavTabItem
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.BulkConverterScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.FacebookUrlCleanerTheme
import com.example.ui.theme.LocalCosmicPalette

object AppRoutes {
    const val HOME = "home"
    const val BULK = "bulk"
    const val HISTORY = "history"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}

@Composable
fun FacebookUrlCleanerApp(
    viewModel: MainViewModel = viewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val filteredHomeResults by viewModel.filteredHomeResults.collectAsStateWithLifecycle()
    val bulkInput by viewModel.bulkInput.collectAsStateWithLifecycle()
    val bulkResults by viewModel.bulkResults.collectAsStateWithLifecycle()
    val bulkProgress by viewModel.bulkProgress.collectAsStateWithLifecycle()
    val historySessions by viewModel.filteredSessions.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val selectedSessionDetail by viewModel.selectedSessionDetail.collectAsStateWithLifecycle()
    val stats by viewModel.statsSnapshot.collectAsStateWithLifecycle()

    FacebookUrlCleanerTheme(
        preset = settings.themePreset,
        wallpaperOpacity = settings.wallpaperOpacity,
        glowIntensity = settings.neonGlowIntensity,
        animationsEnabled = settings.animationsEnabled,
    ) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.HOME
        val snackbarHostState = remember { SnackbarHostState() }
        val palette = LocalCosmicPalette.current

        LaunchedEffect(Unit) {
            viewModel.messages.collect { message ->
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short,
                )
            }
        }

        val navItems = remember {
            listOf(
                NavTabItem(AppRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
                NavTabItem(AppRoutes.BULK, "Bulk", Icons.Filled.DashboardCustomize, Icons.Outlined.DashboardCustomize, "nav_bulk"),
                NavTabItem(AppRoutes.HISTORY, "History", Icons.Filled.History, Icons.Outlined.History, "nav_history"),
                NavTabItem(AppRoutes.STATS, "Stats", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_stats"),
                NavTabItem(AppRoutes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
                NavTabItem(AppRoutes.ABOUT, "About", Icons.Filled.Info, Icons.Outlined.Info, "nav_about"),
            )
        }

        val navigateTo: (String) -> Unit = { route ->
            if (currentRoute != route) {
                navController.navigate(route) {
                    popUpTo(AppRoutes.HOME) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }

        CosmicBackground(wallpaperChoice = settings.wallpaperChoice) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = Color(0xF0111942),
                            contentColor = palette.textPrimary,
                            actionColor = palette.accent,
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                },
                bottomBar = {
                    CosmicBottomBar(
                        items = navItems,
                        currentRoute = currentRoute,
                        onNavigate = navigateTo,
                    )
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.HOME,
                    enterTransition = {
                        if (settings.animationsEnabled) fadeIn(tween(180)) else EnterTransition.None
                    },
                    exitTransition = {
                        if (settings.animationsEnabled) fadeOut(tween(150)) else ExitTransition.None
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    composable(AppRoutes.HOME) {
                        HomeScreen(
                            homeState = homeState,
                            filteredResults = filteredHomeResults,
                            stats = stats,
                            settings = settings,
                            viewModel = viewModel,
                            onOpenHistory = { navigateTo(AppRoutes.HISTORY) },
                            onOpenSettings = { navigateTo(AppRoutes.SETTINGS) },
                        )
                    }
                    composable(AppRoutes.BULK) {
                        BulkConverterScreen(
                            bulkInput = bulkInput,
                            bulkResults = bulkResults,
                            progress = bulkProgress,
                            settings = settings,
                            viewModel = viewModel,
                            onBack = { navigateTo(AppRoutes.HOME) },
                        )
                    }
                    composable(AppRoutes.HISTORY) {
                        HistoryScreen(
                            sessions = historySessions,
                            activeFilter = historyFilter,
                            selectedDetail = selectedSessionDetail,
                            settings = settings,
                            viewModel = viewModel,
                            onBack = { navigateTo(AppRoutes.HOME) },
                            onRestoredToHome = { navigateTo(AppRoutes.HOME) },
                        )
                    }
                    composable(AppRoutes.STATS) {
                        StatisticsScreen(
                            stats = stats,
                            onBack = { navigateTo(AppRoutes.HOME) },
                        )
                    }
                    composable(AppRoutes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            viewModel = viewModel,
                            onBack = { navigateTo(AppRoutes.HOME) },
                        )
                    }
                    composable(AppRoutes.ABOUT) {
                        AboutScreen(
                            viewModel = viewModel,
                            onBack = { navigateTo(AppRoutes.HOME) },
                        )
                    }
                }
            }
        }
    }
}
