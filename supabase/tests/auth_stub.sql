-- TEST ONLY. A minimal stand-in for what Supabase already provides (auth schema, roles), so the
-- migrations can be tested on a plain PostgreSQL. Never run this on the real Supabase project.
do $$ begin
  if not exists (select from pg_roles where rolname = 'authenticated') then create role authenticated nologin; end if;
  if not exists (select from pg_roles where rolname = 'anon') then create role anon nologin; end if;
end $$;
create schema auth;
create table auth.users (id uuid primary key default gen_random_uuid(), email text, raw_user_meta_data jsonb);
create function auth.uid() returns uuid language sql stable
  as $$ select nullif(current_setting('request.jwt.claim.sub', true), '')::uuid $$;
grant usage on schema auth, public to authenticated, anon;
grant execute on function auth.uid() to authenticated, anon;

-- Stand-ins for the Vault (secrets) and pg_net (HTTP calls). The fake http_post only records the
-- call, so tests can check what would be sent without sending anything.
create schema vault;
create table vault.decrypted_secrets (name text primary key, decrypted_secret text);
create schema net;
create table net.sent (id bigserial primary key, url text, headers jsonb, body jsonb);
create function net.http_post(url text, body jsonb default '{}', params jsonb default '{}',
                              headers jsonb default '{}', timeout_milliseconds int default 2000)
  returns bigint language sql
  as $$ insert into net.sent (url, headers, body) values (url, headers, body) returning id $$;
