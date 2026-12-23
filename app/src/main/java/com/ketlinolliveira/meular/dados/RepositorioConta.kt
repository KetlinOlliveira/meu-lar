package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.ErroConta
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Usuario
import kotlinx.coroutines.flow.Flow

/**
 * Conta e login. A tela fala com isto (pelo ViewModel), nunca com o Firebase.
 * As funções de ação devolvem null quando deu certo, ou o erro para mostrar.
 */
interface RepositorioConta {
    /** Sessão no instante da chamada, sem esperar nada. */
    val sessaoAtual: Sessao

    /** Muda quando a pessoa entra ou sai. A sessão sobrevive ao fechar o app. */
    val sessao: Flow<Sessao>

    suspend fun entrar(email: String, senha: String): ErroConta?

    /** Cria a conta e o documento usuarios/{uid}. Falha só do documento não impede o cadastro. */
    suspend fun criarConta(nome: String, email: String, senha: String): ErroConta?

    suspend fun recuperarSenha(email: String): ErroConta?

    /** Cria usuarios/{uid} se faltar (cadastro que caiu no meio). Chamado a cada abertura logada. */
    suspend fun garantirDocumentoUsuario()

    fun observarUsuario(uid: String): Flow<Usuario?>

    fun sair()
}
