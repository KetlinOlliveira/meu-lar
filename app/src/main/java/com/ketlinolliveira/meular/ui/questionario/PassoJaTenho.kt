package com.ketlinolliveira.meular.ui.questionario

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.Origem
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.ImagemItem
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas

/**
 * Passo 4: o que a pessoa já tem. Item marcado = JA_TENHO.
 * O que vem com o imóvel aparece marcado e travado: muda pelo tipo de mobília, no passo 3.
 */
@Composable
fun PassoJaTenho(
    comodos: List<Comodo>,
    itens: List<Item>,
    comodoAberto: String?,
    onAbrirComodo: (String) -> Unit,
    onAlternarItem: (String) -> Unit,
    onMarcarTodos: (comodoId: String, marcar: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    /** Ao refazer o plano, compra e "não preciso" também ficam travados. */
    podeAlternar: (Item) -> Boolean = { it.origem != Origem.IMOVEL },
) {
    val itensDoComodo = itens.filter { it.comodoId == comodoAberto }
    val marcaveis = itensDoComodo.filter(podeAlternar)
    val todosMarcados = marcaveis.isNotEmpty() && marcaveis.all { it.situacao == Situacao.JA_TENHO }
    val nomeAberto = comodos.firstOrNull { it.id == comodoAberto }?.nome.orEmpty()

    // Uma grade só para tudo: título, carrossel e itens rolam juntos, o que ajuda com fonte grande.
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = Medidas.EspacoTela, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "titulo") {
            TituloPasso(stringResource(R.string.ja_tenho_titulo), stringResource(R.string.ja_tenho_subtitulo))
        }
        item(span = { GridItemSpan(maxLineSpan) }, key = "carrossel") {
            CarrosselComodos(
                comodos = comodos,
                aberto = comodoAberto,
                marcadosNo = { id -> itens.count { it.comodoId == id && (it.situacao == Situacao.JA_TENHO || it.situacao == Situacao.COMPREI) } },
                onAbrir = onAbrirComodo,
            )
        }
        if (comodoAberto != null) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "cabecalho_$comodoAberto") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        nomeAberto,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    if (marcaveis.isNotEmpty()) {
                        BotaoSecundario(
                            texto = stringResource(
                                if (todosMarcados) R.string.ja_tenho_desmarcar_todos else R.string.ja_tenho_marcar_todos,
                            ),
                            onClick = { onMarcarTodos(comodoAberto, !todosMarcados) },
                        )
                    }
                }
            }
        }
        items(itensDoComodo, key = { it.id }) { item ->
            CartaoItem(item, alternavel = podeAlternar(item), onAlternar = { onAlternarItem(item.id) })
        }
    }
}

@Composable
private fun CarrosselComodos(
    comodos: List<Comodo>,
    aberto: String?,
    marcadosNo: (String) -> Int,
    onAbrir: (String) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(comodos, key = { it.id }) { comodo ->
            val selecionado = comodo.id == aberto
            val marcados = marcadosNo(comodo.id)
            val descricao = pluralStringResource(R.plurals.ja_tenho_comodo_descricao, marcados, comodo.nome, marcados)
            Surface(
                modifier = Modifier
                    .heightIn(min = Medidas.ToqueMinimo)
                    .selectable(selected = selecionado, role = Role.Tab, onClick = { onAbrir(comodo.id) })
                    .clearAndSetSemantics {
                        contentDescription = descricao
                        selected = selecionado
                        role = Role.Tab
                    },
                shape = FormatoPilula,
                color = if (selecionado) Cores.Acao else Cores.Cartao,
                contentColor = if (selecionado) Cores.TextoSobreAcao else Cores.Texto,
                border = BorderStroke(1.dp, if (selecionado) Cores.Acao else Cores.Contorno),
            ) {
                Row(
                    modifier = Modifier.padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(comodo.nome, style = MaterialTheme.typography.labelLarge)
                    // Contagem do cômodo numa bolinha
                    Surface(
                        shape = CircleShape,
                        color = if (selecionado) Cores.TextoSobreAcao else Cores.Fundo,
                        contentColor = if (selecionado) Cores.Acao else Cores.Apoio,
                    ) {
                        Text(
                            marcados.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartaoItem(item: Item, alternavel: Boolean, onAlternar: () -> Unit) {
    val marcado = item.situacao == Situacao.JA_TENHO || item.situacao == Situacao.COMPREI
    val doImovel = item.origem == Origem.IMOVEL && item.situacao == Situacao.JA_TENHO
    val observacao = when {
        doImovel -> R.string.ja_tenho_vem_com_imovel
        item.situacao == Situacao.COMPREI -> R.string.ja_tenho_comprado
        item.situacao == Situacao.NAO_PRECISO -> R.string.ja_tenho_nao_preciso
        else -> null
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FormatoCartao)
            .toggleable(value = marcado, enabled = alternavel, role = Role.Checkbox, onValueChange = { onAlternar() }),
        shape = FormatoCartao,
        color = Cores.Cartao,
        contentColor = Cores.Texto,
        border = BorderStroke(if (marcado) 2.dp else 1.dp, if (marcado) Cores.Acao else Cores.Contorno),
    ) {
        Column {
            Box {
                ImagemItem(item.catalogoId, Modifier.fillMaxWidth().height(104.dp).padding(top = 6.dp))
                if (marcado) {
                    Surface(
                        shape = CircleShape,
                        color = Cores.Acao,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_check),
                            contentDescription = null, // o estado vem do toggleable
                            tint = Cores.TextoSobreAcao,
                            modifier = Modifier.padding(4.dp),
                        )
                    }
                }
            }
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.nome, style = MaterialTheme.typography.titleSmall)
                if (observacao != null) {
                    Text(
                        stringResource(observacao),
                        style = MaterialTheme.typography.bodySmall,
                        color = Cores.Apoio,
                    )
                }
            }
        }
    }
}
