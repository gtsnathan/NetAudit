package com.netaudit.app.scan

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.InetSocketAddress
import java.net.Socket

/** Varredura TCP connect: tenta abrir cada porta e vê se conecta. */
class PortScanner {

    suspend fun scan(
        ip: String,
        ports: List<Int> = ServiceCatalog.commonPorts,
        timeoutMs: Int = 700,
        maxParallel: Int = 40
    ): List<Int> = coroutineScope {
        val sem = Semaphore(maxParallel)
        ports.map { port ->
            async(Dispatchers.IO) {
                sem.withPermit { if (isOpen(ip, port, timeoutMs)) port else null }
            }
        }.awaitAll().filterNotNull().sorted()
    }

    private fun isOpen(ip: String, port: Int, timeoutMs: Int): Boolean = try {
        Socket().use { s ->
            s.connect(InetSocketAddress(ip, port), timeoutMs)
            true
        }
    } catch (e: Exception) {
        false
    }
}
