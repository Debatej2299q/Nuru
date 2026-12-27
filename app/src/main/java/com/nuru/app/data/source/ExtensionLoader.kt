package com.nuru.app.data.source

import android.content.Context
import android.content.pm.PackageManager
import com.nuru.app.domain.source.MangaSource
import com.nuru.app.domain.source.SourceChapter
import com.nuru.app.domain.source.SourceManga
import dalvik.system.DexClassLoader
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceFactory
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rx.Observable

data class InstalledExtension(
    val packageName: String,
    val label: String,
    val versionName: String?,
    val classNames: List<String>,
    val apkPath: String,
    val isAnime: Boolean,
)

object ExtensionLoader {
    private const val MANGA_CLASS = "tachiyomi.extension.class"
    private const val ANIME_CLASS = "tachiyomi.animeextension.class"

    fun installed(context: Context): List<InstalledExtension> {
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(PackageManager.GET_META_DATA)
        return packages.mapNotNull { info ->
            val meta = info.applicationInfo?.metaData ?: return@mapNotNull null
            val mangaClasses = meta.getString(MANGA_CLASS)
            val animeClasses = meta.getString(ANIME_CLASS)
            val classes = (mangaClasses ?: animeClasses)?.split(";")
                ?.map { it.trim() }?.filter { it.isNotEmpty() }
                ?: return@mapNotNull null
            InstalledExtension(
                packageName = info.packageName,
                label = info.applicationInfo?.loadLabel(pm)?.toString() ?: info.packageName,
                versionName = info.versionName,
                classNames = classes,
                apkPath = info.applicationInfo?.sourceDir ?: return@mapNotNull null,
                isAnime = mangaClasses == null,
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun loadSources(context: Context): List<MangaSource> {
        val optimized = File(context.codeCacheDir, "extensions").apply { mkdirs() }
        return installed(context).filter { !it.isAnime }.flatMap { extension ->
            runCatching {
                val loader = DexClassLoader(
                    extension.apkPath,
                    optimized.absolutePath,
                    null,
                    context.classLoader,
                )
                extension.classNames.flatMap { className ->
                    val fullName = if (className.startsWith(".")) {
                        extension.packageName + className
                    } else {
                        className
                    }
                    val instance = loader.loadClass(fullName)
                        .getDeclaredConstructor().newInstance()
                    when (instance) {
                        is SourceFactory -> instance.createSources()
                        is Source -> listOf(instance)
                        else -> emptyList()
                    }
                }
            }.getOrDefault(emptyList())
        }.map { TachiyomiSourceAdapter(it) }
    }
}

private class TachiyomiSourceAdapter(
    private val source: Source,
) : MangaSource {
    override val id: String = "tachiyomi:${source.id}"
    override val name: String = source.name
    override val lang: String = source.lang

    private val mangaCache = mutableMapOf<String, SManga>()
    private val chapterCache = mutableMapOf<String, SChapter>()

    override suspend fun search(query: String, page: Int): List<SourceManga> {
        val result = await {
            if (query.isBlank()) {
                source.fetchPopularManga(page)
            } else {
                source.fetchSearchManga(page, query, FilterList())
            }
        }
        return result.mangas.map { manga ->
            mangaCache[manga.url] = manga
            SourceManga(
                id = manga.url,
                title = manga.title,
                coverUrl = manga.thumbnail_url,
                description = manga.description,
                author = manga.author,
            )
        }
    }

    override suspend fun details(manga: SourceManga): SourceManga {
        val smanga = mangaCache[manga.id] ?: SManga.create().apply {
            url = manga.id
            title = manga.title
        }
        val detailed = runCatching { await { source.fetchMangaDetails(smanga) } }
            .getOrDefault(smanga)
        mangaCache[detailed.url.ifBlank { manga.id }] = detailed
        return manga.copy(
            title = detailed.title.ifBlank { manga.title },
            coverUrl = detailed.thumbnail_url ?: manga.coverUrl,
            description = detailed.description ?: manga.description,
            author = detailed.author ?: manga.author,
            genres = detailed.genre?.split(",")?.map { it.trim() }
                ?.filter { it.isNotEmpty() } ?: manga.genres,
        )
    }

    override suspend fun chapters(mangaId: String): List<SourceChapter> {
        val smanga = mangaCache[mangaId] ?: SManga.create().apply { url = mangaId }
        val chapters = await { source.fetchChapterList(smanga) }
        return chapters.map { chapter ->
            chapterCache[chapter.url] = chapter
            SourceChapter(
                id = chapter.url,
                name = chapter.name,
                number = chapter.chapter_number,
                scanlator = chapter.scanlator,
            )
        }
    }

    override suspend fun pages(chapterId: String): List<String> {
        val schapter = chapterCache[chapterId] ?: SChapter.create().apply { url = chapterId }
        val pages = await { source.fetchPageList(schapter) }
        return pages.sortedBy { it.index }.mapNotNull { page ->
            page.imageUrl ?: runCatching {
                val http = source as? HttpSource ?: return@runCatching null
                await { http.fetchImageUrl(page) }
            }.getOrNull()
        }
    }

    private suspend fun <T> await(block: () -> Observable<T>): T =
        withContext(Dispatchers.IO) { block().toBlocking().first() }
}
