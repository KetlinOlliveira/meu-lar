package com.ketlinolliveira.meular.ui.navegacao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dominio.Sessao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Decide o que o app mostra: telas de conta ou as abas. */
@HiltViewModel
class RaizViewModel @Inject constructor(
    private val repositorio: RepositorioConta,
) : ViewModel() {

    val sessao: StateFlow<Sessao> = repositorio.sessao
        .onEach { sessao ->
            // A cada abertura (ou login) confere se usuarios/{uid} existe.
            // É aqui que o app se recupera de um cadastro que não gravou o documento.
            if (sessao is Sessao.Logado) viewModelScope.launch { repositorio.garantirDocumentoUsuario() }
        }
        // Começa já com a sessão salva no aparelho: quem está logado não vê a tela de entrar piscar.
        .stateIn(viewModelScope, SharingStarted.Eagerly, repositorio.sessaoAtual)
}
