package com.ketlinolliveira.meular.ui.cofrinho

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.Cofrinho
import com.ketlinolliveira.meular.dominio.Guardado
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.CampoDinheiro
import com.ketlinolliveira.meular.ui.componentes.dinheiroCurto
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas
import java.time.ZoneId

/** Atalhos que somam ao valor do campo, em reais. */
private val ATALHOS_REAIS = listOf(50, 100, 200, 500)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Folha(onFechar: () -> Unit, conteudo: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onFechar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Cores.Cartao,
        contentColor = Cores.Texto,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Medidas.EspacoTela)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { conteudo() }
    }
}

/** "Quanto você guardou?": campo grande, atalhos que somam e o botão que registra uma vez só. */
@Composable
internal fun FolhaGuardar(onConfirmar: (Long) -> Unit, onFechar: () -> Unit) {
    var valor by rememberSaveable { mutableStateOf<Long?>(null) }
    // Um toque duplo não registra duas vezes: depois do primeiro, o botão desliga.
    var enviado by rememberSaveable { mutableStateOf(false) }
    val foco = LocalFocusManager.current
    val acimaDoLimite = (valor ?: 0) > Guardado.MAXIMO_CENTAVOS
    Folha(onFechar) {
        Text(stringResource(R.string.cofrinho_guardar_titulo), style = MaterialTheme.typography.titleLarge)
        CampoDinheiro(
            rotulo = stringResource(R.string.cofrinho_valor_campo),
            valorCentavos = valor,
            onMudar = { valor = it },
            modifier = Modifier.fillMaxWidth(),
            dica = if (acimaDoLimite) stringResource(R.string.cofrinho_limite) else null,
            estiloTexto = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ATALHOS_REAIS.forEach { reais ->
                val descricao = stringResource(R.string.cofrinho_atalho_descricao, dinheiroCurto(reais * 100L))
                Surface(
                    onClick = {
                        // Tira o foco antes, para o campo mostrar o valor novo.
                        foco.clearFocus()
                        valor = (valor ?: 0) + reais * 100L
                    },
                    shape = FormatoPilula,
                    color = Cores.Contorno,
                    modifier = Modifier.weight(1f).heightIn(min = Medidas.ToqueMinimo).semantics { contentDescription = descricao },
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(
                            stringResource(R.string.cofrinho_atalho, reais),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 13.dp),
                        )
                    }
                }
            }
        }
        BotaoPrincipal(
            stringResource(R.string.cofrinho_colocar),
            onClick = {
                val v = valor
                if (!enviado && Cofrinho.valorValido(v) && v != null) {
                    enviado = true
                    onConfirmar(v)
                }
            },
            habilitado = !enviado && Cofrinho.valorValido(valor),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Meta do cofrinho: uma só para a casa. */
@Composable
internal fun FolhaMeta(metaAtual: Long?, onSalvar: (Long?) -> Unit, onFechar: () -> Unit) {
    var valor by rememberSaveable { mutableStateOf(metaAtual) }
    Folha(onFechar) {
        Text(stringResource(R.string.cofrinho_meta_titulo), style = MaterialTheme.typography.titleLarge)
        CampoDinheiro(
            rotulo = stringResource(R.string.cofrinho_meta_campo),
            valorCentavos = valor,
            onMudar = { valor = it },
            modifier = Modifier.fillMaxWidth(),
            dica = null,
            estiloTexto = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
        )
        BotaoPrincipal(
            stringResource(R.string.cofrinho_meta_salvar),
            onClick = { onSalvar(valor) },
            habilitado = (valor ?: 0) > 0,
            modifier = Modifier.fillMaxWidth(),
        )
        if (metaAtual != null) {
            BotaoSecundario(stringResource(R.string.cofrinho_meta_tirar), onClick = { onSalvar(null) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Lista completa dos valores, do mais novo para o mais antigo. */
@Composable
internal fun FolhaTodos(tela: TelaCofrinho, nomeOutra: String, fuso: ZoneId, onTocar: (ValorRegistrado) -> Unit, onFechar: () -> Unit) {
    Folha(onFechar) {
        Text(stringResource(R.string.cofrinho_todos), style = MaterialTheme.typography.titleLarge)
        CartaoValores(
            titulo = null,
            valores = tela.valores,
            conjunto = tela.conjunto,
            meuNome = tela.meuNome,
            nomeOutra = nomeOutra,
            fuso = fuso,
            onTocar = onTocar,
            onVerTodos = null,
        )
    }
}
