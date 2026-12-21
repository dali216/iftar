-- IFTAR SAEM 15 — Supabase schema compatible with /iftar/app.js
create extension if not exists pgcrypto;

-- Staff profiles and roles
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text,
  role text not null default 'pending' check (role in ('pending','volunteer','admin')),
  created_at timestamptz not null default now()
);

create or replace function public.handle_new_iftar_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (id, full_name, role)
  values (new.id, coalesce(new.raw_user_meta_data->>'full_name', new.raw_user_meta_data->>'name', new.email), 'pending')
  on conflict (id) do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created_iftar on auth.users;
create trigger on_auth_user_created_iftar
after insert on auth.users
for each row execute function public.handle_new_iftar_user();

-- Backfill profiles for accounts that already exist
insert into public.profiles (id, full_name, role)
select id, coalesce(raw_user_meta_data->>'full_name', raw_user_meta_data->>'name', email), 'pending'
from auth.users
on conflict (id) do nothing;

create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid() and role = 'admin'
  );
$$;

alter table public.profiles enable row level security;
drop policy if exists profiles_select_self_or_admin on public.profiles;
create policy profiles_select_self_or_admin on public.profiles
for select to authenticated
using (id = auth.uid() or public.is_admin());
drop policy if exists profiles_admin_update on public.profiles;
create policy profiles_admin_update on public.profiles
for update to authenticated
using (public.is_admin())
with check (public.is_admin());

-- Beneficiaries: one existing printed QR code per person
create table if not exists public.iftar_people (
  id uuid primary key default gen_random_uuid(),
  qr_payload text not null unique,
  full_name text not null,
  phone text,
  zone text,
  meals_allocated integer not null check (meals_allocated > 0),
  meals_delivered integer not null default 0 check (meals_delivered >= 0),
  last_delivery_at timestamptz,
  created_by uuid references auth.users(id),
  created_at timestamptz not null default now(),
  constraint iftar_delivery_limit check (meals_delivered <= meals_allocated)
);

create table if not exists public.iftar_delivery_log (
  id uuid primary key default gen_random_uuid(),
  person_id uuid not null references public.iftar_people(id) on delete cascade,
  quantity integer not null check (quantity > 0),
  delivered_at timestamptz not null default now(),
  delivered_by uuid references auth.users(id)
);

alter table public.iftar_people enable row level security;
alter table public.iftar_delivery_log enable row level security;

drop policy if exists iftar_people_admin_select on public.iftar_people;
create policy iftar_people_admin_select on public.iftar_people
for select to authenticated using (public.is_admin());
drop policy if exists iftar_people_admin_insert on public.iftar_people;
create policy iftar_people_admin_insert on public.iftar_people
for insert to authenticated with check (public.is_admin() and created_by = auth.uid());
drop policy if exists iftar_people_admin_update on public.iftar_people;
create policy iftar_people_admin_update on public.iftar_people
for update to authenticated using (public.is_admin()) with check (public.is_admin());
drop policy if exists iftar_people_admin_delete on public.iftar_people;
create policy iftar_people_admin_delete on public.iftar_people
for delete to authenticated using (public.is_admin());

drop policy if exists iftar_log_admin_select on public.iftar_delivery_log;
create policy iftar_log_admin_select on public.iftar_delivery_log
for select to authenticated using (public.is_admin());
drop policy if exists iftar_log_admin_insert on public.iftar_delivery_log;
create policy iftar_log_admin_insert on public.iftar_delivery_log
for insert to authenticated with check (public.is_admin() and delivered_by = auth.uid());

create index if not exists iftar_people_created_at_idx on public.iftar_people(created_at desc);
create index if not exists iftar_people_zone_idx on public.iftar_people(zone);
create index if not exists iftar_delivery_log_person_time_idx on public.iftar_delivery_log(person_id, delivered_at desc);

-- IMPORTANT: after running this SQL, promote your own account to admin:
-- update public.profiles
-- set role = 'admin'
-- where id = (select id from auth.users where email = 'YOUR_LOGIN_EMAIL');
