-- "Personalizando o Bardo": the answers of each account (decided on 2026-12-05). With them in the
-- database, the app does not ask the questionnaire again on a new version of the app, or on another
-- phone, once the account has answered it. Protected zone "Integração" (CLAUDE.md, section 7).
--
-- answers keeps question id -> answer id, exactly as the app keeps them on the phone
-- (app.bardo.tutoring.personalization.PersonalizationAnswers), e.g. {"experience": "OFTEN", ...}.
-- What the answers mean stays in the app.
create table if not exists public.personalization_answers (
  user_id uuid primary key default auth.uid() references auth.users (id) on delete cascade,
  answers jsonb not null check (jsonb_typeof(answers) = 'object'),
  answered_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.personalization_answers enable row level security;

-- Each student reads and writes only their own answers.
drop policy if exists "own answers" on public.personalization_answers;
create policy "own answers" on public.personalization_answers
  for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));

revoke all on public.personalization_answers from anon;
grant select, insert, update, delete on public.personalization_answers to authenticated;
