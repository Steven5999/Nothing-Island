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
            actions = listOf(
                LiveAction("◀◀") { c.transportControls.skipToPrevious() },
                LiveAction("❚❚") { c.transportControls.pause() },
                LiveAction("▶▶") { c.transportControls.skipToNext() },
            ),
            open = { runCatching { c.sessionActivity?.send() } },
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
        )))
    }

    private val sportPkgs = listOf("strava", "runkeeper", "nike", "garmin", "fitbit", "apps.fitness", "shealth", "runtastic", "adidas.running", "komoot")
    private val deliveryPkgs = listOf("ubercab", "mtakso", "taxify", "deliveroo", "doordash", "lyft", "justeat", "heetch", "grofers", "glovo")

    private fun integrationFor(sbn: StatusBarNotification): Integration? {
        val pkg = sbn.packageName.lowercase()
        val n = sbn.notification
        val ongoing = n.flags and Notification.FLAG_ONGOING_EVENT != 0
        val summary = n.flags and Notification.FLAG_GROUP_SUMMARY != 0
        return when {
            n.category == Notification.CATEGORY_CALL -> Integration.CALLS
            "gravl" in pkg || (ongoing && sportPkgs.any { it in pkg }) -> Integration.GRAVL
            pkg == "com.google.android.apps.maps" && ongoing -> Integration.NAVIGATION
            ("deskclock" in pkg || pkg.endsWith(".clock")) && ongoing -> Integration.CLOCK
            "recorder" in pkg && ongoing -> Integration.VOICE
            pkg == "com.google.android.googlequicksearchbox" && ongoing -> Integration.SPORTS
            ongoing && deliveryPkgs.any { it in pkg } -> Integration.DELIVERY
            n.category == Notification.CATEGORY_PROGRESS ||
                (ongoing && n.extras.getInt(Notification.EXTRA_PROGRESS_MAX) > 0) -> Integration.PROGRESS
            n.category == Notification.CATEGORY_MESSAGE && !ongoing && !summary -> Integration.MESSAGES
            !ongoing && (n.category == Notification.CATEGORY_REMINDER || n.category == Notification.CATEGORY_EVENT ||
                pkg == "com.google.android.calendar") -> Integration.REMINDERS
            else -> null
        }
    }

    private fun handle(sbn: StatusBarNotification, removed: Boolean) {
        if (sbn.packageName == packageName) return
        val i = integrationFor(sbn) ?: return
        if (removed) { IslandBus.emit(Signal.Clear(i)); return }
        // Au (re)démarrage du service, on ne ressort pas d'anciens messages ou rappels
        if ((i == Integration.MESSAGES || i == Integration.REMINDERS) && System.currentTimeMillis() - sbn.postTime > 15_000) return
        val n = sbn.notification
        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: sbn.packageName
        val text = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val max = ex.getInt(Notification.EXTRA_PROGRESS_MAX)
        val p = ex.getInt(Notification.EXTRA_PROGRESS)
        val pct = if (max > 0 && !ex.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)) p * 100 / max else null
        val app = appLabel(sbn.packageName).uppercase()
        // Appel : boutons Répondre / Refuser repris de la notification
        val acts = if (i == Integration.CALLS) n.actions.orEmpty().take(2).mapNotNull { a ->
            a.title?.toString()?.takeIf { it.isNotBlank() }?.let { t -> LiveAction(t.uppercase()) { runCatching { a.actionIntent?.send() } } }
        } else emptyList()
        val incoming = ex.getInt(Notification.EXTRA_CALL_TYPE) == Notification.CallStyle.CALL_TYPE_INCOMING || n.fullScreenIntent != null
        val sub = if (i == Integration.CALLS) (if (incoming) "APPEL ENTRANT" else "EN APPEL") else text
        val card = when (i) {
            // L'appel est une carte : libellé rouge, nom en grand, boutons en bas. Elle reste en Dynamic Island (qui sonne) et s'ouvre au clic.
            Integration.CALLS ->
                CardData(title.take(40), sub, app, GlyphView.PHONE, compact = title.take(12),
                    buttons = acts, stayOpen = true, ring = incoming)
            Integration.MESSAGES ->
                CardData(title, "MESSAGE", app, GlyphView.DOT, compact = title.take(12), body = text)
            Integration.REMINDERS ->
                CardData(title, "RAPPEL", app, GlyphView.HOURGLASS, compact = title.take(12), body = text)
            Integration.DELIVERY ->
                CardData(title, "EN COURS", app, GlyphView.BOLT, compact = title.take(12), body = text)
            Integration.CLOCK, Integration.GRAVL ->
                CardData(text ?: title, title, null, GlyphView.HOURGLASS, compact = text ?: title.take(10))
            Integration.PROGRESS ->
                CardData(pct?.let { "$it %" } ?: title, title, text, GlyphView.BOLT, compact = pct?.let { "$it %" } ?: title.take(10))
            else ->
                CardData(title, i.title.uppercase(), text, GlyphView.DOT, compact = title.take(12))
        }
        // Messages et rappels s'effacent seuls ; appels et trajets restent tant que la notification existe
        val ttl = when (i) { Integration.MESSAGES -> 8000L; Integration.REMINDERS -> 10000L; else -> 0L }
        IslandBus.emit(Signal.Live(LiveItem(i, title.take(40), sub, pct, ttlMs = ttl, actions = acts,
            open = { runCatching { n.contentIntent?.send() } }, card = card)))
    }

    private fun appLabel(pkg: String): String = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg.substringAfterLast('.'))

    override fun onNotificationPosted(sbn: StatusBarNotification) = handle(sbn, false)
    override fun onNotificationRemoved(sbn: StatusBarNotification) = handle(sbn, true)
}
