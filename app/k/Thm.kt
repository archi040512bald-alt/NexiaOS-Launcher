package x

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.TextView
import java.io.File
import java.util.WeakHashMap

// Шрифт, загруженный пользователем (файл font.ttf во внутренней папке приложения)
object Fnt {
    private var tf: Typeface? = null
    private var stamp = 0L

    fun file(c: Context) = File(c.filesDir, "font.ttf")

    fun get(c: Context): Typeface? {
        val f = file(c)
        if (!f.exists()) { tf = null; stamp = 0L; return null }
        if (tf == null || f.lastModified() != stamp) {
            tf = try { Typeface.createFromFile(f) } catch (e: Throwable) { null }
            stamp = f.lastModified()
        }
        return tf
    }

    fun key(c: Context) = file(c).let { if (it.exists()) it.lastModified().toString() else "" }

    fun reset(c: Context) {
        file(c).delete()
        tf = null
        stamp = 0L
        c.getSharedPreferences("p", 0).edit().remove("ftn").apply()
    }
}

// Тема и шрифт для экранов настроек. Экраны рисуют цвета тёмной темы прямо в коде,
// поэтому светлая тема перекрашивает их при открытии: чёрный фон -> белый,
// тёмные карточки -> серые, белый текст -> тёмный. Цветные кнопки не трогаются.
object Thm {
    private val fonts = WeakHashMap<TextView, Typeface>()

    fun light(c: Context) = c.getSharedPreferences("p", 0).gi("th", 0) == 1

    fun attach(a: Activity) {
        if (a is Main || a is Lcs || a is Crs) return
        val light = light(a)
        val tf = Fnt.get(a)
        if (!light && tf == null) return
        val decor = a.window.decorView
        if (light) {
            a.window.setBackgroundDrawable(ColorDrawable(Color.WHITE))
            @Suppress("DEPRECATION")
            decor.systemUiVisibility = decor.systemUiVisibility or
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        walk(decor, light, tf)
        // содержимое экранов может меняться (списки, переключатели): подкрашиваем после каждой раскладки
        decor.viewTreeObserver.addOnGlobalLayoutListener { walk(decor, light, Fnt.get(a)) }
    }

    private fun walk(v: View, light: Boolean, tf: Typeface?) {
        if (light) recolorBg(v)
        if (v is TextView) {
            if (light) recolorText(v)
            if (tf != null && fonts[v] !== tf) {
                fonts[v] = tf
                v.setTypeface(tf, v.typeface?.style ?: Typeface.NORMAL)
            }
        }
        if (light && v is SeekBar && v.thumbTintList?.defaultColor != 0xFF2F80FF.toInt()) {
            v.thumbTintList = ColorStateList.valueOf(0xFF2F80FF.toInt())
        }
        if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i), light, tf)
    }

    private fun mapBg(c: Int): Int? {
        if (c == 0xFF000000.toInt()) return Color.WHITE
        if (c == 0xFF1F1F21.toInt() || c == 0xFF1C1C1E.toInt()) return 0xFFE8E8EC.toInt()
        if (c == 0xFF2C2C2E.toInt()) return 0xFFD4D4D9.toInt()
        // полупрозрачные белые подложки (поля, кнопки) -> полупрозрачные чёрные
        if ((c and 0xFFFFFF) == 0xFFFFFF && Color.alpha(c) in 1..0x80) return Color.argb((Color.alpha(c) * .7f).toInt(), 0, 0, 0)
        return null
    }

    private fun bgColor(v: View): Int? {
        val b = v.background
        return when (b) {
            is ColorDrawable -> b.color
            is GradientDrawable -> b.color?.defaultColor
            else -> null
        }
    }

    private fun recolorBg(v: View) {
        val b = v.background
        when (b) {
            is ColorDrawable -> mapBg(b.color)?.let { v.setBackgroundColor(it) }
            is GradientDrawable -> b.color?.defaultColor?.let { c ->
                mapBg(c)?.let { b.mutate(); b.setColor(it) }
            }
        }
    }

    private fun neutral(c: Int) = c == Color.WHITE || c == Color.BLACK ||
            c == 0xFFE8E8EC.toInt() || c == 0xFFD4D4D9.toInt() || c == 0xFF1F1F21.toInt() || c == 0xFF1C1C1E.toInt()

    // стоит ли текст на цветной (не серой) подложке, например на синей кнопке
    private fun onColored(v: View): Boolean {
        var p: View? = v
        while (p != null) {
            val c = bgColor(p)
            if (c != null && Color.alpha(c) >= 0x80) return !neutral(c)
            p = p.parent as? View
        }
        return false
    }

    private fun recolorText(t: TextView) {
        val c = t.currentTextColor
        if ((c and 0xFFFFFF) == 0xFFFFFF && Color.alpha(c) >= 0x80 && !onColored(t)) {
            t.setTextColor(Color.argb(Color.alpha(c), 17, 17, 17))
        }
    }
}
