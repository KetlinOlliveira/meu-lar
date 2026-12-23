package com.ketlinolliveira.meular.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao

/**
 * Faixa de aviso com ícone. O leitor de tela anuncia assim que aparece.
 * erro = true usa a cor de Essencial; false usa a cor de apoio (sucesso, informação).
 */
@Composable
fun Aviso(
    texto: String,
    modifier: Modifier = Modifier,
    erro: Boolean = true,
    @DrawableRes icone: Int = if (erro) R.drawable.ic_aviso else R.drawable.ic_email,
) {
    val cor: Color = if (erro) Cores.Essencial else Cores.Apoio
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(cor.copy(alpha = 0.14f), FormatoCartao)
            .padding(16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(painterResource(icone), contentDescription = null, tint = cor, modifier = Modifier.size(22.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge, color = Cores.Texto)
    }
}
