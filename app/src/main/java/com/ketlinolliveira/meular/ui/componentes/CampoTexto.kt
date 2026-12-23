package com.ketlinolliveira.meular.ui.componentes

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao

@Composable
private fun coresCampo() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Cores.Acao,
    unfocusedBorderColor = Cores.Contorno,
    focusedLabelColor = Cores.Acao,
    cursorColor = Cores.Acao,
    focusedContainerColor = Cores.Cartao,
    unfocusedContainerColor = Cores.Cartao,
    errorContainerColor = Cores.Cartao,
)

/**
 * Campo de texto de uma linha.
 * erro != null pinta o campo de vermelho e mostra a mensagem embaixo (o leitor de tela lê junto).
 * tipoPreenchimento ajuda o gerenciador de senhas do celular a preencher sozinho.
 */
@Composable
fun CampoTexto(
    rotulo: String,
    valor: String,
    onMudar: (String) -> Unit,
    modifier: Modifier = Modifier,
    erro: String? = null,
    dica: String? = null,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    maiusculas: KeyboardCapitalization = KeyboardCapitalization.None,
    acaoTeclado: ImeAction = ImeAction.Next,
    onAcaoTeclado: (() -> Unit)? = null,
    tipoPreenchimento: ContentType? = null,
    habilitado: Boolean = true,
    /** Texto longo (recado, mensagem): quebra linha e começa com 3 linhas de altura. */
    multiplasLinhas: Boolean = false,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onMudar,
        modifier = modifier.then(
            if (tipoPreenchimento != null) Modifier.semantics { contentType = tipoPreenchimento } else Modifier,
        ),
        enabled = habilitado,
        label = { Text(rotulo) },
        isError = erro != null,
        supportingText = (erro ?: dica)?.let { { Text(it) } },
        singleLine = !multiplasLinhas,
        minLines = if (multiplasLinhas) 3 else 1,
        keyboardOptions = KeyboardOptions(capitalization = maiusculas, keyboardType = tipoTeclado, imeAction = acaoTeclado),
        keyboardActions = KeyboardActions(onAny = { onAcaoTeclado?.invoke() ?: defaultKeyboardAction(acaoTeclado) }),
        shape = FormatoCartao,
        colors = coresCampo(),
    )
}

/**
 * Campo de senha com botão de mostrar/ocultar.
 * Usa o campo seguro do Material 3, que não deixa copiar a senha e mostra só a última letra digitada.
 */
@Composable
fun CampoSenha(
    rotulo: String,
    valor: String,
    onMudar: (String) -> Unit,
    modifier: Modifier = Modifier,
    erro: String? = null,
    dica: String? = null,
    novaSenha: Boolean = false,
    acaoTeclado: ImeAction = ImeAction.Done,
    onAcaoTeclado: (() -> Unit)? = null,
    habilitado: Boolean = true,
) {
    var visivel by rememberSaveable { mutableStateOf(false) }

    // O campo seguro guarda o texto num TextFieldState, que é a fonte do texto: ele só avisa
    // o ViewModel a cada mudança. Nunca o sobrescrevemos com `valor`, porque durante a digitação
    // rápida o valor do ViewModel chega atrasado e apagaria letras. `valor` só serve de texto inicial.
    val estado = rememberTextFieldState(valor)
    val onMudarAtual by rememberUpdatedState(onMudar)
    LaunchedEffect(estado) {
        snapshotFlow { estado.text.toString() }.collect { onMudarAtual(it) }
    }

    OutlinedSecureTextField(
        state = estado,
        modifier = modifier.semantics {
            contentType = if (novaSenha) ContentType.NewPassword else ContentType.Password
        },
        enabled = habilitado,
        label = { Text(rotulo) },
        isError = erro != null,
        supportingText = (erro ?: dica)?.let { { Text(it) } },
        textObfuscationMode = if (visivel) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = acaoTeclado),
        onKeyboardAction = { acaoPadrao -> onAcaoTeclado?.invoke() ?: acaoPadrao() },
        trailingIcon = {
            IconButton(onClick = { visivel = !visivel }) {
                Icon(
                    painterResource(if (visivel) R.drawable.ic_olho_fechado else R.drawable.ic_olho),
                    contentDescription = stringResource(if (visivel) R.string.senha_ocultar else R.string.senha_mostrar),
                )
            }
        },
        shape = FormatoCartao,
        colors = coresCampo(),
    )
}
