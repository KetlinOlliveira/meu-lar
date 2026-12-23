package com.ketlinolliveira.meular.ui.recuperarsenha

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dominio.ErroCampo
import com.ketlinolliveira.meular.dominio.ErroConta
import com.ketlinolliveira.meular.dominio.ValidacaoConta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EstadoRecuperarSenha(
    val email: String = "",
    val erroEmail: ErroCampo? = null,
    val erroConta: ErroConta? = null,
    val carregando: Boolean = false,
    /** E-mail para o qual o link foi pedido. null enquanto não pediu. */
    val enviadoPara: String? = null,
)

@HiltViewModel
class RecuperarSenhaViewModel @Inject constructor(
    private val repositorio: RepositorioConta,
    salvo: SavedStateHandle,
) : ViewModel() {

    // Vem preenchido com o e-mail que a pessoa já tinha digitado na tela de entrar.
    private val _estado = MutableStateFlow(EstadoRecuperarSenha(email = salvo.get<String>(ARG_EMAIL).orEmpty()))
    val estado: StateFlow<EstadoRecuperarSenha> = _estado.asStateFlow()

    fun mudarEmail(valor: String) = _estado.update {
        it.copy(email = valor, erroEmail = null, erroConta = null, enviadoPara = null)
    }

    fun enviar() {
        val atual = _estado.value
        if (atual.carregando) return
        val erro = ValidacaoConta.validarEmail(atual.email)
        if (erro != null) {
            _estado.update { it.copy(erroEmail = erro) }
            return
        }
        _estado.update { it.copy(carregando = true, erroConta = null, enviadoPara = null) }
        viewModelScope.launch {
            val erroConta = repositorio.recuperarSenha(atual.email)
            _estado.update {
                it.copy(
                    carregando = false,
                    erroConta = erroConta,
                    enviadoPara = if (erroConta == null) atual.email.trim() else null,
                )
            }
        }
    }

    companion object {
        const val ARG_EMAIL = "email"
    }
}
