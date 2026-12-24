package com.ketlinolliveira.meular.ui

import androidx.lifecycle.SavedStateHandle
import com.ketlinolliveira.meular.dados.ConvitePendenteFalso
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import com.ketlinolliveira.meular.dados.RepositorioMembrosFalso
import com.ketlinolliveira.meular.dominio.ErroCampo
import com.ketlinolliveira.meular.dominio.ErroConta
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.ui.criarconta.CriarContaViewModel
import com.ketlinolliveira.meular.ui.entrar.EntrarViewModel
import com.ketlinolliveira.meular.ui.navegacao.EstadoRaiz
import com.ketlinolliveira.meular.ui.navegacao.RaizViewModel
import com.ketlinolliveira.meular.ui.recuperarsenha.RecuperarSenhaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ContaViewModelsTest {

    @get:Rule
    val regra = RegraDispatcherPrincipal()

    // --- recuperação do documento usuarios/{uid} ---

    @Test
    fun `abrir o app ja logado confere o documento do usuario`() {
        val repo = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
        RaizViewModel(repo, RepositorioMembrosFalso(), ConvitePendenteFalso())
        assertEquals(1, repo.chamadasGarantir)
    }

    @Test
    fun `abrir deslogado nao confere nada, e entrar confere`() {
        val repo = RepositorioContaFalso(Sessao.Deslogado)
        val raiz = RaizViewModel(repo, RepositorioMembrosFalso(), ConvitePendenteFalso())
        assertEquals(0, repo.chamadasGarantir)

        repo.estadoSessao.value = Sessao.Logado("ana", "ana@exemplo.com")
        assertEquals(1, repo.chamadasGarantir)
        assertEquals(EstadoRaiz.SemCasa("ana"), raiz.estado.value)
    }

    @Test
    fun `sair volta a sessao para deslogado`() {
        val repo = RepositorioContaFalso(Sessao.Logado("ana", "ana@exemplo.com"))
        val raiz = RaizViewModel(repo, RepositorioMembrosFalso(), ConvitePendenteFalso())
        repo.sair()
        assertEquals(EstadoRaiz.Deslogado, raiz.estado.value)
    }

    // --- entrar ---

    @Test
    fun `entrar com campos invalidos nao chama o servidor`() {
        val repo = RepositorioContaFalso()
        val vm = EntrarViewModel(repo)
        vm.mudarEmail("ana")
        vm.entrar()
        assertEquals(0, repo.chamadasEntrar)
        assertEquals(ErroCampo.EMAIL_INVALIDO, vm.estado.value.erros.email)
        assertEquals(ErroCampo.OBRIGATORIO, vm.estado.value.erros.senha)
    }

    @Test
    fun `erro do servidor aparece e some ao digitar`() {
        val repo = RepositorioContaFalso().apply { proximoErro = ErroConta.DADOS_INCORRETOS }
        val vm = EntrarViewModel(repo)
        vm.mudarEmail("ana@exemplo.com")
        vm.mudarSenha("errada")
        vm.entrar()
        assertEquals(1, repo.chamadasEntrar)
        assertEquals(ErroConta.DADOS_INCORRETOS, vm.estado.value.erroConta)
        assertFalse(vm.estado.value.carregando)

        vm.mudarSenha("outra")
        assertNull(vm.estado.value.erroConta)
    }

    // --- criar conta ---

    @Test
    fun `criar conta com senha curta nao chama o servidor`() {
        val repo = RepositorioContaFalso()
        val vm = CriarContaViewModel(repo)
        vm.mudarNome("Ana")
        vm.mudarEmail("ana@exemplo.com")
        vm.mudarSenha("123")
        vm.criar()
        assertEquals(0, repo.chamadasCriar)
        assertEquals(ErroCampo.SENHA_CURTA, vm.estado.value.erros.senha)
    }

    @Test
    fun `email em uso aparece como erro de conta`() {
        val repo = RepositorioContaFalso().apply { proximoErro = ErroConta.EMAIL_EM_USO }
        val vm = CriarContaViewModel(repo)
        vm.mudarNome("Ana")
        vm.mudarEmail("ana@exemplo.com")
        vm.mudarSenha("123456")
        vm.criar()
        assertEquals(1, repo.chamadasCriar)
        assertEquals(ErroConta.EMAIL_EM_USO, vm.estado.value.erroConta)
    }

    // --- recuperar senha ---

    @Test
    fun `recuperar senha chega com o email da tela de entrar e confirma o envio`() {
        val repo = RepositorioContaFalso()
        val vm = RecuperarSenhaViewModel(repo, SavedStateHandle(mapOf(RecuperarSenhaViewModel.ARG_EMAIL to "ana@exemplo.com")))
        assertEquals("ana@exemplo.com", vm.estado.value.email)
        vm.enviar()
        assertEquals("ana@exemplo.com", vm.estado.value.enviadoPara)
    }

    @Test
    fun `recuperar senha sem internet mostra o erro e nao confirma`() {
        val repo = RepositorioContaFalso().apply { proximoErro = ErroConta.SEM_INTERNET }
        val vm = RecuperarSenhaViewModel(repo, SavedStateHandle())
        vm.mudarEmail("ana@exemplo.com")
        vm.enviar()
        assertEquals(ErroConta.SEM_INTERNET, vm.estado.value.erroConta)
        assertNull(vm.estado.value.enviadoPara)
    }
}
