package com.ketlinolliveira.meular.ui.catalogo

import androidx.compose.runtime.Composable

/** Versão debug: o catálogo existe e aparece no Perfil. Este arquivo não entra no APK release. */
object CatalogoDebug {
    const val DISPONIVEL = true

    @Composable
    fun Tela(onVoltar: () -> Unit) = CatalogoComponentesTela(onVoltar)
}
