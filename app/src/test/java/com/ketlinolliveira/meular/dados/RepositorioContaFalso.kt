package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.ErroConta
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Repositório de mentira para testar ViewModels sem Firebase. */
class RepositorioContaFalso(sessaoInicial: Sessao = Sessao.Deslogado) : RepositorioConta {
    val estadoSessao = MutableStateFlow(sessaoInicial)
    var proximoErro: ErroConta? = null
    var chamadasEntrar = 0
    var chamadasCriar = 0
    var chamadasGarantir = 0

    /** usuarios/{uid} de cada pessoa. Quem não está aqui não tem documento. */
    val usuarios = MutableStateFlow<Map<String, Usuario>>(emptyMap())

    override val sessaoAtual: Sessao get() = estadoSessao.value
    override val sessao: Flow<Sessao> = estadoSessao

    override suspend fun entrar(email: String, senha: String): ErroConta? {
        chamadasEntrar++
        return proximoErro
    }

    override suspend fun criarConta(nome: String, email: String, senha: String): ErroConta? {
        chamadasCriar++
        return proximoErro
    }

    override suspend fun recuperarSenha(email: String): ErroConta? = proximoErro

    override suspend fun garantirDocumentoUsuario() {
        chamadasGarantir++
    }

    override fun observarUsuario(uid: String): Flow<Usuario?> = usuarios.map { it[uid] }

    override fun sair() {
        estadoSessao.value = Sessao.Deslogado
    }
}
