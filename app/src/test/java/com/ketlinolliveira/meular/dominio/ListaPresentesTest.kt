package com.ketlinolliveira.meular.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListaPresentesTest {

    @Test
    fun `slug tem 12 caracteres do alfabeto sem letras parecidas`() {
        val slugs = List(500) { RegrasLista.novoSlug() }
        slugs.forEach { assertTrue(it, Regex("[a-z0-9]{12}").matches(it)) }
        slugs.forEach { slug -> assertFalse(slug, slug.any { it in "lo01" }) }
        assertEquals("500 sorteios, nenhum repetido", 500, slugs.toSet().size)
    }

    @Test
    fun `a copia leva o preco vigente e a imagem resolvida`() {
        val geladeira = item("geladeira", estimado = 250_000, editado = 199_900)
        val copia = RegrasLista.copiar(geladeira) { it == "item_geladeira" }
        assertEquals(ItemLista("geladeira", "geladeira", "item_geladeira", 199_900, reservado = false), copia)
    }

    @Test
    fun `sem imagem propria ou item manual usa geral_caixa`() {
        assertEquals("geral_caixa", RegrasLista.icone(item("panela")) { false })
        assertEquals("geral_caixa", RegrasLista.icone(item("vaso", origem = Origem.MANUAL)) { true })
    }

    @Test
    fun `sem preco a copia fica sem preco, nunca zero`() {
        assertNull(RegrasLista.copiar(item("tapete")) { false }.precoCentavos)
    }

    @Test
    fun `so itens em falta entram`() {
        assertTrue(RegrasLista.podeEntrar(item("a")))
        Situacao.entries.filter { it != Situacao.FALTA }.forEach { s ->
            assertFalse(s.name, RegrasLista.podeEntrar(item("a", situacao = s)))
        }
    }

    @Test
    fun `sai da lista o item que saiu de falta e ninguem reservou`() {
        val lista = listOf(
            ItemLista("comprado", "comprado", "geral_caixa", null, reservado = false),
            ItemLista("recebido", "recebido", "geral_caixa", null, reservado = true),
            ItemLista("falta", "falta", "geral_caixa", null, reservado = false),
            ItemLista("sumiu", "sumiu", "geral_caixa", null, reservado = false),
        )
        val casa = listOf(
            item("comprado", situacao = Situacao.COMPREI),
            item("recebido", situacao = Situacao.JA_TENHO),
            item("falta"),
        )
        // "sumiu" não aparece na casa: pode ser só o cache incompleto, então fica.
        assertEquals(listOf("comprado"), RegrasLista.itensParaRetirar(lista, casa))
    }

    @Test
    fun `titulo e mensagem respeitam os limites das regras`() {
        assertEquals("Chá da Ana", RegrasLista.titulo("  Chá da Ana  "))
        assertNull(RegrasLista.titulo("   "))
        assertNull(RegrasLista.titulo("a".repeat(61)))
        assertEquals("", RegrasLista.mensagem(""))
        assertNull(RegrasLista.mensagem("a".repeat(281)))
    }
}
