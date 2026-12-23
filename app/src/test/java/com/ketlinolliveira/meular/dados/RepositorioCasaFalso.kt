package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Plano
import kotlinx.coroutines.CompletableDeferred

/** Guarda as casas na memória, por id, como o Firestore faria. */
class RepositorioCasaFalso : RepositorioCasa {
    val casas = mutableMapOf<String, Pair<Casa, Plano>>()
    val gravacoes = mutableListOf<Casa>()
    var idsCriados = 0
    var proximaFalha = false

    /** Quando não é null, a gravação espera este sinal: simula o servidor demorando. */
    var servidor: CompletableDeferred<Unit>? = null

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
}
