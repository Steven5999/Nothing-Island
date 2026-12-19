package com.user.nothingisland

import android.app.Notification
import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Lit les sessions média + les notifications en cours (navigation, minuteur, enregistrement, progression…). */
class IslandNotificationListener : NotificationListenerService() {
    companion object { @Volatile var instance: IslandNotificationListener? = null }

    private var msm: MediaSessionManager? = null
    private var ctrls: List<MediaController> = emptyList()
    private val cn by lazy { ComponentName(this, IslandNotificationListener::class.java) }

    private val cb = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = pushMedia()
        override fun onMetadataChanged(metadata: MediaMetadata?) = pushMedia()
    }
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { setControllers(it.orEmpty()) }

    override fun onListenerConnected() {
        instance = this
        msm = getSystemService(MediaSessionManager::class.java)
        runCatching { msm?.addOnActiveSessionsChangedListener(sessionsListener, cn) }
        resync()
    }

    override fun onListenerDisconnected() {
        runCatching { msm?.removeOnActiveSessionsChangedListener(sessionsListener) }
        ctrls.forEach { it.unregisterCallback(cb) }
        ctrls = emptyList()
        instance = null
    }

    fun resync() {
        runCatching { setControllers(msm?.getActiveSessions(cn).orEmpty()) }
        runCatching { activeNotifications?.forEach { handle(it, false) } }
    }

    private fun setControllers(list: List<MediaController>) {
        ctrls.forEach { it.unregisterCallback(cb) }
        ctrls = list
        ctrls.forEach { it.registerCallback(cb) }
        pushMedia()
    }

    private fun pushMedia() {
        val c = ctrls.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        if (c == null) { IslandBus.emit(Signal.Clear(Integration.MEDIA)); return }
        val md = c.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "LECTURE"
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
        IslandBus.emit(Signal.Live(LiveItem(
            Integration.MEDIA, "♪  $title".take(42), artist,
            actions = listOf(
                LiveAction("◀◀") { c.transportControls.skipToPrevious() },
                LiveAction("❚❚") { c.transportControls.pause() },
                LiveAction("▶▶") { c.transportControls.skipToNext() },
            ),
            open = { runCatching { c.sessionActivity?.send() } },
        )))
    }

    private fun integrationFor(sbn: StatusBarNotification): Integration? {
        val pkg = sbn.packageName.lowercase()
        val n = sbn.notification
        val ongoing = n.flags and Notification.FLAG_ONGOING_EVENT != 0
        return when {
            "gravl" in pkg -> Integration.GRAVL
            pkg == "com.google.android.apps.maps" && ongoing -> Integration.NAVIGATION
            ("deskclock" in pkg || pkg.endsWith(".clock")) && ongoing -> Integration.CLOCK
            "recorder" in pkg && ongoing -> Integration.VOICE
            pkg == "com.google.android.googlequicksearchbox" && ongoing -> Integration.SPORTS
            n.category == Notification.CATEGORY_PROGRESS ||
                (ongoing && n.extras.getInt(Notification.EXTRA_PROGRESS_MAX) > 0) -> Integration.PROGRESS
            else -> null
        }
    }

    private fun handle(sbn: StatusBarNotification, removed: Boolean) {
        if (sbn.packageName == packageName) return
        val i = integrationFor(sbn) ?: return
        if (removed) { IslandBus.emit(Signal.Clear(i)); return }
        val n = sbn.notification
        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: sbn.packageName
        val text = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val max = ex.getInt(Notification.EXTRA_PROGRESS_MAX)
        val p = ex.getInt(Notification.EXTRA_PROGRESS)
        val pct = if (max > 0 && !ex.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)) p * 100 / max else null
        IslandBus.emit(Signal.Live(LiveItem(i, title.take(40), text, pct, open = { runCatching { n.contentIntent?.send() } })))
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = handle(sbn, false)
    override fun onNotificationRemoved(sbn: StatusBarNotification) = handle(sbn, true)
}
