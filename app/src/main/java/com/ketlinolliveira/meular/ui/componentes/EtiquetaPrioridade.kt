package com.ketlinolliveira.meular.ui.componentes

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.Prioridade
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoPilula

/** Como cada prioridade aparece: cor, ícone e nome. Nunca só a cor. */
data class AparenciaPrioridade(
    val cor: Color,
    @DrawableRes val icone: Int,
    @StringRes val nome: Int,
)

val Prioridade.aparencia: AparenciaPrioridade
    get() = when (this) {
        Prioridade.ESSENCIAL -> AparenciaPrioridade(Cores.Essencial, R.drawable.ic_prioridade_essencial, R.string.prioridade_essencial)
        Prioridade.IMPORTANTE -> AparenciaPrioridade(Cores.Importante, R.drawable.ic_prioridade_importante, R.string.prioridade_importante)
        Prioridade.PODE_ESPERAR -> AparenciaPrioridade(Cores.PodeEsperar, R.drawable.ic_prioridade_pode_esperar, R.string.prioridade_pode_esperar)
    }

@Composable
fun EtiquetaPrioridade(prioridade: Prioridade, modifier: Modifier = Modifier) {
    val aparencia = prioridade.aparencia
    Row(
        modifier = modifier
            .background(aparencia.cor.copy(alpha = 0.16f), FormatoPilula)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // O nome já diz a prioridade, então o ícone é decorativo para o leitor de tela.
        Icon(painterResource(aparencia.icone), contentDescription = null, tint = aparencia.cor, modifier = Modifier.size(14.dp))
        Text(stringResource(aparencia.nome), color = aparencia.cor, style = MaterialTheme.typography.labelMedium)
    }
}
