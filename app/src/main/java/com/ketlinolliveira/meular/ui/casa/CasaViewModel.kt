package com.ketlinolliveira.meular.ui.casa

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.CargaCasa
import com.ketlinolliveira.meular.dados.RepositorioCasa
import com.ketlinolliveira.meular.dados.observarCasaAtiva
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogo
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCenas
import com.ketlinolliveira.meular.dominio.AcoesComodo
import com.ketlinolliveira.meular.dominio.AcoesItem
import com.ketlinolliveira.meular.dominio.Calculos
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Catalogo
import com.ketlinolliveira.meular.dominio.Cena
import com.ketlinolliveira.meular.dominio.CenaMontada
import com.ketlinolliveira.meular.dominio.Cenas
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.ItemCatalogo
import com.ketlinolliveira.meular.dominio.MudancaItem
import com.ketlinolliveira.meular.dominio.Origem
import com.ketlinolliveira.meular.dominio.Prioridade
import com.ketlinolliveira.meular.dominio.Progresso
import com.ketlinolliveira.meular.dominio.ResumoCasa
import com.ketlinolliveira.meular.dominio.ResumoComodo
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Total
import com.ketlinolliveira.meular.dominio.VoltaComodos
import com.ketlinolliveira.meular.dominio.outroMembro
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/** O que a aba Casa mostra. */
sealed interface EstadoCasa {
    data object Carregando : EstadoCasa
    data object Erro : EstadoCasa
    data class Pronta(val tela: TelaCasa) : EstadoCasa
}

data class TelaCasa(
    val casa: Casa,
    val comodos: List<Comodo>,
    val itens: List<Item>,
    /** Essenciais resolvidos de válidos: "13% montada" e "2 de 16". */
    val progresso: Progresso,
    /** "faltam R$ 5.820 do essencial", com quantos ficaram sem preço. */
    val faltaEssencial: Total,
    val resumos: Map<String, ResumoComodo>,
    val comodoAberto: Comodo?,
    val filtro: Prioridade?,
    val lista: List<Item>,
    val resolvidos: List<Item>,
    val naoPreciso: List<Item>,
    val itemAberto: Item?,
    /** Dados de pesquisa do item aberto (faixa, fonte, data). null para item manual. */
    val catalogoDoItemAberto: ItemCatalogo?,
    /** Hoje todos os fatores estão sem fonte: a tela diz "estimativa nacional". */
    val estimativaNacional: Boolean,
    /** Cena 3D do cômodo aberto. null quando o cômodo não tem cena (criado pela pessoa). */
    val cenaAberta: CenaMontada? = null,
    /** A pessoa está na Casa em 3D, e não na lista. */
    val vendo3d: Boolean = false,
    /**
     * Fila "Itens do cômodo" da Casa em 3D: o que falta, na ordem de compra e sem o filtro da lista,
     * depois os resolvidos. Entram também os itens que não estão desenhados na cena.
     */
    val filaDoComodo: List<Item> = emptyList(),
) {
    val resumoAberto: ResumoComodo? get() = comodoAberto?.let { resumos[it.id] }
    fun itensDoComodo(comodoId: String): Int = itens.count { it.comodoId == comodoId }
}

/** Quem divide a casa, para o painel dizer quem mexeu por último no item. */
data class Dupla(val eu: String, val outra: String, val nomeOutra: String?)

@HiltViewModel
class CasaViewModel @Inject constructor(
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

    // Escolhas da tela: ficam no SavedStateHandle e voltam se o Android fechar o app.
    private val comodoEscolhido = estadoSalvo.getStateFlow<String?>(CHAVE_COMODO, null)
    private val filtroEscolhido = estadoSalvo.getStateFlow<String?>(CHAVE_FILTRO, null)
    private val itemEscolhido = estadoSalvo.getStateFlow<String?>(CHAVE_ITEM, null)
    private val vendo3d = estadoSalvo.getStateFlow(CHAVE_3D, false)

    /** Avisa quando uma gravação foi recusada pelo servidor. */
    val falhas: Flow<Unit> = casas.falhasDeGravacao

    @OptIn(ExperimentalCoroutinesApi::class)
    private val carga: Flow<CargaCasa> = tentativa.flatMapLatest { observarCasaAtiva(conta, casas) }

    val estado: StateFlow<EstadoCasa> = combine(
        carga, combine(catalogo, cenas, vendo3d, ::Triple), comodoEscolhido, filtroEscolhido, itemEscolhido,
    ) { c, (cat, cenasPorTipo, em3d), comodoId, filtro, itemId ->
        when (c) {
            CargaCasa.Carregando -> EstadoCasa.Carregando
            CargaCasa.Erro -> EstadoCasa.Erro
            is CargaCasa.Pronta ->
                EstadoCasa.Pronta(montarTela(c, cat, cenasPorTipo, comodoId, filtro?.let(Prioridade::valueOf), itemId, em3d))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoCasa.Carregando)

    /** null enquanto a pessoa planeja sozinha. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val dupla: StateFlow<Dupla?> = estado
        .map { e ->
            val casa = (e as? EstadoCasa.Pronta)?.tela?.casa
            val eu = (conta.sessaoAtual as? Sessao.Logado)?.uid
            if (casa == null || eu == null) null else casa.outroMembro(eu)?.let { eu to it }
        }
        .distinctUntilChanged()
        .flatMapLatest { par ->
            if (par == null) flowOf(null)
            else conta.observarUsuario(par.second).map { Dupla(par.first, par.second, it?.nome) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var casaId: String? = null
    private var ultimaTela: TelaCasa? = null

    init {
        viewModelScope.launch { catalogo.value = catalogos.catalogo() }
        // Sem as cenas o app funciona igual, só sem o botão "Ver em 3D".
        viewModelScope.launch { cenas.value = runCatching { repositorioCenas.cenas() }.getOrDefault(emptyMap()) }
        // O Início pediu para abrir um cômodo (e talvez um item): atende e apaga o pedido.
        viewModelScope.launch {
            abertura.pedido.filterNotNull().collect { pedido ->
                estadoSalvo[CHAVE_COMODO] = pedido.comodoId
                estadoSalvo[CHAVE_FILTRO] = null
                estadoSalvo[CHAVE_ITEM] = pedido.itemId
                // Quem vem do Início sempre cai na lista.
                estadoSalvo[CHAVE_3D] = false
                abertura.atendido(pedido)
            }
        }
    }

    fun tentarDeNovo() {
        tentativa.value++
    }

    // --- escolhas ---

    fun abrirComodo(comodoId: String) {
        estadoSalvo[CHAVE_COMODO] = comodoId
        estadoSalvo[CHAVE_FILTRO] = null
    }

    /** Abre a Casa em 3D no cômodo que está aberto. */
    fun verEm3d() {
        estadoSalvo[CHAVE_3D] = true
    }

    /** Volta para a lista, no cômodo que a pessoa via no 3D. */
    fun sairDo3d() {
        estadoSalvo[CHAVE_3D] = false
    }

    /** Setas da Casa em 3D: passo -1 é o anterior, 1 é o próximo. Dá a volta nas pontas. */
    fun irParaComodo(passo: Int) {
        val tela = ultimaTela ?: return
        val atual = tela.comodoAberto ?: return
        abrirComodo(VoltaComodos.vizinho(tela.comodos.map { it.id }, atual.id, passo))
    }

    fun filtrar(prioridade: Prioridade?) {
        estadoSalvo[CHAVE_FILTRO] = prioridade?.name
    }

    fun abrirItem(itemId: String) {
        estadoSalvo[CHAVE_ITEM] = itemId
    }

    fun fecharItem() {
        gravarPendentes()
        estadoSalvo[CHAVE_ITEM] = null
    }

    // --- marcar e desfazer ---

    fun comprei(itemId: String, valorPagoCentavos: Long?, descontar: Boolean) = marcar(itemId) { item, tela, uid ->
        AcoesItem.comprei(item, valorPagoCentavos, descontar, tela.casa.jaGuardadoCentavos, agora(), uid)
    }

    fun jaTenho(itemId: String) = marcar(itemId) { item, _, uid -> AcoesItem.jaTenho(item, agora(), uid) }

    fun naoPreciso(itemId: String) = marcar(itemId) { item, _, uid -> AcoesItem.naoPreciso(item, uid) }

    fun voltarParaLista(itemId: String) = marcar(itemId) { item, _, uid -> AcoesItem.voltarParaLista(item, uid) }

    /** Grava antes um preço que ainda estava esperando, marca e fecha o painel. */
    private fun marcar(itemId: String, acao: (Item, TelaCasa, String) -> MudancaItem) {
        gravarPendentes()
        comItem(itemId, acao)
        estadoSalvo[CHAVE_ITEM] = null
    }

    // --- preços: gravam quando a pessoa para de digitar ---

    fun mudarPreco(itemId: String, precoCentavos: Long?) = adiar("preco_$itemId") {
        comItem(itemId) { item, _, uid -> AcoesItem.mudarPreco(item, precoCentavos, uid) }
    }

    fun voltarAEstimativa(itemId: String) {
        pendentes.remove("preco_$itemId")?.job?.cancel()
        comItem(itemId) { item, _, uid -> AcoesItem.mudarPreco(item, null, uid) }
    }

    fun mudarValorPago(itemId: String, valorCentavos: Long?) = adiar("pago_$itemId") {
        comItem(itemId) { item, _, uid -> AcoesItem.mudarValorPago(item, valorCentavos, uid) }
    }

    // --- itens manuais ---

    fun criarItem(nome: String, prioridade: Prioridade, precoCentavos: Long?) {
        val tela = ultimaTela ?: return
        val id = casaId ?: return
        val comodo = tela.comodoAberto ?: return
        val uid = uid() ?: return
        val novo = AcoesItem.novoItemManual(
            id = casas.novoIdItem(id),
            comodoId = comodo.id,
            nome = nome,
            prioridade = prioridade,
            precoCentavos = precoCentavos,
            itensDoComodo = tela.itens.filter { it.comodoId == comodo.id },
            uid = uid,
        )
        casas.salvarItem(id, antes = null, depois = novo, descontoCentavos = 0, uid = uid)
    }

    fun editarItem(itemId: String, nome: String, prioridade: Prioridade, precoCentavos: Long?) = comItem(itemId) { item, _, uid ->
        MudancaItem(AcoesItem.editarItemManual(item, nome, prioridade, precoCentavos, uid))
    }

    fun excluirItem(itemId: String) {
        val item = ultimaTela?.itens?.firstOrNull { it.id == itemId } ?: return
        if (item.origem != Origem.MANUAL) return
        pendentes.keys.filter { it.endsWith(itemId) }.forEach { pendentes.remove(it)?.job?.cancel() }
        estadoSalvo[CHAVE_ITEM] = null
        casas.excluirItem(casaId ?: return, itemId)
    }

    // --- cômodos ---

    fun criarComodo(nome: String) {
        val tela = ultimaTela ?: return
        val id = casaId ?: return
        val novo = AcoesComodo.novo(casas.novoIdComodo(id), nome, tela.comodos)
        casas.salvarComodo(id, novo)
        abrirComodo(novo.id)
    }

    fun renomearComodo(comodoId: String, nome: String) {
        val comodo = ultimaTela?.comodos?.firstOrNull { it.id == comodoId } ?: return
        casas.salvarComodo(casaId ?: return, AcoesComodo.renomear(comodo, nome))
    }

    fun removerComodo(comodoId: String) {
        val tela = ultimaTela ?: return
        val ids = tela.itens.filter { it.comodoId == comodoId }.map { it.id }
        casas.removerComodo(casaId ?: return, comodoId, ids)
        estadoSalvo[CHAVE_COMODO] = null
    }

    override fun onCleared() {
        // Saiu da aba com um preço ainda por gravar: grava agora.
        gravarPendentes()
    }

    // --- por dentro ---

    private fun montarTela(
        c: CargaCasa.Pronta,
        cat: Catalogo?,
        cenasPorTipo: Map<String, Cena>,
        comodoId: String?,
        filtro: Prioridade?,
        itemId: String?,
        em3d: Boolean,
    ): TelaCasa {
        val (casa, comodos, itens) = c.dados
        val comodo = comodos.firstOrNull { it.id == comodoId } ?: comodos.firstOrNull()
        val aberto = itens.firstOrNull { it.id == itemId }
        return TelaCasa(
            casa = casa,
            comodos = comodos,
            itens = itens,
            progresso = Calculos.progressoEssenciais(itens),
            faltaEssencial = Calculos.faltaDoEssencial(itens),
            resumos = comodos.associate { it.id to ResumoCasa.doComodo(itens, it.id) },
            comodoAberto = comodo,
            filtro = filtro,
            lista = comodo?.let { ResumoCasa.listaDeCompra(itens, it.id, filtro) }.orEmpty(),
            resolvidos = comodo?.let { ResumoCasa.resolvidos(itens, it.id) }.orEmpty(),
            naoPreciso = comodo?.let { ResumoCasa.naoPreciso(itens, it.id) }.orEmpty(),
            itemAberto = aberto,
            catalogoDoItemAberto = aberto?.catalogoId?.let { id -> cat?.itens?.firstOrNull { it.id == id } },
            estimativaNacional = cat?.ehEstimativaNacional(casa.uf) ?: true,
            // Dois quartos usam a mesma cena, cada um com os seus itens.
            cenaAberta = comodo?.let { co -> cenasPorTipo[co.tipo]?.let { Cenas.montar(it, co, itens) } },
            vendo3d = em3d && comodo != null,
            filaDoComodo = comodo?.let {
                ResumoCasa.listaDeCompra(itens, it.id, null) + ResumoCasa.resolvidos(itens, it.id)
            }.orEmpty(),
        ).also {
            casaId = c.casaId
            ultimaTela = it
        }
    }

    /** Aplica uma ação ao item como ele está agora e grava. Ação inválida (item já mudou) é ignorada. */
    private fun comItem(itemId: String, acao: (Item, TelaCasa, String) -> MudancaItem) {
        val tela = ultimaTela ?: return
        val id = casaId ?: return
        val uid = uid() ?: return
        val antes = tela.itens.firstOrNull { it.id == itemId } ?: return
        val mudanca = runCatching { acao(antes, tela, uid) }.getOrNull() ?: return
        if (mudanca.item == antes && mudanca.descontoCentavos == 0L) return
        casas.salvarItem(id, antes, mudanca.item, mudanca.descontoCentavos, uid)
    }

    private class Pendente(val job: Job, val acao: () -> Unit)

    private val pendentes = mutableMapOf<String, Pendente>()

    private fun adiar(chave: String, acao: () -> Unit) {
        pendentes.remove(chave)?.job?.cancel()
        val job = viewModelScope.launch {
            delay(ESPERA_DIGITACAO_MS)
            pendentes.remove(chave)
            acao()
        }
        pendentes[chave] = Pendente(job, acao)
    }

    private fun gravarPendentes() {
        val agora = pendentes.values.toList()
        pendentes.clear()
        agora.forEach { it.job.cancel(); it.acao() }
    }

    private fun uid(): String? = (conta.sessaoAtual as? Sessao.Logado)?.uid
    private fun agora(): Instant = relogio.instant()

    private companion object {
        const val CHAVE_COMODO = "comodo"
        const val CHAVE_FILTRO = "filtro"
        const val CHAVE_ITEM = "item"
        const val CHAVE_3D = "vendo_3d"
        const val ESPERA_DIGITACAO_MS = 600L
    }
}
