package com.ketlinolliveira.meular.ui.inicio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.EstadoPasso
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.PassoDica
import com.ketlinolliveira.meular.dominio.Previsao
import com.ketlinolliveira.meular.dominio.Total
import com.ketlinolliveira.meular.ui.casa.Mensagem
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.GrupoAvatares
import com.ketlinolliveira.meular.ui.componentes.LocalTelaAVista
import com.ketlinolliveira.meular.ui.componentes.ImagemComodo
import com.ketlinolliveira.meular.ui.componentes.ImagemGeral
import com.ketlinolliveira.meular.ui.componentes.ImagemItem
import com.ketlinolliveira.meular.ui.componentes.Mascote
import com.ketlinolliveira.meular.ui.componentes.PessoaAvatar
import com.ketlinolliveira.meular.ui.componentes.PoseGato
import com.ketlinolliveira.meular.ui.componentes.SeletorSegmentado
import com.ketlinolliveira.meular.ui.componentes.aparencia
import com.ketlinolliveira.meular.ui.componentes.dinheiroCurto
import com.ketlinolliveira.meular.ui.componentes.fracaoAnimada
import com.ketlinolliveira.meular.ui.componentes.leitorDeTelaLigado
import com.ketlinolliveira.meular.ui.componentes.mesCurto
import com.ketlinolliveira.meular.ui.componentes.valorAnimado
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas
import com.ketlinolliveira.meular.ui.tema.animacoesDesligadas
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * onAbrirCasa troca para a aba Casa (o ViewModel já deixou o pedido de qual cômodo ou item abrir).
 * onInformarGuardar abre a edição de quanto guardar por mês.
 */
@Composable
fun InicioTela(
    onAbrirCasa: () -> Unit,
    onInformarGuardar: () -> Unit,
    onAbrirJuntos: () -> Unit,
    onAbrirLista: () -> Unit,
    viewModel: InicioViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        when (val atual = estado) {
            EstadoInicio.Carregando -> CircularProgressIndicator(color = Cores.Acao, modifier = Modifier.align(Alignment.Center))
            EstadoInicio.Erro -> Mensagem(
                titulo = stringResource(R.string.casa_erro_titulo),
                texto = stringResource(R.string.casa_erro_texto),
                acao = stringResource(R.string.tentar_de_novo),
                onAcao = viewModel::tentarDeNovo,
                pose = PoseGato.ERRO,
            )
            is EstadoInicio.Pronto -> ConteudoInicio(
                tela = atual.tela,
                acoes = AcoesInicio(
                    onAbrirCasa = onAbrirCasa,
                    onAbrirItem = { viewModel.abrirItem(it); onAbrirCasa() },
                    onAbrirComodo = { viewModel.abrirComodo(it); onAbrirCasa() },
                    onInformarGuardar = onInformarGuardar,
                    onAbrirJuntos = onAbrirJuntos,
                    onAbrirLista = onAbrirLista,
                    onFecharDica = viewModel::fecharDica,
                    onAbrirDica = viewModel::abrirDica,
                ),
            )
        }
    }
}

private class AcoesInicio(
    val onAbrirCasa: () -> Unit,
    val onAbrirItem: (Item) -> Unit,
    val onAbrirComodo: (String) -> Unit,
    val onInformarGuardar: () -> Unit,
    val onAbrirJuntos: () -> Unit,
    val onAbrirLista: () -> Unit,
    val onFecharDica: () -> Unit,
    val onAbrirDica: () -> Unit,
)

private val ESPACO = 14.dp

// Com a fonte do sistema maior que isso, o que fica lado a lado passa a ficar empilhado.
private const val FONTE_GRANDE = 1.15f

@Composable
private fun ConteudoInicio(tela: TelaInicio, acoes: AcoesInicio) {
    // Nada em falta: o gato dorme no aviso de baixo, e o topo fica sem gato e sem balão (um gato por tela).
    val comGato = tela.proximosPassos.isNotEmpty()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Medidas.EspacoTela),
        verticalArrangement = Arrangement.spacedBy(ESPACO),
    ) {
        Topo(tela, comGato, acoes)
        CartaoResumo(tela, acoes.onInformarGuardar)
        ProximaCompra(tela, acoes)
        Comodos(tela, acoes.onAbrirComodo)
        CartaoLista(tela.temLista, acoes.onAbrirLista)
    }
}

// --- topo com o gatinho que guia ---

// Fechar: o balão encolhe e some em 220 ms; de 120 a 570 ms o topo se rearruma; "Convidar" aparece de 400 a 600 ms.
// Abrir é o mesmo caminho de trás para a frente.
private const val TOPO_TOTAL_MS = 600f
private const val BALAO_SOME_MS = 220f
private const val MOVE_INICIO_MS = 120f
private const val MOVE_DURACAO_MS = 450f
private const val CONVIDAR_INICIO_MS = 400f
private const val CONVIDAR_DURACAO_MS = 200f
private val CurvaTopo = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

private val GATO_ABERTO = 116.dp
private val GATO_FECHADO = 134.dp
private val RECUO_GATO_FECHADO = 14.dp
private val NOME_DESCE = 13.dp
private val ESPACO_DO_GATO = 124.dp
private val TOPO_ABERTO_COM_PASSOS = 176.dp
private val TOPO_ABERTO_FRASE = 142.dp
private val TOPO_FECHADO = 112.dp

// As imagens do gato têm uns 3% de sobra transparente embaixo das patas.
private const val SOBRA_EMBAIXO = 18f / 640f

/** Quanto do trecho [inicio, inicio + duracao] já passou, de 0 a 1. */
private fun faixa(ms: Float, inicio: Float, duracao: Float) = ((ms - inicio) / duracao).coerceIn(0f, 1f)

private fun lerpInt(a: Int, b: Int, t: Float) = (a + (b - a) * t).roundToInt()

private object IdTopo {
    const val NOME = "nome"
    const val AVATARES = "avatares"
    const val GATO = "gato"
    const val BALAO = "balao"
}

/**
 * Dois estados, com uma transição só: um Animatable de 0 (aberto) a 600 ms (fechado) comanda tudo.
 * Os avatares, o nome e o gato são os mesmos, só mudam de lugar e de tamanho no Layout.
 */
@Composable
private fun Topo(tela: TelaInicio, comGato: Boolean, acoes: AcoesInicio) {
    val aberta = comGato && tela.dicaAberta
    val semAnimacao = animacoesDesligadas()
    val tempo = remember { Animatable(if (aberta) 0f else TOPO_TOTAL_MS) }
    LaunchedEffect(aberta) {
        val alvo = if (aberta) 0f else TOPO_TOTAL_MS
        if (semAnimacao) tempo.snapTo(alvo)
        else tempo.animateTo(alvo, tween(abs(tempo.value - alvo).roundToInt(), easing = LinearEasing))
    }
    // Lidos na composição só quando cruzam o limite: o resto do movimento é lido no Layout, sem recompor.
    val balaoVisivel by remember(comGato) { derivedStateOf { comGato && tempo.value < BALAO_SOME_MS } }
    val convidarVisivel by remember { derivedStateOf { tempo.value > CONVIDAR_INICIO_MS } }
    // Altura do balão da última vez que ele foi medido: o topo não pula quando ele sai do Layout.
    val alturaBalao = remember { intArrayOf(0) }

    val densidade = LocalDensity.current
    val estiloNome = MaterialTheme.typography.headlineMedium
    val linhaNome = with(densidade) { estiloNome.lineHeight.toPx() }

    Layout(
        content = {
            Text(
                if (tela.nome != null) stringResource(R.string.inicio_ola_nome, tela.nome) else stringResource(R.string.inicio_titulo),
                style = estiloNome,
                modifier = Modifier.layoutId(IdTopo.NOME).semantics { heading() },
            )
            val pessoas = buildList {
                add(PessoaAvatar(tela.nome, Cores.PessoaVoce))
                if (tela.aDois) add(PessoaAvatar(tela.nomeOutro, Cores.PessoaOutra))
            }
            GrupoAvatares(
                pessoas = pessoas,
                descricao = stringResource(if (tela.aDois) R.string.inicio_avatares_juntos else R.string.inicio_avatares_convidar),
                onClick = acoes.onAbrirJuntos,
                modifier = Modifier.layoutId(IdTopo.AVATARES),
                textoAoLado = if (convidarVisivel && !tela.aDois) stringResource(R.string.inicio_convidar) else null,
                alfaTexto = { faixa(tempo.value, CONVIDAR_INICIO_MS, CONVIDAR_DURACAO_MS) },
            )
            if (comGato) GatoDaDica(fechado = !aberta, onAbrir = acoes.onAbrirDica, modifier = Modifier.layoutId(IdTopo.GATO))
            if (balaoVisivel) {
                BalaoDica(
                    tela = tela,
                    acoes = acoes,
                    aberta = aberta,
                    modifier = Modifier
                        .layoutId(IdTopo.BALAO)
                        .graphicsLayer {
                            // Encolhe para 40% na direção do gato, sumindo junto.
                            val f = faixa(tempo.value, 0f, BALAO_SOME_MS)
                            val escala = 1f - 0.6f * f
                            scaleX = escala
                            scaleY = escala
                            alpha = 1f - f
                            transformOrigin = TransformOrigin(1f, PONTA_Y)
                        },
                )
            }
        },
    ) { medidas, restricoes ->
        val ms = tempo.value
        val mov = if (comGato) CurvaTopo.transform(faixa(ms, MOVE_INICIO_MS, MOVE_DURACAO_MS)) else 1f
        val largura = restricoes.maxWidth
        val espaco = 12.dp.roundToPx()

        val avatares = medidas.first { it.layoutId == IdTopo.AVATARES }.measure(Constraints(maxWidth = largura))
        val gatoCheio = GATO_FECHADO.roundToPx()
        val ladoGato = if (comGato) lerp(GATO_ABERTO, GATO_FECHADO, mov).roundToPx() else 0
        val recuoGato = if (comGato) lerp(0.dp, RECUO_GATO_FECHADO, mov).roundToPx() else 0

        // O nome divide a linha com os avatares (aberto) ou com o gato (fechado), sem encostar em nenhum.
        val larguraAberto = largura - avatares.width - espaco
        val larguraFechado = if (comGato) largura - ladoGato - recuoGato - espaco else largura
        val nome = medidas.first { it.layoutId == IdTopo.NOME }
            .measure(Constraints(maxWidth = lerpInt(larguraAberto, larguraFechado, mov).coerceAtLeast(0)))
        val nomeY = lerpInt(0, NOME_DESCE.roundToPx(), mov)

        val avatarAbertoY = ((linhaNome - avatares.height) / 2).roundToInt().coerceAtLeast(0)
        val avatarFechadoY = NOME_DESCE.roundToPx() + nome.height + 8.dp.roundToPx()
        val avatarX = lerpInt(largura - avatares.width, 0, mov)
        val avatarY = lerpInt(avatarAbertoY, avatarFechadoY, mov)

        val balaoY = max(nome.height, avatarAbertoY + avatares.height) + ESPACO.roundToPx()
        val balao = medidas.firstOrNull { it.layoutId == IdTopo.BALAO }
            ?.measure(Constraints.fixedWidth((largura - ESPACO_DO_GATO.roundToPx()).coerceAtLeast(0)))
        if (balao != null) alturaBalao[0] = balao.height

        val minimoAberto = (if (tela.dicaConcluida) TOPO_ABERTO_FRASE else TOPO_ABERTO_COM_PASSOS).roundToPx()
        val alturaAberta = max(minimoAberto, balaoY + alturaBalao[0])
        val alturaFechada = max(TOPO_FECHADO.roundToPx(), avatarFechadoY + avatares.height)
        val altura = lerpInt(alturaAberta, alturaFechada, mov)

        val gato = medidas.firstOrNull { it.layoutId == IdTopo.GATO }?.measure(Constraints.fixed(gatoCheio, gatoCheio))
        layout(largura, altura) {
            nome.place(0, nomeY)
            avatares.place(avatarX, avatarY)
            balao?.place(0, balaoY)
            if (gato != null) {
                // O gato é desenhado sempre com o lado maior e reduzido pela escala: trocar o tamanho
                // da imagem a cada quadro faria o Mascote recarregar as camadas.
                val escala = ladoGato.toFloat() / gatoCheio
                val gatoX = (largura - recuoGato - gatoCheio * (1f + escala) / 2f).roundToInt()
                // Patas na borda de cima do cartão de resumo, que vem 14 dp abaixo do topo.
                val gatoY = (altura + ESPACO.toPx() + ladoGato * SOBRA_EMBAIXO - gatoCheio).roundToInt()
                gato.placeWithLayer(gatoX, gatoY) {
                    scaleX = escala
                    scaleY = escala
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
            }
        }
    }
}

/** Com o balão fechado, o gato é um botão que mostra a dica de novo. Aberto, é só enfeite. */
@Composable
private fun GatoDaDica(fechado: Boolean, onAbrir: () -> Unit, modifier: Modifier) {
    val descricao = stringResource(R.string.inicio_dica_mostrar)
    val toque = if (fechado) {
        Modifier
            .clickable(interactionSource = null, indication = null, onClick = onAbrir)
            .semantics {
                contentDescription = descricao
                role = Role.Button
            }
    } else {
        Modifier.clearAndSetSemantics { }
    }
    Box(modifier.size(GATO_FECHADO).then(toque)) {
        Mascote(PoseGato.SENTADO, ladoDp = GATO_FECHADO, tocavel = false)
    }
}

// Altura da pontinha do balão, na direção do rosto do gato.
private const val PONTA_Y = 0.68f
private val COLUNA_LATERAL = 48.dp
private const val VOLTAS_PAGER = 1000
private const val TEMPO_POR_FALA_MS = 5_000L

/** Fundo laranja com cantos de 24 dp e uma pontinha virada para o gato. */
@Composable
private fun BalaoDica(tela: TelaInicio, acoes: AcoesInicio, aberta: Boolean, modifier: Modifier) {
    val cor = Cores.Acao
    Box(
        modifier.drawBehind {
            drawRoundRect(cor, cornerRadius = CornerRadius(24.dp.toPx()))
            val y = size.height * PONTA_Y
            val meia = 9.dp.toPx()
            val ponta = Path().apply {
                moveTo(size.width - 1f, y - meia)
                lineTo(size.width + 12.dp.toPx(), y)
                lineTo(size.width - 1f, y + meia)
                close()
            }
            drawPath(ponta, cor)
        },
    ) {
        if (tela.dicaConcluida) FraseFinal(tela) else FalasDica(tela, acoes, aberta)
        BotaoFecharDica(acoes.onFecharDica, Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun BotaoFecharDica(onFechar: () -> Unit, modifier: Modifier) {
    // Sem círculo nem caixa em volta: só o X, com área de toque de 48 dp.
    Box(
        modifier
            .padding(top = 4.dp, end = 2.dp)
            .size(COLUNA_LATERAL)
            .clip(CircleShape)
            .clickable(onClick = onFechar),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_fechar),
            contentDescription = stringResource(R.string.inicio_dica_fechar),
            tint = Cores.TextoSobreAcao,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun FraseFinal(tela: TelaInicio) {
    val progresso = tela.progresso
    val texto = if (progresso.validos == 0) stringResource(R.string.inicio_dica_sem_essenciais)
    else pluralStringResource(R.plurals.inicio_dica_final, progresso.validos, progresso.resolvidos, progresso.validos)
    Text(
        texto,
        style = estiloFala(),
        color = Cores.TextoSobreAcao,
        modifier = Modifier.padding(start = 24.dp, top = 18.dp, bottom = 18.dp, end = COLUNA_LATERAL + 4.dp),
    )
}

@Composable
private fun estiloFala() = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)

/**
 * As falas passam com o dedo (HorizontalPager) e sozinhas, a cada 5 segundos parada.
 * O pager tem muitas voltas das mesmas falas: assim a passagem da última para a primeira
 * desliza para a frente, com o mesmo movimento do arrasto.
 * O texto e o botão ficam só na parte esquerda; o X e os pontos ficam parados na coluna da direita.
 */
@Composable
private fun FalasDica(tela: TelaInicio, acoes: AcoesInicio, aberta: Boolean) {
    val total = tela.passosDica.size
    key(total) {
        val pager = rememberPagerState(initialPage = total * (VOLTAS_PAGER / 2) + tela.falaInicial) { total * VOLTAS_PAGER }
        val semAnimacao = animacoesDesligadas()
        val escopo = rememberCoroutineScope()
        var dedoNoBalao by remember { mutableStateOf(false) }

        // Um passo concluído leva à próxima fala que falta.
        LaunchedEffect(tela.falaInicial) {
            val atual = pager.currentPage
            var destino = atual - atual.mod(total) + tela.falaInicial
            if (destino < atual) destino += total
            if (destino != atual) {
                if (semAnimacao) pager.scrollToPage(destino) else pager.animateScrollToPage(destino)
            }
        }
        PassarSozinho(pager, podePassar = aberta && !semAnimacao, dedoNoBalao = dedoNoBalao)

        Box(
            Modifier
                .fillMaxWidth()
                // Só observa: o dedo no balão segura a passagem sozinha. Os toques seguem para os botões.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        dedoNoBalao = true
                        do {
                            val evento = awaitPointerEvent(PointerEventPass.Initial)
                        } while (evento.changes.any { it.pressed })
                        dedoNoBalao = false
                    }
                },
        ) {
            HorizontalPager(
                state = pager,
                modifier = Modifier
                    .padding(end = COLUNA_LATERAL)
                    // Nas bordas, o texto some num degradê curto enquanto passa, sem corte seco.
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val mexendo = pager.isScrollInProgress || abs(pager.currentPageOffsetFraction) > 0.001f
                        if (mexendo) {
                            val borda = (12.dp.toPx() / size.width).coerceAtMost(0.5f)
                            drawRect(
                                Brush.horizontalGradient(
                                    0f to Color.Transparent,
                                    borda to Color.Black,
                                    1f - borda to Color.Black,
                                    1f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    },
            ) { pagina ->
                Fala(tela.passosDica[pagina.mod(total)], acoes)
            }
            PontosDica(
                atual = pager.currentPage.mod(total),
                total = total,
                onProxima = { escopo.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

/**
 * A cada 5 segundos com a fala parada, passa para a próxima. Se ela voltar a se mexer (arrasto,
 * toque nos pontos, a própria passagem), o tempo recomeça do zero quando parar; com o dedo no
 * balão, ele espera. Não passa com o Início fora da tela, o app em segundo plano, o leitor de tela
 * ligado ou as animações desligadas: nesses casos, a pessoa passa pelo gesto ou pelos pontos.
 */
@Composable
private fun PassarSozinho(pager: PagerState, podePassar: Boolean, dedoNoBalao: Boolean) {
    val leitor = leitorDeTelaLigado()
    val ciclo by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    // Embaixo da abertura do app ainda não está em tela.
    val emTela = ciclo.isAtLeast(Lifecycle.State.RESUMED) && LocalTelaAVista.current
    LaunchedEffect(pager, podePassar, emTela, leitor, dedoNoBalao) {
        if (!podePassar || !emTela || leitor || dedoNoBalao) return@LaunchedEffect
        // A rolagem não é chave do efeito: se fosse, começar a passagem cancelaria a própria passagem.
        while (true) {
            snapshotFlow { pager.isScrollInProgress }.first { !it }
            val mexeu = withTimeoutOrNull(TEMPO_POR_FALA_MS) { snapshotFlow { pager.isScrollInProgress }.first { it } }
            if (mexeu == null) pager.animateScrollToPage(pager.currentPage + 1)
        }
    }
}

@Composable
private fun Fala(estado: EstadoPasso, acoes: AcoesInicio) {
    val (texto, botao, acao) = when (estado.passo) {
        PassoDica.MARCAR_ITENS -> Triple(R.string.inicio_dica_marcar, R.string.inicio_dica_marcar_botao, acoes.onAbrirCasa)
        PassoDica.GUARDAR_POR_MES -> Triple(R.string.inicio_dica_guardar, R.string.inicio_informar, acoes.onInformarGuardar)
        PassoDica.CONVIDAR -> Triple(R.string.inicio_dica_convidar, R.string.inicio_dica_convidar_botao, acoes.onAbrirJuntos)
    }
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, top = 18.dp, bottom = 12.dp, end = 4.dp)) {
        Text(stringResource(texto), style = estiloFala(), color = Cores.TextoSobreAcao, minLines = 2)
        Spacer(Modifier.height(6.dp))
        Box(Modifier.heightIn(min = Medidas.ToqueMinimo), contentAlignment = Alignment.CenterStart) {
            if (estado.feito) {
                // Passo feito: sem ação, só o contorno.
                Surface(
                    shape = FormatoPilula,
                    color = Color.Transparent,
                    contentColor = Cores.TextoSobreAcao,
                    border = BorderStroke(1.5.dp, Cores.TextoSobreAcao),
                ) {
                    Row(
                        Modifier.height(36.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.inicio_dica_feito), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Surface(onClick = acao, shape = FormatoPilula, color = Cores.Fundo, contentColor = Cores.Texto) {
                    Box(Modifier.height(36.dp).padding(horizontal = 22.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(botao), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** Um ponto por fala; o atual mais largo. Tocar leva à próxima, e da última volta à primeira. */
@Composable
private fun PontosDica(atual: Int, total: Int, onProxima: () -> Unit, modifier: Modifier) {
    val descricao = stringResource(R.string.inicio_dica_pontos, atual + 1, total)
    Box(
        modifier
            .padding(bottom = 12.dp, end = 2.dp)
            .size(COLUNA_LATERAL)
            .clip(CircleShape)
            .clickable(onClick = onProxima)
            .clearAndSetSemantics {
                contentDescription = descricao
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(total) { i ->
                val ativo = i == atual
                Box(
                    Modifier
                        .size(width = if (ativo) 14.dp else 6.dp, height = 6.dp)
                        .graphicsLayer { alpha = if (ativo) 1f else 0.35f }
                        .background(Cores.TextoSobreAcao, FormatoPilula),
                )
            }
        }
    }
}

// --- resumo ---

private enum class ModoResumo { ESSENCIAL, CASA_TODA }

/** Os números de um modo, já escolhidos, para o cartão não repetir a lógica. */
private class NumerosResumo(
    val porcentagem: Int?,
    val palavra: Int,
    val falta: Total,
    val previsao: Previsao,
    val semPreco: Int,
)

private val LADO_ROSCA = 104.dp

// Abaixo disso, o seletor e os valores não cabem ao lado da rosca e vão para baixo dela.
private val LARGURA_LADO_A_LADO = 300.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CartaoResumo(tela: TelaInicio, onInformarGuardar: () -> Unit) {
    var modo by rememberSaveable { mutableStateOf(ModoResumo.ESSENCIAL) }
    var detalhesAbertos by rememberSaveable { mutableStateOf(false) }
    val numeros = when (modo) {
        ModoResumo.ESSENCIAL -> NumerosResumo(
            tela.progresso.porcentagem, R.string.inicio_montada, tela.faltaEssencial, tela.previsaoEssencial, tela.faltaEssencial.semPreco,
        )
        ModoResumo.CASA_TODA -> NumerosResumo(
            tela.porcentagemPaga, R.string.inicio_paga, tela.faltaCasaInteira, tela.previsaoCasaInteira, tela.semPrecoCasaInteira,
        )
    }

    Cartao(modifier = Modifier.fillMaxWidth(), espacoInterno = PaddingValues(16.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val fonteGrande = LocalDensity.current.fontScale > FONTE_GRANDE
            // Sem porcentagem: no Essencial, um texto no lugar da rosca; na Casa toda, nada, e o resto ocupa a largura.
            val temRosca = numeros.porcentagem != null || modo == ModoResumo.ESSENCIAL
            val ladoALado = temRosca && maxWidth >= LARGURA_LADO_A_LADO && !fonteGrande
            val rosca: @Composable () -> Unit = {
                val porcentagem = numeros.porcentagem
                if (porcentagem != null) {
                    Rosca(porcentagem, stringResource(numeros.palavra))
                } else {
                    Box(Modifier.width(LADO_ROSCA).heightIn(min = LADO_ROSCA), contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(R.string.casa_montada_sem_essenciais),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Cores.TextoSecundario,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            val direita: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SeletorSegmentado(
                        opcoes = ModoResumo.entries,
                        selecionada = modo,
                        rotulo = {
                            stringResource(if (it == ModoResumo.ESSENCIAL) R.string.inicio_modo_essencial else R.string.inicio_modo_casa_toda)
                        },
                        onSelecionar = { modo = it },
                        corTrilho = Cores.Fundo,
                        forma = FormatoPilula,
                        contornoApagado = false,
                    )
                    InfosResumo(numeros, onInformarGuardar)
                }
            }
            if (ladoALado) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    rosca()
                    Box(Modifier.weight(1f)) { direita() }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (temRosca) rosca()
                    direita()
                }
            }
        }
        TextButton(onClick = { detalhesAbertos = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(painterResource(R.drawable.ic_info), contentDescription = null, tint = Cores.TextoSecundario, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(
                if (numeros.semPreco > 0) pluralStringResource(R.plurals.casa_sem_preco, numeros.semPreco, numeros.semPreco)
                else stringResource(R.string.inicio_ver_detalhes),
                style = MaterialTheme.typography.bodyMedium,
                color = Cores.TextoSecundario,
            )
        }
    }

    if (detalhesAbertos) {
        val estadoFolha = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { detalhesAbertos = false },
            sheetState = estadoFolha,
            containerColor = Cores.Cartao,
            contentColor = Cores.Texto,
        ) {
            Detalhes(
                tela = tela,
                casaToda = modo == ModoResumo.CASA_TODA,
                semPreco = numeros.semPreco,
                onInformarGuardar = { detalhesAbertos = false; onInformarGuardar() },
                onFechar = { detalhesAbertos = false },
            )
        }
    }
}

/** Rosca de 104 dp que começa no topo e anda no sentido do relógio. */
@Composable
private fun Rosca(porcentagem: Int, palavra: String) {
    val fracao = fracaoAnimada(porcentagem / 100f)
    // O leitor de tela lê o valor final, não os números enquanto correm.
    val descricao = stringResource(R.string.inicio_porcentagem_palavra, porcentagem, palavra)
    Box(Modifier.size(LADO_ROSCA).clearAndSetSemantics { contentDescription = descricao }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val traco = 11.dp.toPx()
            val canto = Offset(traco / 2, traco / 2)
            val tamanho = Size(size.width - traco, size.height - traco)
            drawArc(Cores.Contorno, 0f, 360f, useCenter = false, topLeft = canto, size = tamanho, style = Stroke(traco))
            // Em 0% fica só o trilho, sem ponto.
            if (fracao > 0f) {
                drawArc(Cores.Apoio, -90f, 360f * fracao, useCenter = false, topLeft = canto, size = tamanho, style = Stroke(traco, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(R.string.inicio_porcentagem, valorAnimado(porcentagem)),
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Cores.Apoio,
                maxLines = 1,
            )
            Text(palavra, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario)
        }
    }
}

@Composable
private fun InfosResumo(numeros: NumerosResumo, onInformarGuardar: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val falta = numeros.falta.centavos
        InfoResumo(
            rotulo = stringResource(R.string.inicio_falta),
            valor = dinheiroCurto(valorAnimado(falta)),
            valorFalado = dinheiroCurto(falta),
            modifier = Modifier.weight(1f),
        )
        val semPrevisao = numeros.previsao !is Previsao.EmMeses
        val pronta = falta == 0L && numeros.falta.semPreco == 0
        val texto = when {
            pronta -> stringResource(R.string.inicio_pronta)
            semPrevisao -> stringResource(R.string.inicio_informar)
            (numeros.previsao as Previsao.EmMeses).meses == 0 -> stringResource(R.string.inicio_ja_da)
            else -> mesCurto(numeros.previsao.mes)
        }
        val informar = !pronta && semPrevisao
        InfoResumo(
            rotulo = stringResource(R.string.inicio_fica_pronta),
            valor = texto,
            valorFalado = texto,
            modifier = Modifier.weight(1f),
            destaque = informar,
            onClick = if (informar) onInformarGuardar else null,
        )
    }
}

@Composable
private fun InfoResumo(
    rotulo: String,
    valor: String,
    valorFalado: String,
    modifier: Modifier,
    destaque: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    // Só o valor tocável ganha recorte e um respiro, para o canto arredondado não comer a primeira letra.
    val toque = if (onClick != null) Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 4.dp) else Modifier
    Column(
        modifier = modifier
            .then(toque)
            .heightIn(min = Medidas.ToqueMinimo)
            .semantics(mergeDescendants = true) { contentDescription = "$rotulo: $valorFalado" },
        verticalArrangement = Arrangement.Center,
    ) {
        Text(rotulo, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario)
        Text(
            valor,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (destaque) Cores.Acao else Cores.Texto,
        )
    }
}

@Composable
private fun Detalhes(tela: TelaInicio, casaToda: Boolean, semPreco: Int, onInformarGuardar: () -> Unit, onFechar: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Medidas.EspacoTela).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.inicio_detalhes_titulo), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        if (casaToda) LinhaDetalhe(stringResource(R.string.inicio_ja_gasto), dinheiroCurto(tela.jaGasto.centavos))
        LinhaDetalhe(
            stringResource(R.string.inicio_guardando_por_mes),
            tela.guardarPorMesCentavos?.let(::dinheiroCurto) ?: stringResource(R.string.inicio_informar),
            onClick = onInformarGuardar,
        )
        if (semPreco > 0) {
            Text(pluralStringResource(R.plurals.inicio_fora_da_conta, semPreco, semPreco), style = MaterialTheme.typography.bodyLarge)
        }
        if (tela.estimativaNacional) {
            Text(stringResource(R.string.casa_estimativa_nacional), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
        }
        BotaoPrincipal(stringResource(R.string.inicio_entendi), onClick = onFechar, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LinhaDetalhe(rotulo: String, valor: String, onClick: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(FormatoCartao)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = Medidas.ToqueMinimo),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(rotulo, style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSecundario, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.titleMedium, color = if (onClick != null) Cores.Acao else Cores.Texto)
    }
}

// --- próxima compra ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProximaCompra(tela: TelaInicio, acoes: AcoesInicio) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.inicio_proxima_compra), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            // É a ordem de Calculos.proximosPassos.
            Text(stringResource(R.string.inicio_proxima_compra_ordem), fontSize = 14.sp, color = Cores.TextoSecundario)
        }
        val primeiro = tela.proximosPassos.firstOrNull()
        if (primeiro == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.inicio_nada_falta),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Cores.TextoSecundario,
                    modifier = Modifier.weight(1f),
                )
                Mascote(PoseGato.DORMINDO, ladoDp = 130.dp)
            }
            return@Column
        }
        Cartao(Modifier.fillMaxWidth(), espacoInterno = PaddingValues(16.dp)) {
            PrimeiraCompra(primeiro) { acoes.onAbrirItem(primeiro) }
            val depois = tela.proximosPassos.drop(1)
            if (depois.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Cores.Contorno)
                // Se os dois nomes não couberem na linha, um vai para baixo do outro.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.inicio_depois), style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSecundario)
                    depois.forEach { item -> CompraDepois(item) { acoes.onAbrirItem(item) } }
                }
            }
        }
    }
}

@Composable
private fun PrimeiraCompra(item: Item, onClick: () -> Unit) {
    val aparencia = item.prioridade.aparencia
    val linha = stringResource(R.string.inicio_prioridade_preco, stringResource(aparencia.nome), textoPreco(item))
    Row(
        Modifier
            .fillMaxWidth()
            .clip(FormatoCartao)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { role = Role.Button },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ImagemItem(item.catalogoId, Modifier.size(60.dp), ladoDp = 60.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.nome, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(aparencia.icone), contentDescription = null, tint = aparencia.cor, modifier = Modifier.size(16.dp))
                Text(linha, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
            }
        }
        Icon(painterResource(R.drawable.ic_proximo), contentDescription = null, tint = Cores.TextoSecundario)
    }
}

/** "cerca de R$ 35" na estimativa; o preço editado vai sem "cerca de"; sem preço, "Sem preço". */
@Composable
private fun textoPreco(item: Item): String {
    val editado = item.precoEditadoCentavos
    val estimado = item.precoEstimadoCentavos
    return when {
        editado != null -> dinheiroCurto(editado)
        estimado != null -> stringResource(R.string.inicio_preco_estimado_falado, dinheiroCurto(estimado))
        else -> stringResource(R.string.inicio_sem_preco)
    }
}

@Composable
private fun CompraDepois(item: Item, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(FormatoPilula)
            .clickable(onClick = onClick)
            .heightIn(min = Medidas.ToqueMinimo)
            .padding(horizontal = 4.dp)
            .semantics(mergeDescendants = true) { role = Role.Button },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ImagemItem(item.catalogoId, Modifier.size(32.dp), ladoDp = 32.dp)
        Text(item.nome, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

// --- cômodos ---

private val LARGURA_COMODO = 80.dp

@Composable
private fun Comodos(tela: TelaInicio, onAbrirComodo: (String) -> Unit) {
    if (tela.comodos.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.inicio_comodos), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        // A fila vai até a borda da tela: sai da margem da coluna e devolve a margem por dentro.
        LazyRow(
            modifier = Modifier.layout { medida, restricoes ->
                val margem = (Medidas.EspacoTela * 2).roundToPx()
                val largura = restricoes.maxWidth + margem
                val linha = medida.measure(restricoes.copy(minWidth = largura, maxWidth = largura))
                layout(restricoes.maxWidth, linha.height) { linha.place(-margem / 2, 0) }
            },
            contentPadding = PaddingValues(horizontal = Medidas.EspacoTela),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(tela.comodos, key = { it.comodo.id }) { item ->
                ComodoDoInicio(item) { onAbrirComodo(item.comodo.id) }
            }
        }
    }
}

@Composable
private fun ComodoDoInicio(item: ComodoInicio, onClick: () -> Unit) {
    val porcentagem = item.progresso.porcentagem
    val descricao = if (porcentagem != null) stringResource(R.string.inicio_comodo_descricao, item.comodo.nome, porcentagem)
    else stringResource(R.string.inicio_comodo_descricao_sem_itens, item.comodo.nome)
    Column(
        Modifier
            .width(LARGURA_COMODO)
            .clip(FormatoCartao)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = descricao
                role = Role.Button
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ImagemComodo(item.comodo.tipo, Modifier.size(LARGURA_COMODO), ladoDp = LARGURA_COMODO)
        Text(
            item.comodo.nome,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            if (porcentagem != null) stringResource(R.string.inicio_porcentagem, porcentagem) else stringResource(R.string.inicio_comodo_sem_itens),
            style = MaterialTheme.typography.bodyMedium,
            color = if (porcentagem != null) Cores.Apoio else Cores.TextoSecundario,
        )
    }
}

// --- lista de presentes ---

@Composable
private fun CartaoLista(temLista: Boolean, onAbrir: () -> Unit) {
    Cartao(Modifier.fillMaxWidth().heightIn(min = 56.dp), onClick = onAbrir, espacoInterno = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ImagemGeral("presente", Modifier.size(44.dp), ladoDp = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(if (temLista) R.string.lista_sua_lista else R.string.inicio_lista_titulo),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(if (temLista) R.string.inicio_lista_sua_texto else R.string.inicio_lista_texto),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Cores.TextoSecundario,
                )
            }
            Icon(painterResource(R.drawable.ic_proximo), contentDescription = null, tint = Cores.TextoSecundario)
        }
    }
}
