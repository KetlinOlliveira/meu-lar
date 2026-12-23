package com.ketlinolliveira.meular.dominio

/** Cômodos e itens de uma casa. */
data class Plano(
    val comodos: List<Comodo>,
    val itens: List<Item>,
)

/**
 * Monta o plano a partir das respostas do questionário e do catálogo.
 *
 * Regras de cada cômodo (o campo "quando" do catálogo, escrito em Kotlin):
 * - cozinha e área de serviço: sempre, uma de cada.
 * - sala: sempre, exceto em KITNET.
 * - quarto: um por quarto com uso DORMIR, VISITAS ou CRIANCA.
 * - escritório: um por quarto com uso ESCRITORIO.
 * - banheiro: um por banheiro.
 *
 * O Quarto 1 é sempre DORMIR. Quarto sem uso informado também vira DORMIR.
 * Quando há mais de um cômodo do mesmo tipo, o nome ganha número ("Quarto 1", "Quarto 2").
 * O id é estável ("cozinha", "quarto_1", "banheiro_2"), para refazer o plano sem duplicar.
 */
object GeradorPlano {

    /** Tipos que podem aparecer mais de uma vez. O id deles sempre leva número. */
    private val TIPOS_NUMERADOS = setOf(TipoComodo.QUARTO, TipoComodo.BANHEIRO, TipoComodo.ESCRITORIO)

    fun gerar(imovel: Imovel, uf: String, catalogo: Catalogo): Plano {
        require(imovel.quartos >= 1) { "O imóvel precisa de pelo menos 1 quarto" }
        require(imovel.banheiros >= 0) { "Número de banheiros não pode ser negativo" }

        val usos = usosDosQuartos(imovel)
        val comodos = mutableListOf<Comodo>()
        for (comodoCatalogo in catalogo.comodos) {
            val quantidade = quantidade(comodoCatalogo.id, imovel, usos)
            for (n in 1..quantidade) {
                val numerado = comodoCatalogo.id in TIPOS_NUMERADOS
                comodos += Comodo(
                    id = if (numerado) "${comodoCatalogo.id}_$n" else comodoCatalogo.id,
                    tipo = comodoCatalogo.id,
                    nome = if (quantidade > 1) "${comodoCatalogo.nome} $n" else comodoCatalogo.nome,
                    ordem = comodos.size,
                )
            }
        }

        val itens = comodos.flatMap { comodo ->
            catalogo.itensDo(comodo.tipo).map { itemCatalogo ->
                val vemComImovel = itemCatalogo.vemCom(imovel.mobilia)
                Item(
                    id = idItem(comodo.id, itemCatalogo.id),
                    comodoId = comodo.id,
                    catalogoId = itemCatalogo.id,
                    nome = itemCatalogo.nome,
                    prioridade = itemCatalogo.prioridade,
                    ordem = itemCatalogo.ordem,
                    situacao = if (vemComImovel) Situacao.JA_TENHO else Situacao.FALTA,
                    origem = if (vemComImovel) Origem.IMOVEL else Origem.CATALOGO,
                    precoEstimadoCentavos = catalogo.precoEstimado(itemCatalogo, uf),
                    precoEditadoCentavos = null,
                    valorPagoCentavos = null,
                    descontadoDoGuardadoCentavos = 0,
                    resolvidoEm = null,
                    atualizadoPor = null,
                )
            }
        }
        return Plano(comodos, itens)
    }

    /** Id fixo do item do catálogo dentro de um cômodo. */
    fun idItem(comodoId: String, catalogoId: String) = "${comodoId}_$catalogoId"

    /** Uso de cada quarto, do Quarto 1 ao último. O primeiro é sempre DORMIR. */
    fun usosDosQuartos(imovel: Imovel): List<UsoQuarto> = List(imovel.quartos) { i ->
        if (i == 0) UsoQuarto.DORMIR else imovel.usoQuartos.getOrNull(i) ?: UsoQuarto.DORMIR
    }

    private fun quantidade(tipo: String, imovel: Imovel, usos: List<UsoQuarto>): Int = when (tipo) {
        TipoComodo.COZINHA, TipoComodo.AREA_SERVICO -> 1
        TipoComodo.SALA -> if (imovel.tipo == TipoImovel.KITNET) 0 else 1
        TipoComodo.QUARTO -> usos.count { it != UsoQuarto.ESCRITORIO }
        TipoComodo.ESCRITORIO -> usos.count { it == UsoQuarto.ESCRITORIO }
        TipoComodo.BANHEIRO -> imovel.banheiros
        // Cômodo novo no catálogo precisa de regra aqui. Melhor falhar do que sumir com ele.
        else -> error("O cômodo \"$tipo\" do catálogo não tem regra em GeradorPlano")
    }
}

/** Ids dos cômodos no catálogo. */
object TipoComodo {
    const val COZINHA = "cozinha"
    const val SALA = "sala"
    const val QUARTO = "quarto"
    const val BANHEIRO = "banheiro"
    const val AREA_SERVICO = "area_servico"
    const val ESCRITORIO = "escritorio"
}
