package com.ketlinolliveira.meular.dominio

import java.text.Normalizer

/** Os tipos de chave Pix. Cada um é escrito no QR Code de um jeito (Manual do DICT). */
enum class TipoChavePix { CPF_CNPJ, CELULAR, EMAIL, ALEATORIA }

/**
 * Prepara os dados do Pix para o BR Code, conforme o Manual de Padrões para Iniciação do Pix
 * (Banco Central, versão 2.11.0) e o Manual do BR Code (versão 2.0.1).
 * A página gera o QR Code com estes valores, então eles já são gravados prontos.
 */
object ChavePix {
    /** Campo 26-01: a chave sozinha pode ter até 77 caracteres. */
    const val CHAVE_MAXIMA = 77

    /** Campo 59, Merchant Name: até 25 caracteres. */
    const val NOME_MAXIMO = 25

    /** Campo 60, Merchant City: até 15 caracteres. */
    const val CIDADE_MAXIMA = 15

    private val UUID = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    private val EMAIL = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")
    private val CPF = Regex("[0-9]{11}")

    // CNPJ pode ser alfanumérico (12 letras ou números + 2 dígitos), como o manual já prevê.
    private val CNPJ = Regex("[0-9A-Z]{12}[0-9]{2}")

    /**
     * A chave escrita como o manual pede, ou null se não parece uma chave desse tipo.
     * CPF e CNPJ: só os números (e letras do CNPJ novo). Celular: +55, DDD e número.
     * E-mail: minúsculas. Aleatória: minúsculas, com os hífens.
     */
    fun normalizar(tipo: TipoChavePix, texto: String): String? {
        val limpo = texto.trim()
        val chave = when (tipo) {
            TipoChavePix.CPF_CNPJ -> limpo.uppercase().filter { it.isLetterOrDigit() }
                .takeIf { CPF.matches(it) || CNPJ.matches(it) }
            TipoChavePix.CELULAR -> {
                val numeros = limpo.filter { it.isDigit() }
                val semPais = if (limpo.startsWith("+") || numeros.length == 13) numeros.removePrefix("55") else numeros
                // DDD (2) + celular (9 dígitos, começando com 9).
                semPais.takeIf { it.length == 11 && it[2] == '9' }?.let { "+55$it" }
            }
            TipoChavePix.EMAIL -> limpo.lowercase().takeIf { EMAIL.matches(it) }
            TipoChavePix.ALEATORIA -> limpo.lowercase().takeIf { UUID.matches(it) }
        }
        return chave?.takeIf { it.length <= CHAVE_MAXIMA && soAscii(it) }
    }

    /** Descobre o tipo de uma chave já gravada, para abrir o formulário certo. */
    fun tipoDe(chave: String): TipoChavePix = when {
        chave.startsWith("+") -> TipoChavePix.CELULAR
        "@" in chave -> TipoChavePix.EMAIL
        UUID.matches(chave) -> TipoChavePix.ALEATORIA
        else -> TipoChavePix.CPF_CNPJ
    }

    /** Nome do recebedor pronto para o campo 59, ou null se ficar vazio ou passar de 25. */
    fun nome(texto: String): String? = textoBrCode(texto, NOME_MAXIMO)

    /** Cidade pronta para o campo 60, ou null se ficar vazia ou passar de 15. */
    fun cidade(texto: String): String? = textoBrCode(texto, CIDADE_MAXIMA)

    /**
     * Tira os acentos (São Paulo vira Sao Paulo), junta espaços repetidos e aceita só
     * os caracteres ASCII visíveis, que todo banco lê no QR Code.
     */
    fun semAcentos(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
            .filter { it in ' '..'~' }
            .replace(Regex(" +"), " ")
            .trim()

    private fun textoBrCode(texto: String, maximo: Int): String? =
        semAcentos(texto).takeIf { it.length in 1..maximo }

    private fun soAscii(texto: String) = texto.all { it in ' '..'~' }
}
