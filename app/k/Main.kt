package x

import android.app.Activity
import android.animation.Animator
import android.animation.ArgbEvaluator
import kotlin.math.pow
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.ActivityOptions
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.animation.AccelerateDecelerateInterpolator
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import java.util.concurrent.Executors
import android.graphics.Outline
import android.graphics.PorterDuff
import android.graphics.Rect
import android.view.ViewOutlineProvider
import android.view.animation.PathInterpolator
import android.view.animation.LinearInterpolator
import android.view.PixelCopy
import android.os.Handler
import android.os.Looper
import android.widget.PopupMenu
import android.provider.MediaStore
import android.content.pm.PackageManager
import android.text.Editable
import android.text.TextWatcher
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.recyclerview.widget.GridLayoutManager
import kotlin.math.abs
import android.graphics.Typeface

class App(val label: String, val icon: Drawable, val pkg: String, val intent: Intent)

@Suppress("DEPRECATION")
class Main : Activity() {

    private val COLS = 4          // колонки
    private val ROWS = 6          // строки
    private val PER = COLS * ROWS      // иконок на странице

    private var all = listOf<App>()
    private var apps = listOf<App>()
    private val hidden = HashSet<String>()
    private var edit = false
    private var first = true
    private var acc = 1f

    private lateinit var frame: FrameLayout
    private lateinit var root: LinearLayout
    private var card: FrameLayout? = null
    private var cardIcon: ImageView? = null
    private var cardAnim: ValueAnimator? = null
    private var cardTime = 0L
    private val rIcon = IntArray(4)   // x, y, ширина, высота иконки-источника
    private var blob: View? = null
    private var blobAnim: ValueAnimator? = null
    private var blobTime = 0L
    private var bx = 0f
    private var by = 0f
    private var rad = 1f
    private var iv = ""
    private var ik = ""
    private lateinit var hd: LinearLayout
    private lateinit var bar: LinearLayout
    private lateinit var pager: ViewPager2
    private lateinit var dots: LinearLayout
    private lateinit var dock: LinearLayout
    private var dockApps = listOf<App>()
    private var dv = ""

    // док: список пакетов через запятую ("dock"), включён ли ("dk")
    private fun dockPk() = (sp.getString("dock", "") ?: "").split(",").filter { it.isNotEmpty() }
    private fun dockOn() = sp.gi("dk", 1) == 1
    private val bg = Executors.newSingleThreadExecutor()
    private val sp by lazy { getSharedPreferences("p", 0) }

    private val rx = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = load()
    }

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()

    // настройки анимаций (экран «Анимации»)
    private fun ap() = sp.getInt("ap", 60)                  // пауза перед запуском, мс
    private fun ar() = sp.getInt("ar", 100) / 100f           // множитель скругления
    private fun ms(v: Long) = (v / (sp.getInt("as", 100) / 100f)).toLong()   // скорость

    // ---------- щипок ----------

    private val sd by lazy {
        ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(d: ScaleGestureDetector): Boolean {
                acc = 1f
                return true
            }

            override fun onScale(d: ScaleGestureDetector): Boolean {
                if (drawer != null) return true
                acc *= d.scaleFactor
                if (!edit) {
                    // рабочий стол плавно «отъезжает» вслед за пальцами
                    val k = ((1f - acc) / .2f).coerceIn(0f, 1f)
                    val s = 1f - .12f * k
                    pager.animate().cancel()
                    pager.scaleX = s
                    pager.scaleY = s
                    if (acc < .8f) { setEdit(true); acc = 1f }
                } else if (acc > 1.25f) { setEdit(false); acc = 1f }
                return true
            }

            override fun onScaleEnd(d: ScaleGestureDetector) {
                if (!edit) pager.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(200).start()
            }
        })
    }

    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        sd.onTouchEvent(e)
        swipe(e)
        return super.dispatchTouchEvent(e)
    }

    // ---------- меню приложений (свайп вверх) ----------

    private var drawer: FrameLayout? = null
    private var drawerList: RecyclerView? = null
    private var dItems = listOf<App>()
    private var sy = 0f
    private var sx = 0f
    private var track = false
    private var topAtDown = false

    private fun swipe(e: MotionEvent) {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                sy = e.rawY; sx = e.rawX; track = true
                topAtDown = drawerList?.canScrollVertically(-1) == false
            }
            MotionEvent.ACTION_POINTER_DOWN -> track = false
            MotionEvent.ACTION_MOVE -> if (track) {
                val dy = e.rawY - sy
                val dx = e.rawX - sx
                if (abs(dy) > 90.dp() && abs(dy) > abs(dx) * 1.6f) {
                    track = false
                    if (dy < 0 && drawer == null && !edit && card == null && sp.gi("am", 0) == 1) openDrawer()
                    else if (dy > 0 && drawer != null && topAtDown) closeDrawer()
                }
            }
        }
    }

    private fun openDrawer() {
        root.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        val src = all.filter { it.pkg !in hidden }.sortedBy { it.label.lowercase() }
        dItems = src
        val ad = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = dItems.size
            override fun onCreateViewHolder(p: ViewGroup, t: Int): RecyclerView.ViewHolder {
                val c = Cell().apply {
                    layoutParams = RecyclerView.LayoutParams(-1, -2)
                    setPadding(0, 10.dp(), 0, 10.dp())
                }
                return object : RecyclerView.ViewHolder(c) {}
            }
            override fun onBindViewHolder(h: RecyclerView.ViewHolder, p: Int) = (h.itemView as Cell).bind(dItems[p])
        }
        val search = EditText(this).apply {
            hint = tr("Поиск приложений")
            setHintTextColor(0x99FFFFFF.toInt())
            setTextColor(Color.WHITE)
            textSize = 16f
            setSingleLine(true)
            setPadding(20.dp(), 12.dp(), 20.dp(), 12.dp())
            background = GradientDrawable().apply { cornerRadius = 24.dp().toFloat(); setColor(0x26FFFFFF) }
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(t: Editable?) {
                    val q = t.toString().trim().lowercase()
                    dItems = if (q.isEmpty()) src else src.filter { it.label.lowercase().contains(q) }
                    ad.notifyDataSetChanged()
                }
                override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
                override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
            })
        }
        val list = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@Main, COLS)
            adapter = ad
            overScrollMode = View.OVER_SCROLL_NEVER
            clipToPadding = false
        }
        drawerList = list
        val dr = FrameLayout(this).apply {
            setBackgroundColor(0xE60E0E12.toInt())
            isClickable = true
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(search, LinearLayout.LayoutParams(-1, -2).apply { setMargins(18.dp(), 8.dp(), 18.dp(), 10.dp()) })
                addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
            }, FrameLayout.LayoutParams(-1, -1))
            setOnApplyWindowInsetsListener { v, i ->
                v.setPadding(0, i.systemWindowInsetTop + 8.dp(), 0, 0)
                list.setPadding(8.dp(), 0, 8.dp(), i.systemWindowInsetBottom + 12.dp())
                i
            }
            alpha = 0f
            translationY = 60.dp().toFloat()
        }
        drawer = dr
        frame.addView(dr, FrameLayout.LayoutParams(-1, -1))
        dr.requestApplyInsets()
        dr.animate().alpha(1f).translationY(0f).setDuration(260).setInterpolator(DecelerateInterpolator(2f)).start()
        root.animate().scaleX(.93f).scaleY(.93f).alpha(0f).setDuration(260).start()
    }

    private fun closeDrawer() {
        val dr = drawer ?: return
        drawer = null
        drawerList = null
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(dr.windowToken, 0)
        dr.animate().alpha(0f).translationY(60.dp().toFloat()).setDuration(220)
            .withEndAction { frame.removeView(dr) }.start()
        root.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(240).start()
    }

    // ---------- жизненный цикл ----------

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Tr.init(this)
        built = Tr.code
        hidden.addAll(sp.getStringSet("h", emptySet())!!)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        pager = ViewPager2(this).apply {
            adapter = Pg()
            setPageTransformer(pageAnim())
            offscreenPageLimit = 1
            (getChildAt(0) as RecyclerView).overScrollMode = View.OVER_SCROLL_NEVER
            registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(p: Int) = mark(p)
            })
        }
        dots = LinearLayout(this).apply { gravity = Gravity.CENTER }

        // док-панель
        dock = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(6.dp(), 10.dp(), 6.dp(), 10.dp())
            background = Glass.dock(sp, resources.displayMetrics.density)
        }

        // верхняя панель: «Готово»
        hd = LinearLayout(this).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            visibility = View.GONE
            addView(TextView(context).apply {
                text = tr("Готово")
                textSize = 18f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(24.dp(), 10.dp(), 24.dp(), 10.dp())
                background = GradientDrawable().apply { cornerRadius = 40.dp().toFloat(); setColor(0xFF2F80FF.toInt()) }
                setOnClickListener { setEdit(false) }
            }, LinearLayout.LayoutParams(-2, -2).apply { setMargins(0, 0, 20.dp(), 0) })
        }

        // нижняя панель: Обои / Главная / Виджеты / Настройки
        bar = LinearLayout(this).apply {
            visibility = View.GONE
            setPadding(8.dp(), 12.dp(), 8.dp(), 12.dp())
            val l = LinearLayout.LayoutParams(0, -2, 1f)
            addView(btn(0, tr("Обои")) {
                try { startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null)) } catch (e: Exception) {}
            }, l)
            addView(btn(1, tr("Главная")) {
                sp.edit().putInt("home", pager.currentItem).apply()
                Toast.makeText(context, tr("Главная страница") + ": ${pager.currentItem + 1}", Toast.LENGTH_SHORT).show()
            }, l)
            addView(btn(2, tr("Виджеты")) {
                Toast.makeText(context, tr("Виджеты: в следующей версии"), Toast.LENGTH_SHORT).show()
            }, l)
            addView(btn(3, tr("Настройки")) {
                openCfg(it)
            }, l)
        }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(hd, LinearLayout.LayoutParams(-1, 56.dp()))
            addView(pager, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(dots, LinearLayout.LayoutParams(-1, 28.dp()))
            addView(dock, LinearLayout.LayoutParams(-1, -2).apply { setMargins(12.dp(), 0, 12.dp(), 4.dp()) })
            addView(bar, LinearLayout.LayoutParams(-1, -2))
            setOnApplyWindowInsetsListener { v, i ->
                v.setPadding(0, i.systemWindowInsetTop + 8.dp(), 0, i.systemWindowInsetBottom + 8.dp())
                i
            }
        }
        frame = FrameLayout(this).apply { addView(root, FrameLayout.LayoutParams(-1, -1)) }
        setContentView(frame)

        registerReceiver(rx, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        })
        Shz.start()
        load()
    }

    private var built = ""

    override fun onResume() {
        super.onResume()
        if (Tr.want(this) != built) { Tr.reload(this); recreate(); return }
        // список скрытых приложений мог измениться («Безопасность и конфиденциальность»)
        if (!edit) {
            val hs = sp.getStringSet("h", emptySet())!!
            if (hs != hidden) {
                hidden.clear()
                hidden.addAll(hs)
                refresh()
            }
        }
        // настройки «Иконки» могли измениться
        val k = "${sp.getInt("is", 52)}/${sp.getInt("ts", 11)}/${sp.getInt("tl", 1)}"
        if (k != iv) {
            iv = k
            pager.adapter?.notifyDataSetChanged()
            buildDock()
        }
        // анимация пролистывания и шрифт
        animMode = sp.gi("pa", 0)
        val f = Fnt.key(this)
        if (fk == null) fk = f
        else if (f != fk) { fk = f; recreate(); return }
        // жидкое стекло дока
        val g = Glass.key(sp)
        if (g != gk) {
            gk = g
            dock.background = Glass.dock(sp, resources.displayMetrics.density)
        }
        // меню приложений выключили
        if (sp.gi("am", 0) == 0) closeDrawer()
        // настройки дока могли измениться
        val d = "${dockOn()}/${sp.getString("dock", "")}"
        if (d != dv) {
            val firstRun = dv.isEmpty()
            dv = d
            if (!firstRun) refresh()
        }
        // форма иконок / икон-пак изменились: перечитываем иконки
        val sk = "${sp.getInt("ish", 0)}/${sp.getString("ipk", "")}/${sp.gi("so", 1)}/${sp.gi("sm", 0)}"
        if (sk != ik) {
            val firstRun = ik.isEmpty()
            ik = sk
            if (!firstRun) load()
        }
        // приложение закрылось: карточка сворачивается обратно в иконку
        if (card != null) {
            val dt = SystemClock.uptimeMillis() - cardTime
            when {
                dt > 120_000 -> removeCard()
                // приложение реально было на экране (лаунчер останавливался) -> сворачиваем
                gone -> { gone = false; collapse(0, true) }
                // запуск не удался: через 2 с карточка сворачивается сама
                dt > 2000 -> collapse(0)
                // иначе это ложный onResume посреди запуска — не трогаем карточку
            }
        }
        if (blob != null) {
            if (SystemClock.uptimeMillis() - blobTime > 120_000) removeBlob() else collapseBlob(100)
        }
    }

    private var gone = false
    private var gk = ""
    private var animMode = 0
    private var fk: String? = null

    // анимация пролистывания экранов («Внешний вид и персонализация»)
    private fun pageAnim() = ViewPager2.PageTransformer { v, pos ->
        v.translationX = 0f; v.scaleX = 1f; v.scaleY = 1f; v.alpha = 1f; v.rotationY = 0f
        v.pivotX = v.width / 2f; v.pivotY = v.height / 2f
        val a = abs(pos)
        when (animMode) {
            1 -> if (a < 1f) {
                val s = 1f - .18f * a
                v.scaleX = s; v.scaleY = s; v.alpha = 1f - .6f * a
            }
            2 -> if (pos > 0f && pos < 1f) {
                v.alpha = 1f - pos
                v.translationX = -pos * v.width
                val s = .78f + .22f * (1f - pos)
                v.scaleX = s; v.scaleY = s
            }
            3 -> if (a < 1f) {
                v.cameraDistance = 9000f * resources.displayMetrics.density
                v.pivotX = if (pos < 0f) v.width.toFloat() else 0f
                v.rotationY = 90f * pos
            }
        }
    }

    override fun onStop() {
        if (card != null) gone = true
        super.onStop()
    }

    override fun onNewIntent(i: Intent?) {
        super.onNewIntent(i)
        if (i?.hasCategory(Intent.CATEGORY_HOME) == true) {
            cancelLaunch()
            if (drawer != null) closeDrawer()
            else if (edit) setEdit(false) else pager.setCurrentItem(sp.getInt("home", 0), true)
        }
    }

    override fun onBackPressed() {
        if (drawer != null) closeDrawer()
        else if (edit) setEdit(false)
        else if (pager.currentItem != 0) pager.setCurrentItem(0, true)
    }

    override fun onDestroy() {
        unregisterReceiver(rx)
        bg.shutdown()
        super.onDestroy()
    }

    // ---------- режим редактирования ----------

    private fun setEdit(on: Boolean) {
        if (edit == on) return
        edit = on
        if (on) root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        else sp.edit().putStringSet("h", HashSet(hidden)).apply()

        hd.visibility = if (on) View.VISIBLE else View.GONE
        bar.visibility = if (on) View.VISIBLE else View.GONE
        if (on) {
            bar.alpha = 0f
            bar.translationY = 40.dp().toFloat()
            bar.animate().alpha(1f).translationY(0f).setDuration(240).start()
            hd.alpha = 0f
            hd.animate().alpha(1f).setDuration(240).start()
        }
        val sc = if (on) .88f else 1f
        pager.animate().scaleX(sc).scaleY(sc).setStartDelay(0).setDuration(260)
            .setInterpolator(DecelerateInterpolator()).start()
        refresh()
    }

    private fun refresh() {
        val vis = all.filter { it.pkg !in hidden }
        dockApps = if (dockOn()) dockPk().mapNotNull { p -> vis.firstOrNull { it.pkg == p } }.take(COLS) else emptyList()
        val inDock = dockApps.map { it.pkg }.toSet()
        apps = if (edit) all else vis.filter { it.pkg !in inDock }
        pager.adapter!!.notifyDataSetChanged()
        buildDots()
        buildDock()
    }

    // ---------- док ----------

    private fun buildDock() {
        dock.removeAllViews()
        dock.visibility = if (edit || dockApps.isEmpty()) View.GONE else View.VISIBLE
        dockApps.forEach { a ->
            val c = Cell()
            c.bind(a, true)
            dock.addView(c, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    private fun toggleDock(a: App) {
        val d = dockPk().filter { p -> all.any { it.pkg == p } }.toMutableList()
        if (!d.remove(a.pkg)) {
            if (d.size >= COLS) {
                Toast.makeText(this, tr("Док заполнен"), Toast.LENGTH_SHORT).show()
                return
            }
            d += a.pkg
        }
        sp.edit().putString("dock", d.joinToString(",")).apply()
        dv = "${dockOn()}/${d.joinToString(",")}"
        refresh()
    }

    // долгое нажатие: в док / из дока, сведения о приложении
    private fun menu(a: App, v: View) {
        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        PopupMenu(this, v).apply {
            menu.add(0, 1, 0, if (a.pkg in dockPk()) tr("Убрать из дока") else tr("Добавить в док"))
            menu.add(0, 2, 1, tr("О приложении"))
            setOnMenuItemClickListener {
                if (it.itemId == 1) toggleDock(a) else info(a)
                true
            }
            show()
        }
    }

    // ---------- данные ----------

    // сортировка из «Внешний вид и персонализация»: выкл / по алфавиту / по цвету иконки
    private fun sortApps(l: List<App>): List<App> {
        if (sp.gi("so", 1) == 0) return l
        if (sp.gi("sm", 0) == 0) return l.sortedBy { it.label.lowercase() }
        val hsv = FloatArray(3)
        val k = HashMap<App, Triple<Int, Float, String>>()
        l.forEach { a ->
            Color.colorToHSV(avg(a), hsv)
            // цветные — по тону, серые/белые/чёрные — в конце, от светлых к тёмным
            k[a] = if (hsv[1] < .18f || hsv[2] < .18f) Triple(1, 1f - hsv[2], a.label.lowercase())
            else Triple(0, hsv[0], a.label.lowercase())
        }
        return l.sortedWith(compareBy<App>({ k[it]!!.first }, { k[it]!!.second }, { k[it]!!.third }))
    }

    private fun load() = bg.execute {
        val pm = packageManager
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val shape = sp.getInt("ish", 0)
        val pk = sp.getString("ipk", "") ?: ""
        val pack = if (pk.isNotEmpty()) Shp.openPack(pm, pk) else null
        val list = pm.queryIntentActivities(q, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map {
                val p = it.activityInfo.packageName
                App(
                    it.loadLabel(pm).toString(), Shp.icon(this, pm, it, shape, pack), p,
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        .setClassName(p, it.activityInfo.name)
                )
            }
            .let { sortApps(it) }
        // первый запуск: док по умолчанию — телефон, сообщения, браузер, камера
        if (!sp.contains("dock")) {
            val def = listOf(
                Intent(Intent.ACTION_DIAL),
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
                Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            ).mapNotNull {
                try { pm.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName } catch (e: Exception) { null }
            }.filter { p -> p != "android" && list.any { it.pkg == p } }.distinct()
            sp.edit().putString("dock", def.joinToString(",")).apply()
        }
        runOnUiThread {
            all = list
            refresh()
            if (first) {
                first = false
                pager.setCurrentItem(minOf(sp.getInt("home", 0), pager.adapter!!.itemCount - 1), false)
            }
        }
    }

    // ---------- запуск с анимацией ----------

    private fun launch(a: App, src: View) {
        expand(a, src)
        // системной анимации нет: приложение стартует, когда карточка уже почти на весь экран
        val o = ActivityOptions.makeCustomAnimation(this, 0, 0)
        val r = Runnable {
            pend = null
            try {
                startActivity(
                    Intent(a.intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
                    o.toBundle()
                )
            } catch (e: Exception) {
                collapse(0)
            }
        }
        pend = r
        frame.postDelayed(r, ms(230) + ap().toLong())
    }

    private var pend: Runnable? = null

    // вышли (домой / в другое окно) раньше, чем приложение успело запуститься: не запускаем
    private fun cancelLaunch() {
        val r = pend ?: return
        frame.removeCallbacks(r)
        pend = null
        collapse(0)
    }

    override fun onPause() {
        cancelLaunch()
        super.onPause()
    }

    // ---------- карточка: иконка -> экран -> иконка ----------

    private fun avg(a: App): Int = try {
        val d = a.icon.constantState!!.newDrawable().mutate()
        val n = 8
        val bm = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, n, n)
        d.draw(Canvas(bm))
        var r = 0; var g = 0; var b = 0; var c = 0
        for (x in 0 until n) for (y in 0 until n) {
            val px = bm.getPixel(x, y)
            if (Color.alpha(px) > 128) { r += Color.red(px); g += Color.green(px); b += Color.blue(px); c++ }
        }
        if (c == 0) 0xFF2A2A2A.toInt() else Color.rgb(r / c, g / c, b / c)
    } catch (e: Exception) {
        0xFF2A2A2A.toInt()
    }

    private val clipR = Rect()
    private var curT = 0f
    private var srcV: View? = null
    private var clipRad = 0f
    private var blurV: ImageView? = null
    private var cst = 0   // вид карточки: 0 цвет+лого, 1 белая+лого, 2 белая без лого, 3 растягивание иконки

    // иконка внутри карточки. cx, cy — центр, w, h — размер карточки, k — рост (0 иконка … 1 экран)
    private fun cardIc(ic: ImageView, cx: Float, cy: Float, w: Float, h: Float, k: Float) {
        if (cst == 3) {
            ic.scaleX = w / rIcon[2]
            ic.scaleY = h / rIcon[3]
            ic.alpha = 1f
        } else {
            val sc = 1f + 40.dp() * k / rIcon[2]
            ic.scaleX = sc
            ic.scaleY = sc
            ic.alpha = if (cst == 2) 1f - (k / .3f).coerceIn(0f, 1f) else 1f
        }
        ic.translationX = cx - rIcon[2] / 2f
        ic.translationY = cy - rIcon[3] / 2f
    }

    // карточка всегда во весь экран; растёт только вырез (outline) и масштаб иконки —
    // никаких layout-проходов на каждый кадр
    private fun place(t: Float) {
        val c = card ?: return
        val ic = cardIcon ?: return
        val fw = frame.width.toFloat()
        val fh = frame.height.toFloat()
        val w = rIcon[2] + (fw - rIcon[2]) * t
        val h = rIcon[3] + (fh - rIcon[3]) * t
        val l = rIcon[0] * (1 - t)
        val tp = rIcon[1] * (1 - t)
        clipR.set(l.toInt(), tp.toInt(), (l + w).toInt(), (tp + h).toInt())
        clipRad = (rIcon[2] * .22f * (1 - t) + 44.dp() * t) * rad
        c.invalidateOutline()
        cardIc(ic, l + w / 2, tp + h / 2, w, h, t)
        curT = t
        c.background.alpha = (((t / .3f).coerceAtMost(1f)) * 255).toInt()
        homeFx(t)
    }

    // как в iOS: рабочий стол уменьшается и «размывается». Размытие — один раз снятый
    // уменьшенный снимок (билинейное увеличение = мягкий блюр), на кадр меняются только alpha/scale
    private fun homeFx(t: Float) {
        val sc = 1f - .08f * t
        root.scaleX = sc
        root.scaleY = sc
        blurV?.let { it.scaleX = sc; it.scaleY = sc; it.alpha = t }
    }

    // Размытие фона. Снимок окна делает GPU асинхронно (PixelCopy), затем он уменьшается
    // примерно в 24 раза, размывается на крошечной картинке (45×100 px — это доли миллисекунды)
    // и растягивается обратно. Получается очень сильный блюр, а на кадр анимации
    // меняются только alpha/scale одной картинки — FPS не страдает. Выключается в «Анимациях».
    private fun snapshot() {
        if (sp.getInt("ab", 1) == 0) return
        try {
            val bm = Bitmap.createBitmap(frame.width / 8, frame.height / 8, Bitmap.Config.ARGB_8888)
            PixelCopy.request(window, bm, { r ->
                if (r != PixelCopy.SUCCESS || card == null) return@request
                val v = ImageView(this).apply {
                    setImageBitmap(strongBlur(bm))
                    scaleType = ImageView.ScaleType.FIT_XY
                    setColorFilter(0xFF8A8A8A.toInt(), PorterDuff.Mode.MULTIPLY)
                    alpha = 0f
                }
                frame.addView(v, maxOf(frame.indexOfChild(card), 0), FrameLayout.LayoutParams(-1, -1))
                blurV = v
                homeFx(curT)
            }, Handler(Looper.getMainLooper()))
        } catch (e: Throwable) { blurV = null }
    }

    private fun strongBlur(src: Bitmap): Bitmap {
        val w = maxOf(8, src.width / 3)
        val h = maxOf(8, src.height / 3)
        val tiny = Bitmap.createScaledBitmap(src, w, h, true)
        var a = IntArray(w * h)
        tiny.getPixels(a, 0, w, 0, 0, w, h)
        var t = IntArray(w * h)
        for (n in 0 until 3) {            // 3 прохода по рамке ≈ гауссово размытие
            boxPass(a, t, w, h, true)
            boxPass(t, a, w, h, false)
        }
        val o = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        o.setPixels(a, 0, w, 0, 0, w, h)
        return o
    }

    private fun boxPass(src: IntArray, dst: IntArray, w: Int, h: Int, horiz: Boolean) {
        val r = 3
        val n = if (horiz) w else h
        val m = if (horiz) h else w
        for (j in 0 until m) {
            for (i in 0 until n) {
                var ra = 0; var ga = 0; var ba = 0
                for (k in -r..r) {
                    val ii = (i + k).coerceIn(0, n - 1)
                    val p = if (horiz) src[j * w + ii] else src[ii * w + j]
                    ra += (p shr 16) and 255
                    ga += (p shr 8) and 255
                    ba += p and 255
                }
                val c = 2 * r + 1
                val q = (0xFF shl 24) or ((ra / c) shl 16) or ((ga / c) shl 8) or (ba / c)
                if (horiz) dst[j * w + i] = q else dst[i * w + j] = q
            }
        }
    }

    private val iosEase = PathInterpolator(.32f, .72f, 0f, 1f)

    private fun go(from: Float, to: Float, ms: Long, delay: Long, ip: android.animation.TimeInterpolator, end: () -> Unit) {
        cardAnim?.cancel()
        cardAnim = ValueAnimator.ofFloat(from, to).apply {
            duration = ms
            startDelay = delay
            interpolator = ip
            addUpdateListener { place(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                var off = false
                override fun onAnimationCancel(a: Animator) { off = true }
                override fun onAnimationEnd(a: Animator) { if (!off) end() }
            })
            start()
        }
    }

    private fun expand(a: App, src: View) {
        removeCard()
        gone = false
        rad = ar()
        cst = sp.gi("acs", 0)
        val loc = IntArray(2)
        src.getLocationInWindow(loc)
        rIcon[0] = loc[0]; rIcon[1] = loc[1]; rIcon[2] = src.width; rIcon[3] = src.height
        srcV = src
        src.alpha = 0f          // настоящая иконка исчезает: вместо неё летит карточка
        snapshot()              // снимок без неё
        val ic = ImageView(this).apply {
            setImageDrawable(a.icon)
            if (cst == 3) scaleType = ImageView.ScaleType.FIT_XY
        }
        val c = FrameLayout(this).apply {
            background = GradientDrawable().apply { setColor(if (cst == 1 || cst == 2) Color.WHITE else avg(a)); alpha = 0 }
            addView(ic, FrameLayout.LayoutParams(src.width, src.height, Gravity.TOP or Gravity.START))
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) { o.setRoundRect(clipR, clipRad) }
            }
            clipToOutline = true
        }
        frame.addView(c, FrameLayout.LayoutParams(-1, -1))
        card = c
        cardIcon = ic
        cardTime = SystemClock.uptimeMillis()
        place(0f)
        go(0f, 1f, ms(440), 0, iosEase) {}
    }

    private fun collapse(delay: Long, fly: Boolean = false) {
        if (card == null) return
        cardAnim?.cancel()
        if (fly) { flyBack(delay); return }
        go(curT, 0f, ms(460), delay, iosEase) { removeCard() }
    }

    // ---------- возврат: окно отпускается там, где ушёл палец, и летит по дуге в иконку ----------

    private var fx = -1f   // точка отпускания, доля ширины (-1 = неизвестно)
    private var fy = -1f

    private fun flyBack(delay: Long) {
        val fresh = SystemClock.uptimeMillis() - Shz.upT < 2500 && Shz.upX >= 0f
        fx = if (fresh) Shz.upX else -1f
        fy = if (fresh) Shz.upY else -1f
        placeFly(0f)
        cardAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ms(480)
            startDelay = delay
            interpolator = LinearInterpolator()
            addUpdateListener { placeFly(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                var off = false
                override fun onAnimationCancel(a: Animator) { off = true }
                override fun onAnimationEnd(a: Animator) { if (!off) removeCard() }
            })
            start()
        }
    }

    // одно непрерывное движение без остановок: окно сжимается и летит из центра экрана в иконку
    // по кривой, которую «тянет» к точке, где отпущен палец
    private val flyEase = PathInterpolator(.3f, .65f, .2f, 1f)

    private fun placeFly(u: Float) {
        val c = card ?: return
        val ic = cardIcon ?: return
        val fw = frame.width.toFloat()
        val fh = frame.height.toFloat()
        // хвост кривой почти неподвижен: добиваем движение чуть раньше
        val e = (flyEase.getInterpolation(u) / .995f).coerceAtMost(1f)
        val z = 1f - (1f - e) * (1f - e)   // размер уменьшается быстрее, чем летит центр
        val sx = (if (fx >= 0f) fx * fw else fw / 2).coerceIn(fw * .15f, fw * .85f)
        val sy = (if (fy >= 0f) fy * fh else fh * .75f).coerceIn(fh * .3f, fh * .9f)
        val ix = rIcon[0] + rIcon[2] / 2f
        val iy = rIcon[1] + rIcon[3] / 2f
        val q = 1f - e
        val cx = q * q * (fw / 2) + 2 * q * e * sx + e * e * ix
        val cy = q * q * (fh / 2) + 2 * q * e * sy + e * e * iy
        val w = fw + (rIcon[2] - fw) * z
        val h = fh + (rIcon[3] - fh) * z
        clipR.set((cx - w / 2).toInt(), (cy - h / 2).toInt(), (cx + w / 2).toInt(), (cy + h / 2).toInt())
        clipRad = ((44.dp() * (1 - z)) + rIcon[2] * .22f * z) * rad
        c.invalidateOutline()
        cardIc(ic, cx, cy, w, h, 1 - z)
        // фон окна растворяется, пока оно ещё заметно больше иконки (иначе остаётся «призрак»)
        c.background.alpha = ((((.78f - z) / .45f).coerceIn(0f, 1f)) * 255).toInt()
        homeFx(1 - z)
    }

    // ---------- настройки: капсула вырастает из кнопки на весь экран ----------
    // (параметры сняты по кадрам видео-макета: старт ~35% x 41% экрана, наклон -17°,
    //  рост с замедлением; ускорено до 0,45 с; цвет чёрный, как экран настроек)

    private fun placeBlob(p: Float) {
        val v = blob ?: return
        val w = frame.width.toFloat()
        val h = frame.height.toFloat()
        val w0 = .352f * w
        val h0 = .407f * h
        val cx = (bx - .186f * w).coerceIn(w0 / 2, w - w0 / 2)
        val cy = (by - .159f * h).coerceIn(h0 / 2, h - h0 / 2)
        val q = 1 - p
        val l = (cx - w0 / 2) * q
        val t = (cy - h0 / 2) * q
        val r = (cx + w0 / 2) + (w - cx - w0 / 2) * p
        val b = (cy + h0 / 2) + (h - cy - h0 / 2) * p
        val lp = v.layoutParams as FrameLayout.LayoutParams
        lp.leftMargin = l.toInt()
        lp.topMargin = t.toInt()
        lp.width = (r - l).toInt()
        lp.height = (b - t).toInt()
        v.layoutParams = lp
        (v.background as GradientDrawable).apply {
            cornerRadius = w0 / 2 * rad * q
            setColor(Color.BLACK)
        }
        v.rotation = -17f * q.pow(1.2f)
        v.alpha = (p / .3f).coerceAtMost(1f)
    }

    private fun animBlob(open: Boolean, ms: Long, delay: Long, end: () -> Unit) {
        blobAnim?.cancel()
        val ip = DecelerateInterpolator(1.1f)
        blobAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ms
            startDelay = delay
            addUpdateListener {
                val x = ip.getInterpolation(it.animatedValue as Float)
                placeBlob(if (open) x else 1 - x)
            }
            addListener(object : AnimatorListenerAdapter() {
                var off = false
                override fun onAnimationCancel(a: Animator) { off = true }
                override fun onAnimationEnd(a: Animator) { if (!off) end() }
            })
            start()
        }
    }

    private fun openCfg(src: View) {
        if (blob != null) return
        rad = ar()
        val loc = IntArray(2)
        src.getLocationInWindow(loc)
        bx = loc[0] + src.width / 2f
        by = loc[1] + src.height / 2f
        val v = View(this).apply {
            background = GradientDrawable().apply { setColor(Color.BLACK) }
            alpha = 0f
        }
        frame.addView(v, FrameLayout.LayoutParams(1, 1))
        blob = v
        blobTime = SystemClock.uptimeMillis()
        animBlob(true, ms(450), 0) {}
        frame.postDelayed({
            try {
                startActivity(
                    Intent(this, Cfg::class.java),
                    ActivityOptions.makeCustomAnimation(this, R.anim.c_in, 0).toBundle()
                )
            } catch (e: Exception) {
                collapseBlob(0)
            }
        }, ap() + 120L)
    }

    private fun collapseBlob(delay: Long) {
        if (blob == null) return
        blobAnim?.cancel()
        placeBlob(1f)
        animBlob(false, ms(300), delay) { removeBlob() }
    }

    private fun removeBlob() {
        blobAnim?.cancel()
        blob?.let { frame.removeView(it) }
        blob = null
    }

    private fun removeCard() {
        cardAnim?.cancel()
        card?.let { frame.removeView(it) }
        blurV?.let { frame.removeView(it) }
        blurV = null
        srcV?.alpha = 1f
        srcV = null
        card = null
        cardIcon = null
        homeFx(0f)
    }

    private fun info(a: App) = try {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${a.pkg}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: Exception) {
    }

    // ---------- индикатор страниц ----------

    private fun buildDots() {
        dots.removeAllViews()
        val n = pager.adapter!!.itemCount
        if (n < 2) return
        repeat(n) {
            val d = View(this).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.WHITE) }
                alpha = .35f
            }
            dots.addView(d, LinearLayout.LayoutParams(6.dp(), 6.dp()).apply { setMargins(4.dp(), 0, 4.dp(), 0) })
        }
        mark(pager.currentItem)
    }

    private fun mark(p: Int) {
        for (i in 0 until dots.childCount) {
            dots.getChildAt(i).animate().alpha(if (i == p) 1f else .35f).setDuration(150).start()
        }
    }

    // ---------- кнопки нижней панели ----------

    inner class Ic(val k: Int) : View(this@Main) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeWidth = 1.6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        override fun onDraw(c: Canvas) {
            val s = width / 24f
            c.scale(s, s)
            when (k) {
                0 -> { // обои
                    c.drawRoundRect(3f, 4f, 21f, 20f, 3f, 3f, p)
                    c.drawCircle(9f, 10f, 1.6f, p)
                    c.drawPath(Path().apply {
                        moveTo(3f, 17f); lineTo(9f, 12f); lineTo(14f, 16f); lineTo(17f, 13f); lineTo(21f, 17f)
                    }, p)
                }
                1 -> { // главная
                    c.drawPath(Path().apply {
                        moveTo(3.5f, 11f); lineTo(12f, 3.5f); lineTo(20.5f, 11f)
                        moveTo(5.5f, 9.5f); lineTo(5.5f, 18f); quadTo(5.5f, 20f, 7.5f, 20f)
                        lineTo(16.5f, 20f); quadTo(18.5f, 20f, 18.5f, 18f); lineTo(18.5f, 9.5f)
                        moveTo(9.5f, 20f); lineTo(9.5f, 15f); quadTo(9.5f, 13.5f, 12f, 13.5f)
                        quadTo(14.5f, 13.5f, 14.5f, 15f); lineTo(14.5f, 20f)
                    }, p)
                }
                2 -> { // виджеты
                    c.drawRoundRect(3f, 4f, 21f, 20f, 3f, 3f, p)
                    c.drawLine(3f, 10f, 21f, 10f, p)
                    c.drawLine(10f, 10f, 10f, 20f, p)
                }
                else -> { // настройки (шестерёнка)
                    val g = Path()
                    for (t in 0 until 8) {
                        for ((d, r) in listOf(-13f to 7.3f, -8f to 9.6f, 8f to 9.6f, 13f to 7.3f)) {
                            val a = Math.toRadians((t * 45 + d).toDouble())
                            val x = 12f + r * Math.cos(a).toFloat()
                            val y = 12f + r * Math.sin(a).toFloat()
                            if (t == 0 && d == -13f) g.moveTo(x, y) else g.lineTo(x, y)
                        }
                    }
                    g.close()
                    c.drawPath(g, p)
                    c.drawCircle(12f, 12f, 3.2f, p)
                }
            }
        }
    }

    private fun btn(k: Int, label: String, f: (View) -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        addView(FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0x33FFFFFF)
                setStroke(1.dp(), 0x33FFFFFF)
            }
            addView(Ic(k), FrameLayout.LayoutParams(24.dp(), 24.dp(), Gravity.CENTER))
        }, LinearLayout.LayoutParams(64.dp(), 64.dp()))
        addView(TextView(context).apply {
            text = label
            textSize = 13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setShadowLayer(4f, 0f, 1f, 0xAA000000.toInt())
            setPadding(0, 8.dp(), 0, 0)
        }, LinearLayout.LayoutParams(-2, -2))
        setOnClickListener { f(this) }
    }

    // ---------- сетка 4x6 ----------

    inner class Cell : LinearLayout(this@Main) {
        val img = ImageView(context)
        val tv = TextView(context)
        val ck = TextView(context)
        private val box = FrameLayout(context)

        init {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            box.addView(img, FrameLayout.LayoutParams(52.dp(), 52.dp(), Gravity.CENTER))
            ck.apply {
                gravity = Gravity.CENTER
                textSize = 13f
                setTextColor(Color.WHITE)
                visibility = GONE
            }
            box.addView(ck, FrameLayout.LayoutParams(22.dp(), 22.dp(), Gravity.TOP or Gravity.END))
            addView(box, LinearLayout.LayoutParams(64.dp(), 58.dp()))
            tv.apply {
                setTextColor(Color.WHITE)
                textSize = 11f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                setShadowLayer(4f, 0f, 1f, 0xAA000000.toInt())
                setPadding(4.dp(), 5.dp(), 4.dp(), 0)
            }
            addView(tv, LinearLayout.LayoutParams(-1, -2))
        }

        override fun setPressed(p: Boolean) {
            super.setPressed(p)
            val s = if (p) .88f else 1f
            animate().scaleX(s).scaleY(s).setDuration(100).start()
        }

        private fun paint(a: App) {
            val h = a.pkg in hidden
            img.alpha = if (h) .5f else 1f
            ck.text = if (h) "✓" else ""
            ck.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                if (h) setColor(0xFF2F80FF.toInt()) else {
                    setColor(0x55000000)
                    setStroke(2.dp(), Color.WHITE)
                }
            }
        }

        // размеры из настроек «Иконки»
        private fun style() {
            val sz = sp.getInt("is", 52).dp()
            val il = img.layoutParams
            il.width = sz
            il.height = sz
            img.layoutParams = il
            val bl = box.layoutParams
            bl.width = sz + 12.dp()
            bl.height = sz + 6.dp()
            box.layoutParams = bl
            val want = Fnt.get(context) ?: Typeface.DEFAULT
            if (tv.typeface != want) tv.typeface = want
            tv.textSize = sp.getInt("ts", 11).toFloat()
            tv.visibility = if (sp.getInt("tl", 1) == 1) VISIBLE else GONE
        }

        fun bind(a: App?, inDock: Boolean = false) {
            if (a == null) {
                visibility = INVISIBLE
                setOnClickListener(null)
                setOnLongClickListener(null)
                return
            }
            visibility = VISIBLE
            style()
            img.setImageDrawable(a.icon)
            tv.text = a.label
            if (inDock) tv.visibility = GONE
            if (edit) {
                ck.visibility = VISIBLE
                paint(a)
                setOnLongClickListener(null)
                setOnClickListener {
                    if (!hidden.remove(a.pkg)) hidden.add(a.pkg)
                    paint(a)
                }
            } else {
                ck.visibility = GONE
                img.alpha = 1f
                setOnClickListener { launch(a, img) }
                setOnLongClickListener { menu(a, this@Cell); true }
            }
        }
    }

    inner class H(page: LinearLayout, val cells: List<Cell>) : RecyclerView.ViewHolder(page)

    inner class Pg : RecyclerView.Adapter<H>() {
        override fun getItemCount() = maxOf(1, (apps.size + PER - 1) / PER)

        override fun onCreateViewHolder(p: ViewGroup, t: Int): H {
            val cells = ArrayList<Cell>()
            val page = LinearLayout(this@Main).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = RecyclerView.LayoutParams(-1, -1)
                setPadding(8.dp(), 0, 8.dp(), 0)
            }
            repeat(ROWS) {
                val row = LinearLayout(this@Main)
                page.addView(row, LinearLayout.LayoutParams(-1, 0, 1f))
                repeat(COLS) {
                    val c = Cell()
                    cells += c
                    row.addView(c, LinearLayout.LayoutParams(0, -1, 1f))
                }
            }
            return H(page, cells)
        }

        override fun onBindViewHolder(h: H, p: Int) {
            h.cells.forEachIndexed { i, c -> c.bind(apps.getOrNull(p * PER + i)) }
        }
    }
}
