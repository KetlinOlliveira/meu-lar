package com.ketlinolliveira.meular.dados

/** Guarda em memória o que o aparelho guardaria. Dois ViewModels com a mesma instância = reabrir o app. */
class PreferenciaDicaFalsa : PreferenciaDica {
    private val fechadas = mutableSetOf<String>()

    override fun fechada(casaId: String): Boolean = casaId in fechadas

    override fun guardar(casaId: String, fechada: Boolean) {
        if (fechada) fechadas += casaId else fechadas -= casaId
    }
}
