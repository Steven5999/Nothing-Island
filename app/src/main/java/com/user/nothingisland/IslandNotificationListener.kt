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
<<<<<<< HEAD
            ?: ctrls.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PAUSED && it.metadata != null }
        if (c == null) { IslandBus.emit(Signal.Clear(Integration.MEDIA)); return }
        val st = c.playbackState
        val md = c.metadata
        val playing = st?.state == PlaybackState.STATE_PLAYING
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "LECTURE"
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
        val art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val dur = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: -1L
        val upd = st?.lastPositionUpdateTime ?: 0L
        val ttl = if (playing) 0L else Prefs.int(this, "media_collapse", 30) * 1000L
        IslandBus.emit(Signal.Live(LiveItem(
            Integration.MEDIA, title, artist, ttlMs = ttl,
=======
        if (c == null) { IslandBus.emit(Signal.Clear(Integration.MEDIA)); return }
        val md = c.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "LECTURE"
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
        IslandBus.emit(Signal.Live(LiveItem(
            Integration.MEDIA, "♪  $title".take(42), artist,
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
            actions = listOf(
                LiveAction("◀◀") { c.transportControls.skipToPrevious() },
                LiveAction("❚❚") { c.transportControls.pause() },
                LiveAction("▶▶") { c.transportControls.skipToNext() },
            ),
            open = { runCatching { c.sessionActivity?.send() } },
<<<<<<< HEAD
            art = art,
            controls = MediaControls(
                prev = { c.transportControls.skipToPrevious() },
                toggle = {
                    if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
                    else c.transportControls.play()
                },
                next = { c.transportControls.skipToNext() },
                seek = { ms -> c.transportControls.seekTo(ms) },
            ),
            posMs = st?.position ?: -1L,
            durMs = if (dur > 0) dur else -1L,
            playing = playing,
            stamp = if (upd > 0) upd else android.os.SystemClock.elapsedRealtime(),
            speed = st?.playbackSpeed ?: 1f,
=======
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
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
<<<<<<< HEAD
        val card = when (i) {
            Integration.CLOCK, Integration.GRAVL ->
                CardData(text ?: title, title, null, GlyphView.HOURGLASS, compact = text ?: title.take(10))
            Integration.PROGRESS ->
                CardData(pct?.let { "$it %" } ?: title, title, text, GlyphView.BOLT, compact = pct?.let { "$it %" } ?: title.take(10))
            else ->
                CardData(title, i.title.uppercase(), text, GlyphView.DOT, compact = title.take(12))
        }
        IslandBus.emit(Signal.Live(LiveItem(i, title.take(40), text, pct, open = { runCatching { n.contentIntent?.send() } }, card = card)))
=======
        IslandBus.emit(Signal.Live(LiveItem(i, title.take(40), text, pct, open = { runCatching { n.contentIntent?.send() } })))
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = handle(sbn, false)
    override fun onNotificationRemoved(sbn: StatusBarNotification) = handle(sbn, true)
}
