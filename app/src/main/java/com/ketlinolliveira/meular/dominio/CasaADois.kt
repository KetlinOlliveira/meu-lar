package com.ketlinolliveira.meular.dominio

import java.security.SecureRandom
import java.time.Duration
import java.time.Instant

/**
 * Regras do convite e de quem divide a casa. Os limites são os mesmos do firestore.rules.
 */
object RegrasConvite {
    const val TAMANHO_CODIGO = 12

    /** Sem letras e números parecidos (l e 1, o e 0), para o código ser fácil de ditar e digitar. */
    private const val ALFABETO = "abcdefghijkmnpqrstuvwxyz23456789"

    val VALIDADE: Duration = Duration.ofDays(7)

    /** O caminho do link: https://{host}/convite/{codigo}. */
    const val CAMINHO = "/convite/"

    private val aleatorio = SecureRandom()
    private val formato = Regex("[a-z0-9]{$TAMANHO_CODIGO}")

    /** Código aleatório de 12 caracteres, de SecureRandom: não dá para adivinhar. */
    fun novoCodigo(): String = buildString {
        repeat(TAMANHO_CODIGO) { append(ALFABETO[aleatorio.nextInt(ALFABETO.length)]) }
    }

    fun expiraEm(agora: Instant): Instant = agora.plus(VALIDADE)

    fun link(host: String, codigo: String): String = "https://$host$CAMINHO$codigo"

    /**
     * O código dentro do que a pessoa digitou ou colou: o código sozinho (com espaços ou em
     * maiúsculas) ou o link inteiro. null quando não tem um código no formato certo.
     */
    fun codigoDoTexto(texto: String): String? {
        val limpo = texto.trim()
        val depoisDoCaminho = limpo.substringAfter(CAMINHO, missingDelimiterValue = limpo)
        val candidato = depoisDoCaminho
            .substringBefore('?').substringBefore('#').trimEnd('/')
            .filterNot { it.isWhitespace() || it == '-' }
            .lowercase()
        return candidato.takeIf { formato.matches(it) }
    }
}

/** Convite que ainda vale agora. */
fun Convite.valeEm(agora: Instant): Boolean = expiraEm.isAfter(agora)

/** Só convida quem ainda está sozinho na casa: no máximo 2 pessoas. */
val Casa.temLugar: Boolean get() = membros.size < Casa.MAXIMO_MEMBROS

/** A outra pessoa da casa, ou null se a casa é só de quem pergunta. */
fun Casa.outroMembro(uid: String): String? = membros.firstOrNull { it != uid }

/** Só sai quem divide a casa: sozinho, a casa ficaria sem ninguém. */
fun Casa.podeSair(uid: String): Boolean = uid in membros && membros.size == Casa.MAXIMO_MEMBROS

/** Só quem criou a casa remove a outra pessoa. */
fun Casa.podeRemover(uid: String): Boolean = donoId == uid && membros.size == Casa.MAXIMO_MEMBROS

/** A casa depois que [uid] sai. Se o dono sai, a outra pessoa vira dona. */
fun Casa.semMembro(uid: String): Casa {
    val ficam = membros - uid
    return copy(membros = ficam, donoId = if (donoId == uid) ficam.first() else donoId)
}

/** Para onde vai quem sai da casa: outra casa da qual ainda é membro, ou nenhuma (questionário). */
fun proximaCasaAtiva(minhasCasas: List<String>, saindoDe: String): String? =
    minhasCasas.firstOrNull { it != saindoDe }

/** Como terminou a tentativa de aceitar um convite. */
enum class ResultadoConvite {
    ACEITO,
    NAO_ENCONTRADO,
    VENCIDO,
    /** Recusado pelas regras: a casa já tem 2 pessoas ou o convite foi cancelado no meio. */
    RECUSADO,
    SEM_INTERNET,
    ERRO,
}
