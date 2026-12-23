package com.ketlinolliveira.meular.dominio

import java.time.Instant

/**
 * Item depois de uma ação, e quanto sai do dinheiro guardado da casa por causa dela.
 * descontoCentavos negativo = o dinheiro volta para o guardado.
 */
data class MudancaItem(
    val item: Item,
    val descontoCentavos: Long = 0,
)

/** O que se pode fazer com um item. Funções puras: a hora e quem fez entram como parâmetro. */
object AcoesItem {

    /**
     * Marca como comprado. Com descontar ligado, tira do guardado o valor pago,
     * no máximo o que há guardado, e anota quanto tirou no próprio item.
     */
    fun comprei(
        item: Item,
        valorPagoCentavos: Long?,
        descontar: Boolean,
        jaGuardadoCentavos: Long,
        agora: Instant,
        uid: String,
    ): MudancaItem {
        exigirEmFalta(item)
        require(valorPagoCentavos == null || valorPagoCentavos >= 0) { "Valor pago negativo" }
        val desconto = if (descontar && valorPagoCentavos != null) {
            minOf(valorPagoCentavos, jaGuardadoCentavos.coerceAtLeast(0))
        } else {
            0
        }
        return MudancaItem(
            item = item.copy(
                situacao = Situacao.COMPREI,
                valorPagoCentavos = valorPagoCentavos,
                descontadoDoGuardadoCentavos = desconto,
                resolvidoEm = agora,
                atualizadoPor = uid,
            ),
            descontoCentavos = desconto,
        )
    }

    fun jaTenho(item: Item, agora: Instant, uid: String): MudancaItem {
        exigirEmFalta(item)
        return MudancaItem(item.copy(situacao = Situacao.JA_TENHO, resolvidoEm = agora, atualizadoPor = uid))
    }

    /** NAO_PRECISO não é resolvido: só sai das contas. */
    fun naoPreciso(item: Item, uid: String): MudancaItem {
        exigirEmFalta(item)
        return MudancaItem(item.copy(situacao = Situacao.NAO_PRECISO, resolvidoEm = null, atualizadoPor = uid))
    }

    /** Desfaz Comprei, Já tenho ou Não preciso. O que foi descontado volta para o guardado. */
    fun voltarParaLista(item: Item, uid: String): MudancaItem {
        require(item.situacao != Situacao.FALTA) { "O item já está na lista" }
        return MudancaItem(
            item = item.copy(
                situacao = Situacao.FALTA,
                resolvidoEm = null,
                descontadoDoGuardadoCentavos = 0,
                atualizadoPor = uid,
            ),
            descontoCentavos = -item.descontadoDoGuardadoCentavos,
        )
    }

    /** Preço que a pessoa informou. null = volta para a estimativa. */
    fun mudarPreco(item: Item, precoEditadoCentavos: Long?, uid: String): MudancaItem {
        require(precoEditadoCentavos == null || precoEditadoCentavos >= 0) { "Preço negativo" }
        return MudancaItem(item.copy(precoEditadoCentavos = precoEditadoCentavos, atualizadoPor = uid))
    }

    /** Corrige o valor pago depois. O que já foi descontado do guardado não muda. */
    fun mudarValorPago(item: Item, valorPagoCentavos: Long?, uid: String): MudancaItem {
        require(valorPagoCentavos == null || valorPagoCentavos >= 0) { "Valor pago negativo" }
        return MudancaItem(item.copy(valorPagoCentavos = valorPagoCentavos, atualizadoPor = uid))
    }

    /**
     * Item criado pela pessoa. Não tem estimativa: o preço que ela informar vale como preço editado.
     * A ordem fica depois dos itens do cômodo.
     */
    fun novoItemManual(
        id: String,
        comodoId: String,
        nome: String,
        prioridade: Prioridade,
        precoCentavos: Long?,
        itensDoComodo: List<Item>,
        uid: String,
    ): Item {
        val nomeLimpo = nome.trim()
        require(nomeLimpo.isNotEmpty() && nomeLimpo.length <= NOME_MAXIMO) { "Nome inválido" }
        require(precoCentavos == null || precoCentavos >= 0) { "Preço negativo" }
        return Item(
            id = id,
            comodoId = comodoId,
            catalogoId = null,
            nome = nomeLimpo,
            prioridade = prioridade,
            ordem = (itensDoComodo.maxOfOrNull { it.ordem } ?: 0) + 1,
            situacao = Situacao.FALTA,
            origem = Origem.MANUAL,
            precoEstimadoCentavos = null,
            precoEditadoCentavos = precoCentavos,
            valorPagoCentavos = null,
            descontadoDoGuardadoCentavos = 0,
            resolvidoEm = null,
            atualizadoPor = uid,
        )
    }

    /** Só item manual muda de nome e prioridade. Item do catálogo usa "Não preciso". */
    fun editarItemManual(item: Item, nome: String, prioridade: Prioridade, precoCentavos: Long?, uid: String): Item {
        require(item.origem == Origem.MANUAL) { "Só item manual é editado assim" }
        val nomeLimpo = nome.trim()
        require(nomeLimpo.isNotEmpty() && nomeLimpo.length <= NOME_MAXIMO) { "Nome inválido" }
        require(precoCentavos == null || precoCentavos >= 0) { "Preço negativo" }
        return item.copy(nome = nomeLimpo, prioridade = prioridade, precoEditadoCentavos = precoCentavos, atualizadoPor = uid)
    }

    /** As regras do Firestore aceitam até 80 caracteres. */
    const val NOME_MAXIMO = 80

    private fun exigirEmFalta(item: Item) =
        require(item.situacao == Situacao.FALTA) { "Desfaça a marcação antes de marcar de novo" }
}

/** Cômodos criados pela pessoa. */
object AcoesComodo {
    /** Tipo dos cômodos que não vêm do catálogo. */
    const val TIPO_PERSONALIZADO = "personalizado"
    const val NOME_MAXIMO = 60

    fun novo(id: String, nome: String, comodos: List<Comodo>): Comodo {
        val nomeLimpo = nome.trim()
        require(nomeLimpo.isNotEmpty() && nomeLimpo.length <= NOME_MAXIMO) { "Nome inválido" }
        return Comodo(id, TIPO_PERSONALIZADO, nomeLimpo, ordem = (comodos.maxOfOrNull { it.ordem } ?: -1) + 1)
    }

    fun renomear(comodo: Comodo, nome: String): Comodo {
        val nomeLimpo = nome.trim()
        require(nomeLimpo.isNotEmpty() && nomeLimpo.length <= NOME_MAXIMO) { "Nome inválido" }
        return comodo.copy(nome = nomeLimpo)
    }
}
