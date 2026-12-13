package com.netaudit.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.netaudit.app.model.Device
import com.netaudit.app.model.Finding
import com.netaudit.app.model.SmbEntry
import com.netaudit.app.scan.NetworkScanner
import com.netaudit.app.scan.PortScanner
import com.netaudit.app.scan.Subnet
import com.netaudit.app.scan.WeaknessAnalyzer
import com.netaudit.app.smb.SmbRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

enum class Screen { HOSTS, DETAIL, FILES }

data class UiState(
    val screen: Screen = Screen.HOSTS,
    val subnet: Subnet? = null,
    val scanning: Boolean = false,
    val progressDone: Int = 0,
    val progressTotal: Int = 0,
    val devices: List<Device> = emptyList(),
    val error: String? = null,

    // detalhe do aparelho selecionado
    val selected: Device? = null,
    val detailLoading: Boolean = false,
    val detailPorts: List<Int> = emptyList(),
    val findings: List<Finding> = emptyList(),

    // navegador SMB
    val smbHost: String = "",
    val smbUser: String = "",
    val smbPass: String = "",
    val smbFromDetail: Boolean = false,
    val smbConnected: Boolean = false,
    val smbLoading: Boolean = false,
    val smbUrl: String? = null,
    val smbRootUrl: String? = null,
    val smbEntries: List<SmbEntry> = emptyList(),
    val smbError: String? = null,
    val smbMessage: String? = null
)

class ScanViewModel(app: Application) : AndroidViewModel(app) {

    private val scanner = NetworkScanner()
    private val portScanner = PortScanner()
    private val smb = SmbRepository()

    var ui by mutableStateOf(UiState())
        private set

    init {
        ui = ui.copy(subnet = scanner.subnet())
    }

    private val downloadDir: File
        get() = File(getApplication<Application>().getExternalFilesDir(null), "NetAudit")

    fun downloadPath(): String = downloadDir.absolutePath

    fun startScan() {
        if (ui.scanning) return
        val subnet = ui.subnet ?: scanner.subnet()
        if (subnet == null) {
            ui = ui.copy(error = "Não encontrei uma rede Wi-Fi local. Conecte-se ao Wi-Fi e tente de novo.")
            return
        }
        ui = ui.copy(
            scanning = true,
            subnet = subnet,
            error = null,
            devices = emptyList(),
            progressDone = 0,
            progressTotal = 254
        )
        viewModelScope.launch {
            try {
                val devices = scanner.discover(subnet) { done, total ->
                    if (done % 8 == 0 || done == total) {
                        viewModelScope.launch(Dispatchers.Main) {
                            ui = ui.copy(progressDone = done, progressTotal = total)
                        }
                    }
                }
                ui = ui.copy(scanning = false, devices = devices, progressDone = 254)
            } catch (e: Exception) {
                ui = ui.copy(scanning = false, error = "Falha na varredura: ${e.message}")
            }
        }
    }

    fun openDetail(device: Device) {
        ui = ui.copy(
            screen = Screen.DETAIL,
            selected = device,
            detailLoading = true,
            detailPorts = device.openPorts,
            findings = WeaknessAnalyzer.analyze(device.openPorts)
        )
        viewModelScope.launch {
            val ports = portScanner.scan(device.ip)
            ui = ui.copy(
                detailLoading = false,
                detailPorts = ports,
                findings = WeaknessAnalyzer.analyze(ports),
                selected = device.copy(openPorts = ports)
            )
        }
    }

    fun backToHosts() {
        ui = ui.copy(screen = Screen.HOSTS, selected = null)
    }

    // ---- SMB ----

    /** Abre a tela de arquivos para um aparelho já conhecido e tenta conexão guest. */
    fun openFiles(device: Device, fromDetail: Boolean) {
        ui = ui.copy(
            screen = Screen.FILES,
            smbHost = device.ip,
            smbUser = "",
            smbPass = "",
            smbFromDetail = fromDetail,
            smbConnected = false,
            smbRootUrl = null,
            smbUrl = null,
            smbEntries = emptyList(),
            smbError = null,
            smbMessage = null
        )
        connect()
    }

    /** Abre a tela de arquivos em branco, para digitar um IP na mão. */
    fun openFilesManual() {
        ui = ui.copy(
            screen = Screen.FILES,
            smbHost = "",
            smbUser = "",
            smbPass = "",
            smbFromDetail = false,
            smbConnected = false,
            smbRootUrl = null,
            smbUrl = null,
            smbEntries = emptyList(),
            smbError = null,
            smbMessage = null
        )
    }

    fun setSmbHost(v: String) { ui = ui.copy(smbHost = v) }
    fun setSmbUser(v: String) { ui = ui.copy(smbUser = v) }
    fun setSmbPass(v: String) { ui = ui.copy(smbPass = v) }

    /** Conecta usando o host e as credenciais atuais. */
    fun connect() {
        val host = ui.smbHost.trim()
        if (host.isBlank()) {
            ui = ui.copy(smbError = "Digite o IP do aparelho (ex.: 192.168.1.10).")
            return
        }
        val root = smb.rootUrl(host)
        ui = ui.copy(smbRootUrl = root, smbConnected = true)
        loadSmb(root)
    }

    fun loadSmb(url: String) {
        ui = ui.copy(smbLoading = true, smbUrl = url, smbError = null, smbMessage = null)
        val user = ui.smbUser.trim()
        val pass = ui.smbPass
        viewModelScope.launch {
            val result = smb.list(url, user, pass)
            ui = result.fold(
                onSuccess = { entries ->
                    ui.copy(smbLoading = false, smbEntries = entries, smbError = null)
                },
                onFailure = { e ->
                    ui.copy(
                        smbLoading = false,
                        smbEntries = emptyList(),
                        smbError = friendlySmbError(e)
                    )
                }
            )
        }
    }

    fun smbUp() {
        val current = ui.smbUrl
        val root = ui.smbRootUrl
        if (current == null || root == null || !ui.smbConnected) {
            // ainda no formulário de conexão: volta para a tela anterior
            ui = ui.copy(screen = if (ui.smbFromDetail) Screen.DETAIL else Screen.HOSTS)
            return
        }
        if (current.trimEnd('/') == root.trimEnd('/')) {
            ui = ui.copy(screen = if (ui.smbFromDetail) Screen.DETAIL else Screen.HOSTS)
            return
        }
        val parent = current.trimEnd('/').substringBeforeLast('/') + "/"
        loadSmb(parent)
    }

    fun download(entry: SmbEntry) {
        if (entry.isDirectory) {
            loadSmb(entry.url)
            return
        }
        ui = ui.copy(smbLoading = true, smbMessage = null, smbError = null)
        val user = ui.smbUser.trim()
        val pass = ui.smbPass
        viewModelScope.launch {
            val result = smb.download(entry.url, downloadDir, user, pass)
            ui = result.fold(
                onSuccess = { f ->
                    ui.copy(smbLoading = false, smbMessage = "Baixado: ${f.name}")
                },
                onFailure = { e ->
                    ui.copy(smbLoading = false, smbError = "Falha ao baixar: ${friendlySmbError(e)}")
                }
            )
        }
    }

    private fun friendlySmbError(e: Throwable): String {
        val msg = e.message ?: e.javaClass.simpleName
        return when {
            msg.contains("Logon failure", true) || msg.contains("Access is denied", true) ||
                msg.contains("STATUS_LOGON_FAILURE", true) ->
                "Usuário ou senha incorretos (ou o compartilhamento exige login)."
            msg.contains("STATUS_ACCESS_DENIED", true) ->
                "Acesso negado. Tente com o usuário e a senha desse aparelho."
            msg.contains("timed out", true) || msg.contains("timeout", true) ->
                "Sem resposta. O aparelho pode não compartilhar arquivos (ex.: celular) ou o SMB está desligado."
            msg.contains("refused", true) ->
                "Conexão recusada — o compartilhamento de arquivos (SMB) parece estar desligado."
            else -> msg
        }
    }

    fun clearMessages() {
        ui = ui.copy(smbMessage = null, smbError = null)
    }
}
