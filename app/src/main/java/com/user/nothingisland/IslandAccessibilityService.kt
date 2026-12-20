package com.user.nothingisland

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * Sert uniquement à obtenir une fenêtre TYPE_ACCESSIBILITY_OVERLAY, qui se dessine AU-DESSUS
 * de la barre d'état (une fenêtre "overlay" classique passe dessous). Aucune donnée n'est lue.
 */
class IslandAccessibilityService : AccessibilityService() {
    companion object { @Volatile var instance: IslandAccessibilityService? = null }

    override fun onServiceConnected() {
        instance = this
        IslandService.instance?.buildOverlay()
    }

<<<<<<< HEAD
    /** Mémorise seulement le nom du paquet au premier plan (pour la visibilité par application). */
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        val ov = IslandService.overlay ?: return
        val system = pkg == packageName || pkg == "com.android.systemui" || pkg == "android" ||
            pkg.contains("inputmethod") || pkg.contains("keyboard")
        if (system) ov.refresh() else ov.setForeground(pkg)
    }
=======
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        IslandService.instance?.buildOverlay()
        return super.onUnbind(intent)
    }
}

fun a11yEnabled(c: Context): Boolean {
    val s = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    return s.contains("${c.packageName}/")
}
