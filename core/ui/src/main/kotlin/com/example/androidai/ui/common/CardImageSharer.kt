package com.example.androidai.ui.common

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.androidai.common.CoroutineDispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class ShareImageRequest(
    val bitmap: Bitmap,
    val subdirectory: String,
    val filePrefix: String,
    val chooserTitle: String,
)

@Singleton
class CardImageSharer @Inject constructor(
    private val dispatchers: CoroutineDispatchers,
) {
    suspend fun share(
        context: Context,
        request: ShareImageRequest,
    ) {
        val uri = saveBitmapToCache(
            context = context,
            bitmap = request.bitmap,
            subdirectory = request.subdirectory,
            filePrefix = request.filePrefix,
        )
        launchShareSheet(
            context = context,
            imageUri = uri,
            chooserTitle = request.chooserTitle,
        )
    }

    suspend fun saveBitmapToCache(
        context: Context,
        bitmap: Bitmap,
        subdirectory: String = DEFAULT_SUBDIRECTORY,
        filePrefix: String = DEFAULT_FILE_PREFIX,
    ): Uri = withContext(dispatchers.io) {
        val directory = File(context.cacheDir, subdirectory)
        if (!directory.exists() && !directory.mkdirs()) {
            error("Failed to create the share image cache directory.")
        }
        val file = File(directory, "$filePrefix${System.currentTimeMillis()}$FILE_EXTENSION")
        FileOutputStream(file).use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)) {
                error("Failed to encode the share image.")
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
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private companion object {
        const val DEFAULT_SUBDIRECTORY = "shared-cards"
        const val DEFAULT_FILE_PREFIX = "card_"
        const val FILE_EXTENSION = ".png"
        const val PNG_QUALITY = 100
        const val FILE_PROVIDER_AUTHORITY_SUFFIX = ".fileprovider"
        const val IMAGE_MIME_TYPE = "image/png"
    }
}
