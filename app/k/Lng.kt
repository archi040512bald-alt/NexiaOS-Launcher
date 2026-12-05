package x

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs

/** Выбор языка: большое «колесо» с магнитом к центру. */
@Suppress("DEPRECATION")
class Lng : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }
    private val itemH by lazy { 84.dp() }

    private lateinit var title: TextView
    private lateinit var hint: TextView
    private lateinit var rv: RecyclerView
    private lateinit var lm: LinearLayoutManager
    private val snap = LinearSnapHelper()
    private var cur = 0
    private var last = -1

    inner class VH(box: LinearLayout, val t: TextView, val s: TextView) : RecyclerView.ViewHolder(box)

    inner class Ad : RecyclerView.Adapter<VH>() {
        override fun getItemCount() = L.LANGS.size + 1

        override fun onCreateViewHolder(p: ViewGroup, type: Int): VH {
            val t = TextView(this@Lng).apply {
                textSize = 34f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            }
            val s = TextView(this@Lng).apply {
                textSize = 14f
                setTextColor(0xFF8E8E93.toInt())
                gravity = Gravity.CENTER
            }
            val box = LinearLayout(this@Lng).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = RecyclerView.LayoutParams(-1, itemH)
                cameraDistance = 20000f
                addView(t)
                addView(s)
                setOnClickListener { v ->
                    rv.smoothScrollBy(0, ((v.top + v.bottom) / 2f - rv.height / 2f).toInt())
                }
            }
            return VH(box, t, s)
        }

        override fun onBindViewHolder(h: VH, pos: Int) {
            if (pos == 0) {
                h.t.text = L.t("Системный")
                h.s.text = L.NAMES[L.LANGS.indexOf(L.resolve(""))]
            } else {
                h.t.text = L.NAMES[pos - 1]
                h.s.text = L.ENG[pos - 1]
            }
        }

        override fun onViewAttachedToWindow(h: VH) {
            h.itemView.post { fx() }
        }
    }

    // эффект колеса: центр крупный и яркий, края уменьшаются, бледнеют и «заваливаются»
    private fun fx() {
        val cy = rv.height / 2f
        for (i in 0 until rv.childCount) {
            val c = rv.getChildAt(i)
            val d = ((c.top + c.bottom) / 2f - cy) / itemH
            val a = abs(d).coerceAtMost(2.5f)
            val s = 1f - .16f * a
            c.scaleX = s
            c.scaleY = s
            c.alpha = (1f - .3f * a).coerceAtLeast(.18f)
            c.rotationX = -d * 16f
        }
    }

    private fun centerPos(): Int {
        val v = snap.findSnapView(lm) ?: return -1
        return rv.getChildAdapterPosition(v)
    }

    private fun swap(v: TextView, txt: () -> String) {
        v.animate().alpha(0f).translationY(-10.dp().toFloat()).setDuration(120).withEndAction {
            v.text = txt()
            v.translationY = 10.dp().toFloat()
            v.animate().alpha(1f).translationY(0f).setDuration(240)
                .setInterpolator(DecelerateInterpolator()).start()
        }.start()
    }

    private fun choose(pos: Int) {
        L.set(this, if (pos == 0) "" else L.LANGS[pos - 1])
        rv.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        swap(title) { L.t("Язык") }
        swap(hint) { L.t("Язык применяется ко всему лаунчеру") }
        rv.adapter?.notifyItemChanged(0)
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        // при первом запуске выбран «Системный»
        val pref = sp.getString("lg", "") ?: ""
        cur = if (pref.isEmpty()) 0 else (L.LANGS.indexOf(pref) + 1).coerceAtLeast(0)

        title = TextView(this).apply {
            text = L.t("Язык")
            textSize = 36f
            setTextColor(Color.WHITE)
            setPadding(31.dp(), 12.dp(), 0, 4.dp())
        }
        hint = TextView(this).apply {
            text = L.t("Язык применяется ко всему лаунчеру")
            textSize = 14f
            setTextColor(0xFF8E8E93.toInt())
            setPadding(31.dp(), 0, 31.dp(), 0)
        }

        lm = LinearLayoutManager(this)
        rv = RecyclerView(this).apply {
            layoutManager = lm
            adapter = Ad()
            overScrollMode = View.OVER_SCROLL_NEVER
            clipToPadding = false
            snap.attachToRecyclerView(this)
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(r: RecyclerView, dx: Int, dy: Int) {
                    fx()
                    val p = centerPos()
                    if (p != last) {
                        if (last != -1) r.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        last = p
                    }
                }

                override fun onScrollStateChanged(r: RecyclerView, state: Int) {
                    if (state == RecyclerView.SCROLL_STATE_IDLE) {
                        val p = centerPos()
                        if (p >= 0 && p != cur) {
                            cur = p
                            choose(p)
                        }
                    }
                }
            })
        }

        // стеклянная полоса выбора под центральной строкой
        val glass = View(this).apply {
            background = GradientDrawable().apply {
                setColor(0x1FFFFFFF)
                cornerRadius = 30.dp().toFloat()
                setStroke(1.dp(), 0x33FFFFFF)
            }
        }
        val wheel = FrameLayout(this).apply {
            addView(glass, FrameLayout.LayoutParams(-1, 80.dp(), Gravity.CENTER).apply {
                setMargins(20.dp(), 0, 20.dp(), 0)
            })
            addView(rv, FrameLayout.LayoutParams(-1, -1))
        }

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(title)
            addView(hint)
            addView(wheel, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 8.dp() })
        }
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(col, FrameLayout.LayoutParams(-1, -1))
            setOnApplyWindowInsetsListener { _, i ->
                col.setPadding(0, i.systemWindowInsetTop, 0, i.systemWindowInsetBottom + 16.dp())
                i
            }
        }
        setContentView(root)

        rv.post {
            val p = (rv.height - itemH) / 2
            rv.setPadding(0, p, 0, p)
            lm.scrollToPositionWithOffset(cur, 0)
            rv.post { fx() }
        }

        // плавное появление колеса
        wheel.alpha = 0f
        wheel.translationY = 40.dp().toFloat()
        wheel.animate().alpha(1f).translationY(0f).setDuration(520)
            .setInterpolator(DecelerateInterpolator(1.6f)).start()
    }
}
