package com.nuru.app.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nuru.app.core.AppContainer
import com.nuru.app.discovery.DiscoveryScreen
import com.nuru.app.discovery.MangaDetailScreen
import com.nuru.app.discovery.ReaderScreen
import com.nuru.app.discovery.ReaderSession
import com.nuru.app.downloads.DownloadsScreen
import com.nuru.app.extensions.ExtensionsScreen
import com.nuru.app.home.HomeScreen
import com.nuru.app.library.LibraryScreen
import com.nuru.app.settings.SettingsScreen

@Composable
fun NuruApp(
    container: AppContainer,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevel = topLevelDestinations.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (isTopLevel) {
                NuruBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NuruRoutes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(NuruRoutes.HOME) {
                HomeScreen(
                    container = container,
                    onNavigate = { route ->
                        navController.navigate(route) { launchSingleTop = true }
                    },
                )
            }
            composable(NuruRoutes.LIBRARY) {
                LibraryScreen(container = container)
            }
            composable(NuruRoutes.DISCOVERY) {
                DiscoveryScreen(
                    container = container,
                    onMangaClick = { source, manga ->
                        ReaderSession.source = source
                        ReaderSession.manga = manga
                        navController.navigate(NuruRoutes.MANGA_DETAIL)
                    },
                )
            }
            composable(NuruRoutes.MANGA_DETAIL) {
                MangaDetailScreen(
                    onBack = { navController.popBackStack() },
                    onChapterClick = { chapter ->
                        ReaderSession.chapter = chapter
                        navController.navigate(NuruRoutes.READER)
                    },
                )
            }
            composable(NuruRoutes.READER) {
                ReaderScreen(onBack = { navController.popBackStack() })
            }
            composable(NuruRoutes.DOWNLOADS) {
                DownloadsScreen(onBack = { navController.popBackStack() })
            }
            composable(NuruRoutes.EXTENSIONS) {
                ExtensionsScreen(onBack = { navController.popBackStack() })
            }
            composable(NuruRoutes.SETTINGS) {
                SettingsScreen(container = container)
            }
        }
    }
}

@Composable
private fun NuruBottomBar(
    currentRoute: String?,
    onNavigate: (TopLevelDestination) -> Unit,
) {
    NavigationBar {
        topLevelDestinations.forEach { destination ->
            NavigationBarItem(
                selected = currentRoute == destination.route,
                onClick = { onNavigate(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = destination.label,
                    )
                },
                label = { Text(destination.label) },
            )
        }
    }
}
