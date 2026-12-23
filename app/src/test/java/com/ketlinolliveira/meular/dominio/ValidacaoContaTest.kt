package com.ketlinolliveira.meular.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacaoContaTest {

    @Test
    fun `cadastro valido nao tem erro`() {
        assertFalse(ValidacaoConta.validarCadastro("Ana", "ana@exemplo.com", "123456").temErro)
    }

    @Test
    fun `campos vazios sao obrigatorios`() {
        val erros = ValidacaoConta.validarCadastro("  ", "", "")
        assertEquals(ErroCampo.OBRIGATORIO, erros.nome)
        assertEquals(ErroCampo.OBRIGATORIO, erros.email)
        assertEquals(ErroCampo.OBRIGATORIO, erros.senha)
    }

    @Test
    fun `email sem arroba ou sem dominio e invalido`() {
        assertEquals(ErroCampo.EMAIL_INVALIDO, ValidacaoConta.validarEmail("ana.exemplo.com"))
        assertEquals(ErroCampo.EMAIL_INVALIDO, ValidacaoConta.validarEmail("ana@exemplo"))
        assertEquals(ErroCampo.EMAIL_INVALIDO, ValidacaoConta.validarEmail("ana @exemplo.com"))
        assertNull(ValidacaoConta.validarEmail("  ana@exemplo.com  "))
    }

    @Test
    fun `senha com menos de 6 caracteres e curta`() {
        assertEquals(ErroCampo.SENHA_CURTA, ValidacaoConta.validarCadastro("Ana", "ana@exemplo.com", "12345").senha)
        assertNull(ValidacaoConta.validarCadastro("Ana", "ana@exemplo.com", "123456").senha)
    }

    @Test
    fun `nome acima do limite e longo`() {
        assertEquals(ErroCampo.NOME_LONGO, ValidacaoConta.validarCadastro("a".repeat(61), "ana@exemplo.com", "123456").nome)
        assertNull(ValidacaoConta.validarCadastro("a".repeat(60), "ana@exemplo.com", "123456").nome)
    }

    @Test
    fun `entrar so exige senha preenchida, sem minimo`() {
        val erros = ValidacaoConta.validarEntrada("ana@exemplo.com", "1")
        assertFalse(erros.temErro)
        assertEquals(ErroCampo.OBRIGATORIO, ValidacaoConta.validarEntrada("ana@exemplo.com", "").senha)
    }
}
