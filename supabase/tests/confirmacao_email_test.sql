-- TEST ONLY. Checks the 6-digit confirmation code (migration 20261204120000) with the fake pg_net
-- and Vault from auth_stub.sql: nothing is really sent. Run with run_tests.sh.
\set ON_ERROR_STOP 1
insert into vault.decrypted_secrets values ('brevo_api_key', 'chave-de-teste'), ('welcome_sender_email', 'remetente@teste.app');

-- The code of the last e-mail sent (it is in the subject).
create function pg_temp.last_code() returns text language sql as $$
  select substring(body ->> 'subject' from '([0-9]{6})$') from net.sent order by id desc limit 1 $$;

-- Accounts made before the code existed count as confirmed.
do $$ begin
  assert (select count(*) from public.email_confirmations where confirmed_at is not null
          and user_id in ('44444444-4444-4444-4444-444444444444', '55555555-5555-5555-5555-555555555555')) = 2,
    'old accounts confirmed';
end $$;

-- A new account: a code is waiting, kept only as a fingerprint.
delete from net.sent;
insert into auth.users (id, email, raw_user_meta_data)
  values ('cccccccc-0000-0000-0000-000000000001', 'Codigo@Bardo.app', '{"username": "aluna_codigo"}');
do $$
declare
  r public.email_confirmations;
begin
  select * into r from public.email_confirmations where user_id = 'cccccccc-0000-0000-0000-000000000001';
  assert r.confirmed_at is null and r.code_hash is not null, 'code waiting';
  assert r.code_hash <> pg_temp.last_code(), 'the table keeps a fingerprint, not the code';
  assert r.expires_at > now() + interval '14 minutes', 'lasts 15 minutes';
end $$;

-- Visitors (not signed in) can confirm and resend, but nothing else.
\o /dev/null
select set_config('test.code', pg_temp.last_code(), false);
\o
set role anon;
do $$
declare
  code text := current_setting('test.code');
  wrong text := case when current_setting('test.code') = '000000' then '111111' else '000000' end;
begin
  assert public.confirm_email_code('codigo@bardo.app', wrong) = 'wrong_code', 'wrong code';
  assert public.confirm_email_code('ninguem@bardo.app', code) = 'wrong_code', 'unknown e-mail looks like a wrong code';
  assert public.resend_email_code('codigo@bardo.app') = 'wait', 'one code per minute';
  assert public.confirm_email_code(' CODIGO@bardo.app ', substr(code, 1, 3) || ' ' || substr(code, 4)) = 'confirmed', 'right code, any case and spaces';
  assert public.confirm_email_code('codigo@bardo.app', code) = 'already_confirmed', 'only once';
end $$;
reset role;
do $$ begin
  assert (select confirmed_at is not null and code_hash is null from public.email_confirmations
          where user_id = 'cccccccc-0000-0000-0000-000000000001'), 'confirmed and the fingerprint is gone';
  assert (select body ->> 'subject' from net.sent order by id desc limit 1) = 'Sua conta no Bardo foi criada', 'welcome e-mail after confirming';
end $$;

-- 5 wrong tries use up the code; a new one works.
insert into auth.users (id, email, raw_user_meta_data)
  values ('cccccccc-0000-0000-0000-000000000002', 'tentativas@bardo.app', '{"username": "aluno_tentativas"}');
do $$
declare
  first_code text := pg_temp.last_code();
  wrong text := case when pg_temp.last_code() = '000000' then '111111' else '000000' end;
begin
  for i in 1..4 loop
    assert public.confirm_email_code('tentativas@bardo.app', wrong) = 'wrong_code', 'wrong ' || i;
  end loop;
  assert public.confirm_email_code('tentativas@bardo.app', wrong) = 'expired', '5th wrong try uses the code up';
  assert public.confirm_email_code('tentativas@bardo.app', first_code) = 'expired', 'even the right code is out now';
  update public.email_confirmations set sent_at = now() - interval '2 minutes' where user_id = 'cccccccc-0000-0000-0000-000000000002';
  assert public.resend_email_code('tentativas@bardo.app') = 'sent', 'new code after a minute';
  assert public.confirm_email_code('tentativas@bardo.app', pg_temp.last_code()) = 'confirmed', 'the new code works';
end $$;

-- After 15 minutes the code is out.
insert into auth.users (id, email, raw_user_meta_data)
  values ('cccccccc-0000-0000-0000-000000000003', 'tarde@bardo.app', '{"username": "aluno_tarde"}');
do $$
declare
  code text := pg_temp.last_code();
begin
  update public.email_confirmations set expires_at = now() - interval '1 second' where user_id = 'cccccccc-0000-0000-0000-000000000003';
  assert public.confirm_email_code('tarde@bardo.app', code) = 'expired', 'expired code';
end $$;

-- At most 10 codes a day; an unknown e-mail sends nothing.
do $$
declare
  before int := (select count(*) from net.sent);
begin
  update public.email_confirmations set sends_today = 10, sent_at = now() - interval '2 minutes' where user_id = 'cccccccc-0000-0000-0000-000000000003';
  assert public.resend_email_code('tarde@bardo.app') = 'limit', '10 a day';
  assert public.resend_email_code('ninguem@bardo.app') = 'sent', 'unknown e-mail looks fine';
  assert (select count(*) from net.sent) = before, 'but nothing is sent';
end $$;

-- Signing in: a confirmed account says so; one that is not gets a new code if the old ran out.
set role authenticated;
set request.jwt.claim.sub = 'cccccccc-0000-0000-0000-000000000001';
do $$ begin assert public.check_my_email_confirmation() = 'confirmed', 'confirmed account'; end $$;
reset role;
update public.email_confirmations set sends_today = 0, sent_at = now() - interval '2 minutes' where user_id = 'cccccccc-0000-0000-0000-000000000003';
set role authenticated;
set request.jwt.claim.sub = 'cccccccc-0000-0000-0000-000000000003';
do $$ begin assert public.check_my_email_confirmation() = 'pending', 'not confirmed'; end $$;
reset role;
do $$ begin
  assert (select expires_at > now() from public.email_confirmations where user_id = 'cccccccc-0000-0000-0000-000000000003'), 'new code sent at sign-in';
end $$;

-- "Excluir conta": only the signed-in account, with everything that is its.
set role authenticated;
set request.jwt.claim.sub = 'cccccccc-0000-0000-0000-000000000003';
\o /dev/null
select public.delete_my_account();
\o
reset role;
do $$ begin
  assert not exists (select 1 from auth.users where id = 'cccccccc-0000-0000-0000-000000000003'), 'account deleted';
  assert not exists (select 1 from public.profiles where id = 'cccccccc-0000-0000-0000-000000000003'), 'profile deleted';
  assert not exists (select 1 from public.email_confirmations where user_id = 'cccccccc-0000-0000-0000-000000000003'), 'code deleted';
  assert exists (select 1 from auth.users where id = 'cccccccc-0000-0000-0000-000000000001'), 'other accounts stay';
end $$;

do $$ begin
  assert not has_function_privilege('anon', 'public.delete_my_account()', 'execute'), 'visitors cannot delete accounts';
  assert not has_function_privilege('anon', 'public.check_my_email_confirmation()', 'execute'), 'visitors cannot check';
  assert not has_function_privilege('anon', 'public.issue_email_code(uuid)', 'execute'), 'visitors cannot make codes for others';
  assert not has_table_privilege('anon', 'public.email_confirmations', 'select'), 'visitors cannot read codes';
  assert not has_table_privilege('authenticated', 'public.email_confirmations', 'select'), 'students cannot read codes';
end $$;
delete from vault.decrypted_secrets;
\echo 'confirmacao_email_test.sql: OK'
