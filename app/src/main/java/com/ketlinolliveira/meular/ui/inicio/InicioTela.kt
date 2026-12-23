package com.ketlinolliveira.meular.ui.inicio

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.TelaProvisoria

@Composable
fun InicioTela() {
    TelaProvisoria(
        titulo = stringResource(R.string.inicio_titulo),
        texto = stringResource(R.string.inicio_provisorio),
    )
}
