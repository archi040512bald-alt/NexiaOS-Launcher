package x

import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri

// ЗАПАСНАЯ версия: нужна только если не получилось вернуть свой прежний Ik.kt из истории GitHub.
// Даёт Dok.kt список из 4 пакетов дока: сохранённый ("dk") или стандартный (звонки, браузер, сообщения, музыка).
object Ik {
    fun dock(sp: SharedPreferences, pm: PackageManager): List<String> {
        val saved = sp.getString("dk", null)
        if (saved != null) {
            val l = saved.split(",").toMutableList()
            while (l.size < 4) l.add("")
            return l.take(4)
        }
        fun def(i: Intent): String {
            return try {
                val p = pm.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName ?: ""
                if (p == "android" || p.isEmpty()) "" else p
            } catch (e: Exception) { "" }
        }
        return listOf(
            def(Intent(Intent.ACTION_DIAL)),
            def(Intent(Intent.ACTION_VIEW, Uri.parse("http://")).addCategory(Intent.CATEGORY_BROWSABLE)),
            def(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)),
            def(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC))
        )
    }
}
