package com.ketlinolliveira.meular.ui.inicio

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.CenaMontada
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.Previsao
import com.ketlinolliveira.meular.dominio.Total
import com.ketlinolliveira.meular.dominio.precoVigenteCentavos
import com.ketlinolliveira.meular.ui.casa.Mensagem
import com.ketlinolliveira.meular.ui.casa.desenharCena
import com.ketlinolliveira.meular.ui.casa.desenharMarcador
import com.ketlinolliveira.meular.ui.casa.imagensDaCena
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.GrupoAvatares
import com.ketlinolliveira.meular.ui.componentes.ImagemComodo
import com.ketlinolliveira.meular.ui.componentes.ImagemItem
import com.ketlinolliveira.meular.ui.componentes.Mascote
import com.ketlinolliveira.meular.ui.componentes.PessoaAvatar
import com.ketlinolliveira.meular.ui.componentes.PoseGato
import com.ketlinolliveira.meular.ui.componentes.SeletorSegmentado
import com.ketlinolliveira.meular.ui.componentes.aparencia
import com.ketlinolliveira.meular.ui.componentes.dinheiroCurto
import com.ketlinolliveira.meular.ui.componentes.fracaoAnimada
import com.ketlinolliveira.meular.ui.componentes.mesCurto
import com.ketlinolliveira.meular.ui.componentes.valorAnimado
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas
import com.ketlinolliveira.meular.ui.tema.animacoesDesligadas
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
                    onTrocarComodo = viewModel::trocarComodo,
                    onMarcarItem = viewModel::marcarItem,
                    onAbrirItem = { viewModel.abrirItem(it); onAbrirCasa() },
                    onAbrirComodo = { viewModel.abrirComodo(it); onAbrirCasa() },
                    onInformarGuardar = onInformarGuardar,
                    onAbrirJuntos = onAbrirJuntos,
                ),
            )
        }
    }
}

private class AcoesInicio(
    val onTrocarComodo: (Int) -> Unit,
    val onMarcarItem: (Item) -> Unit,
    val onAbrirItem: (Item) -> Unit,
    val onAbrirComodo: (String) -> Unit,
    val onInformarGuardar: () -> Unit,
    val onAbrirJuntos: () -> Unit,
)

private val ESPACO = 16.dp
private val LADO_GATO = 95.dp

// As imagens do gato têm uns 3% de sobra transparente embaixo das patas.
private const val SOBRA_EMBAIXO = 18f / 640f

@Composable
private fun ConteudoInicio(tela: TelaInicio, acoes: AcoesInicio) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Medidas.EspacoTela),
        verticalArrangement = Arrangement.spacedBy(ESPACO),
    ) {
        Topo(tela, acoes.onAbrirJuntos)
        if (tela.comodoAberto != null) {
            SeletorComodo(tela, acoes.onTrocarComodo)
            // Com tudo resolvido o gato vai dormir nas próximas compras: um gato por tela.
            AreaCena(tela, comGato = tela.proximosPassos.isNotEmpty(), acoes)
        }
        CartaoResumo(tela, acoes.onInformarGuardar)
        ProximasCompras(tela, acoes)
    }
}

// --- topo ---

@Composable
private fun Topo(tela: TelaInicio, onAbrirJuntos: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            if (tela.nome != null) stringResource(R.string.inicio_ola_nome, tela.nome) else stringResource(R.string.inicio_titulo),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        val pessoas = buildList {
            add(PessoaAvatar(tela.nome, Cores.PessoaVoce))
            if (tela.aDois) add(PessoaAvatar(tela.nomeOutro, Cores.PessoaOutra))
        }
        GrupoAvatares(
            pessoas = pessoas,
            descricao = stringResource(if (tela.aDois) R.string.inicio_avatares_juntos else R.string.inicio_avatares_convidar),
            onClick = onAbrirJuntos,
        )
    }
}

// --- cômodo em 3D ---

@Composable
private fun SeletorComodo(tela: TelaInicio, onTrocar: (Int) -> Unit) {
    val aberto = tela.comodoAberto ?: return
    val podeTrocar = tela.comodos.size > 1
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BotaoRedondo(R.drawable.ic_anterior, stringResource(R.string.inicio_comodo_anterior), podeTrocar) { onTrocar(-1) }
        val porcentagem = aberto.progresso.porcentagem
        Text(
            buildAnnotatedString {
                append(aberto.comodo.nome)
                if (porcentagem != null) {
                    append(" ")
                    withStyle(SpanStyle(color = Cores.Apoio)) { append(stringResource(R.string.inicio_porcentagem, porcentagem)) }
                }
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        BotaoRedondo(R.drawable.ic_proximo, stringResource(R.string.inicio_comodo_proximo), podeTrocar) { onTrocar(1) }
    }
}

@Composable
private fun BotaoRedondo(icone: Int, descricao: String, habilitado: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = habilitado,
        shape = CircleShape,
        color = Cores.Cartao,
        contentColor = if (habilitado) Cores.Texto else Cores.TextoSecundario,
        modifier = Modifier.size(Medidas.ToqueMinimo),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(icone), contentDescription = descricao)
        }
    }
}

/**
 * A cena do cômodo no estado atual da casa, sem zoom nem arraste, com um marcador só: o do item marcado.
 * Tocar no balão abre o item na aba Casa; tocar no resto da cena abre o cômodo.
 * Sem cena, a imagem do cômodo ocupa o mesmo espaço, e o balão vai embaixo.
 */
@Composable
private fun AreaCena(tela: TelaInicio, comGato: Boolean, acoes: AcoesInicio) {
    val aberto = tela.comodoAberto ?: return
    val cena = tela.cena
    val marcado = tela.itemMarcado
    val naCena = tela.itemMarcadoNaCena
    val proporcao = cena?.let { it.cena.altura.toFloat() / it.cena.largura } ?: PROPORCAO_SEM_CENA

    val porcentagem = aberto.progresso.porcentagem
    val descricaoCena = if (porcentagem != null) stringResource(R.string.inicio_cena_descricao, aberto.comodo.nome, porcentagem)
    else stringResource(R.string.inicio_cena_descricao_sem_porcentagem, aberto.comodo.nome)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val largura = maxWidth
            val altura = largura * proporcao
            val folgaGato = ESPACO + LADO_GATO * SOBRA_EMBAIXO
            Box(Modifier.fillMaxWidth().height(altura)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable(onClick = { acoes.onAbrirComodo(aberto.comodo.id) })
                        .clearAndSetSemantics {
                            contentDescription = descricaoCena
                            role = Role.Button
                        },
                ) {
                    if (cena != null) CenaEstatica(cena, largura) else ImagemComodo(aberto.comodo.tipo, Modifier.fillMaxSize(), ladoDp = largura)
                }
                if (cena != null && naCena != null && marcado != null) {
                    val marcador = Offset(
                        naCena.desenho.marcadorX.toFloat() / cena.cena.largura,
                        naCena.desenho.marcadorY.toFloat() / cena.cena.altura,
                    )
                    MarcadorPulsante(marcador)
                    // O gato fica no canto de baixo à direita: o balão foge dele.
                    val zonaGato = if (comGato) LADO_GATO to (LADO_GATO - folgaGato) else 0.dp to 0.dp
                    BalaoNaCena(marcador, zonaGato) { Balao(marcado) { acoes.onAbrirItem(marcado) } }
                }
                if (comGato) {
                    // Patas na borda de cima do cartão de baixo, por cima da cena. Não recebe toque.
                    Mascote(
                        PoseGato.SENTADO,
                        modifier = Modifier.align(Alignment.BottomEnd).offset(y = folgaGato),
                        ladoDp = LADO_GATO,
                        tocavel = false,
                    )
                }
            }
        }
        // Item que não está desenhado na cena, ou cômodo sem cena: o balão vai embaixo, sem marcador.
        if (marcado != null && naCena == null) Balao(marcado) { acoes.onAbrirItem(marcado) }
    }
}

private const val PROPORCAO_SEM_CENA = 1068f / 1196f

@Composable
private fun CenaEstatica(cena: CenaMontada, largura: Dp) {
    val larguraPx = with(LocalDensity.current) { largura.roundToPx() }
    val imagens = imagensDaCena(cena.cena, larguraPx) ?: return
    Canvas(Modifier.fillMaxSize()) {
        desenharCena(cena, imagens, cor = { if (it.colorido) 1f else 0f })
    }
}

/** Marcador do item com um pulso suave em volta. Com as animações desligadas, só o círculo. */
@Composable
private fun MarcadorPulsante(posicao: Offset) {
    val semAnimacao = animacoesDesligadas()
    val pulso = if (semAnimacao) null else rememberInfiniteTransition(label = "pulso").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Restart),
        label = "pulso",
    )
    Canvas(Modifier.fillMaxSize()) {
        val centro = Offset(posicao.x * size.width, posicao.y * size.height)
        val raio = 7.dp.toPx()
        pulso?.value?.let { t ->
            drawCircle(Cores.Acao.copy(alpha = 0.45f * (1f - t)), radius = raio * (1f + 1.6f * t), center = centro)
        }
        desenharMarcador(centro, raio, 2.dp.toPx())
    }
}

/**
 * Põe o balão acima do marcador, centrado nele, sem sair da cena. Se não couber acima, vai abaixo.
 * zonaGato (largura, altura) é o canto de baixo à direita ocupado pelo gato: o balão vai para a esquerda dele.
 */
@Composable
private fun BalaoNaCena(marcador: Offset, zonaGato: Pair<Dp, Dp>, conteudo: @Composable () -> Unit) {
    val densidade = LocalDensity.current
    Layout(conteudo, Modifier.fillMaxSize()) { medidas, restricoes ->
        val largura = restricoes.maxWidth
        val altura = restricoes.maxHeight
        val balao = medidas.first().measure(Constraints(maxWidth = largura))
        val distancia = with(densidade) { 14.dp.roundToPx() }
        val mx = (marcador.x * largura).roundToInt()
        val my = (marcador.y * altura).roundToInt()
        var x = (mx - balao.width / 2).coerceIn(0, (largura - balao.width).coerceAtLeast(0))
        var y = my - distancia - balao.height
        if (y < 0) y = (my + distancia).coerceAtMost((altura - balao.height).coerceAtLeast(0))
        val gatoL = with(densidade) { zonaGato.first.roundToPx() }
        val gatoA = with(densidade) { zonaGato.second.roundToPx() }
        val cobreGato = x + balao.width > largura - gatoL && y + balao.height > altura - gatoA
        if (gatoL > 0 && cobreGato) x = (largura - gatoL - balao.width).coerceAtLeast(0)
        layout(largura, altura) { balao.place(x, y) }
    }
}

/** "Balde · R$ 35", ou só o nome sem preço. Fundo claro e letra escura. */
@Composable
private fun Balao(item: Item, onClick: () -> Unit) {
    val preco = item.precoVigenteCentavos
    val texto = if (preco != null) stringResource(R.string.inicio_balao, item.nome, dinheiroCurto(preco)) else item.nome
    Surface(onClick = onClick, shape = FormatoPilula, color = Cores.Texto, contentColor = Cores.Fundo, shadowElevation = 4.dp) {
        Text(
            texto,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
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

    Cartao(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) { Porcentagem(modo, numeros) }
                SeletorSegmentado(
                    opcoes = ModoResumo.entries,
                    selecionada = modo,
                    rotulo = {
                        stringResource(if (it == ModoResumo.ESSENCIAL) R.string.inicio_modo_essencial else R.string.inicio_modo_casa_toda)
                    },
                    onSelecionar = { modo = it },
                    modifier = Modifier.weight(1.25f),
                )
            }
            numeros.porcentagem?.let { porcentagem ->
                val fracao = fracaoAnimada(porcentagem / 100f)
                LinearProgressIndicator(
                    progress = { fracao },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(FormatoPilula),
                    color = Cores.Apoio,
                    trackColor = Cores.Contorno,
                    drawStopIndicator = {},
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val falta = numeros.falta.centavos
                InfoResumo(
                    icone = R.drawable.ic_carteira,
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
                InfoResumo(
                    icone = R.drawable.ic_calendario,
                    rotulo = stringResource(R.string.inicio_fica_pronta),
                    valor = texto,
                    valorFalado = texto,
                    modifier = Modifier.weight(1f),
                    destaque = !pronta && semPrevisao,
                    onClick = if (!pronta && semPrevisao) onInformarGuardar else null,
                )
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

@Composable
private fun Porcentagem(modo: ModoResumo, numeros: NumerosResumo) {
    val porcentagem = numeros.porcentagem
    when {
        porcentagem != null -> {
            val final = "${stringResource(R.string.inicio_porcentagem, porcentagem)} ${stringResource(numeros.palavra)}"
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Cores.Apoio, fontWeight = FontWeight.Bold, fontSize = MaterialTheme.typography.headlineMedium.fontSize)) {
                        append(stringResource(R.string.inicio_porcentagem, valorAnimado(porcentagem)))
                    }
                    append(" ")
                    withStyle(SpanStyle(color = Cores.TextoSecundario)) { append(stringResource(numeros.palavra)) }
                },
                style = MaterialTheme.typography.bodyMedium,
                // O leitor de tela lê o valor final, não os números enquanto correm.
                modifier = Modifier.semantics { contentDescription = final },
            )
        }
        modo == ModoResumo.ESSENCIAL ->
            Text(stringResource(R.string.casa_montada_sem_essenciais), style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSecundario)
    }
}

@Composable
private fun InfoResumo(
    icone: Int,
    rotulo: String,
    valor: String,
    valorFalado: String,
    modifier: Modifier,
    destaque: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .clip(FormatoCartao)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = Medidas.ToqueMinimo)
            .semantics(mergeDescendants = true) { contentDescription = "$rotulo: $valorFalado" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(40.dp).background(Cores.Fundo, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(painterResource(icone), contentDescription = null, tint = Cores.Acao, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(rotulo, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario)
            Text(
                valor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (destaque) Cores.Acao else Cores.Texto,
            )
        }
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

// --- próximas compras ---

@Composable
private fun ProximasCompras(tela: TelaInicio, acoes: AcoesInicio) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.inicio_proximas_compras), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        if (tela.proximosPassos.isEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.inicio_nada_falta),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Cores.TextoSecundario,
                    modifier = Modifier.weight(1f),
                )
                Mascote(PoseGato.DORMINDO, ladoDp = 130.dp)
            }
        } else {
            val aoTocar = { item: Item ->
                if (item.id == tela.itemMarcado?.id) acoes.onAbrirItem(item) else acoes.onMarcarItem(item)
            }
            // Com a fonte aumentada, três cartões lado a lado cortariam o nome: vira uma lista.
            if (LocalDensity.current.fontScale > FONTE_GRANDE) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tela.proximosPassos.forEach { item ->
                        CartaoCompra(item, item.id == tela.itemMarcado?.id, deitado = true, Modifier.fillMaxWidth()) { aoTocar(item) }
                    }
                }
            } else {
                // Sempre três lugares: com menos itens, os cartões que existem mantêm a mesma largura.
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(QUANTIDADE_COMPRAS) { i ->
                        val item = tela.proximosPassos.getOrNull(i)
                        if (item == null) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            CartaoCompra(item, item.id == tela.itemMarcado?.id, deitado = false, Modifier.weight(1f)) { aoTocar(item) }
                        }
                    }
                }
            }
        }
    }
}

private const val QUANTIDADE_COMPRAS = 3
private const val FONTE_GRANDE = 1.15f

@Composable
private fun CartaoCompra(item: Item, marcado: Boolean, deitado: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val aparencia = item.prioridade.aparencia
    val editado = item.precoEditadoCentavos
    val estimado = item.precoEstimadoCentavos
    val preco = when {
        editado != null -> dinheiroCurto(editado)
        estimado != null -> stringResource(R.string.inicio_preco_estimado, dinheiroCurto(estimado))
        else -> stringResource(R.string.inicio_sem_preco)
    }
    val precoFalado = when {
        editado != null -> dinheiroCurto(editado)
        estimado != null -> stringResource(R.string.inicio_preco_estimado_falado, dinheiroCurto(estimado))
        else -> stringResource(R.string.inicio_sem_preco)
    }
    val descricao = stringResource(R.string.inicio_compra_descricao, item.nome, stringResource(aparencia.nome), precoFalado)
    Surface(
        onClick = onClick,
        modifier = modifier.clearAndSetSemantics {
            contentDescription = descricao
            role = Role.Button
            selected = marcado
        },
        shape = FormatoCartao,
        color = Cores.Cartao,
        contentColor = Cores.Texto,
        border = if (marcado) BorderStroke(2.dp, Cores.Acao) else null,
    ) {
        Box {
            if (deitado) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ImagemItem(item.catalogoId, Modifier.size(56.dp), ladoDp = 56.dp)
                    Column(Modifier.weight(1f)) {
                        Text(item.nome, style = MaterialTheme.typography.labelLarge)
                        Text(preco, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ImagemItem(item.catalogoId, Modifier.fillMaxWidth().height(64.dp), ladoDp = 64.dp)
                    // Sempre duas linhas de nome, para os três cartões ficarem da mesma altura.
                    Text(item.nome, style = MaterialTheme.typography.labelLarge, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    Text(preco, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
            Icon(
                painterResource(aparencia.icone),
                contentDescription = null,
                tint = aparencia.cor,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(16.dp),
            )
        }
    }
}
