package com.ketlinolliveira.meular.ui.questionario

import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.ComQuem
import com.ketlinolliveira.meular.dominio.Fase
import com.ketlinolliveira.meular.dominio.GeradorPlano
import com.ketlinolliveira.meular.dominio.Imovel
import com.ketlinolliveira.meular.dominio.LimitesImovel
import com.ketlinolliveira.meular.dominio.Mobilia
import com.ketlinolliveira.meular.dominio.PlanoInicial
import com.ketlinolliveira.meular.dominio.Pretende
import com.ketlinolliveira.meular.dominio.TipoImovel
import com.ketlinolliveira.meular.dominio.Uf
import com.ketlinolliveira.meular.dominio.UsoQuarto
import kotlinx.serialization.Serializable
import java.time.LocalDate

/** Atalhos de "quanto guardar por mês". */
enum class OpcaoMensal(val centavos: Long?) {
    R400(40_000),
    R600(60_000),
    R900(90_000),
    OUTRO(null),
    NAO_SEI(null),
}

/**
 * Tudo o que a pessoa respondeu até agora, inclusive o passo em que está.
 * Vira JSON e fica no SavedStateHandle: sobrevive a girar a tela e ao Android fechar o app.
 * null = ainda não respondeu.
 */
@Serializable
data class RespostasQuestionario(
    val passo: Int = 1,
    val fase: Fase? = null,
    val comQuem: ComQuem? = null,
    /** "2027-07-15". Texto porque LocalDate não vira JSON sozinho. */
    val dataMudanca: String? = null,
    val opcaoMensal: OpcaoMensal? = null,
    val outroValorCentavos: Long? = null,
    val jaGuardadoCentavos: Long? = null,
    val pretende: Pretende? = null,
    val tipo: TipoImovel? = null,
    val mobilia: Mobilia? = null,
    val quartos: Int = LimitesImovel.QUARTOS_MIN,
    val banheiros: Int = LimitesImovel.BANHEIROS_MIN,
    /** Um por quarto. O primeiro é sempre DORMIR. */
    val usoQuartos: List<UsoQuarto> = listOf(UsoQuarto.DORMIR),
    val uf: Uf? = null,
    /** Ids dos itens do plano que a pessoa marcou no passo 4. */
    val jaTenho: Set<String> = emptySet(),
    /** Cômodo aberto no carrossel do passo 4. */
    val comodoAberto: String? = null,
    /** Ao refazer o plano: itens que a pessoa trocou entre "falta" e "já tenho" no passo 4. */
    val alternados: Set<String> = emptySet(),
) {
    val data: LocalDate? get() = dataMudanca?.let(LocalDate::parse)

    /** "Ainda não sei" e "outro valor" sem valor ficam null. */
    val guardarPorMesCentavos: Long?
        get() = when (opcaoMensal) {
            OpcaoMensal.OUTRO -> outroValorCentavos?.takeIf { it > 0 }
            null -> null
            else -> opcaoMensal.centavos
        }

    val faseRespondida: Boolean get() = fase != null

    val ritmoRespondido: Boolean
        get() = comQuem != null && opcaoMensal != null &&
            (opcaoMensal != OpcaoMensal.OUTRO || guardarPorMesCentavos != null)

    val imovelRespondido: Boolean get() = imovel() != null && uf != null

    fun imovel(): Imovel? = Imovel(
        pretende = pretende ?: return null,
        tipo = tipo ?: return null,
        mobilia = mobilia ?: return null,
        quartos = quartos,
        banheiros = banheiros,
        usoQuartos = usoQuartos,
    )

    /** Muda o número de quartos mantendo o uso dos que continuam. Quarto novo começa como DORMIR. */
    fun comQuartos(n: Int): RespostasQuestionario {
        val quantidade = n.coerceIn(LimitesImovel.QUARTOS_MIN, LimitesImovel.QUARTOS_MAX)
        val usos = GeradorPlano.usosDosQuartos(
            Imovel(Pretende.ALUGAR, TipoImovel.CASA, Mobilia.VAZIO, quantidade, banheiros, usoQuartos),
        )
        return copy(quartos = quantidade, usoQuartos = usos)
    }

    fun comUsoDoQuarto(indice: Int, uso: UsoQuarto): RespostasQuestionario {
        // O Quarto 1 não muda: é sempre para dormir.
        if (indice <= 0 || indice >= quartos) return this
        return copy(usoQuartos = usoQuartos.toMutableList().also { it[indice] = uso })
    }

    /**
     * A casa com estas respostas. Membros, dono e convite ficam como estão.
     * Guardado em branco vale zero. Devolve null se faltar alguma resposta obrigatória.
     */
    fun aplicarEm(casa: Casa): Casa? {
        val imovel = imovel() ?: return null
        return casa.copy(
            fase = fase ?: return null,
            comQuem = comQuem ?: return null,
            uf = uf?.name ?: return null,
            dataMudanca = data,
            guardarPorMesCentavos = guardarPorMesCentavos,
            jaGuardadoCentavos = jaGuardadoCentavos ?: 0,
            imovel = PlanoInicial.normalizar(imovel),
        )
    }

    companion object {
        const val TOTAL_PASSOS = 4

        /** As respostas que levaram a esta casa, para editar ou refazer o plano. */
        fun daCasa(casa: Casa, passo: Int = 1): RespostasQuestionario {
            val mensal = casa.guardarPorMesCentavos
            val atalho = OpcaoMensal.entries.firstOrNull { it.centavos != null && it.centavos == mensal }
            return RespostasQuestionario(
                passo = passo,
                fase = casa.fase,
                comQuem = casa.comQuem,
                dataMudanca = casa.dataMudanca?.toString(),
                opcaoMensal = when {
                    mensal == null -> OpcaoMensal.NAO_SEI
                    atalho != null -> atalho
                    else -> OpcaoMensal.OUTRO
                },
                outroValorCentavos = if (mensal != null && atalho == null) mensal else null,
                // Zero aparece em branco, como no questionário ("em branco conta como nada guardado").
                jaGuardadoCentavos = casa.jaGuardadoCentavos.takeIf { it > 0 },
                pretende = casa.imovel.pretende,
                tipo = casa.imovel.tipo,
                mobilia = casa.imovel.mobilia,
                quartos = casa.imovel.quartos,
                banheiros = casa.imovel.banheiros,
                usoQuartos = casa.imovel.usoQuartos,
                uf = Uf.entries.firstOrNull { it.name == casa.uf },
            )
        }
    }
}
