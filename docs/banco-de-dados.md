# Banco de dados (Supabase)

O Bardo guarda as contas e o progresso dos alunos no **Supabase**: um banco PostgreSQL online,
com login de e-mail e senha incluído.

## O projeto

| Item | Valor |
|---|---|
| Projeto | `bardo-app`, região São Paulo, plano gratuito |
| URL | `https://xxbqftyhyehxlmsznakf.supabase.co` |
| Chave pública (publishable) | nos *secrets* do GitHub como `SUPABASE_PUBLISHABLE_KEY` |
| Configuração de segurança | Data API ligada · tabelas novas **não** expostas automaticamente · RLS automática ligada |

**Chaves:**
- A chave pública pode ir dentro do app: ela só funciona porque cada tabela tem uma trava (RLS) que deixa cada aluno ver só os próprios dados.
- A chave secreta (`secret` / `service_role`) **nunca** sai do painel do Supabase. Ela não vai para o app, para o GitHub nem para o chat.
- A senha do banco também fica fora do repositório.

**Plano gratuito:** o projeto é pausado depois de 1 semana sem uso. Para reativar, entre no painel do Supabase, abra o projeto e clique em **Resume project**. Os dados não se perdem.

## As tabelas

| Tabela | Uma linha por… | Para quê |
|---|---|---|
| `profiles` | conta | O nome de usuário escolhido em "Criando a sua conta". É criada sozinha quando a conta é criada. |
| `chord_attempts` | tentativa de acorde | Uma passada completa pelas cordas, até o resumo. Guarda se acertou ou errou: é a observação que o BKT recebe (CLAUDE.md, seção 5). "Refazer só as erradas" e a prática livre **não** viram linha aqui. |
| `string_results` | corda de uma tentativa | Como foi cada corda: certa ou errada na primeira vez, tipo de erro, frequência ouvida e esperada, se repetiu ou pulou. Serve para as dicas da Tutoria e para ajustar o BKT com dados reais. |
| `chord_mastery` | aluno + acorde | O número P(L) do BKT, para o progresso acompanhar a conta em outro celular. A fórmula e os parâmetros continuam só no app. |

Cada aluno lê e grava **só as próprias linhas**. Quem não entrou na conta não lê nada.

## Como criar ou atualizar as tabelas

Os comandos ficam em `supabase/migrations/`, um arquivo por mudança, em ordem de data.
Para aplicar um arquivo novo:

1. Abra o projeto no painel do Supabase.
2. No menu da esquerda, clique em **SQL Editor** e depois em **New query**.
3. Copie todo o conteúdo do arquivo, cole no editor e clique em **Run**.
4. Deve aparecer "Success. No rows returned". As tabelas aparecem em **Table Editor**.

Rode cada arquivo **uma vez só**. Rodar de novo dá erro de "já existe", sem estragar nada.

## Teste das travas de segurança

`supabase/tests/run_tests.sh` cria um PostgreSQL temporário no computador e roda os arquivos de
`migrations/` nele. Depois confere que:
- cada aluno vê só os próprios dados;
- ninguém grava em nome de outro;
- quem não entrou na conta não lê nada.

O teste nunca toca no projeto de verdade. Ele precisa do PostgreSQL instalado e é rodado por quem programa.

## Próximos passos

1. **Login de verdade:** trocar o `FakeAuthRepository` por um `SupabaseAuthRepository`. Precisa de aprovação das dependências novas (zona de Integração, CLAUDE.md seção 7).
2. **Progresso:** gravar tentativas e maestria no celular e sincronizar com estas tabelas. É a camada do Aluno, fica para depois.
