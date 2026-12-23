package com.ketlinolliveira.meular.dominio

/** Números de um cômodo para o carrossel e o cabeçalho. */
data class ResumoComodo(
    /** Resolvidos (JA_TENHO ou COMPREI) de válidos (tudo menos NAO_PRECISO): "1 de 32". */
    val progresso: Progresso,
    /** Soma dos preços vigentes do que está em FALTA no cômodo, de todas as prioridades. */
    val falta: Total,
    /** Itens em FALTA por prioridade, para os filtros. */
    val emFaltaPorPrioridade: Map<Prioridade, Int>,
) {
    val emFalta: Int get() = emFaltaPorPrioridade.values.sum()
}

object ResumoCasa {

    fun doComodo(itens: List<Item>, comodoId: String): ResumoComodo {
        val doComodo = itens.filter { it.comodoId == comodoId }
        val validos = doComodo.filter { it.situacao.entraNasContas }
        val emFalta = doComodo.filter { it.situacao == Situacao.FALTA }
        return ResumoComodo(
            progresso = Progresso(resolvidos = validos.count { it.situacao.resolvido }, validos = validos.size),
            falta = Total(
                centavos = emFalta.sumOf { it.precoVigenteCentavos ?: 0 },
                semPreco = emFalta.count { it.precoVigenteCentavos == null },
            ),
            emFaltaPorPrioridade = Prioridade.entries.associateWith { p -> emFalta.count { it.prioridade == p } },
        )
    }

    /** Lista principal do cômodo: só o que está em FALTA, na ordem de compra, com o filtro de prioridade. */
    fun listaDeCompra(itens: List<Item>, comodoId: String, prioridade: Prioridade?): List<Item> =
        Calculos.ordenarParaCompra(
            itens.filter {
                it.comodoId == comodoId && it.situacao == Situacao.FALTA && (prioridade == null || it.prioridade == prioridade)
            },
        )

    /** Seção recolhida dos resolvidos, o mais recente primeiro. */
    fun resolvidos(itens: List<Item>, comodoId: String): List<Item> =
        itens.filter { it.comodoId == comodoId && it.situacao.resolvido }
            .sortedWith(compareByDescending<Item> { it.resolvidoEm }.thenBy { it.nome })

    fun naoPreciso(itens: List<Item>, comodoId: String): List<Item> =
        itens.filter { it.comodoId == comodoId && it.situacao == Situacao.NAO_PRECISO }.sortedBy { it.nome }
}
