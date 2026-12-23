package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.RegrasLista
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import javax.inject.Inject

private const val ESPERA_NOVA_TENTATIVA_MS = 30_000L

/**
 * Mantém a cópia da lista em dia com a casa: quando um item sai de FALTA (comprado aqui,
 * no outro celular ou ao refazer o plano) e ninguém reservou, ele sai da página.
 * Funciona enquanto o app de um dos membros está aberto.
 */
class SincronizadorLista @Inject constructor(
    private val conta: RepositorioConta,
    private val casas: RepositorioCasa,
    private val listas: RepositorioLista,
) {
    /** Coletar este fluxo liga a sincronização; parar de coletar desliga. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun acompanhar(): Flow<Unit> {
        val prontas = observarCasaAtiva(conta, casas).filterIsInstance<CargaCasa.Pronta>()
        return prontas.map { it.dados.casa.listaSlug }.distinctUntilChanged().flatMapLatest { slug ->
            if (slug == null) return@flatMapLatest emptyFlow()
            // Pede para retirar cada item uma vez só: o cache aplica na hora
            // e a próxima leitura já vem sem ele.
            val pedidos = mutableSetOf<String>()
            combine(listas.observarItens(slug).tentarDeNovoSeNegado(), prontas) { itensLista, carga ->
                val retirar = RegrasLista.itensParaRetirar(itensLista, carga.dados.itens).filter { pedidos.add(it) }
                if (retirar.isNotEmpty()) listas.retirarItens(slug, retirar)
            }
        }
            // Sem permissão ou sem internet por muito tempo: tenta de novo mais tarde, sem incomodar.
            .retryWhen { _, _ ->
                delay(ESPERA_NOVA_TENTATIVA_MS)
                true
            }
    }
}
