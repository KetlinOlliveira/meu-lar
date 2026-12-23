package com.ketlinolliveira.meular.ui.perfil

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.RefazerPlano
import com.ketlinolliveira.meular.dominio.ResultadoRefazer
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.questionario.Cabecalho
import com.ketlinolliveira.meular.ui.questionario.PassoFase
import com.ketlinolliveira.meular.ui.questionario.PassoImovel
import com.ketlinolliveira.meular.ui.questionario.PassoJaTenho
import com.ketlinolliveira.meular.ui.questionario.PassoRitmo
import com.ketlinolliveira.meular.ui.questionario.RespostasQuestionario
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas

/** Edita uma parte das respostas ou refaz o plano inteiro. Fecha sozinha depois de salvar. */
@Composable
fun EditarCasaTela(onFechar: () -> Unit, viewModel: EditarCasaViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val r = estado.respostas
    val refazendo = estado.secao == SecaoEdicao.REFAZER

    LaunchedEffect(estado.concluida) { if (estado.concluida) onFechar() }
    BackHandler(enabled = refazendo && estado.passo > 1) { viewModel.voltar() }
    val voltar = { if (!viewModel.voltar()) onFechar() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        if (refazendo) {
            Cabecalho(passo = estado.passo, total = RespostasQuestionario.TOTAL_PASSOS, onVoltar = voltar)
        } else {
            BarraTopo(stringResource(R.string.editar_titulo), onVoltar = voltar)
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            val conteudo = Modifier.fillMaxSize()
            when {
                estado.erro -> Text(
                    stringResource(R.string.casa_erro_texto),
                    color = Cores.TextoSecundario,
                    modifier = Modifier.align(Alignment.Center).padding(Medidas.EspacoTela),
                )
                r == null -> CircularProgressIndicator(color = Cores.Acao, modifier = Modifier.align(Alignment.Center))
                estado.passo == 1 -> PassoFase(fase = r.fase, onFase = viewModel::escolherFase, modifier = conteudo)
                estado.passo == 2 -> PassoRitmo(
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
                estado.passo == 3 -> PassoImovel(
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
                    // Fora do refazer, o estado é editado à parte, no Perfil.
                    onUf = if (refazendo) viewModel::escolherUf else null,
                    modifier = conteudo,
                )
                else -> {
                    val previa = estado.previa
                    if (previa == null) {
                        CircularProgressIndicator(color = Cores.Acao, modifier = Modifier.align(Alignment.Center))
                    } else {
                        PassoJaTenho(
                            comodos = previa.comodos,
                            itens = previa.itens,
                            comodoAberto = estado.comodoAberto,
                            onAbrirComodo = viewModel::abrirComodo,
                            onAlternarItem = viewModel::alternarItem,
                            onMarcarTodos = viewModel::marcarTodos,
                            podeAlternar = RefazerPlano::podeAlternar,
                            modifier = conteudo,
                        )
                    }
                }
            }
        }

        BotaoPrincipal(
            texto = when {
                !estado.ultimoPasso -> stringResource(R.string.continuar)
                estado.secao == SecaoEdicao.IMOVEL || refazendo -> stringResource(R.string.editar_revisar)
                else -> stringResource(R.string.salvar)
            },
            onClick = if (estado.ultimoPasso) viewModel::salvar else viewModel::avancar,
            habilitado = estado.podeAvancar,
            modifier = Modifier.fillMaxWidth().padding(Medidas.EspacoTela),
        )
    }

    estado.resumo?.let { resumo ->
        DialogoResumo(
            resultado = resumo,
            alternados = estado.alternados,
            onConfirmar = viewModel::confirmar,
            onCancelar = viewModel::cancelarResumo,
        )
    }
}

@Composable
private fun BarraTopo(titulo: String, onVoltar: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onVoltar) {
            Icon(painterResource(R.drawable.ic_voltar), contentDescription = stringResource(R.string.voltar))
        }
        Text(titulo, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    }
}

/** O que entra e o que sai do plano, para a pessoa conferir antes de gravar. */
@Composable
private fun DialogoResumo(resultado: ResultadoRefazer, alternados: Int, onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    val linhas = buildList {
        if (resultado.comodosNovos.isNotEmpty()) {
            // map (e não o lambda do joinToString) porque o texto vem de um @Composable.
            val nomes = resultado.comodosNovos.map { comodo ->
                val n = resultado.itensNovos.count { it.comodoId == comodo.id }
                pluralStringResource(R.plurals.resumo_comodo_com_itens, n, comodo.nome, n)
            }.joinToString(", ")
            add(stringResource(R.string.resumo_entram_comodos, nomes))
        }
        val idsNovos = resultado.comodosNovos.map { it.id }.toSet()
        val novosEmExistentes = resultado.itensNovos.count { it.comodoId !in idsNovos }
        if (novosEmExistentes > 0) {
            add(pluralStringResource(R.plurals.resumo_entram_itens, novosEmExistentes, novosEmExistentes))
        }
        if (resultado.comodosRemovidos.isNotEmpty()) {
            val nomes = resultado.comodosRemovidos.map { comodo ->
                val n = resultado.itensRemovidos.count { it.comodoId == comodo.id }
                pluralStringResource(R.plurals.resumo_comodo_com_itens, n, comodo.nome, n)
            }.joinToString(", ")
            add(stringResource(R.string.resumo_saem_comodos, nomes))
        }
        if (resultado.comodosMantidos.isNotEmpty()) {
            add(stringResource(R.string.resumo_ficam_comodos, resultado.comodosMantidos.joinToString(", ") { it.nome }))
        }
        val passaram = resultado.passaramAVirComImovel.size
        if (passaram > 0) add(pluralStringResource(R.plurals.resumo_vem_com_imovel, passaram, passaram))
        val voltaram = resultado.voltaramParaLista.size
        if (voltaram > 0) add(pluralStringResource(R.plurals.resumo_voltam_lista, voltaram, voltaram))
        if (alternados > 0) add(pluralStringResource(R.plurals.resumo_alternados, alternados, alternados))
    }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.resumo_titulo)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (linhas.isEmpty()) Text(stringResource(R.string.resumo_nada_muda))
                linhas.forEach { Text("• $it") }
                Text(
                    stringResource(R.string.resumo_preserva),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Cores.Apoio,
                )
            }
        },
        confirmButton = { TextButton(onClick = onConfirmar) { Text(stringResource(R.string.confirmar)) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.voltar)) } },
        containerColor = Cores.Cartao,
    )
}
