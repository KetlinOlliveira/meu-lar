package com.ketlinolliveira.meular.ui.criarconta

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

data class EstadoCriarConta(
    val nome: String = "",
    val email: String = "",
    val senha: String = "",
    val erros: ErrosFormulario = ErrosFormulario(),
    val erroConta: ErroConta? = null,
    val carregando: Boolean = false,
)

@HiltViewModel
class CriarContaViewModel @Inject constructor(
    private val repositorio: RepositorioConta,
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoCriarConta())
    val estado: StateFlow<EstadoCriarConta> = _estado.asStateFlow()

    fun mudarNome(valor: String) = _estado.update {
        it.copy(nome = valor, erros = it.erros.copy(nome = null), erroConta = null)
    }

    fun mudarEmail(valor: String) = _estado.update {
        it.copy(email = valor, erros = it.erros.copy(email = null), erroConta = null)
    }

    fun mudarSenha(valor: String) = _estado.update {
        it.copy(senha = valor, erros = it.erros.copy(senha = null), erroConta = null)
    }

    fun criar() {
        val atual = _estado.value
        if (atual.carregando) return
        val erros = ValidacaoConta.validarCadastro(atual.nome, atual.email, atual.senha)
        if (erros.temErro) {
            _estado.update { it.copy(erros = erros) }
            return
        }
        _estado.update { it.copy(carregando = true, erroConta = null) }
        viewModelScope.launch {
            val erro = repositorio.criarConta(atual.nome, atual.email, atual.senha)
            _estado.update { it.copy(carregando = false, erroConta = erro) }
        }
    }
}
