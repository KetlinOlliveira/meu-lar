package com.ketlinolliveira.meular.dominio

/** Documento usuarios/{uid}. nome fica null se o cadastro não conseguiu gravá-lo. */
data class Usuario(
    val uid: String,
    val nome: String?,
    val email: String,
    val casaAtivaId: String?,
)

/** Quem está usando o app agora. */
sealed interface Sessao {
    data object Deslogado : Sessao
    data class Logado(val uid: String, val email: String) : Sessao
}

/** Erros de conta que a tela sabe explicar. */
enum class ErroConta {
    SENHA_FRACA,
    EMAIL_EM_USO,
    DADOS_INCORRETOS,
    EMAIL_INVALIDO,
    SEM_INTERNET,
    MUITAS_TENTATIVAS,
    DESCONHECIDO,
}

/** Problema num campo do formulário, achado antes de falar com o servidor. */
enum class ErroCampo {
    OBRIGATORIO,
    EMAIL_INVALIDO,
    SENHA_CURTA,
    NOME_LONGO,
}

data class ErrosFormulario(
    val nome: ErroCampo? = null,
    val email: ErroCampo? = null,
    val senha: ErroCampo? = null,
) {
    val temErro: Boolean get() = nome != null || email != null || senha != null
}

object ValidacaoConta {
    /** O Firebase recusa senhas com menos de 6 caracteres. */
    const val SENHA_MINIMA = 6
    const val NOME_MAXIMO = 60

    private val formatoEmail = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")

    fun validarEmail(email: String): ErroCampo? = when {
        email.isBlank() -> ErroCampo.OBRIGATORIO
        !formatoEmail.matches(email.trim()) -> ErroCampo.EMAIL_INVALIDO
        else -> null
    }

    fun validarEntrada(email: String, senha: String) = ErrosFormulario(
        email = validarEmail(email),
        senha = if (senha.isEmpty()) ErroCampo.OBRIGATORIO else null,
    )

    fun validarCadastro(nome: String, email: String, senha: String) = ErrosFormulario(
        nome = when {
            nome.isBlank() -> ErroCampo.OBRIGATORIO
            nome.trim().length > NOME_MAXIMO -> ErroCampo.NOME_LONGO
            else -> null
        },
        email = validarEmail(email),
        senha = when {
            senha.isEmpty() -> ErroCampo.OBRIGATORIO
            senha.length < SENHA_MINIMA -> ErroCampo.SENHA_CURTA
            else -> null
        },
    )
}
