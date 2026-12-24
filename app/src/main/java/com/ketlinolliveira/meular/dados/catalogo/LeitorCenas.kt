package com.ketlinolliveira.meular.dados.catalogo

import com.ketlinolliveira.meular.dominio.Cena
import com.ketlinolliveira.meular.dominio.ItemCena
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Converte o texto de assets/cenas/{comodo}.json no modelo do domínio.
 * Como no catálogo, arquivo fora do esperado é erro: melhor falhar ao abrir do que desenhar um item no lugar errado.
 */
object LeitorCenas {

    private val json = Json { ignoreUnknownKeys = true }

    fun ler(texto: String): Cena {
        val bruto = json.decodeFromString<CenaJson>(texto)
        val cena = Cena(
            comodo = bruto.comodo,
            fundo = bruto.fundo,
            largura = bruto.largura,
            altura = bruto.altura,
            itens = bruto.itens.map {
                ItemCena(it.catalogoId, it.imagem, it.x, it.y, it.largura, it.altura, it.marcadorX, it.marcadorY)
            },
        )
        validar(cena)
        return cena
    }

    private fun validar(cena: Cena) {
        require(cena.largura > 0 && cena.altura > 0) { "Cena ${cena.comodo} sem tamanho" }
        val repetidos = cena.itens.groupBy { it.catalogoId }.filterValues { it.size > 1 }.keys
        require(repetidos.isEmpty()) { "Item repetido na cena ${cena.comodo}: $repetidos" }
        cena.itens.forEach { item ->
            require(item.largura > 0 && item.altura > 0) { "Item ${item.catalogoId} sem tamanho" }
            require(item.x >= 0 && item.y >= 0 && item.x + item.largura <= cena.largura && item.y + item.altura <= cena.altura) {
                "Item ${item.catalogoId} passa da borda da cena ${cena.comodo}"
            }
            require(item.marcadorX in 0 until cena.largura && item.marcadorY in 0 until cena.altura) {
                "Marcador de ${item.catalogoId} fora da cena ${cena.comodo}"
            }
        }
    }
}

@Serializable
private class CenaJson(
    val comodo: String,
    val fundo: String,
    val largura: Int,
    val altura: Int,
    val itens: List<ItemCenaJson>,
)

@Serializable
private class ItemCenaJson(
    val catalogoId: String,
    val imagem: String,
    val x: Int,
    val y: Int,
    val largura: Int,
    val altura: Int,
    val marcadorX: Int,
    val marcadorY: Int,
)
