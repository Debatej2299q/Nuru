package com.nuru.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

object NuruRoutes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val DISCOVERY = "discovery"
    const val DOWNLOADS = "downloads"
    const val EXTENSIONS = "extensions"
    const val SETTINGS = "settings"
    const val MANGA_DETAIL = "manga-detail"
    const val READER = "reader"
}

data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

val topLevelDestinations = listOf(
    TopLevelDestination(NuruRoutes.HOME, "Home", Icons.Default.Home),
    TopLevelDestination(NuruRoutes.LIBRARY, "Library", Icons.AutoMirrored.Filled.List),
    TopLevelDestination(NuruRoutes.DISCOVERY, "Discovery", Icons.Default.Search),
    TopLevelDestination(NuruRoutes.SETTINGS, "Settings", Icons.Default.Settings),
)
