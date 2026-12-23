package com.ketlinolliveira.meular.ui.tema

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ketlinolliveira.meular.R

/**
 * Nunito, licença SIL Open Font License 1.1 (texto em licencas/Nunito-OFL.txt).
 * Os quatro pesos foram gerados a partir da fonte variável oficial do Google Fonts.
 */
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
)

private fun estilo(tamanho: Int, altura: Int, peso: FontWeight) = TextStyle(
    fontFamily = Nunito,
    fontWeight = peso,
    fontSize = tamanho.sp,
    lineHeight = altura.sp,
)

/** Tudo em sp: cresce junto com o tamanho de fonte escolhido no sistema. */
val TipografiaMeuLar = Typography(
    displaySmall = estilo(34, 40, FontWeight.ExtraBold),
    headlineMedium = estilo(28, 34, FontWeight.ExtraBold),
    headlineSmall = estilo(24, 30, FontWeight.Bold),
    titleLarge = estilo(20, 26, FontWeight.Bold),
    titleMedium = estilo(17, 22, FontWeight.Bold),
    titleSmall = estilo(15, 20, FontWeight.Bold),
    bodyLarge = estilo(16, 22, FontWeight.Normal),
    bodyMedium = estilo(14, 20, FontWeight.Normal),
    bodySmall = estilo(12, 16, FontWeight.Normal),
    labelLarge = estilo(15, 20, FontWeight.Bold),
    labelMedium = estilo(13, 16, FontWeight.SemiBold),
    labelSmall = estilo(12, 16, FontWeight.SemiBold),
)
