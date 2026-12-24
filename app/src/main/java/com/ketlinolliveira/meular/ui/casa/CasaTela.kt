package com.ketlinolliveira.meular.ui.casa

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import com.ketlinolliveira.meular.ui.componentes.PoseGato
import com.ketlinolliveira.meular.ui.componentes.Mascote
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.Comemoracao
import com.ketlinolliveira.meular.dominio.Progresso
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.ImagemGeral
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.EntradaSuave
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas

/** Diálogo aberto agora. Fica salvo para sobreviver a girar a tela. */
private enum class Dialogo { NOVO_ITEM, EDITAR_ITEM, EXCLUIR_ITEM, NOVO_COMODO, RENOMEAR_COMODO, REMOVER_COMODO }

@Composable
fun CasaTela(onAbrirLista: () -> Unit, viewModel: CasaViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val textoFalha = stringResource(R.string.casa_falha_gravacao)
    LaunchedEffect(Unit) {
        viewModel.falhas.collect { avisos.showSnackbar(textoFalha) }
    }

    Box(Modifier.fillMaxSize()) {
        when (val atual = estado) {
            EstadoCasa.Carregando -> CircularProgressIndicator(color = Cores.Acao, modifier = Modifier.align(Alignment.Center))
            EstadoCasa.Erro -> Mensagem(
                titulo = stringResource(R.string.casa_erro_titulo),
                texto = stringResource(R.string.casa_erro_texto),
                acao = stringResource(R.string.tentar_de_novo),
                onAcao = viewModel::tentarDeNovo,
                pose = PoseGato.ERRO,
            )
            is EstadoCasa.Pronta -> ConteudoCasa(atual.tela, viewModel, onAbrirLista)
        }
        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
private fun ConteudoCasa(tela: TelaCasa, viewModel: CasaViewModel, onAbrirLista: () -> Unit) {
    var dialogo by rememberSaveable { mutableStateOf<Dialogo?>(null) }
    var resolvidosAbertos by rememberSaveable { mutableStateOf(false) }
    var naoPrecisoAbertos by rememberSaveable { mutableStateOf(false) }
    val comodo = tela.comodoAberto
    val resumo = tela.resumoAberto
    val cena = tela.cenaAberta
    // O voltar do Android sai do 3D para a lista. Com o painel aberto, ele fecha o painel primeiro.
    BackHandler(enabled = tela.vendo3d && tela.itemAberto == null) { viewModel.sairDo3d() }

    // Compara o progresso de cada cômodo com a leitura anterior para saber quem acabou de chegar a 100%.
    var progressoAnterior by remember { mutableStateOf<Map<String, Progresso>?>(null) }
    var comemorando by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tela.resumos) {
        val agora = tela.resumos.mapValues { it.value.progresso }
        val completaram = Comemoracao.comodosQueCompletaram(progressoAnterior, agora)
        progressoAnterior = agora
        completaram.firstNotNullOfOrNull { id -> tela.comodos.firstOrNull { it.id == id }?.nome }?.let { comemorando = it }
    }

    if (comodo == null || resumo == null) {
        // Casa sem nenhum cômodo (a pessoa removeu todos).
        Mensagem(
            titulo = stringResource(R.string.casa_vazia_titulo),
            texto = stringResource(R.string.casa_vazia_texto),
            acao = stringResource(R.string.casa_novo_comodo),
            onAcao = { dialogo = Dialogo.NOVO_COMODO },
            pose = PoseGato.CAIXA,
        )
    } else if (tela.vendo3d) {
        Casa3d(
            tela = tela,
            onVoltar = viewModel::sairDo3d,
            onIrPara = viewModel::irParaComodo,
            onTocarItem = viewModel::abrirItem,
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "topo") { Box(Modifier.padding(horizontal = Medidas.EspacoTela)) { TopoCasa(tela) } }
            item(key = "carrossel") {
                CarrosselComodos(
                    comodos = tela.comodos,
                    resumos = tela.resumos,
                    aberto = comodo.id,
                    onAbrir = viewModel::abrirComodo,
                    onNovo = { dialogo = Dialogo.NOVO_COMODO },
                )
            }
            item(key = "cabecalho") {
                Box(Modifier.padding(horizontal = Medidas.EspacoTela)) {
                    CabecalhoComodo(
                        comodo = comodo,
                        resumo = resumo,
                        onAdicionarItem = { dialogo = Dialogo.NOVO_ITEM },
                        onRenomear = { dialogo = Dialogo.RENOMEAR_COMODO },
                        onRemover = { dialogo = Dialogo.REMOVER_COMODO },
                    )
                }
            }
            // Só aparece em cômodo com cena; criado pela pessoa não tem.
            if (cena != null) {
                item(key = "ver_3d") {
                    Box(Modifier.padding(horizontal = Medidas.EspacoTela)) {
                        CartaoVerEm3d(comodo.tipo, onClick = viewModel::verEm3d)
                    }
                }
            }
            item(key = "filtros") {
                Box(Modifier.padding(horizontal = Medidas.EspacoTela)) {
                    FiltrosPrioridade(resumo, tela.filtro, viewModel::filtrar)
                }
            }
            if (tela.lista.isEmpty()) {
                item(key = "vazia") {
                    Text(
                        stringResource(if (tela.filtro == null) R.string.casa_lista_vazia else R.string.casa_lista_vazia_filtro),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Cores.TextoSecundario,
                        modifier = Modifier.padding(horizontal = Medidas.EspacoTela, vertical = 12.dp),
                    )
                }
            }
            linhas(tela.lista, viewModel::abrirItem)
            if (tela.resolvidos.isNotEmpty()) {
                item(key = "secao_resolvidos") {
                    Box(Modifier.padding(horizontal = Medidas.EspacoTela)) {
                        CabecalhoSecao(
                            stringResource(R.string.casa_resolvidos, tela.resolvidos.size),
                            resolvidosAbertos,
                        ) { resolvidosAbertos = !resolvidosAbertos }
                    }
                }
                if (resolvidosAbertos) linhas(tela.resolvidos, viewModel::abrirItem)
            }
            if (tela.naoPreciso.isNotEmpty()) {
                item(key = "secao_nao_preciso") {
                    Box(Modifier.padding(horizontal = Medidas.EspacoTela)) {
                        CabecalhoSecao(
                            stringResource(R.string.casa_nao_preciso, tela.naoPreciso.size),
                            naoPrecisoAbertos,
                        ) { naoPrecisoAbertos = !naoPrecisoAbertos }
                    }
                }
                if (naoPrecisoAbertos) linhas(tela.naoPreciso, viewModel::abrirItem)
            }
            item(key = "lista_presentes") {
                EntradaSuave(modifier = Modifier.padding(horizontal = Medidas.EspacoTela).padding(top = 12.dp)) {
                    CartaoListaPresentes(temLista = tela.casa.listaSlug != null, onAbrir = onAbrirLista)
                }
            }
        }
    }

    comemorando?.let { nome ->
        key(nome) {
            ComemoracaoComodo(nome, onFim = { comemorando = null }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
    }

    // Coletado sempre, não só com o painel aberto: o nome já está pronto quando o painel abre.
    val dupla by viewModel.dupla.collectAsStateWithLifecycle()
    val item = tela.itemAberto
    if (item != null && dialogo == null) {
        PainelItem(
            item = item,
            catalogo = tela.catalogoDoItemAberto,
            jaGuardadoCentavos = tela.casa.jaGuardadoCentavos,
            alteradoPor = quemAlterou(item.atualizadoPor, dupla),
            acoes = AcoesPainel(
                onFechar = viewModel::fecharItem,
                onMudarPreco = { viewModel.mudarPreco(item.id, it) },
                onVoltarAEstimativa = { viewModel.voltarAEstimativa(item.id) },
                onMudarValorPago = { viewModel.mudarValorPago(item.id, it) },
                onComprei = { pago, descontar -> viewModel.comprei(item.id, pago, descontar) },
                onJaTenho = { viewModel.jaTenho(item.id) },
                onNaoPreciso = { viewModel.naoPreciso(item.id) },
                onVoltarParaLista = { viewModel.voltarParaLista(item.id) },
                onEditar = { dialogo = Dialogo.EDITAR_ITEM },
                onExcluir = { dialogo = Dialogo.EXCLUIR_ITEM },
            ),
        )
    }

    val fechar = { dialogo = null }
    when (dialogo) {
        Dialogo.NOVO_ITEM -> DialogoItemManual(
            titulo = stringResource(R.string.item_novo_titulo),
            onSalvar = { nome, prioridade, preco -> viewModel.criarItem(nome, prioridade, preco); fechar() },
            onCancelar = fechar,
        )
        Dialogo.EDITAR_ITEM -> if (item != null) {
            DialogoItemManual(
                titulo = stringResource(R.string.item_editar),
                nomeInicial = item.nome,
                prioridadeInicial = item.prioridade,
                precoInicial = item.precoEditadoCentavos,
                onSalvar = { nome, prioridade, preco -> viewModel.editarItem(item.id, nome, prioridade, preco); fechar() },
                onCancelar = fechar,
            )
        } else fechar()
        Dialogo.EXCLUIR_ITEM -> if (item != null) {
            DialogoConfirmar(
                titulo = stringResource(R.string.item_excluir_pergunta, item.nome),
                texto = stringResource(R.string.item_excluir_texto),
                acao = stringResource(R.string.excluir),
                onConfirmar = { viewModel.excluirItem(item.id); fechar() },
                onCancelar = fechar,
            )
        } else fechar()
        Dialogo.NOVO_COMODO -> DialogoNomeComodo(
            titulo = stringResource(R.string.casa_novo_comodo),
            onSalvar = { viewModel.criarComodo(it); fechar() },
            onCancelar = fechar,
        )
        Dialogo.RENOMEAR_COMODO -> if (comodo != null) {
            DialogoNomeComodo(
                titulo = stringResource(R.string.casa_renomear_comodo),
                nomeInicial = comodo.nome,
                onSalvar = { viewModel.renomearComodo(comodo.id, it); fechar() },
                onCancelar = fechar,
            )
        } else fechar()
        Dialogo.REMOVER_COMODO -> if (comodo != null) {
            DialogoConfirmar(
                titulo = stringResource(R.string.comodo_remover_pergunta, comodo.nome),
                texto = textoRemoverComodo(tela.itensDoComodo(comodo.id)),
                acao = stringResource(R.string.remover),
                onConfirmar = { viewModel.removerComodo(comodo.id); fechar() },
                onCancelar = fechar,
            )
        } else fechar()
        null -> Unit
    }
}

private fun LazyListScope.linhas(itens: List<com.ketlinolliveira.meular.dominio.Item>, onAbrir: (String) -> Unit) {
    items(itens, key = { it.id }, contentType = { "item" }) { item ->
        // animateItem: o item resolvido sai da lista devagar e os de baixo sobem no lugar dele.
        Box(Modifier.animateItem().padding(horizontal = Medidas.EspacoTela)) {
            LinhaItem(item, onClick = { onAbrir(item.id) })
        }
    }
}

/** Tela inteira com título, texto e um botão: erro ou estado vazio. */
@Composable
internal fun Mensagem(titulo: String, texto: String, acao: String, onAcao: () -> Unit, pose: PoseGato? = null) {
    // Com o gato e fonte grande pode não caber: rola, mas continua centralizada quando sobra espaço.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .fillMaxWidth()
                .padding(Medidas.EspacoTela),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (pose != null) Mascote(pose, ladoDp = 200.dp)
            Text(titulo, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(texto, style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSecundario, textAlign = TextAlign.Center)
            BotaoPrincipal(acao, onClick = onAcao, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Convite para montar a lista de presentes, ou atalho para ela quando já existe. */
@Composable
private fun CartaoListaPresentes(temLista: Boolean, onAbrir: () -> Unit) {
    Cartao(Modifier.fillMaxWidth(), onClick = onAbrir) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            ImagemGeral("presente", Modifier.size(84.dp), ladoDp = 84.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(if (temLista) R.string.lista_sua_lista else R.string.lista_cha_titulo),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(if (temLista) R.string.lista_sua_lista_texto else R.string.lista_cha_texto_curto),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Cores.TextoSecundario,
                )
                if (!temLista) {
                    // O cartão inteiro é o botão: a pílula só mostra o que o toque faz.
                    Text(
                        stringResource(R.string.lista_cha_botao),
                        style = MaterialTheme.typography.labelLarge,
                        color = Cores.TextoSobreAcao,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .background(Cores.Acao, FormatoPilula)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

/** "Você", o nome da outra pessoa, ou null quando não dá para dizer (planeja sozinha, plano gerado pelo app). */
@Composable
private fun quemAlterou(uid: String?, dupla: Dupla?): String? = when {
    uid == null || dupla == null -> null
    uid == dupla.eu -> stringResource(R.string.juntos_voce)
    uid == dupla.outra -> dupla.nomeOutra ?: stringResource(R.string.juntos_sem_nome)
    else -> stringResource(R.string.juntos_sem_nome)
}
