package com.ketlinolliveira.meular.ui

import com.ketlinolliveira.meular.dados.RepositorioCasaFalso
import com.ketlinolliveira.meular.dados.RepositorioCofrinhoFalso
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import com.ketlinolliveira.meular.dados.selic.RepositorioSelicFalso
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.CasaCompleta
import com.ketlinolliveira.meular.dominio.ComQuem
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Fase
import com.ketlinolliveira.meular.dominio.Guardado
import com.ketlinolliveira.meular.dominio.Imovel
import com.ketlinolliveira.meular.dominio.Mobilia
import com.ketlinolliveira.meular.dominio.Pretende
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.TaxaSelic
import com.ketlinolliveira.meular.dominio.TipoAlvo
import com.ketlinolliveira.meular.dominio.TipoImovel
import com.ketlinolliveira.meular.dominio.Usuario
import com.ketlinolliveira.meular.dominio.item
import com.ketlinolliveira.meular.ui.cofrinho.CofrinhoViewModel
import com.ketlinolliveira.meular.ui.cofrinho.EstadoCofrinho
import com.ketlinolliveira.meular.ui.cofrinho.EstadoRendimento
import com.ketlinolliveira.meular.ui.cofrinho.Quem
import com.ketlinolliveira.meular.ui.cofrinho.TelaCofrinho
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class CofrinhoViewModelTest {

    @get:Rule
    val regra = RegraDispatcherPrincipal()

    private val agora = Instant.parse("2026-12-20T15:00:00Z")
    private val relogio = Clock.fixed(agora, ZoneId.of("America/Bahia"))
    private val conta = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
    private val casas = RepositorioCasaFalso()
    private val cofrinho = RepositorioCofrinhoFalso(casas)
    private val selic = RepositorioSelicFalso(TaxaSelic(BigDecimal("12"), LocalDate.of(2026, 12, 18)))

    private val casa = Casa(
        id = "c1", donoId = "ana", membros = listOf("ana"), fase = Fase.VOU_ME_MUDAR,
        comQuem = ComQuem.PARCEIRO, uf = "BA", dataMudanca = null, guardarPorMesCentavos = 90_000,
        jaGuardadoCentavos = 50_000, ultimoConvite = null,
        imovel = Imovel(Pretende.ALUGAR, TipoImovel.APARTAMENTO, Mobilia.VAZIO, 1, 1, emptyList()),
    )

    init {
        conta.usuarios.value = mapOf(
            "ana" to Usuario("ana", "Ana", "ana@exemplo.com", "c1"),
            "bia" to Usuario("bia", "Bia", "bia@exemplo.com", "c1"),
        )
        casas.abertas.value = mapOf(
            "c1" to CasaCompleta(
                casa = casa,
                comodos = listOf(Comodo("cozinha", "cozinha", "Cozinha", 0)),
                itens = listOf(item("geladeira", estimado = 300_000), item("fogao", estimado = 100_000)),
            ),
        )
    }

    private fun TestScope.viewModel(): CofrinhoViewModel {
        val vm = CofrinhoViewModel(conta, casas, cofrinho, selic, relogio)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    private val CofrinhoViewModel.tela: TelaCofrinho get() = (estado.value as EstadoCofrinho.Pronto).tela

    private fun mudarCasa(mudanca: (CasaCompleta) -> CasaCompleta) {
        casas.abertas.value = casas.abertas.value.mapValues { mudanca(it.value) }
    }

    @Test
    fun `guardar soma no saldo e no meu guardado`() = runTest {
        val vm = viewModel()
        assertTrue(vm.tela.semRegistros)
        assertEquals("o que já havia vira outros valores", 50_000L, vm.tela.outrosValoresCentavos)

        val novo = vm.guardar(30_000)
        assertNotNull(novo)
        val tela = vm.tela
        assertEquals(80_000L, tela.saldoCentavos)
        assertEquals(30_000L, tela.meuGuardadoCentavos)
        assertEquals(50_000L, tela.outrosValoresCentavos)
        assertEquals(agora, tela.valores.single().guardado.criadoEm)
        assertEquals(30_000L, tela.meses.last().porPessoa["ana"])
    }

    @Test
    fun `valor fora do limite nao grava`() = runTest {
        val vm = viewModel()
        assertNull(vm.guardar(0))
        assertNull(vm.guardar(Guardado.MAXIMO_CENTAVOS + 1))
        assertTrue(vm.tela.semRegistros)
        assertEquals(50_000L, vm.tela.saldoCentavos)
    }

    @Test
    fun `desfazer apaga o registro e devolve o saldo`() = runTest {
        val vm = viewModel()
        val novo = vm.guardar(30_000)!!
        assertTrue(vm.desfazer(novo))
        assertTrue(vm.tela.semRegistros)
        assertEquals(50_000L, vm.tela.saldoCentavos)
    }

    @Test
    fun `nao apaga o que ja foi gasto nem o valor da outra pessoa`() = runTest {
        val vm = viewModel()
        val novo = vm.guardar(100_000)!!
        // Comprou a geladeira descontando R$ 1.400 do guardado: saldo R$ 100.
        mudarCasa {
            it.copy(
                casa = it.casa.copy(jaGuardadoCentavos = 10_000),
                itens = it.itens.map { i ->
                    if (i.id == "geladeira") i.copy(situacao = Situacao.COMPREI, descontadoDoGuardadoCentavos = 140_000) else i
                },
            )
        }
        assertEquals("compra descontada não muda quanto eu guardei", 100_000L, vm.tela.meuGuardadoCentavos)
        assertEquals(140_000L, vm.tela.usadoEmComprasCentavos)
        assertFalse(vm.apagar(novo.id))
        assertEquals(1, vm.tela.valores.size)

        cofrinho.guardar("c1", Guardado("g_bia", "bia", 5_000, agora))
        assertFalse("valor da outra pessoa", vm.apagar("g_bia"))
    }

    @Test
    fun `segunda pessoa entra e sai, e os valores dela vao para outros valores`() = runTest {
        val vm = viewModel()
        vm.guardar(20_000)
        assertFalse(vm.tela.conjunto)

        mudarCasa { it.copy(casa = it.casa.copy(membros = listOf("ana", "bia"))) }
        cofrinho.guardar("c1", Guardado("g_bia", "bia", 40_000, agora))
        var tela = vm.tela
        assertTrue(tela.conjunto)
        assertEquals("Bia", tela.nomeOutra)
        assertEquals(40_000L, tela.guardadoOutraCentavos)
        assertEquals(Quem.OUTRA, tela.valores.first { it.guardado.id == "g_bia" }.quem)
        assertEquals(50_000L, tela.outrosValoresCentavos)

        mudarCasa { it.copy(casa = it.casa.copy(membros = listOf("ana"))) }
        tela = vm.tela
        assertFalse(tela.conjunto)
        assertEquals("saldo não muda", 110_000L, tela.saldoCentavos)
        assertEquals(90_000L, tela.outrosValoresCentavos)
        assertEquals(Quem.SAIU, tela.valores.first { it.guardado.id == "g_bia" }.quem)
    }

    @Test
    fun `meta grava na casa, aparece em quanto falta e sai`() = runTest {
        val vm = viewModel()
        vm.salvarMeta(1_000_000)
        assertEquals(1_000_000L, vm.tela.metaCentavos)
        assertEquals(5, vm.tela.porcentagemMeta)
        assertEquals(listOf(TipoAlvo.META, TipoAlvo.ESSENCIAL, TipoAlvo.CASA_TODA), vm.tela.linhas.map { it.tipo })

        vm.salvarMeta(null)
        assertNull(vm.tela.metaCentavos)
        assertEquals(listOf(TipoAlvo.ESSENCIAL, TipoAlvo.CASA_TODA), vm.tela.linhas.map { it.tipo })
    }

    @Test
    fun `aplicar o plano nao apaga a meta`() = runTest {
        val vm = viewModel()
        vm.salvarMeta(1_000_000)
        val antes = casas.abertas.value.getValue("c1")
        casas.aplicarPlano(antes, antes.casa.copy(uf = "SP"), com.ketlinolliveira.meular.dominio.Plano(antes.comodos, antes.itens), "ana")
        assertEquals(1_000_000L, vm.tela.metaCentavos)
    }

    @Test
    fun `rendimento acompanha o saldo sem buscar a taxa de novo`() = runTest {
        val vm = viewModel()
        // R$ 500 a 12% ao ano = R$ 60 em 12 meses.
        assertEquals(6_000L, (vm.tela.rendimento as EstadoRendimento.Pronto).rendimento.emDozeMesesCentavos)
        vm.guardar(50_000)
        assertEquals(12_000L, (vm.tela.rendimento as EstadoRendimento.Pronto).rendimento.emDozeMesesCentavos)
        assertEquals(1, selic.buscas)
    }

    @Test
    fun `sem taxa o resto do cofrinho aparece, e tentar de novo busca`() = runTest {
        val taxa = selic.resposta
        selic.resposta = null
        val vm = viewModel()
        assertEquals(EstadoRendimento.SemTaxa, vm.tela.rendimento)
        assertEquals(50_000L, vm.tela.saldoCentavos)

        selic.resposta = taxa
        vm.buscarTaxaDeNovo()
        assertTrue(vm.tela.rendimento is EstadoRendimento.Pronto)
    }

    @Test
    fun `sem saldo o cartao de rendimento nao aparece`() = runTest {
        mudarCasa { it.copy(casa = it.casa.copy(jaGuardadoCentavos = 0)) }
        assertEquals(EstadoRendimento.SemSaldo, viewModel().tela.rendimento)
    }
}
