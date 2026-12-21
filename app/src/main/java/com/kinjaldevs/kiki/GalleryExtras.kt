package com.kinjaldevs.kiki

import android.content.Context
import android.content.Intent
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import com.kinjaldevs.kiki.core.media.MediaItem
import com.kinjaldevs.kiki.core.media.MediaKind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ExtraWhite = Color(0xFFF5F5F5)
private val ExtraMuted = Color(0xFF929292)
private val ExtraAccent = Color(0xFFC6A7FF)
private val ExtraPanel = Color(0xFF171717)

private fun favoriteKey(item: MediaItem): String = "${item.kind.name.lowercase()}_${item.id}"

private fun readFavorites(context: Context): Set<String> =
    context.getSharedPreferences("kiki_gallery", Context.MODE_PRIVATE)
        .getStringSet("favorite_media", emptySet())?.toSet() ?: emptySet()

private fun writeFavorite(context: Context, item: MediaItem, favorite: Boolean) {
    val prefs = context.getSharedPreferences("kiki_gallery", Context.MODE_PRIVATE)
    val updated = readFavorites(context).toMutableSet()
    if (favorite) updated.add(favoriteKey(item)) else updated.remove(favoriteKey(item))
    prefs.edit().putStringSet("favorite_media", updated).apply()
}

@Composable
fun AlbumsScreen(
    media: List<MediaItem>,
    imageLoader: ImageLoader,
    onOpenMedia: (MediaItem) -> Unit
) {
    var selectedAlbum by remember { mutableStateOf<String?>(null) }
    val albums = remember(media) {
        media.groupBy { it.bucketName?.takeIf(String::isNotBlank) ?: "Other" }
            .toList().sortedByDescending { (_, items) -> items.maxOfOrNull { it.dateTakenMillis } ?: 0L }
    }
    val selectedItems = albums.firstOrNull { it.first == selectedAlbum }?.second

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selectedAlbum != null) {
                IconButton(onClick = { selectedAlbum = null }) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                }
            }
            Column {
                Text(selectedAlbum ?: "Albums", fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (selectedAlbum == null) "${albums.size} folders on this device"
                    else "${selectedItems?.size ?: 0} items",
                    color = ExtraMuted,
                    fontSize = 13.sp
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        if (selectedAlbum == null) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(albums, key = { it.first }) { (name, items) ->
                    Column(Modifier.clip(RoundedCornerShape(20.dp)).clickable { selectedAlbum = name }) {
                        AsyncImage(
                            model = items.firstOrNull()?.uri,
                            imageLoader = imageLoader,
                            contentDescription = "$name album cover",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(name, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text("${items.size} items", color = ExtraMuted, fontSize = 12.sp)
                    }
                }
            }
        } else {
            MediaGrid(media = selectedItems.orEmpty(), imageLoader = imageLoader, onOpenMedia = onOpenMedia)
        }
    }
}

@Composable
fun FavoritesScreen(
    media: List<MediaItem>,
    imageLoader: ImageLoader,
    onOpenMedia: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    var favorites by remember { mutableStateOf(readFavorites(context)) }
    val favoriteMedia = remember(media, favorites) {
        media.filter { favoriteKey(it) in favorites }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
        Text("Favorites", fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Text("${favoriteMedia.size} saved moments", color = ExtraMuted, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        if (favoriteMedia.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Tap the heart on a photo to save it here.", color = ExtraMuted)
            }
        } else {
            MediaGrid(media = favoriteMedia, imageLoader = imageLoader, onOpenMedia = onOpenMedia)
        }
    }
}

@Composable
private fun MediaGrid(
    media: List<MediaItem>,
    imageLoader: ImageLoader,
    onOpenMedia: (MediaItem) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        verticalArrangement = Arrangement.spacedBy(7.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        items(media, key = { favoriteKey(it) }) { item ->
            Box(Modifier.fillMaxWidth().aspectRatio(0.78f).clip(RoundedCornerShape(13.dp))
                .clickable { onOpenMedia(item) }) {
                AsyncImage(
                    model = item.uri,
                    imageLoader = imageLoader,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (item.kind == MediaKind.VIDEO) {
                    Surface(
                        color = Color(0x99000000),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                    ) {
                        Text("VIDEO", color = ExtraWhite, fontSize = 8.sp, modifier = Modifier.padding(4.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun MediaViewerScreen(
    item: MediaItem,
    imageLoader: ImageLoader,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onTrash: () -> Unit
) {
    val context = LocalContext.current
    var isFavorite by remember(item) { mutableStateOf(favoriteKey(item) in readFavorites(context)) }
    val player = remember(item.uri, item.kind) {
        if (item.kind == MediaKind.VIDEO) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(PlayerMediaItem.fromUri(item.uri))
                prepare()
                playWhenReady = true
            }
        } else null
    }
    DisposableEffect(player) {
        onDispose { player?.release() }
    }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Close viewer", tint = ExtraWhite)
            }
            Row {
                if (item.kind == MediaKind.IMAGE) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Edit photo", tint = ExtraWhite)
                    }
                }
                IconButton(onClick = {
                    isFavorite = !isFavorite
                    writeFavorite(context, item, isFavorite)
                }) {
                    Icon(
                        if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (isFavorite) ExtraAccent else ExtraWhite
                    )
                }
                IconButton(onClick = { shareMedia(context, item) }) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share", tint = ExtraWhite)
                }
                IconButton(onClick = onTrash) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Move to trash", tint = Color(0xFFFF8585))
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (item.kind == MediaKind.VIDEO && player != null) {
                AndroidView(
                    factory = { viewContext ->
                        PlayerView(viewContext).apply {
                            this.player = player
                            useController = true
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = item.uri,
                    imageLoader = imageLoader,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column(Modifier.fillMaxWidth().background(ExtraPanel).padding(18.dp)) {
            Text(item.displayName, color = ExtraWhite, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(5.dp))
            Text(
                SimpleDateFormat("d MMM yyyy • h:mm a", Locale.getDefault()).format(Date(item.dateTakenMillis)),
                color = ExtraMuted,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${item.width} × ${item.height}  •  ${formatBytes(item.sizeBytes)}  •  ${item.bucketName ?: "Other"}",
                color = ExtraMuted,
                fontSize = 12.sp
            )
        }
    }
}

private fun shareMedia(context: Context, item: MediaItem) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = item.mimeType ?: if (item.kind == MediaKind.VIDEO) "video/*" else "image/*"
        putExtra(Intent.EXTRA_STREAM, item.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share with"))
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}
