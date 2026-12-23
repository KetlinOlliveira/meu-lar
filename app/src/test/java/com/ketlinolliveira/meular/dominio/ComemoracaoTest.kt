package com.ketlinolliveira.meular.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComemoracaoTest {

    @Test
    fun `completo exige todos os validos resolvidos`() {
        assertTrue(Comemoracao.completo(Progresso(resolvidos = 5, validos = 5)))
        assertFalse(Comemoracao.completo(Progresso(resolvidos = 199, validos = 200))) // arredondaria para 100%
        assertFalse(Comemoracao.completo(Progresso(resolvidos = 0, validos = 0)))
    }

    @Test
    fun `comemora o comodo que passou a estar completo`() {
        val antes = mapOf("cozinha" to Progresso(3, 4), "sala" to Progresso(1, 2))
        val depois = mapOf("cozinha" to Progresso(4, 4), "sala" to Progresso(1, 2))
        assertEquals(setOf("cozinha"), Comemoracao.comodosQueCompletaram(antes, depois))
    }

    @Test
    fun `primeira leitura nao comemora nada`() {
        assertEquals(emptySet<String>(), Comemoracao.comodosQueCompletaram(null, mapOf("cozinha" to Progresso(4, 4))))
    }

    @Test
    fun `comodo que ja estava completo nao comemora de novo`() {
        val completo = mapOf("cozinha" to Progresso(4, 4))
        assertEquals(emptySet<String>(), Comemoracao.comodosQueCompletaram(completo, completo))
    }

    @Test
    fun `marcar nao preciso no ultimo item que faltava tambem completa`() {
        val antes = mapOf("banheiro" to Progresso(2, 3))
        val depois = mapOf("banheiro" to Progresso(2, 2))
        assertEquals(setOf("banheiro"), Comemoracao.comodosQueCompletaram(antes, depois))
    }

    @Test
    fun `comodo novo nao comemora`() {
        assertEquals(emptySet<String>(), Comemoracao.comodosQueCompletaram(emptyMap(), mapOf("varanda" to Progresso(1, 1))))
    }
}
