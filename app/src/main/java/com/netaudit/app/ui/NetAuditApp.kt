@file:OptIn(ExperimentalMaterial3Api::class)

package com.netaudit.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netaudit.app.model.Device
import com.netaudit.app.model.Finding
import com.netaudit.app.model.Severity
import com.netaudit.app.model.SmbEntry
import com.netaudit.app.scan.ServiceCatalog
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Login
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation

@Composable
fun NetAuditApp() {
    val vm: ScanViewModel = viewModel()
    val ui = vm.ui

    val title = when (ui.screen) {
        Screen.HOSTS -> "NetAudit"
        Screen.DETAIL -> ui.selected?.ip ?: "Aparelho"
        Screen.FILES -> "Arquivos"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    if (ui.screen != Screen.HOSTS) {
                        IconButton(onClick = {
                            when (ui.screen) {
                                Screen.DETAIL -> vm.backToHosts()
                                Screen.FILES -> vm.smbUp()
                                else -> {}
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (ui.screen) {
                Screen.HOSTS -> HostsScreen(vm, ui)
                Screen.DETAIL -> DetailScreen(vm, ui)
                Screen.FILES -> FilesScreen(vm, ui)
            }
        }
    }
}

@Composable
private fun HostsScreen(vm: ScanViewModel, ui: UiState) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {

        DisclaimerBanner()
        Spacer(Modifier.height(12.dp))

        val net = ui.subnet
        Text(
            text = if (net != null) "Sua rede: ${net.cidr}  •  este aparelho: ${net.localIp}"
            else "Conecte-se a uma rede Wi-Fi para começar.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = { vm.startScan() },
            enabled = !ui.scanning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (ui.scanning) "Varrendo..." else "Varrer a rede")
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { vm.openFilesManual() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Conectar a um IP (arquivos)")
        }

        if (ui.scanning) {
            Spacer(Modifier.height(12.dp))
            val frac = if (ui.progressTotal > 0) ui.progressDone / ui.progressTotal.toFloat() else 0f
            LinearProgressIndicator(
                progress = { frac },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${ui.progressDone}/${ui.progressTotal} endereços testados",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ui.error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(12.dp))

        if (ui.devices.isEmpty() && !ui.scanning) {
            Text(
                "Nenhum aparelho listado ainda. Toque em \"Varrer a rede\".",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                "${ui.devices.size} aparelho(s) encontrado(s)",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ui.devices) { device ->
                    DeviceCard(
                        device = device,
                        onClick = { vm.openDetail(device) },
                        onFiles = { vm.openFiles(device, fromDetail = false) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceCard(device: Device, onClick: () -> Unit, onFiles: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Devices,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(device.ip, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                val sub = buildString {
                    device.hostname?.let { append(it); append("  •  ") }
                    append(if (device.openPorts.isEmpty()) "sem portas comuns" else "${device.openPorts.size} porta(s) aberta(s)")
                }
                Text(
                    sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                device.mac?.let {
                    Text(
                        "MAC $it",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            IconButton(onClick = onFiles) {
                Icon(
                    Icons.Filled.FolderShared,
                    contentDescription = "Arquivos",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DetailScreen(vm: ScanViewModel, ui: UiState) {
    val device = ui.selected ?: return
    LazyColumn(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text(device.ip, style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Monospace)
                device.hostname?.let {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                device.reachableMs?.let {
                    Text("Responde ao ping em ${it} ms", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            OutlinedButton(onClick = { vm.openFiles(device, fromDetail = true) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ver arquivos compartilhados (SMB)")
            }
        }

        item {
            Text("Portas abertas", style = MaterialTheme.typography.titleMedium)
        }

        if (ui.detailLoading) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Escaneando todas as portas comuns...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (ui.detailPorts.isEmpty() && !ui.detailLoading) {
            item { Text("Nenhuma porta comum aberta.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(ui.detailPorts) { port ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            port.toString(),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.width(56.dp)
                        )
                        Text(ServiceCatalog.service(port))
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Pontos fracos", style = MaterialTheme.typography.titleMedium)
        }

        items(ui.findings) { finding ->
            FindingCard(finding)
        }
    }
}

@Composable
private fun FindingCard(finding: Finding) {
    val color = severityColor(finding.severity)
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(finding.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                SeverityChip(finding.severity, color)
            }
            Spacer(Modifier.height(6.dp))
            Text(finding.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text("O que fazer: ${finding.recommendation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SeverityChip(severity: Severity, color: Color) {
    Surface(color = color.copy(alpha = 0.18f), shape = RoundedCornerShape(50)) {
        Text(
            severity.label,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun severityColor(severity: Severity): Color = when (severity) {
    Severity.HIGH -> MaterialTheme.colorScheme.error
    Severity.MEDIUM -> Color(0xFFF2B84B)
    Severity.LOW -> MaterialTheme.colorScheme.secondary
    Severity.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun FilesScreen(vm: ScanViewModel, ui: UiState) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {

        // Formulário de conexão
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                OutlinedTextField(
                    value = ui.smbHost,
                    onValueChange = vm::setSmbHost,
                    label = { Text("IP do aparelho") },
                    placeholder = { Text("192.168.1.10") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    OutlinedTextField(
                        value = ui.smbUser,
                        onValueChange = vm::setSmbUser,
                        label = { Text("Usuário") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(
                        value = ui.smbPass,
                        onValueChange = vm::setSmbPass,
                        label = { Text("Senha") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { vm.connect() },
                    enabled = !ui.smbLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Conectar")
                }
                Text(
                    "Deixe usuário e senha em branco para tentar acesso aberto. Para entrar num PC/NAS protegido, use o login daquele aparelho. Celulares normalmente não compartilham arquivos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        ui.smbUrl?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            "Baixados vão para: ${vm.downloadPath()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))

        if (ui.smbLoading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Conectando...", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
        }

        ui.smbMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
        }
        ui.smbError?.let {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (ui.smbConnected && !ui.smbLoading && ui.smbEntries.isEmpty() && ui.smbError == null) {
            Text(
                "Nada acessível aqui sem login. Preencha usuário e senha do aparelho e toque em Conectar.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(ui.smbEntries) { entry ->
                SmbRow(entry) { vm.download(entry) }
            }
        }
    }
}

@Composable
private fun SmbRow(entry: SmbEntry, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (entry.isDirectory) Icons.Filled.Folder else Icons.Filled.InsertDriveFile,
                contentDescription = null,
                tint = if (entry.isDirectory) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.name)
                if (!entry.isDirectory) {
                    Text(
                        humanSize(entry.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                if (entry.isDirectory) Icons.Filled.ChevronRight else Icons.Filled.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DisclaimerBanner() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Autorenew, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                "Use somente na SUA própria rede, para verificar e corrigir falhas de segurança.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun humanSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var i = 0
    while (value >= 1024 && i < units.size - 1) {
        value /= 1024; i++
    }
    return String.format("%.1f %s", value, units[i])
}
