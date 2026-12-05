#!/usr/bin/env bash
# TEST ONLY. Runs the migrations on a throwaway local PostgreSQL and checks the security rules.
# Needs PostgreSQL installed (initdb, pg_ctl, psql). Does not touch the real Supabase project.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
bin="$(dirname "$(command -v pg_ctl || ls /usr/lib/postgresql/*/bin/pg_ctl | tail -1)")"
work="$(mktemp -d)"
trap '"$bin/pg_ctl" -D "$work/data" stop -m fast >/dev/null 2>&1 || true; rm -rf "$work"' EXIT
# UTF-8 like Supabase, so accented letters ("João") count as letters.
"$bin/initdb" -D "$work/data" -U postgres -A trust --encoding=UTF8 --locale=C.UTF-8 >/dev/null
"$bin/pg_ctl" -D "$work/data" -o "-k $work -p 55433 -c listen_addresses=" -l "$work/log" start >/dev/null
psql=(env PGOPTIONS="-c client_min_messages=warning" psql -h "$work" -p 55433 -U postgres -v ON_ERROR_STOP=1 -q)
"${psql[@]}" -f "$here/auth_stub.sql"
for migration in "$here"/../migrations/*.sql; do
  # Accounts made before the unique-name rule, to check how the migration treats them.
  case "$migration" in *20261130120000_*) "${psql[@]}" -f "$here/contas_antigas.sql";; esac
  "${psql[@]}" -f "$migration"
done
# Running these migrations again does no harm (they may be pasted twice in the dashboard).
"${psql[@]}" -f "$here/../migrations/20261130120000_nome_de_usuario_unico.sql"
"${psql[@]}" -f "$here/../migrations/20261204120000_codigo_de_confirmacao.sql"
"${psql[@]}" -f "$here/../migrations/20261205120000_respostas_do_questionario.sql"
# The dashboard script that records the migrations, twice: the second run changes nothing.
"${psql[@]}" -f "$here/../painel/registrar_migracoes.sql" >/dev/null
"${psql[@]}" -f "$here/../painel/registrar_migracoes.sql" >/dev/null
test "$("${psql[@]}" -At -c "select count(*) from supabase_migrations.schema_migrations")" = 6 \
  && echo "migrations recorded: OK" || { echo "FAIL: migrations not recorded"; exit 1; }
"${psql[@]}" -f "$here/rls_test.sql"
"${psql[@]}" -f "$here/resend_test.sql"
"${psql[@]}" -f "$here/nome_unico_test.sql"
"${psql[@]}" -f "$here/email_boas_vindas_test.sql"
"${psql[@]}" -f "$here/confirmacao_email_test.sql"
"${psql[@]}" -f "$here/questionario_test.sql"
"${psql[@]}" -c "set role authenticated; set request.jwt.claim.sub = '22222222-2222-2222-2222-222222222222';
  insert into public.chord_attempts (user_id, chord_id, correct) values ('11111111-1111-1111-1111-111111111111', 'Em', true);" 2>/dev/null \
  && { echo "FAIL: student 2 wrote in student 1's name"; exit 1; } || echo "writing in someone else's name is refused: OK"
"${psql[@]}" -c "set role anon; select * from public.profiles;" 2>/dev/null \
  && { echo "FAIL: anonymous user read profiles"; exit 1; } || echo "anonymous users read nothing: OK"
echo "All database tests passed."
