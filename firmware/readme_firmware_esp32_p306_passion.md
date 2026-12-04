# Firmware ESP32 — P306 Trip & Control (`P306_Passion`)

Firmware embarcado em **C++ / Arduino** para **ESP32 (`ESP32-D0WD-V3`)**, responsável por atuar como ponte **Bluetooth Low Energy (BLE)** entre o aplicativo Android (**P306 CENTRAL Lite**) e a linha de diagnóstico **K-Line** da ECU **Sagem SL96** (Peugeot 306 — motor 1.8 16V XU7JP4), além de conter a base para módulos de automação.

- **Versão atual:** `v0.1.0-alpha` (Base inicial BLE + estrutura K-Line)
- **Responsável:** Thiago Marçal de Oliveira (Taguatinga - DF, Brasil)

---

## 1. Visão Geral do Funcionamento

Na versão `v0.1.0-alpha`, o firmware entrega a fundação de comunicação sem fio e a preparação do barramento serial para o transceptor K-Line:

1. **Inicialização (`setup()`):**
   - Abre a porta serial de depuração (`Serial` a `115200 bps`).
   - Configura os pinos de automação como saída em nível `LOW` (`inicializarAutomacoes()`).
   - Inicializa a `UART2` (`KLineSerial`) a `10400 bps` nos GPIOs `16` e `17` (`inicializarKLine()`).
   - Inicia o servidor BLE com o nome **`P306_Passion`**, cria o serviço e as características de telemetria e comando, e começa o *advertising* (`inicializarBLE()`).

2. **Ciclo Contínuo (`loop()`):**
   - **A cada `500 ms` (`INTERVALO_POLL_KLINE`):** se `carro.klineConectada` estiver `false`, tenta `realizarInitKLine()` (atualmente limpa o buffer da `UART2` e retorna `false` enquanto o protocolo da Sagem SL96 está em desenvolvimento); quando `true`, chama `lerParametrosECU()`.
   - **A cada iteração:** executa `lerEntradasEAutomacoes()` (espaço reservado para lógica futura de entradas, debounce e pulsos isolados).
   - **A cada `1000 ms` (`INTERVALO_LOG_SERIAL`):** executa `atualizarTelemetria()`, imprimindo o estado no monitor serial e enviando notificação BLE caso haja um dispositivo conectado.

---

## 2. Estrutura do Código

O arquivo único está dividido em blocos bem definidos para facilitar a evolução do projeto:

- **Cabeçalho e metadados:** identificação do projeto (`P306 Trip & Control`), versão, data, autoria e aviso de responsabilidade/isolamento.
- **Constantes e configurações de hardware:** nome BLE, UUIDs de 128 bits, pinos e baud rate da K-Line (`UART2`) e pinos de automação.
- **Estruturas e variáveis globais:**
  - `DadosCarro carro`: armazena `klineConectada`, `rpm`, `tempMotorC`, `tensaoBateriaV` e `velocidadeKmh`.
  - Ponteiros BLE (`pServer`, `pCharTelemetria`, `pCharComando`), flag `dispositivoBLEConectado` e temporizadores com `millis()`.
- **Callbacks BLE:**
  - `ServidorCallbacks`: atualiza `dispositivoBLEConectado` em `onConnect` e reinicia o *advertising* automaticamente em `onDisconnect`.
  - `ComandoCallbacks`: processa comandos escritos pelo celular em `onWrite` (`LER_DTC`, `APAGAR_DTC`, `STATUS`).
- **Módulos funcionais:**
  - `inicializarAutomacoes()` / `lerEntradasEAutomacoes()`
  - `inicializarKLine()` / `realizarInitKLine()` / `lerParametrosECU()`
  - `inicializarBLE()` / `atualizarTelemetria()`

---

## 3. Mapeamento de Hardware e Pinos

| Função | Pino / Recurso no ESP32 | Observações |
| :--- | :--- | :--- |
| **K-Line RX2** | `GPIO 16` (`KLineSerial` / UART2) | Conectado ao pino de saída RX do transceptor K-Line (`L9637D`) |
| **K-Line TX2** | `GPIO 17` (`KLineSerial` / UART2) | Conectado ao pino de entrada TX do transceptor K-Line (`L9637D`) |
| **Baud Rate K-Line** | `10400 bps` (`SERIAL_8N1`) | Taxa padrão da linha K automotiva |
| **Iluminação Auxiliar** | `GPIO 25` (Saída, inicia em `LOW`) | Usar sempre com estágio de isolamento/acionamento adequado |
| **Travas (Pulso)** | `GPIO 26` (Saída, inicia em `LOW`) | Usar sempre com isolamento adequado |
| **Vidros (Pulso)** | `GPIO 27` (Saída, inicia em `LOW`) | Usar sempre com isolamento adequado |
| **Serial Debug** | USB / UART0 (`115200 bps`) | Logs de status, comandos BLE recebidos e telemetria |

---

## 4. Protocolo BLE (UUIDs e Comandos)

- **Nome do dispositivo BLE:** `P306_Passion`
- **Service UUID:** `4fafc201-1fb5-459e-8fcc-c5c9c331914b`
- **Característica de Telemetria (`READ` + `NOTIFY`):** `beb5483e-36e1-4688-b7f5-ea07361b26a8` (inclui descritor `BLE2902`)
- **Característica de Comando (`WRITE`):** `cba1d466-344c-4be3-ab3f-189f80dd7518`

### Comandos aceitos em `ComandoCallbacks::onWrite`

- `LER_DTC`: registra solicitação no serial e notifica `DTC:SEM_COMUNICACAO_ECU` enquanto não há comunicação ativa com a ECU.
- `APAGAR_DTC`: registra solicitação no serial e notifica `DTC:LIMPEZA_NAO_EXECUTADA_SEM_ECU` enquanto não há comunicação ativa com a ECU.
- `STATUS`: envia imediatamente uma string no formato `KL:...;RPM:...;T:...;B:...`.

### Telemetria periódica (`atualizarTelemetria`)

Envia a cada `1000 ms` uma string no formato:

```text
KL:WAIT;RPM:0;T:0.0;B:0.00
```

> **Dica de integração com o app:** o `BleManager` do aplicativo Android divide pacotes recebidos por quebra de linha (`\n`). Se você adaptar `atualizarTelemetria()` ou as respostas de `ComandoCallbacks` para incluir `\n` ao final das strings enviadas via `notify()`, cada linha será processada imediatamente ao chegar.

---

## 5. Como Compilar e Gravar

1. Abra o arquivo do firmware na **Arduino IDE** (ou ambiente compatível com ESP32).
2. Instale/selecione o pacote de placas **ESP32** da Espressif e escolha a placa correspondente ao seu módulo **`ESP32-D0WD-V3`**.
3. Verifique se as bibliotecas BLE padrão do core ESP32 (`BLEDevice.h`, `BLEServer.h`, `BLEUtils.h`, `BLE2902.h`) estão disponíveis.
4. Conecte o ESP32 via USB, selecione a porta `COM` correta e clique em **Carregar / Upload**.
5. Abra o **Monitor Serial** a `115200 bps` para acompanhar os logs de inicialização e conexão BLE.

---

## 6. Avisos e Próximos Passos

- **Segurança e isolamento:** este código está em estágio alpha (`v0.1.0-alpha`). Testes iniciais devem ser feitos em bancada; qualquer ligação à linha K do veículo ou a circuitos de iluminação, travas e vidros exige transceptor apropriado (como `L9637D`), proteção contra transientes automotivos e isolamento elétrico adequado.
- **Evolução planejada:**
  - Implementar a sequência de inicialização K-Line e leitura de parâmetros/DTCs da ECU **Sagem SL96**.
  - Adicionar `\n` ao final das notificações BLE para casar com o parser de linhas do app Android.
  - Desenvolver a lógica de entradas, debounce e acionamentos isolados em `lerEntradasEAutomacoes()`.