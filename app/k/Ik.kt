package x

import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.provider.MediaStore
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/** Формы иконок и наборы иконок (ADW / Nova / Apex / Go). */
object Ik {

    val ACTS = arrayOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.anddoes.launcher.THEME",
        "com.gau.go.launcherex.theme",
        "com.fede.launcher.THEME_ICONPACK"
    )

    // радиусы углов в долях стороны: левый-верх, правый-верх, правый-низ, левый-низ
    val SHAPES = arrayOf(
        "Системная" to floatArrayOf(.22f, .22f, .22f, .22f),
        "Круг" to floatArrayOf(.5f, .5f, .5f, .5f),
        "Сквиркл" to floatArrayOf(.36f, .36f, .36f, .36f),
        "Скруглённая" to floatArrayOf(.2f, .2f, .2f, .2f),
        "Квадрат" to floatArrayOf(.06f, .06f, .06f, .06f),
        "Слеза" to floatArrayOf(.5f, .08f, .5f, .5f),
        "Лист" to floatArrayOf(.5f, .08f, .5f, .08f)
    )

    fun path(size: Float, r: FloatArray): Path {
        val a = FloatArray(8) { r[it / 2] * size }
        return Path().apply { addRoundRect(RectF(0f, 0f, size, size), a, Path.Direction.CW) }
    }

    class Pack(
        val res: Resources,
        val pkg: String,
        val map: HashMap<String, String>,
        val back: List<String>,
        val upon: String?,
        val scale: Float
    )

    fun loadPack(pm: PackageManager, pkg: String): Pack? {
        try {
            val res = pm.getResourcesForApplication(pkg)
            var xp: XmlPullParser? = null
            val id = res.getIdentifier("appfilter", "xml", pkg)
            if (id != 0) {
                xp = res.getXml(id)
            } else {
                try {
                    xp = XmlPullParserFactory.newInstance().newPullParser().apply {
                        setInput(res.assets.open("appfilter.xml"), null)
                    }
                } catch (e: Exception) {
                }
            }
            if (xp == null) return null
            val map = HashMap<String, String>()
            val back = ArrayList<String>()
            var upon: String? = null
            var scale = 1f
            var ev = xp.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG) {
                    when (xp.name) {
                        "item" -> {
                            val c = xp.getAttributeValue(null, "component")
                            val d = xp.getAttributeValue(null, "drawable")
                            if (c != null && d != null) map[c] = d
                        }
                        "iconback" -> xp.getAttributeValue(null, "img1")?.let { back.add(it) }
                        "iconupon" -> upon = xp.getAttributeValue(null, "img1")
                        "scale" -> scale = xp.getAttributeValue(null, "factor")?.toFloatOrNull() ?: 1f
                    }
                }
                ev = xp.next()
            }
            return Pack(res, pkg, map, back, upon, scale)
        } catch (e: Exception) {
            return null
        }
    }

    private fun dr(p: Pack, name: String?): Drawable? {
        if (name == null) return null
        val id = p.res.getIdentifier(name, "drawable", p.pkg)
        if (id == 0) return null
        return try { p.res.getDrawable(id, null) } catch (e: Exception) { null }
    }

    /** Пакеты приложений дока (4 слота, пустой слот = ""). */
    fun dock(sp: SharedPreferences, pm: PackageManager): List<String> {
        val raw = sp.getString("dk", null)
        if (raw != null) {
            val l = raw.split(",").toMutableList()
            while (l.size < 4) l.add("")
            return l.take(4)
        }
        val ints = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER),
            Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        )
        return ints.map {
            pm.queryIntentActivities(it, PackageManager.MATCH_DEFAULT_ONLY)
                .firstOrNull()?.activityInfo?.packageName ?: ""
        }
    }

    /** Готовая иконка: из набора, либо с выбранной формой, либо системная. */
    fun make(res: Resources, pm: PackageManager, ri: ResolveInfo, size: Int, shape: Int, pack: Pack?): Drawable {
        val d = ri.loadIcon(pm)
        if (shape == 0 && pack == null) return d
        val s = size.toFloat()
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)

        if (pack != null) {
            val cn = "ComponentInfo{${ri.activityInfo.packageName}/${ri.activityInfo.name}}"
            val t = dr(pack, pack.map[cn])
            if (t != null) {
                t.setBounds(0, 0, size, size)
                t.draw(c)
                return BitmapDrawable(res, bm)
            }
            if (pack.back.isNotEmpty()) {
                dr(pack, pack.back.firstOrNull())?.let { it.setBounds(0, 0, size, size); it.draw(c) }
                val inner = (s * pack.scale).toInt()
                val off = (size - inner) / 2
                d.setBounds(off, off, off + inner, off + inner)
                d.draw(c)
                dr(pack, pack.upon)?.let { it.setBounds(0, 0, size, size); it.draw(c) }
                return BitmapDrawable(res, bm)
            }
        }

        if (shape == 0) {
            d.setBounds(0, 0, size, size)
            d.draw(c)
            return BitmapDrawable(res, bm)
        }

        val path = path(s, SHAPES[shape].second)
        if (d is AdaptiveIconDrawable) {
            val ls = (s * 1.5f).toInt()
            val off = -((ls - size) / 2)
            d.background?.let { it.setBounds(off, off, off + ls, off + ls); it.draw(c) }
            d.foreground?.let { it.setBounds(off, off, off + ls, off + ls); it.draw(c) }
        } else {
            c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF2F2F5.toInt() })
            val pad = (s * .14f).toInt()
            d.setBounds(pad, pad, size - pad, size - pad)
            d.draw(c)
        }
        // вырезаем всё снаружи формы
        path.fillType = Path.FillType.INVERSE_WINDING
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        })
        return BitmapDrawable(res, bm)
    }
}
