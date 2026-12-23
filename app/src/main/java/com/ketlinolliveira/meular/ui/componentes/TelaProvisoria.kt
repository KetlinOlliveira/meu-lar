package com.ketlinolliveira.meular.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas

/** Esqueleto das telas que ainda não existem de verdade. Rola, para caber com fonte grande. */
@Composable
fun TelaProvisoria(
    titulo: String,
    texto: String,
    antes: @Composable ColumnScope.() -> Unit = {},
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Medidas.EspacoTela),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(titulo, style = MaterialTheme.typography.headlineMedium)
        antes()
        Cartao(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_construcao), contentDescription = null, tint = Cores.Acao, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(R.string.em_construcao),
                    style = MaterialTheme.typography.titleSmall,
                    color = Cores.Acao,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Text(texto, style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSecundario, modifier = Modifier.padding(top = 8.dp))
        }
        extra()
    }
}
