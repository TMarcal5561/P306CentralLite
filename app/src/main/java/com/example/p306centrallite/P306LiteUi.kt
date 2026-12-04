package com.example.p306centrallite

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class DiretrizesLayoutP306(
    val margemHorizontal: Dp = 16.dp,
    val margemVertical: Dp = 12.dp,
    val offsetFundoY: Dp = (-45).dp,
    val topoAbaixoTitulo: Dp = 250.dp, // 250.dp inicial.
    val espacoConteudoParaBotoes: Dp = 10.dp,
    val alturaArea5: Dp = 48.dp,
    val espacamentoBotoesArea5: Dp = 8.dp
)

@Composable
fun EstruturaPadraoP306(
    diretrizes: DiretrizesLayoutP306 = DiretrizesLayoutP306(),
    modifier: Modifier = Modifier,
    areaPrincipal: @Composable BoxScope.() -> Unit,
    barraInferior: (@Composable RowScope.() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(
                start = diretrizes.margemHorizontal,
                end = diretrizes.margemHorizontal,
                top = diretrizes.topoAbaixoTitulo,
                bottom = diretrizes.margemVertical
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            content = areaPrincipal
        )

        if (barraInferior != null) {
            Spacer(modifier = Modifier.height(diretrizes.espacoConteudoParaBotoes))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(diretrizes.alturaArea5),
                horizontalArrangement = Arrangement.spacedBy(diretrizes.espacamentoBotoesArea5),
                verticalAlignment = Alignment.CenterVertically,
                content = barraInferior
            )
        }
    }
}

@Composable
fun CardParametroEcu(
    nome: String,
    valor: String,
    unidade: String,
    modifier: Modifier = Modifier,
    altura: Dp = 60.dp
) {
    Column(
        modifier = modifier
            .height(altura)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC161D24))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = nome,
            color = Color(0xFFB0BEC5),
            fontSize = 10.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = valor,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = unidade,
                color = Color(0xFF4FC3F7),
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun BotaoAcaoP306(
    rotulo: String,
    corDestaque: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC12263A))
            .border(1.dp, corDestaque.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = rotulo,
            color = corDestaque,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}