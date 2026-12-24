package com.ketlinolliveira.meular.dados

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.WriteBatch
import com.ketlinolliveira.meular.dominio.Guardado
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "RepositorioCofrinho"

@Singleton
class RepositorioCofrinhoFirebase @Inject constructor(
    private val firestore: FirebaseFirestore,
) : RepositorioCofrinho {

    override val falhasDeGravacao = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override fun observar(casaId: String): Flow<List<Guardado>> = callbackFlow {
        val consulta = guardados(casaId).orderBy("criadoEm", Query.Direction.DESCENDING)
        val registro = consulta.addSnapshotListener { foto, erro ->
            if (erro != null) {
                close(erro)
                return@addSnapshotListener
            }
            if (foto != null) trySend(foto.documents.mapNotNull { it.paraGuardado() })
        }
        awaitClose { registro.remove() }
    }

    override fun novoId(casaId: String): String = guardados(casaId).document().id

    override fun guardar(casaId: String, guardado: Guardado) = gravar { lote ->
        lote.set(
            guardados(casaId).document(guardado.id),
            mapOf(
                "uid" to guardado.uid,
                "valorCentavos" to guardado.valorCentavos,
                "criadoEm" to Timestamp(guardado.criadoEm),
            ),
        )
        // increment soma no servidor: funciona sem internet e com as duas pessoas guardando.
        lote.update(casa(casaId), "jaGuardadoCentavos", FieldValue.increment(guardado.valorCentavos))
    }

    override fun apagar(casaId: String, guardado: Guardado) = gravar { lote ->
        lote.delete(guardados(casaId).document(guardado.id))
        lote.update(casa(casaId), "jaGuardadoCentavos", FieldValue.increment(-guardado.valorCentavos))
    }

    private fun casa(casaId: String) = firestore.collection("casas").document(casaId)
    private fun guardados(casaId: String) = casa(casaId).collection("guardados")

    /** Monta o lote e manda, sem esperar o servidor. */
    private inline fun gravar(montar: (WriteBatch) -> Unit) {
        val lote = firestore.batch()
        montar(lote)
        lote.commit().addOnFailureListener { erro ->
            Log.w(TAG, "Gravação recusada", erro)
            falhasDeGravacao.tryEmit(Unit)
        }
    }
}

private fun DocumentSnapshot.paraGuardado(): Guardado? = try {
    Guardado(
        id = id,
        uid = getString("uid")!!,
        valorCentavos = getLong("valorCentavos")!!,
        criadoEm = getTimestamp("criadoEm")!!.toInstant(),
    )
} catch (e: Exception) {
    Log.w(TAG, "Documento ${reference.path} ignorado: ${e.message}")
    null
}
