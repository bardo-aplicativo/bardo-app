-- Bardo: each user name belongs to one account only (CLAUDE.md, section 10).
-- Run once in the Supabase dashboard (SQL Editor > New query > paste this file > Run), then run
-- supabase/painel/registrar_migracoes.sql. Running it twice does no harm.
--
-- "Bardo" and "bardo" count as the same name. E-mail and password stay where Supabase keeps them
-- (auth.users); this changes only public.profiles and the rule that fills it.

-- 1. Accounts created before this rule (test accounts) may share a name. The later ones get a short
--    suffix taken from their id, so the rule below can be created.
with ranked as (
  select id, username,
         row_number() over (partition by lower(username) order by created_at, id) as position
  from public.profiles
)
update public.profiles p
set username = left(r.username, 25) || '_' || substr(replace(r.id::text, '-', ''), 1, 4)
from ranked r
where p.id = r.id and r.position > 1;

-- 2. The rule itself.
create unique index if not exists profiles_username_unique on public.profiles (lower(username));

-- 3. New accounts. The name chosen on "Criando a sua conta" is kept exactly as typed (the app checks
--    it first). If another account took it a moment ago, the index above stops the sign-up and the
--    app shows "Esse nome de usuário já está em uso". Accounts without a chosen name (none today)
--    get one from the e-mail, with a number if needed.
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  chosen text := nullif(trim(new.raw_user_meta_data ->> 'username'), '');
  base text;
  candidate text;
begin
  if chosen is not null then
    -- Same clean-up as before (the app already sends only allowed characters), but no number is
    -- added: a name in use must stop the sign-up.
    chosen := left(regexp_replace(chosen, '[^[:alpha:][:digit:]_.]', '_', 'g'), 30);
    chosen := chosen || repeat('_', greatest(0, 3 - char_length(chosen)));
    insert into public.profiles (id, username) values (new.id, chosen);
    return new;
  end if;
  base := left(regexp_replace(split_part(new.email, '@', 1), '[^[:alpha:][:digit:]_.]', '_', 'g'), 24);
  base := base || repeat('_', greatest(0, 3 - char_length(base)));
  candidate := base;
  while exists (select 1 from public.profiles p where lower(p.username) = lower(candidate)) loop
    candidate := base || '_' || floor(random() * 10000)::int;
  end loop;
  insert into public.profiles (id, username) values (new.id, candidate);
  return new;
end;
$$;

-- 4. "Esse nome de usuário já está em uso": the app asks before creating the account. It only
--    answers yes or no; it shows no one's profile.
create or replace function public.username_available(wanted text)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select not exists (select 1 from public.profiles p where lower(p.username) = lower(trim(wanted)));
$$;

revoke all on function public.username_available(text) from public;
grant execute on function public.username_available(text) to anon, authenticated;

-- 5. The profile function only runs by itself when an account is created. Nobody needs to call it
--    over the internet (Supabase security check "SECURITY DEFINER function executable").
revoke execute on function public.handle_new_user() from public, anon, authenticated;
