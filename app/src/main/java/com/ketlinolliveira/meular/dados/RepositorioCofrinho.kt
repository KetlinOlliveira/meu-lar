package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.Guardado
import kotlinx.coroutines.flow.Flow

/**
 * Os valores do Cofrinho. Cada gravação mexe, no mesmo lote, no guardado da casa
 * (jaGuardadoCentavos), que continua sendo o único saldo.
 */
interface RepositorioCofrinho {
    /** Os valores da casa em tempo real, do mais novo para o mais antigo. Sem internet, vem do cache. */
    fun observar(casaId: String): Flow<List<Guardado>>

    fun novoId(casaId: String): String

    // Como na casa: as gravações não esperam o servidor. Se ele recusar, a mudança é
    // desfeita sozinha e um aviso sai em falhasDeGravacao.

    val falhasDeGravacao: Flow<Unit>

    /** Grava o valor e soma no guardado da casa. */
    fun guardar(casaId: String, guardado: Guardado)

    /** Apaga o valor e tira do guardado da casa. */
    fun apagar(casaId: String, guardado: Guardado)
}
