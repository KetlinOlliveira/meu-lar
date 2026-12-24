package com.ketlinolliveira.meular.dados.catalogo

import com.ketlinolliveira.meular.dominio.Cena
import java.io.File

/** As cenas de verdade, lidas da pasta assets/cenas. O teste de unidade roda a partir da pasta app/. */
val cenasReais: Map<String, Cena> by lazy {
    File("src/main/assets/cenas").listFiles { f -> f.extension == "json" }.orEmpty()
        .map { LeitorCenas.ler(it.readText(Charsets.UTF_8)) }
        .associateBy { it.comodo }
}

class RepositorioCenasFalso(private val cenas: Map<String, Cena> = cenasReais) : RepositorioCenas {
    override suspend fun cenas(): Map<String, Cena> = cenas
}
