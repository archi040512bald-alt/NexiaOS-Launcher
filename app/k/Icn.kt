package x

import android.app.Activity
import android.app.AlertDialog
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

@Suppress("DEPRECATION")
class Icn : Activity() {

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

    private fun choice(title: String, value: String, click: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(22.dp(), 18.dp(), 22.dp(), 18.dp())
            addView(TextView(context).apply {
                text = title
                textSize = 19f
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(TextView(context).apply {
                text = value
                textSize = 17f
                setTextColor(0xFF8E8E93.toInt())
            }, LinearLayout.LayoutParams(-2, -2))
            setOnClickListener { click() }
        }

    private fun pickShape() {
        AlertDialog.Builder(this)
            .setTitle(tr("Форма иконок"))
            .setItems(Shp.SHAPES.map { tr(it) }.toTypedArray()) { _, w ->
                sp.edit().putInt("ish", w).apply()
                recreate()
            }.show()
    }

    private fun pickPack() {
        val list = Shp.packs(packageManager)
        val names = (listOf(tr("Нет")) + list.map { it.second }).toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(tr("Пак иконок"))
            .setItems(names) { _, w ->
                sp.edit().putString("ipk", if (w == 0) "" else list[w - 1].first).apply()
                recreate()
            }.show()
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
            text = tr("Иконки")
            textSize = 36f
            setTextColor(Color.WHITE)
            setPadding(17.dp(), 12.dp(), 0, 14.dp())
        }, LinearLayout.LayoutParams(-1, -2))

        col.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg()
            clipToOutline = true
            addView(choice(tr("Форма иконок"), tr(Shp.SHAPES[sp.getInt("ish", 0).coerceIn(0, Shp.SHAPES.size - 1)])) { pickShape() })
            addView(choice(
                tr("Пак иконок"),
                Shp.packs(packageManager).firstOrNull { it.first == sp.getString("ipk", "") }?.second ?: tr("Нет")
            ) { pickPack() })
            addView(slider(tr("Размер иконок"), "is", 40, 72, 52, 2) { "$it dp" })
            addView(toggle(tr("Подписи под иконками"), "tl", true))
            addView(slider(tr("Размер подписей"), "ts", 9, 14, 11, 1) { "$it sp" })
        }, LinearLayout.LayoutParams(-1, -2))

        col.addView(TextView(this).apply {
            text = tr("Сбросить по умолчанию")
            textSize = 18f
            setTextColor(0xFF4A86FF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 22.dp(), 0, 22.dp())
            background = cardBg()
            setOnClickListener {
                sp.edit().remove("is").remove("ts").remove("tl").remove("ish").remove("ipk").apply()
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
