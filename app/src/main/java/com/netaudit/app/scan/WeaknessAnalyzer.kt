package com.netaudit.app.scan

import com.netaudit.app.model.Finding
import com.netaudit.app.model.Severity

/**
 * Analisa as portas abertas e gera observações de segurança (defensivas).
 * Importante: o app apenas ALERTA. Ele não tenta logins nem explora falhas.
 */
object WeaknessAnalyzer {

    fun analyze(ports: List<Int>): List<Finding> {
        val f = mutableListOf<Finding>()

        if (23 in ports || 2323 in ports) f.add(
            Finding(
                "Telnet aberto",
                "O Telnet envia tudo (inclusive senha) sem criptografia. É um dos principais alvos em câmeras e roteadores.",
                Severity.HIGH,
                "Desative o Telnet e use SSH. Procure 'Telnet' nas configurações do aparelho e desligue."
            )
        )
        if (5555 in ports) f.add(
            Finding(
                "ADB pela rede aberto",
                "A depuração Android (ADB) exposta na rede permite controle total do aparelho sem senha.",
                Severity.HIGH,
                "Desligue 'depuração por Wi-Fi' / ADB TCP quando não estiver usando."
            )
        )
        if (21 in ports) f.add(
            Finding(
                "FTP aberto",
                "O FTP costuma transmitir login e arquivos em texto puro.",
                Severity.MEDIUM,
                "Prefira SFTP/FTPS. Se não usa, desative. Verifique se o acesso anônimo está liberado."
            )
        )
        if (445 in ports || 139 in ports) f.add(
            Finding(
                "Compartilhamento de arquivos (SMB) exposto",
                "Há compartilhamento de arquivos Windows/Samba ativo neste aparelho.",
                Severity.MEDIUM,
                "Compartilhe só as pastas necessárias, exija senha e desative o SMBv1 (antigo e inseguro)."
            )
        )
        if (3389 in ports) f.add(
            Finding(
                "Área de Trabalho Remota (RDP) aberta",
                "RDP exposto é alvo frequente de ataque por tentativa de senha.",
                Severity.MEDIUM,
                "Use senha forte, ative o NLA e nunca exponha o RDP direto à internet."
            )
        )
        if (5900 in ports) f.add(
            Finding(
                "VNC aberto",
                "Acesso remoto à tela. Muitas instalações ficam sem senha.",
                Severity.MEDIUM,
                "Defina senha forte ou acesse apenas por túnel SSH/VPN."
            )
        )
        if (3306 in ports) f.add(
            Finding(
                "Banco de dados MySQL exposto",
                "Banco de dados acessível pela rede local.",
                Severity.MEDIUM,
                "Restrinja o acesso ao localhost ou a IPs confiáveis e use senha forte."
            )
        )
        if (1900 in ports) f.add(
            Finding(
                "UPnP ativo",
                "O UPnP pode abrir portas no roteador automaticamente, sem você perceber.",
                Severity.LOW,
                "Desative o UPnP no roteador se não depender dele."
            )
        )
        if (7547 in ports) f.add(
            Finding(
                "TR-069 (gestão do provedor) aberta",
                "Porta de gerência remota, geralmente do provedor de internet.",
                Severity.LOW,
                "É comum em alguns provedores. Se não precisar, peça para desativar."
            )
        )
        if (554 in ports || 37777 in ports) f.add(
            Finding(
                "Câmera / DVR na rede",
                "Serviço de câmera (RTSP) ou gravador (DVR) detectado.",
                Severity.LOW,
                "Troque a senha padrão da câmera e mantenha o firmware atualizado."
            )
        )
        if (listOf(80, 8000, 8080, 8081, 8888).any { it in ports }) f.add(
            Finding(
                "Painel web (HTTP) sem criptografia",
                "Interface de administração acessível por HTTP (sem cadeado).",
                Severity.LOW,
                "Acesse por HTTPS quando possível e troque a senha padrão do painel."
            )
        )

        val defs = DefaultCreds.forPorts(ports)
        if (defs.isNotEmpty()) {
            val txt = defs.joinToString("\n") { "• ${it.first}: ${it.second}" }
            f.add(
                Finding(
                    "Possível senha de fábrica",
                    "Estes serviços costumam vir de fábrica com credenciais conhecidas:\n$txt",
                    Severity.MEDIUM,
                    "Confirme que você JÁ trocou essas senhas. O app só avisa — ele não tenta entrar."
                )
            )
        }

        if (f.isEmpty()) f.add(
            Finding(
                "Nada crítico encontrado",
                "As portas abertas não indicam problemas óbvios.",
                Severity.INFO,
                "Continue com senhas fortes e firmware atualizado."
            )
        )

        return f.sortedByDescending { it.severity.ordinal }
    }
}

/** Catálogo de credenciais de fábrica comuns — usado só para ALERTAR o usuário. */
object DefaultCreds {
    fun forPorts(ports: List<Int>): List<Pair<String, String>> {
        val r = mutableListOf<Pair<String, String>>()
        if (554 in ports || 37777 in ports) r.add("Câmeras / DVR" to "admin/admin, admin/12345, admin/(vazio)")
        if (23 in ports || 2323 in ports) r.add("Telnet (IoT/roteador)" to "root/root, admin/admin")
        if (listOf(80, 8080, 8081).any { it in ports }) r.add("Painel de roteador" to "admin/admin, admin/password")
        if (5900 in ports) r.add("VNC" to "sem senha (padrão em muitas instalações)")
        return r
    }
}
