package com.user.nothingisland

import android.animation.ValueAnimator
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
    private var opening = false
    private var landscape = false
    private val dispMgr = ctx.getSystemService(DisplayManager::class.java)
    private fun screenW() = wm.currentWindowMetrics.bounds.width()
    private fun hiddenByOrientation() = landscape && Prefs.bool(ctx, "hide_landscape", true)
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
        setPadding(dp(18), 0, dp(18), dp(12))
    }
    private val content = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    private val pill = FrameLayout(ctx).apply {
        background = bg; clipToOutline = true; outlineProvider = ViewOutlineProvider.BACKGROUND
    }
    private val ring = View(ctx).apply {
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.TRANSPARENT); setStroke(dp(2), 0xFF00E5FF.toInt()) }
    }
    private val root = FrameLayout(ctx)

    private val endEvent = Runnable { current = null; next() }
    private val collapse = Runnable { expanded = false; render() }

    init {
        detectCutout()
        computeGeometry()
        val mp = ViewGroup.LayoutParams.MATCH_PARENT
        val wc = ViewGroup.LayoutParams.WRAP_CONTENT

        leftBox.addView(dot, LinearLayout.LayoutParams(dp(7), dp(7)).apply { marginEnd = dp(8) })
        leftBox.addView(titleTv)
        rightBox.addView(subTv)
        topRow.addView(leftBox, LinearLayout.LayoutParams(0, topH, 1f))
        topRow.addView(gap, LinearLayout.LayoutParams(gapW, topH))
        topRow.addView(rightBox, LinearLayout.LayoutParams(0, topH, 1f))

        below.addView(bar, LinearLayout.LayoutParams(mp, dp(3)))
        below.addView(actionsRow, LinearLayout.LayoutParams(wc, wc).apply { topMargin = dp(8) })
        content.addView(topRow, LinearLayout.LayoutParams(mp, topH))
        content.addView(below, LinearLayout.LayoutParams(mp, wc))
        pill.addView(content, FrameLayout.LayoutParams(mp, wc, Gravity.TOP))
        pill.addView(ring, FrameLayout.LayoutParams(dp(26), dp(26), Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        root.addView(pill, FrameLayout.LayoutParams(gapW + dp(40), topH))
        bg.cornerRadius = topH / 2f
        applyStyle()
        root.visibility = View.INVISIBLE

        pill.setOnClickListener {
            val item = topLive()
            if (current != null || item == null) return@setOnClickListener
            if (item.actions.isNotEmpty()) {
                expanded = !expanded
                h.removeCallbacks(collapse)
                if (expanded) h.postDelayed(collapse, 7000)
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
        topH = maxOf((dp(32) * scale).toInt(), ch + dp(4))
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
        bg.setColor(Prefs.int(ctx, "c_bg", Color.BLACK))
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
                    if (live[it.integration] === it) { live.remove(it.integration); render() }
                }, it.ttlMs)
                if (current == null) render()
            }
            is Signal.Clear -> {
                live.remove(s.integration)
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
        if (hiddenByOrientation()) { hide(); return }
        val ev = current
        val item = if (ev == null) topLive() else null
        idleMode = ev == null && item == null
        if (idleMode && !Prefs.bool(ctx, "idle_pill", true) && !Prefs.bool(ctx, "center_guide", true)) { hide(); return }
        dot.visibility = if (idleMode) View.GONE else View.VISIBLE

        if (idleMode) { titleTv.text = ""; setSub(null) }
        var showBar = false
        var showActions = false
        if (ev != null) {
            titleTv.text = ev.type.label
            setSub(ev.detail ?: ev.type.detail)
        } else if (item != null) {
            titleTv.text = item.title
            setSub(if (item.integration == Integration.MEDIA && !expanded) null else item.subtitle)
            if (item.progress != null) { bar.progress = item.progress; showBar = true }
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
        bar.visibility = if (showBar) View.VISIBLE else View.GONE
        actionsRow.visibility = if (showActions) View.VISIBLE else View.GONE
        below.visibility = if (showBar || showActions) View.VISIBLE else View.GONE
        show()
        resize()
    }

    private fun setSub(t: String?) {
        subTv.text = t
        subTv.visibility = if (t.isNullOrBlank()) View.GONE else View.VISIBLE
    }

    private fun animMs() = Prefs.int(ctx, "anim_ms", 380).toLong()

    /** Ouverture : repart d'une petite pilule collée à la caméra puis s'élargit avec rebond. */
    private fun show() {
        ensureAttached()
        root.animate().cancel()
        if (root.visibility != View.VISIBLE || root.alpha < 0.05f) {
            animator?.cancel()
            val lp = pill.layoutParams
            lp.width = gapW; lp.height = (topH * 0.55f).toInt()
            pill.layoutParams = lp
            content.alpha = 0f
            opening = true
            root.alpha = 0f; root.visibility = View.VISIBLE
            root.animate().alpha(1f).setDuration(animMs() / 2).start()
        } else root.alpha = 1f
    }

    /** Fermeture : la pilule rétrécit vers la caméra puis disparaît en fondu. */
    private fun hide() {
        if (root.visibility != View.VISIBLE) return
        root.animate().cancel()
        animateTo(gapW, (topH * 0.55f).toInt(), closing = true)
        val d = animMs()
        root.animate().alpha(0f).setStartDelay(d * 4 / 10).setDuration(d * 4 / 10).withEndAction {
            root.animate().setStartDelay(0)
            if (hiddenByOrientation() || (current == null && topLive() == null)) root.visibility = View.INVISIBLE
        }.start()
    }

    private fun resize() {
        val sw = screenW()
        val unspec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        leftBox.measure(unspec, unspec)
        rightBox.measure(unspec, unspec)
        // Côtés égaux => la caméra reste pile au centre de l'île
        val side = if (idleMode) dp(8) else maxOf(leftBox.measuredWidth, rightBox.measuredWidth, dp(24))
        var tw = 2 * side + gapW
        if (actionsRow.visibility == View.VISIBLE) {
            actionsRow.measure(unspec, unspec)
            tw = maxOf(tw, actionsRow.measuredWidth + dp(36))
        }
        tw += dp(Prefs.int(ctx, "len_adj", 0))
        tw = maxOf(minOf(tw, sw - dp(24)), gapW + dp(if (idleMode) 16 else 40))
        var th = topH
        if (below.visibility == View.VISIBLE) {
            below.measure(View.MeasureSpec.makeMeasureSpec(tw, View.MeasureSpec.EXACTLY), unspec)
            th += below.measuredHeight
        }

        animateTo(tw, th)
    }

    private fun animateTo(tw: Int, th: Int, closing: Boolean = false) {
        val lp = pill.layoutParams
        val fw = lp.width
        val fh = lp.height
        val op = opening
        opening = false
        val d = animMs()
        animator?.cancel()
        if (!op && !closing) content.alpha = 1f
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (closing) d * 7 / 10 else d
            interpolator = if (closing) AccelerateInterpolator() else OvershootInterpolator(0.8f)
            addUpdateListener {
                val t = it.animatedValue as Float
                lp.width = (fw + (tw - fw) * t).toInt().coerceAtLeast(1)
                lp.height = (fh + (th - fh) * t).toInt().coerceAtLeast(1)
                bg.cornerRadius = minOf(lp.height / 2f, dp(Prefs.int(ctx, "corner_dp", 26)).toFloat())
                if (op) content.alpha = t.coerceIn(0f, 1f)
                if (closing) content.alpha = (1f - t * 1.6f).coerceIn(0f, 1f)
                pill.layoutParams = lp
                pill.invalidateOutline()
            }
            start()
        }
    }
}
