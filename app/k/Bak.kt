package x

import android.app.Activity
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Suppress("DEPRECATION")
class Bak : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    // ---------- «стеклянная» подложка ----------

    private fun glass(c: Canvas, w: Float, h: Float, r: Float, dark: Boolean) {
        val d = resources.displayMetrics.density
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val box = RectF(1.5f * d, 1.5f * d, w - 1.5f * d, h - 1.5f * d)

        p.style = Paint.Style.FILL
        p.shader = LinearGradient(
            0f, 0f, w * 0.6f, h,
            if (dark) intArrayOf(0xFF2E2E31.toInt(), 0xFF151517.toInt())
            else intArrayOf(0xB07C90AA.toInt(), 0x90506688.toInt()),
            null, Shader.TileMode.CLAMP
        )
        c.drawRoundRect(box, r, r, p)

        // верхний блик
        p.shader = LinearGradient(
            0f, box.top, 0f, h * 0.55f,
            intArrayOf(0x30FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP
        )
        c.drawRoundRect(
            RectF(box.left + 3f * d, box.top + 3f * d, box.right - 3f * d, h * 0.55f),
            r * 0.8f, r * 0.8f, p
        )

        // световые пятна по углам
        p.shader = RadialGradient(
            box.left + r * 0.9f, box.top + r * 0.7f, r * 0.9f,
            intArrayOf(0x66FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP
        )
        c.drawRoundRect(box, r, r, p)
        p.shader = RadialGradient(
            box.right - r * 0.8f, box.bottom - r * 0.6f, r * 0.8f,
            intArrayOf(0x55FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP
        )
        c.drawRoundRect(box, r, r, p)

        // кромка
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.6f * d
        p.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(0xCCFFFFFF.toInt(), 0x33FFFFFF, 0x26FFFFFF, 0xB0FFFFFF.toInt()),
            floatArrayOf(0f, 0.35f, 0.65f, 1f), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(box, r, r, p)

        // внутренняя кромка (толщина стекла)
        p.shader = null
        p.color = 0x14FFFFFF
        p.strokeWidth = 1f * d
        c.drawRoundRect(
            RectF(box.left + 4f * d, box.top + 4f * d, box.right - 4f * d, box.bottom - 4f * d),
            r - 4f * d, r - 4f * d, p
        )
    }

    // ---------- иконки: 0 — загрузка в лоток, 1 — выгрузка из коробки, 2 — назад ----------

    private fun icon(c: Canvas, k: Int, size: Float) {
        val s = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = 1.8f
        }
        c.save()
        c.scale(size / 24f, size / 24f)
        when (k) {
            0 -> {
                c.drawLine(12f, 4f, 12f, 14f, s)
                c.drawPath(Path().apply { moveTo(8.5f, 10.5f); lineTo(12f, 14f); lineTo(15.5f, 10.5f) }, s)
                c.drawPath(Path().apply {
                    moveTo(5f, 13.5f); lineTo(5f, 17f); quadTo(5f, 20f, 8f, 20f)
                    lineTo(16f, 20f); quadTo(19f, 20f, 19f, 17f); lineTo(19f, 13.5f)
                }, s)
            }
            1 -> {
                c.drawLine(12f, 15f, 12f, 3f, s)
                c.drawPath(Path().apply { moveTo(8.5f, 6.5f); lineTo(12f, 3f); lineTo(15.5f, 6.5f) }, s)
                c.drawPath(Path().apply {
                    moveTo(9f, 10f); lineTo(8f, 10f); quadTo(5f, 10f, 5f, 13f); lineTo(5f, 18f)
                    quadTo(5f, 21f, 8f, 21f); lineTo(16f, 21f); quadTo(19f, 21f, 19f, 18f)
                    lineTo(19f, 13f); quadTo(19f, 10f, 16f, 10f); lineTo(15f, 10f)
                }, s)
            }
            2 -> {
                s.strokeWidth = 2.2f
                c.drawLine(5f, 12f, 19f, 12f, s)
                c.drawPath(Path().apply { moveTo(11f, 5f); lineTo(4.5f, 12f); lineTo(11f, 19f) }, s)
            }
        }
        c.restore()
    }

    // ---------- виды ----------

    inner class Bg : View(this@Bak) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            c.drawColor(Color.BLACK)
            p.shader = RadialGradient(
                w * 0.1f, h * 0.6f, w * 0.9f,
                intArrayOf(0xCC1D4E88.toInt(), 0x00000000), null, Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, w, h, p)
            p.shader = RadialGradient(
                w * 0.75f, h * 0.97f, w * 0.85f,
                intArrayOf(0xDD3C6AB4.toInt(), 0x00000000), null, Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, w, h, p)
        }
    }

    inner class Btn(val dark: Boolean, val k: Int, val label: String) : View(this@Bak) {
        private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 20f, resources.displayMetrics)
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            glass(c, w, h, h * 0.34f, dark)
            val isz = 26.dp().toFloat()
            val gap = 12.dp().toFloat()
            val x0 = (w - (isz + gap + tp.measureText(label))) / 2f
            c.save()
            c.translate(x0, (h - isz) / 2f)
            icon(c, k, isz)
            c.restore()
            val fm = tp.fontMetrics
            c.drawText(label, x0 + isz + gap, h / 2f - (fm.ascent + fm.descent) / 2f, tp)
        }
    }

    inner class Back : View(this@Bak) {
        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            glass(c, w, h, h / 2f, true)
            c.save()
            c.translate(w * 0.27f, h * 0.27f)
            icon(c, 2, w * 0.46f)
            c.restore()
        }
    }

    private fun touch(v: View) {
        v.setOnTouchListener { x, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> x.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> x.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
            }
            false
        }
    }

    // ---------- копия и восстановление ----------

    private fun dump(): String {
        val o = JSONObject()
        for ((k, v) in sp.all) {
            val e = JSONObject()
            when (v) {
                is Boolean -> { e.put("t", "b"); e.put("v", v) }
                is Int -> { e.put("t", "i"); e.put("v", v) }
                is Long -> { e.put("t", "l"); e.put("v", v) }
                is Float -> { e.put("t", "f"); e.put("v", v.toDouble()) }
                is String -> { e.put("t", "s"); e.put("v", v) }
                is Set<*> -> {
                    val a = JSONArray()
                    for (x in v) a.put(x.toString())
                    e.put("t", "ss"); e.put("v", a)
                }
                else -> continue
            }
            o.put(k, e)
        }
        return JSONObject().put("app", "l").put("ver", 1).put("data", o).toString(2)
    }

    private fun make() {
        val n = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "launcher_backup_" + n + ".json")
        }
        try { startActivityForResult(i, 1) } catch (e: Exception) { toast("Не удалось открыть выбор файла") }
    }

    private fun load() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        try { startActivityForResult(i, 2) } catch (e: Exception) { toast("Не удалось открыть выбор файла") }
    }

    override fun onActivityResult(rc: Int, res: Int, d: Intent?) {
        super.onActivityResult(rc, res, d)
        val u = d?.data
        if (res != RESULT_OK || u == null) return
        if (rc == 1) save(u) else if (rc == 2) restore(u)
    }

    private fun save(u: Uri) {
        try {
            val out = contentResolver.openOutputStream(u, "wt") ?: throw Exception("no stream")
            out.use { it.write(dump().toByteArray(Charsets.UTF_8)) }
            toast("Копия сохранена")
        } catch (e: Exception) {
            toast("Не удалось сохранить копию")
        }
    }

    private fun restore(u: Uri) {
        try {
            val inp = contentResolver.openInputStream(u) ?: throw Exception("no stream")
            val text = inp.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val data = JSONObject(text).getJSONObject("data")
            val ed = sp.edit().clear()
            val ks = data.keys()
            while (ks.hasNext()) {
                val k = ks.next()
                val e = data.getJSONObject(k)
                when (e.getString("t")) {
                    "b" -> ed.putBoolean(k, e.getBoolean("v"))
                    "i" -> ed.putInt(k, e.getInt("v"))
                    "l" -> ed.putLong(k, e.getLong("v"))
                    "f" -> ed.putFloat(k, e.getDouble("v").toFloat())
                    "s" -> ed.putString(k, e.getString("v"))
                    "ss" -> {
                        val a = e.getJSONArray("v")
                        val set = HashSet<String>()
                        for (j in 0 until a.length()) set.add(a.getString(j))
                        ed.putStringSet(k, set)
                    }
                }
            }
            ed.commit()
            toast("Восстановлено. Перезапуск…")
            Handler(Looper.getMainLooper()).postDelayed({
                android.os.Process.killProcess(android.os.Process.myPid())
            }, 900)
        } catch (e: Exception) {
            toast("Файл не подходит")
        }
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
            setPadding(21.dp(), 0, 21.dp(), 24.dp())
        }

        val back = Back().apply { setOnClickListener { finish() } }
        col.addView(back, LinearLayout.LayoutParams(46.dp(), 46.dp()).apply {
            topMargin = 16.dp()
            leftMargin = (-4).dp()
        })

        col.addView(TextView(this).apply {
            text = "Резервное копирование и восстановление"
            textSize = 24f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(10.dp(), 0, 10.dp(), 0)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 34.dp() })

        val b1 = Btn(true, 0, "Импорт (создать копию)").apply { setOnClickListener { make() } }
        col.addView(b1, LinearLayout.LayoutParams(-1, 86.dp()).apply { topMargin = 36.dp() })

        val b2 = Btn(false, 1, "Экспорт (загрузить копию)").apply { setOnClickListener { load() } }
        col.addView(b2, LinearLayout.LayoutParams(-1, 86.dp()).apply { topMargin = 16.dp() })

        touch(back); touch(b1); touch(b2)

        val root = FrameLayout(this)
        root.addView(Bg(), FrameLayout.LayoutParams(-1, -1))
        root.addView(col, FrameLayout.LayoutParams(-1, -1))
        root.setOnApplyWindowInsetsListener { _, i ->
            col.setPadding(21.dp(), i.systemWindowInsetTop, 21.dp(), i.systemWindowInsetBottom + 24.dp())
            i
        }
        setContentView(root)
    }
}
