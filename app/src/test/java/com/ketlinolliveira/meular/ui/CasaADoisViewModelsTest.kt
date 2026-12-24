package com.ketlinolliveira.meular.ui

import com.ketlinolliveira.meular.dados.ConvitePendenteFalso
import com.ketlinolliveira.meular.dados.RepositorioCasaFalso
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import com.ketlinolliveira.meular.dados.RepositorioMembrosFalso
import com.ketlinolliveira.meular.dominio.CasaCompleta
import com.ketlinolliveira.meular.dominio.Convite
import com.ketlinolliveira.meular.dominio.ResultadoConvite
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Usuario
import com.ketlinolliveira.meular.ui.convite.AceitarConviteViewModel
import com.ketlinolliveira.meular.ui.convite.EstadoJuntos
import com.ketlinolliveira.meular.ui.convite.JuntosViewModel
import com.ketlinolliveira.meular.ui.navegacao.RaizViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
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
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class CasaADoisViewModelsTest {

    @get:Rule
    val regra = RegraDispatcherPrincipal()

    private val agora = Instant.parse("2026-12-23T12:00:00Z")
    private val relogio = Clock.fixed(agora, ZoneOffset.UTC)
    private val conta = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
    private val casas = RepositorioCasaFalso()
    private val membros = RepositorioMembrosFalso()
    private val pendente = ConvitePendenteFalso()

    private fun prepararCasa(membrosDaCasa: List<String> = listOf("ana"), ultimoConvite: String? = null) {
        val casa = casaDaAna().copy(membros = membrosDaCasa, ultimoConvite = ultimoConvite)
        conta.usuarios.value = mapOf(
            "ana" to Usuario("ana", "Ana", "ana@exemplo.com", casa.id),
            "bia" to Usuario("bia", "Bia", "bia@exemplo.com", casa.id),
        )
        casas.abertas.value = mapOf(casa.id to CasaCompleta(casa, emptyList(), emptyList()))
    }

    // --- aceitar ---

    @Test
    fun `aceitar esquece o convite quando deu certo`() = runTest {
        pendente.guardar("abcdefgh2345")
        val vm = AceitarConviteViewModel(conta, membros, pendente)
        vm.aceitar("abcdefgh2345")
        assertEquals(listOf("abcdefgh2345" to "ana"), membros.aceitos)
        assertNull(pendente.codigo.value)
        assertNull(vm.estado.value.erro)
    }

    @Test
    fun `convite vencido mostra o motivo e continua esperando resposta`() = runTest {
        pendente.guardar("abcdefgh2345")
        membros.proximoResultado = ResultadoConvite.VENCIDO
        val vm = AceitarConviteViewModel(conta, membros, pendente)
        vm.aceitar("abcdefgh2345")
        assertEquals(ResultadoConvite.VENCIDO, vm.estado.value.erro)
        assertEquals("abcdefgh2345", pendente.codigo.value)
        assertFalse(vm.estado.value.enviando)
    }

    @Test
    fun `agora nao esquece o convite sem entrar`() = runTest {
        pendente.guardar("abcdefgh2345")
        AceitarConviteViewModel(conta, membros, pendente).recusar()
        assertNull(pendente.codigo.value)
        assertTrue(membros.aceitos.isEmpty())
    }

    // --- raiz ---

    @Test
    fun `quem foi removida volta para outra casa e recebe o aviso`() = runTest {
        prepararCasa()
        val raiz = RaizViewModel(conta, membros, pendente)
        membros.acesso.value = mapOf("c1" to true)
        assertFalse(raiz.removida.value)
        membros.acesso.value = mapOf("c1" to false)
        assertEquals(listOf("ana" to "c1"), membros.corrigidas)
        assertTrue(raiz.removida.value)
        raiz.avisoRemovidaVisto()
        assertFalse(raiz.removida.value)
    }

    @Test
    fun `sem troca de casa nao avisa`() = runTest {
        prepararCasa()
        membros.corrigirDevolve = false
        val raiz = RaizViewModel(conta, membros, pendente)
        membros.acesso.value = mapOf("c1" to false)
        assertFalse(raiz.removida.value)
    }

    @Test
    fun `a raiz mostra o convite esperando`() = runTest {
        val raiz = RaizViewModel(conta, membros, ConvitePendenteFalso("abcdefgh2345"))
        assertEquals("abcdefgh2345", raiz.convite.value)
    }

    // --- planejem a casa juntos ---

    private fun kotlinx.coroutines.test.TestScope.juntos(): JuntosViewModel {
        val vm = JuntosViewModel(conta, casas, membros, relogio)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    @Test
    fun `mostra o convite valido com o link`() = runTest {
        prepararCasa(ultimoConvite = "abcdefgh2345")
        membros.convites.value = mapOf("abcdefgh2345" to Convite("abcdefgh2345", "c1", "ana", agora.plusSeconds(3600)))
        val estado = juntos().estado.value as EstadoJuntos.Pronto
        assertEquals("abcdefgh2345", estado.convite?.codigo)
        assertEquals("https://meu-lar-c95d9.web.app/convite/abcdefgh2345", estado.link)
    }

    @Test
    fun `convite vencido ou de outra casa nao aparece`() = runTest {
        prepararCasa(ultimoConvite = "abcdefgh2345")
        membros.convites.value = mapOf("abcdefgh2345" to Convite("abcdefgh2345", "c1", "ana", agora.minusSeconds(1)))
        val vm = juntos()
        assertNull((vm.estado.value as EstadoJuntos.Pronto).convite)
        membros.convites.value = mapOf("abcdefgh2345" to Convite("abcdefgh2345", "outra", "ana", agora.plusSeconds(3600)))
        assertNull((vm.estado.value as EstadoJuntos.Pronto).convite)
    }

    @Test
    fun `a dois mostra o nome da outra pessoa`() = runTest {
        prepararCasa(membrosDaCasa = listOf("ana", "bia"))
        assertEquals("Bia", (juntos().estado.value as EstadoJuntos.Pronto).nomeOutro)
    }

    @Test
    fun `falha ao criar o convite vira aviso`() = runTest {
        prepararCasa()
        membros.deuCerto = false
        val vm = juntos()
        vm.criarConvite()
        assertEquals(listOf("criar"), membros.chamadas)
        assertTrue(vm.acao.value.erro != null)
        assertFalse(vm.acao.value.ocupado)
        vm.erroVisto()
        assertNull(vm.acao.value.erro)
    }

    @Test
    fun `sair e remover chamam o repositorio`() = runTest {
        prepararCasa(membrosDaCasa = listOf("ana", "bia"))
        val vm = juntos()
        vm.remover()
        vm.sair()
        assertEquals(listOf("remover", "sair"), membros.chamadas)
    }
}
