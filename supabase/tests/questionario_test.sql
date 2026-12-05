-- TEST ONLY. The questionnaire answers: each student reads and writes only their own, anonymous users
-- see nothing, and deleting the account deletes the answers. Run with supabase/tests/run_tests.sh.
\set ON_ERROR_STOP 1
insert into auth.users (id, email, raw_user_meta_data) values
  ('a4444444-4444-4444-4444-444444444444', 'quiz1@bardo.app', '{"username": "quiz_um"}'),
  ('a5555555-5555-5555-5555-555555555555', 'quiz2@bardo.app', '{"username": "quiz_dois"}');

set role authenticated;
set request.jwt.claim.sub = 'a4444444-4444-4444-4444-444444444444';
insert into public.personalization_answers (answers) values ('{"experience": "OFTEN", "reminder": "true"}');
-- Answering again (another phone, a new version) replaces the answers.
insert into public.personalization_answers (answers) values ('{"experience": "NEVER", "reminder": "false"}')
  on conflict (user_id) do update set answers = excluded.answers, updated_at = now();
do $$ begin
  assert (select count(*) from public.personalization_answers) = 1, 'student 1 sees own answers';
  assert (select answers->>'experience' from public.personalization_answers) = 'NEVER', 'answers replaced';
end $$;

set request.jwt.claim.sub = 'a5555555-5555-5555-5555-555555555555';
do $$ begin
  assert (select count(*) from public.personalization_answers) = 0, 'student 2 sees nothing of student 1';
end $$;
update public.personalization_answers set answers = '{}';  -- matches no row
reset role;
do $$ begin
  assert (select answers->>'experience' from public.personalization_answers
          where user_id = 'a4444444-4444-4444-4444-444444444444') = 'NEVER', 'student 2 changed nothing';
end $$;

-- Writing answers in someone else's name is refused.
set role authenticated;
set request.jwt.claim.sub = 'a5555555-5555-5555-5555-555555555555';
do $$ begin
  begin
    insert into public.personalization_answers (user_id, answers)
      values ('a4444444-4444-4444-4444-444444444444', '{}');
    raise exception 'student 2 wrote in student 1 name';
  exception when insufficient_privilege or unique_violation then null;
  end;
end $$;
reset role;

set role anon;
do $$ begin
  begin
    perform count(*) from public.personalization_answers;
    raise exception 'anonymous user read answers';
  exception when insufficient_privilege then null;
  end;
end $$;
reset role;

-- Deleting the account deletes its answers.
set role authenticated;
set request.jwt.claim.sub = 'a4444444-4444-4444-4444-444444444444';
select public.delete_my_account();
reset role;
do $$ begin
  assert (select count(*) from public.personalization_answers) = 0, 'answers deleted with the account';
end $$;
\echo 'questionario_test.sql: OK'
