package com.ketlinolliveira.meular.dados.selic

import com.ketlinolliveira.meular.dominio.TaxaSelic
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

interface RepositorioSelic {
    /** A Selic mais recente, ou a última que o aparelho conhece. null se nunca conseguiu buscar. */
    suspend fun taxa(): TaxaSelic?
}

/**
 * Busca no Banco Central no máximo uma vez por dia. Sem internet, com o servidor fora do ar ou com
 * uma resposta estranha, usa a última taxa guardada; a tela sempre mostra de que dia ela é.
 */
class RepositorioSelicBancoCentral @Inject constructor(
    private val api: ApiBancoCentral,
    private val memoria: MemoriaSelic,
    private val relogio: Clock,
) : RepositorioSelic {

    override suspend fun taxa(): TaxaSelic? {
        val hoje = LocalDate.now(relogio)
        val guardada = memoria.ler()
        if (guardada != null && guardada.buscadaEm == hoje) return guardada.taxa
        val nova = buscar(hoje) ?: return guardada?.taxa
        memoria.guardar(SelicGuardada(nova, hoje))
        return nova
    }

    private suspend fun buscar(hoje: LocalDate): TaxaSelic? = try {
        val inicio = hoje.minusDays(DIAS_PARA_TRAS)
        api.selic(inicio.format(FORMATO_DATA), hoje.format(FORMATO_DATA)).lastOrNull()?.paraTaxa()
    } catch (_: IOException) {
        null // sem internet ou tempo esgotado
    } catch (_: HttpException) {
        null // o servidor respondeu com erro
    } catch (_: SerializationException) {
        null // a resposta não veio no formato esperado
    }

    private companion object {
        /** Folga para fim de semana e feriados seguidos, quando não há taxa nova. */
        const val DIAS_PARA_TRAS = 15L
    }
}
