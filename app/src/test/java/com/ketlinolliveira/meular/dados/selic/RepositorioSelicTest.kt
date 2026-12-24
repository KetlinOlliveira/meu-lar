package com.ketlinolliveira.meular.dados.selic

import com.ketlinolliveira.meular.dominio.TaxaSelic
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Conversa com um servidor falso na própria máquina: testa a chamada HTTP de verdade, sem internet. */
class RepositorioSelicTest {

    private val servidor = MockWebServer()
    private val relogio = Clock.fixed(Instant.parse("2026-12-24T15:00:00Z"), ZoneId.of("America/Bahia"))
    private val hoje = LocalDate.of(2026, 12, 24)
    private val taxa = TaxaSelic(BigDecimal("13.65"), LocalDate.of(2026, 12, 23))
    private val antiga = TaxaSelic(BigDecimal("14.90"), LocalDate.of(2026, 9, 1))

    @Before
    fun ligar() = servidor.start()

    @After
    fun desligar() = servidor.shutdown()

    private fun repositorio(memoria: MemoriaSelic = MemoriaSelicFalsa()) =
        RepositorioSelicBancoCentral(criarApiBancoCentral(servidor.url("/").toString()), memoria, relogio)

    private fun responder(corpo: String) {
        servidor.enqueue(MockResponse().setHeader("Content-Type", "application/json").setBody(corpo))
    }

    @Test
    fun `le a taxa mais nova, chama o endereco certo e guarda`() = runBlocking {
        responder("""[{"data":"22/12/2026","valor":"14.90"},{"data":"23/12/2026","valor":"13.65"}]""")
        val memoria = MemoriaSelicFalsa()
        assertEquals(taxa, repositorio(memoria).taxa())
        val pedido = servidor.takeRequest()
        assertEquals("/dados/serie/bcdata.sgs.1178/dados", pedido.requestUrl!!.encodedPath)
        assertEquals("json", pedido.requestUrl!!.queryParameter("formato"))
        assertEquals("09/12/2026", pedido.requestUrl!!.queryParameter("dataInicial"))
        assertEquals("24/12/2026", pedido.requestUrl!!.queryParameter("dataFinal"))
        assertEquals(SelicGuardada(taxa, hoje), memoria.ler())
    }

    @Test
    fun `no mesmo dia nao busca de novo`() = runBlocking {
        assertEquals(taxa, repositorio(MemoriaSelicFalsa(SelicGuardada(taxa, hoje))).taxa())
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun `no dia seguinte busca e troca a guardada`() = runBlocking {
        responder("""[{"data":"23/12/2026","valor":"13.65"}]""")
        val memoria = MemoriaSelicFalsa(SelicGuardada(antiga, hoje.minusDays(1)))
        assertEquals(taxa, repositorio(memoria).taxa())
        assertEquals(taxa, memoria.ler()?.taxa)
    }

    @Test
    fun `servidor com erro usa a ultima taxa guardada`() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(503))
        val guardada = SelicGuardada(antiga, hoje.minusDays(1))
        val memoria = MemoriaSelicFalsa(guardada)
        assertEquals(antiga, repositorio(memoria).taxa())
        assertEquals("não finge que buscou hoje", guardada, memoria.ler())
    }

    @Test
    fun `sem conexao e sem taxa guardada devolve null`() = runBlocking {
        servidor.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertNull(repositorio().taxa())
    }

    @Test
    fun `resposta estranha nao vira taxa`() = runBlocking {
        val estranhas = listOf(
            "[]",
            "<html>fora do ar</html>",
            """{"erro":"série não encontrada"}""",
            """[{"data":"23/12/2026","valor":"abc"}]""",
            """[{"data":"23/12/2026","valor":"0"}]""",
            """[{"data":"23/12/2026","valor":"1365"}]""",
            """[{"data":"2026-12-23","valor":"13.65"}]""",
        )
        for (corpo in estranhas) {
            responder(corpo)
            assertNull(corpo, repositorio().taxa())
        }
    }
}
