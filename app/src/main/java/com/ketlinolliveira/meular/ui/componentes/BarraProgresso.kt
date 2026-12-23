package com.ketlinolliveira.meular.ui.componentes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoPilula

/**
 * Barra de progresso com rótulo opcional e porcentagem.
 * porcentagem vai de 0 a 100 e já chega arredondada (o cálculo fica no domínio).
 */
@Composable
fun BarraProgresso(
    porcentagem: Int,
    modifier: Modifier = Modifier,
    rotulo: String? = null,
    cor: Color = Cores.Apoio,
) {
    val limitada = porcentagem.coerceIn(0, 100)
    val textoPorcentagem = stringResource(R.string.progresso_porcentagem, limitada)
    // animateFloatAsState respeita a opção do sistema de remover animações.
    val fracao by animateFloatAsState(targetValue = limitada / 100f, label = "progresso")

    Column(
        modifier = modifier.clearAndSetSemantics {
            progressBarRangeInfo = ProgressBarRangeInfo(limitada / 100f, 0f..1f)
            contentDescription = listOfNotNull(rotulo, textoPorcentagem).joinToString(", ")
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (rotulo != null) {
                Text(rotulo, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            }
            Text(textoPorcentagem, style = MaterialTheme.typography.titleMedium, color = cor)
        }
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(10.dp)
                .background(Cores.Contorno, FormatoPilula),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fracao)
                    .background(cor, FormatoPilula),
            )
        }
    }
}
