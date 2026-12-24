package com.ketlinolliveira.meular.dados.catalogo

import com.ketlinolliveira.meular.dominio.catalogoReal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Confere cada arquivo de assets/cenas contra o catálogo e as imagens de drawable-nodpi. */
class CenasArquivosTest {

    private val pastaImagens = File("src/main/res/drawable-nodpi")

    @Test
    fun `existe uma cena para cada comodo do catalogo`() {
        assertEquals(catalogoReal.comodos.map { it.id }.toSet(), cenasReais.keys)
    }

    @Test
    fun `cada cena bate com o catalogo`() {
        cenasReais.values.forEach { cena ->
            assertTrue("cômodo ${cena.comodo}", catalogoReal.comodos.any { it.id == cena.comodo })
            val doComodo = catalogoReal.itens.filter { it.comodo == cena.comodo }.map { it.id }.toSet()
            cena.itens.forEach { assertTrue("${it.catalogoId} não é de ${cena.comodo}", it.catalogoId in doComodo) }
            assertEquals("repetido em ${cena.comodo}", cena.itens.size, cena.itens.map { it.catalogoId }.toSet().size)
        }
    }

    @Test
    fun `cada imagem existe com o tamanho do json`() {
        cenasReais.values.forEach { cena ->
            assertEquals(cena.fundo, cena.largura to cena.altura, tamanhoWebp(cena.fundo))
            cena.itens.forEach { item ->
                assertEquals(item.imagem, item.largura to item.altura, tamanhoWebp(item.imagem))
            }
        }
    }

    @Test
    fun `cada recorte e marcador cabem na cena`() {
        cenasReais.values.forEach { cena ->
            cena.itens.forEach {
                assertTrue(it.catalogoId, it.x >= 0 && it.y >= 0 && it.x + it.largura <= cena.largura && it.y + it.altura <= cena.altura)
                assertTrue(it.catalogoId, it.contem(it.marcadorX.toFloat(), it.marcadorY.toFloat()))
            }
        }
    }

    // --- leitor ---

    private fun json(itens: String) = """{"comodo":"cozinha","fundo":"f","largura":100,"altura":80,"itens":[$itens]}"""
    private fun item(id: String, x: Int = 0, largura: Int = 10) =
        """{"catalogoId":"$id","imagem":"i_$id","x":$x,"y":0,"largura":$largura,"altura":10,"marcadorX":5,"marcadorY":5}"""

    @Test
    fun `le cena minima`() {
        val cena = LeitorCenas.ler(json(item("fogao")))
        assertEquals("fogao", cena.itens.single().catalogoId)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejeita item repetido`() {
        LeitorCenas.ler(json("${item("fogao")},${item("fogao")}"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejeita recorte que passa da borda`() {
        LeitorCenas.ler(json(item("fogao", x = 95)))
    }

    /** Largura e altura de um .webp, lidas do cabeçalho (VP8X, VP8L ou VP8), sem decodificar. */
    private fun tamanhoWebp(nome: String): Pair<Int, Int> {
        val arquivo = File(pastaImagens, "$nome.webp")
        assertTrue("$nome.webp não existe", arquivo.exists())
        val b = ByteBuffer.wrap(arquivo.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        fun u8(i: Int) = b.get(i).toInt() and 0xFF
        fun u24(i: Int) = u8(i) or (u8(i + 1) shl 8) or (u8(i + 2) shl 16)
        require(String(arquivo.readBytes(), 8, 4, Charsets.US_ASCII) == "WEBP") { "$nome não é WebP" }
        return when (val tipo = String(arquivo.readBytes(), 12, 4, Charsets.US_ASCII)) {
            "VP8X" -> (u24(24) + 1) to (u24(27) + 1)
            "VP8L" -> {
                val bits = b.getInt(21)
                ((bits and 0x3FFF) + 1) to (((bits ushr 14) and 0x3FFF) + 1)
            }
            "VP8 " -> (b.getShort(26).toInt() and 0x3FFF) to (b.getShort(28).toInt() and 0x3FFF)
            else -> error("Formato $tipo desconhecido em $nome")
        }
    }
}
