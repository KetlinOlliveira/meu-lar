package com.ketlinolliveira.meular.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas

/**
 * Esqueleto das telas de formulário fora das abas (entrar, criar conta...).
 * Rola e sobe junto com o teclado, para caber com fonte grande.
 * mascote, quando vem, aparece acima do título e rola junto com o resto.
 */
@Composable
fun TelaFormulario(
    titulo: String,
    subtitulo: String?,
    onVoltar: (() -> Unit)? = null,
    mascote: PoseGato? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(Medidas.EspacoTela),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (onVoltar != null) {
            Row {
                IconButton(onClick = onVoltar) {
                    Icon(painterResource(R.drawable.ic_voltar), contentDescription = stringResource(R.string.voltar))
                }
            }
        } else {
            Spacer(Modifier.height(32.dp))
        }
        if (mascote != null) {
            Mascote(mascote, Modifier.align(Alignment.CenterHorizontally), ladoDp = 160.dp)
        }
        Text(titulo, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        if (subtitulo != null) {
            Text(subtitulo, style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSecundario)
        }
        Spacer(Modifier.height(8.dp))
        conteudo()
    }
}
