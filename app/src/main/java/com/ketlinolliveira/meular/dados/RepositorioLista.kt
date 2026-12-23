package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.ItemLista
import com.ketlinolliveira.meular.dominio.Lista
import com.ketlinolliveira.meular.dominio.ListaCompleta
import kotlinx.coroutines.flow.Flow

/**
 * A lista de presentes, vista pelos membros da casa.
 * Como em RepositorioCasa, as gravações não esperam o servidor: o aparelho aplica na hora
 * e um aviso sai em falhasDeGravacao se o servidor recusar.
 */
interface RepositorioLista {
    /** A lista com itens, reservas e contribuições, em tempo real. null se ela não existe. */
    fun observarLista(slug: String): Flow<ListaCompleta?>

    /** Só os itens da lista, para manter a cópia em dia com a casa. */
    fun observarItens(slug: String): Flow<List<ItemLista>>

    val falhasDeGravacao: Flow<Unit>

    /** Cria a lista com os itens e, no mesmo lote, grava o slug na casa. */
    fun criarLista(lista: Lista, itens: List<ItemLista>)

    /** Título, mensagem, Pix ou pausa: só os campos que mudaram. */
    fun salvarLista(antes: Lista, depois: Lista)

    fun adicionarItens(slug: String, itens: List<ItemLista>)

    /** Tira da lista itens que ninguém reservou. */
    fun retirarItens(slug: String, ids: List<String>)

    /** Apaga a reserva e libera o item, no mesmo lote. */
    fun cancelarReserva(slug: String, itemId: String)

    /**
     * Marca a contribuição como CONFIRMADA. somarAoGuardadoCentavos != null soma o valor ao
     * guardado da casa no mesmo lote: se a outra pessoa já tinha confirmado, o servidor recusa
     * tudo junto e o valor não entra duas vezes.
     */
    fun confirmarContribuicao(slug: String, contribuicaoId: String, casaId: String, somarAoGuardadoCentavos: Long?)
}
