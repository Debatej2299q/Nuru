package com.nuru.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        BookEntity::class,
        ChapterEntity::class,
        ReadingProgressEntity::class,
        BookmarkEntity::class,
        CollectionEntity::class,
        CollectionBookCrossRef::class,
        ExtensionRepoEntity::class,
        ExtensionEntity::class,
        ExtensionPermissionEntity::class,
        DownloadEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class NuruDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    abstract fun chapterDao(): ChapterDao

    companion object {
        const val NAME = "nuru.db"
    }
}
