package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.ui.SLUG
import com.ketlinolliveira.meular.ui.casaDaAna
import com.ketlinolliveira.meular.ui.listaDaAna
import com.ketlinolliveira.meular.ui.planoDaLista
import com.ketlinolliveira.meular.ui.prepararCasa
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SincronizadorListaTest {

    private val conta = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
    private val casas = RepositorioCasaFalso()
    private val listas = RepositorioListaFalso(casas)

    @Test
    fun `item livre que saiu de falta sai da lista, reservado fica`() = runTest {
        prepararCasa(conta, casas, casaDaAna().copy(listaSlug = SLUG), planoDaLista)
        listas.listas.value = mapOf(SLUG to listaDaAna())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            SincronizadorLista(conta, casas, listas).acompanhar().collect {}
        }

        // Compraram o fogão (livre) e a geladeira (reservada pela Bia).
        val itens = casas.abertas.value.getValue("c1").itens
        listOf("fogao", "geladeira").forEach { id ->
            val antes = itens.first { it.id == id }
            casas.salvarItem("c1", antes, antes.copy(situacao = Situacao.COMPREI), 0, "ana")
        }

        assertEquals(listOf("geladeira"), listas.listas.value.getValue(SLUG).itens.map { it.id })
        assertEquals("pede uma vez só", listOf(listOf("fogao")), listas.retiradas)
    }
}
