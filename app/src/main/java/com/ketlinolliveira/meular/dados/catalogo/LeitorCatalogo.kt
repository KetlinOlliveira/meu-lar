package com.ketlinolliveira.meular.dados.catalogo

import com.ketlinolliveira.meular.dominio.Catalogo
import com.ketlinolliveira.meular.dominio.ComodoCatalogo
import com.ketlinolliveira.meular.dominio.ConfiancaPreco
import com.ketlinolliveira.meular.dominio.FatorUf
import com.ketlinolliveira.meular.dominio.ItemCatalogo
import com.ketlinolliveira.meular.dominio.OrigemDado
import com.ketlinolliveira.meular.dominio.Prioridade
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.math.BigDecimal

/**
 * Converte o texto do catalogo.json no modelo do domínio.
 * Não usa Android, por isso o teste de unidade lê o arquivo de verdade.
 * Texto fora do esperado (prioridade desconhecida, cômodo inexistente, id repetido) é erro:
 * melhor falhar ao abrir do que gerar um plano errado.
 */
object LeitorCatalogo {

    private val json = Json { ignoreUnknownKeys = true }

    fun ler(texto: String): Catalogo {
        val bruto = json.decodeFromString<CatalogoJson>(texto)
        val catalogo = Catalogo(
            versao = bruto.versao,
            comodos = bruto.comodos.map { ComodoCatalogo(it.id, it.nome, it.quando) },
            fatoresUf = bruto.fatoresUf.mapValues { (_, f) -> FatorUf(BigDecimal(f.fator.toString()), f.fonte) },
            itens = bruto.itens.map { it.paraDominio() },
        )
        validar(catalogo)
        return catalogo
    }

    private fun validar(catalogo: Catalogo) {
        val idsComodos = catalogo.comodos.map { it.id }
        require(idsComodos.size == idsComodos.toSet().size) { "Cômodo repetido no catálogo" }
        val idsItens = catalogo.itens.map { it.id }
        val repetidos = idsItens.groupBy { it }.filterValues { it.size > 1 }.keys
        require(repetidos.isEmpty()) { "Item repetido no catálogo: $repetidos" }
        catalogo.itens.forEach { item ->
            require(item.comodo in idsComodos) { "Item ${item.id} aponta para o cômodo inexistente ${item.comodo}" }
            item.precoBaseCentavos?.let { require(it >= 0) { "Preço negativo em ${item.id}" } }
        }
    }

    private fun ItemJson.paraDominio() = ItemCatalogo(
        id = id,
        nome = nome,
        comodo = comodo,
        prioridade = enumDe<Prioridade>(prioridade, "prioridade", id),
        ordem = ordem,
        vemNoSemiMobiliado = vemNoSemiMobiliado,
        vemNoMobiliado = vemNoMobiliado,
        precoBaseCentavos = precoBaseCentavos,
        origemNome = enumDe<OrigemDado>(origemNome, "origemNome", id),
        origemPrioridade = enumDe<OrigemDado>(origemPrioridade, "origemPrioridade", id),
        precoMinCentavos = precoMinCentavos,
        precoMaxCentavos = precoMaxCentavos,
        precoFonte = precoFonte,
        precoUrl = precoUrl,
        precoData = precoData,
        precoConfianca = precoConfianca?.let { enumDe<ConfiancaPreco>(it, "precoConfianca", id) },
        precoNota = precoNota,
    )

    private inline fun <reified E : Enum<E>> enumDe(valor: String, campo: String, itemId: String): E =
        enumValues<E>().firstOrNull { it.name == valor.uppercase() }
            ?: throw IllegalArgumentException("Valor \"$valor\" inválido em $campo do item $itemId")
}

// Formato do arquivo, campo a campo. Fica só aqui: o resto do app usa o modelo do domínio.

@Serializable
private class CatalogoJson(
    val versao: Int,
    val comodos: List<ComodoJson>,
    val fatoresUf: Map<String, FatorJson>,
    val itens: List<ItemJson>,
)

@Serializable
private class ComodoJson(val id: String, val nome: String, val quando: String)

@Serializable
private class FatorJson(val fator: Double, val fonte: String? = null)

@Serializable
private class ItemJson(
    val id: String,
    val nome: String,
    val comodo: String,
    val prioridade: String,
    val ordem: Int,
    val vemNoSemiMobiliado: Boolean,
    val vemNoMobiliado: Boolean,
    val precoBaseCentavos: Long? = null,
    val origemNome: String,
    val origemPrioridade: String,
    val precoMinCentavos: Long? = null,
    val precoMaxCentavos: Long? = null,
    val precoFonte: String? = null,
    val precoUrl: String? = null,
    val precoData: String? = null,
    val precoConfianca: String? = null,
    val precoNota: String? = null,
)
