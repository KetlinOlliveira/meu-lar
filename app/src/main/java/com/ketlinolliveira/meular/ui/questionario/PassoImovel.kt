package com.ketlinolliveira.meular.ui.questionario

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.LimitesImovel
import com.ketlinolliveira.meular.dominio.Mobilia
import com.ketlinolliveira.meular.dominio.Pretende
import com.ketlinolliveira.meular.dominio.TipoImovel
import com.ketlinolliveira.meular.dominio.Uf
import com.ketlinolliveira.meular.dominio.UsoQuarto
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.ContadorMaisMenos
import com.ketlinolliveira.meular.ui.componentes.OpcaoSelecionavel
import com.ketlinolliveira.meular.ui.componentes.SeletorSegmentado
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas

/** Passo 3: como é o imóvel. */
@Composable
fun PassoImovel(
    pretende: Pretende?,
    onPretende: (Pretende) -> Unit,
    tipo: TipoImovel?,
    onTipo: (TipoImovel) -> Unit,
    mobilia: Mobilia?,
    onMobilia: (Mobilia) -> Unit,
    quartos: Int,
    onQuartos: (Int) -> Unit,
    banheiros: Int,
    onBanheiros: (Int) -> Unit,
    usoQuartos: List<UsoQuarto>,
    onUsoQuarto: (indice: Int, uso: UsoQuarto) -> Unit,
    uf: Uf?,
    /** null esconde a pergunta do estado (o Perfil edita o estado à parte). */
    onUf: ((Uf) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    ConteudoPasso(titulo = stringResource(R.string.imovel_titulo), modifier = modifier) {
        RotuloGrupo(stringResource(R.string.imovel_pretende))
        SeletorSegmentado(
            opcoes = Pretende.entries,
            selecionada = pretende,
            rotulo = { stringResource(it.rotulo()) },
            onSelecionar = onPretende,
            modifier = Modifier.fillMaxWidth(),
        )

        RotuloGrupo(stringResource(R.string.imovel_tipo))
        SeletorSegmentado(
            opcoes = TipoImovel.entries,
            selecionada = tipo,
            rotulo = { stringResource(it.rotulo()) },
            onSelecionar = onTipo,
            modifier = Modifier.fillMaxWidth(),
        )

        RotuloGrupo(stringResource(R.string.imovel_mobilia))
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Mobilia.entries.forEach { opcao ->
                OpcaoSelecionavel(
                    titulo = stringResource(opcao.rotulo()),
                    descricao = stringResource(opcao.descricao()),
                    selecionada = opcao == mobilia,
                    onClick = { onMobilia(opcao) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Cartao(modifier = Modifier.fillMaxWidth()) {
            ContadorMaisMenos(
                rotulo = stringResource(R.string.imovel_quartos),
                valor = quartos,
                onMudar = onQuartos,
                minimo = LimitesImovel.QUARTOS_MIN,
                maximo = LimitesImovel.QUARTOS_MAX,
            )
            Spacer(Modifier.height(12.dp))
            ContadorMaisMenos(
                rotulo = stringResource(R.string.imovel_banheiros),
                valor = banheiros,
                onMudar = onBanheiros,
                minimo = LimitesImovel.BANHEIROS_MIN,
                maximo = LimitesImovel.BANHEIROS_MAX,
            )
        }

        if (quartos > 1) {
            RotuloGrupo(stringResource(R.string.imovel_uso_titulo))
            Text(
                stringResource(R.string.imovel_uso_quarto1),
                style = MaterialTheme.typography.bodyMedium,
                color = Cores.TextoSecundario,
            )
            for (indice in 1 until quartos) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.imovel_quarto_n, indice + 1), style = MaterialTheme.typography.bodyLarge)
                    SeletorSegmentado(
                        opcoes = UsoQuarto.entries,
                        selecionada = usoQuartos.getOrNull(indice),
                        rotulo = { stringResource(it.rotulo()) },
                        onSelecionar = { onUsoQuarto(indice, it) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (onUf != null) {
            RotuloGrupo(stringResource(R.string.imovel_uf))
            CampoUf(uf, onUf)
        }
    }
}

@Composable
private fun CampoUf(uf: Uf?, onUf: (Uf) -> Unit) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    Cartao(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (uf != null) {
                Text(stringResource(R.string.imovel_uf_nome, uf.nome, uf.name), style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.imovel_uf_dica), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
            BotaoSecundario(
                texto = stringResource(if (uf == null) R.string.imovel_uf_escolher else R.string.imovel_uf_trocar),
                onClick = { aberto = true },
            )
        }
    }

    if (aberto) {
        DialogoUf(uf = uf, onEscolher = { onUf(it); aberto = false }, onFechar = { aberto = false })
    }
}

/** Lista dos 27 estados. aviso aparece em cima da lista (ex.: os preços ainda não variam por estado). */
@Composable
internal fun DialogoUf(uf: Uf?, onEscolher: (Uf) -> Unit, onFechar: () -> Unit, aviso: String? = null) {
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(stringResource(R.string.imovel_uf)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (aviso != null) {
                    Text(aviso, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
                }
                LazyColumn(Modifier.selectableGroup()) {
                    items(Uf.entries, key = { it.name }) { opcao ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Medidas.ToqueMinimo)
                                .selectable(
                                    selected = opcao == uf,
                                    role = Role.RadioButton,
                                    onClick = { onEscolher(opcao) },
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = opcao == uf,
                                onClick = null, // o toque é da linha inteira
                                colors = RadioButtonDefaults.colors(selectedColor = Cores.Acao),
                            )
                            Text(
                                stringResource(R.string.imovel_uf_nome, opcao.nome, opcao.name),
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onFechar) { Text(stringResource(R.string.cancelar)) }
        },
        containerColor = Cores.Cartao,
    )
}

@StringRes
internal fun Pretende.rotulo(): Int = if (this == Pretende.ALUGAR) R.string.pretende_alugar else R.string.pretende_comprar

@StringRes
internal fun TipoImovel.rotulo(): Int = when (this) {
    TipoImovel.APARTAMENTO -> R.string.tipo_apartamento
    TipoImovel.CASA -> R.string.tipo_casa
    TipoImovel.KITNET -> R.string.tipo_kitnet
    TipoImovel.REPUBLICA -> R.string.tipo_republica
}

@StringRes
internal fun Mobilia.rotulo(): Int = when (this) {
    Mobilia.VAZIO -> R.string.mobilia_vazio
    Mobilia.SEMI -> R.string.mobilia_semi
    Mobilia.MOBILIADO -> R.string.mobilia_mobiliado
}

@StringRes
private fun Mobilia.descricao(): Int = when (this) {
    Mobilia.VAZIO -> R.string.mobilia_vazio_descricao
    Mobilia.SEMI -> R.string.mobilia_semi_descricao
    Mobilia.MOBILIADO -> R.string.mobilia_mobiliado_descricao
}

@StringRes
internal fun UsoQuarto.rotulo(): Int = when (this) {
    UsoQuarto.DORMIR -> R.string.uso_dormir
    UsoQuarto.VISITAS -> R.string.uso_visitas
    UsoQuarto.CRIANCA -> R.string.uso_crianca
    UsoQuarto.ESCRITORIO -> R.string.uso_escritorio
}
