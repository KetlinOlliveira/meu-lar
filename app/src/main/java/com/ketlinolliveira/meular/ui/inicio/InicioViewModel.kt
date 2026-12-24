package com.ketlinolliveira.meular.ui.inicio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.CargaCasa
import com.ketlinolliveira.meular.dados.RepositorioCasa
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogo
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCenas
import com.ketlinolliveira.meular.dados.observarCasaAtiva
import com.ketlinolliveira.meular.dominio.Calculos
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Catalogo
import com.ketlinolliveira.meular.dominio.Cena
import com.ketlinolliveira.meular.dominio.CenaMontada
import com.ketlinolliveira.meular.dominio.Cenas
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.ItemCenaMontado
import com.ketlinolliveira.meular.dominio.Previsao
import com.ketlinolliveira.meular.dominio.Progresso
import com.ketlinolliveira.meular.dominio.ResumoCasa
import com.ketlinolliveira.meular.dominio.Situacao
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
    /** Na ordem da casa: as setas dão a volta nesta lista. */
    val comodos: List<ComodoInicio>,
    /** Cômodo que a cena mostra agora. */
    val comodoAberto: ComodoInicio?,
    /** Cena 3D do cômodo aberto. null quando ele não tem cena (criado pela pessoa, ou sem arquivo). */
    val cena: CenaMontada?,
    /** Item com o marcador e o balão. null quando o cômodo não tem nada em falta. */
    val itemMarcado: Item?,
    val estimativaNacional: Boolean,
) {
    /** Itens que ficaram de fora do custo da casa inteira por não ter preço. */
    val semPrecoCasaInteira: Int get() = jaGasto.semPreco + faltaCasaInteira.semPreco

    /** Onde o item marcado está desenhado na cena. null quando ele não aparece nela: o balão vai embaixo. */
    val itemMarcadoNaCena: ItemCenaMontado? get() = itemMarcado?.let { m -> cena?.itens?.firstOrNull { it.item?.id == m.id } }
}

@HiltViewModel
class InicioViewModel @Inject constructor(
    private val estadoSalvo: SavedStateHandle,
    private val conta: RepositorioConta,
    private val casas: RepositorioCasa,
    private val catalogos: RepositorioCatalogo,
    private val repositorioCenas: RepositorioCenas,
    private val relogio: Clock,
    private val abertura: AberturaCasa,
) : ViewModel() {

    private val tentativa = MutableStateFlow(0)
    private val catalogo = MutableStateFlow<Catalogo?>(null)
    private val cenas = MutableStateFlow<Map<String, Cena>>(emptyMap())

    // Escolhas da tela, pelos ids: voltam se o Android fechar o app.
    private val comodoEscolhido = estadoSalvo.getStateFlow<String?>(CHAVE_COMODO, null)
    private val itemEscolhido = estadoSalvo.getStateFlow<String?>(CHAVE_ITEM, null)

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

    val estado: StateFlow<EstadoInicio> = combine(
        carga, combine(catalogo, cenas, ::Pair), comodoEscolhido, itemEscolhido, nomeOutro,
    ) { c, (cat, cenasPorTipo), comodoId, itemId, outro ->
        when (c) {
            CargaCasa.Carregando -> EstadoInicio.Carregando
            CargaCasa.Erro -> EstadoInicio.Erro
            is CargaCasa.Pronta -> EstadoInicio.Pronto(montar(c, cat, cenasPorTipo, comodoId, itemId, outro))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoInicio.Carregando)

    private var ultimaTela: TelaInicio? = null

    init {
        viewModelScope.launch { catalogo.value = catalogos.catalogo() }
        // Sem as cenas o Início mostra a imagem do cômodo no lugar.
        viewModelScope.launch { cenas.value = runCatching { repositorioCenas.cenas() }.getOrDefault(emptyMap()) }
    }

    fun tentarDeNovo() {
        tentativa.value++
    }

    /** Setas: anda na lista de cômodos dando a volta. O item marcado passa a ser o primeiro em falta do novo cômodo. */
    fun trocarComodo(passo: Int) {
        val tela = ultimaTela ?: return
        if (tela.comodos.isEmpty()) return
        val atual = tela.comodos.indexOfFirst { it.comodo.id == tela.comodoAberto?.comodo?.id }.coerceAtLeast(0)
        val proximo = Math.floorMod(atual + passo, tela.comodos.size)
        estadoSalvo[CHAVE_COMODO] = tela.comodos[proximo].comodo.id
        estadoSalvo[CHAVE_ITEM] = null
    }

    /** Cartão das próximas compras: marca o item e leva a cena para o cômodo dele. */
    fun marcarItem(item: Item) {
        estadoSalvo[CHAVE_COMODO] = item.comodoId
        estadoSalvo[CHAVE_ITEM] = item.id
    }

    /** Pede para a aba Casa abrir o painel do item. A tela troca de aba em seguida. */
    fun abrirItem(item: Item) = abertura.abrir(item.comodoId, item.id)

    /** Pede para a aba Casa abrir o cômodo. */
    fun abrirComodo(comodoId: String) = abertura.abrir(comodoId)

    private fun montar(
        carga: CargaCasa.Pronta,
        cat: Catalogo?,
        cenasPorTipo: Map<String, Cena>,
        comodoId: String?,
        itemId: String?,
        nomeOutro: String?,
    ): TelaInicio {
        val (casa, comodos, itens) = carga.dados
        val hoje = LocalDate.now(relogio)
        val faltaEssencial = Calculos.faltaDoEssencial(itens)
        val faltaCasaInteira = Calculos.faltaCasaInteira(itens)
        val jaGasto = Calculos.jaGasto(itens)
        val proximos = Calculos.proximosPassos(itens)
        val comodosInicio = comodos.map { ComodoInicio(it, ResumoCasa.doComodo(itens, it.id).progresso) }
        val (aberto, marcado) = Selecao.escolher(comodos, itens, comodoId, itemId)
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
            proximosPassos = proximos,
            comodos = comodosInicio,
            comodoAberto = comodosInicio.firstOrNull { it.comodo.id == aberto?.id },
            cena = aberto?.let { co -> cenasPorTipo[co.tipo]?.let { Cenas.montar(it, co, itens) } },
            itemMarcado = marcado,
            estimativaNacional = cat?.ehEstimativaNacional(casa.uf) ?: true,
        ).also { ultimaTela = it }
    }

    private companion object {
        const val CHAVE_COMODO = "inicio_comodo"
        const val CHAVE_ITEM = "inicio_item"
    }
}

/** Qual cômodo a cena mostra e qual item fica marcado. */
internal object Selecao {

    /**
     * Cômodo: o escolhido, senão o da primeira próxima compra, senão o primeiro da casa.
     * Item: o escolhido, se ainda está em FALTA e é desse cômodo; senão o primeiro em FALTA do cômodo na ordem de compra.
     */
    fun escolher(comodos: List<Comodo>, itens: List<Item>, comodoId: String?, itemId: String?): Pair<Comodo?, Item?> {
        val emFalta = Calculos.ordenarParaCompra(itens.filter { it.situacao == Situacao.FALTA })
        val comodo = comodos.firstOrNull { it.id == comodoId }
            ?: comodos.firstOrNull { it.id == emFalta.firstOrNull()?.comodoId }
            ?: comodos.firstOrNull()
        val escolhido = emFalta.firstOrNull { it.id == itemId && it.comodoId == comodo?.id }
        return comodo to (escolhido ?: emFalta.firstOrNull { it.comodoId == comodo?.id })
    }
}
