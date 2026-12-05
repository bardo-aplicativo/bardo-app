-- Bardo: tells the Supabase <-> GitHub integration which migrations are already in the database.
-- Run in the Supabase dashboard (SQL Editor > New query > paste > Run) AFTER the newest migration.
-- This is not a migration: it never goes in supabase/migrations. Running it twice does no harm.
--
-- Why: the first tables were created by hand in the SQL Editor, so the integration did not know
-- about them and tried to create them again on every push to main ("relation profiles already
-- exists", the failing "Supabase Preview" check). Once recorded here, it only runs new ones.

-- The 2026-11-18 rule (one result per string in each attempt), in case it was never run by hand.
do $$
begin
  if not exists (select 1 from pg_constraint where conname = 'string_results_attempt_string_key') then
    alter table public.string_results
      add constraint string_results_attempt_string_key unique (attempt_id, string_number);
  end if;
end $$;

create schema if not exists supabase_migrations;
create table if not exists supabase_migrations.schema_migrations (
  version text primary key,
  statements text[],
  name text
);

insert into supabase_migrations.schema_migrations (version, name) values
  ('20261110120000', 'tabelas_iniciais'),
  ('20261118120000', 'string_results_unica'),
  ('20261130120000', 'nome_de_usuario_unico'),
  ('20261201010000', 'email_de_boas_vindas'),
  ('20261204120000', 'codigo_de_confirmacao'),
  ('20261205120000', 'respostas_do_questionario')
on conflict (version) do nothing;

-- Shows what is recorded now: the six versions above should be listed.
select version, name from supabase_migrations.schema_migrations order by version;
