package com.ketlinolliveira.meular.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas

/** Rótulo à esquerda, [−] valor [+] à direita. Ex.: "Quartos  − 2 +". */
@Composable
fun ContadorMaisMenos(
    rotulo: String,
    valor: Int,
    onMudar: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minimo: Int = 0,
    maximo: Int = 20,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(rotulo, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        BotaoRedondo(
            icone = R.drawable.ic_menos,
            descricao = stringResource(R.string.contador_diminuir, rotulo),
            habilitado = valor > minimo,
            onClick = { onMudar(valor - 1) },
        )
        Text(
            text = valor.toString(),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 32.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        BotaoRedondo(
            icone = R.drawable.ic_mais,
            descricao = stringResource(R.string.contador_aumentar, rotulo),
            habilitado = valor < maximo,
            onClick = { onMudar(valor + 1) },
        )
    }
}

@Composable
private fun BotaoRedondo(@DrawableRes icone: Int, descricao: String, habilitado: Boolean, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        enabled = habilitado,
        shape = CircleShape,
        modifier = Modifier.size(Medidas.ToqueMinimo),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = Cores.Cartao,
            contentColor = Cores.Acao,
            disabledContainerColor = Cores.Cartao.copy(alpha = 0.5f),
            disabledContentColor = Cores.Contorno,
        ),
    ) {
        Icon(painterResource(icone), contentDescription = descricao)
    }
}
