package com.ketlinolliveira.meular.ui.entrar

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.Aviso
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.CampoSenha
import com.ketlinolliveira.meular.ui.componentes.CampoTexto
import com.ketlinolliveira.meular.ui.componentes.PoseGato
import com.ketlinolliveira.meular.ui.componentes.TelaFormulario
import com.ketlinolliveira.meular.ui.componentes.texto
import com.ketlinolliveira.meular.ui.tema.Cores

@Composable
fun EntrarTela(
    onCriarConta: () -> Unit,
    onEsqueciSenha: (email: String) -> Unit,
    viewModel: EntrarViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    TelaFormulario(
        titulo = stringResource(R.string.entrar_titulo),
        subtitulo = stringResource(R.string.entrar_subtitulo),
        mascote = PoseGato.ACENANDO,
    ) {
        CampoTexto(
            rotulo = stringResource(R.string.campo_email),
            valor = estado.email,
            onMudar = viewModel::mudarEmail,
            erro = estado.erros.email.texto(),
            tipoTeclado = KeyboardType.Email,
            tipoPreenchimento = ContentType.EmailAddress + ContentType.Username,
            habilitado = !estado.carregando,
            modifier = Modifier.fillMaxWidth(),
        )
        CampoSenha(
            rotulo = stringResource(R.string.campo_senha),
            valor = estado.senha,
            onMudar = viewModel::mudarSenha,
            erro = estado.erros.senha.texto(),
            onAcaoTeclado = viewModel::entrar,
            habilitado = !estado.carregando,
            modifier = Modifier.fillMaxWidth(),
        )
        estado.erroConta?.let { Aviso(it.texto()) }
        BotaoPrincipal(
            texto = stringResource(if (estado.carregando) R.string.entrar_carregando else R.string.entrar_acao),
            onClick = viewModel::entrar,
            habilitado = !estado.carregando,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            onClick = { onEsqueciSenha(estado.email) },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(stringResource(R.string.entrar_esqueci), color = Cores.Apoio, style = MaterialTheme.typography.labelLarge)
        }
        Text(
            stringResource(R.string.entrar_sem_conta),
            color = Cores.TextoSecundario,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        BotaoSecundario(
            texto = stringResource(R.string.criar_acao),
            onClick = onCriarConta,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
