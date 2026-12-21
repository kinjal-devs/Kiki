package com.kinjaldevs.kiki

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.app.Activity
import android.provider.MediaStore
import android.widget.Toast
import com.kinjaldevs.kiki.core.media.MediaItem
import com.kinjaldevs.kiki.core.media.MediaKind
import com.kinjaldevs.kiki.core.media.MediaStoreRepository
import com.kinjaldevs.kiki.core.media.TrashRepository
import com.kinjaldevs.kiki.core.vault.VaultStorage
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.IntentSenderRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Black = Color(0xFF000000)
private val Panel = Color(0xFF171717)
private val Tile = Color(0xFF202020)
private val White = Color(0xFFF5F5F5)
private val Muted = Color(0xFF929292)
private val Accent = Color(0xFFC6A7FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        setContent { KikiApp() }
    }
}

@Composable
private fun KikiApp() {
    var tab by remember { mutableIntStateOf(0) }
    var photos by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var hasPermission by remember { mutableStateOf(false) }
    var selectedMedia by remember { mutableStateOf<MediaItem?>(null) }
    var editingMedia by remember { mutableStateOf<MediaItem?>(null) }
    var trashRefreshKey by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components { add(VideoFrameDecoder.Factory()) }
            .build()
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        hasPermission = hasAnyMediaPermission(context)
    }
    val trashLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                photos = loadPhotos(context)
                trashRefreshKey += 1
            }
        }
    }
    val onTrashAction: (MediaItem, Boolean) -> Unit = { media, shouldTrash ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val request = MediaStore.createTrashRequest(context.contentResolver, listOf(media.uri), shouldTrash)
            trashLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
        } else {
            Toast.makeText(context, "System trash requires Android 11 or newer.", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        hasPermission = hasAnyMediaPermission(context)
    }
    LaunchedEffect(hasPermission) {
        if (hasPermission) photos = loadPhotos(context)
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Accent, background = Black, surface = Panel,
        onBackground = White, onSurface = White
    )) {
        Surface(Modifier.fillMaxSize(), color = Black) {
            if (editingMedia != null) {
                PhotoEditorScreen(
                    item = editingMedia!!,
                    onClose = { selectedMedia = editingMedia; editingMedia = null },
                    onSaved = { selectedMedia = editingMedia; editingMedia = null }
                )
            } else if (selectedMedia != null) {
                MediaViewerScreen(
                    item = selectedMedia!!,
                    imageLoader = imageLoader,
                    onClose = { selectedMedia = null },
                    onEdit = { editingMedia = selectedMedia; selectedMedia = null },
                    onTrash = { onTrashAction(selectedMedia!!, true); selectedMedia = null }
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) {
                        when (tab) {
                            0 -> GalleryScreen(
                                photos = photos,
                                imageLoader = imageLoader,
                                hasPermission = hasPermission,
                                onRequestPermission = { launcher.launch(mediaPermissions()) },
                                onCalendar = { tab = 3 },
                                onSettings = { tab = 6 },
                                onOpenMedia = { selectedMedia = it }
                            )
                            1 -> AlbumsScreen(photos, imageLoader) { selectedMedia = it }
                            2 -> FavoritesScreen(photos, imageLoader) { selectedMedia = it }
                            3 -> CalendarScreen(photos, imageLoader)
                            4 -> TrashScreen(context, imageLoader, trashRefreshKey, { onTrashAction(it, false) }) { selectedMedia = it }
                            6 -> SettingsScreen(context, photos, hasPermission) { tab = 0 }
                            else -> VaultScreen(context)
                        }
                    }
                    FloatingNavigation(tab = tab, onTab = { tab = it })
                }
            }
        }
    }
}

private suspend fun loadPhotos(context: Context): List<MediaItem> =
    MediaStoreRepository(context.contentResolver).getAllMedia()

private fun mediaPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO
    )
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun hasAnyMediaPermission(context: Context): Boolean =
    mediaPermissions().any { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

@Composable
private fun GalleryScreen(
    photos: List<MediaItem>,
    imageLoader: ImageLoader,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onCalendar: () -> Unit,
    onSettings: () -> Unit,
    onOpenMedia: (MediaItem) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var mediaFilter by remember { mutableIntStateOf(0) }
    val visiblePhotos = remember(photos, searchQuery, mediaFilter) {
        photos.filter { item ->
            val matchesText = searchQuery.isBlank() || item.displayName.contains(searchQuery, ignoreCase = true) || item.bucketName.orEmpty().contains(searchQuery, ignoreCase = true)
            val matchesType = when (mediaFilter) { 1 -> item.kind == MediaKind.IMAGE; 2 -> item.kind == MediaKind.VIDEO; else -> true }
            matchesText && matchesType
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Gallery", fontSize = 29.sp, fontWeight = FontWeight.SemiBold, color = White)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIcon(Icons.Outlined.CalendarMonth, "Calendar", onCalendar)
                RoundIcon(Icons.Outlined.Settings, "Settings", onSettings)
            }
        }

        if (hasPermission) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                singleLine = true,
                placeholder = { Text("Search photos, videos, folders") },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Accent, unfocusedBorderColor = Color(0xFF353535), cursorColor = Accent)
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mediaFilter == 0, onClick = { mediaFilter = 0 }, label = { Text("All") })
                FilterChip(selected = mediaFilter == 1, onClick = { mediaFilter = 1 }, label = { Text("Photos") })
                FilterChip(selected = mediaFilter == 2, onClick = { mediaFilter = 2 }, label = { Text("Videos") })
            }
        }

        if (!hasPermission) {
            EmptyState(
                title = "Your gallery starts here",
                message = "Allow photo access to see your pictures, grouped by the day they were captured.",
                action = "Allow access",
                onAction = onRequestPermission
            )
        } else if (visiblePhotos.isEmpty()) {
            EmptyState("No photos yet", "Photos on this device will appear here.", null, null)
        } else {
            val sections = remember(visiblePhotos) {
                visiblePhotos.groupBy { dayLabel(it.dateTakenMillis) }.toList()
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                sections.forEach { (label, itemsForDay) ->
                    item(key = "header-$label") {
                        Text(label, color = Color(0xFFB8B8B8), fontSize = 17.sp, fontWeight = FontWeight.Medium)
                    }
                    item(key = "grid-$label") {
                        val rows = (itemsForDay.size + 3) / 4
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier.fillMaxWidth().height((rows * 142).dp),
                            userScrollEnabled = false,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            items(itemsForDay, key = { "${it.kind}-${it.id}" }) { photo ->
                                Box(
                                    Modifier.fillMaxWidth().height(133.dp)
                                        .clip(RoundedCornerShape(25.dp)).clickable { onOpenMedia(photo) }
                                ) {
                                    AsyncImage(
                                        model = photo.uri,
                                        imageLoader = imageLoader,
                                        contentDescription = if (photo.kind == MediaKind.VIDEO) "Video: ${photo.displayName}" else "Photo: ${photo.displayName}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (photo.kind == MediaKind.VIDEO) {
                                        Surface(
                                            color = Color(0x99000000),
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                        ) {
                                            Text(
                                                "▶ ${formatDuration(photo.durationMillis ?: 0L)}",
                                                color = White,
                                                fontSize = 9.sp,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDuration(durationMillis: Long): String {
    val totalSeconds = durationMillis / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%d:%02d".format(minutes, seconds)
}

private fun dayLabel(time: Long): String {
    val today = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
    val yesterday = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(System.currentTimeMillis() - 86400000L))
    val value = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(time))
    return when (value) {
        today -> "Today"
        yesterday -> "Yesterday"
        else -> SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(time))
    }
}

@Composable
private fun CalendarScreen(photos: List<MediaItem>, imageLoader: ImageLoader) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 20.dp)) {
        Text("Calendar", fontSize = 29.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("Your memories, by month", color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(26.dp))
        val months = photos.groupBy {
            SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(it.dateTakenMillis))
        }
        if (months.isEmpty()) {
            Text("Your photo calendar will appear here.", color = Muted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                months.forEach { (month, monthPhotos) ->
                    item {
                        Text(month, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            monthPhotos.take(5).forEach { photo ->
                                AsyncImage(
                                    model = photo.uri,
                                    imageLoader = imageLoader,
                                    contentDescription = "Memory from $month",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(58.dp).clip(RoundedCornerShape(16.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultScreen(context: Context) {
    val prefs = remember { context.getSharedPreferences("kiki_vault", Context.MODE_PRIVATE) }
    var passwordSet by remember { mutableStateOf(prefs.contains("password_hash")) }
    var unlocked by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val vault = remember(context) { VaultStorage(context) }
    val scope = rememberCoroutineScope()
    var vaultEntries by remember { mutableStateOf<List<VaultStorage.Entry>>(emptyList()) }
    var previewBytes by remember { mutableStateOf<ByteArray?>(null) }
    var previewTitle by remember { mutableStateOf<String?>(null) }
    var pendingExport by remember { mutableStateOf<VaultStorage.Entry?>(null) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) { vault.import(uri) }
                    vaultEntries = withContext(Dispatchers.IO) { vault.list() }
                }.onFailure { error = it.message ?: "Could not add this item to the vault." }
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val entry = pendingExport
        if (uri != null && entry != null) {
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { vault.export(entry.id, uri) } }
                    .onFailure { error = it.message ?: "Export failed." }
                pendingExport = null
            }
        } else pendingExport = null
    }

    LaunchedEffect(unlocked) {
        if (unlocked) {
            vaultEntries = withContext(Dispatchers.IO) { vault.list() }
        } else {
            previewBytes?.fill(0)
            previewBytes = null
            previewTitle = null
        }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(shape = CircleShape, color = Panel, modifier = Modifier.size(78.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = Accent, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(if (unlocked) "Private Vault" else if (passwordSet) "Welcome back" else "Create your vault",
            fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            if (unlocked) "Your private space is unlocked."
            else if (passwordSet) "Enter your password to continue."
            else "Choose a password to protect access to your private space.",
            color = Muted, fontSize = 14.sp
        )
        Spacer(Modifier.height(26.dp))

        if (unlocked) {
            error?.let {
                Text(it, color = Color(0xFFFF7777), fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { importLauncher.launch(arrayOf("image/*", "video/*")) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Black)
                ) { Text("Add media") }
                OutlinedButton(onClick = { unlocked = false; password = "" }) { Text("Lock") }
            }
            Spacer(Modifier.height(16.dp))
            Text("Encrypted on this device", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            if (vaultEntries.isEmpty()) {
                Text("Your vault is empty. Add photos or videos to create encrypted copies.", color = Muted)
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    vaultEntries.forEach { entry ->
                        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(entry.displayName, fontWeight = FontWeight.Medium, maxLines = 1)
                                Text(formatDurationOrSize(entry.sizeBytes), color = Muted, fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (entry.mimeType.startsWith("image/")) {
                                        TextButton(onClick = {
                                            scope.launch {
                                                runCatching {
                                                    val result = withContext(Dispatchers.IO) { vault.read(entry.id) }
                                                    previewTitle = result.first.displayName
                                                    previewBytes = result.second
                                                }.onFailure { error = it.message ?: "Could not open this encrypted item." }
                                            }
                                        }) { Text("View") }
                                    }
                                    TextButton(onClick = {
                                        pendingExport = entry
                                        exportLauncher.launch(entry.displayName)
                                    }) { Text("Export") }
                                    TextButton(onClick = {
                                        scope.launch {
                                            runCatching {
                                                withContext(Dispatchers.IO) { vault.delete(entry.id) }
                                                vaultEntries = withContext(Dispatchers.IO) { vault.list() }
                                            }.onFailure { error = it.message ?: "Could not delete this item." }
                                        }
                                    }) { Text("Delete", color = Color(0xFFFF8585)) }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = "Toggle password visibility")
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Accent,
                    focusedLabelColor = Accent,
                    cursorColor = Accent
                )
            )
            if (!passwordSet) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Confirm password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
            }
            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = Color(0xFFFF7777), fontSize = 13.sp)
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    when {
                        password.length < 8 -> error = "Use at least 8 characters."
                        !passwordSet && password != confirmation -> error = "The passwords do not match."
                        !passwordSet -> {
                            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
                            val hash = derivePasswordHash(password, salt)
                            prefs.edit().putString("password_salt", salt.toHex())
                                .putString("password_hash", hash.toHex()).apply()
                            passwordSet = true
                            unlocked = true
                            password = ""; confirmation = ""
                        }
                        else -> {
                            val salt = prefs.getString("password_salt", null)?.hexToBytes()
                            val expected = prefs.getString("password_hash", null)?.hexToBytes()
                            val actual = if (salt != null) derivePasswordHash(password, salt) else byteArrayOf()
                            if (expected != null && MessageDigest.isEqual(expected, actual)) {
                                unlocked = true; error = null; password = ""
                            } else error = "That password is not correct."
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF171020)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(if (passwordSet) "Unlock vault" else "Create password", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (previewBytes != null) {
        AlertDialog(
            onDismissRequest = {
                previewBytes?.fill(0)
                previewBytes = null
                previewTitle = null
            },
            title = { Text(previewTitle ?: "Private photo") },
            text = {
                VaultPreview(previewBytes!!)
            },
            confirmButton = {
                TextButton(onClick = {
                    previewBytes?.fill(0)
                    previewBytes = null
                    previewTitle = null
                }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun VaultPreview(bytes: ByteArray) {
    val bitmap = remember(bytes) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
        BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )?.asImageBitmap()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Decrypted private photo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)
        )
    } else {
        Text("This encrypted item could not be previewed.")
    }
}

private fun formatDurationOrSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

private fun derivePasswordHash(password: String, salt: ByteArray): ByteArray {
    val spec = javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt, 180_000, 256)
    return try {
        javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    } finally {
        spec.clearPassword()
    }
}

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
private fun String.hexToBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()

@Composable
private fun FloatingNavigation(tab: Int, onTab: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().background(Black).padding(top = 8.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
        Surface(
            color = Color(0xFF202020),
            shape = RoundedCornerShape(32.dp),
            modifier = Modifier.width(304.dp).height(62.dp)
        ) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                NavIcon(Icons.Outlined.Collections, "Gallery", tab == 0) { onTab(0) }
                NavIcon(Icons.Outlined.FolderOpen, "Albums", tab == 1) { onTab(1) }
                NavIcon(Icons.Outlined.FavoriteBorder, "Favorites", tab == 2) { onTab(2) }
                NavIcon(Icons.Outlined.CalendarMonth, "Calendar", tab == 3) { onTab(3) }
                NavIcon(Icons.Outlined.DeleteOutline, "Trash", tab == 4) { onTab(4) }
                NavIcon(Icons.Outlined.Lock, "Private vault", tab == 5) { onTab(5) }
            }
        }
    }
}

@Composable
private fun NavIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        Modifier.size(44.dp).clip(CircleShape)
            .background(if (selected) Color(0xFF3A3344) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) White else Color(0xFF9B9B9B), modifier = Modifier.size(25.dp))
    }
}

@Composable
private fun RoundIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(shape = CircleShape, color = Color(0xFF252525), modifier = Modifier.size(46.dp).clickable(onClick = onClick)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = Color(0xFFBDBDBD), modifier = Modifier.size(23.dp))
        }
    }
}

@Composable
private fun EmptyState(title: String, message: String, action: String?, onAction: (() -> Unit)?) {
    Column(
        Modifier.fillMaxSize().padding(30.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(9.dp))
        Text(message, color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onAction, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Black)) {
                Text(action)
            }
        }
    }
}
