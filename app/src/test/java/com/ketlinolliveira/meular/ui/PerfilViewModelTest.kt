package com.ketlinolliveira.meular.ui

import com.ketlinolliveira.meular.dados.ConvitePendenteFalso
import com.ketlinolliveira.meular.dados.RepositorioCasaFalso
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogoFalso
import com.ketlinolliveira.meular.dominio.FatorUf
import com.ketlinolliveira.meular.dominio.GeradorPlano
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Uf
import com.ketlinolliveira.meular.dominio.catalogoReal
import com.ketlinolliveira.meular.ui.perfil.EstadoPerfil
import com.ketlinolliveira.meular.ui.perfil.PerfilViewModel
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
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest {

    @get:Rule
    val regra = RegraDispatcherPrincipal()

    private val conta = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
    private val casas = RepositorioCasaFalso()
    private val pendente = ConvitePendenteFalso()
    private val casa = casaDaAna()
    private val comFator = catalogoReal.copy(
        fatoresUf = catalogoReal.fatoresUf + ("SP" to FatorUf(BigDecimal("1.10"), "fonte de teste")),
    )

    private fun TestScope.viewModel(catalogo: com.ketlinolliveira.meular.dominio.Catalogo = catalogoReal): PerfilViewModel {
        val plano = GeradorPlano.gerar(casa.imovel, casa.uf, catalogo)
        prepararCasa(conta, casas, casa, plano)
        val vm = PerfilViewModel(conta, casas, RepositorioCatalogoFalso(catalogo), pendente)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    @Test
    fun `mostra nome, e-mail e a casa`() = runTest {
        val estado = viewModel().estado.value as EstadoPerfil.Pronto
        assertEquals("Ana", estado.usuario.nome)
        assertEquals("ana@exemplo.com", estado.usuario.email)
        assertEquals(casa, estado.casa)
        assertFalse("hoje todos os fatores são 1,00", estado.precosVariamPorEstado)
    }

    @Test
    fun `mudar o estado recalcula so os precos estimados`() = runTest {
        val vm = viewModel(comFator)
        val antes = casas.abertas.value.getValue("c1").itens.associateBy { it.id }
        assertTrue((vm.estado.value as EstadoPerfil.Pronto).precosVariamPorEstado)

        vm.mudarUf(Uf.SP)

        val depois = casas.abertas.value.getValue("c1")
        assertEquals("SP", depois.casa.uf)
        val fogaoAntes = antes.getValue("cozinha_fogao").precoEstimadoCentavos!!
        assertEquals(Math.round(fogaoAntes * 1.10), depois.itens.first { it.id == "cozinha_fogao" }.precoEstimadoCentavos)
        depois.itens.forEach { item ->
            val velho = antes.getValue(item.id)
            assertEquals(velho, item.copy(precoEstimadoCentavos = velho.precoEstimadoCentavos))
        }
    }

    @Test
    fun `escolher o mesmo estado nao grava nada`() = runTest {
        val vm = viewModel()
        vm.mudarUf(Uf.BA)
        assertTrue(casas.planosAplicados.isEmpty())
    }

    @Test
    fun `recebi um convite guarda o codigo digitado ou o link colado`() = runTest {
        val vm = viewModel()
        assertFalse(vm.receberConvite("abc"))
        assertNull(pendente.codigo.value)
        assertTrue(vm.receberConvite("https://meu-lar-c95d9.web.app/convite/abcdefgh2345"))
        assertEquals("abcdefgh2345", pendente.codigo.value)
    }

    @Test
    fun `sozinha nao tem nome de outra pessoa`() = runTest {
        assertNull((viewModel().estado.value as EstadoPerfil.Pronto).nomeOutro)
    }
}
