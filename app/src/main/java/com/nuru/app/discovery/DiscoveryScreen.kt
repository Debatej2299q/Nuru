package com.nuru.app.discovery

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nuru.app.ui.components.PlaceholderScreen

@Composable
fun DiscoveryScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = "Discovery",
        subtitle = "Find new titles and sources",
        description = "Unified discovery is planned for Milestone 6.",
        bullets = listOf(
            "Public source APIs through a controlled network layer",
            "Unified search across installed extensions",
            "Metadata normalization and matching",
            "Recommendations without blocking the UI",
        ),
        modifier = modifier,
    )
}
