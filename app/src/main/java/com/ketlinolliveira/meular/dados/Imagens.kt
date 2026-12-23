package com.ketlinolliveira.meular.dados

import android.annotation.SuppressLint
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Diz se uma imagem existe em res/drawable-nodpi, pelo nome do arquivo sem extensão. */
interface Imagens {
    fun existe(nome: String): Boolean
}

@Singleton
class ImagensApp @Inject constructor(
    @param:ApplicationContext private val contexto: Context,
) : Imagens {
    // As imagens são achadas pelo nome, como em ImagemCatalogo; res/raw/keep.xml segura elas no release.
    @SuppressLint("DiscouragedApi")
    override fun existe(nome: String): Boolean =
        contexto.resources.getIdentifier(nome, "drawable", contexto.packageName) != 0
}
