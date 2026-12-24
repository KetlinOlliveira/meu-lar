package com.ketlinolliveira.meular.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CasaADoisTest {

    private val casa = Casa(
        id = "casaAna",
        donoId = "ana",
        membros = listOf("ana"),
        fase = Fase.VOU_ME_MUDAR,
        comQuem = ComQuem.PARCEIRO,
        uf = "BA",
        dataMudanca = null,
        guardarPorMesCentavos = null,
        jaGuardadoCentavos = 0,
        ultimoConvite = null,
        imovel = Imovel(Pretende.ALUGAR, TipoImovel.APARTAMENTO, Mobilia.VAZIO, 1, 1, listOf(UsoQuarto.DORMIR)),
    )
    private val aDois = casa.copy(membros = listOf("ana", "bia"))

    @Test
    fun `codigo tem 12 caracteres do alfabeto sem letras parecidas`() {
        repeat(200) {
            val codigo = RegrasConvite.novoCodigo()
            assertEquals(12, codigo.length)
            assertTrue(codigo, codigo.all { it in "abcdefghijkmnpqrstuvwxyz23456789" })
        }
    }

    @Test
    fun `codigos seguidos nao se repetem`() {
        val codigos = List(1000) { RegrasConvite.novoCodigo() }.toSet()
        assertEquals(1000, codigos.size)
    }

    @Test
    fun `convite vale 7 dias`() {
        val agora = Instant.parse("2026-12-23T10:00:00Z")
        val expira = RegrasConvite.expiraEm(agora)
        assertEquals(Instant.parse("2026-12-30T10:00:00Z"), expira)
        val convite = Convite("abcdefgh2345", "casaAna", "ana", expira)
        assertTrue(convite.valeEm(agora))
        assertTrue(convite.valeEm(Instant.parse("2026-12-30T09:59:59Z")))
        assertFalse(convite.valeEm(expira))
    }

    @Test
    fun `link do convite`() {
        assertEquals(
            "https://meu-lar-c95d9.web.app/convite/abcdefgh2345",
            RegrasConvite.link("meu-lar-c95d9.web.app", "abcdefgh2345"),
        )
    }

    @Test
    fun `acha o codigo no que a pessoa digitou ou colou`() {
        assertEquals("abcdefgh2345", RegrasConvite.codigoDoTexto("abcdefgh2345"))
        assertEquals("abcdefgh2345", RegrasConvite.codigoDoTexto("  ABCD EFGH 2345 "))
        assertEquals("abcdefgh2345", RegrasConvite.codigoDoTexto("https://meu-lar-c95d9.web.app/convite/abcdefgh2345"))
        assertEquals("abcdefgh2345", RegrasConvite.codigoDoTexto("https://meu-lar-c95d9.web.app/convite/abcdefgh2345/?x=1"))
        assertNull(RegrasConvite.codigoDoTexto(""))
        assertNull(RegrasConvite.codigoDoTexto("abc"))
        assertNull(RegrasConvite.codigoDoTexto("abcdefgh2345x"))
        assertNull(RegrasConvite.codigoDoTexto("abcdefgh234!"))
    }

    @Test
    fun `so convida quem esta sozinho`() {
        assertTrue(casa.temLugar)
        assertFalse(aDois.temLugar)
    }

    @Test
    fun `sair e remover so com duas pessoas, e remover so o dono`() {
        assertFalse(casa.podeSair("ana"))
        assertTrue(aDois.podeSair("ana"))
        assertTrue(aDois.podeSair("bia"))
        assertFalse(aDois.podeSair("carla"))
        assertTrue(aDois.podeRemover("ana"))
        assertFalse(aDois.podeRemover("bia"))
        assertFalse(casa.podeRemover("ana"))
    }

    @Test
    fun `quando a dona sai a outra pessoa vira dona`() {
        val depois = aDois.semMembro("ana")
        assertEquals(listOf("bia"), depois.membros)
        assertEquals("bia", depois.donoId)
    }

    @Test
    fun `quando a convidada sai a dona continua`() {
        val depois = aDois.semMembro("bia")
        assertEquals(listOf("ana"), depois.membros)
        assertEquals("ana", depois.donoId)
    }

    @Test
    fun `outro membro`() {
        assertEquals("bia", aDois.outroMembro("ana"))
        assertNull(casa.outroMembro("ana"))
    }

    @Test
    fun `quem sai volta para a outra casa dela, se tiver`() {
        assertEquals("casaBia", proximaCasaAtiva(listOf("casaAna", "casaBia"), saindoDe = "casaAna"))
        assertNull(proximaCasaAtiva(listOf("casaAna"), saindoDe = "casaAna"))
        assertNull(proximaCasaAtiva(emptyList(), saindoDe = "casaAna"))
    }
}
