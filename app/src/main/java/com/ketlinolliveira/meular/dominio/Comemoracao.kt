package com.ketlinolliveira.meular.dominio

/** Quando um cômodo merece a pequena comemoração de 100%. */
object Comemoracao {

    /** Tudo o que vale no cômodo está resolvido. Cômodo vazio (ou só com NAO_PRECISO) não conta. */
    fun completo(progresso: Progresso): Boolean = progresso.validos > 0 && progresso.resolvidos == progresso.validos

    /**
     * Cômodos que acabaram de chegar a 100% entre uma leitura e a seguinte.
     * antes = null é a primeira leitura da tela: nada é comemorado só por abrir o app.
     * Cômodo novo, que não existia antes, também não: ele não "chegou" a 100%.
     */
    fun comodosQueCompletaram(antes: Map<String, Progresso>?, depois: Map<String, Progresso>): Set<String> {
        if (antes == null) return emptySet()
        return depois.filter { (id, agora) ->
            val anterior = antes[id]
            anterior != null && !completo(anterior) && completo(agora)
        }.keys
    }
}
