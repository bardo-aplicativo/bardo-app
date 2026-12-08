# Proposta: versão do Bardo para iPhone (iOS)

> **Situação: aprovada pela equipe em 2026-12-08. Fase 1 feita** (`CLAUDE.md`, seção 16).
> Escrita a partir da versão **teste-41** (aula 3 guiada).
> A equipe **não tem Mac**: a compilação para iPhone roda na CI, numa máquina macOS do GitHub (seção 6.1).

---

## 1. Resumo em uma frase

Dá para ter o Bardo no iPhone **reaproveitando a maior parte do código**, mas antes a equipe precisa
resolver três coisas que o código sozinho não resolve: **um Mac**, **uma conta de desenvolvedor da
Apple** e **a licença (GPL-3.0) diante das regras da App Store**.

## 2. Por que não é só "converter o APK"

O APK é o app já montado para Android. O iPhone não abre APK, e várias peças do Bardo só existem no Android:

| Peça | Hoje (Android) | No iPhone |
|---|---|---|
| Telas | Jetpack Compose | Não roda. Precisa do **Compose Multiplatform** (JetBrains, Apache 2.0), que usa quase o mesmo código. |
| Detecção de notas | TarsosDSP (Java), em `domain.audio` | **Não roda** (Java). Precisa de outra implementação do YIN. |
| Microfone | `AudioRecord`, `VOICE_RECOGNITION` | `AVAudioEngine`, da Apple. |
| Vídeos do YouTube | WebView do Android | `WKWebView`, da Apple. |
| Aulas deitadas | `LockToLandscape` (Activity) | Orientação pedida do jeito do iOS. |
| Lembrete na agenda | Abre o Google Agenda por Intent | Outro caminho (ex.: abrir um evento no app Calendário). |
| Guardar no celular | `SharedPreferences` e arquivos do Android | `NSUserDefaults` e arquivos do iOS. |
| Textos | `strings.xml` | Recursos do Compose Multiplatform (os mesmos textos, outro formato de arquivo). |
| Contas e progresso (Supabase) | supabase-kt + Ktor OkHttp | **O mesmo supabase-kt** (já é multiplataforma) + Ktor para iOS (Darwin). |

## 3. O que já ajuda

Medido na teste-41:

| Pacote | Arquivos | Linhas | Depende do Android? |
|---|---|---|---|
| `domain` | 21 | ~800 | Só `domain.audio` (o TarsosDSP). O resto é Kotlin puro. |
| `tutoring` | 35 | ~1.400 | Pouco: alguns *UseCases* recebem coisas do Android para montar as peças. |
| `learner` | 32 | ~1.100 | Só onde grava no celular e onde monta a sincronização. |
| `account` | 16 | ~650 | Só onde guarda a última conta (`SharedPreferences`). |
| `ui` | 110 | ~9.700 | Sim (Compose), mas a maior parte vira Compose Multiplatform sem reescrever. |

A arquitetura em quatro camadas (seção 2 do `CLAUDE.md`) ajuda muito: o conhecimento de violão, a
pedagogia e o BKT já estão separados das telas e do áudio, e **podem ser usados pelos dois sistemas sem
mudar uma linha da lógica**.

## 4. Caminho proposto: Kotlin Multiplatform

Um único repositório e um único código para a lógica. O Android continua igual para o aluno.

```
bardo-app/
├── shared/                 # novo: o que serve aos dois sistemas
│   ├── commonMain/         # domínio, tutoria, aluno (BKT), contas, telas (Compose Multiplatform)
│   ├── androidMain/        # TarsosDSP, microfone, WebView, agenda, arquivos do Android
│   └── iosMain/            # YIN para iOS, AVAudioEngine, WKWebView, agenda, arquivos do iOS
├── app/                    # o app Android de hoje, agora usando shared/
└── iosApp/                 # novo: o projeto Xcode do iPhone
```

### Alternativa descartada: escrever um app iOS separado em Swift

Seria escrever tudo duas vezes: BKT, tutoria, aulas, telas. Duas versões do BKT acabam dando
resultados diferentes, e o BKT é zona protegida (seção 7). Mais trabalho e mais risco.

## 5. Fases

Cada fase é um PR próprio, revisável, e **o app Android continua funcionando igual depois de cada uma**.

| Fase | O que muda | Zona protegida? | Precisa de Mac? |
|---|---|---|---|
| 0. Decisões | As decisões da seção 6. | — | Não |
| 1. Módulo `shared` (**feita em 2026-12-08**) | Criar o módulo e **mover**, sem mudar, domínio (sem o áudio), tutoria, aluno e contas. Os testes de hoje continuam passando. O que usa Java ficou no app (lista no `CLAUDE.md`, seção 16). | **Sim**: `build.gradle`, dependências, BKT (só muda de lugar), contas. | Não |
| 1b. O resto da lógica (**`@Synchronized` feito em 2026-12-08**) | Levar ao `shared` o que ficou no app por usar Java. Feito: as classes com `@Synchronized` e `PartsProgress`, com testes no simulador do iPhone (`CLAUDE.md`, seção 16). Falta: `java.time` e Supabase (pedem bibliotecas multiplataforma) e arquivos e `Context` (cada sistema terá a sua versão). | **Sim** | Não |
| 2. Áudio no iPhone | `PitchDetector` em `commonMain`; TarsosDSP continua no Android; no iOS, YIN em Kotlin com `AVAudioEngine`. **Validar com gravações reais e com violão real**, como foi feito com o TarsosDSP (`docs/teste-tarsos.md`). | **Sim**: `domain.audio`. | Para testar no iPhone, sim. |
| 3. Telas em Compose Multiplatform | Passar as telas para `commonMain`; trocar as partes só do Android (vídeo, orientação, agenda, arquivos, permissões) por versões dos dois sistemas. | Em parte (`AndroidManifest.xml` só se precisar). | Para ver no iPhone, sim. |
| 4. App iOS | Projeto Xcode, ícone do Tom, permissão do microfone (texto explicando o uso), assinatura, TestFlight. CI com uma máquina macOS do GitHub. | **Sim**: CI. | **Sim** |

Regras que continuam valendo no iOS:
- Nada de Firebase nem bibliotecas do Google Play Services (seção 10). Login só pelo Supabase.
- Nada fora de `domain.audio` conhece a biblioteca de áudio de cada sistema.
- Os valores do BKT continuam só em `BktParams`.

## 6. O que a equipe precisa decidir (fase 0)

### 6.1 Um Mac

O iPhone só recebe apps compilados no **Xcode**, que só roda em **macOS**. Opções:
- Um Mac da equipe ou da faculdade, ligado a uma sessão do Claude Code pelo **Remote Control** (app do
  Claude no Mac → Configurações → Claude Code → Remote Control), para eu compilar e testar por lá.
- A CI do GitHub com máquinas macOS (gasta mais minutos do plano do GitHub do que as máquinas Linux),
  que gera o app mas não testa no iPhone de verdade.

**Escolhido em 2026-12-08: a CI do GitHub**, porque a equipe não tem Mac (`.github/workflows/ios.yml`).
Sem Mac, a CI compila e pode testar no simulador do iPhone, mas **instalar num iPhone de verdade**
continua precisando de um Apple ID para assinar o app (6.2) e de um programa que instale apps
assinados pelo Windows. Esse caminho ainda precisa ser escolhido e testado pela equipe.

### 6.2 Conta de desenvolvedor da Apple

- **Sem conta paga:** dá para instalar no **próprio iPhone**, pelo Xcode, com um Apple ID comum. O app
  para de abrir depois de **7 dias** e precisa ser instalado de novo. Bom para a banca e para testes da equipe.
- **Com conta paga (Apple Developer Program, cerca de US$ 99 por ano):** TestFlight (até 10.000
  testadores, por convite) e App Store. A Apple tem isenção da taxa para algumas instituições de ensino
  e organizações sem fins lucrativos: vale perguntar à faculdade.

### 6.3 Licença: GPL-3.0 e App Store

O Bardo é GPL-3.0 (seção 4). Os termos da App Store impõem restrições ao uso do app que a GPL proíbe
acrescentar, e por isso apps GPL já foram retirados da App Store. **Isso é uma questão jurídica, não
técnica: levem ao professor ou à assessoria da faculdade antes de publicar.** Caminhos conhecidos:
- **Não publicar na App Store:** instalar só pelo Xcode (6.2, sem conta paga). Não há conflito.
- **Exceção na licença:** quem escreveu o código do Bardo concorda em acrescentar uma permissão extra
  para lojas de aplicativos. Isso só funciona se o app de iPhone **não usar o TarsosDSP**, que é GPL de
  outro autor. A fase 2 já prevê isso (YIN próprio no iOS).

### 6.4 Prazo

A fatia de novembro é só Android. Esta proposta sugere **começar depois da entrega da fatia**, para não
arriscar o que já funciona.

## 7. O que não muda

- O app Android, as aulas, o BKT, o Supabase e os dados dos alunos.
- O banco: as mesmas tabelas servem aos dois sistemas. Um aluno pode entrar no Android e no iPhone com
  a mesma conta.

## 8. Quando aprovar

1. Atualizar o `CLAUDE.md` (seções 1, 4 e 7) no mesmo PR da fase 1.
2. Registrar aqui a escolha de cada item da seção 6.
3. Seguir as fases na ordem, cada uma com aviso no canal da equipe (zonas protegidas, seção 7).
