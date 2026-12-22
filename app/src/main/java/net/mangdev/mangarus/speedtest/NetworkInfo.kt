package net.mangdev.mangarus.speedtest

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.telephony.TelephonyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Provider-first network identity: label leads with transport + provider
 * ("Wi-Fi · Telkom Indonesia (IndiHome)", "Data seluler · Telkomsel"),
 * detail line carries city + masked IP. ISP/city from ipwho.is (free, no
 * key); cellular operator from SIM first. Falls back honestly when the
 * lookup fails.
 */
data class NetworkInfo(
    val label: String,
    val maskedIp: String?,
    val provider: String? = null,
    val city: String? = null,
) {
    val detailLine: String?
        get() = listOfNotNull(city, maskedIp?.let { "IP $it" })
            .joinToString(" · ").ifBlank { null }
}

object NetworkInfoProvider {

    suspend fun fetch(context: Context): NetworkInfo = withContext(Dispatchers.IO) {
        val transport = runCatching { transportOf(context) }.getOrDefault(Transport.OTHER)
        val ssid = if (transport == Transport.WIFI) {
            runCatching { wifiSsid(context) }.getOrNull()
        } else {
            null
        }
        val operator = if (transport == Transport.CELLULAR) {
            runCatching {
                context.getSystemService(TelephonyManager::class.java)?.networkOperatorName
            }.getOrNull()?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val lookup = runCatching { fetchIspLookup() }.getOrNull()
        val isp = lookup?.let { providerFromLookup(it, transport) }
        val provider = operator?.let { cleanProviderName(it, transport) } ?: isp
        val maskedIp = lookup?.ip?.let { maskIp(it) }
            ?: runCatching { fetchPublicIp() }.getOrNull()?.let { maskIp(it) }

        val label = when (transport) {
            Transport.WIFI -> buildString {
                append("Wi-Fi")
                if (!ssid.isNullOrBlank()) append(" $ssid")
                if (provider != null) append(" · $provider")
            }
            Transport.CELLULAR -> buildString {
                append("Data seluler")
                if (provider != null) append(" · $provider")
            }
            Transport.ETHERNET -> buildString {
                append("Ethernet")
                if (provider != null) append(" · $provider")
            }
            Transport.OTHER -> provider ?: "Jaringan"
        }
        NetworkInfo(
            label = label,
            maskedIp = maskedIp,
            provider = provider,
            city = lookup?.city,
        )
    }

    private enum class Transport { WIFI, CELLULAR, ETHERNET, OTHER }

    private fun transportOf(context: Context): Transport {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork) ?: return Transport.OTHER
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Transport.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Transport.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Transport.ETHERNET
            else -> Transport.OTHER
        }
    }

    private fun wifiSsid(context: Context): String? {
        val wifi = context.applicationContext.getSystemService(WifiManager::class.java)
        @Suppress("DEPRECATION")
        val ssid = wifi?.connectionInfo?.ssid?.trim('"')
        return ssid?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
    }

    private data class IspLookup(
        val ip: String?,
        val isp: String?,
        val city: String?,
        val asn: Int?,
    )

    private fun fetchIspLookup(): IspLookup {
        val connection = URL("https://ipwho.is/?fields=ip,city,connection")
            .openConnection() as HttpURLConnection
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        connection.setRequestProperty("User-Agent", "MangArus")
        return try {
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val conn = json.optJSONObject("connection")
            IspLookup(
                ip = json.optString("ip").ifBlank { null },
                isp = conn?.optString("isp")?.ifBlank { null }
                    ?: conn?.optString("org")?.ifBlank { null },
                city = json.optString("city").ifBlank { null },
                asn = conn?.optInt("asn", -1)?.takeIf { it > 0 },
            )
        } finally {
            connection.disconnect()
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

    /** Friendly provider names for Indonesian ISPs/operators. */
    fun cleanProviderName(raw: String, isWifi: Boolean): String {
        val name = raw.trim()
        val lower = name.lowercase()
        return when {
            "telekomunikasi selular" in lower || "telkomsel" in lower ->
                if (isWifi) "Telkom Indonesia (IndiHome)" else "Telkomsel"
            "telekomunikasi indonesia" in lower || "telkom" in lower ->
                if (isWifi) "Telkom Indonesia (IndiHome)" else "Telkom Indonesia"
            "indosat" in lower -> "Indosat"
            "xl axiata" in lower || lower == "xl" -> "XL Axiata"
            "smartfren" in lower -> "Smartfren"
            "biznet" in lower -> "Biznet"
            "myrepublic" in lower -> "MyRepublic"
            "link net" in lower || "first media" in lower -> "First Media"
            "iconnet" in lower || "indonesia commets plus" in lower -> "Iconnet"
            "tri" == lower || "3 indonesia" in lower || "hutchison" in lower -> "Tri"
            else -> name
                .removePrefix("PT ").removePrefix("PT. ")
                .removeSuffix(", PT").removeSuffix(" Tbk").removeSuffix(", Tbk")
                .trim()
        }
    }

    private fun cleanProviderName(raw: String, transport: Transport): String =
        cleanProviderName(raw, transport == Transport.WIFI)

    /**
     * ASN wins over the ISP string: Telkom IPv6 space is sometimes labelled
     * Telkomsel by geo-IP databases, which read wrong on home Wi-Fi.
     */
    private fun providerFromLookup(lookup: IspLookup, transport: Transport): String? {
        val wifi = transport == Transport.WIFI
        return when (lookup.asn) {
            7713, 17974 -> if (wifi) "Telkom Indonesia (IndiHome)" else "Telkom Indonesia"
            23693, 9340 -> if (wifi) "Telkom Indonesia (IndiHome)" else "Telkomsel"
            4761 -> "Indosat"
            24203, 131111 -> "XL Axiata"
            45727 -> "Smartfren"
            17451 -> "Biznet"
            63859 -> "MyRepublic"
            9341 -> "First Media"
            else -> lookup.isp?.let { cleanProviderName(it, transport) }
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
