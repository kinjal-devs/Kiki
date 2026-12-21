package com.kinjaldevs.kiki

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix as NativeColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix as NativeMatrix
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinjaldevs.kiki.core.media.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class PhotoEdits(
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val warmth: Float = 0f,
    val crop: Float = 1f,
    val rotation: Float = 0f
)

@Composable
fun PhotoEditorScreen(
    item: MediaItem,
    onClose: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember(item.uri) { mutableStateOf<Bitmap?>(null) }
    var loadingError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var edits by remember { mutableStateOf(PhotoEdits()) }
    var undoStack by remember { mutableStateOf<List<PhotoEdits>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<PhotoEdits>>(emptyList()) }

    fun applyEdit(next: PhotoEdits) {
        undoStack = (undoStack + edits).takeLast(40)
        redoStack = emptyList()
        edits = next
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        val bitmap = source
        if (uri != null && bitmap != null) {
            scope.launch {
                saving = true
                runCatching {
                    withContext(Dispatchers.IO) {
                        val output = renderPhoto(bitmap, edits)
                        try {
                            context.contentResolver.openOutputStream(uri, "w")?.use {
                                check(output.compress(Bitmap.CompressFormat.JPEG, 95, it)) {
                                    "Could not encode the edited photo."
                                }
                            } ?: error("Could not open the selected save location.")
                        } finally {
                            output.recycle()
                        }
                    }
                }.onSuccess { onSaved() }
                    .onFailure { loadingError = it.message ?: "Could not save the edited photo." }
                saving = false
            }
        }
    }

    LaunchedEffect(item.uri) {
        loadingError = null
        source = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(item.uri)?.use { input ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                input.mark(16)
                BitmapFactory.decodeStream(input, null, bounds)
                val sample = calculateSampleSize(bounds.outWidth, bounds.outHeight, 4096)
                context.contentResolver.openInputStream(item.uri)?.use { second ->
                    BitmapFactory.decodeStream(second, null, BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    })
                }
            }
        }
        if (source == null) loadingError = "This photo could not be opened."
    }

    DisposableEffect(source) {
        onDispose { source?.recycle() }
    }

    val matrixValues = remember(edits) { colorMatrixValues(edits) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFC6A7FF), background = Color.Black, surface = Color(0xFF171717))) {
        Column(Modifier.fillMaxSize().background(Color.Black)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose, enabled = !saving) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Close editor", tint = Color.White)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Edit photo", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text("Changes are saved as a new copy", fontSize = 10.sp, color = Color(0xFF999999))
                }
                IconButton(
                    onClick = { saveLauncher.launch(item.displayName.substringBeforeLast('.', item.displayName) + "_edited.jpg") },
                    enabled = source != null && !saving
                ) {
                    if (saving) CircularProgressIndicator(Modifier.size(20.dp), color = Color(0xFFC6A7FF), strokeWidth = 2.dp)
                    else Icon(Icons.Outlined.Check, contentDescription = "Save edited copy", tint = Color(0xFFC6A7FF))
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                when {
                    source != null -> Image(
                        bitmap = source!!.asImageBitmap(),
                        contentDescription = "Photo editing preview",
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.colorMatrix(ColorMatrix(matrixValues)),
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            rotationZ = edits.rotation
                            scaleX = edits.crop
                            scaleY = edits.crop
                        }
                    )
                    loadingError != null -> Text(loadingError!!, color = Color(0xFFFF8A8A))
                    else -> CircularProgressIndicator(color = Color(0xFFC6A7FF))
                }
            }

            Column(
                Modifier.fillMaxWidth().heightIn(max = 330.dp)
                    .background(Color(0xFF171717), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Adjust", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Row {
                        IconButton(onClick = {
                            if (undoStack.isNotEmpty()) {
                                redoStack = redoStack + edits
                                edits = undoStack.last()
                                undoStack = undoStack.dropLast(1)
                            }
                        }, enabled = undoStack.isNotEmpty()) {
                            Icon(Icons.Outlined.Undo, contentDescription = "Undo", tint = if (undoStack.isNotEmpty()) Color.White else Color.Gray)
                        }
                        IconButton(onClick = {
                            if (redoStack.isNotEmpty()) {
                                undoStack = undoStack + edits
                                edits = redoStack.last()
                                redoStack = redoStack.dropLast(1)
                            }
                        }, enabled = redoStack.isNotEmpty()) {
                            Icon(Icons.Outlined.Redo, contentDescription = "Redo", tint = if (redoStack.isNotEmpty()) Color.White else Color.Gray)
                        }
                    }
                }
                EditorSlider("Brightness", edits.brightness, -1f..1f, { applyEdit(edits.copy(brightness = it)) }, "%.2f")
                EditorSlider("Contrast", edits.contrast, 0.5f..2f, { applyEdit(edits.copy(contrast = it)) }, "%.2f")
                EditorSlider("Saturation", edits.saturation, 0f..2f, { applyEdit(edits.copy(saturation = it)) }, "%.2f")
                EditorSlider("Warmth", edits.warmth, -1f..1f, { applyEdit(edits.copy(warmth = it)) }, "%.2f")
                EditorSlider("Crop", edits.crop, 0.6f..1f, { applyEdit(edits.copy(crop = it)) }, "%.0f%%", 100f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { applyEdit(edits.copy(rotation = (edits.rotation + 90f) % 360f)) }) {
                        Icon(Icons.Outlined.RotateRight, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Rotate")
                    }
                    TextButton(onClick = { applyEdit(PhotoEdits()) }) { Text("Reset") }
                    Text("JPEG · high quality", color = Color(0xFF999999), fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun EditorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    format: String,
    multiplier: Float = 1f
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color(0xFFEAEAEA), fontSize = 12.sp)
            Text(String.format(Locale.getDefault(), format, value * multiplier), color = Color(0xFFBFA7F6), fontSize = 11.sp)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

private fun calculateSampleSize(width: Int, height: Int, maxDimension: Int): Int {
    var sample = 1
    while (width / sample > maxDimension || height / sample > maxDimension) sample *= 2
    return sample
}

private fun colorMatrixValues(edits: PhotoEdits): FloatArray {
    val saturation = edits.saturation
    val contrast = edits.contrast
    val inverse = 1f - saturation
    val r = 0.213f * inverse
    val g = 0.715f * inverse
    val b = 0.072f * inverse
    val offset = edits.brightness * 255f + (1f - contrast) * 127.5f
    return floatArrayOf(
        (r + saturation) * contrast, g * contrast, b * contrast, 0f, offset + edits.warmth * 30f,
        r * contrast, (g + saturation) * contrast, b * contrast, 0f, offset + edits.warmth * 5f,
        r * contrast, g * contrast, (b + saturation) * contrast, 0f, offset - edits.warmth * 30f,
        0f, 0f, 0f, 1f, 0f
    )
}

private fun renderPhoto(source: Bitmap, edits: PhotoEdits): Bitmap {
    val values = colorMatrixValues(edits)
    val colorMatrix = NativeColorMatrix(values)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(colorMatrix)
    }
    val adjusted = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    Canvas(adjusted).drawBitmap(source, 0f, 0f, paint)

    val cropWidth = (adjusted.width * edits.crop).toInt().coerceAtLeast(1)
    val cropHeight = (adjusted.height * edits.crop).toInt().coerceAtLeast(1)
    val left = (adjusted.width - cropWidth) / 2
    val top = (adjusted.height - cropHeight) / 2
    val cropped = Bitmap.createBitmap(adjusted, left, top, cropWidth, cropHeight)
    if (cropped !== adjusted) adjusted.recycle()

    if (edits.rotation % 360f == 0f) return cropped
    val rotation = NativeMatrix().apply { postRotate(edits.rotation) }
    val rotated = Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, rotation, true)
    if (rotated !== cropped) cropped.recycle()
    return rotated
}
