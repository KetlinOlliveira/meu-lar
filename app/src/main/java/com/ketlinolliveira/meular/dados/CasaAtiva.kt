package com.ketlinolliveira.meular.dados

import com.ketlinolliveira.meular.dominio.CasaCompleta
import com.ketlinolliveira.meular.dominio.Sessao
import com.ketlinolliveira.meular.dominio.Usuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

private const val TENTATIVAS_LEITURA = 4L
private const val ESPERA_INICIAL_MS = 500L

/** A casa ativa de quem está usando o app, como as abas a recebem. */
sealed interface CargaCasa {
    data object Carregando : CargaCasa
    data object Erro : CargaCasa
    data class Pronta(val usuario: Usuario, val dados: CasaCompleta) : CargaCasa {
        val casaId: String get() = dados.casa.id
    }
}

/**
 * Sessão → usuarios/{uid} → casaAtivaId → a casa em tempo real.
 * Sem sessão, sem documento do usuário ou sem casa ativa, fica em Carregando.
 * Se a leitura da casa falhar (sem permissão, por exemplo), tenta de novo 4 vezes
 * (0,5 s, 1 s, 2 s e 4 s) e só então vira Erro.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun observarCasaAtiva(conta: RepositorioConta, casas: RepositorioCasa): Flow<CargaCasa> =
    conta.sessao.flatMapLatest { sessao ->
        if (sessao !is Sessao.Logado) {
            flowOf(CargaCasa.Carregando)
        } else {
            conta.observarUsuario(sessao.uid).flatMapLatestPorCasa { usuario ->
                val casaId = usuario?.casaAtivaId
                if (usuario == null || casaId == null) flowOf(CargaCasa.Carregando)
                else casas.observarCasa(casaId)
                    // Logo depois de criar a casa, o servidor pode receber o listener antes do lote
                    // que a cria e recusar por falta de permissão.
                    .tentarDeNovoSeNegado()
                    .map<CasaCompleta, CargaCasa> { CargaCasa.Pronta(usuario, it) }
            }
        }
    }.catch { emit(CargaCasa.Erro) }

/** Troca de casa só quando casaAtivaId muda; mudar o nome não reabre o listener da casa. */
@OptIn(ExperimentalCoroutinesApi::class)
private fun Flow<Usuario?>.flatMapLatestPorCasa(abrir: (Usuario?) -> Flow<CargaCasa>): Flow<CargaCasa> =
    distinctUntilChangedBy { it?.casaAtivaId to (it == null) }.flatMapLatest(abrir)

/**
 * Tenta de novo 4 vezes (0,5 s, 1 s, 2 s e 4 s) antes de deixar o erro passar.
 * Serve para o documento recém-criado neste aparelho: o listener pode chegar ao servidor
 * antes do lote que cria o documento, e as regras negam o que ainda não existe.
 */
fun <T> Flow<T>.tentarDeNovoSeNegado(): Flow<T> = retryWhen { _, tentativa ->
    val tentarDeNovo = tentativa < TENTATIVAS_LEITURA
    if (tentarDeNovo) delay(ESPERA_INICIAL_MS shl tentativa.toInt())
    tentarDeNovo
}
