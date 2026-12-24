package com.ketlinolliveira.meular.dominio

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

// Contas do Cofrinho. O saldo é sempre jaGuardadoCentavos da casa, o único total.
// A conta sempre fecha: o que cada um guardou + outros valores − usado em compras = saldo.

/** De onde vem o número de uma linha de "Quanto falta". */
enum class TipoAlvo { META, ESSENCIAL, CASA_TODA }

enum class EstadoAlvo {
    /** Ainda falta dinheiro. */
    FALTA,

    /** O saldo já cobre o alvo: 100% e "Já dá!". */
    JA_DA,

    /** Nada mais a comprar: "Completo!". */
    COMPLETO,

    /** Tudo o que falta está sem preço: sem porcentagem, só "3 itens sem preço". */
    SO_SEM_PRECO,
}

/** Uma linha de "Quanto falta". */
data class LinhaAlvo(
    val tipo: TipoAlvo,
    val alvo: Total,
    /** Alvo − saldo, mínimo 0. */
    val faltamCentavos: Long,
    /** Saldo ÷ alvo, para baixo, de 0 a 100. null quando não dá para calcular (SO_SEM_PRECO). */
    val porcentagem: Int?,
    val estado: EstadoAlvo,
    /** A mesma conta do Início. */
    val previsao: Previsao,
)

/** Um mês do gráfico: quanto cada pessoa registrou nele. */
data class MesGuardado(val mes: YearMonth, val porPessoa: Map<String, Long>) {
    val total: Long get() = porPessoa.values.sum()
}

object Cofrinho {

    const val MESES_NO_GRAFICO = 5

    /** Soma dos registros de cada pessoa. */
    fun porPessoa(guardados: List<Guardado>): Map<String, Long> =
        guardados.groupBy { it.uid }.mapValues { (_, lista) -> lista.sumOf { it.valorCentavos } }

    /** Soma do que as compras "descontadas do guardado" tiraram do saldo. */
    fun usadoEmCompras(itens: List<Item>): Long = itens.sumOf { it.descontadoDoGuardadoCentavos }

    /**
     * O que está no saldo e não foi registrado por quem está na casa hoje: o que havia antes do
     * Cofrinho, presentes em Pix, ajustes no Perfil e registros de quem saiu. Pode ser negativo.
     */
    fun outrosValores(saldoCentavos: Long, itens: List<Item>, guardados: List<Guardado>, membros: List<String>): Long =
        saldoCentavos + usadoEmCompras(itens) - guardados.filter { it.uid in membros }.sumOf { it.valorCentavos }

    /** Saldo ÷ alvo, arredondado para baixo, de 0 a 100. Alvo zero ou negativo conta como completo. */
    fun porcentagem(saldoCentavos: Long, alvoCentavos: Long): Int {
        if (alvoCentavos <= 0) return 100
        return (saldoCentavos.coerceAtLeast(0) * 100 / alvoCentavos).coerceIn(0, 100).toInt()
    }

    /** Linha da meta escolhida pela pessoa. null quando não há meta. */
    fun linhaMeta(casa: Casa, hoje: LocalDate): LinhaAlvo? {
        val meta = casa.metaCofrinhoCentavos ?: return null
        return linha(TipoAlvo.META, Total(meta, 0), casa, emFalta = 1, hoje)
    }

    fun linhaEssencial(casa: Casa, itens: List<Item>, hoje: LocalDate): LinhaAlvo {
        val emFalta = itens.count { it.prioridade == Prioridade.ESSENCIAL && it.situacao == Situacao.FALTA }
        return linha(TipoAlvo.ESSENCIAL, Calculos.faltaDoEssencial(itens), casa, emFalta, hoje)
    }

    fun linhaCasaToda(casa: Casa, itens: List<Item>, hoje: LocalDate): LinhaAlvo {
        val emFalta = itens.count { it.situacao == Situacao.FALTA }
        return linha(TipoAlvo.CASA_TODA, Calculos.faltaCasaInteira(itens), casa, emFalta, hoje)
    }

    private fun linha(tipo: TipoAlvo, alvo: Total, casa: Casa, emFalta: Int, hoje: LocalDate): LinhaAlvo {
        val saldo = casa.jaGuardadoCentavos
        val estado = when {
            emFalta == 0 -> EstadoAlvo.COMPLETO
            alvo.centavos == 0L && alvo.semPreco > 0 -> EstadoAlvo.SO_SEM_PRECO
            saldo >= alvo.centavos -> EstadoAlvo.JA_DA
            else -> EstadoAlvo.FALTA
        }
        return LinhaAlvo(
            tipo = tipo,
            alvo = alvo,
            faltamCentavos = (alvo.centavos - saldo).coerceAtLeast(0),
            porcentagem = if (estado == EstadoAlvo.SO_SEM_PRECO) null else porcentagem(saldo, alvo.centavos),
            estado = estado,
            previsao = Calculos.preverMudanca(alvo, saldo, casa.guardarPorMesCentavos, hoje),
        )
    }

    /**
     * Os últimos meses, contando o atual, do mais antigo para o mais novo, no fuso dado.
     * Mês sem registro vale zero.
     */
    fun mesAMes(guardados: List<Guardado>, hoje: LocalDate, fuso: ZoneId, meses: Int = MESES_NO_GRAFICO): List<MesGuardado> {
        val atual = YearMonth.from(hoje)
        val porMes = guardados.groupBy { YearMonth.from(it.criadoEm.atZone(fuso)) }
        return (meses - 1 downTo 0).map { atual.minusMonths(it.toLong()) }.map { mes ->
            MesGuardado(mes, porPessoa(porMes[mes].orEmpty()))
        }
    }

    /**
     * Apagar um valor tira ele do saldo. Se o valor é maior que o saldo, parte dele já foi gasta
     * em compras e o saldo ficaria negativo: não pode apagar.
     */
    fun podeApagar(guardado: Guardado, saldoCentavos: Long): Boolean = guardado.valorCentavos <= saldoCentavos

    fun valorValido(centavos: Long?): Boolean =
        centavos != null && centavos in Guardado.MINIMO_CENTAVOS..Guardado.MAXIMO_CENTAVOS
}
