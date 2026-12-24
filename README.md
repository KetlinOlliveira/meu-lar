<p align="center">
  <img src="docs/imagens/capa.png" alt="Meu Lar: um pedacinho de cada vez, até virar lar" width="100%">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-15111F?style=for-the-badge&logo=kotlin&logoColor=FCB072" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-15111F?style=for-the-badge&logo=jetpackcompose&logoColor=FCB072" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Firebase-15111F?style=for-the-badge&logo=firebase&logoColor=FCB072" alt="Firebase">
  <img src="https://img.shields.io/badge/em%20desenvolvimento-FCB072?style=for-the-badge" alt="Em desenvolvimento">
</p>

O Meu Lar é um aplicativo Android para montar o enxoval e a casa, cômodo por cômodo, no ritmo de quem está se mudando.

## Por que ele existe

Este projeto surgiu de uma necessidade que eu identifiquei: ter um aplicativo gratuito para montar o enxoval de forma prática e rápida. Quem vai montar uma casa precisa responder a três perguntas:

- **Quanto custa?** O app soma o que falta, com preços pesquisados que você pode trocar pelos seus.
- **O que comprar primeiro?** A lista vem na ordem de compra: o essencial antes, e do mais barato para o mais caro.
- **Quando fica pronta?** A previsão usa o que falta, o que você já guardou e quanto consegue guardar por mês.

## Telas

<!-- Para colocar os prints: salve cada um em docs/telas com o mesmo nome do arquivo atual. Não precisa mexer aqui. -->

| Questionário | O que já tenho | Casa | Painel do item |
| :---: | :---: | :---: | :---: |
| <img src="docs/telas/01-questionario.jpg" width="200" alt="Questionário inicial"> | <img src="docs/telas/02-ja-tenho.jpg" width="200" alt="Passo para marcar o que já tenho"> | <img src="docs/telas/03-casa.jpg" width="200" alt="Aba Casa com cômodos e lista de itens"> | <img src="docs/telas/04-item.jpg" width="200" alt="Painel de um item"> |

## O que já funciona e o que vem depois

**No código hoje**
- [x] Conta com e-mail e senha, e recuperação de senha
- [x] Questionário de 4 passos que monta o plano da casa
- [x] Catálogo com 68 itens, 56 deles com preço pesquisado, fonte e data
- [x] Aba Casa com cômodos, filtros por prioridade e lista na ordem de compra
- [x] Marcar como comprei, já tenho ou não preciso, e desfazer
- [x] Criar cômodos e itens próprios, e mudar preços
- [x] Início com o gatinho que guia os primeiros passos, a previsão e as próximas compras, e edição das respostas no Perfil
- [x] Casa em 3D: cada cômodo montado, com os itens que faltam em cinza e setas para passar de um cômodo ao outro
- [x] Cofrinho, com meta, quanto cada pessoa guardou e o que foi guardado mês a mês
- [x] Animação de abertura com a caixa de mudança
- [x] Lista de presentes para o chá de casa nova, com página pública e Pix
- [x] Animações e acabamento
- [x] Convite por link, QR Code ou código, para duas pessoas cuidarem da mesma casa

**Próximas etapas**
- [ ] Tarefas da mudança

## Design

<p align="center">
  <img src="docs/imagens/visual.png" alt="Seis ícones em 3D do app e a paleta de cores: fundo, cartão, ação, apoio, texto, essencial e importante" width="100%">
</p>

A ideia é que planejar a casa seja gostoso, sem cara de planilha.

- **Fundo escuro e poucas cores.** O laranja fica para as ações, então o olho sabe onde tocar.
- **Ícones próprios em 3D.** São 68 itens e 6 cômodos, modelados por código em Python com o Blender. Todos têm a mesma luz e as mesmas cores, para parecerem parte da mesma casa.
- **Prioridade com ícone, nome e cor.** Quem não distingue bem as cores também entende.
- **Conforto no uso.** Áreas de toque de pelo menos 48 dp, letra arredondada (Nunito) e respeito à opção do Android de remover animações.
- **Honestidade nos números.** Item sem preço pesquisado aparece como "sem preço", e o total avisa quantos ficaram de fora.

## Tecnologias

| Tecnologia | Por que está aqui |
| --- | --- |
| **Kotlin** | É a linguagem recomendada para Android. Também é meu primeiro projeto com ela. |
| **Jetpack Compose e Material 3** | A tela é escrita em Kotlin e se atualiza quando os dados mudam. |
| **ViewModel, StateFlow e Coroutines** | Guardam o estado da tela e levam os dados até ela sem travar o app. |
| **Hilt** | Entrega a cada classe o que ela precisa. Nos testes, versões falsas entram no lugar do Firebase. |
| **Firebase Authentication** | Cuida do login e da recuperação de senha. |
| **Cloud Firestore** | Sincroniza em tempo real e funciona sem internet. Dispensa manter um servidor próprio. |
| **JUnit e Firebase Emulator** | Testam os cálculos, os ViewModels e as regras de segurança sem tocar nos dados reais. |

O Firebase é usado só no plano gratuito.

## Arquitetura

O app tem um único módulo, dividido em três camadas. A tela nunca fala direto com o Firebase.

```mermaid
flowchart LR
    subgraph ui["ui"]
        Tela["Tela<br/>Compose"] <--> VM["ViewModel<br/>StateFlow"]
    end
    subgraph dados["dados"]
        Repo["Repositórios"]
        Cat["Catálogo<br/>JSON"]
    end
    subgraph dominio["dominio"]
        Regras["Modelos<br/>e cálculos"]
    end
    VM <--> Repo
    VM --> Regras
    Repo --> Cat
    Repo --> Regras
    Repo <--> FB[("Firebase")]
```

| Camada | O que faz | Por que é separada |
| --- | --- | --- |
| `ui` | Telas, componentes, tema e ViewModels | O visual muda sem mexer nas regras |
| `dominio` | Modelos, geração do plano e cálculos | É Kotlin puro, sem Android nem Firebase, então é rápido de testar |
| `dados` | Repositórios, Firestore e leitura do catálogo | Trocar a origem dos dados não afeta as telas |

```
app/src/main/java/com/ketlinolliveira/meular/
├── ui/         telas, componentes e tema
├── dominio/    modelos e cálculos
└── dados/      repositórios, Firestore e catálogo
firebase/       regras de segurança e testes das regras
web/            página pública da lista de presentes (HTML, CSS e JavaScript puros)
```

### Decisões que valem explicar

- **Dinheiro é inteiro, em centavos.** Assim não há erro de arredondamento. Um valor vazio é `null`, nunca zero.
- **A casa nasce em uma gravação só.** Casa, cômodos e itens são salvos juntos: ou grava tudo, ou nada.
- **O banco também confere.** As regras do Firestore negam tudo por padrão, e só os membros acessam a casa.
- **Os cálculos recebem a data de hoje como parâmetro.** O resultado é sempre o mesmo para a mesma entrada, o que facilita testar.

## Metodologia

O app é construído em 10 etapas pequenas. Cada uma tem escopo fechado e um critério de "pronto", com testes para as regras importantes, antes de passar para a próxima.

Uso o Claude como apoio na arquitetura, no código e nos ícones. O contexto e as regras que ele segue estão no [CLAUDE.md](CLAUDE.md).

## Como rodar

Você precisa do Android Studio e de uma conta no Firebase. O app roda em Android 8.0 ou mais novo.

1. Clone o repositório e abra no Android Studio.
   ```bash
   git clone https://github.com/KetlinOlliveira/meu-lar.git
   ```
2. No [console do Firebase](https://console.firebase.google.com), crie um projeto e registre um app Android com o pacote `com.ketlinolliveira.meular`.
3. Ative o login por e-mail e senha e o login anônimo (usado por quem abre a lista de presentes), e crie um banco Firestore.
4. Baixe o `google-services.json` e coloque na pasta `app/`. Ele não vai para o Git.
5. Publique as regras no seu projeto.
   ```bash
   cd firebase
   npm install
   npx firebase login
   npm run publicar-regras -- --project ID-DO-SEU-PROJETO
   ```
6. Volte para a raiz e instale no celular ou no emulador.
   ```bash
   ./gradlew installDebug
   ```
7. Para a página da lista de presentes, registre também um app da Web no mesmo projeto, copie `web/js/config.exemplo.js` para `web/js/config.js` e preencha com a configuração desse app (o `config.js` não vai para o Git). Depois publique no Firebase Hosting.
   ```bash
   cd firebase
   npx firebase apps:create WEB "Meu Lar" --project ID-DO-SEU-PROJETO
   npx firebase apps:sdkconfig WEB --project ID-DO-SEU-PROJETO
   npm run publicar-pagina -- --project ID-DO-SEU-PROJETO
   ```
   O link de cada lista fica em `https://ID-DO-SEU-PROJETO.web.app/l/...`.
8. Para o link do convite abrir direto no app, troque `hostPagina` em `app/build.gradle.kts` pelo endereço do seu projeto e ponha em `web/.well-known/assetlinks.json` o SHA-256 da sua chave. Depois publique a página de novo.

Para gerar o APK assinado e instalar no celular de outra pessoa, veja [docs/INSTALAR.md](docs/INSTALAR.md).

**Testes**

```bash
./gradlew test               # cálculos, plano e ViewModels
cd firebase && npm test      # regras de segurança (precisa do Java 25 ou mais novo)
cd web && npm test           # código Pix (BR Code), com o exemplo do manual do Banco Central
```

No Linux e no Mac, troque `./gradlew` por `sh gradlew`.

## Créditos

- As funcionalidades têm como inspiração o aplicativo Meu Kanto. O design e o código são próprios.
- Fonte [Nunito](licencas/Nunito-OFL.txt), sob a licença SIL Open Font License.
- Os preços são estimativas nacionais. A fonte e a data de cada um estão no [catálogo](app/src/main/assets/catalogo.json).

Projeto pessoal, sem fins lucrativos, feito por [Ketlin](https://github.com/KetlinOlliveira).
