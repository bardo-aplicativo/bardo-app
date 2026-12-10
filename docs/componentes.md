# Especificação de componentes: o contrato entre áudio, tela e banco

Combinado em 24 de novembro de 2026 entre Enya (especificação), Rayan (módulo de áudio) e Myrella (tela).
Vale para a aula 3 (Mi menor, corda por corda) e para a conferência da afinação (`CLAUDE.md`, seção 11).

Este documento só junta o que as três partes precisam saber umas das outras. As decisões de fundo
continuam onde já estavam: `CLAUDE.md` (seções 3, 4, 5 e 10), `docs/decisao-corda-por-corda.md` e
`docs/banco-de-dados.md`. Se algo aqui contradisser esses arquivos, pare e pergunte.

Itens `⏳ PENDENTE` ainda não foram decididos: não invente um valor no código.

```
Microfone → [Áudio: detecta o toque e confere a corda] → resultado da corda
          → [Aluno: guarda a tentativa e atualiza o BKT] → [Tutoria: decide o próximo passo]
          → [Tela: mostra]
```

---

## 1. O que o módulo de áudio devolve

O módulo devolve duas coisas, em dois ritmos diferentes.

**Leituras contínuas**, cerca de 43 por segundo, enquanto estiver escutando (`PitchReading`):

| Campo | O que é | Para que a tela usa |
|---|---|---|
| `frequencyHz` | Frequência ouvida, ou vazio quando não há nota clara | Nada: a tela não interpreta frequência |
| `levelDb` | Volume do som | Barra de volume e aviso de ambiente barulhento |

**Um resultado por corda**, depois de cada toque (`StringCheckResult`):

| Resultado | Campos |
|---|---|
| Certa | Frequência ouvida e esperada |
| Errada | Motivo, frequência ouvida (vazia se não houve nota clara) e esperada |

Motivos de erro (`StringErrorType`): **corda solta** (`OPEN_STRING`), **outra nota** (`OTHER_NOTE`),
**abafada** (`MUTED`) e **quase certa** (`ALMOST`). O módulo entrega só o tipo; a tela escreve o texto.

O módulo **não** devolve nome de nota nem confiança: a confiança é filtrada dentro dele (mínimo
provisório de 0,85) e a comparação com a nota esperada acontece no `StringChecker`
(tolerâncias provisórias de 30 e 80 cents, `CLAUDE.md`, seção 4).

## 2. Como a tela chama o áudio

| Ação | Quem faz | Quando |
|---|---|---|
| Pedir a permissão do microfone | Tela | Antes de tudo, no passo 1 da aula 3 |
| `start()` | Tela | Ao entrar na conferência da afinação ou na corda da vez |
| `stop()` | Tela | Ao sair da tela, ao ir para segundo plano, ao terminar a tentativa |
| Perceber que o aluno tocou a corda | **Áudio** | O volume sobe de novo (a corda anterior pode continuar soando) |
| Conferir a corda | **Áudio** | Logo depois do toque, quando a nota fica **estável** (cerca de 0,08 s) |
| Mostrar o resultado | Tela | Assim que o resultado da corda chega |

A tela **não** adivinha quando o aluno tocou nem qual leitura vale: ela liga o microfone, espera o
resultado da corda e mostra. Enquanto espera, mostra o estado "Ouvindo" e a barra de volume.

**No código:** `StringStrikeListener`, em `app.bardo.domain.audio`, recebe as leituras de uma corda e
devolve um resultado. Revisto em 2026-12-09, porque a corda anterior, ainda soando, fazia cordas certas
saírem erradas e escondia toques mais fracos:

- **O que já estava soando:** as notas ouvidas no começo (cerca de 0,14 s) são as cordas anteriores.
  Ouvi-las de novo depois do toque não é erro do aluno: o app continua esperando.
- **Toque novo:** o volume sobe **3 dB** acima do mais baixo das últimas 8 leituras (cerca de 0,2 s),
  acima do silêncio. Se a própria nota esperada ainda estava soando ("Repetir esta corda"), precisa
  subir **6 dB**. Um toque mais fraco, escondido pela corda anterior, também conta se a nota certa
  aparecer estável.
- **Ataque:** as 2 leituras logo depois do toque ainda têm o som de antes e são puladas.
- **Nota estável:** a nota certa conta com 2 leituras seguidas que concordam; outra nota precisa de 3
  para a corda sair errada. Dizer "errou" pede mais certeza que dizer "acertou".
- **Sem nota clara:** se **20 leituras** (cerca de meio segundo) passarem depois do toque sem nota
  estável, a corda conta como abafada (`MUTED`). Se só as cordas anteriores foram ouvidas, o toque é
  esquecido e o app espera o próximo.

Em sons de violão sintetizados (com o grave fraco do microfone do celular), as cordas certas saíram certas
em 72 de 72 casos, contra 37 de 72 com a regra anterior ("primeira nota clara depois do toque"); dedo uma
casa fora, dedo sem apertar e corda abafada saíram com o erro certo em todos os casos
(`StringDetectionScenariosTest`). Os valores continuam **provisórios**: confirmar no roteiro de teste com
violão real (`docs/teste-tarsos.md`).

### O acorde inteiro de uma vez (rasgueado)

Decidido em 2026-12-09 (CLAUDE.md, seção 3). `ChordStrumListener` recebe o som bruto do microfone
(`PitchDetector.Listener.onSamples`, cerca de 1.024 amostras a cada 23 ms) e devolve um `Strum` por
rasgueado: **quando** começou (`atSeconds`, em segundos desde que começou a escutar) e **como saiu**
(`StrumCheck`):

| Resultado | Quando |
|---|---|
| `Correct` | Todas as notas ouvidas são do acorde (ou harmônicos delas) e as cordas que dá para conferir soaram |
| `Wrong(extraNotesHz, silentStrings)` | Uma nota fora do acorde (dedo na casa errada, corda errada) ou uma corda que não soou (abafada, não tocada) |
| `NotHeard` | Nenhuma nota clara: todas as cordas abafadas, ou só barulho |

Diferente da conferência corda por corda, ele **continua escutando**: um resultado por rasgueado, para
tocar junto no tempo. O resultado chega cerca de meio segundo depois do toque (o app precisa de 0,35 s
de som para separar notas a meio tom de distância).

Em sons de violão sintetizados (cordas até 20 cents desafinadas, rasgueado rápido ou lento, para baixo ou
para cima, volumes e barulho diferentes), o Mi menor certo saiu certo em 30 de 30 casos e o Mi maior,
o dedo uma casa fora, a 4ª corda solta e a 5ª ou a 3ª abafada saíram errados em 30 de 30
(`ChordStrumScenariosTest`). A 4ª corda abafada não é percebida: a nota dela é a mesma de um harmônico da
6ª. Os valores são **provisórios** até as gravações com violão de verdade.

**Revisto em 2026-12-10**, depois de a equipe ver o acorde certo sair errado num celular: o microfone do
celular ouve pouco grave, e a 5ª corda (si, 123 Hz) chegava fraca demais e era dada como "não soou". Agora
uma corda conta como tocada pela nota dela **ou por um dos 4 primeiros harmônicos que só ela faz** (a 5ª,
pelo de 370 Hz; a 3ª, pelos de 392 e 784 Hz). Num celular simulado que corta o grave em 150, 200 ou 300 Hz,
com cordas soando por segundos, até 20 cents desafinadas, som estourado e eco, o Mi menor certo saiu certo
em 23 ou 24 de 24 rasgueados (antes, 20 de 24 no primeiro celular, e 55 de 80 com o corte em 200 Hz), e os
erros (Mi maior, casa errada, corda solta, corda abafada) continuaram saindo errados
(`ChordStrumPhoneScenariosTest`).

**Na aula com tempo** (etapa 6 da aula 3, `TimedStrumController`, em `app.bardo.tutoring.rhythm`), cada
rasgueado vira um momento da música: o app anota, a cada pedaço de som, a que horas ele chegou (o mais cedo
de todos, para um pedaço atrasado não empurrar os toques), desconta o atraso do microfone (`0,05` s,
provisório, `StrumTiming.INPUT_LATENCY_SECONDS`) e entrega ao `StrumScorer`, que liga o toque à batida mais
perto (até meio tempo de distância). Dentro de `0,15` s da batida, ele está no tempo. Uma batida sem toque
só conta como perdida depois de `0,15 + 0,7` s, o tempo de o resultado do último toque chegar. Quando a
música acaba, a passada vira **uma tentativa** (`StrumAttempt`, certa com 80% das batidas certas e no tempo)
e vai ao BKT. Em som sintetizado, 16 de 16 toques no tempo saíram certos (`TimedStrumControllerTest`).

## 3. Quando o áudio não entende nada

| Situação | Como o áudio sinaliza | O que a tela faz |
|---|---|---|
| **Silêncio** | Volume abaixo do limite de silêncio. Não gera resultado: o módulo continua esperando | Continua em "Ouvindo". Depois de um tempo sem toque, mostra "Não consegui te ouvir" |
| **Tocou, mas sem nota clara** (corda abafada, ruído) | Resultado da corda: errada, motivo `MUTED` | Mostra a corda errada com a dica de corda abafada |
| **Microfone negado** | Aviso de erro `PERMISSION_DENIED` | Explica por que o app precisa ouvir e como liberar nas configurações do celular |
| **Microfone ocupado** | Aviso de erro `MIC_BUSY` | Pede para fechar outros apps que usam o microfone e tentar de novo |

- Só existem **dois avisos de erro**. Não há aviso genérico de "falha": a mensagem seria
  desconfortável para o aluno e não ajuda a resolver. Qualquer outra falha ao abrir ou ler o
  microfone usa o aviso `MIC_BUSY`, que já pede para tentar de novo.
- **No código** (2026-12-01): `PitchDetector.Listener.onError` recebe um `MicrophoneError`
  (`PERMISSION_DENIED` ou `MIC_BUSY`). O `TarsosPitchDetector` confere a permissão antes de abrir o
  microfone e transforma qualquer falha ao abrir ou ler o microfone em `MIC_BUSY`: o app não fecha mais.
  As telas da aula 3 mostram a mensagem; com `MIC_BUSY`, o botão "Tentar de novo" abre o microfone de novo.

**Tempos e limites:**

| Valor | Decisão |
|---|---|
| Limite de silêncio | `⏳ PENDENTE`. Faixa indicada pelo Rayan: entre **0,5 e 2,5 numa escala de volume de 0 a 10**. O valor exato sai do roteiro com violão real. |
| Tempo sem toque até "Não consegui te ouvir" | `⏳ PENDENTE` |
| Tempo em "Não consegui te ouvir" sem som até encerrar | **60 segundos**. Depois disso, a tela leva o aluno à tela final da atividade. |
| A atividade encerrada por silêncio conta como tentativa errada no BKT? | `⏳ PENDENTE`. Pela regra atual (`CLAUDE.md`, seção 5), só conta a passada completa até o resumo. |

## 4. O que o banco grava, e quando

Nada muda em relação a `docs/banco-de-dados.md`:

- **Quando:** uma vez por tentativa, na tela de resumo, depois da passada completa pelas cordas.
  Primeiro no celular, depois no Supabase quando houver internet.
- **`chord_attempts`:** acorde, acertou ou errou, data.
- **`string_results`:** uma linha por corda: certa na primeira vez, motivo do erro, frequência ouvida
  e esperada, se repetiu, se pulou.
- **`chord_mastery`:** o domínio do acorde (P(L) do BKT).
- **Não grava:** leituras contínuas, o som, a conferência da afinação, "refazer só as erradas" e a
  prática livre.

Quem grava é o modelo do aluno (`app.bardo.learner`). Nem o áudio nem a tela falam com o banco.

## 5. Quem decide se foi acerto

**Nem o módulo de áudio sozinho, nem a tela.**

| Decisão | Quem decide | Onde |
|---|---|---|
| A corda saiu certa? | Áudio, comparando com a nota esperada | `StringChecker` |
| A tentativa foi acerto? | Modelo do aluno: só se todas as cordas saíram certas na primeira vez, sem repetir nem pular | `ChordAttempt.isCorrect` |
| O que vem depois | Tutoria | `app.bardo.tutoring` |

A tela **só mostra** o que recebeu (`CLAUDE.md`, seção 2). Ela nunca compara notas nem decide acerto.

---

## Confirmações

- [x] Rayan (áudio), em 24/11/2026
- [x] Myrella (tela), em 24/11/2026, pelo WhatsApp
