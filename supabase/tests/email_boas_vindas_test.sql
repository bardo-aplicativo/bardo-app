-- TEST ONLY. Checks the e-mail that goes out at sign-up, with the fake pg_net and Vault from
-- auth_stub.sql: nothing is really sent. Run with run_tests.sh.
-- Since 2026-12-04 (migration 20261204120000) the sign-up e-mail carries the confirmation code; the
-- "Sua conta no Bardo foi criada" e-mail goes out when the code is confirmed (confirmacao_email_test.sql).
\set ON_ERROR_STOP 1

-- Before the team adds the Brevo secrets: accounts are created and no e-mail is queued.
delete from net.sent;
insert into auth.users (id, email, raw_user_meta_data)
  values ('88888888-8888-8888-8888-888888888888', 'sem.email@bardo.app', '{"username": "sem_email"}');
do $$ begin
  assert exists (select 1 from public.profiles where id = '88888888-8888-8888-8888-888888888888'), 'account created without the secrets';
  assert (select count(*) from net.sent) = 0, 'no e-mail without the secrets';
end $$;

-- With the secrets: one e-mail to the new account, with its name and its code, from the verified sender.
insert into vault.decrypted_secrets values ('brevo_api_key', 'chave-de-teste'), ('welcome_sender_email', 'remetente@teste.app');
insert into auth.users (id, email, raw_user_meta_data)
  values ('99999999-9999-9999-9999-999999999999', 'nova.aluna@bardo.app', '{"username": "nova_aluna"}');
do $$
declare
  call net.sent;
begin
  assert (select count(*) from net.sent) = 1, 'one e-mail queued';
  select * into call from net.sent;
  assert call.url = 'https://api.brevo.com/v3/smtp/email', 'sent to Brevo';
  assert call.headers ->> 'api-key' = 'chave-de-teste', 'with the key from the Vault';
  assert call.body #>> '{to,0,email}' = 'nova.aluna@bardo.app', 'to the new account';
  assert call.body #>> '{sender,email}' = 'remetente@teste.app', 'from the verified sender';
  assert call.body ->> 'subject' ~ '^Seu código do Bardo: [0-9]{6}$', 'subject with the 6-digit code';
  assert position('Olá, nova_aluna!' in call.body ->> 'htmlContent') > 0, 'greets by user name';
end $$;

-- If queuing the e-mail fails, the account is still created.
alter function net.http_post(text, jsonb, jsonb, jsonb, int) rename to http_post_ok;
create function net.http_post(url text, body jsonb default '{}', params jsonb default '{}',
                              headers jsonb default '{}', timeout_milliseconds int default 2000)
  returns bigint language plpgsql as $$ begin raise exception 'Brevo fora do ar'; end $$;
insert into auth.users (id, email, raw_user_meta_data)
  values ('aaaaaaaa-1111-1111-1111-111111111111', 'falha@bardo.app', '{"username": "falha_no_email"}');
do $$ begin
  assert exists (select 1 from public.profiles where id = 'aaaaaaaa-1111-1111-1111-111111111111'), 'account created even when the e-mail fails';
end $$;
drop function net.http_post(text, jsonb, jsonb, jsonb, int);
alter function net.http_post_ok(text, jsonb, jsonb, jsonb, int) rename to http_post;

do $$ begin
  assert not has_function_privilege('anon', 'public.brevo_send(text, text, text, text, text)', 'execute'), 'visitors cannot send e-mails';
  assert not exists (select 1 from pg_proc where proname = 'send_welcome_email'), 'old welcome trigger function removed';
end $$;
delete from vault.decrypted_secrets;
\echo 'email_boas_vindas_test.sql: OK'
