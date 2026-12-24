package com.ketlinolliveira.meular.dados.catalogo

import android.content.Context
import com.ketlinolliveira.meular.dominio.Cena
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Cenas 3D dos cômodos, pela chave Comodo.tipo. Interface para os testes entregarem cenas sem Android. */
interface RepositorioCenas {
    /** Todas as cenas que existem. Cômodo sem arquivo simplesmente não aparece no mapa. */
    suspend fun cenas(): Map<String, Cena>
}

/** Lê app/src/main/assets/cenas/ uma vez e guarda na memória. Cômodo novo entra só com arquivos. */
@Singleton
class RepositorioCenasAssets @Inject constructor(
    @param:ApplicationContext private val contexto: Context,
) : RepositorioCenas {
    private val trava = Mutex()
    private var emMemoria: Map<String, Cena>? = null

    override suspend fun cenas(): Map<String, Cena> = trava.withLock {
        emMemoria ?: withContext(Dispatchers.IO) {
            contexto.assets.list(PASTA).orEmpty()
                .filter { it.endsWith(".json") }
                .map { arquivo ->
                    val texto = contexto.assets.open("$PASTA/$arquivo").bufferedReader(Charsets.UTF_8).use { it.readText() }
                    LeitorCenas.ler(texto)
                }
                .associateBy { it.comodo }
        }.also { emMemoria = it }
    }

    private companion object {
        const val PASTA = "cenas"
    }
}
