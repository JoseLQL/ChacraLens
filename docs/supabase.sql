-- ChacraLens cloud backend (optional). Run once in the Supabase SQL editor.
-- The app only uses the public publishable/anon key. Privacy comes from Row Level Security:
-- every request sends its farm code in the `x-farm-code` header, and a request can only
-- insert or read rows of that code. Farm codes are long and random (CHACRA-XXXX-XXXX).

create table if not exists public.analyses (
  id uuid not null,
  farm_code text not null,
  label text not null,
  confidence real not null,
  created_at timestamptz not null,
  photo_path text,
  device text not null,           -- 'android' | 'desktop'
  -- The same analysis can exist under two farm codes (after a device changes its code).
  constraint analyses_pkey primary key (farm_code, id)
);

-- Upgrade from earlier versions, where the key was only (id).
do $$
begin
  if exists (
    select 1 from pg_constraint
    where conname = 'analyses_pkey' and conrelid = 'public.analyses'::regclass and array_length(conkey, 1) = 1
  ) then
    alter table public.analyses drop constraint analyses_pkey;
    alter table public.analyses add constraint analyses_pkey primary key (farm_code, id);
  end if;
end $$;

create index if not exists analyses_farm_code_created_at on public.analyses (farm_code, created_at desc);

-- Farm code sent by the app in the request header (PostgREST exposes headers to SQL).
create or replace function public.request_farm_code() returns text
language sql stable
as $$ select nullif(current_setting('request.headers', true)::json ->> 'x-farm-code', '') $$;

alter table public.analyses enable row level security;
drop policy if exists "anon insert" on public.analyses;
drop policy if exists "anon read" on public.analyses;
drop policy if exists "farm insert" on public.analyses;
drop policy if exists "farm read" on public.analyses;
create policy "farm insert" on public.analyses for insert to anon
  with check (farm_code = public.request_farm_code());
create policy "farm read" on public.analyses for select to anon
  using (farm_code = public.request_farm_code());
drop policy if exists "farm delete" on public.analyses;
create policy "farm delete" on public.analyses for delete to anon
  using (farm_code = public.request_farm_code());

-- Small JPEG thumbnails (max 256 px). Paths are <farm code>/<random uuid>.jpg and are only
-- known through the rows above. The bucket serves files by exact path, but nobody can list it:
-- there is no SELECT policy on storage.objects.
insert into storage.buckets (id, name, public) values ('leaf-thumbs', 'leaf-thumbs', true)
on conflict (id) do nothing;
drop policy if exists "anon upload thumbs" on storage.objects;
drop policy if exists "anon read thumbs" on storage.objects;
drop policy if exists "farm upload thumbs" on storage.objects;
create policy "farm upload thumbs" on storage.objects for insert to anon
  with check (bucket_id = 'leaf-thumbs');

-- Left over from earlier versions (zone alerts were removed).
drop view if exists public.zone_alerts;
alter table public.analyses drop column if exists zone;
