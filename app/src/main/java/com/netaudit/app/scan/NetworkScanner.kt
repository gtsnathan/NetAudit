package com.netaudit.app.scan

import com.netaudit.app.model.Device
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger

data class Subnet(val base: String, val prefix: Int, val localIp: String) {
    val cidr: String get() = "$base.0/$prefix"
}

class NetworkScanner {

    /** Descobre o endereço/sub-rede local (IPv4 privado) a partir das interfaces. */
    fun subnet(): Subnet? {
        try {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (ni in ifaces) {
                if (!ni.isUp || ni.isLoopback || ni.isVirtual) continue
                for (ia in ni.interfaceAddresses) {
                    val addr = ia.address
                    if (addr is Inet4Address && addr.isSiteLocalAddress) {
                        val ip = addr.hostAddress ?: continue
                        val base = ip.substringBeforeLast(".")
                        return Subnet(base, ia.networkPrefixLength.toInt(), ip)
                    }
                }
            }
        } catch (_: Exception) {
        }
        return null
    }

    /**
     * Varre a sub-rede /24 (base.1 .. base.254) e devolve os aparelhos vivos.
     * onProgress(feitos, total) é chamado conforme avança.
     */
    suspend fun discover(
        subnet: Subnet,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): List<Device> = coroutineScope {
        val hosts = (1..254).map { "${subnet.base}.$it" }
        val total = hosts.size
        val done = AtomicInteger(0)
        val sem = Semaphore(64)

        hosts.map { ip ->
            async(Dispatchers.IO) {
                sem.withPermit {
                    val dev = probe(ip)
                    onProgress(done.incrementAndGet(), total)
                    dev
                }
            }
        }.awaitAll().filterNotNull().sortedBy { ipKey(it.ip) }
    }

    private fun probe(ip: String): Device? {
        var reachableMs: Long? = null
        try {
            val addr = InetAddress.getByName(ip)
            val t0 = System.currentTimeMillis()
            if (addr.isReachable(450)) reachableMs = System.currentTimeMillis() - t0
        } catch (_: Exception) {
        }

        val open = mutableListOf<Int>()
        for (p in ServiceCatalog.livenessPorts) {
            if (tcpOpen(ip, p, 350)) open.add(p)
        }

        if (reachableMs == null && open.isEmpty()) return null

        var host: String? = null
        try {
            val name = InetAddress.getByName(ip).canonicalHostName
            if (name != ip) host = name
        } catch (_: Exception) {
        }

        return Device(
            ip = ip,
            hostname = host,
            mac = ArpTable.lookup(ip),
            reachableMs = reachableMs,
            openPorts = open.sorted()
        )
    }

    private fun tcpOpen(ip: String, port: Int, timeout: Int): Boolean = try {
        Socket().use { it.connect(InetSocketAddress(ip, port), timeout); true }
    } catch (e: Exception) {
        false
    }

    private fun ipKey(ip: String): Int = ip.substringAfterLast(".").toIntOrNull() ?: 0
}

/** Tenta ler o MAC pela tabela ARP do sistema (pode não estar disponível em Android novo). */
object ArpTable {
    fun lookup(ip: String): String? {
        return try {
            val f = File("/proc/net/arp")
            if (!f.canRead()) return null
            f.readLines().drop(1).firstNotNullOfOrNull { line ->
                val cols = line.trim().split(Regex("\\s+"))
                if (cols.size >= 4 && cols[0] == ip && cols[3] != "00:00:00:00:00:00") cols[3] else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
