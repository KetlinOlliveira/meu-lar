package com.ketlinolliveira.meular.dominio

import java.time.LocalDate
import java.time.YearMonth

// Regras de cálculo do app, como funções puras: mesma entrada, mesma saída, sem relógio
// nem banco de dados. A data de hoje entra como parâmetro.

/** Todo total diz também quantos itens ficaram de fora por não ter preço. */
data class Total(
    val centavos: Long,
    val semPreco: Int,
)

/** Preço vigente = preço editado, senão o estimado. */
val Item.precoVigenteCentavos: Long?
    get() = precoEditadoCentavos ?: precoEstimadoCentavos

/** Essenciais resolvidos ÷ essenciais válidos (os que não são NAO_PRECISO). */
data class Progresso(
    val resolvidos: Int,
    val validos: Int,
) {
    /** Arredondada: 2 de 16 = 13. null quando não há nenhum essencial válido. */
    val porcentagem: Int?
        get() = if (validos == 0) null else ((resolvidos * 100L + validos / 2) / validos).toInt()
}

/** Quando a casa fica pronta. */
sealed interface Previsao {
    /** Falta o valor por mês (ou ele é zero): não dá para prever. */
    data object SemPrevisao : Previsao

    /** parcial = há essencial sem preço, então a conta está incompleta. */
    data class EmMeses(
        val meses: Int,
        val mes: YearMonth,
        val parcial: Boolean,
    ) : Previsao
}

object Calculos {

    fun progressoEssenciais(itens: List<Item>): Progresso {
        val validos = itens.filter { it.prioridade == Prioridade.ESSENCIAL && it.situacao.entraNasContas }
        return Progresso(resolvidos = validos.count { it.situacao.resolvido }, validos = validos.size)
    }

    /** Soma dos preços vigentes dos essenciais em FALTA. */
    fun faltaDoEssencial(itens: List<Item>): Total =
        somar(itens.filter { it.prioridade == Prioridade.ESSENCIAL && it.situacao == Situacao.FALTA }) {
            it.precoVigenteCentavos
        }

    /**
     * Meses = teto((falta − já guardado) ÷ guardar por mês), mínimo 0.
     * Exemplo: R$ 5.820, nada guardado, R$ 900 por mês, em dezembro de 2026 = 7 meses = julho de 2027.
     */
    fun preverMudanca(
        falta: Total,
        jaGuardadoCentavos: Long,
        guardarPorMesCentavos: Long?,
        hoje: LocalDate,
    ): Previsao {
        if (guardarPorMesCentavos == null || guardarPorMesCentavos <= 0) return Previsao.SemPrevisao
        val restante = falta.centavos - jaGuardadoCentavos
        val meses = if (restante <= 0) 0L else (restante + guardarPorMesCentavos - 1) / guardarPorMesCentavos
        return Previsao.EmMeses(
            meses = meses.toInt(),
            mes = YearMonth.from(hoje).plusMonths(meses),
            parcial = falta.semPreco > 0,
        )
    }

    /**
     * Custo da casa inteira = valores pagos + preços vigentes do que está em FALTA.
     * Comprado sem valor pago usa o preço vigente. JA_TENHO não custa nada. NAO_PRECISO fica fora.
     */
    fun custoCasaInteira(itens: List<Item>): Total = somar(
        itens.filter { it.situacao == Situacao.FALTA || it.situacao == Situacao.COMPREI },
    ) { item ->
        if (item.situacao == Situacao.COMPREI) item.valorPagoCentavos ?: item.precoVigenteCentavos else item.precoVigenteCentavos
    }

    /** Já gasto = o que foi pago nos itens comprados. Comprado sem valor pago usa o preço vigente. */
    fun jaGasto(itens: List<Item>): Total = somar(itens.filter { it.situacao == Situacao.COMPREI }) { item ->
        item.valorPagoCentavos ?: item.precoVigenteCentavos
    }

    /** Quanto falta para a casa inteira: preços vigentes de tudo que está em FALTA, de todas as prioridades. */
    fun faltaCasaInteira(itens: List<Item>): Total =
        somar(itens.filter { it.situacao == Situacao.FALTA }) { it.precoVigenteCentavos }

    /**
     * Ordem de compra: prioridade, depois preço vigente crescente, depois ordem.
     * Sem preço vai para o fim da sua prioridade. O id desempata, para a ordem nunca variar.
     */
    val ORDEM_DE_COMPRA: Comparator<Item> = compareBy<Item> { it.prioridade.ordinal }
        .thenBy { it.precoVigenteCentavos == null }
        .thenBy { it.precoVigenteCentavos ?: 0L }
        .thenBy { it.ordem }
        .thenBy { it.id }

    fun ordenarParaCompra(itens: List<Item>): List<Item> = itens.sortedWith(ORDEM_DE_COMPRA)

    /**
     * Quanto da casa inteira já foi pago: já gasto ÷ (já gasto + falta), arredondado para baixo.
     * null quando não há nada gasto nem nada a gastar. Itens sem preço ficam fora das duas somas.
     */
    fun porcentagemPaga(jaGasto: Total, faltaCasaInteira: Total): Int? {
        val total = jaGasto.centavos + faltaCasaInteira.centavos
        if (total <= 0) return null
        return (jaGasto.centavos * 100 / total).toInt()
    }

    /** Os 3 primeiros itens em FALTA na ordem de compra, na casa inteira. */
    fun proximosPassos(itens: List<Item>, quantidade: Int = 3): List<Item> =
        ordenarParaCompra(itens.filter { it.situacao == Situacao.FALTA }).take(quantidade)

    private inline fun somar(itens: List<Item>, valor: (Item) -> Long?): Total {
        var centavos = 0L
        var semPreco = 0
        for (item in itens) {
            val v = valor(item)
            if (v == null) semPreco++ else centavos += v
        }
        return Total(centavos, semPreco)
    }
}
