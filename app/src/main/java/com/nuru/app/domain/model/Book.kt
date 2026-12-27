package com.nuru.app.domain.model

enum class BookSource { LOCAL, EXTENSION }

data class Book(
    val id: String,
    val title: String,
    val author: String?,
    val coverCacheKey: String?,
    val source: BookSource,
    val lastReadAt: Long?,
)
