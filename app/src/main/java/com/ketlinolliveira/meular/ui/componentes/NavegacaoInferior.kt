package com.ketlinolliveira.meular.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoPilula

/** Barra inferior flutuante: pílula escura descolada das bordas, acima da barra do sistema. */
@Composable
fun NavegacaoInferiorFlutuante(
    modifier: Modifier = Modifier,
    itens: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .fillMaxWidth(),
        shape = FormatoPilula,
        color = Cores.Cartao,
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .padding(6.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = itens,
        )
    }
}

@Composable
fun RowScope.ItemNavegacao(
    rotulo: String,
    @DrawableRes icone: Int,
    selecionado: Boolean,
    onClick: () -> Unit,
) {
    // A pílula laranja muda de aba com uma transição curta de cor.
    val corConteudo by animateColorAsState(
        if (selecionado) Cores.TextoSobreAcao else Cores.TextoSecundario,
        tween(Movimento.CURTO),
        label = "corConteudo",
    )
    val corFundo by animateColorAsState(if (selecionado) Cores.Acao else Cores.Cartao, tween(Movimento.CURTO), label = "corFundo")
    Column(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 56.dp)
            .clip(FormatoPilula)
            .background(corFundo)
            .selectable(selected = selecionado, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(icone), contentDescription = null, tint = corConteudo, modifier = Modifier.size(24.dp))
        // Quatro abas em tela estreita com letra grande: o nome encolhe um pouco em vez de quebrar.
        val estilo = MaterialTheme.typography.labelMedium
        BasicText(
            text = rotulo,
            color = { corConteudo },
            style = estilo.copy(textAlign = TextAlign.Center),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = estilo.fontSize),
        )
    }
}
