package com.ketlinolliveira.meular.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.CargaCasa
import com.ketlinolliveira.meular.dados.RepositorioCasa
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogo
import com.ketlinolliveira.meular.dados.observarCasaAtiva
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Catalogo
import com.ketlinolliveira.meular.dominio.Plano
import com.ketlinolliveira.meular.dominio.RefazerPlano
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Uf
import com.ketlinolliveira.meular.dominio.Usuario
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface EstadoPerfil {
    data object Carregando : EstadoPerfil
    data object Erro : EstadoPerfil
    data class Pronto(
        val usuario: Usuario,
        val casa: Casa,
        /** false enquanto todos os fatores dos estados forem 1,00: trocar de estado não muda preço. */
        val precosVariamPorEstado: Boolean,
    ) : EstadoPerfil
}

@HiltViewModel
class PerfilViewModel @Inject constructor(
    private val conta: RepositorioConta,
    private val casas: RepositorioCasa,
    private val catalogos: RepositorioCatalogo,
) : ViewModel() {

    private val catalogo = MutableStateFlow<Catalogo?>(null)
    private val carga: StateFlow<CargaCasa> =
        observarCasaAtiva(conta, casas).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CargaCasa.Carregando)

    val estado: StateFlow<EstadoPerfil> = combine(carga, catalogo) { c, cat ->
        when (c) {
            CargaCasa.Carregando -> EstadoPerfil.Carregando
            CargaCasa.Erro -> EstadoPerfil.Erro
            is CargaCasa.Pronta -> EstadoPerfil.Pronto(c.usuario, c.dados.casa, cat?.precosVariamPorEstado ?: false)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoPerfil.Carregando)

    init {
        viewModelScope.launch { catalogo.value = catalogos.catalogo() }
    }

    /** Muda o estado e recalcula só os preços estimados, num lote. Preço editado, compras e o resto ficam. */
    fun mudarUf(uf: Uf) {
        val dados = (carga.value as? CargaCasa.Pronta)?.dados ?: return
        val cat = catalogo.value ?: return
        val uid = (conta.sessaoAtual as? Sessao.Logado)?.uid ?: return
        if (dados.casa.uf == uf.name) return
        val itens = RefazerPlano.recalcularEstimados(dados.itens, uf.name, cat)
        casas.aplicarPlano(dados, dados.casa.copy(uf = uf.name), Plano(dados.comodos, itens), uid)
    }

    fun sair() = conta.sair()
}
