package com.ketlinolliveira.meular.ui

import androidx.lifecycle.SavedStateHandle
import com.ketlinolliveira.meular.dados.RepositorioCasaFalso
import com.ketlinolliveira.meular.dados.ConvitePendenteFalso
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import com.ketlinolliveira.meular.dados.RepositorioMembrosFalso
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogoFalso
import com.ketlinolliveira.meular.dominio.ComQuem
import com.ketlinolliveira.meular.dominio.Fase
import com.ketlinolliveira.meular.dominio.LimitesImovel
import com.ketlinolliveira.meular.dominio.Mobilia
import com.ketlinolliveira.meular.dominio.Origem
import com.ketlinolliveira.meular.dominio.Pretende
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.TipoImovel
import com.ketlinolliveira.meular.dominio.Uf
import com.ketlinolliveira.meular.dominio.UsoQuarto
import com.ketlinolliveira.meular.ui.navegacao.EstadoRaiz
import com.ketlinolliveira.meular.ui.navegacao.RaizViewModel
import com.ketlinolliveira.meular.dominio.Usuario
import com.ketlinolliveira.meular.ui.questionario.Gravacao
import com.ketlinolliveira.meular.ui.questionario.OpcaoMensal
import com.ketlinolliveira.meular.ui.questionario.QuestionarioViewModel
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class QuestionarioViewModelTest {

    @get:Rule
    val regra = RegraDispatcherPrincipal()

    private val conta = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
    private val casas = RepositorioCasaFalso()

    private fun viewModel(estadoSalvo: SavedStateHandle = SavedStateHandle()) =
        QuestionarioViewModel(estadoSalvo, conta, casas, RepositorioCatalogoFalso())

    /** Responde os passos 1 a 3 e chega ao passo 4. */
    private fun QuestionarioViewModel.ateOPasso4(mobilia: Mobilia = Mobilia.VAZIO) {
        escolherFase(Fase.VOU_ME_MUDAR); avancar()
        escolherComQuem(ComQuem.PARCEIRO); escolherOpcaoMensal(OpcaoMensal.R900); avancar()
        escolherPretende(Pretende.ALUGAR); escolherTipo(TipoImovel.APARTAMENTO); escolherMobilia(mobilia)
        escolherUf(Uf.BA); avancar()
    }

    // --- passos ---

    @Test
    fun `cada passo so avanca respondido`() {
        val vm = viewModel()
        vm.avancar()
        assertEquals(1, vm.estado.value.passo)

        vm.escolherFase(Fase.SONHANDO); vm.avancar()
        assertEquals(2, vm.estado.value.passo)

        vm.escolherComQuem(ComQuem.SOZINHO); vm.avancar()
        assertEquals("falta quanto guardar", 2, vm.estado.value.passo)
        vm.escolherOpcaoMensal(OpcaoMensal.OUTRO); vm.avancar()
        assertEquals("outro valor sem valor", 2, vm.estado.value.passo)
        vm.mudarOutroValor(55_000); vm.avancar()
        assertEquals(3, vm.estado.value.passo)

        vm.escolherPretende(Pretende.COMPRAR); vm.escolherTipo(TipoImovel.CASA); vm.escolherMobilia(Mobilia.VAZIO)
        vm.avancar()
        assertEquals("falta o estado", 3, vm.estado.value.passo)
        vm.escolherUf(Uf.SP); vm.avancar()
        assertEquals(4, vm.estado.value.passo)
        vm.avancar()
        assertEquals("não passa do 4", 4, vm.estado.value.passo)
    }

    @Test
    fun `voltar volta um passo e no primeiro devolve false`() {
        val vm = viewModel()
        assertFalse(vm.voltar())
        vm.escolherFase(Fase.JA_MORO); vm.avancar()
        assertTrue(vm.voltar())
        assertEquals(1, vm.estado.value.passo)
        assertEquals(Fase.JA_MORO, vm.estado.value.respostas.fase)
    }

    @Test
    fun `ainda nao sei deixa o valor mensal vazio`() {
        val vm = viewModel()
        vm.escolherOpcaoMensal(OpcaoMensal.NAO_SEI)
        assertNull(vm.estado.value.respostas.guardarPorMesCentavos)
        vm.escolherOpcaoMensal(OpcaoMensal.R600)
        assertEquals(60_000L, vm.estado.value.respostas.guardarPorMesCentavos)
    }

    @Test
    fun `quartos ficam entre os limites e o uso acompanha o numero de quartos`() {
        val vm = viewModel()
        vm.mudarQuartos(3)
        vm.escolherUsoQuarto(2, UsoQuarto.ESCRITORIO)
        vm.escolherUsoQuarto(0, UsoQuarto.VISITAS) // Quarto 1 não muda
        assertEquals(listOf(UsoQuarto.DORMIR, UsoQuarto.DORMIR, UsoQuarto.ESCRITORIO), vm.estado.value.respostas.usoQuartos)

        vm.mudarQuartos(2)
        assertEquals(listOf(UsoQuarto.DORMIR, UsoQuarto.DORMIR), vm.estado.value.respostas.usoQuartos)

        vm.mudarQuartos(0)
        assertEquals(LimitesImovel.QUARTOS_MIN, vm.estado.value.respostas.quartos)
        vm.mudarQuartos(99)
        assertEquals(LimitesImovel.QUARTOS_MAX, vm.estado.value.respostas.quartos)
        vm.mudarBanheiros(0)
        assertEquals(LimitesImovel.BANHEIROS_MIN, vm.estado.value.respostas.banheiros)
    }

    // --- passo 4 ---

    @Test
    fun `marcar, desmarcar e marcar todos contam no botao`() {
        val vm = viewModel()
        vm.ateOPasso4()
        assertEquals(0, vm.estado.value.itensMarcados)

        vm.alternarItem("cozinha_fogao")
        vm.alternarItem("sala_sofa")
        assertEquals(2, vm.estado.value.itensMarcados)
        vm.alternarItem("sala_sofa")
        assertEquals(1, vm.estado.value.itensMarcados)

        vm.marcarTodos("quarto_1", marcar = true)
        val itensDoQuarto = vm.estado.value.plano!!.itens.count { it.comodoId == "quarto_1" }
        assertEquals(itensDoQuarto, vm.estado.value.marcadosNo("quarto_1"))
        assertEquals(1 + itensDoQuarto, vm.estado.value.itensMarcados)

        vm.marcarTodos("quarto_1", marcar = false)
        assertEquals(1, vm.estado.value.itensMarcados)
    }

    @Test
    fun `o que vem com o imovel ja aparece marcado e marcar todos nao desmarca`() {
        val vm = viewModel()
        vm.ateOPasso4(Mobilia.SEMI)
        // fogão, geladeira e chuveiro do único banheiro
        assertEquals(3, vm.estado.value.itensMarcados)
        vm.marcarTodos("cozinha", marcar = false)
        assertEquals(Situacao.JA_TENHO, vm.estado.value.plano!!.itens.first { it.id == "cozinha_fogao" }.situacao)
    }

    @Test
    fun `o primeiro comodo abre sozinho no carrossel`() {
        val vm = viewModel()
        vm.ateOPasso4()
        assertEquals("cozinha", vm.estado.value.comodoAberto)
        vm.abrirComodo("sala")
        assertEquals("sala", vm.estado.value.comodoAberto)
    }

    // --- girar a tela e o Android fechar o app ---

    @Test
    fun `respostas voltam do estado salvo`() {
        val estadoSalvo = SavedStateHandle()
        val antes = viewModel(estadoSalvo)
        antes.ateOPasso4()
        antes.escolherData(LocalDate.of(2027, 7, 15))
        antes.alternarItem("cozinha_fogao")

        // Um ViewModel novo, com o mesmo estado salvo, é o que o Android entrega ao recriar o app.
        val depois = viewModel(estadoSalvo)
        assertEquals(antes.estado.value.respostas, depois.estado.value.respostas)
        assertEquals(4, depois.estado.value.passo)
        assertEquals(LocalDate.of(2027, 7, 15), depois.estado.value.respostas.data)
        assertEquals(1, depois.estado.value.itensMarcados)
    }

    @Test
    fun `estado salvo corrompido comeca do zero sem quebrar`() {
        val vm = viewModel(SavedStateHandle(mapOf("respostas" to "{isso não é json")))
        assertEquals(1, vm.estado.value.passo)
    }

    // --- concluir ---

    @Test
    fun `concluir grava a casa com as respostas e o plano`() {
        val vm = viewModel()
        vm.ateOPasso4()
        vm.escolherData(LocalDate.of(2027, 7, 15))
        vm.alternarItem("cozinha_geladeira")
        vm.concluir()

        val (casa, plano) = casas.casas.values.single()
        assertEquals("ana", casa.donoId)
        assertEquals(listOf("ana"), casa.membros)
        assertEquals(Fase.VOU_ME_MUDAR, casa.fase)
        assertEquals("BA", casa.uf)
        assertEquals(90_000L, casa.guardarPorMesCentavos)
        assertEquals(0L, casa.jaGuardadoCentavos)
        assertEquals(LocalDate.of(2027, 7, 15), casa.dataMudanca)
        assertEquals(listOf(UsoQuarto.DORMIR), casa.imovel.usoQuartos)
        val geladeira = plano.itens.first { it.id == "cozinha_geladeira" }
        assertEquals(Situacao.JA_TENHO, geladeira.situacao)
        assertEquals(Origem.CATALOGO, geladeira.origem)
        assertEquals(Gravacao.CONCLUIDA, vm.estado.value.gravacao)
    }

    @Test
    fun `dois toques em concluir nao criam duas casas`() {
        val vm = viewModel()
        vm.ateOPasso4()
        casas.servidor = CompletableDeferred() // o servidor demora a responder

        vm.concluir()
        vm.concluir()
        assertEquals(Gravacao.SALVANDO, vm.estado.value.gravacao)
        assertFalse(vm.estado.value.podeAvancar)

        casas.servidor!!.complete(Unit)
        vm.concluir() // e um terceiro toque depois de pronto
        assertEquals(1, casas.gravacoes.size)
        assertEquals(1, casas.casas.size)
        assertEquals(1, casas.idsCriados)
    }

    @Test
    fun `tentar de novo depois de erro regrava a mesma casa`() {
        val vm = viewModel()
        vm.ateOPasso4()
        casas.proximaFalha = true
        vm.concluir()
        assertEquals(Gravacao.ERRO, vm.estado.value.gravacao)
        assertTrue(vm.estado.value.podeAvancar)

        vm.concluir()
        assertEquals(Gravacao.CONCLUIDA, vm.estado.value.gravacao)
        assertEquals(listOf("casa1", "casa1"), casas.gravacoes.map { it.id })
        assertEquals(1, casas.casas.size)
        assertEquals("depois do erro confere usuarios/{uid}", 1, conta.chamadasGarantir)
    }

    @Test
    fun `o id da casa sobrevive ao Android fechar o app no meio da gravacao`() {
        val estadoSalvo = SavedStateHandle()
        val antes = viewModel(estadoSalvo)
        antes.ateOPasso4()
        casas.servidor = CompletableDeferred()
        antes.concluir()

        casas.servidor = null
        val depois = viewModel(estadoSalvo)
        depois.concluir()
        assertEquals(listOf("casa1", "casa1"), casas.gravacoes.map { it.id })
    }

    // --- Raiz ---

    @Test
    fun `raiz manda ao questionario quem nao tem casa e as abas quem tem`() {
        val raiz = RaizViewModel(conta, RepositorioMembrosFalso(), ConvitePendenteFalso())
        assertEquals(EstadoRaiz.SemCasa("ana"), raiz.estado.value)

        conta.usuarios.value = mapOf("ana" to Usuario("ana", "Ana", "ana@exemplo.com", casaAtivaId = null))
        assertEquals(EstadoRaiz.SemCasa("ana"), raiz.estado.value)

        conta.usuarios.value = mapOf("ana" to Usuario("ana", "Ana", "ana@exemplo.com", casaAtivaId = "casa1"))
        assertEquals(EstadoRaiz.ComCasa("ana", "casa1"), raiz.estado.value)

        conta.sair()
        assertEquals(EstadoRaiz.Deslogado, raiz.estado.value)
    }
}
