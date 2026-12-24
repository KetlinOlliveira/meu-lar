package com.ketlinolliveira.meular.dados

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** O código do convite que chegou pelo link ou foi digitado no Perfil e ainda não foi respondido. */
interface ConvitePendente {
    val codigo: StateFlow<String?>
    fun guardar(codigo: String)
    fun esquecer()
}

/**
 * Fica gravado no aparelho: quem ainda precisa entrar ou criar a conta (e até sair do app para
 * ver o e-mail de recuperação) encontra o convite esperando quando voltar.
 */
@Singleton
class ConvitePendenteAparelho @Inject constructor(@ApplicationContext contexto: Context) : ConvitePendente {
    private val preferencias = contexto.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE)
    private val atual = MutableStateFlow(preferencias.getString(CHAVE, null))

    override val codigo: StateFlow<String?> = atual.asStateFlow()

    override fun guardar(codigo: String) {
        preferencias.edit { putString(CHAVE, codigo) }
        atual.value = codigo
    }

    override fun esquecer() {
        preferencias.edit { remove(CHAVE) }
        atual.value = null
    }

    private companion object {
        const val ARQUIVO = "convite"
        const val CHAVE = "codigo"
    }
}
