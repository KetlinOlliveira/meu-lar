package com.ketlinolliveira.meular.ui.convite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.BuildConfig
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dados.CargaCasa
import com.ketlinolliveira.meular.dados.RepositorioCasa
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.RepositorioMembros
import com.ketlinolliveira.meular.dados.observarCasaAtiva
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Convite
import com.ketlinolliveira.meular.dominio.RegrasConvite
import com.ketlinolliveira.meular.dominio.outroMembro
import com.ketlinolliveira.meular.dominio.valeEm
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

sealed interface EstadoJuntos {
    data object Carregando : EstadoJuntos
    data object Erro : EstadoJuntos
    data class Pronto(
        val uid: String,
        val casa: Casa,
        /** Nome da outra pessoa da casa. null quando não há outra pessoa ou ela não tem nome. */
        val nomeOutro: String?,
        /** O convite ainda válido desta casa, ou null. */
        val convite: Convite?,
        val link: String?,
    ) : EstadoJuntos
}

/** O que a tela faz agora, para travar os botões e mostrar o erro. */
data class AcaoJuntos(val ocupado: Boolean = false, val erro: Int? = null)

@HiltViewModel
class JuntosViewModel @Inject constructor(
    private val conta: RepositorioConta,
    casas: RepositorioCasa,
    private val membros: RepositorioMembros,
    private val relogio: Clock,
) : ViewModel() {

    private val carga = observarCasaAtiva(conta, casas)

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<EstadoJuntos> = carga.flatMapLatest { c ->
        when (c) {
            CargaCasa.Carregando -> flowOf(EstadoJuntos.Carregando)
            CargaCasa.Erro -> flowOf(EstadoJuntos.Erro)
            is CargaCasa.Pronta -> {
                val casa = c.dados.casa
                val uid = c.usuario.uid
                combine(nomeDe(casa.outroMembro(uid)), conviteDe(casa)) { nome, convite ->
                    EstadoJuntos.Pronto(
                        uid = uid,
                        casa = casa,
                        nomeOutro = nome,
                        convite = convite,
                        link = convite?.let { RegrasConvite.link(BuildConfig.HOST_PAGINA, it.codigo) },
                    )
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoJuntos.Carregando)

    private val _acao = MutableStateFlow(AcaoJuntos())
    val acao: StateFlow<AcaoJuntos> = _acao.asStateFlow()

    private fun nomeDe(uid: String?): Flow<String?> =
        if (uid == null) flowOf(null) else conta.observarUsuario(uid).map { it?.nome }.distinctUntilChanged()

    private fun conviteDe(casa: Casa): Flow<Convite?> {
        val codigo = casa.ultimoConvite ?: return flowOf(null)
        return membros.observarConvite(codigo).map { convite ->
            convite?.takeIf { it.casaId == casa.id && it.valeEm(relogio.instant()) }
        }
    }

    fun criarConvite() = executar(R.string.juntos_erro_criar) { pronto ->
        membros.criarConvite(pronto.casa, pronto.uid)
    }

    fun cancelarConvite() = executar { pronto -> membros.cancelarConvite(pronto.casa) }

    fun sair() = executar { pronto -> membros.sair(pronto.casa, pronto.uid) }

    fun remover() = executar { pronto -> membros.remover(pronto.casa, pronto.uid) }

    fun erroVisto() = _acao.value.let { _acao.value = it.copy(erro = null) }

    private fun executar(
        erro: Int = R.string.juntos_erro_gravar,
        acao: suspend (EstadoJuntos.Pronto) -> Boolean,
    ) {
        val pronto = estado.value as? EstadoJuntos.Pronto ?: return
        if (_acao.value.ocupado) return
        _acao.value = AcaoJuntos(ocupado = true)
        viewModelScope.launch {
            val deuCerto = acao(pronto)
            _acao.value = AcaoJuntos(erro = if (deuCerto) null else erro)
        }
    }
}
