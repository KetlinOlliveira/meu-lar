package com.ketlinolliveira.meular.ui.perfil

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.TelaProvisoria
import com.ketlinolliveira.meular.ui.tema.Cores

/** onAbrirCatalogo chega null na versão release, e o botão não aparece. */
@Composable
fun PerfilTela(
    onAbrirCatalogo: (() -> Unit)?,
    viewModel: PerfilViewModel = hiltViewModel(),
) {
    val usuario by viewModel.usuario.collectAsStateWithLifecycle()

    TelaProvisoria(
        titulo = stringResource(R.string.perfil_titulo),
        texto = stringResource(R.string.perfil_provisorio),
        antes = {
            usuario?.let {
                Cartao(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        it.nome ?: stringResource(R.string.perfil_nome_pendente),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (it.nome == null) Cores.TextoSecundario else Cores.Texto,
                    )
                    Text(it.email, style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSecundario)
                }
            }
        },
    ) {
        if (onAbrirCatalogo != null) {
            BotaoSecundario(
                texto = stringResource(R.string.catalogo_abrir),
                onClick = onAbrirCatalogo,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        BotaoSecundario(
            texto = stringResource(R.string.perfil_sair),
            onClick = viewModel::sair,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
