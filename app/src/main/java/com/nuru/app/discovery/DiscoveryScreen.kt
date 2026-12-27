package com.nuru.app.discovery

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nuru.app.core.AppContainer
import com.nuru.app.domain.source.MangaSource
import com.nuru.app.domain.source.SourceManga
import com.nuru.app.ui.components.ScreenHeader
import kotlinx.coroutines.launch

@Composable
fun DiscoveryScreen(
    container: AppContainer,
    onMangaClick: (MangaSource, SourceManga) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sources = remember { container.sources() }
    var source by remember { mutableStateOf(sources.first()) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SourceManga>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun runSearch() {
        scope.launch {
            loading = true
            error = null
            runCatching { source.search(query.trim()) }
                .onSuccess { results = it }
                .onFailure { error = it.message ?: "Search failed" }
            loading = false
        }
    }

    LaunchedEffect(source) { runSearch() }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp)) {
        ScreenHeader(title = "Discovery", subtitle = "Search ${source.name} and installed extensions")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            items(sources) { item ->
                FilterChip(
                    selected = item.id == source.id,
                    onClick = { source = item },
                    label = { Text("${item.name} (${item.lang})") },
                )
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search manga, e.g. One Piece") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { runSearch() }),
        )
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Text(
                text = error!!,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp),
            )
            results.isEmpty() -> Text(
                text = "No results. Try another title.",
                modifier = Modifier.padding(top = 16.dp),
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
            ) {
                items(results) { manga ->
                    Column(
                        modifier = Modifier.clickable { onMangaClick(source, manga) },
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Card(shape = RoundedCornerShape(10.dp)) {
                            AsyncImage(
                                model = manga.coverUrl,
                                contentDescription = manga.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.68f)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        Text(
                            text = manga.title,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
