package com.ketlinolliveira.meular.ui.cofrinho

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ketlinolliveira.meular.dados.CargaCasa
import com.ketlinolliveira.meular.dados.RepositorioCasa
import com.ketlinolliveira.meular.dados.RepositorioCofrinho
import com.ketlinolliveira.meular.dados.RepositorioConta
import com.ketlinolliveira.meular.dados.observarCasaAtiva
import com.ketlinolliveira.meular.dados.selic.RepositorioSelic
import com.ketlinolliveira.meular.dominio.CalculoRendimento
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Cofrinho
import com.ketlinolliveira.meular.dominio.Guardado
import com.ketlinolliveira.meular.dominio.LinhaAlvo
import com.ketlinolliveira.meular.dominio.MesGuardado
import com.ketlinolliveira.meular.dominio.Rendimento
import com.ketlinolliveira.meular.dominio.TaxaSelic
import com.ketlinolliveira.meular.dominio.outroMembro
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

sealed interface EstadoCofrinho {
    data object Carregando : EstadoCofrinho
    data object Erro : EstadoCofrinho
    data class Pronto(val tela: TelaCofrinho) : EstadoCofrinho
}

/** Quem registrou um valor, do ponto de vista deste celular. */
enum class Quem { EU, OUTRA, SAIU }

data class ValorRegistrado(val guardado: Guardado, val quem: Quem) {
    val meu: Boolean get() = quem == Quem.EU
}

/** O cartão "Se rendesse a Selic". */
sealed interface EstadoRendimento {
    /** Nada guardado ainda: o cartão não aparece. */
    data object SemSaldo : EstadoRendimento
    data object Buscando : EstadoRendimento

    /** Nunca conseguiu buscar a taxa neste aparelho. */
    data object SemTaxa : EstadoRendimento
    data class Pronto(val rendimento: Rendimento) : EstadoRendimento
}

data class TelaCofrinho(
    val eu: String,
    val meuNome: String?,
    /** A outra pessoa da casa, ou null no cofrinho individual. */
    val outra: String?,
    val nomeOutra: String?,
    /** O guardado da casa: o único total. */
    val saldoCentavos: Long,
    val metaCentavos: Long?,
    val guardarPorMesCentavos: Long?,
    val meuGuardadoCentavos: Long,
    val guardadoOutraCentavos: Long,
    val outrosValoresCentavos: Long,
    val usadoEmComprasCentavos: Long,
    /** Meta (se houver), essencial e casa toda. */
    val linhas: List<LinhaAlvo>,
    val meses: List<MesGuardado>,
    /** Todos os valores, do mais novo para o mais antigo. */
    val valores: List<ValorRegistrado>,
    val rendimento: EstadoRendimento,
) {
    /** Duas pessoas na casa. Quem decide é membros, não comQuem. */
    val conjunto: Boolean get() = outra != null
    val porcentagemMeta: Int? get() = metaCentavos?.let { Cofrinho.porcentagem(saldoCentavos, it) }
    val metaCompleta: Boolean get() = metaCentavos != null && saldoCentavos >= metaCentavos
    val semRegistros: Boolean get() = valores.isEmpty()
    val ultimos: List<ValorRegistrado> get() = valores.take(ULTIMOS)

    /** Valor maior que o saldo: parte dele já foi gasta em compras, então não se apaga. */
    fun podeApagar(valor: ValorRegistrado): Boolean = valor.meu && Cofrinho.podeApagar(valor.guardado, saldoCentavos)

    companion object {
        const val ULTIMOS = 5
    }
}

@HiltViewModel
class CofrinhoViewModel @Inject constructor(
    private val conta: RepositorioConta,
    private val casas: RepositorioCasa,
    private val cofrinho: RepositorioCofrinho,
    private val selic: RepositorioSelic,
    private val relogio: Clock,
) : ViewModel() {

    private val tentativa = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val carga: Flow<CargaCasa> = tentativa
        .flatMapLatest { observarCasaAtiva(conta, casas) }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /** Os valores da casa. null enquanto a primeira leitura não chega, para a tela não piscar "vazio". */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val guardados: Flow<List<Guardado>?> = carga
        .map { (it as? CargaCasa.Pronta)?.casaId }
        .distinctUntilChanged()
        .flatMapLatest { casaId ->
            if (casaId == null) flowOf(null)
            else cofrinho.observar(casaId)
                .map<List<Guardado>, List<Guardado>?> { it }
                .onStart { emit(null) }
                // Sem permissão para ler os valores (regras antigas no servidor): mostra o resto.
                .catch { emit(emptyList()) }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val nomeOutra: Flow<String?> = carga
        .map { c -> (c as? CargaCasa.Pronta)?.let { it.dados.casa.outroMembro(it.usuario.uid) } }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid == null) flowOf(null) else conta.observarUsuario(uid).map { it?.nome }.onStart { emit(null) }
        }

    private sealed interface BuscaTaxa {
        data object Buscando : BuscaTaxa
        data class Terminou(val taxa: TaxaSelic?) : BuscaTaxa
    }

    private val tentativaTaxa = MutableStateFlow(0)

    /** Começa em Buscando para o resto da tela não esperar a internet. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val busca: Flow<BuscaTaxa> = tentativaTaxa.flatMapLatest {
        flow {
            emit(BuscaTaxa.Buscando)
            emit(BuscaTaxa.Terminou(selic.taxa()))
        }
    }

    val estado: StateFlow<EstadoCofrinho> = combine(carga, guardados, nomeOutra, busca) { c, lista, nome, taxa ->
        when {
            c == CargaCasa.Erro -> EstadoCofrinho.Erro
            c !is CargaCasa.Pronta || lista == null -> EstadoCofrinho.Carregando
            else -> EstadoCofrinho.Pronto(montar(c, lista, nome, taxa))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoCofrinho.Carregando)

    /** Avisa quando o servidor recusou uma gravação do cofrinho ou da meta. */
    val falhas: Flow<Unit> = merge(cofrinho.falhasDeGravacao, casas.falhasDeGravacao)

    private var ultima: CargaCasa.Pronta? = null
    private var ultimaTela: TelaCofrinho? = null

    fun tentarDeNovo() {
        tentativa.value++
    }

    fun buscarTaxaDeNovo() {
        tentativaTaxa.value++
    }

    /**
     * Registra o valor no nome de quem usa o app. Devolve o registro, para o "Desfazer",
     * ou null se o valor está fora do limite.
     */
    fun guardar(valorCentavos: Long): Guardado? {
        if (!Cofrinho.valorValido(valorCentavos)) return null
        val carga = ultima ?: return null
        val novo = Guardado(
            id = cofrinho.novoId(carga.casaId),
            uid = carga.usuario.uid,
            valorCentavos = valorCentavos,
            criadoEm = relogio.instant(),
        )
        cofrinho.guardar(carga.casaId, novo)
        return novo
    }

    /** "Desfazer" do aviso: apaga o que acabou de ser registrado. */
    fun desfazer(guardado: Guardado) = apagar(guardado.id)

    /** Apaga um valor da própria pessoa. Não apaga o que já foi gasto. Devolve se apagou. */
    fun apagar(guardadoId: String): Boolean {
        val carga = ultima ?: return false
        val tela = ultimaTela ?: return false
        val valor = tela.valores.firstOrNull { it.guardado.id == guardadoId } ?: return false
        if (!tela.podeApagar(valor)) return false
        cofrinho.apagar(carga.casaId, valor.guardado)
        return true
    }

    /** Uma meta só para a casa: qualquer pessoa muda. null tira a meta. */
    fun salvarMeta(metaCentavos: Long?) {
        val casa: Casa = ultima?.dados?.casa ?: return
        if (metaCentavos != null && metaCentavos <= 0) return
        if (casa.metaCofrinhoCentavos == metaCentavos) return
        casas.salvarCasa(casa, casa.copy(metaCofrinhoCentavos = metaCentavos))
    }

    private fun montar(carga: CargaCasa.Pronta, guardados: List<Guardado>, nomeOutra: String?, busca: BuscaTaxa): TelaCofrinho {
        val (casa, _, itens) = carga.dados
        val eu = carga.usuario.uid
        val outra = casa.outroMembro(eu)
        val hoje = LocalDate.now(relogio)
        val porPessoa = Cofrinho.porPessoa(guardados)
        return TelaCofrinho(
            eu = eu,
            meuNome = carga.usuario.nome,
            outra = outra,
            nomeOutra = nomeOutra,
            saldoCentavos = casa.jaGuardadoCentavos,
            metaCentavos = casa.metaCofrinhoCentavos,
            guardarPorMesCentavos = casa.guardarPorMesCentavos,
            meuGuardadoCentavos = porPessoa[eu] ?: 0,
            guardadoOutraCentavos = outra?.let { porPessoa[it] } ?: 0,
            outrosValoresCentavos = Cofrinho.outrosValores(casa.jaGuardadoCentavos, itens, guardados, casa.membros),
            usadoEmComprasCentavos = Cofrinho.usadoEmCompras(itens),
            linhas = listOfNotNull(
                Cofrinho.linhaMeta(casa, hoje),
                Cofrinho.linhaEssencial(casa, itens, hoje),
                Cofrinho.linhaCasaToda(casa, itens, hoje),
            ),
            meses = Cofrinho.mesAMes(guardados, hoje, relogio.zone),
            valores = guardados.map { g ->
                val quem = when (g.uid) {
                    eu -> Quem.EU
                    outra -> Quem.OUTRA
                    else -> Quem.SAIU
                }
                ValorRegistrado(g, quem)
            },
            rendimento = rendimento(casa.jaGuardadoCentavos, busca),
        ).also {
            ultima = carga
            ultimaTela = it
        }
    }

    private fun rendimento(saldoCentavos: Long, busca: BuscaTaxa): EstadoRendimento {
        if (saldoCentavos <= 0) return EstadoRendimento.SemSaldo
        val taxa = when (busca) {
            BuscaTaxa.Buscando -> return EstadoRendimento.Buscando
            is BuscaTaxa.Terminou -> busca.taxa ?: return EstadoRendimento.SemTaxa
        }
        return CalculoRendimento.estimar(saldoCentavos, taxa)?.let(EstadoRendimento::Pronto) ?: EstadoRendimento.SemSaldo
    }
}
