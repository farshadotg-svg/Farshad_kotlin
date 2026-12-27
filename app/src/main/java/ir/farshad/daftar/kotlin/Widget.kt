package ir.farshad.daftar.kotlin

import android.app.PendingIntent
import android.app.Service
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.RemoteViews
import android.widget.RemoteViewsService

class DaftarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
    ) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        options: Bundle,
    ) {
        updateWidget(context, manager, id)
    }

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        super.onReceive(context, intent)
        val itemId = intent.getStringExtra("item_id").orEmpty()
        when (intent.action) {
            ACTION_TICK -> {
                tick(context, itemId)
            }

            ACTION_UNDO -> {
                undo(context, itemId)
            }

            ACTION_CENTRE -> {
                context.startActivity(
                    Intent(context, WidgetActionActivity::class.java)
                        .putExtra("item_id", itemId)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }

            ACTION_FINALISE -> {
                finaliseExpired(context)
            }
        }
    }

    companion object {
        const val ACTION_TICK = "ir.farshad.daftar.kotlin.WIDGET_TICK"
        const val ACTION_UNDO = "ir.farshad.daftar.kotlin.WIDGET_UNDO"
        const val ACTION_CENTRE = "ir.farshad.daftar.kotlin.WIDGET_CENTRE"
        const val ACTION_FINALISE = "ir.farshad.daftar.kotlin.WIDGET_FINALISE"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids =
                manager.getAppWidgetIds(
                    ComponentName(context, DaftarWidgetProvider::class.java),
                )
            ids.forEach { id ->
                manager.notifyAppWidgetViewDataChanged(id, R.id.widgetList)
                updateWidget(context, manager, id)
            }
        }

        fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            id: Int,
        ) {
            expireTiming(context)
            finaliseExpired(context, refresh = false)
            val data = DaftarStore.load(context)
            val items = DaftarStore.widgetItems(context)
            val today = Jalali.todayIso()
            val todayServices = data.services.filter { it.date == today && !it.ignored }
            val gross = todayServices.sumOf { it.total }
            val share = shareOf(gross, data.settings)
            val goalPercent =
                if (data.settings.goal > 0) {
                    ((share * 100) / data.settings.goal).toInt().coerceIn(0, 100)
                } else {
                    0
                }
            val options = manager.getAppWidgetOptions(id)
            val narrow = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320) < 250
            val views =
                RemoteViews(
                    context.packageName,
                    if (narrow) R.layout.widget_daftar_narrow else R.layout.widget_daftar,
                )
            views.setTextViewText(R.id.widgetGross, money(gross))
            views.setTextViewText(R.id.widgetShare, money(share))
            views.setTextViewText(R.id.widgetGoalText, "هدف امروز  $goalPercent٪")
            views.setProgressBar(R.id.widgetGoal, 100, goalPercent, false)
            val done = items.count { it.done }
            views.setTextViewText(R.id.widgetCounter, "$done/${items.size}")
            val next = items.firstOrNull { !it.done && it.pendingAction.isBlank() }
            views.setTextViewText(
                R.id.widgetNext,
                if (next == null) "" else "سرویس بعدی: ${next.customer}",
            )
            val adapter =
                Intent(context, DaftarWidgetService::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            views.setRemoteAdapter(R.id.widgetList, adapter)
            views.setEmptyView(R.id.widgetList, R.id.widgetEmpty)
            val template =
                Intent(context, DaftarWidgetProvider::class.java)
            views.setPendingIntentTemplate(
                R.id.widgetList,
                PendingIntent.getBroadcast(
                    context,
                    id,
                    template,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.widgetAdd,
                activityIntent(context, WidgetFormActivity::class.java, id),
            )
            views.setOnClickPendingIntent(
                R.id.widgetOpen,
                activityIntent(context, MainActivity::class.java, id + 10_000),
            )
            manager.updateAppWidget(id, views)
        }

        private fun activityIntent(
            context: Context,
            target: Class<*>,
            request: Int,
        ): PendingIntent =
            PendingIntent.getActivity(
                context,
                request,
                Intent(context, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        private fun tick(
            context: Context,
            itemId: String,
        ) {
            val items = DaftarStore.widgetItems(context)
            val item =
                items.firstOrNull { it.id == itemId && it.pendingAction.isBlank() } ?: return
            if (item.done) {
                context.startActivity(
                    Intent(context, WidgetUntickActivity::class.java)
                        .putExtra("item_id", itemId)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                return
            }
            val data = DaftarStore.load(context)
            val waterCost =
                if (data.settings.waterCostEnabled) {
                    data.sources.firstOrNull { it.name == item.source }?.cost ?: 0
                } else {
                    0
                }
            val record =
                ServiceRecord(
                    customer = item.customer,
                    count = 1,
                    price = (item.price - waterCost).coerceAtLeast(0),
                    source = item.source,
                    date = item.date,
                    desc = item.desc,
                )
            val services =
                if (data.services.any { it.id == item.recordId && item.recordId.isNotBlank() }) {
                    data.services
                } else {
                    data.services + record
                }
            DaftarStore.save(context, data.copy(services = services))
            DaftarStore.saveWidgetItems(
                context,
                items.map {
                    if (it.id == itemId) it.copy(done = true, recordId = record.id) else it
                },
            )
        }

        private fun undo(
            context: Context,
            itemId: String,
        ) {
            val items = DaftarStore.widgetItems(context)
            DaftarStore.saveWidgetItems(
                context,
                items.map {
                    if (it.id == itemId) it.copy(pendingAction = "", pendingSince = 0) else it
                },
            )
        }

        fun startPending(
            context: Context,
            itemId: String,
            action: String,
        ) {
            val items = DaftarStore.widgetItems(context)
            DaftarStore.saveWidgetItems(
                context,
                items.map {
                    if (it.id == itemId) {
                        it.copy(pendingAction = action, pendingSince = System.currentTimeMillis())
                    } else {
                        it
                    }
                },
            )
            context.startService(Intent(context, WidgetTimerService::class.java))
        }

        fun finaliseExpired(
            context: Context,
            refresh: Boolean = true,
        ) {
            val now = System.currentTimeMillis()
            val items = DaftarStore.widgetItems(context)
            val expired = items.filter { it.pendingSince > 0 && now - it.pendingSince >= 10_000 }
            if (expired.isEmpty()) return
            val deleteIds =
                expired.filter { it.pendingAction == "delete" }.map { it.recordId }.filter { it.isNotBlank() }
            if (deleteIds.isNotEmpty()) {
                val data = DaftarStore.load(context)
                DaftarStore.save(
                    context,
                    data.copy(services = data.services.filterNot { it.id in deleteIds }),
                )
            }
            val expiredIds = expired.map { it.id }.toSet()
            val remaining = items.filterNot { it.id in expiredIds }
            if (refresh) {
                DaftarStore.saveWidgetItems(context, remaining)
            } else {
                // Avoid recursive refresh while updateWidget is already running.
                context
                    .getSharedPreferences("daftar_kotlin_full", Context.MODE_PRIVATE)
                    .edit()
                    .putString("widget_items_json", widgetItemsJson(remaining))
                    .apply()
            }
        }

        private fun expireTiming(context: Context) {
            val data = DaftarStore.load(context)
            if (!data.settings.widgetTimingEnabled) return
            val limit = data.settings.widgetTimingHours.coerceIn(1, 72) * 3_600_000L
            val now = System.currentTimeMillis()
            val items = DaftarStore.widgetItems(context)
            val kept =
                items.filter { item ->
                    !(item.done && item.date != Jalali.todayIso() && now - item.addedAt >= limit)
                }
            if (kept.size != items.size) {
                context
                    .getSharedPreferences("daftar_kotlin_full", Context.MODE_PRIVATE)
                    .edit()
                    .putString("widget_items_json", widgetItemsJson(kept))
                    .apply()
            }
        }

        private fun widgetItemsJson(items: List<WidgetItem>): String {
            val array = org.json.JSONArray()
            items.forEach { item ->
                array.put(
                    org.json
                        .JSONObject()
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
            return array.toString()
        }
    }
}

class WidgetTimerService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val runnable =
        object : Runnable {
            override fun run() {
                DaftarWidgetProvider.finaliseExpired(this@WidgetTimerService)
                DaftarWidgetProvider.refreshAll(this@WidgetTimerService)
                val pending =
                    DaftarStore.widgetItems(this@WidgetTimerService).any { it.pendingSince > 0 }
                if (pending) {
                    handler.postDelayed(this, 250)
                } else {
                    stopSelf()
                }
            }
        }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        handler.removeCallbacks(runnable)
        handler.post(runnable)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacks(runnable)
        super.onDestroy()
    }
}

class DaftarWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = Factory(applicationContext)

    private class Factory(
        private val context: Context,
    ) : RemoteViewsFactory {
        private var items: List<WidgetItem> = emptyList()

        override fun onCreate() = Unit

        override fun onDataSetChanged() {
            items = DaftarStore.widgetItems(context)
        }

        override fun onDestroy() = Unit

        override fun getCount(): Int = items.size

        override fun getViewAt(position: Int): RemoteViews {
            val item = items[position]
            val views = RemoteViews(context.packageName, R.layout.widget_service_row)
            val pending = item.pendingSince > 0
            views.setViewVisibility(
                R.id.rowNormal,
                if (pending) android.view.View.GONE else android.view.View.VISIBLE,
            )
            views.setViewVisibility(
                R.id.rowPending,
                if (pending) android.view.View.VISIBLE else android.view.View.GONE,
            )
            views.setTextViewText(R.id.rowCustomer, item.customer)
            views.setTextViewText(
                R.id.rowMeta,
                "${item.source} · ${Jalali.formatIso(item.date)}",
            )
            views.setTextViewText(R.id.rowPrice, money(item.price))
            views.setTextViewText(R.id.rowTick, if (item.done) "✓" else "○")
            views.setOnClickFillInIntent(
                R.id.rowTick,
                Intent()
                    .setAction(DaftarWidgetProvider.ACTION_TICK)
                    .putExtra("item_id", item.id),
            )
            views.setOnClickFillInIntent(
                R.id.rowCentre,
                Intent()
                    .setAction(DaftarWidgetProvider.ACTION_CENTRE)
                    .putExtra("item_id", item.id),
            )
            if (pending) {
                val elapsed =
                    ((System.currentTimeMillis() - item.pendingSince) / 1000)
                        .toInt()
                        .coerceIn(0, 10)
                views.setTextViewText(R.id.rowTimer, elapsed.coerceAtLeast(1).toString())
                views.setProgressBar(R.id.rowTimerBar, 10, elapsed, false)
                views.setTextViewText(
                    R.id.rowPendingText,
                    if (item.pendingAction == "delete") "حذف کلی" else "حذف از ویجت",
                )
                views.setOnClickFillInIntent(
                    R.id.rowUndo,
                    Intent()
                        .setAction(DaftarWidgetProvider.ACTION_UNDO)
                        .putExtra("item_id", item.id),
                )
            }
            return views
        }

        override fun getLoadingView(): RemoteViews? = null

        override fun getViewTypeCount(): Int = 1

        override fun getItemId(position: Int): Long = items[position].id.hashCode().toLong()

        override fun hasStableIds(): Boolean = true
    }
}
