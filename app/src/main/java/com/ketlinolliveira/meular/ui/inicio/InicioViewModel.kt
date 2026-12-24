package com.ketlinolliveira.meular.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.CargaCasa
import com.ketlinolliveira.meular.dados.PreferenciaDica
import com.ketlinolliveira.meular.dados.RepositorioCasa
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogo
import com.ketlinolliveira.meular.dados.observarCasaAtiva
import com.ketlinolliveira.meular.dominio.Calculos
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Catalogo
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.DicaGatinho
import com.ketlinolliveira.meular.dominio.EstadoPasso
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.Previsao
import com.ketlinolliveira.meular.dominio.Progresso
import com.ketlinolliveira.meular.dominio.ResumoCasa
import com.ketlinolliveira.meular.dominio.Total
import com.ketlinolliveira.meular.dominio.outroMembro
import com.ketlinolliveira.meular.ui.casa.AberturaCasa
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    /** A casa já tem duas pessoas planejando. */
    val aDois: Boolean,
    /** Nome da outra pessoa da casa. null quando não há outra pessoa ou ela não tem nome. */
    val nomeOutro: String?,
    /** Essenciais resolvidos de válidos: "13% montada". */
    val progresso: Progresso,
    val faltaEssencial: Total,
    val previsaoEssencial: Previsao,
    /** null = a pessoa ainda não disse quanto guarda por mês. */
    val guardarPorMesCentavos: Long?,
    val jaGasto: Total,
    val faltaCasaInteira: Total,
    val previsaoCasaInteira: Previsao,
    /** "1% paga". null quando não há nada gasto nem a gastar. */
    val porcentagemPaga: Int?,
    val proximosPassos: List<Item>,
    /** Na ordem da casa. */
    val comodos: List<ComodoInicio>,
    val estimativaNacional: Boolean,
    /** A casa já tem lista de presentes. */
    val temLista: Boolean,
    /** As falas do gatinho, com o que já foi feito. */
    val passosDica: List<EstadoPasso>,
    /** O balão do gatinho está aberto. */
    val dicaAberta: Boolean,
) {
    /** Itens que ficaram de fora do custo da casa inteira por não ter preço. */
    val semPrecoCasaInteira: Int get() = jaGasto.semPreco + faltaCasaInteira.semPreco

    /** Com tudo feito, o balão mostra só a frase final. */
    val dicaConcluida: Boolean get() = passosDica.all { it.feito }

    /** A fala que o balão mostra ao abrir: a primeira que falta. */
    val falaInicial: Int get() = DicaGatinho.primeiraQueFalta(passosDica) ?: 0
}

@HiltViewModel
class InicioViewModel @Inject constructor(
    private val conta: RepositorioConta,
    private val casas: RepositorioCasa,
    private val catalogos: RepositorioCatalogo,
    private val relogio: Clock,
    private val abertura: AberturaCasa,
    private val preferenciaDica: PreferenciaDica,
) : ViewModel() {

    private val tentativa = MutableStateFlow(0)
    private val catalogo = MutableStateFlow<Catalogo?>(null)

    // Se o balão está aberto, por casa. Decidido ao ver a casa pela primeira vez e depois só pelo X e pelo gato.
    private val dicaAberta = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private var casaAtualId: String? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val carga: Flow<CargaCasa> = tentativa
        .flatMapLatest { observarCasaAtiva(conta, casas) }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /** Nome da outra pessoa, como em Juntos. Só troca de leitura quando muda quem é a outra pessoa. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val nomeOutro: Flow<String?> = carga
        .map { c -> (c as? CargaCasa.Pronta)?.let { it.dados.casa.outroMembro(it.usuario.uid) } }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid == null) flowOf(null) else conta.observarUsuario(uid).map { it?.nome }.onStart { emit(null) }
        }

    val estado: StateFlow<EstadoInicio> = combine(carga, catalogo, nomeOutro, dicaAberta) { c, cat, outro, abertas ->
        when (c) {
            CargaCasa.Carregando -> EstadoInicio.Carregando
            CargaCasa.Erro -> EstadoInicio.Erro
            is CargaCasa.Pronta -> EstadoInicio.Pronto(montar(c, cat, outro, abertas))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoInicio.Carregando)

    init {
        viewModelScope.launch { catalogo.value = catalogos.catalogo() }
    }

    fun tentarDeNovo() {
        tentativa.value++
    }

    /** X do balão: fecha e lembra neste aparelho. */
    fun fecharDica() = mudarDica(aberta = false)

    /** Toque no gato com o balão fechado. */
    fun abrirDica() = mudarDica(aberta = true)

    private fun mudarDica(aberta: Boolean) {
        val casaId = casaAtualId ?: return
        preferenciaDica.guardar(casaId, fechada = !aberta)
        dicaAberta.update { it + (casaId to aberta) }
    }

    /** Pede para a aba Casa abrir o painel do item. A tela troca de aba em seguida. */
    fun abrirItem(item: Item) = abertura.abrir(item.comodoId, item.id)

    /** Pede para a aba Casa abrir o cômodo. */
    fun abrirComodo(comodoId: String) = abertura.abrir(comodoId)

    private fun montar(carga: CargaCasa.Pronta, cat: Catalogo?, nomeOutro: String?, abertas: Map<String, Boolean>): TelaInicio {
        val (casa, comodos, itens) = carga.dados
        val hoje = LocalDate.now(relogio)
        val faltaEssencial = Calculos.faltaDoEssencial(itens)
        val faltaCasaInteira = Calculos.faltaCasaInteira(itens)
        val jaGasto = Calculos.jaGasto(itens)
        val passos = DicaGatinho.passos(casa, itens)
        casaAtualId = casa.id
        // Primeira vez que esta casa aparece: decide pelos passos e pelo que ficou gravado no aparelho.
        // Depois disso, concluir o último passo com o balão aberto deixa a frase final até a pessoa fechar.
        val aberta = abertas[casa.id] ?: DicaGatinho.comecaAberta(passos, preferenciaDica.fechada(casa.id))
            .also { decidida -> dicaAberta.update { it + (casa.id to decidida) } }
        return TelaInicio(
            nome = carga.usuario.nome,
            aDois = casa.membros.size == Casa.MAXIMO_MEMBROS,
            nomeOutro = nomeOutro,
            progresso = Calculos.progressoEssenciais(itens),
            faltaEssencial = faltaEssencial,
            previsaoEssencial = Calculos.preverMudanca(faltaEssencial, casa.jaGuardadoCentavos, casa.guardarPorMesCentavos, hoje),
            guardarPorMesCentavos = casa.guardarPorMesCentavos,
            jaGasto = jaGasto,
            faltaCasaInteira = faltaCasaInteira,
            previsaoCasaInteira = Calculos.preverMudanca(faltaCasaInteira, casa.jaGuardadoCentavos, casa.guardarPorMesCentavos, hoje),
            porcentagemPaga = Calculos.porcentagemPaga(jaGasto, faltaCasaInteira),
            proximosPassos = Calculos.proximosPassos(itens),
            comodos = comodos.map { ComodoInicio(it, ResumoCasa.doComodo(itens, it.id).progresso) },
            estimativaNacional = cat?.ehEstimativaNacional(casa.uf) ?: true,
            temLista = casa.listaSlug != null,
            passosDica = passos,
            dicaAberta = aberta,
        )
    }
}
