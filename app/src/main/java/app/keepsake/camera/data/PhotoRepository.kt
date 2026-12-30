package app.keepsake.camera.data

import android.content.ContentUris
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

data class KeepsakePhoto(
    val uri: Uri,
    val displayName: String,
    val takenAtMs: Long,
)

/**
 * Manages saving, reading, listing, and deleting photos under DCIM/Keepsake so photos stay
 * safely accessible even if app data/cache is cleared. Also lists legacy Pictures/Keepsake photos.
 */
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
                    "${Environment.DIRECTORY_DCIM}/$ALBUM_NAME",
                )
                values.put(MediaStore.Images.Media.IS_PENDING, 1)
            } else {
                @Suppress("DEPRECATION")
                val albumDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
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

    suspend fun readBytes(uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("Could not read selected photo")
    }

    suspend fun listPhotos(): List<KeepsakePhoto> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
        )
        val selection: String
        val selectionArgs: Array<String>
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? OR ${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
            selectionArgs = arrayOf(
                "${Environment.DIRECTORY_DCIM}/$ALBUM_NAME%",
                "${Environment.DIRECTORY_PICTURES}/$ALBUM_NAME%",
            )
        } else {
            @Suppress("DEPRECATION")
            selection = "${MediaStore.Images.Media.DATA} LIKE ? OR ${MediaStore.Images.Media.DATA} LIKE ?"
            selectionArgs = arrayOf(
                "%/${Environment.DIRECTORY_DCIM}/$ALBUM_NAME/%",
                "%/${Environment.DIRECTORY_PICTURES}/$ALBUM_NAME/%",
            )
        }
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        val results = mutableListOf<KeepsakePhoto>()
        resolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val takenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol) ?: "Keepsake"
                val taken = cursor.getLong(takenCol).takeIf { it > 0L }
                    ?: (cursor.getLong(addedCol) * 1000L)
                val uri = ContentUris.withAppendedId(collection, id)
                results += KeepsakePhoto(uri = uri, displayName = name, takenAtMs = taken)
            }
        }
        results
    }

    suspend fun deletePhoto(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        context.contentResolver.delete(uri, null, null) > 0
    }

    companion object {
        const val ALBUM_NAME = "Keepsake"
        const val SAVE_FOLDER_LABEL = "DCIM/Keepsake"

        fun buildFileName(takenAt: Long): String {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(takenAt))
            return "Keepsake_$stamp.jpg"
        }
    }
}
