package com.ketlinolliveira.meular.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class AcoesItemTest {

    private val agora = Instant.parse("2026-12-23T15:00:00Z")
    private val fogao = item("cozinha_fogao", estimado = 87_000)

    @Test
    fun `comprei sem descontar so marca e guarda o valor pago`() {
        val m = AcoesItem.comprei(fogao, 80_000, descontar = false, jaGuardadoCentavos = 100_000, agora = agora, uid = "ana")
        assertEquals(Situacao.COMPREI, m.item.situacao)
        assertEquals(80_000L, m.item.valorPagoCentavos)
        assertEquals(agora, m.item.resolvidoEm)
        assertEquals("ana", m.item.atualizadoPor)
        assertEquals(0L, m.item.descontadoDoGuardadoCentavos)
        assertEquals(0L, m.descontoCentavos)
    }

    @Test
    fun `descontar tira o valor pago do guardado e anota no item`() {
        val m = AcoesItem.comprei(fogao, 80_000, descontar = true, jaGuardadoCentavos = 100_000, agora = agora, uid = "ana")
        assertEquals(80_000L, m.descontoCentavos)
        assertEquals(80_000L, m.item.descontadoDoGuardadoCentavos)
    }

    @Test
    fun `desconta no maximo o que ha guardado`() {
        val m = AcoesItem.comprei(fogao, 80_000, descontar = true, jaGuardadoCentavos = 30_000, agora = agora, uid = "ana")
        assertEquals(30_000L, m.descontoCentavos)
        assertEquals(30_000L, m.item.descontadoDoGuardadoCentavos)
    }

    @Test
    fun `sem valor pago ou sem nada guardado nao desconta nada`() {
        assertEquals(0L, AcoesItem.comprei(fogao, null, true, 100_000, agora, "ana").descontoCentavos)
        assertEquals(0L, AcoesItem.comprei(fogao, 80_000, true, 0, agora, "ana").descontoCentavos)
    }

    @Test
    fun `voltar para a lista devolve o que foi descontado`() {
        val comprado = AcoesItem.comprei(fogao, 80_000, true, 100_000, agora, "ana").item
        val m = AcoesItem.voltarParaLista(comprado, "bia")
        assertEquals(Situacao.FALTA, m.item.situacao)
        assertNull(m.item.resolvidoEm)
        assertEquals(0L, m.item.descontadoDoGuardadoCentavos)
        assertEquals(-80_000L, m.descontoCentavos)
        assertEquals("bia", m.item.atualizadoPor)
    }

    @Test
    fun `marcar e desfazer deixa o guardado como estava`() {
        val guardado = 50_000L
        val compra = AcoesItem.comprei(fogao, 80_000, true, guardado, agora, "ana")
        val desfeito = AcoesItem.voltarParaLista(compra.item, "ana")
        assertEquals(guardado, guardado - compra.descontoCentavos - desfeito.descontoCentavos)
    }

    @Test
    fun `ja tenho e nao preciso tambem desfazem`() {
        val jaTenho = AcoesItem.jaTenho(fogao, agora, "ana").item
        assertEquals(Situacao.JA_TENHO, jaTenho.situacao)
        assertEquals(Situacao.FALTA, AcoesItem.voltarParaLista(jaTenho, "ana").item.situacao)

        val naoPreciso = AcoesItem.naoPreciso(fogao, "ana").item
        assertEquals(Situacao.NAO_PRECISO, naoPreciso.situacao)
        assertNull("não preciso não é resolvido", naoPreciso.resolvidoEm)
        assertEquals(0L, AcoesItem.voltarParaLista(naoPreciso, "ana").descontoCentavos)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `nao marca de novo um item ja resolvido`() {
        val comprado = AcoesItem.comprei(fogao, 80_000, true, 100_000, agora, "ana").item
        AcoesItem.jaTenho(comprado, agora, "ana")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `nao volta para a lista o que ja esta na lista`() {
        AcoesItem.voltarParaLista(fogao, "ana")
    }

    @Test
    fun `mudar preco e voltar a estimativa mudam o preco vigente`() {
        val editado = AcoesItem.mudarPreco(fogao, 65_000, "ana").item
        assertEquals(65_000L, editado.precoVigenteCentavos)
        val voltou = AcoesItem.mudarPreco(editado, null, "ana").item
        assertEquals(87_000L, voltou.precoVigenteCentavos)
    }

    @Test
    fun `mudar o valor pago depois nao mexe no que foi descontado`() {
        val comprado = AcoesItem.comprei(fogao, 80_000, true, 100_000, agora, "ana").item
        val corrigido = AcoesItem.mudarValorPago(comprado, 75_000, "ana")
        assertEquals(75_000L, corrigido.item.valorPagoCentavos)
        assertEquals(80_000L, corrigido.item.descontadoDoGuardadoCentavos)
        assertEquals(0L, corrigido.descontoCentavos)
    }

    @Test
    fun `item manual nasce em falta, sem estimativa e depois dos itens do comodo`() {
        val itens = listOf(item("a", ordem = 3, comodoId = "sala"), item("b", ordem = 7, comodoId = "sala"))
        val novo = AcoesItem.novoItemManual("m1", "sala", "  Ventilador de teto ", Prioridade.IMPORTANTE, 25_000, itens, "ana")
        assertEquals("Ventilador de teto", novo.nome)
        assertEquals(Origem.MANUAL, novo.origem)
        assertNull(novo.catalogoId)
        assertNull(novo.precoEstimadoCentavos)
        assertEquals(25_000L, novo.precoVigenteCentavos)
        assertEquals(8, novo.ordem)
        assertEquals(Situacao.FALTA, novo.situacao)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `item manual sem nome e recusado`() {
        AcoesItem.novoItemManual("m1", "sala", "   ", Prioridade.IMPORTANTE, null, emptyList(), "ana")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `item do catalogo nao e editado como manual`() {
        AcoesItem.editarItemManual(fogao, "Outro nome", Prioridade.ESSENCIAL, null, "ana")
    }

    @Test
    fun `comodo novo vai para o fim e e personalizado`() {
        val comodos = listOf(Comodo("cozinha", "cozinha", "Cozinha", 0), Comodo("sala", "sala", "Sala", 4))
        val novo = AcoesComodo.novo("c1", " Varanda ", comodos)
        assertEquals("Varanda", novo.nome)
        assertEquals(5, novo.ordem)
        assertEquals(AcoesComodo.TIPO_PERSONALIZADO, novo.tipo)
        assertEquals("Área gourmet", AcoesComodo.renomear(novo, "Área gourmet").nome)
    }
}
