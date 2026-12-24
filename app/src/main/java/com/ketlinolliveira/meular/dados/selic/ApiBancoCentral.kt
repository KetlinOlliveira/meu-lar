package com.ketlinolliveira.meular.dados.selic

import com.ketlinolliveira.meular.dominio.TaxaSelic
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query
import java.math.BigDecimal
import java.time.DateTimeException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * API REST de séries temporais (SGS) do Banco Central, pública e sem chave.
 * A série 1178 é a Selic efetiva de cada dia útil, em porcentagem ao ano.
 * https://dadosabertos.bcb.gov.br/dataset/1178-taxa-de-juros---selic-anualizada-base-252
 */
interface ApiBancoCentral {

    /**
     * Um valor por dia útil do período, do mais antigo para o mais novo. As datas vão em dd/MM/yyyy.
     * O atalho "/ultimos/1" não serve: em 24/12/2026 ele respondia 304, sem a taxa.
     */
    @GET("dados/serie/bcdata.sgs.1178/dados?formato=json")
    suspend fun selic(
        @Query("dataInicial") dataInicial: String,
        @Query("dataFinal") dataFinal: String,
    ): List<RespostaSelic>

    companion object {
        const val ENDERECO = "https://api.bcb.gov.br/"
    }
}

// Fora da classe de propósito: um companion privado esconderia do Retrofit o leitor de JSON que
// o @Serializable gera dentro dele.
private val LIMITE = BigDecimal(100)
internal val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Uma linha da série, como o Banco Central manda: {"data":"23/12/2026","valor":"13.65"}. */
@Serializable
data class RespostaSelic(val data: String, val valor: String) {

    /** null quando a resposta não faz sentido: melhor não mostrar do que mostrar um número errado. */
    fun paraTaxa(): TaxaSelic? {
        val porcentagem = valor.toBigDecimalOrNull() ?: return null
        if (porcentagem <= BigDecimal.ZERO || porcentagem >= LIMITE) return null
        val dia = try {
            LocalDate.parse(data, FORMATO_DATA)
        } catch (_: DateTimeException) {
            return null
        }
        return TaxaSelic(porcentagem, dia)
    }
}
