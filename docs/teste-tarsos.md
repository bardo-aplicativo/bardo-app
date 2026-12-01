# Teste do TarsosDSP no Bardo

Esta era uma tela **temporária** para responder a uma pergunta: o TarsosDSP detecta as notas do violão com precisão e rapidez suficientes no Android?

> **A tela de teste saiu do app em 2026-12-01**, quando a Home ficou pronta. Para repetir o roteiro abaixo, instale a versão **teste-18** (ou uma anterior) da página [Releases](https://github.com/bardo-aplicativo/bardo-app/releases): ela ainda abre na tela de teste depois do login. O código da tela continua no histórico do Git, no arquivo `ui/dev/TarsosTestScreen.kt`.

Adaptado do LEIA-ME do teste original (pacote `com.bardo.bardo`). O código agora segue o `CLAUDE.md`: pacote `app.bardo`, TarsosDSP só em `domain.audio`, textos em `strings.xml`.

## O que tem aqui

| Arquivo | Para que serve |
|---|---|
| `domain/audio/TarsosPitchDetector.kt` | Liga o microfone e passa o som para o algoritmo do TarsosDSP. Implementa a interface `PitchDetector`. É o **único** arquivo que importa o TarsosDSP. |
| `domain/audio/PitchAlgorithm.kt` | Os três algoritmos comparados no teste (YIN, YIN rápido, McLeod), com nomes nossos. |
| `domain/audio/PitchDiagnostics.kt` | A leitura bruta, com tudo o que o painel de diagnóstico mostra. |
| `domain/NoteMapper.kt` | Converte Hz em nota (E2, Mi, cents). Kotlin puro. |
| `ui/dev/TarsosTestScreen.kt` | A tela de teste. **Removida** em 2026-12-01; existe até a versão teste-18. |
| `test/.../NoteMapperTest.kt` | Testes automáticos da conversão de notas. |
| `test/.../TarsosPitchDetectorTest.kt` | Testes automáticos do filtro de leitura e do TarsosDSP com um som sintético das 6 cordas. |

A dependência (`be.tarsos.dsp:core:2.5`, do repositório Maven `https://mvn.0110.be/releases`) e a permissão de microfone já estão configuradas no projeto. Use só o módulo `core`: o módulo `jvm`, citado no site do TarsosDSP, serve para computador e não funciona no Android.

## Diferença em relação ao teste original

A fonte de áudio agora é `VOICE_RECOGNITION` (sem redução de ruído e sem ganho automático), como decidido no `CLAUDE.md`, seção 4. O teste original usava `MIC`. **Refaça o roteiro abaixo** para confirmar os resultados com a fonte nova.

## Como rodar

**Testes automáticos** (sem celular): rodam sozinhos no CI a cada Pull Request. No Android Studio, clique com o botão direito em `NoteMapperTest` ou `TarsosPitchDetectorTest` e escolha **Run**.

**Teste com violão**: rode o app em um **celular real**. O microfone do emulador não é confiável para esse teste.

**Onde baixar o app de teste:** a cada mudança na `main`, depois que todos os testes passam, o GitHub publica uma versão de teste numerada (teste-1, teste-2...) na página [Releases](https://github.com/bardo-aplicativo/bardo-app/releases) do repositório. Cada versão traz o arquivo `.apk`, a lista do que mudou desde a anterior e as instruções de instalação. Anote na tabela abaixo o número da versão testada. Antes de instalar uma versão nova, desinstale a anterior: cada uma sai com uma assinatura diferente.

**Como chegar à tela de teste (versão teste-18 ou anterior):** o app abre no splash e nas boas-vindas (toque na tela para avançar). Na primeira vez, toque em **Criar conta** e preencha nome de usuário, e-mail e uma senha com 6 ou mais caracteres. Nas vezes seguintes, o app abre em "Bem vindo de volta": toque em **Entrar** e digite a senha. O login ainda é de mentira: não há servidor e as contas somem quando o app fecha.

## Roteiro de teste

Afine o violão antes com um afinador confiável (app de afinador ou afinador de clip). Esse afinador é a referência de comparação.

1. Com o app aberto e a escuta ligada, fique em silêncio: a tela deve mostrar "Aguardando som".
2. Toque cada corda solta, da 6ª para a 1ª. Anote a nota mostrada e os cents.
3. Desafine levemente uma corda e confira se a bolinha se move para o lado certo.
4. Repita com os três algoritmos (YIN, YIN rápido, McLeod).
5. Repita em um ambiente com barulho (conversa, ventilador) e com o celular a distâncias diferentes.
6. Se possível, teste em dois ou três celulares diferentes, incluindo um modelo mais simples.

Tabela para anotar:

| Corda | Esperado | Nota exibida | Cents | Estável? | Algoritmo | Celular | Ambiente | Versão |
|---|---|---|---|---|---|---|---|---|
| 6ª | E2 (82,41 Hz) | | | | | | | |
| 5ª | A2 (110,00 Hz) | | | | | | | |
| 4ª | D3 (146,83 Hz) | | | | | | | |
| 3ª | G3 (196,00 Hz) | | | | | | | |
| 2ª | B3 (246,94 Hz) | | | | | | | |
| 1ª | E4 (329,63 Hz) | | | | | | | |

## Como interpretar

O teste é bem-sucedido se todas as cordas forem reconhecidas com a nota certa, a diferença para o afinador de referência ficar em poucos cents, a leitura não "pular" de nota enquanto a corda soa e a resposta parecer imediata ao tocar.

No painel de diagnóstico, **Tempo de análise** precisa ficar bem abaixo de 23 ms (é o intervalo entre duas análises); se passar disso, o app começa a atrasar. **Análises por segundo** deve ficar perto de 43.

Problemas comuns e o que indicam: a 6ª corda aparecendo como E3 (uma oitava acima) é o erro de oitava esperado no microfone do celular; o `StringChecker` já aceita esse caso na 6ª corda (`CLAUDE.md`, seção 4). Notas aleatórias no silêncio pedem aumentar a confiança mínima; nada detectado com a corda soando pode ser volume baixo (veja o RMS) ou confiança mínima alta demais.

Os valores de confiança mínima (0,85) e de silêncio (RMS 0,01) em `TarsosPitchDetector` são **provisórios**: troque pelos medidos neste roteiro, com aprovação (zona protegida).

## Limites deste teste

Este teste verifica **uma nota por vez**. Acordes (várias cordas soando juntas) são um problema diferente, fora da v1 (`CLAUDE.md`, seção 3).

A escuta continua enquanto a tela estiver aberta. Para parar, toque em "Parar escuta".

## Pedindo ajustes ao Claude

Ao reportar um problema, envie: o celular usado, o algoritmo selecionado, o que era esperado, o que apareceu e, se o app fechar sozinho, a mensagem de erro do Logcat (aba **Logcat** no Android Studio).
