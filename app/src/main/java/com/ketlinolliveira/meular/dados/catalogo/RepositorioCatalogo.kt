package com.ketlinolliveira.meular.dados.catalogo

import android.content.Context
import com.ketlinolliveira.meular.dominio.Catalogo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Catálogo de itens. Interface para os testes poderem entregar um catálogo sem Android. */
interface RepositorioCatalogo {
    suspend fun catalogo(): Catalogo
}

/** Lê app/src/main/assets/catalogo.json uma vez e guarda na memória. */
@Singleton
class RepositorioCatalogoAssets @Inject constructor(
    @param:ApplicationContext private val contexto: Context,
) : RepositorioCatalogo {
    private val trava = Mutex()
    private var emMemoria: Catalogo? = null

    override suspend fun catalogo(): Catalogo = trava.withLock {
        emMemoria ?: withContext(Dispatchers.IO) {
            val texto = contexto.assets.open(ARQUIVO).bufferedReader(Charsets.UTF_8).use { it.readText() }
            LeitorCatalogo.ler(texto)
        }.also { emMemoria = it }
    }

    private companion object {
        const val ARQUIVO = "catalogo.json"
    }
}
