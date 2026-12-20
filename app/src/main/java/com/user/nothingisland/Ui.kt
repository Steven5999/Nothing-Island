package com.user.nothingisland

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.launch

// ───────── Design Nothing : noir pur, blanc, rouge, police matricielle ─────────
val NRed = Color(0xFFD71921)
val NBlack = Color.Black
val NCard = Color(0xFF111111)
val NLine = Color(0xFF2B2B2B)
val NGray = Color(0xFF8E8E8E)
val NWhite = Color(0xFFF5F5F5)

@Composable
fun dotFont(): FontFamily {
    val ctx = LocalContext.current
    val id = remember { ctx.resources.getIdentifier("ndot", "font", ctx.packageName) }
    return remember(id) { if (id != 0) FontFamily(Font(id)) else FontFamily.Monospace }
}

@Composable
fun NTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(primary = NRed, background = NBlack, surface = NCard, onSurface = NWhite, onBackground = NWhite),
    content = content,
)

@Composable
fun SectionTitle(t: String) = Text(
    t.uppercase(), fontFamily = dotFont(), color = NGray, fontSize = 13.sp, letterSpacing = 1.5.sp,
    modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 8.dp),
)

@Composable
fun NCard(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(NCard).padding(horizontal = 20.dp, vertical = 8.dp),
    content = content,
)

@Composable
fun NSwitch(checked: Boolean, onChange: (Boolean) -> Unit) = Switch(
    checked, onChange,
    colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White, checkedTrackColor = NRed, checkedBorderColor = NRed,
        uncheckedThumbColor = NGray, uncheckedTrackColor = Color(0xFF1E1E1E), uncheckedBorderColor = NLine,
    ),
)

@Composable
fun DotDivider() = Canvas(Modifier.fillMaxWidth().height(3.dp)) {
    drawLine(NLine, Offset(0f, 1f), Offset(size.width, 1f), strokeWidth = 3f, cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 14f)))
}

@Composable
fun RoundBtn(icon: ImageVector, tint: Color = NRed, onClick: () -> Unit) = Box(
    Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF1C1C1C)).clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
) { Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp)) }

@Composable
fun TitleDesc(title: String, desc: String, modifier: Modifier = Modifier) = Column(modifier) {
    Text(title, color = NWhite, fontSize = 17.sp, fontWeight = FontWeight.Medium)
    Text(desc, color = NGray, fontSize = 13.sp)
}

@Composable
fun Screen(title: String, content: LazyListScope.() -> Unit) = LazyColumn(
    Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp),
    contentPadding = PaddingValues(bottom = 24.dp),
) {
    item {
        Row(Modifier.padding(top = 24.dp, start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(NRed))
            Spacer(Modifier.width(12.dp))
            Text(title, fontFamily = dotFont(), fontSize = 34.sp, color = NWhite)
        }
    }
    content()
}

fun Integration.icon(): ImageVector = when (this) {
    Integration.MEDIA -> Icons.Rounded.MusicNote
    Integration.GRAVL -> Icons.Rounded.FitnessCenter
    Integration.NAVIGATION -> Icons.Rounded.Navigation
    Integration.FLASHLIGHT -> Icons.Rounded.FlashlightOn
    Integration.CLOCK -> Icons.Rounded.Timer
    Integration.CHARGING -> Icons.Rounded.Bolt
    Integration.SPORTS -> Icons.Rounded.SportsSoccer
    Integration.VOICE -> Icons.Rounded.Mic
    Integration.PROGRESS -> Icons.Rounded.CloudDownload
}

// ───────── Tests ─────────
/** Lance le service si besoin, puis envoie le signal une fois l'île prête. */
private fun whenIslandReady(ctx: Context, go: () -> Unit) {
    if (IslandService.running) { go(); return }
    if (!Settings.canDrawOverlays(ctx) && !a11yEnabled(ctx)) {
        Toast.makeText(ctx, "Autorise d'abord l'accessibilité ou « Affichage par-dessus » (onglet ÎLE)", Toast.LENGTH_LONG).show(); return
    }
    Prefs.putBool(ctx, "service_on", true)
    ContextCompat.startForegroundService(ctx, Intent(ctx, IslandService::class.java))
    val h = Handler(Looper.getMainLooper())
    var tries = 0
    lateinit var poll: Runnable
    poll = Runnable {
        when {
            IslandService.running -> h.postDelayed(go, 150)
            ++tries < 20 -> h.postDelayed(poll, 100)
            else -> Toast.makeText(ctx, "Le service n'a pas démarré", Toast.LENGTH_SHORT).show()
        }
    }
    h.postDelayed(poll, 100)
}

fun testEvent(ctx: Context, e: IslandEvent) =
    whenIslandReady(ctx) { IslandBus.emit(Signal.Event(e, null, force = true)) }

fun testIntegration(ctx: Context, i: Integration) = whenIslandReady(ctx) {
<<<<<<< HEAD
    if (i == Integration.MEDIA) {
        val bmp = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(bmp)
        cv.drawColor(0xFF2F5D8A.toInt())
        val pt = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        pt.color = 0xFFD71921.toInt(); cv.drawCircle(62f, 34f, 18f, pt)
        pt.color = 0xFF14263A.toInt(); cv.drawCircle(30f, 96f, 52f, pt)
        IslandBus.emit(Signal.Live(LiveItem(
            Integration.MEDIA, "Midnight Drive", "Sample artist", ttlMs = 30000,
            actions = listOf(LiveAction("◀◀") {}, LiveAction("❚❚") {}, LiveAction("▶▶") {}),
            art = bmp, controls = MediaControls({}, {}, {}, {}),
            posMs = 84000, durMs = 240000, playing = true, stamp = android.os.SystemClock.elapsedRealtime(),
        ), force = true))
        return@whenIslandReady
    }
    val card = when (i) {
        Integration.CLOCK, Integration.GRAVL -> CardData("00:45", "TEMPS DE REPOS", "EXEMPLE", GlyphView.HOURGLASS, compact = "00:45")
        Integration.FLASHLIGHT -> CardData("LAMPE TORCHE", "70 % INTENSITÉ", null, GlyphView.POWER, compact = "ON", level = 0.7f, onLevel = {}, action = {})
        Integration.CHARGING -> CardData("55 %", "EN CHARGE", "45 MIN RESTANTES", GlyphView.BOLT, compact = "55 %",
            stats = listOf("3,9 V", "24,0 W", "30,0 °C"), fill = 0.55f)
        Integration.PROGRESS -> CardData("60 %", "TÉLÉCHARGEMENT", "EXEMPLE", GlyphView.BOLT, compact = "60 %")
        else -> CardData(i.title.uppercase(), "EXEMPLE", null, GlyphView.DOT, compact = "EXEMPLE")
    }
    IslandBus.emit(Signal.Live(LiveItem(i, i.title.uppercase(), "EXEMPLE", ttlMs = 20000, card = card), force = true))
=======
    val acts = if (i == Integration.MEDIA || i == Integration.FLASHLIGHT)
        listOf(LiveAction("◀◀") {}, LiveAction("❚❚") {}, LiveAction("▶▶") {}) else emptyList()
    val p = if (i == Integration.PROGRESS || i == Integration.NAVIGATION || i == Integration.CHARGING) 60 else null
    IslandBus.emit(Signal.Live(LiveItem(i, i.title.uppercase(), "EXEMPLE", p, ttlMs = 6000, actions = acts), force = true))
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
}

// ───────── App ─────────
@Composable
fun App() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
<<<<<<< HEAD
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    val close = { sub = null }
    Scaffold(containerColor = NBlack, bottomBar = { if (sub == null) BottomBar(tab) { tab = it } }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (sub) {
                "pos" -> SizePositionScreen(close)
                "anim" -> AnimationsScreen(close)
                "mini" -> MiniCapsuleScreen(close)
                "vibe" -> VibrationScreen(close)
                "vis" -> VisibilityScreen(close)
                "style" -> StyleScreen(close)
                else -> when (tab) {
                    0 -> HomeScreen { sub = it }
                    1 -> IntegrationsScreen()
                    2 -> EventsScreen()
                    else -> UpdateScreen()
                }
            }
=======
    Scaffold(containerColor = NBlack, bottomBar = { BottomBar(tab) { tab = it } }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) { 0 -> HomeScreen(); 1 -> IntegrationsScreen(); 2 -> EventsScreen(); else -> UpdateScreen() }
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        }
    }
}

@Composable
fun BottomBar(sel: Int, onSel: (Int) -> Unit) {
    val items = listOf("ÎLE", "APPS", "ÉVÉN.", "MAJ")
    Row(Modifier.fillMaxWidth().background(NBlack).navigationBarsPadding().padding(vertical = 10.dp)) {
        items.forEachIndexed { i, s ->
            Column(Modifier.weight(1f).clickable { onSel(i) }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(if (i == sel) NRed else Color.Transparent))
                Spacer(Modifier.height(6.dp))
                Text(s, fontFamily = dotFont(), fontSize = 14.sp, letterSpacing = 1.sp, color = if (i == sel) NWhite else NGray)
            }
        }
    }
}

// ───────── Personnalisation ─────────
@Composable
fun StyleSlider(label: String, key: String, def: Int, min: Int, max: Int, suffix: String = "") {
    val ctx = LocalContext.current
    var v by remember { mutableFloatStateOf(Prefs.int(ctx, key, def).toFloat()) }
    Text("$label : ${v.toInt()}$suffix", color = NWhite, modifier = Modifier.padding(top = 8.dp))
    Slider(v, { v = it; Prefs.putInt(ctx, key, it.toInt()); IslandService.overlay?.applyStyle() },
        valueRange = min.toFloat()..max.toFloat(),
        colors = SliderDefaults.colors(thumbColor = NRed, activeTrackColor = NRed, inactiveTrackColor = NLine))
}

@Composable
<<<<<<< HEAD
fun PrefSwitch(title: String, desc: String, key: String, def: Boolean) {
    val ctx = LocalContext.current
    var v by remember { mutableStateOf(Prefs.bool(ctx, key, def)) }
    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        TitleDesc(title, desc, Modifier.weight(1f))
        NSwitch(v) { v = it; Prefs.putBool(ctx, key, it); IslandService.overlay?.applyStyle() }
    }
}

@Composable
=======
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
fun ColorRow(label: String, key: String, def: Int) {
    val ctx = LocalContext.current
    var sel by remember { mutableIntStateOf(Prefs.int(ctx, key, def)) }
    Text(label, color = NWhite, modifier = Modifier.padding(top = 8.dp))
    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Prefs.PALETTE.forEach { c ->
            Box(Modifier.size(30.dp).clip(CircleShape).background(Color(c))
                .border(if (c == sel) 2.dp else 1.dp, if (c == sel) NWhite else NLine, CircleShape)
                .clickable { sel = c; Prefs.putInt(ctx, key, c); IslandService.overlay?.applyStyle() })
        }
    }
}

// ───────── Onglet ÎLE ─────────
@Composable
fun PermRow(name: String, desc: String, ok: Boolean, onGrant: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
) {
    TitleDesc(name, desc, Modifier.weight(1f))
    if (ok) Text("OK", fontFamily = dotFont(), color = NGray, fontSize = 16.sp)
    else Button(onClick = onGrant, shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = NRed, contentColor = Color.White)) {
        Text("ACCORDER", fontFamily = dotFont(), fontSize = 12.sp)
    }
}

@Composable
<<<<<<< HEAD
fun HomeScreen(onOpen: (String) -> Unit) {
=======
fun HomeScreen() {
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    val overlayOk = remember(tick) { Settings.canDrawOverlays(ctx) }
    val a11yOk = remember(tick) { a11yEnabled(ctx) }
    val listenerOk = remember(tick) { NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName) }
    val btOk = remember(tick) { ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED }
    val notifOk = remember(tick) { ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED }
    val dndOk = remember(tick) { ctx.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted }
    var running by remember(tick) { mutableStateOf(IslandService.running) }
<<<<<<< HEAD
=======
    var x by remember { mutableFloatStateOf(Prefs.int(ctx, "adj_x", 0).toFloat()) }
    var y by remember { mutableFloatStateOf(Prefs.int(ctx, "adj_y", 0).toFloat()) }
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121

    Screen("ÎLE") {
        item {
            Spacer(Modifier.height(20.dp))
            NCard {
                Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TitleDesc("Nothing Island", "Affiche l'île dynamique en haut de l'écran", Modifier.weight(1f))
                    NSwitch(running) { want ->
                        if (want) {
                            if (!overlayOk && !a11yOk) ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
                            else {
                                Prefs.putBool(ctx, "service_on", true)
                                ContextCompat.startForegroundService(ctx, Intent(ctx, IslandService::class.java))
                                running = true
                            }
                        } else {
                            Prefs.putBool(ctx, "service_on", false)
                            ctx.stopService(Intent(ctx, IslandService::class.java))
                            running = false
                        }
                    }
                }
            }
        }
        item {
            SectionTitle("Autorisations")
            NCard {
                PermRow("Accessibilité", "Recommandé : affiche l'île AU-DESSUS de la barre d'état (heure, icônes)", a11yOk) {
                    ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
                DotDivider()
                PermRow("Affichage par-dessus", "Alternative : l'île passe sous la barre d'état", overlayOk) {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
                }
                DotDivider()
                PermRow("Accès aux notifications", "Média, navigation, minuteurs, progression", listenerOk) {
                    ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
                DotDivider()
                PermRow("Notifications", "Notification du service", notifOk) { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                DotDivider()
                PermRow("Bluetooth", "Nom des appareils connectés", btOk) { launcher.launch(Manifest.permission.BLUETOOTH_CONNECT) }
                DotDivider()
                PermRow("Ne pas déranger", "Pour les événements Ne pas déranger", dndOk) {
                    ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                }
            }
        }
        item {
<<<<<<< HEAD
            SectionTitle("Réglages")
            NCard {
                NavRow("Taille et position", "Position X/Y, largeur, hauteur, centrage", Icons.Rounded.OpenWith) { onOpen("pos") }
                DotDivider()
                NavRow("Animations", "Style, rebond, durée", Icons.Rounded.Animation) { onOpen("anim") }
                DotDivider()
                NavRow("Mini capsule", "Forme, échelle, île au repos", Icons.Rounded.Smartphone) { onOpen("mini") }
                DotDivider()
                NavRow("Vibration", "Intensité et ce qui vibre", Icons.Rounded.Vibration) { onOpen("vibe") }
                DotDivider()
                NavRow("Visibilité", "Écran de verrouillage, par application", Icons.Rounded.Visibility) { onOpen("vis") }
                DotDivider()
                NavRow("Style et couleurs", "Arrondi, contour, couleurs, musique", Icons.Rounded.Palette) { onOpen("style") }
=======
            SectionTitle("Position (réglage fin)")
            NCard {
                Text("Ajustement horizontal", color = NWhite, modifier = Modifier.padding(top = 12.dp))
                Slider(x, { x = it; Prefs.putInt(ctx, "adj_x", it.toInt()); IslandService.overlay?.reposition() },
                    valueRange = -80f..80f, colors = SliderDefaults.colors(thumbColor = NRed, activeTrackColor = NRed, inactiveTrackColor = NLine))
                Text("Ajustement vertical", color = NWhite)
                Slider(y, { y = it; Prefs.putInt(ctx, "adj_y", it.toInt()); IslandService.overlay?.reposition() },
                    valueRange = -40f..40f, colors = SliderDefaults.colors(thumbColor = NRed, activeTrackColor = NRed, inactiveTrackColor = NLine))
            }
            Text("La position et la taille du trou de la caméra sont détectées automatiquement. Ajuste seulement si l'île est décalée.", color = NGray, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
        }
        item {
            var rt by remember { mutableIntStateOf(0) }
            SectionTitle("Personnalisation")
            key(rt) {
                NCard {
                    var idle by remember { mutableStateOf(Prefs.bool(ctx, "idle_pill", true)) }
                    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TitleDesc("Île au repos", "Petite pilule toujours visible autour de la caméra, comme l'iPhone", Modifier.weight(1f))
                        NSwitch(idle) { idle = it; Prefs.putBool(ctx, "idle_pill", it); IslandService.overlay?.applyStyle() }
                    }
                    DotDivider()
                    var guide by remember { mutableStateOf(Prefs.bool(ctx, "center_guide", true)) }
                    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TitleDesc("Cercle de centrage", "Anneau bleu : place la caméra pile dedans avec les curseurs de position", Modifier.weight(1f))
                        NSwitch(guide) { guide = it; Prefs.putBool(ctx, "center_guide", it); IslandService.overlay?.applyStyle() }
                    }
                    DotDivider()
                    var hl by remember { mutableStateOf(Prefs.bool(ctx, "hide_landscape", true)) }
                    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TitleDesc("Masquer en paysage", "Cache l'île quand tu regardes une vidéo en plein écran", Modifier.weight(1f))
                        NSwitch(hl) { hl = it; Prefs.putBool(ctx, "hide_landscape", it); IslandService.overlay?.applyStyle() }
                    }
                    DotDivider()
                    StyleSlider("Taille", "size_pct", 90, 60, 140, " %")
                    StyleSlider("Longueur", "len_adj", 0, -30, 150, " dp")
                    StyleSlider("Durée des animations", "anim_ms", 380, 150, 800, " ms")
                    StyleSlider("Marge autour de la caméra", "gap_adj", 4, -6, 24, " dp")
                    StyleSlider("Arrondi (île agrandie)", "corner_dp", 26, 8, 40, " dp")
                    StyleSlider("Épaisseur du contour", "outline_w", 0, 0, 4, " dp")
                    ColorRow("Couleur de fond", "c_bg", 0xFF000000.toInt())
                    ColorRow("Couleur du texte", "c_text", 0xFFFFFFFF.toInt())
                    ColorRow("Couleur d'accent (point, barre)", "c_accent", 0xFFD71921.toInt())
                    ColorRow("Couleur du contour", "c_outline", 0xFFFFFFFF.toInt())
                }
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
            }
            TextButton(onClick = { testEvent(ctx, IslandEvent.APP_UPDATED) }) {
                Text("TESTER L'ANIMATION", fontFamily = dotFont(), color = NRed, fontSize = 12.sp)
            }
<<<<<<< HEAD
=======
            TextButton(onClick = { Prefs.reset(ctx, Prefs.STYLE_KEYS); IslandService.overlay?.applyStyle(); rt++ }) {
                Text("RÉINITIALISER LE STYLE", fontFamily = dotFont(), color = NGray, fontSize = 12.sp)
            }
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
        }
    }
}

// ───────── Onglet APPS (intégrations & ordre) ─────────
@Composable
fun IntegrationsScreen() {
    val ctx = LocalContext.current
    var master by remember { mutableStateOf(Prefs.bool(ctx, "integrations_master")) }
    var order by remember { mutableStateOf(Prefs.order(ctx)) }

    fun move(i: Int, dir: Int) {
        val j = i + dir
        if (j !in order.indices) return
        order = order.toMutableList().also { val t = it[i]; it[i] = it[j]; it[j] = t }
        Prefs.setOrder(ctx, order)
    }

    Screen("APPS") {
        item {
            Spacer(Modifier.height(20.dp))
            NCard {
                Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TitleDesc("Tout activer / désactiver", "Interrupteur général des intégrations", Modifier.weight(1f))
                    NSwitch(master) { master = it; Prefs.putBool(ctx, "integrations_master", it) }
                }
            }
        }
        item {
            SectionTitle("Intégrations et ordre")
            Text("Choisis quelles apps peuvent apparaître dans l'île et leur ordre.", color = NGray, fontSize = 13.sp,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 10.dp))
            NCard {
                order.forEachIndexed { idx, i ->
                    var on by remember(i) { mutableStateOf(Prefs.integrationOn(ctx, i)) }
                    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF1C1C1C)), contentAlignment = Alignment.Center) {
                            Icon(i.icon(), null, tint = NWhite)
                        }
                        Spacer(Modifier.width(12.dp))
                        TitleDesc(i.title, i.desc, Modifier.weight(1f))
                        RoundBtn(Icons.Rounded.PlayArrow) { testIntegration(ctx, i) }
                        Spacer(Modifier.width(6.dp))
                        NSwitch(on) { on = it; Prefs.putIntegrationOn(ctx, i, it) }
                        Column {
                            Icon(Icons.Rounded.KeyboardArrowUp, null, tint = NGray, modifier = Modifier.size(24.dp).clickable { move(idx, -1) })
                            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = NGray, modifier = Modifier.size(24.dp).clickable { move(idx, 1) })
                        }
                    }
                    if (idx < order.lastIndex) DotDivider()
                }
            }
        }
    }
}

// ───────── Onglet ÉVÉN. ─────────
@Composable
fun EventsScreen() {
    val ctx = LocalContext.current
    var sec by remember { mutableIntStateOf(Prefs.int(ctx, "display_sec", 5)) }
    var master by remember { mutableStateOf(Prefs.bool(ctx, "events_master")) }

    Screen("ÉVÉN.") {
        item {
            SectionTitle("Durée d'affichage")
            NCard {
                Text("Temps d'affichage", color = NWhite, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 12.dp))
                Text("Durée pendant laquelle une pastille d'événement reste visible.", color = NGray, fontSize = 13.sp)
                Row(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 5, 10, 20, 30).forEach { s ->
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                .background(if (sec == s) NRed else Color(0xFF1E1E1E))
                                .clickable { sec = s; Prefs.putInt(ctx, "display_sec", s) }.padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text("${s}s", fontFamily = dotFont(), color = Color.White, fontSize = 15.sp) }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            NCard {
                Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TitleDesc("Tout activer / désactiver", "Interrupteur général des événements de capsule", Modifier.weight(1f))
                    NSwitch(master) { master = it; Prefs.putBool(ctx, "events_master", it) }
                }
            }
        }
        item {
            SectionTitle("Événements individuels")
            NCard {
                val all = IslandEvent.values()
                all.forEachIndexed { idx, e ->
                    var on by remember(e) { mutableStateOf(Prefs.eventOn(ctx, e)) }
                    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TitleDesc(e.title, e.desc, Modifier.weight(1f))
                        RoundBtn(Icons.Rounded.PlayArrow) { testEvent(ctx, e) }
                        Spacer(Modifier.width(8.dp))
                        NSwitch(on) { on = it; Prefs.putEventOn(ctx, e, it) }
                    }
                    if (idx < all.lastIndex) DotDivider()
                }
            }
        }
    }
}

// ───────── Onglet MAJ (GitHub) ─────────
@Composable
fun UpdateScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    var release by remember { mutableStateOf<Release?>(null) }
    var busy by remember { mutableStateOf(false) }
    var pct by remember { mutableIntStateOf(-1) }

    fun check() {
        scope.launch {
            busy = true; status = "Recherche…"
            try {
                val r = Updater.latest()
                if (r == null) { release = null; status = "Aucune release (avec .apk) trouvée sur GitHub." }
                else if (Updater.isNewer(r.version, BuildConfig.VERSION_NAME)) { release = r; status = "Version ${r.version} disponible" }
                else { release = null; status = "Tu es à jour." }
            } catch (e: Exception) { status = "Erreur : ${e.message}" }
            busy = false
        }
    }
    LaunchedEffect(Unit) { check() }

    Screen("MAJ") {
        item {
            Spacer(Modifier.height(20.dp))
            NCard {
                Column(Modifier.padding(vertical = 14.dp)) {
                    Text("VERSION ACTUELLE", fontFamily = dotFont(), color = NGray, fontSize = 12.sp)
                    Text(BuildConfig.VERSION_NAME, fontFamily = dotFont(), color = NWhite, fontSize = 40.sp)
                    Text("github.com/${BuildConfig.GITHUB_REPO}", color = NGray, fontSize = 13.sp)
                }
            }
        }
        item {
            SectionTitle("Mise à jour")
            NCard {
                Column(Modifier.padding(vertical = 14.dp)) {
                    Text(status, color = NWhite, fontSize = 16.sp)
                    release?.let { r ->
                        if (r.notes.isNotBlank()) Text(r.notes.take(400), color = NGray, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                    }
                    if (pct in 0..100) {
                        LinearProgressIndicator(progress = { pct / 100f }, color = NRed, trackColor = NLine,
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
                    }
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { check() }, enabled = !busy, shape = RoundedCornerShape(50)) {
                            Text("VÉRIFIER", fontFamily = dotFont(), color = NWhite)
                        }
                        release?.let { r ->
                            Button(
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        try {
                                            val f = Updater.download(ctx, r) { pct = it }
                                            pct = -1
                                            Updater.install(ctx, f)
                                        } catch (e: Exception) { status = "Erreur : ${e.message}" }
                                        busy = false
                                    }
                                },
                                enabled = !busy, shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = NRed, contentColor = Color.White),
                            ) { Text("INSTALLER", fontFamily = dotFont()) }
                        }
                    }
                }
            }
        }
    }
}
