package com.ketlinolliveira.meular.ui.navegacao

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ketlinolliveira.meular.ui.criarconta.CriarContaTela
import com.ketlinolliveira.meular.ui.entrar.EntrarTela
import com.ketlinolliveira.meular.ui.recuperarsenha.RecuperarSenhaTela
import com.ketlinolliveira.meular.ui.recuperarsenha.RecuperarSenhaViewModel
import com.ketlinolliveira.meular.ui.tema.Cores

private object RotasConta {
    const val ENTRAR = "entrar"
    const val CRIAR = "criar_conta"
    const val RECUPERAR = "recuperar_senha?${RecuperarSenhaViewModel.ARG_EMAIL}={${RecuperarSenhaViewModel.ARG_EMAIL}}"
    fun recuperar(email: String) = "recuperar_senha?${RecuperarSenhaViewModel.ARG_EMAIL}=${Uri.encode(email.trim())}"
}

/** Telas de quem ainda não entrou. Ao entrar ou criar conta, a Raiz troca para as abas. */
@Composable
fun NavegacaoConta() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = RotasConta.ENTRAR,
        modifier = Modifier.fillMaxSize().background(Cores.Fundo),
    ) {
        composable(RotasConta.ENTRAR) {
            EntrarTela(
                onCriarConta = { navController.navigate(RotasConta.CRIAR) },
                onEsqueciSenha = { email -> navController.navigate(RotasConta.recuperar(email)) },
            )
        }
        composable(RotasConta.CRIAR) {
            CriarContaTela(onVoltar = { navController.popBackStack() })
        }
        composable(
            route = RotasConta.RECUPERAR,
            arguments = listOf(
                navArgument(RecuperarSenhaViewModel.ARG_EMAIL) {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) {
            RecuperarSenhaTela(onVoltar = { navController.popBackStack() })
        }
    }
}
