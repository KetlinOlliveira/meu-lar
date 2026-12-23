package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Plano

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
}
