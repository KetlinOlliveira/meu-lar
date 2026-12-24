package com.ketlinolliveira.meular.dominio

/** Os passos que o gatinho sugere no Início, na ordem em que aparecem. */
enum class PassoDica { MARCAR_ITENS, GUARDAR_POR_MES, CONVIDAR }

data class EstadoPasso(val passo: PassoDica, val feito: Boolean)

/**
 * Regras do balão do gatinho. "Feito" sai sempre dos dados da casa, nunca de uma marca guardada:
 * se a pessoa desfaz o que fez, o passo volta a faltar.
 */
object DicaGatinho {

    fun passos(casa: Casa, itens: List<Item>): List<EstadoPasso> = buildList {
        add(EstadoPasso(PassoDica.MARCAR_ITENS, itens.any { it.situacao.resolvido }))
        add(EstadoPasso(PassoDica.GUARDAR_POR_MES, casa.guardarPorMesCentavos != null))
        // Quem respondeu no questionário que vai morar sozinho não precisa ouvir o convite.
        val moraSozinho = casa.comQuem == ComQuem.SOZINHO && casa.membros.size == 1
        if (!moraSozinho) add(EstadoPasso(PassoDica.CONVIDAR, casa.membros.size == Casa.MAXIMO_MEMBROS))
    }

    /** Posição do primeiro passo que falta. null quando todos estão feitos. */
    fun primeiraQueFalta(passos: List<EstadoPasso>): Int? = passos.indexOfFirst { !it.feito }.takeIf { it >= 0 }

    /** A fala seguinte, dando a volta: depois da última vem a primeira. */
    fun proxima(atual: Int, total: Int): Int = if (total <= 0) 0 else (atual + 1).mod(total)

    /** Ao abrir a casa: aberto se falta algum passo e a pessoa não fechou o balão neste aparelho. */
    fun comecaAberta(passos: List<EstadoPasso>, fechadaNoAparelho: Boolean): Boolean =
        !fechadaNoAparelho && passos.any { !it.feito }
}
