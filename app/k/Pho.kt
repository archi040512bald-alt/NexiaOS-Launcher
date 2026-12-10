package x

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

@Suppress("DEPRECATION")
class Pho : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()

    private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    // ---------- виды ----------

    inner class Bg : View(this@Pho) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            p.shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(
                    0xFFBCDCF6.toInt(), 0xFF8DBFF0.toInt(), 0xFF3C86E0.toInt(), 0xFF1456BE.toInt(),
                    0xFF082A78.toInt(), 0xFF020A24.toInt(), 0xFF000000.toInt()
                ),
                floatArrayOf(0f, 0.14f, 0.3f, 0.45f, 0.6f, 0.78f, 0.92f), Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, w, h, p)
            // мягкие «облака»
            p.shader = RadialGradient(w * 0.5f, h * 0.3f, w * 0.8f, intArrayOf(0x55FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
            p.shader = RadialGradient(w * 0.15f, h * 0.5f, w * 0.7f, intArrayOf(0x553C86E0, 0x003C86E0), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
        }
    }

    inner class LBack : View(this@Pho) {
        override fun onDraw(c: Canvas) {
            val d = resources.displayMetrics.density
            val w = width.toFloat()
            val h = height.toFloat()
            val r = w / 2f - 1.5f * d
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.style = Paint.Style.FILL
            p.color = 0x33FFFFFF
            c.drawCircle(w / 2f, h / 2f, r, p)
            p.shader = RadialGradient(w * 0.3f, h * 0.25f, w * 0.4f, intArrayOf(0x55FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            c.drawCircle(w / 2f, h / 2f, r, p)
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.5f * d
            p.shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(0xCCFFFFFF.toInt(), 0x33FFFFFF, 0x99FFFFFF.toInt()),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
            )
            c.drawCircle(w / 2f, h / 2f, r, p)
            val s = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.WHITE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = 2.2f
            }
            c.save()
            c.translate(w * 0.27f, h * 0.27f)
            c.scale(w * 0.46f / 24f, w * 0.46f / 24f)
            c.drawLine(5f, 12f, 19f, 12f, s)
            c.drawPath(Path().apply { moveTo(11f, 5f); lineTo(4.5f, 12f); lineTo(11f, 19f) }, s)
            c.restore()
        }
    }

    inner class Chev : View(this@Pho) {
        override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(11.dp(), 18.dp())

        override fun onDraw(c: Canvas) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = 0xCCFFFFFF.toInt()
                strokeWidth = 2.4f * resources.displayMetrics.density
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val w = width.toFloat()
            val h = height.toFloat()
            c.drawPath(Path().apply { moveTo(w * 0.15f, h * 0.06f); lineTo(w * 0.9f, h * 0.5f); lineTo(w * 0.15f, h * 0.94f) }, p)
        }
    }

    inner class Bar(val f: Float) : View(this@Pho) {
        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = 0x55FFFFFF
            c.drawRoundRect(RectF(0f, 0f, w, h), h / 2f, h / 2f, p)
            p.color = Color.WHITE
            c.drawRoundRect(RectF(0f, 0f, w * f.coerceIn(0.02f, 1f), h), h / 2f, h / 2f, p)
        }
    }

    // ---------- строки и карточки ----------

    private fun open(a: String) {
        try {
            startActivity(Intent(a))
        } catch (e: Exception) {
            try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (e2: Exception) {}
        }
    }

    private fun row(title: String, value: String, chev: Boolean, click: (() -> Unit)?, extra: View? = null): LinearLayout {
        val ww = resources.displayMetrics.widthPixels
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = 74.dp()
            setPadding(20.dp(), 14.dp(), 18.dp(), 14.dp())
            addView(TextView(context).apply {
                text = title
                textSize = 20f
                typeface = medium
                setTextColor(Color.WHITE)
                maxWidth = (ww * 0.36f).toInt()
            }, LinearLayout.LayoutParams(-2, -2))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    text = value
                    textSize = 17f
                    setTextColor(0xFFD6E2F3.toInt())
                    gravity = Gravity.END
                }, LinearLayout.LayoutParams(-1, -2))
                if (extra != null) addView(extra, LinearLayout.LayoutParams(-1, 3.dp()).apply { topMargin = 9.dp() })
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 14.dp() })
            if (chev) addView(Chev(), LinearLayout.LayoutParams(-2, -2).apply { leftMargin = 10.dp() })
            if (click != null) {
                background = RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), null, android.graphics.drawable.ColorDrawable(Color.WHITE))
                setOnClickListener { click() }
            }
        }
    }

    private fun card(vararg rows: View): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            setColor(0x26FFFFFF)
            cornerRadius = 28.dp().toFloat()
            setStroke(1.dp(), 0x1AFFFFFF)
        }
        clipToOutline = true
        for (r in rows) addView(r, LinearLayout.LayoutParams(-1, -2))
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

        // данные устройства
        val ver = try { packageManager.getPackageInfo(packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
        val nm = try { Settings.Global.getString(contentResolver, "device_name") } catch (e: Exception) { null }
        val dev: String = if (nm.isNullOrBlank()) Build.MODEL else nm

        var memTxt = "—"
        var frac = 0f
        try {
            val st = StatFs(Environment.getDataDirectory().path)
            val total = st.blockCountLong * st.blockSizeLong
            val used = total - st.availableBlocksLong * st.blockSizeLong
            val gbT = total / 1e9
            val std = listOf(16, 32, 64, 128, 256, 512, 1024, 2048).firstOrNull { it >= gbT } ?: gbT.toInt()
            memTxt = String.format(Locale.US, "%.1f ${tr("ГБ")} / %d ${tr("ГБ")}", used / 1e9, std)
            frac = (used.toDouble() / total).toFloat()
        } catch (e: Exception) {
        }

        val sec = try { Build.VERSION.SECURITY_PATCH } catch (e: Exception) { "" }

        // шапка: назад, NexiaOS и версия
        val hh = (resources.displayMetrics.heightPixels * 0.5f).toInt()
        val head = FrameLayout(this)
        head.addView(LBack(), FrameLayout.LayoutParams(46.dp(), 46.dp()).apply {
            gravity = Gravity.TOP or Gravity.START
            topMargin = 14.dp()
            leftMargin = 8.dp()
        })
        head.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(TextView(context).apply {
                text = "NexiaOS"
                gravity = Gravity.CENTER
                textSize = 62f
                typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
                setTextColor(Color.WHITE)
            })
            addView(TextView(context).apply {
                text = ver
                textSize = 18f
                setTextColor(0xCCFFFFFF.toInt())
            }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = 6.dp() })
        }, FrameLayout.LayoutParams(-1, -2).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            topMargin = (hh * 0.46f).toInt()
        })
        (head.getChildAt(0)).setOnClickListener { finish() }

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14.dp(), 0, 14.dp(), 24.dp())
        }
        col.addView(head, LinearLayout.LayoutParams(-1, hh))

        val gap = { LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14.dp() } }
        col.addView(
            card(
                row(tr("Название устройства"), dev, true, { open(Settings.ACTION_DEVICE_INFO_SETTINGS) }),
                row(tr("Память"), memTxt, true, { open(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) }, Bar(frac))
            ), gap()
        )
        col.addView(card(row(tr("Версия ОС"), Build.DISPLAY, false, null)), gap())
        col.addView(card(row(tr("Версия Android"), Build.VERSION.RELEASE + " " + Build.ID, false, null)), gap())
        col.addView(card(row(tr("Обновление безопасности"), sec, false, null)), gap())

        val root = FrameLayout(this)
        root.addView(Bg(), FrameLayout.LayoutParams(-1, -1))
        root.addView(ScrollView(this).apply {
            addView(col)
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setOnApplyWindowInsetsListener { v, i ->
                v.setPadding(0, i.systemWindowInsetTop, 0, i.systemWindowInsetBottom)
                i
            }
        }, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }
}
