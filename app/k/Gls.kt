package x

import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable

// «Жидкое стекло» для дока. Настройки (0..100) из экрана «Меню приложений и Док-бар»:
// gr — отражение (блик), gs — сила (толщина и яркость линзы по краям),
// ga — прозрачность, gb — обводка.
// безопасное чтение числа: если в старых настройках под этим ключом лежит строка — сбрасываем её
fun SharedPreferences.gi(k: String, d: Int): Int =
    try { getInt(k, d) } catch (e: ClassCastException) { edit().remove(k).apply(); d }

class Glass(private val d: Float, var radius: Float) : Drawable() {
    var refl = 60
    var str = 50
    var tr = 70
    var brd = 40

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val r = RectF()

    fun read(sp: SharedPreferences): Glass {
        refl = sp.gi("gr", 60); str = sp.gi("gs", 50)
        tr = sp.gi("ga", 70); brd = sp.gi("gb", 40)
        invalidateSelf()
        return this
    }

    private fun a(v: Float) = v.toInt().coerceIn(0, 255)
    private fun white(al: Float) = Color.argb(a(al), 255, 255, 255)

    override fun draw(c: Canvas) {
        r.set(bounds)
        if (r.width() <= 0f || r.height() <= 0f) return
        val rad = minOf(radius, r.height() / 2f)
        path.reset()
        path.addRoundRect(r, rad, rad, Path.Direction.CW)
        val save = c.save()
        c.clipPath(path)
        p.style = Paint.Style.FILL

        // 1. матовая основа: чем выше прозрачность, тем меньше белого
        p.shader = null
        p.color = Color.argb(a((100 - tr) * 1.7f), 236, 242, 255)
        c.drawRect(r, p)

        // 2. линза: светлый кант сверху и по бокам, тень преломления снизу
        val rim = (5f + str * .2f) * d
        p.shader = LinearGradient(0f, r.top, 0f, r.top + rim, white(str * 1.5f), 0, Shader.TileMode.CLAMP)
        c.drawRect(r, p)
        p.shader = LinearGradient(r.left, 0f, r.left + rim, 0f, white(str * .9f), 0, Shader.TileMode.CLAMP)
        c.drawRect(r, p)
        p.shader = LinearGradient(r.right, 0f, r.right - rim, 0f, white(str * .9f), 0, Shader.TileMode.CLAMP)
        c.drawRect(r, p)
        p.shader = LinearGradient(0f, r.bottom, 0f, r.bottom - rim * 1.2f,
            Color.argb(a(str * 1.1f), 10, 20, 50), 0, Shader.TileMode.CLAMP)
        c.drawRect(r, p)

        // 3. отражение: диагональный блик слева и мягкое пятно справа снизу
        if (refl > 0) {
            p.shader = LinearGradient(r.left, r.top, r.left + r.width() * .55f, r.bottom,
                intArrayOf(white(refl * 1.6f), white(refl * .35f), 0),
                floatArrayOf(0f, .3f, .62f), Shader.TileMode.CLAMP)
            c.drawRect(r, p)
            val cx = r.right - r.width() * .18f
            p.shader = RadialGradient(cx, r.bottom, r.height(), white(refl * .9f), 0, Shader.TileMode.CLAMP)
            c.drawRect(r, p)
        }
        c.restoreToCount(save)

        // 4. обводка: ярче сверху слева, тусклее снизу справа
        if (brd > 0) {
            val sw = (.6f + brd / 45f) * d
            p.style = Paint.Style.STROKE
            p.strokeWidth = sw
            p.shader = LinearGradient(r.left, r.top, r.right, r.bottom,
                intArrayOf(white(brd * 2.5f), white(brd * .6f), white(brd * 1.6f)),
                floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
            r.inset(sw / 2f, sw / 2f)
            c.drawRoundRect(r, rad - sw / 2f, rad - sw / 2f, p)
        }
        p.shader = null
    }

    override fun setAlpha(al: Int) {}
    override fun setColorFilter(cf: ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    companion object {
        // фон дока по настройкам: стекло или прежняя простая подложка
        fun dock(sp: SharedPreferences, d: Float): Drawable =
            if (sp.gi("lg", 1) == 1) Glass(d, 30 * d).read(sp)
            else GradientDrawable().apply {
                cornerRadius = 30 * d
                setColor(0x33FFFFFF)
                setStroke(d.toInt().coerceAtLeast(1), 0x22FFFFFF)
            }

        fun key(sp: SharedPreferences) =
            "${sp.gi("lg", 1)}/${sp.gi("gr", 60)}/${sp.gi("gs", 50)}/${sp.gi("ga", 70)}/${sp.gi("gb", 40)}"
    }
}
