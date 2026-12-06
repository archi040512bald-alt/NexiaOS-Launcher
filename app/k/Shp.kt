package x

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

// Формы иконок и поддержка икон-паков (формат ADW / Nova / Go: appfilter.xml)
object Shp {
    const val N = 144

    val SHAPES = listOf("Как у приложения", "Круг", "Скруглённый квадрат", "Квадрат", "Суперэллипс")
    private val ACTIONS = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.gau.go.launcherex.theme")

    class Pack(val res: Resources, val pkg: String, val map: HashMap<String, String>)

    fun packs(pm: PackageManager): List<Pair<String, String>> {
        val m = LinkedHashMap<String, String>()
        for (a in ACTIONS) {
            try {
                for (r in pm.queryIntentActivities(Intent(a), 0)) {
                    m[r.activityInfo.packageName] = r.loadLabel(pm).toString()
                }
            } catch (e: Exception) {}
        }
        return m.map { it.key to it.value }.sortedBy { it.second.lowercase() }
    }

    fun openPack(pm: PackageManager, pkg: String): Pack? {
        try {
            val res = pm.getResourcesForApplication(pkg)
            val id = res.getIdentifier("appfilter", "xml", pkg)
            val xp: XmlPullParser = if (id != 0) res.getXml(id) else {
                android.util.Xml.newPullParser().apply { setInput(res.assets.open("appfilter.xml"), null) }
            }
            val map = HashMap<String, String>()
            var ev = xp.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG && xp.name == "item") {
                    val c = xp.getAttributeValue(null, "component")
                    val d = xp.getAttributeValue(null, "drawable")
                    if (c != null && d != null && c.startsWith("ComponentInfo{") && c.endsWith("}")) {
                        map[c.substring(14, c.length - 1)] = d
                    }
                }
                ev = xp.next()
            }
            return Pack(res, pkg, map)
        } catch (e: Throwable) {
            return null
        }
    }

    fun icon(ctx: Context, pm: PackageManager, ri: ResolveInfo, shape: Int, pack: Pack?): Drawable {
        val ai = ri.activityInfo
        if (pack != null) {
            val n = pack.map[ai.packageName + "/" + ai.name]
            if (n != null) {
                val id = pack.res.getIdentifier(n, "drawable", pack.pkg)
                if (id != 0) {
                    try {
                        val d = pack.res.getDrawable(id, null)
                        if (d != null) return d
                    } catch (e: Exception) {}
                }
            }
        }
        val d = ri.loadIcon(pm)
        return if (shape == 0) d else shaped(ctx, d, shape)
    }

    private fun path(shape: Int, s: Float): Path {
        val p = Path()
        when (shape) {
            1 -> p.addCircle(s / 2, s / 2, s / 2, Path.Direction.CW)
            2 -> p.addRoundRect(0f, 0f, s, s, s * .28f, s * .28f, Path.Direction.CW)
            3 -> p.addRoundRect(0f, 0f, s, s, s * .06f, s * .06f, Path.Direction.CW)
            else -> {
                val st = 96
                for (i in 0 until st) {
                    val t = i * 2 * PI / st
                    val c = cos(t)
                    val sn = sin(t)
                    val x = (s / 2 + s / 2 * sign(c) * abs(c).pow(.5)).toFloat()
                    val y = (s / 2 + s / 2 * sign(sn) * abs(sn).pow(.5)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
            }
        }
        return p
    }

    private fun avg(d: Drawable): Int {
        val n = 8
        val bm = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val b = Rect(d.bounds)   // копия: getBounds() отдаёт живой объект
        d.setBounds(0, 0, n, n)
        d.draw(Canvas(bm))
        d.setBounds(b.left, b.top, b.right, b.bottom)
        var r = 0; var g = 0; var bl = 0; var c = 0
        for (x in 0 until n) for (y in 0 until n) {
            val px = bm.getPixel(x, y)
            if (Color.alpha(px) > 128) { r += Color.red(px); g += Color.green(px); bl += Color.blue(px); c++ }
        }
        return if (c == 0) 0xFF2A2A2A.toInt() else Color.rgb(r / c, g / c, bl / c)
    }

    private fun shaped(ctx: Context, d: Drawable, shape: Int): Drawable {
        val s = N
        val bm = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        if (d is AdaptiveIconDrawable) {
            val o = s / 4   // слои адаптивной иконки на 50% больше видимой части
            d.background?.let { it.setBounds(-o, -o, s + o, s + o); it.draw(c) }
            d.foreground?.let { it.setBounds(-o, -o, s + o, s + o); it.draw(c) }
        } else {
            c.drawColor(avg(d))
            val i = (s * .16f).toInt()
            d.setBounds(i, i, s - i, s - i)
            d.draw(c)
        }
        // маска формы со сглаживанием
        val mask = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        Canvas(mask).drawPath(path(shape, s.toFloat()), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        c.drawBitmap(mask, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
        mask.recycle()
        return BitmapDrawable(ctx.resources, bm)
    }
}
