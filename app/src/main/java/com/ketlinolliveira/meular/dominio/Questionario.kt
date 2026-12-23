package com.ketlinolliveira.meular.dominio

/** Limites do questionário. As regras do Firestore conferem os mesmos números. */
object LimitesImovel {
    const val QUARTOS_MIN = 1
    const val QUARTOS_MAX = 6
    const val BANHEIROS_MIN = 1
    const val BANHEIROS_MAX = 5
}

/** Os 27 estados, na ordem alfabética do nome. */
enum class Uf(val nome: String) {
    AC("Acre"),
    AL("Alagoas"),
    AP("Amapá"),
    AM("Amazonas"),
    BA("Bahia"),
    CE("Ceará"),
    DF("Distrito Federal"),
    ES("Espírito Santo"),
    GO("Goiás"),
    MA("Maranhão"),
    MT("Mato Grosso"),
    MS("Mato Grosso do Sul"),
    MG("Minas Gerais"),
    PA("Pará"),
    PB("Paraíba"),
    PR("Paraná"),
    PE("Pernambuco"),
    PI("Piauí"),
    RJ("Rio de Janeiro"),
    RN("Rio Grande do Norte"),
    RS("Rio Grande do Sul"),
    RO("Rondônia"),
    RR("Roraima"),
    SC("Santa Catarina"),
    SP("São Paulo"),
    SE("Sergipe"),
    TO("Tocantins"),
}

object PlanoInicial {

    /**
     * Plano do fim do questionário: o do gerador, com o que a pessoa marcou no passo
     * "O que você já tem?" passando para JA_TENHO.
     * jaTenho guarda ids de itens do plano. Id que não existe mais (a pessoa voltou e mudou
     * o imóvel) é ignorado. Item que já veio com o imóvel continua com origem IMOVEL.
     */
    fun montar(imovel: Imovel, uf: String, catalogo: Catalogo, jaTenho: Set<String>): Plano {
        val plano = GeradorPlano.gerar(imovel, uf, catalogo)
        return plano.copy(
            itens = plano.itens.map { item ->
                if (item.id in jaTenho && item.situacao == Situacao.FALTA) item.copy(situacao = Situacao.JA_TENHO) else item
            },
        )
    }

    /** Imóvel como vai para o Firestore: um uso por quarto, com o Quarto 1 sempre DORMIR. */
    fun normalizar(imovel: Imovel): Imovel = imovel.copy(usoQuartos = GeradorPlano.usosDosQuartos(imovel))
}
