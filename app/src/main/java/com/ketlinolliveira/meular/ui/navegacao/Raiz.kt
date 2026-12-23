package com.ketlinolliveira.meular.ui.navegacao

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.ui.tema.Cores

@Composable
fun Raiz(viewModel: RaizViewModel = hiltViewModel()) {
    val sessao by viewModel.sessao.collectAsStateWithLifecycle()
    // O Surface dá a todas as telas o fundo e a cor de texto padrão do tema.
    Surface(modifier = Modifier.fillMaxSize(), color = Cores.Fundo, contentColor = Cores.Texto) {
        when (sessao) {
            Sessao.Deslogado -> NavegacaoConta()
            is Sessao.Logado -> NavegacaoPrincipal()
        }
    }
}
