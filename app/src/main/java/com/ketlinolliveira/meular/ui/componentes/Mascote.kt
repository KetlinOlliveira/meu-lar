package com.ketlinolliveira.meular.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.tema.animacoesDesligadas
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Poses do gatinho. As referências a R.drawable são diretas, e não pelo nome,
 * para o build de release enxergar que as imagens são usadas e não removê-las.
 * Todas as camadas de uma pose têm o mesmo tamanho e enquadramento: basta empilhar.
 * pivoRabo é o ponto, em fração da imagem, onde o rabo encosta no corpo.
 */
enum class PoseGato(
    @param:DrawableRes val corpo: Int,
    @param:DrawableRes val olhosFechados: Int?,
    @param:DrawableRes val rabo: Int?,
    val pivoRabo: TransformOrigin?,
) {
    SENTADO(R.drawable.gato_sentado, R.drawable.gato_sentado_piscando, R.drawable.gato_sentado_rabo, TransformOrigin(0.543f, 0.820f)),
    ACENANDO(R.drawable.gato_acenando, R.drawable.gato_acenando_piscando, R.drawable.gato_acenando_rabo, TransformOrigin(0.536f, 0.822f)),
    CAIXA(R.drawable.gato_caixa, R.drawable.gato_caixa_piscando, null, null),
    COMEMORANDO(R.drawable.gato_comemorando, null, R.drawable.gato_comemorando_rabo, TransformOrigin(0.540f, 0.832f)),
    DORMINDO(R.drawable.gato_dormindo, null, null, null),
    ERRO(R.drawable.gato_erro, R.drawable.gato_erro_piscando, R.drawable.gato_erro_rabo, TransformOrigin(0.534f, 0.804f)),
}

// Ida e volta: cada metade dura a metade do ciclo.
private const val CICLO_RESPIRAR_MS = 3200
private const val CICLO_RABO_MS = 2600
private const val PISCADA_MS = 150L
private const val ALTURA_PULO = 0.09f
private val ORIGEM_RESPIRAR = TransformOrigin(0.5f, 0.97f)

/**
 * O gatinho do app. É só enfeite: não tem descrição para o leitor de tela, porque o texto da tela
 * já diz o que aconteceu, e o toque dá um pulinho sem virar ação acessível.
 * tocavel = false quando ele fica por cima de algo tocável e não pode roubar o toque.
 * O espaço é reservado desde o início, e o gato só aparece quando todas as camadas estão prontas,
 * para a tela não pular e o rabo não aparecer sozinho.
 */
@Composable
fun Mascote(pose: PoseGato, modifier: Modifier = Modifier, ladoDp: Dp = 180.dp, tocavel: Boolean = true) {
    val ladoPx = with(LocalDensity.current) { ladoDp.roundToPx() }
    val semAnimacao = animacoesDesligadas()
    Box(modifier.size(ladoDp)) {
        key(pose) {
            val corpo = imagemReduzida(pose.corpo, ladoPx)
            val rabo = pose.rabo?.let { imagemReduzida(it, ladoPx) }
            // Parado, ele não pisca: nem precisa carregar os olhos fechados.
            val fechados = if (semAnimacao) null else pose.olhosFechados?.let { imagemReduzida(it, ladoPx) }
            val pronto = corpo != null &&
                (pose.rabo == null || rabo != null) &&
                (semAnimacao || pose.olhosFechados == null || fechados != null)
            if (pronto) {
                if (semAnimacao) GatoParado(corpo, rabo) else GatoAnimado(pose, corpo, rabo, fechados, tocavel)
            }
        }
    }
}

@Composable
private fun BoxScope.GatoParado(corpo: ImageBitmap, rabo: ImageBitmap?) {
    if (rabo != null) Camada(rabo)
    Camada(corpo)
}

@Composable
private fun BoxScope.GatoAnimado(pose: PoseGato, corpo: ImageBitmap, rabo: ImageBitmap?, fechados: ImageBitmap?, tocavel: Boolean) {
    val transicao = rememberInfiniteTransition(label = "gato")
    val respiro by transicao.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(CICLO_RESPIRAR_MS / 2, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "respirar",
    )
    val anguloRabo by transicao.animateFloat(
        initialValue = -5f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(CICLO_RABO_MS / 2, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "rabo",
    )
    var piscando by remember { mutableStateOf(false) }
    val pulo = remember { Animatable(0f) }
    val escopo = rememberCoroutineScope()

    if (fechados != null) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(Random.nextLong(3000, 6001))
                piscando = true
                delay(PISCADA_MS)
                piscando = false
            }
        }
    }
    if (pose == PoseGato.COMEMORANDO) {
        LaunchedEffect(Unit) {
            repeat(3) {
                pular(pulo)
                delay(80)
            }
        }
    }

    // Os valores animados são lidos dentro de graphicsLayer: muda só o desenho, a tela não recompõe.
    Box(
        Modifier
            .matchParentSize()
            .then(if (tocavel) Modifier.pointerInput(Unit) { detectTapGestures { escopo.launch { pular(pulo) } } } else Modifier)
            .graphicsLayer {
                transformOrigin = ORIGEM_RESPIRAR
                scaleY = 1f + 0.016f * respiro
                scaleX = 1f - 0.006f * respiro
                translationY = -ALTURA_PULO * size.height * pulo.value
            },
    ) {
        if (rabo != null) {
            Camada(rabo, Modifier.graphicsLayer {
                transformOrigin = pose.pivoRabo ?: TransformOrigin.Center
                rotationZ = anguloRabo
            })
        }
        Camada(corpo, Modifier.graphicsLayer { alpha = if (piscando && fechados != null) 0f else 1f })
        if (fechados != null) Camada(fechados, Modifier.graphicsLayer { alpha = if (piscando) 1f else 0f })
    }
}

/** Sobe rápido e volta com mola. pulo vai de 0 (no chão) a 1 (no alto). */
private suspend fun pular(pulo: Animatable<Float, *>) {
    pulo.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
    pulo.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
}

@Composable
private fun Camada(imagem: ImageBitmap, modifier: Modifier = Modifier) {
    Image(imagem, contentDescription = null, modifier = modifier.fillMaxSize(), contentScale = ContentScale.Fit)
}
