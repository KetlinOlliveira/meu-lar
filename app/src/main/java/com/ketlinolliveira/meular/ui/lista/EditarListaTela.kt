package com.ketlinolliveira.meular.ui.lista

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.PoseGato
import com.ketlinolliveira.meular.dominio.ChavePix
import com.ketlinolliveira.meular.dominio.Dinheiro
import com.ketlinolliveira.meular.dominio.RegrasLista
import com.ketlinolliveira.meular.dominio.TipoChavePix
import com.ketlinolliveira.meular.dominio.precoVigenteCentavos
import com.ketlinolliveira.meular.ui.casa.Mensagem
import com.ketlinolliveira.meular.ui.componentes.Aviso
import com.ketlinolliveira.meular.ui.componentes.BarraTopo
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.CampoTexto
import com.ketlinolliveira.meular.ui.componentes.EtiquetaPrioridade
import com.ketlinolliveira.meular.ui.componentes.PilulaSelecionavel
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas

@Composable
fun EditarListaTela(onFechar: () -> Unit, viewModel: EditarListaViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val textoFalha = stringResource(R.string.lista_falha_gravacao)
    LaunchedEffect(Unit) {
        viewModel.falhas.collect { avisos.showSnackbar(textoFalha) }
    }
    LaunchedEffect(estado) {
        if (estado == EstadoEditarLista.Concluida) onFechar()
    }

    val criando = (estado as? EstadoEditarLista.Pronto)?.form?.criando ?: true
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
        Column(Modifier.fillMaxSize()) {
            BarraTopo(stringResource(if (criando) R.string.lista_criar else R.string.lista_editar), onFechar)
            when (val atual = estado) {
                EstadoEditarLista.Carregando, EstadoEditarLista.Concluida ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Cores.Acao) }
                EstadoEditarLista.Erro -> Mensagem(
                    titulo = stringResource(R.string.lista_erro_titulo),
                    texto = stringResource(R.string.lista_erro_texto),
                    acao = stringResource(R.string.tentar_de_novo),
                    onAcao = viewModel::tentarDeNovo,
                    pose = PoseGato.ERRO,
                )
                is EstadoEditarLista.Pronto -> Formulario(atual.form, viewModel)
            }
        }
        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
private fun Formulario(form: FormLista, viewModel: EditarListaViewModel) {
    val c = form.campos
    val erros = form.mostrarErros
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Medidas.EspacoTela, end = Medidas.EspacoTela, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "textos") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoTexto(
                    rotulo = stringResource(R.string.lista_campo_titulo),
                    valor = c.titulo,
                    onMudar = viewModel::mudarTitulo,
                    erro = if (erros && form.erroTitulo) stringResource(R.string.lista_erro_campo_titulo, RegrasLista.TITULO_MAXIMO) else null,
                    dica = stringResource(R.string.lista_dica_titulo, c.titulo.trim().length, RegrasLista.TITULO_MAXIMO),
                    maiusculas = KeyboardCapitalization.Sentences,
                    modifier = Modifier.fillMaxWidth(),
                )
                CampoTexto(
                    rotulo = stringResource(R.string.lista_campo_mensagem),
                    valor = c.mensagem,
                    onMudar = viewModel::mudarMensagem,
                    erro = if (form.erroMensagem) stringResource(R.string.lista_erro_campo_mensagem, RegrasLista.MENSAGEM_MAXIMA) else null,
                    dica = stringResource(R.string.lista_dica_mensagem, c.mensagem.trim().length, RegrasLista.MENSAGEM_MAXIMA),
                    maiusculas = KeyboardCapitalization.Sentences,
                    acaoTeclado = ImeAction.Default,
                    multiplasLinhas = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "pix") { SecaoPix(form, viewModel) }

        item(key = "itens_titulo") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 12.dp)) {
                Text(
                    stringResource(R.string.lista_itens_titulo, form.escolhidos),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.lista_itens_explica), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { viewModel.escolherTodos(true) }, modifier = Modifier.heightIn(min = Medidas.ToqueMinimo)) {
                        Text(stringResource(R.string.lista_marcar_todos), color = Cores.Apoio)
                    }
                    TextButton(onClick = { viewModel.escolherTodos(false) }, modifier = Modifier.heightIn(min = Medidas.ToqueMinimo)) {
                        Text(stringResource(R.string.lista_desmarcar_todos), color = Cores.Apoio)
                    }
                }
            }
        }
        if (form.grupos.isEmpty()) {
            item(key = "itens_vazio") {
                Text(stringResource(R.string.lista_itens_vazio), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
            }
        }
        form.grupos.forEach { grupo ->
            item(key = "g_" + grupo.comodo.id) {
                Text(grupo.comodo.nome, style = MaterialTheme.typography.titleSmall, color = Cores.TextoSecundario, modifier = Modifier.padding(top = 8.dp))
            }
            items(grupo.itens, key = { "o_" + it.item.id }) { opcao -> LinhaOpcao(opcao) { viewModel.alternarItem(opcao.item.id) } }
        }

        item(key = "salvar") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 16.dp)) {
                if (erros && form.erroVazia) Aviso(stringResource(R.string.lista_erro_vazia))
                if (erros && !form.valido && !form.erroVazia) Aviso(stringResource(R.string.lista_erro_revise))
                BotaoPrincipal(
                    stringResource(if (form.criando) R.string.lista_criar else R.string.salvar),
                    onClick = viewModel::salvar,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecaoPix(form: FormLista, viewModel: EditarListaViewModel) {
    val c = form.campos
    val erros = form.mostrarErros
    Cartao(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Medidas.ToqueMinimo)
                .toggleable(value = c.pixLigado, role = Role.Switch, onValueChange = viewModel::ligarPix),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.lista_pix_titulo), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.lista_pix_explica), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
            }
            Switch(
                checked = c.pixLigado,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = Cores.Acao, checkedThumbColor = Cores.TextoSobreAcao),
            )
        }
        if (c.pixLigado) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 12.dp)) {
                Text(stringResource(R.string.lista_pix_tipo), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TipoChavePix.entries.forEach { tipo ->
                        PilulaSelecionavel(
                            texto = stringResource(tipo.rotulo()),
                            selecionada = tipo == c.tipoChave,
                            onClick = { viewModel.mudarTipoChave(tipo) },
                        )
                    }
                }
                CampoTexto(
                    rotulo = stringResource(R.string.lista_pix_chave),
                    valor = c.chave,
                    onMudar = viewModel::mudarChave,
                    erro = if (erros && form.erroChave) stringResource(R.string.lista_erro_chave) else null,
                    dica = stringResource(c.tipoChave.dica()),
                    tipoTeclado = when (c.tipoChave) {
                        TipoChavePix.CPF_CNPJ -> KeyboardType.Text
                        TipoChavePix.CELULAR -> KeyboardType.Phone
                        TipoChavePix.EMAIL -> KeyboardType.Email
                        TipoChavePix.ALEATORIA -> KeyboardType.Ascii
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                CampoTexto(
                    rotulo = stringResource(R.string.lista_pix_nome),
                    valor = c.nomePix,
                    onMudar = viewModel::mudarNomePix,
                    erro = if (erros && form.erroNomePix) stringResource(R.string.lista_erro_nome_pix, ChavePix.NOME_MAXIMO) else null,
                    dica = stringResource(R.string.lista_dica_nome_pix, ChavePix.semAcentos(c.nomePix).length, ChavePix.NOME_MAXIMO),
                    maiusculas = KeyboardCapitalization.Words,
                    modifier = Modifier.fillMaxWidth(),
                )
                CampoTexto(
                    rotulo = stringResource(R.string.lista_pix_cidade),
                    valor = c.cidadePix,
                    onMudar = viewModel::mudarCidadePix,
                    erro = if (erros && form.erroCidadePix) stringResource(R.string.lista_erro_cidade_pix, ChavePix.CIDADE_MAXIMA) else null,
                    dica = stringResource(R.string.lista_dica_cidade_pix, ChavePix.semAcentos(c.cidadePix).length, ChavePix.CIDADE_MAXIMA),
                    maiusculas = KeyboardCapitalization.Words,
                    acaoTeclado = ImeAction.Done,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.lista_pix_publico), style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario)
            }
        }
    }
}

@Composable
private fun LinhaOpcao(opcao: OpcaoItem, onAlternar: () -> Unit) {
    val item = opcao.item
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Medidas.ToqueMinimo)
            .toggleable(value = opcao.escolhido, enabled = !opcao.reservado, role = Role.Checkbox, onValueChange = { onAlternar() }),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(
            checked = opcao.escolhido,
            onCheckedChange = null,
            enabled = !opcao.reservado,
            colors = CheckboxDefaults.colors(checkedColor = Cores.Acao, checkmarkColor = Cores.TextoSobreAcao),
        )
        Column(Modifier.weight(1f).padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.nome, style = MaterialTheme.typography.bodyLarge)
            val preco = item.precoVigenteCentavos
            Text(
                when {
                    opcao.reservado -> stringResource(R.string.lista_opcao_reservada)
                    preco != null -> Dinheiro.formatar(preco)
                    else -> stringResource(R.string.casa_sem_preco_item)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (opcao.reservado) Cores.Acao else Cores.TextoSecundario,
            )
        }
        EtiquetaPrioridade(item.prioridade)
    }
}

private fun TipoChavePix.rotulo(): Int = when (this) {
    TipoChavePix.CPF_CNPJ -> R.string.pix_tipo_cpf
    TipoChavePix.CELULAR -> R.string.pix_tipo_celular
    TipoChavePix.EMAIL -> R.string.pix_tipo_email
    TipoChavePix.ALEATORIA -> R.string.pix_tipo_aleatoria
}

private fun TipoChavePix.dica(): Int = when (this) {
    TipoChavePix.CPF_CNPJ -> R.string.pix_dica_cpf
    TipoChavePix.CELULAR -> R.string.pix_dica_celular
    TipoChavePix.EMAIL -> R.string.pix_dica_email
    TipoChavePix.ALEATORIA -> R.string.pix_dica_aleatoria
}
