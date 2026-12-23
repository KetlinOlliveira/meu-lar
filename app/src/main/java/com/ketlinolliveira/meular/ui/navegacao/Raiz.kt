package com.ketlinolliveira.meular.ui.navegacao

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.ui.questionario.QuestionarioTela
import com.ketlinolliveira.meular.ui.questionario.QuestionarioViewModel
import com.ketlinolliveira.meular.ui.tema.Cores

@Composable
fun Raiz(viewModel: RaizViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // O Surface dá a todas as telas o fundo e a cor de texto padrão do tema.
    Surface(modifier = Modifier.fillMaxSize(), color = Cores.Fundo, contentColor = Cores.Texto) {
        when (val atual = estado) {
            EstadoRaiz.Carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Cores.Acao)
            }
            EstadoRaiz.Deslogado -> NavegacaoConta()
            // A chave com o uid separa as respostas de cada conta no mesmo aparelho.
            is EstadoRaiz.SemCasa -> QuestionarioTela(
                viewModel = hiltViewModel<QuestionarioViewModel>(key = "questionario_${atual.uid}"),
            )
            is EstadoRaiz.ComCasa -> NavegacaoPrincipal()
        }
    }
}
