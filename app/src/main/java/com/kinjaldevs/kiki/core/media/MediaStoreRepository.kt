package com.kinjaldevs.kiki.core.media

import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the device's shared media library through Android MediaStore.
 *
 * This repository never copies media into the app. Returned content URIs point
 * to the original device items and remain subject to Android's media permissions.
 */
class MediaStoreRepository(
    private val contentResolver: ContentResolver
) {
    suspend fun getAllMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
        (queryImages() + queryVideos()).sortedByDescending { it.dateTakenMillis }
    }

    suspend fun getAlbums(): List<MediaAlbum> = withContext(Dispatchers.IO) {
        val media = queryImages() + queryVideos()
        media.groupBy { item ->
            item.bucketId ?: item.bucketName ?: "unknown"
        }.mapNotNull { (id, items) ->
            val cover = items.maxByOrNull { it.dateTakenMillis } ?: return@mapNotNull null
            MediaAlbum(
                id = id,
                name = cover.bucketName?.takeIf { it.isNotBlank() } ?: "Other",
                coverUri = cover.uri,
                itemCount = items.size,
                latestDateMillis = items.maxOf { it.dateTakenMillis },
                imageCount = items.count { it.kind == MediaKind.IMAGE },
                videoCount = items.count { it.kind == MediaKind.VIDEO }
            )
        }.sortedByDescending { it.latestDateMillis }
    }

    private fun queryImages(): List<MediaItem> {
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = buildList {
            add(MediaStore.Images.Media._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.DATE_ADDED)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(MediaStore.Images.ImageColumns.DATE_TAKEN)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.WIDTH)
            add(MediaStore.MediaColumns.HEIGHT)
            add("bucket_id")
            add("bucket_display_name")
        }.toTypedArray()
        return query(collection, projection, MediaKind.IMAGE)
    }

    private fun queryVideos(): List<MediaItem> {
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.DATE_ADDED)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(MediaStore.MediaColumns.DATE_TAKEN)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.WIDTH)
            add(MediaStore.MediaColumns.HEIGHT)
            add(MediaStore.Video.VideoColumns.DURATION)
            add("bucket_id")
            add("bucket_display_name")
        }.toTypedArray()
        return query(collection, projection, MediaKind.VIDEO)
    }

    private fun query(
        collection: android.net.Uri,
        projection: Array<String>,
        kind: MediaKind
    ): List<MediaItem> {
        val result = mutableListOf<MediaItem>()
        val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC"

        try {
            contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
            val idIndex = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
            val nameIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
            val mimeIndex = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
            val addedIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
            val modifiedIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
            val takenIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
            val sizeIndex = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
            val widthIndex = cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH)
            val heightIndex = cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
            val bucketIdIndex = cursor.getColumnIndex("bucket_id")
            val bucketNameIndex = cursor.getColumnIndex("bucket_display_name")
            val durationIndex = cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.longOrZero(idIndex)
                val dateAdded = cursor.longOrZero(addedIndex) * 1_000L
                val dateTaken = cursor.longOrZero(takenIndex).takeIf { it > 0L } ?: dateAdded
                val uri = ContentUris.withAppendedId(collection, id)

                result += MediaItem(
                    id = id,
                    uri = uri,
                    kind = kind,
                    displayName = cursor.stringOrEmpty(nameIndex),
                    mimeType = cursor.stringOrNull(mimeIndex),
                    dateTakenMillis = dateTaken,
                    dateAddedMillis = dateAdded,
                    sizeBytes = cursor.longOrZero(sizeIndex),
                    width = cursor.intOrZero(widthIndex),
                    height = cursor.intOrZero(heightIndex),
                    bucketId = cursor.stringOrNull(bucketIdIndex),
                    bucketName = cursor.stringOrNull(bucketNameIndex),
                    durationMillis = if (kind == MediaKind.VIDEO && durationIndex >= 0)
                        cursor.getLong(durationIndex) else null
                )
            }
            }
        } catch (_: SecurityException) {
            // Android 13+ can grant image and video access independently.
            // Keep the permitted media types available when the other type is denied.
            return emptyList()
        }
        return result
    }

    private fun Cursor.longOrZero(index: Int): Long =
        if (index >= 0 && !isNull(index)) getLong(index) else 0L

    private fun Cursor.intOrZero(index: Int): Int =
        if (index >= 0 && !isNull(index)) getInt(index) else 0

    private fun Cursor.stringOrNull(index: Int): String? =
        if (index >= 0 && !isNull(index)) getString(index) else null

    private fun Cursor.stringOrEmpty(index: Int): String =
        stringOrNull(index).orEmpty()
}
