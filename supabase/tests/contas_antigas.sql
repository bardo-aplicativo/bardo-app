-- TEST ONLY. Accounts created before the unique-name rule (2026-11-30), two of them with the same
-- name in different capitals. Loaded by run_tests.sh right before that migration.
insert into auth.users (id, email, raw_user_meta_data) values
  ('44444444-4444-4444-4444-444444444444', 'antigo1@bardo.app', '{"username": "Repetido"}'),
  ('55555555-5555-5555-5555-555555555555', 'antigo2@bardo.app', '{"username": "repetido"}');
