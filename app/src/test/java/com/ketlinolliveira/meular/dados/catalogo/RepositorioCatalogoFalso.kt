package com.ketlinolliveira.meular.dados.catalogo

import com.ketlinolliveira.meular.dominio.Catalogo
import com.ketlinolliveira.meular.dominio.catalogoReal

/** Entrega o catálogo de verdade, lido do arquivo, sem precisar do Android. */
class RepositorioCatalogoFalso(private val catalogo: Catalogo = catalogoReal) : RepositorioCatalogo {
    override suspend fun catalogo(): Catalogo = catalogo
}
