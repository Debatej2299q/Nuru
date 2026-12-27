package com.nuru.app.data.source

import com.nuru.app.domain.source.MangaSource
import com.nuru.app.domain.source.SourceChapter
import com.nuru.app.domain.source.SourceManga
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONObject

class MangaDexSource : MangaSource {
    override val id: String = "mangadex"
    override val name: String = "MangaDex"
    override val lang: String = "en"

    override suspend fun search(query: String, page: Int): List<SourceManga> {
        val limit = 24
        val offset = (page - 1).coerceAtLeast(0) * limit
        val url = buildString {
            append("$API/manga?limit=$limit&offset=$offset")
            append("&includes[]=cover_art&includes[]=author")
            append("&contentRating[]=safe&contentRating[]=suggestive")
            append("&availableTranslatedLanguage[]=en")
            if (query.isBlank()) {
                append("&order[followedCount]=desc")
            } else {
                append("&order[relevance]=desc")
                append("&title=").append(URLEncoder.encode(query, "UTF-8"))
            }
        }
        val data = Http.getJson(url).optJSONArray("data") ?: JSONArray()
        return buildList {
            for (i in 0 until data.length()) add(parseManga(data.getJSONObject(i)))
        }
    }

    override suspend fun details(manga: SourceManga): SourceManga {
        val root = Http.getJson("$API/manga/${manga.id}?includes[]=cover_art&includes[]=author")
        val data = root.optJSONObject("data") ?: return manga
        return parseManga(data)
    }

    override suspend fun chapters(mangaId: String): List<SourceChapter> {
        val chapters = mutableListOf<SourceChapter>()
        var offset = 0
        while (true) {
            val url = "$API/manga/$mangaId/feed?limit=100&offset=$offset" +
                "&translatedLanguage[]=en&order[chapter]=desc" +
                "&contentRating[]=safe&contentRating[]=suggestive" +
                "&contentRating[]=erotica&contentRating[]=pornographic" +
                "&includes[]=scanlation_group"
            val root = Http.getJson(url)
            val data = root.optJSONArray("data") ?: JSONArray()
            for (i in 0 until data.length()) {
                val item = data.getJSONObject(i)
                val attrs = item.optJSONObject("attributes") ?: continue
                val pages = attrs.optInt("pages", 0)
                val external = attrs.optString("externalUrl").takeIf { it.isNotBlank() && it != "null" }
                if (attrs.optBoolean("isUnavailable", false)) continue
                if (pages <= 0 && external == null) continue
                val number = attrs.optString("chapter").toFloatOrNull() ?: -1f
                val title = attrs.optString("title").takeIf { it.isNotBlank() && it != "null" }
                val volume = attrs.optString("volume").takeIf { it.isNotBlank() && it != "null" }
                val name = buildString {
                    if (volume != null) append("Vol. $volume ")
                    append(if (number >= 0) "Chapter ${formatNumber(number)}" else "Chapter")
                    if (title != null) append(" — $title")
                }
                val group = item.optJSONArray("relationships")?.let { rels ->
                    var found: String? = null
                    for (j in 0 until rels.length()) {
                        val rel = rels.getJSONObject(j)
                        if (rel.optString("type") == "scanlation_group") {
                            found = rel.optJSONObject("attributes")?.optString("name")
                        }
                    }
                    found
                }
                chapters += SourceChapter(
                    id = item.getString("id"),
                    name = name,
                    number = number,
                    scanlator = group,
                    externalUrl = external,
                )
            }
            offset += data.length()
            val total = root.optInt("total", offset)
            if (data.length() == 0 || offset >= total || offset >= 500) break
        }
        return chapters.distinctBy { it.id }
    }

    override suspend fun pages(chapterId: String): List<String> {
        val root = try {
            Http.getJson("$API/at-home/server/$chapterId")
        } catch (e: Exception) {
            throw IllegalStateException(
                "This chapter is not hosted on MangaDex (it may be licensed/external). " +
                    "Go back and tap an External chapter to open it, or try another source.",
                e,
            )
        }
        val baseUrl = root.getString("baseUrl")
        val chapter = root.getJSONObject("chapter")
        val hash = chapter.getString("hash")
        val dataSaver = chapter.optJSONArray("dataSaver") ?: JSONArray()
        val data = chapter.optJSONArray("data") ?: JSONArray()
        val useSaver = dataSaver.length() > 0
        val files = if (useSaver) dataSaver else data
        val quality = if (useSaver) "data-saver" else "data"
        return buildList {
            for (i in 0 until files.length()) {
                add("$baseUrl/$quality/$hash/${files.getString(i)}")
            }
        }
    }

    private fun parseManga(item: JSONObject): SourceManga {
        val attrs = item.optJSONObject("attributes") ?: JSONObject()
        val title = localized(attrs.optJSONObject("title"))
            ?: attrs.optJSONArray("altTitles")?.let { alts ->
                var found: String? = null
                for (i in 0 until alts.length()) {
                    found = localized(alts.optJSONObject(i))
                    if (found != null) break
                }
                found
            }
            ?: "Unknown title"
        var cover: String? = null
        var author: String? = null
        val rels = item.optJSONArray("relationships") ?: JSONArray()
        for (i in 0 until rels.length()) {
            val rel = rels.getJSONObject(i)
            val relAttrs = rel.optJSONObject("attributes") ?: continue
            when (rel.optString("type")) {
                "cover_art" -> {
                    val file = relAttrs.optString("fileName")
                    if (file.isNotBlank()) {
                        cover = "https://uploads.mangadex.org/covers/${item.getString("id")}/$file.256.jpg"
                    }
                }
                "author", "artist" -> if (author == null) author = relAttrs.optString("name")
            }
        }
        val genres = mutableListOf<String>()
        val tags = attrs.optJSONArray("tags") ?: JSONArray()
        for (i in 0 until tags.length()) {
            val tagAttrs = tags.getJSONObject(i).optJSONObject("attributes") ?: continue
            if (tagAttrs.optString("group") == "genre") {
                localized(tagAttrs.optJSONObject("name"))?.let { genres += it }
            }
        }
        return SourceManga(
            id = item.getString("id"),
            title = title,
            coverUrl = cover,
            description = localized(attrs.optJSONObject("description")),
            status = attrs.optString("status").takeIf { it.isNotBlank() }
                ?.replaceFirstChar { it.uppercase() },
            author = author,
            genres = genres,
        )
    }

    private fun localized(obj: JSONObject?): String? {
        if (obj == null) return null
        for (key in listOf("en", "ja-ro", "ko-ro", "zh-ro", "ja", "ko", "zh")) {
            val value = obj.optString(key)
            if (value.isNotBlank() && value != "null") return value
        }
        val keys = obj.keys()
        while (keys.hasNext()) {
            val value = obj.optString(keys.next())
            if (value.isNotBlank() && value != "null") return value
        }
        return null
    }

    private fun formatNumber(number: Float): String =
        if (number % 1f == 0f) number.toInt().toString() else number.toString()

    private companion object {
        const val API = "https://api.mangadex.org"
    }
}
