package eu.kanade.tachiyomi.source.online

import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import java.security.MessageDigest
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.jsoup.nodes.Document
import rx.Observable

abstract class HttpSource : CatalogueSource {
    abstract val baseUrl: String
    open val versionId: Int = 1
    override val supportsLatest: Boolean = false

    val network: NetworkHelper = NetworkHelper()
    open val client: OkHttpClient get() = network.client
    open val headers: Headers by lazy { headersBuilder().build() }

    override val id: Long by lazy {
        val key = "${name.lowercase()}/$lang/$versionId"
        val bytes = MessageDigest.getInstance("MD5").digest(key.toByteArray())
        var value = 0L
        for (i in 0 until 8) value = value or ((bytes[i].toLong() and 0xff) shl (8 * i))
        value and Long.MAX_VALUE
    }

    protected open fun headersBuilder(): Headers.Builder = Headers.Builder()
        .add("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")

    override fun getFilterList(): FilterList = FilterList()

    protected abstract fun popularMangaRequest(page: Int): Request
    protected abstract fun popularMangaParse(response: Response): MangasPage
    protected open fun latestUpdatesRequest(page: Int): Request = popularMangaRequest(page)
    protected open fun latestUpdatesParse(response: Response): MangasPage = popularMangaParse(response)
    protected abstract fun searchMangaRequest(page: Int, query: String, filters: FilterList): Request
    protected abstract fun searchMangaParse(response: Response): MangasPage
    protected open fun mangaDetailsRequest(manga: SManga): Request =
        Request.Builder().url(baseUrl + manga.url).headers(headers).build()
    protected abstract fun mangaDetailsParse(response: Response): SManga
    protected open fun chapterListRequest(manga: SManga): Request = mangaDetailsRequest(manga)
    protected abstract fun chapterListParse(response: Response): List<SChapter>
    protected open fun pageListRequest(chapter: SChapter): Request =
        Request.Builder().url(baseUrl + chapter.url).headers(headers).build()
    protected abstract fun pageListParse(response: Response): List<Page>
    protected open fun imageUrlRequest(page: Page): Request =
        Request.Builder().url(baseUrl + page.url).headers(headers).build()
    protected open fun imageUrlParse(response: Response): String =
        throw UnsupportedOperationException("imageUrlParse not implemented")
    protected open fun imageRequest(page: Page): Request =
        Request.Builder().url(page.imageUrl!!).headers(headers).build()

    private fun <T> call(request: Request, parse: (Response) -> T): Observable<T> =
        Observable.fromCallable {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                parse(response)
            }
        }

    override fun fetchPopularManga(page: Int): Observable<MangasPage> =
        call(popularMangaRequest(page), ::popularMangaParse)

    override fun fetchLatestUpdates(page: Int): Observable<MangasPage> =
        call(latestUpdatesRequest(page), ::latestUpdatesParse)

    override fun fetchSearchManga(page: Int, query: String, filters: FilterList): Observable<MangasPage> =
        call(searchMangaRequest(page, query, filters), ::searchMangaParse)

    override fun fetchMangaDetails(manga: SManga): Observable<SManga> =
        call(mangaDetailsRequest(manga)) { response ->
            mangaDetailsParse(response).apply {
                initialized = true
                if (url.isBlank()) url = manga.url
            }
        }

    override fun fetchChapterList(manga: SManga): Observable<List<SChapter>> =
        call(chapterListRequest(manga), ::chapterListParse)

    override fun fetchPageList(chapter: SChapter): Observable<List<Page>> =
        call(pageListRequest(chapter), ::pageListParse)

    fun fetchImageUrl(page: Page): Observable<String> =
        call(imageUrlRequest(page), ::imageUrlParse)

    open fun getMangaUrl(manga: SManga): String = baseUrl + manga.url
    open fun getChapterUrl(chapter: SChapter): String = baseUrl + chapter.url
}

abstract class ParsedHttpSource : HttpSource() {
    protected abstract fun popularMangaSelector(): String
    protected abstract fun popularMangaFromElement(element: org.jsoup.nodes.Element): SManga
    protected abstract fun popularMangaNextPageSelector(): String?
    protected abstract fun latestUpdatesSelector(): String
    protected abstract fun latestUpdatesFromElement(element: org.jsoup.nodes.Element): SManga
    protected abstract fun latestUpdatesNextPageSelector(): String?
    protected abstract fun searchMangaSelector(): String
    protected abstract fun searchMangaFromElement(element: org.jsoup.nodes.Element): SManga
    protected abstract fun searchMangaNextPageSelector(): String?
    protected abstract fun mangaDetailsParse(document: Document): SManga
    protected abstract fun chapterListSelector(): String
    protected abstract fun chapterFromElement(element: org.jsoup.nodes.Element): SChapter
    protected abstract fun pageListParse(document: Document): List<Page>
    protected abstract fun imageUrlParse(document: Document): String

    private fun document(response: Response): Document =
        org.jsoup.Jsoup.parse(response.body?.string().orEmpty(), response.request.url.toString())

    private fun parseList(response: Response, selector: String, next: String?, from: (org.jsoup.nodes.Element) -> SManga): MangasPage {
        val doc = document(response)
        val mangas = doc.select(selector).map(from)
        val hasNext = next?.let { doc.selectFirst(it) != null } ?: false
        return MangasPage(mangas, hasNext)
    }

    override fun popularMangaParse(response: Response): MangasPage =
        parseList(response, popularMangaSelector(), popularMangaNextPageSelector(), ::popularMangaFromElement)

    override fun latestUpdatesParse(response: Response): MangasPage =
        parseList(response, latestUpdatesSelector(), latestUpdatesNextPageSelector(), ::latestUpdatesFromElement)

    override fun searchMangaParse(response: Response): MangasPage =
        parseList(response, searchMangaSelector(), searchMangaNextPageSelector(), ::searchMangaFromElement)

    override fun mangaDetailsParse(response: Response): SManga = mangaDetailsParse(document(response))

    override fun chapterListParse(response: Response): List<SChapter> =
        document(response).select(chapterListSelector()).map(::chapterFromElement)

    override fun pageListParse(response: Response): List<Page> = pageListParse(document(response))

    override fun imageUrlParse(response: Response): String = imageUrlParse(document(response))
}
