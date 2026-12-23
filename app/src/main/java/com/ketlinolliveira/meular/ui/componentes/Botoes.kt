package com.ketlinolliveira.meular.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas

private val EspacoInterno = PaddingValues(horizontal = 24.dp, vertical = 12.dp)

/** Ação principal da tela. Pílula laranja com texto escuro. */
@Composable
fun BotaoPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    @DrawableRes icone: Int? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = Medidas.ToqueMinimo),
        enabled = habilitado,
        shape = FormatoPilula,
        contentPadding = EspacoInterno,
        colors = ButtonDefaults.buttonColors(
            containerColor = Cores.Acao,
            contentColor = Cores.TextoSobreAcao,
            disabledContainerColor = Cores.Cartao,
            disabledContentColor = Cores.TextoSecundario,
        ),
    ) {
        ConteudoBotao(texto, icone)
    }
}

/** Ação alternativa. Pílula com contorno verde-água. */
@Composable
fun BotaoSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    @DrawableRes icone: Int? = null,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = Medidas.ToqueMinimo),
        enabled = habilitado,
        shape = FormatoPilula,
        contentPadding = EspacoInterno,
        border = BorderStroke(1.5.dp, if (habilitado) Cores.Apoio else Cores.Contorno),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = Cores.Apoio,
            disabledContentColor = Cores.TextoSecundario,
        ),
    ) {
        ConteudoBotao(texto, icone)
    }
}

@Composable
private fun ConteudoBotao(texto: String, @DrawableRes icone: Int?) {
    if (icone != null) {
        Icon(painterResource(icone), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
    }
    // Sem limite de linhas: com fonte grande o texto quebra em vez de ser cortado.
    Text(texto, textAlign = TextAlign.Center)
}
