package com.example.androidai.ui.roast

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.androidai.domain.common.CoroutineDispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoastCardSharer @Inject constructor(
    private val dispatchers: CoroutineDispatchers,
) {
    suspend fun saveBitmapToCache(
        context: Context,
        bitmap: Bitmap,
    ): Uri = withContext(dispatchers.io) {
        val dir = File(context.cacheDir, CACHE_SUBDIR).apply { mkdirs() }
        val file = File(dir, "$FILE_PREFIX${System.currentTimeMillis()}$FILE_EXTENSION")
        FileOutputStream(file).use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, stream)) {
                error("Failed to compress roast card bitmap.")
            }
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}$FILE_PROVIDER_AUTHORITY_SUFFIX",
            file,
        )
    }

    fun launchShareSheet(
        context: Context,
        imageUri: Uri,
        chooserTitle: String,
    ) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = IMAGE_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }

    private companion object {
        const val CACHE_SUBDIR = "roasts"
        const val FILE_PREFIX = "roast_card_"
        const val FILE_EXTENSION = ".png"
        const val PNG_QUALITY = 100
        const val FILE_PROVIDER_AUTHORITY_SUFFIX = ".fileprovider"
        const val IMAGE_MIME_TYPE = "image/png"
    }
}
