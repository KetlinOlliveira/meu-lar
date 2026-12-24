package com.ketlinolliveira.meular.ui.lista

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.BuildConfig
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.PoseGato
import com.ketlinolliveira.meular.dominio.Contribuicao
import com.ketlinolliveira.meular.dominio.Dinheiro
import com.ketlinolliveira.meular.ui.casa.Mensagem
import com.ketlinolliveira.meular.ui.componentes.Aviso
import com.ketlinolliveira.meular.ui.componentes.BarraTopo
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas
import kotlinx.coroutines.launch

/** Endereço público da lista. No modo emulador, aponta para o Hosting local. */
@Composable
internal fun linkDaLista(slug: String): String {
    val base = if (BuildConfig.USAR_EMULADOR) "http://10.0.2.2:5000" else "https://${stringResource(R.string.project_id)}.web.app"
    return "$base/l/$slug"
}

@Composable
fun ListaTela(
    onVoltar: () -> Unit,
    onEditar: () -> Unit,
    viewModel: ListaViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val textoFalha = stringResource(R.string.lista_falha_gravacao)
    LaunchedEffect(Unit) {
        viewModel.falhas.collect { avisos.showSnackbar(textoFalha) }
    }

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(Modifier.fillMaxSize()) {
            BarraTopo(stringResource(R.string.lista_titulo_tela), onVoltar)
            when (val atual = estado) {
                EstadoLista.Carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Cores.Acao)
                }
                EstadoLista.Erro -> Mensagem(
                    titulo = stringResource(R.string.lista_erro_titulo),
                    texto = stringResource(R.string.lista_erro_texto),
                    acao = stringResource(R.string.tentar_de_novo),
                    onAcao = viewModel::tentarDeNovo,
                    pose = PoseGato.ERRO,
                )
                EstadoLista.SemLista -> Mensagem(
                    titulo = stringResource(R.string.lista_cha_titulo),
                    texto = stringResource(R.string.lista_cha_texto),
                    acao = stringResource(R.string.lista_criar),
                    onAcao = onEditar,
                )
                is EstadoLista.Pronta -> ConteudoLista(atual.tela, viewModel, onEditar)
            }
        }
        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
private fun ConteudoLista(tela: TelaLista, viewModel: ListaViewModel, onEditar: () -> Unit) {
    var cancelar by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmar by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Medidas.EspacoTela, end = Medidas.EspacoTela, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "topo") { CartaoLink(tela, viewModel, onEditar) }
        if (tela.lista.pix == null) {
            item(key = "sem_pix") { Aviso(stringResource(R.string.lista_sem_pix), erro = false) }
        }

        item(key = "titulo_reservas") { TituloSecao(stringResource(R.string.lista_reservas, tela.reservas.size)) }
        if (tela.reservas.isEmpty()) {
            item(key = "reservas_vazio") { TextoVazio(stringResource(R.string.lista_reservas_vazio)) }
        }
        items(tela.reservas, key = { "r_" + it.item.id }) { r ->
            CartaoReserva(r, onRecebemos = { viewModel.recebemos(r.item.id) }, onCancelar = { cancelar = r.item.id })
        }

        item(key = "titulo_contribuicoes") {
            TituloSecao(stringResource(R.string.lista_contribuicoes, tela.informadas.size + tela.confirmadas.size))
        }
        item(key = "aviso_contribuicoes") { TextoVazio(stringResource(R.string.lista_contribuicoes_explica)) }
        items(tela.informadas, key = { "i_" + it.id }) { c ->
            CartaoContribuicao(c, confirmada = false, onConfirmar = { confirmar = c.id })
        }
        items(tela.confirmadas, key = { "c_" + it.id }) { c ->
            CartaoContribuicao(c, confirmada = true, onConfirmar = {})
        }
        if (tela.confirmadas.isNotEmpty()) {
            item(key = "total_confirmado") {
                Text(
                    stringResource(R.string.lista_total_confirmado, Dinheiro.formatar(tela.totalConfirmadoCentavos)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Cores.Apoio,
                )
            }
        }

        item(key = "titulo_itens") {
            TituloSecao(pluralStringResource(R.plurals.lista_itens, tela.itens.size, tela.itens.size, tela.disponiveis))
        }
        items(tela.itens, key = { "it_" + it.id }) { item ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = Medidas.ToqueMinimo),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(item.nome, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(
                    stringResource(if (item.reservado) R.string.lista_item_reservado else R.string.lista_item_disponivel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (item.reservado) Cores.Acao else Cores.TextoSecundario,
                )
            }
        }
    }

    val reservaCancelar = tela.reservas.firstOrNull { it.item.id == cancelar }
    if (reservaCancelar != null) {
        AlertDialog(
            onDismissRequest = { cancelar = null },
            title = { Text(stringResource(R.string.lista_cancelar_titulo, reservaCancelar.item.nome)) },
            text = { Text(stringResource(R.string.lista_cancelar_texto, reservaCancelar.reserva.nome)) },
            confirmButton = {
                TextButton(onClick = { viewModel.cancelarReserva(reservaCancelar.item.id); cancelar = null }) {
                    Text(stringResource(R.string.lista_cancelar_reserva))
                }
            },
            dismissButton = { TextButton(onClick = { cancelar = null }) { Text(stringResource(R.string.voltar)) } },
            containerColor = Cores.Cartao,
        )
    }

    val contribuicao = tela.informadas.firstOrNull { it.id == confirmar }
    if (contribuicao != null) {
        DialogoConfirmarContribuicao(
            contribuicao = contribuicao,
            jaGuardadoCentavos = tela.jaGuardadoCentavos,
            onConfirmar = { somar -> viewModel.confirmar(contribuicao.id, somar); confirmar = null },
            onCancelar = { confirmar = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CartaoLink(tela: TelaLista, viewModel: ListaViewModel, onEditar: () -> Unit) {
    val contexto = LocalContext.current
    val areaTransferencia = LocalClipboard.current
    val escopo = rememberCoroutineScope()
    val link = linkDaLista(tela.lista.slug)
    val textoCompartilhar = stringResource(R.string.lista_compartilhar_texto, tela.lista.titulo, link)
    val tituloEscolha = stringResource(R.string.lista_compartilhar)

    Cartao(Modifier.fillMaxWidth()) {
        Text(tela.lista.titulo, style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(if (tela.lista.ativa) R.string.lista_aberta else R.string.lista_pausada),
            style = MaterialTheme.typography.bodyMedium,
            color = if (tela.lista.ativa) Cores.Apoio else Cores.Importante,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(link, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario, modifier = Modifier.padding(vertical = 12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BotaoPrincipal(
                stringResource(R.string.lista_compartilhar),
                onClick = {
                    val envio = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, textoCompartilhar)
                    contexto.startActivity(Intent.createChooser(envio, tituloEscolha))
                },
            )
            BotaoSecundario(
                stringResource(R.string.lista_copiar),
                onClick = {
                    escopo.launch { areaTransferencia.setClipEntry(ClipEntry(ClipData.newPlainText(tela.lista.titulo, link))) }
                },
            )
            BotaoSecundario(
                stringResource(if (tela.lista.ativa) R.string.lista_pausar else R.string.lista_reabrir),
                onClick = { if (tela.lista.ativa) viewModel.pausar() else viewModel.reabrir() },
            )
            BotaoSecundario(stringResource(R.string.lista_editar), onClick = onEditar)
        }
        if (!tela.lista.ativa) {
            Text(
                stringResource(R.string.lista_pausada_explica),
                style = MaterialTheme.typography.bodyMedium,
                color = Cores.TextoSecundario,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun CartaoReserva(r: ReservaNaTela, onRecebemos: () -> Unit, onCancelar: () -> Unit) {
    Cartao(Modifier.fillMaxWidth()) {
        Text(r.item.nome, style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.lista_reservado_por, r.reserva.nome),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 4.dp),
        )
        r.reserva.mensagem?.let { Recado(it) }
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (r.recebido) {
                Selo(stringResource(R.string.lista_recebido))
            } else {
                BotaoPrincipal(stringResource(R.string.lista_recebemos), onClick = onRecebemos)
                TextButton(onClick = onCancelar, modifier = Modifier.heightIn(min = Medidas.ToqueMinimo)) {
                    Text(stringResource(R.string.lista_cancelar_reserva), color = Cores.TextoSecundario)
                }
            }
        }
    }
}

@Composable
private fun CartaoContribuicao(c: Contribuicao, confirmada: Boolean, onConfirmar: () -> Unit) {
    Cartao(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(c.nome, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(Dinheiro.formatar(c.valorCentavos), style = MaterialTheme.typography.titleMedium, color = Cores.Acao)
        }
        c.mensagem?.let { Recado(it) }
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (confirmada) {
                Selo(stringResource(R.string.lista_confirmada))
            } else {
                Text(
                    stringResource(R.string.lista_informada),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Cores.Importante,
                    modifier = Modifier.weight(1f),
                )
                BotaoPrincipal(stringResource(R.string.confirmar), onClick = onConfirmar)
            }
        }
    }
}

/** Recado de quem visitou. É texto da pessoa: aparece entre aspas, como texto puro. */
@Composable
private fun Recado(texto: String) {
    Text(
        "“$texto”",
        style = MaterialTheme.typography.bodyMedium,
        color = Cores.TextoSecundario,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun Selo(texto: String) {
    Row(
        Modifier
            .heightIn(min = Medidas.ToqueMinimo)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Cores.Apoio, modifier = Modifier.size(20.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge, color = Cores.Apoio)
    }
}

@Composable
private fun TituloSecao(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 12.dp).semantics { heading() },
    )
}

@Composable
private fun TextoVazio(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
}

/** Confirmar só depois de conferir o extrato. Oferece somar ao guardado, marcado por padrão. */
@Composable
private fun DialogoConfirmarContribuicao(
    contribuicao: Contribuicao,
    jaGuardadoCentavos: Long,
    onConfirmar: (somar: Boolean) -> Unit,
    onCancelar: () -> Unit,
) {
    var somar by rememberSaveable { mutableStateOf(true) }
    val valor = Dinheiro.formatar(contribuicao.valorCentavos)
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.lista_confirmar_titulo, valor, contribuicao.nome)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.lista_confirmar_texto))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Medidas.ToqueMinimo)
                        .toggleable(value = somar, role = Role.Checkbox, onValueChange = { somar = it }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // A linha inteira é o toque; a caixa só mostra o estado.
                    Checkbox(
                        checked = somar,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(checkedColor = Cores.Acao, checkmarkColor = Cores.TextoSobreAcao),
                    )
                    Text(stringResource(R.string.lista_confirmar_somar, valor, Dinheiro.formatar(jaGuardadoCentavos)))
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirmar(somar) }) { Text(stringResource(R.string.confirmar)) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.voltar)) } },
        containerColor = Cores.Cartao,
    )
}
