package com.kinjaldevs.kiki

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinjaldevs.kiki.core.media.MediaItem
import java.util.Locale

@Composable
fun SettingsScreen(
    context: Context,
    media: List<MediaItem>,
    hasMediaAccess: Boolean,
    onBack: () -> Unit
) {
    val totalBytes = media.sumOf { it.sizeBytes }
    val appVersion = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.1.0"
    }.getOrDefault("0.1.0")

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Settings", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
        Spacer(Modifier.height(18.dp))
        SettingsSection("Appearance", Icons.Outlined.Palette) {
            SettingsLine("Theme", "AMOLED black · purple accent")
            SettingsLine("Gallery grid", "4 columns")
        }
        SettingsSection("Storage", Icons.Outlined.Storage) {
            SettingsLine("Indexed media", "${media.size} items")
            SettingsLine("Media size", formatSettingsBytes(totalBytes))
            SettingsLine("Storage mode", "Local device storage")
        }
        SettingsSection("Privacy", Icons.Outlined.Lock) {
            SettingsLine("Cloud sync", "Off · no account required")
            SettingsLine("Vault", "Encrypted copies stay in app-private storage")
            SettingsLine("Backup", "App backup disabled")
            Text(
                "Vault password verification and the Android Keystore encryption key are separate. Removing app data or uninstalling Kiki permanently removes the vault key and contents.",
                color = Color(0xFF929292),
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
        SettingsSection("Permissions", Icons.Outlined.FolderOpen) {
            SettingsLine("Photo and video access", if (hasMediaAccess) "Granted (may be partial)" else "Not granted")
            Button(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC6A7FF), contentColor = Color.Black)
            ) { Text("Manage app permissions") }
        }
        SettingsSection("About Kiki", Icons.Outlined.Palette) {
            SettingsLine("Version", appVersion)
            Text("Kiki is a local-first Android gallery. Your media stays on your device unless you explicitly share or export it.", color = Color(0xFF929292), fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(color = Color(0xFF171717), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = Color(0xFFC6A7FF), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
private fun SettingsLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color(0xFFB0B0B0), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 12.sp)
    }
}

private fun formatSettingsBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    else -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
}
