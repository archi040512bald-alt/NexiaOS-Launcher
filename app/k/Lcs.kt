package x

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Space
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

// Настройка экрана блокировки: обои телефона + пунктирные блоки.
// Нажатие на подпись блока скрывает/показывает его.
@Suppress("DEPRECATION")
class Lcs : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }
    private val hd = Handler(Looper.getMainLooper())
    private var clockTv: TextView? = null
    private var dateTv: TextView? = null

    // ---------- рисованные значки ----------

    inner class Gl(private val k: Int, private val pct: Int = 0) : View(this@Lcs) {
        private val f = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        private fun tri(x1: Float, x2: Float): Path = Path().apply {
            moveTo(x1, 5.5f); lineTo(x2, 12f); lineTo(x1, 18.5f); close()
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            c.scale(w / 24f, w / 24f)
            when (k) {
                0 -> { // солнце
                    c.drawCircle(12f, 12f, 4.4f, f)
                    s.strokeWidth = 1.9f
                    for (i in 0 until 8) {
                        val a = Math.toRadians(i * 45.0)
                        val ca = cos(a).toFloat()
                        val sa = sin(a).toFloat()
                        c.drawLine(12f + ca * 7.4f, 12f + sa * 7.4f, 12f + ca * 10f, 12f + sa * 10f, s)
                    }
                }
                1 -> { // активность: кольца
                    s.strokeWidth = 2.2f
                    val rs = floatArrayOf(10f, 7f, 4f)
                    val sweep = floatArrayOf(250f, 300f, 200f)
                    for (i in 0 until 3) {
                        val r = rs[i]
                        s.alpha = 70
                        c.drawCircle(12f, 12f, r, s)
                        s.alpha = 255
                        c.drawArc(RectF(12f - r, 12f - r, 12f + r, 12f + r), -90f, sweep[i], false, s)
                    }
                }
                2 -> { // батарея: кольцо и процент
                    s.strokeWidth = 2.2f
                    s.alpha = 70
                    c.drawCircle(12f, 12f, 10f, s)
                    s.alpha = 255
                    c.drawArc(RectF(2f, 2f, 22f, 22f), -90f, 360f * pct / 100f, false, s)
                    s.strokeWidth = 1.2f
                    c.drawRoundRect(8.6f, 6.4f, 15f, 9.6f, 0.9f, 0.9f, s)
                    c.drawRect(15.3f, 7.3f, 16f, 8.7f, f)
                    tp.textSize = 5.2f
                    c.drawText("$pct%", 12f, 15.6f, tp)
                }
                4 -> { // колокольчик
                    c.drawPath(Path().apply {
                        moveTo(5.5f, 17.5f); lineTo(7.2f, 15.6f); lineTo(7.2f, 10.8f)
                        cubicTo(7.2f, 6.2f, 16.8f, 6.2f, 16.8f, 10.8f)
                        lineTo(16.8f, 15.6f); lineTo(18.5f, 17.5f); close()
                    }, f)
                    c.drawCircle(12f, 5.4f, 1.1f, f)
                    c.drawCircle(12f, 20.1f, 1.7f, f)
                }
                5 -> { // фонарик
                    c.drawRoundRect(8f, 2.5f, 16f, 7.5f, 1.4f, 1.4f, f)
                    c.drawPath(Path().apply {
                        moveTo(8.8f, 8.6f); lineTo(15.2f, 8.6f); lineTo(14.2f, 21.5f); lineTo(9.8f, 21.5f); close()
                    }, f)
                    f.color = 0xFF3A3A3E.toInt()
                    c.drawRoundRect(11.1f, 11.2f, 12.9f, 15.2f, 0.9f, 0.9f, f)
                    f.color = Color.WHITE
                }
                6 -> { // камера
                    c.drawRoundRect(8.6f, 4.6f, 15.4f, 8.8f, 1.6f, 1.6f, f)
                    c.drawRoundRect(3f, 7.2f, 21f, 19.6f, 3f, 3f, f)
                    f.color = 0xFF3A3A3E.toInt()
                    c.drawCircle(12f, 13.4f, 4.3f, f)
                    f.color = Color.WHITE
                    c.drawCircle(12f, 13.4f, 2.5f, f)
                }
                7 -> { // назад
                    c.drawPath(tri(11.5f, 3f), f)
                    c.drawPath(tri(21f, 12.5f), f)
                }
                8 -> { // пауза
                    c.drawRoundRect(5.5f, 4f, 10f, 20f, 1.4f, 1.4f, f)
                    c.drawRoundRect(14f, 4f, 18.5f, 20f, 1.4f, 1.4f, f)
                }
                else -> { // вперёд
                    c.drawPath(tri(3f, 11.5f), f)
                    c.drawPath(tri(12.5f, 21f), f)
                }
            }
        }
    }

    // шестерёнка на подписи
    inner class Gear : View(this@Lcs) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            p.strokeWidth = w * .2f
            c.drawCircle(w / 2f, w / 2f, w * .25f, p)
            p.strokeWidth = w * .15f
            c.save()
            c.translate(w / 2f, w / 2f)
            for (i in 0 until 8) {
                c.drawLine(0f, -w * .36f, 0f, -w * .46f, p)
                c.rotate(45f)
            }
            c.restore()
        }
    }

    // обложка плеера
    inner class Art : View(this@Lcs) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val r = w * .18f
            c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, w), r, r, Path.Direction.CW) })
            p.shader = LinearGradient(0f, 0f, 0f, w, 0xFF2B1459.toInt(), 0xFFE0489F.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, w, p)
            p.shader = null
            p.color = 0xFFFFB454.toInt()
            c.drawCircle(w / 2f, w * .5f, w * .24f, p)
            p.color = 0xFF1A0B33.toInt()
            c.drawRect(0f, w * .62f, w, w, p)
            p.color = 0xFFFF5FD2.toInt()
            for (i in 0..2) c.drawRect(0f, w * (.68f + i * .1f), w, w * (.69f + i * .1f), p)
        }
    }

    // ---------- строительные блоки ----------

    private fun glass(r: Int) = GradientDrawable().apply {
        setColor(0x59454548)
        cornerRadius = r.dp().toFloat()
    }

    private fun txt(t: String, sz: Float, bold: Boolean = false, c: Int = Color.WHITE) = TextView(this).apply {
        text = t
        textSize = sz
        setTextColor(c)
        gravity = Gravity.CENTER
        maxLines = 1
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private fun pill(label: String, click: () -> Unit): LinearLayout = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(8.dp(), 0, 10.dp(), 0)
        background = GradientDrawable().apply {
            setColor(0x8C48484C.toInt())
            cornerRadius = 20.dp().toFloat()
            setStroke(1.dp(), 0x33FFFFFF)
        }
        addView(Gear(), LinearLayout.LayoutParams(14.dp(), 14.dp()))
        addView(TextView(context).apply {
            text = label
            textSize = 10.5f
            setTextColor(Color.WHITE)
            maxLines = 1
            setPadding(5.dp(), 0, 0, 0)
        }, LinearLayout.LayoutParams(-2, -2))
        setOnClickListener { click() }
    }

    // пунктирный блок с подписью-шестерёнкой на нижней границе
    private fun slot(id: String, label: String, content: View, cw: Int, ch: Int): FrameLayout {
        val box = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                cornerRadius = 20.dp().toFloat()
                setStroke(1.dp(), 0xB3FFFFFF.toInt(), 6.dp().toFloat(), 4.dp().toFloat())
            }
            alpha = if (sp.getInt("lk_$id", 1) == 1) 1f else 0.3f
            addView(content, FrameLayout.LayoutParams(cw, ch).apply {
                gravity = Gravity.CENTER
                setMargins(6.dp(), 6.dp(), 6.dp(), 6.dp())
            })
        }
        return FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
            setPadding(0, 0, 0, 11.dp())
            addView(box, FrameLayout.LayoutParams(-1, -2))
            addView(pill(label) {
                val shown = sp.getInt("lk_$id", 1) == 1
                sp.edit().putInt("lk_$id", if (shown) 0 else 1).apply()
                box.animate().alpha(if (shown) 0.3f else 1f).setDuration(200).start()
            }, FrameLayout.LayoutParams(-2, 22.dp(), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        }
    }

    private fun circle(k: Int) = FrameLayout(this).apply {
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0x66303034)
        }
        addView(Gl(k), FrameLayout.LayoutParams(28.dp(), 28.dp(), Gravity.CENTER))
    }

    private fun wall() {
        try {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null))
        } catch (e: Exception) {
        }
    }

    // ---------- время ----------

    private fun tick() {
        val d = Date()
        val loc = Locale(Tr.code)
        val is24 = android.text.format.DateFormat.is24HourFormat(this)
        clockTv?.text = SimpleDateFormat(if (is24) "HH:mm" else "h:mm", loc).format(d)
        var s = SimpleDateFormat("EEEE, d MMMM", loc).format(d)
        if (s.isNotEmpty()) s = s.substring(0, 1).uppercase(loc) + s.substring(1)
        dateTv?.text = s
    }

    private val loop = object : Runnable {
        override fun run() {
            tick()
            hd.postDelayed(this, 10000)
        }
    }

    override fun onResume() {
        super.onResume()
        hd.post(loop)
    }

    override fun onPause() {
        super.onPause()
        hd.removeCallbacks(loop)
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
            clipChildren = false
            setPadding(14.dp(), 0, 14.dp(), 24.dp())
        }

        // шапка
        col.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(BackBtn(context).apply { setOnClickListener { finish() } }, LinearLayout.LayoutParams(46.dp(), 46.dp()))
            addView(TextView(context).apply {
                text = tr("Настройка экрана блокировки")
                textSize = 17f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                maxLines = 2
                setPadding(8.dp(), 0, 8.dp(), 0)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(TextView(context).apply {
                text = tr("Готово")
                textSize = 16f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(Color.BLACK)
                setPadding(18.dp(), 10.dp(), 18.dp(), 10.dp())
                background = GradientDrawable().apply {
                    setColor(0xFFE3E3E8.toInt())
                    cornerRadius = 20.dp().toFloat()
                }
                setOnClickListener { finish() }
            }, LinearLayout.LayoutParams(-2, -2))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14.dp() })

        // часы и дата
        val ck = TextView(this).apply {
            textSize = 88f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            includeFontPadding = false
            setPadding(12.dp(), 4.dp(), 12.dp(), 4.dp())
        }
        clockTv = ck
        col.addView(slot("clock", tr("Часы"), ck, -2, -2),
            LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = 30.dp() })

        val dt = TextView(this).apply {
            textSize = 24f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setPadding(14.dp(), 4.dp(), 14.dp(), 4.dp())
        }
        dateTv = dt
        col.addView(slot("date", tr("Дата"), dt, -2, -2),
            LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = 8.dp() })

        // четыре плитки
        val raw = try {
            val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        } catch (e: Exception) {
            0
        }
        val pct = if (raw in 1..100) raw else 88

        val weather = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = glass(18)
            addView(Gl(0), LinearLayout.LayoutParams(26.dp(), 26.dp()))
            addView(txt("+22°", 17f, true))
            addView(txt(tr("Солнечно"), 11f))
        }
        val actv = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            background = glass(18)
            addView(Gl(1), LinearLayout.LayoutParams(54.dp(), 54.dp()))
        }
        val battery = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            background = glass(18)
            addView(Gl(2, pct), LinearLayout.LayoutParams(62.dp(), 62.dp()))
        }
        val calendar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = glass(18)
            addView(txt("11:00", 20f, true))
            addView(txt(tr("Встреча"), 12f))
        }
        val row = LinearLayout(this).apply { clipChildren = false }
        val tiles = listOf(
            Triple("weather", tr("Погода"), weather), Triple("activity", tr("Активность"), actv),
            Triple("battery", tr("Батарея"), battery), Triple("calendar", tr("Календарь"), calendar)
        )
        for ((id, label, v) in tiles) {
            row.addView(slot(id, label, v, -1, 84.dp()),
                LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(3.dp(), 0, 3.dp(), 0) })
        }
        col.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 26.dp() })

        // плеер
        val player = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12.dp(), 12.dp(), 14.dp(), 12.dp())
            background = glass(22)
            addView(Art(), LinearLayout.LayoutParams(54.dp(), 54.dp()))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    text = tr("Сейчас играет") + ":"
                    textSize = 13f
                    setTextColor(0xFFC4C4CA.toInt())
                    maxLines = 1
                })
                addView(TextView(context).apply {
                    text = "Synthwave Dreams"
                    textSize = 17f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setTextColor(Color.WHITE)
                    maxLines = 1
                })
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 14.dp() })
            addView(Gl(7), LinearLayout.LayoutParams(26.dp(), 26.dp()).apply { leftMargin = 8.dp() })
            addView(Gl(8), LinearLayout.LayoutParams(26.dp(), 26.dp()).apply { leftMargin = 12.dp() })
            addView(Gl(9), LinearLayout.LayoutParams(26.dp(), 26.dp()).apply { leftMargin = 12.dp() })
        }
        col.addView(slot("player", tr("Плеер"), player, -1, -2),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14.dp() })

        // уведомления
        val notif = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16.dp(), 14.dp(), 16.dp(), 14.dp())
            background = glass(22)
            addView(Gl(4), LinearLayout.LayoutParams(24.dp(), 24.dp()))
            addView(TextView(context).apply {
                text = tr("Уведомления") + ": 2"
                textSize = 18f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(Color.WHITE)
                maxLines = 1
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 12.dp() })
        }
        col.addView(slot("notif", tr("Уведомления"), notif, -1, -2),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = 4.dp() })

        // обои и эффекты
        col.addView(pill(tr("Обои и эффекты")) { wall() },
            LinearLayout.LayoutParams(-2, 28.dp()).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = 34.dp() })

        col.addView(Space(this).apply { minimumHeight = 30.dp() }, LinearLayout.LayoutParams(-1, 0, 1f))

        // фонарик и камера
        val bot = LinearLayout(this).apply {
            clipChildren = false
            gravity = Gravity.CENTER_VERTICAL
        }
        bot.addView(slot("torch", tr("Фонарик"), circle(5), 64.dp(), 64.dp()), LinearLayout.LayoutParams(-2, -2))
        bot.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        bot.addView(slot("cam", tr("Камера"), circle(6), 64.dp(), 64.dp()), LinearLayout.LayoutParams(-2, -2))
        col.addView(bot, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = 10.dp()
            leftMargin = 6.dp()
            rightMargin = 6.dp()
        })

        // полоса жеста
        val bar = View(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 3.dp().toFloat()
            }
        }
        col.addView(slot("bar", tr("Жест / Полоса"), bar, 134.dp(), 5.dp()),
            LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = 14.dp() })

        setContentView(ScrollView(this).apply {
            addView(col)
            isFillViewport = true
            clipChildren = false
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x66000000.toInt(), 0x33000000.toInt(), 0x99000000.toInt())
            )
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
