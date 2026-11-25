# Camada de Tutoria (`app.bardo.tutoring`)

Aqui ficam as decisões pedagógicas: qual exercício vem depois, quando dar dica, quando revisar.
A Tutoria lê as faixas de maestria (`app.bardo.learner.bkt.MasteryBands`) e o catálogo de acordes
(`app.bardo.domain.ChordCatalog`) e decide. Ela não calcula probabilidades nem desenha telas.

`⏳ PENDENTE`: o comportamento da Tutoria em cada faixa (CLAUDE.md, seção 5). Enquanto não for
decidido, não escreva regras pedagógicas aqui.

Sugestão já registrada em `docs/bkt-faixas-e-parametros.md`: o Tom só muda de estado depois de
duas tentativas seguidas na faixa nova.

## O que já existe

- `GetChordMasteryUseCase`: entrega à tela a faixa de um acorde (`MasteryLevel`), lida do modelo do
  aluno da conta que entrou. Só repassa a faixa; não decide nada. A tela usa `MasteryLevel`, nunca o
  tipo do Aluno nem o número P(L).
- `practice/ChordPracticeController`: a prática da aula 3 (CLAUDE.md, seção 11, passo 4). Conduz o
  Mi menor corda por corda, da 6ª para a 1ª, guarda o resultado de cada corda (com repetir e pular) e,
  no fim, entrega a tentativa ao modelo do aluno. A tela só mostra `ChordPracticeState`.
