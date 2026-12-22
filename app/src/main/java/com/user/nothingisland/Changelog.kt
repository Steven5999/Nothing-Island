package com.user.nothingisland

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Lien d'invitation Discord : à remplir quand le serveur sera créé. */
private const val DISCORD_URL = ""

private val NEWS = listOf(
    "Paysage : tous les réglages sont dans « Taille et position », avec un aperçu en direct",
    "Menus d'appui long : à la place et à la taille de la carte, nouveau design à icônes rouges",
    "Batterie faible : menu refait, texte aligné et barre de niveau",
    "Allumage : la lueur animée en rouge",
    "Événements : rouge quand c'est activé ou connecté, blanc quand c'est désactivé ou déconnecté",
    "Cadenas de déverrouillage : plus d'espace entre la boucle et le corps",
    "« Déverrouillé » et les autres états s'affichent en entier",
    "Effets de message : rejoués au retour si le téléphone était verrouillé, mentions « envoyé avec l'effet… » reconnues",
)

/** Onglet Mise à jour : nouveautés de la version et liens du projet. */
@Composable
fun WhatsNewSection() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    fun open(url: String) {
        Sfx.play(ctx)
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
    SectionTitle("Nouveautés ${BuildConfig.VERSION_NAME}")
    NCard {
        Column(Modifier.padding(vertical = 14.dp)) {
            NEWS.forEach { Text("• $it", color = NGray, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp)) }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { open("https://github.com/${BuildConfig.GITHUB_REPO}") }, shape = RoundedCornerShape(50)) {
                    Text("GITHUB", fontFamily = dotFont(), color = NWhite)
                }
                OutlinedButton(onClick = { open(DISCORD_URL) }, enabled = DISCORD_URL.isNotEmpty(), shape = RoundedCornerShape(50)) {
                    Text(if (DISCORD_URL.isEmpty()) "DISCORD (BIENTÔT)" else "DISCORD", fontFamily = dotFont(), color = if (DISCORD_URL.isEmpty()) NGray else NWhite)
                }
            }
        }
    }
}
