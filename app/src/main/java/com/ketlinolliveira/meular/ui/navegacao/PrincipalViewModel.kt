package com.ketlinolliveira.meular.ui.navegacao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.SincronizadorLista
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import javax.inject.Inject

/** Vive enquanto a parte principal do app (as abas) está aberta. */
@HiltViewModel
class PrincipalViewModel @Inject constructor(sincronizador: SincronizadorLista) : ViewModel() {
    init {
        // Tira da lista de presentes o que saiu de FALTA, mesmo com a tela da lista fechada.
        sincronizador.acompanhar().launchIn(viewModelScope)
    }
}
