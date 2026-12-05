package x

import android.content.pm.PackageManager
import android.os.SystemClock
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

// Читает сырые касания экрана через Shizuku (getevent), чтобы знать, где отпущен палец
// при жесте закрытия приложения. Без Shizuku просто ничего не делает.
object Shz {
    @Volatile var upX = -1f      // доля ширины 0..1
    @Volatile var upY = -1f      // доля высоты 0..1
    @Volatile var upT = 0L       // SystemClock.uptimeMillis() момента отпускания

    private var running = false
    private var asked = false
    private var hooked = false

    fun start() {
        try {
            if (!hooked) {
                hooked = true
                Shizuku.addBinderReceivedListenerSticky { ensure() }
                Shizuku.addRequestPermissionResultListener { _, r ->
                    if (r == PackageManager.PERMISSION_GRANTED) ensure()
                }
            }
            ensure()
        } catch (e: Throwable) {}
    }

    private fun ensure() {
        try {
            if (running || !Shizuku.pingBinder() || Shizuku.isPreV11()) return
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                if (!asked) { asked = true; Shizuku.requestPermission(7) }
                return
            }
            running = true
            thread(isDaemon = true) {
                try { loop() } catch (e: Throwable) {}
                running = false
            }
        } catch (e: Throwable) {}
    }

    private fun sh(cmd: String): Process {
        val m = Shizuku::class.java.getDeclaredMethod(
            "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
        )
        m.isAccessible = true
        return m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
    }

    private fun loop() {
        // 1) находим сенсорное устройство и максимумы координат
        var dev = ""; var cur = ""; var mx = 0f; var my = 0f
        val rx = Regex("max\\s+(\\d+)")
        sh("getevent -lp").inputStream.bufferedReader().forEachLine { l ->
            if (l.startsWith("add device")) cur = l.substringAfter(": ").trim()
            if (l.contains("ABS_MT_POSITION_X") && dev.isEmpty()) {
                dev = cur; mx = rx.find(l)?.groupValues?.get(1)?.toFloat() ?: 0f
            } else if (l.contains("ABS_MT_POSITION_Y") && cur == dev) {
                my = rx.find(l)?.groupValues?.get(1)?.toFloat() ?: 0f
            }
        }
        if (dev.isEmpty() || mx <= 0f || my <= 0f) return
        // 2) слушаем касания
        var x = 0f; var y = 0f
        sh("getevent -l $dev").inputStream.bufferedReader().forEachLine { l ->
            val t = l.trim().split(Regex("\\s+"))
            val i = t.indexOfFirst { it.startsWith("ABS_MT_") || it == "BTN_TOUCH" }
            if (i < 0 || i + 1 >= t.size) return@forEachLine
            val v = t[i + 1]
            when (t[i]) {
                "ABS_MT_POSITION_X" -> x = (v.toLongOrNull(16) ?: 0L) / mx
                "ABS_MT_POSITION_Y" -> y = (v.toLongOrNull(16) ?: 0L) / my
                "BTN_TOUCH" -> if (v == "UP") { upX = x; upY = y; upT = SystemClock.uptimeMillis() }
                "ABS_MT_TRACKING_ID" -> if (v.equals("ffffffff", true)) { upX = x; upY = y; upT = SystemClock.uptimeMillis() }
            }
        }
    }
}
