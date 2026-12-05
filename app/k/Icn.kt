package x

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

@Suppress("DEPRECATION")
class Icn : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }

    // ---------- форма: плитка с анимацией «перетекания» ----------

    inner class ShapeView(val tile: Boolean) : View(this@Icn) {
        var r = FloatArray(4) { .22f }
        var sel = 0f
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var an: ValueAnimator? = null

        fun morph(to: FloatArray) {
            val from = r.copyOf()
            an?.cancel()
            an = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 460
                interpolator = OvershootInterpolator(1.5f)
                addUpdateListener {
                    val k = it.animatedValue as Float
                    for (i in 0..3) r[i] = (from[i] + (to[i] - from[i]) * k).coerceIn(0f, .5f)
                    invalidate()
                }
                start()
            }
        }

        fun select(on: Boolean) {
            ValueAnimator.ofFloat(sel, if (on) 1f else 0f).apply {
                duration = 240
                addUpdateListener { sel = it.animatedValue as Float; invalidate() }
                start()
            }
            val z = if (on) 1.12f else 1f
            animate().scaleX(z).scaleY(z).setDuration(280).setInterpolator(OvershootInterpolator(2f)).start()
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val m = w * .06f
            val sz = w - 2 * m
            c.save()
            c.translate(m, m)
            if (tile) {
                p.shader = null
                p.color = ArgbEvaluator().evaluate(sel, 0xFF3A3A3C.toInt(), 0xFF2F80FF.toInt()) as Int
            } else {
                p.shader = LinearGradient(0f, 0f, sz, sz, 0xFF5B7BFF.toInt(), 0xFF9B5CF6.toInt(), Shader.TileMode.CLAMP)
            }
            c.drawPath(Ik.path(sz, r), p)
            if (!tile) {
                p.shader = null
                p.color = Color.WHITE
                val cx = sz / 2
                val R = sz * .26f
                val k = sz * .06f
                c.drawPath(Path().apply {
                    moveTo(cx, cx - R)
                    quadTo(cx + k, cx - k, cx + R, cx)
                    quadTo(cx + k, cx + k, cx, cx + R)
                    quadTo(cx - k, cx + k, cx - R, cx)
                    quadTo(cx - k, cx - k, cx, cx - R)
                    close()
                }, p)
            }
            c.restore()
        }
    }

    // ---------- элементы ----------

    private fun hdr(t: String) = TextView(this).apply {
        text = t
        textSize = 14f
        setTextColor(0xFF8E8E93.toInt())
        setPadding(17.dp(), 20.dp(), 0, 8.dp())
    }

    private fun cardBg() = GradientDrawable().apply {
        setColor(0xFF1F1F21.toInt())
        cornerRadius = 28.dp().toFloat()
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBg()
        clipToOutline = true
    }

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

    // ---------- экран ----------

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

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14.dp(), 0, 14.dp(), 24.dp())
        }

        col.addView(TextView(this).apply {
            text = L.t("Иконки")
            textSize = 36f
            setTextColor(Color.WHITE)
            setPadding(17.dp(), 12.dp(), 0, 6.dp())
        }, LinearLayout.LayoutParams(-1, -2))

        // --- форма ---
        col.addView(hdr(L.t("Форма иконок")))
        var cur = sp.getInt("sh", 0).coerceIn(0, Ik.SHAPES.size - 1)
        val preview = ShapeView(false).apply { r = Ik.SHAPES[cur].second.copyOf() }
        val tiles = ArrayList<ShapeView>()
        val row = LinearLayout(this).apply { setPadding(10.dp(), 4.dp(), 10.dp(), 18.dp()) }
        for (i in Ik.SHAPES.indices) {
            val tv = ShapeView(true).apply {
                r = Ik.SHAPES[i].second.copyOf()
                sel = if (i == cur) 1f else 0f
                if (i == cur) { scaleX = 1.12f; scaleY = 1.12f }
            }
            tiles.add(tv)
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(8.dp(), 6.dp(), 8.dp(), 0)
                addView(tv, LinearLayout.LayoutParams(58.dp(), 58.dp()))
                addView(TextView(context).apply {
                    text = L.t(Ik.SHAPES[i].first)
                    textSize = 12f
                    setTextColor(0xFFB0B0B5.toInt())
                    gravity = Gravity.CENTER
                    setPadding(0, 8.dp(), 0, 0)
                }, LinearLayout.LayoutParams(-2, -2))
            }
            item.setOnClickListener {
                if (cur != i) {
                    tiles[cur].select(false)
                    cur = i
                    tiles[i].select(true)
                    preview.morph(Ik.SHAPES[i].second)
                    sp.edit().putInt("sh", i).apply()
                }
            }
            row.addView(item)
        }
        col.addView(card().apply {
            addView(preview, LinearLayout.LayoutParams(104.dp(), 104.dp()).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = 22.dp()
                bottomMargin = 10.dp()
            })
            addView(HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                addView(row)
            }, LinearLayout.LayoutParams(-1, -2))
        }, LinearLayout.LayoutParams(-1, -2))

        // --- наборы иконок ---
        col.addView(hdr(L.t("Набор иконок")))
        var pk = sp.getString("pk", "") ?: ""
        val checks = ArrayList<Pair<String, TextView>>()
        fun refreshChecks() { for ((k, ck) in checks) ck.visibility = if (k == pk) View.VISIBLE else View.INVISIBLE }
        fun packRow(icon: Drawable?, title: String, key: String): LinearLayout {
            val ck = TextView(this).apply {
                text = "✓"
                textSize = 22f
                setTextColor(0xFF2F80FF.toInt())
            }
            checks.add(key to ck)
            return LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(20.dp(), 12.dp(), 22.dp(), 12.dp())
                addView(ImageView(context).apply {
                    if (icon != null) {
                        setImageDrawable(icon)
                    } else {
                        background = GradientDrawable().apply { setColor(0xFF3A3A3C.toInt()); cornerRadius = 10.dp().toFloat() }
                    }
                }, LinearLayout.LayoutParams(40.dp(), 40.dp()))
                addView(TextView(context).apply {
                    text = title
                    textSize = 19f
                    setTextColor(Color.WHITE)
                    setPadding(16.dp(), 0, 8.dp(), 0)
                }, LinearLayout.LayoutParams(0, -2, 1f))
                addView(ck, LinearLayout.LayoutParams(-2, -2))
                setOnClickListener {
                    pk = key
                    sp.edit().putString("pk", key).apply()
                    refreshChecks()
                }
            }
        }
        val pm = packageManager
        val found = Ik.ACTS.flatMap { pm.queryIntentActivities(Intent(it), 0) }
            .distinctBy { it.activityInfo.packageName }
        col.addView(card().apply {
            addView(packRow(null, L.t("Без набора"), ""))
            for (ri in found) {
                addView(packRow(ri.loadIcon(pm), ri.loadLabel(pm).toString(), ri.activityInfo.packageName))
            }
            if (found.isEmpty()) {
                addView(TextView(context).apply {
                    text = L.t("Наборы не найдены. Установите набор иконок (Nova, ADW, Apex, Go) из Google Play, он появится здесь.")
                    textSize = 15f
                    setTextColor(0xFF8E8E93.toInt())
                    setPadding(22.dp(), 4.dp(), 22.dp(), 18.dp())
                })
            }
        }, LinearLayout.LayoutParams(-1, -2))
        refreshChecks()

        // --- размеры ---
        col.addView(hdr(L.t("Размер и подписи")))
        col.addView(card().apply {
            addView(slider(L.t("Размер иконок"), "is", 40, 72, 52, 2) { "$it dp" })
            addView(toggle(L.t("Подписи под иконками"), "tl", true))
            addView(slider(L.t("Размер подписей"), "ts", 9, 14, 11, 1) { "$it sp" })
        }, LinearLayout.LayoutParams(-1, -2))

        col.addView(TextView(this).apply {
            text = L.t("Сбросить по умолчанию")
            textSize = 18f
            setTextColor(0xFF4A86FF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 22.dp(), 0, 22.dp())
            background = cardBg()
            setOnClickListener {
                sp.edit().remove("is").remove("ts").remove("tl").remove("sh").remove("pk").apply()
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
