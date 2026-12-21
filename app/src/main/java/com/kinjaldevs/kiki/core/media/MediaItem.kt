package com.kinjaldevs.kiki.core.media

import android.net.Uri

enum class MediaKind { IMAGE, VIDEO }

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val kind: MediaKind,
    val displayName: String,
    val mimeType: String?,
    val dateTakenMillis: Long,
    val dateAddedMillis: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val bucketId: String?,
    val bucketName: String?,
    val durationMillis: Long? = null
)

data class MediaAlbum(
    val id: String,
    val name: String,
    val coverUri: Uri,
    val itemCount: Int,
    val latestDateMillis: Long,
    val imageCount: Int,
    val videoCount: Int
)
