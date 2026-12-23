package com.ketlinolliveira.meular.ui

import com.ketlinolliveira.meular.dominio.Comodo
import com.ketlinolliveira.meular.dominio.Contribuicao
import com.ketlinolliveira.meular.dominio.ItemLista
import com.ketlinolliveira.meular.dominio.Lista
import com.ketlinolliveira.meular.dominio.ListaCompleta
import com.ketlinolliveira.meular.dominio.Plano
import com.ketlinolliveira.meular.dominio.Prioridade
import com.ketlinolliveira.meular.dominio.Reserva
import com.ketlinolliveira.meular.dominio.Situacao
import com.ketlinolliveira.meular.dominio.SituacaoContribuicao
import com.ketlinolliveira.meular.dominio.item

/** Cozinha com geladeira e fogão em falta, panela comprada. */
val planoDaLista = Plano(
    comodos = listOf(Comodo("cozinha", "cozinha", "Cozinha", 0)),
    itens = listOf(
        item("geladeira", estimado = 250_000),
        item("fogao", estimado = 120_000),
        item("panela", prioridade = Prioridade.IMPORTANTE, situacao = Situacao.COMPREI, estimado = 9_000),
    ),
)

const val SLUG = "abcdefghijk2"

/** Lista da Ana: geladeira reservada pela Bia, fogão livre, um Pix informado de R$ 150. */
fun listaDaAna() = ListaCompleta(
    lista = Lista(SLUG, "c1", "Chá da Ana", "Obrigada!", ativa = true, pix = null),
    itens = listOf(
        ItemLista("geladeira", "geladeira", "item_geladeira", 250_000, reservado = true),
        ItemLista("fogao", "fogao", "item_fogao", 120_000, reservado = false),
    ),
    reservas = listOf(Reserva("geladeira", "Bia", "Com carinho", "visitante1")),
    contribuicoes = listOf(Contribuicao("p1", "Caio", 15_000, null, SituacaoContribuicao.INFORMADA, "visitante2")),
)
