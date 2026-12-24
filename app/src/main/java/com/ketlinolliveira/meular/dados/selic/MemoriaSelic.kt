package com.ketlinolliveira.meular.dados.selic

import android.content.Context
import androidx.core.content.edit
import com.ketlinolliveira.meular.dominio.TaxaSelic
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class SelicGuardada(val taxa: TaxaSelic, val buscadaEm: LocalDate)

/** A última Selic buscada. Fica só neste aparelho: não é dado da casa, então não vai para o Firestore. */
interface MemoriaSelic {
    fun ler(): SelicGuardada?
    fun guardar(selic: SelicGuardada)
}

@Singleton
class MemoriaSelicAparelho @Inject constructor(@ApplicationContext contexto: Context) : MemoriaSelic {
    private val preferencias = contexto.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE)

    override fun ler(): SelicGuardada? {
        val valor = preferencias.getString(VALOR, null)?.toBigDecimalOrNull() ?: return null
        if (!preferencias.contains(DATA) || !preferencias.contains(BUSCADA_EM)) return null
        return SelicGuardada(
            taxa = TaxaSelic(valor, LocalDate.ofEpochDay(preferencias.getLong(DATA, 0))),
            buscadaEm = LocalDate.ofEpochDay(preferencias.getLong(BUSCADA_EM, 0)),
        )
    }

    override fun guardar(selic: SelicGuardada) {
        preferencias.edit {
            putString(VALOR, selic.taxa.porcentagemAoAno.toPlainString())
            putLong(DATA, selic.taxa.data.toEpochDay())
            putLong(BUSCADA_EM, selic.buscadaEm.toEpochDay())
        }
    }

    private companion object {
        const val ARQUIVO = "selic"
        const val VALOR = "valor"
        const val DATA = "data"
        const val BUSCADA_EM = "buscada_em"
    }
}
