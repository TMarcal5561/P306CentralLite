package com.example.p306centrallite

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

private const val PREFS_NOME = "p306_central_prefs"
private const val CHAVE_ACEITE_TERMOS = "aceitou_termos_referencia"

// ==================== 1. TELA AVISO INICIAL ====================
@Composable
fun TelaAvisoInicial(onAvancarParaBle: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NOME, Context.MODE_PRIVATE) }

    var aceitouSalvo by remember { mutableStateOf(prefs.getBoolean(CHAVE_ACEITE_TERMOS, false)) }
    var marcandoAgora by remember { mutableStateOf(false) }
    var segundosRestantes by remember { mutableIntStateOf(10) }

    LaunchedEffect(aceitouSalvo) {
        if (aceitouSalvo) {
            segundosRestantes = 10
            while (segundosRestantes > 0) {
                delay(1000L)
                segundosRestantes--
            }
            onAvancarParaBle()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = buildAnnotatedString {
                    append("P306 CENTRAL ")
                    withStyle(SpanStyle(color = Color(0xFF19CB09))) {
                        append("Lite")
                    }
                },
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(30.dp))

            Image(
                painter = painterResource(id = R.drawable.splash_screen),
                contentDescription = "Splash P306",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0x444FC3F7), RoundedCornerShape(14.dp))
            )
        }
        Spacer(modifier = Modifier.height(30.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xCC161D24))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "AVISO DE USO E REFERÊNCIA",
                color = Color(0xFF4FC3F7),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Este aplicativo foi desenvolvido exclusivamente para fins de referência, estudo e uso por entusiastas em varredura e testes leves. Não se trata de equipamento de diagnóstico profissional de oficina nem substitui ferramentas dedicadas.",
                color = Color(0xFFE0E6ED),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Os criadores do aplicativo não se responsabilizam por quaisquer danos, falhas de comunicação, alterações ou consequências decorrentes do uso deste software ou do hardware conectado ao veículo.",
                color = Color(0xFFB0BEC5),
                fontSize = 11.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            if (!aceitouSalvo) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC161D24))
                        .clickable { marcandoAgora = !marcandoAgora }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = marcandoAgora,
                        onCheckedChange = { marcandoAgora = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Color(0xFF4FC3F7),
                            uncheckedColor = Color(0xFFB0BEC5),
                            checkmarkColor = Color(0xFF0A0E12)
                        )
                    )
                    Text(
                        text = "Li e concordo com os termos e o uso apenas para referência.",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        prefs.edit().putBoolean(CHAVE_ACEITE_TERMOS, true).apply()
                        aceitouSalvo = true
                        onAvancarParaBle()
                    },
                    enabled = marcandoAgora,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1976D2),
                        disabledContainerColor = Color(0x331976D2)
                    )
                ) {
                    Text("CONCORDAR E AVANÇAR", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                }
            } else {
                Text(
                    text = "Checando dados anteriores...",
                    color = Color(0xFFFFD54F),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Button(
                    onClick = onAvancarParaBle,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2))
                ) {
                    Text("AVANÇAR (${segundosRestantes}s)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                }
            }
        }
    }
}

// ==================== 2. TELA CONEXÃO BLE ====================
@SuppressLint("MissingPermission")
@Composable
fun TelaConexaoBle(
    bleManager: BleManager,
    diretrizes: DiretrizesLayoutP306 = DiretrizesLayoutP306(),
    onConectadoComSucesso: (DispositivoBleItem) -> Unit
) {
    val context = LocalContext.current

    var buscando by remember { mutableStateOf(false) }
    var segundosRestantes by remember { mutableIntStateOf(20) }
    var macConectando by remember { mutableStateOf<String?>(null) }
    var ultimoDispositivoConectado by remember { mutableStateOf<DispositivoBleItem?>(null) }

    val dispositivosEncontrados by bleManager.dispositivosEncontrados.collectAsState()
    val statusBle by bleManager.statusBle.collectAsState()
    val macConectado by bleManager.macConectado.collectAsState()

    LaunchedEffect(macConectado, dispositivosEncontrados) {
        if (macConectado != null) {
            val achado = dispositivosEncontrados.find { it.mac == macConectado }
            if (achado != null) {
                ultimoDispositivoConectado = achado
            } else if (ultimoDispositivoConectado == null || ultimoDispositivoConectado?.mac != macConectado) {
                ultimoDispositivoConectado = DispositivoBleItem(
                    nome = "ESP32 Conectado",
                    mac = macConectado!!,
                    rssi = 0
                )
            }
        } else {
            ultimoDispositivoConectado = null
        }
    }

    val listaExibida = remember(dispositivosEncontrados, macConectado, ultimoDispositivoConectado) {
        val conectadoAtual = ultimoDispositivoConectado?.takeIf { it.mac == macConectado }
        if (conectadoAtual != null) {
            listOf(conectadoAtual) + dispositivosEncontrados.filterNot { it.mac == conectadoAtual.mac }
        } else {
            dispositivosEncontrados
        }
    }

    val bluetoothAdapter: BluetoothAdapter? = remember {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    }
    var bluetoothAtivado by remember { mutableStateOf(bluetoothAdapter?.isEnabled == true) }

    LaunchedEffect(Unit) {
        while (true) {
            bluetoothAtivado = bluetoothAdapter?.isEnabled == true
            delay(1000L)
        }
    }

    LaunchedEffect(macConectado, statusBle) {
        if (
            macConectado != null ||
            statusBle.contains("Desconectado", true) ||
            statusBle.contains("Falha", true) ||
            statusBle.contains("não encontrado", true)
        ) {
            macConectando = null
        }
    }

    val permissoesNecessarias = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    val ativarBluetoothLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        bluetoothAtivado = bluetoothAdapter?.isEnabled == true
        if (result.resultCode == Activity.RESULT_OK || bluetoothAtivado) {
            macConectando = null
            buscando = true
        }
    }

    fun verificarBluetoothEIniciarBusca() {
        val adapter = bluetoothAdapter ?: return
        bluetoothAtivado = adapter.isEnabled
        if (!adapter.isEnabled) {
            ativarBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        } else {
            macConectando = null
            buscando = true
        }
    }

    val pedirPermissoesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissoes ->
        if (permissoes.values.all { it }) verificarBluetoothEIniciarBusca()
    }

    fun iniciarBuscaReal() {
        val temPermissao = permissoesNecessarias.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (temPermissao) verificarBluetoothEIniciarBusca()
        else pedirPermissoesLauncher.launch(permissoesNecessarias)
    }

    LaunchedEffect(buscando) {
        if (buscando) {
            segundosRestantes = 20
            bleManager.iniciarScan()
            while (segundosRestantes > 0 && buscando) {
                delay(1000L)
                segundosRestantes--
            }
            buscando = false
            bleManager.pararScan()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            buscando = false
            bleManager.pararScan()
        }
    }

    EstruturaPadraoP306(
        diretrizes = diretrizes,
        areaPrincipal = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xB80E141B))
                    .border(1.dp, Color(0x554FC3F7), RoundedCornerShape(14.dp))
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_bluetooth_simbolo),
                        contentDescription = "Bluetooth",
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "CONEXÃO BLUETOOTH",
                        color = Color(0xFF4FC3F7),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (bluetoothAtivado) "ATIVADO" else "DESATIVADO",
                        color = if (bluetoothAtivado) Color(0xFF66BB6A) else Color(0xFFEF5350),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp),
                    thickness = 1.dp,
                    color = Color(0x284FC3F7)
                )

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    if (listaExibida.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (buscando) "Procurando dispositivos Bluetooth..." else "Nenhum dispositivo na lista",
                                color = Color(0xFF90A4AE),
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listaExibida, key = { it.mac }) { device ->
                                val conectado = macConectado == device.mac
                                val conectando = macConectando == device.mac
                                val (textoBotao, corDestaque, fundoBotao) = when {
                                    conectado -> Triple("DESCONECTAR", Color(0xFF66BB6A), Color(0x2E66BB6A))
                                    conectando -> Triple("AGUARDE", Color(0xFFFFB74D), Color(0x26FFB74D))
                                    else -> Triple("CONECTAR", Color(0xFF4FC3F7), Color.Transparent)
                                }

                                val acaoClique = {
                                    if (conectado) {
                                        macConectando = null
                                        bleManager.desconectar()
                                    } else if (!conectando) {
                                        buscando = false
                                        bleManager.pararScan()
                                        macConectando = device.mac
                                        bleManager.conectar(device) {
                                            macConectando = null
                                            onConectadoComSucesso(it)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (conectado) Color(0xCC13241B) else Color(0xCC161D24))
                                        .border(
                                            1.dp,
                                            if (conectado) Color(0x6666BB6A) else Color(0x33FFFFFF),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable(onClick = acaoClique)
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = device.nome,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = if (conectado) "${device.mac} • CONECTADO" else "${device.mac} • ${device.rssi} dBm",
                                            maxLines = 1,
                                            color = if (conectado) Color(0xFF81C784) else Color(0xFF90A4AE),
                                            fontSize = 10.sp
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = acaoClique,
                                        modifier = Modifier.height(32.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = fundoBotao,
                                            contentColor = corDestaque
                                        ),
                                        border = BorderStroke(1.dp, corDestaque),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(textoBotao, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        barraInferior = {
            Button(
                onClick = { if (buscando) buscando = false else iniciarBuscaReal() },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (buscando) Color(0xFFD32F2F) else Color(0xFF1976D2)
                )
            ) {
                Text(
                    text = if (buscando) "PARAR BUSCA (${segundosRestantes}s)" else "BUSCAR DISPOSITIVOS",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (macConectado != null && ultimoDispositivoConectado != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        buscando = false
                        bleManager.pararScan()
                        onConectadoComSucesso(ultimoDispositivoConectado!!)
                    },
                    modifier = Modifier.fillMaxHeight(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text(
                        text = "ECU",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    )
}

// ==================== 3. TELA PRINCIPAL ECU ====================
@Composable
fun TelaEcuDiagnostico(
    bleManager: BleManager,
    diretrizes: DiretrizesLayoutP306 = DiretrizesLayoutP306(),
    dadosVeiculo: DadosVeiculoP306 = DadosVeiculoP306(),
    onComandoBle: (String) -> Unit,
    onAbrirDadosAvancados: () -> Unit,
    onAbrirCodigoFalhas: () -> Unit
) {
    val macConectado by bleManager.macConectado.collectAsState()
    val statusBle by bleManager.statusBle.collectAsState()
    val dadosBle by bleManager.dadosEcu.collectAsState()

    val qtdFalhas = dadosBle.dtcsRecebidos.size
    val textoFalhas = if (qtdFalhas == 0) "0 FALHAS" else "$qtdFalhas ${if (qtdFalhas == 1) "FALHA" else "FALHAS"}"
    val corFalhas = if (qtdFalhas == 0) Color(0xFF66BB6A) else Color(0xFFFFB74D)

    val (textoStatus, corStatus) = when {
        statusBle.contains("Lendo", true) || dadosBle.rpm != "--" -> "LENDO" to Color(0xFF4FC3F7)
        macConectado != null -> "CONECTADO" to Color(0xFF66BB6A)
        else -> "DESCONECTADO" to Color(0xFFEF5350)
    }

    val sondaTexto = if (dadosBle.sondaMv == "--" && dadosBle.sondaAfr == "--") {
        "--"
    } else {
        "${dadosBle.sondaMv} mV • ${dadosBle.sondaAfr}"
    }

    EstruturaPadraoP306(
        diretrizes = diretrizes,
        areaPrincipal = {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC161D24))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ECU / INJEÇÃO",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(corStatus.copy(alpha = 0.16f))
                                .border(1.dp, corStatus.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(textoStatus, color = corStatus, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${dadosVeiculo.ecu} • ${dadosVeiculo.motor}",
                            color = Color(0xFF90A4AE),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = textoFalhas,
                            color = corFalhas,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardParametroEcu("RPM", dadosBle.rpm, "RPM", Modifier.weight(1f))
                        CardParametroEcu("Velocidade", dadosBle.velocidade, "km/h", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardParametroEcu("Temp. Água", dadosBle.tempAgua, "°C", Modifier.weight(1f))
                        CardParametroEcu("Tensão Bateria", dadosBle.bateria, "VCC", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardParametroEcu("Posição Acelerador (TPS)", dadosBle.tps, "%", Modifier.weight(1f))
                        CardParametroEcu("Carga do Motor", dadosBle.cargaMotor, "% (0-100)", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardParametroEcu("Sonda Lambda / AFR", sondaTexto, "mV / AFR", Modifier.weight(1f))
                        CardParametroEcu("Consumo", dadosBle.consumo, "km/L", Modifier.weight(1f))
                    }
                }
            }
        },
        barraInferior = {
            BotaoAcaoP306("ECU / Consumo", Color(0xFF4FC3F7), Modifier.weight(1f)) {
                onComandoBle("ECU:REQ_CONSUMO")
                onAbrirDadosAvancados()
            }
            BotaoAcaoP306("Falhas DTC", Color(0xFFFFB74D), Modifier.weight(1f)) {
                onComandoBle("ECU:READ_DTC")
                onAbrirCodigoFalhas()
            }
        }
    )
}

// ==================== 4. TELA ECU / CONSUMO + GRÁFICO EM TEMPO REAL ====================
// ==================== 4. TELA ECU / CONSUMO + GRÁFICO EM TEMPO REAL ====================
@Composable
fun TelaDadosAvancadosEcu(
    bleManager: BleManager,
    diretrizes: DiretrizesLayoutP306 = DiretrizesLayoutP306()
) {
    val dadosBle by bleManager.dadosEcu.collectAsState()
    val historicoConsumo = remember { mutableStateListOf<Float>() }

    LaunchedEffect(dadosBle.consumo, dadosBle.consumoLh) {
        val ponto = dadosBle.consumoLh.replace(",", ".").toFloatOrNull()
            ?: dadosBle.consumo.replace(",", ".").toFloatOrNull()
        if (ponto != null) {
            historicoConsumo.add(ponto)
            if (historicoConsumo.size > 30) {
                historicoConsumo.removeAt(0)
            }
        }
    }

    val consumoGasolinaTexto = when {
        dadosBle.consumo != "--" && dadosBle.consumoLh != "--" -> "${dadosBle.consumo} km/L • ${dadosBle.consumoLh} L/h"
        dadosBle.consumo != "--" -> "${dadosBle.consumo} km/L"
        dadosBle.consumoLh != "--" -> "${dadosBle.consumoLh} L/h"
        else -> "--"
    }

    EstruturaPadraoP306(
        diretrizes = diretrizes,
        areaPrincipal = {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC161D24))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "ECU / Consumo",
                        color = Color(0xFF4FC3F7),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CardParametroEcu("Pressão Coletor (MAP)", dadosBle.mapKpa, "kPa", Modifier.weight(1f), 60.dp)
                        CardParametroEcu("Temperatura do Ar", dadosBle.tempAr, "°C", Modifier.weight(1f), 60.dp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CardParametroEcu(
                            nome = "Avanço de Ignição",
                            valor = dadosBle.avancoIgnicao,
                            unidade = "° APMS",
                            Modifier.weight(1f),
                            altura = 60.dp
                        )
                        CardParametroEcu(
                            nome = "Correção Curto Prazo (STFT)",
                            valor = dadosBle.stft,
                            unidade = "%",
                            modifier = Modifier.weight(1f),
                            altura = 60.dp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CardParametroEcu(
                            nome = "Consumo Gasolina",
                            valor = consumoGasolinaTexto,
                            unidade = "GAS",
                            modifier = Modifier.weight(1f),
                            altura = 60.dp
                        )
                        CardParametroEcu(
                            nome = "Autonomia",
                            valor = dadosBle.autonomiaKm,
                            unidade = "km",
                            modifier = Modifier.weight(1f),
                            altura = 60.dp
                        )
                    }

                    Text(
                        text = "GRÁFICO EM TEMPO REAL",
                        color = Color(0xFF66BB6A),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false
                    )

                    GraficoConsumoTempoReal(
                        valores = historicoConsumo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0A0E12))
                            .border(1.dp, Color(0x284FC3F7), RoundedCornerShape(8.dp))
                            .padding(5.dp)
                    )
                }
            }
        }
    )
}

@Composable
private fun GraficoConsumoTempoReal(
    valores: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val linhasGrade = 3
        for (i in 0..linhasGrade) {
            val y = size.height * (i / linhasGrade.toFloat())
            drawLine(
                color = Color(0x1A4FC3F7),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        if (valores.size < 2) return@Canvas

        val minVal = valores.minOrNull() ?: 0f
        val maxVal = valores.maxOrNull() ?: 1f
        val faixa = (maxVal - minVal).coerceAtLeast(0.5f)
        val passoX = size.width / (valores.size - 1).coerceAtLeast(1)

        val caminho = Path()
        valores.forEachIndexed { idx, v ->
            val x = idx * passoX
            val normalizado = ((v - minVal) / faixa).coerceIn(0f, 1f)
            val y = size.height - (normalizado * size.height)
            if (idx == 0) caminho.moveTo(x, y) else caminho.lineTo(x, y)
        }

        drawPath(
            path = caminho,
            color = Color(0xFF66BB6A),
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

// ==================== 5. TELA CÓDIGOS DE FALHAS (DTC) ====================
// ==================== 5. TELA CÓDIGOS DE FALHAS (DTC) ====================
@Composable
fun TelaCodigosFalhasEcu(
    bleManager: BleManager,
    diretrizes: DiretrizesLayoutP306 = DiretrizesLayoutP306(),
    onComandoBle: (String) -> Unit
) {
    val dadosBle by bleManager.dadosEcu.collectAsState()
    var avisoAcao by remember { mutableStateOf("") }

    EstruturaPadraoP306(
        diretrizes = diretrizes,
        areaPrincipal = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCC161D24))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = "Código de Falhas DTC • ECU / Injeção",
                    color = Color(0xFFFFB74D),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 10.dp),
                    thickness = 1.dp,
                    color = Color(0x28FFB74D)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (avisoAcao.isNotEmpty()) {
                        Text(text = avisoAcao, color = Color(0xFF90A4AE), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (dadosBle.dtcsRecebidos.isEmpty() && avisoAcao.isEmpty()) {
                        Text(
                            text = "Nenhuma falha DTC registrada.",
                            color = Color(0xFF90A4AE),
                            fontSize = 12.sp
                        )
                    }
                    dadosBle.dtcsRecebidos.forEach { codigo ->
                        val info = BibliotecaDtc.consultarCodigo(codigo)
                        Text(
                            text = "${info.codigo} • ${info.sistema}: ${info.descricao}",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        barraInferior = {
            BotaoAcaoP306("Buscar Falhas", Color(0xFF4FC3F7), Modifier.weight(1f)) {
                avisoAcao = "Comando ECU:READ_DTC enviado."
                onComandoBle("ECU:READ_DTC")
            }
            BotaoAcaoP306("Apagar Erros", Color(0xFFFFB74D), Modifier.weight(1f)) {
                avisoAcao = "Comando ECU:CLEAR_DTC enviado."
                onComandoBle("ECU:CLEAR_DTC")
            }
        }
    )
}