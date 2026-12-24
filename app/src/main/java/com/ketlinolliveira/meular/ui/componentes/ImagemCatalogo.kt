package com.ketlinolliveira.meular.ui.componentes

import android.annotation.SuppressLint
import android.content.res.Resources
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.tema.Cores
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Imagem de um item do catálogo: res/drawable-nodpi/item_{id}.
 * Enquanto a imagem não existir, aparece um substituto neutro.
 * As imagens são decorativas: o nome ao lado já diz o que é.
 * ladoDp é o maior lado em que a imagem aparece, para decodificar só o tamanho necessário.
 */
@Composable
fun ImagemItem(catalogoId: String?, modifier: Modifier = Modifier, ladoDp: Dp = 140.dp) {
    ImagemOuSubstituto(catalogoId?.let { "item_$it" }, ladoDp, modifier)
}

/** Imagem de um cômodo: res/drawable-nodpi/comodo_{tipo}, ou o substituto neutro. */
@Composable
fun ImagemComodo(tipo: String, modifier: Modifier = Modifier, ladoDp: Dp = 140.dp) {
    ImagemOuSubstituto("comodo_$tipo", ladoDp, modifier)
}

/** Imagem geral do app: res/drawable-nodpi/geral_{id}, como geral_presente. */
@Composable
fun ImagemGeral(id: String, modifier: Modifier = Modifier, ladoDp: Dp = 140.dp) {
    ImagemOuSubstituto("geral_$id", ladoDp, modifier)
}

/** Quanto a imagem ocupa do quadro: um pouco menor, para sobrar uma folga em volta e nada encostar na borda. */
private const val ESCALA_IMAGEM = 0.9f

/**
 * Sem fundo próprio: as imagens têm fundo transparente e aparecem sobre o cartão ou a tela.
 * Fit mostra a imagem inteira no quadro, sem cortar, mesmo quando o quadro é mais largo que alto.
 */
@Composable
private fun ImagemOuSubstituto(nome: String?, ladoDp: Dp, modifier: Modifier) {
    val id = idDrawable(nome)
    Box(modifier, contentAlignment = Alignment.Center) {
        if (id != 0) {
            val ladoPx = with(LocalDensity.current) { ladoDp.roundToPx() }
            val imagem = imagemReduzida(id, ladoPx)
            // Até decodificar (poucos milissegundos), fica só o fundo do quadro.
            if (imagem != null) {
                Image(
                    imagem,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        scaleX = ESCALA_IMAGEM
                        scaleY = ESCALA_IMAGEM
                    },
                )
            }
        } else {
            Icon(painterResource(R.drawable.ic_casa), contentDescription = null, tint = Cores.Contorno, modifier = Modifier.size(36.dp))
        }
    }
}

/**
 * As imagens têm 512 ou 768 px e aparecem com 56 dp na lista. Decodificar inteiras, na thread da tela,
 * travava a rolagem. Aqui elas são reduzidas na leitura e decodificadas fora da thread da tela,
 * e as já prontas ficam guardadas para voltarem na hora.
 */
@Composable
internal fun imagemReduzida(id: Int, ladoPx: Int): ImageBitmap? {
    val recursos = LocalResources.current
    val chave = "$id:$ladoPx"
    val imagem by produceState(initialValue = CacheImagens.cache.get(chave), chave) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { decodificar(recursos, id, ladoPx) }?.also { CacheImagens.cache.put(chave, it) }
        }
    }
    return imagem
}

private fun decodificar(recursos: Resources, id: Int, ladoPx: Int): ImageBitmap? {
    val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(recursos, id, medidas)
    var reducao = 1
    // inSampleSize só reduz em potências de 2; para quando mais uma redução ficaria menor que o pedido.
    while (medidas.outWidth / (reducao * 2) >= ladoPx && medidas.outHeight / (reducao * 2) >= ladoPx) reducao *= 2
    val opcoes = BitmapFactory.Options().apply { inSampleSize = reducao }
    return BitmapFactory.decodeResource(recursos, id, opcoes)?.asImageBitmap()
}

/**
 * Decodifica as imagens da cena 3D pelo nome, fora da thread da tela, todas com a mesma redução:
 * assim o fundo e os recortes continuam encaixando. Devolve null se alguma não existir.
 * Fica aqui para a busca pelo nome (getIdentifier) morar num lugar só.
 */
@SuppressLint("DiscouragedApi")
internal suspend fun decodificarPorNome(recursos: Resources, pacote: String, nomes: List<String>, reducao: Int): Map<String, ImageBitmap>? =
    withContext(Dispatchers.IO) {
        val opcoes = BitmapFactory.Options().apply { inSampleSize = reducao }
        val imagens = mutableMapOf<String, ImageBitmap>()
        for (nome in nomes) {
            val chave = "$nome:/$reducao"
            val imagem = CacheImagens.cache.get(chave) ?: run {
                val id = recursos.getIdentifier(nome, "drawable", pacote)
                if (id == 0) return@withContext null
                BitmapFactory.decodeResource(recursos, id, opcoes)?.asImageBitmap()?.also { CacheImagens.cache.put(chave, it) }
            } ?: return@withContext null
            imagens[nome] = imagem
        }
        imagens
    }

private object CacheImagens {
    // Até 1/8 da memória que o app pode usar, contada em KB.
    private val limiteKb = (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()
    val cache = object : LruCache<String, ImageBitmap>(limiteKb) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4 / 1024
    }
}

/**
 * Procura o drawable pelo nome. Assim, basta colocar item_{id}.webp na pasta para a imagem aparecer,
 * sem mexer no código. Devolve 0 quando não existe.
 */
@SuppressLint("DiscouragedApi")
@Composable
private fun idDrawable(nome: String?): Int {
    val recursos = LocalResources.current
    val pacote = LocalContext.current.packageName
    return remember(nome, recursos) {
        if (nome == null) 0 else recursos.getIdentifier(nome, "drawable", pacote)
    }
}
