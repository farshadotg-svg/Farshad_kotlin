package ir.farshad.daftar.kotlin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun InvoiceCropDialog(
    p: Palette,
    source: String,
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val bitmap = remember(source) { loadInvoiceBitmap(context, source) }
    var angle by remember(source) { mutableFloatStateOf(0f) }
    var zoom by remember(source) { mutableFloatStateOf(1f) }

    AlertDialog(
        onDismissRequest = onCancel,
        confirmButton = {
            GoldButton(p, "تأیید برش", Modifier.width(132.dp)) {
                val result =
                    bitmap?.let { saveCroppedInvoice(context, it, angle, zoom) }
                if (result == null) onCancel() else onConfirm(result)
            }
        },
        dismissButton = {
            GlassButton(p, "انصراف", Modifier.width(104.dp)) { onCancel() }
        },
        title = {
            Text(
                "تنظیم محدوده برش",
                color = p.gold,
                fontFamily = Vazir,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column {
                Text(
                    "کادر را برای برش تنظیم کن. با نوار چرخش می‌توانی عکس را از ۰ تا ۳۶۰ درجه با دقت یک درجه بچرخانی.",
                    color = p.muted,
                    fontFamily = Vazir,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(p.field)
                        .border(1.dp, p.gold, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bitmap == null) {
                        Text("عکس خوانده نشد", color = p.danger, fontFamily = Vazir)
                    } else {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "پیش‌نمایش عکس فاکتور",
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .graphicsLayer {
                                        rotationZ = angle
                                        scaleX = zoom
                                        scaleY = zoom
                                    },
                            contentScale = ContentScale.Crop,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("چرخش آزاد عکس (۰ تا ۳۶۰ درجه)", color = p.text, fontFamily = Vazir)
                    Text(
                        "${Jalali.faDigits(angle.roundToInt().toString())}°",
                        color = p.gold,
                        fontFamily = Vazir,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Slider(
                    value = angle,
                    onValueChange = { angle = it.roundToInt().toFloat() },
                    valueRange = 0f..360f,
                    steps = 359,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    GlassButton(p, "↶ بازنشانی", Modifier.weight(1f)) {
                        angle = 0f
                        zoom = 1f
                    }
                    GlassButton(p, "↷", Modifier.width(64.dp)) {
                        angle = ((angle + 90f) % 360f)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("بزرگ‌نمایی عکس", color = p.text, fontFamily = Vazir)
                    Text(
                        "${Jalali.faDigits("%.1f".format(zoom))}×",
                        color = p.gold,
                        fontFamily = Vazir,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassButton(p, "−", Modifier.width(52.dp)) {
                        zoom = (zoom - 0.1f).coerceAtLeast(1f)
                    }
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 1f..3f,
                        steps = 19,
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                    )
                    GlassButton(p, "+", Modifier.width(52.dp)) {
                        zoom = (zoom + 0.1f).coerceAtMost(3f)
                    }
                }
            }
        },
        containerColor = p.card2,
    )
}

private fun loadInvoiceBitmap(
    context: Context,
    source: String,
): Bitmap? =
    runCatching {
        val bitmap =
            if (source.startsWith("content://")) {
                context.contentResolver.openInputStream(Uri.parse(source))?.use {
                    BitmapFactory.decodeStream(it)
                }
            } else {
                BitmapFactory.decodeFile(source)
            } ?: return null
        val maxSide = 1800
        val scale = min(1f, maxSide.toFloat() / maxOf(bitmap.width, bitmap.height))
        if (scale >= 1f) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1),
                true,
            )
        }
    }.getOrNull()

private fun saveCroppedInvoice(
    context: Context,
    source: Bitmap,
    angle: Float,
    zoom: Float,
): String? =
    runCatching {
        val rotated =
            if (angle % 360f == 0f) {
                source
            } else {
                val matrix = Matrix().apply { postRotate(angle) }
                Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
            }
        val side = (min(rotated.width, rotated.height) / zoom).roundToInt().coerceAtLeast(1)
        val left = ((rotated.width - side) / 2).coerceAtLeast(0)
        val top = ((rotated.height - side) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(rotated, left, top, side, side)
        val dir = File(context.filesDir, "invoice-photos").apply { mkdirs() }
        val file = File(dir, "invoice-${System.currentTimeMillis()}.jpg")
        file.outputStream().use { out ->
            cropped.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        file.absolutePath
    }.getOrNull()
