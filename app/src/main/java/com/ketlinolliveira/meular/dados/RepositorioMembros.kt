package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Convite
import com.ketlinolliveira.meular.dominio.ResultadoConvite
import kotlinx.coroutines.flow.Flow

/** Convite e quem divide a casa. A tela fala com isto (pelo ViewModel), nunca com o Firebase. */
interface RepositorioMembros {
    /** O convite pelo código, em tempo real. null quando não existe (cancelado ou já usado). */
    fun observarConvite(codigo: String): Flow<Convite?>

    /**
     * Cria um convite novo de 7 dias e aponta ultimoConvite da casa para ele, num lote.
     * O convite anterior, se houver, é apagado no mesmo lote. Devolve false se não gravou.
     */
    suspend fun criarConvite(casa: Casa, uid: String): Boolean

    /** Apaga o convite e volta ultimoConvite para null. */
    suspend fun cancelarConvite(casa: Casa): Boolean

    /**
     * Entra na casa do convite: sem ler a casa antes (ainda não pode), acrescenta o próprio uid
     * em membros, grava ultimoConvite, aponta casaAtivaId para ela e apaga o convite usado.
     * Precisa de internet: a resposta do servidor é que diz se deu certo.
     */
    suspend fun aceitarConvite(codigo: String, uid: String): ResultadoConvite

    /** Sai da casa e passa para outra casa da pessoa, se houver (senão, volta ao questionário). */
    suspend fun sair(casa: Casa, uid: String): Boolean

    /** Quem criou a casa tira a outra pessoa. */
    suspend fun remover(casa: Casa, uid: String): Boolean

    /**
     * Para quem foi removido: casaAtivaId ainda aponta para a casa que não lê mais.
     * Se a pessoa não é mais membro, troca para outra casa dela, ou null. Devolve true se trocou.
     */
    suspend fun corrigirCasaAtiva(uid: String, casaId: String): Boolean

    /**
     * Emite true enquanto a pessoa lê a casa e false quando as regras passam a negar
     * (a pessoa foi removida). Sem internet, não emite nada.
     */
    fun observarAcesso(casaId: String): Flow<Boolean>
}
