package com.netaudit.app.smb

import com.netaudit.app.model.SmbEntry
import jcifs.CIFSContext
import jcifs.config.PropertyConfiguration
import jcifs.context.BaseContext
import jcifs.smb.NtlmPasswordAuthenticator
import jcifs.smb.SmbFile
import jcifs.smb.SmbFileInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Properties

/**
 * Navegação em compartilhamentos SMB.
 * - Sem usuário/senha: tenta acesso convidado (guest) a compartilhamentos abertos.
 * - Com usuário/senha: entra em compartilhamentos protegidos usando AS CREDENCIAIS
 *   que o próprio usuário informar para seus aparelhos (PC, NAS).
 * Não faz força-bruta nem adivinha senhas.
 */
class SmbRepository {

    private fun context(user: String, pass: String): CIFSContext {
        val props = Properties().apply {
            setProperty("jcifs.smb.client.responseTimeout", "6000")
            setProperty("jcifs.smb.client.soTimeout", "7000")
            setProperty("jcifs.smb.client.connTimeout", "6000")
            setProperty("jcifs.smb.client.enableSMB2", "true")
            setProperty("jcifs.smb.client.disableSMB1", "false")
            setProperty("jcifs.smb.client.ipcSigningEnforced", "false")
            setProperty("jcifs.smb.client.dfs.disabled", "true")
            setProperty("jcifs.resolveOrder", "DNS")
        }
        val base = BaseContext(PropertyConfiguration(props))
        return if (user.isBlank()) {
            // NOTE: o nome do método é grafado assim de propósito —
            // é um erro de digitação histórico da própria biblioteca jcifs-ng.
            base.withGuestCrendentials()
        } else {
            // Suporta "DOMINIO\\usuario" ou só "usuario"
            val domain = if (user.contains("\\")) user.substringBefore("\\") else ""
            val name = if (user.contains("\\")) user.substringAfter("\\") else user
            base.withCredentials(NtlmPasswordAuthenticator(domain, name, pass))
        }
    }

    /** Monta a URL raiz de um host: smb://IP/ */
    fun rootUrl(ip: String): String = "smb://${ip.trim()}/"

    suspend fun list(url: String, user: String, pass: String): Result<List<SmbEntry>> =
        withContext(Dispatchers.IO) {
            try {
                val ctx = context(user, pass)
                val dir = SmbFile(if (url.endsWith("/")) url else "$url/", ctx)
                val children = dir.listFiles()
                val entries = children.map { child ->
                    val isDir = try {
                        child.isDirectory
                    } catch (e: Exception) {
                        child.name.endsWith("/")
                    }
                    val size = try {
                        if (isDir) 0L else child.length()
                    } catch (e: Exception) {
                        0L
                    }
                    SmbEntry(
                        name = child.name.trimEnd('/'),
                        url = child.url.toString(),
                        isDirectory = isDir,
                        size = size
                    )
                }.sortedWith(compareByDescending<SmbEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
                Result.success(entries)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun download(url: String, destDir: File, user: String, pass: String): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                if (!destDir.exists()) destDir.mkdirs()
                val ctx = context(user, pass)
                val file = SmbFile(url, ctx)
                val name = file.name.trimEnd('/').ifBlank { "arquivo" }
                val out = File(destDir, name)
                SmbFileInputStream(file).use { input ->
                    out.outputStream().use { output -> input.copyTo(output) }
                }
                Result.success(out)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
