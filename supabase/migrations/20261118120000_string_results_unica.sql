-- Bardo: one row per string of an attempt (see docs/banco-de-dados.md).
-- Run once in the Supabase dashboard: SQL Editor > New query > paste this file > Run.
--
-- The app saves attempts on the phone first and sends them when there is internet. If the
-- connection drops after the server saved the strings but before the app heard back, the app sends
-- them again. This rule lets the app say "ignore what is already there" instead of duplicating rows.
alter table public.string_results
  add constraint string_results_attempt_string_key unique (attempt_id, string_number);
