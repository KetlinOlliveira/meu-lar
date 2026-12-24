# Meu Lar

App Android para uma pessoa ou casal descobrir quanto custa montar a casa, o que comprar primeiro e quando ela fica pronta. Uso pessoal de duas pessoas e portfólio. Não será publicado na Play Store.

## Como trabalhar comigo
- Responda em português do Brasil. Nomes de domínio no código também em português, sem acento (`Comodo`, `precoEstimadoCentavos`).
- É meu primeiro projeto em Kotlin. No fim de cada etapa, explique em até 10 linhas os conceitos novos que usou e onde estão no código.
- Não invente dados. Preço, fator regional ou informação sem fonte fica nulo e aparece como pendente.
- Faça só a etapa pedida. Se algo estiver ambíguo e mudar o resultado, pergunte antes.
- Antes de adicionar uma biblioteca, confira a versão estável atual na documentação oficial. Não confie na memória para versões.
- Terminou quando compila, os testes passam e você me disse como testar no celular. Se algo não foi testado, diga.

## Tecnologia
- Kotlin, Jetpack Compose, Material 3, Navigation Compose, ViewModel com StateFlow, Coroutines, Hilt. minSdk 26. Um módulo `app`.
- Firebase no plano gratuito Spark: Authentication, Firestore, Hosting. Não use Cloud Functions nem Cloud Storage, pois exigem plano pago.
- Firebase pelo BoM, com os módulos principais (`firebase-auth`, `firebase-firestore`). Os módulos `-ktx` foram descontinuados.
- O cache offline do Firestore basta. Não use Room.
- Página da lista de presentes: HTML, CSS e JavaScript puros em `web/`, no Firebase Hosting.
- API REST com Retrofit e kotlinx.serialization, só para a Selic do Banco Central.
- Testes: JUnit para o domínio, MockWebServer para a API, Firebase Emulator para as regras de segurança.
- GitHub Actions (`.github/workflows/testes.yml`): roda os testes do app, das regras e da página a cada push. Usa `.github/google-services-ci.json`, que é falso e só serve para compilar.

## Pastas
```
app/src/main/java/com/ketlinolliveira/meular/
  dominio/   modelos e cálculos, sem Android nem Firebase
  dados/     repositórios, Firestore, catálogo
  ui/        tema, componentes, uma pasta por tela
app/src/main/assets/catalogo.json   itens e cômodos que entram no plano
app/src/main/assets/icones.json     galeria de ícones para criar itens e cômodos
app/src/main/assets/cenas/          posição dos itens na cena 3D de cada cômodo
firebase/    firestore.rules, firebase.json, testes das regras
web/         página pública da lista e do convite
```
Fluxo: tela → ViewModel → repositório → Firestore. A tela não acessa o Firebase.

## Dados no Firestore
Dinheiro é sempre inteiro em centavos (`Long`). Campo sem valor é `null`, nunca zero.
```
usuarios/{uid}            nome, email, casaAtivaId
casas/{casaId}            donoId, membros[uid] (máximo 2), fase, comQuem, uf, dataMudanca?,
                          guardarPorMesCentavos?, jaGuardadoCentavos, ultimoConvite?,
                          listaSlug?, metaCofrinhoCentavos?,
                          imovel { pretende, tipo, mobilia, quartos, banheiros, usoQuartos[] }
casas/{casaId}/comodos/{comodoId}   tipo, nome, ordem, icone?
casas/{casaId}/itens/{itemId}       comodoId, catalogoId?, nome, icone?, prioridade, ordem, situacao,
                          origem, precoEstimadoCentavos?, precoEditadoCentavos?, valorPagoCentavos?,
                          descontadoDoGuardadoCentavos, resolvidoEm?, atualizadoPor
casas/{casaId}/guardados/{id}       uid, valorCentavos, criadoEm
convites/{codigo}         casaId, criadoPor, expiraEm
listas/{slug}             casaId, titulo, mensagem, ativa, pix { chave, nome, cidade }?
listas/{slug}/itens/{itemId}        nome, icone, precoCentavos?, reservado
listas/{slug}/reservas/{itemId}     nome, mensagem?, uid
listas/{slug}/contribuicoes/{id}    nome, valorCentavos, mensagem?, situacao, uid
```
- `fase`: SONHANDO, VOU_ME_MUDAR, COMPREI_NA_PLANTA, JA_MORO
- `comQuem`: SOZINHO, PARCEIRO, AMIGOS
- `pretende`: ALUGAR, COMPRAR. `tipo`: APARTAMENTO, CASA, KITNET, REPUBLICA. `mobilia`: VAZIO, SEMI, MOBILIADO
- `usoQuartos`: DORMIR, VISITAS, CRIANCA, ESCRITORIO
- `prioridade`: ESSENCIAL, IMPORTANTE, PODE_ESPERAR
- `situacao`: FALTA, JA_TENHO, COMPREI, NAO_PRECISO
- `origem`: CATALOGO, IMOVEL, MANUAL
- `contribuicoes.situacao`: INFORMADA, CONFIRMADA
- `comodos.tipo`: o id do cômodo no catálogo, ou `personalizado` para o que a pessoa criou.
- Item do catálogo tem id fixo `{comodoId}_{catalogoId}`, para refazer o plano sem duplicar.

## Regras de cálculo
- Preço vigente = `precoEditadoCentavos`, senão `precoEstimadoCentavos`.
- Preço estimado = preço base do catálogo × fator do estado. Fator sem fonte = 1,00. Hoje todos estão assim, então a tela diz "estimativa nacional", nunca "preço da sua região".
- O preço base do catálogo é o meio de uma faixa pesquisada. `precoMinCentavos`, `precoMaxCentavos`, `precoFonte`, `precoData` e `precoConfianca` (ALTA ou MEDIA) ficam no catálogo e não são copiados para o Firestore.
- Resolvido = JA_TENHO ou COMPREI. NAO_PRECISO sai de todas as contas.
- Porcentagem montada = essenciais resolvidos ÷ essenciais válidos, arredondada. Exemplo: 2 de 16 = 13%.
- Falta do essencial = soma dos preços vigentes dos essenciais em FALTA.
- Meses = teto((falta − já guardado) ÷ guardar por mês), mínimo 0. Exemplo: R$ 5.820, nada guardado, R$ 900 por mês, em dezembro de 2026 = 7 meses = julho de 2027.
- Custo da casa inteira = soma dos valores pagos + preços vigentes de tudo que está em FALTA. Comprado sem valor pago informado usa o preço vigente.
- Porcentagem paga = já gasto ÷ (já gasto + falta da casa inteira), arredondada para baixo. Itens sem preço ficam fora das duas somas.

### Cofrinho
- Saldo = `jaGuardadoCentavos`, o único total. Guardar grava o valor em `guardados` e soma no saldo com `FieldValue.increment`, no mesmo lote; apagar tira, no mesmo lote. Um valor não é editado: para corrigir, apaga e registra de novo. De R$ 0,01 a R$ 100.000,00 por registro.
- Guardado por pessoa = soma dos registros dela. Usado em compras = soma de `descontadoDoGuardadoCentavos`. Outros valores = saldo + usado em compras − registros de quem está na casa hoje (o que havia antes, Pix, ajustes no Perfil, quem saiu). Pode ser negativo. A conta sempre fecha: guardado de cada um + outros − usado = saldo.
- Compra "descontada do guardado" diminui o saldo e não muda quanto cada pessoa guardou.
- Porcentagem = saldo ÷ alvo, arredondada para baixo, de 0 a 100. Alvo = meta, falta do essencial ou falta da casa inteira. Faltam = alvo − saldo, mínimo 0. Meses: a mesma conta do Início (a meta entra como total sem itens sem preço).
- Mês a mês: registros por pessoa nos últimos 5 meses, contando o atual, no fuso do relógio do app.
- Cofrinho individual com 1 membro, conjunto com 2 (decide `membros`, não `comQuem`). Não apaga um valor maior que o saldo: parte dele já foi gasta.
- Rendimento: estimativa sobre o saldo de hoje, sem novos valores e sem descontar imposto. Em 12 meses = saldo × taxa. Em 1 mês = saldo × ((1 + taxa)^(1/12) − 1). Arredonda para baixo. Nunca entra no saldo, na meta nem na previsão. Saldo zero ou negativo: sem cartão.
- Selic = série 1178 do Banco Central (efetiva, % ao ano), buscada no máximo uma vez por dia e guardada só no aparelho. Se a busca falha, vale a última taxa guardada. A tela sempre mostra a taxa e o dia dela. Sem nenhuma taxa, mostra "Tentar de novo"; nunca uma taxa fixa no código.
- Ordem de compra = prioridade, depois preço vigente crescente, depois `ordem`. Sem preço vai para o fim da sua prioridade.
- Próximos passos = os 3 primeiros itens em FALTA nessa ordem, na casa inteira.
- Todo total devolve também quantos itens ficaram sem preço, e a tela mostra essa quantidade. Havendo essencial sem preço, a previsão aparece como parcial.

## Visual
Layout inspirado no app Meu Kanto, identidade própria. Limpo, escuro, sem exagero.
- Fundo `#15111F`, cartão `#2C3848`, ação `#FCB072` com texto `#15111F`, apoio `#9FD8C4`.
- Texto `#F4F1EC`, texto secundário `#A9B4C0`.
- Essencial `#FF8A7A`, Importante `#F2D06B`, Pode esperar `#9FD8C4`. Sempre com ícone e nome, nunca só a cor.
- Só tema escuro. Cantos de 20 dp nos cartões, botões em formato de pílula, toque mínimo de 48 dp.
- Imagens em `res/drawable-nodpi/`, com nome `item_{id}`, `comodo_{id}` e `geral_{id}`.
- Texto de interface em `strings.xml`. Moeda e data em pt-BR.
- Respeite a opção do sistema de remover animações.
- Início: o gatinho guia com um balão de três passos (marcar o que já tem, guardar por mês, convidar; o último some quando a pessoa mora sozinha). O balão abre no primeiro passo que falta e passa sozinho a cada 5 s. Fechado no X, fica fechado naquele aparelho para aquela casa; com tudo feito, já começa fechado. Com o balão fechado, o gato é um botão que abre o balão de novo.
- Quatro abas: Início, Casa, Cofrinho e Perfil. Em tela estreita com letra grande, o nome da aba encolhe um pouco em vez de quebrar.
- Cofrinho: o porquinho 3D `cofrinho_porquinho` fica no meio do anel da meta, decorativo. No menu vai o ícone de uma cor só, `ic_cofrinho`. As cores das pessoas (`Cores.PessoaVoce`, `Cores.PessoaOutra`) são as mesmas nos avatares e nos gráficos.
- Mascote: um gatinho 3D, imagens `gato_*` em `res/drawable-nodpi/`, desenhado pelo componente `Mascote` (`ui/componentes/Mascote.kt`). No máximo um por tela, só em boas-vindas, Início, estado vazio, erro e comemoração. É decorativo: sem descrição para o leitor de tela.
- Abertura: fica em `ui/abertura/Abertura.kt` e dura 3,5 s. A caixa de mudança abre, os objetos saem, o nome entra e a tela seguinte aparece de cima para baixo, já no lugar. `ic_abertura_caixa.xml`, a tela de abertura do Android 12 ou mais novo, tem que ser igual ao primeiro quadro dela. Passa uma vez por início do app e não aparece com as animações desligadas.

## Ícones
- `icone` guarda o nome do arquivo sem extensão, por exemplo `comodo_varanda`. Nunca guarde o número de `R.drawable`, que muda a cada compilação.
- Ícone do cômodo = `icone`, senão `comodo_{tipo}`, senão `comodo_outro`. Refazer o plano preserva o `icone` e os cômodos `personalizado`.
- Ícone do item = `icone`, senão `item_{catalogoId}`, senão `geral_caixa`.
- Nome desconhecido, vindo de uma versão mais nova do app no outro celular, usa o substituto e não é apagado do banco.
- `icones.json` lista a galeria: `arquivo`, `tipo` (COMODO, ITEM, GERAL), `nome`, `grupo`, `palavras`. Ícone na galeria não é item do plano: só entra nas contas quando a pessoa cria o item.
- Novo ícone = imagem na pasta e linha em `icones.json`, sem mudar código.
- Não há envio de imagem própria, pois o armazenamento de arquivos exige plano pago.

## Cenas
Visão do cômodo montado em 3D: imagens prontas sobrepostas, não 3D em tempo real.
- `cena_{comodo}_fundo.webp` é o cômodo inteiro com todos os itens em cinza. `cena_{comodo}_{catalogoId}.webp` é o recorte colorido do item, com fundo transparente; desenhado na posição do JSON, cobre exatamente a versão cinza. O que está na frente já foi descontado do recorte, então a ordem de desenho não importa.
- `assets/cenas/{comodo}.json`: `comodo`, `fundo`, `largura`, `altura` e `itens` com `catalogoId`, `imagem`, `x`, `y`, `largura`, `altura`, `marcadorX`, `marcadorY`, tudo em pixels do fundo.
- A cena é achada por `Comodo.tipo`. Cômodo `personalizado` não tem cena e não mostra o cartão "Ver em 3D". Dois cômodos do mesmo tipo usam a mesma cena, cada um com os seus itens.
- Estados: resolvido (JA_TENHO ou COMPREI) fica colorido; FALTA fica cinza com marcador; NAO_PRECISO fica cinza, sem marcador, mas o toque abre o painel; item que não existe na casa fica cinza, sem marcador e sem toque.
- Casa em 3D: fica na aba Casa, no lugar da lista. Os números (itens, quanto falta, porcentagem) são do cômodo inteiro, os mesmos do cabeçalho da lista, e não só do que está desenhado. A fila "Itens do cômodo" ignora o filtro de prioridade e inclui o que não está na cena.
- As setas passam por todos os cômodos, na ordem da casa, e dão a volta. Cômodo sem cena entra na volta e mostra a imagem grande do cômodo no lugar da cena.
- O voltar sai do 3D para a lista no cômodo que a pessoa via. Pedido vindo do Início sempre abre a lista.
- O Início não usa a cena.
- Cômodo novo entra só com arquivos: imagens em `drawable-nodpi` e um JSON em `assets/cenas`, sem mudar código.
- A cena nunca muda as contas da casa. Tocar num item abre o mesmo painel da lista.

## Segurança
- Só membros leem e gravam a casa e o que está dentro dela. As regras exigem login por senha, pois visitantes da lista usam login anônimo.
- No Cofrinho, cada pessoa registra e apaga só os próprios valores, e as regras conferem que o saldo da casa mudou exatamente o mesmo valor na mesma gravação.
- `convites` e `listas`: permitir `get` por código, negar `list`. Códigos aleatórios de `SecureRandom`, com pelo menos 10 caracteres.
- Nunca versione `google-services.json`, chaves de assinatura, senhas nem a chave Pix.

## Fora do escopo
Comparar preços em lojas, assinatura, política de privacidade, termos de uso, receber ou confirmar Pix automaticamente.
