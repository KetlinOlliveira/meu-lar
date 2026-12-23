package com.ketlinolliveira.meular.dominio

import com.ketlinolliveira.meular.dominio.UsoQuarto.CRIANCA
import com.ketlinolliveira.meular.dominio.UsoQuarto.DORMIR
import com.ketlinolliveira.meular.dominio.UsoQuarto.ESCRITORIO
import com.ketlinolliveira.meular.dominio.UsoQuarto.VISITAS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeradorPlanoTest {

    private fun gerar(imovel: Imovel) = GeradorPlano.gerar(imovel, "BA", catalogoReal)

    @Test
    fun `imovel basico tem cozinha, sala, um quarto, um banheiro e area de servico`() {
        val plano = gerar(imovel())
        assertEquals(
            listOf("cozinha", "sala", "quarto_1", "banheiro_1", "area_servico"),
            plano.comodos.map { it.id },
        )
        assertEquals(listOf("Cozinha", "Sala", "Quarto", "Banheiro"), plano.comodos.take(4).map { it.nome })
        assertEquals(listOf(0, 1, 2, 3, 4), plano.comodos.map { it.ordem })
    }

    @Test
    fun `um comodo por quarto e por banheiro, numerados quando ha mais de um`() {
        val plano = gerar(imovel(quartos = 3, banheiros = 2, usoQuartos = listOf(DORMIR, VISITAS, CRIANCA)))
        val quartos = plano.comodos.filter { it.tipo == TipoComodo.QUARTO }
        val banheiros = plano.comodos.filter { it.tipo == TipoComodo.BANHEIRO }
        assertEquals(listOf("Quarto 1", "Quarto 2", "Quarto 3"), quartos.map { it.nome })
        assertEquals(listOf("quarto_1", "quarto_2", "quarto_3"), quartos.map { it.id })
        assertEquals(listOf("Banheiro 1", "Banheiro 2"), banheiros.map { it.nome })
        // cada quarto tem a sua cópia dos itens de quarto
        val itensDeQuarto = catalogoReal.itensDo(TipoComodo.QUARTO).size
        quartos.forEach { q -> assertEquals(itensDeQuarto, plano.itens.count { it.comodoId == q.id }) }
    }

    @Test
    fun `quarto 1 e sempre dormir, mesmo marcado como escritorio`() {
        val i = imovel(quartos = 2, usoQuartos = listOf(ESCRITORIO, ESCRITORIO))
        assertEquals(listOf(DORMIR, ESCRITORIO), GeradorPlano.usosDosQuartos(i))
        val plano = gerar(i)
        assertEquals(listOf("quarto_1"), plano.comodos.filter { it.tipo == TipoComodo.QUARTO }.map { it.id })
        assertEquals(listOf("escritorio_1"), plano.comodos.filter { it.tipo == TipoComodo.ESCRITORIO }.map { it.id })
    }

    @Test
    fun `quarto sem uso informado vira dormir`() {
        assertEquals(listOf(DORMIR, DORMIR, DORMIR), GeradorPlano.usosDosQuartos(imovel(quartos = 3)))
    }

    @Test
    fun `quartos de escritorio viram comodos de escritorio`() {
        val plano = gerar(imovel(quartos = 3, usoQuartos = listOf(DORMIR, ESCRITORIO, ESCRITORIO)))
        assertEquals(listOf("Quarto"), plano.comodos.filter { it.tipo == TipoComodo.QUARTO }.map { it.nome })
        assertEquals(
            listOf("Escritório 1", "Escritório 2"),
            plano.comodos.filter { it.tipo == TipoComodo.ESCRITORIO }.map { it.nome },
        )
    }

    @Test
    fun `kitnet nao tem sala`() {
        val plano = gerar(imovel(tipo = TipoImovel.KITNET))
        assertTrue(plano.comodos.none { it.tipo == TipoComodo.SALA })
        assertTrue(plano.itens.none { it.comodoId == "sala" })
    }

    @Test
    fun `imovel sem banheiro nao tem comodo de banheiro`() {
        assertTrue(gerar(imovel(banheiros = 0)).comodos.none { it.tipo == TipoComodo.BANHEIRO })
    }

    @Test
    fun `vazio comeca com tudo em falta vindo do catalogo`() {
        val plano = gerar(imovel())
        assertTrue(plano.itens.all { it.situacao == Situacao.FALTA && it.origem == Origem.CATALOGO })
    }

    @Test
    fun `semi mobiliado traz como ja tenho os itens marcados no catalogo`() {
        val plano = gerar(imovel(banheiros = 2, mobilia = Mobilia.SEMI))
        val doImovel = plano.itens.filter { it.origem == Origem.IMOVEL }
        assertEquals(
            setOf("cozinha_fogao", "cozinha_geladeira", "banheiro_1_chuveiro", "banheiro_2_chuveiro"),
            doImovel.map { it.id }.toSet(),
        )
        assertTrue(doImovel.all { it.situacao == Situacao.JA_TENHO })
        assertTrue(plano.itens.filter { it.origem != Origem.IMOVEL }.all { it.situacao == Situacao.FALTA })
    }

    @Test
    fun `mobiliado traz como ja tenho os itens marcados em vemNoMobiliado`() {
        val plano = gerar(imovel(mobilia = Mobilia.MOBILIADO))
        val esperados = plano.itens.filter { item ->
            catalogoReal.itens.first { it.id == item.catalogoId }.vemNoMobiliado
        }
        val doImovel = plano.itens.filter { it.origem == Origem.IMOVEL }
        assertEquals(esperados, doImovel)
        assertTrue(doImovel.size > 3)
        assertTrue(doImovel.all { it.situacao == Situacao.JA_TENHO })
    }

    @Test
    fun `id do item e comodo mais catalogo e nao se repete`() {
        val plano = gerar(imovel(quartos = 4, banheiros = 3, usoQuartos = listOf(DORMIR, DORMIR, ESCRITORIO, VISITAS)))
        plano.itens.forEach { assertEquals("${it.comodoId}_${it.catalogoId}", it.id) }
        assertEquals(plano.itens.size, plano.itens.map { it.id }.toSet().size)
        assertEquals(plano.comodos.size, plano.comodos.map { it.id }.toSet().size)
    }

    @Test
    fun `preco estimado e o base do catalogo e nulo continua nulo`() {
        val plano = gerar(imovel())
        plano.itens.forEach { item ->
            val doCatalogo = catalogoReal.itens.first { it.id == item.catalogoId }
            // todos os fatores estão em 1,00 sem fonte
            assertEquals(doCatalogo.precoBaseCentavos, item.precoEstimadoCentavos)
            assertNull(item.precoEditadoCentavos)
            assertNull(item.valorPagoCentavos)
        }
        assertTrue(plano.itens.any { it.precoEstimadoCentavos == null })
        assertTrue(catalogoReal.ehEstimativaNacional("BA"))
    }

    @Test(expected = IllegalStateException::class)
    fun `comodo do catalogo sem regra falha em vez de sumir`() {
        val comNovo = catalogoReal.copy(comodos = catalogoReal.comodos + ComodoCatalogo("varanda", "Varanda", "sempre"))
        GeradorPlano.gerar(imovel(), "BA", comNovo)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `imovel sem quarto e rejeitado`() {
        gerar(imovel(quartos = 0))
    }
}
