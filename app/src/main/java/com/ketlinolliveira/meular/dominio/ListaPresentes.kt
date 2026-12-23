package com.ketlinolliveira.meular.dominio

import java.security.SecureRandom

/** A lista de presentes completa, como os membros a veem. */
data class ListaCompleta(
    val lista: Lista,
    val itens: List<ItemLista>,
    val reservas: List<Reserva>,
    val contribuicoes: List<Contribuicao>,
)

/**
 * Regras da lista de presentes. Os limites são os mesmos do firestore.rules.
 * A lista é uma cópia: a página pública nunca lê a casa.
 */
object RegrasLista {
    const val TITULO_MAXIMO = 60
    const val MENSAGEM_MAXIMA = 280
    const val NOME_ITEM_MAXIMO = 80

    /** Quem visita: nome e recado na reserva e na contribuição. */
    const val NOME_VISITANTE_MAXIMO = 60
    const val RECADO_MAXIMO = 280

    /** Cabe num lote só, junto com a lista e a casa (o lote aceita 500 gravações). */
    const val ITENS_MAXIMO = 300

    const val TAMANHO_SLUG = 12

    /** Sem letras e números parecidos (l e 1, o e 0), para o link ser fácil de ditar. */
    private const val ALFABETO_SLUG = "abcdefghijkmnpqrstuvwxyz23456789"

    /** Imagem usada quando o item não tem uma própria. */
    const val ICONE_PADRAO = "geral_caixa"

    private val aleatorio = SecureRandom()

    /** Slug aleatório de 12 caracteres, de SecureRandom: o link não dá para adivinhar. */
    fun novoSlug(): String = buildString {
        repeat(TAMANHO_SLUG) { append(ALFABETO_SLUG[aleatorio.nextInt(ALFABETO_SLUG.length)]) }
    }

    /** Só itens que ainda faltam entram na lista. */
    fun podeEntrar(item: Item): Boolean = item.situacao == Situacao.FALTA

    /**
     * Nome do arquivo da imagem, já resolvido, porque a página não conhece o catálogo:
     * item_{catalogoId} se a imagem existir, senão geral_caixa.
     */
    fun icone(item: Item, imagemExiste: (String) -> Boolean): String =
        item.catalogoId?.let { "item_$it" }?.takeIf(imagemExiste) ?: ICONE_PADRAO

    /** A cópia do item que vai para a página: nome, imagem e o preço vigente de agora. */
    fun copiar(item: Item, imagemExiste: (String) -> Boolean): ItemLista = ItemLista(
        id = item.id,
        nome = item.nome.take(NOME_ITEM_MAXIMO),
        icone = icone(item, imagemExiste),
        precoCentavos = item.precoVigenteCentavos,
        reservado = false,
    )

    /**
     * Itens da lista que precisam sair dela: o item da casa saiu de FALTA e ninguém reservou.
     * Reservado fica, para os donos verem quem deu. Item que não aparece na casa também fica:
     * logo ao abrir, o cache pode ainda não ter todos os itens, e apagar seria um engano.
     */
    fun itensParaRetirar(lista: List<ItemLista>, casa: List<Item>): List<String> {
        val foraDeFalta = casa.filter { it.situacao != Situacao.FALTA }.map { it.id }.toSet()
        return lista.filter { !it.reservado && it.id in foraDeFalta }.map { it.id }
    }

    /** Texto do título ou da mensagem limpo; null quando não serve. */
    fun titulo(texto: String): String? = texto.trim().takeIf { it.length in 1..TITULO_MAXIMO }

    fun mensagem(texto: String): String? = texto.trim().takeIf { it.length <= MENSAGEM_MAXIMA }
}
