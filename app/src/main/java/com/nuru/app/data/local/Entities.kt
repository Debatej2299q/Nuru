package com.nuru.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class BookSourceType { LOCAL, EXTENSION }

enum class ReadingStatus { ONGOING, COMPLETED, HIATUS, UNKNOWN }

enum class DownloadStatus { QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELLED }

@Entity(
    tableName = "books",
    indices = [
        Index("normalizedTitle"),
        Index("sourceType"),
    ],
)
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val normalizedTitle: String,
    val author: String? = null,
    val description: String? = null,
    val coverCacheKey: String? = null,
    val sourceType: BookSourceType,
    val sourceId: String? = null,
    val extensionId: String? = null,
    val language: String? = null,
    val status: ReadingStatus = ReadingStatus.UNKNOWN,
    val metadataJson: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val lastReadAt: Long? = null,
    val isArchived: Boolean = false,
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("bookId"),
        Index(value = ["bookId", "chapterIndex"]),
    ],
)
data class ChapterEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val title: String,
    val chapterIndex: Double,
    val sourceUrl: String? = null,
    val localLocator: String? = null,
    val pageCount: Int? = null,
    val publishedAt: Long? = null,
    val isRead: Boolean = false,
)

@Entity(
    tableName = "reading_progress",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ReadingProgressEntity(
    @PrimaryKey val bookId: String,
    val chapterId: String? = null,
    val pageIndex: Int = 0,
    val scrollOffset: Int = 0,
    val zoom: Float = 1f,
    val updatedAt: Long,
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("bookId"),
        Index(value = ["chapterId", "pageIndex"]),
    ],
)
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val chapterId: String,
    val pageIndex: Int,
    val note: String? = null,
    val createdAt: Long,
)

@Entity(
    tableName = "collections",
    indices = [Index(value = ["name"], unique = true)],
)
data class CollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int = 0,
    val createdAt: Long,
)

@Entity(
    tableName = "collection_books",
    primaryKeys = ["collectionId", "bookId"],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bookId")],
)
data class CollectionBookCrossRef(
    val collectionId: String,
    val bookId: String,
    val addedAt: Long,
)

@Entity(
    tableName = "extension_repos",
)
data class ExtensionRepoEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val lastFetchedAt: Long? = null,
    val etag: String? = null,
)

@Entity(
    tableName = "extensions",
    indices = [
        Index(value = ["packageId"], unique = true),
        Index("repoId"),
    ],
)
data class ExtensionEntity(
    @PrimaryKey val id: String,
    val packageId: String,
    val name: String,
    val version: String,
    val installPath: String,
    val manifestJson: String,
    val checksum: String,
    val enabled: Boolean = true,
    val repoId: String? = null,
    val installedAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "extension_permissions",
    primaryKeys = ["extensionId", "permission"],
    foreignKeys = [
        ForeignKey(
            entity = ExtensionEntity::class,
            parentColumns = ["id"],
            childColumns = ["extensionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("extensionId")],
)
data class ExtensionPermissionEntity(
    val extensionId: String,
    val permission: String,
    val grantedAt: Long,
)

@Entity(
    tableName = "downloads",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("bookId"),
        Index("chapterId"),
        Index("status"),
    ],
)
data class DownloadEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val chapterId: String,
    val sourceUrl: String,
    val status: DownloadStatus,
    val bytesDownloaded: Long = 0,
    val totalBytes: Long? = null,
    val targetPath: String? = null,
    val tempPath: String? = null,
    val checksum: String? = null,
    val errorCode: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)
