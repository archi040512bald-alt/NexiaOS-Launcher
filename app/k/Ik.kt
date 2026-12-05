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
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

// Формы иконок и поддержка икон-паков (формат ADW / Nova / Go: appfilter.xml)
object Ik {
    const val N = 144

    val SHAPES = listOf(
        "Как у приложения",
        "Круг",
        "Скруглённый квадрат",
        "Квадрат",
        "Суперэллипс"
    )

    private val ACTIONS = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.gau.go.launcherex.theme"
    )

    class Pack(
        val res: Resources,
        val pkg: String,
        val map: HashMap<String, String>
    )

    fun packs(pm: PackageManager): List<Pair<String, String>> {
        val result = LinkedHashMap<String, String>()
        for (action in ACTIONS) {
            try {
                val activities = pm.queryIntentActivities(Intent(action), 0)
                for (info in activities) {
                    val pkgName = info.activityInfo.packageName
                    result[pkgName] = info.loadLabel(pm).toString()
                }
            } catch (_: Exception) {
            }
        }
        return result.map { it.key to it.value }.sortedBy { it.second.lowercase() }
    }

    fun openPack(pm: PackageManager, pkg: String): Pack? {
        return try {
            val res = pm.getResourcesForApplication(pkg)
            val xmlId = res.getIdentifier("appfilter", "xml", pkg)
            val parser: XmlPullParser = if (xmlId != 0) {
                res.getXml(xmlId)
            } else {
                Xml.newPullParser().apply {
                    setInput(res.assets.open("appfilter.xml"), null)
                }
            }

            val map = HashMap<String, String>()
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (component != null &&
                        drawable != null &&
                        component.startsWith("ComponentInfo{") &&
                        component.endsWith("}")
                    ) {
                        map[component.substring(14, component.length - 1)] = drawable
                    }
                }
                eventType = parser.next()
            }
            Pack(res, pkg, map)
        } catch (_: Throwable) {
            null
        }
    }

    @Suppress("DEPRECATION")
    fun icon(
        ctx: Context,
        pm: PackageManager,
        ri: ResolveInfo,
        shape: Int,
        pack: Pack?
    ): Drawable {
        val activityInfo = ri.activityInfo
        if (pack != null) {
            val drawableName = pack.map["${activityInfo.packageName}/${activityInfo.name}"]
            if (drawableName != null) {
                val resId = pack.res.getIdentifier(drawableName, "drawable", pack.pkg)
                if (resId != 0) {
                    try {
                        val packedDrawable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            pack.res.getDrawable(resId, null)
                        } else {
                            pack.res.getDrawable(resId)
                        }
                        if (packedDrawable != null) return packedDrawable
                    } catch (_: Exception) {
                    }
                }
            }
        }

        val defaultIcon = ri.loadIcon(pm)
        return if (shape == 0) defaultIcon else shaped(ctx, defaultIcon, shape)
    }

    private fun buildShapePath(shape: Int, size: Float): Path {
        val path = Path()
        when (shape) {
            1 -> path.addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW)
            2 -> path.addRoundRect(0f, 0f, size, size, size * 0.28f, size * 0.28f, Path.Direction.CW)
            3 -> path.addRoundRect(0f, 0f, size, size, size * 0.06f, size * 0.06f, Path.Direction.CW)
            else -> {
                val steps = 96
                val half = size / 2.0
                for (i in 0 until steps) {
                    val t = i * 2.0 * PI / steps
                    val cosT = cos(t)
                    val sinT = sin(t)
                    val x = (half + half * sign(cosT) * abs(cosT).pow(0.5)).toFloat()
                    val y = (half + half * sign(sinT) * abs(sinT).pow(0.5)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
        }
        return path
    }

    private fun averageColor(drawable: Drawable): Int {
        val sampleSize = 8
        val bitmap = Bitmap.createBitmap(sampleSize, sampleSize, Bitmap.Config.ARGB_8888)
        val oldBounds = drawable.copyBounds()
        drawable.setBounds(0, 0, sampleSize, sampleSize)
        drawable.draw(Canvas(bitmap))
        drawable.bounds = oldBounds

        var r = 0
        var g = 0
        var b = 0
        var count = 0

        for (x in 0 until sampleSize) {
            for (y in 0 until sampleSize) {
                val pixel = bitmap.getPixel(x, y)
                if (Color.alpha(pixel) > 128) {
                    r += Color.red(pixel)
                    g += Color.green(pixel)
                    b += Color.blue(pixel)
                    count++
                }
            }
        }
        bitmap.recycle()
        return if (count == 0) 0xFF2A2A2A.toInt() else Color.rgb(r / count, g / count, b / count)
    }

    private fun shaped(ctx: Context, drawable: Drawable, shape: Int): Drawable {
        val size = N
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Обрезаем холст по форме до отрисовки слоёв
        canvas.clipPath(buildShapePath(shape, size.toFloat()))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            val offset = size / 4 // Слои адаптивной иконки на 50% больше видимой части
            drawable.background?.let {
                it.setBounds(-offset, -offset, size + offset, size + offset)
                it.draw(canvas)
            }
            drawable.foreground?.let {
                it.setBounds(-offset, -offset, size + offset, size + offset)
                it.draw(canvas)
            }
        } else {
            canvas.drawColor(averageColor(drawable))
            val inset = (size * 0.16f).toInt()
            drawable.setBounds(inset, inset, size - inset, size - inset)
            drawable.draw(canvas)
        }

        return BitmapDrawable(ctx.resources, bitmap)
    }
}
