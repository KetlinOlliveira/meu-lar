package com.ketlinolliveira.meular.ui.cofrinho

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.MesGuardado
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.dinheiroCurto
import com.ketlinolliveira.meular.ui.componentes.nomeMesCurto
import com.ketlinolliveira.meular.ui.tema.Cores

private val LARGURA_BARRA = 24.dp
private val ALTURA_BARRAS = 120.dp
private val ESPACO_PARTES = 2.dp
private val CANTO_TOPO = 4.dp

/** Espaço acima das barras, para o texto "Plano: R$ 900" caber sobre a linha quando ela está no alto. */
private val ESPACO_ROTULO = 22.dp

/**
 * Barras empilhadas dos últimos meses, uma cor por pessoa. O mês atual já vem escolhido;
 * tocar num mês mostra em cima quanto cada um guardou. Linha tracejada no plano por mês.
 */
@Composable
internal fun GraficoMeses(tela: TelaCofrinho, nomeOutra: String) {
    val meses = tela.meses
    var escolhido by rememberSaveable { mutableIntStateOf(meses.lastIndex) }
    val plano = tela.guardarPorMesCentavos
    val maior = maxOf(plano ?: 0L, meses.maxOfOrNull { it.total } ?: 0L)

    Cartao(Modifier.fillMaxWidth(), espacoInterno = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.cofrinho_mes_a_mes), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(
                detalheDoMes(meses[escolhido.coerceIn(meses.indices)], tela, nomeOutra),
                style = MaterialTheme.typography.bodySmall,
                color = Cores.TextoSecundario,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Box(Modifier.fillMaxWidth()) {
                if (plano != null && maior > 0) {
                    val alturaLinha = ALTURA_BARRAS * (1f - plano.toFloat() / maior)
                    Box(Modifier.fillMaxWidth().height(ESPACO_ROTULO + ALTURA_BARRAS).clearAndSetSemantics {}) {
                        Text(
                            stringResource(R.string.cofrinho_plano, dinheiroCurto(plano)),
                            style = MaterialTheme.typography.labelSmall,
                            color = Cores.TextoSecundario,
                            modifier = Modifier.offset(y = alturaLinha + ESPACO_ROTULO - 18.dp),
                        )
                        Canvas(Modifier.fillMaxSize()) {
                            val y = (ESPACO_ROTULO + alturaLinha).toPx()
                            drawLine(
                                Cores.TextoSecundario,
                                Offset(0f, y),
                                Offset(size.width, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                            )
                        }
                    }
                }
                // Cada coluna inteira é a área de toque do mês.
                Row(Modifier.fillMaxWidth().padding(top = ESPACO_ROTULO).selectableGroup()) {
                    meses.forEachIndexed { i, mes ->
                        val falado = detalheDoMes(mes, tela, nomeOutra)
                        Column(
                            Modifier
                                .weight(1f)
                                .selectable(selected = i == escolhido, role = Role.Tab, onClick = { escolhido = i })
                                .semantics { contentDescription = falado }
                                .padding(bottom = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Canvas(Modifier.size(LARGURA_BARRA, ALTURA_BARRAS)) {
                                desenharPilha(partes(mes, tela), maior)
                            }
                            Text(
                                nomeMesCurto(mes.mes),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (i == escolhido) FontWeight.ExtraBold else FontWeight.Normal,
                                color = if (i == escolhido) Cores.Texto else Cores.TextoSecundario,
                                modifier = Modifier.clearAndSetSemantics {},
                            )
                        }
                    }
                }
            }
            if (tela.conjunto) {
                Row(
                    Modifier.clearAndSetSemantics {},
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Legenda(Cores.PessoaVoce, stringResource(R.string.juntos_voce))
                    Legenda(Cores.PessoaOutra, nomeOutra)
                }
            }
        }
    }
}

/** Valores de baixo para cima: eu, a outra pessoa, quem saiu. */
private fun partes(mes: MesGuardado, tela: TelaCofrinho): List<Pair<Long, Color>> {
    val eu = mes.porPessoa[tela.eu] ?: 0L
    val outra = tela.outra?.let { mes.porPessoa[it] } ?: 0L
    val saiu = mes.total - eu - outra
    return listOf(eu to Cores.PessoaVoce, outra to Cores.PessoaOutra, saiu to Cores.Contorno).filter { it.first > 0 }
}

/** Pilha com 2 dp entre as partes, base em zero e só o topo arredondado. */
private fun DrawScope.desenharPilha(partes: List<Pair<Long, Color>>, maior: Long) {
    if (maior <= 0 || partes.isEmpty()) return
    val espaco = ESPACO_PARTES.toPx()
    val canto = CANTO_TOPO.toPx()
    var base = size.height
    partes.forEachIndexed { i, (valor, cor) ->
        val altura = size.height * valor / maior - if (i > 0) espaco else 0f
        if (altura <= 0f) return@forEachIndexed
        if (i > 0) base -= espaco
        val topo = base - altura
        val ehTopo = i == partes.lastIndex
        val raio = if (ehTopo) CornerRadius(canto.coerceAtMost(altura), canto.coerceAtMost(altura)) else CornerRadius.Zero
        val caminho = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f, top = topo, right = size.width, bottom = base,
                    topLeftCornerRadius = raio, topRightCornerRadius = raio,
                    bottomLeftCornerRadius = CornerRadius.Zero, bottomRightCornerRadius = CornerRadius.Zero,
                ),
            )
        }
        drawPath(caminho, cor)
        base = topo
    }
}

@Composable
private fun detalheDoMes(mes: MesGuardado, tela: TelaCofrinho, nomeOutra: String): String {
    val nome = nomeMesCurto(mes.mes)
    val eu = mes.porPessoa[tela.eu] ?: 0L
    return if (tela.conjunto) {
        val outra = tela.outra?.let { mes.porPessoa[it] } ?: 0L
        stringResource(R.string.cofrinho_mes_dois, nome, dinheiroCurto(eu), nomeOutra, dinheiroCurto(outra))
    } else {
        stringResource(R.string.cofrinho_mes_valor, nome, dinheiroCurto(mes.total))
    }
}

@Composable
private fun Legenda(cor: Color, nome: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).background(cor, RoundedCornerShape(2.dp)))
        Text(nome, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario)
    }
}
