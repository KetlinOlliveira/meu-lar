package com.ketlinolliveira.meular.dominio

import com.ketlinolliveira.meular.dados.catalogo.LeitorCatalogo
import java.io.File

/** O catálogo de verdade, lido do assets. O teste de unidade roda a partir da pasta app/. */
val catalogoReal: Catalogo by lazy {
    LeitorCatalogo.ler(File("src/main/assets/catalogo.json").readText(Charsets.UTF_8))
}

fun imovel(
    quartos: Int = 1,
    banheiros: Int = 1,
    usoQuartos: List<UsoQuarto> = emptyList(),
    tipo: TipoImovel = TipoImovel.APARTAMENTO,
    mobilia: Mobilia = Mobilia.VAZIO,
) = Imovel(Pretende.ALUGAR, tipo, mobilia, quartos, banheiros, usoQuartos)
