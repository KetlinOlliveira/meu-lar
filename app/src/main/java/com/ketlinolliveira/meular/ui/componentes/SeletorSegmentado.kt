package com.ketlinolliveira.meular.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao
import com.ketlinolliveira.meular.ui.tema.Medidas

private val Folga = 4.dp
private val RecuoTexto = 8.dp

/**
 * Escolha única entre 2 a 4 opções curtas, lado a lado (ex.: Alugar | Comprar).
 * Se alguma palavra não couber inteira no segmento (fonte grande, tela estreita),
 * as opções passam a ficar uma embaixo da outra, em vez de partir a palavra no meio.
 */
@Composable
fun <T> SeletorSegmentado(
    opcoes: List<T>,
    selecionada: T?,
    rotulo: @Composable (T) -> String,
    onSelecionar: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotulos = opcoes.map { rotulo(it) }
    val estilo = MaterialTheme.typography.labelLarge
    val medidor = rememberTextMeasurer()
    val densidade = LocalDensity.current

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val larguraSegmentoPx = with(densidade) {
            ((maxWidth - Folga * 2 - Folga * (opcoes.size - 1)) / opcoes.size - RecuoTexto * 2).toPx()
        }
        val maiorPalavraPx = rotulos
            .flatMap { it.split(' ') }
            .maxOfOrNull { medidor.measure(it, estilo).size.width } ?: 0
        val empilhar = maiorPalavraPx > larguraSegmentoPx

        val fundo = Modifier
            .fillMaxWidth()
            .background(Cores.Cartao, FormatoCartao)
            .padding(Folga)
            .selectableGroup()

        if (empilhar) {
            Column(fundo, verticalArrangement = Arrangement.spacedBy(Folga)) {
                opcoes.forEachIndexed { i, opcao ->
                    Segmento(rotulos[i], opcao == selecionada, { onSelecionar(opcao) }, Modifier.fillMaxWidth())
                }
            }
        } else {
            Row(fundo.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Folga)) {
                opcoes.forEachIndexed { i, opcao ->
                    Segmento(rotulos[i], opcao == selecionada, { onSelecionar(opcao) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun Segmento(texto: String, ativo: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = Medidas.ToqueMinimo)
            .clip(FormatoCartao)
            .background(if (ativo) Cores.Acao else Cores.Cartao)
            .selectable(selected = ativo, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = RecuoTexto, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge,
            color = if (ativo) Cores.TextoSobreAcao else Cores.Texto,
            textAlign = TextAlign.Center,
        )
    }
}
