package com.ketlinolliveira.meular.ui.abertura

import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * Tempos e curvas da abertura, sem desenho, para dar para testar.
 * Tudo em segundos. Os nomes são os mesmos do protótipo em JavaScript.
 */
object TempoAbertura {
    /** Duração inteira da abertura. */
    const val DURACAO = 3.5f

    /** Quando os objetos se espalham e a caixa desce. */
    const val SAIDA = 2.5f

    /** Quando a tela de baixo começa a aparecer. */
    const val PASSAGEM = 2.75f

    /** Quanto a abertura espera, parada na saída, a tela de baixo carregar. */
    const val ESPERA_MAXIMA = 3f

    /** Prende entre 0 e 1. */
    fun lim(x: Float): Float = max(0f, min(1f, x))

    /** Quanto já andou de a até b, de 0 a 1. */
    fun faixa(t: Float, a: Float, b: Float): Float = lim((t - a) / (b - a))

    fun mix(a: Float, b: Float, k: Float): Float = a + (b - a) * k

    /** Sai rápido e chega devagar. */
    fun sai(k: Float): Float {
        val resto = 1f - k
        return 1f - resto * resto * resto
    }

    /** Começa e termina devagar. */
    fun suave(k: Float): Float = k * k * (3f - 2f * k)

    /** Passa um pouco do ponto e volta, como uma mola. */
    fun mola(k: Float): Float = when {
        k <= 0f -> 0f
        k >= 1f -> 1f
        else -> 1f - exp(-6f * k) * cos(9f * k) * (1f - k)
    }

    /**
     * O instante da cena, a partir do tempo que passou desde que o app abriu.
     * Até a saída, os dois andam juntos. Se a tela de baixo ainda não carregou, a cena
     * segura na saída e segue quando carregar ou, no máximo, depois de [ESPERA_MAXIMA].
     * [carregouEm] é quando o carregamento terminou, contado do mesmo início; nulo se ainda não terminou.
     */
    fun tempoDaCena(decorrido: Float, carregouEm: Float?): Float {
        if (decorrido <= SAIDA) return decorrido
        val soltou = min(max(carregouEm ?: Float.MAX_VALUE, SAIDA), SAIDA + ESPERA_MAXIMA)
        return if (decorrido <= soltou) SAIDA else SAIDA + (decorrido - soltou)
    }
}
