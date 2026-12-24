package com.ketlinolliveira.meular.dominio

/** Setas da Casa em 3D: passam por todos os cômodos, na ordem da casa, e dão a volta nas pontas. */
object VoltaComodos {

    /** Id do cômodo a passo de distância do atual. Atual que não está na lista fica onde está. */
    fun vizinho(ids: List<String>, atual: String, passo: Int): String {
        val indice = ids.indexOf(atual)
        if (indice < 0) return atual
        return ids[(indice + passo).mod(ids.size)]
    }
}
