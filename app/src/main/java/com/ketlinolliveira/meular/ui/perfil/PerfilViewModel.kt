package com.ketlinolliveira.meular.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Usuario
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class PerfilViewModel @Inject constructor(
    private val repositorio: RepositorioConta,
) : ViewModel() {

    /** Dados de usuarios/{uid}. Enquanto o documento não chega, mostra o e-mail da sessão. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val usuario: StateFlow<Usuario?> = repositorio.sessao
        .flatMapLatest { sessao ->
            when (sessao) {
                Sessao.Deslogado -> flowOf(null)
                is Sessao.Logado -> repositorio.observarUsuario(sessao.uid).map { doc ->
                    doc ?: Usuario(sessao.uid, nome = null, email = sessao.email, casaAtivaId = null)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun sair() = repositorio.sair()
}
