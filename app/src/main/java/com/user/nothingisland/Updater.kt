package com.user.nothingisland

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class Release(val version: String, val notes: String, val apkUrl: String)

/** Mises à jour via GitHub Releases : cherche la dernière release, télécharge l'.apk, lance l'installation. */
object Updater {
    suspend fun latest(): Release? = withContext(Dispatchers.IO) {
        val c = URL("https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest")
            .openConnection() as HttpURLConnection
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.connectTimeout = 10000; c.readTimeout = 15000
        try {
            if (c.responseCode == 404) return@withContext null
            if (c.responseCode != 200) throw IllegalStateException("GitHub a répondu HTTP ${c.responseCode}")
            return@withContext parse(JSONObject(c.inputStream.bufferedReader().readText()))
        } finally { c.disconnect() }
    }

    private fun parse(j: JSONObject): Release? {
        val assets = j.getJSONArray("assets")
        var url: String? = null
        for (k in 0 until assets.length()) {
            val a = assets.getJSONObject(k)
            if (a.getString("name").endsWith(".apk")) { url = a.getString("browser_download_url"); break }
        }
        if (url == null) return null
        return Release(j.getString("tag_name").removePrefix("v"), j.optString("body"), url)
    }

    fun isNewer(remote: String, local: String): Boolean {
        val r = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val l = local.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }; val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    suspend fun download(ctx: Context, r: Release, onProgress: (Int) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val out = File(dir, "NothingIsland-${r.version}.apk")
        val c = URL(r.apkUrl).openConnection() as HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 30000
        if (c.responseCode != 200) throw IllegalStateException("Téléchargement impossible (HTTP ${c.responseCode})")
        val total = c.contentLengthLong
        c.inputStream.use { input ->
            out.outputStream().use { o ->
                val buf = ByteArray(64 * 1024); var done = 0L
                while (true) {
                    val n = input.read(buf); if (n < 0) break
                    o.write(buf, 0, n); done += n
                    if (total > 0) onProgress((done * 100 / total).toInt())
                }
            }
        }
        out
    }

    /** Vérifie avant l'installation : signature identique et version plus récente. Renvoie un message d'erreur clair sinon. */
    @Suppress("DEPRECATION")
    private fun precheck(ctx: Context, apk: File): String? = runCatching {
        val pm = ctx.packageManager
        val flag = android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
        val cand = pm.getPackageArchiveInfo(apk.path, flag) ?: return@runCatching "APK illisible ou corrompu."
        val cur = pm.getPackageInfo(ctx.packageName, flag)
        if (cand.longVersionCode <= cur.longVersionCode)
            return@runCatching "Cette version n'est pas plus récente que celle installée (code ${cand.longVersionCode} ≤ ${cur.longVersionCode}). Republie avec un numéro plus grand."
        val a = cand.signingInfo?.apkContentsSigners?.map { it.toByteArray().contentHashCode() }?.toSet()
        val b = cur.signingInfo?.apkContentsSigners?.map { it.toByteArray().contentHashCode() }?.toSet()
        if (a != null && b != null && a != b)
            "Signature différente : désinstalle Nothing Island puis installe l'APK de la release une seule fois."
        else null
    }.getOrNull()

    fun install(ctx: Context, apk: File) {
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        precheck(ctx, apk)?.let { throw IllegalStateException(it) }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", apk)
        ctx.startActivity(Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
