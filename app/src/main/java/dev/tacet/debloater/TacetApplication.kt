package com.rootlocalghost.tacet

import android.app.Application
import android.content.Context
import android.os.Build
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.crossfade
import dagger.hilt.android.HiltAndroidApp
import com.rootlocalghost.tacet.ui.icons.AppIconFetcher
import com.rootlocalghost.tacet.ui.icons.AppIconKeyer
import org.lsposed.hiddenapibypass.HiddenApiBypass

@HiltAndroidApp
class TacetApplication : Application(), SingletonImageLoader.Factory {

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { HiddenApiBypass.addHiddenApiExemptions("") }
        }
    }

    override fun newImageLoader(context: Context): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .components {
                add(AppIconKeyer())
                add(AppIconFetcher.Factory())
            }
            .crossfade(false)
            .build()
    }
}
