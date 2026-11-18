-- TEST ONLY. Sending the same attempt twice (what the app does after a dropped connection) must not
-- create duplicate rows. Same statements PostgREST runs for the app's upserts. Run with run_tests.sh.
\set ON_ERROR_STOP 1
set role authenticated;
set request.jwt.claim.sub = '11111111-1111-1111-1111-111111111111';

-- First send, then the same send again.
insert into public.chord_attempts (id, user_id, chord_id, correct, attempted_at)
  values ('bbbbbbbb-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'a_minor', true, '2026-11-18T12:00:00Z')
  on conflict (id) do nothing;
insert into public.chord_attempts (id, user_id, chord_id, correct, attempted_at)
  values ('bbbbbbbb-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'a_minor', true, '2026-11-18T12:00:00Z')
  on conflict (id) do nothing;
insert into public.string_results (attempt_id, user_id, string_number, first_result_correct, expected_hz)
  values ('bbbbbbbb-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 5, true, 110.0),
         ('bbbbbbbb-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 4, true, 164.81)
  on conflict (attempt_id, string_number) do nothing;
insert into public.string_results (attempt_id, user_id, string_number, first_result_correct, expected_hz)
  values ('bbbbbbbb-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 5, true, 110.0),
         ('bbbbbbbb-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 4, true, 164.81)
  on conflict (attempt_id, string_number) do nothing;

-- Mastery is one row per student and chord: a newer P(L) replaces the old one.
insert into public.chord_mastery (user_id, chord_id, p_learned, updated_at)
  values ('11111111-1111-1111-1111-111111111111', 'a_minor', 0.3571, '2026-11-18T12:00:00Z')
  on conflict (user_id, chord_id) do update set p_learned = excluded.p_learned, updated_at = excluded.updated_at;
insert into public.chord_mastery (user_id, chord_id, p_learned, updated_at)
  values ('11111111-1111-1111-1111-111111111111', 'a_minor', 0.7, '2026-11-18T12:01:00Z')
  on conflict (user_id, chord_id) do update set p_learned = excluded.p_learned, updated_at = excluded.updated_at;

do $$ begin
  assert (select count(*) from public.chord_attempts where id = 'bbbbbbbb-0000-0000-0000-000000000001') = 1, 'attempt sent twice is one row';
  assert (select count(*) from public.string_results where attempt_id = 'bbbbbbbb-0000-0000-0000-000000000001') = 2, 'strings sent twice are not duplicated';
  assert (select p_learned from public.chord_mastery where chord_id = 'a_minor') = 0.7, 'newer mastery replaces the old one';
end $$;
reset role;
\echo 'resend_test.sql: OK'
