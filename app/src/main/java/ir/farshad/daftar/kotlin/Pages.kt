package ir.farshad.daftar.kotlin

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun MemoryPage(
    p: Palette,
    data: AppData,
    actions: Actions,
) {
    var from by remember { mutableStateOf(Jalali.todayIso()) }
    var to by remember { mutableStateOf(Jalali.todayIso()) }
    var picking by remember { mutableStateOf<String?>(null) }
    val services = data.services.filter { it.date in from..to }
    val text = servicesText("خروجی بازه تاریخی ${Jalali.formatIso(from)} تا ${Jalali.formatIso(to)}", services, data)

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(p, "خروجی بازه تاریخی", "bookmark")
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField(p, "از تاریخ", from, Modifier.weight(1f)) { picking = "from" }
            DateField(p, "تا تاریخ", to, Modifier.weight(1f)) { picking = "to" }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            "روی هر فیلد بزن تا تقویم شمسی باز شود.",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(16.dp))
        GoldButton(p, "خروجی متن کل بازه", Modifier.fillMaxWidth()) {
            actions.exportFile("daftar-range.txt", text, "text")
        }
        Spacer(Modifier.height(9.dp))
        GlassButton(p, "اشتراک متن کل بازه", Modifier.fillMaxWidth()) { actions.shareText(text) }
        Spacer(Modifier.height(9.dp))
        GlassButton(p, "فاکتور PDF کل بازه", Modifier.fillMaxWidth()) {
            actions.exportFile("daftar-range.pdf", text, "pdf")
        }
        Spacer(Modifier.height(9.dp))
        GlassButton(p, "ذخیره تصویر بازه", Modifier.fillMaxWidth()) {
            actions.exportFile("daftar-range.png", text, "image")
        }
        Spacer(Modifier.height(18.dp))
        DiamondLabel(p, "جزئیات کلی")
        Spacer(Modifier.height(10.dp))
        if (services.isEmpty()) {
            Text("در این بازه سرویسی ثبت نشده", color = p.muted, fontFamily = Vazir)
        } else {
            services.sortedByDescending { it.date }.forEach { service ->
                ServiceCard(p, data, service, actions)
                Spacer(Modifier.height(9.dp))
            }
        }
    }
    picking?.let { which ->
        JalaliDateDialog(
            p = p,
            initialIso = if (which == "from") from else to,
            onDismiss = { picking = null },
            onSelect = {
                if (which == "from") from = it else to = it
                picking = null
            },
        )
    }
}

@Composable
fun DateField(
    p: Palette,
    label: String,
    iso: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(modifier) {
        DiamondLabel(p, label)
        Spacer(Modifier.height(7.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(p.field)
                .border(1.dp, p.border, RoundedCornerShape(15.dp))
                .clickable { onClick() }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(Jalali.formatIso(iso), color = p.text, fontFamily = Vazir, fontSize = 14.sp)
            Text("⌄", color = p.gold, fontFamily = Vazir, fontSize = 19.sp)
        }
    }
}

private fun periodServices(
    data: AppData,
    period: String,
    selected: String,
): List<ServiceRecord> {
    val today = LocalDate.now()
    return data.services.filter { service ->
        val date = runCatching { LocalDate.parse(service.date) }.getOrElse { today }
        when (period) {
            "روزانه" -> {
                service.date == selected.ifBlank { Jalali.todayIso() }
            }

            "هفتگی" -> {
                !date.isBefore(today.minusDays(6)) && !date.isAfter(today)
            }

            "سالانه" -> {
                Jalali.yearOf(service.date).toString() ==
                    selected.ifBlank { Jalali.yearOf(Jalali.todayIso()).toString() }
            }

            else -> {
                Jalali.monthKey(service.date) == selected.ifBlank { Jalali.monthKey(Jalali.todayIso()) }
            }
        }
    }
}

@Composable
fun ReportsPage(
    p: Palette,
    data: AppData,
    actions: Actions,
) {
    var period by remember { mutableStateOf("ماهانه") }
    var selected by remember { mutableStateOf(Jalali.monthKey(Jalali.todayIso())) }
    val services = periodServices(data, period, selected)
    val active = services.filter { !it.ignored }
    val total = active.sumOf { it.total }
    val unpaid = data.services.filter { !it.paid && !it.ignored }
    val reportText = servicesText("گزارش درآمد $period", services, data)

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(p, "گزارش درآمد", "trend")
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ReportTile(p, "تعداد سرویس‌ها", active.sumOf { it.count }.toString(), Modifier.weight(1f))
            ReportTile(p, "کل درآمد", "${amountText(p, data, total)} تومان", Modifier.weight(1f))
            ReportTile(
                p,
                "سهم فرشاد",
                "${amountText(p, data, shareOf(total, data.settings))} تومان",
                Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(16.dp))
        AppDropdown(p, "بازه گزارش", period, listOf("روزانه", "هفتگی", "ماهانه", "سالانه")) {
            period = it
            selected =
                when (it) {
                    "روزانه" -> Jalali.todayIso()
                    "سالانه" -> Jalali.yearOf(Jalali.todayIso()).toString()
                    "ماهانه" -> Jalali.monthKey(Jalali.todayIso())
                    else -> ""
                }
        }
        Spacer(Modifier.height(14.dp))
        val options =
            when (period) {
                "روزانه" -> {
                    data.services
                        .map { it.date }
                        .distinct()
                        .sortedDescending()
                }

                "سالانه" -> {
                    data.services
                        .map { Jalali.yearOf(it.date).toString() }
                        .distinct()
                        .sortedDescending()
                }

                "ماهانه" -> {
                    data.services
                        .map { Jalali.monthKey(it.date) }
                        .distinct()
                        .sortedDescending()
                }

                else -> {
                    listOf("۷ روز اخیر")
                }
            }.ifEmpty { listOf(selected.ifBlank { "انتخاب کنید" }) }
        AppDropdown(p, "انتخاب بازه", selected.ifBlank { options.first() }, options) { selected = it }
        Spacer(Modifier.height(16.dp))
        GlassButton(p, "خروجی تصویر گزارش", Modifier.fillMaxWidth()) {
            actions.exportFile("daftar-report.png", reportText, "image")
        }
        Spacer(Modifier.height(9.dp))
        GlassButton(p, "خروجی PDF گزارش", Modifier.fillMaxWidth()) {
            actions.exportFile("daftar-report.pdf", reportText, "pdf")
        }
        Spacer(Modifier.height(9.dp))
        GlassButton(p, "کپی گزارش متنی", Modifier.fillMaxWidth()) { actions.copyText(reportText) }
    }

    if (data.settings.unpaidEnabled) {
        Spacer(Modifier.height(16.dp))
        GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("◆", color = p.gold, fontFamily = Vazir, fontSize = 12.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "پرداخت‌نشده‌ها",
                    color = p.gold,
                    fontFamily = Vazir,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                ReportTile(p, "جمع طلب", amountText(p, data, unpaid.sumOf { it.total }), Modifier.weight(1f))
                ReportTile(
                    p,
                    "مشتری",
                    unpaid
                        .map { it.customer }
                        .distinct()
                        .size
                        .toString(),
                    Modifier.weight(1f),
                )
                ReportTile(p, "سرویس", unpaid.sumOf { it.count }.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            if (unpaid.isEmpty()) {
                Text("همه پرداخت شده‌اند ✓", color = p.success, fontFamily = Vazir, fontWeight = FontWeight.Bold)
            } else {
                unpaid.groupBy { it.customer }.toSortedMap().forEach { (customer, customerServices) ->
                    var open by remember(customer) { mutableStateOf(true) }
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
                                .clickable { open = !open },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(customer, color = p.text, fontFamily = Vazir, fontWeight = FontWeight.Bold)
                                Text(
                                    "${customerServices.sumOf { it.count }} سرویس • ${amountText(
                                        p,
                                        data,
                                        customerServices.sumOf { it.total },
                                    )} تومان",
                                    color = p.muted,
                                    fontFamily = Vazir,
                                    fontSize = 13.sp,
                                )
                            }
                            Chevron(p, open)
                        }
                        if (open) {
                            Spacer(Modifier.height(10.dp))
                            customerServices.sortedBy { it.date }.forEach { service ->
                                ServiceCard(p, data, service, actions)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassButton(p, "پرداخت شد", Modifier.weight(1f)) {
                                        actions.update(
                                            data.copy(
                                                services =
                                                    data.services.map {
                                                        if (it.id == service.id) it.copy(paid = true) else it
                                                    },
                                            ),
                                        )
                                    }
                                    GlassButton(p, "نشد", Modifier.weight(1f)) {
                                        actions.toast("هنوز پرداخت نشده")
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(11.dp))
                }
            }
        }
    }
}

@Composable
private fun ReportTile(
    p: Palette,
    title: String,
    value: String,
    modifier: Modifier,
) {
    Column(
        modifier
            .height(86.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(p.field)
            .border(1.dp, p.border, RoundedCornerShape(17.dp))
            .padding(9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, color = p.muted, fontFamily = Vazir, fontSize = 12.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            value,
            color = p.text,
            fontFamily = Vazir,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun NotesPage(
    p: Palette,
    data: AppData,
    actions: Actions,
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("همه یادداشت‌ها") }
    var sort by remember { mutableStateOf("آخرین تغییر") }
    var editing by remember { mutableStateOf<NoteRecord?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<NoteRecord?>(null) }

    val filtered =
        data.notes
            .filter { note ->
                val matchesSearch =
                    search.isBlank() ||
                        listOf(note.title, note.customer, note.details, note.tasks, note.type)
                            .any { search.trim() in it }
                val matchesFilter =
                    when (filter) {
                        "سنجاق‌شده‌ها" -> note.pinned && !note.archived
                        "علاقه‌مندی‌ها" -> note.favourite && !note.archived
                        "بایگانی" -> note.archived
                        "فعال" -> !note.archived
                        else -> true
                    }
                matchesSearch && matchesFilter
            }.sortedWith(
                when (sort) {
                    "تاریخ ایجاد" -> compareByDescending<NoteRecord> { it.date }
                    "عنوان" -> compareBy { it.title.ifBlank { it.customer } }
                    else -> compareByDescending { it.updatedAt }
                },
            ).sortedByDescending { it.pinned }

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(p, "دفتر یادداشت‌ها", "note")
        Spacer(Modifier.height(14.dp))
        GoldButton(p, "＋ یادداشت جدید", Modifier.fillMaxWidth()) {
            editing = null
            showEditor = true
        }
        Spacer(Modifier.height(14.dp))
        AppField(p, search, { search = it }, "جستجو", placeholder = "جستجو در یادداشت‌ها")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            AppDropdown(
                p,
                "نمایش",
                filter,
                listOf("همه یادداشت‌ها", "سنجاق‌شده‌ها", "علاقه‌مندی‌ها", "بایگانی", "فعال"),
                Modifier.weight(1f),
            ) { filter = it }
            AppDropdown(
                p,
                "مرتب‌سازی",
                sort,
                listOf("آخرین تغییر", "تاریخ ایجاد", "عنوان"),
                Modifier.weight(1f),
            ) { sort = it }
        }
        Spacer(Modifier.height(16.dp))
        if (filtered.isEmpty()) {
            Text(
                "یادداشتی پیدا نشد",
                color = p.muted,
                fontFamily = Vazir,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            filtered.forEach { note ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(p.field)
                        .border(1.dp, p.border, RoundedCornerShape(18.dp))
                        .clickable { selected = note }
                        .padding(14.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            note.title.ifBlank { note.customer.ifBlank { note.type } },
                            color = p.text,
                            fontFamily = Vazir,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (note.pinned) LineIcon("pin", p.gold, 20.dp)
                        if (note.favourite) {
                            Spacer(Modifier.width(6.dp))
                            LineIcon("star", p.gold, 20.dp)
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        listOf(note.type, note.customer, Jalali.formatIso(note.date))
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        color = p.muted,
                        fontFamily = Vazir,
                        fontSize = 13.sp,
                    )
                    if (note.details.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            note.details,
                            color = p.text,
                            fontFamily = Vazir,
                            fontSize = 14.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (note.amount > 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${amountText(p, data, note.amount)} تومان",
                            color = p.gold,
                            fontFamily = Vazir,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (note.status.isNotBlank()) {
                        Spacer(Modifier.height(7.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.card2)
                                .border(1.dp, p.border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(
                                note.status,
                                color = p.gold,
                                fontFamily = Vazir,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(11.dp))
            }
        }
    }

    if (showEditor) {
        NoteEditorDialog(
            p = p,
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { note ->
                val next =
                    if (data.notes.any { it.id == note.id }) {
                        data.notes.map { if (it.id == note.id) note else it }
                    } else {
                        data.notes + note
                    }
                actions.update(data.copy(notes = next))
                showEditor = false
                actions.toast("یادداشت ذخیره شد")
            },
        )
    }

    selected?.let { note ->
        AlertDialog(
            onDismissRequest = { selected = null },
            confirmButton = {
                TextButton(onClick = { selected = null }) {
                    Text("بازگشت", color = p.gold, fontFamily = Vazir)
                }
            },
            title = {
                Text(
                    note.title.ifBlank { note.customer.ifBlank { note.type } },
                    color = p.gold,
                    fontFamily = Vazir,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        buildString {
                            appendLine("نوع: ${note.type}")
                            if (note.customer.isNotBlank()) appendLine("مشتری: ${note.customer}")
                            if (note.amount > 0) appendLine("مبلغ: ${money(note.amount)} تومان")
                            appendLine("تاریخ ثبت: ${Jalali.formatIso(note.date)}")
                            if (note.dueDate.isNotBlank()) {
                                appendLine(
                                    "تاریخ دریافت وجه: ${Jalali.formatIso(note.dueDate)}",
                                )
                            }
                            if (note.details.isNotBlank()) appendLine("\n${note.details}")
                            if (note.tasks.isNotBlank()) appendLine("\nکارهای پیگیری:\n${note.tasks}")
                        }.trim(),
                        color = p.text,
                        fontFamily = Vazir,
                        lineHeight = 25.sp,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        SmallAction(p, "سنجاق", "pin", Modifier.weight(1f)) {
                            actions.update(
                                data.copy(
                                    notes =
                                        data.notes.map {
                                            if (it.id ==
                                                note.id
                                            ) {
                                                it.copy(pinned = !it.pinned, updatedAt = System.currentTimeMillis())
                                            } else {
                                                it
                                            }
                                        },
                                ),
                            )
                            selected = null
                        }
                        SmallAction(p, "★", "star", Modifier.weight(1f)) {
                            actions.update(
                                data.copy(
                                    notes =
                                        data.notes.map {
                                            if (it.id ==
                                                note.id
                                            ) {
                                                it
                                                    .copy(
                                                        favourite = !it.favourite,
                                                        updatedAt = System.currentTimeMillis(),
                                                    )
                                            } else {
                                                it
                                            }
                                        },
                                ),
                            )
                            selected = null
                        }
                        SmallAction(p, "ویرایش", "edit", Modifier.weight(1f)) {
                            editing = note
                            selected = null
                            showEditor = true
                        }
                        SmallAction(p, "بایگانی", "archive", Modifier.weight(1f)) {
                            actions.update(
                                data.copy(
                                    notes =
                                        data.notes.map {
                                            if (it.id ==
                                                note.id
                                            ) {
                                                it.copy(archived = !it.archived, updatedAt = System.currentTimeMillis())
                                            } else {
                                                it
                                            }
                                        },
                                ),
                            )
                            selected = null
                        }
                        SmallAction(p, "حذف", "trash", Modifier.weight(1f), danger = true) {
                            actions.update(data.copy(notes = data.notes.filter { it.id != note.id }))
                            selected = null
                            actions.toast("یادداشت حذف شد")
                        }
                    }
                }
            },
            containerColor = p.card2,
        )
    }
}

@Composable
private fun NoteEditorDialog(
    p: Palette,
    initial: NoteRecord?,
    onDismiss: () -> Unit,
    onSave: (NoteRecord) -> Unit,
) {
    var type by remember { mutableStateOf(initial?.type ?: "یادداشت معمولی") }
    var customer by remember { mutableStateOf(initial?.customer.orEmpty()) }
    var amount by remember {
        mutableStateOf(
            initial
                ?.amount
                ?.takeIf { it > 0 }
                ?.let { money(it) }
                .orEmpty(),
        )
    }
    var date by remember { mutableStateOf(initial?.date ?: Jalali.todayIso()) }
    var dueDate by remember { mutableStateOf(initial?.dueDate.orEmpty()) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var details by remember { mutableStateOf(initial?.details.orEmpty()) }
    var tasks by remember { mutableStateOf(initial?.tasks.orEmpty()) }
    var pinned by remember { mutableStateOf(initial?.pinned ?: false) }
    var status by remember { mutableStateOf(initial?.status.orEmpty()) }
    var picking by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        NoteRecord(
                            id =
                                initial?.id ?: java.util.UUID
                                    .randomUUID()
                                    .toString(),
                            type = type,
                            customer = customer.trim(),
                            amount = parseMoney(amount),
                            date = date,
                            dueDate = dueDate,
                            title = title.trim(),
                            details = details.trim(),
                            tasks = tasks.trim(),
                            pinned = pinned,
                            favourite = initial?.favourite ?: false,
                            archived = initial?.archived ?: false,
                            status = status,
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                },
            ) { Text("ذخیره یادداشت", color = p.gold, fontFamily = Vazir) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = p.muted, fontFamily = Vazir) }
        },
        title = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("یادداشت جدید", color = p.gold, fontFamily = Vazir, fontWeight = FontWeight.Bold)
                Text("✕", color = p.muted, fontFamily = Vazir, modifier = Modifier.clickable { onDismiss() })
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                AppDropdown(
                    p,
                    "نوع یادداشت",
                    type,
                    listOf("یادداشت معمولی", "مشتری بدهکار است", "من به مشتری بدهکارم", "دریافتی از بابا"),
                ) { type = it }
                Spacer(Modifier.height(12.dp))
                AppField(p, customer, { customer = it }, "نام مشتری")
                Spacer(Modifier.height(12.dp))
                AppField(
                    p,
                    amount,
                    { amount = if (parseMoney(it) == 0L) it.filter(Char::isDigit) else money(parseMoney(it)) },
                    "مبلغ (تومان)",
                    keyboardType = KeyboardType.Number,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    DateField(p, "تاریخ ثبت", date, Modifier.weight(1f)) { picking = "date" }
                    DateField(
                        p,
                        "تاریخ دریافت وجه",
                        dueDate.ifBlank { date },
                        Modifier.weight(1f),
                    ) { picking = "due" }
                }
                Spacer(Modifier.height(12.dp))
                AppField(p, title, { title = it }, "عنوان کوتاه")
                Spacer(Modifier.height(12.dp))
                AppField(p, details, { details = it }, "جزئیات و توضیحات", singleLine = false, minLines = 3)
                Spacer(Modifier.height(12.dp))
                AppField(
                    p,
                    tasks,
                    { tasks = it },
                    "کارهای پیگیری (هر مورد در یک خط)",
                    singleLine = false,
                    minLines = 2,
                )
                ToggleRow(p, "سنجاق‌کردن", "", pinned) { pinned = it }
                Spacer(Modifier.height(8.dp))
                DiamondLabel(p, "وضعیت")
                Spacer(Modifier.height(8.dp))
                val statuses = listOf("مهم", "پرداخت نشده", "پرداخت شده", "یادآوری شود", "طلبکارم", "بدهکارم")
                statuses.chunked(3).forEach { row ->
                    ChipRow(p, row, status) { status = if (status == it) "" else it }
                    Spacer(Modifier.height(7.dp))
                }
            }
        },
        containerColor = p.card2,
    )
    picking?.let { which ->
        JalaliDateDialog(
            p = p,
            initialIso = if (which == "date") date else dueDate.ifBlank { date },
            onDismiss = { picking = null },
            onSelect = {
                if (which == "date") date = it else dueDate = it
                picking = null
            },
        )
    }
}

@Composable
fun ClassifyPage(
    p: Palette,
    data: AppData,
    actions: Actions,
) {
    var search by remember { mutableStateOf("") }
    var period by remember { mutableStateOf("گزارش سالانه") }
    var selectedYear by remember { mutableStateOf(Jalali.yearOf(Jalali.todayIso()).toString()) }
    var newCategory by remember { mutableStateOf("") }
    var showNewCategory by remember { mutableStateOf(false) }
    var selectedCustomer by remember { mutableStateOf<String?>(null) }

    val periodKey =
        when (period) {
            "گزارش روزانه" -> "روزانه"
            "گزارش هفتگی" -> "هفتگی"
            "گزارش ماهانه" -> "ماهانه"
            else -> "سالانه"
        }
    val services =
        periodServices(data, periodKey, selectedYear)
            .filter { service ->
                search.isBlank() ||
                    search.trim() in service.customer ||
                    search.trim() in service.classification ||
                    search.trim() in service.source
            }

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(p, "طبقه‌بندی سرویس‌ها", "layers")
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Bottom) {
            AppField(p, search, { search = it }, "جستجو", Modifier.weight(1f), placeholder = "نام مشتری یا دسته")
            GlassButton(p, "پاک‌کردن جستجو", Modifier.width(128.dp)) { search = "" }
        }
        Spacer(Modifier.height(14.dp))
        AppDropdown(
            p,
            "بازه گزارش",
            period,
            listOf("گزارش روزانه", "گزارش هفتگی", "گزارش ماهانه", "گزارش سالانه"),
        ) { period = it }
        Spacer(Modifier.height(14.dp))
        val years =
            data.services
                .map { Jalali.yearOf(it.date).toString() }
                .distinct()
                .sortedDescending()
                .ifEmpty { listOf(selectedYear) }
        AppDropdown(p, "سال موردنظر", selectedYear, years) { selectedYear = it }
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "پروژه‌ها و دسته‌ها",
                color = p.gold,
                fontFamily = Vazir,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            GlassButton(p, "+ دسته جدید", Modifier.width(118.dp)) { showNewCategory = true }
        }
        Spacer(Modifier.height(12.dp))
        if (showNewCategory) {
            AppField(p, newCategory, { newCategory = it }, "نام دسته یا پروژه")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                GoldButton(p, "ایجاد دسته", Modifier.weight(1f)) {
                    val name = newCategory.trim()
                    if (name.isNotBlank() && name !in data.categories) {
                        actions.update(data.copy(categories = data.categories + name))
                        actions.toast("دسته ساخته شد")
                    }
                    newCategory = ""
                    showNewCategory = false
                }
                GlassButton(p, "انصراف", Modifier.weight(1f)) { showNewCategory = false }
            }
            Spacer(Modifier.height(14.dp))
        }

        val categories =
            (data.categories + services.map { it.classification.ifBlank { "بدون دسته‌بندی" } })
                .distinct()
        if (categories.isEmpty()) {
            Text("دسته‌ای وجود ندارد", color = p.muted, fontFamily = Vazir)
        }
        categories.forEach { category ->
            val categoryServices =
                services.filter {
                    it.classification.ifBlank { "بدون دسته‌بندی" } == category && !it.ignored
                }
            var open by remember(category, period, selectedYear, search) { mutableStateOf(true) }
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
                        .clickable { open = !open },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            category,
                            color = p.text,
                            fontFamily = Vazir,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                        Text(
                            "${categoryServices.sumOf { it.count }} سرویس • ${amountText(
                                p,
                                data,
                                categoryServices.sumOf { it.total },
                            )} تومان",
                            color = p.muted,
                            fontFamily = Vazir,
                            fontSize = 13.sp,
                        )
                    }
                    Chevron(p, open)
                }
                if (open) {
                    Spacer(Modifier.height(10.dp))
                    categoryServices.groupBy { it.customer }.toSortedMap().forEach { (customer, customerServices) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.card2)
                                .border(1.dp, p.border, RoundedCornerShape(14.dp))
                                .clickable { selectedCustomer = customer }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(customer, color = p.text, fontFamily = Vazir, fontWeight = FontWeight.Bold)
                                Text(
                                    "${customerServices.sumOf { it.count }} سرویس",
                                    color = p.muted,
                                    fontFamily = Vazir,
                                    fontSize = 12.sp,
                                )
                            }
                            Text(
                                "${amountText(p, data, customerServices.sumOf { it.total })} تومان",
                                color = p.gold,
                                fontFamily = Vazir,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
            Spacer(Modifier.height(11.dp))
        }

        if (data.settings.smartSuggestions) {
            val similar =
                data.services
                    .map { it.customer }
                    .distinct()
                    .groupBy { normalizeForSuggestion(it) }
                    .values
                    .filter { it.size > 1 }
            if (similar.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                DiamondLabel(p, "پیشنهادهای هوشمند")
                Spacer(Modifier.height(9.dp))
                similar.forEach { names ->
                    Text(
                        "نام‌های شبیه هم: ${names.joinToString("، ")}",
                        color = p.muted,
                        fontFamily = Vazir,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }

    selectedCustomer?.let { customer ->
        val customerServices = data.services.filter { it.customer == customer }
        AlertDialog(
            onDismissRequest = { selectedCustomer = null },
            confirmButton = {
                TextButton(onClick = { selectedCustomer = null }) {
                    Text("بستن", color = p.gold, fontFamily = Vazir)
                }
            },
            title = { Text(customer, color = p.gold, fontFamily = Vazir, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        servicesText("صورت‌حساب $customer", customerServices, data),
                        color = p.text,
                        fontFamily = Vazir,
                        lineHeight = 24.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassButton(p, "کپی صورت‌حساب", Modifier.weight(1f)) {
                            actions.copyText(servicesText("صورت‌حساب $customer", customerServices, data))
                        }
                        GlassButton(p, "اشتراک", Modifier.weight(1f)) {
                            actions.shareText(servicesText("صورت‌حساب $customer", customerServices, data))
                        }
                    }
                }
            },
            containerColor = p.card2,
        )
    }
}

private fun normalizeForSuggestion(name: String): String =
    name
        .trim()
        .replace("‌", "")
        .replace("\\s+".toRegex(), "")
        .replace("ي", "ی")
        .replace("ك", "ک")

@Composable
fun CloudPage(
    p: Palette,
    data: AppData,
    actions: Actions,
) {
    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(p, "پشتیبان‌گیری در حساب گوگل", "shield")
        Spacer(Modifier.height(16.dp))
        Text(
            "حساب گوگل: وارد نشده",
            color = p.text,
            fontFamily = Vazir,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(9.dp))
        Text(
            "اتصال به گوگل برقرار نشد. اینترنتت رو بررسی کن و دکمه ورود رو بزن تا دوباره تلاش کنه.",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 14.sp,
            lineHeight = 23.sp,
        )
        Spacer(Modifier.height(18.dp))
        GoldButton(p, "همگام‌سازی همین الان", Modifier.fillMaxWidth()) {
            actions.toast("اول باید با حساب گوگل وارد شوی")
        }
        Spacer(Modifier.height(10.dp))
        GlassButton(p, "گرفتن فایل پشتیبان", Modifier.fillMaxWidth()) {
            actions.exportFile("daftar-backup.json", data.toJson().toString(2), "text")
        }
        Spacer(Modifier.height(10.dp))
        GlassButton(p, "ورود با حساب گوگل", Modifier.fillMaxWidth()) {
            actions.toast("ورود گوگل در این نسخه جدا هنوز وصل نشده؛ داده‌ها فعلاً فقط روی همین گوشی‌اند")
        }
        Spacer(Modifier.height(10.dp))
        GlassButton(p, "خروج از حساب", Modifier.fillMaxWidth()) {
            actions.toast("حساب گوگلی وارد نشده")
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "بعد از ورود، تغییرات خودکار همگام می‌شن؛ اینترنت لازمه.",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 14.sp,
            lineHeight = 23.sp,
        )
    }
}
