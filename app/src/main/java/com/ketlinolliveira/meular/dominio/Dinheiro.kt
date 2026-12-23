package com.ketlinolliveira.meular.dominio

/**
 * Resultado de ler um texto digitado como valor em reais.
 * Vazio e zero são coisas diferentes: vazio quer dizer "ainda não sei o valor".
 */
sealed interface LeituraDinheiro {
    data object Vazio : LeituraDinheiro
    data class Valor(val centavos: Long) : LeituraDinheiro
    data object Invalido : LeituraDinheiro
}

/** Conversão entre texto em reais (pt-BR) e centavos em Long. Sem Android. */
object Dinheiro {

    /** Até R$ 999.999.999,99, folga de sobra e longe do limite do Long. */
    const val MAXIMO_DIGITOS_REAIS = 9

    private val apenasDigitos = Regex("""\d+""")
    private val milharComPonto = Regex("""\d{1,3}(\.\d{3})+""")

    /**
     * Lê o que a pessoa digitou. Aceita:
     * - "900", "900,5", "900,50", "1.234,56", "R$ 1.234,56"
     * - ponto como decimal quando há 1 ou 2 dígitos depois dele ("12.5"),
     *   porque alguns teclados numéricos só mostram o ponto
     * - vírgula no fim enquanto digita ("12,")
     * Ponto seguido de 3 dígitos é milhar: "1.234" = mil duzentos e trinta e quatro reais.
     */
    fun ler(texto: String): LeituraDinheiro {
        val limpo = texto
            .replace("R$", "")
            .filterNot { it.isWhitespace() || it == '\u00A0' }
        if (limpo.isEmpty()) return LeituraDinheiro.Vazio
        if (limpo.none { it.isDigit() }) return LeituraDinheiro.Invalido

        val parteInteira: String
        val parteDecimal: String
        val ultimaVirgula = limpo.lastIndexOf(',')
        if (ultimaVirgula >= 0) {
            parteInteira = limpo.substring(0, ultimaVirgula)
            parteDecimal = limpo.substring(ultimaVirgula + 1)
        } else {
            val pontos = limpo.count { it == '.' }
            val ultimoPonto = limpo.lastIndexOf('.')
            if (pontos == 1 && limpo.length - ultimoPonto - 1 <= 2) {
                parteInteira = limpo.substring(0, ultimoPonto)
                parteDecimal = limpo.substring(ultimoPonto + 1)
            } else {
                parteInteira = limpo
                parteDecimal = ""
            }
        }

        val reaisTexto = when {
            parteInteira.isEmpty() -> "0" // ",50" vale 50 centavos
            apenasDigitos.matches(parteInteira) -> parteInteira
            milharComPonto.matches(parteInteira) -> parteInteira.replace(".", "")
            else -> return LeituraDinheiro.Invalido
        }
        if (parteDecimal.length > 2 || (parteDecimal.isNotEmpty() && !apenasDigitos.matches(parteDecimal))) {
            return LeituraDinheiro.Invalido
        }
        val reaisSemZerosAEsquerda = reaisTexto.trimStart('0').ifEmpty { "0" }
        if (reaisSemZerosAEsquerda.length > MAXIMO_DIGITOS_REAIS) return LeituraDinheiro.Invalido

        val reais = reaisSemZerosAEsquerda.toLong()
        val centavos = parteDecimal.padEnd(2, '0').toLong()
        return LeituraDinheiro.Valor(reais * 100 + centavos)
    }

    /** 123456 → "R$ 1.234,56". Com simbolo = false → "1.234,56". */
    fun formatar(centavos: Long, comSimbolo: Boolean = true): String {
        val negativo = centavos < 0
        val absoluto = if (negativo) -centavos else centavos
        val reais = (absoluto / 100).toString().reversed().chunked(3).joinToString(".").reversed()
        val resto = (absoluto % 100).toString().padStart(2, '0')
        val numero = "$reais,$resto"
        val comPrefixo = if (comSimbolo) "R$ $numero" else numero
        return if (negativo) "-$comPrefixo" else comPrefixo
    }

    /**
     * Texto para editar no campo: sem milhar e sem ",00".
     * 90000 → "900", 123450 → "1234,50", 0 → "0".
     */
    fun paraEdicao(centavos: Long): String {
        require(centavos >= 0) { "Valor negativo não é editável no campo" }
        val reais = centavos / 100
        val resto = centavos % 100
        return if (resto == 0L) reais.toString() else "$reais,${resto.toString().padStart(2, '0')}"
    }
}
