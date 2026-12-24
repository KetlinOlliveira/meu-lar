package com.ketlinolliveira.meular.dominio

import java.time.Instant

/**
 * Um valor que a pessoa registrou no Cofrinho. É só uma anotação: o app não movimenta dinheiro.
 * Não muda depois de gravado; para corrigir, apaga e registra de novo.
 */
data class Guardado(
    val id: String,
    /** Quem registrou. Cada pessoa registra e apaga só os próprios valores. */
    val uid: String,
    val valorCentavos: Long,
    /** Hora do relógio do aparelho, para funcionar sem internet. */
    val criadoEm: Instant,
) {
    companion object {
        const val MINIMO_CENTAVOS = 1L

        /** R$ 100.000,00 por registro. */
        const val MAXIMO_CENTAVOS = 10_000_000L
    }
}
