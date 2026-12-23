package com.ketlinolliveira.meular.ui

import com.ketlinolliveira.meular.dados.RepositorioCasaFalso
import com.ketlinolliveira.meular.dados.RepositorioContaFalso
import com.ketlinolliveira.meular.dominio.Casa
import com.ketlinolliveira.meular.dominio.CasaCompleta
import com.ketlinolliveira.meular.dominio.ComQuem
import com.ketlinolliveira.meular.dominio.Fase
import com.ketlinolliveira.meular.dominio.Imovel
import com.ketlinolliveira.meular.dominio.Mobilia
import com.ketlinolliveira.meular.dominio.Plano
import com.ketlinolliveira.meular.dominio.Pretende
import com.ketlinolliveira.meular.dominio.TipoImovel
import com.ketlinolliveira.meular.dominio.UsoQuarto
import com.ketlinolliveira.meular.dominio.Usuario

/** Casa da Ana para os testes das telas: BA, R$ 900 por mês, R$ 500 guardados, 1 quarto, vazio. */
fun casaDaAna(
    guardarPorMesCentavos: Long? = 90_000,
    jaGuardadoCentavos: Long = 50_000,
    imovel: Imovel = Imovel(Pretende.ALUGAR, TipoImovel.APARTAMENTO, Mobilia.VAZIO, 1, 1, listOf(UsoQuarto.DORMIR)),
) = Casa(
    id = "c1", donoId = "ana", membros = listOf("ana"), fase = Fase.VOU_ME_MUDAR,
    comQuem = ComQuem.SOZINHO, uf = "BA", dataMudanca = null, guardarPorMesCentavos = guardarPorMesCentavos,
    jaGuardadoCentavos = jaGuardadoCentavos, ultimoConvite = null, imovel = imovel,
)

/** Põe a casa no repositório falso e aponta casaAtivaId da Ana para ela. */
fun prepararCasa(conta: RepositorioContaFalso, casas: RepositorioCasaFalso, casa: Casa, plano: Plano, nome: String? = "Ana") {
    conta.usuarios.value = mapOf("ana" to Usuario("ana", nome, "ana@exemplo.com", casa.id))
    casas.abertas.value = mapOf(casa.id to CasaCompleta(casa, plano.comodos, plano.itens))
}
