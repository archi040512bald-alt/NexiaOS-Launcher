package x

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

// Ловит падения лаунчера и показывает ошибку на отдельном экране (его можно скопировать и прислать)
class Crh : Application() {
    override fun onCreate() {
        super.onCreate()
        // тема и шрифт экранов настроек
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(a: Activity) { try { Thm.attach(a) } catch (e: Throwable) {} }
            override fun onActivityCreated(a: Activity, b: Bundle?) {}
            override fun onActivityResumed(a: Activity) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val s = e.stackTraceToString().take(20000)
                startActivity(Intent(this, Crs::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    .putExtra("t", s))
                Thread.sleep(700)
            } catch (x: Throwable) {}
            old?.uncaughtException(t, e)
        }
    }
}

@Suppress("DEPRECATION")
class Crs : Activity() {
    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val txt = intent.getStringExtra("t") ?: "—"
        fun btn(t: String, c: Int, f: () -> Unit) = TextView(this).apply {
            text = t
            textSize = 17f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 14.dp(), 0, 14.dp())
            background = GradientDrawable().apply { cornerRadius = 24.dp().toFloat(); setColor(c) }
            setOnClickListener { f() }
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp(), 40.dp(), 16.dp(), 16.dp())
            addView(TextView(context).apply {
                text = "NexiaOS: ошибка"
                textSize = 24f
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, 12.dp())
            })
            addView(ScrollView(context).apply {
                addView(TextView(context).apply {
                    text = txt
                    textSize = 11f
                    typeface = Typeface.MONOSPACE
                    setTextColor(0xFFFF8A80.toInt())
                    setTextIsSelectable(true)
                })
            }, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(btn("Скопировать", 0xFF2F80FF.toInt()) {
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("crash", txt))
                Toast.makeText(this@Crs, "Скопировано", Toast.LENGTH_SHORT).show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12.dp() })
            addView(btn("Закрыть", 0xFF3A3A3C.toInt()) { finishAndRemoveTask() },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8.dp() })
        }
        col.setBackgroundColor(Color.BLACK)
        setContentView(col)
    }
}
