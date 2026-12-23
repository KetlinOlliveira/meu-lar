package com.ketlinolliveira.meular.ui.questionario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas

/** Título do passo e o conteúdo dele, rolando. Usado pelos passos 1 a 3. */
@Composable
internal fun ConteudoPasso(
    titulo: String,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Medidas.EspacoTela, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TituloPasso(titulo, subtitulo)
        conteudo()
    }
}

@Composable
internal fun TituloPasso(titulo: String, subtitulo: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titulo, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        if (subtitulo != null) {
            Text(subtitulo, style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSecundario)
        }
    }
}

/** Rótulo de um grupo de perguntas dentro do passo. */
@Composable
internal fun RotuloGrupo(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        modifier = modifier.padding(top = 8.dp).semantics { heading() },
    )
}
