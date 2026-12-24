package com.ketlinolliveira.meular.dados.catalogo

import com.ketlinolliveira.meular.dominio.ConfiancaPreco
import com.ketlinolliveira.meular.dominio.Prioridade
import com.ketlinolliveira.meular.dominio.catalogoReal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class LeitorCatalogoTest {

    @Test
    fun `le o catalogo do app inteiro`() {
        val c = catalogoReal
        assertEquals(
            listOf("cozinha", "sala", "quarto", "banheiro", "area_servico", "escritorio"),
            c.comodos.map { it.id },
        )
        assertEquals(3, c.versao)
        assertEquals(71, c.itens.size)
        assertEquals(18, c.itens.count { it.prioridade == Prioridade.ESSENCIAL })
        assertEquals(26, c.itens.count { it.prioridade == Prioridade.IMPORTANTE })
        assertEquals(27, c.itens.count { it.prioridade == Prioridade.PODE_ESPERAR })
        assertEquals(15, c.itens.count { it.precoBaseCentavos == null })
        assertEquals(27, c.fatoresUf.size)
    }

    @Test
    fun `fator sem fonte vale 1 e e estimativa nacional`() {
        val c = catalogoReal
        assertTrue(c.fatoresUf.values.all { it.fonte == null })
        assertEquals(BigDecimal.ONE, c.fatorEfetivo("SP"))
        assertEquals(BigDecimal.ONE, c.fatorEfetivo("XX"))
        assertTrue(c.ehEstimativaNacional("sp"))
    }

    @Test
    fun `semi mobiliado esta contido no mobiliado`() {
        val semi = catalogoReal.itens.filter { it.vemNoSemiMobiliado }
        assertEquals(setOf("fogao", "geladeira", "chuveiro"), semi.map { it.id }.toSet())
        assertTrue(semi.all { it.vemNoMobiliado })
    }

    @Test
    fun `item sem preco nao tem faixa nem confianca inventadas`() {
        catalogoReal.itens.filter { it.precoBaseCentavos == null }.forEach {
            assertNull(it.id, it.precoMinCentavos)
            assertNull(it.id, it.precoMaxCentavos)
        }
        assertTrue(catalogoReal.itens.any { it.precoConfianca == ConfiancaPreco.ALTA })
    }

    private fun json(itens: String, comodos: String = """[{"id":"cozinha","nome":"Cozinha","quando":"sempre"}]""") =
        """{"versao":1,"comodos":$comodos,"fatoresUf":{},"itens":$itens}"""

    private fun item(id: String, comodo: String = "cozinha", prioridade: String = "ESSENCIAL", preco: String = "100") =
        """{"id":"$id","nome":"$id","comodo":"$comodo","prioridade":"$prioridade","ordem":1,
           "vemNoSemiMobiliado":false,"vemNoMobiliado":false,"precoBaseCentavos":$preco,
           "origemNome":"captura","origemPrioridade":"captura"}"""

    @Test
    fun `aceita catalogo minimo valido`() {
        val c = LeitorCatalogo.ler(json("[${item("a", preco = "null")}]"))
        assertNull(c.itens.single().precoBaseCentavos)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejeita item repetido`() {
        LeitorCatalogo.ler(json("[${item("a")},${item("a")}]"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejeita item de comodo que nao existe`() {
        LeitorCatalogo.ler(json("[${item("a", comodo = "varanda")}]"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejeita prioridade desconhecida`() {
        LeitorCatalogo.ler(json("[${item("a", prioridade = "URGENTE")}]"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejeita preco negativo`() {
        LeitorCatalogo.ler(json("[${item("a", preco = "-1")}]"))
    }
}
