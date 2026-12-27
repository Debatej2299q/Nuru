package com.nuru.app.data.source

import org.json.JSONArray
import org.json.JSONObject

data class RepoExtension(
    val name: String,
    val packageName: String,
    val apkUrl: String,
    val iconUrl: String?,
    val versionName: String?,
    val languages: List<String>,
    val nsfw: Boolean,
)

object ExtensionRepo {
    const val DEFAULT_REPO =
        "https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.json"

    suspend fun fetch(repoUrl: String): List<RepoExtension> {
        val text = Http.getText(repoUrl.trim())
        val trimmed = text.trimStart()
        return if (trimmed.startsWith("[")) {
            parseLegacy(JSONArray(trimmed), repoUrl)
        } else {
            parseManifest(JSONObject(trimmed))
        }
    }

    private fun parseManifest(root: JSONObject): List<RepoExtension> {
        val extensions = root.optJSONObject("extensionList")
            ?.optJSONArray("extensions") ?: JSONArray()
        return buildList {
            for (i in 0 until extensions.length()) {
                val item = extensions.getJSONObject(i)
                val resources = item.optJSONObject("resources") ?: continue
                val apk = resources.optString("apkUrl")
                if (apk.isBlank()) continue
                val languages = mutableListOf<String>()
                val sources = item.optJSONArray("sources") ?: JSONArray()
                for (j in 0 until sources.length()) {
                    val lang = sources.getJSONObject(j).optString("language")
                    if (lang.isNotBlank() && lang !in languages) languages += lang
                }
                add(
                    RepoExtension(
                        name = item.optString("name"),
                        packageName = item.optString("packageName"),
                        apkUrl = apk,
                        iconUrl = resources.optString("iconUrl").takeIf { it.isNotBlank() },
                        versionName = item.optString("versionName").takeIf { it.isNotBlank() },
                        languages = languages,
                        nsfw = item.optString("contentWarning").contains("NSFW", ignoreCase = true),
                    ),
                )
            }
        }
    }

    private fun parseLegacy(array: JSONArray, repoUrl: String): List<RepoExtension> {
        val base = repoUrl.substringBeforeLast("/") + "/"
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val apk = item.optString("apk")
                if (apk.isBlank()) continue
                add(
                    RepoExtension(
                        name = item.optString("name").removePrefix("Tachiyomi: "),
                        packageName = item.optString("pkg"),
                        apkUrl = if (apk.startsWith("http")) apk else base + apk,
                        iconUrl = null,
                        versionName = item.optString("version").takeIf { it.isNotBlank() },
                        languages = listOfNotNull(item.optString("lang").takeIf { it.isNotBlank() }),
                        nsfw = item.optInt("nsfw", 0) == 1,
                    ),
                )
            }
        }
    }
}
