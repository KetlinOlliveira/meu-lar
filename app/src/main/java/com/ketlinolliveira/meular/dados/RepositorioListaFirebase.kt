package com.ketlinolliveira.meular.dados

import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.WriteBatch
import com.ketlinolliveira.meular.dominio.Contribuicao
import com.ketlinolliveira.meular.dominio.ItemLista
import com.ketlinolliveira.meular.dominio.Lista
import com.ketlinolliveira.meular.dominio.ListaCompleta
import com.ketlinolliveira.meular.dominio.Pix
import com.ketlinolliveira.meular.dominio.RegrasLista
import com.ketlinolliveira.meular.dominio.Reserva
import com.ketlinolliveira.meular.dominio.SituacaoContribuicao
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "RepositorioLista"

@Singleton
class RepositorioListaFirebase @Inject constructor(
    private val firestore: FirebaseFirestore,
) : RepositorioLista {

    override val falhasDeGravacao = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override fun observarLista(slug: String): Flow<ListaCompleta?> {
        val ref = firestore.collection(LISTAS).document(slug)
        val lista = callbackFlow {
            val registro = ref.addSnapshotListener { foto, erro ->
                if (erro != null) {
                    close(erro)
                    return@addSnapshotListener
                }
                if (foto == null) return@addSnapshotListener
                // Acabou de ser criada neste aparelho e o cache ainda não tem: espera.
                if (!foto.exists() && foto.metadata.isFromCache) return@addSnapshotListener
                trySend(foto.paraLista())
            }
            awaitClose { registro.remove() }
        }
        val reservas = colecao(ref.collection(RESERVAS)) { it.paraReserva() }
        val contribuicoes = colecao(ref.collection(CONTRIBUICOES)) { it.paraContribuicao() }
        return combine(lista, observarItens(slug), reservas, contribuicoes) { l, itens, rs, cs ->
            l?.let { ListaCompleta(it, itens, rs, cs) }
        }
    }

    override fun observarItens(slug: String): Flow<List<ItemLista>> =
        colecao(firestore.collection(LISTAS).document(slug).collection(ITENS)) { it.paraItemLista() }

    override fun criarLista(lista: Lista, itens: List<ItemLista>) {
        check(itens.size + 2 <= LIMITE_LOTE) { "Itens demais para um lote: ${itens.size}" }
        val ref = firestore.collection(LISTAS).document(lista.slug)
        gravar { lote ->
            lote.set(ref, lista.paraFirestore())
            itens.forEach { lote.set(ref.collection(ITENS).document(it.id), it.paraFirestore()) }
            lote.update(firestore.collection(CASAS).document(lista.casaId), "listaSlug", lista.slug)
        }
    }

    override fun salvarLista(antes: Lista, depois: Lista) {
        val velhos = antes.paraFirestore()
        val mudou = depois.paraFirestore().filter { (campo, valor) -> velhos[campo] != valor }
        if (mudou.isEmpty()) return
        gravar { lote -> lote.update(firestore.collection(LISTAS).document(depois.slug), mudou) }
    }

    override fun adicionarItens(slug: String, itens: List<ItemLista>) {
        if (itens.isEmpty()) return
        check(itens.size <= LIMITE_LOTE) { "Itens demais para um lote: ${itens.size}" }
        val ref = firestore.collection(LISTAS).document(slug).collection(ITENS)
        gravar { lote -> itens.forEach { lote.set(ref.document(it.id), it.paraFirestore()) } }
    }

    override fun retirarItens(slug: String, ids: List<String>) {
        if (ids.isEmpty()) return
        val ref = firestore.collection(LISTAS).document(slug).collection(ITENS)
        ids.chunked(LIMITE_LOTE).forEach { parte ->
            gravar { lote -> parte.forEach { lote.delete(ref.document(it)) } }
        }
    }

    override fun cancelarReserva(slug: String, itemId: String) {
        val ref = firestore.collection(LISTAS).document(slug)
        gravar { lote ->
            lote.delete(ref.collection(RESERVAS).document(itemId))
            lote.update(ref.collection(ITENS).document(itemId), "reservado", false)
        }
    }

    override fun confirmarContribuicao(slug: String, contribuicaoId: String, casaId: String, somarAoGuardadoCentavos: Long?) {
        val ref = firestore.collection(LISTAS).document(slug).collection(CONTRIBUICOES).document(contribuicaoId)
        gravar { lote ->
            lote.update(ref, "situacao", SituacaoContribuicao.CONFIRMADA.name)
            if (somarAoGuardadoCentavos != null && somarAoGuardadoCentavos > 0) {
                lote.update(
                    firestore.collection(CASAS).document(casaId),
                    "jaGuardadoCentavos",
                    FieldValue.increment(somarAoGuardadoCentavos),
                )
            }
        }
    }

    private inline fun gravar(montar: (WriteBatch) -> Unit) {
        val lote = firestore.batch()
        montar(lote)
        lote.commit().addOnFailureListener { erro ->
            Log.w(TAG, "Gravação recusada", erro)
            falhasDeGravacao.tryEmit(Unit)
        }
    }

    private fun <T> colecao(consulta: Query, ler: (DocumentSnapshot) -> T?): Flow<List<T>> = callbackFlow {
        val registro = consulta.addSnapshotListener { foto, erro ->
            if (erro != null) {
                close(erro)
                return@addSnapshotListener
            }
            if (foto != null) trySend(foto.documents.mapNotNull(ler))
        }
        awaitClose { registro.remove() }
    }

    private companion object {
        const val LISTAS = "listas"
        const val ITENS = "itens"
        const val RESERVAS = "reservas"
        const val CONTRIBUICOES = "contribuicoes"
        const val CASAS = "casas"
        const val LIMITE_LOTE = 500
    }
}

// Leitura: documento estranho é ignorado (e anotado no log), em vez de derrubar a tela.

private inline fun <T> DocumentSnapshot.lerOuIgnorar(ler: DocumentSnapshot.() -> T): T? = try {
    ler()
} catch (e: Exception) {
    Log.w(TAG, "Documento ${reference.path} ignorado: ${e.message}")
    null
}

private fun DocumentSnapshot.paraLista(): Lista? = if (!exists()) null else lerOuIgnorar {
    val pix = get("pix") as Map<*, *>?
    Lista(
        slug = id,
        casaId = getString("casaId")!!,
        titulo = getString("titulo")!!,
        mensagem = getString("mensagem")!!,
        ativa = getBoolean("ativa")!!,
        pix = pix?.let { Pix(chave = it["chave"] as String, nome = it["nome"] as String, cidade = it["cidade"] as String) },
    )
}

private fun DocumentSnapshot.paraItemLista(): ItemLista? = lerOuIgnorar {
    ItemLista(
        id = id,
        nome = getString("nome")!!,
        icone = getString("icone") ?: RegrasLista.ICONE_PADRAO,
        precoCentavos = getLong("precoCentavos"),
        reservado = getBoolean("reservado") ?: false,
    )
}

private fun DocumentSnapshot.paraReserva(): Reserva? = lerOuIgnorar {
    Reserva(itemId = id, nome = getString("nome")!!, mensagem = getString("mensagem"), uid = getString("uid")!!)
}

private fun DocumentSnapshot.paraContribuicao(): Contribuicao? = lerOuIgnorar {
    Contribuicao(
        id = id,
        nome = getString("nome")!!,
        valorCentavos = getLong("valorCentavos")!!,
        mensagem = getString("mensagem"),
        situacao = SituacaoContribuicao.valueOf(getString("situacao")!!),
        uid = getString("uid")!!,
    )
}

// Campos exatamente como as regras exigem.

private fun Lista.paraFirestore(): Map<String, Any?> = mapOf(
    "casaId" to casaId,
    "titulo" to titulo,
    "mensagem" to mensagem,
    "ativa" to ativa,
    "pix" to pix?.let { mapOf("chave" to it.chave, "nome" to it.nome, "cidade" to it.cidade) },
)

private fun ItemLista.paraFirestore(): Map<String, Any?> = mapOf(
    "nome" to nome,
    "icone" to icone,
    "precoCentavos" to precoCentavos,
    "reservado" to reservado,
)
