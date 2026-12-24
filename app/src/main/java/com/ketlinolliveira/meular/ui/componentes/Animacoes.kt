package com.ketlinolliveira.meular.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.ui.tema.animacoesDesligadas
import kotlinx.coroutines.delay

/** Durações em um lugar só, para tudo ter o mesmo ritmo. Curtas de propósito. */
object Movimento {
    const val CURTO = 180
    const val MEDIO = 320
    const val LONGO = 600
}

/**
 * Número que corre do valor antigo até o novo quando muda, por exemplo o quanto falta.
 * Na primeira vez aparece direto no valor final. Com as animações desligadas, sempre direto.
 * Quem mostra o número deve dar ao leitor de tela o valor final, não o intermediário.
 */
@Composable
fun valorAnimado(alvo: Long): Long {
    val semAnimacao = animacoesDesligadas()
    var exibido by remember { mutableLongStateOf(alvo) }
    LaunchedEffect(alvo) {
        if (semAnimacao || exibido == alvo) {
            exibido = alvo
            return@LaunchedEffect
        }
        val inicio = exibido
        val progresso = Animatable(0f)
        progresso.animateTo(1f, tween(Movimento.LONGO, easing = FastOutSlowInEasing)) {
            exibido = inicio + ((alvo - inicio) * value).toLong()
        }
        exibido = alvo
    }
    return if (semAnimacao) alvo else exibido
}

/** Mesma ideia para números inteiros pequenos, como a porcentagem. */
@Composable
fun valorAnimado(alvo: Int): Int = valorAnimado(alvo.toLong()).toInt()

/**
 * Cartão que sobe um pouco e aparece ao entrar na tela, um depois do outro (indice).
 * Só anima a primeira vez: voltar a rolar até ele não repete. Sem animações, já nasce no lugar.
 */
@Composable
fun EntradaSuave(modifier: Modifier = Modifier, indice: Int = 0, conteudo: @Composable () -> Unit) {
    val semAnimacao = animacoesDesligadas()
    var jaEntrou by rememberSaveable { mutableStateOf(semAnimacao) }
    val progresso = remember { Animatable(if (jaEntrou) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!jaEntrou) {
            delay(indice.coerceAtMost(6) * 50L)
            progresso.animateTo(1f, tween(Movimento.MEDIO, easing = FastOutSlowInEasing))
            jaEntrou = true
        }
    }
    val deslocamento = with(LocalDensity.current) { 16.dp.toPx() }
    Box(
        modifier.graphicsLayer {
            alpha = progresso.value
            translationY = (1f - progresso.value) * deslocamento
        },
    ) { conteudo() }
}

/**
 * Falso enquanto a tela ainda está escondida embaixo da abertura do app.
 * Quem anima ao entrar espera ficar verdadeiro, para a pessoa ver o movimento.
 */
val LocalTelaAVista = compositionLocalOf { true }

/**
 * Fração de 0 a 1 para barras de progresso: na primeira vez preenche a partir do zero,
 * depois anda até o valor novo. Sem animações, já mostra o valor final.
 * Embaixo da abertura, espera a tela aparecer para começar a encher.
 */
@Composable
fun fracaoAnimada(alvo: Float): Float {
    val semAnimacao = animacoesDesligadas()
    val aVista = LocalTelaAVista.current
    val fracao = remember { Animatable(if (semAnimacao) alvo else 0f) }
    LaunchedEffect(alvo, aVista) {
        if (semAnimacao) fracao.snapTo(alvo)
        else if (aVista) fracao.animateTo(alvo, tween(Movimento.LONGO, easing = FastOutSlowInEasing))
    }
    return if (semAnimacao) alvo else fracao.value
}
