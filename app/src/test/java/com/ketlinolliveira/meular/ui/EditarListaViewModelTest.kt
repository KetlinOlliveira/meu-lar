package com.ketlinolliveira.meular.ui

import androidx.lifecycle.SavedStateHandle
import com.ketlinolliveira.meular.dados.Imagens
import com.ketlinolliveira.meular.dados.RepositorioCasaFalso
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import com.ketlinolliveira.meular.dados.RepositorioListaFalso
import com.ketlinolliveira.meular.dominio.ItemLista
import com.ketlinolliveira.meular.dominio.Pix
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.TipoChavePix
import com.ketlinolliveira.meular.ui.lista.EditarListaViewModel
import com.ketlinolliveira.meular.ui.lista.EstadoEditarLista
import com.ketlinolliveira.meular.ui.lista.FormLista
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

@OptIn(ExperimentalCoroutinesApi::class)
class EditarListaViewModelTest {

    @get:Rule
    val regra = RegraDispatcherPrincipal()

    private val conta = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
    private val casas = RepositorioCasaFalso()
    private val listas = RepositorioListaFalso(casas)
    private val imagens = object : Imagens {
        override fun existe(nome: String) = nome == "item_geladeira"
    }

    private fun TestScope.viewModel(comLista: Boolean = false): EditarListaViewModel {
        prepararCasa(conta, casas, casaDaAna().copy(listaSlug = if (comLista) SLUG else null), planoDaLista, nome = "Ana Conceição")
        if (comLista) listas.listas.value = mapOf(SLUG to listaDaAna())
        val vm = EditarListaViewModel(SavedStateHandle(), conta, casas, listas, imagens)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    private fun EditarListaViewModel.form(): FormLista = (estado.value as EstadoEditarLista.Pronto).form

    @Test
    fun `so os itens em falta aparecem para escolher`() = runTest {
        val form = viewModel().form()
        assertTrue(form.criando)
        assertEquals(listOf("fogao", "geladeira"), form.grupos.single().itens.map { it.item.id })
        assertEquals("o nome do Pix começa com o da pessoa, sem acento", "Ana Conceicao", form.campos.nomePix)
    }

    @Test
    fun `sem titulo nao grava e mostra o erro`() = runTest {
        val vm = viewModel()
        vm.alternarItem("fogao")
        vm.salvar()
        assertTrue(vm.form().mostrarErros)
        assertTrue(vm.form().erroTitulo)
        assertTrue(listas.listas.value.isEmpty())
    }

    @Test
    fun `sem itens e sem pix nao grava`() = runTest {
        val vm = viewModel()
        vm.mudarTitulo("Chá da Ana")
        vm.salvar()
        assertTrue(vm.form().erroVazia)
        assertTrue(listas.listas.value.isEmpty())
    }

    @Test
    fun `criar grava a copia dos itens escolhidos e o slug na casa`() = runTest {
        val vm = viewModel()
        vm.mudarTitulo("  Chá da Ana ")
        vm.alternarItem("geladeira")
        vm.alternarItem("fogao")
        vm.salvar()

        assertEquals(EstadoEditarLista.Concluida, vm.estado.value)
        val (slug, criada) = listas.listas.value.entries.single()
        assertTrue(Regex("[a-z0-9]{12}").matches(slug))
        assertEquals(slug, casas.abertas.value.getValue("c1").casa.listaSlug)
        assertEquals("Chá da Ana", criada.lista.titulo)
        assertTrue(criada.lista.ativa)
        assertNull(criada.lista.pix)
        assertEquals(
            setOf(
                ItemLista("geladeira", "geladeira", "item_geladeira", 250_000, reservado = false),
                ItemLista("fogao", "fogao", "geral_caixa", 120_000, reservado = false),
            ),
            criada.itens.toSet(),
        )
    }

    @Test
    fun `pix grava a chave e o nome prontos para o QR Code`() = runTest {
        val vm = viewModel()
        vm.mudarTitulo("Chá da Ana")
        vm.ligarPix(true)
        vm.mudarTipoChave(TipoChavePix.CELULAR)
        vm.mudarChave("(71) 99999-1234")
        vm.mudarCidadePix("Irecê")
        vm.salvar()
        assertEquals(Pix("+5571999991234", "Ana Conceicao", "Irece"), listas.listas.value.values.single().lista.pix)
    }

    @Test
    fun `chave que nao e do tipo escolhido impede gravar`() = runTest {
        val vm = viewModel()
        vm.mudarTitulo("Chá da Ana")
        vm.ligarPix(true)
        vm.mudarTipoChave(TipoChavePix.EMAIL)
        vm.mudarChave("71999991234")
        vm.mudarCidadePix("Irece")
        vm.salvar()
        assertTrue(vm.form().erroChave)
        assertTrue(listas.listas.value.isEmpty())
    }

    @Test
    fun `editar abre com a lista atual e reservado nao sai`() = runTest {
        val vm = viewModel(comLista = true)
        val form = vm.form()
        assertFalse(form.criando)
        assertEquals("Chá da Ana", form.campos.titulo)
        val geladeira = form.grupos.single().itens.first { it.item.id == "geladeira" }
        assertTrue(geladeira.reservado)
        vm.alternarItem("geladeira")
        assertTrue(vm.form().grupos.single().itens.first { it.item.id == "geladeira" }.escolhido)
    }

    @Test
    fun `editar tira o desmarcado livre e coloca o pix depois`() = runTest {
        val vm = viewModel(comLista = true)
        vm.alternarItem("fogao")
        vm.ligarPix(true)
        vm.mudarTipoChave(TipoChavePix.CPF_CNPJ)
        vm.mudarChave("123.456.789-00")
        vm.mudarCidadePix("Irece")
        vm.salvar()
        val lista = listas.listas.value.getValue(SLUG)
        assertEquals(listOf("geladeira"), lista.itens.map { it.id })
        assertEquals("12345678900", lista.lista.pix?.chave)
        assertEquals(listOf(listOf("fogao")), listas.retiradas)
    }
}
