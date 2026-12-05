package x

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Switch
import android.widget.TextView

@Suppress("DEPRECATION")
class Hid : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }

    private class Ap(val label: String, val icon: Drawable, val pkg: String)

    private val hid = HashSet<String>()
    private var rows = listOf<Ap>()

    private fun rowView() = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = 66.dp()
        setPadding(16.dp(), 9.dp(), 16.dp(), 9.dp())
        background = RippleDrawable(ColorStateList.valueOf(0x1AFFFFFF), null, ColorDrawable(Color.WHITE))
        addView(ImageView(context), LinearLayout.LayoutParams(42.dp(), 42.dp()))
        addView(TextView(context).apply {
            textSize = 18f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(Color.WHITE)
            setPadding(16.dp(), 0, 10.dp(), 0)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(Switch(context).apply {
            isClickable = false
            isFocusable = false
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFF2593B4.toInt(), 0xFF3A3A3C.toInt())
            )
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
        }, LinearLayout.LayoutParams(-2, -2))
    }

    private val ad = object : BaseAdapter() {
        override fun getCount() = rows.size
        override fun getItem(i: Int): Any = rows[i]
        override fun getItemId(i: Int) = i.toLong()

        override fun getView(i: Int, cv: View?, p: ViewGroup?): View {
            val r = rows[i]
            val v = (cv as? LinearLayout) ?: rowView()
            (v.getChildAt(0) as ImageView).setImageDrawable(r.icon)
            (v.getChildAt(1) as TextView).text = r.label
            val sw = v.getChildAt(2) as Switch
            sw.isChecked = r.pkg in hid
            v.setOnClickListener {
                val on = !sw.isChecked
                sw.isChecked = on
                if (on) hid.add(r.pkg) else hid.remove(r.pkg)
                sp.edit().putStringSet("h", HashSet(hid)).apply()
            }
            return v
        }
    }

    private fun load() {
        Thread {
            val pm = packageManager
            val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = pm.queryIntentActivities(q, 0)
                .filter { it.activityInfo.packageName != packageName }
                .map { Ap(it.loadLabel(pm).toString(), it.loadIcon(pm), it.activityInfo.packageName) }
                .distinctBy { it.pkg }
                .sortedBy { it.label.lowercase() }
            runOnUiThread {
                rows = list
                ad.notifyDataSetChanged()
            }
        }.start()
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(0, R.anim.c_out)
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        hid.addAll(sp.getStringSet("h", emptySet())!!)

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14.dp(), 0, 14.dp(), 14.dp())
        }

        col.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(BackBtn(context).apply { setOnClickListener { finish() } }, LinearLayout.LayoutParams(46.dp(), 46.dp()))
            addView(TextView(context).apply {
                text = "Скрыть приложения"
                textSize = 25f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 16.dp() })
        }, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = 14.dp()
            leftMargin = 4.dp()
        })

        col.addView(TextView(this).apply {
            text = "Скрытые приложения не показываются на рабочем столе и в меню. Вернуть их можно здесь же."
            textSize = 15f
            setTextColor(0xFF8E8E93.toInt())
            setPadding(6.dp(), 0, 6.dp(), 0)
        }, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = 14.dp()
            bottomMargin = 16.dp()
        })

        val lv = ListView(this).apply {
            divider = null
            dividerHeight = 0
            setSelector(ColorDrawable(Color.TRANSPARENT))
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            adapter = ad
        }
        col.addView(FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(0xFF1F1F21.toInt())
                cornerRadius = 28.dp().toFloat()
            }
            clipToOutline = true
            addView(lv, FrameLayout.LayoutParams(-1, -1))
        }, LinearLayout.LayoutParams(-1, 0, 1f))

        col.setOnApplyWindowInsetsListener { v, i ->
            v.setPadding(14.dp(), i.systemWindowInsetTop, 14.dp(), i.systemWindowInsetBottom + 14.dp())
            i
        }
        setContentView(col)
        load()
    }
}
