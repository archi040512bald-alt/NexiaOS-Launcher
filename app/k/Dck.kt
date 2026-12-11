package x

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

// «Меню приложений и Док-бар»: меню приложений, док, жидкое стекло и живое превью дока
@Suppress("DEPRECATION")
class Dck : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }

    private lateinit var pvDock: LinearLayout
    private lateinit var glassBox: LinearLayout

    // ---------- превью ----------

    // «обои» превью: синий градиент с волнами, чтобы было видно прозрачность стекла
    inner class Wp : View(this@Dck) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            p.shader = LinearGradient(0f, 0f, w, h, intArrayOf(0xFF8EC9FF.toInt(), 0xFF1E5FD8.toInt(), 0xFF0A2A6B.toInt()),
                null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
            p.shader = null
            val cols = intArrayOf(0x55BFE3FF, 0x443D8BFF, 0x66FFFFFF, 0x55123E9E)
            for (i in 0 until 4) {
                p.color = cols[i]
                c.drawCircle(w * (.15f + .28f * i), h * (if (i % 2 == 0) .78f else .95f), h * (.32f + .06f * i), p)
            }
        }
    }

    private fun icons(): List<Drawable> {
        val pk = (sp.getString("dock", "") ?: "").split(",").filter { it.isNotEmpty() }
        val got = pk.mapNotNull { try { packageManager.getApplicationIcon(it) } catch (e: Exception) { null } }.take(4)
        if (got.isNotEmpty()) return got
        return listOf(0xFF34C759, 0xFF2F80FF, 0xFFFF9500, 0xFFAF52DE).map { c ->
            GradientDrawable().apply { cornerRadius = 13.dp().toFloat(); setColor(c.toInt()) }
        }
    }

    private fun refresh() {
        pvDock.background = Glass.dock(sp, resources.displayMetrics.density)
        val on = sp.getInt("dk", 1) == 1
        pvDock.animate().alpha(if (on) 1f else 0f).translationY(if (on) 0f else 16.dp().toFloat()).setDuration(200).start()
        val lg = sp.getInt("lg", 1) == 1
        glassBox.alpha = if (lg && on) 1f else .4f
        for (i in 0 until glassBox.childCount) setEnabledAll(glassBox.getChildAt(i), lg && on)
    }

    private fun setEnabledAll(v: View, on: Boolean) {
        v.isEnabled = on
        if (v is LinearLayout) for (i in 0 until v.childCount) setEnabledAll(v.getChildAt(i), on)
    }

    // ---------- элементы ----------

    private fun slider(title: String, key: String, def: Int): LinearLayout {
        val cur = sp.getInt(key, def)
        val vt = TextView(this).apply { text = "$cur%"; textSize = 17f; setTextColor(0xFF8E8E93.toInt()) }
        val bar = SeekBar(this).apply {
            max = 100
            progress = cur
            progressTintList = ColorStateList.valueOf(0xFF2F80FF.toInt())
            progressBackgroundTintList = ColorStateList.valueOf(0xFF3A3A3C.toInt())
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    vt.text = "$p%"
                    sp.edit().putInt(key, p).apply()
                    pvDock.background = Glass.dock(sp, resources.displayMetrics.density)
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22.dp(), 16.dp(), 22.dp(), 10.dp())
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(TextView(context).apply { text = title; textSize = 19f; setTextColor(Color.WHITE) },
                    LinearLayout.LayoutParams(0, -2, 1f))
                addView(vt, LinearLayout.LayoutParams(-2, -2))
            }, LinearLayout.LayoutParams(-1, -2))
            addView(bar, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8.dp() })
        }
    }

    private fun toggle(title: String, sub: String?, key: String, def: Boolean): LinearLayout {
        val sw = Switch(this).apply {
            isChecked = sp.getInt(key, if (def) 1 else 0) == 1
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFF2F80FF.toInt(), 0xFF3A3A3C.toInt())
            )
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            setOnCheckedChangeListener { _, on ->
                sp.edit().putInt(key, if (on) 1 else 0).apply()
                refresh()
            }
        }
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(22.dp(), 16.dp(), 22.dp(), 16.dp())
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply { text = title; textSize = 19f; setTextColor(Color.WHITE) })
                if (sub != null) addView(TextView(context).apply {
                    text = sub; textSize = 14f; setTextColor(0xFF8E8E93.toInt()); setPadding(0, 2.dp(), 12.dp(), 0)
                })
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(sw, LinearLayout.LayoutParams(-2, -2))
        }
    }

    private fun line() = View(this).apply { setBackgroundColor(0xFF2C2C2E.toInt()) }
    private fun lineLp() = LinearLayout.LayoutParams(-1, 1).apply { leftMargin = 22.dp() }

    private fun cardBg() = GradientDrawable().apply { setColor(0xFF1F1F21.toInt()); cornerRadius = 28.dp().toFloat() }

    private fun card(vararg v: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBg()
        clipToOutline = true
        v.forEachIndexed { i, x ->
            if (i > 0) addView(line(), lineLp())
            addView(x, LinearLayout.LayoutParams(-1, -2))
        }
    }

    private fun header(t: String) = TextView(this).apply {
        text = t; textSize = 15f; setTextColor(0xFF8E8E93.toInt()); setPadding(22.dp(), 24.dp(), 0, 8.dp())
    }

    // ---------- экран ----------

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Tr.init(this)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14.dp(), 0, 14.dp(), 24.dp())
        }
        col.addView(TextView(this).apply {
            text = tr("Меню приложений и Док-бар")
            textSize = 32f
            setTextColor(Color.WHITE)
            setPadding(17.dp(), 12.dp(), 0, 14.dp())
        }, LinearLayout.LayoutParams(-1, -2))

        col.addView(card(toggle(tr("Меню приложений"), tr("Свайп вверх на рабочем столе открывает все приложения"), "am", false)),
            LinearLayout.LayoutParams(-1, -2))

        // живое превью дока
        col.addView(header(tr("Док-бар")), LinearLayout.LayoutParams(-1, -2))
        pvDock = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(6.dp(), 12.dp(), 6.dp(), 12.dp())
            icons().forEach { ic ->
                addView(FrameLayout(context).apply {
                    addView(ImageView(context).apply { setImageDrawable(ic) }, FrameLayout.LayoutParams(50.dp(), 50.dp(), Gravity.CENTER))
                }, LinearLayout.LayoutParams(0, 52.dp(), 1f))
            }
        }
        col.addView(FrameLayout(this).apply {
            background = cardBg()
            clipToOutline = true
            addView(Wp(), FrameLayout.LayoutParams(-1, -1))
            addView(TextView(context).apply {
                text = tr("Превью")
                textSize = 13f
                setTextColor(0xCCFFFFFF.toInt())
                setPadding(18.dp(), 14.dp(), 0, 0)
            }, FrameLayout.LayoutParams(-2, -2))
            addView(pvDock, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { setMargins(14.dp(), 0, 14.dp(), 16.dp()) })
        }, LinearLayout.LayoutParams(-1, 200.dp()).apply { bottomMargin = 14.dp() })

        col.addView(card(
            toggle(tr("Док-бар"), null, "dk", true),
            toggle(tr("Жидкое стекло"), null, "lg", true)
        ), LinearLayout.LayoutParams(-1, -2))

        glassBox = card(
            slider(tr("Отражение"), "gr", 60),
            slider(tr("Сила"), "gs", 50),
            slider(tr("Прозрачность"), "ga", 70),
            slider(tr("Обводка"), "gb", 40)
        )
        col.addView(header(tr("Жидкое стекло")), LinearLayout.LayoutParams(-1, -2))
        col.addView(glassBox, LinearLayout.LayoutParams(-1, -2))

        col.addView(TextView(this).apply {
            text = tr("Сбросить по умолчанию")
            textSize = 18f
            setTextColor(0xFF4A86FF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 22.dp(), 0, 22.dp())
            background = cardBg()
            setOnClickListener {
                sp.edit().remove("am").remove("dk").remove("lg").remove("gr").remove("gs").remove("ga").remove("gb").apply()
                recreate()
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14.dp() })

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
        refresh()
    }
}
