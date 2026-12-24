package com.ketlinolliveira.meular.ui.casa

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.Mascote
import com.ketlinolliveira.meular.ui.componentes.Movimento
import com.ketlinolliveira.meular.ui.componentes.PoseGato
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao
import com.ketlinolliveira.meular.ui.tema.animacoesDesligadas
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

private val CORES_FESTA = listOf(Cores.Acao, Cores.Apoio, Cores.Importante, Cores.Essencial)
private const val PONTOS = 14
private const val TEMPO_NA_TELA_MS = 2600L

/**
 * Aviso curto quando um cômodo chega a 100%: o gato comemorando e o cartão aparecem, alguns pontinhos nas cores do tema
 * se espalham em volta dele, e tudo some sozinho. O leitor de tela anuncia o texto.
 * Com as animações desligadas, o cartão aparece parado, sem os pontinhos, e some depois do mesmo tempo.
 * key(nome) em quem chama faz a comemoração recomeçar se outro cômodo completar logo em seguida.
 */
@Composable
internal fun ComemoracaoComodo(nome: String, onFim: () -> Unit, modifier: Modifier = Modifier) {
    val semAnimacao = animacoesDesligadas()
    val entrada = remember { Animatable(if (semAnimacao) 1f else 0f) }
    val festa = remember { Animatable(if (semAnimacao) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!semAnimacao) {
            coroutineScope {
                listOf(
                    async { entrada.animateTo(1f, tween(Movimento.MEDIO, easing = FastOutSlowInEasing)) },
                    async { festa.animateTo(1f, tween(900, easing = LinearEasing)) },
                ).awaitAll()
            }
        }
        delay(TEMPO_NA_TELA_MS)
        if (!semAnimacao) entrada.animateTo(0f, tween(Movimento.CURTO))
        onFim()
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        if (!semAnimacao) {
            Canvas(Modifier.matchParentSize()) {
                val t = festa.value
                if (t >= 1f) return@Canvas
                val centro = Offset(size.width / 2, size.height / 2)
                val alcance = size.minDimension * 0.9f
                repeat(PONTOS) { i ->
                    val angulo = (i * 360f / PONTOS + 10f * (i % 3)) * (Math.PI / 180).toFloat()
                    val distancia = alcance * (0.35f + 0.65f * t) * (if (i % 2 == 0) 1f else 0.75f)
                    drawCircle(
                        color = CORES_FESTA[i % CORES_FESTA.size].copy(alpha = 1f - t),
                        radius = (if (i % 3 == 0) 5f else 3.5f) * density,
                        center = Offset(centro.x + cos(angulo) * distancia, centro.y + sin(angulo) * distancia * 0.6f),
                    )
                }
            }
        }
        // O gato entra e sai junto com o cartão.
        Column(
            modifier = Modifier
                .padding(horizontal = 40.dp, vertical = 28.dp)
                .graphicsLayer {
                    alpha = entrada.value
                    val escala = 0.85f + 0.15f * entrada.value
                    scaleX = escala
                    scaleY = escala
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Mascote(PoseGato.COMEMORANDO, ladoDp = 150.dp)
            Surface(
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                shape = FormatoCartao,
                color = Cores.Cartao,
                contentColor = Cores.Texto,
                shadowElevation = 6.dp,
            ) {
                Row(
                    Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Cores.Apoio, modifier = Modifier.size(28.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.comodo_completo_titulo, nome), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.comodo_completo_texto),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Cores.TextoSecundario,
                        )
                    }
                }
            }
        }
    }
}
