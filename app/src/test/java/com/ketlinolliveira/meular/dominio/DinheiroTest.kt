package com.ketlinolliveira.meular.dominio

import com.ketlinolliveira.meular.dominio.LeituraDinheiro.Invalido
import com.ketlinolliveira.meular.dominio.LeituraDinheiro.Valor
import com.ketlinolliveira.meular.dominio.LeituraDinheiro.Vazio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DinheiroTest {

    // --- vazio é diferente de zero ---

    @Test
    fun `texto vazio ou so espacos e Vazio`() {
        assertEquals(Vazio, Dinheiro.ler(""))
        assertEquals(Vazio, Dinheiro.ler("   "))
        assertEquals(Vazio, Dinheiro.ler("R$ "))
    }

    @Test
    fun `zero digitado e Valor zero e nao Vazio`() {
        assertEquals(Valor(0), Dinheiro.ler("0"))
        assertEquals(Valor(0), Dinheiro.ler("0,00"))
        assertNotEquals(Vazio, Dinheiro.ler("0"))
    }

    // --- leitura ---

    @Test
    fun `reais inteiros viram centavos`() {
        assertEquals(Valor(90_000), Dinheiro.ler("900"))
        assertEquals(Valor(582_000), Dinheiro.ler("5820"))
    }

    @Test
    fun `virgula decimal com um ou dois digitos`() {
        assertEquals(Valor(90_050), Dinheiro.ler("900,5"))
        assertEquals(Valor(90_055), Dinheiro.ler("900,55"))
        assertEquals(Valor(50), Dinheiro.ler(",50"))
    }

    @Test
    fun `virgula no fim enquanto digita vale o inteiro`() {
        assertEquals(Valor(1_200), Dinheiro.ler("12,"))
    }

    @Test
    fun `formato completo pt-BR com simbolo e milhar`() {
        assertEquals(Valor(123_456), Dinheiro.ler("R$ 1.234,56"))
        assertEquals(Valor(123_456), Dinheiro.ler("R$\u00A01.234,56"))
        assertEquals(Valor(100_000_000), Dinheiro.ler("1.000.000"))
    }

    @Test
    fun `ponto com ate dois digitos e decimal, com tres e milhar`() {
        assertEquals(Valor(1_250), Dinheiro.ler("12.5"))
        assertEquals(Valor(1_299), Dinheiro.ler("12.99"))
        assertEquals(Valor(123_400), Dinheiro.ler("1.234"))
    }

    @Test
    fun `entradas invalidas`() {
        assertEquals(Invalido, Dinheiro.ler("abc"))
        assertEquals(Invalido, Dinheiro.ler(","))
        assertEquals(Invalido, Dinheiro.ler("12,345"))
        assertEquals(Invalido, Dinheiro.ler("1,2,3"))
        assertEquals(Invalido, Dinheiro.ler("12.34.5"))
        assertEquals(Invalido, Dinheiro.ler("-5"))
        assertEquals(Invalido, Dinheiro.ler("1.2345"))
    }

    @Test
    fun `limite de nove digitos nos reais`() {
        assertEquals(Valor(99_999_999_999), Dinheiro.ler("999999999,99"))
        assertEquals(Invalido, Dinheiro.ler("1000000000"))
        assertEquals(Valor(500), Dinheiro.ler("0000000000005"))
    }

    // --- formatação ---

    @Test
    fun `formata com simbolo, milhar e dois decimais`() {
        assertEquals("R$ 0,00", Dinheiro.formatar(0))
        assertEquals("R$ 0,05", Dinheiro.formatar(5))
        assertEquals("R$ 900,00", Dinheiro.formatar(90_000))
        assertEquals("R$ 5.820,00", Dinheiro.formatar(582_000))
        assertEquals("R$ 1.234.567,89", Dinheiro.formatar(123_456_789))
        assertEquals("1.234,56", Dinheiro.formatar(123_456, comSimbolo = false))
        assertEquals("-R$ 10,00", Dinheiro.formatar(-1_000))
    }

    @Test
    fun `texto de edicao sem milhar e sem centavos zerados`() {
        assertEquals("0", Dinheiro.paraEdicao(0))
        assertEquals("900", Dinheiro.paraEdicao(90_000))
        assertEquals("1234,50", Dinheiro.paraEdicao(123_450))
        assertEquals("0,05", Dinheiro.paraEdicao(5))
    }

    @Test
    fun `ida e volta preserva o valor`() {
        listOf(0L, 1L, 99L, 100L, 90_050L, 582_000L, 123_456_789L, 99_999_999_999L).forEach { c ->
            assertEquals(Valor(c), Dinheiro.ler(Dinheiro.paraEdicao(c)))
            assertEquals(Valor(c), Dinheiro.ler(Dinheiro.formatar(c)))
        }
    }
}
