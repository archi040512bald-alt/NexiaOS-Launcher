package x

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Context

// Хозяин виджетов: хранит id добавленных виджетов и создаёт для них view.
// Main должен вызывать Wdg.host(this).startListening() в onStart и stopListening() в onStop.
object Wdg {
    private const val HOST_ID = 4242
    private var h: AppWidgetHost? = null

    fun host(c: Context): AppWidgetHost {
        val cur = h
        if (cur != null) return cur
        val n = AppWidgetHost(c.applicationContext, HOST_ID)
        h = n
        return n
    }

    private fun sp(c: Context) = c.getSharedPreferences("p", 0)

    fun ids(c: Context): List<Int> =
        (sp(c).getString("wids", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }

    private fun save(c: Context, l: List<Int>) {
        sp(c).edit().putString("wids", l.joinToString(",")).apply()
    }

    fun add(c: Context, id: Int) = save(c, ids(c) + id)

    fun remove(c: Context, id: Int) {
        try { host(c).deleteAppWidgetId(id) } catch (e: Throwable) {}
        save(c, ids(c) - id)
    }

    fun clear(c: Context): Int {
        val l = ids(c)
        for (id in l) remove(c, id)
        return l.size
    }

    fun view(c: Context, id: Int): AppWidgetHostView? {
        val info = AppWidgetManager.getInstance(c).getAppWidgetInfo(id) ?: return null
        return host(c).createView(c, id, info)
    }
}
