package com.ketlinolliveira.meular.ui

import com.ketlinolliveira.meular.dados.RepositorioCasaFalso
import com.ketlinolliveira.meular.dados.PreferenciaDicaFalsa
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogoFalso
import com.ketlinolliveira.meular.dominio.ComQuem
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Plano
import com.ketlinolliveira.meular.dominio.PassoDica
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
import org.junit.Assert.assertFalse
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

    private val preferenciaDica = PreferenciaDicaFalsa()

    private fun TestScope.viewModel(): InicioViewModel {
        val vm = InicioViewModel(conta, casas, RepositorioCatalogoFalso(), relogio, abertura, preferenciaDica)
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

    // --- balão do gatinho ---

    /** Casa com convite na conta: o plano tem um item comprado, então só "marcar" já está feito. */
    private val casaComParceiro = casaDaAna(guardarPorMesCentavos = null).copy(comQuem = ComQuem.PARCEIRO)

    @Test
    fun `balao abre na primeira fala que falta`() = runTest {
        prepararCasa(conta, casas, casaComParceiro, plano)
        val tela = viewModel().tela
        assertEquals(listOf(true, false, false), tela.passosDica.map { it.feito })
        assertTrue(tela.dicaAberta)
        assertEquals("marcar já está feito", 1, tela.falaInicial)
    }

    @Test
    fun `casa de quem mora sozinho tem dois passos`() = runTest {
        prepararCasa(conta, casas, casaDaAna(guardarPorMesCentavos = null), plano)
        assertEquals(listOf(PassoDica.MARCAR_ITENS, PassoDica.GUARDAR_POR_MES), viewModel().tela.passosDica.map { it.passo })
    }

    @Test
    fun `concluir um passo leva a fala ao proximo que falta`() = runTest {
        prepararCasa(conta, casas, casaComParceiro, plano)
        val vm = viewModel()
        casas.salvarCasa(casaComParceiro, casaComParceiro.copy(guardarPorMesCentavos = 90_000))
        assertEquals(2, vm.tela.falaInicial)
        assertTrue(vm.tela.dicaAberta)
    }

    @Test
    fun `fechado no X continua fechado ao reabrir o app`() = runTest {
        prepararCasa(conta, casas, casaComParceiro, plano)
        viewModel().fecharDica()
        assertFalse(viewModel().tela.dicaAberta)
    }

    @Test
    fun `tocar no gato abre e continua aberto ao reabrir o app`() = runTest {
        prepararCasa(conta, casas, casaComParceiro, plano)
        val vm = viewModel()
        vm.fecharDica()
        assertFalse(vm.tela.dicaAberta)
        vm.abrirDica()
        assertTrue(vm.tela.dicaAberta)
        assertTrue(viewModel().tela.dicaAberta)
    }

    @Test
    fun `com tudo feito o balao comeca fechado`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        val tela = viewModel().tela
        assertTrue(tela.dicaConcluida)
        assertFalse(tela.dicaAberta)
    }

    @Test
    fun `concluir o ultimo passo com o balao aberto mostra a frase final`() = runTest {
        val casa = casaDaAna(guardarPorMesCentavos = null)
        prepararCasa(conta, casas, casa, plano)
        val vm = viewModel()
        assertTrue(vm.tela.dicaAberta)
        casas.salvarCasa(casa, casa.copy(guardarPorMesCentavos = 90_000))
        assertTrue(vm.tela.dicaConcluida)
        assertTrue("fica aberto até a pessoa fechar", vm.tela.dicaAberta)
    }

    @Test
    fun `desfazer o que foi feito faz o passo voltar a faltar`() = runTest {
        prepararCasa(conta, casas, casaComParceiro, plano)
        val vm = viewModel()
        val fogao = plano.itens.first { it.id == "fogao" }
        casas.salvarItem("c1", fogao, fogao.copy(situacao = Situacao.FALTA, valorPagoCentavos = null), 0, "ana")
        assertFalse(vm.tela.passosDica.first().feito)
    }

    @Test
    fun `com e sem lista de presentes`() = runTest {
        prepararCasa(conta, casas, casaDaAna(), plano)
        assertFalse(viewModel().tela.temLista)
        prepararCasa(conta, casas, casaDaAna().copy(listaSlug = "abc123defg"), plano)
        assertTrue(viewModel().tela.temLista)
    }
}
