package com.ketlinolliveira.meular.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao
import com.ketlinolliveira.meular.ui.tema.Medidas

/**
 * Cartão que a pessoa toca para escolher. Selecionado = borda laranja e marca de check.
 * multipla = true quando dá para marcar várias (ex.: uso dos quartos); false para escolha única.
 * Na escolha única, coloque as opções dentro de um Column com Modifier.selectableGroup().
 */
@Composable
fun OpcaoSelecionavel(
    titulo: String,
    selecionada: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    descricao: String? = null,
    @DrawableRes icone: Int? = null,
    multipla: Boolean = false,
) {
    val interacao = if (multipla) {
        Modifier.toggleable(value = selecionada, role = Role.Checkbox, onValueChange = { onClick() })
    } else {
        Modifier.selectable(selected = selecionada, role = Role.RadioButton, onClick = onClick)
    }
    Surface(
        modifier = modifier
            .heightIn(min = Medidas.ToqueMinimo)
            .border(
                BorderStroke(if (selecionada) 2.dp else 1.dp, if (selecionada) Cores.Acao else Cores.Contorno),
                FormatoCartao,
            ),
        shape = FormatoCartao,
        color = Cores.Cartao,
        contentColor = Cores.Texto,
    ) {
        Row(
            modifier = interacao.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (icone != null) {
                Icon(painterResource(icone), contentDescription = null, tint = Cores.Apoio, modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleSmall)
                if (descricao != null) {
                    Text(descricao, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
                }
            }
            MarcaSelecao(selecionada)
        }
    }
}

@Composable
private fun MarcaSelecao(selecionada: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .then(
                if (selecionada) Modifier
                else Modifier.border(1.5.dp, Cores.TextoSecundario, CircleShape),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selecionada) {
            Surface(shape = CircleShape, color = Cores.Acao, modifier = Modifier.size(24.dp)) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null, // o estado já vem da semântica selectable/toggleable
                    tint = Cores.TextoSobreAcao,
                    modifier = Modifier.padding(3.dp),
                )
            }
        }
    }
}
