package com.ketlinolliveira.meular.dominio

import com.ketlinolliveira.meular.dominio.Prioridade.ESSENCIAL
import com.ketlinolliveira.meular.dominio.Prioridade.IMPORTANTE
import com.ketlinolliveira.meular.dominio.Prioridade.PODE_ESPERAR
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class ResumoCasaTest {

    private val itens = listOf(
        item("fogao", ESSENCIAL, estimado = 87_000),
        item("panelas", ESSENCIAL, estimado = 20_000, editado = 15_000),
        item("mixer", PODE_ESPERAR),
        item("lixeira", IMPORTANTE, Situacao.JA_TENHO, estimado = 8_000),
        item("micro", IMPORTANTE, Situacao.COMPREI, estimado = 60_000, pago = 55_000),
        item("torradeira", PODE_ESPERAR, Situacao.NAO_PRECISO, estimado = 9_000),
        item("cama", ESSENCIAL, estimado = 100_000, comodoId = "quarto_1"),
    )

    @Test
    fun `resumo do comodo conta resolvidos de validos e soma o que falta`() {
        val r = ResumoCasa.doComodo(itens, "cozinha")
        assertEquals(Progresso(resolvidos = 2, validos = 5), r.progresso)
        assertEquals(Total(87_000 + 15_000, semPreco = 1), r.falta)
        assertEquals(mapOf(ESSENCIAL to 2, IMPORTANTE to 0, PODE_ESPERAR to 1), r.emFaltaPorPrioridade)
        assertEquals(3, r.emFalta)
    }

    @Test
    fun `comodo vazio nao quebra`() {
        val r = ResumoCasa.doComodo(itens, "varanda")
        assertEquals(0, r.progresso.validos)
        assertEquals(Total(0, 0), r.falta)
    }

    @Test
    fun `lista de compra so tem o que falta, na ordem de compra, com filtro`() {
        assertEquals(listOf("panelas", "fogao", "mixer"), ResumoCasa.listaDeCompra(itens, "cozinha", null).map { it.id })
        assertEquals(listOf("panelas", "fogao"), ResumoCasa.listaDeCompra(itens, "cozinha", ESSENCIAL).map { it.id })
        assertEquals(emptyList<String>(), ResumoCasa.listaDeCompra(itens, "cozinha", IMPORTANTE).map { it.id })
    }

    @Test
    fun `resolvidos mais recentes primeiro e nao preciso separado`() {
        val comDatas = itens.map {
            when (it.id) {
                "lixeira" -> it.copy(resolvidoEm = Instant.parse("2026-12-01T00:00:00Z"))
                "micro" -> it.copy(resolvidoEm = Instant.parse("2026-12-20T00:00:00Z"))
                else -> it
            }
        }
        assertEquals(listOf("micro", "lixeira"), ResumoCasa.resolvidos(comDatas, "cozinha").map { it.id })
        assertEquals(listOf("torradeira"), ResumoCasa.naoPreciso(itens, "cozinha").map { it.id })
    }
}
