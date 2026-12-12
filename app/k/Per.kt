package x

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.File

// «Внешний вид и персонализация»: тема, анимация пролистывания, сортировка, шрифт
@Suppress("DEPRECATION")
class Per : Activity() {

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }
    private lateinit var sortRows: LinearLayout

    // ---------- элементы (как на других экранах настроек) ----------

    private fun cardBg() = GradientDrawable().apply { setColor(0xFF1F1F21.toInt()); cornerRadius = 28.dp().toFloat() }

    private fun header(t: String) = TextView(this).apply {
        text = t; textSize = 15f; setTextColor(0xFF8E8E93.toInt()); setPadding(22.dp(), 24.dp(), 22.dp(), 8.dp())
    }

    private fun line() = View(this).apply { setBackgroundColor(0xFF2C2C2E.toInt()) }
    private fun lineLp() = LinearLayout.LayoutParams(-1, 1).apply { leftMargin = 22.dp() }

    private fun card(vararg v: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBg()
        clipToOutline = true
        v.forEachIndexed { i, x ->
            if (i > 0) addView(line(), lineLp())
            addView(x, LinearLayout.LayoutParams(-1, -2))
        }
    }

    private fun row(title: String, sub: String?, color: Int = Color.WHITE, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(22.dp(), 16.dp(), 22.dp(), 16.dp())
        addView(TextView(context).apply { text = title; textSize = 19f; setTextColor(color) })
        if (sub != null) addView(TextView(context).apply {
            text = sub; textSize = 14f; setTextColor(0xFF8E8E93.toInt()); setPadding(0, 2.dp(), 0, 0)
        })
        setOnClickListener { onClick() }
    }

    private fun toggle(title: String, sub: String?, key: String, def: Boolean, onChange: (Boolean) -> Unit): LinearLayout {
        val sw = Switch(this).apply {
            isChecked = sp.gi(key, if (def) 1 else 0) == 1
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFF2F80FF.toInt(), 0xFF3A3A3C.toInt())
            )
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            setOnCheckedChangeListener { _, on ->
                sp.edit().putInt(key, if (on) 1 else 0).apply()
                onChange(on)
            }
        }
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(22.dp(), 16.dp(), 22.dp(), 16.dp())
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply { text = title; textSize = 19f; setTextColor(Color.WHITE) })
                if (sub != null) addView(TextView(context).apply {
                    text = sub; textSize = 14f; setTextColor(0xFF8E8E93.toInt()); setPadding(0, 2.dp(), 12.dp(), 0)
                })
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(sw, LinearLayout.LayoutParams(-2, -2))
        }
    }

    // варианты с галочкой у выбранного
    private fun choice(key: String, def: Int, items: List<Pair<String, String?>>, onPick: (Int) -> Unit = {}): LinearLayout {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val checks = ArrayList<TextView>()
        items.forEachIndexed { i, (title, sub) ->
            val ck = TextView(this).apply {
                text = "✓"; textSize = 20f; setTextColor(0xFF2F80FF.toInt())
                visibility = if (sp.gi(key, def) == i) View.VISIBLE else View.INVISIBLE
            }
            checks += ck
            if (i > 0) box.addView(line(), lineLp())
            box.addView(LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(22.dp(), 14.dp(), 22.dp(), 14.dp())
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(TextView(context).apply { text = title; textSize = 18f; setTextColor(Color.WHITE) })
                    if (sub != null) addView(TextView(context).apply {
                        text = sub; textSize = 14f; setTextColor(0xFF8E8E93.toInt()); setPadding(0, 2.dp(), 0, 0)
                    })
                }, LinearLayout.LayoutParams(0, -2, 1f))
                addView(ck, LinearLayout.LayoutParams(-2, -2))
                setOnClickListener {
                    sp.edit().putInt(key, i).apply()
                    checks.forEachIndexed { j, c -> c.visibility = if (j == i) View.VISIBLE else View.INVISIBLE }
                    onPick(i)
                }
            }, LinearLayout.LayoutParams(-1, -2))
        }
        return box
    }

    private fun enableAll(v: View, on: Boolean) {
        v.isEnabled = on
        if (v is LinearLayout) for (i in 0 until v.childCount) enableAll(v.getChildAt(i), on)
    }

    private fun fontName() = if (Fnt.file(this).exists()) (sp.getString("ftn", null) ?: "font.ttf") else tr("Системный")

    // ---------- загрузка шрифта ----------

    private fun pickFont() {
        try {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }, 77)
        } catch (e: Exception) {
            Toast.makeText(this, tr("Не удалось открыть выбор файла"), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(rc: Int, res: Int, data: Intent?) {
        super.onActivityResult(rc, res, data)
        if (rc != 77 || res != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        val tmp = File(filesDir, "font_tmp.ttf")
        try {
            contentResolver.openInputStream(uri)!!.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
            if (tmp.length() < 1000 || tmp.length() > 30L * 1024 * 1024) throw IllegalStateException()
            // проверяем заголовок: TrueType, OpenType, TrueType Collection
            val h = ByteArray(4)
            tmp.inputStream().use { it.read(h) }
            val sig = String(h, Charsets.ISO_8859_1)
            val ok = (h[0].toInt() == 0 && h[1].toInt() == 1 && h[2].toInt() == 0 && h[3].toInt() == 0) ||
                    sig == "OTTO" || sig == "true" || sig == "ttcf"
            if (!ok) throw IllegalStateException()
            android.graphics.Typeface.createFromFile(tmp)
            val dst = Fnt.file(this)
            dst.delete()
            if (!tmp.renameTo(dst)) throw IllegalStateException()
            var name = "font.ttf"
            contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ix = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (ix >= 0) name = c.getString(ix) ?: name
                }
            }
            sp.edit().putString("ftn", name).apply()
            recreate()
        } catch (e: Throwable) {
            tmp.delete()
            Toast.makeText(this, tr("Не удалось загрузить шрифт: нужен файл .ttf"), Toast.LENGTH_LONG).show()
        }
    }

    // ---------- экран ----------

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
            text = tr("Внешний вид и персонализация")
            textSize = 30f
            setTextColor(Color.WHITE)
            setPadding(17.dp(), 12.dp(), 0, 14.dp())
        }, LinearLayout.LayoutParams(-1, -2))

        // 1. тема
        col.addView(header(tr("Тема")), LinearLayout.LayoutParams(-1, -2))
        col.addView(card(choice("th", 0, listOf(
            tr("Тёмная") to tr("Чёрный фон, тёмные карточки"),
            tr("Светлая") to tr("Белый фон, серые карточки")
        )) { recreate() }), LinearLayout.LayoutParams(-1, -2))

        // 2. анимация пролистывания
        col.addView(header(tr("Анимация пролистывания экранов")), LinearLayout.LayoutParams(-1, -2))
        col.addView(card(choice("pa", 0, listOf(
            tr("Стандартная") to null,
            tr("Масштаб") to tr("Соседний экран уменьшается и бледнеет"),
            tr("Глубина") to tr("Новый экран выезжает из-под текущего"),
            tr("Куб") to tr("Экраны поворачиваются как грани куба")
        ))), LinearLayout.LayoutParams(-1, -2))

        // 3. сортировка
        col.addView(header(tr("Сортировка приложений")), LinearLayout.LayoutParams(-1, -2))
        sortRows = choice("sm", 0, listOf(
            tr("По алфавиту") to null,
            tr("По цвету") to tr("По основному цвету иконки, серые в конце")
        ))
        col.addView(card(
            toggle(tr("Сортировка"), tr("Если выключить, приложения идут в порядке системы"), "so", true) { on ->
                sortRows.alpha = if (on) 1f else .4f
                enableAll(sortRows, on)
            },
            sortRows
        ), LinearLayout.LayoutParams(-1, -2))
        val so = sp.gi("so", 1) == 1
        sortRows.alpha = if (so) 1f else .4f
        enableAll(sortRows, so)

        // 4. шрифт
        col.addView(header(tr("Шрифт")), LinearLayout.LayoutParams(-1, -2))
        val rows = ArrayList<View>()
        rows += row(tr("Загрузить шрифт (.ttf)"), tr("Сейчас") + ": " + fontName()) { pickFont() }
        if (Fnt.file(this).exists()) rows += row(tr("Вернуть системный шрифт"), null, 0xFF4A86FF.toInt()) {
            Fnt.reset(this)
            recreate()
        }
        col.addView(card(*rows.toTypedArray()), LinearLayout.LayoutParams(-1, -2))

        // сброс
        col.addView(TextView(this).apply {
            text = tr("Сбросить по умолчанию")
            textSize = 18f
            setTextColor(0xFF4A86FF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 22.dp(), 0, 22.dp())
            background = cardBg()
            setOnClickListener {
                sp.edit().remove("th").remove("pa").remove("so").remove("sm").apply()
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
