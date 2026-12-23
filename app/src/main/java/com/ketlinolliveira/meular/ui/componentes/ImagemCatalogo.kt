package com.ketlinolliveira.meular.ui.componentes

import android.annotation.SuppressLint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.ui.tema.Cores

/**
 * Imagem de um item do catálogo: res/drawable-nodpi/item_{id}.
 * Enquanto a imagem não existir, aparece um substituto neutro.
 * As imagens são decorativas: o nome ao lado já diz o que é.
 */
@Composable
fun ImagemItem(catalogoId: String?, modifier: Modifier = Modifier) {
    ImagemOuSubstituto(catalogoId?.let { "item_$it" }, modifier)
}

/** Imagem de um cômodo: res/drawable-nodpi/comodo_{tipo}, ou o substituto neutro. */
@Composable
fun ImagemComodo(tipo: String, modifier: Modifier = Modifier) {
    ImagemOuSubstituto("comodo_$tipo", modifier)
}

@Composable
private fun ImagemOuSubstituto(nome: String?, modifier: Modifier) {
    val id = idDrawable(nome)
    Box(modifier.background(Cores.Fundo), contentAlignment = Alignment.Center) {
        if (id != 0) {
            Image(painterResource(id), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(painterResource(R.drawable.ic_casa), contentDescription = null, tint = Cores.Contorno, modifier = Modifier.size(36.dp))
        }
    }
}

/**
 * Procura o drawable pelo nome. Assim, basta colocar item_{id}.png na pasta para a imagem aparecer,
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
