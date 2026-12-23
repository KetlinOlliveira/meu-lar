package com.ketlinolliveira.meular.ui.perfil

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.TelaProvisoria

/** onAbrirCatalogo chega null na versão release, e o botão não aparece. */
@Composable
fun PerfilTela(onAbrirCatalogo: (() -> Unit)?) {
    TelaProvisoria(
        titulo = stringResource(R.string.perfil_titulo),
        texto = stringResource(R.string.perfil_provisorio),
    ) {
        if (onAbrirCatalogo != null) {
            BotaoSecundario(
                texto = stringResource(R.string.catalogo_abrir),
                onClick = onAbrirCatalogo,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
