package com.example.p306centrallite

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            MaterialTheme {
                NavegacaoPrincipalP306()
            }
        }
    }
}

@Composable
fun NavegacaoPrincipalP306(diretrizes: DiretrizesLayoutP306 = DiretrizesLayoutP306()) {
    val context = LocalContext.current
    val activity = context as? Activity
    val bleManager = remember { BleManager(context) }

    var telaAtual by remember { mutableStateOf("AVISO") }
    var ultimoToqueVoltarMs by remember { mutableLongStateOf(0L) }

    BackHandler(enabled = telaAtual == "ECU_AVANCADOS" || telaAtual == "ECU_DTC") {
        telaAtual = "ECU"
    }

    BackHandler(enabled = telaAtual == "ECU") {
        telaAtual = "CONEXAO"
    }

    BackHandler(enabled = telaAtual == "CONEXAO") {
        val agora = System.currentTimeMillis()
        if (agora - ultimoToqueVoltarMs <= 2500L) {
            activity?.finish()
        } else {
            ultimoToqueVoltarMs = agora
            Toast.makeText(context, "Pressione voltar novamente para sair.", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            bleManager.desconectar()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0E12))) {
        Image(
            painter = painterResource(id = R.drawable.bg_peugeot_306),
            contentDescription = "Peugeot 306 Background",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .offset(y = diretrizes.offsetFundoY)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xB30A0E12), Color(0x330A0E12), Color(0xEE0A0E12))
                    )
                )
        )

        when (telaAtual) {
            "AVISO" -> TelaAvisoInicial(
                onAvancarParaBle = { telaAtual = "CONEXAO" }
            )
            "CONEXAO" -> TelaConexaoBle(
                bleManager = bleManager,
                onConectadoComSucesso = { telaAtual = "ECU" }
            )
            "ECU" -> TelaEcuDiagnostico(
                bleManager = bleManager,
                onComandoBle = { bleManager.enviarComando(it) },
                onAbrirDadosAvancados = { telaAtual = "ECU_AVANCADOS" },
                onAbrirCodigoFalhas = { telaAtual = "ECU_DTC" }
            )
            "ECU_AVANCADOS" -> TelaDadosAvancadosEcu(
                bleManager = bleManager
            )
            "ECU_DTC" -> TelaCodigosFalhasEcu(
                bleManager = bleManager,
                onComandoBle = { bleManager.enviarComando(it) }
            )
        }

        if (telaAtual != "AVISO") {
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(10f)
                    .systemBarsPadding()
                    .padding(horizontal = diretrizes.margemHorizontal, vertical = diretrizes.margemVertical)
            )
        }
    }
}