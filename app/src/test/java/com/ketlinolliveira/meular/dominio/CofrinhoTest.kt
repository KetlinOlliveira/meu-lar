package com.ketlinolliveira.meular.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class CofrinhoTest {

    private val hoje = LocalDate.of(2026, 12, 20)
    private val fuso = ZoneId.of("America/Bahia")

    private fun casa(saldo: Long, meta: Long? = null, porMes: Long? = 90_000, membros: List<String> = listOf("ana", "bia")) = Casa(
        id = "c1", donoId = "ana", membros = membros, fase = Fase.VOU_ME_MUDAR, comQuem = ComQuem.PARCEIRO,
        uf = "BA", dataMudanca = null, guardarPorMesCentavos = porMes, jaGuardadoCentavos = saldo, ultimoConvite = null,
        imovel = Imovel(Pretende.ALUGAR, TipoImovel.APARTAMENTO, Mobilia.VAZIO, 1, 1, emptyList()),
        metaCofrinhoCentavos = meta,
    )

    private fun guardado(uid: String, valor: Long, quando: String = "2026-12-10T12:00:00Z", id: String = "$uid$valor$quando") =
        Guardado(id, uid, valor, Instant.parse(quando))

    private fun comDesconto(item: Item, desconto: Long) = item.copy(descontadoDoGuardadoCentavos = desconto)

    @Test
    fun `saldo que ja existia antes do cofrinho vira outros valores`() {
        val guardados = listOf(guardado("ana", 30_000))
        // Tinha R$ 500 antes e registrou R$ 300: saldo R$ 800.
        assertEquals(50_000L, Cofrinho.outrosValores(80_000, emptyList(), guardados, listOf("ana")))
    }

    @Test
    fun `presente em Pix entra em outros valores e a conta fecha`() {
        val guardados = listOf(guardado("ana", 160_000), guardado("bia", 120_000))
        val saldo = 280_000L + 20_000 // R$ 200 de Pix confirmado
        val outros = Cofrinho.outrosValores(saldo, emptyList(), guardados, listOf("ana", "bia"))
        assertEquals(20_000L, outros)
        val porPessoa = Cofrinho.porPessoa(guardados)
        assertEquals(saldo, porPessoa.values.sum() + outros - Cofrinho.usadoEmCompras(emptyList()))
    }

    @Test
    fun `compra descontada diminui o saldo e nao muda quanto cada um guardou`() {
        val guardados = listOf(guardado("ana", 100_000))
        val itens = listOf(comDesconto(item("fogao", situacao = Situacao.COMPREI), 40_000))
        val saldo = 60_000L
        assertEquals(mapOf("ana" to 100_000L), Cofrinho.porPessoa(guardados))
        assertEquals(40_000L, Cofrinho.usadoEmCompras(itens))
        assertEquals(0L, Cofrinho.outrosValores(saldo, itens, guardados, listOf("ana")))

        // Desfazer a compra devolve ao saldo e zera o usado.
        val desfeito = listOf(item("fogao"))
        assertEquals(0L, Cofrinho.outrosValores(100_000, desfeito, guardados, listOf("ana")))
    }

    @Test
    fun `quem saiu da casa vai para outros valores e o saldo nao muda`() {
        val guardados = listOf(guardado("ana", 160_000), guardado("bia", 120_000))
        assertEquals(120_000L, Cofrinho.outrosValores(280_000, emptyList(), guardados, listOf("ana")))
    }

    @Test
    fun `outros valores pode ser negativo`() {
        // Ajustou o guardado no Perfil para menos do que registrou.
        assertEquals(-10_000L, Cofrinho.outrosValores(20_000, emptyList(), listOf(guardado("ana", 30_000)), listOf("ana")))
    }

    @Test
    fun `sem meta nao ha linha da meta`() {
        assertNull(Cofrinho.linhaMeta(casa(280_000), hoje))
    }

    @Test
    fun `meta mostra porcentagem para baixo, faltam e previsao`() {
        val linha = Cofrinho.linhaMeta(casa(280_000, meta = 1_000_000), hoje)!!
        assertEquals(28, linha.porcentagem)
        assertEquals(720_000L, linha.faltamCentavos)
        assertEquals(EstadoAlvo.FALTA, linha.estado)
        // 7.200 ÷ 900 = 8 meses: agosto de 2027.
        assertEquals(YearMonth.of(2027, 8), (linha.previsao as Previsao.EmMeses).mes)

        assertEquals("arredonda para baixo", 99, Cofrinho.porcentagem(999_999, 1_000_000))
    }

    @Test
    fun `meta alcancada e ultrapassada fica em 100 e ja da`() {
        for (saldo in listOf(1_000_000L, 1_500_000L)) {
            val linha = Cofrinho.linhaMeta(casa(saldo, meta = 1_000_000), hoje)!!
            assertEquals(100, linha.porcentagem)
            assertEquals(0L, linha.faltamCentavos)
            assertEquals(EstadoAlvo.JA_DA, linha.estado)
        }
    }

    @Test
    fun `essencial e casa toda usam a mesma previsao do inicio`() {
        val itens = listOf(item("geladeira", estimado = 300_000), item("sofa", Prioridade.IMPORTANTE, estimado = 200_000))
        val c = casa(50_000)
        val essencial = Cofrinho.linhaEssencial(c, itens, hoje)
        val casaToda = Cofrinho.linhaCasaToda(c, itens, hoje)
        assertEquals(Calculos.preverMudanca(Calculos.faltaDoEssencial(itens), 50_000, 90_000, hoje), essencial.previsao)
        assertEquals(Calculos.preverMudanca(Calculos.faltaCasaInteira(itens), 50_000, 90_000, hoje), casaToda.previsao)
        assertEquals(16, essencial.porcentagem)
        assertEquals(10, casaToda.porcentagem)
    }

    @Test
    fun `itens sem preco contam a parte, e so sem preco nao tem porcentagem`() {
        val alguns = listOf(item("geladeira", estimado = 300_000), item("panela"))
        val linha = Cofrinho.linhaEssencial(casa(0), alguns, hoje)
        assertEquals(1, linha.alvo.semPreco)
        assertEquals(0, linha.porcentagem)

        val todos = listOf(item("panela"), item("prato"), item("copo"))
        val soSemPreco = Cofrinho.linhaEssencial(casa(10_000), todos, hoje)
        assertEquals(EstadoAlvo.SO_SEM_PRECO, soSemPreco.estado)
        assertNull(soSemPreco.porcentagem)
        assertEquals(3, soSemPreco.alvo.semPreco)
    }

    @Test
    fun `nada a comprar fica completo, saldo que cobre fica ja da`() {
        val resolvidos = listOf(item("geladeira", situacao = Situacao.JA_TENHO, estimado = 300_000))
        assertEquals(EstadoAlvo.COMPLETO, Cofrinho.linhaCasaToda(casa(0), resolvidos, hoje).estado)

        val barato = listOf(item("panela", estimado = 5_000))
        val linha = Cofrinho.linhaEssencial(casa(10_000), barato, hoje)
        assertEquals(EstadoAlvo.JA_DA, linha.estado)
        assertEquals(100, linha.porcentagem)
    }

    @Test
    fun `mes a mes soma por pessoa nos ultimos 5 meses e mes vazio vale zero`() {
        val guardados = listOf(
            guardado("ana", 50_000, "2026-12-15T12:00:00Z"),
            guardado("bia", 40_000, "2026-12-01T12:00:00Z"),
            guardado("ana", 20_000, "2026-12-03T12:00:00Z"),
            guardado("ana", 30_000, "2026-08-10T12:00:00Z"),
            guardado("ana", 99_000, "2026-07-31T12:00:00Z"), // fora: antes de agosto
        )
        val meses = Cofrinho.mesAMes(guardados, hoje, fuso)
        assertEquals((8..12).map { YearMonth.of(2026, it) }, meses.map { it.mes })
        assertEquals(mapOf("ana" to 70_000L, "bia" to 40_000L), meses.last().porPessoa)
        assertEquals(30_000L, meses.first().total)
        assertEquals(0L, meses[1].total)
    }

    @Test
    fun `virada de mes segue o fuso do relogio`() {
        // 1º de janeiro às 01:00 UTC ainda é 31 de dezembro na Bahia (UTC-3).
        val guardados = listOf(guardado("ana", 10_000, "2027-01-01T01:00:00Z"))
        val meses = Cofrinho.mesAMes(guardados, LocalDate.of(2027, 1, 5), fuso)
        assertEquals(YearMonth.of(2026, 12), meses[3].mes)
        assertEquals(10_000L, meses[3].total)
        assertEquals("virada de ano", YearMonth.of(2026, 9), meses.first().mes)
        assertEquals(0L, meses.last().total)
    }

    @Test
    fun `nao apaga valor maior que o saldo e so aceita valores do limite`() {
        assertTrue(Cofrinho.podeApagar(guardado("ana", 30_000), 30_000))
        assertFalse(Cofrinho.podeApagar(guardado("ana", 30_000), 29_999))
        assertFalse(Cofrinho.valorValido(null))
        assertFalse(Cofrinho.valorValido(0))
        assertTrue(Cofrinho.valorValido(1))
        assertTrue(Cofrinho.valorValido(10_000_000))
        assertFalse(Cofrinho.valorValido(10_000_001))
    }
}
