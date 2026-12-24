package com.ketlinolliveira.meular.dominio

import com.ketlinolliveira.meular.ui.casaDaAna
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DicaGatinhoTest {

    private val faltando = listOf(item("geladeira"))
    private fun feitos(casa: Casa, itens: List<Item>) = DicaGatinho.passos(casa, itens).map { it.feito }

    @Test
    fun `marcar itens fica feito com algum item que ja tenho ou comprei`() {
        val casa = casaDaAna().copy(comQuem = ComQuem.PARCEIRO)
        assertFalse(feitos(casa, faltando)[0])
        assertFalse("não preciso não conta", feitos(casa, listOf(item("a", situacao = Situacao.NAO_PRECISO)))[0])
        assertTrue(feitos(casa, listOf(item("a", situacao = Situacao.JA_TENHO)))[0])
        assertTrue(feitos(casa, listOf(item("a", situacao = Situacao.COMPREI)))[0])
    }

    @Test
    fun `guardar por mes fica feito quando a casa tem o valor`() {
        assertFalse(feitos(casaDaAna(guardarPorMesCentavos = null), faltando)[1])
        assertTrue(feitos(casaDaAna(guardarPorMesCentavos = 90_000), faltando)[1])
    }

    @Test
    fun `convidar fica feito com duas pessoas na casa`() {
        val casa = casaDaAna().copy(comQuem = ComQuem.PARCEIRO)
        assertEquals(3, DicaGatinho.passos(casa, faltando).size)
        assertFalse(feitos(casa, faltando)[2])
        assertTrue(feitos(casa.copy(membros = listOf("ana", "bia")), faltando)[2])
    }

    @Test
    fun `quem mora sozinho tem so dois passos`() {
        val passos = DicaGatinho.passos(casaDaAna(), faltando)
        assertEquals(listOf(PassoDica.MARCAR_ITENS, PassoDica.GUARDAR_POR_MES), passos.map { it.passo })
    }

    @Test
    fun `abre na primeira que falta`() {
        val passos = DicaGatinho.passos(casaDaAna(guardarPorMesCentavos = null).copy(comQuem = ComQuem.AMIGOS), listOf(item("a", situacao = Situacao.JA_TENHO)))
        assertEquals(1, DicaGatinho.primeiraQueFalta(passos))
        assertNull(DicaGatinho.primeiraQueFalta(passos.map { it.copy(feito = true) }))
    }

    @Test
    fun `depois da ultima fala vem a primeira`() {
        assertEquals(1, DicaGatinho.proxima(0, 3))
        assertEquals(0, DicaGatinho.proxima(2, 3))
        assertEquals(0, DicaGatinho.proxima(1, 2))
    }

    @Test
    fun `comeca aberta so com passo faltando e sem ter sido fechada`() {
        val passos = DicaGatinho.passos(casaDaAna(guardarPorMesCentavos = null), faltando)
        assertTrue(DicaGatinho.comecaAberta(passos, fechadaNoAparelho = false))
        assertFalse(DicaGatinho.comecaAberta(passos, fechadaNoAparelho = true))
        assertFalse("tudo feito começa fechada", DicaGatinho.comecaAberta(passos.map { it.copy(feito = true) }, fechadaNoAparelho = false))
    }
}
