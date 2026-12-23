package com.ketlinolliveira.meular.ui.componentes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao

/** Cartão com cantos de 20 dp. Se receber onClick, o cartão inteiro vira área de toque. */
@Composable
fun Cartao(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    espacoInterno: PaddingValues = PaddingValues(20.dp),
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val corpo: @Composable () -> Unit = {
        Column(Modifier.padding(espacoInterno), content = conteudo)
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = FormatoCartao,
            color = Cores.Cartao,
            contentColor = Cores.Texto,
            content = corpo,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = FormatoCartao,
            color = Cores.Cartao,
            contentColor = Cores.Texto,
            content = corpo,
        )
    }
}
