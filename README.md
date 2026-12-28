# Roteador Wi-Fi

Aplicativo Android desenvolvido em **Kotlin** e **Jetpack Compose (Material 3)** para compartilhar internet móvel e conexão **Wi-Fi para Wi-Fi** usando **Wi-Fi Direct** e um servidor proxy HTTP/HTTPS local em primeiro plano.

## Funcionalidades

- **Ponte Wi-Fi Direct + Proxy Local:** Cria um grupo Wi-Fi Direct (`DIRECT-RW-*`) e encaminha tráfego HTTP e túneis HTTPS (`CONNECT`) pela rede de origem selecionada.
- **Monitoramento de Rede em Tempo Real:** Detecta automaticamente conexões Wi-Fi e Dados Móveis, exibindo banda, velocidade de link e capacidades de hardware (Wi-Fi 6, 5 GHz, 6 GHz e Wi-Fi Direct).
- **Credenciais e Código QR:** Exibição e cópia rápida de SSID, senha WPA, IP do proxy e porta, além de geração local de QR Code (ZXing) e edição validada das configurações de rede.
- **Gráfico de Tráfego ao Vivo:** Acompanhamento de taxa de transferência (Mbps), volume enviado/recebido, conexões proxy ativas e lista de dispositivos conectados.
- **Atalho para Roteador Nativo:** Acesso direto às configurações de roteamento/hotspot do sistema para compartilhamento exclusivo de dados móveis sem proxy.
- **Persistência Local:** Preferências salvas com Jetpack DataStore.
- **Interface Adaptativa:** Suporte a tema claro/escuro, edge-to-edge e `NavigationBar` / `NavigationRail` conforme largura da tela.

## Recursos Avançados

- **Roteador automático:** Ativa a ponte automaticamente quando uma rede Wi-Fi estável está disponível.
- **Aceitar o padrão Wi-Fi 6:** Prioriza operação em 5 GHz/Wi-Fi 6 quando suportado pelo hardware (alguns aparelhos antigos podem apresentar problemas de conexão).
- **Quadros de gerenciamento protegido (PMF):** Aumenta a segurança do roteador Wi-Fi (pode impedir a conexão de aparelhos mais antigos).
- **Modo economia de energia:** Reduz o uso de bateria ajustando buffers, timeouts, intervalo de telemetria e evitando `WifiLock` de alta potência.
- **Compartilhamento de Wi-Fi:** Compartilha a conexão Wi-Fi do telefone além dos dados móveis (permanece sempre ativado enquanto o **Roteador automático** estiver ativo).
- **Priorizar tráfego:** Ativa `TCP_NODELAY`, `IPTOS_LOWDELAY` e `WIFI_MODE_FULL_LOW_LATENCY` para tráfego em tempo real como jogos e videochamadas.

## Como conectar outros aparelhos

1. Abra o app, conceda a permissão de **Dispositivos Wi-Fi próximos** e toque em ativar compartilhamento.
2. No aparelho cliente, conecte-se ao SSID exibido (ou escaneie o **Código QR**).
3. Para compartilhar **Wi-Fi para Wi-Fi** sem root, configure o **Proxy Manual** no aparelho cliente usando o IP e a Porta informados pelo app.
4. Para compartilhar apenas **Dados Móveis** diretamente sem proxy, use o botão **Roteador Nativo**.

## Estrutura do projeto

```text
app/src/main/java/com/example/
├── MainActivity.kt
├── data/
│   ├── NetworkHardwareMonitor.kt
│   └── RouterPreferencesRepository.kt
├── model/
│   └── RouterModels.kt
├── service/
│   ├── LocalProxyServer.kt
│   ├── WifiDirectBridgeManager.kt
│   └── WifiShareService.kt
└── ui/
    ├── RouterApp.kt
    ├── RouterViewModel.kt
    ├── components/RouterComponents.kt
    ├── screens/
    │   ├── AdvancedScreen.kt
    │   ├── ConnectionsScreen.kt
    │   └── DashboardScreen.kt
    └── theme/
```

## Permissões utilizadas

- `INTERNET`, `ACCESS_NETWORK_STATE`, `CHANGE_NETWORK_STATE`
- `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE`
- `NEARBY_WIFI_DEVICES` (`neverForLocation`, Android 13+) e `ACCESS_FINE_LOCATION` (`maxSdkVersion="32"`)
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE` e `POST_NOTIFICATIONS`
- `WAKE_LOCK`

## Compilar e testar

### Pré-requisitos
- Android Studio atualizado com JDK 11+
- SDK configurado com `compileSdk 37` e `minSdk 24`

### Comandos Gradle

```bash
# Executar testes unitários e Robolectric
./gradlew :app:testDebugUnitTest

# Gerar APK de depuração
./gradlew :app:assembleDebug
```

> **Nota sobre assinatura:** Arquivos de keystore (`*.jks`, `*.keystore`, `debug.keystore`, `debug.keystore.base64`) e `.env` são ignorados pelo `.gitignore`. Para builds de release em CI/CD, configure as variáveis de ambiente `KEYSTORE_PATH`, `STORE_PASSWORD` e `KEY_PASSWORD`.

## APK automático no GitHub Releases

O repositório inclui o workflow `.github/workflows/build-apk-release.yml`, que compila automaticamente o APK e o publica na aba **Releases** sempre que houver um `push` na branch `main`/`master`, uma tag `v*` ou execução manual na aba **Actions**.

- Por padrão, publica `Roteador-WiFi-debug.apk` (pronto para instalar no Android).
- Para publicar também `Roteador-WiFi-release.apk` assinado, adicione os secrets `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD` e `KEY_PASSWORD` em **Settings → Secrets and variables → Actions**.
