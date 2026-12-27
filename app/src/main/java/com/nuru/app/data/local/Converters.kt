package com.nuru.app.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromBookSourceType(value: BookSourceType): String = value.name

    @TypeConverter
    fun toBookSourceType(value: String): BookSourceType =
        BookSourceType.entries.firstOrNull { it.name == value } ?: BookSourceType.LOCAL

    @TypeConverter
    fun fromReadingStatus(value: ReadingStatus): String = value.name

    @TypeConverter
    fun toReadingStatus(value: String): ReadingStatus =
        ReadingStatus.entries.firstOrNull { it.name == value } ?: ReadingStatus.UNKNOWN

    @TypeConverter
    fun fromDownloadStatus(value: DownloadStatus): String = value.name

    @TypeConverter
    fun toDownloadStatus(value: String): DownloadStatus =
        DownloadStatus.entries.firstOrNull { it.name == value } ?: DownloadStatus.FAILED
}
