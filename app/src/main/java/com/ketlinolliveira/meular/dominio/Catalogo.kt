package com.ketlinolliveira.meular.dominio

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * O catálogo de app/src/main/assets/catalogo.json.
 * Faixa, fonte, data e confiança do preço ficam só aqui: não são copiadas para o Firestore.
 */
data class Catalogo(
    val versao: Int,
    val comodos: List<ComodoCatalogo>,
    val fatoresUf: Map<String, FatorUf>,
    val itens: List<ItemCatalogo>,
) {
    fun itensDo(tipoComodo: String): List<ItemCatalogo> = itens.filter { it.comodo == tipoComodo }

    /**
     * Preço estimado = preço base × fator do estado, arredondado ao centavo.
     * Preço base nulo continua nulo: nada é inventado.
     */
    fun precoEstimado(item: ItemCatalogo, uf: String): Long? {
        val base = item.precoBaseCentavos ?: return null
        return BigDecimal.valueOf(base)
            .multiply(fatorEfetivo(uf))
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()
    }

    /** Fator sem fonte (ou estado desconhecido) vale 1,00. */
    fun fatorEfetivo(uf: String): BigDecimal {
        val fator = fatoresUf[uf.uppercase()] ?: return BigDecimal.ONE
        return if (fator.fonte == null) BigDecimal.ONE else fator.fator
    }

    /** true enquanto o estado não tem fator com fonte. A tela diz "estimativa nacional". */
    fun ehEstimativaNacional(uf: String): Boolean = fatoresUf[uf.uppercase()]?.fonte == null

    /** false enquanto nenhum estado tem fator com fonte diferente de 1,00: trocar de estado não muda preço. */
    val precosVariamPorEstado: Boolean
        get() = fatoresUf.values.any { it.fonte != null && it.fator.compareTo(BigDecimal.ONE) != 0 }
}

/** quando: texto explicativo. A regra de verdade está em GeradorPlano. */
data class ComodoCatalogo(
    val id: String,
    val nome: String,
    val quando: String,
)

data class FatorUf(
    val fator: BigDecimal,
    val fonte: String?,
)

/** CAPTURA = aparece nas capturas do app de referência. PROPOSTA = sugestão a revisar. */
enum class OrigemDado { CAPTURA, PROPOSTA }

enum class ConfiancaPreco { ALTA, MEDIA }

data class ItemCatalogo(
    val id: String,
    val nome: String,
    val comodo: String,
    val prioridade: Prioridade,
    val ordem: Int,
    val vemNoSemiMobiliado: Boolean,
    val vemNoMobiliado: Boolean,
    /** Meio da faixa pesquisada. null = sem fonte. */
    val precoBaseCentavos: Long?,
    val origemNome: OrigemDado,
    val origemPrioridade: OrigemDado,
    val precoMinCentavos: Long?,
    val precoMaxCentavos: Long?,
    val precoFonte: String?,
    val precoUrl: String?,
    /** Às vezes só o ano ("2026"), às vezes a data ("2026-10-18"). */
    val precoData: String?,
    val precoConfianca: ConfiancaPreco?,
    val precoNota: String?,
) {
    /** O item já vem com o imóvel nesta mobília? */
    fun vemCom(mobilia: Mobilia): Boolean = when (mobilia) {
        Mobilia.VAZIO -> false
        Mobilia.SEMI -> vemNoSemiMobiliado
        Mobilia.MOBILIADO -> vemNoMobiliado
    }
}
