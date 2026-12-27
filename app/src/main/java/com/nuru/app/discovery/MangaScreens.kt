package com.nuru.app.discovery

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nuru.app.domain.source.MangaSource
import com.nuru.app.domain.source.SourceChapter
import com.nuru.app.domain.source.SourceManga
import com.nuru.app.ui.components.ScreenHeader

object ReaderSession {
    var source: MangaSource? = null
    var manga: SourceManga? = null
    var chapter: SourceChapter? = null
}

@Composable
fun MangaDetailScreen(
    onBack: () -> Unit,
    onChapterClick: (SourceChapter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = ReaderSession.source
    val initial = ReaderSession.manga
    if (source == null || initial == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No manga selected")
        }
        return
    }
    var manga by remember { mutableStateOf(initial) }
    var chapters by remember { mutableStateOf<List<SourceChapter>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    LaunchedEffect(initial.id) {
        loading = true
        runCatching {
            manga = source.details(initial)
            chapters = source.chapters(initial.id)
        }.onFailure { error = it.message ?: "Failed to load chapters" }
        loading = false
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(title = manga.title, subtitle = source.name, onBack = onBack)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                AsyncImage(
                    model = manga.coverUrl,
                    contentDescription = manga.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(120.dp)
                        .aspectRatio(0.68f)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    manga.author?.let { Text("Author: $it") }
                    manga.status?.let { Text("Status: $it") }
                    if (manga.genres.isNotEmpty()) {
                        Text(manga.genres.joinToString(", "))
                    }
                }
            }
        }
        manga.description?.let { description ->
            item { Text(description, style = MaterialTheme.typography.bodyMedium) }
        }
        item {
            Text(
                "Chapters (${chapters.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (loading) {
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        error?.let { message ->
            item { Text(message, color = MaterialTheme.colorScheme.error) }
        }
        items(chapters) { chapter ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (chapter.externalUrl != null) {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(chapter.externalUrl)),
                            )
                        } else {
                            onChapterClick(chapter)
                        }
                    }
                    .padding(vertical = 10.dp),
            ) {
                Text(chapter.name, style = MaterialTheme.typography.bodyLarge)
                val subtitle = listOfNotNull(
                    chapter.scanlator,
                    if (chapter.externalUrl != null) "External (licensed)" else null,
                ).joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
fun ReaderScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = ReaderSession.source
    val chapter = ReaderSession.chapter
    if (source == null || chapter == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No chapter selected")
        }
        return
    }
    var pages by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(chapter.id) {
        loading = true
        runCatching { pages = source.pages(chapter.id) }
            .onFailure { error = it.message ?: "Failed to load pages" }
        loading = false
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 16.dp)) {
        ScreenHeader(title = chapter.name, subtitle = ReaderSession.manga?.title, onBack = onBack)
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Text(
                error!!,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp),
            )
            pages.isEmpty() -> Text(
                "No readable pages in this chapter.",
                modifier = Modifier.padding(top = 16.dp),
            )
            else -> LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 12.dp)) {
                items(pages) { pageUrl ->
                    AsyncImage(
                        model = pageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
