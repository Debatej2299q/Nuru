package com.nuru.app.core

import android.content.Context
import androidx.room.Room
import com.nuru.app.data.local.NuruDatabase
import com.nuru.app.data.preferences.DataStoreSettingsRepository
import com.nuru.app.data.preferences.SettingsRepository
import com.nuru.app.data.preferences.settingsDataStore
import com.nuru.app.data.repository.RoomLibraryRepository
import com.nuru.app.data.source.ExtensionLoader
import com.nuru.app.data.source.MangaDexSource
import com.nuru.app.domain.repository.LibraryRepository
import com.nuru.app.domain.source.MangaSource
import com.nuru.app.domain.usecase.ObserveLibraryUseCase
import com.nuru.app.nativebridge.NativeGateway
import com.nuru.app.nativebridge.NativeGatewayFactory

interface AppContainer {
    val database: NuruDatabase
    val settingsRepository: SettingsRepository
    val libraryRepository: LibraryRepository
    val observeLibrary: ObserveLibraryUseCase
    val nativeGateway: NativeGateway
    fun sources(): List<MangaSource>
}

class DefaultAppContainer(
    context: Context,
) : AppContainer {
    private val appContext = context.applicationContext

    override val database: NuruDatabase by lazy {
        Room.databaseBuilder(appContext, NuruDatabase::class.java, NuruDatabase.NAME)
            .build()
    }

    override val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(appContext.settingsDataStore)
    }

    override val libraryRepository: LibraryRepository by lazy {
        RoomLibraryRepository(database.bookDao())
    }

    override val observeLibrary: ObserveLibraryUseCase by lazy {
        ObserveLibraryUseCase(libraryRepository)
    }

    override val nativeGateway: NativeGateway by lazy {
        NativeGatewayFactory.create()
    }

    override fun sources(): List<MangaSource> =
        listOf(MangaDexSource()) + ExtensionLoader.loadSources(appContext)
}
