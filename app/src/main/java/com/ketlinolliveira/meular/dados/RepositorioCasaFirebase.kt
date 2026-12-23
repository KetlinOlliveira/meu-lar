package com.ketlinolliveira.meular.dados

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Imovel
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.Plano
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "RepositorioCasa"

/** Um lote do Firestore aceita até 500 gravações. O maior imóvel do questionário dá 172. */
private const val LIMITE_LOTE = 500

@Singleton
class RepositorioCasaFirebase @Inject constructor(
    private val firestore: FirebaseFirestore,
) : RepositorioCasa {

    override fun novoIdCasa(): String = firestore.collection(CASAS).document().id

    override suspend fun criarCasa(casa: Casa, plano: Plano, uid: String): Boolean {
        val gravacoes = 1 + plano.comodos.size + plano.itens.size + 1
        check(gravacoes <= LIMITE_LOTE) { "Plano grande demais para um lote: $gravacoes gravações" }

        val refCasa = firestore.collection(CASAS).document(casa.id)
        val lote = firestore.batch()
        lote.set(refCasa, casa.paraFirestore())
        plano.comodos.forEach { lote.set(refCasa.collection(COMODOS).document(it.id), it.paraFirestore()) }
        plano.itens.forEach { lote.set(refCasa.collection(ITENS).document(it.id), it.paraFirestore(uid)) }
        // Por último, e no mesmo lote: a casa nunca fica gravada sem que a pessoa consiga achá-la.
        lote.update(firestore.collection(USUARIOS).document(uid), "casaAtivaId", casa.id)

        return try {
            // Sem internet, o Firestore já aplica o lote no cache e a tela segue em frente;
            // o await só termina quando o servidor responder.
            lote.commit().await()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Não gravou a casa", e)
            false
        }
    }

    private companion object {
        const val CASAS = "casas"
        const val COMODOS = "comodos"
        const val ITENS = "itens"
        const val USUARIOS = "usuarios"
    }
}

// Campos exatamente como as regras exigem. Enum vai pelo nome, dinheiro em centavos, vazio = null.

private fun Casa.paraFirestore(): Map<String, Any?> = mapOf(
    "donoId" to donoId,
    "membros" to membros,
    "fase" to fase.name,
    "comQuem" to comQuem.name,
    "uf" to uf,
    // Data sem hora, como texto: Timestamp mudaria de dia conforme o fuso.
    "dataMudanca" to dataMudanca?.format(DateTimeFormatter.ISO_LOCAL_DATE),
    "guardarPorMesCentavos" to guardarPorMesCentavos,
    "jaGuardadoCentavos" to jaGuardadoCentavos,
    "ultimoConvite" to ultimoConvite,
    "imovel" to imovel.paraFirestore(),
)

private fun Imovel.paraFirestore(): Map<String, Any?> = mapOf(
    "pretende" to pretende.name,
    "tipo" to tipo.name,
    "mobilia" to mobilia.name,
    "quartos" to quartos,
    "banheiros" to banheiros,
    "usoQuartos" to usoQuartos.map { it.name },
)

private fun Comodo.paraFirestore(): Map<String, Any?> = mapOf(
    "tipo" to tipo,
    "nome" to nome,
    "ordem" to ordem,
)

private fun Item.paraFirestore(uid: String): Map<String, Any?> = mapOf(
    "comodoId" to comodoId,
    "catalogoId" to catalogoId,
    "nome" to nome,
    "prioridade" to prioridade.name,
    "ordem" to ordem,
    "situacao" to situacao.name,
    "origem" to origem.name,
    "precoEstimadoCentavos" to precoEstimadoCentavos,
    "precoEditadoCentavos" to precoEditadoCentavos,
    "valorPagoCentavos" to valorPagoCentavos,
    "descontadoDoGuardadoCentavos" to descontadoDoGuardadoCentavos,
    "resolvidoEm" to resolvidoEm?.let { Timestamp(it) },
    "atualizadoPor" to uid,
)
