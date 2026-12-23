package com.ketlinolliveira.meular.ui.casa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.AcoesComodo
import com.ketlinolliveira.meular.dominio.AcoesItem
import com.ketlinolliveira.meular.dominio.Prioridade
import com.ketlinolliveira.meular.ui.componentes.CampoDinheiro
import com.ketlinolliveira.meular.ui.componentes.CampoTexto
import com.ketlinolliveira.meular.ui.componentes.SeletorSegmentado
import com.ketlinolliveira.meular.ui.componentes.aparencia
import com.ketlinolliveira.meular.ui.tema.Cores

/** Criar ou editar item manual: nome, prioridade e preço opcional. */
@Composable
internal fun DialogoItemManual(
    titulo: String,
    nomeInicial: String = "",
    prioridadeInicial: Prioridade = Prioridade.IMPORTANTE,
    precoInicial: Long? = null,
    onSalvar: (nome: String, prioridade: Prioridade, preco: Long?) -> Unit,
    onCancelar: () -> Unit,
) {
    var nome by rememberSaveable { mutableStateOf(nomeInicial) }
    var prioridade by rememberSaveable { mutableStateOf(prioridadeInicial) }
    var preco by rememberSaveable { mutableStateOf(precoInicial) }
    val valido = nome.isNotBlank() && nome.trim().length <= AcoesItem.NOME_MAXIMO

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                CampoTexto(
                    rotulo = stringResource(R.string.item_nome),
                    valor = nome,
                    onMudar = { nome = it },
                    maiusculas = KeyboardCapitalization.Sentences,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.item_prioridade), style = MaterialTheme.typography.titleSmall)
                SeletorSegmentado(
                    opcoes = Prioridade.entries,
                    selecionada = prioridade,
                    rotulo = { stringResource(it.rotulo()) },
                    onSelecionar = { prioridade = it },
                    modifier = Modifier.fillMaxWidth(),
                    icone = { it.aparencia.icone },
                    corIcone = { it.aparencia.cor },
                )
                CampoDinheiro(
                    rotulo = stringResource(R.string.item_preco_opcional),
                    valorCentavos = preco,
                    onMudar = { preco = it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSalvar(nome, prioridade, preco) }, enabled = valido) { Text(stringResource(R.string.salvar)) }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
        containerColor = Cores.Cartao,
    )
}

/** Nome de um cômodo novo, ou o novo nome de um que já existe. */
@Composable
internal fun DialogoNomeComodo(
    titulo: String,
    nomeInicial: String = "",
    onSalvar: (String) -> Unit,
    onCancelar: () -> Unit,
) {
    var nome by rememberSaveable { mutableStateOf(nomeInicial) }
    val valido = nome.isNotBlank() && nome.trim().length <= AcoesComodo.NOME_MAXIMO
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = {
            CampoTexto(
                rotulo = stringResource(R.string.comodo_nome),
                valor = nome,
                onMudar = { nome = it },
                maiusculas = KeyboardCapitalization.Sentences,
                acaoTeclado = ImeAction.Done,
                onAcaoTeclado = { if (valido) onSalvar(nome) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onSalvar(nome) }, enabled = valido) { Text(stringResource(R.string.salvar)) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
        containerColor = Cores.Cartao,
    )
}

/** Confirma uma ação que não tem volta. */
@Composable
internal fun DialogoConfirmar(
    titulo: String,
    texto: String,
    acao: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = { TextButton(onClick = onConfirmar) { Text(acao, color = Cores.Essencial) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
        containerColor = Cores.Cartao,
    )
}

@Composable
internal fun textoRemoverComodo(itens: Int): String =
    if (itens == 0) stringResource(R.string.comodo_remover_vazio)
    else pluralStringResource(R.plurals.comodo_remover_texto, itens, itens)

private fun Prioridade.rotulo(): Int = when (this) {
    Prioridade.ESSENCIAL -> R.string.prioridade_essencial
    Prioridade.IMPORTANTE -> R.string.prioridade_importante
    Prioridade.PODE_ESPERAR -> R.string.prioridade_pode_esperar
}
