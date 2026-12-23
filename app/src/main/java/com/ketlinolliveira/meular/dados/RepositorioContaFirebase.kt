package com.ketlinolliveira.meular.dados

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.ketlinolliveira.meular.dominio.ErroConta
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Usuario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "RepositorioConta"
private const val USUARIOS = "usuarios"

/** Espera máxima pela gravação do documento no cadastro. Depois disso, a recuperação assume. */
private const val ESPERA_DOCUMENTO_MS = 10_000L

@Singleton
class RepositorioContaFirebase @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : RepositorioConta {

    override val sessaoAtual: Sessao get() = auth.currentUser.paraSessao()

    override val sessao: Flow<Sessao> = callbackFlow {
        val ouvinte = FirebaseAuth.AuthStateListener { trySend(it.currentUser.paraSessao()) }
        auth.addAuthStateListener(ouvinte) // o Firebase já avisa o estado atual ao registrar
        awaitClose { auth.removeAuthStateListener(ouvinte) }
    }.distinctUntilChanged()

    override suspend fun entrar(email: String, senha: String): ErroConta? = tentar {
        auth.signInWithEmailAndPassword(email.trim(), senha).await()
    }

    override suspend fun criarConta(nome: String, email: String, senha: String): ErroConta? = tentar {
        val usuario = auth.createUserWithEmailAndPassword(email.trim(), senha).await().user
            ?: return@tentar
        val nomeLimpo = nome.trim()

        // O nome também fica no perfil do Auth: se a gravação abaixo falhar,
        // a recuperação na próxima abertura ainda sabe o nome.
        try {
            usuario.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(nomeLimpo).build()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Não gravou o nome no perfil do Auth", e)
        }

        // A conta já existe. Se o documento não for gravado agora, garantirDocumentoUsuario resolve depois.
        try {
            val gravou = withTimeoutOrNull(ESPERA_DOCUMENTO_MS) {
                documento(usuario.uid).set(dadosNovoUsuario(nomeLimpo, usuario)).await()
            }
            if (gravou == null) Log.w(TAG, "Documento do usuário demorou; fica para a próxima abertura")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Não gravou usuarios/{uid}; fica para a próxima abertura", e)
        }
    }

    override suspend fun recuperarSenha(email: String): ErroConta? = tentar {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    override suspend fun garantirDocumentoUsuario() {
        val usuario = auth.currentUser ?: return
        try {
            // Transação: se o cadastro gravar ao mesmo tempo, ela relê e não sobrescreve.
            firestore.runTransaction { transacao ->
                val ref = documento(usuario.uid)
                if (!transacao.get(ref).exists()) {
                    transacao.set(ref, dadosNovoUsuario(usuario.displayName?.trim()?.ifEmpty { null }, usuario))
                }
            }.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sem internet, por exemplo. Tenta de novo na próxima abertura.
            Log.w(TAG, "Não conseguiu conferir usuarios/{uid}", e)
        }
    }

    override fun observarUsuario(uid: String): Flow<Usuario?> = callbackFlow {
        val registro = documento(uid).addSnapshotListener { foto, erro ->
            if (erro != null) {
                // Acontece ao sair da conta: as regras passam a negar a leitura.
                trySend(null)
                return@addSnapshotListener
            }
            // Documento que falta só no cache (aparelho novo, ainda sem resposta do servidor):
            // espera o servidor, para não mandar ao questionário quem já tem casa.
            if (foto != null && !foto.exists() && foto.metadata.isFromCache) return@addSnapshotListener
            trySend(foto?.paraUsuario())
        }
        awaitClose { registro.remove() }
    }

    override fun sair() = auth.signOut()

    private fun documento(uid: String) = firestore.collection(USUARIOS).document(uid)

    /** Campos exatamente como as regras exigem na criação. */
    private fun dadosNovoUsuario(nome: String?, usuario: FirebaseUser): Map<String, Any?> = mapOf(
        "nome" to nome,
        "email" to usuario.email, // o mesmo e-mail do token, que as regras conferem
        "casaAtivaId" to null,
    )

    private inline fun tentar(acao: () -> Unit): ErroConta? = try {
        acao()
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Falha de conta", e)
        e.paraErroConta()
    }
}

private fun FirebaseUser?.paraSessao(): Sessao =
    if (this == null || isAnonymous) Sessao.Deslogado else Sessao.Logado(uid, email.orEmpty())

private fun DocumentSnapshot.paraUsuario(): Usuario? = if (!exists()) null else Usuario(
    uid = id,
    nome = getString("nome"),
    email = getString("email").orEmpty(),
    casaAtivaId = getString("casaAtivaId"),
)

/** A ordem importa: senha fraca é um tipo de credencial inválida. */
internal fun Exception.paraErroConta(): ErroConta = when (this) {
    is FirebaseAuthWeakPasswordException -> ErroConta.SENHA_FRACA
    is FirebaseAuthUserCollisionException -> ErroConta.EMAIL_EM_USO
    is FirebaseAuthInvalidUserException -> ErroConta.DADOS_INCORRETOS
    is FirebaseAuthInvalidCredentialsException ->
        if (errorCode == "ERROR_INVALID_EMAIL") ErroConta.EMAIL_INVALIDO else ErroConta.DADOS_INCORRETOS
    is FirebaseNetworkException -> ErroConta.SEM_INTERNET
    is FirebaseTooManyRequestsException -> ErroConta.MUITAS_TENTATIVAS
    else -> ErroConta.DESCONHECIDO
}
