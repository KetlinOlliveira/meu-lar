package com.ketlinolliveira.meular.ui.convite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.ketlinolliveira.meular.ui.tema.FormatoCartao

/**
 * QR Code do texto, desenhado em preto sobre branco: a câmera lê melhor com contraste máximo,
 * por isso aqui não uso as cores do tema. A margem branca em volta também faz parte do código.
 */
@Composable
fun QrCode(texto: String, descricao: String, modifier: Modifier = Modifier, lado: Dp = 220.dp) {
    val matriz = remember(texto) { gerarMatriz(texto) }
    Box(
        modifier
            .semantics { contentDescription = descricao }
            .background(Color.White, FormatoCartao)
            .padding(28.dp),
    ) {
        Canvas(Modifier.size(lado)) {
            val modulo = size.width / matriz.width
            for (y in 0 until matriz.height) {
                for (x in 0 until matriz.width) {
                    if (matriz[x, y]) {
                        // Um pouquinho maior que o módulo, para não sobrar fresta entre os quadrados.
                        drawRect(Color.Black, Offset(x * modulo, y * modulo), Size(modulo + 0.5f, modulo + 0.5f))
                    }
                }
            }
        }
    }
}

/** Sem margem do zxing: a margem vem do padding branco da caixa. */
private fun gerarMatriz(texto: String): BitMatrix = QRCodeWriter().encode(
    texto,
    BarcodeFormat.QR_CODE,
    0,
    0,
    mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M),
)
