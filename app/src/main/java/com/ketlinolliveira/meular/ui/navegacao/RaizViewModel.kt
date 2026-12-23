package com.ketlinolliveira.meular.ui.navegacao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dominio.Sessao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** O que o app mostra agora. */
sealed interface EstadoRaiz {
    /** Logado, esperando usuarios/{uid} para saber se já tem casa. */
    data object Carregando : EstadoRaiz
    data object Deslogado : EstadoRaiz
    /** Ainda não tem plano: vai para o questionário. */
    data class SemCasa(val uid: String) : EstadoRaiz
    data class ComCasa(val uid: String, val casaId: String) : EstadoRaiz
}

@HiltViewModel
class RaizViewModel @Inject constructor(
    private val repositorio: RepositorioConta,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<EstadoRaiz> = repositorio.sessao
        .onEach { sessao ->
            // A cada abertura (ou login) confere se usuarios/{uid} existe.
            // É aqui que o app se recupera de um cadastro que não gravou o documento.
            if (sessao is Sessao.Logado) viewModelScope.launch { repositorio.garantirDocumentoUsuario() }
        }
        .flatMapLatest { sessao ->
            when (sessao) {
                Sessao.Deslogado -> flowOf(EstadoRaiz.Deslogado)
                is Sessao.Logado -> repositorio.observarUsuario(sessao.uid)
                    .map { usuario ->
                        val casaId = usuario?.casaAtivaId
                        if (casaId == null) EstadoRaiz.SemCasa(sessao.uid) else EstadoRaiz.ComCasa(sessao.uid, casaId)
                    }
                    .onStart { emit(EstadoRaiz.Carregando) }
            }
        }
        .distinctUntilChanged()
        // Quem não está logado vê a tela de entrar na hora, sem piscar.
        .stateIn(viewModelScope, SharingStarted.Eagerly, estadoInicial())

    private fun estadoInicial(): EstadoRaiz =
        if (repositorio.sessaoAtual is Sessao.Logado) EstadoRaiz.Carregando else EstadoRaiz.Deslogado
}
