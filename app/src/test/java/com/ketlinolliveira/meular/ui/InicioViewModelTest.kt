package com.ketlinolliveira.meular.ui

import com.ketlinolliveira.meular.dados.RepositorioCasaFalso
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import androidx.lifecycle.SavedStateHandle
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogoFalso
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCenasFalso
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Plano
import com.ketlinolliveira.meular.dominio.Previsao
import com.ketlinolliveira.meular.dominio.Prioridade
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.Total
import com.ketlinolliveira.meular.dominio.item
import com.ketlinolliveira.meular.ui.casa.AberturaCasa
import com.ketlinolliveira.meular.ui.casa.PedidoAbertura
import com.ketlinolliveira.meular.ui.inicio.EstadoInicio
import com.ketlinolliveira.meular.ui.inicio.InicioViewModel
import com.ketlinolliveira.meular.ui.inicio.TelaInicio
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class InicioViewModelTest {

    @get:Rule
    val regra = RegraDispatcherPrincipal()

    private val conta = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
    private val casas = RepositorioCasaFalso()
    private val abertura = AberturaCasa()
    private val relogio = Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), ZoneOffset.UTC)

    private val plano = Plano(
        comodos = listOf(Comodo("cozinha", "cozinha", "Cozinha", 0), Comodo("sala", "sala", "Sala", 1)),
        itens = listOf(
            item("geladeira", estimado = 300_000, ordem = 1),
            item("fogao", situacao = Situacao.COMPREI, estimado = 100_000, pago = 80_000, ordem = 2),
            item("panela", ordem = 3),
            item("liquidificador", Prioridade.IMPORTANTE, estimado = 15_000, ordem = 4),
            item("almofada", Prioridade.PODE_ESPERAR, situacao = Situacao.NAO_PRECISO, estimado = 9_000, comodoId = "sala"),
        ),
    )

    private fun TestScope.viewModel(estadoSalvo: SavedStateHandle = SavedStateHandle()): InicioViewModel {
        val vm = InicioViewModel(estadoSalvo, conta, casas, RepositorioCatalogoFalso(), RepositorioCenasFalso(), relogio, abertura)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    private val InicioViewModel.tela: TelaInicio get() = (estado.value as EstadoInicio.Pronto).tela

    @Test
    fun `cartao principal mostra montada, falta do essencial e o mes`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        val tela = viewModel().tela

        assertEquals("Ana", tela.nome)
        assertEquals(1, tela.progresso.resolvidos)
        assertEquals(3, tela.progresso.validos)
        assertEquals(Total(300_000, semPreco = 1), tela.faltaEssencial)
        // (3.000 − 500) ÷ 900 = 2,8 → 3 meses depois de dezembro de 2026
        assertEquals(Previsao.EmMeses(3, YearMonth.of(2027, 3), parcial = true), tela.previsaoEssencial)
    }

    @Test
    fun `casa inteira mostra ja gasto, quanto falta e o mes`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        val tela = viewModel().tela

        assertEquals(Total(80_000, semPreco = 0), tela.jaGasto)
        assertEquals("não preciso fica fora", Total(315_000, semPreco = 1), tela.faltaCasaInteira)
        assertEquals(1, tela.semPrecoCasaInteira)
        assertEquals(Previsao.EmMeses(3, YearMonth.of(2027, 3), parcial = true), tela.previsaoCasaInteira)
    }

    @Test
    fun `sem valor por mes nao ha previsao`() = runTest {
        prepararCasa(conta, casas, casaDaAna(guardarPorMesCentavos = null), plano)
        val tela = viewModel().tela
        assertEquals(Previsao.SemPrevisao, tela.previsaoEssencial)
        assertEquals(Previsao.SemPrevisao, tela.previsaoCasaInteira)
    }

    @Test
    fun `proximos passos e porcentagem de todos os itens do comodo`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        val tela = viewModel().tela

        assertEquals(listOf("geladeira", "panela", "liquidificador"), tela.proximosPassos.map { it.id })
        val cozinha = tela.comodos.first { it.comodo.id == "cozinha" }
        assertEquals("1 resolvido de 4 válidos", 25, cozinha.progresso.porcentagem)
        val sala = tela.comodos.first { it.comodo.id == "sala" }
        assertEquals("só tinha um não preciso", null, sala.progresso.porcentagem)
    }

    @Test
    fun `tocar num passo ou num comodo pede para a Casa abrir`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        val vm = viewModel()
        vm.abrirItem(vm.tela.proximosPassos.first())
        assertEquals(PedidoAbertura("cozinha", "geladeira"), abertura.pedido.value)
        vm.abrirComodo("sala")
        assertEquals(PedidoAbertura("sala"), abertura.pedido.value)
    }

    @Test
    fun `marcar na Casa muda o Inicio na hora`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        val vm = viewModel()
        val geladeira = vm.tela.proximosPassos.first()
        casas.salvarItem("c1", geladeira, geladeira.copy(situacao = Situacao.JA_TENHO), 0, "ana")
        assertEquals(2, vm.tela.progresso.resolvidos)
        assertTrue(vm.tela.proximosPassos.none { it.id == "geladeira" })
    }

    @Test
    fun `porcentagem paga conta o gasto sobre o gasto mais o que falta`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        // 800 ÷ (800 + 3.150) = 20,2% → 20, arredondado para baixo
        assertEquals(20, viewModel().tela.porcentagemPaga)
    }

    @Test
    fun `porcentagem paga e zero sem nada pago`() = runTest {
        val semCompras = plano.copy(itens = plano.itens.map { it.copy(situacao = Situacao.FALTA, valorPagoCentavos = null) })
        prepararCasa(conta, casas, casaDaAna(), semCompras)
        assertEquals(0, viewModel().tela.porcentagemPaga)
    }

    @Test
    fun `porcentagem paga fica nula sem nada gasto nem preco a gastar`() = runTest {
        val semPreco = plano.copy(itens = listOf(item("panela", ordem = 1)))
        prepararCasa(conta, casas, casaDaAna(), semPreco)
        assertNull(viewModel().tela.porcentagemPaga)
    }

    @Test
    fun `comeca marcando a primeira proxima compra, no comodo dela`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        val tela = viewModel().tela
        assertEquals("cozinha", tela.comodoAberto?.comodo?.id)
        assertEquals("geladeira", tela.itemMarcado?.id)
        assertEquals("cozinha", tela.cena?.cena?.comodo)
    }

    @Test
    fun `trocar de comodo marca o primeiro que falta nele, e comodo sem falta fica sem marca`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        val vm = viewModel()
        vm.trocarComodo(1)
        assertEquals("sala", vm.tela.comodoAberto?.comodo?.id)
        assertNull("a sala só tem um não preciso", vm.tela.itemMarcado)
        vm.trocarComodo(1)
        assertEquals("dá a volta", "cozinha", vm.tela.comodoAberto?.comodo?.id)
        assertEquals("geladeira", vm.tela.itemMarcado?.id)
        vm.trocarComodo(-1)
        assertEquals("sala", vm.tela.comodoAberto?.comodo?.id)
    }

    @Test
    fun `tocar numa compra marca o item e leva a cena ao comodo dele`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        val vm = viewModel()
        vm.trocarComodo(1)
        val liquidificador = vm.tela.proximosPassos.first { it.id == "liquidificador" }
        vm.marcarItem(liquidificador)
        assertEquals("cozinha", vm.tela.comodoAberto?.comodo?.id)
        assertEquals("liquidificador", vm.tela.itemMarcado?.id)
    }

    @Test
    fun `item marcado que saiu do falta passa a marca para o proximo`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        val vm = viewModel()
        val geladeira = vm.tela.itemMarcado!!
        casas.salvarItem("c1", geladeira, geladeira.copy(situacao = Situacao.COMPREI), 0, "ana")
        assertEquals("panela", vm.tela.itemMarcado?.id)
    }

    @Test
    fun `comodo e item escolhidos voltam depois de recriar a tela`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        val salvo = SavedStateHandle(mapOf("inicio_comodo" to "cozinha", "inicio_item" to "liquidificador"))
        assertEquals("liquidificador", viewModel(salvo).tela.itemMarcado?.id)
    }
}
