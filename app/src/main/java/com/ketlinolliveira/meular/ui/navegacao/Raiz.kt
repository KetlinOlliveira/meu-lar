package com.ketlinolliveira.meular.ui.navegacao

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.Aviso
import com.ketlinolliveira.meular.ui.convite.AceitarConviteTela
import com.ketlinolliveira.meular.ui.questionario.QuestionarioTela
import com.ketlinolliveira.meular.ui.questionario.QuestionarioViewModel
import com.ketlinolliveira.meular.ui.tema.Cores

@Composable
fun Raiz(viewModel: RaizViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val convite by viewModel.convite.collectAsStateWithLifecycle()
    val removida by viewModel.removida.collectAsStateWithLifecycle()
    // O Surface dá a todas as telas o fundo e a cor de texto padrão do tema.
    Surface(modifier = Modifier.fillMaxSize(), color = Cores.Fundo, contentColor = Cores.Texto) {
        val codigo = convite
        when (val atual = estado) {
            EstadoRaiz.Carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Cores.Acao)
            }
            // Quem chegou pelo link sem estar logado entra primeiro; o convite espera.
            EstadoRaiz.Deslogado -> if (codigo == null) NavegacaoConta() else Column(Modifier.fillMaxSize()) {
                Aviso(
                    stringResource(R.string.aceitar_entre_primeiro),
                    erro = false,
                    icone = R.drawable.ic_pessoas,
                    modifier = Modifier.statusBarsPadding().fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp),
                )
                Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.statusBars)) { NavegacaoConta() }
            }
            // Com convite esperando, ele vem antes do questionário: quem ainda não tem plano pula o questionário.
            is EstadoRaiz.SemCasa -> if (codigo != null) AceitarConviteTela(codigo, temPlano = false)
            else QuestionarioTela(
                // A chave com o uid separa as respostas de cada conta no mesmo aparelho.
                viewModel = hiltViewModel<QuestionarioViewModel>(key = "questionario_${atual.uid}"),
            )
            is EstadoRaiz.ComCasa -> Box(Modifier.fillMaxSize()) {
                // Trocar de casa (entrar, sair ou ser removida) recomeça as abas do zero.
                key(atual.casaId) { NavegacaoPrincipal() }
                // Por cima das abas: com "Agora não", a pessoa volta para onde estava.
                if (codigo != null) {
                    Surface(Modifier.fillMaxSize(), color = Cores.Fundo, contentColor = Cores.Texto) {
                        AceitarConviteTela(codigo, temPlano = true)
                    }
                }
            }
        }

        if (removida) {
            AlertDialog(
                onDismissRequest = viewModel::avisoRemovidaVisto,
                title = { Text(stringResource(R.string.juntos_removida_titulo)) },
                text = { Text(stringResource(R.string.juntos_removida_texto)) },
                confirmButton = {
                    TextButton(onClick = viewModel::avisoRemovidaVisto) { Text(stringResource(R.string.juntos_entendi)) }
                },
            )
        }
    }
}
