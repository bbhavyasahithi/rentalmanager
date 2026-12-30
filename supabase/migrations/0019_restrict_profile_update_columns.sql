-- Restrict profile updates to the user-editable name field.
-- RLS still limits the row to auth.uid(); column privileges protect system fields.
revoke update on table public.profiles from authenticated;
grant update (full_name) on table public.profiles to authenticated;
