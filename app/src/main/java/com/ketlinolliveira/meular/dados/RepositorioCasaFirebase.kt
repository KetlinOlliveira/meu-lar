package com.ketlinolliveira.meular.dados

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.WriteBatch
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.CasaCompleta
import com.ketlinolliveira.meular.dominio.ComQuem
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Fase
import com.ketlinolliveira.meular.dominio.Imovel
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.Mobilia
import com.ketlinolliveira.meular.dominio.Origem
import com.ketlinolliveira.meular.dominio.Plano
import com.ketlinolliveira.meular.dominio.Pretende
import com.ketlinolliveira.meular.dominio.Prioridade
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.TipoImovel
import com.ketlinolliveira.meular.dominio.UsoQuarto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "RepositorioCasa"
private const val META = "metaCofrinhoCentavos"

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
        // Casa nova não tem meta: o campo só entra quando a pessoa define uma.
        lote.set(refCasa, casa.paraFirestore().filterNot { (campo, valor) -> campo == META && valor == null })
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

    override val falhasDeGravacao = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override fun observarCasa(casaId: String): Flow<CasaCompleta> {
        val refCasa = firestore.collection(CASAS).document(casaId)
        val casa = callbackFlow {
            val registro = refCasa.addSnapshotListener { foto, erro ->
                if (erro != null) {
                    close(erro)
                    return@addSnapshotListener
                }
                if (foto == null) return@addSnapshotListener
                // Sem internet e sem nada no cache: espera, em vez de dizer que a casa não existe.
                if (!foto.exists() && foto.metadata.isFromCache) return@addSnapshotListener
                val lida = foto.paraCasa()
                if (lida == null) close(IllegalStateException("Casa $casaId não encontrada ou com dados inválidos"))
                else trySend(lida)
            }
            awaitClose { registro.remove() }
        }
        val comodos = colecao(refCasa.collection(COMODOS).orderBy("ordem")) { it.paraComodo() }
        val itens = colecao(refCasa.collection(ITENS)) { it.paraItem() }
        return combine(casa, comodos, itens) { c, cs, its -> CasaCompleta(c, cs, its) }
    }

    override fun novoIdItem(casaId: String): String =
        firestore.collection(CASAS).document(casaId).collection(ITENS).document().id

    override fun novoIdComodo(casaId: String): String =
        firestore.collection(CASAS).document(casaId).collection(COMODOS).document().id

    override fun salvarItem(casaId: String, antes: Item?, depois: Item, descontoCentavos: Long, uid: String) {
        val refCasa = firestore.collection(CASAS).document(casaId)
        val refItem = refCasa.collection(ITENS).document(depois.id)
        val novos = depois.paraFirestore(uid)
        gravar { lote ->
            if (antes == null) {
                lote.set(refItem, novos)
            } else {
                // Só o que mudou: se a outra pessoa mexeu em outro campo ao mesmo tempo, nada se perde.
                val velhos = antes.paraFirestore(uid)
                val mudou = novos.filter { (campo, valor) -> velhos[campo] != valor } + ("atualizadoPor" to uid)
                lote.update(refItem, mudou)
            }
            // increment soma no servidor: funciona sem internet e com as duas pessoas mexendo.
            if (descontoCentavos != 0L) {
                lote.update(refCasa, "jaGuardadoCentavos", FieldValue.increment(-descontoCentavos))
            }
        }
    }

    override fun excluirItem(casaId: String, itemId: String) = gravar { lote ->
        lote.delete(firestore.collection(CASAS).document(casaId).collection(ITENS).document(itemId))
    }

    override fun salvarComodo(casaId: String, comodo: Comodo) = gravar { lote ->
        lote.set(firestore.collection(CASAS).document(casaId).collection(COMODOS).document(comodo.id), comodo.paraFirestore())
    }

    override fun removerComodo(casaId: String, comodoId: String, idsItens: List<String>) {
        check(idsItens.size + 1 <= LIMITE_LOTE) { "Cômodo com itens demais para um lote" }
        val refCasa = firestore.collection(CASAS).document(casaId)
        gravar { lote ->
            lote.delete(refCasa.collection(COMODOS).document(comodoId))
            idsItens.forEach { lote.delete(refCasa.collection(ITENS).document(it)) }
        }
    }

    override fun salvarCasa(antes: Casa, depois: Casa) {
        val mudou = diferenca(antes.paraFirestore(), depois.paraFirestore())
        if (mudou.isEmpty()) return
        gravar { lote -> lote.update(firestore.collection(CASAS).document(depois.id), mudou) }
    }

    override fun aplicarPlano(antes: CasaCompleta, casa: Casa, plano: Plano, uid: String) {
        val refCasa = firestore.collection(CASAS).document(casa.id)
        // O plano nunca mexe no guardado nem na meta do Cofrinho.
        val casaMudou = diferenca(antes.casa.paraFirestore(), casa.paraFirestore()) - "jaGuardadoCentavos" - META

        val comodosAntes = antes.comodos.associateBy { it.id }
        val comodosGravar = plano.comodos.filter { comodosAntes[it.id] != it }
        val comodosApagar = antes.comodos.map { it.id } - plano.comodos.map { it.id }.toSet()

        val itensAntes = antes.itens.associateBy { it.id }
        val itensNovos = plano.itens.filter { it.id !in itensAntes }
        val itensMudados = plano.itens.mapNotNull { depois ->
            val velho = itensAntes[depois.id] ?: return@mapNotNull null
            val mudou = diferenca(velho.paraFirestore(uid), depois.paraFirestore(uid))
            if (mudou.isEmpty()) null else depois.id to (mudou + ("atualizadoPor" to uid))
        }
        val itensApagar = antes.itens.map { it.id } - plano.itens.map { it.id }.toSet()

        val gravacoes = (if (casaMudou.isEmpty()) 0 else 1) + comodosGravar.size + comodosApagar.size +
            itensNovos.size + itensMudados.size + itensApagar.size
        if (gravacoes == 0) return
        check(gravacoes <= LIMITE_LOTE) { "Mudanças demais para um lote: $gravacoes gravações" }

        gravar { lote ->
            if (casaMudou.isNotEmpty()) lote.update(refCasa, casaMudou)
            comodosGravar.forEach { lote.set(refCasa.collection(COMODOS).document(it.id), it.paraFirestore()) }
            comodosApagar.forEach { lote.delete(refCasa.collection(COMODOS).document(it)) }
            itensNovos.forEach { lote.set(refCasa.collection(ITENS).document(it.id), it.paraFirestore(uid)) }
            itensMudados.forEach { (id, campos) -> lote.update(refCasa.collection(ITENS).document(id), campos) }
            itensApagar.forEach { lote.delete(refCasa.collection(ITENS).document(it)) }
        }
    }

    /** Só os campos que mudaram: se a outra pessoa mexeu em outro campo ao mesmo tempo, nada se perde. */
    private fun diferenca(antes: Map<String, Any?>, depois: Map<String, Any?>): Map<String, Any?> =
        depois.filter { (campo, valor) -> antes[campo] != valor }

    /** Monta o lote e manda, sem esperar o servidor. */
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
        const val CASAS = "casas"
        const val COMODOS = "comodos"
        const val ITENS = "itens"
        const val USUARIOS = "usuarios"
    }
}

// Leitura: documento com campo faltando ou valor desconhecido é ignorado (e anotado no log),
// em vez de derrubar a tela inteira.

private inline fun <reified E : Enum<E>> enumDe(valor: Any?): E? =
    (valor as? String)?.let { nome -> enumValues<E>().firstOrNull { it.name == nome } }

private fun DocumentSnapshot.centavos(campo: String): Long? = getLong(campo)

private inline fun <T> DocumentSnapshot.lerOuIgnorar(ler: DocumentSnapshot.() -> T): T? = try {
    ler()
} catch (e: Exception) {
    Log.w(TAG, "Documento ${reference.path} ignorado: ${e.message}")
    null
}

private fun DocumentSnapshot.paraCasa(): Casa? = if (!exists()) null else lerOuIgnorar {
    val imovel = get("imovel") as Map<*, *>
    Casa(
        id = id,
        donoId = getString("donoId")!!,
        membros = (get("membros") as List<*>).map { it as String },
        fase = enumDe<Fase>(get("fase"))!!,
        comQuem = enumDe<ComQuem>(get("comQuem"))!!,
        uf = getString("uf")!!,
        dataMudanca = getString("dataMudanca")?.let(LocalDate::parse),
        guardarPorMesCentavos = centavos("guardarPorMesCentavos"),
        jaGuardadoCentavos = centavos("jaGuardadoCentavos") ?: 0,
        ultimoConvite = getString("ultimoConvite"),
        imovel = Imovel(
            pretende = enumDe<Pretende>(imovel["pretende"])!!,
            tipo = enumDe<TipoImovel>(imovel["tipo"])!!,
            mobilia = enumDe<Mobilia>(imovel["mobilia"])!!,
            quartos = (imovel["quartos"] as Number).toInt(),
            banheiros = (imovel["banheiros"] as Number).toInt(),
            usoQuartos = (imovel["usoQuartos"] as List<*>).map { enumDe<UsoQuarto>(it)!! },
        ),
        listaSlug = getString("listaSlug"),
        metaCofrinhoCentavos = centavos(META),
    )
}

private fun DocumentSnapshot.paraComodo(): Comodo? = lerOuIgnorar {
    Comodo(id = id, tipo = getString("tipo")!!, nome = getString("nome")!!, ordem = getLong("ordem")!!.toInt())
}

private fun DocumentSnapshot.paraItem(): Item? = lerOuIgnorar {
    Item(
        id = id,
        comodoId = getString("comodoId")!!,
        catalogoId = getString("catalogoId"),
        nome = getString("nome")!!,
        prioridade = enumDe<Prioridade>(get("prioridade"))!!,
        ordem = getLong("ordem")!!.toInt(),
        situacao = enumDe<Situacao>(get("situacao"))!!,
        origem = enumDe<Origem>(get("origem"))!!,
        precoEstimadoCentavos = centavos("precoEstimadoCentavos"),
        precoEditadoCentavos = centavos("precoEditadoCentavos"),
        valorPagoCentavos = centavos("valorPagoCentavos"),
        descontadoDoGuardadoCentavos = centavos("descontadoDoGuardadoCentavos") ?: 0,
        resolvidoEm = getTimestamp("resolvidoEm")?.toInstant(),
        atualizadoPor = getString("atualizadoPor"),
    )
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
    "listaSlug" to listaSlug,
    META to metaCofrinhoCentavos,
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
