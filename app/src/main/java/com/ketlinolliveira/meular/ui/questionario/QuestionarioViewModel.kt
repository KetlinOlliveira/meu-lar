package com.ketlinolliveira.meular.ui.questionario

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.RepositorioCasa
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogo
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Catalogo
import com.ketlinolliveira.meular.dominio.ComQuem
import com.ketlinolliveira.meular.dominio.Fase
import com.ketlinolliveira.meular.dominio.LimitesImovel
import com.ketlinolliveira.meular.dominio.Mobilia
import com.ketlinolliveira.meular.dominio.Origem
import com.ketlinolliveira.meular.dominio.Plano
import com.ketlinolliveira.meular.dominio.PlanoInicial
import com.ketlinolliveira.meular.dominio.Pretende
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.TipoImovel
import com.ketlinolliveira.meular.dominio.Uf
import com.ketlinolliveira.meular.dominio.UsoQuarto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject

enum class Gravacao { PARADA, SALVANDO, ERRO, CONCLUIDA }

data class EstadoQuestionario(
    val respostas: RespostasQuestionario,
    /** O plano das respostas do passo 3, já com o que a pessoa marcou. null até o passo 3 estar completo. */
    val plano: Plano?,
    val gravacao: Gravacao,
) {
    val passo: Int get() = respostas.passo

    val podeAvancar: Boolean
        get() = when (passo) {
            1 -> respostas.faseRespondida
            2 -> respostas.ritmoRespondido
            3 -> respostas.imovelRespondido
            else -> plano != null && gravacao != Gravacao.SALVANDO && gravacao != Gravacao.CONCLUIDA
        }

    /** Tudo o que aparece marcado no passo 4, inclusive o que vem com o imóvel. */
    val itensMarcados: Int get() = plano?.itens?.count { it.situacao == Situacao.JA_TENHO } ?: 0

    fun marcadosNo(comodoId: String): Int = plano?.itens?.count { it.comodoId == comodoId && it.situacao == Situacao.JA_TENHO } ?: 0

    /** Cômodo aberto no carrossel; o primeiro, se a pessoa ainda não tocou em nenhum. */
    val comodoAberto: String?
        get() = plano?.comodos?.let { comodos ->
            comodos.firstOrNull { it.id == respostas.comodoAberto }?.id ?: comodos.firstOrNull()?.id
        }
}

@HiltViewModel
class QuestionarioViewModel @Inject constructor(
    private val estadoSalvo: SavedStateHandle,
    private val conta: RepositorioConta,
    private val casas: RepositorioCasa,
    private val catalogos: RepositorioCatalogo,
) : ViewModel() {

    private val respostas = MutableStateFlow(restaurarRespostas())
    private val catalogo = MutableStateFlow<Catalogo?>(null)
    private val gravacao = MutableStateFlow(Gravacao.PARADA)

    val estado: StateFlow<EstadoQuestionario> = combine(respostas, catalogo, gravacao) { r, c, g ->
        EstadoQuestionario(r, planoPara(r, c), g)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, EstadoQuestionario(respostas.value, null, gravacao.value))

    init {
        viewModelScope.launch { catalogo.value = catalogos.catalogo() }
    }

    // Passo 1
    fun escolherFase(fase: Fase) = atualizar { copy(fase = fase) }

    // Passo 2
    fun escolherComQuem(comQuem: ComQuem) = atualizar { copy(comQuem = comQuem) }
    fun escolherData(data: LocalDate?) = atualizar { copy(dataMudanca = data?.toString()) }
    fun escolherOpcaoMensal(opcao: OpcaoMensal) = atualizar { copy(opcaoMensal = opcao) }
    fun mudarOutroValor(centavos: Long?) = atualizar { copy(outroValorCentavos = centavos) }
    fun mudarJaGuardado(centavos: Long?) = atualizar { copy(jaGuardadoCentavos = centavos) }

    // Passo 3
    fun escolherPretende(pretende: Pretende) = atualizar { copy(pretende = pretende) }
    fun escolherTipo(tipo: TipoImovel) = atualizar { copy(tipo = tipo) }
    fun escolherMobilia(mobilia: Mobilia) = atualizar { copy(mobilia = mobilia) }
    fun mudarQuartos(quartos: Int) = atualizar { comQuartos(quartos) }
    fun mudarBanheiros(banheiros: Int) = atualizar {
        copy(banheiros = banheiros.coerceIn(LimitesImovel.BANHEIROS_MIN, LimitesImovel.BANHEIROS_MAX))
    }
    fun escolherUsoQuarto(indice: Int, uso: UsoQuarto) = atualizar { comUsoDoQuarto(indice, uso) }
    fun escolherUf(uf: Uf) = atualizar { copy(uf = uf) }

    // Passo 4
    fun abrirComodo(comodoId: String) = atualizar { copy(comodoAberto = comodoId) }

    fun alternarItem(itemId: String) = atualizar {
        copy(jaTenho = if (itemId in jaTenho) jaTenho - itemId else jaTenho + itemId)
    }

    /** Marca (ou desmarca) todos os itens do cômodo. O que vem com o imóvel fica como está. */
    fun marcarTodos(comodoId: String, marcar: Boolean) {
        val ids = estado.value.plano?.itens
            ?.filter { it.comodoId == comodoId && it.origem != Origem.IMOVEL }
            ?.map { it.id }
            .orEmpty()
        atualizar { copy(jaTenho = if (marcar) jaTenho + ids else jaTenho - ids.toSet()) }
    }

    // Navegação entre os passos
    fun avancar() {
        if (estado.value.podeAvancar && respostas.value.passo < RespostasQuestionario.TOTAL_PASSOS) {
            atualizar { copy(passo = passo + 1) }
        }
    }

    /** Devolve false no passo 1, onde não há para onde voltar. */
    fun voltar(): Boolean {
        if (respostas.value.passo <= 1) return false
        atualizar { copy(passo = passo - 1) }
        return true
    }

    /**
     * Grava a casa. O id da casa nasce uma vez e fica salvo: tocar de novo, ou tentar outra vez
     * depois de um erro, regrava a mesma casa em vez de criar outra.
     */
    fun concluir() {
        val atual = estado.value
        if (atual.passo != RespostasQuestionario.TOTAL_PASSOS || !atual.podeAvancar) return
        val r = atual.respostas
        val plano = atual.plano ?: return
        val imovel = r.imovel() ?: return
        val uid = (conta.sessaoAtual as? Sessao.Logado)?.uid ?: return
        val casaId = estadoSalvo.get<String>(CHAVE_CASA_ID) ?: casas.novoIdCasa().also { estadoSalvo[CHAVE_CASA_ID] = it }

        val casa = Casa(
            id = casaId,
            donoId = uid,
            membros = listOf(uid),
            fase = r.fase ?: return,
            comQuem = r.comQuem ?: return,
            uf = r.uf?.name ?: return,
            dataMudanca = r.data,
            guardarPorMesCentavos = r.guardarPorMesCentavos,
            jaGuardadoCentavos = r.jaGuardadoCentavos ?: 0,
            ultimoConvite = null,
            imovel = PlanoInicial.normalizar(imovel),
        )
        val tentativaDepoisDeErro = gravacao.value == Gravacao.ERRO
        gravacao.value = Gravacao.SALVANDO
        viewModelScope.launch {
            // Se deu erro antes, pode ser que usuarios/{uid} não exista (cadastro que caiu no meio).
            if (tentativaDepoisDeErro) conta.garantirDocumentoUsuario()
            val gravou = casas.criarCasa(casa, plano, uid)
            // Quando grava, a Raiz percebe casaAtivaId e troca de tela sozinha.
            gravacao.value = if (gravou) Gravacao.CONCLUIDA else Gravacao.ERRO
        }
    }

    private fun atualizar(mudanca: RespostasQuestionario.() -> RespostasQuestionario) {
        respostas.update { it.mudanca() }
        estadoSalvo[CHAVE_RESPOSTAS] = json.encodeToString(RespostasQuestionario.serializer(), respostas.value)
    }

    private fun restaurarRespostas(): RespostasQuestionario =
        estadoSalvo.get<String>(CHAVE_RESPOSTAS)
            ?.let { runCatching { json.decodeFromString(RespostasQuestionario.serializer(), it) }.getOrNull() }
            ?: RespostasQuestionario()

    private fun planoPara(r: RespostasQuestionario, c: Catalogo?): Plano? {
        val imovel = r.imovel() ?: return null
        val uf = r.uf ?: return null
        return PlanoInicial.montar(imovel, uf.name, c ?: return null, r.jaTenho)
    }

    private companion object {
        const val CHAVE_RESPOSTAS = "respostas"
        const val CHAVE_CASA_ID = "casaId"
        val json = Json { ignoreUnknownKeys = true }
    }
}
