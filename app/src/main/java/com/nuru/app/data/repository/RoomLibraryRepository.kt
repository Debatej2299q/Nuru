package com.nuru.app.data.repository

import com.nuru.app.data.local.BookDao
import com.nuru.app.data.local.BookEntity
import com.nuru.app.data.local.BookSourceType
import com.nuru.app.domain.model.Book
import com.nuru.app.domain.model.BookSource
import com.nuru.app.domain.repository.LibraryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomLibraryRepository(
    private val bookDao: BookDao,
) : LibraryRepository {
    override fun observeLibrary(): Flow<List<Book>> =
        bookDao.observeLibrary().map { entities -> entities.map(BookEntity::toDomain) }
}

private fun BookEntity.toDomain(): Book = Book(
    id = id,
    title = title,
    author = author,
    coverCacheKey = coverCacheKey,
    source = when (sourceType) {
        BookSourceType.LOCAL -> BookSource.LOCAL
        BookSourceType.EXTENSION -> BookSource.EXTENSION
    },
    lastReadAt = lastReadAt,
)
