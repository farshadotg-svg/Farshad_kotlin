package ir.farshad.daftar.kotlin

import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

data class ServiceRecord(
    val id: String = UUID.randomUUID().toString(),
    val customer: String = "",
    val phone: String = "",
    val count: Int = 1,
    val price: Long = 0,
    val source: String = "نیروگاه",
    val date: String = Jalali.todayIso(),
    val paid: Boolean = false,
    val ignored: Boolean = false,
    val classification: String = "",
    val desc: String = "",
    val invoiceUris: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
) {
    val total: Long get() = price * count
}

data class NoteRecord(
    val id: String = UUID.randomUUID().toString(),
    val type: String = "یادداشت معمولی",
    val customer: String = "",
    val amount: Long = 0,
    val date: String = Jalali.todayIso(),
    val dueDate: String = "",
    val title: String = "",
    val details: String = "",
    val tasks: String = "",
    val pinned: Boolean = false,
    val favourite: Boolean = false,
    val archived: Boolean = false,
    val status: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

data class NoticeRecord(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val type: String = "مهم",
    val duration: String = "همیشه",
    val until: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

data class ReminderRecord(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val date: String = Jalali.todayIso(),
    val time: String = "08:00",
    val repeatMinutes: Int = 30,
    val repeatCount: Int = 4,
    val enabled: Boolean = true,
)

data class WaterSource(
    val name: String,
    val cost: Long = 0,
)

data class AppSettings(
    val dark: Boolean = true,
    val stars: Boolean = true,
    val largeText: Boolean = false,
    val shareMode: String = "1/3",
    val customSharePercent: Int = 33,
    val goal: Long = 12_000_000,
    val goalEnabled: Boolean = true,
    val invoicePhone: String = "",
    val showShare: Boolean = true,
    val smartSuggestions: Boolean = true,
    val normalizeNames: Boolean = true,
    val autoClassify: Boolean = false,
    val todaySummary: Boolean = true,
    val waterCostEnabled: Boolean = true,
    val unpaidEnabled: Boolean = true,
    val widgetTimingEnabled: Boolean = false,
    val widgetTimingHours: Int = 24,
    val noticesEnabled: Boolean = true,
    val noticesBlink: Boolean = false,
    val hideAmounts: Boolean = false,
    val pattern: String = "",
    val fingerprintEnabled: Boolean = false,
    val autoSync: Boolean = false,
)

data class AppData(
    val services: List<ServiceRecord> = emptyList(),
    val notes: List<NoteRecord> = emptyList(),
    val notices: List<NoticeRecord> = emptyList(),
    val reminders: List<ReminderRecord> = listOf(ReminderRecord()),
    val categories: List<String> = emptyList(),
    val sources: List<WaterSource> =
        listOf(
            WaterSource("نیروگاه"),
            WaterSource("ملارد"),
            WaterSource("حامد"),
            WaterSource("حسین"),
        ),
    val settings: AppSettings = AppSettings(),
)

object Jalali {
    private val monthNames =
        listOf(
            "فروردین",
            "اردیبهشت",
            "خرداد",
            "تیر",
            "مرداد",
            "شهریور",
            "مهر",
            "آبان",
            "آذر",
            "دی",
            "بهمن",
            "اسفند",
        )
    private val weekNames =
        listOf("دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه", "یکشنبه")

    fun todayIso(): String = LocalDate.now().toString()

    fun toJalali(date: LocalDate): Triple<Int, Int, Int> {
        val gy = date.year
        val gm = date.monthValue
        val gd = date.dayOfMonth
        val gDays = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        var jy = if (gy <= 1600) 0 else 979
        var year = if (gy <= 1600) gy - 621 else gy - 1600
        val year2 = if (gm > 2) year + 1 else year
        var days =
            365 * year + (year2 + 3) / 4 - (year2 + 99) / 100 + (year2 + 399) / 400 -
                80 + gd + gDays[gm - 1]
        jy += 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm =
            if (days < 186) {
                1 + days / 31
            } else {
                7 + (days - 186) / 30
            }
        val jd =
            if (days < 186) {
                1 + days % 31
            } else {
                1 + (days - 186) % 30
            }
        return Triple(jy, jm, jd)
    }

    fun fromJalali(
        jy: Int,
        jm: Int,
        jd: Int,
    ): LocalDate {
        var year = jy + 1595
        var days = -355668 + 365 * year + (year / 33) * 8 + ((year % 33 + 3) / 4) + jd
        days += if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val leap = (gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0
        val monthDays = intArrayOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 1
        while (gm <= 12 && gd > monthDays[gm - 1]) {
            gd -= monthDays[gm - 1]
            gm++
        }
        return LocalDate.of(gy, gm, gd)
    }

    fun formatIso(iso: String): String {
        val date = runCatching { LocalDate.parse(iso) }.getOrElse { LocalDate.now() }
        val (y, m, d) = toJalali(date)
        return "%04d/%02d/%02d".format(y, m, d)
    }

    fun weekdayIso(iso: String): String {
        val date = runCatching { LocalDate.parse(iso) }.getOrElse { LocalDate.now() }
        return weekNames[date.dayOfWeek.value - 1]
    }

    fun monthLabel(iso: String): String {
        val date = runCatching { LocalDate.parse(iso) }.getOrElse { LocalDate.now() }
        val (y, m, _) = toJalali(date)
        return "${monthNames[m - 1]} ${faDigits(y.toString())}"
    }

    fun dayLabel(iso: String): String = "${weekdayIso(iso)} ${formatIso(iso)}"

    fun monthKey(iso: String): String {
        val date = runCatching { LocalDate.parse(iso) }.getOrElse { LocalDate.now() }
        val (y, m, _) = toJalali(date)
        return "%04d-%02d".format(y, m)
    }

    fun yearOf(iso: String): Int {
        val date = runCatching { LocalDate.parse(iso) }.getOrElse { LocalDate.now() }
        return toJalali(date).first
    }

    fun faDigits(text: String): String =
        text.map { ch -> if (ch in '0'..'9') "۰۱۲۳۴۵۶۷۸۹"[ch - '0'] else ch }.joinToString("")
}

fun money(value: Long): String = NumberFormat.getNumberInstance(Locale.US).format(value)

fun parseMoney(text: String): Long =
    text
        .map { ch ->
            when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                else -> ch
            }
        }.joinToString("")
        .filter { it.isDigit() }
        .toLongOrNull() ?: 0

fun shareOf(
    total: Long,
    settings: AppSettings,
): Long {
    val ratio =
        when (settings.shareMode) {
            "1/4" -> 0.25
            "1/2" -> 0.5
            "custom" -> settings.customSharePercent / 100.0
            else -> 1.0 / 3.0
        }
    return (total * ratio).roundToLong()
}

fun AppData.toJson(): JSONObject {
    val root = JSONObject()
    root.put("app", "daftar-farshad-kotlin")
    root.put("version", 1)
    root.put(
        "services",
        JSONArray().apply {
            services.forEach { s ->
                put(
                    JSONObject()
                        .put("id", s.id)
                        .put("customer", s.customer)
                        .put("phone", s.phone)
                        .put("count", s.count)
                        .put("price", s.price)
                        .put("source", s.source)
                        .put("date", s.date)
                        .put("paid", s.paid)
                        .put("ignored", s.ignored)
                        .put("classification", s.classification)
                        .put("desc", s.desc)
                        .put("invoiceUris", JSONArray(s.invoiceUris))
                        .put("createdAt", s.createdAt),
                )
            }
        },
    )
    root.put(
        "notes",
        JSONArray().apply {
            notes.forEach { n ->
                put(
                    JSONObject()
                        .put("id", n.id)
                        .put("type", n.type)
                        .put("customer", n.customer)
                        .put("amount", n.amount)
                        .put("date", n.date)
                        .put("dueDate", n.dueDate)
                        .put("title", n.title)
                        .put("details", n.details)
                        .put("tasks", n.tasks)
                        .put("pinned", n.pinned)
                        .put("favourite", n.favourite)
                        .put("archived", n.archived)
                        .put("status", n.status)
                        .put("updatedAt", n.updatedAt),
                )
            }
        },
    )
    root.put(
        "notices",
        JSONArray().apply {
            notices.forEach { n ->
                put(
                    JSONObject()
                        .put("id", n.id)
                        .put("text", n.text)
                        .put("type", n.type)
                        .put("duration", n.duration)
                        .put("until", n.until)
                        .put("createdAt", n.createdAt),
                )
            }
        },
    )
    root.put(
        "reminders",
        JSONArray().apply {
            reminders.forEach { r ->
                put(
                    JSONObject()
                        .put("id", r.id)
                        .put("text", r.text)
                        .put("date", r.date)
                        .put("time", r.time)
                        .put("repeatMinutes", r.repeatMinutes)
                        .put("repeatCount", r.repeatCount)
                        .put("enabled", r.enabled),
                )
            }
        },
    )
    root.put("categories", JSONArray(categories))
    root.put(
        "sources",
        JSONArray().apply {
            sources.forEach { s -> put(JSONObject().put("name", s.name).put("cost", s.cost)) }
        },
    )
    root.put(
        "settings",
        JSONObject()
            .put("dark", settings.dark)
            .put("stars", settings.stars)
            .put("largeText", settings.largeText)
            .put("shareMode", settings.shareMode)
            .put("customSharePercent", settings.customSharePercent)
            .put("goal", settings.goal)
            .put("goalEnabled", settings.goalEnabled)
            .put("invoicePhone", settings.invoicePhone)
            .put("showShare", settings.showShare)
            .put("smartSuggestions", settings.smartSuggestions)
            .put("normalizeNames", settings.normalizeNames)
            .put("autoClassify", settings.autoClassify)
            .put("todaySummary", settings.todaySummary)
            .put("waterCostEnabled", settings.waterCostEnabled)
            .put("unpaidEnabled", settings.unpaidEnabled)
            .put("widgetTimingEnabled", settings.widgetTimingEnabled)
            .put("widgetTimingHours", settings.widgetTimingHours)
            .put("noticesEnabled", settings.noticesEnabled)
            .put("noticesBlink", settings.noticesBlink)
            .put("hideAmounts", settings.hideAmounts)
            .put("pattern", settings.pattern)
            .put("fingerprintEnabled", settings.fingerprintEnabled)
            .put("autoSync", settings.autoSync),
    )
    return root
}

fun appDataFromJson(text: String): AppData {
    val root = JSONObject(text)
    val servicesArray = root.optJSONArray("services") ?: root.optJSONArray("records") ?: JSONArray()
    val services =
        buildList {
            for (i in 0 until servicesArray.length()) {
                val o = servicesArray.optJSONObject(i) ?: continue
                val uris = o.optJSONArray("invoiceUris") ?: JSONArray()
                add(
                    ServiceRecord(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        customer = o.optString("customer", o.optString("name")),
                        phone = o.optString("phone"),
                        count = o.optInt("count", o.optInt("quantity", 1)).coerceAtLeast(1),
                        price = o.optLong("price", o.optLong("amount")),
                        source = o.optString("source", "نیروگاه"),
                        date = o.optString("date", Jalali.todayIso()),
                        paid = o.optBoolean("paid"),
                        ignored = o.optBoolean("ignored"),
                        classification = o.optString("classification", o.optString("category")),
                        desc = o.optString("desc", o.optString("description")),
                        invoiceUris = List(uris.length()) { uris.optString(it) },
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    ),
                )
            }
        }
    val notesArray = root.optJSONArray("notes") ?: JSONArray()
    val notes =
        buildList {
            for (i in 0 until notesArray.length()) {
                val o = notesArray.optJSONObject(i) ?: continue
                add(
                    NoteRecord(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        type = o.optString("type", "یادداشت معمولی"),
                        customer = o.optString("customer"),
                        amount = o.optLong("amount"),
                        date = o.optString("date", Jalali.todayIso()),
                        dueDate = o.optString("dueDate"),
                        title = o.optString("title"),
                        details = o.optString("details", o.optString("desc")),
                        tasks = o.optString("tasks"),
                        pinned = o.optBoolean("pinned"),
                        favourite = o.optBoolean("favourite", o.optBoolean("favorite")),
                        archived = o.optBoolean("archived"),
                        status = o.optString("status"),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                    ),
                )
            }
        }
    val noticesArray = root.optJSONArray("notices") ?: JSONArray()
    val notices =
        buildList {
            for (i in 0 until noticesArray.length()) {
                val o = noticesArray.optJSONObject(i) ?: continue
                add(
                    NoticeRecord(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        text = o.optString("text"),
                        type = o.optString("type", "مهم"),
                        duration = o.optString("duration", "همیشه"),
                        until = o.optString("until"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    ),
                )
            }
        }
    val remindersArray = root.optJSONArray("reminders") ?: JSONArray()
    val reminders =
        buildList {
            for (i in 0 until remindersArray.length()) {
                val o = remindersArray.optJSONObject(i) ?: continue
                add(
                    ReminderRecord(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        text = o.optString("text"),
                        date = o.optString("date", Jalali.todayIso()),
                        time = o.optString("time", "08:00"),
                        repeatMinutes = o.optInt("repeatMinutes", 30),
                        repeatCount = o.optInt("repeatCount", 4),
                        enabled = o.optBoolean("enabled", true),
                    ),
                )
            }
        }
    val categoriesArray = root.optJSONArray("categories") ?: JSONArray()
    val categories = List(categoriesArray.length()) { categoriesArray.optString(it) }.filter { it.isNotBlank() }
    val sourcesArray = root.optJSONArray("sources") ?: JSONArray()
    val sources =
        buildList {
            for (i in 0 until sourcesArray.length()) {
                val item = sourcesArray.opt(i)
                if (item is JSONObject) {
                    add(WaterSource(item.optString("name"), item.optLong("cost")))
                } else if (item is String && item.isNotBlank()) {
                    add(WaterSource(item))
                }
            }
        }.ifEmpty { AppData().sources }
    val s = root.optJSONObject("settings") ?: JSONObject()
    val settings =
        AppSettings(
            dark = s.optBoolean("dark", true),
            stars = s.optBoolean("stars", true),
            largeText = s.optBoolean("largeText"),
            shareMode = s.optString("shareMode", "1/3"),
            customSharePercent = s.optInt("customSharePercent", 33),
            goal = s.optLong("goal", 12_000_000),
            goalEnabled = s.optBoolean("goalEnabled", true),
            invoicePhone = s.optString("invoicePhone"),
            showShare = s.optBoolean("showShare", true),
            smartSuggestions = s.optBoolean("smartSuggestions", true),
            normalizeNames = s.optBoolean("normalizeNames", true),
            autoClassify = s.optBoolean("autoClassify"),
            todaySummary = s.optBoolean("todaySummary", true),
            waterCostEnabled = s.optBoolean("waterCostEnabled", true),
            unpaidEnabled = s.optBoolean("unpaidEnabled", true),
            widgetTimingEnabled = s.optBoolean("widgetTimingEnabled"),
            widgetTimingHours = s.optInt("widgetTimingHours", 24),
            noticesEnabled = s.optBoolean("noticesEnabled", true),
            noticesBlink = s.optBoolean("noticesBlink"),
            hideAmounts = s.optBoolean("hideAmounts"),
            pattern = s.optString("pattern"),
            fingerprintEnabled = s.optBoolean("fingerprintEnabled"),
            autoSync = s.optBoolean("autoSync"),
        )
    return AppData(
        services = services,
        notes = notes,
        notices = notices,
        reminders = reminders.ifEmpty { listOf(ReminderRecord()) },
        categories = categories,
        sources = sources,
        settings = settings,
    )
}
