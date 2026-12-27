package com.nuru.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NuruDatabaseTest {
    private lateinit var database: NuruDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, NuruDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertsAndReadsBookWithChapters() = runBlocking {
        val now = 1_700_000_000_000L
        database.bookDao().upsert(
            BookEntity(
                id = "book-1",
                title = "Sample Book",
                normalizedTitle = "sample book",
                sourceType = BookSourceType.LOCAL,
                createdAt = now,
                updatedAt = now,
            ),
        )
        database.chapterDao().upsertAll(
            listOf(
                ChapterEntity(
                    id = "chapter-1",
                    bookId = "book-1",
                    title = "Chapter 1",
                    chapterIndex = 1.0,
                ),
                ChapterEntity(
                    id = "chapter-2",
                    bookId = "book-1",
                    title = "Chapter 2",
                    chapterIndex = 2.0,
                ),
            ),
        )

        val books = database.bookDao().observeLibrary().first()
        assertEquals(1, books.size)
        assertEquals("Sample Book", books.first().title)
        assertEquals(1, database.bookDao().observeCount().first())

        val chapters = database.chapterDao().observeForBook("book-1").first()
        assertEquals(listOf("chapter-1", "chapter-2"), chapters.map { it.id })
    }

    @Test
    fun deletingBookCascadesToChapters() = runBlocking {
        val now = 1_700_000_000_000L
        val book = BookEntity(
            id = "book-2",
            title = "Cascade Test",
            normalizedTitle = "cascade test",
            sourceType = BookSourceType.EXTENSION,
            createdAt = now,
            updatedAt = now,
        )
        database.bookDao().upsert(book)
        database.chapterDao().upsertAll(
            listOf(
                ChapterEntity(
                    id = "chapter-3",
                    bookId = "book-2",
                    title = "Only Chapter",
                    chapterIndex = 1.0,
                ),
            ),
        )

        database.bookDao().delete(book)

        assertNull(database.bookDao().getById("book-2"))
        assertEquals(emptyList<ChapterEntity>(), database.chapterDao().observeForBook("book-2").first())
    }
}
