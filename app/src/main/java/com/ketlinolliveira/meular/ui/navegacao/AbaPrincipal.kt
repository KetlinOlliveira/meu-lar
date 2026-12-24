package com.ketlinolliveira.meular.ui.navegacao

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.perfil.EditarCasaViewModel
import com.ketlinolliveira.meular.ui.perfil.SecaoEdicao

/**
 * Abas da navegação inferior, na ordem em que aparecem.
 * Para criar a aba Tarefas: acrescente TAREFAS aqui (rota, texto, ícone) e o compilador
 * vai apontar o `when` em NavegacaoPrincipal.kt que precisa dizer qual tela ela abre.
 */
enum class AbaPrincipal(
    val rota: String,
    @StringRes val rotulo: Int,
    @DrawableRes val icone: Int,
) {
    INICIO("inicio", R.string.aba_inicio, R.drawable.ic_inicio),
    CASA("casa", R.string.aba_casa, R.drawable.ic_casa),
    COFRINHO("cofrinho", R.string.aba_cofrinho, R.drawable.ic_cofrinho),
    PERFIL("perfil", R.string.aba_perfil, R.drawable.ic_perfil),
}

/** Rotas fora das abas (não mostram a barra inferior). */
object Rotas {
    const val CATALOGO = "catalogo"
    const val LISTA = "lista"
    const val LISTA_EDITAR = "lista/editar"
    const val JUNTOS = "juntos"
    const val EDITAR = "editar/{${EditarCasaViewModel.ARG_SECAO}}"

    fun editar(secao: SecaoEdicao) = "editar/${secao.name}"
}
