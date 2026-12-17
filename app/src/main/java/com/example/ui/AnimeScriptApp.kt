package com.example.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewTimeline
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.screens.AssetsScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ScenesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen

enum class AppDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    STUDIO("studio", R.string.nav_studio, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    SCENES("scenes", R.string.nav_scenes, Icons.Filled.ViewTimeline, Icons.Outlined.ViewTimeline),
    PLAYER("player", R.string.nav_player, Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    ASSETS("assets", R.string.nav_assets, Icons.Filled.Collections, Icons.Outlined.Collections),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun AnimeScriptApp(viewModel: AnimeStudioViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var playRequestToken by remember { mutableLongStateOf(0L) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.STUDIO.route

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute != AppDestination.PLAYER.route) {
            viewModel.ttsController.stop()
        }
    }

    fun navigateTo(destination: AppDestination) {
        if (currentRoute == destination.route) return
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun launchPlayback(sceneIndex: Int? = null) {
        if (sceneIndex != null) {
            viewModel.selectScene(sceneIndex)
        }
        playRequestToken = System.nanoTime()
        navigateTo(AppDestination.PLAYER)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    AppDestination.entries.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(dest) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes),
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(dest.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("nav_${dest.route}")
                        )
                    }
                }
                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    AppNavHost(
                        navController = navController,
                        viewModel = viewModel,
                        playRequestToken = playRequestToken,
                        contentPadding = innerPadding,
                        onNavigate = ::navigateTo,
                        onLaunchPlayback = ::launchPlayback
                    )
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                AppNavHost(
                    navController = navController,
                    viewModel = viewModel,
                    playRequestToken = playRequestToken,
                    contentPadding = innerPadding,
                    onNavigate = ::navigateTo,
                    onLaunchPlayback = ::launchPlayback
                )
            }
        }
    }
}

@Composable
private fun AppNavHost(
    navController: androidx.navigation.NavHostController,
    viewModel: AnimeStudioViewModel,
    playRequestToken: Long,
    contentPadding: PaddingValues,
    onNavigate: (AppDestination) -> Unit,
    onLaunchPlayback: (Int?) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = AppDestination.STUDIO.route
    ) {
        composable(AppDestination.STUDIO.route) {
            StudioScreen(
                viewModel = viewModel,
                onNavigateToScenes = { onNavigate(AppDestination.SCENES) },
                onNavigateToPlayer = { onLaunchPlayback(0) },
                onNavigateToSettings = { onNavigate(AppDestination.SETTINGS) },
                contentPadding = contentPadding
            )
        }
        composable(AppDestination.SCENES.route) {
            ScenesScreen(
                viewModel = viewModel,
                onPlayFromScene = { idx -> onLaunchPlayback(idx) },
                contentPadding = contentPadding
            )
        }
        composable(AppDestination.PLAYER.route) {
            PlayerScreen(
                viewModel = viewModel,
                playRequestToken = playRequestToken,
                onLoadSample = {
                    viewModel.loadSampleAnimeScript()
                    onLaunchPlayback(0)
                },
                contentPadding = contentPadding
            )
        }
        composable(AppDestination.ASSETS.route) {
            AssetsScreen(
                viewModel = viewModel,
                contentPadding = contentPadding
            )
        }
        composable(AppDestination.SETTINGS.route) {
            SettingsScreen(
                viewModel = viewModel,
                contentPadding = contentPadding
            )
        }
    }
}
