package com.ketlinolliveira.meular.dominio

import com.ketlinolliveira.meular.dados.catalogo.cenasReais
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

class CenasTest {

    private val cozinha = Comodo("cozinha", "cozinha", "Cozinha", 0)

    private fun desenho(id: String, x: Int, y: Int, lado: Int = 100) =
        ItemCena(id, "cena_teste_$id", x, y, lado, lado, x + lado / 2, y + lado / 2)

    private val cenaPequena = Cena(
        comodo = "cozinha",
        fundo = "cena_teste_fundo",
        largura = 1000,
        altura = 800,
        itens = listOf(
            desenho("geladeira", 0, 0),
            desenho("fogao", 200, 0),
            desenho("panelas", 400, 0),
            desenho("liquidificador", 600, 0),
            desenho("micro_ondas", 800, 0),
        ),
    )

    /** Recorte opaco no retângulo inteiro. */
    private val alfaCheio: (ItemCena, Int, Int) -> Int = { _, _, _ -> 255 }

    @Test
    fun `cada situacao vira um estado na cena`() {
        val cena = Cenas.montar(
            cenaPequena,
            cozinha,
            listOf(
                item("geladeira", situacao = Situacao.FALTA, estimado = 300_000),
                item("fogao", situacao = Situacao.JA_TENHO),
                item("panelas", situacao = Situacao.COMPREI, pago = 20_000),
                item("liquidificador", situacao = Situacao.NAO_PRECISO),
            ),
        )
        val porId = cena.itens.associateBy { it.desenho.catalogoId }

        assertEquals(EstadoItemCena.FALTA, porId.getValue("geladeira").estado)
        assertTrue(porId.getValue("geladeira").temMarcador)
        assertFalse(porId.getValue("geladeira").colorido)

        assertEquals(EstadoItemCena.RESOLVIDO, porId.getValue("fogao").estado)
        assertEquals(EstadoItemCena.RESOLVIDO, porId.getValue("panelas").estado)
        assertTrue(porId.getValue("panelas").colorido)
        assertFalse(porId.getValue("panelas").temMarcador)

        val naoPreciso = porId.getValue("liquidificador")
        assertEquals(EstadoItemCena.NAO_PRECISO, naoPreciso.estado)
        assertFalse(naoPreciso.temMarcador)
        assertTrue("ainda abre o painel, para desfazer", naoPreciso.tocavel)

        val ausente = porId.getValue("micro_ondas")
        assertEquals(EstadoItemCena.AUSENTE, ausente.estado)
        assertFalse(ausente.tocavel)
        assertFalse(ausente.temMarcador)

        // Não preciso e ausente ficam fora da contagem: 2 resolvidos de 3.
        assertEquals(2, cena.resolvidos)
        assertEquals(3, cena.validos)
        assertEquals(Total(300_000, 0), cena.falta)
        assertTrue(cena.temAusentes)
    }

    @Test
    fun `falta da cena conta os itens sem preco`() {
        val cena = Cenas.montar(
            cenaPequena,
            cozinha,
            listOf(item("geladeira", estimado = 300_000), item("fogao"), item("panelas", editado = 5_000, estimado = 9_000)),
        )
        assertEquals(Total(305_000, 1), cena.falta)
    }

    @Test
    fun `leitor de tela segue a ordem da lista`() {
        val cena = Cenas.montar(
            cenaPequena,
            cozinha,
            listOf(
                item("geladeira", estimado = 300_000),
                item("fogao", situacao = Situacao.JA_TENHO),
                item("panelas", estimado = 5_000),
                item("liquidificador", situacao = Situacao.NAO_PRECISO),
            ),
        )
        // Falta na ordem de compra (mais barato primeiro), depois resolvidos, não preciso e, no fim, o ausente.
        assertEquals(
            listOf("panelas", "geladeira", "fogao", "liquidificador", "micro_ondas"),
            cena.itens.map { it.desenho.catalogoId },
        )
    }

    @Test
    fun `dois quartos com a mesma cena nao misturam itens`() {
        val cenaQuarto = cenasReais.getValue("quarto")
        val quarto1 = Comodo("quarto", "quarto", "Quarto", 1)
        val quarto2 = Comodo("quarto_2", "quarto", "Quarto de visitas", 2)
        val cama = cenaQuarto.itens.first().catalogoId
        val itens = listOf(
            item("quarto_$cama", situacao = Situacao.COMPREI, comodoId = "quarto").copy(catalogoId = cama),
            item("quarto_2_$cama", situacao = Situacao.FALTA, comodoId = "quarto_2").copy(catalogoId = cama),
        )

        val primeiro = Cenas.montar(cenaQuarto, quarto1, itens).itens.first { it.desenho.catalogoId == cama }
        val segundo = Cenas.montar(cenaQuarto, quarto2, itens).itens.first { it.desenho.catalogoId == cama }

        assertEquals("quarto_$cama", primeiro.item?.id)
        assertEquals(EstadoItemCena.RESOLVIDO, primeiro.estado)
        assertEquals("quarto_2_$cama", segundo.item?.id)
        assertEquals(EstadoItemCena.FALTA, segundo.estado)
    }

    @Test
    fun `item manual nao entra na cena`() {
        val manual = item("panelas_extra", origem = Origem.MANUAL)
        val cena = Cenas.montar(cenaPequena, cozinha, listOf(manual))
        assertTrue(cena.itens.all { it.item == null })
    }

    // --- toque ---

    private val todosNaCasa = Cenas.montar(cenaPequena, cozinha, cenaPequena.itens.map { item(it.catalogoId) }).itens

    @Test
    fun `toque dentro do recorte acerta o item`() {
        val tocado = Cenas.itemTocado(todosNaCasa, 250f, 30f, raio = 10f, alfa = alfaCheio)
        assertEquals("fogao", tocado?.desenho?.catalogoId)
    }

    @Test
    fun `toque em pixel transparente perto do marcador acerta o marcador`() {
        // Recortes todos transparentes: só o marcador da geladeira (50, 50) está a 20 px.
        val tocado = Cenas.itemTocado(todosNaCasa, 50f, 70f, raio = 24f) { _, _, _ -> 0 }
        assertEquals("geladeira", tocado?.desenho?.catalogoId)
    }

    @Test
    fun `toque longe de tudo nao acerta nada`() {
        assertNull(Cenas.itemTocado(todosNaCasa, 500f, 700f, raio = 24f, alfa = alfaCheio))
    }

    @Test
    fun `item que nao esta na casa nao recebe toque`() {
        val semMicro = Cenas.montar(cenaPequena, cozinha, cenaPequena.itens.dropLast(1).map { item(it.catalogoId) }).itens
        assertNull(Cenas.itemTocado(semMicro, 850f, 50f, raio = 24f, alfa = alfaCheio))
    }

    @Test
    fun `item resolvido sem marcador so acerta pelo recorte`() {
        val itens = Cenas.montar(cenaPequena, cozinha, listOf(item("geladeira", situacao = Situacao.COMPREI))).itens
        assertNull(Cenas.itemTocado(itens, 50f, 70f, raio = 24f) { _, _, _ -> 0 })
    }

    /** Alfa de verdade dos recortes, exportado das imagens para PNG porque a JVM não lê WebP. */
    private fun alfaReal(): (ItemCena, Int, Int) -> Int {
        val mascaras = mutableMapOf<String, java.awt.image.BufferedImage?>()
        return { item, x, y ->
            val mascara = mascaras.getOrPut(item.imagem) {
                File("src/test/resources/alfa_cenas/${item.imagem}.png").takeIf { it.exists() }?.let(ImageIO::read)
            }
            if (mascara == null || x !in 0 until mascara.width || y !in 0 until mascara.height) 0
            else mascara.raster.getSample(x, y, 0)
        }
    }

    private fun cenaRealCom(comodo: String, ids: List<String>): List<ItemCenaMontado> {
        val c = Comodo(comodo, comodo, comodo, 0)
        return Cenas.montar(cenasReais.getValue(comodo), c, ids.map { item("${comodo}_$it", comodoId = comodo).copy(catalogoId = it) }).itens
    }

    @Test
    fun `panelas em cima do fogao`() {
        val itens = cenaRealCom("cozinha", listOf("fogao", "panelas", "panela_pressao"))
        val porId = itens.associateBy { it.desenho.catalogoId }
        val alfa = alfaReal()
        fun tocar(id: String) = porId.getValue(id).desenho.let { Cenas.itemTocado(itens, it.marcadorX.toFloat(), it.marcadorY.toFloat(), 24f, alfa) }

        // O retângulo das panelas fica dentro do fogão; o recorte do fogão é transparente debaixo delas.
        assertTrue(porId.getValue("fogao").desenho.contem(505f, 328f))
        assertEquals("panelas", tocar("panelas")?.desenho?.catalogoId)
        assertEquals("panela_pressao", tocar("panela_pressao")?.desenho?.catalogoId)
        assertEquals("fogao", tocar("fogao")?.desenho?.catalogoId)
    }

    @Test
    fun `ferro em cima da tabua de passar`() {
        val itens = cenaRealCom("area_servico", listOf("ferro_passar", "tabua_passar"))
        val porId = itens.associateBy { it.desenho.catalogoId }
        val alfa = alfaReal()
        val ferro = porId.getValue("ferro_passar").desenho
        val tabua = porId.getValue("tabua_passar").desenho

        assertTrue(tabua.contem(ferro.marcadorX.toFloat(), ferro.marcadorY.toFloat()))
        assertEquals("ferro_passar", Cenas.itemTocado(itens, ferro.marcadorX.toFloat(), ferro.marcadorY.toFloat(), 24f, alfa)?.desenho?.catalogoId)
        assertEquals("tabua_passar", Cenas.itemTocado(itens, tabua.marcadorX.toFloat(), tabua.marcadorY.toFloat(), 24f, alfa)?.desenho?.catalogoId)
    }

    @Test
    fun `mascaras de teste tem o tamanho do recorte`() {
        File("src/test/resources/alfa_cenas").listFiles().orEmpty().forEach { arquivo ->
            val nome = arquivo.nameWithoutExtension
            val item = cenasReais.values.flatMap { it.itens }.first { it.imagem == nome }
            val mascara = ImageIO.read(arquivo)
            assertEquals(nome, item.largura to item.altura, mascara.width to mascara.height)
        }
    }

    // --- ampliar e arrastar ---

    @Test
    fun `o mesmo item com a cena ampliada e arrastada`() {
        val itens = cenaRealCom("cozinha", listOf("fogao", "panelas", "panela_pressao"))
        val alfa = alfaReal()
        val larguraTela = 1080f
        val alturaTela = larguraTela * 1068 / 1196
        val pxPorPixel = larguraTela / 1196
        val panelas = itens.first { it.desenho.catalogoId == "panelas" }.desenho

        // Amplia 2x em volta do centro e arrasta 100 px para a esquerda.
        val enq = Enquadramento().mover(2f, larguraTela / 2, alturaTela / 2, -100f, 0f, larguraTela, alturaTela)
        assertEquals(2f, enq.escala, 0.001f)

        // Onde as panelas aparecem na tela agora.
        val telaX = panelas.marcadorX * pxPorPixel * enq.escala + enq.deslocX
        val telaY = panelas.marcadorY * pxPorPixel * enq.escala + enq.deslocY
        val (x, y) = enq.paraCena(telaX, telaY, pxPorPixel)
        assertEquals(panelas.marcadorX.toFloat(), x, 0.5f)
        assertEquals(panelas.marcadorY.toFloat(), y, 0.5f)
        val raio = 24f * 2.625f / (pxPorPixel * enq.escala)
        assertEquals("panelas", Cenas.itemTocado(itens, x, y, raio, alfa)?.desenho?.catalogoId)
    }

    @Test
    fun `nao amplia alem de 2,5 nem sai das bordas`() {
        val enq = Enquadramento().mover(10f, 0f, 0f, 5000f, 5000f, 1000f, 800f)
        assertEquals(Enquadramento.ESCALA_MAXIMA, enq.escala, 0.001f)
        assertEquals(0f, enq.deslocX, 0.001f)
        assertEquals(0f, enq.deslocY, 0.001f)

        val noOutroCanto = enq.mover(1f, 0f, 0f, -99_999f, -99_999f, 1000f, 800f)
        assertEquals(-1500f, noOutroCanto.deslocX, 0.001f)
        assertEquals(-1200f, noOutroCanto.deslocY, 0.001f)

        val volta = noOutroCanto.mover(0.1f, 500f, 400f, 0f, 0f, 1000f, 800f)
        assertEquals(1f, volta.escala, 0.001f)
        assertEquals(0f, volta.deslocX, 0.001f)
        assertEquals(0f, volta.deslocY, 0.001f)
        assertFalse(volta.ampliado)
    }
}
