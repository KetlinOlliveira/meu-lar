package com.ketlinolliveira.meular.dados.selic

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/** Monta o cliente da API. Recebe o endereço para o teste apontar para um servidor falso. */
fun criarApiBancoCentral(endereco: String): ApiBancoCentral {
    val json = Json { ignoreUnknownKeys = true }
    return Retrofit.Builder()
        .baseUrl(endereco)
        .client(OkHttpClient.Builder().callTimeout(TEMPO_MAXIMO_SEGUNDOS, TimeUnit.SECONDS).build())
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()
}

private const val TEMPO_MAXIMO_SEGUNDOS = 10L

@Module
@InstallIn(SingletonComponent::class)
abstract class ModuloSelic {
    @Binds
    abstract fun repositorio(impl: RepositorioSelicBancoCentral): RepositorioSelic

    @Binds
    abstract fun memoria(impl: MemoriaSelicAparelho): MemoriaSelic

    companion object {
        @Provides
        @Singleton
        fun api(): ApiBancoCentral = criarApiBancoCentral(ApiBancoCentral.ENDERECO)
    }
}
