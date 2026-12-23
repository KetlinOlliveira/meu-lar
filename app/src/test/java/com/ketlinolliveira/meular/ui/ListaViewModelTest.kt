package com.ketlinolliveira.meular.ui

import com.ketlinolliveira.meular.dados.RepositorioCasaFalso
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import com.ketlinolliveira.meular.dados.RepositorioListaFalso
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.SituacaoContribuicao
import com.ketlinolliveira.meular.ui.lista.EstadoLista
import com.ketlinolliveira.meular.ui.lista.ListaViewModel
import com.ketlinolliveira.meular.ui.lista.TelaLista
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ListaViewModelTest {

    @get:Rule
    val regra = RegraDispatcherPrincipal()

    private val agora = Instant.parse("2026-12-20T12:00:00Z")
    private val conta = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
    private val casas = RepositorioCasaFalso()
    private val listas = RepositorioListaFalso(casas)

    private fun TestScope.viewModel(comLista: Boolean = true): ListaViewModel {
        prepararCasa(conta, casas, casaDaAna().copy(listaSlug = if (comLista) SLUG else null), planoDaLista)
        if (comLista) listas.listas.value = mapOf(SLUG to listaDaAna())
        val vm = ListaViewModel(conta, casas, listas, Clock.fixed(agora, ZoneOffset.UTC))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    private fun ListaViewModel.tela(): TelaLista = (estado.value as EstadoLista.Pronta).tela

    @Test
    fun `sem lista a tela oferece criar`() = runTest {
        assertEquals(EstadoLista.SemLista, viewModel(comLista = false).estado.value)
    }

    @Test
    fun `mostra quem reservou e as contribuicoes informadas`() = runTest {
        val tela = viewModel().tela()
        assertEquals("Bia", tela.reservas.single().reserva.nome)
        assertFalse(tela.reservas.single().recebido)
        assertEquals(15_000L, tela.informadas.single().valorCentavos)
        assertEquals(1, tela.disponiveis)
    }

    @Test
    fun `recebemos marca o item da casa como ja tenho e a reserva fica`() = runTest {
        val vm = viewModel()
        vm.recebemos("geladeira")
        val geladeira = casas.abertas.value.getValue("c1").itens.first { it.id == "geladeira" }
        assertEquals(Situacao.JA_TENHO, geladeira.situacao)
        assertEquals(agora, geladeira.resolvidoEm)
        assertTrue(vm.tela().reservas.single().recebido)
    }

    @Test
    fun `cancelar a reserva libera o item`() = runTest {
        val vm = viewModel()
        vm.cancelarReserva("geladeira")
        assertTrue(vm.tela().reservas.isEmpty())
        assertEquals(2, vm.tela().disponiveis)
    }

    @Test
    fun `confirmar e somar poe o valor no guardado uma vez so`() = runTest {
        val vm = viewModel()
        vm.confirmar("p1", somar = true)
        vm.confirmar("p1", somar = true)
        assertEquals(50_000L + 15_000L, casas.abertas.value.getValue("c1").casa.jaGuardadoCentavos)
        assertEquals(SituacaoContribuicao.CONFIRMADA, vm.tela().confirmadas.single().situacao)
        assertEquals(15_000L, vm.tela().totalConfirmadoCentavos)
    }

    @Test
    fun `confirmar sem somar nao mexe no guardado`() = runTest {
        val vm = viewModel()
        vm.confirmar("p1", somar = false)
        assertEquals(50_000L, casas.abertas.value.getValue("c1").casa.jaGuardadoCentavos)
        assertTrue(vm.tela().informadas.isEmpty())
    }

    @Test
    fun `pausar e reabrir`() = runTest {
        val vm = viewModel()
        vm.pausar()
        assertFalse(vm.tela().lista.ativa)
        vm.reabrir()
        assertTrue(vm.tela().lista.ativa)
    }
}
