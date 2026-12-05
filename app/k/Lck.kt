package x

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

// Экран блокировки: тумблер и (когда включено) карточка «Настройки»
@Suppress("DEPRECATION")
class Lck : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }

    private fun cardBg() = GradientDrawable().apply {
        setColor(0xFF1F1F21.toInt())
        cornerRadius = 28.dp().toFloat()
    }

    inner class Chev : View(this@Lck) {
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

    private val upd = ArrayList<() -> Unit>()

    override fun onResume() {
        super.onResume()
        upd.forEach { it() }
        Lks.sync(this)
    }

    // строка с разрешением: заголовок, пояснение, статус «Включено / Выключено»
    private fun permRow(title: String, sub: String, ok: () -> Boolean, open: () -> Unit): LinearLayout {
        val st = TextView(this).apply { textSize = 15f }
        upd.add {
            val on = ok()
            st.text = tr(if (on) "Включено" else "Выключено")
            st.setTextColor(if (on) 0xFF4CD08B.toInt() else 0xFF8E8E93.toInt())
        }
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = 74.dp()
            setPadding(22.dp(), 12.dp(), 20.dp(), 12.dp())
            background = cardBg()
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    text = title
                    textSize = 19f
                    setTextColor(Color.WHITE)
                })
                addView(TextView(context).apply {
                    text = sub
                    textSize = 13f
                    setTextColor(0xFF8E8E93.toInt())
                })
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(st, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = 12.dp() })
            addView(Chev(), LinearLayout.LayoutParams(11.dp(), 18.dp()))
            setOnClickListener { open() }
        }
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
            setPadding(14.dp(), 0, 14.dp(), 24.dp())
        }

        col.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(BackBtn(context).apply { setOnClickListener { finish() } }, LinearLayout.LayoutParams(46.dp(), 46.dp()))
            addView(TextView(context).apply {
                text = tr("Экран блокировки")
                textSize = 25f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 16.dp() })
        }, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = 14.dp()
            bottomMargin = 22.dp()
            leftMargin = 4.dp()
        })

        // 1. тумблер
        val sw = Switch(this).apply {
            isChecked = sp.getInt("lk", 0) == 1
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFF2593B4.toInt(), 0xFF3A3A3C.toInt())
            )
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
        }
        col.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = 74.dp()
            setPadding(22.dp(), 10.dp(), 20.dp(), 10.dp())
            background = cardBg()
            addView(TextView(context).apply {
                text = tr("Включить экран блокировки")
                textSize = 19f
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(sw, LinearLayout.LayoutParams(-2, -2))
            setOnClickListener { sw.toggle() }
        }, LinearLayout.LayoutParams(-1, -2))

        // 2. «Настройки» — появляется снизу при включении
        val cfg = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = 74.dp()
            setPadding(22.dp(), 10.dp(), 20.dp(), 10.dp())
            background = cardBg()
            addView(TextView(context).apply {
                text = tr("Настройки")
                textSize = 19f
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(Chev(), LinearLayout.LayoutParams(11.dp(), 18.dp()))
            setOnClickListener { startActivity(Intent(this@Lck, Lcs::class.java)) }
        }
        val extra = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        extra.addView(permRow(
            tr("Поверх других окон"), tr("Нужно, чтобы запускать экран блокировки"),
            { Settings.canDrawOverlays(this) },
            { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        ), LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14.dp() })
        extra.addView(permRow(
            tr("Доступ к уведомлениям"), tr("Нужен для счётчика уведомлений и плеера"),
            { Nls.granted(this) },
            { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        ), LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14.dp() })
        extra.addView(cfg, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14.dp() })
        col.addView(extra, LinearLayout.LayoutParams(-1, -2))

        fun show(anim: Boolean) {
            extra.animate().cancel()
            extra.visibility = View.VISIBLE
            if (!anim) {
                extra.alpha = 1f
                extra.translationY = 0f
                return
            }
            extra.alpha = 0f
            extra.translationY = 70.dp().toFloat()
            extra.animate().alpha(1f).translationY(0f).setDuration(400)
                .setInterpolator(DecelerateInterpolator(1.8f)).start()
        }

        fun hide() {
            extra.animate().cancel()
            extra.animate().alpha(0f).translationY(40.dp().toFloat()).setDuration(220)
                .withEndAction { extra.visibility = View.GONE }.start()
        }

        if (sw.isChecked) show(false) else extra.visibility = View.GONE

        sw.setOnCheckedChangeListener { _, on ->
            sp.edit().putInt("lk", if (on) 1 else 0).apply()
            if (on) {
                if (!Settings.canDrawOverlays(this)) {
                    Toast.makeText(this, tr("Разрешите показ поверх других окон"), Toast.LENGTH_LONG).show()
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                }
                show(true)
            } else {
                hide()
            }
            Lks.sync(this)
        }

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
