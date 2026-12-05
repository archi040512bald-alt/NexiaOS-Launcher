package x

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

// круглая тёмная стеклянная кнопка «назад» (используется и в Hid)
class BackBtn(c: Context) : View(c) {
    override fun onDraw(cv: Canvas) {
        val d = resources.displayMetrics.density
        val w = width.toFloat()
        val h = height.toFloat()
        val r = w / 2f - 1.5f * d
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        p.style = Paint.Style.FILL
        p.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(0xFF3C3C3F.toInt(), 0xFF111112.toInt()), null, Shader.TileMode.CLAMP
        )
        cv.drawCircle(w / 2f, h / 2f, r, p)
        p.shader = RadialGradient(
            w * 0.3f, h * 0.25f, w * 0.38f,
            intArrayOf(0x66FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP
        )
        cv.drawCircle(w / 2f, h / 2f, r, p)

        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.5f * d
        p.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(0xCCFFFFFF.toInt(), 0x26FFFFFF, 0xA0FFFFFF.toInt()),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
        )
        cv.drawCircle(w / 2f, h / 2f, r, p)

        val s = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = 2.2f
        }
        cv.save()
        cv.translate(w * 0.27f, h * 0.27f)
        cv.scale(w * 0.46f / 24f, w * 0.46f / 24f)
        cv.drawLine(5f, 12f, 19f, 12f, s)
        cv.drawPath(Path().apply { moveTo(11f, 5f); lineTo(4.5f, 12f); lineTo(11f, 19f) }, s)
        cv.restore()
    }
}

@Suppress("DEPRECATION")
class Sec : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }

    inner class Chev : View(this@Sec) {
        override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(11.dp(), 18.dp())

        override fun onDraw(c: Canvas) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = 0xFF9A9AA0.toInt()
                strokeWidth = 2.4f * resources.displayMetrics.density
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val w = width.toFloat()
            val h = height.toFloat()
            c.drawPath(Path().apply { moveTo(w * 0.15f, h * 0.06f); lineTo(w * 0.9f, h * 0.5f); lineTo(w * 0.15f, h * 0.94f) }, p)
        }
    }

    private fun card(title: String, sub: String, right: View?, click: (() -> Unit)?): LinearLayout {
        val bg = GradientDrawable().apply {
            setColor(0xFF1F1F21.toInt())
            cornerRadius = 26.dp().toFloat()
        }
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(18.dp(), 18.dp(), 18.dp(), 18.dp())
            background = if (click != null) RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), bg, null) else bg
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    text = title
                    textSize = 20f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setTextColor(Color.WHITE)
                })
                addView(TextView(context).apply {
                    text = sub
                    textSize = 17f
                    setTextColor(0xFF8E8E93.toInt())
                    setPadding(0, 5.dp(), 0, 0)
                })
            }, LinearLayout.LayoutParams(0, -2, 1f))
            if (right != null) addView(right, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = 14.dp() })
            if (click != null) setOnClickListener { click() }
        }
    }

    // ---------- окно «Разрешения» ----------

    private fun perms() {
        val d = Dialog(this)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val req: Set<String> = try {
            packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions?.toSet() ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }

        val list = listOf(
            "Камера" to listOf("android.permission.CAMERA"),
            "Микрофон" to listOf("android.permission.RECORD_AUDIO"),
            "Контакты" to listOf("android.permission.READ_CONTACTS", "android.permission.WRITE_CONTACTS"),
            "Геопозиция" to listOf("android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION")
        )

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24.dp(), 26.dp(), 24.dp(), 20.dp())
            background = GradientDrawable().apply {
                setColor(0xFF1C1C1E.toInt())
                cornerRadius = 30.dp().toFloat()
                setStroke(1.dp(), 0x26FFFFFF)
            }
        }
        card.addView(TextView(this).apply {
            text = "Разрешения"
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 16.dp())
        }, LinearLayout.LayoutParams(-1, -2))
        card.addView(View(this).apply { setBackgroundColor(0x24FFFFFF) }, LinearLayout.LayoutParams(-1, 1.dp()))

        var asked = 0
        for ((name, ps) in list) {
            val have = ps.filter { it in req }
            val txt: String
            val clr: Int
            if (have.isEmpty()) {
                txt = "Не запрашивается"
                clr = 0xFF8E8E93.toInt()
            } else {
                asked++
                if (have.any { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) {
                    txt = "Разрешено"
                    clr = 0xFF34C759.toInt()
                } else {
                    txt = "Запрещено"
                    clr = 0xFFFF453A.toInt()
                }
            }
            card.addView(LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(2.dp(), 14.dp(), 2.dp(), 14.dp())
                addView(TextView(context).apply {
                    text = name
                    textSize = 18f
                    setTextColor(0xFFE4E4E7.toInt())
                }, LinearLayout.LayoutParams(0, -2, 1f))
                addView(TextView(context).apply {
                    text = txt
                    textSize = 17f
                    setTextColor(clr)
                }, LinearLayout.LayoutParams(-2, -2))
            }, LinearLayout.LayoutParams(-1, -2))
        }

        if (asked == 0) {
            card.addView(TextView(this).apply {
                text = "Лаунчер не запрашивает доступ к этим данным."
                textSize = 15f
                setTextColor(0xFF8E8E93.toInt())
                setPadding(2.dp(), 4.dp(), 2.dp(), 0)
            }, LinearLayout.LayoutParams(-1, -2))
        }

        card.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = "Настройки"
                textSize = 18f
                setTextColor(0xFF4A86FF.toInt())
                setPadding(2.dp(), 12.dp(), 12.dp(), 12.dp())
                setOnClickListener {
                    try {
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + packageName)))
                    } catch (e: Exception) {
                    }
                }
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(TextView(context).apply {
                text = "OK"
                textSize = 19f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER
                setPadding(34.dp(), 14.dp(), 34.dp(), 14.dp())
                background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = 40.dp().toFloat() }
                setOnClickListener { d.dismiss() }
            }, LinearLayout.LayoutParams(-2, -2))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14.dp() })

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

    override fun finish() {
        super.finish()
        overridePendingTransition(0, R.anim.c_out)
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

        col.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(BackBtn(context).apply { setOnClickListener { finish() } }, LinearLayout.LayoutParams(46.dp(), 46.dp()))
            addView(TextView(context).apply {
                text = "Безопасность и конфиденциальность"
                textSize = 25f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 16.dp() })
        }, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = 14.dp()
            bottomMargin = 22.dp()
            leftMargin = 4.dp()
        })

        // 1. статистика (чисто для доверия: ничего не отправляется в любом случае)
        val sw = Switch(this).apply {
            isChecked = sp.getInt("ns", 1) == 1
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFF2593B4.toInt(), 0xFF3A3A3C.toInt())
            )
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            setOnCheckedChangeListener { _, on -> sp.edit().putInt("ns", if (on) 1 else 0).apply() }
        }
        col.addView(
            card("Не отправлять статистику об использовании", "Ограничение отправки данных о работе устройства и аналитики", sw, null),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14.dp() }
        )

        // 2. скрыть приложения
        val pick = TextView(this).apply {
            text = "Выбрать"
            textSize = 17f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(0xFF9CC8F5.toInt())
            setPadding(20.dp(), 11.dp(), 20.dp(), 11.dp())
            background = GradientDrawable().apply {
                setColor(0xFF263A52.toInt())
                cornerRadius = 40.dp().toFloat()
            }
        }
        col.addView(
            card("Скрыть приложения", "Спрятать выбранные приложения с домашнего экрана и меню", pick) {
                startActivity(Intent(this, Hid::class.java))
            },
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14.dp() }
        )

        // 3. разрешения
        col.addView(
            card("Разрешения", "Управление доступом к камере, микрофону, контактам и геопозиции", Chev()) { perms() },
            LinearLayout.LayoutParams(-1, -2)
        )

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
