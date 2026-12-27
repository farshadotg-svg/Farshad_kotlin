package ir.farshad.daftar.kotlin

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.time.LocalDate

@Composable
fun HomePage(
    p: Palette,
    data: AppData,
    actions: Actions,
) {
    val today = Jalali.todayIso()
    val todayServices = data.services.filter { it.date == today && !it.ignored }
    if (data.settings.todaySummary) {
        GlassCard(p, Modifier.fillMaxWidth(), radius = 24) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("◆", color = p.gold, fontFamily = Vazir, fontSize = 12.sp)
                Spacer(Modifier.width(8.dp))
                Text("خلاصه امروز", color = p.text, fontFamily = Vazir, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryTile(
                    p,
                    "سرویس امروز",
                    "${Jalali.faDigits(todayServices.sumOf { it.count }.toString())} سرویس",
                    Modifier.weight(1f),
                )
                SummaryTile(
                    p,
                    "کارکرد کل",
                    amountText(p, data, todayServices.sumOf { it.total }),
                    Modifier.weight(1f),
                )
                SummaryTile(
                    p,
                    "سهم تو",
                    amountText(p, data, shareOf(todayServices.sumOf { it.total }, data.settings)),
                    Modifier.weight(1f),
                )
                SummaryTile(
                    p,
                    "پرداخت نشده",
                    amountText(p, data, todayServices.filter { !it.paid }.sumOf { it.total }),
                    Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("◆", color = p.gold, fontFamily = Vazir, fontSize = 13.sp)
        Spacer(Modifier.width(8.dp))
        Text("روزهای ثبت‌شده", color = p.gold, fontFamily = Vazir, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(p.border),
        )
    }
    Spacer(Modifier.height(14.dp))

    if (data.services.isEmpty()) {
        GlassCard(p, Modifier.fillMaxWidth(), radius = 24) {
            Text(
                "هنوز سرویسی ثبت نشده",
                color = p.muted,
                fontFamily = Vazir,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        return
    }

    val months = data.services.groupBy { Jalali.monthKey(it.date) }.toSortedMap(compareByDescending { it })
    var openMonths by remember { mutableStateOf(setOf(months.keys.first())) }
    var openDays by remember { mutableStateOf(setOf(today)) }
    months.forEach { (monthKey, monthServices) ->
        val monthOpen = monthKey in openMonths
        GlassCard(p, Modifier.fillMaxWidth(), radius = 24) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        openMonths = if (monthOpen) openMonths - monthKey else openMonths + monthKey
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("◆", color = p.gold, fontFamily = Vazir, fontSize = 12.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    Jalali.monthLabel(monthServices.first().date),
                    color = p.gold,
                    fontFamily = Vazir,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(p.border),
                )
                Spacer(Modifier.width(10.dp))
                Chevron(p, monthOpen)
            }
            if (monthOpen) {
                Spacer(Modifier.height(12.dp))
                val days = monthServices.groupBy { it.date }.toSortedMap(compareByDescending { it })
                days.forEach { (date, dayServices) ->
                    val active = dayServices.filter { !it.ignored }
                    val dayOpen = date in openDays
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(p.field)
                            .border(1.dp, p.border, RoundedCornerShape(18.dp))
                            .padding(13.dp),
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    openDays = if (dayOpen) openDays - date else openDays + date
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    Jalali.dayLabel(date),
                                    color = p.text,
                                    fontFamily = Vazir,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                                Text(
                                    "${active.sumOf { it.count }} سرویس • ${amountText(
                                        p,
                                        data,
                                        active.sumOf { it.total },
                                    )} تومان",
                                    color = p.muted,
                                    fontFamily = Vazir,
                                    fontSize = 13.sp,
                                )
                            }
                            Chevron(p, dayOpen)
                        }
                        if (dayOpen) {
                            Spacer(Modifier.height(10.dp))
                            dayServices
                                .sortedByDescending { it.createdAt }
                                .forEach { service ->
                                    ServiceCard(p, data, service, actions)
                                    Spacer(Modifier.height(9.dp))
                                }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun SummaryTile(
    p: Palette,
    title: String,
    value: String,
    modifier: Modifier,
) {
    Column(
        modifier
            .height(78.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(p.field)
            .border(1.dp, p.border, RoundedCornerShape(16.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, color = p.muted, fontFamily = Vazir, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
        Spacer(Modifier.height(5.dp))
        Text(
            value,
            color = p.text,
            fontFamily = Vazir,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun Chevron(
    p: Palette,
    open: Boolean,
) {
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .border(1.dp, p.border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (open) "⌃" else "⌄", color = p.gold, fontFamily = Vazir, fontSize = 18.sp)
    }
}

@Composable
fun ServiceCard(
    p: Palette,
    data: AppData,
    service: ServiceRecord,
    actions: Actions,
) {
    val context = LocalContext.current
    var details by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(p.card2)
            .border(1.dp, p.border, RoundedCornerShape(17.dp))
            .padding(13.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    service.customer.ifBlank { "بدون نام" },
                    color = p.text,
                    fontFamily = Vazir,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "محل آب‌گیری ${service.source} • تعداد: ${Jalali.faDigits(service.count.toString())}" +
                        if (service.classification.isNotBlank()) " • ${service.classification}" else "",
                    color = p.muted,
                    fontFamily = Vazir,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            StatusChip(p, service)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${amountText(p, data, service.total)} تومان",
                color = p.gold,
                fontFamily = Vazir,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            if (data.settings.showShare) {
                Text(
                    "سهم: ${amountText(p, data, shareOf(service.total, data.settings))}",
                    color = p.muted,
                    fontFamily = Vazir,
                    fontSize = 13.sp,
                )
            }
        }
        if (service.desc.isNotBlank()) {
            Spacer(Modifier.height(5.dp))
            Text(
                service.desc,
                color = p.muted,
                fontFamily = Vazir,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(11.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SmallAction(p, "ویرایش", "edit", Modifier.weight(1f)) { actions.editService(service) }
            SmallAction(
                p,
                if (service.paid) "پرداخت شد" else "پرداخت",
                "check",
                Modifier.weight(1f),
            ) {
                actions.update(
                    data.copy(
                        services =
                            data.services.map {
                                if (it.id == service.id) it.copy(paid = !it.paid, ignored = false) else it
                            },
                    ),
                )
            }
            SmallAction(p, "جزئیات", "eye", Modifier.weight(1f)) { details = true }
            SmallAction(p, "اشتراک", "share", Modifier.weight(1f)) {
                actions.shareText(serviceText(service, data))
            }
            SmallAction(p, "حذف", "trash", Modifier.weight(1f), danger = true) { confirmDelete = true }
        }
    }
    if (details) {
        AlertDialog(
            onDismissRequest = { details = false },
            confirmButton = {
                TextButton(onClick = { details = false }) {
                    Text("بستن", color = p.gold, fontFamily = Vazir)
                }
            },
            title = {
                Text(service.customer, color = p.gold, fontFamily = Vazir, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(serviceText(service, data), color = p.text, fontFamily = Vazir, lineHeight = 25.sp)
                    if (service.phone.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        GoldButton(p, "تماس با مشتری", Modifier.fillMaxWidth()) {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${service.phone}")))
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassButton(p, "کپی", Modifier.weight(1f)) {
                            actions.copyText(serviceText(service, data))
                        }
                        GlassButton(
                            p,
                            if (service.ignored) "برگرداندن" else "نادیده گرفتن",
                            Modifier.weight(1f),
                        ) {
                            actions.update(
                                data.copy(
                                    services =
                                        data.services.map {
                                            if (it.id == service.id) it.copy(ignored = !it.ignored) else it
                                        },
                                ),
                            )
                            details = false
                        }
                    }
                }
            },
            containerColor = p.card2,
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        actions.update(data.copy(services = data.services.filter { it.id != service.id }))
                        confirmDelete = false
                        actions.toast("سرویس حذف شد")
                    },
                ) { Text("حذف", color = p.danger, fontFamily = Vazir) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("انصراف", color = p.muted, fontFamily = Vazir)
                }
            },
            title = { Text("حذف سرویس", color = p.gold, fontFamily = Vazir, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "سرویس «${service.customer}» حذف شود؟",
                    color = p.text,
                    fontFamily = Vazir,
                )
            },
            containerColor = p.card2,
        )
    }
}

@Composable
fun StatusChip(
    p: Palette,
    service: ServiceRecord,
) {
    val label =
        when {
            service.ignored -> "نادیده"
            service.paid -> "پرداخت شده"
            else -> "پرداخت نشده"
        }
    val color =
        when {
            service.ignored -> p.muted
            service.paid -> p.success
            else -> p.danger
        }
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
    ) {
        Text(label, color = color, fontFamily = Vazir, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SmallAction(
    p: Palette,
    label: String,
    icon: String,
    modifier: Modifier,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .height(58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(p.field)
            .border(1.dp, if (danger) p.danger.copy(alpha = 0.45f) else p.border, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        LineIcon(icon, if (danger) p.danger else p.gold, 20.dp)
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            color = if (danger) p.danger else p.text,
            fontFamily = Vazir,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun AddPage(
    p: Palette,
    data: AppData,
    actions: Actions,
    editing: ServiceRecord?,
    clearEditing: () -> Unit,
) {
    var customer by remember(editing?.id) { mutableStateOf(editing?.customer.orEmpty()) }
    var phone by remember(editing?.id) { mutableStateOf(editing?.phone.orEmpty()) }
    var count by remember(editing?.id) { mutableStateOf((editing?.count ?: 1).toString()) }
    var price by remember(editing?.id) {
        mutableStateOf(
            editing
                ?.price
                ?.takeIf { it > 0 }
                ?.let { money(it) }
                .orEmpty(),
        )
    }
    var source by remember(editing?.id) {
        mutableStateOf(editing?.source ?: data.sources.firstOrNull()?.name ?: "نیروگاه")
    }
    var classification by remember(editing?.id) { mutableStateOf(editing?.classification.orEmpty()) }
    var date by remember(editing?.id) { mutableStateOf(editing?.date ?: Jalali.todayIso()) }
    var desc by remember(editing?.id) { mutableStateOf(editing?.desc.orEmpty()) }
    var status by remember(editing?.id) {
        mutableStateOf(
            when {
                editing?.ignored == true -> "نادیده گرفتن"
                editing?.paid == true -> "پرداخت شده"
                else -> "پرداخت نشده"
            },
        )
    }
    var smart by remember { mutableStateOf("") }
    var invoiceUris by remember(editing?.id) { mutableStateOf(editing?.invoiceUris.orEmpty()) }
    var dateDialog by remember { mutableStateOf(false) }

    fun clearForm() {
        customer = ""
        phone = ""
        count = "1"
        price = ""
        source = data.sources.firstOrNull()?.name ?: "نیروگاه"
        classification = ""
        date = Jalali.todayIso()
        desc = ""
        status = "پرداخت نشده"
        smart = ""
        invoiceUris = emptyList()
        clearEditing()
    }

    val context = LocalContext.current

    fun applySmart(text: String) {
        smart = text
        val parsed = parseSmart(text, data)
        if (parsed == null) {
            actions.toast("جمله را کامل‌تر بگو؛ مثلاً: علی دو سرویس سه میلیون نیروگاه پرداخت نشده")
        } else {
            customer = parsed.customer
            count = parsed.count.toString()
            price = money(parsed.price)
            source = parsed.source
            date = parsed.date
            status = if (parsed.paid) "پرداخت شده" else "پرداخت نشده"
            if (parsed.desc.isNotBlank()) desc = parsed.desc
            actions.toast("فرم پر شد؛ قبل از ثبت بررسی کن")
        }
    }

    val speechLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val spoken =
                if (result.resultCode == Activity.RESULT_OK) {
                    result.data
                        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                        ?.firstOrNull()
                        .orEmpty()
                } else {
                    ""
                }
            if (spoken.isBlank()) {
                if (smart.isNotBlank()) {
                    applySmart(smart)
                } else {
                    actions.toast("صدا شنیده نشد؛ دوباره بگو یا جمله را بنویس")
                }
            } else {
                applySmart(spoken)
            }
        }

    fun startSpeech() {
        val intent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "بگو تا پر کنم...")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
        runCatching { speechLauncher.launch(intent) }
            .onFailure {
                if (smart.isNotBlank()) {
                    applySmart(smart)
                } else {
                    actions.toast("تشخیص گفتار فارسی روی این گوشی آماده نیست؛ جمله را بنویس")
                }
            }
    }

    val micPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startSpeech()
            } else if (smart.isNotBlank()) {
                applySmart(smart)
            } else {
                actions.toast("اجازه میکروفون داده نشد؛ جمله را بنویس")
            }
        }

    val countValue = count.toIntOrNull()?.coerceIn(1, 15) ?: 1
    val priceValue = parseMoney(price)
    val waterCost =
        if (data.settings.waterCostEnabled) {
            (data.sources.firstOrNull { it.name == source }?.cost ?: 0) * countValue
        } else {
            0
        }
    val gross = priceValue * countValue
    val net = (gross - waterCost).coerceAtLeast(0)
    val storedPrice = if (countValue == 0) 0 else net / countValue

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        Text(
            if (editing == null) "ثبت سرویس جدید" else "ویرایش سرویس",
            color = p.gold,
            fontFamily = Vazir,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
        )
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(p.field)
                .border(1.dp, p.border, RoundedCornerShape(20.dp))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(p, "spark", 44)
                Spacer(Modifier.width(10.dp))
                Text("◆", color = p.gold, fontFamily = Vazir, fontSize = 11.sp)
                Spacer(Modifier.width(7.dp))
                Text("ثبت هوشمند", color = p.text, fontFamily = Vazir, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(p.border),
                )
            }
            Spacer(Modifier.height(12.dp))
            AppField(
                p = p,
                value = smart,
                onValueChange = { smart = it },
                label = "جمله هوشمند",
                placeholder = "جمله رو بنویس یا بگو…",
                singleLine = false,
                minLines = 2,
            )
            Spacer(Modifier.height(11.dp))
            GoldButton(p, "🎙  بگو تا پر کنم", Modifier.fillMaxWidth()) {
                if (
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    startSpeech()
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        AppField(p, customer, { customer = it }, "نام مشتری", placeholder = "نام مشتری را وارد کنید")
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Bottom) {
            AppField(
                p,
                phone,
                { phone = it },
                "شماره تلفن مشتری",
                Modifier.weight(1f),
                placeholder = "09…",
                keyboardType = KeyboardType.Phone,
            )
            GlassButton(p, "انتخاب مخاطب", Modifier.width(118.dp)) {
                actions.pickContact { name, number ->
                    if (name.isNotBlank()) customer = name
                    if (number.isNotBlank()) phone = number
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        AppDropdown(
            p,
            "تعداد سرویس",
            count,
            (1..15).map { it.toString() },
        ) { count = it }
        Spacer(Modifier.height(14.dp))
        AppField(
            p,
            price,
            { price = if (parseMoney(it) == 0L) it.filter(Char::isDigit) else money(parseMoney(it)) },
            "قیمت هر سرویس (تومان)",
            placeholder = "مبلغ را وارد کنید",
            keyboardType = KeyboardType.Number,
        )
        Spacer(Modifier.height(14.dp))
        AppDropdown(
            p,
            "محل آب‌گیری",
            source,
            data.sources.map { it.name }.ifEmpty { listOf("نیروگاه", "ملارد", "حامد", "حسین") },
        ) { source = it }
        Spacer(Modifier.height(14.dp))
        AppDropdown(
            p,
            "دسته‌بندی",
            classification.ifBlank { "بدون دسته‌بندی" },
            listOf("بدون دسته‌بندی") + data.categories,
        ) { classification = if (it == "بدون دسته‌بندی") "" else it }
        Spacer(Modifier.height(14.dp))
        DiamondLabel(p, "تاریخ سرویس")
        Spacer(Modifier.height(7.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(p.field)
                .border(1.dp, p.border, RoundedCornerShape(15.dp))
                .clickable { dateDialog = true }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(Jalali.dayLabel(date), color = p.text, fontFamily = Vazir, fontSize = 15.sp)
            Text("⌄", color = p.gold, fontFamily = Vazir, fontSize = 20.sp)
        }
        Spacer(Modifier.height(14.dp))
        AppField(
            p,
            desc,
            { desc = it },
            "توضیحات (اختیاری)",
            placeholder = "توضیحات را بنویس",
            singleLine = false,
            minLines = 2,
        )
        Spacer(Modifier.height(16.dp))
        DiamondLabel(p, "عکس فاکتور (اختیاری)")
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            GlassButton(p, "افزودن با دوربین", Modifier.weight(1f)) {
                actions.takeInvoicePhoto { uris -> invoiceUris = invoiceUris + uris }
            }
            GlassButton(p, "افزودن از گالری", Modifier.weight(1f)) {
                actions.pickInvoice { uris -> invoiceUris = invoiceUris + uris }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (invoiceUris.isEmpty()) {
                "هنوز عکسی اضافه نشده"
            } else {
                "${Jalali.faDigits(invoiceUris.size.toString())} عکس فاکتور اضافه شد"
            },
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
        )
        Text(
            "چند عکس فاکتور می‌تونی اضافه کنی.",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(16.dp))
        DiamondLabel(p, "وضعیت سرویس")
        Spacer(Modifier.height(9.dp))
        ChipRow(
            p,
            listOf("نادیده گرفتن", "پرداخت شده", "پرداخت نشده"),
            status,
        ) { status = it }
        Spacer(Modifier.height(7.dp))
        Text(
            "نادیده گرفتن = در محاسبات حساب نمی‌شود.",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(p.field)
                .border(1.dp, p.border, RoundedCornerShape(16.dp))
                .padding(13.dp),
        ) {
            AmountLine(p, "مبلغ کل", gross)
            if (waterCost > 0) AmountLine(p, "هزینه آب", waterCost)
            AmountLine(p, "مبلغ ثبت", net)
            AmountLine(p, "سهم فرشاد", shareOf(net, data.settings))
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GoldButton(
                p,
                if (editing == null) "ثبت سرویس" else "ذخیره ویرایش",
                Modifier.weight(1f),
            ) {
                if (customer.isBlank()) {
                    actions.toast("نام مشتری را بنویس")
                    return@GoldButton
                }
                if (priceValue <= 0) {
                    actions.toast("قیمت هر سرویس را بنویس")
                    return@GoldButton
                }
                val normalizedCustomer =
                    if (data.settings.normalizeNames) {
                        data.services
                            .firstOrNull {
                                normalizeName(it.customer) == normalizeName(customer)
                            }?.customer ?: customer.trim()
                    } else {
                        customer.trim()
                    }
                val record =
                    ServiceRecord(
                        id =
                            editing?.id ?: java.util.UUID
                                .randomUUID()
                                .toString(),
                        customer = normalizedCustomer,
                        phone = phone.trim(),
                        count = countValue,
                        price = storedPrice,
                        source = source,
                        date = date,
                        paid = status == "پرداخت شده",
                        ignored = status == "نادیده گرفتن",
                        classification =
                            classification.ifBlank {
                                if (data.settings.autoClassify) {
                                    data.services
                                        .firstOrNull {
                                            normalizeName(it.customer) == normalizeName(normalizedCustomer) &&
                                                it.classification.isNotBlank()
                                        }?.classification ?: source
                                } else {
                                    ""
                                }
                            },
                        desc = desc.trim(),
                        invoiceUris = invoiceUris,
                        createdAt = editing?.createdAt ?: System.currentTimeMillis(),
                    )
                val nextServices =
                    if (editing == null) {
                        data.services + record
                    } else {
                        data.services.map { if (it.id == record.id) record else it }
                    }
                actions.update(data.copy(services = nextServices))
                actions.toast(if (editing == null) "سرویس ثبت شد" else "ویرایش ذخیره شد")
                clearForm()
                actions.go(Page.Home)
            }
            GlassButton(p, "پاک‌کردن فرم", Modifier.weight(1f)) { clearForm() }
        }
    }
    if (dateDialog) {
        JalaliDateDialog(
            p = p,
            initialIso = date,
            onDismiss = { dateDialog = false },
            onSelect = {
                date = it
                dateDialog = false
            },
        )
    }
}

@Composable
private fun AmountLine(
    p: Palette,
    label: String,
    value: Long,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = p.muted, fontFamily = Vazir, fontSize = 14.sp)
        Text(
            "${money(value)} تومان",
            color = p.text,
            fontFamily = Vazir,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun normalizeName(name: String): String =
    name
        .trim()
        .replace("‌", "")
        .replace("\\s+".toRegex(), "")
        .replace("ي", "ی")
        .replace("ك", "ک")

private fun parseSmart(
    text: String,
    data: AppData,
): ServiceRecord? {
    val clean = text.trim()
    val numbers =
        Regex("[0-9۰-۹]+(?:[,٬][0-9۰-۹]{3})*")
            .findAll(clean)
            .map { parseMoney(it.value) }
            .filter { it > 0 }
            .toList()
    val wordNumbers =
        mapOf(
            "یک" to 1,
            "دو" to 2,
            "سه" to 3,
            "چهار" to 4,
            "پنج" to 5,
            "شش" to 6,
            "هفت" to 7,
            "هشت" to 8,
            "نه" to 9,
            "ده" to 10,
        )
    val count =
        when {
            "دو تا سرویس" in clean || "دو سرویس" in clean -> {
                2
            }

            else -> {
                wordNumbers.entries.firstOrNull { "${it.key} سرویس" in clean }?.value
                    ?: numbers.firstOrNull { it in 1..15 }?.toInt()
                    ?: 1
            }
        }
    var price = numbers.filter { it > 15 }.maxOrNull() ?: 0
    if ("میلیون" in clean && price in 1..999) price *= 1_000_000
    if ("هزار" in clean && price in 1..9999) price *= 1_000
    val source = data.sources.firstOrNull { it.name in clean }?.name ?: "نیروگاه"
    val paid = "پرداخت شده" in clean || "پولشو داده" in clean
    val stopWords =
        setOf(
            "سرویس",
            "تومان",
            "میلیون",
            "هزار",
            "پرداخت",
            "شده",
            "نشده",
            "نیروگاه",
            "ملارد",
            "حامد",
            "حسین",
            "امروز",
            "فردا",
            "دیروز",
        ) + wordNumbers.keys
    val customer =
        clean
            .replace(Regex("[0-9۰-۹,٬]+"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it !in stopWords }
            .take(3)
            .joinToString(" ")
    val date =
        when {
            "فردا" in clean -> LocalDate.now().plusDays(1).toString()
            "دیروز" in clean -> LocalDate.now().minusDays(1).toString()
            else -> Jalali.todayIso()
        }
    return if (clean.isBlank() || customer.isBlank() || price <= 0) {
        null
    } else {
        ServiceRecord(
            customer = customer,
            count = count,
            price = price,
            source = source,
            date = date,
            paid = paid,
        )
    }
}
