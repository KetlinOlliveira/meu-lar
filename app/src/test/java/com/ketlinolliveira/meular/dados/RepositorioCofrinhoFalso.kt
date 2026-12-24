package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.Guardado
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Guarda os valores na memória e mexe no guardado da casa falsa, como o lote do Firestore. */
class RepositorioCofrinhoFalso(private val casas: RepositorioCasaFalso) : RepositorioCofrinho {
    val guardados = MutableStateFlow<Map<String, List<Guardado>>>(emptyMap())
    private var ids = 0

    override val falhasDeGravacao = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun observar(casaId: String): Flow<List<Guardado>> =
        guardados.map { it[casaId].orEmpty().sortedByDescending { g -> g.criadoEm } }

    override fun novoId(casaId: String) = "guardado${++ids}"

    override fun guardar(casaId: String, guardado: Guardado) {
        guardados.value = guardados.value + (casaId to (guardados.value[casaId].orEmpty() + guardado))
        mudarSaldo(casaId, guardado.valorCentavos)
    }

    override fun apagar(casaId: String, guardado: Guardado) {
        guardados.value = guardados.value + (casaId to guardados.value[casaId].orEmpty().filterNot { it.id == guardado.id })
        mudarSaldo(casaId, -guardado.valorCentavos)
    }

    private fun mudarSaldo(casaId: String, mudanca: Long) {
        val atual = casas.abertas.value[casaId] ?: return
        val casa = atual.casa.copy(jaGuardadoCentavos = atual.casa.jaGuardadoCentavos + mudanca)
        casas.abertas.value = casas.abertas.value + (casaId to atual.copy(casa = casa))
    }
}
