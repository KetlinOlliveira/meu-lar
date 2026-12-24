package com.ketlinolliveira.meular.ui.convite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.ConvitePendente
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.RepositorioMembros
import com.ketlinolliveira.meular.dominio.ResultadoConvite
import com.ketlinolliveira.meular.dominio.Sessao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EstadoAceitar(
    val enviando: Boolean = false,
    /** O motivo da última tentativa que não deu certo. */
    val erro: ResultadoConvite? = null,
)

@HiltViewModel
class AceitarConviteViewModel @Inject constructor(
    private val conta: RepositorioConta,
    private val membros: RepositorioMembros,
    private val pendente: ConvitePendente,
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoAceitar())
    val estado: StateFlow<EstadoAceitar> = _estado.asStateFlow()

    fun aceitar(codigo: String) {
        val uid = (conta.sessaoAtual as? Sessao.Logado)?.uid ?: return
        if (_estado.value.enviando) return
        _estado.value = EstadoAceitar(enviando = true)
        viewModelScope.launch {
            val resultado = membros.aceitarConvite(codigo, uid)
            if (resultado == ResultadoConvite.ACEITO) {
                // casaAtivaId já aponta para a casa nova: a raiz troca de tela sozinha.
                pendente.esquecer()
                _estado.value = EstadoAceitar()
            } else {
                _estado.update { EstadoAceitar(erro = resultado) }
            }
        }
    }

    fun recusar() {
        pendente.esquecer()
        _estado.value = EstadoAceitar()
    }
}
