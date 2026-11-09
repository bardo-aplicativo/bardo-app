# Bardo — Faixas de maestria e parâmetros do BKT

Decidido em 6 de novembro de 2026. Registrado na seção 5 do CLAUDE.md.

Para Identidade (estados do Tom) e Pesquisa de UX (falas do Tom). Cada acorde tem um número de 0 a 1, a probabilidade de o aluno já dominar aquele acorde. A tabela abaixo define onde ficam as fronteiras e como o número se move. **São valores de partida defensáveis, não valores certos:** serão ajustados quando houver dados de uso.

| Faixa | Intervalo de P(L) |
| --- | --- |
| Não domina | de 0 até 0,40 (sem incluir 0,40) |
| Está aprendendo | de 0,40 até 0,95[¹](#1-corbett-anderson-carver-e-brancolini-1994) (sem incluir 0,95) |
| Domina | a partir de 0,95 |

| Parâmetro | Valor |
| --- | --- |
| Conhecimento prévio (P-init) | 0,10 |
| Transição (P-transit) | 0,10 |
| Acerto por sorte (P-guess) | 0,25 |
| Erro por descuido (P-slip) | 0,10 |

Na prática: um aluno que começa do zero chega a **Domina depois de 4 acertos seguidos[⁴](#4-simulação-própria)**. Um erro logo depois de chegar lá o devolve a Está aprendendo (0,97 cai para 0,85[⁴](#4-simulação-própria)). A partir do 5º acerto seguido, um erro isolado já não o tira de Domina; dois erros seguidos, sim.

## O que conta como uma tentativa

O BKT só entende "acertou" ou "errou", mas o exercício confere corda por corda. Por isso, a regra é:

- **Uma tentativa** é uma passada completa pelas cordas do acorde, do início até a tela de resumo.
- **Acerto:** todas as cordas que devem soar saíram certas na primeira vez, sem usar "repetir esta corda" nem "pular".
- **Erro:** qualquer outra coisa (uma corda errada, uma repetição ou um pulo já basta).
- "Refazer só as erradas" e a prática livre **não contam** como tentativa nova. São treino, não evidência.

O resultado de cada corda continua guardado no histórico, para a Tutoria decidir dicas e para ajustar os parâmetros depois.

## Os quatro parâmetros

Os mesmos valores valem para todos os acordes na v1. Diferenciar por acorde só faz sentido quando houver dados.

| Parâmetro | Valor | Por quê |
| --- | --- | --- |
| Conhecimento prévio (P-init) | 0,10 | O público é iniciante. Supomos que 1 em cada 10 alunos já chega sabendo o acorde, o suficiente para quem sabe chegar a Domina rápido sem dar Domina de graça para ninguém. |
| Transição (P-transit) | 0,10 | Acorde é habilidade motora: os dedos aprendem com repetição, não com uma explicação. Com 0,10, são precisos 4 acertos seguidos para chegar a Domina, o que parece um ritmo honesto para um acorde novo. |
| Acerto por sorte (P-guess) | 0,25 | Está acima do comum porque o diagrama fica na tela: o aluno pode acertar copiando com cuidado, sem ter o acorde "na mão". Somam-se a isso os falsos acertos do microfone e a tolerância de oitava na 6ª corda. |
| Erro por descuido (P-slip) | 0,10 | Uma única corda ruim derruba a tentativa inteira, e o microfone às vezes lê como abafada uma corda que soou bem. Por isso não fica perto de zero. |

Os dois valores respeitam a trava de sanidade do CLAUDE.md: P-guess e P-slip ficam abaixo de 0,5.

## As três faixas

| Faixa | Intervalo | Por quê |
| --- | --- | --- |
| Não domina | 0 a 0,40 | Um acerto isolado logo no começo leva o número a 0,36[⁴](#4-simulação-própria) e o aluno continua aqui. Com P-guess em 0,25, um acerto sozinho ainda pode ter sido sorte. |
| Está aprendendo | 0,40 a 0,95 | Dois acertos seguidos (0,70[⁴](#4-simulação-própria)) já trazem o aluno para cá. É a faixa em que ele passa a maior parte do tempo. |
| Domina | a partir de 0,95 | 0,95[²](#2-kelly-wang-thompson-e-heffernan-2015) é o corte clássico do BKT, usado desde os primeiros trabalhos de Corbett e Anderson. Um erro isolado depois de 5 acertos seguidos não tira o aluno daqui (0,99[⁴](#4-simulação-própria) cai para 0,96[⁴](#4-simulação-própria)). Mas um erro logo após o 4º acerto, quando ele acabou de chegar, o devolve a Está aprendendo (0,97 cai para 0,85[⁴](#4-simulação-própria)). |

**Um aviso para a Identidade:** um aluno que alterna acerto e erro fica oscilando entre Não domina e Está aprendendo a cada tentativa (0,36 → 0,16 → 0,47 → 0,19 → 0,52[⁴](#4-simulação-própria)). Se o Tom mudar de estado toda vez, vai parecer instável. Sugestão para a Tutoria: o Tom só muda de estado depois de duas tentativas seguidas na faixa nova.

## Como o número se move na prática

![Probabilidade de dominar o acorde depois de cada tentativa, para três alunos simulados](img/bkt-trajetorias.png)

O aluno que erra as três primeiras e depois acerta também chega a Domina, só que mais tarde. Quem alterna acerto e erro nunca chega: o número fica oscilando abaixo de 0,55[⁴](#4-simulação-própria).

## Como vamos saber se erramos

No primeiro teste com colegas, o app grava todas as tentativas: acorde, acerto ou erro, resultado de cada corda e data. Cada sinal abaixo aponta qual valor mexer.

| O que observar | Se acontecer | Mexer em |
| --- | --- | --- |
| Quem chegou a Domina erra o acorde na primeira tentativa da sessão seguinte | Mais de 1 em cada 4 vezes | Subir o corte de Domina (0,98[³](#3-zhang-vanacore-baker-ch-mills-e-henkel-2025) já foi estudado como alternativa) ou baixar P-transit |
| Alunos que acertam quase sempre ficam presos em Está aprendendo | Precisam de mais de 6 tentativas | Subir P-transit ou baixar P-guess |
| Taxa de acerto de quem está em Não domina | Bem acima de 25% | Subir P-guess: o diagrama na tela ajuda mais do que supusemos |
| Erros de quem já domina que, ouvindo a gravação, soaram certos | Frequentes | Corrigir a detecção antes de mexer em P-slip |
| Colegas que já tocam violão | Acham cansativo repetir 4 vezes um acorde que já sabem | Subir P-init ou criar um teste de nivelamento no início |

Quando houver algumas centenas de tentativas gravadas, os quatro valores podem ser estimados a partir dos dados, em vez de escolhidos à mão. A biblioteca pyBKT faz isso.

## Fontes

### 1. Corbett, Anderson, Carver e Brancolini (1994)

Corbett, A. T.; Anderson, J. R.; Carver, V. H.; Brancolini, S. A. (1994). [Individual Differences and Predictive Validity in Student Modeling](https://escholarship.org/content/qt5bs755pr/qt5bs755pr.pdf?t=sh6hsd). Proceedings of the Annual Meeting of the Cognitive Science Society, 16.

### 2. Kelly, Wang, Thompson e Heffernan (2015)

Kelly, K.; Wang, Y.; Thompson, T.; Heffernan, N. (2015). [Defining Mastery: Knowledge Tracing Versus N-Consecutive Correct Responses](https://www.educationaldatamining.org/EDM2015/proceedings/poster630-631.pdf). Proceedings of the 8th International Conference on Educational Data Mining.

### 3. Zhang, Vanacore, Baker, Ch, Mills e Henkel (2025)

Zhang, J.; Vanacore, K.; Baker, R. S.; Ch, N.; Mills, C.; Henkel, O. (2025). [How Much Mastery is Enough Mastery? The Relationship between Mastery in a Lesson and the Performance on the Subsequent Lesson](https://learninganalytics.upenn.edu/ryanbaker/edm25_short_bkt%20threshold_CR_final.pdf). Educational Data Mining 2025.

### 4. Simulação própria

Simulação própria com a fórmula de atualização do BKT (seção 5 do CLAUDE.md do Bardo) e os quatro valores desta página.
