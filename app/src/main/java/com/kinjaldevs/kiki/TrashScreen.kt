package com.kinjaldevs.kiki

import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import com.kinjaldevs.kiki.core.media.MediaItem
import com.kinjaldevs.kiki.core.media.TrashRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TrashScreen(
    context: Context,
    imageLoader: ImageLoader,
    refreshKey: Int,
    onRestore: (MediaItem) -> Unit,
    onOpenMedia: (MediaItem) -> Unit
) {
    var trashedMedia by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(refreshKey) {
        loading = true
        trashedMedia = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            withContext(Dispatchers.IO) {
                TrashRepository(context.contentResolver).getTrashedMedia()
            }
        } else emptyList()
        loading = false
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
        Text("Trash", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        Spacer(Modifier.height(5.dp))
        Text(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) "Items moved to Android's system trash"
            else "System trash is available on Android 11 and newer",
            color = Color(0xFF929292),
            fontSize = 12.sp
        )
        Spacer(Modifier.height(18.dp))
        when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.R -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("This Android version does not support the system trash API.", color = Color(0xFF929292))
                }
            }
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFFC6A7FF))
            }
            trashedMedia.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Your trash is empty.", color = Color(0xFF929292))
            }
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                lazyItems(trashedMedia, key = { "${it.kind}-${it.id}" }) { item ->
                    Surface(color = Color(0xFF171717), shape = RoundedCornerShape(18.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = item.uri,
                                imageLoader = imageLoader,
                                contentDescription = item.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(item.displayName, color = Color.White, fontWeight = FontWeight.Medium, maxLines = 1)
                                Text(item.bucketName ?: "Device media", color = Color(0xFF929292), fontSize = 11.sp)
                                TextButton(onClick = { onOpenMedia(item) }, contentPadding = PaddingValues(0.dp)) {
                                    Text("Preview", color = Color(0xFFC6A7FF), fontSize = 11.sp)
                                }
                            }
                            TextButton(onClick = { onRestore(item) }) {
                                Text("Restore", color = Color(0xFFC6A7FF))
                            }
                        }
                    }
                }
            }
        }
    }
}
