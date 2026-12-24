package com.ketlinolliveira.meular.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class RendimentoTest {

    private fun taxa(valor: String) = TaxaSelic(BigDecimal(valor), LocalDate.of(2026, 12, 23))

    @Test
    fun `em 12 meses rende a taxa do ano`() {
        // R$ 1.000,00 a 12% ao ano = R$ 120,00
        assertEquals(12_000L, CalculoRendimento.estimar(100_000, taxa("12"))!!.emDozeMesesCentavos)
    }

    @Test
    fun `em 1 mes usa juros compostos e nao a taxa dividida por 12`() {
        // 1,12 elevado a 1/12 = 1,0094888. R$ 1.000,00 rendem R$ 9,48, e não R$ 10,00.
        assertEquals(948L, CalculoRendimento.estimar(100_000, taxa("12"))!!.emUmMesCentavos)
    }

    @Test
    fun `arredonda para baixo`() {
        // R$ 0,99 a 13,65% = 13,51 centavos
        assertEquals(13L, CalculoRendimento.estimar(99, taxa("13.65"))!!.emDozeMesesCentavos)
    }

    @Test
    fun `sem saldo nao ha rendimento`() {
        assertNull(CalculoRendimento.estimar(0, taxa("12")))
        assertNull(CalculoRendimento.estimar(-5_000, taxa("12")))
    }

    @Test
    fun `saldo muito grande nao estoura`() {
        val rendimento = CalculoRendimento.estimar(99_999_999_999, taxa("13.65"))!!
        assertEquals(13_649_999_999L, rendimento.emDozeMesesCentavos)
        assertTrue(rendimento.emUmMesCentavos in 1 until rendimento.emDozeMesesCentavos / 12)
    }
}
