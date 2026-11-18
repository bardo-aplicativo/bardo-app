-- Bardo: first tables (see docs/banco-de-dados.md).
-- Run once in the Supabase dashboard: SQL Editor > New query > paste this file > Run.
--
-- The project was created with "Automatically expose new tables" OFF and "Enable automatic RLS" ON,
-- so every table below is closed by default. Access is opened on purpose with GRANT + policies:
-- a signed-in student reads and writes only their own rows. Nothing is open to anonymous users.

-- 1. profiles: the name chosen on "Criando a sua conta". One row per account.
create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  username text not null
    check (char_length(username) between 3 and 30 and username ~ '^[[:alpha:][:digit:]_.]+$'),
  created_at timestamptz not null default now()
);

-- 2. chord_attempts: one full pass through the strings of a chord (CLAUDE.md, section 5).
--    "Refazer só as erradas" and free practice are NOT attempts and never become a row.
create table public.chord_attempts (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  chord_id text not null,                 -- app.bardo.domain.Chord.id (e.g. "Em", "Am", "C")
  correct boolean not null,               -- the single observation the BKT receives
  attempted_at timestamptz not null default now()
);
create index chord_attempts_user_chord_idx on public.chord_attempts (user_id, chord_id, attempted_at);

-- 3. string_results: what happened on each string of an attempt (kept for Tutoring hints and for
--    tuning the BKT with real data). Mirrors app.bardo.learner.StringAttempt.
create table public.string_results (
  id bigint generated always as identity primary key,
  attempt_id uuid not null references public.chord_attempts (id) on delete cascade,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  string_number smallint not null check (string_number between 1 and 6),
  first_result_correct boolean,           -- null: skipped before being played
  error_type text check (error_type in ('OPEN_STRING', 'OTHER_NOTE', 'MUTED', 'ALMOST')),
  heard_hz double precision,
  expected_hz double precision not null,
  repeated boolean not null default false,
  skipped boolean not null default false
);
create index string_results_attempt_idx on public.string_results (attempt_id);

-- 4. chord_mastery: the BKT state P(L) per chord, so progress follows the account to another phone.
--    Only stores the number: the formula and parameters stay in the app (app.bardo.learner.bkt).
create table public.chord_mastery (
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  chord_id text not null,
  p_learned double precision not null check (p_learned between 0 and 1),
  updated_at timestamptz not null default now(),
  primary key (user_id, chord_id)
);

-- Row Level Security: on for every table (also done by "automatic RLS", repeated here on purpose).
alter table public.profiles enable row level security;
alter table public.chord_attempts enable row level security;
alter table public.string_results enable row level security;
alter table public.chord_mastery enable row level security;

-- Each student sees and changes only their own rows. (select auth.uid()) is evaluated once per query.
create policy "own profile" on public.profiles
  for all to authenticated
  using (id = (select auth.uid())) with check (id = (select auth.uid()));

create policy "own attempts" on public.chord_attempts
  for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));

create policy "own string results" on public.string_results
  for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));

create policy "own mastery" on public.chord_mastery
  for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));

-- Open the tables to signed-in students only (new tables are not exposed automatically).
grant select, insert, update, delete on public.profiles to authenticated;
grant select, insert, update, delete on public.chord_attempts to authenticated;
grant select, insert, update, delete on public.string_results to authenticated;
grant select, insert, update, delete on public.chord_mastery to authenticated;

-- Create the profile automatically when an account is created. The app sends the user name in the
-- sign-up metadata ({"username": "..."}); without one, the part of the e-mail before "@" is used.
create function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  -- Characters the name does not allow become "_", and the name is cut/padded to 3..30
  -- characters, so creating an account never fails because of the profile.
  insert into public.profiles (id, username)
  select new.id, left(name || repeat('_', greatest(0, 3 - char_length(name))), 30)
  from (
    select regexp_replace(
      coalesce(nullif(new.raw_user_meta_data ->> 'username', ''), split_part(new.email, '@', 1)),
      '[^[:alpha:][:digit:]_.]', '_', 'g') as name
  ) as cleaned;
  return new;
end;
$$;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();
