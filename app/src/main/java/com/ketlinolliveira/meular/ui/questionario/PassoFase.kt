package com.ketlinolliveira.meular.ui.questionario

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.Fase
import com.ketlinolliveira.meular.ui.componentes.OpcaoSelecionavel

/** Passo 1. Sem estado próprio: o Perfil usa o mesmo componente para editar a fase. */
@Composable
fun PassoFase(
    fase: Fase?,
    onFase: (Fase) -> Unit,
    modifier: Modifier = Modifier,
) {
    ConteudoPasso(titulo = stringResource(R.string.fase_titulo), modifier = modifier) {
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Fase.entries.forEach { opcao ->
                OpcaoSelecionavel(
                    titulo = stringResource(opcao.titulo()),
                    descricao = stringResource(opcao.descricao()),
                    selecionada = opcao == fase,
                    onClick = { onFase(opcao) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@StringRes
internal fun Fase.titulo(): Int = when (this) {
    Fase.SONHANDO -> R.string.fase_sonhando
    Fase.VOU_ME_MUDAR -> R.string.fase_vou_me_mudar
    Fase.COMPREI_NA_PLANTA -> R.string.fase_comprei_na_planta
    Fase.JA_MORO -> R.string.fase_ja_moro
}

@StringRes
private fun Fase.descricao(): Int = when (this) {
    Fase.SONHANDO -> R.string.fase_sonhando_descricao
    Fase.VOU_ME_MUDAR -> R.string.fase_vou_me_mudar_descricao
    Fase.COMPREI_NA_PLANTA -> R.string.fase_comprei_na_planta_descricao
    Fase.JA_MORO -> R.string.fase_ja_moro_descricao
}
