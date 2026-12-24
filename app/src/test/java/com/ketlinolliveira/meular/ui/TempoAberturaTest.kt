package com.ketlinolliveira.meular.ui

import com.ketlinolliveira.meular.ui.abertura.TempoAbertura
import org.junit.Assert.assertEquals
import org.junit.Test

class TempoAberturaTest {

    private val curvas = mapOf<String, (Float) -> Float>(
        "lim" to TempoAbertura::lim,
        "sai" to TempoAbertura::sai,
        "suave" to TempoAbertura::suave,
        "mola" to TempoAbertura::mola,
    )

    @Test
    fun `as curvas começam em 0 e terminam em 1`() {
        curvas.forEach { (nome, curva) ->
            assertEquals(nome, 0f, curva(0f), 1e-6f)
            assertEquals(nome, 1f, curva(1f), 1e-6f)
        }
    }

    @Test
    fun `faixa começa em 0, termina em 1 e não sai do lugar fora dela`() {
        assertEquals(0f, TempoAbertura.faixa(.5f, .5f, 1.05f), 1e-6f)
        assertEquals(1f, TempoAbertura.faixa(1.05f, .5f, 1.05f), 1e-6f)
        assertEquals(.5f, TempoAbertura.faixa(.775f, .5f, 1.05f), 1e-5f)
        assertEquals(0f, TempoAbertura.faixa(-3f, .5f, 1.05f), 0f)
        assertEquals(1f, TempoAbertura.faixa(9f, .5f, 1.05f), 0f)
    }

    @Test
    fun `a mola fica parada fora da faixa`() {
        assertEquals(0f, TempoAbertura.mola(-1f), 0f)
        assertEquals(1f, TempoAbertura.mola(2f), 0f)
        assertEquals(1f, TempoAbertura.lim(5f), 0f)
        assertEquals(0f, TempoAbertura.lim(-5f), 0f)
    }

    @Test
    fun `mix vai de a até b`() {
        assertEquals(394f, TempoAbertura.mix(394f, 500f, 0f), 0f)
        assertEquals(500f, TempoAbertura.mix(394f, 500f, 1f), 0f)
    }

    @Test
    fun `carregou antes da saída, a cena não espera`() {
        assertEquals(1f, TempoAbertura.tempoDaCena(1f, carregouEm = .3f), 1e-6f)
        assertEquals(3f, TempoAbertura.tempoDaCena(3f, carregouEm = .3f), 1e-6f)
        assertEquals(3.5f, TempoAbertura.tempoDaCena(3.5f, carregouEm = 2f), 1e-6f)
    }

    @Test
    fun `carregou depois da saída, segura até carregar e segue na hora`() {
        assertEquals(2.5f, TempoAbertura.tempoDaCena(3f, carregouEm = null), 1e-6f)
        assertEquals(2.5f, TempoAbertura.tempoDaCena(3.2f, carregouEm = 3.2f), 1e-6f)
        assertEquals(2.8f, TempoAbertura.tempoDaCena(3.5f, carregouEm = 3.2f), 1e-5f)
    }

    @Test
    fun `sem carregar, segue no limite de 3 segundos a mais`() {
        assertEquals(2.5f, TempoAbertura.tempoDaCena(5.5f, carregouEm = null), 1e-6f)
        assertEquals(3f, TempoAbertura.tempoDaCena(6f, carregouEm = null), 1e-5f)
        // Carregar depois do limite não volta a segurar.
        assertEquals(3f, TempoAbertura.tempoDaCena(6f, carregouEm = 5.9f), 1e-5f)
    }

    @Test
    fun `antes da saída o tempo anda igual`() {
        assertEquals(2.5f, TempoAbertura.tempoDaCena(2.5f, carregouEm = null), 0f)
        assertEquals(.7f, TempoAbertura.tempoDaCena(.7f, carregouEm = null), 0f)
    }
}
