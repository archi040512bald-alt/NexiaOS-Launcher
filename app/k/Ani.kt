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
import android.widget.TextView
import android.widget.Switch

@Suppress("DEPRECATION")
class Ani : Activity() {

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

    // выбор из вариантов: строки с галочкой у выбранного
    private fun choice(key: String, def: Int, items: List<Pair<String, String>>): LinearLayout {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val checks = ArrayList<TextView>()
        items.forEachIndexed { i, (title, sub) ->
            val ck = TextView(this).apply {
                text = "✓"
                textSize = 20f
                setTextColor(0xFF2F80FF.toInt())
                visibility = if (sp.getInt(key, def) == i) View.VISIBLE else View.INVISIBLE
            }
            checks += ck
            if (i > 0) box.addView(View(this).apply { setBackgroundColor(0xFF2C2C2E.toInt()) },
                LinearLayout.LayoutParams(-1, 1).apply { leftMargin = 22.dp() })
            box.addView(LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(22.dp(), 14.dp(), 22.dp(), 14.dp())
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(TextView(context).apply {
                        text = title
                        textSize = 18f
                        setTextColor(Color.WHITE)
                    })
                    addView(TextView(context).apply {
                        text = sub
                        textSize = 14f
                        setTextColor(0xFF8E8E93.toInt())
                        setPadding(0, 2.dp(), 0, 0)
                    })
                }, LinearLayout.LayoutParams(0, -2, 1f))
                addView(ck, LinearLayout.LayoutParams(-2, -2))
                setOnClickListener {
                    sp.edit().putInt(key, i).apply()
                    checks.forEachIndexed { j, c -> c.visibility = if (j == i) View.VISIBLE else View.INVISIBLE }
                }
            }, LinearLayout.LayoutParams(-1, -2))
        }
        return box
    }

    private fun cardBg() = GradientDrawable().apply {
        setColor(0xFF1F1F21.toInt())
        cornerRadius = 28.dp().toFloat()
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
            text = tr("Анимации")
            textSize = 36f
            setTextColor(Color.WHITE)
            setPadding(17.dp(), 12.dp(), 0, 14.dp())
        }, LinearLayout.LayoutParams(-1, -2))

        col.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg()
            clipToOutline = true
            addView(slider(tr("Пауза перед запуском"), "ap", 0, 500, 60, 10) { "$it ${tr("мс")}" })
            addView(slider(tr("Скругление углов"), "ar", 0, 200, 100, 10) { "$it%" })
            addView(slider(tr("Скорость анимации"), "as", 50, 200, 100, 5) { "$it%" })
            addView(toggle(tr("Размытие фона"), "ab", true))
        }, LinearLayout.LayoutParams(-1, -2))

        // вид карточки, в которую превращается иконка при запуске
        col.addView(TextView(this).apply {
            text = tr("Карточка запуска")
            textSize = 15f
            setTextColor(0xFF8E8E93.toInt())
            setPadding(22.dp(), 24.dp(), 0, 8.dp())
        }, LinearLayout.LayoutParams(-1, -2))
        col.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg()
            clipToOutline = true
            addView(choice("acs", 0, listOf(
                tr("Цвет иконки + логотип") to tr("Карточка основного цвета иконки"),
                tr("Белая + логотип") to tr("Белая карточка с иконкой по центру"),
                tr("Белая без логотипа") to tr("Иконка растворяется в белой карточке"),
                tr("Растягивание иконки") to tr("Сама иконка растягивается на весь экран")
            )))
        }, LinearLayout.LayoutParams(-1, -2))

        col.addView(TextView(this).apply {
            text = tr("Сбросить по умолчанию")
            textSize = 18f
            setTextColor(0xFF4A86FF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 22.dp(), 0, 22.dp())
            background = cardBg()
            setOnClickListener {
                sp.edit().remove("ap").remove("ar").remove("as").remove("ab").remove("acs").apply()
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
    }
}
