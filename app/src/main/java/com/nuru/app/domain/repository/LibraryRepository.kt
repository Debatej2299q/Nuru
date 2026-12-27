package com.nuru.app.domain.repository

import com.nuru.app.domain.model.Book
import kotlinx.coroutines.flow.Flow

interface LibraryRepository {
    fun observeLibrary(): Flow<List<Book>>
}
