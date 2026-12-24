package com.ketlinolliveira.meular.ui.componentes

import com.ketlinolliveira.meular.dominio.Dinheiro
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

// Formatos de dinheiro e de data usados em mais de uma tela.

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

/** "R$ 80" quando não há centavos, "R$ 89,90" quando há. */
fun dinheiroCurto(centavos: Long): String = Dinheiro.formatar(centavos).removeSuffix(",00")

/** "ago 2027": o nome do mês em três letras, sem ponto. */
fun mesCurto(mes: YearMonth): String =
    "${mes.month.getDisplayName(TextStyle.SHORT, PT_BR).removeSuffix(".").lowercase(PT_BR)} ${mes.year}"

/** "dez": só o nome do mês, em três letras. */
fun nomeMesCurto(mes: YearMonth): String =
    mes.month.getDisplayName(TextStyle.SHORT, PT_BR).removeSuffix(".").lowercase(PT_BR)

/** "20 dez": dia e mês, no fuso dado. */
fun diaEMes(quando: Instant, fuso: ZoneId): String = diaEMes(quando.atZone(fuso).toLocalDate())

fun diaEMes(data: LocalDate): String = "${data.dayOfMonth} ${nomeMesCurto(YearMonth.from(data))}"

/** 13.65 → "13,65%". */
fun porcentagemComVirgula(valor: BigDecimal): String = "${valor.toPlainString().replace('.', ',')}%"
