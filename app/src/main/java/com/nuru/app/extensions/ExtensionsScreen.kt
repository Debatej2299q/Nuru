package com.nuru.app.extensions

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nuru.app.ui.components.PlaceholderScreen

@Composable
fun ExtensionsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderScreen(
        title = "Extensions",
        subtitle = "Sources, packages, and permissions",
        description = "The extension ecosystem is planned for Milestone 5.",
        bullets = listOf(
            "Repository and extension index management",
            "Manifest validation and package checksum verification",
            "Explicit, auditable permission grants",
            "Restricted JavaScript runtime with no raw native access",
        ),
        onBack = onBack,
        modifier = modifier,
    )
}
