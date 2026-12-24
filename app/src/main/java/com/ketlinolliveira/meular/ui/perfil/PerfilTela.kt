package com.ketlinolliveira.meular.ui.perfil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.Uf
import com.ketlinolliveira.meular.ui.componentes.dinheiroCurto
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.CampoTexto
import com.ketlinolliveira.meular.ui.questionario.DialogoUf
import com.ketlinolliveira.meular.ui.questionario.FORMATO_DATA
import com.ketlinolliveira.meular.ui.questionario.rotulo
import com.ketlinolliveira.meular.ui.questionario.titulo
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao
import com.ketlinolliveira.meular.ui.tema.Medidas

/**
 * onEditar abre a edição de uma parte das respostas (ou o refazer do plano).
 * onAbrirCatalogo chega null na versão release, e o botão não aparece.
 */
@Composable
fun PerfilTela(
    onEditar: (SecaoEdicao) -> Unit,
    onAbrirCatalogo: (() -> Unit)?,
    onAbrirJuntos: () -> Unit,
    viewModel: PerfilViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var escolhendoUf by rememberSaveable { mutableStateOf(false) }
    var recebendoConvite by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Medidas.EspacoTela),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.perfil_titulo),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )

        when (val atual = estado) {
            EstadoPerfil.Carregando -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Cores.Acao)
            }
            EstadoPerfil.Erro -> Text(stringResource(R.string.casa_erro_texto), color = Cores.TextoSecundario)
            is EstadoPerfil.Pronto -> {
                Cartao(modifier = Modifier.fillMaxWidth()) {
                    val nome = atual.usuario.nome
                    Text(
                        nome ?: stringResource(R.string.perfil_nome_pendente),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (nome == null) Cores.TextoSecundario else Cores.Texto,
                    )
                    Text(atual.usuario.email, style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSecundario)
                }

                Surface(shape = FormatoCartao, color = Cores.Cartao, contentColor = Cores.Texto, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        val outro = atual.nomeOutro
                        LinhaResposta(
                            rotulo = stringResource(R.string.perfil_juntos),
                            valor = when {
                                outro == null -> stringResource(R.string.perfil_juntos_valor_sozinho)
                                else -> stringResource(
                                    R.string.perfil_juntos_valor_dois,
                                    outro.ifEmpty { stringResource(R.string.juntos_sem_nome) },
                                )
                            },
                            onClick = onAbrirJuntos,
                        )
                        Divisor()
                        LinhaResposta(
                            rotulo = stringResource(R.string.perfil_recebi),
                            valor = stringResource(R.string.perfil_recebi_dica),
                            onClick = { recebendoConvite = true },
                        )
                    }
                }

                Text(
                    stringResource(R.string.perfil_sua_casa),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
                RespostasDaCasa(
                    casa = atual.casa,
                    precosVariamPorEstado = atual.precosVariamPorEstado,
                    onEditar = onEditar,
                    onEscolherUf = { escolhendoUf = true },
                )

                BotaoPrincipal(
                    texto = stringResource(R.string.perfil_refazer),
                    onClick = { onEditar(SecaoEdicao.REFAZER) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(R.string.perfil_refazer_dica),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Cores.TextoSecundario,
                )

                if (recebendoConvite) {
                    DialogoRecebiConvite(
                        onContinuar = { texto -> viewModel.receberConvite(texto).also { if (it) recebendoConvite = false } },
                        onCancelar = { recebendoConvite = false },
                    )
                }
                if (escolhendoUf) {
                    DialogoUf(
                        uf = Uf.entries.firstOrNull { it.name == atual.casa.uf },
                        onEscolher = { viewModel.mudarUf(it); escolhendoUf = false },
                        onFechar = { escolhendoUf = false },
                        aviso = if (atual.precosVariamPorEstado) null else stringResource(R.string.perfil_uf_sem_variacao),
                    )
                }
            }
        }

        if (onAbrirCatalogo != null) {
            BotaoSecundario(
                texto = stringResource(R.string.catalogo_abrir),
                onClick = onAbrirCatalogo,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        BotaoSecundario(
            texto = stringResource(R.string.perfil_sair),
            onClick = viewModel::sair,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Uma linha por resposta, com o valor atual. Tocar abre o passo do questionário que a edita. */
@Composable
private fun RespostasDaCasa(
    casa: Casa,
    precosVariamPorEstado: Boolean,
    onEditar: (SecaoEdicao) -> Unit,
    onEscolherUf: () -> Unit,
) {
    val naoInformado = stringResource(R.string.perfil_nao_informado)
    val uf = Uf.entries.firstOrNull { it.name == casa.uf }
    val imovel = casa.imovel
    Surface(shape = FormatoCartao, color = Cores.Cartao, contentColor = Cores.Texto, modifier = Modifier.fillMaxWidth()) {
        Column {
            LinhaResposta(stringResource(R.string.perfil_fase), stringResource(casa.fase.titulo())) { onEditar(SecaoEdicao.FASE) }
            Divisor()
            LinhaResposta(stringResource(R.string.perfil_com_quem), stringResource(casa.comQuem.rotulo())) { onEditar(SecaoEdicao.RITMO) }
            Divisor()
            LinhaResposta(
                rotulo = stringResource(R.string.perfil_uf),
                valor = if (uf != null) stringResource(R.string.imovel_uf_nome, uf.nome, uf.name) else casa.uf,
                dica = if (precosVariamPorEstado) null else stringResource(R.string.perfil_uf_sem_variacao),
                onClick = onEscolherUf,
            )
            Divisor()
            LinhaResposta(
                stringResource(R.string.perfil_data),
                casa.dataMudanca?.format(FORMATO_DATA) ?: naoInformado,
            ) { onEditar(SecaoEdicao.RITMO) }
            Divisor()
            LinhaResposta(
                stringResource(R.string.perfil_guardar_mes),
                casa.guardarPorMesCentavos?.let(::dinheiroCurto) ?: stringResource(R.string.mensal_nao_sei),
            ) { onEditar(SecaoEdicao.RITMO) }
            Divisor()
            LinhaResposta(stringResource(R.string.perfil_ja_guardado), dinheiroCurto(casa.jaGuardadoCentavos)) {
                onEditar(SecaoEdicao.RITMO)
            }
            Divisor()
            LinhaResposta(
                stringResource(R.string.perfil_imovel),
                listOf(
                    stringResource(imovel.pretende.rotulo()),
                    stringResource(imovel.tipo.rotulo()),
                    stringResource(imovel.mobilia.rotulo()),
                ).joinToString(" · "),
            ) { onEditar(SecaoEdicao.IMOVEL) }
            Divisor()
            LinhaResposta(
                stringResource(R.string.perfil_quartos),
                pluralStringResource(R.plurals.perfil_quartos_valor, imovel.quartos, imovel.quartos) + " · " +
                    pluralStringResource(R.plurals.perfil_banheiros_valor, imovel.banheiros, imovel.banheiros),
            ) { onEditar(SecaoEdicao.IMOVEL) }
        }
    }
}

@Composable
private fun LinhaResposta(rotulo: String, valor: String, dica: String? = null, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Cores.Cartao, contentColor = Cores.Texto, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.heightIn(min = Medidas.ToqueMinimo).padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
                Text(valor, style = MaterialTheme.typography.bodyLarge)
                if (dica != null) Text(dica, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario)
            }
            // A seta só enfeita: a linha inteira é o botão.
            Icon(
                painterResource(R.drawable.ic_voltar),
                contentDescription = null,
                tint = Cores.TextoSecundario,
                modifier = Modifier.size(20.dp).rotate(180f),
            )
        }
    }
}

@Composable
private fun Divisor() = HorizontalDivider(color = Cores.Contorno.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 20.dp))

/** Digita o código ou cola o link. onContinuar devolve false quando o texto não tem um código. */
@Composable
private fun DialogoRecebiConvite(onContinuar: (String) -> Boolean, onCancelar: () -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    var invalido by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.perfil_recebi)) },
        text = {
            CampoTexto(
                rotulo = stringResource(R.string.perfil_recebi_campo),
                valor = texto,
                onMudar = { texto = it; invalido = false },
                modifier = Modifier.fillMaxWidth(),
                erro = if (invalido) stringResource(R.string.perfil_recebi_erro) else null,
                dica = stringResource(R.string.perfil_recebi_dica),
            )
        },
        confirmButton = {
            TextButton(onClick = { invalido = !onContinuar(texto) }, enabled = texto.isNotBlank()) {
                Text(stringResource(R.string.perfil_recebi_continuar))
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}
