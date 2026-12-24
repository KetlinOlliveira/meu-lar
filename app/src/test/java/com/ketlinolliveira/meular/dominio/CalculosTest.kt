package com.ketlinolliveira.meular.dominio

import com.ketlinolliveira.meular.dominio.Prioridade.ESSENCIAL
import com.ketlinolliveira.meular.dominio.Prioridade.IMPORTANTE
import com.ketlinolliveira.meular.dominio.Prioridade.PODE_ESPERAR
import com.ketlinolliveira.meular.dominio.Situacao.COMPREI
import com.ketlinolliveira.meular.dominio.Situacao.FALTA
import com.ketlinolliveira.meular.dominio.Situacao.JA_TENHO
import com.ketlinolliveira.meular.dominio.Situacao.NAO_PRECISO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalculosTest {

    private val dezembro2026 = LocalDate.of(2026, 12, 22)

    // --- preço vigente ---

    @Test
    fun `preco vigente e o editado, senao o estimado`() {
        assertEquals(500L, item("a", estimado = 1_000, editado = 500).precoVigenteCentavos)
        assertEquals(1_000L, item("a", estimado = 1_000).precoVigenteCentavos)
        assertNull(item("a").precoVigenteCentavos)
    }

    // --- porcentagem montada ---

    @Test
    fun `2 essenciais resolvidos de 16 da 13 por cento`() {
        val itens = List(16) { i ->
            item("e$i", situacao = when (i) { 0 -> JA_TENHO; 1 -> COMPREI; else -> FALTA })
        }
        val progresso = Calculos.progressoEssenciais(itens)
        assertEquals(2, progresso.resolvidos)
        assertEquals(16, progresso.validos)
        assertEquals(13, progresso.porcentagem)
    }

    @Test
    fun `nenhum essencial valido nao gera erro e fica sem porcentagem`() {
        assertNull(Calculos.progressoEssenciais(emptyList()).porcentagem)

        val soNaoPreciso = listOf(item("a", situacao = NAO_PRECISO), item("b", IMPORTANTE, JA_TENHO))
        val progresso = Calculos.progressoEssenciais(soNaoPreciso)
        assertEquals(0, progresso.validos)
        assertNull(progresso.porcentagem)
        assertEquals(Total(0, 0), Calculos.faltaDoEssencial(soNaoPreciso))
    }

    @Test
    fun `porcentagem so conta essenciais`() {
        val itens = listOf(item("e1", situacao = JA_TENHO), item("e2"), item("i1", IMPORTANTE, JA_TENHO))
        assertEquals(50, Calculos.progressoEssenciais(itens).porcentagem)
    }

    // --- falta do essencial ---

    @Test
    fun `falta soma essenciais em falta e conta os sem preco`() {
        val itens = listOf(
            item("a", estimado = 100_000),
            item("b", estimado = 50_000, editado = 40_000),
            item("c"), // sem preço
            item("d", situacao = COMPREI, estimado = 99_999),
            item("e", IMPORTANTE, estimado = 77_777),
        )
        assertEquals(Total(140_000, 1), Calculos.faltaDoEssencial(itens))
    }

    // --- previsão ---

    @Test
    fun `falta 5820 sem nada guardado e 900 por mes em dezembro de 2026 da julho de 2027`() {
        val previsao = Calculos.preverMudanca(Total(582_000, 0), 0, 90_000, dezembro2026)
        assertEquals(Previsao.EmMeses(7, YearMonth.of(2027, 7), parcial = false), previsao)
    }

    @Test
    fun `sem valor mensal fica sem previsao, sem erro de divisao`() {
        assertEquals(Previsao.SemPrevisao, Calculos.preverMudanca(Total(582_000, 0), 0, null, dezembro2026))
        assertEquals(Previsao.SemPrevisao, Calculos.preverMudanca(Total(582_000, 0), 0, 0, dezembro2026))
    }

    @Test
    fun `guardado maior que a falta da 0 mes`() {
        val previsao = Calculos.preverMudanca(Total(100_000, 0), 150_000, 90_000, dezembro2026)
        assertEquals(Previsao.EmMeses(0, YearMonth.of(2026, 12), parcial = false), previsao)
    }

    @Test
    fun `guardado igual a falta tambem da 0 mes`() {
        val previsao = Calculos.preverMudanca(Total(100_000, 0), 100_000, 90_000, dezembro2026)
        assertEquals(0, (previsao as Previsao.EmMeses).meses)
    }

    @Test
    fun `divisao exata nao arredonda para cima`() {
        val previsao = Calculos.preverMudanca(Total(180_000, 0), 0, 90_000, dezembro2026)
        assertEquals(Previsao.EmMeses(2, YearMonth.of(2027, 2), parcial = false), previsao)
    }

    @Test
    fun `essencial sem preco deixa a previsao parcial`() {
        val falta = Calculos.faltaDoEssencial(listOf(item("a", estimado = 90_000), item("b")))
        val previsao = Calculos.preverMudanca(falta, 0, 90_000, dezembro2026)
        assertEquals(Previsao.EmMeses(1, YearMonth.of(2027, 1), parcial = true), previsao)
    }

    // --- custo da casa inteira ---

    @Test
    fun `custo soma valores pagos e o que falta, comprado sem valor usa o vigente`() {
        val itens = listOf(
            item("pago", situacao = COMPREI, estimado = 100_000, pago = 80_000),
            item("compradoSemValor", situacao = COMPREI, estimado = 30_000),
            item("falta", IMPORTANTE, estimado = 20_000, editado = 25_000),
            item("jaTinha", situacao = JA_TENHO, estimado = 999_999),
            item("faltaSemPreco", PODE_ESPERAR),
        )
        assertEquals(Total(80_000 + 30_000 + 25_000, 1), Calculos.custoCasaInteira(itens))
    }

    // --- NAO_PRECISO ---

    @Test
    fun `nao preciso sai de todas as contas`() {
        val base = listOf(item("a", estimado = 10_000), item("b", situacao = JA_TENHO, estimado = 5_000))
        val comNaoPreciso = base + listOf(
            item("x", situacao = NAO_PRECISO, estimado = 1_000_000),
            item("y", situacao = NAO_PRECISO), // sem preço: também não pode contar como "sem preço"
        )
        assertEquals(Calculos.progressoEssenciais(base), Calculos.progressoEssenciais(comNaoPreciso))
        assertEquals(Calculos.faltaDoEssencial(base), Calculos.faltaDoEssencial(comNaoPreciso))
        assertEquals(Calculos.custoCasaInteira(base), Calculos.custoCasaInteira(comNaoPreciso))
        assertEquals(Calculos.proximosPassos(base), Calculos.proximosPassos(comNaoPreciso))
    }

    // --- ordem de compra ---

    @Test
    fun `ordem de compra e prioridade, depois preco crescente, depois ordem`() {
        val itens = listOf(
            item("pe_barato", PODE_ESPERAR, estimado = 1_000),
            item("im_caro", IMPORTANTE, estimado = 90_000),
            item("es_caro", ESSENCIAL, estimado = 50_000),
            item("es_barato_ordem2", ESSENCIAL, estimado = 10_000, ordem = 2),
            item("es_barato_ordem1", ESSENCIAL, estimado = 10_000, ordem = 1),
            item("im_barato", IMPORTANTE, estimado = 5_000),
        )
        assertEquals(
            listOf("es_barato_ordem1", "es_barato_ordem2", "es_caro", "im_barato", "im_caro", "pe_barato"),
            Calculos.ordenarParaCompra(itens).map { it.id },
        )
    }

    @Test
    fun `itens sem preco sao contados e ficam no fim da sua prioridade`() {
        val itens = listOf(
            item("es_sem_preco", ESSENCIAL, ordem = 1),
            item("es_caro", ESSENCIAL, estimado = 300_000, ordem = 9),
            item("im_sem_preco", IMPORTANTE, ordem = 1),
            item("im_barato", IMPORTANTE, estimado = 100),
        )
        assertEquals(
            listOf("es_caro", "es_sem_preco", "im_barato", "im_sem_preco"),
            Calculos.ordenarParaCompra(itens).map { it.id },
        )
        assertEquals(Total(300_000, 1), Calculos.faltaDoEssencial(itens))
        assertEquals(Total(300_100, 2), Calculos.custoCasaInteira(itens))
    }

    @Test
    fun `preco editado conta na ordem de compra`() {
        val itens = listOf(
            item("a", estimado = 10_000),
            item("b", estimado = 90_000, editado = 1_000),
        )
        assertEquals(listOf("b", "a"), Calculos.ordenarParaCompra(itens).map { it.id })
    }

    // --- próximos passos ---

    @Test
    fun `proximos passos sao os 3 primeiros em falta na casa inteira`() {
        val itens = listOf(
            item("resolvido", estimado = 1, situacao = JA_TENHO),
            item("e1", estimado = 300, comodoId = "quarto_1"),
            item("e2", estimado = 200, comodoId = "banheiro_1"),
            item("i1", IMPORTANTE, estimado = 10),
            item("e3", estimado = 100),
        )
        assertEquals(listOf("e3", "e2", "e1"), Calculos.proximosPassos(itens).map { it.id })
    }

    @Test
    fun `proximos passos com menos de 3 itens em falta devolve o que tem`() {
        val itens = listOf(item("a", estimado = 1), item("b", situacao = COMPREI))
        assertEquals(listOf("a"), Calculos.proximosPassos(itens).map { it.id })
        assertTrue(Calculos.proximosPassos(emptyList()).isEmpty())
    }

    @Test
    fun `ja gasto soma valor pago e usa o preco vigente quando falta`() {
        val itens = listOf(
            item("a", situacao = Situacao.COMPREI, estimado = 10_000, pago = 8_000),
            item("b", situacao = Situacao.COMPREI, estimado = 5_000),
            item("c", situacao = Situacao.COMPREI),
            item("d", situacao = Situacao.JA_TENHO, estimado = 99_000),
            item("e", estimado = 1_000),
        )
        assertEquals(Total(13_000, semPreco = 1), Calculos.jaGasto(itens))
    }

    @Test
    fun `falta da casa inteira soma todas as prioridades em falta`() {
        val itens = listOf(
            item("a", estimado = 10_000),
            item("b", Prioridade.IMPORTANTE, estimado = 2_000, editado = 3_000),
            item("c", Prioridade.PODE_ESPERAR),
            item("d", situacao = Situacao.COMPREI, estimado = 50_000),
            item("e", situacao = Situacao.NAO_PRECISO, estimado = 50_000),
        )
        assertEquals(Total(13_000, semPreco = 1), Calculos.faltaCasaInteira(itens))
    }

    @Test
    fun `porcentagem paga e o ja gasto sobre gasto mais falta, para baixo`() {
        // R$ 70 gastos de R$ 4.520: 1,5% vira 1%.
        assertEquals(1, Calculos.porcentagemPaga(Total(7_000, 0), Total(445_000, 1)))
        assertEquals(0, Calculos.porcentagemPaga(Total(0, 0), Total(100_000, 0)))
        assertEquals(100, Calculos.porcentagemPaga(Total(50_000, 0), Total(0, 0)))
        assertEquals(66, Calculos.porcentagemPaga(Total(2_000, 0), Total(1_000, 0)))
    }

    @Test
    fun `sem nada gasto nem a gastar nao tem porcentagem paga`() {
        assertNull(Calculos.porcentagemPaga(Total(0, 0), Total(0, 3)))
    }

    @Test
    fun `mes curto em portugues`() {
        assertEquals("ago 2027", com.ketlinolliveira.meular.ui.componentes.mesCurto(YearMonth.of(2027, 8)))
        assertEquals("mai 2027", com.ketlinolliveira.meular.ui.componentes.mesCurto(YearMonth.of(2027, 5)))
    }
}
