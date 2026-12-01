-- Bardo: "Sua conta no Bardo foi criada" e-mail, sent by the database when an account is created
-- (CLAUDE.md, section 10). Running it twice does no harm.
--
-- How it works: when the profile row is created (right after sign-up), the function below asks Brevo
-- (brevo.com, free up to 300 e-mails a day) to send the e-mail. The call is queued by pg_net and goes
-- out after the sign-up is saved, so a slow or failing e-mail never stops an account from being
-- created.
--
-- It needs two secrets in the Supabase Vault, added by the team in the dashboard and never written in
-- this repository (docs/supabase-configuracao.md, "E-mail de boas-vindas"):
--   brevo_api_key         the Brevo API key
--   welcome_sender_email  the sender address verified in Brevo
-- Until both exist, no e-mail is sent and sign-up works as before.

-- pg_net makes HTTP calls from the database without waiting for the answer.
do $$
begin
  if exists (select 1 from pg_available_extensions where name = 'pg_net') then
    create extension if not exists pg_net with schema extensions;
  end if;
end $$;

create or replace function public.send_welcome_email()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  api_key text;
  sender text;
  recipient text;
begin
  select decrypted_secret into api_key from vault.decrypted_secrets where name = 'brevo_api_key';
  select decrypted_secret into sender from vault.decrypted_secrets where name = 'welcome_sender_email';
  if api_key is null or sender is null then
    return new; -- not set up yet
  end if;

  select email into recipient from auth.users where id = new.id;
  if recipient is null then
    return new;
  end if;

  -- The user name only has letters, numbers, "_" and "." (profiles check), so it is safe in HTML.
  perform net.http_post(
    url := 'https://api.brevo.com/v3/smtp/email',
    headers := jsonb_build_object(
      'Content-Type', 'application/json',
      'accept', 'application/json',
      'api-key', api_key
    ),
    body := jsonb_build_object(
      'sender', jsonb_build_object('name', 'Bardo', 'email', sender),
      'to', jsonb_build_array(jsonb_build_object('email', recipient, 'name', new.username)),
      'subject', 'Sua conta no Bardo foi criada',
      'htmlContent', format(
        '<div style="font-family:Arial,sans-serif;color:#17212b;max-width:480px">'
        '<h2 style="color:#186066">Olá, %s!</h2>'
        '<p>Sua conta no <strong>Bardo</strong> foi criada com sucesso.</p>'
        '<p>Agora é só abrir o app e entrar com o seu e-mail e a senha que você escolheu.</p>'
        '<p style="color:#55636b;font-size:13px">Se não foi você quem criou esta conta, ignore este e-mail.</p>'
        '<p>Bons estudos,<br>Equipe Bardo</p></div>',
        new.username),
      'textContent', format(
        E'Olá, %s!\n\nSua conta no Bardo foi criada com sucesso.\n' ||
        E'Agora é só abrir o app e entrar com o seu e-mail e a senha que você escolheu.\n\n' ||
        E'Se não foi você quem criou esta conta, ignore este e-mail.\n\nBons estudos,\nEquipe Bardo',
        new.username)
    ),
    timeout_milliseconds := 5000
  );
  return new;
exception when others then
  -- The e-mail is a courtesy: whatever goes wrong here, the account is still created.
  raise warning 'Bardo: welcome e-mail not queued: %', sqlerrm;
  return new;
end;
$$;

-- Nobody calls it over the internet: it only runs by itself when a profile is created.
revoke execute on function public.send_welcome_email() from public, anon, authenticated;

drop trigger if exists on_profile_created_send_welcome on public.profiles;
create trigger on_profile_created_send_welcome
  after insert on public.profiles
  for each row execute function public.send_welcome_email();
