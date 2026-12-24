package com.ketlinolliveira.meular.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.CargaCasa
import com.ketlinolliveira.meular.dados.RepositorioCasa
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogo
import com.ketlinolliveira.meular.dados.observarCasaAtiva
import com.ketlinolliveira.meular.dominio.Calculos
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Catalogo
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.Previsao
import com.ketlinolliveira.meular.dominio.Progresso
import com.ketlinolliveira.meular.dominio.ResumoCasa
import com.ketlinolliveira.meular.dominio.Total
import com.ketlinolliveira.meular.ui.casa.AberturaCasa
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

sealed interface EstadoInicio {
    data object Carregando : EstadoInicio
    data object Erro : EstadoInicio
    data class Pronto(val tela: TelaInicio) : EstadoInicio
}

/** Um cômodo no Início: a porcentagem é de todos os itens válidos dele, de qualquer prioridade. */
data class ComodoInicio(val comodo: Comodo, val progresso: Progresso)

data class TelaInicio(
    val nome: String?,
    /** Essenciais resolvidos de válidos: "13% montada". */
    val progresso: Progresso,
    val faltaEssencial: Total,
    val previsaoEssencial: Previsao,
    /** null = a pessoa ainda não disse quanto guarda por mês. */
    val guardarPorMesCentavos: Long?,
    val jaGasto: Total,
    val faltaCasaInteira: Total,
    val previsaoCasaInteira: Previsao,
    val proximosPassos: List<Item>,
    val comodos: List<ComodoInicio>,
    val estimativaNacional: Boolean,
    /** A casa já tem duas pessoas planejando. */
    val aDois: Boolean = false,
) {
    /** Itens que ficaram de fora do custo da casa inteira por não ter preço. */
    val semPrecoCasaInteira: Int get() = jaGasto.semPreco + faltaCasaInteira.semPreco
}

@HiltViewModel
class InicioViewModel @Inject constructor(
    private val conta: RepositorioConta,
    private val casas: RepositorioCasa,
    private val catalogos: RepositorioCatalogo,
    private val relogio: Clock,
    private val abertura: AberturaCasa,
) : ViewModel() {

    private val tentativa = MutableStateFlow(0)
    private val catalogo = MutableStateFlow<Catalogo?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<EstadoInicio> = combine(
        tentativa.flatMapLatest { observarCasaAtiva(conta, casas) },
        catalogo,
    ) { carga, cat ->
        when (carga) {
            CargaCasa.Carregando -> EstadoInicio.Carregando
            CargaCasa.Erro -> EstadoInicio.Erro
            is CargaCasa.Pronta -> EstadoInicio.Pronto(montar(carga, cat))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoInicio.Carregando)

    init {
        viewModelScope.launch { catalogo.value = catalogos.catalogo() }
    }

    fun tentarDeNovo() {
        tentativa.value++
    }

    /** Pede para a aba Casa abrir o painel do item. A tela troca de aba em seguida. */
    fun abrirItem(item: Item) = abertura.abrir(item.comodoId, item.id)

    /** Pede para a aba Casa abrir o cômodo. */
    fun abrirComodo(comodoId: String) = abertura.abrir(comodoId)

    private fun montar(carga: CargaCasa.Pronta, cat: Catalogo?): TelaInicio {
        val (casa, comodos, itens) = carga.dados
        val hoje = LocalDate.now(relogio)
        val faltaEssencial = Calculos.faltaDoEssencial(itens)
        val faltaCasaInteira = Calculos.faltaCasaInteira(itens)
        return TelaInicio(
            nome = carga.usuario.nome,
            progresso = Calculos.progressoEssenciais(itens),
            faltaEssencial = faltaEssencial,
            previsaoEssencial = Calculos.preverMudanca(faltaEssencial, casa.jaGuardadoCentavos, casa.guardarPorMesCentavos, hoje),
            guardarPorMesCentavos = casa.guardarPorMesCentavos,
            jaGasto = Calculos.jaGasto(itens),
            faltaCasaInteira = faltaCasaInteira,
            previsaoCasaInteira = Calculos.preverMudanca(faltaCasaInteira, casa.jaGuardadoCentavos, casa.guardarPorMesCentavos, hoje),
            proximosPassos = Calculos.proximosPassos(itens),
            comodos = comodos.map { ComodoInicio(it, ResumoCasa.doComodo(itens, it.id).progresso) },
            estimativaNacional = cat?.ehEstimativaNacional(casa.uf) ?: true,
            aDois = casa.membros.size == Casa.MAXIMO_MEMBROS,
        )
    }
}
