package ir.farshad.daftar.kotlin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.OutputStream
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

enum class Page(
    val title: String,
    val icon: String,
) {
    Home("خانه", "home"),
    Add("ثبت سرویس", "dropPlus"),
    Memory("حافظه", "bookmark"),
    Reports("گزارش‌ها", "trend"),
    Notes("یادداشت‌ها", "note"),
    Classify("طبقه‌بندی", "layers"),
    Cloud("اتصال گوگل", "shield"),
    Settings("تنظیمات", "gauge"),
}

class Actions(
    val update: (AppData) -> Unit,
    val toast: (String) -> Unit,
    val go: (Page) -> Unit,
    val editService: (ServiceRecord) -> Unit,
    val shareText: (String) -> Unit,
    val copyText: (String) -> Unit,
    val exportFile: (String, String, String) -> Unit,
    val importBackup: () -> Unit,
    val pickInvoice: ((List<String>) -> Unit) -> Unit,
    val takeInvoicePhoto: ((List<String>) -> Unit) -> Unit,
    val pickContact: ((String, String) -> Unit) -> Unit,
)

@Composable
fun DaftarApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("daftar_kotlin_full", Context.MODE_PRIVATE) }
    var data by remember {
        mutableStateOf(
            runCatching {
                val saved = prefs.getString("data_json", null)
                if (saved.isNullOrBlank()) AppData() else appDataFromJson(saved)
            }.getOrElse { AppData() },
        )
    }
    var page by remember { mutableStateOf(Page.Home) }
    var editing by remember { mutableStateOf<ServiceRecord?>(null) }
    var calculator by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(data.settings.pattern.isNotBlank()) }
    var pendingExport by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var invoiceCallback by remember { mutableStateOf<((List<String>) -> Unit)?>(null) }
    var cropQueue by remember { mutableStateOf<List<String>>(emptyList()) }
    var croppedInvoices by remember { mutableStateOf<List<String>>(emptyList()) }

    fun beginInvoiceCrop(uris: List<String>) {
        if (uris.isEmpty()) {
            invoiceCallback = null
        } else {
            croppedInvoices = emptyList()
            cropQueue = uris
        }
    }

    fun finishInvoiceCrop(cancelled: Boolean = false) {
        val callback = invoiceCallback
        val result = if (cancelled) emptyList() else croppedInvoices
        cropQueue = emptyList()
        croppedInvoices = emptyList()
        invoiceCallback = null
        callback?.invoke(result)
    }
    var contactCallback by remember { mutableStateOf<((String, String) -> Unit)?>(null) }

    fun save(next: AppData) {
        data = next
        DaftarStore.save(context, next)
    }

    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
            val pending = pendingExport
            if (uri != null && pending != null) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        writeExport(out, pending.second, pending.third)
                    }
                    Toast.makeText(context, "فایل ذخیره شد", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "ذخیره فایل انجام نشد", Toast.LENGTH_SHORT).show()
                }
            }
            pendingExport = null
        }
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                runCatching {
                    val text =
                        context.contentResolver
                            .openInputStream(uri)
                            ?.bufferedReader()
                            ?.use { it.readText() }
                            ?: error("empty")
                    save(appDataFromJson(text))
                    Toast.makeText(context, "پشتیبان بازیابی شد", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "فایل پشتیبان خوانده نشد", Toast.LENGTH_SHORT).show()
                }
            }
        }
    val invoiceLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }
            beginInvoiceCrop(uris.map { it.toString() })
        }
    val cameraLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
            if (bitmap != null) {
                runCatching {
                    val file = java.io.File(context.cacheDir, "invoice-${System.currentTimeMillis()}.png")
                    file.outputStream().use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    beginInvoiceCrop(listOf(file.absolutePath))
                }
            }
            if (bitmap == null) invoiceCallback = null
        }
    val contactLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIndex =
                                cursor.getColumnIndex(android.provider.ContactsContract.Contacts.DISPLAY_NAME)
                            val name = if (nameIndex >= 0) cursor.getString(nameIndex).orEmpty() else ""
                            val idIndex = cursor.getColumnIndex(android.provider.ContactsContract.Contacts._ID)
                            val contactId = if (idIndex >= 0) cursor.getString(idIndex).orEmpty() else ""
                            var phone = ""
                            if (contactId.isNotBlank()) {
                                context.contentResolver
                                    .query(
                                        android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                        arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER),
                                        android.provider.ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                                        arrayOf(contactId),
                                        null,
                                    )?.use { phoneCursor ->
                                        if (phoneCursor.moveToFirst()) {
                                            phone = phoneCursor.getString(0).orEmpty()
                                        }
                                    }
                            }
                            contactCallback?.invoke(name, phone)
                        }
                    }
                }
            }
            contactCallback = null
        }

    val actions =
        Actions(
            update = ::save,
            toast = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() },
            go = { next ->
                if (next != Page.Add) editing = null
                page = next
            },
            editService = {
                editing = it
                page = Page.Add
            },
            shareText = { text ->
                val intent =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                context.startActivity(Intent.createChooser(intent, "اشتراک"))
            },
            copyText = { text ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("دفتر هوشمند فرشاد", text))
                Toast.makeText(context, "کپی شد", Toast.LENGTH_SHORT).show()
            },
            exportFile = { name, content, kind ->
                pendingExport = Triple(name, content, kind)
                exportLauncher.launch(name)
            },
            importBackup = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            pickInvoice = { callback ->
                invoiceCallback = callback
                invoiceLauncher.launch(arrayOf("image/*"))
            },
            takeInvoicePhoto = { callback ->
                invoiceCallback = callback
                cameraLauncher.launch(null)
            },
            pickContact = { callback ->
                contactCallback = callback
                contactLauncher.launch(null)
            },
        )

    val p = palette(data.settings.dark)
    Rtl {
        val density = LocalDensity.current
        androidx.compose.runtime.CompositionLocalProvider(
            LocalDensity provides Density(density.density, if (data.settings.largeText) 1.15f else 1f),
        ) {
            Box(Modifier.fillMaxSize()) {
                GalaxyBackground(p, data.settings.stars)
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Header(
                        p = p,
                        data = data,
                        onTheme = {
                            save(data.copy(settings = data.settings.copy(dark = !data.settings.dark)))
                        },
                        onCalculator = { calculator = true },
                        onCloud = { page = Page.Cloud },
                    )
                    if (page == Page.Home && data.settings.noticesEnabled && data.notices.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        NoticesBar(p, data)
                    }
                    if (page == Page.Home && data.settings.goalEnabled) {
                        Spacer(Modifier.height(12.dp))
                        GoalBar(p, data)
                    }
                    Spacer(Modifier.height(14.dp))
                    StatsRow(p, data)
                    Spacer(Modifier.height(14.dp))
                    MenuGrid(p, page) { next ->
                        if (next != Page.Add) editing = null
                        page = next
                    }
                    Spacer(Modifier.height(16.dp))
                    AnimatedContent(
                        targetState = page,
                        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                        label = "page",
                    ) { current ->
                        Column {
                            when (current) {
                                Page.Home -> HomePage(p, data, actions)
                                Page.Add -> AddPage(p, data, actions, editing) { editing = null }
                                Page.Memory -> MemoryPage(p, data, actions)
                                Page.Reports -> ReportsPage(p, data, actions)
                                Page.Notes -> NotesPage(p, data, actions)
                                Page.Classify -> ClassifyPage(p, data, actions)
                                Page.Cloud -> CloudPage(p, data, actions)
                                Page.Settings -> SettingsPage(p, data, actions)
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Footer(p)
                    Spacer(Modifier.height(10.dp))
                }
                if (calculator) {
                    CalculatorDialog(p) { calculator = false }
                }
                cropQueue.firstOrNull()?.let { source ->
                    InvoiceCropDialog(
                        p = p,
                        source = source,
                        onConfirm = { cropped ->
                            croppedInvoices = croppedInvoices + cropped
                            cropQueue = cropQueue.drop(1)
                            if (cropQueue.isEmpty()) finishInvoiceCrop()
                        },
                        onCancel = { finishInvoiceCrop(cancelled = true) },
                    )
                }
                if (locked) {
                    PatternLockOverlay(
                        p = p,
                        expected = data.settings.pattern,
                        fingerprintEnabled = data.settings.fingerprintEnabled,
                        onUnlock = { locked = false },
                    )
                }
            }
        }
    }
}

private fun writeExport(
    out: OutputStream,
    content: String,
    kind: String,
) {
    when (kind) {
        "pdf" -> {
            val document = PdfDocument()
            val lines = content.lines()
            var pageNumber = 1
            var index = 0
            while (index < lines.size || pageNumber == 1) {
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
                val page = document.startPage(pageInfo)
                val paint =
                    Paint().apply {
                        color = android.graphics.Color.BLACK
                        textSize = 15f
                        isAntiAlias = true
                    }
                var y = 48f
                paint.textSize = 19f
                paint.isFakeBoldText = true
                page.canvas.drawText("دفتر هوشمند فرشاد", 420f, y, paint)
                y += 34f
                paint.textSize = 14f
                paint.isFakeBoldText = false
                var count = 0
                while (index < lines.size && count < 42) {
                    page.canvas.drawText(lines[index].take(90), 42f, y, paint)
                    y += 22f
                    index++
                    count++
                }
                document.finishPage(page)
                pageNumber++
                if (index >= lines.size) break
            }
            document.writeTo(out)
            document.close()
        }

        "image" -> {
            val lines = content.lines().take(48)
            val bitmap = Bitmap.createBitmap(1080, maxOf(720, 180 + lines.size * 42), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.rgb(27, 18, 51))
            val paint =
                Paint().apply {
                    color = android.graphics.Color.rgb(240, 201, 120)
                    textSize = 42f
                    isAntiAlias = true
                    isFakeBoldText = true
                }
            canvas.drawText("دفتر هوشمند فرشاد", 620f, 80f, paint)
            paint.color = android.graphics.Color.WHITE
            paint.textSize = 31f
            paint.isFakeBoldText = false
            lines.forEachIndexed { index, line ->
                canvas.drawText(line.take(58), 56f, 150f + index * 42f, paint)
            }
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        else -> {
            out.write(content.toByteArray(Charsets.UTF_8))
        }
    }
}

@Composable
private fun Header(
    p: Palette,
    data: AppData,
    onTheme: () -> Unit,
    onCalculator: () -> Unit,
    onCloud: () -> Unit,
) {
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(1000)
        }
    }
    val today = Jalali.todayIso()
    GlassCard(p, Modifier.fillMaxWidth(), radius = 28) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HaloF(p)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "دفتر هوشمند فرشاد",
                    color = p.text,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = Vazir,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "FARSHAD SMART NOTEBOOK",
                    color = p.muted,
                    fontSize = 12.sp,
                    fontFamily = Vazir,
                    letterSpacing = 1.4.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            HeaderPill(p, "${Jalali.weekdayIso(today)} ${Jalali.formatIso(today)}")
            HeaderPill(p, now.format(DateTimeFormatter.ofPattern("HH:mm:ss")))
            IconBadge(p, "shield", 44, onClick = onCloud)
            IconBadge(p, "calc", 44, onClick = onCalculator)
            IconBadge(p, if (p.dark) "sun" else "moon", 44, onClick = onTheme)
        }
    }
}

@Composable
private fun HeaderPill(
    p: Palette,
    text: String,
) {
    Box(
        Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(p.field)
            .border(1.dp, p.border, RoundedCornerShape(22.dp))
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = p.gold, fontFamily = Vazir, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun NoticesBar(
    p: Palette,
    data: AppData,
) {
    var selected by remember { mutableStateOf<NoticeRecord?>(null) }
    val active =
        data.notices.filter { notice ->
            when (notice.duration) {
                "فقط امروز" -> LocalDate.ofEpochDay(notice.createdAt / 86_400_000) == LocalDate.now()
                "۳ روز" -> System.currentTimeMillis() - notice.createdAt <= 3L * 86_400_000
                "۷ روز" -> System.currentTimeMillis() - notice.createdAt <= 7L * 86_400_000
                "تا تاریخ مشخص" -> notice.until.isBlank() || notice.until >= Jalali.todayIso()
                else -> true
            }
        }
    if (active.isEmpty()) return
    GlassCard(p, Modifier.fillMaxWidth(), radius = 20) {
        active.forEach { notice ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { selected = notice }
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.alpha(
                        if (data.settings.noticesBlink) {
                            val transition =
                                androidx.compose.animation.core
                                    .rememberInfiniteTransition(label = "noticeBlink")
                            val blink by transition.animateFloat(
                                initialValue = 0.25f,
                                targetValue = 1f,
                                animationSpec =
                                    androidx.compose.animation.core.infiniteRepeatable(
                                        androidx.compose.animation.core
                                            .tween(650),
                                        androidx.compose.animation.core.RepeatMode.Reverse,
                                    ),
                                label = "blink",
                            )
                            blink
                        } else {
                            1f
                        },
                    ),
                ) {
                    LineIcon("megaphone", p.gold, 22.dp)
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    notice.text,
                    color = p.text,
                    fontFamily = Vazir,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(notice.type, color = p.gold, fontFamily = Vazir, fontSize = 12.sp)
            }
        }
    }
    selected?.let { notice ->
        AlertDialog(
            onDismissRequest = { selected = null },
            confirmButton = {
                TextButton(onClick = { selected = null }) {
                    Text("بستن", color = p.gold, fontFamily = Vazir)
                }
            },
            title = { Text(notice.type, color = p.gold, fontFamily = Vazir, fontWeight = FontWeight.Bold) },
            text = { Text(notice.text, color = p.text, fontFamily = Vazir, lineHeight = 26.sp) },
            containerColor = p.card2,
        )
    }
}

@Composable
private fun GoalBar(
    p: Palette,
    data: AppData,
) {
    val todayServices = data.services.filter { it.date == Jalali.todayIso() && !it.ignored }
    val share = shareOf(todayServices.sumOf { it.total }, data.settings)
    val goal = data.settings.goal.coerceAtLeast(1)
    val fraction = (share.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    val animated by animateFloatAsState(fraction, tween(900), label = "goal")
    val percent = (fraction * 100).toInt()
    GlassCard(p, Modifier.fillMaxWidth(), radius = 20) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LineIcon("target", p.text, 24.dp)
            Spacer(Modifier.width(9.dp))
            Text(
                "هدف امروز: ${money(goal)} — سهم تو: ${money(share)} (${Jalali.faDigits(percent.toString())}٪)",
                color = p.text,
                fontFamily = Vazir,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(p.field),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(animated)
                    .height(12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(p.goldSoft, p.gold))),
            )
        }
    }
}

@Composable
private fun StatsRow(
    p: Palette,
    data: AppData,
) {
    val todayServices = data.services.filter { it.date == Jalali.todayIso() && !it.ignored }
    val income = todayServices.sumOf { it.total }
    val share = shareOf(income, data.settings)
    val count = todayServices.sumOf { it.count }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatCard(p, "chart", "درآمد امروز", amountText(p, data, income), "تومان", Modifier.weight(1f))
        StatCard(p, "person", "سهم فرشاد امروز", amountText(p, data, share), "تومان", Modifier.weight(1f))
        StatCard(p, "drop", "سرویس‌های امروز", count.toString(), "سرویس", Modifier.weight(1f))
    }
}

fun amountText(
    p: Palette,
    data: AppData,
    value: Long,
): String = if (data.settings.hideAmounts) "••••••" else money(value)

@Composable
private fun StatCard(
    p: Palette,
    icon: String,
    title: String,
    value: String,
    unit: String,
    modifier: Modifier,
) {
    GlassCard(p, modifier.height(176.dp), radius = 24) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            IconBadge(p, icon, 54)
            Text(
                title,
                color = p.gold,
                fontFamily = Vazir,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                value,
                color = p.gold,
                fontFamily = Vazir,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(unit, color = p.muted, fontFamily = Vazir, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MenuGrid(
    p: Palette,
    selected: Page,
    onSelect: (Page) -> Unit,
) {
    val rows =
        listOf(
            listOf(Page.Home, Page.Add, Page.Memory, Page.Reports),
            listOf(Page.Notes, Page.Classify, Page.Cloud, Page.Settings),
        )
    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        rows.forEachIndexed { rowIndex, row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                row.forEach { item ->
                    val isSelected = item == selected
                    Column(
                        Modifier
                            .weight(1f)
                            .height(108.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) {
                                    Brush.linearGradient(listOf(p.gold, p.goldSoft))
                                } else {
                                    Brush.linearGradient(listOf(p.card, p.card2))
                                },
                            ).border(1.dp, p.border, RoundedCornerShape(20.dp))
                            .clickable { onSelect(item) }
                            .padding(vertical = 10.dp, horizontal = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconBadge(p, item.icon, 56, selected = isSelected)
                        Text(
                            item.title,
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
            if (rowIndex == 0) Spacer(Modifier.height(9.dp))
        }
    }
}

@Composable
private fun Footer(p: Palette) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("◆", color = p.gold, fontFamily = Vazir, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            "طراحی شده با عشق برای Farshad Moqadam❤️",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text("◆", color = p.gold, fontFamily = Vazir, fontSize = 12.sp)
    }
}

@Composable
fun CalculatorDialog(
    p: Palette,
    onClose: () -> Unit,
) {
    var display by remember { mutableStateOf("0") }
    var accumulator by remember { mutableStateOf<Double?>(null) }
    var operation by remember { mutableStateOf<String?>(null) }
    var fresh by remember { mutableStateOf(true) }

    fun calculate(): Double {
        val current = display.replace(",", "").toDoubleOrNull() ?: 0.0
        val previous = accumulator ?: return current
        return when (operation) {
            "+" -> previous + current
            "−" -> previous - current
            "×" -> previous * current
            "÷" -> if (current == 0.0) 0.0 else previous / current
            else -> current
        }
    }

    fun format(value: Double): String = if (value % 1.0 == 0.0) money(value.toLong()) else value.toString().take(14)

    fun press(key: String) {
        when (key) {
            "C" -> {
                display = "0"
                accumulator = null
                operation = null
                fresh = true
            }

            "⌫" -> {
                display = if (display.length <= 1) "0" else display.dropLast(1)
            }

            "+", "−", "×", "÷" -> {
                accumulator = calculate()
                operation = key
                display = format(accumulator ?: 0.0)
                fresh = true
            }

            "=" -> {
                display = format(calculate())
                accumulator = null
                operation = null
                fresh = true
            }

            "%" -> {
                display = format((display.replace(",", "").toDoubleOrNull() ?: 0.0) / 100)
            }

            else -> {
                display =
                    if (fresh || display == "0") {
                        if (key == ".") "0." else key
                    } else {
                        display + key
                    }
                fresh = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(onClick = onClose) { Text("بستن", color = p.gold, fontFamily = Vazir) }
        },
        title = { Text("ماشین حساب", color = p.gold, fontFamily = Vazir, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.field)
                        .border(1.dp, p.border, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(display, color = p.text, fontFamily = Vazir, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                listOf(
                    listOf("C", "⌫", "%", "÷"),
                    listOf("7", "8", "9", "×"),
                    listOf("4", "5", "6", "−"),
                    listOf("1", "2", "3", "+"),
                    listOf("0", ".", "="),
                ).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { key ->
                            val gold = key in listOf("÷", "×", "−", "+", "=")
                            Box(
                                Modifier
                                    .weight(if (key == "0") 2f else 1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(if (gold) p.goldSoft else p.card2)
                                    .border(1.dp, p.border, RoundedCornerShape(15.dp))
                                    .clickable { press(key) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    key,
                                    color = if (gold) p.selectedText else p.text,
                                    fontFamily = Vazir,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        },
        containerColor = p.card2,
    )
}

@Composable
fun JalaliDateDialog(
    p: Palette,
    initialIso: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val initial = runCatching { LocalDate.parse(initialIso) }.getOrElse { LocalDate.now() }
    val initialJalali = Jalali.toJalali(initial)
    var year by remember { mutableStateOf(initialJalali.first.toString()) }
    var month by remember { mutableStateOf(initialJalali.second.toString()) }
    var day by remember { mutableStateOf(initialJalali.third.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val y = year.toIntOrNull() ?: initialJalali.first
                    val m = (month.toIntOrNull() ?: initialJalali.second).coerceIn(1, 12)
                    val d = (day.toIntOrNull() ?: initialJalali.third).coerceIn(1, 31)
                    onSelect(Jalali.fromJalali(y, m, d).toString())
                },
            ) { Text("انتخاب تاریخ", color = p.gold, fontFamily = Vazir) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = p.muted, fontFamily = Vazir) }
        },
        title = { Text("تقویم شمسی", color = p.gold, fontFamily = Vazir, fontWeight = FontWeight.Bold) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppField(p, year, { year = it.filter(Char::isDigit).take(4) }, "سال", Modifier.weight(1f))
                AppField(p, month, { month = it.filter(Char::isDigit).take(2) }, "ماه", Modifier.weight(1f))
                AppField(p, day, { day = it.filter(Char::isDigit).take(2) }, "روز", Modifier.weight(1f))
            }
        },
        containerColor = p.card2,
    )
}

@Composable
fun PatternPad(
    p: Palette,
    onPattern: (String) -> Unit,
) {
    var selected by remember { mutableStateOf(listOf<Int>()) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        for (row in 0 until 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                for (col in 0 until 3) {
                    val dot = row * 3 + (3 - col)
                    val active = dot in selected
                    Box(
                        Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(if (active) p.goldSoft else p.field)
                            .border(1.dp, p.border, CircleShape)
                            .clickable {
                                if (dot !in selected) selected = selected + dot
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (active) p.selectedText else p.gold),
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton(p, "پاک‌کردن", Modifier.weight(1f)) { selected = emptyList() }
            GoldButton(p, "تأیید الگو", Modifier.weight(1f), enabled = selected.size >= 4) {
                onPattern(selected.joinToString("-"))
                selected = emptyList()
            }
        }
    }
}

@Composable
private fun PatternLockOverlay(
    p: Palette,
    expected: String,
    fingerprintEnabled: Boolean,
    onUnlock: () -> Unit,
) {
    val context = LocalContext.current
    var error by remember { mutableStateOf("") }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(p.bg))
            .padding(22.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(p, Modifier.fillMaxWidth(), radius = 28) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HaloF(p)
                Spacer(Modifier.height(14.dp))
                Text(
                    "دفتر هوشمند فرشاد",
                    color = p.text,
                    fontFamily = Vazir,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text("✧", color = p.gold, fontFamily = Vazir, fontSize = 20.sp)
                Text(
                    "ورود به برنامه",
                    color = p.gold,
                    fontFamily = Vazir,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (error.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, color = p.danger, fontFamily = Vazir)
                }
                Spacer(Modifier.height(20.dp))
                PatternPad(p) { pattern ->
                    if (pattern == expected) onUnlock() else error = "الگو درست نیست؛ دوباره بزن"
                }
                if (fingerprintEnabled) {
                    Spacer(Modifier.height(14.dp))
                    GlassButton(p, "باز کردن با اثر انگشت", Modifier.fillMaxWidth()) {
                        authenticateFingerprint(context, onUnlock) { error = it }
                    }
                }
            }
        }
    }
}

fun serviceText(
    service: ServiceRecord,
    data: AppData,
): String {
    val share = shareOf(service.total, data.settings)
    return buildString {
        appendLine("دفتر هوشمند فرشاد")
        appendLine("مشتری: ${service.customer}")
        if (service.phone.isNotBlank()) appendLine("تلفن: ${service.phone}")
        appendLine("تاریخ: ${Jalali.dayLabel(service.date)}")
        appendLine("تعداد سرویس: ${service.count}")
        appendLine("قیمت هر سرویس: ${money(service.price)} تومان")
        appendLine("محل آب‌گیری: ${service.source}")
        if (service.classification.isNotBlank()) appendLine("دسته‌بندی: ${service.classification}")
        appendLine("مبلغ کل: ${money(service.total)} تومان")
        if (data.settings.showShare) appendLine("سهم فرشاد: ${money(share)} تومان")
        appendLine(
            "وضعیت: " +
                when {
                    service.ignored -> "نادیده گرفته شده"
                    service.paid -> "پرداخت شده"
                    else -> "پرداخت نشده"
                },
        )
        if (service.desc.isNotBlank()) appendLine("توضیحات: ${service.desc}")
        if (data.settings.invoicePhone.isNotBlank()) appendLine("تماس: ${data.settings.invoicePhone}")
    }.trim()
}

fun servicesText(
    title: String,
    services: List<ServiceRecord>,
    data: AppData,
): String {
    val active = services.filter { !it.ignored }
    val total = active.sumOf { it.total }
    return buildString {
        appendLine(title)
        appendLine("تعداد سرویس‌ها: ${active.sumOf { it.count }}")
        appendLine("کل درآمد: ${money(total)} تومان")
        if (data.settings.showShare) appendLine("سهم فرشاد: ${money(shareOf(total, data.settings))} تومان")
        appendLine()
        services.sortedWith(compareBy({ it.date }, { it.createdAt })).forEach { service ->
            appendLine(
                "${Jalali.formatIso(service.date)} | ${service.customer} | ${service.count} سرویس | " +
                    "${money(service.total)} تومان | ${service.source} | " +
                    when {
                        service.ignored -> "نادیده"
                        service.paid -> "پرداخت شده"
                        else -> "پرداخت نشده"
                    },
            )
            if (service.desc.isNotBlank()) appendLine("توضیحات: ${service.desc}")
        }
        if (data.settings.invoicePhone.isNotBlank()) {
            appendLine()
            appendLine("تماس: ${data.settings.invoicePhone}")
        }
    }.trim()
}
