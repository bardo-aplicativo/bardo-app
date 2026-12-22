# CLAUDE.md — Bardo

> Leia este arquivo inteiro antes de escrever qualquer código neste repositório.
> Ele registra decisões já tomadas entre as equipes. Não reabra essas decisões no código:
> se algo aqui parecer errado, **pare e pergunte** em vez de "corrigir" por conta própria.

Itens marcados com `⏳ PENDENTE` ainda não foram decididos. Enquanto estiverem pendentes,
não invente um valor: use o placeholder indicado e avise no PR.

---

## 1. O que é o Bardo

O Bardo é um app Android que ensina violão para iniciantes, ouvindo o aluno tocar pelo microfone.
Ele funciona como um **sistema tutor inteligente**: modela o que o aluno já domina e escolhe o próximo exercício a partir disso.
Projeto da disciplina de Design Digital, feito por equipes de estudantes de Design, com o Claude como líder técnico.

**Stack:** Kotlin · Jetpack Compose · Android (minSdk a definir no `build.gradle`) · designs vindos do Figma via MCP · repositório `bardo-aplicativo/bardo-app` no GitHub · contas de usuário para salvar e sincronizar progresso.

**Plataforma e licença:** Android; a versão para iPhone está em preparação desde 2026-12-08 (seção 16); no navegador, o app completo, em https://tourmaline-narwhal-8d28f3.netlify.app (seção 17) · código aberto sob GPL-3.0. Ver seção 4.

**Fatia de novembro:** três aulas, e o único acorde avaliado é o **Mi menor (Em)**. Não é Lá menor. Ver seção 11.
**Desde 2026-12-15**, a pedido da equipe, os outros acordes abertos também têm aula guiada (seção 11, "Aulas de outros acordes"); a aula 3 continua sendo a do Mi menor.

---

## 2. Arquitetura: as quatro camadas do tutor

O app segue o modelo clássico de sistema tutor inteligente. Cada camada tem um pacote próprio e
**só conversa com as vizinhas pelas interfaces públicas** descritas abaixo.

| Camada | Pacote | O que mora aqui | O que NÃO mora aqui |
|---|---|---|---|
| **Domínio** | `app.bardo.domain` | O conhecimento de violão: notas, cordas, acordes, trastes, afinação, o catálogo de habilidades (*skills*) e os pré-requisitos entre elas. Também a **detecção de áudio** (captura do microfone e identificação de nota, uma corda por vez; ver seções 3 e 4). | Nada sobre o aluno específico. Nada de UI. |
| **Tutoria** | `app.bardo.tutoring` | A pedagogia: qual exercício vem depois, quando dar dica, quando revisar, quando avançar de faixa de maestria. Lê o modelo do aluno e o catálogo do domínio e decide. | Cálculo de probabilidade (isso é do Aluno). Desenho de tela. |
| **Aluno** | `app.bardo.learner` | O modelo do aluno: estado de maestria por habilidade (**BKT**), histórico de tentativas, persistência local e sincronização com a conta. | Regras pedagógicas. Conhecimento musical. |
| **Interface** | `app.bardo.ui` | Telas em Compose, componentes, tema (cores, tipografia), navegação, feedback visual e sonoro. | Lógica de decisão. A UI **mostra** o que a Tutoria decidiu; nunca decide sozinha. |

Fluxo de uma tentativa:

```
Microfone → [Domínio: detecção] → resultado (acertou/errou + o que tocou)
         → [Aluno: BKT atualiza P(domínio)] → [Tutoria: decide próximo passo]
         → [Interface: mostra feedback e próximo exercício]
```

Regras:
- A Interface nunca importa nada de `learner` diretamente; ela recebe estado via ViewModel que fala com `tutoring`.
- Contas (login, senha) ficam em `app.bardo.account`, fora das quatro camadas. As telas de conta (`app.bardo.ui.auth`) e o "Sair" da Home falam com ele só pelos ViewModels, através da interface `AuthRepository`. As contas ficam no **Supabase** (`SupabaseAuthRepository`, ver seção 10); o login de mentira (`FakeAuthRepository`) só é usado nos testes. O celular guarda só o nome e o e-mail da última conta que entrou (`KnownAccountStore`), para abrir em "Bem vindo de volta"; nunca a senha.
- O Domínio não conhece o Aluno. Detecção de áudio devolve um resultado; quem interpreta é a Tutoria.
- Lógica nova vai na camada certa mesmo que "fique mais fácil" colocar em outra.

---

## 3. Decisão: corda vs acorde

Decidido em 2026-11-06, para a primeira versão. A unidade básica de detecção é a **corda**:
o aluno monta o acorde, toca as cordas uma a uma e o app confere cada uma.

| Aspecto | Decisão |
|---|---|
| Motivo | Usa a detecção monofônica já validada, sem o risco da polifônica. O feedback por corda ensina mais que "certo ou errado". |
| Domínio | Cada acorde é uma lista de 6 cordas, cada uma com casa, dedo e nota esperada, ou "não tocar" (X). |
| Detecção de áudio | Uma nota por vez. Devolve, por corda: acertou/errou, tipo de erro (corda solta, outra nota, abafada, quase certa), nota ouvida e nota esperada. |
| BKT | A habilidade é o **acorde inteiro**: um P(L) por acorde. O resultado de cada corda fica no histórico, para as dicas da Tutoria. Ver seção 5. |

> Fora da v1: avaliar o acorde tocado de uma vez, troca de acordes no tempo da música, ritmo e batida.
> A "prática livre" do acorde inteiro, no fim do exercício, **não é avaliada**. O código não deve fingir que avalia.
> (Revisto em 2026-12-09, abaixo: o acorde inteiro e o tempo passaram a ser avaliados na etapa 6 da aula 3; a troca de acordes continua fora.)

**Revisto em 2026-12-09**, a pedido da equipe: o app também vai avaliar o **acorde inteiro tocado de uma vez** (rasgueado) e **cobrar o tempo**, numa aula em rolagem lateral (os acordes vêm andando pelo braço do violão, no estilo dos jogos de ritmo, na horizontal). A conferência corda por corda continua na aula 3.

| Aspecto | Decisão |
|---|---|
| Detecção do acorde inteiro | `ChordStrumListener` e `ChordStrumChecker`, em `app.bardo.domain.audio`. O app sabe qual acorde espera: não reconhece acordes, só confere este. Pelo som bruto do microfone (`PitchDetector.Listener.onSamples`), acha as frequências que se destacam (`SpectrumPeaks`): **uma nota fora do acorde** (dedo na casa errada, corda errada; ex.: Sol♯ no lugar do Sol, o Mi maior) deixa o acorde errado; **uma corda que não soou** também, mas só as cordas cuja nota nenhuma outra corda faz (no Mi menor, a 5ª e a 3ª). A 6ª corda (grave demais para o microfone do celular, seção 4) e as cordas que repetem um harmônico de uma corda mais grave não são conferidas uma a uma. |
| Quando o aluno tocou | Pela subida do volume, com precisão de poucos milissegundos (`Strum.atSeconds`). O resultado do acorde chega cerca de meio segundo depois do toque. |
| Valores provisórios | Nota fora do acorde até `20` dB abaixo do pico mais alto; corda soou se a nota está até `35` dB abaixo; pico precisa se destacar `12` dB do som em volta; toque novo com subida de `6` dB. Trocar pelos medidos com gravações de violão de verdade. |
| Tentativa e tempo | Decidido em 2026-12-09, a pedido da equipe: na aula com tempo, **a passada inteira é uma tentativa** do BKT (`StrumAttempt`), certa se **80%** das batidas saíram com o acorde certo e no tempo; o tempo vale até **0,15 s** antes ou depois da batida (`StrumTiming`). Um toque a mais de meio tempo de qualquer batida é ignorado; a primeira batida perto de um tempo decide esse tempo; um tempo sem toque conta como perdido. Parar no meio não conta como tentativa. Detalhes na seção 5. |
| Onde aparece | Etapa 6 da aula 3, **"Tocar junto"** (seção 11): os acordes vêm da direita, pelo braço do violão deitado, até a linha amarela (`TimedStrumScreen`, `app.bardo.tutoring.rhythm.TimedStrumController`). |
| `⏳ PENDENTE` | O atraso do microfone de cada celular: até medir, vale `0,05` s para todos (`StrumTiming.INPUT_LATENCY_SECONDS`, provisório). |

**Revisto em 2026-12-09**, a pedido da equipe: o app também vai avaliar o **acorde inteiro tocado de uma vez** (rasgueado) e **cobrar o tempo**, numa aula em rolagem lateral (os acordes vêm andando pelo braço do violão, no estilo dos jogos de ritmo, na horizontal). A conferência corda por corda continua na aula 3.

| Aspecto | Decisão |
|---|---|
| Detecção do acorde inteiro | `ChordStrumListener` e `ChordStrumChecker`, em `app.bardo.domain.audio`. O app sabe qual acorde espera: não reconhece acordes, só confere este. Pelo som bruto do microfone (`PitchDetector.Listener.onSamples`), acha as frequências que se destacam (`SpectrumPeaks`): **uma nota fora do acorde** (dedo na casa errada, corda errada; ex.: Sol♯ no lugar do Sol, o Mi maior) deixa o acorde errado; **uma corda que não soou** também, mas só as cordas cuja nota nenhuma outra corda faz (no Mi menor, a 5ª e a 3ª). A 6ª corda (grave demais para o microfone do celular, seção 4) e as cordas que repetem um harmônico de uma corda mais grave não são conferidas uma a uma. |
| Quando o aluno tocou | Pela subida do volume, com precisão de poucos milissegundos (`Strum.atSeconds`). O resultado do acorde chega cerca de meio segundo depois do toque. |
| Valores provisórios | Nota fora do acorde até `20` dB abaixo do pico mais alto; corda soou se a nota está até `35` dB abaixo; pico precisa se destacar `12` dB do som em volta; toque novo com subida de `6` dB. Trocar pelos medidos com gravações de violão de verdade. |
| `⏳ PENDENTE` | O que conta como tentativa no BKT numa aula com tempo (seção 5), a tolerância de tempo (quanto antes ou depois da batida ainda vale) e o atraso do microfone de cada celular. Até decidir, a detecção do acorde inteiro **não entra no BKT** e nenhuma tela a usa. |

**Revisto em 2026-12-15**, a pedido da equipe: o "Tocar junto" também **troca de acorde no tempo**, de compasso em compasso (`ChordTrack`, faixas em `PlayAlongCatalog`), aberto pelo card **"Músicas infantis"** (`PlayAlongListScreen`). Sem mudar a detecção: um `ChordStrumListener` por acorde da faixa ouve o mesmo som, e cada batida só aceita o resultado do acorde que ela pede. Cada acorde da faixa ganha a própria tentativa no BKT (seção 5). As faixas são exercícios provisórios (dois compassos de cada acorde, 60 tempos por minuto) até a equipe escolher músicas.
Acima dessas faixas (desde 2026-12-18), o Tom num balão aponta a próxima troca a treinar, com a mesma regra das melodias (`PlayAlongCatalog.trackCheer`: a primeira sem estrela, depois a primeira sem 3 estrelas; não muda o que abre). Durante a passada, a tela mostra o **próximo acorde** ("Próximo acorde: Lá menor") para o aluno se preparar para a troca, com o desenho dele ao lado (`ChordBox`, desde 2026-12-18). No fim da passada (desde 2026-12-18), cada acorde aparece numa linha com o desenho (maior num tablet ou computador, 700 dp ou mais), as batidas certas e uma barra, e o que saiu pior ganha um contorno amarelo, "Treinar mais" e a frase "Treine mais o <acorde>: foi o acorde que mais escapou nesta música." (`TimedStrumState.Summary.toPractise`: a menor parte de batidas certas, o primeiro no empate; nada com um acorde só ou com todos inteiros). Nessa linha, **"Ouvir"** toca o acorde como ele deve soar (desde 2026-12-18, `ListenChordChip`) e **"Abrir a aula do <acorde>"** leva à aula guiada daquele acorde (seção 11). Não muda o BKT.

**Variações de cada acorde** (pedido da equipe em 2026-12-18: primeiro "a aula do side scroll pode ter infinitas possibilidades, crie umas 4 variações" para o Mi menor, depois "faça o mesmo com as outras aulas"): no mesmo Tocar junto, seção **"Variações de cada acorde"**, o aluno escolhe um dos 13 acordes das aulas e vê **quatro faixas** dele, a 60 tempos por minuto (`app.bardo.tutoring.lesson.ChordVariations`, provisórias): **"Batida longa"** (uma batida no 1 de cada compasso, 8 compassos), **"Duas batidas"** (nos tempos 1 e 3, 6 compassos), **"Valsa em 3"** (compasso de 3 tempos, 6 compassos) e o acorde trocando com um **parceiro** a poucos dedos de distância: o maior ou menor da mesma nota ("Menor e maior": Em e E, Am e A, Dm e D, e o contrário nos maiores), o mesmo acorde sem a sétima ("Com e sem sétima": E7 e E, A7 e A, D7 e D, G7 e G) ou um vizinho comum ("Acorde vizinho": C e Am, G e C, B7 e E). Uma faixa pode pedir batida só em alguns tempos do compasso (`ChordTrack.strumBeats`): nos outros, o aluno só conta, e um toque ali é ignorado, pela regra de sempre (mais de meio tempo de qualquer batida pedida). Sem mudar a detecção. **BKT:** a mesma regra das faixas de acordes (seção 5), uma tentativa por acorde, contando só as batidas pedidas. Cada variação tem o próprio recorde (`PlayAlongCatalog.trackSongId`; as do Mi menor mantêm os nomes `em_long`, `em_half`, `em_waltz` e `em_e`) e, em cada acorde, abrem uma depois da outra, a partir da primeira, que já vem aberta (seção 18). As variações não contam no card "Músicas infantis" da Home, que conta só as músicas. O card mostra o desenho do acorde e o ritmo de um compasso em bolinhas (cheia = toca, vazia = conta; `BeatPattern`). Na escolha do acorde, cada botão mostra uma bolinha por variação, cheia nas que já têm estrela (`ChordVariations.starred`, desde 2026-12-18); quando os botões não cabem numa linha, as linhas ficam do mesmo tamanho (7 e 6 num tablet em pé, desde 2026-12-22; antes, 10 e 3; e 5, 4 e 4 num celular em pé, em vez de 5, 5 e 3). A lista abre no primeiro acorde, na ordem das aulas, que ainda tem variação sem estrela (`ChordVariations.chordToPlay`), até o aluno escolher outro. Num celular deitado (desde 2026-12-18), a escolha do acorde fica numa linha só, que desliza para o lado e já mostra o acorde escolhido, e a frase "Escolha o acorde…" some, para os cards aparecerem sem rolar. Acima da escolha, o Tom num balão diz quantas variações do acorde escolhido ainda faltam para ganhar estrela.

**Músicas como aulas, em trilha** (pedido da equipe em 2026-12-18: "crie músicas como aulas, crie as sequências harmônicas. Coloque as aulas seguindo para baixo estilo Duolingo"): no começo do Tocar junto, a **"Trilha de músicas"** desce em **unidades**, uma depois da outra: **"Primeiros acordes menores"** (Em, Am, Dm), **"Primeiros acordes maiores"** (C, G, D, A, E), **"Primeiros acordes com sétima"** (E7, A7, D7, G7, B7) e **"Primeiros acordes com pestana"**. Cada música é uma **sequência harmônica** conhecida (i–iv, i–iv–v, I–IV, I–IV–V, I–V–vi–IV, blues de 12 compassos…) com nome criado para o app ("Ciranda da lua", "Quadrilha na praça", "Blues do Tom"…; músicas próprias, de ninguém mais), a 60 tempos por minuto, com batida em todos os tempos, nos tempos 1 e 3 ou em valsa (`app.bardo.tutoring.lesson.SongPath`, provisório: trocar só ali). Cada unidade só usa acordes das aulas dela e das anteriores. As músicas formam **uma fila só, de unidade em unidade**: a primeira vem aberta e cada uma abre com 1 estrela na anterior (seção 18); "Próxima música" segue a trilha. Cada música tem o próprio recorde (`path-<id>`) e conta no card "Músicas infantis" da Home, que mostra **"Próxima: <música>"**, a primeira da trilha ainda sem estrela (`SongPath.nextToEarn`, desde 2026-12-18). **BKT:** a mesma regra das faixas de acordes (seção 5). Logo abaixo do Tom, um botão grande, **"Começar: <música>"** ou **"Continuar: <música>"**, abre a primeira música da trilha ainda sem estrela (`SongPath.nextToEarn`, desde 2026-12-18). Num celular deitado (menos de 480 dp de altura, desde 2026-12-22), o Tom e esse botão ficam lado a lado (numa linha de no máximo 720 dp, no meio), para a primeira unidade aparecer sem rolar. Num computador ou tablet deitado (`isLowWideWindow`, desde 2026-12-22), também: numa tela de 1024 × 600, a primeira unidade começava na borda de baixo. Embaixo dele, se alguma música tem **só 1 estrela**, o botão **"Revisar: <música>"** abre a de recorde mais baixo entre elas, para o aluno ganhar mais estrelas (`SongPath.toReview`, desde 2026-12-18; não muda o BKT nem o que abre). No topo, o **Tom num balão** anima o aluno conforme o progresso ("Vamos começar com …", "Faltam 2 músicas para concluir …", "Você terminou a trilha toda!"; `SongPath.cheer`). Cada unidade mostra os **acordes novos** que ela traz ("Acordes novos: Em · Am · Dm"; `SongPath.newChords`, desde 2026-12-18), com um botão **"Ouvir"** para cada um, que toca o acorde com o mesmo violão da trilha (num celular pequeno, com menos de 400 dp de largura, desde 2026-12-22, "Ouvir:" fica numa linha própria, para os três acordes da unidade caberem juntos na linha de baixo; num celular dobrável fechado, com menos de 300 dp, os botões ficam mais estreitos, para o mesmo; nas unidades com cinco acordes novos, num celular em pé, com menos de 480 dp, desde 2026-12-22, "Ouvir:" fica em cima e os botões descem três e dois, em vez de o quinto ficar sozinho na linha de baixo) e quantas músicas já têm estrela, numa barra que enche; com todas, "Unidade concluída!", também no fim da passada que fecha a unidade (`SongPath.unitDone`). Até lá, o fim de cada passada de uma música da trilha mostra quanto falta na unidade ("Primeiros acordes menores: 1 de 3 músicas com estrela", com uma barra; desde 2026-12-18). Numa janela baixa (menos de 480 dp, o celular deitado), os cards da trilha ficam mais baixos e mais largos (`BardoLessonCard`, `compact`). Num computador (900 dp de largura ou mais e menos de 1000 dp de altura, desde 2026-12-18; desde 2026-12-22, qualquer janela com 900 dp ou mais e mais larga que alta, para valer também numa tela Full HD, 1920 × 1080, e num tablet deitado), também (`isLowWideWindow`). Ali (desde 2026-12-19), as músicas de cada unidade descem **em escada**, como na lista dos acordes (`WindingPath`, `stagger`): as três da primeira unidade cabem numa tela de 1280 × 720. Desde 2026-12-22, ali o cartão de cada unidade tem a largura da escada (860 dp, três cards e os espaços entre eles), para os cards que vão para os lados terminarem junto com ele, em vez de passarem da borda (numa tela Full HD). Numa janela larga (700 dp ou mais: tablet ou computador, desde 2026-12-18), os cards da trilha e da lista dos acordes ficam um pouco mais largos (280 dp), para nomes longos como "Barquinho na lagoa" caberem numa linha. Ali, os textos de abertura do Tocar junto e da trilha somem, para "Começar: <música>" aparecer sem rolar. Num computador (`isLowWideWindow`, desde 2026-12-22), a explicação da trilha e a regra "as músicas abrem uma de cada vez" também somem (cada card trancado já diz o que o abre), para o começo da primeira unidade e "Comece aqui" aparecerem sem rolar numa tela de 1280 × 720. Num celular em pé (desde 2026-12-22), os cards da trilha ficam com até 260 dp (80% da largura), para os nomes também caberem numa linha. Num tablet ou dobrável em pé (desde 2026-12-22), a trilha fica com a largura do cartão da unidade (560 dp), para os cards que vão para o lado terminarem junto com ele, em vez de passarem da borda. **A unidade com pestana aparece trancada, "Em breve"**, sem músicas: a pestana continua fora das aulas (seção 11) até a conferência ser testada com pestana. Decidido pela equipe em 2026-12-18: a unidade de pestana **fica na trilha, trancada, "Em breve"**, até a conferência ser testada com pestana.

**Melodia em rolagem lateral** (decidido em 2026-12-15 e 2026-12-16, a pedido da equipe): no mesmo "Tocar junto", as notas de uma melodia vêm andando **cada uma pela sua corda**, com o número da casa embaixo, até a linha amarela (`MelodyScreen`, `app.bardo.tutoring.rhythm.MelodyController`, melodias em `PlayAlongCatalog.melodies`: "Brilha, brilha, estrelinha" e "Ode à alegria", em domínio público, na primeira posição, casas 0 a 3).

| Aspecto | Decisão |
|---|---|
| Detecção | `NoteOnsetListener`, em `app.bardo.domain.audio` (**arquivo novo, aprovado pela equipe em 2026-12-16**; os detectores que já existiam não mudaram): acha o toque pela subida do volume, como o `ChordStrumListener`, e a nota com o mesmo YIN (`SlidingPitchAnalyzer`), na mediana de 3 janelas logo depois do ataque. A nota chega cerca de 0,15 s depois do toque. |
| Certo ou errado | A nota certa usa a mesma tolerância da corda certa (`StringChecker`, 30 cents, seção 4); o tempo, a mesma tolerância das batidas (0,15 s, `StrumTiming`). Uma nota de outra casa ou corda fica vermelha; cedo ou atrasada, amarela. No fim (desde 2026-12-18), "Treine mais a <n>ª corda: foi a que mais escapou nesta melodia." (`MelodyTrack.stringToPractise`: a menor parte de notas certas, a corda de número menor no empate; nada com uma corda só ou com todas inteiras). |
| BKT | **Não entra no BKT** (decidido pela equipe em 2026-12-15): a habilidade do BKT é o acorde (seção 5). A tela diz isso ao aluno e mostra só quantas notas saíram certas e no tempo, com a mesma regra dos 80% para "Lição Concluída!". Nada é gravado. |
| Velocidade | Desde 2026-12-16 (ISO 9241-110, o aluno ajusta a tarefa ao seu ritmo): **Devagar** (45), **Normal** (60) ou **Rápido** (80) tempos por minuto, antes de começar (`MelodySpeed`, provisório). Desde 2026-12-18, a tela abre na velocidade sugerida pela Tutoria (`MelodySpeed.suggested`): **Devagar** até a melodia ter 1 estrela em qualquer velocidade, depois **Normal**, e **Rápido** com 3 estrelas no Normal; uma "Dica do Tom" diz o porquê (e se atualiza depois de cada passada, sem trocar a velocidade escolhida), e o aluno pode escolher outra. No fim de uma passada que ganhou estrelas suficientes (1 no Devagar, 3 no Normal), o botão **"Subir para o Normal"** ou **"Subir para o Rápido"** troca a velocidade (`MelodySpeed.stepUp`). Só na melodia, que não entra no BKT: as faixas de acordes continuam no tempo único da tentativa (seção 5). |
| O Tom | Desde 2026-12-18, acima das melodias, o Tom num balão aponta a próxima: sem nenhuma tocada, "Comece por … no Devagar"; depois, a primeira ainda sem estrela (sugerindo o Devagar; se ela ainda está trancada, diz o que a abre); com todas estreladas, a primeira sem 3 estrelas; e comemora quando todas têm 3 (`PlayAlongCatalog.melodyCheer`, qualquer velocidade; a mesma regra de `cheerFor` serve às faixas que trocam de acorde). Não muda o que abre. |
| Pausar | Desde 2026-12-17 (WCAG 2.2.2 e ISO 9241-110, o aluno controla o ritmo): **"Pausar"** fecha o microfone e a melodia espera onde parou, com as notas já tocadas guardadas; sair do app também pausa. **"Continuar"** volta **um compasso** (`MelodyController.RESUME_LEAD_BARS`, provisório) com "Prepare-se: continua em 3, 2, 1"; **"Recomeçar do início"** zera. Só na melodia: nas faixas de acordes, parar continua não contando (seção 5). |
| Valores provisórios | Toque novo com subida de `6` dB; no mínimo `0,12` s entre dois toques; a nota é lida a partir de `0,03` s depois do ataque (`NoteOnsetListener`). Trocar pelos medidos com violão real. As melodias também são provisórias: trocar só em `PlayAlongCatalog`. |

**Revisto em 2026-12-17**, a pedido da equipe ("o detector precisa detectar se o acorde está sendo feito correto"), depois de um banco de testes com os 13 acordes das aulas, cada erro de iniciante (dedo uma casa fora, dedo sem apertar, corda abafada), cordas desafinadas, cordas de aço, celular a 48 kHz e a trilha vazando do alto-falante (`ChordStrumBenchTest`, som sintetizado):

| Aspecto | Decisão |
|---|---|
| Trilha no alto-falante | A trilha toca durante a passada (seção 18) e o microfone a ouve. **Antes, a trilha sozinha contava como acorde certo** (37 de 39 batidas sem ninguém tocar). Agora, no compasso de preparação, os tempos 1 e 3 tocam o primeiro acorde (ou a primeira nota) sozinho (`soundCheckSeconds`); o app mede ali quanto a trilha vaza (`TrackEchoCheck`, `StrumEcho`) e, na passada, só conta um toque **pelo menos `6` dB mais alto que a trilha** (`StrumEcho.MARGIN_DB`, provisório). Se ouvir som parecido também nos tempos 2 e 4, o aluno estava tocando junto: não mede e não segura nada. Sem trilha (fone, volume zero), tudo como antes. Vale no Tocar junto de acordes, nas músicas que trocam de acorde e na melodia. |
| Volume da trilha na passada | `50%` do "Ouvir a música" (`PASS_VOLUME`, provisório), para sobrar espaço para o violão. |
| Aviso | Se um toque perto da batida ficou abaixo da trilha, a tela diz "Não deu para te ouvir por cima da música. Toque mais forte ou abaixe o volume do celular." (`trackTooLoud`). |
| Corda abafada com a trilha | A trilha toca as notas certas e poderia esconder uma corda abafada: com a trilha, a corda só conta como tocada se a nota estiver quase tão alta quanto a trilha faz essa nota (`ECHO_NOTE_MARGIN_DB = -3` dB, provisório, de propósito tolerante: chamar um acorde certo de errado desanima mais). Com a trilha bem mais baixa que o violão, a corda abafada continua sendo pega. |
| Violão inteiro desafinado | O Tocar junto não confere a afinação antes. Um violão afinado entre si mas um quarto de tom abaixo dava **todas as batidas erradas** (0 de 39 a 40 cents abaixo; 12 de 39 a 30 cents acima). Agora o app mede o desvio do violão inteiro no próprio acorde e compara depois de descontá-lo, até `45` cents (`ChordStrumChecker.MAX_TUNING_OFFSET_CENTS`, provisório): 38 e 39 de 39. Uma nota errada continua a pelo menos meio semitom. Na melodia, o mesmo: as últimas notas perto da certa (até `50` cents) dizem quanto o violão está fora, e as seguintes são comparadas descontando isso, até `45` cents (`MelodyController.MAX_DRIFT_CENTS`, provisório). |
| O que continua igual | Os limites da seção 3 (`20`, `35`, `12` e `6` dB) e a conferência corda por corda (`StringStrikeListener`): no banco de testes, 13 de 13 acordes certos e 171 de 171 erros pegos, com cordas desafinadas, de aço e ruído. |
| Limites conhecidos | Num rasgueado não dá para ouvir uma corda abafada cuja nota outra corda também faz (ex.: a 1ª corda do Mi menor); a nota errada F♯ na 1ª corda do Sol maior é harmônico do Si da 5ª corda. Com a trilha alta, algumas notas erradas nas cordas finas escapam (95% pegas, contra 97% sem trilha). |
| `⏳ PENDENTE` | Conferir com violão de verdade e o alto-falante de celulares de verdade (`docs/teste-tarsos.md`): a margem de `6` dB, o volume `50%` e os `-3` dB. |

Detalhes da decisão e lista de telas: `docs/decisao-corda-por-corda.md`.

---

## 4. Decisão: biblioteca de áudio e licença

Decidido em 2026-11-06. O Bardo mantém o **TarsosDSP** para detectar notas e, por isso, adota a
**GPL-3.0** de propósito: o código do app é aberto.

| Aspecto | Decisão |
|---|---|
| Motivo | O TarsosDSP já está validado com violão real, o prazo é curto e a licença combina com um projeto acadêmico aberto. |
| Alternativa descartada | Reescrever o YIN em Kotlin puro. Só faria sentido para rodar em iOS, que estava fora do escopo. **Revisto em 2026-12-08:** o iPhone vai ter um YIN próprio, só no iOS; o Android continua com o TarsosDSP (seção 16). |
| Fonte de áudio | `MediaRecorder.AudioSource.VOICE_RECOGNITION` (sem redução de ruído e sem ganho automático). |
| 6ª corda (mi grave, ~82 Hz) | O microfone do celular capta mal abaixo de 100 Hz, então o erro de oitava não é bug. Como o app sabe a nota esperada, uma detecção em ~2× a frequência esperada conta como acerto. |
| Implementação | `TarsosPitchDetector`, em `app.bardo.domain.audio`, implementa `PitchDetector`. Algoritmo padrão: YIN. |
| Dependência | `be.tarsos.dsp:core:2.5`, do repositório Maven `https://mvn.0110.be/releases`. Só o módulo `core`: o `jvm` serve para computador e não funciona no Android. |
| Valores provisórios | Confiança mínima `0.85` e silêncio abaixo de RMS `0.01`, em `PitchDefaults` (desde 2026-12-08, os mesmos valores para Android, iPhone e navegador; o `TarsosPitchDetector` usa esses); tolerâncias de `30` cents (corda certa) e `80` cents (quase certa), em `StringChecker`; em `StringStrikeListener` (revisto em 2026-12-09, `docs/componentes.md`, seção 2): subida de `3` dB para perceber um toque novo (`6` dB se a nota esperada ainda soa), as 2 leituras do ataque puladas, nota estável (2 leituras seguidas para a certa, 3 para uma errada), as cordas que já soavam ignoradas e `20` leituras (cerca de meio segundo) para achar uma nota depois do toque. Trocar pelos medidos no roteiro com violão real. |
| Corda por corda com a corda anterior soando | Revisto em 2026-12-18, a pedido da equipe ("ainda apresenta defeito", na prática corda por corda). Com a corda anterior ainda soando, o YIN lê o período que as duas notas têm em comum (a metade ou um quarto da nota nova: o Si e o Mi agudo se repetem juntos a cada Mi grave) ou nenhuma nota clara, e a corda certa saía errada ou "não ouvi". Agora uma leitura que é a metade, um terço… (até 1/8) da nota esperada conta como a nota esperada, e o app também olha o **espectro** do som (`onSamples`, o mesmo `SpectrumPeaks` do acorde inteiro): a nota esperada conta como certa se o pico dela sobe pelo menos `6` dB depois do toque, a até `20` dB do mais alto, em 2 leituras seguidas, dentro de `30` cents (`StringChecker`). O espectro só diz "certo": uma nota errada continua precisando do YIN. Uma corda errada uma oitava abaixo (o 2º harmônico dela é a nota esperada) é pega pelos harmônicos que a nota esperada não tem (`LOWER_STRING_RANGE_DB = 15`, `LOWER_MATCH_CENTS = 15`). Banco de testes com som mais parecido com violão e microfone de celular (`StringStrikeBenchTest`): cordas certas de 90 para 96 de 96 no ritmo normal, de 65 para 93 a 96 no rápido (uma corda a cada 0,9 s); dedo uma casa fora, pego em todas; corda uma oitava abaixo, antes sempre pega, agora passa como certa em até 1 de 14 (erro raro, as duas cordas ficam longe). Vale também na conferência da afinação. Valores provisórios, em `StringStrikeListener`; conferir com violão real. |

Regras:
- O arquivo `LICENSE` (GPL-3.0) fica na raiz do repositório.
- Não adicione dependências com licença incompatível com a GPL-3.0. Na dúvida, pare e pergunte.
- A GPL cobre o código. Fontes, ícones e imagens mantêm as licenças próprias deles.
- O resto do app acessa a detecção só pela interface `PitchDetector`, em `app.bardo.domain.audio`. Nada fora desse pacote importa classes do TarsosDSP.

> A tela de teste do TarsosDSP saiu do app em 2026-12-01, quando a Home ficou pronta (seção 13). Para repetir o teste com violão, instale a versão **teste-18** ou uma anterior, que ainda abrem nessa tela.

Roteiro do teste com violão real e o que cada arquivo faz: `docs/teste-tarsos.md`.
Contrato entre áudio, tela e banco (o que cada parte devolve, quem chama, avisos de erro, quem decide o acerto): `docs/componentes.md`.

---

## 5. Modelo do aluno: BKT e faixas de maestria

Usamos **Bayesian Knowledge Tracing (BKT)** por habilidade, e a habilidade é o **acorde**.
Valores decididos em 2026-11-06. Os mesmos quatro valores valem para todos os acordes na v1:

| Parâmetro | Significado | Valor aprovado |
|---|---|---|
| `pInit` — P(L₀) | Probabilidade de o aluno já dominar a habilidade antes de praticar | `0.10` |
| `pTransit` — P(T) | Probabilidade de aprender a habilidade a cada oportunidade | `0.10` |
| `pGuess` — P(G) | Probabilidade de acertar sem dominar (chute / sorte) | `0.25` |
| `pSlip` — P(S) | Probabilidade de errar mesmo dominando (escorregão) | `0.10` |

> Os valores ficam **só** em `app.bardo.learner.bkt.BktParams`. Nunca repita números soltos pelo código.
> Restrição de sanidade, validada em teste: `pGuess < 0.5` e `pSlip < 0.5` (senão o modelo degenera).

O que conta como tentativa:
- **Uma tentativa** é uma passada completa pelas cordas do acorde, até a tela de resumo.
- **Acerto:** todas as cordas que devem soar saíram certas na primeira vez, sem "repetir esta corda" nem "pular".
- **Erro:** qualquer outra coisa.
- "Refazer só as erradas" **não conta** como tentativa.
- **Na aula com tempo** (decidido em 2026-12-09, seção 3): a passada inteira pelos 16 tempos é **uma tentativa**. **Acerto:** pelo menos 80% dos tempos com o acorde certo e dentro de 0,15 s da batida (`StrumAttempt.MIN_PERCENT`). **Erro:** qualquer outra coisa. Parar no meio não conta. A tentativa é gravada sem resultados por corda.
- **No "Tocar junto" que troca de acorde** (decidido em 2026-12-15): a passada gera **uma tentativa para cada acorde** da faixa, contando só os tempos daquele acorde, com a mesma regra dos 80%.
- **Nas variações de cada acorde** (2026-12-18, seção 3): a mesma regra, contando só os tempos que pedem batida; os tempos em que o aluno só conta não entram.
- **Nas músicas da trilha** (2026-12-18, seção 3): a mesma regra, uma tentativa por acorde da música.
- **Na melodia em rolagem lateral** (decidido em 2026-12-15): **não há tentativa**. A nota e o tempo são conferidos, mas nada vai para o BKT nem para o histórico (seção 3).

Atualização após cada tentativa (não alterar sem aprovação, ver seção 7):

```
se acertou:  P(L|obs) = P(L)(1−S) / [P(L)(1−S) + (1−P(L))G]
se errou:    P(L|obs) = P(L)S     / [P(L)S     + (1−P(L))(1−G)]
depois:      P(L)ₙ₊₁  = P(L|obs) + (1 − P(L|obs)) · T
```

### Faixas de maestria

A Tutoria e a Interface usam estas faixas, nunca o número cru, para decidir e para exibir progresso.

| Faixa | Nome exibido | Intervalo de P(L) | Comportamento da Tutoria |
|---|---|---|---|
| 1 | Não domina | `0 ≤ P(L) < 0.40` | `⏳ PENDENTE` |
| 2 | Está aprendendo | `0.40 ≤ P(L) < 0.95` | `⏳ PENDENTE` |
| Dominado | Domina | `P(L) ≥ 0.95` | `⏳ PENDENTE` |

Os limites ficam em `app.bardo.learner.bkt.MasteryBands`.

> Com esses valores, um aluno que começa do zero chega a Domina depois de 4 acertos seguidos (0,97). Um erro logo em seguida o devolve a Está aprendendo (0,85). A partir do 5º acerto seguido (0,99), um erro isolado já não o tira de Domina (0,96); dois erros seguidos, sim (0,78).

Justificativas, simulações e como saber se os valores precisam de ajuste: `docs/bkt-faixas-e-parametros.md`.

---

## 6. Identidade visual: paleta e tipografia

`⏳ PENDENTE` — aguardando a equipe de Identidade entregar a versão que **passa no teste de contraste**
(WCAG 2.1 AA: 4.5:1 para texto normal, 3:1 para texto grande e componentes de UI).

Até lá:
- Use apenas os tokens do tema (`BardoTheme`, `MaterialTheme.colorScheme`, `MaterialTheme.typography`).
- **Nunca** escreva cor ou fonte direto no componente (`Color(0xFF…)`, `FontFamily(...)` fora do tema).
- Assim, quando a paleta chegar, a troca acontece em um único arquivo.

Quando for aprovada, registrar aqui:

| Token | Hex | Uso | Contraste sobre fundo |
|---|---|---|---|
| `primary` | | | |
| `onPrimary` | | | |
| `background` | | | |
| `onBackground` | | | |
| `surface` | | | |
| `error` | | | |

| Estilo | Fonte | Peso | Tamanho / altura de linha |
|---|---|---|---|
| `displayLarge` | | | |
| `titleMedium` | | | |
| `bodyLarge` | | | |
| `labelLarge` | | | |

Fonte de verdade: o arquivo de Figma da Identidade. Ao importar via MCP, os valores do Figma
viram tokens em `app.bardo.ui.theme`, nunca valores locais em telas.

---

## 7. Zonas protegidas: ninguém mexe sem avisar

Mudanças nestas áreas exigem **aviso prévio no canal da equipe e aprovação de quem é responsável** antes do merge.
Se uma tarefa tocar nelas, o Claude deve parar, explicar o que pretende mudar e esperar confirmação.

| Área | Onde fica | Por quê |
|---|---|---|
| **Detecção de áudio** | `app.bardo.domain.audio` | Afinada à mão com gravações reais; uma mudança pequena quebra o reconhecimento para todo mundo. |
| **BKT** | `app.bardo.learner.bkt` | Parâmetros, fórmula e faixas definem toda a progressão pedagógica. Mudança aqui muda o que todo aluno vê. |
| **Integração** | contas (`app.bardo.account`), configuração do Supabase, sincronização, `build.gradle`, CI, dependências, `AndroidManifest.xml` | Afeta todas as equipes ao mesmo tempo e é onde os conflitos de merge doem mais. |

Também vale para estas áreas:
- Nada de refatoração "de passagem". Corrija o que a tarefa pede e mais nada.
- Toda mudança vem com teste que mostre o comportamento antes e depois.
- Não adicione dependências novas sem aprovação, e nunca com licença incompatível com a GPL-3.0 (seção 4).

---

## 8. Convenções de nomes

### Arquivos e código (padrão Kotlin)
- Classes, objetos, interfaces e telas: `PascalCase` → `PitchDetector.kt`, `LessonScreen.kt`
- Funções e variáveis: `camelCase` → `updateMastery()`, `pSlip`
- Constantes: `UPPER_SNAKE_CASE` → `MIN_CONFIDENCE`
- Um arquivo por classe pública; o nome do arquivo é o nome da classe.
- Sufixos por papel: `…Screen` (tela Compose), `…ViewModel`, `…Repository`, `…UseCase`, `…Test`.
- Recursos Android (`res/`): `snake_case` com prefixo de tipo → `ic_tuner.xml`, `bg_lesson_card.xml`.
- Código, nomes e comentários de código em **inglês**; textos que o usuário vê em **português**, sempre em `strings.xml`, nunca escritos direto na tela.

### Pastas
```
shared/src/commonMain/kotlin/app/bardo/   # a lógica que serve ao Android, ao iPhone e ao site (seção 16), mesmos pacotes
ui/src/commonMain/kotlin/app/bardo/ui/    # as telas, as mesmas no Android e no site (seção 17)
web/                                     # o Bardo no navegador: só a página e o ponto de entrada (seção 17)
app/src/main/java/app/bardo/
├── domain/      # conhecimento de violão + audio/
├── tutoring/    # decisões pedagógicas
├── account/     # contas: login e senha (fora das quatro camadas)
├── learner/     # modelo do aluno + bkt/ + sync
└── ui/          # telas, componentes, theme/
app/src/test/    # testes unitários, espelhando os pacotes acima
docs/            # decisões registradas, diagramas
```
Pastas e pacotes em minúsculas, sem hífen nem underline.

### Branches
Formato: `tipo/descricao-curta-em-kebab-case`

| Tipo | Quando usar | Exemplo |
|---|---|---|
| `feat/` | nova funcionalidade | `feat/tela-afinador` |
| `fix/` | correção de bug | `fix/crash-microfone-negado` |
| `design/` | mudança visual vinda do Figma | `design/paleta-contraste-aa` |
| `refactor/` | reorganização sem mudar comportamento | `refactor/separar-viewmodel-licao` |
| `docs/` | documentação, inclusive este arquivo | `docs/decisao-corda-acorde` |
| `chore/` | build, dependências, configuração | `chore/atualizar-compose` |

- Nunca commitar direto na `main`. Tudo entra por Pull Request.
- Mensagens de commit no mesmo padrão: `feat: adiciona tela do afinador`.

---

## 9. Como o Claude deve trabalhar aqui

- Antes de codar, diga em qual camada a mudança vai e por quê.
- Prefira mudanças pequenas e revisáveis a PRs enormes.
- Explique os passos em linguagem simples: parte da equipe não programa e vai rodar o projeto pelo Android Studio.
- Se esbarrar em um `⏳ PENDENTE` ou em uma zona protegida, pare e pergunte.
- Quando uma decisão pendente for tomada, atualize este arquivo no mesmo PR que a implementa.

---

## 10. Decisão: contas e banco de dados

Decidido em 2026-11-10. As contas do Bardo ficam no **Supabase**, acessado pela biblioteca **supabase-kt**.

| Aspecto | Decisão |
|---|---|
| Motivo | O app é GPL-3.0 (seção 4). O supabase-kt é MIT e usa o Ktor (Apache 2.0), os dois compatíveis com a GPL-3.0. O servidor do Supabase também é aberto (Apache 2.0). |
| Alternativa descartada | **Firebase pelo SDK oficial.** A parte de login (Auth) do SDK Android é de código fechado e depende do Google Play Services, que é proprietário: não pode entrar num APK GPL. Chamar o Firebase só pela API REST seria possível, mas exigiria fazer à mão sessão, renovação e modo offline. |
| Projeto | `bardo-app`, região us-west-2 (Oregon, EUA). Endereço `https://xxbqftyhyehxlmsznakf.supabase.co`. |
| Chaves | A **publishable key** (`sb_publishable_…`) fica em `BardoSupabase` (`shared`, desde 2026-12-08; antes em `app/build.gradle.kts`): ela é pública por definição e vai dentro de todo APK e do site. A **secret key** (`sb_secret_…`) **nunca** entra no repositório, no app ou em conversa. |
| Nome do usuário | Guardado na própria conta (metadados do usuário, chave `username`) e copiado para a tabela `profiles` quando a conta é criada. Tabelas: `docs/banco-de-dados.md`. |
| Nome de usuário único | Decidido em 2026-11-30. Cada nome pertence a uma conta só, sem diferença entre maiúsculas e minúsculas. O app pergunta antes de criar a conta (função `username_available`) e o banco recusa um nome tomado no meio-tempo. A mensagem "Esse nome de usuário já está em uso. Escolha outro." aparece em vermelho embaixo do campo (`UsernameProblem.TAKEN`). |
| Depois do cadastro | A conta nova é desconectada na hora (`SupabaseAuthRepository.signUp`). O aluno digita o código (linha abaixo), vê **"Cadastro confirmado!"** (`SignUpConfirmedScreen`, com o Pombo de braços abertos e o botão "Ir para o login") e entra pelo login, como todo mundo (seção 12). |
| E-mail de boas-vindas | Decidido em 2026-11-30; desde 2026-12-04 sai **depois que o código é confirmado**. O próprio banco pede à **Brevo** (gratuita até 300 e-mails por dia, sem domínio próprio) para mandar "Sua conta no Bardo foi criada" (`pg_net`). A chave da Brevo e o remetente ficam no **Vault** do Supabase, nunca no repositório. Sem eles, nenhum e-mail sai. Se o envio falhar, a conta é criada mesmo assim. Passo a passo: `docs/supabase-configuracao.md`, seção 4. |
| Redefinir senha | Por **código de 6 dígitos** no e-mail, digitado na tela "Redefinindo sua senha". Sem link no e-mail. |
| Confirmação de e-mail no cadastro | Decidido em 2026-12-04: **toda conta nova confirma o e-mail com um código de 6 números criado pelo próprio banco** e mandado pela **Brevo** (migração `20261204120000`). O banco guarda só a impressão digital (sha256) do código de cada conta, em `email_confirmations`, e compara com o que o aluno digita (`confirm_email_code`). O código vale **15 minutos e 5 tentativas**; "Reenviar código" manda outro, no máximo **1 por minuto e 10 por dia**. Tela **"Confirme seu e-mail"** (`ConfirmEmailScreen`): o Pombo com o alaúde (do Figma), "Enviamos um código para o seu e-mail" e **seis quadrados arredondados** (`CodeBoxesField`); o 6º número já confere. Quem tenta entrar sem ter confirmado (`AuthFailure.EMAIL_NOT_CONFIRMED`) vai para a tela do código. As contas criadas antes de 2026-12-04 contam como confirmadas. O **Confirm email** do Supabase fica **sempre desligado**: o código do Bardo o substitui. Detalhes: `docs/banco-de-dados.md`. |
| Telas de conta numa tela larga | Desde 2026-12-22: num tablet ou computador, os campos e botões do login e do cadastro param de crescer em 440 dp (o fundo branco continua de lado a lado, `AuthSheetLayout`), e o botão de "Bem vindo de volta" e da abertura do cadastro, em 420 dp, em vez de esticar pela tela toda. |
| Implementação | `SupabaseAuthRepository` e `BardoSupabase`, em `app.bardo.account` (no módulo `shared` desde 2026-12-08: o Android e o site usam os mesmos). Os códigos de erro do Supabase viram `AuthFailure` em `SupabaseErrors`. Falta de internet e erros desconhecidos viram `UNAVAILABLE` (no navegador, uma falha de rede chega como `kotlin.Error`, por isso os `catch` pegam qualquer `Throwable`): a tela mostra "Não deu para falar com o servidor", nunca culpa o aluno. |
| Dependências | `io.github.jan-tennert.supabase:auth-kt` e `postgrest-kt` (pelo BOM), no `shared`, e o motor de internet do Ktor de cada sistema: `ktor-client-okhttp` (Android), `ktor-client-js` (navegador) e `ktor-client-darwin` (iPhone). |
| Progresso do aluno | Decidido em 2026-11-18. Cada tentativa é gravada **primeiro no celular** (`FileLearnerStore`, um arquivo por conta) e enviada às tabelas `chord_attempts`, `string_results` e `chord_mastery` quando houver internet (`app.bardo.learner.sync`). Nenhuma tentativa se perde sem internet ou com o app fechado. O reenvio nunca duplica linhas. Tabelas: `docs/banco-de-dados.md`. |

Regras:
- **Nunca** adicione o SDK do Firebase (`com.google.firebase:*`) nem bibliotecas `com.google.android.gms:*`.
- Só o pacote `app.bardo.account` fala com o Supabase, com uma exceção: `app.bardo.learner.sync` usa a mesma conexão (`BardoSupabase`) para gravar o progresso do aluno. Telas e ViewModels usam a interface `AuthRepository` e nunca falam com o Supabase.
- O tamanho do código (`CredentialRules.RESET_CODE_LENGTH`) tem que ser igual ao "Email OTP Length" do Supabase.
- Mudanças nas configurações do painel do Supabase também são zona protegida (Integração, seção 7).
- O Supabase está ligado ao GitHub e aplica sozinho, a cada mudança na `main`, os arquivos de `supabase/migrations/` que ainda não conhece. Toda migração aplicada à mão no painel precisa ser anotada depois com `supabase/painel/registrar_migracoes.sql` (acrescente a versão nova nesse arquivo), senão a verificação "Supabase Preview" falha.

Configurações do painel do Supabase e o que falta para a redefinição de senha funcionar: `docs/supabase-configuracao.md`.


---

## 11. Decisão: a fatia de novembro — três aulas e Mi menor

Decidido na aula de 2026-11-10. A fatia de novembro tem **três aulas**, nesta ordem, e **um único acorde avaliado**.

> **O acorde da fatia é Mi menor (Em).** Não é Lá menor (Am) nem Dó maior (C).
> Se outro arquivo, tela ou desenho mostrar outro acorde, vale este documento: o outro é que está errado e precisa ser corrigido.
> Em 2026-11-22, a tela Home no Figma ainda mostra Lá menor. Ela deve passar a mostrar Mi menor.

Mi menor no app: `ChordCatalog.E_MINOR`, casas `022000`, dedos `023000`. As 6 cordas soam (nenhuma marcada com X).
O Lá menor e o Dó maior continuam no `ChordCatalog` para os testes e para as próximas fatias, mas nenhuma aula da fatia mostra ou avalia esses acordes.

### As três aulas

| Aula | O que a aula faz | O app escuta o violão? | Entra no BKT? |
|---|---|---|---|
| 1 | Segurar o instrumento e conhecer as partes do violão | Não | Não: só marca progresso |
| 2 | As cordas, a leitura do desenho do acorde e a afinação | Não | Não: só marca progresso |
| 3 | Mi menor e a prática: o aluno monta o acorde e toca corda por corda (seção 3); no fim, o acorde inteiro no tempo, com os acordes passando pelo braço (desde 2026-12-09) | Sim | Sim: atualiza o domínio do Mi menor |

O conteúdo de cada aula foi decidido em 2026-11-24.

#### Aula 1: segurar o instrumento e partes do violão

- **Objetivo:** reconhecer as partes que as aulas seguintes citam e adotar a postura básica.
- **Partes apresentadas:** cabeça e tarraxas, braço, trastes e casas, corpo e boca, cavalete e cordas.
- **Postura:** sentado, com o violão apoiado na perna direita; a mão esquerda no braço, com o polegar atrás; a mão direita sobre a boca, onde as cordas são tocadas.
- **Formato:** telas com ilustração e texto curto, mais os vídeos da aula (ver "Vídeos das aulas", abaixo). Não há exercício avaliado.

#### Aula 2: cordas, leitura do acorde e afinação

- **Cordas:** numeradas da 1ª (mi agudo, a mais fina) à 6ª (mi grave, a mais grossa). Da 6ª para a 1ª: mi, lá, ré, sol, si, mi. A aula 3 manda tocar "da 6ª para a 1ª", então o aluno precisa chegar lá sabendo disso.
- **Ler o desenho do acorde:** as casas são contadas a partir da cabeça (a casa 1 é a mais perto das tarraxas); os dedos da mão esquerda são numerados de 1 a 4 (indicador, médio, anelar e mínimo); "0" é corda solta e "X" é corda que não se toca.
  - **Por que na aula 2, e não na 3:** a aula 3 deve começar com o aluno pronto para montar o acorde e tocar. Ela só repete a legenda no próprio desenho, como lembrete.
- **Vídeos:** dedos no violão e cordas e casas (ver "Vídeos das aulas", abaixo).
- **Afinação:** o que é afinar e por que importa. O app compara cada corda com a nota esperada (seção 3), com o lá em 440 Hz (`NoteMapper`): com o violão desafinado, as cordas saem erradas mesmo com o acorde montado certo.
- **Como afinar:** com um afinador de fora do Bardo (aplicativo de afinador ou afinador de clipe), na afinação padrão. A aula explica como usar um afinador, sem indicar marca.
  - **Por que de fora:** a aula 2 não tem áudio (decisão de 2026-11-10) e o Bardo ainda não tem afinador próprio. Quando tiver, rever este item.

#### Aula 3: Mi menor e a prática

1. **Pedir a permissão do microfone**, se o app ainda não tiver.
2. **Conferir a afinação** (requisito RF18, decidido em 2026-11-24). Ver "Conferência da afinação", abaixo.
3. **Mostrar o Mi menor** (`ChordCatalog.E_MINOR`): dedo 2 na casa 2 da 5ª corda, dedo 3 na casa 2 da 4ª corda e as outras quatro cordas soltas. O desenho repete a legenda da aula 2.
4. **Tocar corda por corda**, da 6ª para a 1ª (seção 3). Notas esperadas: 6ª mi (E2), 5ª si (B2), 4ª mi (E3), 3ª sol (G3), 2ª si (B3) e 1ª mi (E4). Para cada corda, o app mostra se acertou, quase acertou ou errou, e o aluno pode repetir a corda ou pular.
5. **Resumo da tentativa**, atualização do domínio pelo BKT e a faixa de maestria (seção 5).
6. **Refazer só as erradas** e **prática livre**, opcionais: não contam como tentativa e não são avaliadas.

#### Aula 3 animada, como uma lição

Desde 2026-12-07, estas partes ficam dentro das sete etapas da aula guiada (abaixo). Implementado em 2026-12-05, a partir das telas de lição do Figma ("Lição-video", nós 824:660, 824:689 e 824:548; "Lição concluida", nó 824:1032), com o ritmo de uma aula de app de violão como referência (vídeo curto, prática guiada, resultado).

| Parte | O que aparece |
|---|---|
| 1. Vídeo | O vídeo do Mi menor e **"Ir para a prática"** (`Lesson3IntroScreen`). |
| 2. Pergunta | **"Agora vamos para a prática?"**, com **voltar** (fica no vídeo) e **continuar**. |
| 3. Afinação | A conferência da afinação, uma vez por entrada na aula, como antes. |
| 4. Prática no braço | O braço do violão desenhado pelo app (`Fretboard`), com a cabeça à direita e a 6ª corda em cima, como no Figma. Os dedos 2 e 3 aparecem um depois do outro; a corda da vez brilha e a bolinha dela pulsa, maior quanto mais alto o som; quando o app confere a corda, ela vibra e a bolinha fica verde-azulada (certo), amarela (quase) ou vermelha. "Rever o vídeo" volta ao vídeo. |
| 5. Lição concluída | O Tom, **"Lição Concluída!"** (tentativa certa) ou **"Boa tentativa!"**, quantas cordas saíram certas e um meio-círculo que enche até a faixa. |
| O meio-círculo | Mostra a **faixa**, nunca o número (seção 5): um terço para "Não domina", dois terços para "Está aprendendo", cheio para "Domina". O "84% de evolução" do Figma é o número cru e não aparece. |
| Fora da fatia | "Tocar acorde em uma música" e "Próximo acorde", do Figma, não aparecem: a fatia só tem o Mi menor. |
| Provisório | O braço é desenhado pelo app (a imagem do Figma não pôde ser baixada daqui, e as cordas precisam se mexer uma a uma). As cores do braço ficam em `FretboardColors`. |

#### Aula 3 guiada, em sete etapas

Implementado em 2026-12-07, a partir das telas do Figma "Tela de lição" (nós 859:358 "Lição-pratica", 885:1905 "Lição-foco", 885:1531 "Lição-certo", 885:1588 "Lição-errado", 885:2229 "Lição-abafado" e 922:791 "Lição-errado-final"), com o ritmo de uma aula de app de violão como referência (etapas curtas, demonstração, prática guiada, resultado). Continua sendo a aula 3, aberta pelo card **"Acordes menores"**; não é uma tela nova nem um acorde novo.

| Etapa | O que aparece | Microfone? | Entra no BKT? |
|---|---|---|---|
| 1. Objetivo | "Nesta aula você vai:" e **"Começar a aula"** (`LessonObjectiveScreen`). Desde 2026-12-18, o desenho do acorde ao lado do Tom e **"Ouvir o acorde"** (`ListenChordChip`), e onde a aula fica no card ("Aula 2 de 3 · Acordes menores", `ChordLessonCatalog.placeOnCard`; ISO 9241-110, autodescrição). Num computador ou tablet (janela larga, 700 dp ou mais, desde 2026-12-18), o Tom e o desenho ficam maiores. Num celular deitado (janela baixa, desde 2026-12-18), o Tom e o desenho ficam menores e **"Começar a aula"** fica ao lado de "Ouvir o acorde", sem rolar. Num celular deitado com menos de 720 dp de largura (desde 2026-12-22), "Começar a aula" abre a coluna da direita, em vez de ficar ao lado de "Ouvir o acorde": ali quebrava letra por letra (568 × 320, 640 × 360). Num celular pequeno em pé (menos de 400 dp de largura, desde 2026-12-22), "Começar a aula" vem logo abaixo de "Ouvir o acorde", antes da lista, para aparecer sem rolar numa tela de 320 × 568. Num computador ou tablet deitado (desde 2026-12-22), o conteúdo fica no meio da janela, na vertical, em vez de preso em cima com dois terços da tela vazios numa tela Full HD (`AdaptivePanes`, `centred`). | Não | Não |
| 2. Demonstração | O vídeo do Mi menor e "Agora vamos para a prática?" (`Lesson3IntroScreen`, como antes). Desde 2026-12-22, "Ir para a prática" e "Ver vídeos deste acorde no YouTube" param de crescer em 420 dp, como os botões das outras etapas (num dobrável ou tablet, esticavam pela tela toda). Sem vídeo, o braço do acorde fica mais alto numa janela alta, como na etapa 3 (220 dp; 320 dp se também for larga, num tablet em pé), em vez de 150 dp com as cordas espremidas. Num computador ou tablet deitado (desde 2026-12-22), cresce com a altura da janela, como na etapa 3 (a altura menos 440 dp, de 200 a 400 dp, também numa tela alta como 1280 × 800 ou Full HD), em vez de 150 dp com meia tela vazia embaixo. Ali (desde 2026-12-22), o conteúdo também fica no meio da janela, na vertical, como nas etapas 1 e 3. | Não | Não |
| 3. Posição dos dedos | O braço (`Fretboard`) mostra **devagar** o dedo 2, o dedo 3 e depois cada corda, da 6ª para a 1ª, vibrando (`ChordDemo`, 1,8 s por passo). **Iniciar / Pausar / Continuar / Repetir** e "Já montei o acorde". Desde 2026-12-18, cada corda **soa** quando vibra na demonstração (o violão da trilha, `ReferenceTrack.note`) e **"Ouvir o acorde"** toca o acorde inteiro (`ListenChordChip`). Num celular deitado (desde 2026-12-18), o braço fica mais baixo, para caber inteiro (num celular grande deitado, 400 dp de altura ou mais, um pouco menos baixo, 124 dp em vez de 84, desde 2026-12-22), e (desde 2026-12-22) o Tom fica menor e "Já montei o acorde" fica ao lado dele, para aparecer sem rolar mesmo numa tela de 640 × 360; num celular pequeno em pé (menos de 400 dp de largura e de 700 dp de altura, desde 2026-12-22), o braço fica com 110 dp e "Já montei o acorde" fica ao lado do Tom, para aparecer sem rolar numa tela de 320 × 568; numa janela alta (800 dp ou mais, um tablet em pé), mais alto, e ainda mais alto se ela também for larga (700 dp ou mais, desde 2026-12-18), para as cordas não ficarem espremidas num braço comprido. Num tablet em pé (desde 2026-12-22), cresce com a altura da janela (a altura menos 760 dp, de 320 a 480 dp), em vez de parar em 320 dp com um terço da tela vazio embaixo dos botões (800 × 1280). Num computador (larga, mas não alta, desde 2026-12-19), um pouco mais alto que no celular (200 dp); desde 2026-12-22, cresce com a altura da janela (a altura menos 440 dp, de 200 a 400 dp: 280 dp numa tela de 1280 × 720; também num computador ou tablet deitado com 800 dp de altura ou mais, como 1280 × 800 e Full HD, que antes ficava em 320 dp com um terço da tela vazio), e o Tom fica maior (96 dp), em vez de deixar metade da tela vazia embaixo do braço. Num computador ou tablet deitado (desde 2026-12-22), o conteúdo fica no meio da janela, na vertical (`AdaptivePanes`, `centred`). Num computador ou tablet, "Já montei o acorde" (e "Começar a aula", na etapa 1, os botões da conferência da afinação e o botão principal do resumo, centralizado) para de crescer em 420 dp, em vez de esticar pela coluna (desde 2026-12-18). | Não | Não |
| 4. Prática guiada | A conferência da afinação (uma vez por entrada na aula) e o Mi menor corda por corda, como antes, agora com o rosto do Tom (ouvindo, feliz, confuso) e as frases do Figma: "Estou te ouvindo, pode começar!", "Muito bem! Você fez certo!", "Ainda não foi, tente novamente!" e "Não consegui te ouvir, tente novamente!" (corda abafada). **Pausar** fecha o microfone até "Continuar". Desde 2026-12-17, o resultado de cada corda aparece numa **faixa colorida com símbolo** (as cores do Tocar junto) e o Tom varia o elogio ("Mandou bem! Som limpinho!", "Isso aí! Mais uma certa!"); a 6ª corda continua com a frase do Figma. Num celular pequeno em pé (menos de 400 dp de largura e de 700 dp de altura, desde 2026-12-22), o braço fica mais baixo, o símbolo do acorde vai para a linha do Tom e os textos ficam um pouco menores, para o resultado da corda e "Próxima corda" aparecerem sem rolar numa tela de 320 × 568. Num computador ou tablet (700 dp de largura ou mais, desde 2026-12-22), o braço cresce com a altura da janela (a altura menos 440 dp, até 400 dp: cerca de 330 dp numa tela de 1366 × 768 e 400 dp numa Full HD), em vez de ficar com 210 dp e deixar metade da tela vazia. | Sim | Sim: é a única etapa avaliada |
| 5. Resultado | "Lição Concluída!" ou "Boa tentativa!" com o meio-círculo da faixa, **"Tentar de novo"** e **"Continuar"**. Só aparece depois de uma tentativa. Num celular deitado (desde 2026-12-18), o Tom fica menor e os botões vêm logo abaixo do título; num celular pequeno em pé (menos de 400 dp de largura e de 700 dp de altura), também (desde 2026-12-22). Quando "Tentar de novo" e "Continuar" não cabem lado a lado, descem para duas linhas (desde 2026-12-22; antes "Continuar" quebrava letra por letra). | Não | — |
| 6. Tocar junto | Revisto em 2026-12-09, a pedido da equipe: o braço do violão deitado, com os acordes **vindo da direita até a linha amarela**, no estilo dos jogos de ritmo (`TimedStrumScreen`). Um compasso para se preparar (1, 2, 3, 4) e quatro compassos com uma batida para baixo em cada tempo, a **60 tempos por minuto** (`PlayAlong`). O app ouve cada batida (seção 3): o acorde fica verde-azulado (certo e no tempo), amarelo (cedo ou atrasado) ou vermelho (acorde errado ou perdido). No fim, quantas batidas saíram certas e a faixa. **"Começar"** abre o microfone; **"Parar sem contar"** encerra sem contar (o nome diz o que acontece, ISO 9241-110, desde 2026-12-17). | Sim | Sim: a passada inteira é uma tentativa (seção 5) |
| 7. Resumo | "O que você aprendeu", a faixa do Mi menor (nunca o número, seção 5), **"Continuar na trilha"** (volta à Home) e **"Repetir a aula"**. Desde 2026-12-18, o desenho do acorde ao lado do Tom, com a faixa em três degraus embaixo (os mesmos da lista dos acordes, `BandSteps`) e **"Ouvir o acorde"**. Também desde 2026-12-18, se o card do acorde tem uma aula depois desta, o botão principal é **"Próxima aula: <acorde>"** (`ChordLessonCatalog.lessonAfter`, na ordem do catálogo, sem pular para outro card), e "Continuar na trilha" fica como contorno; o Voltar continua levando à lista. Na última aula do card, um selo amarelo diz "Você chegou à última aula dos Acordes menores!" (`ChordLessonCatalog.placeOnCard`). Num computador ou tablet (janela larga, desde 2026-12-18), o Tom e o desenho ficam maiores, como na etapa 1. Num celular deitado (janela baixa, desde 2026-12-18), o Tom e o desenho ficam menores e os botões vêm antes de "O que você aprendeu", para o próximo passo aparecer sem rolar. Num celular pequeno em pé (menos de 400 dp de largura, desde 2026-12-22), os botões também vêm antes. Num computador ou tablet deitado (desde 2026-12-22), no meio da janela, na vertical, como na etapa 1. Num tablet em pé (desde 2026-12-22), também, em vez de preso em cima com um terço da tela vazio embaixo (800 × 1280); vale também nas etapas 1, 2 e 3. | Não | Não |

| Aspecto | Decisão |
|---|---|
| Por que o resultado vem antes do "Tocar junto" | O resultado é da tentativa corda por corda (etapa 4). O "Tocar junto" mostra o próprio resultado no fim da passada; o resumo (etapa 7) mostra a faixa depois da última tentativa. |
| Progresso e controles | Em cima de todas as etapas: "Etapa 3 de 7 · Posição dos dedos", uma barrinha por etapa e **"Etapa anterior" / "Próxima etapa"** (`GuidedLessonBar`). O nome da etapa e os dois botões ficam numa linha só a partir de 640 dp de largura; abaixo disso, os botões descem para a linha de baixo (desde 2026-12-22; antes, a partir de 480 dp, e o nome era cortado num dobrável). Num celular deitado (menos de 480 dp de altura, desde 2026-12-22), ficam numa linha só já a partir de 480 dp de largura, com o nome em até duas linhas, para sobrar altura para a etapa (numa tela de 640 × 360, o braço da etapa 3 aparece). Num computador, a barra tem a mesma largura do Tocar junto (no máximo 1100 dp), e o conteúdo de todas as etapas também, alinhado com ela (desde 2026-12-18). O Voltar do celular volta uma etapa. Sem tentativa, "Próxima etapa" na prática guiada pula o resultado. Voltar à prática guiada depois de uma tentativa começa uma tentativa nova. |
| Quem decide | A ordem das etapas é da Tutoria (`app.bardo.tutoring.lesson.GuidedLessonStage`); a demonstração e a batida também (`ChordDemo`, `PlayAlong`). A tela é `app.bardo.ui.practice.GuidedChordLessonRoute` (a mesma para todos os acordes, seção 11, "Aulas de outros acordes"). |
| "Poxa, parece que você errou muitas vezes." | Depois de **3 resultados seguidos que não saíram certos** (contando "Repetir esta corda"; `ChordPracticeController.WRONG_IN_A_ROW_FOR_HELP`, **provisório**). "Preciso de ajuda!" volta à etapa 3; "Quero continuar tentando" fecha o aviso; o link volta à tela inicial. Não muda nada no BKT. Num celular em pé com pouca altura (desde 2026-12-22), o Tom do aviso fica menor, para as três escolhas aparecerem sem rolar. |
| "Oi! Você ainda está aqui?" (Figma "Aluno-parado") | **Não implementado**: depende do tempo sem toque até avisar o aluno, que está `⏳ PENDENTE` em `docs/componentes.md`, seção 3. |
| Provisórios | A batida do "Tocar junto" (a equipe ainda não escolheu uma música; trocar só em `PlayAlong`); o tempo de cada passo da demonstração; o limite de 3 erros seguidos. O vídeo de referência da aula não pôde ser aberto daqui (o YouTube fica fora da rede desta sessão): o conteúdo segue a decisão da seção 11, não o vídeo. |
| Desenhos | As cabeças do Tom (`img_tom_head_calm`, `img_tom_head_happy`, `img_tom_head_confused`) foram exportadas em vetor do Figma (nós 885:1817, 885:1845, 885:1876). Os ícones de pausar e repetir (`ic_pause`, `ic_replay`) foram desenhados para o app. |
| Fora | Som de metrônomo, conferir se a batida foi para baixo ou para cima, tocar junto com uma música e "Próximo acorde": fora da fatia (seções 3 e 11). |

#### Aulas de outros acordes

Decidido em 2026-12-15, a pedido da equipe ("continue desenvolvendo outras aulas, com outros acordes"). Revê a regra "um único acorde avaliado" desta seção: o Mi menor continua sendo a aula 3, e cada um dos outros acordes ganha a mesma aula guiada em sete etapas.

| Aspecto | Decisão |
|---|---|
| Quais | Em `app.bardo.tutoring.lesson.ChordLessonCatalog`. **Acordes menores:** Em, Am, Dm. **Acordes maiores:** C, G, D, A, E. **Acordes com sétima:** E7, A7, D7, G7, B7. Casas e dedos em `ChordCatalog`. **Provisório:** a lista e a ordem esperam o arquivo do Figma com as aulas dos acordes; trocar só no `ChordLessonCatalog`. |
| Fora | Acordes com pestana (F, Bm…): a conferência corda por corda nunca foi testada com pestana. O braço desenhado mostra só as 3 primeiras casas. |
| Na Home | Os cards **"Acordes menores"**, **"Acordes maiores"** e **"Acordes com sétima"** (Módulo 2, ainda trancados até o Módulo 1) abrem a lista dos acordes do card (`app.bardo.ui.chords.ChordListScreen`), com a faixa de cada um (nunca o número, seção 5). Todos os acordes do card ficam abertos: o que a Tutoria faz em cada faixa continua `⏳ PENDENTE`. |
| A aula | A mesma da aula 3 (`GuidedChordLessonRoute`), com o nome e o desenho do acorde. Sem vídeo escolhido, a demonstração mostra o acorde no braço e o botão **"Ver vídeos deste acorde no YouTube"** (desde 2026-12-16), que abre fora do Bardo a busca do YouTube por "acorde <nome> violão iniciante" (`YouTubeEmbed.searchUrl`); quando a equipe escolher o vídeo de cada acorde, ele entra em `LessonVideo` e passa a tocar dentro do app, como o do Mi menor. As cordas que não se tocam (X) aparecem cinza, com um X, e a tela diz "Não toque a 6ª corda.". |
| BKT | Cada acorde é uma habilidade própria, com os mesmos parâmetros da seção 5. As tabelas do banco já aceitam qualquer acorde (`chord_id`): sem migração nova. |
| Sustenidos | As fontes do app não têm ♯: na tela, "Fá#"; nas frases e no leitor de tela, "Fá sustenido" (`spokenNoteName`). |
| Telas provisórias | A lista dos acordes é provisória, só com o tema, até as telas do Figma. Desde 2026-12-17, a pedido da equipe ("use a biblioteca de elementos"), cada acorde é um card **igual aos da Home** (Figma "Group 32": card escuro arredondado, figura em cima, título e progresso embaixo), com o **desenho do acorde** (`ChordBox`: dedos numerados, "o" corda solta, "x" não tocar) no lugar da foto e a faixa em três degraus e por escrito (nunca o número, seção 5). Desde 2026-12-17, os cards formam um **caminho de lições**, como nos apps de aprender jogando (`WindingPath`): um embaixo do outro, indo de um lado para o outro, ligados por um tracejado que fica amarelo depois de cada acorde já praticado, e **"Comece aqui"** no primeiro acorde nunca praticado, na ordem do catálogo (`ChordLessonCatalog.nextToStart`; não olha a faixa, cujas regras continuam `⏳ PENDENTE`). No topo do caminho, desde 2026-12-18, o **Tom num balão** anima o aluno, como na trilha de músicas: "Vamos começar pelo <acorde>?", "Boa! Agora experimente o <acorde>." (o primeiro nunca praticado), "Faltam N acordes para chegar a “Domina”" (todos já praticados) ou "Você domina todos estes acordes!" (`ChordLessonCatalog.cheer`; só conta faixas, nunca o número, e não tranca nada). No canto de cada card, desde 2026-12-18, o número da aula no card ("1", "2"…; para o leitor de tela, "Aula 1 de 5"; `ChordLessonCatalog.placeOnCard`). Embaixo de cada card, desde 2026-12-18, o botão **"Ouvir"** toca o acorde com o mesmo violão da trilha (`ListenChordChip`, o mesmo dos botões "Ouvir" das unidades da trilha), para o aluno conhecer o som antes da aula. Numa janela baixa (menos de 480 dp, o celular deitado), os cards ficam mais baixos e mais largos, como na trilha de músicas (`isShortWindow`), e o texto de abertura some (o Tom já diz o que fazer), para o primeiro card aparecer sem rolar. Ali (desde 2026-12-22), o balão do Tom fica ao lado do título, e não embaixo, para o primeiro card aparecer inteiro numa tela de 915 × 412. Num computador (janela com 900 dp de largura ou mais e menos de 1000 dp de altura, desde 2026-12-18; desde 2026-12-22, qualquer janela com 900 dp ou mais e mais larga que alta: numa tela Full HD só apareciam duas aulas), os cards também ficam mais baixos, para mais de uma aula aparecer sem rolar (`isLowWideWindow`), e o texto de abertura continua. Ali (desde 2026-12-19), os cards descem **em escada**: o card do lado começa na metade do anterior (`WindingPath`, `stagger`), e três aulas aparecem numa tela de 1280 × 720. Todos os acordes continuam abertos. |

#### Conferência da afinação (aula 3)

| Aspecto | Decisão |
|---|---|
| Motivo | Com o violão desafinado, todas as cordas saem erradas mesmo com o acorde montado certo, e o BKT registraria como falta de domínio um problema do instrumento. Conferir antes protege o modelo do aluno e evita frustração. |
| Quando | Uma vez por entrada na aula 3, antes de mostrar o acorde. Não se repete a cada tentativa. |
| Como | O aluno toca as 6 cordas soltas, da 6ª para a 1ª. O app compara cada uma com a afinação padrão (mi, lá, ré, sol, si, mi; lá em 440 Hz), com a mesma tolerância de corda certa (30 cents, provisória, seção 4) e a mesma regra de oitava da 6ª corda. |
| Se alguma corda estiver fora | O app diz quais cordas estão desafinadas e pede para afinar com o afinador de fora (aula 2). Depois confere de novo. |
| Pular | Não dá para pular: enquanto alguma corda estiver fora, a parte avaliada não começa. O aluno pode voltar à aula 2. |
| Conta como tentativa? | Não. A conferência não entra no BKT nem no histórico de tentativas. |
| O que não é | Não é um afinador: o app não guia o aluno enquanto ele gira a tarraxa. Isso continua com o afinador de fora (aula 2). |
| Corda tocada sem nota clara | Implementado em 2026-12-01: não conta como desafinada; o app pede para tocar a mesma corda de novo. Rever se a equipe preferir outra regra. |
| "Conferir de novo" | Implementado em 2026-12-01: confere só as cordas que estavam desafinadas. Rever se a equipe preferir conferir as 6 de novo. |
| Deitada | Desde 2026-12-18: com a tela deitada (ou no computador), o pedido do microfone fica na coluna da direita, que antes ficava vazia; a lista das 6 cordas continua à esquerda. Em pé, tudo numa coluna; desde 2026-12-22, a corda da vez, o volume e o resultado ("Tudo afinado!" e "Mostrar o acorde", ou "Conferir de novo") vêm antes da lista das 6 cordas, para aparecerem sem rolar num celular pequeno (320 × 568). Num computador ou tablet, a conferência fica com no máximo 960 dp de largura, no meio da tela, como a prática corda por corda (desde 2026-12-18). Ali, o cartão claro da conferência tem margem e cantos arredondados, alinhado com a barra das etapas. Desde 2026-12-22, ali o cartão termina junto com o conteúdo, em vez de descer vazio até o fim da tela, e tem a mesma largura da barra das etapas (antes, numa tela Full HD, parava em 960 dp, mais estreito que a barra). |
| Onde fica | Tutoria: `app.bardo.tutoring.practice.TuningCheckController`, com o mesmo `StringStrikeListener` da prática. Tela provisória: `app.bardo.ui.practice.TuningCheckScreen`. A aula 3 (`GuidedChordLessonRoute`) mostra a conferência e, depois, o Mi menor. |

#### Fora da fatia

- **Alunos canhotos.** Desenhos, postura e textos da fatia são feitos para quem toca com a mão direita nas cordas. Espelhar para canhotos fica para depois.

### Onde o conteúdo das aulas vive: no código

Decidido em 2026-11-22.

| Aspecto | Decisão |
|---|---|
| Onde | A lista das aulas e os passos de cada uma em Kotlin, em `app.bardo.tutoring.lesson` (`LessonCatalog`). Os textos em `strings.xml` (seção 8); imagens e animações em `res/`. A aula 3 aponta para `ChordCatalog.E_MINOR`, sem copiar casas, dedos ou notas. |
| Por que na Tutoria | A aula é uma unidade pedagógica: a ordem e o que vem depois são da Tutoria. O conhecimento de violão (o acorde) continua no Domínio. |
| Motivo | São três aulas. No código, o conteúdo vai dentro do APK, funciona sem internet, passa pela revisão do PR e não pede dependência nova. |
| Alternativa descartada: banco (Supabase) | O aluno precisaria de internet para abrir uma aula, e mudar uma aula viraria mudança no painel do Supabase (zona protegida), sem revisão no PR. O Supabase guarda só contas e progresso (seção 10). |
| Alternativa descartada: arquivo de dados (JSON) | Pede uma biblioteca para ler o arquivo (dependência nova, zona protegida) e tira os textos do `strings.xml`. Rever quando houver dezenas de aulas ou quando a equipe de conteúdo precisar editar sem abrir PR. |

### Aulas 1 e 2 no app

Implementado em 2026-12-01. Os passos de cada aula estão em `app.bardo.tutoring.lesson.LessonCatalog` (`LessonStep`), os textos em `strings.xml` e as figuras em `app.bardo.ui.lesson.LessonStepContent`. **As figuras são provisórias** (desenhos que já estavam no app) até a equipe de Interface entregar as ilustrações das aulas. A tela (`LessonScreen`) também é provisória, só com o tema. Desde 2026-12-22, os botões dela ("Ver o vídeo", "Próximo", "Concluir aula", "Voltar") param de crescer em 420 dp, como os da aula guiada, em vez de esticar pela tela num tablet ou computador.

### Orientação da tela nas aulas

Decidido em 2026-12-03.

| Aspecto | Decisão |
|---|---|
| Aulas | As telas das aulas (aula 1, aula 2 e a aula 3, com a conferência da afinação e o Mi menor) **abrem já deitadas** (paisagem, para qualquer um dos dois lados), mesmo com o celular em pé (`LockToLandscape`). Ao sair da aula, o app volta a ficar em pé. |
| Layout deitado | Duas colunas (`AdaptivePanes`): nas aulas 1 e 2, a figura à esquerda e o texto e os botões à direita; na aula 3, a lista das 6 cordas à esquerda e a corda da vez, os avisos e os botões à direita. Numa janela com menos de 480 dp de largura, mesmo mais larga que alta (um computador com zoom de 400%, WCAG 1.4.10, desde 2026-12-22), tudo numa coluna só: em duas metades de 160 dp, o nome do acorde quebrava letra por letra. |
| Resto do app | Continua **só em pé** (login, questionário e afinador), como desenhado no Figma. A Home e "Partes do violão" viram com o celular (seções 13 e 15). O `AndroidManifest.xml` continua com `screenOrientation="portrait"`: a paisagem das aulas é pedida pela própria tela, sem mexer na zona protegida. |
| Tablets e dobráveis | Verificado em 2026-12-03 num Samsung Galaxy Tab. No **Android 16 ou mais novo**, em telas grandes (menor lado com 600 dp ou mais), o próprio Android **ignora as travas de orientação** de apps feitos para as versões novas, como o Bardo (versão-alvo 37): as aulas não deitam sozinhas e o resto do app não fica preso em pé. O código está certo: num celular, o emulador do CI confirmou que a aula deita. |
| Como liberar no tablet | **Em cada aparelho**, uma vez: **Configurações → Apps → Bardo → Proporção do app → Padrão do app**; depois, fechar o Bardo e abrir de novo. Se não achar, buscar "proporção" na lupa das Configurações. Em celulares comuns não precisa de nada. Sem esse ajuste, segurar o tablet deitado também funciona: as aulas mostram as duas colunas. |
| Alternativa descartada | Baixar a versão-alvo do Android do app (zona protegida, `build.gradle`) para o sistema voltar a respeitar a trava: afeta o app inteiro e as próximas versões do Android podem anular de novo. |

### Vídeos das aulas

Decidido em 2026-12-01. Cada aula tem vídeos do YouTube, escolhidos pela equipe, que **tocam dentro do Bardo**.

| Aspecto | Decisão |
|---|---|
| Quais | Em `app.bardo.tutoring.lesson.LessonVideo`. Aula 1: partes do violão (`k7fqfSOpZgA`) e como segurar o violão (`C0JeZ3-69QY`). Aula 2: dedos no violão (`SLV4uBbZi3I`) e cordas e casas (`IuEEZ-wgGDo`). Aula 3: o acorde de Mi menor (`xvmVmaWIlj0`). Falta um vídeo de como usar um afinador (aula 2). |
| Como tocam | `YouTubeVideoPlayer`, em `app.bardo.ui.components`, usa o navegador interno do Android (WebView), sem biblioteca nova. O player vem de `youtube-nocookie.com`, sem tela cheia e sem vídeos de outros canais no fim. |
| Exceção ao "funciona sem internet" | O texto e as ilustrações das aulas continuam dentro do APK. Só os vídeos precisam de internet. Sem internet, ou se o dono não deixar o vídeo tocar em outros apps, aparece um aviso e o botão "Abrir no YouTube", que abre o mesmo vídeo fora do Bardo. |
| Microfone | Na aula 3, o vídeo fica numa tela própria, antes da prática: o app só escuta o violão na prática, senão o microfone ouviria o vídeo. |
| Direitos | Os vídeos ficam no YouTube e nunca são copiados para dentro do app. A GPL do Bardo não cobre esses vídeos. |
| O que a equipe confere | Cada vídeo precisa ensinar igual ao app: violão na perna direita, Mi menor com os dedos 2 e 3, 1ª corda a mais fina, casa 1 perto da cabeça, dedos de 1 (indicador) a 4 (mínimo). Se um vídeo ensinar diferente, troque o vídeo, não o app. |
| Onde aparecem | Atualizado em 2026-12-04. Cada vídeo fica no passo da aula que ensina a mesma coisa (`LessonVideo.step`), com o botão **"Ver o vídeo"**; aberto, o vídeo toma o lugar da figura. Aula 1: partes do violão no primeiro passo e como segurar o violão no passo da postura. Aula 2: cordas e casas no passo das cordas e os dedos no passo dos dedos. Aula 3: o Mi menor abre a aula, antes da prática; na prática, "Rever o vídeo" volta a ele (revisto em 2026-12-05). |

### Aulas 1 e 2: só progresso, fora do modelo de maestria

Decidido em 2026-11-22.

- O BKT só aprende com uma observação de acerto ou erro. As aulas 1 e 2 não têm áudio, então não geram observação: elas só marcam **concluída** ou **não concluída**.
- Concluir a aula 1 ou a aula 2 **nunca** muda o P(L) de nenhum acorde, e essas aulas não mostram faixa de maestria.
- Só a aula 3 entra no BKT, pelas regras das seções 3 e 5: cada passada completa pelas cordas do Mi menor é uma tentativa.
- A conclusão das aulas fica no modelo do aluno (`app.bardo.learner`), separada do BKT. Levá-la ao Supabase pede uma tabela nova (zona protegida, seção 7), no PR que implementar as aulas.
- **Concluir as aulas 1 e 2** (decidido em 2026-12-01): o aluno toca em **"Concluir aula"**, na última tela. A conclusão fica no celular, um arquivo por conta (`app.bardo.learner.lesson`), e ainda não vai ao Supabase.
- **A aula 3 só abre depois do Módulo 1** (decidido em 2026-12-04; antes, desde 2026-12-01, abria sempre): os Módulos 2 e 3 da Home ficam cinza e trancados até o aluno ter as 3 estrelas de "Partes do violão" (seção 15). A aula 1 conta como concluída junto com a 3ª estrela.

---

## 12. Personalizando o Bardo (questionário depois do cadastro)

Implementado em 2026-11-30, a partir do Figma ("Tela personalizando o Bardo - Vertical").

| Aspecto | Como está |
|---|---|
| Quando aparece | Decidido em 2026-11-30. Depois de criar a conta, o aluno vai para o login ("Entrar", com o e-mail já preenchido) e entra com a senha. Depois de entrar, se a conta ainda não respondeu o questionário, vem o questionário (abertura, 5 perguntas e o lembrete) e depois a tela inicial; se já respondeu, vem "Bem vindo de volta" e a tela inicial. Desde 2026-12-05 as respostas também ficam no banco: uma versão nova do app ou outro celular **não pergunta de novo**. |
| Ordem | Você já tocou violão? → Qual é o seu nível? → Qual é o objetivo? → Tempo por dia → Tempo por semana → Lembrete. Tocar numa resposta passa para a próxima tela; a seta (ou o Voltar do celular) volta uma. |
| "Nunca toquei" | Decidido em 2026-11-30, como no fluxograma do Figma: pula "Qual é o seu nível?", vai direto para "Qual é o objetivo?" e o aluno fica como **Iniciante** (`GuitarExperience.impliedLevel`). A seta de voltar também pula a pergunta de nível. |
| Onde ficam as respostas | Primeiro no celular, um arquivo por conta em `files/learner/` (`app.bardo.learner.profile`), achado pelo e-mail da conta; depois no Supabase, na tabela `personalization_answers` (decidido em 2026-12-05, migração `20261205120000`, `app.bardo.learner.sync.SupabasePersonalizationRemote`). Sem internet, ficam no celular e vão ao banco na próxima vez que o app abrir (`GetPersonalizationUseCase`). Se o celular não tem as respostas, o app busca no banco antes de decidir mostrar o questionário. |
| Tela larga | Desde 2026-12-22: no lembrete, num tablet ou computador, o símbolo e a pergunta ficam com a largura do Figma (412 dp), no meio da tela, em vez de uma linha de texto esticada pela janela. As perguntas e o botão da abertura já paravam em 330 e 315 dp. |
| Camadas | O Aluno só guarda as respostas (`PersonalizationStore`); o significado delas é da Tutoria (`app.bardo.tutoring.personalization`); a tela é `app.bardo.ui.personalization`. |
| Lembrete | Decidido em 2026-12-05: "Sim" abre o **Google Agenda** (ou outro app de agenda) com a prática **já preenchida** e o aluno toca em "Salvar" (`PracticeCalendar`). Às **19h** (o questionário não pergunta o horário; o aluno muda na agenda), duração pelo tempo por dia (30 min, ou 1 h para "1 a 2 horas") e repetição pelos dias da semana: 1 dia → toda semana no mesmo dia; 2 a 3 → segunda, quarta e sexta; 4 a 5 → segunda a sexta; todos → todo dia (`PracticeReminder`). Sem permissão nova, sem login do Google (proibido, seção 10) e sem biblioteca nova: o app nunca grava na agenda sozinho. Notificações do próprio Bardo continuam fora. |

`⏳ PENDENTE`:
- Em que ponto do curso cada resposta coloca o aluno. Até decidir, as respostas não mudam nada no app nem no BKT.

---

## 13. Home e menu hambúrguer

Implementado em 2026-12-01, a partir do Figma ("home", nó 656:618, e "Menu hamburguer", nó 567:202).

| Aspecto | Como está |
|---|---|
| Quando aparece | Depois do questionário (primeira vez neste celular) ou depois de "Bem vindo de volta". Tomou o lugar da tela de teste do TarsosDSP, que saiu do app (seção 4). |
| Ao abrir o app | Decidido em 2026-12-03: as telas de boas-vindas só aparecem na primeira vez. Quem já entrou neste celular e não tocou em "Sair" vai **do splash direto para a Home**, sem pedir a senha e sem "Bem vindo de volta" (`StartDestination`). A sessão fica salva no celular pelo supabase-kt e vale também sem internet (`AuthRepository.savedSessionEmail`). Depois de "Sair", o app volta a abrir em "Bem vindo de volta". |
| Deitada | Decidido em 2026-12-05, do Figma ("home", nó 824:2591): a Home **vira com o celular** (`FollowOrientation`). Deitada, a barra vira uma coluna à esquerda (menu em cima, símbolo do Bardo embaixo), a saudação fica numa linha e os módulos ficam lado a lado, separados por um tracejado em pé; **arrastar para a esquerda** mostra os outros módulos e aulas. Em pé, continua como antes. Desde 2026-12-18, numa janela deitada e alta (600 dp ou mais: um tablet deitado ou um computador), os módulos descem um embaixo do outro e os cards de cada módulo ficam em linhas que quebram (de 266 a 380 dp cada; até 2026-12-22, a partir de 300, e num tablet de 1024 × 768 o 3º card descia sozinho), sem precisar arrastar: com o mouse não dá para arrastar para o lado (`ModulesInRows`). Numa tela grande (desde 2026-12-22), essa área fica com no máximo a largura de três cards (1180 dp), para os tracejados entre os módulos terminarem junto com os cards. Num computador de 1180 dp de largura, o 3º card de cada módulo descia sozinho para outra linha, por arredondamento dos pixels; desde 2026-12-22, os três ficam lado a lado. Numa tela larga, os cards nunca ficam em mais colunas que os três de um módulo (desde 2026-12-22; numa tela Full HD cabiam quatro colunas estreitas, e os três cards de cada módulo terminavam longe dos tracejados). Numa tela ainda mais larga (1920 dp ou mais, desde 2026-12-22), tudo fica no meio da tela, e não preso à esquerda com o resto vazio. Num celular deitado (janela baixa), o cartão de pontos e o botão "Começar" abrem a fileira que desliza para o lado, com os módulos ao lado deles (desde 2026-12-18; antes o cartão ocupava a tela toda e escondia os módulos). Ali, o botão "Começar" vem em cima do cartão de pontos, para aparecer sem rolar. Em pé numa tela larga (600 dp ou mais: um tablet ou dobrável em pé, desde 2026-12-18; desde 2026-12-22 contando a largura dentro da margem, 540 dp, para valer também num dobrável de 600 dp), os cards de cada módulo ficam dois por linha, para as fotos não se esticarem pela tela toda. Numa janela com menos de 480 dp de largura, mesmo mais larga que alta (um computador com zoom de 400%, WCAG 1.4.10, desde 2026-12-22), a Home fica no layout em pé: deitada, a coluna da esquerda deixava uns 200 dp e a saudação quebrava letra por letra. O resto do app (login, questionário, afinador) continua só em pé. |
| Ícone do app | Decidido em 2026-12-07: a **cabeça do Tom** (o pombo), do Figma ("Biblioteca" → "Mascote Tom" → "CABEÇA TOM ORIGINAL 1", nó 496:429), em vetor, sobre o verde-azulado escuro das telas (#186066). Ícone adaptável (`ic_launcher_foreground` e `ic_launcher_background`), dentro do círculo de 66 dp que todo celular mostra, seja o ícone redondo ou quadrado. No ícone temático (Android 13+), aparece a silhueta da cabeça. |
| "Olá, <nome>!" | O nome de usuário da conta que entrou, guardado no celular pelo login (`KnownAccountStore`). |
| Cards | Decidido em 2026-12-01: **iguais ao Figma**, 7 cards em 3 módulos (`app.bardo.ui.home.HomeCatalog`). Desde 2026-12-04, o card **"Partes do violão"** mostra as estrelas e o "0/3" do próprio aluno (seção 15). Desde 2026-12-17, os cards dos acordes contam **quantos acordes do card estão em "Domina"** (a faixa, nunca o número, seção 5) e "Músicas infantis" conta **as músicas com pelo menos uma estrela** (seção 18); as 3 estrelas do card só vêm com todos. Nos cards "Afinando o violão" e "Cordas, casas e dedos", os números e as estrelas ainda não vêm do progresso. |
| Botão "Começar/Continuar" | Desde 2026-12-18 (o botão grande de "seguir em frente" dos apps de aprender jogando): com o Módulo 2 aberto, embaixo do nível e da meta do dia, um botão amarelo **"Começar: <música>"** (antes da primeira estrela) ou **"Continuar: <música>"** abre direto a primeira música da trilha ainda sem estrela (`SongPath.nextToEarn`, `NextUp`). Some quando a trilha inteira tem estrela. Numa janela deitada e alta (tablet ou computador, desde 2026-12-18), o botão fica ao lado do cartão de pontos, e não embaixo. Desde 2026-12-22, só a partir de 1180 dp de largura: num tablet deitado mais estreito (1024 × 600), o cartão ao lado ficava com uns 500 dp, as conquistas em cinco linhas e os módulos abaixo da tela; ali o botão vem em cima e o cartão fica largo, como num celular deitado. Num tablet deitado de 1000 dp ou mais (1024 × 600, desde 2026-12-22), o botão fica na linha da saudação, à direita, em vez de numa linha só para ele, para os módulos aparecerem sem rolar. Ali, o cartão de pontos pode chegar a 960 dp de largura (720 nos outros casos), para as conquistas ocuparem menos linhas e os módulos aparecerem mais cedo (desde 2026-12-19). Não muda o BKT nem o que abre. |
| Módulos trancados | Decidido em 2026-12-04: os **Módulos 2 e 3** ficam cinza, com um cadeado, até o aluno ter as **3 estrelas de "Partes do violão"**. Tocar num card deles mostra "Conclua o Módulo 1 (as 3 estrelas de Partes do violão) para abrir este módulo.". Os cards do Módulo 1 ficam sempre abertos. |
| Cards que abrem algo | Decidido em 2026-12-01: **"Afinando o violão"** abre o **afinador** (seção 14), **"Partes do violão"** abre os **tutoriais de Partes do violão** (desde 2026-12-04, seção 15; antes abria a aula 1), **"Cordas, casas e dedos"** abre a **aula 2**. Desde 2026-12-15, **"Acordes menores"**, **"Acordes maiores"** e **"Acordes com sétima"** abrem a lista dos acordes do card (seção 11, "Aulas de outros acordes"); o Mi menor (aula 3) é o primeiro dos menores. "Músicas infantis" abre o **Tocar junto** em rolagem lateral, com as melodias e as faixas que trocam de acorde (seção 3, revisão de 2026-12-15). |
| Fotos dos cards | Desde 2026-12-05, os 3 cards do Módulo 1 têm as fotos mandadas pela equipe (`img_card_tuning`, `img_card_guitar_parts`, `img_card_strings_frets`, em `res/drawable-nodpi`, cortadas no formato do card). Desde 2026-12-18, os cards dos acordes ("Acordes menores", "Acordes maiores", "Acordes com sétima") mostram no lugar da foto o desenho dos três primeiros acordes do card (`ChordBox`, como na lista dos acordes); o card "Músicas infantis" mostra os acordes da próxima música da trilha (`SongPath.nextToEarn`; a primeira da trilha antes de qualquer estrela). O título do card dizia "Músicas infantil" e foi corrigido para "Músicas infantis". **Falta registrar de onde vêm as fotos** (licença, seção 4). |
| Menu | As três linhas, no canto superior esquerdo, abrem o menu deslizando da esquerda, com um escurecimento sutil atrás; tocar nelas de novo, fora do menu ou no Voltar do celular fecha. |
| Ícones do menu | Adicionados em 2026-12-04, do Figma ("Ícones e botões de navegação"): diapasão em "Afinador" (`ic_tuner`, nó 846:684), livro com nota em "Biblioteca" (`ic_library`, nó 846:579) e o símbolo do Bardo em "Perguntas frequentes" (`ic_faq`, nó 846:303). Mesmo cinza claro dos ícones de "Minha conta" e "Sair". |
| Itens do menu | **"Afinador"** abre o afinador (decidido em 2026-12-01). "Meu perfil", "Minha conta", "Biblioteca" e "Perguntas frequentes" ainda não têm tela: mostram "… chega em breve.". |
| Excluir conta (temporário) | Decidido em 2026-12-04, para testar o código do cadastro com o mesmo e-mail. **"Excluir conta (teste)"**, no fim do menu, pergunta "Tem certeza?" e apaga a conta no Supabase com tudo que é dela (`delete_my_account`: perfil, progresso, código). O celular esquece a conta e as respostas do questionário e das aulas (`ForgetStudentUseCase`), e o app volta ao início do cadastro. **Tirar antes de o app ir para alunos de verdade.** |
| Sair | Decidido em 2026-12-01. Encerra a sessão (`AuthRepository.signOut`) e volta para "Bem vindo de volta". O nome e o e-mail continuam no celular; a senha nunca foi guardada. Sem internet, a sessão é esquecida no celular do mesmo jeito. |
| Prática do Mi menor | Aberta pelo card "Acordes menores", na lista dos acordes (`GuidedChordLessonRoute`). |

---

## 14. Afinador

Implementado em 2026-12-01, a partir do Figma ("Corda Ré selecionada", "Afinação acima", "Afinação abaixo" e "Corda afinada"; nós 481:149, 520:184, 522:202 e 522:227).

| Aspecto | Como está |
|---|---|
| Onde roda | Revisto em 2026-12-01, a pedido da equipe: **dentro do app completo**, aberto pelo card **"Afinando o violão"** (Módulo 1) e pelo item **"Afinador"** do menu; a seta de voltar leva de volta à Home. |
| APK separado | O APK de teste "Bardo Afinador", que abria direto no afinador, **saiu em 2026-12-04**, a pedido da equipe: o Releases volta a ter só o app completo. A última versão com ele é a teste-30. |
| Camadas | A lógica fica no Domínio (`app.bardo.domain.tuning`: `Tuner`, `TunerFilter`, `StringTuning`) e só usa a interface `PitchDetector`, sem mexer em `domain.audio`. A tela é `app.bardo.ui.tuner`. O afinador não grava nada: não entra no BKT nem no histórico de tentativas. |
| Estados | Sem nota: "Toque a corda ‘Ré’". Acima: "Descer a afinação". Abaixo: "Subir a afinação". Na nota: "Isso mesmo!" e aparece o botão "Praticar". |
| Tempo de resposta | Decidido em 2026-12-01: cerca de **1 segundo**. Depois de um silêncio, a resposta só aparece quando a nota soou por 1 s; a agulha mostra a mediana do último segundo; quando o som acaba, a última resposta fica 1,5 s (`TunerFilter`). |
| Afinada | Até `7` cents da nota (`StringTuning.IN_TUNE_CENTS`, a largura da caixa clara da régua no Figma). A régua vai de −50 a +50 cents. A regra de oitava da 6ª corda (seção 4) vale aqui também. Valores provisórios: medir com violão real. |
| Escolher a corda | Tocando na tarraxa. Começa na 6ª corda (mi grave). A troca é animada: as cores passam de uma corda para a outra, a tarraxa nova dá um pulinho e a corda nova treme, como se tivesse sido tocada. |
| Desenho | A cabeça do violão no Figma é uma imagem com a corda Ré marcada. Ela foi redesenhada em vetor por camadas (`img_tuner_headstock`, `img_tuner_string_1…6`, `img_tuner_peg_1…6`) com `tools/trace_headstock.py`, para o app poder pintar qualquer corda. As letras das tarraxas são texto. A régua é desenhada pelo app (`TunerGauge`). |
| "Como afinar?" e "Praticar" | Ainda não têm tela: mostram "… chega em breve.". |
| Tela larga | Desde 2026-12-22: num tablet ou computador, "Como afinar?" e "Praticar" ficam juntos embaixo da cabeça do violão (a fileira para de crescer em 460 dp), em vez de irem para os cantos da janela. |

---

## 15. Partes do violão: tutoriais, exercício e estrelas

Implementado em 2026-12-04, a partir do Figma ("fluxo exercícios": módulo 837:520 e 849:1549; "Sua vez!" 841:750 e 849:1682; exercício 843:868 a 843:1444 e 851:281 a 857:734).
O card **"Partes do violão"** da Home abre esta sequência no lugar da aula 1 antiga (`LessonRoute`, que continua no código).

| Aspecto | Como está |
|---|---|
| Tutoriais | Três, nesta ordem (`app.bardo.tutoring.lesson.PartsTutorial`): **"O corpo do violão"**, **"A mão e o braço"** e **"Como apoiar o violão?"**. Cada card tem **"Assistir"** (ou o card inteiro) e **"Exercícios"**. |
| Vídeos | "O corpo do violão" e "A mão e o braço" usam o mesmo vídeo, "Partes do violão" (`k7fqfSOpZgA`): **a 1ª metade e a 2ª metade**, medidas pelo player enquanto toca. **Provisório**: quando a equipe disser os minutos certos, trocar só em `PartsTutorial` (`startSeconds`/`endSeconds`). "Como apoiar o violão?" usa "Como segurar o violão" (`C0JeZ3-69QY`) inteiro. |
| Player | `YouTubeSegmentPlayer` (`app.bardo.ui.components`), com a API oficial do YouTube no navegador interno (WebView), sem biblioteca nova. Desde 2026-12-05, o navegador interno fica **direto na janela do app**, por cima de tudo, e não dentro do desenho das telas: num celular de teste, dentro das telas ele saía todo preto (só o som tocava). Enquanto carrega, a página mostra "Carregando o vídeo…". O vídeo ocupa a **tela toda, deitada**, e começa sozinho. Os controles são os do próprio YouTube: as regras do YouTube **não deixam o app desenhar nada por cima do player**, por isso o desenho do Figma com botões sobre o vídeo não foi feito. Para sair, o Voltar do celular. Sem internet ou se o vídeo não tocar: aviso, "Abrir no YouTube" e, depois, "Já assisti no YouTube". |
| Depois do vídeo | **"Sua vez!"**: "Estou pronto!" vai para o exercício (só "O corpo do violão" tem) ou volta aos cards; "Clique aqui" passa o vídeo de novo. |
| Exercício | Só em "O corpo do violão": "Como se chama esta peça presa no tampo, onde fica encaixado o rastilho?" Resposta certa: **Cavalete** (`PartsExerciseAnswer`). A resposta tocada fica verde (certa) ou laranja (errada) e sobe o aviso: "Isso mesmo!" → "Continuar" → **"Lição Concluída!"**; "Boa tentativa!" → "Tentar novamente" ou "Prefiro rever o conteúdo" (o vídeo). Com teclado (desde 2026-12-18, WCAG 2.1.1), **1 a 4** respondem (o número aparece antes de cada resposta) e **Enter** continua ou tenta de novo (`keyShortcuts`). |
| "Lição Concluída!" | O arco enche, animado, até a parte das 3 estrelas já ganhas (33%, 67% ou 100%). "Voltar ao início" volta aos cards; "Próxima aula" abre o vídeo do tutorial seguinte. Os dois botões param de crescer em 280 dp (desde 2026-12-22; antes esticavam pela tela toda num tablet ou computador). |
| Estrelas | "O corpo do violão": vídeo assistido até o fim **e** exercício certo. "A mão e o braço" e "Como apoiar o violão?": vídeo assistido até o fim. As estrelas aparecem no card da Home (`PartsProgress`). |
| Ordem | Cada tutorial abre quando o anterior tem a estrela; tocar num tutorial trancado avisa "Assista ao tutorial anterior para abrir este.". |
| Módulo 1 completo | **3 estrelas**: os Módulos 2 e 3 da Home abrem (seção 13) e a aula 1 conta como concluída. |
| Onde fica o progresso | No celular, um arquivo por conta (`tutorials-<e-mail embaralhado>.json`, `app.bardo.learner.lesson`), como a conclusão das aulas. Ainda não vai ao Supabase (tabela nova, zona protegida). "Excluir conta (teste)" apaga esse arquivo também. Nada disso entra no BKT. |
| Tablet em pé | Desde 2026-12-22: os cards dos tutoriais param de crescer em 460 dp, no meio da tela, para as fotos não se esticarem pela largura toda. |
| Orientação | O vídeo fica sempre deitado; as outras telas viram com o celular (em pé ou deitado, se a rotação automática estiver ligada), com os dois layouts do Figma. |
| Fotos | Desde 2026-12-05, cada tutorial tem a foto mandada pela equipe (`img_tutorial_body`, `img_tutorial_neck`, `img_tutorial_support`). A de "A mão e o braço" veio pequena (334 px de largura) e pode parecer um pouco borrada. **Falta registrar de onde vêm as fotos** (licença, seção 4). |
| Provisórios | O violão do exercício (redesenhado em vetor a partir da imagem do Figma com `tools/trace_flat_image.py`, as cordas podem parecer um pouco tracejadas) e a divisão do vídeo ao meio. |

---

## 16. Versão para iPhone (iOS)

Aprovada pela equipe em 2026-12-08. Proposta, fases e pendências: `docs/decisao-versao-ios.md`.

| Aspecto | Decisão |
|---|---|
| Caminho | **Kotlin Multiplatform**: um módulo `shared` com o que serve aos dois sistemas; o app Android (`app`) usa esse módulo e continua igual para o aluno. Um app em Swift separado foi descartado: seria escrever o BKT e a tutoria duas vezes. |
| Fase 1 (2026-12-08) | O módulo `shared` foi criado e recebeu, **sem mudar uma linha**, o que já era Kotlin puro: o domínio (menos o áudio do Android e o `Tuner`), a tutoria, o BKT (`learner.bkt`) e as regras das contas. Os pacotes continuam os mesmos (`app.bardo.…`). |
| Fase 1b (2026-12-08) | Foram para o `shared` as classes que usavam `@Synchronized`: `StringStrikeListener`, `Tuner`, `LearnerRepository`, `InMemoryLearnerStore`, `ChordPracticeController` e `TuningCheckController`, e também `PartsProgress`. O `@Synchronized` virou uma trava que funciona nos dois sistemas (`app.bardo.concurrency.Guard`: `ReentrantLock` no Android, `NSRecursiveLock` no iPhone), e cada método que era `@Synchronized` roda dentro dela (`guarded`). A hora da tentativa vem de `app.bardo.time.currentTimeMillis`; o relógio do afinador conta só o tempo entre leituras (`TimeSource.Monotonic`); `Math.round` virou `roundToInt` (mesmo arredondamento); o limite de silêncio foi para `PitchDefaults`. Os 259 testes de antes continuam passando sem mudança. |
| Fase 3 (2026-12-08) | Para o site ter o app completo (seção 17), foram para o `shared` as contas e a sincronização (`SupabaseAuthRepository`, `BardoSupabase`, `learner.sync`), os arquivos do aluno (`File…Store`, agora sobre `app.bardo.storage.TextFile`), os *UseCases* (agora `forAccount(email)`, sem `Context`), `PracticeReminder` (com `kotlinx-datetime`) e a impressão digital dos nomes de arquivo (`Sha256`, igual ao `MessageDigest`: os arquivos de antes continuam achados). O que cada sistema dá no lugar do `Context` fica em `app.bardo.platform.BardoDevice` (onde ficam os arquivos, a última conta e o microfone), preenchido pelo `MainActivity` e pelo site. As telas foram para o módulo `ui` (Compose Multiplatform). |
| Regra do `shared` | Nada de Android, Java (`java.*`, `@Synchronized`, `System`) ou iOS em `shared/src/commonMain`. O que precisa disso fica no app de cada sistema. |
| Regra do `ui` | Nada de Android em `ui/src/commonMain`. O que só um sistema tem fica em `androidMain` / `wasmJsMain`, atrás de uma função comum: `PlatformBackHandler`, `rememberMicrophoneAccess`, `rememberPracticeCalendar`, `FollowOrientation`, `HideSystemBars`, `YouTubeVideoPlayer` e `SegmentVideoPlayer`. Textos e desenhos: `Res.string…` e `Res.drawable…` (Compose resources), lidos de `app/src/main/res` na compilação. |
| O que ficou no app Android | Só o que é do Android: `MainActivity`, TarsosDSP (`TarsosPitchDetector`, `PitchDetectors`), `SharedPreferencesKnownAccountStore`, os recursos (`app/src/main/res`, uma cópia só) e o `AndroidManifest.xml`. A versão para iPhone ainda precisa da sua (arquivos, microfone e agenda). |
| Testes | Os de antes continuam em `app/src/test`, sem mudança, e testam o código do `shared`. Os novos da parte comum ficam em `shared/src/commonTest` e rodam **no computador e no simulador do iPhone** (CI `iPhone`), com `kotlin-test` (do próprio Kotlin, Apache 2.0): a trava, o relógio, as estrelas e os números do BKT da seção 5. |
| Sem Mac | A equipe não tem Mac. A CI compila o `shared` para iPhone e roda os testes dele no simulador do iPhone, numa máquina macOS do GitHub (`.github/workflows/ios.yml`). Às vezes o GitHub não acha uma máquina macOS livre e cancela o teste sem rodar: basta rodar de novo. Ela só roda quando `shared/`, `gradle/` ou os arquivos `*.gradle.kts` mudam, porque, com o repositório privado, cada minuto de macOS conta como 10 minutos do plano gratuito do GitHub. |
| Dependências novas | `org.jetbrains.kotlin.multiplatform` e `com.android.kotlin.multiplatform.library` (plugins do Gradle) e `kotlinx-coroutines-core`, que o app já usava (todos Apache 2.0). |
| `⏳ PENDENTE` | Conta da Apple (gratuita ou paga), como instalar no iPhone sem Mac e a licença GPL-3.0 diante da App Store (`docs/decisao-versao-ios.md`, seção 6). Não publique nada na App Store antes dessas decisões. |

---

## 17. Versão para navegador (site)

Decidido em 2026-12-08: o Bardo também roda no navegador, em **https://tourmaline-narwhal-8d28f3.netlify.app**, a partir do mesmo código (seção 16). Um site abre no iPhone (Safari) sem App Store, sem Mac e sem conta da Apple.

| Aspecto | Decisão |
|---|---|
| O que já tem | Desde 2026-12-08, **o app completo**, as mesmas telas do Android (módulo `ui`): abertura, cadastro, login, questionário, Home, Partes do violão, aulas 1 a 3, afinador e progresso. As contas e o progresso são os mesmos do celular (Supabase). Antes, só o afinador. |
| Como funciona | Módulo `web`: Compose Multiplatform compilado para WebAssembly (`wasmJs`). A lógica vem do `shared`, que também compila para o navegador (`Guard` e relógio próprios, em `shared/src/wasmJsMain`). |
| Detecção de notas | O TarsosDSP (Java) não roda no navegador. O `shared` ganhou um YIN em Kotlin comum (`YinPitch` e `SlidingPitchAnalyzer`, em `app.bardo.domain.audio`), feito passo a passo como o YIN do TarsosDSP: um teste confere que os dois dão **a mesma nota e a mesma confiança** (`YinPitchMatchesTarsosTest`). Serve também ao iPhone (fase 2). **O Android continua com o TarsosDSP.** Falta validar com violão real no navegador, como em `docs/teste-tarsos.md`. |
| Microfone | `BrowserPitchDetector` (`ui`, `wasmJsMain`), pela Web Audio API, com cancelamento de eco, redução de ruído e ganho automático desligados, como o `VOICE_RECOGNITION` do Android. O navegador só abre o microfone num site `https` e depois de um toque: a primeira tela que escuta mostra **"Permitir o microfone"**; depois disso, a visita toda pode escutar (`BrowserMicrophone`). Se o navegador bloquear, aparece como liberar no navegador (`web_mic_denied`). |
| Progresso no navegador | Os arquivos do aluno ficam no armazenamento local do navegador (`BrowserTextFile`, chaves `bardo.learner/…`) e a última conta em `bardo.known_account/…` (nunca a senha); a sessão do Supabase, também no navegador. Tentativas feitas sem internet vão ao banco depois, como no celular. |
| Vídeos, Voltar e agenda | Os vídeos são o player do YouTube numa moldura sobre a tela (o endereço do site identifica o Bardo ao YouTube); o vídeo de "Partes do violão" ocupa a janela, com **"Voltar"** em cima (nada por cima do player). O Voltar do navegador e a tecla Esc funcionam como o Voltar do celular (`WebBack`). O lembrete abre a página do Google Agenda numa aba nova, já preenchida. |
| Textos, desenhos e fontes | Vêm do app Android (`app/src/main/res`), copiados na hora de compilar (`ui/build.gradle.kts`): uma cópia só de cada. Os textos que só o site mostra ficam em `ui/src/webStrings/values/strings_web.xml`. Os dois avisos de `web/src/wasmJsMain/resources/index.html` ("Carregando o Bardo…" e o de navegador antigo) aparecem antes de o app carregar, por isso não vêm do `strings.xml`. |
| Navegadores | Chrome, Firefox e Safari atualizados. No iPhone, **iOS 18.2 ou mais novo** (o Kotlin no navegador depende de um recurso recente do Safari); nos mais antigos aparece um aviso. O site não consegue virar a tela nem esconder as barras do navegador: as aulas mostram o layout da forma que a janela tiver. |
| Publicação | `.github/workflows/web.yml`: testa a parte comum no navegador (Node.js), compila o site e publica no **Netlify** com a Netlify CLI (MIT, só na CI). Na `main`, no endereço principal; num PR, numa prévia (`https://pr-<número>--tourmaline-narwhal-8d28f3.netlify.app`). A chave fica nos segredos do repositório (`NETLIFY_AUTH_TOKEN`), **nunca** no código ou em conversa. Sem a chave, o site é compilado mas não publicado. |
| Dependências novas | Compose Multiplatform (`org.jetbrains.compose`, JetBrains, Apache 2.0), já previsto na fase 3 da seção 16. Desde 2026-12-08, para o app completo: Kotlin 2.3.20 e Compose Multiplatform 1.11.1 (o supabase-kt para navegador pede o Kotlin 2.3), as versões da JetBrains de `lifecycle-viewmodel-compose`, `lifecycle-runtime-compose` (2.11.0) e `navigation-compose` (2.9.2), `ktor-client-js`/`ktor-client-darwin`, e `kotlinx-serialization-json` e `kotlinx-datetime` declarados no `shared` (já vinham com o supabase-kt). Todos Apache 2.0. Na compilação do site, o Node.js e o Binaryen são baixados pelo Gradle, e os pacotes JavaScript vêm pelo npm (`kotlin.js.yarn=false`, `kotlin-js-store/`). |
| Falta conferir | Com violão real no navegador (como em `docs/teste-tarsos.md`), e o login e os vídeos no site publicado: daqui o navegador de teste não alcança o Supabase nem o YouTube. |


---

## 18. Pontos, níveis e conquistas (gamificação)

Decidido em 2026-12-16, a pedido da equipe ("deixar o app o mais comercial possível, com gamificação").

| Aspecto | Decisão |
|---|---|
| O que é | Pontos (XP) a cada passada, **níveis** (um a cada 300 pontos), **dias seguidos** de prática e **8 conquistas** ("Primeira música", "Sem errar nada", "Troca de acordes", "Melodista", "10 seguidas", "3 dias seguidos", "Uma semana tocando", "Nível 5"). |
| Separado do BKT | Os pontos **nunca** mudam o P(L) nem a faixa de maestria (seção 5), e a faixa continua sendo o que decide o progresso. A melodia, que não entra no BKT, dá pontos. |
| Quando ganha | No fim de cada passada: o "Tocar junto" (acorde, faixa que troca de acorde e melodia) e a prática corda por corda. Parar no meio não dá pontos. |
| Acessibilidade | Desde 2026-12-16 (WCAG 1.4.1): no Tocar junto, cada resultado tem um símbolo além da cor (✓ certo, ponteiro de relógio cedo ou atrasado, ✗ errado ou perdido), também na legenda; a frase de retorno é anunciada pelo leitor de tela sem mover o foco (WCAG 4.1.3). Contraste (WCAG 1.4.3 e 1.4.11): texto escuro sobre as cores claras das notas e acordes (laranja, verde-azulado, amarelo) e branco só sobre o vermelho (`inkOn`); as barras de nível nos cartões brancos são verde-azulado escuro (7:1), não amarelo (1,6:1); estrela apagada em cinza. A paleta continua `⏳ PENDENTE` (seção 6): só mudou qual token vai sobre qual. Letra grande do sistema (WCAG 1.4.4, desde 2026-12-22): os cards da trilha, do Tocar junto, da lista dos acordes e da Home crescem com o texto, em vez de cortar o rodapé ("Ainda não praticado", "0/3"), com a letra a 160%. Num celular em pé, durante a passada, o braço também fica mais baixo com a letra grande, para a frase do Tom e "Parar sem contar" (ou "Pausar") continuarem aparecendo sem rolar. Antes de começar, com a letra grande num celular em pé, a explicação desce para baixo dos botões, para "Permitir o microfone" (ou "Começar") aparecer sem rolar, e as velocidades da melodia usam uma letra menor, para "Devagar" e "Normal" não saírem cortados. Na aula guiada, a barra das etapas mede o espaço em letras, e não em dp, para "Próxima etapa" não sair cortado; e, com a letra grande num celular em pé (130% ou mais, `isBigTextPhone`), "Começar a aula" (etapa 1) e os botões do resumo (etapa 7) vêm antes da lista, como num celular pequeno; "Já montei o acorde" fica ao lado do Tom (etapa 3), a prática corda por corda usa os textos menores do celular pequeno (etapa 4) e os botões do resultado vêm logo abaixo do título (etapa 5). O cadeado de "Abre com 1 ★ na anterior" cresce junto com o texto. |
| Onde aparece | No fim da passada, um cartão com os pontos subindo, o nível, os dias seguidos e as conquistas novas (`RewardCard`); na Home, embaixo da saudação, o nível, os pontos, os dias seguidos e todas as conquistas, as que faltam em cinza (`PracticeStatsBar`). Desde 2026-12-18, as que faltam e contam aos poucos ("3 dias seguidos", "Uma semana tocando", "Nível 5") dizem quanto falta ("1/3"; `XpRules.progressTo`) e vêm logo depois das ganhas, a mais perto primeiro. Embaixo da barra do nível, na Home e no cartão de prêmio, "Faltam N XP para o nível X" (`XpRules.toNextLevel`, desde 2026-12-18). Num cartão largo (tablet ou computador, 560 dp ou mais, desde 2026-12-18), as conquistas descem em linhas e aparecem todas, porque com o mouse não dá para arrastar a linha para o lado (na Home de um computador ou tablet deitado, desde 2026-12-22, mesmo com o cartão mais estreito: numa janela de 1100 × 700, "Uma semana tocando" saía cortada); no celular, continuam numa linha que desliza. Tocar numa conquista da Home mostra, embaixo, como ganhá-la ("3 dias seguidos: Pratique 3 dias seguidos.") ou que já foi ganha, com contorno na escolhida (ISO 9241-110, autodescrição; desde 2026-12-18). |
| Camadas | As regras são da Tutoria (`app.bardo.tutoring.gamification`: `XpRules`, `Achievement`, `RewardUseCase`); o Aluno só guarda (`app.bardo.learner.progress.PracticeStats`, um arquivo por conta no celular, `practice-<e-mail embaralhado>.json`); a tela só mostra. Ainda não vai ao Supabase (tabela nova, zona protegida). "Excluir conta (teste)" apaga esse arquivo também. |
| Estrelas e recorde | Desde 2026-12-16: cada passada do Tocar junto ganha **0 a 3 estrelas** (1 com 50% certas e no tempo, 2 com 80%, 3 sem errar nada; `XpRules.starsFor`) e o **recorde** de cada música (e de cada velocidade da melodia) fica guardado; passar dele mostra "Novo recorde!"; ficar abaixo dele mostra quanto faltou ("Faltaram 5% para bater o recorde de 93%.", `Reward.shortOfRecord`, desde 2026-12-18). Desde 2026-12-18, durante a passada, a barra de cima mostra **"Recorde: N%"** a bater (`LocalSongRecord`); na melodia, o recorde da velocidade escolhida. As estrelas não mudam a regra dos 80% do BKT (seção 5). |
| Onde aparece o recorde | Desde 2026-12-16: na lista do Tocar junto, cada música mostra as estrelas e o recorde (o melhor de qualquer velocidade, na melodia). Desde 2026-12-18, o card de uma melodia com estrela diz a velocidade mais rápida em que ela tem estrela ("Estrela no Normal", `MelodySpeed.fastestStarred`). |
| Lista do Tocar junto | Desde 2026-12-17: cada música é um card da biblioteca de elementos, igual aos da Home (`BardoLessonCard`): a melodia mostra as primeiras notas nas cordas, com a casa (`MelodyTab`), e a faixa mostra o desenho de cada acorde (`ChordBox`); embaixo, as estrelas e o recorde. Cards centralizados, dois por linha no celular. Quando o texto não cabe ("Uma nota de cada vez, nas cordas 5, 4 e 3" num celular), o card cresce, e os da mesma linha crescem junto, em vez de cortar o texto com "…" (desde 2026-12-22). Com mais de dois por linha, cada card tem pelo menos 200 dp, para os nomes não quebrarem, e nenhum card fica sozinho na última linha (num tablet em pé, as 4 variações ficam 2 e 2; desde 2026-12-18). Num celular grande deitado, as 4 variações cabem numa linha só (desde 2026-12-22; antes a última descia sozinha por causa do arredondamento dos pixels). Num card trancado ou "Novo!", o desenho desce um pouco e o cadeado ficou menor, para não cobrir o último acorde (desde 2026-12-22; antes cobria o Mi maior de "A · D · E"). Desde 2026-12-18, no topo, **atalhos para cada seção** (Trilha de músicas, Melodias, Variações, Trocando de acorde, Treino de ouvido), que rolam a lista até ela (sem animação, com "menos animação"); cada atalho diz quantas músicas da seção já têm estrela ("Melodias ★ 1/2"; `PlayAlongCatalog.starredOf`, desde 2026-12-18), e fica amarelo quando todas têm estrela; numa tela larga, os cinco atalhos ficam em duas linhas, três e dois (desde 2026-12-22; num computador, "Treino de ouvido" ficava sozinho na segunda); num celular pequeno (menos de 400 dp de largura) ou deitado (menos de 480 dp de altura), os atalhos ficam numa linha só, que desliza para o lado (`isNarrowWindow`, desde 2026-12-18); desde 2026-12-22, também em qualquer celular em pé (menos de 480 dp de largura): a 412 dp, eles ocupavam cinco linhas e empurravam "Começar: <música>" para o fim da tela. Num celular deitado (menos de 480 dp de altura, desde 2026-12-22), o Tom de cada seção (Melodias, Variações, Trocando de acorde) fica ao lado do título, e não embaixo, para os primeiros cards aparecerem sem rolar. Depois do atalho, o foco do teclado e do leitor de tela vai para o título da seção, com contorno amarelo (com folga em volta do título, desde 2026-12-18; desde 2026-12-22, o contorno envolve só o título, no meio, em vez de atravessar a coluna toda e passar dos cards num computador), e o Tab segue dali (desde 2026-12-18, WCAG 2.4.3). |
| Referências de apps de aprender com jogo | Desde 2026-12-17, a pedido da equipe ("busque referências do Duolingo"), só os padrões, sem marca nem arte de outro app: a **sequência de acertos** pula a cada acerto e, a partir de 5 seguidas, fica laranja, "5 seguidas! Que ritmo!", e pula mais a cada 5; no fim da passada, **três quadros**: Pontos, Precisão (certas e no tempo) e Sequência (a maior da passada) (`PassStatTiles`). Desde 2026-12-18, cada batida ou nota conferida mostra, na linha amarela, uma palavra que sobe e some ("Certo!", "Cedo", "Atrasou", "Errado", "Perdeu"), na cor e com o texto do resultado (`RhythmLane`); com "menos animação", só some, sem subir. Com "menos animação", nada pula e os números aparecem prontos. |
| Trilha de referência | Desde 2026-12-17, a pedido da equipe ("as aulas práticas precisam ter referência de uma trilha tocando"): **"Ouvir a música"**, antes de começar, toca a música do Tocar junto (acordes, melodias e a etapa 6 de cada aula), com o mesmo tempo da tela: os tiques do compasso para se preparar e cada acorde rasgueado para baixo, ou cada nota na sua corda. O som é de **violão de nylon gravado** (revisto em 2026-12-17, a pedido da equipe: o som sintetizado "está soando ruim"), do **Fluid (R3) GM SoundFont** (Frank Wen, **licença MIT**, compatível com a GPL-3.0; aviso em `ui/src/webStrings/files/guitar_nylon_LICENSE.txt`): uma nota a cada dois semitons, de Mi2 a Sol#4, 2 s cada, gerada por `tools/render_guitar_samples.py` (`GuitarSamples`, cerca de 650 KB, na pasta dos recursos comuns, sem mudar o `build.gradle`); a nota do meio é a de baixo tocada um pouco mais rápido. Enquanto as notas não carregam, o som feito pelo app (`PluckSynth`, Karplus-Strong). Sem biblioteca nova; toca pelo `AudioTrack` no Android e pela Web Audio no navegador (`rememberSoundPlayer`). **Durante a passada** (decidido pela equipe em 2026-12-17, "sempre tocando, sem pedir fone"): a trilha também toca enquanto o app escuta, do ponto em que a passada está, e para ao pausar, parar ou terminar (`PassSoundtrack`). No alto-falante, o microfone ouve a trilha junto com o violão: desde 2026-12-17 o app mede a trilha no compasso de preparação e só conta toques mais altos que ela, com a trilha a 50% do volume (seção 3, "Revisto em 2026-12-17"). **Conferir com violão de verdade** (`docs/teste-tarsos.md`). |
| "Qual acorde tocou?" | Desde 2026-12-17, a pedido da equipe ("precisam ter variações de aulas"): um treino de ouvido no Tocar junto, seção "Treino de ouvido". O app toca um acorde (o mesmo som da trilha) e o aluno escolhe entre **4 desenhos de acorde**; **5 rodadas**, passa com **4 certas** (`app.bardo.tutoring.lesson.EarQuiz`, provisório). Desde 2026-12-18, os acordes do treino são primeiro os das músicas de acordes em que o aluno já tem estrela (trilha, variações e trocas), na ordem das aulas, completados pelos próximos acordes das aulas até dar 5 (`EarQuiz.familiarPool`): o ouvido treina sons que a mão já conhece. Depois de cada resposta, uma faixa colorida com símbolo diz "Isso!" ou "Quase!" e o acorde certo; no fim, os três quadros e, se o aluno errou alguma, **o par que ele mais confundiu** ("Você confundiu o Lá menor com o Ré menor. Ouça os dois e compare:"), com um botão para ouvir cada um (`EarQuiz.mostConfused`: o par que mais se repetiu, em qualquer ordem, o primeiro no empate; desde 2026-12-18). Com teclado (desde 2026-12-18, WCAG 2.1.1), **1 a 4** escolhem o desenho (o número aparece no card), **R** toca de novo e **Enter** continua (`keyShortcuts`). Numa janela larga (computador ou tablet, desde 2026-12-18), os quatro desenhos ficam maiores. Num celular pequeno (320 dp de largura, desde 2026-12-22), ficam um pouco menores, dois por linha, em vez de um embaixo do outro. **Sem microfone e fora do BKT**: não é tentativa de nenhum acorde (seção 5) e não dá pontos. Tela: `EarQuizScreen`. |
| Desbloquear aos poucos | Decidido pela equipe em 2026-12-17 ("aplique esse conceito", o andaime: um recurso novo de cada vez, para não sobrecarregar o aluno): no Tocar junto, **cada música abre quando a anterior da lista ganha 1 estrela** (qualquer velocidade, na melodia); a primeira, "Brilha, brilha, estrelinha", fica sempre aberta. **"Qual acorde tocou?"** abre com a primeira estrela numa faixa de acordes; aberto, o card dele mostra os acordes que o treino vai pedir ("Acordes do treino: Em · Am · Dm · C · G", `EarQuiz.familiarPool`, desde 2026-12-18). As **variações de cada acorde** (2026-12-18) formam uma fila à parte por acorde: a primeira já vem aberta (o aluno conheceu o acorde na aula dele) e cada uma abre com 1 estrela na anterior. Uma música fechada fica cinza, com cadeado, e tocar nela diz o que falta ("Ganhe 1 estrela em … para abrir esta música."); uma aberta e nunca tocada mostra **"Novo!"**. No fim da passada, **"Nova música desbloqueada: <nome>!"**; se a próxima ainda está fechada, a tela diz o que falta e mostra "Voltar à lista" no lugar de "Próxima música". Regra na Tutoria (`app.bardo.tutoring.lesson.PlayAlongUnlocks`); não muda o BKT. **As aulas de acordes continuam todas abertas** (seção 11): o que a Tutoria faz em cada faixa continua `⏳ PENDENTE`. |
| Próxima música | Desde 2026-12-17: no fim de cada passada do Tocar junto, **"Próxima música: <nome>"** abre a seguinte da lista (as melodias, depois as faixas de acordes; `PlayAlongCatalog.songAfter`) e **"Voltar à lista"** sai. O Voltar do celular continua levando à lista. |
| Celular estreito | Desde 2026-12-18: durante a passada, numa janela com menos de 480 dp, os botões ("Parar sem contar", "Pausar") descem para baixo do Tom e da frase, que antes quebrava letra por letra (`PlayAlongFeedback`). Antes de começar (desde 2026-12-18), o braço fica mais baixo e, num celular em pé (menos de 420 dp), a legenda e os avisos descem para baixo dos botões, para "Permitir o microfone" e "Começar" aparecerem sem rolar (num celular pequeno, com menos de 700 dp de altura, desde 2026-12-22, a explicação também desce para baixo dos botões, e "Começar" vem antes do aviso do microfone); as velocidades da melodia ficam numa linha só, em três partes iguais (num celular dobrável fechado, 280 dp, com letra menor, desde 2026-12-22: "Devagar" saía cortado). Num celular deitado (menos de 480 dp de altura, desde 2026-12-18), o braço fica ainda mais baixo e "Ouvir a música" e "Começar" (ou "Permitir o microfone") ficam lado a lado, antes da explicação e da legenda. Na melodia, num celular pequeno deitado (568 × 320, desde 2026-12-22), o braço desce até 72 dp e a "Dica do Tom" vem depois desses botões, para "Começar" aparecer sem rolar embaixo das velocidades. No fim da passada, deitado, o braço vazio some e "Próxima música", "Tentar de novo" e "Voltar à lista" vêm logo abaixo do resultado, antes dos quadros e do prêmio (desde 2026-12-18). Ali (desde 2026-12-22), a barra da unidade da trilha e "Nova música desbloqueada" descem para baixo dos botões, para "Tentar de novo" e "Voltar à lista" aparecerem sem rolar numa tela de 640 × 360. Desde 2026-12-22, o braço vazio some no fim da passada em qualquer tela (num tablet em pé, ocupava o lugar dos botões); e, também desde 2026-12-22, os botões vêm logo abaixo do resultado em qualquer tela de uma coluna só (num dobrável ou tablet em pé, antes ficavam embaixo de tudo). Numa janela larga (760 dp ou mais: computador ou tablet deitado, desde 2026-12-18), o fim da passada fica em duas colunas: o resultado, os botões e os quadros à esquerda; o prêmio e as linhas de cada acorde à direita, sem nada esticado pela janela e sem rolar. Ali, o braço vazio também some no fim da passada, para as linhas de cada acorde caberem num tablet deitado (1024 × 768). Numa janela com menos de 700 dp de altura (desde 2026-12-22), as linhas de cada acorde vêm antes do prêmio, para o acorde a treinar, com "Ouvir" e "Abrir a aula", aparecer sem rolar numa tela de 1024 × 600; na melodia, a frase da corda a treinar fica embaixo do prêmio, na coluna da direita, e não no fim da coluna da esquerda, onde saía da tela. Numa tela alta de computador (desde 2026-12-22), o fim da passada fica no meio da janela, na vertical, em vez de preso em cima com a metade de baixo vazia (`VerticallyCentred`); se não couber, rola como antes. Numa coluna só (um tablet em pé, desde 2026-12-22), o fim da passada fica com no máximo 560 dp, a largura do cartão do prêmio, e os quadros, a barra e as linhas de cada acorde terminam juntos. Durante a passada, numa janela larga, o braço fica mais alto (60% da altura da janela, até 460 dp nos acordes e 480 dp na melodia), para ler os acordes e as notas de longe, com o violão no colo (desde 2026-12-18); desde 2026-12-22, até 560 dp nos acordes e 580 dp na melodia, porque numa tela de 1600 × 900 ou Full HD o braço parava em 460 dp e sobrava um quarto da tela vazio embaixo. Ainda desde 2026-12-22, numa tela alta de computador o braço fica com a altura da janela menos 300 dp, se isso for mais que 60% (até 700 dp nos acordes e 720 dp na melodia): numa tela Full HD, 720 dp em vez de 580, sem sobrar um terço vazio embaixo. Num celular grande deitado (largo, mas com menos de 480 dp de altura, desde 2026-12-22), o braço fica mais baixo durante a passada (no máximo 220 dp), para a frase do Tom e "Parar sem contar" (ou "Pausar") aparecerem sem rolar. Nos acordes, num celular pequeno deitado (568 × 320, desde 2026-12-22), a altura da janela menos 240 dp, para "Próximo acorde" também caber inteiro. Num celular pequeno deitado, dentro da aula guiada (568 × 320, desde 2026-12-22), o braço desce até 80 dp durante a passada e até 72 dp antes dela, para "Permitir o microfone" (ou "Começar") e "Parar sem contar" caberem embaixo da barra das etapas. Num celular pequeno em pé (menos de 420 dp de largura e de 700 dp de altura, desde 2026-12-22), também: o braço fica com a altura da janela menos 360 dp, para "Pausar" (ou "Parar sem contar") aparecer sem rolar numa tela de 320 × 568. Num celular dobrável fechado (menos de 300 dp de largura), a altura menos 420 dp, porque a frase do Tom quebra em mais linhas (280 × 653). Num celular ou dobrável em pé mais alto (menos de 760 dp de largura, desde 2026-12-22), o braço cresce durante a passada, com a altura da janela menos 360 dp (de 280 a 520 dp; na melodia, a partir de 300), para as cordas ficarem mais afastadas e fáceis de ler, em vez de deixar metade da tela vazia (até 2026-12-22, menos 420 dp e no máximo 420 dp, e num celular de 412 × 915 sobrava um quarto da tela vazio embaixo). Dentro da aula guiada (etapa 6), um celular pequeno em pé tem menos de 480 dp abaixo da barra das etapas e era tratado como deitado: "Permitir o microfone" saía espremido ao lado de "Ouvir a música". Desde 2026-12-22, uma tela estreita (menos de 420 dp) nunca conta como deitada. Numa janela estreita e muito baixa (menos de 420 dp de largura e de 400 dp de altura: um computador com zoom de 400%, WCAG 1.4.10, desde 2026-12-22), o braço fica com 110 dp antes e durante a passada, para "Começar" e a frase do Tom aparecerem logo abaixo. Antes de começar, numa janela larga, a explicação fica com no máximo 640 dp de largura, cerca de 80 letras por linha (WCAG 1.4.8, desde 2026-12-18). Num computador (1060 dp ou mais de conteúdo, desde 2026-12-19; desde 2026-12-22, a partir de 880 dp, para valer também num dobrável ou tablet pequeno deitado, 960 × 600, com a explicação mais estreita), "Começar" (ou "Permitir o microfone") e "Ouvir a música" ficam numa coluna à direita da explicação, para aparecerem sem rolar numa tela baixa (1280 × 720). Ali (desde 2026-12-22), o braço antes de começar nos acordes fica com a altura da janela menos 300 dp (de 150 a 400 dp, como na melodia), em vez de 30% dela, sem sobrar uma faixa vazia embaixo (1024 × 600, 1280 × 720, 1280 × 800). Num tablet ou dobrável aberto em pé (420 dp de largura ou mais e 700 dp de altura ou mais, desde 2026-12-22), o mesmo: a altura menos 440 dp, até 400 dp, em vez de 280 dp com um terço da tela vazio embaixo (768 × 1024, 600 × 960). Na melodia, também (desde 2026-12-22): a altura menos 560 dp, até 400 dp, porque as velocidades ocupam mais espaço embaixo; numa tela Full HD, o mesmo. Num computador ou tablet deitado mais baixo, com os botões ao lado (desde 2026-12-22), o braço da melodia antes de começar fica com a altura da janela menos 420 dp (de 170 a 400 dp), em vez de 30% dela, sem sobrar uma faixa vazia embaixo (1024 × 768, 1280 × 720). |
| Contagem | Desde 2026-12-17: no compasso para se preparar, o número da contagem (1, 2, 3, 4) aparece grande no meio do braço, pulando a cada tempo; depois de "Continuar" na melodia, a contagem até voltar (`RhythmLane`, `bigCount`). |
| Teclado | Desde 2026-12-17 (WCAG 2.1.1): no Tocar junto, a **barra de espaço** começa, pausa e continua (`spaceBarAction`); com teclado (no site, ou um teclado ligado ao celular, `hasKeyboard`), a tela mostra a dica. Desde 2026-12-18, no fim da passada, a tecla **R** toca de novo (`retryKey`), com a dica embaixo dos botões; a barra de espaço ali continua apertando o botão em foco. Desde 2026-12-18 (WCAG 2.4.7), o card em que o teclado está (Tab) ganha um **contorno amarelo grosso** (`BardoLessonCard`, os cards da Home e os atalhos do Tocar junto); os botões amarelos ganham um contorno escuro por dentro (`focusRing`). Também a seta de voltar (contorno amarelo) e os botões "Ouvir" (contorno claro), "Etapa anterior" e "Próxima etapa" da aula guiada e as velocidades da melodia (contorno amarelo; escuro na velocidade escolhida), desde 2026-12-18. Também os botões do fim da passada ("Próxima música", "Tentar de novo", "Voltar à lista", "Ouvir" e "Abrir a aula") e do treino de ouvido (os quatro desenhos, "Ouvir de novo", "Continuar", "Jogar de novo"), escuro sobre o amarelo e o branco, amarelo sobre o fundo escuro (`rememberButtonFocus`), desde 2026-12-18. E os botões da aula guiada (demonstração, prática corda por corda, conferência da afinação, resultado e resumo), das aulas 1 e 2, da melodia ("Pausar", "Continuar", "Recomeçar") e do aviso do microfone, desde 2026-12-18. |
| Menos animação | Desde 2026-12-17 (WCAG 2.3.3): se o aluno pediu ao sistema menos animações ("Remover animações" no Android; "reduzir movimento" no navegador), o cartão de prêmio aparece pronto, sem confete e sem estrelas pulando, e a corda da vez para de pulsar (`reduceMotion`). O pulso da linha amarela continua: ele marca o tempo. |
| Vibração | Desde 2026-12-16: no Tocar junto, uma vibração curta a cada acerto e uma mais forte a cada erro (a vibração do próprio sistema, sem permissão nova). |
| Desafio do dia | Desde 2026-12-18 (desafio diário, como nos apps de aprender jogando): no topo da Trilha de músicas, um card **"Desafio do dia"** escolhe uma música da trilha **que já tem estrela** e ainda não tem 3 (todas, se todas têm 3), trocando a cada dia pela data (`SongPath.dailyChallenge`). Ganhar 1 estrela nela naquele dia dá **+30 pontos** uma vez (`XpRules.DAILY_CHALLENGE`, provisório); depois o card diz "Desafio de hoje concluído". Até lá, o card da própria música na trilha também ganha um selo amarelo "Desafio do dia" em cima (desde 2026-12-18). Na Home, embaixo da meta do dia, uma linha repete o desafio ("Desafio do dia: 1 estrela em … vale +30 pontos.") ou diz que já foi concluído (`RewardUseCase.Summary.challengeSongId`). Enquanto não foi concluído, a linha tem o botão **"Tocar"**, que abre direto a música do desafio (desde 2026-12-18). Antes da primeira estrela não aparece. Os dias guardados ficam no mesmo arquivo dos pontos (`PracticeStats.challengeDays`). Não muda o BKT nem o que abre. |
| Meta do dia | Desde 2026-12-16: **100 pontos por dia** (`XpRules.DAILY_GOAL`, provisório). A Home mostra um anel que enche com os pontos de hoje; o cartão de prêmio comemora quando a meta é cumprida e, enquanto não é, mostra "Meta do dia: N de 100 XP" com uma barrinha (desde 2026-12-18). Os pontos de cada dia ficam guardados por 14 dias. Desde 2026-12-18, embaixo do anel, **a semana**: os últimos 7 dias, hoje por último, cada um com a inicial do dia e uma bolinha cheia com ✓ nos dias com prática (`XpRules.lastWeek`); hoje tem o contorno mais grosso; num cartão largo, os dias ficam juntos, em no máximo 400 dp, em vez de se espalharem; num cartão de 750 dp ou mais (a Home num computador, desde 2026-12-22; num tablet em pé o cartão é mais estreito, e "XP" quebrava sozinho), a meta do dia e a semana ficam na mesma linha, para os módulos aparecerem sem rolar numa tela de 1366 × 768; embaixo de cada dia, os pontos ganhos nele (`XpRules.lastWeekXp`, desde 2026-12-18). Na primeira passada de um dia que continua a sequência (ontem também teve prática), o cartão de prêmio comemora com confete: "Mais um dia! N dias seguidos" (`Reward.streakExtended`). |
| Provisório | Os números de `XpRules` (10 pontos por batida, nota ou corda certa; 20 por terminar; 50 por acertar a tentativa; 50 por não errar nada; 25 pela primeira passada do dia; 300 por nível) e a lista de conquistas. Trocar só em `XpRules` e `Achievement`. |
