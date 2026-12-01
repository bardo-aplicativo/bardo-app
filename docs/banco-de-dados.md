# Banco de dados (Supabase)

O Bardo guarda as contas e o progresso dos alunos no **Supabase**: um banco PostgreSQL online,
com login de e-mail e senha incluído.

## O projeto

| Item | Valor |
|---|---|
| Projeto | `bardo-app`, região us-west-2 (Oregon, EUA), plano gratuito |
| URL | `https://xxbqftyhyehxlmsznakf.supabase.co` |
| Chave pública (publishable) | escrita em `app/build.gradle.kts` (campo `SUPABASE_PUBLISHABLE_KEY`) |
| Configuração de segurança | Data API ligada · tabelas novas **não** expostas automaticamente · RLS automática ligada |

**Chaves:**
- A chave pública vai dentro do app, e qualquer pessoa pode tirá-la do APK. Por isso ela fica no código, e não nos *secrets* do GitHub: ela só é segura porque cada tabela tem uma trava (RLS) que deixa cada aluno ver só os próprios dados. Toda tabela nova precisa da mesma trava.
- A chave secreta (`secret` / `service_role`) **nunca** sai do painel do Supabase. Ela não vai para o app, para o GitHub nem para o chat.
- A senha do banco também fica fora do repositório.

**Plano gratuito:** o projeto é pausado depois de 1 semana sem uso. Para reativar, entre no painel do Supabase, abra o projeto e clique em **Resume project**. Os dados não se perdem.

## As tabelas

| Tabela | Uma linha por… | Para quê |
|---|---|---|
| `profiles` | conta | O nome de usuário escolhido em "Criando a sua conta". É criada sozinha quando a conta é criada. Cada nome pertence a **uma conta só**, sem diferença entre maiúsculas e minúsculas ("Bardo" e "bardo" são o mesmo nome). |
| `chord_attempts` | tentativa de acorde | Uma passada completa pelas cordas, até o resumo. Guarda se acertou ou errou: é a observação que o BKT recebe (CLAUDE.md, seção 5). "Refazer só as erradas" e a prática livre **não** viram linha aqui. |
| `string_results` | corda de uma tentativa | Como foi cada corda: certa ou errada na primeira vez, tipo de erro, frequência ouvida e esperada, se repetiu ou pulou. Serve para as dicas da Tutoria e para ajustar o BKT com dados reais. |
| `chord_mastery` | aluno + acorde | O número P(L) do BKT, para o progresso acompanhar a conta em outro celular. A fórmula e os parâmetros continuam só no app. |

Cada aluno lê e grava **só as próprias linhas**. Quem não entrou na conta não lê nada.

E-mail e senha **não** ficam nessas tabelas: ficam na tabela de contas do próprio Supabase
(`auth.users`), que guarda a senha embaralhada, sem como voltar ao texto original.

### E-mail de boas-vindas

Quando a linha de `profiles` é criada, o banco pede à Brevo o e-mail "Sua conta no Bardo foi criada"
(migração `20261201010000`). O pedido sai depois que o cadastro é salvo e nunca impede a conta de ser
criada. Configuração: `docs/supabase-configuracao.md`, seção 4.

### "Esse nome de usuário já está em uso"

- Antes de criar a conta, o app pergunta ao banco se o nome está livre, pela função
  `username_available`. Ela só responde sim ou não; não mostra o perfil de ninguém.
- Se duas pessoas pedirem o mesmo nome ao mesmo tempo, a regra do banco deixa só a primeira criar a
  conta. A segunda vê a mesma mensagem.
- Contas de teste antigas com nomes repetidos ganharam um final com 4 letras ou números
  (por exemplo, `repetido_5a3c`). Quem tinha o nome primeiro ficou com ele.

## Como criar ou atualizar as tabelas

Os comandos ficam em `supabase/migrations/`, um arquivo por mudança, em ordem de data.
Para aplicar um arquivo novo:

1. Abra o projeto no painel do Supabase.
2. No menu da esquerda, clique em **SQL Editor** e depois em **New query**.
3. Copie todo o conteúdo do arquivo, cole no editor e clique em **Run**.
4. Deve aparecer "Success. No rows returned". As tabelas aparecem em **Table Editor**.

Rode cada arquivo **uma vez só**. Rodar de novo dá erro de "já existe", sem estragar nada
(o de 2026-11-30 pode rodar de novo sem erro).

5. Depois de aplicar, rode também `supabase/painel/registrar_migracoes.sql`, do mesmo jeito. Ele
   anota no banco quais arquivos já foram aplicados.

**Por que o passo 5:** o Supabase está ligado ao GitHub e, a cada mudança na `main`, tenta aplicar os
arquivos de `migrations/` que ele não conhece. Como as primeiras tabelas foram criadas à mão, ele não
sabia delas e tentava criá-las de novo: era a falha "Supabase Preview" na `main`. Com o registro, ele
só aplica arquivos novos.

## Teste das travas de segurança

`supabase/tests/run_tests.sh` cria um PostgreSQL temporário no computador e roda os arquivos de
`migrations/` nele. Depois confere que:
- dois alunos não ficam com o mesmo nome de usuário, e contas antigas com nome repetido são ajustadas;
- o e-mail de boas-vindas só sai quando a chave da Brevo está guardada, vai para a conta nova e, se falhar, não impede o cadastro (sem enviar nada de verdade);
- o registro das migrações funciona, mesmo rodado duas vezes;
- cada aluno vê só os próprios dados;
- ninguém grava em nome de outro;
- quem não entrou na conta não lê nada.

O teste nunca toca no projeto de verdade. Ele precisa do PostgreSQL instalado e é rodado por quem programa.

## Como o app grava o progresso

1. O aluno termina uma tentativa. O app atualiza o P(L) do acorde e guarda a tentativa **no celular**,
   num arquivo da conta (`FileLearnerStore`). A faixa aparece na hora, mesmo sem internet.
2. Em seguida, o app tenta enviar ao Supabase todas as tentativas que estão esperando, da mais antiga
   para a mais nova (`app.bardo.learner.sync`). Cada tentativa vira uma linha em `chord_attempts`, uma
   linha por corda em `string_results` e atualiza a linha do acorde em `chord_mastery`.
3. Sem internet, a tentativa continua no celular e vai na próxima vez, mesmo depois de fechar o app.
4. Se a internet cair no meio do envio, o app manda de novo. A migração `20261118120000` garante que
   isso não duplica linhas.
5. As tentativas só vão para a conta que as fez. Se outra pessoa entrar no mesmo celular, cada uma tem
   o seu arquivo.

O cálculo do BKT continua só no app. O banco só guarda o resultado.

## Próximos passos

1. **Tela de exercício:** é ela que monta a tentativa e mostra a faixa. Ao abrir, deve chamar
   `sendPending()` para enviar o que ficou de uma sessão sem internet.
2. **Progresso em outro celular:** baixar `chord_mastery` quando a conta entra num celular novo.
