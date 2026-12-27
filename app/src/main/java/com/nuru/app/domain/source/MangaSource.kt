package com.nuru.app.domain.source

data class SourceManga(
    val id: String,
    val title: String,
    val coverUrl: String? = null,
    val description: String? = null,
    val status: String? = null,
    val author: String? = null,
    val genres: List<String> = emptyList(),
)

data class SourceChapter(
    val id: String,
    val name: String,
    val number: Float = -1f,
    val scanlator: String? = null,
    val externalUrl: String? = null,
)

interface MangaSource {
    val id: String
    val name: String
    val lang: String

    suspend fun search(query: String, page: Int = 1): List<SourceManga>

    suspend fun details(manga: SourceManga): SourceManga = manga

    suspend fun chapters(mangaId: String): List<SourceChapter>

    suspend fun pages(chapterId: String): List<String>
}
