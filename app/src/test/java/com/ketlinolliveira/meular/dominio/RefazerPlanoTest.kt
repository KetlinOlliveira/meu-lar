package com.ketlinolliveira.meular.dominio

import com.ketlinolliveira.meular.dominio.UsoQuarto.DORMIR
import com.ketlinolliveira.meular.dominio.UsoQuarto.VISITAS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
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
        assertFalse(resultado.mudaAlgo)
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
        assertEquals(plano.itens.size, atual.itens.size + resultado.itensNovos.size)
        assertTrue(resultado.itensNovos.all { it.comodoId == "quarto_2" || it.comodoId == "banheiro_2" })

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
        assertTrue(duas.itensNovos.isEmpty())
        duas.plano.semRepetidos()
    }

    @Test
    fun `comodo que sobra vazio sai com os itens e o resumo conta`() {
        val grande = gerar(imovel(quartos = 3, banheiros = 2))
        val resultado = refazer(grande, imovel(quartos = 1, banheiros = 1, tipo = TipoImovel.KITNET))

        assertEquals(listOf("sala", "quarto_2", "quarto_3", "banheiro_2"), resultado.comodosRemovidos.map { it.id })
        assertTrue(resultado.comodosMantidos.isEmpty())
        val idsRemovidos = resultado.comodosRemovidos.map { it.id }.toSet()
        assertTrue(resultado.plano.comodos.none { it.id in idsRemovidos })
        assertTrue(resultado.plano.itens.none { it.comodoId in idsRemovidos })
        assertEquals(grande.itens.count { it.comodoId in idsRemovidos }, resultado.itensRemovidos.size)
        assertEquals(resultado.plano.comodos.indices.toList(), resultado.plano.comodos.map { it.ordem })
    }

    @Test
    fun `comodo que sobra com compra, item manual ou criado pela pessoa fica`() {
        val grande = gerar(imovel(quartos = 3))
        val comCompra = grande.itens.map {
            if (it.id == "quarto_2_cama") it.copy(situacao = Situacao.COMPREI, valorPagoCentavos = 90_000) else it
        }
        val manual = item("q3_manual", comodoId = "quarto_3", origem = Origem.MANUAL)
        val varanda = Comodo("varanda", AcoesComodo.TIPO_PERSONALIZADO, "Varanda", grande.comodos.size)
        val atual = Plano(grande.comodos + varanda, comCompra + manual)

        val resultado = refazer(atual, imovel(quartos = 1))

        assertEquals(listOf("quarto_2", "quarto_3", "varanda"), resultado.comodosMantidos.map { it.id })
        assertTrue(resultado.comodosRemovidos.isEmpty())
        val cama = resultado.plano.itens.first { it.id == "quarto_2_cama" }
        assertEquals("a compra não se perde", Situacao.COMPREI, cama.situacao)
        assertEquals(90_000L, cama.valorPagoCentavos)
        assertTrue(resultado.plano.itens.any { it.id == "q3_manual" })
        assertEquals(
            "ficam no fim, na ordem em que estavam",
            listOf("quarto_2", "quarto_3", "varanda"),
            resultado.plano.comodos.takeLast(3).map { it.id },
        )
    }

    @Test
    fun `nao preciso nao segura o comodo`() {
        val grande = gerar(imovel(quartos = 2))
        val itens = grande.itens.map { if (it.id == "quarto_2_cama") it.copy(situacao = Situacao.NAO_PRECISO) else it }
        val resultado = refazer(Plano(grande.comodos, itens), imovel(quartos = 1))
        assertEquals(listOf("quarto_2"), resultado.comodosRemovidos.map { it.id })
    }

    @Test
    fun `mudar a mobilia atualiza o que vem com o imovel e nao mexe em compra`() {
        val atual = planoUsado() // fogão em FALTA com preço editado, geladeira comprada
        val semi = refazer(atual, imovel(mobilia = Mobilia.SEMI))
        val porId = semi.plano.itens.associateBy { it.id }

        val fogao = porId.getValue("cozinha_fogao")
        assertEquals(Situacao.JA_TENHO, fogao.situacao)
        assertEquals(Origem.IMOVEL, fogao.origem)
        assertEquals("preço da pessoa fica", 77_700L, fogao.precoEditadoCentavos)
        assertTrue(semi.passaramAVirComImovel.any { it.id == "cozinha_fogao" })

        val geladeira = porId.getValue("cozinha_geladeira")
        assertEquals("compra não muda", Situacao.COMPREI, geladeira.situacao)
        assertEquals(Origem.CATALOGO, geladeira.origem)
        assertFalse(semi.passaramAVirComImovel.any { it.id == "cozinha_geladeira" })

        // e voltar para vazio devolve o fogão para a lista
        val vazio = refazer(semi.plano, imovel(mobilia = Mobilia.VAZIO))
        val fogaoDeVolta = vazio.plano.itens.first { it.id == "cozinha_fogao" }
        assertEquals(Situacao.FALTA, fogaoDeVolta.situacao)
        assertEquals(Origem.CATALOGO, fogaoDeVolta.origem)
        assertTrue(vazio.voltaramParaLista.any { it.id == "cozinha_fogao" })
        assertEquals(Situacao.COMPREI, vazio.plano.itens.first { it.id == "cozinha_geladeira" }.situacao)
    }

    @Test
    fun `mudar o estado recalcula so o preco estimado`() {
        val comFator = catalogoReal.copy(
            fatoresUf = catalogoReal.fatoresUf + ("SP" to FatorUf(BigDecimal("1.10"), "fonte de teste")),
        )
        val atual = planoUsado()
        val novos = RefazerPlano.recalcularEstimados(atual.itens, "SP", comFator).associateBy { it.id }

        atual.itens.forEach { antes ->
            val depois = novos.getValue(antes.id)
            assertEquals("só o estimado muda", antes, depois.copy(precoEstimadoCentavos = antes.precoEstimadoCentavos))
        }
        val antesFogao = atual.itens.first { it.id == "cozinha_fogao" }
        assertEquals(
            BigDecimal(antesFogao.precoEstimadoCentavos!!).multiply(BigDecimal("1.10")).setScale(0, RoundingMode.HALF_UP).toLong(),
            novos.getValue("cozinha_fogao").precoEstimadoCentavos,
        )
        assertEquals("manual não muda", 25_000L, novos.getValue("quarto_1_manual_ventilador").precoEstimadoCentavos)
    }

    @Test
    fun `so alterna entre falta e ja tenho`() {
        assertTrue(RefazerPlano.podeAlternar(item("a")))
        assertTrue(RefazerPlano.podeAlternar(item("a", situacao = Situacao.JA_TENHO)))
        assertFalse(RefazerPlano.podeAlternar(item("a", situacao = Situacao.JA_TENHO, origem = Origem.IMOVEL)))
        assertFalse(RefazerPlano.podeAlternar(item("a", situacao = Situacao.COMPREI)))
        assertFalse(RefazerPlano.podeAlternar(item("a", situacao = Situacao.NAO_PRECISO)))
    }
}
