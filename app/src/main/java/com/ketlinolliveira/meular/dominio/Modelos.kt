package com.ketlinolliveira.meular.dominio

import java.time.Instant
import java.time.LocalDate

// Modelos dos documentos do Firestore, sem Android nem Firebase.
// Dinheiro é sempre Long em centavos. Campo sem valor é null, nunca zero.
// Usuario fica em Conta.kt.

/** casas/{casaId} */
data class Casa(
    val id: String,
    val donoId: String,
    /** No máximo 2 pessoas. */
    val membros: List<String>,
    val fase: Fase,
    val comQuem: ComQuem,
    /** Sigla do estado, como "BA". */
    val uf: String,
    val dataMudanca: LocalDate?,
    val guardarPorMesCentavos: Long?,
    val jaGuardadoCentavos: Long,
    /** Código do último convite criado (convites/{codigo}). */
    val ultimoConvite: String?,
    val imovel: Imovel,
    /** Slug da lista de presentes (listas/{slug}). As regras negam listar listas, então a casa guarda o endereço. */
    val listaSlug: String? = null,
    /** Meta do Cofrinho, escolhida pela pessoa. null = sem meta. Casas antigas não têm o campo. */
    val metaCofrinhoCentavos: Long? = null,
) {
    init {
        require(membros.size in 1..MAXIMO_MEMBROS) { "Uma casa tem de 1 a $MAXIMO_MEMBROS membros" }
    }

    companion object {
        const val MAXIMO_MEMBROS = 2
    }
}

/** A casa com os cômodos (na ordem) e os itens, como estão agora no aparelho. */
data class CasaCompleta(
    val casa: Casa,
    val comodos: List<Comodo>,
    val itens: List<Item>,
)

/** As respostas do questionário sobre o imóvel. */
data class Imovel(
    val pretende: Pretende,
    val tipo: TipoImovel,
    val mobilia: Mobilia,
    val quartos: Int,
    val banheiros: Int,
    /** Uso de cada quarto, na ordem: o primeiro é o Quarto 1. */
    val usoQuartos: List<UsoQuarto>,
)

/** casas/{casaId}/comodos/{comodoId}. tipo é o id do cômodo no catálogo ("cozinha", "quarto"...). */
data class Comodo(
    val id: String,
    val tipo: String,
    val nome: String,
    val ordem: Int,
)

/** casas/{casaId}/itens/{itemId}. Item do catálogo tem id fixo "{comodoId}_{catalogoId}". */
data class Item(
    val id: String,
    val comodoId: String,
    val catalogoId: String?,
    val nome: String,
    val prioridade: Prioridade,
    val ordem: Int,
    val situacao: Situacao,
    val origem: Origem,
    val precoEstimadoCentavos: Long?,
    val precoEditadoCentavos: Long?,
    val valorPagoCentavos: Long?,
    val descontadoDoGuardadoCentavos: Long,
    val resolvidoEm: Instant?,
    /** uid de quem mexeu por último. null quando foi o próprio app, ao gerar o plano. */
    val atualizadoPor: String?,
)

/** convites/{codigo} */
data class Convite(
    val codigo: String,
    val casaId: String,
    val criadoPor: String,
    val expiraEm: Instant,
)

/** listas/{slug}: página pública da lista de presentes. */
data class Lista(
    val slug: String,
    val casaId: String,
    val titulo: String,
    val mensagem: String,
    val ativa: Boolean,
    val pix: Pix?,
)

data class Pix(
    val chave: String,
    val nome: String,
    val cidade: String,
)

/** listas/{slug}/itens/{itemId} */
data class ItemLista(
    val id: String,
    val nome: String,
    val icone: String,
    val precoCentavos: Long?,
    val reservado: Boolean,
)

/** listas/{slug}/reservas/{itemId} */
data class Reserva(
    val itemId: String,
    val nome: String,
    val mensagem: String?,
    val uid: String,
)

/** listas/{slug}/contribuicoes/{id} */
data class Contribuicao(
    val id: String,
    val nome: String,
    val valorCentavos: Long,
    val mensagem: String?,
    val situacao: SituacaoContribuicao,
    val uid: String,
)
