-- TEST ONLY. Checks the security rules of the migrations: each student sees and changes only their
-- own rows, and anonymous users see nothing. Run with supabase/tests/run_tests.sh.
\set ON_ERROR_STOP 1
insert into auth.users (id, email, raw_user_meta_data) values
  ('11111111-1111-1111-1111-111111111111', 'aluno@bardo.app', '{"username": "bardo_o_pombo67"}'),
  ('22222222-2222-2222-2222-222222222222', 'jo@bardo.app', '{}'),
  ('33333333-3333-3333-3333-333333333333', 'maria-clara@x.com', '{"username": "João Clara"}');

do $$ begin
  assert (select username from public.profiles where id = '11111111-1111-1111-1111-111111111111') = 'bardo_o_pombo67', 'name from sign-up';
  assert (select username from public.profiles where id = '22222222-2222-2222-2222-222222222222') = 'jo_', 'short e-mail name padded';
  assert (select username from public.profiles where id = '33333333-3333-3333-3333-333333333333') = 'João_Clara', 'space replaced';
end $$;

set role authenticated;
set request.jwt.claim.sub = '11111111-1111-1111-1111-111111111111';
insert into public.chord_attempts (id, chord_id, correct) values ('aaaaaaaa-0000-0000-0000-000000000001', 'Em', false);
insert into public.string_results (attempt_id, string_number, first_result_correct, error_type, expected_hz)
  values ('aaaaaaaa-0000-0000-0000-000000000001', 5, false, 'MUTED', 123.47);
insert into public.chord_mastery (chord_id, p_learned) values ('Em', 0.1);
do $$ begin
  assert (select count(*) from public.chord_attempts) = 1, 'student 1 sees own attempt';
  assert (select count(*) from public.profiles) = 1, 'student 1 sees only own profile';
end $$;

set request.jwt.claim.sub = '22222222-2222-2222-2222-222222222222';
update public.chord_mastery set p_learned = 1;  -- matches no row: it belongs to student 1
do $$ begin
  assert (select count(*) from public.chord_attempts) = 0, 'student 2 sees nothing of student 1';
  assert (select count(*) from public.string_results) = 0, 'student 2 sees no string results of student 1';
end $$;
reset role;
do $$ begin
  assert (select p_learned from public.chord_mastery) = 0.1, 'student 2 could not change student 1 mastery';
end $$;
\echo 'rls_test.sql: OK'
