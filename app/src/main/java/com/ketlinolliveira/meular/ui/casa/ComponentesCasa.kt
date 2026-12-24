package com.ketlinolliveira.meular.ui.casa

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Dinheiro
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.Prioridade
import com.ketlinolliveira.meular.dominio.ResumoComodo
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.Total
import com.ketlinolliveira.meular.dominio.precoVigenteCentavos
import com.ketlinolliveira.meular.ui.componentes.EtiquetaPrioridade
import com.ketlinolliveira.meular.ui.componentes.ImagemComodo
import com.ketlinolliveira.meular.ui.componentes.ImagemItem
import com.ketlinolliveira.meular.ui.componentes.Movimento
import com.ketlinolliveira.meular.ui.componentes.PilulaSelecionavel
import com.ketlinolliveira.meular.ui.componentes.aparencia
import com.ketlinolliveira.meular.ui.componentes.valorAnimado
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas

/** "R$ 80" quando não há centavos, "R$ 89,90" quando há. */
internal fun dinheiroCurto(centavos: Long): String = Dinheiro.formatar(centavos).removeSuffix(",00")

/** "faltam R$ 5.820 do essencial · 2 de 16" e, se houver, quantos ficaram sem preço. */
@Composable
internal fun TopoCasa(tela: TelaCasa) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.casa_titulo),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            val porcentagem = tela.progresso.porcentagem
            val textoFinal = if (porcentagem != null) stringResource(R.string.casa_montada, porcentagem)
            else stringResource(R.string.casa_montada_sem_essenciais)
            val exibida = valorAnimado(porcentagem ?: 0)
            Surface(
                shape = FormatoPilula,
                color = Cores.Apoio,
                contentColor = Cores.Fundo,
                modifier = Modifier.clearAndSetSemantics { contentDescription = textoFinal },
            ) {
                Text(
                    if (porcentagem != null) stringResource(R.string.casa_montada, exibida) else textoFinal,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
        val faltaFinal = stringResource(
            R.string.casa_falta_essencial,
            dinheiroCurto(tela.faltaEssencial.centavos),
            tela.progresso.resolvidos,
            tela.progresso.validos,
        )
        Text(
            stringResource(
                R.string.casa_falta_essencial,
                dinheiroCurto(valorAnimado(tela.faltaEssencial.centavos)),
                tela.progresso.resolvidos,
                tela.progresso.validos,
            ),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.semantics { contentDescription = faltaFinal },
        )
        LinhaSemPreco(tela.faltaEssencial, comEstimativa = tela.estimativaNacional)
    }
}

/** Quantos itens ficaram de fora da soma por não ter preço, e o aviso de estimativa nacional. */
@Composable
internal fun LinhaSemPreco(total: Total, comEstimativa: Boolean) {
    val partes = buildList {
        if (total.semPreco > 0) add(pluralStringResource(R.plurals.casa_sem_preco, total.semPreco, total.semPreco))
        if (comEstimativa) add(stringResource(R.string.casa_estimativa_nacional))
    }
    if (partes.isNotEmpty()) {
        Text(partes.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
    }
}

@Composable
internal fun CarrosselComodos(
    comodos: List<Comodo>,
    resumos: Map<String, ResumoComodo>,
    aberto: String?,
    onAbrir: (String) -> Unit,
    onNovo: () -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        contentPadding = PaddingValues(horizontal = Medidas.EspacoTela),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(comodos, key = { it.id }) { comodo ->
            val progresso = resumos[comodo.id]?.progresso
            val selecionado = comodo.id == aberto
            val resolvidos = progresso?.resolvidos ?: 0
            val validos = progresso?.validos ?: 0
            val descricao = stringResource(R.string.casa_comodo_contagem_descricao, comodo.nome, resolvidos, validos)
            Surface(
                modifier = Modifier
                    .width(124.dp)
                    .clip(FormatoCartao)
                    .selectable(selected = selecionado, role = Role.Tab, onClick = { onAbrir(comodo.id) })
                    .clearAndSetSemantics {
                        contentDescription = descricao
                        selected = selecionado
                        role = Role.Tab
                    },
                shape = FormatoCartao,
                color = Cores.Cartao,
                border = BorderStroke(if (selecionado) 2.dp else 1.dp, if (selecionado) Cores.Acao else Cores.Contorno),
            ) {
                Column {
                    ImagemComodo(comodo.tipo, Modifier.fillMaxWidth().height(88.dp).padding(top = 6.dp))
                    Column(Modifier.padding(10.dp)) {
                        Text(comodo.nome, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                        Text(
                            stringResource(R.string.casa_comodo_contagem, resolvidos, validos),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selecionado) Cores.Acao else Cores.TextoSecundario,
                        )
                    }
                }
            }
        }
        item(key = "novo") {
            Surface(
                onClick = onNovo,
                modifier = Modifier.width(124.dp).heightIn(min = 120.dp),
                shape = FormatoCartao,
                color = Cores.Fundo,
                contentColor = Cores.Apoio,
                border = BorderStroke(1.dp, Cores.Contorno),
            ) {
                Column(
                    Modifier.padding(10.dp).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_mais), contentDescription = null)
                    Text(stringResource(R.string.casa_novo_comodo), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** Nome do cômodo, "1 de 32 · faltam R$ 900" e as ações do cômodo. */
@Composable
internal fun CabecalhoComodo(
    comodo: Comodo,
    resumo: ResumoComodo,
    onAdicionarItem: () -> Unit,
    onRenomear: () -> Unit,
    onRemover: () -> Unit,
    /** null quando o cômodo não tem cena 3D (foi criado pela pessoa). */
    onVerCena: (() -> Unit)? = null,
) {
    var menuAberto by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                comodo.nome,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            IconButton(onClick = onAdicionarItem) {
                Icon(painterResource(R.drawable.ic_mais), contentDescription = stringResource(R.string.casa_adicionar_item), tint = Cores.Apoio)
            }
            Box {
                IconButton(onClick = { menuAberto = true }) {
                    Icon(painterResource(R.drawable.ic_opcoes), contentDescription = stringResource(R.string.casa_opcoes_comodo))
                }
                DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.casa_renomear_comodo)) },
                        onClick = { menuAberto = false; onRenomear() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.casa_remover_comodo), color = Cores.Essencial) },
                        onClick = { menuAberto = false; onRemover() },
                    )
                }
            }
        }
        val progresso = stringResource(R.string.casa_comodo_progresso, resumo.progresso.resolvidos, resumo.progresso.validos)
        val faltaAnimada = valorAnimado(resumo.falta.centavos)
        val falta = if (resumo.emFalta == 0) stringResource(R.string.casa_comodo_nada_falta)
        else stringResource(R.string.casa_comodo_falta, dinheiroCurto(resumo.falta.centavos))
        val faltaExibida = if (resumo.emFalta == 0) falta
        else stringResource(R.string.casa_comodo_falta, dinheiroCurto(faltaAnimada))
        Text(
            "$progresso · $faltaExibida",
            style = MaterialTheme.typography.bodyLarge,
            color = Cores.TextoSecundario,
            modifier = Modifier.semantics { contentDescription = "$progresso · $falta" },
        )
        LinhaSemPreco(resumo.falta, comEstimativa = false)
        if (onVerCena != null) {
            BotaoSecundario(stringResource(R.string.cena_ver), onClick = onVerCena, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FiltrosPrioridade(resumo: ResumoComodo, filtro: Prioridade?, onFiltrar: (Prioridade?) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PilulaSelecionavel(stringResource(R.string.casa_filtro_todos, resumo.emFalta), filtro == null, { onFiltrar(null) })
        Prioridade.entries.forEach { p ->
            val quantidade = resumo.emFaltaPorPrioridade[p] ?: 0
            val texto = when (p) {
                Prioridade.ESSENCIAL -> stringResource(R.string.casa_filtro_essenciais, quantidade)
                Prioridade.IMPORTANTE -> stringResource(R.string.casa_filtro_importantes, quantidade)
                Prioridade.PODE_ESPERAR -> stringResource(R.string.casa_filtro_pode_esperar, quantidade)
            }
            PilulaSelecionavel(texto, filtro == p, { onFiltrar(p) }, icone = p.aparencia.icone, corIcone = p.aparencia.cor)
        }
    }
}

/** Uma linha da lista: imagem, nome, prioridade e preço (ou a situação, se já resolvido). */
@Composable
internal fun LinhaItem(item: Item, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.ToqueMinimo),
        shape = FormatoCartao,
        color = Cores.Cartao,
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ImagemItem(item.catalogoId, Modifier.size(56.dp), ladoDp = 56.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.nome, style = MaterialTheme.typography.titleSmall)
                EtiquetaPrioridade(item.prioridade)
            }
            Text(
                textoPrecoOuSituacao(item),
                style = MaterialTheme.typography.bodyMedium,
                color = if (item.situacao == Situacao.FALTA && item.precoVigenteCentavos != null) Cores.Texto else Cores.TextoSecundario,
            )
        }
    }
}

@Composable
private fun textoPrecoOuSituacao(item: Item): String = when (item.situacao) {
    Situacao.FALTA -> item.precoVigenteCentavos?.let { stringResource(R.string.casa_cerca_de, dinheiroCurto(it)) }
        ?: stringResource(R.string.casa_sem_preco_item)
    Situacao.COMPREI -> item.valorPagoCentavos?.let { stringResource(R.string.casa_situacao_comprei_valor, dinheiroCurto(it)) }
        ?: stringResource(R.string.casa_situacao_comprei)
    Situacao.JA_TENHO -> stringResource(R.string.casa_situacao_ja_tenho)
    Situacao.NAO_PRECISO -> stringResource(R.string.casa_situacao_nao_preciso)
}

/** Cabeçalho de seção que abre e fecha. */
@Composable
internal fun CabecalhoSecao(titulo: String, aberta: Boolean, onAlternar: () -> Unit) {
    val acao = stringResource(if (aberta) R.string.casa_secao_esconder else R.string.casa_secao_mostrar)
    val giro by animateFloatAsState(if (aberta) 180f else 0f, tween(Movimento.CURTO), label = "seta")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Medidas.ToqueMinimo)
            .clip(FormatoPilula)
            .clickable(onClickLabel = acao, onClick = onAlternar)
            .semantics { heading() }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(titulo, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Icon(
            painterResource(R.drawable.ic_seta_baixo),
            contentDescription = null,
            tint = Cores.TextoSecundario,
            modifier = Modifier.rotate(giro),
        )
    }
}
