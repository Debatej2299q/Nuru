package eu.kanade.tachiyomi.source.model

interface SManga {
    var url: String
    var title: String
    var artist: String?
    var author: String?
    var description: String?
    var genre: String?
    var status: Int
    var thumbnail_url: String?
    var initialized: Boolean
    fun setUrlWithoutDomain(url: String) { this.url = url }
    companion object {
        const val UNKNOWN = 0
        const val ONGOING = 1
        const val COMPLETED = 2
        const val LICENSED = 3
        const val PUBLISHING_FINISHED = 4
        const val CANCELLED = 5
        const val ON_HIATUS = 6
        fun create(): SManga = SMangaImpl()
    }
}

class SMangaImpl : SManga {
    override var url: String = ""
    override var title: String = ""
    override var artist: String? = null
    override var author: String? = null
    override var description: String? = null
    override var genre: String? = null
    override var status: Int = SManga.UNKNOWN
    override var thumbnail_url: String? = null
    override var initialized: Boolean = false
}

interface SChapter {
    var url: String
    var name: String
    var date_upload: Long
    var chapter_number: Float
    var scanlator: String?
    fun setUrlWithoutDomain(url: String) { this.url = url }
    companion object { fun create(): SChapter = SChapterImpl() }
}

class SChapterImpl : SChapter {
    override var url: String = ""
    override var name: String = ""
    override var date_upload: Long = 0L
    override var chapter_number: Float = -1f
    override var scanlator: String? = null
}

class Page(val index: Int, var url: String = "", var imageUrl: String? = null, var uri: android.net.Uri? = null)

data class MangasPage(val mangas: List<SManga>, val hasNextPage: Boolean)

sealed class Filter<T>(val name: String, var state: T) {
    abstract class Header(name: String) : Filter<Any>(name, 0)
    abstract class Separator(name: String = "") : Filter<Any>(name, 0)
    abstract class Text(name: String, state: String = "") : Filter<String>(name, state)
    abstract class CheckBox(name: String, state: Boolean = false) : Filter<Boolean>(name, state)
    abstract class TriState(name: String, state: Int = STATE_IGNORE) : Filter<Int>(name, state) {
        companion object { const val STATE_IGNORE = 0; const val STATE_INCLUDE = 1; const val STATE_EXCLUDE = 2 }
        fun isIgnored() = state == STATE_IGNORE
        fun isIncluded() = state == STATE_INCLUDE
        fun isExcluded() = state == STATE_EXCLUDE
    }
    abstract class Select<V>(name: String, val values: Array<V>, state: Int = 0) : Filter<Int>(name, state)
    abstract class Group<V>(name: String, state: List<V>) : Filter<List<V>>(name, state)
    abstract class Sort(name: String, val values: Array<String>, state: Sort.Selection? = null) : Filter<Sort.Selection?>(name, state) {
        data class Selection(val index: Int, val ascending: Boolean)
    }
}

class FilterList(vararg filters: Filter<*>) : List<Filter<*>> by filters.toList() {
    constructor(filters: List<Filter<*>>) : this(*filters.toTypedArray())
}
