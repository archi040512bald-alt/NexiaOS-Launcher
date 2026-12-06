package x

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

// Список доступных виджетов. Выбор -> привязка (с запросом разрешения) -> настройка -> RESULT_OK с extra "id".
@Suppress("DEPRECATION")
class Wpk : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private var pendId = -1
    private var pendInfo: AppWidgetProviderInfo? = null

    private fun pick(info: AppWidgetProviderInfo) {
        val id = Wdg.host(this).allocateAppWidgetId()
        pendId = id
        pendInfo = info
        val ok = try {
            AppWidgetManager.getInstance(this).bindAppWidgetIdIfAllowed(id, info.provider)
        } catch (e: Throwable) { false }
        if (ok) configure(id, info) else {
            startActivityForResult(
                Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider), 11
            )
        }
    }

    private fun configure(id: Int, info: AppWidgetProviderInfo) {
        if (info.configure != null) {
            try {
                Wdg.host(this).startAppWidgetConfigureActivityForResult(this, id, 0, 12, null)
            } catch (e: Throwable) { done(id) }
        } else done(id)
    }

    private fun done(id: Int) {
        Wdg.add(this, id)
        setResult(RESULT_OK, Intent().putExtra("id", id))
        finish()
    }

    override fun onActivityResult(rq: Int, rs: Int, d: Intent?) {
        super.onActivityResult(rq, rs, d)
        val id = pendId
        val info = pendInfo
        if (id < 0 || info == null) return
        if (rs != RESULT_OK) {
            try { Wdg.host(this).deleteAppWidgetId(id) } catch (e: Throwable) {}
            pendId = -1
            return
        }
        if (rq == 11) configure(id, info) else if (rq == 12) done(id)
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Tr.init(this)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        val pm = packageManager
        val dens = resources.displayMetrics.density

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14.dp(), 0, 14.dp(), 24.dp())
        }
        col.addView(TextView(this).apply {
            text = tr("Виджеты")
            textSize = 36f
            setTextColor(Color.WHITE)
            setPadding(17.dp(), 12.dp(), 0, 14.dp())
        }, LinearLayout.LayoutParams(-1, -2))

        val list = try {
            AppWidgetManager.getInstance(this).installedProviders
        } catch (e: Throwable) { emptyList<AppWidgetProviderInfo>() }

        fun appLabel(pkg: String): String = try {
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Throwable) { pkg }

        val groups = list.groupBy { it.provider.packageName }
            .toList().sortedBy { appLabel(it.first).lowercase() }

        for ((pkg, items) in groups) {
            col.addView(TextView(this).apply {
                text = appLabel(pkg)
                textSize = 15f
                setTextColor(0xFF8E8E93.toInt())
                setPadding(20.dp(), 14.dp(), 0, 6.dp())
            }, LinearLayout.LayoutParams(-1, -2))
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply { setColor(0xFF1F1F21.toInt()); cornerRadius = 28.dp().toFloat() }
                clipToOutline = true
            }
            for (info in items) {
                val label = try { info.loadLabel(pm) } catch (e: Throwable) { appLabel(pkg) }
                val cw = ((info.minWidth / dens + 30) / 70).toInt().coerceAtLeast(1)
                val ch = ((info.minHeight / dens + 30) / 70).toInt().coerceAtLeast(1)
                val prev = try { info.loadPreviewImage(this, 0) ?: info.loadIcon(this, 0) } catch (e: Throwable) { null }
                card.addView(LinearLayout(this).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(18.dp(), 14.dp(), 18.dp(), 14.dp())
                    addView(ImageView(context).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setImageDrawable(prev)
                    }, LinearLayout.LayoutParams(110.dp(), 80.dp()))
                    addView(LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(TextView(context).apply {
                            text = label
                            textSize = 17f
                            setTextColor(Color.WHITE)
                        })
                        addView(TextView(context).apply {
                            text = "$cw × $ch"
                            textSize = 13f
                            setTextColor(0xFF8E8E93.toInt())
                        })
                    }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 16.dp() })
                    setOnClickListener { pick(info) }
                }, LinearLayout.LayoutParams(-1, -2))
            }
            col.addView(card, LinearLayout.LayoutParams(-1, -2))
        }

        setContentView(ScrollView(this).apply {
            addView(col)
            setBackgroundColor(Color.BLACK)
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setOnApplyWindowInsetsListener { v, i ->
                v.setPadding(0, i.systemWindowInsetTop, 0, i.systemWindowInsetBottom)
                i
            }
        })
    }
}
