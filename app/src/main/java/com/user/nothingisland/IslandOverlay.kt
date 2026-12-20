package com.user.nothingisland

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
<<<<<<< HEAD
import android.animation.ArgbEvaluator
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Shader
import android.view.WindowInsets
import android.graphics.Outline
import android.graphics.Path
import android.graphics.SweepGradient
import android.os.SystemClock
import android.widget.ImageView
import androidx.core.graphics.ColorUtils
=======
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Display
<<<<<<< HEAD
import android.view.GestureDetector
import android.view.MotionEvent
=======
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
import android.view.Surface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat

object Fonts {
    /** Si tu ajoutes res/font/ndot.ttf (Ndot 57 / Doto), il est utilisé automatiquement. */
    fun dot(c: Context): Typeface {
        val id = c.resources.getIdentifier("ndot", "font", c.packageName)
        return if (id != 0) (ResourcesCompat.getFont(c, id) ?: Typeface.MONOSPACE) else Typeface.MONOSPACE
    }
}

<<<<<<< HEAD
/** Lueur qui voyage autour de la capsule (style "Travelling glow"). */
class GlowView(ctx: Context) : View(ctx) {
    var color = 0xFFD71921.toInt()
    var radius = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val rect = RectF()
    private val m = Matrix()
    private var shader: SweepGradient? = null
    private var angle = 0f
    private var anim: ValueAnimator? = null

    fun setRunning(on: Boolean) {
        visibility = if (on) View.VISIBLE else View.GONE
        if (on && anim == null) {
            anim = ValueAnimator.ofFloat(0f, 360f).apply {
                duration = 2600; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
                addUpdateListener { angle = it.animatedValue as Float; invalidate() }
                start()
            }
        } else if (!on) { anim?.cancel(); anim = null }
    }

    fun rebuild() { shader = null; invalidate() }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { shader = null }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val sh = shader ?: SweepGradient(w / 2f, h / 2f, intArrayOf(0x00000000, color, 0x00000000), floatArrayOf(0f, 0.12f, 0.3f)).also { shader = it }
        m.setRotate(angle, w / 2f, h / 2f); sh.setLocalMatrix(m)
        val sp = resources.displayMetrics.density * 2.5f
        paint.strokeWidth = sp; paint.shader = sh
        rect.set(sp / 2, sp / 2, w - sp / 2, h - sp / 2)
        c.drawRoundRect(rect, radius, radius, paint)
    }

    override fun onDetachedFromWindow() { anim?.cancel(); anim = null; super.onDetachedFromWindow() }
}

/** Icônes dessinées à la main : transport, sablier, power, éclair, point. */
class GlyphView(ctx: Context, var kind: Int) : View(ctx) {
    companion object {
        const val PREV = 0; const val NEXT = 1; const val PLAY = 2; const val PAUSE = 3
        const val HOURGLASS = 4; const val POWER = 5; const val BOLT = 6; const val DOT = 7
    }
    var tint = Color.WHITE
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val path = Path()
    private val rect = RectF()

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        paint.color = tint; strokeP.color = tint; path.reset()
        val r = w * 0.03f
        when (kind) {
            PLAY -> { path.moveTo(w * .37f, h * .27f); path.lineTo(w * .37f, h * .73f); path.lineTo(w * .75f, h * .5f); path.close(); c.drawPath(path, paint) }
            PAUSE -> {
                c.drawRoundRect(w * .31f, h * .27f, w * .44f, h * .73f, r, r, paint)
                c.drawRoundRect(w * .56f, h * .27f, w * .69f, h * .73f, r, r, paint)
            }
            NEXT -> {
                path.moveTo(w * .30f, h * .30f); path.lineTo(w * .30f, h * .70f); path.lineTo(w * .60f, h * .5f); path.close()
                c.drawPath(path, paint)
                c.drawRoundRect(w * .64f, h * .30f, w * .71f, h * .70f, r, r, paint)
            }
            HOURGLASS -> {
                c.drawRoundRect(w * .24f, h * .12f, w * .76f, h * .20f, r, r, paint)
                c.drawRoundRect(w * .24f, h * .80f, w * .76f, h * .88f, r, r, paint)
                path.moveTo(w * .30f, h * .22f); path.lineTo(w * .70f, h * .22f); path.lineTo(w * .53f, h * .50f)
                path.lineTo(w * .70f, h * .78f); path.lineTo(w * .30f, h * .78f); path.lineTo(w * .47f, h * .50f); path.close()
                c.drawPath(path, paint)
            }
            POWER -> {
                strokeP.strokeWidth = w * 0.09f
                rect.set(w * .27f, h * .27f, w * .73f, h * .73f)
                c.drawArc(rect, -60f, 300f, false, strokeP)
                c.drawLine(w * .5f, h * .18f, w * .5f, h * .5f, strokeP)
            }
            BOLT -> {
                path.moveTo(w * .58f, h * .10f); path.lineTo(w * .28f, h * .55f); path.lineTo(w * .47f, h * .55f)
                path.lineTo(w * .40f, h * .90f); path.lineTo(w * .72f, h * .43f); path.lineTo(w * .53f, h * .43f); path.close()
                c.drawPath(path, paint)
            }
            DOT -> c.drawCircle(w / 2f, h / 2f, w * .22f, paint)
            else -> {
                path.moveTo(w * .70f, h * .30f); path.lineTo(w * .70f, h * .70f); path.lineTo(w * .40f, h * .5f); path.close()
                c.drawPath(path, paint)
                c.drawRoundRect(w * .29f, h * .30f, w * .36f, h * .70f, r, r, paint)
            }
        }
    }
}

/** Liquide qui monte avec une surface ondulée (carte de charge). */
class LiquidView(ctx: Context) : View(ctx) {
    var fill = -1f
    var color = Color.RED
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private var phase = 0f
    private var anim: ValueAnimator? = null

    fun setRunning(on: Boolean) {
        visibility = if (on) View.VISIBLE else View.GONE
        if (on && anim == null) {
            anim = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 3200; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
                addUpdateListener { phase = it.animatedValue as Float; invalidate() }
                start()
            }
        } else if (!on) { anim?.cancel(); anim = null }
    }

    override fun onDraw(c: Canvas) {
        if (fill <= 0f) return
        val w = width.toFloat(); val h = height.toFloat(); val d = resources.displayMetrics.density
        val base = h * (1f - fill.coerceIn(0f, 1f))
        path.reset(); path.moveTo(0f, h); path.lineTo(0f, base)
        var x = 0f
        while (x <= w) {
            path.lineTo(x, base + 4f * d * Math.sin(2.0 * Math.PI * (x / (w * 0.6f) - phase)).toFloat())
            x += 6f * d
        }
        path.lineTo(w, h); path.close()
        paint.shader = LinearGradient(0f, base, 0f, h, ColorUtils.setAlphaComponent(color, 235), ColorUtils.setAlphaComponent(color, 110), Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
    }

    override fun onDetachedFromWindow() { anim?.cancel(); anim = null; super.onDetachedFromWindow() }
}

/** Barre de progression ondulée (style Material expressif) avec curseur, qui accepte le glissé pour chercher. */
class WaveView(ctx: Context) : View(ctx) {
    var fraction = 0f
    var color = Color.WHITE
    var onSeek: ((Float) -> Unit)? = null
    var dragging = false
        private set
    var playing = false
        set(v) { field = v; updateAnim() }
    private val d = resources.displayMetrics.density
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val thumb = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.WHITE }
    private val path = Path()
    private var phase = 0f
    private var amp = 0f
    private var anim: ValueAnimator? = null

    private fun updateAnim() {
        if (playing && isAttachedToWindow) {
            if (anim == null) anim = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 1400; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
                addUpdateListener { phase = it.animatedValue as Float; amp += (2.4f * d - amp) * 0.08f; invalidate() }
                start()
            }
        } else { anim?.cancel(); anim = null; amp = 0f; invalidate() }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); updateAnim() }
    override fun onDetachedFromWindow() { anim?.cancel(); anim = null; super.onDetachedFromWindow() }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val cy = h / 2f
        val r = 5f * d
        val px = (w * fraction.coerceIn(0f, 1f)).coerceIn(r, w - r)
        line.strokeWidth = 2.5f * d
        line.color = (color and 0x00FFFFFF) or (0x55 shl 24)
        c.drawLine(px, cy, w - 2f * d, cy, line)
        line.strokeWidth = 3f * d
        line.color = color
        path.reset()
        val wl = 18f * d
        var x = 2f * d
        path.moveTo(x, cy + amp * Math.sin(2.0 * Math.PI * (x / wl - phase)).toFloat())
        while (x < px) {
            x = minOf(x + 3f * d, px)
            path.lineTo(x, cy + amp * Math.sin(2.0 * Math.PI * (x / wl - phase)).toFloat())
        }
        c.drawPath(path, line)
        c.drawCircle(px, cy, r, thumb)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { dragging = true; parent?.requestDisallowInterceptTouchEvent(true); fraction = (e.x / width).coerceIn(0f, 1f); invalidate() }
            MotionEvent.ACTION_MOVE -> if (dragging) { fraction = (e.x / width).coerceIn(0f, 1f); invalidate() }
            MotionEvent.ACTION_UP -> { if (dragging) onSeek?.invoke(fraction); dragging = false }
            MotionEvent.ACTION_CANCEL -> dragging = false
        }
        return true
    }
}

/** Ressort amorti : léger dépassement puis stabilisation (effet "île" iOS). */
private class Spring(private val decay: Double = 6.5) : android.view.animation.Interpolator {
    override fun getInterpolation(t: Float): Float =
        if (t >= 1f) 1f else 1f - Math.exp(-decay * t).toFloat() * Math.cos(2.0 * Math.PI * 1.25 * t).toFloat()
=======
/** Ressort amorti : léger dépassement puis stabilisation (effet "île" iOS). */
private class Spring : android.view.animation.Interpolator {
    override fun getInterpolation(t: Float): Float =
        if (t >= 1f) 1f else 1f - Math.exp(-6.5 * t).toFloat() * Math.cos(2.0 * Math.PI * 1.25 * t).toFloat()
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
}

/** Petit égaliseur animé (4 barres) affiché à droite quand de la musique joue. */
class EqView(ctx: Context) : View(ctx) {
    var color = Color.RED
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var phase = 0f
    private var anim: ValueAnimator? = null

    fun start() {
        if (anim != null) return
        anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 900; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
            addUpdateListener { phase = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    fun stop() { anim?.cancel(); anim = null }

    override fun onDraw(c: Canvas) {
        paint.color = color
        val n = 4
        val g = width / (n * 3f)
        val bw = (width - g * (n - 1)) / n
        for (i in 0 until n) {
            val f = 0.3f + 0.7f * Math.abs(Math.sin(2.0 * Math.PI * (phase + i * 0.23))).toFloat()
            val hh = height * f
            val x = i * (bw + g)
            rect.set(x, (height - hh) / 2f, x + bw, (height + hh) / 2f)
            c.drawRoundRect(rect, bw / 2f, bw / 2f, paint)
        }
    }

    override fun onDetachedFromWindow() { stop(); super.onDetachedFromWindow() }
}

/**
 * Île en 3 zones : [ gauche ] [ trou de la caméra ] [ droite ].
 * Le texte n'est JAMAIS sous la caméra : la zone centrale est vide et fait la taille exacte du trou.
 * La position et la taille du trou sont détectées automatiquement (DisplayCutout).
 */
class IslandOverlay(private val ctx: Context, private val a11y: android.accessibilityservice.AccessibilityService? = null) {
    private val wm = (a11y ?: ctx).getSystemService(WindowManager::class.java)
    private val h = Handler(Looper.getMainLooper())
    private val d = ctx.resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()
    private var accent = 0xFFD71921.toInt()
    private var scale = 1f
    private var idleMode = false
    private var pendingIn = false
    private var lastKey: Any? = null
    private enum class Mode { MORPH, IN, OUT_IDLE, OUT_HIDE }
    private val eq = EqView(ctx).apply { visibility = View.GONE }
    private var landscape = false
    private val dispMgr = ctx.getSystemService(DisplayManager::class.java)
    private fun screenW() = wm.currentWindowMetrics.bounds.width()
    private fun hiddenByOrientation() = landscape && Prefs.bool(ctx, "hide_landscape", true)
<<<<<<< HEAD

    // Visibilité : par application (via le service d'accessibilité) et sur l'écran de verrouillage
    @Volatile private var fgPkg: String? = null
    private var userHidden = false
    private fun hiddenByApp(): Boolean {
        val p = fgPkg ?: return false
        return !Prefs.bool(ctx, "app_vis_$p", true)
    }
    private fun hiddenByLock(): Boolean =
        !Prefs.bool(ctx, "lock_vis", true) &&
            ctx.getSystemService(android.app.KeyguardManager::class.java)?.isKeyguardLocked == true
    private fun hiddenByUser() = hiddenByOrientation() || hiddenByApp() || hiddenByLock()

    fun setForeground(pkg: String) { fgPkg = pkg; refresh() }
    fun refresh() {
        h.post {
            val now = hiddenByUser()
            if (now != userHidden) { userHidden = now; render() }
        }
    }
=======
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
    private val dispListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {}
        override fun onDisplayRemoved(displayId: Int) {}
        override fun onDisplayChanged(displayId: Int) {
            if (displayId != Display.DEFAULT_DISPLAY) return
            val rot = dispMgr.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
            val l = rot == Surface.ROTATION_90 || rot == Surface.ROTATION_270
            if (l != landscape) { landscape = l; detectCutout(); applyStyle() }
        }
    }
    private var camD = 0
    private var baseCw = 0
    private var baseCh = 0
    private var baseCx = 0f
    private var baseCy = 0f
    private val font = Fonts.dot(ctx)

    // Géométrie détectée
    private var gapW = 0     // largeur de la zone vide au centre (trou caméra + marge)
    private var topH = 0     // hauteur de la ligne principale
    private var autoX = 0    // décalage horizontal pour centrer sur la caméra
    private var autoY = 0    // position Y du haut de l'île

    private val live = LinkedHashMap<Integration, LiveItem>()
    private val queue = ArrayDeque<Signal.Event>()
    private var current: Signal.Event? = null
    private var expanded = false
    private var animator: ValueAnimator? = null
    private lateinit var params: WindowManager.LayoutParams
    private var attached = false

    private val bg = GradientDrawable().apply { setColor(Color.BLACK) }

    private val dot = View(ctx).apply {
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(accent) }
    }
    private val titleTv = TextView(ctx).apply {
        typeface = font; setTextColor(Color.WHITE); textSize = 12f; letterSpacing = 0.06f
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END; maxWidth = dp(140)
    }
    private val subTv = TextView(ctx).apply {
        typeface = font; setTextColor(0xFFB0B0B0.toInt()); textSize = 12f; letterSpacing = 0.06f
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END; maxWidth = dp(120)
    }
    private val bar = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
        max = 100
        progressTintList = ColorStateList.valueOf(accent)
        progressBackgroundTintList = ColorStateList.valueOf(0xFF2A2A2A.toInt())
    }
    private val actionsRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }

    private val leftBox = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.START or Gravity.CENTER_VERTICAL
        setPadding(dp(16), 0, dp(6), 0)
    }
    private val rightBox = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END or Gravity.CENTER_VERTICAL
        setPadding(dp(6), 0, dp(16), 0)
    }
    private val gap = View(ctx)
    private val topRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
    private val below = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
<<<<<<< HEAD
        setPadding(0, 0, 0, 0)
=======
        setPadding(dp(18), 0, dp(18), dp(12))
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
    }
    private val content = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    private val pill = FrameLayout(ctx).apply {
        background = bg; clipToOutline = true; outlineProvider = ViewOutlineProvider.BACKGROUND
    }
    private val ring = View(ctx).apply {
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.TRANSPARENT); setStroke(dp(2), 0xFF00E5FF.toInt()) }
    }
<<<<<<< HEAD
    private lateinit var gd: GestureDetector
    private val root = object : FrameLayout(ctx) {
        override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
            gd.onTouchEvent(ev)
            return super.dispatchTouchEvent(ev)
        }
    }
    private var suppressedKey: Any? = null

    // ── Style "Expressive" : pochette ronde, carte musique, lueur ──
    private var userBg = Color.BLACK
    private var curBg = Color.BLACK
    private var bgAnim: ValueAnimator? = null
    private var mediaItem: LiveItem? = null
    private var lastArt: Bitmap? = null
    private var artDom = 0
    private var spinAnim: ValueAnimator? = null

    private val artIv = ImageView(ctx).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP; visibility = View.GONE
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) { o.setOval(0, 0, v.width, v.height) }
        }
    }
    private val glow = GlowView(ctx).apply { visibility = View.GONE }
    private val mTitle = TextView(ctx).apply {
        typeface = font; setTextColor(Color.WHITE); textSize = 17f; letterSpacing = 0.02f
        maxLines = 2; ellipsize = TextUtils.TruncateAt.END
    }
    private val mArtist = TextView(ctx).apply {
        typeface = font; setTextColor(0xB0FFFFFF.toInt()); textSize = 12f; letterSpacing = 0.04f
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END
    }
    private val wave = WaveView(ctx)
    private val tLeft = TextView(ctx).apply { typeface = font; textSize = 11f; setTextColor(0xB0FFFFFF.toInt()) }
    private val tRight = TextView(ctx).apply { typeface = font; textSize = 11f; setTextColor(0xB0FFFFFF.toInt()); gravity = Gravity.END }
    private val timesRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
    private fun glyphBtn(kind: Int, bgCol: Int, tint: Int): FrameLayout = FrameLayout(ctx).apply {
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(bgCol) }
        addView(GlyphView(ctx, kind).apply { this.tint = tint }, FrameLayout.LayoutParams(-1, -1))
    }
    private val prevBtn = glyphBtn(GlyphView.PREV, 0x33FFFFFF, Color.WHITE)
    private val playBtn = glyphBtn(GlyphView.PAUSE, Color.WHITE, Color.BLACK)
    private val nextBtn = glyphBtn(GlyphView.NEXT, 0x33FFFFFF, Color.WHITE)
    private val ctrlRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
    private val mediaPanel = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE; setPadding(dp(18), dp(16), dp(18), dp(12)) }
    private val ticker = Runnable { updateMediaProgress() }
    private var inCard = false
    private var cardItem: LiveItem? = null
    private val capIcon = GlyphView(ctx, GlyphView.DOT).apply { visibility = View.GONE }
    private val cardArt = ImageView(ctx).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(0x22FFFFFF); clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) { o.setRoundRect(0, 0, v.width, v.height, dp(14).toFloat()) }
        }
    }
    private val mediaHead = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private val mediaText = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    private val liquid = LiquidView(ctx).apply { visibility = View.GONE }
    private val cBig = TextView(ctx).apply {
        typeface = Typeface.create(font, Typeface.BOLD); setTextColor(Color.WHITE); textSize = 30f; letterSpacing = 0.02f; maxLines = 1
    }
    private val cLabel = TextView(ctx).apply { typeface = font; textSize = 13f; letterSpacing = 0.06f; setTextColor(accent); maxLines = 1 }
    private val cSub = TextView(ctx).apply { typeface = font; textSize = 11f; setTextColor(0xB0FFFFFF.toInt()); maxLines = 1 }
    private val cStats = TextView(ctx).apply { typeface = font; textSize = 12f; setTextColor(0xB0FFFFFF.toInt()); gravity = Gravity.END }
    private val cIcon = GlyphView(ctx, GlyphView.HOURGLASS)
    private val cPower = glyphBtn(GlyphView.POWER, 0xFFD71921.toInt(), Color.WHITE)
    private val cSlider = WaveView(ctx).apply { visibility = View.GONE }
    private val cLeftCol = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    private val cRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private val cardContent = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(16), dp(20), dp(16)) }
    private val cardPanel = FrameLayout(ctx).apply { visibility = View.GONE }
    private val dimRun = Runnable { root.animate().alpha(0.55f).setDuration(4000).start() }

    private val endEvent = Runnable { if (suppressedKey === current) suppressedKey = null; current = null; next() }
    private val collapse = Runnable { expanded = false; render() }

    init {
        gd = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                val dy = e2.y - (e1?.y ?: e2.y)
                if (Math.abs(dy) > dp(18) && Math.abs(vy) > Math.abs(vx)) {
                    if (dy < 0) swipeUp() else swipeDown()
                    return true
                }
                return false
            }
        })
        root.setPadding(dp(12), 0, dp(12), dp(8))
=======
    private val root = FrameLayout(ctx)

    private val endEvent = Runnable { current = null; next() }
    private val collapse = Runnable { expanded = false; render() }

    init {
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        detectCutout()
        computeGeometry()
        val mp = ViewGroup.LayoutParams.MATCH_PARENT
        val wc = ViewGroup.LayoutParams.WRAP_CONTENT

<<<<<<< HEAD
        leftBox.addView(artIv, LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(8) })
        leftBox.addView(capIcon, LinearLayout.LayoutParams(dp(16), dp(16)).apply { marginEnd = dp(6) })
=======
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        leftBox.addView(dot, LinearLayout.LayoutParams(dp(7), dp(7)).apply { marginEnd = dp(8) })
        leftBox.addView(titleTv)
        rightBox.addView(subTv)
        rightBox.addView(eq, LinearLayout.LayoutParams(dp(18), dp(14)))
        topRow.addView(leftBox, LinearLayout.LayoutParams(0, topH, 1f))
        topRow.addView(gap, LinearLayout.LayoutParams(gapW, topH))
        topRow.addView(rightBox, LinearLayout.LayoutParams(0, topH, 1f))

<<<<<<< HEAD
        below.addView(bar, LinearLayout.LayoutParams(mp, dp(3)).apply { marginStart = dp(18); marginEnd = dp(18) })
        below.addView(actionsRow, LinearLayout.LayoutParams(wc, wc).apply { topMargin = dp(8); bottomMargin = dp(12) })
        mediaText.addView(mTitle, LinearLayout.LayoutParams(mp, wc))
        mediaText.addView(mArtist, LinearLayout.LayoutParams(mp, wc))
        mediaHead.addView(cardArt, LinearLayout.LayoutParams(dp(64), dp(64)))
        mediaHead.addView(mediaText, LinearLayout.LayoutParams(0, wc, 1f).apply { marginStart = dp(14) })
        mediaPanel.addView(mediaHead, LinearLayout.LayoutParams(mp, wc))
        mediaPanel.addView(wave, LinearLayout.LayoutParams(mp, dp(24)).apply { topMargin = dp(10) })
        timesRow.addView(tLeft, LinearLayout.LayoutParams(0, wc, 1f))
        timesRow.addView(tRight, LinearLayout.LayoutParams(0, wc, 1f))
        mediaPanel.addView(timesRow, LinearLayout.LayoutParams(mp, wc))
        ctrlRow.addView(prevBtn, LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(14) })
        ctrlRow.addView(playBtn, LinearLayout.LayoutParams(dp(56), dp(56)))
        ctrlRow.addView(nextBtn, LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginStart = dp(14) })
        mediaPanel.addView(ctrlRow, LinearLayout.LayoutParams(mp, wc).apply { topMargin = dp(6) })
        below.addView(mediaPanel, LinearLayout.LayoutParams(mp, wc))
        cLeftCol.addView(cBig); cLeftCol.addView(cLabel); cLeftCol.addView(cSub)
        cRow.addView(cLeftCol, LinearLayout.LayoutParams(0, wc, 1f))
        cRow.addView(cStats, LinearLayout.LayoutParams(wc, wc).apply { marginStart = dp(8) })
        cRow.addView(cIcon, LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginStart = dp(8) })
        cRow.addView(cPower, LinearLayout.LayoutParams(dp(46), dp(46)).apply { marginStart = dp(8) })
        cardContent.addView(cRow, LinearLayout.LayoutParams(mp, wc))
        cardContent.addView(cSlider, LinearLayout.LayoutParams(mp, dp(26)).apply { topMargin = dp(10) })
        cardPanel.addView(liquid, FrameLayout.LayoutParams(mp, mp))
        cardPanel.addView(cardContent, FrameLayout.LayoutParams(mp, wc))
        below.addView(cardPanel, LinearLayout.LayoutParams(mp, wc))
        cPower.setOnClickListener { cardItem?.card?.action?.invoke(); keepExpanded() }
        cSlider.onSeek = { f -> cardItem?.card?.onLevel?.invoke(f); keepExpanded() }
        prevBtn.setOnClickListener { mediaItem?.controls?.prev?.invoke(); keepExpanded() }
        playBtn.setOnClickListener { mediaItem?.controls?.toggle?.invoke(); keepExpanded() }
        nextBtn.setOnClickListener { mediaItem?.controls?.next?.invoke(); keepExpanded() }
        wave.onSeek = { f ->
            val m = mediaItem
            if (m != null && m.durMs > 0) m.controls?.seek?.invoke((f * m.durMs).toLong())
            keepExpanded()
        }
        content.addView(topRow, LinearLayout.LayoutParams(mp, topH))
        content.addView(below, LinearLayout.LayoutParams(mp, wc))
        pill.addView(content, FrameLayout.LayoutParams(mp, wc, Gravity.TOP))
        pill.addView(glow, FrameLayout.LayoutParams(mp, mp))
=======
        below.addView(bar, LinearLayout.LayoutParams(mp, dp(3)))
        below.addView(actionsRow, LinearLayout.LayoutParams(wc, wc).apply { topMargin = dp(8) })
        content.addView(topRow, LinearLayout.LayoutParams(mp, topH))
        content.addView(below, LinearLayout.LayoutParams(mp, wc))
        pill.addView(content, FrameLayout.LayoutParams(mp, wc, Gravity.TOP))
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        pill.addView(ring, FrameLayout.LayoutParams(dp(26), dp(26), Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        root.addView(pill, FrameLayout.LayoutParams(gapW + dp(40), topH))
        bg.cornerRadius = topH / 2f
        applyStyle()
        root.visibility = View.INVISIBLE

        pill.setOnClickListener {
            val item = topLive()
<<<<<<< HEAD
            if (current != null || item == null || item.integration == suppressedKey) return@setOnClickListener
            Haptics.pulse(ctx, "gesture")
            if (item.actions.isNotEmpty() || item.card != null) {
                expanded = !expanded
                h.removeCallbacks(collapse)
                if (expanded) h.postDelayed(collapse, 10000)
=======
            if (current != null || item == null) return@setOnClickListener
            if (item.actions.isNotEmpty()) {
                expanded = !expanded
                h.removeCallbacks(collapse)
                if (expanded) h.postDelayed(collapse, 7000)
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
                render()
            } else item.open?.invoke()
        }
        pill.setOnLongClickListener { topLive()?.open?.invoke(); true }
    }

    /** Lit la taille et la position brutes du trou de la caméra. */
    private fun detectCutout() {
        val disp = ctx.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        val r = disp?.cutout?.boundingRectTop
        if (r != null && !r.isEmpty) {
            baseCw = r.width(); baseCh = r.height()
            baseCx = r.exactCenterX(); baseCy = r.top + minOf(r.height(), dp(30)) / 2f
        } else {
            baseCw = dp(26); baseCh = dp(26); baseCx = screenW() / 2f; baseCy = dp(24).toFloat()
        }
    }

    /** Géométrie finale : trou caméra (borné) + réglages de taille de l'utilisateur. */
    private fun computeGeometry() {
        scale = Prefs.int(ctx, "size_pct", 90) / 100f
        val cw = baseCw.coerceIn(dp(8), dp(44))
        val ch = baseCh.coerceIn(dp(8), dp(30))
        camD = cw + dp(4)
        gapW = cw + dp(6 + Prefs.int(ctx, "gap_adj", 4))
<<<<<<< HEAD
        topH = maxOf((dp(32) * scale).toInt() + dp(Prefs.int(ctx, "h_adj", 0)), ch + dp(4))
=======
        topH = maxOf((dp(32) * scale).toInt(), ch + dp(4))
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        autoX = (baseCx - screenW() / 2f).toInt()
        autoY = (baseCy - topH / 2f).toInt()
    }

    /** Applique couleurs, contour, tailles. Appelée aussi en direct depuis les réglages. */
    fun applyStyle() {
        computeGeometry()
        accent = Prefs.int(ctx, "c_accent", 0xFFD71921.toInt())
        val text = Prefs.int(ctx, "c_text", Color.WHITE)
        val sub = (text and 0x00FFFFFF) or (0xB0 shl 24)
        titleTv.setTextColor(text); titleTv.textSize = maxOf(8f, 12f * scale)
        subTv.setTextColor(sub); subTv.textSize = maxOf(8f, 12f * scale)
        val tmax = (dp(84) * scale.coerceAtLeast(0.8f)).toInt()
        titleTv.maxWidth = tmax; subTv.maxWidth = tmax
        (dot.background as GradientDrawable).setColor(accent)
        (dot.layoutParams as? LinearLayout.LayoutParams)?.let { it.width = (dp(7) * scale).toInt().coerceAtLeast(dp(4)); it.height = it.width }
        bar.progressTintList = ColorStateList.valueOf(accent)
        eq.color = accent
<<<<<<< HEAD
        glow.color = Prefs.int(ctx, "c_glow", 0xFFD71921.toInt()); glow.rebuild()
        mTitle.setTextColor(text); mArtist.setTextColor(sub); tLeft.setTextColor(sub); tRight.setTextColor(sub)
        (prevBtn.getChildAt(0) as GlyphView).tint = text; (nextBtn.getChildAt(0) as GlyphView).tint = text
        (playBtn.background as GradientDrawable).setColor(text)
        cBig.setTextColor(text); cSub.setTextColor(sub); cStats.setTextColor(sub)
        val artSz = (topH - dp(8)).coerceIn(dp(16), dp(34))
        (artIv.layoutParams as? LinearLayout.LayoutParams)?.let { it.width = artSz; it.height = artSz }
        userBg = Prefs.int(ctx, "c_bg", Color.BLACK)
        setBg(targetBg(), false)
=======
        bg.setColor(Prefs.int(ctx, "c_bg", Color.BLACK))
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        bg.setStroke(dp(Prefs.int(ctx, "outline_w", 0)), Prefs.int(ctx, "c_outline", Color.WHITE))
        (leftBox.layoutParams as? LinearLayout.LayoutParams)?.height = topH
        (rightBox.layoutParams as? LinearLayout.LayoutParams)?.height = topH
        (gap.layoutParams as? LinearLayout.LayoutParams)?.let { it.width = gapW; it.height = topH }
        (topRow.layoutParams as? LinearLayout.LayoutParams)?.height = topH
        (ring.layoutParams as FrameLayout.LayoutParams).let {
            it.width = camD; it.height = camD; it.topMargin = ((topH - camD) / 2).coerceAtLeast(0)
        }
        ring.visibility = if (Prefs.bool(ctx, "center_guide", true)) View.VISIBLE else View.GONE
        ring.requestLayout()
        topRow.requestLayout()
        if (attached) { applyOffsets(); runCatching { wm.updateViewLayout(root, params) }; render() }
    }

    fun attach() {
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            if (a11y != null) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY else WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        )
        lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        params = lp
        val rot = dispMgr.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        landscape = rot == Surface.ROTATION_90 || rot == Surface.ROTATION_270
        if (landscape) detectCutout()
        dispMgr.registerDisplayListener(dispListener, h)
        computeGeometry()
        applyOffsets()
        ensureAttached()
        render()
    }

    /** Ajoute la fenêtre si elle n'y est pas (et le dit dans logcat si ça échoue). */
    private fun ensureAttached(): Boolean {
        if (root.isAttachedToWindow || attached) return true
        return runCatching { wm.addView(root, params); attached = true }
            .onFailure { android.util.Log.e("NothingIsland", "addView overlay a échoué", it) }
            .isSuccess
    }

    private fun applyOffsets() {
        params.x = autoX + dp(Prefs.int(ctx, "adj_x", 0))
        params.y = maxOf(0, autoY + dp(Prefs.int(ctx, "adj_y", 0)))
    }

    fun reposition() {
        applyOffsets()
        if (attached) runCatching { wm.updateViewLayout(root, params) }
    }

    fun detach() {
        runCatching { dispMgr.unregisterDisplayListener(dispListener) }
        h.removeCallbacksAndMessages(null)
        animator?.cancel()
        runCatching { wm.removeView(root) }
        attached = false
    }

    // ───────── Signaux ─────────
    fun handle(s: Signal) {
        when (s) {
            is Signal.Event -> {
                if (!s.force && (!Prefs.bool(ctx, "events_master") || !Prefs.eventOn(ctx, s.type))) return
                queue.addLast(s)
                if (current == null) next()
            }
            is Signal.Live -> {
                val it = s.item
                if (!s.force && (!Prefs.bool(ctx, "integrations_master") || !Prefs.integrationOn(ctx, it.integration))) return
                live[it.integration] = it
                if (it.ttlMs > 0) h.postDelayed({
<<<<<<< HEAD
                    if (live[it.integration] === it) { live.remove(it.integration); if (suppressedKey == it.integration) suppressedKey = null; render() }
=======
                    if (live[it.integration] === it) { live.remove(it.integration); render() }
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
                }, it.ttlMs)
                if (current == null) render()
            }
            is Signal.Clear -> {
                live.remove(s.integration)
<<<<<<< HEAD
                if (suppressedKey == s.integration) suppressedKey = null
=======
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
                if (live.isEmpty()) expanded = false
                if (current == null) render()
            }
        }
    }

    private fun next() {
        h.removeCallbacks(endEvent)
        val e = queue.removeFirstOrNull()
        current = e
        render()
        if (e != null) h.postDelayed(endEvent, Prefs.int(ctx, "display_sec", 5) * 1000L)
    }

    private fun topLive(): LiveItem? {
        val order = Prefs.order(ctx)
        return live.values.filter { Prefs.integrationOn(ctx, it.integration) }.minByOrNull { order.indexOf(it.integration) }
    }

    // ───────── Rendu ─────────
    private fun render() {
<<<<<<< HEAD
        if (hiddenByUser()) { hide(); return }
        var ev = current
        var item = if (ev == null) topLive() else null
        if ((ev ?: item?.integration).let { it != null && it == suppressedKey }) { ev = null; item = null }
        val nowIdle = ev == null && item == null
        if (nowIdle && !Prefs.bool(ctx, "idle_pill", true) && !Prefs.bool(ctx, "center_guide", true)) { hide(); return }

        val wantCard = !nowIdle && expanded && item != null && (item.integration == Integration.MEDIA || item.card != null)
        if (wantCard && !inCard) enterCard() else if (!wantCard && inCard) { exitCard(); return }

=======
        if (hiddenByOrientation()) { hide(); return }
        val ev = current
        val item = if (ev == null) topLive() else null
        val nowIdle = ev == null && item == null
        if (nowIdle && !Prefs.bool(ctx, "idle_pill", true) && !Prefs.bool(ctx, "center_guide", true)) { hide(); return }

>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        val wasIdle = idleMode
        idleMode = nowIdle
        val key: Any? = ev ?: item?.integration
        if (!nowIdle && key != lastKey) pendingIn = true
        lastKey = key
        val closing = nowIdle && !wasIdle && root.visibility == View.VISIBLE

<<<<<<< HEAD
        if (nowIdle) { setBg(userBg, true); if (!closing) clearContent() } else fillContent(ev, item)
        glow.setRunning(nowIdle && Prefs.bool(ctx, "glow", false))
        glow.radius = bg.cornerRadius
        show()
        scheduleDim()
=======
        if (nowIdle) { if (!closing) clearContent() } else fillContent(ev, item)
        show()
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        resize(closing)
    }

    private fun clearContent() {
<<<<<<< HEAD
        titleTv.text = ""; setSub(null); titleTv.visibility = View.VISIBLE
        dot.visibility = View.GONE
        artIv.visibility = View.GONE; updateSpin(false)
        eq.visibility = View.GONE; eq.stop()
        bar.visibility = View.GONE; actionsRow.visibility = View.GONE
        mediaPanel.visibility = View.GONE; mediaItem = null; h.removeCallbacks(ticker)
        cardPanel.visibility = View.GONE; cardItem = null; liquid.setRunning(false); capIcon.visibility = View.GONE
        if (inCard) leaveCardState()
        below.visibility = View.GONE
=======
        titleTv.text = ""; setSub(null)
        dot.visibility = View.GONE
        eq.visibility = View.GONE; eq.stop()
        bar.visibility = View.GONE; actionsRow.visibility = View.GONE; below.visibility = View.GONE
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        resetContentFx()
    }

    private fun resetContentFx() {
        content.alpha = 1f; leftBox.translationX = 0f; rightBox.translationX = 0f
    }

<<<<<<< HEAD
    private fun keepExpanded() {
        h.removeCallbacks(collapse)
        h.postDelayed(collapse, 10000)
    }

    private fun setBg(target: Int, animate: Boolean) {
        bgAnim?.cancel()
        val from = curBg
        if (!animate || from == target) { curBg = target; bg.setColor(target); return }
        bgAnim = ValueAnimator.ofObject(ArgbEvaluator(), from, target).apply {
            duration = 350
            addUpdateListener { curBg = it.animatedValue as Int; bg.setColor(curBg) }
            start()
        }
    }

    /** Fond de la carte musique : couleur de la pochette assombrie (si activé), sinon la couleur choisie. */
    private fun targetBg(): Int =
        if (mediaPanel.visibility == View.VISIBLE && artDom != 0 && Prefs.bool(ctx, "dynamic_color", true))
            ColorUtils.blendARGB(artDom, Color.BLACK, 0.68f)
        else userBg

    private fun dominant(bm: Bitmap): Int = runCatching {
        Bitmap.createScaledBitmap(bm, 1, 1, true).getPixel(0, 0) or (0xFF shl 24)
    }.getOrDefault(0)

    private fun updateSpin(playing: Boolean) {
        if (playing && Prefs.bool(ctx, "spin_art", true)) {
            if (spinAnim == null) spinAnim = ValueAnimator.ofFloat(0f, 360f).apply {
                duration = 9000; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
                addUpdateListener { artIv.rotation = it.animatedValue as Float }
                start()
            }
        } else { spinAnim?.cancel(); spinAnim = null }
    }

    private fun fmt(ms: Long): String {
        val s = (ms / 1000).toInt()
        return "%d:%02d".format(s / 60, s % 60)
    }

    private fun updateMediaProgress() {
        val m = mediaItem ?: return
        if (mediaPanel.visibility != View.VISIBLE) return
        if (m.durMs > 0 && m.posMs >= 0) {
            var pos = m.posMs
            if (m.playing) pos += ((SystemClock.elapsedRealtime() - m.stamp) * m.speed).toLong()
            pos = pos.coerceIn(0L, m.durMs)
            if (!wave.dragging) wave.fraction = pos.toFloat() / m.durMs
            tLeft.text = fmt(pos); tRight.text = "-" + fmt(m.durMs - pos)
        } else { wave.fraction = 0f; tLeft.text = ""; tRight.text = "" }
        wave.invalidate()
        h.removeCallbacks(ticker)
        if (m.playing) h.postDelayed(ticker, 500)
    }

    private fun scheduleDim() {
        h.removeCallbacks(dimRun)
        if (Prefs.bool(ctx, "burnin", true)) h.postDelayed(dimRun, 90_000)
    }

    private fun fillContent(ev: Signal.Event?, item: LiveItem?) {
        var showBar = false
        var showActions = false
        var showMedia = false
        var showCard = false
        val isMedia = item?.integration == Integration.MEDIA
        val cd = item?.card
        val cap = (dp(64) * scale.coerceAtLeast(0.85f)).toInt()
        titleTv.maxWidth = cap; subTv.maxWidth = cap
        titleTv.visibility = View.VISIBLE
        artIv.visibility = View.GONE
        capIcon.visibility = View.GONE
        dot.visibility = View.VISIBLE
        eq.visibility = View.GONE
        eq.color = accent
        mediaItem = if (isMedia) item else null
        cardItem = if (cd != null) item else null
        if (!isMedia) updateSpin(false)
        liquid.setRunning(false)
        if (ev != null) {
            titleTv.text = ev.type.label
            setSub(ev.detail ?: ev.type.detail)
        } else if (item != null && isMedia) {
            val art = item.art
            if (art != null) {
                if (art !== lastArt) { lastArt = art; artIv.setImageBitmap(art); cardArt.setImageBitmap(art); artDom = dominant(art) }
            } else { lastArt = null; artDom = 0; cardArt.setImageDrawable(null) }
            val light = if (artDom != 0 && Prefs.bool(ctx, "dynamic_color", true)) ColorUtils.blendARGB(artDom, Color.WHITE, 0.6f) else accent
            eq.color = light; wave.color = light
            dot.visibility = View.GONE
            if (expanded) {
                showMedia = true
                titleTv.visibility = View.GONE
                mTitle.text = item.title
                mArtist.text = item.subtitle ?: ""
                mArtist.visibility = if (item.subtitle.isNullOrBlank()) View.GONE else View.VISIBLE
                (playBtn.getChildAt(0) as GlyphView).let { it.kind = if (item.playing) GlyphView.PAUSE else GlyphView.PLAY; it.invalidate() }
                wave.playing = item.playing
            } else {
                setSub(null)
                if (art != null) { artIv.visibility = View.VISIBLE; titleTv.text = ""; titleTv.visibility = View.GONE } else titleTv.text = "♪"
                eq.visibility = View.VISIBLE
                if (item.playing) eq.start() else eq.stop()
            }
            updateSpin(item.playing && art != null && !expanded)
        } else if (item != null && cd != null) {
            dot.visibility = View.GONE
            if (expanded) {
                showCard = true
                cBig.text = cd.big
                cLabel.text = cd.label ?: ""; cLabel.setTextColor(accent)
                cLabel.visibility = if (cd.label.isNullOrBlank()) View.GONE else View.VISIBLE
                cSub.text = cd.sub ?: ""
                cSub.visibility = if (cd.sub.isNullOrBlank()) View.GONE else View.VISIBLE
                cStats.text = cd.stats.joinToString("\n")
                cStats.visibility = if (cd.stats.isEmpty()) View.GONE else View.VISIBLE
                cIcon.kind = cd.icon; cIcon.tint = accent; cIcon.invalidate()
                cIcon.visibility = if (cd.action == null) View.VISIBLE else View.GONE
                cPower.visibility = if (cd.action != null) View.VISIBLE else View.GONE
                (cPower.background as GradientDrawable).setColor(accent)
                cSlider.visibility = if (cd.level >= 0f) View.VISIBLE else View.GONE
                cSlider.fraction = cd.level.coerceAtLeast(0f); cSlider.color = accent; cSlider.playing = cd.level >= 0f
                liquid.fill = cd.fill; liquid.color = accent; liquid.setRunning(cd.fill >= 0f)
            } else {
                capIcon.kind = cd.icon; capIcon.tint = accent; capIcon.visibility = View.VISIBLE; capIcon.invalidate()
                titleTv.visibility = View.GONE
                setSub(cd.compact ?: cd.big)
            }
        } else if (item != null) {
            titleTv.text = item.title
            setSub(item.subtitle)
=======
    private fun fillContent(ev: Signal.Event?, item: LiveItem?) {
        var showBar = false
        var showActions = false
        val isMedia = item?.integration == Integration.MEDIA
        val compactMedia = isMedia && !expanded
        val cap = (dp(if (isMedia && expanded) 110 else 64) * scale.coerceAtLeast(0.85f)).toInt()
        titleTv.maxWidth = cap; subTv.maxWidth = cap
        dot.visibility = if (compactMedia) View.GONE else View.VISIBLE
        eq.visibility = View.GONE
        if (ev != null) {
            titleTv.text = ev.type.label
            setSub(ev.detail ?: ev.type.detail)
        } else if (item != null) {
            if (compactMedia) {
                titleTv.text = "♪"; setSub(null)
                eq.visibility = View.VISIBLE; eq.start()
            } else {
                titleTv.text = item.title; setSub(item.subtitle)
            }
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
            if (item.progress != null) { bar.setProgress(item.progress, true); showBar = true }
            actionsRow.removeAllViews()
            if (expanded && item.actions.isNotEmpty()) {
                showActions = true
                item.actions.forEach { a ->
                    actionsRow.addView(TextView(ctx).apply {
                        text = a.label; typeface = font; textSize = 13f; setTextColor(Color.WHITE)
                        gravity = Gravity.CENTER; setPadding(dp(16), dp(8), dp(16), dp(8))
                        background = GradientDrawable().apply { setColor(0xFF1F1F1F.toInt()); cornerRadius = dp(18).toFloat() }
                        setOnClickListener { a.run() }
                    }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(4); marginEnd = dp(4) })
                }
            }
        }
        if (eq.visibility != View.VISIBLE) eq.stop()
        bar.visibility = if (showBar) View.VISIBLE else View.GONE
        actionsRow.visibility = if (showActions) View.VISIBLE else View.GONE
<<<<<<< HEAD
        mediaPanel.visibility = if (showMedia) View.VISIBLE else View.GONE
        cardPanel.visibility = if (showCard) View.VISIBLE else View.GONE
        below.visibility = if (showBar || showActions || showMedia || showCard) View.VISIBLE else View.GONE
        if (showMedia) updateMediaProgress() else h.removeCallbacks(ticker)
        setBg(targetBg(), true)
    }

    // ── Carte "sous la barre d'état" : petit rectangle noir qui s'élargit en carte ──
    private fun smallW() = maxOf((screenW() * 0.3f).toInt(), dp(110))
    private fun smallH() = dp(44)

    private fun cardTop(): Int {
        val top = runCatching {
            wm.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
        }.getOrDefault(dp(28))
        return top + dp(6)
    }

    private fun enterCard() {
        inCard = true
        topRow.visibility = View.GONE
        ring.visibility = View.GONE
        glow.setRunning(false)
        animator?.cancel()
        root.animate().cancel()
        root.alpha = 0f
        params.y = cardTop()
        if (attached) runCatching { wm.updateViewLayout(root, params) }
        lastKey = null
    }

    private fun exitCard() {
        inCard = false
        val d = animMs()
        root.animate().cancel()
        animateTo(smallW(), smallH(), Mode.OUT_HIDE) { leaveCard() }
        root.animate().alpha(0f).setStartDelay(d * 3 / 10).setDuration(d * 4 / 10).withEndAction { root.animate().setStartDelay(0) }.start()
    }

    private fun leaveCardState() {
        inCard = false
        topRow.visibility = View.VISIBLE
        ring.visibility = if (Prefs.bool(ctx, "center_guide", true)) View.VISIBLE else View.GONE
        applyOffsets()
        if (attached) runCatching { wm.updateViewLayout(root, params) }
    }

    private fun leaveCard() {
        leaveCardState()
        root.alpha = 0f
        idleMode = true
        lastKey = null
        render()
    }

    /** Swipe vers le haut : range la notification, l'île revient en mode normal. */
    private fun swipeUp() {
        val ev = current
        val item = if (ev == null) topLive() else null
        val key: Any = ev ?: item?.integration ?: return
        if (key == suppressedKey) return
        Haptics.pulse(ctx, "gesture")
        suppressedKey = key
        expanded = false
        h.removeCallbacks(collapse)
        render()
    }

    /** Swipe vers le bas : ressort la notification si elle est encore active. */
    private fun swipeDown() {
        val key = suppressedKey ?: return
        suppressedKey = null
        val stillThere = key === current || (key is Integration && live.containsKey(key))
        if (stillThere) { Haptics.pulse(ctx, "gesture"); render() }
=======
        below.visibility = if (showBar || showActions) View.VISIBLE else View.GONE
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
    }

    private fun setSub(t: String?) {
        subTv.text = t
        subTv.visibility = if (t.isNullOrBlank()) View.GONE else View.VISIBLE
    }

<<<<<<< HEAD
    private fun reduceAnim() = Prefs.bool(ctx, "reduce_anim", false)
    private fun animMs(): Long {
        val ms = Prefs.int(ctx, "anim_ms", 380)
        return (if (reduceAnim()) ms * 0.6f else ms.toFloat()).toLong()
    }

    /** Interpolateur d'expansion : « fruit » = ressort (rebond réglable), « robot » = mécanique, sans rebond. */
    private fun expandInterp(): android.view.animation.Interpolator {
        val bounce = Prefs.int(ctx, "bounce", 1)
        return when {
            reduceAnim() || bounce == 0 -> PathInterpolator(0.2f, 0f, 0f, 1f)
            Prefs.int(ctx, "anim_style", 0) == 1 -> PathInterpolator(0.7f, 0f, 0.3f, 1f)
            else -> Spring(when (bounce) { 1 -> 6.5; 2 -> 4.5; else -> 3.0 })
        }
    }
=======
    private fun animMs() = Prefs.int(ctx, "anim_ms", 380).toLong()
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121

    /** Apparition : la pilule repart de la caméra puis s'ouvre en ressort. */
    private fun show() {
        ensureAttached()
        root.animate().cancel()
        if (root.visibility != View.VISIBLE || root.alpha < 0.05f) {
            animator?.cancel()
            val lp = pill.layoutParams
<<<<<<< HEAD
            if (inCard) { lp.width = smallW(); lp.height = smallH() } else { lp.width = gapW; lp.height = (topH * 0.55f).toInt() }
=======
            lp.width = gapW; lp.height = (topH * 0.55f).toInt()
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
            pill.layoutParams = lp
            content.alpha = 0f
            pendingIn = true
            root.alpha = 0f; root.visibility = View.VISIBLE
            root.animate().alpha(1f).setDuration(animMs() / 3).start()
        } else root.alpha = 1f
    }

    /** Disparition complète : le contenu s'efface, la pilule rétrécit vers la caméra puis fond. */
    private fun hide() {
        if (root.visibility != View.VISIBLE) return
        lastKey = null
<<<<<<< HEAD
        glow.setRunning(false)
=======
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        root.animate().cancel()
        animateTo(gapW, (topH * 0.55f).toInt(), Mode.OUT_HIDE)
        val d = animMs()
        root.animate().alpha(0f).setStartDelay(d * 4 / 10).setDuration(d * 4 / 10).withEndAction {
            root.animate().setStartDelay(0)
<<<<<<< HEAD
            if (hiddenByUser() || (current == null && topLive() == null)) { root.visibility = View.INVISIBLE; clearContent() }
=======
            if (hiddenByOrientation() || (current == null && topLive() == null)) { root.visibility = View.INVISIBLE; clearContent() }
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        }.start()
    }

    private fun resize(closing: Boolean = false) {
        val sw = screenW()
        val unspec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        leftBox.measure(unspec, unspec)
        rightBox.measure(unspec, unspec)
        // Côtés égaux => la caméra reste pile au centre de l'île
        val side = if (idleMode) dp(8) else maxOf(leftBox.measuredWidth, rightBox.measuredWidth, dp(24))
        var tw = 2 * side + gapW
        if (!idleMode && actionsRow.visibility == View.VISIBLE) {
            actionsRow.measure(unspec, unspec)
            tw = maxOf(tw, actionsRow.measuredWidth + dp(36))
        }
<<<<<<< HEAD
        if (inCard) tw = minOf(sw - dp(48), dp(372)) else tw += dp(Prefs.int(ctx, "len_adj", 0))
        tw = maxOf(minOf(tw, sw - dp(48)), gapW + dp(if (idleMode) 16 else 24))
        var th = if (inCard) 0 else topH
=======
        tw += dp(Prefs.int(ctx, "len_adj", 0))
        tw = maxOf(minOf(tw, sw - dp(24)), gapW + dp(if (idleMode) 16 else 24))
        var th = topH
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        if (!idleMode && below.visibility == View.VISIBLE) {
            below.measure(View.MeasureSpec.makeMeasureSpec(tw, View.MeasureSpec.EXACTLY), unspec)
            th += below.measuredHeight
        }
        val mode = when {
            closing -> Mode.OUT_IDLE
            pendingIn -> Mode.IN
            else -> Mode.MORPH
        }
        pendingIn = false
<<<<<<< HEAD
        if (mode == Mode.IN || mode == Mode.OUT_IDLE) Haptics.pulse(ctx, "open")
=======
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        animateTo(tw, th, mode, if (closing) { { clearContent() } } else null)
        if (mode == Mode.IN && !idleMode) appearFx()
    }

    /** Petits effets d'accent à l'apparition : pulsation du point, halo, secousse si alerte. */
    private fun appearFx() {
<<<<<<< HEAD
        if (reduceAnim()) return
=======
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        dot.animate().cancel()
        dot.animate().setStartDelay(220).scaleX(1.9f).scaleY(1.9f).setDuration(160).withEndAction {
            dot.animate().setStartDelay(0).scaleX(1f).scaleY(1f).setDuration(280).start()
        }.start()
        flash()
        if (current?.type == IslandEvent.LOW_BATTERY) shake()
    }

    private fun flash() {
        if (Prefs.int(ctx, "outline_w", 0) > 0) return
        ValueAnimator.ofFloat(1f, 0f).apply {
            duration = 800; startDelay = 120; interpolator = DecelerateInterpolator()
            addUpdateListener {
                val a = it.animatedValue as Float
                bg.setStroke(dp(2), (accent and 0x00FFFFFF) or ((a * 200).toInt() shl 24))
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) { bg.setStroke(0, 0) }
            })
            start()
        }
    }

    private fun shake() {
        if (!attached) return
        val base = params.x
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 450; startDelay = 250
            addUpdateListener {
                val t = it.animatedValue as Float
                params.x = base + (Math.sin(t * Math.PI * 6) * dp(5) * (1f - t)).toInt()
                runCatching { wm.updateViewLayout(root, params) }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) { params.x = base; runCatching { wm.updateViewLayout(root, params) } }
            })
            start()
        }
    }

    private fun animateTo(tw: Int, th: Int, mode: Mode = Mode.MORPH, onEnd: (() -> Unit)? = null) {
        val lp = pill.layoutParams
        val fw = lp.width
        val fh = lp.height
        val d = animMs()
        val dur = when (mode) { Mode.IN, Mode.MORPH -> d * 13 / 10; Mode.OUT_IDLE -> d * 8 / 10; Mode.OUT_HIDE -> d * 7 / 10 }
        val startAlpha = content.alpha
        animator?.cancel()
        when (mode) {
            Mode.IN -> { content.alpha = 0f; leftBox.translationX = dp(14).toFloat(); rightBox.translationX = -dp(14).toFloat() }
            Mode.MORPH -> resetContentFx()
            else -> {}
        }
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = dur
<<<<<<< HEAD
            interpolator = if (mode == Mode.IN || mode == Mode.MORPH) expandInterp() else PathInterpolator(0.4f, 0f, 0.2f, 1f)
=======
            interpolator = if (mode == Mode.IN || mode == Mode.MORPH) Spring() else PathInterpolator(0.4f, 0f, 0.2f, 1f)
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
            addUpdateListener {
                val t = it.animatedValue as Float
                val raw = (it.currentPlayTime.toFloat() / dur).coerceIn(0f, 1f)
                lp.width = (fw + (tw - fw) * t).toInt().coerceAtLeast(1)
                lp.height = (fh + (th - fh) * t).toInt().coerceAtLeast(1)
<<<<<<< HEAD
                bg.cornerRadius = if (idleMode && !inCard && Prefs.int(ctx, "idle_shape", 0) == 1) lp.height * 0.34f
                else minOf(lp.height / 2f, dp(Prefs.int(ctx, "corner_dp", 34)).toFloat())
                glow.radius = bg.cornerRadius
=======
                bg.cornerRadius = minOf(lp.height / 2f, dp(Prefs.int(ctx, "corner_dp", 26)).toFloat())
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
                when (mode) {
                    Mode.IN -> {
                        val p = ((raw - 0.25f) / 0.5f).coerceIn(0f, 1f)
                        content.alpha = p
                        leftBox.translationX = dp(14) * (1f - p); rightBox.translationX = -dp(14) * (1f - p)
                    }
                    Mode.OUT_IDLE, Mode.OUT_HIDE -> {
                        val p = (raw / 0.4f).coerceIn(0f, 1f)
                        content.alpha = startAlpha * (1f - p)
                        leftBox.translationX = dp(10) * p; rightBox.translationX = -dp(10) * p
                    }
                    Mode.MORPH -> {}
                }
                pill.layoutParams = lp
                pill.invalidateOutline()
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) { cancelled = true }
                override fun onAnimationEnd(animation: Animator) {
                    if (cancelled) return
                    if (mode == Mode.IN || mode == Mode.OUT_IDLE) resetContentFx()
                    onEnd?.invoke()
                }
            })
            start()
        }
    }
}
