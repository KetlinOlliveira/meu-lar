package com.ketlinolliveira.meular.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanoInicialTest {

    @Test
    fun `itens marcados viram ja tenho e o resto continua em falta`() {
        val plano = PlanoInicial.montar(imovel(), "BA", catalogoReal, setOf("cozinha_fogao", "quarto_1_cama"))
        val jaTenho = plano.itens.filter { it.situacao == Situacao.JA_TENHO }
        assertEquals(setOf("cozinha_fogao", "quarto_1_cama"), jaTenho.map { it.id }.toSet())
        assertTrue(jaTenho.all { it.origem == Origem.CATALOGO })
        assertEquals(plano.itens.size - 2, plano.itens.count { it.situacao == Situacao.FALTA })
    }

    @Test
    fun `marcado que nao existe mais no plano e ignorado`() {
        // A pessoa marcou algo no Quarto 2 e depois voltou para 1 quarto.
        val plano = PlanoInicial.montar(imovel(quartos = 1), "BA", catalogoReal, setOf("quarto_2_cama"))
        assertTrue(plano.itens.none { it.situacao == Situacao.JA_TENHO })
        assertEquals(GeradorPlano.gerar(imovel(quartos = 1), "BA", catalogoReal), plano)
    }

    @Test
    fun `item que vem com o imovel continua com origem imovel`() {
        val plano = PlanoInicial.montar(imovel(mobilia = Mobilia.SEMI), "BA", catalogoReal, setOf("cozinha_fogao"))
        val fogao = plano.itens.first { it.id == "cozinha_fogao" }
        assertEquals(Situacao.JA_TENHO, fogao.situacao)
        assertEquals(Origem.IMOVEL, fogao.origem)
    }

    @Test
    fun `normalizar deixa um uso por quarto com o primeiro para dormir`() {
        val i = imovel(quartos = 3, usoQuartos = listOf(UsoQuarto.ESCRITORIO, UsoQuarto.VISITAS))
        assertEquals(listOf(UsoQuarto.DORMIR, UsoQuarto.VISITAS, UsoQuarto.DORMIR), PlanoInicial.normalizar(i).usoQuartos)
    }

    @Test
    fun `o maior imovel aceito cabe num lote do Firestore`() {
        val maior = imovel(
            quartos = LimitesImovel.QUARTOS_MAX,
            banheiros = LimitesImovel.BANHEIROS_MAX,
            tipo = TipoImovel.CASA,
        )
        val plano = PlanoInicial.montar(maior, "BA", catalogoReal, emptySet())
        // casa + cômodos + itens + casaAtivaId
        val gravacoes = 1 + plano.comodos.size + plano.itens.size + 1
        assertEquals(175, gravacoes)
        assertTrue(gravacoes <= 500)
    }
}
