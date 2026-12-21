package com.kinjaldevs.kiki.core.media

import android.content.ContentResolver
import android.content.ContentUris
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads items in Android's system-managed trash. Available from Android 11. */
class TrashRepository(private val resolver: ContentResolver) {
    suspend fun getTrashedMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return@withContext emptyList()
        (query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaKind.IMAGE) +
            query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, MediaKind.VIDEO))
            .sortedByDescending { it.dateTakenMillis }
    }

    private fun query(collection: android.net.Uri, kind: MediaKind): List<MediaItem> {
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.DATE_ADDED)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            add(MediaStore.MediaColumns.DATE_TAKEN)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.WIDTH)
            add(MediaStore.MediaColumns.HEIGHT)
            add("bucket_id")
            add("bucket_display_name")
            if (kind == MediaKind.VIDEO) add(MediaStore.Video.VideoColumns.DURATION)
        }.toTypedArray()
        val args = Bundle().apply {
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_ONLY)
        }
        val result = mutableListOf<MediaItem>()
        try {
            resolver.query(collection, projection, args, null)?.use { cursor ->
                val idIndex = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                val nameIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeIndex = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val addedIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
                val takenIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
                val sizeIndex = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val widthIndex = cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH)
                val heightIndex = cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
                val bucketIdIndex = cursor.getColumnIndex("bucket_id")
                val bucketNameIndex = cursor.getColumnIndex("bucket_display_name")
                val durationIndex = cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIndex)
                    val added = cursor.longOrZero(addedIndex) * 1_000L
                    result += MediaItem(
                        id = id,
                        uri = ContentUris.withAppendedId(collection, id),
                        kind = kind,
                        displayName = cursor.stringOrEmpty(nameIndex),
                        mimeType = cursor.stringOrNull(mimeIndex),
                        dateTakenMillis = cursor.longOrZero(takenIndex).takeIf { it > 0L } ?: added,
                        dateAddedMillis = added,
                        sizeBytes = cursor.longOrZero(sizeIndex),
                        width = cursor.intOrZero(widthIndex),
                        height = cursor.intOrZero(heightIndex),
                        bucketId = cursor.stringOrNull(bucketIdIndex),
                        bucketName = cursor.stringOrNull(bucketNameIndex),
                        durationMillis = if (kind == MediaKind.VIDEO) cursor.longOrZero(durationIndex) else null
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        }
        return result
    }

    private fun android.database.Cursor.longOrZero(index: Int): Long =
        if (index >= 0 && !isNull(index)) getLong(index) else 0L

    private fun android.database.Cursor.intOrZero(index: Int): Int =
        if (index >= 0 && !isNull(index)) getInt(index) else 0

    private fun android.database.Cursor.stringOrNull(index: Int): String? =
        if (index >= 0 && !isNull(index)) getString(index) else null

    private fun android.database.Cursor.stringOrEmpty(index: Int): String =
        stringOrNull(index).orEmpty()
}
