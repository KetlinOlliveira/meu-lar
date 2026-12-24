package com.ketlinolliveira.meular.ui.componentes

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.Dinheiro
import com.ketlinolliveira.meular.dominio.LeituraDinheiro
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao

/**
 * Campo de valor em reais. Guarda centavos em Long.
 * valorCentavos = null quer dizer vazio ("ainda não sei"); 0 quer dizer zero reais.
 *
 * Enquanto digita: "1234,5". Ao sair do campo: "1.234,50".
 * Texto que não forma um valor válido é recusado (a tecla não tem efeito).
 */
@Composable
fun CampoDinheiro(
    rotulo: String,
    valorCentavos: Long?,
    onMudar: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    dica: String? = stringResource(R.string.dinheiro_vazio_dica),
    estiloTexto: TextStyle = LocalTextStyle.current,
) {
    val gerenciadorFoco = LocalFocusManager.current
    var focado by remember { mutableStateOf(false) }
    var campo by remember { mutableStateOf(TextFieldValue(textoExibido(valorCentavos, focado = false))) }

    // Valor mudou por fora (ex.: veio do banco) enquanto a pessoa não está digitando.
    LaunchedEffect(valorCentavos) {
        if (!focado && Dinheiro.ler(campo.text) != leituraDe(valorCentavos)) {
            campo = textoNoFim(textoExibido(valorCentavos, focado = false))
        }
    }

    OutlinedTextField(
        value = campo,
        onValueChange = { novo ->
            when (val leitura = Dinheiro.ler(novo.text)) {
                LeituraDinheiro.Invalido -> Unit
                LeituraDinheiro.Vazio -> { campo = novo; onMudar(null) }
                is LeituraDinheiro.Valor -> { campo = novo; onMudar(leitura.centavos) }
            }
        },
        modifier = modifier.onFocusChanged { estado ->
            if (estado.isFocused != focado) {
                focado = estado.isFocused
                campo = textoNoFim(textoExibido(valorCentavos, focado))
            }
        },
        label = { Text(rotulo) },
        textStyle = estiloTexto,
        prefix = { Text(stringResource(R.string.dinheiro_prefixo) + " ") },
        supportingText = dica?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        // "Concluído" tira o foco, e o valor aparece formatado (1.234,50).
        keyboardActions = KeyboardActions(onDone = { gerenciadorFoco.clearFocus() }),
        shape = FormatoCartao,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Cores.Acao,
            unfocusedBorderColor = Cores.Contorno,
            focusedLabelColor = Cores.Acao,
            cursorColor = Cores.Acao,
            focusedContainerColor = Cores.Cartao,
            unfocusedContainerColor = Cores.Cartao,
        ),
    )
}

private fun textoExibido(centavos: Long?, focado: Boolean): String = when {
    centavos == null -> ""
    focado -> Dinheiro.paraEdicao(centavos)
    else -> Dinheiro.formatar(centavos, comSimbolo = false)
}

private fun leituraDe(centavos: Long?): LeituraDinheiro =
    if (centavos == null) LeituraDinheiro.Vazio else LeituraDinheiro.Valor(centavos)

private fun textoNoFim(texto: String) = TextFieldValue(texto, selection = TextRange(texto.length))
