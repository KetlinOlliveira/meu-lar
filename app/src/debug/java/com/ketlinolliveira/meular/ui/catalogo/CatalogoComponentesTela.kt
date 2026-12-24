package com.ketlinolliveira.meular.ui.catalogo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ketlinolliveira.meular.R
import com.ketlinolliveira.meular.dominio.Dinheiro
import com.ketlinolliveira.meular.dominio.Prioridade
import com.ketlinolliveira.meular.ui.componentes.Aviso
import com.ketlinolliveira.meular.ui.componentes.BarraProgresso
import com.ketlinolliveira.meular.ui.componentes.BotaoPrincipal
import com.ketlinolliveira.meular.ui.componentes.BotaoSecundario
import com.ketlinolliveira.meular.ui.componentes.CampoDinheiro
import com.ketlinolliveira.meular.ui.componentes.CampoSenha
import com.ketlinolliveira.meular.ui.componentes.CampoTexto
import com.ketlinolliveira.meular.ui.componentes.Cartao
import com.ketlinolliveira.meular.ui.componentes.ContadorMaisMenos
import com.ketlinolliveira.meular.ui.componentes.EtiquetaPrioridade
import com.ketlinolliveira.meular.ui.componentes.Mascote
import com.ketlinolliveira.meular.ui.componentes.OpcaoSelecionavel
import com.ketlinolliveira.meular.ui.componentes.PoseGato
import com.ketlinolliveira.meular.ui.componentes.SeletorSegmentado
import com.ketlinolliveira.meular.ui.tema.Cores
import com.ketlinolliveira.meular.ui.tema.Medidas
import com.ketlinolliveira.meular.ui.tema.MeuLarTema

// Textos de demonstração ficam aqui de propósito: esta tela só existe no debug
// e não deve poluir o strings.xml do app.

private enum class Pretende(val rotulo: String) { ALUGAR("Alugar"), COMPRAR("Comprar") }
private enum class Mobilia(val rotulo: String) { VAZIO("Vazio"), SEMI("Semimobiliado"), MOBILIADO("Mobiliado") }

@OptIn(ExperimentalLayoutApi::class) // FlowRow
@Composable
fun CatalogoComponentesTela(onVoltar: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Medidas.EspacoTela),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVoltar) {
                Icon(painterResource(R.drawable.ic_voltar), contentDescription = stringResource(R.string.voltar))
            }
            Text(stringResource(R.string.catalogo_titulo), style = MaterialTheme.typography.headlineSmall)
        }

        Secao("Mascote (toque para pular)") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PoseGato.entries.forEach { pose ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Mascote(pose, ladoDp = 140.dp)
                        Text(pose.name, style = MaterialTheme.typography.labelMedium, color = Cores.TextoSecundario)
                    }
                }
            }
        }

        Secao("Botões") {
            BotaoPrincipal("Montar meu plano", onClick = {}, modifier = Modifier.fillMaxWidth())
            BotaoPrincipal("Adicionar item", onClick = {}, icone = R.drawable.ic_mais)
            BotaoSecundario("Agora não", onClick = {}, modifier = Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoPrincipal("Desabilitado", onClick = {}, habilitado = false)
                BotaoSecundario("Desabilitado", onClick = {}, habilitado = false)
            }
        }

        Secao("Cartão") {
            Cartao(modifier = Modifier.fillMaxWidth()) {
                Text("Falta do essencial", style = MaterialTheme.typography.titleSmall, color = Cores.TextoSecundario)
                Text(Dinheiro.formatar(582_000), style = MaterialTheme.typography.headlineMedium)
                Text("estimativa nacional", style = MaterialTheme.typography.bodySmall, color = Cores.TextoSecundario)
            }
            Cartao(modifier = Modifier.fillMaxWidth(), onClick = {}) {
                Text("Cartão tocável", style = MaterialTheme.typography.titleMedium)
                Text("O cartão inteiro é área de toque.", color = Cores.TextoSecundario)
            }
        }

        Secao("Etiqueta de prioridade") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Prioridade.entries.forEach { EtiquetaPrioridade(it) }
            }
        }

        Secao("Opção selecionável (escolha única)") {
            var escolhida by remember { mutableIntStateOf(0) }
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Estou sonhando" to "Ainda não tenho data",
                    "Vou me mudar" to "Já sei mais ou menos quando",
                    "Já moro" to null,
                ).forEachIndexed { i, (titulo, descricao) ->
                    OpcaoSelecionavel(
                        titulo = titulo,
                        descricao = descricao,
                        selecionada = escolhida == i,
                        onClick = { escolhida = i },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Secao("Opção selecionável (várias)") {
            var marcadas by remember { mutableStateOf(setOf("Dormir")) }
            listOf("Dormir", "Visitas", "Escritório").forEach { uso ->
                OpcaoSelecionavel(
                    titulo = uso,
                    selecionada = uso in marcadas,
                    onClick = { marcadas = if (uso in marcadas) marcadas - uso else marcadas + uso },
                    icone = R.drawable.ic_casa,
                    multipla = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Secao("Seletor segmentado") {
            var pretende by remember { mutableStateOf(Pretende.ALUGAR) }
            SeletorSegmentado(Pretende.entries, pretende, { it.rotulo }, { pretende = it })
            var mobilia by remember { mutableStateOf<Mobilia?>(null) }
            SeletorSegmentado(Mobilia.entries, mobilia, { it.rotulo }, { mobilia = it })
            Text("Sem escolha: ${mobilia?.rotulo ?: "nenhuma ainda"}", color = Cores.TextoSecundario)
        }

        Secao("Contador") {
            var quartos by remember { mutableIntStateOf(2) }
            var banheiros by remember { mutableIntStateOf(1) }
            ContadorMaisMenos("Quartos", quartos, { quartos = it }, Modifier.fillMaxWidth(), minimo = 0, maximo = 6)
            ContadorMaisMenos("Banheiros", banheiros, { banheiros = it }, Modifier.fillMaxWidth(), minimo = 1, maximo = 4)
        }

        Secao("Campo de dinheiro") {
            var preco by remember { mutableStateOf<Long?>(null) }
            var guardado by remember { mutableStateOf<Long?>(0L) }
            CampoDinheiro("Preço", preco, { preco = it }, Modifier.fillMaxWidth())
            CampoDinheiro("Já guardado", guardado, { guardado = it }, Modifier.fillMaxWidth())
            Text(
                "Preço: ${preco?.let { "$it centavos" } ?: "vazio (null)"}\nJá guardado: ${guardado?.let { "$it centavos" } ?: "vazio (null)"}",
                color = Cores.TextoSecundario,
            )
        }

        Secao("Campo de texto e senha") {
            var email by remember { mutableStateOf("") }
            var senha by remember { mutableStateOf("") }
            CampoTexto("E-mail", email, { email = it }, Modifier.fillMaxWidth())
            CampoTexto("Com erro", "ana@", {}, Modifier.fillMaxWidth(), erro = "Confira o e-mail.")
            CampoSenha("Senha", senha, { senha = it }, Modifier.fillMaxWidth(), dica = "Pelo menos 6 caracteres")
        }

        Secao("Aviso") {
            Aviso("E-mail ou senha incorretos. Confira e tente de novo.")
            Aviso("Se houver uma conta com ana@exemplo.com, o link já está a caminho.", erro = false)
        }

        Secao("Barra de progresso") {
            BarraProgresso(13, rotulo = "Essenciais resolvidos", modifier = Modifier.fillMaxWidth())
            BarraProgresso(0, modifier = Modifier.fillMaxWidth())
            BarraProgresso(100, rotulo = "Pronto", cor = Cores.Acao, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Secao(titulo: String, conteudo: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, color = Cores.Apoio)
        conteudo()
    }
}

@Preview(name = "Fonte normal", showBackground = true, backgroundColor = 0xFF15111F, heightDp = 2400)
@Preview(name = "Fonte 200%", showBackground = true, backgroundColor = 0xFF15111F, heightDp = 3600, fontScale = 2f)
@Composable
private fun CatalogoPreview() {
    MeuLarTema { CatalogoComponentesTela(onVoltar = {}) }
}
