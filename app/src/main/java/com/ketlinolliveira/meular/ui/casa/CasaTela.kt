package com.ketlinolliveira.meular.ui.casa

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.TelaProvisoria

@Composable
fun CasaTela() {
    TelaProvisoria(
        titulo = stringResource(R.string.casa_titulo),
        texto = stringResource(R.string.casa_provisorio),
    )
}
