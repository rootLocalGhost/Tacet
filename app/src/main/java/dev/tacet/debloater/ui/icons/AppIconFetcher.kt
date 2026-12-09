package dev.tacet.debloater.ui.icons

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight immutable model passed to Coil AsyncImage so ViewModels never hold Bitmaps/Drawables.
 */
data class AppIcon(val packageName: String)

class AppIconFetcher(
    private val data: AppIcon,
    private val options: Options,
) : Fetcher {

    override suspend fun fetch(): FetchResult = withContext(Dispatchers.IO) {
        val pm = options.context.packageManager
        val drawable = runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(
                    data.packageName,
                    PackageManager.ApplicationInfoFlags.of(PackageManager.MATCH_UNINSTALLED_PACKAGES.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(data.packageName, PackageManager.MATCH_UNINSTALLED_PACKAGES)
            }
            info.loadIcon(pm)
        }.getOrElse {
            pm.defaultActivityIcon
        }

        // Pre-rasterize AdaptiveIconDrawable / vector icons off the main thread so 120Hz LazyColumn
        // scrolling uploads cached bitmaps cleanly with zero UI-thread vector tessellation.
        val targetPx = (48f * options.context.resources.displayMetrics.density)
            .toInt()
            .coerceIn(96, 144)
        val bitmap = drawable.toBitmap(
            width = targetPx,
            height = targetPx,
            config = Bitmap.Config.ARGB_8888,
        )

        ImageFetchResult(
            image = bitmap.asImage(),
            isSampled = true,
            dataSource = DataSource.MEMORY,
        )
    }

    class Factory : Fetcher.Factory<AppIcon> {
        override fun create(
            data: AppIcon,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = AppIconFetcher(data, options)
    }
}

class AppIconKeyer : Keyer<AppIcon> {
    override fun key(data: AppIcon, options: Options): String = "app_icon:${data.packageName}"
}
