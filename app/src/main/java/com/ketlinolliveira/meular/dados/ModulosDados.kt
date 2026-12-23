package com.ketlinolliveira.meular.dados

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Ensina o Hilt a entregar o Firebase. O cache offline do Firestore já vem ligado no Android. */
@Module
@InstallIn(SingletonComponent::class)
object ModuloFirebase {
    @Provides
    @Singleton
    fun auth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        useAppLanguage() // e-mail de recuperação no idioma do celular
    }

    @Provides
    @Singleton
    fun firestore(): FirebaseFirestore = FirebaseFirestore.getInstance()
}

/** Quem pede RepositorioConta recebe a versão com Firebase. Nos testes, entra uma falsa. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ModuloRepositorios {
    @Binds
    abstract fun repositorioConta(impl: RepositorioContaFirebase): RepositorioConta
}
