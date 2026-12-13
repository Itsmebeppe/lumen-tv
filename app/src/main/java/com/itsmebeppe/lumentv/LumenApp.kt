package com.itsmebeppe.lumentv

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.itsmebeppe.lumentv.core.network.NetworkModule
import com.itsmebeppe.lumentv.data.local.LibraryStore
import com.itsmebeppe.lumentv.data.prefs.SettingsStore
import com.itsmebeppe.lumentv.data.repository.VideoRepository
import com.itsmebeppe.lumentv.data.source.catalog.CatalogSource
import com.itsmebeppe.lumentv.data.source.peertube.PeerTubeSource
import okio.Path.Companion.toOkioPath

class LumenApp : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    /** Miniatures : cache mémoire (20 % de la RAM) + disque (150 Mo), réseau via le même OkHttp. */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.okHttp })) }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.20).build() }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("thumbnails").toOkioPath())
                    .maxSizeBytes(150L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()
}

/** Injection de dépendances manuelle : un seul endroit pour créer et partager les objets. */
class AppContainer(val context: Context) {
    val json = NetworkModule.json
    val okHttp = NetworkModule.okHttp(context)
    val settings = SettingsStore(context)
    val library = LibraryStore(context, json)

    private val peerTube = PeerTubeSource(okHttp, json) { settings.current().peertubeInstance }
    private val catalog = CatalogSource(context, okHttp, json) { settings.current().catalogUrl }

    /** Pour ajouter une source : l'implémenter (VideoSource) puis l'ajouter à cette liste. */
    val videos = VideoRepository(listOf(catalog, peerTube))
}
