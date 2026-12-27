package com.nuru.app.downloads

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nuru.app.ui.components.PlaceholderScreen

@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderScreen(
        title = "Downloads",
        subtitle = "Offline reading queue",
        description = "The Rust download engine is planned for Milestone 7.",
        bullets = listOf(
            "Concurrent queue with pause, resume, and retry",
            "Integrity verification and throttled progress events",
            "Cancellation when storage or network conditions change",
            "Background scheduling coordinated with WorkManager",
        ),
        onBack = onBack,
        modifier = modifier,
    )
}
