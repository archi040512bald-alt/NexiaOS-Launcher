package x

import android.app.Activity
import android.content.Intent
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

@Suppress("DEPRECATION")
class Tel : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()

    // ---------- фон: размытые волны от светло-голубого к чёрному ----------

    inner class Bg : View(this@Tel) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ys = floatArrayOf(.21f, .35f, .46f, .58f, .72f)
        private val amp = floatArrayOf(.030f, .035f, .040f, .040f, .035f)
        private val ph = floatArrayOf(.4f, 1.7f, 3.0f, .9f, 2.2f)
        private val fr = floatArrayOf(1.0f, 1.3f, .9f, 1.1f, 1.4f)
        private val cl = intArrayOf(
            0xFF6AAEEA.toInt(), 0xFF2B7AD1.toInt(), 0xFF0C52AB.toInt(), 0xFF04357F.toInt(), 0xFF010F2B.toInt()
        )

        init { setLayerType(LAYER_TYPE_SOFTWARE, null) }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            p.shader = LinearGradient(0f, 0f, 0f, h * .3f, 0xFFC4E1F8.toInt(), 0xFF8DC1EF.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
            p.shader = null
            p.maskFilter = BlurMaskFilter(40.dp().toFloat(), BlurMaskFilter.Blur.NORMAL)
            for (i in ys.indices) {
                p.color = cl[i]
                val path = Path()
                path.moveTo(-40f, h)
                var x = -40f
                while (x <= w + 56f) {
                    val y = h * ys[i] + h * amp[i] * sin(2 * PI * fr[i] * x / w + ph[i]).toFloat()
                    path.lineTo(x, y)
                    x += 16f
                }
                path.lineTo(w + 56f, h)
                path.close()
                c.drawPath(path, p)
            }
            p.maskFilter = null
            p.shader = LinearGradient(0f, h * .78f, 0f, h * .92f, 0x00000000, 0xFF000000.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(0f, h * .78f, w, h, p)
            p.shader = null
        }
    }

    // кнопка «назад»: стеклянный круг (liquid glass)
    inner class Back : View(this@Tel) {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val hi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        private val sh = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        init { setLayerType(LAYER_TYPE_SOFTWARE, null) }

        override fun setPressed(p: Boolean) {
            super.setPressed(p)
            val z = if (p) .9f else 1f
            animate().scaleX(z).scaleY(z).setDuration(if (p) 120L else 320L)
                .setInterpolator(if (p) DecelerateInterpolator() else OvershootInterpolator(3f)).start()
        }

        override fun onDraw(c: Canvas) {
            val d = resources.displayMetrics.density
            val w = width.toFloat()
            val h = height.toFloat()
            val cx = w / 2
            val cy = h / 2
            val r = w / 2 - 4 * d
            // мягкая тень
            sh.color = 0x33001A5C
            sh.maskFilter = BlurMaskFilter(5 * d, BlurMaskFilter.Blur.NORMAL)
            c.drawCircle(cx, cy + 2 * d, r, sh)
            // полупрозрачное «стекло»
            fill.shader = RadialGradient(
                cx - r * .3f, cy - r * .4f, r * 1.5f,
                intArrayOf(0x66FFFFFF, 0x2EFFFFFF, 0x47FFFFFF), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP
            )
            c.drawCircle(cx, cy, r, fill)
            // кромка: ярче сверху-слева и снизу-справа
            rim.strokeWidth = 1.2f * d
            rim.shader = LinearGradient(
                cx - r, cy - r, cx + r, cy + r,
                intArrayOf(0xE6FFFFFF.toInt(), 0x1FFFFFFF, 0x99FFFFFF.toInt()), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP
            )
            c.drawCircle(cx, cy, r - .6f * d, rim)
            // блик сверху
            hi.strokeWidth = 2.2f * d
            hi.color = 0x8CFFFFFF.toInt()
            hi.maskFilter = BlurMaskFilter(1.2f * d, BlurMaskFilter.Blur.NORMAL)
            c.drawArc(RectF(cx - r + 4 * d, cy - r + 4 * d, cx + r - 4 * d, cy + r - 4 * d), 200f, 85f, false, hi)
            // стрелка
            ar.strokeWidth = 2f * d
            c.drawPath(Path().apply {
                moveTo(cx + r * .44f, cy); lineTo(cx - r * .44f, cy)
                moveTo(cx - r * .10f, cy - r * .34f); lineTo(cx - r * .44f, cy); lineTo(cx - r * .10f, cy + r * .34f)
            }, ar)
        }
    }

    inner class Chev : View(this@Tel) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xB3FFFFFF.toInt()
            strokeWidth = 1.5f * resources.displayMetrics.density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            c.drawPath(Path().apply {
                moveTo(w * .2f, h * .12f); lineTo(w * .8f, h * .5f); lineTo(w * .2f, h * .88f)
            }, p)
        }
    }

    inner class Prog(val frac: Float) : View(this@Tel) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            p.color = 0x33FFFFFF
            c.drawRoundRect(RectF(0f, 0f, w, h), h / 2, h / 2, p)
            p.color = 0xE6FFFFFF.toInt()
            c.drawRoundRect(RectF(0f, 0f, w * frac, h), h / 2, h / 2, p)
        }
    }

    // ---------- данные ----------

    private fun storage(): Pair<String, Float> {
        val st = StatFs(Environment.getDataDirectory().path)
        val total = st.totalBytes
        val free = st.availableBytes
        val sizes = longArrayOf(16, 32, 64, 128, 256, 512, 1024, 2048)
        val mk = sizes.firstOrNull { it >= total / 1e9 } ?: sizes.last()
        val used = mk * 1e9 - free
        val frac = (used / (mk * 1e9)).toFloat().coerceIn(0f, 1f)
        return String.format(Locale.US, "%.1fGB/%dGB", used / 1e9, mk) to frac
    }

    private fun go(a: String) {
        try {
            startActivity(Intent(a))
        } catch (e: Exception) {
            try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (e2: Exception) {}
        }
    }

    // ---------- элементы ----------

    private fun row(label: String, value: String, chev: Boolean, h: Int, extra: View? = null, wrap: Boolean = false, f: (() -> Unit)? = null) =
        LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = h.dp()
            setPadding(16.dp(), 6.dp(), 15.dp(), 6.dp())
            addView(TextView(context).apply {
                text = label
                textSize = 17f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            if (value.isNotEmpty() || extra != null) {
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.END
                    setPadding(12.dp(), 0, 0, 0)
                    addView(TextView(context).apply {
                        text = value
                        textSize = 15f
                        gravity = Gravity.END
                        setTextColor(0xB3FFFFFF.toInt())
                        if (wrap) {
                            maxWidth = (resources.displayMetrics.widthPixels * .48f).toInt()
                            maxLines = 3
                        } else {
                            setSingleLine()
                        }
                    })
                    if (extra != null) addView(extra, LinearLayout.LayoutParams(-1, 3.dp()).apply {
                        topMargin = 6.dp()
                    })
                }, LinearLayout.LayoutParams(-2, -2))
            }
            if (chev) addView(Chev(), LinearLayout.LayoutParams(10.dp(), 16.dp()).apply { leftMargin = 10.dp() })
            if (f != null) {
                background = StateListDrawable().apply {
                    addState(intArrayOf(android.R.attr.state_pressed), ColorDrawable(0x1AFFFFFF))
                    addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
                }
                setOnClickListener { f() }
            }
        }

    private fun card(vararg rows: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply { setColor(0x1FFFFFFF); cornerRadius = 20.dp().toFloat() }
        clipToOutline = true
        for (r in rows) addView(r, LinearLayout.LayoutParams(-1, -2))
    }

    private val lv = L.ver

    override fun onResume() {
        super.onResume()
        if (lv != L.ver) recreate()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        val hpx = resources.displayMetrics.heightPixels
        val devName = try { Settings.Global.getString(contentResolver, "device_name") } catch (e: Exception) { null }
            ?: "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
        val (stText, stFrac) = storage()
        val ver = try { packageManager.getPackageInfo(packageName, 0).versionName } catch (e: Exception) { "" }

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(27.dp(), 0, 27.dp(), 24.dp())
        }
        col.addView(View(this), LinearLayout.LayoutParams(-1, (hpx * .278f).toInt() - 28.dp()))
        col.addView(TextView(this).apply {
            text = "NextOS"
            textSize = 44f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setTextColor(0xF2FFFFFF.toInt())
            setShadowLayer(28f, 0f, 0f, 0x883E8BFF.toInt())
        }, LinearLayout.LayoutParams(-1, -2))
        col.addView(TextView(this).apply {
            text = ver
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(0xAAD0E4FF.toInt())
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 6.dp() })
        col.addView(View(this), LinearLayout.LayoutParams(-1, (hpx * .21f).toInt() - 12.dp()))

        val gap = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() }
        col.addView(card(
            row(L.t("Название устройства"), devName, true, 52) { go(Settings.ACTION_DEVICE_INFO_SETTINGS) },
            row(L.t("Память"), stText, true, 58, Prog(stFrac)) { go(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) }
        ), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        col.addView(card(row(L.t("Версия ОС"), Build.DISPLAY, false, 53, wrap = true)), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        col.addView(card(row(L.t("Версия Android"), "${Build.VERSION.RELEASE} ${Build.ID}", false, 53)),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        col.addView(card(row(L.t("Обновление безопасности"), Build.VERSION.SECURITY_PATCH, false, 53)),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        col.addView(card(row(L.t("Подробная информация и характеристики"), "", true, 62) {
            go(Settings.ACTION_DEVICE_INFO_SETTINGS)
        }), LinearLayout.LayoutParams(-1, -2))

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        root.addView(Bg(), FrameLayout.LayoutParams(-1, -1))
        root.addView(ScrollView(this).apply {
            addView(col)
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            clipToPadding = false
        }, FrameLayout.LayoutParams(-1, -1))

        val back = Back().apply { setOnClickListener { finish() } }
        val backLp = FrameLayout.LayoutParams(54.dp(), 54.dp()).apply {
            leftMargin = 23.dp()
            topMargin = 40.dp()
        }
        root.addView(back, backLp)

        root.setOnApplyWindowInsetsListener { _, i ->
            backLp.topMargin = i.systemWindowInsetTop + 16.dp()
            back.layoutParams = backLp
            col.setPadding(27.dp(), 0, 27.dp(), i.systemWindowInsetBottom + 24.dp())
            i
        }
        setContentView(root)
    }
}
