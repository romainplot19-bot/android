package com.romainplot19.android

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class MarketWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        for (appWidgetId in appWidgetIds) {
            renderCached(context, appWidgetManager, appWidgetId)
        }
        thread(name = "market-widget-refresh") {
            try {
                refresh(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action != ACTION_REFRESH) {
            super.onReceive(context, intent)
            return
        }
        val appContext = context ?: return
        val manager = AppWidgetManager.getInstance(appContext)
        val appWidgetId = intent.getIntExtra(
            EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val appWidgetIds = if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            manager.getAppWidgetIds(ComponentName(appContext, MarketWidgetProvider::class.java))
        } else {
            intArrayOf(appWidgetId)
        }
        if (appWidgetIds.isEmpty()) return

        val pendingResult = goAsync()
        thread(name = "market-widget-refresh") {
            try {
                refresh(appContext, manager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun refresh(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val repository = IndexRepository()
        val cache = IndexCache(context)
        val executor = Executors.newFixedThreadPool(IndexSpecs.all.size)
        val succeeded = try {
            val tasks = IndexSpecs.all.map { spec ->
                Callable { refreshSpec(repository, cache, spec) }
            }
            executor.invokeAll(tasks, 8, TimeUnit.SECONDS).count { future ->
                future.isDone && runCatching { future.get() }.getOrDefault(false)
            }
        } finally {
            executor.shutdownNow()
        }

        val refreshedAt = System.currentTimeMillis()
        for (appWidgetId in appWidgetIds) {
            renderCached(context, manager, appWidgetId, succeeded, refreshedAt)
        }
    }

    private fun refreshSpec(
        repository: IndexRepository,
        cache: IndexCache,
        spec: IndexSpec
    ): Boolean {
        return try {
            val rawJson = repository.fetch(spec)
            IndexParser.parse(spec, rawJson)
            cache.put(spec, rawJson)
            true
        } catch (error: Exception) {
            Log.w(TAG, "Unable to refresh ${spec.symbol}", error)
            false
        }
    }

    private fun renderCached(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        succeeded: Int = -1,
        refreshedAt: Long = 0L
    ) {
        val cache = IndexCache(context)
        val views = createViews(context, appWidgetId)
        var latestCacheTime = 0L

        for (spec in IndexSpecs.all) {
            val cached = cache.get(spec)
            val quote = cached?.let {
                runCatching { IndexParser.parse(spec, it.rawJson) }.getOrNull()
            }
            if (cached == null || quote == null) {
                renderUnavailable(context, views, spec)
            } else {
                renderQuote(context, views, spec, quote)
                latestCacheTime = maxOf(latestCacheTime, cached.timestamp)
            }
        }

        val statusTime = if (refreshedAt > 0L) refreshedAt else latestCacheTime
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(statusTime))
        val status = when {
            succeeded == IndexSpecs.all.size -> context.getString(R.string.widget_updated, time)
            succeeded > 0 -> context.getString(R.string.widget_partial, time)
            succeeded == 0 && refreshedAt > 0L && latestCacheTime > 0L ->
                context.getString(R.string.widget_offline, time)
            succeeded == 0 && refreshedAt > 0L -> context.getString(R.string.widget_unavailable)
            latestCacheTime > 0L -> context.getString(R.string.widget_cached, time)
            else -> context.getString(R.string.widget_loading)
        }
        views.setTextViewText(R.id.text_widget_status, status)
        manager.updateAppWidget(appWidgetId, views)
    }

    private fun createViews(context: Context, appWidgetId: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_market_indices)
        val intent = Intent(context, MarketWidgetProvider::class.java)
            .setAction(ACTION_REFRESH)
            .putExtra(EXTRA_APPWIDGET_ID, appWidgetId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            appWidgetId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
        return views
    }

    private fun renderQuote(
        context: Context,
        views: RemoteViews,
        spec: IndexSpec,
        quote: IndexQuote
    ) {
        val ids = viewIds(spec)
        views.setTextViewText(ids.name, "${spec.name} · ${quote.currency}")
        views.setTextViewText(ids.value, IndexQuoteFormatter.value(quote))
        views.setTextViewText(ids.change, IndexQuoteFormatter.change(quote))
        views.setTextColor(
            ids.change,
            context.getColor(if (quote.change >= 0.0) R.color.positive else R.color.negative)
        )
        views.setImageViewBitmap(ids.chart, ChartBitmap.create(context, quote))
    }

    private fun renderUnavailable(
        context: Context,
        views: RemoteViews,
        spec: IndexSpec
    ) {
        val ids = viewIds(spec)
        views.setTextViewText(ids.name, "${spec.name} · ${spec.currency}")
        views.setTextViewText(ids.value, "—")
        views.setTextViewText(ids.change, context.getString(R.string.widget_unavailable_value))
        views.setTextColor(ids.change, context.getColor(R.color.text_secondary))
    }

    private fun viewIds(spec: IndexSpec): IndexViewIds = when (spec.key) {
        "cac40" -> IndexViewIds(
            R.id.text_cac40_name,
            R.id.text_cac40_value,
            R.id.text_cac40_change,
            R.id.image_cac40_chart
        )
        "msci_world" -> IndexViewIds(
            R.id.text_msci_world_name,
            R.id.text_msci_world_value,
            R.id.text_msci_world_change,
            R.id.image_msci_world_chart
        )
        "ftse100" -> IndexViewIds(
            R.id.text_ftse100_name,
            R.id.text_ftse100_value,
            R.id.text_ftse100_change,
            R.id.image_ftse100_chart
        )
        else -> throw IllegalArgumentException("Unknown index ${spec.key}")
    }

    private data class IndexViewIds(
        val name: Int,
        val value: Int,
        val change: Int,
        val chart: Int
    )

    companion object {
        private const val TAG = "MarketWidget"
        private const val ACTION_REFRESH = "com.romainplot19.android.action.REFRESH"
        private const val EXTRA_APPWIDGET_ID = "com.romainplot19.android.extra.APPWIDGET_ID"
    }
}
