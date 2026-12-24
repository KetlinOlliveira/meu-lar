package com.ketlinolliveira.meular.ui.casa

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.get
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.dinheiroCurto
import com.ketlinolliveira.meular.dominio.Cena
import com.ketlinolliveira.meular.dominio.CenaMontada
import com.ketlinolliveira.meular.dominio.Cenas
import com.ketlinolliveira.meular.dominio.Enquadramento
import com.ketlinolliveira.meular.dominio.EstadoItemCena
import com.ketlinolliveira.meular.dominio.ItemCena
import com.ketlinolliveira.meular.dominio.ItemCenaMontado
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.Movimento
import com.ketlinolliveira.meular.ui.componentes.decodificarPorNome
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas
import com.ketlinolliveira.meular.ui.tema.animacoesDesligadas
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Visão do cômodo em 3D, no lugar da lista. Usa o mesmo CasaViewModel: tocar num item abre o mesmo painel.
 * painelAberto segura a animação de cor até o painel fechar, para a pessoa ver a mudança.
 */
@Composable
internal fun VisaoCena(
    nomeComodo: String,
    cena: CenaMontada,
    painelAberto: Boolean,
    onVoltar: () -> Unit,
    onTocarItem: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVoltar) {
                Icon(
                    painterResource(R.drawable.ic_voltar),
                    contentDescription = stringResource(R.string.cena_ver_lista),
                )
            }
            Text(nomeComodo, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        }
        Column(Modifier.padding(horizontal = Medidas.EspacoTela), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val contagem = pluralStringResource(R.plurals.cena_contagem, cena.validos, cena.resolvidos, cena.validos)
            val emFalta = cena.itens.count { it.estado == EstadoItemCena.FALTA }
            val falta = if (emFalta == 0) stringResource(R.string.casa_comodo_nada_falta)
            else stringResource(R.string.casa_comodo_falta, dinheiroCurto(cena.falta.centavos))
            Text("$contagem · $falta", style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSecundario)
            LinhaSemPreco(cena.falta, comEstimativa = false)
        }
        CenaComodo(cena, painelAberto, onTocarItem, Modifier.fillMaxWidth())
        Column(Modifier.padding(horizontal = Medidas.EspacoTela), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (cena.temAusentes) {
                Text(stringResource(R.string.cena_itens_novos), style = MaterialTheme.typography.bodyMedium, color = Cores.Importante)
            }
            Text(stringResource(R.string.cena_dica), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
            BotaoSecundario(stringResource(R.string.cena_ver_lista), onClick = onVoltar, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Cor e crescimento de um recorte. cor vai de 0 (cinza, só o fundo) a 1 (colorido). */
private class AnimacaoItem(colorido: Boolean) {
    val cor = Animatable(if (colorido) 1f else 0f)
    val escala = Animatable(1f)
}

private const val CRESCIMENTO = 1.05f
private const val MAIS_ITENS_QUE = 12
private val RAIO_TOQUE = 24.dp

/**
 * Fundo com tudo em cinza e, por cima, o recorte colorido de cada item resolvido.
 * Amplia com dois dedos até 2,5 vezes, arrasta quando ampliada e volta ao normal com toque duplo.
 */
@Composable
private fun CenaComodo(cena: CenaMontada, painelAberto: Boolean, onTocarItem: (String) -> Unit, modifier: Modifier) {
    val dados = cena.cena
    val densidade = LocalDensity.current
    val alturaTela = LocalWindowInfo.current.containerSize.height
    BoxWithConstraints(modifier, contentAlignment = Alignment.TopCenter) {
        // Cabe na largura e não passa da altura da tela.
        val proporcao = dados.largura.toFloat() / dados.altura
        val larguraPx = min(constraints.maxWidth.toFloat(), alturaTela * proporcao).roundToInt().coerceAtLeast(1)
        val alturaPx = (larguraPx / proporcao).roundToInt()
        val ladoDp = with(densidade) { larguraPx.toDp() to alturaPx.toDp() }

        val imagens = imagensDaCena(dados, larguraPx)

        // O espaço fica reservado desde o começo; a cena aparece quando todas as imagens estão prontas.
        Box(Modifier.size(ladoDp.first, ladoDp.second)) {
            imagens?.let { DesenhoCena(cena, it, painelAberto, onTocarItem) }
        }
    }
}

@Composable
private fun DesenhoCena(cena: CenaMontada, imagens: Map<String, ImageBitmap>, painelAberto: Boolean, onTocarItem: (String) -> Unit) {
    val dados = cena.cena
    val semAnimacao = animacoesDesligadas()
    // Ao abrir, quem já está resolvido nasce colorido, sem animação.
    val animacoes = remember(cena.comodoId, dados) { cena.itens.associate { it.desenho.catalogoId to AnimacaoItem(it.colorido) } }
    cena.itens.forEach { m ->
        val animacao = animacoes[m.desenho.catalogoId] ?: return@forEach
        key(m.desenho.catalogoId) {
            LaunchedEffect(m.colorido, painelAberto) {
                val alvo = if (m.colorido) 1f else 0f
                if (animacao.cor.value == alvo) return@LaunchedEffect
                // Espera o painel fechar, para a pessoa ver a cor entrar (ou sair).
                if (painelAberto) return@LaunchedEffect
                if (semAnimacao) {
                    animacao.cor.snapTo(alvo)
                    return@LaunchedEffect
                }
                coroutineScope {
                    launch { animacao.cor.animateTo(alvo, tween(Movimento.LONGO)) }
                    launch {
                        animacao.escala.animateTo(CRESCIMENTO, tween(Movimento.LONGO / 2))
                        animacao.escala.animateTo(1f, tween(Movimento.LONGO / 2))
                    }
                }
            }
        }
    }

    var enquadramento by remember(cena.comodoId) { mutableStateOf(Enquadramento()) }
    val itensAtuais by rememberUpdatedState(cena.itens)
    val tocar by rememberUpdatedState(onTocarItem)
    val raioMarcador = if (dados.itens.size > MAIS_ITENS_QUE) 5.dp else 7.dp
    val bordaMarcador = if (dados.itens.size > MAIS_ITENS_QUE) 1.5.dp else 2.dp

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .pointerInput(Unit) {
                    // Dois dedos ampliam; com a cena ampliada, um dedo arrasta. Sem ampliar, um dedo
                    // não é consumido e a tela continua rolando.
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val evento = awaitPointerEvent()
                            val dedos = evento.changes.count { it.pressed }
                            if (dedos >= 2 || enquadramento.ampliado) {
                                val zoom = evento.calculateZoom()
                                val arraste = evento.calculatePan()
                                if (zoom != 1f || arraste != Offset.Zero) {
                                    val centro = evento.calculateCentroid(useCurrent = true)
                                    enquadramento = enquadramento.mover(
                                        zoom, centro.x, centro.y, arraste.x, arraste.y,
                                        size.width.toFloat(), size.height.toFloat(),
                                    )
                                    evento.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            }
                        } while (evento.changes.any { it.pressed })
                    }
                }
                .pointerInput(dados) {
                    detectTapGestures(
                        onDoubleTap = { enquadramento = Enquadramento() },
                        onTap = { ponto ->
                            val pxPorPixel = size.width.toFloat() / dados.largura
                            val (x, y) = enquadramento.paraCena(ponto.x, ponto.y, pxPorPixel)
                            // 24 dp de raio em volta do marcador: um alvo de 48 dp, ampliada ou não.
                            val raio = RAIO_TOQUE.toPx() / (pxPorPixel * enquadramento.escala)
                            Cenas.itemTocado(itensAtuais, x, y, raio) { item, lx, ly -> alfa(imagens[item.imagem], item, lx, ly) }
                                ?.item?.let { tocar(it.id) }
                        },
                    )
                },
        ) {
            val pxPorPixel = size.width / dados.largura
            val enq = enquadramento
            withTransform({
                translate(enq.deslocX, enq.deslocY)
                scale(enq.escala, enq.escala, pivot = Offset.Zero)
            }) {
                desenharCena(
                    cena,
                    imagens,
                    cor = { m -> animacoes[m.desenho.catalogoId]?.cor?.value ?: 0f },
                    crescimento = { m -> animacoes[m.desenho.catalogoId]?.escala?.value ?: 1f },
                )
            }
            // Os marcadores ficam do mesmo tamanho com a cena ampliada.
            val raio = raioMarcador.toPx()
            val borda = bordaMarcador.toPx()
            cena.itens.filter { it.temMarcador }.forEach { m ->
                val centro = Offset(
                    m.desenho.marcadorX * pxPorPixel * enq.escala + enq.deslocX,
                    m.desenho.marcadorY * pxPorPixel * enq.escala + enq.deslocY,
                )
                desenharMarcador(centro, raio, borda)
            }
        }
        BotoesAcessiveis(cena.itens, dados.largura, { enquadramento }, onTocarItem)
    }
}

/** Alfa do recorte no ponto (lx, ly), em pixels da cena contados do canto do recorte. */
private fun alfa(imagem: ImageBitmap?, item: ItemCena, lx: Int, ly: Int): Int {
    val bitmap = imagem?.asAndroidBitmap() ?: return 0
    val bx = (lx * bitmap.width / item.largura).coerceIn(0, bitmap.width - 1)
    val by = (ly * bitmap.height / item.altura).coerceIn(0, bitmap.height - 1)
    return bitmap[bx, by] ushr 24
}

/**
 * Para o leitor de tela: cada item da casa vira um botão invisível com o nome e o estado,
 * sobre o lugar dele na cena, na ordem da lista. O desenho em si é decorativo.
 */
@Composable
private fun BotoesAcessiveis(
    itens: List<ItemCenaMontado>,
    larguraCena: Int,
    enquadramento: () -> Enquadramento,
    onTocarItem: (String) -> Unit,
) {
    Box(Modifier.fillMaxSize().semantics { isTraversalGroup = true }) {
        itens.filter { it.tocavel }.forEachIndexed { indice, m ->
            val item = m.item ?: return@forEachIndexed
            val estado = stringResource(
                when (item.situacao) {
                    Situacao.FALTA -> R.string.cena_estado_falta
                    Situacao.COMPREI -> R.string.cena_estado_comprei
                    Situacao.JA_TENHO -> R.string.cena_estado_ja_tenho
                    Situacao.NAO_PRECISO -> R.string.cena_estado_nao_preciso
                },
            )
            val descricao = stringResource(R.string.cena_item_descricao, item.nome, estado)
            Box(
                Modifier
                    .layout { medida, restricoes ->
                        // Tamanho e posição seguem a cena ampliada e arrastada.
                        val enq = enquadramento()
                        val fator = restricoes.maxWidth.toFloat() / larguraCena * enq.escala
                        val largura = (m.desenho.largura * fator).roundToInt().coerceAtLeast(1)
                        val altura = (m.desenho.altura * fator).roundToInt().coerceAtLeast(1)
                        val colocavel = medida.measure(Constraints.fixed(largura, altura))
                        layout(0, 0) {
                            colocavel.place((m.desenho.x * fator + enq.deslocX).roundToInt(), (m.desenho.y * fator + enq.deslocY).roundToInt())
                        }
                    }
                    .semantics {
                        role = Role.Button
                        contentDescription = descricao
                        traversalIndex = indice.toFloat()
                        onClick { onTocarItem(item.id); true }
                    },
            )
        }
    }
}

// --- Desenho comum à visão 3D da aba Casa e à cena do Início ---

/**
 * Imagens da cena decodificadas fora da thread da tela, todas com a mesma redução, para o fundo
 * e os recortes continuarem se encaixando. null enquanto não ficam prontas.
 */
@Composable
internal fun imagensDaCena(dados: Cena, larguraPx: Int): Map<String, ImageBitmap>? {
    var reducao = 1
    while (dados.largura / (reducao * 2) >= larguraPx) reducao *= 2
    val recursos = LocalResources.current
    val pacote = LocalContext.current.packageName
    val imagens by produceState<Map<String, ImageBitmap>?>(null, dados, reducao) {
        value = decodificarPorNome(recursos, pacote, listOf(dados.fundo) + dados.itens.map { it.imagem }, reducao)
    }
    return imagens
}

/**
 * Fundo com tudo em cinza e, por cima, cada recorte com a opacidade de cor (0 = cinza, 1 = colorido)
 * e o crescimento dele. Ocupa o tamanho inteiro do desenho.
 */
internal fun DrawScope.desenharCena(
    cena: CenaMontada,
    imagens: Map<String, ImageBitmap>,
    cor: (ItemCenaMontado) -> Float,
    crescimento: (ItemCenaMontado) -> Float = { 1f },
) {
    val dados = cena.cena
    val pxPorPixel = size.width / dados.largura
    imagens[dados.fundo]?.let { fundo ->
        drawImage(fundo, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Medium)
    }
    cena.itens.forEach { m ->
        val opacidade = cor(m)
        val imagem = imagens[m.desenho.imagem]
        if (opacidade <= 0f || imagem == null) return@forEach
        val d = m.desenho
        // Arredonda as bordas, não a largura: o recorte cai exatamente sobre a versão cinza.
        val esquerda = (d.x * pxPorPixel).roundToInt()
        val direita = ((d.x + d.largura) * pxPorPixel).roundToInt()
        val topo = (d.y * pxPorPixel).roundToInt()
        val baixo = ((d.y + d.altura) * pxPorPixel).roundToInt()
        scale(crescimento(m), pivot = Offset((esquerda + direita) / 2f, (topo + baixo) / 2f)) {
            drawImage(
                imagem,
                dstOffset = IntOffset(esquerda, topo),
                dstSize = IntSize(direita - esquerda, baixo - topo),
                alpha = opacidade,
                filterQuality = FilterQuality.Medium,
            )
        }
    }
}

/** Círculo em Cores.Acao com borda na cor do fundo. */
internal fun DrawScope.desenharMarcador(centro: Offset, raio: Float, borda: Float) {
    drawCircle(Cores.Fundo, radius = raio + borda, center = centro)
    drawCircle(Cores.Acao, radius = raio, center = centro)
}
