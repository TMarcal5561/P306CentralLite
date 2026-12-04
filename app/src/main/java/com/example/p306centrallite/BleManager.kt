package com.example.p306centrallite

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

@SuppressLint("MissingPermission")
class BleManager(private val context: Context) {

    companion object {
        // UUIDs do projeto P306 (ESP32 BLE)
        val SERVICE_UUID: UUID = UUID.fromString("4fafc201-1fb5-459e-8fcc-c5c9c331914b")
        val CHAR_TELEMETRIA_UUID: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a8")
        val CHAR_COMANDO_UUID: UUID = UUID.fromString("cba1d466-344c-4be3-ab3f-189f80dd7518")

        // Fallback Nordic UART Service (caso use outro sketch)
        val NUS_SERVICE_UUID: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
        val NUS_CHAR_RX_WRITE: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E")
        val NUS_CHAR_TX_NOTIFY: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")

        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }

    private val bluetoothAdapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private var scanner: BluetoothLeScanner? = null
    private var gattAtual: BluetoothGatt? = null
    private var charEscrita: BluetoothGattCharacteristic? = null
    private var onConectadoCallback: ((DispositivoBleItem) -> Unit)? = null
    private var dispositivoAlvo: DispositivoBleItem? = null

    private val _dispositivosEncontrados = MutableStateFlow<List<DispositivoBleItem>>(emptyList())
    val dispositivosEncontrados: StateFlow<List<DispositivoBleItem>> = _dispositivosEncontrados.asStateFlow()

    private val _statusBle = MutableStateFlow("Desconectado")
    val statusBle: StateFlow<String> = _statusBle.asStateFlow()

    private val _macConectado = MutableStateFlow<String?>(null)
    val macConectado: StateFlow<String?> = _macConectado.asStateFlow()

    private val _dadosEcu = MutableStateFlow(DadosEcuLite())
    val dadosEcu: StateFlow<DadosEcuLite> = _dadosEcu.asStateFlow()

    private val bufferLinha = StringBuilder()

    private fun limparEstadoConexao(novoStatus: String = "Desconectado") {
        _macConectado.value = null
        _statusBle.value = novoStatus
        _dadosEcu.value = DadosEcuLite()
        bufferLinha.clear()
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val mac = device.address ?: return
            val nome = result.scanRecord?.deviceName ?: device.name ?: "Dispositivo BLE"
            val item = DispositivoBleItem(nome = nome, mac = mac, rssi = result.rssi)

            _dispositivosEncontrados.update { lista ->
                val idx = lista.indexOfFirst { it.mac == mac }
                if (idx >= 0) {
                    lista.toMutableList().apply { this[idx] = item }
                } else {
                    if (nome.contains("P306", ignoreCase = true)) listOf(item) + lista
                    else lista + item
                }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            _statusBle.value = "Falha no scan ($errorCode)"
        }
    }

    fun iniciarScan() {
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) {
            _statusBle.value = "Bluetooth desativado"
            return
        }
        val macAtual = _macConectado.value
        val itemConectado = macAtual?.let { mac ->
            _dispositivosEncontrados.value.find { it.mac == mac }
                ?: dispositivoAlvo?.takeIf { it.mac == mac }
        }
        _dispositivosEncontrados.value = if (itemConectado != null) listOf(itemConectado) else emptyList()
        _statusBle.value = "Procurando..."
        scanner = adapter.bluetoothLeScanner
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        scanner?.startScan(null, settings, scanCallback)
    }

    fun pararScan() {
        try {
            scanner?.stopScan(scanCallback)
        } catch (_: Exception) {
        }
    }

    fun conectar(item: DispositivoBleItem, onSucesso: (DispositivoBleItem) -> Unit) {
        pararScan()
        desconectar()

        val device = bluetoothAdapter?.getRemoteDevice(item.mac) ?: run {
            _statusBle.value = "Dispositivo não encontrado"
            return
        }

        dispositivoAlvo = item
        onConectadoCallback = onSucesso
        _statusBle.value = "Conectando..."

        gattAtual = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, gattCallback)
        }
    }

    fun desconectar() {
        try {
            gattAtual?.disconnect()
            gattAtual?.close()
        } catch (_: Exception) {
        }
        gattAtual = null
        charEscrita = null
        limparEstadoConexao("Desconectado")
    }

    fun enviarComando(comando: String) {
        val gatt = gattAtual ?: return
        val char = charEscrita ?: return
        val comandoTraduzido = when (comando.trim().uppercase()) {
            "ECU:READ_DTC" -> "LER_DTC"
            "ECU:CLEAR_DTC" -> "APAGAR_DTC"
            "ECU:REQ_CONSUMO" -> "STATUS"
            else -> comando
        }
        val payload = "$comandoTraduzido\n".toByteArray(Charsets.UTF_8)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(char, payload, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            @Suppress("DEPRECATION")
            char.value = payload
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(char)
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED) {
                _macConectado.value = gatt.device.address
                _statusBle.value = "Conectado"
                gatt.discoverServices()
            } else {
                try {
                    gatt.close()
                } catch (_: Exception) {
                }
                gattAtual = null
                charEscrita = null
                limparEstadoConexao("Desconectado")
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _statusBle.value = "Falha nos serviços"
                return
            }

            val servicoP306 = gatt.getService(SERVICE_UUID)
            val servicoNus = gatt.getService(NUS_SERVICE_UUID)

            charEscrita = servicoP306?.getCharacteristic(CHAR_COMANDO_UUID)
                ?: servicoNus?.getCharacteristic(NUS_CHAR_RX_WRITE)
                        ?: gatt.services.flatMap { it.characteristics }.firstOrNull {
                    (it.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0 ||
                            (it.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0
                }

            val charNotify = servicoP306?.getCharacteristic(CHAR_TELEMETRIA_UUID)
                ?: servicoNus?.getCharacteristic(NUS_CHAR_TX_NOTIFY)
                ?: gatt.services.flatMap { it.characteristics }.firstOrNull {
                    (it.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0
                }

            if (charNotify != null) {
                gatt.setCharacteristicNotification(charNotify, true)
                val desc = charNotify.getDescriptor(CCCD_UUID)
                if (desc != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(desc, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    } else {
                        @Suppress("DEPRECATION")
                        desc.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        gatt.writeDescriptor(desc)
                    }
                }
            }

            dispositivoAlvo?.let { item ->
                onConectadoCallback?.invoke(item)
                onConectadoCallback = null
            }
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            val texto = characteristic.value?.toString(Charsets.UTF_8) ?: return
            processarTrechoRecebido(texto)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            processarTrechoRecebido(value.toString(Charsets.UTF_8))
        }
    }

    private fun processarTrechoRecebido(trecho: String) {
        bufferLinha.append(trecho)
        var idxQuebra = bufferLinha.indexOf("\n")
        while (idxQuebra >= 0) {
            val linha = bufferLinha.substring(0, idxQuebra).trim()
            bufferLinha.delete(0, idxQuebra + 1)
            if (linha.isNotEmpty()) {
                interpretarPacoteEcu(linha)
            }
            idxQuebra = bufferLinha.indexOf("\n")
        }
    }

    private fun interpretarPacoteEcu(linha: String) {
        val pares = linha.split(";", ",")
            .mapNotNull { parte ->
                val kv = parte.split("=", ":")
                if (kv.size == 2) kv[0].trim().uppercase() to kv[1].trim() else null
            }.toMap()

        if (pares.isEmpty()) return

        val klineOk = pares["KL"]?.equals("OK", ignoreCase = true) == true
        val rpmVal = pares["RPM"]?.toIntOrNull() ?: 0
        _statusBle.value = if (klineOk || rpmVal > 0) "Lendo" else "Conectado"

        _dadosEcu.update { atual ->
            val dtcs = pares["DTC"]?.let { raw ->
                if (
                    raw.isBlank() ||
                    raw == "0" ||
                    raw.equals("NONE", true) ||
                    raw.startsWith("SEM_", true) ||
                    raw.startsWith("LIMPEZA_", true)
                ) {
                    emptyList()
                } else {
                    raw.split("|", " ").map { it.trim().uppercase() }.filter { it.isNotEmpty() }
                }
            } ?: atual.dtcsRecebidos

            atual.copy(
                rpm = pares["RPM"] ?: atual.rpm,
                velocidade = pares["VEL"] ?: pares["SPD"] ?: atual.velocidade,
                tempAgua = pares["TEMP"] ?: pares["ECT"] ?: pares["T"] ?: atual.tempAgua,
                bateria = pares["BAT"] ?: pares["VBAT"] ?: pares["B"] ?: atual.bateria,
                tps = pares["TPS"] ?: atual.tps,
                cargaMotor = pares["CARGA"] ?: pares["LOAD"] ?: atual.cargaMotor,
                sondaMv = pares["SONDA_MV"] ?: pares["O2MV"] ?: atual.sondaMv,
                sondaAfr = pares["SONDA_AFR"] ?: pares["AFR"] ?: atual.sondaAfr,
                consumo = pares["CONS"] ?: atual.consumo,
                consumoLh = pares["CONS_LH"] ?: pares["LH"] ?: atual.consumoLh,
                autonomiaKm = pares["AUTONOMIA"] ?: pares["AUT"] ?: atual.autonomiaKm,
                mapKpa = pares["MAP"] ?: atual.mapKpa,
                tempAr = pares["AR"] ?: pares["IAT"] ?: atual.tempAr,
                avancoIgnicao = pares["AVANCO"] ?: pares["IGN"] ?: atual.avancoIgnicao,
                stft = pares["STFT"] ?: atual.stft,
                dtcsRecebidos = dtcs
            )
        }
    }
}