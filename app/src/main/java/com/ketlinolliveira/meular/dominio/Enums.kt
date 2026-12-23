package com.ketlinolliveira.meular.dominio

// Valores fechados dos documentos. O nome de cada constante é o texto gravado no Firestore.
// Prioridade fica em Prioridade.kt, porque a ordem dela é a ordem de compra.

/** Em que momento a pessoa está. */
enum class Fase { SONHANDO, VOU_ME_MUDAR, COMPREI_NA_PLANTA, JA_MORO }

enum class ComQuem { SOZINHO, PARCEIRO, AMIGOS }

enum class Pretende { ALUGAR, COMPRAR }

enum class TipoImovel { APARTAMENTO, CASA, KITNET, REPUBLICA }

enum class Mobilia { VAZIO, SEMI, MOBILIADO }

/** Para que serve cada quarto do imóvel. */
enum class UsoQuarto { DORMIR, VISITAS, CRIANCA, ESCRITORIO }

/** Situação de um item. Resolvido = JA_TENHO ou COMPREI. NAO_PRECISO sai de todas as contas. */
enum class Situacao {
    FALTA,
    JA_TENHO,
    COMPREI,
    NAO_PRECISO,
    ;

    val resolvido: Boolean get() = this == JA_TENHO || this == COMPREI
    val entraNasContas: Boolean get() = this != NAO_PRECISO
}

/** De onde o item veio: do catálogo, da mobília do imóvel ou digitado pela pessoa. */
enum class Origem { CATALOGO, IMOVEL, MANUAL }

enum class SituacaoContribuicao { INFORMADA, CONFIRMADA }
