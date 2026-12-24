package com.ketlinolliveira.meular.ui.abertura

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.abertura.TempoAbertura.DURACAO
import com.ketlinolliveira.meular.ui.abertura.TempoAbertura.PASSAGEM
import com.ketlinolliveira.meular.ui.abertura.TempoAbertura.SAIDA
import com.ketlinolliveira.meular.ui.abertura.TempoAbertura.faixa
import com.ketlinolliveira.meular.ui.abertura.TempoAbertura.lim
import com.ketlinolliveira.meular.ui.abertura.TempoAbertura.mix
import com.ketlinolliveira.meular.ui.abertura.TempoAbertura.mola
import com.ketlinolliveira.meular.ui.abertura.TempoAbertura.sai
import com.ketlinolliveira.meular.ui.abertura.TempoAbertura.suave
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Nunito
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

// A abertura é desenhada numa tela de 412 x 892 dp, contada a partir do centro da janela.
private const val W = 412f
private const val H = 892f

// Frente da caixa.
private const val LARG = 148f
private const val ALT = 104f

// Abaixo disso, o conjunto encolhe para caber.
private const val LARGURA_CHEIA = 380f
private const val ALTURA_CHEIA = 560f

// Cores só da abertura: o papelão e os objetos.
private val Azul = Color(0xFF8FB3E8)
private val Menta2 = Color(0xFF6FB5A0)
private val Papelao = Color(0xFFC98252)
private val Papelao2 = Color(0xFFB06F43)
private val Interior = Color(0xFF6E4229)
private val Fita = Color(0xFFF0D5B3)
private val Aba = Color(0xFFDB9764)
private val Assento = Color(0xFFE56F60)

// Os mesmos desenhos do ícone do app.
private const val CASA = "M50.76,28.19 A5,5 0 0 1 57.24,28.19 L77.24,45.19 A5,5 0 0 1 79,49 L79,73 A5,5 0 0 1 74,78 L34,78 A5,5 0 0 1 29,73 L29,49 A5,5 0 0 1 30.76,45.19 Z"
private const val PATA = "M54,55.88 C58.5,55.88 60.75,59 63.25,61.75 C66.5,65.25 65.25,71 60.75,71.25 C58.5,71.38 57.25,70.25 54,70.25 C50.75,70.25 49.5,71.38 47.25,71.25 C42.75,71 41.5,65.25 44.75,61.75 C47.25,59 49.5,55.88 54,55.88 Z M48.65,44.27 A3.62,4.5 -6 1 1 49.6,53.23 A3.62,4.5 -6 1 1 48.65,44.27 Z M59.35,44.27 A3.62,4.5 6 1 1 58.4,53.23 A3.62,4.5 6 1 1 59.35,44.27 Z M40.2,51.43 A3.38,4.12 -22 1 1 43.3,59.07 A3.38,4.12 -22 1 1 40.2,51.43 Z M67.8,51.43 A3.38,4.12 22 1 1 64.7,59.07 A3.38,4.12 22 1 1 67.8,51.43 Z"

private val TRACO = Stroke(width = 5f, join = StrokeJoin.Round)

/**
 * Onde a abertura está. Fica no RaizViewModel para girar a tela não recomeçar do zero.
 * [cena] é o instante do desenho; [decorrido] é o relógio que não para, usado no balanço dos objetos.
 */
@Stable
class RelogioAbertura {
    var cena by mutableFloatStateOf(0f)
    var decorrido by mutableFloatStateOf(0f)
    internal var inicioNanos: Long? = null
    internal var carregouEm: Float? = null
}

/** Faz o relógio andar a cada quadro e avisa quando a abertura acaba. */
@Composable
fun AnimarAbertura(relogio: RelogioAbertura, carregou: () -> Boolean, aoTerminar: () -> Unit) {
    val carregouAgora by rememberUpdatedState(carregou)
    val terminar by rememberUpdatedState(aoTerminar)
    LaunchedEffect(relogio) {
        while (true) {
            val agora = withFrameNanos { it }
            val inicio = relogio.inicioNanos ?: agora.also { relogio.inicioNanos = it }
            val decorrido = (agora - inicio) / 1_000_000_000f
            if (relogio.carregouEm == null && carregouAgora()) relogio.carregouEm = decorrido
            relogio.decorrido = decorrido
            relogio.cena = TempoAbertura.tempoDaCena(decorrido, relogio.carregouEm)
            if (relogio.cena >= DURACAO) {
                terminar()
                break
            }
        }
    }
}

/** A caixa que abre, os objetos que saem e o nome. Decorativa: o leitor de tela lê a tela de baixo. */
@Composable
fun Abertura(relogio: RelogioAbertura, modifier: Modifier = Modifier) {
    val pincel = remember {
        Pincel(
            casa = PathParser().parsePathString(CASA).toPath(),
            pata = PathParser().parsePathString(PATA).toPath(),
        )
    }
    val densidade = LocalDensity.current
    val nome = stringResource(R.string.app_name)
    val medidor = rememberTextMeasurer()
    // 50 dp em sp: a fonte grande do sistema não estoura a tela.
    val estilo = remember(densidade) {
        TextStyle(
            fontFamily = Nunito,
            fontWeight = FontWeight.ExtraBold,
            fontSize = with(densidade) { 50.dp.toSp() },
            color = Cores.Texto,
        )
    }
    val letreiro = remember(nome, estilo, medidor) {
        val inteiro = medidor.measure(nome, estilo)
        Letreiro(
            letras = nome.map { medidor.measure(it.toString(), estilo) },
            posicoes = FloatArray(nome.length) { inteiro.getHorizontalPosition(it, usePrimaryDirection = true) },
            largura = inteiro.size.width.toFloat(),
        )
    }
    Box(modifier.fillMaxSize()) {
        // A caixa e os objetos somem juntos, como uma camada só.
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = 1f - suave(faixa(relogio.cena, 2.65f, 3.05f))
                    compositingStrategy = CompositingStrategy.Offscreen
                },
        ) {
            val t = relogio.cena
            noEspacoDaAbertura(t) { desenharCaixa(t, relogio.decorrido, pincel) }
        }
        Canvas(Modifier.fillMaxSize()) {
            val t = relogio.cena
            noEspacoDaAbertura(t) { desenharNome(t, letreiro) }
        }
    }
}

/** Fica por cima de tudo durante a abertura: os toques não chegam à tela de baixo. */
fun Modifier.bloquearToques(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent().changes.forEach { it.consume() }
    }
}

/**
 * A tela de baixo já está no lugar, no mesmo fundo: aparece de cima para baixo,
 * com borda macia, subindo de leve. Sai da tela quando a abertura termina.
 */
fun Modifier.passagemDaAbertura(relogio: RelogioAbertura): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        val t = relogio.cena
        val mostra = suave(faixa(t, PASSAGEM, DURACAO))
        if (mostra <= 0f) return@drawWithContent
        val borda = 420.dp.toPx()
        val y = mix(-borda, size.height, mostra)
        // Pintar o fundo junto cobre a caixa que ainda some atrás, como no protótipo.
        drawRect(Cores.Fundo)
        translate(top = (1f - sai(faixa(t, PASSAGEM, DURACAO))) * 28.dp.toPx()) {
            this@drawWithContent.drawContent()
        }
        drawRect(
            Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = y, endY = y + borda),
            blendMode = BlendMode.DstIn,
        )
    }

private class Pincel(val casa: Path, val pata: Path) {
    /** Reaproveitado nas formas com cantos diferentes, para não criar um Path a cada quadro. */
    val rascunho = Path()
}

private class Letreiro(val letras: List<TextLayoutResult>, val posicoes: FloatArray, val largura: Float)

/** Objeto que sai da caixa: desenho, posição final a partir da boca, giro final e instante em que sai. */
private class Coisa(val desenho: DrawScope.(Pincel) -> Unit, val x: Float, val y: Float, val giro: Float, val sai: Float)

private val COISAS = listOf(
    Coisa({ planta(it) }, -126f, -74f, -.14f, .72f),
    Coisa({ panela(it) }, 128f, -62f, .12f, .8f),
    Coisa({ luminaria(it) }, -90f, -176f, -.1f, .88f),
    Coisa({ poltrona() }, 94f, -168f, .1f, .96f),
    Coisa({ casa(it) }, 0f, -86f, 0f, 1.06f),
)

private fun graus(radianos: Float): Float = radianos * 180f / PI.toFloat()

/**
 * Leva os números da tela de 412 x 892 dp para a tela real, com o centro no centro da janela.
 * Em tela pequena encolhe, junto com o movimento de descer: o primeiro quadro fica igual ao do sistema.
 */
private fun DrawScope.noEspacoDaAbertura(t: Float, bloco: DrawScope.() -> Unit) {
    val reducao = min(1f, min(size.width / density / LARGURA_CHEIA, size.height / density / ALTURA_CHEIA))
    val escala = density * mix(1f, reducao, suave(faixa(t, .2f, .6f)))
    withTransform({
        translate(size.width / 2f, size.height / 2f)
        scale(escala, escala, Offset.Zero)
        translate(-W / 2f, -H / 2f)
    }, bloco)
}

private fun DrawScope.desenharCaixa(t: Float, relogio: Float, p: Pincel) {
    val desce = suave(faixa(t, .2f, .6f))
    val vai = faixa(t, SAIDA, 3.1f)
    val cai = vai * vai * 150f
    val boca = mix(394f, 500f, desce)
    // A caixa se encolhe, dá um impulso e abre; cada objeto que sai dá um tranco.
    var am = -.13f * sin(PI.toFloat() * faixa(t, .25f, .5f)) + .1f * sin(PI.toFloat() * faixa(t, .5f, .72f))
    for (o in COISAS) am -= .035f * sin(PI.toFloat() * faixa(t, o.sai, o.sai + .16f))
    val sy = 1f + am
    val sx = 1f - am * .6f
    val topo = boca + ALT * (1f - sy)
    val caixa: (DrawScope.() -> Unit) -> Unit = { desenho ->
        withTransform({
            translate(W / 2f, topo + cai)
            scale(sx, sy, Offset.Zero)
        }, desenho)
    }
    val abre = mola(faixa(t, .5f, 1.05f))
    if (abre > 0f) caixa {
        pol(
            Interior, p,
            -LARG / 2 + 4, 4f, LARG / 2 - 4, 4f, LARG / 2 - 12, 4 - 16 * abre, -LARG / 2 + 12, 4 - 16 * abre,
        )
    }
    // Os objetos saem de dentro em arco e ficam flutuando de leve.
    COISAS.forEachIndexed { i, o ->
        val k = faixa(t, o.sai, o.sai + .62f)
        if (k == 0f) return@forEachIndexed
        val m = mola(k)
        val px = sai(k)
        val bal = sin((relogio - o.sai) * 3f + i) * 3f * faixa(t, o.sai + .5f, o.sai + .9f)
        val s = mix(.35f, 1f, sai(lim(k * 1.6f)))
        // Na saída, seguem para fora e somem.
        val v = vai * vai
        val lado = sign(o.x)
        withTransform({
            translate(W / 2f + o.x * px * (1f + v * .7f), boca + mix(60f, o.y, m) + bal - v * (if (o.x != 0f) 60f else 110f))
            rotate(graus(o.giro * m + (1f - px) * lado * 1.2f + v * lado * .5f), Offset.Zero)
            scale(s, s, Offset.Zero)
        }) { o.desenho(this, p) }
    }
    caixa {
        ret(Papelao, p, -LARG / 2, 0f, LARG, ALT, 3f, 3f, 12f, 12f)
        ret(Papelao2, p, -LARG / 2, 0f, LARG, 9f, 3f, 3f, 0f, 0f)
        ret(Fita, p, -13f, 0f, 26f, mix(34f, 26f, abre), 0f, 0f, 4f, 4f)
        ret(Papelao2, -LARG / 2 + 16, ALT - 22, 34f, 5f, 3f)
        ret(Papelao2, -LARG / 2 + 16, ALT - 32, 22f, 5f, 3f)
        // Abas, presas nos cantos de cima.
        for (d in floatArrayOf(-1f, 1f)) {
            withTransform({
                scale(d, 1f, Offset.Zero)
                translate(LARG / 2, 0f)
                rotate(graus(abre * 3.65f), Offset.Zero)
            }) {
                ret(Aba, -LARG / 2, -5f, LARG / 2 + 3, 10f, 4f)
                if (t < .62f) ret(Fita, -LARG / 2, -5f, 13f * (1f - faixa(t, .5f, .62f)), 10f, 0f)
            }
        }
    }
}

/** "Meu Lar", letra por letra. */
private fun DrawScope.desenharNome(t: Float, letreiro: Letreiro) {
    val fora = suave(faixa(t, 2.5f, 2.8f))
    // O texto foi medido em pixels; aqui tudo está em dp da tela de referência.
    val d = density
    val x0 = W / 2f - letreiro.largura / d / 2f
    letreiro.letras.forEachIndexed { i, letra ->
        val a = 1.25f + i * .05f
        val k = faixa(t, a, a + .55f)
        val alfa = sai(lim(k * 2f)) * (1f - fora)
        if (alfa <= 0f) return@forEachIndexed
        val base = 678f + (1f - mola(k)) * 34f - fora * 18f
        withTransform({
            translate(x0 + letreiro.posicoes[i] / d, base)
            scale(1f / d, 1f / d, Offset.Zero)
        }) { drawText(letra, topLeft = Offset(0f, -letra.firstBaseline), alpha = alfa) }
    }
}

// Formas, com os mesmos nomes do protótipo.

private fun DrawScope.ret(cor: Color, x: Float, y: Float, w: Float, h: Float, r: Float) {
    drawRoundRect(cor, Offset(x, y), Size(w, h), CornerRadius(r))
}

/** Retângulo com cada canto diferente: em cima à esquerda, em cima à direita, embaixo à direita, embaixo à esquerda. */
private fun DrawScope.ret(
    cor: Color, p: Pincel, x: Float, y: Float, w: Float, h: Float,
    se: Float, sd: Float, id: Float, ie: Float,
) {
    p.rascunho.reset()
    p.rascunho.addRoundRect(
        RoundRect(x, y, x + w, y + h, CornerRadius(se), CornerRadius(sd), CornerRadius(id), CornerRadius(ie)),
    )
    drawPath(p.rascunho, cor)
}

/** Polígono preenchido e com contorno de 5 dp na mesma cor, para os cantos ficarem redondos. */
private fun DrawScope.pol(cor: Color, p: Pincel, vararg pontos: Float) {
    val caminho = p.rascunho
    caminho.reset()
    caminho.moveTo(pontos[0], pontos[1])
    for (i in 2 until pontos.size step 2) caminho.lineTo(pontos[i], pontos[i + 1])
    caminho.close()
    drawPath(caminho, cor)
    drawPath(caminho, cor, style = TRACO)
}

private fun DrawScope.folha(cor: Color, g: Float, l: Float) {
    withTransform({ rotate(graus(g), Offset.Zero) }) {
        drawOval(cor, Offset(-9f, -l), Size(18f, l))
    }
}

// Objetos, desenhados em volta do próprio centro.

private fun DrawScope.casa(p: Pincel) {
    withTransform({
        scale(2.3f, 2.3f, Offset.Zero)
        translate(-54f, -53f)
    }) {
        drawPath(p.casa, Cores.Acao)
        drawPath(p.pata, Cores.Fundo)
    }
}

private fun DrawScope.planta(p: Pincel) {
    translate(top = 8f) {
        folha(Menta2, -.75f, 36f)
        folha(Menta2, .75f, 36f)
        folha(Cores.Apoio, 0f, 46f)
    }
    pol(Cores.Texto, p, -16f, 8f, 16f, 8f, 12f, 34f, -12f, 34f)
}

private fun DrawScope.luminaria(p: Pincel) {
    ret(Cores.Texto, -2.5f, -8f, 5f, 44f, 2f)
    ret(Cores.Texto, -15f, 33f, 30f, 6f, 3f)
    pol(Cores.Importante, p, -11f, -34f, 11f, -34f, 21f, -6f, -21f, -6f)
}

private fun DrawScope.poltrona() {
    ret(Cores.Texto, -22f, 24f, 6f, 12f, 3f)
    ret(Cores.Texto, 16f, 24f, 6f, 12f, 3f)
    ret(Cores.Essencial, -24f, -30f, 48f, 50f, 14f)
    ret(Assento, -24f, 4f, 48f, 18f, 6f)
    ret(Cores.Essencial, -34f, -6f, 15f, 33f, 7f)
    ret(Cores.Essencial, 19f, -6f, 15f, 33f, 7f)
}

private fun DrawScope.panela(p: Pincel) {
    ret(Azul, -36f, -4f, 72f, 8f, 4f)
    ret(Azul, p, -26f, -10f, 52f, 36f, 3f, 3f, 12f, 12f)
    ret(Cores.Texto, -28f, -17f, 56f, 7f, 4f)
    ret(Cores.Texto, -5f, -26f, 10f, 8f, 4f)
}
