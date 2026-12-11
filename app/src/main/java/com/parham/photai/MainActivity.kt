package com.parham.photai

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Image as ImageIcon
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ParhamAiApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParhamAiApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var original by remember { mutableStateOf<Bitmap?>(null) }
    var edited by remember { mutableStateOf<Bitmap?>(null) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("یک عکس انتخاب کن تا ویرایش را شروع کنیم.") }
    var showStatus by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busy = true
                try {
                    val loaded = withContext(Dispatchers.IO) { loadScaledBitmap(context, uri) }
                    original = loaded
                    edited = loaded
                    brightness = 0f
                    contrast = 1f
                    saturation = 1f
                    status = "عکس آماده ویرایش است."
                } catch (e: Exception) {
                    status = "باز کردن عکس ناموفق بود: ${e.localizedMessage ?: "خطای ناشناخته"}"
                    showStatus = true
                } finally { busy = false }
            }
        }
    }

    val matrixValues = remember(brightness, contrast, saturation) {
        colorMatrixValues(brightness, contrast, saturation)
    }
    val previewFilter = remember(matrixValues) { ColorFilter.colorMatrix(ComposeColorMatrix(matrixValues)) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF8B7CFF),
            secondary = Color(0xFF55D6BE),
            background = Color(0xFF101116),
            surface = Color(0xFF1B1D26)
        )
    ) {
        Scaffold(
            containerColor = Color(0xFF101116),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("PARHAM AI STUDIO", fontWeight = FontWeight.Black)
                            Text("OFFLINE PHOTO EDITOR", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9A9BA8))
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color(0xFF101116),
                        titleContentColor = Color.White
                    )
                )
            },
            snackbarHost = { SnackbarHost(remember { SnackbarHostState() }) }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.weight(1f), enabled = !busy) {
                        Icon(Icons.Default.ImageIcon, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("انتخاب عکس")
                    }
                    OutlinedButton(
                        onClick = {
                            original?.let {
                                edited = it
                                brightness = 0f; contrast = 1f; saturation = 1f
                                status = "تغییرات بازنشانی شد."
                            }
                        },
                        enabled = original != null && !busy
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "بازنشانی")
                    }
                }

                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 430.dp)
                        .background(Color(0xFF20232D), RoundedCornerShape(22.dp)).padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = edited
                    if (bitmap == null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.ImageIcon, contentDescription = null, tint = Color(0xFF777B8B), modifier = Modifier.size(54.dp))
                            Text("پیش‌نمایش عکس", color = Color(0xFFB7B8C2))
                            Text("انتخاب عکس از گالری", color = Color(0xFF777B8B), style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "پیش‌نمایش تصویر",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 410.dp),
                            colorFilter = previewFilter
                        )
                    }
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                }

                Text("ابزارهای هوشمند", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1D26)), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = Color(0xFF8B7CFF))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text("حذف پس‌زمینه با هوش مصنوعی", color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("تشخیص سوژه انسانی، کاملاً روی گوشی", color = Color(0xFF9A9BA8), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Button(
                            onClick = {
                                val input = original
                                if (input != null) scope.launch {
                                    busy = true
                                    status = "هوش مصنوعی در حال تشخیص سوژه است..."
                                    try {
                                        val result = withContext(Dispatchers.Default) {
                                            OfflineAiEditor.removePersonBackground(context, input)
                                        }
                                        edited = result
                                        brightness = 0f; contrast = 1f; saturation = 1f
                                        status = "پس‌زمینه حذف شد. خروجی شفاف است."
                                    } catch (e: Exception) {
                                        status = "پردازش هوش مصنوعی انجام نشد: ${e.localizedMessage ?: e.javaClass.simpleName}"
                                    } finally { busy = false; showStatus = true }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = original != null && !busy
                        ) { Text("حذف پس‌زمینه") }
                    }
                }

                Text("تنظیمات تصویر", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1D26)), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SliderSetting("روشنایی", brightness, -80f..80f, { brightness = it }, enabled = original != null)
                        SliderSetting("کنتراست", contrast, 0.5f..1.8f, { contrast = it }, enabled = original != null)
                        SliderSetting("اشباع رنگ", saturation, 0f..2f, { saturation = it }, enabled = original != null)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    edited = edited?.let { rotateBitmap(it) }
                                    original = edited
                                    brightness = 0f; contrast = 1f; saturation = 1f
                                },
                                enabled = edited != null && !busy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.RotateRight, contentDescription = null)
                                Spacer(Modifier.width(4.dp)); Text("چرخش ۹۰°")
                            }
                            OutlinedButton(
                                onClick = {
                                    brightness = 0f; contrast = 1f; saturation = 1f
                                },
                                enabled = original != null && !busy,
                                modifier = Modifier.weight(1f)
                            ) { Text("پاک‌کردن تنظیمات") }
                        }
                    }
                }

                Button(
                    onClick = {
                        val input = edited
                        if (input != null) scope.launch {
                            busy = true
                            try {
                                withContext(Dispatchers.IO) {
                                    val rendered = renderAdjusted(input, brightness, contrast, saturation)
                                    saveBitmap(context, rendered)
                                    if (rendered !== input) rendered.recycle()
                                }
                                status = "عکس با موفقیت در پوشه Pictures/ParhamAI ذخیره شد."
                            } catch (e: Exception) {
                                status = "ذخیره‌سازی ناموفق بود: ${e.localizedMessage ?: "خطای ناشناخته"}"
                            } finally { busy = false; showStatus = true }
                        }
                    },
                    enabled = edited != null && !busy,
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("ذخیره عکس نهایی")
                }

                Text(
                    "پردازش عکس و مدل هوش مصنوعی پس از نصب، بدون اینترنت انجام می‌شود.",
                    color = Color(0xFF8D90A0),
                    style = MaterialTheme.typography.bodySmall
                )
                if (showStatus) {
                    Text(status, color = Color(0xFF55D6BE), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun SliderSetting(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    enabled: Boolean
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = Color.White)
            Text(String.format("%.2f", value), color = Color(0xFF9A9BA8))
        }
        Slider(value = value, onValueChange = onChange, valueRange = range, enabled = enabled)
    }
}

private fun loadScaledBitmap(context: android.content.Context, uri: Uri): Bitmap {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri).use { stream ->
        requireNotNull(stream) { "فایل عکس قابل خواندن نیست." }
        BitmapFactory.decodeStream(stream, null, bounds)
    }
    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "فایل تصویر معتبر نیست." }
    val maxSide = 1800
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return context.contentResolver.openInputStream(uri).use { stream ->
        requireNotNull(stream) { "فایل عکس قابل خواندن نیست." }
        requireNotNull(BitmapFactory.decodeStream(stream, null, options)) { "رمزگشایی عکس ناموفق بود." }
    }
}

private fun colorMatrixValues(brightness: Float, contrast: Float, saturation: Float): FloatArray {
    val s = saturation
    val sr = (1f - s) * 0.213f
    val sg = (1f - s) * 0.715f
    val sb = (1f - s) * 0.072f
    val c = contrast
    val t = (1f - c) * 128f + brightness
    return floatArrayOf(
        (sr + s) * c, sg * c, sb * c, 0f, t,
        sr * c, (sg + s) * c, sb * c, 0f, t,
        sr * c, sg * c, (sb + s) * c, 0f, t,
        0f, 0f, 0f, 1f, 0f
    )
}

private fun renderAdjusted(source: Bitmap, brightness: Float, contrast: Float, saturation: Float): Bitmap {
    val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix(colorMatrixValues(brightness, contrast, saturation)))
    }
    canvas.drawBitmap(source, 0f, 0f, paint)
    return output
}

private fun rotateBitmap(source: Bitmap): Bitmap {
    val matrix = Matrix().apply { postRotate(90f) }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

private fun saveBitmap(context: android.content.Context, bitmap: Bitmap) {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "PARHAM_AI_${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ParhamAI")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: throw IllegalStateException("ساخت فایل خروجی ناموفق بود.")
    try {
        resolver.openOutputStream(uri)?.use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                throw IllegalStateException("نوشتن تصویر خروجی ناموفق بود.")
            }
        } ?: throw IllegalStateException("مسیر ذخیره‌سازی در دسترس نیست.")
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        throw e
    }
}
