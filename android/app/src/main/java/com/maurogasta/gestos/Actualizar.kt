package com.maurogasta.gestos

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import org.json.JSONObject

/* gestos-apk-5 (2-dic-2026, Mauro: «que le llegue el mensaje de que está disponible para actualizar y se actualice», para todas las APK).
   Lo ÚNICO que la app hace por internet: preguntarle a GitHub (a lo sumo cada 6 h) el título del release «ultimo» —«gestos · corrida N»,
   N = el `versionCode` que pone el workflow— y, si la persona toca «Actualizar», bajar esa APK. No manda ningún dato. Si hay una más nueva,
   aparece una barra arriba de la pantalla y una notificación; «Actualizar» baja la APK y Android pide confirmar la instalación, que va ENCIMA
   (la firma es fija desde esta versión: android/firma/). Un hilo nunca tira. */

const val RELEASE_ULTIMO = "https://api.github.com/repos/maurogasta-crypto/gestos/releases/tags/ultimo"
const val APK_ULTIMA = "https://github.com/maurogasta-crypto/gestos/releases/download/ultimo/gestos.apk"
const val EXTRA_ACTUALIZAR = "actualizar"
private const val CANAL = "actualizar"
private const val CADA = 6 * 3600_000L

fun corridaDelTitulo(t: String?): Int? = Regex("""corrida (\d+)""").find(t.orEmpty())?.groupValues?.get(1)?.toIntOrNull()
fun hayVersionNueva(instalada: Long, publicada: Int?): Boolean = publicada != null && publicada > instalada

object Actualizar {
    private fun prefs(c: Context) = c.getSharedPreferences("actualizar", Context.MODE_PRIVATE)
    private fun anotar(t: String) { Log.i("Theremin", t) }

    fun instalada(c: Context): Long {
        val p = c.packageManager.getPackageInfo(c.packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) p.longVersionCode else @Suppress("DEPRECATION") p.versionCode.toLong()
    }

    fun nueva(c: Context): Int? = prefs(c).getInt("nueva", 0).takeIf { hayVersionNueva(instalada(c), it) }

    fun revisar(c: Context, alTerminar: (Int?) -> Unit = {}) {
        val p = prefs(c)
        val ahora = System.currentTimeMillis()
        if (ahora - p.getLong("mirado", 0) < CADA) { alTerminar(nueva(c)); return }
        thread {
            try {
                val con = URL(RELEASE_ULTIMO).openConnection() as HttpURLConnection
                con.connectTimeout = 10_000; con.readTimeout = 15_000
                con.setRequestProperty("Accept", "application/vnd.github+json")
                con.setRequestProperty("User-Agent", "theremin-android")
                val n = corridaDelTitulo(JSONObject(con.inputStream.bufferedReader().use { it.readText() }).optString("name"))
                p.edit().putLong("mirado", ahora).putInt("nueva", n ?: 0).apply()
                val nv = nueva(c)
                if (nv != null && p.getInt("avisada", 0) != nv) { avisar(c, nv); p.edit().putInt("avisada", nv).apply() }
                alTerminar(nv)
            } catch (e: Throwable) {
                anotar("actualizar: no se pudo mirar (${e.javaClass.simpleName})")
                try { alTerminar(nueva(c)) } catch (_: Throwable) { }
            }
        }
    }

    private fun avisar(c: Context, n: Int) {
        try {
            val nm = c.getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(NotificationChannel(CANAL, "Versión nueva del Theremin", NotificationManager.IMPORTANCE_DEFAULT))
            val abrir = PendingIntent.getActivity(c, 5, Intent(c, MainActivity::class.java).putExtra(EXTRA_ACTUALIZAR, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            nm.notify(CANAL.hashCode(), android.app.Notification.Builder(c, CANAL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Hay una versión nueva del Theremin")
                .setContentText("Tocá para actualizar (corrida $n).")
                .setContentIntent(abrir).setAutoCancel(true).build())
        } catch (e: Throwable) { anotar("actualizar: no se pudo avisar (${e.javaClass.simpleName})") }
    }

    fun instalar(a: Activity, decir: (String) -> Unit) {
        if (!a.packageManager.canRequestPackageInstalls()) {
            decir("Permití «Instalar apps desconocidas» para el Theremin y volvé a tocar Actualizar.")
            try { a.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.packageName))) } catch (_: Throwable) { }
            return
        }
        decir("Bajando la versión nueva…")
        thread {
            try {
                val pi = a.packageManager.packageInstaller
                val id = pi.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL))
                pi.openSession(id).use { s ->
                    val con = URL(APK_ULTIMA).openConnection() as HttpURLConnection
                    con.instanceFollowRedirects = true; con.connectTimeout = 15_000; con.readTimeout = 60_000
                    con.setRequestProperty("User-Agent", "theremin-android")
                    con.inputStream.use { ins -> s.openWrite("theremin.apk", 0, -1).use { out -> ins.copyTo(out); s.fsync(out) } }
                    val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                    s.commit(PendingIntent.getBroadcast(a, id, Intent(a, InstalarReceiver::class.java), flags).intentSender)
                }
                a.runOnUiThread { decir("Listo: confirmá «Actualizar» en la pantalla de Android.") }
            } catch (e: Throwable) {
                anotar("actualizar: no se pudo bajar (${e.javaClass.simpleName})")
                a.runOnUiThread {
                    decir("No se pudo bajar desde la app; la abro en el navegador.")
                    try { a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(APK_ULTIMA))) } catch (_: Throwable) { }
                }
            }
        }
    }
}

class InstalarReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        try {
            if (i.getIntExtra(PackageInstaller.EXTRA_STATUS, -999) == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                @Suppress("DEPRECATION") val confirmar = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                c.startActivity(confirmar.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        } catch (e: Throwable) { Log.w("Theremin", "actualizar: ${e.javaClass.simpleName}") }
    }
}
