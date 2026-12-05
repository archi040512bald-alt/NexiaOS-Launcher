package x

import android.content.Context
import java.util.Locale

/**
 * Языки лаунчера. Ключ перевода = русская строка.
 * Порядок переводов в массивах: en, uk, es, de, fr.
 */
object L {
    val LANGS = arrayOf("ru", "en", "uk", "es", "de", "fr")
    val NAMES = arrayOf("Русский", "English", "Українська", "Español", "Deutsch", "Français")
    val ENG = arrayOf("Russian", "English", "Ukrainian", "Spanish", "German", "French")

    var ver = 0          // растёт при смене языка, экраны по нему обновляются
    private var code = "ru"

    /** "" = системный язык; иначе код языка. */
    fun resolve(pref: String): String {
        if (pref.isNotEmpty() && pref in LANGS) return pref
        val s = Locale.getDefault().language
        return if (s in LANGS) s else "en"
    }

    fun load(c: Context) {
        code = resolve(c.getSharedPreferences("p", 0).getString("lg", "") ?: "")
    }

    fun set(c: Context, pref: String) {
        c.getSharedPreferences("p", 0).edit().putString("lg", pref).apply()
        code = resolve(pref)
        ver++
    }

    fun t(ru: String): String {
        if (code == "ru") return ru
        val i = LANGS.indexOf(code) - 1
        return T[ru]?.getOrNull(i) ?: ru
    }

    private val T: Map<String, Array<String>> = mapOf(
        "Анимации" to arrayOf("Animations", "Анімації", "Animaciones", "Animationen", "Animations"),
        "мс" to arrayOf("ms", "мс", "ms", "ms", "ms"),
        "Пауза перед запуском" to arrayOf("Delay before launch", "Пауза перед запуском", "Pausa antes de abrir", "Pause vor dem Start", "Pause avant le lancement"),
        "Скругление углов" to arrayOf("Corner rounding", "Заокруглення кутів", "Redondeo de esquinas", "Eckenradius", "Arrondi des coins"),
        "Скорость анимации" to arrayOf("Animation speed", "Швидкість анімації", "Velocidad de animación", "Animationsgeschwindigkeit", "Vitesse d'animation"),
        "Сбросить по умолчанию" to arrayOf("Reset to default", "Скинути за замовчуванням", "Restablecer valores", "Auf Standard zurücksetzen", "Réinitialiser"),
        "Скоро" to arrayOf("Coming soon", "Скоро", "Próximamente", "Demnächst", "Bientôt"),
        "О лаунчере" to arrayOf("About launcher", "Про лаунчер", "Acerca del launcher", "Über den Launcher", "À propos du launcher"),
        "Лаунчер L" to arrayOf("Launcher L", "Лаунчер L", "Launcher L", "Launcher L", "Launcher L"),
        "Версия" to arrayOf("Version", "Версія", "Versión", "Version", "Version"),
        "Настройки" to arrayOf("Settings", "Налаштування", "Ajustes", "Einstellungen", "Paramètres"),
        "Поиск настроек" to arrayOf("Search settings", "Пошук налаштувань", "Buscar ajustes", "Einstellungen durchsuchen", "Rechercher dans les paramètres"),
        "Внешний вид и персонализация" to arrayOf("Appearance & personalization", "Вигляд і персоналізація", "Apariencia y personalización", "Darstellung & Personalisierung", "Apparence et personnalisation"),
        "Меню приложений и Док-бар" to arrayOf("App menu & Dock", "Меню застосунків і док-панель", "Menú de apps y Dock", "App-Menü & Dock", "Menu des applis et Dock"),
        "Умные функции и виджеты" to arrayOf("Smart features & widgets", "Розумні функції та віджети", "Funciones inteligentes y widgets", "Smarte Funktionen & Widgets", "Fonctions intelligentes et widgets"),
        "Конфиденциальность и безопасность" to arrayOf("Privacy & security", "Конфіденційність і безпека", "Privacidad y seguridad", "Datenschutz & Sicherheit", "Confidentialité et sécurité"),
        "Система и резервное копирование" to arrayOf("System & backup", "Система та резервне копіювання", "Sistema y copia de seguridad", "System & Sicherung", "Système et sauvegarde"),
        "Иконки" to arrayOf("Icons", "Іконки", "Iconos", "Symbole", "Icônes"),
        "О телефоне" to arrayOf("About phone", "Про телефон", "Acerca del teléfono", "Über das Telefon", "À propos du téléphone"),
        "Язык" to arrayOf("Language", "Мова", "Idioma", "Sprache", "Langue"),
        "— Пусто —" to arrayOf("— Empty —", "— Порожньо —", "— Vacío —", "— Leer —", "— Vide —"),
        "Слот" to arrayOf("Slot", "Слот", "Ranura", "Platz", "Emplacement"),
        "Док-бар" to arrayOf("Dock", "Док-панель", "Dock", "Dock", "Dock"),
        "Внешний вид" to arrayOf("Appearance", "Вигляд", "Apariencia", "Darstellung", "Apparence"),
        "Показывать док-бар" to arrayOf("Show dock", "Показувати док-панель", "Mostrar dock", "Dock anzeigen", "Afficher le dock"),
        "Подложка" to arrayOf("Background", "Підкладка", "Fondo", "Hintergrund", "Arrière-plan"),
        "Приложения в доке" to arrayOf("Apps in dock", "Застосунки в доці", "Apps en el dock", "Apps im Dock", "Applis dans le dock"),
        "Пусто" to arrayOf("Empty", "Порожньо", "Vacío", "Leer", "Vide"),
        "Форма иконок" to arrayOf("Icon shape", "Форма іконок", "Forma de iconos", "Symbolform", "Forme des icônes"),
        "Набор иконок" to arrayOf("Icon pack", "Набір іконок", "Paquete de iconos", "Symbolpaket", "Pack d'icônes"),
        "Без набора" to arrayOf("No pack", "Без набору", "Sin paquete", "Kein Paket", "Aucun pack"),
        "Наборы не найдены. Установите набор иконок (Nova, ADW, Apex, Go) из Google Play, он появится здесь." to arrayOf(
            "No icon packs found. Install an icon pack (Nova, ADW, Apex, Go) from Google Play and it will appear here.",
            "Набори не знайдено. Встановіть набір іконок (Nova, ADW, Apex, Go) з Google Play, і він з'явиться тут.",
            "No se encontraron paquetes. Instala un paquete de iconos (Nova, ADW, Apex, Go) desde Google Play y aparecerá aquí.",
            "Keine Pakete gefunden. Installiere ein Symbolpaket (Nova, ADW, Apex, Go) aus Google Play, dann erscheint es hier.",
            "Aucun pack trouvé. Installez un pack d'icônes (Nova, ADW, Apex, Go) depuis Google Play, il apparaîtra ici."
        ),
        "Размер и подписи" to arrayOf("Size & labels", "Розмір і підписи", "Tamaño y etiquetas", "Größe & Beschriftung", "Taille et libellés"),
        "Размер иконок" to arrayOf("Icon size", "Розмір іконок", "Tamaño de iconos", "Symbolgröße", "Taille des icônes"),
        "Подписи под иконками" to arrayOf("Icon labels", "Підписи під іконками", "Etiquetas de iconos", "Symbolbeschriftung", "Libellés des icônes"),
        "Размер подписей" to arrayOf("Label size", "Розмір підписів", "Tamaño de etiquetas", "Beschriftungsgröße", "Taille des libellés"),
        "Системная" to arrayOf("System", "Системна", "Sistema", "System", "Système"),
        "Круг" to arrayOf("Circle", "Коло", "Círculo", "Kreis", "Cercle"),
        "Сквиркл" to arrayOf("Squircle", "Сквіркл", "Squircle", "Squircle", "Squircle"),
        "Скруглённая" to arrayOf("Rounded", "Округла", "Redondeada", "Abgerundet", "Arrondie"),
        "Квадрат" to arrayOf("Square", "Квадрат", "Cuadrado", "Quadrat", "Carré"),
        "Слеза" to arrayOf("Teardrop", "Крапля", "Gota", "Tropfen", "Goutte"),
        "Лист" to arrayOf("Leaf", "Листок", "Hoja", "Blatt", "Feuille"),
        "Готово" to arrayOf("Done", "Готово", "Listo", "Fertig", "Terminé"),
        "Обои" to arrayOf("Wallpaper", "Шпалери", "Fondos", "Hintergrund", "Fonds d'écran"),
        "Главная" to arrayOf("Home", "Головна", "Inicio", "Start", "Accueil"),
        "Главная страница" to arrayOf("Home page", "Головна сторінка", "Página de inicio", "Startseite", "Page d'accueil"),
        "Виджеты" to arrayOf("Widgets", "Віджети", "Widgets", "Widgets", "Widgets"),
        "Виджеты: в следующей версии" to arrayOf("Widgets: next version", "Віджети: у наступній версії", "Widgets: próxima versión", "Widgets: in der nächsten Version", "Widgets : prochaine version"),
        "Название устройства" to arrayOf("Device name", "Назва пристрою", "Nombre del dispositivo", "Gerätename", "Nom de l'appareil"),
        "Память" to arrayOf("Storage", "Пам'ять", "Almacenamiento", "Speicher", "Stockage"),
        "Версия ОС" to arrayOf("OS version", "Версія ОС", "Versión del SO", "OS-Version", "Version de l'OS"),
        "Версия Android" to arrayOf("Android version", "Версія Android", "Versión de Android", "Android-Version", "Version d'Android"),
        "Обновление безопасности" to arrayOf("Security update", "Оновлення безпеки", "Actualización de seguridad", "Sicherheitsupdate", "Mise à jour de sécurité"),
        "Подробная информация и характеристики" to arrayOf("Detailed info and specs", "Докладна інформація та характеристики", "Información detallada y especificaciones", "Detaillierte Infos und Spezifikationen", "Informations détaillées et caractéristiques"),
        "Системный" to arrayOf("System", "Системна", "Sistema", "System", "Système"),
        "Язык применяется ко всему лаунчеру" to arrayOf("Language applies to the whole launcher", "Мова застосовується до всього лаунчера", "El idioma se aplica a todo el launcher", "Die Sprache gilt für den gesamten Launcher", "La langue s'applique à tout le launcher")
    )
}
