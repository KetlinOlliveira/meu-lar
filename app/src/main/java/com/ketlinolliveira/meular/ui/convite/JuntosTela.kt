package com.ketlinolliveira.meular.ui.convite

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.Convite
import com.ketlinolliveira.meular.dominio.podeRemover
import com.ketlinolliveira.meular.dominio.podeSair
import com.ketlinolliveira.meular.dominio.temLugar
import com.ketlinolliveira.meular.ui.casa.DialogoConfirmar
import com.ketlinolliveira.meular.ui.componentes.Aviso
import com.ketlinolliveira.meular.ui.componentes.BarraTopo
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORMATO_VALIDADE: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d 'de' MMMM 'às' HH:mm", Locale.forLanguageTag("pt-BR"))

private enum class Confirmacao { CANCELAR, SAIR, REMOVER }

/** "Planejem a casa juntos": convite, quem divide a casa, sair e remover. */
@Composable
fun JuntosTela(onVoltar: () -> Unit, viewModel: JuntosViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val acao by viewModel.acao.collectAsStateWithLifecycle()
    var confirmando by rememberSaveable { mutableStateOf<Confirmacao?>(null) }

    Column(Modifier.fillMaxSize()) {
        BarraTopo(stringResource(R.string.juntos_titulo), onVoltar = onVoltar)
        when (val atual = estado) {
            EstadoJuntos.Carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Cores.Acao)
            }
            EstadoJuntos.Erro -> Text(
                stringResource(R.string.casa_erro_texto),
                color = Cores.TextoSecundario,
                modifier = Modifier.padding(Medidas.EspacoTela),
            )
            is EstadoJuntos.Pronto -> Conteudo(
                pronto = atual,
                acao = acao,
                onCriar = viewModel::criarConvite,
                onConfirmar = { confirmando = it },
            )
        }
    }

    val pronto = estado as? EstadoJuntos.Pronto
    val nomeOutro = pronto?.nomeOutro ?: stringResource(R.string.juntos_sem_nome)
    when (confirmando) {
        null -> Unit
        Confirmacao.CANCELAR -> DialogoConfirmar(
            titulo = stringResource(R.string.juntos_cancelar_titulo),
            texto = stringResource(R.string.juntos_cancelar_texto),
            acao = stringResource(R.string.juntos_cancelar),
            onConfirmar = { confirmando = null; viewModel.cancelarConvite() },
            onCancelar = { confirmando = null },
        )
        Confirmacao.SAIR -> DialogoConfirmar(
            titulo = stringResource(R.string.juntos_sair_titulo),
            texto = stringResource(
                if (pronto?.casa?.donoId == pronto?.uid) R.string.juntos_sair_texto_dona else R.string.juntos_sair_texto,
            ),
            acao = stringResource(R.string.juntos_sair),
            onConfirmar = { confirmando = null; viewModel.sair() },
            onCancelar = { confirmando = null },
        )
        Confirmacao.REMOVER -> DialogoConfirmar(
            titulo = stringResource(R.string.juntos_remover_titulo, nomeOutro),
            texto = stringResource(R.string.juntos_remover_texto),
            acao = stringResource(R.string.juntos_remover),
            onConfirmar = { confirmando = null; viewModel.remover() },
            onCancelar = { confirmando = null },
        )
    }
}

@Composable
private fun Conteudo(
    pronto: EstadoJuntos.Pronto,
    acao: AcaoJuntos,
    onCriar: () -> Unit,
    onConfirmar: (Confirmacao) -> Unit,
) {
    val casa = pronto.casa
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Medidas.EspacoTela)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.juntos_texto), style = MaterialTheme.typography.bodyLarge)

        Text(
            stringResource(R.string.juntos_quem),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Cartao(modifier = Modifier.fillMaxWidth()) {
            LinhaPessoa(nome = stringResource(R.string.juntos_voce), criou = casa.donoId == pronto.uid)
            casa.membros.filter { it != pronto.uid }.forEach { outro ->
                HorizontalDivider(color = Cores.Contorno.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
                val nome = pronto.nomeOutro ?: stringResource(R.string.juntos_sem_nome)
                LinhaPessoa(
                    nome = nome,
                    criou = casa.donoId == outro,
                    onRemover = if (casa.podeRemover(pronto.uid)) {
                        { onConfirmar(Confirmacao.REMOVER) }
                    } else {
                        null
                    },
                    habilitado = !acao.ocupado,
                )
            }
        }

        acao.erro?.let { erro ->
            Aviso(stringResource(erro), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }

        if (casa.temLugar) {
            val convite = pronto.convite
            val link = pronto.link
            if (convite != null && link != null) {
                CartaoConvite(convite, link, ocupado = acao.ocupado, onCancelar = { onConfirmar(Confirmacao.CANCELAR) })
            } else {
                BotaoPrincipal(
                    texto = stringResource(if (acao.ocupado) R.string.juntos_criando else R.string.juntos_criar),
                    onClick = onCriar,
                    habilitado = !acao.ocupado,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Text(stringResource(R.string.juntos_cheia), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
        }

        if (casa.podeSair(pronto.uid)) {
            BotaoSecundario(
                texto = stringResource(R.string.juntos_sair),
                onClick = { onConfirmar(Confirmacao.SAIR) },
                habilitado = !acao.ocupado,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LinhaPessoa(nome: String, criou: Boolean, onRemover: (() -> Unit)? = null, habilitado: Boolean = true) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.ToqueMinimo),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(nome, style = MaterialTheme.typography.titleMedium)
            if (criou) Text(stringResource(R.string.juntos_criou), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
        }
        if (onRemover != null) {
            val descricao = stringResource(R.string.juntos_remover_descricao, nome)
            TextButton(
                onClick = onRemover,
                enabled = habilitado,
                modifier = Modifier.heightIn(min = Medidas.ToqueMinimo).semantics { contentDescription = descricao },
            ) {
                Text(stringResource(R.string.juntos_remover), color = Cores.Essencial)
            }
        }
    }
}

@Composable
private fun CartaoConvite(convite: Convite, link: String, ocupado: Boolean, onCancelar: () -> Unit) {
    val contexto = LocalContext.current
    val codigoLegivel = convite.codigo.chunked(4).joinToString(" ")
    val copiado = stringResource(R.string.juntos_copiado)
    val mensagem = stringResource(R.string.juntos_mensagem, link, codigoLegivel)
    val tituloCompartilhar = stringResource(R.string.juntos_compartilhar)

    Cartao(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.juntos_convite),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            QrCode(texto = link, descricao = stringResource(R.string.juntos_qr_descricao))
            Text(
                stringResource(R.string.juntos_qr_dica),
                style = MaterialTheme.typography.bodyMedium,
                color = Cores.TextoSecundario,
                textAlign = TextAlign.Center,
            )
            SelectionContainer {
                Text(link, style = MaterialTheme.typography.bodyMedium, color = Cores.Apoio, textAlign = TextAlign.Center)
            }
            Text(
                stringResource(R.string.juntos_codigo, codigoLegivel),
                style = MaterialTheme.typography.titleMedium,
                // O leitor de tela soletra o código, letra por letra.
                modifier = Modifier.semantics {
                    contentDescription = convite.codigo.toCharArray().joinToString(" ")
                },
            )
            Text(
                stringResource(
                    R.string.juntos_validade,
                    convite.expiraEm.atZone(ZoneId.systemDefault()).format(FORMATO_VALIDADE),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Cores.TextoSecundario,
            )
            BotaoPrincipal(
                texto = tituloCompartilhar,
                icone = R.drawable.ic_compartilhar,
                onClick = { compartilhar(contexto, mensagem, tituloCompartilhar) },
                modifier = Modifier.fillMaxWidth(),
            )
            BotaoSecundario(
                texto = stringResource(R.string.juntos_copiar),
                icone = R.drawable.ic_copiar,
                onClick = { copiar(contexto, convite.codigo, copiado) },
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                onClick = onCancelar,
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.ToqueMinimo),
            ) {
                Text(stringResource(R.string.juntos_cancelar), color = Cores.Essencial)
            }
        }
    }
}

/** A folha de compartilhar do Android: WhatsApp, e-mail, o que a pessoa tiver. */
private fun compartilhar(contexto: Context, texto: String, titulo: String) {
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    contexto.startActivity(Intent.createChooser(envio, titulo))
}

private fun copiar(contexto: Context, codigo: String, aviso: String) {
    contexto.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(aviso, codigo))
    // Do Android 13 em diante o próprio sistema avisa que copiou.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(contexto, aviso, Toast.LENGTH_SHORT).show()
}
