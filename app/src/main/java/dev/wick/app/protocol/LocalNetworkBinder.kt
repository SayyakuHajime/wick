package dev.wick.app.protocol

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.Socket
import java.util.Collections

/**
 * Abstraction over Android ConnectivityManager so local-LAN sockets can bypass active VPNs
 * by binding directly to the Wi-Fi Network, while staying JVM unit-testable.
 */
interface LanNetworkProvider {
    fun wifiNetworkHandle(): Long? = null
    fun bindToWifi(socket: DatagramSocket): Long? = null
    fun bindToWifi(socket: Socket): Boolean = false
    fun broadcastAddresses(): List<InetAddress> = listOf(InetAddress.getByName("255.255.255.255"))
    /** Returns the active Wi-Fi `/24` IPv4 prefix (e.g. `"192.168.1"`) for subnet-sweep fallback, or null. */
    fun localSubnetPrefix(): String? = null
    fun isVpnActive(): Boolean = false
}

object NoOpLanNetworkProvider : LanNetworkProvider

class AndroidLanNetworkProvider(context: Context) : LanNetworkProvider {
    private val cm: ConnectivityManager? =
        context.applicationContext.getSystemService(ConnectivityManager::class.java)

    @Volatile
    private var cachedWifiNetwork: Network? = null

    @Volatile
    private var cachedVpnActive: Boolean? = null

    private val activeVpnNetworks = Collections.synchronizedSet(mutableSetOf<Network>())

    init {
        cm?.let { manager ->
            runCatching {
                val wifiReq = NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                    .build()
                manager.registerNetworkCallback(
                    wifiReq,
                    object : ConnectivityManager.NetworkCallback() {
                        override fun onAvailable(network: Network) {
                            cachedWifiNetwork = network
                        }

                        override fun onLost(network: Network) {
                            if (cachedWifiNetwork == network) {
                                cachedWifiNetwork = findWifiNetwork()
                            }
                        }
                    },
                )
            }
            runCatching {
                val vpnReq = NetworkRequest.Builder()
                    .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                    .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                    .build()
                manager.registerNetworkCallback(
                    vpnReq,
                    object : ConnectivityManager.NetworkCallback() {
                        override fun onAvailable(network: Network) {
                            activeVpnNetworks.add(network)
                            cachedVpnActive = true
                        }

                        override fun onLost(network: Network) {
                            activeVpnNetworks.remove(network)
                            cachedVpnActive = activeVpnNetworks.isNotEmpty()
                        }
                    },
                )
            }
        }
    }

    private fun findWifiNetwork(): Network? {
        val manager = cm ?: return null
        @Suppress("DEPRECATION")
        val networks = runCatching { manager.allNetworks }.getOrNull() ?: return null
        return networks.firstOrNull { net ->
            val caps = runCatching { manager.getNetworkCapabilities(net) }.getOrNull() ?: return@firstOrNull false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        }
    }

    private fun currentWifiNetwork(): Network? {
        cachedWifiNetwork?.let { return it }
        return findWifiNetwork()?.also { cachedWifiNetwork = it }
    }

    override fun wifiNetworkHandle(): Long? = currentWifiNetwork()?.networkHandle

    override fun bindToWifi(socket: DatagramSocket): Long? {
        val cached = cachedWifiNetwork
        if (cached != null) {
            val handle = runCatching {
                cached.bindSocket(socket)
                cached.networkHandle
            }.getOrNull()
            if (handle != null) return handle
            cachedWifiNetwork = null
        }
        val fresh = findWifiNetwork() ?: return null
        cachedWifiNetwork = fresh
        return runCatching {
            fresh.bindSocket(socket)
            fresh.networkHandle
        }.getOrNull()
    }

    override fun bindToWifi(socket: Socket): Boolean {
        val cached = cachedWifiNetwork
        if (cached != null) {
            val ok = runCatching {
                cached.bindSocket(socket)
                true
            }.getOrDefault(false)
            if (ok) return true
            cachedWifiNetwork = null
        }
        val fresh = findWifiNetwork() ?: return false
        cachedWifiNetwork = fresh
        return runCatching {
            fresh.bindSocket(socket)
            true
        }.getOrDefault(false)
    }

    override fun broadcastAddresses(): List<InetAddress> {
        val out = linkedSetOf<InetAddress>()
        val manager = cm
        val wifi = currentWifiNetwork()
        if (manager != null && wifi != null) {
            runCatching {
                val props = manager.getLinkProperties(wifi) ?: return@runCatching
                props.linkAddresses.forEach { linkAddr ->
                    val addr = linkAddr.address
                    val prefix = linkAddr.prefixLength
                    if (addr is Inet4Address && prefix in 8..30) {
                        val ipInt = addr.address.fold(0) { acc, b -> (acc shl 8) or (b.toInt() and 0xFF) }
                        val mask = (-1 shl (32 - prefix))
                        val bcastInt = ipInt or mask.inv()
                        val bytes = byteArrayOf(
                            ((bcastInt ushr 24) and 0xFF).toByte(),
                            ((bcastInt ushr 16) and 0xFF).toByte(),
                            ((bcastInt ushr 8) and 0xFF).toByte(),
                            (bcastInt and 0xFF).toByte(),
                        )
                        out.add(InetAddress.getByAddress(bytes))
                    }
                }
            }
        }
        runCatching { out.add(InetAddress.getByName("255.255.255.255")) }
        return out.toList()
    }

    override fun localSubnetPrefix(): String? {
        val manager = cm ?: return null
        val wifi = currentWifiNetwork() ?: return null
        return runCatching {
            val props = manager.getLinkProperties(wifi) ?: return null
            props.linkAddresses.firstNotNullOfOrNull { linkAddr ->
                val addr = linkAddr.address
                if (addr is Inet4Address && linkAddr.prefixLength == 24) {
                    val host = addr.hostAddress ?: return@firstNotNullOfOrNull null
                    if (ProtocolCodec.isPrivateRfc1918Ip(host)) {
                        host.substringBeforeLast('.')
                    } else null
                } else null
            }
        }.getOrNull()
    }

    override fun isVpnActive(): Boolean {
        cachedVpnActive?.let { return it }
        val manager = cm ?: return false
        val active = runCatching { manager.activeNetwork }.getOrNull()
        if (active != null) {
            val caps = runCatching { manager.getNetworkCapabilities(active) }.getOrNull()
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) return true
        }
        @Suppress("DEPRECATION")
        val networks = runCatching { manager.allNetworks }.getOrNull() ?: return false
        return networks.any { net ->
            runCatching { manager.getNetworkCapabilities(net) }.getOrNull()
                ?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }
    }
}
