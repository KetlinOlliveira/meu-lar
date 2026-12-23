package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.ItemLista
import com.ketlinolliveira.meular.dominio.Lista
import com.ketlinolliveira.meular.dominio.ListaCompleta
import com.ketlinolliveira.meular.dominio.SituacaoContribuicao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Guarda as listas na memória. Mexe na casa do repositório falso como o lote do Firestore mexeria. */
class RepositorioListaFalso(private val casas: RepositorioCasaFalso) : RepositorioLista {
    val listas = MutableStateFlow<Map<String, ListaCompleta>>(emptyMap())

    /** Cada retirarItens, na ordem. */
    val retiradas = mutableListOf<List<String>>()

    override val falhasDeGravacao = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun observarLista(slug: String): Flow<ListaCompleta?> = listas.map { it[slug] }

    override fun observarItens(slug: String): Flow<List<ItemLista>> = listas.map { it[slug]?.itens.orEmpty() }

    override fun criarLista(lista: Lista, itens: List<ItemLista>) {
        listas.value = listas.value + (lista.slug to ListaCompleta(lista, itens, emptyList(), emptyList()))
        mudarCasa(lista.casaId) { it.copy(listaSlug = lista.slug) }
    }

    override fun salvarLista(antes: Lista, depois: Lista) = mudar(depois.slug) { it.copy(lista = depois) }

    override fun adicionarItens(slug: String, itens: List<ItemLista>) {
        if (itens.isNotEmpty()) mudar(slug) { it.copy(itens = it.itens + itens) }
    }

    override fun retirarItens(slug: String, ids: List<String>) {
        if (ids.isEmpty()) return
        retiradas += ids
        mudar(slug) { atual -> atual.copy(itens = atual.itens.filterNot { it.id in ids }) }
    }

    override fun cancelarReserva(slug: String, itemId: String) = mudar(slug) { atual ->
        atual.copy(
            reservas = atual.reservas.filterNot { it.itemId == itemId },
            itens = atual.itens.map { if (it.id == itemId) it.copy(reservado = false) else it },
        )
    }

    override fun confirmarContribuicao(slug: String, contribuicaoId: String, casaId: String, somarAoGuardadoCentavos: Long?) {
        val atual = listas.value[slug] ?: return
        // Como as regras: só INFORMADA vira CONFIRMADA; senão, o lote inteiro é recusado.
        if (atual.contribuicoes.none { it.id == contribuicaoId && it.situacao == SituacaoContribuicao.INFORMADA }) {
            falhasDeGravacao.tryEmit(Unit)
            return
        }
        mudar(slug) { l ->
            l.copy(contribuicoes = l.contribuicoes.map { if (it.id == contribuicaoId) it.copy(situacao = SituacaoContribuicao.CONFIRMADA) else it })
        }
        if (somarAoGuardadoCentavos != null) {
            mudarCasa(casaId) { it.copy(jaGuardadoCentavos = it.jaGuardadoCentavos + somarAoGuardadoCentavos) }
        }
    }

    private fun mudar(slug: String, mudanca: (ListaCompleta) -> ListaCompleta) {
        val atual = listas.value[slug] ?: return
        listas.value = listas.value + (slug to mudanca(atual))
    }

    private fun mudarCasa(casaId: String, mudanca: (com.ketlinolliveira.meular.dominio.Casa) -> com.ketlinolliveira.meular.dominio.Casa) {
        val atual = casas.abertas.value[casaId] ?: return
        casas.abertas.value = casas.abertas.value + (casaId to atual.copy(casa = mudanca(atual.casa)))
    }
}
