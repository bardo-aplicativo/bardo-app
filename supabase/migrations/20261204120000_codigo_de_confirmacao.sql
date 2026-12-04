-- Bardo: 6-digit code to confirm the e-mail after sign-up (CLAUDE.md, section 10, decided on
-- 2026-12-04). Running it twice does no harm.
--
-- How it works:
--   1. When an account is created, the database makes a code for it, keeps only a fingerprint of it
--      (sha256 of account id + code) in email_confirmations and asks Brevo to e-mail the code.
--   2. The app sends what the student typed to confirm_email_code(). The database compares it with
--      the fingerprint of that account: right -> confirmed (and the "Sua conta no Bardo foi criada"
--      e-mail goes out); wrong -> one try used. A code lasts 15 minutes and 5 tries.
--   3. resend_email_code() makes a new code: at most one per minute and 10 per day per account.
--   4. At sign-in the app asks check_my_email_confirmation(): accounts not confirmed go to the code
--      screen (a new code is sent if the old one ran out).
-- Accounts that existed before this migration count as confirmed.
-- Supabase's own "Confirm email" must stay OFF: the Bardo code replaces it.
--
-- Uses the Brevo secrets already in the Vault (brevo_api_key, welcome_sender_email; see
-- 20261201010000_email_de_boas_vindas.sql). Without them, no e-mail goes out.

create table if not exists public.email_confirmations (
  user_id uuid primary key references auth.users (id) on delete cascade,
  -- sha256 of "<user id>:<code>"; null after the e-mail is confirmed.
  code_hash text,
  expires_at timestamptz,
  attempts int not null default 0,
  sent_at timestamptz,
  sends_day date,
  sends_today int not null default 0,
  confirmed_at timestamptz
);

-- Nobody reads or writes this table over the internet: only the functions below touch it.
alter table public.email_confirmations enable row level security;
revoke all on public.email_confirmations from anon, authenticated;

-- Accounts made before the code existed: already confirmed.
insert into public.email_confirmations (user_id, confirmed_at)
select id, now() from auth.users
on conflict (user_id) do nothing;

create or replace function public.bardo_code_hash(account uuid, code text)
returns text
language sql
immutable
set search_path = ''
as $$
  select encode(sha256(convert_to(account::text || ':' || code, 'UTF8')), 'hex')
$$;

-- One e-mail through Brevo. Never fails: a problem only means no e-mail.
create or replace function public.brevo_send(recipient text, recipient_name text, subject text, html text, plain text)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  api_key text;
  sender text;
begin
  select decrypted_secret into api_key from vault.decrypted_secrets where name = 'brevo_api_key';
  select decrypted_secret into sender from vault.decrypted_secrets where name = 'welcome_sender_email';
  if api_key is null or sender is null or recipient is null then
    return false;
  end if;
  perform net.http_post(
    url := 'https://api.brevo.com/v3/smtp/email',
    headers := jsonb_build_object('Content-Type', 'application/json', 'accept', 'application/json', 'api-key', api_key),
    body := jsonb_build_object(
      'sender', jsonb_build_object('name', 'Bardo', 'email', sender),
      'to', jsonb_build_array(jsonb_build_object('email', recipient, 'name', coalesce(nullif(recipient_name, ''), recipient))),
      'subject', subject,
      'htmlContent', html,
      'textContent', plain
    ),
    timeout_milliseconds := 5000
  );
  return true;
exception when others then
  raise warning 'Bardo: e-mail not queued: %', sqlerrm;
  return false;
end;
$$;

-- Makes a new code for an account and e-mails it. Answers 'sent', 'wait' (less than a minute since
-- the last one), 'limit' (10 today) or 'already_confirmed'.
create or replace function public.issue_email_code(account uuid)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  existing public.email_confirmations;
  today date := (now() at time zone 'America/Sao_Paulo')::date;
  code text;
  recipient text;
  uname text;
begin
  select * into existing from public.email_confirmations where user_id = account for update;
  if found and existing.confirmed_at is not null then
    return 'already_confirmed';
  end if;
  if found and existing.sent_at > now() - interval '60 seconds' then
    return 'wait';
  end if;
  if found and existing.sends_day = today and existing.sends_today >= 10 then
    return 'limit';
  end if;

  -- 6 digits from gen_random_uuid(), which uses the strong random source of the server.
  code := lpad(((('x' || substr(replace(gen_random_uuid()::text, '-', ''), 1, 7))::bit(28)::int) % 1000000)::text, 6, '0');

  insert into public.email_confirmations (user_id, code_hash, expires_at, attempts, sent_at, sends_day, sends_today)
  values (account, public.bardo_code_hash(account, code), now() + interval '15 minutes', 0, now(), today, 1)
  on conflict (user_id) do update set
    code_hash = excluded.code_hash,
    expires_at = excluded.expires_at,
    attempts = 0,
    sent_at = excluded.sent_at,
    sends_today = case when public.email_confirmations.sends_day = today then public.email_confirmations.sends_today + 1 else 1 end,
    sends_day = today;

  select u.email, p.username into recipient, uname
  from auth.users u left join public.profiles p on p.id = u.id
  where u.id = account;

  -- The user name only has letters, numbers, "_" and "." (profiles check), so it is safe in HTML.
  perform public.brevo_send(
    recipient,
    uname,
    'Seu código do Bardo: ' || code,
    format(
      '<div style="font-family:Arial,sans-serif;color:#17212b;max-width:480px">'
      '<h2 style="color:#186066">Olá, %s!</h2>'
      '<p>Este é o código para confirmar o seu e-mail no <strong>Bardo</strong>:</p>'
      '<p style="font-size:32px;font-weight:bold;letter-spacing:8px;color:#00A1A1">%s</p>'
      '<p>Digite os 6 números no app. O código vale por 15 minutos.</p>'
      '<p style="color:#55636b;font-size:13px">Se não foi você quem criou esta conta, ignore este e-mail.</p>'
      '<p>Equipe Bardo</p></div>',
      coalesce(uname, ''), code),
    format(
      E'Olá, %s!\n\nEste é o código para confirmar o seu e-mail no Bardo: %s\n\n' ||
      E'Digite os 6 números no app. O código vale por 15 minutos.\n\n' ||
      E'Se não foi você quem criou esta conta, ignore este e-mail.\n\nEquipe Bardo',
      coalesce(uname, ''), code)
  );
  return 'sent';
end;
$$;

-- Runs when the profile is created, right after sign-up: the first code.
create or replace function public.start_email_confirmation()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform public.issue_email_code(new.id);
  return new;
exception when others then
  -- Whatever goes wrong, the account is still created; "Reenviar código" makes a new code.
  raise warning 'Bardo: first code not issued: %', sqlerrm;
  return new;
end;
$$;

drop trigger if exists on_profile_created_send_code on public.profiles;
create trigger on_profile_created_send_code
  after insert on public.profiles
  for each row execute function public.start_email_confirmation();

-- The welcome e-mail now goes out when the e-mail is confirmed, not at sign-up.
drop trigger if exists on_profile_created_send_welcome on public.profiles;
drop function if exists public.send_welcome_email();

-- "Confirmar" on "Confirme seu e-mail". Called before signing in, so it takes the e-mail.
-- Answers 'confirmed', 'already_confirmed', 'wrong_code' (also for an unknown e-mail, so nobody
-- learns which e-mails have accounts) or 'expired' (15 minutes or 5 tries: ask for a new code).
create or replace function public.confirm_email_code(account_email text, typed_code text)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  account uuid;
  existing public.email_confirmations;
  uname text;
begin
  select u.id into account from auth.users u where lower(u.email) = lower(trim(account_email));
  if account is null then
    return 'wrong_code';
  end if;
  select * into existing from public.email_confirmations where user_id = account for update;
  if found and existing.confirmed_at is not null then
    return 'already_confirmed';
  end if;
  if not found or existing.code_hash is null or existing.attempts >= 5 or existing.expires_at < now() then
    return 'expired';
  end if;
  if existing.code_hash <> public.bardo_code_hash(account, regexp_replace(coalesce(typed_code, ''), '\s', '', 'g')) then
    update public.email_confirmations set attempts = attempts + 1 where user_id = account;
    return case when existing.attempts + 1 >= 5 then 'expired' else 'wrong_code' end;
  end if;

  update public.email_confirmations
  set confirmed_at = now(), code_hash = null, expires_at = null
  where user_id = account;

  select username into uname from public.profiles where id = account;
  perform public.brevo_send(
    lower(trim(account_email)),
    uname,
    'Sua conta no Bardo foi criada',
    format(
      '<div style="font-family:Arial,sans-serif;color:#17212b;max-width:480px">'
      '<h2 style="color:#186066">Olá, %s!</h2>'
      '<p>Seu e-mail foi confirmado e sua conta no <strong>Bardo</strong> está pronta.</p>'
      '<p>Agora é só abrir o app e entrar com o seu e-mail e a senha que você escolheu.</p>'
      '<p>Bons estudos,<br>Equipe Bardo</p></div>',
      coalesce(uname, '')),
    format(
      E'Olá, %s!\n\nSeu e-mail foi confirmado e sua conta no Bardo está pronta.\n' ||
      E'Agora é só abrir o app e entrar com o seu e-mail e a senha que você escolheu.\n\nBons estudos,\nEquipe Bardo',
      coalesce(uname, ''))
  );
  return 'confirmed';
end;
$$;

-- "Reenviar código". Answers like issue_email_code; an unknown e-mail answers 'sent' and sends
-- nothing, so nobody learns which e-mails have accounts.
create or replace function public.resend_email_code(account_email text)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  account uuid;
begin
  select u.id into account from auth.users u where lower(u.email) = lower(trim(account_email));
  if account is null then
    return 'sent';
  end if;
  return public.issue_email_code(account);
end;
$$;

-- Right after signing in: 'confirmed', or 'pending' (a valid code is waiting in the e-mail; if the
-- old one ran out, a new one is sent now).
create or replace function public.check_my_email_confirmation()
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  existing public.email_confirmations;
begin
  if auth.uid() is null then
    return 'pending';
  end if;
  select * into existing from public.email_confirmations where user_id = auth.uid();
  if found and existing.confirmed_at is not null then
    return 'confirmed';
  end if;
  if not found or existing.code_hash is null or existing.attempts >= 5 or existing.expires_at < now() then
    perform public.issue_email_code(auth.uid());
  end if;
  return 'pending';
end;
$$;

-- TEMPORARY "Excluir conta" in the Home menu (decided on 2026-12-04, for testing the code with the
-- same e-mail): deletes the signed-in account and, by cascade, its profile, progress and code.
create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null then
    raise exception 'not signed in';
  end if;
  delete from auth.users where id = auth.uid();
end;
$$;

revoke execute on function public.bardo_code_hash(uuid, text) from public, anon, authenticated;
revoke execute on function public.brevo_send(text, text, text, text, text) from public, anon, authenticated;
revoke execute on function public.issue_email_code(uuid) from public, anon, authenticated;
revoke execute on function public.start_email_confirmation() from public, anon, authenticated;
revoke execute on function public.confirm_email_code(text, text) from public;
revoke execute on function public.resend_email_code(text) from public;
revoke execute on function public.check_my_email_confirmation() from public, anon;
revoke execute on function public.delete_my_account() from public, anon;
grant execute on function public.confirm_email_code(text, text) to anon, authenticated;
grant execute on function public.resend_email_code(text) to anon, authenticated;
grant execute on function public.check_my_email_confirmation() to authenticated;
grant execute on function public.delete_my_account() to authenticated;
