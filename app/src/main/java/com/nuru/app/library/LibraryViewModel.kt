package com.nuru.app.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuru.app.domain.model.Book
import com.nuru.app.domain.usecase.ObserveLibraryUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class LibraryViewModel(
    observeLibrary: ObserveLibraryUseCase,
) : ViewModel() {
    val books: StateFlow<List<Book>> = observeLibrary()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )
}
