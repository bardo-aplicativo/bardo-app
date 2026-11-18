# Supabase: configurações do painel

Decisão registrada na seção 10 do `CLAUDE.md`. Este arquivo diz o que precisa estar ligado ou desligado
no painel do Supabase (supabase.com, projeto `bardo-app`) para o login do app funcionar.

Mexer nestas configurações é zona protegida (Integração): avise no canal antes.

## O que já funciona sem configurar nada

- Criar conta, entrar e sair, **desde que** o passo 1 abaixo esteja feito.

## 1. Desligar a confirmação de e-mail no cadastro (obrigatório)

Sem isso, toda conta nova fica esperando um e-mail de confirmação que, pelo serviço de e-mail padrão do
Supabase, não chega para quem não é da equipe (ver passo 3). O aluno não conseguiria entrar.

1. No painel, abra **Authentication** (ícone de pessoas, na barra da esquerda).
2. Clique em **Sign In / Providers** e depois em **Email**.
3. Desligue **Confirm email**.
4. Clique em **Save**.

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

## Chaves

- **Publishable key** (`sb_publishable_…`): já está em `app/build.gradle.kts`. É pública por definição.
- **Secret key** (`sb_secret_…`): nunca copie para o código, o GitHub ou uma conversa.

## Fontes

- Limites do e-mail padrão: https://supabase.com/docs/guides/auth/auth-smtp
- Modelos de e-mail e `{{ .Token }}`: https://supabase.com/docs/guides/auth/auth-email-templates
- Códigos de erro usados em `SupabaseErrors`: https://supabase.com/docs/guides/auth/debugging/error-codes
