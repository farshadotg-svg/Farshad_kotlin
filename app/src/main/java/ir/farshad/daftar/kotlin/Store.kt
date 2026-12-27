package ir.farshad.daftar.kotlin

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class WidgetItem(
    val id: String = UUID.randomUUID().toString(),
    val customer: String = "",
    val source: String = "نیروگاه",
    val price: Long = 0,
    val date: String = Jalali.todayIso(),
    val desc: String = "",
    val addedAt: Long = System.currentTimeMillis(),
    val done: Boolean = false,
    val recordId: String = "",
    val pendingAction: String = "",
    val pendingSince: Long = 0,
)

object DaftarStore {
    private const val PREFS = "daftar_kotlin_full"
    private const val DATA = "data_json"
    private const val WIDGET = "widget_items_json"

    fun load(context: Context): AppData {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(DATA, null)
        return if (saved.isNullOrBlank()) {
            AppData()
        } else {
            runCatching { appDataFromJson(saved) }.getOrElse { AppData() }
        }
    }

    fun save(
        context: Context,
        data: AppData,
    ) {
        context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(DATA, data.toJson().toString())
            .apply()
        ReminderScheduler.scheduleAll(context, data)
        DaftarWidgetProvider.refreshAll(context)
    }

    fun widgetItems(context: Context): List<WidgetItem> {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(WIDGET, null)
        if (saved.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(saved)
            List(array.length()) { index ->
                val o = array.optJSONObject(index) ?: JSONObject()
                WidgetItem(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    customer = o.optString("customer"),
                    source = o.optString("source", "نیروگاه"),
                    price = o.optLong("price"),
                    date = o.optString("date", Jalali.todayIso()),
                    desc = o.optString("desc"),
                    addedAt = o.optLong("addedAt", System.currentTimeMillis()),
                    done = o.optBoolean("done"),
                    recordId = o.optString("recordId"),
                    pendingAction = o.optString("pendingAction"),
                    pendingSince = o.optLong("pendingSince"),
                )
            }
        }.getOrElse { emptyList() }
    }

    fun saveWidgetItems(
        context: Context,
        items: List<WidgetItem>,
    ) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("customer", item.customer)
                    .put("source", item.source)
                    .put("price", item.price)
                    .put("date", item.date)
                    .put("desc", item.desc)
                    .put("addedAt", item.addedAt)
                    .put("done", item.done)
                    .put("recordId", item.recordId)
                    .put("pendingAction", item.pendingAction)
                    .put("pendingSince", item.pendingSince),
            )
        }
        context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(WIDGET, array.toString())
            .apply()
        DaftarWidgetProvider.refreshAll(context)
    }
}
