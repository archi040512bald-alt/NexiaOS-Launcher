package x

import android.app.Activity
import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import java.util.concurrent.Executors

class App(val label: String, val icon: Drawable, val pkg: String, val intent: Intent)

@Suppress("DEPRECATION")
class Main : Activity() {

    private val C = 4          // колонки
    private val R = 6          // строки
    private val N = C * R      // иконок на странице

    private var apps = listOf<App>()
    private lateinit var root: LinearLayout
    private lateinit var pager: ViewPager2
    private lateinit var dots: LinearLayout
    private val bg = Executors.newSingleThreadExecutor()

    private val rx = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = load()
    }

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        pager = ViewPager2(this).apply {
            adapter = Pg()
            offscreenPageLimit = 1
            (getChildAt(0) as RecyclerView).overScrollMode = View.OVER_SCROLL_NEVER
            registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(p: Int) = mark(p)
            })
        }
        dots = LinearLayout(this).apply { gravity = Gravity.CENTER }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(pager, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(dots, LinearLayout.LayoutParams(-1, 28.dp()))
            setOnApplyWindowInsetsListener { v, i ->
                v.setPadding(0, i.systemWindowInsetTop + 8.dp(), 0, i.systemWindowInsetBottom + 8.dp())
                i
            }
        }
        setContentView(root)

        registerReceiver(rx, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        })
        load()
    }

    override fun onResume() {
        super.onResume()
        // плавный возврат после закрытия приложения
        if (pager.alpha < 1f) {
            pager.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(260).setInterpolator(DecelerateInterpolator()).start()
        }
    }

    override fun onNewIntent(i: Intent?) {
        super.onNewIntent(i)
        if (i?.hasCategory(Intent.CATEGORY_HOME) == true) pager.setCurrentItem(0, true)
    }

    override fun onBackPressed() {
        if (pager.currentItem != 0) pager.setCurrentItem(0, true)
    }

    override fun onDestroy() {
        unregisterReceiver(rx)
        bg.shutdown()
        super.onDestroy()
    }

    // ---------- данные ----------

    private fun load() = bg.execute {
        val pm = packageManager
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(q, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map {
                val p = it.activityInfo.packageName
                App(
                    it.loadLabel(pm).toString(), it.loadIcon(pm), p,
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        .setClassName(p, it.activityInfo.name)
                )
            }
            .sortedBy { it.label.lowercase() }
        runOnUiThread {
            apps = list
            pager.adapter!!.notifyDataSetChanged()
            buildDots()
        }
    }

    // ---------- запуск с анимацией ----------

    private fun launch(a: App, src: View) {
        val o = ActivityOptions.makeScaleUpAnimation(src, 0, 0, src.width, src.height)
        try {
            startActivity(
                Intent(a.intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
                o.toBundle()
            )
            pager.animate().alpha(0f).scaleX(1.12f).scaleY(1.12f).setDuration(220).start()
        } catch (_: Exception) {
        }
    }

    private fun info(a: App) = try {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${a.pkg}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
    }

    // ---------- индикатор страниц ----------

    private fun buildDots() {
        dots.removeAllViews()
        val n = pager.adapter!!.itemCount
        if (n < 2) return
        repeat(n) {
            val d = View(this).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.WHITE) }
                alpha = .35f
            }
            dots.addView(d, LinearLayout.LayoutParams(6.dp(), 6.dp()).apply { setMargins(4.dp(), 0, 4.dp(), 0) })
        }
        mark(pager.currentItem)
    }

    private fun mark(p: Int) {
        for (i in 0 until dots.childCount) {
            dots.getChildAt(i).animate().alpha(if (i == p) 1f else .35f).setDuration(150).start()
        }
    }

    // ---------- сетка 4x6 ----------

    inner class Cell : LinearLayout(this@Main) {
        val img = ImageView(context)
        val tv = TextView(context)

        init {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            addView(img, LayoutParams(52.dp(), 52.dp()))
            tv.apply {
                setTextColor(Color.WHITE)
                textSize = 11f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                setShadowLayer(4f, 0f, 1f, 0xAA000000.toInt())
                setPadding(4.dp(), 5.dp(), 4.dp(), 0)
            }
            addView(tv, LayoutParams(-1, -2))
        }

        override fun setPressed(p: Boolean) {
            super.setPressed(p)
            val s = if (p) .88f else 1f
            animate().scaleX(s).scaleY(s).setDuration(100).start()
        }

        fun bind(a: App?) {
            if (a == null) {
                visibility = INVISIBLE
                setOnClickListener(null)
                setOnLongClickListener(null)
                return
            }
            visibility = VISIBLE
            img.setImageDrawable(a.icon)
            tv.text = a.label
            setOnClickListener { launch(a, img) }
            setOnLongClickListener { info(a); true }
        }
    }

    inner class H(page: LinearLayout, val cells: List<Cell>) : RecyclerView.ViewHolder(page)

    inner class Pg : RecyclerView.Adapter<H>() {
        override fun getItemCount() = maxOf(1, (apps.size + N - 1) / N)

        override fun onCreateViewHolder(p: android.view.ViewGroup, t: Int): H {
            val cells = ArrayList<Cell>()
            val page = LinearLayout(this@Main).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = RecyclerView.LayoutParams(-1, -1)
                setPadding(8.dp(), 0, 8.dp(), 0)
            }
            repeat(R) {
                val row = LinearLayout(this@Main)
                page.addView(row, LinearLayout.LayoutParams(-1, 0, 1f))
                repeat(C) {
                    val c = Cell()
                    cells += c
                    row.addView(c, LinearLayout.LayoutParams(0, -1, 1f))
                }
            }
            return H(page, cells)
        }

        override fun onBindViewHolder(h: H, p: Int) {
            h.cells.forEachIndexed { i, c -> c.bind(apps.getOrNull(p * N + i)) }
        }
    }
}
