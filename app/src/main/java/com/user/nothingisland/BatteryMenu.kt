package com.user.nothingisland

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import android.widget.TextView

/** Menu batterie faible (appui long) : niveau, autonomie estimée et actions. Se ferme à côté ou après 12 s. */
class BatteryMenu(private val ctx: Context, private val wm: WindowManager) {
    private var view: View? = null
    private var anim: ValueAnimator? = null
    private val d = ctx.resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()
    private val autoClose = Runnable { close() }
    private val red = 0xFFD71921.toInt()

    val isOpen get() = view != null
    var onClose: () -> Unit = {}

    /** Jauge en points : un demi-cercle de points qui se remplit en rouge. */
    private inner class Gauge : View(ctx) {
        var level = 0f
            set(v) { field = v; invalidate() }
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Fonts.dot(ctx) }
        override fun onDraw(c: Canvas) {
            val cx = width / 2f
            val cy = height - dp(10).toFloat()
            val r = minOf(width / 2f, cy) - dp(6)
            val n = 25
            for (i in 0 until n) {
                val a = Math.PI + Math.PI * i / (n - 1)
                p.color = if (i < Math.ceil((level * n).toDouble())) red else 0xFF2B2B2B.toInt()
                c.drawCircle(cx + r * Math.cos(a).toFloat(), cy + r * Math.sin(a).toFloat(), dp(4).toFloat(), p)
            }
            p.color = 0xFFFFFFFF.toInt(); p.textSize = dp(38).toFloat()
            c.drawText("${Math.round(level * 100)} %", cx, cy, p)
        }
    }

    /** Autonomie restante en millisecondes : prévision d'Android, sinon calcul d'après le courant consommé. */
    private fun remainingMs(): Long? {
        val system = runCatching { ctx.getSystemService(PowerManager::class.java).batteryDischargePrediction?.toMillis() }.getOrNull()
        val ms = system ?: run {
            val bm = ctx.getSystemService(BatteryManager::class.java)
            val charge = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER).toLong() // µAh
            var current = Math.abs(bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE).toLong())
            if (current == 0L || current > 20_000_000L) current = Math.abs(bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW).toLong())
            if (current in 1 until 10_000) current *= 1000 // certains téléphones répondent en mA au lieu de µA
            if (charge <= 0 || current <= 0 || current > 20_000_000L) return null
            charge * 3_600_000L / current
        }
        return ms.takeIf { it in 5 * 60_000L..72 * 3_600_000L }
    }

    private fun label(t: String, size: Float, col: Int) = TextView(ctx).apply {
        text = t; typeface = Fonts.dot(ctx); textSize = size; setTextColor(col); gravity = Gravity.CENTER
    }

    private fun button(title: String, state: String, active: Boolean, onClick: () -> Unit) = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(12), dp(8), dp(12))
        background = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat(); setColor(if (active) red else 0xFF161616.toInt()); setStroke(dp(1), 0xFF2B2B2B.toInt())
        }
        addView(label(title, 12f, 0xFFFFFFFF.toInt()))
        addView(label(state, 9.5f, if (active) 0xFFFFFFFF.toInt() else 0xFF9A9A9A.toInt()))
        setOnClickListener { Haptics.pulse(ctx, "gesture"); onClick() }
        setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> v.animate().setStartDelay(0).scaleX(0.93f).scaleY(0.93f).setDuration(90).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().setStartDelay(0).scaleX(1f).scaleY(1f).setDuration(200).start()
            }
            false
        }
    }

    private fun openSettings(action: String) {
        close()
        runCatching { ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun open(type: Int, y: Int) {
        close()
        val reduced = Prefs.bool(ctx, "reduce_anim", false)
        val panel = object : LinearLayout(ctx) {
            override fun onTouchEvent(e: MotionEvent): Boolean {
                if (e.actionMasked == MotionEvent.ACTION_OUTSIDE) close()
                return true
            }
        }
        panel.orientation = LinearLayout.VERTICAL
        panel.setPadding(dp(14), dp(14), dp(14), dp(14))
        panel.background = GradientDrawable().apply {
            setColor(0xFF000000.toInt()); cornerRadius = dp(30).toFloat(); setStroke(dp(1), 0xFF2B2B2B.toInt())
        }
        val level = ctx.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) / 100f
        val saver = ctx.getSystemService(PowerManager::class.java).isPowerSaveMode
        val ms = remainingMs()
        val time = if (ms == null) "Autonomie inconnue" else {
            val min = ms / 60_000
            "≈ " + (if (min >= 60) "${min / 60} h %02d".format(min % 60) else "$min min") + " restantes"
        }
        val until = if (ms == null) "Android ne fournit pas d'estimation" else
            "Allumé jusqu'à environ " + java.text.SimpleDateFormat("HH:mm", java.util.Locale.FRANCE).format(java.util.Date(System.currentTimeMillis() + ms))

        val gauge = Gauge()
        panel.addView(label("● BATTERIE FAIBLE", 10.5f, red))
        panel.addView(gauge, LinearLayout.LayoutParams(-1, dp(112)))
        panel.addView(label(time, 17f, 0xFFFFFFFF.toInt()))
        panel.addView(label(until, 10.5f, 0xFF9A9A9A.toInt()))

        // Android ne laisse pas une appli activer l'économie d'énergie : on ouvre le bon réglage
        val row1 = LinearLayout(ctx)
        row1.addView(button("Économie d'énergie", if (saver) "Activée" else "Ouvrir le réglage", saver) { openSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS) },
            LinearLayout.LayoutParams(0, -1, 1f).apply { marginEnd = dp(8) })
        row1.addView(button("Luminosité", "Ouvrir l'écran", false) { openSettings(Settings.ACTION_DISPLAY_SETTINGS) }, LinearLayout.LayoutParams(0, -1, 1f))
        panel.addView(row1, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        val calm = button("Île sobre", if (reduced) "Animations réduites" else "Réduire les animations", reduced) {
            Prefs.putBool(ctx, "reduce_anim", !reduced); close()
        }
        panel.addView(calm, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        val width = minOf(wm.currentWindowMetrics.bounds.width() - dp(24), dp(300))
        val lp = WindowManager.LayoutParams(
            width, WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        lp.y = y
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        if (runCatching { wm.addView(panel, lp) }.isFailure) return
        view = panel
        if (reduced) gauge.level = level else {
            panel.alpha = 0f; panel.scaleX = 0.7f; panel.scaleY = 0.4f
            panel.post {
                panel.pivotX = panel.width / 2f; panel.pivotY = 0f
                panel.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(340).setInterpolator(OvershootInterpolator(1.2f)).start()
            }
            for (i in 0 until panel.childCount) panel.getChildAt(i).apply {
                alpha = 0f; translationY = dp(14).toFloat()
                animate().alpha(1f).translationY(0f).setStartDelay(90L + 55L * i).setDuration(300).start()
            }
            anim = ValueAnimator.ofFloat(0f, level).apply {
                duration = 900; startDelay = 150; interpolator = DecelerateInterpolator(1.8f)
                addUpdateListener { gauge.level = it.animatedValue as Float }
                start()
            }
        }
        panel.postDelayed(autoClose, 12_000)
    }

    fun close() {
        val v = view ?: return
        view = null
        anim?.cancel(); anim = null
        v.removeCallbacks(autoClose)
        runCatching { wm.removeView(v) }
        onClose()
    }
}
