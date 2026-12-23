package com.ketlinolliveira.meular.ui.entrar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dominio.ErroConta
import com.ketlinolliveira.meular.dominio.ErrosFormulario
import com.ketlinolliveira.meular.dominio.ValidacaoConta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EstadoEntrar(
    val email: String = "",
    val senha: String = "",
    val erros: ErrosFormulario = ErrosFormulario(),
    val erroConta: ErroConta? = null,
    val carregando: Boolean = false,
)

@HiltViewModel
class EntrarViewModel @Inject constructor(
    private val repositorio: RepositorioConta,
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoEntrar())
    val estado: StateFlow<EstadoEntrar> = _estado.asStateFlow()

    fun mudarEmail(valor: String) = _estado.update {
        it.copy(email = valor, erros = it.erros.copy(email = null), erroConta = null)
    }

    fun mudarSenha(valor: String) = _estado.update {
        it.copy(senha = valor, erros = it.erros.copy(senha = null), erroConta = null)
    }

    /** Deu certo: a sessão muda e o app troca de tela sozinho. Deu errado: mostra o erro. */
    fun entrar() {
        val atual = _estado.value
        if (atual.carregando) return
        val erros = ValidacaoConta.validarEntrada(atual.email, atual.senha)
        if (erros.temErro) {
            _estado.update { it.copy(erros = erros) }
            return
        }
        _estado.update { it.copy(carregando = true, erroConta = null) }
        viewModelScope.launch {
            val erro = repositorio.entrar(atual.email, atual.senha)
            _estado.update { it.copy(carregando = false, erroConta = erro) }
        }
    }
}
