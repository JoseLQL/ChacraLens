-- ChacraLens cloud backend (optional). Run once in the Supabase SQL editor.
-- The app only uses the public publishable/anon key; Row Level Security allows anonymous insert and read.

create table if not exists public.analyses (
  id uuid primary key,
  farm_code text not null,
  label text not null,
  confidence real not null,
  created_at timestamptz not null,
  photo_path text,
  device text not null            -- 'android' | 'desktop'
);

create index if not exists analyses_farm_code_created_at on public.analyses (farm_code, created_at desc);

alter table public.analyses enable row level security;
create policy "anon insert" on public.analyses for insert to anon with check (true);
create policy "anon read"   on public.analyses for select to anon using (true);

-- Small JPEG thumbnails (max 256 px), public bucket.
insert into storage.buckets (id, name, public) values ('leaf-thumbs', 'leaf-thumbs', true)
on conflict (id) do nothing;
create policy "anon upload thumbs" on storage.objects for insert to anon with check (bucket_id = 'leaf-thumbs');
create policy "anon read thumbs"   on storage.objects for select to anon using (bucket_id = 'leaf-thumbs');
