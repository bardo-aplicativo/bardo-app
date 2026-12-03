# Supabase: configurações do painel

Decisão registrada na seção 10 do `CLAUDE.md`. Este arquivo diz o que precisa estar ligado ou desligado
no painel do Supabase (supabase.com, projeto `bardo-app`) para o login do app funcionar.

Mexer nestas configurações é zona protegida (Integração): avise no canal antes.

## O que já funciona sem configurar nada

- Criar conta, entrar e sair, **desde que** o passo 1 abaixo esteja feito.

## 1. Confirmação do e-mail no cadastro: desligada até o passo 3 estar pronto

O app funciona dos dois jeitos (decidido em 2026-12-03):

- **Confirm email desligado:** a conta funciona assim que é criada, e o aluno vai direto para o login.
- **Confirm email ligado:** depois de "Criar conta", o app abre **"Confirme seu e-mail"** e pede o código
  de 6 números que o Supabase mandou. Com o código certo, o aluno vai para o login.

**Não ligue antes do passo 3.** Pelo serviço de e-mail padrão do Supabase, o código não chega para quem
não é da equipe, e o aluno ficaria preso no cadastro. Enquanto isso, deixe desligado:

1. No painel, abra **Authentication** (ícone de pessoas, na barra da esquerda).
2. Clique em **Sign In / Providers** e depois em **Email**.
3. Desligue **Confirm email**.
4. Clique em **Save**.

Para **ligar**, siga o passo 5, no fim deste arquivo.

## 2. Deixar o código com 6 números (obrigatório)

Projetos novos do Supabase podem vir com códigos de 8 números. O app espera 6
(`CredentialRules.RESET_CODE_LENGTH`).

1. Na mesma tela do passo 1 (**Authentication → Sign In / Providers → Email**), procure **Email OTP Length**.
2. Coloque **6**.
3. Clique em **Save**.

## 3. Fazer o código chegar por e-mail (pendente: decisão da equipe)

A tela "Redefinindo sua senha" já pede o código, mas **hoje o e-mail com o código não chega**, por dois
limites do serviço de e-mail padrão do Supabase:

- ele só envia para endereços da equipe do projeto no Supabase, e no máximo 2 e-mails por hora;
- no plano gratuito, o modelo do e-mail de "Reset Password" não pode ser editado sem um servidor de
  e-mail próprio (SMTP). O modelo padrão manda um **link**, e o app precisa do **código**.

Para resolver, a equipe precisa de um serviço de envio de e-mail (por exemplo Brevo ou Resend) ligado
ao Supabase em **Authentication → Emails → SMTP Settings**. Esses serviços costumam pedir um domínio
próprio (algo como `bardo.app.br`) verificado. Isso tem custo e precisa ser decidido pela equipe.

Depois do SMTP ligado:

1. Abra **Authentication → Emails → Templates → Reset Password**.
2. Troque o texto do e-mail para mostrar o código, usando `{{ .Token }}`. Por exemplo:
   `<h2>Redefinir senha do Bardo</h2><p>Seu código é: <strong>{{ .Token }}</strong></p><p>Se você não pediu, ignore este e-mail.</p>`
3. Salve e teste pelo app: "Esqueceu a senha?" → e-mail → "Digitar o código".

Até lá, a redefinição de senha mostra "Código errado ou vencido" ou "Não deu para falar com o servidor".

## 4. E-mail de boas-vindas (Brevo)

Quando alguém cria uma conta, o próprio banco pede à **Brevo** (brevo.com) para mandar o e-mail
"Sua conta no Bardo foi criada". A Brevo é gratuita até 300 e-mails por dia e não exige domínio
próprio: basta confirmar o endereço que vai aparecer como remetente. A parte do banco já está pronta
(migração `20261201010000_email_de_boas_vindas.sql`). Falta a equipe fazer, uma vez só:

1. Crie uma conta gratuita em **brevo.com**. Pode usar a conta Google do projeto.
2. Em **Senders, domains, IPs → Senders**, clique em **Add a sender**. Nome: `Bardo`. E-mail: o
   endereço que vai mandar os e-mails (por exemplo, o Gmail do projeto). A Brevo manda um link para
   esse endereço: clique nele para confirmar.
3. Em **SMTP & API → API keys**, clique em **Generate a new API key**, dê o nome `bardo-supabase` e
   copie a chave. Ela só aparece uma vez. **Não cole essa chave no GitHub, no app nem em conversas.**
4. No painel do Supabase, abra **Vault** (fica em **Integrations**; ou digite "Vault" na busca do
   painel) e clique em **Add new secret** duas vezes:
   - nome `brevo_api_key`, valor: a chave do passo 3;
   - nome `welcome_sender_email`, valor: o e-mail confirmado no passo 2.
5. Teste criando uma conta no app. O e-mail chega em até um minuto; confira também o spam.

Enquanto os dois segredos não existirem, nenhum e-mail é enviado e o cadastro funciona normalmente.
Se a Brevo pedir para ativar o envio de e-mails transacionais da conta nova, siga o pedido dela.

**Se o e-mail não chegar:** a resposta da Brevo fica guardada por 6 horas no banco. No SQL Editor:
`select status_code, content, error_msg from net._http_response order by created desc limit 5;`

**Bônus:** a mesma conta da Brevo pode virar o servidor de e-mail do login (passo 3), o que faz chegar
o e-mail de redefinir senha. Isso é outra mudança e ainda não foi feita.

## 5. Ligar a confirmação do e-mail no cadastro (depois do passo 3)

Faça **nesta ordem**. Se ligar a confirmação antes de o e-mail chegar, ninguém consegue criar conta.

1. **Servidor de e-mail (SMTP) com a Brevo.** Com a conta da Brevo do passo 4:
   1. Na Brevo, abra **SMTP & API → SMTP** e anote o **servidor** (normalmente `smtp-relay.brevo.com`),
      a **porta** (`587`), o **login** e a **chave SMTP** (gere uma nova, se precisar). A chave SMTP é
      secreta: não cole no chat, no GitHub nem no app.
   2. No Supabase, abra **Authentication → Emails → SMTP Settings** e ligue **Enable Custom SMTP**.
   3. Preencha com os dados da Brevo. Em **Sender email**, use o e-mail de remetente verificado na Brevo
      (o mesmo do passo 4); em **Sender name**, `Bardo`.
   4. Clique em **Save**.
2. **Modelo do e-mail com o código.** Em **Authentication → Emails → Templates → Confirm signup**, troque
   o texto para mostrar o código com `{{ .Token }}`. Por exemplo:
   `<h2>Confirme seu e-mail no Bardo</h2><p>Seu código é: <strong>{{ .Token }}</strong></p><p>Digite esse código no app para terminar o cadastro.</p>`
   Salve. Aproveite e faça o mesmo em **Reset Password** (passo 3).
3. **Teste com um e-mail seu** antes de ligar para todo mundo: com a confirmação ainda desligada, peça
   "Esqueci a senha" no app e veja se o código chega. Se chegar, o SMTP está certo.
4. **Ligue a confirmação:** **Authentication → Sign In / Providers → Email**, ligue **Confirm email** e
   clique em **Save**. Confira que **Email OTP Length** continua **6** (passo 2).
5. **Teste no app:** crie uma conta nova, digite o código que chegar e entre pelo login.

**Para desligar de novo** (se algo der errado): desligue **Confirm email**. O app volta sozinho ao
cadastro sem código, sem precisar de versão nova.

## Chaves

- **Publishable key** (`sb_publishable_…`): já está em `app/build.gradle.kts`. É pública por definição.
- **Secret key** (`sb_secret_…`): nunca copie para o código, o GitHub ou uma conversa.

## Fontes

- Limites do e-mail padrão: https://supabase.com/docs/guides/auth/auth-smtp
- Modelos de e-mail e `{{ .Token }}`: https://supabase.com/docs/guides/auth/auth-email-templates
- Códigos de erro usados em `SupabaseErrors`: https://supabase.com/docs/guides/auth/debugging/error-codes
