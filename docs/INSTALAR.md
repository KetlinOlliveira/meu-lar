# Instalar o Meu Lar em outro celular

O Meu Lar não está na Play Store. Este guia mostra como gerar o APK assinado e instalar no celular de outra pessoa.

Conferido em 23/12/2026 nestas páginas oficiais:

- [Distribuição limitada](https://developer.android.com/developer-verification/guides/limited-distribution)
- [Perguntas frequentes da verificação](https://developer.android.com/developer-verification/guides/faq)
- [Verificação de desenvolvedor](https://developer.android.com/developer-verification)
- [Android Developer Console](https://developer.android.com/developer-verification/guides/android-developer-console)

As regras estão mudando. Confira essas páginas de novo antes de seguir.

## 1. Gerar o APK de release assinado

A chave fica fora do projeto. O arquivo `keystore.properties`, na raiz do projeto, diz onde ela está e qual é a senha. Esse arquivo não vai para o Git. O modelo é `keystore.properties.exemplo`.

```
./gradlew assembleRelease
```

O APK sai em `app/build/outputs/apk/release/app-release.apk`.

Para conferir a assinatura (o `apksigner` fica em `Android/Sdk/build-tools/<versão>/`):

```
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

O SHA-256 tem de ser `47:59:C3:…:19:CE:3F`, o mesmo que está em `web/.well-known/assetlinks.json`.

**Antes de mandar uma versão nova, aumente `versionCode` em `app/build.gradle.kts`.** Sem isso, o Android não instala por cima da versão anterior.

**Guarde a chave (`meular.jks`) e a senha em dois lugares.** Se perder a chave, as versões novas não instalam por cima da que já está no celular. A pessoa teria de desinstalar o app e começar de novo. Os dados não se perdem, porque ficam no Firestore.

## 2. O que muda com a verificação de desenvolvedor

Desde 30/09/2026, no Brasil, o Android exige que o app seja de um desenvolvedor verificado. A exigência vale para quem instala em aparelho certificado com Android 8 ou mais novo. No resto do mundo, ela começa em 2027.

As páginas oficiais não dizem a mesma coisa sobre quem instala o APK direto:

- A página de distribuição limitada diz que pacote não registrado "não poderá mais ser instalado" em aparelhos certificados dessas regiões.
- A FAQ diz que o prazo de 30/09 vale só para as "lojas participantes". Para quem instala o APK direto, ela diz que as exigências "ainda não se aplicam".

Por isso, o caminho mais seguro é registrar o app na conta de distribuição limitada (passo 4). A instalação por cabo (passo 3) funciona de qualquer jeito.

## 3. Instalar por cabo (ADB): sempre funciona

Segundo a FAQ, apps instalados por ADB não precisam de verificação.

1. No celular da outra pessoa, ative as Opções do desenvolvedor: Configurações > Sobre o telefone > Informações do software > toque 7 vezes em "Número de compilação". Esse é o caminho no Samsung; em outras marcas o nome dos menus muda um pouco.
2. Em Opções do desenvolvedor, ligue "Depuração USB".
3. Ligue o celular no computador com cabo. No celular, aceite "Permitir depuração USB".
4. No computador, rode:

   ```
   adb install -r app/build/outputs/apk/release/app-release.apk
   ```

5. Depois de instalar, a depuração USB pode ser desligada.

## 4. Distribuição limitada: instalar sem cabo

Esta conta é para estudantes e hobbistas, sem fins comerciais. Ela é gratuita e não pede documento de identidade. Com ela, você compartilha o app com até 50 aparelhos que os donos autorizaram.

### O que você precisa

- Uma conta Google com verificação em duas etapas ligada.
- Um perfil de pagamentos do Google, que guarda nome e endereço. Não há cobrança.
- Um e-mail de contato. Ele não aparece publicamente.

### Passos

1. Crie a conta em <https://android.google.com/developerconsole/developers> e escolha o tipo para estudante ou hobbista.
2. Na página de pacotes (Packages), cadastre o nome do pacote `com.ketlinolliveira.meular`.
3. Informe o SHA-256 da chave de release (o do passo 1). O status fica "Em análise".
4. Se o console pedir prova de que o pacote é seu, ele mostra um trecho para colocar na pasta `assets` do APK. Assine o APK com a mesma chave e envie.
5. Espere o status "Registrado". Chega um e-mail quando isso acontecer.
6. Autorize o celular da outra pessoa. A página oficial diz só que isso é feito com "QR Code ou link, consentimento no aparelho e registro no Android Developer Console". Ela não detalha o passo a passo. Siga o que o console mostrar e anote aqui os passos que funcionaram.
7. Mande o APK para a outra pessoa (WhatsApp, Drive, e-mail).

### No celular de quem recebe

1. Abra o APK pelo app em que ele chegou (Arquivos, WhatsApp, Drive).
2. Se o Android pedir, permita "Instalar apps desconhecidos" para esse app.
3. Toque em Instalar.

Se o Android recusar o app por falta de verificação, use a instalação por cabo (passo 3).

## 5. Depois de instalar: o link do convite

O link `https://meu-lar-c95d9.web.app/convite/…` deve abrir direto no app. O Android confere isso com o arquivo `https://meu-lar-c95d9.web.app/.well-known/assetlinks.json`. Esse arquivo lista as chaves de release e de debug.

Se o link abrir no navegador:

1. Vá em Configurações > Apps > Meu Lar > Abrir por padrão.
2. Confira se o endereço `meu-lar-c95d9.web.app` aparece como verificado. Se não aparecer, toque em "Adicionar link" e marque-o.

Pelo computador, com o celular no cabo, dá para ver o estado:

```
adb shell pm get-app-links com.ketlinolliveira.meular
```

Mesmo sem o link, o convite funciona. No app, vá em Perfil > Recebi um convite e digite o código.
