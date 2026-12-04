# P306 CENTRAL Lite

Aplicativo Android desenvolvido em **Kotlin** e **Jetpack Compose** para monitoramento, telemetria e diagnóstico básico via **Bluetooth Low Energy (BLE)** da ECU **Sagem SL96** (motor **1.8 16V XU7JP4**), projetado para o **Peugeot 306** com interface baseada em **ESP32**.

---

## Sobre o Projeto

O **P306 CENTRAL Lite** foi criado com foco em entusiastas e estudos de protocolos automotivos (K-Line / ISO 9141 / Sagem SL96), oferecendo uma interface escura de alta densidade visual (`#0A0E12`) para leitura rápida de parâmetros do motor, gráfico de consumo em tempo real e consulta/limpeza de códigos de falha (DTC).

> **Aviso de Uso e Referência:** Este software e o firmware associado foram desenvolvidos exclusivamente para fins de estudo, referência e testes leves. Não substituem scanners automotivos profissionais de oficina. A instalação elétrica, o isolamento de sinais (ex.: transceptor K-Line L9637D) e o uso no veículo são de total responsabilidade de quem executa.

---

## Funcionalidades

* **Termos e Inicialização Rápida:** Tela inicial de aviso legal com aceite persistido localmente e contagem regressiva automática nas aberturas seguintes.
* **Gerenciador BLE Dedicado (`BleManager`):**
  * Escaneamento de dispositivos Bluetooth Low Energy com prioridade para módulos `P306`.
  * Preservação do dispositivo conectado no topo da lista durante novas buscas e atalho direto para a tela da ECU.
  * Limpeza automática de estado e dados residuais ao desconectar.
* **Painel Principal (`ECU / Injeção`):**
  * Status da comunicação (`LENDO`, `CONECTADO`, `DESCONECTADO`) e contador de falhas ativas.
  * Leitura em tempo real de **RPM**, **Velocidade (km/h)**, **Temperatura da Água (°C)**, **Tensão da Bateria (VCC)**, **Posição do Acelerador (TPS %)**, **Carga do Motor (%)**, **Sonda Lambda (mV / AFR)** e **Consumo (km/L)**.
* **Telemetria Avançada (`ECU / Consumo`):**
  * Leitura de **Pressão do Coletor (MAP kPa)**, **Temperatura do Ar (°C)**, **Avanço de Ignição (° APMS)**, **Correção de Curto Prazo (STFT %)**, **Consumo Instantâneo (km/L e L/h)** e **Autonomia (km)**.
  * **Gráfico em tempo real** desenhado em `Canvas` com histórico móvel de 30 amostras.
* **Diagnóstico de Falhas (`Falhas DTC`):**
  * Solicitação (`LER_DTC`) e limpeza (`APAGAR_DTC`) de códigos de falha na ECU.
  * Biblioteca local integrada (`BibliotecaDtc`) com tradução de códigos OBD-II / PSA (ex.: `P0105` MAP, `P0115` Temperatura da Água, `P0120` TPS, `P0130` Sonda Lambda, `P0335` Rotação CKP, entre outros).

---

## Arquitetura do Projeto

```text
app/src/main/java/com/example/p306centrallite/
├── MainActivity.kt        # Ponto de entrada, tema edge-to-edge, navegação e cabeçalho
├── BleManager.kt          # Scan BLE, conexão GATT, envio de comandos e parser de pacotes
├── TelasP306Lite.kt       # Telas (Aviso, Conexão BLE, ECU Principal, Consumo/Gráfico e DTC)
├── P306LiteUi.kt          # Componentes reutilizáveis (EstruturaPadraoP306, CardParametroEcu, BotaoAcaoP306)
├── P306LiteModels.kt      # Modelos de dados, estado da ECU e BibliotecaDtc
└── ui/theme/              # Paleta de cores, tipografia e tema Material
```

---

## Protocolo de Comunicação BLE (App $\leftrightarrow$ ESP32)

O aplicativo utiliza UUIDs personalizados (com fallback automático para Nordic UART Service):

* **Service UUID:** `4fafc201-1fb5-459e-8fcc-c5c9c331914b`
* **Telemetria (Notify / Read — ESP32 $\rightarrow$ App):** `beb5483e-36e1-4688-b7f5-ea07361b26a8`
* **Comandos (Write — App $\rightarrow$ ESP32):** `cba1d466-344c-4be3-ab3f-189f80dd7518`

### Comandos Enviados pelo App
* `STATUS` — Solicita atualização de telemetria / status da linha K.
* `LER_DTC` — Solicita leitura dos códigos de falha armazenados na ECU.
* `APAGAR_DTC` — Solicita limpeza da memória de falhas da ECU.

### Formato dos Pacotes Recebidos (delimitados por `\n`)
O ESP32 envia strings separadas por `;` ou `,` no formato `CHAVE:VALOR` (ou `CHAVE=VALOR`) terminadas com quebra de linha (`\n`):

```text
KL:OK;RPM:850;VEL:0;T:89.5;B:14.10;TPS:0;CARGA:24;MAP:34;AR:38;AVANCO:12;STFT:+1.5;CONS:11.8;CONS_LH:0.9;AUTONOMIA:420;DTC:0
```

---

## Hardware de Referência

* **Veículo:** Peugeot 306 (1997–2001) — ECU Sagem SL96
* **Microcontrolador:** ESP32 (`ESP32-D0WD-V3`)
* **Interface K-Line:** Transceptor ISO 9141 / K-Line (ex.: `L9637D`) conectado à `UART2` (`GPIO 16` RX / `GPIO 17` TX, `10400 bps`)

---

## Como Compilar

1. Clone este repositório:
   ```bash
   git clone https://github.com/SEU_USUARIO/P306CentralLite.git
   ```
2. Abra o projeto no **Android Studio** (Ladybug ou superior).
3. Aguarde a sincronização do **Gradle**.
4. Conecte um dispositivo Android físico (recomendado para testes reais de Bluetooth Low Energy) e clique em **Run (`app`)**.

---

## Status do Desenvolvimento

- [x] Interface completa em Jetpack Compose com layout responsivo de alta densidade
- [x] Conexão BLE, reconexão e gerenciamento de estado no `BleManager`
- [x] Gráfico em tempo real e biblioteca local de códigos DTC
- [ ] Implementação da sequência de inicialização K-Line (`5-baud` / `Fast Init`) no firmware ESP32 para leitura em tempo real da Sagem SL96

---

## Autor

Desenvolvido por **Thiago Marçal de Oliveira** — Taguatinga, DF, Brasil.
