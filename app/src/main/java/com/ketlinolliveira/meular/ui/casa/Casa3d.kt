package com.ketlinolliveira.meular.ui.casa

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.CenaMontada
import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Item
import com.ketlinolliveira.meular.dominio.ResumoComodo
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.ImagemComodo
import com.ketlinolliveira.meular.ui.componentes.ImagemItem
import com.ketlinolliveira.meular.ui.componentes.Movimento
import com.ketlinolliveira.meular.ui.componentes.aparencia
import com.ketlinolliveira.meular.ui.componentes.dinheiroCurto
import com.ketlinolliveira.meular.ui.componentes.fracaoAnimada
import com.ketlinolliveira.meular.ui.componentes.valorAnimado
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas
import com.ketlinolliveira.meular.ui.tema.animacoesDesligadas

/** Com mais cômodos que isso, os pontos viram "3 de 11". */
private const val MAXIMO_DE_PONTOS = 8

/** As cenas têm todas 1196 × 1068: o cômodo sem cena reserva o mesmo espaço, para nada pular ao trocar. */
private const val PROPORCAO_SEM_CENA = 1196f / 1068f

/** O que muda junto quando a pessoa troca de cômodo: esmaece tudo de uma vez. */
private data class VistaDoComodo(
    val comodo: Comodo,
    val resumo: ResumoComodo,
    val cena: CenaMontada?,
    val fila: List<Item>,
)

/**
 * Casa em 3D, no lugar da lista da aba Casa. Setas passam por todos os cômodos e dão a volta.
 * Os números são do cômodo inteiro, os mesmos do cabeçalho da lista.
 */
@Composable
internal fun Casa3d(
    tela: TelaCasa,
    onVoltar: () -> Unit,
    onIrPara: (passo: Int) -> Unit,
    onTocarItem: (String) -> Unit,
) {
    val comodo = tela.comodoAberto ?: return
    val resumo = tela.resumoAberto ?: return
    val semAnimacao = animacoesDesligadas()
    val painelAberto = tela.itemAberto != null
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVoltar) {
                Icon(painterResource(R.drawable.ic_voltar), contentDescription = stringResource(R.string.cena_ver_lista))
            }
            Text(stringResource(R.string.cena_titulo), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        }
        SeletorDeComodo(
            comodos = tela.comodos,
            atual = comodo,
            porcentagem = resumo.progresso.porcentagem,
            onIrPara = onIrPara,
        )
        AnimatedContent(
            targetState = VistaDoComodo(comodo, resumo, tela.cenaAberta, tela.filaDoComodo),
            contentKey = { it.comodo.id },
            transitionSpec = {
                val duracao = if (semAnimacao) 0 else Movimento.MEDIO
                fadeIn(tween(duracao)) togetherWith fadeOut(tween(duracao))
            },
            label = "comodo",
        ) { vista ->
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (vista.cena != null) {
                    CenaComodo(vista.cena, painelAberto, onTocarItem, Modifier.fillMaxWidth())
                } else {
                    // Cômodo criado pela pessoa: a imagem grande dele, no mesmo espaço da cena.
                    ImagemComodo(
                        vista.comodo.tipo,
                        Modifier.fillMaxWidth().aspectRatio(PROPORCAO_SEM_CENA).padding(horizontal = Medidas.EspacoTela),
                        ladoDp = 360.dp,
                    )
                }
                Box(Modifier.padding(horizontal = Medidas.EspacoTela)) { CartaoNumeros(vista.resumo) }
                if (vista.fila.isNotEmpty()) FilaDoComodo(vista.fila, onTocarItem)
                if (vista.cena?.temAusentes == true) {
                    Text(
                        stringResource(R.string.cena_itens_novos),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Cores.Importante,
                        modifier = Modifier.padding(horizontal = Medidas.EspacoTela),
                    )
                }
            }
        }
    }
}

/** Setas redondas nas pontas; no meio, o nome, a porcentagem e um ponto por cômodo. */
@Composable
private fun SeletorDeComodo(comodos: List<Comodo>, atual: Comodo, porcentagem: Int?, onIrPara: (Int) -> Unit) {
    val varios = comodos.size > 1
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Medidas.EspacoTela),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (varios) BotaoSeta(R.drawable.ic_anterior, stringResource(R.string.cena_comodo_anterior)) { onIrPara(-1) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val textoPorcentagem = porcentagem?.let { stringResource(R.string.cena_porcentagem, it) }
            val anuncio = porcentagem?.let { stringResource(R.string.cena_anuncio, atual.nome, it) } ?: atual.nome
            Text(
                buildAnnotatedString {
                    append(atual.nome)
                    if (textoPorcentagem != null) {
                        append(' ')
                        withStyle(SpanStyle(color = Cores.Apoio)) { append(textoPorcentagem) }
                    }
                },
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                // Ao trocar de cômodo, o leitor de tela anuncia o nome e a porcentagem.
                modifier = Modifier.semantics {
                    contentDescription = anuncio
                    liveRegion = LiveRegionMode.Polite
                },
            )
            if (varios) {
                val indice = comodos.indexOfFirst { it.id == atual.id }
                if (comodos.size > MAXIMO_DE_PONTOS) {
                    Text(
                        stringResource(R.string.cena_posicao, indice + 1, comodos.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Cores.TextoSecundario,
                    )
                } else {
                    // O nome já foi anunciado: os pontos são só desenho.
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        comodos.forEachIndexed { i, _ ->
                            Box(
                                Modifier
                                    .size(width = if (i == indice) 18.dp else 6.dp, height = 6.dp)
                                    .background(if (i == indice) Cores.Acao else Cores.Contorno, FormatoPilula),
                            )
                        }
                    }
                }
            }
        }
        if (varios) BotaoSeta(R.drawable.ic_proximo, stringResource(R.string.cena_comodo_proximo)) { onIrPara(1) }
    }
}

@Composable
private fun BotaoSeta(icone: Int, descricao: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = Cores.Cartao, modifier = Modifier.size(52.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(icone), contentDescription = descricao, tint = Cores.Texto)
        }
    }
}

/** "3 de 12 itens" e "R$ 3.460 falta", com a barra embaixo. Sem nada em falta, "Completo!". */
@Composable
private fun CartaoNumeros(resumo: ResumoComodo) {
    val progresso = resumo.progresso
    val completo = resumo.emFalta == 0
    Cartao(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                Numero(
                    valor = stringResource(R.string.cena_contagem_curta, progresso.resolvidos, progresso.validos),
                    rotulo = pluralStringResource(R.plurals.cena_itens, progresso.validos),
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 4.dp).background(Cores.Contorno))
                if (completo) {
                    Numero(
                        valor = stringResource(R.string.cena_completo),
                        rotulo = stringResource(R.string.casa_comodo_nada_falta),
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    val semPreco = resumo.falta.semPreco
                    Numero(
                        valor = dinheiroCurto(valorAnimado(resumo.falta.centavos)),
                        valorFalado = dinheiroCurto(resumo.falta.centavos),
                        rotulo = if (semPreco > 0) pluralStringResource(R.plurals.cena_falta_sem_preco, semPreco, semPreco)
                        else stringResource(R.string.cena_falta),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            val alvo = if (progresso.validos == 0) 0f else progresso.resolvidos.toFloat() / progresso.validos
            val fracao = fracaoAnimada(alvo)
            Box(Modifier.fillMaxWidth().height(8.dp).clip(FormatoPilula).background(Cores.Contorno)) {
                Box(Modifier.fillMaxWidth(fracao).fillMaxHeight().background(Cores.Apoio, FormatoPilula))
            }
        }
    }
}

@Composable
private fun Numero(valor: String, rotulo: String, modifier: Modifier, valorFalado: String = valor) {
    Column(
        modifier.padding(horizontal = 8.dp).clearAndSetSemantics { contentDescription = "$valorFalado $rotulo" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(valor, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario, textAlign = TextAlign.Center)
    }
}

/** Fila deitada: o que falta na ordem de compra, depois os resolvidos. */
@Composable
private fun FilaDoComodo(itens: List<Item>, onTocarItem: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.cena_fila_titulo),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = Medidas.EspacoTela).semantics { heading() },
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = Medidas.EspacoTela),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(itens, key = { it.id }) { item -> CartaoDaFila(item) { onTocarItem(item.id) } }
        }
    }
}

@Composable
private fun CartaoDaFila(item: Item, onClick: () -> Unit) {
    val aparencia = item.prioridade.aparencia
    val (preco, precoFalado) = precoOuSituacao(item)
    val resolvido = item.situacao.resolvido
    val descricao = if (resolvido) "${item.nome}, $precoFalado"
    else "${item.nome}, ${stringResource(aparencia.nome)}, $precoFalado"
    Surface(
        onClick = onClick,
        shape = FormatoCartao,
        color = Cores.Cartao,
        modifier = Modifier
            .width(112.dp)
            .heightIn(min = Medidas.ToqueMinimo)
            .semantics { contentDescription = descricao },
    ) {
        // A descrição do cartão já diz tudo: o que está dentro não é lido de novo.
        Box(Modifier.clearAndSetSemantics {}) {
            Icon(
                painterResource(aparencia.icone),
                contentDescription = null,
                tint = aparencia.cor,
                modifier = Modifier.padding(10.dp).size(16.dp),
            )
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ImagemItem(item.catalogoId, Modifier.size(60.dp), ladoDp = 60.dp)
                Text(
                    item.nome,
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    preco,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (resolvido) Cores.Apoio else Cores.TextoSecundario,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** "~R$ 270" na estimativa, o preço editado sem "~", "Sem preço"; resolvido diz "Comprei" ou "Já tenho". */
@Composable
private fun precoOuSituacao(item: Item): Pair<String, String> {
    val editado = item.precoEditadoCentavos
    val estimado = item.precoEstimadoCentavos
    return when {
        item.situacao == Situacao.COMPREI -> stringResource(R.string.casa_situacao_comprei).let { it to it }
        item.situacao == Situacao.JA_TENHO -> stringResource(R.string.casa_situacao_ja_tenho).let { it to it }
        editado != null -> dinheiroCurto(editado).let { it to it }
        estimado != null -> stringResource(R.string.cena_preco_estimado, dinheiroCurto(estimado)) to
            stringResource(R.string.casa_cerca_de, dinheiroCurto(estimado))
        else -> stringResource(R.string.cena_sem_preco).let { it to it }
    }
}

/**
 * Cartão "Ver em 3D", entre o cabeçalho do cômodo e os filtros. A imagem do cômodo passa um pouco
 * da borda de cima; em tela estreita ou fonte grande ela encolhe antes de o texto cortar.
 */
@Composable
internal fun CartaoVerEm3d(tipoComodo: String, onClick: () -> Unit) {
    val titulo = stringResource(R.string.cena_ver)
    val subtitulo = stringResource(R.string.cena_ver_texto)
    val estiloTitulo = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    val estiloSubtitulo = MaterialTheme.typography.bodyLarge
    val medidor = rememberTextMeasurer()
    val densidade = LocalDensity.current
    // Largura do texto mais comprido, já com o tamanho de fonte do sistema.
    val larguraTexto = remember(titulo, subtitulo, estiloSubtitulo, densidade) {
        val px = maxOf(
            medidor.measure(titulo, estiloTitulo, maxLines = 1).size.width,
            medidor.measure(subtitulo, estiloSubtitulo, maxLines = 1).size.width,
        )
        with(densidade) { px.toDp() }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Ícone e texto ficam inteiros; o que sobrar vai para a imagem, até 146 dp.
        val ladoImagem = (maxWidth - ESPACO_FIXO - larguraTexto).coerceIn(0.dp, LADO_IMAGEM_3D)
        Box(Modifier.fillMaxWidth().padding(top = SOBRA_EM_CIMA)) {
            Surface(
                onClick = onClick,
                shape = FormatoCartao3d,
                color = Cores.Acao,
                modifier = Modifier.fillMaxWidth().heightIn(min = 104.dp),
            ) {
                Row(
                    Modifier
                        .background(Brush.horizontalGradient(listOf(Cores.Acao, Cores.AcaoClara)))
                        .padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = ladoImagem),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(Modifier.size(48.dp).background(Cores.Fundo, FormatoQuadradoIcone), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_cubo), contentDescription = null, tint = Cores.Acao, modifier = Modifier.size(26.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(titulo, style = estiloTitulo, color = Cores.TextoSobreAcao)
                        Text(subtitulo, style = estiloSubtitulo, color = Cores.TextoSobreAcao)
                    }
                }
            }
        }
        if (ladoImagem >= LADO_MINIMO_IMAGEM) {
            ImagemComodo(
                tipoComodo,
                Modifier.align(Alignment.TopEnd).padding(end = 4.dp).size(ladoImagem, minOf(ladoImagem, ALTURA_IMAGEM_3D)),
                ladoDp = LADO_IMAGEM_3D,
            )
        }
    }
}

private val LADO_IMAGEM_3D = 146.dp
/** A imagem ocupa a altura do cartão mais a sobra de cima. */
private val ALTURA_IMAGEM_3D = 126.dp
private val LADO_MINIMO_IMAGEM = 72.dp
/** Margem, quadrado do ícone e espaços em volta do texto: 16 + 48 + 14 + 8. */
private val ESPACO_FIXO = 86.dp
private val SOBRA_EM_CIMA = 22.dp
private val FormatoCartao3d = RoundedCornerShape(24.dp)
private val FormatoQuadradoIcone = RoundedCornerShape(14.dp)
