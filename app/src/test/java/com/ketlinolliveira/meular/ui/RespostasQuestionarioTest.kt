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
}
