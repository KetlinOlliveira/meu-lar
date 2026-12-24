package com.ketlinolliveira.meular.ui.tema

import androidx.compose.ui.graphics.Color

/** Paleta do app. Use os nomes daqui, nunca o hexadecimal solto na tela. */
object Cores {
    val Fundo = Color(0xFF15111F)
    val Cartao = Color(0xFF2C3848)
    val Acao = Color(0xFFFCB072)

    /** Ponta clara do degradê do cartão "Ver em 3D". */
    val AcaoClara = Color(0xFFFFD3A8)
    val TextoSobreAcao = Color(0xFF15111F)
    val Apoio = Color(0xFF9FD8C4)
    val Texto = Color(0xFFF4F1EC)
    val TextoSecundario = Color(0xFFA9B4C0)

    val Essencial = Color(0xFFFF8A7A)
    val Importante = Color(0xFFF2D06B)
    val PodeEsperar = Color(0xFF9FD8C4)

    /** Trilho da barra de progresso e bordas discretas. */
    val Contorno = Color(0xFF46536A)

    // Uma cor para cada pessoa da casa, nos avatares e nos gráficos. Escolhidas para se distinguirem com daltonismo.
    val PessoaVoce = Color(0xFF4FB396)
    val PessoaOutra = Color(0xFFD97F33)
}
