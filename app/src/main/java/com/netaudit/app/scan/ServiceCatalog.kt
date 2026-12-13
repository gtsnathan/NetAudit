package com.netaudit.app.scan

/** Portas comuns que o scanner testa e o nome amigável de cada serviço. */
object ServiceCatalog {

    val commonPorts: List<Int> = listOf(
        21, 22, 23, 25, 53, 80, 110, 135, 139, 143, 443, 445, 515, 554, 587,
        631, 993, 995, 1883, 1900, 2323, 3306, 3389, 5000, 5357, 5555, 5900,
        6667, 7547, 8000, 8080, 8081, 8443, 8888, 9000, 9090, 32400, 37777, 49152
    )

    /** Portas usadas só para detectar se o host está vivo (varredura inicial rápida). */
    val livenessPorts: List<Int> = listOf(80, 443, 22, 445, 139, 554, 8080, 53, 7547, 8081)

    fun service(port: Int): String = when (port) {
        21 -> "FTP"
        22 -> "SSH"
        23 -> "Telnet"
        25 -> "SMTP"
        53 -> "DNS"
        80 -> "HTTP"
        110 -> "POP3"
        135 -> "MS-RPC"
        139 -> "NetBIOS"
        143 -> "IMAP"
        443 -> "HTTPS"
        445 -> "SMB (arquivos)"
        515 -> "Impressora (LPD)"
        554 -> "RTSP (câmera)"
        587 -> "SMTP"
        631 -> "IPP (impressora)"
        993 -> "IMAPS"
        995 -> "POP3S"
        1883 -> "MQTT (IoT)"
        1900 -> "UPnP/SSDP"
        2323 -> "Telnet (alt.)"
        3306 -> "MySQL"
        3389 -> "RDP (área remota)"
        5000 -> "UPnP/HTTP"
        5357 -> "WSD (Windows)"
        5555 -> "ADB (Android)"
        5900 -> "VNC (tela remota)"
        6667 -> "IRC"
        7547 -> "TR-069 (gestão)"
        8000 -> "HTTP (alt.)"
        8080 -> "HTTP (alt.)"
        8081 -> "HTTP (alt.)"
        8443 -> "HTTPS (alt.)"
        8888 -> "HTTP (alt.)"
        9000 -> "HTTP (alt.)"
        9090 -> "HTTP (alt.)"
        32400 -> "Plex"
        37777 -> "DVR (Dahua)"
        49152 -> "UPnP"
        else -> "Desconhecido"
    }
}
