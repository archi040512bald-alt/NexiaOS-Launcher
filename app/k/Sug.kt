package x

import android.content.Context
import java.util.Calendar
import kotlin.math.max

// Предложения приложений: считает запуски (всего и по времени суток) и выбирает самые вероятные.
// Данные хранятся только на телефоне.
object Sug {
    private fun sp(c: Context) = c.getSharedPreferences("sug", 0)

    private fun bucket(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) / 6   // 0 ночь, 1 утро, 2 день, 3 вечер

    fun record(c: Context, pkg: String) {
        val p = sp(c)
        val b = bucket()
        p.edit()
            .putInt("t:$pkg", p.getInt("t:$pkg", 0) + 1)
            .putInt("b$b:$pkg", p.getInt("b$b:$pkg", 0) + 1)
            .putLong("l:$pkg", System.currentTimeMillis())
            .apply()
    }

    private fun score(p: android.content.SharedPreferences, pkg: String, timeAware: Boolean): Double {
        val total = p.getInt("t:$pkg", 0)
        if (total == 0) return 0.0
        val now = if (timeAware) p.getInt("b${bucket()}:$pkg", 0) * 3 else 0
        val ageDays = max(0L, System.currentTimeMillis() - p.getLong("l:$pkg", 0L)) / 86_400_000.0
        return (total + now) / (1.0 + ageDays / 7.0)   // старые привычки постепенно забываются
    }

    fun top(c: Context, pkgs: Collection<String>, n: Int, exclude: Set<String> = emptySet()): List<String> {
        val p = sp(c)
        val aware = c.getSharedPreferences("p", 0).getInt("sgt", 1) == 1
        return pkgs.asSequence()
            .filter { it !in exclude }
            .map { it to score(p, it, aware) }
            .filter { it.second > 0.0 }
            .sortedByDescending { it.second }
            .take(n)
            .map { it.first }
            .toList()
    }

    fun clear(c: Context) {
        sp(c).edit().clear().apply()
    }
}
