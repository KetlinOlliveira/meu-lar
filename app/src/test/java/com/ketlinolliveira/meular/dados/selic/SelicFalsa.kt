package com.ketlinolliveira.meular.dados.selic

import com.ketlinolliveira.meular.dominio.TaxaSelic

class RepositorioSelicFalso(var resposta: TaxaSelic? = null) : RepositorioSelic {
    var buscas = 0
        private set

    override suspend fun taxa(): TaxaSelic? {
        buscas++
        return resposta
    }
}

class MemoriaSelicFalsa(private var guardada: SelicGuardada? = null) : MemoriaSelic {
    override fun ler(): SelicGuardada? = guardada
    override fun guardar(selic: SelicGuardada) {
        guardada = selic
    }
}
