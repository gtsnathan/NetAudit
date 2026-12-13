# NetAudit

App Android para **auditar a segurança da sua própria rede Wi-Fi**: varre os aparelhos conectados, mostra as portas abertas, aponta pontos fracos e navega nos arquivos que estão **compartilhados de forma aberta** (SMB guest).

> ⚠️ **Uso responsável:** este app é para você verificar e corrigir falhas na **sua** rede. Ele acessa apenas o que já está compartilhado sem senha e **não** tenta adivinhar senhas, forçar login nem explorar falhas para invadir aparelhos.

## O que ele faz

| Função | Detalhe |
|---|---|
| 🔍 Varredura da rede | Descobre os aparelhos vivos na sua sub-rede (`/24`), com IP, nome e MAC (quando disponível). |
| 🔓 Portas abertas | Testa ~40 portas comuns (SMB, RTSP, SSH, Telnet, HTTP, RDP, VNC, ADB...) e mostra o serviço de cada uma. |
| 🛡️ Pontos fracos | Alerta sobre Telnet aberto, SMB exposto, ADB na rede, painel sem HTTPS, UPnP, etc., sempre com **o que fazer** para corrigir. |
| 🔑 Senha de fábrica | Avisa quando um serviço costuma vir com credencial padrão (ex.: câmeras `admin/admin`) — **só aviso**, para você conferir se já trocou. |
| 📁 Arquivos compartilhados | Navega nos compartilhamentos SMB abertos de um aparelho pelo IP e baixa arquivos. |

Os arquivos baixados ficam em `Android/data/com.netaudit.app/files/NetAudit/`.

## Gerar o APK pela nuvem (GitHub Actions)

Não precisa de Android Studio nem do wrapper do Gradle.

1. Crie um repositório novo no GitHub (ex.: `netaudit`) e envie todos estes arquivos.
2. O workflow em `.github/workflows/build.yml` roda sozinho a cada `push` na branch `main`/`master`. Também dá pra rodar na mão em **Actions → Build APK → Run workflow**.
3. Quando terminar, baixe o APK em **Actions → (a execução) → Artifacts → NetAudit-debug-apk**.
4. No celular, instale o APK (precisa permitir "instalar de fontes desconhecidas").

### Enviar pelo terminal (opcional)

```bash
cd NetAudit
git init
git add .
git commit -m "NetAudit v1"
git branch -M main
git remote add origin https://github.com/SEU_USUARIO/netaudit.git
git push -u origin main
```

## Stack

- Kotlin + Jetpack Compose (Material 3)
- `minSdk 24` / `targetSdk 35`
- SMB via `jcifs-ng` (SMB1/SMB2)
- Build: AGP 8.7 · Kotlin 2.0 · Gradle 8.10 (provisionado pelo Actions)

## Limitações da v1

- MAC só aparece se o Android deixar ler a tabela ARP (em versões novas pode vir vazio).
- A varredura cobre a faixa `/24` (`base.1`–`base.254`), que cobre quase toda rede doméstica.
- SMB lista o que o host expõe como guest; compartilhamentos que pedem senha mostram um aviso em vez de abrir.
