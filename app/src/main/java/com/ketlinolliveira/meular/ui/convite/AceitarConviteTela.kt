package com.ketlinolliveira.meular.ui.convite

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.ResultadoConvite
import com.ketlinolliveira.meular.ui.componentes.Aviso
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas

/**
 * Aparece por cima de tudo quando há um convite esperando resposta.
 * temPlano: a pessoa já tem uma casa, e precisa saber que ela não será apagada.
 */
@Composable
fun AceitarConviteTela(
    codigo: String,
    temPlano: Boolean,
    viewModel: AceitarConviteViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Voltar é o mesmo que "Agora não".
    BackHandler(enabled = !estado.enviando, onBack = viewModel::recusar)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(Medidas.EspacoTela),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_pessoas),
            contentDescription = null,
            tint = Cores.Apoio,
            modifier = Modifier.padding(top = 24.dp).size(48.dp),
        )
        Text(
            stringResource(R.string.aceitar_titulo),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.aceitar_texto), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(R.string.aceitar_codigo, codigo),
            style = MaterialTheme.typography.bodyMedium,
            color = Cores.TextoSecundario,
        )
        if (temPlano) Aviso(stringResource(R.string.aceitar_ja_tem_plano), erro = false, icone = R.drawable.ic_aviso)

        estado.erro?.let { erro ->
            Aviso(
                erro.texto(),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        BotaoPrincipal(
            texto = stringResource(if (estado.enviando) R.string.aceitar_entrando else R.string.aceitar_botao),
            onClick = { viewModel.aceitar(codigo) },
            habilitado = !estado.enviando,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        BotaoSecundario(
            texto = stringResource(R.string.aceitar_agora_nao),
            onClick = viewModel::recusar,
            habilitado = !estado.enviando,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ResultadoConvite.texto(): String = stringResource(
    when (this) {
        ResultadoConvite.NAO_ENCONTRADO -> R.string.aceitar_erro_nao_encontrado
        ResultadoConvite.VENCIDO -> R.string.aceitar_erro_vencido
        ResultadoConvite.RECUSADO -> R.string.aceitar_erro_recusado
        ResultadoConvite.SEM_INTERNET -> R.string.aceitar_erro_internet
        ResultadoConvite.ACEITO, ResultadoConvite.ERRO -> R.string.aceitar_erro
    },
)
