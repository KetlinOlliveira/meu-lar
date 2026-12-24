package com.ketlinolliveira.meular.dominio

/**
 * Cômodo montado em 3D: um fundo com todos os itens em cinza e, por cima, o recorte colorido
 * de cada item. Tudo em pixels da imagem de fundo. Vem de assets/cenas/{comodo}.json.
 * A cena só mostra o que já está na casa: nunca muda as contas.
 */
data class Cena(
    /** Id do cômodo no catálogo, o mesmo de Comodo.tipo. */
    val comodo: String,
    /** Nome da imagem de fundo, sem extensão. */
    val fundo: String,
    val largura: Int,
    val altura: Int,
    val itens: List<ItemCena>,
)

/** Recorte de um item. Desenhado em (x, y) com esse tamanho, cobre exatamente a versão cinza. */
data class ItemCena(
    val catalogoId: String,
    val imagem: String,
    val x: Int,
    val y: Int,
    val largura: Int,
    val altura: Int,
    val marcadorX: Int,
    val marcadorY: Int,
) {
    fun contem(px: Float, py: Float): Boolean = px >= x && px < x + largura && py >= y && py < y + altura
}

enum class EstadoItemCena {
    /** JA_TENHO ou COMPREI: colorido. */
    RESOLVIDO,

    /** Cinza, com marcador. */
    FALTA,

    /** Cinza, sem marcador e fora da contagem. O toque abre o painel, para poder desfazer. */
    NAO_PRECISO,

    /** O item ainda não existe na casa (catálogo novo, plano antigo): cinza, sem marcador e sem toque. */
    AUSENTE,
}

data class ItemCenaMontado(val desenho: ItemCena, val item: Item?) {
    val estado: EstadoItemCena = when {
        item == null -> EstadoItemCena.AUSENTE
        item.situacao.resolvido -> EstadoItemCena.RESOLVIDO
        item.situacao == Situacao.NAO_PRECISO -> EstadoItemCena.NAO_PRECISO
        else -> EstadoItemCena.FALTA
    }
    val colorido: Boolean get() = estado == EstadoItemCena.RESOLVIDO
    val temMarcador: Boolean get() = estado == EstadoItemCena.FALTA
    val tocavel: Boolean get() = item != null
    val entraNaContagem: Boolean get() = estado == EstadoItemCena.RESOLVIDO || estado == EstadoItemCena.FALTA
}

/**
 * Cena de um cômodo da casa, com o estado de cada item.
 * itens fica na ordem da lista (falta na ordem de compra, depois resolvidos, depois não preciso),
 * que é a ordem do leitor de tela. Os ausentes vão para o fim.
 */
data class CenaMontada(val cena: Cena, val comodoId: String, val itens: List<ItemCenaMontado>) {
    private val contados = itens.filter { it.entraNaContagem }
    val resolvidos: Int = contados.count { it.colorido }
    val validos: Int = contados.size

    /** Preços vigentes do que está em FALTA na cena, com quantos ficaram sem preço. */
    val falta: Total = Calculos.faltaCasaInteira(contados.mapNotNull { it.item })
    val temAusentes: Boolean = itens.any { it.estado == EstadoItemCena.AUSENTE }
}

object Cenas {

    /** Junta a cena com os itens da casa: vale o item do mesmo cômodo e do mesmo catalogoId. */
    fun montar(cena: Cena, comodo: Comodo, itens: List<Item>): CenaMontada {
        val doComodo = itens.filter { it.comodoId == comodo.id }
        val porCatalogo = doComodo.filter { it.catalogoId != null }.associateBy { it.catalogoId }
        val ordemDaLista = (
            ResumoCasa.listaDeCompra(itens, comodo.id, null) +
                ResumoCasa.resolvidos(itens, comodo.id) +
                ResumoCasa.naoPreciso(itens, comodo.id)
            ).withIndex().associate { (i, item) -> item.id to i }
        val montados = cena.itens
            .map { ItemCenaMontado(it, porCatalogo[it.catalogoId]) }
            .sortedBy { m -> m.item?.let { ordemDaLista[it.id] } ?: Int.MAX_VALUE }
        return CenaMontada(cena, comodo.id, montados)
    }

    /**
     * Item tocado no ponto (px, py), em pixels da cena. Só vale item que existe na casa.
     * Primeiro, o recorte com pixel visível ali (alfa acima de 100); havendo mais de um, na borda
     * entre dois, o mais opaco. Se nenhum, o marcador mais próximo dentro do raio.
     * alfa recebe o item e o ponto dentro do recorte e devolve de 0 a 255.
     */
    fun itemTocado(
        itens: List<ItemCenaMontado>,
        px: Float,
        py: Float,
        raio: Float,
        alfa: (ItemCena, Int, Int) -> Int,
    ): ItemCenaMontado? {
        val tocaveis = itens.filter { it.tocavel }
        val noRecorte = tocaveis
            .filter { it.desenho.contem(px, py) }
            .map { it to alfa(it.desenho, (px - it.desenho.x).toInt(), (py - it.desenho.y).toInt()) }
            .filter { (_, a) -> a > ALFA_VISIVEL }
            .maxWithOrNull(compareBy<Pair<ItemCenaMontado, Int>> { it.second }.thenByDescending { it.first.desenho.area })
        if (noRecorte != null) return noRecorte.first
        return tocaveis
            .filter { it.temMarcador }
            .map { it to distancia2(it.desenho.marcadorX - px, it.desenho.marcadorY - py) }
            .filter { (_, d2) -> d2 <= raio * raio }
            .minByOrNull { it.second }
            ?.first
    }

    private const val ALFA_VISIVEL = 100
    private val ItemCena.area: Int get() = largura * altura
    private fun distancia2(dx: Float, dy: Float) = dx * dx + dy * dy
}

/**
 * Quanto a cena está ampliada e para onde foi arrastada, na tela.
 * Ponto na tela = ponto no desenho × escala + deslocamento. O desenho tem largura × altura em px da tela.
 * O deslocamento fica entre -(escala - 1) × tamanho e 0, para a cena não sair das bordas.
 */
data class Enquadramento(val escala: Float = 1f, val deslocX: Float = 0f, val deslocY: Float = 0f) {

    /** Ponto tocado na tela para pixel da cena. pxPorPixelDaCena é quantos px da tela vale 1 px da cena sem ampliar. */
    fun paraCena(telaX: Float, telaY: Float, pxPorPixelDaCena: Float): Pair<Float, Float> =
        ((telaX - deslocX) / escala / pxPorPixelDaCena) to ((telaY - deslocY) / escala / pxPorPixelDaCena)

    /** Amplia por fator em volta do ponto (centroX, centroY) da tela e arrasta por (dx, dy). */
    fun mover(fator: Float, centroX: Float, centroY: Float, dx: Float, dy: Float, largura: Float, altura: Float): Enquadramento {
        val nova = (escala * fator).coerceIn(1f, ESCALA_MAXIMA)
        val razao = nova / escala
        return Enquadramento(
            escala = nova,
            deslocX = centroX - (centroX - deslocX) * razao + dx,
            deslocY = centroY - (centroY - deslocY) * razao + dy,
        ).dentroDe(largura, altura)
    }

    private fun dentroDe(largura: Float, altura: Float) = copy(
        deslocX = deslocX.coerceIn(-(escala - 1f) * largura, 0f),
        deslocY = deslocY.coerceIn(-(escala - 1f) * altura, 0f),
    )

    val ampliado: Boolean get() = escala > 1.001f

    companion object {
        const val ESCALA_MAXIMA = 2.5f
    }
}
