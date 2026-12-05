package x

import android.app.Activity
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

// Сам экран блокировки. Показывается поверх системной блокировки, блоки берутся из настроек «lk_*».
// Свайп вверх (или по полосе) — разблокировка: если стоит пароль/отпечаток, система спросит его.
@Suppress("DEPRECATION")
class Lsc : Activity() {

    companion object {
        @Volatile var alive = false
    }

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()
    private val sp by lazy { getSharedPreferences("p", 0) }
    private val hd = Handler(Looper.getMainLooper())

    private lateinit var root: FrameLayout
    private lateinit var content: LinearLayout
    private var clockTv: TextView? = null
    private var dateTv: TextView? = null
    private var batBox: LinearLayout? = null

    // плеер
    private lateinit var player: LinearLayout
    private lateinit var artImg: ImageView
    private lateinit var tTitle: TextView
    private lateinit var tArtist: TextView
    private lateinit var gPause: Gl
    private lateinit var gPlay: Gl
    private var mc: MediaController? = null

    // уведомления
    private lateinit var notif: LinearLayout
    private lateinit var notifTv: TextView

    // фонарик
    private var torchId: String? = null
    private var torchOn = false
    private var torchBg: GradientDrawable? = null
    private var torchGl: Gl? = null

    private fun shown(id: String) = sp.getInt("lk_$id", 1) == 1

    // ---------- значки ----------

    inner class Gl(private val k: Int, private val pct: Int = 0) : View(this@Lsc) {
        var tint = Color.WHITE
        var cut = 0xFF3A3A3E.toInt()
        private val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        private fun tri(x1: Float, x2: Float): Path = Path().apply {
            moveTo(x1, 5.5f); lineTo(x2, 12f); lineTo(x1, 18.5f); close()
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            c.scale(w / 24f, w / 24f)
            f.color = tint
            s.color = tint
            tp.color = tint
            when (k) {
                2 -> { // батарея
                    s.strokeWidth = 2.2f
                    s.alpha = 70
                    c.drawCircle(12f, 12f, 10f, s)
                    s.alpha = 255
                    c.drawArc(RectF(2f, 2f, 22f, 22f), -90f, 360f * pct / 100f, false, s)
                    s.strokeWidth = 1.2f
                    c.drawRoundRect(8.6f, 6.4f, 15f, 9.6f, 0.9f, 0.9f, s)
                    c.drawRect(15.3f, 7.3f, 16f, 8.7f, f)
                    tp.textSize = 5.2f
                    c.drawText("$pct%", 12f, 15.6f, tp)
                }
                4 -> { // колокольчик
                    c.drawPath(Path().apply {
                        moveTo(5.5f, 17.5f); lineTo(7.2f, 15.6f); lineTo(7.2f, 10.8f)
                        cubicTo(7.2f, 6.2f, 16.8f, 6.2f, 16.8f, 10.8f)
                        lineTo(16.8f, 15.6f); lineTo(18.5f, 17.5f); close()
                    }, f)
                    c.drawCircle(12f, 5.4f, 1.1f, f)
                    c.drawCircle(12f, 20.1f, 1.7f, f)
                }
                5 -> { // фонарик
                    c.drawRoundRect(8f, 2.5f, 16f, 7.5f, 1.4f, 1.4f, f)
                    c.drawPath(Path().apply {
                        moveTo(8.8f, 8.6f); lineTo(15.2f, 8.6f); lineTo(14.2f, 21.5f); lineTo(9.8f, 21.5f); close()
                    }, f)
                    f.color = cut
                    c.drawRoundRect(11.1f, 11.2f, 12.9f, 15.2f, 0.9f, 0.9f, f)
                }
                6 -> { // камера
                    c.drawRoundRect(8.6f, 4.6f, 15.4f, 8.8f, 1.6f, 1.6f, f)
                    c.drawRoundRect(3f, 7.2f, 21f, 19.6f, 3f, 3f, f)
                    f.color = cut
                    c.drawCircle(12f, 13.4f, 4.3f, f)
                    f.color = tint
                    c.drawCircle(12f, 13.4f, 2.5f, f)
                }
                7 -> { // назад
                    c.drawPath(tri(11.5f, 3f), f)
                    c.drawPath(tri(21f, 12.5f), f)
                }
                8 -> { // пауза
                    c.drawRoundRect(5.5f, 4f, 10f, 20f, 1.4f, 1.4f, f)
                    c.drawRoundRect(14f, 4f, 18.5f, 20f, 1.4f, 1.4f, f)
                }
                10 -> { // воспроизведение
                    c.drawPath(Path().apply {
                        moveTo(7f, 4.5f); lineTo(19f, 12f); lineTo(7f, 19.5f); close()
                    }, f)
                }
                else -> { // вперёд
                    c.drawPath(tri(3f, 11.5f), f)
                    c.drawPath(tri(12.5f, 21f), f)
                }
            }
        }
    }

    // обложка по умолчанию
    inner class Art : View(this@Lsc) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val r = w * .18f
            c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, w), r, r, Path.Direction.CW) })
            p.shader = LinearGradient(0f, 0f, 0f, w, 0xFF2B1459.toInt(), 0xFFE0489F.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, w, p)
            p.shader = null
            p.color = 0xFFFFB454.toInt()
            c.drawCircle(w / 2f, w * .5f, w * .24f, p)
            p.color = 0xFF1A0B33.toInt()
            c.drawRect(0f, w * .62f, w, w, p)
        }
    }

    // ---------- свайп вверх ----------

    inner class Root : FrameLayout(this@Lsc) {
        private var y0 = 0f
        private var vt: VelocityTracker? = null

        override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    y0 = e.rawY
                    vt?.recycle()
                    vt = VelocityTracker.obtain()
                    vt?.addMovement(e)
                }
                MotionEvent.ACTION_MOVE -> {
                    vt?.addMovement(e)
                    if (y0 - e.rawY > ViewConfiguration.get(context).scaledTouchSlop * 1.5f) return true
                }
            }
            return false
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            vt?.addMovement(e)
            when (e.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    val dy = (y0 - e.rawY).coerceAtLeast(0f)
                    content.translationY = -dy * .9f
                    content.alpha = (1f - dy / (height * .6f)).coerceIn(.25f, 1f)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val t = vt
                    t?.computeCurrentVelocity(1000)
                    val v = -(t?.yVelocity ?: 0f)
                    val dy = y0 - e.rawY
                    t?.recycle()
                    vt = null
                    if (e.actionMasked == MotionEvent.ACTION_UP && (dy > height * .22f || v > 1800f)) unlock()
                    else springBack()
                }
            }
            return true
        }
    }

    private fun springBack() {
        content.animate().translationY(0f).alpha(1f).setDuration(300)
            .setInterpolator(OvershootInterpolator(1.2f)).start()
    }

    private fun unlock() {
        val km = getSystemService(KeyguardManager::class.java)
        if (km.isKeyguardLocked) {
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() { leave() }
                override fun onDismissCancelled() { springBack() }
                override fun onDismissError() { springBack() }
            })
        } else {
            leave()
        }
    }

    private fun leave() {
        content.animate().translationY(-height().toFloat()).alpha(0f).setDuration(220).withEndAction {
            finish()
            overridePendingTransition(0, 0)
        }.start()
    }

    private fun height() = resources.displayMetrics.heightPixels

    // ---------- данные ----------

    private fun tick() {
        val d = Date()
        val loc = Locale(Tr.code)
        val is24 = android.text.format.DateFormat.is24HourFormat(this)
        clockTv?.text = SimpleDateFormat(if (is24) "HH:mm" else "h:mm", loc).format(d)
        var s = SimpleDateFormat("EEEE, d MMMM", loc).format(d)
        if (s.isNotEmpty()) s = s.substring(0, 1).uppercase(loc) + s.substring(1)
        dateTv?.text = s
    }

    private val loop = object : Runnable {
        override fun run() {
            tick()
            hd.postDelayed(this, 10000)
        }
    }

    private fun updBat() {
        val box = batBox ?: return
        val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val lv = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val sc = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (lv >= 0 && sc > 0) lv * 100 / sc else 0
        box.removeAllViews()
        box.addView(Gl(2, pct), LinearLayout.LayoutParams(62.dp(), 62.dp()))
    }

    private val batRx = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = updBat()
    }

    private val userRx = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            finish()
            overridePendingTransition(0, 0)
        }
    }

    private fun paintNotif() {
        val n = Nls.count
        val on = shown("notif") && Nls.granted(this) && n > 0
        notif.visibility = if (on) View.VISIBLE else View.GONE
        if (on) notifTv.text = tr("Уведомления") + ": " + n
    }

    // плеер: активная медиа-сессия
    private val mcb = object : MediaController.Callback() {
        override fun onMetadataChanged(m: MediaMetadata?) = paintPlayer()
        override fun onPlaybackStateChanged(s: PlaybackState?) = paintPlayer()
        override fun onSessionDestroyed() = bindMedia()
    }

    private val sessL = MediaSessionManager.OnActiveSessionsChangedListener { bindMedia() }

    private fun bindMedia() {
        mc?.unregisterCallback(mcb)
        mc = null
        if (Nls.granted(this)) {
            try {
                val l = getSystemService(MediaSessionManager::class.java)
                    .getActiveSessions(ComponentName(this, Nls::class.java))
                mc = l.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                    ?: l.firstOrNull { it.metadata != null }
                mc?.registerCallback(mcb, hd)
            } catch (e: Exception) {
            }
        }
        paintPlayer()
    }

    private fun paintPlayer() {
        val c = mc
        if (c == null || !shown("player")) {
            player.visibility = View.GONE
            return
        }
        player.visibility = View.VISIBLE
        val m = c.metadata
        tTitle.text = m?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: tr("Сейчас играет")
        tArtist.text = m?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""
        tArtist.visibility = if (tArtist.text.isEmpty()) View.GONE else View.VISIBLE
        val bmp: Bitmap? = m?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: m?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        if (bmp != null) {
            artImg.setImageBitmap(bmp)
            artImg.visibility = View.VISIBLE
        } else {
            artImg.visibility = View.GONE
        }
        val playing = c.playbackState?.state == PlaybackState.STATE_PLAYING
        gPause.visibility = if (playing) View.VISIBLE else View.GONE
        gPlay.visibility = if (playing) View.GONE else View.VISIBLE
    }

    // фонарик
    private fun initTorch() {
        try {
            val cm = getSystemService(CameraManager::class.java)
            torchId = cm.cameraIdList.firstOrNull {
                val ch = cm.getCameraCharacteristics(it)
                ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                        ch.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
        } catch (e: Exception) {
            torchId = null
        }
    }

    private val torchCb = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, on: Boolean) {
            if (id == torchId) {
                torchOn = on
                paintTorch()
            }
        }
    }

    private fun paintTorch() {
        torchBg?.setColor(if (torchOn) 0xF2FFFFFF.toInt() else 0x66303034)
        torchGl?.tint = if (torchOn) 0xFF1A1A1C.toInt() else Color.WHITE
        torchGl?.cut = if (torchOn) 0xFFF2F2F2.toInt() else 0xFF3A3A3E.toInt()
        torchGl?.invalidate()
    }

    private fun toggleTorch() {
        val id = torchId ?: return
        try {
            getSystemService(CameraManager::class.java).setTorchMode(id, !torchOn)
        } catch (e: Exception) {
        }
    }

    private fun openCamera() {
        try {
            startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            try {
                startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e2: Exception) {
            }
        }
    }

    // ---------- интерфейс ----------

    private fun glass(r: Int) = GradientDrawable().apply {
        setColor(0x59454548)
        cornerRadius = r.dp().toFloat()
    }

    private fun txt(t: String, sz: Float, bold: Boolean = false, c: Int = Color.WHITE) = TextView(this).apply {
        text = t
        textSize = sz
        setTextColor(c)
        gravity = Gravity.CENTER
        maxLines = 1
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private fun build() {
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val side = 14.dp()

        // часы и дата
        val top = (height() * .06f).toInt()
        if (shown("clock")) {
            clockTv = TextView(this).apply {
                textSize = 88f
                setTextColor(Color.WHITE)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                gravity = Gravity.CENTER
                includeFontPadding = false
            }
            content.addView(clockTv, LinearLayout.LayoutParams(-2, -2).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = top
            })
        } else {
            clockTv = null
        }
        if (shown("date")) {
            dateTv = TextView(this).apply {
                textSize = 24f
                setTextColor(Color.WHITE)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                gravity = Gravity.CENTER
            }
            content.addView(dateTv, LinearLayout.LayoutParams(-2, -2).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = if (clockTv == null) top else 8.dp()
            })
        } else {
            dateTv = null
        }

        // плитка батареи
        if (shown("battery")) {
            val tile = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                background = glass(18)
            }
            batBox = tile
            val row = LinearLayout(this)
            row.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1.5f))
            row.addView(tile, LinearLayout.LayoutParams(0, 84.dp(), 1f))
            row.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1.5f))
            content.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = 26.dp()
                leftMargin = side
                rightMargin = side
            })
        } else {
            batBox = null
        }

        // плеер (показывается, когда что-то играет)
        artImg = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) {
                    o.setRoundRect(0, 0, v.width, v.height, v.width * .18f)
                }
            }
        }
        tTitle = TextView(this).apply {
            textSize = 17f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        tArtist = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFFC4C4CA.toInt())
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val gPrev = Gl(7)
        gPause = Gl(8)
        gPlay = Gl(10)
        val gNext = Gl(9)
        gPrev.setOnClickListener { mc?.transportControls?.skipToPrevious() }
        gPause.setOnClickListener { mc?.transportControls?.pause() }
        gPlay.setOnClickListener { mc?.transportControls?.play() }
        gNext.setOnClickListener { mc?.transportControls?.skipToNext() }
        player = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12.dp(), 12.dp(), 14.dp(), 12.dp())
            background = glass(22)
            visibility = View.GONE
            addView(FrameLayout(context).apply {
                addView(Art(), FrameLayout.LayoutParams(-1, -1))
                addView(artImg, FrameLayout.LayoutParams(-1, -1))
            }, LinearLayout.LayoutParams(54.dp(), 54.dp()))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(tTitle)
                addView(tArtist)
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 14.dp() })
            addView(gPrev, LinearLayout.LayoutParams(26.dp(), 26.dp()).apply { leftMargin = 8.dp() })
            addView(gPause, LinearLayout.LayoutParams(26.dp(), 26.dp()).apply { leftMargin = 12.dp() })
            addView(gPlay, LinearLayout.LayoutParams(26.dp(), 26.dp()).apply { leftMargin = 12.dp() })
            addView(gNext, LinearLayout.LayoutParams(26.dp(), 26.dp()).apply { leftMargin = 12.dp() })
        }
        content.addView(player, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = 14.dp()
            leftMargin = side
            rightMargin = side
        })

        // уведомления
        notifTv = TextView(this).apply {
            textSize = 18f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            maxLines = 1
        }
        notif = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16.dp(), 14.dp(), 16.dp(), 14.dp())
            background = glass(22)
            visibility = View.GONE
            addView(Gl(4), LinearLayout.LayoutParams(24.dp(), 24.dp()))
            addView(notifTv, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 12.dp() })
        }
        content.addView(notif, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = 14.dp()
            leftMargin = side
            rightMargin = side
        })

        content.addView(Space(this), LinearLayout.LayoutParams(-1, 0, 1f))

        // фонарик и камера
        val bot = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        if (shown("torch")) {
            val bg = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x66303034) }
            val gl = Gl(5)
            torchBg = bg
            torchGl = gl
            bot.addView(FrameLayout(this).apply {
                background = bg
                addView(gl, FrameLayout.LayoutParams(28.dp(), 28.dp(), Gravity.CENTER))
                setOnClickListener { toggleTorch() }
            }, LinearLayout.LayoutParams(64.dp(), 64.dp()))
        } else {
            torchBg = null
            torchGl = null
        }
        bot.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        if (shown("cam")) {
            bot.addView(FrameLayout(this).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x66303034) }
                addView(Gl(6), FrameLayout.LayoutParams(28.dp(), 28.dp(), Gravity.CENTER))
                setOnClickListener { openCamera() }
            }, LinearLayout.LayoutParams(64.dp(), 64.dp()))
        }
        content.addView(bot, LinearLayout.LayoutParams(-1, -2).apply {
            leftMargin = side + 6.dp()
            rightMargin = side + 6.dp()
        })

        // полоса жеста
        if (shown("bar")) {
            content.addView(View(this).apply {
                background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = 3.dp().toFloat() }
            }, LinearLayout.LayoutParams(134.dp(), 5.dp()).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = 18.dp()
                bottomMargin = 8.dp()
            })
        } else {
            content.addView(Space(this), LinearLayout.LayoutParams(-1, 20.dp()))
        }
    }

    // ---------- жизненный цикл ----------

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Tr.init(this)
        alive = true
        if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true)
        else window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        build()
        root = Root().apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x66000000.toInt(), 0x33000000.toInt(), 0x99000000.toInt())
            )
            addView(content, FrameLayout.LayoutParams(-1, -1))
            setOnApplyWindowInsetsListener { _, i ->
                content.setPadding(0, i.systemWindowInsetTop, 0, i.systemWindowInsetBottom)
                i
            }
        }
        setContentView(root)

        initTorch()
        registerReceiver(userRx, IntentFilter(Intent.ACTION_USER_PRESENT))
    }

    // экран включили снова: пересобрать (настройки могли поменяться)
    override fun onNewIntent(i: Intent?) {
        super.onNewIntent(i)
        root.removeAllViews()
        build()
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        root.requestApplyInsets()
        onStart2()
    }

    private fun onStart2() {
        tick()
        updBat()
        paintNotif()
        bindMedia()
        paintTorch()
    }

    override fun onStart() {
        super.onStart()
        hd.post(loop)
        registerReceiver(batRx, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        try {
            getSystemService(CameraManager::class.java).registerTorchCallback(torchCb, hd)
        } catch (e: Exception) {
        }
        Nls.onChange = { paintNotif() }
        try {
            getSystemService(MediaSessionManager::class.java)
                .addOnActiveSessionsChangedListener(sessL, ComponentName(this, Nls::class.java), hd)
        } catch (e: Exception) {
        }
        onStart2()
    }

    override fun onStop() {
        super.onStop()
        hd.removeCallbacks(loop)
        try { unregisterReceiver(batRx) } catch (e: Exception) {}
        try { getSystemService(CameraManager::class.java).unregisterTorchCallback(torchCb) } catch (e: Exception) {}
        try { getSystemService(MediaSessionManager::class.java).removeOnActiveSessionsChangedListener(sessL) } catch (e: Exception) {}
        mc?.unregisterCallback(mcb)
        mc = null
        Nls.onChange = null
    }

    override fun onDestroy() {
        alive = false
        try { unregisterReceiver(userRx) } catch (e: Exception) {}
        super.onDestroy()
    }

    // «Назад» на экране блокировки ничего не делает
    override fun onBackPressed() {}
}
