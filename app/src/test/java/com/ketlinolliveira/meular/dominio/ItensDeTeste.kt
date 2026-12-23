package com.ketlinolliveira.meular.dominio

/** Monta itens com só o que importa em cada teste. */
fun item(
    id: String,
    prioridade: Prioridade = Prioridade.ESSENCIAL,
    situacao: Situacao = Situacao.FALTA,
    estimado: Long? = null,
    editado: Long? = null,
    pago: Long? = null,
    ordem: Int = 1,
    comodoId: String = "cozinha",
    origem: Origem = Origem.CATALOGO,
) = Item(
    id = id,
    comodoId = comodoId,
    catalogoId = if (origem == Origem.MANUAL) null else id,
    nome = id,
    prioridade = prioridade,
    ordem = ordem,
    situacao = situacao,
    origem = origem,
    precoEstimadoCentavos = estimado,
    precoEditadoCentavos = editado,
    valorPagoCentavos = pago,
    descontadoDoGuardadoCentavos = 0,
    resolvidoEm = null,
    atualizadoPor = null,
)
