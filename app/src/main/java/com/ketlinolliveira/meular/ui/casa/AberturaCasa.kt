package com.ketlinolliveira.meular.ui.casa

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Pedido de outra aba para a Casa abrir um cômodo e, se houver, o painel de um item. */
data class PedidoAbertura(val comodoId: String, val itemId: String? = null)

/**
 * Recado entre as abas: o Início pede, a aba Casa atende e apaga o pedido.
 * Fica fora das telas porque cada aba tem o próprio ViewModel.
 */
@Singleton
class AberturaCasa @Inject constructor() {
    private val pedidoAtual = MutableStateFlow<PedidoAbertura?>(null)
    val pedido: StateFlow<PedidoAbertura?> = pedidoAtual.asStateFlow()

    fun abrir(comodoId: String, itemId: String? = null) {
        pedidoAtual.value = PedidoAbertura(comodoId, itemId)
    }

    fun atendido(pedido: PedidoAbertura) {
        pedidoAtual.compareAndSet(pedido, null)
    }
}
