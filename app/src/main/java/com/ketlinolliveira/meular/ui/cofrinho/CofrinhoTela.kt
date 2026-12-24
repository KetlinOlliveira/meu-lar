package com.ketlinolliveira.meular.ui.cofrinho

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.EstadoAlvo
import com.ketlinolliveira.meular.dominio.LinhaAlvo
import com.ketlinolliveira.meular.dominio.Previsao
import com.ketlinolliveira.meular.dominio.TipoAlvo
import com.ketlinolliveira.meular.ui.casa.DialogoConfirmar
import com.ketlinolliveira.meular.ui.casa.Mensagem
import com.ketlinolliveira.meular.ui.componentes.Avatar
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.GrupoAvatares
import com.ketlinolliveira.meular.ui.componentes.PessoaAvatar
import com.ketlinolliveira.meular.ui.componentes.PoseGato
import com.ketlinolliveira.meular.ui.componentes.diaEMes
import com.ketlinolliveira.meular.ui.componentes.dinheiroCurto
import com.ketlinolliveira.meular.ui.componentes.fracaoAnimada
import com.ketlinolliveira.meular.ui.componentes.mesCurto
import com.ketlinolliveira.meular.ui.componentes.valorAnimado
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas
import com.ketlinolliveira.meular.ui.tema.animacoesDesligadas
import kotlinx.coroutines.launch
import java.time.ZoneId

/** Folha de baixo aberta agora. Fica salva para sobreviver a girar a tela. */
private enum class Folha { GUARDAR, META, TODOS }

private val LADO_ANEL = 232.dp
private val TRACO_ANEL = 14.dp
private val LADO_PORQUINHO = 160.dp

@Composable
fun CofrinhoTela(
    onAbrirJuntos: () -> Unit,
    onInformarGuardar: () -> Unit,
    viewModel: CofrinhoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val textoFalha = stringResource(R.string.casa_falha_gravacao)
    LaunchedEffect(Unit) {
        viewModel.falhas.collect { avisos.showSnackbar(textoFalha) }
    }
    Box(Modifier.fillMaxSize()) {
        when (val atual = estado) {
            EstadoCofrinho.Carregando -> CircularProgressIndicator(color = Cores.Acao, modifier = Modifier.align(Alignment.Center))
            EstadoCofrinho.Erro -> Mensagem(
                titulo = stringResource(R.string.casa_erro_titulo),
                texto = stringResource(R.string.casa_erro_texto),
                acao = stringResource(R.string.tentar_de_novo),
                onAcao = viewModel::tentarDeNovo,
                pose = PoseGato.ERRO,
            )
            is EstadoCofrinho.Pronto -> ConteudoCofrinho(atual.tela, viewModel, avisos, onAbrirJuntos, onInformarGuardar)
        }
        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
private fun ConteudoCofrinho(
    tela: TelaCofrinho,
    viewModel: CofrinhoViewModel,
    avisos: SnackbarHostState,
    onAbrirJuntos: () -> Unit,
    onInformarGuardar: () -> Unit,
) {
    var folha by rememberSaveable { mutableStateOf<Folha?>(null) }
    var apagando by rememberSaveable { mutableStateOf<String?>(null) }
    var pulos by remember { mutableIntStateOf(0) }
    val escopo = rememberCoroutineScope()
    val fuso = remember { ZoneId.systemDefault() }
    val nomeOutra = tela.nomeOutra ?: stringResource(R.string.juntos_sem_nome)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Medidas.EspacoTela)
            .padding(top = 24.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Topo(tela, nomeOutra, onAbrirJuntos)
        Anel(tela, pulos)
        Saldo(tela)
        LinhaMeta(tela) { folha = Folha.META }
        BotaoPrincipal(
            stringResource(R.string.cofrinho_guardar),
            onClick = { folha = Folha.GUARDAR },
            icone = R.drawable.ic_mais,
            modifier = Modifier.fillMaxWidth(),
        )
        if (tela.conjunto) CartaoPessoas(tela, nomeOutra)
        CartaoQuantoFalta(tela, onInformarGuardar)
        CartaoRendimento(tela.rendimento, viewModel::buscarTaxaDeNovo)
        if (tela.semRegistros) {
            Text(
                stringResource(R.string.cofrinho_vazio),
                style = MaterialTheme.typography.bodyLarge,
                color = Cores.TextoSecundario,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        } else {
            GraficoMeses(tela, nomeOutra)
            CartaoValores(
                titulo = stringResource(R.string.cofrinho_ultimos),
                valores = tela.ultimos,
                conjunto = tela.conjunto,
                meuNome = tela.meuNome,
                nomeOutra = nomeOutra,
                fuso = fuso,
                onTocar = { apagando = it.guardado.id },
                onVerTodos = if (tela.valores.size > TelaCofrinho.ULTIMOS) ({ folha = Folha.TODOS }) else null,
            )
        }
    }

    val textoGuardou = stringResource(R.string.cofrinho_guardou, "%s")
    val textoDesfazer = stringResource(R.string.cofrinho_desfazer)
    when (folha) {
        Folha.GUARDAR -> FolhaGuardar(
            onConfirmar = { valor ->
                folha = null
                val novo = viewModel.guardar(valor) ?: return@FolhaGuardar
                pulos++
                escopo.launch {
                    val resultado = avisos.showSnackbar(
                        textoGuardou.replace("%s", dinheiroCurto(valor)),
                        actionLabel = textoDesfazer,
                        duration = SnackbarDuration.Long,
                    )
                    if (resultado == SnackbarResult.ActionPerformed) viewModel.desfazer(novo)
                }
            },
            onFechar = { folha = null },
        )
        Folha.META -> FolhaMeta(
            metaAtual = tela.metaCentavos,
            onSalvar = { viewModel.salvarMeta(it); folha = null },
            onFechar = { folha = null },
        )
        Folha.TODOS -> FolhaTodos(tela, nomeOutra, fuso, onTocar = { apagando = it.guardado.id }, onFechar = { folha = null })
        null -> Unit
    }

    apagando?.let { id ->
        val valor = tela.valores.firstOrNull { it.guardado.id == id }
        when {
            valor == null || !valor.meu -> apagando = null
            tela.podeApagar(valor) -> DialogoConfirmar(
                titulo = stringResource(R.string.cofrinho_apagar_titulo),
                texto = stringResource(R.string.cofrinho_apagar_texto, dinheiroCurto(valor.guardado.valorCentavos)),
                acao = stringResource(R.string.cofrinho_apagar),
                onConfirmar = { viewModel.apagar(id); apagando = null },
                onCancelar = { apagando = null },
            )
            else -> Explicacao(
                titulo = stringResource(R.string.cofrinho_gasto_titulo),
                texto = stringResource(R.string.cofrinho_gasto_texto),
                onFechar = { apagando = null },
            )
        }
    }
}

@Composable
private fun Topo(tela: TelaCofrinho, nomeOutra: String, onAbrirJuntos: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.cofrinho_titulo),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        val pessoas = buildList {
            add(PessoaAvatar(tela.meuNome, Cores.PessoaVoce))
            if (tela.conjunto) add(PessoaAvatar(nomeOutra, Cores.PessoaOutra))
        }
        GrupoAvatares(
            pessoas = pessoas,
            descricao = stringResource(if (tela.conjunto) R.string.inicio_avatares_juntos else R.string.inicio_avatares_convidar),
            onClick = onAbrirJuntos,
        )
    }
}

/** Anel da meta com o porquinho no meio. Sem meta, só o trilho. O porquinho pula ao guardar. */
@Composable
private fun Anel(tela: TelaCofrinho, pulos: Int) {
    val fracao = fracaoAnimada((tela.porcentagemMeta ?: 0) / 100f)
    val semAnimacao = animacoesDesligadas()
    val pulo = remember { Animatable(0f) }
    LaunchedEffect(pulos) {
        if (pulos == 0 || semAnimacao) return@LaunchedEffect
        pulo.animateTo(-18f, tween(140))
        pulo.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(LADO_ANEL), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val traco = TRACO_ANEL.toPx()
                val lado = size.minDimension - traco
                val canto = Offset(traco / 2, traco / 2)
                drawArc(Cores.Cartao, 0f, 360f, false, canto, Size(lado, lado), style = Stroke(traco))
                if (fracao > 0f) {
                    drawArc(Cores.Apoio, -90f, 360f * fracao, false, canto, Size(lado, lado), style = Stroke(traco, cap = StrokeCap.Round))
                }
            }
            Image(
                painterResource(R.drawable.cofrinho_porquinho),
                contentDescription = null,
                modifier = Modifier.size(LADO_PORQUINHO).offset(y = pulo.value.dp),
            )
        }
    }
}

@Composable
private fun Saldo(tela: TelaCofrinho) {
    val final = dinheiroCurto(tela.saldoCentavos)
    Text(
        dinheiroCurto(valorAnimado(tela.saldoCentavos)),
        fontSize = 38.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = final },
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

/** "28% da meta de R$ 10.000" com um lápis; "Definir uma meta"; ou "Meta de R$ 10.000 completa!". */
@Composable
private fun LinhaMeta(tela: TelaCofrinho, onEditar: () -> Unit) {
    val meta = tela.metaCentavos
    val descricao = stringResource(R.string.cofrinho_meta_mudar)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .clip(FormatoPilula)
                .clickable(onClickLabel = descricao, onClick = onEditar)
                .heightIn(min = Medidas.ToqueMinimo)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                meta == null -> Text(stringResource(R.string.cofrinho_meta_definir), color = Cores.Acao, style = MaterialTheme.typography.titleSmall)
                tela.metaCompleta -> Text(
                    stringResource(R.string.cofrinho_meta_completa, dinheiroCurto(meta)),
                    color = Cores.Apoio,
                    style = MaterialTheme.typography.titleSmall,
                )
                else -> {
                    val porcentagem = stringResource(R.string.cofrinho_porcentagem, tela.porcentagemMeta ?: 0)
                    val resto = stringResource(R.string.cofrinho_da_meta, dinheiroCurto(meta))
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = Cores.Apoio, fontWeight = FontWeight.Bold)) { append(porcentagem) }
                            append(" ")
                            append(resto)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Cores.TextoSecundario,
                    )
                }
            }
            Icon(painterResource(R.drawable.ic_editar), contentDescription = null, tint = Cores.TextoSecundario, modifier = Modifier.size(16.dp))
        }
    }
}

/** Só no conjunto: quanto cada pessoa guardou, numa barra dividida nas duas cores. */
@Composable
private fun CartaoPessoas(tela: TelaCofrinho, nomeOutra: String) {
    Cartao(Modifier.fillMaxWidth(), espacoInterno = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Pessoa(PessoaAvatar(tela.meuNome, Cores.PessoaVoce), stringResource(R.string.juntos_voce), tela.meuGuardadoCentavos, Modifier.weight(1f))
                Pessoa(PessoaAvatar(nomeOutra, Cores.PessoaOutra), nomeOutra, tela.guardadoOutraCentavos, Modifier.weight(1f))
            }
            BarraDividida(tela.meuGuardadoCentavos, tela.guardadoOutraCentavos)
            LinhasOutros(tela)
        }
    }
}

@Composable
private fun Pessoa(avatar: PessoaAvatar, nome: String, valor: Long, modifier: Modifier) {
    val falado = "$nome, ${dinheiroCurto(valor)}"
    Row(
        modifier.clearAndSetSemantics { contentDescription = falado },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Avatar(avatar)
        Column {
            Text(nome, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario, maxLines = 1)
            Text(dinheiroCurto(valorAnimado(valor)), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

/** 10 dp, uma cor por pessoa, 2 dp de espaço entre elas. Os dois em zero: só o trilho. */
@Composable
private fun BarraDividida(eu: Long, outra: Long) {
    Row(
        Modifier.fillMaxWidth().height(10.dp).clip(FormatoPilula).background(Cores.Contorno),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (eu > 0) Box(Modifier.weight(eu.toFloat()).fillMaxHeight().background(Cores.PessoaVoce, FormatoPilula))
        if (outra > 0) Box(Modifier.weight(outra.toFloat()).fillMaxHeight().background(Cores.PessoaOutra, FormatoPilula))
    }
}

/** "Outros valores" e "Usado em compras", só quando diferentes de zero, com a explicação num toque. */
@Composable
private fun LinhasOutros(tela: TelaCofrinho) {
    val outros = tela.outrosValoresCentavos
    val usado = tela.usadoEmComprasCentavos
    if (outros == 0L && usado == 0L) return
    var explicando by rememberSaveable { mutableStateOf(false) }
    Column {
        if (outros != 0L) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.cofrinho_outros), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
                IconButton(onClick = { explicando = true }) {
                    Icon(
                        painterResource(R.drawable.ic_info),
                        contentDescription = stringResource(R.string.cofrinho_outros_o_que),
                        tint = Cores.TextoSecundario,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    if (outros < 0) stringResource(R.string.cofrinho_menos, dinheiroCurto(-outros)) else dinheiroCurto(outros),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Cores.TextoSecundario,
                )
            }
        }
        if (usado != 0L) {
            Row(Modifier.heightIn(min = Medidas.ToqueMinimo), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.cofrinho_usado), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.cofrinho_menos, dinheiroCurto(usado)), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
            }
        }
    }
    if (explicando) {
        Explicacao(
            titulo = stringResource(R.string.cofrinho_outros),
            texto = stringResource(R.string.cofrinho_outros_explica),
            onFechar = { explicando = false },
        )
    }
}

/** Meta (se houver), essencial e casa toda. No individual, as linhas de outros valores ficam no pé. */
@Composable
private fun CartaoQuantoFalta(tela: TelaCofrinho, onInformarGuardar: () -> Unit) {
    Cartao(Modifier.fillMaxWidth(), espacoInterno = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.cofrinho_quanto_falta), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            tela.linhas.forEach { LinhaQuantoFalta(it, tela.conjunto, tela.guardarPorMesCentavos != null) }
            if (tela.guardarPorMesCentavos == null) {
                Text(
                    stringResource(R.string.cofrinho_informar_mes),
                    color = Cores.Acao,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier
                        .clip(FormatoPilula)
                        .clickable(onClick = onInformarGuardar)
                        .semantics { role = Role.Button }
                        .heightIn(min = Medidas.ToqueMinimo)
                        .padding(vertical = 14.dp),
                )
            }
            if (!tela.conjunto) LinhasOutros(tela)
        }
    }
}

@Composable
private fun LinhaQuantoFalta(linha: LinhaAlvo, conjunto: Boolean, comMes: Boolean) {
    val nome = stringResource(
        when (linha.tipo) {
            TipoAlvo.META -> if (conjunto) R.string.cofrinho_nossa_meta else R.string.cofrinho_minha_meta
            TipoAlvo.ESSENCIAL -> R.string.cofrinho_essencial
            TipoAlvo.CASA_TODA -> R.string.cofrinho_casa_toda
        },
    )
    val porcentagem = linha.porcentagem
    val esquerda = when (linha.estado) {
        EstadoAlvo.JA_DA -> stringResource(R.string.cofrinho_ja_da)
        EstadoAlvo.COMPLETO -> stringResource(R.string.cofrinho_completo)
        EstadoAlvo.SO_SEM_PRECO -> pluralStringResource(R.plurals.cofrinho_so_sem_preco, linha.alvo.semPreco, linha.alvo.semPreco)
        EstadoAlvo.FALTA -> if (linha.alvo.semPreco > 0) {
            pluralStringResource(R.plurals.cofrinho_faltam_sem_preco, linha.alvo.semPreco, dinheiroCurto(linha.faltamCentavos), linha.alvo.semPreco)
        } else {
            stringResource(R.string.cofrinho_faltam, dinheiroCurto(linha.faltamCentavos))
        }
    }
    val previsao = linha.previsao
    val mes = if (comMes && linha.estado == EstadoAlvo.FALTA && previsao is Previsao.EmMeses) mesCurto(previsao.mes) else null
    val textoPorcentagem = porcentagem?.let { stringResource(R.string.cofrinho_porcentagem, it) }
    val falado = listOfNotNull(nome, textoPorcentagem, esquerda, mes).joinToString(", ")
    Column(Modifier.clearAndSetSemantics { contentDescription = falado }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text(nome, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (textoPorcentagem != null) Text(textoPorcentagem, style = MaterialTheme.typography.titleSmall)
        }
        if (porcentagem != null) {
            val fracao = fracaoAnimada(porcentagem / 100f)
            Box(Modifier.fillMaxWidth().height(8.dp).clip(FormatoPilula).background(Cores.Contorno)) {
                Box(Modifier.fillMaxWidth(fracao).fillMaxHeight().background(Cores.Apoio, FormatoPilula))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val pronto = linha.estado == EstadoAlvo.JA_DA || linha.estado == EstadoAlvo.COMPLETO
            Text(
                esquerda,
                style = MaterialTheme.typography.bodySmall,
                color = if (pronto) Cores.Apoio else Cores.TextoSecundario,
                modifier = Modifier.weight(1f),
            )
            if (mes != null) Text(mes, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario)
        }
    }
}

/** Valores registrados. Só os meus são tocáveis, para apagar. */
@Composable
internal fun CartaoValores(
    titulo: String?,
    valores: List<ValorRegistrado>,
    conjunto: Boolean,
    meuNome: String?,
    nomeOutra: String,
    fuso: ZoneId,
    onTocar: (ValorRegistrado) -> Unit,
    onVerTodos: (() -> Unit)?,
) {
    Cartao(Modifier.fillMaxWidth(), espacoInterno = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (titulo != null) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp).semantics { heading() })
            }
            valores.forEach { LinhaValor(it, conjunto, meuNome, nomeOutra, fuso, onTocar) }
            if (onVerTodos != null) {
                TextButton(onClick = onVerTodos, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.cofrinho_ver_todos), color = Cores.Acao)
                }
            }
        }
    }
}

@Composable
private fun LinhaValor(
    valor: ValorRegistrado,
    conjunto: Boolean,
    meuNome: String?,
    nomeOutra: String,
    fuso: ZoneId,
    onTocar: (ValorRegistrado) -> Unit,
) {
    val data = diaEMes(valor.guardado.criadoEm, fuso)
    val quanto = stringResource(R.string.cofrinho_mais, dinheiroCurto(valor.guardado.valorCentavos))
    val nome = when (valor.quem) {
        Quem.EU -> stringResource(R.string.juntos_voce)
        Quem.OUTRA -> nomeOutra
        Quem.SAIU -> stringResource(R.string.cofrinho_saiu)
    }
    // No individual, o nome só aparece para quem saiu da casa.
    val mostrarNome = conjunto || valor.quem == Quem.SAIU
    val falado = if (mostrarNome) stringResource(R.string.cofrinho_valor_descricao, nome, data, quanto) else "$data, $quanto"
    Row(
        Modifier
            .fillMaxWidth()
            .clip(FormatoPilula)
            .then(if (valor.meu) Modifier.clickable { onTocar(valor) } else Modifier)
            .heightIn(min = 56.dp)
            .clearAndSetSemantics {
                contentDescription = falado
                if (valor.meu) role = Role.Button
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (conjunto) {
            val cor = when (valor.quem) {
                Quem.EU -> Cores.PessoaVoce
                Quem.OUTRA -> Cores.PessoaOutra
                Quem.SAIU -> Cores.Contorno
            }
            val nomeAvatar = when (valor.quem) {
                Quem.EU -> meuNome
                Quem.OUTRA -> nomeOutra
                Quem.SAIU -> null
            }
            Avatar(PessoaAvatar(nomeAvatar, cor))
        }
        Column(Modifier.weight(1f)) {
            if (mostrarNome) {
                Text(nome, style = MaterialTheme.typography.titleSmall)
                Text(data, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario)
            } else {
                Text(data, style = MaterialTheme.typography.titleSmall)
            }
        }
        Text(quanto, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
internal fun Explicacao(titulo: String, texto: String, onFechar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = { TextButton(onClick = onFechar) { Text(stringResource(R.string.juntos_entendi)) } },
        containerColor = Cores.Cartao,
    )
}
