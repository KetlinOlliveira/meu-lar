package com.ketlinolliveira.meular.ui.cofrinho

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.Rendimento
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.diaEMes
import com.ketlinolliveira.meular.ui.componentes.dinheiroCurto
import com.ketlinolliveira.meular.ui.componentes.porcentagemComVirgula
import com.ketlinolliveira.meular.ui.tema.Cores

/** Quanto o saldo renderia pela Selic. Sempre com a taxa e o dia dela, e sempre como estimativa. */
@Composable
internal fun CartaoRendimento(estado: EstadoRendimento, onTentarDeNovo: () -> Unit) {
    if (estado == EstadoRendimento.SemSaldo) return
    var explicando by rememberSaveable { mutableStateOf(false) }
    // Menos espaço em cima e à direita: a área de toque do ícone, de 48 dp, já afasta o título.
    Cartao(Modifier.fillMaxWidth(), espacoInterno = PaddingValues(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 16.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.cofrinho_rendimento),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                IconButton(onClick = { explicando = true }) {
                    Icon(
                        painterResource(R.drawable.ic_info),
                        contentDescription = stringResource(R.string.cofrinho_rendimento_o_que),
                        tint = Cores.TextoSecundario,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (estado) {
                    is EstadoRendimento.Pronto -> Valores(estado.rendimento)
                    EstadoRendimento.SemTaxa -> {
                        TextoSecundario(stringResource(R.string.cofrinho_rendimento_sem_taxa))
                        TextButton(onClick = onTentarDeNovo) {
                            Text(stringResource(R.string.tentar_de_novo), color = Cores.Acao)
                        }
                    }
                    else -> TextoSecundario(stringResource(R.string.cofrinho_rendimento_buscando))
                }
            }
        }
    }
    if (explicando) {
        Explicacao(
            titulo = stringResource(R.string.cofrinho_rendimento),
            texto = stringResource(R.string.cofrinho_rendimento_explica),
            onFechar = { explicando = false },
        )
    }
}

@Composable
private fun Valores(rendimento: Rendimento) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Valor(stringResource(R.string.cofrinho_rendimento_mes), rendimento.emUmMesCentavos, Modifier.weight(1f))
        Valor(stringResource(R.string.cofrinho_rendimento_ano), rendimento.emDozeMesesCentavos, Modifier.weight(1f))
    }
    TextoSecundario(
        stringResource(
            R.string.cofrinho_rendimento_taxa,
            porcentagemComVirgula(rendimento.taxa.porcentagemAoAno),
            diaEMes(rendimento.taxa.data),
        ),
    )
}

@Composable
private fun Valor(rotulo: String, centavos: Long, modifier: Modifier) {
    val quanto = stringResource(R.string.cofrinho_mais, dinheiroCurto(centavos))
    Column(modifier.clearAndSetSemantics { contentDescription = "$rotulo, $quanto" }) {
        Text(rotulo, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario)
        Text(quanto, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Cores.Apoio)
    }
}

@Composable
private fun TextoSecundario(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario)
}
