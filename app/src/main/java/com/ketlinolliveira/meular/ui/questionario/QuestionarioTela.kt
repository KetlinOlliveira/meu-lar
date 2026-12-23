package com.ketlinolliveira.meular.ui.questionario

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.Aviso
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.Movimento
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas
import kotlin.math.roundToInt

/** Questionário de 4 passos de quem entra e ainda não tem plano. */
@Composable
fun QuestionarioTela(viewModel: QuestionarioViewModel) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val r = estado.respostas
    val total = RespostasQuestionario.TOTAL_PASSOS

    // Voltar do sistema volta um passo. No passo 1, segue o padrão (sai do app).
    BackHandler(enabled = estado.passo > 1) { viewModel.voltar() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        Cabecalho(
            passo = estado.passo,
            total = total,
            onVoltar = if (estado.passo > 1) ({ viewModel.voltar() }) else null,
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            val conteudo = Modifier.fillMaxSize()
            when (estado.passo) {
                1 -> PassoFase(fase = r.fase, onFase = viewModel::escolherFase, modifier = conteudo)
                2 -> PassoRitmo(
                    comQuem = r.comQuem,
                    onComQuem = viewModel::escolherComQuem,
                    dataMudanca = r.data,
                    onDataMudanca = viewModel::escolherData,
                    opcaoMensal = r.opcaoMensal,
                    onOpcaoMensal = viewModel::escolherOpcaoMensal,
                    outroValorCentavos = r.outroValorCentavos,
                    onOutroValor = viewModel::mudarOutroValor,
                    jaGuardadoCentavos = r.jaGuardadoCentavos,
                    onJaGuardado = viewModel::mudarJaGuardado,
                    modifier = conteudo,
                )
                3 -> PassoImovel(
                    pretende = r.pretende,
                    onPretende = viewModel::escolherPretende,
                    tipo = r.tipo,
                    onTipo = viewModel::escolherTipo,
                    mobilia = r.mobilia,
                    onMobilia = viewModel::escolherMobilia,
                    quartos = r.quartos,
                    onQuartos = viewModel::mudarQuartos,
                    banheiros = r.banheiros,
                    onBanheiros = viewModel::mudarBanheiros,
                    usoQuartos = r.usoQuartos,
                    onUsoQuarto = viewModel::escolherUsoQuarto,
                    uf = r.uf,
                    onUf = viewModel::escolherUf,
                    modifier = conteudo,
                )
                else -> {
                    val plano = estado.plano
                    if (plano == null) {
                        // O catálogo ainda está sendo lido (leva um instante na primeira vez).
                        CircularProgressIndicator(color = Cores.Acao, modifier = Modifier.align(Alignment.Center))
                    } else {
                        PassoJaTenho(
                            comodos = plano.comodos,
                            itens = plano.itens,
                            comodoAberto = estado.comodoAberto,
                            onAbrirComodo = viewModel::abrirComodo,
                            onAlternarItem = viewModel::alternarItem,
                            onMarcarTodos = viewModel::marcarTodos,
                            modifier = conteudo,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(Medidas.EspacoTela),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (estado.gravacao == Gravacao.ERRO) {
                Aviso(stringResource(R.string.erro_salvar_casa))
            }
            val ultimoPasso = estado.passo == total
            BotaoPrincipal(
                texto = when {
                    !ultimoPasso -> stringResource(R.string.continuar)
                    estado.gravacao == Gravacao.SALVANDO || estado.gravacao == Gravacao.CONCLUIDA ->
                        stringResource(R.string.salvando)
                    estado.itensMarcados == 0 -> stringResource(R.string.concluir)
                    else -> pluralStringResource(R.plurals.concluir_com_itens, estado.itensMarcados, estado.itensMarcados)
                },
                onClick = if (ultimoPasso) viewModel::concluir else viewModel::avancar,
                habilitado = estado.podeAvancar,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun Cabecalho(passo: Int, total: Int, onVoltar: (() -> Unit)?) {
    val descricao = stringResource(R.string.questionario_progresso_descricao, passo, total)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onVoltar != null) {
            IconButton(onClick = onVoltar) {
                Icon(painterResource(R.drawable.ic_voltar), contentDescription = stringResource(R.string.voltar))
            }
        } else {
            // Mesmo espaço do botão, para a barra não pular de lugar entre os passos.
            Spacer(Modifier.size(Medidas.ToqueMinimo))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics {
                    contentDescription = descricao
                    progressBarRangeInfo = ProgressBarRangeInfo(passo.toFloat(), 0f..total.toFloat(), steps = total - 1)
                },
        ) {
            LugarDoMascote(passo, total)
            // Barra em 4 partes, uma por passo
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(total) { i ->
                    val cor by animateColorAsState(
                        if (i < passo) Cores.Apoio else Cores.Contorno,
                        tween(Movimento.MEDIO),
                        label = "passo$i",
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(8.dp)
                            .background(cor, FormatoPilula),
                    )
                }
            }
        }
        Text(
            stringResource(R.string.questionario_progresso, passo, total),
            style = MaterialTheme.typography.titleSmall,
            color = Cores.TextoSecundario,
            modifier = Modifier.padding(start = 4.dp, end = 12.dp).clearAndSetSemantics { },
        )
    }
}

/** Tamanho reservado para o mascote. Cabe na altura da barra (48 dp) junto com a barra de passos. */
private val TAMANHO_MASCOTE = 32.dp

/**
 * Lugar do mascote: em cima da barra de passos, sobre o passo atual, andando até o próximo quando a pessoa avança.
 * Ainda não existe personagem, então o espaço fica reservado e vazio de propósito.
 * Quando houver, a imagem entra no Box marcado abaixo (com contentDescription = null: a barra já se descreve).
 */
@Composable
private fun LugarDoMascote(passo: Int, total: Int) {
    val centroDoPasso by animateFloatAsState((passo - 0.5f) / total, tween(Movimento.MEDIO), label = "mascote")
    Box(Modifier.fillMaxWidth().height(TAMANHO_MASCOTE)) {
        Box(
            Modifier.layout { medida, restricoes ->
                val lado = TAMANHO_MASCOTE.roundToPx()
                val largura = restricoes.maxWidth
                val colocavel = medida.measure(Constraints.fixed(lado, lado))
                layout(largura, lado) {
                    // Lê a posição só na hora de posicionar: a animação não recompõe a barra inteira.
                    val x = (largura * centroDoPasso - lado / 2f).roundToInt().coerceIn(0, (largura - lado).coerceAtLeast(0))
                    colocavel.place(x, 0)
                }
            },
        ) {
            // Mascote aqui.
        }
    }
}
