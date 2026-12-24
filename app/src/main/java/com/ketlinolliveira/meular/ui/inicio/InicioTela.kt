package com.ketlinolliveira.meular.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import com.ketlinolliveira.meular.ui.componentes.Mascote
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.componentes.PoseGato
import com.ketlinolliveira.meular.dominio.Previsao
import com.ketlinolliveira.meular.dominio.Total
import com.ketlinolliveira.meular.ui.casa.LinhaItem
import com.ketlinolliveira.meular.ui.casa.Mensagem
import com.ketlinolliveira.meular.ui.casa.dinheiroCurto
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.EntradaSuave
import com.ketlinolliveira.meular.ui.componentes.ImagemComodo
import com.ketlinolliveira.meular.ui.componentes.fracaoAnimada
import com.ketlinolliveira.meular.ui.componentes.valorAnimado
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.FormatoCartao
import com.ketlinolliveira.meular.ui.tema.FormatoPilula
import com.ketlinolliveira.meular.ui.tema.Medidas
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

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
                onAbrirItem = { viewModel.abrirItem(it); onAbrirCasa() },
                onAbrirComodo = { viewModel.abrirComodo(it); onAbrirCasa() },
                onInformarGuardar = onInformarGuardar,
                onAbrirJuntos = onAbrirJuntos,
            )
        }
    }
}

@Composable
private fun ConteudoInicio(
    tela: TelaInicio,
    onAbrirItem: (com.ketlinolliveira.meular.dominio.Item) -> Unit,
    onAbrirComodo: (String) -> Unit,
    onInformarGuardar: () -> Unit,
    onAbrirJuntos: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Medidas.EspacoTela),
        verticalArrangement = Arrangement.spacedBy(ESPACO_ENTRE_CARTOES),
    ) {
        item(key = "saudacao") {
            // Com tudo resolvido o gato vai dormir lá embaixo, junto do aviso: um gato por tela.
            Saudacao(tela.nome, comGato = tela.proximosPassos.isNotEmpty())
        }
        item(key = "essencial") { EntradaSuave(indice = 0) { CartaoEssencial(tela, onInformarGuardar) } }
        item(key = "casa_inteira") { EntradaSuave(indice = 1) { CartaoCasaInteira(tela) } }

        item(key = "passos_titulo") { Titulo(stringResource(R.string.inicio_proximos_passos)) }
        if (tela.proximosPassos.isEmpty()) {
            item(key = "passos_vazio") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.inicio_nada_falta),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Cores.TextoSecundario,
                        modifier = Modifier.weight(1f),
                    )
                    Mascote(PoseGato.DORMINDO, ladoDp = LADO_GATO)
                }
            }
        } else {
            itemsIndexed(tela.proximosPassos, key = { _, item -> "passo_${item.id}" }) { indice, item ->
                EntradaSuave(Modifier.animateItem(), indice = 2 + indice) { LinhaItem(item, onClick = { onAbrirItem(item) }) }
            }
        }

        item(key = "comodos_titulo") { Titulo(stringResource(R.string.inicio_comodos)) }
        item(key = "comodos") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(tela.comodos, key = { it.comodo.id }) { CartaoComodo(it, onClick = { onAbrirComodo(it.comodo.id) }) }
            }
        }

        item(key = "convite") { EntradaSuave(indice = 6) { CartaoConvite(tela.aDois, onAbrirJuntos) } }
    }
}

private val LADO_GATO = 130.dp
private val ESPACO_ENTRE_CARTOES = 16.dp

// As imagens do gato têm uns 3% de sobra transparente embaixo das patas.
private const val SOBRA_EMBAIXO = 18f / 640f

/**
 * Olá e o gato sentado à direita. O nome comprido quebra linha antes de chegar nele.
 * O gato desce o espaço entre os cartões para as patas encostarem no topo do cartão de baixo.
 */
@Composable
private fun Saudacao(nome: String?, comGato: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (nome != null) stringResource(R.string.inicio_ola_nome, nome) else stringResource(R.string.inicio_titulo),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (comGato) {
            Mascote(
                PoseGato.SENTADO,
                modifier = Modifier.offset(y = ESPACO_ENTRE_CARTOES + LADO_GATO * SOBRA_EMBAIXO),
                ladoDp = LADO_GATO,
            )
        }
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
}

/** Porcentagem montada, quanto falta do essencial e quando fica pronto. */
@Composable
private fun CartaoEssencial(tela: TelaInicio, onInformarGuardar: () -> Unit) {
    Cartao(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val porcentagem = tela.progresso.porcentagem
            val textoFinal = if (porcentagem != null) stringResource(R.string.casa_montada, porcentagem)
            else stringResource(R.string.casa_montada_sem_essenciais)
            val porcentagemExibida = valorAnimado(porcentagem ?: 0)
            Text(
                if (porcentagem != null) stringResource(R.string.casa_montada, porcentagemExibida) else textoFinal,
                style = MaterialTheme.typography.headlineSmall,
                color = Cores.Apoio,
                // O leitor de tela lê o valor final, não os números enquanto correm.
                modifier = Modifier.semantics { contentDescription = textoFinal },
            )
            if (porcentagem != null) {
                val fracao = fracaoAnimada(porcentagem / 100f)
                LinearProgressIndicator(
                    progress = { fracao },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(FormatoPilula),
                    color = Cores.Apoio,
                    trackColor = Cores.Contorno,
                    drawStopIndicator = {},
                )
                val faltaFinal = stringResource(
                    R.string.casa_falta_essencial,
                    dinheiroCurto(tela.faltaEssencial.centavos),
                    tela.progresso.resolvidos,
                    tela.progresso.validos,
                )
                Text(
                    stringResource(
                        R.string.casa_falta_essencial,
                        dinheiroCurto(valorAnimado(tela.faltaEssencial.centavos)),
                        tela.progresso.resolvidos,
                        tela.progresso.validos,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.semantics { contentDescription = faltaFinal },
                )
                TextoPrevisao(
                    previsao = tela.previsaoEssencial,
                    falta = tela.faltaEssencial,
                    guardarPorMesCentavos = tela.guardarPorMesCentavos,
                    textoPronto = R.string.inicio_essenciais_prontos,
                    textoCoberto = R.string.inicio_essenciais_cobertos,
                    textoMes = R.string.inicio_essenciais_mes,
                )
            }
            if (tela.faltaEssencial.semPreco > 0) {
                TextoSecundario(
                    pluralStringResource(R.plurals.inicio_essenciais_sem_preco, tela.faltaEssencial.semPreco, tela.faltaEssencial.semPreco),
                )
            }
            if (tela.guardarPorMesCentavos == null && porcentagem != null) {
                TextoSecundario(stringResource(R.string.inicio_convite_guardar))
                BotaoSecundario(stringResource(R.string.inicio_informar_guardar), onClick = onInformarGuardar)
            }
        }
    }
}

/** Já gasto, quanto falta e quando a casa inteira fica pronta. */
@Composable
private fun CartaoCasaInteira(tela: TelaInicio) {
    Cartao(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.inicio_casa_inteira), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Valor(stringResource(R.string.inicio_ja_gasto), tela.jaGasto.centavos, Modifier.weight(1f))
                Valor(stringResource(R.string.inicio_falta), tela.faltaCasaInteira.centavos, Modifier.weight(1f))
            }
            TextoPrevisao(
                previsao = tela.previsaoCasaInteira,
                falta = tela.faltaCasaInteira,
                guardarPorMesCentavos = tela.guardarPorMesCentavos,
                textoPronto = R.string.inicio_casa_pronta,
                textoCoberto = R.string.inicio_casa_coberta,
                textoMes = R.string.inicio_casa_mes,
            )
            if (tela.semPrecoCasaInteira > 0) {
                TextoSecundario(
                    pluralStringResource(R.plurals.inicio_total_parcial, tela.semPrecoCasaInteira, tela.semPrecoCasaInteira),
                )
            }
            if (tela.estimativaNacional) TextoSecundario(stringResource(R.string.casa_estimativa_nacional))
        }
    }
}

@Composable
private fun Valor(rotulo: String, centavos: Long, modifier: Modifier) {
    Column(modifier) {
        Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
        val final = dinheiroCurto(centavos)
        Text(
            dinheiroCurto(valorAnimado(centavos)),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { contentDescription = final },
        )
    }
}

/**
 * Uma frase sobre quando fica pronto. Sem valor por mês não diz nada (o cartão do essencial convida a informar).
 * Já pronto, já coberto pelo guardado, ou "Com R$ 900 por mês, ... em julho de 2027".
 */
@Composable
private fun TextoPrevisao(
    previsao: Previsao,
    falta: Total,
    guardarPorMesCentavos: Long?,
    textoPronto: Int,
    textoCoberto: Int,
    textoMes: Int,
) {
    val texto = when {
        falta.centavos == 0L && falta.semPreco == 0 -> stringResource(textoPronto)
        previsao !is Previsao.EmMeses || guardarPorMesCentavos == null -> null
        previsao.meses == 0 -> stringResource(textoCoberto)
        else -> stringResource(textoMes, dinheiroCurto(guardarPorMesCentavos), mesPorExtenso(previsao.mes))
    }
    if (texto != null) Text(texto, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun TextoSecundario(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSecundario)
}

private val FORMATO_MES = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

/** "julho de 2027". */
internal fun mesPorExtenso(mes: YearMonth): String = mes.format(FORMATO_MES)

@Composable
private fun CartaoComodo(comodo: ComodoInicio, onClick: () -> Unit) {
    val porcentagem = comodo.progresso.porcentagem
    val textoPorcentagem = if (porcentagem != null) stringResource(R.string.inicio_comodo_porcentagem, porcentagem)
    else stringResource(R.string.inicio_comodo_sem_itens)
    val descricao = stringResource(R.string.inicio_comodo_descricao, comodo.comodo.nome, textoPorcentagem)
    Surface(
        onClick = onClick,
        modifier = Modifier.width(140.dp).clearAndSetSemantics { contentDescription = descricao },
        shape = FormatoCartao,
        color = Cores.Cartao,
        contentColor = Cores.Texto,
    ) {
        Column {
            ImagemComodo(comodo.comodo.tipo, Modifier.fillMaxWidth().height(100.dp).padding(top = 6.dp))
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(comodo.comodo.nome, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                Text(textoPorcentagem, style = MaterialTheme.typography.labelLarge, color = Cores.Apoio)
            }
        }
    }
}

/** Convidar o parceiro chega numa etapa futura. */
/** Convidar quem vai morar junto, ou, já a dois, o lembrete de que vocês planejam juntos. */
@Composable
private fun CartaoConvite(aDois: Boolean, onAbrir: () -> Unit) {
    Cartao(modifier = Modifier.fillMaxWidth(), onClick = onAbrir) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.ic_pessoas), contentDescription = null, tint = Cores.Apoio)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(if (aDois) R.string.inicio_juntos_titulo else R.string.inicio_convite_titulo),
                    style = MaterialTheme.typography.titleMedium,
                )
                TextoSecundario(stringResource(if (aDois) R.string.inicio_juntos_texto else R.string.inicio_convite_texto))
            }
            if (!aDois) {
                Surface(shape = FormatoPilula, color = Cores.Acao, contentColor = Cores.TextoSobreAcao) {
                    Text(
                        stringResource(R.string.inicio_convite_abrir),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
