package com.cinedrive.tv

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.cinedrive.tv.data.db.CineDriveDatabase
import com.cinedrive.tv.data.db.MediaDao
import com.cinedrive.tv.data.drive.GoogleAuthManager
import com.cinedrive.tv.data.drive.GoogleDriveApi
import com.cinedrive.tv.data.prefs.AppSettingsStore
import com.cinedrive.tv.data.scanner.LibraryScanner
import com.cinedrive.tv.data.server.PairingHttpServer
import com.cinedrive.tv.data.tmdb.TmdbApi

class CineDriveApp : Application(), ImageLoaderFactory {

    lateinit var settingsStore: AppSettingsStore
        private set
    lateinit var database: CineDriveDatabase
        private set
    val mediaDao: MediaDao get() = database.mediaDao()

    lateinit var authManager: GoogleAuthManager
        private set
    lateinit var driveApi: GoogleDriveApi
        private set
    lateinit var tmdbApi: TmdbApi
        private set
    lateinit var libraryScanner: LibraryScanner
        private set
    lateinit var pairingServer: PairingHttpServer
        private set

    override fun onCreate() {
        super.onCreate()
        settingsStore = AppSettingsStore(this)
        database = CineDriveDatabase.getInstance(this)
        authManager = GoogleAuthManager(settingsStore)
        driveApi = GoogleDriveApi(authManager)
        tmdbApi = TmdbApi()
        libraryScanner = LibraryScanner(driveApi, tmdbApi, mediaDao, settingsStore)
        pairingServer = PairingHttpServer(authManager, settingsStore, libraryScanner)
    }

    override fun newImageLoader(): ImageLoader {
        // Uses driveApi.apiClient so both public TMDB URLs and authenticated Drive thumbnails load cleanly
        return ImageLoader.Builder(this)
            .okHttpClient { driveApi.apiClient }
            .crossfade(true)
            .build()
    }
}
