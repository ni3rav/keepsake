package app.keepsake.camera.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Saves finished JPEG bytes to the device gallery under Pictures/Keepsake. */
class PhotoRepository(private val context: Context) {

    suspend fun saveJpeg(jpeg: ByteArray, takenAt: Long = System.currentTimeMillis()): Uri =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val fileName = buildFileName(takenAt)
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.DATE_TAKEN, takenAt)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/$ALBUM_NAME",
                )
                values.put(MediaStore.Images.Media.IS_PENDING, 1)
            } else {
                @Suppress("DEPRECATION")
                val albumDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    ALBUM_NAME,
                )
                if (!albumDir.exists() && !albumDir.mkdirs()) {
                    throw IOException("Could not create ${albumDir.absolutePath}")
                }
                @Suppress("DEPRECATION")
                values.put(MediaStore.Images.Media.DATA, File(albumDir, fileName).absolutePath)
            }

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val uri = resolver.insert(collection, values)
                ?: throw IOException("Could not create a MediaStore entry")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(jpeg)
                    out.flush()
                } ?: throw IOException("Could not open MediaStore output stream")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val done = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, done, null, null)
                } else {
                    val path = values.getAsString(MediaStore.Images.Media.DATA)
                    if (path != null) {
                        MediaScannerConnection.scanFile(context, arrayOf(path), arrayOf("image/jpeg"), null)
                    }
                }
            } catch (e: Exception) {
                try {
                    resolver.delete(uri, null, null)
                } catch (_: Exception) {
                    // Best-effort cleanup of the pending MediaStore entry.
                }
                throw e
            }
            uri
        }

    companion object {
        const val ALBUM_NAME = "Keepsake"

        fun buildFileName(takenAt: Long): String {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(takenAt))
            return "Keepsake_$stamp.jpg"
        }
    }
}
