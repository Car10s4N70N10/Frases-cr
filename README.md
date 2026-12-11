# Frases C.R — v1.2

Aplicativo de frases motivacionais da C.R Software, inspirado no desenho
"Daily Lift": tema escuro, abas Hoje / Populares / Recentes / Salvas,
cartão da frase do dia com fundo de montanha e lago, busca, frase
aleatória (botão "+"), favoritos salvos no aparelho e compartilhamento
no WhatsApp e em outros aplicativos.

- Package: `br.com.crsoftware.frases`
- Kotlin + Views tradicionais, sem bibliotecas externas
- 36 frases embutidas no app (offline) + frases novas da internet
- minSdk 26, targetSdk 34, versionCode 3, versionName 1.2

## Novidade da v1.2 — CR Ads oficial

Banner de publicidade da C.R Software (CR Ads, chave de parceiro
`frases-cr`) em faixa própria acima da navegação inferior, sem cobrir
o conteúdo nem a barra. Busca os anúncios ativos do painel do site
(`https://crsoftwarenews.pages.dev/sincronizacao.json`), troca a cada
~6 segundos, selo "PUBLICIDADE · CR ADS" e toque abre o link. Sem
internet ou sem anúncio ativo, o banner some (sem buraco) e o app
funciona normal. Nada mais mudou: abas, favoritas, busca online e
compartilhar seguem iguais, e a v1.2 instala por cima da v1.1 sem
perder as favoritas (mesma chave de assinatura).

## Novidade da v1.1 — frases da internet

Com internet, o app baixa frases novas da **ZenQuotes**
(`https://zenquotes.io/api/quotes`, 50 frases por vez, gratuita e sem
chave) ao abrir e pelo botão "⟳ Atualizar frases (internet)" na aba
Hoje. As frases baixadas ficam guardadas no aparelho e entram na lista
de Populares (e podem virar frase do dia), continuando disponíveis
sem internet depois. Sem internet, ou se a busca falhar, o app mostra
"Sem internet — mostrando as frases salvas" e continua normal com as
frases do aparelho.

**Idioma:** a ZenQuotes só tem frases em **inglês**. As frases baixadas
aparecem em inglês, com o autor. Não há tradução automática.

## Como abrir

1. Android Studio > **File > Open** > escolha a pasta do projeto.
2. Espere o **Gradle Sync** terminar (na primeira vez ele baixa o Gradle 8.7 sozinho).
3. Conecte o celular (Depuração USB ligada) ou use um emulador e aperte **Run**.

Versões usadas: Android Gradle Plugin 8.5.2, Gradle 8.7, Kotlin 1.9.24,
compileSdk 34, minSdk 26, JDK 17.

## Como funciona

- **Hoje:** uma frase por dia (sempre a mesma no mesmo dia), com botão
  de compartilhar, salvar e "Outra frase" para sortear uma diferente.
- **Populares:** lista de todas as frases em cartões, com autor,
  compartilhar e salvar.
- **Recentes:** as últimas frases que você viu.
- **Salvas:** as frases marcadas como favoritas, guardadas no aparelho.
- **Buscar:** na navegação inferior, busca por palavra na frase ou no autor.
- **"+" (meio da navegação):** sorteia uma frase nova e mostra na aba Hoje.
- **Perfil:** marca C.R Software, e-mail e site clicáveis.

## Assinatura

A chave de assinatura fica em `keystore/frases-cr.keystore` (cópia de
segurança em `~/workspace/tools/signing/`). **Nunca suba a keystore para
o GitHub** — o `.gitignore` já exclui `keystore/`, `*.keystore`, `build/`
e `.gradle/`. Com a mesma chave, as próximas versões instalam por cima
sem perder os favoritos.
