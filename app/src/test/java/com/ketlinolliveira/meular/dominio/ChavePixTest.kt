package com.ketlinolliveira.meular.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChavePixTest {

    @Test
    fun `cpf e cnpj ficam so com numeros`() {
        assertEquals("12345678900", ChavePix.normalizar(TipoChavePix.CPF_CNPJ, "123.456.789-00"))
        assertEquals("00038166000105", ChavePix.normalizar(TipoChavePix.CPF_CNPJ, "00.038.166/0001-05"))
        // CNPJ alfanumérico, como no exemplo do manual.
        assertEquals("12ABC34501DE35", ChavePix.normalizar(TipoChavePix.CPF_CNPJ, "12.abc.345/01de-35"))
        assertNull(ChavePix.normalizar(TipoChavePix.CPF_CNPJ, "1234"))
    }

    @Test
    fun `celular vira +55 com DDD, como no manual`() {
        assertEquals("+5561912345678", ChavePix.normalizar(TipoChavePix.CELULAR, "(61) 91234-5678"))
        assertEquals("+5561912345678", ChavePix.normalizar(TipoChavePix.CELULAR, "+55 61 91234-5678"))
        assertEquals("+5561912345678", ChavePix.normalizar(TipoChavePix.CELULAR, "5561912345678"))
        assertNull("fixo não é chave de celular", ChavePix.normalizar(TipoChavePix.CELULAR, "(61) 3123-4567"))
    }

    @Test
    fun `email fica em minusculas e aleatoria com hifens`() {
        assertEquals("fulano@example.com", ChavePix.normalizar(TipoChavePix.EMAIL, " Fulano@Example.com "))
        assertNull(ChavePix.normalizar(TipoChavePix.EMAIL, "fulano"))
        assertEquals(
            "123e4567-e12b-12d1-a456-426655440000",
            ChavePix.normalizar(TipoChavePix.ALEATORIA, "123E4567-E12B-12D1-A456-426655440000"),
        )
        assertNull(ChavePix.normalizar(TipoChavePix.ALEATORIA, "123e4567e12b12d1a456426655440000"))
    }

    @Test
    fun `descobre o tipo da chave gravada`() {
        assertEquals(TipoChavePix.CELULAR, ChavePix.tipoDe("+5561912345678"))
        assertEquals(TipoChavePix.EMAIL, ChavePix.tipoDe("a@b.com"))
        assertEquals(TipoChavePix.ALEATORIA, ChavePix.tipoDe("123e4567-e12b-12d1-a456-426655440000"))
        assertEquals(TipoChavePix.CPF_CNPJ, ChavePix.tipoDe("12345678900"))
    }

    @Test
    fun `nome e cidade sem acentos e dentro dos limites do BR Code`() {
        assertEquals("Joao da Conceicao", ChavePix.nome("João  da Conceição"))
        assertEquals("Sao Paulo", ChavePix.cidade("São Paulo"))
        assertEquals("a".repeat(25), ChavePix.nome("a".repeat(25)))
        assertNull("campo 59 vai até 25", ChavePix.nome("a".repeat(26)))
        assertNull("campo 60 vai até 15", ChavePix.cidade("Feira de Santana"))
        assertNull(ChavePix.nome("   "))
    }
}
