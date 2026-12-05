package x

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ResolveInfo
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

@Suppress("DEPRECATION")
class Dok : Activity() {

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }

    private class Item(val label: String, val pkg: String, val ri: ResolveInfo?)

    private fun hdr(t: String): TextView = TextView(this).apply {
        text = t
        textSize = 14f
        setTextColor(0xFF8E8E93.toInt())
        setPadding(17.dp(), 20.dp(), 0, 8.dp())
    }

    private fun cardBg(): GradientDrawable = GradientDrawable().apply {
        setColor(0xFF1F1F21.toInt())
        cornerRadius = 28.dp().toFloat()
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBg()
        clipToOutline = true
    }

    private fun slider(
        title: String,
        key: String,
        lo: Int,
        hi: Int,
        def: Int,
        step: Int,
        fmt: (Int) -> String
    ): LinearLayout {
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

    // Выбор приложения для слота дока
    private fun choose(slot: Int, done: (String) -> Unit) {
        val pm = packageManager
        val list = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            0
        )
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { Item(it.loadLabel(pm).toString(), it.activityInfo.packageName, it) }
            .sortedBy { it.label.lowercase() }

        val items = listOf(Item(L.t("— Пусто —"), "", null)) + list
        val ad = object : ArrayAdapter<Item>(this, 0, items) {
            override fun getView(pos: Int, v: View?, p: ViewGroup): View {
                val x = items[pos]
                return LinearLayout(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(20.dp(), 10.dp(), 20.dp(), 10.dp())
                    addView(
                        ImageView(context).apply { setImageDrawable(x.ri?.loadIcon(pm)) },
                        LinearLayout.LayoutParams(36.dp(), 36.dp())
                    )
                    addView(TextView(context).apply {
                        text = x.label
                        textSize = 17f
                        setTextColor(Color.WHITE)
                        setPadding(16.dp(), 0, 0, 0)
                    })
                }
            }
        }
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("${L.t("Слот")} ${slot + 1}")
            .setAdapter(ad) { _, w -> done(items[w].pkg) }
            .show()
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

        val pm = packageManager
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14.dp(), 0, 14.dp(), 24.dp())
        }

        col.addView(TextView(this).apply {
            text = L.t("Док-бар")
            textSize = 36f
            setTextColor(Color.WHITE)
            setPadding(17.dp(), 12.dp(), 0, 6.dp())
        }, LinearLayout.LayoutParams(-1, -2))

        col.addView(hdr(L.t("Внешний вид")))
        col.addView(card().apply {
            addView(toggle(L.t("Показывать док-бар"), "dn", true))
            addView(slider(L.t("Подложка"), "dt", 0, 100, 22, 5) { "$it%" })
        }, LinearLayout.LayoutParams(-1, -2))

        // --- Слоты ---
        col.addView(hdr(L.t("Приложения в доке")))
        val slots: MutableList<String> = Ik.dock(sp, pm).toMutableList()
        val icons = ArrayList<ImageView>()
        val names = ArrayList<TextView>()

        fun show(i: Int) {
            val pk: String = slots.getOrElse(i) { "" }
            var label = L.t("Пусто")
            var icon: Drawable? = null
            if (pk.isNotEmpty()) {
                try {
                    val appInfo = pm.getApplicationInfo(pk, 0)
                    label = appInfo.loadLabel(pm).toString()
                    icon = pm.getApplicationIcon(appInfo)
                } catch (_: Exception) {
                    label = pk
                }
            }
            names[i].text = label
            icons[i].setImageDrawable(icon)
            icons[i].background = if (icon == null) GradientDrawable().apply {
                setColor(0xFF3A3A3C.toInt())
                cornerRadius = 10.dp().toFloat()
            } else null
        }

        col.addView(card().apply {
            for (i in 0..3) {
                val img = ImageView(context)
                val nm = TextView(context).apply {
                    textSize = 19f
                    setTextColor(Color.WHITE)
                }
                icons.add(img)
                names.add(nm)
                addView(LinearLayout(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(20.dp(), 12.dp(), 22.dp(), 12.dp())
                    addView(img, LinearLayout.LayoutParams(40.dp(), 40.dp()))
                    addView(LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(16.dp(), 0, 8.dp(), 0)
                        addView(TextView(context).apply {
                            text = "${L.t("Слот")} ${i + 1}"
                            textSize = 13f
                            setTextColor(0xFF8E8E93.toInt())
                        })
                        addView(nm)
                    }, LinearLayout.LayoutParams(0, -2, 1f))
                    addView(TextView(context).apply {
                        text = "›"
                        textSize = 28f
                        setTextColor(0xFF8E8E93.toInt())
                    })
                    setOnClickListener {
                        choose(i) { pk ->
                            if (i < slots.size) {
                                slots[i] = pk
                                sp.edit().putString("dk", slots.joinToString(",")).apply()
                                show(i)
                            }
                        }
                    }
                }, LinearLayout.LayoutParams(-1, -2))
                show(i)
            }
        }, LinearLayout.LayoutParams(-1, -2))

        col.addView(TextView(this).apply {
text = L.t("Сбросить по умолчанию")
textSize = 18f
setTextColor(0xFF4A86FF.toInt())
gravity = Gravity.CENTER
setPadding(0, 22.dp(), 0, 22.dp())
background = cardBg()
setOnClickListener {
sp.edit().remove("dn").remove("dt").remove("dk").apply()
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
