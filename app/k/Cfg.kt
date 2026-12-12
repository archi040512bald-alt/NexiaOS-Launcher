package x

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.cos
import kotlin.math.sin

@Suppress("DEPRECATION")
class Cfg : Activity() {

    private val VER by lazy {
        try { packageManager.getPackageInfo(packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
    }

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()

    private val items = ArrayList<Triple<View, String, View>>()   // строка, заголовок, карточка
    private val cards = ArrayList<LinearLayout>()

    // ---------- иконки ----------

    inner class Ico(val k: Int) : View(this@Cfg) {
        private val f = Paint(Paint.ANTI_ALIAS_FLAG)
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
        private val g = arrayOf(
            0xFF5B7BFF to 0xFF9B5CF6, 0xFF9D5CF0 to 0xFF6C47E0, 0xFFFF7A45 to 0xFF1FC8D8,
            0xFFF9C740 to 0xFF4C86F7, 0xFF34C76F to 0xFF1FAE5A, 0xFF4A86FF to 0xFF2F5FEA,
            0xFFFF8F3D to 0xFF7B5CE0, 0xFF3D8BFF to 0xFF2F5CF0, 0xFFA3AAC8 to 0xFF7F87AE,
            0xFFFF6FA5 to 0xFF8B5CF0, 0xFF2FD1C5 to 0xFF3B7BEF
        )

        private fun gear(): Path {
            val p = Path()
            for (t in 0 until 8) {
                for ((d, r) in listOf(-13f to 7.3f, -8f to 9.6f, 8f to 9.6f, 13f to 7.3f)) {
                    val a = Math.toRadians((t * 45 + d).toDouble())
                    val x = 12f + r * cos(a).toFloat()
                    val y = 12f + r * sin(a).toFloat()
                    if (t == 0 && d == -13f) p.moveTo(x, y) else p.lineTo(x, y)
                }
            }
            p.close()
            return p
        }

        private fun arrow(c: Canvas, ang: Float, r: Float) {
            val a = Math.toRadians(ang.toDouble())
            val px = 12f + r * cos(a).toFloat()
            val py = 12f + r * sin(a).toFloat()
            val nx = cos(a).toFloat()
            val ny = sin(a).toFloat()
            val p = Path()
            p.moveTo(px - ny * 2f, py + nx * 2f)
            p.lineTo(px + nx * 1.6f, py + ny * 1.6f)
            p.lineTo(px - nx * 1.6f, py - ny * 1.6f)
            p.close()
            c.drawPath(p, f)
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            f.style = Paint.Style.FILL
            f.shader = LinearGradient(0f, 0f, w, w, g[k].first.toInt(), g[k].second.toInt(), Shader.TileMode.CLAMP)
            c.drawRoundRect(0f, 0f, w, w, w * .27f, w * .27f, f)
            f.shader = null
            f.color = Color.WHITE
            c.save()
            c.scale(w / 24f, w / 24f)
            s.strokeWidth = 1.6f
            when (k) {
                0 -> { // кисть
                    c.save()
                    c.rotate(45f, 12f, 12f)
                    c.drawRoundRect(10.5f, 11.5f, 13.5f, 21f, 1.5f, 1.5f, f)
                    c.drawPath(Path().apply {
                        moveTo(8.7f, 11.4f); lineTo(8.7f, 6.5f); quadTo(12f, 1.5f, 15.3f, 6.5f)
                        lineTo(15.3f, 11.4f); close()
                    }, f)
                    c.restore()
                }
                1 -> { // меню приложений и док
                    f.color = 0x40FFFFFF
                    c.drawRoundRect(3.5f, 4f, 20.5f, 20f, 3.5f, 3.5f, f)
                    f.color = Color.WHITE
                    for (r in 0..1) for (q in 0..2) c.drawCircle(8f + q * 4f, 9f + r * 4f, 1.25f, f)
                    c.drawRoundRect(7f, 16.2f, 17f, 17.8f, .8f, .8f, f)
                }
                2 -> { // анимации
                    s.strokeWidth = 2.6f
                    val t = Path().apply { moveTo(10.5f, 6.5f); lineTo(19.5f, 12f); lineTo(10.5f, 17.5f); close() }
                    c.drawPath(t, f)
                    c.drawPath(t, s)
                    s.strokeWidth = 1.6f
                    c.drawLine(3.5f, 9.5f, 7f, 9.5f, s)
                    c.drawLine(3f, 12f, 6.5f, 12f, s)
                    c.drawLine(3.5f, 14.5f, 7f, 14.5f, s)
                }
                3 -> { // умные функции и виджеты
                    c.drawRoundRect(4f, 4f, 11f, 11f, 2f, 2f, f)
                    c.drawRoundRect(4f, 13f, 11f, 20f, 2f, 2f, f)
                    c.drawRoundRect(13f, 13f, 20f, 20f, 2f, 2f, f)
                    c.drawPath(Path().apply {
                        moveTo(16.5f, 3.2f); quadTo(16.9f, 7.1f, 20.8f, 7.5f); quadTo(16.9f, 7.9f, 16.5f, 11.8f)
                        quadTo(16.1f, 7.9f, 12.2f, 7.5f); quadTo(16.1f, 7.1f, 16.5f, 3.2f); close()
                    }, f)
                }
                4 -> { // щит
                    c.drawPath(Path().apply {
                        moveTo(12f, 3f); lineTo(19.5f, 6f); lineTo(19.5f, 12f)
                        quadTo(19.5f, 18f, 12f, 21.2f); quadTo(4.5f, 18f, 4.5f, 12f); lineTo(4.5f, 6f); close()
                    }, f)
                    s.color = 0xFF22B05F.toInt()
                    s.strokeWidth = 2f
                    c.drawPath(Path().apply { moveTo(8.5f, 12.2f); lineTo(11f, 14.7f); lineTo(15.8f, 9.5f) }, s)
                    s.color = Color.WHITE
                }
                5 -> { // система и резервное копирование
                    c.drawPath(gear(), f)
                    f.color = 0xFF3A70F0.toInt()
                    c.drawCircle(12f, 12f, 5.4f, f)
                    f.color = Color.WHITE
                    s.strokeWidth = 1.5f
                    val o = RectF(9f, 9f, 15f, 15f)
                    c.drawArc(o, 200f, 130f, false, s)
                    c.drawArc(o, 20f, 130f, false, s)
                    arrow(c, 330f, 3f)
                    arrow(c, 150f, 3f)
                }
                6 -> { // о лаунчере
                    val h = Path().apply {
                        moveTo(3.8f, 11.5f); lineTo(12f, 4.2f); lineTo(20.2f, 11.5f); lineTo(18.4f, 11.5f)
                        lineTo(18.4f, 19f); lineTo(5.6f, 19f); lineTo(5.6f, 11.5f); close()
                    }
                    s.strokeWidth = 1.6f
                    c.drawPath(h, f)
                    c.drawPath(h, s)
                    f.color = 0xFF8A5BDC.toInt()
                    c.drawCircle(12f, 10.4f, 1.15f, f)
                    c.drawRoundRect(11.1f, 12.4f, 12.9f, 16.8f, .7f, .7f, f)
                }
                7 -> { // язык
                    s.strokeWidth = 1.5f
                    c.drawCircle(11f, 11f, 7.2f, s)
                    c.drawOval(RectF(7.6f, 3.8f, 14.4f, 18.2f), s)
                    c.drawLine(3.8f, 11f, 18.2f, 11f, s)
                    f.color = 0xFF2F66F2.toInt()
                    c.drawCircle(17.2f, 17.2f, 4.7f, f)
                    tp.textSize = 7.6f
                    c.drawText("A", 17.2f, 19.9f, tp)
                }
                9 -> { // иконки: плитки разной формы
                    c.drawRoundRect(3.6f, 3.6f, 11.2f, 11.2f, 2.7f, 2.7f, f)
                    c.drawRoundRect(12.8f, 12.8f, 20.4f, 20.4f, 2.7f, 2.7f, f)
                    f.color = 0xCCFFFFFF.toInt()
                    c.drawCircle(16.6f, 7.4f, 3.8f, f)
                    c.drawCircle(7.4f, 16.6f, 3.8f, f)
                    f.color = 0xFFC24FC0.toInt()
                    c.drawPath(Path().apply {
                        moveTo(16.6f, 14.3f); quadTo(16.8f, 16.4f, 18.9f, 16.6f)
                        quadTo(16.8f, 16.8f, 16.6f, 18.9f); quadTo(16.4f, 16.8f, 14.3f, 16.6f)
                        quadTo(16.4f, 16.4f, 16.6f, 14.3f); close()
                    }, f)
                }
                10 -> { // экран блокировки: замок
                    s.strokeWidth = 2f
                    c.drawPath(Path().apply {
                        moveTo(8.6f, 10.8f); lineTo(8.6f, 8.2f)
                        arcTo(RectF(8.6f, 4.2f, 15.4f, 12.2f), 180f, 180f)
                        lineTo(15.4f, 10.8f)
                    }, s)
                    c.drawRoundRect(5.5f, 10.5f, 18.5f, 20.2f, 2.8f, 2.8f, f)
                    f.color = 0xFF3585E8.toInt()
                    c.drawCircle(12f, 14.6f, 1.55f, f)
                    c.drawRoundRect(11.2f, 15.2f, 12.8f, 18.2f, .7f, .7f, f)
                    f.color = Color.WHITE
                }
                else -> { // о телефоне
                    f.alpha = 235
                    c.drawRoundRect(7f, 3.5f, 17f, 20.5f, 2.4f, 2.4f, f)
                    s.color = 0xFF7B84AA.toInt()
                    s.strokeWidth = 1.5f
                    c.drawLine(10.3f, 17.8f, 13.7f, 17.8f, s)
                    s.color = Color.WHITE
                }
            }
            c.restore()
        }
    }

    inner class Chev : View(this@Cfg) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xFF8E8E93.toInt()
            strokeWidth = 1.8f * resources.displayMetrics.density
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

    inner class Lens : View(this@Cfg) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xFF8E8E93.toInt()
            strokeWidth = 2f * resources.displayMetrics.density
            strokeCap = Paint.Cap.ROUND
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            c.drawCircle(w * .44f, w * .44f, w * .3f, p)
            c.drawLine(w * .66f, w * .66f, w * .88f, w * .88f, p)
        }
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(0, R.anim.c_out)
    }

    // ---------- действия ----------

    private fun soon() = Toast.makeText(this, tr("Скоро"), Toast.LENGTH_SHORT).show()

    private fun sys(a: String) {
        try {
            startActivity(Intent(a))
        } catch (e: Exception) {
            try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (e2: Exception) {}
        }
    }

    private fun about() {
        val d = Dialog(this)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24.dp(), 30.dp(), 24.dp(), 22.dp())
            background = GradientDrawable().apply {
                setColor(0xFF1C1C1E.toInt())
                cornerRadius = 30.dp().toFloat()
                setStroke(1.dp(), 0x26FFFFFF)
            }
        }

        card.addView(AboutIco(0), LinearLayout.LayoutParams(84.dp(), 84.dp()).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })

        card.addView(TextView(this).apply {
            text = tr("О лаунчере")
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 18.dp(), 0, 18.dp())
        }, LinearLayout.LayoutParams(-1, -2))

        card.addView(View(this).apply { setBackgroundColor(0x24FFFFFF) }, LinearLayout.LayoutParams(-1, 1.dp()))

        fun line(k: Int, t: String) {
            card.addView(LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(2.dp(), 9.dp(), 0, 9.dp())
                addView(AboutIco(k), LinearLayout.LayoutParams(24.dp(), 24.dp()))
                addView(TextView(context).apply {
                    text = t
                    textSize = 18f
                    setTextColor(0xFFE4E4E7.toInt())
                    setPadding(16.dp(), 0, 0, 0)
                }, LinearLayout.LayoutParams(0, -2, 1f))
            }, LinearLayout.LayoutParams(-1, -2).apply { if (k == 1) topMargin = 12.dp() })
        }
        line(1, tr("Разработчик") + ": Vexia Labs (by Vexio01)")
        line(2, tr("Версия") + ": $VER")
        line(3, tr("Платформа") + ": Android")

        card.addView(TextView(this).apply {
            text = "OK"
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            setPadding(34.dp(), 15.dp(), 34.dp(), 15.dp())
            background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = 40.dp().toFloat() }
            setOnClickListener { d.dismiss() }
        }, LinearLayout.LayoutParams(-2, -2).apply {
            gravity = Gravity.END
            topMargin = 16.dp()
        })

        d.setContentView(card)
        d.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout((resources.displayMetrics.widthPixels * 0.9f).toInt(), WindowManager.LayoutParams.WRAP_CONTENT)
            setDimAmount(0.45f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                val a = attributes
                a.blurBehindRadius = 40
                attributes = a
            }
        }
        d.show()
    }

    // иконки диалога «О лаунчере»: 0 — иконка лаунчера, 1 — код, 2 — инфо, 3 — android
    inner class AboutIco(val k: Int) : View(this@Cfg) {
        override fun onDraw(c: Canvas) {
            val f = Paint(Paint.ANTI_ALIAS_FLAG)
            val s = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            if (k == 0) {
                val w = width.toFloat()
                f.shader = LinearGradient(
                    0f, 0f, w, w,
                    intArrayOf(0xFFFF8F3A.toInt(), 0xFFE2587C.toInt(), 0xFF7F5AF0.toInt()),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
                c.drawRoundRect(0f, 0f, w, w, w * 0.27f, w * 0.27f, f)
                f.shader = null
                c.save()
                c.scale(w / 100f, w / 100f)
                f.color = Color.WHITE
                s.color = Color.WHITE
                s.strokeWidth = 7f
                val roof = Path().apply { moveTo(50f, 24f); lineTo(82f, 50f); lineTo(18f, 50f); close() }
                c.drawPath(roof, f)
                c.drawPath(roof, s)
                c.drawRoundRect(26f, 48f, 74f, 77f, 6f, 6f, f)
                f.color = 0xFF8B4DE8.toInt()
                c.drawCircle(50f, 53f, 3.8f, f)
                c.drawRoundRect(46.6f, 60f, 53.4f, 72f, 3.4f, 3.4f, f)
                c.restore()
                return
            }
            c.scale(width / 24f, width / 24f)
            f.color = 0xFFD2D2D6.toInt()
            s.color = 0xFFD2D2D6.toInt()
            s.strokeWidth = 2f
            when (k) {
                1 -> {
                    c.drawPath(Path().apply { moveTo(9f, 7f); lineTo(4f, 12f); lineTo(9f, 17f) }, s)
                    c.drawPath(Path().apply { moveTo(15f, 7f); lineTo(20f, 12f); lineTo(15f, 17f) }, s)
                }
                2 -> {
                    c.drawCircle(12f, 12f, 9f, s)
                    c.drawCircle(12f, 7.8f, 1.3f, f)
                    c.drawLine(12f, 11f, 12f, 17f, s)
                }
                3 -> {
                    c.drawArc(RectF(6f, 5f, 18f, 17f), 180f, 180f, true, f)
                    c.drawRoundRect(6f, 10f, 18f, 18.5f, 1.5f, 1.5f, f)
                    c.drawRoundRect(3f, 10.5f, 5f, 16f, 1f, 1f, f)
                    c.drawRoundRect(19f, 10.5f, 21f, 16f, 1f, 1f, f)
                    c.drawRoundRect(8.5f, 17f, 10.5f, 21f, 1f, 1f, f)
                    c.drawRoundRect(13.5f, 17f, 15.5f, 21f, 1f, 1f, f)
                    s.strokeWidth = 1.2f
                    c.drawLine(8f, 3.8f, 9.4f, 6f, s)
                    c.drawLine(16f, 3.8f, 14.6f, 6f, s)
                    f.color = 0xFF1C1C1E.toInt()
                    c.drawCircle(9.6f, 8.6f, 0.9f, f)
                    c.drawCircle(14.4f, 8.6f, 0.9f, f)
                }
            }
        }
    }

    // ---------- интерфейс ----------

    private fun row(k: Int, title: String, f: () -> Unit) = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = 74.dp()
        setPadding(18.dp(), 10.dp(), 17.dp(), 10.dp())
        addView(Ico(k), LinearLayout.LayoutParams(32.dp(), 32.dp()))
        addView(TextView(context).apply {
            text = title
            textSize = 19f
            setTextColor(Color.WHITE)
            setPadding(19.dp(), 0, 12.dp(), 0)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(Chev(), LinearLayout.LayoutParams(11.dp(), 18.dp()))
        background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), ColorDrawable(0x1AFFFFFF))
            addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        }
        setOnClickListener { f() }
    }

    private var built = ""

    override fun onResume() {
        super.onResume()
        if (Tr.want(this) != built) { Tr.reload(this); recreate() }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Tr.init(this)
        built = Tr.code
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14.dp(), 0, 14.dp(), 24.dp())
        }

        col.addView(TextView(this).apply {
            text = tr("Настройки")
            textSize = 36f
            setTextColor(Color.WHITE)
            setPadding(17.dp(), 12.dp(), 0, 14.dp())
        }, LinearLayout.LayoutParams(-1, -2))

        // поиск
        val et = EditText(this).apply {
            hint = tr("Поиск настроек")
            setHintTextColor(0xFF8A8A8E.toInt())
            setTextColor(Color.WHITE)
            textSize = 18f
            background = null
            setSingleLine()
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(0, 0, 16.dp(), 0)
        }
        col.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20.dp(), 0, 0, 0)
            background = GradientDrawable().apply { setColor(0xFF1F1F21.toInt()); cornerRadius = 25.dp().toFloat() }
            addView(Lens(), LinearLayout.LayoutParams(22.dp(), 22.dp()))
            addView(et, LinearLayout.LayoutParams(0, -1, 1f).apply { leftMargin = 12.dp() })
        }, LinearLayout.LayoutParams(-1, 50.dp()).apply { bottomMargin = 22.dp() })

        val titles = listOf(
            tr("Внешний вид и персонализация"), tr("Меню приложений и Док-бар"), tr("Анимации"), tr("Умные функции и виджеты"),
            tr("Конфиденциальность и безопасность"), tr("Система и резервное копирование"),
            tr("О лаунчере"), tr("Язык"), tr("О телефоне"), tr("Иконки"), tr("Экран блокировки")
        )
        val acts = listOf<() -> Unit>(
            { startActivity(Intent(this, Per::class.java)) }, { startActivity(Intent(this, Dck::class.java)) }, { startActivity(Intent(this, Ani::class.java)) }, { startActivity(Intent(this, Smt::class.java)) },
            { startActivity(Intent(this, Sec::class.java)) }, { startActivity(Intent(this, Bak::class.java)) },
            { about() }, { startActivity(Intent(this, Lng::class.java)) }, { startActivity(Intent(this, Pho::class.java)) },
            { startActivity(Intent(this, Icn::class.java)) }, { startActivity(Intent(this, Lck::class.java)) }
        )
        val groups = listOf(listOf(0, 1, 9, 2, 3, 10), listOf(4, 5), listOf(6, 7, 8))

        groups.forEachIndexed { gi, rng ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply { setColor(0xFF1F1F21.toInt()); cornerRadius = 28.dp().toFloat() }
                clipToOutline = true
            }
            for (i in rng) {
                val r = row(i, titles[i], acts[i])
                card.addView(r, LinearLayout.LayoutParams(-1, -2))
                items.add(Triple(r, titles[i], card))
            }
            cards.add(card)
            col.addView(card, LinearLayout.LayoutParams(-1, -2).apply { if (gi > 0) topMargin = 14.dp() })
        }

        et.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim().orEmpty()
                for ((v, t, _) in items) v.visibility = if (q.isEmpty() || t.contains(q, true)) View.VISIBLE else View.GONE
                for (c in cards) {
                    var any = false
                    for (i in 0 until c.childCount) if (c.getChildAt(i).visibility == View.VISIBLE) any = true
                    c.visibility = if (any) View.VISIBLE else View.GONE
                }
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })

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
