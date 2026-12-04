/* ============================================================================
 * PROJETO: P306 Trip & Control (Diagnostico e Controle - Peugeot / Citroen)
 * VERSAO:  v0.1.0-alpha (Base inicial BLE + estrutura K-Line)
 * DATA:    21/11/2026
 * LOCAL:   Taguatinga - DF, Brasil
 * RESPONSAVEL: Thiago Marçal de Oliveira
 *
 * CONSIDERACOES E AUTORIA:
 * - Estrutura inicial, callbacks BLE e organização de modulos elaborados
 *   com auxilio de IA (Gemini) como apoio de desenvolvimento e estudo.
 * - A validação em hardware, adaptação aos protocolos reais da ECU (ex.:
 *   Sagem SL96) e a instalação/operação no veiculo são de responsabilidade
 *   de quem executa, devendo ser testadas com cautela e isolamento adequado.
 * ============================================================================ */


#include <Arduino.h>
#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <BLE2902.h>

// ============================================================================
// CONFIGURACOES GERAIS - PEUGEOT 306 (ESP32-D0WD-V3)
// ============================================================================

#define NOME_BLE "P306_Passion"

// UUIDs personalizados (padrao 128 bits) para o projeto P306
#define SERVICE_UUID            "4fafc201-1fb5-459e-8fcc-c5c9c331914b"
#define CHAR_TELEMETRIA_UUID    "beb5483e-36e1-4688-b7f5-ea07361b26a8" // ESP32 -> Celular (Notify/Read)
#define CHAR_COMANDO_UUID       "cba1d466-344c-4be3-ab3f-189f80dd7518" // Celular -> ESP32 (Write)

// UART2 dedicada ao transceptor K-Line (L9637D)
// RX2 = GPIO 16 | TX2 = GPIO 17
#define KLINE_RX_PIN 16
#define KLINE_TX_PIN 17
#define KLINE_BAUD   10400

// Exemplos de pinos para automacoes (SEMPRE com isolamento adequado)
#define PIN_ILUMINACAO_AUX 25
#define PIN_TRAVAS_PULSO   26
#define PIN_VIDROS_PULSO   27

HardwareSerial KLineSerial(2);

struct DadosCarro {
  bool klineConectada = false;
  int rpm = 0;
  float tempMotorC = 0.0;
  float tensaoBateriaV = 0.0;
  float velocidadeKmh = 0.0;
};

DadosCarro carro;

BLEServer *pServer = nullptr;
BLECharacteristic *pCharTelemetria = nullptr;
BLECharacteristic *pCharComando = nullptr;
bool dispositivoBLEConectado = false;

unsigned long ultimoPollKLine = 0;
unsigned long ultimoLogSerial = 0;

const unsigned long INTERVALO_POLL_KLINE = 500;
const unsigned long INTERVALO_LOG_SERIAL = 1000;

// ============================================================================
// CALLBACKS BLE (CONEXAO E COMANDOS DO CELULAR)
// ============================================================================
class ServidorCallbacks : public BLEServerCallbacks {
  void onConnect(BLEServer *server) override {
    dispositivoBLEConectado = true;
    Serial.println("[BLE] Dispositivo conectado.");
  }

  void onDisconnect(BLEServer *server) override {
    dispositivoBLEConectado = false;
    Serial.println("[BLE] Dispositivo desconectado. Reiniciando advertising...");
    server->getAdvertising()->start();
  }
};

class ComandoCallbacks : public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic *characteristic) override {
    String valorRecebido = characteristic->getValue();
    valorRecebido.trim();

    if (valorRecebido.length() == 0) return;

    Serial.print("[BLE CMD RECEBIDO]: ");
    Serial.println(valorRecebido);

    if (valorRecebido.equalsIgnoreCase("LER_DTC")) {
      Serial.println("[K-LINE] Solicitacao de leitura de falhas (DTC) recebida.");
      // Futuro: enviar comando K-Line de leitura de DTC para a ECU
      if (dispositivoBLEConectado && pCharTelemetria != nullptr) {
        pCharTelemetria->setValue("DTC:SEM_COMUNICACAO_ECU");
        pCharTelemetria->notify();
      }
    } else if (valorRecebido.equalsIgnoreCase("APAGAR_DTC")) {
      Serial.println("[K-LINE] Solicitacao de limpeza de falhas (DTC) recebida.");
      // Futuro: enviar comando K-Line de limpeza de DTC para a ECU
      if (dispositivoBLEConectado && pCharTelemetria != nullptr) {
        pCharTelemetria->setValue("DTC:LIMPEZA_NAO_EXECUTADA_SEM_ECU");
        pCharTelemetria->notify();
      }
    } else if (valorRecebido.equalsIgnoreCase("STATUS")) {
      Serial.println("[SYS] Enviando status atual via BLE.");
      if (dispositivoBLEConectado && pCharTelemetria != nullptr) {
        String msg = "KL:" + String(carro.klineConectada ? "OK" : "WAIT") +
                     ";RPM:" + String(carro.rpm) +
                     ";T:" + String(carro.tempMotorC, 1) +
                     ";B:" + String(carro.tensaoBateriaV, 2);
        pCharTelemetria->setValue(msg.c_str());
        pCharTelemetria->notify();
      }
    } else {
      Serial.println("[BLE CMD] Comando desconhecido.");
    }
  }
};

// ============================================================================
// PROTOTIPOS DE FUNCOES
// ============================================================================
void inicializarBLE();
void inicializarKLine();
void inicializarAutomacoes();
bool realizarInitKLine();
void lerParametrosECU();
void lerEntradasEAutomacoes();
void atualizarTelemetria();

// ============================================================================
// SETUP
// ============================================================================
void setup() {
  Serial.begin(115200);
  delay(500);

  Serial.println("==========================================");
  Serial.println("  P306 TRIP & CONTROL - BLE + KLINE BASE");
  Serial.println("==========================================");

  inicializarAutomacoes();
  inicializarKLine();
  inicializarBLE();

  Serial.println("Sistema pronto.");
}

// ============================================================================
// LOOP PRINCIPAL
// ============================================================================
void loop() {
  unsigned long agora = millis();

  if (agora - ultimoPollKLine >= INTERVALO_POLL_KLINE) {
    ultimoPollKLine = agora;

    if (!carro.klineConectada) {
      carro.klineConectada = realizarInitKLine();
    }

    if (carro.klineConectada) {
      lerParametrosECU();
    }
  }

  lerEntradasEAutomacoes();

  if (agora - ultimoLogSerial >= INTERVALO_LOG_SERIAL) {
    ultimoLogSerial = agora;
    atualizarTelemetria();
  }
}

// ============================================================================
// MODULO: AUTOMACOES
// ============================================================================
void inicializarAutomacoes() {
  pinMode(PIN_ILUMINACAO_AUX, OUTPUT);
  pinMode(PIN_TRAVAS_PULSO, OUTPUT);
  pinMode(PIN_VIDROS_PULSO, OUTPUT);

  digitalWrite(PIN_ILUMINACAO_AUX, LOW);
  digitalWrite(PIN_TRAVAS_PULSO, LOW);
  digitalWrite(PIN_VIDROS_PULSO, LOW);
}

void lerEntradasEAutomacoes() {
  // Logica futura de entradas, debounce e pulsos isolados
}

// ============================================================================
// MODULO: K-LINE / SAGEM SL96
// ============================================================================
void inicializarKLine() {
  KLineSerial.begin(KLINE_BAUD, SERIAL_8N1, KLINE_RX_PIN, KLINE_TX_PIN);
  Serial.println("[K-LINE] UART2 configurada nos GPIOs 16/17.");
}

bool realizarInitKLine() {
  while (KLineSerial.available() > 0) {
    KLineSerial.read();
  }
  return false;
}

void lerParametrosECU() {
  while (KLineSerial.available() > 0) {
    uint8_t byteRecebido = KLineSerial.read();
    (void)byteRecebido;
  }
}

// ============================================================================
// MODULO: TELEMETRIA / BLE
// ============================================================================
void inicializarBLE() {
  BLEDevice::init(NOME_BLE);

  pServer = BLEDevice::createServer();
  pServer->setCallbacks(new ServidorCallbacks());

  BLEService *pService = pServer->createService(SERVICE_UUID);

  // Caracteristica de Telemetria (Notificacao para o celular + Leitura)
  pCharTelemetria = pService->createCharacteristic(
    CHAR_TELEMETRIA_UUID,
    BLECharacteristic::PROPERTY_READ | BLECharacteristic::PROPERTY_NOTIFY
  );
  pCharTelemetria->addDescriptor(new BLE2902());
  pCharTelemetria->setValue("KL:WAIT;RPM:0;T:0.0;B:0.00");

  // Caracteristica de Comando (Escrita do celular para o ESP32)
  pCharComando = pService->createCharacteristic(
    CHAR_COMANDO_UUID,
    BLECharacteristic::PROPERTY_WRITE
  );
  pCharComando->setCallbacks(new ComandoCallbacks());

  pService->start();

  BLEAdvertising *pAdvertising = BLEDevice::getAdvertising();
  pAdvertising->addServiceUUID(SERVICE_UUID);
  pAdvertising->setScanResponse(true);
  pAdvertising->start();

  Serial.print("[BLE] Ativo como: ");
  Serial.println(NOME_BLE);
}

void atualizarTelemetria() {
  String payload = "KL:" + String(carro.klineConectada ? "OK" : "WAIT") +
                   ";RPM:" + String(carro.rpm) +
                   ";T:" + String(carro.tempMotorC, 1) +
                   ";B:" + String(carro.tensaoBateriaV, 2);

  Serial.print("K-Line: ");
  Serial.print(carro.klineConectada ? "OK" : "AGUARDANDO_ECU");
  Serial.print(" | RPM: ");
  Serial.print(carro.rpm);
  Serial.print(" | Temp: ");
  Serial.print(carro.tempMotorC, 1);
  Serial.print(" C | Bat: ");
  Serial.print(carro.tensaoBateriaV, 2);
  Serial.println(" V");

  if (dispositivoBLEConectado && pCharTelemetria != nullptr) {
    pCharTelemetria->setValue(payload.c_str());
    pCharTelemetria->notify();
  }
}
