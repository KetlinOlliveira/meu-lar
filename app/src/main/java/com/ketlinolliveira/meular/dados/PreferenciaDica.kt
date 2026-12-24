package com.ketlinolliveira.meular.dados

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Se a pessoa fechou o balão do gatinho no X, por casa. Fica só neste aparelho. */
interface PreferenciaDica {
    fun fechada(casaId: String): Boolean
    fun guardar(casaId: String, fechada: Boolean)
}

/** Gravado no aparelho: fechado no X continua fechado ao reabrir o app, até a pessoa tocar no gato. */
@Singleton
class PreferenciaDicaAparelho @Inject constructor(@ApplicationContext contexto: Context) : PreferenciaDica {
    private val preferencias = contexto.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE)

    override fun fechada(casaId: String): Boolean = preferencias.getBoolean(chave(casaId), false)

    override fun guardar(casaId: String, fechada: Boolean) {
        preferencias.edit { putBoolean(chave(casaId), fechada) }
    }

    private fun chave(casaId: String) = "fechada_$casaId"

    private companion object {
        const val ARQUIVO = "dica_gatinho"
    }
}
