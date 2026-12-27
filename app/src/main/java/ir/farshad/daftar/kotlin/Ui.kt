package ir.farshad.daftar.kotlin

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

val Vazir = FontFamily(Font(R.font.vazirmatn))

data class Palette(
    val dark: Boolean,
    val bg: List<Color>,
    val card: Color,
    val card2: Color,
    val field: Color,
    val text: Color,
    val muted: Color,
    val gold: Color,
    val goldSoft: Color,
    val border: Color,
    val selectedText: Color,
    val danger: Color,
    val success: Color,
)

fun palette(dark: Boolean): Palette =
    if (dark) {
        Palette(
            dark = true,
            bg = listOf(Color(0xFF160B2E), Color(0xFF24104A), Color(0xFF07182B)),
            card = Color(0xCC2A174A),
            card2 = Color(0xCC1D1238),
            field = Color(0xCC1B1233),
            text = Color(0xFFF7F0FF),
            muted = Color(0xFFC9BCE8),
            gold = Color(0xFFF0C978),
            goldSoft = Color(0xFFE8B85C),
            border = Color(0x66E8B85C),
            selectedText = Color(0xFF24104A),
            danger = Color(0xFFFF8A8A),
            success = Color(0xFF8FE3B0),
        )
    } else {
        Palette(
            dark = false,
            bg = listOf(Color(0xFFFFE9B8), Color(0xFFDCEBFF), Color(0xFFFFF6DE)),
            card = Color(0xE6FFFFFF),
            card2 = Color(0xE6FFF8E8),
            field = Color(0xFFFDF6E3),
            text = Color(0xFF1D2A44),
            muted = Color(0xFF6B5B95),
            gold = Color(0xFF9A6B1F),
            goldSoft = Color(0xFFD9A441),
            border = Color(0x66B98A3E),
            selectedText = Color(0xFF24104A),
            danger = Color(0xFFB3261E),
            success = Color(0xFF137333),
        )
    }

@Composable
fun GalaxyBackground(
    p: Palette,
    stars: Boolean,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(p.bg)),
    ) {
        if (stars) {
            val points =
                remember(p.dark) {
                    val random = Random(if (p.dark) 42 else 84)
                    List(if (p.dark) 200 else 80) {
                        Triple(random.nextFloat(), random.nextFloat(), random.nextFloat())
                    }
                }
            val transition = rememberInfiniteTransition(label = "stars")
            val twinkle by transition.animateFloat(
                initialValue = 0.45f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
                label = "twinkle",
            )
            Canvas(Modifier.fillMaxSize()) {
                points.forEachIndexed { index, point ->
                    val alpha = (0.25f + point.third * 0.75f) * if (index % 3 == 0) twinkle else 1f
                    drawCircle(
                        color =
                            if (p.dark) {
                                Color.White.copy(alpha = alpha)
                            } else {
                                Color(0xFF8C682B)
                                    .copy(alpha = alpha * 0.55f)
                            },
                        radius = 1f + point.third * 2.2f,
                        center = Offset(point.first * size.width, point.second * size.height),
                    )
                }
            }
        }
    }
}

@Composable
fun GlassCard(
    p: Palette,
    modifier: Modifier = Modifier,
    radius: Int = 24,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(radius.dp))
                .background(Brush.linearGradient(listOf(p.card, p.card2)))
                .border(1.dp, p.border, RoundedCornerShape(radius.dp))
                .padding(16.dp),
        content = content,
    )
}

@Composable
fun SectionTitle(
    p: Palette,
    title: String,
    icon: String,
    subtitle: String? = null,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("◆", color = p.gold, fontSize = 13.sp, fontFamily = Vazir)
            Spacer(Modifier.width(8.dp))
            Text(title, color = p.gold, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = Vazir)
        }
        IconBadge(p, icon, 46)
    }
    if (subtitle != null) {
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = p.muted, fontSize = 14.sp, fontFamily = Vazir, lineHeight = 22.sp)
    }
}

@Composable
fun DiamondLabel(
    p: Palette,
    text: String,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("◆", color = p.gold, fontSize = 11.sp, fontFamily = Vazir)
        Spacer(Modifier.width(7.dp))
        Text(text, color = p.gold, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = Vazir)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(p.border),
        )
    }
}

@Composable
fun IconBadge(
    p: Palette,
    icon: String,
    size: Int = 52,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    var modifier =
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(if (selected) p.goldSoft.copy(alpha = 0.28f) else p.card2)
            .border(1.dp, p.border, CircleShape)
    if (onClick != null) modifier = modifier.clickable { onClick() }
    Box(modifier, contentAlignment = Alignment.Center) {
        LineIcon(icon, if (selected) p.selectedText else p.gold, (size * 0.48f).dp)
    }
}

@Composable
fun GoldButton(
    p: Palette,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            modifier
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            p.goldSoft.copy(alpha = if (enabled) 1f else 0.45f),
                            p.gold.copy(alpha = if (enabled) 1f else 0.45f),
                        ),
                    ),
                ).clickable(enabled = enabled) { onClick() }
                .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = p.selectedText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = Vazir,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun GlassButton(
    p: Palette,
    text: String,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            modifier
                .height(48.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(p.card2)
                .border(1.dp, if (danger) p.danger.copy(alpha = 0.55f) else p.border, RoundedCornerShape(15.dp))
                .clickable { onClick() }
                .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (danger) p.danger else p.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = Vazir,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AppField(
    p: Palette,
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
) {
    Column(modifier) {
        DiamondLabel(p, label)
        Spacer(Modifier.height(7.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(placeholder, color = p.muted, fontFamily = Vazir, fontSize = 14.sp)
            },
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(15.dp),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = p.field,
                    unfocusedContainerColor = p.field,
                    focusedBorderColor = p.goldSoft,
                    unfocusedBorderColor = p.border,
                    focusedTextColor = p.text,
                    unfocusedTextColor = p.text,
                    cursorColor = p.gold,
                ),
            textStyle =
                androidx.compose.ui.text.TextStyle(
                    fontFamily = Vazir,
                    fontSize = 15.sp,
                    color = p.text,
                ),
        )
    }
}

@Composable
fun AppDropdown(
    p: Palette,
    label: String,
    value: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier) {
        DiamondLabel(p, label)
        Spacer(Modifier.height(7.dp))
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(p.field)
                    .border(1.dp, p.border, RoundedCornerShape(15.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    value.ifBlank { "انتخاب کنید" },
                    color = p.text,
                    fontFamily = Vazir,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text("⌄", color = p.gold, fontFamily = Vazir, fontSize = 20.sp)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(p.card2),
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                option,
                                color = if (option == value) p.gold else p.text,
                                fontFamily = Vazir,
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(option)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun ToggleRow(
    p: Palette,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.text, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = p.muted, fontFamily = Vazir, fontSize = 13.sp, lineHeight = 20.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = p.selectedText,
                    checkedTrackColor = p.goldSoft,
                    uncheckedThumbColor = p.muted,
                    uncheckedTrackColor = p.field,
                    uncheckedBorderColor = p.border,
                ),
        )
    }
}

@Composable
fun ChipRow(
    p: Palette,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val bg by animateColorAsState(
                if (isSelected) p.goldSoft else p.field,
                tween(220),
                label = "chip",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(bg)
                    .border(1.dp, p.border, RoundedCornerShape(13.dp))
                    .clickable { onSelect(option) }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option,
                    color = if (isSelected) p.selectedText else p.text,
                    fontFamily = Vazir,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun LineIcon(
    name: String,
    color: Color,
    size: androidx.compose.ui.unit.Dp,
) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round)

        fun line(
            x1: Float,
            y1: Float,
            x2: Float,
            y2: Float,
        ) {
            drawLine(color, Offset(w * x1, h * y1), Offset(w * x2, h * y2), stroke.width, StrokeCap.Round)
        }

        fun circle(
            cx: Float,
            cy: Float,
            r: Float,
            fill: Boolean = false,
        ) {
            if (fill) {
                drawCircle(color, w * r, Offset(w * cx, h * cy))
            } else {
                drawCircle(color, w * r, Offset(w * cx, h * cy), style = stroke)
            }
        }

        fun path(
            points: List<Pair<Float, Float>>,
            close: Boolean = false,
        ) {
            val pth = Path()
            points.forEachIndexed { index, point ->
                if (index ==
                    0
                ) {
                    pth.moveTo(w * point.first, h * point.second)
                } else {
                    pth.lineTo(w * point.first, h * point.second)
                }
            }
            if (close) pth.close()
            drawPath(pth, color, style = stroke)
        }
        when (name) {
            "home" -> {
                path(listOf(0.14f to 0.48f, 0.5f to 0.14f, 0.86f to 0.48f))
                path(listOf(0.24f to 0.42f, 0.24f to 0.86f, 0.76f to 0.86f, 0.76f to 0.42f))
                path(listOf(0.42f to 0.86f, 0.42f to 0.58f, 0.58f to 0.58f, 0.58f to 0.86f))
            }

            "drop", "dropPlus" -> {
                val pth = Path()
                pth.moveTo(w * 0.5f, h * 0.08f)
                pth.cubicTo(w * 0.72f, h * 0.36f, w * 0.84f, h * 0.52f, w * 0.84f, h * 0.66f)
                pth.cubicTo(w * 0.84f, h * 0.84f, w * 0.68f, h * 0.94f, w * 0.5f, h * 0.94f)
                pth.cubicTo(w * 0.32f, h * 0.94f, w * 0.16f, h * 0.84f, w * 0.16f, h * 0.66f)
                pth.cubicTo(w * 0.16f, h * 0.52f, w * 0.28f, h * 0.36f, w * 0.5f, h * 0.08f)
                drawPath(pth, color, style = stroke)
                if (name == "dropPlus") {
                    line(0.5f, 0.52f, 0.5f, 0.76f)
                    line(0.38f, 0.64f, 0.62f, 0.64f)
                }
            }

            "bookmark" -> {
                path(listOf(0.28f to 0.12f, 0.72f to 0.12f, 0.72f to 0.88f, 0.5f to 0.68f, 0.28f to 0.88f), true)
            }

            "chart" -> {
                line(0.16f, 0.86f, 0.86f, 0.86f)
                line(0.3f, 0.86f, 0.3f, 0.52f)
                line(0.5f, 0.86f, 0.5f, 0.28f)
                line(0.7f, 0.86f, 0.7f, 0.42f)
            }

            "trend" -> {
                path(listOf(0.14f to 0.78f, 0.38f to 0.52f, 0.56f to 0.64f, 0.84f to 0.28f))
                path(listOf(0.64f to 0.26f, 0.86f to 0.26f, 0.86f to 0.48f))
            }

            "note" -> {
                path(
                    listOf(
                        0.16f to 0.2f,
                        0.84f to 0.2f,
                        0.84f to 0.68f,
                        0.42f to 0.68f,
                        0.22f to 0.86f,
                        0.22f to 0.68f,
                        0.16f to 0.68f,
                    ),
                    true,
                )
                line(0.32f, 0.42f, 0.68f, 0.42f)
                line(0.32f, 0.56f, 0.56f, 0.56f)
            }

            "layers" -> {
                path(listOf(0.5f to 0.14f, 0.86f to 0.34f, 0.5f to 0.54f, 0.14f to 0.34f), true)
                path(listOf(0.18f to 0.56f, 0.5f to 0.74f, 0.82f to 0.56f))
                path(listOf(0.18f to 0.72f, 0.5f to 0.9f, 0.82f to 0.72f))
            }

            "shield" -> {
                val pth = Path()
                pth.moveTo(w * 0.5f, h * 0.1f)
                pth.lineTo(w * 0.8f, h * 0.22f)
                pth.lineTo(w * 0.8f, h * 0.48f)
                pth.cubicTo(w * 0.8f, h * 0.72f, w * 0.66f, h * 0.86f, w * 0.5f, h * 0.94f)
                pth.cubicTo(w * 0.34f, h * 0.86f, w * 0.2f, h * 0.72f, w * 0.2f, h * 0.48f)
                pth.lineTo(w * 0.2f, h * 0.22f)
                pth.close()
                drawPath(pth, color, style = stroke)
                path(listOf(0.36f to 0.5f, 0.47f to 0.62f, 0.66f to 0.38f))
            }

            "gauge" -> {
                circle(0.5f, 0.52f, 0.36f)
                line(0.5f, 0.52f, 0.68f, 0.34f)
                circle(0.5f, 0.52f, 0.045f, true)
            }

            "person" -> {
                circle(0.5f, 0.34f, 0.17f)
                val pth = Path()
                pth.moveTo(w * 0.18f, h * 0.88f)
                pth.cubicTo(w * 0.24f, h * 0.64f, w * 0.76f, h * 0.64f, w * 0.82f, h * 0.88f)
                drawPath(pth, color, style = stroke)
            }

            "sun" -> {
                circle(0.5f, 0.5f, 0.18f)
                for (i in 0 until 8) {
                    val a = i * Math.PI / 4
                    line(
                        0.5f + (cos(a) * 0.28f).toFloat(),
                        0.5f + (sin(a) * 0.28f).toFloat(),
                        0.5f + (cos(a) * 0.42f).toFloat(),
                        0.5f + (sin(a) * 0.42f).toFloat(),
                    )
                }
            }

            "moon" -> {
                val pth = Path()
                pth.moveTo(w * 0.72f, h * 0.14f)
                pth.cubicTo(w * 0.42f, h * 0.24f, w * 0.28f, h * 0.44f, w * 0.34f, h * 0.66f)
                pth.cubicTo(w * 0.4f, h * 0.88f, w * 0.62f, h * 0.94f, w * 0.84f, h * 0.86f)
                pth.cubicTo(w * 0.62f, h * 0.78f, w * 0.52f, h * 0.62f, w * 0.54f, h * 0.44f)
                pth.cubicTo(w * 0.56f, h * 0.3f, w * 0.62f, h * 0.2f, w * 0.72f, h * 0.14f)
                drawPath(pth, color, style = stroke)
            }

            "calc" -> {
                path(listOf(0.28f to 0.1f, 0.72f to 0.1f, 0.72f to 0.9f, 0.28f to 0.9f), true)
                line(0.38f, 0.28f, 0.62f, 0.28f)
                listOf(0.48f, 0.64f, 0.8f).forEach { y ->
                    listOf(0.4f, 0.5f, 0.6f).forEach { x -> circle(x, y, 0.025f, true) }
                }
            }

            "target" -> {
                circle(0.5f, 0.5f, 0.36f)
                circle(0.5f, 0.5f, 0.22f)
                circle(0.5f, 0.5f, 0.07f, true)
            }

            "spark" -> {
                path(
                    listOf(
                        0.5f to 0.1f,
                        0.6f to 0.4f,
                        0.9f to 0.5f,
                        0.6f to 0.6f,
                        0.5f to 0.9f,
                        0.4f to 0.6f,
                        0.1f to 0.5f,
                        0.4f to 0.4f,
                    ),
                    true,
                )
            }

            "mic" -> {
                path(listOf(0.42f to 0.14f, 0.58f to 0.14f, 0.58f to 0.54f, 0.42f to 0.54f), true)
                val pth = Path()
                pth.moveTo(w * 0.28f, h * 0.48f)
                pth.cubicTo(w * 0.3f, h * 0.74f, w * 0.7f, h * 0.74f, w * 0.72f, h * 0.48f)
                drawPath(pth, color, style = stroke)
                line(0.5f, 0.72f, 0.5f, 0.88f)
                line(0.36f, 0.88f, 0.64f, 0.88f)
            }

            "camera" -> {
                path(
                    listOf(
                        0.14f to 0.32f,
                        0.34f to 0.32f,
                        0.42f to 0.2f,
                        0.62f to 0.2f,
                        0.7f to 0.32f,
                        0.86f to 0.32f,
                        0.86f to 0.8f,
                        0.14f to 0.8f,
                    ),
                    true,
                )
                circle(0.5f, 0.56f, 0.16f)
            }

            "image" -> {
                path(listOf(0.14f to 0.18f, 0.86f to 0.18f, 0.86f to 0.82f, 0.14f to 0.82f), true)
                circle(0.34f, 0.36f, 0.07f)
                path(listOf(0.18f to 0.78f, 0.42f to 0.52f, 0.58f to 0.66f, 0.7f to 0.54f, 0.84f to 0.78f))
            }

            "check" -> {
                path(listOf(0.18f to 0.54f, 0.42f to 0.78f, 0.84f to 0.24f))
            }

            "x" -> {
                line(0.24f, 0.24f, 0.76f, 0.76f)
                line(0.76f, 0.24f, 0.24f, 0.76f)
            }

            "edit" -> {
                path(listOf(0.18f to 0.82f, 0.24f to 0.62f, 0.68f to 0.18f, 0.84f to 0.34f, 0.4f to 0.78f), true)
                line(0.6f, 0.26f, 0.76f, 0.42f)
            }

            "trash" -> {
                line(0.2f, 0.28f, 0.8f, 0.28f)
                path(listOf(0.3f to 0.28f, 0.36f to 0.88f, 0.64f to 0.88f, 0.7f to 0.28f))
                line(0.42f, 0.28f, 0.42f, 0.16f)
                line(0.58f, 0.28f, 0.58f, 0.16f)
            }

            "share" -> {
                circle(0.72f, 0.2f, 0.1f)
                circle(0.28f, 0.5f, 0.1f)
                circle(0.72f, 0.8f, 0.1f)
                line(0.37f, 0.44f, 0.63f, 0.27f)
                line(0.37f, 0.56f, 0.63f, 0.73f)
            }

            "copy" -> {
                path(listOf(0.34f to 0.3f, 0.84f to 0.3f, 0.84f to 0.86f, 0.34f to 0.86f), true)
                path(listOf(0.66f to 0.3f, 0.66f to 0.14f, 0.16f to 0.14f, 0.16f to 0.7f, 0.34f to 0.7f))
            }

            "eye" -> {
                val pth = Path()
                pth.moveTo(w * 0.08f, h * 0.5f)
                pth.cubicTo(w * 0.28f, h * 0.2f, w * 0.72f, h * 0.2f, w * 0.92f, h * 0.5f)
                pth.cubicTo(w * 0.72f, h * 0.8f, w * 0.28f, h * 0.8f, w * 0.08f, h * 0.5f)
                drawPath(pth, color, style = stroke)
                circle(0.5f, 0.5f, 0.14f)
            }

            "eyeOff" -> {
                line(0.16f, 0.84f, 0.84f, 0.16f)
                val pth = Path()
                pth.moveTo(w * 0.12f, h * 0.52f)
                pth.cubicTo(w * 0.32f, h * 0.26f, w * 0.68f, h * 0.26f, w * 0.88f, h * 0.52f)
                drawPath(pth, color, style = stroke)
            }

            "pin" -> {
                path(
                    listOf(
                        0.42f to 0.12f,
                        0.66f to 0.12f,
                        0.58f to 0.42f,
                        0.78f to 0.58f,
                        0.22f to 0.58f,
                        0.42f to 0.42f,
                    ),
                    true,
                )
                line(0.5f, 0.58f, 0.5f, 0.88f)
            }

            "star" -> {
                val points =
                    (0 until 10).map { i ->
                        val angle = -Math.PI / 2 + i * Math.PI / 5
                        val radius = if (i % 2 == 0) 0.4f else 0.17f
                        (0.5f + cos(angle).toFloat() * radius) to (0.5f + sin(angle).toFloat() * radius)
                    }
                path(points, true)
            }

            "archive" -> {
                path(listOf(0.14f to 0.2f, 0.86f to 0.2f, 0.86f to 0.38f, 0.14f to 0.38f), true)
                path(listOf(0.22f to 0.38f, 0.22f to 0.84f, 0.78f to 0.84f, 0.78f to 0.38f))
                line(0.4f, 0.58f, 0.6f, 0.58f)
            }

            "bell" -> {
                val pth = Path()
                pth.moveTo(w * 0.5f, h * 0.12f)
                pth.cubicTo(w * 0.72f, h * 0.18f, w * 0.78f, h * 0.36f, w * 0.78f, h * 0.58f)
                pth.lineTo(w * 0.86f, h * 0.76f)
                pth.lineTo(w * 0.14f, h * 0.76f)
                pth.lineTo(w * 0.22f, h * 0.58f)
                pth.cubicTo(w * 0.22f, h * 0.36f, w * 0.28f, h * 0.18f, w * 0.5f, h * 0.12f)
                drawPath(pth, color, style = stroke)
                circle(0.5f, 0.86f, 0.05f, true)
            }

            "megaphone" -> {
                path(listOf(0.16f to 0.42f, 0.68f to 0.2f, 0.68f to 0.8f, 0.16f to 0.58f), true)
                path(listOf(0.3f to 0.58f, 0.36f to 0.86f, 0.5f to 0.86f, 0.44f to 0.62f))
            }

            "phone" -> {
                val pth = Path()
                pth.moveTo(w * 0.28f, h * 0.14f)
                pth.lineTo(w * 0.44f, h * 0.14f)
                pth.lineTo(w * 0.52f, h * 0.34f)
                pth.lineTo(w * 0.4f, h * 0.46f)
                pth.cubicTo(w * 0.5f, h * 0.62f, w * 0.62f, h * 0.72f, w * 0.78f, h * 0.8f)
                pth.lineTo(w * 0.88f, h * 0.7f)
                pth.lineTo(w * 0.9f, h * 0.86f)
                pth.cubicTo(w * 0.58f, h * 0.9f, w * 0.2f, h * 0.58f, w * 0.14f, h * 0.28f)
                pth.close()
                drawPath(pth, color, style = stroke)
            }

            "search" -> {
                circle(0.44f, 0.44f, 0.28f)
                line(0.64f, 0.64f, 0.86f, 0.86f)
            }

            "lock" -> {
                path(listOf(0.24f to 0.42f, 0.76f to 0.42f, 0.76f to 0.88f, 0.24f to 0.88f), true)
                val pth = Path()
                pth.moveTo(w * 0.34f, h * 0.42f)
                pth.cubicTo(w * 0.34f, h * 0.14f, w * 0.66f, h * 0.14f, w * 0.66f, h * 0.42f)
                drawPath(pth, color, style = stroke)
                circle(0.5f, 0.64f, 0.05f, true)
            }

            else -> {
                circle(0.5f, 0.5f, 0.34f)
            }
        }
    }
}

@Composable
fun Rtl(content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        content()
    }
}

@Composable
fun HaloF(p: Palette) {
    val transition = rememberInfiniteTransition(label = "halo")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "haloScale",
    )
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "haloAlpha",
    )
    Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(74.dp)
                .scale(scale)
                .alpha(alpha)
                .clip(CircleShape)
                .background(p.goldSoft.copy(alpha = 0.28f)),
        )
        Box(
            Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(p.card2)
                .border(1.5.dp, p.gold, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "F",
                color = p.gold,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = Vazir,
            )
        }
    }
}
