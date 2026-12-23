package com.ketlinolliveira.meular.ui.criarconta

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.ValidacaoConta
import com.ketlinolliveira.meular.ui.componentes.Aviso
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.CampoSenha
import com.ketlinolliveira.meular.ui.componentes.CampoTexto
import com.ketlinolliveira.meular.ui.componentes.TelaFormulario
import com.ketlinolliveira.meular.ui.componentes.texto

@Composable
fun CriarContaTela(
    onVoltar: () -> Unit,
    viewModel: CriarContaViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    TelaFormulario(
        titulo = stringResource(R.string.criar_titulo),
        subtitulo = stringResource(R.string.criar_subtitulo),
        onVoltar = onVoltar,
    ) {
        CampoTexto(
            rotulo = stringResource(R.string.campo_nome),
            valor = estado.nome,
            onMudar = viewModel::mudarNome,
            erro = estado.erros.nome.texto(),
            maiusculas = KeyboardCapitalization.Words,
            tipoPreenchimento = ContentType.PersonFullName,
            habilitado = !estado.carregando,
            modifier = Modifier.fillMaxWidth(),
        )
        CampoTexto(
            rotulo = stringResource(R.string.campo_email),
            valor = estado.email,
            onMudar = viewModel::mudarEmail,
            erro = estado.erros.email.texto(),
            tipoTeclado = KeyboardType.Email,
            tipoPreenchimento = ContentType.EmailAddress + ContentType.NewUsername,
            habilitado = !estado.carregando,
            modifier = Modifier.fillMaxWidth(),
        )
        CampoSenha(
            rotulo = stringResource(R.string.campo_senha),
            valor = estado.senha,
            onMudar = viewModel::mudarSenha,
            erro = estado.erros.senha.texto(),
            dica = stringResource(R.string.campo_senha_dica, ValidacaoConta.SENHA_MINIMA),
            novaSenha = true,
            onAcaoTeclado = viewModel::criar,
            habilitado = !estado.carregando,
            modifier = Modifier.fillMaxWidth(),
        )
        estado.erroConta?.let { Aviso(it.texto()) }
        BotaoPrincipal(
            texto = stringResource(if (estado.carregando) R.string.criar_carregando else R.string.criar_acao),
            onClick = viewModel::criar,
            habilitado = !estado.carregando,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
