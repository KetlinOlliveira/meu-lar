package com.ketlinolliveira.meular.ui.navegacao

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ketlinolliveira.meular.ui.casa.CasaTela
import com.ketlinolliveira.meular.ui.cofrinho.CofrinhoTela
import com.ketlinolliveira.meular.ui.catalogo.CatalogoDebug
import com.ketlinolliveira.meular.ui.componentes.ItemNavegacao
import com.ketlinolliveira.meular.ui.convite.JuntosTela
import com.ketlinolliveira.meular.ui.componentes.Movimento
import com.ketlinolliveira.meular.ui.componentes.NavegacaoInferiorFlutuante
import com.ketlinolliveira.meular.ui.inicio.InicioTela
import com.ketlinolliveira.meular.ui.lista.EditarListaTela
import com.ketlinolliveira.meular.ui.lista.ListaTela
import com.ketlinolliveira.meular.ui.perfil.EditarCasaTela
import com.ketlinolliveira.meular.ui.perfil.EditarCasaViewModel
import com.ketlinolliveira.meular.ui.perfil.PerfilTela
import com.ketlinolliveira.meular.ui.perfil.SecaoEdicao
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.animacoesDesligadas

@Composable
fun NavegacaoPrincipal(navController: NavHostController = rememberNavController()) {
    // Só existir já liga a sincronização da lista de presentes enquanto o app está aberto.
    hiltViewModel<PrincipalViewModel>()
    val entrada by navController.currentBackStackEntryAsState()
    val destino = entrada?.destination
    val abaAtual = AbaPrincipal.entries.firstOrNull { aba -> destino?.hierarchy?.any { it.route == aba.rota } == true }

    val semAnimacao = animacoesDesligadas()
    // A tela que sai some rápido; a que entra aparece logo depois, crescendo de leve (98% para 100%).
    val entrar: EnterTransition = if (semAnimacao) EnterTransition.None
    else fadeIn(tween(Movimento.MEDIO - 90, delayMillis = 90)) + scaleIn(tween(Movimento.MEDIO - 90, delayMillis = 90), initialScale = 0.98f)
    val sair: ExitTransition = if (semAnimacao) ExitTransition.None else fadeOut(tween(90))

    Scaffold(
        containerColor = Cores.Fundo,
        bottomBar = {
            if (abaAtual != null) {
                NavegacaoInferiorFlutuante {
                    AbaPrincipal.entries.forEach { aba ->
                        ItemNavegacao(
                            rotulo = stringResource(aba.rotulo),
                            icone = aba.icone,
                            selecionado = aba == abaAtual,
                            onClick = { navController.irParaAba(aba) },
                        )
                    }
                }
            }
        },
    ) { espaco ->
        NavHost(
            navController = navController,
            startDestination = AbaPrincipal.INICIO.rota,
            // consumeWindowInsets: as telas de dentro não somam de novo a barra de status que o Scaffold já descontou.
            modifier = Modifier.padding(espaco).consumeWindowInsets(espaco),
            enterTransition = { entrar },
            exitTransition = { sair },
            popEnterTransition = { entrar },
            popExitTransition = { sair },
        ) {
            AbaPrincipal.entries.forEach { aba ->
                composable(aba.rota) {
                    when (aba) {
                        AbaPrincipal.INICIO -> InicioTela(
                            onAbrirCasa = { navController.irParaAba(AbaPrincipal.CASA) },
                            onInformarGuardar = { navController.navigate(Rotas.editar(SecaoEdicao.RITMO)) },
                            onAbrirJuntos = { navController.navigate(Rotas.JUNTOS) },
                            onAbrirLista = { navController.navigate(Rotas.LISTA) },
                        )
                        AbaPrincipal.CASA -> CasaTela(onAbrirLista = { navController.navigate(Rotas.LISTA) })
                        AbaPrincipal.COFRINHO -> CofrinhoTela(
                            onAbrirJuntos = { navController.navigate(Rotas.JUNTOS) },
                            onInformarGuardar = { navController.navigate(Rotas.editar(SecaoEdicao.RITMO)) },
                        )
                        AbaPrincipal.PERFIL -> PerfilTela(
                            onEditar = { navController.navigate(Rotas.editar(it)) },
                            onAbrirJuntos = { navController.navigate(Rotas.JUNTOS) },
                            onAbrirCatalogo = if (CatalogoDebug.DISPONIVEL) {
                                { navController.navigate(Rotas.CATALOGO) }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
            composable(
                Rotas.EDITAR,
                arguments = listOf(navArgument(EditarCasaViewModel.ARG_SECAO) { type = NavType.StringType }),
            ) {
                EditarCasaTela(onFechar = { navController.popBackStack() })
            }
            composable(Rotas.LISTA) {
                ListaTela(
                    onVoltar = { navController.popBackStack() },
                    onEditar = { navController.navigate(Rotas.LISTA_EDITAR) },
                )
            }
            composable(Rotas.JUNTOS) {
                JuntosTela(onVoltar = { navController.popBackStack() })
            }
            composable(Rotas.LISTA_EDITAR) {
                EditarListaTela(onFechar = { navController.popBackStack() })
            }
            if (CatalogoDebug.DISPONIVEL) {
                composable(Rotas.CATALOGO) {
                    CatalogoDebug.Tela(onVoltar = { navController.popBackStack() })
                }
            }
        }
    }
}

/** Troca de aba sem empilhar telas: cada aba guarda e recupera o próprio estado. */
private fun NavHostController.irParaAba(aba: AbaPrincipal) {
    navigate(aba.rota) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
