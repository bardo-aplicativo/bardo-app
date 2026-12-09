# Bardo — Decisão: detecção corda por corda ou acorde inteiro (v1)

Decidido em 6 de novembro de 2026.

## Decisão

**A primeira versão do Bardo segue o caminho A: corda por corda.** O aluno monta o acorde, toca cada corda separadamente e o app confere uma por vez, dizendo exatamente onde está o erro. O acorde inteiro (caminho B) fica para uma versão seguinte, quando a base estiver estável.

Em uma frase para a Interface: **a unidade da tela é a corda, não o acorde.** Cada corda tem seu próprio estado, seu próprio feedback e sua própria vez.

## Por quê

| Critério | A — Corda por corda | B — Acorde inteiro |
| --- | --- | --- |
| Tecnologia | Usa a detecção monofônica que já foi validada | Exige detecção polifônica, ainda não resolvida |
| Risco para equipe leiga + Claude | Baixo: cada corda é um teste simples de "nota certa ou não" | Alto: depende de ajuste fino com áudio real (microfone de celular, ruído, violão desafinado) |
| Feedback ao aluno | Diz qual corda falhou e por quê | Só diz certo ou errado |
| Fidelidade ao gesto real | Menor: ninguém toca acorde assim na música | Total |

**1. Construímos sobre o que já funciona.** A detecção de uma nota por vez está validada. O caminho A só precisa chamá-la seis vezes, comparando cada resultado com a nota esperada daquela corda.

**2. O caminho B é onde o vibecoding costuma quebrar.** O Claude consegue escrever um detector de acordes, mas ele vai falhar de formas sutis no celular de cada aluno. Acertar isso exige medir, ajustar limiares e entender processamento de sinal, e a equipe não teria como diagnosticar sozinha por que ele erra.

**3. O feedback de A é o que ensina.** O iniciante erra numa corda específica: dedo na casa errada, dedo que não pressiona, dedo que encosta e abafa a corda vizinha. "Errado" sem dizer onde não ajuda a corrigir. Conferir corda por corda é também o exercício que professores de violão pedem a quem está começando.

**4. O design de A não é jogado fora depois.** A tela com seis cordas e um estado para cada uma serve também ao caminho B no futuro: muda só a forma de preencher os estados (todos de uma vez, em vez de um por um).

**O custo que aceitamos:** o aluno não pratica o gesto real de tocar o acorde. Compensamos com um passo final de prática livre, descrito abaixo.

## O que isso obriga a existir na tela

A tela de exercício precisa mostrar, ao mesmo tempo, o acorde inteiro e a corda da vez. Estes elementos são obrigatórios na v1:

1. **Afinador antes do exercício.** Se o violão estiver desafinado, toda corda dá "errada" e o aluno desiste. O afinador usa a mesma detecção, então sai quase de graça. A permissão de microfone é pedida aqui, com uma explicação do porquê.
2. **Diagrama do acorde.** Braço com as 6 cordas, casas, dedos numerados de 1 a 4, **X** para corda que não se toca e **O** para corda solta.
3. **Corda da vez em destaque**, no diagrama e em texto: "Toque a corda 5 (Lá)". A ordem vai da 6ª corda (a mais grossa) para a 1ª, pulando as marcadas com X.
4. **Estado de cada corda, sempre visível.** As seis cordas aparecem juntas, cada uma em um destes estados: Não tocar, Aguardando, Ouvindo, Certa, Errada. O diagrama abaixo mostra como uma corda passa de um estado a outro.
5. **Motivo do erro, por corda.** O código entrega o tipo do erro e a nota ouvida versus a esperada; a Interface escreve o texto final. Os tipos que a detecção atual consegue distinguir:
   - **Saiu a corda solta** quando devia estar presa: "o dedo 2 não está pressionando".
   - **Saiu outra nota**: "dedo na casa errada" ou "corda errada".
   - **Não saiu nota clara**: "corda abafada, algum dedo está encostando nela".
   - **Nota quase certa**: "som um pouco fora, confira a afinação ou a pressão do dedo".
6. **Sinal de que o app está ouvindo.** Ícone de microfone ativo e uma barra de volume que reage ao som. Sem isso, o aluno não sabe se o app falhou ou se ele tocou fraco. Inclui aviso de ambiente barulhento.
7. **Ações durante o exercício:** repetir esta corda, pular esta corda, recomeçar o acorde. Quando a corda dá certa, o app avança sozinho para a próxima após uma pausa curta.
8. **Resumo do acorde.** Ao final, as seis cordas com o resultado de cada uma ("4 de 5 certas") e um botão para refazer só as que erraram.
9. **Prática livre: "Agora toque o acorde inteiro".** Um último passo em que o aluno faz o gesto real. Ele **não é avaliado**, e a tela precisa dizer isso claramente, para o aluno não achar que um acorde errado foi aprovado.

![Estados de uma corda: Aguardando, Ouvindo, Certa, Errada e Próxima corda](img/estados-da-corda.png)

Cada corda começa em Aguardando; um erro mostra o motivo e volta para Aguardando quando o aluno escolhe repetir.

**Uma regra de comportamento que afeta o desenho:** a corda anterior continua soando enquanto o aluno toca a próxima. O app só entra em "Ouvindo" quando detecta um novo toque, e a tela deve orientar "toque uma corda por vez, com calma".

**Para quem programa:** cada acorde é descrito como uma lista de 6 cordas, cada uma com casa, dedo e nota esperada (ou "não tocar"). A tela inteira é desenhada a partir dessa lista.

### Telas que a equipe de Design de Interfaces deve desenhar

São 6 telas e 1 aviso sobreposto, na ordem em que o aluno passa por elas. Cada estado listado é uma variação da mesma tela, a ser desenhada à parte.

| # | Tela | O que mostra | Estados a desenhar |
| --- | --- | --- | --- |
| 1 | Permissão de microfone | Por que o app precisa ouvir o violão e o botão para permitir | Pedido inicial; permissão negada (como ativar nas configurações do celular) |
| 2 | Afinador | Corda a afinar, nota esperada e indicador de grave, agudo ou afinado | Corda grave demais; aguda demais; afinada; todas as cordas afinadas |
| 3 | Apresentação do acorde | Nome do acorde, diagrama com dedos, X e O, dica "toque uma corda por vez" e botão Começar | Único |
| 4 | Exercício corda por corda | Diagrama, as 6 cordas com seus estados, corda da vez em destaque, barra de volume e ações (repetir, pular, recomeçar) | Aguardando; Ouvindo; Certa; Errada, uma variação para cada motivo (corda solta, outra nota, abafada, quase certa) |
| 5 | Resumo do acorde | Resultado de cada corda, total de acertos e botões para refazer as erradas ou seguir | Todas certas; algumas erradas |
| 6 | Prática livre | Convite para tocar o acorde inteiro, com o aviso de que esta etapa não é avaliada, e botão Concluir. **Revisto em 2026-12-09:** virou o "Tocar junto" avaliado, com o tempo (CLAUDE.md, seções 3 e 11) | Único |
| — | Aviso de áudio (sobreposto às telas 2 e 4) | Mensagem curta quando o ambiente está barulhento ou o app não ouve nada | Ambiente barulhento; nenhum som detectado |

## Fora da v1, e quando voltar ao acorde inteiro

Ficam fora desta versão: avaliação do acorde tocado de uma vez, troca de acordes no tempo da música e avaliação de ritmo ou batida.

Reabrimos o caminho B quando três coisas forem verdade:

- [ ] O exercício corda por corda funciona de ponta a ponta em pelo menos dois celulares diferentes da equipe.
- [ ] Temos gravações reais de alunos tocando acordes certos e errados, para testar um detector antes de confiar nele.
- [ ] Sobra tempo no cronograma da disciplina depois da entrega principal.

Como sabemos qual acorde o aluno deveria tocar, o caminho B vira um problema de **conferência** ("isso soa como Dó maior?"), mais simples que reconhecer qualquer acorde. É o próximo passo natural, não um recomeço.
