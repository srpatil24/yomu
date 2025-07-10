package com.example.yomu.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.example.yomu.R
import com.example.yomu.data.entities.Novel
import java.io.File
import java.io.FileOutputStream

object SourceIconUtil {

    private fun getDomainFromUrl(url: String): String {
        val host = try {
            Uri.parse(url).host ?: ""
        } catch (e: Exception) {
            ""
        }
        return if (host.startsWith("www.")) host.substring(4) else host
    }

    private fun getIconFile(context: Context, domain: String): File {
        val dir = File(context.filesDir, "icons").apply { mkdirs() }
        return File(dir, "$domain.png")
    }

    /**
     * Loads the source icon into [imageView]. If the icon has been cached before it will be
     * loaded from disk. Otherwise it is downloaded once and persisted for future offline use.
     */
    fun loadSourceIcon(imageView: ImageView, novel: Novel) {
        val context = imageView.context
        val domain = getDomainFromUrl(novel.url)
        if (domain.isEmpty()) {
            Glide.with(context)
                .load(R.drawable.placeholder_source_icon)
                .into(imageView)
            return
        }

        val iconFile = getIconFile(context, domain)
        if (iconFile.exists()) {
            // Fast path – local file available
            Glide.with(context)
                .load(iconFile)
                .placeholder(R.drawable.placeholder_source_icon)
                .error(R.drawable.placeholder_source_icon)
                .into(imageView)
            return
        }

        // Remote fetch + persist
        val remoteUrl = "https://www.google.com/s2/favicons?sz=64&domain=$domain"
        Glide.with(context)
            .load(remoteUrl)
            .placeholder(R.drawable.placeholder_source_icon)
            .error(R.drawable.placeholder_source_icon)
            .listener(object : RequestListener<Drawable> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<Drawable>,
                    isFirstResource: Boolean
                ): Boolean {
                    // Keep placeholder; don't consume event so Glide still sets error drawable
                    return false
                }

                override fun onResourceReady(
                    resource: Drawable,
                    model: Any,
                    target: Target<Drawable>,
                    dataSource: DataSource,
                    isFirstResource: Boolean
                ): Boolean {
                    // Persist bitmap for offline usage
                    try {
                        val bitmap: Bitmap? = when (resource) {
                            is BitmapDrawable -> resource.bitmap
                            else -> null
                        }
                        if (bitmap != null) {
                            FileOutputStream(iconFile).use { out ->
                                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                            }
                        }
                    } catch (_: Exception) {
                    }
                    return false // allow Glide to continue setting the imageView
                }
            })
            .into(imageView)
    }
} 