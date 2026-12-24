package com.ketlinolliveira.meular.ui.componentes

import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * true enquanto um leitor de tela (TalkBack) está ligado. Conteúdo que passa sozinho
 * deve ficar parado: a pessoa não teria tempo de ouvir antes de mudar.
 */
@Composable
fun leitorDeTelaLigado(): Boolean {
    val contexto = LocalContext.current
    val gerenciador = remember(contexto) { contexto.getSystemService(AccessibilityManager::class.java) }
    var ligado by remember(gerenciador) { mutableStateOf(gerenciador?.isTouchExplorationEnabled == true) }
    DisposableEffect(gerenciador) {
        val ouvinte = AccessibilityManager.TouchExplorationStateChangeListener { ligado = it }
        gerenciador?.addTouchExplorationStateChangeListener(ouvinte)
        onDispose { gerenciador?.removeTouchExplorationStateChangeListener(ouvinte) }
    }
    return ligado
}
