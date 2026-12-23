package com.ketlinolliveira.meular.ui

import androidx.lifecycle.SavedStateHandle
import com.ketlinolliveira.meular.dados.RepositorioCasaFalso
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogoFalso
import com.ketlinolliveira.meular.dominio.ComQuem
import com.ketlinolliveira.meular.dominio.Fase
import com.ketlinolliveira.meular.dominio.GeradorPlano
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.Mobilia
import com.ketlinolliveira.meular.dominio.Origem
import com.ketlinolliveira.meular.dominio.Plano
import com.ketlinolliveira.meular.dominio.Prioridade
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.Uf
import com.ketlinolliveira.meular.dominio.catalogoReal
import com.ketlinolliveira.meular.dominio.item
import com.ketlinolliveira.meular.ui.perfil.EditarCasaViewModel
import com.ketlinolliveira.meular.ui.perfil.SecaoEdicao
import com.ketlinolliveira.meular.ui.questionario.OpcaoMensal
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

class EditarCasaViewModelTest {

    @get:Rule
    val regra = RegraDispatcherPrincipal()

    private val agora = Instant.parse("2026-12-20T12:00:00Z")
    private val conta = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
    private val casas = RepositorioCasaFalso()
    private val casa = casaDaAna()

    /** Plano de 1 quarto, vazio, com uma compra, um preço editado e um item manual. */
    private val plano: Plano = GeradorPlano.gerar(casa.imovel, casa.uf, catalogoReal).let { base ->
        val manual = item("manual1", Prioridade.IMPORTANTE, comodoId = "cozinha", origem = Origem.MANUAL, editado = 3_000)
        Plano(
            base.comodos,
            base.itens.map {
                when (it.id) {
                    "cozinha_geladeira" -> it.copy(situacao = Situacao.COMPREI, valorPagoCentavos = 210_000, resolvidoEm = agora)
                    "cozinha_fogao" -> it.copy(precoEditadoCentavos = 77_700)
                    else -> it
                }
            } + manual,
        )
    }

    init {
        prepararCasa(conta, casas, casa, plano)
    }

    private fun viewModel(secao: SecaoEdicao) = EditarCasaViewModel(
        SavedStateHandle(mapOf(EditarCasaViewModel.ARG_SECAO to secao.name)),
        conta, casas, RepositorioCatalogoFalso(), Clock.fixed(agora, ZoneOffset.UTC),
    )

    private fun atual() = casas.abertas.value.getValue("c1")
    private fun itemAtual(id: String): Item = atual().itens.first { it.id == id }

    @Test
    fun `abre com as respostas atuais`() = runTest {
        val r = viewModel(SecaoEdicao.RITMO).estado.value.respostas!!
        assertEquals(2, r.passo)
        assertEquals(ComQuem.SOZINHO, r.comQuem)
        assertEquals(OpcaoMensal.R900, r.opcaoMensal)
        assertEquals(50_000L, r.jaGuardadoCentavos)
        assertEquals(Uf.BA, r.uf)
    }

    @Test
    fun `editar a fase grava so a casa`() = runTest {
        val vm = viewModel(SecaoEdicao.FASE)
        vm.escolherFase(Fase.JA_MORO)
        vm.salvar()
        assertEquals(Fase.JA_MORO, atual().casa.fase)
        assertTrue(vm.estado.value.concluida)
        assertTrue(casas.planosAplicados.isEmpty())
    }

    @Test
    fun `editar o ritmo grava valor por mes e guardado`() = runTest {
        val vm = viewModel(SecaoEdicao.RITMO)
        vm.escolherComQuem(ComQuem.PARCEIRO)
        vm.escolherOpcaoMensal(OpcaoMensal.OUTRO)
        vm.mudarOutroValor(123_400)
        vm.mudarJaGuardado(null)
        vm.salvar()
        val salva = atual().casa
        assertEquals(ComQuem.PARCEIRO, salva.comQuem)
        assertEquals(123_400L, salva.guardarPorMesCentavos)
        assertEquals("em branco é zero", 0L, salva.jaGuardadoCentavos)
    }

    @Test
    fun `desconto feito enquanto editava nao e desfeito`() = runTest {
        val vm = viewModel(SecaoEdicao.RITMO)
        // A outra pessoa comprou descontando R$ 300 enquanto a Ana editava.
        casas.abertas.value = mapOf("c1" to atual().copy(casa = atual().casa.copy(jaGuardadoCentavos = 20_000)))
        vm.escolherComQuem(ComQuem.PARCEIRO)
        vm.salvar()
        assertEquals(20_000L, atual().casa.jaGuardadoCentavos)
    }

    @Test
    fun `mudar os quartos mostra o resumo e so grava ao confirmar`() = runTest {
        val vm = viewModel(SecaoEdicao.IMOVEL)
        vm.mudarQuartos(2)
        vm.salvar()

        val resumo = vm.estado.value.resumo
        assertNotNull(resumo)
        assertEquals(listOf("quarto_2"), resumo!!.comodosNovos.map { it.id })
        assertTrue("nada gravado ainda", casas.planosAplicados.isEmpty())

        vm.confirmar()
        assertTrue(vm.estado.value.concluida)
        assertEquals(2, atual().casa.imovel.quartos)
        assertTrue(atual().comodos.any { it.id == "quarto_2" })
        assertEquals("a compra continua", Situacao.COMPREI, itemAtual("cozinha_geladeira").situacao)
        assertEquals(77_700L, itemAtual("cozinha_fogao").precoEditadoCentavos)
        assertTrue(atual().itens.any { it.id == "manual1" })
    }

    @Test
    fun `cancelar o resumo nao grava`() = runTest {
        val vm = viewModel(SecaoEdicao.IMOVEL)
        vm.mudarQuartos(2)
        vm.salvar()
        vm.cancelarResumo()
        assertNull(vm.estado.value.resumo)
        assertFalse(vm.estado.value.concluida)
        assertEquals(1, atual().casa.imovel.quartos)
    }

    @Test
    fun `imovel sem mudanca no plano grava direto, sem resumo`() = runTest {
        val vm = viewModel(SecaoEdicao.IMOVEL)
        vm.escolherPretende(com.ketlinolliveira.meular.dominio.Pretende.COMPRAR)
        vm.salvar()
        assertNull(vm.estado.value.resumo)
        assertTrue(vm.estado.value.concluida)
        assertEquals(com.ketlinolliveira.meular.dominio.Pretende.COMPRAR, atual().casa.imovel.pretende)
    }

    @Test
    fun `refazer o plano passa pelas 4 etapas e nao perde a compra`() = runTest {
        val vm = viewModel(SecaoEdicao.REFAZER)
        assertEquals(1, vm.estado.value.passo)
        vm.escolherFase(Fase.JA_MORO); vm.avancar()
        vm.escolherOpcaoMensal(OpcaoMensal.R400); vm.avancar()
        vm.escolherMobilia(Mobilia.SEMI); vm.avancar()
        assertEquals(4, vm.estado.value.passo)

        // No passo 4: a compra fica travada, um item em falta vira "já tenho".
        val previa = vm.estado.value.previa!!
        assertEquals(Situacao.COMPREI, previa.itens.first { it.id == "cozinha_geladeira" }.situacao)
        vm.alternarItem("cozinha_geladeira")
        vm.alternarItem("cozinha_lixeira_cozinha")
        assertEquals(1, vm.estado.value.alternados)

        vm.salvar()
        val resumo = vm.estado.value.resumo!!
        assertTrue("fogão passa a vir com o imóvel", resumo.passaramAVirComImovel.any { it.id == "cozinha_fogao" })
        vm.confirmar()

        val salva = atual()
        assertEquals(Fase.JA_MORO, salva.casa.fase)
        assertEquals(40_000L, salva.casa.guardarPorMesCentavos)
        assertEquals(Mobilia.SEMI, salva.casa.imovel.mobilia)
        assertEquals(Situacao.COMPREI, itemAtual("cozinha_geladeira").situacao)
        assertEquals(210_000L, itemAtual("cozinha_geladeira").valorPagoCentavos)
        assertEquals(Situacao.JA_TENHO, itemAtual("cozinha_lixeira_cozinha").situacao)
        assertEquals(agora, itemAtual("cozinha_lixeira_cozinha").resolvidoEm)
        assertEquals(Situacao.JA_TENHO, itemAtual("cozinha_fogao").situacao)
        assertEquals("preço da pessoa fica", 77_700L, itemAtual("cozinha_fogao").precoEditadoCentavos)
        assertTrue(salva.itens.any { it.id == "manual1" })
    }

    @Test
    fun `voltar no refazer volta um passo e no primeiro fecha`() = runTest {
        val vm = viewModel(SecaoEdicao.REFAZER)
        assertFalse(vm.voltar())
        vm.avancar()
        assertTrue(vm.voltar())
        assertEquals(1, vm.estado.value.passo)
    }

    @Test
    fun `respostas voltam depois que o Android fecha o app`() = runTest {
        val salvo = SavedStateHandle(mapOf(EditarCasaViewModel.ARG_SECAO to SecaoEdicao.FASE.name))
        EditarCasaViewModel(salvo, conta, casas, RepositorioCatalogoFalso(), Clock.fixed(agora, ZoneOffset.UTC))
            .escolherFase(Fase.SONHANDO)
        val depois = EditarCasaViewModel(salvo, conta, casas, RepositorioCatalogoFalso(), Clock.fixed(agora, ZoneOffset.UTC))
        assertEquals(Fase.SONHANDO, depois.estado.value.respostas?.fase)
    }
}
