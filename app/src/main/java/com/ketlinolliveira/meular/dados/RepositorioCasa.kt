package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.CasaCompleta
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.Plano
import kotlinx.coroutines.flow.Flow

/** A casa e o que está dentro dela. A tela fala com isto (pelo ViewModel), nunca com o Firebase. */
interface RepositorioCasa {
    /** Id novo e aleatório para uma casa. Não grava nada. */
    fun novoIdCasa(): String

    /**
     * Grava a casa, os cômodos e os itens num lote só e, no mesmo lote, aponta casaAtivaId
     * para ela. Ou grava tudo, ou nada. Repetir com o mesmo casa.id regrava as mesmas
     * coisas, sem criar outra casa.
     * Devolve true quando o servidor confirmou.
     */
    suspend fun criarCasa(casa: Casa, plano: Plano, uid: String): Boolean

    /**
     * A casa em tempo real. Sem internet, vem do cache do aparelho.
     * Termina com erro se a pessoa não puder ler a casa.
     */
    fun observarCasa(casaId: String): Flow<CasaCompleta>

    // As gravações abaixo não esperam o servidor: o Firestore aplica na hora no aparelho
    // (a tela já mostra) e manda quando houver internet. Se o servidor recusar,
    // a mudança é desfeita sozinha e um aviso sai em falhasDeGravacao.

    /** Avisa quando uma gravação foi recusada ou deu erro. */
    val falhasDeGravacao: Flow<Unit>

    fun novoIdItem(casaId: String): String
    fun novoIdComodo(casaId: String): String

    /**
     * Grava o item. antes = null cria; senão, só os campos que mudaram.
     * descontoCentavos sai do guardado da casa na mesma gravação (negativo devolve).
     */
    fun salvarItem(casaId: String, antes: Item?, depois: Item, descontoCentavos: Long, uid: String)

    /** Só para item manual. Item do catálogo usa "Não preciso". */
    fun excluirItem(casaId: String, itemId: String)

    fun salvarComodo(casaId: String, comodo: Comodo)

    /** Remove o cômodo e os itens dele numa gravação só. */
    fun removerComodo(casaId: String, comodoId: String, idsItens: List<String>)
}
