package com.citylisten.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.citylisten.presentation.R
import com.citylisten.presentation.history.HistoryRoute as HistoryScreenRoute
import com.citylisten.presentation.map.MapRoute as MapScreenRoute
import com.citylisten.presentation.onboarding.OnboardingRoute as OnboardingScreenRoute
import com.citylisten.presentation.permission.PermissionDeniedRoute as PermissionDeniedScreenRoute
import com.citylisten.presentation.permission.PermissionRoute as PermissionScreenRoute
import com.citylisten.presentation.permission.openAppSettings
import com.citylisten.presentation.profile.ProfileRoute as ProfileScreenRoute
import com.citylisten.presentation.settings.SettingsRoute as SettingsScreenRoute
import com.citylisten.presentation.story.StoryRoute as StoryScreenRoute
import com.citylisten.presentation.ui.adaptive.LocalAppWindowLayout
import com.citylisten.presentation.walk.WalkRoute as WalkScreenRoute

/**
 * Оболочка приложения с верхнеуровневой навигацией через нижнюю панель или боковую панель вокруг NavHost.
 */
@Composable
fun CityListenApp(
    startDestination: Any = WalkRoute
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val windowLayout = LocalAppWindowLayout.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val topLevelVisible = currentDestination.isTopLevelDestination()
    val onNavigate: (TopLevelDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (windowLayout.hasSideNavigation && topLevelVisible) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                // The display cutout sits on the start edge in landscape; keep the rail
                // and content clear of it and consume the inset for the whole shell.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
                    )
            ) {
                AppNavigationRail(
                    currentDestination = currentDestination,
                    onNavigate = onNavigate
                )
            }
            Scaffold(modifier = Modifier.weight(1f)) { innerPadding ->
                CityListenNavHost(
                    navController = navController,
                    startDestination = startDestination,
                    onOpenSystemSettings = { context.openAppSettings() },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    } else {
        Scaffold(
            bottomBar = {
                if (topLevelVisible) {
                    AppNavigationBar(
                        currentDestination = currentDestination,
                        onNavigate = onNavigate
                    )
                }
            }
        ) { innerPadding ->
            CityListenNavHost(
                navController = navController,
                startDestination = startDestination,
                onOpenSystemSettings = { context.openAppSettings() },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun AppNavigationBar(
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    NavigationBar(
        // At 200% text the four labels need a second line; give the bar
        // enough height instead of truncating them to "Прогул...".
        modifier = if (fontScale >= 1.8f) Modifier.height(104.dp) else Modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = currentDestination.isSelected(destination),
                onClick = { onNavigate(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = stringResource(destination.labelRes),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                        style = if (fontScale >= 1.8f) {
                            MaterialTheme.typography.labelSmall
                        } else {
                            MaterialTheme.typography.labelMedium
                        }
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = Color.Transparent,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun AppNavigationRail(
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit
) {
    // The rail grows with the font scale: 80dp labels stop fitting at ~1.3x.
    // The display cutout is handled by the shell, so the rail itself ignores insets.
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 2f)
    NavigationRail(
        modifier = Modifier
            .fillMaxHeight()
            .width(NAVIGATION_RAIL_WIDTH * fontScale),
        windowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        TopLevelDestination.entries.forEach { destination ->
            NavigationRailItem(
                selected = currentDestination.isSelected(destination),
                onClick = { onNavigate(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null
                    )
                },
                label = { Text(text = stringResource(destination.labelRes)) },
                alwaysShowLabel = true
            )
        }
    }
}

private fun NavDestination?.isTopLevelDestination(): Boolean =
    this?.hierarchy?.any { destination ->
        TopLevelDestination.entries.any { destination.hasRoute(it.route::class) }
    } == true

private fun NavDestination?.isSelected(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(destination.route::class) } == true

private val NAVIGATION_RAIL_WIDTH = 80.dp

@Composable
internal fun CityListenNavHost(
    navController: NavHostController,
    startDestination: Any = WalkRoute,
    onOpenSystemSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable<OnboardingRoute> {
            OnboardingScreenRoute(
                onStartWalk = {
                    navController.navigate(WalkRoute) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable<WalkRoute> {
            WalkScreenRoute(
                onRequestPermission = { navController.navigate(PermissionRoute) }
            )
        }
        composable<HistoryRoute> {
            HistoryScreenRoute(
                onBack = { navController.popBackStack() },
                onOpenStory = { storyId -> navController.navigate(StoryRoute(storyId)) },
                onStartWalk = {
                    navController.navigate(WalkRoute) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
        composable<MapRoute> {
            MapScreenRoute(
                onBack = { navController.popBackStack() },
                onOpenStory = { storyId -> navController.navigate(StoryRoute(storyId)) }
            )
        }
        composable<StoryRoute> {
            StoryScreenRoute(onBack = { navController.popBackStack() })
        }
        composable<SettingsRoute> {
            SettingsScreenRoute(
                onBack = { navController.popBackStack() },
                onOpenProfile = { navController.navigate(ProfileRoute) },
                onOpenPermission = { navController.navigate(PermissionRoute) },
                onOpenSystemSettings = onOpenSystemSettings
            )
        }
        composable<ProfileRoute> {
            ProfileScreenRoute(onBack = { navController.popBackStack() })
        }
        composable<PermissionRoute> {
            PermissionScreenRoute(
                onGranted = { navController.popBackStack() },
                onDenied = { canAskAgain ->
                    navController.navigate(PermissionDeniedRoute(canAskAgain)) {
                        popUpTo<PermissionRoute> { inclusive = true }
                    }
                },
                onSkip = { navController.popBackStack() }
            )
        }
        composable<PermissionDeniedRoute> { entry ->
            val route = entry.toRoute<PermissionDeniedRoute>()
            PermissionDeniedScreenRoute(
                canAskAgain = route.canAskAgain,
                onGranted = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
                onRetry = {
                    navController.navigate(PermissionRoute) {
                        popUpTo(PermissionDeniedRoute(route.canAskAgain)) {
                            inclusive = true
                        }
                    }
                }
            )
        }
    }
}
