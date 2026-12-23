package com.ketlinolliveira.meular.ui.lista

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.CargaCasa
import com.ketlinolliveira.meular.dados.RepositorioCasa
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.RepositorioLista
import com.ketlinolliveira.meular.dados.observarCasaAtiva
import com.ketlinolliveira.meular.dados.tentarDeNovoSeNegado
import com.ketlinolliveira.meular.dominio.AcoesItem
import com.ketlinolliveira.meular.dominio.Contribuicao
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.ItemLista
import com.ketlinolliveira.meular.dominio.Lista
import com.ketlinolliveira.meular.dominio.ListaCompleta
import com.ketlinolliveira.meular.dominio.Reserva
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.SituacaoContribuicao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import javax.inject.Inject

/** O que a tela da lista de presentes mostra. */
sealed interface EstadoLista {
    data object Carregando : EstadoLista
    data object Erro : EstadoLista

    /** A casa ainda não tem lista: a tela explica e oferece criar. */
    data object SemLista : EstadoLista
    data class Pronta(val tela: TelaLista) : EstadoLista
}

/** Uma reserva com o item da lista e se o presente já chegou (o item da casa saiu de FALTA). */
data class ReservaNaTela(val item: ItemLista, val reserva: Reserva, val recebido: Boolean)

data class TelaLista(
    val lista: Lista,
    val itens: List<ItemLista>,
    val reservas: List<ReservaNaTela>,
    /** Esperando os donos conferirem no extrato. */
    val informadas: List<Contribuicao>,
    val confirmadas: List<Contribuicao>,
    val jaGuardadoCentavos: Long,
) {
    val disponiveis: Int get() = itens.count { !it.reservado }
    val totalConfirmadoCentavos: Long get() = confirmadas.sumOf { it.valorCentavos }
}

@HiltViewModel
class ListaViewModel @Inject constructor(
    private val conta: RepositorioConta,
    private val casas: RepositorioCasa,
    private val listas: RepositorioLista,
    private val relogio: Clock,
) : ViewModel() {

    private val tentativa = MutableStateFlow(0)

    /** Gravação recusada pelo servidor, na casa ou na lista. */
    val falhas: Flow<Unit> = merge(casas.falhasDeGravacao, listas.falhasDeGravacao)

    private var casaId: String? = null
    private var itensCasa: List<Item> = emptyList()
    private var ultima: TelaLista? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<EstadoLista> = tentativa
        .flatMapLatest { observarCasaAtiva(conta, casas) }
        .flatMapLatest { carga ->
            when (carga) {
                CargaCasa.Carregando -> flowOf(EstadoLista.Carregando)
                CargaCasa.Erro -> flowOf(EstadoLista.Erro)
                is CargaCasa.Pronta -> {
                    casaId = carga.casaId
                    itensCasa = carga.dados.itens
                    val slug = carga.dados.casa.listaSlug
                    if (slug == null) {
                        flowOf(EstadoLista.SemLista)
                    } else {
                        listas.observarLista(slug).tentarDeNovoSeNegado()
                            .map { completa -> completa?.let { EstadoLista.Pronta(montar(it, carga)) } ?: EstadoLista.Carregando }
                            .catch { emit(EstadoLista.Erro) }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoLista.Carregando)

    fun tentarDeNovo() {
        tentativa.value++
    }

    fun pausar() = mudarLista { it.copy(ativa = false) }

    fun reabrir() = mudarLista { it.copy(ativa = true) }

    /** O item volta a ficar disponível na página. */
    fun cancelarReserva(itemId: String) {
        val tela = ultima ?: return
        if (tela.reservas.none { it.item.id == itemId }) return
        listas.cancelarReserva(tela.lista.slug, itemId)
    }

    /** O presente chegou: o item da casa vira "já tenho". A reserva fica, para lembrar quem deu. */
    fun recebemos(itemId: String) {
        val id = casaId ?: return
        val uid = (conta.sessaoAtual as? Sessao.Logado)?.uid ?: return
        val item = itensCasa.firstOrNull { it.id == itemId } ?: return
        if (item.situacao != Situacao.FALTA) return
        val mudanca = AcoesItem.jaTenho(item, relogio.instant(), uid)
        casas.salvarItem(id, item, mudanca.item, mudanca.descontoCentavos, uid)
    }

    /**
     * Confirma depois de conferir o extrato. somar = true põe o valor no guardado, no mesmo lote:
     * só uma contribuição INFORMADA pode ser confirmada, então o valor não entra duas vezes.
     */
    fun confirmar(contribuicaoId: String, somar: Boolean) {
        val tela = ultima ?: return
        val id = casaId ?: return
        val contribuicao = tela.informadas.firstOrNull { it.id == contribuicaoId } ?: return
        listas.confirmarContribuicao(
            slug = tela.lista.slug,
            contribuicaoId = contribuicao.id,
            casaId = id,
            somarAoGuardadoCentavos = if (somar) contribuicao.valorCentavos else null,
        )
    }

    private fun mudarLista(mudar: (Lista) -> Lista) {
        val antes = ultima?.lista ?: return
        listas.salvarLista(antes, mudar(antes))
    }

    private fun montar(completa: ListaCompleta, carga: CargaCasa.Pronta): TelaLista {
        val itensPorId = completa.itens.associateBy { it.id }
        val casaPorId = carga.dados.itens.associateBy { it.id }
        val reservas = completa.reservas.mapNotNull { reserva ->
            val item = itensPorId[reserva.itemId] ?: return@mapNotNull null
            val situacao = casaPorId[reserva.itemId]?.situacao
            ReservaNaTela(item, reserva, recebido = situacao != null && situacao != Situacao.FALTA)
        }.sortedWith(compareBy({ it.recebido }, { it.item.nome }))
        return TelaLista(
            lista = completa.lista,
            itens = completa.itens.sortedBy { it.nome },
            reservas = reservas,
            informadas = completa.contribuicoes.filter { it.situacao == SituacaoContribuicao.INFORMADA }.sortedBy { it.nome },
            confirmadas = completa.contribuicoes.filter { it.situacao == SituacaoContribuicao.CONFIRMADA }.sortedBy { it.nome },
            jaGuardadoCentavos = carga.dados.casa.jaGuardadoCentavos,
        ).also { ultima = it }
    }
}
