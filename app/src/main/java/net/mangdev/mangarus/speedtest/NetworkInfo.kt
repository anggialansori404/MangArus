package net.mangdev.mangarus.speedtest

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.telephony.TelephonyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class NetworkInfo(val label: String, val maskedIp: String?)

/**
 * Real network identity for the speedtest subtitle/history. SSID needs
 * location permission on modern Android; without it the label honestly
 * falls back to "Wi-Fi" / operator name. Public IP via Cloudflare trace,
 * masked for display.
 */
object NetworkInfoProvider {

    suspend fun fetch(context: Context): NetworkInfo = withContext(Dispatchers.IO) {
        val label = runCatching { transportLabel(context) }.getOrDefault("Jaringan")
        val ip = runCatching { fetchPublicIp() }.getOrNull()
        NetworkInfo(label = label, maskedIp = ip?.let { maskIp(it) })
    }

    private fun transportLabel(context: Context): String {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        return when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> {
                val wifi = context.applicationContext
                    .getSystemService(WifiManager::class.java)
                @Suppress("DEPRECATION")
                val ssid = wifi?.connectionInfo?.ssid?.trim('"')
                if (!ssid.isNullOrBlank() && ssid != "<unknown ssid>") {
                    "Wi-Fi $ssid"
                } else {
                    "Wi-Fi"
                }
            }
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> {
                val operator = context.getSystemService(TelephonyManager::class.java)
                    ?.networkOperatorName
                if (!operator.isNullOrBlank()) "Data seluler $operator" else "Data seluler"
            }
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
            else -> "Jaringan"
        }
    }

    private fun fetchPublicIp(): String? {
        val connection = URL("https://speed.cloudflare.com/cdn-cgi/trace")
            .openConnection() as HttpURLConnection
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        connection.setRequestProperty("User-Agent", "MangArus")
        return try {
            connection.inputStream.bufferedReader().useLines { lines ->
                lines.firstOrNull { it.startsWith("ip=") }?.removePrefix("ip=")
            }
        } finally {
            connection.disconnect()
        }
    }

    fun maskIp(ip: String): String {
        val v4 = ip.split(".")
        if (v4.size == 4) return "${v4[0]}.${v4[1]}.xxx.xxx"
        val v6 = ip.split(":")
        if (v6.size > 2) return "${v6[0]}:${v6[1]}:…"
        return ip
    }
}
