package com.ketlinolliveira.meular.ui

import com.ketlinolliveira.meular.dominio.Mobilia
import com.ketlinolliveira.meular.dominio.Pretende
import com.ketlinolliveira.meular.dominio.TipoImovel
import com.ketlinolliveira.meular.ui.questionario.OpcaoMensal
import com.ketlinolliveira.meular.ui.questionario.RespostasQuestionario
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RespostasQuestionarioTest {

    @Test
    fun `outro valor zero ou vazio conta como sem valor`() {
        val r = RespostasQuestionario(opcaoMensal = OpcaoMensal.OUTRO)
        assertNull(r.guardarPorMesCentavos)
        assertNull(r.copy(outroValorCentavos = 0).guardarPorMesCentavos)
        assertEquals(12_345L, r.copy(outroValorCentavos = 12_345).guardarPorMesCentavos)
    }

    @Test
    fun `imovel so existe com tudo respondido`() {
        val r = RespostasQuestionario(pretende = Pretende.ALUGAR, tipo = TipoImovel.KITNET)
        assertNull(r.imovel())
        assertEquals(Mobilia.MOBILIADO, r.copy(mobilia = Mobilia.MOBILIADO).imovel()?.mobilia)
    }

    @Test
    fun `vai e volta do json sem perder nada`() {
        val r = RespostasQuestionario(
            passo = 4,
            opcaoMensal = OpcaoMensal.R400,
            dataMudanca = "2027-01-31",
            jaTenho = setOf("cozinha_fogao"),
        )
        val json = Json.encodeToString(RespostasQuestionario.serializer(), r)
        assertEquals(r, Json.decodeFromString(RespostasQuestionario.serializer(), json))
    }

    @Test
    fun `respostas da casa e de volta para a casa`() {
        val casa = casaDaAna()
        val r = RespostasQuestionario.daCasa(casa, passo = 2)
        assertEquals(2, r.passo)
        assertEquals(OpcaoMensal.R900, r.opcaoMensal)
        assertEquals(50_000L, r.jaGuardadoCentavos)
        assertEquals(casa, r.aplicarEm(casa))
    }

    @Test
    fun `valor por mes fora dos atalhos vira outro, sem valor vira nao sei e guardado zero fica em branco`() {
        val outro = RespostasQuestionario.daCasa(casaDaAna(guardarPorMesCentavos = 123_400))
        assertEquals(OpcaoMensal.OUTRO, outro.opcaoMensal)
        assertEquals(123_400L, outro.outroValorCentavos)

        val semValor = RespostasQuestionario.daCasa(casaDaAna(guardarPorMesCentavos = null, jaGuardadoCentavos = 0))
        assertEquals(OpcaoMensal.NAO_SEI, semValor.opcaoMensal)
        assertEquals(null, semValor.jaGuardadoCentavos)
        assertEquals(0L, semValor.aplicarEm(casaDaAna())!!.jaGuardadoCentavos)
        assertEquals(null, semValor.aplicarEm(casaDaAna())!!.guardarPorMesCentavos)
    }
}
