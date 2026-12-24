package com.ketlinolliveira.meular.dominio

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import kotlin.math.pow

/** Taxa Selic publicada pelo Banco Central. 13.65 quer dizer 13,65% ao ano. */
data class TaxaSelic(val porcentagemAoAno: BigDecimal, val data: LocalDate)

/** Quanto o saldo de hoje renderia, sem contar o que ainda vai ser guardado e sem descontar imposto. */
data class Rendimento(val taxa: TaxaSelic, val emUmMesCentavos: Long, val emDozeMesesCentavos: Long)

/** Estimativa de rendimento do Cofrinho. É só uma conta: o app não investe nem movimenta dinheiro. */
object CalculoRendimento {

    private const val MESES_NO_ANO = 12

    /** null quando não há saldo: não existe o que render. */
    fun estimar(saldoCentavos: Long, taxa: TaxaSelic): Rendimento? {
        if (saldoCentavos <= 0) return null
        return Rendimento(
            taxa = taxa,
            emUmMesCentavos = emUmMes(saldoCentavos, taxa.porcentagemAoAno),
            emDozeMesesCentavos = emDozeMeses(saldoCentavos, taxa.porcentagemAoAno),
        )
    }

    /** Saldo × taxa do ano, arredondado para baixo. */
    private fun emDozeMeses(saldoCentavos: Long, taxa: BigDecimal): Long =
        saldoCentavos.toBigDecimal().multiply(taxa).movePointLeft(2).setScale(0, RoundingMode.DOWN).toLong()

    /**
     * Juros compostos: a taxa do mês é a que, repetida 12 vezes, dá a taxa do ano. Por isso não é
     * a taxa do ano dividida por 12, que daria um valor maior.
     */
    private fun emUmMes(saldoCentavos: Long, taxa: BigDecimal): Long {
        val taxaDoMes = (1 + taxa.toDouble() / 100).pow(1.0 / MESES_NO_ANO) - 1
        return (saldoCentavos * taxaDoMes).toLong()
    }
}
