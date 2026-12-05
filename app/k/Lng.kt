package x

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Suppress("DEPRECATION")
class Lng : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }

    private val langs = listOf(
        "ru" to "Русский", "en" to "English", "uk" to "Українська", "be" to "Беларуская",
        "kk" to "Қазақша", "de" to "Deutsch", "fr" to "Français", "es" to "Español",
        "it" to "Italiano", "pt" to "Português", "tr" to "Türkçe", "pl" to "Polski",
        "zh" to "中文", "ja" to "日本語", "ko" to "한국어", "ar" to "العربية", "hi" to "हिन्दी"
    )

    // барабан: язык системы строго по центру, сверху и снизу поровну
    private val half by lazy { (langs.size - 1) / 2 }
    private val order by lazy {
        val sys = langs[sysIdx()]
        val rest = langs.filter { it.first != sys.first }
        rest.take(half) + sys + rest.drop(half)
    }

    // язык системы (если его нет в списке — English)
    private fun sysIdx(): Int {
        val l = Locale.getDefault().language
        val i = langs.indexOfFirst { it.first == l }
        return if (i >= 0) i else 1
    }

    // ---------- вертикальный барабан языков ----------

    inner class Wheel(private val names: List<String>) : View(this@Lng) {
        var cur = 0
        var onPick: (Int) -> Unit = {}

        private var off = 0f
        private val ih = 66.dp().toFloat()
        private val big = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 30f, resources.displayMetrics)
        private val small = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 21f, resources.displayMetrics)
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3A3A3C.toInt() }
        private var an: ValueAnimator? = null
        private var vt: VelocityTracker? = null
        private var ly = 0f
        private var y0 = 0f
        private var moved = false
        private var lastTick = 0

        fun jump(i: Int) {
            an?.cancel()
            cur = i
            off = i.toFloat()
            lastTick = i
            invalidate()
        }

        fun go(i: Int) {
            val t = i.coerceIn(0, names.size - 1)
            an?.cancel()
            val from = off
            var ok = true
            an = ValueAnimator.ofFloat(from, t.toFloat()).apply {
                duration = (200 + abs(t - from) * 45f).toLong().coerceAtMost(650L)
                interpolator = DecelerateInterpolator(1.6f)
                addUpdateListener {
                    off = it.animatedValue as Float
                    tick()
                    invalidate()
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationCancel(a: Animator) { ok = false }
                    override fun onAnimationEnd(a: Animator) { if (ok) settle(t) }
                })
                start()
            }
        }

        private fun settle(t: Int) {
            off = t.toFloat()
            if (t != cur) {
                cur = t
                onPick(t)
            }
            invalidate()
        }

        private fun tick() {
            val r = off.roundToInt()
            if (r != lastTick) {
                lastTick = r
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    an?.cancel()
                    vt?.recycle()
                    vt = VelocityTracker.obtain()
                    vt?.addMovement(e)
                    ly = e.y
                    y0 = e.y
                    moved = false
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_MOVE -> {
                    vt?.addMovement(e)
                    if (abs(e.y - y0) > 8.dp()) moved = true
                    off = (off - (e.y - ly) / ih).coerceIn(0f, (names.size - 1).toFloat())
                    ly = e.y
                    tick()
                    invalidate()
                }
                MotionEvent.ACTION_UP -> {
                    vt?.addMovement(e)
                    if (!moved) {
                        go((off + (e.y - height / 2f) / ih).roundToInt())
                    } else {
                        vt?.computeCurrentVelocity(1000)
                        val vy = vt?.yVelocity ?: 0f
                        go((off - vy / ih * 0.22f).roundToInt())
                    }
                    vt?.recycle()
                    vt = null
                }
                MotionEvent.ACTION_CANCEL -> {
                    go(off.roundToInt())
                    vt?.recycle()
                    vt = null
                }
            }
            return true
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val cy = h / 2f
            val m = 18.dp().toFloat()
            val r = 26.dp().toFloat()

            // серая подсветка выбранного
            c.drawRoundRect(RectF(m, cy - ih * 0.46f, w - m, cy + ih * 0.46f), r, r, bg)

            val lo = max(0, (off - h / 2f / ih).toInt() - 1)
            val hi = min(names.size - 1, (off + h / 2f / ih).toInt() + 1)
            for (i in lo..hi) {
                val d = i - off
                val ad = abs(d)
                val y = cy + d * ih
                if (y < -ih || y > h + ih) continue
                val k = min(ad, 1f)
                val far = min(max(ad - 1f, 0f), 4f)
                p.textSize = (big + (small - big) * k) * (1f - 0.04f * far)
                p.color = Color.WHITE
                p.alpha = (255f * (1f - 0.55f * k) * (1f - 0.18f * far)).toInt().coerceIn(30, 255)
                p.typeface = if (k < 0.5f) Typeface.create("sans-serif-medium", Typeface.NORMAL) else Typeface.DEFAULT
                val fm = p.fontMetrics
                c.drawText(names[i], w / 2f, y - (fm.ascent + fm.descent) / 2f, p)
            }
        }
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(0, R.anim.c_out)
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Tr.init(this)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14.dp(), 0, 14.dp(), 14.dp())
        }

        col.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(BackBtn(context).apply { setOnClickListener { finish() } }, LinearLayout.LayoutParams(46.dp(), 46.dp()))
            addView(TextView(context).apply {
                text = tr("Язык")
                textSize = 25f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 16.dp() })
        }, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = 14.dp()
            leftMargin = 4.dp()
        })

        val l = Locale.getDefault().language
        val known = langs.any { it.first == l }
        col.addView(TextView(this).apply {
            text = tr("Язык системы") + ": " + (if (known) langs[sysIdx()].second else Locale.getDefault().displayLanguage)
            textSize = 15f
            setTextColor(0xFF8E8E93.toInt())
            setPadding(6.dp(), 0, 6.dp(), 0)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14.dp() })

        val wheel = Wheel(order.map { it.second })
        val saved = sp.getString("lang", null)
        val start = order.indexOfFirst { it.first == saved }.let { if (it >= 0) it else half }
        wheel.jump(start)
        wheel.onPick = { i ->
            // выбор совпал с системным — значит «как в системе»
            if (i == half) sp.edit().remove("lang").apply()
            else sp.edit().putString("lang", order[i].first).apply()
            if (Tr.want(this) != Tr.code) { Tr.reload(this); window.decorView.post { recreate() } }
        }
        col.addView(wheel, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 8.dp() })

        col.addView(TextView(this).apply {
            text = tr("Как в системе")
            textSize = 18f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(0xFF4A86FF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 20.dp(), 0, 20.dp())
            background = GradientDrawable().apply {
                setColor(0xFF1F1F21.toInt())
                cornerRadius = 28.dp().toFloat()
            }
            setOnClickListener { wheel.go(half) }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10.dp() })

        col.setOnApplyWindowInsetsListener { v, i ->
            v.setPadding(14.dp(), i.systemWindowInsetTop, 14.dp(), i.systemWindowInsetBottom + 14.dp())
            i
        }
        setContentView(col)
    }
}
