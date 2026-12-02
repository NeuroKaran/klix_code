package com.klix.code.data.arena.lan

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import com.klix.code.data.arena.ArenaNetworkStatus
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

interface ArenaNetworkEnvironment {
    fun getNetworkStatus(): ArenaNetworkStatus
    fun getLocalIpv4Candidates(): List<String>
    fun getBroadcastTargets(): List<InetAddress>
    fun getWifiGatewayIp(): String?
    fun acquireMulticastLock(): AutoCloseable?
}

class AndroidArenaNetworkEnvironment(
    private val context: Context
) : ArenaNetworkEnvironment {

    override fun getNetworkStatus(): ArenaNetworkStatus {
        val localIps = getLocalIpv4Candidates()
        val primaryIp = localIps.firstOrNull()
        val gatewayIp = getWifiGatewayIp()

        val hint = when {
            primaryIp == null -> "Enable Mobile Hotspot or connect to Wi-Fi"
            hasActiveHotspotInterface() -> "Hotspot AP ready ($primaryIp)"
            gatewayIp != null -> "Wi-Fi / Hotspot connected ($primaryIp)"
            else -> "Local network active ($primaryIp)"
        }

        return ArenaNetworkStatus(
            isWifiOrHotspotActive = primaryIp != null,
            localIpAddress = primaryIp,
            gatewayIpAddress = gatewayIp,
            interfaceHint = hint
        )
    }

    override fun getLocalIpv4Candidates(): List<String> {
        return try {
            val ranked = mutableListOf<Pair<Int, String>>()
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback || nif.isVirtual) continue
                val name = nif.name.lowercase()
                if (name.startsWith("rmnet") || name.startsWith("ccmni") || name.startsWith("tun") || name.startsWith("ppp")) {
                    continue
                }
                val priority = when {
                    name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("softap") -> 0
                    name.startsWith("wlan") -> 1
                    name.startsWith("eth") -> 2
                    else -> 3
                }
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        val hostAddress = addr.hostAddress ?: continue
                        if (!hostAddress.startsWith("169.254.")) {
                            ranked.add(priority to hostAddress)
                        }
                    }
                }
            }
            ranked.sortedBy { it.first }.map { it.second }.distinct()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    override fun getBroadcastTargets(): List<InetAddress> {
        val targets = linkedSetOf<InetAddress>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            if (interfaces != null) {
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback) continue
                    val name = nif.name.lowercase()
                    if (name.startsWith("rmnet") || name.startsWith("ccmni") || name.startsWith("tun")) {
                        continue
                    }
                    nif.interfaceAddresses.forEach { ifAddr ->
                        val addr = ifAddr.address
                        val bcast = ifAddr.broadcast
                        if (addr is Inet4Address && bcast != null && !addr.isLoopbackAddress) {
                            targets.add(bcast)
                        }
                    }
                }
            }
        } catch (_: Throwable) {}

        try {
            targets.add(InetAddress.getByName("255.255.255.255"))
        } catch (_: Throwable) {}

        getWifiGatewayIp()?.let { gw ->
            try {
                targets.add(InetAddress.getByName(gw))
            } catch (_: Throwable) {}
        }

        return targets.toList()
    }

    @Suppress("DEPRECATION")
    override fun getWifiGatewayIp(): String? {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
            val activeNetwork = cm.activeNetwork
            val networks = listOfNotNull(activeNetwork) + cm.allNetworks.filter { it != activeNetwork }
            for (network in networks) {
                val caps = cm.getNetworkCapabilities(network) ?: continue
                if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue
                val linkProps = cm.getLinkProperties(network) ?: continue
                for (route in linkProps.routes) {
                    val gw = route.gateway
                    if (route.isDefaultRoute && gw is Inet4Address && !gw.isLoopbackAddress) {
                        return gw.hostAddress
                    }
                }
                for (route in linkProps.routes) {
                    val gw = route.gateway
                    if (gw is Inet4Address && !gw.isLoopbackAddress && !gw.isAnyLocalAddress) {
                        return gw.hostAddress
                    }
                }
            }
            null
        } catch (_: Throwable) {
            null
        }
    }

    override fun acquireMulticastLock(): AutoCloseable? {
        return try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                ?: return null
            val lock = wifiManager.createMulticastLock("klix_arena_lan_lock").apply {
                setReferenceCounted(false)
                acquire()
            }
            AutoCloseable {
                try {
                    if (lock.isHeld) lock.release()
                } catch (_: Throwable) {}
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun hasActiveHotspotInterface(): Boolean {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return false
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val name = nif.name.lowercase()
                if (name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("softap")) {
                    val hasIpv4 = nif.inetAddresses.toList().any { it is Inet4Address && !it.isLoopbackAddress }
                    if (hasIpv4) return true
                }
            }
            false
        } catch (_: Throwable) {
            false
        }
    }
}

