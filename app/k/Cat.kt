package x

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

// Авто-папки: раскладывает приложения по категориям (по категории из манифеста,
// а если её нет — по ключевым словам в имени пакета).
object Cat {
    val ORDER = listOf("Общение", "Игры", "Музыка и видео", "Фото и камера", "Карты и транспорт", "Работа и офис", "Финансы", "Инструменты")
    const val OTHER = "Другое"

    private val WORDS = linkedMapOf(
        "Общение" to listOf("telegram", "whatsapp", "instagram", "vkontakte", "com.vk.", "viber", "discord", "facebook", "tiktok", "snapchat", "twitter", "signal", "messenger", "mms", "dialer", "contacts", "messaging"),
        "Игры" to listOf("game", "supercell", "roblox", "mojang", "pubg", "minecraft", "tencent", "garena", "miHoYo".lowercase()),
        "Музыка и видео" to listOf("music", "spotify", "youtube", "video", "player", "netflix", "podcast", "radio", "kinopoisk", "ivi"),
        "Фото и камера" to listOf("camera", "gallery", "photo", "snapseed", "photos"),
        "Карты и транспорт" to listOf("maps", "navi", "yandex.taxi", "uber", "metro", "transport", "2gis"),
        "Работа и офис" to listOf("office", "docs", "sheets", "drive", "mail", "calendar", "notes", "pdf", "word", "excel", "slides", "keep"),
        "Финансы" to listOf("bank", "sber", "tinkoff", "wallet", "pay", "finance"),
        "Инструменты" to listOf("calculator", "clock", "settings", "files", "filemanager", "weather", "flashlight", "recorder")
    )

    fun of(pm: PackageManager, pkg: String): String {
        try {
            when (pm.getApplicationInfo(pkg, 0).category) {
                ApplicationInfo.CATEGORY_GAME -> return "Игры"
                ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> return "Музыка и видео"
                ApplicationInfo.CATEGORY_IMAGE -> return "Фото и камера"
                ApplicationInfo.CATEGORY_SOCIAL -> return "Общение"
                ApplicationInfo.CATEGORY_MAPS -> return "Карты и транспорт"
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return "Работа и офис"
            }
        } catch (e: Exception) {}
        val low = pkg.lowercase()
        for ((name, ws) in WORDS) if (ws.any { low.contains(it) }) return name
        return OTHER
    }

    // название папки -> список пакетов; папки из одного приложения уходят в «Другое»
    fun group(pm: PackageManager, pkgs: Collection<String>): LinkedHashMap<String, MutableList<String>> {
        val raw = HashMap<String, MutableList<String>>()
        for (p in pkgs) raw.getOrPut(of(pm, p)) { mutableListOf() }.add(p)
        val out = LinkedHashMap<String, MutableList<String>>()
        val other = raw[OTHER] ?: mutableListOf()
        for (name in ORDER) {
            val l = raw[name] ?: continue
            if (l.size >= 2) out[name] = l else other.addAll(l)
        }
        if (other.isNotEmpty()) out[OTHER] = other
        return out
    }
}
