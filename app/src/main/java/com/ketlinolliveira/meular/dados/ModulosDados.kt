package com.ketlinolliveira.meular.dados

import com.google.firebase.auth.FirebaseAuth
import com.ketlinolliveira.meular.BuildConfig
import com.google.firebase.firestore.FirebaseFirestore
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogo
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCatalogoAssets
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCenas
import com.ketlinolliveira.meular.dados.catalogo.RepositorioCenasAssets
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

/** Ensina o Hilt a entregar o Firebase. O cache offline do Firestore já vem ligado no Android. */
@Module
@InstallIn(SingletonComponent::class)
object ModuloFirebase {
    @Provides
    @Singleton
    fun auth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        if (BuildConfig.USAR_EMULADOR) useEmulator(HOST_EMULADOR, PORTA_AUTH)
        useAppLanguage() // e-mail de recuperação no idioma do celular
    }

    @Provides
    @Singleton
    fun firestore(): FirebaseFirestore = FirebaseFirestore.getInstance().apply {
        if (BuildConfig.USAR_EMULADOR) useEmulator(HOST_EMULADOR, PORTA_FIRESTORE)
    }

    /** Relógio do aparelho. Nos testes entra um relógio parado. */
    @Provides
    fun relogio(): Clock = Clock.systemDefaultZone()

    // 10.0.2.2 é o computador, visto de dentro do emulador do Android.
    private const val HOST_EMULADOR = "10.0.2.2"
    private const val PORTA_AUTH = 9099
    private const val PORTA_FIRESTORE = 8080
}

/** Quem pede um repositório recebe a versão de verdade. Nos testes, entra uma falsa. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ModuloRepositorios {
    @Binds
    abstract fun repositorioConta(impl: RepositorioContaFirebase): RepositorioConta

    @Binds
    abstract fun repositorioCasa(impl: RepositorioCasaFirebase): RepositorioCasa

    @Binds
    abstract fun repositorioCofrinho(impl: RepositorioCofrinhoFirebase): RepositorioCofrinho

    @Binds
    abstract fun repositorioLista(impl: RepositorioListaFirebase): RepositorioLista

    @Binds
    abstract fun repositorioMembros(impl: RepositorioMembrosFirebase): RepositorioMembros

    @Binds
    abstract fun convitePendente(impl: ConvitePendenteAparelho): ConvitePendente

    @Binds
    abstract fun preferenciaDica(impl: PreferenciaDicaAparelho): PreferenciaDica

    @Binds
    abstract fun imagens(impl: ImagensApp): Imagens

    @Binds
    abstract fun repositorioCatalogo(impl: RepositorioCatalogoAssets): RepositorioCatalogo

    @Binds
    abstract fun repositorioCenas(impl: RepositorioCenasAssets): RepositorioCenas
}
