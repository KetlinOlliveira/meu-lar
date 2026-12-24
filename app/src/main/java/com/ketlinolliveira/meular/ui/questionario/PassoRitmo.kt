package com.ketlinolliveira.meular.ui.questionario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.ComQuem
import com.ketlinolliveira.meular.dominio.Dinheiro
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.CampoDinheiro
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.PilulaSelecionavel
import com.ketlinolliveira.meular.ui.componentes.SeletorSegmentado
import com.ketlinolliveira.meular.ui.tema.Cores
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Passo 2: com quem, data da mudança e quanto guardar. */
@Composable
fun PassoRitmo(
    comQuem: ComQuem?,
    onComQuem: (ComQuem) -> Unit,
    dataMudanca: LocalDate?,
    onDataMudanca: (LocalDate?) -> Unit,
    opcaoMensal: OpcaoMensal?,
    onOpcaoMensal: (OpcaoMensal) -> Unit,
    outroValorCentavos: Long?,
    onOutroValor: (Long?) -> Unit,
    jaGuardadoCentavos: Long?,
    onJaGuardado: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    /** Só na edição pelo Perfil: lembra que o Cofrinho é o lugar de registrar o que guardou. */
    lembrarCofrinho: Boolean = false,
) {
    ConteudoPasso(titulo = stringResource(R.string.ritmo_titulo), modifier = modifier) {
        RotuloGrupo(stringResource(R.string.ritmo_com_quem))
        SeletorSegmentado(
            opcoes = ComQuem.entries,
            selecionada = comQuem,
            rotulo = { stringResource(it.rotulo()) },
            onSelecionar = onComQuem,
            modifier = Modifier.fillMaxWidth(),
        )

        RotuloGrupo(stringResource(R.string.ritmo_data))
        CampoData(dataMudanca, onDataMudanca)

        RotuloGrupo(stringResource(R.string.ritmo_guardar))
        AtalhosMensais(opcaoMensal, onOpcaoMensal)
        if (opcaoMensal == OpcaoMensal.OUTRO) {
            CampoDinheiro(
                rotulo = stringResource(R.string.mensal_outro_campo),
                valorCentavos = outroValorCentavos,
                onMudar = onOutroValor,
                modifier = Modifier.fillMaxWidth(),
                dica = null,
            )
        }

        CampoDinheiro(
            rotulo = stringResource(R.string.ritmo_ja_guardou),
            valorCentavos = jaGuardadoCentavos,
            onMudar = onJaGuardado,
            modifier = Modifier.fillMaxWidth(),
            dica = stringResource(R.string.ritmo_ja_guardou_dica) +
                if (lembrarCofrinho) " " + stringResource(R.string.ritmo_ja_guardou_cofrinho) else "",
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AtalhosMensais(opcao: OpcaoMensal?, onOpcao: (OpcaoMensal) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OpcaoMensal.entries.forEach { atalho ->
            val texto = when (atalho) {
                OpcaoMensal.OUTRO -> stringResource(R.string.mensal_outro)
                OpcaoMensal.NAO_SEI -> stringResource(R.string.mensal_nao_sei)
                else -> valorRedondo(atalho.centavos ?: 0)
            }
            PilulaSelecionavel(texto = texto, selecionada = atalho == opcao, onClick = { onOpcao(atalho) })
        }
    }
}

/** "R$ 400" em vez de "R$ 400,00", para os atalhos. */
private fun valorRedondo(centavos: Long): String = Dinheiro.formatar(centavos).removeSuffix(",00")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampoData(data: LocalDate?, onData: (LocalDate?) -> Unit) {
    var aberto by rememberSaveable { mutableStateOf(false) }

    Cartao(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = data?.format(FORMATO_DATA) ?: stringResource(R.string.ritmo_data_opcional),
                style = MaterialTheme.typography.titleMedium,
                color = if (data == null) Cores.TextoSecundario else Cores.Texto,
            )
            FlowRowBotoes {
                BotaoSecundario(
                    texto = stringResource(if (data == null) R.string.ritmo_data_escolher else R.string.ritmo_data_trocar),
                    onClick = { aberto = true },
                )
                if (data != null) {
                    TextButton(onClick = { onData(null) }) { Text(stringResource(R.string.ritmo_data_tirar)) }
                }
            }
        }
    }

    if (aberto) {
        // O DatePicker trabalha com milissegundos à meia-noite em UTC.
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = data?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { aberto = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { onData(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    aberto = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { aberto = false }) { Text(stringResource(R.string.cancelar)) }
            },
        ) {
            DatePicker(state = estado)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowBotoes(conteudo: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { conteudo() }
}

internal val FORMATO_DATA: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

internal fun ComQuem.rotulo(): Int = when (this) {
    ComQuem.SOZINHO -> R.string.com_quem_sozinho
    ComQuem.PARCEIRO -> R.string.com_quem_parceiro
    ComQuem.AMIGOS -> R.string.com_quem_amigos
}
