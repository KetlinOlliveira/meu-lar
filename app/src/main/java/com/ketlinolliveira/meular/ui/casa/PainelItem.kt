package com.ketlinolliveira.meular.ui.casa

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.ConfiancaPreco
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.ItemCatalogo
import com.ketlinolliveira.meular.dominio.Origem
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.ui.componentes.Aviso
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.CampoDinheiro
import com.ketlinolliveira.meular.ui.componentes.EtiquetaPrioridade
import com.ketlinolliveira.meular.ui.componentes.ImagemItem
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao
import com.ketlinolliveira.meular.ui.tema.Medidas
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** O que o painel pode pedir à tela. */
internal class AcoesPainel(
    val onFechar: () -> Unit,
    val onMudarPreco: (Long?) -> Unit,
    val onVoltarAEstimativa: () -> Unit,
    val onMudarValorPago: (Long?) -> Unit,
    val onComprei: (valorPago: Long?, descontar: Boolean) -> Unit,
    val onJaTenho: () -> Unit,
    val onNaoPreciso: () -> Unit,
    val onVoltarParaLista: () -> Unit,
    val onEditar: () -> Unit,
    val onExcluir: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PainelItem(
    item: Item,
    catalogo: ItemCatalogo?,
    jaGuardadoCentavos: Long,
    acoes: AcoesPainel,
    /** Quem mexeu por último ("Você" ou o nome). null quando a pessoa planeja sozinha. */
    alteradoPor: String? = null,
) {
    ModalBottomSheet(
        onDismissRequest = acoes.onFechar,
        // Aberto ou fechado, sem meio-termo. A altura fica em metade da tela (veja o Column abaixo).
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = Cores.Cartao,
        contentColor = Cores.Texto,
    ) {
        // Rascunho do valor pago enquanto o item está em falta: só vale ao tocar em Comprei.
        var valorPago by rememberSaveable(item.id) { mutableStateOf(item.valorPagoCentavos) }
        var descontar by rememberSaveable(item.id) { mutableStateOf(true) }
        val manual = item.origem == Origem.MANUAL
        val emFalta = item.situacao == Situacao.FALTA

        Column(
            modifier = Modifier
                // Sobe só até a metade da tela; o resto do painel rola por dentro.
                .fillMaxHeight(FRACAO_DA_TELA)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Medidas.EspacoTela)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ImagemItem(item.catalogoId, Modifier.fillMaxWidth().height(96.dp).clip(FormatoCartao), ladoDp = 400.dp)
            Text(item.nome, style = MaterialTheme.typography.headlineSmall)
            EtiquetaPrioridade(item.prioridade)
            if (alteradoPor != null) {
                Text(
                    stringResource(R.string.painel_alterado_por, alteradoPor),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Cores.TextoSecundario,
                )
            }

            // Preço
            if (!manual) {
                Text(
                    item.precoEstimadoCentavos?.let { stringResource(R.string.item_estimativa, dinheiroCurto(it)) }
                        ?: stringResource(R.string.item_sem_estimativa),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (catalogo != null && item.precoEstimadoCentavos != null) InfoPesquisa(catalogo)
            }
            CampoDinheiro(
                rotulo = stringResource(if (manual) R.string.item_preco else R.string.item_seu_preco),
                valorCentavos = item.precoEditadoCentavos,
                onMudar = acoes.onMudarPreco,
                modifier = Modifier.fillMaxWidth(),
                dica = stringResource(
                    if (!manual && item.precoEstimadoCentavos != null) R.string.item_seu_preco_dica else R.string.item_preco_dica,
                ),
            )
            if (!manual && item.precoEditadoCentavos != null && item.precoEstimadoCentavos != null) {
                TextButton(onClick = acoes.onVoltarAEstimativa) { Text(stringResource(R.string.item_voltar_estimativa)) }
            }

            // Quanto pagou: rascunho em falta, gravado direto depois de comprado.
            if (emFalta || item.situacao == Situacao.COMPREI) {
                CampoDinheiro(
                    rotulo = stringResource(R.string.item_quanto_pagou),
                    valorCentavos = if (emFalta) valorPago else item.valorPagoCentavos,
                    onMudar = { if (emFalta) valorPago = it else acoes.onMudarValorPago(it) },
                    modifier = Modifier.fillMaxWidth(),
                    dica = null,
                )
            }
            val pago = valorPago
            // Aparece deslizando quando a pessoa digita quanto pagou (e há algo guardado).
            AnimatedVisibility(visible = emFalta && pago != null && pago > 0 && jaGuardadoCentavos > 0) {
                LinhaDescontar(
                    ligado = descontar,
                    onMudar = { descontar = it },
                    descontoCentavos = minOf(pago ?: 0L, jaGuardadoCentavos),
                    jaGuardadoCentavos = jaGuardadoCentavos,
                )
            }
            if (item.situacao == Situacao.COMPREI && item.descontadoDoGuardadoCentavos > 0) {
                Aviso(
                    stringResource(R.string.item_descontado, dinheiroCurto(item.descontadoDoGuardadoCentavos)),
                    erro = false,
                )
            }

            // Ações
            if (emFalta) {
                BotaoPrincipal(
                    stringResource(R.string.item_comprei),
                    onClick = { acoes.onComprei(valorPago, descontar) },
                    modifier = Modifier.fillMaxWidth(),
                )
                BotaoSecundario(stringResource(R.string.item_ja_tenho), onClick = acoes.onJaTenho, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = acoes.onNaoPreciso, modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.ToqueMinimo)) {
                    Text(stringResource(R.string.item_nao_preciso))
                }
            } else {
                BotaoPrincipal(
                    stringResource(R.string.item_voltar_lista),
                    onClick = acoes.onVoltarParaLista,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (manual) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = acoes.onEditar, modifier = Modifier.heightIn(min = Medidas.ToqueMinimo)) {
                        Text(stringResource(R.string.item_editar))
                    }
                    TextButton(onClick = acoes.onExcluir, modifier = Modifier.heightIn(min = Medidas.ToqueMinimo)) {
                        Text(stringResource(R.string.item_excluir), color = Cores.Essencial)
                    }
                }
            }
        }
    }
}

/** Faixa pesquisada, fonte e data, em texto secundário. Só mostra o que o catálogo tem. */
@Composable
private fun InfoPesquisa(catalogo: ItemCatalogo) {
    val linhas = buildList {
        val min = catalogo.precoMinCentavos
        val max = catalogo.precoMaxCentavos
        if (min != null && max != null) add(stringResource(R.string.item_faixa, dinheiroCurto(min), dinheiroCurto(max)))
        catalogo.precoFonte?.let { add(stringResource(R.string.item_fonte, it)) }
        catalogo.precoData?.let { add(stringResource(R.string.item_data, dataPesquisa(it))) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        linhas.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario) }
    }
    if (catalogo.precoConfianca == ConfiancaPreco.MEDIA) {
        Aviso(stringResource(R.string.item_confianca_media), erro = false)
    }
}

/** "2026-10-18" vira "18/10/2026". Só o ano fica como está. */
private fun dataPesquisa(texto: String): String =
    runCatching { LocalDate.parse(texto).format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))) }
        .getOrDefault(texto)

@Composable
private fun LinhaDescontar(ligado: Boolean, onMudar: (Boolean) -> Unit, descontoCentavos: Long, jaGuardadoCentavos: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Medidas.ToqueMinimo)
            .toggleable(value = ligado, role = Role.Switch, onValueChange = onMudar),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f).animateContentSize()) {
            Text(stringResource(R.string.item_descontar), style = MaterialTheme.typography.titleSmall)
            if (ligado) {
                Text(
                    stringResource(R.string.item_descontar_valor, dinheiroCurto(descontoCentavos), dinheiroCurto(jaGuardadoCentavos)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Cores.TextoSecundario,
                )
            }
        }
        Switch(
            checked = ligado,
            onCheckedChange = null, // o toque é da linha inteira
            colors = SwitchDefaults.colors(checkedTrackColor = Cores.Acao, checkedThumbColor = Cores.TextoSobreAcao),
        )
    }
}

/** Quanto da tela o painel ocupa. */
private const val FRACAO_DA_TELA = 0.5f
