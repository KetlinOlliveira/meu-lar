package com.ketlinolliveira.meular.dominio

/**
 * Resultado de refazer o plano: o plano novo e o resumo do que entra e do que sai,
 * para a pessoa conferir antes de confirmar.
 */
data class ResultadoRefazer(
    val plano: Plano,
    /** Cômodos que o plano não tinha. */
    val comodosNovos: List<Comodo>,
    /** Itens do catálogo que o plano não tinha, nos cômodos novos e nos que já existiam. */
    val itensNovos: List<Item>,
    /** Cômodos que o imóvel novo não tem e que estavam vazios: saem com os itens deles. */
    val comodosRemovidos: List<Comodo>,
    val itensRemovidos: List<Item>,
    /** Cômodos que o imóvel novo não tem, mas ficam: têm compra, item manual ou preço da pessoa, ou foram criados por ela. */
    val comodosMantidos: List<Comodo>,
    /** Estavam em falta e agora vêm com o imóvel. */
    val passaramAVirComImovel: List<Item>,
    /** Vinham com o imóvel e não vêm mais: voltam para a lista. */
    val voltaramParaLista: List<Item>,
) {
    val mudaAlgo: Boolean
        get() = comodosNovos.isNotEmpty() || itensNovos.isNotEmpty() || comodosRemovidos.isNotEmpty() ||
            passaramAVirComImovel.isNotEmpty() || voltaramParaLista.isNotEmpty()
}

object RefazerPlano {

    /**
     * Refaz o plano depois que a pessoa mudou as respostas do questionário.
     *
     * - Acrescenta os cômodos e os itens do catálogo que faltam.
     * - Item que já existe guarda situação, preço editado, valor pago, quanto foi descontado,
     *   quando foi resolvido e quem mexeu. O preço estimado é recalculado (o estado pode ter mudado)
     *   e o preço editado continua valendo por cima dele.
     * - A mobília manda no que vem com o imóvel: item em FALTA que passa a vir com ele vira JA_TENHO,
     *   e item que vinha com ele e não vem mais volta para FALTA (se ainda estava como JA_TENHO).
     *   Compra, "não preciso" e item manual não mudam.
     * - Itens manuais e itens que saíram do catálogo nunca são apagados.
     * - Cômodo que o imóvel novo não tem sai só se estiver vazio (veja [preservar]).
     *   Cômodo criado pela pessoa nunca sai.
     * - Os cômodos do novo plano recebem nome e ordem novos ("Quarto" pode virar "Quarto 1").
     *   Os que ficam sem estar no plano novo vão para o fim, na ordem em que estavam.
     */
    fun refazer(atual: Plano, imovel: Imovel, uf: String, catalogo: Catalogo): ResultadoRefazer {
        val novo = GeradorPlano.gerar(imovel, uf, catalogo)

        val idsNovos = novo.comodos.map { it.id }.toSet()
        val idsAtuais = atual.comodos.map { it.id }.toSet()
        val sobrariam = atual.comodos.filter { it.id !in idsNovos }.sortedBy { it.ordem }
        val (mantidos, removidos) = sobrariam.partition { comodo ->
            comodo.tipo == AcoesComodo.TIPO_PERSONALIZADO || atual.itens.any { it.comodoId == comodo.id && preservar(it) }
        }
        val idsRemovidos = removidos.map { it.id }.toSet()
        val comodos = novo.comodos + mantidos.mapIndexed { i, c -> c.copy(ordem = novo.comodos.size + i) }

        val geradosPorId = novo.itens.associateBy { it.id }
        val idsItensAtuais = atual.itens.map { it.id }.toSet()
        val (saem, ficam) = atual.itens.partition { it.comodoId in idsRemovidos }
        val passaram = mutableListOf<Item>()
        val voltaram = mutableListOf<Item>()
        val mantidosItens = ficam.map { existente ->
            val gerado = geradosPorId[existente.id]
            if (gerado == null || existente.origem == Origem.MANUAL) return@map existente
            val comPreco = existente.copy(precoEstimadoCentavos = gerado.precoEstimadoCentavos)
            when {
                existente.origem == Origem.CATALOGO && gerado.origem == Origem.IMOVEL &&
                    existente.situacao == Situacao.FALTA ->
                    comPreco.copy(origem = Origem.IMOVEL, situacao = Situacao.JA_TENHO, resolvidoEm = null)
                        .also { passaram += it }
                existente.origem == Origem.IMOVEL && gerado.origem == Origem.CATALOGO -> {
                    val voltaParaLista = existente.situacao == Situacao.JA_TENHO
                    comPreco.copy(
                        origem = Origem.CATALOGO,
                        situacao = if (voltaParaLista) Situacao.FALTA else existente.situacao,
                        resolvidoEm = if (voltaParaLista) null else existente.resolvidoEm,
                    ).also { if (voltaParaLista) voltaram += it }
                }
                else -> comPreco
            }
        }
        val acrescentados = novo.itens.filter { it.id !in idsItensAtuais }

        return ResultadoRefazer(
            plano = Plano(comodos, mantidosItens + acrescentados),
            comodosNovos = novo.comodos.filter { it.id !in idsAtuais },
            itensNovos = acrescentados,
            comodosRemovidos = removidos,
            itensRemovidos = saem,
            comodosMantidos = mantidos,
            passaramAVirComImovel = passaram,
            voltaramParaLista = voltaram,
        )
    }

    /**
     * O que não pode se perder ao refazer: item manual, preço ou valor pago da pessoa,
     * compra e o que ela marcou como "já tenho" (o que veio com o imóvel não conta).
     * "Não preciso" não segura o cômodo: se ele sai, o item sai junto, sem perder nada.
     */
    fun preservar(item: Item): Boolean =
        item.origem == Origem.MANUAL ||
            item.precoEditadoCentavos != null ||
            item.valorPagoCentavos != null ||
            item.situacao == Situacao.COMPREI ||
            (item.situacao == Situacao.JA_TENHO && item.origem != Origem.IMOVEL)

    /** Mudou só o estado: recalcula o preço estimado dos itens do catálogo e não mexe em mais nada. */
    fun recalcularEstimados(itens: List<Item>, uf: String, catalogo: Catalogo): List<Item> {
        val doCatalogo = catalogo.itens.associateBy { it.id }
        return itens.map { item ->
            val itemCatalogo = item.catalogoId?.let(doCatalogo::get)
            if (item.origem == Origem.MANUAL || itemCatalogo == null) item
            else item.copy(precoEstimadoCentavos = catalogo.precoEstimado(itemCatalogo, uf))
        }
    }

    /**
     * No passo "O que você já tem?" do refazer, a pessoa troca entre FALTA e JA_TENHO.
     * Compra, "não preciso" e o que vem com o imóvel ficam como estão.
     */
    fun podeAlternar(item: Item): Boolean =
        item.situacao == Situacao.FALTA || (item.situacao == Situacao.JA_TENHO && item.origem != Origem.IMOVEL)
}
