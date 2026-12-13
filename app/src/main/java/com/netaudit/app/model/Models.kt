package com.netaudit.app.model

/** Um aparelho encontrado na rede. */
data class Device(
    val ip: String,
    val hostname: String? = null,
    val mac: String? = null,
    val reachableMs: Long? = null,
    val openPorts: List<Int> = emptyList()
)

enum class Severity(val label: String) {
    INFO("Info"),
    LOW("Baixo"),
    MEDIUM("Médio"),
    HIGH("Alto")
}

/** Um ponto fraco / observação de segurança sobre um aparelho. */
data class Finding(
    val title: String,
    val detail: String,
    val severity: Severity,
    val recommendation: String
)

/** Uma entrada (pasta ou arquivo) dentro de um compartilhamento SMB. */
data class SmbEntry(
    val name: String,
    val url: String,
    val isDirectory: Boolean,
    val size: Long
)
