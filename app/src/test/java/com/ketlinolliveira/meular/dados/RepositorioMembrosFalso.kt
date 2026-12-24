package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Convite
import com.ketlinolliveira.meular.dominio.ResultadoConvite
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

/** Repositório de mentira para testar ViewModels sem Firebase. */
class RepositorioMembrosFalso : RepositorioMembros {
    val convites = MutableStateFlow<Map<String, Convite>>(emptyMap())
    var proximoResultado = ResultadoConvite.ACEITO
    var deuCerto = true
    val aceitos = mutableListOf<Pair<String, String>>()
    val chamadas = mutableListOf<String>()

    /** casaId → acesso (true lê, false foi negado). Sem valor, não emite nada. */
    val acesso = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    var corrigirDevolve = true
    val corrigidas = mutableListOf<Pair<String, String>>()

    override fun observarConvite(codigo: String): Flow<Convite?> = convites.map { it[codigo] }

    override suspend fun criarConvite(casa: Casa, uid: String): Boolean = registrar("criar").let { deuCerto }
    override suspend fun cancelarConvite(casa: Casa): Boolean = registrar("cancelar").let { deuCerto }
    override suspend fun sair(casa: Casa, uid: String): Boolean = registrar("sair").let { deuCerto }
    override suspend fun remover(casa: Casa, uid: String): Boolean = registrar("remover").let { deuCerto }

    override suspend fun aceitarConvite(codigo: String, uid: String): ResultadoConvite {
        aceitos += codigo to uid
        return proximoResultado
    }

    override suspend fun corrigirCasaAtiva(uid: String, casaId: String): Boolean {
        corrigidas += uid to casaId
        return corrigirDevolve
    }

    override fun observarAcesso(casaId: String): Flow<Boolean> = acesso.map { it[casaId] }.filterNotNull()

    private fun registrar(acao: String) {
        chamadas += acao
    }
}

class ConvitePendenteFalso(inicial: String? = null) : ConvitePendente {
    private val atual = MutableStateFlow(inicial)
    override val codigo: StateFlow<String?> = atual.asStateFlow()
    override fun guardar(codigo: String) {
        atual.value = codigo
    }
    override fun esquecer() {
        atual.value = null
    }
}
