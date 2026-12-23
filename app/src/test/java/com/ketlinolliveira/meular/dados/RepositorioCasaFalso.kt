package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.CasaCompleta
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.Plano
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** Guarda as casas na memória, por id, como o Firestore faria. */
class RepositorioCasaFalso : RepositorioCasa {
    val casas = mutableMapOf<String, Pair<Casa, Plano>>()
    val gravacoes = mutableListOf<Casa>()
    var idsCriados = 0
    var proximaFalha = false

    /** Quando não é null, a gravação espera este sinal: simula o servidor demorando. */
    var servidor: CompletableDeferred<Unit>? = null

    /** O que observarCasa devolve, como o cache do aparelho mostraria. */
    val abertas = MutableStateFlow<Map<String, CasaCompleta>>(emptyMap())

    /** Quando true, observarCasa termina com erro (sem permissão). */
    var negarLeitura = false

    /** Cada salvarItem, na ordem: (antes, depois, desconto). */
    val itensSalvos = mutableListOf<Triple<Item?, Item, Long>>()

    override val falhasDeGravacao = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun novoIdCasa(): String = "casa${++idsCriados}"

    override suspend fun criarCasa(casa: Casa, plano: Plano, uid: String): Boolean {
        gravacoes += casa
        servidor?.await()
        if (proximaFalha) {
            proximaFalha = false
            return false
        }
        casas[casa.id] = casa to plano
        return true
    }

    override fun observarCasa(casaId: String): Flow<CasaCompleta> =
        if (negarLeitura) flow { error("sem permissão") }
        else abertas.map { it[casaId] }.filterNotNull()

    private var ids = 0
    override fun novoIdItem(casaId: String) = "item${++ids}"
    override fun novoIdComodo(casaId: String) = "comodo${++ids}"

    override fun salvarItem(casaId: String, antes: Item?, depois: Item, descontoCentavos: Long, uid: String) {
        itensSalvos += Triple(antes, depois, descontoCentavos)
        mudar(casaId) { atual ->
            val casa = atual.casa.copy(jaGuardadoCentavos = atual.casa.jaGuardadoCentavos - descontoCentavos)
            atual.copy(casa = casa, itens = atual.itens.filterNot { it.id == depois.id } + depois)
        }
    }

    override fun excluirItem(casaId: String, itemId: String) = mudar(casaId) { atual ->
        atual.copy(itens = atual.itens.filterNot { it.id == itemId })
    }

    override fun salvarComodo(casaId: String, comodo: Comodo) = mudar(casaId) { atual ->
        atual.copy(comodos = (atual.comodos.filterNot { it.id == comodo.id } + comodo).sortedBy { it.ordem })
    }

    override fun removerComodo(casaId: String, comodoId: String, idsItens: List<String>) = mudar(casaId) { atual ->
        atual.copy(
            comodos = atual.comodos.filterNot { it.id == comodoId },
            itens = atual.itens.filterNot { it.id in idsItens },
        )
    }

    private fun mudar(casaId: String, mudanca: (CasaCompleta) -> CasaCompleta) {
        val atual = abertas.value[casaId] ?: return
        abertas.value = abertas.value + (casaId to mudanca(atual))
    }
}
