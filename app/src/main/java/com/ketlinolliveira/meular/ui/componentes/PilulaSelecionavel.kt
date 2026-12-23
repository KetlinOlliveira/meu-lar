package com.ketlinolliveira.meular.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas

/**
 * Pílula de escolha única, para opções curtas lado a lado (ex.: R$ 400, R$ 600).
 * Coloque as pílulas dentro de um FlowRow com Modifier.selectableGroup().
 */
@Composable
fun PilulaSelecionavel(
    texto: String,
    selecionada: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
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
        Text(
            texto,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
        )
    }
}
