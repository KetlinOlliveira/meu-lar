package com.ketlinolliveira.meular.ui.recuperarsenha

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.Aviso
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.CampoTexto
import com.ketlinolliveira.meular.ui.componentes.TelaFormulario
import com.ketlinolliveira.meular.ui.componentes.texto

@Composable
fun RecuperarSenhaTela(
    onVoltar: () -> Unit,
    viewModel: RecuperarSenhaViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    TelaFormulario(
        titulo = stringResource(R.string.recuperar_titulo),
        subtitulo = stringResource(R.string.recuperar_subtitulo),
        onVoltar = onVoltar,
    ) {
        CampoTexto(
            rotulo = stringResource(R.string.campo_email),
            valor = estado.email,
            onMudar = viewModel::mudarEmail,
            erro = estado.erroEmail.texto(),
            tipoTeclado = KeyboardType.Email,
            acaoTeclado = ImeAction.Send,
            onAcaoTeclado = viewModel::enviar,
            tipoPreenchimento = ContentType.EmailAddress,
            habilitado = !estado.carregando,
            modifier = Modifier.fillMaxWidth(),
        )
        estado.erroConta?.let { Aviso(it.texto()) }
        // O Firebase não conta se o e-mail tem conta (proteção contra enumeração),
        // por isso a mensagem diz "se houver".
        estado.enviadoPara?.let { Aviso(stringResource(R.string.recuperar_enviado, it), erro = false) }
        if (estado.enviadoPara == null) {
            BotaoPrincipal(
                texto = stringResource(if (estado.carregando) R.string.recuperar_carregando else R.string.recuperar_acao),
                onClick = viewModel::enviar,
                habilitado = !estado.carregando,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            BotaoPrincipal(
                texto = stringResource(R.string.recuperar_voltar),
                onClick = onVoltar,
                modifier = Modifier.fillMaxWidth(),
            )
            BotaoSecundario(
                texto = stringResource(R.string.recuperar_acao),
                onClick = viewModel::enviar,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
