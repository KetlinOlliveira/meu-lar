package com.ketlinolliveira.meular.ui.lista

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.CargaCasa
import com.ketlinolliveira.meular.dados.Imagens
import com.ketlinolliveira.meular.dados.RepositorioCasa
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.RepositorioLista
import com.ketlinolliveira.meular.dados.observarCasaAtiva
import com.ketlinolliveira.meular.dados.tentarDeNovoSeNegado
import com.ketlinolliveira.meular.dominio.Calculos
import com.ketlinolliveira.meular.dominio.ChavePix
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.Lista
import com.ketlinolliveira.meular.dominio.ListaCompleta
import com.ketlinolliveira.meular.dominio.Pix
import com.ketlinolliveira.meular.dominio.RegrasLista
import com.ketlinolliveira.meular.dominio.TipoChavePix
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

sealed interface EstadoEditarLista {
    data object Carregando : EstadoEditarLista
    data object Erro : EstadoEditarLista
    data class Pronto(val form: FormLista) : EstadoEditarLista

    /** Gravou: a tela fecha. */
    data object Concluida : EstadoEditarLista
}

/** Um item que pode entrar na lista. Reservado não sai: alguém já vai dar. */
data class OpcaoItem(val item: Item, val escolhido: Boolean, val reservado: Boolean)

data class GrupoItens(val comodo: Comodo, val itens: List<OpcaoItem>)

/** O que a pessoa digitou. Fica no SavedStateHandle e volta se o Android fechar o app. */
data class CamposLista(
    val titulo: String = "",
    val mensagem: String = "",
    val escolhidos: Set<String> = emptySet(),
    val pixLigado: Boolean = false,
    val tipoChave: TipoChavePix = TipoChavePix.CPF_CNPJ,
    val chave: String = "",
    val nomePix: String = "",
    val cidadePix: String = "",
    /** Já tentou salvar: a partir daí, os erros aparecem. */
    val tentouSalvar: Boolean = false,
)

data class FormLista(
    val criando: Boolean,
    val campos: CamposLista,
    val grupos: List<GrupoItens>,
    val erroTitulo: Boolean,
    val erroMensagem: Boolean,
    val erroChave: Boolean,
    val erroNomePix: Boolean,
    val erroCidadePix: Boolean,
    /** Sem itens e sem Pix, a página não teria o que oferecer. */
    val erroVazia: Boolean,
) {
    val escolhidos: Int get() = grupos.sumOf { g -> g.itens.count { it.escolhido } }
    val valido: Boolean get() = !erroTitulo && !erroMensagem && !erroChave && !erroNomePix && !erroCidadePix && !erroVazia
    val mostrarErros: Boolean get() = campos.tentouSalvar
}

@HiltViewModel
class EditarListaViewModel @Inject constructor(
    private val estadoSalvo: SavedStateHandle,
    private val conta: RepositorioConta,
    private val casas: RepositorioCasa,
    private val listas: RepositorioLista,
    private val imagens: Imagens,
) : ViewModel() {

    private class Dados(val carga: CargaCasa.Pronta, val completa: ListaCompleta?)

    private val tentativa = MutableStateFlow(0)
    private val campos = MutableStateFlow(lerCampos())
    private val concluida = MutableStateFlow(false)
    private var ultimos: Dados? = null

    val falhas: Flow<Unit> = merge(casas.falhasDeGravacao, listas.falhasDeGravacao)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dados: Flow<Dados?> = tentativa
        .flatMapLatest { observarCasaAtiva(conta, casas) }
        .flatMapLatest { carga ->
            when (carga) {
                CargaCasa.Carregando -> flowOf(null)
                CargaCasa.Erro -> throw IllegalStateException("Não leu a casa")
                is CargaCasa.Pronta -> {
                    val slug = carga.dados.casa.listaSlug
                    if (slug == null) flowOf(Dados(carga, null))
                    else listas.observarLista(slug).tentarDeNovoSeNegado().map { completa -> completa?.let { Dados(carga, it) } }
                }
            }
        }
        .onEach { d -> if (d != null) iniciarUmaVez(d) }

    val estado: StateFlow<EstadoEditarLista> = combine(dados, campos, concluida) { d, c, fim ->
        when {
            fim -> EstadoEditarLista.Concluida
            d == null -> EstadoEditarLista.Carregando
            else -> EstadoEditarLista.Pronto(montar(d, c)).also { ultimos = d }
        }
    }
        .catch { emit(EstadoEditarLista.Erro) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoEditarLista.Carregando)

    fun tentarDeNovo() {
        tentativa.value++
    }

    fun mudarTitulo(texto: String) = atualizar { it.copy(titulo = texto) }
    fun mudarMensagem(texto: String) = atualizar { it.copy(mensagem = texto) }
    fun ligarPix(ligado: Boolean) = atualizar { it.copy(pixLigado = ligado) }
    fun mudarTipoChave(tipo: TipoChavePix) = atualizar { it.copy(tipoChave = tipo) }
    fun mudarChave(texto: String) = atualizar { it.copy(chave = texto) }
    fun mudarNomePix(texto: String) = atualizar { it.copy(nomePix = texto) }
    fun mudarCidadePix(texto: String) = atualizar { it.copy(cidadePix = texto) }

    fun alternarItem(itemId: String) {
        val reservado = ultimos?.completa?.itens?.any { it.id == itemId && it.reservado } == true
        if (reservado) return
        atualizar { c -> c.copy(escolhidos = if (itemId in c.escolhidos) c.escolhidos - itemId else c.escolhidos + itemId) }
    }

    /** Marca todos os itens que faltam, ou desmarca os que dá para tirar. */
    fun escolherTodos(todos: Boolean) {
        val d = ultimos ?: return
        val reservados = d.completa?.itens?.filter { it.reservado }?.map { it.id }.orEmpty().toSet()
        val opcoes = opcoes(d).map { it.id }.toSet()
        atualizar { it.copy(escolhidos = if (todos) opcoes else reservados) }
    }

    fun salvar() {
        val d = ultimos ?: return
        val c = campos.value
        val form = montar(d, c)
        if (!form.valido) {
            atualizar { it.copy(tentouSalvar = true) }
            return
        }
        val titulo = RegrasLista.titulo(c.titulo) ?: return
        val mensagem = RegrasLista.mensagem(c.mensagem) ?: return
        val pix = if (c.pixLigado) {
            Pix(
                chave = ChavePix.normalizar(c.tipoChave, c.chave) ?: return,
                nome = ChavePix.nome(c.nomePix) ?: return,
                cidade = ChavePix.cidade(c.cidadePix) ?: return,
            )
        } else {
            null
        }
        val escolhidos = d.carga.dados.itens.filter { it.id in c.escolhidos && RegrasLista.podeEntrar(it) }
        val completa = d.completa
        if (completa == null) {
            val lista = Lista(RegrasLista.novoSlug(), d.carga.casaId, titulo, mensagem, ativa = true, pix = pix)
            listas.criarLista(lista, escolhidos.take(RegrasLista.ITENS_MAXIMO).map(::copiar))
        } else {
            val slug = completa.lista.slug
            listas.salvarLista(completa.lista, completa.lista.copy(titulo = titulo, mensagem = mensagem, pix = pix))
            val naLista = completa.itens.map { it.id }.toSet()
            listas.adicionarItens(slug, escolhidos.filter { it.id !in naLista }.map(::copiar))
            listas.retirarItens(slug, completa.itens.filter { !it.reservado && it.id !in c.escolhidos }.map { it.id })
        }
        concluida.value = true
    }

    // --- por dentro ---

    private fun copiar(item: Item) = RegrasLista.copiar(item, imagens::existe)

    /** Itens que podem aparecer no formulário: os que faltam e os que já estão na lista. */
    private fun opcoes(d: Dados): List<Item> {
        val naLista = d.completa?.itens?.map { it.id }.orEmpty().toSet()
        return d.carga.dados.itens.filter { RegrasLista.podeEntrar(it) || it.id in naLista }
    }

    private fun montar(d: Dados, c: CamposLista): FormLista {
        val reservados = d.completa?.itens?.filter { it.reservado }?.map { it.id }.orEmpty().toSet()
        val porComodo = opcoes(d).groupBy { it.comodoId }
        val grupos = d.carga.dados.comodos.mapNotNull { comodo ->
            val itens = porComodo[comodo.id] ?: return@mapNotNull null
            GrupoItens(
                comodo,
                Calculos.ordenarParaCompra(itens).map { item ->
                    val reservado = item.id in reservados
                    OpcaoItem(item, escolhido = reservado || item.id in c.escolhidos, reservado = reservado)
                },
            )
        }
        val algumItem = grupos.any { g -> g.itens.any { it.escolhido } }
        return FormLista(
            criando = d.completa == null,
            campos = c,
            grupos = grupos,
            erroTitulo = RegrasLista.titulo(c.titulo) == null,
            erroMensagem = RegrasLista.mensagem(c.mensagem) == null,
            erroChave = c.pixLigado && ChavePix.normalizar(c.tipoChave, c.chave) == null,
            erroNomePix = c.pixLigado && ChavePix.nome(c.nomePix) == null,
            erroCidadePix = c.pixLigado && ChavePix.cidade(c.cidadePix) == null,
            erroVazia = !algumItem && !c.pixLigado,
        )
    }

    /** Na primeira leitura, preenche o formulário com a lista que já existe (ou com o nome da pessoa). */
    private fun iniciarUmaVez(d: Dados) {
        if (estadoSalvo.get<Boolean>(CHAVE_INICIADO) == true) return
        val lista = d.completa?.lista
        val pix = lista?.pix
        val inicial = if (lista == null) {
            CamposLista(nomePix = ChavePix.semAcentos(d.carga.usuario.nome.orEmpty()).take(ChavePix.NOME_MAXIMO))
        } else {
            CamposLista(
                titulo = lista.titulo,
                mensagem = lista.mensagem,
                escolhidos = d.completa.itens.map { it.id }.toSet(),
                pixLigado = pix != null,
                tipoChave = pix?.let { ChavePix.tipoDe(it.chave) } ?: TipoChavePix.CPF_CNPJ,
                chave = pix?.chave.orEmpty(),
                nomePix = pix?.nome ?: ChavePix.semAcentos(d.carga.usuario.nome.orEmpty()).take(ChavePix.NOME_MAXIMO),
                cidadePix = pix?.cidade.orEmpty(),
            )
        }
        estadoSalvo[CHAVE_INICIADO] = true
        atualizar { inicial }
    }

    private fun atualizar(mudar: (CamposLista) -> CamposLista) {
        campos.update(mudar)
        gravarCampos(campos.value)
    }

    private fun lerCampos() = CamposLista(
        titulo = estadoSalvo[CHAVE_TITULO] ?: "",
        mensagem = estadoSalvo[CHAVE_MENSAGEM] ?: "",
        escolhidos = estadoSalvo.get<ArrayList<String>>(CHAVE_ESCOLHIDOS)?.toSet().orEmpty(),
        pixLigado = estadoSalvo[CHAVE_PIX] ?: false,
        tipoChave = estadoSalvo.get<String>(CHAVE_TIPO)?.let(TipoChavePix::valueOf) ?: TipoChavePix.CPF_CNPJ,
        chave = estadoSalvo[CHAVE_CHAVE] ?: "",
        nomePix = estadoSalvo[CHAVE_NOME] ?: "",
        cidadePix = estadoSalvo[CHAVE_CIDADE] ?: "",
        tentouSalvar = estadoSalvo[CHAVE_TENTOU] ?: false,
    )

    private fun gravarCampos(c: CamposLista) {
        estadoSalvo[CHAVE_TITULO] = c.titulo
        estadoSalvo[CHAVE_MENSAGEM] = c.mensagem
        estadoSalvo[CHAVE_ESCOLHIDOS] = ArrayList(c.escolhidos)
        estadoSalvo[CHAVE_PIX] = c.pixLigado
        estadoSalvo[CHAVE_TIPO] = c.tipoChave.name
        estadoSalvo[CHAVE_CHAVE] = c.chave
        estadoSalvo[CHAVE_NOME] = c.nomePix
        estadoSalvo[CHAVE_CIDADE] = c.cidadePix
        estadoSalvo[CHAVE_TENTOU] = c.tentouSalvar
    }

    private companion object {
        const val CHAVE_INICIADO = "iniciado"
        const val CHAVE_TITULO = "titulo"
        const val CHAVE_MENSAGEM = "mensagem"
        const val CHAVE_ESCOLHIDOS = "escolhidos"
        const val CHAVE_PIX = "pix"
        const val CHAVE_TIPO = "tipoChave"
        const val CHAVE_CHAVE = "chave"
        const val CHAVE_NOME = "nomePix"
        const val CHAVE_CIDADE = "cidadePix"
        const val CHAVE_TENTOU = "tentou"
    }
}
