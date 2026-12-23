package com.ketlinolliveira.meular.ui.componentes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.ErroCampo
import com.ketlinolliveira.meular.dominio.ErroConta
import com.ketlinolliveira.meular.dominio.ValidacaoConta

/** Frase em português para cada erro. O domínio só conhece o código. */
@Composable
fun ErroConta.texto(): String = stringResource(
    when (this) {
        ErroConta.SENHA_FRACA -> R.string.erro_senha_fraca
        ErroConta.EMAIL_EM_USO -> R.string.erro_email_em_uso
        ErroConta.DADOS_INCORRETOS -> R.string.erro_dados_incorretos
        ErroConta.EMAIL_INVALIDO -> R.string.erro_email_invalido
        ErroConta.SEM_INTERNET -> R.string.erro_sem_internet
        ErroConta.MUITAS_TENTATIVAS -> R.string.erro_muitas_tentativas
        ErroConta.DESCONHECIDO -> R.string.erro_desconhecido
    },
)

@Composable
fun ErroCampo?.texto(): String? = when (this) {
    null -> null
    ErroCampo.OBRIGATORIO -> stringResource(R.string.erro_campo_obrigatorio)
    ErroCampo.EMAIL_INVALIDO -> stringResource(R.string.erro_campo_email)
    ErroCampo.SENHA_CURTA -> stringResource(R.string.erro_campo_senha_curta, ValidacaoConta.SENHA_MINIMA)
    ErroCampo.NOME_LONGO -> stringResource(R.string.erro_campo_nome_longo, ValidacaoConta.NOME_MAXIMO)
}
