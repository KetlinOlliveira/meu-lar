package com.ketlinolliveira.meular.dominio

import org.junit.Assert.assertEquals
import org.junit.Test

class VoltaComodosTest {

    private val ids = listOf("cozinha", "sala", "quarto")

    @Test
    fun `setas dao a volta nos dois sentidos`() {
        assertEquals("sala", VoltaComodos.vizinho(ids, "cozinha", 1))
        assertEquals("cozinha", VoltaComodos.vizinho(ids, "quarto", 1))
        assertEquals("quarto", VoltaComodos.vizinho(ids, "cozinha", -1))
        assertEquals("sala", VoltaComodos.vizinho(ids, "quarto", -1))
    }

    @Test
    fun `um comodo so fica onde esta`() {
        assertEquals("cozinha", VoltaComodos.vizinho(listOf("cozinha"), "cozinha", 1))
        assertEquals("cozinha", VoltaComodos.vizinho(listOf("cozinha"), "cozinha", -1))
    }

    @Test
    fun `comodo que saiu da lista nao pula`() {
        assertEquals("varanda", VoltaComodos.vizinho(ids, "varanda", 1))
    }
}
