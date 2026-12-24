package com.ketlinolliveira.meular.ui.navegacao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.ConvitePendente
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.RepositorioMembros
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.ui.abertura.RelogioAbertura
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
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
    private val membros: RepositorioMembros,
    convitePendente: ConvitePendente,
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

    /** Código do convite esperando resposta (veio pelo link ou foi digitado no Perfil). */
    val convite: StateFlow<String?> = convitePendente.codigo

    /**
     * A abertura passa uma vez por início do app. Fica em memória comum, de propósito:
     * girar a tela não repete, e o app encerrado em segundo plano mostra de novo.
     */
    var aberturaTerminada = false

    /** Onde a abertura está, para girar a tela no meio dela não recomeçar. */
    val relogioAbertura = RelogioAbertura()

    private val _removida = MutableStateFlow(false)

    /** A outra pessoa tirou esta da casa: a tela avisa uma vez. */
    val removida: StateFlow<Boolean> = _removida.asStateFlow()

    init {
        // Quem foi removida continua com casaAtivaId apontando para a casa que não lê mais.
        // Quando as regras passam a negar, troca para outra casa dela (ou o questionário) e avisa.
        @OptIn(ExperimentalCoroutinesApi::class)
        estado.flatMapLatest { atual ->
            if (atual !is EstadoRaiz.ComCasa) emptyFlow()
            else membros.observarAcesso(atual.casaId).filter { !it }.map { atual }
        }.onEach { atual ->
            if (membros.corrigirCasaAtiva(atual.uid, atual.casaId)) _removida.value = true
        }.launchIn(viewModelScope)
    }

    fun avisoRemovidaVisto() {
        _removida.value = false
    }

    private fun estadoInicial(): EstadoRaiz =
        if (repositorio.sessaoAtual is Sessao.Logado) EstadoRaiz.Carregando else EstadoRaiz.Deslogado
}
