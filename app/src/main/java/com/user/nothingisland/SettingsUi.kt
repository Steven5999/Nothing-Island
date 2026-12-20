package com.user.nothingisland

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ───────── Composants communs (inspirés des écrans de réglage de l'autre appli) ─────────

/** Écran secondaire : bouton retour + titre, et un bouton flottant optionnel en bas. */
@Composable
fun SubScreen(
    title: String,
    onBack: () -> Unit,
    bottom: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 120.dp),
        ) {
            item {
                Row(Modifier.padding(top = 20.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundBtn(Icons.AutoMirrored.Rounded.ArrowBack, NWhite, onBack)
                    Spacer(Modifier.width(14.dp))
                    Text(title, fontFamily = dotFont(), fontSize = 28.sp, color = NWhite)
                }
            }
            content()
        }
        if (bottom != null) {
            Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp)) { bottom() }
        }
    }
}

@Composable
fun FloatingAction(text: String, icon: ImageVector, onClick: () -> Unit) = Button(
    onClick = onClick, shape = RoundedCornerShape(50),
    colors = ButtonDefaults.buttonColors(containerColor = NWhite, contentColor = Color.Black),
    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
) {
    Icon(icon, null, modifier = Modifier.size(22.dp))
    Spacer(Modifier.width(10.dp))
    Text(text.uppercase(), fontFamily = dotFont(), fontSize = 14.sp)
}

@Composable
fun NavRow(title: String, desc: String, icon: ImageVector, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF1C1C1C)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = NWhite)
    }
    Spacer(Modifier.width(12.dp))
    TitleDesc(title, desc, Modifier.weight(1f))
    Icon(Icons.Rounded.ChevronRight, null, tint = NGray)
}

@Composable
fun Hint(text: String) = Text(
    text, color = NGray, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
)

@Composable
fun ResetButton(label: String = "Réinitialiser", onClick: () -> Unit) = TextButton(onClick = onClick) {
    Text(label.uppercase(), fontFamily = dotFont(), color = NGray, fontSize = 12.sp)
}

/** Curseur avec boutons − / + , valeur affichée et action de remise à zéro (ex. « Centrer »). */
@Composable
fun NumberSlider(
    label: String, value: Int, min: Int, max: Int, unit: String = "", step: Int = 1,
    onChange: (Int) -> Unit, resetLabel: String? = null, onReset: (() -> Unit)? = null,
    minusIcon: ImageVector = Icons.Rounded.Remove, plusIcon: ImageVector = Icons.Rounded.Add,
) {
    val ctx = LocalContext.current
    Column(Modifier.padding(top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = NWhite, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(10.dp))
            Text("$value$unit", fontFamily = dotFont(), color = NGray, fontSize = 15.sp)
            Spacer(Modifier.weight(1f))
            if (resetLabel != null && onReset != null) {
                Text(
                    resetLabel.uppercase(), fontFamily = dotFont(), color = NRed, fontSize = 12.sp,
                    modifier = Modifier.clickable { Haptics.pulse(ctx, "app"); onReset() }.padding(8.dp),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBtn(minusIcon, NWhite) { Haptics.pulse(ctx, "app"); onChange((value - step).coerceIn(min, max)) }
            Slider(
                value.toFloat(), { onChange((Math.round(it / step) * step).coerceIn(min, max)) },
                valueRange = min.toFloat()..max.toFloat(),
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                colors = SliderDefaults.colors(thumbColor = NRed, activeTrackColor = NRed, inactiveTrackColor = NLine),
            )
            RoundBtn(plusIcon, NWhite) { Haptics.pulse(ctx, "app"); onChange((value + step).coerceIn(min, max)) }
        }
    }
}

/** NumberSlider relié à une préférence. `tick` force la relecture après une réinitialisation. */
@Composable
fun PrefSlider(
    label: String, key: String, def: Int, min: Int, max: Int, unit: String = "", step: Int = 1,
    resetLabel: String? = null, tick: Int = 0,
    minusIcon: ImageVector = Icons.Rounded.Remove, plusIcon: ImageVector = Icons.Rounded.Add,
    onValue: (Int) -> Unit = {},
) {
    val ctx = LocalContext.current
    var v by remember(tick) { mutableIntStateOf(Prefs.int(ctx, key, def)) }
    fun set(n: Int) {
        v = n; Prefs.putInt(ctx, key, n); onValue(n)
        if (key == "adj_x" || key == "adj_y") IslandService.overlay?.reposition() else IslandService.overlay?.applyStyle()
    }
    NumberSlider(label, v, min, max, unit, step, { set(it) }, resetLabel, { set(def) }, minusIcon, plusIcon)
}

/** Sélecteur segmenté (Aucun / Normal / Élevé / Max…). */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF1A1A1A)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, s ->
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                    .background(if (i == selected) NRed else Color.Transparent)
                    .clickable { if (i != selected) { Haptics.pulse(ctx, "app"); onSelect(i) } }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(s, fontFamily = dotFont(), fontSize = 13.sp, maxLines = 1, color = if (i == selected) Color.White else NGray)
            }
        }
    }
}

@Composable
fun PrefSegmented(
    title: String, options: List<String>, key: String, def: Int, tick: Int = 0,
    onValue: (Int) -> Unit = {},
) {
    val ctx = LocalContext.current
    var v by remember(tick) { mutableIntStateOf(Prefs.int(ctx, key, def)) }
    SectionTitle(title)
    Segmented(options, v) { v = it; Prefs.putInt(ctx, key, it); onValue(it); IslandService.overlay?.applyStyle() }
}

@Composable
fun PrefToggle(title: String, desc: String, key: String, def: Boolean, tick: Int = 0, onValue: (Boolean) -> Unit = {}) {
    val ctx = LocalContext.current
    var v by remember(tick) { mutableStateOf(Prefs.bool(ctx, key, def)) }
    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        TitleDesc(title, desc, Modifier.weight(1f))
        NSwitch(v) { v = it; Prefs.putBool(ctx, key, it); onValue(it); Haptics.pulse(ctx, "app"); IslandService.overlay?.applyStyle() }
    }
}

fun resetPrefs(ctx: android.content.Context, keys: List<String>) {
    Prefs.reset(ctx, keys)
    IslandService.overlay?.applyStyle()
}

/** Aperçu : 0 = caméra seule (réduite), 1 = mini capsule. Reflète forme et échelle en direct. */
@Composable
fun IslandPreview(mini: Boolean, squircle: Boolean = false, scalePct: Int = 90, offsetX: Int = 0, offsetY: Int = 0) {
    val k = scalePct / 90f
    val h = (30 * k).dp
    val w = (112 * k).dp
    Box(
        Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(28.dp)).background(NCard),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(Modifier.padding(top = 36.dp).offset(x = (offsetX / 2).dp, y = (offsetY / 2).dp), contentAlignment = Alignment.Center) {
            if (mini) {
                Box(Modifier.size(w, h).clip(if (squircle) RoundedCornerShape(11.dp) else RoundedCornerShape(50)).background(Color.Black))
            }
            Box(Modifier.size(22.dp).clip(CircleShape).background(if (mini) Color(0xFF3A3A3A) else Color.Black))
        }
    }
}

// ───────── Écrans ─────────

private const val POS_KEYS_HINT = "Place le cercle de centrage pile sur la caméra : l'île doit l'entourer sans déborder."

@Composable
fun SizePositionScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var x by remember { mutableIntStateOf(Prefs.int(ctx, "adj_x", 0)) }
    var y by remember { mutableIntStateOf(Prefs.int(ctx, "adj_y", 0)) }
    SubScreen("Taille et position", onBack) {
        item { Spacer(Modifier.height(16.dp)); SectionTitle("Exemple"); IslandPreview(mini = true, offsetX = x, offsetY = y); Hint(POS_KEYS_HINT) }
        item {
            key(tick) {
                NCard {
                    PrefToggle("Cercle de centrage", "Anneau bleu autour de la caméra", "center_guide", true, tick)
                    DotDivider()
                    PrefSlider("Position X", "adj_x", 0, -80, 80, " dp", resetLabel = "Centrer", tick = tick,
                        minusIcon = Icons.Rounded.ChevronLeft, plusIcon = Icons.Rounded.ChevronRight) { x = it }
                    PrefSlider("Position Y", "adj_y", 0, -40, 40, " dp", resetLabel = "Centrer", tick = tick,
                        minusIcon = Icons.Rounded.KeyboardArrowUp, plusIcon = Icons.Rounded.KeyboardArrowDown) { y = it }
                    PrefSlider("Largeur", "len_adj", 0, -30, 150, " dp", resetLabel = "Réinitialiser", tick = tick)
                    PrefSlider("Hauteur", "h_adj", 0, -8, 16, " dp", resetLabel = "Réinitialiser", tick = tick)
                    PrefSlider("Taille globale", "size_pct", 90, 60, 140, " %", step = 5, resetLabel = "Réinitialiser", tick = tick)
                    PrefSlider("Marge autour de la caméra", "gap_adj", 4, -6, 24, " dp", resetLabel = "Réinitialiser", tick = tick)
                    Spacer(Modifier.height(8.dp))
                }
            }
            Hint("La position et la taille du trou de la caméra sont détectées automatiquement. Ajuste seulement si l'île est décalée.")
            SectionTitle("Limites (anti-débordement)")
            key(tick) {
                NCard {
                    PrefSlider("Largeur max de l'île", "max_w_pct", 100, 40, 100, " %", step = 5, resetLabel = "Réinitialiser", tick = tick)
                    PrefSlider("Marge d'écran", "edge_margin", 24, 4, 64, " dp", resetLabel = "Réinitialiser", tick = tick)
                    PrefSlider("Largeur max de la carte", "max_card_w", 372, 240, 480, " dp", step = 4, resetLabel = "Réinitialiser", tick = tick)
                    PrefSlider("Hauteur max de la carte", "max_card_h", 600, 160, 600, " dp", step = 10, resetLabel = "Réinitialiser", tick = tick)
                    Spacer(Modifier.height(8.dp))
                }
            }
            Hint("L'île et les cartes ne dépassent jamais ces tailles, quel que soit le contenu. La position est aussi bornée pour rester dans l'écran.")
            ResetButton("Tout réinitialiser") {
                resetPrefs(ctx, listOf("adj_x", "adj_y", "len_adj", "h_adj", "size_pct", "gap_adj", "max_w_pct", "edge_margin", "max_card_w", "max_card_h")); x = 0; y = 0; tick++
            }
        }
    }
}

@Composable
fun AnimationsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var mini by remember { mutableStateOf(false) }
    var ms by remember(tick) { mutableIntStateOf(Prefs.int(ctx, "anim_ms", 380)) }
    SubScreen("Animations", onBack, bottom = {
        FloatingAction("Animer", Icons.Rounded.PlayArrow) { testEvent(ctx, IslandEvent.APP_UPDATED) }
    }) {
        item {
            Spacer(Modifier.height(16.dp))
            IslandPreview(mini = mini, squircle = Prefs.int(ctx, "idle_shape", 0) == 1)
            SectionTitle("État de l'aperçu")
            Segmented(listOf("Réduite", "Mini"), if (mini) 1 else 0) { mini = it == 1 }
            key(tick) {
                PrefSegmented("Style d'animation d'expansion", listOf("Comme un fruit", "Comme un robot"), "anim_style", 0, tick)
                PrefSegmented("Intensité du rebond", listOf("Aucun", "Normal", "Élevé", "Max"), "bounce", 1, tick)
                SectionTitle("Durée de l'animation")
                NCard {
                    NumberSlider("Durée", ms * 100 / 380, 40, 210, " %", step = 10, onChange = {
                        ms = it * 380 / 100; Prefs.putInt(ctx, "anim_ms", ms)
                    }, resetLabel = "Réinitialiser", onReset = { ms = 380; Prefs.putInt(ctx, "anim_ms", 380) })
                    Spacer(Modifier.height(8.dp))
                }
                PrefSegmented("Intensité des effets", listOf("Aucun", "Normal", "Intense"), "fx_level", 1, tick)
                Hint("Normal : éclat du contour et pulsation du point. Intense : en plus, pop élastique de la capsule.")
                SectionTitle("Autre")
                NCard {
                    PrefToggle("Effet au toucher", "La capsule s'enfonce puis rebondit quand tu appuies dessus", "press_fx", true, tick)
                    DotDivider()
                    PrefToggle("Réduire les animations", "Plus court, sans rebond ni effets. Utile si le mouvement gêne.", "reduce_anim", false, tick)
                }
            }
            ResetButton { resetPrefs(ctx, listOf("anim_ms", "bounce", "anim_style", "reduce_anim", "fx_level", "press_fx")); tick++ }
        }
    }
}

@Composable
fun VibrationScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    SubScreen("Vibration", onBack) {
        item {
            Spacer(Modifier.height(16.dp))
            NCard {
                Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = NRed)
                    Spacer(Modifier.width(14.dp))
                    TitleDesc("Astuce", "Les boutons des cartes (lecteur, lampe…) n'ont pas de vibration séparée : ils suivent « Gestes ».")
                }
            }
            key(tick) {
                PrefSegmented("Intensité", listOf("Non", "Légère", "Moyenne", "Forte"), "haptic_level", 1, tick) { Haptics.preview(ctx, it) }
                SectionTitle("Ce qui vibre")
                NCard {
                    PrefToggle("Ouverture et fermeture", "Quand la capsule se déploie, se réduit ou se replie", "haptic_open", true, tick)
                    DotDivider()
                    PrefToggle("Gestes", "Appuis et balayages sur la capsule, changement de carte", "haptic_gesture", true, tick)
                    DotDivider()
                    PrefToggle("Dans l'application", "Interrupteurs, curseurs et boutons dans les réglages", "haptic_app", true, tick)
                }
            }
            ResetButton { resetPrefs(ctx, listOf("haptic_level", "haptic_open", "haptic_gesture", "haptic_app")); tick++ }
        }
    }
}

private class AppEntry(val label: String, val pkg: String, val icon: ImageBitmap)

private fun loadApps(ctx: android.content.Context): List<AppEntry> {
    val pm = ctx.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .distinctBy { it.activityInfo.packageName }
        .filter { it.activityInfo.packageName != ctx.packageName }
        .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm).toBitmap(96, 96).asImageBitmap()) }
        .sortedBy { it.label.lowercase() }
}

@Composable
fun VisibilityScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val apps by produceState<List<AppEntry>>(emptyList()) { value = withContext(Dispatchers.Default) { runCatching { loadApps(ctx) }.getOrDefault(emptyList()) } }
    val a11y = remember { a11yEnabled(ctx) }
    SubScreen("Visibilité de la capsule", onBack) {
        item {
            SectionTitle("Visibilité globale")
            NCard {
                Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF1C1C1C)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Lock, null, tint = NWhite)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        PrefToggle("Île sur l'écran de verrouillage", "Selon le système ou le firmware, elle peut ne pas s'afficher correctement.", "lock_vis", true)
                    }
                }
            }
            SectionTitle("Visibilité dans les applications")
            if (!a11y) Hint("Nécessite le service d'accessibilité (onglet ÎLE) pour détecter l'application au premier plan.")
            Spacer(Modifier.height(8.dp))
        }
        items(apps, key = { it.pkg }) { e ->
            var on by remember(e.pkg) { mutableStateOf(Prefs.bool(ctx, "app_vis_${e.pkg}", true)) }
            Row(
                Modifier.padding(bottom = 6.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(NCard).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(e.icon, null, Modifier.size(44.dp).clip(CircleShape))
                Spacer(Modifier.width(12.dp))
                TitleDesc(e.label, e.pkg, Modifier.weight(1f))
                NSwitch(on) {
                    on = it; Prefs.putBool(ctx, "app_vis_${e.pkg}", it); Haptics.pulse(ctx, "app")
                    IslandService.overlay?.refresh()
                }
            }
        }
    }
}

@Composable
fun MiniCapsuleScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var shape by remember(tick) { mutableIntStateOf(Prefs.int(ctx, "idle_shape", 0)) }
    var scale by remember(tick) { mutableIntStateOf(Prefs.int(ctx, "size_pct", 90)) }
    SubScreen("Mini capsule", onBack, bottom = {
        FloatingAction("Terminé", Icons.Rounded.Check, onBack)
    }) {
        item {
            Spacer(Modifier.height(16.dp))
            IslandPreview(mini = true, squircle = shape == 1, scalePct = scale)
            key(tick) {
                PrefSegmented("Forme", listOf("Ronde", "Squircle"), "idle_shape", 0, tick) { shape = it }
                SectionTitle("Affichage")
                NCard {
                    PrefToggle("Île au repos", "Petite pilule toujours visible autour de la caméra", "idle_pill", true, tick)
                    DotDivider()
                    PrefToggle("Masquer en paysage", "Cache l'île pendant une vidéo en plein écran", "hide_landscape", true, tick)
                    DotDivider()
                    PrefSlider("Échelle", "size_pct", 90, 60, 140, " %", step = 5, resetLabel = "Réinitialiser", tick = tick) { scale = it }
                    PrefSlider("Marge autour de la caméra", "gap_adj", 4, -6, 24, " dp", resetLabel = "Réinitialiser", tick = tick)
                    Spacer(Modifier.height(8.dp))
                }
            }
            ResetButton { resetPrefs(ctx, listOf("idle_shape", "idle_pill", "hide_landscape", "size_pct", "gap_adj")); tick++ }
        }
    }
}

@Composable
fun StyleScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    SubScreen("Style et couleurs", onBack) {
        item {
            key(tick) {
                SectionTitle("Forme et contour")
                NCard {
                    StyleSlider("Arrondi (île agrandie)", "corner_dp", 34, 8, 40, " dp")
                    StyleSlider("Épaisseur du contour", "outline_w", 0, 0, 4, " dp")
                }
                SectionTitle("Couleurs")
                NCard {
                    ColorRow("Couleur de fond", "c_bg", 0xFF000000.toInt())
                    ColorRow("Couleur du texte", "c_text", 0xFFFFFFFF.toInt())
                    ColorRow("Couleur d'accent (point, barre)", "c_accent", 0xFFD71921.toInt())
                    ColorRow("Couleur du contour", "c_outline", 0xFFFFFFFF.toInt())
                }
                SectionTitle("Style musique et capsule")
                NCard {
                    PrefSwitch("Couleurs dynamiques", "La carte musique prend la couleur de la pochette", "dynamic_color", true)
                    DotDivider()
                    PrefSwitch("Pochette qui tourne", "Fait tourner la pochette pendant la lecture", "spin_art", true)
                    DotDivider()
                    PrefSwitch("Lueur animée", "Une lumière tourne autour de la capsule au repos", "glow", false)
                    ColorRow("Couleur de la lueur", "c_glow", 0xFFD71921.toInt())
                    DotDivider()
                    PrefSwitch("Protection anti-marquage", "Atténue peu à peu l'île quand elle reste affichée (écran OLED)", "burnin", true)
                    DotDivider()
                    StyleSlider("Réduction de la musique en pause", "media_collapse", 30, 5, 120, " s")
                }
            }
            ResetButton("Réinitialiser le style") {
                resetPrefs(ctx, listOf("corner_dp", "outline_w", "c_bg", "c_text", "c_accent", "c_outline", "glow", "c_glow", "dynamic_color", "spin_art", "burnin", "media_collapse")); tick++
            }
        }
    }
}
