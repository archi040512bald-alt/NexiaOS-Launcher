package x

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

@Suppress("DEPRECATION")
class Smt : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }

    private fun slider(title: String, key: String, lo: Int, hi: Int, def: Int, step: Int, fmt: (Int) -> String): LinearLayout {
        val cur = sp.getInt(key, def)
        val vt = TextView(this).apply {
            text = fmt(cur)
            textSize = 17f
            setTextColor(0xFF8E8E93.toInt())
        }
        val bar = SeekBar(this).apply {
            max = (hi - lo) / step
            progress = (cur - lo) / step
            progressTintList = ColorStateList.valueOf(0xFF2F80FF.toInt())
            progressBackgroundTintList = ColorStateList.valueOf(0xFF3A3A3C.toInt())
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    val v = lo + p * step
                    vt.text = fmt(v)
                    sp.edit().putInt(key, v).apply()
                }

                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22.dp(), 18.dp(), 22.dp(), 12.dp())
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(TextView(context).apply {
                    text = title
                    textSize = 19f
                    setTextColor(Color.WHITE)
                }, LinearLayout.LayoutParams(0, -2, 1f))
                addView(vt, LinearLayout.LayoutParams(-2, -2))
            }, LinearLayout.LayoutParams(-1, -2))
            addView(bar, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8.dp() })
        }
    }

    private fun toggle(title: String, key: String, def: Boolean): LinearLayout {
        val sw = Switch(this).apply {
            isChecked = sp.getInt(key, if (def) 1 else 0) == 1
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFF2F80FF.toInt(), 0xFF3A3A3C.toInt())
            )
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            setOnCheckedChangeListener { _, on -> sp.edit().putInt(key, if (on) 1 else 0).apply() }
        }
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(22.dp(), 18.dp(), 22.dp(), 18.dp())
            addView(TextView(context).apply {
                text = title
                textSize = 19f
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(sw, LinearLayout.LayoutParams(-2, -2))
        }
    }

    private fun cardBg() = GradientDrawable().apply {
        setColor(0xFF1F1F21.toInt())
        cornerRadius = 28.dp().toFloat()
    }

    private fun note(t: String) = TextView(this).apply {
        text = t
        textSize = 13f
        setTextColor(0xFF8E8E93.toInt())
        setPadding(22.dp(), 0, 22.dp(), 16.dp())
    }

    private fun action(t: String, color: Int, click: () -> Unit) = TextView(this).apply {
        text = t
        textSize = 18f
        setTextColor(color)
        setPadding(22.dp(), 18.dp(), 22.dp(), 18.dp())
        setOnClickListener { click() }
    }

    private fun card(vararg v: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBg()
        clipToOutline = true
        for (x in v) addView(x, LinearLayout.LayoutParams(-1, -2))
    }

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
            text = tr("Умные функции и виджеты")
            textSize = 30f
            setTextColor(Color.WHITE)
            setPadding(17.dp(), 12.dp(), 0, 14.dp())
        }, LinearLayout.LayoutParams(-1, -2))

        col.addView(card(
            toggle(tr("Предложения приложений"), "sg", true),
            toggle(tr("Учитывать время суток"), "sgt", true),
            slider(tr("Количество предложений"), "sgn", 3, 8, 4, 1) { "$it" }
        ), LinearLayout.LayoutParams(-1, -2))
        col.addView(note(tr("Лаунчер запоминает, какие приложения вы открываете, и показывает самые вероятные. Данные хранятся только на телефоне.")))

        col.addView(card(
            toggle(tr("Авто-папки по категориям"), "af", false)
        ), LinearLayout.LayoutParams(-1, -2))
        col.addView(note(tr("Приложения группируются в папки: общение, игры, музыка и видео, фото, карты, работа и другие.")))

        val n = Wdg.ids(this).size
        col.addView(card(
            TextView(this).apply {
                text = tr("Виджеты")
                textSize = 19f
                setTextColor(Color.WHITE)
                setPadding(22.dp(), 18.dp(), 22.dp(), 4.dp())
            },
            note(tr("Сведите пальцы на рабочем столе и нажмите «Виджеты».")),
            action(tr("Убрать все виджеты") + " ($n)", 0xFFFF453A.toInt()) {
                val k = Wdg.clear(this)
                Toast.makeText(this, "$k", Toast.LENGTH_SHORT).show()
                recreate()
            }
        ), LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14.dp() })

        col.addView(card(
            action(tr("Сбросить историю запусков"), 0xFF4A86FF.toInt()) {
                Sug.clear(this)
                Toast.makeText(this, "OK", Toast.LENGTH_SHORT).show()
            },
            action(tr("Сбросить по умолчанию"), 0xFF4A86FF.toInt()) {
                sp.edit().remove("sg").remove("sgt").remove("sgn").remove("af").apply()
                recreate()
            }
        ), LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14.dp() })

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
