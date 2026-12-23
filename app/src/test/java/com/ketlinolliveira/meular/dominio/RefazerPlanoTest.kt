package com.ketlinolliveira.meular.dominio

import com.ketlinolliveira.meular.dominio.UsoQuarto.DORMIR
import com.ketlinolliveira.meular.dominio.UsoQuarto.VISITAS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class RefazerPlanoTest {

    private fun gerar(imovel: Imovel) = GeradorPlano.gerar(imovel, "BA", catalogoReal)
    private fun refazer(atual: Plano, imovel: Imovel) = RefazerPlano.refazer(atual, imovel, "BA", catalogoReal)

    private fun Plano.idsItens() = itens.map { it.id }
    private fun Plano.semRepetidos() {
        assertEquals("item repetido", itens.size, itens.map { it.id }.toSet().size)
        assertEquals("cômodo repetido", comodos.size, comodos.map { it.id }.toSet().size)
    }

    /** Plano com mexidas da pessoa: comprou, editou preço, disse que não precisa e criou um item. */
    private fun planoUsado(): Plano {
        val base = gerar(imovel())
        val manual = item("quarto_1_manual_ventilador", Prioridade.IMPORTANTE, comodoId = "quarto_1", origem = Origem.MANUAL, estimado = 25_000)
        val itens = base.itens.map {
            when (it.id) {
                "cozinha_geladeira" -> it.copy(
                    situacao = Situacao.COMPREI,
                    valorPagoCentavos = 210_000,
                    descontadoDoGuardadoCentavos = 210_000,
                    resolvidoEm = Instant.parse("2026-11-01T12:00:00Z"),
                    atualizadoPor = "uid1",
                )
                "cozinha_fogao" -> it.copy(precoEditadoCentavos = 77_700)
                "sala_almofadas" -> it.copy(situacao = Situacao.NAO_PRECISO)
                "quarto_1_cama" -> it.copy(situacao = Situacao.JA_TENHO)
                else -> it
            }
        }
        return Plano(base.comodos, itens + manual)
    }

    @Test
    fun `refazer com as mesmas respostas nao muda nada`() {
        val atual = planoUsado()
        val resultado = refazer(atual, imovel())
        assertEquals(atual, resultado.plano)
        assertTrue(resultado.itensAcrescentados.isEmpty())
        assertTrue(resultado.comodosQueSobrariam.isEmpty())
    }

    @Test
    fun `refazer preserva situacao, preco editado, valor pago e itens manuais`() {
        val atual = planoUsado()
        val novo = refazer(atual, imovel(quartos = 2, banheiros = 2, usoQuartos = listOf(DORMIR, VISITAS))).plano
        val porId = novo.itens.associateBy { it.id }

        atual.itens.forEach { antes -> assertEquals(antes, porId.getValue(antes.id)) }
        assertEquals(Situacao.COMPREI, porId.getValue("cozinha_geladeira").situacao)
        assertEquals(210_000L, porId.getValue("cozinha_geladeira").valorPagoCentavos)
        assertEquals(77_700L, porId.getValue("cozinha_fogao").precoEditadoCentavos)
        assertEquals(Situacao.NAO_PRECISO, porId.getValue("sala_almofadas").situacao)
        assertEquals(Origem.MANUAL, porId.getValue("quarto_1_manual_ventilador").origem)
    }

    @Test
    fun `refazer acrescenta o que falta sem perder nem duplicar`() {
        val atual = planoUsado()
        val novoImovel = imovel(quartos = 2, banheiros = 2, usoQuartos = listOf(DORMIR, VISITAS))
        val resultado = refazer(atual, novoImovel)
        val plano = resultado.plano

        plano.semRepetidos()
        assertTrue(plano.idsItens().containsAll(atual.idsItens()))
        // tudo o que o plano novo geraria está lá
        assertTrue(plano.idsItens().containsAll(gerar(novoImovel).idsItens()))
        assertEquals(plano.itens.size, atual.itens.size + resultado.itensAcrescentados.size)
        assertTrue(resultado.itensAcrescentados.all { it.comodoId == "quarto_2" || it.comodoId == "banheiro_2" })

        // nomes passam a ter número
        val nomes = plano.comodos.associate { it.id to it.nome }
        assertEquals("Quarto 1", nomes["quarto_1"])
        assertEquals("Quarto 2", nomes["quarto_2"])
        assertEquals("Banheiro 2", nomes["banheiro_2"])
    }

    @Test
    fun `refazer duas vezes da o mesmo resultado`() {
        val novoImovel = imovel(quartos = 3, banheiros = 2, mobilia = Mobilia.SEMI)
        val uma = refazer(planoUsado(), novoImovel).plano
        val duas = refazer(uma, novoImovel)
        assertEquals(uma, duas.plano)
        assertTrue(duas.itensAcrescentados.isEmpty())
        duas.plano.semRepetidos()
    }

    @Test
    fun `comodos que sobrariam voltam para confirmar e nao sao removidos`() {
        val grande = gerar(imovel(quartos = 3, banheiros = 2))
        val resultado = refazer(grande, imovel(quartos = 1, banheiros = 1, tipo = TipoImovel.KITNET))

        assertEquals(
            listOf("sala", "quarto_2", "quarto_3", "banheiro_2"),
            resultado.comodosQueSobrariam.map { it.id },
        )
        // continuam no plano, com os itens, no fim da lista
        assertEquals(grande.itens.toSet(), resultado.plano.itens.toSet())
        assertEquals(
            listOf("sala", "quarto_2", "quarto_3", "banheiro_2"),
            resultado.plano.comodos.takeLast(4).map { it.id },
        )
        assertEquals(resultado.plano.comodos.indices.toList(), resultado.plano.comodos.map { it.ordem })
    }

    @Test
    fun `remover comodos confirmados leva junto os itens deles`() {
        val grande = gerar(imovel(quartos = 2))
        val plano = RefazerPlano.removerComodos(grande, setOf("quarto_2"))
        assertTrue(plano.comodos.none { it.id == "quarto_2" })
        assertTrue(plano.itens.none { it.comodoId == "quarto_2" })
        assertEquals(grande.itens.count { it.comodoId != "quarto_2" }, plano.itens.size)
    }

    @Test
    fun `mudar a mobilia nao mexe na situacao de item que ja existe`() {
        val atual = planoUsado() // fogão está em FALTA com preço editado
        val resultado = refazer(atual, imovel(mobilia = Mobilia.SEMI))
        val fogao = resultado.plano.itens.first { it.id == "cozinha_fogao" }
        assertEquals(Situacao.FALTA, fogao.situacao)
        assertEquals(77_700L, fogao.precoEditadoCentavos)
        assertTrue(resultado.itensAcrescentados.isEmpty())
    }
}
