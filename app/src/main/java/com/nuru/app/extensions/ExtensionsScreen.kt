package com.nuru.app.extensions

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.nuru.app.data.source.ExtensionLoader
import com.nuru.app.data.source.ExtensionRepo
import com.nuru.app.data.source.InstalledExtension
import com.nuru.app.data.source.RepoExtension
import com.nuru.app.ui.components.ScreenHeader
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExtensionsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var installed by remember { mutableStateOf<List<InstalledExtension>>(emptyList()) }
    var repoUrl by remember { mutableStateOf(ExtensionRepo.DEFAULT_REPO) }
    var available by remember { mutableStateOf<List<RepoExtension>>(emptyList()) }
    var filter by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var installing by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun refreshInstalled() {
        installed = ExtensionLoader.installed(context)
    }

    fun loadRepo() {
        scope.launch {
            loading = true
            error = null
            runCatching { ExtensionRepo.fetch(repoUrl) }
                .onSuccess { available = it }
                .onFailure { error = it.message ?: "Failed to load repository" }
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshInstalled()
        loadRepo()
    }

    val installedPackages = installed.map { it.packageName }.toSet()
    val visible = available.filter {
        filter.isBlank() ||
            it.name.contains(filter, ignoreCase = true) ||
            it.languages.any { lang -> lang.equals(filter.trim(), ignoreCase = true) }
    }.take(200)

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                title = "Extensions",
                subtitle = "Tachiyomi / Mihon / Aniyomi compatible sources",
                onBack = onBack,
            )
        }
        item {
            Text(
                "Installed (${installed.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (installed.isEmpty()) {
            item {
                Text(
                    "No extensions installed yet. Install one below and it will appear " +
                        "as a source in Discovery.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(installed) { extension ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(extension.label, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        listOfNotNull(
                            extension.versionName,
                            if (extension.isAnime) "Anime (Aniyomi)" else "Manga",
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_DELETE).apply {
                        data = android.net.Uri.parse("package:${extension.packageName}")
                    }
                    context.startActivity(intent)
                }) { Text("Uninstall") }
            }
            HorizontalDivider()
        }
        item {
            Text(
                "Extension repository",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        item {
            OutlinedTextField(
                value = repoUrl,
                onValueChange = { repoUrl = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Repository index URL") },
                singleLine = true,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { loadRepo() }, enabled = !loading) {
                    Text("Load repository")
                }
                TextButton(onClick = { refreshInstalled() }) { Text("Refresh installed") }
            }
        }
        item {
            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Filter by name or language, e.g. en") },
                singleLine = true,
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
        item {
            Text(
                "Available (${available.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        items(visible) { extension ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = extension.iconUrl,
                    contentDescription = extension.name,
                    modifier = Modifier.size(40.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(extension.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        listOfNotNull(
                            extension.languages.joinToString(", ").takeIf { it.isNotBlank() },
                            extension.versionName,
                            if (extension.nsfw) "18+" else null,
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val isInstalled = extension.packageName in installedPackages
                Button(
                    enabled = !isInstalled && installing == null,
                    onClick = {
                        scope.launch {
                            installing = extension.packageName
                            error = null
                            runCatching {
                                val apk = downloadApk(context, extension)
                                installApk(context, apk)
                            }.onFailure { error = it.message ?: "Install failed" }
                            installing = null
                        }
                    },
                ) {
                    Text(
                        when {
                            isInstalled -> "Installed"
                            installing == extension.packageName -> "…"
                            else -> "Install"
                        },
                    )
                }
            }
            HorizontalDivider()
        }
    }
}

private suspend fun downloadApk(
    context: android.content.Context,
    extension: RepoExtension,
): File = withContext(Dispatchers.IO) {
    val dir = File(context.cacheDir, "extensions").apply { mkdirs() }
    val file = File(dir, "${extension.packageName}.apk")
    val connection = URL(extension.apkUrl).openConnection() as HttpURLConnection
    connection.connectTimeout = 20_000
    connection.readTimeout = 60_000
    connection.setRequestProperty("User-Agent", "Nuru/0.1.0 (Android)")
    try {
        if (connection.responseCode !in 200..299) {
            error("Download failed: HTTP ${connection.responseCode}")
        }
        connection.inputStream.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
    } finally {
        connection.disconnect()
    }
    file
}

private fun installApk(context: android.content.Context, apk: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apk,
    )
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
