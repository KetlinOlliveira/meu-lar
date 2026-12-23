package com.ketlinolliveira.meular.ui.perfil

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.CargaCasa
import com.ketlinolliveira.meular.dados.RepositorioCasa
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogo
import com.ketlinolliveira.meular.dados.observarCasaAtiva
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.CasaCompleta
import com.ketlinolliveira.meular.dominio.Catalogo
import com.ketlinolliveira.meular.dominio.ComQuem
import com.ketlinolliveira.meular.dominio.Fase
import com.ketlinolliveira.meular.dominio.LimitesImovel
import com.ketlinolliveira.meular.dominio.Mobilia
import com.ketlinolliveira.meular.dominio.Plano
import com.ketlinolliveira.meular.dominio.Pretende
import com.ketlinolliveira.meular.dominio.RefazerPlano
import com.ketlinolliveira.meular.dominio.ResultadoRefazer
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.TipoImovel
import com.ketlinolliveira.meular.dominio.Uf
import com.ketlinolliveira.meular.dominio.UsoQuarto
import com.ketlinolliveira.meular.ui.questionario.OpcaoMensal
import com.ketlinolliveira.meular.ui.questionario.RespostasQuestionario
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** O que a pessoa abriu no Perfil. Cada seção reaproveita um passo do questionário. */
enum class SecaoEdicao(val passoInicial: Int) {
    /** Passo 1. */
    FASE(1),

    /** Passo 2: com quem, data, quanto guardar por mês e quanto já guardou. */
    RITMO(2),

    /** Passo 3 sem o estado: muda o plano, então passa pelo resumo. */
    IMOVEL(3),

    /** Os 4 passos com as respostas atuais. */
    REFAZER(1),
}

data class EstadoEdicao(
    val secao: SecaoEdicao,
    /** null enquanto a casa não chegou. */
    val respostas: RespostasQuestionario?,
    /** Passo 4 do refazer: o plano novo, já com o que a pessoa marcou. */
    val previa: Plano?,
    /** Aberto quando a pessoa pede para salvar uma mudança que mexe no plano. */
    val resumo: ResultadoRefazer?,
    /** Quantos itens a pessoa trocou entre "falta" e "já tenho" no passo 4. */
    val alternados: Int,
    val concluida: Boolean,
    val erro: Boolean,
) {
    val passo: Int get() = respostas?.passo ?: secao.passoInicial
    val ultimoPasso: Boolean get() = secao != SecaoEdicao.REFAZER || passo == RespostasQuestionario.TOTAL_PASSOS

    val podeAvancar: Boolean
        get() {
            val r = respostas ?: return false
            return when (passo) {
                1 -> r.faseRespondida
                2 -> r.ritmoRespondido
                3 -> r.imovelRespondido
                else -> previa != null
            }
        }

    /** Cômodo aberto no carrossel do passo 4. */
    val comodoAberto: String?
        get() = previa?.comodos?.let { comodos ->
            comodos.firstOrNull { it.id == respostas?.comodoAberto }?.id ?: comodos.firstOrNull()?.id
        }
}

@HiltViewModel
class EditarCasaViewModel @Inject constructor(
    private val estadoSalvo: SavedStateHandle,
    private val conta: RepositorioConta,
    private val casas: RepositorioCasa,
    private val catalogos: RepositorioCatalogo,
    private val relogio: Clock,
) : ViewModel() {

    val secao: SecaoEdicao = SecaoEdicao.valueOf(checkNotNull(estadoSalvo.get<String>(ARG_SECAO)))

    private val respostas = MutableStateFlow(restaurarRespostas())
    private val catalogo = MutableStateFlow<Catalogo?>(null)
    private val resumoAberto = MutableStateFlow(estadoSalvo.get<Boolean>(CHAVE_RESUMO) ?: false)
    private val concluida = MutableStateFlow(false)

    /** A casa como está agora no aparelho. Salvar sempre parte dela, para não desfazer o que mudou enquanto a pessoa editava. */
    private val carga: StateFlow<CargaCasa> =
        observarCasaAtiva(conta, casas).stateIn(viewModelScope, SharingStarted.Eagerly, CargaCasa.Carregando)

    val estado: StateFlow<EstadoEdicao> = combine(respostas, carga, catalogo, resumoAberto, concluida) { r, c, cat, resumo, fim ->
        val dados = (c as? CargaCasa.Pronta)?.dados
        val resultado = if (r != null && dados != null && cat != null) resultadoPara(r, dados, cat) else null
        EstadoEdicao(
            secao = secao,
            respostas = r,
            previa = resultado?.let { comAlternados(it.plano, r?.alternados.orEmpty()) }
                ?.takeIf { secao == SecaoEdicao.REFAZER && r?.passo == RespostasQuestionario.TOTAL_PASSOS },
            resumo = resultado?.takeIf { resumo },
            alternados = r?.alternados?.size ?: 0,
            concluida = fim,
            erro = c == CargaCasa.Erro,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, EstadoEdicao(secao, respostas.value, null, null, 0, false, false))

    init {
        viewModelScope.launch { catalogo.value = catalogos.catalogo() }
        // As respostas nascem da casa uma vez só; depois são da pessoa (e voltam do SavedStateHandle).
        viewModelScope.launch {
            carga.collect { c ->
                if (c is CargaCasa.Pronta && respostas.value == null) {
                    estadoSalvo[CHAVE_GUARDADO_ORIGINAL] = c.dados.casa.jaGuardadoCentavos
                    atualizarRespostas(RespostasQuestionario.daCasa(c.dados.casa, secao.passoInicial))
                }
            }
        }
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

    // Passo 4 do refazer
    fun abrirComodo(comodoId: String) = atualizar { copy(comodoAberto = comodoId) }

    fun alternarItem(itemId: String) {
        val base = planoSemAlternados() ?: return
        val item = base.itens.firstOrNull { it.id == itemId } ?: return
        if (!RefazerPlano.podeAlternar(item)) return
        atualizar { copy(alternados = if (itemId in alternados) alternados - itemId else alternados + itemId) }
    }

    /** Marca (ou desmarca) como "já tenho" tudo o que dá para trocar no cômodo. */
    fun marcarTodos(comodoId: String, marcar: Boolean) {
        val base = planoSemAlternados() ?: return
        val atuais = respostas.value?.alternados.orEmpty()
        val novos = base.itens
            .filter { it.comodoId == comodoId && RefazerPlano.podeAlternar(it) }
            .associate { item ->
                // Trocado = a situação final é diferente da que veio do plano.
                val queroJaTenho = marcar
                val comecouJaTenho = item.situacao == Situacao.JA_TENHO
                item.id to (queroJaTenho != comecouJaTenho)
            }
        atualizar { copy(alternados = atuais - novos.keys + novos.filterValues { it }.keys) }
    }

    fun avancar() {
        val atual = estado.value
        if (secao == SecaoEdicao.REFAZER && atual.podeAvancar && atual.passo < RespostasQuestionario.TOTAL_PASSOS) {
            atualizar { copy(passo = passo + 1) }
        }
    }

    /** Devolve false quando não há passo anterior: a tela fecha. */
    fun voltar(): Boolean {
        if (secao != SecaoEdicao.REFAZER || estado.value.passo <= 1) return false
        atualizar { copy(passo = passo - 1) }
        return true
    }

    /**
     * Fase e ritmo gravam direto. Imóvel e refazer abrem o resumo quando o plano muda;
     * se nada muda no plano, gravam direto também.
     */
    fun salvar() {
        val atual = estado.value
        if (!atual.podeAvancar || !atual.ultimoPasso) return
        val dados = dadosAtuais() ?: return
        when (secao) {
            SecaoEdicao.FASE, SecaoEdicao.RITMO -> {
                casas.salvarCasa(dados.casa, casaParaSalvar(dados) ?: return)
                concluida.value = true
            }
            SecaoEdicao.IMOVEL, SecaoEdicao.REFAZER -> {
                val r = respostas.value ?: return
                val resultado = resultadoPara(r, dados, catalogo.value ?: return) ?: return
                if (resultado.mudaAlgo || r.alternados.isNotEmpty()) mostrarResumo(true) else confirmar()
            }
        }
    }

    fun cancelarResumo() = mostrarResumo(false)

    /** Grava a casa e o plano novo. O guardado vai à parte, porque o lote do plano não mexe nele. */
    fun confirmar() {
        val dados = dadosAtuais() ?: return
        val r = respostas.value ?: return
        val uid = (conta.sessaoAtual as? Sessao.Logado)?.uid ?: return
        val novaCasa = casaParaSalvar(dados) ?: return
        val resultado = resultadoPara(r, dados, catalogo.value ?: return) ?: return

        if (novaCasa.jaGuardadoCentavos != dados.casa.jaGuardadoCentavos) {
            casas.salvarCasa(dados.casa, dados.casa.copy(jaGuardadoCentavos = novaCasa.jaGuardadoCentavos))
        }
        casas.aplicarPlano(dados, novaCasa, comAlternados(resultado.plano, r.alternados), uid)
        mostrarResumo(false)
        concluida.value = true
    }

    // --- por dentro ---

    private fun dadosAtuais(): CasaCompleta? = (carga.value as? CargaCasa.Pronta)?.dados

    /**
     * A casa com as respostas, a partir de como ela está agora.
     * Se a pessoa não mexeu no "já guardado", vale o guardado atual: uma compra descontada
     * enquanto ela editava não é desfeita.
     */
    private fun casaParaSalvar(dados: CasaCompleta): Casa? {
        val r = respostas.value ?: return null
        val nova = r.aplicarEm(dados.casa) ?: return null
        val original = estadoSalvo.get<Long>(CHAVE_GUARDADO_ORIGINAL)
        val mexeuNoGuardado = (r.jaGuardadoCentavos ?: 0) != (original ?: 0)
        return if (mexeuNoGuardado) nova else nova.copy(jaGuardadoCentavos = dados.casa.jaGuardadoCentavos)
    }

    /** Refazer só para as seções que mexem no plano. */
    private fun resultadoPara(r: RespostasQuestionario, dados: CasaCompleta, cat: Catalogo): ResultadoRefazer? {
        if (secao != SecaoEdicao.IMOVEL && secao != SecaoEdicao.REFAZER) return null
        val imovel = r.imovel() ?: return null
        val uf = r.uf ?: return null
        return RefazerPlano.refazer(Plano(dados.comodos, dados.itens), imovel, uf.name, cat)
    }

    private fun planoSemAlternados(): Plano? {
        val r = respostas.value ?: return null
        return resultadoPara(r, dadosAtuais() ?: return null, catalogo.value ?: return null)?.plano
    }

    private fun comAlternados(plano: Plano, alternados: Set<String>): Plano {
        if (alternados.isEmpty()) return plano
        val agora = relogio.instant()
        return plano.copy(
            itens = plano.itens.map { item ->
                when {
                    item.id !in alternados || !RefazerPlano.podeAlternar(item) -> item
                    item.situacao == Situacao.FALTA -> item.copy(situacao = Situacao.JA_TENHO, resolvidoEm = agora)
                    else -> item.copy(situacao = Situacao.FALTA, resolvidoEm = null)
                }
            },
        )
    }

    private fun mostrarResumo(aberto: Boolean) {
        resumoAberto.value = aberto
        estadoSalvo[CHAVE_RESUMO] = aberto
    }

    private fun atualizar(mudanca: RespostasQuestionario.() -> RespostasQuestionario) {
        val atual = respostas.value ?: return
        atualizarRespostas(atual.mudanca())
    }

    private fun atualizarRespostas(novas: RespostasQuestionario) {
        respostas.value = novas
        estadoSalvo[CHAVE_RESPOSTAS] = json.encodeToString(RespostasQuestionario.serializer(), novas)
    }

    private fun restaurarRespostas(): RespostasQuestionario? =
        estadoSalvo.get<String>(CHAVE_RESPOSTAS)
            ?.let { runCatching { json.decodeFromString(RespostasQuestionario.serializer(), it) }.getOrNull() }

    companion object {
        /** Nome do argumento na rota de navegação. */
        const val ARG_SECAO = "secao"
        private const val CHAVE_RESPOSTAS = "respostas"
        private const val CHAVE_RESUMO = "resumo"
        private const val CHAVE_GUARDADO_ORIGINAL = "guardadoOriginal"
        private val json = Json { ignoreUnknownKeys = true }
    }
}
