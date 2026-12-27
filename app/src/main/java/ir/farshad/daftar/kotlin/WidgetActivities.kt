package ir.farshad.daftar.kotlin

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

private fun widgetShell(
    activity: ComponentActivity,
    content: @Composable () -> Unit,
) {
    activity.setContent {
        MaterialTheme {
            Rtl {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics
                                .Color(0x66000000),
                        ).padding(18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    content()
                }
            }
        }
    }
}

class WidgetFormActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val editId = intent.getStringExtra("item_id").orEmpty()
        widgetShell(this) {
            WidgetForm(editId) { finish() }
        }
    }
}

@Composable
private fun WidgetForm(
    editId: String,
    close: () -> Unit,
) {
    val context = LocalContext.current
    val data = remember { DaftarStore.load(context) }
    val existing = remember { DaftarStore.widgetItems(context).firstOrNull { it.id == editId } }
    val p = palette(data.settings.dark)
    var customer by remember { mutableStateOf(existing?.customer.orEmpty()) }
    var source by remember {
        mutableStateOf(existing?.source ?: data.sources.firstOrNull()?.name ?: "نیروگاه")
    }
    var price by remember {
        mutableStateOf(
            existing
                ?.price
                ?.takeIf { it > 0 }
                ?.let(::money)
                .orEmpty(),
        )
    }
    var day by remember { mutableStateOf(existing?.date ?: "امروز") }
    var desc by remember { mutableStateOf(existing?.desc.orEmpty()) }
    val gross = parseMoney(price)
    val waterCost =
        if (data.settings.waterCostEnabled) {
            data.sources.firstOrNull { it.name == source }?.cost ?: 0
        } else {
            0
        }
    val net = (gross - waterCost).coerceAtLeast(0)

    GlassCard(p, Modifier.fillMaxWidth(), radius = 24) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (existing == null) "افزودن سرویس به ویجت" else "ویرایش سرویس ویجت",
                color = p.gold,
                fontFamily = Vazir,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .border(1.dp, p.gold, CircleShape)
                    .clickable { close() },
                contentAlignment = Alignment.Center,
            ) {
                Text("×", color = p.gold, fontFamily = Vazir, fontSize = 19.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        AppField(p, customer, { customer = it }, "اسم مشتری", placeholder = "نام مشتری را وارد کنید")
        Spacer(Modifier.height(12.dp))
        AppDropdown(
            p,
            "محل آب‌گیری",
            source,
            data.sources.map { it.name }.ifEmpty { listOf("نیروگاه", "ملارد", "حامد", "حسین") },
        ) { source = it }
        Spacer(Modifier.height(12.dp))
        AppField(
            p,
            price,
            { price = if (parseMoney(it) == 0L) it.filter(Char::isDigit) else money(parseMoney(it)) },
            "مبلغ",
            placeholder = "مبلغ را وارد کنید",
            keyboardType = KeyboardType.Number,
        )
        Spacer(Modifier.height(12.dp))
        AppField(
            p,
            day,
            { day = it },
            "روز/تاریخ",
            placeholder = "روز را بنویس، مثلاً امروز یا فردا",
        )
        Spacer(Modifier.height(12.dp))
        AppField(p, desc, { desc = it }, "توضیحات", placeholder = "توضیحات را بنویس")
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(p.field)
                .border(1.dp, p.border, RoundedCornerShape(16.dp))
                .padding(13.dp),
        ) {
            WidgetAmountLine(p, "مبلغ کل", gross)
            if (waterCost > 0) WidgetAmountLine(p, "هزینه آب", waterCost)
            WidgetAmountLine(p, "مبلغ ثبت", net)
            WidgetAmountLine(p, "سهم فرشاد", shareOf(net, data.settings))
        }
        Spacer(Modifier.height(14.dp))
        GoldButton(
            p,
            if (existing == null) "افزودن به ویجت" else "ذخیره ویرایش",
            Modifier.fillMaxWidth(),
        ) {
            if (customer.isBlank() || gross <= 0) {
                Toast.makeText(context, "نام مشتری و مبلغ را کامل کن", Toast.LENGTH_SHORT).show()
                return@GoldButton
            }
            val date =
                when (day.trim()) {
                    "امروز", "" -> Jalali.todayIso()
                    "فردا" -> LocalDate.now().plusDays(1).toString()
                    "دیروز" -> LocalDate.now().minusDays(1).toString()
                    else -> runCatching { LocalDate.parse(day.trim()).toString() }.getOrElse { Jalali.todayIso() }
                }
            val items = DaftarStore.widgetItems(context)
            val next =
                if (existing == null) {
                    items +
                        WidgetItem(
                            customer = customer.trim(),
                            source = source,
                            price = gross,
                            date = date,
                            desc = desc.trim(),
                        )
                } else {
                    items.map {
                        if (it.id == existing.id) {
                            it.copy(
                                customer = customer.trim(),
                                source = source,
                                price = gross,
                                date = date,
                                desc = desc.trim(),
                            )
                        } else {
                            it
                        }
                    }
                }
            DaftarStore.saveWidgetItems(context, next)
            close()
        }
    }
}

@Composable
private fun WidgetAmountLine(
    p: Palette,
    label: String,
    value: Long,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = p.muted, fontFamily = Vazir, fontSize = 14.sp)
        Text(money(value), color = p.text, fontFamily = Vazir, fontWeight = FontWeight.Bold)
    }
}

class WidgetActionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val itemId = intent.getStringExtra("item_id").orEmpty()
        widgetShell(this) {
            val context = LocalContext.current
            val data = remember { DaftarStore.load(context) }
            val p = palette(data.settings.dark)
            GlassCard(p, Modifier.fillMaxWidth(), radius = 24) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    WidgetCircleAction(p, "✎", "ویرایش") {
                        startActivity(
                            android.content
                                .Intent(context, WidgetFormActivity::class.java)
                                .putExtra("item_id", itemId),
                        )
                        finish()
                    }
                    WidgetCircleAction(p, "◌", "پنهان") {
                        DaftarWidgetProvider.startPending(context, itemId, "hide")
                        finish()
                    }
                    WidgetCircleAction(p, "🗑", "حذف") {
                        DaftarWidgetProvider.startPending(context, itemId, "delete")
                        finish()
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetCircleAction(
    p: Palette,
    icon: String,
    label: String,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(p.field)
                .border(1.dp, p.gold, CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Text(icon, color = p.gold, fontFamily = Vazir, fontSize = 22.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = p.text, fontFamily = Vazir, fontSize = 13.sp)
    }
}

class WidgetUntickActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val itemId = intent.getStringExtra("item_id").orEmpty()
        widgetShell(this) {
            val context = LocalContext.current
            val data = remember { DaftarStore.load(context) }
            val p = palette(data.settings.dark)
            GlassCard(p, Modifier.fillMaxWidth(), radius = 24) {
                Text(
                    "تیک این سرویس برداشته شود؟",
                    color = p.text,
                    fontFamily = Vazir,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoldButton(p, "بله", Modifier.weight(1f)) {
                        val items = DaftarStore.widgetItems(context)
                        val item = items.firstOrNull { it.id == itemId }
                        if (item != null && item.recordId.isNotBlank()) {
                            val current = DaftarStore.load(context)
                            DaftarStore.save(
                                context,
                                current.copy(
                                    services = current.services.filterNot { it.id == item.recordId },
                                ),
                            )
                        }
                        DaftarStore.saveWidgetItems(
                            context,
                            items.map {
                                if (it.id == itemId) it.copy(done = false, recordId = "") else it
                            },
                        )
                        finish()
                    }
                    GlassButton(p, "نه", Modifier.weight(1f)) { finish() }
                }
            }
        }
    }
}
