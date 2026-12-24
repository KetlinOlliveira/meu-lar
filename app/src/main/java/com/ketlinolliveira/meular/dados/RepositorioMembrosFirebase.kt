package com.ketlinolliveira.meular.dados

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Convite
import com.ketlinolliveira.meular.dominio.RegrasConvite
import com.ketlinolliveira.meular.dominio.ResultadoConvite
import com.ketlinolliveira.meular.dominio.proximaCasaAtiva
import com.ketlinolliveira.meular.dominio.semMembro
import com.ketlinolliveira.meular.dominio.valeEm
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "RepositorioMembros"

/** Quanto esperar o servidor responder a uma gravação que a tela precisa confirmar. */
private const val ESPERA_SERVIDOR_MS = 15_000L

@Singleton
class RepositorioMembrosFirebase @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val relogio: Clock,
) : RepositorioMembros {

    override fun observarConvite(codigo: String): Flow<Convite?> = callbackFlow {
        val registro = convites().document(codigo).addSnapshotListener { foto, erro ->
            if (erro != null) {
                trySend(null)
                return@addSnapshotListener
            }
            if (foto != null) trySend(foto.paraConvite())
        }
        awaitClose { registro.remove() }
    }.distinctUntilChanged()

    override suspend fun criarConvite(casa: Casa, uid: String): Boolean {
        val codigo = RegrasConvite.novoCodigo()
        val expiraEm = RegrasConvite.expiraEm(relogio.instant())
        return confirmar("criar convite") { lote ->
            casa.ultimoConvite?.let { lote.delete(convites().document(it)) }
            lote.set(
                convites().document(codigo),
                mapOf("casaId" to casa.id, "criadoPor" to uid, "expiraEm" to Timestamp(expiraEm)),
            )
            lote.update(casas().document(casa.id), "ultimoConvite", codigo)
        }
    }

    override suspend fun cancelarConvite(casa: Casa): Boolean {
        val codigo = casa.ultimoConvite ?: return true
        return confirmar("cancelar convite") { lote ->
            lote.delete(convites().document(codigo))
            lote.update(casas().document(casa.id), "ultimoConvite", null)
        }
    }

    override suspend fun aceitarConvite(codigo: String, uid: String): ResultadoConvite {
        try {
            // Do servidor: o cache pode ter um convite que já foi cancelado.
            val foto = convites().document(codigo).get(Source.SERVER).await()
            if (!foto.exists()) return ResultadoConvite.NAO_ENCONTRADO
            val convite = foto.paraConvite() ?: return ResultadoConvite.ERRO
            if (!convite.valeEm(relogio.instant())) return ResultadoConvite.VENCIDO

            val refCasa = casas().document(convite.casaId)
            val refUsuario = firestore.collection(USUARIOS).document(uid)

            // Quem já é da casa (tocou no link de novo) só passa a ver essa casa.
            if (jaEMembro(convite.casaId, uid)) {
                withTimeout(ESPERA_SERVIDOR_MS) { refUsuario.update("casaAtivaId", convite.casaId).await() }
                return ResultadoConvite.ACEITO
            }

            val lote = firestore.batch()
            lote.update(refCasa, mapOf("membros" to FieldValue.arrayUnion(uid), "ultimoConvite" to codigo))
            lote.update(refUsuario, "casaAtivaId", convite.casaId)
            // O convite usado sai: se alguém sair da casa depois, o mesmo código não serve de novo.
            lote.delete(convites().document(codigo))
            withTimeout(ESPERA_SERVIDOR_MS) { lote.commit().await() }
            return ResultadoConvite.ACEITO
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Aceitar convite demorou", e)
            return ResultadoConvite.SEM_INTERNET
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            Log.w(TAG, "Não aceitou o convite", e)
            return when (e.code) {
                Code.PERMISSION_DENIED -> ResultadoConvite.RECUSADO
                Code.UNAVAILABLE -> ResultadoConvite.SEM_INTERNET
                else -> ResultadoConvite.ERRO
            }
        } catch (e: Exception) {
            Log.w(TAG, "Não aceitou o convite", e)
            return ResultadoConvite.ERRO
        }
    }

    override suspend fun sair(casa: Casa, uid: String): Boolean {
        val proxima = try {
            proximaCasaAtiva(minhasCasas(uid), saindoDe = casa.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Não listou as casas para sair", e)
            return false
        }
        val depois = casa.semMembro(uid)
        return confirmar("sair da casa") { lote ->
            lote.update(casas().document(casa.id), mapOf("membros" to depois.membros, "donoId" to depois.donoId))
            lote.update(firestore.collection(USUARIOS).document(uid), "casaAtivaId", proxima)
        }
    }

    override suspend fun remover(casa: Casa, uid: String): Boolean = confirmar("remover membro") { lote ->
        lote.update(casas().document(casa.id), "membros", listOf(uid))
    }

    override suspend fun corrigirCasaAtiva(uid: String, casaId: String): Boolean = try {
        val refUsuario = firestore.collection(USUARIOS).document(uid)
        // Quem saiu pelo app já trocou casaAtivaId no mesmo lote: não há o que corrigir.
        val ativaAgora = refUsuario.get(Source.SERVER).await().getString("casaAtivaId")
        val minhas = if (ativaAgora == casaId) minhasCasas(uid) else listOf(casaId)
        if (casaId in minhas) {
            false
        } else {
            val proxima = proximaCasaAtiva(minhas, saindoDe = casaId)
            withTimeout(ESPERA_SERVIDOR_MS) {
                refUsuario.update("casaAtivaId", proxima).await()
            }
            true
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Não conferiu a casa ativa", e)
        false
    }

    override fun observarAcesso(casaId: String): Flow<Boolean> = callbackFlow {
        val registro = casas().document(casaId).addSnapshotListener { foto, erro ->
            when {
                erro != null -> close(erro)
                foto != null && !foto.metadata.isFromCache -> trySend(true)
            }
        }
        awaitClose { registro.remove() }
    }
        // Logo depois de entrar, o listener pode chegar ao servidor antes da gravação.
        .tentarDeNovoSeNegado()
        .catch { erro ->
            if ((erro as? FirebaseFirestoreException)?.code == Code.PERMISSION_DENIED) emit(false)
        }
        .distinctUntilChanged()

    /** As casas das quais a pessoa é membro, segundo o servidor. */
    private suspend fun minhasCasas(uid: String): List<String> =
        casas().whereArrayContains("membros", uid).get(Source.SERVER).await().documents.map { it.id }

    private suspend fun jaEMembro(casaId: String, uid: String): Boolean = try {
        val membros = casas().document(casaId).get(Source.SERVER).await().get("membros") as? List<*>
        membros?.contains(uid) == true
    } catch (e: FirebaseFirestoreException) {
        // Quem não é membro não lê a casa: as regras negam.
        if (e.code == Code.PERMISSION_DENIED) false else throw e
    }

    /** Monta o lote, manda e espera o servidor. Devolve false se recusou, deu erro ou demorou. */
    private suspend fun confirmar(oQue: String, montar: (WriteBatch) -> Unit): Boolean = try {
        val lote = firestore.batch()
        montar(lote)
        withTimeout(ESPERA_SERVIDOR_MS) { lote.commit().await() }
        true
    } catch (e: TimeoutCancellationException) {
        Log.w(TAG, "Demorou: $oQue", e)
        false
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Não gravou: $oQue", e)
        false
    }

    private fun casas() = firestore.collection(CASAS)
    private fun convites() = firestore.collection(CONVITES)

    private companion object {
        const val CASAS = "casas"
        const val CONVITES = "convites"
        const val USUARIOS = "usuarios"
    }
}

private fun DocumentSnapshot.paraConvite(): Convite? {
    if (!exists()) return null
    return Convite(
        codigo = id,
        casaId = getString("casaId") ?: return null,
        criadoPor = getString("criadoPor") ?: return null,
        expiraEm = getTimestamp("expiraEm")?.toInstant() ?: return null,
    )
}
