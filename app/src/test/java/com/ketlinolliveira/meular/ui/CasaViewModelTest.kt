package com.ketlinolliveira.meular.ui

import androidx.lifecycle.SavedStateHandle
import com.ketlinolliveira.meular.dados.RepositorioCasaFalso
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogoFalso
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCenasFalso
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.CasaCompleta
import com.ketlinolliveira.meular.dominio.ComQuem
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Fase
import com.ketlinolliveira.meular.dominio.Imovel
import com.ketlinolliveira.meular.dominio.Mobilia
import com.ketlinolliveira.meular.dominio.Origem
import com.ketlinolliveira.meular.dominio.Pretende
import com.ketlinolliveira.meular.dominio.Prioridade
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.TipoImovel
import com.ketlinolliveira.meular.dominio.Usuario
import com.ketlinolliveira.meular.dominio.item
import com.ketlinolliveira.meular.ui.casa.AberturaCasa
import com.ketlinolliveira.meular.ui.casa.CasaViewModel
import com.ketlinolliveira.meular.ui.casa.EstadoCasa
import com.ketlinolliveira.meular.ui.casa.TelaCasa
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class CasaViewModelTest {

    @get:Rule
    val regra = RegraDispatcherPrincipal()

    private val agora = Instant.parse("2026-12-20T12:00:00Z")
    private val conta = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
    private val casas = RepositorioCasaFalso()
    private val abertura = AberturaCasa()

    private val casa = Casa(
        id = "c1", donoId = "ana", membros = listOf("ana"), fase = Fase.VOU_ME_MUDAR,
        comQuem = ComQuem.SOZINHO, uf = "BA", dataMudanca = null, guardarPorMesCentavos = 90_000,
        jaGuardadoCentavos = 50_000, ultimoConvite = null,
        imovel = Imovel(Pretende.ALUGAR, TipoImovel.APARTAMENTO, Mobilia.VAZIO, 1, 1, emptyList()),
    )

    init {
        conta.usuarios.value = mapOf("ana" to Usuario("ana", "Ana", "ana@exemplo.com", "c1"))
        casas.abertas.value = mapOf(
            "c1" to CasaCompleta(
                casa = casa,
                comodos = listOf(Comodo("cozinha", "cozinha", "Cozinha", 0), Comodo("sala", "sala", "Sala", 1)),
                itens = listOf(
                    item("geladeira", estimado = 300_000, ordem = 1),
                    item("fogao", estimado = 100_000, ordem = 2),
                    item("panela", ordem = 3),
                    item("liquidificador", Prioridade.IMPORTANTE, estimado = 15_000, ordem = 4),
                    item("sofa", Prioridade.ESSENCIAL, estimado = 200_000, comodoId = "sala"),
                ),
            ),
        )
    }

    private fun TestScope.viewModel(estadoSalvo: SavedStateHandle = SavedStateHandle()): CasaViewModel {
        val vm = CasaViewModel(estadoSalvo, conta, casas, RepositorioCatalogoFalso(), RepositorioCenasFalso(), Clock.fixed(agora, ZoneOffset.UTC), abertura)
        // A tela só monta enquanto alguém observa, como a aba aberta faria.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    private val CasaViewModel.tela: TelaCasa get() = (estado.value as EstadoCasa.Pronta).tela
    private fun TelaCasa.item(id: String) = itens.first { it.id == id }

    @Test
    fun `mostra os totais da casa e o primeiro comodo`() = runTest {
        val tela = viewModel().tela
        assertEquals(0, tela.progresso.resolvidos)
        assertEquals(4, tela.progresso.validos)
        assertEquals(600_000L, tela.faltaEssencial.centavos)
        assertEquals("panela sem preço", 1, tela.faltaEssencial.semPreco)
        assertEquals("cozinha", tela.comodoAberto?.id)
        assertEquals(
            "ordem de compra: prioridade, preço, sem preço no fim",
            listOf("fogao", "geladeira", "panela", "liquidificador"),
            tela.lista.map { it.id },
        )
        assertEquals(1, tela.resumoAberto?.emFaltaPorPrioridade?.get(Prioridade.IMPORTANTE))
    }

    @Test
    fun `sem permissao mostra erro e sem casa fica carregando`() = runTest {
        casas.negarLeitura = true
        val vm = viewModel()
        assertEquals("tenta de novo antes de desistir", EstadoCasa.Carregando, vm.estado.value)
        advanceTimeBy(10_000); runCurrent()
        assertEquals(EstadoCasa.Erro, vm.estado.value)

        casas.negarLeitura = false
        conta.usuarios.value = mapOf("ana" to Usuario("ana", "Ana", "ana@exemplo.com", null))
        assertEquals(EstadoCasa.Carregando, viewModel().estado.value)
    }

    @Test
    fun `comprei desconta do guardado e desfazer devolve`() = runTest {
        val vm = viewModel()
        vm.abrirItem("fogao")
        vm.comprei("fogao", valorPagoCentavos = 80_000, descontar = true)

        var tela = vm.tela
        assertEquals("desconta no máximo o guardado", 0L, tela.casa.jaGuardadoCentavos)
        assertEquals(50_000L, tela.item("fogao").descontadoDoGuardadoCentavos)
        assertEquals(Situacao.COMPREI, tela.item("fogao").situacao)
        assertEquals(agora, tela.item("fogao").resolvidoEm)
        assertNull("painel fecha", tela.itemAberto)
        assertEquals(1, tela.progresso.resolvidos)
        assertEquals(500_000L, tela.faltaEssencial.centavos)
        assertEquals(listOf("fogao"), tela.resolvidos.map { it.id })

        vm.voltarParaLista("fogao")
        tela = vm.tela
        assertEquals(50_000L, tela.casa.jaGuardadoCentavos)
        assertEquals(0L, tela.item("fogao").descontadoDoGuardadoCentavos)
        assertEquals(Situacao.FALTA, tela.item("fogao").situacao)
        assertEquals(600_000L, tela.faltaEssencial.centavos)
    }

    @Test
    fun `comprei sem descontar nao mexe no guardado`() = runTest {
        val vm = viewModel()
        vm.comprei("fogao", valorPagoCentavos = 80_000, descontar = false)
        assertEquals(50_000L, vm.tela.casa.jaGuardadoCentavos)
        assertEquals(0L, casas.itensSalvos.single().third)
    }

    @Test
    fun `nao preciso sai das contas e vai para a sua secao`() = runTest {
        val vm = viewModel()
        vm.naoPreciso("panela")
        val tela = vm.tela
        assertEquals(3, tela.progresso.validos)
        assertEquals(0, tela.faltaEssencial.semPreco)
        assertEquals(listOf("panela"), tela.naoPreciso.map { it.id })
        assertTrue(tela.lista.none { it.id == "panela" })
    }

    @Test
    fun `preco grava so quando a pessoa para de digitar`() = runTest {
        val vm = viewModel()
        vm.mudarPreco("panela", 2_000)
        vm.mudarPreco("panela", 25_000)
        advanceTimeBy(500); runCurrent()
        assertTrue("ainda digitando", casas.itensSalvos.isEmpty())

        advanceTimeBy(200); runCurrent()
        assertEquals(1, casas.itensSalvos.size)
        assertEquals(25_000L, vm.tela.item("panela").precoEditadoCentavos)
        assertEquals("total acompanha", 625_000L, vm.tela.faltaEssencial.centavos)
        assertEquals(0, vm.tela.faltaEssencial.semPreco)

        vm.voltarAEstimativa("panela")
        assertNull(vm.tela.item("panela").precoEditadoCentavos)
    }

    @Test
    fun `fechar o painel grava o preco que estava esperando`() = runTest {
        val vm = viewModel()
        vm.abrirItem("fogao")
        vm.mudarPreco("fogao", 90_000)
        vm.fecharItem()
        assertEquals(90_000L, vm.tela.item("fogao").precoEditadoCentavos)
    }

    @Test
    fun `marcar logo depois de mudar o preco guarda os dois`() = runTest {
        val vm = viewModel()
        vm.mudarPreco("fogao", 90_000)
        vm.jaTenho("fogao")
        val fogao = vm.tela.item("fogao")
        assertEquals(90_000L, fogao.precoEditadoCentavos)
        assertEquals(Situacao.JA_TENHO, fogao.situacao)
        advanceTimeBy(1_000); runCurrent()
        assertEquals("não regrava depois", 2, casas.itensSalvos.size)
    }

    @Test
    fun `filtro mostra so a prioridade escolhida`() = runTest {
        val vm = viewModel()
        vm.filtrar(Prioridade.IMPORTANTE)
        assertEquals(listOf("liquidificador"), vm.tela.lista.map { it.id })
        vm.abrirComodo("sala")
        assertNull("trocar de cômodo limpa o filtro", vm.tela.filtro)
        assertEquals(listOf("sofa"), vm.tela.lista.map { it.id })
    }

    @Test
    fun `item manual cria, edita e exclui, item do catalogo nao exclui`() = runTest {
        val vm = viewModel()
        vm.criarItem("Escorredor", Prioridade.PODE_ESPERAR, 3_000)
        val novo = vm.tela.itens.single { it.origem == Origem.MANUAL }
        assertEquals("cozinha", novo.comodoId)
        assertEquals(3_000L, novo.precoEditadoCentavos)
        assertEquals(5, novo.ordem)

        vm.editarItem(novo.id, "Escorredor de pratos", Prioridade.IMPORTANTE, null)
        assertEquals("Escorredor de pratos", vm.tela.item(novo.id).nome)

        vm.excluirItem(novo.id)
        vm.excluirItem("geladeira")
        assertTrue(vm.tela.itens.none { it.id == novo.id })
        assertTrue(vm.tela.itens.any { it.id == "geladeira" })
    }

    @Test
    fun `comodo cria, renomeia e remove com os itens`() = runTest {
        val vm = viewModel()
        vm.criarComodo("Varanda")
        val varanda = vm.tela.comodos.last()
        assertEquals("Varanda", varanda.nome)
        assertEquals("abre o novo", varanda.id, vm.tela.comodoAberto?.id)

        vm.renomearComodo("sala", "Sala de estar")
        assertEquals("Sala de estar", vm.tela.comodos.first { it.id == "sala" }.nome)

        vm.removerComodo("cozinha")
        val tela = vm.tela
        assertTrue(tela.comodos.none { it.id == "cozinha" })
        assertTrue(tela.itens.none { it.comodoId == "cozinha" })
        assertEquals("volta para o primeiro", "sala", tela.comodoAberto?.id)
        assertEquals(200_000L, tela.faltaEssencial.centavos)
    }

    @Test
    fun `comodo escolhido volta depois que o Android fecha o app`() = runTest {
        val salvo = SavedStateHandle()
        viewModel(salvo).abrirComodo("sala")
        assertEquals("sala", viewModel(salvo).tela.comodoAberto?.id)
    }

    @Test
    fun `pedido do inicio abre o comodo e o painel do item`() = runTest {
        val vm = viewModel()
        vm.filtrar(Prioridade.IMPORTANTE)
        abertura.abrir("sala", "sofa")
        val tela = vm.tela
        assertEquals("sala", tela.comodoAberto?.id)
        assertEquals("sofa", tela.itemAberto?.id)
        assertNull("filtro volta para Todos", tela.filtro)
        assertNull("pedido atendido", abertura.pedido.value)
    }

    // --- Casa em 3D ---

    @Test
    fun `setas do 3D dao a volta e continuam no 3D`() = runTest {
        val vm = viewModel()
        vm.verEm3d()
        assertTrue(vm.tela.vendo3d)
        vm.irParaComodo(1)
        assertEquals("sala", vm.tela.comodoAberto?.id)
        vm.irParaComodo(1)
        assertEquals("volta para o primeiro", "cozinha", vm.tela.comodoAberto?.id)
        vm.irParaComodo(-1)
        assertEquals("e para trás também", "sala", vm.tela.comodoAberto?.id)
        assertTrue(vm.tela.vendo3d)
    }

    @Test
    fun `comodo sem cena entra na volta sem cena`() = runTest {
        val vm = viewModel()
        vm.criarComodo("Varanda")
        vm.abrirComodo("cozinha")
        vm.verEm3d()
        assertNotNull(vm.tela.cenaAberta)
        vm.irParaComodo(-1)
        val tela = vm.tela
        assertEquals("Varanda", tela.comodoAberto?.nome)
        assertNull("criado pela pessoa: imagem grande no lugar da cena", tela.cenaAberta)
        assertTrue(tela.vendo3d)
    }

    @Test
    fun `numeros do 3D sao os do comodo inteiro, iguais aos do cabecalho`() = runTest {
        val vm = viewModel()
        vm.verEm3d()
        vm.jaTenho("fogao")
        val resumo = vm.tela.resumoAberto!!
        assertEquals(1, resumo.progresso.resolvidos)
        assertEquals(4, resumo.progresso.validos)
        assertEquals(315_000L, resumo.falta.centavos)
        assertEquals("panela sem preço", 1, resumo.falta.semPreco)
    }

    @Test
    fun `fila do comodo ignora o filtro e poe os resolvidos no fim`() = runTest {
        val vm = viewModel()
        vm.filtrar(Prioridade.IMPORTANTE)
        vm.jaTenho("fogao")
        vm.verEm3d()
        assertEquals(listOf("liquidificador"), vm.tela.lista.map { it.id })
        assertEquals(listOf("geladeira", "panela", "liquidificador", "fogao"), vm.tela.filaDoComodo.map { it.id })
    }

    @Test
    fun `pedido do inicio fecha o 3D`() = runTest {
        val vm = viewModel()
        vm.verEm3d()
        abertura.abrir("sala", null)
        assertFalse(vm.tela.vendo3d)
        assertEquals("sala", vm.tela.comodoAberto?.id)
    }

    @Test
    fun `voltar do 3D mantem o comodo que a pessoa via`() = runTest {
        val vm = viewModel()
        vm.verEm3d()
        vm.irParaComodo(1)
        vm.sairDo3d()
        assertFalse(vm.tela.vendo3d)
        assertEquals("sala", vm.tela.comodoAberto?.id)
    }

    @Test
    fun `3D volta depois que o Android fecha o app`() = runTest {
        val salvo = SavedStateHandle()
        viewModel(salvo).apply { abrirComodo("sala"); verEm3d() }
        val tela = viewModel(salvo).tela
        assertTrue(tela.vendo3d)
        assertEquals("sala", tela.comodoAberto?.id)
    }

    @Test
    fun `recusa passageira logo depois de criar a casa nao vira erro`() = runTest {
        casas.leiturasNegadas = 2
        val vm = viewModel()
        advanceTimeBy(2_000); runCurrent()
        assertTrue(vm.estado.value is EstadoCasa.Pronta)
    }
}
