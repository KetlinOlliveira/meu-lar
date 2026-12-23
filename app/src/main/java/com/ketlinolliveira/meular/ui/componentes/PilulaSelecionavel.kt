package com.ketlinolliveira.meular.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas

/**
 * Pílula de escolha única, para opções curtas lado a lado (ex.: R$ 400, R$ 600).
 * Coloque as pílulas dentro de um FlowRow com Modifier.selectableGroup().
 * icone é opcional (ex.: o ícone da prioridade nos filtros).
 */
@Composable
fun PilulaSelecionavel(
    texto: String,
    selecionada: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icone: Int? = null,
    corIcone: Color = Cores.Texto,
) {
    Surface(
        modifier = modifier
            .heightIn(min = Medidas.ToqueMinimo)
            .selectable(selected = selecionada, role = Role.RadioButton, onClick = onClick),
        shape = FormatoPilula,
        color = if (selecionada) Cores.Acao else Cores.Cartao,
        contentColor = if (selecionada) Cores.TextoSobreAcao else Cores.Texto,
        border = BorderStroke(1.dp, if (selecionada) Cores.Acao else Cores.Contorno),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icone != null) {
                Icon(
                    painterResource(icone),
                    contentDescription = null, // o texto ao lado já diz a opção
                    tint = if (selecionada) Cores.TextoSobreAcao else corIcone,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(texto, style = MaterialTheme.typography.labelLarge)
        }
    }
}
