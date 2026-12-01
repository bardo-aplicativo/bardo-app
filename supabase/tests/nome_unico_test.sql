-- TEST ONLY. Checks the unique user name rule (migration 20261130120000). Run with run_tests.sh.
\set ON_ERROR_STOP 1

-- Old accounts that shared a name: the first keeps it, the later one gets a suffix.
do $$ begin
  assert (select username from public.profiles where id = '44444444-4444-4444-4444-444444444444') = 'Repetido', 'first old account keeps its name';
  assert (select username from public.profiles where id = '55555555-5555-5555-5555-555555555555') = 'repetido_5555', 'later old account gets a suffix';
end $$;

-- The app's question before creating an account, as an anonymous visitor (publishable key).
set role anon;
do $$ begin
  assert public.username_available('outro_nome'), 'a free name is available';
  assert not public.username_available('BARDO_O_POMBO67'), 'a taken name is not, whatever the capitals';
  assert not public.username_available('  bardo_o_pombo67 '), 'spaces around do not matter';
end $$;
reset role;

-- Two accounts cannot share a name: the second sign-up stops.
do $$ begin
  begin
    insert into auth.users (id, email, raw_user_meta_data)
      values ('66666666-6666-6666-6666-666666666666', 'outro@bardo.app', '{"username": "Bardo_O_Pombo67"}');
    raise exception 'FAIL: second account with the same name was created';
  exception when unique_violation then
    null; -- expected
  end;
  assert not exists (select 1 from auth.users where id = '66666666-6666-6666-6666-666666666666'), 'the account itself was not created';
end $$;

-- Accounts without a chosen name never clash: the second one gets a number.
insert into auth.users (id, email, raw_user_meta_data) values
  ('77777777-7777-7777-7777-777777777777', 'jo@outro.app', '{}');
do $$ begin
  assert (select username from public.profiles where id = '77777777-7777-7777-7777-777777777777') ~ '^jo__[0-9]+$', 'e-mail name in use gets a number';
end $$;
do $$ begin
  assert not has_function_privilege('anon', 'public.handle_new_user()', 'execute'), 'visitors cannot call the profile function';
  assert not has_function_privilege('authenticated', 'public.handle_new_user()', 'execute'), 'students cannot call it either';
end $$;
\echo 'nome_unico_test.sql: OK'
