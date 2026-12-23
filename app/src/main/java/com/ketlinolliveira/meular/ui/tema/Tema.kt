package com.ketlinolliveira.meular.ui.tema

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Medidas comuns do visual. */
object Medidas {
    val CantoCartao = 20.dp
    val ToqueMinimo = 48.dp
    val EspacoTela = 20.dp
}

val FormatoCartao = RoundedCornerShape(Medidas.CantoCartao)
val FormatoPilula = RoundedCornerShape(percent = 50)

private val EsquemaEscuro = darkColorScheme(
    primary = Cores.Acao,
    onPrimary = Cores.TextoSobreAcao,
    secondary = Cores.Apoio,
    onSecondary = Cores.Fundo,
    tertiary = Cores.Importante,
    background = Cores.Fundo,
    onBackground = Cores.Texto,
    surface = Cores.Fundo,
    onSurface = Cores.Texto,
    surfaceVariant = Cores.Cartao,
    onSurfaceVariant = Cores.TextoSecundario,
    surfaceContainer = Cores.Cartao,
    surfaceContainerHigh = Cores.Cartao,
    outline = Cores.TextoSecundario,
    outlineVariant = Cores.Contorno,
    error = Cores.Essencial,
    onError = Cores.Fundo,
)

private val FormasMeuLar = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = FormatoCartao,
    large = FormatoCartao,
)

/** Só existe tema escuro, de propósito. */
@Composable
fun MeuLarTema(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaEscuro,
        typography = TipografiaMeuLar,
        shapes = FormasMeuLar,
        content = content,
    )
}

/**
 * true quando a pessoa desligou as animações nas opções do sistema.
 * As animações do Compose já respeitam isso; use para transições feitas à mão.
 */
@Composable
fun animacoesDesligadas(): Boolean {
    val contexto = LocalContext.current
    return remember(contexto) {
        Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
