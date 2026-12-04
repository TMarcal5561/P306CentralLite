package com.example.p306centrallite

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DispositivoBleItem(
    val nome: String,
    val mac: String,
    val rssi: Int,
    val isDemo: Boolean = false
)

data class DadosVeiculoP306(
    val ecu: String = "Sagem SL96",
    val motor: String = "1.8 16V XU7JP4"
)

data class DadosEcuLite(
    val rpm: String = "--",
    val velocidade: String = "--",
    val tempAgua: String = "--",
    val bateria: String = "--",
    val tps: String = "--",
    val cargaMotor: String = "--",
    val sondaMv: String = "--",
    val sondaAfr: String = "--",
    val consumo: String = "--",
    val consumoLh: String = "--",
    val autonomiaKm: String = "--",
    val mapKpa: String = "--",
    val tempAr: String = "--",
    val avancoIgnicao: String = "--",
    val stft: String = "--",
    val dtcsRecebidos: List<String> = emptyList()
)

data class InfoFalha(
    val codigo: String,
    val sistema: String,
    val descricao: String
)

object BibliotecaDtc {
    private val mapaFalhas = mapOf(
        "P0105" to InfoFalha("P0105", "Admissão / MAP", "Falha no circuito do sensor de pressão absoluta (MAP)"),
        "P0110" to InfoFalha("P0110", "Admissão / Temperatura", "Falha no sensor de temperatura do ar admitido (IAT)"),
        "P0115" to InfoFalha("P0115", "Arrefecimento", "Falha no sensor de temperatura da água (ECT)"),
        "P0120" to InfoFalha("P0120", "Corpo de Borboleta", "Falha no sensor de posição da borboleta (TPS)"),
        "P0130" to InfoFalha("P0130", "Injeção / Escape", "Falha no circuito da sonda lambda (Banco 1)"),
        "P0201" to InfoFalha("P0201", "Injeção de Combustível", "Falha no circuito do bico injetor - Cilindro 1"),
        "P0202" to InfoFalha("P0202", "Injeção de Combustível", "Falha no circuito do bico injetor - Cilindro 2"),
        "P0203" to InfoFalha("P0203", "Injeção de Combustível", "Falha no circuito do bico injetor - Cilindro 3"),
        "P0204" to InfoFalha("P0204", "Injeção de Combustível", "Falha no circuito do bico injetor - Cilindro 4"),
        "P0335" to InfoFalha("P0335", "Ignição / Sincronismo", "Falha no sensor de rotação (CKP)"),
        "P0351" to InfoFalha("P0351", "Ignição", "Falha no primário/secundário da bobina de ignição A"),
        "P0352" to InfoFalha("P0352", "Ignição", "Falha no primário/secundário da bobina de ignição B"),
        "P0500" to InfoFalha("P0500", "Transmissão / Velocidade", "Falha no sensor de velocidade do veículo (VSS)"),
        "P0505" to InfoFalha("P0505", "Marcha Lenta", "Falha no atuador de controle da marcha lenta (motor de passo)")
    )

    fun consultarCodigo(codigoRaw: String): InfoFalha {
        val codigoLimpo = codigoRaw.trim().uppercase()
        return mapaFalhas[codigoLimpo] ?: InfoFalha(
            codigo = codigoLimpo,
            sistema = "Sistema Desconhecido / Específico PSA",
            descricao = "Código não catalogado na biblioteca local."
        )
    }

    fun salvarNoHistorico(context: Context, codigo: String) {
        val prefs = context.getSharedPreferences("p306_historico_dtc", Context.MODE_PRIVATE)
        val atual = prefs.getString("lista", "") ?: ""
        val data = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val info = consultarCodigo(codigo)
        val novaLinha = "$data vert{}${info.codigo} (${info.sistema}) -${info.descricao}"
        val atualizado = if (atual.isEmpty()) novaLinha else "$novaLinha\n$atual"
        prefs.edit().putString("lista", atualizado).apply()
    }

    fun lerHistorico(context: Context): List<String> {
        val prefs = context.getSharedPreferences("p306_historico_dtc", Context.MODE_PRIVATE)
        val texto = prefs.getString("lista", "") ?: ""
        return if (texto.isEmpty()) emptyList() else texto.split("\n")
    }

    fun limparHistoricoLocal(context: Context) {
        context.getSharedPreferences("p306_historico_dtc", Context.MODE_PRIVATE)
            .edit().remove("lista").apply()
    }
}