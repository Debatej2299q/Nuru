package com.nuru.app.domain.usecase

import com.nuru.app.domain.model.Book
import com.nuru.app.domain.repository.LibraryRepository
import kotlinx.coroutines.flow.Flow

class ObserveLibraryUseCase(
    private val libraryRepository: LibraryRepository,
) {
    operator fun invoke(): Flow<List<Book>> = libraryRepository.observeLibrary()
}
