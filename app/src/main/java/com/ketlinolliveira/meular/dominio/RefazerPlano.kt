package com.ketlinolliveira.meular.dominio

/**
 * Resultado de refazer o plano.
 * comodosQueSobrariam continuam no plano, com os itens deles: a tela pergunta antes de chamar
 * [RefazerPlano.removerComodos].
 */
data class ResultadoRefazer(
    val plano: Plano,
    val comodosQueSobrariam: List<Comodo>,
    val itensAcrescentados: List<Item>,
)

object RefazerPlano {

    /**
     * Refaz o plano depois que a pessoa mudou as respostas do questionário.
     *
     * - Acrescenta os cômodos e os itens do catálogo que faltam.
     * - Item que já existe fica como está: situação, preço editado, valor pago, quanto foi
     *   descontado, quando foi resolvido e quem mexeu. Só o preço estimado é recalculado,
     *   porque o estado pode ter mudado (e o preço editado continua valendo por cima dele).
     * - Itens manuais e itens que saíram do catálogo nunca são apagados.
     * - Cômodos que o novo plano não tem não são apagados: voltam em comodosQueSobrariam.
     * - Os cômodos do novo plano recebem nome e ordem novos ("Quarto" pode virar "Quarto 1").
     *   Os que sobrariam vão para o fim, na ordem em que estavam.
     */
    fun refazer(atual: Plano, imovel: Imovel, uf: String, catalogo: Catalogo): ResultadoRefazer {
        val novo = GeradorPlano.gerar(imovel, uf, catalogo)

        val idsNovos = novo.comodos.map { it.id }.toSet()
        val sobrariam = atual.comodos.filter { it.id !in idsNovos }.sortedBy { it.ordem }
        val comodos = novo.comodos + sobrariam.mapIndexed { i, c -> c.copy(ordem = novo.comodos.size + i) }

        val geradosPorId = novo.itens.associateBy { it.id }
        val idsAtuais = atual.itens.map { it.id }.toSet()
        val mantidos = atual.itens.map { existente ->
            val gerado = geradosPorId[existente.id]
            if (gerado != null && existente.origem != Origem.MANUAL) {
                existente.copy(precoEstimadoCentavos = gerado.precoEstimadoCentavos)
            } else {
                existente
            }
        }
        val acrescentados = novo.itens.filter { it.id !in idsAtuais }

        return ResultadoRefazer(
            plano = Plano(comodos, mantidos + acrescentados),
            comodosQueSobrariam = sobrariam,
            itensAcrescentados = acrescentados,
        )
    }

    /** Remove os cômodos que a pessoa confirmou, junto com os itens deles. */
    fun removerComodos(plano: Plano, idsComodos: Set<String>): Plano = Plano(
        comodos = plano.comodos.filter { it.id !in idsComodos },
        itens = plano.itens.filter { it.comodoId !in idsComodos },
    )
}
