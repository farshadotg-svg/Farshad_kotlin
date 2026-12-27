package ir.farshad.daftar.kotlin

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

@Composable
fun SettingsPage(
    p: Palette,
    data: AppData,
    actions: Actions,
) {
    val context = LocalContext.current
    val settings = data.settings

    fun updateSettings(next: AppSettings) = actions.update(data.copy(settings = next))

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(
            p,
            "تنظیمات برنامه",
            "sun",
            "ظاهر، ثبت سرویس، سهم، امنیت و داده‌ها — همه‌چیز یکجا",
        )
    }
    Spacer(Modifier.height(16.dp))

    NoticesSettings(p, data, actions)
    Spacer(Modifier.height(16.dp))
    RemindersSettings(p, data, actions)
    Spacer(Modifier.height(16.dp))

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(p, "ظاهر برنامه", "sun", "تم و نمایش برنامه را اینجا تنظیم کن.")
        Spacer(Modifier.height(14.dp))
        Text("حالت نمایش", color = p.text, fontFamily = Vazir, fontWeight = FontWeight.Bold)
        Text(
            "تم روز روشن و شفاف، تم شب تیره و چشم‌نواز",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(11.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ThemeChoice(
                p,
                "☀ تم روز",
                "روشن",
                selected = !settings.dark,
                modifier = Modifier.weight(1f),
            ) { updateSettings(settings.copy(dark = false)) }
            ThemeChoice(
                p,
                "☾ تم شب",
                "تیره",
                selected = settings.dark,
                modifier = Modifier.weight(1f),
            ) { updateSettings(settings.copy(dark = true)) }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            "حالت فعال: ${if (settings.dark) "تم شب" else "تم روز"}",
            color = p.gold,
            fontFamily = Vazir,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
        ToggleRow(
            p,
            "✦ انیمیشن ستاره‌ها",
            "ستاره‌های چشمک‌زن پس‌زمینه کهکشان",
            settings.stars,
        ) { updateSettings(settings.copy(stars = it)) }
        Text("A اندازه متن", color = p.text, fontFamily = Vazir, fontWeight = FontWeight.Bold)
        Text("برای خوانایی بهتر، متن‌ها بزرگ‌تر شوند", color = p.muted, fontFamily = Vazir, fontSize = 13.sp)
        Spacer(Modifier.height(9.dp))
        ChipRow(
            p,
            listOf("معمولی", "بزرگ"),
            if (settings.largeText) "بزرگ" else "معمولی",
        ) { updateSettings(settings.copy(largeText = it == "بزرگ")) }
    }
    Spacer(Modifier.height(16.dp))

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(
            p,
            "سهم، هدف و فاکتور",
            "person",
            "پول، هدف روزانه و اطلاعاتی که روی فاکتور چاپ می‌شود.",
        )
        Spacer(Modifier.height(14.dp))
        Text("⅓ سهم فرشاد", color = p.text, fontFamily = Vazir, fontWeight = FontWeight.Bold)
        Text(
            "الان ${shareLabel(settings)} است؛ در خانه، گزارش‌ها و فاکتور به‌روز می‌شود",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
            lineHeight = 21.sp,
        )
        Spacer(Modifier.height(11.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShareChoice(p, "۲۵٪", "یک‌چهارم", settings.shareMode == "1/4", Modifier.weight(1f)) {
                updateSettings(settings.copy(shareMode = "1/4"))
            }
            ShareChoice(p, "۳۳٪", "یک‌سوم", settings.shareMode == "1/3", Modifier.weight(1f)) {
                updateSettings(settings.copy(shareMode = "1/3"))
            }
            ShareChoice(p, "۵۰٪", "نصف", settings.shareMode == "1/2", Modifier.weight(1f)) {
                updateSettings(settings.copy(shareMode = "1/2"))
            }
            ShareChoice(p, "سفارشی", "درصد خودت", settings.shareMode == "custom", Modifier.weight(1f)) {
                updateSettings(settings.copy(shareMode = "custom"))
            }
        }
        if (settings.shareMode == "custom") {
            Spacer(Modifier.height(12.dp))
            AppField(
                p,
                settings.customSharePercent.toString(),
                {
                    updateSettings(
                        settings.copy(
                            customSharePercent = it.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 100) ?: 0,
                        ),
                    )
                },
                "٪ از هر سرویس",
                keyboardType = KeyboardType.Number,
            )
        }
        Spacer(Modifier.height(16.dp))
        var goalText by remember(settings.goal) { mutableStateOf(money(settings.goal)) }
        AppField(
            p,
            goalText,
            {
                goalText = if (parseMoney(it) == 0L) it.filter(Char::isDigit) else money(parseMoney(it))
                updateSettings(settings.copy(goal = parseMoney(it)))
            },
            "هدف درآمد روزانه",
            placeholder = "تومان در روز",
            keyboardType = KeyboardType.Number,
        )
        Text(
            "یک نوار پیشرفت کوچک در صفحه خانه نشان داده می‌شود • تومان در روز",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(14.dp))
        AppField(
            p,
            settings.invoicePhone,
            { updateSettings(settings.copy(invoicePhone = it)) },
            "شماره تماس در فاکتور",
            placeholder = "شماره تماس",
            keyboardType = KeyboardType.Phone,
        )
        Text(
            "روی فاکتور چاپی و تصویری، زیر نام برنامه نمایش داده می‌شود تا مشتری زنگ بزند",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
            lineHeight = 21.sp,
        )
        ToggleRow(
            p,
            "نمایش سهم فرشاد",
            "سهم در خانه، گزارش‌ها و فاکتور دیده شود یا نه",
            settings.showShare,
        ) { updateSettings(settings.copy(showShare = it)) }
    }
    Spacer(Modifier.height(16.dp))

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(p, "هوشمند", "spark", "کمک‌های خودکار برنامه؛ هر کدام را دوست نداری خاموش کن.")
        ToggleRow(
            p,
            "پیشنهادهای هوشمند",
            "نام‌های شبیه هم که در دو دسته جدا افتاده‌اند را نشان بده",
            settings.smartSuggestions,
        ) { updateSettings(settings.copy(smartSuggestions = it)) }
        ToggleRow(
            p,
            "یکسان‌سازی خودکار نام مشتری",
            "«علی‌محمدی» و «علی محمدی» را یکی حساب کن و با همان املای قبلی ذخیره کن",
            settings.normalizeNames,
        ) { updateSettings(settings.copy(normalizeNames = it)) }
        ToggleRow(
            p,
            "دسته‌بندی خودکار",
            "سرویس‌های جدید به‌صورت خودکار دسته‌بندی شوند",
            settings.autoClassify,
        ) { updateSettings(settings.copy(autoClassify = it)) }
    }
    Spacer(Modifier.height(16.dp))

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(p, "قابلیت‌های جدید", "spark", "هر قابلیت را خواستی روشن یا خاموش کن.")
        ToggleRow(p, "خلاصه امروز", "خلاصه کار امروز در خانه", settings.todaySummary) {
            updateSettings(settings.copy(todaySummary = it))
        }
        ToggleRow(p, "هدف روزانه", "نمایش هدف روزانه در خانه و ویجت", settings.goalEnabled) {
            updateSettings(settings.copy(goalEnabled = it))
        }
        ToggleRow(p, "هزینه آب محل‌ها", "کم‌کردن خودکار هزینه آب از مبلغ سرویس", settings.waterCostEnabled) {
            updateSettings(settings.copy(waterCostEnabled = it))
        }
        ToggleRow(p, "پرداخت‌نشده‌ها", "لیست طلب مشتری‌ها در گزارش‌ها", settings.unpaidEnabled) {
            updateSettings(settings.copy(unpaidEnabled = it))
        }
        ToggleRow(p, "زمان‌بندی ویجت", "پاک شدن خودکار سرویس از ویجت", settings.widgetTimingEnabled) {
            updateSettings(settings.copy(widgetTimingEnabled = it))
        }
        ChipRow(
            p,
            listOf("12 ساعت", "24 ساعت", "48 ساعت", "72 ساعت"),
            "${settings.widgetTimingHours} ساعت",
        ) {
            updateSettings(settings.copy(widgetTimingHours = it.filter(Char::isDigit).toIntOrNull() ?: 24))
        }
    }
    Spacer(Modifier.height(16.dp))

    WaterSourcesSettings(p, data, actions)
    Spacer(Modifier.height(16.dp))

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(p, "حریم خصوصی", "eye", "وقتی گوشی را به کسی نشان می‌دهی، پول‌ها دیده نشوند.")
        ToggleRow(
            p,
            "پنهان کردن مبالغ",
            "مبلغ‌ها تار می‌شوند تا کسی از روی صفحه نخواند؛ با زدن دوباره برمی‌گردند",
            settings.hideAmounts,
        ) { updateSettings(settings.copy(hideAmounts = it)) }
    }
    Spacer(Modifier.height(16.dp))

    SecuritySettings(p, data, actions)
    Spacer(Modifier.height(16.dp))

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(p, "داده‌ها و پشتیبان", "archive", "پشتیبان بگیر، بازیابی کن یا به اتصال گوگل برو.")
        ToggleRow(
            p,
            "همگام‌سازی خودکار گوگل",
            "حساب گوگل وارد نشده؛ اول از بخش اتصال گوگل وارد شو.",
            settings.autoSync,
        ) { updateSettings(settings.copy(autoSync = it)) }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton(p, "گرفتن فایل پشتیبان", Modifier.weight(1f)) {
                actions.exportFile("daftar-backup.json", data.toJson().toString(2), "text")
            }
            GlassButton(p, "بازیابی پشتیبان", Modifier.weight(1f)) { actions.importBackup() }
        }
        Spacer(Modifier.height(10.dp))
        GlassButton(p, "پشتیبان گوگل (اتصال گوگل)", Modifier.fillMaxWidth()) {
            actions.go(Page.Cloud)
        }
    }
    Spacer(Modifier.height(16.dp))

    var confirmClear by remember { mutableStateOf(false) }
    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(p, "منطقه خطر", "trash", "این کارها برگشت‌پذیر نیستند؛ با دقت انجام بده.")
        Spacer(Modifier.height(12.dp))
        Text("پاک‌کردن همه داده‌ها", color = p.danger, fontFamily = Vazir, fontWeight = FontWeight.Bold)
        Text(
            "همه سرویس‌ها، دسته‌بندی‌ها و یادداشت‌ها پاک می‌شوند. قفل الگو، تم و تنظیمات دست نمی‌خورند.",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
            lineHeight = 21.sp,
        )
        Spacer(Modifier.height(12.dp))
        GlassButton(p, "پاک‌کردن همه داده‌ها", Modifier.fillMaxWidth(), danger = true) {
            confirmClear = true
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        actions.update(
                            data.copy(
                                services = emptyList(),
                                notes = emptyList(),
                                categories = emptyList(),
                            ),
                        )
                        confirmClear = false
                        actions.toast("همه داده‌ها پاک شد")
                    },
                ) { Text("پاک‌کردن", color = p.danger, fontFamily = Vazir) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("انصراف", color = p.muted, fontFamily = Vazir)
                }
            },
            title = { Text("پاک‌کردن همه داده‌ها", color = p.gold, fontFamily = Vazir, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "همه سرویس‌ها، دسته‌بندی‌ها و یادداشت‌ها پاک شوند؟",
                    color = p.text,
                    fontFamily = Vazir,
                )
            },
            containerColor = p.card2,
        )
    }
    Spacer(Modifier.height(16.dp))

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HaloF(p)
            Spacer(Modifier.height(10.dp))
            Text(
                "FARSHAD SMART NOTEBOOK",
                color = p.muted,
                fontFamily = Vazir,
                fontSize = 12.sp,
                letterSpacing = 1.4.sp,
            )
            Text(
                "دفتر هوشمند فرشاد",
                color = p.text,
                fontFamily = Vazir,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text("نسخه 1.0-kotlin", color = p.muted, fontFamily = Vazir, fontSize = 13.sp)
        }
    }
}

private fun shareLabel(settings: AppSettings): String =
    when (settings.shareMode) {
        "1/4" -> "یک‌چهارم (۲۵٪)"
        "1/2" -> "نصف (۵۰٪)"
        "custom" -> "${Jalali.faDigits(settings.customSharePercent.toString())}٪"
        else -> "یک‌سوم (۳۳٪)"
    }

@Composable
private fun ThemeChoice(
    p: Palette,
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .height(82.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) p.goldSoft else p.field)
            .border(1.dp, p.border, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            title,
            color = if (selected) p.selectedText else p.text,
            fontFamily = Vazir,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
        Text(
            subtitle,
            color = if (selected) p.selectedText else p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun ShareChoice(
    p: Palette,
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .height(76.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) p.goldSoft else p.field)
            .border(1.dp, p.border, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            title,
            color = if (selected) p.selectedText else p.text,
            fontFamily = Vazir,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
        )
        Text(
            subtitle,
            color = if (selected) p.selectedText else p.muted,
            fontFamily = Vazir,
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun NoticesSettings(
    p: Palette,
    data: AppData,
    actions: Actions,
) {
    var text by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("مهم") }
    var duration by remember { mutableStateOf("همیشه") }
    var until by remember { mutableStateOf(Jalali.todayIso()) }
    var dateDialog by remember { mutableStateOf(false) }

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(
            p,
            "اطلاعیه مهم",
            "megaphone",
            "اطلاعیه‌ها بالای صفحه اصلی، زیر هدر و بالای کارت‌های درآمد امروز نمایش داده می‌شوند. می‌توانی چند اطلاعیه اضافه کنی.",
        )
        Spacer(Modifier.height(14.dp))
        AppField(
            p,
            text,
            { text = it },
            "متن اطلاعیه",
            placeholder = "متن اطلاعیه را بنویس…",
            singleLine = false,
            minLines = 2,
        )
        Spacer(Modifier.height(12.dp))
        ChipRow(p, listOf("مهم", "یادآوری", "اطلاع"), type) { type = it }
        Spacer(Modifier.height(14.dp))
        DiamondLabel(p, "مدت نمایش اطلاعیه")
        Spacer(Modifier.height(9.dp))
        ChipRow(
            p,
            listOf("همیشه", "فقط امروز", "۳ روز", "۷ روز", "تا تاریخ مشخص"),
            duration,
        ) {
            duration = it
            if (it == "تا تاریخ مشخص") dateDialog = true
        }
        if (duration == "تا تاریخ مشخص") {
            Spacer(Modifier.height(9.dp))
            Text(
                "تا ${Jalali.formatIso(until)}",
                color = p.gold,
                fontFamily = Vazir,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { dateDialog = true },
            )
        }
        ToggleRow(
            p,
            "نمایش اطلاعیه‌ها",
            "همه اطلاعیه‌ها با هم روشن و خاموش شوند",
            data.settings.noticesEnabled,
        ) {
            actions.update(data.copy(settings = data.settings.copy(noticesEnabled = it)))
        }
        ToggleRow(
            p,
            "چشمک‌زن بودن آیکن‌ها",
            "برای جلب توجه، آیکن اطلاعیه‌ها چشمک بزند",
            data.settings.noticesBlink,
        ) {
            actions.update(data.copy(settings = data.settings.copy(noticesBlink = it)))
        }
        Spacer(Modifier.height(10.dp))
        GoldButton(p, "＋ افزودن اطلاعیه", Modifier.fillMaxWidth()) {
            if (text.isBlank()) {
                actions.toast("متن اطلاعیه را بنویس")
            } else {
                actions.update(
                    data.copy(
                        notices =
                            data.notices +
                                NoticeRecord(
                                    text = text.trim(),
                                    type = type,
                                    duration = duration,
                                    until = if (duration == "تا تاریخ مشخص") until else "",
                                ),
                    ),
                )
                text = ""
                actions.toast("اطلاعیه اضافه شد")
            }
        }
        if (data.notices.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            data.notices.forEach { notice ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(p.field)
                        .border(1.dp, p.border, RoundedCornerShape(15.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            notice.text,
                            color = p.text,
                            fontFamily = Vazir,
                            fontSize = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${notice.type} • ${notice.duration}" +
                                if (notice.until.isNotBlank()) " • تا ${Jalali.formatIso(notice.until)}" else "",
                            color = p.muted,
                            fontFamily = Vazir,
                            fontSize = 12.sp,
                        )
                    }
                    IconBadge(p, "trash", 38) {
                        actions.update(data.copy(notices = data.notices.filter { it.id != notice.id }))
                    }
                }
                Spacer(Modifier.height(9.dp))
            }
        }
    }
    if (dateDialog) {
        JalaliDateDialog(
            p = p,
            initialIso = until,
            onDismiss = { dateDialog = false },
            onSelect = {
                until = it
                dateDialog = false
            },
        )
    }
}

@Composable
private fun RemindersSettings(
    p: Palette,
    data: AppData,
    actions: Actions,
) {
    val context = LocalContext.current
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                sendTestNotification(context)
            } else {
                actions.toast("اجازه نوتیفیکیشن داده نشد")
            }
        }

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(
            p,
            "نوتیفیکیشن یادآور",
            "bell",
            "می‌توانی چند یادآور بسازی؛ هرکدام تاریخ و ساعت خودش را دارد.",
        )
        Spacer(Modifier.height(14.dp))
        data.reminders.forEachIndexed { index, reminder ->
            ReminderEditor(p, data, actions, reminder, index + 1)
            Spacer(Modifier.height(14.dp))
        }
        GoldButton(p, "＋ افزودن یادآور", Modifier.fillMaxWidth()) {
            actions.update(data.copy(reminders = data.reminders + ReminderRecord()))
        }
        Spacer(Modifier.height(10.dp))
        GlassButton(p, "تست نوتیفیکیشن", Modifier.fillMaxWidth()) {
            if (
                Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                sendTestNotification(context)
            }
        }
        val active = data.reminders.firstOrNull { it.enabled }
        if (active != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                "یادآور فعاله",
                color = p.success,
                fontFamily = Vazir,
                fontWeight = FontWeight.Bold,
            )
            Text(
                reminderScheduleText(active),
                color = p.muted,
                fontFamily = Vazir,
                fontSize = 13.sp,
            )
        }
    }
}

private fun reminderScheduleText(reminder: ReminderRecord): String {
    val start =
        runCatching {
            val parts = reminder.time.split(":")
            parts[0].toInt() * 60 + parts[1].toInt()
        }.getOrElse { 8 * 60 }
    val times =
        (0 until reminder.repeatCount).joinToString("→") { index ->
            val minute = start + index * reminder.repeatMinutes
            "%02d:%02d".format((minute / 60) % 24, minute % 60)
        }
    val interval =
        when (reminder.repeatMinutes) {
            15 -> "۱۵ دقیقه"
            30 -> "۳۰ دقیقه"
            60 -> "۱ ساعت"
            else -> "۲ ساعت"
        }
    return "$times\n${Jalali.faDigits(reminder.repeatCount.toString())} بار، هر $interval"
}

@Composable
private fun ReminderEditor(
    p: Palette,
    data: AppData,
    actions: Actions,
    reminder: ReminderRecord,
    number: Int,
) {
    var dateDialog by remember { mutableStateOf(false) }

    fun update(next: ReminderRecord) {
        actions.update(
            data.copy(
                reminders = data.reminders.map { if (it.id == reminder.id) next else it },
            ),
        )
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(p.field)
            .border(1.dp, p.border, RoundedCornerShape(18.dp))
            .padding(13.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "یادآور ${Jalali.faDigits(number.toString())}",
                color = p.gold,
                fontFamily = Vazir,
                fontWeight = FontWeight.Bold,
            )
            if (data.reminders.size > 1) {
                IconBadge(p, "trash", 36) {
                    actions.update(data.copy(reminders = data.reminders.filter { it.id != reminder.id }))
                }
            }
        }
        Spacer(Modifier.height(11.dp))
        AppField(p, reminder.text, { update(reminder.copy(text = it)) }, "متن یادآور")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            DateField(p, "تاریخ یادآور", reminder.date, Modifier.weight(1f)) { dateDialog = true }
            AppField(
                p,
                reminder.time,
                { update(reminder.copy(time = it.take(5))) },
                "ساعت یادآور",
                Modifier.weight(1f),
                placeholder = "08:00",
                keyboardType = KeyboardType.Number,
            )
        }
        Spacer(Modifier.height(12.dp))
        DiamondLabel(p, "فاصله تکرار")
        Spacer(Modifier.height(8.dp))
        ChipRow(
            p,
            listOf("۱۵ دقیقه", "نیم ساعت", "۱ ساعت", "۲ ساعت"),
            when (reminder.repeatMinutes) {
                15 -> "۱۵ دقیقه"
                30 -> "نیم ساعت"
                60 -> "۱ ساعت"
                else -> "۲ ساعت"
            },
        ) {
            update(
                reminder.copy(
                    repeatMinutes =
                        when (it) {
                            "۱۵ دقیقه" -> 15
                            "نیم ساعت" -> 30
                            "۱ ساعت" -> 60
                            else -> 120
                        },
                ),
            )
        }
        Spacer(Modifier.height(12.dp))
        DiamondLabel(p, "تعداد تکرار")
        Spacer(Modifier.height(8.dp))
        ChipRow(
            p,
            listOf("۱ بار", "۲ بار", "۳ بار", "۴ بار", "۶ بار"),
            "${Jalali.faDigits(reminder.repeatCount.toString())} بار",
        ) {
            val count = it.first().toString().let { digit -> "۱۲۳۴۵۶".indexOf(digit) + 1 }
            update(reminder.copy(repeatCount = count.coerceAtLeast(1)))
        }
        ToggleRow(
            p,
            "فعال بودن یادآور",
            "سر ساعت تنظیم‌شده نوتیف بیاید",
            reminder.enabled,
        ) { update(reminder.copy(enabled = it)) }
        GoldButton(p, "ذخیره یادآور", Modifier.fillMaxWidth()) {
            actions.toast("یادآور ذخیره شد")
        }
    }
    if (dateDialog) {
        JalaliDateDialog(
            p = p,
            initialIso = reminder.date,
            onDismiss = { dateDialog = false },
            onSelect = {
                update(reminder.copy(date = it))
                dateDialog = false
            },
        )
    }
}

private fun sendTestNotification(context: Context) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        manager.createNotificationChannel(
            NotificationChannel(
                "daftar_reminders",
                "یادآورهای دفتر هوشمند فرشاد",
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }
    val notification =
        NotificationCompat
            .Builder(context, "daftar_reminders")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("دفتر هوشمند فرشاد")
            .setContentText("تست نوتیفیکیشن یادآور")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
    runCatching {
        NotificationManagerCompat.from(context).notify(1001, notification)
    }
    android.widget.Toast
        .makeText(context, "نوتیفیکیشن تست فرستاده شد", android.widget.Toast.LENGTH_SHORT)
        .show()
}

@Composable
private fun WaterSourcesSettings(
    p: Palette,
    data: AppData,
    actions: Actions,
) {
    var selected by remember {
        mutableStateOf(
            data.sources
                .firstOrNull()
                ?.name
                .orEmpty(),
        )
    }
    var costText by remember(selected, data.sources) {
        mutableStateOf(
            data.sources
                .firstOrNull { it.name == selected }
                ?.cost
                ?.takeIf { it > 0 }
                ?.let { money(it) }
                .orEmpty(),
        )
    }
    var newSource by remember { mutableStateOf("") }

    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(
            p,
            "محل‌های آب‌گیری",
            "drop",
            "روی هر محل بزن تا هزینه آبش را وارد کنی؛ ضربدر حذفش می‌کند. محل‌های اینجا در ثبت سرویس و ویجت دیده می‌شوند.",
        )
        Spacer(Modifier.height(14.dp))
        data.sources.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                row.forEach { source ->
                    Row(
                        Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (source.name == selected) p.goldSoft else p.field)
                            .border(1.dp, p.border, RoundedCornerShape(16.dp))
                            .clickable { selected = source.name }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                source.name,
                                color = if (source.name == selected) p.selectedText else p.text,
                                fontFamily = Vazir,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                if (source.cost > 0) "${money(source.cost)} تومان" else "بدون هزینه",
                                color = if (source.name == selected) p.selectedText else p.muted,
                                fontFamily = Vazir,
                                fontSize = 12.sp,
                                maxLines = 1,
                            )
                        }
                        Text(
                            "×",
                            color = if (source.name == selected) p.selectedText else p.danger,
                            fontFamily = Vazir,
                            fontSize = 20.sp,
                            modifier =
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        actions.update(
                                            data.copy(sources = data.sources.filter { it.name != source.name }),
                                        )
                                    }.padding(top = 2.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(9.dp))
        }
        if (selected.isNotBlank()) {
            AppField(
                p,
                costText,
                { costText = if (parseMoney(it) == 0L) it.filter(Char::isDigit) else money(parseMoney(it)) },
                "هزینه آب «$selected» (تومان)",
                keyboardType = KeyboardType.Number,
            )
            Spacer(Modifier.height(10.dp))
            GoldButton(p, "ذخیره هزینه", Modifier.fillMaxWidth()) {
                actions.update(
                    data.copy(
                        sources =
                            data.sources.map {
                                if (it.name == selected) it.copy(cost = parseMoney(costText)) else it
                            },
                    ),
                )
                actions.toast("هزینه آب ذخیره شد")
            }
            Spacer(Modifier.height(14.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Bottom) {
            AppField(p, newSource, { newSource = it }, "محل جدید", Modifier.weight(1f))
            GoldButton(p, "+ افزودن", Modifier.width(112.dp)) {
                val name = newSource.trim()
                if (name.isNotBlank() && data.sources.none { it.name == name }) {
                    actions.update(data.copy(sources = data.sources + WaterSource(name)))
                    selected = name
                    newSource = ""
                }
            }
        }
    }
}

@Composable
private fun SecuritySettings(
    p: Palette,
    data: AppData,
    actions: Actions,
) {
    var showPattern by remember { mutableStateOf(false) }
    GlassCard(p, Modifier.fillMaxWidth(), radius = 26) {
        SectionTitle(
            p,
            "امنیت برنامه",
            "lock",
            "برای جلوگیری از ورود دیگران، الگوی ورود تعریف کن. در نسخه اندروید، اثر انگشت گوشی هم فعال می‌شود.",
        )
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(p, "lock", 48)
            Spacer(Modifier.width(11.dp))
            Column {
                Text("◈ قفل الگو", color = p.text, fontFamily = Vazir, fontWeight = FontWeight.Bold)
                Text("الگوی ورود به برنامه", color = p.muted, fontFamily = Vazir, fontSize = 13.sp)
                Text(
                    if (data.settings.pattern.isBlank()) "غیرفعال" else "فعال",
                    color = if (data.settings.pattern.isBlank()) p.muted else p.success,
                    fontFamily = Vazir,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(13.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GoldButton(p, "تعریف یا تغییر الگو", Modifier.weight(1f)) { showPattern = true }
            GlassButton(p, "غیرفعال‌کردن قفل", Modifier.weight(1f)) {
                actions.update(data.copy(settings = data.settings.copy(pattern = "", fingerprintEnabled = false)))
                actions.toast("قفل الگو غیرفعال شد")
            }
        }
        ToggleRow(
            p,
            "اثر انگشت گوشی",
            "بعد از تعریف الگو، ورود با اثر انگشت هم ممکن شود",
            data.settings.fingerprintEnabled,
        ) { enabled ->
            if (enabled && data.settings.pattern.isBlank()) {
                actions.toast("اول الگوی ورود را تعریف کن")
            } else {
                actions.update(
                    data.copy(settings = data.settings.copy(fingerprintEnabled = enabled)),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "وضعیت قفل: ${if (data.settings.pattern.isBlank()) "غیرفعال" else "فعال"}",
            color = p.muted,
            fontFamily = Vazir,
            fontSize = 13.sp,
        )
    }
    if (showPattern) {
        AlertDialog(
            onDismissRequest = { showPattern = false },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPattern = false }) {
                    Text("انصراف", color = p.muted, fontFamily = Vazir)
                }
            },
            title = { Text("تعریف الگو", color = p.gold, fontFamily = Vazir, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "حداقل چهار نقطه را به ترتیب بزن.",
                        color = p.muted,
                        fontFamily = Vazir,
                    )
                    Spacer(Modifier.height(16.dp))
                    PatternPad(p) { pattern ->
                        actions.update(data.copy(settings = data.settings.copy(pattern = pattern)))
                        showPattern = false
                        actions.toast("الگو ذخیره شد")
                    }
                }
            },
            containerColor = p.card2,
        )
    }
}
