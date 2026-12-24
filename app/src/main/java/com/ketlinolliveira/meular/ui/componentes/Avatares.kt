package com.ketlinolliveira.meular.ui.componentes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.tema.Cores

/** Uma pessoa da casa no avatar. nome null = sem nome cadastrado: aparece o ícone de pessoa. */
data class PessoaAvatar(val nome: String?, val cor: Color)

private val LADO = 40.dp
private val SOBREPOSICAO = 10.dp

/**
 * Círculos com a inicial de cada pessoa da casa, um pouco sobrepostos.
 * Com uma pessoa só, o segundo é um círculo tracejado com "+", que convida a outra.
 * O grupo inteiro é um botão: descricao é o que o leitor de tela diz.
 * textoAoLado aparece depois dos círculos, como o "Convidar" do Início; alfaTexto deixa a palavra surgir aos poucos.
 */
@Composable
fun GrupoAvatares(
    pessoas: List<PessoaAvatar>,
    descricao: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textoAoLado: String? = null,
    alfaTexto: () -> Float = { 1f },
) {
    Surface(
        onClick = onClick,
        modifier = modifier.clearAndSetSemantics {
            contentDescription = descricao
            role = Role.Button
        },
        shape = CircleShape,
        color = Color.Transparent,
    ) {
        // Espaço negativo: cada círculo entra um pouco por baixo do seguinte.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(-SOBREPOSICAO)) {
            pessoas.forEach { Avatar(it) }
            if (pessoas.size < 2) ConviteTracejado(Modifier)
            // Dentro do mesmo botão: tocar na palavra é o mesmo que tocar nos círculos.
            if (textoAoLado != null) {
                Text(
                    textoAoLado,
                    color = Cores.Acao,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .padding(start = SOBREPOSICAO + 8.dp, end = 4.dp)
                        .graphicsLayer { alpha = alfaTexto() },
                )
            }
        }
    }
}

@Composable
fun Avatar(pessoa: PessoaAvatar, modifier: Modifier = Modifier, lado: Dp = LADO) {
    Box(
        modifier
            .size(lado)
            // A borda na cor do fundo separa os dois círculos quando um passa por cima do outro.
            .border(2.dp, Cores.Fundo, CircleShape)
            .background(pessoa.cor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val inicial = pessoa.nome?.trim()?.firstOrNull()?.uppercaseChar()
        if (inicial != null) {
            Text(inicial.toString(), color = Cores.Fundo, fontWeight = FontWeight.Bold, fontSize = (lado.value * 0.42f).sp)
        } else {
            Icon(painterResource(R.drawable.ic_perfil), contentDescription = null, tint = Cores.Fundo, modifier = Modifier.size(lado * 0.55f))
        }
    }
}

@Composable
private fun ConviteTracejado(modifier: Modifier) {
    Box(modifier.size(LADO), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(LADO)) {
            val traco = 1.5.dp.toPx()
            drawCircle(
                color = Cores.Acao,
                radius = size.minDimension / 2 - traco,
                center = Offset(size.width / 2, size.height / 2),
                style = Stroke(width = traco, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
            )
        }
        Icon(painterResource(R.drawable.ic_mais), contentDescription = null, tint = Cores.Acao, modifier = Modifier.size(20.dp))
    }
}
